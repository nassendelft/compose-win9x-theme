package nl.ncaj.theme.win9x

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import nl.ncaj.theme.win9x.controls.CascadeMenuItem
import nl.ncaj.theme.win9x.controls.CascadeMenuPlacementInput
import nl.ncaj.theme.win9x.controls.MenuBarState
import nl.ncaj.theme.win9x.controls.MenuNavItem
import nl.ncaj.theme.win9x.controls.MenuState
import nl.ncaj.theme.win9x.controls.findMnemonicMatch
import nl.ncaj.theme.win9x.controls.layoutCascadeMenus
import nl.ncaj.theme.win9x.controls.nextEnabledMenuBarTitleIndex
import nl.ncaj.theme.win9x.controls.nextEnabledMenuItemKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MenuControlsTest {

    @Test
    fun cascadeLayoutPositionsSubmenusWithoutHeightInflation() {
        val result = layoutCascadeMenus(
            rootWidth = 120,
            rootHeight = 100,
            submenus = listOf(
                CascadeMenuPlacementInput(
                    key = "sub1",
                    depth = 0,
                    parentKey = null,
                    anchorTopPx = 40,
                    width = 100,
                    height = 50,
                ),
                CascadeMenuPlacementInput(
                    key = "sub2",
                    depth = 1,
                    parentKey = "sub1",
                    anchorTopPx = 20,
                    width = 90,
                    height = 60,
                ),
            ),
            overlapPx = 4,
        )

        // sub1: x = 120 - 4 = 116, y = 40, right = 216, bottom = 90
        // sub2: x = 116 + 100 - 4 = 212, y = 40 + 20 = 60, right = 302, bottom = 120
        assertEquals(0, result.rootX)
        assertEquals(0, result.rootY)
        assertEquals(302, result.totalWidth)
        assertEquals(120, result.totalHeight)
        assertEquals(2, result.placedSubmenus.size)
        assertEquals(116, result.placedSubmenus[0].x)
        assertEquals(40, result.placedSubmenus[0].y)
        assertEquals(212, result.placedSubmenus[1].x)
        assertEquals(60, result.placedSubmenus[1].y)
    }

    @Test
    fun cascadeLayoutFlipsSubmenusLeftAndClampsBottomNearViewportEdges() {
        // Viewport is 400x200; root is at (270, 80) with size 120x100 (right edge = 390).
        // Opening sub1 (100x80) at anchorTop=60 would overflow both right (386+100=486 > 400)
        // and bottom (80+60+80=220 > 200).
        // sub1 should flip left (viewport x = 270 - 100 + 4 = 174) and clamp vertically (viewport y = 200 - 80 = 120).
        // sub2 (90x60) under sub1 should continue opening left (viewport x = 174 - 90 + 4 = 88).
        val result = layoutCascadeMenus(
            rootWidth = 120,
            rootHeight = 100,
            submenus = listOf(
                CascadeMenuPlacementInput(
                    key = "sub1",
                    depth = 0,
                    parentKey = null,
                    anchorTopPx = 60,
                    width = 100,
                    height = 80,
                ),
                CascadeMenuPlacementInput(
                    key = "sub2",
                    depth = 1,
                    parentKey = "sub1",
                    anchorTopPx = 10,
                    width = 90,
                    height = 60,
                ),
            ),
            overlapPx = 4,
            viewportBounds = IntRect(0, 0, 400, 200),
            rootOriginInViewport = IntOffset(270, 80),
        )

        // All positions are shifted so minimum x/y inside popup is 0:
        // sub2 raw x = -182, sub1 raw x = -96, root raw x = 0 -> shiftX = +182
        assertEquals(182, result.rootX)
        assertEquals(0, result.rootY)
        assertEquals(302, result.totalWidth) // 182 + 120
        assertEquals(120, result.totalHeight) // max(root 100, sub1 y=40 + 80 = 120)

        val sub1 = result.placedSubmenus[0]
        val sub2 = result.placedSubmenus[1]
        assertEquals(86, sub1.x) // -96 + 182
        assertEquals(40, sub1.y) // viewport y 120 - root y 80 = 40
        assertEquals(0, sub2.x)  // -182 + 182
        assertEquals(50, sub2.y) // sub1.y (40) + 10
    }

    @Test
    fun nextEnabledMenuItemKeySkipsDisabledAndWraps() {
        val items = listOf(
            MenuNavItem(key = "a", depth = 0, enabled = true, sortTopPx = 0f),
            MenuNavItem(key = "b", depth = 0, enabled = false, sortTopPx = 20f),
            MenuNavItem(key = "c", depth = 0, enabled = true, sortTopPx = 40f),
        )

        assertEquals("a", nextEnabledMenuItemKey(items, currentKey = null, delta = 1))
        assertEquals("c", nextEnabledMenuItemKey(items, currentKey = null, delta = -1))
        assertEquals("c", nextEnabledMenuItemKey(items, currentKey = "a", delta = 1))
        assertEquals("a", nextEnabledMenuItemKey(items, currentKey = "c", delta = 1))
        assertEquals("c", nextEnabledMenuItemKey(items, currentKey = "a", delta = -1))
    }

    @Test
    fun mnemonicLookupActivatesUniqueMatchAndCyclesDuplicates() {
        val items = listOf(
            MenuNavItem(key = "open", depth = 0, enabled = true, mnemonic = 'O', sortTopPx = 0f),
            MenuNavItem(key = "save", depth = 0, enabled = true, mnemonic = 'S', sortTopPx = 20f),
            MenuNavItem(key = "saveAs", depth = 0, enabled = true, mnemonic = 'S', sortTopPx = 40f),
            MenuNavItem(key = "disabled", depth = 0, enabled = false, mnemonic = 'X', sortTopPx = 60f),
        )

        val unique = findMnemonicMatch(items, currentKey = null, character = 'o')
        assertNotNull(unique)
        assertEquals("open", unique.item.key)
        assertTrue(unique.activateImmediately)

        val firstDup = findMnemonicMatch(items, currentKey = null, character = 's')
        assertNotNull(firstDup)
        assertEquals("save", firstDup.item.key)
        assertFalse(firstDup.activateImmediately)

        val secondDup = findMnemonicMatch(items, currentKey = "save", character = 's')
        assertNotNull(secondDup)
        assertEquals("saveAs", secondDup.item.key)
        assertFalse(secondDup.activateImmediately)

        assertNull(findMnemonicMatch(items, currentKey = null, character = 'x'))
    }

    @Test
    fun menuBarTitleNavigationWrapsAcrossEnabledTitlesOnly() {
        val enabledIndices = listOf(0, 2, 3)

        assertEquals(0, nextEnabledMenuBarTitleIndex(enabledIndices, currentIndex = null, delta = 1))
        assertEquals(3, nextEnabledMenuBarTitleIndex(enabledIndices, currentIndex = null, delta = -1))
        assertEquals(2, nextEnabledMenuBarTitleIndex(enabledIndices, currentIndex = 0, delta = 1))
        assertEquals(0, nextEnabledMenuBarTitleIndex(enabledIndices, currentIndex = 3, delta = 1))
        assertEquals(3, nextEnabledMenuBarTitleIndex(enabledIndices, currentIndex = 0, delta = -1))

        val barState = MenuBarState()
        assertTrue(barState.toggleMenuBarMode(enabledIndices))
        assertEquals(0, barState.activeIndex)
        assertFalse(barState.isMenuOpen)

        assertTrue(barState.navigateTitle(enabledIndices, delta = -1, openDropdown = true))
        assertEquals(3, barState.activeIndex)
        assertTrue(barState.isMenuOpen)

        assertTrue(barState.toggleMenuBarMode(enabledIndices))
        assertNull(barState.activeIndex)
        assertFalse(barState.isMenuOpen)
    }

    @Test
    fun menuStateKeepsParentHighlightedWhileCascadeSubmenuIsOpen() {
        val state = MenuState()
        state.cascadeMenus["sub"] = CascadeMenuItem(
            key = "sub",
            content = {},
            depth = 0,
            parentItemKey = "parentItem",
        )
        state.openCascadeImmediately(
            parentKey = "parentItem",
            depth = 0,
            cascadeMenuId = "sub",
            selectFirstChild = false,
        )
        state.selectedItem = "childItem"

        assertTrue(state.isItemHighlighted(key = "parentItem", cascadeMenuId = "sub"))
        assertTrue(state.closeDeepestSubmenu())
        assertEquals("parentItem", state.selectedItem)
        assertFalse(state.visibleMenus.contains("sub"))
    }

    @Test
    fun siblingCascadeSubmenusDoNotMixItemsDuringNavigation() {
        val state = MenuState()
        state.cascadeMenus["sub1"] = CascadeMenuItem(key = "sub1", content = {}, depth = 0, parentItemKey = "p1")
        state.cascadeMenus["sub2"] = CascadeMenuItem(key = "sub2", content = {}, depth = 0, parentItemKey = "p2")

        state.updateItemMetadata(key = "sub1_a", depth = 1, menuKey = "sub1", enabled = true, cascadeMenuId = null, mnemonic = null, onActivate = {})
        state.updateItemMetadata(key = "sub1_b", depth = 1, menuKey = "sub1", enabled = true, cascadeMenuId = "sub3", mnemonic = null, onActivate = {})
        state.updateItemMetadata(key = "sub2_a", depth = 1, menuKey = "sub2", enabled = true, cascadeMenuId = null, mnemonic = null, onActivate = {})

        state.openCascadeImmediately(parentKey = "p1", depth = 0, cascadeMenuId = "sub1", selectFirstChild = true)
        assertEquals("sub1", state.activeMenuKey)
        assertEquals("sub1_a", state.selectedItem)

        val activeItems = state.itemsInMenu(state.activeMenuKey)
        assertEquals(listOf("sub1_a", "sub1_b"), activeItems.map { it.key })
        assertEquals("sub1_b", nextEnabledMenuItemKey(activeItems, state.selectedItem, delta = 1))
        assertEquals("sub1_a", nextEnabledMenuItemKey(activeItems, "sub1_b", delta = 1))
    }
}
