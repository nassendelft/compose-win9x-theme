package nl.ncaj.theme.win9x

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FoundationVisualsTest {

    @Test
    fun checkerBlockSizeClampsToAtLeastOnePixel() {
        assertEquals(1, resolveCheckerBlockPx(0f))
        assertEquals(1, resolveCheckerBlockPx(-4f))
        assertEquals(1, resolveCheckerBlockPx(1f))
        assertEquals(2, resolveCheckerBlockPx(2f))
    }

    @Test
    fun focusDashColorContrastsAgainstDarkSelection() {
        val scheme = ColorScheme()

        assertEquals(
            scheme.windowFrame,
            resolveFocusDashColor(Color.Unspecified, onSelection = false, colorScheme = scheme),
        )

        val onDarkSelection = resolveFocusDashColor(
            color = Color.Unspecified,
            onSelection = true,
            colorScheme = scheme,
        )
        assertTrue(abs(onDarkSelection.luminance() - scheme.selection.luminance()) >= 0.25f)

        val midGrayScheme = scheme.copy(selection = Color(0xFF808080))
        assertEquals(
            midGrayScheme.highlightText,
            resolveFocusDashColor(Color.Unspecified, onSelection = true, colorScheme = midGrayScheme),
        )

        assertEquals(
            Color.Red,
            resolveFocusDashColor(Color.Red, onSelection = true, colorScheme = scheme),
        )
    }

    @Test
    fun metricsMatchWin95HigDialogBaseUnits() {
        assertEquals(75.dp, Win9xMetrics.horizontalDialogBaseUnits(50))
        assertEquals(Win9xMetrics.buttonMinWidth, Win9xMetrics.horizontalDialogBaseUnits(50))
        assertEquals(22.75.dp, Win9xMetrics.verticalDialogBaseUnits(14))
        assertEquals(23.dp, Win9xMetrics.buttonMinHeight)
        assertEquals(23.dp, Win9xMetrics.controlHeight)
        assertEquals(24.dp, Win9xMetrics.smallToolbarButtonWidth)
        assertEquals(22.dp, Win9xMetrics.smallToolbarButtonHeight)
        assertEquals(32.dp, Win9xMetrics.largeToolbarButtonWidth)
        assertEquals(30.dp, Win9xMetrics.largeToolbarButtonHeight)
        assertEquals(6.dp, Win9xMetrics.controlSpacing)
        assertEquals(11.dp, Win9xMetrics.dialogMargin)
        assertEquals(415.dp, Win9xMetrics.secondaryWindowMaxWidth)
        assertEquals(452.dp, Win9xMetrics.secondaryWindowMaxHeight)
        assertEquals(4.dp, Win9xMetrics.focusButtonInset)
        assertEquals(1.dp, Win9xMetrics.focusLabelClearance)
    }
}
