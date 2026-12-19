package nl.ncaj.theme.win9x.vector

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.DefaultFillType
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

internal object Icons
internal object Backgrounds

/**
 * Adds a vector path to this icon with defaults.
 *
 * @param fillAlpha fill alpha for this path
 * @param strokeAlpha stroke alpha for this path
 * @param pathFillType [PathFillType] for this path
 * @param pathBuilder builder lambda to add commands to this path
 */
internal inline fun ImageVector.Builder.win9xPath(
    fillAlpha: Float = 1f,
    strokeAlpha: Float = 1f,
    pathFillType: PathFillType = DefaultFillType,
    color: Color = Color.Black,
    pathBuilder: PathBuilder.() -> Unit,
) = path(
    fill = SolidColor(color),
    fillAlpha = fillAlpha,
    stroke = null,
    strokeAlpha = strokeAlpha,
    strokeLineWidth = 1f,
    strokeLineCap = StrokeCap.Butt,
    strokeLineJoin = StrokeJoin.Bevel,
    strokeLineMiter = 1f,
    pathFillType = pathFillType,
    pathBuilder = pathBuilder
)

/**
 * Utility delegate to construct an icon with default size information.
 * This is used by generated icons, and should not be used manually.
 *
 * @param name the full name of the generated icon
 * @param autoMirror determines if the vector asset should automatically be mirrored for right to
 * left locales
 * @param size the size of the icon
 * @param block builder lambda to add paths to this vector asset
 */
internal inline fun win9xIcon(
    name: String,
    autoMirror: Boolean = false,
    size: Size = Size(24f, 24f),
    block: ImageVector.Builder.() -> ImageVector.Builder,
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = size.width.dp,
    defaultHeight = size.height.dp,
    viewportWidth = size.width,
    viewportHeight = size.height,
    autoMirror = autoMirror
).block().build()

private data class PixelRun(val x0: Int, val y: Int, val x1: Int)

/**
 * Builds a crisp integer-aligned pixel-art [ImageVector] from an ASCII pixel grid.
 *
 * Transparent pixels use `.` or space (` `). Contiguous horizontal runs of the same palette color
 * are merged into integer-coordinate rectangles grouped by color so icons render sharply at
 * classic 16x16 sizes without fractional-coordinate blur.
 */
internal fun win9xPixelIcon(
    name: String,
    rows: List<String>,
    palette: Map<Char, Color>,
    autoMirror: Boolean = false,
): ImageVector {
    val height = rows.size
    require(height > 0) { "Pixel icon '$name' must have at least one row" }
    val width = rows.first().length
    require(width > 0) { "Pixel icon '$name' must have non-empty rows" }
    rows.forEachIndexed { index, row ->
        require(row.length == width) {
            "Pixel icon '$name' row $index has length ${row.length}, expected $width"
        }
    }

    val runsByColor = LinkedHashMap<Color, MutableList<PixelRun>>()
    for (y in 0 until height) {
        val row = rows[y]
        var x = 0
        while (x < width) {
            val ch = row[x]
            if (ch == '.' || ch == ' ') {
                x++
                continue
            }
            val color = requireNotNull(palette[ch]) {
                "Pixel icon '$name' contains unknown color key '$ch' at ($x, $y)"
            }
            var endX = x + 1
            while (endX < width && row[endX] == ch) {
                endX++
            }
            runsByColor.getOrPut(color) { mutableListOf() }.add(PixelRun(x, y, endX))
            x = endX
        }
    }

    return win9xIcon(
        name = name,
        autoMirror = autoMirror,
        size = Size(width.toFloat(), height.toFloat()),
    ) {
        runsByColor.forEach { (color, runs) ->
            win9xPath(color = color) {
                runs.forEach { run ->
                    val left = run.x0.toFloat()
                    val top = run.y.toFloat()
                    val right = run.x1.toFloat()
                    val bottom = (run.y + 1).toFloat()
                    moveTo(left, top)
                    lineTo(right, top)
                    lineTo(right, bottom)
                    lineTo(left, bottom)
                    close()
                }
            }
        }
        this
    }
}
