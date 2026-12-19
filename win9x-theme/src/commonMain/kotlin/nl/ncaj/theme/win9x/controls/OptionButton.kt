package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selectableGroup
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.ColorScheme
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.RegisterMnemonic
import nl.ncaj.theme.win9x.Win9xMetrics
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.focusDashIndication
import nl.ncaj.theme.win9x.vector.Backgrounds
import nl.ncaj.theme.win9x.vector.Icons
import nl.ncaj.theme.win9x.vector.OptionButtonDot
import nl.ncaj.theme.win9x.vector.optionButton
import nl.ncaj.theme.win9x.win9xClickable

internal data class OptionButtonVisualState(
    val fillColor: Color,
    val dotColor: Color?,
    val contentEnabled: Boolean,
)

internal fun resolveOptionButtonVisualState(
    selected: Boolean,
    enabled: Boolean,
    isPressed: Boolean,
    colorScheme: ColorScheme,
): OptionButtonVisualState {
    val activePressed = enabled && isPressed
    return OptionButtonVisualState(
        fillColor = if (!enabled || activePressed) colorScheme.buttonFace else colorScheme.window,
        dotColor = when {
            !selected -> null
            enabled -> colorScheme.windowText
            else -> colorScheme.grayText
        },
        contentEnabled = enabled,
    )
}

internal fun resolveNextOptionIndex(
    enabledStates: List<Boolean>,
    currentIndex: Int,
    delta: Int,
): Int {
    if (enabledStates.isEmpty() || delta == 0) return -1
    val step = if (delta > 0) 1 else -1
    val start = when {
        currentIndex in enabledStates.indices -> currentIndex
        step > 0 -> enabledStates.lastIndex
        else -> 0
    }
    for (offset in 1..enabledStates.size) {
        val candidate = (start + step * offset).mod(enabledStates.size)
        if (enabledStates[candidate]) return candidate
    }
    return -1
}

private class OptionButtonEntry(
    val id: Any,
    enabled: Boolean,
    selected: Boolean,
    var onSelect: () -> Unit,
) {
    var enabled by mutableStateOf(enabled)
    var selected by mutableStateOf(selected)
    var focused by mutableStateOf(false)
}

private class OptionButtonGroupState {
    private val entries = mutableStateListOf<OptionButtonEntry>()
    var pendingFocusId by mutableStateOf<Any?>(null)

    fun register(entry: OptionButtonEntry) {
        entries.add(entry)
    }

    fun unregister(entry: OptionButtonEntry) {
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

    fun requestOptionFocus(id: Any) {
        pendingFocusId = id
    }

    fun moveSelection(delta: Int): Boolean {
        val currentIndex = entries.indexOfFirst { it.focused }
            .takeIf { it >= 0 }
            ?: entries.indexOfFirst { it.selected && it.enabled }
        val targetIndex = resolveNextOptionIndex(
            enabledStates = entries.map { it.enabled },
            currentIndex = currentIndex,
            delta = delta,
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

private val LocalOptionButtonGroup = compositionLocalOf<OptionButtonGroupState?> { null }

/**
 * Coordinates a mutually exclusive set of [OptionButton] controls as a single `Tab` stop
 * with `Up`/`Down` and `Left`/`Right` arrow-key cycling.
 *
 * Callers may arrange child [OptionButton]s using any layout (`Column`, `Row`, `FlowRow`, etc.).
 */
@Composable
fun OptionButtonGroup(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val groupState = remember { OptionButtonGroupState() }
    CompositionLocalProvider(LocalOptionButtonGroup provides groupState) {
        Box(
            modifier = modifier
                .semantics { selectableGroup() }
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionDown, Key.DirectionRight -> groupState.moveSelection(1)
                        Key.DirectionUp, Key.DirectionLeft -> groupState.moveSelection(-1)
                        else -> false
                    }
                },
            content = content,
        )
    }
}

@Composable
fun OptionButton(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    mnemonic: Char? = null,
    onDoubleClick: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    label: @Composable BoxScope.() -> Unit,
) {
    val effectiveEnabled = enabled && LocalContentEnabled.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val focusRequester = remember { FocusRequester() }
    val groupState = LocalOptionButtonGroup.current
    val entryId = remember { Any() }
    val colorScheme = Win9xTheme.colorScheme
    val visual = resolveOptionButtonVisualState(
        selected = selected,
        enabled = effectiveEnabled,
        isPressed = isPressed,
        colorScheme = colorScheme,
    )

    val entry = remember(entryId) {
        OptionButtonEntry(
            id = entryId,
            enabled = effectiveEnabled,
            selected = selected,
            onSelect = onClick,
        )
    }

    SideEffect {
        entry.enabled = effectiveEnabled
        entry.selected = selected
        entry.onSelect = onClick
    }

    if (groupState != null) {
        DisposableEffect(groupState, entry) {
            groupState.register(entry)
            onDispose { groupState.unregister(entry) }
        }
        LaunchedEffect(groupState.pendingFocusId) {
            if (groupState.pendingFocusId == entryId && effectiveEnabled) {
                focusRequester.requestFocus()
                groupState.pendingFocusId = null
            }
        }
    }

    val selectAction = {
        if (!selected) {
            onClick()
        }
    }

    RegisterMnemonic(mnemonic = mnemonic, enabled = effectiveEnabled) {
        if (groupState != null) {
            groupState.requestOptionFocus(entryId)
        } else {
            focusRequester.requestFocus()
        }
        selectAction()
    }

    val groupFocusModifier = if (groupState != null) {
        Modifier
            .onFocusChanged { focusState ->
                entry.focused = focusState.isFocused
                if (focusState.isFocused && groupState.pendingFocusId == entryId) {
                    groupState.pendingFocusId = null
                }
            }
            .focusProperties {
                canFocus = effectiveEnabled && groupState.isTabStop(entryId)
            }
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .then(groupFocusModifier)
            .semantics { this.selected = selected }
            .win9xClickable(
                interactionSource = interactionSource,
                enabled = effectiveEnabled,
                indication = null,
                role = Role.RadioButton,
                focusRequester = focusRequester,
                activateOnEnter = false,
                onPressStart = { groupState?.requestOptionFocus(entryId) },
                onDoubleClick = onDoubleClick,
                onClick = selectAction,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = rememberVectorPainter(
                    Backgrounds.optionButton(
                        backgroundColor = visual.fillColor,
                        outerTopLeftColor = colorScheme.buttonShadow,
                        innerTopLeftColor = colorScheme.buttonDarkShadow,
                        innerBottomRightColor = colorScheme.buttonLight,
                        outerBottomRightColor = colorScheme.buttonHighlight,
                    )
                ),
                contentDescription = null,
            )
            visual.dotColor?.let { dotColor ->
                Image(
                    painter = rememberVectorPainter(Icons.OptionButtonDot),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(dotColor),
                )
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .focusDashIndication(interactionSource)
                .padding(Win9xMetrics.focusLabelClearance),
        ) {
            CompositionLocalProvider(LocalContentEnabled provides visual.contentEnabled) {
                label()
            }
        }
    }
}
