package nl.ncaj.theme.win9x.controls

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import nl.ncaj.theme.win9x.ClampedContextMenuPositionProvider

@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun PopupMenu(
    offset: IntOffset,
    onDismissRequested: () -> Unit,
    menuState: MenuState,
    onMenuBarNavigate: ((Int) -> Unit)?,
    menu: @Composable MenuScope.(MenuState) -> Unit,
) {
    val positionProvider = remember(offset) { ClampedContextMenuPositionProvider(offset) }
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequested,
        content = {
            Menu(
                state = menuState,
                onDismissRequested = onDismissRequested,
                onMenuBarNavigate = onMenuBarNavigate,
                requestFocusOnAppear = true,
                content = menu,
            )
        },
        properties = PopupProperties(
            focusable = true,
            usePlatformDefaultWidth = false,
        ),
    )
}
