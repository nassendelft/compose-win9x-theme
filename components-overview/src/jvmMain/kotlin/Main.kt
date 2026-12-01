import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import nl.ncaj.compose.resource.ico.IcoImage
import nl.ncaj.theme.win9x.Overview
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.components_overview.generated.resources.Res
import nl.ncaj.theme.win9x.components_overview.generated.resources.ico
import nl.ncaj.theme.win9x.controls.Button
import nl.ncaj.theme.win9x.controls.MenuBar
import nl.ncaj.theme.win9x.controls.MenuItemCheckBox
import nl.ncaj.theme.win9x.controls.MenuItemDivider
import nl.ncaj.theme.win9x.controls.MenuItemLabel
import nl.ncaj.theme.win9x.controls.Text
import nl.ncaj.theme.win9x.controls.TextDefaults
import nl.ncaj.theme.win9x.controls.Window
import nl.ncaj.theme.win9x.controls.WindowStyle
import org.jetbrains.compose.resources.ExperimentalResourceApi

private enum class OverviewMenuKey {
    Window,
    Help,
}

@OptIn(ExperimentalResourceApi::class)
fun main() = application {
    Win9xTheme {
        var resizable by remember { mutableStateOf(true) }
        var minimizable by remember { mutableStateOf(true) }
        var maximizable by remember { mutableStateOf(true) }
        var closeEnabled by remember { mutableStateOf(true) }
        var showIcon by remember { mutableStateOf(true) }
        var showStatusBar by remember { mutableStateOf(true) }
        var showSizeGrip by remember { mutableStateOf(true) }

        var showAboutDialog by remember { mutableStateOf(false) }
        var showSecondaryHelpWindow by remember { mutableStateOf(false) }
        var showResizableSecondaryWindow by remember { mutableStateOf(false) }
        var showPaletteWindow by remember { mutableStateOf(false) }
        var showCloseDisabledWindow by remember { mutableStateOf(false) }

        Window(
            title = "Win9x theme for Jetpack Compose - Component Overview",
            icon = if (showIcon) {
                { IcoImage(Res.ico.directory_open, null) }
            } else {
                null
            },
            onCloseRequested = ::exitApplication,
            resizable = resizable,
            minimizable = minimizable,
            maximizable = maximizable,
            closeEnabled = closeEnabled,
            showSizeGrip = showSizeGrip,
            windowState = rememberWindowState(size = DpSize(675.dp, 600.dp)),
            menuBar = {
                var selectedMenu by remember { mutableStateOf<Any?>(null) }
                var hoveredMenu by remember { mutableStateOf<OverviewMenuKey?>(null) }

                MenuBar(
                    selectedMenu = selectedMenu,
                    onMenuSelected = { selectedMenu = it },
                    menu = { state ->
                        when (selectedMenu) {
                            OverviewMenuKey.Window -> {
                                MenuItemCheckBox(
                                    label = "Resizable",
                                    modifier = Modifier.menuItem("resizable"),
                                    selected = state.selectedItem == "resizable",
                                    checked = resizable,
                                    onCheckChanged = {
                                        resizable = it
                                        selectedMenu = null
                                    },
                                )
                                MenuItemCheckBox(
                                    label = "Minimizable",
                                    modifier = Modifier.menuItem("minimizable"),
                                    selected = state.selectedItem == "minimizable",
                                    checked = minimizable,
                                    onCheckChanged = {
                                        minimizable = it
                                        selectedMenu = null
                                    },
                                )
                                MenuItemCheckBox(
                                    label = "Maximizable",
                                    modifier = Modifier.menuItem("maximizable"),
                                    selected = state.selectedItem == "maximizable",
                                    checked = maximizable,
                                    onCheckChanged = {
                                        maximizable = it
                                        selectedMenu = null
                                    },
                                )
                                MenuItemCheckBox(
                                    label = "Close Enabled",
                                    modifier = Modifier.menuItem("closeEnabled"),
                                    selected = state.selectedItem == "closeEnabled",
                                    checked = closeEnabled,
                                    onCheckChanged = {
                                        closeEnabled = it
                                        selectedMenu = null
                                    },
                                )
                                MenuItemCheckBox(
                                    label = "Show Icon",
                                    modifier = Modifier.menuItem("showIcon"),
                                    selected = state.selectedItem == "showIcon",
                                    checked = showIcon,
                                    onCheckChanged = {
                                        showIcon = it
                                        selectedMenu = null
                                    },
                                )
                                MenuItemCheckBox(
                                    label = "Show Status Bar",
                                    modifier = Modifier.menuItem("showStatusBar"),
                                    selected = state.selectedItem == "showStatusBar",
                                    checked = showStatusBar,
                                    onCheckChanged = {
                                        showStatusBar = it
                                        selectedMenu = null
                                    },
                                )
                                MenuItemCheckBox(
                                    label = "Show Size Grip",
                                    modifier = Modifier.menuItem("showSizeGrip"),
                                    selected = state.selectedItem == "showSizeGrip",
                                    checked = showSizeGrip,
                                    onCheckChanged = {
                                        showSizeGrip = it
                                        selectedMenu = null
                                    },
                                )
                                MenuItemDivider()
                                MenuItemLabel(
                                    label = "Secondary Window (with ? Help)...",
                                    modifier = Modifier.menuItem("secondaryHelp"),
                                    selected = state.selectedItem == "secondaryHelp",
                                ) {
                                    showSecondaryHelpWindow = true
                                    selectedMenu = null
                                }
                                MenuItemLabel(
                                    label = "Resizable Secondary Window...",
                                    modifier = Modifier.menuItem("resizableSecondary"),
                                    selected = state.selectedItem == "resizableSecondary",
                                ) {
                                    showResizableSecondaryWindow = true
                                    selectedMenu = null
                                }
                                MenuItemLabel(
                                    label = "Palette Window...",
                                    modifier = Modifier.menuItem("palette"),
                                    selected = state.selectedItem == "palette",
                                ) {
                                    showPaletteWindow = true
                                    selectedMenu = null
                                }
                                MenuItemLabel(
                                    label = "Close Disabled Window...",
                                    modifier = Modifier.menuItem("closeDisabled"),
                                    selected = state.selectedItem == "closeDisabled",
                                ) {
                                    showCloseDisabledWindow = true
                                    selectedMenu = null
                                }
                            }

                            OverviewMenuKey.Help -> {
                                MenuItemLabel(
                                    label = "About",
                                    modifier = Modifier.menuItem("about"),
                                    selected = state.selectedItem == "about",
                                ) {
                                    showAboutDialog = true
                                    selectedMenu = null
                                }
                            }
                        }
                    },
                ) {
                    val windowSelected = hoveredMenu == OverviewMenuKey.Window || selectedMenu == OverviewMenuKey.Window
                    Text(
                        text = "Window",
                        modifier = Modifier.menuBarItem(
                            key = OverviewMenuKey.Window,
                            selected = windowSelected,
                            onSelectionChanged = { hovered ->
                                hoveredMenu = if (hovered) OverviewMenuKey.Window else if (hoveredMenu == OverviewMenuKey.Window) null else hoveredMenu
                            },
                        ),
                        style = TextDefaults.style(selected = windowSelected).copy(fontSize = 12.sp),
                    )
                    val helpSelected = hoveredMenu == OverviewMenuKey.Help || selectedMenu == OverviewMenuKey.Help
                    Text(
                        text = "Help",
                        modifier = Modifier.menuBarItem(
                            key = OverviewMenuKey.Help,
                            selected = helpSelected,
                            onSelectionChanged = { hovered ->
                                hoveredMenu = if (hovered) OverviewMenuKey.Help else if (hoveredMenu == OverviewMenuKey.Help) null else hoveredMenu
                            },
                        ),
                        style = TextDefaults.style(selected = helpSelected).copy(fontSize = 12.sp),
                    )
                }
            },
            statusBar = if (showStatusBar) {
                {
                    segment(weight = 1f) {
                        Text("Ready")
                    }
                }
            } else {
                null
            },
            content = { Overview() }
        )

        if (showAboutDialog) {
            Window(
                title = "About",
                style = WindowStyle.Secondary,
                onCloseRequested = { showAboutDialog = false },
                windowState = rememberWindowState(
                    size = DpSize(500.dp, 200.dp),
                    position = WindowPosition.Aligned(Alignment.Center),
                ),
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
            Window(
                title = "Secondary Window with Help",
                style = WindowStyle.Secondary,
                onHelpRequested = { helpClicks++ },
                onCloseRequested = { showSecondaryHelpWindow = false },
                windowState = rememberWindowState(
                    size = DpSize(340.dp, 160.dp),
                    position = WindowPosition.Aligned(Alignment.Center),
                ),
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
            Window(
                title = "Resizable Secondary Window",
                style = WindowStyle.Secondary,
                resizable = true,
                onCloseRequested = { showResizableSecondaryWindow = false },
                windowState = rememberWindowState(
                    size = DpSize(340.dp, 180.dp),
                    position = WindowPosition.Aligned(Alignment.Center),
                ),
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
            Window(
                title = "Palette",
                style = WindowStyle.Palette,
                resizable = true,
                onCloseRequested = { showPaletteWindow = false },
                windowState = rememberWindowState(
                    size = DpSize(220.dp, 150.dp),
                    position = WindowPosition.Aligned(Alignment.Center),
                ),
            ) {
                Column(
                    modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Compact palette title bar")
                    Text("No icon, no min/max, 13x11 Close")
                }
            }
        }

        if (showCloseDisabledWindow) {
            Window(
                title = "Close Disabled Window",
                style = WindowStyle.Secondary,
                closeEnabled = false,
                onCloseRequested = { showCloseDisabledWindow = false },
                windowState = rememberWindowState(
                    size = DpSize(320.dp, 150.dp),
                    position = WindowPosition.Aligned(Alignment.Center),
                ),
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
    }
}
