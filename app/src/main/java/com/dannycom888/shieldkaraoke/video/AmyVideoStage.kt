package com.dannycom888.shieldkaraoke.video

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Choreographer
import android.view.Surface
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.AssetDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.dannycom888.shieldkaraoke.ui.SpotlightGeom
import com.dannycom888.shieldkaraoke.ui.contactShadow
import com.dannycom888.shieldkaraoke.ui.spotlightPool
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicLongArray
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.floor

/** What Amy's video is doing in a solo spot (v1.0.70 pilot). */
enum class AmyVideoMode {
    /** Beat-sliced dancing (see [BeatSliceScheduler]). */
    DANCE,

    /** The invite special, looped at natural speed. */
    INVITE,

    /** The clap special, looped at natural speed: a short
     *  seamless clap-only cycle cut from the celebrate
     *  clip's grounded clap section (v1.1.4 — the outro
     *  show's long-outro phase: after the celebrate, Amy
     *  keeps clapping, no jumping, until the track ends;
     *  see Ceremony). */
    CLAP,

    /** The celebrate special, looped at natural speed
     *  (v1.1.2): the song-end ceremony's first segment —
     *  Amy celebrates alone in her dancing spot while the
     *  applause sound plays. It renders at DANCE staging
     *  (the dance slot-scale law), not the big invite
     *  staging: she neither grows nor shrinks when the
     *  song hands over to it (see [AmyVideoSizing]). */
    CELEBRATE,

    /** The idle special (standing, breathing), looped. */
    IDLE,
}

/**
 * Live video status for the diagnostics line: written by the
 * driver on the main thread, read whenever the admin page
 * composes its diagnostics text.
 */
class AmyVideoStatus {
    @Volatile var mode: AmyVideoMode? = null
    @Volatile var clipName: String = "-"
    @Volatile var speed: Float = 1f
    /** v1.1.17: GL texture/surface recreations this
     *  session — each one re-points both players and
     *  closes the slot gates; the diagnostics line shows
     *  the count so a resize-driven dancer cycle is
     *  visible in one screenshot. */
    @Volatile var surfaceRecreations: Int = 0
    /** v1.1.18: rendered-frame evidence, copied from the
     *  GL view by the driver — total onDrawFrame calls and
     *  when the last one landed. The frozen-Amy report
     *  (Shield, 2026-12-26: video=on:dance, fails=0, figure
     *  static) had no readout that could separate a frozen
     *  SURFACE from a frozen PLAYER; the diagnostics line
     *  now shows rnd=<draws>@<age>ms. */
    @Volatile var drawCount: Long = 0L
    @Volatile var lastDrawUptimeMs: Long = 0L
    /** v1.1.18: render-watchdog recoveries this session
     *  (draw age past the bound while playing, or a front
     *  player found paused under a playing song). */
    @Volatile var renderRecoveries: Int = 0
    /** v1.1.19: times the watchdog had to force a slot
     *  gate open (draw age past the escalation bound
     *  while playing) — gf= in diagnostics. A rising gf
     *  with the dancer visible means the gate chain is
     *  still breaking and being healed; gf=0 with an
     *  empty stage points elsewhere. */
    @Volatile var gateForced: Int = 0
    /** v1.1.19: slot gate states copied for diagnostics
     *  (g=01: slot0 shut, slot1 open). */
    @Volatile var gateStates: String = "--"
    /** v1.1.20: group-scene draw evidence (grp=) and
     *  code1004 in-segment retries (grpr=). Through
     *  v1.1.19 the group scene had no draw counter at
     *  all, so a composed-but-invisible invite was
     *  silent in diagnostics. */
    @Volatile var groupDrawCount: Long = 0L
    @Volatile var groupLastDrawUptimeMs: Long = 0L
    @Volatile var groupRetries: Int = 0
    /** v1.1.20: solo code1004 in-place re-prepares this
     *  session (vr=) — recovered transients leave a count
     *  here instead of a lastFail entry. */
    @Volatile var videoRetries: Int = 0
}

/**
 * v1.1.18: the rendered-frame watchdog's decision, pure
 * so it is unit-testable without a GL surface. The
 * WHEN_DIRTY render chain is frame-available callback →
 * main-thread handler → requestRender → draw →
 * updateTexImage; one break anywhere (a coalesced or
 * dropped callback, a producer blocked on a full
 * SurfaceTexture queue because nobody consumed) freezes
 * the surface on its last frame while ExoPlayer's
 * position advances with the audio — invisible to the
 * position-based stall check, which is exactly the
 * frozen-Amy/fails=0 signature from the Shield. The
 * heartbeat (see AmyGlView) makes the break
 * self-healing within a frame or two; this watchdog is
 * the belt to its braces and the counter that proves
 * on-device whether it ever fires.
 */
object RenderWatchdog {
    /** No draw for this long while playing = wedged. A
     *  dancing figure draws at video rate (24 fps) plus
     *  the 33 ms heartbeat floor, so a full second of
     *  silence is never a legitimate cadence. */
    const val MAX_DRAW_AGE_MS = 1_000L

    /** Recoveries are throttled to one per this interval
     *  so a genuinely dead surface is nudged, not spun. */
    const val RECOVERY_SPACING_MS = 1_000L

    fun shouldRecover(
        playing: Boolean,
        drawAgeMs: Long,
        sinceLastRecoveryMs: Long,
    ): Boolean =
        playing &&
            drawAgeMs > MAX_DRAW_AGE_MS &&
            sinceLastRecoveryMs >= RECOVERY_SPACING_MS
}

/**
 * Read the pack catalogue from the bundled assets: every
 * `*.accents.json` under [AmyVideoPack.ASSET_DIR] becomes one
 * [AmyClip]. A malformed file is skipped (a missing clip),
 * never fatal — the caller treats an empty catalogue as
 * "video unavailable" and Amy stays on frames.
 */
fun loadAmyCatalogue(context: Context): List<AmyClip> =
    AmyVideoPack.loadCatalogue(context.assets)

/**
 * Amy's video figure for her solo spots (v1.0.70 pilot): a
 * dedicated muted ExoPlayer decoding the green-screen clip
 * (the pack's MP4s are video-only streams) in hardware,
 * feeding a [GLSurfaceView] whose chroma-key shader
 * cuts the green out as it draws — figure and floor
 * reflection in the SAME GL pass off the SAME texture (never
 * a second player FOR THE SAME FIGURE — the renderer's two
 * slots are two passes of one figure, see below), inside the
 * same placement the frame system's solo figure occupies:
 * the spotlight pool and the contact shadow are the stage's
 * own Compose modifiers drawn under the surface, her feet
 * rest on the same baseline, and the reflection band below
 * them is [reflectionDepthDp] deep, fading from
 * [reflectionTopAlpha] at the baseline — StageFloor's law,
 * re-implemented in the shader's fade attribute. Inside that
 * placement the video box is sized by [VIDEO_FIGURE_SCALE]
 * (v1.0.71) and each clip is drawn at its measured
 * figureScale INSIDE the GL pass (v1.0.73 — see
 * [AmyVideoSizing]; the box itself never resizes mid-song).
 *
 * The song drives everything, as with frames: [playing]
 * mirrors the music (pause freezes the video mid-frame), and
 * in [AmyVideoMode.DANCE] the song position maps through the
 * beat-sliced pass plan — per-segment speeds are set at
 * segment boundaries, each pass re-syncs at its first beat,
 * and drift is bent back by a temporary speed nudge (never a
 * mid-pass seek, v1.0.71).
 *
 * THE SWITCH (v1.0.73). The pilot swapped ONE player's media
 * item at every pass boundary, and the device showed both
 * halves of that bargain: a flash (the load/prepare/first-
 * frame gap, compounded by the box resizing to the new
 * clip's figureScale) and passes that never swapped at all
 * (the player's own STATE_ENDED kept winning the race
 * against the song-position chain check, re-seeking the
 * same clip — the user's 重复动作）. The dance now PING-
 * PONGS: two players, two GL textures. While the front
 * player dances its pass, the back player has the NEXT
 * clip of the song's [DanceRotation] loaded, seeked to its
 * pass start and paused on its first frame. At the boundary
 * the back player simply starts and the renderer crossfades
 * the textures over [CROSSFADE_MS] — no media swap on the
 * visible player, no load gap, no clear frame, no resize.
 * The outgoing player then becomes the preload slot for the
 * following clip (reloaded only after the fade, while its
 * texture is invisible). Rotation is shuffle-with-
 * exhaustion held by the CALLER (see [DanceRotation]), so
 * the walk survives this figure entirely.
 *
 * v1.1.4: THE SPECIALS PING-PONG TOO. Through v1.1.3 the
 * specials kept a single-player path on slot 0, and every
 * switch closed the slot's frame gate until the new
 * clip's first frame landed — a hard cut (at the song-end
 * the frozen dance frame vanished and the standing frame
 * popped in: the user's "从定格闪回到站立状态"). The
 * specials now alternate slots the same way: the incoming
 * clip loads on the other player while the outgoing
 * player freezes on its last frame, and the renderer
 * crossfades over the caller's [specialFadeMs] once the
 * incoming first frame renders — the outro's return to
 * stance melts over ~1.8 s instead of cutting. The
 * figure's first special still lands on slot 0 unfaded,
 * which keeps the invite where the dance entry's
 * held-frame retreat expects it.
 *
 * Any failure — a player error, or no first frame within the
 * watchdog window — reports through [onVideoError] once; the
 * caller falls the whole session back to Amy's frame
 * animation (the audio tier philosophy: degrade once, stay
 * degraded, never flap mid-party).
 */
@Composable
fun AmyVideoFigure(
    mode: AmyVideoMode,
    clip: AmyClip,
    chainPool: List<AmyClip> = emptyList(),
    danceRotation: DanceRotation? = null,
    // v1.1.16: the song position as a State — the steering
    // loop reads it in its effect; ticks never recompose
    // the figure.
    songPositionState: androidx.compose.runtime.State<Long>,
    playing: Boolean,
    beatPeriodS: Double,
    heightDp: Dp,
    reflectionDepthDp: Dp,
    reflectionTopAlpha: Float,
    status: AmyVideoStatus,
    /** v1.1.17: the failure carries its full record
     *  (reason, phase, slot, clip, dancer, error code —
     *  see [VideoFailure]) so the caller's per-song dedup
     *  and the diagnostics line can name exactly what
     *  failed, where, and in which phase (the invite
     *  playing while the dance transition dies reads
     *  differently from a mid-dance stall). */
    onVideoError: (VideoFailure) -> Unit,
    /** v1.1.17: bumped by the caller when the retry song
     *  (or the admin 重置伴舞） must rebuild both player
     *  instances from scratch — a wedged decoder is not
     *  handed to the next song. */
    playerGeneration: Int = 0,
    /** v1.1.16 quality tiers: the GL surface renders at
     *  this fraction of the view size (1 = full), and the
     *  mirror reflection can be switched off entirely on
     *  the minimal tier. Decorations only — the figure
     *  itself always draws. */
    glRenderScale: Float = 1f,
    reflectionEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    globalAlpha: Float = 1f,
    spotlightAlphaScale: Float = 1f,
    /** v1.1.4: how long a SPECIAL-to-special (or
     *  dance-to-special) switch crossfades, in ms — the
     *  caller passes Ceremony.RETURN_FADE_MS for the
     *  outro's slow return to stance and leaves the
     *  default for the show's other switches. The fade
     *  starts when the incoming clip's first frame lands
     *  (see the specials entry below). */
    specialFadeMs: Long = SPECIAL_CROSSFADE_MS,
    /** v1.1.5: fired once when a CELEBRATE clip has played
     *  to its end on this figure (its player reaches
     *  STATE_ENDED — the celebrate's repeat is OFF). The
     *  outro phase machine (Ceremony.outroPhaseAt) holds
     *  the celebrate phase until this arrives: through
     *  v1.1.4 the phase ran on the song-position clock
     *  alone, so the celebrate's own load latency ate the
     *  front of its fixed window and the group could enter
     *  while Amy had jumped but not yet begun to clap
     *  (the user's report). Only the song stage passes a
     *  real callback; the idle figure's celebrate is act
     *  2's, which no phase gate consults. */
    onCelebrateClipEnded: () -> Unit = {},
    /** v1.1.7: a dancer pack's package context, when this
     *  figure is a pack dancer's. v1.1.12 narrowed its use:
     *  through v1.1.11 the PLAYERS were built with it (the
     *  clips' `asset:///` URIs resolve against the context
     *  a player was built with), which put the whole
     *  ExoPlayer stack — renderers, codec adapters, track
     *  selection — on a foreign package context, an
     *  interaction that was never device-verified and is
     *  the pack path's prime suspect for the 2026-12-11
     *  selection crash. The players are now ALWAYS built
     *  with the local context (Amy's proven construction),
     *  and this context reaches them only as the asset
     *  source: an [AssetDataSource] reads its AssetManager
     *  — the same assets discovery reads at startup — so
     *  the clips still resolve into the pack. Null (Amy,
     *  the idle figure) keeps the stock construction
     *  untouched. The GL view always uses the local
     *  context: it renders into this window. */
    assetContext: Context? = null,
    /** v1.1.7: the figure dancer's join law — her clips'
     *  play windows and her pass-boundary crossfade (see
     *  [DanceJoinLaw]). Amy's law is the default, so every
     *  existing caller is numerically unchanged. */
    joinLaw: DanceJoinLaw = DanceJoinLaw.AMY,
    /** v1.1.13: the figure dancer's key, resolved by the
     *  caller through the same effective key as [joinLaw]
     *  and the asset context — it selects her per-dancer
     *  stage height factor at every slot-scale site
     *  ([AmyVideoSizing.stageHeightScaleFor]: Hannah
     *  performs at 0.80 of the standard figure size in
     *  every solo mode; everyone else at 1.0). Null (the
     *  idle figure — Amy herself) keeps the standard size,
     *  so that caller is numerically unchanged. */
    dancerKey: String? = null,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val errorState = rememberUpdatedState(onVideoError)
    val celebrateEndedState = rememberUpdatedState(onCelebrateClipEnded)
    val playingState = rememberUpdatedState(playing)
    val positionState = songPositionState

    // v1.1.12: every driver effect below runs through this
    // guard. An exception escaping a LaunchedEffect kills
    // the whole process — that is how one bad figure could
    // take the app down at a dancer tap (the user's
    // 2026-12-11 report). A driver failure now reports
    // through onVideoError instead: the caller degrades
    // the session and the app lives. Cancellation is not a
    // failure and is rethrown untouched, so effect
    // disposal keeps its exact semantics.
    fun reportFailure(
        reason: String,
        slot: Int = -1,
        clipName: String? = null,
        error: PlaybackException? = null,
    ) {
        errorState.value.invoke(
            VideoFailure(
                reason = reason,
                phase = mode.name.lowercase(),
                slot = slot,
                clip = clipName ?: status.clipName,
                dancerKey = dancerKey,
                errorCode = error?.errorCode,
                errorMessage = error?.message,
                atUptimeMs = SystemClock.uptimeMillis(),
            ),
        )
    }

    suspend fun runDriverGuarded(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            reportFailure("driver", clipName = clip.name)
        }
    }

    val glView = remember { AmyGlView(context) }
    // Slot 0's player: every mode's workhorse, and the dance's
    // first front player. Slot 1's player exists ONLY for the
    // dance ping-pong (the preload / next front).
    //
    // v1.1.12: ALWAYS built with the LOCAL context (see the
    // assetContext parameter doc) — a pack figure differs
    // from Amy's only in its media source factory, whose
    // data source reads the pack's own assets.
    fun buildFigurePlayer(): ExoPlayer {
        val builder = ExoPlayer.Builder(context)
        if (assetContext != null) {
            builder.setMediaSourceFactory(
                DefaultMediaSourceFactory(
                    DataSource.Factory { AssetDataSource(assetContext) },
                ),
            )
        }
        return builder.build().apply { volume = 0f }
    }
    // v1.1.17: release BEFORE create on an assetContext
    // switch or a generation rebuild. remember(key) built
    // the new pair during composition while the old pair
    // released only in the DisposableEffect afterwards —
    // four decoder instances alive at once at exactly the
    // invite→dance / dancer-switch moment, on a box whose
    // decoder pool is the scarce resource.
    var players by remember {
        mutableStateOf(buildFigurePlayer() to buildFigurePlayer())
    }
    var playersKey by remember { mutableStateOf(assetContext to playerGeneration) }
    LaunchedEffect(assetContext, playerGeneration) {
        val key = assetContext to playerGeneration
        if (key != playersKey) {
            players.first.release()
            players.second.release()
            players = buildFigurePlayer() to buildFigurePlayer()
            playersKey = key
        }
    }
    val playerA = players.first
    val playerB = players.second

    // v1.1.4: the armed special crossfade (see
    // FadeArbiter) — declared before the player
    // listeners below, which fire it. v1.1.14: the fire
    // decision is the arbiter's exactly-once consume,
    // shared by the listeners (fast path) and the driver
    // entries' guarantee loop (see fireArmedFadeWhenFramed).
    val pendingSpecialFade = remember { FadeArbiter() }

    // v1.1.14: the armed-fade GUARANTEE (see FadeArbiter —
    // the device defect: the song-start invite never became
    // visible because the only consumer of its armed fade
    // was the incoming player's onRenderedFirstFrame, which
    // does not re-fire for the invite item replacing the
    // dance preload on the same player; the stage then stood
    // empty for the whole intro). The loading entries call
    // this after their first-frame watchdog: it waits —
    // bounded by FADE_GUARANTEE_MS — for the slot's
    // first-frame GATE to open (a state with its own
    // independent signal: the texture's frame-available
    // callback opens it too), and if the arm is still
    // pending then, consumes it and starts the crossfade
    // from the driver. When the player callback fires first
    // (the normal case on every other switch) it consumes
    // the arm and this returns at once. If the gate never
    // opens inside the bound, the arm is left in place — a
    // late callback can still fire it, exactly as before —
    // and the caller's park step proceeds no worse than
    // v1.1.13. Runs inside the caller's runDriverGuarded
    // and its LaunchedEffect, so a mode change cancels it
    // with the entry it belongs to.
    suspend fun fireArmedFadeWhenFramed(slot: Int) {
        var waitedMs = 0L
        while (pendingSpecialFade.isArmedFor(slot) &&
            !glView.slotFrameRendered(slot) &&
            waitedMs < FADE_GUARANTEE_MS
        ) {
            kotlinx.coroutines.delay(FADE_GUARANTEE_POLL_MS)
            waitedMs += FADE_GUARANTEE_POLL_MS
        }
        if (pendingSpecialFade.isArmedFor(slot) &&
            glView.slotFrameRendered(slot)
        ) {
            pendingSpecialFade.consumeFor(slot)?.let { duration ->
                glView.beginCrossfade(slot, duration)
            }
        }
    }

    // The GL surface's two textures, once the renderer has
    // created them (recreated with the GL context — the
    // players are simply re-pointed at the fresh surfaces).
    var videoSurfaces by remember {
        mutableStateOf<List<Surface?>>(listOf(null, null))
    }
    DisposableEffect(glView) {
        glView.onTexturesReady = { textures ->
            // v1.1.17: release the replaced Surfaces (they
            // were leaked on every recreation) and count
            // the recreation for diagnostics.
            videoSurfaces.forEach { it?.release() }
            status.surfaceRecreations++
            videoSurfaces = textures.map { Surface(it) }
        }
        glView.onResume()
        onDispose {
            glView.setHeartbeatEnabled(false)
            glView.onTexturesReady = null
            glView.onPause()
        }
    }
    // v1.1.18: the render heartbeat runs while the song
    // plays (see AmyGlView.setHeartbeatEnabled), and the
    // rendered-frame evidence is copied to the status for
    // the diagnostics line twice a second, whatever mode
    // the figure is in.
    LaunchedEffect(playing) {
        glView.setHeartbeatEnabled(playing)
    }
    LaunchedEffect(glView) {
        while (true) {
            status.drawCount = glView.drawCount
            status.lastDrawUptimeMs = glView.lastDrawUptimeMs
            status.gateStates = glView.gateStates()
            kotlinx.coroutines.delay(500L)
        }
    }
    // v1.1.19: the render watchdog, in EVERY mode. The
    // v1.1.18 watchdog lived inside the dance steering
    // loop, so a frozen invite/celebrate had no net at
    // all, and its only move — requestRender — cannot
    // heal a shut first-frame gate: the draw consumes
    // nothing, lastDraw never stamps, and recoveries
    // count up forever behind an empty stage (Shield
    // 2026-12-27: rec=15, rnd age 13 s, Xiuying gone
    // with fails=0). Escalation: past 1 s, requestRender;
    // past 2 s, force the gates open so the next draw
    // consumes the texture queue. Counted separately
    // (gf=) so diagnostics can tell healing from health.
    LaunchedEffect(glView) {
        var lastRecoveryMs = 0L
        while (true) {
            kotlinx.coroutines.delay(250L)
            if (!playingState.value) continue
            val nowUpMs = SystemClock.uptimeMillis()
            val lastDraw = glView.lastDrawUptimeMs
            if (lastDraw <= 0L) continue
            val drawAgeMs = nowUpMs - lastDraw
            if (!RenderWatchdog.shouldRecover(
                    playing = true,
                    drawAgeMs = drawAgeMs,
                    sinceLastRecoveryMs = nowUpMs - lastRecoveryMs,
                )
            ) continue
            lastRecoveryMs = nowUpMs
            status.renderRecoveries++
            if (drawAgeMs >= 2_000L) {
                status.gateForced++
                glView.forceOpenSlotGates()
            } else {
                glView.requestRender()
            }
        }
    }
    LaunchedEffect(playerA, videoSurfaces[0]) {
        videoSurfaces[0]?.let { playerA.setVideoSurface(it) }
    }
    LaunchedEffect(playerB, videoSurfaces[1]) {
        videoSurfaces[1]?.let { playerB.setVideoSurface(it) }
    }
    DisposableEffect(playerA, playerB) {
        onDispose {
            playerA.release()
            playerB.release()
        }
    }

    // Errors on EITHER player fall the session back to
    // frames. Each player also reports its first rendered
    // frame to ITS slot's first-frame gate (v1.0.78): the
    // surface wiring above is fixed per player — playerA
    // always feeds slot 0, playerB slot 1 — whatever role
    // (front / preload) the dance currently gives them.
    // v1.1.20: per-slot code1004 retry bookkeeping (see
    // VideoErrorRecovery). Held in remembered arrays so the
    // listeners always read current values.
    val retryAttempts = remember { IntArray(2) }
    val lastErrorUptimeMs = remember { LongArray(2) }
    val retryScope = rememberCoroutineScope()
    DisposableEffect(playerA, playerB) {
        fun listenerFor(slot: Int, slotPlayer: ExoPlayer) = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                // v1.1.20: a runtime-check error at a
                // transition (decoder/surface race — both
                // WALL-E slots errored code1004 in the same
                // second on the Shield, 2026-12-28) re-
                // prepares in place, staggered per slot,
                // instead of degrading the dancer for the
                // song. Only an error that survives the
                // retries reports as a failure. The slot's
                // gate stays open through the re-prepare so
                // the last frame holds instead of blanking.
                val nowUpMs = SystemClock.uptimeMillis()
                val sinceLastMs = if (lastErrorUptimeMs[slot] > 0L) {
                    nowUpMs - lastErrorUptimeMs[slot]
                } else {
                    Long.MAX_VALUE
                }
                val attempts = VideoErrorRecovery.retryAttempts(
                    error.errorCode, retryAttempts[slot], sinceLastMs,
                )
                lastErrorUptimeMs[slot] = nowUpMs
                val item = slotPlayer.currentMediaItem
                if (attempts != null && item != null) {
                    retryAttempts[slot] = attempts
                    status.videoRetries++
                    val positionMs = slotPlayer.currentPosition
                    val repeat = slotPlayer.repeatMode
                    val speed = slotPlayer.playbackParameters.speed
                    val wasPlaying = slotPlayer.playWhenReady
                    retryScope.launch {
                        kotlinx.coroutines.delay(
                            VideoErrorRecovery.retryDelayMs(attempts - 1, slot),
                        )
                        // Superseded loads win: if the driver
                        // has moved this player to another
                        // item (or the pair was rebuilt), the
                        // retry must not fight it.
                        if (slotPlayer.currentMediaItem != item) return@launch
                        if (players.first !== playerA || players.second !== playerB) {
                            return@launch
                        }
                        slotPlayer.repeatMode = repeat
                        slotPlayer.setMediaItem(item)
                        slotPlayer.prepare()
                        // v1.1.21: resume at error position +
                        // recovery time, not the frozen error
                        // position — specials have no drift
                        // nudge to bend back with, so through
                        // v1.1.20 they resumed 350–1450 ms
                        // behind the song. Paused through the
                        // recovery = no advance.
                        val seekMs = VideoErrorRecovery.recoverySeekMs(
                            positionMs = positionMs,
                            elapsedMs = if (wasPlaying && playingState.value) {
                                SystemClock.uptimeMillis() - nowUpMs
                            } else {
                                0L
                            },
                            speed = speed,
                            durationMs = slotPlayer.duration,
                            looping = repeat == Player.REPEAT_MODE_ONE,
                        )
                        if (seekMs > 0L) slotPlayer.seekTo(seekMs)
                        slotPlayer.setPlaybackSpeed(speed)
                        if (wasPlaying && playingState.value) {
                            slotPlayer.play()
                        } else {
                            slotPlayer.pause()
                        }
                    }
                    return
                }
                reportFailure("error", slot = slot, error = error)
            }

            override fun onRenderedFirstFrame() {
                glView.markSlotFrameRendered(slot)
                // v1.1.4: an armed special crossfade fires
                // the moment its incoming frame exists.
                // v1.1.14: through the arbiter's exactly-once
                // consume — this callback is the FAST path;
                // if it does not fire for a load (the
                // song-start invite's player rendered a first
                // frame for the preload item it replaced
                // moments earlier), the loading entry's
                // guarantee loop consumes the same arm off
                // the slot's first-frame gate instead (see
                // fireArmedFadeWhenFramed / FadeArbiter).
                pendingSpecialFade.consumeFor(slot)?.let { duration ->
                    glView.beginCrossfade(slot, duration)
                }
            }
        }
        val listenerA = listenerFor(0, playerA)
        val listenerB = listenerFor(1, playerB)
        playerA.addListener(listenerA)
        playerB.addListener(listenerB)
        onDispose {
            playerA.removeListener(listenerA)
            playerB.removeListener(listenerB)
        }
    }

    // ---- dance ping-pong state (v1.0.73) ----
    // Keyed by the song (mode + the pick's name), never by
    // the walking clip: a chain swap must not reset the walk
    // it belongs to. The walk itself lives in the caller's
    // [DanceRotation]; [frontClip] only mirrors where it
    // currently stands, and re-initializes FROM the rotation
    // if this figure is rebuilt mid-song.
    var frontSlot by remember(mode, clip.name) { mutableStateOf(0) }
    var frontClip by remember(mode, clip.name) {
        mutableStateOf(danceRotation?.current() ?: clip)
    }
    var backClip by remember(mode, clip.name) { mutableStateOf<AmyClip?>(null) }
    var passStartMs by remember(mode, clip.name, beatPeriodS) {
        mutableStateOf<Long?>(null)
    }
    // Ticks until the post-swap preload of the following clip
    // into the (now invisible) old front player; -1 = none
    // pending. The reload waits out the crossfade so the old
    // texture's frozen last frame can finish fading.
    var backLoadTicksLeft by remember(mode, clip.name) { mutableStateOf(-1) }
    // When the back player's current load began (back
    // watchdog: a preload that never becomes READY is a
    // failure, exactly like a front that never starts).
    var backLoadedUptimeMs by remember(mode, clip.name) { mutableStateOf(0L) }
    // v1.1.2: slot 0 is currently showing a SPECIAL's frames
    // (the specials effect sets this; the dance entry reads
    // and clears it). The invite→dance switch uses it to
    // keep the special's last frame on the texture while
    // the dance clip loads — see the dance entry.
    var slot0HeldBySpecial by remember { mutableStateOf(false) }
    // v1.1.4: the specials ping-pong state (see the specials
    // entry): which slot the current special plays on, the
    // mode this figure last entered (the outgoing slot of a
    // switch is the dance's front after a dance, the last
    // special's slot after a special), and the armed
    // crossfade the incoming player's first frame fires.
    // None of it is keyed by mode or clip — it must survive
    // the very switches it steers.
    var specialSlot by remember { mutableStateOf(0) }
    var prevMode by remember { mutableStateOf<AmyVideoMode?>(null) }
    val specialFadeState = rememberUpdatedState(specialFadeMs)

    val frontPlayer = if (frontSlot == 0) playerA else playerB
    val backPlayer = if (frontSlot == 0) playerB else playerA

    // The front clip's beat-sliced plan (the specials never
    // read it). Rebuilt when the walking clip or the song's
    // measured tempo changes. v1.1.1: every DANCE plan is
    // built through [DanceClipWindow] — the pass covers the
    // clip's action window only (head stance skipped, tail
    // settle trimmed to ~0.35 s), so clip junctions no
    // longer stack stance + settle into a visible pause.
    val frontPlan = remember(frontClip.name, beatPeriodS, joinLaw) {
        DanceClipWindow.plan(frontClip.accentsS, frontClip.durationS, beatPeriodS, joinLaw)
    }
    val backPlan = remember(backClip?.name, beatPeriodS, joinLaw) {
        backClip?.let {
            DanceClipWindow.plan(it.accentsS, it.durationS, beatPeriodS, joinLaw)
        }
    }

    // ---- specials: the two-player ping-pong (v1.1.4) ----
    // Through v1.1.3 every special played on slot 0's
    // player, and a switch closed slot 0's frame gate until
    // the new clip's first frame landed — the stage CUT
    // from the old pose to the new clip (at the song-end
    // the frozen dance frame vanished and the standing
    // frame popped in: the user's "从定格闪回到站立状态").
    // The specials now alternate slots exactly like the
    // dance does: the incoming clip loads on the OTHER
    // slot's player while the outgoing slot's player pauses
    // on its last frame, and when the incoming first frame
    // renders, the renderer crossfades the textures over
    // the caller's fade (the outro return's slow melt, the
    // show's quicker switches). The outgoing player is
    // parked once the fade has run out. The figure's very
    // first special still lands on slot 0 with no fade —
    // there is no outgoing frame to melt from — which is
    // also what keeps the invite on slot 0 for the dance
    // entry's held-frame retreat below.
    LaunchedEffect(mode, clip.name, playerA, playerB) {
        if (mode == AmyVideoMode.DANCE) return@LaunchedEffect
        runDriverGuarded {
        status.mode = mode
        status.clipName = clip.name
        status.speed = 1f
        val outgoing = when {
            prevMode == null -> null
            prevMode == AmyVideoMode.DANCE -> glView.frontSlot()
            else -> specialSlot
        }
        val incoming = if (outgoing == null) 0 else 1 - outgoing
        val inPlayer = if (incoming == 0) playerA else playerB
        val outPlayer = if (incoming == 0) playerB else playerA
        // The incoming slot's draw scale is per-mode, via
        // the ONE dispatch in AmyVideoSizing (v1.1.6 —
        // extracted so the sizing test pins the law the
        // stage renders with): the INVITE takes the invite
        // enlargement (its figure renders at the big
        // staging), and every other mode takes the dance
        // law — the CELEBRATE and the CLAP play in place
        // at dance staging, and the IDLE (the outro
        // return's standing figure, the still phase, the
        // resting figure) is the same figure in the same
        // spot, so it stands at dance size too. Through
        // v1.1.5 IDLE took the plain measured scale here,
        // and the outro return shrank her to 5/6 for its
        // two seconds before the celebrate grew her back
        // (the user's v1.1.5 report). The feet anchor
        // rides with the scale, as at every load site.
        glView.setSlotEnabled(incoming, true)
        glView.setSlotScale(
            incoming,
            AmyVideoSizing.slotScaleForMode(mode, clip, dancerKey),
        )
        glView.setSlotFeet(incoming, AmyVideoSizing.slotFeetV(clip))
        if (outgoing == null) {
            glView.showSingleSlot(0)
        } else {
            // Freeze the outgoing pose: its texture holds
            // the frame the crossfade starts from. The fade
            // itself is armed, not started — the incoming
            // player's first frame fires it (see the player
            // listeners), so the melt never begins into an
            // empty texture.
            outPlayer.pause()
            pendingSpecialFade.arm(incoming, specialFadeState.value)
        }
        slot0HeldBySpecial = incoming == 0
        specialSlot = incoming
        prevMode = mode
        // v1.1.4 (the user's short-outro rule, 2026-12-10):
        // the CELEBRATE plays exactly ONCE — repeat OFF, so
        // if its phase ever overruns the clip's length the
        // player settles on the clip's final stance frame
        // instead of wrapping into a second round of jumps
        // ("严禁把 celebrate 整条循环重播——那会让她反复跳起
        // 来"). Sustained applause is the clap loop's job,
        // and the clap (like the invite and the idle) keeps
        // REPEAT_MODE_ONE.
        inPlayer.repeatMode = if (mode == AmyVideoMode.CELEBRATE) {
            Player.REPEAT_MODE_OFF
        } else {
            Player.REPEAT_MODE_ONE
        }
        inPlayer.setPlaybackSpeed(1f)
        // v1.0.78: the incoming load closes its slot's
        // first-frame gate; until its frame renders the
        // slot is not drawn (no black box, no stale frame).
        glView.resetSlotFrameGate(incoming)
        inPlayer.setMediaItem(MediaItem.fromUri("asset:///${clip.assetPath}"))
        inPlayer.prepare()
        if (playingState.value) inPlayer.play()
        // First-frame watchdog for THIS load (the standalone
        // effect through v1.1.3 watched playerA only — the
        // load's player is the incoming slot's now): a local
        // asset that cannot produce a frame in this window
        // never will — fall back.
        var waitedMs = 0L
        while (true) {
            val state = inPlayer.playbackState
            if (state == Player.STATE_READY || state == Player.STATE_ENDED) break
            if (waitedMs >= FIRST_FRAME_WATCHDOG_MS) {
                reportFailure("watchdog", slot = incoming, clipName = clip.name)
                break
            }
            kotlinx.coroutines.delay(250)
            waitedMs += 250
        }
        // v1.1.14: the fade guarantee (see
        // fireArmedFadeWhenFramed) — if the incoming
        // player's first-frame callback did not consume the
        // armed fade (the song-start invite is the known
        // case), fire it from here once the slot's gate has
        // opened, BEFORE the park step below can disable
        // the outgoing slot: through v1.1.13 the park ran
        // on schedule regardless, and with the fade never
        // started the stage had no drawable slot at all.
        if (outgoing != null) {
            fireArmedFadeWhenFramed(incoming)
        }
        // Park the outgoing player once the fade has had
        // time to run out — its texture is invisible by
        // then, and its slot closes until its next job.
        if (outgoing != null) {
            kotlinx.coroutines.delay(specialFadeState.value + 300L)
            if (specialSlot != outgoing) {
                outPlayer.clearMediaItems()
                glView.setSlotEnabled(outgoing, false)
            }
        }
        // v1.1.5 (Bug 2): the CELEBRATE reports its own
        // completion — the outro phase machine holds the
        // celebrate phase until the clip has actually
        // played out (see onCelebrateClipEnded). The watch
        // rides this entry, so a mode change cancels it;
        // and a paused song pauses the clip too (the
        // play/pause effect), so the signal simply arrives
        // later — consistent with the phase clock, which is
        // the same song position.
        if (mode == AmyVideoMode.CELEBRATE) {
            while (inPlayer.playbackState != Player.STATE_ENDED) {
                kotlinx.coroutines.delay(250)
            }
            celebrateEndedState.value.invoke()
        }
        }
    }

    // ---- dance entry: front on slot 0, next clip preloaded ----
    LaunchedEffect(mode, clip.name, playerA, playerB) {
        if (mode != AmyVideoMode.DANCE) return@LaunchedEffect
        runDriverGuarded {
        frontSlot = 0
        prevMode = mode
        val start = danceRotation?.current() ?: clip
        frontClip = start
        passStartMs = null
        backLoadTicksLeft = -1
        // v1.1.5 (Bug 1): the renderer may be showing a
        // SPECIAL on slot 1 — the song-start invite, above
        // all: this figure opens every song in DANCE (the
        // LRC is still loading, so no intro boundary exists
        // yet), the invite therefore enters as a
        // dance→special switch onto slot 1, and its park
        // step disables slot 0. In that case the dance
        // RETREATS over the held invite frame, exactly like
        // the slot-0 hold below: no single-slot cut — a
        // crossfade to slot 0 is armed and fires when the
        // dance's first frame lands (slot 0's alpha is 0
        // until then, so the stale texture it holds is
        // never drawn). Otherwise slot 0 is shown singly,
        // as before.
        val holdSlot1 = glView.frontSlot() == 1
        if (holdSlot1) {
            pendingSpecialFade.arm(0, CROSSFADE_MS)
        } else {
            glView.showSingleSlot(0)
        }
        // The dance owns BOTH slots again — stated
        // explicitly (v1.1.5): through v1.1.4 this entry
        // re-enabled only the preload slot, so after the
        // song-start invite's park step had disabled slot 0
        // the shown front slot stayed undrawable and the
        // stage stood empty until the first pass boundary
        // swapped to slot 1 (the user's "开唱后舞者好几秒后
        // 才出现"; with a preload that never readied, the
        // front pass looped invisibly for the whole song).
        // The renderer's show/fade calls now enable their
        // slot by construction (SlotVisibility); these two
        // calls state the dance's ownership outright.
        glView.setSlotEnabled(0, true)
        glView.setSlotEnabled(1, true)
        status.mode = mode
        status.clipName = start.name
        glView.setSlotScale(0, AmyVideoSizing.danceSlotScale(start, dancerKey))
        glView.setSlotFeet(0, AmyVideoSizing.slotFeetV(start))
        playerA.repeatMode = Player.REPEAT_MODE_OFF
        // v1.0.78: song start — slot 0's gate closes until
        // the front clip's first frame renders.
        // v1.1.2 exception: coming from a SPECIAL on slot 0
        // (the invite, above all) the gate stays OPEN — the
        // special's last frame remains on the texture while
        // the dance loads, so the switch reads as the
        // figure retreating into the dance (the layout
        // step-back ramp runs meanwhile, and both states
        // share the one slot-scale law — see
        // AmyVideoSizing.inviteSlotScale) instead of the
        // stage blanking to the backdrop for the load
        // window (the user's "是闪回" report). The gate's
        // own state already says whether a frame exists:
        // a special that never rendered leaves it closed,
        // and the dance's first frame opens it as usual.
        // v1.1.5: the slot-1 hold above takes the same
        // exception — slot 0's gate is not reset while its
        // alpha is 0 awaiting the armed fade.
        if (!holdSlot1 && !slot0HeldBySpecial) {
            glView.resetSlotFrameGate(0)
        }
        slot0HeldBySpecial = false
        playerA.setMediaItem(MediaItem.fromUri("asset:///${start.assetPath}"))
        playerA.prepare()
        val next = danceRotation?.peekNext()
            ?: AmyVideoPack.chainNext(chainPool, start.name)
        backClip = next
        if (next != null) {
            // The preload DEFERS to the steering loop's
            // reload path (the same one a post-swap preload
            // takes). v1.1.5 deferred it only when playerB
            // was the VISIBLE invite (loading here would
            // swap the held frame mid-hold); v1.1.20 defers
            // always: the entry used to prepare BOTH video
            // decoders in the same instant the main audio
            // player and the ceremony's group player were
            // also turning over — exactly the transition
            // contention behind the code1004 errors. One
            // prepare at a time; the tick count outlasts
            // the entry crossfade and the front's spin-up,
            // and the back watchdog stays inert meanwhile
            // (backLoadedUptimeMs = 0). A boundary that
            // somehow beats the preload loops the front
            // pass, as it always has.
            backLoadedUptimeMs = 0L
            backLoadTicksLeft = ENTRY_PRELOAD_DELAY_TICKS
        } else {
            backLoadedUptimeMs = 0L
        }
        // First-frame watchdog on the front player (inline
        // since v1.1.4 — it used to be a standalone effect
        // watching playerA, which is exactly this entry's
        // front; the specials run their own in their entry):
        // a local asset that cannot produce a frame in this
        // window never will — fall back. (The dance's later
        // fronts are covered by the steering loop's stall
        // check and the back watchdog.)
        var waitedMs = 0L
        while (true) {
            val state = playerA.playbackState
            if (state == Player.STATE_READY || state == Player.STATE_ENDED) break
            if (waitedMs >= FIRST_FRAME_WATCHDOG_MS) {
                reportFailure("watchdog", slot = 0, clipName = frontClip.name)
                break
            }
            kotlinx.coroutines.delay(250)
            waitedMs += 250
        }
        // v1.1.14: the fade guarantee for the held-frame
        // retreat above (see fireArmedFadeWhenFramed): the
        // fade back to slot 0 is armed on the dance front's
        // first frame, the same single-callback dependency
        // the song-start invite had. Slot 0's gate is open
        // already on this path (the held special's frames
        // opened it — the gate reset is deliberately
        // skipped), so the guarantee fires as soon as the
        // front is READY and the new pass takes over the
        // texture as its frames land; when the callback
        // fires first (the normal case) this is a no-op.
        // On the plain entry (no hold) nothing is armed
        // for slot 0 and this returns at once.
        fireArmedFadeWhenFramed(0)
        }
    }

    // Play / pause rides the music — the dance's FRONT player,
    // or the current special's player (v1.1.4: whichever slot
    // the specials ping-pong landed on). The back player is
    // always paused except for the moment a swap starts it.
    LaunchedEffect(mode, frontSlot, specialSlot, playing, playerA, playerB) {
        runDriverGuarded {
            val target = if (mode == AmyVideoMode.DANCE) {
                if (frontSlot == 0) playerA else playerB
            } else {
                if (specialSlot == 0) playerA else playerB
            }
            if (playing) target.play() else target.pause()
        }
    }

    // ---- dance steering: the front player dances the plan;
    // at each pass boundary the preloaded back player takes
    // over under a crossfade (v1.0.73). ----
    LaunchedEffect(mode, frontSlot, frontClip.name, beatPeriodS, playerA, playerB) {
        if (mode != AmyVideoMode.DANCE) return@LaunchedEffect
        runDriverGuarded {
        var lastSongPosMs = -1L
        var lastVideoPosMs = -1L
        var frozenSongAdvanceMs = 0L
        while (true) {
            // The post-swap preload: once the crossfade has
            // run out, the old front's texture is invisible —
            // only then may its player be reloaded with the
            // FOLLOWING clip (the rotation's new peek).
            if (backLoadTicksLeft > 0) {
                backLoadTicksLeft--
                if (backLoadTicksLeft == 0) {
                    val following = backClip
                    if (following != null) {
                        val plan = DanceClipWindow.plan(
                            following.accentsS, following.durationS, beatPeriodS, joinLaw,
                        )
                        glView.setSlotScale(
                            1 - frontSlot,
                            AmyVideoSizing.danceSlotScale(following, dancerKey),
                        )
                        glView.setSlotFeet(
                            1 - frontSlot, AmyVideoSizing.slotFeetV(following),
                        )
                        // v1.0.78: same gate discipline as
                        // every load — the reloaded preload's
                        // slot stays gated until the new
                        // clip's seek frame renders (it is
                        // invisible throughout the wait, and
                        // the boundary only swaps to a READY
                        // player, whose frame has landed).
                        glView.resetSlotFrameGate(1 - frontSlot)
                        backPlayer.setMediaItem(
                            MediaItem.fromUri("asset:///${following.assetPath}"),
                        )
                        backPlayer.prepare()
                        if (plan.segments.isNotEmpty()) {
                            backPlayer.seekTo(
                                (plan.segments.first().clipStartS * 1000).toLong(),
                            )
                        }
                        backPlayer.pause()
                        backLoadedUptimeMs = SystemClock.uptimeMillis()
                    }
                }
            }
            // Back watchdog: a preload that never becomes
            // READY is a stuck decoder — fall back rather
            // than swap to a black texture at the boundary.
            if (backClip != null && backLoadedUptimeMs > 0L &&
                backPlayer.playbackState != Player.STATE_READY &&
                SystemClock.uptimeMillis() - backLoadedUptimeMs >
                FIRST_FRAME_WATCHDOG_MS
            ) {
                reportFailure(
                    "watchdog", slot = 1 - frontSlot, clipName = backClip?.name,
                )
                break
            }
            // v1.1.18: rendered-frame watchdog + paused-front
            // self-heal. The position stall check below sees
            // a healthy player even when the GL surface has
            // frozen on its last frame (WHEN_DIRTY callback
            // chain broken — the Shield's frozen Amy with
            // fails=0), and a front player left paused under
            // a playing song reads the same from the sofa.
            // Neither latches: nudge the render / restart the
            // player, count it for diagnostics, dance on.
            if (playingState.value) {
                // v1.1.19: render recovery moved to the
                // all-modes watchdog effect above (with
                // gate escalation); the paused-front heal
                // stays here, where the front player is
                // known.
                if (frontPlayer.playbackState == Player.STATE_READY &&
                    !frontPlayer.isPlaying
                ) {
                    frontPlayer.play()
                    status.renderRecoveries++
                }
            }
            if (playingState.value && frontPlan.segments.isNotEmpty()) {
                val posMs = positionState.value
                val periodMs = beatPeriodS * 1000.0
                val passDurationMs = frontPlan.durationS(beatPeriodS) * 1000.0
                val started = passStartMs
                val passEnded = started != null && posMs >= started + passDurationMs
                val frontEnded =
                    frontPlayer.playbackState == Player.STATE_ENDED
                if (started != null && (passEnded || frontEnded)) {
                    // THE BOUNDARY. The next clip is already
                    // loaded on the back player: start it and
                    // crossfade — the visible player is never
                    // asked to load anything mid-song.
                    val incoming = backClip
                    if (incoming != null &&
                        backPlayer.playbackState == Player.STATE_READY
                    ) {
                        frontPlayer.pause()
                        val inPlan = backPlan
                        if (inPlan != null && inPlan.segments.isNotEmpty()) {
                            backPlayer.setPlaybackSpeed(
                                inPlan.segments.first().speed.toFloat(),
                            )
                        }
                        if (playingState.value) backPlayer.play()
                        glView.beginCrossfade(1 - frontSlot, joinLaw.crossfadeMs)
                        danceRotation?.advance()
                        passStartMs = if (passEnded) {
                            (started + passDurationMs).toLong()
                        } else {
                            (floor(posMs / periodMs) * periodMs).toLong()
                        }
                        frontClip = incoming
                        frontSlot = 1 - frontSlot
                        status.clipName = incoming.name
                        backClip = danceRotation?.peekNext()
                            ?: AmyVideoPack.chainNext(chainPool, incoming.name)
                        backLoadedUptimeMs = 0L
                        backLoadTicksLeft =
                            if (backClip != null) BACK_LOAD_DELAY_TICKS else -1
                        break
                    }
                    // No ready back (a one-clip pool, or a
                    // preload still preparing): loop the front
                    // pass, as the pilot did — the song never
                    // waits on a load.
                    passStartMs = if (passEnded) {
                        (started + passDurationMs).toLong()
                    } else {
                        (floor(posMs / periodMs) * periodMs).toLong()
                    }
                    frontPlayer.seekTo(
                        (frontPlan.segments.first().clipStartS * 1000).toLong(),
                    )
                    if (playingState.value) frontPlayer.play()
                }
                var start = passStartMs
                if (start == null || posMs < start - PASS_RESYNC_TOLERANCE_MS) {
                    // (Re)start the pass on the song's beat
                    // grid — beats fall on whole multiples of
                    // the period from position 0, the same
                    // grid PoseCycle dances to — so accents
                    // land on beats from the very first one.
                    start = (floor(posMs / periodMs) * periodMs).toLong()
                    passStartMs = start
                    frontPlayer.seekTo(
                        (frontPlan.segments.first().clipStartS * 1000).toLong(),
                    )
                }
                val located = frontPlan.locate((posMs - start) / 1000.0, beatPeriodS)
                if (located != null) {
                    // One speed write per actual change: the
                    // segment's sliced speed, bent by the
                    // drift nudge while the video sits off
                    // the plan. v1.0.71: the nudge REPLACES
                    // the pilot's mid-pass seek — on a weak
                    // decoder a seek is a flush plus a
                    // keyframe hunt (a visible stutter),
                    // while a few percent of speed for a
                    // second is invisible and closes the
                    // same drift. Seeks now happen only at
                    // pass starts and on the preload slot,
                    // where they are invisible either way.
                    val segmentSpeed = located.segment.speed.toFloat()
                    val expectedMs = (located.clipPositionS * 1000).toLong()
                    val driftMs = frontPlayer.currentPosition - expectedMs
                    val nudge = when {
                        driftMs > DRIFT_NUDGE_DEADBAND_MS -> 1f - DRIFT_NUDGE_FRACTION
                        driftMs < -DRIFT_NUDGE_DEADBAND_MS -> 1f + DRIFT_NUDGE_FRACTION
                        else -> 1f
                    }
                    val appliedSpeed = segmentSpeed * nudge
                    if (abs(frontPlayer.playbackParameters.speed - appliedSpeed) > 0.01f) {
                        frontPlayer.setPlaybackSpeed(appliedSpeed)
                    }
                    status.speed = appliedSpeed
                    // Stall check: the song is advancing but
                    // the FRONT video position is frozen solid
                    // while the player claims to be ready —
                    // treat it as a decoder stall and fall
                    // back. (The back player is intentionally
                    // paused and never stall-checked.)
                    if (frontPlayer.playbackState == Player.STATE_READY &&
                        frontPlayer.isPlaying
                    ) {
                        if (lastSongPosMs >= 0 && posMs > lastSongPosMs &&
                            abs(frontPlayer.currentPosition - lastVideoPosMs) <=
                            STALL_VIDEO_EPSILON_MS
                        ) {
                            frozenSongAdvanceMs += posMs - lastSongPosMs
                            if (frozenSongAdvanceMs >= STALL_SONG_ADVANCE_MS) {
                                reportFailure(
                                    "stall", slot = frontSlot,
                                    clipName = frontClip.name,
                                )
                            }
                        } else {
                            frozenSongAdvanceMs = 0L
                        }
                        lastSongPosMs = posMs
                        lastVideoPosMs = frontPlayer.currentPosition
                    }
                }
            }
            kotlinx.coroutines.delay(SYNC_TICK_MS)
        }
        }
    }

    // Render parameters ride composition (the invite step
    // grows the figure; the ceremony fades it).
    glView.setRenderParams(
        reflectionDepthFraction =
            if (heightDp.value > 0f) reflectionDepthDp.value / heightDp.value else 0f,
        reflectionTopAlpha = reflectionTopAlpha,
        globalAlpha = globalAlpha,
    )

    val frameWidthDp = SpotlightGeom.dancerWidthDp(heightDp.value).dp
    // v1.0.73: the video box NEVER resizes mid-song — it is
    // the scale-1 box (VIDEO_FIGURE_SCALE off the caller's
    // height, the wider VIDEO_CANVAS_ASPECT so a scaled-up
    // clip's widest gesture still fits inside the canvas),
    // and each clip's figureScale is applied to its texture
    // inside the GL pass (see AmyVideoSizing), feet on the
    // same baseline via the same offset. In v1.0.72 the
    // per-clip factor multiplied THIS box, so every chain
    // switch relaid out the AndroidView (and churned its
    // surface) at the very moment the eye was watching. The
    // outer box (the zone's reservation) and the pool/shadow
    // inside it keep the unscaled geometry — they key off
    // the zone, not the figure.
    val videoHeightDp = heightDp * VIDEO_FIGURE_SCALE
    val videoWidthDp = (videoHeightDp.value * VIDEO_CANVAS_ASPECT).dp
    val videoReflectionDepthDp = reflectionDepthDp * VIDEO_FIGURE_SCALE
    Box(
        modifier = modifier.width(frameWidthDp).height(heightDp + reflectionDepthDp),
    ) {
        // The pool and the contact shadow: the frame system's
        // own draw modifiers, in its own order (light, then
        // the dark the feet press into it), under the surface
        // — the keyed-out pixels let them show through.
        Box(
            modifier = Modifier
                .spotlightPool(alphaScale = globalAlpha * spotlightAlphaScale)
                .contactShadow(alphaScale = globalAlpha)
                .width(frameWidthDp)
                .height(heightDp)
                .align(Alignment.TopCenter),
        )
        AndroidView(
            factory = { glView },
            update = { view ->
                // v1.1.16: quality-tier knobs ride the
                // update pass so a tier change mid-song
                // takes effect without recreating the view.
                view.renderScale = glRenderScale
                view.setReflectionEnabled(reflectionEnabled)
            },
            modifier = Modifier
                .width(videoWidthDp)
                .height(videoHeightDp + videoReflectionDepthDp)
                .align(Alignment.TopCenter)
                .offset(y = heightDp - videoHeightDp)
                // v1.1.16: the GL surface must never become a
                // D-pad focus target (see AmyGlView).
                .focusProperties { canFocus = false },
        )
    }
}

/**
 * The video figure's size relative to the frame figure
 * (v1.0.71): chosen so Amy's STANDING height on stage is
 * the same on video as on frames. Measured off the shipped
 * art: her standing frame PNG's figure fills 502/600 =
 * 0.837 of its box height, while in the video frame her
 * standing figure (the idle clip — the pack's unified
 * baseline) fills ≈0.879 of the frame height: the wide-shot
 * clips carry more headroom, so the video box runs at
 * 0.952 of the frame box to land her at the same on-stage
 * height. (A first flat guess of 0.88 overshot — she read
 * visibly smaller than frame Amy.)
 * Applied inside [AmyVideoFigure] to the figure box only:
 * the height scales by this factor, the GL reflection
 * scales in the same unit, and the figure is offset so her
 * feet stay on the zone's foot baseline. The frame dancers
 * keep their size exactly, and the spotlight pool / contact
 * shadow geometry is NOT scaled (they key off the zone).
 * Tune this number after a look on the real stage.
 *
 * v1.0.72 multiplied each clip's own measured figureScale
 * into this box as well; v1.0.73 keeps this constant as the
 * only box factor and moves the per-clip factor into the
 * GL draw (see [AmyVideoSizing]) — same rendered figure
 * heights, but the box (and its surface) no longer resizes
 * at chain switches.
 */
const val VIDEO_FIGURE_SCALE = 0.952f

/** The runtime clips' pixel size (v1.0.71): they ship
 *  downscaled to this from the 704×1104 pack masters — the
 *  stage displays her at roughly this size, and the smaller
 *  frames are what the weak tablet decoder can chew. The
 *  masters on disk stay untouched. */
const val VIDEO_CLIP_WIDTH_PX = 512
const val VIDEO_CLIP_HEIGHT_PX = 800

/** The runtime clips' aspect, [VIDEO_CLIP_WIDTH_PX] /
 *  [VIDEO_CLIP_HEIGHT_PX]. */
const val VIDEO_CLIP_ASPECT = 512f / 800f

/**
 * The GL canvas's aspect (v1.0.73): wider than the clips'
 * own aspect, so a clip drawn at its figureScale (up to
 * 1.242 for slow-08) keeps even its widest gesture inside
 * the canvas — measured off the shipped assets, the worst
 * case (fast-01: figure extent 0.922 of the frame width ×
 * scale 1.163 = 1.072) stays inside the canvas's 1.125
 * headroom (0.72 ÷ 0.64). The canvas still fits the dancer
 * zone: 0.952 × 0.72 ≈ 0.685 of the figure height, under
 * the zone's 0.78. The texture is drawn centred in the
 * canvas; the side margins are keyed-out transparency.
 */
const val VIDEO_CANVAS_ASPECT = 0.72f

/** The dance switch's crossfade (v1.0.73; v1.1.0: 300 ms —
 *  the user's ~0.3 s blend between clips): long enough to
 *  hide the choreography cut, short enough to stay a cut. */
const val CROSSFADE_MS = 300L

/** The default special-to-special crossfade (v1.1.4): the
 *  outro show's switches (return→celebrate, celebrate→
 *  clap) melt over this; the slow RETURN itself passes
 *  Ceremony.RETURN_FADE_MS instead — see
 *  [AmyVideoFigure]'s specialFadeMs. */
const val SPECIAL_CROSSFADE_MS = 500L

/**
 * A pending special crossfade (v1.1.4) is armed state held
 * by [FadeArbiter] since v1.1.14: a switch arms it with the
 * incoming slot and the fade's duration, and the fade
 * starts once the incoming texture holds a real frame —
 * before that the gate keeps the slot undrawn and there
 * is nothing to fade TO. The fire decision is the
 * arbiter's exactly-once consume, taken by the incoming
 * player's rendered-first-frame callback (the fast path)
 * or by the loading entry's guarantee loop below,
 * whichever gets there first.
 */

/** Ticks of the 50 ms sync loop the outgoing player waits
 *  after a swap before it is reloaded as the next preload
 *  (8 ticks = 400 ms > the 300 ms crossfade). */
private const val BACK_LOAD_DELAY_TICKS = 8

/** v1.1.5: ticks the dance entry's preload waits when the
 *  entry holds a special's frame on slot 1 (the song-start
 *  invite): the reload must not replace the visible invite
 *  texture until the entry crossfade — armed on the dance
 *  front's first frame, itself a few hundred ms into the
 *  load — has run out. 24 ticks = 1.2 s, comfortably past
 *  a local asset's first frame plus the 300 ms fade. */
private const val ENTRY_PRELOAD_DELAY_TICKS = 24

/** How long the first frame may take before the session
 *  falls back to frames (local assets: generous). */
private const val FIRST_FRAME_WATCHDOG_MS = 8_000L

/** The dance sync loop's tick. */
private const val SYNC_TICK_MS = 50L

/** v1.1.14: how long the driver entries' fade guarantee
 *  waits for the incoming slot's first frame before
 *  giving up and leaving the arm to a late callback (see
 *  fireArmedFadeWhenFramed in AmyVideoFigure) — the same
 *  generous bound as the first-frame watchdog: a local
 *  asset that cannot produce a frame in this window is
 *  not about to. */
private const val FADE_GUARANTEE_MS = FIRST_FRAME_WATCHDOG_MS

/** v1.1.14: the fade guarantee's poll interval — the
 *  dance sync loop's tick: fine enough that the fired
 *  fade lands within a frame or two of the gate opening,
 *  coarse enough to cost nothing while it waits. */
private const val FADE_GUARANTEE_POLL_MS = SYNC_TICK_MS

/** Drift inside this deadband is left alone; past it the
 *  speed nudge takes over (v1.0.71 — there is no mid-pass
 *  seek any more). */
private const val DRIFT_NUDGE_DEADBAND_MS = 100L

/** How hard the drift nudge bends the segment speed
 *  (8%: closes ~80ms of drift per second, invisibly). */
private const val DRIFT_NUDGE_FRACTION = 0.08f

/** A song position this far BEFORE the pass start means the
 *  pass plan no longer applies (a seek backwards). */
private const val PASS_RESYNC_TOLERANCE_MS = 300L

/** Video movement at or below this counts as frozen for the
 *  stall check. */
private const val STALL_VIDEO_EPSILON_MS = 20L

/** Song advance with a frozen video that counts as a stall. */
private const val STALL_SONG_ADVANCE_MS = 1_500L

/**
 * The keying surface: a [GLSurfaceView] with an alpha-capable
 * config, sitting ON TOP of the window's own surface
 * (z-order on top) so the Compose-drawn pool and shadow
 * beneath the dancer zone show through wherever the shader
 * keys the green away. The renderer draws figure + reflection
 * in one pass per texture slot; the surface's pixels outside
 * the figure are fully transparent.
 *
 * The z-order choice is load-bearing (v1.0.71): the pilot
 * shipped with the media-overlay z-order call, which moves
 * the surface into the compositor's media-overlay layer —
 * on the user's Note10+ that layer is a hardware overlay
 * plane that composites WITHOUT per-pixel alpha, so every
 * keyed pixel displayed as its raw RGB (the clear colour:
 * opaque black) and Amy danced inside a solid black
 * rectangle. Z-order on top keeps the surface in the normal
 * blended layer stack, where the compositor honours the
 * per-pixel alpha the shader writes. (The default z-order
 * would be wrong the other way: the surface would sit
 * BEHIND the window behind a punched hole, and the pool and
 * shadow drawn into the window inside that hole would be
 * erased by the punch.) The rest of the transparency chain
 * was already correct and is unchanged: an RGBA8888 EGL
 * config, a TRANSLUCENT holder format, a (0,0,0,0) clear,
 * and the shader writing a real alpha per pixel.
 */
class AmyGlView(context: Context) : GLSurfaceView(context) {

    private val renderer = ChromaKeyRenderer(
        onTexturesReady = { textures -> onTexturesReady?.invoke(textures) },
        // v1.1.16: WHEN_DIRTY rendering — a fresh video
        // frame (or an in-progress fade) asks for the next
        // draw; an idle surface draws nothing at all.
        onFrameAvailable = { requestRender() },
    )

    /** v1.1.16 quality tiers: render the surface at this
     *  fraction of the view's pixel size and let the
     *  compositor upscale — the chroma shader's fill cost
     *  scales with the square of this on weak GPUs. */
    var renderScale: Float = 1f
        set(value) {
            field = value.coerceIn(0.25f, 1f)
            applyFixedSize()
        }

    private var lastFixedW = -1
    private var lastFixedH = -1

    private fun applyFixedSize() {
        val w = width
        val h = height
        if (w <= 0 || h <= 0) return
        val sw = (w * renderScale).toInt().coerceAtLeast(1)
        val sh = (h * renderScale).toInt().coerceAtLeast(1)
        if (sw == lastFixedW && sh == lastFixedH) return
        lastFixedW = sw
        lastFixedH = sh
        holder.setFixedSize(sw, sh)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        applyFixedSize()
    }

    /** v1.1.16: the minimal tier drops the mirror
     *  reflection pass entirely. */
    fun setReflectionEnabled(enabled: Boolean) {
        // v1.1.19: change-only — the AndroidView update
        // pass calls this on every recomposition, and an
        // unconditional requestRender kept the GL thread
        // redrawing behind the stage for nothing.
        if (renderer.reflectionEnabled == enabled) return
        renderer.reflectionEnabled = enabled
        requestRender()
    }

    /** v1.1.18: rendered-frame evidence for the driver's
     *  watchdog and the diagnostics line (see
     *  [RenderWatchdog]). */
    val drawCount: Long get() = renderer.drawCount.get()
    val lastDrawUptimeMs: Long get() = renderer.lastDrawUptimeMs.get()

    /** v1.1.18: the render heartbeat. WHEN_DIRTY drawing
     *  hangs off a single chain — frame-available callback
     *  → main handler → requestRender → draw →
     *  updateTexImage — and one break freezes the figure
     *  on its last frame while the player plays on (the
     *  Shield's frozen Amy, fails=0: the position-based
     *  stall check sees a healthy player). While the
     *  driver enables this (figure composed, song
     *  playing), a Choreographer tick guarantees a draw at
     *  least every [HEARTBEAT_MS]: the draw consumes the
     *  SurfaceTexture queue (unblocking a wedged producer)
     *  and repaints whatever frame is current, so a broken
     *  callback chain heals within a frame or two instead
     *  of freezing the stage. 30 Hz floor, not continuous
     *  rendering: the video is 24 fps, and the fade
     *  continuation still requests its own frames. */
    private var heartbeatEnabled = false
    private val heartbeatCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!heartbeatEnabled) return
            val ageMs = SystemClock.uptimeMillis() -
                renderer.lastDrawUptimeMs.get()
            if (ageMs >= HEARTBEAT_MS) requestRender()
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

    companion object {
        /** Heartbeat draw floor while playing (see
         *  [setHeartbeatEnabled]). */
        const val HEARTBEAT_MS = 33L
    }

    /** Fires (on the GL thread) whenever the renderer has
     *  fresh SurfaceTextures for the players to draw into:
     *  index 0 is the specials / first-front slot, index 1
     *  the dance preload slot. */
    var onTexturesReady: ((Array<SurfaceTexture>) -> Unit)? = null

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        holder.setFormat(PixelFormat.TRANSLUCENT)
        setZOrderOnTop(true)
        setRenderer(renderer)
        // v1.1.16: draw only when a frame arrives or state
        // changes — the 60 Hz continuous redraw competed
        // with the Compose layers for GPU time on the
        // Shield and is pure waste on a cheap box.
        renderMode = RENDERMODE_WHEN_DIRTY
        // v1.1.16: never take D-pad focus. Through v1.1.15
        // the GL view was focusable; an Up press from the
        // control bar could land focus here — no indicator,
        // no action, a remote that looks dead.
        isFocusable = false
        isFocusableInTouchMode = false
    }

    fun setRenderParams(
        reflectionDepthFraction: Float,
        reflectionTopAlpha: Float,
        globalAlpha: Float,
    ) {
        renderer.reflectionDepthFraction = reflectionDepthFraction
        renderer.reflectionTopAlpha = reflectionTopAlpha
        renderer.globalAlpha = globalAlpha
        requestRender()
    }

    /** The GL draw scale for one texture slot (the clip's
     *  measured figureScale, via [AmyVideoSizing]). Set when
     *  a clip is loaded into the slot — while it is
     *  invisible, or already correct. Queued onto the GL
     *  thread: the renderer reads the plain arrays there. */
    fun setSlotScale(slot: Int, scale: Float) {
        queueEvent { renderer.setSlotScale(slot, scale) }
        requestRender()
    }

    /** The foot-baseline v for one texture slot (the
     *  clip's measured feetV, via [AmyVideoSizing]): the
     *  renderer anchors the slot's sampling on the feet
     *  row so the boots meet the stage baseline and their
     *  reflection. Set with the slot's scale, at load. */
    fun setSlotFeet(slot: Int, feetV: Float) {
        queueEvent { renderer.setSlotFeet(slot, feetV) }
        requestRender()
    }

    /** Whether a slot may be drawn at all (slot 1 only
     *  exists while the dance ping-pong owns it). */
    fun setSlotEnabled(slot: Int, enabled: Boolean) {
        queueEvent { renderer.setSlotEnabled(slot, enabled) }
        requestRender()
    }

    /** v1.0.78: close a slot's first-frame gate — the
     *  driver calls this at every media load into the
     *  slot's player; the slot stays undrawn until the new
     *  item's first frame renders (see [SlotFrameGate]).
     *  A plain atomic write on the renderer, safe from the
     *  main thread — no GL queue hop, so the gate is shut
     *  before the load can produce a frame. */
    fun resetSlotFrameGate(slot: Int) {
        renderer.resetSlotFrameGate(slot)
        requestRender()
    }

    /** v1.0.78: open a slot's first-frame gate — the
     *  driver calls this from the slot player's
     *  rendered-first-frame callback. */
    fun markSlotFrameRendered(slot: Int) {
        renderer.markSlotFrameRendered(slot)
        requestRender()
    }

    /** v1.1.14: has [slot]'s current load rendered a first
     *  frame yet (its first-frame gate is open)? A plain
     *  atomic read on the renderer, safe from the main
     *  thread — no GL queue hop — so the driver entries'
     *  fade guarantee can poll it (see
     *  fireArmedFadeWhenFramed). */
    fun slotFrameRendered(slot: Int): Boolean =
        renderer.slotFrameRendered(slot)

    /** v1.1.19: watchdog escalation (see renderer). */
    fun forceOpenSlotGates() {
        renderer.forceOpenSlotGates()
        requestRender()
    }

    /** v1.1.19: gate states for diagnostics. */
    fun gateStates(): String = renderer.gateStates()

    /** Show exactly one slot, cancelling any crossfade. */
    fun showSingleSlot(slot: Int) {
        renderer.showSingleSlot(slot)
        requestRender()
    }

    /** The slot the renderer currently treats as its front
     *  (v1.1.4): the specials entry reads it to find the
     *  outgoing slot when a dance hands over. */
    fun frontSlot(): Int = renderer.frontSlot()

    /** Begin a texture crossfade to [slot] over
     *  [durationMs] (v1.0.73: the dance's pass-boundary
     *  switch, at the [CROSSFADE_MS] default; v1.1.4: the
     *  specials' switches pass their own fade — the outro
     *  return's slow melt above all). */
    fun beginCrossfade(slot: Int, durationMs: Long = CROSSFADE_MS) {
        renderer.beginCrossfade(slot, durationMs)
        requestRender()
    }
}

/**
 * The chroma-key renderer: samples the video textures, cuts
 * the green screen by chroma distance (luma-independent, so
 * shadows on the backdrop don't tear), despills the fringe,
 * and draws each figure's mirror under the foot baseline in
 * the same pass — the reflection is the same texture sampled
 * back upward, faded by a per-vertex alpha that melts from
 * [reflectionTopAlpha] at the baseline to nothing at the
 * band's bottom edge (StageFloor's reflection law).
 *
 * v1.0.73: TWO texture slots for the dance ping-pong. Each
 * slot has its own SurfaceTexture, transform matrix and
 * draw scale (its clip's figureScale — the figure is scaled
 * around the foot baseline inside the draw, so the view
 * itself never resizes). A crossfade blends the outgoing
 * slot down and the incoming slot up over [CROSSFADE_MS];
 * outside a fade exactly one slot is visible.
 *
 * v1.0.78: a slot is drawn only once its current load has
 * rendered a first frame ([SlotFrameGate]) — before that
 * the sampled texture reads black, which the shader cannot
 * key (black's chroma is far from the key green), so the
 * quad painted opaque black for the player's spin-up and
 * load window on cold opens and song starts alike. The
 * driver closes the gate at every media load; the player's
 * rendered-first-frame callback (backed by the texture's
 * frame-available callback) opens it, and the slot fades
 * in over [SlotFrameGate.APPEAR_FADE_MS] through the slot
 * alpha that feeds uGlobalAlpha.
 */
private class ChromaKeyRenderer(
    private val onTexturesReady: (Array<SurfaceTexture>) -> Unit,
    private val onFrameAvailable: () -> Unit,
) : GLSurfaceView.Renderer {

    @Volatile var reflectionDepthFraction: Float = 0f
    @Volatile var reflectionEnabled: Boolean = true
    @Volatile var reflectionTopAlpha: Float = 0.75f
    @Volatile var globalAlpha: Float = 1f

    /** v1.1.18: rendered-frame evidence (see
     *  [RenderWatchdog]) — written on the GL thread,
     *  read by the driver watchdog and diagnostics. */
    val drawCount = AtomicLong(0L)
    val lastDrawUptimeMs = AtomicLong(0L)
    val lastFrameAvailableUptimeMs = AtomicLong(0L)

    private val slotScales = floatArrayOf(1f, 1f)
    // Per-slot foot baselines (texture v of the feet row):
    // the wide-shot clips keep a green margin below the
    // boots, so each slot's sampling is anchored on its
    // own clip's measured feet row (v1.0.73). Defaults to
    // the pack median until a clip load sets it.
    private val slotFeet = floatArrayOf(
        AmyVideoSizing.DEFAULT_FEET_V.toFloat(),
        AmyVideoSizing.DEFAULT_FEET_V.toFloat(),
    )
    // Slot 0 is the workhorse (specials + first dance front)
    // and always draws; slot 1 exists only while the dance
    // ping-pong owns it.
    // v1.1.5: the enabled flags, the front and the crossfade
    // resolution live in the pure SlotVisibility class —
    // unit-tested on the JVM — whose one law is that a slot
    // the stage is told to SHOW is drawable (see its doc:
    // the v1.1.4 defect where the song-start invite's park
    // step disabled the dance's slot 0 and the dance entry
    // showed it without re-enabling it, leaving the stage
    // empty for seconds after the singing started).
    private val visibility = SlotVisibility(SLOT_COUNT)

    // v1.0.78 first-frame gate (see SlotFrameGate): the
    // uptime each slot's CURRENT LOAD rendered its first
    // frame, 0 = none for this load yet. The driver closes
    // a slot's gate at every media load into its player
    // (resetSlotFrameGate); the player's rendered-first-
    // frame callback and the texture's frame-available
    // callback open it (markSlotFrameRendered). Written
    // from the main thread, read on the GL thread every
    // frame; also reset whenever onSurfaceCreated mints
    // fresh textures.
    private val slotFirstFrameUptimeMs = AtomicLongArray(SLOT_COUNT)
    private val frameCallbackHandler = Handler(Looper.getMainLooper())

    /** v1.0.78: close [slot]'s first-frame gate — a new
     *  item is loading into its player, and whatever frame
     *  the texture still holds belongs to the previous
     *  item. The slot stays undrawn until the new item's
     *  first frame is rendered. */
    fun resetSlotFrameGate(slot: Int) {
        slotFirstFrameUptimeMs.set(slot, 0L)
    }

    /** v1.0.78: open [slot]'s first-frame gate — its
     *  player rendered the loaded item's first frame.
     *  Latched: only the first signal after a reset opens
     *  the gate, so a re-fired callback (the player can
     *  report a first frame again after a seek) never
     *  restarts the fade mid-song. */
    fun markSlotFrameRendered(slot: Int) {
        slotFirstFrameUptimeMs.compareAndSet(
            slot, 0L, SystemClock.uptimeMillis(),
        )
    }

    /** v1.1.14: whether [slot]'s current load has rendered
     *  a first frame (its gate stands open) — the state the
     *  draw loop's gate factor derives from, exposed for
     *  the driver's fade guarantee. */
    fun slotFrameRendered(slot: Int): Boolean =
        slotFirstFrameUptimeMs.get(slot) > 0L

    /** v1.1.19: watchdog escalation — force both gates
     *  open. A shut gate behind a playing, READY front
     *  player can never reopen itself if its opening
     *  signal was lost; requestRender alone draws
     *  nothing (drewAny stays false, lastDraw never
     *  stamps, recovery counts forever). Forcing the
     *  gate lets the next draw consume the texture
     *  queue, which is also what unblocks a wedged
     *  producer. */
    fun forceOpenSlotGates() {
        val now = SystemClock.uptimeMillis()
        for (slot in 0 until SLOT_COUNT) {
            slotFirstFrameUptimeMs.compareAndSet(slot, 0L, now)
        }
    }

    /** v1.1.19: gate states for diagnostics, e.g. "01". */
    fun gateStates(): String = buildString {
        for (slot in 0 until SLOT_COUNT) {
            append(if (slotFirstFrameUptimeMs.get(slot) > 0L) '1' else '0')
        }
    }

    // Crossfade state lives in [visibility] (touched from
    // the main thread via the setters, resolved on the GL
    // thread each frame).

    /** The current front slot (read by the driver on the
     *  main thread — a plain volatile read). */
    fun frontSlot(): Int = visibility.frontSlot

    fun setSlotScale(slot: Int, scale: Float) {
        slotScales[slot] = scale
    }

    fun setSlotFeet(slot: Int, feetV: Float) {
        slotFeet[slot] = feetV
    }

    fun setSlotEnabled(slot: Int, enabled: Boolean) {
        visibility.setEnabled(slot, enabled)
    }

    fun showSingleSlot(slot: Int) {
        visibility.showSingleSlot(slot)
    }

    fun beginCrossfade(toSlot: Int, durationMs: Long = CROSSFADE_MS) {
        visibility.beginCrossfade(
            toSlot,
            durationMs,
            SystemClock.uptimeMillis(),
        )
    }

    private var program = 0
    private val textureIds = IntArray(SLOT_COUNT)
    private val surfaceTextures = arrayOfNulls<SurfaceTexture>(SLOT_COUNT)
    private val textureMatrices = Array(SLOT_COUNT) { FloatArray(16) }
    private val vertices: FloatBuffer = ByteBuffer
        .allocateDirect(VERTEX_COUNT * FLOATS_PER_VERTEX * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    // v1.0.71: the vertex data lives in a preallocated array
    // (the pilot allocated a fresh FloatArray every frame —
    // pure GC churn on the weak tablet), and the shader
    // locations are looked up ONCE when the program is built
    // (the pilot re-queried all seven every frame).
    private val vertexData = FloatArray(VERTEX_COUNT * FLOATS_PER_VERTEX)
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
        val textures = IntArray(SLOT_COUNT)
        GLES20.glGenTextures(SLOT_COUNT, textures, 0)
        val ready = Array(SLOT_COUNT) { slot ->
            textureIds[slot] = textures[slot]
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureIds[slot])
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
            surfaceTextures[slot]?.release()
            val texture = SurfaceTexture(textureIds[slot])
            texture.setDefaultBufferSize(CLIP_WIDTH_PX, CLIP_HEIGHT_PX)
            surfaceTextures[slot] = texture
            // v1.1.19: the gate state SURVIVES surface
            // recreation. Through v1.1.18 a recreated
            // surface closed both gates; the paused
            // preload slot then had no signal that could
            // ever reopen its gate (no frame queues while
            // paused), and a front slot whose frame-
            // available callback was lost stayed shut for
            // a whole pass — the dancer vanished with
            // fails=0 while the watchdog's requestRender
            // drew nothing behind the shut gate (Shield
            // 2026-12-27: rec=15, rnd age 13 s, empty
            // stage). A preserved-open gate may sample
            // the fresh texture's empty first instant;
            // the playing front queues a real frame
            // within a frame or two, and the preload's
            // crossfade covers its first queued frame.
            // The identity check below still keeps a
            // stale callback from the replaced texture
            // from touching the fresh one.
            texture.setOnFrameAvailableListener(
                { delivered ->
                    if (delivered === surfaceTextures[slot]) {
                        lastFrameAvailableUptimeMs.set(
                            SystemClock.uptimeMillis(),
                        )
                        markSlotFrameRendered(slot)
                        onFrameAvailable()
                    }
                },
                frameCallbackHandler,
            )
            texture
        }
        onTexturesReady(ready)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        if (program == 0) return
        val nowMs = SystemClock.uptimeMillis()
        // v1.1.18: stamp rendered frames that actually
        // consumed a texture (see RenderWatchdog) — a draw
        // where every slot is gated shut consumes nothing
        // and must not read as healthy to the heartbeat.
        var drewAny = false
        // Outgoing slot first, incoming over it — during a
        // crossfade both are mid-blend; outside one, exactly
        // one slot has alpha 1 and the other is skipped.
        // (The order and the alphas come from [visibility],
        // which also completes a finished fade.)
        for (slot in visibility.drawOrder()) {
            if (!visibility.isEnabled(slot)) continue
            val alpha = visibility.slotAlpha(slot, nowMs)
            if (alpha <= 0f) continue
            // v1.0.78 first-frame gate (see SlotFrameGate):
            // a slot whose CURRENT LOAD has not rendered a
            // frame yet is NOT drawn — sampling its texture
            // before that reads black (or, after a swap, a
            // frame that is not the new item's), and black's
            // chroma sits far from the key green, so the
            // shader would paint the quad opaque black (the
            // cold-open / song-start black box: the front
            // slot was drawn at full alpha for the second or
            // two the player needed to spin up and load).
            // The factor also fades the slot in over
            // APPEAR_FADE_MS once the first frame lands,
            // through the same slot alpha that feeds
            // uGlobalAlpha. Both draw paths share this loop:
            // the specials' single slot and the dance's
            // ping-pong slots alike.
            val gate = SlotFrameGate.alphaFactor(
                slotFirstFrameUptimeMs.get(slot), nowMs,
            )
            if (gate <= 0f) continue
            val texture = surfaceTextures[slot] ?: continue
            // v1.1.21: an open gate is not proof of a frame.
            // The watchdog force-opens gates (gf=) when the
            // opening signal was lost — but when the
            // producer is truly wedged and NO frame was
            // ever queued, sampling the empty texture reads
            // black, black's chroma sits far from the key
            // green, and the quad paints opaque black (the
            // Shield 2026-12-29 black rectangle: gf=3,
            // g=01, rnd age 13 s). SurfaceTexture's
            // timestamp stays 0 until updateTexImage
            // consumes a real frame; a slot with no frame
            // consumed draws nothing — failure stays
            // transparent, never a black box on stage.
            texture.updateTexImage()
            if (texture.timestamp == 0L) continue
            drawSlot(slot, texture, alpha * gate)
            drewAny = true
            // v1.1.16 (WHEN_DIRTY): a crossfade or the
            // appear-fade in progress needs the next frame
            // even between video frames — keep drawing
            // until the blend settles, then go quiet.
            if ((alpha > 0f && alpha < 1f) || (gate > 0f && gate < 1f)) {
                onFrameAvailable()
            }
        }
        if (drewAny) {
            drawCount.incrementAndGet()
            lastDrawUptimeMs.set(nowMs)
        }
    }

    /** Draw one slot's figure + reflection, keyed, at the
     *  slot's own figure scale around the foot baseline. */
    private fun drawSlot(slot: Int, texture: SurfaceTexture, slotAlpha: Float) {
        texture.updateTexImage()
        texture.getTransformMatrix(textureMatrices[slot])

        // Geometry in NDC: the view is figure height +
        // reflection depth tall; the figure fills the top
        // figure-height share at scale 1. The slot's scale
        // grows/shrinks the figure around the foot baseline
        // (its bottom edge), and the reflection mirrors the
        // SCALED figure into the fixed band below the
        // baseline — it samples proportionally less of the
        // texture (depthFraction ÷ scale), so its fade still
        // melts to zero exactly at the band's bottom edge.
        val depthFraction = reflectionDepthFraction.coerceAtLeast(0f)
        val figureShare = 1f / (1f + depthFraction)
        val baselineY = 1f - 2f * figureShare
        val topAlpha = reflectionTopAlpha
        val scale = slotScales[slot]
        // Feet anchoring (v1.0.73): the clip's feet sit
        // slotFeet[slot] above the texture's bottom edge
        // (green margin below the boots), so the sampling
        // window shifts up by that much — the feet row
        // lands exactly ON the baseline, and the reflection
        // mirrors from the same row instead of from the
        // texture's bottom. The window's span is unchanged
        // (v runs feet..feet+1; past 1 clamps to the top
        // backdrop row, which keys out), so the figure's
        // on-stage size does not move — she only stops
        // floating above her own reflection.
        val feet = slotFeet[slot]
        // The texture is drawn centred in the wider canvas:
        // its half-extent in NDC is the aspect ratio of
        // canvas to texture, times the slot scale.
        val halfExtent = (VIDEO_CLIP_ASPECT / VIDEO_CANVAS_ASPECT) * scale
        val figureTop = baselineY + 2f * figureShare * scale
        val bandBottom = baselineY - 2f * (1f - figureShare)
        val reflectionV = if (scale > 0f) depthFraction / scale else depthFraction
        // (x, y, u, v, fade) per vertex, triangle strips:
        // figure first (fade 1 throughout), then its mirror —
        // v sampled back up from the FEET row at the
        // baseline, alpha melting to zero at the band's
        // bottom edge.
        val data = vertexData
        var i = 0
        // figure: BL, BR, TL, TR
        data[i++] = -halfExtent; data[i++] = baselineY; data[i++] = 0f; data[i++] = feet; data[i++] = 1f
        data[i++] = halfExtent; data[i++] = baselineY; data[i++] = 1f; data[i++] = feet; data[i++] = 1f
        data[i++] = -halfExtent; data[i++] = figureTop; data[i++] = 0f; data[i++] = feet + 1f; data[i++] = 1f
        data[i++] = halfExtent; data[i++] = figureTop; data[i++] = 1f; data[i++] = feet + 1f; data[i++] = 1f
        // reflection: BL, BR, TL, TR (TL/TR sit ON the
        // baseline, at the figure's FEET row)
        data[i++] = -halfExtent; data[i++] = bandBottom; data[i++] = 0f; data[i++] = feet + reflectionV; data[i++] = 0f
        data[i++] = halfExtent; data[i++] = bandBottom; data[i++] = 1f; data[i++] = feet + reflectionV; data[i++] = 0f
        data[i++] = -halfExtent; data[i++] = baselineY; data[i++] = 0f; data[i++] = feet; data[i++] = topAlpha
        data[i++] = halfExtent; data[i++] = baselineY; data[i++] = 1f; data[i++] = feet; data[i++] = topAlpha
        vertices.position(0)
        vertices.put(data)
        vertices.position(0)

        GLES20.glUseProgram(program)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureIds[slot])
        GLES20.glUniform1i(uTexLoc, 0)
        GLES20.glUniformMatrix4fv(uTexMatrixLoc, 1, false, textureMatrices[slot], 0)
        GLES20.glUniform3f(uKeyColorLoc, KEY_RED, KEY_GREEN, KEY_BLUE)
        GLES20.glUniform1f(uGlobalAlphaLoc, globalAlpha * slotAlpha)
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
        if (depthFraction > 0f && reflectionEnabled) {
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 4, 4)
        }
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
        /** The renderer's texture slots: 0 = specials /
         *  first dance front, 1 = dance preload / next
         *  front (v1.0.73). */
        const val SLOT_COUNT = 2

        /** The runtime frame size (every clip ships at
         *  [VIDEO_CLIP_WIDTH_PX]×[VIDEO_CLIP_HEIGHT_PX] —
         *  downscaled from the 704×1104 pack masters,
         *  v1.0.71). */
        const val CLIP_WIDTH_PX = VIDEO_CLIP_WIDTH_PX
        const val CLIP_HEIGHT_PX = VIDEO_CLIP_HEIGHT_PX

        /** The packaged green, #0af20a, per channel — the
         *  single source is [ChromaKeyMath], whose port of
         *  this shader's math the key gate test runs against
         *  the shipped assets (v1.0.72). */
        const val KEY_RED = ChromaKeyMath.KEY_RED
        const val KEY_GREEN = ChromaKeyMath.KEY_GREEN
        const val KEY_BLUE = ChromaKeyMath.KEY_BLUE

        const val FLOATS_PER_VERTEX = 5
        const val VERTEX_COUNT = 8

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
