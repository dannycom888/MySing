package com.dannycom888.shieldkaraoke.ui

import com.dannycom888.shieldkaraoke.state.DancerKeys

/**
 * The song-changeover handover ceremony.
 *
 * v1.0.23's idea (2026-11-15): when a song finishes *fully* and a
 * real ordered song is waiting, the gap between songs is a little
 * stage ceremony instead of a plain countdown. Through v1.0.90
 * the ceremony was acted by the frame dancers (six-figure clap
 * row, group invite gesture, the keeper's solo invite).
 *
 * v1.1.0: the frame dancers are gone and the ceremony is a
 * VIDEO: the applause sound plays while the five dancers come
 * out together in the group invite clip (bow → open arms → the
 * presenting gesture), under the big card that announces the
 * next song; when the clip ends, the next song starts. One
 * segment, exactly the clip's length — the timeline is the
 * clip, not a chain of frame gestures. The keeper / exit /
 * solo-invite segments of the frame era are retired with the
 * frames: the next song's own intro opens with Amy's solo
 * invite clip at the big staging, which is where the handover
 * lands now.
 *
 * The ceremony runs ONLY on that path. No next song (home / idle
 * filler follows) keeps the plain applause send-off (the group
 * clap clip), and a song quit with 不唱了 gets neither applause
 * nor ceremony, exactly as before.
 *
 * Everything here is a pure function of the elapsed wall time
 * since the ceremony started, so the whole timeline is
 * unit-testable without a screen; the Activity only feeds it
 * elapsed time and renders what it says.
 */
object Ceremony {

    /** The one segment: the group invite clip, played whole
     *  (10 s — the clip's own length; the applause sound rides
     *  its opening seconds). */
    const val GROUP_INVITE_MS = 10_000L

    /** The whole ceremony: the group invite clip's length. */
    const val TOTAL_MS = GROUP_INVITE_MS

    enum class Phase { GROUP_INVITE, DONE }

    /** The phase at [elapsedMs] since the ceremony started.
     *  Negative elapsed (clock read before the start stamp)
     *  reads as the invite. */
    fun phaseAt(elapsedMs: Long): Phase =
        if (elapsedMs < TOTAL_MS) Phase.GROUP_INVITE else Phase.DONE

    /** Progress 0..1 within the ceremony (1 once DONE). */
    fun phaseProgress(elapsedMs: Long): Float =
        if (phaseAt(elapsedMs) == Phase.DONE) {
            1f
        } else {
            (elapsedMs.toFloat() / TOTAL_MS.toFloat()).coerceIn(0f, 1f)
        }

    /**
     * Which dancer the ceremony was locked in for: the one
     * chosen for the next song. [dancerKey] is the snapshot
     * frozen into the next entry when it was ordered (v1.0.52,
     * see QueueEntry.dancerKey); an unset or unknown key falls
     * back to the default dancer (Amy, index 0), the same
     * fallback Dancers.byKey applies. Resolution is by key
     * only — custom display names (v1.0.21) never affect who
     * dances. (v1.1.0: Amy is the only registered dancer, so
     * every key resolves to her index; the function stays the
     * one place the lock's keeper is resolved.)
     */
    fun keeperIndex(dancerKey: String?): Int =
        DancerKeys.ALL.indexOf(dancerKey).takeIf { it >= 0 } ?: 0

    /** What the driver should do when the ceremony's lock is
     *  re-checked. */
    enum class BoundaryAction {
        /** The locked next song is still the queue's current song:
         *  carry on with the ceremony. */
        CONTINUE,

        /** The locked song is gone but another song now heads the
         *  queue: drop the ceremony and start that song at once. */
        START_CURRENT,

        /** The queue has no current song at all anymore: drop the
         *  ceremony and fall back to the idle path (filler / home). */
        END_TO_IDLE,
    }

    /**
     * The interruption rule (v1.0.23): the ceremony is locked to
     * the next song chosen when it started. Queue edits that only
     * touch the *waiting* list (delete / promote / new orders)
     * never disturb it. If, when the lock is re-checked (at the
     * segment boundary and periodically through the clip — the
     * v1.1.0 timeline has a single segment, so the driver also
     * re-checks on a timer), the locked song is no longer the
     * queue's current song, the ceremony aborts and the driver
     * re-judges by whatever heads the queue then
     * ([BoundaryAction.START_CURRENT] /
     * [BoundaryAction.END_TO_IDLE]).
     */
    fun boundaryAction(lockedStillCurrent: Boolean, hasCurrent: Boolean): BoundaryAction =
        when {
            lockedStillCurrent -> BoundaryAction.CONTINUE
            hasCurrent -> BoundaryAction.START_CURRENT
            else -> BoundaryAction.END_TO_IDLE
        }
}
