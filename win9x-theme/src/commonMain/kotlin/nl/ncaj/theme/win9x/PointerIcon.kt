package nl.ncaj.theme.win9x

import androidx.compose.ui.input.pointer.PointerIcon
import nl.ncaj.theme.win9x.controls.WindowResizeEdge

internal expect fun horizontalResizePointerIcon(): PointerIcon

internal expect fun verticalResizePointerIcon(): PointerIcon

internal expect fun southEastResizePointerIcon(): PointerIcon

internal expect fun northEastResizePointerIcon(): PointerIcon

internal expect fun helpPointerIcon(): PointerIcon

internal fun resizePointerIcon(edge: WindowResizeEdge?): PointerIcon = when (edge) {
    WindowResizeEdge.North, WindowResizeEdge.South -> verticalResizePointerIcon()
    WindowResizeEdge.East, WindowResizeEdge.West -> horizontalResizePointerIcon()
    WindowResizeEdge.NorthWest, WindowResizeEdge.SouthEast -> southEastResizePointerIcon()
    WindowResizeEdge.NorthEast, WindowResizeEdge.SouthWest -> northEastResizePointerIcon()
    null -> PointerIcon.Default
}
