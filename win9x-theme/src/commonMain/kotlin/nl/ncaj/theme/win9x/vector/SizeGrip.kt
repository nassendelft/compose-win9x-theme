package nl.ncaj.theme.win9x.vector

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

internal fun Icons.sizeGrip(
    highlightColor: Color,
    shadowColor: Color,
): ImageVector = win9xIcon(
    name = "SizeGrip",
    size = Size(12f, 12f),
) {
    val highlightDiagonals = intArrayOf(11, 15, 19)
    val shadowDiagonals = intArrayOf(12, 13, 16, 17, 20, 21)

    win9xPath(color = highlightColor) {
        for (diagonal in highlightDiagonals) {
            for (x in 0..11) {
                val y = diagonal - x
                if (y in 0..11) {
                    moveTo(x.toFloat(), y.toFloat())
                    horizontalLineToRelative(1f)
                    verticalLineToRelative(1f)
                    horizontalLineToRelative(-1f)
                    close()
                }
            }
        }
    }

    win9xPath(color = shadowColor) {
        for (diagonal in shadowDiagonals) {
            for (x in 0..11) {
                val y = diagonal - x
                if (y in 0..11) {
                    moveTo(x.toFloat(), y.toFloat())
                    horizontalLineToRelative(1f)
                    verticalLineToRelative(1f)
                    horizontalLineToRelative(-1f)
                    close()
                }
            }
        }
    }
}
