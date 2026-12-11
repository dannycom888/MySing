package com.dannycom888.shieldkaraoke.ui

import com.dannycom888.shieldkaraoke.state.DancerKeys

/**
 * v1.1.11: picker-portrait figure normalization.
 *
 * On the user's device the TV picker showed Amy's figure tall
 * and the pack dancers' figures at ~0.8x her height, bottoms
 * aligned — the three portraits reach the card through
 * different shapes (a tight drawable for Amy, wide pack PNGs
 * for the others), and the card's Fit-into-one-box rendering
 * does not land them at the same figure height.
 *
 * Rather than fight per-source geometry at draw time, every
 * portrait is re-rendered ONCE onto this one shared canvas
 * with its figure mapped onto the SAME figure box: same
 * canvas size, same figure height, same baseline, horizontally
 * centered. After normalization the three bitmaps are
 * indistinguishable in every property the card's rendering can
 * depend on (dimensions, aspect, figure fraction, density —
 * the caller stamps one density on all of them), so the
 * figures necessarily stand the same height in the picker,
 * the admin rows and the phone page alike.
 *
 * The canvas is taller than it is wide and the figure fills
 * [FIGURE_H] of its [CANVAS_H] rows (fraction 0.96, the same
 * near-full framing the 1.3 pack crops use), so the card box
 * (stage frame aspect 0.78) always height-limits the Fit and
 * the rendered figure height is FIGURE_H / CANVAS_H of the
 * card's figure height for every dancer.
 */
object FigureNorm {

    /**
     * Canvas width (v1.1.12: 336 → 600). The 1.4 packs'
     * picker portraits are ACTION poses, not stances —
     * Xiuying's approved pose is 546×656 with her arms
     * spread wide, which at the shared figure height needs
     * 575 px of width; on the old 336 canvas the placement
     * would have drawn her hands off the bitmap's edges
     * and the picker would have shown them cut. The canvas
     * is now wide enough for the widest shipped portrait at
     * full figure height, with headroom. The figure box
     * (height, baseline) is unchanged, so every dancer's
     * on-card figure height is exactly what v1.1.11
     * established; the card's Fit simply letterboxes the
     * wider bitmap.
     */
    const val CANVAS_W = 600
    const val CANVAS_H = 720

    /** The figure's rows on the shared canvas: [FIGURE_TOP,
     *  FIGURE_BOTTOM), exclusive at the bottom. */
    const val FIGURE_TOP = 14
    const val FIGURE_H = 691
    const val FIGURE_BOTTOM = FIGURE_TOP + FIGURE_H

    /** Alpha strictly above this counts as figure. */
    const val ALPHA_THRESHOLD = 10

    /**
     * Hannah's normalized figure height relative to the
     * others (v1.1.12, the user's ruling on the approved
     * preview: 汉娜图像小一点点 — she is the child of the
     * lineup and stands a little shorter in the picker).
     * Her feet stay on the shared [FIGURE_BOTTOM]; only
     * her height scales. Every other dancer is 1f.
     */
    const val HANNAH_HEIGHT_SCALE = 0.88f

    /** The height scale [placement] applies for [key]'s
     *  portrait (see [HANNAH_HEIGHT_SCALE]). */
    fun heightScaleFor(key: String?): Float =
        if (key == DancerKeys.ANCIENT_GIRL) {
            HANNAH_HEIGHT_SCALE
        } else {
            1f
        }

    /** A figure's bounding box in source pixels; [right] and
     *  [bottom] are EXCLUSIVE. */
    data class FigureBox(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val width: Int get() = right - left
        val height: Int get() = bottom - top
        val centerX: Float get() = (left + right) / 2f
    }

    /** Where a source bitmap lands on the shared canvas:
     *  draw it scaled by [scale], translated by ([dx], [dy]). */
    data class Placement(val scale: Float, val dx: Float, val dy: Float)

    /** The alpha bounding box of the figure in an ARGB pixel
     *  array (row-major, [width] x [height]), or null when the
     *  image is fully transparent. */
    fun figureBox(argb: IntArray, width: Int, height: Int, threshold: Int = ALPHA_THRESHOLD): FigureBox? {
        require(argb.size >= width * height) { "pixel array smaller than width*height" }
        var left = width
        var top = height
        var right = -1
        var bottom = -1
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val alpha = argb[row + x] ushr 24
                if (alpha > threshold) {
                    if (x < left) left = x
                    if (x > right) right = x
                    if (y < top) top = y
                    if (y > bottom) bottom = y
                }
            }
        }
        if (right < 0) return null
        return FigureBox(left, top, right + 1, bottom + 1)
    }

    /** The placement that maps [box] onto the shared figure
     *  box: the figure's height becomes exactly [FIGURE_H]
     *  (times [heightScale] — Hannah's picker height law,
     *  see [heightScaleFor]), its bottom edge lands on
     *  [FIGURE_BOTTOM] regardless of the scale, and it is
     *  horizontally centered on the canvas. Uniform scale —
     *  the figure is never stretched. */
    fun placement(box: FigureBox, heightScale: Float = 1f): Placement {
        val scale = FIGURE_H.toFloat() * heightScale / box.height
        val dx = CANVAS_W / 2f - box.centerX * scale
        val dy = FIGURE_BOTTOM.toFloat() - box.bottom * scale
        return Placement(scale, dx, dy)
    }
}
