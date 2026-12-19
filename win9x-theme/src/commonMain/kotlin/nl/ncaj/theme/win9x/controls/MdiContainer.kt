package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.ColorScheme
import nl.ncaj.theme.win9x.LocalWin9xSoundPlayer
import nl.ncaj.theme.win9x.Win9xSoundEvent
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.resizePointerIcon
import nl.ncaj.theme.win9x.sunkenBorder
import nl.ncaj.theme.win9x.vector.Cross
import nl.ncaj.theme.win9x.vector.Icons
import nl.ncaj.theme.win9x.vector.Maximize
import nl.ncaj.theme.win9x.vector.Minimize
import nl.ncaj.theme.win9x.vector.RestoreWindow
import nl.ncaj.theme.win9x.win9xContextMenu
import nl.ncaj.theme.win9x.win9xPointerHoverIcon
import nl.ncaj.theme.win9x.windowBorder
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.time.TimeMark
import kotlin.time.TimeSource

internal val MdiMinimizedBarWidth = 160.dp
internal val MdiMinimizedBarHeight = 24.dp

/**
 * State holder for a single MDI child window managed by [MdiState] inside an [MdiContainer].
 */
@Stable
class MdiChildWindowState(
    val id: Any,
    title: String,
    initialSize: DpSize = DpSize(340.dp, 220.dp),
    initialPosition: DpOffset = DpOffset.Zero,
    initialMaximized: Boolean = false,
    initialMinimized: Boolean = false,
    val minimizable: Boolean = true,
    val maximizable: Boolean = true,
    val resizable: Boolean = true,
    val closeEnabled: Boolean = true,
    val minSize: DpSize = DpSize(160.dp, 100.dp),
) {
    var title: String by mutableStateOf(title)
    var size: DpSize by mutableStateOf(initialSize)
    var position: DpOffset by mutableStateOf(initialPosition)
    var isMaximized: Boolean by mutableStateOf(initialMaximized)
    var isMinimized: Boolean by mutableStateOf(initialMinimized)
    var minimizedPosition: DpOffset? by mutableStateOf(null)
}

/**
 * Computes staggered diagonal Win9x MDI Cascade bounds for [count] non-minimized child windows
 * within [workspaceSize].
 */
internal fun computeMdiCascadeBounds(
    count: Int,
    workspaceSize: DpSize,
    minSize: DpSize = DpSize(160.dp, 100.dp),
    step: Dp = 24.dp,
): List<WindowBounds> {
    if (count <= 0 || workspaceSize.width <= 0.dp || workspaceSize.height <= 0.dp) return emptyList()
    val childWidth = (workspaceSize.width * 0.68f)
        .coerceAtLeast(minSize.width)
        .coerceAtMost(workspaceSize.width)
    val childHeight = (workspaceSize.height * 0.68f)
        .coerceAtLeast(minSize.height)
        .coerceAtMost(workspaceSize.height)

    val maxStepsX = ((workspaceSize.width - childWidth) / step).toInt().coerceAtLeast(0)
    val maxStepsY = ((workspaceSize.height - childHeight) / step).toInt().coerceAtLeast(0)
    val cycleLength = (minOf(maxStepsX, maxStepsY) + 1).coerceAtLeast(1)

    return List(count) { idx ->
        val slot = idx % cycleLength
        val x = (step * slot).coerceAtMost((workspaceSize.width - childWidth).coerceAtLeast(0.dp))
        val y = (step * slot).coerceAtMost((workspaceSize.height - childHeight).coerceAtLeast(0.dp))
        WindowBounds(
            x = x,
            y = y,
            width = childWidth,
            height = childHeight,
        )
    }
}

/**
 * Computes Win9x MDI Tile Horizontal (stacked rows) or Tile Vertical (side-by-side columns)
 * bounds for [count] non-minimized child windows within [workspaceSize].
 */
internal fun computeMdiTileBounds(
    count: Int,
    workspaceSize: DpSize,
    horizontal: Boolean,
): List<WindowBounds> {
    if (count <= 0 || workspaceSize.width <= 0.dp || workspaceSize.height <= 0.dp) return emptyList()
    if (count == 1) {
        return listOf(WindowBounds(0.dp, 0.dp, workspaceSize.width, workspaceSize.height))
    }

    val primaryCount: Int
    val secondaryCount: Int
    if (count <= 3) {
        if (horizontal) {
            primaryCount = count // rows
            secondaryCount = 1   // cols
        } else {
            primaryCount = 1     // rows
            secondaryCount = count // cols
        }
    } else {
        val root = floor(sqrt(count.toDouble())).toInt().coerceAtLeast(1)
        if (horizontal) {
            primaryCount = ceil(count.toDouble() / root).toInt()
            secondaryCount = root
        } else {
            secondaryCount = ceil(count.toDouble() / root).toInt()
            primaryCount = root
        }
    }

    val rows = primaryCount.coerceAtLeast(1)
    val cols = secondaryCount.coerceAtLeast(1)
    val cellHeight = workspaceSize.height / rows

    val result = mutableListOf<WindowBounds>()
    var remaining = count
    for (row in 0 until rows) {
        if (remaining <= 0) break
        val colsInRow = if (row == rows - 1) remaining.coerceAtMost(cols) else cols
        val rowCellWidth = workspaceSize.width / colsInRow
        for (col in 0 until colsInRow) {
            result.add(
                WindowBounds(
                    x = rowCellWidth * col,
                    y = cellHeight * row,
                    width = rowCellWidth,
                    height = cellHeight,
                ),
            )
            remaining--
        }
    }
    return result
}

/**
 * Computes classic Win9x bottom-left tiled positions for [count] minimized MDI child title bars.
 */
internal fun computeMdiMinimizedIconPositions(
    count: Int,
    workspaceSize: DpSize,
    iconWidth: Dp = MdiMinimizedBarWidth,
    iconHeight: Dp = MdiMinimizedBarHeight,
): List<DpOffset> {
    if (count <= 0) return emptyList()
    val perRow = if (workspaceSize.width > 0.dp) {
        (workspaceSize.width / iconWidth).toInt().coerceAtLeast(1)
    } else {
        1
    }
    return List(count) { idx ->
        val col = idx % perRow
        val rowFromBottom = idx / perRow
        val x = iconWidth * col
        val y = (workspaceSize.height - iconHeight * (rowFromBottom + 1)).coerceAtLeast(0.dp)
        DpOffset(x, y)
    }
}

/**
 * Hoisted state manager for an [MdiContainer], managing child window z-order, active child focus,
 * maximized child menu-bar merging, minimized icon arrangement, and classic MDI commands
 * (`cascade`, `tileHorizontal`, `tileVertical`, `arrangeIcons`, `Ctrl+Tab`/`Ctrl+F6` cycling).
 */
@Stable
class MdiState(
    initialChildren: List<MdiChildWindowState> = emptyList(),
) {
    private val _children = mutableStateListOf<MdiChildWindowState>().apply {
        addAll(initialChildren)
    }

    /** Open child windows ordered from bottom-most to top-most z-order. */
    val children: List<MdiChildWindowState> get() = _children

    /** Currently active child window ID, or `null` when no child windows are open. */
    var activeChildId: Any? by mutableStateOf(initialChildren.lastOrNull()?.id)
        private set

    /** Last measured workspace size inside [MdiContainer]. */
    var workspaceSize: DpSize by mutableStateOf(DpSize.Zero)
        internal set

    val activeChild: MdiChildWindowState?
        get() = _children.firstOrNull { it.id == activeChildId }

    val maximizedChild: MdiChildWindowState?
        get() = activeChild?.takeIf { it.isMaximized && !it.isMinimized }
            ?: _children.lastOrNull { it.isMaximized && !it.isMinimized }

    val hasMaximizedChild: Boolean
        get() = maximizedChild != null

    fun findChild(id: Any): MdiChildWindowState? = _children.firstOrNull { it.id == id }

    fun open(
        child: MdiChildWindowState,
        activate: Boolean = true,
    ) {
        if (_children.any { it.id == child.id }) {
            if (activate) activate(child.id)
            return
        }
        val shouldInheritMaximized = hasMaximizedChild && child.maximizable && !child.isMinimized
        if (shouldInheritMaximized) {
            _children.forEach { it.isMaximized = false }
            child.isMaximized = true
        }
        _children.add(child)
        if (activate) {
            activeChildId = child.id
        }
    }

    fun close(id: Any) {
        val target = findChild(id) ?: return
        val wasMaximized = target.isMaximized && !target.isMinimized
        val removed = _children.removeAll { it.id == id }
        if (!removed) return
        if (activeChildId == id) {
            val next = _children.lastOrNull { !it.isMinimized } ?: _children.lastOrNull()
            if (wasMaximized && next != null && !next.isMinimized && next.maximizable) {
                next.isMaximized = true
            }
            activeChildId = next?.id
        }
    }

    fun activate(id: Any) {
        val index = _children.indexOfFirst { it.id == id }
        if (index < 0) return
        val target = _children[index]
        val wasAnyMaximized = hasMaximizedChild
        if (index != _children.lastIndex) {
            _children.removeAt(index)
            _children.add(target)
        }
        if (wasAnyMaximized && !target.isMinimized && target.maximizable) {
            _children.forEach { it.isMaximized = (it.id == id) }
        }
        activeChildId = id
    }

    /** Activates the next MDI child window (`Ctrl+Tab` / `Ctrl+F6`). */
    fun activateNext(): Boolean {
        if (_children.size < 2) return false
        val currentId = activeChildId
        val next = _children.firstOrNull { it.id != currentId } ?: return false
        if (next.isMinimized) {
            next.isMinimized = false
        }
        activate(next.id)
        return true
    }

    /** Activates the previous MDI child window (`Ctrl+Shift+Tab` / `Ctrl+Shift+F6`). */
    fun activatePrevious(): Boolean {
        if (_children.size < 2) return false
        val currentId = activeChildId
        val currentIndex = _children.indexOfFirst { it.id == currentId }
        val prevIndex = if (currentIndex <= 0) _children.lastIndex else currentIndex - 1
        val prev = _children[prevIndex]
        if (prev.isMinimized) {
            prev.isMinimized = false
        }
        activate(prev.id)
        return true
    }

    fun maximize(id: Any) {
        val child = findChild(id) ?: return
        if (!child.maximizable) return
        _children.forEach { it.isMaximized = false }
        child.isMinimized = false
        child.isMaximized = true
        activate(id)
    }

    fun minimize(id: Any) {
        val child = findChild(id) ?: return
        if (!child.minimizable) return
        child.isMaximized = false
        child.isMinimized = true
        if (child.minimizedPosition == null) {
            val minimizedCount = _children.count { it.isMinimized }
            val positions = computeMdiMinimizedIconPositions(
                count = minimizedCount,
                workspaceSize = workspaceSize,
            )
            child.minimizedPosition = positions.lastOrNull() ?: DpOffset.Zero
        }
        if (activeChildId == id) {
            val next = _children.lastOrNull { it.id != id && !it.isMinimized }
            if (next != null) {
                activeChildId = next.id
            }
        }
    }

    fun restore(id: Any) {
        val child = findChild(id) ?: return
        child.isMaximized = false
        child.isMinimized = false
        activate(id)
    }

    fun cascade(size: DpSize = workspaceSize) {
        val targets = _children.filter { !it.isMinimized }
        if (targets.isEmpty()) return
        val boundsList = computeMdiCascadeBounds(count = targets.size, workspaceSize = size)
        targets.forEachIndexed { idx, child ->
            val bounds = boundsList.getOrNull(idx) ?: return@forEachIndexed
            child.isMaximized = false
            child.position = DpOffset(bounds.x, bounds.y)
            child.size = DpSize(bounds.width, bounds.height)
        }
        activeChildId = targets.last().id
    }

    fun tileHorizontal(size: DpSize = workspaceSize) {
        val targets = _children.filter { !it.isMinimized }
        if (targets.isEmpty()) return
        val boundsList = computeMdiTileBounds(count = targets.size, workspaceSize = size, horizontal = true)
        targets.forEachIndexed { idx, child ->
            val bounds = boundsList.getOrNull(idx) ?: return@forEachIndexed
            child.isMaximized = false
            child.position = DpOffset(bounds.x, bounds.y)
            child.size = DpSize(bounds.width, bounds.height)
        }
    }

    fun tileVertical(size: DpSize = workspaceSize) {
        val targets = _children.filter { !it.isMinimized }
        if (targets.isEmpty()) return
        val boundsList = computeMdiTileBounds(count = targets.size, workspaceSize = size, horizontal = false)
        targets.forEachIndexed { idx, child ->
            val bounds = boundsList.getOrNull(idx) ?: return@forEachIndexed
            child.isMaximized = false
            child.position = DpOffset(bounds.x, bounds.y)
            child.size = DpSize(bounds.width, bounds.height)
        }
    }

    fun arrangeIcons(size: DpSize = workspaceSize) {
        val minimized = _children.filter { it.isMinimized }
        if (minimized.isEmpty()) return
        val positions = computeMdiMinimizedIconPositions(count = minimized.size, workspaceSize = size)
        minimized.forEachIndexed { idx, child ->
            child.minimizedPosition = positions.getOrNull(idx) ?: DpOffset.Zero
        }
    }
}

@Composable
fun rememberMdiState(
    initialChildren: List<MdiChildWindowState> = emptyList(),
): MdiState = remember { MdiState(initialChildren = initialChildren) }

/**
 * Windows 9x Multiple Document Interface (`MDICLIENT`) workspace container.
 *
 * Renders a classic sunken [ColorScheme.appWorkspace] surface hosting multiple draggable,
 * 8-edge resizable, minimizable, and maximizable child windows with z-order management,
 * XOR halftone drag/resize outlines, `Ctrl+Tab`/`Ctrl+F6` child cycling, and `Ctrl+F4` close.
 *
 * Pass [state] to [MenuBar] (`mdiState = state`) to merge a maximized child's document icon
 * system menu and Minimize/Restore/Close buttons directly into the parent window's menu bar,
 * matching authentic Windows 9x MDI applications.
 */
@Composable
fun MdiContainer(
    state: MdiState,
    modifier: Modifier = Modifier,
    onChildCloseRequested: (Any) -> Unit = { state.close(it) },
    childIcon: (@Composable (MdiChildWindowState) -> Unit)? = null,
    childContent: @Composable BoxScope.(MdiChildWindowState) -> Unit,
) {
    val colorScheme = Win9xTheme.colorScheme
    val density = LocalDensity.current
    val currentOnClose by rememberUpdatedState(onChildCloseRequested)

    Box(
        modifier = modifier
            .background(colorScheme.appWorkspace)
            .sunkenBorder()
            .clipToBounds()
            .onSizeChanged { newSize ->
                state.workspaceSize = with(density) {
                    DpSize(newSize.width.toDp(), newSize.height.toDp())
                }
            }
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || !event.isCtrlPressed) {
                    return@onPreviewKeyEvent false
                }
                when (event.key) {
                    Key.Tab, Key.F6 -> {
                        if (event.isShiftPressed) state.activatePrevious() else state.activateNext()
                    }

                    Key.F4 -> {
                        val active = state.activeChild
                        if (active != null && active.closeEnabled) {
                            currentOnClose(active.id)
                            true
                        } else {
                            false
                        }
                    }

                    else -> false
                }
            },
    ) {
        val soundPlayer = LocalWin9xSoundPlayer.current
        val maximized = state.maximizedChild
        if (maximized != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colorScheme.buttonFace),
            ) {
                childContent(maximized)
            }
        } else {
            state.children.forEach { child ->
                val isActive = state.activeChildId == child.id
                if (child.isMinimized) {
                    MdiMinimizedChildBar(
                        child = child,
                        isActive = isActive,
                        workspaceSize = state.workspaceSize,
                        onActivate = { state.activate(child.id) },
                        onRestore = {
                            state.restore(child.id)
                            soundPlayer(Win9xSoundEvent.RestoreUp)
                        },
                        onMaximize = {
                            state.maximize(child.id)
                            soundPlayer(Win9xSoundEvent.Maximize)
                        },
                        onClose = { currentOnClose(child.id) },
                        icon = childIcon?.let { provider -> { provider(child) } },
                    )
                } else {
                    MdiFloatingChildWindow(
                        child = child,
                        isActive = isActive,
                        workspaceSize = state.workspaceSize,
                        onActivate = { state.activate(child.id) },
                        onMinimize = {
                            state.minimize(child.id)
                            soundPlayer(Win9xSoundEvent.Minimize)
                        },
                        onMaximize = {
                            state.maximize(child.id)
                            soundPlayer(Win9xSoundEvent.Maximize)
                        },
                        onClose = { currentOnClose(child.id) },
                        icon = childIcon?.let { provider -> { provider(child) } },
                        content = { childContent(child) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MdiFloatingChildWindow(
    child: MdiChildWindowState,
    isActive: Boolean,
    workspaceSize: DpSize,
    onActivate: () -> Unit,
    onMinimize: () -> Unit,
    onMaximize: () -> Unit,
    onClose: () -> Unit,
    icon: (@Composable () -> Unit)?,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val pointerScheme = Win9xTheme.pointerScheme
    val colorScheme = Win9xTheme.colorScheme
    val doubleTapTimeoutMillis = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val handlePx = with(density) { 4.dp.toPx() }
    val cornerPx = with(density) { 12.dp.toPx() }

    var hoverEdge by remember(child.id) { mutableStateOf<WindowResizeEdge?>(null) }
    var draggingEdge by remember(child.id) { mutableStateOf<WindowResizeEdge?>(null) }
    var outlineBounds by remember(child.id) { mutableStateOf<WindowBounds?>(null) }
    var showSystemMenu by remember(child.id) { mutableStateOf(false) }
    var systemMenuOffset by remember(child.id) { mutableStateOf(IntOffset.Zero) }
    var titleBarHeightPx by remember(child.id) { mutableIntStateOf(0) }

    val clampedBounds = remember(child.position, child.size, workspaceSize, child.minSize) {
        val raw = WindowBounds(
            x = child.position.x,
            y = child.position.y,
            width = child.size.width.coerceAtLeast(child.minSize.width),
            height = child.size.height.coerceAtLeast(child.minSize.height),
        )
        if (workspaceSize.width > 0.dp && workspaceSize.height > 0.dp) {
            clampDesktopWindowMove(raw, workspaceSize)
        } else {
            raw
        }
    }

    val activeResizeEdge = draggingEdge ?: hoverEdge
    val resizeCursor = resizePointerIcon(activeResizeEdge, pointerScheme)

    Box(
        modifier = Modifier
            .offset(x = clampedBounds.x, y = clampedBounds.y)
            .size(width = clampedBounds.width, height = clampedBounds.height)
            .win9xPointerHoverIcon(resizeCursor)
            .pointerInput(child.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press) {
                            onActivate()
                        }
                    }
                }
            }
            .then(
                if (child.resizable) {
                    Modifier.pointerInput(child.id, workspaceSize, handlePx, cornerPx) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val pos = event.changes.firstOrNull()?.position ?: continue
                                when (event.type) {
                                    PointerEventType.Move, PointerEventType.Enter -> {
                                        hoverEdge = resolveResizeEdge(pos, size, handlePx, cornerPx)
                                    }

                                    PointerEventType.Exit -> {
                                        if (draggingEdge == null) hoverEdge = null
                                    }

                                    PointerEventType.Press -> {
                                        val down = event.changes.firstOrNull { it.pressed } ?: continue
                                        if (!event.buttons.isPrimaryPressed) continue
                                        val edge = resolveResizeEdge(down.position, size, handlePx, cornerPx)
                                            ?: continue
                                        down.consume()
                                        onActivate()
                                        draggingEdge = edge
                                        val pointerId = down.id
                                        val startScreenX = down.position.x
                                        val startScreenY = down.position.y
                                        val startBounds = clampedBounds
                                        outlineBounds = startBounds

                                        var totalDx = 0f
                                        var totalDy = 0f
                                        var prevPos = down.position
                                        while (true) {
                                            val moveEvent = awaitPointerEvent(PointerEventPass.Initial)
                                            val change = moveEvent.changes.firstOrNull { it.id == pointerId } ?: break
                                            totalDx += (change.position.x - prevPos.x)
                                            totalDy += (change.position.y - prevPos.y)
                                            prevPos = change.position
                                            change.consume()
                                            val dxDp = with(density) { totalDx.toDp() }
                                            val dyDp = with(density) { totalDy.toDp() }
                                            val resized = resizeWindowBounds(
                                                initial = startBounds,
                                                edge = edge,
                                                deltaX = dxDp,
                                                deltaY = dyDp,
                                                minSize = child.minSize,
                                            )
                                            val next = if (workspaceSize.width > 0.dp && workspaceSize.height > 0.dp) {
                                                clampDesktopWindowResize(resized, edge, workspaceSize, child.minSize)
                                            } else {
                                                resized
                                            }
                                            outlineBounds = next
                                            if (!change.pressed) {
                                                child.position = DpOffset(next.x, next.y)
                                                child.size = DpSize(next.width, next.height)
                                                break
                                            }
                                        }
                                        // Suppress unused warnings if drag never moved
                                        @Suppress("UNUSED_EXPRESSION")
                                        startScreenX + startScreenY
                                        draggingEdge = null
                                        outlineBounds = null
                                    }

                                    else -> Unit
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        val sizeGripComposable: (@Composable () -> Unit)? = if (child.resizable) {
            {
                var startBounds by remember { mutableStateOf<WindowBounds?>(null) }
                var totalDelta by remember { mutableStateOf(Offset.Zero) }
                SizeGrip(
                    modifier = Modifier.win9xPointerHoverIcon(pointerScheme.northWestSouthEastResize),
                    onDragStart = {
                        onActivate()
                        startBounds = clampedBounds
                        totalDelta = Offset.Zero
                        outlineBounds = clampedBounds
                    },
                    onDrag = { delta ->
                        val start = startBounds ?: return@SizeGrip
                        totalDelta += delta
                        val resized = with(density) {
                            resizeWindowBounds(
                                initial = start,
                                edge = WindowResizeEdge.SouthEast,
                                deltaX = totalDelta.x.toDp(),
                                deltaY = totalDelta.y.toDp(),
                                minSize = child.minSize,
                            )
                        }
                        outlineBounds = if (workspaceSize.width > 0.dp && workspaceSize.height > 0.dp) {
                            clampDesktopWindowResize(resized, WindowResizeEdge.SouthEast, workspaceSize, child.minSize)
                        } else {
                            resized
                        }
                    },
                    onDragEnd = {
                        outlineBounds?.let { next ->
                            child.position = DpOffset(next.x, next.y)
                            child.size = DpSize(next.width, next.height)
                        }
                        outlineBounds = null
                        startBounds = null
                    },
                    onDragCancel = {
                        outlineBounds = null
                        startBounds = null
                    },
                )
            }
        } else {
            null
        }

        Window(
            modifier = Modifier.fillMaxSize(),
            isActive = isActive,
            sizeGrip = sizeGripComposable,
            minHeight = child.minSize.height,
            titleBar = {
                Box {
                    val captionColor = if (isActive) colorScheme.captionText else colorScheme.inactiveCaptionText
                    val captionStyle = Win9xTheme.typography.caption.copy(
                        color = captionColor,
                        fontWeight = FontWeight.Bold,
                    )

                    TitleBar(
                        isActive = isActive,
                        style = WindowStyle.Primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onPlaced { titleBarHeightPx = it.size.height }
                            .win9xContextMenu(
                                onOpenContextMenu = { offset ->
                                    onActivate()
                                    systemMenuOffset = offset
                                    showSystemMenu = true
                                },
                            ),
                    ) {
                        if (icon != null) {
                            MdiIconTriggerSlot(
                                onClick = {
                                    onActivate()
                                    systemMenuOffset = IntOffset(0, titleBarHeightPx)
                                    showSystemMenu = true
                                },
                                onDoubleClick = {
                                    if (child.closeEnabled) onClose()
                                },
                                icon = icon,
                            )
                            Spacer(Modifier.width(2.dp))
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .pointerInput(child.id, workspaceSize, doubleTapTimeoutMillis) {
                                    var lastTapMark: TimeMark? = null
                                    awaitPointerEventScope {
                                        while (true) {
                                            val downEvent = awaitPointerEvent(PointerEventPass.Main)
                                            if (downEvent.type != PointerEventType.Press) continue
                                            if (!downEvent.buttons.isPrimaryPressed) continue
                                            val down = downEvent.changes.firstOrNull { it.pressed && !it.isConsumed }
                                                ?: continue
                                            down.consume()
                                            onActivate()

                                            val now = TimeSource.Monotonic.markNow()
                                            val prevTap = lastTapMark
                                            if (child.maximizable &&
                                                prevTap != null &&
                                                prevTap.elapsedNow().inWholeMilliseconds <= doubleTapTimeoutMillis
                                            ) {
                                                lastTapMark = null
                                                onMaximize()
                                                continue
                                            }
                                            lastTapMark = now

                                            val pointerId = down.id
                                            val startBounds = clampedBounds
                                            var prevPos = down.position
                                            var totalDx = 0f
                                            var totalDy = 0f
                                            var moved = false

                                            while (true) {
                                                val moveEvent = awaitPointerEvent(PointerEventPass.Main)
                                                val change = moveEvent.changes.firstOrNull { it.id == pointerId } ?: break
                                                val dx = change.position.x - prevPos.x
                                                val dy = change.position.y - prevPos.y
                                                prevPos = change.position
                                                totalDx += dx
                                                totalDy += dy
                                                if (!moved && (totalDx * totalDx + totalDy * totalDy) > 9f) {
                                                    moved = true
                                                    lastTapMark = null
                                                }
                                                if (moved) {
                                                    val next = with(density) {
                                                        val raw = moveWindowBounds(startBounds, totalDx.toDp(), totalDy.toDp())
                                                        if (workspaceSize.width > 0.dp && workspaceSize.height > 0.dp) {
                                                            clampDesktopWindowMove(raw, workspaceSize)
                                                        } else {
                                                            raw
                                                        }
                                                    }
                                                    outlineBounds = next
                                                }
                                                change.consume()
                                                if (!change.pressed) {
                                                    if (moved) {
                                                        outlineBounds?.let { next ->
                                                            child.position = DpOffset(next.x, next.y)
                                                        }
                                                    }
                                                    outlineBounds = null
                                                    break
                                                }
                                            }
                                        }
                                    }
                                }
                                .padding(horizontal = 2.dp),
                        ) {
                            Text(
                                text = child.title,
                                style = captionStyle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        WindowTitleBarButtons(
                            onCloseClick = { if (child.closeEnabled) onClose() },
                            style = WindowStyle.Primary,
                            closeEnabled = child.closeEnabled,
                            minimizable = child.minimizable,
                            maximizable = child.maximizable,
                            isMaximized = false,
                            onMinimizeClick = if (child.minimizable) onMinimize else null,
                            onMaximizeOrRestoreClick = if (child.maximizable) onMaximize else null,
                        )
                    }

                    if (showSystemMenu) {
                        MdiChildSystemPopupMenu(
                            child = child,
                            offset = systemMenuOffset,
                            onDismiss = { showSystemMenu = false },
                            onRestore = {},
                            onMinimize = onMinimize,
                            onMaximize = onMaximize,
                            onClose = onClose,
                        )
                    }
                }
            },
            content = content,
        )
    }

    outlineBounds?.let { preview ->
        WindowDragOutlineOverlay(
            bounds = preview,
            resizable = child.resizable,
            invertBackdrop = true,
        )
    }
}

@Composable
private fun MdiMinimizedChildBar(
    child: MdiChildWindowState,
    isActive: Boolean,
    workspaceSize: DpSize,
    onActivate: () -> Unit,
    onRestore: () -> Unit,
    onMaximize: () -> Unit,
    onClose: () -> Unit,
    icon: (@Composable () -> Unit)?,
) {
    val colorScheme = Win9xTheme.colorScheme
    val density = LocalDensity.current
    val doubleTapTimeoutMillis = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val pos = child.minimizedPosition ?: DpOffset(
        x = 0.dp,
        y = (workspaceSize.height - MdiMinimizedBarHeight).coerceAtLeast(0.dp),
    )

    Box(
        modifier = Modifier
            .offset(x = pos.x, y = pos.y)
            .size(width = MdiMinimizedBarWidth, height = MdiMinimizedBarHeight)
            .windowBorder()
            .padding(Win9xTheme.borderWidthDp)
            .background(colorScheme.buttonFace)
            .padding(1.dp)
            .pointerInput(child.id, workspaceSize, doubleTapTimeoutMillis) {
                var lastTapMark: TimeMark? = null
                awaitPointerEventScope {
                    while (true) {
                        val downEvent = awaitPointerEvent(PointerEventPass.Main)
                        if (downEvent.type != PointerEventType.Press) continue
                        if (!downEvent.buttons.isPrimaryPressed) continue
                        val down = downEvent.changes.firstOrNull { it.pressed && !it.isConsumed } ?: continue
                        down.consume()
                        onActivate()

                        val now = TimeSource.Monotonic.markNow()
                        val prev = lastTapMark
                        if (prev != null && prev.elapsedNow().inWholeMilliseconds <= doubleTapTimeoutMillis) {
                            lastTapMark = null
                            onRestore()
                            continue
                        }
                        lastTapMark = now

                        val pointerId = down.id
                        var prevPos = down.position
                        var currentX = pos.x
                        var currentY = pos.y
                        while (true) {
                            val moveEvent = awaitPointerEvent(PointerEventPass.Main)
                            val change = moveEvent.changes.firstOrNull { it.id == pointerId } ?: break
                            val dx = change.position.x - prevPos.x
                            val dy = change.position.y - prevPos.y
                            prevPos = change.position
                            if (dx != 0f || dy != 0f) {
                                with(density) {
                                    currentX = (currentX + dx.toDp()).coerceIn(
                                        0.dp,
                                        (workspaceSize.width - MdiMinimizedBarWidth).coerceAtLeast(0.dp),
                                    )
                                    currentY = (currentY + dy.toDp()).coerceIn(
                                        0.dp,
                                        (workspaceSize.height - MdiMinimizedBarHeight).coerceAtLeast(0.dp),
                                    )
                                }
                                child.minimizedPosition = DpOffset(currentX, currentY)
                            }
                            change.consume()
                            if (!change.pressed) break
                        }
                    }
                }
            },
    ) {
        val captionColor = if (isActive) colorScheme.captionText else colorScheme.inactiveCaptionText
        TitleBar(
            isActive = isActive,
            style = WindowStyle.Primary,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (icon != null) {
                Box(modifier = Modifier.size(14.dp), contentAlignment = Alignment.Center) {
                    icon()
                }
                Spacer(Modifier.width(2.dp))
            }
            Text(
                text = child.title,
                style = Win9xTheme.typography.caption.copy(
                    color = captionColor,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 2.dp),
            )
            TitleButton(
                painter = rememberVectorPainter(Icons.RestoreWindow),
                contentDescription = "Restore window",
                onClick = onRestore,
            )
            if (child.maximizable) {
                TitleButton(
                    painter = rememberVectorPainter(Icons.Maximize),
                    contentDescription = "Maximize window",
                    onClick = onMaximize,
                )
            }
            Spacer(Modifier.width(2.dp))
            TitleButton(
                painter = rememberVectorPainter(Icons.Cross),
                contentDescription = "Close window",
                onClick = onClose,
                enabled = child.closeEnabled,
            )
        }
    }
}

@Composable
internal fun MdiIconTriggerSlot(
    onClick: () -> Unit,
    onDoubleClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val doubleTapTimeoutMillis = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnDoubleClick by rememberUpdatedState(onDoubleClick)

    Box(
        modifier = modifier
            .size(16.dp)
            .pointerInput(doubleTapTimeoutMillis) {
                var lastTapMark: TimeMark? = null
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        if (event.type != PointerEventType.Press) continue
                        if (!event.buttons.isPrimaryPressed) continue
                        val change = event.changes.firstOrNull { it.pressed && !it.isConsumed } ?: continue
                        change.consume()

                        val now = TimeSource.Monotonic.markNow()
                        val previous = lastTapMark
                        if (previous != null &&
                            previous.elapsedNow().inWholeMilliseconds <= doubleTapTimeoutMillis
                        ) {
                            lastTapMark = null
                            currentOnDoubleClick()
                        } else {
                            lastTapMark = now
                            currentOnClick()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        icon()
    }
}

@Composable
internal fun MdiChildSystemPopupMenu(
    child: MdiChildWindowState,
    offset: IntOffset,
    onDismiss: () -> Unit,
    onRestore: () -> Unit,
    onMinimize: () -> Unit,
    onMaximize: () -> Unit,
    onClose: () -> Unit,
) {
    PopupMenu(
        offset = offset,
        onDismissRequested = onDismiss,
        menu = { menuState ->
            val restoreEnabled = child.isMaximized || child.isMinimized
            val minimizeEnabled = child.minimizable && !child.isMinimized
            val maximizeEnabled = child.maximizable && !child.isMaximized

            MenuItemLabel(
                label = "Restore",
                selected = menuState.selectedItem == "mdi_restore",
                enabled = restoreEnabled,
                modifier = Modifier.menuItem("mdi_restore", enabled = restoreEnabled),
                onClick = {
                    onDismiss()
                    if (restoreEnabled) onRestore()
                },
            )
            MenuItemLabel(
                label = "Minimize",
                selected = menuState.selectedItem == "mdi_minimize",
                enabled = minimizeEnabled,
                modifier = Modifier.menuItem("mdi_minimize", enabled = minimizeEnabled),
                onClick = {
                    onDismiss()
                    if (minimizeEnabled) onMinimize()
                },
            )
            MenuItemLabel(
                label = "Maximize",
                selected = menuState.selectedItem == "mdi_maximize",
                enabled = maximizeEnabled,
                modifier = Modifier.menuItem("mdi_maximize", enabled = maximizeEnabled),
                onClick = {
                    onDismiss()
                    if (maximizeEnabled) onMaximize()
                },
            )
            MenuItemDivider()
            MenuItemLabel(
                label = "Close",
                selected = menuState.selectedItem == "mdi_close",
                enabled = child.closeEnabled,
                isDefault = true,
                shortcut = "Ctrl+F4",
                modifier = Modifier.menuItem("mdi_close", enabled = child.closeEnabled),
                onClick = {
                    onDismiss()
                    if (child.closeEnabled) onClose()
                },
            )
        },
    )
}

@Composable
internal fun MdiMenuBarMergedControls(
    child: MdiChildWindowState,
    onMinimize: () -> Unit,
    onRestore: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (child.minimizable) {
            TitleButton(
                painter = rememberVectorPainter(Icons.Minimize),
                contentDescription = "Minimize document",
                onClick = onMinimize,
            )
        }
        TitleButton(
            painter = rememberVectorPainter(Icons.RestoreWindow),
            contentDescription = "Restore document",
            onClick = onRestore,
        )
        Spacer(Modifier.width(2.dp))
        TitleButton(
            painter = rememberVectorPainter(Icons.Cross),
            contentDescription = "Close document",
            onClick = onClose,
            enabled = child.closeEnabled,
        )
    }
}

@Composable
internal fun MdiDefaultDocumentMiniIcon() {
    val colorScheme = Win9xTheme.colorScheme
    Box(
        modifier = Modifier
            .size(12.dp, 14.dp)
            .background(colorScheme.window)
            .border(1.dp, colorScheme.windowFrame)
            .padding(2.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(colorScheme.activeCaption),
            )
        }
    }
}

/**
 * Convenience [MenuScope] helper populating the classic Windows 9x **Window** menu items:
 * `Cascade`, `Tile Horizontally`, `Tile Vertically`, `Arrange Icons`, plus a numbered list
 * (`1 ...`, `2 ...`) of open MDI child windows with a checkmark on the active document.
 */
@Composable
fun MenuScope.MdiWindowMenuItems(
    mdiState: MdiState,
    menuState: MenuState,
    onDismiss: () -> Unit,
) {
    val hasNonMinimized = mdiState.children.any { !it.isMinimized }
    val hasMinimized = mdiState.children.any { it.isMinimized }

    MenuItemLabel(
        label = "Cascade",
        mnemonic = 'C',
        selected = menuState.selectedItem == "mdi_cascade",
        enabled = hasNonMinimized,
        modifier = Modifier.menuItem("mdi_cascade", enabled = hasNonMinimized),
        onClick = {
            mdiState.cascade()
            onDismiss()
        },
    )
    MenuItemLabel(
        label = "Tile Horizontally",
        mnemonic = 'H',
        selected = menuState.selectedItem == "mdi_tile_h",
        enabled = hasNonMinimized,
        modifier = Modifier.menuItem("mdi_tile_h", enabled = hasNonMinimized),
        onClick = {
            mdiState.tileHorizontal()
            onDismiss()
        },
    )
    MenuItemLabel(
        label = "Tile Vertically",
        mnemonic = 'V',
        selected = menuState.selectedItem == "mdi_tile_v",
        enabled = hasNonMinimized,
        modifier = Modifier.menuItem("mdi_tile_v", enabled = hasNonMinimized),
        onClick = {
            mdiState.tileVertical()
            onDismiss()
        },
    )
    MenuItemLabel(
        label = "Arrange Icons",
        mnemonic = 'A',
        selected = menuState.selectedItem == "mdi_arrange_icons",
        enabled = hasMinimized,
        modifier = Modifier.menuItem("mdi_arrange_icons", enabled = hasMinimized),
        onClick = {
            mdiState.arrangeIcons()
            onDismiss()
        },
    )

    if (mdiState.children.isNotEmpty()) {
        MenuItemDivider()
        mdiState.children.forEachIndexed { idx, child ->
            val itemKey = "mdi_child_${child.id}"
            val isActive = mdiState.activeChildId == child.id
            MenuItemCheckBox(
                label = "${idx + 1} ${child.title}",
                selected = menuState.selectedItem == itemKey,
                checked = isActive,
                modifier = Modifier.menuItem(itemKey),
                onCheckChanged = {
                    if (child.isMinimized) {
                        mdiState.restore(child.id)
                    } else {
                        mdiState.activate(child.id)
                    }
                    onDismiss()
                },
            )
        }
    }
}
