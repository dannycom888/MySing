package com.dannycom888.shieldkaraoke.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.1.20: the code1004 (ERROR_CODE_FAILED_RUNTIME_CHECK)
 * in-segment recovery policy — the Shield evidence was the
 * group invite and both WALL-E slots dying with code1004
 * at transitions while the same clips play fine elsewhere.
 */
class VideoErrorRecoveryTest {

    @Test
    fun `runtime-check errors retry in place up to the bound`() {
        assertEquals(
            1,
            VideoErrorRecovery.retryAttempts(1004, attemptsUsed = 0, Long.MAX_VALUE),
        )
        assertEquals(
            2,
            VideoErrorRecovery.retryAttempts(1004, attemptsUsed = 1, sinceLastErrorMs = 900),
        )
        // Burst exhausted: the error is reported as a failure.
        assertNull(
            VideoErrorRecovery.retryAttempts(1004, attemptsUsed = 2, sinceLastErrorMs = 900),
        )
    }

    @Test
    fun `other error codes never retry`() {
        // IO / decoder-init / unspecified errors are not the
        // transition race; they report immediately as before.
        assertNull(VideoErrorRecovery.retryAttempts(2000, 0, Long.MAX_VALUE))
        assertNull(VideoErrorRecovery.retryAttempts(4001, 0, Long.MAX_VALUE))
        assertNull(VideoErrorRecovery.retryAttempts(null, 0, Long.MAX_VALUE))
    }

    @Test
    fun `a clean stretch earns fresh retries`() {
        // Played fine for over the burst window, then a new
        // transition race: attempts reset instead of latching
        // the player into report-on-first-error forever.
        assertEquals(
            1,
            VideoErrorRecovery.retryAttempts(
                1004,
                attemptsUsed = VideoErrorRecovery.MAX_RETRIES,
                sinceLastErrorMs = VideoErrorRecovery.BURST_WINDOW_MS + 1,
            ),
        )
    }

    @Test
    fun `slot retries are staggered and land inside the segment`() {
        val slot0 = VideoErrorRecovery.retryDelayMs(retryIndex = 0, slot = 0)
        val slot1 = VideoErrorRecovery.retryDelayMs(retryIndex = 0, slot = 1)
        assertTrue(slot1 > slot0)
        // Worst case (second retry, slot 1) still lands well
        // inside a 10 s ceremony segment / dance pass.
        assertTrue(
            VideoErrorRecovery.retryDelayMs(
                retryIndex = VideoErrorRecovery.MAX_RETRIES - 1,
                slot = 1,
            ) < 2_000L,
        )
    }
}
