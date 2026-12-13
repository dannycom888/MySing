package com.dannycom888.shieldkaraoke.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.1.7: the per-dancer join laws. Amy's law must stay
 * numerically identical to the constants the stage has used
 * since v1.1.1 (her seams do not move), and Xiuying's law
 * pins her pack's own numbers: the same head skip and floor,
 * a 1000 ms tail trim and a 150 ms crossfade.
 */
class DanceJoinLawTest {

    @Test
    fun `amy's law is the long-standing window constants`() {
        assertEquals(DanceClipWindow.START_SKIP_MS, DanceJoinLaw.AMY.startSkipMs)
        assertEquals(DanceClipWindow.END_TRIM_MS, DanceJoinLaw.AMY.endTrimMs)
        assertEquals(DanceClipWindow.MIN_WINDOW_MS, DanceJoinLaw.AMY.minWindowMs)
        assertEquals(300L, DanceJoinLaw.AMY.crossfadeMs)
        assertEquals(CROSSFADE_MS, DanceJoinLaw.AMY.crossfadeMs)
    }

    @Test
    fun `xiuying's law pins her pack's numbers`() {
        assertEquals(250L, DanceJoinLaw.XIUYING.startSkipMs)
        assertEquals(1000L, DanceJoinLaw.XIUYING.endTrimMs)
        assertEquals(3000L, DanceJoinLaw.XIUYING.minWindowMs)
        assertEquals(150L, DanceJoinLaw.XIUYING.crossfadeMs)
    }

    @Test
    fun `forDancer maps ancient to xiuying and everything else to amy`() {
        assertEquals(DanceJoinLaw.XIUYING, DanceJoinLaw.forDancer("ancient"))
        assertEquals(DanceJoinLaw.AMY, DanceJoinLaw.forDancer("modern"))
        assertEquals(DanceJoinLaw.AMY, DanceJoinLaw.forDancer("sumo"))
        // v1.1.15: WALL-E and William follow the Sanshiro
        // catalogue — Amy's law, not the V1 pack cut.
        assertEquals(DanceJoinLaw.AMY, DanceJoinLaw.forDancer("robot"))
        assertEquals(DanceJoinLaw.AMY, DanceJoinLaw.forDancer("william"))
        assertEquals(DanceJoinLaw.AMY, DanceJoinLaw.forDancer(null))
        assertEquals(DanceJoinLaw.AMY, DanceJoinLaw.forDancer("nonsense"))
    }

    @Test
    fun `hannah's pack follows the same v1 law as xiuying's`() {
        // Hannah's clips are cut like Xiuying's (the pack V1
        // cut), so her key resolves to the very same law.
        assertEquals(DanceJoinLaw.V1, DanceJoinLaw.XIUYING)
        assertEquals(DanceJoinLaw.XIUYING, DanceJoinLaw.forDancer("ancient_girl"))
        assertEquals(150L, DanceJoinLaw.forDancer("ancient_girl").crossfadeMs)
        val window = DanceClipWindow.windowFor(10_000L, DanceJoinLaw.forDancer("ancient_girl"))
        assertEquals(250L, window.startOffsetMs)
        assertEquals(9_000L, window.switchAtMs)
    }

    @Test
    fun `a 10 second xiuying clip windows to 250 through 9000`() {
        val window = DanceClipWindow.windowFor(10_000L, DanceJoinLaw.XIUYING)
        assertEquals(250L, window.startOffsetMs)
        assertEquals(9_000L, window.switchAtMs)
        assertEquals(8_750L, window.lengthMs)
    }

    @Test
    fun `the default window and plan are the amy law`() {
        assertEquals(
            DanceClipWindow.windowFor(10_000L, DanceJoinLaw.AMY),
            DanceClipWindow.windowFor(10_000L),
        )
        val accents = (1..9).map { it.toDouble() }
        val byDefault = DanceClipWindow.plan(accents, 10.0, 0.5)
        val byLaw = DanceClipWindow.plan(accents, 10.0, 0.5, DanceJoinLaw.AMY)
        assertEquals(byLaw.segments, byDefault.segments)
    }

    @Test
    fun `a xiuying plan ends at her switch point`() {
        val accents = (1..9).map { it.toDouble() }
        val pass = DanceClipWindow.plan(accents, 10.0, 0.5, DanceJoinLaw.XIUYING)
        assertTrue(pass.segments.isNotEmpty())
        assertEquals(9.0, pass.segments.last().clipEndS, 1e-9)
        assertTrue(pass.segments.first().clipStartS >= 0.25 - 1e-9)
    }
}
