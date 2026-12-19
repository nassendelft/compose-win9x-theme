package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.MnemonicScope
import nl.ncaj.theme.win9x.Win9xMetrics

/**
 * Placement of the command button cluster inside a [DialogBox].
 */
enum class DialogButtonPlacement {
    /** Horizontal button row aligned to the bottom-right corner of the dialog. */
    Bottom,

    /** Vertical button column stacked along the top-right edge of the dialog. */
    Trailing,
}

internal fun formatUnfoldLabel(label: String, unfolded: Boolean): String =
    if (unfolded) "$label <<" else "$label >>"

internal fun handleDialogKeyEvent(
    event: KeyEvent,
    onDefaultAction: (() -> Unit)?,
    onCancel: (() -> Unit)?,
): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    return when (event.key) {
        Key.Escape -> {
            if (onCancel != null) {
                onCancel()
                true
            } else {
                false
            }
        }

        Key.Enter, Key.NumPadEnter -> {
            if (onDefaultAction != null) {
                onDefaultAction()
                true
            } else {
                false
            }
        }

        else -> false
    }
}

/**
 * Displays a modal Windows 9x dialog box.
 *
 * On desktop JVM, opens as a draggable undecorated modal OS dialog owned by the parent window so
 * it can be moved freely across the desktop. On Android and WasmJS, opens in a draggable modal
 * overlay.
 *
 * Uses [WindowStyle.Secondary] chrome (no title icon, minimize, or maximize buttons, with an
 * optional `?` help button), standard `Win9xMetrics.dialogMargin` margins, `Enter`/`Escape`
 * keyboard routing, scoped `Alt+<key>` mnemonics, and optional progressive disclosure via
 * [unfolded] and [unfoldedContent].
 */
@Composable
fun DialogBox(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    closeEnabled: Boolean = true,
    resizable: Boolean = false,
    buttonPlacement: DialogButtonPlacement = DialogButtonPlacement.Bottom,
    buttonsArrangement: Arrangement.Horizontal = Arrangement.spacedBy(
        space = Win9xMetrics.controlSpacing,
        alignment = Alignment.End,
    ),
    minWidth: Dp = 240.dp,
    maxWidth: Dp = Win9xMetrics.secondaryWindowMaxWidth,
    onDefaultAction: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = if (closeEnabled) onDismissRequest else null,
    onHelpRequested: (() -> Unit)? = null,
    unfolded: Boolean = false,
    unfoldedContent: (@Composable ColumnScope.() -> Unit)? = null,
    buttons: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    SecondaryWindowHost(
        title = title,
        onDismissRequest = {
            if (closeEnabled) {
                (onCancel ?: onDismissRequest)()
            }
        },
        modifier = modifier,
        style = WindowStyle.Secondary,
        modal = true,
        isActive = isActive,
        closeEnabled = closeEnabled,
        resizable = resizable,
        onHelpRequested = onHelpRequested,
        onKeyEvent = { event ->
            handleDialogKeyEvent(
                event = event,
                onDefaultAction = onDefaultAction,
                onCancel = onCancel,
            )
        },
        minWidth = minWidth,
        maxWidth = maxWidth,
        minHeight = 80.dp,
    ) {
        DialogBoxBody(
            buttonPlacement = buttonPlacement,
            buttonsArrangement = buttonsArrangement,
            unfolded = unfolded,
            unfoldedContent = unfoldedContent,
            buttons = buttons,
            content = content,
        )
    }
}

/**
 * Inline Windows 9x secondary dialog window frame without a modal overlay wrapper.
 *
 * Useful for previews, embedded layouts, and custom window hosts.
 */
@Composable
fun DialogBoxFrame(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    closeEnabled: Boolean = true,
    buttonPlacement: DialogButtonPlacement = DialogButtonPlacement.Bottom,
    buttonsArrangement: Arrangement.Horizontal = Arrangement.spacedBy(
        space = Win9xMetrics.controlSpacing,
        alignment = Alignment.End,
    ),
    maxWidth: Dp = Win9xMetrics.secondaryWindowMaxWidth,
    onDefaultAction: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = if (closeEnabled) onDismissRequest else null,
    onHelpRequested: (() -> Unit)? = null,
    unfolded: Boolean = false,
    unfoldedContent: (@Composable ColumnScope.() -> Unit)? = null,
    autoFocus: Boolean = false,
    buttons: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dialogFocusRequester = remember { FocusRequester() }
    var allowFallbackFocus by remember { mutableStateOf(false) }
    if (autoFocus) {
        LaunchedEffect(Unit) {
            withFrameNanos { }
            if (!dialogFocusRequester.requestFocus(FocusDirection.Enter)) {
                allowFallbackFocus = true
            }
        }
        LaunchedEffect(allowFallbackFocus) {
            if (allowFallbackFocus) {
                dialogFocusRequester.requestFocus()
            }
        }
    }

    MnemonicScope(
        modifier = modifier
            .widthIn(min = 240.dp, max = maxWidth)
            .width(IntrinsicSize.Max)
            .onFocusChanged { state ->
                if (state.hasFocus && !state.isFocused) {
                    allowFallbackFocus = false
                }
            }
            .focusRequester(dialogFocusRequester)
            .then(if (allowFallbackFocus) Modifier.focusable() else Modifier)
            .onKeyEvent { event ->
                handleDialogKeyEvent(
                    event = event,
                    onDefaultAction = onDefaultAction,
                    onCancel = onCancel,
                )
            },
    ) {
        Window(
            title = title,
            modifier = Modifier.fillMaxWidth(),
            isActive = isActive,
            style = WindowStyle.Secondary,
            fillContentHeight = false,
            minHeight = 80.dp,
            buttons = {
                WindowTitleBarButtons(
                    onCloseClick = { (onCancel ?: onDismissRequest)() },
                    style = WindowStyle.Secondary,
                    closeEnabled = closeEnabled,
                    onHelpClick = onHelpRequested,
                )
            },
        ) {
            DialogBoxBody(
                buttonPlacement = buttonPlacement,
                buttonsArrangement = buttonsArrangement,
                unfolded = unfolded,
                unfoldedContent = unfoldedContent,
                buttons = buttons,
                content = content,
            )
        }
    }
}

/**
 * Standard progressive-disclosure command button that toggles between `"$label >>"` and `"$label <<"`.
 */
@Composable
fun DialogUnfoldButton(
    label: String,
    unfolded: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    mnemonic: Char? = null,
) {
    Button(
        onClick = { onToggle(!unfolded) },
        modifier = modifier,
        enabled = enabled,
        mnemonic = mnemonic,
    ) {
        Text(
            text = formatUnfoldLabel(label = label, unfolded = unfolded),
            mnemonic = mnemonic,
        )
    }
}

@Composable
internal fun DialogBoxBody(
    buttonPlacement: DialogButtonPlacement,
    buttonsArrangement: Arrangement.Horizontal,
    unfolded: Boolean,
    unfoldedContent: (@Composable ColumnScope.() -> Unit)?,
    buttons: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val defaultButtonController = remember { DialogDefaultButtonController() }
    val fillHeight = LocalSecondaryWindowFillHeight.current
    CompositionLocalProvider(
        LocalDialogDefaultButtonController provides defaultButtonController,
        LocalSelectAllTextOnFocus provides true,
    ) {
        Column(
            modifier = (if (fillHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .padding(Win9xMetrics.dialogMargin),
        ) {
            when (buttonPlacement) {
                DialogButtonPlacement.Bottom -> {
                    Column(
                        modifier = if (fillHeight) {
                            Modifier.fillMaxWidth().weight(1f)
                        } else {
                            Modifier.fillMaxWidth()
                        },
                        content = content,
                    )
                    Spacer(Modifier.height(Win9xMetrics.dialogMargin))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = buttonsArrangement,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        buttons()
                    }
                }

                DialogButtonPlacement.Trailing -> {
                    Row(
                        modifier = if (fillHeight) {
                            Modifier.fillMaxWidth().weight(1f)
                        } else {
                            Modifier.fillMaxWidth()
                        },
                        horizontalArrangement = Arrangement.spacedBy(Win9xMetrics.dialogMargin),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            content = content,
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(Win9xMetrics.controlSpacing),
                            horizontalAlignment = Alignment.End,
                        ) {
                            buttons()
                        }
                    }
                }
            }

            if (unfolded && unfoldedContent != null) {
                Spacer(Modifier.height(Win9xMetrics.dialogMargin))
                HorizontalDivider(Modifier.fillMaxWidth())
                Spacer(Modifier.height(Win9xMetrics.dialogMargin))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    content = unfoldedContent,
                )
            }
        }
    }
}
