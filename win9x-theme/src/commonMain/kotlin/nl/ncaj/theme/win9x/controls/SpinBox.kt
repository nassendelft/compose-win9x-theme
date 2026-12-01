package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.vector.ArrowDown
import nl.ncaj.theme.win9x.vector.Icons
import nl.ncaj.theme.win9x.win9xAutoRepeatPress
import nl.ncaj.theme.win9x.win9xBorder

internal fun stepSpinValue(
    current: Int,
    delta: Int,
    range: IntRange,
    wrapAround: Boolean,
): Int {
    if (range.isEmpty()) return current
    val next = current + delta
    if (!wrapAround) {
        return next.coerceIn(range.first, range.last)
    }
    val span = range.last - range.first + 1
    return range.first + (next - range.first).mod(span)
}

@Composable
fun SpinBox(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    modifier: Modifier = Modifier,
    step: Int = 1,
    wrapAround: Boolean = false,
    enabled: Boolean = true,
) {
    val sanitizedStep = step.coerceAtLeast(1)
    SpinBox(
        value = value.toString(),
        modifier = modifier,
        enabled = enabled,
        onValueChange = { raw ->
            val trimmed = raw.trim()
            val parsed = trimmed.toIntOrNull()
            if (parsed != null && !range.isEmpty()) {
                onValueChange(parsed.coerceIn(range.first, range.last))
            } else if (trimmed.isEmpty() && !range.isEmpty()) {
                onValueChange(range.first)
            }
        },
        onIncrease = {
            onValueChange(stepSpinValue(value, sanitizedStep, range, wrapAround))
        },
        onDecrease = {
            onValueChange(stepSpinValue(value, -sanitizedStep, range, wrapAround))
        },
    )
}

@Composable
fun SpinBox(
    value: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChange: (String) -> Unit,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
) {
    val textBoxFocusRequester = remember { FocusRequester() }

    TextBox(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .focusRequester(textBoxFocusRequester)
            .onPreviewKeyEvent { event ->
                if (!enabled || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionUp -> {
                        onIncrease()
                        true
                    }

                    Key.DirectionDown -> {
                        onDecrease()
                        true
                    }

                    else -> false
                }
            },
        enabled = enabled,
        singleLine = true,
        trailingCommandButton = {
            Column {
                SpinArrowButton(
                    rotationDegrees = 180f,
                    enabled = enabled,
                    onPressStart = { textBoxFocusRequester.requestFocus() },
                    onStep = onIncrease,
                )
                SpinArrowButton(
                    rotationDegrees = 0f,
                    enabled = enabled,
                    onPressStart = { textBoxFocusRequester.requestFocus() },
                    onStep = onDecrease,
                )
            }
        },
    )
}

@Composable
private fun SpinArrowButton(
    rotationDegrees: Float,
    enabled: Boolean,
    onPressStart: () -> Unit,
    onStep: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val borders = innerButtonBorders()
    val colorScheme = Win9xTheme.colorScheme
    val arrowPainter = rememberVectorPainter(Icons.ArrowDown)

    Box(
        modifier = Modifier
            .size(15.dp, 12.dp)
            .focusProperties { canFocus = false }
            .background(colorScheme.buttonFace)
            .win9xBorder(if (enabled && isPressed) borders.pressed else borders.normal)
            .win9xAutoRepeatPress(
                interactionSource = interactionSource,
                enabled = enabled,
                onPressStart = onPressStart,
                onStep = onStep,
            )
            .then(if (enabled && isPressed) Modifier.offset(1.dp, 1.dp) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (enabled) {
            Image(
                painter = arrowPainter,
                contentDescription = null,
                colorFilter = ColorFilter.tint(colorScheme.buttonText),
                modifier = Modifier
                    .rotate(rotationDegrees)
                    .wrapContentSize(),
            )
        } else {
            Image(
                painter = arrowPainter,
                contentDescription = null,
                colorFilter = ColorFilter.tint(colorScheme.buttonHighlight),
                modifier = Modifier
                    .offset(1.dp, 1.dp)
                    .rotate(rotationDegrees)
                    .wrapContentSize(),
            )
            Image(
                painter = arrowPainter,
                contentDescription = null,
                colorFilter = ColorFilter.tint(colorScheme.grayText),
                modifier = Modifier
                    .rotate(rotationDegrees)
                    .wrapContentSize(),
            )
        }
    }
}
