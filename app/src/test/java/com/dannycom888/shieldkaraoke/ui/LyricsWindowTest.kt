package com.dannycom888.shieldkaraoke.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.25: the lyrics window is computed from the slot's real
 * height — the current line rests at ~40% of the height, two sung
 * lines above, and upcoming lines fill the rest (the old fixed
 * six-line block hung at the top and left the lower stage empty).
 *
 * v1.1.8: the below-window is capped at three lines (the user's
 * word — his screenshots showed four below the current line):
 * the freed space stays empty at the bottom; the 40% anchor and
 * the two above do not move.
 */
class LyricsWindowTest {

    // Compact phone landscape stage, v1.0.25 sizes: current 28sp,
    // side 18sp with 2dp vertical padding each side.
    private val compactCurrent = 28f * LyricsWindow.LINE_HEIGHT_PER_SP
    private val compactSide = 18f * LyricsWindow.LINE_HEIGHT_PER_SP + 4f

    // Full stage: current 42sp, side 26sp with 5dp padding.
    private val fullCurrent = 42f * LyricsWindow.LINE_HEIGHT_PER_SP
    private val fullSide = 26f * LyricsWindow.LINE_HEIGHT_PER_SP + 10f

    @Test
    fun compactStageShowsTwoAboveAndThreeBelow() {
        val win = LyricsWindow.compute(300f, compactCurrent, compactSide)
        assertEquals(2, win.above)
        assertEquals(3, win.below)
    }

    @Test
    fun belowNeverExceedsThreeAtAnyHeight() {
        for (h in listOf(200f, 300f, 430f, 700f, 1200f)) {
            val win = LyricsWindow.compute(h, fullCurrent, fullSide)
            assertTrue("h=$h below=${win.below}", win.below <= LyricsWindow.BELOW_MAX)
            assertEquals(3, LyricsWindow.BELOW_MAX)
        }
    }

    @Test
    fun currentLineCentreRestsAtFortyPercent() {
        val height = 300f
        val win = LyricsWindow.compute(height, compactCurrent, compactSide)
        val centre = win.topSpacerDp + win.above * compactSide + compactCurrent / 2f
        assertEquals(0.40f * height, centre, 1.0f)
    }

    @Test
    fun windowNeverExceedsTheStage() {
        for (h in listOf(120f, 200f, 300f, 430f, 700f)) {
            val win = LyricsWindow.compute(h, fullCurrent, fullSide)
            val used = win.topSpacerDp + win.above * fullSide +
                fullCurrent + win.below * fullSide
            assertTrue("h=$h used=$used", used <= h + 0.01f)
            assertTrue("spacer must not be negative", win.topSpacerDp >= 0f)
        }
    }

    @Test
    fun tinyStageDegradesToJustTheCurrentLine() {
        val win = LyricsWindow.compute(60f, compactCurrent, compactSide)
        assertEquals(0, win.above)
        assertEquals(0, win.below)
        // The current line (with its small centring spacer) still
        // fits the stage whole — nothing is clipped.
        assertTrue(win.topSpacerDp + compactCurrent <= 60f + 0.01f)
    }

    @Test
    fun tallStageCapsBelowAtThreeAndLeavesTheRestEmpty() {
        val win = LyricsWindow.compute(700f, fullCurrent, fullSide)
        assertEquals(LyricsWindow.ABOVE_MAX, win.above)
        assertEquals(3, win.below)
        // The space the dropped lines would have filled stays
        // empty at the bottom — the window does NOT stretch to
        // the stage's height (v1.1.8: "给下面多留一些空间").
        val used = win.topSpacerDp + win.above * fullSide +
            fullCurrent + win.below * fullSide
        assertTrue("used=$used of 700", used < 700f)
    }

    @Test
    fun degenerateInputsFallBackToTheClassicWindow() {
        val win = LyricsWindow.compute(0f, compactCurrent, compactSide)
        assertEquals(LyricsWindow.ABOVE_MAX, win.above)
        assertEquals(3, win.below)
    }
}
