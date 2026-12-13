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
 *
 * group6: the six-figure masters (1232×704) carry an
 * empty green band below the shoes. The pack crops that
 * band so the shipped clips are 1232×660 with the feet
 * at 656/660 = 99.39 % and the derivation above stands
 * unchanged; only the aspect pin moved. Re-measured
 * 2026-12-13 on the FINAL masters: the clap loop's
 * lowest shoe row is 655 (0-based — the prep's 645 was
 * measured on an earlier clap file; its 1232×650 crop
 * would have cut the boot soles), the invite's is 643
 * (its pack pads 12 px on top so both clips' feet land
 * on the identical 656/660 row, verified packed).
 */
class GroupStageTest {

    @Test
    fun `the group clips keep their pixel aspect`() {
        // The group6 pack: 1232×704 masters cropped to
        // 1232×660 (see the class doc).
        assertEquals(1232f / 660f, GroupStage.CLIP_ASPECT, 1e-6f)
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
        // The group6 pack measures 656/660 = 99.39 % —
        // inside the same band, so the pin stands.
        assertEquals(0.994f, GroupStage.FEET_LOWEST_FRACTION, 0.0001f)
    }

    @Test
    fun `the floor raise matches the derivation at real widths`() {
        // Note10+ landscape: screen 914 dp wide, queue
        // reserve 186 dp → group box 728 dp wide, 390 dp
        // tall at the group6 aspect; raise = 14 + 6 −
        // 0.006 × 390 ≈ 17.7 dp.
        assertEquals(17.66f, GroupStage.floorRaiseDp(728f), 0.05f)
        // 1080p TV at density 1.0: screen 1920, reserve
        // 396.8 → group box 1523 dp wide, 816 dp tall;
        // raise = 20 − 0.006 × 816 ≈ 15.1 dp.
        assertEquals(15.10f, GroupStage.floorRaiseDp(1523.2f), 0.05f)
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

    // --- v1.1.8: the raise is delivered by the renderer's
    // viewport (the Compose offset of v1.1.4–v1.1.7 never
    // moved the picture on the device — measured on the
    // user's Note10+: feet at image rows 644–645 px with
    // the stage's bottom edge at 648 px, i.e. the rendered
    // box bottom sat at ≈647 px and the ≈17.7 dp raise
    // arrived as ≈0). These pin the viewport arithmetic
    // that replaced it.

    @Test
    fun `the viewport lifts the frame by the raise and keeps the aspect`() {
        // The Note10+ at the density the app sees (1.5):
        // group box 728 dp wide -> surface 1092 px wide; the
        // caller makes the box taller by the raise, so the
        // surface is (390 + 17.66) dp = 611 px tall; the
        // raise is 17.66 dp = 26 px (truncated at the call
        // site).
        val v = GroupStage.viewport(1092, 611, 26)
        assertEquals(26, v.y)
        assertEquals(0, v.x)
        assertEquals(1092, v.width)
        assertEquals(585, v.height) // 1092 / (1232/660) = 585.0 -> 585
        assertEquals(
            GroupStage.CLIP_ASPECT,
            v.width.toFloat() / v.height.toFloat(),
            0.01f,
        )
        // The feet line above the surface's bottom edge:
        // raise + the feet's own inset inside the frame —
        // at this density it must clear the 14 dp halo by
        // the derived 6 dp gap (20 dp = 30 px, ±1 px of
        // rounding at the call site and here).
        val feetAboveBottom = v.y +
            (1f - GroupStage.FEET_LOWEST_FRACTION) * v.height
        val promised = (GroupStage.BUTTON_GLOW_REACH_DP +
            GroupStage.FEET_GAP_DP) * 1.5f
        assertTrue(
            "feet at $feetAboveBottom px, promised ≈$promised px",
            feetAboveBottom >= promised - 1f,
        )
    }

    @Test
    fun `the viewport letterboxes when the surface is too short`() {
        // Height left above the raise cannot hold the full
        // width at the clips' aspect: shrink to the height,
        // centre horizontally, keep the aspect exact.
        val v = GroupStage.viewport(1000, 400, 20)
        assertEquals(20, v.y)
        assertEquals(380, v.height)
        assertEquals(709, v.width) // 380 × (1232/660) = 709.3 -> 709
        assertEquals(145, v.x) // (1000 − 709) / 2
        assertEquals(
            GroupStage.CLIP_ASPECT,
            v.width.toFloat() / v.height.toFloat(),
            0.01f,
        )
    }

    @Test
    fun `degenerate surfaces get an empty viewport`() {
        assertEquals(0, GroupStage.viewport(0, 600, 27).height)
        assertEquals(0, GroupStage.viewport(1000, 0, 27).height)
        assertEquals(0, GroupStage.viewport(1000, 600, -5).y)
    }
}
