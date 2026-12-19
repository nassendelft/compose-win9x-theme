package nl.ncaj.theme.win9x

import nl.ncaj.theme.win9x.controls.DialogDefaultButtonController
import nl.ncaj.theme.win9x.controls.OptionSetState
import nl.ncaj.theme.win9x.controls.OptionSetVisualState
import nl.ncaj.theme.win9x.controls.resolveEffectiveDefaultButton
import nl.ncaj.theme.win9x.controls.resolveOptionSetVisualState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ButtonControlsTest {

    @Test
    fun dynamicDialogDefaultButtonTransfersFrameToFocusedPushButton() {
        val controller = DialogDefaultButtonController()
        val okId = Any()
        val cancelId = Any()

        // No push button focused -> static isDefault button has the frame
        assertTrue(
            resolveEffectiveDefaultButton(
                isDefault = true,
                buttonId = okId,
                focusedButtonId = controller.focusedButtonId,
                inDialog = true,
                focusable = true,
            ),
        )
        assertFalse(
            resolveEffectiveDefaultButton(
                isDefault = false,
                buttonId = cancelId,
                focusedButtonId = controller.focusedButtonId,
                inDialog = true,
                focusable = true,
            ),
        )

        // Focus moves to Cancel -> Cancel temporarily gets default frame, OK loses it
        controller.focusedButtonId = cancelId
        assertFalse(
            resolveEffectiveDefaultButton(
                isDefault = true,
                buttonId = okId,
                focusedButtonId = controller.focusedButtonId,
                inDialog = true,
                focusable = true,
            ),
        )
        assertTrue(
            resolveEffectiveDefaultButton(
                isDefault = false,
                buttonId = cancelId,
                focusedButtonId = controller.focusedButtonId,
                inDialog = true,
                focusable = true,
            ),
        )

        // Focus leaves Cancel (e.g., to a TextBox) -> OK regains default frame
        controller.focusedButtonId = null
        assertTrue(
            resolveEffectiveDefaultButton(
                isDefault = true,
                buttonId = okId,
                focusedButtonId = controller.focusedButtonId,
                inDialog = true,
                focusable = true,
            ),
        )
        assertFalse(
            resolveEffectiveDefaultButton(
                isDefault = false,
                buttonId = cancelId,
                focusedButtonId = controller.focusedButtonId,
                inDialog = true,
                focusable = true,
            ),
        )

        // Outside dialog scope, only static isDefault applies
        assertFalse(
            resolveEffectiveDefaultButton(
                isDefault = false,
                buttonId = cancelId,
                focusedButtonId = cancelId,
                inDialog = false,
                focusable = true,
            ),
        )
    }

    @Test
    fun optionSetOffVisualStateRespondsToEnabledAndPress() {
        assertEquals(
            OptionSetVisualState(
                showCheckeredBackground = false,
                showPressedBorder = false,
                offsetContent = false,
                contentEnabled = true,
            ),
            resolveOptionSetVisualState(OptionSetState.Off, enabled = true, isPressed = false),
        )
        assertEquals(
            OptionSetVisualState(
                showCheckeredBackground = false,
                showPressedBorder = true,
                offsetContent = true,
                contentEnabled = true,
            ),
            resolveOptionSetVisualState(OptionSetState.Off, enabled = true, isPressed = true),
        )
        assertEquals(
            OptionSetVisualState(
                showCheckeredBackground = false,
                showPressedBorder = false,
                offsetContent = false,
                contentEnabled = false,
            ),
            resolveOptionSetVisualState(OptionSetState.Off, enabled = false, isPressed = true),
        )
    }

    @Test
    fun optionSetOnOmitsCheckerboardWhenDisabled() {
        assertEquals(
            OptionSetVisualState(
                showCheckeredBackground = true,
                showPressedBorder = true,
                offsetContent = true,
                contentEnabled = true,
            ),
            resolveOptionSetVisualState(OptionSetState.On, enabled = true, isPressed = false),
        )
        assertEquals(
            OptionSetVisualState(
                showCheckeredBackground = false,
                showPressedBorder = true,
                offsetContent = true,
                contentEnabled = false,
            ),
            resolveOptionSetVisualState(OptionSetState.On, enabled = false, isPressed = false),
        )
    }

    @Test
    fun optionSetMixedShowsMixedVisualAppearance() {
        assertEquals(
            OptionSetVisualState(
                showCheckeredBackground = true,
                showPressedBorder = false,
                offsetContent = false,
                contentEnabled = false,
            ),
            resolveOptionSetVisualState(OptionSetState.Mixed, enabled = true, isPressed = false),
        )
        assertEquals(
            OptionSetVisualState(
                showCheckeredBackground = true,
                showPressedBorder = true,
                offsetContent = true,
                contentEnabled = false,
            ),
            resolveOptionSetVisualState(OptionSetState.Mixed, enabled = true, isPressed = true),
        )
        assertEquals(
            OptionSetVisualState(
                showCheckeredBackground = false,
                showPressedBorder = false,
                offsetContent = false,
                contentEnabled = false,
            ),
            resolveOptionSetVisualState(OptionSetState.Mixed, enabled = false, isPressed = true),
        )
    }
}
