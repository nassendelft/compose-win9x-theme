package nl.ncaj.theme.win9x

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InputAndContextMenuTest {

    @Test
    fun isPositionInBoundsChecksInclusiveEdges() {
        val size = IntSize(100, 40)

        assertTrue(isPositionInBounds(Offset(0f, 0f), size))
        assertTrue(isPositionInBounds(Offset(50f, 20f), size))
        assertTrue(isPositionInBounds(Offset(100f, 40f), size))

        assertFalse(isPositionInBounds(Offset(-1f, 20f), size))
        assertFalse(isPositionInBounds(Offset(50f, -0.5f), size))
        assertFalse(isPositionInBounds(Offset(101f, 20f), size))
        assertFalse(isPositionInBounds(Offset(50f, 41f), size))
    }

    @Test
    fun clampPopupPositionKeepsInBoundsAnchorUnchanged() {
        val position = clampPopupPosition(
            anchor = IntOffset(100, 80),
            popupSize = IntSize(120, 150),
            windowSize = IntSize(800, 600),
        )
        assertEquals(IntOffset(100, 80), position)
    }

    @Test
    fun clampPopupPositionFlipsLeftAndUpWhenOverflowingBottomRight() {
        val position = clampPopupPosition(
            anchor = IntOffset(750, 550),
            popupSize = IntSize(120, 150),
            windowSize = IntSize(800, 600),
        )
        assertEquals(IntOffset(630, 400), position)
    }

    @Test
    fun clampPopupPositionClampsWhenPopupExceedsAvailableFlipSpace() {
        val position = clampPopupPosition(
            anchor = IntOffset(50, 50),
            popupSize = IntSize(120, 150),
            windowSize = IntSize(100, 100),
        )
        assertEquals(IntOffset(0, 0), position)
    }

    @Test
    fun clampPopupPositionRespectsMultiMonitorAndScreenInsetsBounds() {
        // Secondary monitor to the left of primary with a 25px top menu bar and 40px bottom dock
        val screenBounds = IntRect(left = -1920, top = 25, right = 0, bottom = 1040)

        // Escapes calling window freely when within screen bounds
        val insideScreen = clampPopupPosition(
            anchor = IntOffset(-500, 300),
            popupSize = IntSize(140, 200),
            bounds = screenBounds,
        )
        assertEquals(IntOffset(-500, 300), insideScreen)

        // Overflows right and bottom screen edges -> flips left and up within screen bounds
        val bottomRight = clampPopupPosition(
            anchor = IntOffset(-50, 980),
            popupSize = IntSize(140, 200),
            bounds = screenBounds,
        )
        assertEquals(IntOffset(-190, 780), bottomRight)

        // Anchor above top screen inset -> clamped to top inset
        val aboveTopInset = clampPopupPosition(
            anchor = IntOffset(-1950, 10),
            popupSize = IntSize(140, 200),
            bounds = screenBounds,
        )
        assertEquals(IntOffset(-1920, 25), aboveTopInset)
    }
}
