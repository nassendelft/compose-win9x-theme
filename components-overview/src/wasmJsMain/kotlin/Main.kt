import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeViewport
import nl.ncaj.compose.resource.ico.IcoImage
import nl.ncaj.theme.win9x.MdiDemoContainer
import nl.ncaj.theme.win9x.MdiDemoMenuBar
import nl.ncaj.theme.win9x.Overview
import nl.ncaj.theme.win9x.ShellDemoContent
import nl.ncaj.theme.win9x.Win9xColorSchemes
import nl.ncaj.theme.win9x.Win9xPointerSchemes
import nl.ncaj.theme.win9x.Win9xSoundSchemes
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.rememberDemoMdiState
import nl.ncaj.theme.win9x.win9xPointerHoverIcon
import nl.ncaj.theme.win9x.components_overview.generated.resources.Res
import nl.ncaj.theme.win9x.components_overview.generated.resources.ico
import nl.ncaj.theme.win9x.controls.Button
import nl.ncaj.theme.win9x.controls.Checkbox
import nl.ncaj.theme.win9x.controls.DesktopWindow
import nl.ncaj.theme.win9x.controls.DesktopWindowState
import nl.ncaj.theme.win9x.controls.DialogBox
import nl.ncaj.theme.win9x.controls.DialogButtonPlacement
import nl.ncaj.theme.win9x.controls.DialogUnfoldButton
import nl.ncaj.theme.win9x.controls.MenuBar
import nl.ncaj.theme.win9x.controls.MenuItemCascade
import nl.ncaj.theme.win9x.controls.MenuItemCheckBox
import nl.ncaj.theme.win9x.controls.MenuItemDivider
import nl.ncaj.theme.win9x.controls.MenuItemLabel
import nl.ncaj.theme.win9x.controls.MenuItemOptionButton
import nl.ncaj.theme.win9x.controls.MessageBox
import nl.ncaj.theme.win9x.controls.MessageBoxButtons
import nl.ncaj.theme.win9x.controls.MessageBoxIcon
import nl.ncaj.theme.win9x.controls.MessageBoxResult
import nl.ncaj.theme.win9x.controls.PaletteWindow
import nl.ncaj.theme.win9x.controls.PropertySheet
import nl.ncaj.theme.win9x.controls.PropertySheetPage
import nl.ncaj.theme.win9x.controls.StartMenuCascadeItem
import nl.ncaj.theme.win9x.controls.StartMenuItem
import nl.ncaj.theme.win9x.controls.Taskbar
import nl.ncaj.theme.win9x.controls.TaskbarItem
import nl.ncaj.theme.win9x.controls.Text
import nl.ncaj.theme.win9x.controls.ToolbarButton
import nl.ncaj.theme.win9x.controls.ToolbarIcon
import nl.ncaj.theme.win9x.controls.TooltipBox
import nl.ncaj.theme.win9x.controls.Win9xShellStyle
import nl.ncaj.theme.win9x.controls.WindowStyle
import nl.ncaj.theme.win9x.controls.Wizard
import nl.ncaj.theme.win9x.controls.WizardStep
import nl.ncaj.theme.win9x.controls.contextHelp
import nl.ncaj.theme.win9x.controls.defaultWin9xShellStyle
import nl.ncaj.theme.win9x.controls.rememberContextHelpController
import nl.ncaj.theme.win9x.controls.rememberDesktopWindowState
import nl.ncaj.theme.win9x.controls.rememberTaskbarState
import nl.ncaj.theme.win9x.controls.win9xStartMenuShortcut
import nl.ncaj.theme.win9x.vector.Win9xShellIcons

private const val WindowIdMain = "main"
private const val WindowIdMdi = "mdi"
private const val WindowIdShellDemo = "shell_demo"
private const val WindowIdAbout = "about"
private const val WindowIdSecondaryHelp = "secondary_help"
private const val WindowIdResizableSecondary = "resizable_secondary"
private const val WindowIdCloseDisabled = "close_disabled"

@OptIn(ExperimentalComposeUiApi::class)
fun main() = ComposeViewport(viewportContainerId = "ComposeTarget") {
    val schemes = remember {
        listOf(
            "Windows Standard (95)" to Win9xColorSchemes.windowsStandard(),
            "Windows 98" to Win9xColorSchemes.windows98(),
            "Desert" to Win9xColorSchemes.desert(),
            "Rainy Day" to Win9xColorSchemes.rainyDay(),
            "High Contrast Black" to Win9xColorSchemes.highContrastBlack(),
            "High Contrast White" to Win9xColorSchemes.highContrastWhite(),
            "High Contrast #1" to Win9xColorSchemes.highContrast1(),
        )
    }
    var selectedSchemeIndex by remember { mutableIntStateOf(0) }
    val pointerSchemes = remember {
        listOf(
            "Windows Standard" to Win9xPointerSchemes.windowsStandard(),
            "Windows Standard (large)" to Win9xPointerSchemes.windowsStandardLarge(),
            "Windows Black" to Win9xPointerSchemes.windowsBlack(),
            "Windows Black (large)" to Win9xPointerSchemes.windowsBlackLarge(),
            "3D-White" to Win9xPointerSchemes.threeDWhite(),
            "3D-Bronze" to Win9xPointerSchemes.threeDBronze(),
            "System Default" to Win9xPointerSchemes.system(),
        )
    }
    var selectedPointerSchemeIndex by remember { mutableIntStateOf(0) }
    val soundSchemes = remember {
        listOf(
            "Windows Default" to Win9xSoundSchemes.windowsDefault(),
            "Windows 98 (All Events)" to Win9xSoundSchemes.windows98Full(),
            "System Beep" to Win9xSoundSchemes.systemBeep(),
            "No Sounds" to Win9xSoundSchemes.none(),
        )
    }
    var selectedSoundSchemeIndex by remember { mutableIntStateOf(0) }
    var soundMuted by remember { mutableStateOf(false) }
    var shellStyleOverride by remember { mutableStateOf<Win9xShellStyle?>(null) }

    val effectiveSoundScheme = if (soundMuted) {
        Win9xSoundSchemes.none()
    } else {
        soundSchemes[selectedSoundSchemeIndex].second
    }

    Win9xTheme(
        colorScheme = schemes[selectedSchemeIndex].second,
        pointerScheme = pointerSchemes[selectedPointerSchemeIndex].second,
        soundScheme = effectiveSoundScheme,
    ) {
        val taskbarState = rememberTaskbarState()
        val windowOrder = remember { mutableStateListOf(WindowIdMain) }

        var showMainWindow by remember { mutableStateOf(true) }
        val mainWindowState = rememberDesktopWindowState(initialSize = DpSize(675.dp, 600.dp))
        val mdiWindowState = rememberDesktopWindowState(initialSize = DpSize(560.dp, 420.dp))
        val shellDemoWindowState = rememberDesktopWindowState(initialSize = DpSize(600.dp, 460.dp))
        val aboutWindowState = rememberDesktopWindowState(initialSize = DpSize(500.dp, 200.dp))
        val secondaryHelpWindowState = rememberDesktopWindowState(initialSize = DpSize(340.dp, 160.dp))
        val resizableSecondaryWindowState = rememberDesktopWindowState(initialSize = DpSize(340.dp, 180.dp))
        val closeDisabledWindowState = rememberDesktopWindowState(initialSize = DpSize(320.dp, 150.dp))

        var resizable by remember { mutableStateOf(true) }
        var minimizable by remember { mutableStateOf(true) }
        var maximizable by remember { mutableStateOf(true) }
        var closeEnabled by remember { mutableStateOf(true) }
        var showIcon by remember { mutableStateOf(true) }
        var showStatusBar by remember { mutableStateOf(true) }
        var showTempStatusMessage by remember { mutableStateOf(false) }
        var showSizeGrip by remember { mutableStateOf(true) }

        var showAboutDialog by remember { mutableStateOf(false) }
        var showSecondaryHelpWindow by remember { mutableStateOf(false) }
        var showResizableSecondaryWindow by remember { mutableStateOf(false) }
        var showPaletteWindow by remember { mutableStateOf(false) }
        var showCloseDisabledWindow by remember { mutableStateOf(false) }
        var showDesktopDialogBox by remember { mutableStateOf(false) }
        var showDesktopMessageBox by remember { mutableStateOf(false) }
        var showDesktopPropertySheet by remember { mutableStateOf(false) }
        var showDesktopWizard by remember { mutableStateOf(false) }
        var showMdiWorkspaceWindow by remember { mutableStateOf(false) }
        var showShellDemoWindow by remember { mutableStateOf(false) }
        var showShutDownDialog by remember { mutableStateOf(false) }

        fun bringToFront(id: String) {
            windowOrder.remove(id)
            windowOrder.add(id)
        }

        fun stateFor(id: String): DesktopWindowState? = when (id) {
            WindowIdMain -> mainWindowState
            WindowIdMdi -> mdiWindowState
            WindowIdShellDemo -> shellDemoWindowState
            WindowIdAbout -> aboutWindowState
            WindowIdSecondaryHelp -> secondaryHelpWindowState
            WindowIdResizableSecondary -> resizableSecondaryWindowState
            WindowIdCloseDisabled -> closeDisabledWindowState
            else -> null
        }

        fun isWindowOpen(id: String): Boolean = when (id) {
            WindowIdMain -> showMainWindow
            WindowIdMdi -> showMdiWorkspaceWindow
            WindowIdShellDemo -> showShellDemoWindow
            WindowIdAbout -> showAboutDialog
            WindowIdSecondaryHelp -> showSecondaryHelpWindow
            WindowIdResizableSecondary -> showResizableSecondaryWindow
            WindowIdCloseDisabled -> showCloseDisabledWindow
            else -> false
        }

        fun openWindow(id: String) {
            when (id) {
                WindowIdMain -> showMainWindow = true
                WindowIdMdi -> showMdiWorkspaceWindow = true
                WindowIdShellDemo -> showShellDemoWindow = true
                WindowIdAbout -> showAboutDialog = true
                WindowIdSecondaryHelp -> showSecondaryHelpWindow = true
                WindowIdResizableSecondary -> showResizableSecondaryWindow = true
                WindowIdCloseDisabled -> showCloseDisabledWindow = true
            }
            stateFor(id)?.isMinimized = false
            bringToFront(id)
        }

        fun closeWindow(id: String) {
            when (id) {
                WindowIdMain -> showMainWindow = false
                WindowIdMdi -> showMdiWorkspaceWindow = false
                WindowIdShellDemo -> showShellDemoWindow = false
                WindowIdAbout -> showAboutDialog = false
                WindowIdSecondaryHelp -> showSecondaryHelpWindow = false
                WindowIdResizableSecondary -> showResizableSecondaryWindow = false
                WindowIdCloseDisabled -> showCloseDisabledWindow = false
            }
            windowOrder.remove(id)
        }

        val hasModalOverlay = showDesktopDialogBox ||
            showDesktopMessageBox ||
            showDesktopPropertySheet ||
            showDesktopWizard ||
            showShutDownDialog

        val activeWindowId = if (hasModalOverlay) {
            null
        } else {
            windowOrder.lastOrNull { id ->
                isWindowOpen(id) && stateFor(id)?.isMinimized == false
            }
        }

        val taskbarItems = buildList {
            if (showMainWindow) {
                add(
                    TaskbarItem(
                        id = WindowIdMain,
                        title = "Component Overview",
                        icon = if (showIcon) {
                            { IcoImage(Res.ico.directory_open, null) }
                        } else {
                            null
                        },
                        isActive = activeWindowId == WindowIdMain,
                        isMinimized = mainWindowState.isMinimized,
                        isMaximized = mainWindowState.isMaximized,
                        minimizable = minimizable,
                        maximizable = maximizable,
                        closeEnabled = closeEnabled,
                    ),
                )
            }
            if (showMdiWorkspaceWindow) {
                add(
                    TaskbarItem(
                        id = WindowIdMdi,
                        title = "MDI Workspace",
                        icon = { IcoImage(Res.ico.directory_open, null) },
                        isActive = activeWindowId == WindowIdMdi,
                        isMinimized = mdiWindowState.isMinimized,
                        isMaximized = mdiWindowState.isMaximized,
                    ),
                )
            }
            if (showShellDemoWindow) {
                add(
                    TaskbarItem(
                        id = WindowIdShellDemo,
                        title = "Windows 9x Shell Demo",
                        icon = {
                            Image(
                                painter = rememberVectorPainter(Win9xShellIcons.WindowsFlag),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        isActive = activeWindowId == WindowIdShellDemo,
                        isMinimized = shellDemoWindowState.isMinimized,
                        isMaximized = shellDemoWindowState.isMaximized,
                    ),
                )
            }
            if (showAboutDialog) {
                add(
                    TaskbarItem(
                        id = WindowIdAbout,
                        title = "About",
                        isActive = activeWindowId == WindowIdAbout,
                        isMinimized = aboutWindowState.isMinimized,
                        isMaximized = aboutWindowState.isMaximized,
                        minimizable = false,
                        maximizable = false,
                    ),
                )
            }
            if (showSecondaryHelpWindow) {
                add(
                    TaskbarItem(
                        id = WindowIdSecondaryHelp,
                        title = "Secondary Window with Help",
                        isActive = activeWindowId == WindowIdSecondaryHelp,
                        isMinimized = secondaryHelpWindowState.isMinimized,
                        isMaximized = secondaryHelpWindowState.isMaximized,
                        minimizable = false,
                        maximizable = false,
                    ),
                )
            }
            if (showResizableSecondaryWindow) {
                add(
                    TaskbarItem(
                        id = WindowIdResizableSecondary,
                        title = "Resizable Secondary Window",
                        isActive = activeWindowId == WindowIdResizableSecondary,
                        isMinimized = resizableSecondaryWindowState.isMinimized,
                        isMaximized = resizableSecondaryWindowState.isMaximized,
                        minimizable = false,
                        maximizable = false,
                    ),
                )
            }
            if (showCloseDisabledWindow) {
                add(
                    TaskbarItem(
                        id = WindowIdCloseDisabled,
                        title = "Close Disabled Window",
                        isActive = activeWindowId == WindowIdCloseDisabled,
                        isMinimized = closeDisabledWindowState.isMinimized,
                        isMaximized = closeDisabledWindowState.isMaximized,
                        minimizable = false,
                        maximizable = false,
                        closeEnabled = false,
                    ),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .win9xStartMenuShortcut { taskbarState.toggleStartMenu() }
                .win9xPointerHoverIcon(Win9xTheme.pointerScheme.arrow)
                .background(Win9xTheme.colorScheme.desktop),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                windowOrder.forEach { windowId ->
                    key(windowId) {
                        when (windowId) {
                        WindowIdMain -> if (showMainWindow) {
                            DesktopWindow(
                                title = "Win9x theme for Jetpack Compose - Component Overview",
                                onCloseRequested = { closeWindow(WindowIdMain) },
                                onActivate = { bringToFront(WindowIdMain) },
                                state = mainWindowState,
                                isActive = activeWindowId == WindowIdMain,
                                resizable = resizable,
                                minimizable = minimizable,
                                maximizable = maximizable,
                                closeEnabled = closeEnabled,
                                showSizeGrip = showSizeGrip,
                                minSize = DpSize(320.dp, 220.dp),
                                onKeyEvent = { event ->
                                    if (event.type == KeyEventType.KeyDown && event.key == Key.F1) {
                                        openWindow(WindowIdAbout)
                                        true
                                    } else {
                                        false
                                    }
                                },
                                icon = if (showIcon) {
                                    { IcoImage(Res.ico.directory_open, null) }
                                } else {
                                    null
                                },
                                menuBar = {
                                    MenuBar {
                                        menu(title = "Window", mnemonic = 'W') { state ->
                                            MenuItemCheckBox(
                                                label = "Resizable",
                                                mnemonic = 'R',
                                                modifier = Modifier.menuItem("resizable"),
                                                selected = state.selectedItem == "resizable",
                                                checked = resizable,
                                                onCheckChanged = { resizable = it },
                                            )
                                            MenuItemCheckBox(
                                                label = "Minimizable",
                                                mnemonic = 'M',
                                                modifier = Modifier.menuItem("minimizable"),
                                                selected = state.selectedItem == "minimizable",
                                                checked = minimizable,
                                                onCheckChanged = { minimizable = it },
                                            )
                                            MenuItemCheckBox(
                                                label = "Maximizable",
                                                mnemonic = 'x',
                                                modifier = Modifier.menuItem("maximizable"),
                                                selected = state.selectedItem == "maximizable",
                                                checked = maximizable,
                                                onCheckChanged = { maximizable = it },
                                            )
                                            MenuItemCheckBox(
                                                label = "Close Enabled",
                                                mnemonic = 'C',
                                                modifier = Modifier.menuItem("closeEnabled"),
                                                selected = state.selectedItem == "closeEnabled",
                                                checked = closeEnabled,
                                                onCheckChanged = { closeEnabled = it },
                                            )
                                            MenuItemCheckBox(
                                                label = "Show Icon",
                                                mnemonic = 'I',
                                                modifier = Modifier.menuItem("showIcon"),
                                                selected = state.selectedItem == "showIcon",
                                                checked = showIcon,
                                                onCheckChanged = { showIcon = it },
                                            )
                                            MenuItemCheckBox(
                                                label = "Show Status Bar",
                                                mnemonic = 'S',
                                                modifier = Modifier.menuItem("showStatusBar"),
                                                selected = state.selectedItem == "showStatusBar",
                                                checked = showStatusBar,
                                                onCheckChanged = { showStatusBar = it },
                                            )
                                            MenuItemCheckBox(
                                                label = "Temporary Status Message",
                                                mnemonic = 'T',
                                                modifier = Modifier.menuItem("tempStatusMessage"),
                                                selected = state.selectedItem == "tempStatusMessage",
                                                checked = showTempStatusMessage,
                                                onCheckChanged = { showTempStatusMessage = it },
                                            )
                                            MenuItemCheckBox(
                                                label = "Show Size Grip",
                                                mnemonic = 'G',
                                                modifier = Modifier.menuItem("showSizeGrip"),
                                                selected = state.selectedItem == "showSizeGrip",
                                                checked = showSizeGrip,
                                                onCheckChanged = { showSizeGrip = it },
                                            )
                                            MenuItemDivider()
                                            MenuItemLabel(
                                                label = "Secondary Window (with ? Help)...",
                                                modifier = Modifier.menuItem("secondaryHelp"),
                                                selected = state.selectedItem == "secondaryHelp",
                                                onClick = { openWindow(WindowIdSecondaryHelp) },
                                            )
                                            MenuItemLabel(
                                                label = "Resizable Secondary Window...",
                                                modifier = Modifier.menuItem("resizableSecondary"),
                                                selected = state.selectedItem == "resizableSecondary",
                                                onClick = { openWindow(WindowIdResizableSecondary) },
                                            )
                                            MenuItemLabel(
                                                label = "Palette Window...",
                                                modifier = Modifier.menuItem("palette"),
                                                selected = state.selectedItem == "palette",
                                                onClick = { showPaletteWindow = true },
                                            )
                                            MenuItemLabel(
                                                label = "Close Disabled Window...",
                                                modifier = Modifier.menuItem("closeDisabled"),
                                                selected = state.selectedItem == "closeDisabled",
                                                onClick = { openWindow(WindowIdCloseDisabled) },
                                            )
                                            MenuItemDivider()
                                            MenuItemLabel(
                                                label = "DialogBox Window...",
                                                modifier = Modifier.menuItem("desktopDialogBox"),
                                                selected = state.selectedItem == "desktopDialogBox",
                                                onClick = { showDesktopDialogBox = true },
                                            )
                                            MenuItemLabel(
                                                label = "MessageBox Window...",
                                                modifier = Modifier.menuItem("desktopMessageBox"),
                                                selected = state.selectedItem == "desktopMessageBox",
                                                onClick = { showDesktopMessageBox = true },
                                            )
                                            MenuItemLabel(
                                                label = "PropertySheet Window...",
                                                modifier = Modifier.menuItem("desktopPropertySheet"),
                                                selected = state.selectedItem == "desktopPropertySheet",
                                                onClick = { showDesktopPropertySheet = true },
                                            )
                                            MenuItemLabel(
                                                label = "Wizard Window...",
                                                modifier = Modifier.menuItem("desktopWizard"),
                                                selected = state.selectedItem == "desktopWizard",
                                                onClick = { showDesktopWizard = true },
                                            )
                                            MenuItemLabel(
                                                label = "MDI Workspace Window...",
                                                modifier = Modifier.menuItem("mdiWorkspace"),
                                                selected = state.selectedItem == "mdiWorkspace",
                                                onClick = { openWindow(WindowIdMdi) },
                                            )
                                            MenuItemLabel(
                                                label = "Shell Demo Window...",
                                                modifier = Modifier.menuItem("shellDemo"),
                                                selected = state.selectedItem == "shellDemo",
                                                onClick = { openWindow(WindowIdShellDemo) },
                                            )
                                        }

                                        menu(title = "Scheme", mnemonic = 'S') { state ->
                                            schemes.forEachIndexed { index, (name, _) ->
                                                val key = "scheme_$index"
                                                MenuItemOptionButton(
                                                    label = name,
                                                    modifier = Modifier.menuItem(key),
                                                    selected = state.selectedItem == key,
                                                    checked = selectedSchemeIndex == index,
                                                    onCheckChanged = { if (it) selectedSchemeIndex = index },
                                                )
                                            }
                                        }

                                        menu(title = "Pointers", mnemonic = 'P') { state ->
                                            pointerSchemes.forEachIndexed { index, (name, _) ->
                                                val key = "pointer_$index"
                                                MenuItemOptionButton(
                                                    label = name,
                                                    modifier = Modifier.menuItem(key),
                                                    selected = state.selectedItem == key,
                                                    checked = selectedPointerSchemeIndex == index,
                                                    onCheckChanged = { if (it) selectedPointerSchemeIndex = index },
                                                )
                                            }
                                        }

                                        menu(title = "Sounds", mnemonic = 'o') { state ->
                                            soundSchemes.forEachIndexed { index, (name, _) ->
                                                val key = "sound_$index"
                                                MenuItemOptionButton(
                                                    label = name,
                                                    modifier = Modifier.menuItem(key),
                                                    selected = state.selectedItem == key,
                                                    checked = !soundMuted && selectedSoundSchemeIndex == index,
                                                    onCheckChanged = {
                                                        if (it) {
                                                            soundMuted = false
                                                            selectedSoundSchemeIndex = index
                                                        }
                                                    },
                                                )
                                            }
                                        }

                                        menu(title = "Help", mnemonic = 'H') { state ->
                                            MenuItemLabel(
                                                label = "About",
                                                mnemonic = 'A',
                                                shortcut = "F1",
                                                modifier = Modifier.menuItem("about"),
                                                selected = state.selectedItem == "about",
                                                onClick = { openWindow(WindowIdAbout) },
                                            )
                                        }
                                    }
                                },
                                statusBarMessage = if (showTempStatusMessage) {
                                    "Temporary single-pane status message — uncheck in Window menu to restore panes."
                                } else {
                                    null
                                },
                                statusBar = if (showStatusBar) {
                                    {
                                        segment(weight = 1f) {
                                            Text("Ready")
                                        }
                                        segment {
                                            Text("CAPS")
                                        }
                                    }
                                } else {
                                    null
                                },
                                content = {
                                    Overview(
                                        onOpenMdiWorkspace = { openWindow(WindowIdMdi) },
                                        onOpenShellDemo = { openWindow(WindowIdShellDemo) },
                                    )
                                },
                            )
                        }

                        WindowIdAbout -> if (showAboutDialog) {
                            DesktopWindow(
                                title = "About",
                                style = WindowStyle.Secondary,
                                isActive = activeWindowId == WindowIdAbout,
                                onActivate = { bringToFront(WindowIdAbout) },
                                onCloseRequested = { closeWindow(WindowIdAbout) },
                                state = aboutWindowState,
                            ) {
                                Column(
                                    modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text("Win9x Theme for Jetpack Compose")
                                    Text("by Nick Assendelft")
                                }
                            }
                        }

                        WindowIdSecondaryHelp -> if (showSecondaryHelpWindow) {
                            var helpClicks by remember { mutableIntStateOf(0) }
                            DesktopWindow(
                                title = "Secondary Window with Help",
                                style = WindowStyle.Secondary,
                                isActive = activeWindowId == WindowIdSecondaryHelp,
                                onActivate = { bringToFront(WindowIdSecondaryHelp) },
                                onHelpRequested = { helpClicks++ },
                                onCloseRequested = { closeWindow(WindowIdSecondaryHelp) },
                                state = secondaryHelpWindowState,
                            ) {
                                Column(
                                    modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text("Click the ? button in the title bar.")
                                    Text("What's This? clicks: $helpClicks")
                                    Button(onClick = { closeWindow(WindowIdSecondaryHelp) }) {
                                        Text("OK")
                                    }
                                }
                            }
                        }

                        WindowIdResizableSecondary -> if (showResizableSecondaryWindow) {
                            DesktopWindow(
                                title = "Resizable Secondary Window",
                                style = WindowStyle.Secondary,
                                isActive = activeWindowId == WindowIdResizableSecondary,
                                onActivate = { bringToFront(WindowIdResizableSecondary) },
                                resizable = true,
                                onCloseRequested = { closeWindow(WindowIdResizableSecondary) },
                                state = resizableSecondaryWindowState,
                            ) {
                                Column(
                                    modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text("Resizable secondary window without a status bar.")
                                    Text("Drag any edge or the lower-right size grip.")
                                }
                            }
                        }

                        WindowIdCloseDisabled -> if (showCloseDisabledWindow) {
                            DesktopWindow(
                                title = "Close Disabled Window",
                                style = WindowStyle.Secondary,
                                isActive = activeWindowId == WindowIdCloseDisabled,
                                onActivate = { bringToFront(WindowIdCloseDisabled) },
                                closeEnabled = false,
                                onCloseRequested = { closeWindow(WindowIdCloseDisabled) },
                                state = closeDisabledWindowState,
                            ) {
                                Column(
                                    modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text("Close button and Alt+F4 are disabled.")
                                    Button(onClick = { closeWindow(WindowIdCloseDisabled) }) {
                                        Text("Dismiss")
                                    }
                                }
                            }
                        }

                        WindowIdMdi -> if (showMdiWorkspaceWindow) {
                            val (mdiState, onNewDocument) = rememberDemoMdiState()
                            val maximizedTitle = mdiState.maximizedChild?.title
                            DesktopWindow(
                                title = if (maximizedTitle != null) "MDI Workspace - [$maximizedTitle]" else "MDI Workspace",
                                icon = { IcoImage(Res.ico.directory_open, null) },
                                isActive = activeWindowId == WindowIdMdi,
                                onActivate = { bringToFront(WindowIdMdi) },
                                onCloseRequested = { closeWindow(WindowIdMdi) },
                                state = mdiWindowState,
                                menuBar = {
                                    MdiDemoMenuBar(
                                        mdiState = mdiState,
                                        onNewDocument = onNewDocument,
                                        onCloseWorkspace = { closeWindow(WindowIdMdi) },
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

                        WindowIdShellDemo -> if (showShellDemoWindow) {
                            DesktopWindow(
                                title = "Windows 9x Shell Demo (Taskbar & Start Menu)",
                                icon = {
                                    Image(
                                        painter = rememberVectorPainter(Win9xShellIcons.WindowsFlag),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                isActive = activeWindowId == WindowIdShellDemo,
                                onActivate = { bringToFront(WindowIdShellDemo) },
                                onCloseRequested = { closeWindow(WindowIdShellDemo) },
                                state = shellDemoWindowState,
                            ) {
                                ShellDemoContent(
                                    onCloseRequested = { closeWindow(WindowIdShellDemo) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                    }
                }

                if (showPaletteWindow) {
                    var alwaysOnTop by remember { mutableStateOf(true) }
                    PaletteWindow(
                        title = "Palette",
                        resizable = true,
                        alwaysOnTop = alwaysOnTop,
                        onAlwaysOnTopChange = { alwaysOnTop = it },
                        onCloseRequest = { showPaletteWindow = false },
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("Compact palette title bar")
                            Text("Drag anywhere; right-click title bar for Always on Top")
                            Text(if (alwaysOnTop) "Always on Top: Enabled" else "Always on Top: Disabled")
                        }
                    }
                }

                if (showDesktopDialogBox) {
                    var unfolded by remember { mutableStateOf(false) }
                    DialogBox(
                        title = "DialogBox Window",
                        onDismissRequest = { showDesktopDialogBox = false },
                        buttonPlacement = DialogButtonPlacement.Trailing,
                        onDefaultAction = { showDesktopDialogBox = false },
                        unfolded = unfolded,
                        unfoldedContent = {
                            Text("Additional unfolded options appear below an etched divider.")
                        },
                        buttons = {
                            Button(
                                onClick = { showDesktopDialogBox = false },
                                isDefault = true,
                            ) { Text("OK") }
                            Button(
                                onClick = { showDesktopDialogBox = false },
                            ) { Text("Cancel") }
                            DialogUnfoldButton(
                                label = "Details",
                                unfolded = unfolded,
                                onToggle = { unfolded = it },
                            )
                        },
                    ) {
                        Text("Modal DialogBox with Enter/Esc routing, draggable title bar, and progressive disclosure.")
                    }
                }

                if (showDesktopMessageBox) {
                    MessageBox(
                        title = "Confirm Action",
                        message = "Save changes before closing the document?",
                        icon = MessageBoxIcon.Warning,
                        buttons = MessageBoxButtons.YesNoCancel,
                        onResult = { showDesktopMessageBox = false },
                    )
                }

                if (showDesktopPropertySheet) {
                    var committedAutoSave by remember { mutableStateOf(true) }
                    var draftAutoSave by remember { mutableStateOf(committedAutoSave) }
                    val helpController = rememberContextHelpController()
                    PropertySheet(
                        objectName = "Workspace",
                        pages = listOf(
                            PropertySheetPage(title = "General", mnemonic = 'G') {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Checkbox(
                                        checked = draftAutoSave,
                                        onCheckChange = { draftAutoSave = it },
                                        modifier = Modifier.contextHelp("Automatically saves open documents every 5 minutes."),
                                        label = { Text("Enable auto-save") },
                                    )
                                    Text("Click ? in the title bar or right-click the checkbox for contextual help.")
                                }
                            },
                            PropertySheetPage(title = "Advanced", mnemonic = 'v') {
                                Text("Advanced workspace settings.")
                            },
                        ),
                        hasChanges = draftAutoSave != committedAutoSave,
                        onApply = { committedAutoSave = draftAutoSave },
                        onOk = {
                            committedAutoSave = draftAutoSave
                            showDesktopPropertySheet = false
                        },
                        onCancel = { showDesktopPropertySheet = false },
                        contextHelpController = helpController,
                    )
                }

                if (showDesktopWizard) {
                    Wizard(
                        title = "Setup Wizard",
                        steps = listOf(
                            WizardStep(title = "Welcome") {
                                Text("This wizard guides you through configuring a sample component.")
                            },
                            WizardStep(title = "Confirmation") {
                                Text("Click Finish to complete setup, or Back to review.")
                            },
                        ),
                        onFinish = { showDesktopWizard = false },
                        onCancel = { showDesktopWizard = false },
                    )
                }

                if (showShutDownDialog) {
                    MessageBox(
                        title = "Shut Down Windows",
                        message = "Close all open windows on the desktop?",
                        icon = MessageBoxIcon.Warning,
                        buttons = MessageBoxButtons.YesNo,
                        onResult = { result ->
                            showShutDownDialog = false
                            if (result == MessageBoxResult.Yes) {
                                showMainWindow = false
                                showMdiWorkspaceWindow = false
                                showShellDemoWindow = false
                                showAboutDialog = false
                                showSecondaryHelpWindow = false
                                showResizableSecondaryWindow = false
                                showCloseDisabledWindow = false
                                showPaletteWindow = false
                                windowOrder.clear()
                            }
                        },
                    )
                }
            }

            Taskbar(
                state = taskbarState,
                items = taskbarItems,
                shellStyle = shellStyleOverride ?: defaultWin9xShellStyle(),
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
                    val id = item.id as String
                    stateFor(id)?.let {
                        it.isMinimized = false
                        it.isMaximized = true
                    }
                    bringToFront(id)
                },
                onTaskClose = { item ->
                    closeWindow(item.id as String)
                },
                quickLaunch = {
                    ToolbarButton(
                        onClick = {
                            val openStates = listOfNotNull(
                                mainWindowState.takeIf { showMainWindow },
                                mdiWindowState.takeIf { showMdiWorkspaceWindow },
                                shellDemoWindowState.takeIf { showShellDemoWindow },
                            )
                            val anyVisible = openStates.any { !it.isMinimized }
                            openStates.forEach { it.isMinimized = anyVisible }
                        },
                        tooltip = "Show Desktop",
                    ) {
                        ToolbarIcon(Win9xShellIcons.ShowDesktop, contentDescription = "Show Desktop")
                    }
                    ToolbarButton(
                        onClick = { openWindow(WindowIdMain) },
                        tooltip = "Component Overview",
                    ) {
                        IcoImage(
                            Res.ico.directory_open,
                            contentDescription = "Component Overview",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    ToolbarButton(
                        onClick = { openWindow(WindowIdMdi) },
                        tooltip = "MDI Workspace",
                    ) {
                        ToolbarIcon(Win9xShellIcons.Window, contentDescription = "MDI Workspace")
                    }
                },
                trayIcons = {
                    val isEffectivelyMuted = soundMuted || selectedSoundSchemeIndex == soundSchemes.lastIndex
                    TooltipBox(
                        tooltip = if (isEffectivelyMuted) "Volume (Muted)" else "Volume (${soundSchemes[selectedSoundSchemeIndex].first})",
                    ) {
                        Image(
                            painter = rememberVectorPainter(
                                if (isEffectivelyMuted) Win9xShellIcons.VolumeMuted else Win9xShellIcons.Volume,
                            ),
                            contentDescription = if (isEffectivelyMuted) "Volume Muted" else "Volume",
                            modifier = Modifier
                                .size(16.dp)
                                .clickable {
                                    if (selectedSoundSchemeIndex == soundSchemes.lastIndex) {
                                        selectedSoundSchemeIndex = 0
                                        soundMuted = false
                                    } else {
                                        soundMuted = !soundMuted
                                    }
                                },
                        )
                    }
                },
                startMenu = { state ->
                    cascadeMenu("start_programs") {
                        cascadeMenu("start_accessories") {
                            MenuItemLabel(
                                label = "Secondary Window (Help)...",
                                modifier = Modifier.menuItem("acc_help"),
                                selected = state.selectedItem == "acc_help",
                                onClick = { openWindow(WindowIdSecondaryHelp) },
                            )
                            MenuItemLabel(
                                label = "Resizable Secondary...",
                                modifier = Modifier.menuItem("acc_resizable"),
                                selected = state.selectedItem == "acc_resizable",
                                onClick = { openWindow(WindowIdResizableSecondary) },
                            )
                            MenuItemLabel(
                                label = "Palette Window...",
                                modifier = Modifier.menuItem("acc_palette"),
                                selected = state.selectedItem == "acc_palette",
                                onClick = { showPaletteWindow = true },
                            )
                            MenuItemDivider()
                            MenuItemLabel(
                                label = "DialogBox...",
                                modifier = Modifier.menuItem("acc_dialog"),
                                selected = state.selectedItem == "acc_dialog",
                                onClick = { showDesktopDialogBox = true },
                            )
                            MenuItemLabel(
                                label = "MessageBox...",
                                modifier = Modifier.menuItem("acc_msgbox"),
                                selected = state.selectedItem == "acc_msgbox",
                                onClick = { showDesktopMessageBox = true },
                            )
                            MenuItemLabel(
                                label = "PropertySheet...",
                                modifier = Modifier.menuItem("acc_propsheet"),
                                selected = state.selectedItem == "acc_propsheet",
                                onClick = { showDesktopPropertySheet = true },
                            )
                            MenuItemLabel(
                                label = "Setup Wizard...",
                                modifier = Modifier.menuItem("acc_wizard"),
                                selected = state.selectedItem == "acc_wizard",
                                onClick = { showDesktopWizard = true },
                            )
                        }
                        MenuItemCascade(
                            label = "Accessories",
                            mnemonic = 'A',
                            leadingIcon = {
                                Image(
                                    painter = rememberVectorPainter(Win9xShellIcons.Folder),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.menuItem("prog_accessories", cascadeMenuId = "start_accessories"),
                            selected = state.selectedItem == "prog_accessories",
                        )
                        MenuItemDivider()
                        MenuItemLabel(
                            label = "Component Overview",
                            mnemonic = 'C',
                            leadingIcon = {
                                IcoImage(Res.ico.directory_open, null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.menuItem("prog_overview"),
                            selected = state.selectedItem == "prog_overview",
                            onClick = { openWindow(WindowIdMain) },
                        )
                        MenuItemLabel(
                            label = "MDI Workspace",
                            mnemonic = 'M',
                            leadingIcon = {
                                Image(
                                    painter = rememberVectorPainter(Win9xShellIcons.Window),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.menuItem("prog_mdi"),
                            selected = state.selectedItem == "prog_mdi",
                            onClick = { openWindow(WindowIdMdi) },
                        )
                    }

                    cascadeMenu("start_settings") {
                        cascadeMenu("settings_color_scheme") {
                            schemes.forEachIndexed { index, (name, _) ->
                                val key = "start_scheme_$index"
                                MenuItemOptionButton(
                                    label = name,
                                    modifier = Modifier.menuItem(key),
                                    selected = state.selectedItem == key,
                                    checked = selectedSchemeIndex == index,
                                    onCheckChanged = { if (it) selectedSchemeIndex = index },
                                )
                            }
                        }
                        cascadeMenu("settings_pointer_scheme") {
                            pointerSchemes.forEachIndexed { index, (name, _) ->
                                val key = "start_pointer_$index"
                                MenuItemOptionButton(
                                    label = name,
                                    modifier = Modifier.menuItem(key),
                                    selected = state.selectedItem == key,
                                    checked = selectedPointerSchemeIndex == index,
                                    onCheckChanged = { if (it) selectedPointerSchemeIndex = index },
                                )
                            }
                        }
                        cascadeMenu("settings_sound_scheme") {
                            soundSchemes.forEachIndexed { index, (name, _) ->
                                val key = "start_sound_$index"
                                MenuItemOptionButton(
                                    label = name,
                                    modifier = Modifier.menuItem(key),
                                    selected = state.selectedItem == key,
                                    checked = !soundMuted && selectedSoundSchemeIndex == index,
                                    onCheckChanged = {
                                        if (it) {
                                            soundMuted = false
                                            selectedSoundSchemeIndex = index
                                        }
                                    },
                                )
                            }
                        }
                        cascadeMenu("settings_shell_style") {
                            val shellStyles = listOf(
                                "Auto (Follow Scheme)" to null,
                                "Windows 95" to Win9xShellStyle.Windows95,
                                "Windows 98" to Win9xShellStyle.Windows98,
                            )
                            shellStyles.forEachIndexed { index, (name, style) ->
                                val key = "start_shell_style_$index"
                                MenuItemOptionButton(
                                    label = name,
                                    modifier = Modifier.menuItem(key),
                                    selected = state.selectedItem == key,
                                    checked = shellStyleOverride == style,
                                    onCheckChanged = { if (it) shellStyleOverride = style },
                                )
                            }
                        }
                        MenuItemCascade(
                            label = "Color Scheme",
                            mnemonic = 'C',
                            modifier = Modifier.menuItem("settings_color", cascadeMenuId = "settings_color_scheme"),
                            selected = state.selectedItem == "settings_color",
                        )
                        MenuItemCascade(
                            label = "Mouse Pointers",
                            mnemonic = 'M',
                            modifier = Modifier.menuItem("settings_pointers", cascadeMenuId = "settings_pointer_scheme"),
                            selected = state.selectedItem == "settings_pointers",
                        )
                        MenuItemCascade(
                            label = "Sound Scheme",
                            mnemonic = 'S',
                            modifier = Modifier.menuItem("settings_sounds", cascadeMenuId = "settings_sound_scheme"),
                            selected = state.selectedItem == "settings_sounds",
                        )
                        MenuItemCascade(
                            label = "Shell Style",
                            mnemonic = 'h',
                            modifier = Modifier.menuItem("settings_shell", cascadeMenuId = "settings_shell_style"),
                            selected = state.selectedItem == "settings_shell",
                        )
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
                        modifier = Modifier.menuItem("start_programs_item", cascadeMenuId = "start_programs"),
                        selected = state.selectedItem == "start_programs_item",
                    )
                    StartMenuCascadeItem(
                        label = "Settings",
                        mnemonic = 'S',
                        icon = {
                            Image(
                                painter = rememberVectorPainter(Win9xShellIcons.Settings),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        modifier = Modifier.menuItem("start_settings_item", cascadeMenuId = "start_settings"),
                        selected = state.selectedItem == "start_settings_item",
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
                        modifier = Modifier.menuItem("start_help"),
                        selected = state.selectedItem == "start_help",
                        onClick = { openWindow(WindowIdAbout) },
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
                        modifier = Modifier.menuItem("start_shutdown"),
                        selected = state.selectedItem == "start_shutdown",
                        onClick = { showShutDownDialog = true },
                    )
                },
                taskbarContextMenu = { state, _ ->
                    MenuItemLabel(
                        label = "Minimize All Windows",
                        mnemonic = 'M',
                        modifier = Modifier.menuItem("tb_min_all"),
                        selected = state.selectedItem == "tb_min_all",
                        onClick = {
                            if (showMainWindow) mainWindowState.isMinimized = true
                            if (showMdiWorkspaceWindow) mdiWindowState.isMinimized = true
                            if (showShellDemoWindow) shellDemoWindowState.isMinimized = true
                        },
                    )
                    MenuItemLabel(
                        label = "Restore All Windows",
                        mnemonic = 'R',
                        modifier = Modifier.menuItem("tb_restore_all"),
                        selected = state.selectedItem == "tb_restore_all",
                        onClick = {
                            if (showMainWindow) mainWindowState.isMinimized = false
                            if (showMdiWorkspaceWindow) mdiWindowState.isMinimized = false
                            if (showShellDemoWindow) shellDemoWindowState.isMinimized = false
                        },
                    )
                    MenuItemDivider()
                    MenuItemLabel(
                        label = "Component Overview",
                        mnemonic = 'C',
                        modifier = Modifier.menuItem("tb_open_overview"),
                        selected = state.selectedItem == "tb_open_overview",
                        onClick = { openWindow(WindowIdMain) },
                    )
                },
            )
        }
    }
}
