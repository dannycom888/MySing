package com.dannycom888.shieldkaraoke.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Adaptive quality tiers (v1.1.16): the stage self-
 * calibrates from measured frame time — no device-model
 * table. Downgrades need sustained slow evidence
 * (v1.1.18 span + cooldown; severe p95 sheds fast),
 * upgrades are patient (20 s of fast p95, spaced 20 s
 * apart), and the tiers degrade
 * decorations only. Evaluations arrive about every 2 s;
 * the timelines below use that cadence.
 */
class QualityTierTest {

    // ---- FrameTimeStats ------------------------------------

    @Test
    fun p95OfEmptyWindowIsZero() {
        val stats = FrameTimeStats()
        assertEquals(0, stats.size())
        assertEquals(0.0, stats.p95(), 0.0)
    }

    @Test
    fun p95OfKnownSamples() {
        val stats = FrameTimeStats()
        for (ms in 1..20) stats.add(ms.toDouble())
        assertEquals(20, stats.size())
        // Nearest rank: ceil(0.95 * 20) = 19th smallest.
        assertEquals(19.0, stats.p95(), 0.0)

        val hundred = FrameTimeStats()
        for (ms in 1..100) hundred.add(ms.toDouble())
        assertEquals(95.0, hundred.p95(), 0.0)

        val single = FrameTimeStats()
        single.add(7.5)
        assertEquals(7.5, single.p95(), 0.0)
    }

    @Test
    fun p95IgnoresInsertionOrder() {
        val stats = FrameTimeStats()
        for (ms in 20 downTo 1) stats.add(ms.toDouble())
        assertEquals(19.0, stats.p95(), 0.0)
    }

    @Test
    fun windowSlidesAndClearEmpties() {
        val stats = FrameTimeStats(maxSamples = 3)
        stats.add(10.0)
        stats.add(20.0)
        stats.add(30.0)
        stats.add(40.0)
        // The oldest sample aged out: the window is 20/30/40.
        assertEquals(3, stats.size())
        assertEquals(40.0, stats.p95(), 0.0)
        stats.clear()
        assertEquals(0, stats.size())
        assertEquals(0.0, stats.p95(), 0.0)
    }

    // ---- Tier parameters -----------------------------------

    @Test
    fun tierParamsPerTier() {
        val full = tierParams(QualityTier.FULL)
        assertEquals(20, full.bubbleCountFull)
        assertEquals(14, full.bubbleCountCompact)
        assertEquals(108, full.starCountFull)
        assertEquals(72, full.starCountCompact)
        assertEquals(33L, full.starFrameIntervalMs)
        assertEquals(true, full.beamsEnabled)
        assertEquals(1.0f, full.glRenderScale, 0.0f)
        assertEquals(true, full.reflectionEnabled)

        val reduced = tierParams(QualityTier.REDUCED)
        assertEquals(10, reduced.bubbleCountFull)
        assertEquals(7, reduced.bubbleCountCompact)
        assertEquals(54, reduced.starCountFull)
        assertEquals(36, reduced.starCountCompact)
        assertEquals(66L, reduced.starFrameIntervalMs)
        assertEquals(true, reduced.beamsEnabled)
        assertEquals(0.75f, reduced.glRenderScale, 0.0f)
        assertEquals(true, reduced.reflectionEnabled)

        val minimal = tierParams(QualityTier.MINIMAL)
        assertEquals(0, minimal.bubbleCountFull)
        assertEquals(0, minimal.bubbleCountCompact)
        assertEquals(0, minimal.starCountFull)
        assertEquals(0, minimal.starCountCompact)
        assertEquals(0L, minimal.starFrameIntervalMs)
        assertEquals(false, minimal.beamsEnabled)
        assertEquals(0.5f, minimal.glRenderScale, 0.0f)
        assertEquals(false, minimal.reflectionEnabled)
    }

    // ---- Downgrades (v1.1.18: sustained evidence) ----------
    //
    // The caller's window is 10 s evaluated every 2 s, so a
    // bare count of three slow evaluations is one bad patch
    // triple-counted. An ordinary downgrade needs slow
    // evaluations SPANNING 10 s; the next waits out a 30 s
    // cooldown. Severe evidence (p95 > 33 ms, half frame
    // rate) sheds over a 4 s span and ignores cooldowns —
    // a cheap box drowning still drops fast.

    /** Slow evaluations every 2 s from [fromMs] to [toMs]. */
    private fun TierController.slowRun(
        p95: Double,
        fromMs: Long,
        toMs: Long,
    ): QualityTier {
        var t = fromMs
        var result = tier
        while (t <= toMs) {
            result = evaluate(p95, t)
            t += 2_000L
        }
        return result
    }

    @Test
    fun downgradeNeedsSustainedSlowSpan() {
        val c = TierController()
        assertEquals(QualityTier.FULL, c.tier)
        // Three slow evaluations spanning only 4 s — the
        // v1.1.17 rule shed here; a hitch cluster must not.
        assertEquals(QualityTier.FULL, c.slowRun(25.0, 0L, 8_000L))
        // Sustained to a 10 s span: the box is telling the
        // truth, shed one tier.
        assertEquals(QualityTier.REDUCED, c.evaluate(25.0, 10_000L))
        assertEquals(false, c.lastDowngradeSevere)
    }

    @Test
    fun downgradeCooldownSpacesOrdinarySheds() {
        val c = TierController()
        assertEquals(QualityTier.REDUCED, c.slowRun(25.0, 0L, 10_000L))
        // Still slow: span is re-earned by 22 s, but the
        // 30 s cooldown holds the second shed back…
        assertEquals(QualityTier.REDUCED, c.slowRun(25.0, 12_000L, 38_000L))
        // …until 40 s (30 s after the first shed).
        assertEquals(QualityTier.MINIMAL, c.evaluate(25.0, 40_000L))
    }

    @Test
    fun severeEvidenceShedsFastAndBypassesCooldown() {
        val c = TierController()
        // Half-frame-rate p95: 4 s span sheds, no 10 s wait.
        assertEquals(QualityTier.FULL, c.slowRun(40.0, 0L, 2_000L))
        assertEquals(QualityTier.REDUCED, c.evaluate(40.0, 4_000L))
        assertEquals(true, c.lastDowngradeSevere)
        // And the next severe shed ignores the cooldown —
        // a drowning cheap box reaches MINIMAL in ~10 s.
        assertEquals(QualityTier.REDUCED, c.slowRun(40.0, 6_000L, 8_000L))
        assertEquals(QualityTier.MINIMAL, c.evaluate(40.0, 10_000L))
    }

    @Test
    fun downgradeClampsAtMinimal() {
        val c = TierController()
        c.slowRun(40.0, 0L, 4_000L)
        c.slowRun(40.0, 6_000L, 10_000L)
        assertEquals(QualityTier.MINIMAL, c.tier)
        assertEquals(QualityTier.MINIMAL, c.slowRun(40.0, 12_000L, 30_000L))
    }

    @Test
    fun slowStreakResetsOnNonSlowEvaluation() {
        val c = TierController()
        assertEquals(QualityTier.FULL, c.evaluate(25.0, 0L))
        // Dead band: not slow, so the streak (and its span
        // clock) starts over.
        assertEquals(QualityTier.FULL, c.evaluate(15.0, 2_000L))
        assertEquals(QualityTier.FULL, c.slowRun(25.0, 4_000L, 12_000L))
        assertEquals(QualityTier.REDUCED, c.evaluate(25.0, 14_000L))
    }

    @Test
    fun slowThresholdIsStrict() {
        val c = TierController()
        // p95 of exactly 20 ms is not slow: it resets the
        // streak rather than growing it.
        assertEquals(QualityTier.FULL, c.evaluate(25.0, 0L))
        assertEquals(QualityTier.FULL, c.evaluate(20.0, 2_000L))
        assertEquals(QualityTier.FULL, c.slowRun(25.0, 4_000L, 12_000L))
        assertEquals(QualityTier.REDUCED, c.evaluate(25.0, 14_000L))
    }

    @Test
    fun hitchClustersNeverOscillate() {
        // The Shield replay (2026-12-26): slow patches from
        // song/clip transitions alternating with healthy
        // 60 Hz cadence. Through v1.1.17 this walked
        // full>reduced>minimal>reduced>full in 48 s; the
        // tier must now simply hold FULL.
        val c = TierController()
        var t = 0L
        repeat(6) {
            // 8 s slow patch (span short of the 10 s bar)…
            assertEquals(QualityTier.FULL, c.slowRun(25.0, t, t + 8_000L))
            // …then healthy cadence resets the streak.
            assertEquals(QualityTier.FULL, c.evaluate(16.7, t + 10_000L))
            assertEquals(QualityTier.FULL, c.evaluate(16.7, t + 20_000L))
            t += 22_000L
        }
        assertEquals(QualityTier.FULL, c.tier)
    }

    @Test
    fun upgradeGraceBlocksImmediateReShed() {
        val c = TierController()
        // Severe shed, then a fast hold earns the upgrade
        // back at t=26 s.
        c.slowRun(40.0, 0L, 4_000L)
        assertEquals(QualityTier.REDUCED, c.tier)
        c.evaluate(5.0, 6_000L)
        assertEquals(QualityTier.FULL, c.evaluate(5.0, 26_000L))
        // Slow again from 28 s: span re-earned by 38 s, but
        // the 30 s post-upgrade grace holds the shed…
        assertEquals(QualityTier.FULL, c.slowRun(25.0, 28_000L, 54_000L))
        // …until the grace expires at 56 s.
        assertEquals(QualityTier.REDUCED, c.evaluate(25.0, 56_000L))
    }

    // ---- Upgrades ------------------------------------------

    @Test
    fun upgradeNeedsTwentySecondsFast() {
        val c = TierController()
        c.slowRun(40.0, 0L, 4_000L)
        assertEquals(QualityTier.REDUCED, c.tier)
        // Fast from t=6 s: 19,999 ms held is not enough…
        assertEquals(QualityTier.REDUCED, c.evaluate(5.0, 6_000L))
        assertEquals(QualityTier.REDUCED, c.evaluate(5.0, 25_999L))
        // …20,000 ms held is.
        assertEquals(QualityTier.FULL, c.evaluate(5.0, 26_000L))
    }

    @Test
    fun upgradeClampsAtFull() {
        val c = TierController()
        assertEquals(QualityTier.FULL, c.evaluate(5.0, 0L))
        assertEquals(QualityTier.FULL, c.evaluate(5.0, 30_000L))
        assertEquals(QualityTier.FULL, c.evaluate(5.0, 60_000L))
        assertEquals(QualityTier.FULL, c.tier)
    }

    @Test
    fun upgradesAreSpacedTwentySecondsApart() {
        val c = TierController()
        c.slowRun(40.0, 0L, 4_000L)
        c.slowRun(40.0, 6_000L, 10_000L)
        assertEquals(QualityTier.MINIMAL, c.tier)
        // Fast from t=12 s: first upgrade at t=32 s.
        assertEquals(QualityTier.MINIMAL, c.evaluate(5.0, 12_000L))
        assertEquals(QualityTier.REDUCED, c.evaluate(5.0, 32_000L))
        // Still fast, but only 10 s since the upgrade: the
        // spacing rule holds the second step back.
        assertEquals(QualityTier.REDUCED, c.evaluate(5.0, 42_000L))
        // 20 s since the upgrade, fast throughout: step up.
        assertEquals(QualityTier.FULL, c.evaluate(5.0, 52_000L))
    }

    @Test
    fun fastStreakResetsOnNonFastEvaluation() {
        val c = TierController()
        c.slowRun(40.0, 0L, 4_000L)
        assertEquals(QualityTier.REDUCED, c.tier)
        assertEquals(QualityTier.REDUCED, c.evaluate(5.0, 6_000L))
        assertEquals(QualityTier.REDUCED, c.evaluate(5.0, 20_000L))
        // Exactly 11 ms is not fast: the streak resets and
        // the 20 s must be earned again from scratch.
        assertEquals(QualityTier.REDUCED, c.evaluate(11.0, 22_000L))
        assertEquals(QualityTier.REDUCED, c.evaluate(5.0, 24_000L))
        assertEquals(QualityTier.REDUCED, c.evaluate(5.0, 43_999L))
        assertEquals(QualityTier.FULL, c.evaluate(5.0, 44_000L))
    }

    @Test
    fun deadBandChangesNothing() {
        val c = TierController()
        c.slowRun(40.0, 0L, 4_000L)
        assertEquals(QualityTier.REDUCED, c.tier)
        // A p95 between the thresholds holds the tier
        // indefinitely: no downgrade, no upgrade progress.
        assertEquals(QualityTier.REDUCED, c.evaluate(15.0, 6_000L))
        assertEquals(QualityTier.REDUCED, c.evaluate(15.0, 60_000L))
        assertEquals(QualityTier.REDUCED, c.evaluate(15.0, 120_000L))
    }

    // ---- Reset ---------------------------------------------

    @Test
    fun resetRestoresFullAndClearsStreaks() {
        val c = TierController()
        c.slowRun(40.0, 0L, 4_000L)
        assertEquals(QualityTier.REDUCED, c.tier)
        c.evaluate(25.0, 6_000L) // one slow banked
        c.reset()
        assertEquals(QualityTier.FULL, c.tier)
        // The banked slow evaluation was forgotten: the
        // span must be earned from scratch after reset.
        assertEquals(QualityTier.FULL, c.slowRun(25.0, 8_000L, 16_000L))
        assertEquals(QualityTier.REDUCED, c.evaluate(25.0, 18_000L))
    }

    // ---- Presentation intervals (v1.1.17) ------------------

    @Test
    fun intervalStatsPerfectCadence() {
        val stats = FrameIntervalStats()
        var t = 0L
        repeat(120) { stats.addFrame(t); t += 17L }
        assertEquals(119, stats.size())
        assertEquals(17.0, stats.p95(), 0.0)
        assertEquals(17.0, stats.max(), 0.0)
        assertEquals(0, stats.jankCount())
    }

    @Test
    fun intervalStatsCountsMissedVsyncsAsJank() {
        val stats = FrameIntervalStats()
        var t = 0L
        repeat(100) { stats.addFrame(t); t += 17L }
        t -= 17L
        repeat(5) { t += 34L; stats.addFrame(t) }
        assertEquals(34.0, stats.max(), 0.0)
        assertEquals(5, stats.jankCount())
    }

    @Test
    fun intervalStatsDropsBogusIntervalsAndPrunes() {
        val stats = FrameIntervalStats(windowMs = 1_000L)
        stats.addFrame(0L)
        stats.addFrame(17L)
        stats.addFrame(17L) // non-increasing: re-arm only
        stats.addFrame(5_000L) // >1 s gap: dropped, prunes old
        assertEquals(0, stats.size())
        stats.addFrame(5_017L)
        assertEquals(1, stats.size())
        assertEquals(17.0, stats.p95(), 0.0)
    }

    @Test
    fun intervalThresholdsHoldFullAtSixtyHertz() {
        // A perfect 60 Hz interval p95 (~16.7 ms) is FAST
        // under the interval thresholds — recovery is
        // reachable during playback, unlike the v1.1.16
        // production-time trap.
        val c = TierController()
        fun evalInterval(p95: Double, now: Long) = c.evaluate(
            p95, now,
            slowThresholdMs = TierController.SLOW_INTERVAL_THRESHOLD_MS,
            fastThresholdMs = TierController.FAST_INTERVAL_THRESHOLD_MS,
        )
        var t = 0L
        while (t <= 10_000L) {
            evalInterval(25.0, t)
            t += 2_000L
        }
        assertEquals(QualityTier.REDUCED, c.tier)
        assertEquals(QualityTier.REDUCED, evalInterval(16.7, 12_000L))
        assertEquals(QualityTier.FULL, evalInterval(16.7, 32_000L))
        // And a p95 of 18 ms (dead band) neither sheds nor
        // climbs.
        assertEquals(QualityTier.FULL, evalInterval(18.0, 34_000L))
        assertEquals(QualityTier.FULL, evalInterval(18.0, 66_000L))
    }
}
