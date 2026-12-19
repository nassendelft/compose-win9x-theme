package nl.ncaj.theme.win9x

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.controls.TaskbarItem
import nl.ncaj.theme.win9x.controls.TaskbarState
import nl.ncaj.theme.win9x.controls.TaskbarWindowAction
import nl.ncaj.theme.win9x.controls.Win9xShellStyle
import nl.ncaj.theme.win9x.controls.calculateTaskbarButtonWidthPx
import nl.ncaj.theme.win9x.controls.formatWin9xClockDate
import nl.ncaj.theme.win9x.controls.formatWin9xClockTime
import nl.ncaj.theme.win9x.controls.resolveDefaultWin9xShellStyle
import nl.ncaj.theme.win9x.controls.resolveDraggedQuickLaunchWidthPx
import nl.ncaj.theme.win9x.controls.resolveDraggedTaskbarRowCount
import nl.ncaj.theme.win9x.controls.resolveTaskbarHeightDp
import nl.ncaj.theme.win9x.controls.resolveTaskbarPrimaryClickAction
import nl.ncaj.theme.win9x.controls.resolveTaskbarWindowMenuState
import nl.ncaj.theme.win9x.vector.Win9xShellIcons
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TaskbarAndStartMenuTest {

    @Test
    fun clampPopupPositionAnchorsAboveWhenRequestedAndRoomExists() {
        val bounds = IntRect(left = 0, top = 0, right = 800, bottom = 600)
        // Anchor near bottom taskbar (y = 572), popup height = 220 -> should sit flush at y = 352
        val bottomAnchored = clampPopupPosition(
            anchor = IntOffset(2, 572),
            popupSize = IntSize(180, 220),
            bounds = bounds,
            anchorAbove = true,
        )
        assertEquals(IntOffset(2, 352), bottomAnchored)

        // Anchor in the middle of the screen (y = 300) still opens ABOVE when anchorAbove = true
        val midAnchored = clampPopupPosition(
            anchor = IntOffset(20, 300),
            popupSize = IntSize(180, 220),
            bounds = bounds,
            anchorAbove = true,
        )
        assertEquals(IntOffset(20, 80), midAnchored)

        // Anchor too close to top (y = 40) flips below when room exists below
        val topFlipped = clampPopupPosition(
            anchor = IntOffset(20, 40),
            popupSize = IntSize(180, 220),
            bounds = bounds,
            anchorAbove = true,
        )
        assertEquals(IntOffset(20, 40), topFlipped)
    }

    @Test
    fun taskbarButtonWidthCapsAtMaxAndShrinksEvenlyDownToMin() {
        // 1 item in 500px -> capped at 160px
        assertEquals(
            160,
            calculateTaskbarButtonWidthPx(
                availableWidthPx = 500,
                itemCount = 1,
                spacingPx = 3,
                maxButtonWidthPx = 160,
                minButtonWidthPx = 28,
            ),
        )
        // 2 items in 500px -> still 160px each
        assertEquals(
            160,
            calculateTaskbarButtonWidthPx(
                availableWidthPx = 500,
                itemCount = 2,
                spacingPx = 3,
                maxButtonWidthPx = 160,
                minButtonWidthPx = 28,
            ),
        )
        // 4 items in 400px with 3px spacing -> (400 - 9) / 4 = 97px
        assertEquals(
            97,
            calculateTaskbarButtonWidthPx(
                availableWidthPx = 400,
                itemCount = 4,
                spacingPx = 3,
                maxButtonWidthPx = 160,
                minButtonWidthPx = 28,
            ),
        )
        // 4 items split across 2 rows -> 2 columns -> 160px each in 400px
        assertEquals(
            160,
            calculateTaskbarButtonWidthPx(
                availableWidthPx = 400,
                itemCount = 4,
                spacingPx = 3,
                maxButtonWidthPx = 160,
                minButtonWidthPx = 28,
                rowCount = 2,
            ),
        )
        // Many items -> clamped to minButtonWidthPx
        assertEquals(
            28,
            calculateTaskbarButtonWidthPx(
                availableWidthPx = 200,
                itemCount = 20,
                spacingPx = 3,
                maxButtonWidthPx = 160,
                minButtonWidthPx = 28,
            ),
        )
        assertEquals(0, calculateTaskbarButtonWidthPx(400, 0, 3, 160, 28))
    }

    @Test
    fun taskbarPrimaryClickAndContextMenuStatesMatchWin9xRules() {
        val activeRestored = TaskbarItem(id = 1, title = "Doc", isActive = true, isMinimized = false, isMaximized = false)
        assertEquals(TaskbarWindowAction.Minimize, resolveTaskbarPrimaryClickAction(activeRestored))
        val activeMenu = resolveTaskbarWindowMenuState(activeRestored)
        assertFalse(activeMenu.restoreEnabled)
        assertTrue(activeMenu.minimizeEnabled)
        assertTrue(activeMenu.maximizeEnabled)
        assertTrue(activeMenu.closeEnabled)

        val minimized = TaskbarItem(id = 2, title = "Min", isActive = false, isMinimized = true, isMaximized = false)
        assertEquals(TaskbarWindowAction.Restore, resolveTaskbarPrimaryClickAction(minimized))
        val minimizedMenu = resolveTaskbarWindowMenuState(minimized)
        assertTrue(minimizedMenu.restoreEnabled)
        assertFalse(minimizedMenu.minimizeEnabled)
        assertTrue(minimizedMenu.maximizeEnabled)

        val maximizedLocked = TaskbarItem(
            id = 3,
            title = "Max",
            isActive = true,
            isMinimized = false,
            isMaximized = true,
            minimizable = false,
            closeEnabled = false,
        )
        assertEquals(TaskbarWindowAction.Restore, resolveTaskbarPrimaryClickAction(maximizedLocked))
        val maxMenu = resolveTaskbarWindowMenuState(maximizedLocked)
        assertTrue(maxMenu.restoreEnabled)
        assertFalse(maxMenu.minimizeEnabled)
        assertFalse(maxMenu.maximizeEnabled)
        assertFalse(maxMenu.closeEnabled)
    }

    @Test
    fun taskbarClockFormattingCovers12Hour24HourAndDateTooltip() {
        assertEquals("12:00 AM", formatWin9xClockTime(0, 0, use24Hour = false))
        assertEquals("12:05 PM", formatWin9xClockTime(12, 5, use24Hour = false))
        assertEquals("2:50 PM", formatWin9xClockTime(14, 50, use24Hour = false))
        assertEquals("00:05", formatWin9xClockTime(0, 5, use24Hour = true))
        assertEquals("14:50", formatWin9xClockTime(14, 50, use24Hour = true))

        assertEquals(
            "Saturday, December 19, 2026",
            formatWin9xClockDate(year = 2026, month1To12 = 12, dayOfMonth = 19, dayOfWeek1MonTo7Sun = 6),
        )
        assertEquals(
            "Sunday, January 1, 1998",
            formatWin9xClockDate(year = 1998, month1To12 = 1, dayOfMonth = 1, dayOfWeek1MonTo7Sun = 7),
        )
    }

    @Test
    fun taskbarStateTogglesOpenAndCloseAndResetsQuickLaunchWidth() {
        val state = TaskbarState()
        assertFalse(state.isStartMenuOpen)
        assertEquals(1, state.rowCount)
        assertNull(state.quickLaunchWidth)
        state.openStartMenu()
        assertTrue(state.isStartMenuOpen)
        state.toggleStartMenu()
        assertFalse(state.isStartMenuOpen)
        state.toggleStartMenu()
        assertTrue(state.isStartMenuOpen)
        state.closeStartMenu()
        assertFalse(state.isStartMenuOpen)

        state.quickLaunchWidth = 96.dp
        assertEquals(96.dp, state.quickLaunchWidth)
        state.resetQuickLaunchWidth()
        assertNull(state.quickLaunchWidth)
    }

    @Test
    fun shellStyleAutoResolvesFromColorScheme() {
        assertEquals(Win9xShellStyle.Windows95, resolveDefaultWin9xShellStyle(Win9xColorSchemes.windowsStandard()))
        assertEquals(Win9xShellStyle.Windows98, resolveDefaultWin9xShellStyle(Win9xColorSchemes.windows98()))
        assertEquals("95", Win9xShellStyle.Windows95.defaultBannerVersion)
        assertEquals("98", Win9xShellStyle.Windows98.defaultBannerVersion)
    }

    @Test
    fun taskbarResizeHelpersComputeRowsHeightsAndQuickLaunchWidths() {
        assertEquals(28.dp, resolveTaskbarHeightDp(1))
        assertEquals(52.dp, resolveTaskbarHeightDp(2))
        assertEquals(76.dp, resolveTaskbarHeightDp(3))

        assertEquals(1, resolveDraggedTaskbarRowCount(startRowCount = 1, totalDragUpPx = 8f, rowStepPx = 24f, maxRows = 4))
        assertEquals(2, resolveDraggedTaskbarRowCount(startRowCount = 1, totalDragUpPx = 24f, rowStepPx = 24f, maxRows = 4))
        assertEquals(4, resolveDraggedTaskbarRowCount(startRowCount = 1, totalDragUpPx = 200f, rowStepPx = 24f, maxRows = 4))
        assertEquals(1, resolveDraggedTaskbarRowCount(startRowCount = 3, totalDragUpPx = -120f, rowStepPx = 24f, maxRows = 4))

        assertEquals(90f, resolveDraggedQuickLaunchWidthPx(startWidthPx = 60f, totalDragRightPx = 30f, minWidthPx = 24f, maxWidthPx = 200f))
        assertEquals(24f, resolveDraggedQuickLaunchWidthPx(startWidthPx = 60f, totalDragRightPx = -100f, minWidthPx = 24f, maxWidthPx = 200f))
        assertEquals(200f, resolveDraggedQuickLaunchWidthPx(startWidthPx = 60f, totalDragRightPx = 300f, minWidthPx = 24f, maxWidthPx = 200f))
    }

    @Test
    fun shellIconsBuildValid16x16PixelArtVectors() {
        val icons = listOf(
            Win9xShellIcons.WindowsFlag,
            Win9xShellIcons.Folder,
            Win9xShellIcons.Programs,
            Win9xShellIcons.Documents,
            Win9xShellIcons.Settings,
            Win9xShellIcons.Find,
            Win9xShellIcons.Help,
            Win9xShellIcons.Run,
            Win9xShellIcons.ShutDown,
            Win9xShellIcons.ShowDesktop,
            Win9xShellIcons.Volume,
            Win9xShellIcons.VolumeMuted,
            Win9xShellIcons.Window,
            Win9xShellIcons.Notepad,
            Win9xShellIcons.MyComputer,
            Win9xShellIcons.RecycleBin,
            Win9xShellIcons.TextDocument,
            Win9xShellIcons.DisplayProperties,
        )
        icons.forEach { icon ->
            assertEquals(16.dp, icon.defaultWidth, "${icon.name} defaultWidth")
            assertEquals(16.dp, icon.defaultHeight, "${icon.name} defaultHeight")
            assertEquals(16f, icon.viewportWidth, "${icon.name} viewportWidth")
            assertEquals(16f, icon.viewportHeight, "${icon.name} viewportHeight")
            assertTrue(icon.root.size > 0, "${icon.name} should contain vector paths")
        }
    }
}
