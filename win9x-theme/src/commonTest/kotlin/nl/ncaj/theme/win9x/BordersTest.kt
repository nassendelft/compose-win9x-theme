package nl.ncaj.theme.win9x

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
                innerStartTop = scheme.buttonFace,
                innerEndBottom = scheme.buttonShadow,
            ),
        )
    }

    @Test
    fun buttonNormalBorderMatchesWin95HigEdgeOrder() {
        val scheme = ColorScheme()
        val border = buttonNormalBorderSpec(scheme, borderWidth = 2f)

        assertEquals(scheme.buttonHighlight, border.outerStartTop)
        assertEquals(scheme.buttonFace, border.innerStartTop)
        assertEquals(scheme.buttonShadow, border.innerEndBottom)
        assertEquals(scheme.windowFrame, border.outerEndBottom)
        assertEquals(2f, border.borderWidth)
    }

    @Test
    fun buttonPressedBorderMatchesWin95HigEdgeOrder() {
        val scheme = ColorScheme()
        val border = buttonPressedBorderSpec(scheme, borderWidth = 2f)

        assertEquals(scheme.windowFrame, border.outerStartTop)
        assertEquals(scheme.buttonShadow, border.innerStartTop)
        assertEquals(scheme.buttonFace, border.innerEndBottom)
        assertEquals(scheme.buttonHighlight, border.outerEndBottom)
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
