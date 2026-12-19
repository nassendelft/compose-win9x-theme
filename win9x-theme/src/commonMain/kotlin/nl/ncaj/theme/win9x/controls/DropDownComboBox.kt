package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.win9xBorder
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

internal val PopupDismissReopenGuard = 150.milliseconds

/**
 * Windows 9x drop-down combo box combining a single-line [TextBox] with a drop-down popup list.
 *
 * Keeps keyboard focus on the [TextBox] while the list is open so users can continue typing,
 * supports `Alt+Up`/`Alt+Down`/`F4`/`Esc`, constrains popup height to 3–8 items with a scrollbar,
 * and renders a proper disabled state.
 */
@Composable
fun DropDownComboBox(
    value: String,
    onValueChange: (String) -> Unit,
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    maxVisibleItems: Int = DefaultDropDownMaxVisibleItems,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    cursorBrush: Brush = SolidColor(Win9xTheme.colorScheme.windowText),
    popupScrollState: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(text = value, selection = TextRange(value.length)))
    }
    if (textFieldValue.text != value) {
        textFieldValue = textFieldValue.copy(
            text = value,
            selection = TextRange(
                start = textFieldValue.selection.start.coerceIn(0, value.length),
                end = textFieldValue.selection.end.coerceIn(0, value.length),
            ),
        )
    }

    DropDownComboBoxImpl(
        value = textFieldValue,
        onValueChange = { next ->
            val changed = next.text != textFieldValue.text
            textFieldValue = next
            if (changed) onValueChange(next.text)
        },
        expanded = expanded,
        onExpandChange = onExpandChange,
        modifier = modifier,
        enabled = enabled && LocalContentEnabled.current,
        maxVisibleItems = maxVisibleItems,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        onTextLayout = onTextLayout,
        interactionSource = interactionSource,
        cursorBrush = cursorBrush,
        popupScrollState = popupScrollState,
        onPreviewTextKeyEvent = null,
        content = content,
    )
}

/**
 * Data-driven Windows 9x drop-down combo box with built-in prefix matching, `Up`/`Down`/`PageUp`/
 * `PageDown`, `Alt+Up`/`Alt+Down`/`F4`, `Enter`, `Esc` (restoring the pre-open value), and
 * auto-scrolling popup list.
 */
@Composable
fun <T> DropDownComboBox(
    value: String,
    onValueChange: (String) -> Unit,
    items: List<T>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    itemText: (T) -> String = { it.toString() },
    itemEnabled: (Int) -> Boolean = { true },
    maxVisibleItems: Int = DefaultDropDownMaxVisibleItems,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    onItemSelected: ((index: Int, item: T) -> Unit)? = null,
) {
    val labels = remember(items, itemText) { items.map(itemText) }
    var expanded by remember { mutableStateOf(false) }
    var valueBeforeOpen by remember { mutableStateOf(value) }
    var highlightedIndex by remember(items.size) {
        mutableIntStateOf(findComboBoxPrefixMatch(labels, value, itemEnabled))
    }
    val popupScrollState = rememberScrollState()
    val itemBounds = remember(items.size) { mutableStateMapOf<Int, IntRange>() }

    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(text = value, selection = TextRange(value.length)))
    }
    if (textFieldValue.text != value) {
        textFieldValue = textFieldValue.copy(
            text = value,
            selection = TextRange(
                start = textFieldValue.selection.start.coerceIn(0, value.length),
                end = textFieldValue.selection.end.coerceIn(0, value.length),
            ),
        )
    }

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

    fun selectItemIndex(index: Int, closePopup: Boolean) {
        if (index !in items.indices || !itemEnabled(index)) return
        val label = labels[index]
        highlightedIndex = index
        textFieldValue = TextFieldValue(
            text = label,
            selection = TextRange(0, label.length),
        )
        onValueChange(label)
        onItemSelected?.invoke(index, items[index])
        if (closePopup) {
            expanded = false
        }
    }

    val effectiveEnabled = enabled && LocalContentEnabled.current
    DropDownComboBoxImpl(
        value = textFieldValue,
        onValueChange = { next ->
            val changed = next.text != textFieldValue.text
            textFieldValue = next
            if (changed) {
                onValueChange(next.text)
                highlightedIndex = findComboBoxPrefixMatch(labels, next.text, itemEnabled)
            }
        },
        expanded = expanded,
        onExpandChange = { open ->
            if (open) {
                valueBeforeOpen = textFieldValue.text
                highlightedIndex = findComboBoxPrefixMatch(labels, textFieldValue.text, itemEnabled)
            }
            expanded = open
        },
        modifier = modifier,
        enabled = effectiveEnabled,
        maxVisibleItems = maxVisibleItems,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = VisualTransformation.None,
        onTextLayout = {},
        interactionSource = remember { MutableInteractionSource() },
        cursorBrush = SolidColor(Win9xTheme.colorScheme.windowText),
        popupScrollState = popupScrollState,
        onPreviewTextKeyEvent = { event ->
            if (!effectiveEnabled || event.type != KeyEventType.KeyDown) return@DropDownComboBoxImpl false
            when {
                isDropDownToggleKey(event) -> {
                    if (!expanded) {
                        valueBeforeOpen = textFieldValue.text
                        highlightedIndex = findComboBoxPrefixMatch(labels, textFieldValue.text, itemEnabled)
                        expanded = true
                    } else {
                        expanded = false
                    }
                    true
                }
                event.key == Key.Escape && expanded -> {
                    expanded = false
                    textFieldValue = TextFieldValue(
                        text = valueBeforeOpen,
                        selection = TextRange(0, valueBeforeOpen.length),
                    )
                    onValueChange(valueBeforeOpen)
                    true
                }
                (event.key == Key.Enter || event.key == Key.NumPadEnter) && expanded -> {
                    if (highlightedIndex in items.indices && itemEnabled(highlightedIndex)) {
                        selectItemIndex(highlightedIndex, closePopup = true)
                    } else {
                        expanded = false
                    }
                    true
                }
                event.key == Key.DirectionDown -> {
                    val next = nextEnabledIndexInList(items.size, highlightedIndex, delta = 1, isEnabled = itemEnabled)
                    if (next != null) selectItemIndex(next, closePopup = false)
                    true
                }
                event.key == Key.DirectionUp -> {
                    val prev = nextEnabledIndexInList(items.size, highlightedIndex, delta = -1, isEnabled = itemEnabled)
                    if (prev != null) selectItemIndex(prev, closePopup = false)
                    true
                }
                event.key == Key.PageDown -> {
                    val step = clampedDropDownVisibleItems(maxVisibleItems)
                    val raw = (highlightedIndex.coerceAtLeast(0) + step).coerceAtMost(items.lastIndex)
                    val target = if (raw in items.indices && itemEnabled(raw)) raw
                    else nextEnabledIndexInList(items.size, raw - 1, delta = 1, isEnabled = itemEnabled)
                        ?: nextEnabledIndexInList(items.size, raw + 1, delta = -1, isEnabled = itemEnabled)
                    if (target != null) selectItemIndex(target, closePopup = false)
                    true
                }
                event.key == Key.PageUp -> {
                    val step = clampedDropDownVisibleItems(maxVisibleItems)
                    val raw = (highlightedIndex.coerceAtLeast(0) - step).coerceAtLeast(0)
                    val target = if (raw in items.indices && itemEnabled(raw)) raw
                    else nextEnabledIndexInList(items.size, raw + 1, delta = -1, isEnabled = itemEnabled)
                        ?: nextEnabledIndexInList(items.size, raw - 1, delta = 1, isEnabled = itemEnabled)
                    if (target != null) selectItemIndex(target, closePopup = false)
                    true
                }
                else -> false
            }
        },
    ) {
        items.forEachIndexed { index, _ ->
            val isItemEnabled = itemEnabled(index)
            DropDownItem(
                text = labels[index],
                selected = isItemEnabled && highlightedIndex == index,
                enabled = isItemEnabled,
                onSelectionChange = { hovered ->
                    if (hovered && isItemEnabled) {
                        highlightedIndex = index
                    }
                },
                onClick = {
                    selectItemIndex(index, closePopup = true)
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
private fun DropDownComboBoxImpl(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    maxVisibleItems: Int,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    visualTransformation: VisualTransformation,
    onTextLayout: (TextLayoutResult) -> Unit,
    interactionSource: MutableInteractionSource,
    cursorBrush: Brush,
    popupScrollState: ScrollState,
    onPreviewTextKeyEvent: ((KeyEvent) -> Boolean)?,
    content: @Composable ColumnScope.() -> Unit,
) = with(LocalDensity.current) {
    val colorScheme = Win9xTheme.colorScheme
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var anchorPositionInWindow by remember { mutableStateOf(IntOffset.Zero) }
    val textFocusRequester = remember { FocusRequester() }
    val buttonInteractionSource = remember { MutableInteractionSource() }
    val isButtonPressed by buttonInteractionSource.collectIsPressedAsState()
    val borders = innerButtonBorders()
    var lastDismissMark by remember { mutableStateOf<TimeSource.Monotonic.ValueTimeMark?>(null) }

    LaunchedEffect(enabled) {
        if (!enabled && expanded) {
            onExpandChange(false)
        }
    }

    Box(modifier = modifier) {
        TextBox(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(textFocusRequester)
                .onFocusChanged { focusState ->
                    if (!focusState.hasFocus && expanded) {
                        lastDismissMark = TimeSource.Monotonic.markNow()
                        onExpandChange(false)
                    }
                }
                .onPreviewKeyEvent { event ->
                    if (!enabled || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    if (onPreviewTextKeyEvent?.invoke(event) == true) return@onPreviewKeyEvent true
                    when {
                        isDropDownToggleKey(event) -> {
                            onExpandChange(!expanded)
                            true
                        }
                        event.key == Key.Escape && expanded -> {
                            onExpandChange(false)
                            true
                        }
                        else -> false
                    }
                }
                .onGloballyPositioned { coords ->
                    containerSize = coords.size
                    anchorPositionInWindow = coords.positionInWindow().round()
                },
            enabled = enabled,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = true,
            visualTransformation = visualTransformation,
            onTextLayout = onTextLayout,
            interactionSource = interactionSource,
            cursorBrush = cursorBrush,
            trailingCommandButton = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(16.dp, 21.dp)
                        .background(colorScheme.buttonFace)
                        .win9xBorder(if (enabled && isButtonPressed) borders.pressed else borders.normal)
                        .focusProperties { canFocus = false }
                        .clickable(
                            enabled = enabled,
                            interactionSource = buttonInteractionSource,
                            indication = null,
                            onClick = {
                                textFocusRequester.requestFocus()
                                val recentlyDismissed = lastDismissMark?.let {
                                    it.elapsedNow() < PopupDismissReopenGuard
                                } ?: false
                                if (!recentlyDismissed) {
                                    onExpandChange(!expanded)
                                }
                            },
                        ),
                ) {
                    EngravedArrowDown(
                        enabled = enabled,
                        pressed = isButtonPressed,
                        contentDescription = "Open drop-down list",
                    )
                }
            },
        )
        if (expanded && enabled && containerSize.width > 0) {
            val maxPopupHeightPx = (DropDownItemEstimatedHeight * clampedDropDownVisibleItems(maxVisibleItems))
                .roundToPx()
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
                focusable = false,
                onDismissRequest = dismissPopup,
            ) {
                DropDownPopupList(
                    maxVisibleItems = maxVisibleItems,
                    scrollState = popupScrollState,
                    content = content,
                )
            }
        }
    }
}
