package nl.ncaj.theme.win9x

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import nl.ncaj.theme.win9x.controls.TextBoxVisualState
import nl.ncaj.theme.win9x.controls.applyTextBoxInputLimit
import nl.ncaj.theme.win9x.controls.editCopy
import nl.ncaj.theme.win9x.controls.editCut
import nl.ncaj.theme.win9x.controls.editDelete
import nl.ncaj.theme.win9x.controls.editPaste
import nl.ncaj.theme.win9x.controls.editSelectAll
import nl.ncaj.theme.win9x.controls.resolveTextBoxVisualState
import nl.ncaj.theme.win9x.controls.stepSpinValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TextAndSpinBoxTest {

    private val colors = ColorScheme()

    @Test
    fun textBoxVisualStateDistinguishesEditableReadOnlyAndDisabled() {
        assertEquals(
            TextBoxVisualState(
                backgroundColor = colors.window,
                useReadOnlyBorder = false,
                useDisabledText = false,
            ),
            resolveTextBoxVisualState(enabled = true, readOnly = false, colorScheme = colors),
        )
        assertEquals(
            TextBoxVisualState(
                backgroundColor = colors.buttonFace,
                useReadOnlyBorder = true,
                useDisabledText = false,
            ),
            resolveTextBoxVisualState(enabled = true, readOnly = true, colorScheme = colors),
        )
        assertEquals(
            TextBoxVisualState(
                backgroundColor = colors.buttonFace,
                useReadOnlyBorder = false,
                useDisabledText = true,
            ),
            resolveTextBoxVisualState(enabled = false, readOnly = false, colorScheme = colors),
        )
    }

    @Test
    fun textBoxInputLimitTruncatesAndSignalsAutoExitOnce() {
        val (clamped, reached) = applyTextBoxInputLimit(
            previousText = "123",
            nextValue = TextFieldValue("12345", selection = TextRange(5)),
            maxLength = 4,
        )
        assertEquals("1234", clamped.text)
        assertEquals(TextRange(4), clamped.selection)
        assertEquals(true, reached)

        val (_, reachedAgain) = applyTextBoxInputLimit(
            previousText = "1234",
            nextValue = TextFieldValue("12345", selection = TextRange(5)),
            maxLength = 4,
        )
        assertEquals(false, reachedAgain)
    }

    @Test
    fun textBoxEditOperationsHandleForwardAndReverseSelections() {
        val value = TextFieldValue("Hello World", selection = TextRange(11, 6))
        assertEquals("World", editCopy(value))

        val cutResult = editCut(value)
        assertEquals("Hello " to "World", cutResult?.let { it.first.text to it.second })
        assertEquals(TextRange(6), cutResult?.first?.selection)

        val deleted = editDelete(value)
        assertEquals("Hello ", deleted?.text)
        assertEquals(TextRange(6), deleted?.selection)

        val collapsed = TextFieldValue("Hello", selection = TextRange(2))
        assertNull(editCopy(collapsed))
        assertNull(editCut(collapsed))
        assertNull(editDelete(collapsed))

        val pasted = editPaste(value, clipText = "Windows95", maxLength = 12)
        assertEquals("Hello Window", pasted.text)
        assertEquals(TextRange(12), pasted.selection)

        val selectedAll = editSelectAll(collapsed)
        assertEquals(TextRange(0, 5), selectedAll.selection)
    }

    @Test
    fun spinValueStepsClampOrWrapAround() {
        assertEquals(12, stepSpinValue(12, delta = 1, range = 1..12, wrapAround = false))
        assertEquals(1, stepSpinValue(1, delta = -1, range = 1..12, wrapAround = false))
        assertEquals(1, stepSpinValue(12, delta = 1, range = 1..12, wrapAround = true))
        assertEquals(12, stepSpinValue(1, delta = -1, range = 1..12, wrapAround = true))
        assertEquals(2, stepSpinValue(11, delta = 3, range = 1..12, wrapAround = true))
        assertEquals(5, stepSpinValue(5, delta = 1, range = IntRange.EMPTY, wrapAround = true))
    }
}
