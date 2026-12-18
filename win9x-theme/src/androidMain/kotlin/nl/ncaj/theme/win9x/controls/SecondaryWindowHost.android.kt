package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.unit.Dp

@Composable
internal actual fun SecondaryWindowHost(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier,
    style: WindowStyle,
    modal: Boolean,
    isActive: Boolean,
    closeEnabled: Boolean,
    resizable: Boolean,
    alwaysOnTop: Boolean,
    onAlwaysOnTopChange: ((Boolean) -> Unit)?,
    onHelpRequested: (() -> Unit)?,
    onKeyEvent: ((KeyEvent) -> Boolean)?,
    minWidth: Dp,
    maxWidth: Dp,
    minHeight: Dp,
    content: @Composable BoxScope.() -> Unit,
) {
    InWindowSecondaryWindowHost(
        title = title,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        style = style,
        modal = modal,
        isActive = isActive,
        closeEnabled = closeEnabled,
        resizable = resizable,
        alwaysOnTop = alwaysOnTop,
        onAlwaysOnTopChange = onAlwaysOnTopChange,
        onHelpRequested = onHelpRequested,
        onKeyEvent = onKeyEvent,
        minWidth = minWidth,
        maxWidth = maxWidth,
        minHeight = minHeight,
        invertDragOutlineBackdrop = false,
        content = content,
    )
}
