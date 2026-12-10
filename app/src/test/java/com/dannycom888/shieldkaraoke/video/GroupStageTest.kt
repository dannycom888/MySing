package com.dannycom888.shieldkaraoke.video

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The group scenes' stage law (see [GroupStage]): the
 * five-figure row's aspect and its floor raise. v1.1.2
 * re-anchored the raise to the control bar — the stage's
 * bottom edge IS the bar's top edge in the player layout,
 * and the shipped clips' feet stand on the frames' bottom
 * edge, so the raise is only the small gap the user asked
 * for ("脚刚好在按扭上一点"): 1.5% of the screen height
 * the call sites pass in (≈6 dp on the Note10+ landscape,
 * ≈8 dp on a 1080p TV) — NOT the v1.1.0 mockup law's 0.15,
 * which double-counted the bar and floated the row.
 */
class GroupStageTest {

    @Test
    fun `the group clips keep their pixel aspect`() {
        assertEquals(1216f / 640f, GroupStage.CLIP_ASPECT, 1e-6f)
    }

    @Test
    fun `the floor raise is the small just-above-the-bar gap`() {
        assertEquals(0.015f, GroupStage.FLOOR_RAISE_FRACTION, 1e-6f)
        // The raise scales with the screen height passed in.
        assertEquals(6.0f, GroupStage.floorRaiseDp(400f), 1e-4f)
        assertEquals(16.2f, GroupStage.floorRaiseDp(1080f), 1e-3f)
    }
}
