package com.dannycom888.shieldkaraoke.video

import com.dannycom888.shieldkaraoke.ui.DancerActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.1.14: the song-start timeline, replayed on the pure
 * pieces the stage is built from (the phase machine, the
 * slot visibility book, the fade arbiter, the first-frame
 * gate) in the exact order the driver entries drive them.
 *
 * The device defect (user, 2026-12-11, v1.1.13: "一开始舞台
 * 没人，十几秒后才出现" — Amy and Hannah alike): every song
 * opens in DANCE (the LRC is still loading, so no intro
 * boundary exists yet); when the lyrics land, the invite
 * enters as a dance→special switch onto slot 1 behind an
 * ARMED crossfade whose only consumer was the incoming
 * player's onRenderedFirstFrame — a callback that does not
 * re-fire for the invite item replacing the dance preload
 * on that same player. The fade never started, the entry's
 * park step disabled slot 0, and no slot was drawable for
 * the whole intro; the dancer reappeared only at the dance
 * re-entry on the first sung line (~10–15 s in, matching
 * the report). The fix: the loading entry's guarantee loop
 * consumes the same arm off the slot's first-frame gate
 * (see FadeArbiter / fireArmedFadeWhenFramed). These tests
 * replay that script — with the player callback NEVER
 * firing — and pin that the stage is never empty.
 */
class SongStartTimelineTest {

    /** A two-slot stage model: the real visibility book and
     *  gate math, with per-slot first-frame uptimes the
     *  script sets as frames "land". Draws are evaluated in
     *  chronological order, as the GL loop evaluates them
     *  (slotAlpha completes a finished fade as a side
     *  effect, exactly as on the render thread). */
    private class Stage {
        val visibility = SlotVisibility(2)
        val arbiter = FadeArbiter()
        private val gateOpenAtMs = longArrayOf(0L, 0L)

        fun frameLands(slot: Int, atMs: Long) {
            gateOpenAtMs[slot] = atMs
        }

        /** The guarantee loop's fire, as the driver runs it:
         *  consume the arm for [slot] once its gate is open. */
        fun guaranteeFires(slot: Int, atMs: Long): Boolean {
            if (!arbiter.isArmedFor(slot)) return false
            if (gateOpenAtMs[slot] <= 0L) return false
            val duration = arbiter.consumeFor(slot) ?: return false
            visibility.beginCrossfade(slot, duration, atMs)
            return true
        }

        fun visible(slot: Int, atMs: Long): Boolean {
            if (!visibility.isEnabled(slot)) return false
            val alpha = visibility.slotAlpha(slot, atMs)
            if (alpha <= 0f) return false
            return SlotFrameGate.alphaFactor(gateOpenAtMs[slot], atMs) > 0f
        }

        fun anyoneVisible(atMs: Long): Boolean =
            visible(0, atMs) || visible(1, atMs)
    }

    @Test
    fun `the no-intro gate - a first line before 2500 ms dances from zero`() {
        assertFalse(DancerActivity.hasIntro(null))
        assertFalse(DancerActivity.hasIntro(2_499L))
        assertTrue(DancerActivity.hasIntro(2_500L))
        assertTrue(DancerActivity.hasIntro(12_000L))
    }

    @Test
    fun `long intro - the invite is on stage for the whole intro even when the player callback never fires`() {
        val firstSungMs = 12_000L // the user's "十几秒" shape
        val stage = Stage()

        // t=0: the song starts; the LRC is still loading, so
        // there is no intro boundary and the phase is
        // DANCING — the figure opens with the dance entry:
        // slot 0 shown singly, its gate closed until the
        // front clip's first frame.
        assertEquals(
            DancerActivity.Phase.DANCING,
            DancerActivity.phase(0L, null, null),
        )
        stage.visibility.showSingleSlot(0)
        assertFalse(stage.anyoneVisible(0L))
        stage.frameLands(0, 600L)
        // The first frame fades in over APPEAR_FADE_MS; by
        // 600 + 250 the dance front stands on stage.
        assertTrue(stage.visible(0, 900L))

        // The LRC lands: the phase flips to INVITING for the
        // whole intro. The invite enters as a dance→special
        // switch onto slot 1 — its fade is ARMED, and (the
        // defect) the incoming player's onRenderedFirstFrame
        // never fires for this load.
        assertEquals(
            DancerActivity.Phase.INVITING,
            DancerActivity.phase(900L, firstSungMs, null),
        )
        assertEquals(
            DancerActivity.Phase.INVITING,
            DancerActivity.phase(11_999L, firstSungMs, null),
        )
        stage.arbiter.arm(1, 500L)
        // The invite's frames DO land (its gate opens via
        // the texture's frame-available signal at 1 400 ms)
        // — but an open gate alone draws nothing: slot 1's
        // alpha is still 0 because the armed fade has not
        // started. This is the v1.1.13 defect state.
        stage.frameLands(1, 1_400L)
        assertFalse(stage.visible(1, 1_400L))
        // (The dance front still covers the stage at this
        // instant — the emptiness begins only when the park
        // step disables it, replayed below.)
        assertTrue(stage.visible(0, 1_400L))

        // THE FIX: the specials entry's guarantee loop sees
        // the arm still pending with the gate open and fires
        // the fade from the driver, BEFORE the park step.
        assertTrue(stage.guaranteeFires(1, 1_400L))
        // Mid-fade both slots are on stage; at its end the
        // invite stands alone as the front.
        assertTrue(stage.visible(1, 1_650L))
        assertEquals(1f, stage.visibility.slotAlpha(1, 1_900L), 0.0f)
        // The park step now disables the outgoing slot — the
        // stage keeps its dancer (this is the step that
        // stranded the v1.1.13 stage: replayed without the
        // guarantee in the companion test below).
        stage.visibility.setEnabled(0, false)
        assertFalse(stage.visible(0, 2_000L))
        assertTrue(stage.visible(1, 2_000L))
        // And the invite holds the stage for the rest of
        // the intro — no empty window anywhere.
        assertTrue(stage.anyoneVisible(6_000L))
        assertTrue(stage.anyoneVisible(11_999L))

        // The first sung line: the phase flips to DANCING
        // and the dance entry retreats over the held invite
        // — front is slot 1, so the fade back to slot 0 is
        // armed; slot 0's gate never closed (the held-frame
        // exception), so the guarantee fires it as soon as
        // the new front is ready (12 300 ms here).
        assertEquals(
            DancerActivity.Phase.DANCING,
            DancerActivity.phase(firstSungMs, firstSungMs, null),
        )
        assertEquals(1, stage.visibility.frontSlot)
        stage.visibility.setEnabled(0, true)
        stage.visibility.setEnabled(1, true)
        stage.arbiter.arm(0, 300L)
        assertTrue(stage.guaranteeFires(0, 12_300L))
        assertTrue(stage.visible(0, 12_600L))
        assertEquals(0, stage.visibility.frontSlot)
        assertTrue(stage.anyoneVisible(13_000L))
    }

    @Test
    fun `long intro without the guarantee - the park step strands the stage (the v1_1_13 defect, pinned)`() {
        val stage = Stage()
        stage.visibility.showSingleSlot(0)
        stage.frameLands(0, 600L)
        assertTrue(stage.visible(0, 900L))
        // The invite arms its fade on slot 1; its frames
        // land (gate opens) but the player callback never
        // fires, and NOBODY consumes the arm.
        stage.arbiter.arm(1, 500L)
        stage.frameLands(1, 1_400L)
        // The park step runs on schedule and disables the
        // outgoing slot...
        stage.visibility.setEnabled(0, false)
        // ...and the stage is EMPTY: slot 0 disabled, slot
        // 1 at alpha 0 behind its unfired fade — for the
        // whole rest of the intro. (On the device this
        // lasted until the dance re-entry at the first
        // sung line.)
        assertFalse(stage.anyoneVisible(2_000L))
        assertFalse(stage.anyoneVisible(6_000L))
        assertFalse(stage.anyoneVisible(11_999L))
        assertTrue(stage.arbiter.isArmedFor(1))
    }

    @Test
    fun `short intro - no invite phase at all, the dance is on stage from the first frame`() {
        val firstSungMs = 1_500L // < MIN_INTRO_MS: no intro
        // The phase is DANCING from position 0 straight
        // through the first line — the no-intro rule.
        for (pos in listOf(0L, 500L, 1_499L, 1_500L, 5_000L)) {
            assertEquals(
                "position $pos must be DANCING",
                DancerActivity.Phase.DANCING,
                DancerActivity.phase(pos, firstSungMs, null),
            )
        }
        val stage = Stage()
        stage.visibility.showSingleSlot(0)
        assertFalse(stage.anyoneVisible(0L))
        stage.frameLands(0, 500L)
        assertTrue(stage.visible(0, 800L))
        assertTrue(stage.anyoneVisible(5_000L))
    }
}
