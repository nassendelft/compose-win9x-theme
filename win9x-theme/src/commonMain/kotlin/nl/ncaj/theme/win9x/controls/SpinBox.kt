package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.Win9xTheme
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

/**
 * Returns `true` if [raw] is a valid intermediate numeric edit string for [range], allowing
 * empty text, a leading minus sign (when [range] permits negative values), and in-progress
 * multi-digit numbers that may temporarily fall outside [range] until committed.
 */
internal fun isIntermediateSpinInput(
    raw: String,
    range: IntRange,
): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return true
    val allowNegative = !range.isEmpty() && range.first < 0
    val digits = when {
        trimmed.startsWith('-') -> if (allowNegative) trimmed.drop(1) else return false
        trimmed.startsWith('+') -> trimmed.drop(1)
        else -> trimmed
    }
    if (digits.isEmpty()) return true
    return digits.all { it in '0'..'9' }
}

/**
 * Parses and clamps [raw] into [range], falling back to [fallback] (also clamped) when [raw]
 * cannot be parsed as an integer.
 */
internal fun commitSpinInput(
    raw: String,
    fallback: Int,
    range: IntRange,
): Int {
    if (range.isEmpty()) return fallback
    val parsed = raw.trim().toIntOrNull()
    return (parsed ?: fallback).coerceIn(range.first, range.last)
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
    val effectiveEnabled = enabled && LocalContentEnabled.current
    val sanitizedStep = step.coerceAtLeast(1)
    var text by remember { mutableStateOf(value.toString()) }
    var wasFocused by remember { mutableStateOf(false) }

    LaunchedEffect(value) {
        if (!wasFocused || text.trim().toIntOrNull() != value) {
            text = value.toString()
        }
    }

    fun commitText(): Int {
        val committed = commitSpinInput(raw = text, fallback = value, range = range)
        text = committed.toString()
        if (committed != value) {
            onValueChange(committed)
        }
        return committed
    }

    SpinBox(
        value = text,
        modifier = modifier
            .onFocusChanged { focusState ->
                if (wasFocused && !focusState.isFocused) {
                    commitText()
                }
                wasFocused = focusState.isFocused
            }
            .onPreviewKeyEvent { event ->
                if (!effectiveEnabled || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (event.key == Key.Enter || event.key == Key.NumPadEnter) {
                    commitText()
                    false
                } else {
                    false
                }
            },
        enabled = effectiveEnabled,
        onValueChange = { raw ->
            if (!isIntermediateSpinInput(raw, range)) return@SpinBox
            text = raw
            val parsed = raw.trim().toIntOrNull()
            if (parsed != null && !range.isEmpty() && parsed in range && parsed != value) {
                onValueChange(parsed)
            }
        },
        onIncrease = {
            val base = commitSpinInput(raw = text, fallback = value, range = range)
            val next = stepSpinValue(base, sanitizedStep, range, wrapAround)
            text = next.toString()
            if (next != value) {
                onValueChange(next)
            }
        },
        onDecrease = {
            val base = commitSpinInput(raw = text, fallback = value, range = range)
            val next = stepSpinValue(base, -sanitizedStep, range, wrapAround)
            text = next.toString()
            if (next != value) {
                onValueChange(next)
            }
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
    val effectiveEnabled = enabled && LocalContentEnabled.current
    val textBoxFocusRequester = remember { FocusRequester() }

    TextBox(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .focusRequester(textBoxFocusRequester)
            .onPreviewKeyEvent { event ->
                if (!effectiveEnabled || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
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
        enabled = effectiveEnabled,
        singleLine = true,
        trailingCommandButton = {
            SpinUpDownButtons(
                enabled = effectiveEnabled,
                onPressStart = { textBoxFocusRequester.requestFocus() },
                onIncrease = onIncrease,
                onDecrease = onDecrease,
            )
        },
    )
}

@Composable
internal fun SpinUpDownButtons(
    enabled: Boolean,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    modifier: Modifier = Modifier,
    onPressStart: () -> Unit = {},
    buttonSize: DpSize = DpSize(15.dp, 12.dp),
    increaseDescription: String? = null,
    decreaseDescription: String? = null,
) {
    Column(modifier = modifier) {
        SpinArrowButton(
            rotationDegrees = 180f,
            enabled = enabled,
            onPressStart = onPressStart,
            onStep = onIncrease,
            buttonSize = buttonSize,
            contentDescription = increaseDescription,
        )
        SpinArrowButton(
            rotationDegrees = 0f,
            enabled = enabled,
            onPressStart = onPressStart,
            onStep = onDecrease,
            buttonSize = buttonSize,
            contentDescription = decreaseDescription,
        )
    }
}

@Composable
internal fun SpinArrowButton(
    rotationDegrees: Float,
    enabled: Boolean,
    onStep: () -> Unit,
    modifier: Modifier = Modifier,
    onPressStart: () -> Unit = {},
    buttonSize: DpSize = DpSize(15.dp, 12.dp),
    contentDescription: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val borders = innerButtonBorders()
    val colorScheme = Win9xTheme.colorScheme

    Box(
        modifier = modifier
            .size(buttonSize)
            .focusProperties { canFocus = false }
            .background(colorScheme.buttonFace)
            .win9xBorder(if (enabled && isPressed) borders.pressed else borders.normal)
            .semantics {
                role = Role.Button
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
                if (enabled) {
                    onClick {
                        onPressStart()
                        onStep()
                        true
                    }
                }
            }
            .win9xAutoRepeatPress(
                interactionSource = interactionSource,
                enabled = enabled,
                onPressStart = onPressStart,
                onStep = onStep,
            ),
        contentAlignment = Alignment.Center,
    ) {
        EngravedArrow(
            enabled = enabled,
            pressed = isPressed,
            rotationDegrees = rotationDegrees,
            contentDescription = null,
        )
    }
}
