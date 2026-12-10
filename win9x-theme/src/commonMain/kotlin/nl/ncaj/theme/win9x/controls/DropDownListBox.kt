package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.focusDashIndication
import nl.ncaj.theme.win9x.onHover
import nl.ncaj.theme.win9x.selectionBackground
import nl.ncaj.theme.win9x.sunkenBorder
import nl.ncaj.theme.win9x.vector.ArrowDown
import nl.ncaj.theme.win9x.vector.Icons
import nl.ncaj.theme.win9x.win9xBorder
import kotlin.time.TimeSource

internal const val DefaultDropDownMaxVisibleItems = 8
internal val DropDownItemEstimatedHeight = 20.dp

internal fun isDropDownToggleKey(event: KeyEvent): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    return event.key == Key.F4 ||
        (event.isAltPressed && (event.key == Key.DirectionDown || event.key == Key.DirectionUp))
}

internal fun nextEnabledIndexInList(
    itemCount: Int,
    currentIndex: Int,
    delta: Int,
    isEnabled: (Int) -> Boolean,
): Int? {
    if (itemCount <= 0 || delta == 0) return null
    val direction = if (delta > 0) 1 else -1
    var candidate = if (currentIndex !in 0 until itemCount) {
        if (direction > 0) -1 else itemCount
    } else {
        currentIndex
    }
    while (true) {
        candidate += direction
        if (candidate !in 0 until itemCount) return null
        if (isEnabled(candidate)) return candidate
    }
}

internal fun clampedDropDownVisibleItems(maxVisibleItems: Int): Int =
    maxVisibleItems.coerceIn(3, 8)

@Composable
internal fun EngravedArrowDown(
    enabled: Boolean,
    pressed: Boolean,
    contentDescription: String? = null,
) {
    val colorScheme = Win9xTheme.colorScheme
    val painter = rememberVectorPainter(Icons.ArrowDown)
    val pressOffset = if (enabled && pressed) 1.dp else 0.dp
    if (enabled) {
        Image(
            painter = painter,
            contentDescription = contentDescription,
            colorFilter = ColorFilter.tint(colorScheme.buttonText),
            modifier = Modifier
                .wrapContentSize()
                .offset(x = pressOffset, y = pressOffset),
        )
    } else {
        Box(contentAlignment = Alignment.Center) {
            Image(
                painter = painter,
                contentDescription = null,
                colorFilter = ColorFilter.tint(colorScheme.buttonHighlight),
                modifier = Modifier
                    .wrapContentSize()
                    .offset { IntOffset(1.dp.roundToPx(), 1.dp.roundToPx()) },
            )
            Image(
                painter = painter,
                contentDescription = contentDescription,
                colorFilter = ColorFilter.tint(colorScheme.grayText),
                modifier = Modifier.wrapContentSize(),
            )
        }
    }
}

@Composable
internal fun DropDownPopupList(
    maxVisibleItems: Int,
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val maxHeight = DropDownItemEstimatedHeight * clampedDropDownVisibleItems(maxVisibleItems)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = maxHeight)
            .height(IntrinsicSize.Min)
            .background(Win9xTheme.colorScheme.window)
            .border(BorderStroke(1.dp, Win9xTheme.colorScheme.windowFrame))
            .padding(1.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState),
            content = content,
        )
        if (scrollState.maxValue in 1 until Int.MAX_VALUE) {
            VerticalScrollBar(
                scrollState = scrollState,
                disableArrowButtonsIfNotScrollable = true,
                modifier = Modifier.fillMaxHeight(),
            )
        }
    }
}

/**
 * Windows 9x drop-down list box with slot-based popup content.
 *
 * Focus indication is drawn on the closed value field, disabled state prevents opening and draws
 * engraved text and arrow visuals, and the popup supports scrolling for long lists.
 */
@Composable
fun DropDownListBox(
    text: String,
    expanded: Boolean,
    onExpandChange: (expanded: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    maxVisibleItems: Int = DefaultDropDownMaxVisibleItems,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    focusRequester: FocusRequester = remember { FocusRequester() },
    onClosedKeyEvent: ((KeyEvent) -> Boolean)? = null,
    onPopupKeyEvent: ((KeyEvent) -> Boolean)? = null,
    popupScrollState: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit,
) = with(LocalDensity.current) {
    val colorScheme = Win9xTheme.colorScheme
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var anchorPositionInWindow by remember { mutableStateOf(IntOffset.Zero) }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val borders = innerButtonBorders()
    val popupFocusRequester = remember { FocusRequester() }
    var lastDismissMark by remember { mutableStateOf<TimeSource.Monotonic.ValueTimeMark?>(null) }

    LaunchedEffect(enabled) {
        if (!enabled && expanded) {
            onExpandChange(false)
        }
    }

    val showFieldSelection = enabled && isFocused && !expanded

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .focusRequester(focusRequester)
                .focusable(enabled = enabled, interactionSource = interactionSource)
                .onKeyEvent { event ->
                    if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when {
                        isDropDownToggleKey(event) -> {
                            onExpandChange(!expanded)
                            true
                        }
                        event.key == Key.Escape && expanded -> {
                            onExpandChange(false)
                            true
                        }
                        event.key == Key.Spacebar && !expanded -> {
                            onExpandChange(true)
                            true
                        }
                        else -> onClosedKeyEvent?.invoke(event) ?: false
                    }
                }
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        focusRequester.requestFocus()
                        val recentlyDismissed = lastDismissMark?.let {
                            it.elapsedNow() < PopupDismissReopenGuard
                        } ?: false
                        if (!recentlyDismissed) {
                            onExpandChange(!expanded)
                        }
                    },
                )
                .onGloballyPositioned { coords ->
                    containerSize = coords.size
                    anchorPositionInWindow = coords.positionInWindow().round()
                }
                .background(if (enabled) colorScheme.window else colorScheme.buttonFace)
                .sunkenBorder(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .weight(1f)
                    .padding(1.dp)
                    .background(if (showFieldSelection) colorScheme.selection else Color.Transparent)
                    .then(
                        if (showFieldSelection) {
                            Modifier.focusDashIndication(
                                interactionSource = interactionSource,
                                onSelection = true,
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 5.dp, vertical = 3.dp),
            ) {
                Text(
                    text = text,
                    enabled = enabled,
                    selected = showFieldSelection,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .width(16.dp)
                    .fillMaxHeight()
                    .background(colorScheme.buttonFace)
                    .win9xBorder(if (enabled && isPressed) borders.pressed else borders.normal),
                contentAlignment = Alignment.Center,
            ) {
                EngravedArrowDown(
                    enabled = enabled,
                    pressed = isPressed,
                    contentDescription = "Open drop-down list",
                )
            }
        }
        if (expanded && enabled && containerSize.width > 0) {
            val maxPopupHeightPx = (DropDownItemEstimatedHeight * clampedDropDownVisibleItems(maxVisibleItems))
                .roundToPx()
            val handlePopupKey: (KeyEvent) -> Boolean = { event ->
                if (event.type != KeyEventType.KeyDown) {
                    false
                } else if (onPopupKeyEvent?.invoke(event) == true) {
                    true
                } else if (event.key == Key.Escape || isDropDownToggleKey(event)) {
                    onExpandChange(false)
                    focusRequester.requestFocus()
                    true
                } else {
                    false
                }
            }
            val dismissPopup: () -> Unit = {
                lastDismissMark = TimeSource.Monotonic.markNow()
                onExpandChange(false)
            }
            DismissOnAnchorMoveEffect(
                anchorPositionInWindow = anchorPositionInWindow,
                onDismissRequest = dismissPopup,
            )
            DropDownPopup(
                anchorPositionInWindow = anchorPositionInWindow,
                anchorWidthPx = containerSize.width,
                anchorHeightPx = containerSize.height,
                maxPopupHeightPx = maxPopupHeightPx,
                focusable = true,
                onDismissRequest = dismissPopup,
                onPreviewKeyEvent = handlePopupKey,
            ) {
                if (onPopupKeyEvent != null) {
                    LaunchedEffect(popupFocusRequester) {
                        popupFocusRequester.requestFocus()
                    }
                }
                DropDownPopupList(
                    maxVisibleItems = maxVisibleItems,
                    scrollState = popupScrollState,
                    modifier = Modifier
                        .focusRequester(popupFocusRequester)
                        .focusable()
                        .onPreviewKeyEvent(handlePopupKey),
                    content = content,
                )
            }
        }
    }
}

/**
 * Data-driven Windows 9x drop-down list box with built-in keyboard navigation (`Up`/`Down`/`Home`/
 * `End`/`PageUp`/`PageDown`, `Alt+Up`/`Alt+Down`/`F4`, `Enter`, `Esc`, and timed type-ahead search)
 * and automatic scrolling for lists exceeding [maxVisibleItems].
 */
@Composable
fun <T> DropDownListBox(
    items: List<T>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    itemText: (T) -> String = { it.toString() },
    itemEnabled: (Int) -> Boolean = { true },
    maxVisibleItems: Int = DefaultDropDownMaxVisibleItems,
    placeholder: String = "",
) {
    var expanded by remember { mutableStateOf(false) }
    var highlightedIndex by remember(selectedIndex, items.size) { mutableIntStateOf(selectedIndex) }
    val fieldFocusRequester = remember { FocusRequester() }
    val popupScrollState = rememberScrollState()
    val itemBounds = remember(items.size) { mutableStateMapOf<Int, IntRange>() }
    val typeAhead = remember(items.size) { TypeAheadMatcher() }
    val clockStart = remember { TimeSource.Monotonic.markNow() }

    val displayText = if (selectedIndex in items.indices) itemText(items[selectedIndex]) else placeholder

    LaunchedEffect(expanded, highlightedIndex) {
        if (!expanded) return@LaunchedEffect
        val bounds = itemBounds[highlightedIndex] ?: return@LaunchedEffect
        val target = calculateScrollTargetToReveal(
            currentScroll = popupScrollState.value,
            viewportSize = popupScrollState.viewportSize,
            itemTop = bounds.first,
            itemBottom = bounds.last,
        )
        if (target != popupScrollState.value) {
            popupScrollState.scrollTo(target)
        }
    }

    fun navigateIndex(current: Int, key: Key): Int? = when (key) {
        Key.DirectionDown -> nextEnabledIndexInList(items.size, current, delta = 1, isEnabled = itemEnabled)
        Key.DirectionUp -> nextEnabledIndexInList(items.size, current, delta = -1, isEnabled = itemEnabled)
        Key.MoveHome -> (items.indices).firstOrNull(itemEnabled)
        Key.MoveEnd -> (items.indices.reversed()).firstOrNull(itemEnabled)
        Key.PageDown -> {
            val step = clampedDropDownVisibleItems(maxVisibleItems)
            val raw = (current.coerceAtLeast(0) + step).coerceAtMost(items.lastIndex)
            if (raw in items.indices && itemEnabled(raw)) raw
            else nextEnabledIndexInList(items.size, raw - 1, delta = 1, isEnabled = itemEnabled)
                ?: nextEnabledIndexInList(items.size, raw + 1, delta = -1, isEnabled = itemEnabled)
        }
        Key.PageUp -> {
            val step = clampedDropDownVisibleItems(maxVisibleItems)
            val raw = (current.coerceAtLeast(0) - step).coerceAtLeast(0)
            if (raw in items.indices && itemEnabled(raw)) raw
            else nextEnabledIndexInList(items.size, raw + 1, delta = -1, isEnabled = itemEnabled)
                ?: nextEnabledIndexInList(items.size, raw - 1, delta = 1, isEnabled = itemEnabled)
        }
        else -> null
    }

    fun handleTypeAhead(event: KeyEvent, current: Int): Int? {
        val ch = keyEventToTypeAheadChar(event) ?: return null
        return typeAhead.onCharacter(
            typedChar = ch,
            nowMillis = clockStart.elapsedNow().inWholeMilliseconds,
            itemCount = items.size,
            currentIndex = current,
            itemLabel = { idx -> itemText(items[idx]) },
            isEnabled = itemEnabled,
        )
    }

    DropDownListBox(
        text = displayText,
        expanded = expanded,
        onExpandChange = { open ->
            if (open) {
                highlightedIndex = selectedIndex.takeIf { it in items.indices }
                    ?: (items.indices).firstOrNull(itemEnabled)
                    ?: -1
            }
            expanded = open
        },
        modifier = modifier,
        enabled = enabled,
        maxVisibleItems = maxVisibleItems,
        focusRequester = fieldFocusRequester,
        popupScrollState = popupScrollState,
        onClosedKeyEvent = { event ->
            val navTarget = navigateIndex(selectedIndex, event.key)
            if (navTarget != null) {
                typeAhead.reset()
                onItemSelected(navTarget)
                true
            } else {
                val match = handleTypeAhead(event, selectedIndex)
                if (match != null) {
                    onItemSelected(match)
                    true
                } else {
                    false
                }
            }
        },
        onPopupKeyEvent = { event ->
            when {
                event.key == Key.Escape -> {
                    expanded = false
                    fieldFocusRequester.requestFocus()
                    true
                }
                event.key == Key.Enter || event.key == Key.NumPadEnter || isDropDownToggleKey(event) -> {
                    if (highlightedIndex in items.indices && itemEnabled(highlightedIndex)) {
                        onItemSelected(highlightedIndex)
                    }
                    expanded = false
                    fieldFocusRequester.requestFocus()
                    true
                }
                else -> {
                    val navTarget = navigateIndex(highlightedIndex, event.key)
                    if (navTarget != null) {
                        typeAhead.reset()
                        highlightedIndex = navTarget
                        true
                    } else {
                        val match = handleTypeAhead(event, highlightedIndex)
                        if (match != null) {
                            highlightedIndex = match
                            true
                        } else {
                            false
                        }
                    }
                }
            }
        },
    ) {
        items.forEachIndexed { index, item ->
            val isItemEnabled = itemEnabled(index)
            DropDownItem(
                text = itemText(item),
                selected = isItemEnabled && highlightedIndex == index,
                enabled = isItemEnabled,
                onSelectionChange = { hovered ->
                    if (hovered && isItemEnabled) {
                        highlightedIndex = index
                    }
                },
                onClick = {
                    if (isItemEnabled) {
                        onItemSelected(index)
                        expanded = false
                        fieldFocusRequester.requestFocus()
                    }
                },
                modifier = Modifier.onGloballyPositioned { coords ->
                    val top = coords.positionInParent().y.toInt()
                    itemBounds[index] = top..(top + coords.size.height)
                },
            )
        }
    }
}

@Composable
fun DropDownItem(
    text: String,
    selected: Boolean,
    onSelectionChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    Text(
        text = text,
        enabled = enabled,
        selected = selected,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clickable(
                enabled = enabled,
                onClick = onClick,
                interactionSource = interactionSource,
                indication = null,
            )
            .fillMaxWidth()
            .selectionBackground(selected)
            .onHover(enabled, onSelectionChange)
            .padding(horizontal = 6.dp, vertical = 3.dp),
    )
}
