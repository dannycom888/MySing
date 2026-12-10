package com.dannycom888.shieldkaraoke.ui

import com.dannycom888.shieldkaraoke.state.DancerKeys
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The handover ceremony timeline. v1.1.0: the frame-era
 * segments (row clap / group invite gesture / exit dissolve /
 * keeper solo invite) are retired with the frames — the
 * ceremony is ONE segment, the group invite VIDEO played
 * whole under the next-song card, and these tests pin that
 * single-segment timeline, the keeper resolution (Amy is the
 * only registered dancer now, so every key resolves to her)
 * and the interruption rule — all pure functions of elapsed
 * time / queue state.
 */
class CeremonyTest {

    @Test
    fun totalIsTheGroupInviteClipLength() {
        assertEquals(Ceremony.GROUP_INVITE_MS, Ceremony.TOTAL_MS)
        // The clip's own length: 10 s, played whole.
        assertEquals(10_000L, Ceremony.TOTAL_MS)
        assertEquals(10_000L, Ceremony.GROUP_INVITE_MS)
    }

    @Test
    fun phasesAtSegmentBoundaries() {
        assertEquals(Ceremony.Phase.GROUP_INVITE, Ceremony.phaseAt(0L))
        assertEquals(Ceremony.Phase.GROUP_INVITE, Ceremony.phaseAt(9_999L))
        assertEquals(Ceremony.Phase.DONE, Ceremony.phaseAt(10_000L))
        assertEquals(Ceremony.Phase.DONE, Ceremony.phaseAt(60_000L))
    }

    @Test
    fun negativeElapsedReadsAsTheInvite() {
        assertEquals(Ceremony.Phase.GROUP_INVITE, Ceremony.phaseAt(-500L))
    }

    @Test
    fun phaseProgressRunsAcrossTheClip() {
        assertEquals(0f, Ceremony.phaseProgress(0L), 0.001f)
        assertEquals(0.5f, Ceremony.phaseProgress(5_000L), 0.001f)
        assertEquals(1f, Ceremony.phaseProgress(10_000L), 0.001f)
        assertEquals(1f, Ceremony.phaseProgress(60_000L), 0.001f)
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

    @Test
    fun boundaryRuleKeepsACeremonyWhoseLockHolds() {
        assertEquals(
            Ceremony.BoundaryAction.CONTINUE,
            Ceremony.boundaryAction(lockedStillCurrent = true, hasCurrent = true),
        )
        assertEquals(
            Ceremony.BoundaryAction.CONTINUE,
            Ceremony.boundaryAction(lockedStillCurrent = true, hasCurrent = false),
        )
    }

    @Test
    fun boundaryRuleRestartsOnTheNewHeadWhenTheLockIsGone() {
        assertEquals(
            Ceremony.BoundaryAction.START_CURRENT,
            Ceremony.boundaryAction(lockedStillCurrent = false, hasCurrent = true),
        )
    }

    @Test
    fun boundaryRuleEndsToIdleWhenTheQueueDrained() {
        assertEquals(
            Ceremony.BoundaryAction.END_TO_IDLE,
            Ceremony.boundaryAction(lockedStillCurrent = false, hasCurrent = false),
        )
    }
}
