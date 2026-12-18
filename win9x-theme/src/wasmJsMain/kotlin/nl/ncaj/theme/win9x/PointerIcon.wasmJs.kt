package nl.ncaj.theme.win9x

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.fromKeyword

@OptIn(ExperimentalComposeUiApi::class)
internal actual fun horizontalResizePointerIcon(): PointerIcon = PointerIcon.fromKeyword("ew-resize")

@OptIn(ExperimentalComposeUiApi::class)
internal actual fun verticalResizePointerIcon(): PointerIcon = PointerIcon.fromKeyword("ns-resize")

@OptIn(ExperimentalComposeUiApi::class)
internal actual fun southEastResizePointerIcon(): PointerIcon = PointerIcon.fromKeyword("nwse-resize")

@OptIn(ExperimentalComposeUiApi::class)
internal actual fun northEastResizePointerIcon(): PointerIcon = PointerIcon.fromKeyword("nesw-resize")

@OptIn(ExperimentalComposeUiApi::class)
internal actual fun helpPointerIcon(): PointerIcon = PointerIcon.fromKeyword("help")
