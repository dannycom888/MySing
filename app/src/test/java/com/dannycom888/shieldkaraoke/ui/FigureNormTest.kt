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
     *  span for a source of [srcW]x[srcH] with figure [box],
     *  placed at [heightScale] (1f unless given). */
    private fun assertPlacedGeometry(
        srcW: Int,
        box: FigureNorm.FigureBox,
        heightScale: Float = 1f,
    ) {
        val p = FigureNorm.placement(box, heightScale)
        val placedHeight = box.height * p.scale
        assertEquals(FigureNorm.FIGURE_H * heightScale, placedHeight, 0.01f)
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
        // 1.4 pack picker.png (the approved ACTION pose),
        // 546x656, a tight crop: its alpha bbox is the full
        // frame. At full figure height she spans 575 px —
        // inside the widened canvas, hands uncut.
        assertPlacedGeometry(546, FigureNorm.FigureBox(0, 0, 546, 656))
    }

    @Test
    fun hannahPackGeometry() {
        // 1.4 pack picker.png (the approved ACTION pose),
        // 404x678, a tight crop (full-frame alpha bbox),
        // placed at HER height scale (v1.1.12): figure
        // height FIGURE_H x 0.88, feet still on the shared
        // baseline, nothing clipped.
        assertPlacedGeometry(
            404, FigureNorm.FigureBox(0, 0, 404, 678),
            FigureNorm.heightScaleFor(
                com.dannycom888.shieldkaraoke.state.DancerKeys.ANCIENT_GIRL,
            ),
        )
    }

    @Test
    fun heightScaleLaw() {
        // v1.1.12: Hannah alone stands a little shorter in
        // the picker; everyone else (and unknown keys) is 1f.
        assertEquals(
            FigureNorm.HANNAH_HEIGHT_SCALE,
            FigureNorm.heightScaleFor(
                com.dannycom888.shieldkaraoke.state.DancerKeys.ANCIENT_GIRL,
            ),
            0.0f,
        )
        assertEquals(0.88f, FigureNorm.HANNAH_HEIGHT_SCALE, 0.0f)
        assertEquals(
            1f,
            FigureNorm.heightScaleFor(
                com.dannycom888.shieldkaraoke.state.DancerKeys.MODERN,
            ),
            0.0f,
        )
        assertEquals(
            1f,
            FigureNorm.heightScaleFor(
                com.dannycom888.shieldkaraoke.state.DancerKeys.ANCIENT,
            ),
            0.0f,
        )
        // v1.1.15: William stands at full height like Amy.
        assertEquals(
            1f,
            FigureNorm.heightScaleFor(
                com.dannycom888.shieldkaraoke.state.DancerKeys.WILLIAM,
            ),
            0.0f,
        )
        assertEquals(1f, FigureNorm.heightScaleFor(null), 0.0f)
    }

    @Test
    fun figuresShareBaselineAndHannahIsShorter() {
        // v1.1.12: Amy and Xiuying land at FIGURE_H; Hannah
        // at FIGURE_H x 0.88 by the user's ruling; all three
        // feet stay on the ONE shared baseline.
        val amy = FigureNorm.FigureBox(7, 83, 192, 585)
        val xiuying = FigureNorm.FigureBox(0, 0, 546, 656)
        val hannah = FigureNorm.FigureBox(0, 0, 404, 678)
        val placements = listOf(
            amy to FigureNorm.placement(amy),
            xiuying to FigureNorm.placement(xiuying),
            hannah to FigureNorm.placement(
                hannah,
                FigureNorm.heightScaleFor(
                    com.dannycom888.shieldkaraoke.state.DancerKeys.ANCIENT_GIRL,
                ),
            ),
        )
        val heights = placements.map { (box, p) -> box.height * p.scale }
        val bottoms = placements.map { (box, p) -> box.bottom * p.scale + p.dy }
        assertEquals(FigureNorm.FIGURE_H.toFloat(), heights[0], 0.01f)
        assertEquals(FigureNorm.FIGURE_H.toFloat(), heights[1], 0.01f)
        assertEquals(
            FigureNorm.FIGURE_H * FigureNorm.HANNAH_HEIGHT_SCALE,
            heights[2], 0.01f,
        )
        assertEquals(1, bottoms.distinctBy { it.toInt() }.size)
        assertEquals(FigureNorm.FIGURE_BOTTOM.toFloat(), bottoms[0], 0.01f)
    }
}
