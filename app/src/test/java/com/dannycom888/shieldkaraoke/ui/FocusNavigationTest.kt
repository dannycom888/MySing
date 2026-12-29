package com.dannycom888.shieldkaraoke.ui

import androidx.compose.ui.input.key.Key
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v1.0.65 (the remote-controls-nothing repair): the rescue
 * net's pure logic, plus source pins for the focus wiring —
 * every screen's initial-focus anchor, the handoffs that
 * used to strand focus (singer pick, dancer dialog), and
 * the invariant that every interactive control is focusable
 * while the ambient layers carry no focusable at all.
 * Device verification on the Shield is still owed; these
 * pins keep the wiring from silently regressing.
 */
class FocusNavigationTest {

    // ---------- the rescue net's logic ----------

    @Test
    fun remoteNavigationKeysAreRecognised() {
        listOf(
            Key.DirectionUp, Key.DirectionDown,
            Key.DirectionLeft, Key.DirectionRight,
            Key.DirectionCenter, Key.Enter, Key.NumPadEnter,
        ).forEach { key ->
            assertTrue("$key must count as navigation", FocusRescue.isNavigationKey(key))
        }
    }

    @Test
    fun mediaAndBackKeysAreNotTheNetsBusiness() {
        // Media keys belong to the root's media handling and
        // Back to the BackHandlers; the net must never
        // swallow either.
        assertFalse(FocusRescue.isNavigationKey(Key.MediaPlayPause))
        assertFalse(FocusRescue.isNavigationKey(Key.Escape))
        assertFalse(FocusRescue.isNavigationKey(Key.A))
    }

    @Test
    fun rescueFiresOnlyIntoAVisibleFocusVacuum() {
        // v1.1.17: the criterion is the visible anchor
        // label, not any-node focus (the dual-focusable
        // chain held invisible focus and blocked rescue).
        assertTrue(FocusRescue.shouldRescue("none"))
        assertFalse(FocusRescue.shouldRescue("player:pause"))
        assertFalse(FocusRescue.shouldRescue("admin:wechat"))
        // v1.1.18 widened criterion: either signal fires.
        // Healthy focus needs label AND aggregate.
        assertFalse(FocusRescue.shouldRescue("player:pause", true))
        // Stale label, nothing actually focused: rescue.
        assertTrue(FocusRescue.shouldRescue("player:pause", false))
        // Focus resting somewhere unlabelled: rescue.
        assertTrue(FocusRescue.shouldRescue("none", true))
        assertTrue(FocusRescue.shouldRescue("none", false))
    }

    @Test
    fun noDualFocusableChainsRemain() {
        // v1.1.17 root cause pin: an explicit .focusable()
        // ahead of .onFocusChanged{}.clickable{} creates a
        // second, invisible focus node that swallows
        // CENTER and blinds the highlight observer
        // (reproduced in FocusChainRobolectricTest). No
        // production control may reintroduce it.
        val source = mainSource()
        assertFalse(source.contains(".focusable()"))
    }

    // ---------- wiring pins ----------

    private fun mainSource(): String =
        File("src/main/java/com/dannycom888/shieldkaraoke/ui/MainActivity.kt").readText()

    private fun slice(source: String, startMarker: String, endMarker: String): String {
        val start = source.indexOf(startMarker)
        assertTrue("marker missing: $startMarker", start >= 0)
        val end = source.indexOf(endMarker, start + startMarker.length)
        assertTrue("end marker missing: $endMarker", end > start)
        return source.substring(start, end)
    }

    @Test
    fun rootRescueNetIsWired() {
        val root = slice(mainSource(), "MaterialTheme {", "override fun onDestroy")
        assertTrue(root.contains("hasAnyFocus = it.hasFocus"))
        assertTrue(root.contains("focusHolderLabel, hasAnyFocus"))
        assertTrue(root.contains("FocusRescue.isNavigationKey(event.key)"))
        assertTrue(root.contains("rescueFocus()"))
        // v1.1.16: the net's primary key path sits at the
        // Activity dispatch layer, ahead of Compose focus.
        val source = mainSource()
        assertTrue(source.contains("override fun dispatchKeyEvent"))
        assertTrue(source.contains("KEYCODE_DPAD_CENTER"))
    }

    @Test
    fun rescueTargetsEachScreensAnchor() {
        val source = mainSource()
        // v1.1.18: each screen's rescue chain starts at
        // its anchor and falls back to always-composed
        // controls.
        assertTrue(source.contains("Screen.PLAYER -> listOf(playerControlRequester, gearRequester)"))
        assertTrue(source.contains("Screen.BROWSE -> listOf("))
        assertTrue(source.contains("browseInitialRequester, searchFieldRequester"))
        assertTrue(source.contains("Screen.ADMIN -> listOf(adminInitialRequester, wechatRequester)"))
    }

    @Test
    fun playerAnchorIsTheSharedOne() {
        val player = slice(mainSource(), "private fun PlayerScreen", "private fun QueuePanel")
        assertTrue(player.contains("val controlRequester = playerControlRequester"))
        // The entry effect still lands on the pause chip.
        assertTrue(player.contains("controlRequester.requestFocus()"))
    }

    @Test
    fun browseScreenRequestsItsAnchorOnEntry() {
        val browse = slice(mainSource(), "private fun BrowseScreen", "private fun BrandLogo")
        // v1.1.16: entry focus retries with a bound.
        assertTrue(browse.contains("requestFocusWithRetry(browseInitialRequester, \"browse:\")"))
        // …and the anchor rides the first entry card.
        assertTrue(browse.contains("Modifier.focusRequester(browseInitialRequester)"))
    }

    @Test
    fun adminScreenRequestsItsAnchorOnEntry() {
        val admin = slice(mainSource(), "private fun AdminScreen", "private fun AdminDancerRow")
        assertTrue(admin.contains("requestFocusWithRetry(adminInitialRequester, \"admin:\")"))
        assertTrue(admin.contains("Modifier.focusRequester(adminInitialRequester)"))
    }

    @Test
    fun entryCardCanCarryAnAnchor() {
        val card = slice(mainSource(), "private fun EntryCard", "private fun Chip")
        assertTrue(card.contains("modifier: Modifier = Modifier"))
        assertTrue(card.contains("modifier = modifier"))
        // v1.1.17: clickable's single focus node, observer
        // ahead of it — never an explicit .focusable().
        assertTrue(card.contains(".onFocusChanged"))
        assertFalse(card.contains(".focusable()"))
    }

    @Test
    fun pickingASingerHandsFocusToTheFirstSong() {
        val browse = slice(mainSource(), "private fun BrowseScreen", "private fun BrandLogo")
        // The disposed singer row must not take focus with
        // it: the click bumps the first-result hand-off.
        assertTrue(browse.contains("focusFirstResultTick++"))
    }

    @Test
    fun dancerDialogReturnsFocusToItsSongRow() {
        val source = mainSource()
        // Both exits of the dialog (pick and cancel) record
        // the return…
        assertEquals(
            2, source.split("browseRowFocusSongId = song.id").size - 1,
        )
        // …the browse rows carry per-song anchors…
        val browse = slice(source, "private fun BrowseScreen", "private fun BrandLogo")
        assertTrue(browse.contains("browseRowRequesters.getOrPut(song.id)"))
        // …and the return effect performs the move.
        assertTrue(browse.contains("browseRowRequesters[id]?.requestFocus()"))
        // The dialog itself still opens on the stored pick.
        val dialog = slice(source, "private fun TvDancerPickerDialog", "private fun TvDancerPickCard")
        assertTrue(dialog.contains("cardRequesters[preselected.key]?.requestFocus()"))
    }

    @Test
    fun everyInteractiveControlIsFocusable() {
        val source = mainSource()
        // The ten hand-rolled controls (Material3 Buttons in
        // dialogs are focusable by construction).
        listOf(
            "Chip", "GearButton", "EntryCard", "ListRow",
            "SearchField", "VoiceButton", "PanelActionChip",
            "QueuePanelRowItem", "TvDancerPickCard", "AdminDancerRow",
        ).forEach { name ->
            val start = source.indexOf("fun $name(")
            assertTrue("control missing: $name", start >= 0)
            val window = source.substring(start, minOf(start + 7000, source.length))
            // v1.1.17: focusable via clickable's single
            // node with the observer ahead of it.
            assertTrue("$name must stay focusable", window.contains(".clickable"))
            assertTrue("$name must observe focus", window.contains(".onFocusChanged"))
            assertFalse("$name dual-focusable chain", window.contains(".focusable()"))
        }
    }

    // ---------- v1.0.66: the admin page, path by path ----------

    @Test
    fun adminFocusPathsAreWired() {
        val source = mainSource()
        val admin = slice(source, "private fun AdminScreen", "private fun AdminDancerRow")
        // In through the gear, back through the same door.
        assertTrue(admin.contains("BackHandler { screen = adminReturnTo }"))
        assertTrue(admin.contains("screen = adminReturnTo"))
        // The folder card launches the system tree picker;
        // the page (and its focus owner) stays composed
        // across the round trip.
        assertTrue(admin.contains("ActivityResultContracts.OpenDocumentTree()"))
        assertTrue(admin.contains("picker.launch(null)"))
        // Rescan is a plain focusable card next to it.
        assertTrue(admin.contains("TvKey.RESCAN"))
        // The sweep-colour chips are the shared Chip.
        assertTrue(admin.contains("TvKey.SWEEP_GOLD"))
        assertTrue(admin.contains("TvKey.SWEEP_PINK"))
        // Restore-defaults goes through its confirm dialog.
        assertTrue(admin.contains("confirmRestoreNames = true"))
        assertTrue(admin.contains("TvKey.ADMIN_RESTORE_CONFIRM"))
        // The rename editor is the native dialog, and it
        // explicitly takes focus on show (the Leanback
        // keyboard follows it).
        val rename = slice(source, "private fun showRenameDialog", "private fun showSearchDialog")
        assertTrue(rename.contains("edit.requestFocus()"))
        assertTrue(rename.contains("setPositiveButton"))
        assertTrue(rename.contains("setNegativeButton"))
    }

    // ---------- v1.0.66: the TV order flow, handoff by handoff ----------

    @Test
    fun orderingFlowHandoffsAreWired() {
        val source = mainSource()
        val browse = slice(source, "private fun BrowseScreen", "private fun BrandLogo")
        // The search field carries its own anchor…
        assertTrue(browse.contains("focusRequester(searchFieldRequester)"))
        // …because the clear chip removes ITSELF with the
        // query: its click must hand focus to the field.
        val clearAt = browse.indexOf("TvKey.SEARCH_CLEAR")
        assertTrue("clear chip found", clearAt >= 0)
        assertTrue(
            browse.substring(clearAt, minOf(clearAt + 700, browse.length))
                .contains("refocusSearchField()"),
        )
        // The singer ✕ chip is the same shape: clearing the
        // singer removes the chip, so its click hands focus
        // to the first song row like a fresh query does.
        val singerChipAt = browse.indexOf("TvKey.SINGER_CHIP")
        assertTrue("singer chip found", singerChipAt >= 0)
        assertTrue(
            browse.substring(singerChipAt, minOf(singerChipAt + 700, browse.length))
                .contains("focusFirstResultTick++"),
        )
        // A fresh query (typed save or voice result) lands
        // on the first result — one shared move.
        assertTrue(source.contains("focusFirstResultTick++"))
        val query = slice(source, "private fun applyBrowseQuery", "private fun rescueFocus")
        assertTrue(query.contains("focusFirstResultTick++"))
        // Ordering while a song plays returns to the stage;
        // ordering into an idle stage starts the song (the
        // root's onShouldStart lands on the same screen) —
        // either way the player screen's entry anchor owns
        // the landing.
        assertTrue(
            source.contains(
                "if (app.state.queue.current != null) screen = Screen.PLAYER",
            ),
        )
        // The queue panel's focus machinery: expansion aims
        // at the play-now chip, exits land back on the bar,
        // and Back is two-stage while the panel has focus.
        val player = slice(source, "private fun PlayerScreen", "private fun QueuePanel")
        assertTrue(player.contains("PanelFocusTarget.PlayNowAction"))
        assertTrue(player.contains("focusTarget = PanelFocusTarget.ControlBar"))
        assertTrue(player.contains("BackHandler(enabled = panelFocused"))
    }

    @Test
    fun ambientLayersCarryNoFocusable() {
        // Bubbles, stars, beams, pools, reflections: pure
        // Canvas drawing — focus search must pass straight
        // through them to the controls.
        val dressing = File(
            "src/main/java/com/dannycom888/shieldkaraoke/ui/StageDressing.kt",
        ).readText()
        assertFalse(dressing.contains("focusable("))
        val spotlight = File(
            "src/main/java/com/dannycom888/shieldkaraoke/ui/Spotlight.kt",
        ).readText()
        assertFalse(spotlight.contains("focusable("))
    }

    @Test
    fun labelBookkeepingClearsOnlyItsOwnLabel() {
        // v1.1.18: gain claims, loss clears only its own —
        // a stale label vetoed rescue on v1.1.17 while the
        // remote stayed dead for the rest of the song.
        assertEquals(
            "player:pause",
            FocusRescue.labelAfter("none", "player:pause", true),
        )
        assertEquals(
            "none",
            FocusRescue.labelAfter("player:pause", "player:pause", false),
        )
        // Focus already moved on: the old holder's loss
        // callback must not clear the new holder's label.
        assertEquals(
            "player:replay",
            FocusRescue.labelAfter("player:replay", "player:pause", false),
        )
    }

    @Test
    fun focusWatchdogAndDialogFocusAreWired() {
        val source = mainSource()
        // Proactive recovery: vacuum re-anchors within
        // 500 ms without waiting for a press.
        assertTrue(source.contains("startFocusWatchdog()"))
        assertTrue(source.contains("private fun startFocusWatchdog()"))
        // Dialog buttons take labelled initial focus.
        assertTrue(source.contains("DialogConfirmButton"))
        assertTrue(source.contains("noteFocus(\"dialog:confirm\""))
        assertTrue(source.contains("noteFocus(\"dialog:cancel\""))
        // Every label write goes through noteFocus: no
        // bare holder assignments outside the root vacuum
        // reset and noteFocus itself.
        val bare = source.split("focusHolderLabel = \"")
            .size - 1
        assertEquals(1, bare)
    }
}
