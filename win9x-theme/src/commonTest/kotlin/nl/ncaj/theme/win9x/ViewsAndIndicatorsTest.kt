package nl.ncaj.theme.win9x

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import nl.ncaj.theme.win9x.controls.ListViewSelectionMode
import nl.ncaj.theme.win9x.controls.ListViewState
import nl.ncaj.theme.win9x.controls.TreeNavigationAction
import nl.ncaj.theme.win9x.controls.TreeViewScope
import nl.ncaj.theme.win9x.controls.TreeViewState
import nl.ncaj.theme.win9x.controls.calculateProgressBlockCount
import nl.ncaj.theme.win9x.controls.calculateSmoothProgressFillPx
import nl.ncaj.theme.win9x.controls.collectSubtreeExpandableKeys
import nl.ncaj.theme.win9x.controls.computeMarqueeSelectedIndices
import nl.ncaj.theme.win9x.controls.flattenTreeNodes
import nl.ncaj.theme.win9x.controls.normalizeMarqueeRect
import nl.ncaj.theme.win9x.controls.resolveListViewNavigationIndex
import nl.ncaj.theme.win9x.controls.resolveTreeNavigationAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ViewsAndIndicatorsTest {

    // region ProgressIndicator

    @Test
    fun progressBlockCountClampsAndRendersWholeBlocksOnly() {
        // Track width 98px with 8px blocks + 2px gaps fits 10 whole blocks (10*8 + 9*2 = 98)
        assertEquals(0, calculateProgressBlockCount(progress = -0.25f, trackWidthPx = 98f, blockWidthPx = 8f, gapWidthPx = 2f))
        assertEquals(0, calculateProgressBlockCount(progress = 0f, trackWidthPx = 98f, blockWidthPx = 8f, gapWidthPx = 2f))
        assertEquals(5, calculateProgressBlockCount(progress = 0.5f, trackWidthPx = 98f, blockWidthPx = 8f, gapWidthPx = 2f))
        assertEquals(10, calculateProgressBlockCount(progress = 1f, trackWidthPx = 98f, blockWidthPx = 8f, gapWidthPx = 2f))
        assertEquals(10, calculateProgressBlockCount(progress = 1.5f, trackWidthPx = 98f, blockWidthPx = 8f, gapWidthPx = 2f))

        // Track width 103px still fits only 10 whole blocks (11th block would be clipped)
        assertEquals(10, calculateProgressBlockCount(progress = 1f, trackWidthPx = 103f, blockWidthPx = 8f, gapWidthPx = 2f))

        // Non-positive dimensions return 0
        assertEquals(0, calculateProgressBlockCount(progress = 0.5f, trackWidthPx = 0f, blockWidthPx = 8f, gapWidthPx = 2f))
        assertEquals(0, calculateProgressBlockCount(progress = 0.5f, trackWidthPx = 50f, blockWidthPx = 0f, gapWidthPx = 2f))
    }

    @Test
    fun smoothProgressFillClampsToTrackBounds() {
        assertEquals(0f, calculateSmoothProgressFillPx(progress = -0.5f, trackLengthPx = 120f))
        assertEquals(0f, calculateSmoothProgressFillPx(progress = 0f, trackLengthPx = 120f))
        assertEquals(30f, calculateSmoothProgressFillPx(progress = 0.25f, trackLengthPx = 120f))
        assertEquals(120f, calculateSmoothProgressFillPx(progress = 1f, trackLengthPx = 120f))
        assertEquals(120f, calculateSmoothProgressFillPx(progress = 1.8f, trackLengthPx = 120f))
        assertEquals(0f, calculateSmoothProgressFillPx(progress = 0.5f, trackLengthPx = 0f))
    }

    // endregion

    // region TreeView

    @Test
    fun treeViewStateTracksExpansionAndPersistentSelection() {
        val defaultExpandedState = TreeViewState(initialSelectedKey = "root", defaultExpanded = true)
        assertTrue(defaultExpandedState.isExpanded("root"))
        assertTrue(defaultExpandedState.isSelected("root"))

        defaultExpandedState.collapse("root")
        assertFalse(defaultExpandedState.isExpanded("root"))
        defaultExpandedState.toggleExpanded("root")
        assertTrue(defaultExpandedState.isExpanded("root"))

        defaultExpandedState.select("child")
        assertEquals("child", defaultExpandedState.selectedKey)
        assertEquals("child", defaultExpandedState.focusedKey)

        val defaultCollapsedState = TreeViewState(
            initialExpandedKeys = setOf("a"),
            defaultExpanded = false,
        )
        assertTrue(defaultCollapsedState.isExpanded("a"))
        assertFalse(defaultCollapsedState.isExpanded("b"))
        defaultCollapsedState.expand("b")
        assertTrue(defaultCollapsedState.isExpanded("b"))
        defaultCollapsedState.collapse("a")
        assertFalse(defaultCollapsedState.isExpanded("a"))
    }

    @Test
    fun flattenTreeNodesComputesSiblingsAncestorLinesAndHidesCollapsedSubtrees() {
        val scope = TreeViewScope().apply {
            item(key = "A", children = {
                item(key = "A1", children = {
                    item(key = "A1a") {}
                }) {}
                item(key = "A2", children = {
                    item(key = "A2a") {}
                }) {}
            }) {}
            item(key = "B", enabled = false) {}
            item(key = "C", children = {
                item(key = "C1") {}
            }) {}
        }

        val state = TreeViewState(defaultExpanded = true)
        state.collapse("C")

        val nodes = flattenTreeNodes(scope) { state.isExpanded(it) }
        assertEquals(listOf("A", "A1", "A1a", "A2", "A2a", "B", "C"), nodes.map { it.key })

        val nodeA = nodes[0]
        assertFalse(nodeA.isLastSibling)
        assertTrue(nodeA.hasChildren)
        assertEquals(emptyList(), nodeA.ancestorLineDepths)

        val nodeA1 = nodes[1]
        assertEquals(1, nodeA1.depth)
        assertFalse(nodeA1.isLastSibling)
        assertEquals(emptyList(), nodeA1.ancestorLineDepths)

        // A1 is not the last sibling under A, so A1a continues the depth-0 connector line down to A2
        val nodeA1a = nodes[2]
        assertEquals(2, nodeA1a.depth)
        assertTrue(nodeA1a.isLastSibling)
        assertEquals(listOf(0), nodeA1a.ancestorLineDepths)

        val nodeA2 = nodes[3]
        assertEquals(1, nodeA2.depth)
        assertTrue(nodeA2.isLastSibling)
        assertEquals(emptyList(), nodeA2.ancestorLineDepths)

        // A2 is the last sibling under A, so A2a does not continue a depth-0 connector line
        val nodeA2a = nodes[4]
        assertEquals(2, nodeA2a.depth)
        assertTrue(nodeA2a.isLastSibling)
        assertEquals(emptyList(), nodeA2a.ancestorLineDepths)

        val nodeC = nodes[6]
        assertTrue(nodeC.isLastSibling)
        assertTrue(nodeC.hasChildren)
    }

    @Test
    fun treeNavigationSupportsArrowsHomeEndExpandCollapseAndSkipsDisabled() {
        val scope = TreeViewScope().apply {
            item(key = "A", children = {
                item(key = "A1", enabled = false) {}
                item(key = "A2") {}
            }) {}
            item(key = "B", enabled = false) {}
            item(key = "C", children = {
                item(key = "C1") {}
            }) {}
        }
        val state = TreeViewState(defaultExpanded = true)
        state.collapse("C")
        val nodes = flattenTreeNodes(scope) { state.isExpanded(it) }

        // Down from A skips disabled A1 -> selects A2
        assertEquals(
            TreeNavigationAction.Select("A2"),
            resolveTreeNavigationAction(Key.DirectionDown, nodes, "A", state::isExpanded, collapsable = true),
        )
        // Down from A2 skips disabled B -> selects C
        assertEquals(
            TreeNavigationAction.Select("C"),
            resolveTreeNavigationAction(Key.DirectionDown, nodes, "A2", state::isExpanded, collapsable = true),
        )
        // Right on collapsed C -> expands C
        assertEquals(
            TreeNavigationAction.Expand("C"),
            resolveTreeNavigationAction(Key.DirectionRight, nodes, "C", state::isExpanded, collapsable = true),
        )
        // Right on expanded A -> selects first enabled child A2
        assertEquals(
            TreeNavigationAction.Select("A2"),
            resolveTreeNavigationAction(Key.DirectionRight, nodes, "A", state::isExpanded, collapsable = true),
        )
        // Left on expanded A -> collapses A
        assertEquals(
            TreeNavigationAction.Collapse("A"),
            resolveTreeNavigationAction(Key.DirectionLeft, nodes, "A", state::isExpanded, collapsable = true),
        )
        // Left on leaf A2 -> moves to parent A
        assertEquals(
            TreeNavigationAction.Select("A"),
            resolveTreeNavigationAction(Key.DirectionLeft, nodes, "A2", state::isExpanded, collapsable = true),
        )
        // Home / End / Enter
        assertEquals(
            TreeNavigationAction.Select("A"),
            resolveTreeNavigationAction(Key.MoveHome, nodes, "C", state::isExpanded, collapsable = true),
        )
        assertEquals(
            TreeNavigationAction.Select("C"),
            resolveTreeNavigationAction(Key.MoveEnd, nodes, "A", state::isExpanded, collapsable = true),
        )
        assertEquals(
            TreeNavigationAction.Activate("A2"),
            resolveTreeNavigationAction(Key.Enter, nodes, "A2", state::isExpanded, collapsable = true),
        )
    }

    @Test
    fun treeNumpadKeysExpandCollapseAndExpandSubtreeRecursively() {
        val scope = TreeViewScope().apply {
            item(key = "root", children = {
                item(key = "branch1", children = {
                    item(key = "sub1", children = {
                        item(key = "leaf1") {}
                    }) {}
                }) {}
                item(key = "branch2", children = {
                    item(key = "leaf2") {}
                }) {}
            }) {}
        }

        val state = TreeViewState(defaultExpanded = false)
        val collapsedNodes = flattenTreeNodes(scope) { state.isExpanded(it) }
        assertEquals(listOf("root"), collapsedNodes.map { it.key })

        // Numpad + expands collapsed node; Numpad - is no-op on collapsed node
        assertEquals(
            TreeNavigationAction.Expand("root"),
            resolveTreeNavigationAction(Key.NumPadAdd, collapsedNodes, "root", state::isExpanded, collapsable = true),
        )
        assertNull(
            resolveTreeNavigationAction(Key.NumPadSubtract, collapsedNodes, "root", state::isExpanded, collapsable = true),
        )

        // Numpad * requests recursive subtree expansion even when descendants are currently collapsed
        assertEquals(
            TreeNavigationAction.ExpandSubtree("root"),
            resolveTreeNavigationAction(Key.NumPadMultiply, collapsedNodes, "root", state::isExpanded, collapsable = true),
        )
        val subtreeKeys = collectSubtreeExpandableKeys(scope, "root")
        assertEquals(setOf("root", "branch1", "sub1", "branch2"), subtreeKeys)

        state.expandAll(subtreeKeys)
        val expandedNodes = flattenTreeNodes(scope) { state.isExpanded(it) }
        assertEquals(listOf("root", "branch1", "sub1", "leaf1", "branch2", "leaf2"), expandedNodes.map { it.key })

        // Numpad - collapses expanded node; Numpad + is no-op on already expanded node
        assertEquals(
            TreeNavigationAction.Collapse("root"),
            resolveTreeNavigationAction(Key.NumPadSubtract, expandedNodes, "root", state::isExpanded, collapsable = true),
        )
        assertNull(
            resolveTreeNavigationAction(Key.NumPadAdd, expandedNodes, "root", state::isExpanded, collapsable = true),
        )

        // Inline rename state lifecycle
        state.startRename("leaf1")
        assertEquals("leaf1", state.editingKey)
        assertEquals("leaf1", state.selectedKey)
        state.stopRename()
        assertNull(state.editingKey)
    }

    // endregion

    // region ListView

    @Test
    fun listViewStateSupportsExtendedRangeToggleSelectAllAndRename() {
        val state = ListViewState(selectionMode = ListViewSelectionMode.Extended)
        val isEnabled: (Int) -> Boolean = { it != 2 }

        state.selectSingle(0)
        assertEquals(setOf(0), state.selectedIndices)
        assertEquals(0, state.focusedIndex)

        // Shift range 0..4 skips disabled index 2
        state.selectRangeTo(4, isEnabled)
        assertEquals(setOf(0, 1, 3, 4), state.selectedIndices)
        assertEquals(4, state.focusedIndex)

        // Ctrl toggle removes 1 without clearing rest
        state.toggleSelection(1)
        assertEquals(setOf(0, 3, 4), state.selectedIndices)

        // Ctrl+Arrow moves focus without replacing selection
        state.moveFocus(targetIndex = 5, keepExisting = true, isEnabled = isEnabled)
        assertEquals(setOf(0, 3, 4), state.selectedIndices)
        assertEquals(5, state.focusedIndex)

        // SelectAll skips disabled index 2
        state.selectAll(itemCount = 6, isEnabled = isEnabled)
        assertEquals(setOf(0, 1, 3, 4, 5), state.selectedIndices)

        // Inline rename lifecycle
        state.startRename(3)
        assertEquals(3, state.editingIndex)
        state.stopRename()
        assertNull(state.editingIndex)

        state.clearSelection()
        assertTrue(state.selectedIndices.isEmpty())
    }

    @Test
    fun listViewSingleModeEnforcesSingleSelection() {
        val state = ListViewState(
            selectionMode = ListViewSelectionMode.Single,
            initialSelectedIndices = setOf(1, 2, 3),
        )
        assertEquals(setOf(1), state.selectedIndices)

        state.toggleSelection(4)
        assertEquals(setOf(4), state.selectedIndices)

        state.selectRangeTo(0)
        assertEquals(setOf(0), state.selectedIndices)

        state.selectAll(itemCount = 5)
        assertEquals(setOf(0), state.selectedIndices)
    }

    @Test
    fun marqueeSelectionNormalizesAnyDragDirectionAndSkipsDisabledItems() {
        val rect = normalizeMarqueeRect(start = Offset(120f, 100f), end = Offset(20f, 10f))
        assertEquals(Rect(20f, 10f, 120f, 100f), rect)

        val itemBounds = mapOf(
            0 to Rect(0f, 0f, 30f, 30f),
            1 to Rect(40f, 40f, 80f, 80f),
            2 to Rect(50f, 50f, 90f, 90f), // disabled
            3 to Rect(200f, 200f, 240f, 240f),
        )
        val selected = computeMarqueeSelectedIndices(
            itemBounds = itemBounds,
            marquee = rect,
            isEnabled = { it != 2 },
        )
        assertEquals(setOf(0, 1), selected)
    }

    @Test
    fun listViewKeyboardNavigationHandlesVerticalHorizontalListAndDisabledSkipping() {
        val isEnabled: (Int) -> Boolean = { it != 2 && it != 5 }

        // Vertical / Icon modes
        assertEquals(
            3,
            resolveListViewNavigationIndex(
                currentIndex = 1,
                itemCount = 8,
                key = Key.DirectionDown,
                pageStep = 4,
                isHorizontalList = false,
                isEnabled = isEnabled,
            ),
        )
        assertEquals(
            0,
            resolveListViewNavigationIndex(
                currentIndex = 6,
                itemCount = 8,
                key = Key.MoveHome,
                pageStep = 4,
                isHorizontalList = false,
                isEnabled = isEnabled,
            ),
        )
        assertEquals(
            7,
            resolveListViewNavigationIndex(
                currentIndex = 0,
                itemCount = 8,
                key = Key.MoveEnd,
                pageStep = 4,
                isHorizontalList = false,
                isEnabled = isEnabled,
            ),
        )

        // Horizontal List mode: Right jumps by column pageStep (landing on 5 -> skips disabled to 6)
        assertEquals(
            6,
            resolveListViewNavigationIndex(
                currentIndex = 1,
                itemCount = 8,
                key = Key.DirectionRight,
                pageStep = 4,
                isHorizontalList = true,
                isEnabled = isEnabled,
            ),
        )
        // Left jumps back by pageStep (6 - 4 = 2 -> disabled, steps backward to 1)
        assertEquals(
            1,
            resolveListViewNavigationIndex(
                currentIndex = 6,
                itemCount = 8,
                key = Key.DirectionLeft,
                pageStep = 4,
                isHorizontalList = true,
                isEnabled = isEnabled,
            ),
        )
    }

    // endregion
}
