package nl.ncaj.theme.win9x.vector

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

internal enum class SliderThumbShape {
    PointDown,
    PointUp,
    PointRight,
    PointLeft,
    HorizontalRectangle,
    VerticalRectangle,
}

internal fun Icons.sliderThumb(
    shape: SliderThumbShape,
    highlightColor: Color,
    faceColor: Color,
    shadowColor: Color,
    frameColor: Color,
    ditherColor: Color? = null,
): ImageVector = when (shape) {
    SliderThumbShape.PointDown -> pointDownThumb(highlightColor, faceColor, shadowColor, frameColor, ditherColor)
    SliderThumbShape.PointUp -> pointUpThumb(highlightColor, faceColor, shadowColor, frameColor, ditherColor)
    SliderThumbShape.PointRight -> pointRightThumb(highlightColor, faceColor, shadowColor, frameColor, ditherColor)
    SliderThumbShape.PointLeft -> pointLeftThumb(highlightColor, faceColor, shadowColor, frameColor, ditherColor)
    SliderThumbShape.HorizontalRectangle -> rectangleThumb(
        11f,
        21f,
        highlightColor,
        faceColor,
        shadowColor,
        frameColor,
        ditherColor,
    )

    SliderThumbShape.VerticalRectangle -> rectangleThumb(
        21f,
        11f,
        highlightColor,
        faceColor,
        shadowColor,
        frameColor,
        ditherColor,
    )
}

private fun ImageVector.Builder.addDitherPath(
    ditherColor: Color?,
    width: Int,
    height: Int,
    isInside: (x: Int, y: Int) -> Boolean,
) {
    if (ditherColor == null) return
    win9xPath(color = ditherColor) {
        for (y in 1 until (height - 1)) {
            for (x in 1 until (width - 1)) {
                if ((x + y) % 2 == 1 && isInside(x, y)) {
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

private fun pointDownThumb(
    highlightColor: Color,
    faceColor: Color,
    shadowColor: Color,
    frameColor: Color,
    ditherColor: Color?,
): ImageVector = win9xIcon(
    name = "SliderThumbPointDown",
    size = Size(11f, 21f),
) {
    win9xPath(color = highlightColor) {
        moveTo(0f, 0f)
        verticalLineToRelative(16f)
        horizontalLineToRelative(2f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(2f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(-1f)
        horizontalLineTo(3f)
        verticalLineToRelative(-2f)
        horizontalLineTo(1f)
        verticalLineTo(1f)
        horizontalLineToRelative(9f)
        verticalLineTo(0f)
        close()
    }

    win9xPath(color = faceColor) {
        moveTo(1f, 1f)
        verticalLineToRelative(15f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(2f)
        verticalLineToRelative(-1f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(-1f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(-1f)
        horizontalLineToRelative(1f)
        verticalLineTo(1f)
        close()
    }

    addDitherPath(ditherColor, width = 11, height = 21) { x, y ->
        (y in 1..15 && x in 1..8) ||
            (y == 16 && x in 2..7) ||
            (y == 17 && x in 3..6) ||
            (y == 18 && x in 4..5)
    }

    win9xPath(color = shadowColor) {
        moveTo(9f, 1f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(15f)
        horizontalLineTo(8f)
        verticalLineToRelative(2f)
        horizontalLineTo(6f)
        verticalLineToRelative(2f)
        horizontalLineTo(5f)
        verticalLineToRelative(-1f)
        horizontalLineToRelative(2f)
        verticalLineToRelative(-2f)
        horizontalLineToRelative(2f)
        close()
    }

    win9xPath(color = frameColor) {
        moveTo(10f, 0f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(16f)
        horizontalLineTo(9f)
        verticalLineToRelative(2f)
        horizontalLineTo(7f)
        verticalLineToRelative(2f)
        horizontalLineTo(5f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(-2f)
        horizontalLineToRelative(2f)
        verticalLineToRelative(-2f)
        horizontalLineToRelative(2f)
        close()
    }
}

private fun pointUpThumb(
    highlightColor: Color,
    faceColor: Color,
    shadowColor: Color,
    frameColor: Color,
    ditherColor: Color?,
): ImageVector = win9xIcon(
    name = "SliderThumbPointUp",
    size = Size(11f, 21f),
) {
    win9xPath(color = highlightColor) {
        moveTo(5f, 0f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(1f)
        horizontalLineTo(4f)
        verticalLineToRelative(2f)
        horizontalLineTo(2f)
        verticalLineToRelative(2f)
        horizontalLineTo(1f)
        verticalLineTo(20f)
        horizontalLineTo(0f)
        verticalLineTo(5f)
        horizontalLineToRelative(2f)
        verticalLineTo(3f)
        horizontalLineToRelative(2f)
        verticalLineTo(1f)
        horizontalLineToRelative(1f)
        close()
    }

    win9xPath(color = faceColor) {
        moveTo(5f, 1f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(15f)
        horizontalLineTo(1f)
        verticalLineTo(5f)
        horizontalLineToRelative(1f)
        verticalLineTo(4f)
        horizontalLineToRelative(1f)
        verticalLineTo(3f)
        horizontalLineToRelative(1f)
        verticalLineTo(2f)
        horizontalLineToRelative(1f)
        close()
    }

    addDitherPath(ditherColor, width = 11, height = 21) { x, y ->
        (y in 5..18 && x in 1..8) ||
            (y == 4 && x in 2..8) ||
            (y == 3 && x in 3..7) ||
            (y == 2 && x in 4..6) ||
            (y == 1 && x == 5)
    }

    win9xPath(color = shadowColor) {
        moveTo(6f, 1f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(2f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(1f)
        verticalLineTo(20f)
        horizontalLineTo(1f)
        verticalLineTo(19f)
        horizontalLineTo(9f)
        verticalLineTo(5f)
        horizontalLineTo(7f)
        verticalLineTo(3f)
        horizontalLineTo(6f)
        close()
    }

    win9xPath(color = frameColor) {
        moveTo(6f, 0f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(2f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(2f)
        verticalLineTo(21f)
        horizontalLineTo(0f)
        verticalLineTo(20f)
        horizontalLineTo(10f)
        verticalLineTo(5f)
        horizontalLineTo(8f)
        verticalLineTo(3f)
        horizontalLineTo(6f)
        close()
    }
}

private fun pointRightThumb(
    highlightColor: Color,
    faceColor: Color,
    shadowColor: Color,
    frameColor: Color,
    ditherColor: Color?,
): ImageVector = win9xIcon(
    name = "SliderThumbPointRight",
    size = Size(21f, 11f),
) {
    win9xPath(color = highlightColor) {
        moveTo(0f, 0f)
        horizontalLineToRelative(16f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(2f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(2f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(-1f)
        verticalLineTo(3f)
        horizontalLineToRelative(-2f)
        verticalLineTo(1f)
        horizontalLineTo(1f)
        verticalLineToRelative(9f)
        horizontalLineTo(0f)
        close()
    }

    win9xPath(color = faceColor) {
        moveTo(1f, 1f)
        horizontalLineToRelative(15f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(-1f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(-1f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(-1f)
        verticalLineToRelative(1f)
        horizontalLineTo(1f)
        close()
    }

    addDitherPath(ditherColor, width = 21, height = 11) { x, y ->
        (x in 1..15 && y in 1..8) ||
            (x == 16 && y in 2..7) ||
            (x == 17 && y in 3..6) ||
            (x == 18 && y in 4..5)
    }

    win9xPath(color = shadowColor) {
        moveTo(1f, 9f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(15f)
        verticalLineTo(8f)
        horizontalLineToRelative(2f)
        verticalLineTo(6f)
        horizontalLineToRelative(2f)
        verticalLineTo(5f)
        horizontalLineToRelative(-1f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(-2f)
        verticalLineToRelative(2f)
        close()
    }

    win9xPath(color = frameColor) {
        moveTo(0f, 10f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(16f)
        verticalLineTo(9f)
        horizontalLineToRelative(2f)
        verticalLineTo(7f)
        horizontalLineToRelative(2f)
        verticalLineTo(5f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(-2f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(-2f)
        verticalLineToRelative(2f)
        close()
    }
}

private fun pointLeftThumb(
    highlightColor: Color,
    faceColor: Color,
    shadowColor: Color,
    frameColor: Color,
    ditherColor: Color?,
): ImageVector = win9xIcon(
    name = "SliderThumbPointLeft",
    size = Size(21f, 11f),
) {
    win9xPath(color = highlightColor) {
        moveTo(0f, 5f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(1f)
        verticalLineTo(4f)
        horizontalLineToRelative(2f)
        verticalLineTo(2f)
        horizontalLineToRelative(2f)
        verticalLineTo(1f)
        horizontalLineTo(20f)
        verticalLineTo(0f)
        horizontalLineTo(5f)
        verticalLineToRelative(2f)
        horizontalLineTo(3f)
        verticalLineToRelative(2f)
        horizontalLineTo(1f)
        verticalLineToRelative(1f)
        close()
    }

    win9xPath(color = faceColor) {
        moveTo(1f, 5f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(1f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(15f)
        verticalLineTo(1f)
        horizontalLineTo(5f)
        verticalLineToRelative(1f)
        horizontalLineTo(4f)
        verticalLineToRelative(1f)
        horizontalLineTo(3f)
        verticalLineToRelative(1f)
        horizontalLineTo(2f)
        verticalLineToRelative(1f)
        close()
    }

    addDitherPath(ditherColor, width = 21, height = 11) { x, y ->
        (x in 5..18 && y in 1..8) ||
            (x == 4 && y in 2..8) ||
            (x == 3 && y in 3..7) ||
            (x == 2 && y in 4..6) ||
            (x == 1 && y == 5)
    }

    win9xPath(color = shadowColor) {
        moveTo(1f, 6f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(2f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(2f)
        verticalLineToRelative(1f)
        horizontalLineTo(20f)
        verticalLineTo(1f)
        horizontalLineTo(19f)
        verticalLineTo(9f)
        horizontalLineTo(5f)
        verticalLineTo(7f)
        horizontalLineTo(3f)
        verticalLineTo(6f)
        close()
    }

    win9xPath(color = frameColor) {
        moveTo(0f, 6f)
        verticalLineToRelative(1f)
        horizontalLineToRelative(2f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(2f)
        verticalLineToRelative(2f)
        horizontalLineTo(21f)
        verticalLineTo(0f)
        horizontalLineTo(20f)
        verticalLineTo(10f)
        horizontalLineTo(5f)
        verticalLineTo(8f)
        horizontalLineTo(3f)
        verticalLineTo(6f)
        close()
    }
}

private fun rectangleThumb(
    width: Float,
    height: Float,
    highlightColor: Color,
    faceColor: Color,
    shadowColor: Color,
    frameColor: Color,
    ditherColor: Color?,
): ImageVector = win9xIcon(
    name = "SliderThumbRect_${width.toInt()}x${height.toInt()}",
    size = Size(width, height),
) {
    win9xPath(color = faceColor) {
        moveTo(1f, 1f)
        horizontalLineTo(width - 2f)
        verticalLineTo(height - 2f)
        horizontalLineTo(1f)
        close()
    }

    addDitherPath(ditherColor, width = width.toInt(), height = height.toInt()) { x, y ->
        x in 1 until (width.toInt() - 2) && y in 1 until (height.toInt() - 2)
    }

    win9xPath(color = highlightColor) {
        moveTo(0f, 0f)
        horizontalLineTo(width - 1f)
        verticalLineTo(1f)
        horizontalLineTo(1f)
        verticalLineTo(height - 1f)
        horizontalLineTo(0f)
        close()
    }

    win9xPath(color = shadowColor) {
        moveTo(width - 2f, 1f)
        horizontalLineTo(width - 1f)
        verticalLineTo(height - 1f)
        horizontalLineTo(1f)
        verticalLineTo(height - 2f)
        horizontalLineTo(width - 2f)
        close()
    }

    win9xPath(color = frameColor) {
        moveTo(width - 1f, 0f)
        horizontalLineTo(width)
        verticalLineTo(height)
        horizontalLineTo(0f)
        verticalLineTo(height - 1f)
        horizontalLineTo(width - 1f)
        close()
    }
}
