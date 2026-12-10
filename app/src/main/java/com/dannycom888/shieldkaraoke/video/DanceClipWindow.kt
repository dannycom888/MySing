package com.dannycom888.shieldkaraoke.video

import kotlin.math.roundToLong

/**
 * 舞曲播放窗口 — the dance-clip play window (v1.1.1).
 *
 * Every redo-v2 dance clip is bookended by the standing
 * stance: it eases out of the stance at its head and settles
 * back into it over a ~2 s ease-out at its tail. v1.1.0
 * planned each pass over the FULL clip, so at every clip
 * junction the stage stacked tail-settle + head-stance — on
 * the user's device the action visibly paused too long at
 * every seam （连接处停太久，不连贯）.
 *
 * The fix is the user's previously approved combo-splice
 * rule (the offline sample amy_combo_random3.mp4: trim each
 * clip to its action range, keep 0.35 s of the tail settle /
 * 0.25 s of the head, 0.3 s crossfade), applied at runtime:
 * a DANCE pass is planned over the window
 * [START_SKIP_MS, duration − END_TRIM_MS] only — playback
 * starts [START_SKIP_MS] into the clip and the switch to the
 * next clip triggers at duration − [END_TRIM_MS], keeping
 * just ~0.35 s of the ~2 s settle. The existing 300 ms
 * crossfade and the rotation are untouched.
 *
 * The specials (invite / celebrate / idle) and the group
 * clips never come through here — they still play whole.
 * Pure arithmetic, unit-tested like the scheduler it wraps.
 */
object DanceClipWindow {

    /** Playback of a dance clip starts this far into it —
     *  the head stance is skipped, the action range kept. */
    const val START_SKIP_MS = 250L

    /** The switch to the next clip triggers this far before
     *  the clip's end: of the ~2 s ease-out settle only the
     *  first ~0.35 s plays, the rest is trimmed. */
    const val END_TRIM_MS = 1650L

    /** The window never shrinks below this: on a short clip
     *  the two trims give way (head skip first, then the tail
     *  trim) so the action range keeps at least 3 s. A clip
     *  shorter than this plays whole — no window can be
     *  carved out of it without going under the floor. */
    const val MIN_WINDOW_MS = 3000L

    /**
     * One clip's play window in milliseconds from the clip's
     * head: play from [startOffsetMs], switch away at
     * [switchAtMs]. Always 0 ≤ startOffsetMs ≤ switchAtMs ≤
     * duration — never negative, never past the clip's end.
     */
    data class Window(val startOffsetMs: Long, val switchAtMs: Long) {
        val lengthMs: Long get() = switchAtMs - startOffsetMs
    }

    /**
     * The window for a clip of [durationMs]. The full trims
     * apply whenever what remains is at least [MIN_WINDOW_MS];
     * on shorter clips the trims shrink (head skip kept first)
     * so the window still lands exactly on the floor, and a
     * clip at or under the floor plays whole.
     */
    fun windowFor(durationMs: Long): Window {
        if (durationMs <= 0L) return Window(0L, 0L)
        if (durationMs <= MIN_WINDOW_MS) return Window(0L, durationMs)
        val trimmable = durationMs - MIN_WINDOW_MS
        val startOffsetMs = minOf(START_SKIP_MS, trimmable)
        val endTrimMs = minOf(END_TRIM_MS, trimmable - startOffsetMs)
        return Window(startOffsetMs, durationMs - endTrimMs)
    }

    /**
     * Plan one DANCE pass over a clip's action window: the
     * accents inside the window are re-based to window
     * coordinates, [BeatSliceScheduler] plans the pass there,
     * and the segments are shifted back into real clip
     * coordinates — so the stage's position mapping, drift
     * check and seeks all keep speaking clip time, and only
     * the covered range changes. Accents in the trimmed head
     * stance / tail settle take no part in the plan.
     */
    fun plan(
        accentsS: List<Double>,
        clipDurationS: Double,
        beatPeriodS: Double,
    ): BeatSliceScheduler.Pass {
        if (clipDurationS <= 0.0 || beatPeriodS <= 0.0) {
            return BeatSliceScheduler.Pass(emptyList())
        }
        val window = windowFor((clipDurationS * 1000).roundToLong())
        val startS = window.startOffsetMs / 1000.0
        val endS = window.switchAtMs / 1000.0
        val shiftedAccents = accentsS
            .filter { it > startS && it < endS }
            .map { it - startS }
        val inner = BeatSliceScheduler.plan(shiftedAccents, endS - startS, beatPeriodS)
        if (inner.segments.isEmpty()) return inner
        return BeatSliceScheduler.Pass(
            inner.segments.map { segment ->
                segment.copy(
                    clipStartS = segment.clipStartS + startS,
                    clipEndS = segment.clipEndS + startS,
                )
            },
        )
    }
}
