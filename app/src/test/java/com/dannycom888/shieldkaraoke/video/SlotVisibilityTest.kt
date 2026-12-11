package com.dannycom888.shieldkaraoke.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.1.5: the solo stage renderer's slot-visibility state
 * machine — above all the regression for the user's
 * v1.1.4 report "开唱后舞者好几秒后才出现" (Beyond《大地》,
 * screenshot at 33.46 s into the song, 伴舞 on, NO dancer
 * anywhere on stage).
 *
 * The defect, replayed step by step in
 * [theShownSlotIsDrawableAfterASpecialParkedIt]: the
 * figure opens every song in DANCE (lyrics still loading),
 * the invite enters as a dance→special switch onto slot 1
 * and its park step disables slot 0; the dance entry at
 * the first sung line then SHOWED slot 0 singly without
 * re-enabling it, so the draw loop skipped it — the stage
 * stood empty until the first pass boundary swapped to
 * slot 1 seconds later (and forever, if the preload never
 * readied). The law these tests pin: a slot the stage is
 * told to show — singly or as a crossfade's target — is
 * enabled by that very call.
 */
class SlotVisibilityTest {

    @Test
    fun initialStateShowsSlot0Only() {
        val v = SlotVisibility(2)
        assertTrue(v.isEnabled(0))
        assertFalse(v.isEnabled(1))
        assertEquals(0, v.frontSlot)
        assertEquals(1f, v.slotAlpha(0, 1_000L), 0f)
        assertEquals(0f, v.slotAlpha(1, 1_000L), 0f)
        assertEquals(listOf(0, 1), v.drawOrder())
    }

    @Test
    fun theShownSlotIsDrawableAfterASpecialParkedIt() {
        val v = SlotVisibility(2)
        // Song start: the dance entry shows slot 0 and
        // enables its preload slot.
        v.showSingleSlot(0)
        v.setEnabled(1, true)
        // The LRC lands: the invite switches onto slot 1
        // (a crossfade target — enabled by the call)…
        v.beginCrossfade(1, 500L, nowMs = 0L)
        assertEquals(1f, v.slotAlpha(1, 500L), 0f)
        assertEquals(1, v.frontSlot)
        // …and the specials entry's park step disables the
        // outgoing slot 0 once the fade has run out.
        v.setEnabled(0, false)
        // The first sung line: the dance entry shows slot 0
        // singly. Through v1.1.4 nothing re-enabled it and
        // the draw loop skipped the front slot — NO dancer.
        v.showSingleSlot(0)
        assertTrue(
            "the shown front slot must be drawable",
            v.isEnabled(0),
        )
        assertEquals(0, v.frontSlot)
        assertEquals(1f, v.slotAlpha(0, 2_000L), 0f)
        assertEquals(0f, v.slotAlpha(1, 2_000L), 0f)
        assertEquals(listOf(0, 1), v.drawOrder())
    }

    @Test
    fun aCrossfadeTargetIsDrawableEvenIfAParkDisabledIt() {
        val v = SlotVisibility(2)
        // A parked slot (a special's park step closed it)…
        v.setEnabled(1, false)
        // …is revived by being faded TO: the blend must not
        // run toward an undrawable slot.
        v.beginCrossfade(1, 300L, nowMs = 1_000L)
        assertTrue(v.isEnabled(1))
        // Mid-fade both slots are half-drawn, outgoing first.
        assertEquals(listOf(0, 1), v.drawOrder())
        assertEquals(0.5f, v.slotAlpha(0, 1_150L), 0.001f)
        assertEquals(0.5f, v.slotAlpha(1, 1_150L), 0.001f)
        // The fade lands: slot 1 is the front, fully drawn.
        assertEquals(1f, v.slotAlpha(1, 1_300L), 0f)
        assertEquals(0f, v.slotAlpha(0, 1_300L), 0f)
        assertEquals(1, v.frontSlot)
    }

    @Test
    fun aCrossfadeToTheFrontOrTheRunningTargetIsANoOp() {
        val v = SlotVisibility(2)
        v.beginCrossfade(0, 300L, nowMs = 0L)
        assertEquals(0, v.frontSlot)
        assertEquals(1f, v.slotAlpha(0, 100L), 0f)
        // A repeat of the running fade does not restart it:
        // the second call keeps the first call's clock.
        v.beginCrossfade(1, 300L, nowMs = 0L)
        v.beginCrossfade(1, 300L, nowMs = 200L)
        assertEquals(1f, v.slotAlpha(1, 300L), 0f)
        assertEquals(1, v.frontSlot)
    }

    @Test
    fun showSingleSlotCancelsARunningFade() {
        val v = SlotVisibility(2)
        v.setEnabled(1, true)
        v.beginCrossfade(1, 300L, nowMs = 0L)
        v.showSingleSlot(0)
        assertEquals(0, v.frontSlot)
        assertEquals(1f, v.slotAlpha(0, 150L), 0f)
        assertEquals(0f, v.slotAlpha(1, 150L), 0f)
    }
}
