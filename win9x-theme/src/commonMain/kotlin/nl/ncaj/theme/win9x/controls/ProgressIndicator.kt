package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.win9xBorder
import kotlin.math.floor

/** Visual fill style for [ProgressIndicator]. */
enum class ProgressIndicatorStyle {
    /** Classic Windows 95/98 discrete segmented progress blocks. */
    Segmented,

    /** Windows 98 continuous smooth fill (`PBS_SMOOTH`). */
    Smooth,
}

internal fun calculateProgressBlockCount(
    progress: Float,
    trackWidthPx: Float,
    blockWidthPx: Float,
    gapWidthPx: Float,
): Int {
    if (trackWidthPx <= 0f || blockWidthPx <= 0f) return 0
    val clampedProgress = progress.coerceIn(0f, 1f)
    if (clampedProgress <= 0f) return 0
    val stepPx = blockWidthPx + gapWidthPx.coerceAtLeast(0f)
    if (stepPx <= 0f) return 0
    val totalWholeBlocks = floor((trackWidthPx + gapWidthPx.coerceAtLeast(0f)) / stepPx)
        .toInt()
        .coerceAtLeast(0)
    if (totalWholeBlocks == 0) return 0
    return floor(clampedProgress * totalWholeBlocks).toInt().coerceIn(0, totalWholeBlocks)
}

internal fun calculateSmoothProgressFillPx(
    progress: Float,
    trackLengthPx: Float,
): Float {
    if (trackLengthPx <= 0f) return 0f
    return (trackLengthPx * progress.coerceIn(0f, 1f)).coerceIn(0f, trackLengthPx)
}

/**
 * Windows 9x progress bar supporting both classic segmented blocks and Windows 98 continuous
 * smooth fill (`PBS_SMOOTH`), in horizontal or bottom-to-top vertical (`PBS_VERTICAL`) orientation,
 * inside a `1.dp` sunken border.
 */
@Composable
fun ProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = Win9xTheme.colorScheme.highlight,
    style: ProgressIndicatorStyle = ProgressIndicatorStyle.Segmented,
    orientation: Orientation = Orientation.Horizontal,
    blockWidth: Dp = 8.dp,
    blockSpacing: Dp = 2.dp,
) {
    val defaultMinWidth = if (orientation == Orientation.Horizontal) 100.dp else 20.dp
    val defaultMinHeight = if (orientation == Orientation.Horizontal) 20.dp else 100.dp

    Box(
        modifier
            .defaultMinSize(minWidth = defaultMinWidth, minHeight = defaultMinHeight)
            .background(Win9xTheme.colorScheme.buttonFace)
            .progressIndicatorBorder()
            .padding(Win9xTheme.singleBorderWidthDp + 1.dp)
            .progressIndicator(
                progress = progress,
                color = color,
                style = style,
                orientation = orientation,
                blockLength = blockWidth,
                blockSpacing = blockSpacing,
            ),
    )
}

internal fun Modifier.progressIndicatorBorder() = composed {
    win9xBorder(
        outerStartTop = Win9xTheme.colorScheme.buttonShadow,
        outerEndBottom = Win9xTheme.colorScheme.buttonHighlight,
        borderWidth = Win9xTheme.singleBorderWidthPx,
    )
}

private fun Modifier.progressIndicator(
    progress: Float,
    color: Color,
    style: ProgressIndicatorStyle,
    orientation: Orientation,
    blockLength: Dp,
    blockSpacing: Dp,
) = this.drawBehind {
    val isVertical = orientation == Orientation.Vertical
    val trackLengthPx = if (isVertical) size.height else size.width

    when (style) {
        ProgressIndicatorStyle.Smooth -> {
            val fillPx = calculateSmoothProgressFillPx(progress = progress, trackLengthPx = trackLengthPx)
            if (fillPx <= 0f) return@drawBehind
            if (isVertical) {
                drawRect(
                    color = color,
                    topLeft = Offset(0f, size.height - fillPx),
                    size = Size(size.width, fillPx),
                )
            } else {
                drawRect(
                    color = color,
                    topLeft = Offset.Zero,
                    size = Size(fillPx, size.height),
                )
            }
        }

        ProgressIndicatorStyle.Segmented -> {
            val blockLengthPx = blockLength.toPx()
            val gapLengthPx = blockSpacing.toPx()
            val count = calculateProgressBlockCount(
                progress = progress,
                trackWidthPx = trackLengthPx,
                blockWidthPx = blockLengthPx,
                gapWidthPx = gapLengthPx,
            )
            if (count <= 0) return@drawBehind
            val stepPx = blockLengthPx + gapLengthPx
            for (index in 0 until count) {
                if (isVertical) {
                    val top = size.height - (index * stepPx) - blockLengthPx
                    drawRect(
                        color = color,
                        topLeft = Offset(0f, top),
                        size = Size(size.width, blockLengthPx),
                    )
                } else {
                    drawRect(
                        color = color,
                        topLeft = Offset(index * stepPx, 0f),
                        size = Size(blockLengthPx, size.height),
                    )
                }
            }
        }
    }
}
