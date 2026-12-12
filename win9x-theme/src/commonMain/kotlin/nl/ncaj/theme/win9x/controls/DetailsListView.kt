package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.DashedVerticalLine
import nl.ncaj.theme.win9x.LocalDefaultTextColor
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.horizontalResizePointerIcon
import nl.ncaj.theme.win9x.sunkenBorder
import nl.ncaj.theme.win9x.win9xBorder

class DetailsListViewScope internal constructor() {
    internal val heading = mutableListOf<@Composable (column: Int) -> Unit>()
    internal val rows = mutableListOf<@Composable (column: Int) -> Unit>()

    fun headingRow(content: @Composable (column: Int) -> Unit) {
        heading += content
    }

    fun itemRow(content: @Composable (column: Int) -> Unit) {
        rows += content
    }
}

private class DetailsListViewState(
    private val density: Density,
    columns: Int,
    initialColumnWidths: List<Dp>? = null,
    defaultColumnWidth: Dp = 100.dp,
) {
    private var offsetX = 0f
    private var selectedIndex = -1

    var isDragging by mutableStateOf(false)
    val columnWidths = (0 until columns)
        .map { idx -> initialColumnWidths?.getOrNull(idx) ?: defaultColumnWidth }
        .toMutableStateList()
    var dragX by mutableStateOf(0.dp)

    fun onDragStarted(index: Int) {
        selectedIndex = index
        offsetX = 0f
        dragX = with(density) { columnWidths.take(index + 1).sumOf { it.roundToPx() }.toDp() }
        isDragging = true
    }

    fun onDrag(delta: Float) = with(density) {
        offsetX += delta
        dragX = (columnWidths.take(selectedIndex + 1).sumOf { it.roundToPx() } + offsetX)
            .coerceAtLeast(0f)
            .toDp()
    }

    fun onDragStopped() = with(density) {
        if (selectedIndex in columnWidths.indices) {
            columnWidths[selectedIndex] = maxOf(16.dp, columnWidths[selectedIndex] + offsetX.toDp())
        }
        offsetX = 0f
        selectedIndex = -1
        isDragging = false
    }
}

@Composable
private fun ListHeading(
    state: DetailsListViewState,
    column: Int,
    content: @Composable (column: Int) -> Unit,
) {
    Box(modifier = Modifier.width(state.columnWidths[column]).height(IntrinsicSize.Max)) {
        content(column)
        Spacer(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .align(Alignment.TopEnd)
                .pointerHoverIcon(horizontalResizePointerIcon())
                .draggable(
                    state = rememberDraggableState(state::onDrag),
                    orientation = Orientation.Horizontal,
                    startDragImmediately = true,
                    onDragStarted = { state.onDragStarted(column) },
                    onDragStopped = { state.onDragStopped() },
                ),
        )
    }
}

@Composable
private fun ListContent(
    scope: DetailsListViewScope,
    columns: Int,
    state: DetailsListViewState,
) {
    if (columns <= 0 || scope.rows.isEmpty()) return
    Layout(
        content = {
            for (row in scope.rows) {
                for (column in 0 until columns) {
                    Box(
                        modifier = Modifier.width(state.columnWidths[column]),
                        content = { row(column) },
                    )
                }
            }
        },
        measurePolicy = { measurables, constraints ->
            val measurableRows = measurables.chunked(columns)
            if (measurableRows.isEmpty()) {
                return@Layout layout(0, 0) {}
            }
            val placeables = mutableListOf<Placeable>()
            var maxHeight = constraints.maxHeight
            for (row in measurableRows) {
                var maxWidth = constraints.maxWidth
                var height = 0
                for (column in row) {
                    val itemConstraints = constraints.copy(
                        minWidth = 0,
                        maxWidth = maxWidth.coerceAtLeast(0),
                        minHeight = 0,
                        maxHeight = maxHeight.coerceAtLeast(0),
                    )
                    val placeable = column.measure(itemConstraints)
                    height = maxOf(placeable.height, height)
                    placeables.add(placeable)
                    if (constraints.hasBoundedWidth) maxWidth -= placeable.width
                }
                if (constraints.hasBoundedHeight) maxHeight -= height
            }

            val placeableRows = placeables.chunked(columns)
            val width = minOf(constraints.maxWidth, placeableRows.first().sumOf { it.width })
            val height = minOf(constraints.maxHeight, placeableRows.sumOf { row -> row.maxOf { it.height } })
            layout(width, height) {
                var y = 0
                for (placeableRow in placeableRows) {
                    var x = 0
                    for (placeable in placeableRow) {
                        placeable.place(x, y)
                        x += placeable.width
                    }
                    y += placeableRow.maxOf { it.height }
                }
            }
        },
    )
}

@Composable
fun DetailsListView(
    columns: Int,
    modifier: Modifier = Modifier,
    initialColumnWidths: List<Dp>? = null,
    verticalScrollState: ScrollState = rememberScrollState(),
    horizontalScrollState: ScrollState = rememberScrollState(),
    onBackgroundClick: () -> Unit = {},
    content: DetailsListViewScope.() -> Unit,
) {
    val density = LocalDensity.current
    val scope = DetailsListViewScope().apply(content)
    val state = remember(density, columns) {
        DetailsListViewState(density, columns, initialColumnWidths)
    }

    ScrollableHost(
        horizontalScrollbarAdapter = rememberScrollbarAdapter(horizontalScrollState),
        verticalScrollbarAdapter = rememberScrollbarAdapter(verticalScrollState),
        modifier = modifier.sunkenBorder(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Win9xTheme.colorScheme.window)
                .focusProperties { canFocus = false }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onBackgroundClick,
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(horizontalScrollState)
                    .verticalScroll(verticalScrollState),
            ) {
                Row {
                    scope.heading.forEach { row ->
                        for (column in 0 until columns) {
                            ListHeading(state, column, row)
                        }
                    }
                }
                CompositionLocalProvider(
                    LocalDefaultTextColor provides Win9xTheme.colorScheme.windowText,
                ) {
                    ListContent(scope, columns, state)
                }
            }

            if (state.isDragging) {
                val scrolledDragX = with(density) { state.dragX - horizontalScrollState.value.toDp() }
                DashedVerticalLine(
                    modifier = Modifier
                        .fillMaxHeight()
                        .offset(x = scrolledDragX),
                )
            }
        }
    }
}

/**
 * Clickable Windows 9x details-view column header with optional leading icon and sort-direction
 * indicator.
 */
@Composable
fun ColumnHeading(
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    sortDirection: ListViewSortDirection = ListViewSortDirection.None,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    onClick: () -> Unit = {},
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val borders = defaultButtonBorders()
    Row(
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .defaultMinSize(minHeight = 15.dp)
            .focusProperties { canFocus = false }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .background(Win9xTheme.colorScheme.buttonFace)
            .then(
                if (isPressed) Modifier.win9xBorder(borders.pressed)
                else Modifier.win9xBorder(borders.normal),
            )
            .then(
                if (label.isEmpty() && sortDirection == ListViewSortDirection.None) Modifier
                else Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
            .then(if (isPressed) Modifier.offset(1.dp, 1.dp) else Modifier),
    ) {
        leadingIcon?.invoke()
        Text(
            text = label,
            style = Win9xTheme.typography.default,
            maxLines = 1,
            minLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (sortDirection != ListViewSortDirection.None) {
            Spacer(Modifier.width(4.dp))
            SortDirectionGlyph(direction = sortDirection)
        }
    }
}

@Composable
private fun SortDirectionGlyph(
    direction: ListViewSortDirection,
    modifier: Modifier = Modifier,
) {
    val glyphColor = Win9xTheme.colorScheme.buttonShadow
    Canvas(modifier = modifier.size(width = 7.dp, height = 5.dp)) {
        val path = Path().apply {
            if (direction == ListViewSortDirection.Ascending) {
                moveTo(size.width / 2f, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
            } else {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2f, size.height)
            }
            close()
        }
        drawPath(path = path, color = glyphColor)
    }
}

@Composable
fun DetailsViewListItem(
    label: String,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    selectable: Boolean = false,
    selected: Boolean = false,
    focused: Boolean = false,
    viewFocused: Boolean = true,
    editing: Boolean = false,
    onRenameCommit: ((String) -> Unit)? = null,
    onRenameCancel: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
) {
    val doubleTapTimeoutMillis = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val clickModifier = if (selectable && enabled && !editing && (onClick != null || onDoubleClick != null)) {
        Modifier.listItemPointerClick(
            doubleTapTimeoutMillis = doubleTapTimeoutMillis,
            onClick = { _, _ -> onClick?.invoke() },
            onDoubleClick = onDoubleClick,
        )
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .then(clickModifier)
            .padding(horizontal = 2.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let {
            Box(
                modifier = Modifier.sizeIn(maxWidth = 18.dp, maxHeight = 18.dp),
                content = { icon() },
            )
            Spacer(Modifier.width(4.dp))
        }
        ListViewLabelText(
            label = label,
            enabled = enabled,
            selected = selectable && selected,
            focused = selectable && focused,
            viewFocused = viewFocused,
            editing = selectable && editing,
            maxLines = 1,
            onRenameCommit = onRenameCommit,
            onRenameCancel = onRenameCancel,
        )
    }
}
