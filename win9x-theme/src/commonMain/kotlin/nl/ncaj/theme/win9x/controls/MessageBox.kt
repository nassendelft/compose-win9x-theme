package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.LocalWin9xSoundPlayer
import nl.ncaj.theme.win9x.Win9xMetrics
import nl.ncaj.theme.win9x.Win9xSoundEvent
import nl.ncaj.theme.win9x.vector.Win9xMessageBoxIcons

/**
 * Standard icon types for a Windows 9x [MessageBox].
 */
enum class MessageBoxIcon {
    /** No icon is shown beside the message text. */
    None,

    /** Informational speech-bubble `i` icon. */
    Information,

    /** Yellow triangle `!` warning icon. */
    Warning,

    /** Red stop `X` critical error icon. */
    Critical,
}

/**
 * Standard command button presets for a Windows 9x [MessageBox].
 */
enum class MessageBoxButtons {
    Ok,
    OkCancel,
    YesNo,
    YesNoCancel,
    RetryCancel,
    AbortRetryIgnore,
}

/**
 * Result emitted when the user dismisses a [MessageBox].
 */
enum class MessageBoxResult {
    Ok,
    Cancel,
    Yes,
    No,
    Retry,
    Abort,
    Ignore,
}

/**
 * Resolved button definition for a [MessageBox] preset.
 */
@Immutable
data class MessageBoxButtonSpec(
    val result: MessageBoxResult,
    val label: String,
    val mnemonic: Char? = null,
    val isDefault: Boolean = false,
    val isCancel: Boolean = false,
)

/**
 * Resolves the [MessageBoxButtonSpec] list for a [MessageBoxButtons] preset and optional
 * [defaultButton] override.
 */
fun resolveMessageBoxButtons(
    buttons: MessageBoxButtons,
    defaultButton: MessageBoxResult? = null,
): List<MessageBoxButtonSpec> {
    val base = when (buttons) {
        MessageBoxButtons.Ok -> listOf(
            MessageBoxButtonSpec(
                result = MessageBoxResult.Ok,
                label = "OK",
                isCancel = true,
            )
        )

        MessageBoxButtons.OkCancel -> listOf(
            MessageBoxButtonSpec(result = MessageBoxResult.Ok, label = "OK"),
            MessageBoxButtonSpec(
                result = MessageBoxResult.Cancel,
                label = "Cancel",
                isCancel = true,
            ),
        )

        MessageBoxButtons.YesNo -> listOf(
            MessageBoxButtonSpec(result = MessageBoxResult.Yes, label = "Yes", mnemonic = 'Y'),
            MessageBoxButtonSpec(result = MessageBoxResult.No, label = "No", mnemonic = 'N'),
        )

        MessageBoxButtons.YesNoCancel -> listOf(
            MessageBoxButtonSpec(result = MessageBoxResult.Yes, label = "Yes", mnemonic = 'Y'),
            MessageBoxButtonSpec(result = MessageBoxResult.No, label = "No", mnemonic = 'N'),
            MessageBoxButtonSpec(
                result = MessageBoxResult.Cancel,
                label = "Cancel",
                isCancel = true,
            ),
        )

        MessageBoxButtons.RetryCancel -> listOf(
            MessageBoxButtonSpec(result = MessageBoxResult.Retry, label = "Retry", mnemonic = 'R'),
            MessageBoxButtonSpec(
                result = MessageBoxResult.Cancel,
                label = "Cancel",
                isCancel = true,
            ),
        )

        MessageBoxButtons.AbortRetryIgnore -> listOf(
            MessageBoxButtonSpec(result = MessageBoxResult.Abort, label = "Abort", mnemonic = 'A'),
            MessageBoxButtonSpec(result = MessageBoxResult.Retry, label = "Retry", mnemonic = 'R'),
            MessageBoxButtonSpec(result = MessageBoxResult.Ignore, label = "Ignore", mnemonic = 'I'),
        )
    }

    val effectiveDefault = defaultButton?.takeIf { candidate ->
        base.any { it.result == candidate }
    } ?: base.first().result

    return base.map { spec ->
        spec.copy(isDefault = spec.result == effectiveDefault)
    }
}

/**
 * Returns the [MessageBoxResult] invoked by `Escape` or the title bar `Close` button, or `null`
 * when the button preset does not permit cancellation (such as [MessageBoxButtons.YesNo] or
 * [MessageBoxButtons.AbortRetryIgnore]).
 */
fun resolveMessageBoxCancelResult(buttons: MessageBoxButtons): MessageBoxResult? =
    resolveMessageBoxButtons(buttons).firstOrNull { it.isCancel }?.result

/**
 * Displays a modal Windows 9x message box dialog with an optional standard [icon], concise
 * wrapping [message], and a standard [buttons] preset.
 */
@Composable
fun MessageBox(
    title: String,
    message: String,
    onResult: (MessageBoxResult) -> Unit,
    modifier: Modifier = Modifier,
    icon: MessageBoxIcon = MessageBoxIcon.None,
    buttons: MessageBoxButtons = MessageBoxButtons.Ok,
    defaultButton: MessageBoxResult? = null,
    isActive: Boolean = true,
) {
    val specs = resolveMessageBoxButtons(buttons = buttons, defaultButton = defaultButton)
    val defaultResult = specs.firstOrNull { it.isDefault }?.result
    val cancelResult = resolveMessageBoxCancelResult(buttons)
    val soundPlayer = LocalWin9xSoundPlayer.current

    LaunchedEffect(icon) {
        val event = when (icon) {
            MessageBoxIcon.None -> Win9xSoundEvent.DefaultBeep
            MessageBoxIcon.Information -> Win9xSoundEvent.Information
            MessageBoxIcon.Warning -> Win9xSoundEvent.Warning
            MessageBoxIcon.Critical -> Win9xSoundEvent.Critical
        }
        soundPlayer(event)
    }

    DialogBox(
        title = title,
        onDismissRequest = { cancelResult?.let(onResult) },
        modifier = modifier.widthIn(min = 240.dp, max = Win9xMetrics.secondaryWindowMaxWidth),
        isActive = isActive,
        closeEnabled = cancelResult != null,
        buttonPlacement = DialogButtonPlacement.Bottom,
        buttonsArrangement = Arrangement.spacedBy(
            space = Win9xMetrics.controlSpacing,
            alignment = Alignment.CenterHorizontally,
        ),
        onDefaultAction = defaultResult?.let { result -> { onResult(result) } },
        onCancel = cancelResult?.let { result -> { onResult(result) } },
        buttons = {
            MessageBoxButtonRow(specs = specs, onResult = onResult)
        },
    ) {
        MessageBoxContent(icon = icon, message = message)
    }
}

/**
 * Inline Windows 9x message box frame without a modal overlay wrapper.
 */
@Composable
fun MessageBoxFrame(
    title: String,
    message: String,
    onResult: (MessageBoxResult) -> Unit,
    modifier: Modifier = Modifier,
    icon: MessageBoxIcon = MessageBoxIcon.None,
    buttons: MessageBoxButtons = MessageBoxButtons.Ok,
    defaultButton: MessageBoxResult? = null,
    isActive: Boolean = true,
    autoFocus: Boolean = false,
) {
    val specs = resolveMessageBoxButtons(buttons = buttons, defaultButton = defaultButton)
    val defaultResult = specs.firstOrNull { it.isDefault }?.result
    val cancelResult = resolveMessageBoxCancelResult(buttons)

    DialogBoxFrame(
        title = title,
        onDismissRequest = { cancelResult?.let(onResult) },
        modifier = modifier.widthIn(min = 240.dp, max = Win9xMetrics.secondaryWindowMaxWidth),
        isActive = isActive,
        closeEnabled = cancelResult != null,
        buttonPlacement = DialogButtonPlacement.Bottom,
        buttonsArrangement = Arrangement.spacedBy(
            space = Win9xMetrics.controlSpacing,
            alignment = Alignment.CenterHorizontally,
        ),
        onDefaultAction = defaultResult?.let { result -> { onResult(result) } },
        onCancel = cancelResult?.let { result -> { onResult(result) } },
        autoFocus = autoFocus,
        buttons = {
            MessageBoxButtonRow(specs = specs, onResult = onResult)
        },
    ) {
        MessageBoxContent(icon = icon, message = message)
    }
}

@Composable
internal fun MessageBoxContent(
    icon: MessageBoxIcon,
    message: String,
) {
    val iconVector = when (icon) {
        MessageBoxIcon.None -> null
        MessageBoxIcon.Information -> Win9xMessageBoxIcons.Information
        MessageBoxIcon.Warning -> Win9xMessageBoxIcons.Warning
        MessageBoxIcon.Critical -> Win9xMessageBoxIcons.Critical
    }
    val iconDescription = when (icon) {
        MessageBoxIcon.None -> null
        MessageBoxIcon.Information -> "Information"
        MessageBoxIcon.Warning -> "Warning"
        MessageBoxIcon.Critical -> "Critical error"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconVector != null) {
            Image(
                painter = rememberVectorPainter(iconVector),
                contentDescription = iconDescription,
                modifier = Modifier.size(32.dp),
            )
        }
        Text(
            text = message,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
internal fun MessageBoxButtonRow(
    specs: List<MessageBoxButtonSpec>,
    onResult: (MessageBoxResult) -> Unit,
) {
    specs.forEach { spec ->
        Button(
            onClick = { onResult(spec.result) },
            isDefault = spec.isDefault,
            mnemonic = spec.mnemonic,
        ) {
            Text(
                text = spec.label,
                mnemonic = spec.mnemonic,
            )
        }
    }
}
