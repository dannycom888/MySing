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
    fun `transient decoder errors retry, format verdicts do not`() {
        // v1.1.21: the Shield group invite died code4001
        // (decoder init failed) on v1.1.20 and hid the
        // segment — the decoding family's transient codes
        // retry like 1004.
        for (code in listOf(4000, 4001, 4002, 4003)) {
            assertEquals(
                1,
                VideoErrorRecovery.retryAttempts(code, 0, Long.MAX_VALUE),
            )
        }
        // Format exceeds capabilities / unsupported: a
        // rebuild replays the same verdict; report at once.
        assertNull(VideoErrorRecovery.retryAttempts(4004, 0, Long.MAX_VALUE))
        assertNull(VideoErrorRecovery.retryAttempts(4005, 0, Long.MAX_VALUE))
        // IO / unspecified still report immediately.
        assertNull(VideoErrorRecovery.retryAttempts(2000, 0, Long.MAX_VALUE))
        assertNull(VideoErrorRecovery.retryAttempts(null, 0, Long.MAX_VALUE))
    }

    @Test
    fun `recovery seek adds the recovery time back`() {
        // Solo special: error at 3.0 s, 900 ms recovery at
        // speed 1.0 — resume at 3.9 s, not 3.0 s.
        assertEquals(
            3_900L,
            VideoErrorRecovery.recoverySeekMs(
                positionMs = 3_000, elapsedMs = 900, speed = 1f,
                durationMs = 10_000, looping = false,
            ),
        )
        // Speed scales the advance; paused recovery (0
        // elapsed from the caller) resumes in place.
        assertEquals(
            4_200L,
            VideoErrorRecovery.recoverySeekMs(
                positionMs = 3_000, elapsedMs = 1_000, speed = 1.2f,
                durationMs = 10_000, looping = false,
            ),
        )
        assertEquals(
            3_000L,
            VideoErrorRecovery.recoverySeekMs(
                positionMs = 3_000, elapsedMs = 0, speed = 1f,
                durationMs = 10_000, looping = false,
            ),
        )
        // Looping group clip wraps; non-looping clamps at
        // the end; unknown duration stays unclamped.
        assertEquals(
            500L,
            VideoErrorRecovery.recoverySeekMs(
                positionMs = 9_000, elapsedMs = 1_500, speed = 1f,
                durationMs = 10_000, looping = true,
            ),
        )
        assertEquals(
            10_000L,
            VideoErrorRecovery.recoverySeekMs(
                positionMs = 9_000, elapsedMs = 1_500, speed = 1f,
                durationMs = 10_000, looping = false,
            ),
        )
        assertEquals(
            10_500L,
            VideoErrorRecovery.recoverySeekMs(
                positionMs = 9_000, elapsedMs = 1_500, speed = 1f,
                durationMs = -9_223_372_036_854_775_807L, looping = true,
            ),
        )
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
