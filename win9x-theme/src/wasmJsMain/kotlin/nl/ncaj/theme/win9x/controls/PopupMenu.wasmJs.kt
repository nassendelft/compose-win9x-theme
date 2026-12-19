package nl.ncaj.theme.win9x.controls

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
    anchorAbove: Boolean,
    leadingBanner: (@Composable () -> Unit)?,
    menu: @Composable MenuScope.(MenuState) -> Unit,
) {
    val viewportContext = remember(offset) { MenuViewportContext() }
    val positionProvider = remember(offset, viewportContext, anchorAbove) {
        ClampedContextMenuPositionProvider(offset, viewportContext, anchorAbove = anchorAbove)
    }
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequested,
        content = {
            CompositionLocalProvider(LocalMenuViewportContext provides viewportContext) {
                Menu(
                    state = menuState,
                    onDismissRequested = onDismissRequested,
                    onMenuBarNavigate = onMenuBarNavigate,
                    requestFocusOnAppear = true,
                    leadingBanner = leadingBanner,
                    content = menu,
                )
            }
        },
        properties = PopupProperties(
            focusable = true,
            usePlatformDefaultWidth = false,
        ),
    )
}
