package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import nl.ncaj.theme.win9x.LocalWin9xSoundPlayer
import nl.ncaj.theme.win9x.MnemonicScope
import nl.ncaj.theme.win9x.Win9xMetrics
import nl.ncaj.theme.win9x.Win9xSoundEvent
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.win9xPointerHoverIcon
import nl.ncaj.theme.win9x.win9xContextMenu
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

/**
 * Computes a centered screen position for a secondary window relative to its owner window,
 * clamped inside [screenBounds] so the window remains fully visible.
 */
internal fun computeCenteredWindowPosition(
    ownerOrigin: IntOffset,
    ownerSize: IntSize,
    windowSize: IntSize,
    screenBounds: IntRect,
): IntOffset {
    val centeredX = ownerOrigin.x + (ownerSize.width - windowSize.width) / 2
    val centeredY = ownerOrigin.y + (ownerSize.height - windowSize.height) / 2
    val maxX = (screenBounds.right - windowSize.width).coerceAtLeast(screenBounds.left)
    val maxY = (screenBounds.bottom - windowSize.height).coerceAtLeast(screenBounds.top)
    return IntOffset(
        x = centeredX.coerceIn(screenBounds.left, maxX),
        y = centeredY.coerceIn(screenBounds.top, maxY),
    )
}

/**
 * Clamps a center-relative [dragOffset] so a window of [windowSize] centered within
 * [containerSize] remains fully inside the container bounds.
 */
internal fun clampCenteredDragOffset(
    dragOffset: IntOffset,
    containerSize: IntSize,
    windowSize: IntSize,
): IntOffset {
    if (containerSize.width <= 0 || containerSize.height <= 0 ||
        windowSize.width <= 0 || windowSize.height <= 0
    ) {
        return dragOffset
    }
    val availableX = (containerSize.width - windowSize.width).coerceAtLeast(0)
    val availableY = (containerSize.height - windowSize.height).coerceAtLeast(0)
    val centeredX = (availableX / 2f).roundToInt()
    val centeredY = (availableY / 2f).roundToInt()
    return IntOffset(
        x = dragOffset.x.coerceIn(-centeredX, availableX - centeredX),
        y = dragOffset.y.coerceIn(-centeredY, availableY - centeredY),
    )
}

internal const val ModalFlashStepMillis: Long = 70L
internal const val ModalFlashToggleCount: Int = 6

internal val LocalSecondaryWindowFillHeight = staticCompositionLocalOf { false }

/**
 * Alternates a modal secondary window's active title-bar state between inactive and active when
 * [flashTrigger] increments (classic Windows 9x `FlashWindow` cue on blocked owner clicks).
 */
@Composable
internal fun rememberModalFlashIsActive(
    baseActive: Boolean,
    flashTrigger: Int,
): Boolean {
    var flashOverride by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(flashTrigger) {
        if (flashTrigger <= 0) return@LaunchedEffect
        try {
            repeat(ModalFlashToggleCount) { step ->
                flashOverride = step % 2 == 1
                delay(ModalFlashStepMillis.milliseconds)
            }
        } finally {
            flashOverride = null
        }
    }
    return flashOverride ?: baseActive
}

/**
 * Platform-specific host for Windows 9x secondary windows ([DialogBox], [MessageBox],
 * [PaletteWindow], etc.).
 *
 * On desktop JVM, secondary windows pop out into real undecorated OS dialogs owned by the parent
 * window so they can be freely dragged outside the parent window bounds. On Android and WasmJS,
 * they render in modal `Dialog` or modeless `Popup` overlays with in-viewport dragging.
 */
@Composable
internal expect fun SecondaryWindowHost(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    style: WindowStyle = WindowStyle.Secondary,
    modal: Boolean = true,
    isActive: Boolean = true,
    closeEnabled: Boolean = true,
    resizable: Boolean = false,
    alwaysOnTop: Boolean = false,
    onAlwaysOnTopChange: ((Boolean) -> Unit)? = null,
    onHelpRequested: (() -> Unit)? = null,
    onKeyEvent: ((KeyEvent) -> Boolean)? = null,
    minWidth: Dp = 240.dp,
    maxWidth: Dp = Win9xMetrics.secondaryWindowMaxWidth,
    minHeight: Dp = 80.dp,
    content: @Composable BoxScope.() -> Unit,
)

@Composable
internal fun InWindowSecondaryWindowHost(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    style: WindowStyle = WindowStyle.Secondary,
    modal: Boolean = true,
    isActive: Boolean = true,
    closeEnabled: Boolean = true,
    resizable: Boolean = false,
    alwaysOnTop: Boolean = false,
    onAlwaysOnTopChange: ((Boolean) -> Unit)? = null,
    onHelpRequested: (() -> Unit)? = null,
    onKeyEvent: ((KeyEvent) -> Boolean)? = null,
    minWidth: Dp = 240.dp,
    maxWidth: Dp = Win9xMetrics.secondaryWindowMaxWidth,
    minHeight: Dp = 80.dp,
    dialogProperties: DialogProperties = DialogProperties(
        dismissOnBackPress = closeEnabled,
        dismissOnClickOutside = false,
        usePlatformDefaultWidth = false,
    ),
    invertDragOutlineBackdrop: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    var dragOffset by remember { mutableStateOf(IntOffset.Zero) }
    var dragRemainder by remember { mutableStateOf(Offset.Zero) }
    var pendingDragOffset by remember { mutableStateOf<IntOffset?>(null) }
    var pendingResizeSize by remember { mutableStateOf<DpSize?>(null) }
    var manualSize by remember { mutableStateOf<DpSize?>(null) }
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var showWindowMenu by remember { mutableStateOf(false) }
    var windowMenuOffset by remember { mutableStateOf(IntOffset.Zero) }
    var titleBarHeightPx by remember { mutableIntStateOf(0) }
    var modalFlashTrigger by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val soundPlayer = LocalWin9xSoundPlayer.current
    val currentSoundPlayer by rememberUpdatedState(soundPlayer)
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    val currentOnKeyEvent by rememberUpdatedState(onKeyEvent)
    val effectiveActive = rememberModalFlashIsActive(baseActive = isActive, flashTrigger = modalFlashTrigger)

    fun centeredTopLeft(
        offset: IntOffset,
        windowPx: IntSize,
        viewportPx: IntSize,
    ): IntOffset {
        if (viewportPx.width <= 0 || viewportPx.height <= 0 || windowPx.width <= 0 || windowPx.height <= 0) {
            return IntOffset.Zero
        }
        val clamped = clampCenteredDragOffset(offset, viewportPx, windowPx)
        val availableX = (viewportPx.width - windowPx.width).coerceAtLeast(0)
        val availableY = (viewportPx.height - windowPx.height).coerceAtLeast(0)
        val baseX = (availableX / 2f).roundToInt()
        val baseY = (availableY / 2f).roundToInt()
        return IntOffset(
            x = (baseX + clamped.x).coerceIn(0, availableX),
            y = (baseY + clamped.y).coerceIn(0, availableY),
        )
    }

    val windowBody: @Composable () -> Unit = {
        val focusRequester = remember { FocusRequester() }
        var allowFallbackFocus by remember { mutableStateOf(false) }
        if (modal) {
            LaunchedEffect(Unit) {
                withFrameNanos { }
                if (!focusRequester.requestFocus(FocusDirection.Enter)) {
                    allowFallbackFocus = true
                }
            }
            LaunchedEffect(allowFallbackFocus) {
                if (allowFallbackFocus) {
                    focusRequester.requestFocus()
                }
            }
        }

        val currentManualSize = manualSize
        val sizeModifier = if (currentManualSize != null) {
            Modifier.size(currentManualSize)
        } else {
            Modifier
                .widthIn(min = minWidth, max = maxWidth)
                .width(IntrinsicSize.Max)
        }

        val sizeGripComposable: (@Composable () -> Unit)? = if (resizable) {
            {
                var resizeStartSize by remember { mutableStateOf<DpSize?>(null) }
                var resizeTotalDelta by remember { mutableStateOf(Offset.Zero) }
                val pointerScheme = Win9xTheme.pointerScheme
                SizeGrip(
                    modifier = Modifier.win9xPointerHoverIcon(pointerScheme.northWestSouthEastResize),
                    onDragStart = {
                        val start = with(density) {
                            manualSize ?: DpSize(
                                width = measuredSize.width.toDp(),
                                height = measuredSize.height.toDp(),
                            )
                        }
                        resizeStartSize = start
                        resizeTotalDelta = Offset.Zero
                        pendingResizeSize = start
                    },
                    onDrag = { delta ->
                        val start = resizeStartSize ?: return@SizeGrip
                        resizeTotalDelta += delta
                        with(density) {
                            val maxW = if (containerSize.width > 0) containerSize.width.toDp() else Dp.Infinity
                            val maxH = if (containerSize.height > 0) containerSize.height.toDp() else Dp.Infinity
                            pendingResizeSize = DpSize(
                                width = (start.width + resizeTotalDelta.x.toDp()).coerceIn(minWidth, maxW.coerceAtLeast(minWidth)),
                                height = (start.height + resizeTotalDelta.y.toDp()).coerceIn(minHeight, maxH.coerceAtLeast(minHeight)),
                            )
                        }
                    },
                    onDragEnd = {
                        pendingResizeSize?.let { nextSize ->
                            val prevSize = resizeStartSize
                            manualSize = nextSize
                            if (prevSize != null) {
                                with(density) {
                                    val dw = (nextSize.width - prevSize.width).toPx()
                                    val dh = (nextSize.height - prevSize.height).toPx()
                                    dragOffset = IntOffset(
                                        x = dragOffset.x + (dw / 2f).roundToInt(),
                                        y = dragOffset.y + (dh / 2f).roundToInt(),
                                    )
                                }
                            }
                        }
                        pendingResizeSize = null
                        resizeStartSize = null
                    },
                    onDragCancel = {
                        pendingResizeSize = null
                        resizeStartSize = null
                    },
                )
            }
        } else {
            null
        }

        MnemonicScope(
            modifier = Modifier
                .then(if (modal) Modifier.offset { dragOffset } else Modifier)
                .then(modifier)
                .then(sizeModifier)
                .onSizeChanged { newSize ->
                    measuredSize = newSize
                    dragOffset = clampCenteredDragOffset(
                        dragOffset = dragOffset,
                        containerSize = containerSize,
                        windowSize = newSize,
                    )
                }
                .onFocusChanged { state ->
                    if (state.hasFocus && !state.isFocused) {
                        allowFallbackFocus = false
                    }
                }
                .focusRequester(focusRequester)
                .then(if (allowFallbackFocus) Modifier.focusable() else Modifier)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when {
                        event.isAltPressed && event.key == Key.Spacebar -> {
                            windowMenuOffset = IntOffset(0, titleBarHeightPx)
                            showWindowMenu = true
                            true
                        }

                        event.isAltPressed && event.key == Key.F4 && closeEnabled -> {
                            currentOnDismiss()
                            true
                        }

                        else -> false
                    }
                }
                .onKeyEvent { event -> currentOnKeyEvent?.invoke(event) ?: false },
        ) {
            CompositionLocalProvider(
                LocalSecondaryWindowFillHeight provides (currentManualSize != null),
            ) {
                Window(
                    modifier = if (currentManualSize != null) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                    isActive = effectiveActive,
                    sizeGrip = sizeGripComposable,
                    fillContentHeight = currentManualSize != null,
                    minHeight = minHeight,
                titleBar = {
                    Box {
                        val colorScheme = Win9xTheme.colorScheme
                        val captionColor = if (effectiveActive) colorScheme.captionText else colorScheme.inactiveCaptionText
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
                            isActive = effectiveActive,
                            style = style,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { titleBarHeightPx = it.height }
                                .win9xContextMenu(
                                    pass = PointerEventPass.Initial,
                                    onOpenContextMenu = { offset ->
                                        windowMenuOffset = offset
                                        showWindowMenu = true
                                    },
                                ),
                        ) {
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .pointerInput(Unit) {
                                        var startDragOffset = IntOffset.Zero
                                        detectDragGestures(
                                            onDragStart = {
                                                startDragOffset = dragOffset
                                                dragRemainder = Offset.Zero
                                                pendingDragOffset = dragOffset
                                            },
                                            onDragEnd = {
                                                pendingDragOffset?.let { dragOffset = it }
                                                pendingDragOffset = null
                                                dragRemainder = Offset.Zero
                                            },
                                            onDragCancel = {
                                                pendingDragOffset = null
                                                dragRemainder = Offset.Zero
                                            },
                                        ) { change, dragAmount ->
                                            change.consume()
                                            dragRemainder += dragAmount
                                            val unclamped = IntOffset(
                                                x = startDragOffset.x + dragRemainder.x.roundToInt(),
                                                y = startDragOffset.y + dragRemainder.y.roundToInt(),
                                            )
                                            pendingDragOffset = clampCenteredDragOffset(
                                                dragOffset = unclamped,
                                                containerSize = containerSize,
                                                windowSize = measuredSize,
                                            )
                                        }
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
                                onCloseClick = { if (closeEnabled) currentOnDismiss() },
                                style = style,
                                closeEnabled = closeEnabled,
                                onHelpClick = onHelpRequested,
                            )
                        }

                        if (showWindowMenu) {
                            val items = resolveWindowSystemMenuItems(
                                style = style,
                                isMaximized = false,
                                resizable = resizable,
                                minimizable = false,
                                maximizable = false,
                                closeEnabled = closeEnabled,
                                supportsAlwaysOnTop = onAlwaysOnTopChange != null,
                            )
                            PopupMenu(
                                offset = windowMenuOffset,
                                onDismissRequested = { showWindowMenu = false },
                                menu = { menuState ->
                                    items.forEachIndexed { index, item ->
                                        if (item.action == WindowSystemMenuAction.Close && index > 0) {
                                            MenuItemDivider()
                                        }
                                        if (item.action == WindowSystemMenuAction.AlwaysOnTop) {
                                            MenuItemCheckBox(
                                                label = item.label,
                                                modifier = Modifier.menuItem(item.action),
                                                selected = menuState.selectedItem == item.action,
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
                                                selected = menuState.selectedItem == item.action,
                                                enabled = item.enabled,
                                                isDefault = item.isDefault,
                                                shortcut = item.shortcut,
                                                onClick = {
                                                    showWindowMenu = false
                                                    if (item.action == WindowSystemMenuAction.Close && closeEnabled) {
                                                        currentOnDismiss()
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
                content = content,
                )
            }
        }
    }

    val activeOutlineSizeDp: DpSize? = when {
        pendingResizeSize != null -> pendingResizeSize
        pendingDragOffset != null && measuredSize.width > 0 && measuredSize.height > 0 -> with(density) {
            DpSize(measuredSize.width.toDp(), measuredSize.height.toDp())
        }

        else -> null
    }

    if (modal) {
        Dialog(
            onDismissRequest = { if (closeEnabled) currentOnDismiss() },
            properties = dialogProperties,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { newSize ->
                        containerSize = newSize
                        dragOffset = clampCenteredDragOffset(
                            dragOffset = dragOffset,
                            containerSize = newSize,
                            windowSize = measuredSize,
                        )
                    }
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.type != PointerEventType.Press) continue
                                val change = event.changes.firstOrNull { it.pressed } ?: continue
                                if (measuredSize.width <= 0 || measuredSize.height <= 0) continue
                                val topLeft = centeredTopLeft(
                                    offset = dragOffset,
                                    windowPx = measuredSize,
                                    viewportPx = containerSize,
                                )
                                val pos = change.position
                                val insideDialog = pos.x >= topLeft.x.toFloat() &&
                                    pos.x <= (topLeft.x + measuredSize.width).toFloat() &&
                                    pos.y >= topLeft.y.toFloat() &&
                                    pos.y <= (topLeft.y + measuredSize.height).toFloat()
                                if (!insideDialog) {
                                    change.consume()
                                    modalFlashTrigger++
                                    currentSoundPlayer(Win9xSoundEvent.ModalBlocked)
                                }
                            }
                        }
                    },
            ) {
                windowBody()

                if (activeOutlineSizeDp != null && measuredSize.width > 0 && measuredSize.height > 0) {
                    val outlineTopLeft = centeredTopLeft(
                        offset = pendingDragOffset ?: dragOffset,
                        windowPx = measuredSize,
                        viewportPx = containerSize,
                    )
                    val outlineBounds = with(density) {
                        WindowBounds(
                            x = outlineTopLeft.x.toDp(),
                            y = outlineTopLeft.y.toDp(),
                            width = activeOutlineSizeDp.width,
                            height = activeOutlineSizeDp.height,
                        )
                    }
                    WindowDragOutlineOverlay(
                        bounds = outlineBounds,
                        resizable = resizable,
                        invertBackdrop = invertDragOutlineBackdrop,
                    )
                }
            }
        }
    } else {
        val popupPositionProvider = remember(dragOffset) {
            object : PopupPositionProvider {
                override fun calculatePosition(
                    anchorBounds: IntRect,
                    windowSize: IntSize,
                    layoutDirection: LayoutDirection,
                    popupContentSize: IntSize,
                ): IntOffset {
                    if (containerSize != windowSize) {
                        containerSize = windowSize
                    }
                    return centeredTopLeft(
                        offset = dragOffset,
                        windowPx = popupContentSize,
                        viewportPx = windowSize,
                    )
                }
            }
        }
        Popup(
            popupPositionProvider = popupPositionProvider,
            onDismissRequest = {},
            properties = PopupProperties(
                focusable = false,
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
            ),
        ) {
            windowBody()
        }

        if (activeOutlineSizeDp != null && measuredSize.width > 0 && measuredSize.height > 0) {
            val outlineOffset = pendingDragOffset ?: dragOffset
            val outlinePositionProvider = remember(outlineOffset, measuredSize) {
                object : PopupPositionProvider {
                    override fun calculatePosition(
                        anchorBounds: IntRect,
                        windowSize: IntSize,
                        layoutDirection: LayoutDirection,
                        popupContentSize: IntSize,
                    ): IntOffset = centeredTopLeft(
                        offset = outlineOffset,
                        windowPx = measuredSize,
                        viewportPx = windowSize,
                    )
                }
            }
            Popup(
                popupPositionProvider = outlinePositionProvider,
                onDismissRequest = {},
                properties = PopupProperties(
                    focusable = false,
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false,
                ),
            ) {
                WindowDragOutlineBox(
                    resizable = resizable,
                    invertBackdrop = invertDragOutlineBackdrop,
                    modifier = Modifier.size(activeOutlineSizeDp),
                )
            }
        }
    }
}
