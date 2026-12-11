package com.dannycom888.shieldkaraoke.video

import com.dannycom888.shieldkaraoke.state.DancerKeys
import com.dannycom888.shieldkaraoke.ui.FigureNorm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.imageio.ImageIO

/**
 * Reproduction drive for the 2026-12-11 device report
 * "一选择汉娜整个程序闪退" (v1.1.11 + packs 1.3, Galaxy
 * Note10+): selecting Hannah for a song killed the whole
 * app. Off-device, the closest proxy is to run the EXACT
 * pure logic the tap flows through — catalogue parse,
 * tempo pool, pick, rotation, per-dancer join-law pass
 * planning, sizing, and the v1.1.11 picker-portrait
 * normalization — over the REAL shipped data of all three
 * dancers (Amy's built-in catalogue and both packs), swept
 * across song tempos and rotation counts. Any data-driven
 * throw, degenerate plan or non-finite placement in
 * Hannah's (or Xiuying's) data surfaces here; a clean run
 * is the evidence that the fault is NOT in the data or the
 * pure playback math, and lives in the Android-runtime
 * layer instead (see the v1.1.12 BUILD_REPORT entry).
 */
class PackPlaybackPathReproTest {

    private fun firstDir(vararg paths: String): File =
        paths.map { File(it) }.firstOrNull { it.isDirectory }
            ?: throw AssertionError("none of ${paths.toList()} exists")

    private fun catalogue(dir: File): List<AmyClip> =
        dir.listFiles { f -> f.name.endsWith(".accents.json") }
            .orEmpty()
            .map { AmyVideoPack.parseAccentsJson(it.readText()) }
            .sortedBy { it.name }

    private fun dancers(): List<Triple<String, File, File>> {
        val amyDir = firstDir(
            "src/main/assets/${AmyVideoPack.ASSET_DIR}",
            "app/src/main/assets/${AmyVideoPack.ASSET_DIR}",
        )
        val amyPortrait = listOf(
            File("src/main/res/drawable-nodpi/dancer_modern_woman.png"),
            File("app/src/main/res/drawable-nodpi/dancer_modern_woman.png"),
        ).first { it.isFile }
        val xiuyingDir = firstDir(
            "../pack-xiuying/src/main/assets/${AmyVideoPack.ASSET_DIR}",
            "pack-xiuying/src/main/assets/${AmyVideoPack.ASSET_DIR}",
        )
        val hannahDir = firstDir(
            "../pack-hannah/src/main/assets/${AmyVideoPack.ASSET_DIR}",
            "pack-hannah/src/main/assets/${AmyVideoPack.ASSET_DIR}",
        )
        return listOf(
            Triple(DancerKeys.MODERN, amyDir, amyPortrait),
            Triple(
                DancerKeys.ANCIENT, xiuyingDir,
                File(xiuyingDir.parentFile, "picker.png"),
            ),
            Triple(
                DancerKeys.ANCIENT_GIRL, hannahDir,
                File(hannahDir.parentFile, "picker.png"),
            ),
        )
    }

    @Test
    fun `every dancer's real catalogue survives the full selection path`() {
        val bpms = listOf(45.0, 55.0, 65.0, 71.0, 84.0, 96.0, 110.0, 120.0, 132.0, 144.0, 160.0, 180.0)
        for ((key, dir, _) in dancers()) {
            val clips = catalogue(dir)
            assertTrue("$key: catalogue must not be empty", clips.isNotEmpty())
            // The specials startSong and the stage resolve by
            // name for every song: all four must exist.
            for (special in listOf(
                AmyVideoPack.SPECIAL_INVITE, AmyVideoPack.SPECIAL_CELEBRATE,
                AmyVideoPack.SPECIAL_CLAP, AmyVideoPack.SPECIAL_IDLE,
            )) {
                assertNotNull(
                    "$key: missing special $special",
                    AmyVideoPack.special(clips, special),
                )
            }
            val law = DanceJoinLaw.forDancer(key)
            for (bpm in bpms) {
                val beatPeriodS = 60.0 / bpm
                val pool = AmyVideoPack.dancePool(clips, bpm)
                assertTrue("$key@$bpm: dance pool empty", pool.isNotEmpty())
                // Every pooled clip must plan a real pass
                // under this dancer's join law at this tempo.
                for (clip in pool) {
                    val plan = DanceClipWindow.plan(
                        clip.accentsS, clip.durationS, beatPeriodS, law,
                    )
                    assertTrue(
                        "$key@$bpm: empty plan for ${clip.name}",
                        plan.segments.isNotEmpty(),
                    )
                    for (segment in plan.segments) {
                        assertTrue(
                            "$key@$bpm: non-finite speed in ${clip.name}",
                            segment.speed.isFinite() && segment.speed > 0.0,
                        )
                    }
                    // The sizing law the GL slots read.
                    assertTrue(
                        "$key: non-positive dance slot scale for ${clip.name}",
                        AmyVideoSizing.danceSlotScale(clip) > 0f,
                    )
                }
                // The pick + rotation startSong builds, walked
                // through two full cycles per rotation offset.
                for (rotation in 0..pool.size) {
                    val pick = AmyVideoPack.pickNext(pool, bpm, null, rotation)
                        ?: throw AssertionError("$key@$bpm: pickNext null at rotation $rotation")
                    repeat(3) {
                        val walk = DanceRotation(pool, pick)
                        var current = walk.current()
                        assertEquals(pick.name, current.name)
                        repeat(pool.size * 2) {
                            current = walk.advance()
                            assertTrue(
                                "$key@$bpm: rotation left the pool (${current.name})",
                                pool.any { it.name == current.name },
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `every dancer's real picker portrait normalizes to a finite placement`() {
        for ((key, _, portraitFile) in dancers()) {
            val image = ImageIO.read(portraitFile)
                ?: throw AssertionError("$key: portrait unreadable: $portraitFile")
            val w = image.width
            val h = image.height
            val argb = image.getRGB(0, 0, w, h, null, 0, w)
            val box = FigureNorm.figureBox(argb, w, h)
                ?: throw AssertionError("$key: portrait has no figure pixels")
            // Placed the way KaraokeApp places her: with her
            // own height scale (Hannah's 0.88 law, v1.1.12).
            val heightScale = FigureNorm.heightScaleFor(key)
            val placement = FigureNorm.placement(box, heightScale)
            assertTrue("$key: non-finite scale", placement.scale.isFinite() && placement.scale > 0f)
            assertTrue("$key: non-finite dx", placement.dx.isFinite())
            assertTrue("$key: non-finite dy", placement.dy.isFinite())
            // Her figure lands on the shared box: bottom on
            // FIGURE_BOTTOM, height FIGURE_H x her scale.
            val scaledBottom = box.bottom * placement.scale + placement.dy
            assertEquals(
                "$key: figure bottom off the shared baseline",
                FigureNorm.FIGURE_BOTTOM.toFloat(), scaledBottom, 0.01f,
            )
            assertEquals(
                "$key: placed figure height is not FIGURE_H x her scale",
                FigureNorm.FIGURE_H * heightScale,
                box.height * placement.scale, 0.01f,
            )
            // And the whole source stays on the shared
            // canvas — the wide action poses of the 1.4
            // packs must not lose a fingertip to the edge.
            val leftEdge = placement.dx
            val rightEdge = w * placement.scale + placement.dx
            assertTrue(
                "$key: source clipped on the left ($leftEdge)",
                leftEdge >= -0.5f,
            )
            assertTrue(
                "$key: source clipped on the right ($rightEdge > ${FigureNorm.CANVAS_W})",
                rightEdge <= FigureNorm.CANVAS_W + 0.5f,
            )
        }
    }
}
