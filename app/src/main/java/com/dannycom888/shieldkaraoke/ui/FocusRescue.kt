package com.dannycom888.shieldkaraoke.ui

import androidx.compose.ui.input.key.Key

/**
 * v1.0.65: the remote-focus safety net's pure logic.
 *
 * The user's report on the real Shield: "the remote can't
 * control any button". The audit behind this version found
 * every control individually focusable, but focus itself
 * could be LOST — the browse and admin screens requested no
 * initial focus (the player screen's focused chip is disposed
 * on the way in, taking the focus owner with it), picking a
 * singer disposed the focused row without moving focus, and
 * nothing anywhere recovered from a lost focus owner. On a
 * touch phone none of that is visible; with only a D-pad it
 * is total: no focus, no visible focus indicator, no clicks.
 *
 * The net: the root tracks whether ANY node in the
 * composition holds focus (onFocusEvent's hasFocus), and a
 * navigation key that arrives while nothing is focused is
 * spent on re-anchoring focus to the current screen's
 * designated first control instead of being dropped. Each
 * screen ALSO requests its anchor on entry (the normal
 * path); the net is the guarantee that no sequence of
 * transitions, dialog dismissals or disposal races can
 * leave the app focus-less for more than one key press.
 *
 * v1.1.18: on v1.1.17 initial focus landed (pink glow,
 * focus=admin:wechat in diagnostics) and then the remote
 * died TWICE in five minutes of playback, staying dead
 * for the remainder — 「遥控器失效是全程失效」. The rescue
 * evidently never fired or never succeeded in the lost
 * state. The structural hole: the holder label was only
 * ever SET on focus gain and cleared only when the root
 * aggregate reported no focus anywhere. Focus resting on
 * an unlabelled node (a Material dialog button), or a
 * label left stale by a disposed holder while some other
 * node kept the aggregate true, reads as "focus stands"
 * to the net — no rescue, no glow, CENTER dead, forever.
 * The fixes: every focusable control labels itself on
 * gain AND clears its own label on loss ([labelAfter]),
 * dialog buttons included; the rescue criterion also
 * fires when the aggregate says nothing holds focus
 * whatever the label claims ([shouldRescue] two-arg); a
 * watchdog re-anchors proactively within half a second
 * of a vacuum, so recovery does not wait for a press;
 * and the rescue itself tries synchronously on the press,
 * walks a fallback anchor chain, and persists until the
 * label lands, recording its outcome for diagnostics.
 */
object FocusRescue {

    /** The keys a TV remote navigates and activates with.
     *  Back and media keys are deliberately NOT navigation
     *  keys here: Back belongs to the BackHandlers, media
     *  keys to the root's media handling, and neither may be
     *  swallowed by the net. */
    fun isNavigationKey(key: Key): Boolean =
        key == Key.DirectionUp || key == Key.DirectionDown ||
            key == Key.DirectionLeft || key == Key.DirectionRight ||
            key == Key.DirectionCenter || key == Key.Enter ||
            key == Key.NumPadEnter

    /** The net fires only into a VISIBLE focus vacuum —
     *  no anchor label stands focused. v1.1.17: the
     *  v1.1.16 criterion (any node holds focus) passed on
     *  the invisible dual-focusable node, so the net never
     *  fired while CENTER died. While a labelled control
     *  holds focus, key handling is the ordinary spatial
     *  navigation and the net stays out of the way. */
    fun shouldRescue(focusHolderLabel: String): Boolean =
        focusHolderLabel == "none"

    /** v1.1.18: the widened criterion. A stale label must
     *  not veto rescue: if the root aggregate says NOTHING
     *  holds focus, the label is lying (its holder was
     *  disposed) and the net fires whatever it claims.
     *  Conversely a "none" label with the aggregate true
     *  means focus rests somewhere unlabelled/invisible —
     *  also a vacuum from the sofa. Either signal alone
     *  fires; only label-stands AND aggregate-true is
     *  healthy focus. */
    fun shouldRescue(
        focusHolderLabel: String,
        hasAnyFocus: Boolean,
    ): Boolean =
        focusHolderLabel == "none" || !hasAnyFocus

    /** v1.1.18: label bookkeeping for one control. Gain
     *  claims the label; loss clears it ONLY if this
     *  control still owns it (focus may already have moved
     *  to the next control, whose gain fired first — its
     *  label must survive this control's loss callback).
     *  Through v1.1.17 loss never cleared, so the label
     *  could name a control that no longer held (or no
     *  longer existed in) the composition. */
    fun labelAfter(
        currentLabel: String,
        ownLabel: String,
        isFocused: Boolean,
    ): String = when {
        isFocused -> ownLabel
        currentLabel == ownLabel -> "none"
        else -> currentLabel
    }
}
