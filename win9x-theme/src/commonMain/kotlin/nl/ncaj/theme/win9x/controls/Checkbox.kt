package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.ColorScheme
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.RegisterMnemonic
import nl.ncaj.theme.win9x.Win9xMetrics
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.checkeredBackground
import nl.ncaj.theme.win9x.flatControlBorder
import nl.ncaj.theme.win9x.focusDashIndication
import nl.ncaj.theme.win9x.sunkenBorder
import nl.ncaj.theme.win9x.vector.Checkmark
import nl.ncaj.theme.win9x.vector.Icons
import nl.ncaj.theme.win9x.win9xClickable

/**
 * State of a [Checkbox].
 */
enum class CheckboxState {
    /** The option is not checked. */
    Unchecked,

    /** The option is checked. */
    Checked,

    /** The selection has mixed values for this option (dithered box with muted checkmark). */
    Mixed,
}

/**
 * Returns the next state when cycling a [Checkbox]:
 * - With [allowMixed] enabled: `Mixed -> Checked -> Unchecked -> Mixed`.
 * - With [allowMixed] disabled: `Mixed -> Checked`, `Checked -> Unchecked`, `Unchecked -> Checked`.
 */
fun CheckboxState.nextState(allowMixed: Boolean = true): CheckboxState = when (this) {
    CheckboxState.Mixed -> CheckboxState.Checked
    CheckboxState.Checked -> CheckboxState.Unchecked
    CheckboxState.Unchecked -> if (allowMixed) CheckboxState.Mixed else CheckboxState.Checked
}

private fun CheckboxState.toToggleableState(): ToggleableState = when (this) {
    CheckboxState.Unchecked -> ToggleableState.Off
    CheckboxState.Checked -> ToggleableState.On
    CheckboxState.Mixed -> ToggleableState.Indeterminate
}

internal data class CheckboxVisualState(
    val showCheckeredBackground: Boolean,
    val backgroundColor: Color,
    val checkmarkColor: Color?,
    val contentEnabled: Boolean,
)

internal fun resolveCheckboxVisualState(
    state: CheckboxState,
    enabled: Boolean,
    isPressed: Boolean,
    colorScheme: ColorScheme,
): CheckboxVisualState {
    val activePressed = enabled && isPressed
    return when (state) {
        CheckboxState.Unchecked -> CheckboxVisualState(
            showCheckeredBackground = false,
            backgroundColor = if (!enabled || activePressed) colorScheme.buttonFace else colorScheme.window,
            checkmarkColor = null,
            contentEnabled = enabled,
        )

        CheckboxState.Checked -> CheckboxVisualState(
            showCheckeredBackground = false,
            backgroundColor = if (!enabled || activePressed) colorScheme.buttonFace else colorScheme.window,
            checkmarkColor = if (enabled) colorScheme.windowText else colorScheme.grayText,
            contentEnabled = enabled,
        )

        CheckboxState.Mixed -> CheckboxVisualState(
            showCheckeredBackground = enabled && !activePressed,
            backgroundColor = colorScheme.buttonFace,
            checkmarkColor = if (enabled) colorScheme.buttonShadow else colorScheme.grayText,
            contentEnabled = enabled,
        )
    }
}

@Composable
fun Checkbox(
    checked: Boolean,
    onCheckChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    flat: Boolean = false,
    mnemonic: Char? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    label: @Composable BoxScope.() -> Unit,
) {
    Checkbox(
        state = if (checked) CheckboxState.Checked else CheckboxState.Unchecked,
        onClick = { onCheckChange(!checked) },
        modifier = modifier,
        enabled = enabled,
        flat = flat,
        mnemonic = mnemonic,
        interactionSource = interactionSource,
        label = label,
    )
}

@Composable
fun Checkbox(
    state: CheckboxState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    flat: Boolean = false,
    mnemonic: Char? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    label: @Composable BoxScope.() -> Unit,
) {
    val effectiveEnabled = enabled && LocalContentEnabled.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val focusRequester = remember { FocusRequester() }
    val colorScheme = Win9xTheme.colorScheme
    val visual = resolveCheckboxVisualState(
        state = state,
        enabled = effectiveEnabled,
        isPressed = isPressed,
        colorScheme = colorScheme,
    )

    RegisterMnemonic(mnemonic = mnemonic, enabled = effectiveEnabled) {
        focusRequester.requestFocus()
        onClick()
    }

    Row(
        modifier = modifier
            .semantics { toggleableState = state.toToggleableState() }
            .win9xClickable(
                interactionSource = interactionSource,
                enabled = effectiveEnabled,
                indication = null,
                role = Role.Checkbox,
                focusRequester = focusRequester,
                activateOnEnter = false,
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckboxBox(
            state = state,
            enabled = effectiveEnabled,
            isPressed = isPressed,
            flat = flat,
        )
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

@Composable
internal fun CheckboxBox(
    state: CheckboxState,
    enabled: Boolean,
    isPressed: Boolean,
    modifier: Modifier = Modifier,
    flat: Boolean = false,
) {
    val colorScheme = Win9xTheme.colorScheme
    val visual = resolveCheckboxVisualState(
        state = state,
        enabled = enabled,
        isPressed = isPressed,
        colorScheme = colorScheme,
    )

    Box(
        modifier = modifier
            .size(13.dp)
            .then(
                if (flat) {
                    Modifier
                        .flatControlBorder()
                        .padding(Win9xTheme.singleBorderWidthDp)
                } else {
                    Modifier.sunkenBorder()
                }
            )
            .then(
                if (visual.showCheckeredBackground) {
                    Modifier.checkeredBackground(
                        colorScheme.buttonFace,
                        colorScheme.buttonHighlight,
                    )
                } else {
                    Modifier.background(visual.backgroundColor)
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        visual.checkmarkColor?.let { checkmarkColor ->
            Image(
                painter = rememberVectorPainter(Icons.Checkmark),
                contentDescription = null,
                colorFilter = ColorFilter.tint(checkmarkColor),
            )
        }
    }
}
