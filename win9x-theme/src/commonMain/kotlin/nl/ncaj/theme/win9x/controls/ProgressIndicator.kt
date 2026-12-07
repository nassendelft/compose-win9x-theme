package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.background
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

/**
 * Windows 9x progress bar rendering discrete whole progress blocks inside a `1.dp` sunken border.
 */
@Composable
fun ProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = Win9xTheme.colorScheme.selection,
    blockWidth: Dp = 8.dp,
    blockSpacing: Dp = 2.dp,
) {
    Box(
        modifier
            .defaultMinSize(100.dp, 20.dp)
            .background(Win9xTheme.colorScheme.buttonFace)
            .progressIndicatorBorder()
            .padding(Win9xTheme.singleBorderWidthDp + 1.dp)
            .progressIndicator(
                progress = progress,
                color = color,
                blockWidth = blockWidth,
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
    blockWidth: Dp,
    blockSpacing: Dp,
) = this.drawBehind {
    val blockWidthPx = blockWidth.toPx()
    val gapWidthPx = blockSpacing.toPx()
    val count = calculateProgressBlockCount(
        progress = progress,
        trackWidthPx = size.width,
        blockWidthPx = blockWidthPx,
        gapWidthPx = gapWidthPx,
    )
    if (count <= 0) return@drawBehind
    val stepPx = blockWidthPx + gapWidthPx
    for (index in 0 until count) {
        drawRect(
            color = color,
            topLeft = Offset(index * stepPx, 0f),
            size = Size(blockWidthPx, size.height),
        )
    }
}
