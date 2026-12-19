package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.FocusDashIndication
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.RegisterMnemonic
import nl.ncaj.theme.win9x.Win9xBorder
import nl.ncaj.theme.win9x.Win9xMetrics
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.buttonNormalBorderSpec
import nl.ncaj.theme.win9x.buttonPressedBorderSpec
import nl.ncaj.theme.win9x.defaultButtonBorder
import nl.ncaj.theme.win9x.innerButtonNormalBorderSpec
import nl.ncaj.theme.win9x.innerButtonPressedBorderSpec
import nl.ncaj.theme.win9x.win9xBorder
import nl.ncaj.theme.win9x.win9xClickable

/**
 * Coordinates dynamic Windows 9x dialog default-button (`DM_SETDEFID`) visuals across [Button]s
 * inside a [DialogBox] or [Wizard]. When any push button receives focus, the 1px outer
 * `windowFrame` default border temporarily transfers to that focused button and returns to the
 * dialog's static `isDefault = true` button once focus leaves push buttons.
 */
internal class DialogDefaultButtonController {
    var focusedButtonId by mutableStateOf<Any?>(null)
}

internal val LocalDialogDefaultButtonController = compositionLocalOf<DialogDefaultButtonController?> { null }

internal fun resolveEffectiveDefaultButton(
    isDefault: Boolean,
    buttonId: Any,
    focusedButtonId: Any?,
    inDialog: Boolean,
    focusable: Boolean,
): Boolean = if (inDialog && focusable && focusedButtonId != null) {
    focusedButtonId == buttonId
} else {
    isDefault
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borders: Win9xButtonBorders = defaultButtonBorders(),
    background: Color = Win9xTheme.colorScheme.buttonFace,
    enabled: Boolean = true,
    isDefault: Boolean = false,
    mnemonic: Char? = null,
    defaultPadding: PaddingValues = PaddingValues(4.dp),
    interactionSource: MutableInteractionSource = remember(enabled) { MutableInteractionSource() },
    focusable: Boolean = true,
    content: @Composable () -> Unit
) {
    val effectiveEnabled = enabled && LocalContentEnabled.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val focusRequester = remember { FocusRequester() }
    val activePressed = effectiveEnabled && isPressed
    val dialogDefaultController = LocalDialogDefaultButtonController.current
    val buttonId = remember { Any() }

    if (dialogDefaultController != null && focusable) {
        LaunchedEffect(isFocused, effectiveEnabled, dialogDefaultController) {
            if (isFocused && effectiveEnabled) {
                dialogDefaultController.focusedButtonId = buttonId
            } else if (dialogDefaultController.focusedButtonId == buttonId) {
                dialogDefaultController.focusedButtonId = null
            }
        }
        DisposableEffect(dialogDefaultController, buttonId) {
            onDispose {
                if (dialogDefaultController.focusedButtonId == buttonId) {
                    dialogDefaultController.focusedButtonId = null
                }
            }
        }
    }

    val showDefaultBorder = resolveEffectiveDefaultButton(
        isDefault = isDefault,
        buttonId = buttonId,
        focusedButtonId = dialogDefaultController?.focusedButtonId,
        inDialog = dialogDefaultController != null,
        focusable = focusable,
    )

    RegisterMnemonic(mnemonic = mnemonic, enabled = effectiveEnabled) {
        if (focusable) {
            focusRequester.requestFocus()
        }
        onClick()
    }

    Box(
        modifier = modifier
            .defaultMinSize(Win9xMetrics.buttonMinWidth, Win9xMetrics.buttonMinHeight)
            .background(background)
            .win9xClickable(
                interactionSource = interactionSource,
                enabled = effectiveEnabled,
                indication = FocusDashIndication(Win9xMetrics.focusButtonInset),
                role = Role.Button,
                focusRequester = if (focusable) focusRequester else null,
                focusable = focusable,
                activateOnEnter = true,
                onClick = onClick,
            )
            .then(
                when {
                    showDefaultBorder -> Modifier.defaultButtonBorder(pressed = activePressed)
                    activePressed -> Modifier.win9xBorder(borders.pressed)
                    else -> Modifier.win9xBorder(borders.normal)
                }
            )
            .padding(defaultPadding)
            .then(if (activePressed) Modifier.offset(1.dp, 1.dp) else Modifier),
        contentAlignment = Alignment.Center,
        content = {
            CompositionLocalProvider(LocalContentEnabled provides effectiveEnabled) {
                content()
            }
        }
    )
}

@Immutable
class Win9xButtonBorders(
    val normal: Win9xBorder,
    val pressed: Win9xBorder
) {
    fun copy(
        normal: Win9xBorder = this.normal,
        pressed: Win9xBorder = this.pressed
    ) = Win9xButtonBorders(normal, pressed)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Win9xButtonBorders) return false
        return normal == other.normal && pressed == other.pressed
    }

    override fun hashCode(): Int {
        var result = normal.hashCode()
        result = 31 * result + pressed.hashCode()
        return result
    }
}

@Composable
internal fun defaultButtonBorders() = Win9xButtonBorders(
    normal = buttonNormalBorderSpec(Win9xTheme.colorScheme, Win9xTheme.borderWidthPx),
    pressed = buttonPressedBorderSpec(Win9xTheme.colorScheme, Win9xTheme.borderWidthPx),
)

@Composable
internal fun innerButtonBorders() = Win9xButtonBorders(
    normal = innerButtonNormalBorderSpec(Win9xTheme.colorScheme, Win9xTheme.borderWidthPx),
    pressed = innerButtonPressedBorderSpec(Win9xTheme.colorScheme, Win9xTheme.singleBorderWidthPx),
)
