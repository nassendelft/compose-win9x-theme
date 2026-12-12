package nl.ncaj.theme.win9x

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.controls.Button
import nl.ncaj.theme.win9x.controls.Checkbox
import nl.ncaj.theme.win9x.controls.ColorWell
import nl.ncaj.theme.win9x.controls.ComboBox
import nl.ncaj.theme.win9x.controls.DropDownComboBox
import nl.ncaj.theme.win9x.controls.DropDownListBox
import nl.ncaj.theme.win9x.controls.ListBox
import nl.ncaj.theme.win9x.controls.ListBoxCheckItem
import nl.ncaj.theme.win9x.controls.ListBoxSelectionMode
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
import nl.ncaj.theme.win9x.controls.OptionButton
import nl.ncaj.theme.win9x.controls.OptionButtonGroup
import nl.ncaj.theme.win9x.controls.OptionSetButton
import nl.ncaj.theme.win9x.controls.OptionSetState
import nl.ncaj.theme.win9x.controls.ShortcutKey
import nl.ncaj.theme.win9x.controls.ShortcutKeyInput
import androidx.compose.foundation.gestures.Orientation
import nl.ncaj.theme.win9x.controls.Slider
import nl.ncaj.theme.win9x.controls.SpinBox
import nl.ncaj.theme.win9x.controls.TabHost
import nl.ncaj.theme.win9x.controls.Text
import nl.ncaj.theme.win9x.controls.TextBox
import nl.ncaj.theme.win9x.controls.Toolbar
import nl.ncaj.theme.win9x.controls.ToolbarButton
import nl.ncaj.theme.win9x.controls.ToolbarToggleButton
import nl.ncaj.theme.win9x.controls.TreeView
import nl.ncaj.theme.win9x.controls.TreeViewItem
import nl.ncaj.theme.win9x.controls.TreeViewState
import nl.ncaj.theme.win9x.controls.WellGroup
import nl.ncaj.theme.win9x.controls.rememberListBoxState
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Pixel-level UI verification tests ensuring every focusable Windows 9x control renders visible
 * focus visuals when focused, updates them dynamically during keyboard navigation, and clears them
 * cleanly when focus moves away.
 */
@OptIn(ExperimentalTestApi::class)
class FocusUiJvmTest {

    private val defaultScheme = ColorScheme()

    private fun Color.approxEquals(other: Color, tolerance: Float = 0.04f): Boolean =
        abs(red - other.red) <= tolerance &&
            abs(green - other.green) <= tolerance &&
            abs(blue - other.blue) <= tolerance &&
            abs(alpha - other.alpha) <= tolerance

    private fun countDifferingPixels(before: PixelMap, after: PixelMap): Int {
        assertEquals(before.width, after.width, "Captured width should match")
        assertEquals(before.height, after.height, "Captured height should match")
        var diffs = 0
        for (y in 0 until before.height) {
            for (x in 0 until before.width) {
                if (!before[x, y].approxEquals(after[x, y])) {
                    diffs++
                }
            }
        }
        return diffs
    }

    private fun countNewPixelsOfColor(before: PixelMap, after: PixelMap, targetColor: Color): Int {
        assertEquals(before.width, after.width, "Captured width should match")
        assertEquals(before.height, after.height, "Captured height should match")
        var count = 0
        for (y in 0 until before.height) {
            for (x in 0 until before.width) {
                if (!before[x, y].approxEquals(targetColor) && after[x, y].approxEquals(targetColor)) {
                    count++
                }
            }
        }
        return count
    }

    private fun countPixelsOfColor(map: PixelMap, targetColor: Color): Int {
        var count = 0
        for (y in 0 until map.height) {
            for (x in 0 until map.width) {
                if (map[x, y].approxEquals(targetColor)) {
                    count++
                }
            }
        }
        return count
    }

    private fun SemanticsNodeInteraction.capturePixels(): PixelMap = captureToImage().toPixelMap()

    @Composable
    private fun FocusHarness(
        sinkFocusRequester: FocusRequester,
        content: @Composable () -> Unit,
    ) {
        Win9xTheme {
            Column(modifier = Modifier.padding(8.dp)) {
                Button(
                    onClick = {},
                    modifier = Modifier.testTag("sink").focusRequester(sinkFocusRequester),
                ) { Text("Sink") }
                Spacer(Modifier.height(8.dp))
                content()
            }
        }
    }

    @Test
    fun buttonAndDefaultButtonAndOptionSetAndMenuButtonRenderFocusDash() = runComposeUiTest {
        val sinkReq = FocusRequester()
        val btnReq = FocusRequester()
        val defBtnReq = FocusRequester()
        val optOffReq = FocusRequester()
        val optOnReq = FocusRequester()
        val optMixedReq = FocusRequester()
        val menuBtnReq = FocusRequester()

        setContent {
            FocusHarness(sinkReq) {
                Row {
                    Button(
                        onClick = {},
                        modifier = Modifier.testTag("btn").focusRequester(btnReq),
                    ) { Text("OK") }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = {},
                        isDefault = true,
                        modifier = Modifier.testTag("defBtn").focusRequester(defBtnReq),
                    ) { Text("Default") }
                    Spacer(Modifier.width(6.dp))
                    OptionSetButton(
                        state = OptionSetState.Off,
                        onClick = {},
                        modifier = Modifier.testTag("optOff").focusRequester(optOffReq),
                    ) { Text("Off") }
                    Spacer(Modifier.width(6.dp))
                    OptionSetButton(
                        state = OptionSetState.On,
                        onClick = {},
                        modifier = Modifier.testTag("optOn").focusRequester(optOnReq),
                    ) { Text("On") }
                    Spacer(Modifier.width(6.dp))
                    OptionSetButton(
                        state = OptionSetState.Mixed,
                        onClick = {},
                        modifier = Modifier.testTag("optMixed").focusRequester(optMixedReq),
                    ) { Text("Mixed") }
                    Spacer(Modifier.width(6.dp))
                    MenuButton(
                        label = { Text("Menu") },
                        modifier = Modifier.testTag("menuBtn").focusRequester(menuBtnReq),
                    )
                }
            }
        }

        val targets = listOf(
            "btn" to btnReq,
            "defBtn" to defBtnReq,
            "optOff" to optOffReq,
            "optOn" to optOnReq,
            "optMixed" to optMixedReq,
            "menuBtn" to menuBtnReq,
        )

        for ((tag, req) in targets) {
            runOnIdle { sinkReq.requestFocus() }
            waitForIdle()
            val unfocused = onNodeWithTag(tag).capturePixels()

            runOnIdle { req.requestFocus() }
            waitForIdle()
            val focused = onNodeWithTag(tag).capturePixels()

            val newDashPixels = countNewPixelsOfColor(unfocused, focused, defaultScheme.windowFrame)
            assertTrue(
                newDashPixels >= 16,
                "$tag should draw dotted windowFrame focus rect when focused (newDashPixels=$newDashPixels)",
            )

            runOnIdle { sinkReq.requestFocus() }
            waitForIdle()
            val restored = onNodeWithTag(tag).capturePixels()
            assertEquals(
                0,
                countDifferingPixels(unfocused, restored),
                "$tag should clear focus rect completely after losing focus",
            )
        }
    }

    @Test
    fun checkboxAndOptionButtonGroupRenderAndMoveFocusDash() = runComposeUiTest {
        val sinkReq = FocusRequester()
        val chkReq = FocusRequester()
        val opt0Req = FocusRequester()
        var selectedOption by mutableIntStateOf(0)

        setContent {
            FocusHarness(sinkReq) {
                Column {
                    Checkbox(
                        checked = false,
                        onCheckChange = {},
                        modifier = Modifier.testTag("chk").focusRequester(chkReq),
                    ) { Text("Enable feature") }
                    Spacer(Modifier.height(6.dp))
                    OptionButtonGroup {
                        Row {
                            OptionButton(
                                selected = selectedOption == 0,
                                onClick = { selectedOption = 0 },
                                modifier = Modifier.testTag("opt0").focusRequester(opt0Req),
                            ) { Text("First") }
                            Spacer(Modifier.width(8.dp))
                            OptionButton(
                                selected = selectedOption == 1,
                                onClick = { selectedOption = 1 },
                                modifier = Modifier.testTag("opt1"),
                            ) { Text("Second") }
                        }
                    }
                }
            }
        }

        runOnIdle { sinkReq.requestFocus() }
        waitForIdle()
        val chkUnfocused = onNodeWithTag("chk").capturePixels()
        val opt0Unfocused = onNodeWithTag("opt0").capturePixels()
        val opt1Unfocused = onNodeWithTag("opt1").capturePixels()

        // Checkbox focus dash
        runOnIdle { chkReq.requestFocus() }
        waitForIdle()
        val chkFocused = onNodeWithTag("chk").capturePixels()
        assertTrue(
            countNewPixelsOfColor(chkUnfocused, chkFocused, defaultScheme.windowFrame) >= 12,
            "Checkbox should render dotted focus dash around label when focused",
        )

        // OptionButtonGroup focus dash on opt0, then move to opt1 with DirectionRight
        runOnIdle { opt0Req.requestFocus() }
        waitForIdle()
        val opt0Focused = onNodeWithTag("opt0").capturePixels()
        assertTrue(
            countNewPixelsOfColor(opt0Unfocused, opt0Focused, defaultScheme.windowFrame) >= 12,
            "OptionButton 0 should render dotted focus dash when focused",
        )

        onNodeWithTag("opt0").performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        val opt0AfterMove = onNodeWithTag("opt0").capturePixels()
        val opt1AfterMove = onNodeWithTag("opt1").capturePixels()
        assertTrue(
            countNewPixelsOfColor(opt1Unfocused, opt1AfterMove, defaultScheme.windowFrame) >= 12,
            "OptionButton 1 should render dotted focus dash after DirectionRight",
        )
        assertTrue(
            countNewPixelsOfColor(opt0AfterMove, opt0Focused, defaultScheme.windowFrame) >= 12,
            "OptionButton 0 should clear its dotted focus dash after moving to OptionButton 1",
        )
    }

    @Test
    fun dropDownListBoxRendersSelectionAndContrastingFocusDashWhenFocused() = runComposeUiTest {
        val sinkReq = FocusRequester()
        val ddlReq = FocusRequester()
        var selected by mutableIntStateOf(0)

        setContent {
            FocusHarness(sinkReq) {
                DropDownListBox(
                    items = listOf("Alpha", "Beta", "Gamma"),
                    selectedIndex = selected,
                    onItemSelected = { selected = it },
                    modifier = Modifier.width(140.dp).testTag("ddl").focusRequester(ddlReq),
                )
            }
        }

        runOnIdle { sinkReq.requestFocus() }
        waitForIdle()
        val unfocused = onNodeWithTag("ddl").capturePixels()

        runOnIdle { ddlReq.requestFocus() }
        waitForIdle()
        val focused = onNodeWithTag("ddl").capturePixels()

        val selectionPixels = countNewPixelsOfColor(unfocused, focused, defaultScheme.highlight)
        val expectedDashColor = resolveFocusDashColor(Color.Unspecified, onSelection = true, colorScheme = defaultScheme)
        val dashPixels = countNewPixelsOfColor(unfocused, focused, expectedDashColor)

        assertTrue(
            selectionPixels >= 100,
            "DropDownListBox should highlight its field with selection color when focused (selectionPixels=$selectionPixels)",
        )
        assertTrue(
            dashPixels >= 20,
            "DropDownListBox should draw contrasting dotted focus rect over selection when focused (dashPixels=$dashPixels)",
        )

        runOnIdle { sinkReq.requestFocus() }
        waitForIdle()
        val blurred = onNodeWithTag("ddl").capturePixels()
        assertEquals(0, countDifferingPixels(unfocused, blurred), "DropDownListBox should clear focus UI on blur")
    }

    @Test
    fun tabHostRendersFocusDashOnSelectedTabAndFollowsArrowNavigation() = runComposeUiTest {
        val sinkReq = FocusRequester()
        val tabsReq = FocusRequester()
        var selectedTab by mutableIntStateOf(0)

        setContent {
            FocusHarness(sinkReq) {
                TabHost(
                    selectedTabIndex = selectedTab,
                    onTabSelected = { selectedTab = it },
                    tabCount = 2,
                    tabs = { idx ->
                        Text(
                            text = if (idx == 0) "General" else "Details",
                            modifier = Modifier.testTag("tabLabel$idx"),
                        )
                    },
                    modifier = Modifier.width(200.dp).testTag("tabs").focusRequester(tabsReq),
                ) {
                    Text("Body $selectedTab")
                }
            }
        }

        runOnIdle { sinkReq.requestFocus() }
        waitForIdle()
        val unfocusedTab0 = onNodeWithTag("tabs").capturePixels()

        runOnIdle { tabsReq.requestFocus() }
        waitForIdle()
        val focusedTab0 = onNodeWithTag("tabs").capturePixels()
        assertTrue(
            countNewPixelsOfColor(unfocusedTab0, focusedTab0, defaultScheme.windowFrame) >= 16,
            "TabHost should render dotted focus dash on Tab 0 when tab strip is focused",
        )

        // Move to Tab 1 while keeping tab strip focused
        onNodeWithTag("tabs").performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        assertEquals(1, selectedTab)
        val focusedTab1 = onNodeWithTag("tabs").capturePixels()

        // Blur to capture the unfocused Tab 1 baseline
        runOnIdle { sinkReq.requestFocus() }
        waitForIdle()
        val unfocusedTab1 = onNodeWithTag("tabs").capturePixels()

        val newTab1DashPixels = countNewPixelsOfColor(unfocusedTab1, focusedTab1, defaultScheme.windowFrame)
        assertTrue(
            newTab1DashPixels >= 16,
            "TabHost should keep rendering dotted focus dash on Tab 1 after DirectionRight (newTab1DashPixels=$newTab1DashPixels)",
        )
    }

    @Test
    fun listBoxRendersFocusDashOnInitialFocusAndFollowsArrowAndSpaceNavigation() = runComposeUiTest {
        val sinkReq = FocusRequester()
        val listReq = FocusRequester()
        val multiReq = FocusRequester()

        setContent {
            FocusHarness(sinkReq) {
                val singleState = rememberListBoxState(
                    itemCount = 3,
                    defaultIndex = -1,
                )
                ListBox(
                    state = singleState,
                    modifier = Modifier.width(150.dp).height(70.dp).testTag("lb").focusRequester(listReq),
                ) { idx ->
                    Text(
                        text = "Row $idx",
                        selected = singleState.isSelected(idx),
                        modifier = Modifier
                            .listBoxItem(label = "Row $idx")
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("lbRow$idx"),
                    )
                }

                Spacer(Modifier.height(6.dp))

                val multiState = rememberListBoxState(
                    itemCount = 2,
                    selectionMode = ListBoxSelectionMode.Multiple,
                    defaultIndex = 0,
                )
                ListBox(
                    state = multiState,
                    modifier = Modifier.width(150.dp).height(60.dp).testTag("lbMulti").focusRequester(multiReq),
                ) { idx ->
                    ListBoxCheckItem(
                        text = "Opt $idx",
                        modifier = Modifier.testTag("lbMultiRow$idx"),
                    )
                }
            }
        }

        // Capture unfocused baseline for unselected single-select ListBox
        runOnIdle { sinkReq.requestFocus() }
        waitForIdle()
        val row0Unfocused = onNodeWithTag("lbRow0").capturePixels()

        // Focusing an unselected ListBox should immediately focus Row 0 and draw its focus dash
        runOnIdle { listReq.requestFocus() }
        waitForIdle()
        val row0Focused = onNodeWithTag("lbRow0").capturePixels()
        assertTrue(
            countNewPixelsOfColor(row0Unfocused, row0Focused, defaultScheme.windowFrame) >= 16,
            "Unselected ListBox should draw dotted focus dash on Row 0 immediately upon focus",
        )

        // Pressing DirectionDown selects & focuses Row 1, drawing contrasting focus dash over selection
        onNodeWithTag("lb").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        val row1FocusedSelected = onNodeWithTag("lbRow1").capturePixels()
        runOnIdle { sinkReq.requestFocus() }
        waitForIdle()
        val row1UnfocusedSelected = onNodeWithTag("lbRow1").capturePixels()
        val onSelectionDashColor = resolveFocusDashColor(Color.Unspecified, onSelection = true, colorScheme = defaultScheme)
        val row1DashPixels = countNewPixelsOfColor(row1UnfocusedSelected, row1FocusedSelected, onSelectionDashColor)
        assertTrue(
            row1DashPixels >= 16,
            "ListBox Row 1 should draw contrasting dotted focus dash after DirectionDown (row1DashPixels=$row1DashPixels)",
        )

        // Multiple-selection ListBoxCheckItem keeps focus dash when toggling selection with Space
        // (defaultIndex = 0 starts selected; first Space deselects -> windowFrame dash; second Space reselects -> onSelection dash)
        runOnIdle { multiReq.requestFocus() }
        waitForIdle()
        onNodeWithTag("lbMulti").performKeyInput { pressKey(Key.Spacebar) }
        waitForIdle()
        val multiRow0FocusedUnselected = onNodeWithTag("lbMultiRow0").capturePixels()
        runOnIdle { sinkReq.requestFocus() }
        waitForIdle()
        val multiRow0UnfocusedUnselected = onNodeWithTag("lbMultiRow0").capturePixels()
        val multiUnselectedDash = countNewPixelsOfColor(
            multiRow0UnfocusedUnselected,
            multiRow0FocusedUnselected,
            defaultScheme.windowFrame,
        )
        assertTrue(
            multiUnselectedDash >= 16,
            "ListBoxCheckItem should show windowFrame focus dash after deselecting with Space (multiUnselectedDash=$multiUnselectedDash)",
        )

        runOnIdle { multiReq.requestFocus() }
        waitForIdle()
        onNodeWithTag("lbMulti").performKeyInput { pressKey(Key.Spacebar) }
        waitForIdle()
        val multiRow0FocusedSelected = onNodeWithTag("lbMultiRow0").capturePixels()
        runOnIdle { sinkReq.requestFocus() }
        waitForIdle()
        val multiRow0UnfocusedSelected = onNodeWithTag("lbMultiRow0").capturePixels()
        val multiSelectedDash = countNewPixelsOfColor(
            multiRow0UnfocusedSelected,
            multiRow0FocusedSelected,
            onSelectionDashColor,
        )
        assertTrue(
            multiSelectedDash >= 16,
            "ListBoxCheckItem should show contrasting focus dash after re-selecting with Space (multiSelectedDash=$multiSelectedDash)",
        )
    }

    @Test
    fun listViewAllModesAndTreeViewRenderFocusDashOnInitialFocusAndNavigation() = runComposeUiTest {
        val sinkReq = FocusRequester()
        val lvLargeReq = FocusRequester()
        val lvSmallReq = FocusRequester()
        val lvListReq = FocusRequester()
        val lvDetailsReq = FocusRequester()
        val tvReq = FocusRequester()

        val lvLargeState = ListViewState()
        val lvSmallState = ListViewState()
        val lvListState = ListViewState()
        val lvDetailsState = ListViewState()
        val treeState = TreeViewState()

        setContent {
            FocusHarness(sinkReq) {
                Row {
                    ListView(
                        items = listOf("Alpha", "Beta"),
                        mode = ListViewMode.LargeIcon,
                        state = lvLargeState,
                        itemLabel = { it },
                        itemIcon = { _, _ -> Box(Modifier.size(16.dp)) },
                        modifier = Modifier.size(180.dp, 85.dp).testTag("lvLarge").focusRequester(lvLargeReq),
                    )
                    Spacer(Modifier.width(6.dp))
                    ListView(
                        items = listOf("Alpha", "Beta"),
                        mode = ListViewMode.SmallIcon,
                        state = lvSmallState,
                        itemLabel = { it },
                        itemIcon = { _, _ -> Box(Modifier.size(12.dp)) },
                        modifier = Modifier.size(150.dp, 85.dp).testTag("lvSmall").focusRequester(lvSmallReq),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row {
                    ListView(
                        items = listOf("Alpha", "Beta"),
                        mode = ListViewMode.List,
                        state = lvListState,
                        itemLabel = { it },
                        itemIcon = { _, _ -> Box(Modifier.size(12.dp)) },
                        modifier = Modifier.size(180.dp, 85.dp).testTag("lvList").focusRequester(lvListReq),
                    )
                    Spacer(Modifier.width(6.dp))
                    ListView(
                        items = listOf("One", "Two"),
                        mode = ListViewMode.Details,
                        state = lvDetailsState,
                        itemLabel = { it },
                        itemIcon = { _, _ -> Box(Modifier.size(12.dp)) },
                        columns = listOf(ListViewColumn("Name") { it }),
                        modifier = Modifier.size(150.dp, 85.dp).testTag("lvDetails").focusRequester(lvDetailsReq),
                    )
                }
                Spacer(Modifier.height(6.dp))
                TreeView(
                    state = treeState,
                    modifier = Modifier.size(180.dp, 70.dp).testTag("tv").focusRequester(tvReq),
                ) {
                    item(key = "root", label = "Root") { TreeViewItem("Root") }
                    item(key = "other", label = "Other") { TreeViewItem("Other") }
                }
            }
        }

        for ((tag, req, lvState) in listOf(
            Triple("lvLarge", lvLargeReq, lvLargeState),
            Triple("lvSmall", lvSmallReq, lvSmallState),
            Triple("lvList", lvListReq, lvListState),
            Triple("lvDetails", lvDetailsReq, lvDetailsState),
        )) {
            runOnIdle { sinkReq.requestFocus() }
            waitForIdle()
            val before = onNodeWithTag(tag).capturePixels()
            runOnIdle { req.requestFocus() }
            waitForIdle()
            val focused = onNodeWithTag(tag).capturePixels()
            assertEquals(0, lvState.focusedIndex, "Focusing unselected $tag should focus index 0")
            assertTrue(
                countNewPixelsOfColor(before, focused, defaultScheme.windowFrame) >= 10,
                "Unselected $tag should draw dotted focus rect on item 0 upon focus",
            )
        }

        // Unselected TreeView: focusing immediately draws dotted focus rect on first node
        runOnIdle { sinkReq.requestFocus() }
        waitForIdle()
        val tvBefore = onNodeWithTag("tv").capturePixels()
        runOnIdle { tvReq.requestFocus() }
        waitForIdle()
        val tvFocused = onNodeWithTag("tv").capturePixels()
        assertEquals("root", treeState.focusedKey, "Focusing unselected TreeView should focus first node")
        assertTrue(
            countNewPixelsOfColor(tvBefore, tvFocused, defaultScheme.windowFrame) >= 12,
            "Unselected TreeView should draw dotted focus rect on first node upon focus",
        )

        // Space selects the initially focused tree node
        onNodeWithTag("tv").performKeyInput { pressKey(Key.Spacebar) }
        waitForIdle()
        assertEquals("root", treeState.selectedKey, "Space should select the focused TreeView node")
    }

    @Test
    fun sliderWellGroupToolbarTextBoxSpinBoxComboAndShortcutRenderFocusUi() = runComposeUiTest {
        val sinkReq = FocusRequester()
        val sliderHReq = FocusRequester()
        val sliderVReq = FocusRequester()
        val well0Req = FocusRequester()
        val tbBtnReq = FocusRequester()
        val tbToggleReq = FocusRequester()
        val textReq = FocusRequester()
        val spinReq = FocusRequester()
        val comboReq = FocusRequester()
        val ddComboReq = FocusRequester()
        val shortcutReq = FocusRequester()

        var wellSelected by mutableIntStateOf(0)
        var textVal by mutableStateOf("")
        var spinVal by mutableIntStateOf(4)
        var comboVal by mutableStateOf("")
        var ddComboVal by mutableStateOf("")
        var shortcut by mutableStateOf<ShortcutKey?>(null)

        setContent {
            FocusHarness(sinkReq) {
                Row {
                    Slider(
                        step = 2,
                        steps = 5,
                        onStep = {},
                        modifier = Modifier.width(100.dp).testTag("sliderH").focusRequester(sliderHReq),
                    )
                    Spacer(Modifier.width(6.dp))
                    Slider(
                        step = 2,
                        steps = 5,
                        onStep = {},
                        orientation = Orientation.Vertical,
                        modifier = Modifier.height(70.dp).testTag("sliderV").focusRequester(sliderVReq),
                    )
                    Spacer(Modifier.width(6.dp))
                    WellGroup(columns = 2) {
                        Row {
                            ColorWell(
                                color = Color.Red,
                                selected = wellSelected == 0,
                                onClick = { wellSelected = 0 },
                                modifier = Modifier.testTag("well0").focusRequester(well0Req),
                            )
                            ColorWell(
                                color = Color.Blue,
                                selected = wellSelected == 1,
                                onClick = { wellSelected = 1 },
                                modifier = Modifier.testTag("well1"),
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Toolbar {
                        ToolbarButton(
                            onClick = {},
                            focusable = true,
                            modifier = Modifier.testTag("tbBtn").focusRequester(tbBtnReq),
                        ) { Text("B") }
                        ToolbarToggleButton(
                            checked = false,
                            onCheckedChange = {},
                            focusable = true,
                            modifier = Modifier.testTag("tbToggle").focusRequester(tbToggleReq),
                        ) { Text("T") }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row {
                    TextBox(
                        value = textVal,
                        onValueChange = { textVal = it },
                        singleLine = true,
                        modifier = Modifier.width(100.dp).testTag("text").focusRequester(textReq),
                    )
                    Spacer(Modifier.width(6.dp))
                    SpinBox(
                        value = spinVal,
                        onValueChange = { spinVal = it },
                        range = 0..10,
                        modifier = Modifier.width(80.dp).testTag("spin").focusRequester(spinReq),
                    )
                    Spacer(Modifier.width(6.dp))
                    ShortcutKeyInput(
                        shortcut = shortcut,
                        onShortcutChange = { shortcut = it },
                        modifier = Modifier.width(100.dp).testTag("shortcut").focusRequester(shortcutReq),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row {
                    ComboBox(
                        value = comboVal,
                        onValueChange = { comboVal = it },
                        items = listOf("Alpha", "Beta"),
                        visibleItemCount = 3,
                        modifier = Modifier.width(110.dp).testTag("combo").focusRequester(comboReq),
                    )
                    Spacer(Modifier.width(6.dp))
                    DropDownComboBox(
                        value = ddComboVal,
                        onValueChange = { ddComboVal = it },
                        items = listOf("One", "Two"),
                        modifier = Modifier.width(110.dp).testTag("ddCombo").focusRequester(ddComboReq),
                    )
                }
            }
        }

        // Dash-based focus controls: Slider (H/V), Well0, ToolbarButton, ToolbarToggleButton
        for ((tag, req) in listOf(
            "sliderH" to sliderHReq,
            "sliderV" to sliderVReq,
            "well0" to well0Req,
            "tbBtn" to tbBtnReq,
            "tbToggle" to tbToggleReq,
        )) {
            runOnIdle { sinkReq.requestFocus() }
            waitForIdle()
            val before = onNodeWithTag(tag).capturePixels()
            runOnIdle { req.requestFocus() }
            waitForIdle()
            val after = onNodeWithTag(tag).capturePixels()
            val newDash = countNewPixelsOfColor(before, after, defaultScheme.windowFrame)
            assertTrue(newDash >= 12, "$tag should draw dotted focus rect when focused (newDash=$newDash)")
        }

        // WellGroup arrow navigation moves focus dash from well0 to well1
        runOnIdle { sinkReq.requestFocus() }
        waitForIdle()
        val well1Unfocused = onNodeWithTag("well1").capturePixels()
        runOnIdle { well0Req.requestFocus() }
        waitForIdle()
        onNodeWithTag("well0").performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        val well1Focused = onNodeWithTag("well1").capturePixels()
        assertTrue(
            countNewPixelsOfColor(well1Unfocused, well1Focused, defaultScheme.windowFrame) >= 12,
            "Well 1 should draw dotted focus rect after DirectionRight in WellGroup",
        )

        // Caret-based focus controls: TextBox, SpinBox, ShortcutKeyInput, ComboBox, DropDownComboBox
        for ((tag, req) in listOf(
            "text" to textReq,
            "spin" to spinReq,
            "shortcut" to shortcutReq,
            "combo" to comboReq,
            "ddCombo" to ddComboReq,
        )) {
            runOnIdle { sinkReq.requestFocus() }
            waitForIdle()
            val before = onNodeWithTag(tag).capturePixels()
            runOnIdle { req.requestFocus() }
            waitForIdle()
            val after = onNodeWithTag(tag).capturePixels()
            val diffs = countDifferingPixels(before, after)
            assertTrue(diffs >= 6, "$tag should draw visible text caret when focused (diffs=$diffs)")
        }
    }

    @Test
    fun menuBarAndMenuRenderSelectionHighlightOnKeyboardNavigation() = runComposeUiTest {
        val menuBarState = MenuBarState()
        val menuState = MenuState()
        val menuReq = FocusRequester()

        setContent {
            Win9xTheme {
                Column(modifier = Modifier.padding(8.dp)) {
                    MenuBar(
                        state = menuBarState,
                        modifier = Modifier.width(180.dp).testTag("menuBar"),
                    ) {
                        menu("File", mnemonic = 'F') {
                            MenuItemLabel(
                                label = "Open",
                                selected = false,
                                onClick = {},
                                modifier = Modifier.menuItem("open"),
                            )
                        }
                        menu("Edit", mnemonic = 'E') {
                            MenuItemLabel(
                                label = "Copy",
                                selected = false,
                                onClick = {},
                                modifier = Modifier.menuItem("copy"),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Menu(
                        state = menuState,
                        requestFocusOnAppear = true,
                        modifier = Modifier.testTag("menu").focusRequester(menuReq),
                    ) { state ->
                        MenuItemLabel(
                            label = "Cut",
                            selected = state.selectedItem == "cut",
                            onClick = {},
                            modifier = Modifier.menuItem("cut"),
                        )
                        MenuItemLabel(
                            label = "Paste",
                            selected = state.selectedItem == "paste",
                            onClick = {},
                            modifier = Modifier.menuItem("paste"),
                        )
                    }
                }
            }
        }

        // MenuBar inactive -> enter menu bar mode -> selection highlight appears on "File"
        val barBefore = onNodeWithTag("menuBar").capturePixels()
        assertEquals(0, countPixelsOfColor(barBefore, defaultScheme.highlight))

        runOnIdle { menuBarState.enterMenuBarMode(0) }
        waitForIdle()
        val barActive0 = onNodeWithTag("menuBar").capturePixels()
        assertTrue(
            countPixelsOfColor(barActive0, defaultScheme.highlight) >= 50,
            "Active MenuBar title should render selection highlight",
        )

        onNodeWithTag("menuBar").performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        val barActive1 = onNodeWithTag("menuBar").capturePixels()
        assertTrue(
            countDifferingPixels(barActive0, barActive1) >= 50,
            "DirectionRight in MenuBar should move selection highlight to Edit",
        )

        // Close MenuBar and focus Menu -> keyboard navigation renders selection highlight on active MenuItemLabel
        runOnIdle {
            menuBarState.closeMenu()
            menuReq.requestFocus()
        }
        waitForIdle()
        val menuBefore = onNodeWithTag("menu").capturePixels()
        assertEquals(0, countPixelsOfColor(menuBefore, defaultScheme.highlight))

        onNodeWithTag("menu").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        val menuAfterDown = onNodeWithTag("menu").capturePixels()
        assertTrue(
            countPixelsOfColor(menuAfterDown, defaultScheme.highlight) >= 50,
            "DirectionDown in Menu should highlight the active MenuItemLabel",
        )
    }
}
