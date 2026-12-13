package com.dannycom888.shieldkaraoke.video

import com.dannycom888.shieldkaraoke.state.DancerKeys
import kotlin.math.roundToLong

/**
 * One dancer's join law (v1.1.7): how her dance clips are
 * windowed and how the pass-boundary crossfade runs. The
 * numbers are per-dancer because the packs' choreography is
 * not cut the same way: Amy's redo-v2 clips settle back into
 * the stance over a long ease-out, so her window keeps only
 * ~0.35 s of the tail ([DanceClipWindow.END_TRIM_MS]) and her
 * seam melts over 300 ms; Xiuying's pack clips return to the
 * stance faster, so her window keeps a full second of tail
 * and her seam is a quicker 150 ms melt. Everything else —
 * the head skip and the minimum window — is shared.
 */
data class DanceJoinLaw(
    val startSkipMs: Long,
    val endTrimMs: Long,
    val minWindowMs: Long,
    val crossfadeMs: Long,
) {
    companion object {
        /** Amy's law — exactly the constants [DanceClipWindow]
         *  has always used (pinned against them by test). */
        val AMY = DanceJoinLaw(250L, 1650L, 3000L, 300L)

        /** The pack "V1" law (v1.1.7): same head skip and
         *  floor as Amy's, a shorter tail trim (the pack
         *  clips settle back to the stance sooner) and a
         *  150 ms seam. Xiuying's pack is cut this way, and
         *  Hannah's pack follows the same cut — [V1] is the
         *  shared name; XIUYING stays as her alias. */
        val V1 = DanceJoinLaw(250L, 1000L, 3000L, 150L)

        /** Xiuying's law — the pack V1 law (see [V1]). */
        val XIUYING = V1

        /** The join law for [key]'s clips: the pack V1 law
         *  for the two pack dancers cut that way (Xiuying,
         *  Hannah), Amy's for everyone else (Amy herself,
         *  Sanshiro, WALL-E and William included — and any
         *  future pack until its clips earn a measured law
         *  of their own). */
        fun forDancer(key: String?): DanceJoinLaw =
            if (key == DancerKeys.ANCIENT || key == DancerKeys.ANCIENT_GIRL) {
                V1
            } else {
                AMY
            }
    }
}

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
    fun windowFor(durationMs: Long): Window = windowFor(durationMs, DanceJoinLaw.AMY)

    /**
     * The window for a clip of [durationMs] under [law] —
     * the same trim arithmetic as [windowFor], with the
     * law's numbers in place of Amy's constants.
     */
    fun windowFor(durationMs: Long, law: DanceJoinLaw): Window {
        if (durationMs <= 0L) return Window(0L, 0L)
        if (durationMs <= law.minWindowMs) return Window(0L, durationMs)
        val trimmable = durationMs - law.minWindowMs
        val startOffsetMs = minOf(law.startSkipMs, trimmable)
        val endTrimMs = minOf(law.endTrimMs, trimmable - startOffsetMs)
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
    ): BeatSliceScheduler.Pass = plan(accentsS, clipDurationS, beatPeriodS, DanceJoinLaw.AMY)

    /** [plan] under a dancer's own [DanceJoinLaw] (v1.1.7). */
    fun plan(
        accentsS: List<Double>,
        clipDurationS: Double,
        beatPeriodS: Double,
        law: DanceJoinLaw,
    ): BeatSliceScheduler.Pass {
        if (clipDurationS <= 0.0 || beatPeriodS <= 0.0) {
            return BeatSliceScheduler.Pass(emptyList())
        }
        val window = windowFor((clipDurationS * 1000).roundToLong(), law)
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
