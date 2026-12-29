package com.dannycom888.shieldkaraoke.ui

import com.dannycom888.shieldkaraoke.state.DancerKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The song-end show (v1.1.4, user 2026-12-10): act 1 plays
 * during the song's outro — the slow return, the solo
 * celebrate, then clapping only (the whole group instead,
 * on a very long outro); act 2 after the track ends is the
 * group invite (celebrate + invite when the song had no
 * outro). The v1.1.2–v1.1.3 timeline — freeze 2 s, standing
 * breathing 3 s, then a post-track celebrate / clap /
 * invite — is GONE; the phase sets are pinned here so a
 * regression cannot quietly restore the freeze or the
 * standing stage. The keeper tests are carried over from
 * v1.1.2 unchanged.
 */
class CeremonyTest {

    // ---------- outro length (act 1's premise) ----------

    @Test
    fun outroLengthIsDurationMinusLastLyricEnd() {
        assertEquals(8_000L, Ceremony.outroLengthMs(200_000L, 208_000L))
        assertEquals(24_500L, Ceremony.outroLengthMs(180_000L, 204_500L))
    }

    @Test
    fun outroLengthIsZeroWhenTheOutroCannotBeMeasured() {
        // No LRC / lyric parse empty.
        assertEquals(0L, Ceremony.outroLengthMs(null, 208_000L))
        // Duration unknown.
        assertEquals(0L, Ceremony.outroLengthMs(200_000L, -1L))
        assertEquals(0L, Ceremony.outroLengthMs(200_000L, 0L))
        // Last line ends at or past the track end.
        assertEquals(0L, Ceremony.outroLengthMs(208_000L, 208_000L))
        assertEquals(0L, Ceremony.outroLengthMs(209_000L, 208_000L))
    }

    // ---------- act 1 ordering ----------

    @Test
    fun act1RunsReturnThenCelebrateThenClapping() {
        val outro = 60_000L
        // v1.1.5: outroPhaseAt takes the celebrate clip's
        // completion report; these ordering assertions
        // model the clip completing ON SCHEDULE (done from
        // the window's end on), which is the case the
        // boundary assertions below pin. The late-clip case
        // is pinned separately
        // (longOutroGroupEntersOnlyAfterTheCelebrateClipFinishes).
        fun phaseAt(elapsed: Long, len: Long) = Ceremony.outroPhaseAt(
            elapsed, len,
            celebrateClipDone =
                elapsed >= Ceremony.RETURN_MS + Ceremony.CELEBRATE_MS,
        )
        // The return: [0, RETURN_MS) — and the melt inside
        // it stays under the segment, so the figure is
        // fully standing when the celebrate opens.
        assertEquals(Ceremony.OutroPhase.RETURN, phaseAt(0L, outro))
        assertEquals(
            Ceremony.OutroPhase.RETURN,
            phaseAt(Ceremony.RETURN_MS - 1, outro),
        )
        assertTrue(Ceremony.RETURN_FADE_MS < Ceremony.RETURN_MS)
        // The celebrate: exactly the packed clip's length.
        assertEquals(
            Ceremony.OutroPhase.CELEBRATE,
            phaseAt(Ceremony.RETURN_MS, outro),
        )
        assertEquals(
            Ceremony.OutroPhase.CELEBRATE,
            phaseAt(Ceremony.RETURN_MS + Ceremony.CELEBRATE_MS - 1, outro),
        )
        // Then clapping to the track's end — and a 60 s
        // outro is a LONG outro, so the clapping here is
        // the group's (the solo walk is pinned separately
        // below, on a mid-length outro).
        assertEquals(
            Ceremony.OutroPhase.GROUP_CLAP,
            phaseAt(Ceremony.RETURN_MS + Ceremony.CELEBRATE_MS, outro),
        )
        assertEquals(
            Ceremony.OutroPhase.GROUP_CLAP,
            phaseAt(outro - 1, outro),
        )
        // A 20 s outro: return, celebrate, then SOLO
        // clapping to the end — the group never appears.
        val mid = 20_000L
        assertEquals(Ceremony.OutroPhase.RETURN, phaseAt(0L, mid))
        assertEquals(Ceremony.OutroPhase.CELEBRATE, phaseAt(2_000L, mid))
        assertEquals(
            Ceremony.OutroPhase.SOLO_CLAP,
            phaseAt(Ceremony.RETURN_MS + Ceremony.CELEBRATE_MS, mid),
        )
        assertEquals(
            Ceremony.OutroPhase.SOLO_CLAP,
            phaseAt(mid - 1, mid),
        )
    }

    @Test
    fun act1HasNoFreezeOrStandingStage() {
        // The only phases are the return, the celebrate and
        // the two claps — there is no frozen-pose phase and
        // no standing-breathing phase anywhere in act 1,
        // and the post-track act has no group clap at all.
        assertEquals(
            listOf("NONE", "RETURN", "CELEBRATE", "SOLO_CLAP", "GROUP_CLAP"),
            Ceremony.OutroPhase.entries.map { it.name },
        )
        assertEquals(
            listOf("SOLO_CELEBRATE", "GROUP_INVITE", "DONE"),
            Ceremony.Phase.entries.map { it.name },
        )
    }

    @Test
    fun act1CompressesShortOutrosWithoutSkippingTheReturn() {
        // A 5 s outro: return 2 s, then the celebrate until
        // the track ends — the clapping never appears, and
        // the return is never skipped or frozen. (The
        // celebrate clip never completes here — the track
        // ends first — so the completion report is false
        // throughout; the window and NONE boundaries are
        // what this test pins.)
        val outro = 5_000L
        assertEquals(Ceremony.OutroPhase.RETURN, Ceremony.outroPhaseAt(0L, outro, false))
        assertEquals(Ceremony.OutroPhase.RETURN, Ceremony.outroPhaseAt(1_999L, outro, false))
        assertEquals(Ceremony.OutroPhase.CELEBRATE, Ceremony.outroPhaseAt(2_000L, outro, false))
        assertEquals(Ceremony.OutroPhase.CELEBRATE, Ceremony.outroPhaseAt(4_999L, outro, false))
        assertEquals(Ceremony.OutroPhase.NONE, Ceremony.outroPhaseAt(5_000L, outro, false))
        // An outro shorter than the return itself: the
        // return fills it, truncated by the track's end.
        assertEquals(Ceremony.OutroPhase.RETURN, Ceremony.outroPhaseAt(0L, 1_500L, false))
        assertEquals(Ceremony.OutroPhase.RETURN, Ceremony.outroPhaseAt(1_499L, 1_500L, false))
        assertEquals(Ceremony.OutroPhase.NONE, Ceremony.outroPhaseAt(1_500L, 1_500L, false))
    }

    @Test
    fun act1IsNoneOutsideTheOutro() {
        assertEquals(Ceremony.OutroPhase.NONE, Ceremony.outroPhaseAt(0L, 0L, false))
        assertEquals(Ceremony.OutroPhase.NONE, Ceremony.outroPhaseAt(-1L, 60_000L, false))
        assertEquals(Ceremony.OutroPhase.NONE, Ceremony.outroPhaseAt(60_000L, 60_000L, false))
        assertEquals(Ceremony.OutroPhase.NONE, Ceremony.outroPhaseAt(90_000L, 60_000L, false))
    }

    // ---------- the early group entry (the 12 s rule) ----------

    @Test
    fun groupClapPlannedExactlyWhenRemainingAtClapEntryExceeds12s() {
        // The clapping starts at RETURN + CELEBRATE into the
        // outro; the remaining time then is outro − 12 s of
        // show. The group comes out early iff that
        // remaining time EXCEEDS 12 s — i.e. the outro is
        // longer than 2 s + 10 s + 12 s = 24 s.
        val threshold = Ceremony.RETURN_MS + Ceremony.CELEBRATE_MS +
            Ceremony.GROUP_EARLY_ENTER_REMAINING_MS
        assertEquals(24_000L, threshold)
        assertFalse(Ceremony.groupClapPlanned(threshold))
        assertTrue(Ceremony.groupClapPlanned(threshold + 1))
        assertFalse(Ceremony.groupClapPlanned(20_000L))
        assertTrue(Ceremony.groupClapPlanned(90_000L))
    }

    @Test
    fun earlyGroupEntryMatchesThePhaseWalk() {
        // Just over the threshold: the clapping phase IS the
        // group clap, from its first millisecond to the
        // track's end. (The celebrate clip is complete at
        // the clap entry in these assertions — the v1.1.5
        // completion gate is open; the closed-gate case is
        // pinned by the 48.5 s walk below.)
        val long = 24_001L
        assertEquals(
            Ceremony.OutroPhase.GROUP_CLAP,
            Ceremony.outroPhaseAt(Ceremony.RETURN_MS + Ceremony.CELEBRATE_MS, long, true),
        )
        assertEquals(
            Ceremony.OutroPhase.GROUP_CLAP,
            Ceremony.outroPhaseAt(long - 1, long, true),
        )
        // At the threshold exactly: solo clapping only.
        val at = 24_000L
        assertEquals(
            Ceremony.OutroPhase.SOLO_CLAP,
            Ceremony.outroPhaseAt(Ceremony.RETURN_MS + Ceremony.CELEBRATE_MS, at, true),
        )
        assertEquals(
            Ceremony.OutroPhase.SOLO_CLAP,
            Ceremony.outroPhaseAt(at - 1, at, true),
        )
    }

    @Test
    fun shortOutroSequenceCelebratesOnceThenClapsOnly() {
        // The user's short-outro rule (2026-12-10): when
        // the time remaining at the clap phase's entry is
        // NOT over 12 s, Amy celebrates exactly ONCE, then
        // the clap-only loop runs to the track's end — no
        // second celebrate (she must not jump again), and
        // the group never comes out early. An 18 s outro
        // leaves 6 s at the entry: squarely this case.
        val outro = 18_000L
        // The clip completes on schedule (its end lands at
        // the window's end), so the completion report turns
        // true exactly there.
        val walked = (0L until outro step 100L).map {
            Ceremony.outroPhaseAt(
                it, outro,
                celebrateClipDone =
                    it >= Ceremony.RETURN_MS + Ceremony.CELEBRATE_MS,
            )
        }
        // The walk opens with the return and ends inside
        // the solo clap.
        assertEquals(Ceremony.OutroPhase.RETURN, walked.first())
        assertEquals(Ceremony.OutroPhase.SOLO_CLAP, walked.last())
        // The whole sequence is exactly return → celebrate
        // → solo clap: the celebrate is ONE contiguous run.
        val runs = walked.fold(mutableListOf<Ceremony.OutroPhase>()) { acc, phase ->
            if (acc.lastOrNull() != phase) acc.add(phase)
            acc
        }
        assertEquals(
            listOf(
                Ceremony.OutroPhase.RETURN,
                Ceremony.OutroPhase.CELEBRATE,
                Ceremony.OutroPhase.SOLO_CLAP,
            ),
            runs,
        )
        // The group clap never appears...
        assertFalse(walked.contains(Ceremony.OutroPhase.GROUP_CLAP))
        // ...and once the clapping starts, the celebrate
        // never comes back — no second round of jumps.
        val clapStart = walked.indexOf(Ceremony.OutroPhase.SOLO_CLAP)
        assertTrue(clapStart > 0)
        assertFalse(walked.drop(clapStart).contains(Ceremony.OutroPhase.CELEBRATE))
    }

    // ---------- v1.1.5: the celebrate completion gate ----------

    @Test
    fun longOutroGroupEntersOnlyAfterTheCelebrateClipFinishes() {
        // The user's v1.1.4 device report, on Beyond《大地》
        // exactly: a 48.5 s outro (the latch is armed —
        // 48.5 s > 24 s), Amy jumped, had NOT begun
        // clapping, and the group was already out. The
        // mechanism: the celebrate CLIP starts late (its
        // stage entry's load latency — the return melt's
        // machinery, then its own prepare / first frame /
        // fade), while v1.1.4's phase ended at the fixed
        // position boundary RETURN + CELEBRATE regardless.
        // Model a 1.5 s load latency: the clip starts 1.5 s
        // into its window and completes at
        // RETURN + 1.5 s + CELEBRATE = 13.5 s of outro.
        val outro = 48_500L
        val latency = 1_500L
        val clipDoneAt = Ceremony.RETURN_MS + latency + Ceremony.CELEBRATE_MS
        val walked = (0L until outro step 100L).map { elapsed ->
            elapsed to Ceremony.outroPhaseAt(
                elapsed, outro, celebrateClipDone = elapsed >= clipDoneAt,
            )
        }
        // The sequence is still exactly return → celebrate
        // → group clap…
        val runs = walked.fold(mutableListOf<Ceremony.OutroPhase>()) { acc, (_, phase) ->
            if (acc.lastOrNull() != phase) acc.add(phase)
            acc
        }
        assertEquals(
            listOf(
                Ceremony.OutroPhase.RETURN,
                Ceremony.OutroPhase.CELEBRATE,
                Ceremony.OutroPhase.GROUP_CLAP,
            ),
            runs,
        )
        // …but the celebrate runs its FULL window and more:
        // it cannot end before the clip does (13.5 s), so
        // its run is at least CELEBRATE_MS long — the jump
        // AND the clap section (which starts ≈5.9 s into
        // the clip) are both seen before any group phase.
        val celebrateRunMs = walked
            .filter { it.second == Ceremony.OutroPhase.CELEBRATE }
            .sumOf { 100L }
        assertTrue(celebrateRunMs >= Ceremony.CELEBRATE_MS)
        assertTrue(celebrateRunMs >= latency + Ceremony.CELEBRATE_MS - 100L)
        // The exact v1.1.4 pre-emption point: at the old
        // fixed boundary the phase is STILL the celebrate
        // while the clip is unfinished…
        assertEquals(
            Ceremony.OutroPhase.CELEBRATE,
            Ceremony.outroPhaseAt(
                Ceremony.RETURN_MS + Ceremony.CELEBRATE_MS, outro, false,
            ),
        )
        // …and the group enters the moment the clip is done.
        assertEquals(
            Ceremony.OutroPhase.GROUP_CLAP,
            Ceremony.outroPhaseAt(
                Ceremony.RETURN_MS + Ceremony.CELEBRATE_MS, outro, true,
            ),
        )
        assertEquals(
            Ceremony.OutroPhase.GROUP_CLAP,
            Ceremony.outroPhaseAt(clipDoneAt, outro, true),
        )
        // No group phase anywhere before the completion.
        assertFalse(
            walked.takeWhile { it.first < clipDoneAt }
                .any { it.second == Ceremony.OutroPhase.GROUP_CLAP },
        )
    }

    @Test
    fun celebrateHoldIsBoundedByTheOverrunBackstop() {
        // A celebrate whose completion never arrives (its
        // player failed — the session falls back on the
        // stage's own watchdog) must not hold the outro
        // hostage: past RETURN + CELEBRATE +
        // CELEBRATE_OVERRUN_MS the clap phases proceed on
        // the position clock alone.
        assertEquals(6_000L, Ceremony.CELEBRATE_OVERRUN_MS)
        val backstop = Ceremony.RETURN_MS + Ceremony.CELEBRATE_MS +
            Ceremony.CELEBRATE_OVERRUN_MS
        assertEquals(
            Ceremony.OutroPhase.CELEBRATE,
            Ceremony.outroPhaseAt(backstop - 1, 48_500L, false),
        )
        assertEquals(
            Ceremony.OutroPhase.GROUP_CLAP,
            Ceremony.outroPhaseAt(backstop, 48_500L, false),
        )
        // The short-outro side releases to the SOLO clap at
        // the same backstop (an 18 s outro still has track
        // left there: 2 + 10 + 6 = 18 s is its very end, so
        // use 20 s — 2 s of solo clap follow the release).
        assertEquals(
            Ceremony.OutroPhase.CELEBRATE,
            Ceremony.outroPhaseAt(backstop - 1, 20_000L, false),
        )
        assertEquals(
            Ceremony.OutroPhase.SOLO_CLAP,
            Ceremony.outroPhaseAt(backstop, 20_000L, false),
        )
    }

    // ---------- act 2 (post-track) ----------

    @Test
    fun postTrackAfterAnOutroShowIsTheInviteAlone() {
        assertEquals(Ceremony.GROUP_INVITE_MS, Ceremony.totalMs(outroShowRan = true))
        assertEquals(Ceremony.Phase.GROUP_INVITE, Ceremony.phaseAt(0L, true))
        assertEquals(Ceremony.Phase.GROUP_INVITE, Ceremony.phaseAt(9_999L, true))
        assertEquals(Ceremony.Phase.DONE, Ceremony.phaseAt(10_000L, true))
    }

    @Test
    fun postTrackWithoutAnOutroIsCelebrateThenInvite() {
        assertEquals(
            Ceremony.SOLO_CELEBRATE_MS + Ceremony.GROUP_INVITE_MS,
            Ceremony.totalMs(outroShowRan = false),
        )
        assertEquals(Ceremony.Phase.SOLO_CELEBRATE, Ceremony.phaseAt(0L, false))
        assertEquals(Ceremony.Phase.SOLO_CELEBRATE, Ceremony.phaseAt(9_999L, false))
        assertEquals(Ceremony.Phase.GROUP_INVITE, Ceremony.phaseAt(10_000L, false))
        assertEquals(Ceremony.Phase.GROUP_INVITE, Ceremony.phaseAt(19_999L, false))
        assertEquals(Ceremony.Phase.DONE, Ceremony.phaseAt(20_000L, false))
        // Negative elapsed (clock read before the start
        // stamp) reads as the timeline's first phase.
        assertEquals(Ceremony.Phase.SOLO_CELEBRATE, Ceremony.phaseAt(-1L, false))
        assertEquals(Ceremony.Phase.GROUP_INVITE, Ceremony.phaseAt(-1L, true))
    }

    @Test
    fun segmentLengthsMatchThePackedClips() {
        // The packed celebrate and group invite are 10 s
        // clips; the segments play them whole, once.
        assertEquals(10_000L, Ceremony.CELEBRATE_MS)
        assertEquals(10_000L, Ceremony.SOLO_CELEBRATE_MS)
        assertEquals(10_000L, Ceremony.GROUP_INVITE_MS)
        assertEquals(2_000L, Ceremony.RETURN_MS)
        assertEquals(12_000L, Ceremony.GROUP_EARLY_ENTER_REMAINING_MS)
    }

    @Test
    fun phaseProgressRunsAcrossThePostTrackTimeline() {
        assertEquals(0f, Ceremony.phaseProgress(0L, true), 0.001f)
        assertEquals(0.5f, Ceremony.phaseProgress(5_000L, true), 0.001f)
        assertEquals(0.5f, Ceremony.phaseProgress(10_000L, false), 0.001f)
        assertEquals(0.75f, Ceremony.phaseProgress(15_000L, false), 0.001f)
        assertEquals(1f, Ceremony.phaseProgress(20_000L, false), 0.001f)
        assertEquals(1f, Ceremony.phaseProgress(99_000L, true), 0.001f)
    }

    // ---------- keeper (carried over from v1.1.2) ----------

    @Test
    fun keeperResolutionIsAmyForEveryKey() {
        // v1.1.0: Amy is the only registered dancer — every
        // key, known or not, resolves to her index.
        assertEquals(0, Ceremony.keeperIndex(DancerKeys.MODERN))
        assertEquals(0, Ceremony.keeperIndex(DancerKeys.SUMO))
        assertEquals(0, Ceremony.keeperIndex(DancerKeys.ROBOT))
        DancerKeys.ALL.forEachIndexed { index, key ->
            assertEquals(index, Ceremony.keeperIndex(key))
        }
    }

    @Test
    fun keeperResolutionFallsBackToTheDefaultDancer() {
        assertEquals(0, Ceremony.keeperIndex(null))
        assertEquals(0, Ceremony.keeperIndex("girl")) // retired v1.0.11 key
        assertEquals(0, Ceremony.keeperIndex("nonsense"))
    }

    // ---------- order during ceremony (v1.1.19) ----------

    @Test
    fun orderDuringCeremonyDefersUntilAct2Completes() {
        // The queue reads idle during the ceremony, so an
        // order used to start at once and clear the
        // ceremony — the group invite never appeared.
        assertTrue(Ceremony.deferOrderStart(ceremonyRunning = true))
        assertFalse(Ceremony.deferOrderStart(ceremonyRunning = false))
    }
}
