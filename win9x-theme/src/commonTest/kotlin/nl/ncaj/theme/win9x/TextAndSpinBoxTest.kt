package nl.ncaj.theme.win9x

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import nl.ncaj.theme.win9x.controls.TextBoxVisualState
import nl.ncaj.theme.win9x.controls.applyOverwriteEdit
import nl.ncaj.theme.win9x.controls.applyTextBoxInputLimit
import nl.ncaj.theme.win9x.controls.commitSpinInput
import nl.ncaj.theme.win9x.controls.editCopy
import nl.ncaj.theme.win9x.controls.editCut
import nl.ncaj.theme.win9x.controls.editDelete
import nl.ncaj.theme.win9x.controls.editPaste
import nl.ncaj.theme.win9x.controls.editSelectAll
import nl.ncaj.theme.win9x.controls.isIntermediateSpinInput
import nl.ncaj.theme.win9x.controls.resolveTextBoxVisualState
import nl.ncaj.theme.win9x.controls.stepSpinValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
    fun textBoxOverwriteEditReplacesFollowingCharactersAndPreservesNewlines() {
        // Typing 'X' at index 1 of "abc" replaces 'b' -> "aXc"
        val replaced = applyOverwriteEdit(
            previous = TextFieldValue("abc", selection = TextRange(1)),
            next = TextFieldValue("aXbc", selection = TextRange(2)),
        )
        assertEquals("aXc", replaced.text)
        assertEquals(TextRange(2), replaced.selection)

        // At end of line before newline, does not eat the '\n'
        val beforeNewline = applyOverwriteEdit(
            previous = TextFieldValue("ab\ncd", selection = TextRange(2)),
            next = TextFieldValue("abX\ncd", selection = TextRange(3)),
        )
        assertEquals("abX\ncd", beforeNewline.text)
        assertEquals(TextRange(3), beforeNewline.selection)

        // With non-empty selection, acts normally without eating extra chars
        val replacingSelection = applyOverwriteEdit(
            previous = TextFieldValue("abcd", selection = TextRange(1, 3)),
            next = TextFieldValue("aXd", selection = TextRange(2)),
        )
        assertEquals("aXd", replacingSelection.text)
        assertEquals(TextRange(2), replacingSelection.selection)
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

    @Test
    fun spinBoxAllowsIntermediateNumericEditsAndClampsOnCommit() {
        // Positive range 10..100
        assertTrue(isIntermediateSpinInput("", 10..100))
        assertTrue(isIntermediateSpinInput("2", 10..100))
        assertTrue(isIntermediateSpinInput("25", 10..100))
        assertFalse(isIntermediateSpinInput("-", 10..100))
        assertFalse(isIntermediateSpinInput("-5", 10..100))
        assertFalse(isIntermediateSpinInput("12a", 10..100))

        // Negative range -50..50
        assertTrue(isIntermediateSpinInput("-", -50..50))
        assertTrue(isIntermediateSpinInput("-25", -50..50))
        assertFalse(isIntermediateSpinInput("--5", -50..50))
        assertFalse(isIntermediateSpinInput("5-", -50..50))

        // Commit clamps valid integers and falls back for incomplete text
        assertEquals(25, commitSpinInput("25", fallback = 50, range = 10..100))
        assertEquals(10, commitSpinInput("2", fallback = 50, range = 10..100))
        assertEquals(100, commitSpinInput("999", fallback = 50, range = 10..100))
        assertEquals(50, commitSpinInput("", fallback = 50, range = 10..100))
        assertEquals(-10, commitSpinInput("-", fallback = -10, range = -50..50))
        assertEquals(-50, commitSpinInput("-999", fallback = 0, range = -50..50))
    }
}
