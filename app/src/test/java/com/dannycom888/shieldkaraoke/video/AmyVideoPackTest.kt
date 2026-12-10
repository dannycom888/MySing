package com.dannycom888.shieldkaraoke.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v1.0.70: the Amy video pack catalogue — accent-JSON
 * parsing, the shipped pack's completeness, tempo pools and
 * the no-immediate-repeat rotation. The completeness test
 * reads the SHIPPED assets, so a re-pack that drops or
 * breaks a clip fails here before it can fail on the TV.
 *
 * v1.1.0: the pack is the redo-v2 set — 22 dance clips from
 * the user's final Amy line (20 fast + 2 slow by measured
 * pace), the invite and celebrate specials, and the idle
 * still. The two group clips ship beside the catalogue
 * (no accent JSONs; AmyVideoPack's group asset paths name
 * them) and are not catalogue entries.
 */
class AmyVideoPackTest {

    private fun assetDir(): File {
        val candidates = listOf(
            File("src/main/assets/${AmyVideoPack.ASSET_DIR}"),
            File("app/src/main/assets/${AmyVideoPack.ASSET_DIR}"),
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: throw AssertionError("amy_video assets not found; tried ${candidates.map { it.absolutePath }}")
    }

    private fun shippedClips(): List<AmyClip> =
        assetDir().listFiles { f -> f.name.endsWith(".accents.json") }
            .orEmpty()
            .map { AmyVideoPack.parseAccentsJson(it.readText()) }
            .sortedBy { it.name }

    @Test
    fun `parses the packaged accent json shape`() {
        // fast-01's packaged JSON, verbatim shape (the
        // pipeline's own fields, extras included).
        val clip = AmyVideoPack.parseAccentsJson(
            """
            {
             "clip": "fast-01",
             "group": "fast",
             "fps": 24,
             "frames": 236,
             "duration_s": 9.833,
             "accents": [1.0, 1.458, 2.0],
             "accent_count": 3,
             "implied_bpm": 115.3,
             "method": "frame-difference energy"
            }
            """.trimIndent(),
        )
        assertEquals("fast-01", clip.name)
        assertEquals("fast", clip.group)
        assertEquals("dancer_video/fast-01.mp4", clip.assetPath)
        assertEquals(9.833, clip.durationS, 1e-9)
        assertEquals(listOf(1.0, 1.458, 2.0), clip.accentsS)
        assertEquals(115.3, clip.impliedBpm, 1e-9)
        // A JSON without the v1.0.72 figure fields parses
        // with the neutral defaults (no measured height,
        // no scaling).
        assertEquals(0.0, clip.figureHeight, 1e-9)
        assertEquals(1.0, clip.figureScale, 1e-9)
    }

    @Test
    fun `every clip carries a figure scale landing on the common anchor`() {
        // v1.0.72: the pack's clips were shot at figure
        // heights spanning 0.70–0.88 of the frame (measured,
        // tools/measure_figure_scales.py). Each packaged
        // JSON carries its measured height and the playback
        // factor that normalizes it; height × scale must be
        // the pack's ONE anchor within 1% for every dance
        // clip, or chaining changes Amy's size mid-song.
        // v1.0.80 (pack2): the anchor is the frozen stage
        // constant 0.6338 — the original pack2 idle's
        // measured figure height, frozen at wave 52 when
        // idle itself was re-shot; idle now carries its own
        // scale (0.9981) like every other clip instead of
        // being the anchor source at exactly 1.0.
        val clips = shippedClips()
        val idle = clips.first { it.name == AmyVideoPack.SPECIAL_IDLE }
        assertTrue("idle figure height missing", idle.figureHeight > 0.0)
        val anchor = 0.6338
        for (clip in clips) {
            assertTrue("${clip.name} figure height missing", clip.figureHeight > 0.0)
            assertTrue(
                "${clip.name} figure scale out of range: ${clip.figureScale}",
                clip.figureScale in 0.5..1.5,
            )
            val implied = clip.figureHeight * clip.figureScale
            assertTrue(
                "${clip.name} implied on-stage height $implied vs anchor $anchor (>1% off)",
                kotlin.math.abs(implied - anchor) <= 0.01 * anchor,
            )
        }
        assertEquals(22, clips.count { it.group != AmyVideoPack.GROUP_SPECIAL })
    }

    @Test
    fun `the shipped pack is complete - 26 clips in their groups`() {
        val clips = shippedClips()
        assertEquals(26, clips.size)
        // v1.1.0 (the redo-v2 pack): the 22 dance clips of
        // the user's final Amy line — 20 fast + 2 slow by
        // measured pace (dance-m1 at 84.7 and dance-u17 at
        // 96.0 are the slow pair) — plus the specials.
        // v1.1.4 adds a fourth special: the clap loop.
        assertEquals(20, clips.count { it.group == AmyVideoPack.GROUP_FAST })
        assertEquals(2, clips.count { it.group == AmyVideoPack.GROUP_SLOW })
        assertEquals(4, clips.count { it.group == AmyVideoPack.GROUP_SPECIAL })
        for (special in listOf("invite", "celebrate", "idle", "clap")) {
            assertNotNull("missing special $special", AmyVideoPack.special(clips, special))
        }
        // The frame era's combo special stays retired; the
        // group clips are NOT catalogue entries either.
        assertNull(AmyVideoPack.special(clips, "combo"))
        for (clip in clips) {
            // Every redo-v2 master is exactly 240 frames at
            // 24 fps = 10.0 s, packaged untrimmed (the
            // bookend splice is IN the masters). Two
            // exceptions: the idle still is a 4.0 s loop of
            // the invite's first frame, and the v1.1.4 clap
            // loop is a 1.083 s seamless cycle cut from the
            // celebrate master.
            if (clip.name == AmyVideoPack.SPECIAL_IDLE) {
                assertTrue("${clip.name} duration", clip.durationS >= 3.9 && clip.durationS <= 4.1)
            } else if (clip.name == AmyVideoPack.SPECIAL_CLAP) {
                assertTrue("${clip.name} duration", clip.durationS >= 1.0 && clip.durationS <= 1.2)
            } else {
                assertTrue("${clip.name} duration", clip.durationS >= 9.9 && clip.durationS <= 10.1)
            }
            assertTrue(
                "${clip.name} mp4 missing",
                File(assetDir(), "${clip.name}.mp4").isFile,
            )
            val sorted = clip.accentsS.sorted()
            assertEquals("${clip.name} accents not ascending", sorted, clip.accentsS)
            for (accent in clip.accentsS) {
                assertTrue("${clip.name} accent $accent outside the clip", accent > 0.0 && accent < clip.durationS)
            }
            if (clip.group != AmyVideoPack.GROUP_SPECIAL) {
                assertTrue("${clip.name} has too few accents", clip.accentsS.size >= 5)
                assertTrue("${clip.name} has no implied tempo", clip.impliedBpm > 0.0)
            }
        }
    }

    @Test
    fun `the dance pool is the ratio-eligible set across both groups`() {
        // v1.0.79 (the user's ruling): no hard fast/slow
        // split — a clip serves a song when the speed it
        // would play at (song tempo over the clip's implied
        // tempo) sits inside the scheduler's 0.7–1.6 guard.
        val clips = shippedClips()
        // v1.1.0 pack: the 22 clips' measured paces run
        // 84.7–160.0, so at 120 BPM every one of them sits
        // inside the guard (worst ratios: dance-m1 at 1.42,
        // the 160.0 trio at 0.75) — the mid-tempo pool is
        // the whole set, drawn from BOTH groups.
        val mid = AmyVideoPack.dancePool(clips, 120.0)
        assertEquals(22, mid.size)
        assertTrue(mid.all { AmyVideoPack.tempoEligible(it, 120.0) })
        assertTrue(mid.any { it.group == AmyVideoPack.GROUP_FAST })
        assertTrue(mid.any { it.group == AmyVideoPack.GROUP_SLOW })
        // The guard band edges are inclusive: a clip whose
        // implied tempo makes the ratio exactly 0.7 or
        // exactly 1.6 still serves.
        fun synthetic(name: String, implied: Double) =
            AmyClip(name, "fast", "amy_video/$name.mp4", 10.0, listOf(1.0), implied)
        val edge = synthetic("edge", 100.0)
        assertTrue(AmyVideoPack.tempoEligible(edge, 160.0))
        assertTrue(AmyVideoPack.tempoEligible(edge, 70.0))
        assertTrue(!AmyVideoPack.tempoEligible(edge, 161.0))
        assertTrue(!AmyVideoPack.tempoEligible(edge, 69.0))
        // A clip with no measured tempo never qualifies on
        // ratio (it can still dance via the widened pool).
        assertTrue(!AmyVideoPack.tempoEligible(synthetic("unmeasured", 0.0), 120.0))
    }

    @Test
    fun `a 171 bpm song excludes the out-of-ratio slow clips`() {
        // The 《惊雷》 pin, re-measured on the v1.1.0 pack:
        // at 171.4 the clips whose implied tempo puts them
        // out of the guard band sit out — dance-m1 (84.7,
        // ratio 2.02), dance-u17 (96.0, ratio 1.79) and
        // dance-u12 (102.9, ratio 1.67). Both slow-group
        // clips are among them, so no slow-group clip
        // serves at this tempo — the rule judges measured
        // pace, not the group label.
        val clips = shippedClips()
        val pool = AmyVideoPack.dancePool(clips, 171.4)
        assertEquals(19, pool.size)
        assertTrue(pool.none { it.name in listOf("dance-m1", "dance-u17", "dance-u12") })
        assertTrue(pool.none { it.group == AmyVideoPack.GROUP_SLOW })
        // The nearest fast clip inside the band serves:
        // dance-u10 (110.8, ratio 1.55).
        assertTrue(pool.any { it.name == "dance-u10" })
        // The rule itself, independent of today's pack: a
        // slow-group clip at implied 75 needs 2.28× at
        // 171.4 — out.
        val slow75 = AmyClip("slow-75", "slow", "dancer_video/slow-75.mp4", 10.0, listOf(1.0), 75.0)
        assertTrue(!AmyVideoPack.tempoEligible(slow75, 171.4))
    }

    @Test
    fun `no clip is excluded - every dance clip serves at its own tempo`() {
        // The rotation denylist stays empty (the v1.0.81
        // ruling lifted the last exclusions, and the
        // v1.1.0 pack was audited clip by clip by the user
        // during production): at a song of exactly its own
        // measured pace (ratio 1.0), every shipped dance
        // clip is in its pool.
        val clips = shippedClips()
        assertTrue(AmyVideoPack.EXCLUDED_FROM_ROTATION.isEmpty())
        val dance = clips.filter { it.group != AmyVideoPack.GROUP_SPECIAL }
        assertEquals(22, dance.size)
        for (clip in dance) {
            val pool = AmyVideoPack.dancePool(clips, clip.impliedBpm)
            assertTrue(
                "${clip.name} must serve at its own tempo ${clip.impliedBpm}",
                pool.any { it.name == clip.name },
            )
        }
    }

    @Test
    fun `pool rebuild is decided by the measured tempo changing the eligible set`() {
        // v1.0.76: an uncached song starts dancing in the
        // set the default tempo implies; when the
        // measurement lands, the walk is rebuilt ONLY if
        // the measured tempo's eligible set differs.
        // v1.1.0 pack numbers: at 120 BPM all 22 clips are
        // eligible; 121 qualifies exactly the same set;
        // 171.4 drops the three slowest.
        val clips = shippedClips()
        val defaultPool = AmyVideoPack.dancePool(clips, 120.0)
        assertEquals(22, defaultPool.size)
        // The reported case: default-tempo set, the song
        // measures fast -> rebuild.
        assertTrue(AmyVideoPack.poolNeedsRebuild(clips, defaultPool, 171.4))
        // A measurement that implies the SAME set rebuilds
        // nothing.
        assertTrue(!AmyVideoPack.poolNeedsRebuild(clips, defaultPool, 121.0))
        assertTrue(!AmyVideoPack.poolNeedsRebuild(clips, defaultPool, 120.0))
        // A fast start is not rebuilt by another value with
        // the same set, and IS rebuilt by a slow one.
        val fastPool = AmyVideoPack.dancePool(clips, 171.4)
        assertTrue(!AmyVideoPack.poolNeedsRebuild(clips, fastPool, 171.4))
        assertTrue(AmyVideoPack.poolNeedsRebuild(clips, fastPool, 85.7))
    }

    @Test
    fun `pool widens instead of emptying and a widened pool rebuilds nothing`() {
        // At a tempo no clip can reach, dancePool widens
        // to every non-excluded dance clip rather than
        // serving an empty stage; the widened pool equals
        // itself at any other unreachable tempo, so no
        // spurious rebuild follows.
        val clips = shippedClips()
        val widened = AmyVideoPack.dancePool(clips, 300.0)
        // All 22 dance clips (the exclusion list is empty).
        assertEquals(22, widened.size)
        assertTrue(widened.none { it.name in AmyVideoPack.EXCLUDED_FROM_ROTATION })
        assertTrue(!AmyVideoPack.poolNeedsRebuild(clips, widened, 310.0))
        // With no dance clips at all there is nothing to
        // rebuild to.
        val specialsOnly = clips.filter { it.group == AmyVideoPack.GROUP_SPECIAL }
        assertTrue(AmyVideoPack.dancePool(specialsOnly, 120.0).isEmpty())
        assertTrue(!AmyVideoPack.poolNeedsRebuild(specialsOnly, emptyList(), 171.4))
    }

    @Test
    fun `rebuild leads with a fresh pick while the intro is still showing`() {
        // v1.0.79: when the measured tempo lands during the
        // intro, nothing from the old walk has been loaded —
        // the rebuilt rotation must start from the new pool,
        // not from the old walk's next clip (the v1.0.76
        // anchor), or the song's first dance pass is
        // guaranteed to come from the old pool.
        fun synthetic(name: String, group: String, implied: Double) =
            AmyClip(name, group, "amy_video/$name.mp4", 10.0, listOf(1.0), implied)
        val oldPool = listOf(
            synthetic("s1", "slow", 50.0),
            synthetic("s2", "slow", 55.0),
            synthetic("s3", "slow", 60.0),
        )
        val newPool = listOf(
            synthetic("f1", "fast", 170.0),
            synthetic("f2", "fast", 150.0),
        )
        val oldWalk = DanceRotation(oldPool, oldPool[0]) { it }
        val first = AmyVideoPack.rebuildFirstClip(
            newPool, oldWalk, introShowing = true,
            measuredBpm = 171.4, lastClipName = null, rotation = 0,
        )!!
        // The fresh pick is the new pool's tempo fit (f1,
        // implied 170), NOT the old walk's next clip (s2).
        assertEquals("f1", first.name)
        assertNotEquals(oldWalk.peekNext()!!.name, first.name)
    }

    @Test
    fun `rebuild keeps the loaded handoff clip once the dance has entered`() {
        // Mid-dance, the old walk's next clip is already on
        // the preload player and plays at the next boundary
        // whatever the rotation says — the rebuilt rotation
        // leads with it so the bookkeeping stays aligned.
        fun synthetic(name: String, group: String, implied: Double) =
            AmyClip(name, group, "amy_video/$name.mp4", 10.0, listOf(1.0), implied)
        val oldPool = listOf(
            synthetic("s1", "slow", 50.0),
            synthetic("s2", "slow", 55.0),
            synthetic("s3", "slow", 60.0),
        )
        val newPool = listOf(
            synthetic("f1", "fast", 170.0),
            synthetic("f2", "fast", 150.0),
        )
        val oldWalk = DanceRotation(oldPool, oldPool[0]) { it }
        val first = AmyVideoPack.rebuildFirstClip(
            newPool, oldWalk, introShowing = false,
            measuredBpm = 171.4, lastClipName = null, rotation = 0,
        )!!
        assertEquals(oldWalk.peekNext()!!.name, first.name)
        // A one-clip walk has no peek: the handoff is its
        // current clip.
        val single = DanceRotation(listOf(oldPool[0]), oldPool[0]) { it }
        val firstSingle = AmyVideoPack.rebuildFirstClip(
            newPool, single, introShowing = false,
            measuredBpm = 171.4, lastClipName = null, rotation = 0,
        )!!
        assertEquals(oldPool[0].name, firstSingle.name)
        // Intro with an empty new pool falls back to the
        // handoff rather than rebuilding to nothing.
        val firstFallback = AmyVideoPack.rebuildFirstClip(
            emptyList(), oldWalk, introShowing = true,
            measuredBpm = 171.4, lastClipName = null, rotation = 0,
        )!!
        assertEquals(oldWalk.peekNext()!!.name, firstFallback.name)
    }

    @Test
    fun `pick rotates through the pool and never repeats the last clip`() {
        val clips = shippedClips()
        val pool = AmyVideoPack.dancePool(clips, 120.0)
        val picks = (0 until 10).map { rotation ->
            AmyVideoPack.pickNext(pool, 120.0, null, rotation)!!.name
        }
        assertTrue("rotation barely moved: $picks", picks.toSet().size >= 3)
        // Rotation 0 takes a best-fitting clip (implied tempo
        // closest to the song's).
        val first = AmyVideoPack.pickNext(pool, 120.0, null, 0)!!
        val bestDistance = pool.minOf { kotlin.math.abs(it.impliedBpm - 120.0) }
        assertEquals(bestDistance, kotlin.math.abs(first.impliedBpm - 120.0), 1e-9)
        // The same rotation with the last clip named moves on.
        val next = AmyVideoPack.pickNext(pool, 120.0, first.name, 0)!!
        assertNotEquals(first.name, next.name)
        // Degenerate pools behave.
        assertNull(AmyVideoPack.pickNext(emptyList(), 120.0, null, 0))
        val single = AmyVideoPack.pickNext(listOf(first), 120.0, first.name, 0)
        assertEquals(first.name, single!!.name)
    }

    @Test
    fun `chain walks the pool in order wraps and never repeats`() {
        // v1.0.71: inside a song the dance chains through
        // the pool at pass boundaries.
        fun clip(name: String) = AmyClip(name, "fast", "amy_video/$name.mp4", 10.0, listOf(1.0), 120.0)
        val pool = listOf(clip("a"), clip("b"), clip("c"))
        assertEquals("b", AmyVideoPack.chainNext(pool, "a")!!.name)
        assertEquals("c", AmyVideoPack.chainNext(pool, "b")!!.name)
        // Wraps at the end — a long song cycles the group.
        assertEquals("a", AmyVideoPack.chainNext(pool, "c")!!.name)
        // A full cycle visits every clip and never lands on
        // the clip that just played.
        var current = "a"
        val visited = mutableListOf<String>()
        repeat(6) {
            val next = AmyVideoPack.chainNext(pool, current)!!
            assertNotEquals(current, next.name)
            visited += next.name
            current = next.name
        }
        assertEquals(setOf("a", "b", "c"), visited.toSet())
        // Degenerate pools: nothing to chain to.
        assertNull(AmyVideoPack.chainNext(listOf(clip("a")), "a"))
        assertNull(AmyVideoPack.chainNext(emptyList(), "a"))
        assertNull(AmyVideoPack.chainNext(pool, "missing"))
    }

    @Test
    fun `rotation exhausts the whole pool before any clip repeats`() {
        // v1.0.73: shuffle-with-exhaustion — the user's
        // ruling is that the pool's clips are enough for
        // one song IF the walk actually visits them all.
        // Identity shuffle keeps the arithmetic transparent:
        // cycle 1 is the pick followed by the pool in order,
        // cycle 2 is the pool in order again.
        val clips = shippedClips()
        val pool = AmyVideoPack.dancePool(clips, 120.0)
        val pick = pool.first()
        val rotation = DanceRotation(pool, pick) { it }
        assertEquals(pick.name, rotation.current().name)
        val firstCycle = mutableListOf(rotation.current().name)
        repeat(pool.size - 1) { firstCycle += rotation.advance().name }
        assertEquals(
            "cycle 1 must visit every clip exactly once",
            pool.map { it.name }.toSet(), firstCycle.toSet(),
        )
        assertEquals(pool.size, firstCycle.size)
        // The seam: cycle 2 also covers the pool, and its
        // first clip is not the one that just played.
        val secondCycle = mutableListOf(rotation.advance().name)
        assertNotEquals(firstCycle.last(), secondCycle.first())
        repeat(pool.size - 1) { secondCycle += rotation.advance().name }
        assertEquals(pool.map { it.name }.toSet(), secondCycle.toSet())
    }

    @Test
    fun `rotation peekNext always names the clip advance lands on`() {
        // The driver preloads peekNext and swaps to it at
        // the boundary — the two must never disagree,
        // including across the cycle seam.
        val clips = shippedClips()
        val pool = AmyVideoPack.dancePool(clips, 80.0)
        val rotation = DanceRotation(pool, pool[3]) { it.reversed() }
        repeat(pool.size * 2 + 1) {
            val peeked = rotation.peekNext()
            assertNotNull(peeked)
            assertEquals(peeked!!.name, rotation.advance().name)
            assertEquals(peeked.name, rotation.current().name)
        }
        // Degenerate pools: nothing to rotate to.
        val single = DanceRotation(listOf(pool[0]), pool[0]) { it }
        assertNull(single.peekNext())
        assertEquals(pool[0].name, single.advance().name)
        // Two clips simply alternate, seam included.
        val pair = DanceRotation(pool.take(2), pool[0]) { it }
        assertEquals(pool[1].name, pair.advance().name)
        assertEquals(pool[0].name, pair.advance().name)
        assertEquals(pool[1].name, pair.advance().name)
    }

    @Test
    fun `rotation never repeats any of the last three across the cycle seam`() {
        // v1.1.0's last-3 rule with the REAL shuffle: over
        // three full cycles, no play may repeat any of the
        // three plays immediately before it — within a
        // cycle distinctness gives this for free; the seam
        // guard in DanceRotation extends it across cycles.
        val clips = shippedClips()
        val pool = AmyVideoPack.dancePool(clips, 120.0)
        val rotation = DanceRotation(pool, pool.first())
        val played = mutableListOf(rotation.current().name)
        repeat(pool.size * 3) { played += rotation.advance().name }
        for (i in 3 until played.size) {
            assertTrue(
                "${played[i]} repeats within the last 3 plays at index $i",
                played[i] !in played.subList(i - 3, i),
            )
        }
        // And each cycle still exhausts the pool.
        for (cycle in 0 until 3) {
            val slice = played.subList(cycle * pool.size, (cycle + 1) * pool.size)
            assertEquals(pool.map { it.name }.toSet(), slice.toSet())
        }
    }

    @Test
    fun `special finds clips by name and nothing else`() {
        val clips = shippedClips()
        assertEquals("invite", AmyVideoPack.special(clips, "invite")!!.name)
        assertEquals("celebrate", AmyVideoPack.special(clips, "celebrate")!!.name)
        assertEquals("idle", AmyVideoPack.special(clips, "idle")!!.name)
        // v1.1.4: the clap loop is a special again — the
        // outro's clap-only phase plays it.
        assertEquals("clap", AmyVideoPack.special(clips, "clap")!!.name)
        // A dance clip's name is not a special.
        assertNull(AmyVideoPack.special(clips, "dance-u3"))
        assertNull(AmyVideoPack.special(clips, "missing"))
    }
}
