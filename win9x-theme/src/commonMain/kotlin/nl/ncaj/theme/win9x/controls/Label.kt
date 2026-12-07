package nl.ncaj.theme.win9x.controls

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.text.style.TextOverflow
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.RegisterMnemonic

/**
 * Non-focusable Windows 9x static text label with optional access-key ([mnemonic]) underlining
 * and `Alt+<key>` focus transfer to a linked [targetFocusRequester].
 */
@Composable
fun Label(
    text: String,
    modifier: Modifier = Modifier,
    mnemonic: Char? = null,
    enabled: Boolean = LocalContentEnabled.current,
    targetFocusRequester: FocusRequester? = null,
    onMnemonicActivated: (() -> Unit)? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
) {
    val canActivate = enabled && (targetFocusRequester != null || onMnemonicActivated != null)
    RegisterMnemonic(
        mnemonic = mnemonic,
        enabled = canActivate,
    ) {
        targetFocusRequester?.let { requester ->
            runCatching { requester.requestFocus() }
        }
        onMnemonicActivated?.invoke()
    }

    Text(
        text = text,
        modifier = modifier.focusProperties { canFocus = false },
        enabled = enabled,
        mnemonic = mnemonic,
        maxLines = maxLines,
        overflow = overflow,
        softWrap = softWrap,
    )
}
