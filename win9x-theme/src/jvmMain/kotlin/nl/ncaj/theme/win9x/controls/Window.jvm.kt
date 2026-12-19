package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.awt.ComposeDialog
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.rememberWindowState
import nl.ncaj.theme.win9x.LocalMnemonicRegistry
import nl.ncaj.theme.win9x.LocalWin9xSoundPlayer
import nl.ncaj.theme.win9x.MnemonicRegistry
import nl.ncaj.theme.win9x.Win9xSoundEvent
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.handleMnemonicKeyEvent
import nl.ncaj.theme.win9x.resizePointerIcon
import nl.ncaj.theme.win9x.win9xPointerHoverIcon
import nl.ncaj.theme.win9x.win9xContextMenu
import java.awt.Color as AwtColor
import java.awt.KeyboardFocusManager
import java.awt.event.WindowEvent
import java.awt.event.WindowFocusListener
import java.beans.PropertyChangeListener
import javax.swing.JComponent
import javax.swing.JDialog
import javax.swing.SwingUtilities
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import java.awt.Window as AwtWindow

internal val LocalAwtWindow = staticCompositionLocalOf<AwtWindow?> { null }

private enum class WindowDragMode {
    PointerMove,
    PointerResize,
    KeyboardMove,
    KeyboardResize,
}

@Composable
fun Window(
    title: String,
    onCloseRequested: () -> Unit,
    modifier: Modifier = Modifier,
    style: WindowStyle = WindowStyle.Primary,
    closeEnabled: Boolean = true,
    maximizable: Boolean = style == WindowStyle.Primary,
    minimizable: Boolean = style == WindowStyle.Primary,
    resizable: Boolean = style == WindowStyle.Primary,
    showSizeGrip: Boolean = resizable && style != WindowStyle.Palette,
    alwaysOnTop: Boolean = false,
    onAlwaysOnTopChange: ((Boolean) -> Unit)? = null,
    windowState: WindowState = rememberWindowState(),
    onHelpRequested: (() -> Unit)? = null,
    onKeyEvent: ((KeyEvent) -> Boolean)? = null,
    icon: @Composable (() -> Unit)? = null,
    menuBar: @Composable (() -> Unit)? = null,
    statusBar: (StatusBarScope.() -> Unit)? = null,
    statusBarMessage: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    var dragMode by remember { mutableStateOf<WindowDragMode?>(null) }
    var keyboardResizeEdge by remember { mutableStateOf<WindowResizeEdge?>(null) }
    var initialDragBounds by remember { mutableStateOf<WindowBounds?>(null) }
    var dragCancelled by remember { mutableStateOf(false) }

    var showWindowMenu by remember { mutableStateOf(false) }
    var windowMenuOffset by remember { mutableStateOf(IntOffset.Zero) }
    var barHeightPx by remember { mutableIntStateOf(0) }
    var barHeight by remember { mutableStateOf(18.dp) }
    var altPressedAlone by remember { mutableStateOf(false) }
    val menuBarHostController = remember { MenuBarHostController() }
    val mnemonicRegistry = remember { MnemonicRegistry() }
    val soundPlayer = LocalWin9xSoundPlayer.current
    val currentSoundPlayer by rememberUpdatedState(soundPlayer)

    var wasMinimized by remember { mutableStateOf(windowState.isMinimized) }
    LaunchedEffect(windowState.isMinimized) {
        if (wasMinimized && !windowState.isMinimized) {
            currentSoundPlayer(Win9xSoundEvent.RestoreUp)
        }
        wasMinimized = windowState.isMinimized
    }

    fun toggleMaximizePlacement() {
        if (windowState.placement == WindowPlacement.Maximized) {
            windowState.placement = WindowPlacement.Floating
            currentSoundPlayer(Win9xSoundEvent.RestoreDown)
        } else {
            windowState.placement = WindowPlacement.Maximized
            currentSoundPlayer(Win9xSoundEvent.Maximize)
        }
    }

    fun minimizeWindow() {
        if (!windowState.isMinimized) {
            windowState.isMinimized = true
            currentSoundPlayer(Win9xSoundEvent.Minimize)
        }
    }

    val dragOutline = remember { DragOutlineController() }
    DisposableEffect(dragOutline) {
        onDispose { dragOutline.dispose() }
    }

    val effectiveMaximizable = style == WindowStyle.Primary && maximizable
    val effectiveMinimizable = style == WindowStyle.Primary && minimizable
    val effectiveResizable = resizable && windowState.placement != WindowPlacement.Maximized
    val minSize = DpSize(100.dp, barHeight + (Win9xTheme.borderWidthDp * 2) + 40.dp)

    fun syncOutlineToBounds(bounds: WindowBounds) {
        dragOutline.show(bounds, resizable = resizable)
    }

    fun applyBoundsToWindow(bounds: WindowBounds) {
        windowState.position = WindowPosition.Absolute(bounds.x, bounds.y)
        windowState.size = DpSize(bounds.width, bounds.height)
    }

    fun cancelDrag() {
        dragOutline.hide()
        dragCancelled = true
        dragMode = null
        keyboardResizeEdge = null
        initialDragBounds = null
    }

    fun commitKeyboardDrag() {
        val currentBounds = dragOutline.currentBounds
        dragOutline.hide()
        if (currentBounds != null) {
            applyBoundsToWindow(currentBounds)
        }
        dragMode = null
        keyboardResizeEdge = null
        initialDragBounds = null
    }

    fun handlePreviewKeyEvent(event: KeyEvent): Boolean {
        val isAltKey = event.key == Key.AltLeft || event.key == Key.AltRight
        if (isAltKey) {
            if (event.type == KeyEventType.KeyDown) {
                altPressedAlone = true
            } else if (event.type == KeyEventType.KeyUp && altPressedAlone) {
                altPressedAlone = false
                if (dragMode == null && !showWindowMenu && menuBarHostController.toggleMenuBar()) {
                    return true
                }
            }
            return false
        }
        if (event.type == KeyEventType.KeyDown) {
            altPressedAlone = false
        }
        if (event.type != KeyEventType.KeyDown) return false

        val activeDragMode = dragMode
        if (activeDragMode != null) {
            if (event.key == Key.Escape) {
                cancelDrag()
                return true
            }
            if (activeDragMode == WindowDragMode.KeyboardMove || activeDragMode == WindowDragMode.KeyboardResize) {
                if (event.key == Key.Enter || event.key == Key.NumPadEnter) {
                    commitKeyboardDrag()
                    return true
                }
                val step = if (event.isCtrlPressed) 1.dp else 8.dp
                val currentBounds = dragOutline.currentBounds ?: return false
                if (activeDragMode == WindowDragMode.KeyboardMove) {
                    val moved = when (event.key) {
                        Key.DirectionLeft -> moveWindowBounds(currentBounds, -step, 0.dp)
                        Key.DirectionRight -> moveWindowBounds(currentBounds, step, 0.dp)
                        Key.DirectionUp -> moveWindowBounds(currentBounds, 0.dp, -step)
                        Key.DirectionDown -> moveWindowBounds(currentBounds, 0.dp, step)
                        else -> return false
                    }
                    syncOutlineToBounds(moved)
                    return true
                } else {
                    val direction = when (event.key) {
                        Key.DirectionLeft -> WindowResizeEdge.West
                        Key.DirectionRight -> WindowResizeEdge.East
                        Key.DirectionUp -> WindowResizeEdge.North
                        Key.DirectionDown -> WindowResizeEdge.South
                        else -> return false
                    }
                    val targetEdge = combineKeyboardResizeEdge(keyboardResizeEdge, direction)
                    keyboardResizeEdge = targetEdge
                    val (deltaX, deltaY) = when (event.key) {
                        Key.DirectionLeft -> -step to 0.dp
                        Key.DirectionRight -> step to 0.dp
                        Key.DirectionUp -> 0.dp to -step
                        Key.DirectionDown -> 0.dp to step
                        else -> 0.dp to 0.dp
                    }
                    val resized = resizeWindowBounds(
                        initial = currentBounds,
                        edge = targetEdge,
                        deltaX = deltaX,
                        deltaY = deltaY,
                        minSize = minSize,
                    )
                    syncOutlineToBounds(resized)
                    return true
                }
            }
            return false
        }

        if (event.key == Key.F10 &&
            !event.isShiftPressed &&
            !event.isCtrlPressed &&
            !event.isAltPressed &&
            !event.isMetaPressed &&
            !showWindowMenu &&
            menuBarHostController.toggleMenuBar()
        ) {
            return true
        }
        if (event.isAltPressed && event.key == Key.Spacebar) {
            windowMenuOffset = IntOffset(0, barHeightPx)
            showWindowMenu = true
            return true
        }
        if (event.isAltPressed && event.key == Key.F4 && closeEnabled) {
            onCloseRequested()
            return true
        }
        if (!showWindowMenu && handleMnemonicKeyEvent(event, mnemonicRegistry, allowUnmodifiedKey = false)) {
            return true
        }
        return false
    }

    Window(
        onCloseRequest = { if (closeEnabled) onCloseRequested() },
        resizable = false,
        undecorated = true,
        alwaysOnTop = alwaysOnTop,
        state = windowState,
        onPreviewKeyEvent = ::handlePreviewKeyEvent,
        onKeyEvent = { event -> onKeyEvent?.invoke(event) ?: false },
    ) {
        val isWindowActive = rememberIsAwtWindowActive(
            window = window,
            onActiveLost = {
                if (dragMode == WindowDragMode.KeyboardMove || dragMode == WindowDragMode.KeyboardResize) {
                    cancelDrag()
                }
            },
        )

        DisposableEffect(window) {
            dragOutline.attachOwner(window)
            onDispose {
                dragOutline.hide()
            }
        }

        val density = LocalDensity.current
        val currentAwtWindow = window

        fun startPointerMove(): WindowBounds {
            val bounds = currentAwtWindow.currentWindowBounds()
            initialDragBounds = bounds
            dragCancelled = false
            syncOutlineToBounds(bounds)
            dragMode = WindowDragMode.PointerMove
            return bounds
        }

        fun startPointerResize(): WindowBounds {
            val bounds = currentAwtWindow.currentWindowBounds()
            initialDragBounds = bounds
            dragCancelled = false
            syncOutlineToBounds(bounds)
            dragMode = WindowDragMode.PointerResize
            return bounds
        }

        fun startKeyboardMode(mode: WindowDragMode) {
            val bounds = currentAwtWindow.currentWindowBounds()
            initialDragBounds = bounds
            dragCancelled = false
            keyboardResizeEdge = null
            syncOutlineToBounds(bounds)
            dragMode = mode
        }

        val gripComposable: (@Composable () -> Unit)? = if (showSizeGrip && effectiveResizable) {
            {
                var gripStartBounds by remember { mutableStateOf<WindowBounds?>(null) }
                var gripTotalDelta by remember { mutableStateOf(Offset.Zero) }
                val pointerScheme = Win9xTheme.pointerScheme
                SizeGrip(
                    modifier = Modifier.win9xPointerHoverIcon(pointerScheme.northWestSouthEastResize),
                    onDragStart = {
                        gripStartBounds = startPointerResize()
                        gripTotalDelta = Offset.Zero
                    },
                    onDrag = { delta ->
                        if (dragCancelled || dragMode != WindowDragMode.PointerResize) return@SizeGrip
                        val start = gripStartBounds ?: return@SizeGrip
                        gripTotalDelta += delta
                        val resized = with(density) {
                            resizeWindowBounds(
                                initial = start,
                                edge = WindowResizeEdge.SouthEast,
                                deltaX = gripTotalDelta.x.toDp(),
                                deltaY = gripTotalDelta.y.toDp(),
                                minSize = minSize,
                            )
                        }
                        syncOutlineToBounds(resized)
                    },
                    onDragEnd = {
                        val finalBounds = dragOutline.currentBounds
                        dragOutline.hide()
                        if (!dragCancelled && dragMode == WindowDragMode.PointerResize && finalBounds != null) {
                            applyBoundsToWindow(finalBounds)
                        }
                        dragMode = null
                        initialDragBounds = null
                        gripStartBounds = null
                    },
                    onDragCancel = {
                        cancelDrag()
                        gripStartBounds = null
                    },
                )
            }
        } else {
            null
        }

        CompositionLocalProvider(
            LocalAwtWindow provides window,
            LocalMenuBarHostController provides menuBarHostController,
            LocalMnemonicRegistry provides mnemonicRegistry,
        ) {
            Window(
                modifier = modifier.windowResizeHandle(
                    enabled = effectiveResizable,
                    handleSize = 5.dp,
                    minSize = minSize,
                    isCancelled = { dragCancelled || dragMode != WindowDragMode.PointerResize },
                    onResizeStart = { startPointerResize() },
                    onResizeUpdate = { bounds -> syncOutlineToBounds(bounds) },
                    onResizeEnd = { bounds ->
                        dragOutline.hide()
                        if (!dragCancelled && dragMode == WindowDragMode.PointerResize) {
                            applyBoundsToWindow(bounds)
                        }
                        dragMode = null
                        initialDragBounds = null
                    },
                    onResizeCancel = { cancelDrag() },
                ),
                isActive = isWindowActive,
                menuBar = menuBar,
                statusBar = statusBar,
                statusBarMessage = statusBarMessage,
                sizeGrip = gripComposable,
                content = content,
                titleBar = {
                    Box {
                        val colorScheme = Win9xTheme.colorScheme
                        val captionColor = if (isWindowActive) colorScheme.captionText else colorScheme.inactiveCaptionText
                        val captionStyle = if (style == WindowStyle.Palette) {
                            Win9xTheme.typography.caption.copy(
                                color = captionColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            )
                        } else {
                            Win9xTheme.typography.caption.copy(
                                color = captionColor,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        TitleBar(
                            isActive = isWindowActive,
                            style = style,
                            modifier = Modifier
                                .onPlaced {
                                    barHeightPx = it.size.height
                                    barHeight = with(density) { it.size.height.toDp() }
                                }
                                .win9xContextMenu(
                                    pass = PointerEventPass.Initial,
                                    onOpenContextMenu = { offset ->
                                        windowMenuOffset = offset
                                        showWindowMenu = true
                                    },
                                ),
                        ) {
                            if (style == WindowStyle.Primary && icon != null) {
                                TitleBarIconSlot(
                                    closeEnabled = closeEnabled,
                                    onOpenMenu = {
                                        windowMenuOffset = IntOffset(0, barHeightPx)
                                        showWindowMenu = true
                                    },
                                    onCloseRequested = onCloseRequested,
                                    icon = icon,
                                )
                            }

                            Text(
                                text = title,
                                style = captionStyle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .weight(1f)
                                    .titleBarGestures(
                                        maximizable = effectiveMaximizable,
                                        canDrag = windowState.placement != WindowPlacement.Maximized,
                                        isCancelled = { dragCancelled || dragMode != WindowDragMode.PointerMove },
                                        onToggleMaximize = ::toggleMaximizePlacement,
                                        onMoveStart = { startPointerMove() },
                                        onMoveUpdate = { bounds -> syncOutlineToBounds(bounds) },
                                        onMoveEnd = { bounds ->
                                            dragOutline.hide()
                                            if (!dragCancelled && dragMode == WindowDragMode.PointerMove) {
                                                windowState.position = WindowPosition.Absolute(bounds.x, bounds.y)
                                            }
                                            dragMode = null
                                            initialDragBounds = null
                                        },
                                        onMoveCancel = { cancelDrag() },
                                    ),
                            )

                            WindowTitleBarButtons(
                                onCloseClick = onCloseRequested,
                                style = style,
                                closeEnabled = closeEnabled,
                                minimizable = effectiveMinimizable,
                                maximizable = effectiveMaximizable,
                                isMaximized = windowState.placement == WindowPlacement.Maximized,
                                onMinimizeClick = ::minimizeWindow,
                                onMaximizeOrRestoreClick = ::toggleMaximizePlacement,
                                onHelpClick = onHelpRequested,
                            )
                        }

                        if (showWindowMenu) {
                            val items = resolveWindowSystemMenuItems(
                                style = style,
                                isMaximized = windowState.placement == WindowPlacement.Maximized,
                                resizable = resizable,
                                minimizable = effectiveMinimizable,
                                maximizable = effectiveMaximizable,
                                closeEnabled = closeEnabled,
                                supportsAlwaysOnTop = onAlwaysOnTopChange != null,
                            )
                            PopupMenu(
                                offset = windowMenuOffset,
                                onDismissRequested = { showWindowMenu = false },
                                menu = { state ->
                                    items.forEachIndexed { index, item ->
                                        if (item.action == WindowSystemMenuAction.Close && index > 0) {
                                            MenuItemDivider()
                                        }
                                        if (item.action == WindowSystemMenuAction.AlwaysOnTop) {
                                            MenuItemCheckBox(
                                                label = item.label,
                                                modifier = Modifier.menuItem(item.action),
                                                selected = state.selectedItem == item.action,
                                                checked = alwaysOnTop,
                                                enabled = item.enabled,
                                                onCheckChanged = { checked ->
                                                    showWindowMenu = false
                                                    onAlwaysOnTopChange?.invoke(checked)
                                                },
                                            )
                                        } else {
                                            MenuItemLabel(
                                                label = item.label,
                                                modifier = Modifier.menuItem(item.action),
                                                selected = state.selectedItem == item.action,
                                                enabled = item.enabled,
                                                isDefault = item.isDefault,
                                                shortcut = item.shortcut,
                                                onClick = {
                                                    showWindowMenu = false
                                                    when (item.action) {
                                                        WindowSystemMenuAction.Restore -> {
                                                            if (windowState.placement == WindowPlacement.Maximized) {
                                                                windowState.placement = WindowPlacement.Floating
                                                                currentSoundPlayer(Win9xSoundEvent.RestoreDown)
                                                            }
                                                        }

                                                        WindowSystemMenuAction.Move -> {
                                                            startKeyboardMode(WindowDragMode.KeyboardMove)
                                                        }

                                                        WindowSystemMenuAction.Size -> {
                                                            startKeyboardMode(WindowDragMode.KeyboardResize)
                                                        }

                                                        WindowSystemMenuAction.Minimize -> {
                                                            minimizeWindow()
                                                        }

                                                        WindowSystemMenuAction.Maximize -> {
                                                            if (windowState.placement != WindowPlacement.Maximized) {
                                                                windowState.placement = WindowPlacement.Maximized
                                                                currentSoundPlayer(Win9xSoundEvent.Maximize)
                                                            }
                                                        }

                                                        WindowSystemMenuAction.AlwaysOnTop -> Unit

                                                        WindowSystemMenuAction.Close -> {
                                                            if (closeEnabled) onCloseRequested()
                                                        }
                                                    }
                                                },
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }
                },
            )
        }
    }
}

internal fun AwtWindow.currentWindowBounds(): WindowBounds = WindowBounds(
    x = x.dp,
    y = y.dp,
    width = width.dp,
    height = height.dp,
)

private val TRANSPARENT_AWT_COLOR = AwtColor(0, 0, 0, 0)

/**
 * Configures an undecorated [ComposeDialog] with transparent Swing layers and no macOS native
 * drop shadow so Swing's default opaque white root/content pane never flashes before Skia paints.
 */
internal fun ComposeDialog.configureUndecoratedTransparentSurface() {
    isUndecorated = true
    isTransparent = true
    isResizable = false
    defaultCloseOperation = JDialog.DO_NOTHING_ON_CLOSE
    rootPane.putClientProperty("Window.shadow", java.lang.Boolean.FALSE)
    rootPane.isOpaque = false
    rootPane.background = TRANSPARENT_AWT_COLOR
    (layeredPane as? JComponent)?.apply {
        isOpaque = false
        background = TRANSPARENT_AWT_COLOR
    }
    (contentPane as? JComponent)?.apply {
        isOpaque = false
        background = TRANSPARENT_AWT_COLOR
    }
}

/**
 * Returns `true` when [focusedWindow] is [window] itself or a transient popup window owned
 * directly or transitively (through other popups) by [window].
 *
 * Non-popup owned windows (such as secondary dialogs or palettes) stop traversal so that opening a
 * dialog or focusing a popup inside a secondary dialog does not keep its owner active.
 */
internal fun <T : Any> isWindowOrOwnedPopupFocused(
    window: T,
    focusedWindow: T?,
    isPopup: (T) -> Boolean,
    ownerOf: (T) -> T?,
): Boolean {
    if (focusedWindow == null) return false
    if (focusedWindow === window) return true
    if (!isPopup(focusedWindow)) return false
    var ancestor = ownerOf(focusedWindow)
    var depth = 0
    while (ancestor != null && depth++ < 64) {
        if (ancestor === window) return true
        if (!isPopup(ancestor)) return false
        ancestor = ownerOf(ancestor)
    }
    return false
}

internal fun isWindowOrOwnedPopupFocused(
    window: AwtWindow,
    focusedWindow: AwtWindow?,
): Boolean = isWindowOrOwnedPopupFocused(
    window = window,
    focusedWindow = focusedWindow,
    isPopup = { it.type == AwtWindow.Type.POPUP },
    ownerOf = { it.owner },
)

/**
 * Resolves a stable non-popup owner window for a secondary dialog or popup.
 *
 * Transient `POPUP` windows (such as [PopupMenu] or [DropDownPopup]) are unwrapped to their nearest
 * non-popup ancestor because disposing a popup owner in AWT cascades `dispose()` to all of its
 * owned child windows, tearing down newly opened dialogs before they can be shown.
 */
internal fun <T : Any> resolveNonPopupOwnerWindow(
    providedWindow: T?,
    activeWindow: T?,
    focusedWindow: T?,
    showingWindows: Iterable<T>,
    isPopup: (T) -> Boolean,
    isDisplayable: (T) -> Boolean,
    ownerOf: (T) -> T?,
): T? {
    fun unwrapPopup(candidate: T?, requireDisplayable: Boolean): T? {
        var current = candidate
        var depth = 0
        while (current != null && depth++ < 64) {
            if (!isPopup(current)) {
                return current.takeIf { !requireDisplayable || isDisplayable(it) }
            }
            current = ownerOf(current)
        }
        return null
    }

    return unwrapPopup(providedWindow, requireDisplayable = false)
        ?: unwrapPopup(activeWindow, requireDisplayable = true)
        ?: unwrapPopup(focusedWindow, requireDisplayable = true)
        ?: showingWindows.firstOrNull { !isPopup(it) && isDisplayable(it) }
}

internal fun resolveOwnerAwtWindow(providedWindow: AwtWindow?): AwtWindow? {
    val focusManager = KeyboardFocusManager.getCurrentKeyboardFocusManager()
    return resolveNonPopupOwnerWindow(
        providedWindow = providedWindow,
        activeWindow = focusManager.activeWindow,
        focusedWindow = focusManager.focusedWindow,
        showingWindows = AwtWindow.getWindows().asList().filter { it.isShowing },
        isPopup = { it.type == AwtWindow.Type.POPUP },
        isDisplayable = { it.isDisplayable },
        ownerOf = { it.owner },
    )
}

private fun resolveAwtWindowActive(window: AwtWindow): Boolean {
    val focused = KeyboardFocusManager.getCurrentKeyboardFocusManager().focusedWindow
        ?: window.takeIf { it.isFocused }
    return isWindowOrOwnedPopupFocused(window, focused)
}

@Composable
internal fun rememberIsAwtWindowActive(
    window: AwtWindow,
    onActiveLost: () -> Unit = {},
): Boolean {
    val currentOnActiveLost by rememberUpdatedState(onActiveLost)
    var isActive by remember(window) {
        mutableStateOf(resolveAwtWindowActive(window))
    }

    DisposableEffect(window) {
        var disposed = false
        val focusManager = KeyboardFocusManager.getCurrentKeyboardFocusManager()

        fun updateActive(nextActive: Boolean) {
            if (disposed) return
            val wasActive = isActive
            if (wasActive != nextActive) {
                isActive = nextActive
                if (wasActive) {
                    currentOnActiveLost()
                }
            }
        }

        fun syncFromFocusManager() {
            updateActive(resolveAwtWindowActive(window))
        }

        syncFromFocusManager()

        val propertyListener = PropertyChangeListener { event ->
            val newFocused = event.newValue as? AwtWindow
            if (newFocused != null) {
                updateActive(isWindowOrOwnedPopupFocused(window, newFocused))
            } else {
                // Coalesce transient window -> null -> ownedPopup focus handoffs on the EDT so
                // opening or closing a dropdown/menu doesn't flicker the owner's title bar.
                SwingUtilities.invokeLater {
                    syncFromFocusManager()
                }
            }
        }

        val windowFocusListener = object : WindowFocusListener {
            override fun windowGainedFocus(e: WindowEvent?) {
                updateActive(true)
            }

            override fun windowLostFocus(e: WindowEvent?) {
                val opposite = e?.oppositeWindow
                if (opposite != null) {
                    updateActive(isWindowOrOwnedPopupFocused(window, opposite))
                } else {
                    SwingUtilities.invokeLater {
                        syncFromFocusManager()
                    }
                }
            }
        }

        focusManager.addPropertyChangeListener("focusedWindow", propertyListener)
        window.addWindowFocusListener(windowFocusListener)
        onDispose {
            disposed = true
            focusManager.removePropertyChangeListener("focusedWindow", propertyListener)
            window.removeWindowFocusListener(windowFocusListener)
        }
    }

    return isActive
}

@Composable
private fun TitleBarIconSlot(
    closeEnabled: Boolean,
    onOpenMenu: () -> Unit,
    onCloseRequested: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val currentCloseEnabled by rememberUpdatedState(closeEnabled)
    val currentOnOpenMenu by rememberUpdatedState(onOpenMenu)
    val currentOnClose by rememberUpdatedState(onCloseRequested)
    val doubleTapTimeoutMillis = LocalViewConfiguration.current.doubleTapTimeoutMillis

    Box(
        modifier = Modifier
            .size(16.dp)
            .pointerInput(doubleTapTimeoutMillis) {
                var lastTapMark: TimeMark? = null
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        if (event.type != PointerEventType.Press) continue
                        val change = event.changes.firstOrNull { it.pressed && !it.isConsumed } ?: continue
                        if (!event.buttons.isPrimaryPressed) continue
                        change.consume()

                        val now = TimeSource.Monotonic.markNow()
                        val previous = lastTapMark
                        if (previous != null && previous.elapsedNow().inWholeMilliseconds <= doubleTapTimeoutMillis) {
                            lastTapMark = null
                            if (currentCloseEnabled) {
                                currentOnClose()
                            }
                        } else {
                            lastTapMark = now
                            currentOnOpenMenu()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
        content = { icon() },
    )
}

internal fun Modifier.titleBarGestures(
    maximizable: Boolean,
    canDrag: Boolean,
    isCancelled: () -> Boolean,
    onToggleMaximize: () -> Unit,
    onMoveStart: () -> WindowBounds,
    onMoveUpdate: (WindowBounds) -> Unit,
    onMoveEnd: (WindowBounds) -> Unit,
    onMoveCancel: () -> Unit,
): Modifier = composed {
    val currentMaximizable by rememberUpdatedState(maximizable)
    val currentCanDrag by rememberUpdatedState(canDrag)
    val currentIsCancelled by rememberUpdatedState(isCancelled)
    val currentToggleMaximize by rememberUpdatedState(onToggleMaximize)
    val currentMoveStart by rememberUpdatedState(onMoveStart)
    val currentMoveUpdate by rememberUpdatedState(onMoveUpdate)
    val currentMoveEnd by rememberUpdatedState(onMoveEnd)
    val currentMoveCancel by rememberUpdatedState(onMoveCancel)
    val doubleTapTimeoutMillis = LocalViewConfiguration.current.doubleTapTimeoutMillis

    pointerInput(doubleTapTimeoutMillis) {
        var lastTapMark: TimeMark? = null
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                if (event.type != PointerEventType.Press) continue
                if (!event.buttons.isPrimaryPressed) continue
                val now = TimeSource.Monotonic.markNow()
                val previous = lastTapMark
                if (previous != null && previous.elapsedNow().inWholeMilliseconds <= doubleTapTimeoutMillis) {
                    lastTapMark = null
                    if (currentMaximizable) {
                        currentToggleMaximize()
                    }
                } else {
                    lastTapMark = now
                }
            }
        }
    }.pointerInput(Unit) {
        var startBounds: WindowBounds? = null
        var lastBounds: WindowBounds? = null
        var dragOffset = Offset.Zero
        detectDragGestures(
            onDragStart = {
                if (!currentCanDrag) return@detectDragGestures
                dragOffset = Offset.Zero
                val initial = currentMoveStart()
                startBounds = initial
                lastBounds = initial
            },
            onDrag = { change, dragAmount ->
                val initial = startBounds ?: return@detectDragGestures
                if (currentIsCancelled()) return@detectDragGestures
                change.consume()
                dragOffset += dragAmount
                val updated = moveWindowBounds(
                    bounds = initial,
                    deltaX = dragOffset.x.toDp(),
                    deltaY = dragOffset.y.toDp(),
                )
                lastBounds = updated
                currentMoveUpdate(updated)
            },
            onDragEnd = {
                val finalBounds = lastBounds
                startBounds = null
                lastBounds = null
                if (finalBounds != null && !currentIsCancelled()) {
                    currentMoveEnd(finalBounds)
                }
            },
            onDragCancel = {
                startBounds = null
                lastBounds = null
                currentMoveCancel()
            },
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
internal fun Modifier.windowResizeHandle(
    enabled: Boolean,
    handleSize: Dp,
    minSize: DpSize,
    isCancelled: () -> Boolean,
    onResizeStart: () -> WindowBounds,
    onResizeUpdate: (WindowBounds) -> Unit,
    onResizeEnd: (WindowBounds) -> Unit,
    onResizeCancel: () -> Unit,
): Modifier = if (!enabled) this else composed {
    var hoverEdge by remember { mutableStateOf<WindowResizeEdge?>(null) }
    var draggingEdge by remember { mutableStateOf<WindowResizeEdge?>(null) }
    val currentMinSize by rememberUpdatedState(minSize)
    val currentIsCancelled by rememberUpdatedState(isCancelled)
    val currentResizeStart by rememberUpdatedState(onResizeStart)
    val currentResizeUpdate by rememberUpdatedState(onResizeUpdate)
    val currentResizeEnd by rememberUpdatedState(onResizeEnd)
    val currentResizeCancel by rememberUpdatedState(onResizeCancel)

    val pointerScheme = Win9xTheme.pointerScheme
    val cornerSize = (handleSize * 3).coerceAtLeast(16.dp)
    val activeEdge = draggingEdge ?: hoverEdge

    win9xPointerHoverIcon(
        icon = resizePointerIcon(activeEdge, pointerScheme),
        overrideDescendants = draggingEdge != null,
    )
        .onPointerEvent(PointerEventType.Exit, pass = PointerEventPass.Initial) {
            if (draggingEdge == null) {
                hoverEdge = null
            }
        }
        .onPointerEvent(PointerEventType.Enter, pass = PointerEventPass.Initial) { event ->
            if (draggingEdge != null) return@onPointerEvent
            val position = event.changes.firstOrNull()?.position ?: return@onPointerEvent
            hoverEdge = resolveResizeEdge(
                position = position,
                size = size,
                handlePx = handleSize.toPx(),
                cornerPx = cornerSize.toPx(),
            )
        }
        .onPointerEvent(PointerEventType.Move, pass = PointerEventPass.Initial) { event ->
            if (draggingEdge != null) return@onPointerEvent
            val position = event.changes.firstOrNull()?.position ?: return@onPointerEvent
            hoverEdge = resolveResizeEdge(
                position = position,
                size = size,
                handlePx = handleSize.toPx(),
                cornerPx = cornerSize.toPx(),
            )
        }
        .pointerInput(Unit) {
            var startBounds: WindowBounds? = null
            var lastBounds: WindowBounds? = null
            var totalDrag = Offset.Zero

            detectDragGestures(
                onDragStart = {
                    val edge = hoverEdge ?: return@detectDragGestures
                    draggingEdge = edge
                    totalDrag = Offset.Zero
                    val initial = currentResizeStart()
                    startBounds = initial
                    lastBounds = initial
                },
                onDrag = { change, dragAmount ->
                    val edge = draggingEdge ?: return@detectDragGestures
                    val initial = startBounds ?: return@detectDragGestures
                    if (currentIsCancelled()) return@detectDragGestures
                    change.consume()
                    totalDrag += dragAmount
                    val updated = resizeWindowBounds(
                        initial = initial,
                        edge = edge,
                        deltaX = totalDrag.x.toDp(),
                        deltaY = totalDrag.y.toDp(),
                        minSize = currentMinSize,
                    )
                    lastBounds = updated
                    currentResizeUpdate(updated)
                },
                onDragEnd = {
                    val finalBounds = lastBounds
                    draggingEdge = null
                    startBounds = null
                    lastBounds = null
                    if (finalBounds != null && !currentIsCancelled()) {
                        currentResizeEnd(finalBounds)
                    }
                },
                onDragCancel = {
                    draggingEdge = null
                    startBounds = null
                    lastBounds = null
                    currentResizeCancel()
                },
            )
        }
}
