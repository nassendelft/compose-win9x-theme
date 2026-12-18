package nl.ncaj.theme.win9x

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import nl.ncaj.theme.win9x.controls.Button
import nl.ncaj.theme.win9x.controls.DesktopWindow
import nl.ncaj.theme.win9x.controls.DesktopWindowState
import nl.ncaj.theme.win9x.controls.Text
import nl.ncaj.theme.win9x.controls.WindowStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
class DesktopWindowUiJvmTest {

    @Composable
    private fun RestoreKeyboardInputModeOnDispose() {
        val inputModeManager = LocalInputModeManager.current
        DisposableEffect(inputModeManager) {
            onDispose {
                inputModeManager.requestInputMode(InputMode.Keyboard)
            }
        }
    }

    @Test
    fun desktopWindowSupportsDraggingEdgeResizingMaximizeRestoreAndMinimize() = runComposeUiTest {
        val state = DesktopWindowState(initialSize = DpSize(420.dp, 300.dp))
        var closeClicks = 0

        setContent {
            RestoreKeyboardInputModeOnDispose()
            Win9xTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    DesktopWindow(
                        title = "Overview Demo",
                        onCloseRequested = { closeClicks++ },
                        state = state,
                        modifier = Modifier.testTag("desktop-window"),
                        minSize = DpSize(240.dp, 160.dp),
                        statusBar = {
                            segment(weight = 1f) { Text("Ready") }
                        },
                    ) {
                        Text("Body", modifier = Modifier.align(Alignment.Center))
                    }
                }
            }
        }

        waitForIdle()
        val initial = onNodeWithTag("desktop-window").getUnclippedBoundsInRoot()
        assertEquals(420.dp, initial.width)
        assertEquals(300.dp, initial.height)

        // 1. Drag by title bar
        onNodeWithText("Overview Demo").performMouseInput {
            moveTo(center)
            press()
            moveBy(Offset(-120f, -80f))
            release()
        }
        waitForIdle()

        val afterDrag = onNodeWithTag("desktop-window").getUnclippedBoundsInRoot()
        assertTrue(
            afterDrag.left < initial.left - 80.dp,
            "Expected window to move left: initial=$initial afterDrag=$afterDrag",
        )
        assertTrue(
            afterDrag.top < initial.top - 40.dp,
            "Expected window to move up: initial=$initial afterDrag=$afterDrag",
        )

        // 2. Resize from East border (outer right 2px)
        onNodeWithTag("desktop-window").performMouseInput {
            val eastPoint = Offset(right - 2f, centerY)
            moveTo(eastPoint)
            press()
            moveBy(Offset(100f, 0f))
            release()
        }
        waitForIdle()

        val afterEastResize = onNodeWithTag("desktop-window").getUnclippedBoundsInRoot()
        assertTrue(
            afterEastResize.width > afterDrag.width + 60.dp,
            "Expected window to grow right on East drag: before=$afterDrag after=$afterEastResize",
        )

        // 3. Resize from West border (outer left 2px)
        onNodeWithTag("desktop-window").performMouseInput {
            val westPoint = Offset(2f, centerY)
            moveTo(westPoint)
            press()
            moveBy(Offset(-60f, 0f))
            release()
        }
        waitForIdle()

        val afterWestResize = onNodeWithTag("desktop-window").getUnclippedBoundsInRoot()
        assertTrue(
            afterWestResize.left < afterEastResize.left - 30.dp,
            "Expected West edge to move left: before=$afterEastResize after=$afterWestResize",
        )
        assertTrue(
            afterWestResize.width > afterEastResize.width + 30.dp,
            "Expected width to grow on West drag: before=$afterEastResize after=$afterWestResize",
        )

        // 4. Resize from SouthEast corner
        onNodeWithTag("desktop-window").performMouseInput {
            val seCorner = Offset(right - 2f, bottom - 2f)
            moveTo(seCorner)
            press()
            moveBy(Offset(50f, 80f))
            release()
        }
        waitForIdle()

        val afterSeResize = onNodeWithTag("desktop-window").getUnclippedBoundsInRoot()
        assertTrue(
            afterSeResize.height > afterWestResize.height + 40.dp,
            "Expected height to grow on SouthEast drag: before=$afterWestResize after=$afterSeResize",
        )

        // 5. Maximize and restore via title bar button
        onNodeWithContentDescription("Maximize window").performMouseInput { click() }
        waitForIdle()
        assertTrue(state.isMaximized)
        val maximizedBounds = onNodeWithTag("desktop-window").getUnclippedBoundsInRoot()
        assertEquals(0.dp, maximizedBounds.left)
        assertEquals(0.dp, maximizedBounds.top)
        assertTrue(maximizedBounds.width > afterSeResize.width)

        onNodeWithContentDescription("Restore window").performMouseInput { click() }
        waitForIdle()
        assertFalse(state.isMaximized)
        val restoredBounds = onNodeWithTag("desktop-window").getUnclippedBoundsInRoot()
        assertEquals(afterSeResize.width, restoredBounds.width)
        assertEquals(afterSeResize.height, restoredBounds.height)

        // 6. Minimize hides window
        onNodeWithContentDescription("Minimize window").performMouseInput { click() }
        waitForIdle()
        assertTrue(state.isMinimized)
        assertEquals(0, closeClicks)
    }

    @Test
    fun stackedDesktopWindowsAllowClickingUnderlyingWindowOutsideTopWindow() = runComposeUiTest {
        var bottomClicks by mutableStateOf(0)
        val mainState = DesktopWindowState(
            initialSize = DpSize(400.dp, 300.dp),
            initialPosition = DpOffset(20.dp, 20.dp),
        )
        val secondaryState = DesktopWindowState(
            initialSize = DpSize(220.dp, 140.dp),
            initialPosition = DpOffset(500.dp, 20.dp),
        )

        setContent {
            RestoreKeyboardInputModeOnDispose()
            Win9xTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    DesktopWindow(
                        title = "Main Window",
                        onCloseRequested = {},
                        state = mainState,
                    ) {
                        Button(
                            onClick = { bottomClicks++ },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .testTag("bottom-btn"),
                        ) {
                            Text("Bottom Action")
                        }
                    }

                    DesktopWindow(
                        title = "Secondary Window",
                        style = WindowStyle.Secondary,
                        onCloseRequested = {},
                        state = secondaryState,
                    ) {
                        Text("Floating")
                    }
                }
            }
        }

        waitForIdle()
        onNodeWithTag("bottom-btn").performMouseInput { click() }
        waitForIdle()

        assertEquals(1, bottomClicks, "Expected click on underlying DesktopWindow outside top window to succeed")
    }
}
