package nl.ncaj.theme.win9x

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.controls.ContextHelpController
import nl.ncaj.theme.win9x.controls.ContextHelpTarget
import nl.ncaj.theme.win9x.controls.MessageBoxButtons
import nl.ncaj.theme.win9x.controls.MessageBoxResult
import nl.ncaj.theme.win9x.controls.PaletteWindowState
import nl.ncaj.theme.win9x.controls.WindowStyle
import nl.ncaj.theme.win9x.controls.WindowSystemMenuAction
import nl.ncaj.theme.win9x.controls.clampCenteredDragOffset
import nl.ncaj.theme.win9x.controls.computeCenteredWindowPosition
import nl.ncaj.theme.win9x.controls.findBestHelpTarget
import nl.ncaj.theme.win9x.controls.formatPropertySheetTitle
import nl.ncaj.theme.win9x.controls.formatUnfoldLabel
import nl.ncaj.theme.win9x.controls.resolveMessageBoxButtons
import nl.ncaj.theme.win9x.controls.resolveMessageBoxCancelResult
import nl.ncaj.theme.win9x.controls.resolvePaletteMaxSize
import nl.ncaj.theme.win9x.controls.resolveWindowSystemMenuItems
import nl.ncaj.theme.win9x.controls.resolveWizardNavigationState
import nl.ncaj.theme.win9x.controls.stepWizardIndex
import nl.ncaj.theme.win9x.vector.Win9xMessageBoxIcons
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SecondaryWindowsTest {

    @Test
    fun unfoldButtonLabelTogglesChevrons() {
        assertEquals("Options >>", formatUnfoldLabel("Options", unfolded = false))
        assertEquals("Options <<", formatUnfoldLabel("Options", unfolded = true))
    }

    @Test
    fun messageBoxIconsExpose32x32Viewports() {
        val icons = listOf(
            Win9xMessageBoxIcons.Information,
            Win9xMessageBoxIcons.Warning,
            Win9xMessageBoxIcons.Critical,
        )
        icons.forEach { icon ->
            assertEquals(32f, icon.viewportWidth, "Expected 32px viewport width for ${icon.name}")
            assertEquals(32f, icon.viewportHeight, "Expected 32px viewport height for ${icon.name}")
        }
    }

    @Test
    fun messageBoxButtonPresetsResolveDefaultsAndCancel() {
        val ok = resolveMessageBoxButtons(MessageBoxButtons.Ok)
        assertEquals(listOf(MessageBoxResult.Ok), ok.map { it.result })
        assertTrue(ok.single().isDefault)
        assertEquals(MessageBoxResult.Ok, resolveMessageBoxCancelResult(MessageBoxButtons.Ok))

        val okCancel = resolveMessageBoxButtons(MessageBoxButtons.OkCancel)
        assertEquals(listOf(MessageBoxResult.Ok, MessageBoxResult.Cancel), okCancel.map { it.result })
        assertTrue(okCancel[0].isDefault)
        assertFalse(okCancel[1].isDefault)
        assertEquals(MessageBoxResult.Cancel, resolveMessageBoxCancelResult(MessageBoxButtons.OkCancel))

        val yesNo = resolveMessageBoxButtons(
            buttons = MessageBoxButtons.YesNo,
            defaultButton = MessageBoxResult.No,
        )
        assertEquals(listOf(MessageBoxResult.Yes, MessageBoxResult.No), yesNo.map { it.result })
        assertFalse(yesNo[0].isDefault)
        assertTrue(yesNo[1].isDefault)
        assertEquals('Y', yesNo[0].mnemonic)
        assertEquals('N', yesNo[1].mnemonic)
        assertNull(resolveMessageBoxCancelResult(MessageBoxButtons.YesNo))

        val yesNoCancel = resolveMessageBoxButtons(MessageBoxButtons.YesNoCancel)
        assertEquals(
            listOf(MessageBoxResult.Yes, MessageBoxResult.No, MessageBoxResult.Cancel),
            yesNoCancel.map { it.result },
        )
        assertEquals(MessageBoxResult.Cancel, resolveMessageBoxCancelResult(MessageBoxButtons.YesNoCancel))

        val retryCancel = resolveMessageBoxButtons(MessageBoxButtons.RetryCancel)
        assertEquals(listOf(MessageBoxResult.Retry, MessageBoxResult.Cancel), retryCancel.map { it.result })
        assertEquals(MessageBoxResult.Cancel, resolveMessageBoxCancelResult(MessageBoxButtons.RetryCancel))

        val abortRetryIgnore = resolveMessageBoxButtons(MessageBoxButtons.AbortRetryIgnore)
        assertEquals(
            listOf(MessageBoxResult.Abort, MessageBoxResult.Retry, MessageBoxResult.Ignore),
            abortRetryIgnore.map { it.result },
        )
        assertNull(resolveMessageBoxCancelResult(MessageBoxButtons.AbortRetryIgnore))
    }

    @Test
    fun invalidDefaultButtonOverrideFallsBackToFirstButton() {
        val specs = resolveMessageBoxButtons(
            buttons = MessageBoxButtons.OkCancel,
            defaultButton = MessageBoxResult.Yes,
        )
        assertTrue(specs[0].isDefault)
        assertFalse(specs[1].isDefault)
    }

    @Test
    fun paletteSystemMenuIncludesAlwaysOnTopWhenSupported() {
        val items = resolveWindowSystemMenuItems(
            style = WindowStyle.Palette,
            isMaximized = false,
            resizable = true,
            minimizable = false,
            maximizable = false,
            closeEnabled = true,
            supportsAlwaysOnTop = true,
        )
        assertEquals(
            listOf(
                WindowSystemMenuAction.Move,
                WindowSystemMenuAction.Size,
                WindowSystemMenuAction.AlwaysOnTop,
                WindowSystemMenuAction.Close,
            ),
            items.map { it.action },
        )
        assertEquals("Always on Top", items[2].label)
        assertTrue(items[2].enabled)
    }

    @Test
    fun paletteWindowStateClampsMovementAndResize() {
        val state = PaletteWindowState(
            initialOffset = IntOffset(10, 10),
            initialSize = DpSize(180.dp, 120.dp),
            initialAlwaysOnTop = true,
        )

        state.moveBy(
            deltaX = 500,
            deltaY = -50,
            containerSize = IntSize(300, 200),
            paletteSize = IntSize(100, 80),
        )
        assertEquals(IntOffset(200, 0), state.offset)

        state.resizeBy(
            deltaWidth = -200.dp,
            deltaHeight = 400.dp,
            fallbackCurrentSize = DpSize(180.dp, 120.dp),
            minSize = DpSize(120.dp, 80.dp),
            maxSize = DpSize(240.dp, 200.dp),
        )
        assertEquals(DpSize(120.dp, 200.dp), state.size)

        state.alwaysOnTop = false
        assertFalse(state.alwaysOnTop)
    }

    @Test
    fun paletteResizeRespectsTighterContainerBounds() {
        val combined = resolvePaletteMaxSize(
            maxSize = DpSize(300.dp, 250.dp),
            containerMaxSize = DpSize(180.dp, 140.dp),
        )
        assertEquals(DpSize(180.dp, 140.dp), combined)

        val state = PaletteWindowState(initialSize = DpSize(120.dp, 80.dp))
        state.resizeBy(
            deltaWidth = 200.dp,
            deltaHeight = 200.dp,
            fallbackCurrentSize = DpSize(120.dp, 80.dp),
            minSize = DpSize(120.dp, 80.dp),
            maxSize = combined,
        )
        assertEquals(DpSize(180.dp, 140.dp), state.size)

        // When container is smaller than minSize, resize clamps safely without throwing.
        state.resizeBy(
            deltaWidth = 50.dp,
            deltaHeight = 50.dp,
            fallbackCurrentSize = DpSize(120.dp, 80.dp),
            minSize = DpSize(120.dp, 80.dp),
            maxSize = DpSize(90.dp, 60.dp),
        )
        assertEquals(DpSize(90.dp, 60.dp), state.size)
    }

    @Test
    fun centeredWindowPositionCentersOnOwnerAndClampsToScreen() {
        val screen = IntRect(left = 0, top = 24, right = 1280, bottom = 720)
        val centered = computeCenteredWindowPosition(
            ownerOrigin = IntOffset(200, 100),
            ownerSize = IntSize(600, 400),
            windowSize = IntSize(300, 200),
            screenBounds = screen,
        )
        assertEquals(IntOffset(350, 200), centered)

        // Owner near the bottom-right edge clamps the secondary window inside usable screen bounds.
        val clamped = computeCenteredWindowPosition(
            ownerOrigin = IntOffset(1150, 620),
            ownerSize = IntSize(200, 150),
            windowSize = IntSize(300, 200),
            screenBounds = screen,
        )
        assertEquals(IntOffset(980, 520), clamped)
    }

    @Test
    fun propertySheetTitleAppendsProperties() {
        assertEquals("Display Properties", formatPropertySheetTitle("Display"))
        assertEquals("Properties", formatPropertySheetTitle("   "))
    }

    @Test
    fun contextHelpControllerAndTargetHitTesting() {
        val controller = ContextHelpController()
        assertFalse(controller.isHelpModeActive)
        assertNull(controller.activeEntry)

        controller.enterHelpMode()
        assertTrue(controller.isHelpModeActive)

        val outer = ContextHelpTarget("outer", "Outer container", Rect(0f, 0f, 200f, 100f))
        val inner = ContextHelpTarget("inner", "Inner checkbox", Rect(20f, 20f, 100f, 44f))
        val empty = ContextHelpTarget("empty", "Hidden", Rect.Zero)

        val nestedHit = findBestHelpTarget(listOf(outer, inner, empty), 50f, 30f)
        assertEquals("Inner checkbox", nestedHit?.text)

        val outerHit = findBestHelpTarget(listOf(outer, inner, empty), 180f, 80f)
        assertEquals("Outer container", outerHit?.text)

        assertNull(findBestHelpTarget(listOf(outer, inner, empty), 250f, 30f))

        controller.showHelp("Inner checkbox", IntRect(20, 20, 100, 44))
        assertFalse(controller.isHelpModeActive)
        assertEquals("Inner checkbox", controller.activeEntry?.text)

        controller.dismissHelp()
        assertNull(controller.activeEntry)

        controller.toggleHelpMode()
        assertTrue(controller.isHelpModeActive)
        controller.toggleHelpMode()
        assertFalse(controller.isHelpModeActive)
    }

    @Test
    fun wizardNavigationStateResolvesStepsAndClamping() {
        val step0 = resolveWizardNavigationState(
            stepIndex = 0,
            stepCount = 3,
            canGoBack = true,
            canGoNext = true,
            canFinish = true,
        )
        assertFalse(step0.backEnabled)
        assertFalse(step0.isLastStep)
        assertEquals("Next >", step0.primaryLabel)
        assertEquals('N', step0.primaryMnemonic)
        assertTrue(step0.primaryEnabled)

        val step1Blocked = resolveWizardNavigationState(
            stepIndex = 1,
            stepCount = 3,
            canGoBack = true,
            canGoNext = false,
            canFinish = true,
        )
        assertTrue(step1Blocked.backEnabled)
        assertFalse(step1Blocked.isLastStep)
        assertEquals("Next >", step1Blocked.primaryLabel)
        assertFalse(step1Blocked.primaryEnabled)

        val step2Last = resolveWizardNavigationState(
            stepIndex = 2,
            stepCount = 3,
            canGoBack = true,
            canGoNext = false,
            canFinish = true,
        )
        assertTrue(step2Last.backEnabled)
        assertTrue(step2Last.isLastStep)
        assertEquals("Finish", step2Last.primaryLabel)
        assertEquals('F', step2Last.primaryMnemonic)
        assertTrue(step2Last.primaryEnabled)

        val empty = resolveWizardNavigationState(
            stepIndex = 0,
            stepCount = 0,
            canGoBack = true,
            canGoNext = true,
            canFinish = true,
        )
        assertFalse(empty.backEnabled)
        assertFalse(empty.primaryEnabled)

        assertEquals(0, stepWizardIndex(0, -1, 3))
        assertEquals(1, stepWizardIndex(0, +1, 3))
        assertEquals(2, stepWizardIndex(2, +1, 3))
        assertEquals(0, stepWizardIndex(0, +1, 0))
    }

    @Test
    fun clampCenteredDragOffsetKeepsWindowInsideContainer() {
        val container = IntSize(1280, 900)
        val window = IntSize(280, 150)

        assertEquals(
            IntOffset(120, -80),
            clampCenteredDragOffset(IntOffset(120, -80), container, window),
        )
        assertEquals(
            IntOffset(-500, -375),
            clampCenteredDragOffset(IntOffset(-900, -900), container, window),
        )
        assertEquals(
            IntOffset(500, 375),
            clampCenteredDragOffset(IntOffset(900, 900), container, window),
        )
        // Odd difference: available = (1001, 751), centered = (501, 376)
        assertEquals(
            IntOffset(-501, -376),
            clampCenteredDragOffset(IntOffset(-900, -900), IntSize(1281, 901), window),
        )
        assertEquals(
            IntOffset(500, 375),
            clampCenteredDragOffset(IntOffset(900, 900), IntSize(1281, 901), window),
        )
        // Oversized window stays centered at zero offset
        assertEquals(
            IntOffset.Zero,
            clampCenteredDragOffset(IntOffset(150, -90), IntSize(200, 100), window),
        )
        // Unmeasured container/window returns input unchanged
        assertEquals(
            IntOffset(42, -17),
            clampCenteredDragOffset(IntOffset(42, -17), IntSize.Zero, window),
        )
    }
}
