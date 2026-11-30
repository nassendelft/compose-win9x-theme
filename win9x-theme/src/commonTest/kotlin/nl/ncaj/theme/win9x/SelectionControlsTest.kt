package nl.ncaj.theme.win9x

import nl.ncaj.theme.win9x.controls.CheckboxState
import nl.ncaj.theme.win9x.controls.CheckboxVisualState
import nl.ncaj.theme.win9x.controls.OptionButtonVisualState
import nl.ncaj.theme.win9x.controls.nextState
import nl.ncaj.theme.win9x.controls.resolveCheckboxVisualState
import nl.ncaj.theme.win9x.controls.resolveNextOptionIndex
import nl.ncaj.theme.win9x.controls.resolveOptionButtonVisualState
import kotlin.test.Test
import kotlin.test.assertEquals

class SelectionControlsTest {

    private val colors = ColorScheme()

    @Test
    fun optionButtonUsesButtonFaceWhenPressedAndDisabled() {
        assertEquals(
            OptionButtonVisualState(
                fillColor = colors.window,
                dotColor = null,
                contentEnabled = true,
            ),
            resolveOptionButtonVisualState(selected = false, enabled = true, isPressed = false, colorScheme = colors),
        )
        assertEquals(
            OptionButtonVisualState(
                fillColor = colors.buttonFace,
                dotColor = colors.windowText,
                contentEnabled = true,
            ),
            resolveOptionButtonVisualState(selected = true, enabled = true, isPressed = true, colorScheme = colors),
        )
        assertEquals(
            OptionButtonVisualState(
                fillColor = colors.buttonFace,
                dotColor = colors.grayText,
                contentEnabled = false,
            ),
            resolveOptionButtonVisualState(selected = true, enabled = false, isPressed = true, colorScheme = colors),
        )
    }

    @Test
    fun optionButtonGroupNavigationSkipsDisabledAndWraps() {
        val states = listOf(true, false, true, true)
        assertEquals(2, resolveNextOptionIndex(states, currentIndex = 0, delta = 1))
        assertEquals(3, resolveNextOptionIndex(states, currentIndex = 2, delta = 1))
        assertEquals(0, resolveNextOptionIndex(states, currentIndex = 3, delta = 1))
        assertEquals(3, resolveNextOptionIndex(states, currentIndex = 0, delta = -1))
        assertEquals(0, resolveNextOptionIndex(states, currentIndex = 2, delta = -1))
    }

    @Test
    fun optionButtonGroupNavigationHandlesEdgeCases() {
        assertEquals(-1, resolveNextOptionIndex(emptyList(), currentIndex = 0, delta = 1))
        assertEquals(-1, resolveNextOptionIndex(listOf(false, false), currentIndex = 0, delta = 1))
        assertEquals(1, resolveNextOptionIndex(listOf(false, true, false), currentIndex = 1, delta = 1))
        assertEquals(0, resolveNextOptionIndex(listOf(true, true), currentIndex = -1, delta = 1))
        assertEquals(1, resolveNextOptionIndex(listOf(true, true), currentIndex = -1, delta = -1))
    }

    @Test
    fun checkboxStateCyclesThroughMixedCheckedUnchecked() {
        assertEquals(CheckboxState.Checked, CheckboxState.Mixed.nextState(allowMixed = true))
        assertEquals(CheckboxState.Unchecked, CheckboxState.Checked.nextState(allowMixed = true))
        assertEquals(CheckboxState.Mixed, CheckboxState.Unchecked.nextState(allowMixed = true))

        assertEquals(CheckboxState.Checked, CheckboxState.Mixed.nextState(allowMixed = false))
        assertEquals(CheckboxState.Unchecked, CheckboxState.Checked.nextState(allowMixed = false))
        assertEquals(CheckboxState.Checked, CheckboxState.Unchecked.nextState(allowMixed = false))
    }

    @Test
    fun checkboxVisualStateHandlesPressedDisabledAndMixed() {
        assertEquals(
            CheckboxVisualState(
                showCheckeredBackground = false,
                backgroundColor = colors.window,
                checkmarkColor = colors.windowText,
                contentEnabled = true,
            ),
            resolveCheckboxVisualState(CheckboxState.Checked, enabled = true, isPressed = false, colorScheme = colors),
        )
        assertEquals(
            CheckboxVisualState(
                showCheckeredBackground = false,
                backgroundColor = colors.buttonFace,
                checkmarkColor = colors.windowText,
                contentEnabled = true,
            ),
            resolveCheckboxVisualState(CheckboxState.Checked, enabled = true, isPressed = true, colorScheme = colors),
        )
        assertEquals(
            CheckboxVisualState(
                showCheckeredBackground = true,
                backgroundColor = colors.buttonFace,
                checkmarkColor = colors.buttonShadow,
                contentEnabled = true,
            ),
            resolveCheckboxVisualState(CheckboxState.Mixed, enabled = true, isPressed = false, colorScheme = colors),
        )
        assertEquals(
            CheckboxVisualState(
                showCheckeredBackground = false,
                backgroundColor = colors.buttonFace,
                checkmarkColor = colors.buttonShadow,
                contentEnabled = true,
            ),
            resolveCheckboxVisualState(CheckboxState.Mixed, enabled = true, isPressed = true, colorScheme = colors),
        )
        assertEquals(
            CheckboxVisualState(
                showCheckeredBackground = false,
                backgroundColor = colors.buttonFace,
                checkmarkColor = colors.grayText,
                contentEnabled = false,
            ),
            resolveCheckboxVisualState(CheckboxState.Mixed, enabled = false, isPressed = false, colorScheme = colors),
        )
    }
}
