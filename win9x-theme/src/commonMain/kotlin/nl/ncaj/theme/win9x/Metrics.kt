package nl.ncaj.theme.win9x

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Standard Windows 95 sizing metrics and Dialog Base Units (DLUs) from the Windows 95 HIG
 * (Ch. 13, Fig. 13.23).
 *
 * A Dialog Base Unit is a font-relative layout unit defined from the dialog font (8-pt MS Sans
 * Serif at 96 DPI):
 * - 1 horizontal dialog base unit = 1/4 of the average character width (6 px / 4 = `1.5.dp`).
 * - 1 vertical dialog base unit = 1/8 of the character height (13 px / 8 = `1.625.dp`).
 */
object Win9xMetrics {
    /** Width of one horizontal dialog base unit (1/4 average character width of 8-pt MS Sans Serif). */
    val horizontalDialogBaseUnit: Dp = 1.5.dp

    /** Height of one vertical dialog base unit (1/8 character height of 8-pt MS Sans Serif). */
    val verticalDialogBaseUnit: Dp = 1.625.dp

    /** Converts a count of horizontal dialog base units into [Dp]. */
    fun horizontalDialogBaseUnits(units: Int): Dp = horizontalDialogBaseUnit * units

    /** Converts a count of vertical dialog base units into [Dp]. */
    fun verticalDialogBaseUnits(units: Int): Dp = verticalDialogBaseUnit * units

    /** Standard single-line control height (14 vertical dialog base units). */
    val controlHeight: Dp = 23.dp

    /** Default command button minimum size (50 × 14 dialog base units). */
    val buttonMinWidth: Dp = 75.dp
    val buttonMinHeight: Dp = 23.dp

    /** Toolbar button sizes (24×22 with 16×16 glyph; 32×30 with 24×24 glyph). */
    val smallToolbarButtonWidth: Dp = 24.dp
    val smallToolbarButtonHeight: Dp = 22.dp
    val largeToolbarButtonWidth: Dp = 32.dp
    val largeToolbarButtonHeight: Dp = 30.dp

    /** Standard inter-control spacing (at least 3 dialog base units). */
    val controlSpacing: Dp = 6.dp

    /** Standard dialog / secondary window margin (7 dialog base units). */
    val dialogMargin: Dp = 11.dp

    /** Recommended maximum secondary window dimensions (234 × 263 dialog base units). */
    val secondaryWindowMaxWidth: Dp = 415.dp
    val secondaryWindowMaxHeight: Dp = 452.dp

    /** Focus rectangle inset inside command buttons and clearance around text labels. */
    val focusButtonInset: Dp = 4.dp
    val focusLabelClearance: Dp = 1.dp
}
