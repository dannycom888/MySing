package com.dannycom888.shieldkaraoke.ui

import kotlin.math.ceil

/**
 * Adaptive decoration quality (v1.1.16), kept pure so the
 * policy can be unit tested with synthetic frame times:
 * the stage measures its own frame times, and these types
 * turn that measurement into how much decoration the stage
 * may draw.
 *
 * The problem: the app must run smoothly not only on the
 * Shield it was built for but on cheap set-top boxes whose
 * GPUs choke on the full decoration stack (bubble and star
 * fields, spotlight beams, the GL dancers at full render
 * scale, the floor reflection). A device-model table would
 * rot immediately — new boxes appear constantly, and the
 * same model ships with different silicon — so the tier
 * self-calibrates from measured frame time instead: a box
 * that holds the frame budget keeps the full stage, a box
 * that cannot sheds decoration until it can.
 *
 * Tiers degrade DECORATIONS ONLY. Lyrics, the queue, the
 * dancers' presence and every control behave identically
 * at every tier; what changes is how much ambient dressing
 * is drawn around them and at what GL render scale. A
 * singer on a weak box gets the same karaoke with a
 * plainer stage, never a lesser karaoke.
 */
enum class QualityTier { FULL, REDUCED, MINIMAL }

/**
 * What a [QualityTier] allows the stage to draw. Counts
 * come in full/compact pairs because the stage already
 * shrinks its fields on compact layouts (see [Bubbles]);
 * a zero count disables that field outright.
 */
data class TierParams(
    val bubbleCountFull: Int,
    val bubbleCountCompact: Int,
    val starCountFull: Int,
    val starCountCompact: Int,
    /** Milliseconds between star-field animation frames;
     *  0 when there are no stars to animate. */
    val starFrameIntervalMs: Long,
    val beamsEnabled: Boolean,
    /** GL render scale for the dancer stage, 1.0 = native. */
    val glRenderScale: Float,
    val reflectionEnabled: Boolean,
)

/** The decoration budget for [tier]. FULL is the stage as
 *  designed (the counts the fields ship with); REDUCED
 *  halves the particle fields, slows their animation and
 *  renders GL at three-quarter scale; MINIMAL drops the
 *  particle fields, beams and reflection entirely and
 *  halves the GL scale — the floor a box must still hold
 *  the frame budget at. */
fun tierParams(tier: QualityTier): TierParams = when (tier) {
    QualityTier.FULL -> TierParams(
        bubbleCountFull = 20,
        bubbleCountCompact = 14,
        starCountFull = 108,
        starCountCompact = 72,
        starFrameIntervalMs = 33L,
        beamsEnabled = true,
        glRenderScale = 1.0f,
        reflectionEnabled = true,
    )
    QualityTier.REDUCED -> TierParams(
        bubbleCountFull = 10,
        bubbleCountCompact = 7,
        starCountFull = 54,
        starCountCompact = 36,
        starFrameIntervalMs = 66L,
        beamsEnabled = true,
        glRenderScale = 0.75f,
        reflectionEnabled = true,
    )
    QualityTier.MINIMAL -> TierParams(
        bubbleCountFull = 0,
        bubbleCountCompact = 0,
        starCountFull = 0,
        starCountCompact = 0,
        starFrameIntervalMs = 0L,
        beamsEnabled = false,
        glRenderScale = 0.5f,
        reflectionEnabled = false,
    )
}

/**
 * A sliding window of recent frame times (milliseconds)
 * with a 95th-percentile readout. p95 rather than the mean
 * because the user feels the bad frames, not the average
 * one: a stage averaging 8 ms with every twentieth frame
 * at 40 ms looks like a stutter, and p95 is the number
 * that sees it. The window is bounded ([maxSamples]) so
 * the statistic describes the stage as it is now, not as
 * it was at song start — after a tier change the old
 * tier's frames age out within one window.
 */
class FrameTimeStats(private val maxSamples: Int = 120) {

    private val samples = ArrayDeque<Double>()

    /** Record one frame's duration. Non-finite or negative
     *  samples are dropped: a clock glitch must not poison
     *  the percentile. */
    fun add(frameMs: Double) {
        if (!frameMs.isFinite() || frameMs < 0.0) return
        samples.addLast(frameMs)
        val cap = maxSamples.coerceAtLeast(1)
        while (samples.size > cap) samples.removeFirst()
    }

    /**
     * The 95th percentile frame time by the nearest-rank
     * method (the smallest sample at or above 95% of the
     * window), or 0.0 when no frame has been recorded yet —
     * "no evidence" reads as fast, so a fresh stage starts
     * at FULL and only measured slowness talks it down.
     */
    fun p95(): Double {
        if (samples.isEmpty()) return 0.0
        val sorted = samples.sorted()
        val rank = ceil(0.95 * sorted.size).toInt().coerceIn(1, sorted.size)
        return sorted[rank - 1]
    }

    fun size(): Int = samples.size

    fun clear() {
        samples.clear()
    }
}

/**
 * Steps the [QualityTier] up and down from periodic p95
 * evaluations (the caller evaluates about every 2 s and
 * passes the current time in, so the policy is testable
 * without a clock).
 *
 * The asymmetry is the point: downgrades are quick,
 * upgrades are patient. Climbing back is deliberately
 * slow: p95 must stay under [FAST_THRESHOLD_MS] for a
 * full [FAST_HOLD_MS], and upgrades are spaced at least
 * [UPGRADE_SPACING_MS] apart. The gap between the two
 * thresholds is the dead band: a p95 in between resets
 * both streaks and changes nothing, which is what a box
 * comfortably holding its tier looks like.
 *
 * v1.1.18 anti-oscillation (the Shield, 2026-12-26:
 * full>reduced>minimal>reduced>full inside 48 s while
 * the interval p95 read a perfect 17.0 ms): a downgrade
 * now needs slow evidence SUSTAINED over time, not just
 * counted. The caller's window is 10 s evaluated every
 * 2 s, so three consecutive slow evaluations were the
 * same bad patch counted three times — one song-start
 * hitch cluster shed a tier, the next shed another 6 s
 * later, and the patient upgrades then walked it back
 * up in plain sight, toggling the decoration layer
 * mid-song each step. Now: slow evaluations must span
 * [SLOW_SPAN_MS] before they shed a tier; after a
 * downgrade the next one waits [DOWNGRADE_COOLDOWN_MS]
 * (the new tier proves itself on fresh frames); after
 * an upgrade, downgrades are graced for
 * [UPGRADE_GRACE_MS]. The one fast path left is severe
 * evidence — p95 past [SEVERE_INTERVAL_THRESHOLD_MS],
 * half the frame rate sustained over [SEVERE_SPAN_MS] —
 * which sheds immediately and ignores the cooldowns:
 * that is a cheap box drowning, not a hitch, and it
 * must still drop fast.
 */
class TierController {

    var tier: QualityTier = QualityTier.FULL
        private set

    /** v1.1.18: whether the most recent downgrade was
     *  earned by severe evidence. The caller applies a
     *  severe shed to the decorations immediately, even
     *  mid-song; an ordinary shed waits for the song
     *  boundary so decorations never toggle mid-song. */
    var lastDowngradeSevere: Boolean = false
        private set

    /** Consecutive slow evaluations since the last
     *  non-slow one (or since the last downgrade). */
    private var slowStreak = 0

    /** When the current slow streak began (v1.1.18: the
     *  span requirement reads it). */
    private var slowStreakStartMs: Long? = null

    /** Consecutive severe evaluations and their start —
     *  the fast path's own streak (a severe evaluation
     *  is also slow, so it feeds both). */
    private var severeStreak = 0
    private var severeStreakStartMs: Long? = null

    /** When the current run of fast evaluations began, or
     *  null when the last evaluation was not fast. */
    private var fastStreakStartMs: Long? = null

    /** When the last upgrade happened, or null if this run
     *  has never upgraded (a never-upgraded stage owes no
     *  spacing debt). */
    private var lastUpgradeMs: Long? = null

    /** When the last downgrade happened (v1.1.18
     *  cooldown), or null if none yet. */
    private var lastDowngradeMs: Long? = null

    /**
     * Feed one evaluation: the window's [p95Ms] at time
     * [nowMs]. Returns the tier in force after this
     * evaluation. At most one step per evaluation, and
     * never past FULL or MINIMAL.
     */
    fun evaluate(
        p95Ms: Double,
        nowMs: Long,
        slowThresholdMs: Double = SLOW_THRESHOLD_MS,
        fastThresholdMs: Double = FAST_THRESHOLD_MS,
        severeThresholdMs: Double = SEVERE_INTERVAL_THRESHOLD_MS,
    ): QualityTier {
        if (p95Ms > slowThresholdMs) {
            // Slow: the fast streak is over, and the slow
            // streak grows toward a downgrade.
            fastStreakStartMs = null
            if (slowStreak == 0) slowStreakStartMs = nowMs
            slowStreak++
            val severe = p95Ms > severeThresholdMs
            if (severe) {
                if (severeStreak == 0) severeStreakStartMs = nowMs
                severeStreak++
            } else {
                severeStreak = 0
                severeStreakStartMs = null
            }
            val severeEarned = severeStreak >= SLOW_EVALS_TO_DOWNGRADE &&
                nowMs - (severeStreakStartMs ?: nowMs) >= SEVERE_SPAN_MS
            val ordinaryEarned = slowStreak >= SLOW_EVALS_TO_DOWNGRADE &&
                nowMs - (slowStreakStartMs ?: nowMs) >= SLOW_SPAN_MS &&
                (lastDowngradeMs == null ||
                    nowMs - lastDowngradeMs!! >= DOWNGRADE_COOLDOWN_MS) &&
                (lastUpgradeMs == null ||
                    nowMs - lastUpgradeMs!! >= UPGRADE_GRACE_MS)
            if (severeEarned || ordinaryEarned) {
                // Each downgrade must be earned by its own
                // sustained evidence — reset so the next
                // step down starts from zero, not from the
                // tail of the same run.
                slowStreak = 0
                slowStreakStartMs = null
                severeStreak = 0
                severeStreakStartMs = null
                val stepped = steppedDown(tier)
                if (stepped != tier) {
                    tier = stepped
                    lastDowngradeMs = nowMs
                    lastDowngradeSevere = severeEarned
                }
            }
        } else {
            // Not slow (p95 <= threshold): the slow streak
            // resets, whatever else happens.
            slowStreak = 0
            slowStreakStartMs = null
            severeStreak = 0
            severeStreakStartMs = null
            if (p95Ms < fastThresholdMs) {
                val fastSince = fastStreakStartMs ?: nowMs.also { fastStreakStartMs = it }
                val heldLongEnough = nowMs - fastSince >= FAST_HOLD_MS
                val spacedLongEnough =
                    lastUpgradeMs == null || nowMs - lastUpgradeMs!! >= UPGRADE_SPACING_MS
                if (heldLongEnough && spacedLongEnough) {
                    val upgraded = steppedUp(tier)
                    if (upgraded != tier) {
                        tier = upgraded
                        lastUpgradeMs = nowMs
                    }
                }
            } else {
                // The dead band (fast threshold <= p95 <=
                // slow threshold): not fast either, so the
                // fast streak resets too. Holding a tier
                // comfortably is a steady state, not progress
                // toward the next one.
                fastStreakStartMs = null
            }
        }
        return tier
    }

    /** Back to FULL with no streaks and no spacing debt
     *  (new run). */
    fun reset() {
        tier = QualityTier.FULL
        slowStreak = 0
        slowStreakStartMs = null
        severeStreak = 0
        severeStreakStartMs = null
        fastStreakStartMs = null
        lastUpgradeMs = null
        lastDowngradeMs = null
        lastDowngradeSevere = false
    }

    private fun steppedDown(from: QualityTier): QualityTier =
        QualityTier.entries[(from.ordinal + 1).coerceAtMost(QualityTier.entries.lastIndex)]

    private fun steppedUp(from: QualityTier): QualityTier =
        QualityTier.entries[(from.ordinal - 1).coerceAtLeast(0)]

    companion object {
        /** p95 above this (ms) counts as a slow evaluation:
         *  past the 60 fps frame budget with no headroom. */
        const val SLOW_THRESHOLD_MS = 20.0

        /** p95 below this (ms) counts as a fast evaluation:
         *  comfortably inside the frame budget, with room
         *  for the next tier's extra decoration. */
        const val FAST_THRESHOLD_MS = 11.0

        /** Consecutive slow evaluations that shed one tier. */
        const val SLOW_EVALS_TO_DOWNGRADE = 3

        /** How long p95 must stay fast before an upgrade. */
        const val FAST_HOLD_MS = 20_000L

        /** Minimum spacing between two upgrades. */
        const val UPGRADE_SPACING_MS = 20_000L

        /** v1.1.17: presentation-interval thresholds. The
         *  v1.1.16 metric (FrameMetrics total duration) is
         *  frame PRODUCTION time: it never sees a missed
         *  vsync, and sampled on the admin screen it read
         *  12.2 ms while the bubbles visibly stepped. The
         *  interval between presented frames is what the
         *  eye reads. On a 60 Hz panel a perfect interval
         *  p95 is ~16.7 ms, so the fast bar sits just above
         *  one vsync and the slow bar past it — a p95 over
         *  20 ms means regular missed vsyncs. */
        const val SLOW_INTERVAL_THRESHOLD_MS = 20.0
        const val FAST_INTERVAL_THRESHOLD_MS = 17.5

        /** v1.1.18: slow evidence must SPAN this long
         *  (first to last slow evaluation) before it sheds
         *  a tier. The caller's 10 s window evaluated every
         *  2 s means a bare count of three is one bad patch
         *  triple-counted; ten seconds of sustained slow
         *  p95 is the box telling the truth. */
        const val SLOW_SPAN_MS = 10_000L

        /** v1.1.18: severe evidence — interval p95 past
         *  this is half the 60 Hz frame rate at the 95th
         *  percentile, a box drowning rather than hitching.
         *  Sustained over [SEVERE_SPAN_MS] it sheds a tier
         *  immediately, ignoring the cooldowns, so a cheap
         *  box still drops fast. */
        const val SEVERE_INTERVAL_THRESHOLD_MS = 33.0
        const val SEVERE_SPAN_MS = 4_000L

        /** v1.1.18: after a downgrade, the next ordinary
         *  downgrade waits this long — the new tier proves
         *  itself on fresh frames before shedding again
         *  (the Shield shed full>reduced>minimal in 12 s). */
        const val DOWNGRADE_COOLDOWN_MS = 30_000L

        /** v1.1.18: after an upgrade, ordinary downgrades
         *  are graced this long — an upgrade that the next
         *  hitch cluster immediately undoes is the flap
         *  this version exists to kill. */
        const val UPGRADE_GRACE_MS = 30_000L
    }
}

/**
 * v1.1.17: presentation-interval statistics — the time
 * between consecutive presented frames, which is what
 * smoothness actually is. Fed frame timestamps (the
 * caller samples only while a song plays on the player
 * screen, so admin/idle frames cannot dilute the
 * reading the way the v1.1.16 FrameMetrics window did).
 *
 * Keeps the last [windowMs] of intervals: [p95] and
 * [max] describe the recent cadence, [jankCount] counts
 * intervals over [JANK_INTERVAL_MS] inside the window
 * (a missed vsync at 60 Hz shows up as a ~33 ms
 * interval; 25 ms separates that from clock jitter).
 * Pure and clock-free: timestamps are passed in.
 */
class FrameIntervalStats(private val windowMs: Long = 10_000L) {

    // (frame timestamp ms, interval since previous frame ms)
    private val intervals = ArrayDeque<Pair<Long, Double>>()
    private var lastFrameMs: Long? = null

    /** Record one presented frame at [frameMs] (any
     *  monotonic millisecond clock). The first frame only
     *  arms the clock; a non-increasing timestamp (clock
     *  reset, paused sampling resuming) re-arms without
     *  recording a bogus interval. */
    fun addFrame(frameMs: Long) {
        val last = lastFrameMs
        lastFrameMs = frameMs
        prune(frameMs)
        if (last == null) return
        val interval = frameMs - last
        if (interval <= 0L || interval > MAX_PLAUSIBLE_INTERVAL_MS) return
        intervals.addLast(frameMs to interval.toDouble())
    }

    private fun prune(nowMs: Long) {
        while (intervals.isNotEmpty() &&
            nowMs - intervals.first().first > windowMs
        ) {
            intervals.removeFirst()
        }
    }

    /** Intervals currently in the window. */
    fun size(): Int = intervals.size

    /** 95th-percentile interval (nearest-rank), 0.0 with
     *  no samples — "no evidence" reads as smooth. */
    fun p95(): Double {
        if (intervals.isEmpty()) return 0.0
        val sorted = intervals.map { it.second }.sorted()
        val rank = ceil(0.95 * sorted.size).toInt().coerceIn(1, sorted.size)
        return sorted[rank - 1]
    }

    /** Worst interval in the window, 0.0 with no samples. */
    fun max(): Double = intervals.maxOfOrNull { it.second } ?: 0.0

    /** Intervals over [JANK_INTERVAL_MS] in the window. */
    fun jankCount(): Int = intervals.count { it.second > JANK_INTERVAL_MS }

    fun clear() {
        intervals.clear()
        lastFrameMs = null
    }

    companion object {
        /** An interval past this is a missed vsync the eye
         *  catches as a step (60 Hz cadence is 16.7 ms). */
        const val JANK_INTERVAL_MS = 25.0

        /** Intervals past this are sampling gaps (screen
         *  change, pause), not jank — dropped, not counted. */
        const val MAX_PLAUSIBLE_INTERVAL_MS = 1_000L
    }
}
