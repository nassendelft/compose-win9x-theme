@file:OptIn(ExperimentalWasmJsInterop::class)

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.ncaj.compose.resource.ico.IcoImage
import nl.ncaj.theme.win9x.ColorScheme
import nl.ncaj.theme.win9x.PointerScheme
import nl.ncaj.theme.win9x.SoundScheme
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.components_overview.generated.resources.Res
import nl.ncaj.theme.win9x.components_overview.generated.resources.ico
import nl.ncaj.theme.win9x.controls.Button
import nl.ncaj.theme.win9x.controls.Checkbox
import nl.ncaj.theme.win9x.controls.DesktopWindow
import nl.ncaj.theme.win9x.controls.DesktopWindowState
import nl.ncaj.theme.win9x.controls.DialogBox
import nl.ncaj.theme.win9x.controls.DropDownComboBox
import nl.ncaj.theme.win9x.controls.DropDownListBox
import nl.ncaj.theme.win9x.controls.Grouping
import nl.ncaj.theme.win9x.controls.ListView
import nl.ncaj.theme.win9x.controls.ListViewColumn
import nl.ncaj.theme.win9x.controls.ListViewMode
import nl.ncaj.theme.win9x.controls.ListViewSelectionMode
import nl.ncaj.theme.win9x.controls.MenuBar
import nl.ncaj.theme.win9x.controls.MenuItemCheckBox
import nl.ncaj.theme.win9x.controls.MenuItemDivider
import nl.ncaj.theme.win9x.controls.MenuItemLabel
import nl.ncaj.theme.win9x.controls.MenuItemOptionButton
import nl.ncaj.theme.win9x.controls.MessageBox
import nl.ncaj.theme.win9x.controls.MessageBoxButtons
import nl.ncaj.theme.win9x.controls.MessageBoxIcon
import nl.ncaj.theme.win9x.controls.MessageBoxResult
import nl.ncaj.theme.win9x.controls.MonthCalendar
import nl.ncaj.theme.win9x.controls.OptionButton
import nl.ncaj.theme.win9x.controls.PropertySheet
import nl.ncaj.theme.win9x.controls.PropertySheetPage
import nl.ncaj.theme.win9x.controls.Text
import nl.ncaj.theme.win9x.controls.TextBox
import nl.ncaj.theme.win9x.controls.Toolbar
import nl.ncaj.theme.win9x.controls.ToolbarButton
import nl.ncaj.theme.win9x.controls.ToolbarDivider
import nl.ncaj.theme.win9x.controls.ToolbarExclusiveGroup
import nl.ncaj.theme.win9x.controls.ToolbarIcon
import nl.ncaj.theme.win9x.controls.ToolbarStyle
import nl.ncaj.theme.win9x.controls.ToolbarToggleButton
import nl.ncaj.theme.win9x.controls.Win9xDate
import nl.ncaj.theme.win9x.controls.Win9xShellStyle
import nl.ncaj.theme.win9x.controls.rememberListViewState
import nl.ncaj.theme.win9x.controls.rememberWin9xTaskbarClock
import nl.ncaj.theme.win9x.sunkenBorder
import nl.ncaj.theme.win9x.vector.Win9xShellIcons
import nl.ncaj.theme.win9x.vector.Win9xToolbarIcons
import nl.ncaj.theme.win9x.windowBorder

private fun jsCurrentYear(): Int = js("new Date().getFullYear()")
private fun jsCurrentMonth(): Int = js("new Date().getMonth() + 1")
private fun jsCurrentDay(): Int = js("new Date().getDate()")

internal fun currentBrowserDate(): Win9xDate = Win9xDate(
    year = jsCurrentYear().coerceIn(1995, 2999),
    month = jsCurrentMonth().coerceIn(1, 12),
    day = jsCurrentDay().coerceIn(1, 31),
)

internal const val ReadmeDocumentTitle = "README.txt"
internal val ReadmeDocumentBody = """
Welcome to the Win9x Theme for Jetpack Compose!
===============================================

This interactive WebAssembly desktop showcases the full Windows 95 / 98
UI toolkit built in Jetpack Compose Multiplatform.

Things to try:
  * Explore every control inside the Component Overview window.
  * Click Start (or press Ctrl+Esc) to launch apps, documents, Find, or Run.
  * Double-click desktop icons, drag them around, or right-click the desktop.
  * Open Display Properties to switch Color Schemes, Mouse Pointers,
    Sound Schemes, and Windows 95 / 98 Shell Styles.
  * Double-click the taskbar clock for Date/Time Properties.
  * Right-click the taskbar to Cascade or Tile open windows, or drag
    the top edge of the taskbar to resize it across multiple rows.
""".trimIndent()

internal const val TipsDocumentTitle = "Shortcuts & Tips.txt"
internal val TipsDocumentBody = """
Windows 9x Desktop Shortcuts & Tips
===================================

Keyboard shortcuts:
  Ctrl+Esc         Open or close the Start Menu
  Alt+Space        Open the active window's system menu
  Alt+F4           Close the active window
  F1               Open About / Help from Component Overview
  Shift+F10        Open context menu for the focused control
  Arrows / Enter   Navigate and launch selected desktop icons

Run dialog commands (Start -> Run...):
  overview         Component Overview showcase
  notepad          Notepad text editor
  readme           Open README.txt in Notepad
  mdi              MDI Workspace
  computer         My Computer
  recycle          Recycle Bin
  find             Find: All Files
  display          Display Properties
  datetime         Date/Time Properties
  shell            Windows 9x Shell Demo
  wizard           Setup Wizard
  palette          Palette Window
  about            About Win9x Theme
""".trimIndent()

@Immutable
internal data class RecycleBinItem(
    val id: String,
    val name: String,
    val originalLocation: String,
    val type: String,
    val sizeKb: Int,
)

internal fun defaultRecycleBinItems(): List<RecycleBinItem> = listOf(
    RecycleBinItem("clippy", "clippy_assistant.exe", "C:\\Program Files\\Office", "Application", 412),
    RecycleBinItem("old_theme", "old_theme.ini", "C:\\Windows", "Configuration Settings", 4),
    RecycleBinItem("maze", "3d_maze_draft.scr", "C:\\Windows\\System", "Screen Saver", 186),
    RecycleBinItem("notes", "temp_notes.txt", "C:\\My Documents", "Text Document", 2),
)

@Immutable
internal data class DesktopSearchItem(
    val id: String,
    val name: String,
    val category: String,
    val location: String,
    val iconVector: ImageVector?,
    val useFolderIco: Boolean = false,
    val onOpen: () -> Unit,
)

internal enum class ShutDownAction {
    ShutDown,
    Restart,
    CloseAllWindows,
}

@Composable
internal fun NotepadWindow(
    title: String,
    text: String,
    onTextChange: (String) -> Unit,
    onNewDocument: () -> Unit,
    onOpenReadme: () -> Unit,
    onOpenTips: () -> Unit,
    onOpenAbout: () -> Unit,
    state: DesktopWindowState,
    isActive: Boolean,
    onActivate: () -> Unit,
    onCloseRequested: () -> Unit,
) {
    var showStatusBar by remember { mutableStateOf(true) }
    var wordWrap by remember { mutableStateOf(true) }
    val clockSnapshot = rememberWin9xTaskbarClock()
    val lineCount = remember(text) { text.count { it == '\n' } + 1 }

    DesktopWindow(
        title = "$title - Notepad",
        icon = {
            Image(
                painter = rememberVectorPainter(Win9xShellIcons.Notepad),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        },
        state = state,
        isActive = isActive,
        minSize = DpSize(280.dp, 200.dp),
        onActivate = onActivate,
        onCloseRequested = onCloseRequested,
        menuBar = {
            MenuBar {
                menu(title = "File", mnemonic = 'F') { menuState ->
                    MenuItemLabel(
                        label = "New",
                        mnemonic = 'N',
                        modifier = Modifier.menuItem("np_new"),
                        selected = menuState.selectedItem == "np_new",
                        onClick = onNewDocument,
                    )
                    MenuItemLabel(
                        label = "Open README.txt",
                        mnemonic = 'R',
                        modifier = Modifier.menuItem("np_readme"),
                        selected = menuState.selectedItem == "np_readme",
                        onClick = onOpenReadme,
                    )
                    MenuItemLabel(
                        label = "Open Shortcuts & Tips.txt",
                        mnemonic = 'T',
                        modifier = Modifier.menuItem("np_tips"),
                        selected = menuState.selectedItem == "np_tips",
                        onClick = onOpenTips,
                    )
                    MenuItemDivider()
                    MenuItemLabel(
                        label = "Exit",
                        mnemonic = 'x',
                        modifier = Modifier.menuItem("np_exit"),
                        selected = menuState.selectedItem == "np_exit",
                        onClick = onCloseRequested,
                    )
                }
                menu(title = "Edit", mnemonic = 'E') { menuState ->
                    MenuItemLabel(
                        label = "Time/Date",
                        mnemonic = 'D',
                        shortcut = "F5",
                        modifier = Modifier.menuItem("np_datetime"),
                        selected = menuState.selectedItem == "np_datetime",
                        onClick = {
                            val stamp = "${clockSnapshot.timeText} ${clockSnapshot.dateTooltip}"
                            val prefix = if (text.isEmpty() || text.endsWith('\n')) "" else "\n"
                            onTextChange("$text$prefix$stamp")
                        },
                    )
                    MenuItemDivider()
                    MenuItemLabel(
                        label = "Clear All",
                        mnemonic = 'C',
                        modifier = Modifier.menuItem("np_clear"),
                        selected = menuState.selectedItem == "np_clear",
                        onClick = { onTextChange("") },
                    )
                }
                menu(title = "Format", mnemonic = 'o') { menuState ->
                    MenuItemCheckBox(
                        label = "Word Wrap",
                        mnemonic = 'W',
                        modifier = Modifier.menuItem("np_wrap"),
                        selected = menuState.selectedItem == "np_wrap",
                        checked = wordWrap,
                        onCheckChanged = { wordWrap = it },
                    )
                    MenuItemCheckBox(
                        label = "Status Bar",
                        mnemonic = 'S',
                        modifier = Modifier.menuItem("np_status"),
                        selected = menuState.selectedItem == "np_status",
                        checked = showStatusBar,
                        onCheckChanged = { showStatusBar = it },
                    )
                }
                menu(title = "Help", mnemonic = 'H') { menuState ->
                    MenuItemLabel(
                        label = "About Notepad",
                        mnemonic = 'A',
                        modifier = Modifier.menuItem("np_about"),
                        selected = menuState.selectedItem == "np_about",
                        onClick = onOpenAbout,
                    )
                }
            }
        },
        statusBar = if (showStatusBar) {
            {
                segment(weight = 1f) {
                    Text(title)
                }
                segment {
                    Text("$lineCount lines, ${text.length} chars")
                }
            }
        } else {
            null
        },
    ) {
        TextBox(
            value = text,
            onValueChange = onTextChange,
            singleLine = false,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
internal fun MyComputerWindow(
    items: List<DesktopSearchItem>,
    onOpenDisplayProperties: () -> Unit,
    onOpenAbout: () -> Unit,
    state: DesktopWindowState,
    isActive: Boolean,
    onActivate: () -> Unit,
    onCloseRequested: () -> Unit,
) {
    var viewMode by remember { mutableStateOf(ListViewMode.LargeIcon) }
    var toolbarHoverHint by remember { mutableStateOf<String?>(null) }
    val listState = rememberListViewState(selectionMode = ListViewSelectionMode.Single)
    val selectedItem = listState.selectedIndices.firstOrNull()?.let { items.getOrNull(it) }

    val columns = remember {
        listOf(
            ListViewColumn<DesktopSearchItem>(title = "Name", initialWidth = 150.dp) { it.name },
            ListViewColumn<DesktopSearchItem>(title = "Type", initialWidth = 100.dp) { it.category },
            ListViewColumn<DesktopSearchItem>(title = "Location", initialWidth = 130.dp) { it.location },
        )
    }

    DesktopWindow(
        title = "My Computer",
        icon = {
            Image(
                painter = rememberVectorPainter(Win9xShellIcons.MyComputer),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        },
        state = state,
        isActive = isActive,
        minSize = DpSize(340.dp, 240.dp),
        onActivate = onActivate,
        onCloseRequested = onCloseRequested,
        menuBar = {
            MenuBar {
                menu(title = "File", mnemonic = 'F') { menuState ->
                    MenuItemLabel(
                        label = "Open",
                        mnemonic = 'O',
                        enabled = selectedItem != null,
                        modifier = Modifier.menuItem("mc_open", enabled = selectedItem != null),
                        selected = menuState.selectedItem == "mc_open",
                        onClick = { selectedItem?.onOpen?.invoke() },
                    )
                    MenuItemDivider()
                    MenuItemLabel(
                        label = "Close",
                        mnemonic = 'C',
                        modifier = Modifier.menuItem("mc_close"),
                        selected = menuState.selectedItem == "mc_close",
                        onClick = onCloseRequested,
                    )
                }
                menu(title = "View", mnemonic = 'V') { menuState ->
                    ListViewMode.entries.forEach { mode ->
                        val label = when (mode) {
                            ListViewMode.LargeIcon -> "Large Icons"
                            ListViewMode.SmallIcon -> "Small Icons"
                            ListViewMode.List -> "List"
                            ListViewMode.Details -> "Details"
                        }
                        val key = "mc_mode_${mode.name}"
                        MenuItemOptionButton(
                            label = label,
                            modifier = Modifier.menuItem(key),
                            selected = menuState.selectedItem == key,
                            checked = viewMode == mode,
                            onCheckChanged = { if (it) viewMode = mode },
                        )
                    }
                }
                menu(title = "Help", mnemonic = 'H') { menuState ->
                    MenuItemLabel(
                        label = "About Windows 9x Theme",
                        mnemonic = 'A',
                        modifier = Modifier.menuItem("mc_about"),
                        selected = menuState.selectedItem == "mc_about",
                        onClick = onOpenAbout,
                    )
                }
            }
        },
        statusBarMessage = toolbarHoverHint,
        statusBar = {
            segment(weight = 1f) {
                Text(selectedItem?.let { "${it.name} (${it.category})" } ?: "${items.size} object(s)")
            }
            segment {
                Text("My Computer")
            }
        },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Toolbar(
                style = ToolbarStyle.Flat,
                showGripper = true,
                onHoverDescriptionChange = { toolbarHoverHint = it },
                modifier = Modifier.fillMaxWidth(),
            ) {
                ToolbarExclusiveGroup {
                    ToolbarToggleButton(
                        checked = viewMode == ListViewMode.LargeIcon,
                        onCheckedChange = { if (it) viewMode = ListViewMode.LargeIcon },
                        tooltip = "Large Icons",
                        description = "Displays items by using large icons.",
                    ) {
                        ToolbarIcon(Win9xToolbarIcons.LargeIcons, contentDescription = "Large Icons")
                    }
                    ToolbarToggleButton(
                        checked = viewMode == ListViewMode.SmallIcon,
                        onCheckedChange = { if (it) viewMode = ListViewMode.SmallIcon },
                        tooltip = "Small Icons",
                        description = "Displays items by using small icons.",
                    ) {
                        ToolbarIcon(Win9xToolbarIcons.SmallIcons, contentDescription = "Small Icons")
                    }
                    ToolbarToggleButton(
                        checked = viewMode == ListViewMode.List,
                        onCheckedChange = { if (it) viewMode = ListViewMode.List },
                        tooltip = "List",
                        description = "Displays items in a list.",
                    ) {
                        ToolbarIcon(Win9xToolbarIcons.List, contentDescription = "List")
                    }
                    ToolbarToggleButton(
                        checked = viewMode == ListViewMode.Details,
                        onCheckedChange = { if (it) viewMode = ListViewMode.Details },
                        tooltip = "Details",
                        description = "Displays information about each item in the window.",
                    ) {
                        ToolbarIcon(Win9xToolbarIcons.Details, contentDescription = "Details")
                    }
                }
                ToolbarDivider()
                ToolbarButton(
                    onClick = onOpenDisplayProperties,
                    tooltip = "Display Properties",
                    description = "Opens Display Properties to customize appearance, pointers, sounds, and shell.",
                ) {
                    ToolbarIcon(Win9xShellIcons.DisplayProperties, contentDescription = "Display Properties")
                }
            }
            ListView(
                items = items,
                mode = viewMode,
                itemLabel = { it.name },
                itemIcon = { item, _ ->
                    val iconSize = if (viewMode == ListViewMode.LargeIcon) 28.dp else 16.dp
                    if (item.useFolderIco) {
                        IcoImage(Res.ico.directory_open, null, modifier = Modifier.size(iconSize))
                    } else {
                        Image(
                            painter = rememberVectorPainter(item.iconVector ?: Win9xShellIcons.Window),
                            contentDescription = null,
                            modifier = Modifier.size(iconSize),
                        )
                    }
                },
                state = listState,
                columns = columns,
                onItemActivate = { _, item -> item.onOpen() },
                modifier = Modifier.weight(1f).fillMaxWidth().padding(2.dp),
            )
        }
    }
}

@Composable
internal fun RecycleBinWindow(
    items: List<RecycleBinItem>,
    onRequestEmpty: () -> Unit,
    onRestoreDefaults: () -> Unit,
    state: DesktopWindowState,
    isActive: Boolean,
    onActivate: () -> Unit,
    onCloseRequested: () -> Unit,
) {
    val listState = rememberListViewState(selectionMode = ListViewSelectionMode.Single)
    val totalKb = remember(items) { items.sumOf { it.sizeKb } }
    val columns = remember {
        listOf(
            ListViewColumn<RecycleBinItem>(title = "Name", initialWidth = 145.dp) { it.name },
            ListViewColumn<RecycleBinItem>(title = "Original Location", initialWidth = 140.dp) { it.originalLocation },
            ListViewColumn<RecycleBinItem>(title = "Type", initialWidth = 100.dp) { it.type },
            ListViewColumn<RecycleBinItem>(title = "Size", initialWidth = 60.dp) { "${it.sizeKb} KB" },
        )
    }

    DesktopWindow(
        title = "Recycle Bin",
        icon = {
            Image(
                painter = rememberVectorPainter(Win9xShellIcons.RecycleBin),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        },
        state = state,
        isActive = isActive,
        minSize = DpSize(340.dp, 220.dp),
        onActivate = onActivate,
        onCloseRequested = onCloseRequested,
        menuBar = {
            MenuBar {
                menu(title = "File", mnemonic = 'F') { menuState ->
                    MenuItemLabel(
                        label = "Empty Recycle Bin",
                        mnemonic = 'B',
                        enabled = items.isNotEmpty(),
                        modifier = Modifier.menuItem("rb_empty", enabled = items.isNotEmpty()),
                        selected = menuState.selectedItem == "rb_empty",
                        onClick = onRequestEmpty,
                    )
                    MenuItemLabel(
                        label = "Restore Sample Items",
                        mnemonic = 'R',
                        enabled = items.isEmpty(),
                        modifier = Modifier.menuItem("rb_restore", enabled = items.isEmpty()),
                        selected = menuState.selectedItem == "rb_restore",
                        onClick = onRestoreDefaults,
                    )
                    MenuItemDivider()
                    MenuItemLabel(
                        label = "Close",
                        mnemonic = 'C',
                        modifier = Modifier.menuItem("rb_close"),
                        selected = menuState.selectedItem == "rb_close",
                        onClick = onCloseRequested,
                    )
                }
            }
        },
        statusBar = {
            segment(weight = 1f) {
                Text("${items.size} object(s)")
            }
            segment {
                Text("$totalKb KB")
            }
        },
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onRequestEmpty,
                    enabled = items.isNotEmpty(),
                ) {
                    Text("Empty Recycle Bin")
                }
                if (items.isEmpty()) {
                    Button(onClick = onRestoreDefaults) {
                        Text("Restore Sample Items")
                    }
                }
            }
            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Win9xTheme.colorScheme.window)
                        .sunkenBorder(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("The Recycle Bin is empty.")
                }
            } else {
                ListView(
                    items = items,
                    mode = ListViewMode.Details,
                    itemLabel = { it.name },
                    itemIcon = { _, _ ->
                        Image(
                            painter = rememberVectorPainter(Win9xShellIcons.TextDocument),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    state = listState,
                    columns = columns,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
internal fun FindFilesWindow(
    allItems: List<DesktopSearchItem>,
    state: DesktopWindowState,
    isActive: Boolean,
    onActivate: () -> Unit,
    onCloseRequested: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(allItems, query) {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) {
            allItems
        } else {
            allItems.filter {
                it.name.lowercase().contains(needle) ||
                    it.category.lowercase().contains(needle) ||
                    it.location.lowercase().contains(needle)
            }
        }
    }
    val listState = rememberListViewState(selectionMode = ListViewSelectionMode.Single)
    val columns = remember {
        listOf(
            ListViewColumn<DesktopSearchItem>(title = "Name", initialWidth = 150.dp) { it.name },
            ListViewColumn<DesktopSearchItem>(title = "In Folder", initialWidth = 120.dp) { it.location },
            ListViewColumn<DesktopSearchItem>(title = "Type", initialWidth = 90.dp) { it.category },
        )
    }

    DesktopWindow(
        title = if (query.isBlank()) "Find: All Files" else "Find: Files named $query",
        icon = {
            Image(
                painter = rememberVectorPainter(Win9xShellIcons.Find),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        },
        state = state,
        isActive = isActive,
        minSize = DpSize(360.dp, 260.dp),
        onActivate = onActivate,
        onCloseRequested = onCloseRequested,
        statusBar = {
            segment(weight = 1f) {
                Text("${filtered.size} file(s) found — double-click to open")
            }
        },
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Named:")
                TextBox(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = { query = "" }) {
                    Text("New Search")
                }
            }
            ListView(
                items = filtered,
                mode = ListViewMode.Details,
                itemLabel = { it.name },
                itemIcon = { item, _ ->
                    if (item.useFolderIco) {
                        IcoImage(Res.ico.directory_open, null, modifier = Modifier.size(16.dp))
                    } else {
                        Image(
                            painter = rememberVectorPainter(item.iconVector ?: Win9xShellIcons.Window),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                },
                state = listState,
                columns = columns,
                onItemActivate = { _, item -> item.onOpen() },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun DisplayPropertiesSheet(
    schemes: List<Pair<String, ColorScheme>>,
    selectedSchemeIndex: Int,
    pointerSchemes: List<Pair<String, PointerScheme>>,
    selectedPointerSchemeIndex: Int,
    soundSchemes: List<Pair<String, SoundScheme>>,
    selectedSoundSchemeIndex: Int,
    soundMuted: Boolean,
    shellStyleOverride: Win9xShellStyle?,
    showClock: Boolean,
    use24HourClock: Boolean,
    showQuickLaunch: Boolean,
    onApplyChanges: (
        schemeIndex: Int,
        pointerIndex: Int,
        soundIndex: Int,
        muted: Boolean,
        shellStyle: Win9xShellStyle?,
        showClock: Boolean,
        use24HourClock: Boolean,
        showQuickLaunch: Boolean,
    ) -> Unit,
    onClose: () -> Unit,
) {
    var draftSchemeIndex by remember { mutableIntStateOf(selectedSchemeIndex) }
    var draftPointerIndex by remember { mutableIntStateOf(selectedPointerSchemeIndex) }
    var draftSoundIndex by remember { mutableIntStateOf(selectedSoundSchemeIndex) }
    var draftMuted by remember { mutableStateOf(soundMuted) }
    var draftShellStyle by remember { mutableStateOf(shellStyleOverride) }
    var draftShowClock by remember { mutableStateOf(showClock) }
    var draftUse24Hour by remember { mutableStateOf(use24HourClock) }
    var draftShowQuickLaunch by remember { mutableStateOf(showQuickLaunch) }

    val hasChanges = draftSchemeIndex != selectedSchemeIndex ||
        draftPointerIndex != selectedPointerSchemeIndex ||
        draftSoundIndex != selectedSoundSchemeIndex ||
        draftMuted != soundMuted ||
        draftShellStyle != shellStyleOverride ||
        draftShowClock != showClock ||
        draftUse24Hour != use24HourClock ||
        draftShowQuickLaunch != showQuickLaunch

    fun commit() {
        onApplyChanges(
            draftSchemeIndex,
            draftPointerIndex,
            draftSoundIndex,
            draftMuted,
            draftShellStyle,
            draftShowClock,
            draftUse24Hour,
            draftShowQuickLaunch,
        )
    }

    PropertySheet(
        objectName = "Display",
        minWidth = 380.dp,
        pageMinHeight = 220.dp,
        hasChanges = hasChanges,
        onApply = { commit() },
        onOk = {
            commit()
            onClose()
        },
        onCancel = onClose,
        pages = listOf(
            PropertySheetPage(title = "Appearance", mnemonic = 'A') {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DisplaySchemePreview(colorScheme = schemes[draftSchemeIndex].second)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Scheme:")
                        DropDownListBox(
                            items = schemes.map { it.first },
                            selectedIndex = draftSchemeIndex,
                            onItemSelected = { draftSchemeIndex = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            },
            PropertySheetPage(title = "Pointers", mnemonic = 'P') {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Select a Windows 9x mouse pointer scheme:")
                    DropDownListBox(
                        items = pointerSchemes.map { it.first },
                        selectedIndex = draftPointerIndex,
                        onItemSelected = { draftPointerIndex = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Changes apply to arrows, text I-beam, resize handles, and hand pointers across the desktop.")
                }
            },
            PropertySheetPage(title = "Sounds", mnemonic = 'S') {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Sound Scheme:")
                    DropDownListBox(
                        items = soundSchemes.map { it.first },
                        selectedIndex = draftSoundIndex,
                        onItemSelected = { draftSoundIndex = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Checkbox(
                        checked = draftMuted,
                        onCheckChange = { draftMuted = it },
                        label = { Text("Mute all desktop sounds") },
                    )
                }
            },
            PropertySheetPage(title = "Shell & Taskbar", mnemonic = 'T') {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Grouping(
                        label = "Start Menu & Shell Style",
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OptionButton(
                                label = { Text("Auto (Follow Color Scheme)") },
                                selected = draftShellStyle == null,
                                onClick = { draftShellStyle = null },
                            )
                            OptionButton(
                                label = { Text("Windows 95") },
                                selected = draftShellStyle == Win9xShellStyle.Windows95,
                                onClick = { draftShellStyle = Win9xShellStyle.Windows95 },
                            )
                            OptionButton(
                                label = { Text("Windows 98") },
                                selected = draftShellStyle == Win9xShellStyle.Windows98,
                                onClick = { draftShellStyle = Win9xShellStyle.Windows98 },
                            )
                        }
                    }
                    Grouping(
                        label = "Taskbar Options",
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Checkbox(
                                checked = draftShowQuickLaunch,
                                onCheckChange = { draftShowQuickLaunch = it },
                                label = { Text("Show Quick Launch toolbar") },
                            )
                            Checkbox(
                                checked = draftShowClock,
                                onCheckChange = { draftShowClock = it },
                                label = { Text("Show clock in system tray") },
                            )
                            Checkbox(
                                checked = draftUse24Hour,
                                onCheckChange = { draftUse24Hour = it },
                                enabled = draftShowClock,
                                label = { Text("Use 24-hour clock format") },
                            )
                        }
                    }
                }
            },
        ),
    )
}

@Composable
private fun DisplaySchemePreview(
    colorScheme: ColorScheme,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(124.dp)
            .sunkenBorder()
            .background(colorScheme.desktop)
            .padding(8.dp),
    ) {
        // Inactive window preview
        Column(
            modifier = Modifier
                .width(170.dp)
                .height(74.dp)
                .background(colorScheme.buttonFace)
                .windowBorder()
                .padding(3.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(colorScheme.inactiveCaption, colorScheme.gradientInactiveCaption),
                        ),
                    )
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "Inactive Window",
                    style = Win9xTheme.typography.caption.copy(
                        color = colorScheme.inactiveCaptionText,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(colorScheme.window),
            )
        }

        // Active window preview overlapping
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .width(196.dp)
                .height(82.dp)
                .background(colorScheme.buttonFace)
                .windowBorder()
                .padding(3.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(colorScheme.activeCaption, colorScheme.gradientActiveCaption),
                        ),
                    )
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "Active Window",
                    style = Win9xTheme.typography.caption.copy(
                        color = colorScheme.captionText,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(colorScheme.window)
                    .padding(4.dp),
            ) {
                Text(
                    text = "Window Text",
                    style = Win9xTheme.typography.default.copy(color = colorScheme.windowText),
                )
            }
        }
    }
}

@Composable
internal fun DateTimePropertiesDialog(
    use24HourClock: Boolean,
    onUse24HourChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val today = remember { currentBrowserDate() }
    var selectedDate by remember { mutableStateOf(today) }
    var draft24Hour by remember { mutableStateOf(use24HourClock) }
    val clockSnapshot = rememberWin9xTaskbarClock(use24Hour = draft24Hour)

    DialogBox(
        title = "Date/Time Properties",
        maxWidth = 480.dp,
        onDismissRequest = onDismiss,
        onDefaultAction = {
            onUse24HourChange(draft24Hour)
            onDismiss()
        },
        buttons = {
            Button(
                onClick = {
                    onUse24HourChange(draft24Hour)
                    onDismiss()
                },
                isDefault = true,
            ) {
                Text("OK")
            }
            Button(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Grouping(label = "Date") {
                    MonthCalendar(
                        selectedDate = selectedDate,
                        onDateSelect = { selectedDate = it },
                        today = today,
                    )
                }
                Grouping(label = "Time") {
                    Column(
                        modifier = Modifier.width(126.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Win9xTheme.colorScheme.window)
                                .sunkenBorder()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = clockSnapshot.timeText,
                                style = Win9xTheme.typography.default.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                ),
                            )
                        }
                        Text(
                            text = clockSnapshot.dateTooltip,
                            style = Win9xTheme.typography.default.copy(textAlign = TextAlign.Center),
                        )
                        Checkbox(
                            checked = draft24Hour,
                            onCheckChange = { draft24Hour = it },
                            label = { Text("24-hour clock") },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun RunDialog(
    recentCommands: List<String>,
    onExecuteCommand: (String) -> Boolean,
    onDismiss: () -> Unit,
) {
    var command by remember { mutableStateOf(recentCommands.firstOrNull() ?: "notepad") }
    var unknownCommand by remember { mutableStateOf<String?>(null) }

    fun submit() {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return
        if (onExecuteCommand(trimmed)) {
            onDismiss()
        } else {
            unknownCommand = trimmed
        }
    }

    DialogBox(
        title = "Run",
        minWidth = 340.dp,
        onDismissRequest = onDismiss,
        onDefaultAction = ::submit,
        buttons = {
            Button(
                onClick = ::submit,
                enabled = command.isNotBlank(),
                isDefault = true,
            ) {
                Text("OK")
            }
            Button(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Image(
                    painter = rememberVectorPainter(Win9xShellIcons.Run),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                )
                Text(
                    "Type the name of a program, folder, or document, and Windows will open it for you.",
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Open:", mnemonic = 'O')
                DropDownComboBox(
                    value = command,
                    onValueChange = { command = it },
                    items = recentCommands,
                    modifier = Modifier.weight(1f),
                )
            }
            Text("Try: overview, notepad, readme, mdi, computer, recycle, find, display, datetime, shell, wizard")
        }
    }

    val errorCmd = unknownCommand
    if (errorCmd != null) {
        MessageBox(
            title = errorCmd,
            message = "Cannot find the file '$errorCmd' (or one of its components). Make sure the path and filename are correct.",
            icon = MessageBoxIcon.Critical,
            buttons = MessageBoxButtons.Ok,
            onResult = { unknownCommand = null },
        )
    }
}

@Composable
internal fun ShutDownDialog(
    onConfirm: (ShutDownAction) -> Unit,
    onCancel: () -> Unit,
) {
    var selectedAction by remember { mutableStateOf(ShutDownAction.Restart) }

    DialogBox(
        title = "Shut Down Windows",
        minWidth = 330.dp,
        onDismissRequest = onCancel,
        onDefaultAction = { onConfirm(selectedAction) },
        buttons = {
            Button(
                onClick = { onConfirm(selectedAction) },
                isDefault = true,
            ) {
                Text("OK")
            }
            Button(onClick = onCancel) {
                Text("Cancel")
            }
        },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Image(
                painter = rememberVectorPainter(Win9xShellIcons.ShutDown),
                contentDescription = null,
                modifier = Modifier.size(32.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("What do you want the computer to do?")
                OptionButton(
                    label = { Text("Restart the computer (reset desktop)") },
                    selected = selectedAction == ShutDownAction.Restart,
                    onClick = { selectedAction = ShutDownAction.Restart },
                )
                OptionButton(
                    label = { Text("Close all open windows") },
                    selected = selectedAction == ShutDownAction.CloseAllWindows,
                    onClick = { selectedAction = ShutDownAction.CloseAllWindows },
                )
                OptionButton(
                    label = { Text("Shut down the computer") },
                    selected = selectedAction == ShutDownAction.ShutDown,
                    onClick = { selectedAction = ShutDownAction.ShutDown },
                )
            }
        }
    }
}

@Composable
internal fun SafeToTurnOffScreen(
    onPowerOn: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
            modifier = Modifier.padding(24.dp),
        ) {
            Text(
                text = "It's now safe to turn off\nyour computer.",
                style = Win9xTheme.typography.default.copy(
                    color = Color(0xFFD88820),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 30.sp,
                ),
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = onPowerOn) {
                Text("Power On")
            }
        }
    }
}

@Composable
internal fun EmptyRecycleBinConfirmDialog(
    itemCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    MessageBox(
        title = "Confirm Multiple File Delete",
        message = "Are you sure you want to delete these $itemCount items?",
        icon = MessageBoxIcon.Warning,
        buttons = MessageBoxButtons.YesNo,
        onResult = { result ->
            if (result == MessageBoxResult.Yes) {
                onConfirm()
            }
            onDismiss()
        },
    )
}
