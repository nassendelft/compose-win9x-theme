package nl.ncaj.theme.win9x

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Constraints
import nl.ncaj.theme.win9x.controls.ScrollbarAdapter
import nl.ncaj.theme.win9x.controls.SliderAdapter
import nl.ncaj.theme.win9x.controls.calculatePageScrollStep
import nl.ncaj.theme.win9x.controls.firstEnabledTabIndex
import nl.ncaj.theme.win9x.controls.isPointerOnShaftSegment
import nl.ncaj.theme.win9x.controls.isPointerWithinThumbHotZone
import nl.ncaj.theme.win9x.controls.lastEnabledTabIndex
import nl.ncaj.theme.win9x.controls.layoutTabRows
import nl.ncaj.theme.win9x.controls.nextEnabledTabIndex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScrollbarAndTabsTest {

    private class FakeScrollbarAdapter(
        override val contentSize: Double,
        override val viewportSize: Double,
        initialOffset: Double = 0.0,
    ) : ScrollbarAdapter {
        private var offset: Double = initialOffset
        private val maxOffset: Double
            get() = (contentSize - viewportSize).coerceAtLeast(0.0)

        override val scrollOffset: Double
            get() = offset

        override val canScrollForward: Boolean
            get() = offset < maxOffset

        override val canScrollBackward: Boolean
            get() = offset > 0.0

        override suspend fun scrollTo(scrollOffset: Double) {
            offset = scrollOffset.coerceIn(0.0, maxOffset)
        }

        override suspend fun scrollBy(value: Float) {
            scrollTo(offset + value.toDouble())
        }
    }

    @Test
    fun pageScrollStepSubtractsOneLineOverlap() {
        assertEquals(184.0, calculatePageScrollStep(viewportSize = 200.0, lineOverlapPx = 16.0))
        assertEquals(12.0, calculatePageScrollStep(viewportSize = 12.0, lineOverlapPx = 16.0))
        assertEquals(0.0, calculatePageScrollStep(viewportSize = 0.0, lineOverlapPx = 16.0))
    }

    @Test
    fun thumbHotZoneRespectsPerpendicularMargin() {
        assertTrue(isPointerWithinThumbHotZone(crossCoord = 7f, thicknessPx = 15f, hotZoneMarginPx = 100f))
        assertTrue(isPointerWithinThumbHotZone(crossCoord = -100f, thicknessPx = 15f, hotZoneMarginPx = 100f))
        assertTrue(isPointerWithinThumbHotZone(crossCoord = 115f, thicknessPx = 15f, hotZoneMarginPx = 100f))
        assertFalse(isPointerWithinThumbHotZone(crossCoord = -101f, thicknessPx = 15f, hotZoneMarginPx = 100f))
        assertFalse(isPointerWithinThumbHotZone(crossCoord = 116f, thicknessPx = 15f, hotZoneMarginPx = 100f))
    }

    @Test
    fun shaftSegmentHitTestingDetectsDirectionAndBounds() {
        val thumbRange = 60..90
        // Vertical scrollbar: axis = y, cross = x
        assertTrue(
            isPointerOnShaftSegment(
                position = Offset(x = 8f, y = 30f),
                isVertical = true,
                thicknessPx = 15f,
                trackStartPx = 15f,
                trackEndPx = 185f,
                thumbRange = thumbRange,
                expectedDirection = -1,
            ),
        )
        assertTrue(
            isPointerOnShaftSegment(
                position = Offset(x = 8f, y = 130f),
                isVertical = true,
                thicknessPx = 15f,
                trackStartPx = 15f,
                trackEndPx = 185f,
                thumbRange = thumbRange,
                expectedDirection = 1,
            ),
        )
        // Pointer on the thumb itself does not match either shaft direction
        assertFalse(
            isPointerOnShaftSegment(
                position = Offset(x = 8f, y = 75f),
                isVertical = true,
                thicknessPx = 15f,
                trackStartPx = 15f,
                trackEndPx = 185f,
                thumbRange = thumbRange,
                expectedDirection = -1,
            ),
        )
        // Pointer dragged outside scrollbar cross-bounds pauses shaft auto-repeat
        assertFalse(
            isPointerOnShaftSegment(
                position = Offset(x = 25f, y = 130f),
                isVertical = true,
                thicknessPx = 15f,
                trackStartPx = 15f,
                trackEndPx = 185f,
                thumbRange = thumbRange,
                expectedDirection = 1,
            ),
        )
        // Horizontal scrollbar: axis = x, cross = y
        assertTrue(
            isPointerOnShaftSegment(
                position = Offset(x = 120f, y = 5f),
                isVertical = false,
                thicknessPx = 15f,
                trackStartPx = 15f,
                trackEndPx = 185f,
                thumbRange = thumbRange,
                expectedDirection = 1,
            ),
        )
    }

    @Test
    fun sliderAdapterSnapBackAndReentryRestoresAndResumesScroll() {
        val fake = FakeScrollbarAdapter(contentSize = 1000.0, viewportSize = 200.0, initialOffset = 200.0)
        // trackSize = 200, visiblePart = 0.2 -> thumbSize = 40, movableTrack = 160, maxScrollOffset = 800
        // scrollScale = 160 / 800 = 0.2 -> initial position = 40.0
        val slider = SliderAdapter(
            adapter = fake,
            trackSize = 200,
            minHeight = 15,
            reverseLayout = false,
        )
        assertTrue(slider.isScrollable)
        assertEquals(40.0, slider.thumbSize)
        assertEquals(40.0, slider.position)

        slider.onDragStarted()
        slider.onDragOffsetFromStart(axisDeltaFromStart = 40f, withinHotZone = true)
        assertEquals(400.0, fake.scrollOffset)

        // Dragging outside the hot zone snaps back to the pre-drag scroll offset
        slider.onDragOffsetFromStart(axisDeltaFromStart = 60f, withinHotZone = false)
        assertEquals(200.0, fake.scrollOffset)

        // Re-entering the hot zone resumes dragging relative to the drag start position
        slider.onDragOffsetFromStart(axisDeltaFromStart = 60f, withinHotZone = true)
        assertEquals(500.0, fake.scrollOffset)
    }

    @Test
    fun sliderAdapterReportsNotScrollableWhenContentFitsViewport() {
        val fake = FakeScrollbarAdapter(contentSize = 150.0, viewportSize = 200.0)
        val slider = SliderAdapter(
            adapter = fake,
            trackSize = 200,
            minHeight = 15,
            reverseLayout = false,
        )
        assertFalse(slider.isScrollable)
    }

    @Test
    fun singleRowTabsKeepNaturalWidths() {
        val layout = layoutTabRows(
            tabWidths = listOf(50, 60, 40),
            maxWidth = 300,
            selectedTabIndex = 1,
            edgeInsetPx = 2,
        )
        assertEquals(1, layout.rows.size)
        assertEquals(listOf(50, 60, 40), layout.rows[0].map { it.width })
        assertEquals(listOf(2, 52, 112), layout.rows[0].map { it.x })
        assertEquals(154, layout.totalWidth)
    }

    @Test
    fun multiRowTabsWrapJustifyAndBringSelectedRowToFront() {
        // innerMaxWidth = 200 - 4 = 196
        // Row A: [70, 70] = 140
        // Row B: [80, 70] = 150
        // Row C: [90]     = 90
        val layout = layoutTabRows(
            tabWidths = listOf(70, 70, 80, 70, 90),
            maxWidth = 200,
            selectedTabIndex = 0, // in Row A -> Row A must move to the bottom (front)
            edgeInsetPx = 2,
        )
        assertEquals(3, layout.rows.size)
        // Relative order of non-selected rows is preserved (Row B, Row C), selected Row A is last
        assertEquals(listOf(2, 3), layout.rows[0].map { it.tabIndex })
        assertEquals(listOf(4), layout.rows[1].map { it.tabIndex })
        assertEquals(listOf(0, 1), layout.rows[2].map { it.tabIndex })

        // Every row is justified to fill the exact inner width (196px)
        for (row in layout.rows) {
            assertEquals(196, row.sumOf { it.width })
            assertEquals(2, row.first().x)
        }
        assertEquals(200, layout.totalWidth)
    }

    @Test
    fun unboundedTabLayoutKeepsAllTabsInSingleRowAndEmptyReturnsZero() {
        val empty = layoutTabRows(emptyList(), maxWidth = 200, selectedTabIndex = 0, edgeInsetPx = 2)
        assertTrue(empty.rows.isEmpty())
        assertEquals(0, empty.totalWidth)

        val unbounded = layoutTabRows(
            tabWidths = listOf(100, 120, 140),
            maxWidth = Constraints.Infinity,
            selectedTabIndex = 2,
            edgeInsetPx = 2,
        )
        assertEquals(1, unbounded.rows.size)
        assertEquals(listOf(100, 120, 140), unbounded.rows[0].map { it.width })
        assertEquals(364, unbounded.totalWidth)
    }

    @Test
    fun tabKeyboardNavigationSkipsDisabledTabsAndRespectsWrapping() {
        val enabled: (Int) -> Boolean = { it != 2 && it != 4 }
        // Tabs: 0(en), 1(en), 2(dis), 3(en), 4(dis)
        assertEquals(3, nextEnabledTabIndex(tabCount = 5, currentIndex = 1, delta = 1, wrap = false, isEnabled = enabled))
        assertNull(nextEnabledTabIndex(tabCount = 5, currentIndex = 3, delta = 1, wrap = false, isEnabled = enabled))
        assertEquals(0, nextEnabledTabIndex(tabCount = 5, currentIndex = 3, delta = 1, wrap = true, isEnabled = enabled))
        assertEquals(3, nextEnabledTabIndex(tabCount = 5, currentIndex = 0, delta = -1, wrap = true, isEnabled = enabled))
        assertNull(nextEnabledTabIndex(tabCount = 5, currentIndex = 0, delta = -1, wrap = false, isEnabled = enabled))
        assertEquals(0, firstEnabledTabIndex(tabCount = 5, isEnabled = enabled))
        assertEquals(3, lastEnabledTabIndex(tabCount = 5, isEnabled = enabled))
        assertNull(nextEnabledTabIndex(tabCount = 3, currentIndex = 0, delta = 1, wrap = true, isEnabled = { false }))
    }
}
