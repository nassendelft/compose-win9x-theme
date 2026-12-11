package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selectableGroup
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.checkeredBackground
import nl.ncaj.theme.win9x.drawDashFocus
import nl.ncaj.theme.win9x.sunkenBorder
import nl.ncaj.theme.win9x.win9xClickable

internal fun resolveWellGridNavigationIndex(
    enabledStates: List<Boolean>,
    currentIndex: Int,
    columns: Int,
    key: Key,
): Int {
    if (enabledStates.isEmpty()) return -1
    val size = enabledStates.size

    fun stepLinear(start: Int, delta: Int): Int {
        val origin = if (start in enabledStates.indices) start else if (delta > 0) -1 else size
        var index = origin + delta
        while (index in enabledStates.indices) {
            if (enabledStates[index]) return index
            index += delta
        }
        return -1
    }

    fun stepVertical(start: Int, rowDelta: Int): Int {
        if (columns <= 1) return stepLinear(start, rowDelta)
        if (start !in enabledStates.indices) {
            return if (rowDelta > 0) enabledStates.indexOfFirst { it } else enabledStates.indexOfLast { it }
        }
        var candidate = start + rowDelta * columns
        while (candidate in enabledStates.indices) {
            if (enabledStates[candidate]) return candidate
            candidate += rowDelta * columns
        }
        return -1
    }

    return when (key) {
        Key.DirectionRight -> stepLinear(currentIndex, delta = 1)
        Key.DirectionLeft -> stepLinear(currentIndex, delta = -1)
        Key.DirectionDown -> stepVertical(currentIndex, rowDelta = 1)
        Key.DirectionUp -> stepVertical(currentIndex, rowDelta = -1)
        Key.MoveHome -> enabledStates.indexOfFirst { it }
        Key.MoveEnd -> enabledStates.indexOfLast { it }
        else -> -1
    }
}

private class WellEntry(
    val id: Any,
    enabled: Boolean,
    selected: Boolean,
    var onSelect: () -> Unit,
) {
    var enabled by mutableStateOf(enabled)
    var selected by mutableStateOf(selected)
    var focused by mutableStateOf(false)
}

private class WellGroupState(
    var columns: Int,
) {
    private val entries = mutableStateListOf<WellEntry>()
    var pendingFocusId by mutableStateOf<Any?>(null)

    fun register(entry: WellEntry) {
        entries.add(entry)
    }

    fun unregister(entry: WellEntry) {
        entries.remove(entry)
        if (pendingFocusId == entry.id) {
            pendingFocusId = null
        }
    }

    fun isTabStop(id: Any): Boolean {
        if (pendingFocusId == id) return true
        val activeEntry = entries.firstOrNull { it.enabled && it.focused }
            ?: entries.firstOrNull { it.enabled && it.selected }
            ?: entries.firstOrNull { it.enabled }
        return activeEntry?.id == id
    }

    fun requestWellFocus(id: Any) {
        pendingFocusId = id
    }

    fun handleNavigationKey(key: Key): Boolean {
        val currentIndex = entries.indexOfFirst { it.focused }
            .takeIf { it >= 0 }
            ?: entries.indexOfFirst { it.selected && it.enabled }
        val targetIndex = resolveWellGridNavigationIndex(
            enabledStates = entries.map { it.enabled },
            currentIndex = currentIndex,
            columns = columns,
            key = key,
        )
        if (targetIndex < 0) return false
        val target = entries[targetIndex]
        pendingFocusId = target.id
        if (!target.selected) {
            target.onSelect()
        }
        return true
    }
}

private val LocalWellGroup = compositionLocalOf<WellGroupState?> { null }

/**
 * Coordinates a set of [Well] selector cells as a single `Tab` stop with arrow-key (`Left`/`Right`,
 * `Up`/`Down`, `Home`/`End`) navigation.
 *
 * Set [columns] to the number of cells per row when arranging wells in a 2D grid so `Up`/`Down`
 * move between rows cleanly.
 */
@Composable
fun WellGroup(
    modifier: Modifier = Modifier,
    columns: Int = 1,
    content: @Composable BoxScope.() -> Unit,
) {
    val groupState = remember { WellGroupState(columns = columns) }
    SideEffect {
        groupState.columns = columns
    }
    CompositionLocalProvider(LocalWellGroup provides groupState) {
        Box(
            modifier = modifier
                .semantics { selectableGroup() }
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionLeft,
                        Key.DirectionRight,
                        Key.DirectionUp,
                        Key.DirectionDown,
                        Key.MoveHome,
                        Key.MoveEnd,
                        -> groupState.handleNavigationKey(event.key)

                        else -> false
                    }
                },
            content = content,
        )
    }
}

/**
 * Windows 9x well selector cell for displaying colors, patterns, or graphic choices.
 *
 * Displays a sunken field border around [content], a distinct dark-outer / white-inner border
 * when [selected], and a dotted focus ring when focused.
 */
@Composable
fun Well(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = LocalContentEnabled.current,
    cellSize: Dp = 24.dp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable BoxScope.() -> Unit,
) {
    val colorScheme = Win9xTheme.colorScheme
    val groupState = LocalWellGroup.current
    val entryId = remember { Any() }
    val focusRequester = remember { FocusRequester() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val entry = remember(entryId) {
        WellEntry(
            id = entryId,
            enabled = enabled,
            selected = selected,
            onSelect = onClick,
        )
    }
    SideEffect {
        entry.enabled = enabled
        entry.selected = selected
        entry.onSelect = onClick
    }

    if (groupState != null) {
        DisposableEffect(groupState, entry) {
            groupState.register(entry)
            onDispose { groupState.unregister(entry) }
        }
        val shouldFocus = groupState.pendingFocusId == entryId
        LaunchedEffect(shouldFocus) {
            if (shouldFocus) {
                focusRequester.requestFocus()
                groupState.pendingFocusId = null
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(cellSize)
            .focusRequester(focusRequester)
            .focusProperties {
                canFocus = enabled && (groupState == null || groupState.isTabStop(entryId))
            }
            .onFocusChanged { focusState ->
                entry.focused = focusState.isFocused
            }
            .semantics { this.selected = selected }
            .win9xClickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                focusRequester = focusRequester,
                onPressStart = { groupState?.requestWellFocus(entryId) },
                onClick = {
                    groupState?.requestWellFocus(entryId)
                    focusRequester.requestFocus()
                    if (!selected) {
                        onClick()
                    }
                },
            )
            .then(
                if (isFocused && enabled) {
                    Modifier.drawWithContent {
                        drawContent()
                        drawDashFocus(color = colorScheme.windowFrame)
                    }
                } else {
                    Modifier
                },
            )
            .padding(2.dp)
            .then(
                when {
                    selected && enabled -> Modifier
                        .border(1.dp, colorScheme.windowFrame)
                        .padding(1.dp)
                        .border(1.dp, colorScheme.buttonHighlight)
                        .padding(1.dp)

                    selected && !enabled -> Modifier
                        .border(1.dp, colorScheme.buttonShadow)
                        .padding(1.dp)
                        .border(1.dp, colorScheme.buttonHighlight)
                        .padding(1.dp)

                    isPressed && enabled -> Modifier
                        .border(1.dp, colorScheme.buttonShadow)
                        .padding(1.dp)

                    else -> Modifier.sunkenBorder()
                },
            ),
    ) {
        CompositionLocalProvider(LocalContentEnabled provides enabled) {
            content()
        }
        if (!enabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .checkeredBackground(
                        color1 = colorScheme.buttonFace,
                        color2 = Color.Transparent,
                    ),
            )
        }
    }
}

/**
 * Convenience [Well] cell displaying a solid color swatch.
 */
@Composable
fun ColorWell(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = LocalContentEnabled.current,
    cellSize: Dp = 24.dp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    Well(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cellSize = cellSize,
        interactionSource = interactionSource,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(color),
        )
    }
}
