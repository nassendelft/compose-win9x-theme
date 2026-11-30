package nl.ncaj.theme.win9x

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import kotlin.math.roundToInt

internal fun resolveCheckerBlockPx(sizeBlock: Float): Int =
    sizeBlock.roundToInt().coerceAtLeast(1)

fun Modifier.checkeredBackground(
    color1: Color,
    color2: Color,
    sizeBlock: Float = 1f
): Modifier = drawWithCache {
    val blockPx = resolveCheckerBlockPx(sizeBlock)
    val tileSize = blockPx * 2

    val tileBitmap = ImageBitmap(tileSize, tileSize).also { bitmap ->
        val canvas = Canvas(bitmap)
        val paint1 = Paint().apply { color = color1 }
        val paint2 = Paint().apply { color = color2 }
        val block = blockPx.toFloat()
        val full = tileSize.toFloat()

        canvas.drawRect(Rect(0f, 0f, block, block), paint1)
        canvas.drawRect(Rect(block, 0f, full, block), paint2)
        canvas.drawRect(Rect(0f, block, block, full), paint2)
        canvas.drawRect(Rect(block, block, full, full), paint1)
    }

    val brush = ShaderBrush(
        ImageShader(
            image = tileBitmap,
            tileModeX = TileMode.Repeated,
            tileModeY = TileMode.Repeated,
        )
    )

    onDrawBehind {
        if (size.width > 0f && size.height > 0f) {
            drawRect(brush = brush)
        }
    }
}
