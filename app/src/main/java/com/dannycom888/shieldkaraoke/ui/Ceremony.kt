package com.dannycom888.shieldkaraoke.ui

import com.dannycom888.shieldkaraoke.state.DancerKeys

/**
 * The song-end show (v1.1.4 — the user's redesign after the
 * v1.1.3 device pass). It has TWO acts on two different
 * clocks, because the user's rules are stated over the
 * OUTRO — the instrumental tail after the last sung lyric
 * line, while the track is still playing:
 *
 * ACT 1 — THE OUTRO SHOW (driven by playback position,
 * [outroPhaseAt]). The moment the singing ends:
 *
 *  1. RETURN (2 s): NO FREEZE, and no standing-around
 *     stage either. The dancer returns SLOWLY from her
 *     last dance pose to her standing stance — a gradual
 *     crossfade into the idle clip over [RETURN_FADE_MS],
 *     never the v1.1.3 flash (the old OUTRO_HOLD froze the
 *     dance frame for 2 s and then cut to the standing
 *     frame; the user: "以后不要定格，慢慢回到站立状态").
 *  2. CELEBRATE (10 s): Amy's solo celebrate — jumping
 *     and clapping — in place at her dancing spot, under
 *     the applause sound. It plays exactly ONCE, never
 *     looped: a loop would make her jump again and again,
 *     which the user expressly forbade (the short-outro
 *     rule below). The stage enforces this at the player
 *     too (the celebrate's repeat mode is OFF).
 *  3. The outro is still playing: she KEEPS CLAPPING —
 *     clapping only, no more jumping (the packed clap
 *     loop, cut from the celebrate clip's grounded clap
 *     section) — UNLESS the outro is very long: when the
 *     time remaining to track end at this point exceeds
 *     [GROUP_EARLY_ENTER_REMAINING_MS], the whole group
 *     comes out early instead and plays the group clap
 *     loop until the track ends ("如果后奏非常长，可以在
 *     结束之前让全体出来欢呼鼓掌"). The complement — the
 *     user's short-outro rule, stated the same day: when
 *     the remaining time at this point is NOT over the
 *     threshold, the group stays off-stage and Amy's
 *     clap-only loop runs to the track's end; a shorter
 *     outro still (over before the celebrate finishes)
 *     simply truncates the celebrate's single play —
 *     under no outro length does the celebrate repeat.
 *
 * ACT 2 — THE POST-TRACK CEREMONY (wall clock from track
 * end, [phaseAt]): the GROUP INVITE alone (10 s), then
 * the next song. A song whose outro show could not run
 * (no LRC, or an LRC whose last line ends at/past the
 * track's end — no measurable outro) keeps a send-off:
 * its post-track ceremony is the solo celebrate (10 s)
 * followed by the group invite. A song quit with 不唱了
 * gets neither act, exactly as before. Ordered and
 * filler songs are treated alike throughout (the v1.1.2
 * rule: a random fill is still a performance).
 *
 * The early group entry is a latch stated over the outro
 * LENGTH, and it is the same latch the user stated over
 * the remaining time: the group is planned iff
 * `outroLength > RETURN + CELEBRATE + 12 s`, which is
 * exactly "remaining at the clap phase's entry (= outro
 * length − RETURN − CELEBRATE) exceeds 12 s". Stated over
 * the length, the decision is a pure function of the song
 * and can never flap mid-outro as the remaining time
 * ticks down through 12 s.
 *
 * v1.1.5 (Bug 2): the CELEBRATE phase is gated on the
 * celebrate CLIP's actual completion, not the position
 * clock alone. Through v1.1.4 the phase ended at the
 * fixed RETURN + CELEBRATE position boundary — but the
 * clip only starts playing after its stage entry loads
 * it (the return melt's machinery, then the celebrate's
 * own prepare / first frame / gate / fade), so every
 * millisecond of that latency was subtracted from the
 * window's front, and on a long outro the group replaced
 * the stage while Amy had jumped but not yet begun to
 * clap (the user's report on 《大地》: "amy跳跃后还没有开始
 * 鼓掌，后面全体都出来了"). [outroPhaseAt] now takes the
 * stage's completion report: past its window the phase
 * HOLDS at CELEBRATE until the clip has played to its
 * end, bounded by [CELEBRATE_OVERRUN_MS] so a celebrate
 * that never plays (a video failure already falls the
 * session back) cannot hold the clap phases hostage.
 * The 12 s remaining-time basis above does NOT change.
 *
 * Everything here is a pure function of its inputs, so
 * the whole show is unit-testable without a screen; the
 * Activity only feeds it positions and renders what it
 * says.
 */
object Ceremony {

    // ---- act 1: the outro show (playback-position clock) ----

    /** How long the slow return to stance takes, in ms of
     *  playback position past the last sung line. The
     *  crossfade into the idle clip ([RETURN_FADE_MS])
     *  starts as soon as the idle clip's first frame lands
     *  and runs inside this window. */
    const val RETURN_MS = 2_000L

    /** The dance→stance crossfade's duration: the return
     *  must read as a slow melt, never a cut — most of the
     *  [RETURN_MS] window, at the stage's special-fade
     *  mechanism (see AmyVideoFigure's specialFadeMs). */
    const val RETURN_FADE_MS = 1_800L

    /** Act 1, phase 2: Amy's solo celebrate clip, played
     *  whole (10 s — the clip's own length). */
    const val CELEBRATE_MS = 10_000L

    /** v1.1.5: the bounded backstop on the celebrate
     *  phase's completion hold (see the object's doc):
     *  past RETURN + CELEBRATE + this much outro elapsed,
     *  the clap phases proceed even if the stage never
     *  reported the celebrate clip's end. A celebrate that
     *  merely loaded slowly is long done by then (its own
     *  first-frame watchdog fires at 8 s and falls the
     *  session back); the backstop exists so a signal that
     *  never arrives cannot freeze the outro show. */
    const val CELEBRATE_OVERRUN_MS = 6_000L

    /** The long-outro rule: at the clap phase's entry, if
     *  more than this much track remains, the group comes
     *  out early (see the object's doc for the equivalent
     *  outro-length form [groupClapPlanned] uses). */
    const val GROUP_EARLY_ENTER_REMAINING_MS = 12_000L

    enum class OutroPhase { NONE, RETURN, CELEBRATE, SOLO_CLAP, GROUP_CLAP }

    /**
     * The outro's length: from the last sung line's end to
     * the track's end. 0 when there is no measurable outro
     * — no LRC (a null [lastLyricEndMs]), an unknown
     * duration, or a last line ending at/past the track's
     * end. A 0-length outro means act 1 cannot run and the
     * song takes the no-outro post-track timeline instead.
     */
    fun outroLengthMs(lastLyricEndMs: Long?, durationMs: Long): Long {
        if (lastLyricEndMs == null || durationMs <= 0L) return 0L
        return (durationMs - lastLyricEndMs).coerceAtLeast(0L)
    }

    /**
     * Is the group clap planned for an outro of
     * [outroLengthMs]? True iff the remaining time at the
     * clap phase's entry exceeds
     * [GROUP_EARLY_ENTER_REMAINING_MS] — the latch form of
     * the user's long-outro rule (see the object's doc).
     */
    fun groupClapPlanned(outroLengthMs: Long): Boolean =
        outroLengthMs > RETURN_MS + CELEBRATE_MS + GROUP_EARLY_ENTER_REMAINING_MS

    /**
     * Act 1's phase at [outroElapsedMs] past the last sung
     * line, for an outro of [outroLengthMs]. NONE before
     * the outro, for a song with no measurable outro, and
     * once the track has ended (act 2 owns the stage then).
     * The phases run in the user's order — slow return,
     * celebrate, then clapping (solo, or the group when
     * [groupClapPlanned]) until the track ends. A short
     * outro simply truncates the sequence wherever the
     * track ends; it never skips ahead.
     *
     * [celebrateClipDone] is the stage's report that the
     * celebrate clip has played to its end (v1.1.5 — see
     * the object's doc): the CELEBRATE window is the
     * phase's MINIMUM run, not its trigger. Past the
     * window the phase holds at CELEBRATE until the clip
     * is done — the group (or the solo clap) can therefore
     * never enter before Amy's jump AND clap have both
     * been seen — bounded by [CELEBRATE_OVERRUN_MS]. The
     * parameter is required (no default) so every caller
     * must state the clip's state explicitly.
     */
    fun outroPhaseAt(
        outroElapsedMs: Long,
        outroLengthMs: Long,
        celebrateClipDone: Boolean,
    ): OutroPhase = when {
        outroLengthMs <= 0L || outroElapsedMs < 0L -> OutroPhase.NONE
        outroElapsedMs >= outroLengthMs -> OutroPhase.NONE
        outroElapsedMs < RETURN_MS -> OutroPhase.RETURN
        outroElapsedMs < RETURN_MS + CELEBRATE_MS -> OutroPhase.CELEBRATE
        !celebrateClipDone &&
            outroElapsedMs <
                RETURN_MS + CELEBRATE_MS + CELEBRATE_OVERRUN_MS ->
            OutroPhase.CELEBRATE
        groupClapPlanned(outroLengthMs) -> OutroPhase.GROUP_CLAP
        else -> OutroPhase.SOLO_CLAP
    }

    // ---- act 2: the post-track ceremony (wall clock) ----

    /** No-outro timeline, segment 1: Amy's solo celebrate
     *  clip, played whole (10 s). Songs whose outro show
     *  ran never see this segment — their celebrate already
     *  played during the outro. */
    const val SOLO_CELEBRATE_MS = 10_000L

    /** Final segment of both timelines: the group invite
     *  clip, played whole (10 s — bow → open arms → the
     *  presenting gesture), whether or not a next song is
     *  queued. */
    const val GROUP_INVITE_MS = 10_000L

    enum class Phase { SOLO_CELEBRATE, GROUP_INVITE, DONE }

    /** Act 2's length for a song: the invite alone when
     *  its outro show ran, celebrate + invite when it did
     *  not. */
    fun totalMs(outroShowRan: Boolean): Long =
        if (outroShowRan) {
            GROUP_INVITE_MS
        } else {
            SOLO_CELEBRATE_MS + GROUP_INVITE_MS
        }

    /** Act 2's phase at [elapsedMs] since the track ended.
     *  Negative elapsed (clock read before the start stamp)
     *  reads as the timeline's first phase. */
    fun phaseAt(elapsedMs: Long, outroShowRan: Boolean): Phase = when {
        outroShowRan ->
            if (elapsedMs < GROUP_INVITE_MS) Phase.GROUP_INVITE else Phase.DONE
        elapsedMs < SOLO_CELEBRATE_MS -> Phase.SOLO_CELEBRATE
        elapsedMs < SOLO_CELEBRATE_MS + GROUP_INVITE_MS -> Phase.GROUP_INVITE
        else -> Phase.DONE
    }

    /** Progress 0..1 across act 2 (1 once DONE). */
    fun phaseProgress(elapsedMs: Long, outroShowRan: Boolean): Float =
        if (phaseAt(elapsedMs, outroShowRan) == Phase.DONE) {
            1f
        } else {
            (elapsedMs.toFloat() / totalMs(outroShowRan).toFloat()).coerceIn(0f, 1f)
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

    /**
     * v1.1.19: an order that lands while the post-track
     * ceremony is running must NOT start at once. The queue
     * is idle in that window (the finished song already
     * advanced), so the order path read it as "stage free,
     * start now" — and startSong clears the ceremony,
     * cutting the group invite before it appeared or
     * mid-gesture (the user's 2026-12-27 report: 全体邀请
     * 有时没出现 — "sometimes" was exactly the nights
     * someone ordered during the ceremony). The ceremony
     * driver starts whatever heads the queue when act 2
     * completes, so deferring loses nothing.
     */
    fun deferOrderStart(ceremonyRunning: Boolean): Boolean =
        ceremonyRunning
}
