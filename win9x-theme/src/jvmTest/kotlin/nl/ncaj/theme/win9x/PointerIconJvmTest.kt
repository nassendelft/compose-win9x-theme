package nl.ncaj.theme.win9x

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposePanel
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.controls.Window
import nl.ncaj.theme.win9x.controls.WindowBounds
import nl.ncaj.theme.win9x.controls.WindowResizeEdge
import nl.ncaj.theme.win9x.controls.windowResizeHandle
import java.awt.Component
import java.awt.Container
import java.awt.event.MouseEvent
import javax.swing.JFrame
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame

@OptIn(ExperimentalTestApi::class)
class PointerIconJvmTest {

    @Test
    fun allBuiltInPointerSchemesInstantiateCleanlyOnJvm() {
        val schemes = listOf(
            Win9xPointerSchemes.windowsStandard(),
            Win9xPointerSchemes.windowsStandardLarge(),
            Win9xPointerSchemes.windowsBlack(),
            Win9xPointerSchemes.windowsBlackLarge(),
            Win9xPointerSchemes.threeDWhite(),
            Win9xPointerSchemes.threeDBronze(),
            Win9xPointerSchemes.system(),
        )

        for (scheme in schemes) {
            assertSame(scheme.verticalResize, resizePointerIcon(WindowResizeEdge.North, scheme))
            assertSame(scheme.verticalResize, resizePointerIcon(WindowResizeEdge.South, scheme))
            assertSame(scheme.horizontalResize, resizePointerIcon(WindowResizeEdge.East, scheme))
            assertSame(scheme.horizontalResize, resizePointerIcon(WindowResizeEdge.West, scheme))
            assertSame(scheme.northWestSouthEastResize, resizePointerIcon(WindowResizeEdge.NorthWest, scheme))
            assertSame(scheme.northWestSouthEastResize, resizePointerIcon(WindowResizeEdge.SouthEast, scheme))
            assertSame(scheme.northEastSouthWestResize, resizePointerIcon(WindowResizeEdge.NorthEast, scheme))
            assertSame(scheme.northEastSouthWestResize, resizePointerIcon(WindowResizeEdge.SouthWest, scheme))
            assertSame(scheme.arrow, resizePointerIcon(null, scheme))
        }

        val standard = schemes[0]
        val black = schemes[2]
        val bronze = schemes[5]
        val system = schemes[6]

        // Distinct custom schemes always map to distinct cached PointerIcon instances
        assertNotSame(standard.arrow, black.arrow)
        assertNotSame(standard.arrow, bronze.arrow)

        // In headless environments Toolkit.createCustomCursor throws HeadlessException and falls
        // back to predefined AWT cursors, so custom cursor names/types can only be asserted when headed.
        if (!java.awt.GraphicsEnvironment.isHeadless()) {
            assertNotEquals(system.arrow, standard.arrow)
            assertNotEquals(standard.arrow.toString(), black.arrow.toString())
            assertNotEquals(standard.arrow.toString(), bronze.arrow.toString())
        }
    }

    @Test
    fun win9xThemeReactsToPointerSchemeSwitches() = runComposeUiTest {
        var activeScheme by mutableStateOf(Win9xPointerSchemes.windowsStandard())
        var observedArrow: PointerIcon? = null
        var observedText: PointerIcon? = null

        setContent {
            Win9xTheme(pointerScheme = activeScheme) {
                observedArrow = Win9xTheme.pointerScheme.arrow
                observedText = Win9xTheme.pointerScheme.text
            }
        }

        waitForIdle()
        val initialArrow = observedArrow
        val initialText = observedText
        assertSame(Win9xPointerSchemes.windowsStandard().arrow, initialArrow)
        assertSame(Win9xPointerSchemes.windowsStandard().text, initialText)

        activeScheme = Win9xPointerSchemes.threeDBronze()
        waitForIdle()
        assertSame(Win9xPointerSchemes.threeDBronze().arrow, observedArrow)
        assertSame(Win9xPointerSchemes.threeDBronze().text, observedText)
        assertNotSame(initialArrow, observedArrow)
        assertNotSame(initialText, observedText)
        if (!java.awt.GraphicsEnvironment.isHeadless()) {
            assertEquals(true, observedArrow.toString().contains("Win9x3DBronzeArrow"))
        }
    }

    @Test
    fun windowResizeHandleUpdatesAwtCursorOnBorderHover() {
        if (java.awt.GraphicsEnvironment.isHeadless()) return

        var cursorInside = ""
        var cursorNorth = ""
        var cursorSouth = ""
        var cursorEast = ""
        var cursorWest = ""
        var cursorNorthWest = ""
        var cursorNorthEast = ""
        var cursorSouthWest = ""
        var cursorSouthEast = ""
        var cursorBackInside = ""
        var cursorDirectEnterEast = ""

        lateinit var panel: ComposePanel
        lateinit var frame: JFrame
        try {
            SwingUtilities.invokeAndWait {
                panel = ComposePanel()
                frame = JFrame()
                panel.setBounds(0, 0, 240, 180)
                panel.setContent {
                    Win9xTheme(pointerScheme = Win9xPointerSchemes.windowsStandard()) {
                        Window(
                            title = "Test",
                            modifier = Modifier
                                .size(240.dp, 180.dp)
                                .windowResizeHandle(
                                    enabled = true,
                                    handleSize = 5.dp,
                                    minSize = DpSize(100.dp, 80.dp),
                                    isCancelled = { false },
                                    onResizeStart = { WindowBounds(0.dp, 0.dp, 240.dp, 180.dp) },
                                    onResizeUpdate = {},
                                    onResizeEnd = {},
                                    onResizeCancel = {},
                                ),
                        ) {
                            Box(Modifier.fillMaxSize())
                        }
                    }
                }
                frame.isUndecorated = true
                frame.contentPane.add(panel)
                frame.setSize(240, 180)
                frame.isVisible = true
            }

            Thread.sleep(300)

            fun findDeepestCursorTarget(root: Container): Component {
                for (c in root.components) {
                    if (c.mouseMotionListeners.isNotEmpty() || c.mouseListeners.isNotEmpty()) {
                        return c
                    }
                    if (c is Container) {
                        val found = findDeepestCursorTarget(c)
                        if (found !== c) return found
                    }
                }
                return root
            }

            fun dispatchMove(target: Component, type: Int, x: Int, y: Int) {
                SwingUtilities.invokeAndWait {
                    val event = MouseEvent(
                        target,
                        type,
                        System.currentTimeMillis(),
                        0,
                        x,
                        y,
                        0,
                        false,
                    )
                    target.dispatchEvent(event)
                }
                Thread.sleep(100)
            }

            var target: Component = panel
            SwingUtilities.invokeAndWait {
                target = findDeepestCursorTarget(panel)
            }

            dispatchMove(target, MouseEvent.MOUSE_ENTERED, 120, 90)
            dispatchMove(target, MouseEvent.MOUSE_MOVED, 120, 90)
            SwingUtilities.invokeAndWait { cursorInside = target.cursor.name }

            dispatchMove(target, MouseEvent.MOUSE_MOVED, 120, 2)
            SwingUtilities.invokeAndWait { cursorNorth = target.cursor.name }

            dispatchMove(target, MouseEvent.MOUSE_MOVED, 120, 178)
            SwingUtilities.invokeAndWait { cursorSouth = target.cursor.name }

            dispatchMove(target, MouseEvent.MOUSE_MOVED, 238, 90)
            SwingUtilities.invokeAndWait { cursorEast = target.cursor.name }

            dispatchMove(target, MouseEvent.MOUSE_MOVED, 2, 90)
            SwingUtilities.invokeAndWait { cursorWest = target.cursor.name }

            dispatchMove(target, MouseEvent.MOUSE_MOVED, 2, 2)
            SwingUtilities.invokeAndWait { cursorNorthWest = target.cursor.name }

            dispatchMove(target, MouseEvent.MOUSE_MOVED, 238, 2)
            SwingUtilities.invokeAndWait { cursorNorthEast = target.cursor.name }

            dispatchMove(target, MouseEvent.MOUSE_MOVED, 2, 178)
            SwingUtilities.invokeAndWait { cursorSouthWest = target.cursor.name }

            dispatchMove(target, MouseEvent.MOUSE_MOVED, 238, 178)
            SwingUtilities.invokeAndWait { cursorSouthEast = target.cursor.name }

            dispatchMove(target, MouseEvent.MOUSE_MOVED, 120, 90)
            SwingUtilities.invokeAndWait { cursorBackInside = target.cursor.name }

            dispatchMove(target, MouseEvent.MOUSE_EXITED, 245, 90)
            dispatchMove(target, MouseEvent.MOUSE_ENTERED, 238, 90)
            SwingUtilities.invokeAndWait { cursorDirectEnterEast = target.cursor.name }
        } finally {
            SwingUtilities.invokeAndWait {
                frame.dispose()
            }
        }

        assertEquals("Win9xStdArrow", cursorInside)
        assertEquals("Win9xStdSizeNS", cursorNorth)
        assertEquals("Win9xStdSizeNS", cursorSouth)
        assertEquals("Win9xStdSizeWE", cursorEast)
        assertEquals("Win9xStdSizeWE", cursorWest)
        assertEquals("Win9xStdSizeNWSE", cursorNorthWest)
        assertEquals("Win9xStdSizeNESW", cursorNorthEast)
        assertEquals("Win9xStdSizeNESW", cursorSouthWest)
        assertEquals("Win9xStdSizeNWSE", cursorSouthEast)
        assertEquals("Win9xStdArrow", cursorBackInside)
        assertEquals("Win9xStdSizeWE", cursorDirectEnterEast)
    }

    @Test
    fun livePointerSchemeSwitchUpdatesAwtCursorWhileHovering() {
        if (java.awt.GraphicsEnvironment.isHeadless()) return

        val log = mutableListOf<String>()
        lateinit var panel: ComposePanel
        lateinit var frame: JFrame
        val schemeState = mutableStateOf(Win9xPointerSchemes.windowsStandard())
        try {
            SwingUtilities.invokeAndWait {
                panel = ComposePanel()
                frame = JFrame()
                panel.setBounds(0, 0, 240, 180)
                panel.setContent {
                    Win9xTheme(pointerScheme = schemeState.value) {
                        Box(
                            Modifier
                                .size(240.dp, 180.dp)
                                .win9xPointerHoverIcon(Win9xTheme.pointerScheme.arrow),
                        )
                    }
                }
                frame.isUndecorated = true
                frame.contentPane.add(panel)
                frame.setSize(240, 180)
                frame.isVisible = true
            }
            Thread.sleep(300)
            fun findTarget(root: Container): Component {
                for (c in root.components) {
                    if (c.mouseMotionListeners.isNotEmpty() || c.mouseListeners.isNotEmpty()) return c
                    if (c is Container) {
                        val found = findTarget(c)
                        if (found !== c) return found
                    }
                }
                return root
            }
            var target: Component = panel
            SwingUtilities.invokeAndWait { target = findTarget(panel) }
            SwingUtilities.invokeAndWait {
                target.dispatchEvent(MouseEvent(target, MouseEvent.MOUSE_ENTERED, System.currentTimeMillis(), 0, 100, 100, 0, false))
                target.dispatchEvent(MouseEvent(target, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0, 100, 100, 0, false))
            }
            Thread.sleep(150)
            SwingUtilities.invokeAndWait { log += "std=${target.cursor.name}" }

            SwingUtilities.invokeAndWait {
                schemeState.value = Win9xPointerSchemes.threeDBronze()
            }
            Thread.sleep(200)
            SwingUtilities.invokeAndWait { log += "bronze=${target.cursor.name}" }

            SwingUtilities.invokeAndWait {
                schemeState.value = Win9xPointerSchemes.windowsBlack()
            }
            Thread.sleep(200)
            SwingUtilities.invokeAndWait { log += "black=${target.cursor.name}" }
        } finally {
            SwingUtilities.invokeAndWait { frame.dispose() }
        }
        assertEquals(
            "std=Win9xStdArrow, bronze=Win9x3DBronzeArrow, black=Win9xBlkArrow",
            log.joinToString(", "),
        )
    }
}
