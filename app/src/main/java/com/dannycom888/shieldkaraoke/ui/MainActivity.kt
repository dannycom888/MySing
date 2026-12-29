package com.dannycom888.shieldkaraoke.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.InputFilter
import android.view.Choreographer
import android.view.WindowManager
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.Player
import com.dannycom888.shieldkaraoke.KaraokeApp
import com.dannycom888.shieldkaraoke.R
import com.dannycom888.shieldkaraoke.audio.AudioMath
import com.dannycom888.shieldkaraoke.audio.LoudnessAnalyzer
import com.dannycom888.shieldkaraoke.audio.PlayerController
import com.dannycom888.shieldkaraoke.audio.TempoAnalyzer
import com.dannycom888.shieldkaraoke.i18n.TvKey
import com.dannycom888.shieldkaraoke.i18n.TvStrings
import com.dannycom888.shieldkaraoke.i18n.UiLang
import com.dannycom888.shieldkaraoke.library.Catalog
import com.dannycom888.shieldkaraoke.library.Gender
import com.dannycom888.shieldkaraoke.library.Language
import com.dannycom888.shieldkaraoke.library.LibraryCacheStore
import com.dannycom888.shieldkaraoke.library.LibraryScanner
import com.dannycom888.shieldkaraoke.library.PinyinInitials
import com.dannycom888.shieldkaraoke.library.SafLibrarySource
import com.dannycom888.shieldkaraoke.library.Song
import com.dannycom888.shieldkaraoke.lyrics.LrcParser
import com.dannycom888.shieldkaraoke.lyrics.LyricLine
import com.dannycom888.shieldkaraoke.queue.AccompanimentPolicy
import com.dannycom888.shieldkaraoke.queue.EntrySource
import com.dannycom888.shieldkaraoke.queue.FillerPicker
import com.dannycom888.shieldkaraoke.queue.FillerPolicy
import com.dannycom888.shieldkaraoke.queue.FillerSession
import com.dannycom888.shieldkaraoke.queue.QueueEntry
import com.dannycom888.shieldkaraoke.state.DancerKeys
import com.dannycom888.shieldkaraoke.state.DancerNames
import com.dannycom888.shieldkaraoke.state.SweepColor
import com.dannycom888.shieldkaraoke.video.AmyClip
import com.dannycom888.shieldkaraoke.video.AmyVideoFigure
import com.dannycom888.shieldkaraoke.video.AmyVideoMode
import com.dannycom888.shieldkaraoke.video.AmyVideoPack
import com.dannycom888.shieldkaraoke.video.AmyVideoStatus
import com.dannycom888.shieldkaraoke.video.DanceJoinLaw
import com.dannycom888.shieldkaraoke.video.DanceRotation
import com.dannycom888.shieldkaraoke.video.GroupStage
import com.dannycom888.shieldkaraoke.video.GroupVideoFigure
import com.dannycom888.shieldkaraoke.video.SPECIAL_CROSSFADE_MS
import com.dannycom888.shieldkaraoke.library.CacheProtection
import com.dannycom888.shieldkaraoke.video.SongFailureGate
import com.dannycom888.shieldkaraoke.video.VideoFailure
import com.dannycom888.shieldkaraoke.video.VideoLatch
import com.dannycom888.shieldkaraoke.video.loadAmyCatalogue
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Screen { BROWSE, PLAYER, ADMIN }
private enum class ListType { SONGS, SINGERS }
private enum class Special { NONE, FAVORITES, RECENTS }

/** Where the player queue panel's focus plumbing moves D-pad focus
 *  next (v1.0.19); set by panel / control-bar events, consumed once
 *  by a LaunchedEffect in PlayerScreen. */
private sealed interface PanelFocusTarget {
    object None : PanelFocusTarget
    data class Row(val index: Int) : PanelFocusTarget
    object PlayNowAction : PanelFocusTarget
    object PromoteAction : PanelFocusTarget
    object DeleteAction : PanelFocusTarget
    object ControlBar : PanelFocusTarget
}

private val bg = Color(0xFF0D1B3E)
private val cardBg = Color(0xFF16295C)
private val gold = Color(0xFFFFD54F)
private val soft = Color(0xFF9DB4E8)

/** Dance tempo when a song has not been measured (yet). */
private const val DEFAULT_BPM = 96.0

/** applause.wav is exactly 3.8 s (v1.0.14 crowd synthesis; see
 *  audio/make_applause.py). Since v1.1.2 it is played at the
 *  song-end show's celebrate opening and again at the group
 *  clap's opening (see Ceremony); nothing times a visual off
 *  its length any more. */

class MainActivity : ComponentActivity() {

    private lateinit var app: KaraokeApp
    private lateinit var controller: PlayerController
    private var applausePlayer: MediaPlayer? = null

    /** The stage is the home now (v1.0.31: the old home screen is
     *  retired) — the app opens on the player screen, or straight
     *  into the admin page when no library folder was ever chosen
     *  (decided in onCreate, once prefs are readable). */
    private var screen by mutableStateOf(Screen.PLAYER)
    /** Where Back from the admin page returns to. The admin page
     *  has two gear doors — the player's (v1.0.29) and the browse
     *  page's (v1.0.31) — and each door leads back where it came
     *  from, so checking a setting mid-song lands you back on the
     *  stage, not wherever else you happened to come from. */
    private var adminReturnTo by mutableStateOf(Screen.PLAYER)
    private var lyrics by mutableStateOf<List<LyricLine>>(emptyList())
    // v1.1.16: position/tick live in State objects passed
    // down to leaf readers (lyrics, stars' draw phase, the
    // video steering loop); the delegated properties keep
    // the non-composition logic reading as before. Phase
    // derivations read the State inside derivedStateOf, so
    // a 33 ms tick no longer recomposes the stage scope —
    // only the leaves that truly move every frame.
    private val positionMsState = mutableStateOf(0L)
    private var positionMs: Long
        get() = positionMsState.value
        set(v) { positionMsState.value = v }
    private val zeroPositionState = mutableStateOf(0L)
    private var durationMs by mutableStateOf(-1L)
    /** Red error banner text, refreshed by the player poll loop
     *  from [PlayerController.visibleError] (v1.0.15). */
    private var errorBanner by mutableStateOf<String?>(null)
    private val tickMsState = mutableStateOf(0L)
    private var tickMs: Long
        get() = tickMsState.value
        set(v) { tickMsState.value = v }
    private var dancersOn by mutableStateOf(true)
    private val fillerPicker = FillerPicker()

    /** Filler session tracking (v1.0.24): only the first filler
     *  song of a session brings the player screen forward. */
    private val fillerSession = FillerSession()
    private var currentBpm by mutableStateOf(DEFAULT_BPM)
    private var celebrating by mutableStateOf(false)
    private var applauseStartMs by mutableStateOf(0L)
    private var celebrationToken = 0
    /** The song-end ceremony (see [Ceremony]): [ceremonyRunning]
     *  while a finished song's post-track ceremony plays out
     *  (v1.1.2: it runs for EVERY fully finished song, ordered
     *  or filler, whether or not a next song is queued);
     *  [ceremonyNext] is the next entry as of the ceremony's
     *  start — it only feeds the big next-song card on the
     *  group segments and is null when no next song was
     *  queued (or the finished song was filler: a random pick
     *  is never announced); [ceremonyKeeperKey] the next
     *  orderer's dancer key; [ceremonyStartMs] the wall-clock
     *  start. v1.1.4: [ceremonyOutroShowRan] records whether
     *  the finished song's outro show (act 1) ran during its
     *  outro — it selects the post-track timeline (the group
     *  invite alone, or celebrate + invite). */
    private var ceremonyRunning by mutableStateOf(false)
    private var ceremonyNext by mutableStateOf<QueueEntry?>(null)
    private var ceremonyKeeperKey by mutableStateOf<String?>(null)
    private var ceremonyStartMs by mutableStateOf(0L)
    private var ceremonyOutroShowRan by mutableStateOf(false)
    /** v1.1.5: the outro celebrate clip's completion, as
     *  reported by the song stage's video figure (its
     *  celebrate player reaching STATE_ENDED). The outro
     *  phase machine (Ceremony.outroPhaseAt) holds the
     *  celebrate phase until this is set — through v1.1.4
     *  the phase ran on the position clock alone and the
     *  group could enter before Amy had begun to clap,
     *  because the celebrate's load latency ate the front
     *  of its fixed window. Reset when a song starts (via
     *  [clearCeremony]) and again when a fresh outro show
     *  begins (the stage composition's outro-phase effect),
     *  so a previous song's — or an earlier play's —
     *  completion can never shorten this outro's celebrate. */
    private var celebrateClipDone by mutableStateOf(false)
    // v1.0.60: where the solo dancer's spotlight pool sits, in
    // root (screen) pixels — the aim point of the two stage
    // beams. Written by the solo dancer's layout and by the
    // ceremony keeper's (the two layouts that stand at the
    // solo placement, both via StageFloor.poolCentreInZoneDp),
    // read by StageBeamBackdrop at the root. It is never
    // cleared once set: while the celebration row or the
    // ceremony's group phases own the stage, the beams keep
    // aiming at the solo placement's pool.
    private var soloPoolTarget by mutableStateOf<PoolTarget?>(null)
    // v1.0.70: the Amy video pilot's session state; v1.1.0:
    // the video pack IS the dancer — the frame system is
    // gone. The pack catalogue is read once in onCreate
    // (empty = the pack did not load, no dancer shows);
    // [amyDanceClip] is the dance clip picked for the song
    // on stage (picked in startSong, rotated per song, never
    // the previous song's); ANY video failure sets
    // [amyVideoFallback] and the dancer disappears for the
    // rest of the session — degrade once, stay degraded,
    // exactly the audio tier philosophy.
    private var amyVideoCatalogue by mutableStateOf<List<AmyClip>>(emptyList())
    private var amyDanceClip by mutableStateOf<AmyClip?>(null)
    // v1.0.71: the song's dance pool (the tempo-eligible
    // set the pick came from) — inside the song the video
    // chains through it at pass boundaries instead of
    // looping the pick (see AmyVideoFigure).
    private var amyDancePool by mutableStateOf<List<AmyClip>>(emptyList())
    // v1.0.73: the song's dance rotation — shuffle-with-
    // exhaustion over the pool, created with the pick in
    // startSong. It lives HERE, not inside the video
    // figure, so the walk survives the figure's own
    // recompositions and rebuilds: every clip of the group
    // dances before any repeats (see DanceRotation).
    private var amyDanceRotation by mutableStateOf<DanceRotation?>(null)
    // v1.1.16: the recoverable video latch (see VideoLatch)
    // replaces the never-reset session fallback: one
    // failure costs that song its dancer, the next song
    // retries, and only two consecutive failures latch the
    // session. [videoLatched] mirrors the latch into
    // snapshot state for composition; [videoFailedThisSong]
    // feeds the consecutive count at song boundaries.
    private val videoLatch = VideoLatch()
    private var videoLatched by mutableStateOf(false)
    private var videoFailedThisSong = false
    /** v1.1.17: per-song failure dedup + the kept failure
     *  history (newest last, capped) for diagnostics —
     *  timestamps make a periodic cycle's period visible
     *  in one screenshot. */
    private val songFailureGate = SongFailureGate()
    private var videoFailureHistory by mutableStateOf<List<VideoFailure>>(emptyList())
    /** Bumped at every song start so the dedup key tells
     *  two plays of the same song apart. */
    private var songStartToken = 0
    /** v1.1.19: when the current song started (elapsed
     *  realtime) — tier evaluation is graced for the
     *  first seconds of a song, whose transition cluster
     *  (surface creation, clip prepare, lyric/BPM loads)
     *  is not the box's steady-state truth. The Shield's
     *  lone full>reduced>full dip on v1.1.18 (24 s, with
     *  int95 healthy at 17.0) is that cluster shedding a
     *  tier it then had to earn back. */
    private var songStartedAtElapsedMs = 0L
    /** v1.1.17: player rebuild generation — bumped for
     *  the retry song after a failure and by the admin
     *  重置伴舞， so a wedged decoder is never handed on. */
    private var playerGeneration by mutableStateOf(0)
    /** Pack dancers degraded for THIS song only, and their
     *  consecutive-failure counts: one failure costs the
     *  song (Amy stands in), the next song retries the
     *  pack; two consecutive failures degrade the session
     *  (packVideoFailedKeys). Through v1.1.16 one pack
     *  failure degraded the whole session at once. */
    private var packFailedThisSongKey by mutableStateOf<String?>(null)
    private val packConsecutiveFailures = mutableMapOf<String, Int>()
    /** Amy's built-in catalogue load error, if any — an
     *  empty catalogue used to read as a bare "off". */
    private var amyCatalogueError by mutableStateOf<String?>(null)
    /** v1.1.16: the idle figure's own failure switch — an
     *  idle-graphic error hides the idle figure only and
     *  never touches the session latch. */
    private var idleVideoFailed by mutableStateOf(false)
    // v1.1.16: library-drive loss state. [libraryDriveLost]
    // drives the admin reselect prompt; songs proven
    // unreachable this session are skipped by the filler
    // and auto-skipped when ordered.
    private var libraryDriveLost by mutableStateOf(false)
    private val unreachableSongIds = mutableSetOf<String>()
    private var sourceSkipPendingFor: String? = null
    // v1.1.16: adaptive quality tiers (see QualityTier) —
    // frame times measured via FrameMetrics, p95 evaluated
    // every 2 s; decorations only ever degrade.
    private val frameStats = FrameTimeStats()
    private val tierController = TierController()
    private var qualityTier by mutableStateOf(QualityTier.FULL)
    private var frameP95Ms by mutableStateOf(0.0)
    /** v1.1.17: presentation-interval stats (sampled only
     *  while a song plays on the player screen), the
     *  bubble push rate, and the recent tier-transition
     *  history — the diagnostics line's smoothness half. */
    private val intervalStats = FrameIntervalStats()
    private var intP95Ms by mutableStateOf(0.0)
    private var intMaxMs by mutableStateOf(0.0)
    private var jankCount by mutableStateOf(0)
    private var bubblePushHz by mutableStateOf(0)
    private var tierHistory by mutableStateOf<List<String>>(emptyList())
    /** v1.1.17: the GL render scale actually applied to
     *  the figures, latched at song boundaries. A tier
     *  change mid-song still sheds decorations, but the
     *  GL surface is never resized mid-song — each resize
     *  recreates the EGL surface, remints textures, closes
     *  the slot gates and re-points both players, the
     *  prime suspect for the ~60 s dancer on/off cycle
     *  (at a stable tier, even minimal, William danced a
     *  whole song clean). */
    private var appliedGlScale by mutableStateOf(1f)
    /** v1.1.18: the tier whose DECORATIONS are actually on
     *  stage, latched at song boundaries like
     *  [appliedGlScale]. Through v1.1.17 the decoration
     *  layer read the controller's tier directly, so every
     *  mid-song tier step toggled bubbles/stars/beams/
     *  reflection in plain sight (and recomposed the whole
     *  decoration layer — a hitch source). Now the
     *  controller may move mid-song, but the stage only
     *  follows at the next song boundary — except a severe
     *  shed (interval p95 past half frame rate sustained:
     *  a cheap box drowning), which applies at once, and
     *  the host's admin lock, which is explicit. When no
     *  song is on stage the applied tier simply tracks. */
    private var appliedTier by mutableStateOf(QualityTier.FULL)
    private var tierLock by mutableStateOf("auto")
    /** v1.1.16: which control last held D-pad focus, for
     *  the diagnostics line ("none" in a focus vacuum). */
    private var focusHolderLabel by mutableStateOf("none")
    /** v1.1.17 remote diagnostics: the last key the
     *  Activity saw (keycode + when), the input mode the
     *  window reports (touch vs keyboard — a TV box stuck
     *  in touch mode swallows D-pad focus), and the last
     *  rescue attempt's outcome. One admin screenshot
     *  separates "remote never reaches the app" from
     *  "focus lands nowhere visible". */
    private var lastKeyCode by mutableStateOf(-1)
    private var lastKeyAtMs by mutableStateOf(0L)
    private var inputModeLabel by mutableStateOf("?")
    private var rescueResult by mutableStateOf("-")
    // v1.1.12: pack dancers whose video path has failed this
    // session (see onSoloVideoError). A failed pack dancer's
    // songs resolve to Amy — built in, known good — for the
    // rest of the session: degrade once, stay degraded, the
    // audio tier philosophy applied to packs. Amy herself
    // never lands in this set; her failure is
    // [amyVideoFallback]'s.
    private var packVideoFailedKeys by mutableStateOf<Set<String>>(emptySet())
    private var videoRotation by mutableStateOf(0)
    private var videoLastClipName by mutableStateOf<String?>(null)
    private val amyVideoStatus = AmyVideoStatus()
    /** The music's play state, mirrored by the stage's position
     *  poll (v1.0.70): the video driver pauses and resumes with
     *  it — position alone cannot say "paused" once it stops
     *  changing. */
    private var songPlaying by mutableStateOf(false)
    /** v1.1.19: playWhenReady for the pause/resume
     *  label — isPlaying also drops during rebuffering,
     *  which flipped the label to 继续 mid-song. */
    private var songPlayWhenReady by mutableStateOf(false)
    private var confirmQuit by mutableStateOf(false)
    /** A TV browse order waiting on its dancer pick (v1.0.51):
     *  the song the host tapped on the browse page. While this
     *  is non-null the dancer picker dialog is up; the order is
     *  placed only when a dancer is confirmed, and Back simply
     *  drops the song again — browsing past a song never orders
     *  it and never opens the picker. */
    private var pendingTvOrder by mutableStateOf<Song?>(null)
    /** Host-renamed dancer names (v1.0.21), mirrored from prefs
     *  so every label on the TV resolves through [DancerNames]
     *  against the same snapshot; refreshed after each admin edit. */
    private var customDancerNames by mutableStateOf<Map<String, String>>(emptyMap())
    private var confirmRestoreNames by mutableStateOf(false)
    /** Karaoke sweep colour (v1.0.26), chosen on the admin page
     *  and persisted in prefs. Held as activity state so a change
     *  in the admin page recomposes the player at once — the new
     *  colour is on the lyrics from the very next frame, mid-song
     *  included. */
    private var sweepColor by mutableStateOf(SweepColor.DEFAULT)
    private var accompaniment by mutableStateOf(false)
    private var scanning by mutableStateOf(false)
    private var quitting = false

    /** TV interface language (v1.0.13), switched on the player
     *  banner's language chips (v1.0.31 — they lived on the home
     *  screen until it retired) and persisted in prefs. Every
     *  user-facing string on
     *  the TV goes through [s] and the zh/en table — song and
     *  singer names are file-name data and stay untranslated. */
    private var uiLang by mutableStateOf(UiLang.ZH)

    private fun s(key: TvKey, vararg args: Any): String = TvStrings.get(uiLang, key, *args)

    private fun switchUiLang(lang: UiLang) {
        uiLang = lang
        app.prefs.uiLangCode = lang.code
    }

    /** Every dancer name shown anywhere on the TV resolves here
     *  (v1.0.21): the host's custom name when one is set on the
     *  admin page, the bilingual default stage name otherwise. */
    private fun dancerDisplayName(key: String?): String =
        DancerNames.display(key, uiLang, customDancerNames)

    /** The tier the host locked in admin, or null for auto. */
    private fun lockedTier(): QualityTier? = when (tierLock) {
        "FULL" -> QualityTier.FULL
        "REDUCED" -> QualityTier.REDUCED
        "MINIMAL" -> QualityTier.MINIMAL
        else -> null
    }

    /** v1.1.16: measure real frame durations (FrameMetrics
     *  total duration) and drive the adaptive tiers: every
     *  2 s the window's p95 is published for diagnostics and
     *  fed to the TierController (unless the host locked a
     *  tier). Self-calibrating — no device-model table. */
    private fun startFrameTimeMonitor() {
        try {
            window.addOnFrameMetricsAvailableListener(
                { _, metrics, _ ->
                    val totalNs = metrics.getMetric(
                        android.view.FrameMetrics.TOTAL_DURATION,
                    )
                    if (totalNs > 0) frameStats.add(totalNs / 1_000_000.0)
                },
                android.os.Handler(android.os.Looper.getMainLooper()),
            )
        } catch (e: Exception) {
            // FrameMetrics unavailable: tiers stay where the
            // host lock (or FULL) puts them.
        }
        // v1.1.17: presentation intervals via Choreographer,
        // sampled ONLY while a song plays on the player
        // screen. FrameMetrics total duration is frame
        // PRODUCTION time — blind to missed vsyncs, and
        // sampled on the admin screen it read 12.2 ms while
        // the bubbles visibly stepped (2026-12-26). The
        // interval between presented frames is what the eye
        // reads, and playback is when it must hold.
        val choreographer = Choreographer.getInstance()
        lateinit var frameCallback: Choreographer.FrameCallback
        frameCallback = Choreographer.FrameCallback { frameTimeNanos ->
            if (screen == Screen.PLAYER && songPlaying) {
                intervalStats.addFrame(frameTimeNanos / 1_000_000L)
            }
            choreographer.postFrameCallback(frameCallback)
        }
        choreographer.postFrameCallback(frameCallback)
        lifecycleScope.launch {
            while (true) {
                delay(2_000)
                val p95 = frameStats.p95()
                frameStats.clear()
                frameP95Ms = p95
                intP95Ms = intervalStats.p95()
                intMaxMs = intervalStats.max()
                jankCount = intervalStats.jankCount()
                // v1.1.18: tier decisions ONLY while sampling
                // is live (a song playing on the player
                // screen). Through v1.1.17 this loop evaluated
                // every 2 s unconditionally: paused or in
                // admin, the interval window stopped being fed
                // but never pruned (pruning rides addFrame),
                // so a stale slow window shed a tier every 6 s
                // with nobody singing; and before 30 interval
                // samples existed it fell back to production-
                // time p95 under the OLD thresholds (slow >20
                // ms production is routine on the Shield's
                // heavy screens, fast <11 ms unreachable) —
                // drops with no recovery path. The Shield's
                // full>reduced>minimal>reduced>full in 48 s
                // (2026-12-26) is that loop plus triple-counted
                // overlapping windows. No playback, no tier
                // movement; the production p95 stays a
                // diagnostics readout only.
                val samplingLive = screen == Screen.PLAYER && songPlaying
                // v1.1.19: grace the song-start transition
                // cluster (see songStartedAtElapsedMs).
                val pastSongStartGrace =
                    SystemClock.elapsedRealtime() - songStartedAtElapsedMs >= 12_000L
                if (lockedTier() == null && samplingLive &&
                    pastSongStartGrace &&
                    intervalStats.size() >= 30
                ) {
                    val before = qualityTier
                    qualityTier = tierController.evaluate(
                        intP95Ms, SystemClock.elapsedRealtime(),
                        slowThresholdMs =
                            TierController.SLOW_INTERVAL_THRESHOLD_MS,
                        fastThresholdMs =
                            TierController.FAST_INTERVAL_THRESHOLD_MS,
                    )
                    if (qualityTier != before) {
                        val ageSec = SystemClock.uptimeMillis() / 1000
                        tierHistory = (tierHistory +
                            "${before.name.lowercase()}>${qualityTier.name.lowercase()}@${ageSec}s")
                            .takeLast(4)
                        // A severe shed applies to the
                        // decorations at once (cheap-box
                        // rescue); an ordinary step waits for
                        // the song boundary (see appliedTier).
                        // The GL scale never resizes mid-song,
                        // severe or not.
                        if (tierController.lastDowngradeSevere &&
                            qualityTier.ordinal > before.ordinal
                        ) {
                            appliedTier = qualityTier
                        }
                    }
                }
                // No song on stage: the applied decorations
                // simply track the controller (browse/admin
                // skies follow the tier; nothing toggles
                // mid-song because there is no song).
                if (app.state.nowPlaying == null &&
                    appliedTier != qualityTier
                ) {
                    appliedTier = qualityTier
                }
            }
        }
    }

    /** v1.1.16: the current song's file is unreachable (the
     *  drive went away). Plain-words banner, the song is
     *  marked unreachable for the session, and after ~3 s
     *  the queue moves on by itself — through v1.1.15 this
     *  state sat on the dead song forever. */
    private fun onSongSourceMissing(entry: QueueEntry) {
        if (sourceSkipPendingFor == entry.song.id) return
        sourceSkipPendingFor = entry.song.id
        unreachableSongIds += entry.song.id
        libraryDriveLost = true
        errorBanner = s(TvKey.DRIVE_MISSING)
        lifecycleScope.launch {
            delay(3_000)
            sourceSkipPendingFor = null
            if (app.state.nowPlaying?.song?.id == entry.song.id) {
                quitCurrent()
            }
        }
    }

    /** v1.1.16: the focus-rescue net's key path lives at
     *  the Activity's dispatch layer now — a D-pad key
     *  arriving in a focus vacuum is spent re-anchoring
     *  focus BEFORE Compose's focus system sees it, so the
     *  net works even when no Compose node can receive the
     *  key (the v1.0.65 net hung off the root's onKeyEvent,
     *  whose reach into a focus vacuum was never proven on
     *  the Shield). */
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (event.action == android.view.KeyEvent.ACTION_DOWN) {
            // v1.1.17: record every key for diagnostics —
            // "遥控器完全无效" must be separable into
            // keys-never-arrive vs focus-never-lands.
            lastKeyCode = event.keyCode
            lastKeyAtMs = SystemClock.elapsedRealtime()
            inputModeLabel = if (window.decorView.isInTouchMode) "touch" else "keys"
            val nav = when (event.keyCode) {
                android.view.KeyEvent.KEYCODE_DPAD_UP,
                android.view.KeyEvent.KEYCODE_DPAD_DOWN,
                android.view.KeyEvent.KEYCODE_DPAD_LEFT,
                android.view.KeyEvent.KEYCODE_DPAD_RIGHT,
                android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                android.view.KeyEvent.KEYCODE_ENTER,
                android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> true
                else -> false
            }
            // Rescue when no VISIBLE focus stands. v1.1.17
            // read the label alone ("none"), because the
            // v1.1.16 dual-focusable chain held focus on an
            // invisible node and hasAnyFocus stayed true.
            // v1.1.18 widens it: EITHER signal fires — label
            // "none" (focus rests somewhere unlabelled) or
            // aggregate false (the label is stale, its
            // holder disposed). On v1.1.17 the remote died
            // twice in five minutes and stayed dead: a stale
            // label vetoed every rescue press.
            if (nav && FocusRescue.shouldRescue(
                    focusHolderLabel, hasAnyFocus,
                )
            ) {
                rescueFocus()
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    /** v1.1.16: initial focus with bounded retry — one
     *  requestFocus into a not-yet-composed anchor used to
     *  fail silently and leave the screen focus-less until
     *  a D-pad press. */
    private suspend fun requestFocusWithRetry(
        requester: FocusRequester,
        expectedLabelPrefix: String = "",
    ) {
        // v1.1.17: success means the anchor's LABEL stands
        // focused (visible highlight + diagnostics agree),
        // not merely that some node holds focus — the
        // v1.1.16 hasAnyFocus criterion passed on the
        // invisible dual node and stopped retrying.
        repeat(12) {
            try {
                requester.requestFocus()
            } catch (e: Exception) {
                // Anchor not composed yet; retry below.
            }
            delay(60)
            if (focusHolderLabel != "none" &&
                (expectedLabelPrefix.isEmpty() ||
                    focusHolderLabel.startsWith(expectedLabelPrefix))
            ) {
                return
            }
            delay(60)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A karaoke box must not go dark mid-party (v1.0.8): keep
        // the screen on for as long as the app is in the
        // foreground. No setting for this — it is simply what a
        // song-ordering TV does — and the flag is not a permission;
        // leaving the app restores the system's own timeout.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        app = application as KaraokeApp
        dancersOn = app.prefs.dancersEnabled
        sweepColor = app.prefs.sweepColor
        customDancerNames = app.prefs.customDancerNames()
        uiLang = UiLang.parse(app.prefs.uiLangCode)
        controller = PlayerController(this)
        controller.onEnded = { onSongEndedNaturally() }
        controller.onSourceError = {
            runOnUiThread { app.state.nowPlaying?.let { onSongSourceMissing(it) } }
        }
        tierLock = app.prefs.qualityTierLock
        qualityTier = lockedTier() ?: QualityTier.FULL
        appliedTier = qualityTier
        startFrameTimeMonitor()
        startFocusWatchdog()
        // The Amy video pack catalogue — 25 tiny accent
        // JSONs in the assets, read once here. Any failure
        // leaves the catalogue empty, which the stage reads
        // as "no video": no dancer shows (v1.1.0: there is
        // no frame fallback any more).
        amyVideoCatalogue = try {
            loadAmyCatalogue(this)
        } catch (e: Exception) {
            // v1.1.17: name the failure — Amy never
            // appearing with an empty catalogue must not
            // read as a bare "off" in diagnostics.
            amyCatalogueError = e.javaClass.simpleName + ":" + (e.message ?: "")
            emptyList()
        }
        app.state.onShouldStart = { entry ->
            runOnUiThread {
                // v1.1.19: an order landing during the
                // post-track ceremony waits for act 2 to
                // finish (see Ceremony.deferOrderStart) —
                // starting at once cleared the ceremony and
                // the group invite never appeared. The
                // ceremony driver starts the queue head at
                // DONE; the stage still comes forward so
                // the invite is seen.
                if (!Ceremony.deferOrderStart(ceremonyRunning)) {
                    startSong(entry)
                }
                screen = Screen.PLAYER
            }
        }
        // First run (v1.0.31): with no library folder ever chosen
        // there is nothing to sing and nothing to fill with — land
        // on the admin page so the host picks the folder first.
        // Back from there returns to the (idle) stage.
        if (app.prefs.libraryTreeUri == null) screen = Screen.ADMIN
        app.prefs.libraryTreeUri?.let { loadLibrary(Uri.parse(it)) }

        setContent {
            MaterialTheme {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize().background(bg)
                        // v1.0.65: track whether the composition
                        // holds focus anywhere, for the rescue
                        // net below (onFocusEvent reports the
                        // aggregated hasFocus of the subtree).
                        .onFocusEvent {
                            hasAnyFocus = it.hasFocus
                            // v1.1.16: a focus vacuum reads
                            // "none" in diagnostics.
                            if (!it.hasFocus) focusHolderLabel = "none"
                        }
                        .onKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                // v1.0.65 rescue net (FocusRescue):
                                // a navigation key that finds the
                                // app focus-less is spent landing
                                // focus on the current screen's
                                // anchor, never dropped — no
                                // transition or dismissal can
                                // strand the remote any more.
                                if (FocusRescue.shouldRescue(
                                        focusHolderLabel, hasAnyFocus,
                                    ) &&
                                    FocusRescue.isNavigationKey(event.key)
                                ) {
                                    rescueFocus()
                                    return@onKeyEvent true
                                }
                                if (event.key == Key.MediaPlayPause) controller.togglePlayPause()
                            }
                            false
                        },
                ) {
                    val compact = maxHeight < 500.dp
                    // Stage light beams (v1.0.57): the player
                    // stage's bottom layer — composed under even
                    // the bubbles, and only while the stage is up.
                    // v1.0.60: the beams are follow-spots now —
                    // both converge on the solo dancer's
                    // spotlight pool (soloPoolTarget, kept
                    // current by the solo placement's layout).
                    // v1.1.16: quality-tier parameters for
                    // this composition — decorations only.
                    // v1.1.18: the APPLIED tier (latched at
                    // song boundaries), never the controller's
                    // live tier — decorations must not toggle
                    // mid-song.
                    val tp = tierParams(appliedTier)
                    if (screen == Screen.PLAYER && tp.beamsEnabled) {
                        StageBeamBackdrop(soloPoolTarget, Modifier.fillMaxSize())
                    }
                    // Ambient bubbles behind every screen (v1.0.25):
                    // the first child of the root, so all content —
                    // screens, corner QR, dialogs — draws over the
                    // drifting field on the shared navy base.
                    BubbleBackground(
                        compact, Modifier.fillMaxSize(),
                        count = if (compact) tp.bubbleCountCompact
                        else tp.bubbleCountFull,
                        onPushRate = { hz ->
                            if (hz != bubblePushHz) bubblePushHz = hz
                        },
                    )
                    // Star field (v1.0.57): the bubbles' ambient
                    // layer-mate — the same sky on every screen,
                    // each star slowly glowing on its own sine.
                    // v1.0.59: while a song plays on the stage,
                    // the whole field also breathes with the
                    // beat — the playback position (frozen when
                    // paused, absent when idle) and the song's
                    // BPM ride along; every other screen, and an
                    // empty stage, get the slow twinkle alone.
                    StarBackground(
                        compact, Modifier.fillMaxSize(),
                        // v1.1.16: the position State itself —
                        // the star canvas reads it in its draw
                        // phase, so position ticks never
                        // recompose this root scope.
                        beatPositionState = if (
                            screen == Screen.PLAYER && app.state.nowPlaying != null
                        ) {
                            positionMsState
                        } else {
                            null
                        },
                        beatBpm = currentBpm,
                        count = if (compact) tp.starCountCompact
                        else tp.starCountFull,
                        frameIntervalMs = tp.starFrameIntervalMs,
                    )
                    when (screen) {
                        Screen.BROWSE -> BrowseScreen(compact)
                        Screen.PLAYER -> PlayerScreen(compact)
                        Screen.ADMIN -> AdminScreen(compact)
                    }
                    // Corner QR: pinned to the TOP-RIGHT corner at
                    // all times so a phone can join in mid-song
                    // (v1.0.19 — it lived bottom-right before; every
                    // screen uses this one card in this one corner).
                    // v1.0.42: the address comes from a slow poll
                    // (rememberLanIpAddress), not from the queue
                    // state's version — during long random playback
                    // the version never bumped, so a card lost to a
                    // late/dropped WiFi never came back. With no
                    // address the corner shows a same-size waiting
                    // placeholder instead of silently vanishing,
                    // and the real QR returns on its own once the
                    // network does.
                    val cornerIp = rememberLanIpAddress()
                    val cornerModifier = Modifier.align(Alignment.TopEnd)
                        .padding(
                            end = if (compact) 12.dp else 24.dp,
                            top = if (compact) 12.dp else 24.dp,
                        )
                    if (cornerIp != null) {
                        CornerQrCard(
                            ip = cornerIp,
                            port = app.localServerPort(),
                            compact = compact,
                            modifier = cornerModifier,
                        )
                    } else {
                        CornerQrPlaceholderCard(
                            compact = compact,
                            modifier = cornerModifier,
                        )
                    }
                    if (confirmQuit) {
                        AlertDialog(
                            onDismissRequest = { confirmQuit = false },
                            title = { Text(s(TvKey.QUIT_TITLE)) },
                            text = { Text(s(TvKey.QUIT_TEXT)) },
                            confirmButton = {
                                DialogConfirmButton(s(TvKey.QUIT_CONFIRM)) {
                                    confirmQuit = false; quitCurrent()
                                }
                            },
                            dismissButton = {
                                DialogCancelButton(s(TvKey.QUIT_CANCEL)) {
                                    confirmQuit = false
                                }
                            },
                        )
                    }
                    // v1.0.51: a TV browse tap now picks its dancer
                    // first (see TvDancerPickerDialog). v1.0.52: the
                    // picked dancer is snapshotted into the order's
                    // queue entry — bound to this song for good.
                    // setDancer still records it under the TV's
                    // orderer name, but only as the last-used pick
                    // the dialog preselects next time; playback
                    // never reads that store anymore.
                    pendingTvOrder?.let { song ->
                        TvDancerPickerDialog(
                            song = song,
                            compact = compact,
                            onPick = { dancer ->
                                // v1.0.65: focus returns to the
                                // song row that opened the dialog.
                                browseRowFocusSongId = song.id
                                browseRowFocusTick++
                                pendingTvOrder = null
                                app.prefs.setDancer(s(TvKey.TV_ORDERER), dancer.key)
                                orderFromTv(song, dancer.key)
                            },
                            onCancel = {
                                browseRowFocusSongId = song.id
                                browseRowFocusTick++
                                pendingTvOrder = null
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        applausePlayer?.release()
        try {
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            // The recognizer may already be gone with its service;
            // teardown continues regardless.
        }
        speechRecognizer = null
        controller.release()
        super.onDestroy()
    }

    // ---------- library ----------

    /**
     * A folder picked in the SAF tree picker (v1.0.26: the picker
     * is launched from the admin page — the handling is exactly
     * what the home screen's button always did): keep read
     * permission across restarts where the provider allows it,
     * remember the tree, load it.
     */
    private fun onLibraryFolderPicked(uri: Uri) {
        try {
            contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        } catch (e: Exception) { /* still usable this session */ }
        app.prefs.libraryTreeUri = uri.toString()
        loadLibrary(uri)
    }

    /** The installed build's real versionName, read from the
     *  package manager (v1.0.26 admin page footer). Deliberately
     *  not a constant anywhere: it follows the build by itself. */
    private fun installedVersionName(): String? = try {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0).versionName
    } catch (e: Exception) {
        null
    }

    /** Display label for the current library folder on the admin
     *  page: the folder's own name where SAF reports one, the
     *  decoded tree path otherwise. Null = never chosen. */
    private fun libraryFolderLabel(): String? {
        val raw = app.prefs.libraryTreeUri ?: return null
        val uri = Uri.parse(raw)
        val name = try {
            DocumentFile.fromTreeUri(this, uri)?.name
        } catch (e: Exception) {
            null
        }
        return name ?: Uri.decode(uri.lastPathSegment ?: raw)
    }

    /** True once a real SAF scan has landed in this process; the
     *  cached catalog may only fill the state before that. */
    private var freshScanDone = false

    /**
     * Two-stage library load: the last scan's cached catalog fills
     * the lists immediately (singers appear at once instead of
     * waiting for the whole SAF tree walk), then the normal full
     * scan runs and replaces it wholesale.
     */
    private fun loadLibrary(treeUri: Uri) {
        lifecycleScope.launch {
            val cached = withContext(Dispatchers.IO) {
                LibraryCacheStore(this@MainActivity).load(treeUri.toString())
            }
            if (cached != null && !freshScanDone && app.state.catalog.songs.isEmpty()) {
                app.state.setCatalog(Catalog(cached))
                // Library is usable: if nobody has ordered anything,
                // the idle filler may start (v1.0.20 trigger a).
                maybeStartFiller()
            }
        }
        rescan(treeUri)
    }

    private fun rescan(treeUri: Uri) {
        scanning = true
        lifecycleScope.launch {
            // v1.1.16: root reachability gates the whole
            // scan. Through v1.1.15 a transient drive loss
            // scanned as "empty", replaced the catalogue
            // wholesale AND wrote the empty result into the
            // cache — one unplug destroyed both. Now an
            // unreachable root (or an empty scan over a
            // non-empty catalogue) keeps catalogue and cache
            // untouched and raises the reselect prompt.
            val (reachable, songs) = withContext(Dispatchers.IO) {
                val r = SafLibrarySource.rootReachable(this@MainActivity, treeUri)
                r to if (r) {
                    LibraryScanner.scan(SafLibrarySource.listFiles(this@MainActivity, treeUri))
                } else {
                    emptyList()
                }
            }
            val currentCount = app.state.catalog.songs.size
            if (CacheProtection.shouldReplaceCatalog(songs.size, currentCount, reachable)) {
                app.state.setCatalog(Catalog(songs))
                freshScanDone = true
                libraryDriveLost = false
                maybeStartFiller()
                withContext(Dispatchers.IO) {
                    LibraryCacheStore(this@MainActivity).save(treeUri.toString(), songs)
                }
            } else {
                libraryDriveLost = true
            }
            scanning = false
        }
    }

    // ---------- playback flow ----------

    /**
     * The dancer key whose VIDEO actually serves a song
     * ordered for [dancerKey] (v1.1.12): the dancer herself,
     * unless her pack's video path has failed this session
     * — then Amy (MODERN), whose built-in video is the
     * known-good fallback every pack failure degrades to.
     * Every video resolution below (catalogue, liveness,
     * the figure's asset context and join law) goes through
     * this one mapping, so a degraded song is Amy's in
     * every particular at once and can never end up reading
     * one dancer's clips through another's assets.
     */
    private fun effectiveVideoKey(dancerKey: String?): String? =
        if (dancerKey != null && dancerKey != DancerKeys.MODERN &&
            (dancerKey in packVideoFailedKeys ||
                dancerKey == packFailedThisSongKey)
        ) {
            DancerKeys.MODERN
        } else {
            dancerKey
        }

    /** The video catalogue that serves [dancerKey] (v1.1.7):
     *  Amy's built-in pack for MODERN, the installed dancer
     *  pack's catalogue for a pack key, empty for anything
     *  else. v1.1.12: resolved through [effectiveVideoKey],
     *  so a failed pack dancer is served by Amy's catalogue. */
    private fun videoCatalogueFor(dancerKey: String?): List<AmyClip> = when {
        effectiveVideoKey(dancerKey) == DancerKeys.MODERN -> amyVideoCatalogue
        else -> app.packFor(dancerKey)?.catalogue ?: emptyList()
    }

    /** v1.0.70: a dancer dances on video while her video is
     *  live — her catalogue loaded (Amy's built-in pack, or
     *  her installed dancer pack since v1.1.7) and, for Amy,
     *  no video failure has fallen the session back.
     *  v1.1.12: the fallback clause reads the EFFECTIVE key,
     *  so a pack dancer degraded to Amy is also stood down
     *  when Amy's own video has fallen back. */
    private fun videoLiveFor(dancerKey: String?): Boolean =
        videoCatalogueFor(dancerKey).isNotEmpty() &&
            !(effectiveVideoKey(dancerKey) == DancerKeys.MODERN && videoLatched)

    /**
     * The solo figure's video-error report, routed by dancer
     * (v1.1.12). Amy's failure is the session fallback it has
     * always been. A PACK dancer's failure marks her key
     * failed for the session and — when her song is the one
     * on stage — re-picks the song's dance walk from Amy's
     * catalogue on the spot, exactly as [startSong] picks
     * it, so the figure that recomposes around the degraded
     * resolution has a clip that exists in the assets it
     * will now read (Amy's own). A failure reported while
     * she is ALREADY degraded is a failure of Amy's video
     * itself and takes the session fallback. The app never
     * dies for a dancer's video: the worst case is Amy
     * dancing, then no dancer at all.
     */
    private fun onSoloVideoError(dancerKey: String, failure: VideoFailure) {
        // v1.1.17: one song, one count. The first failure
        // of a song feeds the latch / pack counters;
        // repeats in the same song (the second slot
        // failing from the same cause, a watchdog after a
        // player error, a stall after both) are recorded
        // for diagnostics but never re-count — through
        // v1.1.16 they latched the session inside one song
        // and Amy never appeared again that run.
        val entry = app.state.nowPlaying
        val songKey = entry?.let { it.song.id + "@" + songStartToken }
        val counted = songFailureGate.shouldCount(songKey)
        val record = failure.copy(
            dancerKey = failure.dancerKey ?: dancerKey,
            counted = counted,
            tier = qualityTier.name.lowercase(),
        )
        videoFailureHistory = (videoFailureHistory + record).takeLast(6)
        if (!counted) return
        videoFailedThisSong = true
        if (dancerKey == DancerKeys.MODERN || dancerKey in packVideoFailedKeys ||
            dancerKey == packFailedThisSongKey
        ) {
            // Amy's failure (or a failure of the Amy figure
            // standing in for a degraded pack dancer) feeds
            // the recoverable latch — this song loses its
            // dancer, the next song retries with rebuilt
            // players; two consecutive failures latch.
            videoLatched = videoLatch.onFailure(record.reason)
            return
        }
        // A pack dancer's failure: this song degrades to
        // Amy; the next song retries the pack. Only two
        // consecutive failures degrade her for the session.
        packFailedThisSongKey = dancerKey
        val consecutive = (packConsecutiveFailures[dancerKey] ?: 0) + 1
        packConsecutiveFailures[dancerKey] = consecutive
        if (consecutive >= 2) {
            packVideoFailedKeys = packVideoFailedKeys + dancerKey
        }
        if (entry != null && Dancers.byKey(entry.dancerKey).key == dancerKey) {
            val pool = AmyVideoPack.dancePool(amyVideoCatalogue, currentBpm)
            val pick = AmyVideoPack.pickNext(
                pool, currentBpm, videoLastClipName, videoRotation,
            )
            if (pick != null) {
                amyDanceClip = pick
                amyDancePool = pool
                amyDanceRotation = DanceRotation(pool, pick)
                videoLastClipName = pick.name
                videoRotation++
            }
        }
    }

    /** v1.1.17: the admin 重置伴舞 — clear every video
     *  failure state and rebuild the players, so a latched
     *  session recovers without restarting the app. */
    private fun resetDancers() {
        videoLatch.reset()
        videoLatched = false
        videoFailedThisSong = false
        packVideoFailedKeys = emptySet()
        packFailedThisSongKey = null
        packConsecutiveFailures.clear()
        idleVideoFailed = false
        songFailureGate.reset()
        playerGeneration++
    }

    private fun startSong(entry: QueueEntry) {
        // v1.1.16: a song that ran its video without a
        // failure clears the latch's consecutive count; a
        // failed one leaves it standing for the next song's
        // retry. The idle figure gets a fresh chance too.
        if (!videoFailedThisSong) {
            videoLatch.onSongVideoOk()
            // A pack dancer who just danced a clean song
            // clears her consecutive count.
            app.state.nowPlaying?.let { prev ->
                packConsecutiveFailures.remove(Dancers.byKey(prev.dancerKey).key)
            }
        } else {
            // v1.1.17: the retry song rebuilds both player
            // instances — never hand a wedged decoder on.
            playerGeneration++
        }
        videoFailedThisSong = false
        packFailedThisSongKey = null
        songFailureGate.reset()
        songStartToken++
        songStartedAtElapsedMs = SystemClock.elapsedRealtime()
        // v1.1.17: the GL surface scale changes only here,
        // at a song boundary (see appliedGlScale). v1.1.18:
        // the decoration tier latches here too (see
        // appliedTier) — mid-song controller steps wait
        // for this boundary.
        appliedTier = qualityTier
        appliedGlScale = tierParams(appliedTier).glRenderScale
        idleVideoFailed = false
        app.state.nowPlaying = entry
        // An ordered song taking the stage ends any filler session
        // (v1.0.24): the next filler start after it drains is a
        // fresh session-entry edge that brings the player screen
        // forward again.
        if (!entry.isFiller) fillerSession.onOrderedStarted()
        // Filler songs were sung by nobody: they stay out of the
        // "recently sung" list just as they stay out of the queue.
        if (!entry.isFiller) app.prefs.pushRecent(entry.song.id)
        lyrics = emptyList()
        positionMs = 0
        errorBanner = null
        // v1.0.44: the accompaniment chip starts from the
        // per-song default — ordered songs on accompaniment,
        // filler on the original vocal (AccompanimentPolicy);
        // a manual toggle from here rules for this song only.
        accompaniment = AccompanimentPolicy.defaultOnStart(entry.source)
        celebrating = false
        celebrationToken++
        clearCeremony()
        val uri = Uri.parse(entry.song.audioRef)
        val cachedGain = app.prefs.loudnessDb(entry.song.id)
        // v1.0.47: hand the controller the paired accompaniment
        // file too — with one on disk, an ordered song starts on
        // the file itself and the 原唱/伴奏 chip swaps files;
        // without one, load behaves exactly as before.
        // v1.1.16: IO precheck before load — a song whose
        // file the drive no longer holds takes the
        // source-missing path (banner + auto-skip) instead
        // of dying inside the player.
        lifecycleScope.launch {
            val readable = withContext(Dispatchers.IO) {
                SafLibrarySource.uriReadable(this@MainActivity, uri)
            }
            if (app.state.nowPlaying?.song?.id != entry.song.id) return@launch
            if (!readable) {
                onSongSourceMissing(entry)
                return@launch
            }
            controller.load(
                uri, AudioMath.normalizationGainDb(cachedGain), accompaniment,
                entry.song.accompanimentRef?.let { Uri.parse(it) },
            )
        }
        // Dance tempo: cached per song next to the loudness cache;
        // measured in the background when missing (default 96 BPM).
        val cachedBpm = app.prefs.bpm(entry.song.id)
        currentBpm = cachedBpm ?: DEFAULT_BPM
        if (cachedBpm == null) {
            lifecycleScope.launch {
                val measured = withContext(Dispatchers.IO) { TempoAnalyzer.measureBpm(this@MainActivity, uri) }
                if (measured != null) {
                    app.prefs.setBpm(entry.song.id, measured)
                    if (app.state.nowPlaying?.song?.id == entry.song.id) {
                        currentBpm = measured
                        // v1.0.76: the dance pool below was
                        // picked with the tempo known at song
                        // start — for an uncached song that is
                        // DEFAULT_BPM, whose eligible set is
                        // the mid-tempo mix around 96 — and
                        // this callback used to update only
                        // the beat grid, never the pool, so a
                        // fast song kept dancing the default
                        // set to the end. When the measured
                        // tempo's eligible set differs, rebuild
                        // the walk: mid-dance it is anchored
                        // on the clip already loaded for the
                        // next pass boundary (the old walk's
                        // peek), so that clip still plays
                        // there — the visible player never
                        // swaps mid-pass — and every clip
                        // after it comes from the new pool.
                        val walk = amyDanceRotation
                        val entryCatalogue =
                            videoCatalogueFor(Dancers.byKey(entry.dancerKey).key)
                        if (walk != null &&
                            videoLiveFor(Dancers.byKey(entry.dancerKey).key) &&
                            AmyVideoPack.poolNeedsRebuild(
                                entryCatalogue, amyDancePool, measured,
                            )
                        ) {
                            val newPool = AmyVideoPack.dancePool(entryCatalogue, measured)
                            // v1.0.79: the anchor above presumes
                            // the dance has entered — the peeked
                            // clip is loaded and next. While the
                            // song is still in its intro that is
                            // false: nothing has been loaded, and
                            // anchoring would guarantee the
                            // first dance pass comes from the
                            // old pool. The phase is computed
                            // from the same state the stage reads
                            // (an unloaded lyric sheet reads as
                            // DANCING here, matching the stage:
                            // the dance HAS entered in that
                            // case). rebuildFirstClip makes the
                            // call: intro → a fresh pick in the
                            // new pool; mid-dance → the anchor.
                            val introShowing = DancerActivity.phase(
                                positionMs,
                                DancerActivity.firstSungStartMs(
                                    lyrics, entry.song.artist, entry.song.title,
                                ),
                                DancerActivity.lastLyricEndMs(lyrics),
                            ) == DancerActivity.Phase.INVITING
                            val first = AmyVideoPack.rebuildFirstClip(
                                newPool, walk, introShowing, measured,
                                videoLastClipName, videoRotation,
                            )
                            if (first != null) {
                                amyDancePool = newPool
                                amyDanceRotation = DanceRotation(newPool, first)
                                if (introShowing) {
                                    // The fresh pick IS this
                                    // song's pick now — the same
                                    // bookkeeping startSong does
                                    // for the pick it makes.
                                    videoLastClipName = first.name
                                    videoRotation++
                                }
                            }
                        }
                    }
                }
            }
        }
        // Pick this song's dance clip: from the ENTRY
        // dancer's pool matching the tempo known at start,
        // rotated per song, never the previous song's clip.
        // (v1.1.0–v1.1.6 the entry dancer was always Amy;
        // since v1.1.7 a pack dancer's songs dance from her
        // own pack's catalogue.)
        val entryKey = Dancers.byKey(entry.dancerKey).key
        if (videoLiveFor(entryKey)) {
            val pool = AmyVideoPack.dancePool(videoCatalogueFor(entryKey), currentBpm)
            val pick = AmyVideoPack.pickNext(
                pool,
                currentBpm, videoLastClipName, videoRotation,
            )
            if (pick != null) {
                amyDanceClip = pick
                amyDancePool = pool
                amyDanceRotation = DanceRotation(pool, pick)
                videoLastClipName = pick.name
                videoRotation++
            }
        }
        entry.song.lyricsRef?.let { ref ->
            lifecycleScope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    try {
                        contentResolver.openInputStream(Uri.parse(ref))?.bufferedReader()?.readText()
                            ?.let { LrcParser.parse(it) } ?: emptyList()
                    } catch (e: Exception) {
                        emptyList()
                    }
                }
                if (app.state.nowPlaying?.song?.id == entry.song.id) {
                    // v1.0.74: credit lines （词：/曲：…) never reach
                    // the stage — most library files still carry
                    // them, and the audience never sings them.
                    lyrics = DancerActivity.displayLines(parsed)
                }
            }
        }
        if (cachedGain == null) {
            lifecycleScope.launch {
                val measured = withContext(Dispatchers.IO) { LoudnessAnalyzer.measureRmsDbfs(this@MainActivity, uri) }
                if (measured != null) {
                    app.prefs.setLoudnessDb(entry.song.id, measured)
                    if (app.state.nowPlaying?.song?.id == entry.song.id) {
                        controller.applyGainDb(AudioMath.normalizationGainDb(measured))
                    }
                }
            }
        }
    }

    // ---------- idle filler playback (v1.0.20) ----------

    /** A standalone filler entry: typed source marker, no orderer
     *  and no dancer snapshot, so dancer resolution falls back to
     *  the default dancer (Amy), exactly like an order that carried
     *  no pick. Never added to the PlayQueue, so it leaves no trace
     *  in any queue view. */
    private fun pickFillerEntry(): QueueEntry? {
        // v1.1.16: never deal a song already proven
        // unreachable this session.
        val pool = app.state.catalog.songs.filter { it.id !in unreachableSongIds }
        val song = fillerPicker.pick(pool) ?: return null
        return QueueEntry(song, "", EntrySource.FILLER)
    }

    /**
     * Start a filler song if the policy says the stage is free for
     * one. Returns true when a song was started. Called when the
     * library becomes ready and when the real queue drains
     * (naturally or by quit). There is no switch (v1.0.31): nobody
     * orders, filler simply starts.
     *
     * Screen rule (v1.0.24): the first filler song of a session —
     * the [FillerSession] entry edge — brings the player screen
     * forward from wherever the TV is (Browse, Admin), so a
     * filler session can never sing invisibly behind another
     * screen. Rollovers inside the session never touch the screen:
     * a host who backed out to Browse on purpose stays there, and
     * opens the player screen to find the filler song's full
     * picture — lyrics, dancer, title — because [startSong]
     * loaded it exactly like an ordered song. (Before v1.0.24 the
     * entry edge fired only from the old home screen and rollovers
     * never fired at all, which is how filler ended up singing
     * with no picture and no lyrics.)
     */
    private fun maybeStartFiller(): Boolean {
        val canStart = FillerPolicy.shouldAutoStart(
            catalogReady = app.state.catalog.songs.isNotEmpty(),
            queueIdle = app.state.queue.isIdle,
            somethingPlaying = app.state.nowPlaying != null || celebrating,
        )
        if (!canStart) return false
        val entry = pickFillerEntry() ?: return false
        startSong(entry)
        if (fillerSession.onFillerStarted()) screen = Screen.PLAYER
        return true
    }

    /** A filler song was quit, or its song-end ceremony has
     *  played out (v1.1.2: a filler finish gets the full
     *  ceremony first — see [onSongEndedNaturally]): straight
     *  to the next random pick. When no next pick can start
     *  (the library went away), the session is over and the
     *  stage simply idles where it is. */
    private fun startNextFillerOrIdle() {
        app.state.nowPlaying = null
        if (!maybeStartFiller()) {
            fillerSession.onStopped()
        }
    }

    private fun onSongEndedNaturally() {
        if (quitting) return
        runOnUiThread {
            val finished = app.state.nowPlaying ?: return@runOnUiThread
            // v1.1.2: EVERY song that finishes fully gets the
            // song-end ceremony (see Ceremony) — an ordered
            // song or an idle-filler song alike ("没人点歌就
            // 随便选歌，动作也在": the random fill's actions
            // are all there too). Only a quit skips it, and a
            // quit never reaches this flow. A filler was
            // never in the queue, so there is nothing to
            // advance for it; an ordered song advances the
            // queue as always.
            val wasFiller = finished.isFiller
            val next = if (wasFiller) null else app.state.advanceAfterFinish()
            // v1.1.4: did the finished song's OUTRO SHOW run
            // (Ceremony act 1 — the slow return, the solo
            // celebrate and the clapping all played during
            // the outro, while the track was still playing)?
            // It ran iff the song had a measurable outro:
            // the lyrics on state are still the finished
            // song's here, and the player's duration is the
            // finished track's. The answer selects the
            // post-track timeline (act 2).
            val outroShowRan = Ceremony.outroLengthMs(
                DancerActivity.lastLyricEndMs(lyrics),
                try { controller.player.duration } catch (e: Exception) { -1L },
            ) > 0L
            // The applause sound: on the outro path it
            // already rode the celebrate (and the group
            // clap, on a long outro) during the track — the
            // player screen plays it at those phases'
            // entries. On the no-outro path it opens the
            // post-track celebrate here, as before.
            if (!outroShowRan) playApplause()
            celebrating = true
            applauseStartMs = SystemClock.elapsedRealtime()
            ceremonyRunning = true
            ceremonyOutroShowRan = outroShowRan
            ceremonyNext = next
            ceremonyKeeperKey = next?.let { Dancers.byKey(it.dancerKey).key }
            ceremonyStartMs = applauseStartMs
            val token = ++celebrationToken
            lifecycleScope.launch {
                while (celebrationToken == token) {
                    delay(100)
                    if (celebrationToken != token) return@launch
                    val phase = Ceremony.phaseAt(
                        SystemClock.elapsedRealtime() - ceremonyStartMs,
                        outroShowRan,
                    )
                    if (phase == Ceremony.Phase.DONE) {
                        clearCeremony()
                        celebrating = false
                        // The ceremony belongs to the finished
                        // song and never aborts on queue edits;
                        // the only difference a next song makes
                        // is that playback now starts it —
                        // whatever heads the queue at this
                        // moment. With none, the stage falls
                        // back to the idle path (the next
                        // filler pick after a filler finish; the
                        // idle trigger after an ordered one).
                        val current = app.state.queue.current
                        when {
                            current != null -> startSong(current)
                            wasFiller -> startNextFillerOrIdle()
                            else -> {
                                app.state.nowPlaying = null
                                maybeStartFiller()
                            }
                        }
                        return@launch
                    }
                }
            }
        }
    }

    private fun quitCurrent() {
        quitting = true
        controller.stop()
        quitting = false
        celebrating = false
        celebrationToken++
        clearCeremony()
        app.state.interludeSeconds = 0
        if (app.state.nowPlaying?.isFiller == true) {
            // Cutting a filler song (the remote holder's 切歌 on a
            // background song): it was never in the queue, so there
            // is nothing to advance — just deal the next random one.
            startNextFillerOrIdle()
            return
        }
        val next = app.state.advanceAfterQuit()
        if (next == null) {
            app.state.nowPlaying = null
            // The stage is idle: the filler takes over (v1.0.24 —
            // quitting the last ordered song used to strand the TV
            // on a silent screen, unlike the natural-end drain).
            // If no filler can start (library empty), the stage
            // simply idles here (v1.0.31).
            maybeStartFiller()
        } else {
            startSong(next)
        }
    }

    /** The queue panel's "现在唱" (v1.0.27): the remote holder cuts
     *  straight to a waiting song. The state change happens first —
     *  if the row has already vanished (a phone deleted that song),
     *  nothing is touched and the current song plays on. Otherwise
     *  the cut song gets exactly the 不唱了 treatment — stopped
     *  dead, no applause, no handover ceremony — and the chosen
     *  song starts at once, with its own orderer's dancer (the
     *  plain [startSong] path resolves it). A filler song on the
     *  stage is cut the same way: it never entered the queue, so
     *  there is nothing of it to clean up, and [startSong] ends
     *  its filler session like any ordered start. */
    private fun jumpToWaiting(index: Int) {
        val entry = app.state.jumpWaitingAt(index) ?: return
        quitting = true
        controller.stop()
        quitting = false
        celebrating = false
        celebrationToken++
        clearCeremony()
        app.state.interludeSeconds = 0
        startSong(entry)
    }

    /** End the song-end ceremony's state (its driver coroutine
     *  is separately retired by the celebration token). */
    private fun clearCeremony() {
        ceremonyRunning = false
        ceremonyOutroShowRan = false
        ceremonyNext = null
        ceremonyKeeperKey = null
        // v1.1.5: a new song's celebrate has not played —
        // its completion report starts empty (see the
        // field's doc).
        celebrateClipDone = false
    }

    private fun playApplause() {
        try {
            applausePlayer?.release()
            applausePlayer = MediaPlayer().apply {
                assets.openFd("applause.wav").use { fd ->
                    setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                }
                prepare()
                start()
            }
        } catch (e: Exception) {
            // Applause is garnish; never let it break the flow.
        }
    }

    private fun orderFromTv(song: Song, dancerKey: String? = null) {
        // The TV's own orders carry the TV as orderer name, in the
        // interface's current language （电视 / TV). The dancer the
        // host just picked rides along and is frozen into the queue
        // entry (v1.0.52).
        app.state.order(song, s(TvKey.TV_ORDERER), dancerKey)
        if (app.state.queue.current != null) screen = Screen.PLAYER
    }

    /**
     * The TV order flow's dancer picker (v1.0.51): until then the
     * dancer choice lived only on the phone page, so a TV order
     * always danced with whatever the TV orderer had last picked
     * there — or the default. One step, no menus: the six dancers
     * as standing-frame cards, focus starting on the TV orderer's
     * stored pick (its name in gold), OK on a card places the
     * order with that dancer, Back cancels and orders nothing.
     * Names resolve through [dancerDisplayName], so custom names
     * and the UI language apply exactly as everywhere else on
     * the TV. The store is the phones' own [Prefs.dancerFor] /
     * [Prefs.setDancer], keyed by orderer name — the TV writes
     * only its own name's entry. Since v1.0.52 that store only
     * feeds this dialog's preselection: the confirmed pick is
     * snapshotted into the queue entry by the caller and binds
     * to the song, not to the TV orderer name.
     */
    @Composable
    private fun TvDancerPickerDialog(
        song: Song,
        compact: Boolean,
        onPick: (Dancer) -> Unit,
        onCancel: () -> Unit,
    ) {
        val storedKey = app.prefs.dancerFor(s(TvKey.TV_ORDERER))
        val preselected = Dancers.byKey(storedKey)
        val cardRequesters = remember {
            Dancers.ALL.associate { it.key to FocusRequester() }
        }
        // Focus starts on the stored pick, so a host who always
        // wants the same dancer is one OK away from ordering.
        LaunchedEffect(song.id) {
            try {
                cardRequesters[preselected.key]?.requestFocus()
            } catch (e: Exception) {
                // Card not composed yet; the first D-pad press
                // resolves focus spatially instead.
            }
        }
        Dialog(
            onDismissRequest = onCancel,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(if (compact) 0.94f else 0.82f)
                    .background(cardBg, RoundedCornerShape(16.dp))
                    .padding(if (compact) 14.dp else 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    s(TvKey.DANCER_PICK_TITLE), color = Color.White,
                    fontSize = (if (compact) 17 else 22).sp, fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    song.displayName, color = gold,
                    fontSize = (if (compact) 13 else 16).sp, maxLines = 1,
                )
                Spacer(Modifier.height(if (compact) 8.dp else 14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)) {
                    Dancers.ALL.forEach { dancer ->
                        TvDancerPickCard(
                            dancer = dancer,
                            compact = compact,
                            isStored = dancer.key == preselected.key,
                            focusRequester = cardRequesters[dancer.key] ?: FocusRequester(),
                            onClick = { onPick(dancer) },
                        )
                    }
                    // v1.1.0: ONE trailing placeholder — the
                    // next dancer, whoever she will be: a
                    // back-view shadow with a glowing "?".
                    // Not focusable, not clickable; future
                    // dancers append BEFORE it, so it always
                    // stays last (the user's packaging rule).
                    TvDancerMysteryCard(compact = compact)
                }
                Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
                Text(
                    s(TvKey.DANCER_PICK_HINT), color = soft,
                    fontSize = (if (compact) 11 else 13).sp,
                )
            }
        }
    }

    /** One dancer card of the TV picker: the standing frame over
     *  the dancer's display name. The stored pick's name is gold;
     *  the focused card carries the gold border, like every other
     *  focusable row on the TV. */
    @Composable
    private fun TvDancerPickCard(
        dancer: Dancer,
        compact: Boolean,
        isStored: Boolean,
        focusRequester: FocusRequester,
        onClick: () -> Unit,
    ) {
        var focused by remember { mutableStateOf(false) }
        // v1.1.11: every dancer's card art is the app's
        // normalized picker portrait (see
        // KaraokeApp.pickerPortrait) — built-in and pack
        // dancers alike arrive as bitmaps on one shared canvas
        // with one shared figure geometry, so all figures stand
        // the same height in this row. (Before, Amy's drawable
        // and the packs' PNGs reached the card through
        // different shapes and rendered at different heights.)
        val portrait = remember(dancer.key) { app.pickerPortrait(dancer) }
        Column(
            modifier = Modifier
                .border(2.dp, if (focused) gold else Color.Transparent, RoundedCornerShape(10.dp))
                .background(if (focused) Color(0xFF22376E) else Color.Transparent, RoundedCornerShape(10.dp))
                .focusRequester(focusRequester)
                .onFocusChanged { focused = it.isFocused; noteFocus("picker:" + dancer.key, it.isFocused) }
                .clickable { onClick() }
                .padding(if (compact) 4.dp else 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (portrait != null) {
                Image(
                    bitmap = portrait.asImageBitmap(),
                    contentDescription = dancerDisplayName(dancer.key),
                    modifier = Modifier.height(if (compact) 72.dp else 104.dp)
                        .aspectRatio(SpotlightGeom.FRAME_ASPECT),
                    contentScale = ContentScale.Fit,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                dancerDisplayName(dancer.key),
                color = if (isStored) gold else Color.White,
                fontSize = (if (compact) 11 else 13).sp,
                fontWeight = if (isStored) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
            )
        }
    }

    /**
     * The v1.1.0 placeholder card: the next dancer's empty
     * seat. A back-view silhouette — head and shoulders drawn
     * as dark shapes over a soft halo — with a glowing "?"
     * on the back, in exactly the pick card's footprint. It
     * takes no focus and no clicks: there is nobody to pick
     * yet. Drawn in code (no artwork exists for a dancer who
     * doesn't exist).
     */
    @Composable
    private fun TvDancerMysteryCard(compact: Boolean) {
        val figureH = if (compact) 72.dp else 104.dp
        Column(
            modifier = Modifier.padding(if (compact) 4.dp else 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.height(figureH)
                    .aspectRatio(SpotlightGeom.FRAME_ASPECT),
                contentAlignment = Alignment.Center,
            ) {
                // Soft halo behind the shadow.
                Box(
                    modifier = Modifier.fillMaxSize(0.92f)
                        .background(
                            Color(0xFF35509E).copy(alpha = 0.28f),
                            RoundedCornerShape(50),
                        ),
                )
                // The back view: shoulders + head, near-black.
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.size(figureH * 0.30f)
                            .background(Color(0xFF0A0E1E), RoundedCornerShape(50)),
                    )
                    Box(
                        modifier = Modifier.width(figureH * 0.78f)
                            .height(figureH * 0.52f)
                            .offset(y = (-figureH * 0.05f))
                            .background(
                                Color(0xFF0A0E1E),
                                RoundedCornerShape(
                                    topStartPercent = 50, topEndPercent = 50,
                                    bottomStartPercent = 18, bottomEndPercent = 18,
                                ),
                            ),
                    )
                }
                // The glowing "?" on her back: the focus pink
                // halo layers under a gold glyph (TextGlow —
                // no blur, the API-30 rule).
                Box(contentAlignment = Alignment.Center) {
                    for ((dx, dy, alpha) in TextGlow.LAYERS) {
                        Text(
                            "?", color = ControlGlow.FOCUS_COLOR.copy(alpha = alpha),
                            fontSize = (if (compact) 22 else 30).sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.offset(dx.dp, dy.dp),
                        )
                    }
                    Text(
                        "?", color = gold,
                        fontSize = (if (compact) 22 else 30).sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "?", color = soft,
                fontSize = (if (compact) 11 else 13).sp,
                maxLines = 1,
            )
        }
    }

    // ---------- screens ----------

    // ---------- admin: settings behind the gear ----------

    /**
     * The TV admin page — everything settable lives here since
     * v1.0.26 (the user's layout: 选文件夹、改名、改颜色进后台，
     * 改中英在前台）: the library folder and rescan, the sweep
     * colour, and the dancer renames (v1.0.21). Renaming is
     * TV-only: the phone server reads the names for its picker
     * cards but has no write path. Rows carry the dancer's
     * standing frame so the host recognises who is who even after
     * a rename; a renamed row also shows the default it would
     * fall back to.
     *
     * Two doors lead here (the player screen's gear since
     * v1.0.29, and the browse page's gear since v1.0.31); Back
     * returns through whichever door was used ([adminReturnTo]).
     * Coming here never touches playback — the song on stage
     * keeps singing behind the settings. The page footer carries
     * the version number and, under it, the credit line that used
     * to sit at the retired home screen's bottom (v1.0.31); since
     * v1.0.35 the diagnostics line lives just above the version —
     * it moved off the stage, where it only ever served debugging.
     */
    @Composable
    private fun AdminScreen(compact: Boolean) {
        BackHandler { screen = adminReturnTo }
        val state = app.state
        // v1.0.35: the diagnostics section at this page's foot
        // must stay live, but the stage's 33 ms ticker stops with
        // the player screen's composition — so while this page is
        // up, a slower local ticker keeps the same positionMs /
        // durationMs state fresh from the (still singing) player.
        var diagTick by remember { mutableStateOf(0L) }
        // v1.0.65: entering this page requests its anchor —
        // the folder-picker card. Like the browse page, this
        // page used to request no initial focus at all, so a
        // remote arriving from the gear had nowhere to land.
        LaunchedEffect(Unit) {
            requestFocusWithRetry(adminInitialRequester, "admin:")
        }
        LaunchedEffect(Unit) {
            while (true) {
                positionMs = try { controller.player.currentPosition } catch (e: Exception) { 0L }
                durationMs = try { controller.player.duration } catch (e: Exception) { -1L }
                diagTick = SystemClock.elapsedRealtime()
                delay(250)
            }
        }
        // The corner card overlay is pinned top-right here too;
        // reserve its width so no row slides under it (same
        // pattern as BrowseScreen). Since v1.0.42 the corner is
        // always occupied — the QR, or its waiting-for-network
        // placeholder when there is no address — so the reserve
        // is unconditional (it also keeps rows from jumping
        // sideways when the network comes and goes).
        val qrEndReserve = if (compact) 88.dp else 112.dp
        // The library folder picker lives here now (v1.0.26);
        // the picked tree goes through the same handling the
        // home button always used.
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) onLibraryFolderPicked(uri)
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(
                start = if (compact) 14.dp else 28.dp,
                top = if (compact) 14.dp else 28.dp,
                bottom = if (compact) 14.dp else 28.dp,
                end = (if (compact) 14.dp else 28.dp) + qrEndReserve,
            ).verticalScroll(rememberScrollState()),
        ) {
            Text(s(TvKey.ADMIN_TITLE), color = gold, fontSize = (if (compact) 22 else 32).sp, fontWeight = FontWeight.Bold)
            // --- library (v1.0.26: moved in from the home screen,
            // together with the scan status and the server-down
            // warning that used to sit under the home title) ---
            Spacer(Modifier.height(if (compact) 8.dp else 14.dp))
            AdminSectionTitle(s(TvKey.ADMIN_LIBRARY_TITLE), compact)
            val folderLabel = libraryFolderLabel()
            Text(
                if (folderLabel != null) s(TvKey.ADMIN_LIBRARY_CURRENT, folderLabel)
                else s(TvKey.ADMIN_LIBRARY_NONE),
                color = soft, fontSize = (if (compact) 13 else 16).sp,
            )
            Text(
                when {
                    scanning -> s(TvKey.SCANNING)
                    state.catalog.songs.isEmpty() -> s(TvKey.PICK_FOLDER)
                    else -> s(TvKey.LIBRARY_COUNT, state.catalog.songs.size)
                },
                color = soft, fontSize = (if (compact) 13 else 16).sp,
            )
            if (libraryDriveLost) {
                // v1.1.16: the drive-loss prompt — the
                // catalogue above is the kept cache; picking
                // the folder again (same drive) restores
                // every URI.
                Text(
                    s(TvKey.DRIVE_MISSING_RESELECT),
                    color = Color(0xFFFF7043), fontSize = (if (compact) 12 else 15).sp,
                )
            }
            if (!app.serverAlive) {
                Text(
                    s(TvKey.SERVER_DOWN) +
                        (app.serverError?.let { "（$it）" } ?: ""),
                    color = Color(0xFFFF7043), fontSize = (if (compact) 12 else 15).sp,
                )
            }
            Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EntryCard(
                    s(TvKey.PICK_FOLDER_BTN), compact,
                    // v1.0.65: the page's initial-focus anchor.
                    Modifier.focusRequester(adminInitialRequester),
                ) { picker.launch(null) }
                EntryCard(s(TvKey.RESCAN), compact) {
                    app.prefs.libraryTreeUri?.let { rescan(Uri.parse(it)) }
                }
            }
            // --- sweep colour (v1.0.26, new): gold by default,
            // light green / light pink the softer alternatives;
            // the pick is persisted and recolours the player from
            // the next frame on, even mid-song ---
            Spacer(Modifier.height(if (compact) 10.dp else 18.dp))
            AdminSectionTitle(s(TvKey.ADMIN_SWEEP_TITLE), compact)
            Spacer(Modifier.height(if (compact) 4.dp else 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(s(TvKey.SWEEP_GOLD), sweepColor == SweepColor.GOLD) {
                    sweepColor = SweepColor.GOLD
                    app.prefs.sweepColor = SweepColor.GOLD
                }
                Chip(s(TvKey.SWEEP_GREEN), sweepColor == SweepColor.LIGHT_GREEN) {
                    sweepColor = SweepColor.LIGHT_GREEN
                    app.prefs.sweepColor = SweepColor.LIGHT_GREEN
                }
                Chip(s(TvKey.SWEEP_PINK), sweepColor == SweepColor.LIGHT_PINK) {
                    sweepColor = SweepColor.LIGHT_PINK
                    app.prefs.sweepColor = SweepColor.LIGHT_PINK
                }
            }
            // --- picture quality tier (v1.1.16): auto rides
            // the measured frame time; a locked tier stays
            // until the host changes it. Decorations only —
            // lyrics, dancer and controls never degrade. ---
            Spacer(Modifier.height(if (compact) 10.dp else 18.dp))
            AdminSectionTitle(s(TvKey.QUALITY_TITLE), compact)
            Spacer(Modifier.height(if (compact) 4.dp else 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(s(TvKey.QUALITY_AUTO), tierLock == "auto") {
                    tierLock = "auto"
                    app.prefs.qualityTierLock = "auto"
                }
                // v1.1.18: the host's explicit lock applies
                // to the decorations at once (appliedTier) —
                // only the controller's own mid-song steps
                // wait for a song boundary.
                Chip(s(TvKey.QUALITY_FULL), tierLock == "FULL") {
                    tierLock = "FULL"
                    app.prefs.qualityTierLock = "FULL"
                    qualityTier = QualityTier.FULL
                    appliedTier = QualityTier.FULL
                }
                Chip(s(TvKey.QUALITY_REDUCED), tierLock == "REDUCED") {
                    tierLock = "REDUCED"
                    app.prefs.qualityTierLock = "REDUCED"
                    qualityTier = QualityTier.REDUCED
                    appliedTier = QualityTier.REDUCED
                }
                Chip(s(TvKey.QUALITY_MINIMAL), tierLock == "MINIMAL") {
                    tierLock = "MINIMAL"
                    app.prefs.qualityTierLock = "MINIMAL"
                    qualityTier = QualityTier.MINIMAL
                    appliedTier = QualityTier.MINIMAL
                }
            }
            // --- rename the dancers (v1.0.21, unchanged) ---
            Spacer(Modifier.height(if (compact) 10.dp else 18.dp))
            Text(s(TvKey.ADMIN_HINT), color = soft, fontSize = (if (compact) 13 else 16).sp)
            Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Dancers.ALL.forEach { dancer ->
                    AdminDancerRow(dancer, compact) { showRenameDialog(dancer) }
                }
            }
            Spacer(Modifier.height(if (compact) 10.dp else 18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EntryCard(s(TvKey.RESET_DANCER), compact) { resetDancers() }
                EntryCard(s(TvKey.ADMIN_RESTORE), compact) { confirmRestoreNames = true }
                EntryCard(s(TvKey.ADMIN_BACK), compact) { screen = adminReturnTo }
            }
            // --- diagnostics (v1.0.35): the small-print line that
            // sat above the stage's control bar until v1.0.34 lives
            // here now, just above the version footer — same
            // assembly (diagnosticsText), kept live by this page's
            // own ticker. Reading diagTick subscribes this section
            // to the ticker, so the line refreshes even while the
            // position stands still (paused / ended). ---
            Spacer(Modifier.height(if (compact) 10.dp else 18.dp))
            AdminSectionTitle(s(TvKey.ADMIN_DIAG_TITLE), compact)
            Spacer(Modifier.height(if (compact) 4.dp else 6.dp))
            if (diagTick >= 0L) {
                Text(
                    diagnosticsText(state.nowPlaying),
                    color = soft.copy(alpha = 0.8f),
                    fontSize = (if (compact) 11 else 12).sp,
                )
            }
            // Version footer (v1.0.26): the host kept forgetting
            // which build was installed, so the admin page states
            // it — the real versionName off the installed package
            // (see installedVersionName), never a typed-in string
            // someone would have to remember to bump.
            installedVersionName()?.let { version ->
                Spacer(Modifier.height(if (compact) 8.dp else 12.dp))
                Text(
                    s(TvKey.ADMIN_VERSION, version),
                    color = soft.copy(alpha = 0.6f),
                    fontSize = (if (compact) 11 else 13).sp,
                )
            }
            // About (v1.1.16, replaces the old credit line at
            // the user's word): what the app is, and the
            // host's WeChat — tap to copy, or scan the code.
            Spacer(Modifier.height(if (compact) 10.dp else 18.dp))
            AdminSectionTitle(s(TvKey.ABOUT_TITLE), compact)
            Spacer(Modifier.height(if (compact) 4.dp else 6.dp))
            Text(
                s(TvKey.ABOUT_DESC),
                color = soft, fontSize = (if (compact) 13 else 16).sp,
            )
            Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
            val clipboard = LocalClipboardManager.current
            var wechatFocused by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .border(
                        2.dp,
                        if (wechatFocused) gold else Color.Transparent,
                        RoundedCornerShape(10.dp),
                    )
                    .background(
                        if (wechatFocused) cardBg else Color.Transparent,
                        RoundedCornerShape(10.dp),
                    )
                    .focusRequester(wechatRequester)
                    .onFocusChanged {
                        wechatFocused = it.isFocused
                        noteFocus("admin:wechat", it.isFocused)
                    }
                    .clickable {
                        clipboard.setText(AnnotatedString("danny441882"))
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.wechat_qr),
                    contentDescription = s(TvKey.ABOUT_WECHAT),
                    modifier = Modifier.size(if (compact) 84.dp else 120.dp),
                )
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        s(TvKey.ABOUT_WECHAT),
                        color = Color.White,
                        fontSize = (if (compact) 16 else 21).sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        s(TvKey.ABOUT_WECHAT_HINT),
                        color = soft, fontSize = (if (compact) 12 else 15).sp,
                    )
                }
            }
        }
        if (confirmRestoreNames) {
            AlertDialog(
                onDismissRequest = { confirmRestoreNames = false },
                title = { Text(s(TvKey.ADMIN_RESTORE_TITLE)) },
                text = { Text(s(TvKey.ADMIN_RESTORE_TEXT)) },
                confirmButton = {
                    DialogConfirmButton(s(TvKey.ADMIN_RESTORE_CONFIRM)) {
                        confirmRestoreNames = false
                        app.prefs.clearCustomDancerNames()
                        customDancerNames = emptyMap()
                    }
                },
                dismissButton = {
                    DialogCancelButton(s(TvKey.CANCEL)) {
                        confirmRestoreNames = false
                    }
                },
            )
        }
    }

    @Composable
    private fun AdminDancerRow(dancer: Dancer, compact: Boolean, onClick: () -> Unit) {
        var focused by remember { mutableStateOf(false) }
        // v1.1.11: the row shows the same normalized picker
        // portrait as the picker cards (see TvDancerPickCard).
        val portrait = remember(dancer.key) { app.pickerPortrait(dancer) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, if (focused) gold else Color.Transparent, RoundedCornerShape(10.dp))
                .background(if (focused) cardBg else Color.Transparent, RoundedCornerShape(10.dp))
                .onFocusChanged { focused = it.isFocused; noteFocus("admin:dancer:" + dancer.key, it.isFocused) }
                .clickable { onClick() }
                .padding(horizontal = 12.dp, vertical = if (compact) 4.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (portrait != null) {
                Image(
                    bitmap = portrait.asImageBitmap(),
                    contentDescription = dancerDisplayName(dancer.key),
                    modifier = Modifier
                        .height(if (compact) 40.dp else 56.dp)
                        .width(if (compact) 32.dp else 44.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Text(
                dancerDisplayName(dancer.key),
                color = Color.White,
                fontSize = (if (compact) 16 else 21).sp,
                fontWeight = FontWeight.Bold,
            )
            // v1.1.10: the "默认：X" note shows only when the
            // displayed name actually differs from the default
            // (see DancerNames.defaultNameNote) — a stored entry
            // equal to the default no longer earns a redundant
            // note repeating the name already on the row.
            val defaultNote = DancerNames.defaultNameNote(dancer.key, uiLang, customDancerNames)
            if (defaultNote != null) {
                Spacer(Modifier.width(10.dp))
                Text(
                    s(TvKey.ADMIN_DEFAULT, defaultNote),
                    color = soft, fontSize = (if (compact) 12 else 15).sp,
                )
            }
        }
    }

    /**
     * The rename editor: a native EditText dialog, so the Shield
     * gets its Leanback keyboard and a phone in landscape the
     * regular soft keyboard. Prefilled with the current display
     * name, fully selected, so typing simply replaces it. The
     * input filter caps the name at [DancerNames.MAX_NAME_LENGTH]
     * characters while typing; an edit that cleans down to
     * nothing is not saved — the old name stands.
     */
    private fun showRenameDialog(dancer: Dancer) {
        val current = dancerDisplayName(dancer.key)
        val edit = EditText(this).apply {
            setText(current)
            setSelectAllOnFocus(true)
            isSingleLine = true
            hint = s(TvKey.ADMIN_NAME_HINT)
            filters = arrayOf(InputFilter.LengthFilter(DancerNames.MAX_NAME_LENGTH))
        }
        android.app.AlertDialog.Builder(this)
            .setTitle(s(TvKey.ADMIN_RENAME_TITLE, current))
            .setView(edit)
            .setPositiveButton(s(TvKey.SAVE)) { _, _ ->
                val clean = DancerNames.sanitize(edit.text?.toString())
                if (clean != null) {
                    app.prefs.setCustomDancerName(dancer.key, clean)
                    customDancerNames = app.prefs.customDancerNames()
                }
            }
            .setNegativeButton(s(TvKey.CANCEL), null)
            .show()
        edit.requestFocus()
    }

    /**
     * The browse search field's editor (v1.0.46): the same native
     * EditText dialog pattern as the rename editor, so the Shield
     * gets its Leanback keyboard. Prefilled with the current
     * query — which is how a voice result stays editable: tap the
     * field, fix the misheard character, save. Saving an empty
     * field clears the search.
     */
    private fun showSearchDialog() {
        val edit = EditText(this).apply {
            setText(browseQuery)
            setSelectAllOnFocus(true)
            isSingleLine = true
            hint = s(TvKey.SEARCH_EDIT_HINT)
        }
        android.app.AlertDialog.Builder(this)
            .setTitle(s(TvKey.SEARCH_HINT))
            .setView(edit)
            .setPositiveButton(s(TvKey.SAVE)) { _, _ ->
                applyBrowseQuery(edit.text?.toString()?.trim().orEmpty())
            }
            .setNegativeButton(s(TvKey.CANCEL), null)
            .show()
        edit.requestFocus()
    }

    private var listType by mutableStateOf(ListType.SONGS)
    private var filterLang by mutableStateOf<Language?>(null)
    private var filterGender by mutableStateOf<Gender?>(null)
    private var filterArtist by mutableStateOf<String?>(null)
    private var special by mutableStateOf(Special.NONE)

    // ---------- browse search + voice search (v1.0.46) ----------

    /** The browse page's search query. Typed via the search
     *  field's editor dialog or filled by voice recognition; it
     *  narrows whatever list the chips selected, through the same
     *  text/pinyin-initials matching the phone page uses
     *  ([PinyinInitials.matches]). Editable at all times — a
     *  misheard character from voice input is fixed by tapping
     *  the field, never by re-speaking. */
    private var browseQuery by mutableStateOf("")
    /** True while the system recognizer is listening; drives the
     *  "正在听…" overlay on the browse page. */
    private var voiceListening by mutableStateOf(false)
    /** One short line of voice-search feedback under the search
     *  row (denied / not heard / error / no service). */
    private var voiceHint by mutableStateOf<String?>(null)
    /** Set once the host refuses the microphone permission: the
     *  🎤 button then just shows the type-instead hint and never
     *  re-pops the system permission dialog (the user's rule:
     *  ask once, don't nag). */
    private var voicePermDenied by mutableStateOf(false)
    private var speechRecognizer: SpeechRecognizer? = null
    /** Focus anchors for the voice flow: after a result lands,
     *  focus goes to the first result row; after an error, back
     *  to the 🎤 button. Plain fields (not remember) because the
     *  recognizer's listener — an activity callback, not a
     *  composable — is what asks for the moves. */
    private val voiceButtonRequester = FocusRequester()
    private val firstResultRequester = FocusRequester()
    // v1.0.65: one initial-focus anchor per screen, held here
    // (not remember) so the root's rescue net can re-anchor
    // focus to the CURRENT screen's first control whenever a
    // navigation key arrives and nothing holds focus (see
    // FocusRescue). Each screen also requests its own anchor
    // on entry — the anchor being shared is what lets the
    // net and the entry effects aim at the same control.
    private val playerControlRequester = FocusRequester()
    private val browseInitialRequester = FocusRequester()
    private val adminInitialRequester = FocusRequester()
    /** v1.1.18: rescue fallback anchors — if a screen's
     *  primary anchor cannot take focus (mid-transition,
     *  disposed), the net walks to the next control that
     *  is always composed on that screen instead of
     *  retrying a dead requester until it gives up. */
    private val gearRequester = FocusRequester()
    private val wechatRequester = FocusRequester()
    /** v1.1.18: rescue single-flight + firing count for
     *  diagnostics (rescue=ok:<label>#<n> proves the net
     *  fired and landed, in one screenshot). */
    private var rescueJob: kotlinx.coroutines.Job? = null
    private var rescueCount = 0

    /** v1.1.18: every focusable control reports gain AND
     *  loss through here (see FocusRescue.labelAfter) so
     *  the holder label is always truthful — through
     *  v1.1.17 loss never cleared it, and a stale label
     *  vetoed the rescue net while the remote stayed
     *  dead for the rest of the song. */
    private fun noteFocus(ownLabel: String, isFocused: Boolean) {
        focusHolderLabel = FocusRescue.labelAfter(
            focusHolderLabel, ownLabel, isFocused,
        )
    }
    // v1.0.66: the browse search field's own anchor — the
    // clear chip next to it disposes ITSELF when clicked
    // (it only exists while a query stands), so its click
    // hands focus here explicitly instead of stranding it.
    private val searchFieldRequester = FocusRequester()
    /** Whether ANY node in the composition currently holds
     *  focus; fed by the root's onFocusEvent (hasFocus). */
    private var hasAnyFocus by mutableStateOf(false)
    /** The TV dancer dialog's focus return: when it closes
     *  (pick or cancel), focus goes back to the song row that
     *  opened it — the browse screen performs the move when
     *  this tick bumps, after the dialog has left. */
    private var browseRowFocusTick by mutableStateOf(0)
    private var browseRowFocusSongId: String? = null
    /** Bumped by [applyBrowseQuery]; a LaunchedEffect on the
     *  browse page performs the actual focus move once the
     *  filtered list has recomposed. */
    private var focusFirstResultTick by mutableStateOf(0)

    private fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * A new query takes effect: voice results land on the songs
     * list (a spoken singer name finds their songs — the matcher
     * checks artist too) across the whole library, so the
     * favourites/recents special is cleared; the language, gender
     * and singer chips keep whatever they were. Focus then moves
     * to the first result so the remote can take it from there.
     */
    private fun applyBrowseQuery(text: String) {
        browseQuery = text
        if (text.isNotBlank()) {
            listType = ListType.SONGS
            special = Special.NONE
        }
        voiceHint = null
        focusFirstResultTick++
    }

    /** v1.0.65: land focus on the current screen's anchor —
     *  the rescue net's one move (see FocusRescue).
     *
     *  v1.1.18: bulletproofed after the remote died twice
     *  in five minutes on v1.1.17 and stayed dead. The
     *  first attempt happens SYNCHRONOUSLY on the press
     *  (focus lands within that same press, not after
     *  retries the user cannot see); the anchor chain
     *  falls back to always-composed controls if the
     *  primary cannot take focus; the retry persists up
     *  to ~5 s single-flight (presses during a rescue do
     *  not pile up competing loops); and the outcome —
     *  with a firing count — is recorded for diagnostics
     *  either way. */
    private fun rescueFocus() {
        if (rescueJob?.isActive == true) return
        rescueCount++
        val attempt = rescueCount
        val chain = when (screen) {
            Screen.PLAYER -> listOf(playerControlRequester, gearRequester)
            Screen.BROWSE -> listOf(
                browseInitialRequester, searchFieldRequester,
                voiceButtonRequester, gearRequester,
            )
            Screen.ADMIN -> listOf(adminInitialRequester, wechatRequester)
        }
        // Synchronous first attempt, primary anchor first.
        for (requester in chain) {
            try {
                if (requester.requestFocus()) break
            } catch (e: Exception) {
                // Anchor not composed; try the next one.
            }
        }
        if (focusHolderLabel != "none" && hasAnyFocus) {
            rescueResult = "ok:" + focusHolderLabel + "#" + attempt
            return
        }
        rescueJob = lifecycleScope.launch {
            // Persist until the label lands (a transition
            // may need a beat to compose the anchor), then
            // record the outcome. The watchdog re-fires if
            // this round still fails, so a vacuum cannot
            // outlive ~5 s without another attempt.
            repeat(42) {
                delay(60)
                if (focusHolderLabel != "none" && hasAnyFocus) {
                    rescueResult = "ok:" + focusHolderLabel + "#" + attempt
                    return@launch
                }
                for (requester in chain) {
                    try {
                        if (requester.requestFocus()) break
                    } catch (e: Exception) {
                        // Anchor not composed yet; next round.
                    }
                }
                delay(60)
            }
            rescueResult =
                "fail:" + screen.name.lowercase() + "#" + attempt
        }
    }

    /** v1.1.18: a dialog that owns the remote right now —
     *  the focus watchdog must not re-anchor behind it
     *  (dialog buttons label themselves dialog:* and take
     *  initial focus, so a healthy dialog never reads as
     *  a vacuum anyway; this is the belt to that braces). */
    private fun dialogOpen(): Boolean =
        confirmQuit || pendingTvOrder != null ||
            confirmRestoreNames || voiceListening

    /** v1.1.18: the focus watchdog — recovery must not
     *  wait for a key press the user may not think to
     *  make, and on v1.1.17 presses did not recover it
     *  either. Every 500 ms, a visible focus vacuum (or a
     *  stale dialog label after dismissal) re-anchors
     *  proactively. Gated to key input mode: on a touch
     *  phone a focus vacuum is normal and the glow must
     *  not chase the anchor after every tap. */
    private fun startFocusWatchdog() {
        lifecycleScope.launch {
            while (true) {
                delay(500)
                // v1.1.19: read touch mode LIVE. The label
                // only updates on a key dispatch, so after
                // the user picked up an air mouse it stayed
                // "keys" for 13 minutes while every rescue
                // fought touch mode and recorded
                // fail:admin (Shield 2026-12-27, mouse
                // cursor in the diagnostics photo). In
                // touch mode a focus vacuum is normal; a
                // real D-pad press exits touch mode and
                // the dispatch path rescues then.
                inputModeLabel =
                    if (window.decorView.isInTouchMode) "touch" else "keys"
                if (inputModeLabel != "keys") continue
                if (dialogOpen()) continue
                val staleDialogLabel =
                    focusHolderLabel.startsWith("dialog:")
                if (staleDialogLabel ||
                    FocusRescue.shouldRescue(
                        focusHolderLabel, hasAnyFocus,
                    )
                ) {
                    rescueFocus()
                }
            }
        }
    }

    private fun refocusVoiceButton() {
        try {
            voiceButtonRequester.requestFocus()
        } catch (e: Exception) {
            // Button not composed (page left mid-listen): nowhere
            // to send focus; the next D-pad press resolves it.
        }
    }

    /** v1.0.66: hand focus to the browse search field —
     *  the clear chip's exit move (it removes itself from
     *  the tree in the same click that clears the query). */
    private fun refocusSearchField() {
        try {
            searchFieldRequester.requestFocus()
        } catch (e: Exception) {
            // Field not composed (page left mid-clear): the
            // rescue net covers the next D-pad press.
        }
    }

    private val voiceListener = object : RecognitionListener {
        override fun onResults(results: Bundle?) {
            voiceListening = false
            val heard = VoiceSearch.firstCandidate(
                results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION),
            )
            if (heard != null) {
                applyBrowseQuery(heard)
            } else {
                voiceHint = s(TvKey.VOICE_NOT_HEARD)
                refocusVoiceButton()
            }
        }

        override fun onError(error: Int) {
            voiceListening = false
            voiceHint = s(TvKey.VOICE_ERROR)
            refocusVoiceButton()
        }

        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onPartialResults(partialResults: Bundle?) = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    /**
     * Start the system recognizer in the UI's language. Callers
     * have already checked availability and permission; the
     * availability check is repeated here so no path can crash on
     * a service-less device.
     */
    private fun startVoiceListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            voiceHint = s(TvKey.VOICE_NO_SERVICE)
            return
        }
        val recognizer = speechRecognizer
            ?: SpeechRecognizer.createSpeechRecognizer(this).also { speechRecognizer = it }
        recognizer.setRecognitionListener(voiceListener)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, VoiceSearch.languageTag(uiLang))
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        voiceHint = null
        voiceListening = true
        try {
            recognizer.startListening(intent)
        } catch (e: Exception) {
            voiceListening = false
            voiceHint = s(TvKey.VOICE_ERROR)
        }
    }

    private fun cancelVoiceListening() {
        try {
            speechRecognizer?.cancel()
        } catch (e: Exception) {
            // Already idle/torn down: the overlay state below is
            // what the user sees, and it is reset either way.
        }
        voiceListening = false
    }

    private fun openBrowse(type: ListType, lang: Language?, gender: Gender?, sp: Special) {
        listType = type; filterLang = lang; filterGender = gender; filterArtist = null; special = sp
        screen = Screen.BROWSE
    }

    @Composable
    private fun BrowseScreen(compact: Boolean) {
        BackHandler { screen = Screen.PLAYER }
        @Suppress("UNUSED_VARIABLE") val versionTick = app.state.version
        val catalog = app.state.catalog
        // Voice search (v1.0.46): service availability is a device
        // fact, read once per entry to this page. The permission
        // ask is a Compose launcher owned by this screen; the
        // recognizer itself and its state live on the activity
        // (its listener is an activity callback).
        val voiceAvailable = remember { SpeechRecognizer.isRecognitionAvailable(this@MainActivity) }
        var showVoiceRationale by remember { mutableStateOf(false) }
        val voicePermLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted ->
            if (granted) {
                startVoiceListening()
            } else {
                voicePermDenied = true
                voiceHint = s(TvKey.VOICE_DENIED)
                refocusVoiceButton()
            }
        }
        // v1.0.65: entering this page requests its anchor —
        // the first entry card. Until this version the page
        // requested NO initial focus: the player screen's
        // focused chip is disposed on the way in, its focus
        // owner dies with it, and the remote lands nowhere.
        LaunchedEffect(Unit) {
            requestFocusWithRetry(browseInitialRequester, "browse:")
        }
        // Per-song focus anchors, so the dancer dialog can
        // hand focus back to the exact row that opened it.
        val browseRowRequesters = remember { mutableStateMapOf<String, FocusRequester>() }
        LaunchedEffect(browseRowFocusTick) {
            if (browseRowFocusTick > 0) {
                val id = browseRowFocusSongId
                if (id != null) {
                    try {
                        browseRowRequesters[id]?.requestFocus()
                    } catch (e: Exception) {
                        // Row scrolled off / filtered out: the
                        // rescue net covers the next press.
                    }
                }
            }
        }
        // A fresh query (voice result or typed save) asks for
        // focus on the first result row; the move runs here, after
        // the filtered list has recomposed with the new query.
        LaunchedEffect(focusFirstResultTick) {
            if (focusFirstResultTick > 0) {
                try {
                    firstResultRequester.requestFocus()
                } catch (e: Exception) {
                    // No results composed (empty list): focus
                    // stays where it is.
                }
            }
        }
        val onVoiceClick: () -> Unit = {
            when {
                !VoiceSearch.buttonEnabled(voiceAvailable) ->
                    voiceHint = s(TvKey.VOICE_NO_SERVICE)
                hasMicPermission() -> startVoiceListening()
                voicePermDenied -> voiceHint = s(TvKey.VOICE_DENIED)
                else -> showVoiceRationale = true
            }
        }
        // The corner card is pinned top-right (v1.0.19): browse content
        // reserves the card's width on the right so neither the
        // filter chips nor the list rows slide under it. Since
        // v1.0.42 the corner is always occupied — the QR, or its
        // waiting-for-network placeholder — so the reserve is
        // unconditional.
        val qrEndReserve = if (compact) 88.dp else 112.dp
        Column(
            modifier = Modifier.fillMaxSize().padding(
                start = if (compact) 12.dp else 24.dp,
                top = if (compact) 12.dp else 24.dp,
                bottom = if (compact) 12.dp else 24.dp,
                end = (if (compact) 12.dp else 24.dp) + qrEndReserve,
            ),
        ) {
            // v1.0.31: the retired home screen's furniture moved
            // here — its library status line (small print at the
            // top, with the server-down warning under the old
            // title's wording), a gear door to the admin page, and
            // the six big entries. The entries are shortcuts into
            // THIS page's own state: they set the same listType /
            // filterLang / special the chips below reflect, so
            // there is one navigation system, not two — tapping
            // 「中文」 above lights the 中文 chip below.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        when {
                            scanning -> s(TvKey.SCANNING)
                            catalog.songs.isEmpty() -> s(TvKey.PICK_FOLDER)
                            else -> s(TvKey.LIBRARY_COUNT, catalog.songs.size)
                        },
                        color = soft, fontSize = (if (compact) 12 else 15).sp,
                    )
                    if (!app.serverAlive) {
                        Text(
                            s(TvKey.SERVER_DOWN) +
                                (app.serverError?.let { "（$it）" } ?: ""),
                            color = Color(0xFFFF7043), fontSize = (if (compact) 11 else 13).sp,
                        )
                    }
                }
                GearButton(compact) { adminReturnTo = Screen.BROWSE; screen = Screen.ADMIN }
            }
            Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
            val entries = listOf(
                s(TvKey.ENTRY_SINGERS) to { openBrowse(ListType.SINGERS, null, null, Special.NONE) },
                s(TvKey.ENTRY_SONGS) to { openBrowse(ListType.SONGS, null, null, Special.NONE) },
                s(TvKey.ENTRY_CHINESE) to { openBrowse(ListType.SONGS, Language.CHINESE, null, Special.NONE) },
                s(TvKey.ENTRY_ENGLISH) to { openBrowse(ListType.SONGS, Language.ENGLISH, null, Special.NONE) },
                s(TvKey.ENTRY_FAVORITES) to { openBrowse(ListType.SONGS, null, null, Special.FAVORITES) },
                s(TvKey.ENTRY_RECENTS) to { openBrowse(ListType.SONGS, null, null, Special.RECENTS) },
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(entries) { index, (label, action) ->
                    EntryCard(
                        label, compact,
                        // v1.0.65: the page's initial-focus
                        // anchor rides the first entry card.
                        if (index == 0) {
                            Modifier.focusRequester(browseInitialRequester)
                        } else {
                            Modifier
                        },
                        action,
                    )
                }
            }
            Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(s(TvKey.TAB_SONGS), listType == ListType.SONGS) { listType = ListType.SONGS }
                Chip(s(TvKey.TAB_SINGERS), listType == ListType.SINGERS) { listType = ListType.SINGERS }
                Chip(s(TvKey.FILTER_ALL), filterLang == null && special == Special.NONE) {
                    filterLang = null; special = Special.NONE
                }
                Chip(s(TvKey.FILTER_CHINESE), filterLang == Language.CHINESE) { filterLang = Language.CHINESE; special = Special.NONE }
                Chip(s(TvKey.FILTER_ENGLISH), filterLang == Language.ENGLISH) { filterLang = Language.ENGLISH; special = Special.NONE }
                Chip(s(TvKey.FILTER_ANY_GENDER), filterGender == null) { filterGender = null }
                Chip(s(TvKey.FILTER_MALE), filterGender == Gender.MALE) { filterGender = Gender.MALE }
                Chip(s(TvKey.FILTER_FEMALE), filterGender == Gender.FEMALE) { filterGender = Gender.FEMALE }
                if (filterArtist != null) {
                    Chip(s(TvKey.SINGER_CHIP, filterArtist!!), true) {
                        filterArtist = null
                        // v1.0.66: this chip too exists only
                        // while its own state stands — clearing
                        // the singer removes the very chip the
                        // remote is standing on. Hand focus to
                        // the first song row (the list below
                        // just un-filtered), the same move a
                        // fresh query makes.
                        focusFirstResultTick++
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            // Search row (v1.0.46): the query field (tap to edit
            // with the keyboard), the 🎤 voice button, and — while
            // a query stands — a clear chip. All inside this page's
            // own column: the player stage and its lyrics safety
            // band are not touched, and the row lives under the
            // same right-side QR reserve as the chips above.
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchField(
                    compact,
                    Modifier.weight(1f).focusRequester(searchFieldRequester),
                ) { showSearchDialog() }
                VoiceButton(compact, VoiceSearch.buttonState(voiceAvailable)) { onVoiceClick() }
                if (browseQuery.isNotBlank()) {
                    Chip(s(TvKey.SEARCH_CLEAR), false) {
                        browseQuery = ""
                        voiceHint = null
                        // v1.0.66: clearing the query removes
                        // this chip itself — the remote was
                        // standing on it. Focus goes to the
                        // search field it belongs to (still
                        // composed, one step left), not into
                        // the vacuum the v1.0.65 repair outlawed.
                        refocusSearchField()
                    }
                }
            }
            // One feedback line under the row: a transient voice
            // outcome when there is one, otherwise the standing
            // no-service note on devices without a recognizer.
            val hintToShow = voiceHint
                ?: if (!voiceAvailable) s(TvKey.VOICE_NO_SERVICE) else null
            if (hintToShow != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    hintToShow,
                    color = Color(0xFFFF7043), fontSize = (if (compact) 11 else 13).sp,
                )
            }
            if (showVoiceRationale) {
                AlertDialog(
                    onDismissRequest = { showVoiceRationale = false },
                    title = { Text(s(TvKey.VOICE_PERM_TITLE)) },
                    text = { Text(s(TvKey.VOICE_PERM_TEXT)) },
                    confirmButton = {
                        DialogConfirmButton(s(TvKey.VOICE_PERM_GO)) {
                            showVoiceRationale = false
                            voicePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    dismissButton = {
                        DialogCancelButton(s(TvKey.CANCEL)) {
                            showVoiceRationale = false
                        }
                    },
                )
            }
            if (voiceListening) {
                // The listening overlay: Back dismisses the
                // dialog, and dismissing IS the cancel — the
                // recognizer stops and the overlay closes.
                AlertDialog(
                    onDismissRequest = { cancelVoiceListening() },
                    title = { Text("🎤") },
                    text = { Text(s(TvKey.VOICE_LISTENING)) },
                    confirmButton = {
                        DialogConfirmButton(s(TvKey.CANCEL)) {
                            cancelVoiceListening()
                        }
                    },
                )
            }
            Spacer(Modifier.height(8.dp))
            if (listType == ListType.SINGERS) {
                val singers = catalog.singers(filterLang, filterGender)
                    .filter { PinyinInitials.matchesText(it, browseQuery) }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(bottom = 8.dp),
                ) {
                    items(singers) { singer ->
                        ListRow("🎤 $singer", compact) {
                            filterArtist = singer; listType = ListType.SONGS
                            // v1.0.65: this row is disposed by
                            // the switch to the songs list — hand
                            // focus to the first song row (the
                            // focusFirstResultTick effect performs
                            // the move after recomposition)
                            // instead of leaving it nowhere.
                            focusFirstResultTick++
                        }
                    }
                }
            } else {
                val songs = when (special) {
                    Special.FAVORITES -> catalog.songs.filter { it.id in app.prefs.favorites() }
                    Special.RECENTS -> app.prefs.recents().mapNotNull { catalog.byId(it) }
                    Special.NONE -> catalog.filtered(filterLang, filterGender)
                        .filter { filterArtist == null || it.artist.equals(filterArtist, ignoreCase = true) }
                }.filter { PinyinInitials.matches(it, browseQuery) }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(bottom = 8.dp),
                ) {
                    itemsIndexed(songs) { index, song ->
                        ListRow(
                            // v1.0.47: songs with a paired
                            // accompaniment file carry the small
                            // badge; the file itself is never a row.
                            "🎵 ${song.displayName}" +
                                if (song.hasAccompanimentFile) " · ${s(TvKey.ACCOMP_BADGE)}" else "",
                            compact,
                            // v1.0.65: every song row also
                            // carries its own anchor, so the
                            // dancer dialog can return focus to
                            // the row that opened it; index 0
                            // additionally carries the first-
                            // result anchor, as before.
                            Modifier.focusRequester(
                                browseRowRequesters.getOrPut(song.id) { FocusRequester() },
                            ).then(
                                if (index == 0) {
                                    Modifier.focusRequester(firstResultRequester)
                                } else {
                                    Modifier
                                },
                            ),
                        ) { pendingTvOrder = song }
                    }
                }
            }
        }
    }

    /**
     * The brand logo (v1.0.36 artwork: the user's own wordmarks —
     * brand_logo_zh in Chinese mode, brand_logo_en in English,
     * swapped by the same uiLang the chips switch), with the
     * v1.0.44 white halo: both logos must glow outward along
     * their own silhouette on the navy stage (the user's ruling),
     * not sit on a rectangular backplate. The halo is the same
     * artwork tinted solid white (alpha preserved, so it IS the
     * glyph outline), drawn underneath in a 12-direction ring of
     * small offsets plus one slightly enlarged centred copy —
     * the overlaps accumulate into a soft outward bloom. Drawn
     * with offsets and a graphicsLayer scale only, so the box
     * measures exactly as the plain logo did (banner height
     * 36/46dp, width by aspect) and the glow can never push the
     * language chips. (Modifier.blur was rejected: it is a
     * silent no-op below API 31 and the Shield runs API 30.)
     * Display only — never focusable.
     */
    @Composable
    private fun BrandLogo(compact: Boolean) {
        val painter = painterResource(
            if (uiLang == UiLang.ZH) R.drawable.brand_logo_zh else R.drawable.brand_logo_en,
        )
        val glowRadius = if (compact) 2.2f else 3.0f
        val ring = listOf(
            1f to 0f, 0.87f to 0.5f, 0.5f to 0.87f, 0f to 1f,
            -0.5f to 0.87f, -0.87f to 0.5f, -1f to 0f, -0.87f to -0.5f,
            -0.5f to -0.87f, 0f to -1f, 0.5f to -0.87f, 0.87f to -0.5f,
        )
        Box(
            modifier = Modifier.height(if (compact) 36.dp else 46.dp)
                .aspectRatio(painter.intrinsicSize.width / painter.intrinsicSize.height),
        ) {
            // Enlarged centred silhouette: the halo's soft core.
            Image(
                painter = painter,
                contentDescription = null,
                modifier = Modifier.fillMaxSize()
                    .graphicsLayer { scaleX = 1.07f; scaleY = 1.07f; alpha = 0.35f },
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(Color.White),
            )
            // Offset ring: pushes the bloom outward along the
            // outline in every direction.
            ring.forEach { (dx, dy) ->
                Image(
                    painter = painter,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                        .offset(x = (glowRadius * dx).dp, y = (glowRadius * dy).dp)
                        .graphicsLayer { alpha = 0.16f },
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(Color.White),
                )
            }
            Image(
                painter = painter,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
        }
    }

    @Composable
    private fun PlayerScreen(compact: Boolean) {
        // No BackHandler here (v1.0.31): the stage IS the home
        // screen now — Back at the stage leaves the app, the
        // platform default. (The queue panel's own two-stage Back
        // below still owns Back while the panel has focus.)
        @Suppress("UNUSED_VARIABLE") val versionTick = app.state.version
        val state = app.state
        // v1.1.16: this screen's quality-tier parameters
        // (GL render scale / reflection for the figures).
        // v1.1.18: applied tier — reflection follows the
        // latched decorations, not the live controller.
        val tp = tierParams(appliedTier)
        val entry = state.nowPlaying
        LaunchedEffect(entry?.song?.id) {
            while (true) {
                positionMs = try { controller.player.currentPosition } catch (e: Exception) { 0L }
                durationMs = try { controller.player.duration } catch (e: Exception) { -1L }
                // v1.0.70: the video driver pauses/resumes
                // with the music (see songPlaying's note).
                songPlaying = try { controller.player.isPlaying } catch (e: Exception) { false }
                songPlayWhenReady = try {
                    controller.player.playWhenReady
                } catch (e: Exception) { false }
                errorBanner = controller.visibleError()
                tickMs = SystemClock.elapsedRealtime()
                // ~30 fps so the karaoke sweep's gold boundary
                // travels continuously through each character.
                delay(33)
            }
        }
        // --- queue panel (v1.0.19): the remote holder manages the
        // waiting list from the player screen. Focus plumbing: rows
        // and their action chips own FocusRequesters; events ask for
        // a target here and one effect performs the move after the
        // recomposition that the queue change caused. ---
        val waiting = state.queue.waitingList
        // v1.0.51: the panel lists only what waits BEHIND the
        // next song — neither the song being sung (it has its
        // own line over the lyrics) nor the next one up (the
        // banner announces it) gets a row; see QueuePanelModel.
        // With nothing behind the next song there is no panel.
        val panelRows = QueuePanelModel.rows(waiting)
        val panelVisible = QueuePanelModel.isVisible(waiting)
        // The corner card is always present since v1.0.42 (the QR,
        // or its waiting-for-network placeholder), so the two
        // qrPresent paddings below are unconditional now.
        var actionIndex by remember { mutableStateOf<Int?>(null) }
        var panelFocused by remember { mutableStateOf(false) }
        var focusTarget by remember { mutableStateOf<PanelFocusTarget>(PanelFocusTarget.None) }
        val rowRequesters = remember { mutableStateMapOf<Int, FocusRequester>() }
        val playNowRequester = remember { FocusRequester() }
        val promoteRequester = remember { FocusRequester() }
        val deleteRequester = remember { FocusRequester() }
        // v1.0.65: the control-bar anchor is the activity's
        // shared playerControlRequester now, so the root's
        // rescue net re-anchors to the very chip this screen
        // focuses on entry.
        val controlRequester = playerControlRequester
        // The stage is the launch screen now (v1.0.31): whenever
        // it is entered, D-pad focus starts on the control bar —
        // the pause chip — never on the banner's gear or title.
        LaunchedEffect(Unit) {
            // v1.1.16: bounded retry (see requestFocusWithRetry).
            requestFocusWithRetry(controlRequester, "player:pause")
        }
        // The expanded row may vanish under the panel (a phone
        // deleted that song): collapse its actions instead of
        // pointing at a song that is no longer there.
        LaunchedEffect(state.version) {
            val ai = actionIndex
            if (ai != null && ai !in waiting.indices) actionIndex = null
        }
        // The panel itself may vanish mid-management now (the
        // queue drained to just the next song): drop its focus
        // bookkeeping with it, so a stale "panel focused" flag
        // can never swallow the stage's Back key afterwards.
        LaunchedEffect(panelVisible) {
            if (!panelVisible) {
                // v1.1.16: the panel vanishing under the
                // remote hands focus back to the control
                // bar explicitly — through v1.1.15 it only
                // cleared its flags and left focus wherever
                // the disposed rows had dropped it.
                val hadPanelFocus = panelFocused || actionIndex != null
                panelFocused = false
                actionIndex = null
                if (hadPanelFocus) focusTarget = PanelFocusTarget.ControlBar
            }
        }
        LaunchedEffect(focusTarget, state.version) {
            val target = focusTarget
            if (target != PanelFocusTarget.None) {
                focusTarget = PanelFocusTarget.None
                try {
                    when (target) {
                        is PanelFocusTarget.Row -> rowRequesters[target.index]?.requestFocus()
                        PanelFocusTarget.PlayNowAction -> playNowRequester.requestFocus()
                        PanelFocusTarget.PromoteAction -> promoteRequester.requestFocus()
                        PanelFocusTarget.DeleteAction -> deleteRequester.requestFocus()
                        PanelFocusTarget.ControlBar -> controlRequester.requestFocus()
                        PanelFocusTarget.None -> Unit
                    }
                } catch (e: Exception) {
                    // Target row not composed (scrolled off / just
                    // removed): focus stays where it is.
                }
            }
        }
        // Back while working the panel: collapse the row actions,
        // or hand focus back to the control bar — never leave the
        // player screen mid-queue-management. (The plain BackHandler
        // above still owns Back everywhere else on this screen.)
        BackHandler(enabled = panelFocused || actionIndex != null) {
            val ai = actionIndex
            if (ai != null) {
                actionIndex = null
                focusTarget = PanelFocusTarget.Row(ai)
            } else {
                focusTarget = PanelFocusTarget.ControlBar
            }
        }
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val screenH = maxHeight
            val screenW = maxWidth
            Column(
                modifier = Modifier.fillMaxSize().padding(
                    start = if (compact) 12.dp else 24.dp,
                    end = if (compact) 12.dp else 24.dp,
                    bottom = if (compact) 12.dp else 24.dp,
                    // v1.0.66: the top edge breathes more
                    // (the user: the spacing up top bigger
                    // too). The whole column — banner row,
                    // stage, control bar — rides down by the
                    // same delta together, so every relation
                    // measured inside it (the ceremony card's
                    // 5%-of-screen perch under the banner,
                    // the panel's topPad from the stage top,
                    // the QR clearances at the root) keeps
                    // its exact offset; only the stage's
                    // flexible height gives up the delta.
                    top = if (compact) 18.dp else 34.dp,
                ),
            ) {
                val nextUp = state.queue.nextUpText(uiLang)
                // Banner row (v1.0.29): the settings gear sits at
                // its far left. The host lives on this screen (the
                // filler keeps the stage up for hours), so the
                // door to the settings belongs here; the v1.0.26
                // home-only gear was effectively invisible to him.
                // v1.0.31: the retired home screen's two front-row
                // items join the gear here — the brand title right
                // of the gear (gold, the home title's own colour;
                // 一起唱卡拉OK in Chinese, MySing in English) and
                // (v1.0.36: that text title is now the user's logo
                // artwork — brand_logo_zh / brand_logo_en — still
                // language-switched, at the row's full height) and
                // the language chips, still switchable in the
                // front as the user ruled. The row is exactly
                // gear-tall (36/46dp) so nothing overlaps the
                // stage below; the next-up text runs after the
                // chips, vertically centred, with its right end
                // still clear of the QR card, and the lyrics band
                // below is untouched. Entering the admin page from
                // here never stops the song, and Back returns to
                // this screen (adminReturnTo).
                Row(
                    modifier = Modifier.fillMaxWidth().height(if (compact) 36.dp else 46.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GearButton(compact) { adminReturnTo = Screen.PLAYER; screen = Screen.ADMIN }
                    Spacer(Modifier.width(if (compact) 8.dp else 12.dp))
                    // Brand logo (v1.0.36 artwork, v1.0.44
                    // silhouette halo): see BrandLogo — display
                    // only, banner-row height, width by aspect.
                    BrandLogo(compact)
                    Spacer(Modifier.width(if (compact) 8.dp else 12.dp))
                    // Language switch (v1.0.13, moved here in
                    // v1.0.31): the two buttons label themselves
                    // in their own language, so the switch is
                    // findable from either side; the choice
                    // persists.
                    // v1.0.66: the language chips wear the same
                    // glow as the control bar now (the user: the
                    // top buttons didn't change colour) — white
                    // at rest, pink + a notch bigger under the
                    // remote. The CURRENT language keeps its own
                    // signal (the gold selected fill), which the
                    // halo never touches: fill says "this one is
                    // active", halo says "the remote is here" —
                    // the two stay tellable apart.
                    // v1.0.67 merged the two chips into ONE pill;
                    // v1.0.69 splits them apart again (the user,
                    // on the pill: the capsule shape looks odd —
                    // split it back) as two separate buttons,
                    // each a CIRCLE of one fixed diameter, the
                    // same for both languages ("形状做成一样的
                    // 圆形" — see Chip's circle tier), and the
                    // Chinese button's label is the single
                    // character 中 ("中文那边只写中"). The glow
                    // and gold-fill division above carries over
                    // unchanged.
                    Chip("中", uiLang == UiLang.ZH, compact = compact, glow = true, circle = true) { switchUiLang(UiLang.ZH) }
                    Spacer(Modifier.width(8.dp))
                    Chip("EN", uiLang == UiLang.EN, compact = compact, glow = true, circle = true) { switchUiLang(UiLang.EN) }
                    Spacer(Modifier.width(if (compact) 8.dp else 12.dp))
                    Box(
                        modifier = Modifier.weight(1f)
                            // The banner runs along the top: keep its
                            // right end clear of the top-right QR card.
                            .padding(end = if (compact) 90.dp else 114.dp),
                    ) {
                        // During the v1.0.23 ceremony the banner yields
                        // to the big centred next-song card on the stage
                        // (never the same line in two places at once).
                        if (nextUp != null && ceremonyNext == null) {
                            Text(nextUp, color = gold, fontSize = (if (compact) 14 else 19).sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                  Box(modifier = Modifier.fillMaxSize()) {
                    // The song-end show (see Ceremony): act 1
                    // plays during the song's outro on this
                    // normal stage (the slow return, Amy's
                    // celebrate, the clapping — or the whole
                    // group's clap on a very long outro); act
                    // 2, after the track ends, is the group
                    // invite (CeremonyStage), or celebrate +
                    // invite when the song had no outro to
                    // play act 1 in. The show runs for every
                    // fully finished song, ordered or filler,
                    // with or without a next song.
                    // v1.1.16: phases derive through
                    // derivedStateOf — the 33 ms position/tick
                    // writes recompute the derivation, but
                    // this scope recomposes only when a phase
                    // VALUE actually changes.
                    val ceremonyElapsed by remember {
                        derivedStateOf {
                            if (ceremonyRunning) tickMsState.value - ceremonyStartMs else 0L
                        }
                    }
                    val ceremonyPhase by remember {
                        derivedStateOf {
                            if (ceremonyRunning) {
                                Ceremony.phaseAt(ceremonyElapsed, ceremonyOutroShowRan)
                            } else {
                                null
                            }
                        }
                    }
                    val ceremonyGroupOnStage =
                        ceremonyPhase == Ceremony.Phase.GROUP_INVITE
                    val soloCelebrating =
                        ceremonyPhase == Ceremony.Phase.SOLO_CELEBRATE
                    // The last sung line's end (the same boundary
                    // the dancer phases use; null without an LRC).
                    val lastLyricEnd = remember(lyrics) { DancerActivity.lastLyricEndMs(lyrics) }
                    // The outro show (v1.1.4, Ceremony act 1):
                    // once the singing ends and only the outro
                    // music remains, the show runs ON THE
                    // PLAYBACK CLOCK — the slow return, Amy's
                    // celebrate, then the clapping (solo, or
                    // the whole group on a very long outro) —
                    // all before the track ends. No measurable
                    // outro (no LRC / unknown duration) → NONE
                    // throughout, and the song takes the
                    // no-outro post-track timeline instead.
                    val outroPhase by remember(lastLyricEnd) {
                        derivedStateOf {
                            val outroLength = Ceremony.outroLengthMs(lastLyricEnd, durationMs)
                            val outroElapsed = if (lastLyricEnd != null) {
                                positionMsState.value - lastLyricEnd
                            } else {
                                -1L
                            }
                            Ceremony.outroPhaseAt(
                                outroElapsed, outroLength, celebrateClipDone,
                            )
                        }
                    }
                    val outroGroupOnStage =
                        outroPhase == Ceremony.OutroPhase.GROUP_CLAP
                    // The applause sound rides the outro show:
                    // it opens the celebrate, and opens the
                    // early group clap on a long outro — played
                    // here, on the phases' entries (a phase
                    // re-entered by a recomposition does not
                    // retrigger it; the remembered previous
                    // phase is the guard).
                    var prevOutroPhase by remember {
                        mutableStateOf(Ceremony.OutroPhase.NONE)
                    }
                    LaunchedEffect(outroPhase) {
                        // v1.1.5: a FRESH outro show (entered
                        // from NONE — the return, or the
                        // celebrate directly after a seek into
                        // the outro) starts with the celebrate
                        // unplayed: clear any completion left
                        // over from an earlier play of this
                        // song, so the phase gate waits for
                        // THIS play's clip.
                        if (prevOutroPhase == Ceremony.OutroPhase.NONE &&
                            (outroPhase == Ceremony.OutroPhase.RETURN ||
                                outroPhase == Ceremony.OutroPhase.CELEBRATE)
                        ) {
                            celebrateClipDone = false
                        }
                        if (entry != null && songPlaying &&
                            outroPhase != prevOutroPhase
                        ) {
                            if (outroPhase == Ceremony.OutroPhase.CELEBRATE ||
                                outroPhase == Ceremony.OutroPhase.GROUP_CLAP
                            ) {
                                playApplause()
                            }
                        }
                        prevOutroPhase = outroPhase
                    }
                    // v1.0.59: no floor shape is drawn any more
                    // — the v1.0.57 band (its highlight line and
                    // lighter fill) is retired at the user's word;
                    // the figures' reflections remain, anchored
                    // at their foot baselines inside DancerImage.
                    if (ceremonyGroupOnStage) {
                        // The post-track ceremony's group
                        // segment is the invite alone now
                        // (v1.1.4 — the clap moved into the
                        // outro show); the phase is non-null
                        // here by construction.
                        CeremonyStage(
                            ceremonyNext, ceremonyElapsed,
                            Ceremony.totalMs(ceremonyOutroShowRan),
                            compact, screenH, screenW,
                        )
                    } else if (outroGroupOnStage) {
                        // The long outro's early group entry
                        // (v1.1.4): the five come out while
                        // the track is still playing and clap
                        // until it ends. No card — the song
                        // has not finished, so there is no
                        // handover to announce yet.
                        GroupScene(AmyVideoPack.GROUP_CLAP_ASSET, screenW)
                    } else if (state.interludeSeconds > 0) {
                        // --- interlude: centred text over the whole stage ---
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text("👏", fontSize = (if (compact) 30 else 48).sp)
                            Text(nextUp ?: "", color = Color.White, fontSize = (if (compact) 18 else 26).sp, fontWeight = FontWeight.Bold)
                            Text(s(TvKey.INTERLUDE_COUNTDOWN, state.interludeSeconds), color = soft, fontSize = (if (compact) 14 else 18).sp)
                        }
                    } else {
                        // Dancer phases (DancerActivity): the
                        // intro invites (v1.0.50: the animated
                        // invite chain — gesture + bow frames),
                        // the sung part dances; once the last lyric
                        // line has been sung the dancer holds its
                        // final pose for 2 s while settling to
                        // neutral (v1.0.22), then melts into its
                        // standing frame and only breathes slowly.
                        // A song without an LRC has neither
                        // boundary and dances throughout.
                        // (lastLyricEnd itself is computed once,
                        // above the stage branches — the outro
                        // applause reads it too, v1.0.51.)
                        // v1.0.30: the intro boundary is the first
                        // SUNG line — the LRC's header block (title
                        // card + 词/曲 credit lines at 0–2 s) used to
                        // pose as it and the invite never appeared.
                        val firstLyricStart = remember(lyrics, entry?.song?.id) {
                            DancerActivity.firstSungStartMs(
                                lyrics, entry?.song?.artist, entry?.song?.title,
                            )
                        }
                        val dancerPhase by remember(firstLyricStart, lastLyricEnd) {
                            derivedStateOf {
                                DancerActivity.phase(
                                    positionMsState.value, firstLyricStart, lastLyricEnd,
                                    durationMs.takeIf { it > 0 },
                                )
                            }
                        }
                        // --- dancer LEFT of the lyrics, in three
                        // fixed zones (v1.0.28, see LyricsBand):
                        // dancer zone | gap | lyrics band | reserve
                        // band. The lyrics band's edges are CONSTANT
                        // — the dancer zone is reserved even while
                        // no dancer shows, and the reserve band on
                        // the right (queue panel + margin wide) is
                        // never given to the lyrics, so the floating
                        // panel and the corner QR physically cannot
                        // cover a lyric character again. ---
                        val stagePad = if (compact) 12.dp else 24.dp
                        val band = LyricsBand.compute(
                            stageWidthDp = (screenW - stagePad * 2).value,
                            screenWidthDp = screenW.value,
                        )
                        Row(modifier = Modifier.fillMaxSize()) {
                          Box(modifier = Modifier.fillMaxHeight().width(band.dancerWidthDp.dp)) {
                            if (entry != null && dancersOn) {
                                // The dancer belongs to this song: the
                                // pick frozen into the entry when it
                                // was ordered (v1.0.52). Later pick
                                // changes never reach the stage.
                                val dancer = Dancers.byKey(entry.dancerKey)
                                // v1.0.60: this zone's laid-out
                                // position, captured for the beam
                                // aim point published below.
                                var soloZoneCoords by remember {
                                    mutableStateOf<LayoutCoordinates?>(null)
                                }
                                // v1.0.25: the zone measures ITSELF —
                                // the dancer's height is a fraction
                                // of the stage's real height (it used
                                // to be a fraction of the full screen
                                // height, silently coerced down by
                                // whatever the stage actually got).
                                BoxWithConstraints(
                                    modifier = Modifier.fillMaxSize()
                                        .onGloballyPositioned { soloZoneCoords = it },
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    // v1.0.32: during the intro invite
                                    // she takes one big step toward
                                    // the audience — her LAYOUT height
                                    // grows from the dancing height
                                    // (0.80 of the stage, compact
                                    // 0.72) to 0.95 (compact 0.88)
                                    // across the intro's first ~0.7 s,
                                    // holds while she invites, and
                                    // steps back across the singing's
                                    // first ~0.7 s (DancerActivity
                                    // .stepProgress — a pure function
                                    // of position; the robot's
                                    // envelope is quantised into hard
                                    // steps). Layout height, not a
                                    // layer scale, so the spotlight
                                    // pool inside her wrapper — sized
                                    // off her own rect — grows with
                                    // her, and BottomCenter keeps her
                                    // feet on the stage floor while
                                    // she grows upward.
                                    val stepP = DancerActivity.stepProgress(
                                        positionMs, firstLyricStart, dancer.profile,
                                    )
                                    // v1.0.59: the fractions measure
                                    // the whole zone again — the
                                    // pre-.57 law (the user: move
                                    // her up and make her bigger).
                                    // Her reflection takes whatever
                                    // room the figure leaves under
                                    // her feet (StageFloor
                                    // .soloReflectionDepthDp, a pure
                                    // function of her CURRENT
                                    // height): at rest the full
                                    // figure + a compressed mirror
                                    // fill the zone exactly, and
                                    // while she steps forward the
                                    // mirror squeezes smoothly
                                    // instead of taxing her growth —
                                    // the step's growth ratio is
                                    // once more exactly step/rest,
                                    // and the wrapper's bottom
                                    // never leaves the zone's
                                    // bottom edge.
                                    val restFrac = if (compact) 0.72f else 0.80f
                                    val stepFrac = if (compact) 0.88f else 0.95f
                                    val baseDancerH = StageFloor.figureHeightDp(
                                        maxHeight.value, restFrac,
                                    ).dp
                                    val bigDancerH = StageFloor.figureHeightDp(
                                        maxHeight.value, stepFrac,
                                    ).dp
                                    val dancerH = baseDancerH + (bigDancerH - baseDancerH) * stepP
                                    val soloFloorDepthDp = StageFloor.soloReflectionDepthDp(
                                        maxHeight.value, dancerH.value,
                                    )
                                    // Lyrics-band guard (v1.0.28's
                                    // invariant, kept): her width
                                    // grows with her height; if the
                                    // grown width would pass the
                                    // dancer zone's right edge — the
                                    // lyrics band starts one gap
                                    // beyond it — shift her left by
                                    // exactly the centred overflow,
                                    // so she grows leftward over the
                                    // bubble backdrop and her right
                                    // edge never reaches a lyric.
                                    val stepOverflowDp =
                                        (SpotlightGeom.dancerWidthDp(dancerH.value) - maxWidth.value) / 2f
                                    // v1.0.60: publish the pool's
                                    // centre for the beams — the
                                    // placement law evaluated on
                                    // this frame's own numbers
                                    // (her current height, the
                                    // yielded reflection depth,
                                    // the drop, the guard's applied
                                    // shift), converted to root
                                    // pixels off the zone's laid-out
                                    // position. The beams converge
                                    // on exactly the pool drawn
                                    // under her feet, step and all.
                                    val soloDensity = LocalDensity.current.density
                                    SideEffect {
                                        val coords = soloZoneCoords
                                        if (coords != null) {
                                            val centreDp = StageFloor.poolCentreInZoneDp(
                                                maxWidth.value, maxHeight.value,
                                                dancerH.value, soloFloorDepthDp,
                                                StageFloor.soloDropDp(maxHeight.value),
                                                stepOverflowDp.coerceAtLeast(0f),
                                            )
                                            val origin = coords.localToRoot(Offset.Zero)
                                            soloPoolTarget = PoolTarget(
                                                centrePx = Offset(
                                                    origin.x + centreDp.x * soloDensity,
                                                    origin.y + centreDp.y * soloDensity,
                                                ),
                                                radiusPx = SpotlightGeom.poolRadiusXDp(dancerH.value) * soloDensity,
                                            )
                                        }
                                    }
                                    // Amy's solo figure IS the
                                    // video (v1.0.70 pilot,
                                    // v1.1.0 the only dancer):
                                    // the same placement (this
                                    // height, this reflection
                                    // depth, the same drop and
                                    // leftward guard), the
                                    // stage's own pool and
                                    // contact shadow under it,
                                    // her reflection drawn in
                                    // the GL pass. The phase
                                    // picks the clip: the invite
                                    // over the intro, the
                                    // beat-sliced dance while
                                    // she sings, the dance
                                    // frozen on its current
                                    // frame through the outro
                                    // hold (playing=false there),
                                    // the idle loop while she
                                    // stands breathing. If the
                                    // video is not live (pack
                                    // missing / a failure latched
                                    // the session fallback), no
                                    // figure shows — the frame
                                    // system is gone.
                                    // v1.1.2: while the song-end
                                    // ceremony's first segment
                                    // runs, the mode is CELEBRATE
                                    // whatever the (finished)
                                    // song's phase says — Amy
                                    // celebrates in this very spot,
                                    // at this very (dance) height:
                                    // the step is long back at 0
                                    // past the song's end, so the
                                    // placement below is already
                                    // the dancing placement.
                                    // v1.1.4: the outro show (see
                                    // Ceremony) sits between the
                                    // two — while the track's
                                    // outro plays, its phase picks
                                    // the mode: RETURN renders the
                                    // IDLE clip (the figure melts
                                    // from the dance's last pose
                                    // into the standing clip over
                                    // the slow fade passed below),
                                    // CELEBRATE the celebrate,
                                    // SOLO_CLAP the clap loop.
                                    // (GROUP_CLAP never reaches
                                    // here — the group stage owns
                                    // that phase, above.)
                                    val outroMode = when (outroPhase) {
                                        Ceremony.OutroPhase.RETURN -> AmyVideoMode.IDLE
                                        Ceremony.OutroPhase.CELEBRATE -> AmyVideoMode.CELEBRATE
                                        Ceremony.OutroPhase.SOLO_CLAP -> AmyVideoMode.CLAP
                                        else -> null
                                    }
                                    val soloCatalogue = videoCatalogueFor(dancer.key)
                                    val soloVideoMode = if (videoLiveFor(dancer.key)) {
                                        if (soloCelebrating) {
                                            AmyVideoMode.CELEBRATE
                                        } else if (outroMode != null) {
                                            outroMode
                                        } else {
                                            when (dancerPhase) {
                                                DancerActivity.Phase.INVITING -> AmyVideoMode.INVITE
                                                DancerActivity.Phase.DANCING -> AmyVideoMode.DANCE
                                                DancerActivity.Phase.OUTRO_HOLD -> AmyVideoMode.DANCE
                                                DancerActivity.Phase.STILL -> AmyVideoMode.IDLE
                                            }
                                        }
                                    } else {
                                        null
                                    }
                                    val soloVideoClip = soloVideoMode?.let { videoMode ->
                                        when (videoMode) {
                                            AmyVideoMode.INVITE -> AmyVideoPack.special(
                                                soloCatalogue, AmyVideoPack.SPECIAL_INVITE,
                                            )
                                            AmyVideoMode.CELEBRATE -> AmyVideoPack.special(
                                                soloCatalogue, AmyVideoPack.SPECIAL_CELEBRATE,
                                            ) ?: AmyVideoPack.special(
                                                soloCatalogue, AmyVideoPack.SPECIAL_IDLE,
                                            )
                                            AmyVideoMode.CLAP -> AmyVideoPack.special(
                                                soloCatalogue, AmyVideoPack.SPECIAL_CLAP,
                                            ) ?: AmyVideoPack.special(
                                                soloCatalogue, AmyVideoPack.SPECIAL_CELEBRATE,
                                            )
                                            AmyVideoMode.IDLE -> AmyVideoPack.special(
                                                soloCatalogue, AmyVideoPack.SPECIAL_IDLE,
                                            )
                                            else -> amyDanceClip
                                        }
                                    }
                                    if (soloVideoMode != null && soloVideoClip != null) {
                                        AmyVideoFigure(
                                            mode = soloVideoMode,
                                            clip = soloVideoClip,
                                            chainPool = amyDancePool,
                                            danceRotation = amyDanceRotation,
                                            songPositionState = positionMsState,
                                            glRenderScale = appliedGlScale,
                                            reflectionEnabled = tp.reflectionEnabled,
                                            // v1.1.4: during the
                                            // outro show the video
                                            // simply rides the
                                            // music (the return's
                                            // melt, the celebrate
                                            // and the clap all move
                                            // with the track; a
                                            // pause freezes the
                                            // show with the song).
                                            playing = if (outroMode != null) {
                                                songPlaying
                                            } else {
                                                soloCelebrating ||
                                                    (songPlaying &&
                                                        dancerPhase != DancerActivity.Phase.OUTRO_HOLD)
                                            },
                                            // v1.1.4: the outro
                                            // return melts over
                                            // the slow fade; the
                                            // show's other
                                            // switches take the
                                            // figure's default.
                                            specialFadeMs = if (
                                                outroPhase == Ceremony.OutroPhase.RETURN
                                            ) {
                                                Ceremony.RETURN_FADE_MS
                                            } else {
                                                SPECIAL_CROSSFADE_MS
                                            },
                                            beatPeriodS = 60.0 / currentBpm,
                                            heightDp = dancerH,
                                            reflectionDepthDp = soloFloorDepthDp.dp,
                                            reflectionTopAlpha =
                                                StageFloor.SOLO_REFLECTION_TOP_ALPHA,
                                            status = amyVideoStatus,
                                            // v1.1.12: routed by
                                            // dancer — a pack
                                            // dancer's failure
                                            // degrades her songs
                                            // to Amy (see
                                            // onSoloVideoError);
                                            // only Amy's own
                                            // failure latches the
                                            // session fallback.
                                            onVideoError = { failure ->
                                                onSoloVideoError(dancer.key, failure)
                                            },
                                            playerGeneration = playerGeneration,
                                            // v1.1.5: the celebrate
                                            // clip's completion feeds
                                            // the outro phase gate
                                            // (see celebrateClipDone).
                                            onCelebrateClipEnded = {
                                                celebrateClipDone = true
                                            },
                                            // v1.1.7: a pack dancer's
                                            // figure plays her pack's
                                            // clips (her asset:///
                                            // clips live there) and
                                            // dances under her own
                                            // join law; Amy's figure
                                            // passes neither (null →
                                            // the local assets, AMY
                                            // the law). v1.1.12: both
                                            // resolve through the
                                            // EFFECTIVE key, so a
                                            // degraded pack dancer's
                                            // figure is Amy's in
                                            // every particular.
                                            assetContext =
                                                app.packFor(
                                                    effectiveVideoKey(dancer.key),
                                                )?.packContext,
                                            joinLaw =
                                                DanceJoinLaw.forDancer(
                                                    effectiveVideoKey(dancer.key),
                                                ),
                                            // v1.1.13: the same
                                            // effective key selects
                                            // her stage height factor
                                            // (Hannah performs at
                                            // 0.80; a degraded song
                                            // is Amy at 1.0 in this
                                            // particular too).
                                            dancerKey =
                                                effectiveVideoKey(dancer.key),
                                            modifier = Modifier.offset(
                                                x = if (stepOverflowDp > 0f) {
                                                    (-stepOverflowDp).dp
                                                } else {
                                                    0.dp
                                                },
                                                y = StageFloor.soloDropDp(maxHeight.value).dp,
                                            ),
                                            spotlightAlphaScale =
                                                SpotlightGeom.SOLO_POOL_ALPHA_SCALE,
                                        )
                                    }
                                }
                            } else if (entry == null && dancersOn &&
                                videoLiveFor(DancerKeys.MODERN) && !idleVideoFailed
                            ) {
                                // v1.0.70: the idle stage —
                                // with nothing playing, Amy
                                // stands in her solo spot on the
                                // idle clip, at the resting
                                // geometry, publishing the pool
                                // for the beams exactly as the
                                // ceremony keeper publishes it.
                                val idleClip = AmyVideoPack.special(
                                    amyVideoCatalogue, AmyVideoPack.SPECIAL_IDLE,
                                )
                                if (idleClip != null) {
                                    var idleZoneCoords by remember {
                                        mutableStateOf<LayoutCoordinates?>(null)
                                    }
                                    BoxWithConstraints(
                                        modifier = Modifier.fillMaxSize()
                                            .onGloballyPositioned { idleZoneCoords = it },
                                        contentAlignment = Alignment.BottomCenter,
                                    ) {
                                        val restFigureH = StageFloor.figureHeightDp(
                                            maxHeight.value, if (compact) 0.72f else 0.80f,
                                        )
                                        val idleFloorDepthDp = StageFloor.soloReflectionDepthDp(
                                            maxHeight.value, restFigureH,
                                        )
                                        val idleDensity = LocalDensity.current.density
                                        SideEffect {
                                            val coords = idleZoneCoords
                                            if (coords != null) {
                                                val centreDp = StageFloor.poolCentreInZoneDp(
                                                    maxWidth.value, maxHeight.value,
                                                    restFigureH, idleFloorDepthDp,
                                                    StageFloor.soloDropDp(maxHeight.value),
                                                    0f,
                                                )
                                                val origin = coords.localToRoot(Offset.Zero)
                                                soloPoolTarget = PoolTarget(
                                                    centrePx = Offset(
                                                        origin.x + centreDp.x * idleDensity,
                                                        origin.y + centreDp.y * idleDensity,
                                                    ),
                                                    radiusPx = SpotlightGeom.poolRadiusXDp(restFigureH) * idleDensity,
                                                )
                                            }
                                        }
                                        AmyVideoFigure(
                                            mode = AmyVideoMode.IDLE,
                                            clip = idleClip,
                                            songPositionState = zeroPositionState,
                                            glRenderScale = appliedGlScale,
                                            reflectionEnabled = tp.reflectionEnabled,
                                            playing = true,
                                            beatPeriodS = 60.0 / currentBpm,
                                            heightDp = restFigureH.dp,
                                            reflectionDepthDp = idleFloorDepthDp.dp,
                                            reflectionTopAlpha =
                                                StageFloor.SOLO_REFLECTION_TOP_ALPHA,
                                            status = amyVideoStatus,
                                            // v1.1.16: an idle-graphic
                                            // error hides the idle
                                            // figure only — it must
                                            // never latch the
                                            // session (through
                                            // v1.1.15 this one line
                                            // could kill every
                                            // dancer for the night).
                                            onVideoError = { failure ->
                                                idleVideoFailed = true
                                                videoFailureHistory =
                                                    (videoFailureHistory + failure.copy(
                                                        dancerKey = DancerKeys.MODERN,
                                                        counted = false,
                                                        tier = qualityTier.name.lowercase(),
                                                    )).takeLast(6)
                                            },
                                            modifier = Modifier.offset(
                                                y = StageFloor.soloDropDp(maxHeight.value).dp,
                                            ),
                                            spotlightAlphaScale =
                                                SpotlightGeom.SOLO_POOL_ALPHA_SCALE,
                                        )
                                    }
                                }
                            }
                          }
                            Spacer(Modifier.width(LyricsBand.GAP_DP.dp))
                            Column(modifier = Modifier.width(band.widthDp.dp).fillMaxHeight()) {
                                // v1.0.66: the top of the stage
                                // breathes more (the user: the
                                // spacing up top bigger too) — a
                                // gap under the banner row before
                                // the now-singing line, and one
                                // between the line and the lyrics.
                                // Both live INSIDE this column, so
                                // the stage box itself — and with
                                // it the ceremony card's 5% perch
                                // and the panel's topPad, both
                                // measured from the stage's top —
                                // does not move a hair.
                                Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
                                NowSingingLine(
                                    // A filler song has no orderer
                                    // to credit, but the 正在唱
                                    // prefix stays (v1.0.66 — the
                                    // line always carries it).
                                    entry?.let {
                                        if (it.isFiller) s(TvKey.NOW_SINGING_FILLER, it.song.displayName)
                                        else s(TvKey.NOW_SINGING_LINE, it.song.displayName, it.orderedBy)
                                    } ?: "",
                                    compact,
                                    band.widthDp,
                                )
                                Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
                                LyricsView(
                                    lyrics, positionMsState, compact,
                                    modifier = Modifier.weight(1f),
                                    // v1.0.26: the admin page's sweep
                                    // colour; read from activity state
                                    // so a mid-song change recolours
                                    // the very next frame.
                                    sweepColor = Color(sweepColor.argb),
                                )
                            }
                        }
                    }
                  }
                    // --- queue panel: a floating, semi-transparent
                    // overlay on the stage's right edge, under the QR
                    // card (v1.0.24 — it was a fixed 23% column before
                    // that). Since v1.0.28 it floats over the stage's
                    // RESERVE BAND only (see LyricsBand): the lyrics
                    // band ends a gap short of the panel's left edge
                    // whether the panel is showing or not, so the
                    // overlay can no longer cover lyric text. Focus
                    // and actions are unchanged: explicit requesters
                    // and the control bar's D-pad Up handler never
                    // cared where in the tree the panel sits. ---
                    if (panelVisible) {
                      Box(modifier = Modifier.align(Alignment.TopEnd).fillMaxHeight()) {
                        QueuePanel(
                            rows = panelRows,
                            compact = compact,
                            width = screenW * 0.19f,
                            topPad = if (compact) 70.dp else 88.dp,
                            actionIndex = actionIndex,
                            rowRequesters = rowRequesters,
                            playNowRequester = playNowRequester,
                            promoteRequester = promoteRequester,
                            deleteRequester = deleteRequester,
                            onRowClick = { idx ->
                                if (actionIndex == idx) {
                                    actionIndex = null
                                    focusTarget = PanelFocusTarget.Row(idx)
                                } else {
                                    actionIndex = idx
                                    // "现在唱" leads the action row and
                                    // is offered for every waiting song
                                    // (v1.0.27), so expansion always
                                    // lands focus on it; D-pad Right
                                    // walks on to 下一首唱 / 删除.
                                    focusTarget = PanelFocusTarget.PlayNowAction
                                }
                            },
                            onPlayNow = { idx ->
                                jumpToWaiting(idx)
                                actionIndex = null
                                // The chosen song is singing now; the
                                // panel's business is done — hand focus
                                // back to the control bar.
                                focusTarget = PanelFocusTarget.ControlBar
                            },
                            onPromote = { idx ->
                                app.state.promoteWaitingAt(idx)
                                actionIndex = null
                                // The promoted song is now first in
                                // line — next up, so it leaves the
                                // panel (v1.0.51); focus lands on
                                // the panel's new first row (always
                                // waiting index 1 while the panel
                                // shows), or back on the control
                                // bar when no row remains behind
                                // the new next song.
                                focusTarget = if (app.state.queue.waitingList.size >= 2) {
                                    PanelFocusTarget.Row(1)
                                } else {
                                    PanelFocusTarget.ControlBar
                                }
                            },
                            onDelete = { idx ->
                                app.state.removeWaitingAt(idx)
                                actionIndex = null
                                val remaining = app.state.queue.waitingList
                                // v1.0.51: the panel lists nothing
                                // once fewer than two songs wait,
                                // so focus returns to the control
                                // bar then; otherwise it lands on
                                // the row that slid into place.
                                focusTarget = if (remaining.size < 2) {
                                    PanelFocusTarget.ControlBar
                                } else {
                                    PanelFocusTarget.Row(minOf(idx, remaining.lastIndex))
                                }
                            },
                            onPanelFocus = { panelFocused = true },
                        )
                      }
                    }
                }
                // --- error banner: only a failure the ladder
                // could not heal ever appears (a self-healed error
                // never displays, v1.0.74; a real failure's banner
                // stays up, see ErrorDisplayPolicy). This is a
                // fault signal, not the diagnostics line — v1.0.35
                // moved the small print to the admin page, the
                // banner stays here. ---
                errorBanner?.let { err ->
                    Text(s(TvKey.PLAY_ERROR, err), color = Color(0xFFFF7043), fontSize = (if (compact) 11 else 12).sp)
                }
                // --- control bar: permanently visible, never auto-hides ---
                Row(
                    modifier = Modifier.fillMaxWidth()
                        // D-pad Up from the control bar steps into
                        // the queue panel's first row (v1.0.19;
                        // v1.0.51: the first LISTED row — its
                        // waiting index comes from the row model,
                        // since the next song no longer gets a row);
                        // the panel's own Back returns focus here.
                        .onKeyEvent { event ->
                            val firstRow = panelRows.firstOrNull()
                            if (event.type == KeyEventType.KeyDown &&
                                event.key == Key.DirectionUp && firstRow != null
                            ) {
                                focusTarget = PanelFocusTarget.Row(firstRow.waitingIndex)
                                true
                            } else {
                                false
                            }
                        },
                    // v1.0.25: tighter spacing + compact chips, so
                    // the chips fit the compact landscape width
                    // in one row and the bar hugs the screen bottom
                    // (the old overflow is the v1.0.25 root cause).
                    // v1.0.66: the user on the real TV asked the
                    // other way — the chips are slimmer now (see
                    // Chip's inControlBar) and the gaps double, so
                    // the row reads as six separate glowing keys,
                    // and a focused chip's ×1.10 growth (a few dp
                    // a side) lands inside the gap, never on its
                    // neighbour.
                    // v1.0.67: still too tight, still too big
                    // (the user, after a night on .66) — the
                    // chips slim one more notch and the gaps grow
                    // again, to 24dp (compact 18dp). The growth
                    // math only gets safer: a focused chip grows
                    // ≈3dp a side against a 12dp (compact 9dp)
                    // half-gap.
                    horizontalArrangement = Arrangement.spacedBy(
                        if (compact) 18.dp else 24.dp, Alignment.CenterHorizontally,
                    ),
                ) {
                    Chip(
                        // v1.1.19: label from the songPlaying
                        // STATE, never controller.player.isPlaying
                        // read raw in composition — that is not
                        // snapshot state, so a play/pause flip
                        // never invalidated this row and the
                        // label went stale （唱着却显示「继续」,
                        // user photo 2026-12-27, after returning
                        // from admin where playing=false).
                        // songPlaying is refreshed from the
                        // player every 33 ms tick, so the label
                        // always matches actual playback.
                        if (songPlayWhenReady) s(TvKey.PAUSE) else s(TvKey.RESUME), false,
                        modifier = Modifier.focusRequester(controlRequester),
                        onFocused = { panelFocused = false }, focusLabel = "player:pause",
                        compact = compact,
                        glow = true,
                        inControlBar = true,
                    ) { controller.togglePlayPause() }
                    Chip(s(TvKey.REPLAY), false, onFocused = { panelFocused = false }, focusLabel = "player:replay", compact = compact, glow = true, inControlBar = true) { controller.replay() }
                    Chip(
                        if (accompaniment) s(TvKey.ACCOMP_ON) else s(TvKey.ACCOMP_OFF), accompaniment,
                        onFocused = { panelFocused = false }, focusLabel = "player:accomp",
                        compact = compact,
                        glow = true,
                        inControlBar = true,
                    ) {
                        accompaniment = !accompaniment; controller.setAccompaniment(accompaniment)
                    }
                    Chip(
                        if (dancersOn) s(TvKey.DANCERS_ON) else s(TvKey.DANCERS_OFF), dancersOn,
                        onFocused = { panelFocused = false }, focusLabel = "player:dancers",
                        compact = compact,
                        glow = true,
                        inControlBar = true,
                    ) {
                        dancersOn = !dancersOn; app.prefs.dancersEnabled = dancersOn
                    }
                    // v1.0.31: no 🎲 filler chip any more — filler
                    // is unconditional (nobody orders, it starts).
                    Chip(s(TvKey.QUIT), false, onFocused = { panelFocused = false }, focusLabel = "player:quit", compact = compact, glow = true, inControlBar = true) { confirmQuit = true }
                    Chip(s(TvKey.GO_ORDER), false, onFocused = { panelFocused = false }, focusLabel = "player:order", compact = compact, glow = true, inControlBar = true) { screen = Screen.BROWSE }
                }
            }
        }
    }

    /**
     * Player state small print for debugging. It sat under the
     * lyrics on the stage until v1.0.34; since v1.0.35 it lives in
     * the admin page's diagnostics section (the user: the stage is
     * for singing, the small print goes backstage). v1.0.40: the
     * accompaniment note names its real cause again, and the last
     * playback error is appended at the end of the line.
     */
    private fun diagnosticsText(entry: QueueEntry?): String {
        val p = controller.player
        val stateName = when (p.playbackState) {
            Player.STATE_IDLE -> "IDLE"
            Player.STATE_BUFFERING -> "BUFFERING"
            Player.STATE_READY -> "READY"
            Player.STATE_ENDED -> "ENDED"
            else -> "?"
        }
        return buildString {
            append("状态 ").append(stateName)
            append(" · ").append(positionMs / 1000).append('/').append(p.duration.coerceAtLeast(0L) / 1000).append('s')
            append(" · playing=").append(p.isPlaying)
            append(" · sink=").append(controller.sinkLabel)
            // v1.0.70: the Amy video pilot's state — on (with
            // the live mode, clip and segment speed), fallback
            // (a video failure fell the session back to frames)
            // or off (no pack catalogue loaded).
            append(" · video=").append(
                when {
                    // v1.1.16: the latch names its trigger.
                    videoLatched -> "fallback:" + (videoLatch.lastReason ?: "?")
                    amyVideoCatalogue.isEmpty() ->
                        "off:cat0" + (amyCatalogueError?.let { ":$it" } ?: "")
                    else -> "on:" + (amyVideoStatus.mode?.name?.lowercase() ?: "-") +
                        ":" + amyVideoStatus.clipName +
                        " x" + String.format(
                            java.util.Locale.US, "%.2f", amyVideoStatus.speed.toDouble(),
                        ) +
                        if (videoLatch.consecutiveFailures > 0) {
                            ":retry:" + (videoLatch.lastReason ?: "?")
                        } else {
                            ""
                        }
                },
            )
            // v1.1.16: quality tier + measured frame p95 +
            // window pixels + D-pad focus holder — one admin
            // screenshot now states the box's whole health.
            append(" · tier=").append(qualityTier.name.lowercase())
            if (lockedTier() != null) append("(locked)")
            // v1.1.18: controller tier vs the decorations
            // actually on stage (latched at song boundaries)
            // — a mid-song step pending its boundary shows
            // here instead of toggling the stage.
            if (appliedTier != qualityTier) {
                append("(applied:")
                    .append(appliedTier.name.lowercase()).append(")")
            }
            append(" p95=").append(
                String.format(java.util.Locale.US, "%.1f", frameP95Ms),
            ).append("ms")
            append(" · win=").append(window.decorView.width)
                .append('x').append(window.decorView.height)
            // v1.1.17 diagnostics: latch count, the kept
            // failure history (phase/slot/clip/dancer/code/
            // tier, timestamped — a cycle's period shows),
            // catalogue size, surface recreations, player
            // generation.
            append(" · fails=").append(videoLatch.consecutiveFailures).append("/2")
            append(" · cat=").append(amyVideoCatalogue.size)
            append(" · surf=").append(amyVideoStatus.surfaceRecreations)
            append(" · gen=").append(playerGeneration)
            // v1.1.18: rendered-frame evidence — GL draws
            // this session and the age of the last one, plus
            // watchdog recoveries. A frozen figure with
            // video=on and fails=0 (the Shield, 2026-12-26)
            // separates here: rnd age climbing = the surface
            // stopped drawing while the player played on.
            append(" · rnd=").append(amyVideoStatus.drawCount)
            if (amyVideoStatus.lastDrawUptimeMs > 0L) {
                append('@').append(
                    (SystemClock.uptimeMillis() -
                        amyVideoStatus.lastDrawUptimeMs).coerceAtLeast(0),
                ).append("ms")
            }
            append(" rec=").append(amyVideoStatus.renderRecoveries)
            append(" gf=").append(amyVideoStatus.gateForced)
            append(" g=").append(amyVideoStatus.gateStates)
            // v1.1.20: group-scene draw evidence + recovered
            // code1004 retries (grp/grpr/vr). A composed
            // group scene with grp flat is drawn-but-
            // invisible; retries counted here are transients
            // that recovered in-segment and deliberately
            // left no lastFail entry.
            append(" grp=").append(amyVideoStatus.groupDrawCount)
            if (amyVideoStatus.groupLastDrawUptimeMs > 0L) {
                append('@').append(
                    (SystemClock.uptimeMillis() -
                        amyVideoStatus.groupLastDrawUptimeMs).coerceAtLeast(0),
                ).append("ms")
            }
            append(" grpr=").append(amyVideoStatus.groupRetries)
            append(" vr=").append(amyVideoStatus.videoRetries)
            if (videoFailureHistory.isNotEmpty()) {
                val nowUp = SystemClock.uptimeMillis()
                append(" · lastFail=")
                append(
                    videoFailureHistory.joinToString(",") { f ->
                        f.describe(((nowUp - f.atUptimeMs) / 1000).coerceAtLeast(0))
                    },
                )
            }
            if (packVideoFailedKeys.isNotEmpty()) {
                append(" · packOff=").append(packVideoFailedKeys.joinToString(","))
            }
            packFailedThisSongKey?.let { append(" · packRetry=").append(it) }
            // Smoothness: bubble push rate + presentation
            // intervals + tier transition history.
            append(" · bub=").append(bubblePushHz).append("Hz")
            append(" int95=").append(
                String.format(java.util.Locale.US, "%.1f", intP95Ms),
            )
            append(" intMax=").append(
                String.format(java.util.Locale.US, "%.1f", intMaxMs),
            )
            append(" jank=").append(jankCount)
            if (tierHistory.isNotEmpty()) {
                append(" · tierHist=").append(tierHistory.joinToString(","))
            }
            // Remote: visible focus holder, any-focus,
            // last key + age, input mode, rescue outcome.
            append(" · focus=").append(focusHolderLabel)
            append(" hasFocus=").append(hasAnyFocus)
            append(" lastKey=").append(lastKeyCode)
            if (lastKeyAtMs > 0L) {
                append('@').append(
                    ((SystemClock.elapsedRealtime() - lastKeyAtMs) / 1000)
                        .coerceAtLeast(0),
                ).append('s')
            }
            append(" input=").append(inputModeLabel)
            append(" rescue=").append(rescueResult)
            if (libraryDriveLost) append(" · drive=lost")
            append(" · bpm=").append(currentBpm.toInt())
            if (entry != null) {
                val dancer = Dancers.byKey(entry.dancerKey)
                append(" · 舞者：").append(dancerDisplayName(dancer.key)).append("（")
                    .append(if (entry.isFiller) "随机" else entry.orderedBy).append("选的）")
                val lastEnd = DancerActivity.lastLyricEndMs(lyrics)
                val firstStart = DancerActivity.firstSungStartMs(
                    lyrics, entry.song.artist, entry.song.title,
                )
                when (DancerActivity.phase(positionMs, firstStart, lastEnd)) {
                    DancerActivity.Phase.INVITING -> append(" · 伴舞：前奏邀请")
                    DancerActivity.Phase.OUTRO_HOLD -> append(" · 伴舞：尾奏定格")
                    DancerActivity.Phase.STILL -> append(" · 伴舞：尾奏静止")
                    DancerActivity.Phase.DANCING -> {}
                }
            }
            if (entry?.song?.hasAccompanimentFile == true) {
                // v1.0.47: the pairing was recognised for this
                // song; say so, and say when the file is the one
                // actually playing.
                append(" · 有伴奏文件")
                if (controller.usingAccompanimentFile) append("（正在播）")
            }
            if (controller.accompanimentUnavailable) {
                // Name the actual cause (v1.0.40): on the custom
                // path the processor rejected this song's format;
                // on any other path the live build is the bare
                // retry, which has no vocal processor at all.
                append(" · 伴奏不可用（")
                append(if (controller.sinkLabel == "custom") "此歌格式不支持消音" else "当前通道无消音")
                append("）")
            }
            // v1.0.40: the last playback error (its text leads
            // with the error code name) rides at the very end of
            // the line, so one admin screenshot names the fault.
            val lastErr = controller.lastError
            if (!lastErr.isNullOrEmpty()) append(" · 错误 ").append(lastErr)
        }
    }

    /**
     * The always-on corner QR card: a small white rounded card with
     * the phone-ordering QR and a "扫码点歌" caption, pinned to the
     * top-right corner of every screen (v1.0.19; it sat bottom-right
     * until then). Deliberately has no clickable/focusable modifier
     * — D-pad focus must never land on it. The QR itself stays pure
     * black on white so it scans; only the thin border is
     * translucent dark, to blend with the stage.
     *
     * v1.0.31: the card shrank a full size step (the user: the
     * white card was too big). What shrank is only the card's own
     * white trim — the QR bitmap keeps ZXing's built-in 4-module
     * quiet zone untouched inside the image, so the code still
     * scans as reliably as before; the caption stays.
     *
     * v1.0.36 (the user's final word on this card, 2026-11-15):
     * ONLY the white trim shrinks — the card padding is down to
     * 2dp and the QR to 56/44dp, so the whole card is notably
     * smaller than the v1.0.31 76/60dp card; the caption stays
     * BELOW the code, hugging the card's bottom edge. The QR
     * bitmap itself is pixel-for-pixel what Qr.encode produces
     * (quiet zone included) — nothing is drawn into it, so
     * scanning reliability is unchanged.
     */
    @Composable
    private fun CornerQrCard(ip: String, port: Int, compact: Boolean, modifier: Modifier = Modifier) {
        // v1.0.65: the code grows a moderate notch — 56 -> 82dp
        // (compact 44 -> 60dp), about 1.46x — so a guest can
        // scan it from the couch without walking up to the TV,
        // while the card stays a corner card, not a billboard
        // (the user's word: not double, too big spoils the
        // picture). Every clearance was re-checked at this
        // size and none needed to move: the card (88/66dp
        // wide) still sits inside the queue panel's reserve
        // band, the banner's next-up text reserve (114/90dp)
        // still clears its left edge, the browse/admin end
        // reserve (112/88dp) still clears it, and the panel's
        // topPad (88/70dp) still clears its bottom edge.
        val qrDp = if (compact) 60.dp else 82.dp
        val bitmap = remember(ip, port) { Qr.encode("http://$ip:$port/", 330) }
        Column(
            modifier = modifier
                .border(1.dp, Color.Black.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .background(Color.White, RoundedCornerShape(10.dp))
                .padding(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = s(TvKey.CORNER_QR_DESC),
                modifier = Modifier.width(qrDp).height(qrDp),
            )
            Text(s(TvKey.CORNER_QR_CAPTION), color = Color(0xFF26325E), fontSize = (if (compact) 8 else 10).sp)
        }
    }

    /**
     * The corner card's no-network form (v1.0.42): the exact same
     * card geometry as [CornerQrCard] — same white card, border,
     * code-sized square and caption line — but dimmed, with the
     * waiting-for-network line where the code would be. Before
     * this, a missing LAN address made the corner silently empty
     * (and, the address being re-read only on queue-state bumps,
     * it could stay empty for a whole session); now the corner
     * always explains itself, and the poll in
     * [rememberLanIpAddress] swaps the real QR back in by itself
     * when the network returns. Pure display: no click, no focus.
     */
    @Composable
    private fun CornerQrPlaceholderCard(compact: Boolean, modifier: Modifier = Modifier) {
        // Same code size as CornerQrCard (v1.0.65: 60/82dp) —
        // the two cards must stay the exact same geometry.
        val qrDp = if (compact) 60.dp else 82.dp
        val ink = Color(0xFF26325E).copy(alpha = 0.72f)
        Column(
            modifier = modifier
                .border(1.dp, Color.Black.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                .padding(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.width(qrDp).height(qrDp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    s(TvKey.CORNER_QR_WAITING),
                    color = ink,
                    fontSize = (if (compact) 8 else 9).sp,
                    textAlign = TextAlign.Center,
                )
            }
            Text(s(TvKey.CORNER_QR_CAPTION), color = ink, fontSize = (if (compact) 8 else 10).sp)
        }
    }

    /**
     * The queue panel (v1.0.19): right side of the player screen,
     * below the top-right QR card ([topPad] clears it). Lists the
     * queue exactly as [QueuePanelModel] builds it — since
     * v1.0.51 only the songs waiting behind the next one up,
     * renumbered from 1 — and gives the remote holder the queue
     * actions （现在唱 since v1.0.27, plus 下一首唱 / 删除）. It
     * renders only the model; every mutation goes through
     * KaraokeState, so the phone pages see the same queue change
     * from the same state bump. The caller renders it only when
     * the model says it is visible, so it never shows an empty
     * shell.
     */
    @Composable
    private fun QueuePanel(
        rows: List<QueuePanelModel.Row>,
        compact: Boolean,
        width: Dp,
        topPad: Dp,
        actionIndex: Int?,
        rowRequesters: MutableMap<Int, FocusRequester>,
        playNowRequester: FocusRequester,
        promoteRequester: FocusRequester,
        deleteRequester: FocusRequester,
        onRowClick: (Int) -> Unit,
        onPlayNow: (Int) -> Unit,
        onPromote: (Int) -> Unit,
        onDelete: (Int) -> Unit,
        onPanelFocus: () -> Unit,
    ) {
        Column(
            modifier = Modifier.width(width).fillMaxHeight()
                .padding(start = if (compact) 8.dp else 12.dp, top = topPad)
                .background(cardBg.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .padding(if (compact) 8.dp else 10.dp),
        ) {
            Text(
                s(TvKey.QUEUE_PANEL_TITLE), color = gold,
                fontSize = (if (compact) 13 else 16).sp, fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(rows, key = { row -> "w${row.waitingIndex}" }) { row ->
                    QueuePanelRowItem(
                        row = row,
                        compact = compact,
                        expanded = actionIndex == row.waitingIndex,
                        focusRequester = rowRequesters.getOrPut(row.waitingIndex) { FocusRequester() },
                        playNowRequester = playNowRequester,
                        promoteRequester = promoteRequester,
                        deleteRequester = deleteRequester,
                        onClick = { onRowClick(row.waitingIndex) },
                        onPlayNow = { onPlayNow(row.waitingIndex) },
                        onPromote = { onPromote(row.waitingIndex) },
                        onDelete = { onDelete(row.waitingIndex) },
                        onPanelFocus = onPanelFocus,
                    )
                }
            }
        }
    }

    /** One waiting-song row of the queue panel: number, song, who
     *  ordered it — and, once OK expands it, the action chips
     *  （现在唱 / 下一首唱 / 删除）. Nothing is executed from the
     *  row itself: an action runs only when its own chip takes
     *  the second OK. */
    @Composable
    private fun QueuePanelRowItem(
        row: QueuePanelModel.Row,
        compact: Boolean,
        expanded: Boolean,
        focusRequester: FocusRequester,
        playNowRequester: FocusRequester,
        promoteRequester: FocusRequester,
        deleteRequester: FocusRequester,
        onClick: () -> Unit,
        onPlayNow: () -> Unit,
        onPromote: () -> Unit,
        onDelete: () -> Unit,
        onPanelFocus: () -> Unit,
    ) {
        var focused by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier.fillMaxWidth()
                .border(2.dp, if (focused) gold else Color.Transparent, RoundedCornerShape(8.dp))
                .background(if (focused) cardBg else Color.Transparent, RoundedCornerShape(8.dp))
                .focusRequester(focusRequester)
                .onFocusChanged {
                    focused = it.isFocused
                    if (it.isFocused) onPanelFocus(); noteFocus("panel:row", it.isFocused)
                }
                .clickable { onClick() }
                .padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 6.dp),
        ) {
            Text(
                "${row.number}. ${row.entry.song.displayName}", color = Color.White,
                fontSize = (if (compact) 12 else 14).sp, maxLines = 2,
            )
            Text(
                row.entry.orderedBy, color = soft,
                fontSize = (if (compact) 10 else 11).sp, maxLines = 1,
            )
            if (expanded) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    if (QueuePanelModel.canPlayNow(row.waitingIndex)) {
                        PanelActionChip(
                            s(TvKey.QUEUE_PANEL_PLAY_NOW), compact, playNowRequester, onPanelFocus, onPlayNow,
                        )
                    }
                    if (QueuePanelModel.canPromote(row.waitingIndex)) {
                        PanelActionChip(
                            s(TvKey.QUEUE_PANEL_NEXT), compact, promoteRequester, onPanelFocus, onPromote,
                        )
                    }
                    PanelActionChip(
                        s(TvKey.QUEUE_PANEL_DELETE), compact, deleteRequester, onPanelFocus, onDelete,
                    )
                }
            }
        }
    }

    /** A gold action chip inside an expanded queue-panel row. */
    @Composable
    private fun PanelActionChip(
        label: String,
        compact: Boolean,
        requester: FocusRequester,
        onPanelFocus: () -> Unit,
        onClick: () -> Unit,
    ) {
        var focused by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .border(2.dp, if (focused) Color.White else Color.Transparent, RoundedCornerShape(12.dp))
                .background(gold, RoundedCornerShape(12.dp))
                .focusRequester(requester)
                .onFocusChanged {
                    focused = it.isFocused
                    if (it.isFocused) onPanelFocus(); noteFocus("panel:" + label, it.isFocused)
                }
                .clickable { onClick() }
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                label, color = Color.Black,
                fontSize = (if (compact) 11 else 12).sp, fontWeight = FontWeight.Bold,
            )
        }
    }

    /**
     * One group scene on the raised group floor (v1.1.4 —
     * the single call site both group moments share: the
     * long outro's early group clap and the post-track
     * ceremony's group invite): as wide as the width left
     * of the queue panel's reserve band (so the panel can
     * never cover a figure), standing on the raised floor
     * ([GroupStage] — the feet clear the control buttons'
     * halo by the derived gap). A failed group player hides
     * the scene; the caller's own business (the ceremony
     * card, the singing) carries on without it.
     *
     * v1.1.8: the raise is no longer a placement offset on
     * this box — on the device the GL surface ignored it
     * and the feet stayed on the buttons (see [GroupStage]).
     * The box is instead made taller by the raise, and the
     * raise itself is handed to the renderer, which lifts
     * the picture inside the surface.
     */
    @Composable
    private fun GroupScene(assetPath: String, screenW: Dp) {
        val reserveW = LyricsBand.reserveWidthDp(screenW.value)
        val groupW = (screenW.value - reserveW).coerceAtLeast(0f)
        val raiseDp = GroupStage.floorRaiseDp(groupW)
        val raisePx = with(LocalDensity.current) { raiseDp.dp.toPx().toInt() }
        var groupFailed by remember(assetPath) { mutableStateOf(false) }
        if (!groupFailed) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier.align(Alignment.BottomStart)
                        .width(groupW.dp)
                        .height((GroupStage.boxHeightDp(groupW) + raiseDp).dp),
                ) {
                    GroupVideoFigure(
                        assetPath = assetPath,
                        playing = true,
                        onVideoError = { failure ->
                            // v1.1.19: record it — through
                            // v1.1.18 a group failure hid the
                            // scene silently and lastFail/fails
                            // never saw it. Recorded only; the
                            // solo latch is not fed (the group
                            // scene is garnish, its failure must
                            // not latch the solo dancer).
                            // v1.1.20: a watchdog report is
                            // record-only — it must not hide a
                            // scene whose first frame is merely
                            // slow at a loaded transition (the
                            // gate opens whenever the frame
                            // lands). Only a player error that
                            // survived its in-segment retries
                            // hides the scene.
                            if (failure.reason != "watchdog") {
                                groupFailed = true
                            }
                            videoFailureHistory = (
                                videoFailureHistory + failure.copy(
                                    tier = qualityTier.name.lowercase(),
                                )
                                ).takeLast(6)
                        },
                        floorRaisePx = raisePx,
                        glRenderScale = appliedGlScale,
                        status = amyVideoStatus,
                    )
                }
            }
        }
    }

    /**
     * The post-track ceremony's group stage (v1.1.4, see
     * [Ceremony] for the two-act show): the solo celebrate
     * and the group clap now play during the song's outro;
     * what remains after the track ends is the GROUP
     * INVITE alone — the five in the group invite video
     * (bow → open arms → the presenting gesture) on the
     * raised group floor ([GroupScene]). When a next song
     * is queued, a big card announcing it rides above the
     * scene with the ceremony's countdown; with none (or
     * after a filler song — a random pick is never
     * announced) the scene plays card-less. Purely a
     * function of the ceremony clock; the driver coroutine
     * in [onSongEndedNaturally] owns the lifecycle.
     */
    @Composable
    private fun CeremonyStage(
        next: QueueEntry?,
        elapsedMs: Long,
        totalMs: Long,
        compact: Boolean,
        screenH: Dp,
        screenW: Dp,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // --- the group invite scene, on the raised floor ---
            GroupScene(AmyVideoPack.GROUP_INVITE_ASSET, screenW)
            // --- big next-song card, upper-centre on the stage
            //     (only when a next song is queued) ---
            if (next != null) {
                val remainingSec =
                    ((totalMs - elapsedMs).coerceAtLeast(0L) + 999L) / 1000L
                Column(
                    modifier = Modifier.align(Alignment.TopCenter)
                        // v1.1.17 (user 2026-12-26): no clap
                        // icon above the title, and the card
                        // rides higher so the group figures'
                        // heads never cover the title.
                        .padding(top = screenH * 0.02f)
                        .background(cardBg, RoundedCornerShape(16.dp))
                        .padding(horizontal = 30.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        // The locked next song itself, in the banner's
                        // exact bilingual wording — just much bigger.
                        TvStrings.get(uiLang, TvKey.NEXT_UP, next.song.displayName, next.orderedBy),
                        color = gold,
                        fontSize = (if (compact) 20 else 32).sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        s(TvKey.INTERLUDE_COUNTDOWN, remainingSec.toInt()),
                        color = soft, fontSize = (if (compact) 13 else 17).sp,
                    )
                }
            }
        }
    }

    /** A section heading inside the admin page (v1.0.26). */
    @Composable
    private fun AdminSectionTitle(label: String, compact: Boolean) {
        Text(
            label,
            color = gold,
            fontSize = (if (compact) 16 else 21).sp,
            fontWeight = FontWeight.Bold,
        )
    }

    /**
     * The now-singing line over the lyrics (v1.0.66 — the
     * user: the singer–song line bigger, glowing pink
     * outward "the same as the buttons' light", and the
     * 正在唱 prefix always in front). One notch up in size
     * (15 -> 20sp, compact 12 -> 15sp), white glyphs, and
     * the pink halo is the text's own layered silhouette
     * (see [TextGlow]) in the buttons' focus pink — no
     * blur, the API-30 rule. A long title shrinks to fit
     * the lyrics band by the band's own fit law ([LyricFit],
     * the same one the lyric lines use), so it can never
     * spill toward the QR card or the panel reserve; at
     * the fit floor it clips on one line rather than
     * wrapping and shoving the lyrics down.
     */
    @Composable
    private fun NowSingingLine(text: String, compact: Boolean, bandWidthDp: Float) {
        val baseSize = if (compact) 15 else 20
        val measurer = rememberTextMeasurer()
        val bandWidthPx = with(LocalDensity.current) { bandWidthDp.dp.toPx() }
        // v1.1.17: the attribution tail （（Danny点的）) was
        // clipped on device. Three causes, all fixed here:
        // the measurement ignored the ambient text style
        // (letter spacing the layout actually applies), it
        // kept no headroom for per-glyph rounding at the
        // fitted size, and the lyric fit floor (0.6x) left
        // a long title still too wide — clipping the tail
        // instead of shrinking further. This line now
        // measures with the ambient style merged, keeps
        // 3% headroom, and shrinks as far as needed
        // (floor 9sp) so the whole line always shows.
        val ambientStyle = androidx.compose.material3.LocalTextStyle.current
        val fittedSize = remember(text, baseSize, bandWidthPx, ambientStyle) {
            val natural = measurer.measure(
                text = text,
                style = ambientStyle.merge(TextStyle(fontSize = baseSize.sp)),
            ).size.width
            if (natural <= 0 || bandWidthPx <= 0f) {
                baseSize.toFloat()
            } else {
                (baseSize * (bandWidthPx * 0.97f / natural))
                    .coerceIn(9f, baseSize.toFloat())
            }
        }
        Box {
            for ((dx, dy, alpha) in TextGlow.LAYERS) {
                Text(
                    text,
                    color = ControlGlow.FOCUS_COLOR.copy(alpha = alpha),
                    fontSize = fittedSize.sp,
                    maxLines = 1,
                    modifier = Modifier.offset(dx.dp, dy.dp),
                )
            }
            Text(text, color = Color.White, fontSize = fittedSize.sp, maxLines = 1)
        }
    }

    /**
     * The admin entry (v1.0.26 on the old home screen, v1.0.29
     * also on the player screen, v1.0.31 also on the browse
     * page): just a small gear in a circle — the user's ruling
     * was "a little gear in the front, the settings behind it".
     * Same component everywhere, so the doors can never drift
     * apart. Same focus language as every
     * other control (a ring when focused, tap/OK to open); its
     * content description names it ("Settings") in both UI
     * languages, since the glyph itself carries no text.
     */
    @Composable
    private fun GearButton(compact: Boolean, onClick: () -> Unit) {
        var focused by remember { mutableStateOf(false) }
        // v1.0.66: the gear wears the control chips' glow
        // (the user: the settings button up top didn't change
        // colour either) — a white halo at rest; under the
        // remote's focus or a pressing finger it grows a
        // notch and the halo turns pink, exactly the chips'
        // language (see ControlGlow). Its gold focus ring
        // stays — the ring is the rows-and-cards focus
        // language all over the TV pages; the halo is what
        // changes colour.
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val highlighted = focused || pressed
        // v1.0.68: the circle shrinks ~15% (the user, on
        // .67: the buttons up top are still too big) —
        // 46 -> 39, compact 36 -> 31. The glyph's size
        // does NOT change (the user's correction: font
        // sizes stay) — 24sp still fits the 39dp circle.
        val sizeDp = if (compact) 31 else 39
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .graphicsLayer {
                    val s = if (highlighted) ControlGlow.FOCUS_SCALE else 1f
                    scaleX = s
                    scaleY = s
                }
                .controlGlow(
                    if (highlighted) ControlGlow.FOCUS_COLOR else ControlGlow.NORMAL_COLOR,
                    highlighted,
                    cornerDp = sizeDp / 2f,
                )
                .border(2.dp, if (focused) gold else Color.Transparent, CircleShape)
                .background(cardBg, CircleShape)
                .focusRequester(gearRequester)
                .onFocusChanged {
                    focused = it.isFocused
                    noteFocus(
                        screen.name.lowercase() + ":gear", it.isFocused,
                    )
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                ) { onClick() }
                .semantics { contentDescription = s(TvKey.ADMIN_GEAR_DESC) },
            contentAlignment = Alignment.Center,
        ) {
            Text("⚙", color = Color.White, fontSize = (if (compact) 18 else 24).sp)
        }
    }

    @Composable
    private fun EntryCard(
        label: String,
        compact: Boolean,
        // v1.0.65: lets a screen pin its initial-focus anchor
        // on its first card (same pattern as ListRow's).
        modifier: Modifier = Modifier,
        onClick: () -> Unit,
    ) {
        var focused by remember { mutableStateOf(false) }
        Box(
            modifier = modifier
                .height(if (compact) 54.dp else 84.dp)
                .border(2.dp, if (focused) gold else Color.Transparent, RoundedCornerShape(12.dp))
                .background(cardBg, RoundedCornerShape(12.dp))
                .onFocusChanged {
                    focused = it.isFocused
                    noteFocus(
                        screen.name.lowercase() + ":" + label.take(18),
                        it.isFocused,
                    )
                }
                .clickable { onClick() }
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, color = Color.White, fontSize = (if (compact) 15 else 20).sp, fontWeight = FontWeight.Bold)
        }
    }

    /** v1.1.18: dialog buttons own the remote explicitly.
     *  Through v1.1.17 the Material AlertDialog buttons
     *  were unlabelled and nothing requested their focus:
     *  focus could rest on them invisibly to the rescue
     *  net (stale label, aggregate true), and on dismissal
     *  the vacuum it left was the net's to clean up. The
     *  confirm button now takes initial focus with a
     *  dialog: label; both buttons report gain/loss
     *  through noteFocus like every other control. */
    @Composable
    private fun DialogConfirmButton(
        text: String,
        onClick: () -> Unit,
    ) {
        val requester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            requestFocusWithRetry(requester, "dialog:")
        }
        Button(
            onClick = onClick,
            modifier = Modifier
                .focusRequester(requester)
                .onFocusChanged {
                    noteFocus("dialog:confirm", it.isFocused)
                },
        ) { Text(text) }
    }

    @Composable
    private fun DialogCancelButton(
        text: String,
        onClick: () -> Unit,
    ) {
        TextButton(
            onClick = onClick,
            modifier = Modifier.onFocusChanged {
                noteFocus("dialog:cancel", it.isFocused)
            },
        ) { Text(text) }
    }

    @Composable
    private fun Chip(
        label: String,
        selected: Boolean,
        modifier: Modifier = Modifier,
        onFocused: () -> Unit = {},
        /** v1.1.18: the diagnostics focus label this chip
         *  owns (control-bar chips pass player:*). Null
         *  derives screen:label. Gain claims it, loss
         *  clears it if still owned (noteFocus) — the
         *  label can never name a chip that let go. */
        focusLabel: String? = null,
        /** v1.0.25: the player control bar passes this — slimmer
         *  padding and type so all ten chips fit a compact
         *  landscape's width in ONE row (see the v1.0.25 chapter:
         *  the old fit overflowed and the last chip wrapped
         *  vertically, inflating the whole bar). */
        compact: Boolean = false,
        /** v1.0.64: the player control bar's chips pass this —
         *  an outer halo behind the chip (see ControlGlow).
         *  v1.0.65 (the user's final word on the halo): WHITE
         *  at rest for every chip; the highlighted chip —
         *  holding the remote's focus, or pressed by a
         *  finger — grows a notch and glows PINK, which on
         *  the TV doubles as the primary focus indicator.
         *  Every other chip (browse filters, the banner's
         *  language switch, admin) leaves it off. */
        glow: Boolean = false,
        /** v1.0.66: the player control bar's six chips pass
         *  this — one notch slimmer (type and padding, see
         *  below) now that the bar's spacing has room to
         *  breathe; the user, on the real TV: the bottom
         *  buttons smaller, the gaps between them bigger.
         *  No other chip shrinks. v1.0.67: one notch further
         *  still (the user, after a night on .66: the
         *  buttons are still too big) — see the tier values
         *  below; the bar's spacing grows again to match.
         *  v1.0.68: the shapes shrink a third notch (the
         *  user, on .67: still too big) — horizontal
         *  8 -> 6dp, vertical 2 -> 1dp, compact one notch
         *  under as ever — but the TYPE does not move (the
         *  user's correction: font sizes stay at .67's
         *  11/10sp); the row spacing HOLDS at .67's
         *  24/18dp, so the gaps grow by what the chips
         *  shed. */
        inControlBar: Boolean = false,
        /** v1.0.69: the banner's language buttons pass
         *  this — a fixed-diameter CIRCLE, not a
         *  content-sized rect (the user, on the v1.0.67
         *  pill: the capsule looks odd — split it back
         *  into two identical circles, one diameter). */
        circle: Boolean = false,
        onClick: () -> Unit,
    ) {
        var focused by remember { mutableStateOf(false) }
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val highlighted = focused || pressed
        val clickMod = if (glow) {
            Modifier.clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
            ) { onClick() }
        } else {
            Modifier.clickable { onClick() }
        }
        // v1.0.69: ONE shared diameter for both language
        // buttons (32dp, compact 28dp: the pill's height
        // tier); the halo corner follows at half of it.
        val circleDiameter = if (compact) 28.dp else 32.dp
        val chipShape = if (circle) CircleShape else RoundedCornerShape(16.dp)
        Box(
            contentAlignment = if (circle) Alignment.Center else Alignment.TopStart,
            modifier = modifier
                .then(
                    if (glow) {
                        Modifier
                            .graphicsLayer {
                                val s = if (highlighted) ControlGlow.FOCUS_SCALE else 1f
                                scaleX = s
                                scaleY = s
                            }
                            .controlGlow(
                                if (highlighted) ControlGlow.FOCUS_COLOR else ControlGlow.NORMAL_COLOR,
                                highlighted,
                                cornerDp = if (circle) circleDiameter.value / 2f else 16f,
                            )
                    } else {
                        Modifier
                    },
                )
                .then(if (circle) Modifier.size(circleDiameter) else Modifier)
                .border(2.dp, if (focused) Color.White else Color.Transparent, chipShape)
                .background(if (selected) gold else cardBg, chipShape)
                .onFocusChanged {
                    focused = it.isFocused
                    // v1.1.17: every anchor labels itself for
                    // diagnostics. v1.1.18: gain AND loss go
                    // through noteFocus, so the label clears
                    // when this chip lets go.
                    noteFocus(
                        focusLabel
                            ?: (screen.name.lowercase() + ":" +
                                label.take(18)),
                        it.isFocused,
                    )
                    if (it.isFocused) onFocused()
                }
                .then(clickMod)
                // v1.0.24: chips sit a touch tighter (vertical
                // 6dp -> 4dp) so the always-on control bar takes
                // less of the stage's height. v1.0.66: the
                // control bar's own chips sit one notch tighter
                // still (inControlBar) — the bar's wider spacing
                // is what the eye reads, not chip bulk.
                // v1.0.67: the control bar tier tightens one
                // more notch (horizontal 10 -> 8dp, vertical
                // 3 -> 2dp; compact follows one notch under,
                // as it did in .66). v1.0.68: a third notch
                // (horizontal 8 -> 6dp, compact 6 -> 5dp,
                // vertical 2 -> 1dp). v1.0.69: a circle chip
                // takes no padding at all — its fixed size
                // governs and the label sits centred.
                .then(
                    if (circle) {
                        Modifier
                    } else {
                        Modifier.padding(
                            horizontal = when {
                                inControlBar && compact -> 5.dp
                                inControlBar -> 6.dp
                                compact -> 8.dp
                                else -> 12.dp
                            },
                            vertical = if (inControlBar) 1.dp else 4.dp,
                        )
                    },
                ),
        ) {
            // maxLines = 1 is a hard rule, not a style choice: a
            // chip label must never wrap character-by-character
            // and blow up its row's height again (v1.0.25 root
            // cause) — on an impossibly narrow window it clips
            // instead.
            Text(
                label,
                color = if (selected) Color.Black else Color.White,
                fontSize = when {
                    inControlBar && compact -> 10.sp
                    inControlBar -> 11.sp
                    compact -> 12.sp
                    else -> 13.sp
                },
                maxLines = 1,
            )
        }
    }

    /**
     * The browse page's search field (v1.0.46): a wide focusable
     * box showing the current query, or the hint while the query
     * is empty. Tap/OK opens the editor dialog — that is how a
     * voice result stays editable. Same focus language as the
     * chips and rows (a gold ring when focused).
     */
    @Composable
    private fun SearchField(compact: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
        var focused by remember { mutableStateOf(false) }
        val hasQuery = browseQuery.isNotBlank()
        Box(
            modifier = modifier
                .border(2.dp, if (focused) gold else Color.Transparent, RoundedCornerShape(16.dp))
                .background(cardBg, RoundedCornerShape(16.dp))
                .onFocusChanged {
                    focused = it.isFocused
                    noteFocus("browse:search", it.isFocused)
                }
                .clickable { onClick() }
                .padding(horizontal = 12.dp, vertical = if (compact) 5.dp else 7.dp),
        ) {
            Text(
                if (hasQuery) "🔍 $browseQuery" else s(TvKey.SEARCH_HINT),
                color = if (hasQuery) Color.White else soft,
                fontSize = (if (compact) 12 else 13).sp,
                maxLines = 1,
            )
        }
    }

    /**
     * The 🎤 voice-search button (v1.0.46). Greyed when the device
     * has no recognition service ([VoiceSearch.ButtonState]); it
     * stays focusable and clickable in every state so the remote
     * can always reach it and tapping it always explains itself
     * (the no-service line also stands under the search row).
     */
    @Composable
    private fun VoiceButton(
        compact: Boolean,
        state: VoiceSearch.ButtonState,
        onClick: () -> Unit,
    ) {
        var focused by remember { mutableStateOf(false) }
        val ready = state == VoiceSearch.ButtonState.READY
        Box(
            modifier = Modifier
                .focusRequester(voiceButtonRequester)
                .border(2.dp, if (focused) Color.White else Color.Transparent, RoundedCornerShape(16.dp))
                .background(if (ready) cardBg else Color(0xFF39415C), RoundedCornerShape(16.dp))
                .onFocusChanged {
                    focused = it.isFocused
                    noteFocus("browse:voice", it.isFocused)
                }
                .clickable { onClick() }
                .padding(horizontal = 12.dp, vertical = if (compact) 5.dp else 7.dp)
                .semantics { contentDescription = s(TvKey.VOICE_BUTTON) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                s(TvKey.VOICE_BUTTON),
                color = if (ready) Color.White else soft,
                fontSize = (if (compact) 12 else 13).sp,
                maxLines = 1,
            )
        }
    }

    @Composable
    private fun ListRow(
        label: String,
        compact: Boolean,
        modifier: Modifier = Modifier,
        onClick: () -> Unit,
    ) {
        var focused by remember { mutableStateOf(false) }
        Box(
            modifier = modifier
                .fillMaxWidth()
                .border(2.dp, if (focused) gold else Color.Transparent, RoundedCornerShape(8.dp))
                .background(if (focused) cardBg else Color.Transparent, RoundedCornerShape(8.dp))
                .onFocusChanged {
                    focused = it.isFocused
                    noteFocus(
                        screen.name.lowercase() + ":" + label.take(18),
                        it.isFocused,
                    )
                }
                .clickable { onClick() }
                .padding(horizontal = 14.dp, vertical = if (compact) 6.dp else 10.dp),
        ) {
            Text(label, color = Color.White, fontSize = (if (compact) 14 else 18).sp, maxLines = 1)
        }
    }
}
