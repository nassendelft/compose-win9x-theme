package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.LocalDefaultTextColor
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.drawFocusDash
import nl.ncaj.theme.win9x.keyToMnemonicChar
import nl.ncaj.theme.win9x.selectionBackground
import nl.ncaj.theme.win9x.sunkenBorder
import kotlin.math.max
import kotlin.math.min
import kotlin.time.TimeSource

internal const val TypeAheadTimeoutMillis = 800L
internal val DefaultListBoxMinHeight = 60.dp

/** Selection behavior for [ListBox]. */
enum class ListBoxSelectionMode {
    /** At most one item may be selected at a time. */
    Single,
    /** Supports click, Shift+click/arrow contiguous range selection, and Ctrl+click/Space disjoint selection. */
    Extended,
    /** Independent multi-item selection toggled with click or Space without modifier keys. */
    Multiple,
}

/**
 * Computes the minimal scroll offset required to keep `[itemTop, itemBottom]` visible within
 * `[currentScroll, currentScroll + viewportSize]`.
 */
internal fun calculateScrollTargetToReveal(
    currentScroll: Int,
    viewportSize: Int,
    itemTop: Int,
    itemBottom: Int,
): Int {
    if (viewportSize <= 0) return currentScroll
    val visibleTop = currentScroll
    val visibleBottom = currentScroll + viewportSize
    return when {
        itemTop < visibleTop -> itemTop.coerceAtLeast(0)
        itemBottom > visibleBottom -> (itemBottom - viewportSize).coerceAtLeast(0)
        else -> currentScroll
    }
}

/**
 * Timed incremental type-ahead matcher shared by list and combo controls.
 *
 * Typing distinct characters within [timeoutMillis] builds a prefix query; repeating the same
 * single character cycles through items starting with that character.
 */
internal class TypeAheadMatcher(
    private val timeoutMillis: Long = TypeAheadTimeoutMillis,
) {
    private var query: String = ""
    private var lastTypedMillis: Long = Long.MIN_VALUE

    fun reset() {
        query = ""
        lastTypedMillis = Long.MIN_VALUE
    }

    fun onCharacter(
        typedChar: Char,
        nowMillis: Long,
        itemCount: Int,
        currentIndex: Int,
        itemLabel: (Int) -> String?,
        isEnabled: (Int) -> Boolean,
    ): Int? {
        if (itemCount <= 0) return null
        val timedOut = lastTypedMillis == Long.MIN_VALUE || (nowMillis - lastTypedMillis) > timeoutMillis
        lastTypedMillis = nowMillis

        val cycleSameChar = !timedOut && query.length == 1 && query[0].equals(typedChar, ignoreCase = true)
        val searchQuery: String
        val startOffset: Int

        if (cycleSameChar) {
            searchQuery = typedChar.toString()
            startOffset = 1
        } else if (timedOut) {
            query = typedChar.toString()
            searchQuery = query
            startOffset = 1
        } else {
            query += typedChar
            searchQuery = query
            startOffset = 0
        }

        val startIndex = if (currentIndex !in 0 until itemCount) {
            0
        } else {
            (currentIndex + startOffset) % itemCount
        }

        val match = findPrefixMatchFrom(
            itemCount = itemCount,
            startIndex = startIndex,
            prefix = searchQuery,
            itemLabel = itemLabel,
            isEnabled = isEnabled,
        )
        if (match != null) return match

        if (searchQuery.length > 1) {
            query = typedChar.toString()
            val fallbackStart = if (currentIndex !in 0 until itemCount) {
                0
            } else {
                (currentIndex + 1) % itemCount
            }
            return findPrefixMatchFrom(
                itemCount = itemCount,
                startIndex = fallbackStart,
                prefix = query,
                itemLabel = itemLabel,
                isEnabled = isEnabled,
            )
        }
        return null
    }
}

internal fun findPrefixMatchFrom(
    itemCount: Int,
    startIndex: Int,
    prefix: String,
    itemLabel: (Int) -> String?,
    isEnabled: (Int) -> Boolean,
): Int? {
    if (itemCount <= 0 || prefix.isEmpty()) return null
    val normalizedStart = ((startIndex % itemCount) + itemCount) % itemCount
    for (offset in 0 until itemCount) {
        val index = (normalizedStart + offset) % itemCount
        if (!isEnabled(index)) continue
        val label = itemLabel(index) ?: continue
        if (label.startsWith(prefix, ignoreCase = true)) {
            return index
        }
    }
    return null
}

internal fun keyEventToTypeAheadChar(event: KeyEvent): Char? {
    if (event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) return null
    val codePoint = event.utf16CodePoint
    if (codePoint in 0x21..0xFFFF) {
        val ch = codePoint.toChar()
        if (!ch.isISOControl()) return ch
    }
    return keyToMnemonicChar(event.key)
}

/**
 * Windows 9x list box supporting single, extended (`Shift`/`Ctrl`), and multiple selection modes,
 * keyboard navigation (`Up`/`Down`/`Home`/`End`/`PageUp`/`PageDown`/`Space`), timed type-ahead
 * prefix search, auto-scrolling to keep the active item visible, and a disabled state.
 */
@Composable
fun ListBox(
    state: ListBoxState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    scrollState: ScrollState = rememberScrollState(),
    itemLabel: ((index: Int) -> String)? = null,
    focusable: Boolean = true,
    content: @Composable ListBoxItemScope.(index: Int) -> Unit,
) {
    val effectiveEnabled = enabled && LocalContentEnabled.current
    val colorScheme = Win9xTheme.colorScheme
    val typeAheadMatcher = remember(state) { TypeAheadMatcher() }
    val clockStart = remember { TimeSource.Monotonic.markNow() }

    LaunchedEffect(state.activeIndex) {
        val bounds = state.itemBounds[state.activeIndex] ?: return@LaunchedEffect
        val target = calculateScrollTargetToReveal(
            currentScroll = scrollState.value,
            viewportSize = scrollState.viewportSize,
            itemTop = bounds.first,
            itemBottom = bounds.last,
        )
        if (target != scrollState.value) {
            scrollState.scrollTo(target)
        }
    }

    fun estimatePageSize(): Int {
        val viewport = scrollState.viewportSize
        if (viewport <= 0 || state.itemBounds.isEmpty()) return 5
        val averageItemHeight = state.itemBounds.values
            .map { (it.last - it.first).coerceAtLeast(1) }
            .average()
            .toInt()
            .coerceAtLeast(1)
        return (viewport / averageItemHeight).coerceAtLeast(1)
    }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = DefaultListBoxMinHeight)
            .background(if (effectiveEnabled) colorScheme.window else colorScheme.buttonFace)
            .sunkenBorder()
            .focusRequester(state.listFocusRequester)
            .onFocusChanged { focusState ->
                state.isFocused = focusState.isFocused
                if (focusState.isFocused && effectiveEnabled) {
                    state.ensureActiveIndexOnFocus()
                }
            }
            .focusable(enabled = effectiveEnabled && focusable, interactionSource = state.listInteractionSource)
            .onKeyEvent { event ->
                if (!effectiveEnabled || event.type != KeyEventType.KeyDown || state.itemCount <= 0) {
                    return@onKeyEvent false
                }
                when (event.key) {
                    Key.DirectionDown -> {
                        typeAheadMatcher.reset()
                        val target = state.nextEnabledIndex(from = state.activeIndex, step = 1)
                        if (target != null) {
                            state.onNavigateTo(
                                targetIndex = target,
                                shiftPressed = event.isShiftPressed,
                                ctrlPressed = event.isCtrlPressed,
                            )
                        }
                        true
                    }
                    Key.DirectionUp -> {
                        typeAheadMatcher.reset()
                        val target = state.nextEnabledIndex(from = state.activeIndex, step = -1)
                        if (target != null) {
                            state.onNavigateTo(
                                targetIndex = target,
                                shiftPressed = event.isShiftPressed,
                                ctrlPressed = event.isCtrlPressed,
                            )
                        }
                        true
                    }
                    Key.MoveHome -> {
                        typeAheadMatcher.reset()
                        val target = state.firstEnabledIndex()
                        if (target != null) {
                            state.onNavigateTo(
                                targetIndex = target,
                                shiftPressed = event.isShiftPressed,
                                ctrlPressed = event.isCtrlPressed,
                            )
                        }
                        true
                    }
                    Key.MoveEnd -> {
                        typeAheadMatcher.reset()
                        val target = state.lastEnabledIndex()
                        if (target != null) {
                            state.onNavigateTo(
                                targetIndex = target,
                                shiftPressed = event.isShiftPressed,
                                ctrlPressed = event.isCtrlPressed,
                            )
                        }
                        true
                    }
                    Key.PageDown -> {
                        typeAheadMatcher.reset()
                        val target = state.pageTargetIndex(
                            from = state.activeIndex,
                            pageDelta = 1,
                            pageItemCount = estimatePageSize(),
                        )
                        if (target != null) {
                            state.onNavigateTo(
                                targetIndex = target,
                                shiftPressed = event.isShiftPressed,
                                ctrlPressed = event.isCtrlPressed,
                            )
                        }
                        true
                    }
                    Key.PageUp -> {
                        typeAheadMatcher.reset()
                        val target = state.pageTargetIndex(
                            from = state.activeIndex,
                            pageDelta = -1,
                            pageItemCount = estimatePageSize(),
                        )
                        if (target != null) {
                            state.onNavigateTo(
                                targetIndex = target,
                                shiftPressed = event.isShiftPressed,
                                ctrlPressed = event.isCtrlPressed,
                            )
                        }
                        true
                    }
                    Key.Spacebar -> {
                        typeAheadMatcher.reset()
                        state.toggleActiveSelection()
                        true
                    }
                    else -> {
                        val typed = keyEventToTypeAheadChar(event) ?: return@onKeyEvent false
                        val matchedIndex = typeAheadMatcher.onCharacter(
                            typedChar = typed,
                            nowMillis = clockStart.elapsedNow().inWholeMilliseconds,
                            itemCount = state.itemCount,
                            currentIndex = state.activeIndex,
                            itemLabel = { idx -> itemLabel?.invoke(idx) ?: state.itemLabels[idx] },
                            isEnabled = { idx -> state.isEnabled(idx) },
                        )
                        if (matchedIndex != null) {
                            state.onNavigateTo(
                                targetIndex = matchedIndex,
                                shiftPressed = false,
                                ctrlPressed = false,
                            )
                            true
                        } else {
                            false
                        }
                    }
                }
            },
    ) {
        CompositionLocalProvider(
            LocalContentEnabled provides effectiveEnabled,
            LocalDefaultTextColor provides colorScheme.windowText,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(2.dp)
                    .verticalScroll(scrollState, enabled = effectiveEnabled),
                content = {
                    for (i in 0 until state.itemCount) {
                        ListBoxItemScope(state, i, effectiveEnabled, focusable, this).apply { content(i) }
                    }
                },
            )
        }
        VerticalScrollBar(
            scrollState = scrollState,
            disableArrowButtonsIfNotScrollable = true,
        )
    }
}

@Composable
fun rememberListBoxState(
    itemCount: Int,
    defaultIndex: Int = 0,
    selectionMode: ListBoxSelectionMode = ListBoxSelectionMode.Single,
    initialSelectedIndices: Set<Int> = if (defaultIndex in 0 until itemCount) setOf(defaultIndex) else emptySet(),
    onSelectionChange: (Set<Int>) -> Unit = {},
    onItemSelected: (index: Int) -> Unit = {},
): ListBoxState {
    val state = remember(itemCount, selectionMode) {
        ListBoxState(
            itemCount = itemCount,
            initialSelectedIndices = initialSelectedIndices.filter { it in 0 until itemCount }.toSet(),
            initialActiveIndex = defaultIndex.takeIf { it in 0 until itemCount }
                ?: initialSelectedIndices.firstOrNull { it in 0 until itemCount }
                ?: -1,
            selectionMode = selectionMode,
            onItemSelected = onItemSelected,
            onSelectionChange = onSelectionChange,
        )
    }
    state.onItemSelectedCallback = onItemSelected
    state.onSelectionChangeCallback = onSelectionChange
    return state
}

@Stable
class ListBoxState internal constructor(
    internal val itemCount: Int,
    initialSelectedIndices: Set<Int> = emptySet(),
    initialActiveIndex: Int = initialSelectedIndices.firstOrNull() ?: -1,
    val selectionMode: ListBoxSelectionMode = ListBoxSelectionMode.Single,
    onItemSelected: (index: Int) -> Unit = {},
    onSelectionChange: (Set<Int>) -> Unit = {},
) {
    internal var onItemSelectedCallback: (Int) -> Unit = onItemSelected
    internal var onSelectionChangeCallback: (Set<Int>) -> Unit = onSelectionChange

    var selectedIndices by mutableStateOf(initialSelectedIndices)
        private set

    var activeIndex by mutableIntStateOf(initialActiveIndex.takeIf { it in 0 until itemCount } ?: -1)
        private set

    internal var anchorIndex: Int = activeIndex

    /** Primary selected item index, or `-1` when nothing is selected. */
    val selectedIndex: Int
        get() = when {
            activeIndex in selectedIndices -> activeIndex
            else -> selectedIndices.firstOrNull() ?: -1
        }

    internal var isFocused by mutableStateOf(false)
    internal val disabledItems = mutableSetOf<Int>()
    internal val itemLabels = mutableMapOf<Int, String>()
    internal val itemBounds = mutableMapOf<Int, IntRange>()
    internal val listInteractionSource = MutableInteractionSource()
    internal val listFocusRequester = FocusRequester()

    fun isSelected(index: Int): Boolean = index in selectedIndices

    fun isEnabled(index: Int): Boolean = index in 0 until itemCount && index !in disabledItems

    fun selectItem(index: Int) {
        if (index !in 0 until itemCount) {
            clearSelection()
            return
        }
        if (!isEnabled(index)) return
        activeIndex = index
        anchorIndex = index
        updateSelection(setOf(index), primaryIndex = index)
    }

    fun clearSelection() {
        activeIndex = -1
        anchorIndex = -1
        if (selectedIndices.isNotEmpty()) {
            selectedIndices = emptySet()
            onSelectionChangeCallback(emptySet())
        }
    }

    internal fun ensureActiveIndexOnFocus() {
        if (activeIndex !in 0 until itemCount || !isEnabled(activeIndex)) {
            val candidate = selectedIndices.firstOrNull { isEnabled(it) } ?: firstEnabledIndex() ?: -1
            activeIndex = candidate
            if (anchorIndex !in 0 until itemCount) {
                anchorIndex = candidate
            }
        }
    }

    internal fun onItemClick(
        index: Int,
        shiftPressed: Boolean = false,
        ctrlPressed: Boolean = false,
    ) {
        if (!isEnabled(index)) return
        when (selectionMode) {
            ListBoxSelectionMode.Single -> selectItem(index)
            ListBoxSelectionMode.Multiple -> {
                activeIndex = index
                anchorIndex = index
                val next = if (index in selectedIndices) selectedIndices - index else selectedIndices + index
                updateSelection(next, primaryIndex = if (index in next) index else null)
            }
            ListBoxSelectionMode.Extended -> {
                when {
                    shiftPressed -> {
                        val anchor = anchorIndex.takeIf { it in 0 until itemCount } ?: index
                        val range = enabledRange(anchor, index)
                        val next = if (ctrlPressed) selectedIndices + range else range
                        activeIndex = index
                        anchorIndex = anchor
                        updateSelection(next, primaryIndex = index)
                    }
                    ctrlPressed -> {
                        activeIndex = index
                        anchorIndex = index
                        val next = if (index in selectedIndices) selectedIndices - index else selectedIndices + index
                        updateSelection(next, primaryIndex = if (index in next) index else null)
                    }
                    else -> selectItem(index)
                }
            }
        }
    }

    internal fun onNavigateTo(
        targetIndex: Int,
        shiftPressed: Boolean = false,
        ctrlPressed: Boolean = false,
    ) {
        if (!isEnabled(targetIndex)) return
        when (selectionMode) {
            ListBoxSelectionMode.Single -> selectItem(targetIndex)
            ListBoxSelectionMode.Multiple -> {
                activeIndex = targetIndex
                anchorIndex = targetIndex
            }
            ListBoxSelectionMode.Extended -> {
                when {
                    shiftPressed -> {
                        val anchor = anchorIndex.takeIf { it in 0 until itemCount }
                            ?: activeIndex.takeIf { it in 0 until itemCount }
                            ?: targetIndex
                        val range = enabledRange(anchor, targetIndex)
                        activeIndex = targetIndex
                        anchorIndex = anchor
                        updateSelection(range, primaryIndex = targetIndex)
                    }
                    ctrlPressed -> {
                        activeIndex = targetIndex
                    }
                    else -> selectItem(targetIndex)
                }
            }
        }
    }

    internal fun toggleActiveSelection() {
        val current = activeIndex
        if (!isEnabled(current)) return
        when (selectionMode) {
            ListBoxSelectionMode.Single -> selectItem(current)
            ListBoxSelectionMode.Multiple,
            ListBoxSelectionMode.Extended -> {
                anchorIndex = current
                val next = if (current in selectedIndices) selectedIndices - current else selectedIndices + current
                updateSelection(next, primaryIndex = if (current in next) current else null)
            }
        }
    }

    internal fun nextEnabledIndex(from: Int, step: Int): Int? {
        if (itemCount <= 0 || step == 0) return null
        val direction = if (step > 0) 1 else -1
        var index = if (from !in 0 until itemCount) {
            if (direction > 0) -1 else itemCount
        } else {
            from
        }
        while (true) {
            index += direction
            if (index !in 0 until itemCount) return null
            if (isEnabled(index)) return index
        }
    }

    internal fun firstEnabledIndex(): Int? = (0 until itemCount).firstOrNull { isEnabled(it) }

    internal fun lastEnabledIndex(): Int? = (itemCount - 1 downTo 0).firstOrNull { isEnabled(it) }

    internal fun pageTargetIndex(from: Int, pageDelta: Int, pageItemCount: Int): Int? {
        if (itemCount <= 0 || pageDelta == 0) return null
        val start = if (from in 0 until itemCount) from else (if (pageDelta > 0) 0 else itemCount - 1)
        val rawTarget = (start + pageDelta * pageItemCount.coerceAtLeast(1)).coerceIn(0, itemCount - 1)
        if (isEnabled(rawTarget)) return rawTarget
        // Walk inward toward start, then outward toward end if needed
        val direction = if (pageDelta > 0) 1 else -1
        return nextEnabledIndex(rawTarget - direction, direction)
            ?: nextEnabledIndex(rawTarget + direction, -direction)
    }

    private fun enabledRange(start: Int, end: Int): Set<Int> {
        val low = min(start, end).coerceAtLeast(0)
        val high = max(start, end).coerceAtMost(itemCount - 1)
        return (low..high).filter { isEnabled(it) }.toSet()
    }

    private fun updateSelection(next: Set<Int>, primaryIndex: Int?) {
        selectedIndices = next
        onSelectionChangeCallback(next)
        if (primaryIndex != null) {
            onItemSelectedCallback(primaryIndex)
        }
    }
}

class ListBoxItemScope internal constructor(
    internal val state: ListBoxState,
    internal val index: Int,
    internal val listEnabled: Boolean,
    internal val listFocusable: Boolean,
    columnScope: ColumnScope,
) : ColumnScope by columnScope {

    fun Modifier.listBoxItem(
        enabled: Boolean = true,
        interactionSource: MutableInteractionSource? = null,
        label: String? = null,
    ) = composed {
        val effectiveEnabled = listEnabled && enabled
        val mutableInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
        var lastShiftPressed by remember { mutableStateOf(false) }
        var lastCtrlPressed by remember { mutableStateOf(false) }

        DisposableEffect(enabled, label) {
            if (enabled) state.disabledItems.remove(index) else state.disabledItems.add(index)
            if (label != null) state.itemLabels[index] = label else state.itemLabels.remove(index)
            onDispose {
                state.disabledItems.remove(index)
                state.itemLabels.remove(index)
                state.itemBounds.remove(index)
            }
        }

        val isSelected = state.isSelected(index)
        val isActive = state.activeIndex == index

        Modifier
            .onGloballyPositioned { coords ->
                val top = coords.positionInParent().y.toInt()
                state.itemBounds[index] = top..(top + coords.size.height)
            }
            .pointerInput(effectiveEnabled) {
                if (!effectiveEnabled) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        lastShiftPressed = event.keyboardModifiers.isShiftPressed
                        lastCtrlPressed = event.keyboardModifiers.isCtrlPressed
                    }
                }
            }
            .focusProperties { canFocus = false }
            .clickable(
                enabled = effectiveEnabled,
                onClick = {
                    state.onItemClick(
                        index = index,
                        shiftPressed = lastShiftPressed,
                        ctrlPressed = lastCtrlPressed,
                    )
                    if (listFocusable) {
                        state.listFocusRequester.requestFocus()
                    }
                },
                indication = null,
                interactionSource = mutableInteractionSource,
            )
            .selectionBackground(isSelected && listEnabled)
            .drawFocusDash(
                focused = isActive && listEnabled && state.isFocused,
                onSelection = isSelected,
            )
    }
}

/**
 * Convenience row for [ListBoxSelectionMode.Multiple] rendering a flat [Checkbox] prefix beside
 * the item label.
 */
@Composable
fun ListBoxItemScope.ListBoxCheckItem(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val listState = state
    val itemIndex = index
    val isListEnabled = listEnabled
    val isListFocusable = listFocusable
    val effectiveEnabled = isListEnabled && enabled
    val isSelected = listState.isSelected(itemIndex)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .listBoxItem(enabled = enabled, label = text)
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
        Checkbox(
            checked = isSelected,
            onCheckChange = {
                listState.onItemClick(itemIndex)
                if (isListFocusable) {
                    listState.listFocusRequester.requestFocus()
                }
            },
            enabled = effectiveEnabled,
            flat = true,
            modifier = Modifier.focusProperties { canFocus = false },
            label = {
                Text(
                    text = text,
                    enabled = effectiveEnabled,
                    selected = isSelected && isListEnabled,
                )
            },
        )
    }
}
