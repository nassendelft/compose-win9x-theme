# Win9x Theme for Jetpack Compose UI

This is a Win9x Theme library for Jetpack Compose UI. This is a unique, self-contained theme designed specifically for
Jetpack Compose UI. Unlike standard Material Design themes, this project offers a complete set of custom components, all
built directly from Jetpack Compose primitives.

## Key Features

- Standalone Components: Each component is designed independently, without relying on the Material Design theme. This
  gives you extensive customization options.
- Multiplatform Compatibility: The theme supports JVM, Android, and JSWasm targets, making it versatile for various
  platforms. While the primary focus is currently on the JVM target, iOS compatibility is planned for the future.
- Development Stage: This project is currently in a pre-release stage. This means you might encounter breaking changes
  before we reach version 1.0.0. We encourage early adopters to experiment with it and provide valuable feedback.

## Live demo

You can see the `win9x-theme` library in action by visiting our live JSWasm demo at http://win9x-compose.ncaj.nl/.
Please note that this JSWasm demo is experimental and doesn't fully represent all the capabilities of the JVM target.

## Screenshots

<table>
  <tr>
    <td >JS Wasm</td>
    <td >JVM</td>
  </tr>
  <tr>
    <td ><img src="screenshots/components_overview_jswasm.png" alt="win9x theme components for jsWasm" width="400"/></td>
    <td ><img src="screenshots/components_overview_jvm.png" alt="win9x theme components for jvm" width="400"/></td>
  </tr>
  <tr>
    <td >Android</td>
  </tr>
  <tr>
    <td ><img src="screenshots/components_overview_android.png" alt="win9x theme components for android" width="200"/></td>
  </tr>
</table>

## Getting Started

Integration into a Jetpack Compose project is straightforward:

### Step 1: Adding the Repository

This library is published to both GitHub Packages and Maven Central.

#### Using GitHub packages

Make sure you
configure [authentication properly](https://docs.github.com/en/packages/working-with-a-github-packages-registry/working-with-the-gradle-registry#authenticating-to-github-packages).

```kotlin
repositories {
    maven(url = "https://maven.pkg.github.com/nassendelft/compose-win9x-theme")
}
```

#### Using Maven Central packages

```kotlin
repositories {
    mavenCentral()
}
```

### Step 2: Adding the Dependency

Add the `win9x-theme` dependency to your project's `build.gradle.kts` file:

```kotlin
dependencies {
    implementation("nl.ncaj.theme.win9x:win9x-theme:VERSION")
}
```

### Step 3: Sync Project

After adding the repository and dependency, sync your project with the Gradle files. This will
download the library and make it available for use in your project.

### Step 4: Importing and Using the Library

Now, you can import and use the `win9x-theme` library in your Kotlin code:

```kotlin
fun main() = application {
    Win9xTheme {
        Window(
            title = "Win9x theme for Jetpack Compose",
            onCloseRequested = ::exitApplication,
        ) {
            // your content
        }
    }
}
```

## Available components

### Button

The `Button` control represents a clickable command button with optional default emphasis (`isDefault`), mnemonics, and automatic unavailable styling for child content.

```kotlin
Button(onClick = { /* Handle click */ }, isDefault = true) {
    Text("OK")
}
```

### Option Set Button

An `OptionSetButton` is a toggle command button that represents an option or mode (on, off, or mixed value via `OptionSetState`), remaining pressed with a checkered face while set.

```kotlin
var set by remember { mutableStateOf(false) }
OptionSetButton(set = set, onSetChanged = { set = it }) {
    Text(if (set) "Set" else "Not set")
}
```

### MenuBar & Menu Button

`MenuBar` provides per-title drop-down menus with `Alt` keyboard activation, mnemonics, shortcuts, and cascading submenus. `MenuButton` attaches a pop-up menu directly to a command button.

```kotlin
private data object MenuId1

MenuButton(label = { Text("Menu") }) { state ->
    val selected = state.selectedItem
    MenuItemLabel(
        label = "Command",
        isDefault = true,
        shortcut = "Ctrl+D",
        mnemonic = 'C',
        modifier = Modifier.menuItem(key = 0),
        selected = selected == 0,
        onClick = {},
    )
    MenuItemDivider()
    MenuItemCascade(
        label = "Sub menu",
        modifier = Modifier.menuItem(key = 1, cascadeMenuId = MenuId1),
        selected = state.visibleMenus.contains(MenuId1) || selected == 1,
    )
    cascadeMenu(MenuId1) {
        MenuItemLabel(
            label = "Sub command",
            modifier = Modifier.menuItem(key = 2),
            selected = selected == 2,
            onClick = {},
        )
    }
}
```

### Option Button

An `OptionButton` represents a mutually exclusive choice inside an `OptionButtonGroup` with arrow-key navigation.

```kotlin
var selectedOption by remember { mutableIntStateOf(0) }
OptionButtonGroup {
    Column {
        OptionButton(selected = selectedOption == 0, onClick = { selectedOption = 0 }) {
            Text("Option 1")
        }
        OptionButton(selected = selectedOption == 1, onClick = { selectedOption = 1 }) {
            Text("Option 2")
        }
    }
}
```

### CheckBox

A `Checkbox` supports two-state (`Boolean`), tri-state (`CheckboxState.Off`, `On`, `Mixed`), and flat nested styles.

```kotlin
var checked by remember { mutableStateOf(true) }
Checkbox(checked = checked, onCheckChange = { checked = it }) {
    Text("Default")
}
```

### Label & TextBox

`Label` renders static text with an optional underlined access key that forwards `Alt+<key>` focus to a linked `FocusRequester`. `TextBox` supports single-line, multiline with scrollbars, read-only, disabled, and standard right-click edit menus.

```kotlin
val fieldFocus = remember { FocusRequester() }
var text by remember { mutableStateOf("Administrator") }
Label(text = "User name:", mnemonic = 'U', targetFocusRequester = fieldFocus)
TextBox(
    value = text,
    onValueChange = { text = it },
    singleLine = true,
    modifier = Modifier.focusRequester(fieldFocus),
)
```

### Slider

A `Slider` lets users pick stepped values along a horizontal or vertical track with configurable tick placements and keyboard navigation.

```kotlin
var step by remember { mutableIntStateOf(1) }
Slider(step = step, steps = 5, onStep = { step = it })
```

### ListBox

A `ListBox` supports single, extended (`Shift`/`Ctrl`), and multiple-selection (flat checkboxes) modes with keyboard navigation and type-ahead search.

```kotlin
val items = listOf("Apple", "Banana", "Cherry")
val state = rememberListBoxState(itemCount = items.size)
ListBox(
    state = state,
    itemLabel = { items[it] },
) { index ->
    Text(
        modifier = Modifier
            .listBoxItem(label = items[index])
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        text = items[index],
        selected = state.isSelected(index),
    )
}
```

### Scrollbar & ScrollableHost

`ScrollableHost` pairs horizontal and/or vertical Windows 9x scrollbars with press-and-hold auto-repeat, shaft page-scrolling, thumb drag snap-back, and automatic disabled arrows when content fits.

```kotlin
val scrollState = rememberScrollState()
ScrollableHost(
    verticalScrollbarAdapter = rememberScrollbarAdapter(scrollState),
    modifier = Modifier.size(160.dp, 80.dp).sunkenBorder(),
) {
    Text(
        text = (1..15).joinToString("\n") { "Line $it" },
        modifier = Modifier.verticalScroll(scrollState).padding(4.dp),
    )
}
```

### SpinBox

A `SpinBox` increments and decrements numeric or custom values with `Up`/`Down` keys, auto-repeat spin buttons, and optional wrap-around.

```kotlin
var value by remember { mutableIntStateOf(1) }
SpinBox(value = value, onValueChange = { value = it }, range = 1..12, wrapAround = true)
```

### TreeView

A `TreeView` displays hierarchical items with hoisted `TreeViewState`, expand/collapse buttons, relationship lines, and keyboard navigation.

```kotlin
val treeState = rememberTreeViewState(initialSelectedKey = "Root")
TreeView(state = treeState, collapsable = true, showRelationship = true) {
    item(key = "Root", label = "Root", children = {
        item(key = "Child", label = "Child") { TreeViewItem(label = "Child") }
    }) {
        TreeViewItem(label = "Root")
    }
}
```

### ListView & DetailsListView

`ListView` supports `LargeIcon`, `SmallIcon`, `List`, and `Report` (`DetailsListView`) modes with persistent selection, marquee selection, inline renaming, sortable/resizable columns, and context menus.

### Tabs

`TabHost` organizes content into single-row or wrapped multi-row tabs with `Ctrl+Tab`, arrow keys, mnemonics, disabled tabs, and hover tooltips.

```kotlin
var selectedTabIndex by remember { mutableIntStateOf(0) }
val titles = listOf("General", "Display", "Advanced")
TabHost(
    selectedTabIndex = selectedTabIndex,
    onTabSelected = { selectedTabIndex = it },
    tabCount = titles.size,
    tabs = { index -> Text(titles[index]) },
    content = { Text("Selected: ${titles[selectedTabIndex]}") },
)
```

### Progress Indicator & StatusBar

`ProgressIndicator` renders discrete segmented progress blocks. `StatusBar` supports multi-pane segments, temporary single-pane status messages, and an optional trailing `SizeGrip`.

```kotlin
ProgressIndicator(progress = 0.5f)
```

### DropDownListBox, ComboBox & DropDownComboBox

- `DropDownListBox`: Closed value field with scrollable pop-up list, keyboard navigation, and type-ahead matching.
- `ComboBox`: Editable text field paired with an always-visible scrollable list box with prefix matching.
- `DropDownComboBox`: Editable text field paired with an expandable pop-up list.

```kotlin
val items = listOf("Courier New", "MS Sans Serif", "Tahoma")
var selected by remember { mutableIntStateOf(1) }
DropDownListBox(
    items = items,
    selectedIndex = selected,
    onItemSelected = { selected = it },
)
```

### Toolbar, Tooltip, Well, ShortcutKeyInput & SplitPane

- `Toolbar`, `ToolbarButton`, `ToolbarToggleButton`, `ToolbarExclusiveGroup`, `ToolbarDivider`, and `Win9xToolbarIcons`: Small (`24x22`) and large (`32x30`) toolbar buttons with tooltips and status descriptions.
- `TooltipBox` & `TooltipGroup`: Classic yellow pop-up tooltips with hover delay and instant neighbor handoff.
- `Well`, `ColorWell`, & `WellGroup`: Selectable swatch grids with arrow-key navigation.
- `ShortcutKeyInput`: Hot-key capture field formatting `Ctrl+Shift+Key` / function key combinations.
- `SplitPane`: Draggable horizontal or vertical split container with ghost split bar, `Esc` cancel, and double-click unsplit.

### Secondary Windows & Contextual Help

All secondary windows share a unified `commonMain` API that opens as real draggable, shadowless OS dialogs on desktop JVM and draggable overlays on Android and WasmJS:

- `DialogBox` & `DialogUnfoldButton`: Modal secondary window with `Enter`/`Esc` routing, trailing or bottom buttons, and progressive disclosure (`Options >>` / `<<`).
- `MessageBox`: Standard `Information`, `Warning`, and `Critical` icons with `Ok`, `OkCancel`, `YesNo`, `YesNoCancel`, `RetryCancel`, and `AbortRetryIgnore` presets.
- `PaletteWindow`: Modeless compact floating tool window with optional resizing and an `Always on Top` title-bar menu toggle.
- `PropertySheet`: Tabbed `"<Object> Properties"` dialog with outer `OK`, `Cancel`, dirty-gated `Apply`, and unsaved-changes confirmation on close.
- `Wizard`: Multi-step guided dialog with left graphic pane, etched divider, `< Back`, `Next >`/`Finish`, and `Cancel`.
- `ContextHelpPopup`, `ContextHelpScope`, & `Modifier.contextHelp`: `"What's This?"` contextual help via `?` title button, `Shift+F1`, `F1`, and right-click menus.

For more detailed examples of every control, run the `components-overview` sample application.

## Contributions

Contributions are welcomed! To share ideas, report bugs, or propose
enhancements, simply open an issue or contribute via a pull request.

## Licensing

The project is governed by the [GPLv3 License](LICENSE).
