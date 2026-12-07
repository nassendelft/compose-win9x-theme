package nl.ncaj.theme.win9x

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import nl.ncaj.theme.win9x.controls.ShortcutCaptureResult
import nl.ncaj.theme.win9x.controls.ShortcutKey
import nl.ncaj.theme.win9x.controls.ShortcutModifiers
import nl.ncaj.theme.win9x.controls.TooltipDefaults
import nl.ncaj.theme.win9x.controls.TooltipGroupState
import nl.ncaj.theme.win9x.controls.computeTooltipPopupPosition
import nl.ncaj.theme.win9x.controls.formatShortcutKey
import nl.ncaj.theme.win9x.controls.resolveShortcutKeyCapture
import nl.ncaj.theme.win9x.controls.resolveTooltipShowDelayMillis
import nl.ncaj.theme.win9x.controls.resolveWellGridNavigationIndex
import kotlin.test.Test
import kotlin.test.assertEquals

class InputAndAssistControlsTest {

    // region Tooltip

    @Test
    fun tooltipDelaySupportsInitialWaitAndInstantHandoff() {
        assertEquals(
            TooltipDefaults.InitialDelayMillis,
            resolveTooltipShowDelayMillis(
                hasActiveTooltip = false,
                lastDismissedAtMillis = null,
                nowMillis = 1000L,
            ),
        )
        // Active sibling tooltip triggers immediate handoff
        assertEquals(
            0L,
            resolveTooltipShowDelayMillis(
                hasActiveTooltip = true,
                lastDismissedAtMillis = null,
                nowMillis = 1000L,
            ),
        )
        // Recently dismissed tooltip within handoff window triggers immediate display
        assertEquals(
            0L,
            resolveTooltipShowDelayMillis(
                hasActiveTooltip = false,
                lastDismissedAtMillis = 900L,
                nowMillis = 1200L,
                handoffWindowMillis = 350L,
            ),
        )
        // Expired handoff window falls back to initial delay
        assertEquals(
            500L,
            resolveTooltipShowDelayMillis(
                hasActiveTooltip = false,
                lastDismissedAtMillis = 500L,
                nowMillis = 1200L,
                initialDelayMillis = 500L,
                handoffWindowMillis = 350L,
            ),
        )
    }

    @Test
    fun tooltipGroupStateCoordinatesActiveOwnerAndHandoff() {
        val group = TooltipGroupState(initialDelayMillis = 500L, handoffWindowMillis = 300L)
        val first = Any()
        val second = Any()

        assertEquals(500L, group.showDelayFor(first, nowMillis = 100L))
        group.onShown(first)
        assertEquals(0L, group.showDelayFor(second, nowMillis = 200L))

        group.onDismissed(first, nowMillis = 250L, recordHandoff = true)
        assertEquals(0L, group.showDelayFor(second, nowMillis = 400L))
        assertEquals(500L, group.showDelayFor(second, nowMillis = 700L))

        group.clearHandoff()
        assertEquals(500L, group.showDelayFor(second, nowMillis = 400L))
    }

    @Test
    fun tooltipPopupPositionPlacesBelowFlipsAboveAndClampsHorizontal() {
        val window = IntSize(width = 400, height = 300)
        val popup = IntSize(width = 100, height = 24)

        // Normal placement below anchor
        assertEquals(
            IntOffset(50, 124),
            computeTooltipPopupPosition(
                anchorBounds = IntRect(left = 50, top = 100, right = 110, bottom = 120),
                windowSize = window,
                popupContentSize = popup,
                verticalOffsetPx = 4,
            ),
        )

        // Flips above anchor when below overflows viewport bottom
        assertEquals(
            IntOffset(50, 252),
            computeTooltipPopupPosition(
                anchorBounds = IntRect(left = 50, top = 280, right = 110, bottom = 296),
                windowSize = window,
                popupContentSize = popup,
                verticalOffsetPx = 4,
            ),
        )

        // Clamps horizontally when near right edge
        assertEquals(
            IntOffset(300, 124),
            computeTooltipPopupPosition(
                anchorBounds = IntRect(left = 350, top = 100, right = 390, bottom = 120),
                windowSize = window,
                popupContentSize = popup,
                verticalOffsetPx = 4,
            ),
        )
    }

    // endregion

    // region WellGroup

    @Test
    fun wellGridNavigationMovesAcrossRowsColumnsAndSkipsDisabledCells() {
        // 4 columns x 2 rows, index 5 is disabled
        val enabled = listOf(true, true, true, true, true, false, true, true)

        assertEquals(1, resolveWellGridNavigationIndex(enabled, currentIndex = 0, columns = 4, key = Key.DirectionRight))
        assertEquals(6, resolveWellGridNavigationIndex(enabled, currentIndex = 4, columns = 4, key = Key.DirectionRight))
        assertEquals(4, resolveWellGridNavigationIndex(enabled, currentIndex = 6, columns = 4, key = Key.DirectionLeft))
        assertEquals(4, resolveWellGridNavigationIndex(enabled, currentIndex = 0, columns = 4, key = Key.DirectionDown))
        // Down from index 1 lands on disabled index 5 (no row below) -> returns -1
        assertEquals(-1, resolveWellGridNavigationIndex(enabled, currentIndex = 1, columns = 4, key = Key.DirectionDown))
        assertEquals(2, resolveWellGridNavigationIndex(enabled, currentIndex = 6, columns = 4, key = Key.DirectionUp))
        assertEquals(0, resolveWellGridNavigationIndex(enabled, currentIndex = 6, columns = 4, key = Key.MoveHome))
        assertEquals(7, resolveWellGridNavigationIndex(enabled, currentIndex = 0, columns = 4, key = Key.MoveEnd))
    }

    @Test
    fun wellLinearNavigationTreatsUpDownAsPreviousNextWhenSingleColumn() {
        val enabled = listOf(true, false, true)
        assertEquals(2, resolveWellGridNavigationIndex(enabled, currentIndex = 0, columns = 1, key = Key.DirectionDown))
        assertEquals(0, resolveWellGridNavigationIndex(enabled, currentIndex = 2, columns = 1, key = Key.DirectionUp))
    }

    // endregion

    // region ShortcutKeyInput

    @Test
    fun shortcutKeyFormattingFollowsCanonicalOrder() {
        assertEquals("None", formatShortcutKey(null))
        assertEquals("Unassigned", formatShortcutKey(null, emptyLabel = "Unassigned"))
        assertEquals("F5", ShortcutKey(key = Key.F5).format())
        assertEquals(
            "Ctrl+Alt+Shift+K",
            ShortcutKey(key = Key.K, ctrl = true, alt = true, shift = true).format(),
        )
        assertEquals(
            "Ctrl+Shift+F2",
            ShortcutKey(key = Key.F2, ctrl = true, shift = true).format(),
        )
    }

    @Test
    fun shortcutKeyCaptureHandlesFallbackModifiersFunctionKeysClearAndNavigationIgnore() {
        // Unmodified letter applies fallback Ctrl+Alt
        assertEquals(
            ShortcutCaptureResult.Captured(ShortcutKey(key = Key.A, ctrl = true, alt = true, shift = false)),
            resolveShortcutKeyCapture(key = Key.A, ctrl = false, alt = false, shift = false),
        )
        // Shift-only letter preserves Shift and applies fallback Ctrl+Alt
        assertEquals(
            ShortcutCaptureResult.Captured(ShortcutKey(key = Key.A, ctrl = true, alt = true, shift = true)),
            resolveShortcutKeyCapture(key = Key.A, ctrl = false, alt = false, shift = true),
        )
        // Custom fallback modifier (Ctrl+Shift)
        assertEquals(
            ShortcutCaptureResult.Captured(ShortcutKey(key = Key.B, ctrl = true, alt = false, shift = true)),
            resolveShortcutKeyCapture(
                key = Key.B,
                ctrl = false,
                alt = false,
                shift = false,
                fallbackModifiers = ShortcutModifiers(ctrl = true, alt = false, shift = true),
            ),
        )
        // Function keys are valid unmodified
        assertEquals(
            ShortcutCaptureResult.Captured(ShortcutKey(key = Key.F9, ctrl = false, alt = false, shift = false)),
            resolveShortcutKeyCapture(key = Key.F9, ctrl = false, alt = false, shift = false),
        )
        // Explicit Ctrl+S keeps exact modifiers
        assertEquals(
            ShortcutCaptureResult.Captured(ShortcutKey(key = Key.S, ctrl = true, alt = false, shift = false)),
            resolveShortcutKeyCapture(key = Key.S, ctrl = true, alt = false, shift = false),
        )
        // Backspace & unmodified Delete clear shortcut
        assertEquals(
            ShortcutCaptureResult.Cleared,
            resolveShortcutKeyCapture(key = Key.Backspace, ctrl = false, alt = false, shift = false),
        )
        assertEquals(
            ShortcutCaptureResult.Cleared,
            resolveShortcutKeyCapture(key = Key.Delete, ctrl = false, alt = false, shift = false),
        )
        // Ctrl+Delete is captured rather than cleared
        assertEquals(
            ShortcutCaptureResult.Captured(ShortcutKey(key = Key.Delete, ctrl = true, alt = false, shift = false)),
            resolveShortcutKeyCapture(key = Key.Delete, ctrl = true, alt = false, shift = false),
        )
        // Dialog/form navigation & modifier-only keys are ignored
        assertEquals(
            ShortcutCaptureResult.Ignored,
            resolveShortcutKeyCapture(key = Key.Tab, ctrl = false, alt = false, shift = false),
        )
        assertEquals(
            ShortcutCaptureResult.Ignored,
            resolveShortcutKeyCapture(key = Key.Escape, ctrl = false, alt = false, shift = false),
        )
        assertEquals(
            ShortcutCaptureResult.Ignored,
            resolveShortcutKeyCapture(key = Key.Enter, ctrl = false, alt = false, shift = false),
        )
        assertEquals(
            ShortcutCaptureResult.Ignored,
            resolveShortcutKeyCapture(key = Key.CtrlLeft, ctrl = true, alt = false, shift = false),
        )
    }

    @Test
    fun mnemonicRegistrySuppressionBlocksDispatchWhileShortcutInputIsFocused() {
        val registry = MnemonicRegistry()
        val mnemonicToken = Any()
        val suppressionToken = Any()
        var triggerCount = 0

        registry.register(mnemonicToken, 'U', enabled = true) { triggerCount++ }
        assertEquals(true, registry.dispatch('U'))
        assertEquals(1, triggerCount)

        registry.suppress(suppressionToken)
        assertEquals(false, registry.dispatch('U'))
        assertEquals(1, triggerCount)

        registry.unsuppress(suppressionToken)
        assertEquals(true, registry.dispatch('U'))
        assertEquals(2, triggerCount)
    }

    // endregion
}
