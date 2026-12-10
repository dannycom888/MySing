package com.dannycom888.shieldkaraoke.video

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.view.Surface
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * The five-figure group scenes' stage law (v1.1.0): the group
 * invite and group clap clips are landscape videos of all five
 * dancers in a row, played whole — never beat-sliced, never
 * figure-scaled. Two numbers decide their placement:
 *
 *  - the box keeps the clips' own aspect ([CLIP_ASPECT],
 *    1216×640), as wide as the caller lets it be;
 *  - the row stands RAISED: the box's bottom edge — the line
 *    the figures' feet stand on — sits [FLOOR_RAISE_FRACTION]
 *    of the stage height above the stage's bottom edge, so
 *    the feet clear the control bar that hugs the screen's
 *    bottom (the user's ruling on the TV mockups: 全体上移，
 *    别遮按钮 — the mockups shifted the row by 100 px on a
 *    640 px frame ≈ 15.6%; the stage law rounds that to
 *    0.15 of the stage height).
 */
object GroupStage {

    /** The group clips' pixel aspect (1216×640). */
    const val CLIP_ASPECT = 1216f / 640f

    /** How far the group row's floor line is raised above
     *  the stage's bottom edge, as a fraction of the stage
     *  height (v1.1.0 — see the object's doc). */
    const val FLOOR_RAISE_FRACTION = 0.15f

    /** The raise, in dp, for a stage [stageHeightDp] tall. */
    fun floorRaiseDp(stageHeightDp: Float): Float =
        stageHeightDp * FLOOR_RAISE_FRACTION

    /** The group box's height for a box [widthDp] wide. */
    fun boxHeightDp(widthDp: Float): Float = widthDp / CLIP_ASPECT
}

/**
 * One group scene (v1.1.0): a muted ExoPlayer looping one
 * group clip into a chroma-key GL surface — the same key
 * math and shader as Amy's solo stage ([ChromaKeyMath]),
 * but a plain full-frame quad: no reflection, no figure
 * scaling, no beat slicing. The clip is a finished scene,
 * not a building block.
 *
 * [playing] mirrors whatever clock owns the scene (the
 * music for the outro clap, the ceremony wall clock for the
 * group invite): pausing freezes the figures mid-gesture.
 * A player error reports through [onVideoError] once; the
 * caller hides the scene — there is no frame fallback to
 * degrade to any more.
 */
@Composable
fun GroupVideoFigure(
    assetPath: String,
    playing: Boolean,
    onVideoError: () -> Unit,
    modifier: Modifier = Modifier,
    globalAlpha: Float = 1f,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val errorState = rememberUpdatedState(onVideoError)
    val playingState = rememberUpdatedState(playing)
    val glView = remember { GroupGlView(context) }
    val player = remember {
        ExoPlayer.Builder(context).build().apply { volume = 0f }
    }
    var surface by remember { mutableStateOf<Surface?>(null) }
    DisposableEffect(glView) {
        glView.onTextureReady = { surface = Surface(it) }
        glView.onResume()
        onDispose {
            glView.onTextureReady = null
            glView.onPause()
        }
    }
    LaunchedEffect(player, surface) {
        surface?.let { player.setVideoSurface(it) }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                errorState.value.invoke()
            }

            override fun onRenderedFirstFrame() {
                glView.markFrameRendered()
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }
    LaunchedEffect(assetPath) {
        glView.resetFrameGate()
        player.repeatMode = Player.REPEAT_MODE_ONE
        player.setMediaItem(MediaItem.fromUri("asset:///$assetPath"))
        player.prepare()
        if (playingState.value) player.play()
    }
    LaunchedEffect(playing) {
        if (playing) player.play() else player.pause()
    }
    glView.setRenderParams(globalAlpha)
    Box(modifier = modifier.fillMaxWidth().aspectRatio(GroupStage.CLIP_ASPECT)) {
        AndroidView(
            factory = { glView },
            modifier = Modifier.fillMaxWidth().aspectRatio(GroupStage.CLIP_ASPECT),
        )
    }
}

/**
 * The group keying surface: an alpha-capable [GLSurfaceView]
 * z-ordered on top, exactly like Amy's solo surface (the
 * v1.0.71 lesson: media-overlay z-order would composite
 * without per-pixel alpha and paint the keyed pixels black).
 * The renderer draws nothing until the loaded clip's first
 * frame has rendered — before that the texture reads black,
 * whose chroma sits far from the key green and would paint
 * the quad opaque black.
 */
class GroupGlView(context: Context) : GLSurfaceView(context) {

    private val renderer = GroupChromaRenderer { texture ->
        onTextureReady?.invoke(texture)
    }

    var onTextureReady: ((SurfaceTexture) -> Unit)? = null

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        holder.setFormat(PixelFormat.TRANSLUCENT)
        setZOrderOnTop(true)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    fun setRenderParams(globalAlpha: Float) {
        renderer.globalAlpha = globalAlpha
    }

    /** Close the first-frame gate (a new clip is loading). */
    fun resetFrameGate() {
        renderer.firstFrameRendered = false
    }

    /** Open the first-frame gate (its first frame rendered). */
    fun markFrameRendered() {
        renderer.firstFrameRendered = true
    }
}

/** The group chroma-key renderer: one texture, one full-frame
 *  quad, the solo stage's shader verbatim (key #0af20a,
 *  smoothstep ramp [0.20, 0.34], the same despill). */
private class GroupChromaRenderer(
    private val onTextureReady: (SurfaceTexture) -> Unit,
) : GLSurfaceView.Renderer {

    @Volatile var globalAlpha: Float = 1f

    @Volatile var firstFrameRendered: Boolean = false

    private var program = 0
    private var textureId = 0
    private var surfaceTexture: SurfaceTexture? = null
    private val textureMatrix = FloatArray(16)
    private val vertices: FloatBuffer = ByteBuffer
        .allocateDirect(VERTEX_COUNT * FLOATS_PER_VERTEX * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
    private var uTexLoc = -1
    private var uTexMatrixLoc = -1
    private var uKeyColorLoc = -1
    private var uGlobalAlphaLoc = -1
    private var aPosLoc = -1
    private var aTexLoc = -1
    private var aFadeLoc = -1

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        program = buildProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        uTexLoc = GLES20.glGetUniformLocation(program, "uTex")
        uTexMatrixLoc = GLES20.glGetUniformLocation(program, "uTexMatrix")
        uKeyColorLoc = GLES20.glGetUniformLocation(program, "uKeyColor")
        uGlobalAlphaLoc = GLES20.glGetUniformLocation(program, "uGlobalAlpha")
        aPosLoc = GLES20.glGetAttribLocation(program, "aPos")
        aTexLoc = GLES20.glGetAttribLocation(program, "aTex")
        aFadeLoc = GLES20.glGetAttribLocation(program, "aFade")
        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        textureId = textures[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId)
        GLES20.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR,
        )
        GLES20.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR,
        )
        GLES20.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE,
        )
        GLES20.glTexParameteri(
            GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
            GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE,
        )
        surfaceTexture?.release()
        val texture = SurfaceTexture(textureId)
        texture.setDefaultBufferSize(GROUP_CLIP_WIDTH_PX, GROUP_CLIP_HEIGHT_PX)
        surfaceTexture = texture
        firstFrameRendered = false
        onTextureReady(texture)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        if (program == 0 || !firstFrameRendered) return
        val texture = surfaceTexture ?: return
        texture.updateTexImage()
        texture.getTransformMatrix(textureMatrix)
        // (x, y, u, v, fade): one full-frame quad, fade 1.
        val data = floatArrayOf(
            -1f, -1f, 0f, 0f, 1f,
            1f, -1f, 1f, 0f, 1f,
            -1f, 1f, 0f, 1f, 1f,
            1f, 1f, 1f, 1f, 1f,
        )
        vertices.position(0)
        vertices.put(data)
        vertices.position(0)
        GLES20.glUseProgram(program)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId)
        GLES20.glUniform1i(uTexLoc, 0)
        GLES20.glUniformMatrix4fv(uTexMatrixLoc, 1, false, textureMatrix, 0)
        GLES20.glUniform3f(
            uKeyColorLoc,
            ChromaKeyMath.KEY_RED, ChromaKeyMath.KEY_GREEN, ChromaKeyMath.KEY_BLUE,
        )
        GLES20.glUniform1f(uGlobalAlphaLoc, globalAlpha)
        val stride = FLOATS_PER_VERTEX * 4
        GLES20.glEnableVertexAttribArray(aPosLoc)
        GLES20.glVertexAttribPointer(aPosLoc, 2, GLES20.GL_FLOAT, false, stride, vertices)
        vertices.position(2)
        GLES20.glEnableVertexAttribArray(aTexLoc)
        GLES20.glVertexAttribPointer(aTexLoc, 2, GLES20.GL_FLOAT, false, stride, vertices)
        vertices.position(4)
        GLES20.glEnableVertexAttribArray(aFadeLoc)
        GLES20.glVertexAttribPointer(aFadeLoc, 1, GLES20.GL_FLOAT, false, stride, vertices)
        vertices.position(0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(aPosLoc)
        GLES20.glDisableVertexAttribArray(aTexLoc)
        GLES20.glDisableVertexAttribArray(aFadeLoc)
    }

    private fun buildProgram(vertexSource: String, fragmentSource: String): Int {
        fun compile(type: Int, source: String): Int {
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, source)
            GLES20.glCompileShader(shader)
            return shader
        }
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, compile(GLES20.GL_VERTEX_SHADER, vertexSource))
        GLES20.glAttachShader(program, compile(GLES20.GL_FRAGMENT_SHADER, fragmentSource))
        GLES20.glLinkProgram(program)
        return program
    }

    companion object {
        const val GROUP_CLIP_WIDTH_PX = 1216
        const val GROUP_CLIP_HEIGHT_PX = 640
        const val FLOATS_PER_VERTEX = 5
        const val VERTEX_COUNT = 4

        const val VERTEX_SHADER = """
            attribute vec2 aPos;
            attribute vec2 aTex;
            attribute float aFade;
            uniform mat4 uTexMatrix;
            varying vec2 vTex;
            varying float vFade;
            void main() {
                vTex = (uTexMatrix * vec4(aTex, 0.0, 1.0)).xy;
                vFade = aFade;
                gl_Position = vec4(aPos, 0.0, 1.0);
            }
        """

        const val FRAGMENT_SHADER = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            varying vec2 vTex;
            varying float vFade;
            uniform samplerExternalOES uTex;
            uniform vec3 uKeyColor;
            uniform float uGlobalAlpha;
            vec2 chroma(vec3 c) {
                float y = dot(c, vec3(0.299, 0.587, 0.114));
                return vec2((c.b - y) * 0.564, (c.r - y) * 0.713);
            }
            void main() {
                vec4 texel = texture2D(uTex, vTex);
                vec3 c = texel.rgb;
                float d = distance(chroma(c), chroma(uKeyColor));
                float a = smoothstep(0.20, 0.34, d);
                float excess = c.g - max(c.r, c.b);
                if (excess > 0.0) {
                    c.g -= excess * 0.7 * (1.0 - a * 0.6);
                }
                gl_FragColor = vec4(c, a * vFade * uGlobalAlpha);
            }
        """
    }
}
