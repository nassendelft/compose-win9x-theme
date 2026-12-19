package nl.ncaj.theme.win9x

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import nl.ncaj.compose.resource.ico.IcoImage
import nl.ncaj.compose.resource.ico.IcoResource
import nl.ncaj.theme.win9x.components_overview.generated.resources.Res
import nl.ncaj.theme.win9x.components_overview.generated.resources.ico
import nl.ncaj.theme.win9x.controls.*
import nl.ncaj.theme.win9x.vector.Win9xShellIcons
import nl.ncaj.theme.win9x.vector.Win9xToolbarIcons

@Composable
fun Overview(
    modifier: Modifier = Modifier,
    itemsPerRow: Int = 3,
    onOpenMdiWorkspace: (() -> Unit)? = null,
    onOpenShellDemo: (() -> Unit)? = null,
) {
    val state = rememberLazyListState()
    val verticalScrollbarAdapter = rememberScrollbarAdapter(state)

    val exampleItems = listOf<@Composable () -> Unit>(
        @Composable { ExampleItem("Button") { ButtonExample() } },
        @Composable { ExampleItem("Option set") { OptionSetButtonExample() } },
        @Composable { ExampleItem("Menu button") { MenuButtonExample() } },
        @Composable { ExampleItem("Option button") { OptionButtonExample() } },
        @Composable { ExampleItem("CheckBox") { CheckboxExample() } },
        @Composable { ExampleItem("TextBox") { TextBoxExample() } },
        @Composable { ExampleItem("Slider") { SliderExample() } },
        @Composable { ExampleItem("ListBox") { ListBoxExample() } },
        @Composable { ExampleItem("Scrollbar") { ScrollbarExample() } },
        @Composable { ExampleItem("SpinBox") { SpinBoxExample() } },
        @Composable { ExampleItem("TreeView") { TreeViewExample() } },
        @Composable { ExampleItem("Tabs") { TabsExample() } },
        @Composable { ExampleItem("Progress Indicator") { ProgressIndicatorExample() } },
        @Composable { ExampleItem("Dropdown ListBox") { DropDownListBoxExample() } },
        @Composable { ExampleItem("ComboBox") { ComboBoxExample() } },
        @Composable { ExampleItem("DropDownComboBox") { DropDownComboBoxExample() } },
        @Composable { ExampleItem("ListView") { ListViewExample() } },
        @Composable { ExampleItem("Label") { LabelExample() } },
        @Composable { ExampleItem("Tooltip") { TooltipExample() } },
        @Composable { ExampleItem("Well") { WellExample() } },
        @Composable { ExampleItem("Shortcut Key") { ShortcutKeyInputExample() } },
        @Composable { ExampleItem("Toolbar") { ToolbarExample() } },
        @Composable { ExampleItem("SplitPane") { SplitPaneExample() } },
        @Composable { ExampleItem("Dialog & Message") { DialogAndMessageBoxExample() } },
        @Composable { ExampleItem("PaletteWindow") { PaletteWindowExample() } },
        @Composable { ExampleItem("PropertySheet") { PropertySheetExample() } },
        @Composable { ExampleItem("Wizard & Help") { WizardAndContextHelpExample() } },
        @Composable { ExampleItem("Mouse Pointers") { MousePointersExample() } },
        @Composable { ExampleItem("Hyperlink") { HyperlinkExample() } },
        @Composable { ExampleItem("IP Address") { IpAddressInputExample() } },
        @Composable { ExampleItem("Month Calendar") { MonthCalendarExample() } },
        @Composable { ExampleItem("Date & Time") { DateTimePickerExample() } },
        @Composable { ExampleItem("MDI Container") { MdiContainerExample(onOpenMdiWorkspace) } },
        @Composable { ExampleItem("Taskbar & Start") { TaskbarAndStartMenuExample(onOpenShellDemo) } },
    ).chunked(itemsPerRow)

    val scrollContent: @Composable () -> Unit = {
        ScrollableHost(
            modifier = Modifier.fillMaxSize().sunkenBorder(),
            verticalScrollbarAdapter = verticalScrollbarAdapter,
        ) {
            LazyColumn(
                state = state,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                exampleItems.forEach { items ->
                    item { Row { items.forEach { item -> item() } } }
                }
            }
        }
    }

    if (LocalMnemonicRegistry.current != null) {
        Box(modifier = modifier) {
            scrollContent()
        }
    } else {
        MnemonicScope(modifier = modifier) {
            scrollContent()
        }
    }
}

@Composable
private fun ExampleItem(
    label: String,
    content: @Composable () -> Unit,
) {
    Box(Modifier.size(220.dp).padding(4.dp)) {
        Grouping(
            label = label,
            modifier = Modifier.fillMaxSize(),
            labelAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.matchParentSize(),
                content = { content() }
            )
        }
    }
}

@Composable
private fun ButtonExample() {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Button(
            onClick = {},
            isDefault = true,
        ) { Text("Default") }

        Button(
            onClick = {},
        ) { Text("Normal") }

        Button(
            onClick = {},
            enabled = false,
        ) { Text("Disabled") }
    }
}

@Composable
private fun OptionSetButtonExample() {
    var set by remember { mutableStateOf(false) }
    var optionState by remember { mutableStateOf(OptionSetState.Mixed) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OptionSetButton(set = set, onSetChanged = { set = it }) {
            Text(if (set) "Set" else "Not set")
        }
        OptionSetButton(
            state = optionState,
            onClick = {
                optionState = when (optionState) {
                    OptionSetState.Mixed -> OptionSetState.On
                    OptionSetState.On -> OptionSetState.Off
                    OptionSetState.Off -> OptionSetState.Mixed
                }
            },
        ) {
            Text(
                when (optionState) {
                    OptionSetState.Mixed -> "Mixed"
                    OptionSetState.On -> "On"
                    OptionSetState.Off -> "Off"
                }
            )
        }
        OptionSetButton(set = true, onSetChanged = {}, enabled = false) {
            Text("Set Disabled")
        }
    }
}

private data object MenuId1
private data object MenuId2
private data object MenuId3

@Composable
private fun MenuButtonExample() {
    var optionChecked by remember { mutableStateOf(true) }
    var boxChecked by remember { mutableStateOf(true) }

    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        MenuButton(label = { Text("Menu") }) { state ->
            val selected = state.selectedItem

            MenuItemLabel(
                label = "Default",
                isDefault = true,
                shortcut = "Ctrl+D",
                mnemonic = 'D',
                modifier = Modifier.menuItem(key = 0),
                selected = selected == 0,
                onClick = {},
            )
            MenuItemOptionButton(
                label = "Option button",
                mnemonic = 'O',
                shortcut = "Ctrl+O",
                modifier = Modifier.menuItem(key = 1),
                selected = selected == 1,
                checked = optionChecked,
                onCheckChanged = { optionChecked = it },
            )
            MenuItemCascade(
                label = "Sub menu 1",
                mnemonic = '1',
                modifier = Modifier.menuItem(key = 2, cascadeMenuId = MenuId1),
                selected = state.visibleMenus.contains(MenuId1) || selected == 2,
            )
            MenuItemCheckBox(
                label = "Checkbox",
                mnemonic = 'C',
                modifier = Modifier.menuItem(key = 3),
                selected = selected == 3,
                checked = boxChecked,
                onCheckChanged = { boxChecked = it },
            )
            MenuItemLabel(
                label = "Unavailable",
                enabled = false,
                modifier = Modifier.menuItem(key = 9, enabled = false),
                selected = selected == 9,
                onClick = {},
            )
            MenuItemDivider()
            MenuItemCascade(
                label = "Sub menu 2",
                mnemonic = '2',
                modifier = Modifier.menuItem(key = 4, cascadeMenuId = MenuId2),
                selected = state.visibleMenus.contains(MenuId2) || selected == 4,
            )

            cascadeMenu(MenuId1) {
                MenuItemLabel(
                    label = "Sub command 1",
                    modifier = Modifier.menuItem(key = 5),
                    selected = selected == 5,
                    onClick = {},
                )
                MenuItemCascade(
                    label = "Sub menu 3",
                    modifier = Modifier.menuItem(key = 6, cascadeMenuId = MenuId3),
                    selected = state.visibleMenus.contains(MenuId3) || selected == 6,
                )

                cascadeMenu(MenuId3) {
                    MenuItemLabel(
                        label = "Sub command 3",
                        modifier = Modifier.menuItem(key = 8),
                        selected = selected == 8,
                        onClick = {},
                    )
                }
            }

            cascadeMenu(MenuId2) {
                MenuItemLabel(
                    label = "Sub command 2",
                    modifier = Modifier.menuItem(key = 7),
                    selected = selected == 7,
                    onClick = {},
                )
            }
        }
        MenuButton(label = { Text("Disabled") }, enabled = false)
    }
}

@Composable
private fun OptionButtonExample() {
    var selectedOption by remember { mutableIntStateOf(0) }
    OptionButtonGroup {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            OptionButton(selected = selectedOption == 0, onClick = { selectedOption = 0 }) {
                Text("Option 1")
            }
            OptionButton(selected = selectedOption == 1, onClick = { selectedOption = 1 }) {
                Text("Option 2")
            }
            OptionButton(selected = false, onClick = {}, enabled = false) {
                Text("Disabled")
            }
            OptionButton(selected = true, onClick = {}, enabled = false) {
                Text("Disabled selected")
            }
        }
    }
}

@Composable
private fun CheckboxExample() {
    var checked by remember { mutableStateOf(true) }
    var mixedState by remember { mutableStateOf(CheckboxState.Mixed) }
    var flatChecked by remember { mutableStateOf(true) }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Checkbox(checked = checked, onCheckChange = { checked = it }) {
            Text("Default")
        }
        Checkbox(state = mixedState, onClick = { mixedState = mixedState.nextState() }) {
            Text("Mixed (${mixedState.name})")
        }
        Checkbox(checked = flatChecked, onCheckChange = { flatChecked = it }, flat = true) {
            Text("Flat")
        }
        Checkbox(checked = false, onCheckChange = {}, enabled = false) {
            Text("Disabled")
        }
        Checkbox(checked = true, onCheckChange = {}, enabled = false) {
            Text("Disabled checked")
        }
    }
}

@Composable
private fun TextBoxExample() {
    var text by remember { mutableStateOf("Default") }
    var multilineText by remember { mutableStateOf("Line 1\nLine 2\nLine 3\nLine 4\nLine 5") }
    val scrollState = rememberScrollState()
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        TextBox(text, onValueChange = { text = it }, singleLine = true)
        TextBox("Read-only", onValueChange = {}, readOnly = true, singleLine = true)
        TextBox("Disabled", onValueChange = {}, enabled = false, singleLine = true)
        TextBox(
            value = multilineText,
            onValueChange = { multilineText = it },
            verticalScrollState = scrollState,
            modifier = Modifier.size(140.dp, 54.dp),
        )
    }
}

@Composable
private fun SliderExample() {
    var horizontalStep by remember { mutableIntStateOf(1) }
    var bothTicksStep by remember { mutableIntStateOf(2) }
    var verticalStep by remember { mutableIntStateOf(3) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Slider(step = horizontalStep, steps = 5, onStep = { horizontalStep = it })
            Slider(
                step = bothTicksStep,
                steps = 5,
                onStep = { bothTicksStep = it },
                tickPlacement = SliderTickPlacement.Both,
            )
            Slider(step = 2, steps = 5, onStep = {}, enabled = false)
        }
        Slider(
            step = verticalStep,
            steps = 5,
            onStep = { verticalStep = it },
            orientation = Orientation.Vertical,
            modifier = Modifier.height(100.dp),
        )
    }
}

@Composable
private fun ListBoxExample() {
    val items = remember {
        listOf(
            "Apple",
            "Apricot",
            "Banana (disabled)",
            "Cherry",
            "Cranberry",
            "Date",
            "Fig",
            "Grape",
            "Lemon",
            "Mango",
        )
    }
    var mode by remember { mutableStateOf(ListBoxSelectionMode.Single) }
    var enabled by remember { mutableStateOf(true) }
    val state = rememberListBoxState(
        itemCount = items.size,
        defaultIndex = 0,
        selectionMode = mode,
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        ListBox(
            state = state,
            enabled = enabled,
            itemLabel = { items[it] },
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) { index ->
            val itemEnabled = index != 2
            if (mode == ListBoxSelectionMode.Multiple) {
                ListBoxCheckItem(
                    text = items[index],
                    enabled = itemEnabled,
                )
            } else {
                Text(
                    modifier = Modifier
                        .listBoxItem(enabled = itemEnabled, label = items[index])
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    text = items[index],
                    enabled = enabled && itemEnabled,
                    selected = enabled && state.isSelected(index),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OptionButtonGroup {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OptionButton(
                        selected = mode == ListBoxSelectionMode.Single,
                        onClick = { mode = ListBoxSelectionMode.Single },
                        label = { Text("1") },
                    )
                    OptionButton(
                        selected = mode == ListBoxSelectionMode.Extended,
                        onClick = { mode = ListBoxSelectionMode.Extended },
                        label = { Text("Ext") },
                    )
                    OptionButton(
                        selected = mode == ListBoxSelectionMode.Multiple,
                        onClick = { mode = ListBoxSelectionMode.Multiple },
                        label = { Text("Multi") },
                    )
                }
            }
            Checkbox(
                checked = enabled,
                onCheckChange = { enabled = it },
                label = { Text("On") },
            )
        }
    }
}

@Composable
private fun ScrollbarExample() {
    var overflowContent by remember { mutableStateOf(true) }
    val horizontalScrollState = rememberScrollState()
    val verticalScrollState = rememberScrollState()
    val horizontalScrollbarAdapter = rememberScrollbarAdapter(horizontalScrollState)
    val verticalScrollbarAdapter = rememberScrollbarAdapter(verticalScrollState)

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableHost(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .sunkenBorder(),
            horizontalScrollbarAdapter = horizontalScrollbarAdapter,
            verticalScrollbarAdapter = verticalScrollbarAdapter,
        ) {
            Text(
                text = if (overflowContent) {
                    (1..20).joinToString("\n") { line ->
                        "Line $line: Some text that extends past the viewport edge"
                    }
                } else {
                    "Fits within viewport"
                },
                modifier = Modifier
                    .fillMaxSize()
                    .background(Win9xTheme.colorScheme.window)
                    .padding(4.dp)
                    .horizontalScroll(horizontalScrollState)
                    .verticalScroll(verticalScrollState)
            )
        }
        Checkbox(
            checked = overflowContent,
            onCheckChange = { overflowContent = it },
            label = { Text("Overflow content") },
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun SpinBoxExample() {
    var value by remember { mutableIntStateOf(1) }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        SpinBox(
            value = value,
            onValueChange = { value = it },
            range = 1..12,
            wrapAround = true,
        )
        SpinBox(
            value = 5,
            onValueChange = {},
            range = 0..10,
            enabled = false,
        )
    }
}

@Composable
private fun TreeViewExample() {
    var collapsable by remember { mutableStateOf(true) }
    var showRelationship by remember { mutableStateOf(true) }
    val treeState = rememberTreeViewState(initialSelectedKey = "Value 1")

    fun TreeViewScope.labelItem(
        label: String,
        enabled: Boolean = true,
        children: (TreeViewScope.() -> Unit)? = null,
    ) = item(key = label, children = children, label = label, enabled = enabled) {
        TreeViewItem(
            label = label,
            enabled = enabled,
            leadingIcon = {
                IcoImage(
                    resource = Res.ico.directory_open,
                    contentDescription = null,
                    colorFilter = Win9xOverlayColorFilter(selected = enabled && treeState.selectedKey == label),
                )
            },
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TreeView(
            state = treeState,
            collapsable = collapsable,
            showRelationship = showRelationship,
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) {
            labelItem("Value 1")
            labelItem("Value 2", enabled = false)
            labelItem("Value 3") {
                labelItem("Value 3.1")
                labelItem("Value 3.2") {
                    labelItem("Value 3.2.1") {
                        labelItem("Value 3.2.1.1")
                        labelItem("Value 3.2.1.2") {
                            labelItem("Value 3.2.1.2.1")
                            labelItem("Value 3.2.1.2.2")
                        }
                        labelItem("Value 3.2.1.3")
                    }
                    labelItem("Value 3.2.2") {
                        labelItem("Value 3.2.2.1")
                        labelItem("Value 3.2.2.2") {
                            labelItem("Value 3.2.2.2.1") {
                                labelItem("Value 3.2.2.2.1.1")
                            }
                        }
                    }
                }
                labelItem("Value 3.3")
                labelItem("Value 3.4") {
                    labelItem("Value 3.4.1")
                }
            }
        }
        Row(
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Checkbox(
                checked = collapsable,
                onCheckChange = { collapsable = it },
                label = { Text("Collapsable") },
            )
            Spacer(Modifier.width(4.dp))
            Checkbox(
                checked = showRelationship,
                onCheckChange = { showRelationship = it },
                label = { Text("Relationship") },
            )
        }
    }
}

@Composable
private fun TabsExample() {
    val tabSpecs = remember {
        listOf(
            "General" to 'G',
            "Display" to 'D',
            "Sounds" to 'S',
            "Disabled" to 'i',
            "Network" to 'N',
            "Advanced" to 'A',
        )
    }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var pageOption by remember { mutableStateOf(true) }

    TabHost(
        selectedTabIndex = selectedTabIndex,
        onTabSelected = { selectedTabIndex = it },
        tabCount = tabSpecs.size,
        tabEnabled = { it != 3 },
        tabMnemonic = { tabSpecs[it].second },
        tabTooltip = { index ->
            if (index == 3) "Unavailable tab" else "${tabSpecs[index].first} page"
        },
        tabs = { index ->
            val (label, mnemonic) = tabSpecs[index]
            Text(text = label, mnemonic = mnemonic)
        },
        modifier = Modifier.fillMaxSize(),
        content = {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize().padding(4.dp),
            ) {
                Text(text = "Tab: ${tabSpecs[selectedTabIndex].first}")
                Checkbox(
                    checked = pageOption,
                    onCheckChange = { pageOption = it },
                    label = { Text("Ctrl+Tab inside page") },
                )
            }
        },
    )
}

@Composable
private fun ProgressIndicatorExample() {
    val infiniteTransition = rememberInfiniteTransition()
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            repeatMode = RepeatMode.Reverse,
            animation = tween(durationMillis = 1000, easing = LinearEasing)
        )
    )
    ProgressIndicator(progress)
}

@Composable
private fun DropDownListBoxExample() {
    val items = remember {
        listOf(
            "Apple",
            "Apricot (disabled)",
            "Banana",
            "Blueberry",
            "Cherry",
            "Cranberry",
            "Date",
            "Elderberry",
            "Fig",
            "Grape",
            "Lemon",
            "Mango",
        )
    }
    var selectedItem by remember { mutableIntStateOf(0) }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        DropDownListBox(
            items = items,
            selectedIndex = selectedItem,
            onItemSelected = { selectedItem = it },
            itemEnabled = { it != 1 },
            modifier = Modifier.fillMaxWidth(),
        )
        DropDownListBox(
            items = items,
            selectedIndex = 0,
            onItemSelected = {},
            enabled = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ComboBoxExample() {
    val items = remember {
        listOf(
            "Apple",
            "Apricot",
            "Banana (disabled)",
            "Cherry",
            "Cranberry",
            "Date",
            "Fig",
            "Grape",
            "Lemon",
            "Mango",
        )
    }
    var value by remember { mutableStateOf("") }

    ComboBox(
        value = value,
        onValueChange = { value = it },
        items = items,
        itemEnabled = { it != 2 },
        visibleItemCount = 5,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun DropDownComboBoxExample() {
    val items = remember {
        listOf(
            "Courier New",
            "Fixedsys (disabled)",
            "MS Sans Serif",
            "MS Serif",
            "Small Fonts",
            "Symbol",
            "System",
            "Tahoma",
            "Times New Roman",
            "Verdana",
        )
    }
    var value by remember { mutableStateOf("MS Sans Serif") }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        DropDownComboBox(
            value = value,
            onValueChange = { value = it },
            items = items,
            itemEnabled = { it != 1 },
            modifier = Modifier.fillMaxWidth(),
        )
        DropDownComboBox(
            value = "Disabled",
            onValueChange = {},
            items = items,
            enabled = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private data class DemoListViewItem(
    val id: Int,
    val label: String,
    val description: String,
    val sizeKb: Int,
    val icon: IcoResource,
)

@Composable
private fun ListViewExample() {
    var selectedMode by remember { mutableStateOf(ListViewMode.LargeIcon) }
    val listState = rememberListViewState()
    val items = remember {
        mutableStateListOf(
            *(0 until 16).map { index ->
                DemoListViewItem(
                    id = index,
                    label = if (index == 2) "Disabled $index" else "Item $index",
                    description = if (index % 2 == 0) "Folder" else "Shortcut",
                    sizeKb = (index + 1) * 4,
                    icon = Res.ico.directory_open,
                )
            }.toTypedArray(),
        )
    }
    var sortColumn by remember { mutableIntStateOf(0) }
    var sortDirection by remember { mutableStateOf(ListViewSortDirection.None) }

    fun toggleSort(column: Int) {
        if (sortColumn != column) {
            sortColumn = column
            sortDirection = ListViewSortDirection.Ascending
        } else {
            sortDirection = when (sortDirection) {
                ListViewSortDirection.None -> ListViewSortDirection.Ascending
                ListViewSortDirection.Ascending -> ListViewSortDirection.Descending
                ListViewSortDirection.Descending -> ListViewSortDirection.None
            }
        }
    }

    val displayedItems = remember(items.toList(), sortColumn, sortDirection) {
        when (sortDirection) {
            ListViewSortDirection.None -> items.toList()
            ListViewSortDirection.Ascending -> when (sortColumn) {
                0 -> items.sortedBy { it.label }
                1 -> items.sortedBy { it.description }
                else -> items.sortedBy { it.sizeKb }
            }
            ListViewSortDirection.Descending -> when (sortColumn) {
                0 -> items.sortedByDescending { it.label }
                1 -> items.sortedByDescending { it.description }
                else -> items.sortedByDescending { it.sizeKb }
            }
        }
    }

    val columns = listOf(
        ListViewColumn<DemoListViewItem>(
            title = "Name",
            initialWidth = 96.dp,
            sortDirection = if (sortColumn == 0) sortDirection else ListViewSortDirection.None,
            onHeaderClick = { toggleSort(0) },
            cellText = { it.label },
        ),
        ListViewColumn<DemoListViewItem>(
            title = "Type",
            initialWidth = 72.dp,
            sortDirection = if (sortColumn == 1) sortDirection else ListViewSortDirection.None,
            onHeaderClick = { toggleSort(1) },
            cellText = { it.description },
        ),
        ListViewColumn<DemoListViewItem>(
            title = "Size",
            initialWidth = 56.dp,
            sortDirection = if (sortColumn == 2) sortDirection else ListViewSortDirection.None,
            onHeaderClick = { toggleSort(2) },
            cellText = { "${it.sizeKb} KB" },
        ),
    )

    Column {
        ListView(
            items = displayedItems,
            mode = selectedMode,
            state = listState,
            columns = columns,
            itemLabel = { it.label },
            itemIcon = { item, selected ->
                IcoImage(
                    resource = item.icon,
                    contentDescription = null,
                    colorFilter = Win9xOverlayColorFilter(selected = selected),
                )
            },
            itemEnabled = { displayedItems[it].id != 2 },
            onItemRename = { index, newName ->
                val trimmed = newName.trim()
                if (trimmed.isNotEmpty() && index in displayedItems.indices) {
                    val targetId = displayedItems[index].id
                    val rawIndex = items.indexOfFirst { it.id == targetId }
                    if (rawIndex >= 0) {
                        items[rawIndex] = items[rawIndex].copy(label = trimmed)
                    }
                }
            },
            itemContextMenu = { menuState, selectedIndices, dismiss ->
                val renameTarget = listState.focusedIndex.takeIf { it in selectedIndices }
                    ?: selectedIndices.firstOrNull()
                MenuItemLabel(
                    label = "Rename",
                    mnemonic = 'R',
                    shortcut = "F2",
                    enabled = renameTarget != null,
                    modifier = Modifier.menuItem("rename"),
                    selected = menuState.selectedItem == "rename",
                    onClick = {
                        dismiss()
                        if (renameTarget != null) listState.startRename(renameTarget)
                    },
                )
                MenuItemDivider()
                MenuItemLabel(
                    label = "Select All",
                    mnemonic = 'A',
                    shortcut = "Ctrl+A",
                    modifier = Modifier.menuItem("selectAll"),
                    selected = menuState.selectedItem == "selectAll",
                    onClick = {
                        dismiss()
                        listState.selectAll(displayedItems.size) { displayedItems[it].id != 2 }
                    },
                )
            },
            whitespaceContextMenu = { menuState, dismiss ->
                ListViewMode.entries.forEach { mode ->
                    MenuItemOptionButton(
                        label = mode.name,
                        selected = menuState.selectedItem == mode.name,
                        checked = selectedMode == mode,
                        modifier = Modifier.menuItem(mode.name),
                        onCheckChanged = {
                            selectedMode = mode
                            dismiss()
                        },
                    )
                }
                MenuItemDivider()
                MenuItemLabel(
                    label = "Select All",
                    mnemonic = 'A',
                    shortcut = "Ctrl+A",
                    modifier = Modifier.menuItem("selectAll"),
                    selected = menuState.selectedItem == "selectAll",
                    onClick = {
                        dismiss()
                        listState.selectAll(displayedItems.size) { displayedItems[it].id != 2 }
                    },
                )
            },
            modifier = Modifier.weight(1f),
        )
        OptionButtonGroup(modifier = Modifier.padding(top = 4.dp)) {
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ListViewMode.entries.forEachIndexed { index, mode ->
                    OptionButton(
                        selected = mode == selectedMode,
                        onClick = { selectedMode = mode },
                        label = { Text(mode.name) },
                        modifier = if (index == ListViewMode.entries.size - 1) Modifier
                        else Modifier.padding(end = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LabelExample() {
    var userName by remember { mutableStateOf("Administrator") }
    val fieldFocusRequester = remember { FocusRequester() }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Label(
            text = "User name:",
            mnemonic = 'U',
            targetFocusRequester = fieldFocusRequester,
        )
        TextBox(
            value = userName,
            onValueChange = { userName = it },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(fieldFocusRequester),
        )
        Label(
            text = "Disabled label (Alt+D)",
            mnemonic = 'D',
            enabled = false,
        )
        Text("Press Alt+U to focus the field.")
    }
}

@Composable
private fun TooltipExample() {
    var lastAction by remember { mutableStateOf("Hover a button") }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.Start,
        modifier = Modifier.fillMaxWidth(),
    ) {
        TooltipGroup {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TooltipBox(tooltip = "Cut (Ctrl+X)") {
                    Button(onClick = { lastAction = "Cut" }) {
                        Text("Cut")
                    }
                }
                TooltipBox(tooltip = "Copy (Ctrl+C)") {
                    Button(onClick = { lastAction = "Copy" }) {
                        Text("Copy")
                    }
                }
                TooltipBox(tooltip = "Paste (Ctrl+V)") {
                    Button(onClick = { lastAction = "Paste" }) {
                        Text("Paste")
                    }
                }
            }
        }
        Text(lastAction)
        Text("Move across buttons for instant handoff.")
    }
}

@Composable
private fun WellExample() {
    val swatches = remember {
        listOf(
            "Black" to Color(0xFF000000),
            "Maroon" to Color(0xFF800000),
            "Green" to Color(0xFF008000),
            "Navy" to Color(0xFF000080),
            "Teal" to Color(0xFF008080),
            "Disabled" to Color(0xFF800080),
            "Red" to Color(0xFFFF0000),
            "Yellow" to Color(0xFFFFFF00),
        )
    }
    var selectedIndex by remember { mutableIntStateOf(3) }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        WellGroup(columns = 4) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                swatches.chunked(4).forEachIndexed { rowIndex, rowSwatches ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        rowSwatches.forEachIndexed { colIndex, (_, color) ->
                            val index = rowIndex * 4 + colIndex
                            ColorWell(
                                color = color,
                                selected = selectedIndex == index,
                                enabled = index != 5,
                                onClick = { selectedIndex = index },
                            )
                        }
                    }
                }
            }
        }
        Text("Selected: ${swatches[selectedIndex].first}")
    }
}

@Composable
private fun ShortcutKeyInputExample() {
    var shortcut by remember {
        mutableStateOf<ShortcutKey?>(ShortcutKey(key = Key.K, ctrl = true, alt = true))
    }
    val inputFocusRequester = remember { FocusRequester() }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Label(
            text = "Shortcut key:",
            mnemonic = 'K',
            targetFocusRequester = inputFocusRequester,
        )
        ShortcutKeyInput(
            shortcut = shortcut,
            onShortcutChange = { shortcut = it },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(inputFocusRequester),
        )
        ShortcutKeyInput(
            shortcut = ShortcutKey(key = Key.F1),
            onShortcutChange = {},
            enabled = false,
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Type a combo or Backspace to clear.")
    }
}

@Composable
private fun ToolbarExample() {
    var largeButtons by remember { mutableStateOf(false) }
    var bold by remember { mutableStateOf(true) }
    var italic by remember { mutableStateOf(false) }
    var underlineState by remember { mutableStateOf(OptionSetState.Mixed) }
    var alignment by remember { mutableIntStateOf(0) }
    var hoveredDescription by remember { mutableStateOf<String?>(null) }
    var lastAction by remember { mutableStateOf("Ready") }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Toolbar(
            buttonSize = if (largeButtons) ToolbarButtonSize.Large else ToolbarButtonSize.Small,
            onHoverDescriptionChange = { hoveredDescription = it },
        ) {
            ToolbarButton(
                onClick = { lastAction = "New" },
                tooltip = "New",
                description = "Creates a new document",
            ) {
                ToolbarIcon(Win9xToolbarIcons.New, contentDescription = "New")
            }
            ToolbarButton(
                onClick = { lastAction = "Open" },
                tooltip = "Open",
                description = "Opens an existing document",
            ) {
                ToolbarIcon(Win9xToolbarIcons.Open, contentDescription = "Open")
            }
            ToolbarButton(
                onClick = { lastAction = "Save" },
                tooltip = "Save",
                description = "Saves the active document",
            ) {
                ToolbarIcon(Win9xToolbarIcons.Save, contentDescription = "Save")
            }
            ToolbarButton(
                onClick = {},
                enabled = false,
                tooltip = "Print (Disabled)",
            ) {
                ToolbarIcon(Win9xToolbarIcons.Print, contentDescription = "Print")
            }
            ToolbarDivider()
            ToolbarToggleButton(
                checked = bold,
                onCheckedChange = {
                    bold = it
                    lastAction = if (it) "Bold On" else "Bold Off"
                },
                tooltip = "Bold",
                description = "Makes the selection bold",
            ) {
                ToolbarIcon(Win9xToolbarIcons.Bold, contentDescription = "Bold")
            }
            ToolbarToggleButton(
                checked = italic,
                onCheckedChange = {
                    italic = it
                    lastAction = if (it) "Italic On" else "Italic Off"
                },
                tooltip = "Italic",
                description = "Makes the selection italic",
            ) {
                ToolbarIcon(Win9xToolbarIcons.Italic, contentDescription = "Italic")
            }
            ToolbarToggleButton(
                state = underlineState,
                onClick = {
                    underlineState = when (underlineState) {
                        OptionSetState.Off -> OptionSetState.On
                        OptionSetState.On -> OptionSetState.Mixed
                        OptionSetState.Mixed -> OptionSetState.Off
                    }
                    lastAction = "Underline: ${underlineState.name}"
                },
                tooltip = "Underline (${underlineState.name})",
                description = "Toggles underline (supports Mixed state)",
            ) {
                ToolbarIcon(Win9xToolbarIcons.Underline, contentDescription = "Underline")
            }
        }

        Toolbar(
            buttonSize = if (largeButtons) ToolbarButtonSize.Large else ToolbarButtonSize.Small,
            showTopDivider = false,
            onHoverDescriptionChange = { hoveredDescription = it },
        ) {
            ToolbarExclusiveGroup {
                ToolbarToggleButton(
                    checked = alignment == 0,
                    onCheckedChange = {
                        alignment = 0
                        lastAction = "Align Left"
                    },
                    tooltip = "Align Left",
                ) {
                    ToolbarIcon(Win9xToolbarIcons.AlignLeft, contentDescription = "Align Left")
                }
                ToolbarToggleButton(
                    checked = alignment == 1,
                    onCheckedChange = {
                        alignment = 1
                        lastAction = "Center"
                    },
                    tooltip = "Center",
                ) {
                    ToolbarIcon(Win9xToolbarIcons.AlignCenter, contentDescription = "Center")
                }
                ToolbarToggleButton(
                    checked = alignment == 2,
                    onCheckedChange = {
                        alignment = 2
                        lastAction = "Align Right"
                    },
                    tooltip = "Align Right",
                ) {
                    ToolbarIcon(Win9xToolbarIcons.AlignRight, contentDescription = "Align Right")
                }
            }
            ToolbarDivider()
            ToolbarButton(
                onClick = { lastAction = "Cut" },
                tooltip = "Cut",
            ) {
                ToolbarIcon(Win9xToolbarIcons.Cut, contentDescription = "Cut")
            }
            ToolbarButton(
                onClick = { lastAction = "Copy" },
                tooltip = "Copy",
            ) {
                ToolbarIcon(Win9xToolbarIcons.Copy, contentDescription = "Copy")
            }
            ToolbarButton(
                onClick = { lastAction = "Paste" },
                tooltip = "Paste",
            ) {
                ToolbarIcon(Win9xToolbarIcons.Paste, contentDescription = "Paste")
            }
        }

        Text(hoveredDescription ?: lastAction, maxLines = 1)
        Checkbox(
            checked = largeButtons,
            onCheckChange = { largeButtons = it },
            label = { Text("Large (32x30)") },
        )
    }
}

@Composable
private fun SplitPaneExample() {
    var vertical by remember { mutableStateOf(false) }
    val splitState = rememberSplitPaneState(initialSplit = true, initialFraction = 0.5f)
    val firstScroll = rememberScrollState()
    val secondScroll = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize()) {
        SplitPane(
            orientation = if (vertical) Orientation.Vertical else Orientation.Horizontal,
            state = splitState,
            minPaneSize = 36.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            firstPane = {
                ScrollableHost(
                    verticalScrollbarAdapter = rememberScrollbarAdapter(firstScroll),
                    modifier = Modifier.fillMaxSize().sunkenBorder(),
                ) {
                    Text(
                        text = (1..12).joinToString("\n") { "Pane 1 - Line $it" },
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Win9xTheme.colorScheme.window)
                            .verticalScroll(firstScroll)
                            .padding(4.dp),
                    )
                }
            },
            secondPane = {
                ScrollableHost(
                    verticalScrollbarAdapter = rememberScrollbarAdapter(secondScroll),
                    modifier = Modifier.fillMaxSize().sunkenBorder(),
                ) {
                    Text(
                        text = (1..12).joinToString("\n") { "Pane 2 - Line $it" },
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Win9xTheme.colorScheme.window)
                            .verticalScroll(secondScroll)
                            .padding(4.dp),
                    )
                }
            },
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Checkbox(
                checked = vertical,
                onCheckChange = { vertical = it },
                label = { Text("Vertical") },
            )
            Checkbox(
                checked = splitState.isSplit,
                onCheckChange = {
                    if (it) splitState.split() else splitState.unsplit()
                },
                label = { Text("Split") },
            )
        }
    }
}

@Composable
private fun DialogAndMessageBoxExample() {
    var showDialog by remember { mutableStateOf(false) }
    var showMessageBox by remember { mutableStateOf(false) }
    var messageIcon by remember { mutableStateOf(MessageBoxIcon.Warning) }
    var lastResult by remember { mutableStateOf("Result: None") }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Button(onClick = { showDialog = true }) {
            Text("Open DialogBox...")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Button(
                onClick = {
                    messageIcon = MessageBoxIcon.Information
                    showMessageBox = true
                },
                modifier = Modifier.defaultMinSize(minWidth = 56.dp),
            ) { Text("Info") }
            Button(
                onClick = {
                    messageIcon = MessageBoxIcon.Warning
                    showMessageBox = true
                },
                modifier = Modifier.defaultMinSize(minWidth = 56.dp),
            ) { Text("Warn") }
            Button(
                onClick = {
                    messageIcon = MessageBoxIcon.Critical
                    showMessageBox = true
                },
                modifier = Modifier.defaultMinSize(minWidth = 56.dp),
            ) { Text("Error") }
        }
        Text(lastResult, maxLines = 1)
    }

    if (showDialog) {
        var findText by remember { mutableStateOf("Win9x") }
        var matchCase by remember { mutableStateOf(false) }
        var wholeWord by remember { mutableStateOf(false) }
        var unfolded by remember { mutableStateOf(false) }
        var helpClicks by remember { mutableIntStateOf(0) }

        DialogBox(
            title = "Find",
            onDismissRequest = {
                lastResult = "Dialog: Cancelled"
                showDialog = false
            },
            buttonPlacement = DialogButtonPlacement.Trailing,
            onDefaultAction = {
                lastResult = "Find: \"$findText\""
                showDialog = false
            },
            onHelpRequested = { helpClicks++ },
            unfolded = unfolded,
            unfoldedContent = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Checkbox(
                        checked = matchCase,
                        onCheckChange = { matchCase = it },
                        label = { Text("Match case", mnemonic = 'c') },
                        mnemonic = 'c',
                    )
                    Checkbox(
                        checked = wholeWord,
                        onCheckChange = { wholeWord = it },
                        label = { Text("Match whole word only", mnemonic = 'w') },
                        mnemonic = 'w',
                    )
                }
            },
            buttons = {
                Button(
                    onClick = {
                        lastResult = "Find: \"$findText\""
                        showDialog = false
                    },
                    isDefault = true,
                    mnemonic = 'F',
                ) { Text("Find Next", mnemonic = 'F') }
                Button(
                    onClick = {
                        lastResult = "Dialog: Cancelled"
                        showDialog = false
                    },
                ) { Text("Cancel") }
                DialogUnfoldButton(
                    label = "Options",
                    unfolded = unfolded,
                    onToggle = { unfolded = it },
                    mnemonic = 'O',
                )
            },
        ) {
            val inputFocusRequester = remember { FocusRequester() }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Label(
                    text = "Find what:",
                    mnemonic = 'n',
                    targetFocusRequester = inputFocusRequester,
                )
                TextBox(
                    value = findText,
                    onValueChange = { findText = it },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(inputFocusRequester),
                )
                if (helpClicks > 0) {
                    Text("What's This? clicked ($helpClicks)")
                }
            }
        }
    }

    if (showMessageBox) {
        val (title, text, preset) = when (messageIcon) {
            MessageBoxIcon.Information -> Triple(
                "Information",
                "Operation completed successfully.",
                MessageBoxButtons.Ok,
            )

            MessageBoxIcon.Warning -> Triple(
                "Unsaved Changes",
                "Save changes to Document.txt before closing?",
                MessageBoxButtons.YesNoCancel,
            )

            MessageBoxIcon.Critical -> Triple(
                "Error",
                "Unable to write to drive A:. Check the disk and try again.",
                MessageBoxButtons.RetryCancel,
            )

            MessageBoxIcon.None -> Triple("Message", "Message box.", MessageBoxButtons.Ok)
        }

        MessageBox(
            title = title,
            message = text,
            icon = messageIcon,
            buttons = preset,
            onResult = { result ->
                lastResult = "Result: $result"
                showMessageBox = false
            },
        )
    }
}

@Composable
private fun PaletteWindowExample() {
    var showPalette by remember { mutableStateOf(false) }
    var alwaysOnTop by remember { mutableStateOf(true) }
    val colors = remember {
        listOf(
            "Black" to Color(0xFF000000),
            "Maroon" to Color(0xFF800000),
            "Green" to Color(0xFF008000),
            "Navy" to Color(0xFF000080),
            "Olive" to Color(0xFF808000),
            "Purple" to Color(0xFF800080),
            "Teal" to Color(0xFF008080),
            "White" to Color(0xFFFFFFFF),
        )
    }
    var selectedIndex by remember { mutableIntStateOf(3) }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Button(onClick = { showPalette = !showPalette }) {
            Text(if (showPalette) "Close Palette" else "Open Palette...")
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .background(colors[selectedIndex].second)
                    .sunkenBorder(),
            )
            Text("Color: ${colors[selectedIndex].first}", maxLines = 1)
        }
        Text(
            text = if (alwaysOnTop) "Always on Top: On" else "Always on Top: Off",
            maxLines = 1,
        )
    }

    if (showPalette) {
        PaletteWindow(
            title = "Colors",
            onCloseRequest = { showPalette = false },
            resizable = true,
            alwaysOnTop = alwaysOnTop,
            onAlwaysOnTopChange = { alwaysOnTop = it },
        ) {
            WellGroup(columns = 4) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    colors.chunked(4).forEachIndexed { rowIndex, rowColors ->
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            rowColors.forEachIndexed { colIndex, (_, color) ->
                                val index = rowIndex * 4 + colIndex
                                ColorWell(
                                    color = color,
                                    selected = selectedIndex == index,
                                    onClick = { selectedIndex = index },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PropertySheetExample() {
    var showSheet by remember { mutableStateOf(false) }
    var committedName by remember { mutableStateOf("Windows Standard") }
    var committedShowTooltips by remember { mutableStateOf(true) }
    var committedFontSize by remember { mutableIntStateOf(8) }
    var lastStatus by remember { mutableStateOf("Theme: Windows Standard") }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Button(onClick = { showSheet = true }) {
            Text("Properties...")
        }
        Text(lastStatus, maxLines = 1)
        Text(
            text = "Tooltips: ${if (committedShowTooltips) "On" else "Off"} (${committedFontSize}pt)",
            maxLines = 1,
        )
    }

    if (showSheet) {
        var draftName by remember { mutableStateOf(committedName) }
        var draftShowTooltips by remember { mutableStateOf(committedShowTooltips) }
        var draftFontSize by remember { mutableIntStateOf(committedFontSize) }
        val helpController = rememberContextHelpController()

        val hasChanges = draftName != committedName ||
            draftShowTooltips != committedShowTooltips ||
            draftFontSize != committedFontSize

        fun commitChanges() {
            committedName = draftName
            committedShowTooltips = draftShowTooltips
            committedFontSize = draftFontSize
            lastStatus = "Theme: $committedName"
        }

        val pages = listOf(
            PropertySheetPage(
                title = "General",
                mnemonic = 'G',
            ) {
                val nameFocus = remember { FocusRequester() }
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Label(
                        text = "Scheme name:",
                        mnemonic = 'n',
                        targetFocusRequester = nameFocus,
                    )
                    TextBox(
                        value = draftName,
                        onValueChange = { draftName = it },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(nameFocus)
                            .contextHelp("Specifies the name of the active Windows 9x color and typography scheme."),
                    )
                    Checkbox(
                        checked = draftShowTooltips,
                        onCheckChange = { draftShowTooltips = it },
                        mnemonic = 't',
                        modifier = Modifier.contextHelp("Shows pop-up tooltip descriptions when hovering over toolbar buttons."),
                        label = { Text("Show toolbar tooltips", mnemonic = 't') },
                    )
                    Text("Tip: Click ? or press Shift+F1, then click a control for help.")
                }
            },
            PropertySheetPage(
                title = "Appearance",
                mnemonic = 'p',
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Base UI font size (pt):")
                    SpinBox(
                        value = draftFontSize,
                        onValueChange = { draftFontSize = it },
                        range = 7..14,
                        modifier = Modifier.contextHelp("Sets the point size used for standard window labels, menus, and buttons."),
                    )
                    Text("Use Apply to save without closing, or Close with edits to confirm.")
                }
            },
        )

        PropertySheet(
            objectName = "Display",
            pages = pages,
            hasChanges = hasChanges,
            onApply = {
                commitChanges()
                lastStatus = "Applied: $committedName"
            },
            onOk = {
                commitChanges()
                showSheet = false
            },
            onCancel = {
                showSheet = false
            },
            contextHelpController = helpController,
        )
    }
}

@Composable
private fun WizardAndContextHelpExample() {
    var showWizard by remember { mutableStateOf(false) }
    var wizardStatus by remember { mutableStateOf("Wizard: Not run") }
    var sampleEnabled by remember { mutableStateOf(true) }
    val inlineHelpController = rememberContextHelpController()

    ContextHelpScope(
        controller = inlineHelpController,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Button(onClick = { showWizard = true }) {
                Text("Open Wizard...")
            }
            Text(wizardStatus, maxLines = 1)
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { inlineHelpController.toggleHelpMode() },
                    modifier = Modifier.defaultMinSize(minWidth = 24.dp),
                ) {
                    Text(if (inlineHelpController.isHelpModeActive) "? On" else "?")
                }
                Checkbox(
                    checked = sampleEnabled,
                    onCheckChange = { sampleEnabled = it },
                    modifier = Modifier.contextHelp(
                        "Right-click for \"What's This?\", press F1 while focused, or click ? then click here."
                    ),
                    label = { Text("Help Target") },
                )
            }
        }
    }

    if (showWizard) {
        var printerName by remember { mutableStateOf("HP LaserJet 4") }
        var selectedPort by remember { mutableIntStateOf(0) }
        var setAsDefault by remember { mutableStateOf(true) }
        val ports = listOf("LPT1: Printer Port", "COM1: Serial Port", "FILE: Creates a file on disk")

        val steps = listOf(
            WizardStep(
                title = "Welcome to the Add Printer Wizard",
                content = {
                    Text("This wizard helps you set up a new printer on your computer.")
                    Text("Click Next to continue, or Cancel to exit without making changes.")
                },
            ),
            WizardStep(
                title = "Printer Name and Port",
                canGoNext = printerName.isNotBlank(),
                content = {
                    val nameFocus = remember { FocusRequester() }
                    Label(
                        text = "Printer name:",
                        mnemonic = 'P',
                        targetFocusRequester = nameFocus,
                    )
                    TextBox(
                        value = printerName,
                        onValueChange = { printerName = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().focusRequester(nameFocus),
                    )
                    Text("Available ports:")
                    OptionButtonGroup {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ports.forEachIndexed { index, port ->
                                OptionButton(
                                    selected = selectedPort == index,
                                    onClick = { selectedPort = index },
                                    label = { Text(port) },
                                )
                            }
                        }
                    }
                },
            ),
            WizardStep(
                title = "Completing the Add Printer Wizard",
                content = {
                    Text("Ready to install \"$printerName\" on ${ports[selectedPort]}.")
                    Checkbox(
                        checked = setAsDefault,
                        onCheckChange = { setAsDefault = it },
                        label = { Text("Set as default printer") },
                    )
                    Text("Click Finish to complete setup.")
                },
            ),
        )

        Wizard(
            title = "Add Printer Wizard",
            steps = steps,
            onFinish = {
                wizardStatus = "Added: $printerName"
                showWizard = false
            },
            onCancel = {
                wizardStatus = "Wizard: Cancelled"
                showWizard = false
            },
        )
    }
}

@Composable
private fun MousePointersExample() {
    val pointers = Win9xTheme.pointerScheme
    val entries = listOf(
        "Normal" to pointers.arrow,
        "Help" to pointers.help,
        "Working" to pointers.appStarting,
        "Busy" to pointers.wait,
        "Crosshair" to pointers.crosshair,
        "Text" to pointers.text,
        "No" to pointers.no,
        "Vertical" to pointers.verticalResize,
        "Horizontal" to pointers.horizontalResize,
        "Diag \\" to pointers.northWestSouthEastResize,
        "Diag /" to pointers.northEastSouthWestResize,
        "Move" to pointers.move,
        "Up Arrow" to pointers.upArrow,
        "Hand" to pointers.hand,
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text("Hover tiles (switch via Pointers menu):")
        entries.chunked(2).forEach { rowEntries ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                rowEntries.forEach { (label, icon) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .sunkenBorder()
                            .background(Win9xTheme.colorScheme.window)
                            .win9xPointerHoverIcon(icon)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    ) {
                        Text(label)
                    }
                }
            }
        }
    }
}

@Composable
private fun HyperlinkExample() {
    var clicks by remember { mutableIntStateOf(0) }
    var visitedUpdate by remember { mutableStateOf(false) }
    var lastClicked by remember { mutableStateOf("None") }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Hyperlink(
            text = "Windows Update",
            visited = visitedUpdate,
            underline = HyperlinkUnderline.OnHover,
            onClick = {
                clicks++
                visitedUpdate = true
                lastClicked = "Windows Update"
            },
        )
        Hyperlink(
            text = "Online Help",
            mnemonic = 'H',
            underline = HyperlinkUnderline.Always,
            onClick = {
                clicks++
                lastClicked = "Online Help"
            },
        )
        Hyperlink(
            text = "Visited Link",
            visited = true,
            underline = HyperlinkUnderline.Always,
            onClick = {
                clicks++
                lastClicked = "Visited Link"
            },
        )
        Hyperlink(
            text = "Disabled Link",
            enabled = false,
            onClick = {},
        )
        Text("Clicks: $clicks ($lastClicked)", maxLines = 1)
    }
}

@Composable
private fun IpAddressInputExample() {
    var ip by remember { mutableStateOf(IpAddress(192, 168, 1, 1)) }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IpAddressInput(
            value = ip,
            onValueChange = { ip = it },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Button(
                onClick = { ip = IpAddress(127, 0, 0, 1) },
                modifier = Modifier.defaultMinSize(minWidth = 64.dp),
            ) { Text("Localhost") }
            Button(
                onClick = { ip = IpAddress.Blank },
                modifier = Modifier.defaultMinSize(minWidth = 52.dp),
            ) { Text("Clear") }
        }
        IpAddressInput(
            value = IpAddress(255, 255, 255, 0),
            onValueChange = {},
            enabled = false,
        )
        Text("IP: ${ip.toDotDecimalString()}", maxLines = 1)
    }
}

@Composable
private fun MonthCalendarExample() {
    val win98Launch = remember { Win9xDate(1998, 6, 25) }
    var selectedDate by remember { mutableStateOf(win98Launch) }
    val boldDates = remember {
        setOf(
            Win9xDate(1998, 6, 1),
            Win9xDate(1998, 6, 15),
            Win9xDate(1998, 6, 25),
        )
    }

    MonthCalendar(
        selectedDate = selectedDate,
        onDateSelect = { selectedDate = it },
        today = win98Launch,
        boldDates = boldDates,
    )
}

@Composable
private fun DateTimePickerExample() {
    val win98Launch = remember { Win9xDate(1998, 6, 25) }
    var dropDownDate by remember { mutableStateOf(win98Launch) }
    var upDownDate by remember { mutableStateOf(Win9xDate(1999, 12, 31)) }
    var dateChecked by remember { mutableStateOf(true) }
    var time by remember { mutableStateOf(Win9xTime(14, 30, 0)) }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DatePicker(
            date = dropDownDate,
            onDateChange = { dropDownDate = it },
            format = DatePickerFormat.Short,
            today = win98Launch,
            showWeekNumbers = true,
        )
        DatePicker(
            date = upDownDate,
            onDateChange = { upDownDate = it },
            format = DatePickerFormat.Iso,
            useUpDown = true,
            showCheckbox = true,
            checked = dateChecked,
            onCheckedChange = { dateChecked = it },
        )
        TimePicker(
            time = time,
            onTimeChange = { time = it },
            use24Hour = false,
            showSeconds = true,
        )
        Text(
            text = "${dropDownDate.formatIso()} ${time.format24Hour(showSeconds = false)}",
            maxLines = 1,
        )
    }
}

@Composable
internal fun rememberDemoMdiState(): Pair<MdiState, () -> Unit> {
    var nextDocId by remember { mutableIntStateOf(4) }
    val mdiState = rememberMdiState(
        initialChildren = listOf(
            MdiChildWindowState(
                id = 1,
                title = "Document 1",
                initialSize = DpSize(220.dp, 140.dp),
                initialPosition = DpOffset(12.dp, 12.dp),
            ),
            MdiChildWindowState(
                id = 2,
                title = "Document 2",
                initialSize = DpSize(220.dp, 140.dp),
                initialPosition = DpOffset(48.dp, 42.dp),
            ),
            MdiChildWindowState(
                id = 3,
                title = "Readme.txt",
                initialSize = DpSize(220.dp, 140.dp),
                initialPosition = DpOffset(84.dp, 72.dp),
            ),
        ),
    )
    val openNewDocument: () -> Unit = {
        val id = nextDocId++
        val offsetStep = ((id - 1) % 6) * 24
        mdiState.open(
            MdiChildWindowState(
                id = id,
                title = "Document $id",
                initialSize = DpSize(220.dp, 140.dp),
                initialPosition = DpOffset((12 + offsetStep).dp, (12 + offsetStep).dp),
            ),
        )
    }
    return mdiState to openNewDocument
}

@Composable
internal fun MdiDemoMenuBar(
    mdiState: MdiState,
    onNewDocument: () -> Unit,
    onCloseWorkspace: (() -> Unit)? = null,
) {
    val menuBarState = rememberMenuBarState()
    MenuBar(
        state = menuBarState,
        mdiState = mdiState,
    ) {
        menu(title = "File", mnemonic = 'F') { menuState ->
            MenuItemLabel(
                label = "New Document",
                mnemonic = 'N',
                shortcut = "Ctrl+N",
                selected = menuState.selectedItem == "mdi_new",
                modifier = Modifier.menuItem("mdi_new"),
                onClick = {
                    onNewDocument()
                    menuBarState.closeMenu()
                },
            )
            val activeId = mdiState.activeChildId
            MenuItemLabel(
                label = "Close Document",
                mnemonic = 'C',
                shortcut = "Ctrl+F4",
                enabled = activeId != null,
                selected = menuState.selectedItem == "mdi_close_doc",
                modifier = Modifier.menuItem("mdi_close_doc", enabled = activeId != null),
                onClick = {
                    if (activeId != null) mdiState.close(activeId)
                    menuBarState.closeMenu()
                },
            )
            if (onCloseWorkspace != null) {
                MenuItemDivider()
                MenuItemLabel(
                    label = "Exit",
                    mnemonic = 'x',
                    selected = menuState.selectedItem == "mdi_exit",
                    modifier = Modifier.menuItem("mdi_exit"),
                    onClick = {
                        menuBarState.closeMenu()
                        onCloseWorkspace()
                    },
                )
            }
        }
        menu(title = "Window", mnemonic = 'W') { menuState ->
            MdiWindowMenuItems(
                mdiState = mdiState,
                menuState = menuState,
                onDismiss = { menuBarState.closeMenu() },
            )
        }
    }
}

@Composable
internal fun MdiDemoContainer(
    mdiState: MdiState,
    modifier: Modifier = Modifier,
) {
    val notes = remember {
        mutableStateMapOf<Any, String>(
            1 to "Classic Windows 98 MDI child window.\nDrag title bars, resize edges, or maximize to merge into MenuBar.",
            2 to "Use Window menu to Cascade, Tile Horizontally, Tile Vertically, or Arrange Icons.",
            3 to "Shortcuts:\n- Ctrl+Tab / Ctrl+F6: Next window\n- Ctrl+F4: Close active window",
        )
    }

    MdiContainer(
        state = mdiState,
        modifier = modifier,
    ) { child ->
        val text = notes[child.id] ?: "Notes for ${child.title}"
        TextBox(
            value = text,
            onValueChange = { notes[child.id] = it },
            singleLine = false,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun MdiContainerExample(
    onOpenMdiWorkspace: (() -> Unit)? = null,
) {
    var showFallbackMdiWindow by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Button(
            onClick = {
                if (onOpenMdiWorkspace != null) {
                    onOpenMdiWorkspace()
                } else {
                    showFallbackMdiWindow = true
                }
            },
        ) {
            Text("Open MDI Workspace...")
        }
        Text("Cascade, tile, minimize &", maxLines = 1)
        Text("maximize child windows.", maxLines = 1)
    }

    if (showFallbackMdiWindow) {
        val (mdiState, onNewDocument) = rememberDemoMdiState()
        val maximizedTitle = mdiState.maximizedChild?.title
        Dialog(
            onDismissRequest = { showFallbackMdiWindow = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            MnemonicScope(modifier = Modifier.fillMaxSize(0.95f)) {
                Window(
                    title = if (maximizedTitle != null) "MDI Workspace - [$maximizedTitle]" else "MDI Workspace",
                    icon = { IcoImage(Res.ico.directory_open, null) },
                    modifier = Modifier.fillMaxSize(),
                    buttons = {
                        WindowTitleBarButtons(
                            onCloseClick = { showFallbackMdiWindow = false },
                            minimizable = false,
                            maximizable = false,
                        )
                    },
                    menuBar = {
                        MdiDemoMenuBar(
                            mdiState = mdiState,
                            onNewDocument = onNewDocument,
                            onCloseWorkspace = { showFallbackMdiWindow = false },
                        )
                    },
                    statusBar = {
                        segment(weight = 1f) {
                            Text(mdiState.activeChild?.title ?: "No active document")
                        }
                        segment {
                            Text("${mdiState.children.size} docs")
                        }
                    },
                ) {
                    MdiDemoContainer(
                        mdiState = mdiState,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskbarAndStartMenuExample(
    onOpenShellDemo: (() -> Unit)? = null,
) {
    var lastAction by remember { mutableStateOf("Click Start or launch demo") }
    var activeTaskId by remember { mutableStateOf<Any?>("demo_1") }
    var showFallbackShellDialog by remember { mutableStateOf(false) }

    val openShellDemo: () -> Unit = {
        if (onOpenShellDemo != null) {
            onOpenShellDemo()
        } else {
            showFallbackShellDialog = true
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Button(onClick = openShellDemo) {
                Text("Open Shell Demo...")
            }
            Text(lastAction, maxLines = 2)
        }

        Taskbar(
            items = listOf(
                TaskbarItem(
                    id = "demo_1",
                    title = "Notepad",
                    icon = {
                        Image(
                            painter = rememberVectorPainter(Win9xShellIcons.Notepad),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    isActive = activeTaskId == "demo_1",
                    isMinimized = activeTaskId != "demo_1",
                ),
            ),
            onTaskClick = { item ->
                activeTaskId = if (activeTaskId == item.id) null else item.id
                lastAction = if (activeTaskId == item.id) "Activated ${item.title}" else "Minimized ${item.title}"
            },
            showClock = false,
            startMenu = { state ->
                cascadeMenu("mini_programs") {
                    MenuItemLabel(
                        label = "Notepad",
                        leadingIcon = {
                            Image(
                                painter = rememberVectorPainter(Win9xShellIcons.Notepad),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        modifier = Modifier.menuItem("mini_notepad"),
                        selected = state.selectedItem == "mini_notepad",
                        onClick = {
                            activeTaskId = "demo_1"
                            lastAction = "Opened Notepad"
                        },
                    )
                    MenuItemLabel(
                        label = "Shell Demo...",
                        leadingIcon = {
                            Image(
                                painter = rememberVectorPainter(Win9xShellIcons.Window),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        modifier = Modifier.menuItem("mini_shell"),
                        selected = state.selectedItem == "mini_shell",
                        onClick = openShellDemo,
                    )
                }
                StartMenuCascadeItem(
                    label = "Programs",
                    mnemonic = 'P',
                    smallIcon = true,
                    icon = {
                        Image(
                            painter = rememberVectorPainter(Win9xShellIcons.Programs),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    modifier = Modifier.menuItem("mini_programs_item", cascadeMenuId = "mini_programs"),
                    selected = state.selectedItem == "mini_programs_item",
                )
                StartMenuItem(
                    label = "Help",
                    mnemonic = 'H',
                    smallIcon = true,
                    icon = {
                        Image(
                            painter = rememberVectorPainter(Win9xShellIcons.Help),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    modifier = Modifier.menuItem("mini_help"),
                    selected = state.selectedItem == "mini_help",
                    onClick = { lastAction = "Start -> Help" },
                )
                MenuItemDivider()
                StartMenuItem(
                    label = "Shut Down...",
                    mnemonic = 'u',
                    smallIcon = true,
                    icon = {
                        Image(
                            painter = rememberVectorPainter(Win9xShellIcons.ShutDown),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    modifier = Modifier.menuItem("mini_shutdown"),
                    selected = state.selectedItem == "mini_shutdown",
                    onClick = { lastAction = "Shut Down selected" },
                )
            },
        )
    }

    if (showFallbackShellDialog) {
        Dialog(
            onDismissRequest = { showFallbackShellDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            val shellWindowState = rememberDesktopWindowState(
                initialSize = DpSize(600.dp, 460.dp),
            )
            Box(modifier = Modifier.fillMaxSize()) {
                DesktopWindow(
                    title = "Windows 9x Shell Demo (Taskbar & Start Menu)",
                    state = shellWindowState,
                    isActive = true,
                    minimizable = false,
                    maximizable = false,
                    onCloseRequested = { showFallbackShellDialog = false },
                    icon = {
                        Image(
                            painter = rememberVectorPainter(Win9xShellIcons.WindowsFlag),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                ) {
                    ShellDemoContent(
                        onCloseRequested = { showFallbackShellDialog = false },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
fun ShellDemoContent(
    onCloseRequested: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val taskbarState = rememberTaskbarState()
    val windowOrder = remember { mutableStateListOf("notepad", "welcome") }
    var showNotepad by remember { mutableStateOf(true) }
    var showWelcome by remember { mutableStateOf(true) }
    var showShutDownConfirm by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    var shellStyleOverride by remember { mutableStateOf<Win9xShellStyle?>(null) }
    val resolvedShellStyle = shellStyleOverride ?: defaultWin9xShellStyle()
    val welcomeTitle = "Welcome to Windows ${resolvedShellStyle.defaultBannerVersion}"
    val notepadState = rememberDesktopWindowState(
        initialSize = DpSize(280.dp, 190.dp),
        initialPosition = DpOffset(24.dp, 24.dp),
    )
    val welcomeState = rememberDesktopWindowState(
        initialSize = DpSize(340.dp, 220.dp),
        initialPosition = DpOffset(96.dp, 64.dp),
    )
    var noteText by remember {
        mutableStateOf("Try clicking taskbar buttons, dragging the Quick Launch gripper or taskbar top edge, or pressing Start / Ctrl+Esc.")
    }

    fun bringToFront(id: String) {
        windowOrder.remove(id)
        windowOrder.add(id)
    }

    fun isOpen(id: String): Boolean = when (id) {
        "notepad" -> showNotepad
        "welcome" -> showWelcome
        else -> false
    }

    fun stateFor(id: String): DesktopWindowState? = when (id) {
        "notepad" -> notepadState
        "welcome" -> welcomeState
        else -> null
    }

    val topVisibleId = windowOrder.lastOrNull { id ->
        isOpen(id) && stateFor(id)?.isMinimized == false
    }

    val taskbarItems = buildList {
        if (showNotepad) {
            add(
                TaskbarItem(
                    id = "notepad",
                    title = "Untitled - Notepad",
                    icon = {
                        Image(
                            painter = rememberVectorPainter(Win9xShellIcons.Notepad),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    isActive = topVisibleId == "notepad",
                    isMinimized = notepadState.isMinimized,
                    isMaximized = notepadState.isMaximized,
                ),
            )
        }
        if (showWelcome) {
            add(
                TaskbarItem(
                    id = "welcome",
                    title = welcomeTitle,
                    icon = {
                        Image(
                            painter = rememberVectorPainter(Win9xShellIcons.WindowsFlag),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    isActive = topVisibleId == "welcome",
                    isMinimized = welcomeState.isMinimized,
                    isMaximized = welcomeState.isMaximized,
                ),
            )
        }
    }

    Column(
        modifier = modifier
            .win9xStartMenuShortcut { taskbarState.toggleStartMenu() },
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Win9xTheme.colorScheme.desktop),
        ) {
            windowOrder.forEach { id ->
                key(id) {
                    when (id) {
                        "notepad" -> if (showNotepad) {
                            DesktopWindow(
                                title = "Untitled - Notepad",
                                state = notepadState,
                                isActive = topVisibleId == "notepad",
                                onActivate = { bringToFront("notepad") },
                                onCloseRequested = { showNotepad = false },
                                icon = {
                                    Image(
                                        painter = rememberVectorPainter(Win9xShellIcons.Notepad),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            ) {
                                TextBox(
                                    value = noteText,
                                    onValueChange = { noteText = it },
                                    singleLine = false,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        "welcome" -> if (showWelcome) {
                            DesktopWindow(
                                title = welcomeTitle,
                                state = welcomeState,
                                isActive = topVisibleId == "welcome",
                                onActivate = { bringToFront("welcome") },
                                onCloseRequested = { showWelcome = false },
                                icon = {
                                    Image(
                                        painter = rememberVectorPainter(Win9xShellIcons.WindowsFlag),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text("Classic Windows 9x Taskbar & Start Menu preview.")
                                    Text("Drag the Quick Launch gripper or taskbar top edge to resize, right-click task buttons, or press Ctrl+Esc.")
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        OptionButton(
                                            label = { Text("Auto") },
                                            selected = shellStyleOverride == null,
                                            onClick = { shellStyleOverride = null },
                                        )
                                        OptionButton(
                                            label = { Text("Windows 95") },
                                            selected = shellStyleOverride == Win9xShellStyle.Windows95,
                                            onClick = { shellStyleOverride = Win9xShellStyle.Windows95 },
                                        )
                                        OptionButton(
                                            label = { Text("Windows 98") },
                                            selected = shellStyleOverride == Win9xShellStyle.Windows98,
                                            onClick = { shellStyleOverride = Win9xShellStyle.Windows98 },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showShutDownConfirm) {
                MessageBox(
                    title = "Shut Down Windows",
                    message = "Are you sure you want to close the Shell Demo?",
                    icon = MessageBoxIcon.Warning,
                    buttons = MessageBoxButtons.YesNo,
                    onResult = { result ->
                        showShutDownConfirm = false
                        if (result == MessageBoxResult.Yes) {
                            onCloseRequested()
                        }
                    },
                )
            }
        }

                    Taskbar(
                        state = taskbarState,
                        items = taskbarItems,
                        shellStyle = resolvedShellStyle,
                        onTaskRestore = { item ->
                            val id = item.id as String
                            val target = stateFor(id)
                            if (target != null) {
                                if (target.isMinimized) {
                                    target.isMinimized = false
                                } else if (target.isMaximized && item.isActive) {
                                    target.isMaximized = false
                                }
                                bringToFront(id)
                            }
                        },
                        onTaskMinimize = { item ->
                            stateFor(item.id as String)?.isMinimized = true
                        },
                        onTaskMaximize = { item ->
                            stateFor(item.id as String)?.let {
                                it.isMinimized = false
                                it.isMaximized = true
                            }
                            bringToFront(item.id as String)
                        },
                        onTaskClose = { item ->
                            when (item.id) {
                                "notepad" -> showNotepad = false
                                "welcome" -> showWelcome = false
                            }
                        },
                        quickLaunch = {
                            ToolbarButton(
                                onClick = {
                                    val anyVisible = (showNotepad && !notepadState.isMinimized) ||
                                        (showWelcome && !welcomeState.isMinimized)
                                    if (showNotepad) notepadState.isMinimized = anyVisible
                                    if (showWelcome) welcomeState.isMinimized = anyVisible
                                },
                                tooltip = "Show Desktop",
                            ) {
                                ToolbarIcon(Win9xShellIcons.ShowDesktop, contentDescription = "Show Desktop")
                            }
                            ToolbarButton(
                                onClick = {
                                    showNotepad = true
                                    notepadState.isMinimized = false
                                    bringToFront("notepad")
                                },
                                tooltip = "Notepad",
                            ) {
                                ToolbarIcon(Win9xShellIcons.Notepad, contentDescription = "Notepad")
                            }
                        },
                        trayIcons = {
                            TooltipBox(tooltip = if (muted) "Volume (Muted)" else "Volume") {
                                Image(
                                    painter = rememberVectorPainter(
                                        if (muted) Win9xShellIcons.VolumeMuted else Win9xShellIcons.Volume,
                                    ),
                                    contentDescription = if (muted) "Volume Muted" else "Volume",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { muted = !muted },
                                )
                            }
                        },
                        startMenu = { state ->
                            cascadeMenu("shell_programs") {
                                MenuItemLabel(
                                    label = "Notepad",
                                    mnemonic = 'N',
                                    leadingIcon = {
                                        Image(
                                            painter = rememberVectorPainter(Win9xShellIcons.Notepad),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier.menuItem("shell_notepad"),
                                    selected = state.selectedItem == "shell_notepad",
                                    onClick = {
                                        showNotepad = true
                                        notepadState.isMinimized = false
                                        bringToFront("notepad")
                                    },
                                )
                                MenuItemLabel(
                                    label = welcomeTitle,
                                    mnemonic = 'W',
                                    leadingIcon = {
                                        Image(
                                            painter = rememberVectorPainter(Win9xShellIcons.WindowsFlag),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier.menuItem("shell_welcome"),
                                    selected = state.selectedItem == "shell_welcome",
                                    onClick = {
                                        showWelcome = true
                                        welcomeState.isMinimized = false
                                        bringToFront("welcome")
                                    },
                                )
                            }
                            cascadeMenu("shell_settings") {
                                val styleOptions = listOf(
                                    "Auto (Follow Scheme)" to null,
                                    "Windows 95" to Win9xShellStyle.Windows95,
                                    "Windows 98" to Win9xShellStyle.Windows98,
                                )
                                styleOptions.forEachIndexed { index, (label, style) ->
                                    val key = "shell_style_$index"
                                    MenuItemOptionButton(
                                        label = label,
                                        modifier = Modifier.menuItem(key),
                                        selected = state.selectedItem == key,
                                        checked = shellStyleOverride == style,
                                        onCheckChanged = { if (it) shellStyleOverride = style },
                                    )
                                }
                            }
                            StartMenuCascadeItem(
                                label = "Programs",
                                mnemonic = 'P',
                                icon = {
                                    Image(
                                        painter = rememberVectorPainter(Win9xShellIcons.Programs),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                modifier = Modifier.menuItem("shell_programs_item", cascadeMenuId = "shell_programs"),
                                selected = state.selectedItem == "shell_programs_item",
                            )
                            StartMenuCascadeItem(
                                label = "Shell Style",
                                mnemonic = 'S',
                                icon = {
                                    Image(
                                        painter = rememberVectorPainter(Win9xShellIcons.Settings),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                modifier = Modifier.menuItem("shell_settings_item", cascadeMenuId = "shell_settings"),
                                selected = state.selectedItem == "shell_settings_item",
                            )
                            StartMenuItem(
                                label = "Help",
                                mnemonic = 'H',
                                icon = {
                                    Image(
                                        painter = rememberVectorPainter(Win9xShellIcons.Help),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                modifier = Modifier.menuItem("shell_help"),
                                selected = state.selectedItem == "shell_help",
                                onClick = {
                                    showWelcome = true
                                    welcomeState.isMinimized = false
                                    bringToFront("welcome")
                                },
                            )
                            MenuItemDivider()
                            StartMenuItem(
                                label = "Shut Down...",
                                mnemonic = 'u',
                                icon = {
                                    Image(
                                        painter = rememberVectorPainter(Win9xShellIcons.ShutDown),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                modifier = Modifier.menuItem("shell_shutdown"),
                                selected = state.selectedItem == "shell_shutdown",
                                onClick = { showShutDownConfirm = true },
                            )
                        },
                        taskbarContextMenu = { state, _ ->
                            MenuItemLabel(
                                label = "Minimize All Windows",
                                mnemonic = 'M',
                                modifier = Modifier.menuItem("shell_min_all"),
                                selected = state.selectedItem == "shell_min_all",
                                onClick = {
                                    if (showNotepad) notepadState.isMinimized = true
                                    if (showWelcome) welcomeState.isMinimized = true
                                },
                            )
                            MenuItemLabel(
                                label = "Restore All Windows",
                                mnemonic = 'R',
                                modifier = Modifier.menuItem("shell_restore_all"),
                                selected = state.selectedItem == "shell_restore_all",
                                onClick = {
                                    if (showNotepad) notepadState.isMinimized = false
                                    if (showWelcome) welcomeState.isMinimized = false
                                },
                            )
                        },
                    )
    }
}




