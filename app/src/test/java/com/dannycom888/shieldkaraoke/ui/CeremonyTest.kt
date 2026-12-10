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
        // The return: [0, RETURN_MS) — and the melt inside
        // it stays under the segment, so the figure is
        // fully standing when the celebrate opens.
        assertEquals(Ceremony.OutroPhase.RETURN, Ceremony.outroPhaseAt(0L, outro))
        assertEquals(
            Ceremony.OutroPhase.RETURN,
            Ceremony.outroPhaseAt(Ceremony.RETURN_MS - 1, outro),
        )
        assertTrue(Ceremony.RETURN_FADE_MS < Ceremony.RETURN_MS)
        // The celebrate: exactly the packed clip's length.
        assertEquals(
            Ceremony.OutroPhase.CELEBRATE,
            Ceremony.outroPhaseAt(Ceremony.RETURN_MS, outro),
        )
        assertEquals(
            Ceremony.OutroPhase.CELEBRATE,
            Ceremony.outroPhaseAt(Ceremony.RETURN_MS + Ceremony.CELEBRATE_MS - 1, outro),
        )
        // Then clapping to the track's end — and a 60 s
        // outro is a LONG outro, so the clapping here is
        // the group's (the solo walk is pinned separately
        // below, on a mid-length outro).
        assertEquals(
            Ceremony.OutroPhase.GROUP_CLAP,
            Ceremony.outroPhaseAt(Ceremony.RETURN_MS + Ceremony.CELEBRATE_MS, outro),
        )
        assertEquals(
            Ceremony.OutroPhase.GROUP_CLAP,
            Ceremony.outroPhaseAt(outro - 1, outro),
        )
        // A 20 s outro: return, celebrate, then SOLO
        // clapping to the end — the group never appears.
        val mid = 20_000L
        assertEquals(Ceremony.OutroPhase.RETURN, Ceremony.outroPhaseAt(0L, mid))
        assertEquals(Ceremony.OutroPhase.CELEBRATE, Ceremony.outroPhaseAt(2_000L, mid))
        assertEquals(
            Ceremony.OutroPhase.SOLO_CLAP,
            Ceremony.outroPhaseAt(Ceremony.RETURN_MS + Ceremony.CELEBRATE_MS, mid),
        )
        assertEquals(
            Ceremony.OutroPhase.SOLO_CLAP,
            Ceremony.outroPhaseAt(mid - 1, mid),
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
        // the return is never skipped or frozen.
        val outro = 5_000L
        assertEquals(Ceremony.OutroPhase.RETURN, Ceremony.outroPhaseAt(0L, outro))
        assertEquals(Ceremony.OutroPhase.RETURN, Ceremony.outroPhaseAt(1_999L, outro))
        assertEquals(Ceremony.OutroPhase.CELEBRATE, Ceremony.outroPhaseAt(2_000L, outro))
        assertEquals(Ceremony.OutroPhase.CELEBRATE, Ceremony.outroPhaseAt(4_999L, outro))
        assertEquals(Ceremony.OutroPhase.NONE, Ceremony.outroPhaseAt(5_000L, outro))
        // An outro shorter than the return itself: the
        // return fills it, truncated by the track's end.
        assertEquals(Ceremony.OutroPhase.RETURN, Ceremony.outroPhaseAt(0L, 1_500L))
        assertEquals(Ceremony.OutroPhase.RETURN, Ceremony.outroPhaseAt(1_499L, 1_500L))
        assertEquals(Ceremony.OutroPhase.NONE, Ceremony.outroPhaseAt(1_500L, 1_500L))
    }

    @Test
    fun act1IsNoneOutsideTheOutro() {
        assertEquals(Ceremony.OutroPhase.NONE, Ceremony.outroPhaseAt(0L, 0L))
        assertEquals(Ceremony.OutroPhase.NONE, Ceremony.outroPhaseAt(-1L, 60_000L))
        assertEquals(Ceremony.OutroPhase.NONE, Ceremony.outroPhaseAt(60_000L, 60_000L))
        assertEquals(Ceremony.OutroPhase.NONE, Ceremony.outroPhaseAt(90_000L, 60_000L))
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
        // track's end.
        val long = 24_001L
        assertEquals(
            Ceremony.OutroPhase.GROUP_CLAP,
            Ceremony.outroPhaseAt(Ceremony.RETURN_MS + Ceremony.CELEBRATE_MS, long),
        )
        assertEquals(
            Ceremony.OutroPhase.GROUP_CLAP,
            Ceremony.outroPhaseAt(long - 1, long),
        )
        // At the threshold exactly: solo clapping only.
        val at = 24_000L
        assertEquals(
            Ceremony.OutroPhase.SOLO_CLAP,
            Ceremony.outroPhaseAt(Ceremony.RETURN_MS + Ceremony.CELEBRATE_MS, at),
        )
        assertEquals(
            Ceremony.OutroPhase.SOLO_CLAP,
            Ceremony.outroPhaseAt(at - 1, at),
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
        val walked = (0L until outro step 100L).map {
            Ceremony.outroPhaseAt(it, outro)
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
}
