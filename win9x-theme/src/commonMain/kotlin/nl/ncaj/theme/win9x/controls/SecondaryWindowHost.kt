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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.input.pointer.pointerHoverIcon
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
import nl.ncaj.theme.win9x.MnemonicScope
import nl.ncaj.theme.win9x.Win9xMetrics
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.southEastResizePointerIcon
import nl.ncaj.theme.win9x.win9xContextMenu
import kotlin.math.roundToInt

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
    content: @Composable BoxScope.() -> Unit,
) {
    var dragOffset by remember { mutableStateOf(IntOffset.Zero) }
    var dragRemainder by remember { mutableStateOf(Offset.Zero) }
    var manualSize by remember { mutableStateOf<DpSize?>(null) }
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var showWindowMenu by remember { mutableStateOf(false) }
    var windowMenuOffset by remember { mutableStateOf(IntOffset.Zero) }
    var titleBarHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    val currentOnKeyEvent by rememberUpdatedState(onKeyEvent)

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
                SizeGrip(
                    modifier = Modifier.pointerHoverIcon(southEastResizePointerIcon()),
                    onDrag = { delta ->
                        with(density) {
                            val current = manualSize ?: DpSize(
                                width = measuredSize.width.toDp(),
                                height = measuredSize.height.toDp(),
                            )
                            manualSize = DpSize(
                                width = (current.width + delta.x.toDp()).coerceAtLeast(minWidth),
                                height = (current.height + delta.y.toDp()).coerceAtLeast(minHeight),
                            )
                        }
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
            Window(
                modifier = if (currentManualSize != null) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                isActive = isActive,
                sizeGrip = sizeGripComposable,
                fillContentHeight = currentManualSize != null,
                minHeight = minHeight,
                titleBar = {
                    Box {
                        val colorScheme = Win9xTheme.colorScheme
                        val captionColor = if (isActive) colorScheme.captionText else colorScheme.inactiveCaptionText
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
                                        detectDragGestures(
                                            onDragEnd = { dragRemainder = Offset.Zero },
                                            onDragCancel = { dragRemainder = Offset.Zero },
                                        ) { change, dragAmount ->
                                            change.consume()
                                            val totalDelta = dragRemainder + dragAmount
                                            val stepX = totalDelta.x.roundToInt()
                                            val stepY = totalDelta.y.roundToInt()
                                            dragRemainder = Offset(
                                                x = totalDelta.x - stepX,
                                                y = totalDelta.y - stepY,
                                            )
                                            val unclamped = IntOffset(
                                                x = dragOffset.x + stepX,
                                                y = dragOffset.y + stepY,
                                            )
                                            dragOffset = clampCenteredDragOffset(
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
                    },
            ) {
                windowBody()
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
                    val clampedOffset = clampCenteredDragOffset(
                        dragOffset = dragOffset,
                        containerSize = windowSize,
                        windowSize = popupContentSize,
                    )
                    val availableX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
                    val availableY = (windowSize.height - popupContentSize.height).coerceAtLeast(0)
                    val baseX = (availableX / 2f).roundToInt()
                    val baseY = (availableY / 2f).roundToInt()
                    return IntOffset(
                        x = (baseX + clampedOffset.x).coerceIn(0, availableX),
                        y = (baseY + clampedOffset.y).coerceIn(0, availableY),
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
    }
}
