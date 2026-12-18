package nl.ncaj.theme.win9x

import androidx.compose.ui.input.pointer.PointerIcon
import java.awt.Cursor
import java.awt.Point
import java.awt.Toolkit
import java.awt.image.BaseMultiResolutionImage
import java.awt.image.BufferedImage

internal actual fun horizontalResizePointerIcon(): PointerIcon =
    PointerIcon(cachedHorizontalResizeCursor)

internal actual fun verticalResizePointerIcon(): PointerIcon =
    PointerIcon(cachedVerticalResizeCursor)

internal actual fun southEastResizePointerIcon(): PointerIcon =
    PointerIcon(cachedNorthWestSouthEastResizeCursor)

internal actual fun northEastResizePointerIcon(): PointerIcon =
    PointerIcon(cachedNorthEastSouthWestResizeCursor)

internal actual fun helpPointerIcon(): PointerIcon =
    PointerIcon(cachedHelpCursor)

private val cachedHorizontalResizeCursor: Cursor by lazy {
    Win9xCursors.horizontalResize.toAwtCursor(Cursor.E_RESIZE_CURSOR)
}

private val cachedVerticalResizeCursor: Cursor by lazy {
    Win9xCursors.verticalResize.toAwtCursor(Cursor.N_RESIZE_CURSOR)
}

private val cachedNorthWestSouthEastResizeCursor: Cursor by lazy {
    Win9xCursors.northWestSouthEastResize.toAwtCursor(Cursor.SE_RESIZE_CURSOR)
}

private val cachedNorthEastSouthWestResizeCursor: Cursor by lazy {
    Win9xCursors.northEastSouthWestResize.toAwtCursor(Cursor.NE_RESIZE_CURSOR)
}

private val cachedHelpCursor: Cursor by lazy {
    Win9xCursors.help.toAwtCursor(Cursor.HAND_CURSOR)
}

private fun Win9xCursorBitmap.toAwtCursor(fallbackType: Int): Cursor = runCatching {
    val toolkit = Toolkit.getDefaultToolkit()
    val img1x = renderScaled(scale = 1)
    val img2x = renderScaled(scale = 2)
    val hotspot = Point(hotspotX, hotspotY)
    runCatching {
        toolkit.createCustomCursor(BaseMultiResolutionImage(img1x, img2x), hotspot, name)
    }.getOrElse {
        toolkit.createCustomCursor(img1x, hotspot, name)
    }
}.getOrElse {
    Cursor(fallbackType)
}

private fun Win9xCursorBitmap.renderScaled(scale: Int): BufferedImage {
    val image = BufferedImage(width * scale, height * scale, BufferedImage.TYPE_INT_ARGB)
    rows.forEachIndexed { y, row ->
        row.forEachIndexed { x, ch ->
            val argb = when (ch) {
                'B' -> 0xFF000000.toInt()
                'W' -> 0xFFFFFFFF.toInt()
                else -> 0
            }
            if (argb != 0) {
                val baseX = x * scale
                val baseY = y * scale
                for (dy in 0 until scale) {
                    for (dx in 0 until scale) {
                        image.setRGB(baseX + dx, baseY + dy, argb)
                    }
                }
            }
        }
    }
    return image
}
