package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.LocalContentEnabled

private val ComboBoxListItemHeight = 20.dp

/**
 * Finds the best enabled item matching [query] for a [ComboBox] or [DropDownComboBox]:
 * prefers an exact case-insensitive match, otherwise returns the first enabled prefix match,
 * or `-1` when [query] is empty or matches no enabled item.
 */
internal fun findComboBoxPrefixMatch(
    labels: List<String>,
    query: String,
    isEnabled: (Int) -> Boolean = { true },
): Int {
    if (query.isEmpty() || labels.isEmpty()) return -1
    val exact = labels.indices.firstOrNull { idx ->
        isEnabled(idx) && labels[idx].equals(query, ignoreCase = true)
    }
    if (exact != null) return exact
    return labels.indices.firstOrNull { idx ->
        isEnabled(idx) && labels[idx].startsWith(query, ignoreCase = true)
    } ?: -1
}

/**
 * Windows 9x simple combo box combining a single-line [TextBox] above an always-visible [ListBox].
 *
 * Typing in the text box highlights and scrolls to the first matching list item while permitting
 * arbitrary text entry. Pressing `Up`/`Down`/`PageUp`/`PageDown` in the text box or clicking a list
 * item populates and selects the text box contents.
 */
@Composable
fun <T> ComboBox(
    value: String,
    onValueChange: (String) -> Unit,
    items: List<T>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    itemText: (T) -> String = { it.toString() },
    itemEnabled: (Int) -> Boolean = { true },
    visibleItemCount: Int = 5,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    onItemSelected: ((index: Int, item: T) -> Unit)? = null,
) {
    val effectiveEnabled = enabled && LocalContentEnabled.current
    val labels = remember(items, itemText) { items.map(itemText) }
    val textFocusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()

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

    val initialMatch = remember(labels, value) {
        findComboBoxPrefixMatch(labels, value, itemEnabled)
    }

    var suppressSelectionPopulate by remember { mutableStateOf(false) }

    fun selectAndPopulate(index: Int, focusTextBox: Boolean) {
        if (index !in items.indices || !itemEnabled(index)) return
        val label = labels[index]
        textFieldValue = TextFieldValue(
            text = label,
            selection = TextRange(0, label.length),
        )
        onValueChange(label)
        onItemSelected?.invoke(index, items[index])
        if (focusTextBox) {
            textFocusRequester.requestFocus()
        }
    }

    val listBoxState = rememberListBoxState(
        itemCount = items.size,
        defaultIndex = initialMatch,
        selectionMode = ListBoxSelectionMode.Single,
        onItemSelected = { index ->
            if (!suppressSelectionPopulate) {
                selectAndPopulate(index, focusTextBox = true)
            }
        },
    )

    // Sync disabled items before initial prefix match or navigation
    LaunchedEffect(items, itemEnabled) {
        for (i in items.indices) {
            if (itemEnabled(i)) listBoxState.disabledItems.remove(i)
            else listBoxState.disabledItems.add(i)
        }
    }

    val listHeight = ComboBoxListItemHeight * clampedDropDownVisibleItems(visibleItemCount)

    Column(modifier = modifier) {
        TextBox(
            value = textFieldValue,
            onValueChange = { next ->
                val textChanged = next.text != textFieldValue.text
                textFieldValue = next
                if (textChanged) {
                    onValueChange(next.text)
                    val matched = findComboBoxPrefixMatch(labels, next.text, itemEnabled)
                    suppressSelectionPopulate = true
                    try {
                        if (matched >= 0) {
                            listBoxState.selectItem(matched)
                        } else {
                            listBoxState.clearSelection()
                        }
                    } finally {
                        suppressSelectionPopulate = false
                    }
                }
            },
            enabled = effectiveEnabled,
            singleLine = true,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(textFocusRequester)
                .onPreviewKeyEvent { event ->
                    if (!effectiveEnabled || event.type != KeyEventType.KeyDown || items.isEmpty()) {
                        return@onPreviewKeyEvent false
                    }
                    val target = when (event.key) {
                        Key.DirectionDown -> listBoxState.nextEnabledIndex(listBoxState.selectedIndex, step = 1)
                        Key.DirectionUp -> listBoxState.nextEnabledIndex(listBoxState.selectedIndex, step = -1)
                        Key.PageDown -> listBoxState.pageTargetIndex(
                            from = listBoxState.selectedIndex,
                            pageDelta = 1,
                            pageItemCount = clampedDropDownVisibleItems(visibleItemCount),
                        )
                        Key.PageUp -> listBoxState.pageTargetIndex(
                            from = listBoxState.selectedIndex,
                            pageDelta = -1,
                            pageItemCount = clampedDropDownVisibleItems(visibleItemCount),
                        )
                        else -> return@onPreviewKeyEvent false
                    }
                    if (target != null) {
                        suppressSelectionPopulate = true
                        try {
                            listBoxState.selectItem(target)
                        } finally {
                            suppressSelectionPopulate = false
                        }
                        selectAndPopulate(target, focusTextBox = false)
                    }
                    true
                },
        )
        ListBox(
            state = listBoxState,
            enabled = effectiveEnabled,
            scrollState = scrollState,
            itemLabel = { labels[it] },
            focusable = false,
            modifier = Modifier
                .fillMaxWidth()
                .height(listHeight),
        ) { index ->
            val isItemEnabled = itemEnabled(index)
            val isSelected = listBoxState.isSelected(index)
            Text(
                text = labels[index],
                enabled = effectiveEnabled && isItemEnabled,
                selected = effectiveEnabled && isSelected,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .listBoxItem(enabled = isItemEnabled, label = labels[index])
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
    }
}
