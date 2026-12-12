package com.dannycom888.shieldkaraoke.video

import com.dannycom888.shieldkaraoke.state.DancerKeys
import com.dannycom888.shieldkaraoke.ui.Ceremony
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Reproduction drive for the 2026-12-11 device report
 * "汉娜和秀颖在唱完后，全体从来不会一起出来鼓掌" (v1.1.14,
 * Galaxy Note10+): on songs sung by a PACK dancer the
 * outro's early GROUP entry allegedly never happens, on
 * any song, while Amy's songs get it. The ceremony path
 * was traced end to end for a divergence (see the
 * investigation note in BUILD_REPORT): the phase machine
 * ([Ceremony.outroPhaseAt] / [Ceremony.groupClapPlanned])
 * is a pure function of the playback position, the LRC's
 * last-line end and the track duration — none of which
 * knows the dancer — and the group scene it drives
 * (MainActivity's GroupScene over the MAIN app's
 * group-clap asset, GroupVideoFigure's own local-context
 * player) is likewise dancer-free. The only dancer-keyed
 * input to the whole outro show is the solo figure's
 * clips, resolved from her catalogue.
 *
 * This test therefore runs the EXACT feed MainActivity
 * gives the phase machine — outro length from
 * [Ceremony.outroLengthMs], elapsed from the position
 * clock, and the celebrate completion gate modelled off
 * EACH dancer's real shipped celebrate clip (resolved by
 * [AmyVideoPack.special] from her real catalogue, its
 * duration read from her real accents data) — over all
 * three shipped catalogues, for a long outro and a short
 * one. If any dancer's data could hold or divert the
 * phase, it surfaces here; a clean run for all three is
 * the evidence that the shipped code treats the pack
 * dancers identically to Amy in the ceremony, and the
 * reported divergence lives in the device runtime layer
 * (or in the tested songs' outro lengths), not in this
 * path.
 */
class PackCeremonyReproTest {

    private fun firstDir(vararg paths: String): File =
        paths.map { File(it) }.firstOrNull { it.isDirectory }
            ?: throw AssertionError("none of ${paths.toList()} exists")

    private fun catalogue(dir: File): List<AmyClip> =
        dir.listFiles { f -> f.name.endsWith(".accents.json") }
            .orEmpty()
            .map { AmyVideoPack.parseAccentsJson(it.readText()) }
            .sortedBy { it.name }

    private fun dancerCatalogues(): List<Pair<String, List<AmyClip>>> {
        val amyDir = firstDir(
            "src/main/assets/${AmyVideoPack.ASSET_DIR}",
            "app/src/main/assets/${AmyVideoPack.ASSET_DIR}",
        )
        val xiuyingDir = firstDir(
            "../pack-xiuying/src/main/assets/${AmyVideoPack.ASSET_DIR}",
            "pack-xiuying/src/main/assets/${AmyVideoPack.ASSET_DIR}",
        )
        val hannahDir = firstDir(
            "../pack-hannah/src/main/assets/${AmyVideoPack.ASSET_DIR}",
            "pack-hannah/src/main/assets/${AmyVideoPack.ASSET_DIR}",
        )
        return listOf(
            DancerKeys.MODERN to catalogue(amyDir),
            DancerKeys.ANCIENT to catalogue(xiuyingDir),
            DancerKeys.ANCIENT_GIRL to catalogue(hannahDir),
        )
    }

    /** Walk the outro the way MainActivity's composition
     *  does: 100 ms position steps from the last sung
     *  line's end to the track's end, the phase read from
     *  [Ceremony.outroPhaseAt] with the completion gate
     *  fed by [clipDoneAtElapsed] (the outro elapsed at
     *  which the stage's celebrate-ended watch reports —
     *  null = the report never arrives). */
    private fun walkOutro(
        durationMs: Long,
        lastLyricEndMs: Long,
        clipDoneAtElapsed: Long?,
    ): List<Pair<Long, Ceremony.OutroPhase>> {
        val outroLength = Ceremony.outroLengthMs(lastLyricEndMs, durationMs)
        return (0L until outroLength step 100L).map { elapsed ->
            elapsed to Ceremony.outroPhaseAt(
                elapsed, outroLength,
                celebrateClipDone =
                    clipDoneAtElapsed != null && elapsed >= clipDoneAtElapsed,
            )
        }
    }

    private fun runsOf(
        walked: List<Pair<Long, Ceremony.OutroPhase>>,
    ): List<Ceremony.OutroPhase> =
        walked.fold(mutableListOf()) { acc, (_, phase) ->
            if (acc.lastOrNull() != phase) acc.add(phase)
            acc
        }

    @Test
    fun `every dancer's celebrate special is present with the same packed length`() {
        // The gate's one dancer-keyed input: her celebrate
        // clip, resolved by the exact call the stage makes.
        // All three shipped catalogues carry it, at the
        // same 10 s the phase window assumes.
        for ((key, clips) in dancerCatalogues()) {
            val celebrate = AmyVideoPack.special(clips, AmyVideoPack.SPECIAL_CELEBRATE)
            assertNotNull("$key: no celebrate special in her shipped catalogue", celebrate)
            assertEquals(
                "$key: celebrate length differs from the phase window",
                Ceremony.CELEBRATE_MS, (celebrate!!.durationS * 1000).toLong(),
            )
            assertNotNull(
                "$key: no clap special in her shipped catalogue",
                AmyVideoPack.special(clips, AmyVideoPack.SPECIAL_CLAP),
            )
            assertNotNull(
                "$key: no idle special in her shipped catalogue",
                AmyVideoPack.special(clips, AmyVideoPack.SPECIAL_IDLE),
            )
        }
        // And the group scene the early entry plays is a
        // MAIN-app asset, present in the shipped app —
        // no dancer's pack is consulted for it.
        val groupClap = listOf(
            File("src/main/assets/${AmyVideoPack.GROUP_CLAP_ASSET}"),
            File("app/src/main/assets/${AmyVideoPack.GROUP_CLAP_ASSET}"),
        ).firstOrNull { it.isFile }
        assertNotNull("group clap asset missing from the main app", groupClap)
    }

    @Test
    fun `long outro reaches the early group entry for all three dancers`() {
        // Beyond《大地》, measured off the user's own
        // library: a 261.0 s track whose last sung line
        // ends at ≈212.5 s — a 48.5 s outro, far past the
        // 24 s latch (2 s return + 10 s celebrate + 12 s
        // remaining rule).
        val duration = 261_000L
        val lastEnd = 212_500L
        val outro = Ceremony.outroLengthMs(lastEnd, duration)
        assertEquals(48_500L, outro)
        assertTrue(Ceremony.groupClapPlanned(outro))
        for ((key, clips) in dancerCatalogues()) {
            val celebrate = AmyVideoPack.special(
                clips, AmyVideoPack.SPECIAL_CELEBRATE,
            )!!
            // The on-schedule gate: her celebrate entry
            // opens at the RETURN's end and the stage's
            // watch reports when the clip has played out —
            // RETURN + HER clip's real duration.
            val clipDoneAt = Ceremony.RETURN_MS +
                (celebrate.durationS * 1000).toLong()
            val walked = walkOutro(duration, lastEnd, clipDoneAt)
            assertEquals(
                "$key: long-outro phase sequence",
                listOf(
                    Ceremony.OutroPhase.RETURN,
                    Ceremony.OutroPhase.CELEBRATE,
                    Ceremony.OutroPhase.GROUP_CLAP,
                ),
                runsOf(walked),
            )
            // The group enters the moment her clip is done…
            assertEquals(
                "$key: group entry later than her celebrate's end",
                Ceremony.OutroPhase.GROUP_CLAP,
                Ceremony.outroPhaseAt(clipDoneAt, outro, celebrateClipDone = true),
            )
            // …and stays out to the track's end.
            assertEquals(
                "$key: group leaves before the track ends",
                Ceremony.OutroPhase.GROUP_CLAP, walked.last().second,
            )
            // The gate's worst case — her completion report
            // NEVER arrives: the v1.1.5 overrun backstop
            // still releases the phase to the group at
            // RETURN + CELEBRATE + OVERRUN, for her data
            // exactly as for Amy's.
            val stuck = walkOutro(duration, lastEnd, clipDoneAtElapsed = null)
            val backstop = Ceremony.RETURN_MS + Ceremony.CELEBRATE_MS +
                Ceremony.CELEBRATE_OVERRUN_MS
            assertEquals(
                "$key: backstop does not release to the group",
                Ceremony.OutroPhase.GROUP_CLAP,
                stuck.first { it.first >= backstop }.second,
            )
            assertEquals(
                "$key: stuck-gate phase sequence",
                listOf(
                    Ceremony.OutroPhase.RETURN,
                    Ceremony.OutroPhase.CELEBRATE,
                    Ceremony.OutroPhase.GROUP_CLAP,
                ),
                runsOf(stuck),
            )
        }
    }

    @Test
    fun `short outro never brings the group out early for any dancer`() {
        // An 18 s outro: 6 s remain at the clap phase's
        // entry — under the user's 12 s rule the group
        // stays off-stage and the solo clap runs to the
        // track's end, for every dancer alike.
        val duration = 200_000L
        val lastEnd = 182_000L
        val outro = Ceremony.outroLengthMs(lastEnd, duration)
        assertEquals(18_000L, outro)
        assertFalse(Ceremony.groupClapPlanned(outro))
        for ((key, clips) in dancerCatalogues()) {
            val celebrate = AmyVideoPack.special(
                clips, AmyVideoPack.SPECIAL_CELEBRATE,
            )!!
            val clipDoneAt = Ceremony.RETURN_MS +
                (celebrate.durationS * 1000).toLong()
            val walked = walkOutro(duration, lastEnd, clipDoneAt)
            assertEquals(
                "$key: short-outro phase sequence",
                listOf(
                    Ceremony.OutroPhase.RETURN,
                    Ceremony.OutroPhase.CELEBRATE,
                    Ceremony.OutroPhase.SOLO_CLAP,
                ),
                runsOf(walked),
            )
            assertFalse(
                "$key: group entered on a short outro",
                walked.any { it.second == Ceremony.OutroPhase.GROUP_CLAP },
            )
        }
    }
}
