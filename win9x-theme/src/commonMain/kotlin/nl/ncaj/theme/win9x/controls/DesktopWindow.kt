package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.ncaj.theme.win9x.LocalMnemonicRegistry
import nl.ncaj.theme.win9x.LocalWin9xSoundPlayer
import nl.ncaj.theme.win9x.MnemonicRegistry
import nl.ncaj.theme.win9x.Win9xSoundEvent
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.handleMnemonicKeyEvent
import nl.ncaj.theme.win9x.resizePointerIcon
import nl.ncaj.theme.win9x.win9xPointerHoverIcon
import nl.ncaj.theme.win9x.win9xContextMenu
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * State holder for an interactive in-viewport [DesktopWindow].
 */
@Stable
class DesktopWindowState(
    initialSize: DpSize = DpSize(675.dp, 600.dp),
    initialPosition: DpOffset? = null,
    initialMaximized: Boolean = false,
    initialMinimized: Boolean = false,
) {
    /** Floating (non-maximized) size of the window. */
    var size: DpSize by mutableStateOf(initialSize)

    /** Floating (non-maximized) top-left position, or `null` to stay centered until moved. */
    var position: DpOffset? by mutableStateOf(initialPosition)

    /** Whether the window currently fills its parent desktop viewport. */
    var isMaximized: Boolean by mutableStateOf(initialMaximized)

    /** Whether the window is currently minimized. */
    var isMinimized: Boolean by mutableStateOf(initialMinimized)
}

/**
 * Remembers a [DesktopWindowState] across recompositions.
 */
@Composable
fun rememberDesktopWindowState(
    initialSize: DpSize = DpSize(675.dp, 600.dp),
    initialPosition: DpOffset? = null,
    initialMaximized: Boolean = false,
    initialMinimized: Boolean = false,
): DesktopWindowState = remember {
    DesktopWindowState(
        initialSize = initialSize,
        initialPosition = initialPosition,
        initialMaximized = initialMaximized,
        initialMinimized = initialMinimized,
    )
}

private enum class DesktopWindowKeyboardMode {
    Move,
    Size,
}

internal fun resolveResizeEdge(
    position: Offset,
    size: IntSize,
    handlePx: Float,
    cornerPx: Float,
): WindowResizeEdge? {
    if ((size.width <= 0) || (size.height <= 0)) return null
    val widthPx = size.width.toFloat()
    val heightPx = size.height.toFloat()
    if ((position.x < 0f) || (position.y < 0f) || (position.x > widthPx) || (position.y > heightPx)) {
        return null
    }
    val onNorth = position.y <= handlePx
    val onSouth = position.y >= heightPx - handlePx
    val onWest = position.x <= handlePx
    val onEast = position.x >= widthPx - handlePx
    if (!onNorth && !onSouth && !onWest && !onEast) return null

    val nearNorth = position.y <= cornerPx
    val nearSouth = position.y >= heightPx - cornerPx
    val nearWest = position.x <= cornerPx
    val nearEast = position.x >= widthPx - cornerPx
    return when {
        nearWest && nearNorth -> WindowResizeEdge.NorthWest
        nearEast && nearNorth -> WindowResizeEdge.NorthEast
        nearWest && nearSouth -> WindowResizeEdge.SouthWest
        nearEast && nearSouth -> WindowResizeEdge.SouthEast
        onNorth -> WindowResizeEdge.North
        onEast -> WindowResizeEdge.East
        onSouth -> WindowResizeEdge.South
        onWest -> WindowResizeEdge.West
        else -> null
    }
}

internal fun clampDesktopWindowMove(
    bounds: WindowBounds,
    containerSize: DpSize,
    minVisibleWidth: Dp = 64.dp,
    minTitleBarHeight: Dp = 24.dp,
): WindowBounds {
    if (containerSize.width <= 0.dp || containerSize.height <= 0.dp) return bounds
    val visibleHorizontal = minOf(minVisibleWidth, bounds.width)
    val minX = -(bounds.width - visibleHorizontal).coerceAtLeast(0.dp)
    val maxX = (containerSize.width - visibleHorizontal).coerceAtLeast(minX)
    val maxY = (containerSize.height - minTitleBarHeight).coerceAtLeast(0.dp)
    return bounds.copy(
        x = bounds.x.coerceIn(minX, maxX),
        y = bounds.y.coerceIn(0.dp, maxY),
    )
}

internal fun clampDesktopWindowResize(
    bounds: WindowBounds,
    edge: WindowResizeEdge,
    containerSize: DpSize,
    minSize: DpSize,
): WindowBounds {
    if (containerSize.width <= 0.dp || containerSize.height <= 0.dp) return bounds

    val (clampedX, clampedWidth) = when (edge) {
        WindowResizeEdge.East, WindowResizeEdge.NorthEast, WindowResizeEdge.SouthEast -> {
            val maxW = (containerSize.width - bounds.x).coerceAtLeast(minSize.width)
            bounds.x to bounds.width.coerceIn(minSize.width, maxW)
        }

        WindowResizeEdge.West, WindowResizeEdge.NorthWest, WindowResizeEdge.SouthWest -> {
            val rightEdge = bounds.x + bounds.width
            val nextX = bounds.x.coerceAtLeast(0.dp)
            val nextWidth = (rightEdge - nextX).coerceAtLeast(minSize.width)
            (rightEdge - nextWidth) to nextWidth
        }

        WindowResizeEdge.North, WindowResizeEdge.South -> bounds.x to bounds.width
    }

    val (clampedY, clampedHeight) = when (edge) {
        WindowResizeEdge.South, WindowResizeEdge.SouthEast, WindowResizeEdge.SouthWest -> {
            val maxH = (containerSize.height - bounds.y).coerceAtLeast(minSize.height)
            bounds.y to bounds.height.coerceIn(minSize.height, maxH)
        }

        WindowResizeEdge.North, WindowResizeEdge.NorthEast, WindowResizeEdge.NorthWest -> {
            val bottomEdge = bounds.y + bounds.height
            val nextY = bounds.y.coerceAtLeast(0.dp)
            val nextHeight = (bottomEdge - nextY).coerceAtLeast(minSize.height)
            (bottomEdge - nextHeight) to nextHeight
        }

        WindowResizeEdge.East, WindowResizeEdge.West -> bounds.y to bounds.height
    }

    return WindowBounds(
        x = clampedX,
        y = clampedY,
        width = clampedWidth,
        height = clampedHeight,
    )
}

internal fun resolveDesktopWindowBounds(
    state: DesktopWindowState,
    containerSize: DpSize,
    minSize: DpSize,
): WindowBounds {
    if (state.isMaximized && containerSize.width > 0.dp && containerSize.height > 0.dp) {
        return WindowBounds(
            x = 0.dp,
            y = 0.dp,
            width = containerSize.width,
            height = containerSize.height,
        )
    }

    val clampedWidth = state.size.width.coerceAtLeast(minSize.width)
    val clampedHeight = state.size.height.coerceAtLeast(minSize.height)
    val rawPos = state.position ?: DpOffset(
        x = ((containerSize.width - clampedWidth) / 2f).coerceAtLeast(0.dp),
        y = ((containerSize.height - clampedHeight) / 2f).coerceAtLeast(0.dp),
    )
    return clampDesktopWindowMove(
        bounds = WindowBounds(
            x = rawPos.x,
            y = rawPos.y,
            width = clampedWidth,
            height = clampedHeight,
        ),
        containerSize = containerSize,
    )
}

/**
 * Interactive in-viewport Windows 9x window matching the desktop JVM `Window` feature set:
 * title-bar dragging, double-click maximize/restore, 8-edge & corner resizing with resize cursors,
 * lower-right [SizeGrip], Minimize/Maximize/Close title buttons, title-bar icon menu & system
 * menu (`Alt+Space`, right-click, keyboard Move/Size), `Alt` menu-bar toggle, and mnemonics.
 *
 * Place inside a desktop container (for example `Box(Modifier.fillMaxSize())`). When
 * [DesktopWindowState.isMinimized] is `true`, the window is hidden so the host can display a
 * minimized restore control or taskbar entry.
 */
@Composable
fun DesktopWindow(
    title: String,
    onCloseRequested: () -> Unit,
    modifier: Modifier = Modifier,
    state: DesktopWindowState = rememberDesktopWindowState(),
    style: WindowStyle = WindowStyle.Primary,
    isActive: Boolean = true,
    closeEnabled: Boolean = true,
    maximizable: Boolean = style == WindowStyle.Primary,
    minimizable: Boolean = style == WindowStyle.Primary,
    resizable: Boolean = style == WindowStyle.Primary,
    showSizeGrip: Boolean = resizable && style != WindowStyle.Palette,
    minSize: DpSize = DpSize(180.dp, 100.dp),
    onActivate: (() -> Unit)? = null,
    onHelpRequested: (() -> Unit)? = null,
    onKeyEvent: ((KeyEvent) -> Boolean)? = null,
    icon: @Composable (() -> Unit)? = null,
    menuBar: (@Composable () -> Unit)? = null,
    statusBar: (StatusBarScope.() -> Unit)? = null,
    statusBarMessage: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val soundPlayer = LocalWin9xSoundPlayer.current
    val currentSoundPlayer by rememberUpdatedState(soundPlayer)
    var wasMinimized by remember { mutableStateOf(state.isMinimized) }
    LaunchedEffect(state.isMinimized) {
        if (wasMinimized && !state.isMinimized) {
            currentSoundPlayer(Win9xSoundEvent.RestoreUp)
        }
        wasMinimized = state.isMinimized
    }

    if (state.isMinimized) return

    var showWindowMenu by remember { mutableStateOf(false) }
    var windowMenuOffset by remember { mutableStateOf(IntOffset.Zero) }
    var barHeightPx by remember { mutableIntStateOf(0) }
    var barHeight by remember { mutableStateOf(18.dp) }
    var altPressedAlone by remember { mutableStateOf(false) }
    var keyboardMode by remember { mutableStateOf<DesktopWindowKeyboardMode?>(null) }
    var keyboardResizeEdge by remember { mutableStateOf<WindowResizeEdge?>(null) }
    var outlineBounds by remember { mutableStateOf<WindowBounds?>(null) }
    var hoverEdge by remember { mutableStateOf<WindowResizeEdge?>(null) }
    var draggingEdge by remember { mutableStateOf<WindowResizeEdge?>(null) }

    val menuBarHostController = remember { MenuBarHostController() }
    val mnemonicRegistry = remember { MnemonicRegistry() }
    val focusRequester = remember { FocusRequester() }
    val density = LocalDensity.current
    val currentOnClose by rememberUpdatedState(onCloseRequested)
    val currentOnActivate by rememberUpdatedState(onActivate)
    val currentOnKeyEvent by rememberUpdatedState(onKeyEvent)

    val effectiveMaximizable = style == WindowStyle.Primary && maximizable
    val effectiveMinimizable = style == WindowStyle.Primary && minimizable
    val effectiveResizable = resizable && !state.isMaximized
    val effectiveMinSize = DpSize(
        width = minSize.width.coerceAtLeast(100.dp),
        height = minSize.height.coerceAtLeast(barHeight + (Win9xTheme.borderWidthDp * 2) + 40.dp),
    )

    LaunchedEffect(effectiveResizable) {
        if (!effectiveResizable) {
            hoverEdge = null
            draggingEdge = null
        }
    }

    LaunchedEffect(keyboardMode) {
        if (keyboardMode != null) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val pointerScheme = Win9xTheme.pointerScheme

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .then(
                when {
                    draggingEdge != null -> Modifier.win9xPointerHoverIcon(
                        resizePointerIcon(draggingEdge, pointerScheme),
                        overrideDescendants = true,
                    )

                    keyboardMode == DesktopWindowKeyboardMode.Move -> Modifier.win9xPointerHoverIcon(
                        pointerScheme.move,
                        overrideDescendants = true,
                    )

                    else -> Modifier
                },
            ),
    ) {
        val containerSize = DpSize(maxWidth, maxHeight)
        val currentBounds = resolveDesktopWindowBounds(
            state = state,
            containerSize = containerSize,
            minSize = effectiveMinSize,
        )
        val currentBoundsState by rememberUpdatedState(currentBounds)
        val currentContainerSize by rememberUpdatedState(containerSize)
        val currentEffectiveMinSize by rememberUpdatedState(effectiveMinSize)
        val currentEffectiveResizable by rememberUpdatedState(effectiveResizable)
        val currentEffectiveMaximizable by rememberUpdatedState(effectiveMaximizable)
        val currentCloseEnabled by rememberUpdatedState(closeEnabled)

        fun applyBounds(bounds: WindowBounds) {
            state.position = DpOffset(bounds.x, bounds.y)
            state.size = DpSize(bounds.width, bounds.height)
        }

        fun toggleMaximize() {
            if (!currentEffectiveMaximizable) return
            if (!state.isMaximized && state.position == null) {
                state.position = DpOffset(currentBoundsState.x, currentBoundsState.y)
            }
            val nextMaximized = !state.isMaximized
            state.isMaximized = nextMaximized
            currentSoundPlayer(
                if (nextMaximized) Win9xSoundEvent.Maximize else Win9xSoundEvent.RestoreDown,
            )
        }

        fun minimizeWindow() {
            if (!state.isMinimized) {
                state.isMinimized = true
                currentSoundPlayer(Win9xSoundEvent.Minimize)
            }
        }

        fun startKeyboardMode(mode: DesktopWindowKeyboardMode) {
            outlineBounds = currentBoundsState
            keyboardResizeEdge = null
            keyboardMode = mode
        }

        fun cancelKeyboardMode() {
            outlineBounds = null
            keyboardResizeEdge = null
            keyboardMode = null
        }

        fun commitKeyboardMode() {
            outlineBounds?.let { applyBounds(it) }
            outlineBounds = null
            keyboardResizeEdge = null
            keyboardMode = null
        }

        fun handlePreviewKeyEvent(event: KeyEvent): Boolean {
            val isAltKey = event.key == Key.AltLeft || event.key == Key.AltRight
            if (isAltKey) {
                if (event.type == KeyEventType.KeyDown) {
                    altPressedAlone = true
                } else if (event.type == KeyEventType.KeyUp && altPressedAlone) {
                    altPressedAlone = false
                    if (keyboardMode == null && !showWindowMenu && menuBarHostController.toggleMenuBar()) {
                        return true
                    }
                }
                return false
            }
            if (event.type == KeyEventType.KeyDown) {
                altPressedAlone = false
            }
            if (event.type != KeyEventType.KeyDown) return false

            val activeKeyboardMode = keyboardMode
            if (activeKeyboardMode != null) {
                if (event.key == Key.Escape) {
                    cancelKeyboardMode()
                    return true
                }
                if (event.key == Key.Enter || event.key == Key.NumPadEnter) {
                    commitKeyboardMode()
                    return true
                }
                val step = if (event.isCtrlPressed) 1.dp else 8.dp
                val activeBounds = outlineBounds ?: currentBoundsState
                if (activeKeyboardMode == DesktopWindowKeyboardMode.Move) {
                    val moved = when (event.key) {
                        Key.DirectionLeft -> moveWindowBounds(activeBounds, -step, 0.dp)
                        Key.DirectionRight -> moveWindowBounds(activeBounds, step, 0.dp)
                        Key.DirectionUp -> moveWindowBounds(activeBounds, 0.dp, -step)
                        Key.DirectionDown -> moveWindowBounds(activeBounds, 0.dp, step)
                        else -> return false
                    }
                    outlineBounds = clampDesktopWindowMove(moved, currentContainerSize)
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
                    val (dx, dy) = when (event.key) {
                        Key.DirectionLeft -> -step to 0.dp
                        Key.DirectionRight -> step to 0.dp
                        Key.DirectionUp -> 0.dp to -step
                        Key.DirectionDown -> 0.dp to step
                        else -> 0.dp to 0.dp
                    }
                    val resized = resizeWindowBounds(
                        initial = activeBounds,
                        edge = targetEdge,
                        deltaX = dx,
                        deltaY = dy,
                        minSize = currentEffectiveMinSize,
                    )
                    outlineBounds = clampDesktopWindowResize(
                        bounds = resized,
                        edge = targetEdge,
                        containerSize = currentContainerSize,
                        minSize = currentEffectiveMinSize,
                    )
                    return true
                }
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
            if (event.isAltPressed && event.key == Key.F4 && currentCloseEnabled) {
                currentOnClose()
                return true
            }
            if (!showWindowMenu && handleMnemonicKeyEvent(event, mnemonicRegistry, allowUnmodifiedKey = false)) {
                return true
            }
            return false
        }

        val gripComposable: (@Composable () -> Unit)? = if (showSizeGrip && effectiveResizable) {
            {
                var gripStartBounds by remember { mutableStateOf<WindowBounds?>(null) }
                var gripTotalDelta by remember { mutableStateOf(Offset.Zero) }
                SizeGrip(
                    modifier = Modifier.win9xPointerHoverIcon(pointerScheme.northWestSouthEastResize),
                    onDragStart = {
                        draggingEdge = WindowResizeEdge.SouthEast
                        gripStartBounds = currentBoundsState
                        gripTotalDelta = Offset.Zero
                        outlineBounds = currentBoundsState
                    },
                    onDrag = { delta ->
                        val start = gripStartBounds ?: return@SizeGrip
                        gripTotalDelta += delta
                        val resized = with(density) {
                            resizeWindowBounds(
                                initial = start,
                                edge = WindowResizeEdge.SouthEast,
                                deltaX = gripTotalDelta.x.toDp(),
                                deltaY = gripTotalDelta.y.toDp(),
                                minSize = currentEffectiveMinSize,
                            )
                        }
                        outlineBounds = clampDesktopWindowResize(
                            bounds = resized,
                            edge = WindowResizeEdge.SouthEast,
                            containerSize = currentContainerSize,
                            minSize = currentEffectiveMinSize,
                        )
                    },
                    onDragEnd = {
                        outlineBounds?.let { applyBounds(it) }
                        outlineBounds = null
                        gripStartBounds = null
                        draggingEdge = null
                    },
                    onDragCancel = {
                        outlineBounds = null
                        gripStartBounds = null
                        draggingEdge = null
                    },
                )
            }
        } else {
            null
        }

        val handleSize = 5.dp
        val cornerSize = 16.dp
        val activeEdge = if (effectiveResizable) (draggingEdge ?: hoverEdge) else null

        val resizeModifier = if (effectiveResizable) {
            Modifier
                .win9xPointerHoverIcon(resizePointerIcon(activeEdge, pointerScheme))
                .pointerInput(Unit) {
                    val handlePx = handleSize.toPx()
                    val cornerPx = cornerSize.toPx()
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            when (event.type) {
                                PointerEventType.Move, PointerEventType.Enter -> {
                                    if (draggingEdge == null) {
                                        val pos = event.changes.firstOrNull()?.position
                                        hoverEdge = pos?.let {
                                            resolveResizeEdge(it, size, handlePx, cornerPx)
                                        }
                                    }
                                }

                                PointerEventType.Exit -> {
                                    if (draggingEdge == null) {
                                        hoverEdge = null
                                    }
                                }
                            }
                        }
                    }
                }
                .pointerInput(Unit) {
                    val handlePx = handleSize.toPx()
                    val cornerPx = cornerSize.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        if (!currentEffectiveResizable) return@awaitEachGesture
                        val edge = resolveResizeEdge(down.position, size, handlePx, cornerPx)
                            ?: return@awaitEachGesture
                        down.consume()
                        draggingEdge = edge
                        val start = currentBoundsState
                        var totalDrag = Offset.Zero
                        var latestOutline = start
                        var releasedCleanly = false
                        outlineBounds = start
                        try {
                            val pointerId = down.id
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                val delta = change.position - change.previousPosition
                                if (delta != Offset.Zero) {
                                    totalDrag += delta
                                    val resized = resizeWindowBounds(
                                        initial = start,
                                        edge = edge,
                                        deltaX = totalDrag.x.toDp(),
                                        deltaY = totalDrag.y.toDp(),
                                        minSize = currentEffectiveMinSize,
                                    )
                                    latestOutline = clampDesktopWindowResize(
                                        bounds = resized,
                                        edge = edge,
                                        containerSize = currentContainerSize,
                                        minSize = currentEffectiveMinSize,
                                    )
                                    outlineBounds = latestOutline
                                }
                                if (!change.pressed) {
                                    change.consume()
                                    releasedCleanly = true
                                    break
                                }
                                if (delta != Offset.Zero) {
                                    change.consume()
                                }
                            }
                            if (releasedCleanly) {
                                applyBounds(latestOutline)
                            }
                        } finally {
                            outlineBounds = null
                            draggingEdge = null
                        }
                    }
                }
        } else {
            Modifier
        }

        CompositionLocalProvider(
            LocalMenuBarHostController provides menuBarHostController,
            LocalMnemonicRegistry provides mnemonicRegistry,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = currentBounds.x, y = currentBounds.y)
                    .size(width = currentBounds.width, height = currentBounds.height)
                    .then(modifier),
            ) {
                Window(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (onActivate != null) {
                                Modifier.pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            if (event.type == PointerEventType.Press) {
                                                currentOnActivate?.invoke()
                                            }
                                        }
                                    }
                                }
                            } else {
                                Modifier
                            }
                        )
                        .focusRequester(focusRequester)
                        .then(if (keyboardMode != null) Modifier.focusable() else Modifier)
                        .onPreviewKeyEvent(::handlePreviewKeyEvent)
                        .onKeyEvent { event -> currentOnKeyEvent?.invoke(event) ?: false }
                        .then(resizeModifier),
                isActive = isActive,
                menuBar = menuBar,
                statusBar = statusBar,
                statusBarMessage = statusBarMessage,
                sizeGrip = gripComposable,
                minHeight = effectiveMinSize.height,
                titleBar = {
                    Box {
                        val colorScheme = Win9xTheme.colorScheme
                        val captionColor = if (isActive) {
                            colorScheme.captionText
                        } else {
                            colorScheme.inactiveCaptionText
                        }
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
                            isActive = isActive,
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
                                DesktopTitleBarIconSlot(
                                    closeEnabled = closeEnabled,
                                    onOpenMenu = {
                                        windowMenuOffset = IntOffset(0, barHeightPx)
                                        showWindowMenu = true
                                    },
                                    onCloseRequested = { if (currentCloseEnabled) currentOnClose() },
                                    icon = icon,
                                )
                            }

                            val doubleTapTimeoutMillis = LocalViewConfiguration.current.doubleTapTimeoutMillis
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .pointerInput(doubleTapTimeoutMillis) {
                                        var lastTapMark: TimeMark? = null
                                        awaitPointerEventScope {
                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Main)
                                                if (event.type != PointerEventType.Press) continue
                                                if (!event.buttons.isPrimaryPressed) continue
                                                val now = TimeSource.Monotonic.markNow()
                                                val previous = lastTapMark
                                                if (previous != null &&
                                                    previous.elapsedNow().inWholeMilliseconds <= doubleTapTimeoutMillis
                                                ) {
                                                    lastTapMark = null
                                                    toggleMaximize()
                                                } else {
                                                    lastTapMark = now
                                                }
                                            }
                                        }
                                    }
                                    .pointerInput(Unit) {
                                        var startBounds: WindowBounds? = null
                                        var totalDrag = Offset.Zero
                                        detectDragGestures(
                                            onDragStart = {
                                                if (state.isMaximized) return@detectDragGestures
                                                startBounds = currentBoundsState
                                                totalDrag = Offset.Zero
                                                outlineBounds = currentBoundsState
                                            },
                                            onDrag = { change, dragAmount ->
                                                val start = startBounds ?: return@detectDragGestures
                                                if (state.isMaximized) return@detectDragGestures
                                                change.consume()
                                                totalDrag += dragAmount
                                                val moved = moveWindowBounds(
                                                    bounds = start,
                                                    deltaX = totalDrag.x.toDp(),
                                                    deltaY = totalDrag.y.toDp(),
                                                )
                                                outlineBounds = clampDesktopWindowMove(
                                                    bounds = moved,
                                                    containerSize = currentContainerSize,
                                                )
                                            },
                                            onDragEnd = {
                                                outlineBounds?.let { applyBounds(it) }
                                                outlineBounds = null
                                                startBounds = null
                                            },
                                            onDragCancel = {
                                                outlineBounds = null
                                                startBounds = null
                                            },
                                        )
                                    }
                                    .padding(horizontal = 2.dp),
                            ) {
                                Text(
                                    text = title,
                                    style = captionStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            WindowTitleBarButtons(
                                onCloseClick = { if (currentCloseEnabled) currentOnClose() },
                                style = style,
                                closeEnabled = closeEnabled,
                                minimizable = effectiveMinimizable,
                                maximizable = effectiveMaximizable,
                                isMaximized = state.isMaximized,
                                onMinimizeClick = ::minimizeWindow,
                                onMaximizeOrRestoreClick = ::toggleMaximize,
                                onHelpClick = onHelpRequested,
                            )
                        }

                        if (showWindowMenu) {
                            val items = resolveWindowSystemMenuItems(
                                style = style,
                                isMaximized = state.isMaximized,
                                resizable = resizable,
                                minimizable = effectiveMinimizable,
                                maximizable = effectiveMaximizable,
                                closeEnabled = closeEnabled,
                                supportsAlwaysOnTop = false,
                            )
                            PopupMenu(
                                offset = windowMenuOffset,
                                onDismissRequested = { showWindowMenu = false },
                                menu = { menuState ->
                                    items.forEachIndexed { index, item ->
                                        if (item.action == WindowSystemMenuAction.Close && index > 0) {
                                            MenuItemDivider()
                                        }
                                        MenuItemLabel(
                                            label = item.label,
                                            modifier = Modifier.menuItem(item.action),
                                            selected = menuState.selectedItem == item.action,
                                            enabled = item.enabled,
                                            isDefault = item.isDefault,
                                            shortcut = item.shortcut,
                                            onClick = {
                                                showWindowMenu = false
                                                when (item.action) {
                                                    WindowSystemMenuAction.Restore -> {
                                                        if (state.isMaximized) {
                                                            state.isMaximized = false
                                                            currentSoundPlayer(Win9xSoundEvent.RestoreDown)
                                                        }
                                                    }

                                                    WindowSystemMenuAction.Move -> {
                                                        startKeyboardMode(DesktopWindowKeyboardMode.Move)
                                                    }

                                                    WindowSystemMenuAction.Size -> {
                                                        startKeyboardMode(DesktopWindowKeyboardMode.Size)
                                                    }

                                                    WindowSystemMenuAction.Minimize -> {
                                                        minimizeWindow()
                                                    }

                                                    WindowSystemMenuAction.Maximize -> {
                                                        if (!state.isMaximized) {
                                                            if (state.position == null) {
                                                                state.position = DpOffset(
                                                                    currentBoundsState.x,
                                                                    currentBoundsState.y,
                                                                )
                                                            }
                                                            state.isMaximized = true
                                                            currentSoundPlayer(Win9xSoundEvent.Maximize)
                                                        }
                                                    }

                                                    WindowSystemMenuAction.AlwaysOnTop -> Unit

                                                    WindowSystemMenuAction.Close -> {
                                                        if (currentCloseEnabled) currentOnClose()
                                                    }
                                                }
                                            },
                                        )
                                    }
                                },
                            )
                        }
                    }
                },
                content = content,
            )
            }
        }

        outlineBounds?.let { outline ->
            WindowDragOutlineOverlay(
                bounds = outline,
                resizable = resizable,
            )
        }
    }
}

@Composable
private fun DesktopTitleBarIconSlot(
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
                        if (previous != null &&
                            previous.elapsedNow().inWholeMilliseconds <= doubleTapTimeoutMillis
                        ) {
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
