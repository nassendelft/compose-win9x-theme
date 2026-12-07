package nl.ncaj.theme.win9x

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration

/**
 * Formats [text] with an underline on the first character matching [mnemonic] (case-insensitive),
 * following Windows 9x access-key conventions.
 */
fun formatMnemonicText(
    text: String,
    mnemonic: Char?,
): AnnotatedString {
    if (mnemonic == null) return AnnotatedString(text)
    val matchIndex = text.indexOfFirst { it.equals(mnemonic, ignoreCase = true) }
    if (matchIndex < 0) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        addStyle(
            style = SpanStyle(textDecoration = TextDecoration.Underline),
            start = matchIndex,
            end = matchIndex + 1,
        )
    }
}

/**
 * Maps an alphanumeric hardware [Key] to its uppercase mnemonic character, or `null` for non-mnemonic keys.
 */
fun keyToMnemonicChar(key: Key): Char? = when (key) {
    Key.A -> 'A'
    Key.B -> 'B'
    Key.C -> 'C'
    Key.D -> 'D'
    Key.E -> 'E'
    Key.F -> 'F'
    Key.G -> 'G'
    Key.H -> 'H'
    Key.I -> 'I'
    Key.J -> 'J'
    Key.K -> 'K'
    Key.L -> 'L'
    Key.M -> 'M'
    Key.N -> 'N'
    Key.O -> 'O'
    Key.P -> 'P'
    Key.Q -> 'Q'
    Key.R -> 'R'
    Key.S -> 'S'
    Key.T -> 'T'
    Key.U -> 'U'
    Key.V -> 'V'
    Key.W -> 'W'
    Key.X -> 'X'
    Key.Y -> 'Y'
    Key.Z -> 'Z'
    Key.Zero -> '0'
    Key.One -> '1'
    Key.Two -> '2'
    Key.Three -> '3'
    Key.Four -> '4'
    Key.Five -> '5'
    Key.Six -> '6'
    Key.Seven -> '7'
    Key.Eight -> '8'
    Key.Nine -> '9'
    else -> null
}

/**
 * Holds registered access-key (mnemonic) handlers for a scoped window, dialog, or menu.
 */
@Stable
class MnemonicRegistry {
    private data class Entry(
        val key: Char,
        val enabled: Boolean,
        val onTrigger: () -> Unit,
    )

    private val entries = LinkedHashMap<Any, Entry>()
    private val suppressionTokens = LinkedHashSet<Any>()

    val isSuppressed: Boolean
        get() = suppressionTokens.isNotEmpty()

    fun suppress(token: Any) {
        suppressionTokens.add(token)
    }

    fun unsuppress(token: Any) {
        suppressionTokens.remove(token)
    }

    fun register(
        token: Any,
        mnemonic: Char,
        enabled: Boolean = true,
        onTrigger: () -> Unit,
    ) {
        entries[token] = Entry(
            key = mnemonic.uppercaseChar(),
            enabled = enabled,
            onTrigger = onTrigger,
        )
    }

    fun unregister(token: Any) {
        entries.remove(token)
    }

    fun dispatch(character: Char): Boolean {
        if (isSuppressed) return false
        val target = character.uppercaseChar()
        val match = entries.values.firstOrNull { it.enabled && it.key == target } ?: return false
        match.onTrigger()
        return true
    }
}

val LocalMnemonicRegistry = compositionLocalOf<MnemonicRegistry?> { null }

internal fun handleMnemonicKeyEvent(
    event: KeyEvent,
    registry: MnemonicRegistry,
    allowUnmodifiedKey: Boolean,
): Boolean {
    if (registry.isSuppressed) return false
    if (event.type != KeyEventType.KeyDown) return false
    if (event.isCtrlPressed || event.isMetaPressed) return false
    if (!allowUnmodifiedKey && (!event.isAltPressed || event.isShiftPressed)) return false
    val mnemonicChar = keyToMnemonicChar(event.key) ?: return false
    return registry.dispatch(mnemonicChar)
}

/**
 * Provides a scoped [MnemonicRegistry] to its content and dispatches `Alt+<Key>` (and optionally
 * unmodified `<Key>`, e.g., inside open menus) on `KeyDown`.
 */
@Composable
fun MnemonicScope(
    modifier: Modifier = Modifier,
    allowUnmodifiedKey: Boolean = false,
    registry: MnemonicRegistry = remember { MnemonicRegistry() },
    content: @Composable BoxScope.() -> Unit,
) {
    CompositionLocalProvider(LocalMnemonicRegistry provides registry) {
        Box(
            modifier = modifier.onPreviewKeyEvent { event ->
                handleMnemonicKeyEvent(event, registry, allowUnmodifiedKey)
            },
            content = content,
        )
    }
}

/**
 * Registers [mnemonic] with the nearest enclosing [MnemonicScope] while composed.
 */
@Composable
fun RegisterMnemonic(
    mnemonic: Char?,
    enabled: Boolean = true,
    onTrigger: () -> Unit,
) {
    val registry = LocalMnemonicRegistry.current ?: return
    if (mnemonic == null) return
    val token = remember { Any() }
    val currentOnTrigger by rememberUpdatedState(onTrigger)

    DisposableEffect(registry, token, mnemonic, enabled) {
        registry.register(
            token = token,
            mnemonic = mnemonic,
            enabled = enabled,
            onTrigger = { currentOnTrigger() },
        )
        onDispose { registry.unregister(token) }
    }
}
