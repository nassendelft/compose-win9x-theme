package nl.ncaj.theme.win9x

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.fromKeyword

@OptIn(ExperimentalComposeUiApi::class)
private val cachedHorizontalResizePointerIcon: PointerIcon by lazy {
    PointerIcon.fromKeyword(Win9xCursors.horizontalResize.toCssCursorValue("ew-resize"))
}

@OptIn(ExperimentalComposeUiApi::class)
private val cachedVerticalResizePointerIcon: PointerIcon by lazy {
    PointerIcon.fromKeyword(Win9xCursors.verticalResize.toCssCursorValue("ns-resize"))
}

@OptIn(ExperimentalComposeUiApi::class)
private val cachedNorthWestSouthEastResizePointerIcon: PointerIcon by lazy {
    PointerIcon.fromKeyword(Win9xCursors.northWestSouthEastResize.toCssCursorValue("nwse-resize"))
}

@OptIn(ExperimentalComposeUiApi::class)
private val cachedNorthEastSouthWestResizePointerIcon: PointerIcon by lazy {
    PointerIcon.fromKeyword(Win9xCursors.northEastSouthWestResize.toCssCursorValue("nesw-resize"))
}

@OptIn(ExperimentalComposeUiApi::class)
private val cachedHelpPointerIcon: PointerIcon by lazy {
    PointerIcon.fromKeyword(Win9xCursors.help.toCssCursorValue("help"))
}

internal actual fun horizontalResizePointerIcon(): PointerIcon =
    cachedHorizontalResizePointerIcon

internal actual fun verticalResizePointerIcon(): PointerIcon =
    cachedVerticalResizePointerIcon

internal actual fun southEastResizePointerIcon(): PointerIcon =
    cachedNorthWestSouthEastResizePointerIcon

internal actual fun northEastResizePointerIcon(): PointerIcon =
    cachedNorthEastSouthWestResizePointerIcon

internal actual fun helpPointerIcon(): PointerIcon =
    cachedHelpPointerIcon
