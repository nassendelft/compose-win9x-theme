package nl.ncaj.theme.win9x

import androidx.compose.ui.input.pointer.PointerIcon
import java.awt.Cursor

internal actual fun horizontalResizePointerIcon(): PointerIcon =
    PointerIcon(Cursor(Cursor.E_RESIZE_CURSOR))

internal actual fun verticalResizePointerIcon(): PointerIcon =
    PointerIcon(Cursor(Cursor.N_RESIZE_CURSOR))

internal actual fun southEastResizePointerIcon(): PointerIcon =
    PointerIcon(Cursor(Cursor.SE_RESIZE_CURSOR))
