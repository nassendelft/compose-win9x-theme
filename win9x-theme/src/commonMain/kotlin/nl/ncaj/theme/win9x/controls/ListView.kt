package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowColumn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.win9xPointerHoverIcon
import nl.ncaj.theme.win9x.drawDashFocus
import nl.ncaj.theme.win9x.resolveFocusDashColor
import nl.ncaj.theme.win9x.sunkenBorder
import nl.ncaj.theme.win9x.win9xContextMenu
import kotlin.math.max
import kotlin.math.min
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** Presentation mode for [ListView]. */
enum class ListViewMode {
    LargeIcon,
    SmallIcon,
    List,
    Details,
}

/** Selection model for [ListView] and [DetailsListView]. */
enum class ListViewSelectionMode {
    Single,
    Extended,
}

/** Sort direction indicator for [ColumnHeading] and [ListViewColumn]. */
enum class ListViewSortDirection {
    None,
    Ascending,
    Descending,
}

/** Column descriptor for [ListView] when rendered in [ListViewMode.Details]. */
data class ListViewColumn<T>(
    val title: String,
    val initialWidth: Dp = 100.dp,
    val sortDirection: ListViewSortDirection = ListViewSortDirection.None,
    val onHeaderClick: (() -> Unit)? = null,
    val cellText: (T) -> String,
)

/**
 * Hoisted selection, focus, and inline-rename state for [ListView] and [DetailsListView].
 *
 * Selection persists independently of Compose focus so selected items remain visibly highlighted
 * when focus moves to another control.
 */
@Stable
class ListViewState(
    val selectionMode: ListViewSelectionMode = ListViewSelectionMode.Extended,
    initialSelectedIndices: Set<Int> = emptySet(),
    initialFocusedIndex: Int = initialSelectedIndices.firstOrNull() ?: -1,
) {
    var selectedIndices: Set<Int> by mutableStateOf(
        if (selectionMode == ListViewSelectionMode.Single) {
            initialSelectedIndices.firstOrNull()?.let { setOf(it) } ?: emptySet()
        } else {
            initialSelectedIndices
        },
    )
        private set

    var focusedIndex: Int by mutableIntStateOf(initialFocusedIndex)
        private set

    var anchorIndex: Int by mutableIntStateOf(initialFocusedIndex)
        private set

    var editingIndex: Int? by mutableStateOf(null)
        private set

    fun isSelected(index: Int): Boolean = index in selectedIndices

    fun selectSingle(index: Int) {
        if (index < 0) {
            clearSelection()
            return
        }
        editingIndex = null
        selectedIndices = setOf(index)
        focusedIndex = index
        anchorIndex = index
    }

    fun toggleSelection(index: Int) {
        if (index < 0) return
        editingIndex = null
        if (selectionMode == ListViewSelectionMode.Single) {
            selectSingle(index)
            return
        }
        selectedIndices = if (index in selectedIndices) {
            selectedIndices - index
        } else {
            selectedIndices + index
        }
        focusedIndex = index
        anchorIndex = index
    }

    fun selectRangeTo(
        index: Int,
        isEnabled: (Int) -> Boolean = { true },
    ) {
        if (index < 0) return
        editingIndex = null
        if (selectionMode == ListViewSelectionMode.Single) {
            if (isEnabled(index)) selectSingle(index)
            return
        }
        val anchor = if (anchorIndex >= 0) anchorIndex else index
        val start = min(anchor, index)
        val end = max(anchor, index)
        selectedIndices = (start..end).filter(isEnabled).toSet()
        focusedIndex = index
        if (anchorIndex < 0) anchorIndex = anchor
    }

    fun selectIndices(
        indices: Set<Int>,
        focusIndex: Int = indices.lastOrNull() ?: focusedIndex,
    ) {
        editingIndex = null
        selectedIndices = if (selectionMode == ListViewSelectionMode.Single) {
            indices.firstOrNull()?.let { setOf(it) } ?: emptySet()
        } else {
            indices
        }
        if (focusIndex >= 0) {
            focusedIndex = focusIndex
            anchorIndex = focusIndex
        }
    }

    fun clearSelection() {
        editingIndex = null
        selectedIndices = emptySet()
    }

    internal fun ensureFocusedIndex(index: Int) {
        if (index < 0) return
        focusedIndex = index
        if (anchorIndex < 0) {
            anchorIndex = index
        }
    }

    fun selectAll(
        itemCount: Int,
        isEnabled: (Int) -> Boolean = { true },
    ) {
        if (itemCount <= 0) return
        editingIndex = null
        if (selectionMode == ListViewSelectionMode.Single) return
        val enabledIndices = (0 until itemCount).filter(isEnabled).toSet()
        selectedIndices = enabledIndices
        if (focusedIndex !in enabledIndices) {
            focusedIndex = enabledIndices.firstOrNull() ?: -1
        }
        if (anchorIndex !in enabledIndices) {
            anchorIndex = focusedIndex
        }
    }

    fun moveFocus(
        targetIndex: Int,
        extendRange: Boolean = false,
        keepExisting: Boolean = false,
        isEnabled: (Int) -> Boolean = { true },
    ) {
        if (targetIndex < 0 || !isEnabled(targetIndex)) return
        editingIndex = null
        when {
            extendRange && selectionMode == ListViewSelectionMode.Extended -> {
                selectRangeTo(targetIndex, isEnabled)
            }

            keepExisting && selectionMode == ListViewSelectionMode.Extended -> {
                focusedIndex = targetIndex
            }

            else -> {
                selectSingle(targetIndex)
            }
        }
    }

    fun startRename(index: Int) {
        if (index >= 0) {
            editingIndex = index
            focusedIndex = index
        }
    }

    fun stopRename() {
        editingIndex = null
    }
}

@Composable
fun rememberListViewState(
    selectionMode: ListViewSelectionMode = ListViewSelectionMode.Extended,
    initialSelectedIndices: Set<Int> = emptySet(),
    initialFocusedIndex: Int = initialSelectedIndices.firstOrNull() ?: -1,
): ListViewState = remember(selectionMode) {
    ListViewState(
        selectionMode = selectionMode,
        initialSelectedIndices = initialSelectedIndices,
        initialFocusedIndex = initialFocusedIndex,
    )
}

internal fun normalizeMarqueeRect(start: Offset, end: Offset): Rect = Rect(
    left = min(start.x, end.x),
    top = min(start.y, end.y),
    right = max(start.x, end.x),
    bottom = max(start.y, end.y),
)

internal fun computeMarqueeSelectedIndices(
    itemBounds: Map<Int, Rect>,
    marquee: Rect,
    isEnabled: (Int) -> Boolean = { true },
): Set<Int> = itemBounds.entries
    .filter { (index, rect) -> isEnabled(index) && rect.overlaps(marquee) }
    .mapTo(linkedSetOf()) { it.key }

internal fun resolveListViewNavigationIndex(
    currentIndex: Int,
    itemCount: Int,
    key: Key,
    pageStep: Int,
    isHorizontalList: Boolean,
    isEnabled: (Int) -> Boolean,
): Int? {
    if (itemCount <= 0) return null

    fun stepFrom(start: Int, delta: Int): Int? {
        var idx = start
        while (true) {
            idx += delta
            if (idx !in 0 until itemCount) return null
            if (isEnabled(idx)) return idx
        }
    }

    fun nearestEnabledAt(raw: Int, fallbackDelta: Int): Int? {
        val clamped = raw.coerceIn(0, itemCount - 1)
        if (isEnabled(clamped)) return clamped
        return stepFrom(clamped, fallbackDelta) ?: stepFrom(clamped, -fallbackDelta)
    }

    val forwardDelta = when (key) {
        Key.DirectionDown -> 1
        Key.DirectionUp -> -1
        Key.DirectionRight -> if (isHorizontalList) pageStep.coerceAtLeast(1) else 1
        Key.DirectionLeft -> if (isHorizontalList) -pageStep.coerceAtLeast(1) else -1
        Key.PageDown -> pageStep.coerceAtLeast(1)
        Key.PageUp -> -pageStep.coerceAtLeast(1)
        Key.MoveHome -> return (0 until itemCount).firstOrNull(isEnabled)
        Key.MoveEnd -> return (itemCount - 1 downTo 0).firstOrNull(isEnabled)
        else -> return null
    }

    return if (currentIndex !in 0 until itemCount) {
        if (forwardDelta > 0) (0 until itemCount).firstOrNull(isEnabled)
        else (itemCount - 1 downTo 0).firstOrNull(isEnabled)
    } else if (key == Key.PageDown || key == Key.PageUp || (isHorizontalList && (key == Key.DirectionRight || key == Key.DirectionLeft))) {
        nearestEnabledAt(currentIndex + forwardDelta, if (forwardDelta > 0) 1 else -1)
    } else {
        stepFrom(currentIndex, forwardDelta)
    }
}

@Composable
internal fun ListViewLabelText(
    label: String,
    enabled: Boolean,
    selected: Boolean,
    focused: Boolean,
    viewFocused: Boolean,
    editing: Boolean,
    maxLines: Int,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
    onRenameCommit: ((String) -> Unit)? = null,
    onRenameCancel: (() -> Unit)? = null,
) {
    val colorScheme = Win9xTheme.colorScheme
    if (editing && enabled && onRenameCommit != null) {
        var editValue by remember(label) {
            mutableStateOf(TextFieldValue(text = label, selection = TextRange(0, label.length)))
        }
        val editFocusRequester = remember { FocusRequester() }
        var hadFocus by remember { mutableStateOf(false) }

        LaunchedEffect(editFocusRequester) {
            editFocusRequester.requestFocus()
        }

        BasicTextField(
            value = editValue,
            onValueChange = { editValue = it },
            singleLine = true,
            textStyle = Win9xTheme.typography.default.copy(color = colorScheme.windowText),
            cursorBrush = SolidColor(colorScheme.windowText),
            modifier = modifier
                .background(colorScheme.window)
                .border(1.dp, colorScheme.windowFrame)
                .padding(horizontal = 2.dp, vertical = 1.dp)
                .focusRequester(editFocusRequester)
                .onFocusChanged { focusState ->
                    if (focusState.isFocused) {
                        hadFocus = true
                    } else if (hadFocus) {
                        onRenameCommit(editValue.text)
                    }
                }
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.Enter, Key.NumPadEnter -> {
                            onRenameCommit(editValue.text)
                            true
                        }

                        Key.Escape -> {
                            onRenameCancel?.invoke()
                            true
                        }

                        else -> false
                    }
                },
            decorationBox = { innerTextField ->
                Box(modifier = Modifier.win9xPointerHoverIcon(Win9xTheme.pointerScheme.text)) {
                    innerTextField()
                }
            },
        )
        return
    }

    val labelBackground = when {
        !enabled || !selected -> Color.Transparent
        viewFocused -> colorScheme.highlight
        else -> colorScheme.buttonFace
    }
    val useSelectedTextColor = enabled && selected && viewFocused
    val defaultTextColor = if (enabled && selected && !viewFocused) {
        colorScheme.buttonText
    } else {
        colorScheme.windowText
    }
    val dashColor = resolveFocusDashColor(
        color = Color.Unspecified,
        onSelection = selected && viewFocused,
        colorScheme = colorScheme,
    )

    Text(
        text = label,
        enabled = enabled,
        selected = useSelectedTextColor,
        style = resolveTextStyle(
            typography = Win9xTheme.typography,
            enabled = enabled,
            selected = useSelectedTextColor,
            defaultTextColor = defaultTextColor,
        ).copy(
            textAlign = textAlign,
        ),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .background(labelBackground)
            .then(
                if (enabled && viewFocused && focused) {
                    Modifier.drawWithContent {
                        drawContent()
                        drawDashFocus(color = dashColor)
                    }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 2.dp, vertical = 2.dp),
    )
}

@Composable
fun LargeIconListItem(
    label: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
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
    val clickModifier = if (enabled && !editing && (onClick != null || onDoubleClick != null)) {
        Modifier.listItemPointerClick(
            doubleTapTimeoutMillis = doubleTapTimeoutMillis,
            onClick = { _, _ -> onClick?.invoke() },
            onDoubleClick = onDoubleClick,
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .size(80.dp)
            .then(clickModifier),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.sizeIn(maxWidth = 36.dp, maxHeight = 36.dp),
            content = { icon() },
        )
        Spacer(Modifier.height(4.dp))
        ListViewLabelText(
            label = label,
            enabled = enabled,
            selected = selected,
            focused = focused,
            viewFocused = viewFocused,
            editing = editing,
            maxLines = 2,
            textAlign = TextAlign.Center,
            onRenameCommit = onRenameCommit,
            onRenameCancel = onRenameCancel,
        )
    }
}

@Composable
fun SmallIconListItem(
    label: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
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
    val clickModifier = if (enabled && !editing && (onClick != null || onDoubleClick != null)) {
        Modifier.listItemPointerClick(
            doubleTapTimeoutMillis = doubleTapTimeoutMillis,
            onClick = { _, _ -> onClick?.invoke() },
            onDoubleClick = onDoubleClick,
        )
    } else {
        Modifier
    }

    Box(modifier = modifier.defaultMinSize(minWidth = 100.dp)) {
        Row(
            modifier = clickModifier.padding(horizontal = 2.dp, vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.sizeIn(maxWidth = 18.dp, maxHeight = 18.dp)) {
                icon()
            }
            Spacer(Modifier.width(4.dp))
            ListViewLabelText(
                label = label,
                enabled = enabled,
                selected = selected,
                focused = focused,
                viewFocused = viewFocused,
                editing = editing,
                maxLines = 1,
                onRenameCommit = onRenameCommit,
                onRenameCancel = onRenameCancel,
            )
        }
    }
}

internal fun Modifier.listItemPointerClick(
    doubleTapTimeoutMillis: Long,
    onClick: (shift: Boolean, ctrl: Boolean) -> Unit,
    onDoubleClick: (() -> Unit)? = null,
): Modifier = pointerInput(doubleTapTimeoutMillis, onClick, onDoubleClick) {
    var lastPressMark: TimeMark? = null
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            if (event.type != PointerEventType.Press) continue
            if (!event.buttons.isPrimaryPressed) continue
            val change = event.changes.firstOrNull { it.pressed && !it.isConsumed } ?: continue
            change.consume()

            onClick(
                event.keyboardModifiers.isShiftPressed,
                event.keyboardModifiers.isCtrlPressed,
            )
            val now = TimeSource.Monotonic.markNow()
            val previous = lastPressMark
            if (onDoubleClick != null &&
                previous != null &&
                previous.elapsedNow().inWholeMilliseconds <= doubleTapTimeoutMillis
            ) {
                lastPressMark = null
                onDoubleClick()
            } else {
                lastPressMark = now
            }
        }
    }
}

private enum class ListViewMenuTarget {
    None,
    Item,
    Whitespace,
}

/**
 * Unified Windows 9x list view supporting [ListViewMode.LargeIcon], [ListViewMode.SmallIcon],
 * [ListViewMode.List], and [ListViewMode.Details] modes with persistent selection decoupled from
 * focus, `Shift`/`Ctrl`/rubber-band marquee selection, arrow and type-ahead keyboard navigation,
 * optional inline rename (`F2`), and right-click item/whitespace context menus.
 */
@Composable
fun <T> ListView(
    items: List<T>,
    mode: ListViewMode,
    itemLabel: (T) -> String,
    itemIcon: @Composable (item: T, selected: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    state: ListViewState = rememberListViewState(),
    columns: List<ListViewColumn<T>> = emptyList(),
    itemEnabled: (Int) -> Boolean = { true },
    onItemActivate: ((index: Int, item: T) -> Unit)? = null,
    onItemRename: ((index: Int, newName: String) -> Unit)? = null,
    itemContextMenu: (@Composable MenuScope.(MenuState, Set<Int>, dismiss: () -> Unit) -> Unit)? = null,
    whitespaceContextMenu: (@Composable MenuScope.(MenuState, dismiss: () -> Unit) -> Unit)? = null,
) {
    val viewEnabled = LocalContentEnabled.current
    val effectiveItemEnabled: (Int) -> Boolean = { index -> viewEnabled && itemEnabled(index) }
    val focusRequester = remember { FocusRequester() }
    var isViewFocused by remember { mutableStateOf(false) }
    val typeAhead = remember(items.size) { TypeAheadMatcher() }
    val clockStart = remember { TimeSource.Monotonic.markNow() }
    val doubleTapTimeoutMillis = LocalViewConfiguration.current.doubleTapTimeoutMillis

    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()

    var viewportCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val itemBounds = remember(mode, items.size) { mutableStateMapOf<Int, Rect>() }

    var marqueeStart by remember { mutableStateOf<Offset?>(null) }
    var marqueeEnd by remember { mutableStateOf<Offset?>(null) }
    var marqueeBaseSelection by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var marqueeCtrlHeld by remember { mutableStateOf(false) }

    var menuTarget by remember { mutableStateOf(ListViewMenuTarget.None) }
    var menuOffset by remember { mutableStateOf(IntOffset.Zero) }

    fun handleItemSelect(index: Int, shift: Boolean, ctrl: Boolean) {
        if (!viewEnabled) return
        focusRequester.requestFocus()
        if (!effectiveItemEnabled(index)) return
        when {
            shift -> state.selectRangeTo(index, effectiveItemEnabled)
            ctrl -> state.toggleSelection(index)
            else -> state.selectSingle(index)
        }
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        if (!viewEnabled) return false
        if (event.type != KeyEventType.KeyDown) return false
        if (state.editingIndex != null) return false

        if (event.isCtrlPressed && event.key == Key.A) {
            state.selectAll(items.size, effectiveItemEnabled)
            return true
        }
        if (event.key == Key.F2 && onItemRename != null && state.focusedIndex in items.indices && effectiveItemEnabled(state.focusedIndex)) {
            state.startRename(state.focusedIndex)
            return true
        }
        if (event.key == Key.Spacebar && state.focusedIndex in items.indices && effectiveItemEnabled(state.focusedIndex)) {
            if (state.selectionMode == ListViewSelectionMode.Extended) {
                state.toggleSelection(state.focusedIndex)
            } else {
                state.selectSingle(state.focusedIndex)
            }
            return true
        }
        if (event.key == Key.Enter || event.key == Key.NumPadEnter) {
            val target = state.focusedIndex.takeIf { it in items.indices && effectiveItemEnabled(it) }
                ?: state.selectedIndices.firstOrNull { it in items.indices && effectiveItemEnabled(it) }
            if (target != null) {
                onItemActivate?.invoke(target, items[target])
                return true
            }
        }

        val pageStep = when (mode) {
            ListViewMode.LargeIcon -> 4
            ListViewMode.SmallIcon -> 6
            ListViewMode.List -> 5
            ListViewMode.Details -> 8
        }
        val navTarget = resolveListViewNavigationIndex(
            currentIndex = state.focusedIndex,
            itemCount = items.size,
            key = event.key,
            pageStep = pageStep,
            isHorizontalList = mode == ListViewMode.List,
            isEnabled = effectiveItemEnabled,
        )
        if (navTarget != null) {
            typeAhead.reset()
            state.moveFocus(
                targetIndex = navTarget,
                extendRange = event.isShiftPressed,
                keepExisting = event.isCtrlPressed,
                isEnabled = effectiveItemEnabled,
            )
            return true
        }

        val ch = keyEventToTypeAheadChar(event) ?: return false
        val matched = typeAhead.onCharacter(
            typedChar = ch,
            nowMillis = clockStart.elapsedNow().inWholeMilliseconds,
            itemCount = items.size,
            currentIndex = state.focusedIndex,
            itemLabel = { itemLabel(items[it]) },
            isEnabled = effectiveItemEnabled,
        ) ?: return false
        state.selectSingle(matched)
        return true
    }

    fun itemBoundsModifier(index: Int): Modifier = Modifier.onGloballyPositioned { coords ->
        val vp = viewportCoords ?: return@onGloballyPositioned
        if (!vp.isAttached || !coords.isAttached) return@onGloballyPositioned
        val vpOrigin = vp.positionInWindow()
        val box = coords.boundsInWindow()
        itemBounds[index] = Rect(
            left = box.left - vpOrigin.x,
            top = box.top - vpOrigin.y,
            right = box.right - vpOrigin.x,
            bottom = box.bottom - vpOrigin.y,
        )
    }

    fun itemRightClickModifier(index: Int): Modifier = if (itemContextMenu != null) {
        Modifier.win9xContextMenu(
            enabled = effectiveItemEnabled(index),
            onSecondaryPress = {
                focusRequester.requestFocus()
                if (!state.isSelected(index)) {
                    state.selectSingle(index)
                }
            },
            onOpenContextMenu = { localOffset ->
                val itemRect = itemBounds[index]
                val adjusted = if (itemRect != null) {
                    IntOffset(
                        x = itemRect.left.toInt() + localOffset.x,
                        y = itemRect.top.toInt() + localOffset.y,
                    )
                } else {
                    localOffset
                }
                menuOffset = adjusted
                menuTarget = ListViewMenuTarget.Item
            },
        )
    } else {
        Modifier
    }

    val marqueeModifier = Modifier
        .pointerInput(viewEnabled, state.selectionMode, items.size, mode) {
            if (!viewEnabled || state.selectionMode != ListViewSelectionMode.Extended) return@pointerInput
            detectDragGestures(
                onDragStart = { startOffset ->
                    focusRequester.requestFocus()
                    marqueeStart = startOffset
                    marqueeEnd = startOffset
                    marqueeBaseSelection = if (marqueeCtrlHeld) state.selectedIndices else emptySet()
                },
                onDrag = { change, _ ->
                    val start = marqueeStart ?: return@detectDragGestures
                    change.consume()
                    marqueeEnd = change.position
                    val rect = normalizeMarqueeRect(start, change.position)
                    val hit = computeMarqueeSelectedIndices(itemBounds, rect, effectiveItemEnabled)
                    val combined = if (marqueeCtrlHeld) marqueeBaseSelection + hit else hit
                    state.selectIndices(combined, focusIndex = hit.lastOrNull() ?: state.focusedIndex)
                },
                onDragEnd = {
                    marqueeStart = null
                    marqueeEnd = null
                },
                onDragCancel = {
                    marqueeStart = null
                    marqueeEnd = null
                },
            )
        }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    marqueeCtrlHeld = event.keyboardModifiers.isCtrlPressed
                }
            }
        }

    val containerInteractionModifier = Modifier
        .focusRequester(focusRequester)
        .onFocusChanged { focusState ->
            isViewFocused = focusState.hasFocus
            if (focusState.isFocused && state.focusedIndex !in items.indices) {
                items.indices.firstOrNull(effectiveItemEnabled)?.let { first ->
                    state.ensureFocusedIndex(first)
                }
            }
        }
        .focusable(enabled = viewEnabled)
        .onKeyEvent(::handleKeyEvent)
        .onGloballyPositioned { viewportCoords = it }
        .then(
            if (whitespaceContextMenu != null || itemContextMenu != null) {
                Modifier.win9xContextMenu(
                    enabled = viewEnabled,
                    onSecondaryPress = { focusRequester.requestFocus() },
                    onOpenContextMenu = { offset ->
                        menuOffset = offset
                        menuTarget = if (state.selectedIndices.isNotEmpty() && itemContextMenu != null && offset == IntOffset.Zero) {
                            ListViewMenuTarget.Item
                        } else if (whitespaceContextMenu != null) {
                            ListViewMenuTarget.Whitespace
                        } else {
                            ListViewMenuTarget.None
                        }
                    },
                )
            } else {
                Modifier
            },
        )

    @Composable
    fun ContextMenuOverlay() {
        when (menuTarget) {
            ListViewMenuTarget.Item -> {
                val provider = itemContextMenu ?: return
                PopupMenu(
                    offset = menuOffset,
                    onDismissRequested = { menuTarget = ListViewMenuTarget.None },
                    menu = { menuState ->
                        provider(menuState, state.selectedIndices) {
                            menuTarget = ListViewMenuTarget.None
                        }
                    },
                )
            }

            ListViewMenuTarget.Whitespace -> {
                val provider = whitespaceContextMenu ?: return
                PopupMenu(
                    offset = menuOffset,
                    onDismissRequested = { menuTarget = ListViewMenuTarget.None },
                    menu = { menuState ->
                        provider(menuState) {
                            menuTarget = ListViewMenuTarget.None
                        }
                    },
                )
            }

            ListViewMenuTarget.None -> Unit
        }
    }

    @Composable
    fun MarqueeOverlay() {
        val start = marqueeStart
        val end = marqueeEnd
        if (start != null && end != null) {
            val rect = normalizeMarqueeRect(start, end)
            val borderColor = Win9xTheme.colorScheme.windowFrame
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    color = borderColor,
                    topLeft = rect.topLeft,
                    size = Size(rect.width, rect.height),
                    style = Stroke(
                        width = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 2f), 0f),
                    ),
                )
            }
        }
    }

    if (mode == ListViewMode.Details) {
        val effectiveColumns = columns.ifEmpty {
            listOf(ListViewColumn(title = "Name", initialWidth = 140.dp) { itemLabel(it) })
        }
        Box(modifier = modifier.then(containerInteractionModifier)) {
            DetailsListView(
                columns = effectiveColumns.size,
                initialColumnWidths = effectiveColumns.map { it.initialWidth },
                verticalScrollState = verticalScroll,
                horizontalScrollState = horizontalScroll,
                onBackgroundClick = {
                    focusRequester.requestFocus()
                    state.clearSelection()
                },
                modifier = Modifier.fillMaxSize(),
            ) {
                headingRow { col ->
                    val columnSpec = effectiveColumns[col]
                    ColumnHeading(
                        label = columnSpec.title,
                        sortDirection = columnSpec.sortDirection,
                        onClick = { columnSpec.onHeaderClick?.invoke() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                items.forEachIndexed { index, item ->
                    val enabled = effectiveItemEnabled(index)
                    val selected = enabled && state.isSelected(index)
                    val focused = enabled && state.focusedIndex == index
                    val editing = enabled && state.editingIndex == index && onItemRename != null
                    itemRow { col ->
                        if (col == 0) {
                            DetailsViewListItem(
                                label = effectiveColumns[0].cellText(item),
                                icon = { itemIcon(item, selected && isViewFocused) },
                                enabled = enabled,
                                selectable = true,
                                selected = selected,
                                focused = focused,
                                viewFocused = isViewFocused,
                                editing = editing,
                                onRenameCommit = { newName ->
                                    state.stopRename()
                                    onItemRename?.invoke(index, newName)
                                },
                                onRenameCancel = { state.stopRename() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(itemBoundsModifier(index))
                                    .then(itemRightClickModifier(index))
                                    .then(
                                        if (enabled && !editing) {
                                            Modifier.listItemPointerClick(
                                                doubleTapTimeoutMillis = doubleTapTimeoutMillis,
                                                onClick = { shift, ctrl -> handleItemSelect(index, shift, ctrl) },
                                                onDoubleClick = { onItemActivate?.invoke(index, item) },
                                            )
                                        } else {
                                            Modifier
                                        },
                                    ),
                            )
                        } else {
                            DetailsViewListItem(
                                label = effectiveColumns[col].cellText(item),
                                enabled = enabled,
                                selectable = false,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
            ContextMenuOverlay()
        }
        return
    }

    val isHorizontal = mode == ListViewMode.List
    ScrollableHost(
        horizontalScrollbarAdapter = if (isHorizontal) rememberScrollbarAdapter(horizontalScroll) else null,
        verticalScrollbarAdapter = if (!isHorizontal) rememberScrollbarAdapter(verticalScroll) else null,
        modifier = modifier.sunkenBorder(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Win9xTheme.colorScheme.window)
                .then(containerInteractionModifier)
                .then(marqueeModifier)
                .pointerInput(focusRequester, state) {
                    detectTapGestures(
                        onTap = {
                            focusRequester.requestFocus()
                            state.clearSelection()
                        },
                    )
                },
        ) {
            if (isHorizontal) {
                FlowColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(horizontalScroll)
                        .padding(2.dp),
                ) {
                    items.forEachIndexed { index, item ->
                        val enabled = effectiveItemEnabled(index)
                        val selected = enabled && state.isSelected(index)
                        val focused = enabled && state.focusedIndex == index
                        val editing = enabled && state.editingIndex == index && onItemRename != null
                        SmallIconListItem(
                            label = itemLabel(item),
                            icon = { itemIcon(item, selected && isViewFocused) },
                            enabled = enabled,
                            selected = selected,
                            focused = focused,
                            viewFocused = isViewFocused,
                            editing = editing,
                            onRenameCommit = { newName ->
                                state.stopRename()
                                onItemRename?.invoke(index, newName)
                            },
                            onRenameCancel = { state.stopRename() },
                            modifier = itemBoundsModifier(index)
                                .then(itemRightClickModifier(index))
                                .then(
                                    if (enabled && !editing) {
                                        Modifier.listItemPointerClick(
                                            doubleTapTimeoutMillis = doubleTapTimeoutMillis,
                                            onClick = { shift, ctrl -> handleItemSelect(index, shift, ctrl) },
                                            onDoubleClick = { onItemActivate?.invoke(index, item) },
                                        )
                                    } else {
                                        Modifier
                                    },
                                ),
                        )
                    }
                }
            } else {
                FlowRow(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(verticalScroll)
                        .padding(2.dp),
                ) {
                    items.forEachIndexed { index, item ->
                        val enabled = effectiveItemEnabled(index)
                        val selected = enabled && state.isSelected(index)
                        val focused = enabled && state.focusedIndex == index
                        val editing = enabled && state.editingIndex == index && onItemRename != null
                        val itemClickMod = if (enabled && !editing) {
                            Modifier.listItemPointerClick(
                                doubleTapTimeoutMillis = doubleTapTimeoutMillis,
                                onClick = { shift, ctrl -> handleItemSelect(index, shift, ctrl) },
                                onDoubleClick = { onItemActivate?.invoke(index, item) },
                            )
                        } else {
                            Modifier
                        }
                        if (mode == ListViewMode.LargeIcon) {
                            LargeIconListItem(
                                label = itemLabel(item),
                                icon = { itemIcon(item, selected && isViewFocused) },
                                enabled = enabled,
                                selected = selected,
                                focused = focused,
                                viewFocused = isViewFocused,
                                editing = editing,
                                onRenameCommit = { newName ->
                                    state.stopRename()
                                    onItemRename?.invoke(index, newName)
                                },
                                onRenameCancel = { state.stopRename() },
                                modifier = itemBoundsModifier(index)
                                    .then(itemRightClickModifier(index))
                                    .then(itemClickMod),
                            )
                        } else {
                            SmallIconListItem(
                                label = itemLabel(item),
                                icon = { itemIcon(item, selected && isViewFocused) },
                                enabled = enabled,
                                selected = selected,
                                focused = focused,
                                viewFocused = isViewFocused,
                                editing = editing,
                                onRenameCommit = { newName ->
                                    state.stopRename()
                                    onItemRename?.invoke(index, newName)
                                },
                                onRenameCancel = { state.stopRename() },
                                modifier = itemBoundsModifier(index)
                                    .then(itemRightClickModifier(index))
                                    .then(itemClickMod),
                            )
                        }
                    }
                }
            }

            MarqueeOverlay()
            ContextMenuOverlay()
        }
    }
}

@Composable
fun HorizontalListView(
    modifier: Modifier = Modifier,
    onBackgroundClick: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val horizontalScroll = rememberScrollState()
    ScrollableHost(
        horizontalScrollbarAdapter = rememberScrollbarAdapter(horizontalScroll),
        modifier = modifier.sunkenBorder(),
    ) {
        FlowColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Win9xTheme.colorScheme.window)
                .horizontalScroll(horizontalScroll)
                .focusProperties { canFocus = false }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onBackgroundClick,
                ),
            content = { content() },
        )
    }
}

@Composable
fun VerticalListView(
    modifier: Modifier = Modifier,
    onBackgroundClick: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val verticalScroll = rememberScrollState()
    ScrollableHost(
        verticalScrollbarAdapter = rememberScrollbarAdapter(verticalScroll),
        modifier = modifier.sunkenBorder(),
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxSize()
                .background(Win9xTheme.colorScheme.window)
                .verticalScroll(verticalScroll)
                .focusProperties { canFocus = false }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onBackgroundClick,
                ),
            content = { content() },
        )
    }
}
