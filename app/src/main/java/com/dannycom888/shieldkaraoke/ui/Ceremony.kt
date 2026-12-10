package com.dannycom888.shieldkaraoke.ui

import com.dannycom888.shieldkaraoke.state.DancerKeys

/**
 * The song-end ceremony (v1.1.2 — the user's design, settled
 * across the v1.1.0 device pass and four clarifications on
 * 2026-12-10).
 *
 * EVERY song that finishes fully gets the same ceremony —
 * an ordered song or an idle-filler song alike ("没人点歌就
 * 随便选歌，动作也在": a random fill is still a performance,
 * so its actions are all there too). A song quit with 不唱了
 * gets no ceremony at all, exactly as before. The sequence:
 *
 *  0. (during the outro, unchanged) the solo dancer freezes
 *     her last pose for 2 s, then stands breathing until the
 *     music ends — [DancerActivity]'s outro phases, not this
 *     object's timeline;
 *  1. SOLO CELEBRATE (10 s): Amy celebrates ALONE, in place
 *     at her dancing spot at dance staging, under the
 *     applause sound — "先在跳舞原地单独欢呼鼓掌";
 *  2. GROUP CLAP (10 s): all five dancers come out and
 *     clap, the applause sound riding this segment's
 *     opening too — "然后全体推前鼓掌";
 *  3. GROUP INVITE (10 s): the five play the group invite
 *     clip (bow → open arms → the presenting gesture) —
 *     played whether or not a next song is queued ("没有
 *     下一首，还是有邀请动作").
 *
 * Only then does the next song start — and the ONLY
 * difference a queued next song makes is that playback
 * starts it; with none, the stage falls back to the idle
 * path (the next filler pick). The big next-song card rides
 * the two group segments when a next song exists.
 *
 * History: v1.0.23 introduced the handover ceremony for the
 * with-next-song path only (frame dancers then); v1.1.0
 * shrank it to the group invite video alone and left the
 * solo celebrate clip packaged but unplayed, the no-next
 * send-off a short group-clap window, and long outros an
 * extra position-gated group clap (the retired OutroClap).
 * The user's v1.1.2 design replaces all of that with the
 * one unconditional timeline above: the outro-gated clap is
 * gone (the group clap has a fixed seat in the ceremony
 * now), and the v1.0.23 lock/interruption rule is retired
 * with it — the ceremony belongs to the FINISHED song, so
 * queue edits during it never abort it; when it ends, the
 * driver simply starts whatever heads the queue then.
 *
 * Everything here is a pure function of the elapsed wall
 * time since the ceremony started, so the whole timeline
 * is unit-testable without a screen; the Activity only
 * feeds it elapsed time and renders what it says.
 */
object Ceremony {

    /** Segment 1: Amy's solo celebrate clip, played whole
     *  (10 s — the clip's own length). */
    const val SOLO_CELEBRATE_MS = 10_000L

    /** Segment 2: the group clap scene (10 s). v1.1.3:
     *  the Amy-holding-Hannah take — the asset is three
     *  cycles of a 3 s seamless loop (~9 s), so the group
     *  stage's looping player shows the cheer/clap cycle
     *  continuously across the whole segment. */
    const val GROUP_CLAP_MS = 10_000L

    /** Segment 3: the group invite clip, played whole
     *  (10 s). v1.1.3: the Amy-holding-Hannah take. */
    const val GROUP_INVITE_MS = 10_000L

    /** The whole ceremony: the three clips back to back. */
    const val TOTAL_MS = SOLO_CELEBRATE_MS + GROUP_CLAP_MS + GROUP_INVITE_MS

    enum class Phase { SOLO_CELEBRATE, GROUP_CLAP, GROUP_INVITE, DONE }

    /** The phase at [elapsedMs] since the ceremony started.
     *  Negative elapsed (clock read before the start stamp)
     *  reads as the celebrate. */
    fun phaseAt(elapsedMs: Long): Phase = when {
        elapsedMs < SOLO_CELEBRATE_MS -> Phase.SOLO_CELEBRATE
        elapsedMs < SOLO_CELEBRATE_MS + GROUP_CLAP_MS -> Phase.GROUP_CLAP
        elapsedMs < TOTAL_MS -> Phase.GROUP_INVITE
        else -> Phase.DONE
    }

    /** Progress 0..1 across the whole ceremony (1 once DONE). */
    fun phaseProgress(elapsedMs: Long): Float =
        if (phaseAt(elapsedMs) == Phase.DONE) {
            1f
        } else {
            (elapsedMs.toFloat() / TOTAL_MS.toFloat()).coerceIn(0f, 1f)
        }

    /**
     * Which dancer a song's pick resolves to: the snapshot
     * frozen into the entry when it was ordered (v1.0.52,
     * see QueueEntry.dancerKey); an unset or unknown key
     * falls back to the default dancer (Amy, index 0), the
     * same fallback Dancers.byKey applies. Resolution is
     * by key only — custom display names (v1.0.21) never
     * affect who dances. (v1.1.0: Amy is the only
     * registered dancer, so every key resolves to her
     * index.)
     */
    fun keeperIndex(dancerKey: String?): Int =
        DancerKeys.ALL.indexOf(dancerKey).takeIf { it >= 0 } ?: 0
}
