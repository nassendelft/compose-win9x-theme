package nl.ncaj.theme.win9x

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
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

    @Test
    fun desktopWindowShowsCheckeredOutlineWhileDraggingAndResizingBeforeCommitting() = runComposeUiTest {
        val state = DesktopWindowState(
            initialSize = DpSize(320.dp, 220.dp),
            initialPosition = DpOffset(200.dp, 200.dp),
        )

        setContent {
            RestoreKeyboardInputModeOnDispose()
            Win9xTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF008080))
                        .testTag("desktop"),
                ) {
                    DesktopWindow(
                        title = "Outline Demo",
                        onCloseRequested = {},
                        state = state,
                        modifier = Modifier.testTag("desktop-window"),
                    ) {
                        Text("Body", modifier = Modifier.align(Alignment.Center))
                    }
                }
            }
        }

        waitForIdle()
        val initial = onNodeWithTag("desktop-window").getUnclippedBoundsInRoot()

        // Press and move without releasing: window must stay stationary while checkered outline appears
        onNodeWithText("Outline Demo").performMouseInput {
            moveTo(center)
            press()
            moveBy(Offset(-120f, -100f))
        }
        waitForIdle()

        val duringDrag = onNodeWithTag("desktop-window").getUnclippedBoundsInRoot()
        assertEquals(initial, duringDrag, "Window itself should remain stationary until drag release")

        // Check that the Win9x PATINVERT XOR halftone outline is rendered over the #008080 teal desktop:
        // alternating 1dp pixels invert #008080 -> #FF7F7F (high red, ~0.5 green/blue), while the
        // other half remain unchanged #008080 teal across the 4dp thick border.
        val pixels = onNodeWithTag("desktop").captureToImage().toPixelMap()
        var invertedTealCount = 0
        var untouchedTealInsideBandCount = 0
        for (y in 90..130) {
            for (x in 70..190) {
                val c = pixels[x, y]
                val isInvertedTeal = (c.red > 0.90f) && (c.green in 0.40f..0.60f) && (c.blue in 0.40f..0.60f)
                if (isInvertedTeal) {
                    invertedTealCount++
                    if (x + 1 < pixels.width) {
                        val neighbor = pixels[x + 1, y]
                        if ((neighbor.red < 0.05f) && (neighbor.green in 0.45f..0.55f) && (neighbor.blue in 0.45f..0.55f)) {
                            untouchedTealInsideBandCount++
                        }
                    }
                }
            }
        }
        assertTrue(
            (invertedTealCount >= 120) && (untouchedTealInsideBandCount >= 60),
            "Expected Win9x XOR-inverted halftone outline over teal desktop " +
                "(inverted=$invertedTealCount, alternatingTeal=$untouchedTealInsideBandCount)",
        )

        // Release: window commits to the dragged position
        onNodeWithText("Outline Demo").performMouseInput {
            release()
        }
        waitForIdle()

        val afterRelease = onNodeWithTag("desktop-window").getUnclippedBoundsInRoot()
        assertTrue(
            (afterRelease.left < initial.left - 80.dp) && (afterRelease.top < initial.top - 60.dp),
            "Expected window to commit to dragged position on release: initial=$initial after=$afterRelease",
        )
    }

    @Test
    fun nonResizableDesktopWindowUsesThinOneDpDragOutline() = runComposeUiTest {
        val state = DesktopWindowState(
            initialSize = DpSize(280.dp, 180.dp),
            initialPosition = DpOffset(200.dp, 200.dp),
        )

        setContent {
            RestoreKeyboardInputModeOnDispose()
            Win9xTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF008080))
                        .testTag("desktop"),
                ) {
                    DesktopWindow(
                        title = "Fixed Frame",
                        onCloseRequested = {},
                        state = state,
                        resizable = false,
                        modifier = Modifier.testTag("fixed-window"),
                    ) {
                        Text("Body", modifier = Modifier.align(Alignment.Center))
                    }
                }
            }
        }

        waitForIdle()

        onNodeWithText("Fixed Frame").performMouseInput {
            moveTo(center)
            press()
            moveBy(Offset(-120f, -100f))
        }
        waitForIdle()

        // Count how many distinct horizontal rows near the top edge (y in 90..120, x in 90..180)
        // contain XOR-inverted teal pixels. A 1dp thin outline should only light up 1 row (at 1x density).
        val pixels = onNodeWithTag("desktop").captureToImage().toPixelMap()
        val litRows = (90..120).count { y ->
            (90..180).any { x ->
                val c = pixels[x, y]
                (c.red > 0.90f) && (c.green in 0.40f..0.60f) && (c.blue in 0.40f..0.60f)
            }
        }
        assertEquals(
            1,
            litRows,
            "Expected 1px thin outline (SM_CXBORDER) on non-resizable window, but found $litRows lit rows",
        )

        onNodeWithText("Fixed Frame").performMouseInput {
            release()
        }
        waitForIdle()
    }

    @Test
    fun desktopWindowResizesWhenDraggingBottomRightSizeGrip() = runComposeUiTest {
        val state = DesktopWindowState(
            initialSize = DpSize(360.dp, 240.dp),
            initialPosition = DpOffset(80.dp, 80.dp),
        )

        setContent {
            RestoreKeyboardInputModeOnDispose()
            Win9xTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    DesktopWindow(
                        title = "Grip Resize",
                        onCloseRequested = {},
                        state = state,
                        statusBar = { segment(weight = 1f) { Text("Ready") } },
                        modifier = Modifier.testTag("desktop-window"),
                    ) {
                        Text("Body")
                    }
                }
            }
        }

        waitForIdle()
        val initial = onNodeWithTag("desktop-window").getUnclippedBoundsInRoot()

        // Drag from 7px inside bottom-right corner (on SizeGrip) quickly to the right and down
        onNodeWithTag("desktop-window").performMouseInput {
            val gripPoint = Offset(right - 7f, bottom - 7f)
            moveTo(gripPoint)
            press()
            moveBy(Offset(100f, 60f))
            release()
        }
        waitForIdle()

        val resized = onNodeWithTag("desktop-window").getUnclippedBoundsInRoot()
        assertTrue(
            (resized.width > initial.width + 70.dp) && (resized.height > initial.height + 40.dp),
            "Expected bottom-right SizeGrip drag to resize window: initial=$initial resized=$resized",
        )
    }

    @Test
    fun desktopWindowResizesOnFastEdgeSwipe() = runComposeUiTest {
        val state = DesktopWindowState(
            initialSize = DpSize(360.dp, 240.dp),
            initialPosition = DpOffset(80.dp, 80.dp),
        )

        setContent {
            RestoreKeyboardInputModeOnDispose()
            Win9xTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    DesktopWindow(
                        title = "Swipe Resize",
                        onCloseRequested = {},
                        state = state,
                        modifier = Modifier.testTag("desktop-window"),
                    ) {
                        Text("Body")
                    }
                }
            }
        }

        waitForIdle()
        val initial = onNodeWithTag("desktop-window").getUnclippedBoundsInRoot()

        // Fast swipe on East border (single move + immediate release)
        onNodeWithTag("desktop-window").performMouseInput {
            moveTo(Offset(right - 2f, centerY))
            press()
            moveBy(Offset(90f, 0f))
            release()
        }
        waitForIdle()

        val resized = onNodeWithTag("desktop-window").getUnclippedBoundsInRoot()
        assertTrue(
            resized.width > initial.width + 70.dp,
            "Expected fast East edge swipe to widen window: initial=$initial resized=$resized",
        )
    }
}
