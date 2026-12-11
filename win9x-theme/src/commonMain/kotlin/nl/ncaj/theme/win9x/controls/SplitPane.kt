package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.buttonNormalBorder
import nl.ncaj.theme.win9x.checkeredBackground
import nl.ncaj.theme.win9x.horizontalResizePointerIcon
import nl.ncaj.theme.win9x.verticalResizePointerIcon
import kotlin.math.roundToInt
import kotlin.time.TimeMark
import kotlin.time.TimeSource

internal data class SplitDragOutcome(
    val willStaySplit: Boolean,
    val fraction: Float,
)

internal fun computeSplitDragOutcome(
    startFraction: Float,
    totalDeltaPx: Float,
    availablePx: Float,
    minPanePx: Float,
    allowUnsplit: Boolean,
): SplitDragOutcome {
    if (availablePx <= 0f) {
        return SplitDragOutcome(willStaySplit = true, fraction = startFraction.coerceIn(0.1f, 0.9f))
    }
    val effectiveMinPx = minPanePx.coerceIn(0f, availablePx / 2f)
    val rawPx = (startFraction * availablePx) + totalDeltaPx

    if (allowUnsplit) {
        val collapseThreshold = (effectiveMinPx * 0.5f).coerceAtLeast(12f)
        if (rawPx <= collapseThreshold) {
            return SplitDragOutcome(willStaySplit = false, fraction = 0f)
        }
        if (rawPx >= availablePx - collapseThreshold) {
            return SplitDragOutcome(willStaySplit = false, fraction = 1f)
        }
    }

    val clampedPx = rawPx.coerceIn(effectiveMinPx, (availablePx - effectiveMinPx).coerceAtLeast(effectiveMinPx))
    return SplitDragOutcome(
        willStaySplit = true,
        fraction = (clampedPx / availablePx).coerceIn(0f, 1f),
    )
}

/**
 * Hoisted state for [SplitPane], managing split/unsplit visibility, split ratio, ghost-bar drag
 * preview, and `Escape` drag cancellation.
 */
@Stable
class SplitPaneState(
    initialSplit: Boolean = true,
    initialFraction: Float = 0.5f,
    val allowUnsplit: Boolean = true,
) {
    var isSplit: Boolean by mutableStateOf(initialSplit)
        private set

    var splitFraction: Float by mutableFloatStateOf(initialFraction.coerceIn(0.05f, 0.95f))
        private set

    var lastSplitFraction: Float by mutableFloatStateOf(initialFraction.coerceIn(0.05f, 0.95f))
        private set

    var isDragging: Boolean by mutableStateOf(false)
        private set

    var dragFraction: Float by mutableFloatStateOf(splitFraction)
        private set

    private var dragStartFraction: Float = splitFraction
    private var dragAccumulatedDeltaPx: Float = 0f
    private var dragWillStaySplit: Boolean = true
    private var dragCancelled: Boolean = false

    fun split(fraction: Float = lastSplitFraction) {
        val clamped = fraction.coerceIn(0.05f, 0.95f)
        splitFraction = clamped
        lastSplitFraction = clamped
        isSplit = true
    }

    fun unsplit() {
        if (!allowUnsplit) return
        lastSplitFraction = splitFraction
        isSplit = false
    }

    fun toggleSplit() {
        if (isSplit) {
            unsplit()
        } else {
            split(lastSplitFraction)
        }
    }

    fun startDrag(initialFraction: Float = if (isSplit) splitFraction else 0f) {
        dragStartFraction = initialFraction.coerceIn(0f, 1f)
        dragAccumulatedDeltaPx = 0f
        dragFraction = dragStartFraction
        dragWillStaySplit = isSplit
        dragCancelled = false
        isDragging = true
    }

    fun updateDrag(
        deltaPx: Float,
        availablePx: Float,
        minPanePx: Float,
    ) {
        if (!isDragging || dragCancelled) return
        dragAccumulatedDeltaPx += deltaPx
        val outcome = computeSplitDragOutcome(
            startFraction = dragStartFraction,
            totalDeltaPx = dragAccumulatedDeltaPx,
            availablePx = availablePx,
            minPanePx = minPanePx,
            allowUnsplit = allowUnsplit,
        )
        dragFraction = outcome.fraction
        dragWillStaySplit = outcome.willStaySplit
    }

    fun commitDrag() {
        if (!isDragging) return
        if (!dragCancelled) {
            if (dragWillStaySplit) {
                split(dragFraction)
            } else if (allowUnsplit) {
                unsplit()
            }
        }
        isDragging = false
        dragCancelled = false
    }

    fun cancelDrag() {
        if (!isDragging) return
        dragCancelled = true
        isDragging = false
        dragFraction = splitFraction
    }
}

@Composable
fun rememberSplitPaneState(
    initialSplit: Boolean = true,
    initialFraction: Float = 0.5f,
    allowUnsplit: Boolean = true,
): SplitPaneState = remember(allowUnsplit) {
    SplitPaneState(
        initialSplit = initialSplit,
        initialFraction = initialFraction,
        allowUnsplit = allowUnsplit,
    )
}

/**
 * Windows 9x split window container supporting [Orientation.Horizontal] (left/right panes) and
 * [Orientation.Vertical] (top/bottom panes), scrollbar-adjacent split box when unsplit, ghost
 * split-bar drag preview, double-click split/unsplit, and `Escape` drag cancellation.
 */
@Composable
fun SplitPane(
    firstPane: @Composable BoxScope.() -> Unit,
    secondPane: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    orientation: Orientation = Orientation.Horizontal,
    state: SplitPaneState = rememberSplitPaneState(),
    splitBarThickness: Dp = 4.dp,
    minPaneSize: Dp = 48.dp,
) {
    val density = LocalDensity.current
    val colorScheme = Win9xTheme.colorScheme
    val focusRequester = remember { FocusRequester() }
    val doubleTapTimeoutMillis = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val resizeCursor = if (orientation == Orientation.Horizontal) {
        horizontalResizePointerIcon()
    } else {
        verticalResizePointerIcon()
    }

    BoxWithConstraints(
        modifier = modifier
            .focusRequester(focusRequester)
            .focusable(enabled = state.isDragging)
            .onPreviewKeyEvent { event ->
                if (state.isDragging && event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                    state.cancelDrag()
                    true
                } else {
                    false
                }
            },
    ) {
        val barPx = with(density) { splitBarThickness.toPx() }
        val minPanePx = with(density) { minPaneSize.toPx() }
        val totalAxisPx = with(density) {
            if (orientation == Orientation.Horizontal) maxWidth.toPx() else maxHeight.toPx()
        }
        val availablePx = (totalAxisPx - barPx).coerceAtLeast(1f)

        val dragState = rememberDraggableState { delta ->
            state.updateDrag(
                deltaPx = delta,
                availablePx = availablePx,
                minPanePx = minPanePx,
            )
        }

        val doubleClickModifier = Modifier.pointerInput(doubleTapTimeoutMillis, state) {
            var lastPressMark: TimeMark? = null
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.type != PointerEventType.Press || !event.buttons.isPrimaryPressed) continue
                    val now = TimeSource.Monotonic.markNow()
                    val previous = lastPressMark
                    if (previous != null && previous.elapsedNow().inWholeMilliseconds <= doubleTapTimeoutMillis) {
                        lastPressMark = null
                        event.changes.forEach { it.consume() }
                        state.cancelDrag()
                        state.toggleSplit()
                    } else {
                        lastPressMark = now
                    }
                }
            }
        }

        if (!state.isSplit) {
            Box(modifier = Modifier.fillMaxSize()) {
                firstPane()

                // Scrollbar-adjacent Split Box handle
                val splitBoxAlignment = if (orientation == Orientation.Horizontal) {
                    Alignment.BottomStart
                } else {
                    Alignment.TopEnd
                }
                val splitBoxSizeModifier = if (orientation == Orientation.Horizontal) {
                    Modifier.size(width = 6.dp, height = 16.dp)
                } else {
                    Modifier.size(width = 16.dp, height = 6.dp)
                }
                Box(
                    modifier = splitBoxSizeModifier
                        .align(splitBoxAlignment)
                        .background(colorScheme.buttonFace)
                        .buttonNormalBorder()
                        .pointerHoverIcon(resizeCursor)
                        .then(doubleClickModifier)
                        .draggable(
                            state = dragState,
                            orientation = orientation,
                            startDragImmediately = true,
                            onDragStarted = {
                                focusRequester.requestFocus()
                                state.startDrag(initialFraction = 0f)
                            },
                            onDragStopped = { state.commitDrag() },
                        ),
                )
            }
        } else {
            val clampedFraction = state.splitFraction.coerceIn(0.05f, 0.95f)
            val splitBarModifier = Modifier
                .background(colorScheme.buttonFace)
                .pointerHoverIcon(resizeCursor)
                .then(doubleClickModifier)
                .draggable(
                    state = dragState,
                    orientation = orientation,
                    startDragImmediately = true,
                    onDragStarted = {
                        focusRequester.requestFocus()
                        state.startDrag(initialFraction = state.splitFraction)
                    },
                    onDragStopped = { state.commitDrag() },
                )

            if (orientation == Orientation.Horizontal) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(clampedFraction),
                        content = firstPane,
                    )
                    SplitBar(
                        orientation = Orientation.Horizontal,
                        thickness = splitBarThickness,
                        modifier = splitBarModifier,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1f - clampedFraction),
                        content = secondPane,
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(clampedFraction),
                        content = firstPane,
                    )
                    SplitBar(
                        orientation = Orientation.Vertical,
                        thickness = splitBarThickness,
                        modifier = splitBarModifier,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f - clampedFraction),
                        content = secondPane,
                    )
                }
            }
        }

        // Checkered ghost split bar shown during active drag until committed or cancelled
        if (state.isDragging) {
            val ghostOffsetPx = (state.dragFraction * availablePx)
                .roundToInt()
                .coerceIn(0, (totalAxisPx - barPx).roundToInt().coerceAtLeast(0))
            if (orientation == Orientation.Horizontal) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(x = ghostOffsetPx, y = 0) }
                        .width(splitBarThickness)
                        .fillMaxHeight()
                        .checkeredBackground(
                            color1 = colorScheme.windowFrame,
                            color2 = colorScheme.buttonHighlight,
                        ),
                )
            } else {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(x = 0, y = ghostOffsetPx) }
                        .height(splitBarThickness)
                        .fillMaxWidth()
                        .checkeredBackground(
                            color1 = colorScheme.windowFrame,
                            color2 = colorScheme.buttonHighlight,
                        ),
                )
            }
        }
    }
}

@Composable
private fun SplitBar(
    orientation: Orientation,
    thickness: Dp,
    modifier: Modifier = Modifier,
) {
    val colorScheme = Win9xTheme.colorScheme
    if (orientation == Orientation.Horizontal) {
        Row(
            modifier = modifier
                .width(thickness)
                .fillMaxHeight(),
        ) {
            Box(Modifier.width(1.dp).fillMaxHeight().background(colorScheme.buttonHighlight))
            Box(Modifier.weight(1f).fillMaxHeight().background(colorScheme.buttonFace))
            Box(Modifier.width(1.dp).fillMaxHeight().background(colorScheme.buttonShadow))
        }
    } else {
        Column(
            modifier = modifier
                .height(thickness)
                .fillMaxWidth(),
        ) {
            Box(Modifier.height(1.dp).fillMaxWidth().background(colorScheme.buttonHighlight))
            Box(Modifier.weight(1f).fillMaxWidth().background(colorScheme.buttonFace))
            Box(Modifier.height(1.dp).fillMaxWidth().background(colorScheme.buttonShadow))
        }
    }
}
