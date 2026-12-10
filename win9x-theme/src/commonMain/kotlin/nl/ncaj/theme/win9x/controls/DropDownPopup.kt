package nl.ncaj.theme.win9x.controls

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize

/**
 * Computes the screen-space top-left position for a drop-down list anchored at [anchorTopLeft].
 *
 * Places the popup directly below the anchor by default (allowing it to extend outside the parent
 * window), flips above the anchor if it would clip past the bottom of [screenBounds] and fits
 * above, and clamps horizontally within [screenBounds].
 */
internal fun computeDropDownPopupPosition(
    anchorTopLeft: IntOffset,
    anchorHeight: Int,
    popupSize: IntSize,
    screenBounds: IntRect,
): IntOffset {
    val belowY = anchorTopLeft.y + anchorHeight
    val aboveY = anchorTopLeft.y - popupSize.height
    val y = when {
        belowY + popupSize.height <= screenBounds.bottom -> belowY
        aboveY >= screenBounds.top -> aboveY
        else -> belowY.coerceIn(
            screenBounds.top,
            (screenBounds.bottom - popupSize.height).coerceAtLeast(screenBounds.top),
        )
    }
    val maxX = (screenBounds.right - popupSize.width).coerceAtLeast(screenBounds.left)
    val x = anchorTopLeft.x.coerceIn(screenBounds.left, maxX)
    return IntOffset(x, y)
}

internal fun shouldDismissPopupOnAnchorMove(
    initialAnchorPosition: IntOffset,
    currentAnchorPosition: IntOffset,
): Boolean = currentAnchorPosition != initialAnchorPosition

@Composable
internal fun DismissOnAnchorMoveEffect(
    anchorPositionInWindow: IntOffset,
    onDismissRequest: () -> Unit,
) {
    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)
    val initialAnchorPosition = remember { anchorPositionInWindow }
    LaunchedEffect(anchorPositionInWindow) {
        if (shouldDismissPopupOnAnchorMove(initialAnchorPosition, anchorPositionInWindow)) {
            currentOnDismissRequest()
        }
    }
}

@Composable
internal expect fun DropDownPopup(
    anchorPositionInWindow: IntOffset,
    anchorWidthPx: Int,
    anchorHeightPx: Int,
    maxPopupHeightPx: Int,
    focusable: Boolean,
    onDismissRequest: () -> Unit,
    onPreviewKeyEvent: (KeyEvent) -> Boolean = { false },
    content: @Composable () -> Unit,
)
