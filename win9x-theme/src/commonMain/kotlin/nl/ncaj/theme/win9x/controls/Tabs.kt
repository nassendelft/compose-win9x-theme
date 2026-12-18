package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.RegisterMnemonic
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.win9xPointerHoverIcon
import nl.ncaj.theme.win9x.drawFocusDash
import nl.ncaj.theme.win9x.popupBorder
import nl.ncaj.theme.win9x.win9xBorder
import kotlin.math.max
import kotlin.time.Duration.Companion.milliseconds

private val TabTooltipHoverDelay = 500.milliseconds

internal data class TabPlacement(
    val tabIndex: Int,
    val rowIndex: Int,
    val x: Int,
    val width: Int,
)

internal data class TabRowsLayout(
    val rows: List<List<TabPlacement>>,
    val totalWidth: Int,
)

/**
 * Partitions tabs into one or more horizontal rows that fit within [maxWidth], moving the row
 * containing [selectedTabIndex] to the bottom (front) row adjacent to the content pane. When
 * multiple rows are needed, tab widths within each row are expanded evenly so every row spans the
 * full available strip width.
 */
internal fun layoutTabRows(
    tabWidths: List<Int>,
    maxWidth: Int,
    selectedTabIndex: Int,
    edgeInsetPx: Int = 0,
): TabRowsLayout {
    if (tabWidths.isEmpty()) {
        return TabRowsLayout(rows = emptyList(), totalWidth = 0)
    }

    val bounded = maxWidth != Constraints.Infinity
    val innerMaxWidth = if (bounded) {
        (maxWidth - edgeInsetPx * 2).coerceAtLeast(1)
    } else {
        Int.MAX_VALUE
    }

    val rawRows = mutableListOf<MutableList<Pair<Int, Int>>>()
    var currentRow = mutableListOf<Pair<Int, Int>>()
    var currentRowWidth = 0

    for (index in tabWidths.indices) {
        val clampedWidth = if (bounded) {
            tabWidths[index].coerceIn(1, innerMaxWidth)
        } else {
            tabWidths[index].coerceAtLeast(1)
        }
        if (currentRow.isNotEmpty() && currentRowWidth + clampedWidth > innerMaxWidth) {
            rawRows += currentRow
            currentRow = mutableListOf()
            currentRowWidth = 0
        }
        currentRow += index to clampedWidth
        currentRowWidth += clampedWidth
    }
    if (currentRow.isNotEmpty()) {
        rawRows += currentRow
    }

    // Move the row containing the selected tab to the front (bottom) row.
    val selectedRowIdx = rawRows.indexOfFirst { row -> row.any { it.first == selectedTabIndex } }
    val orderedRows = if (selectedRowIdx >= 0 && selectedRowIdx != rawRows.lastIndex) {
        buildList(rawRows.size) {
            rawRows.forEachIndexed { idx, row ->
                if (idx != selectedRowIdx) add(row)
            }
            add(rawRows[selectedRowIdx])
        }
    } else {
        rawRows
    }

    val justifyRows = orderedRows.size > 1 && bounded
    var widestRow = 0
    val placedRows = orderedRows.mapIndexed { rowIndex, row ->
        val naturalSum = row.sumOf { it.second }
        val targetWidth = if (justifyRows) innerMaxWidth else naturalSum
        val extra = (targetWidth - naturalSum).coerceAtLeast(0)
        val perTabExtra = if (row.isNotEmpty()) extra / row.size else 0
        val remainder = if (row.isNotEmpty()) extra % row.size else 0

        var cursorX = edgeInsetPx
        val placements = row.mapIndexed { positionInRow, (tabIndex, naturalWidth) ->
            val adjustedWidth = naturalWidth + perTabExtra + if (positionInRow < remainder) 1 else 0
            val placement = TabPlacement(
                tabIndex = tabIndex,
                rowIndex = rowIndex,
                x = cursorX,
                width = adjustedWidth,
            )
            cursorX += adjustedWidth
            placement
        }
        widestRow = max(widestRow, cursorX + edgeInsetPx)
        placements
    }

    return TabRowsLayout(
        rows = placedRows,
        totalWidth = widestRow,
    )
}

/**
 * Finds the next enabled tab index stepping by [delta] (`+1` or `-1`), optionally wrapping around
 * the ends of the tab list. Returns `null` when no other enabled tab exists in that direction.
 */
internal fun nextEnabledTabIndex(
    tabCount: Int,
    currentIndex: Int,
    delta: Int,
    wrap: Boolean,
    isEnabled: (Int) -> Boolean,
): Int? {
    if (tabCount <= 0 || delta == 0) return null
    val step = if (delta > 0) 1 else -1
    if (wrap) {
        val base = currentIndex.coerceIn(0, tabCount - 1)
        for (offset in 1..tabCount) {
            val candidate = ((base + step * offset) % tabCount + tabCount) % tabCount
            if (isEnabled(candidate)) return candidate
        }
        return null
    }
    var candidate = currentIndex + step
    while (candidate in 0 until tabCount) {
        if (isEnabled(candidate)) return candidate
        candidate += step
    }
    return null
}

internal fun firstEnabledTabIndex(
    tabCount: Int,
    isEnabled: (Int) -> Boolean,
): Int? = (0 until tabCount).firstOrNull(isEnabled)

internal fun lastEnabledTabIndex(
    tabCount: Int,
    isEnabled: (Int) -> Boolean,
): Int? = (tabCount - 1 downTo 0).firstOrNull(isEnabled)

/**
 * Windows 9x tab control supporting multi-row tab wrapping, per-tab enabled state, access keys,
 * hover tooltips, and standard keyboard navigation (`Left`/`Right`/`Home`/`End` on the tab strip,
 * and `Ctrl+Tab`/`Ctrl+Shift+Tab`/`Ctrl+PageDown`/`Ctrl+PageUp` anywhere within the control).
 */
@Composable
fun TabHost(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    tabs: @Composable (Int) -> Unit,
    tabCount: Int,
    modifier: Modifier = Modifier,
    tabEnabled: (Int) -> Boolean = { true },
    tabMnemonic: (Int) -> Char? = { null },
    tabTooltip: (Int) -> String? = { null },
    content: @Composable BoxScope.() -> Unit,
) = with(LocalDensity.current) {
    val raisePx = 2.dp.roundToPx()
    val edgeInsetPx = 2.dp.roundToPx()
    val seamOverlapPx = Win9xTheme.singleBorderWidthPx.toInt().coerceAtLeast(1)

    val measurePolicy = remember(selectedTabIndex, raisePx, edgeInsetPx, seamOverlapPx) {
        TabMeasurePolicy(
            selectedTabIndex = selectedTabIndex,
            raisePx = raisePx,
            edgeInsetPx = edgeInsetPx,
            seamOverlapPx = seamOverlapPx,
        )
    }

    val tabStripInteractionSource = remember { MutableInteractionSource() }
    val tabStripFocusRequester = remember { FocusRequester() }
    var isTabStripFocused by remember { mutableStateOf(false) }

    fun selectIfChanged(target: Int?) {
        if (target != null && target != selectedTabIndex) {
            onTabSelected(target)
        }
    }

    Layout(
        modifier = modifier
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || tabCount <= 0) {
                    return@onPreviewKeyEvent false
                }
                if (event.isCtrlPressed) {
                    when (event.key) {
                        Key.Tab -> {
                            val delta = if (event.isShiftPressed) -1 else 1
                            selectIfChanged(
                                nextEnabledTabIndex(tabCount, selectedTabIndex, delta, wrap = true, tabEnabled)
                            )
                            true
                        }
                        Key.PageDown -> {
                            selectIfChanged(
                                nextEnabledTabIndex(tabCount, selectedTabIndex, delta = 1, wrap = true, tabEnabled)
                            )
                            true
                        }
                        Key.PageUp -> {
                            selectIfChanged(
                                nextEnabledTabIndex(tabCount, selectedTabIndex, delta = -1, wrap = true, tabEnabled)
                            )
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .focusRequester(tabStripFocusRequester)
            .onFocusChanged { isTabStripFocused = it.isFocused }
            .focusable(interactionSource = tabStripInteractionSource)
            .onKeyEvent { event ->
                if (!isTabStripFocused || event.type != KeyEventType.KeyDown || tabCount <= 0) {
                    return@onKeyEvent false
                }
                when (event.key) {
                    Key.DirectionLeft -> {
                        selectIfChanged(
                            nextEnabledTabIndex(tabCount, selectedTabIndex, delta = -1, wrap = false, tabEnabled)
                        )
                        true
                    }
                    Key.DirectionRight -> {
                        selectIfChanged(
                            nextEnabledTabIndex(tabCount, selectedTabIndex, delta = 1, wrap = false, tabEnabled)
                        )
                        true
                    }
                    Key.MoveHome -> {
                        selectIfChanged(firstEnabledTabIndex(tabCount, tabEnabled))
                        true
                    }
                    Key.MoveEnd -> {
                        selectIfChanged(lastEnabledTabIndex(tabCount, tabEnabled))
                        true
                    }
                    else -> false
                }
            }
            .defaultMinSize(minHeight = 50.dp),
        content = {
            for (i in 0 until tabCount) {
                val isSelected = i == selectedTabIndex
                val isEnabled = tabEnabled(i)
                val mnemonic = tabMnemonic(i)
                val tooltipText = tabTooltip(i)

                if (mnemonic != null) {
                    RegisterMnemonic(
                        mnemonic = mnemonic,
                        enabled = isEnabled,
                    ) {
                        onTabSelected(i)
                        tabStripFocusRequester.requestFocus()
                    }
                }

                val hoverInteractionSource = remember { MutableInteractionSource() }
                val isHovered by hoverInteractionSource.collectIsHoveredAsState()
                var showTooltip by remember(tooltipText) { mutableStateOf(false) }

                LaunchedEffect(isHovered, tooltipText) {
                    if (isHovered && tooltipText != null) {
                        delay(TabTooltipHoverDelay)
                        showTooltip = true
                    } else {
                        showTooltip = false
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .tabBorder(isSelected = isSelected, seamOverlapPx = seamOverlapPx.toFloat())
                        .hoverable(hoverInteractionSource)
                        .focusProperties { canFocus = false }
                        .semantics { selected = isSelected }
                        .clickable(
                            enabled = isEnabled,
                            role = Role.Tab,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                onTabSelected(i)
                                tabStripFocusRequester.requestFocus()
                            },
                        )
                        .padding(
                            start = 4.dp,
                            top = 3.dp,
                            end = 4.dp,
                            bottom = if (isSelected) 3.dp + Win9xTheme.singleBorderWidthDp else 3.dp,
                        )
                        .drawFocusDash(focused = isSelected && isTabStripFocused)
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                ) {
                    CompositionLocalProvider(LocalContentEnabled provides isEnabled) {
                        tabs(i)
                    }
                    if (showTooltip && tooltipText != null) {
                        Popup(
                            alignment = Alignment.BottomStart,
                            offset = IntOffset(0, 4.dp.roundToPx()),
                            properties = PopupProperties(focusable = false),
                        ) {
                            Box(
                                modifier = Modifier
                                    .win9xPointerHoverIcon(Win9xTheme.pointerScheme.arrow)
                                    .background(Win9xTheme.colorScheme.infoBackground)
                                    .popupBorder()
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = tooltipText,
                                    style = Win9xTheme.typography.default.copy(
                                        color = Win9xTheme.colorScheme.infoText,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .background(Win9xTheme.colorScheme.buttonFace)
                    .tabsContentBorder()
                    .padding(4.dp),
                content = content,
            )
        },
        measurePolicy = measurePolicy,
    )
}

private class TabMeasurePolicy(
    private val selectedTabIndex: Int,
    private val raisePx: Int,
    private val edgeInsetPx: Int,
    private val seamOverlapPx: Int,
) : MeasurePolicy {
    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ): Int {
        if (measurables.isEmpty()) return 0
        val contentMeasurable = measurables.last()
        val tabMeasurables = measurables.subList(0, measurables.size - 1)
        val widestTab = tabMeasurables.maxOfOrNull { it.minIntrinsicWidth(height) } ?: 0
        return max(widestTab + edgeInsetPx * 2, contentMeasurable.minIntrinsicWidth(height))
    }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ): Int {
        if (measurables.isEmpty()) return 0
        val contentMeasurable = measurables.last()
        val tabMeasurables = measurables.subList(0, measurables.size - 1)
        val tabsWidth = if (tabMeasurables.isEmpty()) {
            0
        } else {
            tabMeasurables.sumOf { it.maxIntrinsicWidth(height) } + edgeInsetPx * 2
        }
        return max(tabsWidth, contentMeasurable.maxIntrinsicWidth(height))
    }

    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): MeasureResult {
        val contentMeasurable = measurables.last()
        val tabMeasurables = measurables.subList(0, measurables.size - 1)

        if (tabMeasurables.isEmpty()) {
            val contentPlaceable = contentMeasurable.measure(constraints)
            return layout(contentPlaceable.width, contentPlaceable.height) {
                contentPlaceable.place(0, 0)
            }
        }

        val intrinsicWidths = tabMeasurables.map { it.maxIntrinsicWidth(constraints.maxHeight) }
        val rowHeight = tabMeasurables.maxOf { it.maxIntrinsicHeight(constraints.maxWidth) }
        val rowsLayout = layoutTabRows(
            tabWidths = intrinsicWidths,
            maxWidth = constraints.maxWidth,
            selectedTabIndex = selectedTabIndex,
            edgeInsetPx = edgeInsetPx,
        )

        val rowCount = rowsLayout.rows.size
        val topLeadPx = if (rowCount == 1) raisePx else 0
        val tabsTotalHeight = topLeadPx + rowCount * rowHeight

        val desiredWidth = max(rowsLayout.totalWidth, constraints.minWidth).let { width ->
            if (constraints.hasBoundedWidth) width.coerceAtMost(constraints.maxWidth) else width
        }

        val contentMaxHeight = if (constraints.hasBoundedHeight) {
            (constraints.maxHeight - tabsTotalHeight).coerceAtLeast(0)
        } else {
            Constraints.Infinity
        }
        val contentMinHeight = (constraints.minHeight - tabsTotalHeight)
            .coerceAtLeast(0)
            .coerceAtMost(contentMaxHeight)

        val contentConstraints = Constraints(
            minWidth = desiredWidth,
            maxWidth = desiredWidth,
            minHeight = contentMinHeight,
            maxHeight = contentMaxHeight,
        )
        val contentPlaceable = contentMeasurable.measure(contentConstraints)

        val tabPlaceables = arrayOfNulls<androidx.compose.ui.layout.Placeable>(tabMeasurables.size)

        for (row in rowsLayout.rows) {
            for (placement in row) {
                val isSelected = placement.tabIndex == selectedTabIndex
                val isBackRow = placement.rowIndex < rowCount - 1
                val measuredWidth = if (isSelected) {
                    (placement.width + edgeInsetPx * 2).coerceAtMost(desiredWidth)
                } else {
                    placement.width
                }
                val measuredHeight = when {
                    isSelected -> rowHeight + raisePx + seamOverlapPx
                    isBackRow -> rowHeight + raisePx
                    else -> rowHeight
                }
                tabPlaceables[placement.tabIndex] = tabMeasurables[placement.tabIndex].measure(
                    Constraints.fixed(measuredWidth, measuredHeight)
                )
            }
        }

        val totalHeight = (tabsTotalHeight + contentPlaceable.height).let { height ->
            if (constraints.hasBoundedHeight) height.coerceAtMost(constraints.maxHeight) else height
        }

        return layout(contentPlaceable.width, totalHeight) {
            contentPlaceable.place(x = 0, y = tabsTotalHeight, zIndex = 1f)

            for (row in rowsLayout.rows) {
                for (placement in row) {
                    val placeable = tabPlaceables[placement.tabIndex] ?: continue
                    val isSelected = placement.tabIndex == selectedTabIndex
                    val baseY = topLeadPx + placement.rowIndex * rowHeight
                    val placeX = if (isSelected) {
                        (placement.x - edgeInsetPx).coerceIn(0, (desiredWidth - placeable.width).coerceAtLeast(0))
                    } else {
                        placement.x
                    }
                    val placeY = if (isSelected) {
                        (baseY - raisePx).coerceAtLeast(0)
                    } else {
                        baseY
                    }
                    val zIndex = when {
                        isSelected -> 2f
                        placement.rowIndex == rowCount - 1 -> 0.9f
                        else -> placement.rowIndex.toFloat() / (rowCount + 1)
                    }
                    placeable.place(x = placeX, y = placeY, zIndex = zIndex)
                }
            }
        }
    }
}

private fun Modifier.tabsContentBorder() = composed {
    win9xBorder(
        outerStartTop = Win9xTheme.colorScheme.buttonHighlight,
        innerStartTop = Win9xTheme.colorScheme.buttonLight,
        innerEndBottom = Win9xTheme.colorScheme.buttonShadow,
        outerEndBottom = Win9xTheme.colorScheme.buttonDarkShadow,
        borderWidth = Win9xTheme.borderWidthPx,
    )
}

private fun Modifier.tabBorder(
    isSelected: Boolean,
    seamOverlapPx: Float,
): Modifier = composed {
    val outerStartTop = Win9xTheme.colorScheme.buttonHighlight
    val outerEndBottom = Win9xTheme.colorScheme.buttonDarkShadow
    val innerEndBottom = Win9xTheme.colorScheme.buttonShadow
    val background = Win9xTheme.colorScheme.buttonFace
    val strokeWidth = Win9xTheme.singleBorderWidthPx
    this.drawBehind {
        val halfStroke = strokeWidth / 2f
        val doubleStroke = strokeWidth * 2f
        val rightEndY = if (isSelected) {
            (size.height - seamOverlapPx).coerceAtLeast(doubleStroke)
        } else {
            size.height
        }

        // Fill tab interior
        drawPath(
            path = Path().apply {
                moveTo(strokeWidth, size.height)
                lineTo(strokeWidth, doubleStroke)
                lineTo(doubleStroke, doubleStroke)
                lineTo(doubleStroke, strokeWidth)
                lineTo(size.width - doubleStroke, strokeWidth)
                lineTo(size.width - doubleStroke, doubleStroke)
                lineTo(size.width - strokeWidth, doubleStroke)
                lineTo(size.width - strokeWidth, size.height)
                close()
            },
            color = background,
        )

        // Left highlight edge
        drawLine(
            color = outerStartTop,
            start = Offset(halfStroke, doubleStroke),
            end = Offset(halfStroke, size.height),
            strokeWidth = strokeWidth,
        )

        // Top-left chamfer pixel
        drawLine(
            color = outerStartTop,
            start = Offset(strokeWidth, strokeWidth + halfStroke),
            end = Offset(doubleStroke, strokeWidth + halfStroke),
            strokeWidth = strokeWidth,
        )

        // Top highlight edge
        drawLine(
            color = outerStartTop,
            start = Offset(doubleStroke, halfStroke),
            end = Offset(size.width - doubleStroke, halfStroke),
            strokeWidth = strokeWidth,
        )

        // Top-right chamfer pixel
        drawLine(
            color = outerEndBottom,
            start = Offset(size.width - doubleStroke, strokeWidth + halfStroke),
            end = Offset(size.width - strokeWidth, strokeWidth + halfStroke),
            strokeWidth = strokeWidth,
        )

        // Right outer shadow edge
        drawLine(
            color = outerEndBottom,
            start = Offset(size.width - halfStroke, doubleStroke),
            end = Offset(size.width - halfStroke, rightEndY),
            strokeWidth = strokeWidth,
        )

        // Right inner shadow edge
        drawLine(
            color = innerEndBottom,
            start = Offset(size.width - strokeWidth - halfStroke, doubleStroke),
            end = Offset(size.width - strokeWidth - halfStroke, rightEndY),
            strokeWidth = strokeWidth,
        )
    }
}
