package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.LocalMnemonicRegistry
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.sunkenBorder
import nl.ncaj.theme.win9x.win9xContextMenu

/**
 * Default modifier combination applied when a user enters an invalid/unmodified shortcut key
 * in [ShortcutKeyInput].
 */
@Immutable
data class ShortcutModifiers(
    val ctrl: Boolean = true,
    val alt: Boolean = true,
    val shift: Boolean = false,
)

/**
 * Keyboard shortcut captured by [ShortcutKeyInput].
 */
@Immutable
data class ShortcutKey(
    val key: Key,
    val ctrl: Boolean = false,
    val alt: Boolean = false,
    val shift: Boolean = false,
) {
    fun format(): String = formatShortcutKey(this)
}

internal sealed interface ShortcutCaptureResult {
    data object Ignored : ShortcutCaptureResult
    data object Cleared : ShortcutCaptureResult
    data class Captured(val shortcut: ShortcutKey) : ShortcutCaptureResult
}

internal fun isFunctionShortcutKey(key: Key): Boolean = when (key) {
    Key.F1, Key.F2, Key.F3, Key.F4, Key.F5, Key.F6,
    Key.F7, Key.F8, Key.F9, Key.F10, Key.F11, Key.F12,
    -> true

    else -> false
}

internal fun shortcutKeyName(key: Key): String? = when (key) {
    Key.A -> "A"
    Key.B -> "B"
    Key.C -> "C"
    Key.D -> "D"
    Key.E -> "E"
    Key.F -> "F"
    Key.G -> "G"
    Key.H -> "H"
    Key.I -> "I"
    Key.J -> "J"
    Key.K -> "K"
    Key.L -> "L"
    Key.M -> "M"
    Key.N -> "N"
    Key.O -> "O"
    Key.P -> "P"
    Key.Q -> "Q"
    Key.R -> "R"
    Key.S -> "S"
    Key.T -> "T"
    Key.U -> "U"
    Key.V -> "V"
    Key.W -> "W"
    Key.X -> "X"
    Key.Y -> "Y"
    Key.Z -> "Z"
    Key.Zero -> "0"
    Key.One -> "1"
    Key.Two -> "2"
    Key.Three -> "3"
    Key.Four -> "4"
    Key.Five -> "5"
    Key.Six -> "6"
    Key.Seven -> "7"
    Key.Eight -> "8"
    Key.Nine -> "9"
    Key.F1 -> "F1"
    Key.F2 -> "F2"
    Key.F3 -> "F3"
    Key.F4 -> "F4"
    Key.F5 -> "F5"
    Key.F6 -> "F6"
    Key.F7 -> "F7"
    Key.F8 -> "F8"
    Key.F9 -> "F9"
    Key.F10 -> "F10"
    Key.F11 -> "F11"
    Key.F12 -> "F12"
    Key.Insert -> "Ins"
    Key.Delete -> "Del"
    Key.MoveHome -> "Home"
    Key.MoveEnd -> "End"
    Key.PageUp -> "Page Up"
    Key.PageDown -> "Page Down"
    Key.DirectionUp -> "Up"
    Key.DirectionDown -> "Down"
    Key.DirectionLeft -> "Left"
    Key.DirectionRight -> "Right"
    Key.Minus -> "-"
    Key.Equals -> "="
    Key.LeftBracket -> "["
    Key.RightBracket -> "]"
    Key.Semicolon -> ";"
    Key.Apostrophe -> "'"
    Key.Comma -> ","
    Key.Period -> "."
    Key.Slash -> "/"
    Key.Backslash -> "\\"
    Key.NumPad0 -> "Num 0"
    Key.NumPad1 -> "Num 1"
    Key.NumPad2 -> "Num 2"
    Key.NumPad3 -> "Num 3"
    Key.NumPad4 -> "Num 4"
    Key.NumPad5 -> "Num 5"
    Key.NumPad6 -> "Num 6"
    Key.NumPad7 -> "Num 7"
    Key.NumPad8 -> "Num 8"
    Key.NumPad9 -> "Num 9"
    Key.NumPadAdd -> "Num +"
    Key.NumPadSubtract -> "Num -"
    Key.NumPadMultiply -> "Num *"
    Key.NumPadDivide -> "Num /"
    else -> null
}

/**
 * Formats a [ShortcutKey] using standard Windows 9x modifier order (`Ctrl+Alt+Shift+<Key>`),
 * or returns [emptyLabel] when `null`.
 */
fun formatShortcutKey(
    shortcut: ShortcutKey?,
    emptyLabel: String = "None",
): String {
    if (shortcut == null) return emptyLabel
    val keyLabel = shortcutKeyName(shortcut.key) ?: return emptyLabel
    val parts = buildList {
        if (shortcut.ctrl) add("Ctrl")
        if (shortcut.alt) add("Alt")
        if (shortcut.shift) add("Shift")
        add(keyLabel)
    }
    return parts.joinToString("+")
}

internal fun resolveShortcutKeyCapture(
    key: Key,
    ctrl: Boolean,
    alt: Boolean,
    shift: Boolean,
    fallbackModifiers: ShortcutModifiers = ShortcutModifiers(ctrl = true, alt = true, shift = false),
): ShortcutCaptureResult {
    // Allow dialog/form navigation keys to pass through untouched
    if (key == Key.Tab || key == Key.Escape || key == Key.Enter || key == Key.NumPadEnter) {
        return ShortcutCaptureResult.Ignored
    }
    // Backspace or unmodified Delete clears the current shortcut
    if (key == Key.Backspace || (key == Key.Delete && !ctrl && !alt && !shift)) {
        return ShortcutCaptureResult.Cleared
    }
    // Modifier-only key presses are ignored until a non-modifier key is pressed
    if (shortcutKeyName(key) == null) {
        return ShortcutCaptureResult.Ignored
    }

    val isFunctionKey = isFunctionShortcutKey(key)
    val needsFallback = !isFunctionKey && !ctrl && !alt

    val resolvedCtrl = if (needsFallback) fallbackModifiers.ctrl else ctrl
    val resolvedAlt = if (needsFallback) fallbackModifiers.alt else alt
    val resolvedShift = if (needsFallback) (shift || fallbackModifiers.shift) else shift

    return ShortcutCaptureResult.Captured(
        ShortcutKey(
            key = key,
            ctrl = resolvedCtrl,
            alt = resolvedAlt,
            shift = resolvedShift,
        ),
    )
}

/**
 * Windows 9x shortcut-key (hot-key) input box that captures keyboard combinations and formats
 * them as e.g. `Ctrl+Alt+A`, `Ctrl+Shift+F5`, `F2`, or `None`.
 *
 * Pressing an unmodified non-function key (or `Shift+<key>` alone) automatically applies
 * [fallbackModifiers] (default `Ctrl+Alt`). Pressing `Backspace` or unmodified `Delete` clears
 * the shortcut back to `None`. `Tab`, `Enter`, and `Escape` pass through for dialog navigation.
 */
@Composable
fun ShortcutKeyInput(
    shortcut: ShortcutKey?,
    onShortcutChange: (ShortcutKey?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = LocalContentEnabled.current,
    emptyLabel: String = "None",
    fallbackModifiers: ShortcutModifiers = ShortcutModifiers(ctrl = true, alt = true, shift = false),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val colorScheme = Win9xTheme.colorScheme
    val focusRequester = remember { FocusRequester() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    var contextMenuOffset by remember { mutableStateOf<IntOffset?>(null) }
    val mnemonicRegistry = LocalMnemonicRegistry.current
    val mnemonicSuppressionToken = remember { Any() }

    DisposableEffect(mnemonicRegistry, mnemonicSuppressionToken, isFocused, enabled) {
        if (mnemonicRegistry != null && isFocused && enabled) {
            mnemonicRegistry.suppress(mnemonicSuppressionToken)
        }
        onDispose {
            mnemonicRegistry?.unsuppress(mnemonicSuppressionToken)
        }
    }

    val displayText = formatShortcutKey(shortcut, emptyLabel = emptyLabel)

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .defaultMinSize(minWidth = 100.dp, minHeight = 21.dp)
            .sunkenBorder()
            .background(if (enabled) colorScheme.window else colorScheme.buttonFace)
            .focusRequester(focusRequester)
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        if (event.type == PointerEventType.Press && event.buttons.isPrimaryPressed) {
                            focusRequester.requestFocus()
                        }
                    }
                }
            }
            .win9xContextMenu(
                enabled = enabled,
                onSecondaryPress = { focusRequester.requestFocus() },
                onOpenContextMenu = { offset -> contextMenuOffset = offset },
            )
            .onPreviewKeyEvent { event ->
                if (!enabled || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (
                    val result = resolveShortcutKeyCapture(
                        key = event.key,
                        ctrl = event.isCtrlPressed,
                        alt = event.isAltPressed,
                        shift = event.isShiftPressed,
                        fallbackModifiers = fallbackModifiers,
                    )
                ) {
                    ShortcutCaptureResult.Ignored -> false
                    ShortcutCaptureResult.Cleared -> {
                        onShortcutChange(null)
                        true
                    }

                    is ShortcutCaptureResult.Captured -> {
                        onShortcutChange(result.shortcut)
                        true
                    }
                }
            }
            .padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
        Text(
            text = displayText,
            enabled = enabled,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.then(
                if (isFocused && enabled) {
                    Modifier.drawWithContent {
                        drawContent()
                        val caretX = size.width + 1.dp.toPx()
                        drawLine(
                            color = colorScheme.windowText,
                            start = Offset(caretX, 0f),
                            end = Offset(caretX, size.height),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                } else {
                    Modifier
                },
            ),
        )

        contextMenuOffset?.let { offset ->
            PopupMenu(
                offset = offset,
                onDismissRequested = { contextMenuOffset = null },
                menu = { menuState ->
                    MenuItemLabel(
                        label = "Clear",
                        mnemonic = 'C',
                        enabled = shortcut != null,
                        modifier = Modifier.menuItem("clear"),
                        selected = menuState.selectedItem == "clear",
                        onClick = {
                            onShortcutChange(null)
                            contextMenuOffset = null
                        },
                    )
                },
            )
        }
    }
}
