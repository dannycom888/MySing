package com.dannycom888.shieldkaraoke.video

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Rendered-frame watchdog (v1.1.18): the WHEN_DIRTY
 * callback chain can freeze the GL surface on its last
 * frame while the player plays on (the Shield's frozen
 * Amy with video=on and fails=0, 2026-12-26) — the
 * position-based stall check cannot see it. The watchdog
 * reads draw age instead: a full second without a
 * texture-consuming draw while playing is wedged, and
 * recoveries are throttled so a dead surface is nudged,
 * not spun. Never latches: recovery is a render nudge.
 */
class RenderWatchdogTest {

    @Test
    fun freshDrawsNeverRecover() {
        // Video-rate draws (24 fps) and the 33 ms heartbeat
        // floor both sit far under the bound.
        assertFalse(RenderWatchdog.shouldRecover(true, 42L, 10_000L))
        assertFalse(RenderWatchdog.shouldRecover(true, 500L, 10_000L))
        assertFalse(
            RenderWatchdog.shouldRecover(
                true, RenderWatchdog.MAX_DRAW_AGE_MS, 10_000L,
            ),
        )
    }

    @Test
    fun wedgedSurfaceRecoversWhilePlaying() {
        assertTrue(
            RenderWatchdog.shouldRecover(
                true, RenderWatchdog.MAX_DRAW_AGE_MS + 1, 10_000L,
            ),
        )
        assertTrue(RenderWatchdog.shouldRecover(true, 60_000L, 10_000L))
    }

    @Test
    fun pausedSongNeverRecovers() {
        // A paused figure is SUPPOSED to hold its frame.
        assertFalse(RenderWatchdog.shouldRecover(false, 60_000L, 10_000L))
    }

    @Test
    fun recoveriesAreThrottled() {
        // Just recovered: even a still-wedged surface waits
        // out the spacing before the next nudge.
        assertFalse(RenderWatchdog.shouldRecover(true, 60_000L, 0L))
        assertFalse(
            RenderWatchdog.shouldRecover(
                true, 60_000L,
                RenderWatchdog.RECOVERY_SPACING_MS - 1,
            ),
        )
        assertTrue(
            RenderWatchdog.shouldRecover(
                true, 60_000L,
                RenderWatchdog.RECOVERY_SPACING_MS,
            ),
        )
    }
}
