import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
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
import nl.ncaj.theme.win9x.controls.DialogBox
import nl.ncaj.theme.win9x.controls.DialogButtonPlacement
import nl.ncaj.theme.win9x.controls.DialogUnfoldButton
import nl.ncaj.theme.win9x.controls.MenuBar
import nl.ncaj.theme.win9x.controls.MenuItemCheckBox
import nl.ncaj.theme.win9x.controls.MenuItemDivider
import nl.ncaj.theme.win9x.controls.MenuItemLabel
import nl.ncaj.theme.win9x.controls.MenuItemOptionButton
import nl.ncaj.theme.win9x.controls.MessageBox
import nl.ncaj.theme.win9x.controls.MessageBoxButtons
import nl.ncaj.theme.win9x.controls.MessageBoxIcon
import nl.ncaj.theme.win9x.controls.PaletteWindow
import nl.ncaj.theme.win9x.controls.PropertySheet
import nl.ncaj.theme.win9x.controls.PropertySheetPage
import nl.ncaj.theme.win9x.controls.Text
import nl.ncaj.theme.win9x.controls.WindowStyle
import nl.ncaj.theme.win9x.controls.Wizard
import nl.ncaj.theme.win9x.controls.WizardStep
import nl.ncaj.theme.win9x.controls.contextHelp
import nl.ncaj.theme.win9x.controls.rememberContextHelpController
import nl.ncaj.theme.win9x.controls.rememberDesktopWindowState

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

    Win9xTheme(
        colorScheme = schemes[selectedSchemeIndex].second,
        pointerScheme = pointerSchemes[selectedPointerSchemeIndex].second,
        soundScheme = soundSchemes[selectedSoundSchemeIndex].second,
    ) {
        var showMainWindow by remember { mutableStateOf(true) }
        val mainWindowState = rememberDesktopWindowState(initialSize = DpSize(675.dp, 600.dp))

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

        val hasSecondaryOpen = showAboutDialog ||
            showSecondaryHelpWindow ||
            showResizableSecondaryWindow ||
            showCloseDisabledWindow ||
            showDesktopDialogBox ||
            showDesktopMessageBox ||
            showDesktopPropertySheet ||
            showDesktopWizard ||
            showMdiWorkspaceWindow

        Box(
            modifier = Modifier
                .fillMaxSize()
                .win9xPointerHoverIcon(Win9xTheme.pointerScheme.arrow)
                .background(Win9xTheme.colorScheme.desktop),
        ) {
            if (showMainWindow) {
                DesktopWindow(
                    title = "Win9x theme for Jetpack Compose - Component Overview",
                    onCloseRequested = { showMainWindow = false },
                    state = mainWindowState,
                    isActive = !hasSecondaryOpen,
                    resizable = resizable,
                    minimizable = minimizable,
                    maximizable = maximizable,
                    closeEnabled = closeEnabled,
                    showSizeGrip = showSizeGrip,
                    minSize = DpSize(320.dp, 220.dp),
                    onKeyEvent = { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.F1) {
                            showAboutDialog = true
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
                                    onClick = { showSecondaryHelpWindow = true },
                                )
                                MenuItemLabel(
                                    label = "Resizable Secondary Window...",
                                    modifier = Modifier.menuItem("resizableSecondary"),
                                    selected = state.selectedItem == "resizableSecondary",
                                    onClick = { showResizableSecondaryWindow = true },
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
                                    onClick = { showCloseDisabledWindow = true },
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
                                    onClick = { showMdiWorkspaceWindow = true },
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
                                        checked = selectedSoundSchemeIndex == index,
                                        onCheckChanged = { if (it) selectedSoundSchemeIndex = index },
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
                                    onClick = { showAboutDialog = true },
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
                            onOpenMdiWorkspace = { showMdiWorkspaceWindow = true },
                        )
                    },
                )

                if (mainWindowState.isMinimized) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                    ) {
                        Button(onClick = { mainWindowState.isMinimized = false }) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                IcoImage(
                                    Res.ico.directory_open,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text("Component Overview (Minimized)")
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    Button(
                        onClick = {
                            mainWindowState.isMinimized = false
                            showMainWindow = true
                        },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            IcoImage(
                                Res.ico.directory_open,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Text("Reopen Component Overview")
                        }
                    }
                }
            }

            if (showAboutDialog) {
                DesktopWindow(
                    title = "About",
                    style = WindowStyle.Secondary,
                    onCloseRequested = { showAboutDialog = false },
                    state = rememberDesktopWindowState(initialSize = DpSize(500.dp, 200.dp)),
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

            if (showSecondaryHelpWindow) {
                var helpClicks by remember { mutableIntStateOf(0) }
                DesktopWindow(
                    title = "Secondary Window with Help",
                    style = WindowStyle.Secondary,
                    onHelpRequested = { helpClicks++ },
                    onCloseRequested = { showSecondaryHelpWindow = false },
                    state = rememberDesktopWindowState(initialSize = DpSize(340.dp, 160.dp)),
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Click the ? button in the title bar.")
                        Text("What's This? clicks: $helpClicks")
                        Button(onClick = { showSecondaryHelpWindow = false }) {
                            Text("OK")
                        }
                    }
                }
            }

            if (showResizableSecondaryWindow) {
                DesktopWindow(
                    title = "Resizable Secondary Window",
                    style = WindowStyle.Secondary,
                    resizable = true,
                    onCloseRequested = { showResizableSecondaryWindow = false },
                    state = rememberDesktopWindowState(initialSize = DpSize(340.dp, 180.dp)),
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

            if (showCloseDisabledWindow) {
                DesktopWindow(
                    title = "Close Disabled Window",
                    style = WindowStyle.Secondary,
                    closeEnabled = false,
                    onCloseRequested = { showCloseDisabledWindow = false },
                    state = rememberDesktopWindowState(initialSize = DpSize(320.dp, 150.dp)),
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Close button and Alt+F4 are disabled.")
                        Button(onClick = { showCloseDisabledWindow = false }) {
                            Text("Dismiss")
                        }
                    }
                }
            }

            if (showMdiWorkspaceWindow) {
                val (mdiState, onNewDocument) = rememberDemoMdiState()
                val maximizedTitle = mdiState.maximizedChild?.title
                DesktopWindow(
                    title = if (maximizedTitle != null) "MDI Workspace - [$maximizedTitle]" else "MDI Workspace",
                    icon = { IcoImage(Res.ico.directory_open, null) },
                    onCloseRequested = { showMdiWorkspaceWindow = false },
                    state = rememberDesktopWindowState(initialSize = DpSize(560.dp, 420.dp)),
                    menuBar = {
                        MdiDemoMenuBar(
                            mdiState = mdiState,
                            onNewDocument = onNewDocument,
                            onCloseWorkspace = { showMdiWorkspaceWindow = false },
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
