package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.RegisterMnemonic
import nl.ncaj.theme.win9x.Win9xMetrics
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.buttonNormalBorder
import nl.ncaj.theme.win9x.buttonPressedBorder
import nl.ncaj.theme.win9x.checkeredBackground
import nl.ncaj.theme.win9x.focusDashIndication
import nl.ncaj.theme.win9x.win9xClickable

/**
 * State of an [OptionSetButton].
 */
enum class OptionSetState {
    /** The option is not set (raised button). */
    Off,

    /** The option is set (depressed button with a dithered background when enabled). */
    On,

    /** The selection has mixed values for this option (raised button with dithered background and dimmed label). */
    Mixed,
}

private fun OptionSetState.toToggleableState(): ToggleableState = when (this) {
    OptionSetState.Off -> ToggleableState.Off
    OptionSetState.On -> ToggleableState.On
    OptionSetState.Mixed -> ToggleableState.Indeterminate
}

internal data class OptionSetVisualState(
    val showCheckeredBackground: Boolean,
    val showPressedBorder: Boolean,
    val offsetContent: Boolean,
    val contentEnabled: Boolean,
)

internal fun resolveOptionSetVisualState(
    state: OptionSetState,
    enabled: Boolean,
    isPressed: Boolean,
): OptionSetVisualState {
    val activePressed = enabled && isPressed
    return when (state) {
        OptionSetState.Off -> OptionSetVisualState(
            showCheckeredBackground = false,
            showPressedBorder = activePressed,
            offsetContent = activePressed,
            contentEnabled = enabled,
        )

        OptionSetState.On -> OptionSetVisualState(
            // omit checkerboard background when set and unavailable
            showCheckeredBackground = enabled,
            showPressedBorder = true,
            offsetContent = true,
            contentEnabled = enabled,
        )

        OptionSetState.Mixed -> OptionSetVisualState(
            // mixed-value button shows dithered surface with raised border
            // and dimmed/unavailable label until clicked
            showCheckeredBackground = enabled,
            showPressedBorder = activePressed,
            offsetContent = activePressed,
            contentEnabled = false,
        )
    }
}

@Composable
fun OptionSetButton(
    set: Boolean,
    onSetChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    mnemonic: Char? = null,
    defaultPadding: PaddingValues = PaddingValues(4.dp),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit
) {
    OptionSetButton(
        state = if (set) OptionSetState.On else OptionSetState.Off,
        onClick = { onSetChanged(!set) },
        modifier = modifier,
        enabled = enabled,
        mnemonic = mnemonic,
        defaultPadding = defaultPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

@Composable
fun OptionSetButton(
    state: OptionSetState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    mnemonic: Char? = null,
    defaultPadding: PaddingValues = PaddingValues(4.dp),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit
) {
    val effectiveEnabled = enabled && LocalContentEnabled.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val focusRequester = remember { FocusRequester() }
    val visual = resolveOptionSetVisualState(state = state, enabled = effectiveEnabled, isPressed = isPressed)

    RegisterMnemonic(mnemonic = mnemonic, enabled = effectiveEnabled) {
        focusRequester.requestFocus()
        onClick()
    }

    Box(
        modifier = modifier
            .defaultMinSize(Win9xMetrics.buttonMinWidth, Win9xMetrics.buttonMinHeight)
            .then(
                if (visual.showCheckeredBackground) {
                    Modifier.checkeredBackground(
                        Win9xTheme.colorScheme.buttonFace,
                        Win9xTheme.colorScheme.buttonHighlight
                    )
                } else {
                    Modifier.background(Win9xTheme.colorScheme.buttonFace)
                }
            )
            .then(
                if (visual.showPressedBorder) Modifier.buttonPressedBorder()
                else Modifier.buttonNormalBorder()
            )
            .semantics { toggleableState = state.toToggleableState() }
            .win9xClickable(
                interactionSource = interactionSource,
                enabled = effectiveEnabled,
                indication = null,
                role = Role.Button,
                focusRequester = focusRequester,
                activateOnEnter = true,
                onClick = onClick,
            )
            .focusDashIndication(interactionSource, padding = Win9xMetrics.focusButtonInset)
            .padding(defaultPadding)
            .then(if (visual.offsetContent) Modifier.offset(1.dp, 1.dp) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentEnabled provides visual.contentEnabled) {
            content()
        }
    }
}
