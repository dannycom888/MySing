package com.dannycom888.shieldkaraoke.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.1.14: the armed-fade fire decision (see FadeArbiter —
 * the song-start invite defect: the stage stood empty for
 * the whole intro because the armed fade's only consumer
 * was the incoming player's onRenderedFirstFrame, which
 * does not re-fire for the item that replaced the dance
 * preload on the same player). The arbiter's law is
 * exactly-once: whichever signal consumes first — the
 * player callback or the driver guarantee — fires the
 * fade; every other consumer finds nothing.
 */
class FadeArbiterTest {

    @Test
    fun `nothing armed consumes nothing`() {
        val arbiter = FadeArbiter()
        assertEquals(-1, arbiter.armedSlot)
        assertFalse(arbiter.isArmedFor(0))
        assertFalse(arbiter.isArmedFor(1))
        assertNull(arbiter.consumeFor(0))
        assertNull(arbiter.consumeFor(1))
    }

    @Test
    fun `the first consumer fires the fade exactly once`() {
        val arbiter = FadeArbiter()
        arbiter.arm(1, 500L)
        assertTrue(arbiter.isArmedFor(1))
        // The fast path (player callback) consumes...
        assertEquals(500L, arbiter.consumeFor(1))
        // ...and the guarantee loop, arriving later, finds
        // the arm gone — the fade cannot fire twice.
        assertFalse(arbiter.isArmedFor(1))
        assertNull(arbiter.consumeFor(1))
        assertEquals(-1, arbiter.armedSlot)
    }

    @Test
    fun `the guarantee can be the first consumer`() {
        val arbiter = FadeArbiter()
        arbiter.arm(0, 300L)
        // The driver guarantee consumes (the callback never
        // fired for this load)...
        assertEquals(300L, arbiter.consumeFor(0))
        // ...and the callback, arriving late, is a no-op.
        assertNull(arbiter.consumeFor(0))
    }

    @Test
    fun `a consume for the other slot leaves the arm in place`() {
        val arbiter = FadeArbiter()
        arbiter.arm(1, 500L)
        assertNull(arbiter.consumeFor(0))
        assertTrue(arbiter.isArmedFor(1))
        assertEquals(500L, arbiter.consumeFor(1))
    }

    @Test
    fun `a new arm replaces the previous one`() {
        val arbiter = FadeArbiter()
        arbiter.arm(1, 500L)
        arbiter.arm(0, 1800L)
        assertFalse(arbiter.isArmedFor(1))
        assertTrue(arbiter.isArmedFor(0))
        assertNull(arbiter.consumeFor(1))
        assertEquals(1800L, arbiter.consumeFor(0))
    }

    @Test
    fun `disarm drops the fade without firing it`() {
        val arbiter = FadeArbiter()
        arbiter.arm(1, 500L)
        arbiter.disarm()
        assertFalse(arbiter.isArmedFor(1))
        assertNull(arbiter.consumeFor(1))
    }
}
