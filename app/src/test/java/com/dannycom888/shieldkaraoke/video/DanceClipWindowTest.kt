package com.dannycom888.shieldkaraoke.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

/**
 * v1.1.1: the dance-clip play window （连接处停太久 fix).
 *
 * The contract:
 *
 *  - a full-length clip gets the approved splice trims —
 *    start 250 ms in, switch at duration − 1650 ms (of the
 *    ~2 s tail settle only ~350 ms plays);
 *  - the window never drops under [DanceClipWindow
 *    .MIN_WINDOW_MS] on a clip long enough to hold it — the
 *    trims give way first — and never goes negative or past
 *    the clip's end on any input;
 *  - a windowed pass covers exactly the action window in
 *    real clip coordinates: nothing before the start offset,
 *    nothing after the switch point, accents still landing
 *    on whole beats inside the scheduler's speed clamp.
 */
class DanceClipWindowTest {

    @Test
    fun `the splice constants are the approved ones`() {
        assertEquals(250L, DanceClipWindow.START_SKIP_MS)
        assertEquals(1650L, DanceClipWindow.END_TRIM_MS)
        assertEquals(3000L, DanceClipWindow.MIN_WINDOW_MS)
        // Of a 10 s clip's ~2 s settle (from 8000 ms on),
        // the window keeps exactly its first 350 ms.
        val window = DanceClipWindow.windowFor(10_000L)
        assertEquals(350L, window.switchAtMs - 8_000L)
    }

    @Test
    fun `a 10 second clip gets the full trims`() {
        val window = DanceClipWindow.windowFor(10_000L)
        assertEquals(250L, window.startOffsetMs)
        assertEquals(8_350L, window.switchAtMs)
        assertEquals(8_100L, window.lengthMs)
    }

    @Test
    fun `a short clip keeps the minimum window - the trims give way`() {
        // 4 s: the full 1900 ms of trims would leave 2100 ms,
        // under the floor — the tail trim shrinks so the
        // window lands exactly on 3000 ms, head skip intact.
        val four = DanceClipWindow.windowFor(4_000L)
        assertEquals(250L, four.startOffsetMs)
        assertEquals(3_250L, four.switchAtMs)
        assertEquals(3_000L, four.lengthMs)
        // 3.5 s: only 500 ms is trimmable at all; the head
        // skip takes its 250 and the tail trim gets the rest.
        val threeFive = DanceClipWindow.windowFor(3_500L)
        assertEquals(250L, threeFive.startOffsetMs)
        assertEquals(3_250L, threeFive.switchAtMs)
        assertEquals(3_000L, threeFive.lengthMs)
        // 3.1 s: even the head skip shrinks — window still
        // exactly the floor, switch still at the clip's end.
        val threeOne = DanceClipWindow.windowFor(3_100L)
        assertEquals(100L, threeOne.startOffsetMs)
        assertEquals(3_100L, threeOne.switchAtMs)
        assertEquals(3_000L, threeOne.lengthMs)
    }

    @Test
    fun `a clip at or under the floor plays whole`() {
        assertEquals(
            DanceClipWindow.Window(0L, 3_000L),
            DanceClipWindow.windowFor(3_000L),
        )
        assertEquals(
            DanceClipWindow.Window(0L, 2_000L),
            DanceClipWindow.windowFor(2_000L),
        )
        assertEquals(
            DanceClipWindow.Window(0L, 0L),
            DanceClipWindow.windowFor(0L),
        )
    }

    @Test
    fun `the window is never negative and never past the end`() {
        var duration = 0L
        while (duration <= 12_000L) {
            val window = DanceClipWindow.windowFor(duration)
            assertTrue(window.startOffsetMs >= 0L)
            assertTrue(window.startOffsetMs <= window.switchAtMs)
            assertTrue(window.switchAtMs <= duration)
            if (duration > DanceClipWindow.MIN_WINDOW_MS) {
                assertTrue(window.lengthMs >= DanceClipWindow.MIN_WINDOW_MS)
            }
            duration += 137L
        }
        // Degenerate input: no negative window, ever.
        assertEquals(
            DanceClipWindow.Window(0L, 0L),
            DanceClipWindow.windowFor(-100L),
        )
    }

    @Test
    fun `a windowed pass covers only the action window`() {
        val accents = (1..9).map { it.toDouble() }
        val period = 0.5
        val pass = DanceClipWindow.plan(accents, 10.0, period)
        assertTrue(pass.segments.isNotEmpty())
        for (segment in pass.segments) {
            // Nothing plays in the trimmed head stance or
            // past the switch point (duration − 1650 ms).
            assertTrue(segment.clipStartS >= 0.25 - 1e-9)
            assertTrue(segment.clipEndS <= 8.35 + 1e-9)
            // The scheduler's speed clamp still holds.
            assertTrue(segment.speed >= BeatSliceScheduler.MIN_SPEED - 1e-9)
            assertTrue(segment.speed <= BeatSliceScheduler.MAX_SPEED + 1e-9)
        }
        // The pass runs right up to the switch point — the
        // switch fires there, not at the clip's end.
        assertEquals(8.35, pass.segments.last().clipEndS, 1e-9)
        // And it is strictly shorter than the full-clip pass
        // over the same accents: the seam pause is gone
        // because those beats are gone.
        val full = BeatSliceScheduler.plan(accents, 10.0, period)
        assertTrue(pass.totalBeats < full.totalBeats)
        assertEquals(full.totalBeats * period, full.durationS(period), 1e-9)
        assertEquals(pass.totalBeats * period, pass.durationS(period), 1e-9)
    }

    @Test
    fun `a windowed pass over a shipped clip ends at its switch point`() {
        val clip = shippedClips().first { it.name == "dance-u3" }
        val period = 60.0 / 127.0
        val window = DanceClipWindow.windowFor((clip.durationS * 1000).toLong())
        val pass = DanceClipWindow.plan(clip.accentsS, clip.durationS, period)
        assertTrue(pass.segments.isNotEmpty())
        assertEquals(
            window.switchAtMs / 1000.0,
            pass.segments.last().clipEndS,
            1e-6,
        )
        assertTrue(pass.segments.first().clipStartS >= window.startOffsetMs / 1000.0 - 1e-9)
        // The shipped full-clip pass at this tempo is the
        // v1.1.0 pin (21 beats); the windowed pass is shorter.
        val full = BeatSliceScheduler.plan(clip.accentsS, clip.durationS, period)
        assertEquals(21, full.totalBeats)
        assertTrue(pass.totalBeats < full.totalBeats)
        for (segment in pass.segments) {
            assertTrue(abs(segment.speed) > 0.0)
            assertTrue(segment.clipEndS <= window.switchAtMs / 1000.0 + 1e-9)
        }
    }

    @Test
    fun `degenerate plans stay empty`() {
        assertTrue(DanceClipWindow.plan(listOf(1.0), 0.0, 0.5).segments.isEmpty())
        assertTrue(DanceClipWindow.plan(listOf(1.0), 10.0, 0.0).segments.isEmpty())
        assertTrue(DanceClipWindow.plan(listOf(1.0), -1.0, 0.5).segments.isEmpty())
    }

    private fun assetDir(): File {
        val candidates = listOf(
            File("src/main/assets/${AmyVideoPack.ASSET_DIR}"),
            File("app/src/main/assets/${AmyVideoPack.ASSET_DIR}"),
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: throw AssertionError(
                "dancer_video assets not found; tried ${candidates.map { it.absolutePath }}",
            )
    }

    private fun shippedClips(): List<AmyClip> =
        assetDir().listFiles { f -> f.name.endsWith(".accents.json") }
            .orEmpty()
            .map { AmyVideoPack.parseAccentsJson(it.readText()) }
}
