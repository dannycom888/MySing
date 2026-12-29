package com.dannycom888.shieldkaraoke.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Video latch (v1.1.16): one song-video failure costs that
 * song only; two consecutive failures latch the session.
 * A song whose video played fine in between resets the
 * count but never unlatches — the old never-reset latch
 * killed the dancers for the whole run over a single
 * transient stall, and this policy is its replacement.
 */
class VideoLatchTest {

    @Test
    fun startsUnlatchedWithVideoAllowed() {
        val latch = VideoLatch()
        assertEquals(0, latch.consecutiveFailures)
        assertFalse(latch.latched)
        assertNull(latch.lastReason)
        assertTrue(latch.videoAllowed())
    }

    @Test
    fun oneFailureDoesNotLatch() {
        val latch = VideoLatch()
        assertFalse(latch.onFailure("stall"))
        assertEquals(1, latch.consecutiveFailures)
        assertFalse(latch.latched)
        assertTrue(latch.videoAllowed())
    }

    @Test
    fun secondConsecutiveFailureLatches() {
        val latch = VideoLatch()
        latch.onFailure("stall")
        assertTrue(latch.onFailure("decoder error"))
        assertEquals(2, latch.consecutiveFailures)
        assertTrue(latch.latched)
        assertFalse(latch.videoAllowed())
    }

    @Test
    fun successBetweenFailuresPreventsLatch() {
        val latch = VideoLatch()
        latch.onFailure("stall")
        latch.onSongVideoOk()
        assertEquals(0, latch.consecutiveFailures)
        // The next failure is a first failure again, not a
        // second consecutive one.
        assertFalse(latch.onFailure("stall"))
        assertFalse(latch.latched)
        assertTrue(latch.videoAllowed())
    }

    @Test
    fun successDoesNotUnlatch() {
        val latch = VideoLatch()
        latch.onFailure("stall")
        latch.onFailure("stall")
        assertTrue(latch.latched)
        latch.onSongVideoOk()
        assertEquals(0, latch.consecutiveFailures)
        assertTrue(latch.latched)
        assertFalse(latch.videoAllowed())
    }

    @Test
    fun failureReasonIsRecorded() {
        val latch = VideoLatch()
        latch.onFailure("first-frame stall")
        assertEquals("first-frame stall", latch.lastReason)
        latch.onFailure("decoder init failed")
        assertEquals("decoder init failed", latch.lastReason)
        // A healed one-off still leaves its trace for the
        // diagnostics line.
        latch.onSongVideoOk()
        assertEquals("decoder init failed", latch.lastReason)
    }

    @Test
    fun resetClearsEverything() {
        val latch = VideoLatch()
        latch.onFailure("stall")
        latch.onFailure("stall")
        assertTrue(latch.latched)
        latch.reset()
        assertEquals(0, latch.consecutiveFailures)
        assertFalse(latch.latched)
        assertNull(latch.lastReason)
        assertTrue(latch.videoAllowed())
        // And the latch can trip again from a clean slate.
        assertFalse(latch.onFailure("stall"))
        assertTrue(latch.onFailure("stall"))
    }

    // ---- Per-song dedup (v1.1.17) --------------------------

    @Test
    fun songFailureGateCountsOncePerSong() {
        val gate = SongFailureGate()
        assertTrue(gate.shouldCount("songA@1"))
        // Second slot / watchdog / stall in the same song:
        // recorded, never re-counted.
        assertFalse(gate.shouldCount("songA@1"))
        assertFalse(gate.shouldCount("songA@1"))
        // Next song counts again; replaying the same song
        // (new start token) counts again too.
        assertTrue(gate.shouldCount("songB@2"))
        assertTrue(gate.shouldCount("songA@3"))
        // No song on stage: always counts.
        assertTrue(gate.shouldCount(null))
        assertTrue(gate.shouldCount(null))
        gate.reset()
        assertTrue(gate.shouldCount("songA@3"))
    }

    @Test
    fun failureDescribeNamesPhaseSlotClipDancerCodeTier() {
        val f = VideoFailure(
            reason = "error", phase = "dance", slot = 1,
            clip = "dance-fast-03", dancerKey = "modern",
            errorCode = 2001, atUptimeMs = 400_000L,
            counted = true, tier = "full",
        )
        assertEquals(
            "error:dance/s1/dance-fast-03/modern/code2001/full@12s",
            f.describe(12L),
        )
        val dup = f.copy(counted = false)
        assertTrue(dup.describe(3L).contains("/dup@3s"))
    }
}
