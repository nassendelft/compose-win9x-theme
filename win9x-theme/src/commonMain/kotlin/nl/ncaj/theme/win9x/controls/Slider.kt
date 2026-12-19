package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.ColorScheme
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.focusDashIndication
import nl.ncaj.theme.win9x.vector.Icons
import nl.ncaj.theme.win9x.vector.SliderThumbShape
import nl.ncaj.theme.win9x.vector.sliderThumb
import nl.ncaj.theme.win9x.win9xBorder
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Tick-mark placement for a [Slider].
 */
enum class SliderTickPlacement {
    /** No tick marks; renders a rectangular thumb. */
    None,

    /** Tick marks above a horizontal slider or to the left of a vertical slider; renders a pointed thumb. */
    TopOrLeft,

    /** Tick marks below a horizontal slider or to the right of a vertical slider; renders a pointed thumb. */
    BottomOrRight,

    /** Tick marks on both sides; renders a rectangular thumb. */
    Both,
}

internal data class SliderVisualState(
    val ditherThumb: Boolean,
    val trackInnerStartTopColor: Color,
    val tickColor: Color,
    val tickHighlightColor: Color?,
)

internal fun resolveSliderVisualState(
    enabled: Boolean,
    isPressed: Boolean,
    colorScheme: ColorScheme,
): SliderVisualState = SliderVisualState(
    ditherThumb = !enabled || isPressed,
    trackInnerStartTopColor = if (enabled) colorScheme.buttonDarkShadow else colorScheme.buttonFace,
    tickColor = if (enabled) colorScheme.buttonDarkShadow else colorScheme.grayText,
    tickHighlightColor = if (enabled) null else colorScheme.buttonHighlight,
)

internal fun resolveSliderThumbShape(
    orientation: Orientation,
    tickPlacement: SliderTickPlacement,
): SliderThumbShape = when (orientation) {
    Orientation.Horizontal -> when (tickPlacement) {
        SliderTickPlacement.BottomOrRight -> SliderThumbShape.PointDown
        SliderTickPlacement.TopOrLeft -> SliderThumbShape.PointUp
        SliderTickPlacement.None, SliderTickPlacement.Both -> SliderThumbShape.HorizontalRectangle
    }

    Orientation.Vertical -> when (tickPlacement) {
        SliderTickPlacement.BottomOrRight -> SliderThumbShape.PointRight
        SliderTickPlacement.TopOrLeft -> SliderThumbShape.PointLeft
        SliderTickPlacement.None, SliderTickPlacement.Both -> SliderThumbShape.VerticalRectangle
    }
}

internal fun stepToTrackOffset(
    step: Int,
    steps: Int,
    trackSpanPx: Float,
    inverted: Boolean = false,
): Float {
    if (steps <= 1 || trackSpanPx <= 0f) return 0f
    val clamped = step.coerceIn(0, steps - 1)
    val fraction = clamped.toFloat() / (steps - 1).toFloat()
    val resolvedFraction = if (inverted) 1f - fraction else fraction
    return resolvedFraction * trackSpanPx
}

internal fun trackOffsetToStep(
    offsetPx: Float,
    steps: Int,
    trackSpanPx: Float,
    inverted: Boolean = false,
): Int {
    if (steps <= 1 || trackSpanPx <= 0f) return 0
    val rawFraction = (offsetPx / trackSpanPx).coerceIn(0f, 1f)
    val resolvedFraction = if (inverted) 1f - rawFraction else rawFraction
    return (resolvedFraction * (steps - 1)).roundToInt().coerceIn(0, steps - 1)
}

internal fun resolveSliderTickStartPx(
    step: Int,
    steps: Int,
    trackSpanPx: Float,
    thumbMainSizePx: Int,
    tickThicknessPx: Int,
    inverted: Boolean = false,
): Int {
    val thumbStartPx = stepToTrackOffset(step, steps, trackSpanPx, inverted).roundToInt()
    return thumbStartPx + (thumbMainSizePx - tickThicknessPx) / 2
}

internal fun isSliderEndTick(index: Int, steps: Int): Boolean =
    index == 0 || index == steps - 1

internal fun sliderPageStep(steps: Int): Int = ((steps - 1) / 5).coerceAtLeast(1)

internal fun applySliderKeyDelta(
    currentStep: Int,
    steps: Int,
    delta: Int,
): Int = (currentStep + delta).coerceIn(0, (steps - 1).coerceAtLeast(0))

@Composable
fun Slider(
    step: Int,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = 10,
    enabled: Boolean = true,
    orientation: Orientation = Orientation.Horizontal,
    tickPlacement: SliderTickPlacement = SliderTickPlacement.BottomOrRight,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    require(steps >= 2) { "Number of steps must be 2 or larger" }

    val effectiveEnabled = enabled && LocalContentEnabled.current
    val clampedStep = step.coerceIn(0, steps - 1)
    val currentStep by rememberUpdatedState(clampedStep)
    val currentOnStep by rememberUpdatedState(onStep)
    val isPressed by interactionSource.collectIsPressedAsState()
    val focusRequester = remember { FocusRequester() }
    val colorScheme = Win9xTheme.colorScheme
    val density = LocalDensity.current

    val isVertical = orientation == Orientation.Vertical
    val showStartTicks = tickPlacement == SliderTickPlacement.TopOrLeft || tickPlacement == SliderTickPlacement.Both
    val showEndTicks = tickPlacement == SliderTickPlacement.BottomOrRight || tickPlacement == SliderTickPlacement.Both
    val thumbShape = resolveSliderThumbShape(orientation, tickPlacement)
    val thumbMainSizePx = with(density) { 11.dp.roundToPx() }
    val visualState = resolveSliderVisualState(
        enabled = effectiveEnabled,
        isPressed = isPressed,
        colorScheme = colorScheme,
    )

    val thumbVector = remember(
        thumbShape,
        colorScheme.buttonHighlight,
        colorScheme.buttonFace,
        colorScheme.buttonShadow,
        colorScheme.buttonDarkShadow,
        visualState.ditherThumb,
    ) {
        Icons.sliderThumb(
            shape = thumbShape,
            highlightColor = colorScheme.buttonHighlight,
            faceColor = colorScheme.buttonFace,
            shadowColor = colorScheme.buttonShadow,
            frameColor = colorScheme.buttonDarkShadow,
            ditherColor = if (visualState.ditherThumb) colorScheme.buttonHighlight else null,
        )
    }

    val policy = remember(clampedStep, steps, isVertical, showStartTicks, showEndTicks) {
        MeasurePolicy { measurables, constraints ->
            val defaultMainAxisPx = 100.dp.roundToPx()
            val trackThicknessPx = 4.dp.roundToPx()
            val tickLengthPx = 4.dp.roundToPx()
            val tickGapPx = 3.dp.roundToPx()
            val startTickBand = if (showStartTicks) tickLengthPx + tickGapPx else 0
            val endTickBand = if (showEndTicks) tickLengthPx + tickGapPx else 0

            val thumbPlaceable = measurables[1].measure(Constraints())

            if (!isVertical) {
                val desiredWidth = if (constraints.hasFixedWidth) {
                    constraints.maxWidth
                } else {
                    max(defaultMainAxisPx, constraints.minWidth)
                }
                val width = constraints.constrainWidth(desiredWidth)
                val desiredHeight = startTickBand + thumbPlaceable.height + endTickBand
                val height = constraints.constrainHeight(desiredHeight)

                val trackPlaceable = measurables[0].measure(Constraints.fixed(width, trackThicknessPx))
                val startTicksPlaceable = if (showStartTicks) {
                    measurables[2].measure(Constraints.fixed(width, tickLengthPx))
                } else {
                    null
                }
                val endTicksPlaceable = if (showEndTicks) {
                    measurables[3].measure(Constraints.fixed(width, tickLengthPx))
                } else {
                    null
                }

                val availableThumbBand = (height - startTickBand - endTickBand).coerceAtLeast(thumbPlaceable.height)
                val thumbTop = startTickBand + (availableThumbBand - thumbPlaceable.height) / 2
                val trackTop = thumbTop + (thumbPlaceable.height - trackThicknessPx) / 2
                val trackSpan = (width - thumbPlaceable.width).coerceAtLeast(0).toFloat()
                val thumbX = stepToTrackOffset(clampedStep, steps, trackSpan, inverted = false).roundToInt()

                layout(width, height) {
                    trackPlaceable.place(0, trackTop)
                    startTicksPlaceable?.place(0, thumbTop - tickGapPx - tickLengthPx)
                    endTicksPlaceable?.place(0, thumbTop + thumbPlaceable.height + tickGapPx)
                    thumbPlaceable.place(thumbX, thumbTop)
                }
            } else {
                val desiredHeight = if (constraints.hasFixedHeight) {
                    constraints.maxHeight
                } else {
                    max(defaultMainAxisPx, constraints.minHeight)
                }
                val height = constraints.constrainHeight(desiredHeight)
                val desiredWidth = startTickBand + thumbPlaceable.width + endTickBand
                val width = constraints.constrainWidth(desiredWidth)

                val trackPlaceable = measurables[0].measure(Constraints.fixed(trackThicknessPx, height))
                val startTicksPlaceable = if (showStartTicks) {
                    measurables[2].measure(Constraints.fixed(tickLengthPx, height))
                } else {
                    null
                }
                val endTicksPlaceable = if (showEndTicks) {
                    measurables[3].measure(Constraints.fixed(tickLengthPx, height))
                } else {
                    null
                }

                val availableThumbBand = (width - startTickBand - endTickBand).coerceAtLeast(thumbPlaceable.width)
                val thumbLeft = startTickBand + (availableThumbBand - thumbPlaceable.width) / 2
                val trackLeft = thumbLeft + (thumbPlaceable.width - trackThicknessPx) / 2
                val trackSpan = (height - thumbPlaceable.height).coerceAtLeast(0).toFloat()
                val thumbY = stepToTrackOffset(clampedStep, steps, trackSpan, inverted = true).roundToInt()

                layout(width, height) {
                    trackPlaceable.place(trackLeft, 0)
                    startTicksPlaceable?.place(thumbLeft - tickGapPx - tickLengthPx, 0)
                    endTicksPlaceable?.place(thumbLeft + thumbPlaceable.width + tickGapPx, 0)
                    thumbPlaceable.place(thumbLeft, thumbY)
                }
            }
        }
    }

    Layout(
        modifier = modifier
            .focusRequester(focusRequester)
            .semantics {
                if (!effectiveEnabled) disabled()
                setProgress { targetValue ->
                    if (!effectiveEnabled) return@setProgress false
                    val targetStep = (targetValue.coerceIn(0f, 1f) * (steps - 1)).roundToInt()
                    if (targetStep != currentStep) {
                        currentOnStep(targetStep)
                    }
                    true
                }
            }
            .focusable(enabled = effectiveEnabled, interactionSource = interactionSource)
            .onKeyEvent { event ->
                if (!effectiveEnabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val nextStep = when (event.key) {
                    Key.DirectionRight, Key.DirectionUp -> applySliderKeyDelta(currentStep, steps, 1)
                    Key.DirectionLeft, Key.DirectionDown -> applySliderKeyDelta(currentStep, steps, -1)
                    Key.PageUp -> applySliderKeyDelta(currentStep, steps, sliderPageStep(steps))
                    Key.PageDown -> applySliderKeyDelta(currentStep, steps, -sliderPageStep(steps))
                    Key.MoveHome -> 0
                    Key.MoveEnd -> steps - 1
                    else -> return@onKeyEvent false
                }
                if (nextStep != currentStep) {
                    currentOnStep(nextStep)
                }
                true
            }
            .focusDashIndication(interactionSource)
            .padding(4.dp)
            .pointerInput(effectiveEnabled, steps, isVertical, thumbMainSizePx, interactionSource) {
                if (!effectiveEnabled) return@pointerInput
                val thumbMainSizeFloat = thumbMainSizePx.toFloat()
                awaitPointerEventScope {
                    while (true) {
                        val downEvent = awaitPointerEvent(PointerEventPass.Main)
                        if (downEvent.type != PointerEventType.Press) continue
                        val downChange = downEvent.changes.firstOrNull { it.pressed && !it.isConsumed } ?: continue
                        val isTouch = downEvent.changes.any { it.type == PointerType.Touch }
                        if (!isTouch && !downEvent.buttons.isPrimaryPressed) continue

                        val pointerId = downChange.id
                        downChange.consume()
                        focusRequester.requestFocus()

                        val press = PressInteraction.Press(downChange.position)
                        interactionSource.tryEmit(press)

                        val mainAxisLength = if (isVertical) size.height.toFloat() else size.width.toFloat()
                        val trackSpan = (mainAxisLength - thumbMainSizeFloat).coerceAtLeast(0f)
                        val downAxisPos = if (isVertical) downChange.position.y else downChange.position.x
                        val currentThumbStart = stepToTrackOffset(currentStep, steps, trackSpan, inverted = isVertical)
                        val pressedOnThumb = downAxisPos in currentThumbStart..(currentThumbStart + thumbMainSizeFloat)

                        var lastReportedStep = currentStep
                        if (!pressedOnThumb) {
                            val jumpedStep = trackOffsetToStep(
                                offsetPx = downAxisPos - thumbMainSizeFloat / 2f,
                                steps = steps,
                                trackSpanPx = trackSpan,
                                inverted = isVertical,
                            )
                            if (jumpedStep != lastReportedStep) {
                                lastReportedStep = jumpedStep
                                currentOnStep(jumpedStep)
                            }
                        }

                        var released = false
                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                val axisPos = if (isVertical) change.position.y else change.position.x
                                val nextStep = trackOffsetToStep(
                                    offsetPx = axisPos - thumbMainSizeFloat / 2f,
                                    steps = steps,
                                    trackSpanPx = trackSpan,
                                    inverted = isVertical,
                                )
                                if (nextStep != lastReportedStep) {
                                    lastReportedStep = nextStep
                                    currentOnStep(nextStep)
                                }
                                change.consume()
                                if (!change.pressed) {
                                    released = true
                                    break
                                }
                            }
                        } finally {
                            interactionSource.tryEmit(
                                if (released) PressInteraction.Release(press)
                                else PressInteraction.Cancel(press)
                            )
                        }
                    }
                }
            },
        content = {
            // Track groove
            Box(
                modifier = Modifier.win9xBorder(
                    outerStartTop = colorScheme.buttonShadow,
                    innerStartTop = visualState.trackInnerStartTopColor,
                    innerEndBottom = colorScheme.buttonLight,
                    outerEndBottom = colorScheme.buttonHighlight,
                    borderWidth = Win9xTheme.borderWidthPx,
                )
            )

            // Thumb
            Image(
                painter = rememberVectorPainter(thumbVector),
                contentDescription = null,
                modifier = Modifier.wrapContentSize(),
            )

            // Top / Left ticks
            SliderTicks(
                steps = steps,
                isVertical = isVertical,
                isStartSide = true,
                thumbMainSizePx = thumbMainSizePx,
                tickColor = visualState.tickColor,
                tickHighlightColor = visualState.tickHighlightColor,
            )

            // Bottom / Right ticks
            SliderTicks(
                steps = steps,
                isVertical = isVertical,
                isStartSide = false,
                thumbMainSizePx = thumbMainSizePx,
                tickColor = visualState.tickColor,
                tickHighlightColor = visualState.tickHighlightColor,
            )
        },
        measurePolicy = policy,
    )
}

@Composable
private fun SliderTicks(
    steps: Int,
    isVertical: Boolean,
    isStartSide: Boolean,
    thumbMainSizePx: Int,
    tickColor: Color,
    tickHighlightColor: Color?,
) {
    Canvas(modifier = Modifier) {
        val tickThicknessPx = 1.dp.roundToPx().coerceAtLeast(1)
        val longTickPx = 4.dp.roundToPx().coerceAtLeast(1)
        val shortTickPx = 3.dp.roundToPx().coerceAtLeast(1)

        if (!isVertical) {
            val trackSpan = (size.width - thumbMainSizePx).coerceAtLeast(0f)
            for (index in 0 until steps) {
                val tickLength = if (isSliderEndTick(index, steps)) longTickPx else shortTickPx
                val tickX = resolveSliderTickStartPx(
                    step = index,
                    steps = steps,
                    trackSpanPx = trackSpan,
                    thumbMainSizePx = thumbMainSizePx,
                    tickThicknessPx = tickThicknessPx,
                    inverted = false,
                ).toFloat()
                val tickY = if (isStartSide) size.height - tickLength else 0f
                val tickSize = Size(tickThicknessPx.toFloat(), tickLength.toFloat())
                if (tickHighlightColor != null) {
                    drawRect(
                        color = tickHighlightColor,
                        topLeft = Offset(tickX + tickThicknessPx, tickY + tickThicknessPx),
                        size = tickSize,
                    )
                }
                drawRect(
                    color = tickColor,
                    topLeft = Offset(tickX, tickY),
                    size = tickSize,
                )
            }
        } else {
            val trackSpan = (size.height - thumbMainSizePx).coerceAtLeast(0f)
            for (index in 0 until steps) {
                val tickLength = if (isSliderEndTick(index, steps)) longTickPx else shortTickPx
                val tickY = resolveSliderTickStartPx(
                    step = index,
                    steps = steps,
                    trackSpanPx = trackSpan,
                    thumbMainSizePx = thumbMainSizePx,
                    tickThicknessPx = tickThicknessPx,
                    inverted = true,
                ).toFloat()
                val tickX = if (isStartSide) size.width - tickLength else 0f
                val tickSize = Size(tickLength.toFloat(), tickThicknessPx.toFloat())
                if (tickHighlightColor != null) {
                    drawRect(
                        color = tickHighlightColor,
                        topLeft = Offset(tickX + tickThicknessPx, tickY + tickThicknessPx),
                        size = tickSize,
                    )
                }
                drawRect(
                    color = tickColor,
                    topLeft = Offset(tickX, tickY),
                    size = tickSize,
                )
            }
        }
    }
}
