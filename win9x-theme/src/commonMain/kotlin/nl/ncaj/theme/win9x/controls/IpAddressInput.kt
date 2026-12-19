package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.LocalWin9xSoundPlayer
import nl.ncaj.theme.win9x.Win9xSoundEvent
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.win9xPointerHoverIcon

/**
 * Represents an IPv4 address with four optional octets (`0..255`), matching Windows 98
 * `SysIPAddress32` where individual fields may be left blank.
 */
@Immutable
data class IpAddress(
    val octet0: Int? = null,
    val octet1: Int? = null,
    val octet2: Int? = null,
    val octet3: Int? = null,
) {
    val isBlank: Boolean
        get() = octet0 == null && octet1 == null && octet2 == null && octet3 == null

    val isComplete: Boolean
        get() = octet0 != null && octet1 != null && octet2 != null && octet3 != null

    operator fun get(index: Int): Int? = when (index) {
        0 -> octet0
        1 -> octet1
        2 -> octet2
        3 -> octet3
        else -> throw IndexOutOfBoundsException("IPv4 octet index $index out of range 0..3")
    }

    fun withOctet(index: Int, value: Int?): IpAddress {
        val clamped = value?.coerceIn(0, 255)
        return when (index) {
            0 -> copy(octet0 = clamped)
            1 -> copy(octet1 = clamped)
            2 -> copy(octet2 = clamped)
            3 -> copy(octet3 = clamped)
            else -> throw IndexOutOfBoundsException("IPv4 octet index $index out of range 0..3")
        }
    }

    fun toDotDecimalString(): String =
        "${octet0 ?: ""}.${octet1 ?: ""}.${octet2 ?: ""}.${octet3 ?: ""}"

    companion object {
        val Blank = IpAddress()

        /**
         * Parses a full or partial dotted IPv4 string (for example `"192.168.1.1"` or `"10.0..1"`),
         * clamping numeric octets to `0..255`. Returns `null` if [text] is not a valid dotted form.
         */
        fun parse(text: String): IpAddress? {
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return Blank
            val parts = trimmed.split('.')
            if (parts.size != 4) return null
            val octets = parts.map { part ->
                if (part.isEmpty()) {
                    null
                } else {
                    if (!part.all { it.isDigit() }) return null
                    part.toIntOrNull()?.coerceIn(0, 255) ?: return null
                }
            }
            return IpAddress(octets[0], octets[1], octets[2], octets[3])
        }
    }
}

internal data class IpOctetEditResult(
    val octetValue: Int?,
    val displayText: String,
    val advanceToNext: Boolean,
    val clampedBeep: Boolean,
)

internal fun applyIpOctetInput(
    raw: String,
    minValue: Int = 0,
    maxValue: Int = 255,
): IpOctetEditResult? {
    val minClamped = minValue.coerceIn(0, 255)
    val maxClamped = maxValue.coerceIn(minClamped, 255)
    if (raw.isEmpty()) {
        return IpOctetEditResult(
            octetValue = null,
            displayText = "",
            advanceToNext = false,
            clampedBeep = false,
        )
    }
    if (!raw.all { it.isDigit() }) return null
    val truncated = raw.take(3)
    val parsed = truncated.toIntOrNull() ?: return null
    val clamped = parsed.coerceIn(minClamped, maxClamped)
    val didClamp = parsed > maxClamped
    val display = if (didClamp) clamped.toString() else truncated
    val shouldAdvance = truncated.length >= 3 || didClamp
    return IpOctetEditResult(
        octetValue = clamped,
        displayText = display,
        advanceToNext = shouldAdvance,
        clampedBeep = didClamp,
    )
}

internal fun stepIpOctet(
    current: Int?,
    delta: Int,
    minValue: Int = 0,
    maxValue: Int = 255,
): Int {
    val minClamped = minValue.coerceIn(0, 255)
    val maxClamped = maxValue.coerceIn(minClamped, 255)
    val base = current ?: if (delta >= 0) minClamped - 1 else maxClamped + 1
    return (base + delta).coerceIn(minClamped, maxClamped)
}

/**
 * Windows 98 IP Address common control (`SysIPAddress32`) presenting four dot-separated numeric
 * octets (`0..255`) inside a single sunken edit frame.
 *
 * Supports auto-advance on 3 digits or `.`/`Space`, `Backspace` stepping back into the previous
 * octet, `Left`/`Right` cross-octet caret navigation, `Up`/`Down` octet stepping, full IPv4 paste
 * (`"192.168.1.1"`), clamping to `0..255` with [Win9xSoundEvent.DefaultBeep], and per-octet bounds.
 */
@Composable
fun IpAddressInput(
    value: IpAddress,
    onValueChange: (IpAddress) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    octetRanges: List<IntRange> = listOf(0..255, 0..255, 0..255, 0..255),
) {
    val effectiveEnabled = enabled && LocalContentEnabled.current
    val colorScheme = Win9xTheme.colorScheme
    val soundPlayer = LocalWin9xSoundPlayer.current
    val visual = resolveTextBoxVisualState(
        enabled = effectiveEnabled,
        readOnly = readOnly,
        colorScheme = colorScheme,
    )

    val focusRequesters = remember { List(4) { FocusRequester() } }
    val interactionSources = remember { List(4) { MutableInteractionSource() } }

    // Keep local TextFieldValue per octet to preserve caret/selection across edits and cross-octet jumps
    var octetValues by remember {
        mutableStateOf(
            List(4) { idx ->
                val text = value[idx]?.toString().orEmpty()
                TextFieldValue(text = text, selection = TextRange(text.length))
            },
        )
    }

    // Sync external value changes when numeric value differs from displayed text
    val syncedValues = List(4) { idx ->
        val local = octetValues[idx]
        val externalInt = value[idx]
        val localInt = local.text.toIntOrNull()
        if (externalInt != localInt || (externalInt == null && local.text.isNotEmpty())) {
            val text = externalInt?.toString().orEmpty()
            TextFieldValue(text = text, selection = TextRange(text.length))
        } else {
            local
        }
    }
    if (syncedValues != octetValues) {
        octetValues = syncedValues
    }

    fun focusOctet(targetIndex: Int, selectAll: Boolean = true, placeAtEnd: Boolean = false) {
        if (targetIndex !in 0..3) return
        val current = octetValues[targetIndex]
        val nextSelection = when {
            selectAll -> TextRange(0, current.text.length)
            placeAtEnd -> TextRange(current.text.length)
            else -> TextRange(0)
        }
        octetValues = octetValues.toMutableList().also {
            it[targetIndex] = current.copy(selection = nextSelection)
        }
        focusRequesters[targetIndex].requestFocus()
    }

    val textStyle = resolveTextStyle(
        typography = Win9xTheme.typography,
        enabled = !visual.useDisabledText,
        selected = false,
        defaultTextColor = colorScheme.windowText,
    ).copy(textAlign = TextAlign.Center)

    val selectionColors = remember(colorScheme.highlight) {
        TextSelectionColors(
            handleColor = colorScheme.highlight,
            backgroundColor = colorScheme.highlight.copy(alpha = 0.35f),
        )
    }

    CompositionLocalProvider(LocalTextSelectionColors provides selectionColors) {
        InputBoxFrame(
            visual = visual,
            modifier = modifier,
            minContentWidth = 100.dp,
            contentPadding = PaddingValues(horizontal = 3.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
            for (index in 0 until 4) {
                val range = octetRanges.getOrElse(index) { 0..255 }
                val fieldValue = octetValues[index]

                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .then(
                            if (effectiveEnabled) {
                                Modifier.win9xPointerHoverIcon(Win9xTheme.pointerScheme.text)
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicTextField(
                        value = fieldValue,
                        onValueChange = { incoming ->
                            if (!effectiveEnabled || readOnly) return@BasicTextField

                            // Support pasting a full dotted IPv4 string into any octet
                            if (incoming.text.contains('.')) {
                                val parsedFull = IpAddress.parse(incoming.text)
                                if (parsedFull != null) {
                                    val clamped = IpAddress(
                                        octet0 = parsedFull.octet0?.coerceIn(octetRanges.getOrElse(0) { 0..255 }),
                                        octet1 = parsedFull.octet1?.coerceIn(octetRanges.getOrElse(1) { 0..255 }),
                                        octet2 = parsedFull.octet2?.coerceIn(octetRanges.getOrElse(2) { 0..255 }),
                                        octet3 = parsedFull.octet3?.coerceIn(octetRanges.getOrElse(3) { 0..255 }),
                                    )
                                    octetValues = List(4) { i ->
                                        val txt = clamped[i]?.toString().orEmpty()
                                        TextFieldValue(txt, TextRange(txt.length))
                                    }
                                    onValueChange(clamped)
                                    focusOctet(3, selectAll = false, placeAtEnd = true)
                                    return@BasicTextField
                                }
                            }

                            val edit = applyIpOctetInput(
                                raw = incoming.text,
                                minValue = range.first,
                                maxValue = range.last,
                            ) ?: return@BasicTextField

                            if (edit.clampedBeep) {
                                soundPlayer(Win9xSoundEvent.DefaultBeep)
                            }

                            val clampedSelection = TextRange(
                                incoming.selection.start.coerceIn(0, edit.displayText.length),
                                incoming.selection.end.coerceIn(0, edit.displayText.length),
                            )
                            octetValues = octetValues.toMutableList().also {
                                it[index] = incoming.copy(
                                    text = edit.displayText,
                                    selection = if (edit.clampedBeep) {
                                        TextRange(edit.displayText.length)
                                    } else {
                                        clampedSelection
                                    },
                                )
                            }
                            val nextIp = value.withOctet(index, edit.octetValue)
                            if (nextIp != value) {
                                onValueChange(nextIp)
                            }
                            if (edit.advanceToNext && index < 3) {
                                focusOctet(index + 1, selectAll = true)
                            }
                        },
                        enabled = effectiveEnabled,
                        readOnly = readOnly,
                        singleLine = true,
                        textStyle = textStyle,
                        cursorBrush = SolidColor(colorScheme.windowText),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        interactionSource = interactionSources[index],
                        modifier = Modifier
                            .width(28.dp)
                            .focusRequester(focusRequesters[index])
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused && fieldValue.text.isNotEmpty() && fieldValue.selection.collapsed) {
                                    // Preserve explicit placement unless arriving via focus traversal
                                } else if (!focusState.isFocused) {
                                    // Normalize leading zeros on focus loss (e.g. "007" -> "7")
                                    val normalized = value[index]?.toString().orEmpty()
                                    if (normalized != fieldValue.text) {
                                        octetValues = octetValues.toMutableList().also {
                                            it[index] = TextFieldValue(normalized, TextRange(normalized.length))
                                        }
                                    }
                                }
                            }
                            .onPreviewKeyEvent { event ->
                                if (!effectiveEnabled || event.type != KeyEventType.KeyDown) {
                                    return@onPreviewKeyEvent false
                                }
                                val isDotOrSpace = event.key == Key.Period ||
                                    event.key == Key.NumPadDot ||
                                    event.key == Key.Spacebar ||
                                    event.utf16CodePoint == '.'.code

                                when {
                                    isDotOrSpace -> {
                                        if (index < 3 && fieldValue.text.isNotEmpty()) {
                                            focusOctet(index + 1, selectAll = true)
                                        }
                                        true
                                    }

                                    event.key == Key.Backspace &&
                                        !readOnly &&
                                        fieldValue.selection.collapsed &&
                                        fieldValue.selection.start == 0 &&
                                        index > 0 -> {
                                        val prevIndex = index - 1
                                        val prevText = octetValues[prevIndex].text
                                        if (prevText.isNotEmpty()) {
                                            val shortened = prevText.dropLast(1)
                                            val prevInt = shortened.toIntOrNull()
                                            octetValues = octetValues.toMutableList().also {
                                                it[prevIndex] = TextFieldValue(shortened, TextRange(shortened.length))
                                            }
                                            onValueChange(value.withOctet(prevIndex, prevInt))
                                        }
                                        focusRequesters[prevIndex].requestFocus()
                                        true
                                    }

                                    event.key == Key.DirectionLeft &&
                                        fieldValue.selection.collapsed &&
                                        fieldValue.selection.start == 0 &&
                                        index > 0 -> {
                                        focusOctet(index - 1, selectAll = false, placeAtEnd = true)
                                        true
                                    }

                                    event.key == Key.DirectionRight &&
                                        fieldValue.selection.collapsed &&
                                        fieldValue.selection.end == fieldValue.text.length &&
                                        index < 3 -> {
                                        focusOctet(index + 1, selectAll = false, placeAtEnd = false)
                                        true
                                    }

                                    (event.key == Key.DirectionUp || event.key == Key.DirectionDown) && !readOnly -> {
                                        val delta = if (event.key == Key.DirectionUp) 1 else -1
                                        val nextVal = stepIpOctet(value[index], delta, range.first, range.last)
                                        val txt = nextVal.toString()
                                        octetValues = octetValues.toMutableList().also {
                                            it[index] = TextFieldValue(txt, TextRange(0, txt.length))
                                        }
                                        onValueChange(value.withOctet(index, nextVal))
                                        true
                                    }

                                    else -> false
                                }
                            },
                    )
                }

                if (index < 3) {
                    Text(
                        text = ".",
                        enabled = !visual.useDisabledText,
                        style = textStyle,
                    )
                }
            }
            }
        }
    }
}
