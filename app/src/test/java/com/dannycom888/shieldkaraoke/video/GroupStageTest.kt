package com.dannycom888.shieldkaraoke.video

import com.dannycom888.shieldkaraoke.ui.ControlGlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The group scenes' raised floor (v1.1.4): the raise is
 * DERIVED from the player layout, not estimated — the
 * stage's bottom edge is the control bar's top edge, the
 * buttons' halo overshoots 14 dp above it (ControlGlow's
 * outermost layer), and the figures' feet sit at 99.4 % of
 * the group clips' frame height, so the raise is
 * halo + 6 dp gap − the feet's own inset inside the box.
 * These tests pin the derivation's inputs and arithmetic
 * so the recurring "feet over the buttons" bug cannot
 * come back by someone re-tuning a fraction by feel (the
 * v1.1.2 law — 1.5 % of screen height, ≈6 dp — put the
 * feet INSIDE the halo: that was the bug).
 */
class GroupStageTest {

    @Test
    fun `the group clips keep their pixel aspect`() {
        assertEquals(1216f / 640f, GroupStage.CLIP_ASPECT, 1e-6f)
    }

    @Test
    fun `the glow reach is ControlGlow's outermost layer`() {
        // The derivation's halo term must BE the glow's
        // reach — if ControlGlow's layers ever change, this
        // fails and the floor is re-derived, not guessed.
        assertEquals(
            ControlGlow.REACH_DP.toFloat(),
            GroupStage.BUTTON_GLOW_REACH_DP,
            0.0001f,
        )
        assertEquals(14f, GroupStage.BUTTON_GLOW_REACH_DP, 0.0001f)
    }

    @Test
    fun `the feet fraction matches the measured clips`() {
        // Measured on the packed clips (v1.1.4): feet rows
        // at 99.1–99.4 % of frame height; the raise uses
        // the LOWEST foot (0.994) so every figure clears.
        assertEquals(0.994f, GroupStage.FEET_LOWEST_FRACTION, 0.0001f)
    }

    @Test
    fun `the floor raise matches the derivation at real widths`() {
        // Note10+ landscape: screen 914 dp wide, queue
        // reserve 186 dp → group box 728 dp wide, 383 dp
        // tall; raise = 14 + 6 − 0.006 × 383 ≈ 17.7 dp.
        assertEquals(17.70f, GroupStage.floorRaiseDp(728f), 0.05f)
        // 1080p TV at density 1.0: screen 1920, reserve
        // 396.8 → group box 1523 dp wide, 802 dp tall;
        // raise = 20 − 0.006 × 802 ≈ 15.2 dp.
        assertEquals(15.19f, GroupStage.floorRaiseDp(1523.2f), 0.05f)
    }

    @Test
    fun `the feet clear the glow by exactly the gap`() {
        // The identity the derivation promises: raise +
        // feet inset = halo reach + visible gap, at any
        // width (while the raise is positive).
        for (w in listOf(300f, 500f, 728f, 1000f, 1523.2f, 2000f)) {
            val boxH = w / GroupStage.CLIP_ASPECT
            val clearance = GroupStage.floorRaiseDp(w) +
                (1f - GroupStage.FEET_LOWEST_FRACTION) * boxH
            assertEquals(
                GroupStage.BUTTON_GLOW_REACH_DP + GroupStage.FEET_GAP_DP,
                clearance,
                0.01f,
            )
        }
        assertEquals(6f, GroupStage.FEET_GAP_DP, 0.0001f)
    }

    @Test
    fun `the floor raise never goes negative`() {
        // An absurdly wide box would put the feet inset
        // past halo + gap on its own; the raise floors at 0.
        assertEquals(0f, GroupStage.floorRaiseDp(10_000f), 0.0001f)
        assertTrue(GroupStage.floorRaiseDp(0f) >= 0f)
    }
}
