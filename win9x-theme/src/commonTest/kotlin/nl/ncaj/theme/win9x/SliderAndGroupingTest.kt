package nl.ncaj.theme.win9x

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.ui.unit.Constraints
import nl.ncaj.theme.win9x.controls.SliderTickPlacement
import nl.ncaj.theme.win9x.controls.applySliderKeyDelta
import nl.ncaj.theme.win9x.controls.isSliderEndTick
import nl.ncaj.theme.win9x.controls.resolveGroupingContentConstraints
import nl.ncaj.theme.win9x.controls.resolveSliderThumbShape
import nl.ncaj.theme.win9x.controls.resolveSliderTickStartPx
import nl.ncaj.theme.win9x.controls.resolveSliderVisualState
import nl.ncaj.theme.win9x.controls.shouldShowGroupingLabel
import nl.ncaj.theme.win9x.controls.sliderPageStep
import nl.ncaj.theme.win9x.controls.stepToTrackOffset
import nl.ncaj.theme.win9x.controls.trackOffsetToStep
import nl.ncaj.theme.win9x.vector.SliderThumbShape
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SliderAndGroupingTest {

    @Test
    fun thumbShapeMatchesOrientationAndTickPlacement() {
        assertEquals(
            SliderThumbShape.PointDown,
            resolveSliderThumbShape(Orientation.Horizontal, SliderTickPlacement.BottomOrRight),
        )
        assertEquals(
            SliderThumbShape.PointUp,
            resolveSliderThumbShape(Orientation.Horizontal, SliderTickPlacement.TopOrLeft),
        )
        assertEquals(
            SliderThumbShape.HorizontalRectangle,
            resolveSliderThumbShape(Orientation.Horizontal, SliderTickPlacement.Both),
        )
        assertEquals(
            SliderThumbShape.HorizontalRectangle,
            resolveSliderThumbShape(Orientation.Horizontal, SliderTickPlacement.None),
        )
        assertEquals(
            SliderThumbShape.PointRight,
            resolveSliderThumbShape(Orientation.Vertical, SliderTickPlacement.BottomOrRight),
        )
        assertEquals(
            SliderThumbShape.PointLeft,
            resolveSliderThumbShape(Orientation.Vertical, SliderTickPlacement.TopOrLeft),
        )
        assertEquals(
            SliderThumbShape.VerticalRectangle,
            resolveSliderThumbShape(Orientation.Vertical, SliderTickPlacement.Both),
        )
        assertEquals(
            SliderThumbShape.VerticalRectangle,
            resolveSliderThumbShape(Orientation.Vertical, SliderTickPlacement.None),
        )
    }

    @Test
    fun horizontalStepAndTrackOffsetRoundTripAccurately() {
        assertEquals(0f, stepToTrackOffset(step = 0, steps = 5, trackSpanPx = 100f))
        assertEquals(50f, stepToTrackOffset(step = 2, steps = 5, trackSpanPx = 100f))
        assertEquals(100f, stepToTrackOffset(step = 4, steps = 5, trackSpanPx = 100f))

        assertEquals(0, trackOffsetToStep(offsetPx = -10f, steps = 5, trackSpanPx = 100f))
        assertEquals(2, trackOffsetToStep(offsetPx = 48f, steps = 5, trackSpanPx = 100f))
        assertEquals(4, trackOffsetToStep(offsetPx = 120f, steps = 5, trackSpanPx = 100f))
    }

    @Test
    fun verticalInvertedStepPlacesZeroAtBottomAndMaxAtTop() {
        assertEquals(100f, stepToTrackOffset(step = 0, steps = 5, trackSpanPx = 100f, inverted = true))
        assertEquals(0f, stepToTrackOffset(step = 4, steps = 5, trackSpanPx = 100f, inverted = true))

        assertEquals(4, trackOffsetToStep(offsetPx = 0f, steps = 5, trackSpanPx = 100f, inverted = true))
        assertEquals(0, trackOffsetToStep(offsetPx = 100f, steps = 5, trackSpanPx = 100f, inverted = true))
        assertEquals(2, trackOffsetToStep(offsetPx = 50f, steps = 5, trackSpanPx = 100f, inverted = true))
    }

    @Test
    fun tickStartSnapsToRoundedThumbCenterAndIdentifiesEndTicks() {
        // 2x density: width 200, thumb 22, trackSpan 178, tickThickness 2 -> half offset = 10
        assertEquals(10, resolveSliderTickStartPx(0, 5, 178f, thumbMainSizePx = 22, tickThicknessPx = 2))
        assertEquals(55, resolveSliderTickStartPx(1, 5, 178f, thumbMainSizePx = 22, tickThicknessPx = 2))
        assertEquals(99, resolveSliderTickStartPx(2, 5, 178f, thumbMainSizePx = 22, tickThicknessPx = 2))
        assertEquals(144, resolveSliderTickStartPx(3, 5, 178f, thumbMainSizePx = 22, tickThicknessPx = 2))
        assertEquals(188, resolveSliderTickStartPx(4, 5, 178f, thumbMainSizePx = 22, tickThicknessPx = 2))

        assertTrue(isSliderEndTick(0, 5))
        assertFalse(isSliderEndTick(1, 5))
        assertFalse(isSliderEndTick(2, 5))
        assertTrue(isSliderEndTick(4, 5))
    }

    @Test
    fun visualStateDithersThumbWhenPressedOrDisabledAndEngravesDisabledTicks() {
        val scheme = ColorScheme()

        val idle = resolveSliderVisualState(enabled = true, isPressed = false, colorScheme = scheme)
        assertFalse(idle.ditherThumb)
        assertEquals(scheme.buttonDarkShadow, idle.trackInnerStartTopColor)
        assertEquals(scheme.buttonDarkShadow, idle.tickColor)
        assertNull(idle.tickHighlightColor)

        val pressed = resolveSliderVisualState(enabled = true, isPressed = true, colorScheme = scheme)
        assertTrue(pressed.ditherThumb)
        assertEquals(scheme.buttonDarkShadow, pressed.trackInnerStartTopColor)
        assertNull(pressed.tickHighlightColor)

        val disabled = resolveSliderVisualState(enabled = false, isPressed = false, colorScheme = scheme)
        assertTrue(disabled.ditherThumb)
        assertEquals(scheme.buttonFace, disabled.trackInnerStartTopColor)
        assertEquals(scheme.grayText, disabled.tickColor)
        assertEquals(scheme.buttonHighlight, disabled.tickHighlightColor)
    }

    @Test
    fun sliderKeyDeltasAndPageStepClampToBounds() {
        assertEquals(1, sliderPageStep(steps = 4))
        assertEquals(2, sliderPageStep(steps = 11))
        assertEquals(0, applySliderKeyDelta(currentStep = 1, steps = 5, delta = -3))
        assertEquals(4, applySliderKeyDelta(currentStep = 3, steps = 5, delta = 4))
        assertEquals(2, applySliderKeyDelta(currentStep = 1, steps = 5, delta = 1))
    }

    @Test
    fun groupingLabelVisibilityHandlesNullAndBlankLabels() {
        assertFalse(shouldShowGroupingLabel(null))
        assertFalse(shouldShowGroupingLabel(""))
        assertFalse(shouldShowGroupingLabel("   "))
        assertTrue(shouldShowGroupingLabel("Options"))
    }

    @Test
    fun groupingContentConstraintsWrapWhenBoundedWithoutFixedMinHeight() {
        val wrapped = resolveGroupingContentConstraints(
            constraints = Constraints(minWidth = 300, maxWidth = 300, minHeight = 0, maxHeight = 800),
            halfTextHeight = 7,
        )
        assertEquals(0, wrapped.minHeight)
        assertEquals(793, wrapped.maxHeight)

        val fixed = resolveGroupingContentConstraints(
            constraints = Constraints.fixed(width = 200, height = 160),
            halfTextHeight = 7,
        )
        assertEquals(153, fixed.minHeight)
        assertEquals(153, fixed.maxHeight)

        val unbounded = resolveGroupingContentConstraints(
            constraints = Constraints(minWidth = 0, maxWidth = 400, minHeight = 0, maxHeight = Constraints.Infinity),
            halfTextHeight = 7,
        )
        assertEquals(0, unbounded.minHeight)
        assertEquals(Constraints.Infinity, unbounded.maxHeight)
    }
}
