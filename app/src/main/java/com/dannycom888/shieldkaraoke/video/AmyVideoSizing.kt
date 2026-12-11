package com.dannycom888.shieldkaraoke.video

import com.dannycom888.shieldkaraoke.state.DancerKeys

/**
 * The Amy video figure's size computation (v1.0.73) — the
 * ONE place the dance path's sizing arithmetic lives, so
 * the unit tests exercise the exact numbers the stage
 * renders with (the v1.0.72 wiring only pinned the JSON
 * data; the audit for this build re-checked the whole
 * path — data → parse → driver → composable → GL — and
 * this object is where the rendered size is decided).
 *
 * The law, unchanged since v1.0.71/.72: the video box is
 * sized by [VIDEO_FIGURE_SCALE] off the caller's figure
 * height (her standing height lands where the frame
 * figure's stands), and each clip is drawn at its own
 * measured [AmyClip.figureScale] — applied INSIDE the GL
 * draw since v1.0.73 (the v1.0.72 law multiplied it into
 * the Compose box instead, which resized the AndroidView
 * — and churned its surface — at every chain switch even
 * though the figure inside was already normalized).
 *
 * A clip's on-stage figure height, in units of the
 * caller's heightDp, is therefore:
 *
 *   VIDEO_FIGURE_SCALE × figureScale × figureHeight
 *
 * and because packaging set figureScale = anchor ÷
 * figureHeight (anchor = idle's measured height), that
 * product is the same for every clip — the property the
 * sizing test asserts for all twenty dance clips.
 */
object AmyVideoSizing {

    /** The foot-baseline fallback for a clip whose
     *  packaged JSON predates the feet_v field: the pack's
     *  measured median (v1.0.73; the 24 clips span
     *  0.035..0.120). */
    const val DEFAULT_FEET_V = 0.06

    /**
     * The GL draw scale for [clip]'s texture slot: the
     * clip's measured figure factor, as a float for the
     * renderer. Every slot the stage draws — dance front,
     * dance preload, and the specials — takes its scale
     * from here.
     */
    fun slotScale(clip: AmyClip): Float = clip.figureScale.toFloat()

    /**
     * v1.0.88: the dance figure enlargement the user
     * ordered on 2026-11-28 ("将跳舞时候的动作全部放大
     * 20%"): while she DANCES, Amy renders 1.2× larger —
     * the pack invariant figureHeight × figureScale
     * goes from the anchor 0.6338 to ≈0.7606 (the
     * rendered height carries the 0.952 box factor on
     * top, 0.6034 → 0.7240 of the caller's height).
     * The factor rides the existing GL slot scale (the
     * renderer scales around the foot baseline, so the
     * feet, the reflection and the pool's baseline never
     * move), and it applies to the dance slots — plus,
     * since v1.1.2, the celebrate special, which the user
     * ruled plays IN PLACE at dance staging (see
     * [inviteSlotScale]'s doc for the invite's own factor).
     * Since v1.1.4 the clap special rides it too, and
     * since v1.1.6 the idle special as well — the whole
     * mode law lives in [slotScaleForMode] now; the combo
     * special keeps [slotScale] untouched, as do the
     * frame dancers.
     * Geometry check at the ruling (wave 77): the widest
     * dance figure in the pack (fast-03, scale × extent
     * 0.7604 by the packaging figure mask) draws
     * 0.556 × dancerH wide at 1.2× — inside the frame
     * box (0.78 × dancerH) with ≈127dp of clearance to
     * the lyrics band even at the invite step's peak
     * height on a 16:9 stage; the GL quad's transparent
     * margins keep 19% headroom inside the canvas.
     */
    const val DANCE_FIGURE_ENLARGEMENT = 1.2f

    /**
     * v1.1.13: HANNAH's stage height factor (user ruling
     * 2026-12-11, picked from a rendered comparison):
     * Hannah is a child, but the stage sized every dancer
     * by the one law, so she danced as tall as Amy —
     * "汉娜跳舞时的身体比amy还高大，不合理，改小一些". Her solo
     * figure now renders at 0.80 of the standard size in
     * EVERY solo mode, so she stays one (smaller) size
     * through the whole song. The factor multiplies the
     * slot scale — the renderer scales around the foot
     * baseline, so she shrinks toward her own baseline:
     * her feet stay on the stage baseline, she neither
     * floats nor sinks. The pre-rendered GROUP scenes are
     * separate video assets and are NOT scaled by this
     * (she is already child-sized inside them), and the
     * picker portraits have their own per-dancer factor
     * (FigureNorm's 0.88 — a different surface, untouched).
     */
    const val HANNAH_STAGE_HEIGHT_SCALE = 0.80f

    /**
     * The per-dancer stage height factor for [dancerKey]:
     * [HANNAH_STAGE_HEIGHT_SCALE] for Hannah, 1.0 for
     * everyone else (Amy, Xiuying, any other key, and a
     * null key — the stage's Amy-only figures). Pure and
     * total, in the spirit of [DanceJoinLaw.forDancer];
     * the sizing test pins the table.
     */
    fun stageHeightScaleFor(dancerKey: String?): Float =
        if (dancerKey == DancerKeys.ANCIENT_GIRL) {
            HANNAH_STAGE_HEIGHT_SCALE
        } else {
            1f
        }

    /**
     * The GL draw scale for a DANCE slot: the clip's
     * measured factor times [DANCE_FIGURE_ENLARGEMENT].
     * Dance loads only — and, since v1.1.2, the celebrate
     * special, which must land on exactly this size (see
     * [inviteSlotScale]). v1.1.13: times the dancer's
     * stage height factor ([stageHeightScaleFor]) — 1.0
     * for everyone but Hannah, so existing callers that
     * pass no key are numerically unchanged.
     */
    fun danceSlotScale(clip: AmyClip, dancerKey: String? = null): Float =
        slotScale(clip) * DANCE_FIGURE_ENLARGEMENT *
            stageHeightScaleFor(dancerKey)

    /**
     * v1.1.2: the INVITE figure enlargement — the fix for
     * the user's device report "单独邀请的视频太小，好像和跳舞
     * 的一样大" (the solo invite renders the same size as
     * the dancing).
     *
     * The cause is arithmetic, not framing: packaging
     * normalises EVERY clip to the one anchor (figureHeight
     * × figureScale = 0.6338 for the invite and the dance
     * clips alike), so at the plain [slotScale] the invite
     * figure fills exactly the same fraction of its box as
     * a dance figure fills of the dance box. The box itself
     * steps up for the invite (0.80 → 0.95 of the stage,
     * ×1.1875) — but the dance slots' own ×1.2 enlargement
     * ([DANCE_FIGURE_ENLARGEMENT]) cancels that step almost
     * exactly: invite figure ≈ 0.952 × 0.6338 × 0.95 ≈
     * 0.573 of the stage, dancing ≈ 0.952 × 0.6338 × 1.2 ×
     * 0.80 ≈ 0.579. Same size — as the user saw.
     *
     * The invite therefore carries the same ×1.2 factor:
     * its figure lands at ≈0.688 of the stage, exactly the
     * step ratio (0.95 / 0.80) over the dancing figure —
     * the FIGURE (not just the clip frame) renders at the
     * big staging. The factor deliberately EQUALS the
     * dance enlargement: with both states under the same
     * enlargement over the shared anchor, the invite→dance
     * switch changes no GL scale law at all, so the only
     * size change at the first sung line is the layout
     * step-back ramp — the smooth retreat of the v1.1.2
     * transition fix, with no scale jump to flash.
     *
     * The celebrate special takes [danceSlotScale] for the
     * mirror-image reason: the user ruled it plays in
     * place at DANCE staging ("先在跳舞原地单独欢呼鼓掌"),
     * so its figure must land on the dancing figure's
     * exact height — the 64%-figure master is normalised
     * to the shared anchor and enlarged by the dance law,
     * and she neither grows nor shrinks when the song
     * hands over to her celebration.
     */
    const val INVITE_FIGURE_ENLARGEMENT = 1.2f

    /**
     * The GL draw scale for the INVITE slot: the clip's
     * measured factor times [INVITE_FIGURE_ENLARGEMENT].
     * v1.1.13: times the dancer's stage height factor, so
     * Hannah's invite is her 0.80 size too — her extra
     * invite size still comes from the placement step
     * (0.95 vs 0.80), exactly as for Amy.
     */
    fun inviteSlotScale(clip: AmyClip, dancerKey: String? = null): Float =
        slotScale(clip) * INVITE_FIGURE_ENLARGEMENT *
            stageHeightScaleFor(dancerKey)

    /**
     * v1.1.6: the ONE dispatch from a solo mode to its
     * slot scale — the stage's specials entry calls
     * exactly this, and the sizing test pins the effective
     * sizes it produces, so the mode→size law cannot
     * drift at a call site again.
     *
     * The bug it fixes (the user's report on v1.1.5):
     * "舞者在每首歌跳舞完成后忽然变成小的站立形状，然后又变大，
     * 跳跃鼓掌" — at the end of every song's dancing she
     * suddenly became a SMALL standing figure, then big
     * again for the jump+clap. The outro chain is DANCE →
     * RETURN (the idle clip, mode IDLE) → CELEBRATE →
     * CLAP, all in the same spot at the same (dance)
     * placement — the stage box never changes across it.
     * But the specials entry's per-mode dispatch gave the
     * dance enlargement to CELEBRATE and CLAP only; IDLE
     * fell into the plain-[slotScale] branch. Every asset
     * is normalised to the one anchor (figureHeight ×
     * figureScale = 0.6338 — the idle's 0.6375 × 0.9942
     * included), so the RETURN figure rendered at the
     * anchor 0.6338 against the dance/celebrate 0.7606:
     * a sudden shrink to 5/6 size for the return's two
     * seconds, then a sudden ×1.2 grow at the celebrate.
     * The assets were never wrong — the idle's own
     * fraction is the anchor's source — the MODE's scale
     * was.
     *
     * The law now: every solo mode rides the dance
     * enlargement, so her figure is ONE size at the dance
     * placement — dancing, standing (the outro return,
     * the still phase and the resting figure are the
     * same figure in the same spot at the same box),
     * celebrating and clapping alike. The invite takes
     * its own equal factor ([inviteSlotScale]); its
     * extra size on stage comes from the placement step
     * (0.95 vs 0.80), not from the slot scale.
     *
     * v1.1.13: the dispatch also carries the dancer's
     * stage height factor ([stageHeightScaleFor]) into
     * every branch, so the per-dancer size is part of
     * THIS law — a call site cannot apply a mode's scale
     * and forget the dancer's factor. For Hannah the
     * whole chain (invite included) scales by 0.80
     * uniformly, so her v1.1.6 one-size invariant holds
     * at her own size; for everyone else the factor is
     * 1.0 and the numbers are exactly the pre-v1.1.13 law.
     */
    fun slotScaleForMode(
        mode: AmyVideoMode,
        clip: AmyClip,
        dancerKey: String? = null,
    ): Float =
        when (mode) {
            AmyVideoMode.INVITE -> inviteSlotScale(clip, dancerKey)
            AmyVideoMode.DANCE, AmyVideoMode.IDLE,
            AmyVideoMode.CELEBRATE, AmyVideoMode.CLAP ->
                danceSlotScale(clip, dancerKey)
        }

    /**
     * The texture v of [clip]'s foot baseline (the green
     * margin below the boots, as a fraction of the frame
     * height), for the renderer's feet anchoring: the
     * figure samples v in [feetV, feetV + 1] so the feet
     * row lands exactly on the stage baseline, and the
     * reflection mirrors from that same row — no gap at
     * the feet. Set on the slot alongside [slotScale]
     * whenever a clip is loaded into it.
     */
    fun slotFeetV(clip: AmyClip): Float = clip.feetV.toFloat()

    /**
     * [clip]'s figure height on stage, as a fraction of
     * the figure height the caller hands the stage
     * (heightDp): the box scale times the clip's draw
     * scale times the fraction of the texture the figure
     * occupies. Equals VIDEO_FIGURE_SCALE × the pack
     * anchor for every correctly packaged clip.
     */
    fun onStageFigureHeight(clip: AmyClip): Double =
        VIDEO_FIGURE_SCALE.toDouble() * clip.figureScale * clip.figureHeight

    /**
     * [clip]'s figure height on stage WHILE DANCING
     * (v1.0.88): the [onStageFigureHeight] law times
     * [DANCE_FIGURE_ENLARGEMENT] — every dance clip's
     * rendered height lands 1.2× its unenlarged value,
     * on the one shared anchor.
     */
    fun onStageDanceFigureHeight(
        clip: AmyClip,
        dancerKey: String? = null,
    ): Double =
        onStageFigureHeight(clip) * DANCE_FIGURE_ENLARGEMENT.toDouble() *
            stageHeightScaleFor(dancerKey).toDouble()

    /**
     * [clip]'s figure height on stage WHILE INVITING
     * (v1.1.2): the [onStageFigureHeight] law times
     * [INVITE_FIGURE_ENLARGEMENT] — the fraction of the
     * caller's height the invite figure fills. Multiplied
     * by the invite staging fraction (0.95 / 0.88) and
     * set against a dance clip's [onStageDanceFigureHeight]
     * at the dance fraction (0.80 / 0.72), the ratio is
     * the step ratio itself — the property the sizing
     * test asserts on the shipped pack.
     */
    fun onStageInviteFigureHeight(
        clip: AmyClip,
        dancerKey: String? = null,
    ): Double =
        onStageFigureHeight(clip) * INVITE_FIGURE_ENLARGEMENT.toDouble() *
            stageHeightScaleFor(dancerKey).toDouble()
}
