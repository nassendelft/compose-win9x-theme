package nl.ncaj.theme.win9x

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals

class ThemeTest {

    @Test
    fun colorSchemeUsesWin95DefaultSystemColors() {
        val scheme = ColorScheme()

        assertEquals(Color(0xFF000000), scheme.windowFrame)
        assertEquals(Color(0xFFC0C0C0), scheme.buttonFace)
        assertEquals(Color(0xFFFFFFFF), scheme.buttonHighlight)
        assertEquals(Color(0xFFDFDFDF), scheme.buttonLight)
        assertEquals(Color(0xFF808080), scheme.buttonShadow)
        assertEquals(Color(0xFFFFFFFF), scheme.window)
        assertEquals(Color(0xFF000000), scheme.windowText)
        assertEquals(Color(0xFF000000), scheme.buttonText)
        assertEquals(Color(0xFF808080), scheme.grayText)
        assertEquals(Color(0xFF000080), scheme.selection)
        assertEquals(Color(0xFFFFFFFF), scheme.highlightText)
        assertEquals(Color(0xFF000080), scheme.activeCaption)
        assertEquals(Color(0xFFFFFFFF), scheme.captionText)
        assertEquals(Color(0xFF808080), scheme.inactiveCaption)
        assertEquals(Color(0xFFC0C0C0), scheme.inactiveCaptionText)
        assertEquals(Color(0xFFFFFFE1), scheme.infoBackground)
        assertEquals(Color(0xFF000000), scheme.infoText)
    }

    @Test
    fun colorSchemeCopyAndUpdatePreserveAllTokens() {
        val custom = ColorScheme(
            windowFrame = Color(0xFF111111),
            buttonFace = Color(0xFF222222),
            buttonHighlight = Color(0xFF333333),
            buttonShadow = Color(0xFF444444),
            selection = Color(0xFF555555),
            activeCaption = Color(0xFF666666),
            captionText = Color(0xFF777777),
            buttonLight = Color(0xFF888888),
            window = Color(0xFF999999),
            windowText = Color(0xFFAAAAAA),
            buttonText = Color(0xFFBBBBBB),
            grayText = Color(0xFFCCCCCC),
            highlightText = Color(0xFFDDDDDD),
            inactiveCaption = Color(0xFFEEEEEE),
            inactiveCaptionText = Color(0xFF123456),
            infoBackground = Color(0xFF654321),
            infoText = Color(0xFFABCDEF),
        )

        val copied = custom.copy()
        assertEquals(custom.buttonLight, copied.buttonLight)
        assertEquals(custom.window, copied.window)
        assertEquals(custom.windowText, copied.windowText)
        assertEquals(custom.buttonText, copied.buttonText)
        assertEquals(custom.grayText, copied.grayText)
        assertEquals(custom.highlightText, copied.highlightText)
        assertEquals(custom.inactiveCaption, copied.inactiveCaption)
        assertEquals(custom.inactiveCaptionText, copied.inactiveCaptionText)
        assertEquals(custom.infoBackground, copied.infoBackground)
        assertEquals(custom.infoText, copied.infoText)

        val target = ColorScheme()
        target.updateColorSchemeFrom(custom)
        assertEquals(custom.window, target.window)
        assertEquals(custom.inactiveCaptionText, target.inactiveCaptionText)
        assertEquals(custom.infoBackground, target.infoBackground)
        assertEquals(custom.infoText, target.infoText)
    }

    @Test
    fun typographyCopyPreservesFocusedTextStyle() {
        val original = Typography(
            default = TextStyle(fontSize = 11.sp),
            disabled = TextStyle(fontSize = 11.sp),
            caption = TextStyle(fontSize = 11.sp),
            focused = TextStyle(color = Color.Yellow, fontSize = 11.sp),
        )

        val copied = original.copy()
        assertEquals(original.focused, copied.focused)
    }
}
