package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.Win9xMetrics
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.buttonNormalBorder
import nl.ncaj.theme.win9x.buttonPressedBorder
import nl.ncaj.theme.win9x.checkeredBackground
import nl.ncaj.theme.win9x.focusDashIndication
import nl.ncaj.theme.win9x.statusBarBorder
import nl.ncaj.theme.win9x.vector.Win9xShellIcons
import nl.ncaj.theme.win9x.win9xBorder
import nl.ncaj.theme.win9x.win9xClickable
import nl.ncaj.theme.win9x.win9xContextMenu
import nl.ncaj.theme.win9x.win9xPointerHoverIcon
import kotlin.math.roundToInt
import kotlin.time.TimeMark
import kotlin.time.TimeSource

internal val TaskbarSingleRowHeight: Dp = 28.dp
internal val TaskbarRowStepHeight: Dp = 24.dp
internal val TaskbarButtonRowHeight: Dp = 22.dp

/**
 * Descriptor for a running window button displayed on a Windows 9x [Taskbar].
 */
@Immutable
data class TaskbarItem(
    val id: Any,
    val title: String,
    val icon: (@Composable () -> Unit)? = null,
    val isActive: Boolean = false,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val minimizable: Boolean = true,
    val maximizable: Boolean = true,
    val closeEnabled: Boolean = true,
)

/**
 * State holder for a Windows 9x [Taskbar], coordinating Start Menu open/close state,
 * multi-row taskbar height ([rowCount]), and resizable Quick Launch band width
 * ([quickLaunchWidth]).
 */
@Stable
class TaskbarState(
    initialStartMenuOpen: Boolean = false,
    initialRowCount: Int = 1,
    val maxRowCount: Int = 4,
    initialQuickLaunchWidth: Dp? = null,
) {
    var isStartMenuOpen: Boolean by mutableStateOf(initialStartMenuOpen)
        private set

    var rowCount: Int by mutableIntStateOf(initialRowCount.coerceIn(1, maxRowCount.coerceAtLeast(1)))

    /** Explicit user-dragged Quick Launch band width, or `null` to fit its content naturally. */
    var quickLaunchWidth: Dp? by mutableStateOf(initialQuickLaunchWidth)

    private var lastDismissMark: TimeMark? = null

    fun openStartMenu() {
        isStartMenuOpen = true
        lastDismissMark = null
    }

    fun closeStartMenu() {
        isStartMenuOpen = false
        lastDismissMark = null
    }

    fun toggleStartMenu() {
        if (isStartMenuOpen) {
            closeStartMenu()
        } else {
            openStartMenu()
        }
    }

    fun resetQuickLaunchWidth() {
        quickLaunchWidth = null
    }

    internal fun onStartButtonClick() {
        val recentlyDismissed = lastDismissMark?.let {
            it.elapsedNow().inWholeMilliseconds <= MenuDismissReopenGuardMillis
        } ?: false
        if (recentlyDismissed && !isStartMenuOpen) {
            lastDismissMark = null
        } else {
            toggleStartMenu()
        }
    }

    internal fun onStartMenuDismissed(wasPointerOverStartButton: Boolean) {
        isStartMenuOpen = false
        lastDismissMark = if (wasPointerOverStartButton) {
            TimeSource.Monotonic.markNow()
        } else {
            null
        }
    }
}

/**
 * Remembers a [TaskbarState] across recompositions.
 */
@Composable
fun rememberTaskbarState(
    initialStartMenuOpen: Boolean = false,
    initialRowCount: Int = 1,
    maxRowCount: Int = 4,
    initialQuickLaunchWidth: Dp? = null,
): TaskbarState = remember {
    TaskbarState(
        initialStartMenuOpen = initialStartMenuOpen,
        initialRowCount = initialRowCount,
        maxRowCount = maxRowCount,
        initialQuickLaunchWidth = initialQuickLaunchWidth,
    )
}

internal enum class TaskbarWindowAction {
    Restore,
    Minimize,
    Maximize,
    Close,
}

internal data class TaskbarWindowMenuState(
    val restoreEnabled: Boolean,
    val minimizeEnabled: Boolean,
    val maximizeEnabled: Boolean,
    val closeEnabled: Boolean,
)

internal fun resolveTaskbarPrimaryClickAction(item: TaskbarItem): TaskbarWindowAction =
    if (item.isActive && !item.isMinimized && item.minimizable) {
        TaskbarWindowAction.Minimize
    } else {
        TaskbarWindowAction.Restore
    }

internal fun resolveTaskbarWindowMenuState(item: TaskbarItem): TaskbarWindowMenuState =
    TaskbarWindowMenuState(
        restoreEnabled = item.isMinimized || item.isMaximized,
        minimizeEnabled = item.minimizable && !item.isMinimized,
        maximizeEnabled = item.maximizable && !item.isMaximized,
        closeEnabled = item.closeEnabled,
    )

internal fun resolveTaskbarHeightDp(rowCount: Int): Dp =
    TaskbarSingleRowHeight + TaskbarRowStepHeight * (rowCount.coerceAtLeast(1) - 1)

internal fun resolveDraggedTaskbarRowCount(
    startRowCount: Int,
    totalDragUpPx: Float,
    rowStepPx: Float,
    maxRows: Int,
): Int {
    val safeMax = maxRows.coerceAtLeast(1)
    if (rowStepPx <= 0f) return startRowCount.coerceIn(1, safeMax)
    val deltaRows = (totalDragUpPx / rowStepPx).roundToInt()
    return (startRowCount + deltaRows).coerceIn(1, safeMax)
}

internal fun resolveDraggedQuickLaunchWidthPx(
    startWidthPx: Float,
    totalDragRightPx: Float,
    minWidthPx: Float,
    maxWidthPx: Float,
): Float {
    val safeMax = maxWidthPx.coerceAtLeast(minWidthPx)
    return (startWidthPx + totalDragRightPx).coerceIn(minWidthPx, safeMax)
}

internal fun calculateTaskbarButtonWidthPx(
    availableWidthPx: Int,
    itemCount: Int,
    spacingPx: Int,
    maxButtonWidthPx: Int,
    minButtonWidthPx: Int,
    rowCount: Int = 1,
): Int {
    if (itemCount <= 0 || availableWidthPx <= 0 || maxButtonWidthPx <= 0) return 0
    val safeRows = rowCount.coerceAtLeast(1)
    val itemsPerRow = ((itemCount + safeRows - 1) / safeRows).coerceAtLeast(1)
    val safeMin = minButtonWidthPx.coerceIn(1, maxButtonWidthPx)
    val totalSpacing = spacingPx.coerceAtLeast(0) * (itemsPerRow - 1)
    val raw = (availableWidthPx - totalSpacing) / itemsPerRow
    return raw.coerceIn(safeMin, maxButtonWidthPx)
}

/**
 * Classic Windows 95 / 98 Taskbar with:
 * - Raised top edge (`buttonLight` + `buttonHighlight`), optionally draggable up/down with a
 *   vertical resize cursor (`verticalResize`) to switch between 1..N taskbar rows,
 * - Depressible **Start** button with [Win9xShellIcons.WindowsFlag] and anchored [StartMenuPopup]
 *   supporting both Windows 95 and Windows 98 styles via [shellStyle],
 * - Optional **Quick Launch** flat toolbar band with a draggable Rebar band divider gripper
 *   (`horizontalResize` cursor) to resize the Quick Launch width (double-click to auto-fit),
 * - Dynamic window task buttons (depressed + dithered when active, wrapping across rows and
 *   shrinking evenly from [maxTaskButtonWidth], with right-click Restore/Minimize/Maximize/Close
 *   context menu), and
 * - Sunken **System Tray** with optional notification icons and live clock.
 */
@Composable
fun Taskbar(
    modifier: Modifier = Modifier,
    items: List<TaskbarItem> = emptyList(),
    state: TaskbarState = rememberTaskbarState(),
    shellStyle: Win9xShellStyle = defaultWin9xShellStyle(),
    resizable: Boolean = true,
    onTaskClick: ((TaskbarItem) -> Unit)? = null,
    onTaskRestore: ((TaskbarItem) -> Unit)? = null,
    onTaskMinimize: ((TaskbarItem) -> Unit)? = null,
    onTaskMaximize: ((TaskbarItem) -> Unit)? = null,
    onTaskClose: ((TaskbarItem) -> Unit)? = null,
    startLabel: String = "Start",
    startIcon: (@Composable () -> Unit)? = {
        Image(
            painter = rememberVectorPainter(Win9xShellIcons.WindowsFlag),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
        )
    },
    startTooltip: String? = "Click here to begin",
    startMenuBanner: (@Composable () -> Unit)? = { StartMenuBanner(style = shellStyle) },
    startMenu: (@Composable MenuScope.(MenuState) -> Unit)? = null,
    quickLaunch: (@Composable () -> Unit)? = null,
    minQuickLaunchWidth: Dp = 24.dp,
    trayIcons: (@Composable RowScope.() -> Unit)? = null,
    showClock: Boolean = true,
    use24HourClock: Boolean = false,
    clockText: String? = null,
    clockTooltip: String? = null,
    onClockDoubleClick: (() -> Unit)? = null,
    maxTaskButtonWidth: Dp = 160.dp,
    minTaskButtonWidth: Dp = 28.dp,
    tooltipGroupState: TooltipGroupState = rememberTooltipGroupState(),
    taskbarContextMenu: (@Composable MenuScope.(MenuState, dismiss: () -> Unit) -> Unit)? = null,
) {
    val colorScheme = Win9xTheme.colorScheme
    val pointerScheme = Win9xTheme.pointerScheme
    val density = LocalDensity.current

    var barContextMenuOffset by remember { mutableStateOf<IntOffset?>(null) }
    var taskbarWidthPx by remember { mutableIntStateOf(0) }
    var measuredQuickLaunchWidthPx by remember { mutableIntStateOf(0) }
    var isDraggingHeight by remember { mutableStateOf(false) }
    var isDraggingQuickLaunch by remember { mutableStateOf(false) }

    val currentRowCount by rememberUpdatedState(state.rowCount)
    val currentMaxRowCount by rememberUpdatedState(state.maxRowCount)
    val currentQuickLaunchWidth by rememberUpdatedState(state.quickLaunchWidth)
    val currentMeasuredQuickLaunchPx by rememberUpdatedState(measuredQuickLaunchWidthPx)
    val currentTaskbarWidthPx by rememberUpdatedState(taskbarWidthPx)

    val taskbarHeight = resolveTaskbarHeightDp(state.rowCount)

    TooltipGroup(
        state = tooltipGroupState,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(taskbarHeight)
                .onSizeChanged { taskbarWidthPx = it.width }
                .then(
                    when {
                        isDraggingHeight -> Modifier.win9xPointerHoverIcon(
                            pointerScheme.verticalResize,
                            overrideDescendants = true,
                        )

                        isDraggingQuickLaunch -> Modifier.win9xPointerHoverIcon(
                            pointerScheme.horizontalResize,
                            overrideDescendants = true,
                        )

                        else -> Modifier
                    }
                )
                .background(colorScheme.buttonFace)
                .then(
                    if (taskbarContextMenu != null) {
                        Modifier.win9xContextMenu(
                            onOpenContextMenu = { offset -> barContextMenuOffset = offset },
                        )
                    } else {
                        Modifier
                    }
                ),
        ) {
            Column(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                // Classic Windows 9x raised 2px top edge
                Box(Modifier.fillMaxWidth().height(1.dp).background(colorScheme.buttonLight))
                Box(Modifier.fillMaxWidth().height(1.dp).background(colorScheme.buttonHighlight))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    // Start button + anchored StartMenuPopup
                    Box {
                        val startInteractionSource = remember { MutableInteractionSource() }
                        val isStartHovered by startInteractionSource.collectIsHoveredAsState()
                        TaskbarStartButton(
                            label = startLabel,
                            icon = startIcon,
                            tooltip = startTooltip,
                            isOpen = state.isStartMenuOpen,
                            interactionSource = startInteractionSource,
                            onClick = {
                                if (startMenu != null) {
                                    state.onStartButtonClick()
                                }
                            },
                        )

                        if (state.isStartMenuOpen && startMenu != null) {
                            StartMenuPopup(
                                offset = IntOffset.Zero,
                                onDismissRequested = {
                                    state.onStartMenuDismissed(wasPointerOverStartButton = isStartHovered)
                                },
                                shellStyle = shellStyle,
                                banner = startMenuBanner,
                                anchorAbove = true,
                                content = startMenu,
                            )
                        }
                    }

                    if (quickLaunch != null) {
                        Spacer(Modifier.width(3.dp))
                        TaskbarSeparator(showGripper = false)
                        Spacer(Modifier.width(2.dp))
                        CompositionLocalProvider(
                            LocalToolbarStyle provides ToolbarStyle.Flat,
                            LocalToolbarButtonSize provides ToolbarButtonSize.Small,
                            LocalToolbarOrientation provides Orientation.Horizontal,
                        ) {
                            val explicitWidth = state.quickLaunchWidth
                            Box(
                                modifier = Modifier
                                    .height(TaskbarButtonRowHeight)
                                    .then(
                                        if (explicitWidth != null) {
                                            Modifier.width(explicitWidth).clipToBounds()
                                        } else {
                                            Modifier.onSizeChanged { measuredQuickLaunchWidthPx = it.width }
                                        }
                                    ),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    quickLaunch()
                                }
                            }
                        }

                        // Interactive Rebar band resize gripper between Quick Launch and Task Band
                        TaskbarBandGripper(
                            onDragStart = { isDraggingQuickLaunch = true },
                            onDragEnd = { isDraggingQuickLaunch = false },
                            onDoubleClick = { state.resetQuickLaunchWidth() },
                            onDragDeltaPx = { startDragPx, totalDragRightPx ->
                                val minPx = with(density) { minQuickLaunchWidth.toPx() }
                                val reservedPx = with(density) { 180.dp.toPx() }
                                val maxPx = if (currentTaskbarWidthPx > 0) {
                                    (currentTaskbarWidthPx - reservedPx).coerceAtLeast(minPx)
                                } else {
                                    with(density) { 260.dp.toPx() }.coerceAtLeast(minPx)
                                }
                                val nextPx = resolveDraggedQuickLaunchWidthPx(
                                    startWidthPx = startDragPx,
                                    totalDragRightPx = totalDragRightPx,
                                    minWidthPx = minPx,
                                    maxWidthPx = maxPx,
                                )
                                state.quickLaunchWidth = with(density) { nextPx.toDp() }
                            },
                            resolveStartWidthPx = {
                                val explicit = currentQuickLaunchWidth
                                if (explicit != null) {
                                    with(density) { explicit.toPx() }
                                } else {
                                    currentMeasuredQuickLaunchPx.toFloat()
                                        .coerceAtLeast(with(density) { minQuickLaunchWidth.toPx() })
                                }
                            },
                        )
                    } else {
                        Spacer(Modifier.width(3.dp))
                        TaskbarSeparator(showGripper = false)
                        Spacer(Modifier.width(3.dp))
                    }

                    // Running window task buttons band
                    TaskbarWindowBand(
                        items = items,
                        rowCount = state.rowCount,
                        maxButtonWidth = maxTaskButtonWidth,
                        minButtonWidth = minTaskButtonWidth,
                        onTaskClick = { item ->
                            if (onTaskClick != null) {
                                onTaskClick(item)
                            } else {
                                when (resolveTaskbarPrimaryClickAction(item)) {
                                    TaskbarWindowAction.Minimize -> onTaskMinimize?.invoke(item)
                                    TaskbarWindowAction.Restore -> onTaskRestore?.invoke(item)
                                    TaskbarWindowAction.Maximize -> onTaskMaximize?.invoke(item)
                                    TaskbarWindowAction.Close -> onTaskClose?.invoke(item)
                                }
                            }
                        },
                        onTaskRestore = onTaskRestore,
                        onTaskMinimize = onTaskMinimize,
                        onTaskMaximize = onTaskMaximize,
                        onTaskClose = onTaskClose,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )

                    if (showClock || trayIcons != null) {
                        Spacer(Modifier.width(4.dp))
                        TaskbarSystemTray(
                            modifier = Modifier.align(Alignment.Bottom),
                            showClock = showClock,
                            use24HourClock = use24HourClock,
                            clockText = clockText,
                            clockTooltip = clockTooltip,
                            onClockDoubleClick = onClockDoubleClick,
                            trayIcons = trayIcons,
                        )
                    }
                }
            }

            // Draggable top-edge resize handle for multi-row taskbar height (1..maxRowCount)
            if (resizable && state.maxRowCount > 1) {
                var resizeEdgeCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(4.dp)
                        .onGloballyPositioned { resizeEdgeCoords = it }
                        .semantics { contentDescription = "Resize taskbar height" }
                        .win9xPointerHoverIcon(pointerScheme.verticalResize)
                        .pointerInput(Unit) {
                            val rowStepPx = TaskbarRowStepHeight.toPx()
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val startRows = currentRowCount
                                val startRootY = resizeEdgeCoords
                                    ?.takeIf { it.isAttached }
                                    ?.localToRoot(down.position)?.y
                                var fallbackDragUpPx = 0f
                                var dragging = false
                                val pointerId = down.id
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                        val coords = resizeEdgeCoords?.takeIf { it.isAttached }
                                        val totalDragUpPx = if (startRootY != null && coords != null) {
                                            startRootY - coords.localToRoot(change.position).y
                                        } else {
                                            fallbackDragUpPx -= (change.position.y - change.previousPosition.y)
                                            fallbackDragUpPx
                                        }
                                        val moved = if (startRootY != null && coords != null) {
                                            totalDragUpPx != 0f
                                        } else {
                                            change.position.y != change.previousPosition.y
                                        }
                                        if (moved) {
                                            if (!dragging) {
                                                dragging = true
                                                isDraggingHeight = true
                                            }
                                            change.consume()
                                            state.rowCount = resolveDraggedTaskbarRowCount(
                                                startRowCount = startRows,
                                                totalDragUpPx = totalDragUpPx,
                                                rowStepPx = rowStepPx,
                                                maxRows = currentMaxRowCount,
                                            )
                                        }
                                        if (!change.pressed) break
                                    }
                                } finally {
                                    if (dragging) {
                                        isDraggingHeight = false
                                    }
                                }
                            }
                        },
                )
            }

            val activeBarMenuOffset = barContextMenuOffset
            if (activeBarMenuOffset != null && taskbarContextMenu != null) {
                PopupMenu(
                    offset = activeBarMenuOffset,
                    onDismissRequested = { barContextMenuOffset = null },
                    anchorAbove = true,
                    menu = { menuState ->
                        taskbarContextMenu(menuState) { barContextMenuOffset = null }
                    },
                )
            }
        }
    }
}

@Composable
private fun TaskbarBandGripper(
    resolveStartWidthPx: () -> Float,
    onDragStart: () -> Unit,
    onDragDeltaPx: (startWidthPx: Float, totalDragRightPx: Float) -> Unit,
    onDragEnd: () -> Unit,
    onDoubleClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = Win9xTheme.colorScheme
    val pointerScheme = Win9xTheme.pointerScheme
    val currentResolveStart by rememberUpdatedState(resolveStartWidthPx)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragDelta by rememberUpdatedState(onDragDeltaPx)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDoubleClick by rememberUpdatedState(onDoubleClick)

    var lastClickMark by remember { mutableStateOf<TimeMark?>(null) }
    var gripperCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Row(
        modifier = modifier
            .height(TaskbarButtonRowHeight)
            .onGloballyPositioned { gripperCoords = it }
            .semantics { contentDescription = "Resize Quick Launch" }
            .win9xPointerHoverIcon(pointerScheme.horizontalResize)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val startWidthPx = currentResolveStart()
                    val startRootX = gripperCoords
                        ?.takeIf { it.isAttached }
                        ?.localToRoot(down.position)?.x
                    var fallbackDragRightPx = 0f
                    var moved = false
                    currentOnDragStart()
                    val pointerId = down.id
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            val coords = gripperCoords?.takeIf { it.isAttached }
                            val totalDragRightPx = if (startRootX != null && coords != null) {
                                coords.localToRoot(change.position).x - startRootX
                            } else {
                                fallbackDragRightPx += (change.position.x - change.previousPosition.x)
                                fallbackDragRightPx
                            }
                            val didMove = if (startRootX != null && coords != null) {
                                totalDragRightPx != 0f
                            } else {
                                change.position.x != change.previousPosition.x
                            }
                            if (didMove) {
                                moved = true
                                change.consume()
                                currentOnDragDelta(startWidthPx, totalDragRightPx)
                            }
                            if (!change.pressed) break
                        }
                    } finally {
                        currentOnDragEnd()
                    }
                    if (!moved) {
                        val previous = lastClickMark
                        val now = TimeSource.Monotonic.markNow()
                        if (previous != null && previous.elapsedNow().inWholeMilliseconds <= 500L) {
                            lastClickMark = null
                            currentOnDoubleClick()
                        } else {
                            lastClickMark = now
                        }
                    } else {
                        lastClickMark = null
                    }
                }
            }
            .padding(horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(1.dp).height(20.dp).background(colorScheme.buttonShadow))
        Box(Modifier.width(1.dp).height(20.dp).background(colorScheme.buttonHighlight))
        Spacer(Modifier.width(2.dp))
        Box(
            Modifier
                .width(3.dp)
                .height(16.dp)
                .background(colorScheme.buttonFace)
                .win9xBorder(
                    outerStartTop = colorScheme.buttonHighlight,
                    outerEndBottom = colorScheme.buttonShadow,
                    borderWidth = Win9xTheme.singleBorderWidthPx,
                ),
        )
    }
}

/**
 * Etched vertical taskbar band separator with an optional raised drag gripper visual.
 */
@Composable
fun TaskbarSeparator(
    modifier: Modifier = Modifier,
    showGripper: Boolean = false,
) {
    val colorScheme = Win9xTheme.colorScheme
    Row(
        modifier = modifier.height(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(1.dp).fillMaxHeight().background(colorScheme.buttonShadow))
        Box(Modifier.width(1.dp).fillMaxHeight().background(colorScheme.buttonHighlight))
        if (showGripper) {
            Spacer(Modifier.width(2.dp))
            Box(
                Modifier
                    .width(3.dp)
                    .height(16.dp)
                    .background(colorScheme.buttonFace)
                    .win9xBorder(
                        outerStartTop = colorScheme.buttonHighlight,
                        outerEndBottom = colorScheme.buttonShadow,
                        borderWidth = Win9xTheme.singleBorderWidthPx,
                    ),
            )
        }
    }
}

/**
 * Sunken Windows 9x taskbar notification area hosting [trayIcons] and an optional live clock.
 */
@Composable
fun TaskbarSystemTray(
    modifier: Modifier = Modifier,
    showClock: Boolean = true,
    use24HourClock: Boolean = false,
    clockText: String? = null,
    clockTooltip: String? = null,
    onClockDoubleClick: (() -> Unit)? = null,
    trayIcons: (@Composable RowScope.() -> Unit)? = null,
) {
    val liveClock = if (showClock && (clockText == null || clockTooltip == null)) {
        rememberWin9xTaskbarClock(use24Hour = use24HourClock)
    } else {
        null
    }
    val resolvedClockText = clockText ?: liveClock?.timeText.orEmpty()
    val resolvedClockTooltip = clockTooltip ?: liveClock?.dateTooltip

    Row(
        modifier = modifier
            .height(TaskbarButtonRowHeight)
            .statusBarBorder()
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (trayIcons != null) {
            trayIcons()
        }
        if (showClock) {
            var lastClickMark by remember { mutableStateOf<TimeMark?>(null) }
            TooltipBox(
                tooltip = resolvedClockTooltip,
                enabled = !resolvedClockTooltip.isNullOrEmpty(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxHeight()
                        .then(
                            if (onClockDoubleClick != null) {
                                Modifier.pointerInput(onClockDoubleClick) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            if (event.type == PointerEventType.Press && event.buttons.isPrimaryPressed) {
                                                val previous = lastClickMark
                                                val now = TimeSource.Monotonic.markNow()
                                                if (previous != null && previous.elapsedNow().inWholeMilliseconds <= 500L) {
                                                    lastClickMark = null
                                                    onClockDoubleClick()
                                                } else {
                                                    lastClickMark = now
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Modifier
                            }
                        ),
                ) {
                    Text(
                        text = resolvedClockText,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskbarStartButton(
    label: String,
    icon: (@Composable () -> Unit)?,
    tooltip: String?,
    isOpen: Boolean,
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val effectiveEnabled = LocalContentEnabled.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val focusRequester = remember { FocusRequester() }
    val optionState = if (isOpen) OptionSetState.On else OptionSetState.Off
    val visual = resolveOptionSetVisualState(
        state = optionState,
        enabled = effectiveEnabled,
        isPressed = isPressed,
    )

    TooltipBox(
        tooltip = tooltip,
        enabled = !tooltip.isNullOrEmpty() && !isOpen,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .height(TaskbarButtonRowHeight)
                .defaultMinSize(minWidth = 54.dp, minHeight = TaskbarButtonRowHeight)
                .then(
                    if (visual.showCheckeredBackground) {
                        Modifier.checkeredBackground(
                            Win9xTheme.colorScheme.buttonFace,
                            Win9xTheme.colorScheme.buttonHighlight,
                        )
                    } else {
                        Modifier.background(Win9xTheme.colorScheme.buttonFace)
                    }
                )
                .then(
                    if (visual.showPressedBorder) Modifier.buttonPressedBorder()
                    else Modifier.buttonNormalBorder()
                )
                .semantics {
                    toggleableState = if (isOpen) ToggleableState.On else ToggleableState.Off
                }
                .win9xClickable(
                    interactionSource = interactionSource,
                    enabled = effectiveEnabled,
                    indication = null,
                    role = Role.Button,
                    focusRequester = focusRequester,
                    activateOnEnter = true,
                    onClick = onClick,
                )
                .focusDashIndication(interactionSource, padding = Win9xMetrics.focusButtonInset)
                .padding(horizontal = 5.dp)
                .then(if (visual.offsetContent) Modifier.offset(1.dp, 1.dp) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (icon != null) {
                    Box(modifier = Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                        icon()
                    }
                }
                Text(
                    text = label,
                    style = Win9xTheme.typography.default.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TaskbarWindowBand(
    items: List<TaskbarItem>,
    rowCount: Int,
    maxButtonWidth: Dp,
    minButtonWidth: Dp,
    onTaskClick: (TaskbarItem) -> Unit,
    onTaskRestore: ((TaskbarItem) -> Unit)?,
    onTaskMinimize: ((TaskbarItem) -> Unit)?,
    onTaskMaximize: ((TaskbarItem) -> Unit)?,
    onTaskClose: ((TaskbarItem) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Layout(
        modifier = modifier.clipToBounds(),
        content = {
            items.forEach { item ->
                TaskbarTaskButton(
                    item = item,
                    onClick = { onTaskClick(item) },
                    onRestore = onTaskRestore?.let { cb -> { cb(item) } },
                    onMinimize = onTaskMinimize?.let { cb -> { cb(item) } },
                    onMaximize = onTaskMaximize?.let { cb -> { cb(item) } },
                    onClose = onTaskClose?.let { cb -> { cb(item) } },
                )
            }
        },
    ) { measurables, constraints ->
        val totalHeight = constraints.maxHeight.coerceAtLeast(0)
        val availableWidth = constraints.maxWidth.coerceAtLeast(0)
        if (measurables.isEmpty() || availableWidth == 0) {
            return@Layout layout(availableWidth, totalHeight) {}
        }

        val safeRows = rowCount.coerceAtLeast(1)
        val hSpacingPx = 3.dp.roundToPx()
        val vSpacingPx = 2.dp.roundToPx()
        val rowHeightPx = TaskbarButtonRowHeight.roundToPx().coerceAtMost(totalHeight).coerceAtLeast(1)
        val maxPx = maxButtonWidth.roundToPx().coerceAtLeast(1)
        val minPx = minButtonWidth.roundToPx().coerceIn(1, maxPx)
        val itemsPerRow = ((measurables.size + safeRows - 1) / safeRows).coerceAtLeast(1)
        val buttonWidthPx = calculateTaskbarButtonWidthPx(
            availableWidthPx = availableWidth,
            itemCount = measurables.size,
            spacingPx = hSpacingPx,
            maxButtonWidthPx = maxPx,
            minButtonWidthPx = minPx,
            rowCount = safeRows,
        )
        val childConstraints = Constraints.fixed(width = buttonWidthPx, height = rowHeightPx)
        val placeables = measurables.map { it.measure(childConstraints) }

        layout(availableWidth, totalHeight) {
            placeables.forEachIndexed { index, placeable ->
                val row = index / itemsPerRow
                val col = index % itemsPerRow
                val x = col * (buttonWidthPx + hSpacingPx)
                val y = row * (rowHeightPx + vSpacingPx)
                placeable.place(x, y)
            }
        }
    }
}

@Composable
private fun TaskbarTaskButton(
    item: TaskbarItem,
    onClick: () -> Unit,
    onRestore: (() -> Unit)?,
    onMinimize: (() -> Unit)?,
    onMaximize: (() -> Unit)?,
    onClose: (() -> Unit)?,
) {
    val effectiveEnabled = LocalContentEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val focusRequester = remember { FocusRequester() }
    val isActiveButton = item.isActive && !item.isMinimized
    val optionState = if (isActiveButton) OptionSetState.On else OptionSetState.Off
    val visual = resolveOptionSetVisualState(
        state = optionState,
        enabled = effectiveEnabled,
        isPressed = isPressed,
    )
    val hasContextMenu = onRestore != null || onMinimize != null || onMaximize != null || onClose != null
    var contextMenuOffset by remember(item.id) { mutableStateOf<IntOffset?>(null) }

    Box {
        TooltipBox(
            tooltip = item.title,
            enabled = item.title.isNotEmpty() && contextMenuOffset == null,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .then(
                        if (visual.showCheckeredBackground) {
                            Modifier.checkeredBackground(
                                Win9xTheme.colorScheme.buttonFace,
                                Win9xTheme.colorScheme.buttonHighlight,
                            )
                        } else {
                            Modifier.background(Win9xTheme.colorScheme.buttonFace)
                        }
                    )
                    .then(
                        if (visual.showPressedBorder) Modifier.buttonPressedBorder()
                        else Modifier.buttonNormalBorder()
                    )
                    .semantics {
                        selected = isActiveButton
                    }
                    .then(
                        if (hasContextMenu) {
                            Modifier.win9xContextMenu(
                                enabled = effectiveEnabled,
                                onOpenContextMenu = { offset -> contextMenuOffset = offset },
                            )
                        } else {
                            Modifier
                        }
                    )
                    .win9xClickable(
                        interactionSource = interactionSource,
                        enabled = effectiveEnabled,
                        indication = null,
                        role = Role.Button,
                        focusRequester = focusRequester,
                        activateOnEnter = true,
                        onClick = onClick,
                    )
                    .focusDashIndication(interactionSource, padding = Win9xMetrics.focusButtonInset)
                    .padding(horizontal = 4.dp)
                    .then(if (visual.offsetContent) Modifier.offset(1.dp, 1.dp) else Modifier),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                        if (item.icon != null) {
                            item.icon.invoke()
                        } else {
                            Image(
                                painter = rememberVectorPainter(Win9xShellIcons.Window),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Text(
                        text = item.title,
                        style = if (isActiveButton) {
                            Win9xTheme.typography.default.copy(fontWeight = FontWeight.Bold)
                        } else {
                            Win9xTheme.typography.default
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        val activeMenuOffset = contextMenuOffset
        if (activeMenuOffset != null && hasContextMenu) {
            val menuStateFlags = resolveTaskbarWindowMenuState(item)
            PopupMenu(
                offset = activeMenuOffset,
                onDismissRequested = { contextMenuOffset = null },
                anchorAbove = true,
                menu = { menuState ->
                    if (onRestore != null) {
                        MenuItemLabel(
                            label = "Restore",
                            mnemonic = 'R',
                            enabled = menuStateFlags.restoreEnabled,
                            isDefault = item.isMinimized,
                            modifier = Modifier.menuItem("task_restore", enabled = menuStateFlags.restoreEnabled),
                            selected = menuState.selectedItem == "task_restore",
                            onClick = { onRestore() },
                        )
                    }
                    if (onMinimize != null) {
                        MenuItemLabel(
                            label = "Minimize",
                            mnemonic = 'n',
                            enabled = menuStateFlags.minimizeEnabled,
                            modifier = Modifier.menuItem("task_minimize", enabled = menuStateFlags.minimizeEnabled),
                            selected = menuState.selectedItem == "task_minimize",
                            onClick = { onMinimize() },
                        )
                    }
                    if (onMaximize != null) {
                        MenuItemLabel(
                            label = "Maximize",
                            mnemonic = 'x',
                            enabled = menuStateFlags.maximizeEnabled,
                            modifier = Modifier.menuItem("task_maximize", enabled = menuStateFlags.maximizeEnabled),
                            selected = menuState.selectedItem == "task_maximize",
                            onClick = { onMaximize() },
                        )
                    }
                    if (onClose != null) {
                        if (onRestore != null || onMinimize != null || onMaximize != null) {
                            MenuItemDivider()
                        }
                        MenuItemLabel(
                            label = "Close",
                            mnemonic = 'C',
                            shortcut = "Alt+F4",
                            enabled = menuStateFlags.closeEnabled,
                            isDefault = !item.isMinimized,
                            modifier = Modifier.menuItem("task_close", enabled = menuStateFlags.closeEnabled),
                            selected = menuState.selectedItem == "task_close",
                            onClick = { onClose() },
                        )
                    }
                },
            )
        }
    }
}
