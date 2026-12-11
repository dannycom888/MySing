package com.dannycom888.shieldkaraoke.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.1.11: the picker-portrait normalization math. The placed
 * figure must land at exactly [FigureNorm.FIGURE_H] tall with
 * its feet on [FigureNorm.FIGURE_BOTTOM] for every dancer's
 * real source geometry — Amy's drawable and the two 1.3 pack
 * portraits use their measured on-disk bounding boxes below.
 */
class FigureNormTest {

    @Test
    fun figureBoxFindsExclusiveBounds() {
        // 6x5, opaque block at x 2..4, y 1..3 (inclusive).
        val px = IntArray(6 * 5)
        for (y in 1..3) for (x in 2..4) px[y * 6 + x] = 0xFF112233.toInt()
        val box = FigureNorm.figureBox(px, 6, 5)!!
        assertEquals(FigureNorm.FigureBox(2, 1, 5, 4), box)
        assertEquals(3, box.width)
        assertEquals(3, box.height)
    }

    @Test
    fun figureBoxIgnoresAtThresholdAlpha() {
        val px = IntArray(4 * 4) { 0x0A445566 } // alpha == threshold everywhere
        assertNull(FigureNorm.figureBox(px, 4, 4))
    }

    @Test
    fun figureBoxNullWhenFullyTransparent() {
        assertNull(FigureNorm.figureBox(IntArray(10 * 10), 10, 10))
    }

    /** The placed figure's height, baseline and horizontal
     *  span for a source of [srcW]x[srcH] with figure [box]. */
    private fun assertPlacedGeometry(srcW: Int, box: FigureNorm.FigureBox) {
        val p = FigureNorm.placement(box)
        val placedHeight = box.height * p.scale
        assertEquals(FigureNorm.FIGURE_H.toFloat(), placedHeight, 0.01f)
        val placedBottom = box.bottom * p.scale + p.dy
        assertEquals(FigureNorm.FIGURE_BOTTOM.toFloat(), placedBottom, 0.01f)
        val placedCenter = box.centerX * p.scale + p.dx
        assertEquals(FigureNorm.CANVAS_W / 2f, placedCenter, 0.01f)
        // The whole source stays on the canvas horizontally —
        // nothing of any dancer is clipped by the normalization.
        val leftEdge = 0f * p.scale + p.dx
        val rightEdge = srcW * p.scale + p.dx
        assertTrue("left edge $leftEdge", leftEdge >= -0.5f)
        assertTrue("right edge $rightEdge", rightEdge <= FigureNorm.CANVAS_W + 0.5f)
    }

    @Test
    fun amyDrawableGeometry() {
        // dancer_modern_woman.png, 199x600, measured alpha bbox.
        assertPlacedGeometry(199, FigureNorm.FigureBox(7, 83, 192, 585))
    }

    @Test
    fun xiuyingPackGeometry() {
        // 1.3 pack picker.png, 280x703, measured alpha bbox.
        assertPlacedGeometry(280, FigureNorm.FigureBox(5, 14, 275, 689))
    }

    @Test
    fun hannahPackGeometry() {
        // 1.3 pack picker.png, 323x700, measured alpha bbox.
        assertPlacedGeometry(323, FigureNorm.FigureBox(6, 13, 317, 687))
    }

    @Test
    fun allThreeFiguresShareOneHeightAndBaseline() {
        val boxes = listOf(
            FigureNorm.FigureBox(7, 83, 192, 585),
            FigureNorm.FigureBox(5, 14, 275, 689),
            FigureNorm.FigureBox(6, 13, 317, 687),
        )
        val heights = boxes.map { it.height * FigureNorm.placement(it).scale }
        val bottoms = boxes.map { val p = FigureNorm.placement(it); it.bottom * p.scale + p.dy }
        assertEquals(1, heights.distinctBy { it.toInt() }.size)
        assertEquals(1, bottoms.distinctBy { it.toInt() }.size)
    }
}
