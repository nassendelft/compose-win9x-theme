package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import nl.ncaj.theme.win9x.ColorScheme
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.win9xPointerHoverIcon
import nl.ncaj.theme.win9x.vector.Cross
import nl.ncaj.theme.win9x.vector.Icons
import nl.ncaj.theme.win9x.vector.Maximize
import nl.ncaj.theme.win9x.vector.Minimize
import nl.ncaj.theme.win9x.vector.QuestionMark
import nl.ncaj.theme.win9x.vector.RestoreWindow
import nl.ncaj.theme.win9x.vector.sizeGrip
import nl.ncaj.theme.win9x.windowBorder

/**
 * Visual chrome style for a Windows 9x [Window] and [TitleBar].
 */
enum class WindowStyle {
    /** Standard primary application window with `18.dp` title bar, optional `16.dp` icon, and standard buttons. */
    Primary,

    /** Secondary window (such as a dialog or property sheet) with `18.dp` title bar, no icon, and optional `?` + Close buttons. */
    Secondary,

    /** Compact palette/utility window with `15.dp` title bar, smaller caption, and compact Close button. */
    Palette,
}

internal enum class WindowResizeEdge {
    North,
    East,
    South,
    West,
    NorthEast,
    SouthEast,
    SouthWest,
    NorthWest,
}

internal data class WindowBounds(
    val x: Dp,
    val y: Dp,
    val width: Dp,
    val height: Dp,
)

internal enum class WindowSystemMenuAction {
    Restore,
    Move,
    Size,
    Minimize,
    Maximize,
    AlwaysOnTop,
    Close,
}

internal data class WindowSystemMenuItem(
    val action: WindowSystemMenuAction,
    val label: String,
    val enabled: Boolean,
    val isDefault: Boolean = false,
    val shortcut: String? = null,
)

internal fun resolveWindowSystemMenuItems(
    style: WindowStyle,
    isMaximized: Boolean,
    resizable: Boolean,
    minimizable: Boolean,
    maximizable: Boolean,
    closeEnabled: Boolean,
    supportsAlwaysOnTop: Boolean = false,
): List<WindowSystemMenuItem> = when (style) {
    WindowStyle.Primary -> listOf(
        WindowSystemMenuItem(
            action = WindowSystemMenuAction.Restore,
            label = "Restore",
            enabled = isMaximized,
        ),
        WindowSystemMenuItem(
            action = WindowSystemMenuAction.Move,
            label = "Move",
            enabled = !isMaximized,
        ),
        WindowSystemMenuItem(
            action = WindowSystemMenuAction.Size,
            label = "Size",
            enabled = resizable && !isMaximized,
        ),
        WindowSystemMenuItem(
            action = WindowSystemMenuAction.Minimize,
            label = "Minimize",
            enabled = minimizable,
        ),
        WindowSystemMenuItem(
            action = WindowSystemMenuAction.Maximize,
            label = "Maximize",
            enabled = maximizable && !isMaximized,
        ),
        WindowSystemMenuItem(
            action = WindowSystemMenuAction.Close,
            label = "Close",
            enabled = closeEnabled,
            isDefault = true,
            shortcut = "Alt+F4",
        ),
    )

    WindowStyle.Secondary, WindowStyle.Palette -> buildList {
        add(
            WindowSystemMenuItem(
                action = WindowSystemMenuAction.Move,
                label = "Move",
                enabled = !isMaximized,
            )
        )
        if (resizable) {
            add(
                WindowSystemMenuItem(
                    action = WindowSystemMenuAction.Size,
                    label = "Size",
                    enabled = !isMaximized,
                )
            )
        }
        if (supportsAlwaysOnTop) {
            add(
                WindowSystemMenuItem(
                    action = WindowSystemMenuAction.AlwaysOnTop,
                    label = "Always on Top",
                    enabled = true,
                )
            )
        }
        add(
            WindowSystemMenuItem(
                action = WindowSystemMenuAction.Close,
                label = "Close",
                enabled = closeEnabled,
                isDefault = true,
                shortcut = "Alt+F4",
            )
        )
    }
}

internal fun resizeWindowBounds(
    initial: WindowBounds,
    edge: WindowResizeEdge,
    deltaX: Dp,
    deltaY: Dp,
    minSize: DpSize,
    maxSize: DpSize? = null,
): WindowBounds {
    val maxWidth = maxSize?.width ?: Dp.Infinity
    val maxHeight = maxSize?.height ?: Dp.Infinity

    val (newX, newWidth) = when (edge) {
        WindowResizeEdge.East, WindowResizeEdge.NorthEast, WindowResizeEdge.SouthEast -> {
            initial.x to (initial.width + deltaX).coerceIn(minSize.width, maxWidth)
        }

        WindowResizeEdge.West, WindowResizeEdge.NorthWest, WindowResizeEdge.SouthWest -> {
            val rightEdge = initial.x + initial.width
            val clampedWidth = (initial.width - deltaX).coerceIn(minSize.width, maxWidth)
            (rightEdge - clampedWidth) to clampedWidth
        }

        WindowResizeEdge.North, WindowResizeEdge.South -> {
            initial.x to initial.width
        }
    }

    val (newY, newHeight) = when (edge) {
        WindowResizeEdge.South, WindowResizeEdge.SouthEast, WindowResizeEdge.SouthWest -> {
            initial.y to (initial.height + deltaY).coerceIn(minSize.height, maxHeight)
        }

        WindowResizeEdge.North, WindowResizeEdge.NorthEast, WindowResizeEdge.NorthWest -> {
            val bottomEdge = initial.y + initial.height
            val clampedHeight = (initial.height - deltaY).coerceIn(minSize.height, maxHeight)
            (bottomEdge - clampedHeight) to clampedHeight
        }

        WindowResizeEdge.East, WindowResizeEdge.West -> {
            initial.y to initial.height
        }
    }

    return WindowBounds(x = newX, y = newY, width = newWidth, height = newHeight)
}

internal fun moveWindowBounds(
    bounds: WindowBounds,
    deltaX: Dp,
    deltaY: Dp,
): WindowBounds = bounds.copy(
    x = bounds.x + deltaX,
    y = bounds.y + deltaY,
)

internal fun combineKeyboardResizeEdge(
    currentEdge: WindowResizeEdge?,
    direction: WindowResizeEdge,
): WindowResizeEdge = when (currentEdge) {
    null -> direction
    WindowResizeEdge.North -> when (direction) {
        WindowResizeEdge.East -> WindowResizeEdge.NorthEast
        WindowResizeEdge.West -> WindowResizeEdge.NorthWest
        else -> currentEdge
    }

    WindowResizeEdge.South -> when (direction) {
        WindowResizeEdge.East -> WindowResizeEdge.SouthEast
        WindowResizeEdge.West -> WindowResizeEdge.SouthWest
        else -> currentEdge
    }

    WindowResizeEdge.East -> when (direction) {
        WindowResizeEdge.North -> WindowResizeEdge.NorthEast
        WindowResizeEdge.South -> WindowResizeEdge.SouthEast
        else -> currentEdge
    }

    WindowResizeEdge.West -> when (direction) {
        WindowResizeEdge.North -> WindowResizeEdge.NorthWest
        WindowResizeEdge.South -> WindowResizeEdge.SouthWest
        else -> currentEdge
    }

    else -> currentEdge
}

internal fun resolveTitleBarColors(
    isActive: Boolean,
    colorScheme: ColorScheme,
): Pair<Color, Color> = if (isActive) {
    colorScheme.activeCaption to colorScheme.gradientActiveCaption
} else {
    colorScheme.inactiveCaption to colorScheme.gradientInactiveCaption
}

@Composable
fun TitleBar(
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    style: WindowStyle = WindowStyle.Primary,
    content: @Composable RowScope.() -> Unit,
) {
    val colorScheme = Win9xTheme.colorScheme
    val (startColor, endColor) = resolveTitleBarColors(isActive = isActive, colorScheme = colorScheme)
    val backgroundModifier = if (startColor == endColor) {
        Modifier.background(startColor)
    } else {
        Modifier.background(Brush.horizontalGradient(listOf(startColor, endColor)))
    }
    val barHeight = if (style == WindowStyle.Palette) 15.dp else 18.dp

    Row(
        modifier = modifier
            .then(backgroundModifier)
            .height(barHeight)
            .defaultMinSize(minWidth = 100.dp)
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun TitleBar(
    title: String,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    style: WindowStyle = WindowStyle.Primary,
    icon: @Composable (() -> Unit)? = null,
    onIconClick: (() -> Unit)? = null,
    onIconDoubleClick: (() -> Unit)? = null,
    buttons: (@Composable () -> Unit)? = null,
) {
    val colorScheme = Win9xTheme.colorScheme
    val textColor = if (isActive) colorScheme.captionText else colorScheme.inactiveCaptionText
    val baseTypography = Win9xTheme.typography.caption
    val textStyle = if (style == WindowStyle.Palette) {
        baseTypography.copy(color = textColor, fontWeight = FontWeight.Bold, fontSize = 10.sp)
    } else {
        baseTypography.copy(color = textColor, fontWeight = FontWeight.Bold)
    }
    val doubleTapTimeoutMillis = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val currentOnIconClick = rememberUpdatedState(onIconClick)
    val currentOnIconDoubleClick = rememberUpdatedState(onIconDoubleClick)

    TitleBar(
        modifier = modifier,
        isActive = isActive,
        style = style,
    ) {
        if (style == WindowStyle.Primary && icon != null) {
            val iconModifier = if (onIconClick != null || onIconDoubleClick != null) {
                Modifier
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
                                    currentOnIconDoubleClick.value?.invoke()
                                } else {
                                    lastTapMark = now
                                    currentOnIconClick.value?.invoke()
                                }
                            }
                        }
                    }
            } else {
                Modifier.size(16.dp)
            }
            Box(
                modifier = iconModifier,
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
        }
        Text(
            text = title,
            style = textStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp).weight(1f),
        )
        buttons?.invoke()
    }
}

@Composable
fun WindowTitleBarButtons(
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: WindowStyle = WindowStyle.Primary,
    closeEnabled: Boolean = true,
    minimizable: Boolean = true,
    maximizable: Boolean = true,
    isMaximized: Boolean = false,
    onMinimizeClick: (() -> Unit)? = null,
    onMaximizeOrRestoreClick: (() -> Unit)? = null,
    onHelpClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (style) {
            WindowStyle.Primary -> {
                if (minimizable && onMinimizeClick != null) {
                    TitleButton(
                        painter = rememberVectorPainter(Icons.Minimize),
                        contentDescription = "Minimize window",
                        onClick = onMinimizeClick,
                    )
                }
                if (maximizable && onMaximizeOrRestoreClick != null) {
                    TitleButton(
                        painter = rememberVectorPainter(
                            if (isMaximized) Icons.RestoreWindow else Icons.Maximize
                        ),
                        contentDescription = if (isMaximized) "Restore window" else "Maximize window",
                        onClick = onMaximizeOrRestoreClick,
                    )
                }
                if ((minimizable && onMinimizeClick != null) || (maximizable && onMaximizeOrRestoreClick != null)) {
                    Spacer(Modifier.width(2.dp))
                }
                TitleButton(
                    painter = rememberVectorPainter(Icons.Cross),
                    contentDescription = "Close window",
                    onClick = onCloseClick,
                    enabled = closeEnabled,
                )
            }

            WindowStyle.Secondary -> {
                if (onHelpClick != null) {
                    TitleButton(
                        painter = rememberVectorPainter(Icons.QuestionMark),
                        contentDescription = "What's This?",
                        onClick = onHelpClick,
                    )
                    Spacer(Modifier.width(2.dp))
                }
                TitleButton(
                    painter = rememberVectorPainter(Icons.Cross),
                    contentDescription = "Close window",
                    onClick = onCloseClick,
                    enabled = closeEnabled,
                )
            }

            WindowStyle.Palette -> {
                TitleButton(
                    painter = rememberVectorPainter(Icons.Cross),
                    contentDescription = "Close window",
                    onClick = onCloseClick,
                    enabled = closeEnabled,
                    buttonSize = DpSize(13.dp, 11.dp),
                )
            }
        }
    }
}

@Composable
fun SizeGrip(
    modifier: Modifier = Modifier,
    onDragStart: (() -> Unit)? = null,
    onDrag: ((Offset) -> Unit)? = null,
    onDragEnd: (() -> Unit)? = null,
    onDragCancel: (() -> Unit)? = null,
) {
    val colorScheme = Win9xTheme.colorScheme
    val gripVector = remember(colorScheme.buttonHighlight, colorScheme.buttonShadow) {
        Icons.sizeGrip(
            highlightColor = colorScheme.buttonHighlight,
            shadowColor = colorScheme.buttonShadow,
        )
    }
    val currentOnDragStart = rememberUpdatedState(onDragStart)
    val currentOnDrag = rememberUpdatedState(onDrag)
    val currentOnDragEnd = rememberUpdatedState(onDragEnd)
    val currentOnDragCancel = rememberUpdatedState(onDragCancel)

    val dragModifier = if (onDrag != null) {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = true)
                down.consume()
                val pointerId = down.id
                currentOnDragStart.value?.invoke()
                var releasedCleanly = false
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        val delta = change.position - change.previousPosition
                        if (!change.pressed) {
                            if (delta != Offset.Zero) {
                                currentOnDrag.value?.invoke(delta)
                            }
                            change.consume()
                            releasedCleanly = true
                            break
                        }
                        if (delta != Offset.Zero) {
                            change.consume()
                            currentOnDrag.value?.invoke(delta)
                        }
                    }
                } finally {
                    if (releasedCleanly) {
                        currentOnDragEnd.value?.invoke()
                    } else {
                        currentOnDragCancel.value?.invoke()
                    }
                }
            }
        }
    } else {
        Modifier
    }

    Image(
        painter = rememberVectorPainter(gripVector),
        contentDescription = null,
        modifier = modifier
            .size(12.dp)
            .then(dragModifier),
    )
}

@Composable
fun Window(
    title: String,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    style: WindowStyle = WindowStyle.Primary,
    icon: @Composable (() -> Unit)? = null,
    onIconClick: (() -> Unit)? = null,
    onIconDoubleClick: (() -> Unit)? = null,
    menuBar: (@Composable () -> Unit)? = null,
    statusBar: (StatusBarScope.() -> Unit)? = null,
    statusBarMessage: String? = null,
    buttons: (@Composable () -> Unit)? = null,
    sizeGrip: (@Composable () -> Unit)? = null,
    fillContentHeight: Boolean = true,
    minHeight: Dp = 100.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Window(
        modifier = modifier,
        isActive = isActive,
        menuBar = menuBar,
        statusBar = statusBar,
        statusBarMessage = statusBarMessage,
        sizeGrip = sizeGrip,
        fillContentHeight = fillContentHeight,
        minHeight = minHeight,
        content = content,
        titleBar = {
            TitleBar(
                title = title,
                isActive = isActive,
                style = style,
                icon = icon,
                onIconClick = onIconClick,
                onIconDoubleClick = onIconDoubleClick,
                buttons = buttons,
            )
        }
    )
}

@Composable
fun Window(
    titleBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    menuBar: (@Composable () -> Unit)? = null,
    statusBar: (StatusBarScope.() -> Unit)? = null,
    statusBarMessage: String? = null,
    sizeGrip: (@Composable () -> Unit)? = null,
    fillContentHeight: Boolean = true,
    minHeight: Dp = 100.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val colorScheme = Win9xTheme.colorScheme
    val pointerScheme = Win9xTheme.pointerScheme
    val sizingBorderColor = if (isActive) colorScheme.activeBorder else colorScheme.inactiveBorder
    Box(
        modifier = Modifier
            .win9xPointerHoverIcon(pointerScheme.arrow)
            .then(modifier)
            .background(colorScheme.buttonFace)
            .windowBorder()
            .padding(Win9xTheme.borderWidthDp)
            .border(Win9xTheme.singleBorderWidthDp, sizingBorderColor)
            .padding(2.dp)
            .defaultMinSize(minHeight = minHeight),
    ) {
        Column(
            modifier = if (fillContentHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
        ) {
            titleBar()

            menuBar?.let { bar ->
                Spacer(Modifier.height(1.dp))
                bar()
                Spacer(Modifier.height(1.dp))
            }

            Spacer(modifier = Modifier.height(2.dp))

            val contentBoxModifier = if (fillContentHeight) {
                Modifier.fillMaxWidth().weight(1f)
            } else {
                Modifier.fillMaxWidth()
            }
            Box(
                modifier = contentBoxModifier,
                content = content,
            )

            statusBar?.let {
                Spacer(modifier = Modifier.height(2.dp))
                StatusBar(
                    message = statusBarMessage,
                    sizeGrip = sizeGrip,
                    content = it,
                )
            }
        }

        if (statusBar == null && sizeGrip != null) {
            Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                sizeGrip()
            }
        }
    }
}

@Composable
fun TitleButton(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: DpSize = DpSize(16.dp, 14.dp),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    enabled: Boolean = true,
) {
    val colorScheme = Win9xTheme.colorScheme

    Button(
        onClick = onClick,
        modifier = modifier.size(buttonSize),
        enabled = enabled,
        defaultPadding = PaddingValues(),
        interactionSource = interactionSource,
        borders = innerButtonBorders(),
        focusable = false,
    ) {
        if (enabled) {
            Image(
                painter = painter,
                contentDescription = contentDescription,
                colorFilter = ColorFilter.tint(colorScheme.buttonText),
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painter,
                    contentDescription = null,
                    modifier = Modifier.offset(1.dp, 1.dp),
                    colorFilter = ColorFilter.tint(colorScheme.buttonHighlight),
                )
                Image(
                    painter = painter,
                    contentDescription = contentDescription,
                    colorFilter = ColorFilter.tint(colorScheme.grayText),
                )
            }
        }
    }
}
