package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.win9xContextMenu
import nl.ncaj.theme.win9x.win9xPointerHoverIcon
import kotlin.math.roundToInt

/**
 * State holder for a modeless floating [PaletteWindow].
 */
@Stable
class PaletteWindowState(
    initialOffset: IntOffset = IntOffset.Zero,
    initialSize: DpSize? = null,
    initialAlwaysOnTop: Boolean = true,
) {
    var offset: IntOffset by mutableStateOf(initialOffset)
    var size: DpSize? by mutableStateOf(initialSize)
    var alwaysOnTop: Boolean by mutableStateOf(initialAlwaysOnTop)

    /**
     * Moves the palette window by [deltaX] and [deltaY] pixels, optionally clamping within
     * [containerSize] so the window remains reachable.
     */
    fun moveBy(
        deltaX: Int,
        deltaY: Int,
        containerSize: IntSize? = null,
        paletteSize: IntSize? = null,
    ) {
        val nextX = offset.x + deltaX
        val nextY = offset.y + deltaY
        offset = if (containerSize != null && containerSize.width > 0 && containerSize.height > 0) {
            val maxX = if (paletteSize != null && paletteSize.width > 0) {
                (containerSize.width - paletteSize.width).coerceAtLeast(0)
            } else {
                containerSize.width
            }
            val maxY = if (paletteSize != null && paletteSize.height > 0) {
                (containerSize.height - paletteSize.height).coerceAtLeast(0)
            } else {
                containerSize.height
            }
            IntOffset(
                x = nextX.coerceIn(0, maxX),
                y = nextY.coerceIn(0, maxY),
            )
        } else {
            IntOffset(nextX, nextY)
        }
    }

    /**
     * Resizes the palette window by [deltaWidth] and [deltaHeight], clamping to [minSize] and
     * optional [maxSize].
     */
    fun resizeBy(
        deltaWidth: Dp,
        deltaHeight: Dp,
        fallbackCurrentSize: DpSize,
        minSize: DpSize = DefaultMinSize,
        maxSize: DpSize? = null,
    ) {
        val current = size ?: fallbackCurrentSize
        val maxWidth = maxSize?.width ?: Dp.Infinity
        val maxHeight = maxSize?.height ?: Dp.Infinity
        val effectiveMinWidth = minOf(minSize.width, maxWidth)
        val effectiveMinHeight = minOf(minSize.height, maxHeight)
        size = DpSize(
            width = (current.width + deltaWidth).coerceIn(effectiveMinWidth, maxWidth),
            height = (current.height + deltaHeight).coerceIn(effectiveMinHeight, maxHeight),
        )
    }

    companion object {
        val DefaultMinSize: DpSize = DpSize(120.dp, 80.dp)
    }
}

internal fun resolvePaletteMaxSize(
    maxSize: DpSize?,
    containerMaxSize: DpSize?,
): DpSize? = when {
    maxSize == null -> containerMaxSize
    containerMaxSize == null -> maxSize
    else -> DpSize(
        width = minOf(maxSize.width, containerMaxSize.width),
        height = minOf(maxSize.height, containerMaxSize.height),
    )
}

/**
 * Remembers a [PaletteWindowState] across recompositions.
 */
@Composable
fun rememberPaletteWindowState(
    initialOffset: IntOffset = IntOffset.Zero,
    initialSize: DpSize? = null,
    initialAlwaysOnTop: Boolean = true,
): PaletteWindowState = remember {
    PaletteWindowState(
        initialOffset = initialOffset,
        initialSize = initialSize,
        initialAlwaysOnTop = initialAlwaysOnTop,
    )
}

/**
 * Modeless Windows 9x floating palette/utility window.
 *
 * On desktop JVM, opens as a real modeless floating OS window owned by the parent window so it can
 * be freely dragged anywhere on screen, resized (when [resizable] is `true`), and toggled
 * `Always on Top` from its title-bar system menu. On Android and WasmJS, opens as a modeless
 * draggable floating overlay.
 */
@Composable
fun PaletteWindow(
    title: String,
    onCloseRequest: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    closeEnabled: Boolean = true,
    resizable: Boolean = false,
    alwaysOnTop: Boolean = true,
    onAlwaysOnTopChange: ((Boolean) -> Unit)? = null,
    minSize: DpSize = PaletteWindowState.DefaultMinSize,
    maxWidth: Dp = 400.dp,
    contentPadding: PaddingValues = PaddingValues(4.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    SecondaryWindowHost(
        title = title,
        onDismissRequest = onCloseRequest,
        modifier = modifier,
        style = WindowStyle.Palette,
        modal = false,
        isActive = isActive,
        closeEnabled = closeEnabled,
        resizable = resizable,
        alwaysOnTop = alwaysOnTop,
        onAlwaysOnTopChange = onAlwaysOnTopChange,
        minWidth = minSize.width,
        maxWidth = maxWidth,
        minHeight = minSize.height,
    ) {
        val extraBottom = if (resizable) 10.dp else 0.dp
        Box(
            modifier = Modifier
                .padding(contentPadding)
                .padding(bottom = extraBottom),
            content = content,
        )
    }
}

/**
 * Embedded modeless Windows 9x palette window positioned inside a parent container using
 * [PaletteWindowState].
 */
@Composable
fun EmbeddedPaletteWindow(
    title: String,
    onCloseRequest: () -> Unit,
    modifier: Modifier = Modifier,
    state: PaletteWindowState = rememberPaletteWindowState(),
    isActive: Boolean = true,
    closeEnabled: Boolean = true,
    resizable: Boolean = false,
    minSize: DpSize = PaletteWindowState.DefaultMinSize,
    maxSize: DpSize? = null,
    containerSize: IntSize? = null,
    contentPadding: PaddingValues = PaddingValues(4.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }
    val explicitSize = state.size
    val sizeModifier = if (explicitSize != null) {
        Modifier.size(explicitSize)
    } else {
        Modifier.width(IntrinsicSize.Max)
    }

    PaletteWindowFrame(
        title = title,
        onCloseRequest = onCloseRequest,
        modifier = modifier
            .zIndex(if (state.alwaysOnTop) 10f else 1f)
            .offset { state.offset }
            .then(sizeModifier)
            .onSizeChanged { measuredSize = it },
        isActive = isActive,
        closeEnabled = closeEnabled,
        resizable = resizable,
        fillContentHeight = explicitSize != null,
        alwaysOnTop = state.alwaysOnTop,
        onAlwaysOnTopChange = { state.alwaysOnTop = it },
        onMoveBy = { delta ->
            state.moveBy(
                deltaX = delta.x.roundToInt(),
                deltaY = delta.y.roundToInt(),
                containerSize = containerSize,
                paletteSize = measuredSize,
            )
        },
        onResizeBy = if (resizable) {
            { delta ->
                with(density) {
                    val fallback = DpSize(
                        width = measuredSize.width.toDp(),
                        height = measuredSize.height.toDp(),
                    )
                    val containerMaxSize = containerSize
                        ?.takeIf { it.width > 0 && it.height > 0 }
                        ?.let { bounds ->
                            DpSize(
                                width = (bounds.width - state.offset.x).coerceAtLeast(0).toDp(),
                                height = (bounds.height - state.offset.y).coerceAtLeast(0).toDp(),
                            )
                        }
                    state.resizeBy(
                        deltaWidth = delta.x.toDp(),
                        deltaHeight = delta.y.toDp(),
                        fallbackCurrentSize = fallback,
                        minSize = minSize,
                        maxSize = resolvePaletteMaxSize(
                            maxSize = maxSize,
                            containerMaxSize = containerMaxSize,
                        ),
                    )
                }
            }
        } else {
            null
        },
        contentPadding = contentPadding,
        content = content,
    )
}

/**
 * Compact Windows 9x palette window frame with a `15.dp` title bar, Close button, optional resize
 * grip, and a title-bar window menu including `Always on Top`.
 */
@Composable
fun PaletteWindowFrame(
    title: String,
    onCloseRequest: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    closeEnabled: Boolean = true,
    resizable: Boolean = false,
    fillContentHeight: Boolean = false,
    alwaysOnTop: Boolean = true,
    onAlwaysOnTopChange: ((Boolean) -> Unit)? = null,
    onMoveBy: ((Offset) -> Unit)? = null,
    onResizeBy: ((Offset) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(4.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    var showWindowMenu by remember { mutableStateOf(false) }
    var windowMenuOffset by remember { mutableStateOf(IntOffset.Zero) }
    var titleBarHeightPx by remember { mutableIntStateOf(0) }
    val currentOnMoveBy = rememberUpdatedState(onMoveBy)
    val currentOnResizeBy = rememberUpdatedState(onResizeBy)

    val sizeGripComposable: (@Composable () -> Unit)? = if (resizable && onResizeBy != null) {
        {
            val pointerScheme = Win9xTheme.pointerScheme
            SizeGrip(
                modifier = Modifier.win9xPointerHoverIcon(pointerScheme.northWestSouthEastResize),
                onDrag = { delta -> currentOnResizeBy.value?.invoke(delta) },
            )
        }
    } else {
        null
    }

    Window(
        modifier = modifier.onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when {
                event.isAltPressed && event.key == Key.Spacebar -> {
                    windowMenuOffset = IntOffset(0, titleBarHeightPx)
                    showWindowMenu = true
                    true
                }

                event.isAltPressed && event.key == Key.F4 && closeEnabled -> {
                    onCloseRequest()
                    true
                }

                else -> false
            }
        },
        isActive = isActive,
        sizeGrip = sizeGripComposable,
        fillContentHeight = fillContentHeight,
        minHeight = 40.dp,
        titleBar = {
            Box {
                val colorScheme = Win9xTheme.colorScheme
                val captionColor = if (isActive) colorScheme.captionText else colorScheme.inactiveCaptionText
                val captionStyle = Win9xTheme.typography.caption.copy(
                    color = captionColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                )

                val dragModifier = if (onMoveBy != null) {
                    Modifier.pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            currentOnMoveBy.value?.invoke(dragAmount)
                        }
                    }
                } else {
                    Modifier
                }

                TitleBar(
                    isActive = isActive,
                    style = WindowStyle.Palette,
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
                            .then(dragModifier)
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
                        onCloseClick = onCloseRequest,
                        style = WindowStyle.Palette,
                        closeEnabled = closeEnabled,
                    )
                }

                if (showWindowMenu) {
                    val items = resolveWindowSystemMenuItems(
                        style = WindowStyle.Palette,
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
                                    val enabled = when (item.action) {
                                        WindowSystemMenuAction.Move -> onMoveBy != null
                                        WindowSystemMenuAction.Size -> resizable && onResizeBy != null
                                        else -> item.enabled
                                    }
                                    MenuItemLabel(
                                        label = item.label,
                                        modifier = Modifier.menuItem(item.action),
                                        selected = menuState.selectedItem == item.action,
                                        enabled = enabled,
                                        isDefault = item.isDefault,
                                        shortcut = item.shortcut,
                                        onClick = {
                                            showWindowMenu = false
                                            if (item.action == WindowSystemMenuAction.Close && closeEnabled) {
                                                onCloseRequest()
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
    ) {
        val bodyModifier = if (fillContentHeight) {
            Modifier.fillMaxSize()
        } else {
            Modifier.fillMaxWidth()
        }
        val extraBottom = if (sizeGripComposable != null) 10.dp else 0.dp
        Box(
            modifier = bodyModifier
                .padding(contentPadding)
                .padding(bottom = extraBottom),
            content = content,
        )
    }
}
