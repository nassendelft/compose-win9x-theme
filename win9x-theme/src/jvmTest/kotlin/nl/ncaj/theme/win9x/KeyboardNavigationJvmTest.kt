package nl.ncaj.theme.win9x

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.controls.Button
import nl.ncaj.theme.win9x.controls.Checkbox
import nl.ncaj.theme.win9x.controls.ComboBox
import nl.ncaj.theme.win9x.controls.ContextHelpScope
import nl.ncaj.theme.win9x.controls.DialogBoxFrame
import nl.ncaj.theme.win9x.controls.DropDownComboBox
import nl.ncaj.theme.win9x.controls.DropDownListBox
import nl.ncaj.theme.win9x.controls.Grouping
import nl.ncaj.theme.win9x.controls.Label
import nl.ncaj.theme.win9x.controls.ListBox
import nl.ncaj.theme.win9x.controls.ListView
import nl.ncaj.theme.win9x.controls.ListViewColumn
import nl.ncaj.theme.win9x.controls.ListViewMode
import nl.ncaj.theme.win9x.controls.ListViewState
import nl.ncaj.theme.win9x.controls.Menu
import nl.ncaj.theme.win9x.controls.MenuBar
import nl.ncaj.theme.win9x.controls.MenuBarState
import nl.ncaj.theme.win9x.controls.MenuButton
import nl.ncaj.theme.win9x.controls.MenuItemLabel
import nl.ncaj.theme.win9x.controls.MenuState
import nl.ncaj.theme.win9x.controls.MessageBoxButtons
import nl.ncaj.theme.win9x.controls.MessageBoxFrame
import nl.ncaj.theme.win9x.controls.MessageBoxResult
import nl.ncaj.theme.win9x.controls.OptionButton
import nl.ncaj.theme.win9x.controls.OptionButtonGroup
import nl.ncaj.theme.win9x.controls.OptionSetButton
import nl.ncaj.theme.win9x.controls.PropertySheetFrame
import nl.ncaj.theme.win9x.controls.PropertySheetPage
import nl.ncaj.theme.win9x.controls.ShortcutKey
import nl.ncaj.theme.win9x.controls.ShortcutKeyInput
import nl.ncaj.theme.win9x.controls.Slider
import nl.ncaj.theme.win9x.controls.SpinBox
import nl.ncaj.theme.win9x.controls.SplitPane
import nl.ncaj.theme.win9x.controls.TabHost
import nl.ncaj.theme.win9x.controls.Text
import nl.ncaj.theme.win9x.controls.TextBox
import nl.ncaj.theme.win9x.controls.Toolbar
import nl.ncaj.theme.win9x.controls.ToolbarButton
import nl.ncaj.theme.win9x.controls.TreeView
import nl.ncaj.theme.win9x.controls.TreeViewItem
import nl.ncaj.theme.win9x.controls.TreeViewState
import nl.ncaj.theme.win9x.controls.Well
import nl.ncaj.theme.win9x.controls.WellGroup
import nl.ncaj.theme.win9x.controls.WizardFrame
import nl.ncaj.theme.win9x.controls.WizardStep
import nl.ncaj.theme.win9x.controls.contextHelp
import nl.ncaj.theme.win9x.controls.rememberContextHelpController
import nl.ncaj.theme.win9x.controls.rememberListBoxState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KeyboardNavigationJvmTest {

    @Test
    fun tabAndShiftTabThroughAllControlsSkipDisabledAndNonFocusable() = runComposeUiTest {
        val focusedLog = mutableListOf<String>()
        fun Modifier.trackFocus(name: String): Modifier = onFocusChanged {
            if (it.hasFocus) focusedLog.add(name)
        }

        val firstRequester = FocusRequester()
        setContent {
            Win9xTheme {
                MnemonicScope {
                    Column {
                        // Default non-focusable Toolbar should be skipped in Tab order
                        Toolbar {
                            ToolbarButton(onClick = {}, modifier = Modifier.trackFocus("toolbarBtn")) {
                                Text("TB")
                            }
                        }

                        Button(
                            onClick = {},
                            modifier = Modifier
                                .testTag("btn1")
                                .focusRequester(firstRequester)
                                .trackFocus("btn1"),
                        ) { Text("Button 1") }

                        Button(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.trackFocus("btnDisabled"),
                        ) { Text("Disabled") }

                        OptionSetButton(
                            set = false,
                            onSetChanged = {},
                            modifier = Modifier.testTag("optSet").trackFocus("optSet"),
                        ) { Text("OptSet") }

                        MenuButton(
                            label = { Text("MenuBtn") },
                            menu = { s ->
                                MenuItemLabel(
                                    label = "Item",
                                    selected = s.selectedItem == "item",
                                    modifier = Modifier.menuItem("item"),
                                    onClick = {},
                                )
                            },
                            modifier = Modifier.testTag("menuBtn").trackFocus("menuBtn"),
                        )

                        Checkbox(
                            checked = false,
                            onCheckChange = {},
                            modifier = Modifier.testTag("chk").trackFocus("chk"),
                        ) { Text("Checkbox") }

                        OptionButtonGroup {
                            Row {
                                OptionButton(
                                    selected = true,
                                    onClick = {},
                                    modifier = Modifier.testTag("radio1").trackFocus("radio1"),
                                ) { Text("R1") }
                                OptionButton(
                                    selected = false,
                                    onClick = {},
                                    modifier = Modifier.testTag("radio2").trackFocus("radio2"),
                                ) { Text("R2") }
                            }
                        }

                        var text by remember { mutableStateOf("hello") }
                        TextBox(
                            value = text,
                            onValueChange = { text = it },
                            singleLine = true,
                            modifier = Modifier.testTag("singleText").trackFocus("singleText"),
                        )

                        var multi by remember { mutableStateOf("line1\nline2") }
                        TextBox(
                            value = multi,
                            onValueChange = { multi = it },
                            modifier = Modifier.size(140.dp, 40.dp).testTag("multiText").trackFocus("multiText"),
                        )

                        var step by remember { mutableIntStateOf(2) }
                        Slider(
                            step = step,
                            steps = 5,
                            onStep = { step = it },
                            modifier = Modifier.testTag("slider").trackFocus("slider"),
                        )

                        var spin by remember { mutableIntStateOf(3) }
                        SpinBox(
                            value = spin,
                            onValueChange = { spin = it },
                            range = 0..10,
                            modifier = Modifier.testTag("spin").trackFocus("spin"),
                        )

                        var shortcut by remember { mutableStateOf<ShortcutKey?>(null) }
                        ShortcutKeyInput(
                            shortcut = shortcut,
                            onShortcutChange = { shortcut = it },
                            modifier = Modifier.testTag("shortcut").trackFocus("shortcut"),
                        )

                        WellGroup(columns = 2) {
                            Row {
                                Well(
                                    selected = true,
                                    onClick = {},
                                    modifier = Modifier.testTag("well1").trackFocus("well1"),
                                ) { Text("1") }
                                Well(
                                    selected = false,
                                    onClick = {},
                                    modifier = Modifier.testTag("well2").trackFocus("well2"),
                                ) { Text("2") }
                            }
                        }

                        Button(
                            onClick = {},
                            modifier = Modifier.testTag("btnEnd").trackFocus("btnEnd"),
                        ) { Text("End") }
                    }
                }
            }
        }

        runOnIdle { firstRequester.requestFocus() }
        waitForIdle()
        assertEquals("btn1", focusedLog.lastOrNull())

        val order = listOf(
            "btn1",
            "optSet",
            "menuBtn",
            "chk",
            "radio1",
            "singleText",
            "multiText",
            "slider",
            "spin",
            "shortcut",
            "well1",
            "btnEnd",
        )

        // Forward Tab through every stop
        for (i in 1 until order.size) {
            val from = order[i - 1]
            val expected = order[i]
            onNodeWithTag(from).performKeyInput { pressKey(Key.Tab) }
            waitForIdle()
            assertEquals(expected, focusedLog.lastOrNull(), "Tab from $from -> $expected, log=$focusedLog")
        }

        // Backward Shift+Tab back through every stop
        for (i in order.lastIndex - 1 downTo 0) {
            val from = order[i + 1]
            val expected = order[i]
            onNodeWithTag(from).performKeyInput {
                withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) }
            }
            waitForIdle()
            assertEquals(expected, focusedLog.lastOrNull(), "Shift+Tab from $from -> $expected, log=$focusedLog")
        }

        assertFalse("btnDisabled" in focusedLog, "Disabled button must never receive focus")
        assertFalse("toolbarBtn" in focusedLog, "Default non-focusable Toolbar must be skipped")
        assertFalse("radio2" in focusedLog, "Unselected OptionButton in group must not be a Tab stop")
        assertFalse("well2" in focusedLog, "Unselected Well in group must not be a Tab stop")
    }

    @Test
    fun textBoxAcceptsTabOptInStillAllowsTabCharacter() = runComposeUiTest {
        var text by mutableStateOf("abc")
        var afterFocused by mutableStateOf(false)
        val textReq = FocusRequester()

        setContent {
            Win9xTheme {
                Column {
                    TextBox(
                        value = text,
                        onValueChange = { text = it },
                        acceptsTab = true,
                        modifier = Modifier
                            .size(160.dp, 60.dp)
                            .testTag("editor")
                            .focusRequester(textReq),
                    )
                    Button(
                        onClick = {},
                        modifier = Modifier
                            .testTag("after")
                            .onFocusChanged { afterFocused = it.isFocused },
                    ) { Text("After") }
                }
            }
        }

        runOnIdle { textReq.requestFocus() }
        waitForIdle()

        onNodeWithTag("editor").performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        assertFalse(afterFocused, "TextBox(acceptsTab = true) should not move focus on Tab")
    }

    @Test
    fun dropDownListBoxIsSingleTabStopAndHandlesClosedAndPopupKeys() = runComposeUiTest {
        var selected by mutableIntStateOf(0)
        val items = listOf("Alpha", "Beta", "Gamma")
        val focusedLog = mutableListOf<String>()
        val startReq = FocusRequester()

        setContent {
            Win9xTheme {
                Column {
                    Button(
                        onClick = {},
                        modifier = Modifier
                            .testTag("before")
                            .focusRequester(startReq)
                            .onFocusChanged { if (it.isFocused) focusedLog.add("before") },
                    ) { Text("Before") }

                    DropDownListBox(
                        items = items,
                        selectedIndex = selected,
                        onItemSelected = { selected = it },
                        modifier = Modifier
                            .testTag("ddl")
                            .onFocusChanged { if (it.hasFocus) focusedLog.add("ddl") },
                    )

                    Button(
                        onClick = {},
                        modifier = Modifier
                            .testTag("after")
                            .onFocusChanged { if (it.isFocused) focusedLog.add("after") },
                    ) { Text("After") }
                }
            }
        }

        runOnIdle { startReq.requestFocus() }
        waitForIdle()

        onNodeWithTag("before").performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        assertEquals("ddl", focusedLog.lastOrNull(), "Tab should enter DropDownListBox")

        // Arrow Down while closed should advance selection immediately
        onNodeWithTag("ddl").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        assertEquals(1, selected, "DirectionDown on focused DropDownListBox should select next item")

        // Single Tab should move straight to "after", NOT get stuck on a second focus node inside DropDownListBox
        onNodeWithTag("ddl").performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        assertEquals("after", focusedLog.lastOrNull(), "Single Tab from DropDownListBox should move to After, log=$focusedLog")

        // Shift+Tab should return cleanly to DropDownListBox
        onNodeWithTag("after").performKeyInput {
            withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) }
        }
        waitForIdle()
        assertEquals("ddl", focusedLog.lastOrNull(), "Shift+Tab should return to DropDownListBox, log=$focusedLog")

        // F4 opens popup -> DirectionDown highlights Gamma (without committing yet) -> Enter commits Gamma and closes
        onNodeWithTag("ddl").performKeyInput { pressKey(Key.F4) }
        waitForIdle()
        onNodeWithTag("ddl").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        assertEquals(1, selected, "DirectionDown in open popup should only highlight, not commit yet")
        onNodeWithTag("ddl").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(2, selected, "F4 + Down + Enter should select Gamma (index 2)")

        // F4 opens popup -> DirectionUp highlights Beta -> Escape cancels and keeps Gamma
        onNodeWithTag("ddl").performKeyInput { pressKey(Key.F4) }
        waitForIdle()
        onNodeWithTag("ddl").performKeyInput { pressKey(Key.DirectionUp) }
        waitForIdle()
        assertEquals(2, selected, "DirectionUp in open popup should only highlight, not commit yet")
        onNodeWithTag("ddl").performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        assertEquals(2, selected, "Escape in DropDownListBox popup should cancel without changing selection")

        // F4 opens popup -> DirectionUp highlights Beta -> Tab commits Beta, closes popup, and advances focus to After
        onNodeWithTag("ddl").performKeyInput { pressKey(Key.F4) }
        waitForIdle()
        onNodeWithTag("ddl").performKeyInput { pressKey(Key.DirectionUp) }
        waitForIdle()
        onNodeWithTag("ddl").performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        assertEquals(1, selected, "Tab in DropDownListBox popup should commit highlighted item Beta (index 1)")
        assertEquals("after", focusedLog.lastOrNull(), "Tab in DropDownListBox popup should move focus to After, log=$focusedLog")
    }

    @Test
    fun comboBoxAndDropDownComboBoxAreSingleTabStopsAndRespondToKeys() = runComposeUiTest {
        var comboText by mutableStateOf("Alpha")
        var ddComboText by mutableStateOf("One")
        val focusedLog = mutableListOf<String>()
        val startReq = FocusRequester()

        setContent {
            Win9xTheme {
                Column {
                    Button(
                        onClick = {},
                        modifier = Modifier
                            .testTag("start")
                            .focusRequester(startReq)
                            .onFocusChanged { if (it.isFocused) focusedLog.add("start") },
                    ) { Text("Start") }

                    ComboBox(
                        value = comboText,
                        onValueChange = { comboText = it },
                        items = listOf("Alpha", "Beta", "Gamma"),
                        visibleItemCount = 3,
                        modifier = Modifier
                            .testTag("combo")
                            .onFocusChanged { if (it.hasFocus) focusedLog.add("combo") },
                    )

                    DropDownComboBox(
                        value = ddComboText,
                        onValueChange = { ddComboText = it },
                        items = listOf("One", "Two", "Three"),
                        modifier = Modifier
                            .testTag("ddCombo")
                            .onFocusChanged { if (it.hasFocus) focusedLog.add("ddCombo") },
                    )

                    Button(
                        onClick = {},
                        modifier = Modifier
                            .testTag("end")
                            .onFocusChanged { if (it.isFocused) focusedLog.add("end") },
                    ) { Text("End") }
                }
            }
        }

        runOnIdle { startReq.requestFocus() }
        waitForIdle()

        // start -> combo
        onNodeWithTag("start").performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        assertEquals("combo", focusedLog.lastOrNull())

        // Down arrow in ComboBox moves to Beta
        onNodeWithTag("combo").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        assertEquals("Beta", comboText, "DirectionDown in ComboBox should populate next item")

        // Single Tab moves directly from ComboBox to DropDownComboBox (skipping internal ListBox!)
        onNodeWithTag("combo").performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        assertEquals("ddCombo", focusedLog.lastOrNull(), "ComboBox must be a single Tab stop, log=$focusedLog")

        // Single Tab moves directly from DropDownComboBox to end
        onNodeWithTag("ddCombo").performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        assertEquals("end", focusedLog.lastOrNull(), "DropDownComboBox must be a single Tab stop, log=$focusedLog")
    }

    @Test
    fun allListViewModesAndSplitPaneAreSingleTabStops() = runComposeUiTest {
        val focusedLog = mutableListOf<String>()
        val startReq = FocusRequester()

        setContent {
            Win9xTheme {
                Column {
                    Button(
                        onClick = {},
                        modifier = Modifier
                            .testTag("start")
                            .focusRequester(startReq)
                            .onFocusChanged { if (it.isFocused) focusedLog.add("start") },
                    ) { Text("Start") }

                    ListView(
                        items = listOf("A", "B"),
                        mode = ListViewMode.LargeIcon,
                        itemLabel = { it },
                        itemIcon = { _, _ -> },
                        modifier = Modifier
                            .size(160.dp, 50.dp)
                            .testTag("lvLarge")
                            .onFocusChanged { if (it.hasFocus) focusedLog.add("lvLarge") },
                    )

                    ListView(
                        items = listOf("A", "B"),
                        mode = ListViewMode.SmallIcon,
                        itemLabel = { it },
                        itemIcon = { _, _ -> },
                        modifier = Modifier
                            .size(160.dp, 50.dp)
                            .testTag("lvSmall")
                            .onFocusChanged { if (it.hasFocus) focusedLog.add("lvSmall") },
                    )

                    ListView(
                        items = listOf("A", "B"),
                        mode = ListViewMode.List,
                        itemLabel = { it },
                        itemIcon = { _, _ -> },
                        modifier = Modifier
                            .size(160.dp, 50.dp)
                            .testTag("lvList")
                            .onFocusChanged { if (it.hasFocus) focusedLog.add("lvList") },
                    )

                    ListView(
                        items = listOf("One", "Two"),
                        mode = ListViewMode.Details,
                        itemLabel = { it },
                        itemIcon = { _, _ -> },
                        columns = listOf(
                            ListViewColumn("Name") { it },
                            ListViewColumn("Type") { "File" },
                        ),
                        modifier = Modifier
                            .size(200.dp, 60.dp)
                            .testTag("lvDetails")
                            .onFocusChanged { if (it.hasFocus) focusedLog.add("lvDetails") },
                    )

                    SplitPane(
                        firstPane = {
                            Button(
                                onClick = {},
                                modifier = Modifier
                                    .testTag("pane1")
                                    .onFocusChanged { if (it.isFocused) focusedLog.add("pane1") },
                            ) { Text("P1") }
                        },
                        secondPane = {
                            Button(
                                onClick = {},
                                modifier = Modifier
                                    .testTag("pane2")
                                    .onFocusChanged { if (it.isFocused) focusedLog.add("pane2") },
                            ) { Text("P2") }
                        },
                        modifier = Modifier.size(200.dp, 50.dp),
                    )

                    Button(
                        onClick = {},
                        modifier = Modifier
                            .testTag("end")
                            .onFocusChanged { if (it.isFocused) focusedLog.add("end") },
                    ) { Text("End") }
                }
            }
        }

        runOnIdle { startReq.requestFocus() }
        waitForIdle()

        val sequence = listOf("start", "lvLarge", "lvSmall", "lvList", "lvDetails", "pane1", "pane2", "end")
        for (i in 1 until sequence.size) {
            onNodeWithTag(sequence[i - 1]).performKeyInput { pressKey(Key.Tab) }
            waitForIdle()
            assertEquals(
                sequence[i],
                focusedLog.lastOrNull(),
                "Tab from ${sequence[i - 1]} should land directly on ${sequence[i]}, log=$focusedLog",
            )
        }
    }

    @Test
    fun optionButtonGroupWellGroupSpinBoxAndTabHostCtrlTabWork() = runComposeUiTest {
        var radioSelected by mutableIntStateOf(0)
        var wellSelected by mutableIntStateOf(0)
        var spinValue by mutableIntStateOf(5)
        var tabIndex by mutableIntStateOf(0)
        val radioReq = FocusRequester()
        val wellReq = FocusRequester()
        val spinReq = FocusRequester()
        val insideTabReq = FocusRequester()

        setContent {
            Win9xTheme {
                Column {
                    OptionButtonGroup {
                        Row {
                            OptionButton(
                                selected = radioSelected == 0,
                                onClick = { radioSelected = 0 },
                                modifier = Modifier.testTag("r0").focusRequester(radioReq),
                            ) { Text("0") }
                            OptionButton(
                                selected = radioSelected == 1,
                                onClick = { radioSelected = 1 },
                                enabled = false,
                                modifier = Modifier.testTag("r1"),
                            ) { Text("1") }
                            OptionButton(
                                selected = radioSelected == 2,
                                onClick = { radioSelected = 2 },
                                modifier = Modifier.testTag("r2"),
                            ) { Text("2") }
                        }
                    }

                    WellGroup(columns = 2) {
                        Column {
                            Row {
                                Well(
                                    selected = wellSelected == 0,
                                    onClick = { wellSelected = 0 },
                                    modifier = Modifier.testTag("w0").focusRequester(wellReq),
                                ) { Text("0") }
                                Well(
                                    selected = wellSelected == 1,
                                    onClick = { wellSelected = 1 },
                                    modifier = Modifier.testTag("w1"),
                                ) { Text("1") }
                            }
                            Row {
                                Well(
                                    selected = wellSelected == 2,
                                    onClick = { wellSelected = 2 },
                                    modifier = Modifier.testTag("w2"),
                                ) { Text("2") }
                                Well(
                                    selected = wellSelected == 3,
                                    onClick = { wellSelected = 3 },
                                    modifier = Modifier.testTag("w3"),
                                ) { Text("3") }
                            }
                        }
                    }

                    SpinBox(
                        value = spinValue,
                        onValueChange = { spinValue = it },
                        range = 0..10,
                        modifier = Modifier.testTag("spin").focusRequester(spinReq),
                    )

                    TabHost(
                        selectedTabIndex = tabIndex,
                        onTabSelected = { tabIndex = it },
                        tabCount = 3,
                        tabs = { Text("Tab $it") },
                    ) {
                        Button(
                            onClick = {},
                            modifier = Modifier.testTag("insideTab").focusRequester(insideTabReq),
                        ) { Text("Page $tabIndex") }
                    }
                }
            }
        }

        // OptionButtonGroup skips disabled option 1 and selects option 2
        runOnIdle { radioReq.requestFocus() }
        waitForIdle()
        onNodeWithTag("r0").performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        assertEquals(2, radioSelected, "DirectionRight in OptionButtonGroup should skip disabled option 1")

        // WellGroup 2D grid navigation: 0 -> Right(1) -> Down(3) -> Left(2) -> Home(0) -> End(3)
        runOnIdle { wellReq.requestFocus() }
        waitForIdle()
        onNodeWithTag("w0").performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        assertEquals(1, wellSelected, "WellGroup Right from 0 -> 1")
        onNodeWithTag("w1").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        assertEquals(3, wellSelected, "WellGroup Down from 1 -> 3")
        onNodeWithTag("w3").performKeyInput { pressKey(Key.DirectionLeft) }
        waitForIdle()
        assertEquals(2, wellSelected, "WellGroup Left from 3 -> 2")
        onNodeWithTag("w2").performKeyInput { pressKey(Key.MoveHome) }
        waitForIdle()
        assertEquals(0, wellSelected, "WellGroup Home -> 0")
        onNodeWithTag("w0").performKeyInput { pressKey(Key.MoveEnd) }
        waitForIdle()
        assertEquals(3, wellSelected, "WellGroup End -> 3")

        // SpinBox Up/Down
        runOnIdle { spinReq.requestFocus() }
        waitForIdle()
        onNodeWithTag("spin").performKeyInput { pressKey(Key.DirectionUp) }
        waitForIdle()
        assertEquals(6, spinValue, "DirectionUp should increment SpinBox")
        onNodeWithTag("spin").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        assertEquals(5, spinValue, "DirectionDown should decrement SpinBox")

        // TabHost Ctrl+Tab / Ctrl+Shift+Tab from child inside tab page
        runOnIdle { insideTabReq.requestFocus() }
        waitForIdle()
        onNodeWithTag("insideTab").performKeyInput {
            withKeyDown(Key.CtrlLeft) { pressKey(Key.Tab) }
        }
        waitForIdle()
        assertEquals(1, tabIndex, "Ctrl+Tab from inside tab page should switch to next tab")
        onNodeWithTag("insideTab").performKeyInput {
            withKeyDown(Key.CtrlLeft) {
                withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) }
            }
        }
        waitForIdle()
        assertEquals(0, tabIndex, "Ctrl+Shift+Tab from inside tab page should switch to previous tab")
    }

    @Test
    fun shortcutKeyInputSuppressesMnemonicsWhileFocusedAndReleasesOnTab() = runComposeUiTest {
        var shortcut by mutableStateOf<ShortcutKey?>(null)
        var buttonClicked by mutableIntStateOf(0)
        val shortcutReq = FocusRequester()
        var buttonFocused by mutableStateOf(false)

        setContent {
            Win9xTheme {
                MnemonicScope(modifier = Modifier.testTag("scope")) {
                    Column {
                        ShortcutKeyInput(
                            shortcut = shortcut,
                            onShortcutChange = { shortcut = it },
                            modifier = Modifier.testTag("shortcut").focusRequester(shortcutReq),
                        )
                        Button(
                            onClick = { buttonClicked++ },
                            mnemonic = 'B',
                            modifier = Modifier
                                .testTag("btn")
                                .onFocusChanged { buttonFocused = it.isFocused },
                        ) { Text("Button", mnemonic = 'B') }
                    }
                }
            }
        }

        runOnIdle { shortcutReq.requestFocus() }
        waitForIdle()

        // While ShortcutKeyInput is focused, Alt+B must be captured and NOT fire Button mnemonic
        onNodeWithTag("shortcut").performKeyInput {
            withKeyDown(Key.AltLeft) { pressKey(Key.B) }
        }
        waitForIdle()
        assertEquals(ShortcutKey(key = Key.B, alt = true), shortcut, "ShortcutKeyInput should capture Alt+B")
        assertEquals(0, buttonClicked, "Button mnemonic must be suppressed while ShortcutKeyInput is focused")

        // Tab leaves ShortcutKeyInput and moves to Button
        onNodeWithTag("shortcut").performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        assertTrue(buttonFocused, "Tab must move focus out of ShortcutKeyInput")

        // Now Alt+B fires Button mnemonic normally
        onNodeWithTag("btn").performKeyInput {
            withKeyDown(Key.AltLeft) { pressKey(Key.B) }
        }
        waitForIdle()
        assertEquals(1, buttonClicked, "Button mnemonic must work again after leaving ShortcutKeyInput")
    }

    @Test
    fun listBoxAndTreeViewAndListViewAndTabsAndSliderRespondToKeys() = runComposeUiTest {
        var sliderStep by mutableIntStateOf(1)
        var tabIndex by mutableIntStateOf(0)
        var listSelected by mutableIntStateOf(0)
        var btnClicks by mutableIntStateOf(0)
        var chkChecked by mutableStateOf(false)
        val treeState = TreeViewState(initialSelectedKey = "A")
        val listViewState = ListViewState(initialSelectedIndices = setOf(0), initialFocusedIndex = 0)
        val btnReq = FocusRequester()
        val chkReq = FocusRequester()
        val sliderReq = FocusRequester()
        val listReq = FocusRequester()
        val treeReq = FocusRequester()
        val lvReq = FocusRequester()
        val tabReq = FocusRequester()

        setContent {
            Win9xTheme {
                Column {
                    Button(
                        onClick = { btnClicks++ },
                        modifier = Modifier.testTag("btn").focusRequester(btnReq),
                    ) { Text("Click") }

                    Checkbox(
                        checked = chkChecked,
                        onCheckChange = { chkChecked = it },
                        modifier = Modifier.testTag("chk").focusRequester(chkReq),
                    ) { Text("Check") }

                    Slider(
                        step = sliderStep,
                        steps = 5,
                        onStep = { sliderStep = it },
                        modifier = Modifier.testTag("slider").focusRequester(sliderReq),
                    )

                    val lbState = rememberListBoxState(
                        itemCount = 3,
                        defaultIndex = 0,
                        onItemSelected = { listSelected = it },
                    )
                    ListBox(
                        state = lbState,
                        modifier = Modifier.height(60.dp).testTag("lb").focusRequester(listReq),
                    ) { idx ->
                        Text(
                            text = "Item $idx",
                            modifier = Modifier.listBoxItem(label = "Item $idx"),
                        )
                    }

                    TreeView(
                        state = treeState,
                        modifier = Modifier.height(60.dp).testTag("tv").focusRequester(treeReq),
                    ) {
                        item(key = "A", label = "A") { TreeViewItem("A") }
                        item(key = "B", label = "B") { TreeViewItem("B") }
                    }

                    ListView(
                        items = listOf("One", "Two"),
                        mode = ListViewMode.Details,
                        state = listViewState,
                        itemLabel = { it },
                        itemIcon = { _, _ -> },
                        columns = listOf(ListViewColumn("Name") { it }),
                        modifier = Modifier.size(160.dp, 80.dp).testTag("lv").focusRequester(lvReq),
                    )

                    TabHost(
                        selectedTabIndex = tabIndex,
                        onTabSelected = { tabIndex = it },
                        tabCount = 2,
                        tabs = { Text("Tab $it") },
                        modifier = Modifier.testTag("tabs").focusRequester(tabReq),
                    ) {
                        Text("Content $tabIndex")
                    }
                }
            }
        }

        // Button Space & Enter
        runOnIdle { btnReq.requestFocus() }
        waitForIdle()
        onNodeWithTag("btn").performKeyInput { pressKey(Key.Spacebar) }
        waitForIdle()
        assertEquals(1, btnClicks, "Space should activate Button")
        onNodeWithTag("btn").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(2, btnClicks, "Enter should activate Button")

        // Checkbox Space (activates), Enter (does not activate)
        runOnIdle { chkReq.requestFocus() }
        waitForIdle()
        onNodeWithTag("chk").performKeyInput { pressKey(Key.Spacebar) }
        waitForIdle()
        assertTrue(chkChecked, "Space should toggle Checkbox")
        onNodeWithTag("chk").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertTrue(chkChecked, "Enter should NOT toggle Checkbox")

        // Slider arrows
        runOnIdle { sliderReq.requestFocus() }
        waitForIdle()
        onNodeWithTag("slider").performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        assertEquals(2, sliderStep, "DirectionRight should increment Slider")

        // ListBox arrows
        runOnIdle { listReq.requestFocus() }
        waitForIdle()
        onNodeWithTag("lb").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        assertEquals(1, listSelected, "DirectionDown should advance ListBox")

        // TreeView arrows
        runOnIdle { treeReq.requestFocus() }
        waitForIdle()
        onNodeWithTag("tv").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        assertEquals("B", treeState.selectedKey, "DirectionDown should advance TreeView")

        // ListView Details arrows
        runOnIdle { lvReq.requestFocus() }
        waitForIdle()
        onNodeWithTag("lv").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        assertEquals(setOf(1), listViewState.selectedIndices, "DirectionDown should advance ListView")

        // Tabs arrows
        runOnIdle { tabReq.requestFocus() }
        waitForIdle()
        onNodeWithTag("tabs").performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        assertEquals(1, tabIndex, "DirectionRight should switch TabHost tab")
    }

    @Test
    fun altMnemonicTriggersControlsAndLabelsAndGroupingAndMenuBar() = runComposeUiTest {
        var buttonClicked by mutableStateOf(false)
        var checkboxChecked by mutableStateOf(false)
        var optionSelected by mutableIntStateOf(0)
        var tabSelected by mutableIntStateOf(0)
        var textFocused by mutableStateOf(false)
        var ddlFocused by mutableStateOf(false)
        var ddComboFocused by mutableStateOf(false)
        var groupChildFocused by mutableStateOf(false)
        val menuBarState = MenuBarState()
        val initialFocus = FocusRequester()
        val textFocus = FocusRequester()
        val ddlFocus = FocusRequester()
        val ddComboFocus = FocusRequester()

        setContent {
            Win9xTheme {
                MnemonicScope(modifier = Modifier.testTag("scope")) {
                    Column {
                        MenuBar(state = menuBarState) {
                            menu(title = "File", mnemonic = 'F') { s ->
                                MenuItemLabel(
                                    label = "Exit",
                                    mnemonic = 'x',
                                    selected = s.selectedItem == "exit",
                                    modifier = Modifier.menuItem("exit"),
                                    onClick = {},
                                )
                            }
                            menu(title = "Edit", mnemonic = 'E') { s ->
                                MenuItemLabel(
                                    label = "Copy",
                                    mnemonic = 'C',
                                    selected = s.selectedItem == "copy",
                                    modifier = Modifier.menuItem("copy"),
                                    onClick = {},
                                )
                            }
                        }

                        Button(
                            onClick = { buttonClicked = true },
                            mnemonic = 'B',
                            modifier = Modifier.testTag("btn").focusRequester(initialFocus),
                        ) { Text("Button", mnemonic = 'B') }

                        Checkbox(
                            checked = checkboxChecked,
                            onCheckChange = { checkboxChecked = it },
                            mnemonic = 'C',
                        ) { Text("Check", mnemonic = 'C') }

                        OptionButtonGroup {
                            Row {
                                OptionButton(
                                    selected = optionSelected == 0,
                                    onClick = { optionSelected = 0 },
                                    mnemonic = '1',
                                ) { Text("1") }
                                OptionButton(
                                    selected = optionSelected == 1,
                                    onClick = { optionSelected = 1 },
                                    mnemonic = '2',
                                ) { Text("2") }
                            }
                        }

                        Label(text = "User:", mnemonic = 'U', targetFocusRequester = textFocus)
                        TextBox(
                            value = "abc",
                            onValueChange = {},
                            singleLine = true,
                            modifier = Modifier
                                .focusRequester(textFocus)
                                .onFocusChanged { textFocused = it.isFocused },
                        )

                        Label(text = "Drop:", mnemonic = 'D', targetFocusRequester = ddlFocus)
                        DropDownListBox(
                            items = listOf("A", "B"),
                            selectedIndex = 0,
                            onItemSelected = {},
                            modifier = Modifier
                                .focusRequester(ddlFocus)
                                .onFocusChanged { ddlFocused = it.hasFocus },
                        )

                        Label(text = "Combo:", mnemonic = 'M', targetFocusRequester = ddComboFocus)
                        DropDownComboBox(
                            value = "A",
                            onValueChange = {},
                            items = listOf("A", "B"),
                            modifier = Modifier
                                .focusRequester(ddComboFocus)
                                .onFocusChanged { ddComboFocused = it.hasFocus },
                        )

                        Grouping(label = "Group", mnemonic = 'G') {
                            Button(
                                onClick = {},
                                modifier = Modifier.onFocusChanged { groupChildFocused = it.isFocused },
                            ) { Text("Inside Group") }
                        }

                        TabHost(
                            selectedTabIndex = tabSelected,
                            onTabSelected = { tabSelected = it },
                            tabCount = 2,
                            tabMnemonic = { if (it == 0) 'S' else 'T' },
                            tabs = { Text(if (it == 0) "Start" else "Two") },
                        ) {
                            Text("Tab body")
                        }
                    }
                }
            }
        }

        runOnIdle { initialFocus.requestFocus() }
        waitForIdle()

        onNodeWithTag("scope").performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.B) } }
        waitForIdle()
        assertTrue(buttonClicked, "Alt+B should trigger Button mnemonic")

        onNodeWithTag("scope").performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.C) } }
        waitForIdle()
        assertTrue(checkboxChecked, "Alt+C should trigger Checkbox mnemonic")

        onNodeWithTag("scope").performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.Two) } }
        waitForIdle()
        assertEquals(1, optionSelected, "Alt+2 should trigger OptionButton mnemonic")

        onNodeWithTag("scope").performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.U) } }
        waitForIdle()
        assertTrue(textFocused, "Alt+U should focus linked TextBox")

        onNodeWithTag("scope").performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.D) } }
        waitForIdle()
        assertTrue(ddlFocused, "Alt+D should focus linked DropDownListBox")

        onNodeWithTag("scope").performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.M) } }
        waitForIdle()
        assertTrue(ddComboFocused, "Alt+M should focus linked DropDownComboBox")

        onNodeWithTag("scope").performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.G) } }
        waitForIdle()
        assertTrue(groupChildFocused, "Alt+G should focus first focusable child inside Grouping")

        onNodeWithTag("scope").performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.T) } }
        waitForIdle()
        assertEquals(1, tabSelected, "Alt+T should switch TabHost tab")

        onNodeWithTag("scope").performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.F) } }
        waitForIdle()
        assertEquals(0, menuBarState.activeIndex, "Alt+F should activate MenuBar File menu")
        assertTrue(menuBarState.isMenuOpen, "Alt+F should open MenuBar File menu")
    }

    @Test
    fun menuBarAndMenuKeyboardNavigationAndKeyFallbackMnemonics() = runComposeUiTest {
        val menuBarState = MenuBarState()
        val menuState = MenuState()
        var activated by mutableStateOf("")
        var dismissed by mutableStateOf(false)
        val menuReq = FocusRequester()

        setContent {
            Win9xTheme {
                Column {
                    MenuBar(state = menuBarState, modifier = Modifier.testTag("menubar")) {
                        menu(title = "File", mnemonic = 'F') { s ->
                            MenuItemLabel(
                                label = "New",
                                mnemonic = 'N',
                                selected = s.selectedItem == "new",
                                modifier = Modifier.menuItem("new"),
                                onClick = { activated = "new" },
                            )
                        }
                        menu(title = "Edit", mnemonic = 'E') { s ->
                            MenuItemLabel(
                                label = "Paste",
                                mnemonic = 'P',
                                selected = s.selectedItem == "paste",
                                modifier = Modifier.menuItem("paste"),
                                onClick = { activated = "paste" },
                            )
                        }
                    }

                    Menu(
                        state = menuState,
                        modifier = Modifier.testTag("menu").focusRequester(menuReq),
                        onDismissRequested = { dismissed = true },
                        onMenuBarNavigate = {},
                        requestFocusOnAppear = true,
                    ) {
                        MenuItemLabel(
                            label = "Open",
                            mnemonic = 'O',
                            selected = menuState.selectedItem == "open",
                            modifier = Modifier.menuItem("open"),
                            onClick = { activated = "open" },
                        )
                        MenuItemLabel(
                            label = "Save",
                            mnemonic = 'S',
                            selected = menuState.selectedItem == "save",
                            modifier = Modifier.menuItem("save"),
                            onClick = { activated = "save" },
                        )
                    }
                }
            }
        }

        // MenuBar mode: enter menu bar mode -> press E (uses keyToMnemonicChar fallback!) -> opens Edit menu
        runOnIdle { menuBarState.toggleMenuBarMode(listOf(0, 1)) }
        waitForIdle()
        assertEquals(0, menuBarState.activeIndex)
        assertFalse(menuBarState.isMenuOpen)

        onNodeWithTag("menubar").performKeyInput { pressKey(Key.E) }
        waitForIdle()
        assertEquals(1, menuBarState.activeIndex, "Pressing E in menu bar mode should open Edit menu")
        assertTrue(menuBarState.isMenuOpen)
        runOnIdle { menuBarState.closeMenu() }
        waitForIdle()

        // Menu: Down selects first item, mnemonic 'S' activates Save, Alt dismisses
        runOnIdle { menuReq.requestFocus() }
        waitForIdle()
        onNodeWithTag("menu").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        assertEquals("open", menuState.selectedItem)

        onNodeWithTag("menu").performKeyInput { pressKey(Key.S) }
        waitForIdle()
        assertEquals("save", activated, "Pressing S in Menu should activate Save via mnemonic fallback")

        onNodeWithTag("menu").performKeyInput { pressKey(Key.AltLeft) }
        waitForIdle()
        assertTrue(dismissed, "Pressing Alt in a menu-bar-hosted Menu should dismiss it")
    }

    @Test
    fun dialogMessagePropertySheetAndWizardFramesSkipInvisibleOuterStopsAndHandleKeys() = runComposeUiTest {
        var defaultFired by mutableIntStateOf(0)
        var cancelFired by mutableIntStateOf(0)
        var wizardStep by mutableIntStateOf(0)
        var msgResult by mutableStateOf<MessageBoxResult?>(null)
        var sheetPage by mutableIntStateOf(0)
        val focusedLog = mutableListOf<String>()

        setContent {
            Win9xTheme {
                Column {
                    DialogBoxFrame(
                        title = "Find",
                        onDismissRequest = { cancelFired++ },
                        onDefaultAction = { defaultFired++ },
                        onCancel = { cancelFired++ },
                        autoFocus = true,
                        modifier = Modifier.testTag("dialog"),
                        buttons = {
                            Button(
                                onClick = { defaultFired++ },
                                isDefault = true,
                                mnemonic = 'F',
                                modifier = Modifier
                                    .testTag("dlgOk")
                                    .onFocusChanged { if (it.isFocused) focusedLog.add("dlgOk") },
                            ) { Text("Find", mnemonic = 'F') }
                            Button(
                                onClick = { cancelFired++ },
                                modifier = Modifier
                                    .testTag("dlgCancel")
                                    .onFocusChanged { if (it.isFocused) focusedLog.add("dlgCancel") },
                            ) { Text("Cancel") }
                        },
                    ) {
                        var query by remember { mutableStateOf("hello") }
                        TextBox(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dlgInput")
                                .onFocusChanged { if (it.isFocused) focusedLog.add("dlgInput") },
                        )
                    }

                    MessageBoxFrame(
                        title = "Confirm",
                        message = "Proceed?",
                        buttons = MessageBoxButtons.YesNo,
                        onResult = { msgResult = it },
                        modifier = Modifier.testTag("msg"),
                    )

                    PropertySheetFrame(
                        objectName = "Props",
                        pages = listOf(
                            PropertySheetPage(title = "General", mnemonic = 'G') { Text("Gen") },
                            PropertySheetPage(title = "Details", mnemonic = 'D') { Text("Det") },
                        ),
                        selectedPageIndex = sheetPage,
                        onPageSelected = { sheetPage = it },
                        onOk = {},
                        onCancel = {},
                        modifier = Modifier.testTag("sheet"),
                    )

                    WizardFrame(
                        title = "Wiz",
                        steps = listOf(
                            WizardStep(title = "S1") { Text("Step 1") },
                            WizardStep(title = "S2") { Text("Step 2") },
                        ),
                        currentStepIndex = wizardStep,
                        onStepChange = { wizardStep = it },
                        onFinish = {},
                        onCancel = {},
                        modifier = Modifier.testTag("wiz"),
                    )
                }
            }
        }

        waitForIdle()
        // autoFocus = true on DialogBoxFrame should focus dlgInput (the first focusable control), NOT an invisible outer frame!
        assertEquals("dlgInput", focusedLog.lastOrNull(), "DialogBoxFrame(autoFocus=true) must focus first child control; log=$focusedLog")

        // Enter inside single-line TextBox triggers onDefaultAction
        onNodeWithTag("dlgInput").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(1, defaultFired, "Enter inside dialog TextBox should trigger onDefaultAction")

        // Escape triggers onCancel
        onNodeWithTag("dlgInput").performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        assertEquals(1, cancelFired, "Escape inside dialog should trigger onCancel")

        // Alt+F triggers Find button mnemonic AND moves focus to dlgOk
        onNodeWithTag("dlgInput").performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.F) } }
        waitForIdle()
        assertEquals(2, defaultFired, "Alt+F inside dialog should trigger Find button mnemonic")
        assertEquals("dlgOk", focusedLog.lastOrNull(), "Alt+F should focus Find button")

        // Tab from dlgOk -> dlgCancel, and Shift+Tab back dlgCancel -> dlgOk -> dlgInput with NO invisible outer frame stop
        onNodeWithTag("dlgOk").performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        assertEquals("dlgCancel", focusedLog.lastOrNull())
        onNodeWithTag("dlgCancel").performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        waitForIdle()
        assertEquals("dlgOk", focusedLog.lastOrNull())
        onNodeWithTag("dlgOk").performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        waitForIdle()
        assertEquals("dlgInput", focusedLog.lastOrNull())

        // Verify MessageBoxFrame, PropertySheetFrame, and WizardFrame are all reachable without errors
        assertNull(msgResult)
        assertEquals(0, sheetPage)
        assertEquals(0, wizardStep)
    }

    @Test
    fun dialogBoxFrameWithNoFocusableChildrenStillHandlesEscapeWhenAutoFocused() = runComposeUiTest {
        var cancelled by mutableStateOf(false)

        setContent {
            Win9xTheme {
                DialogBoxFrame(
                    title = "Empty",
                    onDismissRequest = { cancelled = true },
                    onCancel = { cancelled = true },
                    autoFocus = true,
                    modifier = Modifier.testTag("emptyDlg"),
                    buttons = {},
                ) {
                    Text("No focusable controls here")
                }
            }
        }

        waitForIdle()
        onNodeWithTag("emptyDlg").performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        assertTrue(cancelled, "DialogBoxFrame with no focusable children must still handle Escape when autoFocused")
    }

    @Test
    fun contextHelpScopeSupportsF1AndShiftF1AndEscape() = runComposeUiTest {
        val btnReq = FocusRequester()
        lateinit var controllerRef: nl.ncaj.theme.win9x.controls.ContextHelpController

        setContent {
            Win9xTheme {
                val controller = rememberContextHelpController()
                controllerRef = controller
                ContextHelpScope(
                    controller = controller,
                    modifier = Modifier.testTag("helpScope"),
                ) {
                    Button(
                        onClick = {},
                        modifier = Modifier
                            .testTag("helpBtn")
                            .focusRequester(btnReq)
                            .contextHelp("Helpful description"),
                    ) { Text("Target") }
                }
            }
        }

        runOnIdle { btnReq.requestFocus() }
        waitForIdle()

        // Shift+F1 enters help mode, Escape exits it
        onNodeWithTag("helpBtn").performKeyInput {
            withKeyDown(Key.ShiftLeft) { pressKey(Key.F1) }
        }
        waitForIdle()
        assertTrue(controllerRef.isHelpModeActive, "Shift+F1 should activate ContextHelp mode")

        onNodeWithTag("helpBtn").performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        assertFalse(controllerRef.isHelpModeActive, "Escape should exit ContextHelp mode")

        // F1 shows contextual help for the currently focused control
        onNodeWithTag("helpBtn").performKeyInput { pressKey(Key.F1) }
        waitForIdle()
        assertNotNull(controllerRef.activeEntry, "F1 should show contextual help for focused control")
        assertEquals("Helpful description", controllerRef.activeEntry?.text)
    }

    @Test
    fun menuBarRightThenDownNavigatesIntoSwitchedPopupMenu() = runComposeUiTest {
        val menuBarState = MenuBarState()
        var activated by mutableStateOf("")
        var latestHelpState: MenuState? = null
        var latestWindowState: MenuState? = null

        setContent {
            Win9xTheme {
                MenuBar(
                    state = menuBarState,
                    modifier = Modifier.testTag("menubar"),
                ) {
                    menu(title = "Window", mnemonic = 'W') { s ->
                        latestWindowState = s
                        MenuItemLabel(
                            label = "Resizable",
                            mnemonic = 'R',
                            selected = s.selectedItem == "resizable",
                            modifier = Modifier.testTag("item-resizable").menuItem("resizable"),
                            onClick = { activated = "resizable" },
                        )
                        MenuItemLabel(
                            label = "Minimizable",
                            mnemonic = 'M',
                            selected = s.selectedItem == "minimizable",
                            modifier = Modifier.testTag("item-minimizable").menuItem("minimizable"),
                            onClick = { activated = "minimizable" },
                        )
                    }
                    menu(title = "Help", mnemonic = 'H') { s ->
                        latestHelpState = s
                        MenuItemLabel(
                            label = "About",
                            mnemonic = 'A',
                            selected = s.selectedItem == "about",
                            modifier = Modifier.testTag("item-about").menuItem("about"),
                            onClick = { activated = "about" },
                        )
                    }
                }
            }
        }

        // Flow A: Open Window menu -> Right to Help -> Down selects About -> Enter activates About
        runOnIdle { menuBarState.openMenu(0) }
        waitForIdle()
        assertTrue(menuBarState.isMenuOpen)
        assertEquals(0, menuBarState.activeIndex)

        onNodeWithTag("item-resizable").performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        assertEquals(1, menuBarState.activeIndex, "Right in open Window menu should switch to Help")
        assertTrue(menuBarState.isMenuOpen, "Help menu should remain open after Right")

        onNodeWithTag("item-about").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        assertEquals(
            "about",
            latestHelpState?.selectedItem,
            "Down after switching menus with Right must select first item in Help menu",
        )

        onNodeWithTag("item-about").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals("about", activated, "Enter must activate selected item in switched Help menu")
        assertFalse(menuBarState.isMenuOpen, "Activating item should dismiss menu")

        // Flow B: Focus MenuBar (closed) -> Right to Help -> Down opens Help -> Down selects About
        activated = ""
        runOnIdle { menuBarState.enterMenuBarMode(0) }
        waitForIdle()
        assertEquals(0, menuBarState.activeIndex)
        assertFalse(menuBarState.isMenuOpen)

        onNodeWithTag("menubar").performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        assertEquals(1, menuBarState.activeIndex, "Right in MenuBar mode should move to Help")
        assertFalse(menuBarState.isMenuOpen)

        onNodeWithTag("menubar").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        assertEquals(1, menuBarState.activeIndex)
        assertTrue(menuBarState.isMenuOpen, "Down in MenuBar mode after Right should open Help menu")

        onNodeWithTag("item-about").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        assertEquals(
            "about",
            latestHelpState?.selectedItem,
            "Down in newly opened Help menu should select About",
        )

        // Switch back Left to Window and verify Down selects Resizable in the newly created Window MenuState
        onNodeWithTag("item-about").performKeyInput { pressKey(Key.DirectionLeft) }
        waitForIdle()
        assertEquals(0, menuBarState.activeIndex)
        assertTrue(menuBarState.isMenuOpen)

        onNodeWithTag("item-resizable").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        assertEquals(
            "resizable",
            latestWindowState?.selectedItem,
            "Down after switching back Left to Window should select Resizable",
        )
    }
}
