package nl.ncaj.theme.win9x.controls

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.IntOffset

@Composable
expect fun PopupMenu(
    offset: IntOffset = IntOffset.Zero,
    onDismissRequested: () -> Unit,
    menuState: MenuState = remember { MenuState() },
    onMenuBarNavigate: ((Int) -> Unit)? = null,
    anchorAbove: Boolean = false,
    leadingBanner: (@Composable () -> Unit)? = null,
    menu: @Composable MenuScope.(MenuState) -> Unit = {},
)
