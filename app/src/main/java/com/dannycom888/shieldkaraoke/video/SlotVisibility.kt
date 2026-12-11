package com.dannycom888.shieldkaraoke.video

import java.util.concurrent.atomic.AtomicIntegerArray

/**
 * The solo stage renderer's slot-visibility bookkeeping
 * (v1.1.5): which of the two texture slots is enabled,
 * which is the front, and how a crossfade between them
 * resolves into per-slot alphas. Extracted from
 * ChromaKeyRenderer as a pure class — no GL, no Android
 * clocks (the caller passes uptimes in) — so the slot
 * state machine is unit-testable on the JVM.
 *
 * THE INVARIANT (the v1.1.5 fix for the user's "开唱后舞者
 * 好几秒后才出现"): a slot the stage is told to SHOW —
 * singly ([showSingleSlot]) or as a crossfade's target
 * ([beginCrossfade]) — is enabled by that very call. A
 * shown slot can therefore never be silently undrawable.
 *
 * The defect it closes (device, Note10+, v1.1.4): the
 * figure opens every song in DANCE (the LRC is still
 * loading, so no intro boundary exists yet); when the
 * lyrics land, the invite enters as a dance→special
 * switch on slot 1, and the specials entry's park step
 * DISABLES the outgoing slot 0. At the first sung line
 * the dance entry showed slot 0 singly — but nothing
 * re-enabled it (the entry enabled only its preload
 * slot), so the draw loop skipped the front slot and the
 * stage stood empty until the first pass boundary
 * crossfaded to slot 1, seconds into the singing; with a
 * preload that never readied, the front-pass loop kept
 * the invisible slot forever. Showing and enabling are
 * now the same act, so the ordering of the park step and
 * the dance entry can never strand the stage again.
 *
 * Threading mirrors the renderer's original fields: the
 * front/fade state is written on the main thread (the
 * driver's calls) and resolved on the GL thread (in
 * [slotAlpha], which completes a finished fade), hence
 * the volatiles; the enabled flags are written from both
 * threads under the invariant above, hence the atomic
 * array (0/1 ints — AtomicIntegerArray, the same family
 * the renderer's first-frame gate already uses; there is
 * no AtomicBooleanArray in the Android API surface this
 * project compiles against).
 */
class SlotVisibility(slotCount: Int) {

    private val enabled = AtomicIntegerArray(slotCount).apply {
        // Slot 0 is the workhorse (specials + first dance
        // front) and starts drawable; the rest start closed
        // (slot 1 exists only while the dance ping-pong or
        // a special owns it).
        if (slotCount > 0) set(0, 1)
    }

    @Volatile
    var frontSlot: Int = 0
        private set

    @Volatile
    private var fadeToSlot: Int = -1

    @Volatile
    private var fadeStartUptimeMs: Long = 0L

    @Volatile
    private var fadeDurationMs: Long = 1L

    fun setEnabled(slot: Int, value: Boolean) {
        enabled.set(slot, if (value) 1 else 0)
    }

    fun isEnabled(slot: Int): Boolean = enabled.get(slot) == 1

    /** Show exactly one slot, cancelling any crossfade —
     *  and enable it (the class invariant): the shown slot
     *  is the stage, so it must be drawable. */
    fun showSingleSlot(slot: Int) {
        enabled.set(slot, 1)
        frontSlot = slot
        fadeToSlot = -1
    }

    /**
     * Begin a texture crossfade to [toSlot] over
     * [durationMs], evaluated from [nowMs]. A fade to the
     * current front (or a repeat of the running fade) is a
     * no-op, exactly as the renderer's guard always was.
     * The target is enabled (the class invariant): a fade
     * into a parked slot revives it rather than blending
     * toward nothing.
     */
    fun beginCrossfade(toSlot: Int, durationMs: Long, nowMs: Long) {
        if (toSlot == frontSlot || toSlot == fadeToSlot) return
        enabled.set(toSlot, 1)
        fadeToSlot = toSlot
        fadeDurationMs = durationMs.coerceAtLeast(1L)
        fadeStartUptimeMs = nowMs
    }

    /**
     * This frame's alpha for [slot] at [nowMs], resolving
     * (and completing) any running crossfade: outside a
     * fade the front is 1 and the other slot 0; during one,
     * the outgoing slot fades 1→0 and the incoming 0→1,
     * and the frame that reaches t = 1 lands the incoming
     * slot as the front.
     */
    fun slotAlpha(slot: Int, nowMs: Long): Float {
        val fadeTo = fadeToSlot
        if (fadeTo < 0) return if (slot == frontSlot) 1f else 0f
        val t = ((nowMs - fadeStartUptimeMs).toFloat() / fadeDurationMs)
            .coerceIn(0f, 1f)
        if (t >= 1f) {
            frontSlot = fadeTo
            fadeToSlot = -1
            return if (slot == frontSlot) 1f else 0f
        }
        return when (slot) {
            fadeTo -> t
            frontSlot -> 1f - t
            else -> 0f
        }
    }

    /** The draw order for this frame: the outgoing (front)
     *  slot first, the incoming over it; outside a fade,
     *  the front then the other slot (which draws nothing
     *  at alpha 0). Two-slot stage: the other slot is
     *  `1 - frontSlot`, as the renderer's loop always had
     *  it. */
    fun drawOrder(): List<Int> =
        if (fadeToSlot >= 0) {
            listOf(frontSlot, fadeToSlot)
        } else {
            listOf(frontSlot, 1 - frontSlot)
        }
}
