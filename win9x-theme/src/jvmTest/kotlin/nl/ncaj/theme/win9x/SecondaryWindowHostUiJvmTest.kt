package nl.ncaj.theme.win9x

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.controls.Button
import nl.ncaj.theme.win9x.controls.InWindowSecondaryWindowHost
import nl.ncaj.theme.win9x.controls.SizeGrip
import nl.ncaj.theme.win9x.controls.Text
import nl.ncaj.theme.win9x.controls.Window
import nl.ncaj.theme.win9x.controls.WindowStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
class SecondaryWindowHostUiJvmTest {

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
    fun modalInWindowHostRemainsDraggableAndClickableAfterMovingOutsideInitialBounds() = runComposeUiTest {
        var actionClicks = 0
        var dismissClicks = 0

        setContent {
            RestoreKeyboardInputModeOnDispose()
            Win9xTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    InWindowSecondaryWindowHost(
                        title = "Draggable Modal",
                        onDismissRequest = { dismissClicks++ },
                        modal = true,
                        modifier = Modifier.testTag("modal-window"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Button(
                                onClick = { actionClicks++ },
                                modifier = Modifier.testTag("modal-action"),
                            ) {
                                Text("Confirm")
                            }
                        }
                    }
                }
            }
        }

        waitForIdle()
        val initialBounds = onNodeWithTag("modal-window").getUnclippedBoundsInRoot()

        // Drag far up-left so the moved window leaves its original centered rectangle.
        onNodeWithText("Draggable Modal").performMouseInput {
            moveTo(center)
            press()
            moveBy(Offset(-280f, -180f))
            release()
        }
        waitForIdle()

        val afterFirstDrag = onNodeWithTag("modal-window").getUnclippedBoundsInRoot()
        assertTrue(
            afterFirstDrag.left < initialBounds.left - 100.dp,
            "Expected modal dialog to move left on first drag: initial=$initialBounds after=$afterFirstDrag",
        )
        assertTrue(
            afterFirstDrag.top < initialBounds.top - 50.dp,
            "Expected modal dialog to move up on first drag: initial=$initialBounds after=$afterFirstDrag",
        )

        // Drag a second time from the moved location to ensure the title bar still receives events.
        onNodeWithText("Draggable Modal").performMouseInput {
            moveTo(center)
            press()
            moveBy(Offset(140f, 90f))
            release()
        }
        waitForIdle()

        val afterSecondDrag = onNodeWithTag("modal-window").getUnclippedBoundsInRoot()
        assertTrue(
            afterSecondDrag.left > afterFirstDrag.left + 80.dp,
            "Expected modal dialog to move right on second drag: first=$afterFirstDrag second=$afterSecondDrag",
        )

        // Click the button inside the moved modal dialog.
        onNodeWithTag("modal-action").performMouseInput {
            click()
        }
        waitForIdle()

        assertEquals(1, actionClicks, "Expected Confirm button click to fire after dragging modal dialog")
        assertEquals(0, dismissClicks)
    }

    @Test
    fun modelessInWindowHostRemainsDraggableAndClickableAfterMoving() = runComposeUiTest {
        var actionClicks = 0

        setContent {
            RestoreKeyboardInputModeOnDispose()
            Win9xTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    InWindowSecondaryWindowHost(
                        title = "Draggable Palette",
                        onDismissRequest = {},
                        style = WindowStyle.Palette,
                        modal = false,
                        modifier = Modifier.testTag("palette-window"),
                    ) {
                        Button(
                            onClick = { actionClicks++ },
                            modifier = Modifier.testTag("palette-action"),
                        ) {
                            Text("Apply")
                        }
                    }
                }
            }
        }

        waitForIdle()
        val initialBounds = onNodeWithTag("palette-window").getUnclippedBoundsInRoot()

        onNodeWithText("Draggable Palette").performMouseInput {
            moveTo(center)
            press()
            moveBy(Offset(-200f, -120f))
            release()
        }
        waitForIdle()

        val movedBounds = onNodeWithTag("palette-window").getUnclippedBoundsInRoot()
        assertTrue(
            movedBounds.left < initialBounds.left - 80.dp,
            "Expected palette to move left on drag: initial=$initialBounds moved=$movedBounds",
        )

        onNodeWithTag("palette-action").performMouseInput {
            click()
        }
        waitForIdle()

        assertEquals(1, actionClicks, "Expected Apply button click to fire after dragging palette")
    }

    @Test
    fun windowSizeGripStaysAtBottomRightCornerWhenContentIsNarrowerThanWindow() = runComposeUiTest {
        setContent {
            Win9xTheme {
                Window(
                    title = "Colors",
                    style = WindowStyle.Palette,
                    modifier = Modifier
                        .size(260.dp, 200.dp)
                        .testTag("wide-palette"),
                    sizeGrip = {
                        SizeGrip(
                            modifier = Modifier.testTag("palette-grip"),
                        )
                    },
                ) {
                    // Narrow content (much smaller than the 260x200 window)
                    Box(modifier = Modifier.size(80.dp, 40.dp))
                }
            }
        }

        waitForIdle()
        val windowBounds = onNodeWithTag("wide-palette").getUnclippedBoundsInRoot()
        val gripBounds = onNodeWithTag("palette-grip").getUnclippedBoundsInRoot()

        // Window chrome inset is 2.dp border + 1.dp sizing border + 2.dp padding = 5.dp.
        assertTrue(
            gripBounds.right >= windowBounds.right - 8.dp && gripBounds.right <= windowBounds.right,
            "Expected grip right edge near window right edge: window=$windowBounds grip=$gripBounds",
        )
        assertTrue(
            gripBounds.bottom >= windowBounds.bottom - 8.dp && gripBounds.bottom <= windowBounds.bottom,
            "Expected grip bottom edge near window bottom edge: window=$windowBounds grip=$gripBounds",
        )
    }
}
