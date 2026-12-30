package com.dannycom888.shieldkaraoke.video

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.os.SystemClock
import android.view.Choreographer
import android.view.Surface
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicLong
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * The group scenes' stage law (v1.1.0): the group
 * invite and group clap clips are landscape videos of all
 * the dancers in a row, played whole — never beat-sliced,
 * never figure-scaled. Two numbers decide their placement:
 *
 *  - the box keeps the clips' own aspect ([CLIP_ASPECT],
 *    1232×660 for the six-figure clips), as wide as the
 *    caller lets it be;
 *  - the row stands RAISED: the box's bottom edge sits
 *    [floorRaiseDp] above the stage's bottom edge.
 *
 * v1.1.4 raise derivation (the user's recurring complaint —
 * "全体出来后，他们的脚遮住按钮，每改一版，这些错误就会重复
 * 循环出现": the feet covered the buttons, and every version
 * brought the error back). The v1.1.2 law (a flat 0.015 of
 * the screen height, ≈6 dp) was derived from the LAYOUT
 * edges alone and missed what the eye actually sees: the
 * buttons are not just their layout boxes. The full chain,
 * every link measured in the code, never from a mockup:
 *
 *  - the player Column stacks the stage box directly above
 *    the control-bar row (no spacing, the error banner is
 *    zero-height unless a failure shows), so the stage's
 *    bottom edge IS the chips' layout top edge;
 *  - the chips' halo is drawn with drawBehind, which is
 *    NOT clipped to the chip's layout box: it reaches
 *    [BUTTON_GLOW_REACH_DP] = 14 dp ABOVE the chips'
 *    top edge — i.e. 14 dp into the stage (ControlGlow
 *    .LAYERS' outermost outset; GroupStageTest pins this
 *    constant against ControlGlow.REACH_DP). The focused
 *    chip's ×1.10 growth adds only ≈1 dp more, inside the
 *    halo's reach. So the buttons' VISIBLE top edge sits
 *    14 dp above the stage's bottom edge, and the v1.1.2
 *    raise of ≈6 dp put the feet line INSIDE the halo —
 *    the feet stood on the glow and read as standing on
 *    the buttons;
 *  - in the shipped group clips the figures' feet stand
 *    almost on the frames' bottom edge: the lowest figure
 *    row sits at 99.1–99.4% of the frame height (measured
 *    across both clips), so the feet line rides
 *    (1 − [FEET_LOWEST_FRACTION]) × box height above the
 *    box's bottom edge — only ≈2–3 dp, not the raise's
 *    whole job.
 *
 * group6 (the six-figure clips, re-measured 2026-12-13
 * on the FINAL masters): the masters are 1232×704 with an
 * empty green band below the shoes (kept in the masters
 * so a celebration jump never leaves the frame). Packing
 * those frames whole would break the chain above: the
 * feet inset alone overshoots halo + gap, the raise
 * floors at 0, and the feet float well above the halo.
 * So the pack crops the empty band instead. The final
 * clap loop's lowest shoe row measures 655 (0-based; the
 * black boots' soles — 44–71 figure px per row through
 * rows 646–653, tapering to 4 px at 655), NOT the 645
 * the prep measured on the earlier clap file: cropping
 * the prep's 54 px (1232×650) would have cut those soles.
 * The shipped crop keeps 4 px under the lowest shoe row:
 * 1232×660, feet at 656/660 = 99.39%, inside the same
 * 99.1–99.4% band the derivation was built on. The invite
 * master's lowest row is 643; its pack pads 12 px of
 * backdrop green on top before the same 660-row crop, so
 * both shipped clips stand their feet at the identical
 * 656/660 row (verified on the packed files).
 * [FEET_LOWEST_FRACTION] keeps its worst-case value
 * 0.994; only [CLIP_ASPECT] (and the renderer's buffer
 * size) move. A future clap master whose feet row
 * differs must be re-measured before it packs under
 * these constants.
 *
 * The raise is therefore computed, per box width:
 *
 *   raise = GLOW_REACH (14) + GAP (6) − feet inset
 *
 * landing the feet line exactly [FEET_GAP_DP] above the
 * halo's top edge on any screen: ≈17.7 dp for the Note10+
 * group width, ≈15.1 dp on a 1080p TV — where the old flat
 * fraction gave 6–8 dp. Do not re-derive this by feel:
 * if the halo's reach or the clips' feet row changes, the
 * constants above are the derivation.
 *
 * v1.1.8 — the derivation was right; the DELIVERY was not.
 * v1.1.4–v1.1.7 applied the raise as a Compose placement
 * offset on the figure's box, and on the user's Note10+
 * the picture never moved (his screenshot, 2026-12-11,
 * measured in this build's report): the figures' feet sat
 * at image rows 644–645 px, the control chips' layout top
 * (= the stage's bottom edge) at 648 px, and the shipped
 * clips' feet stand at 99.5 % of their frame — so the
 * rendered box's bottom edge sat at ≈647 px, the stage's
 * bottom edge itself: the ≈17.7 dp raise arrived as ≈0,
 * and the feet stood ON the halo's bright ring (the halo's
 * visible top edge measured ≈630 px, the feet ~14 px
 * BELOW it). The z-order-on-top GL surface does not follow
 * the box's placement offset on the device. (The solo
 * stage never had this problem: all of its geometry lives
 * inside its renderer.) So the raise is now delivered the
 * same way — inside the renderer: the caller makes the
 * figure's box taller by the raise, and the renderer draws
 * the frame into the viewport [viewport] computes, whose
 * bottom edge is the raise above the surface's bottom
 * edge. No Compose placement stands between the law and
 * the pixels any more.
 */
object GroupStage {

    /** The group clips' pixel aspect: the six-figure
     *  clips as packed (1232×660 — the 1232×704 masters
     *  with the empty green band below the shoes cropped
     *  off; see the object's doc). */
    const val CLIP_ASPECT = 1232f / 660f

    /** The lowest figure row in the shipped group clips,
     *  as a fraction of the frame height — the worst case
     *  across both clips (feet rows measured at
     *  99.1–99.4%; the group6 pack measures 656/660 =
     *  99.39% in both clips): the feet line sits
     *  (1 − this) × box height above the box's bottom
     *  edge. */
    const val FEET_LOWEST_FRACTION = 0.994f

    /** How far the control chips' halo reaches above the
     *  chips' layout top edge (= the stage's bottom edge),
     *  in dp: ControlGlow.LAYERS' outermost outset.
     *  GroupStageTest pins this against
     *  ControlGlow.REACH_DP so the two can never drift
     *  apart silently. */
    const val BUTTON_GLOW_REACH_DP = 14f

    /** The visible gap the feet line keeps above the
     *  halo's top edge — the user's "脚刚好在按扭上一点",
     *  measured from what the eye sees (the halo), not
     *  from the layout box. */
    const val FEET_GAP_DP = 6f

    /** The group box's height for a box [widthDp] wide. */
    fun boxHeightDp(widthDp: Float): Float = widthDp / CLIP_ASPECT

    /**
     * The raise, in dp, for a group box [groupWidthDp]
     * wide: enough for the feet line — the box's bottom
     * edge lifted by the raise, plus the feet's own inset
     * above that edge — to clear the buttons' halo by
     * [FEET_GAP_DP] (see the object's doc for the full
     * derivation). Never negative.
     */
    fun floorRaiseDp(groupWidthDp: Float): Float =
        (BUTTON_GLOW_REACH_DP + FEET_GAP_DP -
            (1f - FEET_LOWEST_FRACTION) * boxHeightDp(groupWidthDp))
            .coerceAtLeast(0f)

    /** A GL viewport rectangle, in pixels, in GL's
     *  bottom-left origin: ([x], [y]) is the content's
     *  bottom-left corner inside the surface. */
    data class Viewport(val x: Int, val y: Int, val width: Int, val height: Int)

    /**
     * Where the group frame is drawn inside its surface
     * (v1.1.8 — the raise's delivery mechanism, see the
     * object's doc): the content keeps the clips' exact
     * [CLIP_ASPECT], spans the surface's width unless the
     * height left above the raise cannot hold it (then it
     * letterboxes, centred), and its bottom edge sits
     * [raisePx] above the surface's bottom edge — so the
     * feet line lands raise + feet inset above the stage's
     * bottom edge no matter what size the surface itself
     * ends up. A degenerate surface gets an empty viewport
     * (nothing draws; the caller's error path owns the
     * rest).
     */
    fun viewport(surfaceWidthPx: Int, surfaceHeightPx: Int, raisePx: Int): Viewport {
        if (surfaceWidthPx <= 0 || surfaceHeightPx <= 0) {
            return Viewport(0, 0, 0, 0)
        }
        val raise = raisePx.coerceAtLeast(0)
        val availH = (surfaceHeightPx - raise).coerceAtLeast(0)
        var w = surfaceWidthPx
        var h = (w / CLIP_ASPECT).toInt()
        if (h > availH) {
            h = availH
            w = (h * CLIP_ASPECT).toInt()
        }
        return Viewport(x = (surfaceWidthPx - w) / 2, y = raise, width = w, height = h)
    }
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
 * ceremony wall clock for both group segments since
 * v1.1.2): pausing freezes the figures mid-gesture.
 * A player error reports through [onVideoError] once; the
 * caller hides the scene — there is no frame fallback to
 * degrade to any more.
 *
 * v1.1.19: failures are REPORTED, never silent. Through
 * v1.1.18 a group player error hid the scene with no
 * record anywhere (lastFail/fails never saw it), and a
 * first frame that never rendered left the first-frame
 * gate closed forever — the invite simply never appeared
 * and diagnostics said nothing (the user's 2026-12-27
 * report). Now the error carries a [VideoFailure] into
 * the same history the solo stage feeds, and a
 * first-frame watchdog ([GROUP_FIRST_FRAME_WATCHDOG_MS])
 * reports a gate that never opened.
 *
 * v1.1.8: the figure fills the box the caller gives it,
 * and the caller makes that box taller than the clip's
 * own aspect by [floorRaisePx] — the renderer draws the
 * frame into [GroupStage.viewport]'s rectangle, lifted
 * by the raise inside the surface (see [GroupStage]).
 */
/** v1.1.19: how long the group scene waits for its first
 *  rendered frame before reporting the gate stuck. The
 *  clip is a local asset; prepare + first frame is well
 *  under a second when healthy, and the ceremony segment
 *  is 10 s — 4 s leaves the failure visible in
 *  diagnostics while the segment would still be running. */
const val GROUP_FIRST_FRAME_WATCHDOG_MS = 4_000L

@Composable
fun GroupVideoFigure(
    assetPath: String,
    playing: Boolean,
    onVideoError: (VideoFailure) -> Unit,
    modifier: Modifier = Modifier,
    globalAlpha: Float = 1f,
    floorRaisePx: Int = 0,
    // v1.1.16 quality tiers: GL surface render fraction.
    glRenderScale: Float = 1f,
    // v1.1.20: group draw/retry evidence for diagnostics
    // (grp=) — the drawn-but-invisible path was silent.
    status: AmyVideoStatus? = null,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val errorState = rememberUpdatedState(onVideoError)
    val playingState = rememberUpdatedState(playing)
    val glView = remember { GroupGlView(context) }
    fun buildGroupPlayer(): ExoPlayer =
        ExoPlayer.Builder(context).build().apply { volume = 0f }
    var player by remember { mutableStateOf(buildGroupPlayer()) }
    var surface by remember { mutableStateOf<Surface?>(null) }
    // v1.1.19: first-frame gate state for the watchdog —
    // reset per clip (in the asset effect below), set by
    // onRenderedFirstFrame. Held as state objects so the
    // player listener always reads the current clip's
    // flags, never a stale capture.
    val firstFrameState = remember { mutableStateOf(false) }
    val errorReportedState = remember { mutableStateOf(false) }
    val watchdogReportedState = remember { mutableStateOf(false) }
    val assetPathState = rememberUpdatedState(assetPath)
    // v1.1.20: code1004 in-segment recovery (see
    // VideoErrorRecovery). The Shield evidence: the group
    // invite cold-prepares at the exact moment the solo
    // figure leaves composition and its two players
    // release — a decoder/surface race that surfaced as
    // ERROR_CODE_FAILED_RUNTIME_CHECK and, through
    // v1.1.19, hid the scene for the whole ceremony. A
    // retryable error now rebuilds the player and reloads
    // the clip inside the same segment; only an error
    // that survives the retries is reported (and hides).
    var retryGen by remember(assetPath) { mutableStateOf(0) }
    val retryAttemptsState = remember(assetPath) { mutableStateOf(0) }
    val lastErrorUptimeState = remember(assetPath) { mutableStateOf(0L) }
    // v1.1.21: segment position estimate for recovery
    // seeks. Through v1.1.20 a recovered group scene
    // restarted the clip from 0, desyncing from the
    // ceremony clock (mid-segment recovery replayed the
    // opening / truncated the tail). The estimate rebases
    // on every load and every playing toggle: base
    // position + playing time since the rebase. It does
    // not trust the wedged player's currentPosition,
    // which freezes exactly when the decoder dies.
    val basePositionMsState = remember(assetPath) { mutableStateOf(0L) }
    val baseUptimeMsState = remember(assetPath) {
        mutableStateOf(SystemClock.uptimeMillis())
    }
    val basePlayingState = remember(assetPath) { mutableStateOf(playing) }
    fun estimatedPositionMs(nowUpMs: Long): Long =
        basePositionMsState.value + if (basePlayingState.value) {
            (nowUpMs - baseUptimeMsState.value).coerceAtLeast(0L)
        } else {
            0L
        }
    // Seek target for the next retry load (0 = from start).
    val pendingSeekMsState = remember(assetPath) { mutableStateOf(0L) }
    val disposedState = remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun reportError(failure: VideoFailure) {
        if (errorReportedState.value) return
        errorReportedState.value = true
        errorState.value.invoke(failure)
    }
    DisposableEffect(Unit) {
        onDispose { disposedState.value = true }
    }
    DisposableEffect(glView) {
        glView.onTextureReady = { texture ->
            // v1.1.20: release the replaced Surface (the
            // solo stage learned this in v1.1.17; the group
            // surface leaked one per recreation).
            surface?.release()
            surface = Surface(texture)
        }
        glView.onResume()
        onDispose {
            glView.onTextureReady = null
            glView.onPause()
        }
    }
    LaunchedEffect(player, surface) {
        surface?.let { player.setVideoSurface(it) }
    }
    // v1.1.20: copy group draw evidence to diagnostics.
    LaunchedEffect(glView, status) {
        while (true) {
            status?.groupDrawCount = glView.drawCount
            status?.groupLastDrawUptimeMs = glView.lastDrawUptimeMs
            kotlinx.coroutines.delay(500L)
        }
    }
    DisposableEffect(player) {
        val thisPlayer = player
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                val nowUpMs = SystemClock.uptimeMillis()
                val sinceLastMs = if (lastErrorUptimeState.value > 0L) {
                    nowUpMs - lastErrorUptimeState.value
                } else {
                    Long.MAX_VALUE
                }
                val attempts = VideoErrorRecovery.retryAttempts(
                    error.errorCode, retryAttemptsState.value, sinceLastMs,
                )
                lastErrorUptimeState.value = nowUpMs
                // v1.1.21: retry even when paused. Through
                // v1.1.20 the playing gate meant an error
                // landing in a paused instant (ceremony
                // frozen by the user at the transition)
                // reported and hid the whole segment; the
                // rebuilt player simply stays paused until
                // the clock resumes.
                if (attempts != null) {
                    retryAttemptsState.value = attempts
                    status?.let { it.groupRetries++ }
                    val assetAtError = assetPathState.value
                    val positionAtErrorMs = maxOf(
                        thisPlayer.currentPosition,
                        estimatedPositionMs(nowUpMs),
                    )
                    val durationMs = thisPlayer.duration
                    // v1.1.21: release the wedged player NOW
                    // and swap in a fresh (unprepared) one;
                    // the retry delay then runs BEFORE the
                    // new prepare, while the decoder pool
                    // drains. Through v1.1.20 the delay ran
                    // first and release+rebuild+prepare
                    // landed in the same instant — the old
                    // decoder had not finished releasing, so
                    // the new decoder's init failed with
                    // code4001 deterministically (Shield
                    // 2026-12-29: two invites, grpr=2,
                    // grp=0, both lastFail code4001; the
                    // 1004 that triggered each retry was
                    // consumed by the retry and never
                    // recorded). Swapping the instance in
                    // immediately also keeps a segment
                    // change during the delay loading onto
                    // a live player, never the released one.
                    thisPlayer.release()
                    player = buildGroupPlayer()
                    scope.launch {
                        kotlinx.coroutines.delay(
                            VideoErrorRecovery.retryDelayMs(attempts - 1, slot = -1),
                        )
                        if (disposedState.value ||
                            assetPathState.value != assetAtError
                        ) {
                            return@launch
                        }
                        // Resume where the ceremony clock has
                        // got to, not from the clip's start:
                        // error position + recovery time
                        // (only while the clock ran).
                        pendingSeekMsState.value =
                            VideoErrorRecovery.recoverySeekMs(
                                positionMs = positionAtErrorMs,
                                elapsedMs = if (playingState.value) {
                                    SystemClock.uptimeMillis() - nowUpMs
                                } else {
                                    0L
                                },
                                speed = 1f,
                                durationMs = durationMs,
                                looping = true,
                            )
                        // The load effect (keyed by retryGen)
                        // now reloads the clip on the fresh
                        // player swapped in at error time.
                        retryGen++
                    }
                    return
                }
                reportError(
                    VideoFailure(
                        reason = "error",
                        phase = "group",
                        clip = assetPathState.value.substringAfterLast('/'),
                        errorCode = error.errorCode,
                        errorMessage = error.message,
                        atUptimeMs = nowUpMs,
                    ),
                )
            }

            override fun onRenderedFirstFrame() {
                firstFrameState.value = true
                glView.markFrameRendered()
            }
        }
        thisPlayer.addListener(listener)
        onDispose {
            thisPlayer.removeListener(listener)
            thisPlayer.release()
        }
    }
    LaunchedEffect(assetPath, retryGen) {
        firstFrameState.value = false
        errorReportedState.value = false
        if (retryGen == 0) watchdogReportedState.value = false
        glView.resetFrameGate()
        player.repeatMode = Player.REPEAT_MODE_ONE
        player.setMediaItem(MediaItem.fromUri("asset:///$assetPath"))
        player.prepare()
        // v1.1.21: a retry load resumes at the ceremony
        // clock's position (see pendingSeekMsState); a
        // fresh segment starts at 0. Rebase the estimate
        // either way.
        val startPositionMs = if (retryGen > 0) pendingSeekMsState.value else 0L
        if (startPositionMs > 0L) player.seekTo(startPositionMs)
        basePositionMsState.value = startPositionMs
        baseUptimeMsState.value = SystemClock.uptimeMillis()
        basePlayingState.value = playingState.value
        if (playingState.value) player.play()
        // v1.1.19 first-frame watchdog, v1.1.20 record-only:
        // a gate that never opens is reported into the
        // failure history, but the caller no longer hides
        // the scene for it — a slow cold start (GL surface
        // + shader + decoder prepare eating the budget at
        // a loaded transition) must not execute a scene
        // whose frame lands a moment later. The gate opens
        // on frame-available whenever the frame arrives.
        kotlinx.coroutines.delay(GROUP_FIRST_FRAME_WATCHDOG_MS)
        if (!firstFrameState.value && playingState.value &&
            !watchdogReportedState.value
        ) {
            watchdogReportedState.value = true
            errorState.value.invoke(
                VideoFailure(
                    reason = "watchdog",
                    phase = "group",
                    clip = assetPath.substringAfterLast('/'),
                    atUptimeMs = SystemClock.uptimeMillis(),
                ),
            )
        }
    }
    LaunchedEffect(playing, player) {
        // v1.1.21: fold elapsed playing time into the
        // position estimate before the toggle lands.
        val nowUpMs = SystemClock.uptimeMillis()
        basePositionMsState.value = estimatedPositionMs(nowUpMs)
        baseUptimeMsState.value = nowUpMs
        basePlayingState.value = playing
        if (playing) player.play() else player.pause()
        // v1.1.18: render heartbeat while playing — same
        // WHEN_DIRTY freeze protection as the solo stage
        // (see AmyGlView.setHeartbeatEnabled).
        glView.setHeartbeatEnabled(playing)
    }
    glView.setRenderParams(globalAlpha, floorRaisePx)
    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { glView },
            update = { view -> view.renderScale = glRenderScale },
            modifier = Modifier.fillMaxSize()
                // v1.1.16: never a D-pad focus target.
                .focusProperties { canFocus = false },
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

    private val renderer = GroupChromaRenderer(
        onTextureReady = { texture -> onTextureReady?.invoke(texture) },
        onFrameAvailable = { requestRender() },
    )

    /** v1.1.16 quality tiers: surface render fraction. */
    var renderScale: Float = 1f
        set(value) {
            field = value.coerceIn(0.25f, 1f)
            applyFixedSize()
        }

    private var lastFixedW = -1
    private var lastFixedH = -1

    private fun applyFixedSize() {
        if (width <= 0 || height <= 0) return
        val sw = (width * renderScale).toInt().coerceAtLeast(1)
        val sh = (height * renderScale).toInt().coerceAtLeast(1)
        if (sw == lastFixedW && sh == lastFixedH) return
        lastFixedW = sw
        lastFixedH = sh
        holder.setFixedSize(sw, sh)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        applyFixedSize()
    }

    var onTextureReady: ((SurfaceTexture) -> Unit)? = null

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        holder.setFormat(PixelFormat.TRANSLUCENT)
        setZOrderOnTop(true)
        setRenderer(renderer)
        // v1.1.16: draw on frame arrival only (see AmyGlView).
        renderMode = RENDERMODE_WHEN_DIRTY
        isFocusable = false
        isFocusableInTouchMode = false
    }

    /** v1.1.20: group draw evidence (grp= diagnostics). */
    val drawCount: Long get() = renderer.drawCount.get()
    val lastDrawUptimeMs: Long get() = renderer.lastDrawUptimeMs.get()

    fun setRenderParams(globalAlpha: Float, floorRaisePx: Int = 0) {
        renderer.globalAlpha = globalAlpha
        renderer.floorRaisePx = floorRaisePx
        requestRender()
    }

    /** Close the first-frame gate (a new clip is loading). */
    fun resetFrameGate() {
        renderer.firstFrameRendered = false
        requestRender()
    }

    /** Open the first-frame gate (its first frame rendered). */
    fun markFrameRendered() {
        renderer.firstFrameRendered = true
        requestRender()
    }

    /** v1.1.18: render heartbeat — the solo stage's
     *  WHEN_DIRTY freeze protection (see
     *  AmyGlView.setHeartbeatEnabled), same 33 ms floor. */
    private var heartbeatEnabled = false
    private val heartbeatCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!heartbeatEnabled) return
            val ageMs = SystemClock.uptimeMillis() -
                renderer.lastDrawUptimeMs.get()
            if (ageMs >= AmyGlView.HEARTBEAT_MS) requestRender()
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    fun setHeartbeatEnabled(enabled: Boolean) {
        if (heartbeatEnabled == enabled) return
        heartbeatEnabled = enabled
        if (enabled) {
            Choreographer.getInstance()
                .postFrameCallback(heartbeatCallback)
        } else {
            Choreographer.getInstance()
                .removeFrameCallback(heartbeatCallback)
        }
    }

    override fun onDetachedFromWindow() {
        setHeartbeatEnabled(false)
        super.onDetachedFromWindow()
    }
}

/** The group chroma-key renderer: one texture, one full-frame
 *  quad, the solo stage's shader verbatim (key #0af20a,
 *  smoothstep ramp [0.20, 0.34], the same despill). */
private class GroupChromaRenderer(
    private val onTextureReady: (SurfaceTexture) -> Unit,
    private val onFrameAvailable: () -> Unit,
) : GLSurfaceView.Renderer {

    @Volatile var globalAlpha: Float = 1f

    /** The raised floor, in surface pixels (v1.1.8): the
     *  frame is drawn this far above the surface's bottom
     *  edge — see [GroupStage.viewport]. */
    @Volatile var floorRaisePx: Int = 0

    @Volatile var firstFrameRendered: Boolean = false

    /** v1.1.18: last texture-consuming draw (heartbeat). */
    val lastDrawUptimeMs = AtomicLong(0L)

    /** v1.1.20: texture-consuming draws this scene —
     *  grp= in diagnostics; a composed group scene with
     *  grp flat at 0 is the drawn-but-invisible path made
     *  observable. */
    val drawCount = AtomicLong(0L)

    // v1.1.18: preallocated quad data — the draw used to
    // allocate a fresh FloatArray every frame.
    private val vertexData = floatArrayOf(
        -1f, -1f, 0f, 0f, 1f,
        1f, -1f, 1f, 0f, 1f,
        -1f, 1f, 0f, 1f, 1f,
        1f, 1f, 1f, 1f, 1f,
    )

    private var surfaceWidthPx = 0
    private var surfaceHeightPx = 0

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
        // v1.1.19: a queued frame opens the gate too —
        // through v1.1.18 only the player's
        // onRenderedFirstFrame opened it, and that
        // callback is known not to re-fire for every
        // load (the v1.1.14 solo-invite defect): the
        // group invite then stayed invisible behind a
        // shut gate with fails=0. The gate state also
        // survives surface recreation now (a mid-clip
        // recreation closed it with no reopening
        // signal); a NEW clip still closes it at load
        // via resetFrameGate.
        texture.setOnFrameAvailableListener {
            firstFrameRendered = true
            onFrameAvailable()
        }
        onTextureReady(texture)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidthPx = width
        surfaceHeightPx = height
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        if (program == 0 || !firstFrameRendered) return
        // v1.1.8: the frame is drawn into the raised,
        // aspect-true viewport (see GroupStage.viewport) —
        // the band below it stays cleared (transparent), so
        // the figures stand on the raised floor inside the
        // surface itself.
        val vp = GroupStage.viewport(surfaceWidthPx, surfaceHeightPx, floorRaisePx)
        if (vp.width <= 0 || vp.height <= 0) return
        GLES20.glViewport(vp.x, vp.y, vp.width, vp.height)
        val texture = surfaceTexture ?: return
        texture.updateTexImage()
        // v1.1.21: gate open but no frame ever consumed
        // (timestamp still 0) = empty texture; sampling
        // it paints an opaque black quad. Draw nothing —
        // failure stays transparent (same guard as the
        // solo stage; Shield 2026-12-29 black rectangle).
        if (texture.timestamp == 0L) return
        drawCount.incrementAndGet()
        lastDrawUptimeMs.set(SystemClock.uptimeMillis())
        texture.getTransformMatrix(textureMatrix)
        // (x, y, u, v, fade): one full-frame quad, fade 1.
        vertices.position(0)
        vertices.put(vertexData)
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
        // The packed group clips' pixel size (group6:
        // 1232×660 — see GroupStage's doc). Only the
        // SurfaceTexture's default buffer size; the
        // decoder's real frame size governs the texture.
        const val GROUP_CLIP_WIDTH_PX = 1232
        const val GROUP_CLIP_HEIGHT_PX = 660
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
