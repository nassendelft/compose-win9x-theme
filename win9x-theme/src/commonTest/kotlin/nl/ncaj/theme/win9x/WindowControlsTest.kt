package nl.ncaj.theme.win9x

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.controls.DesktopWindowState
import nl.ncaj.theme.win9x.controls.WindowBounds
import nl.ncaj.theme.win9x.controls.WindowResizeEdge
import nl.ncaj.theme.win9x.controls.WindowStyle
import nl.ncaj.theme.win9x.controls.WindowSystemMenuAction
import nl.ncaj.theme.win9x.controls.clampDesktopWindowMove
import nl.ncaj.theme.win9x.controls.clampDesktopWindowResize
import nl.ncaj.theme.win9x.controls.combineKeyboardResizeEdge
import nl.ncaj.theme.win9x.controls.moveWindowBounds
import nl.ncaj.theme.win9x.controls.resizeWindowBounds
import nl.ncaj.theme.win9x.controls.resolveDesktopWindowBounds
import nl.ncaj.theme.win9x.controls.resolveResizeEdge
import nl.ncaj.theme.win9x.controls.resolveWindowSystemMenuItems
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WindowControlsTest {

    @Test
    fun resizeWindowBoundsCanGrowBeyondInitialSize() {
        val initial = WindowBounds(x = 100.dp, y = 80.dp, width = 400.dp, height = 300.dp)
        val minSize = DpSize(100.dp, 80.dp)

        val grownSouthEast = resizeWindowBounds(
            initial = initial,
            edge = WindowResizeEdge.SouthEast,
            deltaX = 150.dp,
            deltaY = 120.dp,
            minSize = minSize,
        )
        assertEquals(WindowBounds(100.dp, 80.dp, 550.dp, 420.dp), grownSouthEast)

        val grownNorthWest = resizeWindowBounds(
            initial = initial,
            edge = WindowResizeEdge.NorthWest,
            deltaX = (-50).dp,
            deltaY = (-40).dp,
            minSize = minSize,
        )
        assertEquals(WindowBounds(50.dp, 40.dp, 450.dp, 340.dp), grownNorthWest)
    }

    @Test
    fun resizeWindowBoundsPinsOppositeEdgeWhenClampingAtMinSize() {
        val initial = WindowBounds(x = 100.dp, y = 80.dp, width = 200.dp, height = 150.dp)
        val minSize = DpSize(100.dp, 80.dp)

        // Dragging West edge far past minimum should pin right edge at 300.dp -> x = 200.dp, width = 100.dp
        val clampedWest = resizeWindowBounds(
            initial = initial,
            edge = WindowResizeEdge.West,
            deltaX = 180.dp,
            deltaY = 0.dp,
            minSize = minSize,
        )
        assertEquals(WindowBounds(200.dp, 80.dp, 100.dp, 150.dp), clampedWest)

        // Dragging North edge far past minimum should pin bottom edge at 230.dp -> y = 150.dp, height = 80.dp
        val clampedNorth = resizeWindowBounds(
            initial = initial,
            edge = WindowResizeEdge.North,
            deltaX = 0.dp,
            deltaY = 200.dp,
            minSize = minSize,
        )
        assertEquals(WindowBounds(100.dp, 150.dp, 200.dp, 80.dp), clampedNorth)
    }

    @Test
    fun keyboardMoveAndResizeEdgeCombinationWorkAsExpected() {
        val initial = WindowBounds(10.dp, 20.dp, 300.dp, 200.dp)
        assertEquals(
            WindowBounds(18.dp, 12.dp, 300.dp, 200.dp),
            moveWindowBounds(initial, deltaX = 8.dp, deltaY = (-8).dp),
        )

        assertEquals(WindowResizeEdge.East, combineKeyboardResizeEdge(null, WindowResizeEdge.East))
        assertEquals(
            WindowResizeEdge.SouthEast,
            combineKeyboardResizeEdge(WindowResizeEdge.East, WindowResizeEdge.South),
        )
        assertEquals(
            WindowResizeEdge.NorthWest,
            combineKeyboardResizeEdge(WindowResizeEdge.North, WindowResizeEdge.West),
        )
        assertEquals(
            WindowResizeEdge.SouthEast,
            combineKeyboardResizeEdge(WindowResizeEdge.SouthEast, WindowResizeEdge.West),
        )
    }

    @Test
    fun primaryWindowSystemMenuReflectsFloatingAndMaximizedStates() {
        val floating = resolveWindowSystemMenuItems(
            style = WindowStyle.Primary,
            isMaximized = false,
            resizable = true,
            minimizable = true,
            maximizable = true,
            closeEnabled = true,
        )
        assertEquals(6, floating.size)
        assertFalse(floating.first { it.action == WindowSystemMenuAction.Restore }.enabled)
        assertTrue(floating.first { it.action == WindowSystemMenuAction.Move }.enabled)
        assertTrue(floating.first { it.action == WindowSystemMenuAction.Size }.enabled)
        assertTrue(floating.first { it.action == WindowSystemMenuAction.Minimize }.enabled)
        assertTrue(floating.first { it.action == WindowSystemMenuAction.Maximize }.enabled)
        val closeItem = floating.first { it.action == WindowSystemMenuAction.Close }
        assertTrue(closeItem.enabled)
        assertTrue(closeItem.isDefault)
        assertEquals("Alt+F4", closeItem.shortcut)

        val maximized = resolveWindowSystemMenuItems(
            style = WindowStyle.Primary,
            isMaximized = true,
            resizable = true,
            minimizable = true,
            maximizable = true,
            closeEnabled = false,
        )
        assertTrue(maximized.first { it.action == WindowSystemMenuAction.Restore }.enabled)
        assertFalse(maximized.first { it.action == WindowSystemMenuAction.Move }.enabled)
        assertFalse(maximized.first { it.action == WindowSystemMenuAction.Size }.enabled)
        assertFalse(maximized.first { it.action == WindowSystemMenuAction.Maximize }.enabled)
        assertFalse(maximized.first { it.action == WindowSystemMenuAction.Close }.enabled)
    }

    @Test
    fun secondaryAndPaletteWindowMenusOmitRestoreMinimizeAndMaximize() {
        val fixedSecondary = resolveWindowSystemMenuItems(
            style = WindowStyle.Secondary,
            isMaximized = false,
            resizable = false,
            minimizable = false,
            maximizable = false,
            closeEnabled = true,
        )
        assertEquals(
            listOf(WindowSystemMenuAction.Move, WindowSystemMenuAction.Close),
            fixedSecondary.map { it.action },
        )

        val resizablePalette = resolveWindowSystemMenuItems(
            style = WindowStyle.Palette,
            isMaximized = false,
            resizable = true,
            minimizable = false,
            maximizable = false,
            closeEnabled = true,
        )
        assertEquals(
            listOf(WindowSystemMenuAction.Move, WindowSystemMenuAction.Size, WindowSystemMenuAction.Close),
            resizablePalette.map { it.action },
        )
    }

    @Test
    fun resolveResizeEdgeIdentifiesAllEightEdgesCornersAndInterior() {
        val size = IntSize(400, 300)
        val handle = 5f
        val corner = 10f

        assertEquals(WindowResizeEdge.NorthWest, resolveResizeEdge(Offset(3f, 3f), size, handle, corner))
        assertEquals(WindowResizeEdge.NorthEast, resolveResizeEdge(Offset(395f, 3f), size, handle, corner))
        assertEquals(WindowResizeEdge.NorthEast, resolveResizeEdge(Offset(398f, 9f), size, handle, corner))
        assertEquals(WindowResizeEdge.SouthWest, resolveResizeEdge(Offset(4f, 296f), size, handle, corner))
        assertEquals(WindowResizeEdge.SouthEast, resolveResizeEdge(Offset(395f, 295f), size, handle, corner))
        assertEquals(WindowResizeEdge.North, resolveResizeEdge(Offset(200f, 2f), size, handle, corner))
        assertEquals(WindowResizeEdge.South, resolveResizeEdge(Offset(200f, 297f), size, handle, corner))
        assertEquals(WindowResizeEdge.West, resolveResizeEdge(Offset(2f, 150f), size, handle, corner))
        assertEquals(WindowResizeEdge.East, resolveResizeEdge(Offset(398f, 150f), size, handle, corner))
        // Interior point inside the corner arm box (e.g. over the close button or SizeGrip) is not a border hit
        assertNull(resolveResizeEdge(Offset(392f, 8f), size, handle, corner))
        assertNull(resolveResizeEdge(Offset(200f, 150f), size, handle, corner))
        assertNull(resolveResizeEdge(Offset(-1f, 150f), size, handle, corner))
    }

    @Test
    fun clampDesktopWindowMoveAndResizeRespectViewportBounds() {
        val container = DpSize(1000.dp, 700.dp)
        val minSize = DpSize(200.dp, 120.dp)

        // Move keeps title bar on screen vertically and keeps at least 64.dp reachable horizontally
        val movedTop = clampDesktopWindowMove(
            WindowBounds(x = 100.dp, y = (-50).dp, width = 400.dp, height = 300.dp),
            container,
        )
        assertEquals(0.dp, movedTop.y)

        val movedFarLeft = clampDesktopWindowMove(
            WindowBounds(x = (-500).dp, y = 100.dp, width = 400.dp, height = 300.dp),
            container,
        )
        assertEquals((-336).dp, movedFarLeft.x)

        // Resize West clamps x to 0 without shifting right edge
        val resizedWest = clampDesktopWindowResize(
            bounds = WindowBounds(x = (-40).dp, y = 100.dp, width = 440.dp, height = 300.dp),
            edge = WindowResizeEdge.West,
            containerSize = container,
            minSize = minSize,
        )
        assertEquals(0.dp, resizedWest.x)
        assertEquals(400.dp, resizedWest.width)

        // Resize North clamps y to 0 without shifting bottom edge
        val resizedNorth = clampDesktopWindowResize(
            bounds = WindowBounds(x = 100.dp, y = (-30).dp, width = 400.dp, height = 330.dp),
            edge = WindowResizeEdge.North,
            containerSize = container,
            minSize = minSize,
        )
        assertEquals(0.dp, resizedNorth.y)
        assertEquals(300.dp, resizedNorth.height)

        // Resize East/South stops at container edge
        val resizedSouthEast = clampDesktopWindowResize(
            bounds = WindowBounds(x = 700.dp, y = 500.dp, width = 500.dp, height = 400.dp),
            edge = WindowResizeEdge.SouthEast,
            containerSize = container,
            minSize = minSize,
        )
        assertEquals(300.dp, resizedSouthEast.width)
        assertEquals(200.dp, resizedSouthEast.height)

        // resolveDesktopWindowBounds centers when position is null and fills container when maximized
        val state = DesktopWindowState(initialSize = DpSize(400.dp, 300.dp))
        val centered = resolveDesktopWindowBounds(state, container, minSize)
        assertEquals(WindowBounds(300.dp, 200.dp, 400.dp, 300.dp), centered)

        state.position = DpOffset(50.dp, 40.dp)
        state.isMaximized = true
        val maximized = resolveDesktopWindowBounds(state, container, minSize)
        assertEquals(WindowBounds(0.dp, 0.dp, 1000.dp, 700.dp), maximized)
    }
}
