# Win9x Theme for Jetpack Compose

A self-contained Windows 95 / 98 theme and component library for **Compose Multiplatform**, built directly on Jetpack Compose primitives without relying on Material Design. Controls, layout metrics, keyboard navigation, and window behaviors follow the classic Windows 9x Human Interface Guidelines (HIG).

## Contents

- [Key Features](#key-features)
- [Live Demo & Screenshots](#live-demo--screenshots)
- [Project Modules](#project-modules)
- [Getting Started](#getting-started)
- [Theming & Foundations](#theming--foundations)
- [Available Components](#available-components)
  - [Windows & Chrome](#windows--chrome)
  - [Buttons & Choices](#buttons--choices)
  - [Text & Input](#text--input)
  - [Menus & Toolbars](#menus--toolbars)
  - [Lists, Combos & Data Views](#lists-combos--data-views)
  - [Containers, Navigation & Feedback](#containers-navigation--feedback)
  - [Secondary Windows & Contextual Help](#secondary-windows--contextual-help)
- [ICO Resource Support](#ico-resource-support)
- [Running the Sample App & Tests](#running-the-sample-app--tests)
- [Contributions](#contributions)
- [Licensing](#licensing)

## Key Features

- **Standalone Components**: Built directly on Compose Foundation/UI primitives with no Material Design dependency.
- **Multiplatform Targets**: Supports **JVM (Desktop)**, **Android** (`minSdk = 26`), and **WasmJS (Browser)**. Desktop JVM is the primary target with full OS window and popup integration.
- **Authentic Windows 9x HIG Behavior**:
  - Bundled `MS Sans Serif` (regular and bold) typography, all 28 documented Windows 95/98 `GetSysColor` system color tokens (`ColorScheme`), and classic built-in palettes (`Win9xColorSchemes`).
  - Dialog Base Unit (DLU) sizing constants (`Win9xMetrics`) and pixel-crisp 1dp/2dp 3D beveled borders.
  - Classic pointer and keyboard semantics: drag-off press cancellation (`win9xClickable`), press-and-hold auto-repeat (`win9xAutoRepeatPress`), focus dashes, `Alt+<key>` mnemonics, and right-click / `Shift+F10` / `Menu` context menus.
  - Automatic disabled/engraved styling propagation via `LocalContentEnabled`.
- **Native Desktop Integration (JVM)**: Undecorated OS windows with custom title bar, system menu (`Alt+Space`), ghost move/resize drag outlines, shadowless native OS popups/dialogs that extend freely outside the parent window, and platform resize/help cursors.
- **Classic `.ico` Asset Support**: Companion `ico-resource` library and `ico-resource-plugin` Gradle plugin for loading paletted multi-size `.ico` files with type-safe resource accessors.
- **Pre-release Notice**: Prior to version `1.0.0`, APIs may evolve with breaking changes.

## Live Demo & Screenshots

Try the live WasmJS demo at [https://win9x-compose.ncaj.nl/](https://win9x-compose.ncaj.nl/).  
*(Note: the WasmJS target renders secondary windows and popups as in-viewport overlays rather than native OS windows as on desktop JVM.)*

| WasmJS | JVM (Desktop) | Android |
| :---: | :---: | :---: |
| ![win9x theme components for WasmJS](screenshots/components_overview_jswasm.png) | ![win9x theme components for JVM](screenshots/components_overview_jvm.png) | ![win9x theme components for Android](screenshots/components_overview_android.png) |

## Project Modules

| Module | Artifact / Plugin ID | Description |
| --- | --- | --- |
| `:win9x-theme` | `nl.ncaj.theme.win9x:win9x-theme` | Core theme, foundations, windows, controls, secondary windows, contextual help, and built-in vector icons. |
| `:ico-resource` | `nl.ncaj.theme.win9x:ico-resource` | Multiplatform `.ico` reader (`IcoReader`) and Compose renderers (`IcoImage`, `painterResource`, `icoBitmapResource`). |
| `:ico-resource-plugin` | `nl.ncaj.resource.ico` | Gradle plugin that generates type-safe `Res.ico.<name>` accessors for `.ico` files in `composeResources/files/`. |
| `:components-overview` | *(sample app)* | Multiplatform showcase app covering every control and window type across JVM, Android, and WasmJS. |

## Getting Started

### Step 1: Add a Repository

The library is published to both **Maven Central** and **GitHub Packages**.

#### Maven Central

```kotlin
repositories {
    mavenCentral()
}
```

#### GitHub Packages

Configure [GitHub Packages authentication](https://docs.github.com/en/packages/working-with-a-github-packages-registry/working-with-the-gradle-registry#authenticating-to-github-packages), then add:

```kotlin
repositories {
    maven(url = "https://maven.pkg.github.com/nassendelft/compose-win9x-theme")
}
```

### Step 2: Add the Dependency

```kotlin
dependencies {
    implementation("nl.ncaj.theme.win9x:win9x-theme:VERSION")
}
```

### Step 3: Wrap Your App in `Win9xTheme`

On **JVM Desktop**:

```kotlin
import androidx.compose.ui.window.application
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.controls.Text
import nl.ncaj.theme.win9x.controls.Window

fun main() = application {
    Win9xTheme {
        Window(
            title = "Win9x Theme for Jetpack Compose",
            onCloseRequested = ::exitApplication,
            statusBar = {
                segment(weight = 1f) { Text("Ready") }
            },
        ) {
            // Your window content
        }
    }
}
```

On **Android** or **WasmJS**, use the common `Window` composable inside `Win9xTheme`:

```kotlin
Win9xTheme {
    Window(
        title = "Win9x Theme",
        statusBar = {
            segment(weight = 1f) { Text("Ready") }
        },
    ) {
        // Your content
    }
}
```

## Theming & Foundations

### `Win9xTheme`, `ColorScheme`, and `Typography`

`Win9xTheme(colorScheme, typography)` provides theme tokens accessible via `Win9xTheme.colorScheme` and `Win9xTheme.typography`, as well as border width metrics (`singleBorderWidthDp` = `1.dp`, `borderWidthDp` = `2.dp`).

- **`ColorScheme`** exposes all 28 documented Windows 95/98 `GetSysColor` (`winuser.h`) system color tokens (all customizable via constructor or `.copy(...)`):  
  `scrollbar`, `desktop`, `activeCaption`, `inactiveCaption`, `menu`, `window`, `windowFrame`, `menuText`, `windowText`, `captionText`, `activeBorder`, `inactiveBorder`, `appWorkspace`, `highlight`, `highlightText`, `buttonFace`, `buttonShadow`, `grayText`, `buttonText`, `inactiveCaptionText`, `buttonHighlight`, `buttonDarkShadow`, `buttonLight`, `infoText`, `infoBackground`, `hotLight`, `gradientActiveCaption`, and `gradientInactiveCaption`.
- **`Win9xColorSchemes`** provides ready-to-use classic Windows 9x palettes: `windowsStandard()` (Windows 95 solid title bars), `windows98()` (Windows 98 gradient title bars), `desert()`, `rainyDay()`, `highContrastBlack()`, `highContrastWhite()`, and `highContrast1()`.
- **`Typography`** configures `default`, `disabled`, `caption`, and `focused` text styles using the bundled `MS Sans Serif` regular and bold fonts.
- **`LocalContentEnabled`** propagates enabled/disabled state down the composition tree so child `Text` and controls automatically render in the engraved unavailable style when a parent container is disabled.

### `Win9xMetrics`

Standard Windows 9x sizing constants and Dialog Base Unit (DLU) helpers (`1` horizontal DLU = `1.5.dp`, `1` vertical DLU = `1.625.dp`):

- `horizontalDialogBaseUnits(units)` / `verticalDialogBaseUnits(units)`
- `controlHeight` (`23.dp`), `buttonMinWidth` (`75.dp`), `buttonMinHeight` (`23.dp`)
- `smallToolbarButtonWidth`/`Height` (`24.dp` × `22.dp`), `largeToolbarButtonWidth`/`Height` (`32.dp` × `30.dp`)
- `controlSpacing` (`6.dp`), `dialogMargin` (`11.dp`), `secondaryWindowMaxWidth` (`415.dp`), `secondaryWindowMaxHeight` (`452.dp`)
- `focusButtonInset` (`4.dp`), `focusLabelClearance` (`1.dp`)

### Borders, Visuals, and Interaction Modifiers

- **Borders**: `Modifier.windowBorder()`, `Modifier.groupingBorder()`, `Modifier.sunkenBorder()`, `Modifier.readOnlyBorder()`, `Modifier.defaultButtonBorder()`, `Modifier.flatControlBorder()`, `Modifier.popupBorder()`, `Modifier.statusBarBorder()`, and custom `Modifier.win9xBorder(Win9xBorder)`.
- **Backgrounds & Tints**: `Modifier.checkeredBackground(color1, color2, sizeBlock)`, `Modifier.selectionBackground(enabled)`, and `Win9xOverlayColorFilter(selected)` for classic 50% selection-tinted icons.
- **Focus & Press Indications**: `Modifier.focusDashIndication(...)`, `Modifier.focusSelectionIndication(...)`, and `Modifier.pressColorIndication(...)`.
- **Interactions**:
  - `Modifier.win9xClickable(...)`: Dragging off a pressed button cancels the pressed look without cancelling the gesture; dragging back restores it; releasing outside cancels activation. Supports `Space`/`Enter` and double-click detection.
  - `Modifier.win9xAutoRepeatPress(...)`: Press-and-hold auto-repeat used by scrollbar and spin-box buttons.
- **Mnemonics**: `MnemonicScope`, `RegisterMnemonic`, `LocalMnemonicRegistry`, and `formatMnemonicText(text, mnemonic)` for scoped `Alt+<key>` access-key registration and underlined character formatting.
- **Context Menus**: `Modifier.win9xContextMenu(...)` and `ContextMenuArea` trigger a platform-appropriate `PopupMenu` on secondary mouse release, `Shift+F10`, or the `Menu` (Application) key.

### Built-in Vector Icons

- **`Win9xToolbarIcons`** (`nl.ncaj.theme.win9x.vector`): 22 classic 16×16 toolbar `ImageVector`s — `New`, `Open`, `Save`, `Print`, `Cut`, `Copy`, `Paste`, `Undo`, `Redo`, `Delete`, `Find`, `Help`, `Bold`, `Italic`, `Underline`, `AlignLeft`, `AlignCenter`, `AlignRight`, `LargeIcons`, `SmallIcons`, `List`, and `Details`.
- **`Win9xMessageBoxIcons`** (`nl.ncaj.theme.win9x.vector`): 32×32 `Information`, `Warning`, and `Critical` icons.

## Available Components

All controls live in `nl.ncaj.theme.win9x.controls`.

### Windows & Chrome

#### `Window`, `TitleBar`, `WindowTitleBarButtons`, `TitleButton`, & `SizeGrip`

- **Common `Window`**: Renders classic window chrome (`WindowStyle.Primary`, `WindowStyle.Secondary`, `WindowStyle.Palette`), active/inactive `TitleBar`, optional icon, `menuBar`, `statusBar` (with optional temporary `statusBarMessage`), title-bar `buttons`, and optional `SizeGrip`.
- **Desktop JVM `Window`**: Creates an undecorated OS window backed by `WindowState` with full title-bar dragging, 8-edge/corner resizing and bottom-right `SizeGrip`, ghost move/resize drag outlines (with `Esc` cancellation), keyboard Move/Size mode, double-click maximize/restore, system window menu (`Alt+Space` or clicking the window icon), `Alt+F4` close, `Alt` menu-bar activation, window-scoped mnemonics, `alwaysOnTop`, and optional `?` help button (`onHelpRequested`).

#### `StatusBar`

Multi-pane sunken status bar supporting weighted and wrap-content `segment`s, a temporary single-pane `message` override (e.g., for menu or toolbar hover descriptions), and an optional trailing `SizeGrip`.

```kotlin
StatusBar(message = hoverHint) {
    segment(weight = 1f) { Text("Ready") }
    segment { Text("CAPS") }
    segment { Text("NUM") }
}
```

#### `Grouping` & `HorizontalDivider`

`Grouping` renders an etched 3D group box with an optional aligned label (`Alignment.Start` / `CenterHorizontally` / `End`), mnemonic focus forwarding, and disabled propagation. `HorizontalDivider` renders a 2dp etched horizontal rule.

```kotlin
Grouping(label = "Options", mnemonic = 'O') {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Grouped controls
    }
}
```

---

### Buttons & Choices

#### `Button`

Command button with standard 3D bevel, optional `isDefault` bold outer frame, `mnemonic`, `Win9xButtonBorders` (`defaultButtonBorders()`, `innerButtonBorders()`), and automatic unavailable child styling.

```kotlin
Button(onClick = { /* Handle click */ }, isDefault = true, mnemonic = 'O') {
    Text("OK")
}
```

#### `OptionSetButton`

Toggle command button that stays recessed with a checkered face while set. Supports both `Boolean` and tri-state `OptionSetState` (`Off`, `On`, `Mixed`).

```kotlin
var set by remember { mutableStateOf(false) }
OptionSetButton(set = set, onSetChanged = { set = it }) {
    Text(if (set) "Bold" else "Regular")
}
```

#### `OptionButton` & `OptionButtonGroup`

Mutually exclusive radio buttons grouped in an `OptionButtonGroup` with single tab-stop behavior, arrow-key selection cycling, and mnemonics.

```kotlin
var selectedOption by remember { mutableIntStateOf(0) }
OptionButtonGroup {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OptionButton(selected = selectedOption == 0, onClick = { selectedOption = 0 }) {
            Text("Option 1")
        }
        OptionButton(selected = selectedOption == 1, onClick = { selectedOption = 1 }) {
            Text("Option 2")
        }
    }
}
```

#### `Checkbox`

Supports two-state (`Boolean`), tri-state (`CheckboxState.Unchecked`, `CheckboxState.Checked`, `CheckboxState.Mixed`), `flat` nested style (for embedding inside lists/trees), and mnemonics.

```kotlin
var checked by remember { mutableStateOf(true) }
Checkbox(checked = checked, onCheckChange = { checked = it }) {
    Text("Enable feature")
}
```

---

### Text & Input

#### `Text` & `Label`

- `Text`: Renders text with `Win9xTheme.typography`, automatic `LocalContentEnabled` engraved disabled shadow, `selected` highlight styling, and optional underlined `mnemonic`.
- `Label`: Static label with an optional `mnemonic` that forwards `Alt+<key>` focus to a linked `targetFocusRequester` (or invokes `onMnemonicTrigger`).

#### `TextBox`

Supports `String` and `TextFieldValue` overloads, single-line and multiline editing, `readOnly` (with `readOnlyBorder()` and `buttonFace` background), `enabled = false`, `maxLength`, integrated `verticalScrollState` / `horizontalScrollState` Win9x scrollbars, optional `trailingContent`, and a built-in right-click edit context menu (Undo, Cut, Copy, Paste, Delete, Select All).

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

#### `SpinBox`

Numeric (`Int` + `IntRange` + `step` + `wrapAround`) and custom `String` spin boxes with `Up`/`Down` arrow key stepping and press-and-hold auto-repeat spin buttons.

```kotlin
var month by remember { mutableIntStateOf(1) }
SpinBox(
    value = month,
    onValueChange = { month = it },
    range = 1..12,
    wrapAround = true,
)
```

#### `Slider`

Stepped horizontal or vertical (`Orientation`) trackbar with configurable `SliderTickPlacement` (`None`, `TopOrLeft`, `BottomOrRight`, `Both`), pointed/rectangular thumbs matching tick placement, and full keyboard navigation (Arrow keys, `PageUp`/`PageDown`, `Home`/`End`).

```kotlin
var step by remember { mutableIntStateOf(2) }
Slider(
    step = step,
    steps = 5,
    tickPlacement = SliderTickPlacement.BottomOrRight,
    onStep = { step = it },
)
```

#### `ShortcutKeyInput`

Hot-key capture field that records key combinations into `ShortcutKey` (formatted as e.g. `Ctrl+Alt+A`, `Ctrl+Shift+F5`, `F2`, or `None`), automatically applies `fallbackModifiers` for unmodified non-function keys, clears on `Backspace`/`Delete`, and suppresses enclosing window mnemonics while focused.

```kotlin
var shortcut by remember { mutableStateOf<ShortcutKey?>(null) }
ShortcutKeyInput(
    shortcut = shortcut,
    onShortcutChange = { shortcut = it },
)
```

---

### Menus & Toolbars

#### `MenuBar`, `MenuButton`, `Menu`, `PopupMenu`, & `ContextMenuArea`

- **`MenuBar`**: Window menu bar with `Alt` keyboard activation, `Left`/`Right` title switching, mnemonics, and click-drag tracking across titles.
- **`MenuButton`**: Command button with a downward disclosure glyph that opens an attached pop-up menu.
- **`PopupMenu` / `ContextMenuArea`**: Platform-aware pop-up menus (native undecorated OS popup windows on desktop JVM that extend past window edges; clamped Compose popups on Android and WasmJS).
- **Menu Items**: `MenuItemLabel` (with `isDefault` bold styling, `mnemonic`, right-aligned `shortcut`, leading/trailing slots), `MenuItemCheckBox`, `MenuItemOptionButton`, `MenuItemCascade` + `cascadeMenu(id)`, and `MenuItemDivider`.

```kotlin
private data object SubMenuId

MenuButton(label = { Text("Actions") }) { state ->
    val selected = state.selectedItem
    MenuItemLabel(
        label = "Open",
        isDefault = true,
        shortcut = "Ctrl+O",
        mnemonic = 'O',
        modifier = Modifier.menuItem(key = "open"),
        selected = selected == "open",
        onClick = { /* Handle open */ },
    )
    MenuItemDivider()
    MenuItemCascade(
        label = "More",
        modifier = Modifier.menuItem(key = "more", cascadeMenuId = SubMenuId),
        selected = state.isItemHighlighted("more", SubMenuId),
    )
    cascadeMenu(SubMenuId) {
        MenuItemLabel(
            label = "Export",
            modifier = Modifier.menuItem(key = "export"),
            selected = selected == "export",
            onClick = { /* Handle export */ },
        )
    }
}
```

#### `Toolbar`, `ToolbarButton`, `ToolbarToggleButton`, `ToolbarExclusiveGroup`, `ToolbarDivider`, & `ToolbarIcon`

Horizontal or vertical toolbars supporting `ToolbarButtonSize.Small` (`24×22` with `16×16` icons) and `ToolbarButtonSize.Large` (`32×30` with `24×24` icons), shared `TooltipGroup` instant hover handoff, engraved disabled `ToolbarIcon`s, mutually exclusive toggle groups, and `onHoverDescriptionChange` for updating a window's `StatusBar`.

```kotlin
Toolbar(onHoverDescriptionChange = { statusHint = it }) {
    ToolbarButton(
        onClick = { /* New */ },
        tooltip = "New",
        description = "Create a new document",
    ) {
        ToolbarIcon(Win9xToolbarIcons.New, contentDescription = "New")
    }
    ToolbarDivider()
    ToolbarToggleButton(
        checked = bold,
        onCheckedChange = { bold = it },
        tooltip = "Bold",
        description = "Toggle bold text",
    ) {
        ToolbarIcon(Win9xToolbarIcons.Bold, contentDescription = "Bold")
    }
}
```

---

### Lists, Combos & Data Views

#### `ListBox`

Scrollable list box with hoisted `ListBoxState` supporting `ListBoxSelectionMode.Single`, `Extended` (`Shift`/`Ctrl`), and `Multiple` (flat checkboxes via `ListBoxCheckItem`), keyboard navigation (`Up`/`Down`/`PageUp`/`PageDown`/`Home`/`End`), disabled items, and prefix type-ahead search.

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

#### `DropDownListBox`, `ComboBox`, & `DropDownComboBox`

- **`DropDownListBox`**: Closed value field with scrollable pop-up list (`Alt+Down`/`F4` toggle, arrow-key navigation, type-ahead matching, and native OS popups on JVM).
- **`ComboBox`**: Editable text field paired with an always-visible scrollable list box with live prefix matching.
- **`DropDownComboBox`**: Editable text field paired with an expandable pop-up list.

```kotlin
val fonts = listOf("Courier New", "MS Sans Serif", "Tahoma")
var selected by remember { mutableIntStateOf(1) }

DropDownListBox(
    items = fonts,
    selectedIndex = selected,
    onItemSelected = { selected = it },
)
```

#### `TreeView` & `TreeViewItem`

Hierarchical tree control with hoisted `TreeViewState` (`expand`, `collapse`, `toggleExpanded`, `select`), optional `+/-` expand buttons (`collapsable`), dotted relationship lines (`showRelationship`), double-click / `Enter` activation, and keyboard navigation (`Up`/`Down`/`Left`/`Right`/`Home`/`End`).

```kotlin
val treeState = rememberTreeViewState(initialSelectedKey = "Root")

TreeView(state = treeState, collapsable = true, showRelationship = true) {
    item(key = "Root", label = "My Computer", children = {
        item(key = "C", label = "Local Disk (C:)") { TreeViewItem(label = "Local Disk (C:)") }
    }) {
        TreeViewItem(label = "My Computer")
    }
}
```

#### `ListView` & `DetailsListView`

- **`ListView`**: Unified Explorer-style view supporting `ListViewMode.LargeIcon`, `SmallIcon`, `List`, and `Details`, with `ListViewState`, `ListViewSelectionMode.Single` / `Extended`, persistent selection decoupled from focus, rubber-band marquee selection, `F2` inline renaming (`onItemRename`), arrow & type-ahead navigation, sortable/resizable `ListViewColumn`s, and separate `itemContextMenu` / `whitespaceContextMenu` slots.
- **`DetailsListView`**, **`ColumnHeading`**, **`DetailsViewListItem`**, **`LargeIconListItem`**, **`SmallIconListItem`**, **`HorizontalListView`**, & **`VerticalListView`**: Lower-level building blocks for custom list views and column-resizable report tables.

---

### Containers, Navigation & Feedback

#### `TabHost`

Classic folder-tab container supporting single-row and automatically wrapped multi-row tabs (bringing the active row to the front), `Ctrl+Tab` / `Ctrl+Shift+Tab` cycling, arrow keys, per-tab mnemonics, disabled tabs, and hover tooltips.

```kotlin
var selectedTab by remember { mutableIntStateOf(0) }
val titles = listOf("General", "Display", "Advanced")

TabHost(
    selectedTabIndex = selectedTab,
    onTabSelected = { selectedTab = it },
    tabCount = titles.size,
    tabs = { index -> Text(titles[index]) },
    content = { Text("Selected: ${titles[selectedTab]}") },
)
```

#### `Scrollbar` & `ScrollableHost`

`ScrollableHost` pairs horizontal and/or vertical Windows 9x scrollbars (`HorizontalScrollBar`, `VerticalScrollBar`, `Scrollbar`) with `ScrollState` or `LazyListState` via `rememberScrollbarAdapter(...)`. Features press-and-hold auto-repeat arrows, shaft page-scrolling, thumb drag snap-back when dragged outside the hot zone, and automatically disabled arrows when content fits.

```kotlin
val scrollState = rememberScrollState()
ScrollableHost(
    verticalScrollbarAdapter = rememberScrollbarAdapter(scrollState),
    modifier = Modifier.size(180.dp, 90.dp).sunkenBorder(),
) {
    Text(
        text = (1..20).joinToString("\n") { "Line $it" },
        modifier = Modifier.verticalScroll(scrollState).padding(4.dp),
    )
}
```

#### `SplitPane`

Draggable `Orientation.Horizontal` or `Orientation.Vertical` split container with `SplitPaneState`, checkered ghost split-bar preview while dragging, `Esc` drag cancellation, double-click split/unsplit, and a scrollbar-adjacent split box when unsplit.

```kotlin
SplitPane(
    firstPane = { Text("Left pane", modifier = Modifier.padding(8.dp)) },
    secondPane = { Text("Right pane", modifier = Modifier.padding(8.dp)) },
    orientation = Orientation.Horizontal,
    modifier = Modifier.size(320.dp, 140.dp).sunkenBorder(),
)
```

#### `Well`, `ColorWell`, & `WellGroup`

Selectable swatch cells (`Well` for arbitrary content, `ColorWell` for solid colors) arranged in a `WellGroup(columns = ...)` with 2D arrow-key navigation and single tab-stop focus management.

#### `ProgressIndicator`

Segmented horizontal progress bar rendering discrete Windows 9x progress blocks (`progress` in `0f..1f`).

```kotlin
ProgressIndicator(progress = 0.65f)
```

#### `Tooltip`, `TooltipBox`, & `TooltipGroup`

Classic yellow (`infoBackground`) hover pop-up tooltips with configurable initial hover delay, auto-dismiss timeout, press suppression, viewport clamping, and instant handoff between sibling `TooltipBox`es inside a `TooltipGroup`.

---

### Secondary Windows & Contextual Help

All secondary windows share a unified `commonMain` API backed by `SecondaryWindowHost`:
- On **JVM Desktop**, they open as real draggable, shadowless OS dialogs/windows owned by the parent window so they can move freely anywhere on screen.
- On **Android** and **WasmJS**, they open as draggable modal or modeless overlays.

Embeddable `*Frame` variants (`DialogBoxFrame`, `MessageBoxFrame`, `PaletteWindowFrame`, `PropertySheetFrame`, `WizardFrame`) are also available for inline previews or custom hosts.

- **`DialogBox` & `DialogUnfoldButton`**: Modal dialog with `DialogButtonPlacement.Bottom` or `Trailing`, `Enter`/`Esc` routing, scoped `Alt+<key>` mnemonics, optional `?` help button, and progressive disclosure (`unfolded` / `unfoldedContent` with `Options >>` / `<<`).
- **`MessageBox`**: Standard modal alert with `MessageBoxIcon` (`None`, `Information`, `Warning`, `Critical`) and `MessageBoxButtons` (`Ok`, `OkCancel`, `YesNo`, `YesNoCancel`, `RetryCancel`, `AbortRetryIgnore`) returning a `MessageBoxResult`.
- **`PaletteWindow` & `EmbeddedPaletteWindow`**: Modeless compact floating tool window (`WindowStyle.Palette`) with optional resizing and an `Always on Top` title-bar system menu toggle.
- **`PropertySheet`**: Tabbed `"<Object> Properties"` dialog (`PropertySheetPage`) with outer `OK`, `Cancel`, dirty-gated `Apply`, unsaved-changes confirmation `MessageBox` on close, and integrated `ContextHelpController` support.
- **`Wizard`**: Multi-step guided dialog (`WizardStep`) with left graphic pane, etched divider, and `< Back`, `Next >`/`Finish`, and `Cancel` buttons.
- **`ContextHelpScope`, `ContextHelpController`, `ContextHelpPopup`, & `Modifier.contextHelp`**: `"What's This?"` contextual help triggered via a dialog's `?` title button, `Shift+F1`, `F1` on a focused control, or right-clicking a control tagged with `Modifier.contextHelp("...")`.

```kotlin
if (showConfirm) {
    MessageBox(
        title = "Confirm Delete",
        message = "Are you sure you want to delete this item?",
        icon = MessageBoxIcon.Warning,
        buttons = MessageBoxButtons.YesNo,
        onResult = { result ->
            showConfirm = false
            if (result == MessageBoxResult.Yes) { /* Delete */ }
        },
    )
}
```

## ICO Resource Support

The repository includes multiplatform support for classic Windows `.ico` icon files (paletted 1-, 4-, 8-, and 16-bit BMP-based `.ico` entries with transparency masks) with automatic best-fit resolution selection.

1. Apply the Gradle plugin and add the runtime dependency:

```kotlin
plugins {
    id("nl.ncaj.resource.ico") version "VERSION"
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("nl.ncaj.theme.win9x:ico-resource:VERSION")
        }
    }
}
```

2. Place `.ico` files in `src/commonMain/composeResources/files/` (for example, `directory_open.ico`).
3. The plugin generates `Res.ico.<filename>` accessors, which you can render with `IcoImage` or `painterResource`:

```kotlin
import nl.ncaj.compose.resource.ico.IcoImage

IcoImage(
    resource = Res.ico.directory_open,
    contentDescription = "Open folder",
)
```

## Running the Sample App & Tests

The `:components-overview` module demonstrates every control, secondary window, and desktop window feature.

```bash
# Run on JVM Desktop
./gradlew :components-overview:run

# Run in a browser via WasmJS
./gradlew :components-overview:wasmJsBrowserDevelopmentRun

# Install debug build on a connected Android device/emulator
./gradlew :components-overview:installDebug

# Build the library and run unit tests
./gradlew :win9x-theme:build :ico-resource:jvmTest
```

## Contributions

Contributions are welcomed! To share ideas, report bugs, or propose enhancements, please open an issue or submit a pull request.

## Licensing

This project is licensed under the [GPLv3 License](LICENSE).
