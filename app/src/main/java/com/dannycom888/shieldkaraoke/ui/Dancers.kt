package com.dannycom888.shieldkaraoke.ui

import androidx.annotation.DrawableRes
import com.dannycom888.shieldkaraoke.R
import com.dannycom888.shieldkaraoke.state.DancerKeys

/** One dancer: key (shared with phone/prefs), label, artwork
 *  and its dance profile. v1.1.0: the stage figure is the
 *  VIDEO pack; this record's artwork now serves the picker
 *  cards and the phone page's portrait only. [resId] is the
 *  standing frame; [frames] are the dance-pose frames the
 *  retired frame stage stepped through (kept as the dancer's
 *  art record); [inviteResId] is the old single intro
 *  "please sing" frame. */
data class Dancer(
    val key: String,
    val label: String,
    @DrawableRes val resId: Int,
    @DrawableRes val inviteResId: Int,
    @DrawableRes val frames: List<Int>,
    val profile: DanceMotion.Profile,
    /** v1.0.50: the six-frame invite sequence (see [InviteCycle]);
     *  the gesture itself is animated now. */
    @DrawableRes val inviteFrames: List<Int>,
    /** v1.0.50: the two bow frames that continue the invite —
     *  half-bent, fully bowed (see [InviteCycle]). */
    @DrawableRes val bowFrames: List<Int>,
    /** v1.0.50: the two-frame clap — hands apart / hands
     *  together (see [ClapCycle]). */
    @DrawableRes val clapOpenResId: Int,
    @DrawableRes val clapClosedResId: Int,
    /** v1.0.55: the baby's drawn fall / get-up sequence frames
     *  — lean, flip, lying, prepush, prepush-alt, half-push,
     *  push-mid, crouch, rise-mid — in [BabyFall] chain order
     *  (they sit at chain slots 1..9, between the dance frame
     *  frozen at the fall's start and the standing frame; see
     *  [BabyFall.chainBlend]). Only the baby falls; every other
     *  dancer leaves this empty. */
    @DrawableRes val fallChainFrames: List<Int> = emptyList(),
) {
    /** The full invite chain the stage steps through:
     *  [inviteFrames] then [bowFrames] (8 frames; [InviteCycle]
     *  indexes into this list). */
    val inviteChain: List<Int> get() = inviteFrames + bowFrames
}

object Dancers {
    /**
     * Dancer records for the packs installed on this device
     * (v1.1.7), built by KaraokeApp from the discovery result
     * at startup, before any picker composes. A pack record
     * carries resId 0 — it has no drawable in THIS app; its
     * artwork is the pack's own picker portrait (see
     * KaraokeApp.packPortrait), and the pickers render that
     * bitmap whenever resId == 0.
     */
    @Volatile
    var packDancers: List<Dancer> = emptyList()

    /**
     * v1.1.0: Amy is the ONLY dancer in the package — the
     * video pack ships her alone (the user's packaging rule:
     * first install shows only Amy, each future dancer
     * appends after her, and the pickers' "?" placeholder
     * always trails last). The other dancers' keys, labels
     * and name records survive in [DancerKeys] so old picks
     * and renames still resolve, but they are not selectable
     * and carry no artwork any more.
     *
     * v1.1.7: computed — the built-ins below, then
     * [packDancers] (already in canonical stage order from
     * discovery). With no packs installed this is exactly
     * the v1.1.0 list.
     */
    val ALL: List<Dancer>
        get() = BUILT_INS + packDancers

    private val BUILT_INS: List<Dancer> = listOf(
        Dancer(
            DancerKeys.MODERN, "Amy", R.drawable.dancer_modern_woman, R.drawable.dancer_modern_woman_invite,
            listOf(
                R.drawable.dancer_modern_woman_01, R.drawable.dancer_modern_woman_02,
                R.drawable.dancer_modern_woman_03, R.drawable.dancer_modern_woman_04,
                R.drawable.dancer_modern_woman_05, R.drawable.dancer_modern_woman_06,
                R.drawable.dancer_modern_woman_07, R.drawable.dancer_modern_woman_08,
                R.drawable.dancer_modern_woman_09, R.drawable.dancer_modern_woman_10,
                R.drawable.dancer_modern_woman_11, R.drawable.dancer_modern_woman_12,
                R.drawable.dancer_modern_woman_13, R.drawable.dancer_modern_woman_14,
                R.drawable.dancer_modern_woman_15, R.drawable.dancer_modern_woman_16,
                R.drawable.dancer_modern_woman_17, R.drawable.dancer_modern_woman_18,
                R.drawable.dancer_modern_woman_19, R.drawable.dancer_modern_woman_20,
                R.drawable.dancer_modern_woman_21, R.drawable.dancer_modern_woman_22,
                R.drawable.dancer_modern_woman_23, R.drawable.dancer_modern_woman_24,
                R.drawable.dancer_modern_woman_25, R.drawable.dancer_modern_woman_26,
                R.drawable.dancer_modern_woman_27, R.drawable.dancer_modern_woman_28,
                R.drawable.dancer_modern_woman_29, R.drawable.dancer_modern_woman_30,
                R.drawable.dancer_modern_woman_31, R.drawable.dancer_modern_woman_32,
                R.drawable.dancer_modern_woman_33, R.drawable.dancer_modern_woman_34,
                R.drawable.dancer_modern_woman_35, R.drawable.dancer_modern_woman_36,
                R.drawable.dancer_modern_woman_37, R.drawable.dancer_modern_woman_38,
                R.drawable.dancer_modern_woman_39, R.drawable.dancer_modern_woman_40,
                R.drawable.dancer_modern_woman_41, R.drawable.dancer_modern_woman_42,
                R.drawable.dancer_modern_woman_43, R.drawable.dancer_modern_woman_44,
                R.drawable.dancer_modern_woman_45, R.drawable.dancer_modern_woman_46,
                R.drawable.dancer_modern_woman_47, R.drawable.dancer_modern_woman_48,
                R.drawable.dancer_modern_woman_49, R.drawable.dancer_modern_woman_50,
                R.drawable.dancer_modern_woman_51, R.drawable.dancer_modern_woman_52,
                R.drawable.dancer_modern_woman_53, R.drawable.dancer_modern_woman_54,
                R.drawable.dancer_modern_woman_55, R.drawable.dancer_modern_woman_56,
                R.drawable.dancer_modern_woman_57, R.drawable.dancer_modern_woman_58,
                R.drawable.dancer_modern_woman_59, R.drawable.dancer_modern_woman_60,
                R.drawable.dancer_modern_woman_61, R.drawable.dancer_modern_woman_62,
                R.drawable.dancer_modern_woman_63, R.drawable.dancer_modern_woman_64,
                R.drawable.dancer_modern_woman_65, R.drawable.dancer_modern_woman_66,
                R.drawable.dancer_modern_woman_67, R.drawable.dancer_modern_woman_68,
                R.drawable.dancer_modern_woman_69, R.drawable.dancer_modern_woman_70,
                R.drawable.dancer_modern_woman_71, R.drawable.dancer_modern_woman_72,
                R.drawable.dancer_modern_woman_73, R.drawable.dancer_modern_woman_74,
                R.drawable.dancer_modern_woman_75, R.drawable.dancer_modern_woman_76,
                R.drawable.dancer_modern_woman_77, R.drawable.dancer_modern_woman_78,
                R.drawable.dancer_modern_woman_79, R.drawable.dancer_modern_woman_80,
                R.drawable.dancer_modern_woman_81, R.drawable.dancer_modern_woman_82,
                R.drawable.dancer_modern_woman_83, R.drawable.dancer_modern_woman_84,
                R.drawable.dancer_modern_woman_85, R.drawable.dancer_modern_woman_86,
                R.drawable.dancer_modern_woman_87, R.drawable.dancer_modern_woman_88,
                R.drawable.dancer_modern_woman_89, R.drawable.dancer_modern_woman_90,
                R.drawable.dancer_modern_woman_91, R.drawable.dancer_modern_woman_92,
                R.drawable.dancer_modern_woman_93, R.drawable.dancer_modern_woman_94,
                R.drawable.dancer_modern_woman_95, R.drawable.dancer_modern_woman_96,
                R.drawable.dancer_modern_woman_97, R.drawable.dancer_modern_woman_98,
                R.drawable.dancer_modern_woman_99, R.drawable.dancer_modern_woman_100,
            ),
            DanceMotion.Profile.MODERN,
            listOf(
                R.drawable.dancer_modern_woman_invite_01, R.drawable.dancer_modern_woman_invite_02, R.drawable.dancer_modern_woman_invite_03,
                R.drawable.dancer_modern_woman_invite_04, R.drawable.dancer_modern_woman_invite_05, R.drawable.dancer_modern_woman_invite_06,
            ),
            listOf(
                R.drawable.dancer_modern_woman_bow_01, R.drawable.dancer_modern_woman_bow_02,
            ),
            R.drawable.dancer_modern_woman_clap_open, R.drawable.dancer_modern_woman_clap_closed,
        ),
    )

    /** Unknown / unset keys fall back to the default (Amy). */
    fun byKey(key: String?): Dancer = ALL.firstOrNull { it.key == key } ?: ALL[0]

    fun indexOf(dancer: Dancer): Int = ALL.indexOf(dancer).coerceAtLeast(0)
}
