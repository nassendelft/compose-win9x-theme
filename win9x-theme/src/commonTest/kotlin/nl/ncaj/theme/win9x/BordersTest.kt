package nl.ncaj.theme.win9x

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BordersTest {

    @Test
    fun borderWidthTokensAreCrispWholeDpValues() {
        assertEquals(1.dp, Win9xTheme.singleBorderWidthDp)
        assertEquals(2.dp, Win9xTheme.borderWidthDp)
    }

    @Test
    fun resolveBorderStrokeWidthDistinguishesSingleAndDoubleLayerBorders() {
        val scheme = ColorScheme()

        assertEquals(
            1f,
            resolveBorderStrokeWidth(
                borderWidth = 1f,
                innerStartTop = null,
                innerEndBottom = null,
            ),
        )
        assertEquals(
            1f,
            resolveBorderStrokeWidth(
                borderWidth = 2f,
                innerStartTop = scheme.buttonLight,
                innerEndBottom = scheme.buttonShadow,
            ),
        )
    }

    @Test
    fun buttonNormalBorderMatchesWin32SoftRaisedEdgeOrder() {
        val scheme = ColorScheme(
            buttonHighlight = Color(0xFF111111),
            buttonLight = Color(0xFF222222),
            buttonShadow = Color(0xFF333333),
            buttonDarkShadow = Color(0xFF444444),
            windowFrame = Color(0xFF555555),
        )
        val border = buttonNormalBorderSpec(scheme, borderWidth = 2f)

        assertEquals(scheme.buttonHighlight, border.outerStartTop)
        assertEquals(scheme.buttonLight, border.innerStartTop)
        assertEquals(scheme.buttonShadow, border.innerEndBottom)
        assertEquals(scheme.buttonDarkShadow, border.outerEndBottom)
        assertEquals(2f, border.borderWidth)
    }

    @Test
    fun buttonPressedBorderMatchesWin32SoftSunkenEdgeOrder() {
        val scheme = ColorScheme(
            buttonHighlight = Color(0xFF111111),
            buttonLight = Color(0xFF222222),
            buttonShadow = Color(0xFF333333),
            buttonDarkShadow = Color(0xFF444444),
            windowFrame = Color(0xFF555555),
        )
        val border = buttonPressedBorderSpec(scheme, borderWidth = 2f)

        assertEquals(scheme.buttonDarkShadow, border.outerStartTop)
        assertEquals(scheme.buttonShadow, border.innerStartTop)
        assertEquals(scheme.buttonLight, border.innerEndBottom)
        assertEquals(scheme.buttonHighlight, border.outerEndBottom)
        assertEquals(2f, border.borderWidth)
    }

    @Test
    fun innerButtonNormalBorderMatchesWin32NormalRaisedEdgeOrder() {
        val scheme = ColorScheme(
            buttonHighlight = Color(0xFF111111),
            buttonLight = Color(0xFF222222),
            buttonShadow = Color(0xFF333333),
            buttonDarkShadow = Color(0xFF444444),
            windowFrame = Color(0xFF555555),
        )
        val border = innerButtonNormalBorderSpec(scheme, borderWidth = 2f)

        assertEquals(scheme.buttonLight, border.outerStartTop)
        assertEquals(scheme.buttonHighlight, border.innerStartTop)
        assertEquals(scheme.buttonShadow, border.innerEndBottom)
        assertEquals(scheme.buttonDarkShadow, border.outerEndBottom)
        assertEquals(2f, border.borderWidth)
    }

    @Test
    fun innerButtonPressedBorderFlattensToSingleButtonShadowOutline() {
        val scheme = ColorScheme()
        val border = innerButtonPressedBorderSpec(scheme, singleBorderWidth = 1f)

        assertEquals(scheme.buttonShadow, border.outerStartTop)
        assertEquals(scheme.buttonShadow, border.outerEndBottom)
        assertNull(border.innerStartTop)
        assertNull(border.innerEndBottom)
        assertEquals(1f, border.borderWidth)
    }
}
