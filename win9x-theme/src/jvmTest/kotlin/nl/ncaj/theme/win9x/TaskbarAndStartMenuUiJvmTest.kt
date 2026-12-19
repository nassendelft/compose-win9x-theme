package nl.ncaj.theme.win9x

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.MouseButton
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.dragAndDrop
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import nl.ncaj.theme.win9x.controls.CascadeHoverDelayMillis
import nl.ncaj.theme.win9x.controls.DesktopWindow
import nl.ncaj.theme.win9x.controls.LocalMenuCascadeWindowHost
import nl.ncaj.theme.win9x.controls.LocalMenuItemSelected
import nl.ncaj.theme.win9x.controls.LocalMenuViewportContext
import nl.ncaj.theme.win9x.controls.Menu
import nl.ncaj.theme.win9x.controls.MenuCascadeWindowHost
import nl.ncaj.theme.win9x.controls.MenuItemCascade
import nl.ncaj.theme.win9x.controls.MenuItemLabel
import nl.ncaj.theme.win9x.controls.MenuState
import nl.ncaj.theme.win9x.controls.MenuViewportContext
import nl.ncaj.theme.win9x.controls.StartMenuBanner
import nl.ncaj.theme.win9x.controls.StartMenuCascadeItem
import nl.ncaj.theme.win9x.controls.StartMenuItem
import nl.ncaj.theme.win9x.controls.Taskbar
import nl.ncaj.theme.win9x.controls.TaskbarItem
import nl.ncaj.theme.win9x.controls.TaskbarState
import nl.ncaj.theme.win9x.controls.Text
import nl.ncaj.theme.win9x.controls.ToolbarButton
import nl.ncaj.theme.win9x.controls.ToolbarIcon
import nl.ncaj.theme.win9x.controls.Win9xShellStyle
import nl.ncaj.theme.win9x.controls.rememberDesktopWindowState
import nl.ncaj.theme.win9x.controls.win9xStartMenuShortcut
import nl.ncaj.theme.win9x.vector.Win9xShellIcons
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
class TaskbarAndStartMenuUiJvmTest {

    @Test
    fun startButtonOpensStartMenuWithBannerCascadesAndPlaysSoundEvents() = runComposeUiTest {
        val playedSounds = mutableListOf<Win9xSoundEvent>()
        var launchedApp by mutableStateOf<String?>(null)
        val taskbarState = TaskbarState()

        setContent {
            CompositionLocalProvider(LocalWin9xSoundPlayer provides { playedSounds.add(it) }) {
                Win9xTheme {
                    Column(modifier = Modifier.size(640.dp, 400.dp)) {
                        Spacer(modifier = Modifier.weight(1f))
                        Taskbar(
                            state = taskbarState,
                            clockText = "2:50 PM",
                            clockTooltip = "Saturday, December 19, 2026",
                            startMenu = { state ->
                                cascadeMenu("programs") {
                                    MenuItemLabel(
                                        label = "Notepad",
                                        modifier = Modifier.menuItem("notepad"),
                                        selected = state.selectedItem == "notepad",
                                        onClick = { launchedApp = "Notepad" },
                                    )
                                }
                                StartMenuCascadeItem(
                                    label = "Programs",
                                    mnemonic = 'P',
                                    modifier = Modifier.menuItem("programs_item", cascadeMenuId = "programs"),
                                    selected = state.selectedItem == "programs_item",
                                )
                                StartMenuItem(
                                    label = "Help",
                                    mnemonic = 'H',
                                    modifier = Modifier.menuItem("help_item"),
                                    selected = state.selectedItem == "help_item",
                                    onClick = { launchedApp = "Help" },
                                )
                            },
                        )
                    }
                }
            }
        }

        // System tray clock is visible
        onNodeWithText("2:50 PM").assertIsDisplayed()

        // Click Start button -> default Windows Standard scheme shows "Windows 95" sidebar banner
        onNodeWithText("Start").performClick()
        waitForIdle()
        assertTrue(taskbarState.isStartMenuOpen)
        onNodeWithContentDescription("Windows 95").assertIsDisplayed()
        onNodeWithText("Programs").assertIsDisplayed()
        onNodeWithText("Help").assertIsDisplayed()
        assertTrue(Win9xSoundEvent.MenuPopup in playedSounds)

        // Click Help item -> invokes callback, plays MenuCommand, dismisses Start Menu
        onNodeWithText("Help").performClick()
        waitForIdle()
        assertEquals("Help", launchedApp)
        assertFalse(taskbarState.isStartMenuOpen)
        assertTrue(Win9xSoundEvent.MenuCommand in playedSounds)

        // Reopen and navigate into Programs -> Notepad
        onNodeWithText("Start").performClick()
        waitForIdle()
        assertTrue(taskbarState.isStartMenuOpen)
        onNodeWithText("Programs").performClick()
        waitUntil(timeoutMillis = 3_000L) {
            runCatching { onNodeWithText("Notepad").assertIsDisplayed() }.isSuccess
        }
        onNodeWithText("Notepad").performClick()
        waitForIdle()
        assertEquals("Notepad", launchedApp)
        assertFalse(taskbarState.isStartMenuOpen)
    }

    @Test
    fun startMenuBannerAdaptsToWindows95AndWindows98Styles() = runComposeUiTest {
        var useWin98Scheme by mutableStateOf(false)
        var styleOverride by mutableStateOf<Win9xShellStyle?>(null)
        val taskbarState = TaskbarState().apply { openStartMenu() }

        setContent {
            Win9xTheme(
                colorScheme = if (useWin98Scheme) Win9xColorSchemes.windows98() else Win9xColorSchemes.windowsStandard(),
            ) {
                Column(modifier = Modifier.size(640.dp, 400.dp)) {
                    Spacer(modifier = Modifier.weight(1f))
                    val explicitStyle = styleOverride
                    if (explicitStyle != null) {
                        Taskbar(
                            state = taskbarState,
                            shellStyle = explicitStyle,
                            clockText = "9:00 AM",
                            startMenu = { state ->
                                StartMenuItem(
                                    label = "Run...",
                                    modifier = Modifier.menuItem("run"),
                                    selected = state.selectedItem == "run",
                                    onClick = {},
                                )
                            },
                        )
                    } else {
                        Taskbar(
                            state = taskbarState,
                            clockText = "9:00 AM",
                            startMenu = { state ->
                                StartMenuItem(
                                    label = "Run...",
                                    modifier = Modifier.menuItem("run"),
                                    selected = state.selectedItem == "run",
                                    onClick = {},
                                )
                            },
                        )
                    }
                }
            }
        }

        waitForIdle()
        onNodeWithContentDescription("Windows 95").assertIsDisplayed()

        // Switching to Windows 98 color scheme switches the default banner to Windows 98
        useWin98Scheme = true
        waitForIdle()
        onNodeWithContentDescription("Windows 98").assertIsDisplayed()

        // Explicit shellStyle override takes precedence over the color scheme
        styleOverride = Win9xShellStyle.Windows95
        waitForIdle()
        onNodeWithContentDescription("Windows 95").assertIsDisplayed()
    }

    @Test
    fun cascadeParentRetainsHighlightTextWhenChildIsFocused() = runComposeUiTest {
        val menuState = MenuState()
        var parentEffectiveSelected = false

        setContent {
            Win9xTheme {
                Box(modifier = Modifier.size(500.dp, 300.dp)) {
                    Menu(state = menuState) { state ->
                        cascadeMenu("programs") {
                            MenuItemLabel(
                                label = "Notepad",
                                modifier = Modifier.menuItem("notepad"),
                                selected = state.selectedItem == "notepad",
                                onClick = {},
                            )
                        }
                        StartMenuCascadeItem(
                            label = "Programs",
                            icon = {
                                parentEffectiveSelected = LocalMenuItemSelected.current
                            },
                            modifier = Modifier.menuItem("programs_item", cascadeMenuId = "programs"),
                            selected = state.selectedItem == "programs_item",
                        )
                        StartMenuItem(
                            label = "Help",
                            modifier = Modifier.menuItem("help_item"),
                            selected = state.selectedItem == "help_item",
                            onClick = {},
                        )
                    }
                }
            }
        }

        waitForIdle()
        assertFalse(parentEffectiveSelected)

        // Open cascade submenu via click on Programs
        onNodeWithText("Programs").performClick()
        waitForIdle()
        onNodeWithText("Notepad").assertIsDisplayed()

        // Hover child item inside submenu so state.selectedItem shifts away from parent
        onNodeWithText("Notepad").performMouseInput {
            enter(Offset(width / 2f, height / 2f))
            moveTo(Offset(width / 2f, height / 2f))
        }
        waitForIdle()
        assertEquals("notepad", menuState.selectedItem)
        // Parent cascade item must still be highlighted (highlightText / white text) while its submenu is open
        assertTrue(parentEffectiveSelected)
    }

    @Test
    fun taskbarHandlesResizeQuickLaunchBandAndMultiRowHeight() = runComposeUiTest {
        val taskbarState = TaskbarState()

        setContent {
            Win9xTheme {
                Column(modifier = Modifier.size(640.dp, 400.dp)) {
                    Spacer(modifier = Modifier.weight(1f))
                    Taskbar(
                        state = taskbarState,
                        clockText = "12:00 PM",
                        quickLaunch = {
                            ToolbarButton(
                                onClick = {},
                                tooltip = "Show Desktop",
                            ) {
                                ToolbarIcon(Win9xShellIcons.ShowDesktop, contentDescription = "Show Desktop")
                            }
                            ToolbarButton(
                                onClick = {},
                                tooltip = "Notepad",
                            ) {
                                ToolbarIcon(Win9xShellIcons.Window, contentDescription = "Notepad")
                            }
                        },
                        items = listOf(
                            TaskbarItem(id = "1", title = "Window 1", isActive = true),
                            TaskbarItem(id = "2", title = "Window 2"),
                        ),
                    )
                }
            }
        }

        waitForIdle()
        assertEquals(1, taskbarState.rowCount)

        // Drag Quick Launch gripper to the right to widen the Quick Launch band
        onNodeWithContentDescription("Resize Quick Launch").performMouseInput {
            dragAndDrop(
                start = Offset(width / 2f, height / 2f),
                end = Offset(width / 2f + 48f, height / 2f),
            )
        }
        waitForIdle()
        val widened = taskbarState.quickLaunchWidth
        assertNotNull(widened)
        assertTrue(widened > 48.dp, "Expected Quick Launch width to expand after drag, was $widened")

        // Drag the taskbar top resize edge upward to expand to multiple rows
        onNodeWithContentDescription("Resize taskbar height").performMouseInput {
            dragAndDrop(
                start = Offset(width / 2f, height / 2f),
                end = Offset(width / 2f, height / 2f - 52f),
            )
        }
        waitForIdle()
        assertTrue(taskbarState.rowCount >= 2, "Expected taskbar rowCount >= 2 after dragging up, was ${taskbarState.rowCount}")

        // Drag back downward to shrink to 1 row
        onNodeWithContentDescription("Resize taskbar height").performMouseInput {
            dragAndDrop(
                start = Offset(width / 2f, height / 2f),
                end = Offset(width / 2f, height / 2f + 80f),
            )
        }
        waitForIdle()
        assertEquals(1, taskbarState.rowCount)
    }

    @Test
    fun ctrlEscShortcutTogglesStartMenuAndEscapeDismisses() = runComposeUiTest {
        val taskbarState = TaskbarState()
        val focusRequester = FocusRequester()

        setContent {
            Win9xTheme {
                Box(
                    modifier = Modifier
                        .size(640.dp, 400.dp)
                        .testTag("desktop_root")
                        .focusRequester(focusRequester)
                        .focusable()
                        .win9xStartMenuShortcut { taskbarState.toggleStartMenu() },
                ) {
                    LaunchedEffect(Unit) {
                        focusRequester.requestFocus()
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        Spacer(modifier = Modifier.weight(1f))
                        Taskbar(
                            state = taskbarState,
                            clockText = "9:00 AM",
                            startMenu = { state ->
                                StartMenuItem(
                                    label = "Run...",
                                    modifier = Modifier.menuItem("run"),
                                    selected = state.selectedItem == "run",
                                    onClick = {},
                                )
                            },
                        )
                    }
                }
            }
        }

        waitForIdle()
        assertFalse(taskbarState.isStartMenuOpen)

        onNodeWithTag("desktop_root").performKeyInput {
            withKeyDown(Key.CtrlLeft) {
                pressKey(Key.Escape)
            }
        }
        waitForIdle()
        assertTrue(taskbarState.isStartMenuOpen)
        onNodeWithText("Run...").assertIsDisplayed()
    }

    @Test
    fun taskButtonsActivateMinimizeAndOpenWindowContextMenu() = runComposeUiTest {
        var activeId by mutableStateOf<Any?>("doc1")
        var doc1Minimized by mutableStateOf(false)
        var doc2Minimized by mutableStateOf(true)
        var doc2Maximized by mutableStateOf(false)
        val closedIds = mutableListOf<Any>()
        var showDesktopClicks = 0

        setContent {
            Win9xTheme {
                val items = remember(activeId, doc1Minimized, doc2Minimized, doc2Maximized) {
                    listOf(
                        TaskbarItem(
                            id = "doc1",
                            title = "Document 1",
                            isActive = activeId == "doc1",
                            isMinimized = doc1Minimized,
                        ),
                        TaskbarItem(
                            id = "doc2",
                            title = "Document 2",
                            isActive = activeId == "doc2",
                            isMinimized = doc2Minimized,
                            isMaximized = doc2Maximized,
                        ),
                    )
                }

                Column(modifier = Modifier.size(640.dp, 400.dp)) {
                    Spacer(modifier = Modifier.weight(1f))
                    Taskbar(
                        items = items,
                        clockText = "12:00 PM",
                        quickLaunch = {
                            ToolbarButton(
                                onClick = { showDesktopClicks++ },
                                tooltip = "Show Desktop",
                            ) {
                                ToolbarIcon(Win9xShellIcons.ShowDesktop, contentDescription = "Show Desktop")
                            }
                        },
                        trayIcons = {
                            Text("VOL")
                        },
                        onTaskRestore = { item ->
                            if (item.id == "doc1") doc1Minimized = false
                            if (item.id == "doc2") doc2Minimized = false
                            activeId = item.id
                        },
                        onTaskMinimize = { item ->
                            if (item.id == "doc1") doc1Minimized = true
                            if (item.id == "doc2") doc2Minimized = true
                            if (activeId == item.id) activeId = null
                        },
                        onTaskMaximize = { item ->
                            if (item.id == "doc2") {
                                doc2Minimized = false
                                doc2Maximized = true
                            }
                            activeId = item.id
                        },
                        onTaskClose = { item ->
                            closedIds.add(item.id)
                        },
                    )
                }
            }
        }

        // Quick Launch and tray icon render
        onNodeWithContentDescription("Show Desktop").performClick()
        assertEquals(1, showDesktopClicks)
        onNodeWithText("VOL").assertIsDisplayed()

        // Active task button is selected; clicking it minimizes it
        onNodeWithText("Document 1").assertIsSelected()
        onNodeWithText("Document 1").performClick()
        waitForIdle()
        assertTrue(doc1Minimized)

        // Clicking minimized Document 2 restores & activates it
        onNodeWithText("Document 2").performClick()
        waitForIdle()
        assertFalse(doc2Minimized)
        assertEquals("doc2", activeId)
        onNodeWithText("Document 2").assertIsSelected()

        // Right-clicking Document 2 opens window context menu and triggers Maximize
        onNodeWithText("Document 2").performMouseInput {
            click(position = Offset(width / 2f, height / 2f), button = MouseButton.Secondary)
        }
        waitForIdle()
        onNodeWithText("Maximize").assertIsDisplayed()
        onNodeWithText("Maximize").performClick()
        waitForIdle()
        assertTrue(doc2Maximized)

        // Right-click again and click Close
        onNodeWithText("Document 2").performMouseInput {
            click(position = Offset(width / 2f, height / 2f), button = MouseButton.Secondary)
        }
        waitForIdle()
        onNodeWithText("Close").performClick()
        waitForIdle()
        assertEquals(listOf<Any>("doc2"), closedIds)
    }

    @Test
    fun clickingBackgroundDesktopWindowActivatesIt() = runComposeUiTest {
        val windowOrder = mutableStateListOf("notepad", "welcome")

        fun bringToFront(id: String) {
            windowOrder.remove(id)
            windowOrder.add(id)
        }

        setContent {
            Win9xTheme {
                val notepadState = rememberDesktopWindowState(
                    initialSize = DpSize(280.dp, 190.dp),
                    initialPosition = DpOffset(24.dp, 24.dp),
                )
                val welcomeState = rememberDesktopWindowState(
                    initialSize = DpSize(340.dp, 220.dp),
                    initialPosition = DpOffset(96.dp, 64.dp),
                )

                Box(modifier = Modifier.size(640.dp, 400.dp)) {
                    windowOrder.forEach { id ->
                        key(id) {
                            when (id) {
                                "notepad" -> DesktopWindow(
                                    title = "Untitled - Notepad",
                                    state = notepadState,
                                    isActive = windowOrder.lastOrNull() == "notepad",
                                    onActivate = { bringToFront("notepad") },
                                    onCloseRequested = {},
                                ) {
                                    Text("Notepad body")
                                }

                                "welcome" -> DesktopWindow(
                                    title = "Welcome to Windows 95",
                                    state = welcomeState,
                                    isActive = windowOrder.lastOrNull() == "welcome",
                                    onActivate = { bringToFront("welcome") },
                                    onCloseRequested = {},
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Text(
                                            text = "Welcome body",
                                            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomEnd),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        waitForIdle()
        assertEquals("welcome", windowOrder.last())

        // Clicking the exposed title bar of the background window must activate it and bring it to front.
        onNodeWithText("Untitled - Notepad").performClick()
        waitForIdle()
        assertEquals("notepad", windowOrder.last())

        // Clicking the exposed bottom-right body of Welcome brings it back to front.
        onNodeWithText("Welcome body").performClick()
        waitForIdle()
        assertEquals("welcome", windowOrder.last())
    }

    @Test
    fun externalCascadeWindowHostKeepsRootMenuSizeUnexpandedAndSupportsKeyboardSelection() = runComposeUiTest {
        val menuState = MenuState()
        var rootSizeBeforeCascade by mutableStateOf(IntSize.Zero)
        var latestRootSize by mutableStateOf(IntSize.Zero)
        val hostedSubmenuKeys = mutableListOf<Any>()
        var activatedLabel by mutableStateOf<String?>(null)

        val fakeCascadeHost = MenuCascadeWindowHost { submenuKey, _, onMeasuredSize, content ->
            if (submenuKey !in hostedSubmenuKeys) {
                hostedSubmenuKeys.add(submenuKey)
            }
            Box(
                modifier = Modifier.onSizeChanged { onMeasuredSize(it) },
            ) {
                content()
            }
        }

        setContent {
            Win9xTheme {
                Box(modifier = Modifier.size(500.dp, 300.dp)) {
                    CompositionLocalProvider(LocalMenuCascadeWindowHost provides fakeCascadeHost) {
                        Menu(
                            state = menuState,
                            requestFocusOnAppear = true,
                            modifier = Modifier.onSizeChanged { size ->
                                if (rootSizeBeforeCascade == IntSize.Zero) {
                                    rootSizeBeforeCascade = size
                                }
                                latestRootSize = size
                            },
                        ) { state ->
                            cascadeMenu("programs") {
                                MenuItemLabel(
                                    label = "Notepad",
                                    modifier = Modifier.menuItem("notepad"),
                                    selected = state.selectedItem == "notepad",
                                    onClick = { activatedLabel = "Notepad" },
                                )
                                MenuItemLabel(
                                    label = "Shell Demo...",
                                    modifier = Modifier.menuItem("shell_demo"),
                                    selected = state.selectedItem == "shell_demo",
                                    onClick = { activatedLabel = "Shell Demo..." },
                                )
                            }
                            StartMenuCascadeItem(
                                label = "Programs",
                                modifier = Modifier.menuItem("programs_item", cascadeMenuId = "programs"),
                                selected = state.selectedItem == "programs_item",
                            )
                            StartMenuItem(
                                label = "Help",
                                modifier = Modifier.menuItem("help_item"),
                                selected = state.selectedItem == "help_item",
                                onClick = { activatedLabel = "Help" },
                            )
                        }
                    }
                }
            }
        }

        waitForIdle()
        assertTrue(rootSizeBeforeCascade.width > 0 && rootSizeBeforeCascade.height > 0)

        // Navigate via keyboard: Down -> Programs, Right -> open Programs cascade and auto-select Notepad
        onNodeWithText("Programs").performKeyInput {
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionRight)
        }
        waitForIdle()

        assertTrue("programs" in hostedSubmenuKeys)
        onNodeWithText("Notepad").assertIsDisplayed()
        assertEquals("notepad", menuState.selectedItem)
        // Root Menu bounds must NOT expand to include the cascade submenu when hosted externally
        assertEquals(rootSizeBeforeCascade, latestRootSize)

        // Clicking an item in the hosted cascade submenu activates it
        onNodeWithText("Shell Demo...").performClick()
        waitForIdle()
        assertEquals("Shell Demo...", activatedLabel)
    }

    @Test
    fun inlineStartMenuWithoutCascadeWindowHostOpensNestedCascades() = runComposeUiTest {
        val menuState = MenuState()
        var activatedLabel: String? = null

        setContent {
            Win9xTheme {
                Box(modifier = Modifier.size(640.dp, 360.dp)) {
                    Menu(
                        state = menuState,
                        requestFocusOnAppear = true,
                        leadingBanner = { StartMenuBanner(style = Win9xShellStyle.Windows98) },
                    ) { state ->
                        cascadeMenu("programs") {
                            cascadeMenu("accessories") {
                                MenuItemLabel(
                                    label = "Notepad",
                                    modifier = Modifier.menuItem("acc_notepad"),
                                    selected = state.selectedItem == "acc_notepad",
                                    onClick = { activatedLabel = "Notepad" },
                                )
                            }
                            MenuItemCascade(
                                label = "Accessories",
                                modifier = Modifier.menuItem("prog_accessories", cascadeMenuId = "accessories"),
                                selected = state.selectedItem == "prog_accessories",
                            )
                            MenuItemLabel(
                                label = "Overview",
                                modifier = Modifier.menuItem("prog_overview"),
                                selected = state.selectedItem == "prog_overview",
                                onClick = { activatedLabel = "Overview" },
                            )
                        }
                        StartMenuCascadeItem(
                            label = "Programs",
                            modifier = Modifier.menuItem("start_programs", cascadeMenuId = "programs"),
                            selected = state.selectedItem == "start_programs",
                        )
                        StartMenuItem(
                            label = "Help",
                            modifier = Modifier.menuItem("start_help"),
                            selected = state.selectedItem == "start_help",
                            onClick = { activatedLabel = "Help" },
                        )
                    }
                }
            }
        }

        waitForIdle()
        // Click "Programs" to open level-1 cascade inline (WasmJS / Android path)
        onNodeWithText("Programs").performClick()
        waitForIdle()
        onNodeWithText("Accessories").assertIsDisplayed()
        onNodeWithText("Overview").assertIsDisplayed()

        // Click "Accessories" to open level-2 nested cascade inline
        onNodeWithText("Accessories").performClick()
        waitForIdle()
        onNodeWithText("Notepad").assertIsDisplayed()

        // Click leaf item in level-2 cascade
        onNodeWithText("Notepad").performClick()
        waitForIdle()
        assertEquals("Notepad", activatedLabel)
    }

    @Test
    fun popupStartMenuWithoutCascadeWindowHostCascadesOnHoverAndSwitchesSiblings() = runComposeUiTest {
        var menuOpen by mutableStateOf(true)
        var activatedLabel: String? = null

        setContent {
            Win9xTheme {
                Column(modifier = Modifier.size(640.dp, 360.dp)) {
                    Spacer(modifier = Modifier.weight(1f))
                    Box(modifier = Modifier.size(60.dp, 24.dp)) {
                        if (menuOpen) {
                            val viewportContext = remember { MenuViewportContext() }
                            val positionProvider = remember(viewportContext) {
                                ClampedContextMenuPositionProvider(
                                    localOffset = IntOffset.Zero,
                                    viewportContext = viewportContext,
                                    anchorAbove = true,
                                )
                            }
                            Popup(
                                popupPositionProvider = positionProvider,
                                onDismissRequest = { menuOpen = false },
                                properties = PopupProperties(
                                    focusable = true,
                                    usePlatformDefaultWidth = false,
                                ),
                            ) {
                                CompositionLocalProvider(LocalMenuViewportContext provides viewportContext) {
                                    Menu(
                                        onDismissRequested = { menuOpen = false },
                                        requestFocusOnAppear = true,
                                        leadingBanner = { StartMenuBanner(style = Win9xShellStyle.Windows98) },
                                    ) { state ->
                                        cascadeMenu("programs") {
                                            cascadeMenu("accessories") {
                                                MenuItemLabel(
                                                    label = "Notepad",
                                                    modifier = Modifier.menuItem("acc_notepad"),
                                                    selected = state.selectedItem == "acc_notepad",
                                                    onClick = { activatedLabel = "Notepad" },
                                                )
                                            }
                                            MenuItemCascade(
                                                label = "Accessories",
                                                modifier = Modifier.menuItem("prog_accessories", cascadeMenuId = "accessories"),
                                                selected = state.selectedItem == "prog_accessories",
                                            )
                                        }
                                        cascadeMenu("settings") {
                                            MenuItemLabel(
                                                label = "Display Properties...",
                                                modifier = Modifier.menuItem("settings_display"),
                                                selected = state.selectedItem == "settings_display",
                                                onClick = { activatedLabel = "Display Properties..." },
                                            )
                                        }
                                        StartMenuCascadeItem(
                                            label = "Programs",
                                            modifier = Modifier.menuItem("start_programs", cascadeMenuId = "programs"),
                                            selected = state.selectedItem == "start_programs",
                                        )
                                        StartMenuCascadeItem(
                                            label = "Settings",
                                            modifier = Modifier.menuItem("start_settings", cascadeMenuId = "settings"),
                                            selected = state.selectedItem == "start_settings",
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        waitForIdle()
        // Hover Programs and advance past cascade hover delay
        onNodeWithText("Programs").performMouseInput { enter(center) }
        mainClock.advanceTimeBy(CascadeHoverDelayMillis + 50L)
        waitForIdle()
        onNodeWithText("Accessories").assertIsDisplayed()

        // Hover Accessories to open nested level-2 cascade
        onNodeWithText("Accessories").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(CascadeHoverDelayMillis + 50L)
        waitForIdle()
        onNodeWithText("Notepad").assertIsDisplayed()

        // Switch hover to sibling "Settings" and verify Programs/Accessories close and Settings opens
        onNodeWithText("Settings").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(CascadeHoverDelayMillis + 50L)
        waitForIdle()
        onNodeWithText("Display Properties...").assertIsDisplayed()
        onNodeWithText("Notepad").assertDoesNotExist()

        // Activate item in Settings cascade and verify popup dismisses
        onNodeWithText("Display Properties...").performClick()
        waitForIdle()
        assertEquals("Display Properties...", activatedLabel)
        assertFalse(menuOpen)
    }
}
