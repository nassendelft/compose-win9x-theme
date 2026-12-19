package nl.ncaj.theme.win9x

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.controls.Button
import nl.ncaj.theme.win9x.controls.Checkbox
import nl.ncaj.theme.win9x.controls.DesktopWindow
import nl.ncaj.theme.win9x.controls.DesktopWindowState
import nl.ncaj.theme.win9x.controls.DialogBoxFrame
import nl.ncaj.theme.win9x.controls.Grouping
import nl.ncaj.theme.win9x.controls.InWindowSecondaryWindowHost
import nl.ncaj.theme.win9x.controls.MenuBar
import nl.ncaj.theme.win9x.controls.MenuBarState
import nl.ncaj.theme.win9x.controls.MenuItemLabel
import nl.ncaj.theme.win9x.controls.MessageBox
import nl.ncaj.theme.win9x.controls.MessageBoxButtons
import nl.ncaj.theme.win9x.controls.MessageBoxIcon
import nl.ncaj.theme.win9x.controls.OptionButton
import nl.ncaj.theme.win9x.controls.OptionSetButton
import nl.ncaj.theme.win9x.controls.PasswordTextBox
import nl.ncaj.theme.win9x.controls.ProgressIndicator
import nl.ncaj.theme.win9x.controls.ProgressIndicatorStyle
import nl.ncaj.theme.win9x.controls.Rebar
import nl.ncaj.theme.win9x.controls.RebarBand
import nl.ncaj.theme.win9x.controls.Slider
import nl.ncaj.theme.win9x.controls.SpinBox
import nl.ncaj.theme.win9x.controls.Text
import nl.ncaj.theme.win9x.controls.TextBox
import nl.ncaj.theme.win9x.controls.Toolbar
import nl.ncaj.theme.win9x.controls.ToolbarButton
import nl.ncaj.theme.win9x.controls.ToolbarStyle
import nl.ncaj.theme.win9x.controls.TreeView
import nl.ncaj.theme.win9x.controls.TreeViewItem
import nl.ncaj.theme.win9x.controls.TreeViewState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class Win9xFidelityUiJvmTest {

    @Test
    fun spinBoxAllowsTypingMultiDigitAndNegativeNumbersAndClampsOnEnter() = runComposeUiTest {
        var positiveValue by mutableIntStateOf(50)
        var negativeValue by mutableIntStateOf(0)

        setContent {
            Win9xTheme {
                Column {
                    SpinBox(
                        value = positiveValue,
                        onValueChange = { positiveValue = it },
                        range = 10..100,
                        modifier = Modifier.testTag("spin-pos"),
                    )
                    SpinBox(
                        value = negativeValue,
                        onValueChange = { negativeValue = it },
                        range = -50..50,
                        modifier = Modifier.testTag("spin-neg"),
                    )
                }
            }
        }

        // Typing "25" into range 10..100 must allow intermediate "2" and commit 25 on Enter
        onNodeWithTag("spin-pos").performClick()
        onNodeWithTag("spin-pos").performTextClearance()
        onNodeWithTag("spin-pos").performTextInput("2")
        waitForIdle()
        onNodeWithTag("spin-pos").assertTextContains("2")
        onNodeWithTag("spin-pos").performTextInput("5")
        onNodeWithTag("spin-pos").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(25, positiveValue)

        // Typing "999" and pressing Enter clamps to 100
        onNodeWithTag("spin-pos").performTextClearance()
        onNodeWithTag("spin-pos").performTextInput("999")
        onNodeWithTag("spin-pos").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(100, positiveValue)

        // Negative range allows leading '-' followed by digits
        onNodeWithTag("spin-neg").performClick()
        onNodeWithTag("spin-neg").performTextClearance()
        onNodeWithTag("spin-neg").performTextInput("-")
        waitForIdle()
        onNodeWithTag("spin-neg").assertTextContains("-")
        onNodeWithTag("spin-neg").performTextInput("12")
        onNodeWithTag("spin-neg").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(-12, negativeValue)
    }

    @Test
    fun disabledGroupingDisablesNestedInteractiveControls() = runComposeUiTest {
        var buttonClicks = 0
        var checked by mutableStateOf(false)
        var optionSelected by mutableStateOf(false)
        var optionSet by mutableStateOf(false)
        var text by mutableStateOf("Locked")
        var spin by mutableIntStateOf(5)
        var sliderStep by mutableIntStateOf(2)
        var treeNodeChecked by mutableStateOf(false)
        val treeState = TreeViewState(initialSelectedKey = "root")

        setContent {
            Win9xTheme {
                Grouping(
                    label = "Disabled Group",
                    enabled = false,
                ) {
                    Column {
                        Button(
                            onClick = { buttonClicks++ },
                            modifier = Modifier.testTag("grp-btn"),
                        ) { Text("Click") }

                        Checkbox(
                            checked = checked,
                            onCheckChange = { checked = it },
                            modifier = Modifier.testTag("grp-chk"),
                        ) { Text("Check") }

                        OptionButton(
                            selected = optionSelected,
                            onClick = { optionSelected = true },
                            modifier = Modifier.testTag("grp-opt"),
                        ) { Text("Opt") }

                        OptionSetButton(
                            set = optionSet,
                            onSetChanged = { optionSet = it },
                            modifier = Modifier.testTag("grp-optset"),
                        ) { Text("Toggle") }

                        TextBox(
                            value = text,
                            onValueChange = { text = it },
                            modifier = Modifier.testTag("grp-txt"),
                        )

                        SpinBox(
                            value = spin,
                            onValueChange = { spin = it },
                            range = 0..10,
                            modifier = Modifier.testTag("grp-spin"),
                        )

                        Slider(
                            step = sliderStep,
                            onStep = { sliderStep = it },
                            steps = 5,
                            modifier = Modifier.testTag("grp-slider"),
                        )

                        TreeView(
                            state = treeState,
                            modifier = Modifier.size(160.dp, 60.dp).testTag("grp-tree"),
                        ) {
                            item(
                                key = "root",
                                checked = treeNodeChecked,
                                onCheckedChange = { treeNodeChecked = it },
                            ) {
                                TreeViewItem(label = "Root")
                            }
                        }
                    }
                }
            }
        }

        onNodeWithTag("grp-btn").performClick()
        onNodeWithTag("grp-chk").performClick()
        onNodeWithTag("grp-opt").performClick()
        onNodeWithTag("grp-optset").performClick()
        onNodeWithTag("grp-slider").performClick()
        onNodeWithText("Root").performClick()
        waitForIdle()

        assertEquals(0, buttonClicks)
        assertFalse(checked)
        assertFalse(optionSelected)
        assertFalse(optionSet)
        assertEquals("Locked", text)
        assertEquals(5, spin)
        assertEquals(2, sliderStep)
        assertFalse(treeNodeChecked)
    }

    @Test
    fun textBoxSupportsUndoOverwriteModeBeepAndPasswordBlocksCopyCut() = runComposeUiTest {
        var value by mutableStateOf(TextFieldValue("abc", selection = TextRange(3)))
        var limited by mutableStateOf("ab")
        var secret by mutableStateOf(TextFieldValue("secret", selection = TextRange(0, 6)))
        val sounds = mutableListOf<Win9xSoundEvent>()

        setContent {
            CompositionLocalProvider(LocalWin9xSoundPlayer provides { sounds.add(it) }) {
                Win9xTheme {
                    Column {
                        TextBox(
                            value = value,
                            onValueChange = { value = it },
                            modifier = Modifier.testTag("tb-main"),
                        )
                        TextBox(
                            value = limited,
                            onValueChange = { limited = it },
                            maxLength = 3,
                            modifier = Modifier.testTag("tb-limit"),
                        )
                        PasswordTextBox(
                            value = secret,
                            onValueChange = { secret = it },
                            modifier = Modifier.testTag("tb-pass"),
                        )
                    }
                }
            }
        }

        // Undo via Ctrl+Z and Alt+Backspace
        onNodeWithTag("tb-main").performClick()
        onNodeWithTag("tb-main").performTextInput("d")
        waitForIdle()
        assertEquals("abcd", value.text)

        onNodeWithTag("tb-main").performKeyInput {
            withKeyDown(Key.CtrlLeft) { pressKey(Key.Z) }
        }
        waitForIdle()
        assertEquals("abc", value.text)

        onNodeWithTag("tb-main").performTextInput("e")
        waitForIdle()
        assertEquals("abce", value.text)

        onNodeWithTag("tb-main").performKeyInput {
            withKeyDown(Key.AltLeft) { pressKey(Key.Backspace) }
        }
        waitForIdle()
        assertEquals("abc", value.text)

        // Overwrite mode toggled by Insert key
        value = TextFieldValue("abc", selection = TextRange(1))
        waitForIdle()
        onNodeWithTag("tb-main").performKeyInput { pressKey(Key.Insert) }
        onNodeWithTag("tb-main").performTextInput("X")
        waitForIdle()
        assertEquals("aXc", value.text)

        // Exceeding maxLength emits DefaultBeep
        onNodeWithTag("tb-limit").performClick()
        onNodeWithTag("tb-limit").performTextInput("cd")
        waitForIdle()
        assertEquals("abc", limited)
        assertTrue(sounds.contains(Win9xSoundEvent.DefaultBeep))

        // PasswordTextBox blocks Cut (Ctrl+X and Shift+Delete)
        onNodeWithTag("tb-pass").requestFocus()
        waitForIdle()
        secret = TextFieldValue("secret", selection = TextRange(0, 6))
        waitForIdle()
        onNodeWithTag("tb-pass").performKeyInput {
            withKeyDown(Key.CtrlLeft) { pressKey(Key.X) }
        }
        waitForIdle()
        assertEquals("secret", secret.text)

        onNodeWithTag("tb-pass").performKeyInput {
            withKeyDown(Key.ShiftLeft) { pressKey(Key.Delete) }
        }
        waitForIdle()
        assertEquals("secret", secret.text)
    }

    @Test
    fun dialogBoxSelectsAllTextOnKeyboardTabFocusIntoTextBox() = runComposeUiTest {
        val btnRequester = FocusRequester()
        var fieldValue by mutableStateOf(TextFieldValue("Win98", selection = TextRange(0)))

        setContent {
            Win9xTheme {
                DialogBoxFrame(
                    title = "Dialog",
                    onDismissRequest = {},
                    buttons = {
                        Button(onClick = {}, isDefault = true) { Text("OK") }
                    },
                ) {
                    Column {
                        Button(
                            onClick = {},
                            modifier = Modifier
                                .testTag("dlg-first")
                                .focusRequester(btnRequester),
                        ) { Text("First") }
                        TextBox(
                            value = fieldValue,
                            onValueChange = { fieldValue = it },
                            singleLine = true,
                            modifier = Modifier.testTag("dlg-input"),
                        )
                    }
                }
            }
        }

        runOnIdle { btnRequester.requestFocus() }
        waitForIdle()
        onNodeWithTag("dlg-first").performKeyInput { pressKey(Key.Tab) }
        waitForIdle()

        assertEquals(TextRange(0, 5), fieldValue.selection)
    }

    @Test
    fun desktopWindowF10ActivatesAndDismissesMenuBarWhileShiftF10DoesNot() = runComposeUiTest {
        val menuBarState = MenuBarState()
        val windowState = DesktopWindowState()
        val bodyFocus = FocusRequester()

        setContent {
            Win9xTheme {
                DesktopWindow(
                    title = "App",
                    onCloseRequested = {},
                    state = windowState,
                    menuBar = {
                        MenuBar(state = menuBarState) {
                            menu(title = "File", mnemonic = 'F') { menuState ->
                                MenuItemLabel(
                                    label = "Exit",
                                    selected = menuState.selectedItem == "exit",
                                    onClick = {},
                                    modifier = Modifier.menuItem("exit"),
                                )
                            }
                            menu(title = "Edit", mnemonic = 'E') { menuState ->
                                MenuItemLabel(
                                    label = "Copy",
                                    selected = menuState.selectedItem == "copy",
                                    onClick = {},
                                    modifier = Modifier.menuItem("copy"),
                                )
                            }
                        }
                    },
                ) {
                    Button(
                        onClick = {},
                        modifier = Modifier
                            .testTag("body-btn")
                            .focusRequester(bodyFocus),
                    ) { Text("Body") }
                }
            }
        }

        runOnIdle { bodyFocus.requestFocus() }
        waitForIdle()

        // Shift+F10 must NOT activate the MenuBar (reserved for context menus)
        onNodeWithTag("body-btn").performKeyInput {
            withKeyDown(Key.ShiftLeft) { pressKey(Key.F10) }
        }
        waitForIdle()
        assertNull(menuBarState.activeIndex)

        // Plain F10 activates MenuBar on first enabled title
        onNodeWithTag("body-btn").performKeyInput { pressKey(Key.F10) }
        waitForIdle()
        assertEquals(0, menuBarState.activeIndex)
        assertFalse(menuBarState.isMenuOpen)

        // Second F10 dismisses MenuBar mode
        onNodeWithText("File").performKeyInput { pressKey(Key.F10) }
        waitForIdle()
        assertNull(menuBarState.activeIndex)
    }

    @Test
    fun treeViewSupportsNumpadSubtreeExpandF2RenameAndCheckboxes() = runComposeUiTest {
        val state = TreeViewState(initialSelectedKey = "root", defaultExpanded = false)
        var rootLabel by mutableStateOf("Documents")
        var rootChecked by mutableStateOf(false)
        var renamedPair by mutableStateOf<Pair<Any, String>?>(null)

        setContent {
            Win9xTheme {
                TreeView(
                    state = state,
                    onItemRename = { key, newName ->
                        renamedPair = key to newName
                        if (key == "root") rootLabel = newName
                    },
                    modifier = Modifier.size(220.dp, 160.dp).testTag("tv"),
                ) {
                    item(
                        key = "root",
                        label = rootLabel,
                        checked = rootChecked,
                        onCheckedChange = { rootChecked = it },
                        children = {
                            item(
                                key = "sub",
                                label = "Projects",
                                children = {
                                    item(key = "leaf", label = "Spec.txt") {
                                        TreeViewItem(label = "Spec.txt")
                                    }
                                },
                            ) {
                                TreeViewItem(label = "Projects")
                            }
                        },
                    ) {
                        TreeViewItem(label = rootLabel)
                    }
                }
            }
        }

        // Click root node to focus the TreeView's inner LazyColumn
        onNodeWithText("Documents").performClick()
        waitForIdle()

        // Numpad * expands root and nested 'sub' recursively
        onNode(isFocused()).performKeyInput { pressKey(Key.NumPadMultiply) }
        waitForIdle()
        assertTrue(state.isExpanded("root"))
        assertTrue(state.isExpanded("sub"))
        onNodeWithText("Spec.txt").assertIsDisplayed()

        // Numpad - collapses root, Numpad + expands root
        onNode(isFocused()).performKeyInput { pressKey(Key.NumPadSubtract) }
        waitForIdle()
        assertFalse(state.isExpanded("root"))

        onNode(isFocused()).performKeyInput { pressKey(Key.NumPadAdd) }
        waitForIdle()
        assertTrue(state.isExpanded("root"))

        // Spacebar toggles checkbox on focused checkable node
        onNode(isFocused()).performKeyInput { pressKey(Key.Spacebar) }
        waitForIdle()
        assertTrue(rootChecked)

        // F2 starts inline rename; Enter commits it
        onNode(isFocused()).performKeyInput { pressKey(Key.F2) }
        waitForIdle()
        assertEquals("root", state.editingKey)

        onNode(isFocused()).performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertNull(state.editingKey)
        assertEquals("root" to "Documents", renamedPair)
    }

    @Test
    fun messageBoxEmitsAlertSoundOnOpen() = runComposeUiTest {
        val sounds = mutableListOf<Win9xSoundEvent>()

        setContent {
            CompositionLocalProvider(LocalWin9xSoundPlayer provides { sounds.add(it) }) {
                Win9xTheme {
                    Box(modifier = Modifier.fillMaxSize()) {
                        MessageBox(
                            title = "Warning",
                            message = "Disk full",
                            icon = MessageBoxIcon.Warning,
                            buttons = MessageBoxButtons.Ok,
                            onResult = {},
                        )
                    }
                }
            }
        }

        waitForIdle()
        assertTrue(sounds.contains(Win9xSoundEvent.Warning), "Expected Warning sound in $sounds")
    }

    @Test
    fun modalInWindowBackdropClickEmitsModalBlockedSound() = runComposeUiTest {
        val sounds = mutableListOf<Win9xSoundEvent>()
        var dismissed = false

        setContent {
            CompositionLocalProvider(LocalWin9xSoundPlayer provides { sounds.add(it) }) {
                Win9xTheme {
                    Box(modifier = Modifier.fillMaxSize()) {
                        InWindowSecondaryWindowHost(
                            title = "Modal Dialog",
                            onDismissRequest = { dismissed = true },
                            modal = true,
                        ) {
                            Text("Modal Body")
                        }
                    }
                }
            }
        }

        waitForIdle()
        // Click at top-left corner of the full-screen modal dialog backdrop (outside the centered dialog)
        val dialogBounds = onNode(isDialog()).fetchSemanticsNode().boundsInRoot
        onNode(isDialog()).performMouseInput {
            click(Offset(4f, 4f))
        }
        waitForIdle()
        assertFalse(dismissed)
        assertTrue(
            sounds.contains(Win9xSoundEvent.ModalBlocked),
            "Expected ModalBlocked in sounds=$sounds (dialogBounds=$dialogBounds)",
        )
    }

    @Test
    fun smoothVerticalProgressIndicatorAndFlatRebarToolbarRenderAndRespond() = runComposeUiTest {
        var clicks = 0
        setContent {
            Win9xTheme {
                Column {
                    Rebar {
                        RebarBand {
                            Toolbar(
                                style = ToolbarStyle.Flat,
                                showGripper = true,
                            ) {
                                ToolbarButton(
                                    onClick = { clicks++ },
                                    modifier = Modifier.testTag("flat-tb-btn"),
                                ) {
                                    Text("N")
                                }
                            }
                        }
                    }
                    ProgressIndicator(
                        progress = 0.6f,
                        style = ProgressIndicatorStyle.Smooth,
                        orientation = Orientation.Vertical,
                        modifier = Modifier.size(20.dp, 80.dp).testTag("vert-progress"),
                    )
                }
            }
        }

        onNodeWithTag("vert-progress").assertIsDisplayed()
        onNodeWithTag("flat-tb-btn").performClick()
        waitForIdle()
        assertEquals(1, clicks)
    }
}
