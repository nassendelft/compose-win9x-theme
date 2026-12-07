package nl.ncaj.theme.win9x

import androidx.compose.ui.input.pointer.PointerIcon
import java.awt.Cursor

internal actual fun horizontalResizePointerIcon(): PointerIcon =
    PointerIcon(Cursor(Cursor.E_RESIZE_CURSOR))
