package nl.ncaj.theme.win9x

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import nl.ncaj.theme.win9x.controls.resolveScrollbarShaftSolidColor
import nl.ncaj.theme.win9x.controls.resolveTextStyle
import nl.ncaj.theme.win9x.controls.resolveTitleBarColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ThemeTest {

    @Test
    fun colorSchemeUsesWin9xDefaultSystemColors() {
        val scheme = ColorScheme()

        assertEquals(Color(0xFFC0C0C0), scheme.scrollbar)
        assertEquals(Color(0xFF008080), scheme.desktop)
        assertEquals(Color(0xFF000080), scheme.activeCaption)
        assertEquals(Color(0xFF808080), scheme.inactiveCaption)
        assertEquals(Color(0xFFC0C0C0), scheme.menu)
        assertEquals(Color(0xFFFFFFFF), scheme.window)
        assertEquals(Color(0xFF000000), scheme.windowFrame)
        assertEquals(Color(0xFF000000), scheme.menuText)
        assertEquals(Color(0xFF000000), scheme.windowText)
        assertEquals(Color(0xFFFFFFFF), scheme.captionText)
        assertEquals(Color(0xFFC0C0C0), scheme.activeBorder)
        assertEquals(Color(0xFFC0C0C0), scheme.inactiveBorder)
        assertEquals(Color(0xFF808080), scheme.appWorkspace)
        assertEquals(Color(0xFF000080), scheme.highlight)
        assertEquals(Color(0xFFFFFFFF), scheme.highlightText)
        assertEquals(Color(0xFFC0C0C0), scheme.buttonFace)
        assertEquals(Color(0xFF808080), scheme.buttonShadow)
        assertEquals(Color(0xFF808080), scheme.grayText)
        assertEquals(Color(0xFF000000), scheme.buttonText)
        assertEquals(Color(0xFFC0C0C0), scheme.inactiveCaptionText)
        assertEquals(Color(0xFFFFFFFF), scheme.buttonHighlight)
        assertEquals(Color(0xFF000000), scheme.buttonDarkShadow)
        assertEquals(Color(0xFFDFDFDF), scheme.buttonLight)
        assertEquals(Color(0xFF000000), scheme.infoText)
        assertEquals(Color(0xFFFFFFE1), scheme.infoBackground)
        assertEquals(Color(0xFF0000FF), scheme.hotLight)
        assertEquals(Color(0xFF000080), scheme.gradientActiveCaption)
        assertEquals(Color(0xFF808080), scheme.gradientInactiveCaption)
    }

    @Test
    fun gradientCaptionsDefaultToMatchingSolidCaptionColors() {
        val custom = ColorScheme(
            activeCaption = Color(0xFF800000),
            inactiveCaption = Color(0xFF404040),
        )

        assertEquals(Color(0xFF800000), custom.gradientActiveCaption)
        assertEquals(Color(0xFF404040), custom.gradientInactiveCaption)
        assertEquals(Color(0xFF800000) to Color(0xFF800000), resolveTitleBarColors(isActive = true, custom))
        assertEquals(Color(0xFF404040) to Color(0xFF404040), resolveTitleBarColors(isActive = false, custom))
    }

    @Test
    fun colorSchemeCopyAndUpdatePreserveAllTokens() {
        val custom = ColorScheme(
            scrollbar = Color(0xFF010101),
            desktop = Color(0xFF020202),
            activeCaption = Color(0xFF030303),
            inactiveCaption = Color(0xFF040404),
            menu = Color(0xFF050505),
            window = Color(0xFF060606),
            windowFrame = Color(0xFF070707),
            menuText = Color(0xFF080808),
            windowText = Color(0xFF090909),
            captionText = Color(0xFF0A0A0A),
            activeBorder = Color(0xFF0B0B0B),
            inactiveBorder = Color(0xFF0C0C0C),
            appWorkspace = Color(0xFF0D0D0D),
            highlight = Color(0xFF0E0E0E),
            highlightText = Color(0xFF0F0F0F),
            buttonFace = Color(0xFF101010),
            buttonShadow = Color(0xFF111111),
            grayText = Color(0xFF121212),
            buttonText = Color(0xFF131313),
            inactiveCaptionText = Color(0xFF141414),
            buttonHighlight = Color(0xFF151515),
            buttonDarkShadow = Color(0xFF161616),
            buttonLight = Color(0xFF171717),
            infoText = Color(0xFF181818),
            infoBackground = Color(0xFF191919),
            hotLight = Color(0xFF1A1A1A),
            gradientActiveCaption = Color(0xFF1B1B1B),
            gradientInactiveCaption = Color(0xFF1C1C1C),
        )

        val copied = custom.copy()
        assertEquals(custom.scrollbar, copied.scrollbar)
        assertEquals(custom.desktop, copied.desktop)
        assertEquals(custom.activeCaption, copied.activeCaption)
        assertEquals(custom.inactiveCaption, copied.inactiveCaption)
        assertEquals(custom.menu, copied.menu)
        assertEquals(custom.window, copied.window)
        assertEquals(custom.windowFrame, copied.windowFrame)
        assertEquals(custom.menuText, copied.menuText)
        assertEquals(custom.windowText, copied.windowText)
        assertEquals(custom.captionText, copied.captionText)
        assertEquals(custom.activeBorder, copied.activeBorder)
        assertEquals(custom.inactiveBorder, copied.inactiveBorder)
        assertEquals(custom.appWorkspace, copied.appWorkspace)
        assertEquals(custom.highlight, copied.highlight)
        assertEquals(custom.highlightText, copied.highlightText)
        assertEquals(custom.buttonFace, copied.buttonFace)
        assertEquals(custom.buttonShadow, copied.buttonShadow)
        assertEquals(custom.grayText, copied.grayText)
        assertEquals(custom.buttonText, copied.buttonText)
        assertEquals(custom.inactiveCaptionText, copied.inactiveCaptionText)
        assertEquals(custom.buttonHighlight, copied.buttonHighlight)
        assertEquals(custom.buttonDarkShadow, copied.buttonDarkShadow)
        assertEquals(custom.buttonLight, copied.buttonLight)
        assertEquals(custom.infoText, copied.infoText)
        assertEquals(custom.infoBackground, copied.infoBackground)
        assertEquals(custom.hotLight, copied.hotLight)
        assertEquals(custom.gradientActiveCaption, copied.gradientActiveCaption)
        assertEquals(custom.gradientInactiveCaption, copied.gradientInactiveCaption)

        val target = ColorScheme()
        target.updateColorSchemeFrom(custom)
        assertEquals(custom.scrollbar, target.scrollbar)
        assertEquals(custom.desktop, target.desktop)
        assertEquals(custom.menu, target.menu)
        assertEquals(custom.menuText, target.menuText)
        assertEquals(custom.activeBorder, target.activeBorder)
        assertEquals(custom.inactiveBorder, target.inactiveBorder)
        assertEquals(custom.appWorkspace, target.appWorkspace)
        assertEquals(custom.highlight, target.highlight)
        assertEquals(custom.buttonDarkShadow, target.buttonDarkShadow)
        assertEquals(custom.hotLight, target.hotLight)
        assertEquals(custom.gradientActiveCaption, target.gradientActiveCaption)
        assertEquals(custom.gradientInactiveCaption, target.gradientInactiveCaption)
    }

    @Test
    fun builtInWin9xPresetsMatchWindowsSpecification() {
        val win98 = Win9xColorSchemes.windows98()
        assertEquals(Color(0xFF000080) to Color(0xFF1084D0), resolveTitleBarColors(isActive = true, win98))
        assertEquals(Color(0xFF808080) to Color(0xFFB5B5B5), resolveTitleBarColors(isActive = false, win98))

        val desert = Win9xColorSchemes.desert()
        assertEquals(Color(0xFFD5CCBB), desert.buttonFace)
        assertEquals(Color(0xFFEAE6DD), desert.scrollbar)
        assertEquals(Color(0xFF008080) to Color(0xFF84BDAA), resolveTitleBarColors(isActive = true, desert))

        val hc1 = Win9xColorSchemes.highContrast1()
        assertEquals(Color(0xFF000000), hc1.window)
        assertEquals(Color(0xFFFFFF00), hc1.windowText)
        assertEquals(Color(0xFFFFFFFF), hc1.buttonText)
        assertEquals(Color(0xFF0000FF), hc1.activeBorder)
        assertEquals(Color(0xFF00FFFF), hc1.inactiveBorder)
    }

    @Test
    fun scrollbarShaftUsesDitherOnStandardSchemeAndSolidColorWhenTintedOrCustomized() {
        assertNull(resolveScrollbarShaftSolidColor(Win9xColorSchemes.windowsStandard()))
        assertNull(resolveScrollbarShaftSolidColor(Win9xColorSchemes.windows98()))

        assertEquals(
            Color(0xFFEAE6DD),
            resolveScrollbarShaftSolidColor(Win9xColorSchemes.desert()),
        )
        assertEquals(
            Color(0xFF000000),
            resolveScrollbarShaftSolidColor(Win9xColorSchemes.highContrastBlack()),
        )
        assertEquals(
            Color(0xFFFFFFFF),
            resolveScrollbarShaftSolidColor(Win9xColorSchemes.highContrastWhite()),
        )
        assertEquals(
            Color(0xFFA0A0A0),
            resolveScrollbarShaftSolidColor(ColorScheme(scrollbar = Color(0xFFA0A0A0))),
        )
    }

    @Test
    fun typographyCopyAndSurfaceTextColorResolutionWorkCorrectly() {
        val original = Typography(
            default = TextStyle(color = Color.Black, fontSize = 11.sp),
            disabled = TextStyle(color = Color.Gray, fontSize = 11.sp),
            caption = TextStyle(color = Color.White, fontSize = 11.sp),
            focused = TextStyle(color = Color.Yellow, fontSize = 11.sp),
        )

        val copied = original.copy()
        assertEquals(original.focused, copied.focused)

        assertEquals(
            Color.Cyan,
            resolveTextStyle(original, enabled = true, selected = false, defaultTextColor = Color.Cyan).color,
        )
        assertEquals(
            Color.Yellow,
            resolveTextStyle(original, enabled = true, selected = true, defaultTextColor = Color.Cyan).color,
        )
        assertEquals(
            Color.Gray,
            resolveTextStyle(original, enabled = false, selected = false, defaultTextColor = Color.Cyan).color,
        )
    }
}
