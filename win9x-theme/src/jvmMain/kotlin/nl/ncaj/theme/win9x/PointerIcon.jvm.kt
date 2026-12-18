package nl.ncaj.theme.win9x

import androidx.compose.ui.input.pointer.PointerIcon
import java.awt.Color
import java.awt.Cursor
import java.awt.Font
import java.awt.Point
import java.awt.Polygon
import java.awt.Toolkit
import java.awt.image.BufferedImage

internal actual fun horizontalResizePointerIcon(): PointerIcon =
    PointerIcon(Cursor(Cursor.E_RESIZE_CURSOR))

internal actual fun verticalResizePointerIcon(): PointerIcon =
    PointerIcon(Cursor(Cursor.N_RESIZE_CURSOR))

internal actual fun southEastResizePointerIcon(): PointerIcon =
    PointerIcon(Cursor(Cursor.SE_RESIZE_CURSOR))

internal actual fun northEastResizePointerIcon(): PointerIcon =
    PointerIcon(Cursor(Cursor.NE_RESIZE_CURSOR))

private val cachedHelpCursor: Cursor by lazy {
    runCatching {
        val image = BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB)
        val g = image.createGraphics()
        try {
            // Classic Windows 9x white-filled, black-outlined arrow pointer at hotspot (0, 0).
            val arrowX = intArrayOf(0, 0, 3, 6, 8, 5, 10)
            val arrowY = intArrayOf(0, 14, 11, 16, 15, 10, 10)
            val arrow = Polygon(arrowX, arrowY, arrowX.size)
            g.color = Color.WHITE
            g.fillPolygon(arrow)
            g.color = Color.BLACK
            g.drawPolygon(arrow)

            // Crisp bold "?" badge beside the pointer.
            g.font = Font(Font.SANS_SERIF, Font.BOLD, 13)
            g.color = Color.WHITE
            g.drawString("?", 12, 14)
            g.drawString("?", 14, 14)
            g.drawString("?", 13, 13)
            g.drawString("?", 13, 15)
            g.color = Color.BLACK
            g.drawString("?", 13, 14)
        } finally {
            g.dispose()
        }
        Toolkit.getDefaultToolkit().createCustomCursor(image, Point(0, 0), "Win9xHelp")
    }.getOrElse {
        Cursor(Cursor.HAND_CURSOR)
    }
}

internal actual fun helpPointerIcon(): PointerIcon = PointerIcon(cachedHelpCursor)
