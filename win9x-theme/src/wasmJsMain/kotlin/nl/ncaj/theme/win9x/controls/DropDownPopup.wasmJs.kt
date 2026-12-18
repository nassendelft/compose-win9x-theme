package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.win9xPointerHoverIcon

@Composable
internal actual fun DropDownPopup(
    anchorPositionInWindow: IntOffset,
    anchorWidthPx: Int,
    anchorHeightPx: Int,
    maxPopupHeightPx: Int,
    focusable: Boolean,
    onDismissRequest: () -> Unit,
    onPreviewKeyEvent: (KeyEvent) -> Boolean,
    content: @Composable () -> Unit,
) {
    val widthDp = with(LocalDensity.current) { anchorWidthPx.toDp() }
    Popup(
        offset = IntOffset(0, anchorHeightPx),
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = focusable),
    ) {
        Box(
            modifier = Modifier
                .win9xPointerHoverIcon(Win9xTheme.pointerScheme.arrow)
                .width(widthDp)
                .onPreviewKeyEvent(onPreviewKeyEvent),
        ) {
            content()
        }
    }
}
