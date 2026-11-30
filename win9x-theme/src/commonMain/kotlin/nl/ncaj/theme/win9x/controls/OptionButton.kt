package nl.ncaj.theme.win9x.controls


import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.Win9xMetrics
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.focusDashIndication
import nl.ncaj.theme.win9x.vector.Backgrounds
import nl.ncaj.theme.win9x.vector.Icons
import nl.ncaj.theme.win9x.vector.OptionButtonDot
import nl.ncaj.theme.win9x.vector.optionButton


@Composable
fun OptionButton(
    checked: Boolean,
    onCheckChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val colorScheme = Win9xTheme.colorScheme
    val backgroundColor = when {
        isPressed && enabled -> colorScheme.buttonShadow
        enabled -> colorScheme.window
        else -> colorScheme.buttonFace
    }
    Row(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = { onCheckChange(!checked) }
            )
    ) {
        Box(
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = rememberVectorPainter(
                    Backgrounds.optionButton(
                        backgroundColor = backgroundColor,
                        outerTopLeftColor = colorScheme.buttonShadow,
                        innerTopLeftColor = colorScheme.windowFrame,
                        innerBottomRightColor = colorScheme.buttonLight,
                        outerBottomRightColor = colorScheme.buttonHighlight,
                    )
                ),
                contentDescription = "",
            )
            if (checked) {
                Image(
                    painter = rememberVectorPainter(Icons.OptionButtonDot),
                    contentDescription = if (checked) "checked" else "unchecked",
                    colorFilter = ColorFilter.tint(
                        if (enabled) colorScheme.windowText else colorScheme.grayText
                    )
                )
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .focusDashIndication(interactionSource)
                .padding(Win9xMetrics.focusLabelClearance),
        ) {
            CompositionLocalProvider(LocalContentEnabled provides enabled) {
                label()
            }
        }
    }
}
