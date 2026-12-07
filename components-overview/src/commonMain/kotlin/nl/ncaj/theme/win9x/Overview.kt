package nl.ncaj.theme.win9x

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.ncaj.compose.resource.ico.IcoImage
import nl.ncaj.compose.resource.ico.IcoResource
import nl.ncaj.theme.win9x.components_overview.generated.resources.Res
import nl.ncaj.theme.win9x.components_overview.generated.resources.ico
import nl.ncaj.theme.win9x.controls.*
import org.jetbrains.compose.resources.ExperimentalResourceApi

@Composable
fun Overview(
    modifier: Modifier = Modifier,
    itemsPerRow: Int = 3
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
    ).chunked(itemsPerRow)

    ScrollableHost(
        modifier = modifier.sunkenBorder(),
        verticalScrollbarAdapter = verticalScrollbarAdapter,
    ) {
        LazyColumn(
            state = state,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            exampleItems.forEach { items ->
                item { Row { items.forEach { item -> item() } } }
            }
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

    fun TreeViewScope.labelItem(
        label: String,
        enabled: Boolean = true,
        children: (TreeViewScope.() -> Unit)? = null
    ) = item(label, children) {
        val interactionSource = remember { MutableInteractionSource() }
        TreeViewItem(
            label = label,
            enabled = enabled,
            interactionSource = interactionSource,
            leadingIcon = {
                IcoImage(
                    resource = Res.ico.directory_open,
                    contentDescription = null,
                    modifier = Modifier.focusable(interactionSource = interactionSource),
                    colorFilter = Win9xOverlayColorFilter(interactionSource)
                )
            },
            onClick = { },
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TreeView(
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
            modifier = Modifier.padding(top = 4.dp)
        ) {
            Checkbox(
                checked = collapsable,
                onCheckChange = { collapsable = it },
                label = { Text("Collapsable") }
            )
            Spacer(Modifier.width(4.dp))
            Checkbox(
                checked = showRelationship,
                onCheckChange = { showRelationship = it },
                label = { Text("Relationship") }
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

enum class ListViewState { LargeIcon, SmallIcon, List, Details }
class ListViewItem(val label: String, val description: String, val data: String, val icon: IcoResource)

val listViewItems = (0 until 20)
    .map { ListViewItem("Item $it", "Description", "data", Res.ico.directory_open) }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListViewExample() {
    var selectedViewState by remember { mutableStateOf(ListViewState.LargeIcon) }

    Column {
        when (selectedViewState) {
            ListViewState.LargeIcon -> VerticalListView(
                modifier = Modifier.weight(1f)
            ) {
                listViewItems.forEach {
                    val interactionSource = remember { MutableInteractionSource() }
                    LargeIconListItem(
                        label = it.label,
                        interactionSource = interactionSource,
                        icon = {
                            IcoImage(
                                resource = it.icon,
                                contentDescription = null,
                                modifier = Modifier.focusable(interactionSource = interactionSource),
                                colorFilter = Win9xOverlayColorFilter(interactionSource)
                            )
                        },
                    )
                }
            }

            ListViewState.SmallIcon -> VerticalListView(
                modifier = Modifier.weight(1f)
            ) {
                listViewItems.forEach {
                    val interactionSource = remember { MutableInteractionSource() }
                    SmallIconListItem(
                        label = it.label,
                        interactionSource = interactionSource,
                        icon = {
                            IcoImage(
                                resource = it.icon,
                                contentDescription = null,
                                modifier = Modifier.focusable(interactionSource = interactionSource),
                                colorFilter = Win9xOverlayColorFilter(interactionSource)
                            )
                        },
                    )
                }
            }

            ListViewState.List -> HorizontalListView(
                modifier = Modifier.weight(1f)
            ) {
                listViewItems.forEach {
                    val interactionSource = remember { MutableInteractionSource() }
                    SmallIconListItem(
                        label = it.label,
                        interactionSource = interactionSource,
                        icon = {
                            IcoImage(
                                resource = it.icon,
                                contentDescription = null,
                                modifier = Modifier.focusable(interactionSource = interactionSource),
                                colorFilter = Win9xOverlayColorFilter(interactionSource)
                            )
                        },
                    )
                }
            }

            ListViewState.Details -> DetailsListView(
                columns = 3,
                modifier = Modifier.weight(1f)
            ) {
                headingRow { column ->
                    val label = when (column) {
                        0 -> "Title"
                        1 -> "Description"
                        2 -> "Data"
                        else -> error("Column label not found")
                    }
                    ColumnHeading(
                        label = label,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                listViewItems.forEach {
                    itemRow { column ->
                        val interactionSource = remember { MutableInteractionSource() }
                        when (column) {
                            0 -> DetailsViewListItem(
                                label = it.label,
                                interactionSource = interactionSource,
                                icon = {
                                    IcoImage(
                                        resource = it.icon,
                                        contentDescription = null,
                                        modifier = Modifier.focusable(interactionSource = interactionSource),
                                        colorFilter = Win9xOverlayColorFilter(interactionSource)
                                    )
                                },
                                selectable = true,
                            )

                            1 -> DetailsViewListItem(label = it.description)
                            2 -> DetailsViewListItem(label = it.data)
                            else -> error("Column data not found")
                        }
                    }
                }
            }
        }
        OptionButtonGroup(modifier = Modifier.padding(top = 4.dp)) {
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ListViewState.entries.forEachIndexed { index, viewState ->
                    OptionButton(
                        selected = viewState == selectedViewState,
                        onClick = { selectedViewState = viewState },
                        label = { Text(viewState.name) },
                        modifier = if (index == ListViewState.entries.size - 1) Modifier
                        else Modifier.padding(end = 4.dp)
                    )
                }
            }
        }
    }
}
