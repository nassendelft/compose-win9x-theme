package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.min
import kotlin.math.roundToInt

/** Win9x `SM_CXSIZEFRAME` / `SM_CYSIZEFRAME` thickness for resizable (`WS_THICKFRAME`) windows. */
internal val ThickDragOutlineThickness: Dp = 4.dp

/** Win9x `SM_CXBORDER` / `SM_CYBORDER` thickness for non-resizable windows and dialogs. */
internal val ThinDragOutlineThickness: Dp = 1.dp

/**
 * Draws the classic Windows 9x halftone drag/resize outline rectangle at [bounds] within a
 * full-viewport container.
 *
 * When [invertBackdrop] is `true`, uses [BlendMode.Difference] with a dp-scaled 50% halftone
 * white/transparent checkerboard to replicate Win32 `PatBlt(..., PATINVERT)` XOR inversion
 * against the underlying desktop and windows. Because the overlay covers the viewport from
 * `(0, 0)`, the checkerboard stays aligned to the viewport grid while dragging.
 */
@Composable
internal fun WindowDragOutlineOverlay(
    bounds: WindowBounds,
    modifier: Modifier = Modifier,
    resizable: Boolean = true,
    invertBackdrop: Boolean = true,
) {
    val brush = rememberDragOutlineBrush(invertBackdrop = invertBackdrop)
    val borderThicknessDp = if (resizable) ThickDragOutlineThickness else ThinDragOutlineThickness
    val blendMode = if (invertBackdrop) BlendMode.Difference else BlendMode.SrcOver

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val left = bounds.x.toPx().roundToInt().toFloat()
                val top = bounds.y.toPx().roundToInt().toFloat()
                val width = bounds.width.toPx().roundToInt().toFloat()
                val height = bounds.height.toPx().roundToInt().toFloat()
                drawDragOutlineRect(
                    left = left,
                    top = top,
                    width = width,
                    height = height,
                    thicknessPx = borderThicknessDp.toPx().roundToInt().toFloat(),
                    brush = brush,
                    blendMode = blendMode,
                )
            },
    )
}

/**
 * Draws a hollow Windows 9x halftone drag/resize border filling the composable's own bounds.
 */
@Composable
internal fun WindowDragOutlineBox(
    modifier: Modifier = Modifier,
    resizable: Boolean = true,
    invertBackdrop: Boolean = true,
) {
    val brush = rememberDragOutlineBrush(invertBackdrop = invertBackdrop)
    val borderThicknessDp = if (resizable) ThickDragOutlineThickness else ThinDragOutlineThickness
    val blendMode = if (invertBackdrop) BlendMode.Difference else BlendMode.SrcOver

    Spacer(
        modifier = modifier.drawBehind {
            drawDragOutlineRect(
                left = 0f,
                top = 0f,
                width = size.width,
                height = size.height,
                thicknessPx = borderThicknessDp.toPx().roundToInt().toFloat(),
                brush = brush,
                blendMode = blendMode,
            )
        },
    )
}

@Composable
private fun rememberDragOutlineBrush(invertBackdrop: Boolean): ShaderBrush {
    val density = LocalDensity.current
    val cellPx = with(density) { 1.dp.toPx().roundToInt().coerceAtLeast(1) }
    return remember(cellPx, invertBackdrop) {
        val tileSize = cellPx * 2
        val cell = cellPx.toFloat()
        val tile = tileSize.toFloat()
        val tileBitmap = ImageBitmap(tileSize, tileSize).also { bitmap ->
            val canvas = Canvas(bitmap)
            if (invertBackdrop) {
                val invertPaint = Paint().apply {
                    color = Color.White
                    isAntiAlias = false
                }
                canvas.drawRect(Rect(0f, 0f, cell, cell), invertPaint)
                canvas.drawRect(Rect(cell, cell, tile, tile), invertPaint)
            } else {
                val black = Paint().apply {
                    color = Color.Black
                    isAntiAlias = false
                }
                val white = Paint().apply {
                    color = Color.White
                    isAntiAlias = false
                }
                canvas.drawRect(Rect(0f, 0f, cell, cell), black)
                canvas.drawRect(Rect(cell, 0f, tile, cell), white)
                canvas.drawRect(Rect(0f, cell, cell, tile), white)
                canvas.drawRect(Rect(cell, cell, tile, tile), black)
            }
        }
        ShaderBrush(
            ImageShader(
                image = tileBitmap,
                tileModeX = TileMode.Repeated,
                tileModeY = TileMode.Repeated,
            ),
        )
    }
}

/**
 * Draws four strictly non-overlapping strips so corners are never double-inverted under
 * [BlendMode.Difference].
 */
private fun DrawScope.drawDragOutlineRect(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    thicknessPx: Float,
    brush: ShaderBrush,
    blendMode: BlendMode,
) {
    if ((width <= 0f) || (height <= 0f)) return
    val maxThickness = (min(width, height) / 2f).coerceAtLeast(1f)
    val thickness = thicknessPx.coerceAtMost(maxThickness).coerceAtLeast(1f)

    // Top edge
    drawRect(
        brush = brush,
        topLeft = Offset(left, top),
        size = Size(width, thickness),
        blendMode = blendMode,
    )
    // Bottom edge (only if it does not overlap the top edge)
    if (height > thickness) {
        drawRect(
            brush = brush,
            topLeft = Offset(left, top + height - thickness),
            size = Size(width, thickness),
            blendMode = blendMode,
        )
    }
    // Left and right edges between top and bottom strips
    val innerHeight = height - (thickness * 2f)
    if (innerHeight > 0f) {
        drawRect(
            brush = brush,
            topLeft = Offset(left, top + thickness),
            size = Size(thickness, innerHeight),
            blendMode = blendMode,
        )
        if (width > thickness) {
            drawRect(
                brush = brush,
                topLeft = Offset(left + width - thickness, top + thickness),
                size = Size(thickness, innerHeight),
                blendMode = blendMode,
            )
        }
    }
}
