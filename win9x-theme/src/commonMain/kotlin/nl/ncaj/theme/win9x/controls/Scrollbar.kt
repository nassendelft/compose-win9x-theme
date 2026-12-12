package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import nl.ncaj.theme.win9x.ColorScheme
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.checkeredBackground
import nl.ncaj.theme.win9x.vector.ArrowDown
import nl.ncaj.theme.win9x.vector.Icons
import nl.ncaj.theme.win9x.win9xBorder
import nl.ncaj.theme.win9x.win9xAutoRepeatPress
import nl.ncaj.theme.win9x.windowBorder
import kotlin.js.JsName
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Defines how to scroll the scrollable component and how to display a scrollbar for it.
 *
 * The values of this interface are typically in pixels, but do not have to be.
 * It's possible to create an adapter with any scroll range of `Double` values.
 */
interface ScrollbarAdapter {

    // We use `Double` values here in order to allow scrolling both very large (think LazyList with
    // millions of items) and very small (think something whose natural coordinates are less than 1)
    // content.

    /**
     * Scroll offset of the content inside the scrollable component.
     *
     * For example, a value of `100` could mean the content is scrolled by 100 pixels from the
     * start.
     */
    val scrollOffset: Double

    /**
     * The size of the scrollable content, on the scrollable axis.
     */
    val contentSize: Double

    /**
     * The size of the viewport, on the scrollable axis.
     */
    val viewportSize: Double

    val canScrollBackward: Boolean

    val canScrollForward: Boolean

    /**
     * Instantly jump to [scrollOffset].
     *
     * @param scrollOffset target offset to jump to, value will be coerced to the valid
     * scroll range.
     */
    suspend fun scrollTo(scrollOffset: Double)

    /**
     * Scroll from the current position by the given amount of pixels.
     */
    suspend fun scrollBy(value: Float)
}

internal class LazyListScrollbarAdapter(
    private val scrollState: LazyListState
): ScrollbarAdapter {

    class VisibleLine(
        val index: Int,
        val offset: Int
    )

    override val viewportSize: Double
        get() = with(scrollState.layoutInfo) {
            if (orientation == Orientation.Vertical)
                viewportSize.height
            else
                viewportSize.width
        }.toDouble()

    override val canScrollBackward get() = scrollState.canScrollBackward

    override val canScrollForward get() = scrollState.canScrollForward

    /**
     * Return the first visible line, if any.
     */
    fun firstVisibleLine(): VisibleLine? {
        val firstFloatingVisibleIndex = firstFloatingVisibleItemIndex() ?: return null
        val firstFloatingItem = scrollState.layoutInfo.visibleItemsInfo[firstFloatingVisibleIndex]
        return VisibleLine(
            index = firstFloatingItem.index,
            offset = firstFloatingItem.offset
        )
    }

    /**
     * Return the total number of lines.
     */
    fun totalLineCount(): Int = scrollState.layoutInfo.totalItemsCount

    /**
     * The sum of content padding (before+after) on the scrollable axis.
     */
    fun contentPadding(): Int = with(scrollState.layoutInfo){
        beforeContentPadding + afterContentPadding
    }

    /**
     * Scroll immediately to the given line, and offset it by [scrollOffset] pixels.
     */
    suspend fun snapToLine(lineIndex: Int, scrollOffset: Int) {
        scrollState.scrollToItem(lineIndex, scrollOffset)
    }

    /**
     * Scroll from the current position by the given amount of pixels.
     */
    override suspend fun scrollBy(value: Float) {
        scrollState.scrollBy(value)
    }
    /**
     * A heuristic that tries to ignore the "currently stickied" header because it breaks the other
     * computations in this adapter:
     * - The currently stickied header always appears in the list of visible items, with its
     *   regular index. This makes [firstVisibleLine] always return its index, even if the list has
     *   been scrolled far beyond it.
     * - [averageVisibleLineSize] calculates the average size in O(1) by assuming that items don't
     *   overlap, and the stickied item breaks this assumption.
     *
     * Attempts to return the index into `visibleItemsInfo` of the first non-currently-stickied (it
     * could be sticky, but not stickied to the top of the list right now) item, if there is one.
     *
     * Note that this heuristic breaks down if the sticky header covers the entire list, so that
     * it's the only visible item for some portion of the scroll range. But there's currently no
     * known better way to solve it, and it's a relatively unusual case.
     */
    private fun firstFloatingVisibleItemIndex() = with(scrollState.layoutInfo.visibleItemsInfo){
        when (size) {
            0 -> null
            1 -> 0
            else -> {
                val first = this[0]
                val second = this[1]
                // If either the indices or the offsets aren't continuous, then the first item is
                // sticky, so we return 1
                if ((first.index < second.index - 1) ||
                    (first.offset + first.size + lineSpacing > second.offset))
                    1
                else
                    0
            }
        }
    }

    /**
     * Return the average size (on the scrollable axis) of the visible lines.
     */
    fun averageVisibleLineSize(): Double = with(scrollState.layoutInfo.visibleItemsInfo){
        val firstFloatingIndex = firstFloatingVisibleItemIndex() ?: return@with 0.0
        val first = this[firstFloatingIndex]
        val last = last()
        val count = size - firstFloatingIndex
        (last.offset + last.size - first.offset - (count - 1) * lineSpacing).toDouble() / count
    }

    /**
     * The spacing between lines.
     */
    val lineSpacing: Int get() = scrollState.layoutInfo.mainAxisItemSpacing

    @JsName("averageVisibleLineSizeProperty")
    private val averageVisibleLineSize by derivedStateOf {
        if (totalLineCount() == 0)
            0.0
        else
            averageVisibleLineSize()
    }

    private val averageVisibleLineSizeWithSpacing get() = averageVisibleLineSize + lineSpacing

    override val scrollOffset: Double
        get() {
            val firstVisibleLine = firstVisibleLine()
            return if (firstVisibleLine == null)
                0.0
            else
                firstVisibleLine.index * averageVisibleLineSizeWithSpacing - firstVisibleLine.offset
        }

    override val contentSize: Double
        get() {
            val totalLineCount = totalLineCount()
            return averageVisibleLineSize * totalLineCount +
                    lineSpacing * (totalLineCount - 1).coerceAtLeast(0) +
                    contentPadding()
        }

    override suspend fun scrollTo(scrollOffset: Double) {
        val distance = scrollOffset - this.scrollOffset

        // if we scroll less than viewport we need to use scrollBy function to avoid
        // undesirable scroll jumps (when an item size is different)
        //
        // if we scroll more than viewport we should immediately jump to this position
        // without recreating all items between the current and the new position
        if (abs(distance) <= viewportSize) {
            scrollBy(distance.toFloat())
        } else {
            snapTo(scrollOffset)
        }
    }

    private suspend fun snapTo(scrollOffset: Double) {
        val scrollOffsetCoerced = scrollOffset.coerceIn(0.0, maxScrollOffset)

        val index = (scrollOffsetCoerced / averageVisibleLineSizeWithSpacing)
            .toInt()
            .coerceAtLeast(0)
            .coerceAtMost(totalLineCount() - 1)

        val offset = (scrollOffsetCoerced - index * averageVisibleLineSizeWithSpacing)
            .toInt()
            .coerceAtLeast(0)

        snapToLine(lineIndex = index, scrollOffset = offset)
    }

}

internal class ScrollableScrollbarAdapter(
    private val scrollState: ScrollState,
): ScrollbarAdapter {
    override val scrollOffset: Double get() = scrollState.value.toDouble()

    override val canScrollBackward get() = scrollState.canScrollBackward

    override val canScrollForward get() = scrollState.canScrollForward

    override suspend fun scrollTo(scrollOffset: Double) {
        scrollState.scrollTo(scrollOffset.roundToInt())
    }

    override suspend fun scrollBy(value: Float) {
        scrollState.scrollBy(value)
    }

    override val contentSize: Double
        get() = scrollState.maxValue + viewportSize

    override val viewportSize: Double
        get() = scrollState.viewportSize.toDouble()
}

internal val ScrollbarAdapter.maxScrollOffset: Double
    get() = (contentSize - viewportSize).coerceAtLeast(0.0)

internal fun calculatePageScrollStep(
    viewportSize: Double,
    lineOverlapPx: Double,
): Double {
    if (viewportSize <= 0.0) return 0.0
    val overlap = lineOverlapPx.coerceAtLeast(0.0)
    return if (viewportSize > overlap) {
        (viewportSize - overlap).coerceAtLeast(1.0)
    } else {
        viewportSize
    }
}

internal fun isPointerWithinThumbHotZone(
    crossCoord: Float,
    thicknessPx: Float,
    hotZoneMarginPx: Float,
): Boolean = crossCoord >= -hotZoneMarginPx && crossCoord <= thicknessPx + hotZoneMarginPx

internal fun isPointerOnShaftSegment(
    position: Offset,
    isVertical: Boolean,
    thicknessPx: Float,
    trackStartPx: Float,
    trackEndPx: Float,
    thumbRange: IntRange,
    expectedDirection: Int,
): Boolean {
    if (expectedDirection == 0) return false
    val cross = if (isVertical) position.x else position.y
    val axis = if (isVertical) position.y else position.x
    if (cross < 0f || cross > thicknessPx) return false
    if (axis < trackStartPx || axis > trackEndPx) return false
    val direction = when {
        axis < thumbRange.first -> -1
        axis > thumbRange.last -> 1
        else -> 0
    }
    return direction == expectedDirection
}

internal class SliderAdapter(
    internal val adapter: ScrollbarAdapter,
    private val trackSize: Int,
    private val minHeight: Int,
    private val reverseLayout: Boolean,
) {
    private val contentSize get() = adapter.contentSize

    val isScrollable: Boolean
        get() = adapter.maxScrollOffset > 0.0

    private val visiblePart: Double
        get() {
            val contentSize = contentSize
            return if (contentSize == 0.0) {
                1.0
            } else {
                (adapter.viewportSize / contentSize).coerceAtMost(1.0)
            }
        }

    val thumbSize: Double
        get() {
            val availableTrack = trackSize.toDouble().coerceAtLeast(0.0)
            val clampedMin = minHeight.toDouble().coerceAtMost(availableTrack)
            return (availableTrack * visiblePart).coerceIn(clampedMin, availableTrack)
        }

    private val scrollScale: Double
        get() {
            val extraScrollbarSpace = (trackSize - thumbSize).coerceAtLeast(0.0)
            val extraContentSpace = adapter.maxScrollOffset
            return if (extraContentSpace == 0.0) 1.0 else extraScrollbarSpace / extraContentSpace
        }

    private var rawPosition: Double
        get() = scrollScale * adapter.scrollOffset
        set(value) {
            val targetOffset = if (scrollScale == 0.0) 0.0 else value / scrollScale
            runBlockingIfPossible {
                adapter.scrollTo(targetOffset.coerceIn(0.0, adapter.maxScrollOffset))
            }
        }

    var position: Double
        get() = if (reverseLayout) {
            (trackSize - thumbSize - rawPosition).coerceAtLeast(0.0)
        } else {
            rawPosition
        }
        set(value) {
            rawPosition = if (reverseLayout) {
                trackSize - thumbSize - value
            } else {
                value
            }
        }

    private var dragStartScrollOffset = 0.0
    private var dragStartPosition = 0.0

    /** Records the initial scroll offset and thumb position when a thumb drag begins. */
    fun onDragStarted() {
        dragStartScrollOffset = adapter.scrollOffset
        dragStartPosition = position
    }

    /**
     * Updates the scroll offset from a thumb drag delta relative to drag start.
     * When [withinHotZone] is false, the thumb snaps back to its pre-drag scroll offset.
     */
    fun onDragOffsetFromStart(axisDeltaFromStart: Float, withinHotZone: Boolean) {
        if (!withinHotZone) {
            if (adapter.scrollOffset != dragStartScrollOffset) {
                runBlockingIfPossible {
                    adapter.scrollTo(dragStartScrollOffset)
                }
            }
            return
        }
        val maxScrollPosition = (trackSize - thumbSize).coerceAtLeast(0.0)
        val targetPosition = (dragStartPosition + axisDeltaFromStart).coerceIn(0.0, maxScrollPosition)
        position = targetPosition
    }
}

// Because k/js and k/wasm don't have runBlocking
internal expect fun runBlockingIfPossible(block: suspend CoroutineScope.() -> Unit)


@Composable
fun rememberScrollbarAdapter(
    scrollState: LazyListState,
): ScrollbarAdapter = remember(scrollState) {
    ScrollbarAdapter(scrollState)
}

fun ScrollbarAdapter(
    scrollState: LazyListState
): ScrollbarAdapter = LazyListScrollbarAdapter(scrollState)

@Composable
fun rememberScrollbarAdapter(
    scrollState: ScrollState,
): ScrollbarAdapter = remember(scrollState) {
    ScrollbarAdapter(scrollState)
}

fun ScrollbarAdapter(
    scrollState: ScrollState
): ScrollbarAdapter = ScrollableScrollbarAdapter(scrollState)

@Composable
fun ScrollableHost(
    modifier: Modifier = Modifier,
    reverseLayout: Boolean = false,
    horizontalScrollbarAdapter: ScrollbarAdapter? = null,
    verticalScrollbarAdapter: ScrollbarAdapter? = null,
    disableArrowButtonsIfNotScrollable: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    check(verticalScrollbarAdapter != null || horizontalScrollbarAdapter != null) {
        "Setting both vertical scrollbarAdapter and horizontal scrollbarAdapter to null does not make sense"
    }

    val hasBothScrollbars = horizontalScrollbarAdapter != null && verticalScrollbarAdapter != null

    Layout(
        content = {
            content()
            horizontalScrollbarAdapter?.let {
                Scrollbar(
                    adapter = it,
                    isVertical = false,
                    interactionSource = interactionSource,
                    reverseLayout = reverseLayout,
                    disableArrowButtonsIfNotScrollable = disableArrowButtonsIfNotScrollable,
                )
            }
            verticalScrollbarAdapter?.let {
                Scrollbar(
                    adapter = it,
                    isVertical = true,
                    interactionSource = interactionSource,
                    reverseLayout = reverseLayout,
                    disableArrowButtonsIfNotScrollable = disableArrowButtonsIfNotScrollable,
                )
            }
            if (hasBothScrollbars) {
                Box(
                    Modifier
                        .background(Win9xTheme.colorScheme.buttonFace)
                        .pointerHoverIcon(PointerIcon.Default),
                )
            }
        },
        modifier = modifier,
        measurePolicy = object : MeasurePolicy {
            override fun MeasureScope.measure(
                measurables: List<Measurable>,
                constraints: Constraints,
            ): MeasureResult {
                val contentMeasurable = measurables[0]
                val horizontalMeasurable = if (horizontalScrollbarAdapter != null) measurables[1] else null
                val verticalMeasurable = when {
                    horizontalScrollbarAdapter != null && verticalScrollbarAdapter != null -> measurables[2]
                    horizontalScrollbarAdapter == null && verticalScrollbarAdapter != null -> measurables[1]
                    else -> null
                }
                val cornerMeasurable = if (hasBothScrollbars) measurables[3] else null

                val maxWidth = constraints.maxWidth
                val maxHeight = constraints.maxHeight

                val verticalIntrinsicWidth = verticalMeasurable?.maxIntrinsicWidth(maxHeight) ?: 0
                val horizontalIntrinsicHeight = horizontalMeasurable?.maxIntrinsicHeight(maxWidth) ?: 0

                val horizontalScrollPlaceable = horizontalMeasurable?.measure(
                    Constraints.fixedWidth((maxWidth - verticalIntrinsicWidth).coerceAtLeast(0))
                )
                val verticalScrollPlaceable = verticalMeasurable?.measure(
                    Constraints.fixedHeight((maxHeight - horizontalIntrinsicHeight).coerceAtLeast(0))
                )

                val verticalWidth = verticalScrollPlaceable?.width ?: 0
                val horizontalHeight = horizontalScrollPlaceable?.height ?: 0
                val cornerPlaceable = cornerMeasurable?.measure(
                    Constraints.fixed(verticalWidth, horizontalHeight)
                )

                val contentConstraints = Constraints.fixed(
                    width = (maxWidth - verticalWidth).coerceAtLeast(0),
                    height = (maxHeight - horizontalHeight).coerceAtLeast(0),
                )

                val contentPlaceable = contentMeasurable.measure(contentConstraints)

                val width = contentPlaceable.width + verticalWidth
                val height = contentPlaceable.height + horizontalHeight

                return layout(width, height) {
                    contentPlaceable.place(0, 0)
                    verticalScrollPlaceable?.place(contentPlaceable.width, 0)
                    horizontalScrollPlaceable?.place(0, contentPlaceable.height)
                    cornerPlaceable?.place(contentPlaceable.width, contentPlaceable.height)
                }
            }

            override fun IntrinsicMeasureScope.maxIntrinsicHeight(
                measurables: List<IntrinsicMeasurable>,
                width: Int,
            ) = measurables[0].maxIntrinsicHeight(width)

            override fun IntrinsicMeasureScope.maxIntrinsicWidth(
                measurables: List<IntrinsicMeasurable>,
                height: Int,
            ) = measurables[0].maxIntrinsicWidth(height)

            override fun IntrinsicMeasureScope.minIntrinsicHeight(
                measurables: List<IntrinsicMeasurable>,
                width: Int,
            ) = measurables[0].minIntrinsicHeight(width)

            override fun IntrinsicMeasureScope.minIntrinsicWidth(
                measurables: List<IntrinsicMeasurable>,
                height: Int,
            ) = measurables[0].minIntrinsicWidth(height)
        },
    )
}

@Composable
fun HorizontalScrollBar(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    reverseLayout: Boolean = false,
    disableArrowButtonsIfNotScrollable: Boolean = true,
) = Scrollbar(
    modifier = modifier,
    adapter = ScrollableScrollbarAdapter(scrollState),
    interactionSource = interactionSource,
    reverseLayout = reverseLayout,
    isVertical = false,
    disableArrowButtonsIfNotScrollable = disableArrowButtonsIfNotScrollable,
)

@Composable
fun VerticalScrollBar(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    reverseLayout: Boolean = false,
    disableArrowButtonsIfNotScrollable: Boolean = true,
) = Scrollbar(
    modifier = modifier,
    adapter = ScrollableScrollbarAdapter(scrollState),
    interactionSource = interactionSource,
    reverseLayout = reverseLayout,
    isVertical = true,
    disableArrowButtonsIfNotScrollable = disableArrowButtonsIfNotScrollable,
)

/**
 * Resolves the Win9x scrollbar shaft background following Win32 `DefWndControlColor` /
 * `SCROLL_DrawInterior` behavior: returns a solid [ColorScheme.scrollbar] fill when
 * [ColorScheme.scrollbar] is customized to differ from both [ColorScheme.buttonFace] and
 * [ColorScheme.window] or when [ColorScheme.buttonHighlight] differs from [ColorScheme.window]
 * (as in Windows 98 tinted and High Contrast schemes); otherwise returns `null` to indicate the
 * classic 50% checkerboard dither of [ColorScheme.buttonFace] and [ColorScheme.buttonHighlight].
 */
internal fun resolveScrollbarShaftSolidColor(colorScheme: ColorScheme): Color? {
    val hasExplicitScrollbarColor =
        colorScheme.scrollbar != colorScheme.buttonFace && colorScheme.scrollbar != colorScheme.window
    return if (hasExplicitScrollbarColor || colorScheme.buttonHighlight != colorScheme.window) {
        colorScheme.scrollbar
    } else {
        null
    }
}

@Composable
private fun Scrollbar(
    modifier: Modifier = Modifier,
    adapter: ScrollbarAdapter,
    interactionSource: MutableInteractionSource,
    reverseLayout: Boolean,
    isVertical: Boolean,
    disableArrowButtonsIfNotScrollable: Boolean,
) = with(LocalDensity.current) {
    val scope = rememberCoroutineScope()

    val dragInteraction = remember { mutableStateOf<DragInteraction.Start?>(null) }
    DisposableEffect(interactionSource) {
        onDispose {
            dragInteraction.value?.let { interaction ->
                interactionSource.tryEmit(DragInteraction.Cancel(interaction))
                dragInteraction.value = null
            }
        }
    }

    var trackLengthPx by remember { mutableIntStateOf(0) }
    var pressedShaftDirection by remember { mutableIntStateOf(0) }

    val scrollThickness = 15.dp.roundToPx()
    val minimalThumbLength = scrollThickness
    val lineStepPx = 16.dp.toPx()
    val hotZoneMarginPx = 100.dp.toPx()

    val sliderAdapter = remember(adapter, trackLengthPx, minimalThumbLength, reverseLayout) {
        SliderAdapter(adapter, trackLengthPx, minimalThumbLength, reverseLayout)
    }

    val isScrollable = sliderAdapter.isScrollable
    val showThumb = isScrollable || !disableArrowButtonsIfNotScrollable

    val currentSliderAdapter by rememberUpdatedState(sliderAdapter)
    val currentInteractionSource by rememberUpdatedState(interactionSource)
    val currentShowThumb by rememberUpdatedState(showThumb)

    val measurePolicy = if (isVertical) {
        remember(sliderAdapter, scrollThickness, showThumb) {
            verticalMeasurePolicy(sliderAdapter, { trackLengthPx = it }, scrollThickness, showThumb)
        }
    } else {
        remember(sliderAdapter, scrollThickness, showThumb) {
            horizontalMeasurePolicy(sliderAdapter, { trackLengthPx = it }, scrollThickness, showThumb)
        }
    }

    val decreaseEnabled = !disableArrowButtonsIfNotScrollable || (isScrollable && adapter.canScrollBackward)
    val increaseEnabled = !disableArrowButtonsIfNotScrollable || (isScrollable && adapter.canScrollForward)

    val colorScheme = Win9xTheme.colorScheme
    val solidShaftColor = resolveScrollbarShaftSolidColor(colorScheme)
    val shaftBackgroundModifier = if (solidShaftColor != null) {
        Modifier.background(solidShaftColor)
    } else {
        Modifier.checkeredBackground(
            colorScheme.buttonFace,
            colorScheme.buttonHighlight,
        )
    }

    Layout(
        modifier = modifier
            .pointerHoverIcon(PointerIcon.Default)
            .then(shaftBackgroundModifier)
            .drawBehind {
                if (pressedShaftDirection != 0 && showThumb) {
                    val thumbRange = thumbPixelRange(sliderAdapter, scrollThickness)
                    val trackStart = scrollThickness.toFloat()
                    val trackEnd = (if (isVertical) size.height else size.width) - scrollThickness.toFloat()
                    val overlayColor = Color.Black.copy(alpha = 0.4f)
                    if (pressedShaftDirection < 0) {
                        val segmentEnd = thumbRange.first.toFloat().coerceAtLeast(trackStart)
                        if (segmentEnd > trackStart) {
                            if (isVertical) {
                                drawRect(
                                    color = overlayColor,
                                    topLeft = Offset(0f, trackStart),
                                    size = Size(size.width, segmentEnd - trackStart),
                                )
                            } else {
                                drawRect(
                                    color = overlayColor,
                                    topLeft = Offset(trackStart, 0f),
                                    size = Size(segmentEnd - trackStart, size.height),
                                )
                            }
                        }
                    } else {
                        val segmentStart = (thumbRange.last + 1).toFloat().coerceAtMost(trackEnd)
                        if (trackEnd > segmentStart) {
                            if (isVertical) {
                                drawRect(
                                    color = overlayColor,
                                    topLeft = Offset(0f, segmentStart),
                                    size = Size(size.width, trackEnd - segmentStart),
                                )
                            } else {
                                drawRect(
                                    color = overlayColor,
                                    topLeft = Offset(segmentStart, 0f),
                                    size = Size(trackEnd - segmentStart, size.height),
                                )
                            }
                        }
                    }
                }
            }
            .pointerInput(isVertical, scrollThickness, lineStepPx, hotZoneMarginPx) {
                coroutineScope {
                    val pointerScope = this
                    awaitPointerEventScope {
                        while (true) {
                            val downEvent = awaitPointerEvent(PointerEventPass.Main)
                            if (downEvent.type != PointerEventType.Press) continue
                            val downChange = downEvent.changes.firstOrNull { it.pressed && !it.isConsumed } ?: continue
                            val isTouch = downEvent.changes.any { it.type == PointerType.Touch }
                            if (!isTouch && !downEvent.buttons.isPrimaryPressed) continue

                            val activeSlider = currentSliderAdapter
                            if (!currentShowThumb || !activeSlider.isScrollable) continue

                            val totalLength = (if (isVertical) size.height else size.width).toFloat()
                            val trackStart = scrollThickness.toFloat()
                            val trackEnd = (totalLength - scrollThickness).coerceAtLeast(trackStart)
                            val downAxis = if (isVertical) downChange.position.y else downChange.position.x
                            if (downAxis < trackStart || downAxis > trackEnd) continue

                            val pointerId = downChange.id
                            downChange.consume()
                            val initialThumbRange = thumbPixelRange(activeSlider, scrollThickness)

                            if (downAxis.roundToInt() in initialThumbRange) {
                                // Thumb drag with hot-zone snap-back cancellation.
                                val interaction = DragInteraction.Start()
                                currentInteractionSource.tryEmit(interaction)
                                dragInteraction.value = interaction
                                activeSlider.onDragStarted()
                                var withinHotZone = true

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                        val axis = if (isVertical) change.position.y else change.position.x
                                        val cross = if (isVertical) change.position.x else change.position.y
                                        withinHotZone = isPointerWithinThumbHotZone(
                                            crossCoord = cross,
                                            thicknessPx = scrollThickness.toFloat(),
                                            hotZoneMarginPx = hotZoneMarginPx,
                                        )
                                        activeSlider.onDragOffsetFromStart(
                                            axisDeltaFromStart = axis - downAxis,
                                            withinHotZone = withinHotZone,
                                        )
                                        if (!change.pressed) {
                                            change.consume()
                                            break
                                        }
                                        change.consume()
                                    }
                                } finally {
                                    val finish = if (withinHotZone) {
                                        DragInteraction.Stop(interaction)
                                    } else {
                                        DragInteraction.Cancel(interaction)
                                    }
                                    currentInteractionSource.tryEmit(finish)
                                    dragInteraction.value = null
                                }
                            } else {
                                // Shaft click page-scroll with 1-line overlap and pause when pointer leaves shaft.
                                val direction = if (downAxis < initialThumbRange.first) -1 else 1
                                var currentPosition = downChange.position
                                pressedShaftDirection = direction

                                fun isInsideTargetSegment(): Boolean {
                                    val slider = currentSliderAdapter
                                    val thumbRange = thumbPixelRange(slider, scrollThickness)
                                    return isPointerOnShaftSegment(
                                        position = currentPosition,
                                        isVertical = isVertical,
                                        thicknessPx = scrollThickness.toFloat(),
                                        trackStartPx = trackStart,
                                        trackEndPx = trackEnd,
                                        thumbRange = thumbRange,
                                        expectedDirection = direction,
                                    )
                                }

                                suspend fun performPageScroll() {
                                    val slider = currentSliderAdapter
                                    val pageStep = calculatePageScrollStep(
                                        viewportSize = slider.adapter.viewportSize,
                                        lineOverlapPx = lineStepPx.toDouble(),
                                    )
                                    if (pageStep > 0.0) {
                                        val target = (slider.adapter.scrollOffset + direction * pageStep)
                                            .coerceIn(0.0, slider.adapter.maxScrollOffset)
                                        slider.adapter.scrollTo(target)
                                    }
                                }

                                val repeatJob = pointerScope.launch {
                                    performPageScroll()
                                    if (!isInsideTargetSegment()) {
                                        pressedShaftDirection = 0
                                    }
                                    delay(DelayBeforeSecondScrollOnTrackPress)
                                    while (isActive) {
                                        if (isInsideTargetSegment()) {
                                            pressedShaftDirection = direction
                                            performPageScroll()
                                            if (!isInsideTargetSegment()) {
                                                pressedShaftDirection = 0
                                            }
                                        } else {
                                            pressedShaftDirection = 0
                                        }
                                        delay(DelayBetweenScrollsOnTrackPress)
                                    }
                                }

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                        currentPosition = change.position
                                        pressedShaftDirection = if (change.pressed && isInsideTargetSegment()) {
                                            direction
                                        } else {
                                            0
                                        }
                                        if (!change.pressed) {
                                            change.consume()
                                            break
                                        }
                                        change.consume()
                                    }
                                } finally {
                                    repeatJob.cancel()
                                    pressedShaftDirection = 0
                                }
                            }
                        }
                    }
                }
            },
        content = {
            ScrollbarArrowButton(
                enabled = decreaseEnabled,
                rotationDegrees = if (isVertical) 180f else 90f,
                contentDescription = "Decrease scrolling",
                onStep = {
                    val delta = if (reverseLayout) lineStepPx else -lineStepPx
                    scope.launch { adapter.scrollBy(delta) }
                },
            )

            Box(
                modifier = Modifier
                    .background(Win9xTheme.colorScheme.buttonFace)
                    .windowBorder(),
            )

            ScrollbarArrowButton(
                enabled = increaseEnabled,
                rotationDegrees = if (isVertical) 0f else -90f,
                contentDescription = "Increase scrolling",
                onStep = {
                    val delta = if (reverseLayout) -lineStepPx else lineStepPx
                    scope.launch { adapter.scrollBy(delta) }
                },
            )
        },
        measurePolicy = measurePolicy,
    )
}

@Composable
private fun ScrollbarArrowButton(
    enabled: Boolean,
    rotationDegrees: Float,
    contentDescription: String,
    onStep: () -> Unit,
) {
    val colorScheme = Win9xTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val borders = innerButtonBorders()
    val arrowPainter = rememberVectorPainter(Icons.ArrowDown)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .background(colorScheme.buttonFace)
            .win9xBorder(if (isPressed && enabled) borders.pressed else borders.normal)
            .focusProperties { canFocus = false }
            .win9xAutoRepeatPress(
                interactionSource = interactionSource,
                enabled = enabled,
                onStep = onStep,
            ),
    ) {
        val pressOffset = if (isPressed && enabled) 1.dp else 0.dp
        if (enabled) {
            Image(
                painter = arrowPainter,
                contentDescription = contentDescription,
                colorFilter = ColorFilter.tint(colorScheme.buttonText),
                modifier = Modifier
                    .offset(x = pressOffset, y = pressOffset)
                    .rotate(rotationDegrees),
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = arrowPainter,
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colorScheme.buttonHighlight),
                    modifier = Modifier
                        .offset { IntOffset(1.dp.roundToPx(), 1.dp.roundToPx()) }
                        .rotate(rotationDegrees),
                )
                Image(
                    painter = arrowPainter,
                    contentDescription = contentDescription,
                    colorFilter = ColorFilter.tint(colorScheme.grayText),
                    modifier = Modifier.rotate(rotationDegrees),
                )
            }
        }
    }
}

private fun horizontalMeasurePolicy(
    adapter: SliderAdapter,
    setTrackLength: (Int) -> Unit,
    sliderSize: Int,
    showThumb: Boolean,
) = object : MeasurePolicy {
    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): MeasureResult {
        val totalWidth = if (constraints.hasBoundedWidth) {
            constraints.maxWidth.coerceAtLeast(0)
        } else {
            constraints.minWidth.coerceAtLeast(sliderSize * 2)
        }
        val buttonWidth = sliderSize.coerceAtMost(totalWidth / 2)
        val height = constraints.constrainHeight(sliderSize)
        val decreasePlaceable = measurables[0].measure(Constraints.fixed(buttonWidth, height))
        val increasePlaceable = measurables[2].measure(Constraints.fixed(buttonWidth, height))
        setTrackLength((totalWidth - decreasePlaceable.width - increasePlaceable.width).coerceAtLeast(0))

        val pixelRange = if (showThumb) thumbPixelRange(adapter, buttonWidth) else IntRange.EMPTY
        val sliderPlaceable = if (showThumb && pixelRange.size > 0) {
            measurables[1].measure(Constraints.fixed(pixelRange.size, height))
        } else {
            null
        }

        return layout(totalWidth, height) {
            decreasePlaceable.place(0, 0)
            sliderPlaceable?.place(pixelRange.first, 0)
            increasePlaceable.place(totalWidth - increasePlaceable.width, 0)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ) = 0

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ) = 0

    override fun IntrinsicMeasureScope.minIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
    ) = sliderSize

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
    ) = sliderSize
}

private fun verticalMeasurePolicy(
    sliderAdapter: SliderAdapter,
    setTrackLength: (Int) -> Unit,
    sliderSize: Int,
    showThumb: Boolean,
) = object : MeasurePolicy {
    override fun MeasureScope.measure(
        measurables: List<Measurable>,
        constraints: Constraints,
    ): MeasureResult {
        val totalHeight = if (constraints.hasBoundedHeight) {
            constraints.maxHeight.coerceAtLeast(0)
        } else {
            constraints.minHeight.coerceAtLeast(sliderSize * 2)
        }
        val buttonHeight = sliderSize.coerceAtMost(totalHeight / 2)
        val width = constraints.constrainWidth(sliderSize)
        val decreasePlaceable = measurables[0].measure(Constraints.fixed(width, buttonHeight))
        val increasePlaceable = measurables[2].measure(Constraints.fixed(width, buttonHeight))
        setTrackLength((totalHeight - decreasePlaceable.height - increasePlaceable.height).coerceAtLeast(0))

        val pixelRange = if (showThumb) thumbPixelRange(sliderAdapter, buttonHeight) else IntRange.EMPTY
        val sliderPlaceable = if (showThumb && pixelRange.size > 0) {
            measurables[1].measure(Constraints.fixed(width, pixelRange.size))
        } else {
            null
        }

        return layout(width, totalHeight) {
            decreasePlaceable.place(0, 0)
            sliderPlaceable?.place(0, pixelRange.first)
            increasePlaceable.place(0, totalHeight - increasePlaceable.height)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ) = sliderSize

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
    ) = sliderSize

    override fun IntrinsicMeasureScope.minIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
    ) = 0

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
    ) = 0
}

private val IntRange.size get() = if (isEmpty()) 0 else last + 1 - first

private fun thumbPixelRange(sliderAdapter: SliderAdapter, sliderSize: Int): IntRange {
    val length = sliderAdapter.thumbSize.roundToInt()
    if (length <= 0) return IntRange.EMPTY
    val start = sliderAdapter.position.roundToInt() + sliderSize
    val endExclusive = start + length

    return start until endExclusive
}

/**
 * The delay between the 1st and 2nd scroll while the scrollbar track is pressed outside the thumb.
 */
internal const val DelayBeforeSecondScrollOnTrackPress: Long = 300L

/**
 * The delay between each subsequent (after the 2nd) scroll while the scrollbar track is pressed
 * outside the thumb.
 */
internal const val DelayBetweenScrollsOnTrackPress: Long = 100L
