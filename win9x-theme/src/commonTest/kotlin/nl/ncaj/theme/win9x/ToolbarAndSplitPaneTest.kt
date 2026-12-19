package nl.ncaj.theme.win9x

import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.controls.SplitPaneState
import nl.ncaj.theme.win9x.controls.ToolbarButtonBorderKind
import nl.ncaj.theme.win9x.controls.ToolbarButtonSize
import nl.ncaj.theme.win9x.controls.ToolbarStyle
import nl.ncaj.theme.win9x.controls.computeSplitDragOutcome
import nl.ncaj.theme.win9x.controls.resolveToolbarButtonBorderKind
import nl.ncaj.theme.win9x.vector.Win9xToolbarIcons
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ToolbarAndSplitPaneTest {

    // region Toolbar

    @Test
    fun toolbarButtonSizesMatchWin9xMetrics() {
        assertEquals(24.dp, ToolbarButtonSize.Small.buttonWidth)
        assertEquals(22.dp, ToolbarButtonSize.Small.buttonHeight)
        assertEquals(16.dp, ToolbarButtonSize.Small.iconSize)

        assertEquals(32.dp, ToolbarButtonSize.Large.buttonWidth)
        assertEquals(30.dp, ToolbarButtonSize.Large.buttonHeight)
        assertEquals(24.dp, ToolbarButtonSize.Large.iconSize)
    }

    @Test
    fun flatToolbarStyleHotTracksBorderAndSinksOnPress() {
        // Raised style always shows raised bevel at rest and sunken on press
        assertEquals(
            ToolbarButtonBorderKind.Raised3D,
            resolveToolbarButtonBorderKind(ToolbarStyle.Raised, enabled = true, isHovered = false, isPressedOrChecked = false),
        )
        assertEquals(
            ToolbarButtonBorderKind.Pressed3D,
            resolveToolbarButtonBorderKind(ToolbarStyle.Raised, enabled = true, isHovered = false, isPressedOrChecked = true),
        )

        // Flat (Win98) style is borderless at rest, thin raised on hover, thin sunken on press/checked
        assertEquals(
            ToolbarButtonBorderKind.None,
            resolveToolbarButtonBorderKind(ToolbarStyle.Flat, enabled = true, isHovered = false, isPressedOrChecked = false),
        )
        assertEquals(
            ToolbarButtonBorderKind.FlatHotRaised,
            resolveToolbarButtonBorderKind(ToolbarStyle.Flat, enabled = true, isHovered = true, isPressedOrChecked = false),
        )
        assertEquals(
            ToolbarButtonBorderKind.FlatSunken,
            resolveToolbarButtonBorderKind(ToolbarStyle.Flat, enabled = true, isHovered = false, isPressedOrChecked = true),
        )
        // Disabled flat buttons do not hot-track on hover
        assertEquals(
            ToolbarButtonBorderKind.None,
            resolveToolbarButtonBorderKind(ToolbarStyle.Flat, enabled = false, isHovered = true, isPressedOrChecked = false),
        )
    }

    @Test
    fun standardToolbarIconsHave16x16DefaultViewport() {
        val icons = listOf(
            Win9xToolbarIcons.New,
            Win9xToolbarIcons.Open,
            Win9xToolbarIcons.Save,
            Win9xToolbarIcons.Print,
            Win9xToolbarIcons.Cut,
            Win9xToolbarIcons.Copy,
            Win9xToolbarIcons.Paste,
            Win9xToolbarIcons.Undo,
            Win9xToolbarIcons.Redo,
            Win9xToolbarIcons.Delete,
            Win9xToolbarIcons.Find,
            Win9xToolbarIcons.Help,
            Win9xToolbarIcons.Bold,
            Win9xToolbarIcons.Italic,
            Win9xToolbarIcons.Underline,
            Win9xToolbarIcons.AlignLeft,
            Win9xToolbarIcons.AlignCenter,
            Win9xToolbarIcons.AlignRight,
            Win9xToolbarIcons.LargeIcons,
            Win9xToolbarIcons.SmallIcons,
            Win9xToolbarIcons.List,
            Win9xToolbarIcons.Details,
        )
        icons.forEach { icon ->
            assertEquals(16f, icon.viewportWidth, "Expected 16px viewportWidth for ${icon.name}")
            assertEquals(16f, icon.viewportHeight, "Expected 16px viewportHeight for ${icon.name}")
        }
    }

    // endregion

    // region SplitPane

    @Test
    fun splitDragOutcomeClampsWithinMinPaneAndUnsplitsNearEdges() {
        // Normal drag within bounds
        val mid = computeSplitDragOutcome(
            startFraction = 0.5f,
            totalDeltaPx = 40f,
            availablePx = 200f,
            minPanePx = 40f,
            allowUnsplit = true,
        )
        assertTrue(mid.willStaySplit)
        assertEquals(0.7f, mid.fraction, absoluteTolerance = 0.001f)

        // Dragging near start edge collapses when allowUnsplit = true
        val collapseStart = computeSplitDragOutcome(
            startFraction = 0.5f,
            totalDeltaPx = -90f,
            availablePx = 200f,
            minPanePx = 40f,
            allowUnsplit = true,
        )
        assertFalse(collapseStart.willStaySplit)
        assertEquals(0f, collapseStart.fraction)

        // Dragging near end edge collapses when allowUnsplit = true
        val collapseEnd = computeSplitDragOutcome(
            startFraction = 0.5f,
            totalDeltaPx = 95f,
            availablePx = 200f,
            minPanePx = 40f,
            allowUnsplit = true,
        )
        assertFalse(collapseEnd.willStaySplit)
        assertEquals(1f, collapseEnd.fraction)

        // When allowUnsplit = false, dragging to edge clamps to minPanePx
        val clamped = computeSplitDragOutcome(
            startFraction = 0.5f,
            totalDeltaPx = -95f,
            availablePx = 200f,
            minPanePx = 40f,
            allowUnsplit = false,
        )
        assertTrue(clamped.willStaySplit)
        assertEquals(0.2f, clamped.fraction, absoluteTolerance = 0.001f)
    }

    @Test
    fun splitPaneStateHandlesGhostDragCommitCancelAndToggleSplit() {
        val state = SplitPaneState(initialSplit = true, initialFraction = 0.5f, allowUnsplit = true)

        // Ghost drag preview updates dragFraction without changing committed splitFraction until commit
        state.startDrag(initialFraction = state.splitFraction)
        assertTrue(state.isDragging)
        state.updateDrag(deltaPx = 50f, availablePx = 200f, minPanePx = 40f)
        assertEquals(0.75f, state.dragFraction, absoluteTolerance = 0.001f)
        assertEquals(0.5f, state.splitFraction, absoluteTolerance = 0.001f)

        // Escape cancels drag and restores dragFraction
        state.cancelDrag()
        assertFalse(state.isDragging)
        assertEquals(0.5f, state.splitFraction, absoluteTolerance = 0.001f)

        // Subsequent drag and commit updates splitFraction
        state.startDrag(initialFraction = state.splitFraction)
        state.updateDrag(deltaPx = -30f, availablePx = 200f, minPanePx = 40f)
        state.commitDrag()
        assertFalse(state.isDragging)
        assertTrue(state.isSplit)
        assertEquals(0.35f, state.splitFraction, absoluteTolerance = 0.001f)

        // Double-click toggle unsplit remembers lastSplitFraction and restores it on re-split
        state.toggleSplit()
        assertFalse(state.isSplit)
        state.toggleSplit()
        assertTrue(state.isSplit)
        assertEquals(0.35f, state.splitFraction, absoluteTolerance = 0.001f)

        // Dragging SplitBox from unsplit edge splits into two panes on commit
        state.unsplit()
        assertFalse(state.isSplit)
        state.startDrag(initialFraction = 0f)
        state.updateDrag(deltaPx = 100f, availablePx = 200f, minPanePx = 40f)
        state.commitDrag()
        assertTrue(state.isSplit)
        assertEquals(0.5f, state.splitFraction, absoluteTolerance = 0.001f)
    }

    // endregion
}
