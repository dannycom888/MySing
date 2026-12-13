package com.dannycom888.shieldkaraoke.video

import com.dannycom888.shieldkaraoke.state.DancerKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

/**
 * v1.0.73: the figure_scale audit's second half — not the
 * JSON data (AmyVideoPackTest pins that), but the SIZE
 * COMPUTATION the dance path actually renders with:
 * [AmyVideoSizing.onStageFigureHeight], the product of
 * the box scale, the slot's GL draw scale and the clip's
 * measured figure fraction. For every shipped dance clip
 * it must land on the pack's one anchor within 1%, or a
 * chain switch changes Amy's size mid-song even with
 * perfect data.
 */
class AmyVideoSizingTest {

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
    fun `the dance path's size computation lands every dance clip on the anchor`() {
        val clips = shippedClips()
        val idle = clips.first { it.name == AmyVideoPack.SPECIAL_IDLE }
        // The anchor as the computation itself produces
        // it: idle's on-stage height. v1.0.80 (pack2):
        // idle is no longer the anchor SOURCE — the stage
        // anchor is the frozen constant 0.6338 (the
        // original pack2 idle's measured height, frozen at
        // wave 52 when idle was re-shot), and idle carries
        // its own measured slot scale.
        // v1.1.0 re-pin: the redo-v2 idle still (the invite
        // master's first frame) measures the same 0.6375
        // figure height, so its packaged scale is again
        // 0.9942 (× 0.6375 = 0.6338, the anchor product
        // exact) — the pin follows the new pack.
        assertEquals(0.9942f, AmyVideoSizing.slotScale(idle), 1e-6f)
        val anchor = AmyVideoSizing.onStageFigureHeight(idle)
        assertTrue("anchor must be a real height", anchor > 0.5)
        val dance = clips.filter { it.group != AmyVideoPack.GROUP_SPECIAL }
        assertEquals(22, dance.size)
        for (clip in dance) {
            val height = AmyVideoSizing.onStageFigureHeight(clip)
            assertTrue(
                "${clip.name} on-stage height $height vs anchor $anchor (>1% off)",
                abs(height - anchor) <= 0.01 * anchor,
            )
        }
        // Two clips from opposite ends of the measured
        // spread (dance-a01 at 0.540 native, dance-u22 at
        // 0.535 with the pack's largest dance scale) land
        // on the same stage height.
        val a01 = dance.first { it.name == "dance-a01" }
        val u22 = dance.first { it.name == "dance-u22" }
        assertEquals(
            AmyVideoSizing.onStageFigureHeight(a01),
            AmyVideoSizing.onStageFigureHeight(u22),
            0.01 * anchor,
        )
    }

    @Test
    fun `the v1_0_88 dance enlargement lands every dance clip on 0_7606 and leaves the specials alone`() {
        // User ruling 2026-11-28: dance figures +20%.
        // The pack invariant figureHeight × figureScale
        // = 0.6338 goes to 0.6338 × 1.2 = 0.76056 while
        // dancing (the rendered height carries the box
        // factor on top: 0.952 × 0.76056 = 0.72405 of the
        // caller's height); the specials still ride the
        // plain slotScale at this law — the invite's own
        // enlargement is the separate v1.1.2 law pinned
        // below.
        assertEquals(1.2f, AmyVideoSizing.DANCE_FIGURE_ENLARGEMENT, 1e-6f)
        val clips = shippedClips()
        val idle = clips.first { it.name == AmyVideoPack.SPECIAL_IDLE }
        val danceAnchor = AmyVideoSizing.onStageDanceFigureHeight(idle)
        assertEquals(0.72405, danceAnchor, 0.001)
        val dance = clips.filter { it.group != AmyVideoPack.GROUP_SPECIAL }
        assertEquals(22, dance.size)
        for (clip in dance) {
            val height = AmyVideoSizing.onStageDanceFigureHeight(clip)
            assertTrue(
                "${clip.name} dance height $height vs $danceAnchor (>1% off)",
                abs(height - danceAnchor) <= 0.01 * danceAnchor,
            )
            assertEquals(
                AmyVideoSizing.slotScale(clip) * 1.2f,
                AmyVideoSizing.danceSlotScale(clip),
                1e-6f,
            )
            // The named invariant itself: the clip's
            // figureHeight × effective dance scale.
            val invariant = clip.figureHeight *
                AmyVideoSizing.danceSlotScale(clip).toDouble()
            assertTrue(
                "${clip.name} dance invariant $invariant vs 0.76056 (>1% off)",
                abs(invariant - 0.76056) <= 0.01 * 0.76056,
            )
        }
        // The specials still ride the unenlarged scale.
        for (clip in clips.filter { it.group == AmyVideoPack.GROUP_SPECIAL }) {
            assertEquals(
                clip.figureScale.toFloat(),
                AmyVideoSizing.slotScale(clip),
                1e-6f,
            )
        }
    }

    @Test
    fun `every shipped clip carries its measured foot baseline`() {
        val clips = shippedClips()
        assertEquals(26, clips.size)
        for (clip in clips) {
            // A real green margin below the boots exists on
            // every clip — the float the user saw on v1.0.72
            // — and it stays a margin, not half the frame.
            // The sizing surface the stage reads must hand
            // the renderer exactly the packaged value.
            assertTrue(
                "${clip.name} feetV ${clip.feetV} outside the measured band",
                clip.feetV in 0.02..0.15,
            )
            assertEquals(
                clip.feetV.toFloat(), AmyVideoSizing.slotFeetV(clip), 1e-6f,
            )
        }
        // v1.1.0: the redo-v2 masters share one composition
        // (feet on the y≈1104 line of the 704×1232 frame),
        // so the packaged margins cluster tightly — every
        // clip inside 0.08..0.11, most at 0.1025 — instead
        // of the old pack's per-clip spread. The pin is the
        // cluster, not a single value: the anchor stays
        // per-clip (slotFeetV above).
        for (clip in clips) {
            assertTrue(
                "${clip.name} feetV ${clip.feetV} outside the shared-geometry cluster",
                clip.feetV in 0.08..0.11,
            )
        }
    }

    @Test
    fun `the v1_1_2 invite enlargement puts the invite figure at the big staging`() {
        // User report on v1.1.1: "单独邀请的视频太小，好像和跳舞
        // 的一样大" — the pack anchor (0.6338) equalises the
        // invite and dance figures, and the dance slots' own
        // ×1.2 enlargement cancels the invite step's
        // 0.95/0.80 growth almost exactly (0.573 vs 0.579 of
        // the stage). The invite now carries the same ×1.2
        // factor, so at their respective staging fractions
        // the invite figure is bigger than the dancing figure
        // by exactly the step ratio — on every shipped pair.
        assertEquals(1.2f, AmyVideoSizing.INVITE_FIGURE_ENLARGEMENT, 1e-6f)
        val clips = shippedClips()
        val invite = clips.first { it.name == AmyVideoPack.SPECIAL_INVITE }
        assertEquals(
            AmyVideoSizing.slotScale(invite) * 1.2f,
            AmyVideoSizing.inviteSlotScale(invite),
            1e-6f,
        )
        // The on-stage fractions (figure height as a
        // fraction of the stage height): invite box at the
        // 0.95 step fraction, dance box at 0.80.
        val inviteStage = AmyVideoSizing.onStageInviteFigureHeight(invite) * 0.95
        val dance = clips.filter { it.group != AmyVideoPack.GROUP_SPECIAL }
        assertEquals(22, dance.size)
        for (clip in dance) {
            val danceStage = AmyVideoSizing.onStageDanceFigureHeight(clip) * 0.80
            val ratio = inviteStage / danceStage
            assertTrue(
                "invite/dance figure ratio $ratio vs the step ratio 1.1875 (>2% off)",
                abs(ratio - 0.95 / 0.80) <= 0.02 * (0.95 / 0.80),
            )
        }
        // And the plain (unenlarged) law really would have
        // been ~equal — the cancellation the user saw.
        val plainStage = AmyVideoSizing.onStageFigureHeight(invite) * 0.95
        val danceStage = AmyVideoSizing.onStageDanceFigureHeight(dance.first()) * 0.80
        assertTrue(
            "unenlarged invite/dance ratio ${plainStage / danceStage} should be ≈1",
            abs(plainStage / danceStage - 1.0) <= 0.05,
        )
    }

    @Test
    fun `the v1_1_6 outro chain keeps one figure size across dance return celebrate and clap`() {
        // User report on v1.1.5: "舞者在每首歌跳舞完成后忽然变成
        // 小的站立形状，然后又变大，跳跃鼓掌" — at the end of
        // every song's dancing Amy suddenly became a SMALL
        // standing figure, then big again for the jump+clap.
        // The outro chain is DANCE → RETURN (the idle clip,
        // mode IDLE) → CELEBRATE → SOLO_CLAP, all in one
        // spot at the dance placement (the stage box never
        // changes across it). Through v1.1.5 the stage's
        // per-mode dispatch gave IDLE the plain slotScale,
        // so the standing figure rendered at the anchor
        // 0.6338 against the dance law's 0.7606 — a 1/1.2
        // shrink for the return's two seconds, then a ×1.2
        // grow at the celebrate. The assets were never
        // wrong (every clip's figureHeight × figureScale
        // is the anchor; the idle's included) — the MODE's
        // scale was. The dispatch now lives in
        // AmyVideoSizing.slotScaleForMode, the exact
        // function the stage's specials entry calls; this
        // test pins the EFFECTIVE figure size (measured
        // fraction × the mode's slot scale) equal across
        // the whole chain on the shipped pack, so a future
        // change to any one mode's scale turns it red.
        val clips = shippedClips()
        val idle = clips.first { it.name == AmyVideoPack.SPECIAL_IDLE }
        val celebrate = clips.first { it.name == AmyVideoPack.SPECIAL_CELEBRATE }
        val clap = clips.first { it.name == AmyVideoPack.SPECIAL_CLAP }
        val invite = clips.first { it.name == AmyVideoPack.SPECIAL_INVITE }
        fun effective(mode: AmyVideoMode, clip: AmyClip): Double =
            clip.figureHeight *
                AmyVideoSizing.slotScaleForMode(mode, clip).toDouble()
        // The chain's one size: the anchor under the dance
        // enlargement, 0.6338 × 1.2.
        val chainSize = 0.6338 * 1.2
        // The return's standing figure — the leg that
        // shrank: the idle clip under IDLE.
        assertEquals(chainSize, effective(AmyVideoMode.IDLE, idle), 0.01 * chainSize)
        assertEquals(
            chainSize, effective(AmyVideoMode.CELEBRATE, celebrate), 0.01 * chainSize,
        )
        assertEquals(chainSize, effective(AmyVideoMode.CLAP, clap), 0.01 * chainSize)
        // Every dance clip under DANCE lands on the same.
        val dance = clips.filter { it.group != AmyVideoPack.GROUP_SPECIAL }
        assertEquals(22, dance.size)
        for (clip in dance) {
            val size = effective(AmyVideoMode.DANCE, clip)
            assertTrue(
                "${clip.name} dance effective size $size vs $chainSize (>1% off)",
                abs(size - chainSize) <= 0.01 * chainSize,
            )
        }
        // The invite's SLOT scale carries the same factor
        // too — its extra on-stage size is the placement
        // step (0.95 vs 0.80), pinned by the v1.1.2 invite
        // test above — so the invariant holds for all five
        // modes and no mode can quietly drop the factor.
        assertEquals(chainSize, effective(AmyVideoMode.INVITE, invite), 0.01 * chainSize)
        // And the pre-fix law really was smaller for the
        // return: the plain slotScale on the idle clip is
        // the anchor itself, 1/1.2 of the chain size.
        assertEquals(
            0.6338, idle.figureHeight * AmyVideoSizing.slotScale(idle), 0.001,
        )
    }

    @Test
    fun `the v1_1_13 hannah stage factor scales her whole solo chain to 0_80 and leaves amy and xiuying at 1`() {
        // User ruling 2026-12-11: Hannah is a child and
        // danced as tall as Amy under the one-size law —
        // her solo figure now renders at 0.80 of the
        // standard size (picked from a rendered
        // comparison). The factor table first: Hannah
        // 0.80, everyone else — Amy, Xiuying, the other
        // known keys, an unknown key, and no key at all —
        // exactly 1.0.
        assertEquals(0.80f, AmyVideoSizing.HANNAH_STAGE_HEIGHT_SCALE, 1e-6f)
        assertEquals(
            0.80f, AmyVideoSizing.stageHeightScaleFor(DancerKeys.ANCIENT_GIRL), 1e-6f,
        )
        for (key in listOf(
            DancerKeys.MODERN, DancerKeys.ANCIENT, DancerKeys.SUMO,
            DancerKeys.BABY, DancerKeys.ROBOT, DancerKeys.WILLIAM,
            "no-such-dancer",
        )) {
            assertEquals(
                "stageHeightScaleFor($key)", 1f,
                AmyVideoSizing.stageHeightScaleFor(key), 1e-6f,
            )
        }
        assertEquals(1f, AmyVideoSizing.stageHeightScaleFor(null), 1e-6f)

        // The per-dancer chain invariant: the v1.1.6 law
        // (one effective size across DANCE / IDLE /
        // CELEBRATE / CLAP, the invite's slot scale on the
        // same factor) must hold PER DANCER at her own
        // size — the standard chain 0.6338 × 1.2 for Amy
        // and Xiuying, exactly 0.80 of it for Hannah. The
        // shipped pack's clips stand in for every dancer
        // here: the factor is key-driven and
        // clip-independent, and every clip in a pack is
        // normalised to the same anchor.
        val clips = shippedClips()
        val idle = clips.first { it.name == AmyVideoPack.SPECIAL_IDLE }
        val celebrate = clips.first { it.name == AmyVideoPack.SPECIAL_CELEBRATE }
        val clap = clips.first { it.name == AmyVideoPack.SPECIAL_CLAP }
        val invite = clips.first { it.name == AmyVideoPack.SPECIAL_INVITE }
        val dance = clips.filter { it.group != AmyVideoPack.GROUP_SPECIAL }
        assertEquals(22, dance.size)
        val chain = listOf(
            AmyVideoMode.IDLE to idle,
            AmyVideoMode.CELEBRATE to celebrate,
            AmyVideoMode.CLAP to clap,
            AmyVideoMode.INVITE to invite,
        ) + dance.map { AmyVideoMode.DANCE to it }
        for (key in listOf(
            DancerKeys.MODERN, DancerKeys.ANCIENT, DancerKeys.ANCIENT_GIRL,
        )) {
            val factor = AmyVideoSizing.stageHeightScaleFor(key).toDouble()
            val chainSize = 0.6338 * 1.2 * factor
            for ((mode, clip) in chain) {
                val size = clip.figureHeight *
                    AmyVideoSizing.slotScaleForMode(mode, clip, key).toDouble()
                assertTrue(
                    "$key ${clip.name} under $mode effective size $size " +
                        "vs her chain $chainSize (>1% off)",
                    abs(size - chainSize) <= 0.01 * chainSize,
                )
            }
        }
        // The keyed scales relate to the unkeyed law
        // exactly by the factor: Hannah's every slot scale
        // is 0.80× the standard, Amy's and Xiuying's are
        // the standard itself — so a caller that passes no
        // key (the idle figure) renders the pre-v1.1.13
        // numbers bit for bit.
        for ((mode, clip) in chain) {
            val unkeyed = AmyVideoSizing.slotScaleForMode(mode, clip)
            assertEquals(
                unkeyed * 0.80f,
                AmyVideoSizing.slotScaleForMode(mode, clip, DancerKeys.ANCIENT_GIRL),
                1e-6f,
            )
            assertEquals(
                unkeyed,
                AmyVideoSizing.slotScaleForMode(mode, clip, DancerKeys.MODERN),
                1e-6f,
            )
            assertEquals(
                unkeyed,
                AmyVideoSizing.slotScaleForMode(mode, clip, DancerKeys.ANCIENT),
                1e-6f,
            )
        }
        // The on-stage heights carry the same factor.
        // (Delta 1e-6, not tighter: the keyed path folds
        // the 0.80 in at a different point of the product,
        // so the two computations differ by a few e-9 of
        // floating-point tail — far inside the law's 1%
        // band, but above a 1e-9 pin.)
        val a01 = dance.first { it.name == "dance-a01" }
        assertEquals(
            AmyVideoSizing.onStageDanceFigureHeight(a01) * 0.80,
            AmyVideoSizing.onStageDanceFigureHeight(a01, DancerKeys.ANCIENT_GIRL),
            1e-6,
        )
        assertEquals(
            AmyVideoSizing.onStageInviteFigureHeight(invite) * 0.80,
            AmyVideoSizing.onStageInviteFigureHeight(invite, DancerKeys.ANCIENT_GIRL),
            1e-6,
        )
        assertEquals(
            AmyVideoSizing.onStageDanceFigureHeight(a01),
            AmyVideoSizing.onStageDanceFigureHeight(a01, DancerKeys.ANCIENT),
            1e-6,
        )
    }

    @Test
    fun `the v1_1_2 celebrate renders at dance size in place`() {
        // The ceremony's solo celebrate plays in Amy's
        // dancing spot at dance staging: its figure height
        // under the dance law equals a dance clip's, so she
        // neither grows nor shrinks when the song hands
        // over to it.
        val clips = shippedClips()
        val celebrate = clips.first { it.name == AmyVideoPack.SPECIAL_CELEBRATE }
        val danceAnchor = AmyVideoSizing.onStageDanceFigureHeight(celebrate)
        assertEquals(0.72405, danceAnchor, 0.001)
        val dance = clips.filter { it.group != AmyVideoPack.GROUP_SPECIAL }
        for (clip in dance) {
            val height = AmyVideoSizing.onStageDanceFigureHeight(clip)
            assertTrue(
                "${clip.name} dance height $height vs celebrate $danceAnchor (>1% off)",
                abs(height - danceAnchor) <= 0.01 * danceAnchor,
            )
        }
    }
}
