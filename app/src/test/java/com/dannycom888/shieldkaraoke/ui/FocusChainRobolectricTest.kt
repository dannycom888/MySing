package com.dannycom888.shieldkaraoke.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.printToLog
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * v1.1.17: the D-pad focus chain, proven in a real
 * composition under Robolectric — the proof v1.0.65 and
 * v1.1.16 never had (both shipped focus "fixes" that the
 * Shield then showed as focus=none / remote dead).
 *
 * The device failure (2026-12-26, Shield, v1.1.16):
 * every control carried the chain
 * `.focusable().onFocusChanged{}.clickable{}`. clickable
 * brings its OWN focusable node, so the chain had two:
 * the focusRequester bound the explicit one, the
 * onFocusChanged observer watched clickable's, and
 * CENTER was delivered to the explicit node whose
 * subtree key handling never reaches clickable. Focus
 * moved invisibly, nothing highlighted, OK did nothing.
 *
 * [oldChainIsTheDeviceFailure] reproduces that chain
 * verbatim and pins the failure; [fixedChainLandsFocus-
 * MovesAndActivates] proves the shipped chain
 * (`.onFocusChanged{}.clickable{}`, one focus node):
 * requestFocus lands visibly (the observer fires),
 * DPAD_RIGHT moves to the next control, CENTER
 * activates the focused one. A source pin in
 * FocusNavigationTest keeps every production control on
 * the fixed chain.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class FocusChainRobolectricTest {

    /** One control built with the pre-v1.1.17 chain. */
    @Composable
    private fun OldChainChip(
        label: String,
        requester: FocusRequester? = null,
        onFocused: () -> Unit,
        onClick: () -> Unit,
    ) {
        var focused by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .testTag(label)
                .size(120.dp, 48.dp)
                .then(
                    if (requester != null) Modifier.focusRequester(requester)
                    else Modifier,
                )
                .focusable()
                .onFocusChanged {
                    focused = it.isFocused
                    if (it.isFocused) onFocused()
                }
                .clickable { onClick() }
                .padding(8.dp),
        ) {
            Text(if (focused) "$label*" else label)
        }
    }

    /** One control built with the v1.1.17 chain — the
     *  exact modifier order every production control now
     *  uses (observer first, clickable's single node). */
    @Composable
    private fun FixedChainChip(
        label: String,
        requester: FocusRequester? = null,
        onFocused: () -> Unit,
        onClick: () -> Unit,
    ) {
        var focused by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .testTag(label)
                .size(120.dp, 48.dp)
                .then(
                    if (requester != null) Modifier.focusRequester(requester)
                    else Modifier,
                )
                .onFocusChanged {
                    focused = it.isFocused
                    if (it.isFocused) onFocused()
                }
                .clickable { onClick() }
                .padding(8.dp),
        ) {
            Text(if (focused) "$label*" else label)
        }
    }

    @Test
    fun oldChainIsTheDeviceFailure() = runComposeUiTest {
        val focusedLabels = mutableListOf<String>()
        val clicks = mutableListOf<String>()
        val first = FocusRequester()
        setContent {
            Row {
                OldChainChip("A", first, { focusedLabels += "A" }) { clicks += "A" }
                OldChainChip("B", null, { focusedLabels += "B" }) { clicks += "B" }
            }
            LaunchedEffect(Unit) {
                // Bounded retry, exactly as production's
                // requestFocusWithRetry: the first attempt
                // can land before the focus node attaches.
                repeat(50) {
                    if (first.requestFocus()) return@LaunchedEffect
                    kotlinx.coroutines.delay(50)
                }
            }
        }
        waitForIdle()
        // A D-pad press lands focus on the explicit node,
        // but the observer (the visible highlight / the
        // diagnostics label) never fires — the device
        // failure: focus exists, nothing shows it.
        onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        assertTrue(
            "old chain: observer must stay blind, got $focusedLabels",
            focusedLabels.isEmpty(),
        )
        onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        waitForIdle()
        assertTrue(
            "old chain: CENTER must not activate, got $clicks",
            clicks.isEmpty(),
        )
    }

    @Test
    fun fixedChainLandsFocusMovesAndActivates() = runComposeUiTest {
        val focusedLabels = mutableListOf<String>()
        val clicks = mutableListOf<String>()
        val first = FocusRequester()
        setContent {
            Row {
                FixedChainChip("A", first, { focusedLabels += "A" }) { clicks += "A" }
                FixedChainChip("B", null, { focusedLabels += "B" }) { clicks += "B" }
                FixedChainChip("C", null, { focusedLabels += "C" }) { clicks += "C" }
            }
            LaunchedEffect(Unit) {
                // Bounded retry, exactly as production's
                // requestFocusWithRetry: the first attempt
                // can land before the focus node attaches.
                repeat(50) {
                    if (first.requestFocus()) return@LaunchedEffect
                    kotlinx.coroutines.delay(50)
                }
            }
        }
        waitForIdle()
        // A D-pad press with nothing focused lands focus on
        // the first control — visibly (the observer fires).
        onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        assertEquals(listOf("A"), focusedLabels)

        // CENTER activates the focused control.
        onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        waitForIdle()
        assertEquals(listOf("A"), clicks)

        // DPAD_RIGHT moves focus to B, visibly.
        onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        assertEquals(listOf("A", "B"), focusedLabels)

        onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        waitForIdle()
        assertEquals(listOf("A", "B"), clicks)

        // And back left again.
        onRoot().performKeyInput { pressKey(Key.DirectionLeft) }
        waitForIdle()
        assertEquals(listOf("A", "B", "A"), focusedLabels)
        assertFalse(clicks.contains("C"))

        // The focusRequester binds the same visible node:
        // a semantics focus request on C fires C's observer.
        onNodeWithTag("C")
            .performSemanticsAction(SemanticsActions.RequestFocus)
        waitForIdle()
        assertEquals(listOf("A", "B", "A", "C"), focusedLabels)
    }

    /**
     * v1.1.18: focus lost mid-use, one press restores it.
     * On v1.1.17 the remote died twice in five minutes of
     * playback and stayed dead — the rescue never fired
     * or never landed. This composition replicates the
     * production wiring: controls label gain AND loss
     * through [FocusRescue.labelAfter], the root aggregate
     * resets the label on a vacuum, and the rescue move
     * is a synchronous requestFocus on the screen anchor
     * (what dispatchKeyEvent does on the press). The
     * focused control is disposed under the remote (queue
     * panel row, dialog button, screen switch — the loss
     * paths), then ONE rescue lands visible focus on the
     * anchor and CENTER activates it.
     */
    @Test
    fun focusLossThenOneRescueRestoresVisibleFocus() = runComposeUiTest {
        var label by mutableStateOf("none")
        var hasAnyFocus by mutableStateOf(false)
        var showDisposable by mutableStateOf(true)
        val clicks = mutableListOf<String>()
        val anchor = FocusRequester()
        val disposable = FocusRequester()

        @Composable
        fun LabelledChip(
            name: String,
            requester: FocusRequester,
            onClick: () -> Unit,
        ) {
            var focused by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .testTag(name)
                    .size(120.dp, 48.dp)
                    .focusRequester(requester)
                    .onFocusChanged {
                        focused = it.isFocused
                        label = FocusRescue.labelAfter(
                            label, name, it.isFocused,
                        )
                    }
                    .clickable { onClick() }
                    .padding(8.dp),
            ) {
                Text(if (focused) "$name*" else name)
            }
        }

        setContent {
            Column(
                modifier = Modifier
                    .onFocusEvent {
                        hasAnyFocus = it.hasFocus
                        if (!it.hasFocus) label = "none"
                    },
            ) {
                LabelledChip("anchor", anchor) { clicks += "anchor" }
                if (showDisposable) {
                    LabelledChip("row", disposable) { clicks += "row" }
                }
            }
        }
        waitForIdle()

        // Focus stands on the disposable row, labelled.
        runOnIdle { disposable.requestFocus() }
        waitForIdle()
        assertEquals("row", label)
        assertTrue(hasAnyFocus)
        assertFalse(FocusRescue.shouldRescue(label, hasAnyFocus))

        // The row is disposed under the remote (panel
        // drained, dialog dismissed, screen switched):
        // the label must not keep naming it. Compose may
        // auto-restore focus to the anchor (observed under
        // Robolectric) or leave a vacuum — either is
        // visible-focus-safe ONLY because the label tells
        // the truth about which happened.
        runOnIdle { showDisposable = false }
        waitForIdle()
        assertTrue(
            "label must not name the disposed holder, got $label",
            label == "none" || label == "anchor",
        )
        if (FocusRescue.shouldRescue(label, hasAnyFocus)) {
            // ONE rescue move — the synchronous anchor
            // request dispatchKeyEvent makes on the press.
            runOnIdle { anchor.requestFocus() }
            waitForIdle()
        }
        assertEquals("anchor", label)
        assertTrue(hasAnyFocus)

        // And CENTER activates the restored anchor.
        onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        waitForIdle()
        assertEquals(listOf("anchor"), clicks)
    }

    /**
     * v1.1.18: the hard vacuum — focus cleared outright
     * (touch-mode entry, window focus churn, a holder
     * disposed with nowhere to restore to). The label
     * reads "none", the rescue criterion fires, and one
     * synchronous anchor request — the press — restores
     * visible focus that CENTER can activate. This is
     * the state the Shield sat in for the rest of the
     * song on v1.1.17.
     */
    @Test
    fun clearedFocusThenOneRescueRestoresVisibleFocus() = runComposeUiTest {
        var label by mutableStateOf("none")
        var hasAnyFocus by mutableStateOf(false)
        val clicks = mutableListOf<String>()
        val anchor = FocusRequester()
        var anchorCanFocus by mutableStateOf(true)

        setContent {
            Column(
                modifier = Modifier.onFocusEvent {
                    hasAnyFocus = it.hasFocus
                    if (!it.hasFocus) label = "none"
                },
            ) {
                var focused by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .testTag("anchor")
                        .size(120.dp, 48.dp)
                        .focusRequester(anchor)
                        .focusProperties {
                            canFocus = anchorCanFocus
                        }
                        .onFocusChanged {
                            focused = it.isFocused
                            label = FocusRescue.labelAfter(
                                label, "anchor", it.isFocused,
                            )
                        }
                        .clickable { clicks += "anchor" }
                        .padding(8.dp),
                ) {
                    Text(if (focused) "anchor*" else "anchor")
                }
            }
        }
        waitForIdle()
        runOnIdle { anchor.requestFocus() }
        waitForIdle()
        assertEquals("anchor", label)

        // Focus vanishes entirely: the holder becomes
        // unfocusable under the remote (the disposal /
        // mode-entry vacuum; clearFocus is a no-op under
        // Robolectric's touch input mode, so eviction is
        // simulated structurally).
        runOnIdle { anchorCanFocus = false }
        waitForIdle()
        assertEquals("none", label)
        assertFalse(hasAnyFocus)
        assertTrue(FocusRescue.shouldRescue(label, hasAnyFocus))

        // One press = one synchronous rescue request
        // (the screen's anchor is focusable again by the
        // time the user presses, as on device).
        runOnIdle {
            anchorCanFocus = true
            anchor.requestFocus()
        }
        waitForIdle()
        assertEquals("anchor", label)
        assertTrue(hasAnyFocus)
        onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        waitForIdle()
        assertEquals(listOf("anchor"), clicks)
    }
}
