package com.dannycom888.shieldkaraoke.ui

import com.dannycom888.shieldkaraoke.state.DancerKeys
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The song-end ceremony timeline (v1.1.2): EVERY fully
 * finished song — ordered or filler, with or without a
 * next song — gets the same three segments back to back:
 * Amy's solo celebrate (in place, applause), the group
 * clap (applause again at its opening), the group invite.
 * These tests pin the segment lengths and boundaries, the
 * whole-ceremony progress, and the keeper resolution (Amy
 * is the only registered dancer, so every key resolves to
 * her) — all pure functions of elapsed time.
 */
class CeremonyTest {

    @Test
    fun segmentsAreTheThreeClipsBackToBack() {
        // Each segment is its clip's own length: 10 s, played whole.
        assertEquals(10_000L, Ceremony.SOLO_CELEBRATE_MS)
        assertEquals(10_000L, Ceremony.GROUP_CLAP_MS)
        assertEquals(10_000L, Ceremony.GROUP_INVITE_MS)
        assertEquals(
            Ceremony.SOLO_CELEBRATE_MS + Ceremony.GROUP_CLAP_MS +
                Ceremony.GROUP_INVITE_MS,
            Ceremony.TOTAL_MS,
        )
        assertEquals(30_000L, Ceremony.TOTAL_MS)
    }

    @Test
    fun phasesAtSegmentBoundaries() {
        assertEquals(Ceremony.Phase.SOLO_CELEBRATE, Ceremony.phaseAt(0L))
        assertEquals(Ceremony.Phase.SOLO_CELEBRATE, Ceremony.phaseAt(9_999L))
        assertEquals(Ceremony.Phase.GROUP_CLAP, Ceremony.phaseAt(10_000L))
        assertEquals(Ceremony.Phase.GROUP_CLAP, Ceremony.phaseAt(19_999L))
        assertEquals(Ceremony.Phase.GROUP_INVITE, Ceremony.phaseAt(20_000L))
        assertEquals(Ceremony.Phase.GROUP_INVITE, Ceremony.phaseAt(29_999L))
        assertEquals(Ceremony.Phase.DONE, Ceremony.phaseAt(30_000L))
        assertEquals(Ceremony.Phase.DONE, Ceremony.phaseAt(90_000L))
    }

    @Test
    fun negativeElapsedReadsAsTheCelebrate() {
        assertEquals(Ceremony.Phase.SOLO_CELEBRATE, Ceremony.phaseAt(-500L))
    }

    @Test
    fun phaseProgressRunsAcrossTheWholeCeremony() {
        assertEquals(0f, Ceremony.phaseProgress(0L), 0.001f)
        assertEquals(0.5f, Ceremony.phaseProgress(15_000L), 0.001f)
        assertEquals(1f, Ceremony.phaseProgress(30_000L), 0.001f)
        assertEquals(1f, Ceremony.phaseProgress(90_000L), 0.001f)
    }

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
