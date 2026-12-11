package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
    val isPressed by interactionSource.collectIsPressedAsState()
    val focusRequester = remember { FocusRequester() }
    val activePressed = enabled && isPressed

    RegisterMnemonic(mnemonic = mnemonic, enabled = enabled) {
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
                enabled = enabled,
                indication = FocusDashIndication(Win9xMetrics.focusButtonInset),
                role = Role.Button,
                focusRequester = if (focusable) focusRequester else null,
                focusable = focusable,
                activateOnEnter = true,
                onClick = onClick,
            )
            .then(
                when {
                    isDefault -> Modifier.defaultButtonBorder(pressed = activePressed)
                    activePressed -> Modifier.win9xBorder(borders.pressed)
                    else -> Modifier.win9xBorder(borders.normal)
                }
            )
            .padding(defaultPadding)
            .then(if (activePressed) Modifier.offset(1.dp, 1.dp) else Modifier),
        contentAlignment = Alignment.Center,
        content = {
            CompositionLocalProvider(LocalContentEnabled provides enabled) {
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
