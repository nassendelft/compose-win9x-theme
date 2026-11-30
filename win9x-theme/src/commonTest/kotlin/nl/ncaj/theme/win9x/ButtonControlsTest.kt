package nl.ncaj.theme.win9x

import nl.ncaj.theme.win9x.controls.OptionSetState
import nl.ncaj.theme.win9x.controls.OptionSetVisualState
import nl.ncaj.theme.win9x.controls.resolveOptionSetVisualState
import kotlin.test.Test
import kotlin.test.assertEquals

class ButtonControlsTest {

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
