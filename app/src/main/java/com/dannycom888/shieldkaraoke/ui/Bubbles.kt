package com.dannycom888.shieldkaraoke.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.sin
import kotlin.random.Random

/**
 * Ambient bubble backdrop (v1.0.25): translucent bubbles drift
 * slowly down behind EVERYTHING (all four screens share the one
 * layer the root lays over the navy base). The field is generated
 * from a fixed seed — the same sky on every launch, and the pure
 * model functions are unit-testable without a clock: positions are
 * a function of (bubble, elapsed seconds, stage size) only.
 */
object Bubbles {
    const val SEED = 20261115L
    const val COUNT_FULL = 20
    const val COUNT_COMPACT = 14

    const val MIN_RADIUS_DP = 6f
    const val MAX_RADIUS_DP = 42f
    const val MIN_ALPHA = 0.05f
    const val MAX_ALPHA = 0.15f

    /** Seconds one full top-to-bottom crossing takes; the slow
     *  end of the field is the stately 8–14 s the user asked for,
     *  the quick end only slightly brisker. */
    const val MIN_CYCLE_SEC = 7f
    const val MAX_CYCLE_SEC = 14f

    const val MIN_SWAY_DP = 4f
    const val MAX_SWAY_DP = 14f
    const val MIN_SWAY_PERIOD_SEC = 3f
    const val MAX_SWAY_PERIOD_SEC = 7f

    data class Bubble(
        /** Resting horizontal position, fraction of stage width. */
        val xFrac: Float,
        val radiusDp: Float,
        /** Seconds per full crossing (top margin to bottom margin). */
        val cycleSec: Float,
        /** Starting point in the cycle, 0..1 — staggers the field
         *  so bubbles are spread over the whole height at t=0. */
        val phase: Float,
        val swayAmpDp: Float,
        val swayPeriodSec: Float,
        val alpha: Float,
    )

    /** Deterministic field generation: same seed, same sky. */
    fun generate(count: Int, seed: Long = SEED): List<Bubble> {
        val rnd = Random(seed)
        return List(count) {
            Bubble(
                xFrac = rnd.nextFloat(),
                radiusDp = MIN_RADIUS_DP + rnd.nextFloat() * (MAX_RADIUS_DP - MIN_RADIUS_DP),
                cycleSec = MIN_CYCLE_SEC + rnd.nextFloat() * (MAX_CYCLE_SEC - MIN_CYCLE_SEC),
                phase = rnd.nextFloat(),
                swayAmpDp = MIN_SWAY_DP + rnd.nextFloat() * (MAX_SWAY_DP - MIN_SWAY_DP),
                swayPeriodSec = MIN_SWAY_PERIOD_SEC +
                    rnd.nextFloat() * (MAX_SWAY_PERIOD_SEC - MIN_SWAY_PERIOD_SEC),
                alpha = MIN_ALPHA + rnd.nextFloat() * (MAX_ALPHA - MIN_ALPHA),
            )
        }
    }

    /**
     * Centre height (dp from the stage top) at [timeSec]: the
     * bubble travels from one radius above the top edge to one
     * radius below the bottom edge, then wraps. Pure — same
     * inputs, same position, forever.
     */
    fun yDpAt(b: Bubble, timeSec: Float, stageHeightDp: Float): Float {
        val travel = stageHeightDp + 2f * b.radiusDp
        val frac = (b.phase + timeSec / b.cycleSec) % 1f
        return -b.radiusDp + frac * travel
    }

    /** Centre x (dp from the stage left): resting spot plus a
     *  gentle sinusoidal sway. */
    fun xDpAt(b: Bubble, timeSec: Float, stageWidthDp: Float): Float {
        val sway = sin(2.0 * Math.PI * (timeSec / b.swayPeriodSec + b.phase)).toFloat()
        return b.xFrac * stageWidthDp + sway * b.swayAmpDp
    }
}

/**
 * v1.1.16: the bubble sprite — body gradient and window
 * highlight baked ONCE into a small bitmap. Through v1.1.15
 * every bubble built two fresh radial-gradient Brushes per
 * frame (~40 allocations a frame on the full field); the
 * per-frame cost is now one scaled drawImage per bubble.
 * The sprite's rim stop carries alpha 1 and each bubble's
 * own alpha rides the drawImage alpha, so the field keeps
 * its per-bubble brightness variety.
 */
private fun makeBubbleSprite(): androidx.compose.ui.graphics.ImageBitmap {
    val sizePx = 256
    val bmp = android.graphics.Bitmap.createBitmap(
        sizePx, sizePx, android.graphics.Bitmap.Config.ARGB_8888,
    )
    val canvas = android.graphics.Canvas(bmp)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val r = sizePx / 2f
    val bodyPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        shader = android.graphics.RadialGradient(
            cx, cy, r,
            intArrayOf(
                android.graphics.Color.argb(85, 234, 246, 255),
                android.graphics.Color.argb(38, 234, 246, 255),
                android.graphics.Color.argb(255, 234, 246, 255),
                android.graphics.Color.argb(19, 234, 246, 255),
            ),
            floatArrayOf(0f, 0.72f, 0.92f, 1f),
            android.graphics.Shader.TileMode.CLAMP,
        )
    }
    canvas.drawCircle(cx, cy, r, bodyPaint)
    val hx = cx - r * 0.38f
    val hy = cy - r * 0.42f
    val hr = r * 0.30f
    val hlPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        shader = android.graphics.RadialGradient(
            hx, hy, hr,
            intArrayOf(
                android.graphics.Color.argb(230, 255, 255, 255),
                android.graphics.Color.argb(0, 255, 255, 255),
            ),
            floatArrayOf(0f, 1f),
            android.graphics.Shader.TileMode.CLAMP,
        )
    }
    canvas.drawCircle(hx, hy, hr, hlPaint)
    return bmp.asImageBitmap()
}

/**
 * The shared bubble layer. Drawn on the composition's own frame
 * clock — no separate timer: the loop suspends on
 * [withFrameMillis], so when the app stops producing frames
 * (backgrounded) the field simply stops. A plain Canvas:
 * no focus, no click handling — content laid over it is
 * untouched.
 *
 * v1.1.16: [count] is tier-driven (see QualityTier) — 0 draws
 * nothing and runs no clock.
 *
 * v1.1.17: positions push EVERY frame. Through v1.1.16 the
 * clock state was gated to >=33 ms (~30 Hz): at bubble speeds
 * of 80–170 px/s that is a 2.7–5.6 px step per push, doubled
 * whenever a frame ran late — the user's "不是原来飘下来，
 * 而且一帧帧的" (no longer drifting down, frame by frame).
 * The sprite draw is one drawImage per bubble and the state
 * read sits in the draw phase, so a 60 Hz push invalidates
 * this canvas's draw only. [onPushRate] reports pushes per
 * second once a second for the diagnostics line — the
 * on-device proof the field really runs at frame rate.
 */
@Composable
fun BubbleBackground(
    compact: Boolean,
    modifier: Modifier = Modifier,
    count: Int = if (compact) Bubbles.COUNT_COMPACT else Bubbles.COUNT_FULL,
    onPushRate: ((Int) -> Unit)? = null,
) {
    if (count <= 0) {
        // Minimal tier: no field, and diagnostics must
        // read bub=0Hz, not last song's rate.
        LaunchedEffect(Unit) { onPushRate?.invoke(0) }
        return
    }
    val bubbles = remember(count) { Bubbles.generate(count) }
    val sprite = remember { makeBubbleSprite() }
    // v1.1.18: one Paint reused for every bubble draw —
    // the per-bubble alpha rides it, set before each draw.
    val spritePaint = remember { Paint() }
    var frameMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        var pushes = 0
        var windowStart = 0L
        while (true) {
            val now = withFrameMillis { it }
            frameMs = now
            if (onPushRate != null) {
                if (windowStart == 0L) windowStart = now
                pushes++
                if (now - windowStart >= 1_000L) {
                    onPushRate(pushes)
                    pushes = 0
                    windowStart = now
                }
            }
        }
    }
    // v1.1.19: own graphics layer. Without it this
    // full-screen canvas shares the root's display list,
    // so its 60 Hz draw invalidation can re-record/raster
    // the whole stage (lyric shadow text, panel, chips)
    // every frame on the render thread — the Shield's
    // ~1 hitch/sec (jank=10/10s, intMax=84ms on v1.1.18)
    // while bub=60Hz/int95=17.0 read perfect. A layer
    // confines the redraw to the bubbles themselves.
    Canvas(modifier = modifier.graphicsLayer()) {
        val tSec = frameMs / 1000f
        val stageW = size.width / density
        val stageH = size.height / density
        for (b in bubbles) {
            val cx = Bubbles.xDpAt(b, tSec, stageW) * density
            val cy = Bubbles.yDpAt(b, tSec, stageH) * density
            val r = b.radiusDp * density
            if (cy < -r || cy > size.height + r) continue
            val d = (r * 2f).toInt().coerceAtLeast(1)
            // v1.1.17: float translation — the integer
            // dstOffset made the slow horizontal sway jump
            // in 1 px steps on top of the 30 Hz clock.
            // v1.1.18: save/translate/restore on the canvas
            // directly — withTransform allocated a capturing
            // lambda per bubble per frame (20 bubbles × 60 Hz
            // of GC churn on the render thread, hitch food).
            spritePaint.alpha = (b.alpha * 1.35f).coerceIn(0f, 1f)
            with(drawContext.canvas) {
                save()
                translate(cx - r, cy - r)
                drawImageRect(
                    image = sprite,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(d, d),
                    paint = spritePaint,
                )
                restore()
            }
        }
    }
}
