package dev.dfd.xenolith.ui.ingame

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InGameMenuStateTest {
    private fun InGameMenuState.on(action: InGameAction) = select(actions().indexOf(action))

    @Test fun reopeningRestoresLastPageWithoutReopeningQuitConfirmation() {
        val session = InGameMenuState().show(pause = true).changePage(-1).on(InGameAction.QUIT).askToQuit()
        val reopened = session.hide().show(pause = false)
        assertEquals(InGamePage.SESSION, reopened.page)
        assertEquals(InGameAction.QUIT, reopened.action)
        assertFalse(reopened.confirmingQuit)
        assertFalse(reopened.pausedByMenu)
    }

    @Test fun navigationRetainsFocusPerPageAcrossOpenings() {
        val menu = InGameMenuState().show(pause = true).move(2)
        assertEquals(InGameAction.ANTIALIASING, menu.action)
        val system = menu.changePage(1)
        assertEquals(InGamePage.SYSTEM, system.page)
        assertEquals(InGameAction.FPS_LIMIT, system.action)
        val graphics = system.changePage(-1)
        assertEquals(2, graphics.selected)
        assertEquals(2, graphics.changePage(1).changePage(-1).selected)
        assertEquals(2, graphics.hide().show(pause = false).selected)
        assertFalse(graphics.hide().show(pause = false).pausedByMenu)
    }

    /** U01, round 2: nothing gets lost in the categories and groups, and nothing shows twice. */
    @Test fun everyOptionLivesOnExactlyOneCategoryAndGroup() {
        val placed = inGamePageActions.values.flatten()
        assertEquals(placed.size, placed.toSet().size)
        // Every option but the toggle belongs to exactly one category and group.
        assertEquals(InGameAction.entries.toSet() - InGameAction.MORE_OPTIONS, placed.toSet())
        assertTrue(advancedActions.all { it in placed })
        inGamePageActions.forEach { (page, actions) -> actions.forEach { assertNotNull("$it on $page", groupOf(page, it)) } }
        assertTrue(inGamePageActions.getValue(InGamePage.GRAPHICS).containsAll(listOf(InGameAction.DISPLAY_MODE, InGameAction.ANTIALIASING,
            InGameAction.SHARPNESS, InGameAction.WINFG, InGameAction.DRIVER_INFO)))
        assertTrue(inGamePageActions.getValue(InGamePage.SYSTEM).containsAll(listOf(InGameAction.FPS_LIMIT, InGameAction.SUSTAINED_PERFORMANCE)))
        assertTrue(inGamePageActions.getValue(InGamePage.HUD).containsAll(listOf(InGameAction.PERFORMANCE_HUD, InGameAction.HUD_LAYOUT,
            InGameAction.HUD_METRICS, InGameAction.HUD_OPACITY, InGameAction.HUD_COLORS)))
        assertTrue(inGamePageActions.getValue(InGamePage.CONTROLS).containsAll(listOf(InGameAction.CONTROL_STYLE,
            InGameAction.EDIT_TOUCH_LAYOUT, InGameAction.KEY_MAPPING, InGameAction.GYRO_CAMERA)))
        assertTrue(inGamePageActions.getValue(InGamePage.SESSION).containsAll(listOf(InGameAction.SCREENSHOT, InGameAction.RESUME,
            InGameAction.QUIT, InGameAction.AUTO_SAVE, InGameAction.UNDO_SESSION, InGameAction.MAKE_GLOBAL, InGameAction.SHARE_LOGS)))
    }

    @Test fun moreOptionsOpenInPlaceAndPerCategory() {
        val menu = InGameMenuState().show(pause = true)
        val closed = menu.actions(InGamePage.SYSTEM)
        assertEquals(InGameAction.MORE_OPTIONS, closed.last())
        assertTrue(closed.none { it in advancedActions })
        val toggle = closed.indexOf(InGameAction.MORE_OPTIONS)
        val open = menu.changePage(1).select(toggle).toggleAdvanced()
        assertEquals(InGameAction.MORE_OPTIONS, open.action)                       // still on the toggle
        assertEquals(toggle, open.selected)
        assertEquals(closed, open.actions().take(closed.size))                      // common ones unchanged
        assertTrue(InGameAction.SUSTAINED_PERFORMANCE in open.actions() && InGameAction.PERFORMANCE_HINTS in open.actions())
        // Refresh rate, cut-out transparency, shading rate, sustained, ADPF hints.
        assertEquals(5, open.advancedCount())
        assertEquals(closed.size + 5, open.count)
        // Other categories keep theirs closed; closing again hides them.
        assertTrue(open.actions(InGamePage.GRAPHICS).none { it in advancedActions })
        assertEquals(closed, open.toggleAdvanced().actions())
        // A selection inside the advanced list does not point past the end once closed.
        val deep = open.select(open.count - 1)
        assertEquals(toggle, deep.toggleAdvanced().selected)
    }

    @Test fun allActionsAreAccessibleViaMoreOptionsPerCategory() {
        val menu = InGameMenuState().show(pause = true)
        val graphics = menu.actions(InGamePage.GRAPHICS)
        assertTrue(InGameAction.DISPLAY_MODE in graphics && InGameAction.SCALING_EFFECT in graphics)
        assertEquals(graphics.size, menu.count)
        assertEquals(graphics.last(), menu.move(-1).action)
        val graphicsOpen = menu.toggleAdvanced()
        assertEquals(12, graphicsOpen.advancedCount())
        assertTrue(listOf(InGameAction.DITHER, InGameAction.DRIVER_INFO, InGameAction.WINFG, InGameAction.LSFG)
            .all { it in graphicsOpen.actions() })
        assertTrue(InGameAction.KEY_MAPPING in menu.actions(InGamePage.CONTROLS))
        val controlsOpen = menu.copy(page = InGamePage.CONTROLS).toggleAdvanced()
        assertTrue(InGameAction.UNBUFFERED_INPUT in controlsOpen.actions())
        val systemOpen = menu.copy(page = InGamePage.SYSTEM).toggleAdvanced()
        assertEquals(5, systemOpen.advancedCount())
        assertTrue(InGameAction.PERFORMANCE_HINTS in systemOpen.actions())
        assertTrue(InGameAction.MORE_OPTIONS in systemOpen.actions())
    }

    @Test fun captureFrameOnlyShowsInTheDiagnosticBuild() {
        val normal = InGameMenuState().show(pause = true).copy(page = InGamePage.SESSION).toggleAdvanced().actions()
        assertTrue(InGameAction.CAPTURE_FRAME !in normal)
        assertTrue(InGameAction.MARK_SCENE !in normal)
        assertTrue(InGameAction.SCREENSHOT in normal)
        // Behind "More options" (diagnostic actions), with CAPTURE_FRAME first.
        val session = InGameMenuState(frameTrace = true).show(pause = true).copy(page = InGamePage.SESSION)
        assertTrue(InGameAction.CAPTURE_FRAME !in session.actions())
        assertTrue(InGameAction.MARK_SCENE !in session.actions())
        val diagnostic = session.toggleAdvanced().actions()
        assertEquals(diagnostic.indexOf(InGameAction.MORE_OPTIONS) + 1, diagnostic.indexOf(InGameAction.CAPTURE_FRAME))
        assertTrue(InGameAction.MARK_SCENE in diagnostic)
        assertEquals(normal.size + 2, diagnostic.size)
    }

    /** Rows with nothing to act on (no TV, no imported LSFG file, no sustained mode) are left out. */
    @Test fun hiddenRowsLeaveTheListTheCountAndTheSelection() {
        val tv = setOf(InGameAction.EXTERNAL_DISPLAY, InGameAction.TV_MARGIN)
        val lsfg = setOf(InGameAction.LSFG, InGameAction.LSFG_MULTIPLIER, InGameAction.LSFG_TARGET, InGameAction.CLEAR_LSFG_CACHE)
        val open = InGameMenuState().show(pause = true).toggleAdvanced()
        val all = open.actions()
        val fewer = open.withHidden(tv + lsfg)
        assertEquals(all - tv - lsfg, fewer.actions())
        assertEquals(12 - 6, fewer.advancedCount())
        assertTrue(InGameAction.IMPORT_LSFG_DLL in fewer.actions() && InGameAction.WINFG in fewer.actions())
        // The selection on the last row stays inside the shorter list; the same set changes nothing.
        val last = open.select(open.count - 1)
        assertEquals(InGameAction.DRIVER_INFO, last.action)
        assertEquals(InGameAction.DRIVER_INFO, last.withHidden(tv + lsfg).action.also { assertNotNull(it) })
        assertTrue(fewer === fewer.withHidden(tv + lsfg))
        // The rows come back (a TV plugged in, the file imported) where they belong.
        assertEquals(all, fewer.withHidden(emptySet()).actions())
        // A category whose advanced rows are all hidden has no "More options".
        val system = InGameMenuState().copy(page = InGamePage.SYSTEM)
        val none = system.withHidden(advancedActions)
        assertTrue(InGameAction.MORE_OPTIONS !in none.actions())
        assertEquals(0, none.advancedCount())
    }

    /** Round 2: a row of chips (the HUD's metrics) has a cursor of its own for ←→. */
    @Test fun aChipCursorMovesWithinItsRowAndStartsOverElsewhere() {
        // What the HUD shows is chosen on the HUD's short list, not behind "More options".
        assertFalse(InGameAction.HUD_METRICS in advancedActions)
        val row = InGameMenuState().show(pause = true).copy(page = InGamePage.HUD).on(InGameAction.HUD_METRICS)
        assertEquals(InGameAction.HUD_METRICS, row.action)
        assertEquals(RowKind.MULTI, row.action!!.kind)
        val moved = row.moveChip(1, 8).moveChip(1, 8)
        assertEquals(2, moved.chip)
        assertEquals(7, moved.moveChip(10, 8).chip)
        assertEquals(0, moved.moveChip(-10, 8).chip)
        assertEquals(2, moved.select(moved.selected).chip)                         // the same row keeps it
        assertEquals(0, moved.move(1).chip)                                        // another row starts over
        assertEquals(0, moved.changePage(1).chip)
    }

    @Test fun everyRowHasAKindTheControllerCanWorkWith() {
        val adjustable = setOf(RowKind.CHOICE, RowKind.MULTI, RowKind.CYCLE, RowKind.TOGGLE, RowKind.SLIDER)
        // The options a player tunes the most are changed in place by ←→, not by a list of rows.
        listOf(InGameAction.DISPLAY_MODE, InGameAction.FPS_LIMIT, InGameAction.SCALING_EFFECT, InGameAction.VOLUME,
            InGameAction.HUD_LAYOUT, InGameAction.CONTROL_STYLE, InGameAction.AUTO_SAVE).forEach { assertTrue("$it", it.kind in adjustable) }
        assertEquals(RowKind.BUTTON, InGameAction.QUIT.kind)
        assertEquals(RowKind.INFO, InGameAction.DRIVER_INFO.kind)
    }

    @Test fun quitConfirmationCannotSwitchTabsAndCanBeCancelled() {
        val menu = InGameMenuState().show(pause = true).changePage(-1).on(InGameAction.QUIT).askToQuit()
        assertEquals(InGameAction.QUIT, menu.cancelQuit().action)
        assertEquals(InGamePage.SESSION, menu.changePage(1).page)
        assertEquals(1, menu.move(1).selected)
        assertTrue(menu.hide().show(pause = false).open)
        assertFalse(menu.hide().show(pause = false).confirmingQuit)
    }
}
