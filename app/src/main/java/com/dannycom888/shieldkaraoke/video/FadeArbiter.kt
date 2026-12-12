package com.dannycom888.shieldkaraoke.video

/**
 * The armed special-crossfade decision (v1.1.14; the armed
 * state itself dates to v1.1.4's [PendingSpecialFade], which
 * this class replaces): a special-to-special (or
 * dance-to-special / special-to-dance) switch ARMS a fade
 * with the incoming slot and a duration, and the fade must
 * start only once the incoming texture holds a real frame —
 * before that the slot's first-frame gate keeps it undrawn
 * and there is nothing to fade TO.
 *
 * THE DEFECT THIS CLASS EXISTS TO CLOSE (device, Note10+,
 * user report 2026-12-11 on v1.1.13: "一开始舞台没人，十几秒
 * 后才出现" — the stage stands empty for the first ten-plus
 * seconds of every song, with Amy and Hannah alike): through
 * v1.1.13 the ONLY consumer of the armed fade was the
 * incoming player's `onRenderedFirstFrame` listener. The
 * song-start invite is the one switch whose incoming player
 * had rendered a first frame moments earlier for a DIFFERENT
 * item — slot 1's player first holds the dance entry's
 * preload, then the invite replaces it — and when that
 * callback does not re-fire for the replacement item, the
 * armed fade never starts: the incoming slot's alpha stays
 * 0 for the whole intro while the entry's park step disables
 * the outgoing slot, so NO slot is drawable until the dance
 * re-entry at the first sung line (a typical 10–15 s intro =
 * the user's "十几秒"). The outro switches never showed it:
 * their incoming players come off long-playing items, a path
 * where the callback does fire on the device.
 *
 * The arbiter makes the fire decision EXACTLY ONCE, from
 * whichever signal arrives first:
 *  - the player listener (the fast path — unchanged from
 *    v1.1.4 whenever it fires), or
 *  - the driver entries' guarantee loop, which polls the
 *    incoming slot's first-frame GATE — a state with its own
 *    independent signal (the SurfaceTexture frame-available
 *    callback also opens it) — and consumes the arm itself
 *    once a frame has demonstrably landed.
 * Whichever path consumes first wins; the other finds the
 * arm gone and does nothing, so the fade can never fire
 * twice or restart mid-blend.
 *
 * Threading mirrors the state it replaces: written and read
 * on the main thread (the driver entries arm it; the player
 * callbacks and the guarantee loops consume it — the player
 * callbacks deliver on the main thread); the volatiles are
 * belt and braces, as they were on PendingSpecialFade.
 */
class FadeArbiter {

    /** The slot a fade is armed for, or -1 when none is. */
    @Volatile
    var armedSlot: Int = -1
        private set

    @Volatile
    private var armedDurationMs: Long = 0L

    /** Arm a crossfade to [slot] over [durationMs]. A new
     *  arm replaces any previous one (a switch supersedes
     *  the switch before it). */
    fun arm(slot: Int, durationMs: Long) {
        armedSlot = slot
        armedDurationMs = durationMs
    }

    /** Drop any armed fade without firing it. */
    fun disarm() {
        armedSlot = -1
    }

    /** Is a fade currently armed for [slot]? */
    fun isArmedFor(slot: Int): Boolean = armedSlot == slot

    /**
     * Consume the fade armed for [slot]: returns its
     * duration — and disarms — the FIRST time it is called
     * for the armed slot, from whichever signal path gets
     * there first; every later call (and any call for a
     * different slot) returns null and leaves the arm as it
     * found it.
     */
    fun consumeFor(slot: Int): Long? {
        if (armedSlot != slot) return null
        val duration = armedDurationMs
        armedSlot = -1
        return duration
    }
}
