package com.dannycom888.shieldkaraoke.video

/**
 * Session latch for the dancer-video stage, kept pure so
 * the failure policy can be unit tested without a player:
 * the caller reports each song's video outcome and asks
 * [videoAllowed] before starting the next song's video.
 *
 * This replaces the old session latch (v1.1.16), a boolean
 * that latched on the first video failure and was never
 * reset — one transient stall (a slow first frame tripping
 * the stall check) silently killed the dancers for every
 * later song in the run, with nothing on screen saying
 * why. The new policy separates a bad song from a broken
 * stage:
 *
 * - One failure costs that song only. The next song still
 *   gets its video; a single bad clip or one-off stall
 *   must not take the whole evening's dancers with it.
 * - Two CONSECUTIVE failures latch the session. A song
 *   whose video played fine in between ([onSongVideoOk])
 *   proves the stage still works and resets the count, so
 *   only back-to-back failures — the signature of a stage
 *   that is genuinely broken, not unlucky — give up on
 *   video for the rest of the run.
 * - Once latched, successes no longer unlatch: if the
 *   stage recovered enough to play a song's video after
 *   latching (it should not be asked to, but a song
 *   already in flight may finish cleanly), that is not
 *   evidence the fault is gone, and flapping video on and
 *   off song by song is worse than a steady no-video
 *   stage. Only [reset] — a new run — clears the latch.
 *
 * Idle-graphic errors are never reported here: the caller
 * excludes them, because the idle backdrop failing says
 * nothing about whether song video works, and counting it
 * would latch the dancers over a decoration.
 */
class VideoLatch {

    /** Failures since the last song whose video played
     *  fine. The latch trips when this reaches 2. */
    var consecutiveFailures: Int = 0
        private set

    /** True once two consecutive failures have given up on
     *  video for the session. */
    var latched: Boolean = false
        private set

    /** The most recent failure's reason, for the
     *  diagnostics line — kept after a success so a healed
     *  one-off still leaves its trace. */
    var lastReason: String? = null
        private set

    /**
     * Record a song-video failure. Increments the
     * consecutive count, remembers [reason], and latches
     * the session at two consecutive failures. Returns the
     * latch state after this failure — true means "no more
     * video this session".
     */
    fun onFailure(reason: String): Boolean {
        consecutiveFailures++
        lastReason = reason
        if (consecutiveFailures >= FAILURES_TO_LATCH) latched = true
        return latched
    }

    /**
     * A song's video played fine: the stage works, so the
     * consecutive-failure count starts over. Deliberately
     * does NOT unlatch — see the class doc.
     */
    fun onSongVideoOk() {
        consecutiveFailures = 0
    }

    /** May the next song start its video? */
    fun videoAllowed(): Boolean = !latched

    /** Forget everything (new run): no failures, no latch,
     *  no remembered reason. */
    fun reset() {
        consecutiveFailures = 0
        latched = false
        lastReason = null
    }

    companion object {
        /** Consecutive failures that latch the session: one
         *  is a bad song, two in a row is a broken stage. */
        const val FAILURES_TO_LATCH = 2
    }
}

/**
 * v1.1.17: one dancer-video failure, with everything the
 * diagnostics line needs to name it in a single admin
 * screenshot. Through v1.1.16 a failure was a bare reason
 * word ("error") — the PlaybackException was discarded at
 * the listener, so the 2026-12-26 device report
 * (video=fallback:error, Amy never appears, William
 * cycling ~60 s on/off, invite normal) could not be
 * separated into invite-vs-dance, slot, clip, dancer, or
 * error code after the fact.
 *
 * [phase] is the figure mode at failure ("invite",
 * "dance", "celebrate", "clap", "idle", "group");
 * [slot] the texture slot whose player failed (0/1, -1
 * when not slot-bound); [clip] the clip that slot was
 * loading/playing; [dancerKey] whose figure it was —
 * Amy's built-in path and pack dancers' failures must
 * be separable. [atUptimeMs] timestamps the failure so
 * a periodic cycle's period is visible across the kept
 * history. [counted] says whether this failure fed the
 * latch count (per-song dedup: only a song's first
 * failure counts).
 */
data class VideoFailure(
    val reason: String,
    val phase: String = "?",
    val slot: Int = -1,
    val clip: String? = null,
    val dancerKey: String? = null,
    val errorCode: Int? = null,
    val errorMessage: String? = null,
    val atUptimeMs: Long = 0L,
    val counted: Boolean = true,
    /** Quality tier in force at failure (filled by the
     *  caller, which owns the tier) — a failure that
     *  lands exactly on a tier transition reads
     *  differently from one at a stable tier. */
    val tier: String? = null,
) {
    /** Compact one-token form for the diagnostics line,
     *  e.g. `error:dance/s1/dance-fast-03/code2001@412s`.
     *  The age is supplied by the caller (the record
     *  itself is clock-free). */
    fun describe(ageSec: Long): String = buildString {
        append(reason).append(':').append(phase)
        if (slot >= 0) append("/s").append(slot)
        if (!clip.isNullOrEmpty()) append('/').append(clip)
        if (!dancerKey.isNullOrEmpty()) append('/').append(dancerKey)
        if (errorCode != null) append("/code").append(errorCode)
        if (!tier.isNullOrEmpty()) append('/').append(tier)
        if (!counted) append("/dup")
        append('@').append(ageSec).append('s')
    }
}

/**
 * v1.1.17: per-song failure dedup for the latch count.
 *
 * The v1.1.16 defect: every onSoloVideoError call fed
 * [VideoLatch.onFailure] with no per-song dedup, so the
 * two slot players failing from one cause in one song
 * (shared GL surface / decoder pool — the invite→dance
 * transition runs both) counted as two consecutive
 * failures and latched the session inside a single
 * song; the next song never got its retry, and Amy
 * never appeared again that run. One song, one count:
 * the first failure of a song counts, repeats within
 * the same song are recorded for diagnostics but do
 * not count.
 */
class SongFailureGate {
    private var countedSongKey: String? = null

    /** True the first time a failure is reported for
     *  [songKey]; false for repeats within that song. A
     *  null key (no song on stage) always counts — there
     *  is no song to dedup against. */
    fun shouldCount(songKey: String?): Boolean {
        if (songKey == null) return true
        if (countedSongKey == songKey) return false
        countedSongKey = songKey
        return true
    }

    fun reset() {
        countedSongKey = null
    }
}

/**
 * v1.1.20: in-segment recovery policy for transient player
 * errors, pure so it is unit-testable without a player.
 *
 * Device evidence (Shield, v1.1.19, 2026-12-28): the group
 * invite died with `error:group/group-invite.mp4/code1004`
 * and WALL-E's dance-w1 errored code1004 on BOTH slots in
 * the same second. 1004 is Media3's
 * ERROR_CODE_FAILED_RUNTIME_CHECK (verified in the shipped
 * media3-common 1.8.1: PlaybackException
 * .ERROR_CODE_FAILED_RUNTIME_CHECK = 1004) — an unexpected
 * runtime failure inside a renderer/source, the signature
 * of a decoder/surface race at a transition (solo players
 * releasing while the group player cold-prepares; both
 * solo slots re-pointed at recreated surfaces), NOT a bad
 * clip: the same clips play fine on other transitions.
 * Through v1.1.19 one such error hid the group scene for
 * the whole ceremony and degraded the pack dancer for the
 * song. Now the affected player re-prepares in place,
 * staggered per slot so the two slots never re-prepare in
 * the same instant, and only an error that survives the
 * retries is reported as a failure.
 */
object VideoErrorRecovery {
    /** Media3 PlaybackException
     *  .ERROR_CODE_FAILED_RUNTIME_CHECK. */
    const val ERROR_CODE_FAILED_RUNTIME_CHECK = 1004

    /**
     * v1.1.21: error codes that earn an in-segment retry.
     * Device evidence (Shield, v1.1.20, 2026-12-29): the
     * group invite died with code4001
     * (ERROR_CODE_DECODER_INIT_FAILED), grpr=1 grp=0 — the
     * v1.1.20 list knew only 1004, so a decoder that failed
     * to initialise at the transition race hid the whole
     * segment. The decoding family splits by whether a
     * rebuild can plausibly succeed: 4000 (decoding
     * unspecified), 4001 (decoder init failed), 4002
     * (decoder query failed) and 4003 (decoding failed)
     * are transient contention signatures and retry;
     * 4004 (format exceeds capabilities) and 4005 (format
     * unsupported) are properties of the clip/device pair —
     * rebuilding replays the same verdict, so they report
     * immediately as before.
     */
    val RETRYABLE_ERROR_CODES: Set<Int> = setOf(
        ERROR_CODE_FAILED_RUNTIME_CHECK,
        4000, // ERROR_CODE_DECODING_UNSPECIFIED
        4001, // ERROR_CODE_DECODER_INIT_FAILED
        4002, // ERROR_CODE_DECODER_QUERY_FAILED
        4003, // ERROR_CODE_DECODING_FAILED
    )

    /** Re-prepares allowed per error burst. */
    const val MAX_RETRIES = 2

    /** Errors further apart than this are a new burst —
     *  a clip that played cleanly for half a minute and
     *  then hits a transition race earns fresh retries. */
    const val BURST_WINDOW_MS = 30_000L

    /** Stagger between the two solo slots' re-prepares so
     *  they never contend for decoders simultaneously. */
    const val SLOT_STAGGER_MS = 550L

    /** Delay before retry number [retryIndex] (0-based) on
     *  [slot] (-1 for the group scene): long enough for a
     *  releasing decoder/surface to settle, short enough
     *  to land inside the same ceremony segment / pass. */
    fun retryDelayMs(retryIndex: Int, slot: Int): Long =
        350L + retryIndex * 550L + if (slot == 1) SLOT_STAGGER_MS else 0L

    /**
     * Decide one error: [attemptsUsed] re-prepares already
     * spent in the current burst, [sinceLastErrorMs] since
     * the previous error on this player (Long.MAX_VALUE
     * when none). Returns the attempts count to carry
     * forward if this error should be retried in place, or
     * null if it must be reported as a failure.
     */
    fun retryAttempts(
        errorCode: Int?,
        attemptsUsed: Int,
        sinceLastErrorMs: Long,
    ): Int? {
        if (errorCode !in RETRYABLE_ERROR_CODES) return null
        val used = if (sinceLastErrorMs > BURST_WINDOW_MS) 0 else attemptsUsed
        if (used >= MAX_RETRIES) return null
        return used + 1
    }

    /**
     * v1.1.21: where a recovered player should resume.
     * Through v1.1.20 the solo retry seeked back to the
     * position captured at the error, so the figure
     * resumed 350–1450 ms (the retry delay) behind the
     * song clock — dance passes bend back via the drift
     * nudge, but specials (invite/celebrate/clap) have no
     * nudge and stayed slow by that much; the group retry
     * restarted from 0 outright. The resume point is the
     * error position plus the wall-clock recovery time
     * scaled by playback [speed] (the caller passes 0
     * elapsed when the clock was paused through the
     * recovery). A looping clip wraps modulo its
     * [durationMs]; a non-looping clip clamps at its end
     * (the timeline says it is over). Unknown duration
     * (<= 0) leaves the target unclamped.
     */
    fun recoverySeekMs(
        positionMs: Long,
        elapsedMs: Long,
        speed: Float,
        durationMs: Long,
        looping: Boolean,
    ): Long {
        val target = positionMs +
            (elapsedMs.coerceAtLeast(0L) * speed).toLong()
        if (durationMs <= 0L) return target.coerceAtLeast(0L)
        return if (looping) {
            ((target % durationMs) + durationMs) % durationMs
        } else {
            target.coerceIn(0L, durationMs)
        }
    }
}
