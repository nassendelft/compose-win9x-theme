package nl.ncaj.theme.win9x

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import nl.ncaj.theme.win9x.controls.ListBoxSelectionMode
import nl.ncaj.theme.win9x.controls.ListBoxState
import nl.ncaj.theme.win9x.controls.TypeAheadMatcher
import nl.ncaj.theme.win9x.controls.calculateScrollTargetToReveal
import nl.ncaj.theme.win9x.controls.clampedDropDownVisibleItems
import nl.ncaj.theme.win9x.controls.computeDropDownPopupPosition
import nl.ncaj.theme.win9x.controls.findComboBoxPrefixMatch
import nl.ncaj.theme.win9x.controls.nextEnabledIndexInList
import nl.ncaj.theme.win9x.controls.shouldDismissPopupOnAnchorMove
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ListAndComboControlsTest {

    @Test
    fun focusWithUnselectedOrEmptyListBoxDoesNotCrash() {
        val unselected = ListBoxState(
            itemCount = 4,
            initialSelectedIndices = emptySet(),
            initialActiveIndex = -1,
        )
        unselected.disabledItems += 0
        unselected.ensureActiveIndexOnFocus()
        // Picks first enabled item for focus outline without forcing selection
        assertEquals(1, unselected.activeIndex)
        assertEquals(-1, unselected.selectedIndex)
        assertTrue(unselected.selectedIndices.isEmpty())

        val empty = ListBoxState(itemCount = 0)
        empty.ensureActiveIndexOnFocus()
        assertEquals(-1, empty.activeIndex)
        assertEquals(-1, empty.selectedIndex)
    }

    @Test
    fun singleSelectionSkipsDisabledItemsAndSupportsPageAndHomeEnd() {
        val state = ListBoxState(
            itemCount = 6,
            initialSelectedIndices = setOf(0),
            initialActiveIndex = 0,
            selectionMode = ListBoxSelectionMode.Single,
        )
        state.disabledItems += setOf(1, 4)

        assertEquals(2, state.nextEnabledIndex(from = 0, step = 1))
        state.onNavigateTo(2)
        assertEquals(setOf(2), state.selectedIndices)
        assertEquals(2, state.selectedIndex)

        assertEquals(5, state.lastEnabledIndex())
        assertEquals(0, state.firstEnabledIndex())
        assertEquals(5, state.pageTargetIndex(from = 0, pageDelta = 1, pageItemCount = 4))
        assertEquals(0, state.pageTargetIndex(from = 5, pageDelta = -1, pageItemCount = 10))
    }

    @Test
    fun extendedSelectionSupportsShiftRangeCtrlToggleAndCtrlArrowSpace() {
        val state = ListBoxState(
            itemCount = 6,
            initialSelectedIndices = setOf(0),
            initialActiveIndex = 0,
            selectionMode = ListBoxSelectionMode.Extended,
        )
        state.disabledItems += 2

        // Shift+Click from anchor 0 to 4 selects enabled items in 0..4 (skipping disabled 2)
        state.onItemClick(index = 4, shiftPressed = true)
        assertEquals(setOf(0, 1, 3, 4), state.selectedIndices)
        assertEquals(4, state.activeIndex)

        // Ctrl+Click toggles item 1 off without clearing others
        state.onItemClick(index = 1, ctrlPressed = true)
        assertEquals(setOf(0, 3, 4), state.selectedIndices)
        assertEquals(1, state.activeIndex)

        // Ctrl+Arrow moves focus outline without altering selection
        state.onNavigateTo(targetIndex = 5, ctrlPressed = true)
        assertEquals(5, state.activeIndex)
        assertEquals(setOf(0, 3, 4), state.selectedIndices)

        // Space toggles active item 5 into selection
        state.toggleActiveSelection()
        assertEquals(setOf(0, 3, 4, 5), state.selectedIndices)

        // Plain click collapses selection to single item
        state.onItemClick(index = 3)
        assertEquals(setOf(3), state.selectedIndices)
        assertEquals(3, state.selectedIndex)
    }

    @Test
    fun multipleSelectionTogglesIndependentlyAndKeepsSelectionOnArrowNavigation() {
        val state = ListBoxState(
            itemCount = 4,
            initialSelectedIndices = emptySet(),
            initialActiveIndex = 0,
            selectionMode = ListBoxSelectionMode.Multiple,
        )

        state.onItemClick(0)
        state.onItemClick(2)
        assertEquals(setOf(0, 2), state.selectedIndices)

        // Arrow navigation moves active focus caret without deselecting items
        state.onNavigateTo(1)
        assertEquals(1, state.activeIndex)
        assertEquals(setOf(0, 2), state.selectedIndices)

        // Space toggles item 1 on, then off
        state.toggleActiveSelection()
        assertEquals(setOf(0, 1, 2), state.selectedIndices)
        state.toggleActiveSelection()
        assertEquals(setOf(0, 2), state.selectedIndices)

        // Clicking selected item 0 toggles it off
        state.onItemClick(0)
        assertEquals(setOf(2), state.selectedIndices)
        assertFalse(state.isSelected(0))
        assertTrue(state.isSelected(2))
    }

    @Test
    fun typeAheadMatchesPrefixesCyclesSameCharAndResetsAfterTimeout() {
        val items = listOf("Apple", "Apricot", "Banana", "Cherry", "Cranberry")
        val enabled: (Int) -> Boolean = { it != 2 } // Banana disabled
        val matcher = TypeAheadMatcher(timeoutMillis = 800L)

        // Typing 'c' then 'r' within timeout narrows from Cherry -> Cranberry
        assertEquals(
            3,
            matcher.onCharacter('c', nowMillis = 100L, items.size, currentIndex = 0, { items[it] }, enabled),
        )
        assertEquals(
            4,
            matcher.onCharacter('r', nowMillis = 300L, items.size, currentIndex = 3, { items[it] }, enabled),
        )

        // After timeout (>800ms), typing 'a' starts fresh and cycles Apple -> Apricot -> Apple
        assertEquals(
            0,
            matcher.onCharacter('a', nowMillis = 1500L, items.size, currentIndex = 4, { items[it] }, enabled),
        )
        assertEquals(
            1,
            matcher.onCharacter('a', nowMillis = 1700L, items.size, currentIndex = 0, { items[it] }, enabled),
        )
        assertEquals(
            0,
            matcher.onCharacter('a', nowMillis = 1900L, items.size, currentIndex = 1, { items[it] }, enabled),
        )

        // Disabled item starting with 'b' is skipped
        assertNull(
            matcher.onCharacter('b', nowMillis = 3000L, items.size, currentIndex = 0, { items[it] }, enabled),
        )
    }

    @Test
    fun scrollTargetRevealsItemsAboveAndBelowViewport() {
        // Already visible
        assertEquals(40, calculateScrollTargetToReveal(currentScroll = 40, viewportSize = 100, itemTop = 60, itemBottom = 80))
        // Above viewport
        assertEquals(20, calculateScrollTargetToReveal(currentScroll = 40, viewportSize = 100, itemTop = 20, itemBottom = 40))
        // Below viewport
        assertEquals(60, calculateScrollTargetToReveal(currentScroll = 40, viewportSize = 100, itemTop = 140, itemBottom = 160))
    }

    @Test
    fun comboBoxPrefixMatchPrefersExactAndSkipsDisabled() {
        val labels = listOf("MS Sans Serif", "MS Serif", "MS", "System")
        assertEquals(-1, findComboBoxPrefixMatch(labels, ""))
        assertEquals(2, findComboBoxPrefixMatch(labels, "ms"))
        assertEquals(0, findComboBoxPrefixMatch(labels, "ms sa"))
        // If "MS" is disabled, falls back to first enabled prefix match ("MS Sans Serif")
        assertEquals(0, findComboBoxPrefixMatch(labels, "ms") { it != 2 })
        assertEquals(-1, findComboBoxPrefixMatch(labels, "Courier"))
    }

    @Test
    fun dropDownNavigationAndVisibleItemClampingWorkCorrectly() {
        val enabled: (Int) -> Boolean = { it != 1 }
        assertEquals(0, nextEnabledIndexInList(itemCount = 4, currentIndex = -1, delta = 1, isEnabled = enabled))
        assertEquals(2, nextEnabledIndexInList(itemCount = 4, currentIndex = 0, delta = 1, isEnabled = enabled))
        assertEquals(0, nextEnabledIndexInList(itemCount = 4, currentIndex = 2, delta = -1, isEnabled = enabled))
        assertNull(nextEnabledIndexInList(itemCount = 4, currentIndex = 3, delta = 1, isEnabled = enabled))

        assertEquals(3, clampedDropDownVisibleItems(1))
        assertEquals(5, clampedDropDownVisibleItems(5))
        assertEquals(8, clampedDropDownVisibleItems(20))
    }

    @Test
    fun dropDownPopupPositionsBelowAndFlipsAboveNearScreenBottom() {
        val screen = IntRect(left = 0, top = 0, right = 1000, bottom = 600)
        // Normal placement directly below anchor
        assertEquals(
            IntOffset(x = 100, y = 225),
            computeDropDownPopupPosition(
                anchorTopLeft = IntOffset(100, 200),
                anchorHeight = 25,
                popupSize = IntSize(180, 160),
                screenBounds = screen,
            ),
        )
        // Near bottom of screen -> flips above anchor
        assertEquals(
            IntOffset(x = 100, y = 340),
            computeDropDownPopupPosition(
                anchorTopLeft = IntOffset(100, 500),
                anchorHeight = 25,
                popupSize = IntSize(180, 160),
                screenBounds = screen,
            ),
        )
        // Near right edge of screen -> clamps horizontally
        assertEquals(
            IntOffset(x = 820, y = 225),
            computeDropDownPopupPosition(
                anchorTopLeft = IntOffset(900, 200),
                anchorHeight = 25,
                popupSize = IntSize(180, 160),
                screenBounds = screen,
            ),
        )
    }

    @Test
    fun popupDismissesWhenAnchorMovesFromInitialPosition() {
        val initial = IntOffset(x = 120, y = 240)
        assertFalse(shouldDismissPopupOnAnchorMove(initial, IntOffset(120, 240)))
        assertTrue(shouldDismissPopupOnAnchorMove(initial, IntOffset(120, 239)))
        assertTrue(shouldDismissPopupOnAnchorMove(initial, IntOffset(121, 240)))
    }
}
