package com.dannycom888.shieldkaraoke.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v1.1.0 structural pin: the stage is VIDEO-ONLY. The frame
 * figure system (DancerImage / DancerFrame / CelebrationRow,
 * whose fixed-rect invariant the retired
 * DancerImageStructureTest pinned through v1.0.90) is gone
 * from MainActivity with its assets — the user's order was
 * that the app ship Amy's video pack alone. What this test
 * pins now is the retirement itself, so the frame path can
 * never creep back in unnoticed, plus the shape of what
 * replaced it:
 *
 *  - no frame-figure composable or call site remains;
 *  - Amy's solo figure is AmyVideoFigure at her two spots
 *    (song stage, idle stage);
 *  - the applause scenes are the group video
 *    (GroupVideoFigure) on the raised group floor;
 *  - the TV picker ends with the one non-selectable
 *    mystery placeholder card.
 *
 * Source pins, in the house style — these live in Compose
 * code the JVM tests cannot run.
 */
class VideoOnlyStageStructureTest {

    private fun mainActivity(): String {
        val candidates = listOf(
            File("src/main/java/com/dannycom888/shieldkaraoke/ui/MainActivity.kt"),
            File("app/src/main/java/com/dannycom888/shieldkaraoke/ui/MainActivity.kt"),
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: throw AssertionError("MainActivity.kt not found; tried ${candidates.map { it.absolutePath }}")
        return file.readText()
    }

    @Test
    fun `the frame figure system is fully retired`() {
        val src = mainActivity()
        assertFalse(src.contains("private fun DancerImage("))
        assertFalse(src.contains("private fun DancerFrame("))
        assertFalse(src.contains("private fun CelebrationRow("))
        assertFalse(src.contains("DancerImage("))
        assertFalse(src.contains("CelebrationRow("))
        assertFalse(src.contains("reflectionOverflow"))
        // The baby's frame fall chain went with it.
        assertFalse(src.contains("babyChainFrames("))
    }

    @Test
    fun `amy's solo figure is the video at her two spots`() {
        val src = mainActivity()
        // Song stage + idle stage — the ceremony keeper's
        // video spot retired with the frame ceremony.
        assertEquals(2, src.split("AmyVideoFigure(").size - 1)
    }

    @Test
    fun `the applause scenes are the raised-floor group video`() {
        val src = mainActivity()
        // v1.1.4: both group scenes — the long outro's
        // early group clap and the post-track group invite
        // — render through the ONE GroupScene call site,
        // on the derived raised floor.
        assertEquals(1, src.split("GroupVideoFigure(").size - 1)
        assertEquals(1, src.split("GroupStage.floorRaiseDp(").size - 1)
        assertTrue(src.contains("AmyVideoPack.GROUP_CLAP_ASSET"))
        assertTrue(src.contains("AmyVideoPack.GROUP_INVITE_ASSET"))
    }

    @Test
    fun `the tv picker ends with one mystery placeholder`() {
        val src = mainActivity()
        assertEquals(1, src.split("TvDancerMysteryCard(compact = compact)").size - 1)
        assertTrue(src.contains("private fun TvDancerMysteryCard("))
        // The placeholder is drawn after the selectable
        // cards inside the picker's row.
        val row = src.indexOf("Dancers.ALL.forEach { dancer ->")
        val mystery = src.indexOf("TvDancerMysteryCard(compact = compact)")
        assertTrue(row >= 0 && mystery > row)
    }
}
