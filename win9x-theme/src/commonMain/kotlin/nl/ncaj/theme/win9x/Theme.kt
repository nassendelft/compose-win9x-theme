package nl.ncaj.theme.win9x

import androidx.compose.foundation.LocalIndication
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.controls.TypographyTokens

/**
 * Classic Windows 95 / 98 system color palette modeled on the Win32 `GetSysColor` (`winuser.h`)
 * specification and `HKEY_CURRENT_USER\Control Panel\Colors`.
 *
 * Exposes all 28 documented Windows 9x system color indices (`0..24` and `26..28`; undocumented
 * index `25` / `ButtonAlternateFace` is omitted). Defaults match the classic Windows 95 /
 * "Windows Standard" palette with solid title bars; see [Win9xColorSchemes.windows98] for the
 * out-of-the-box Windows 98 gradient title bar palette and other classic built-in schemes.
 *
 * @property scrollbar `COLOR_SCROLLBAR` (`0`, `Scrollbar`) — Scroll bar shaft background.
 * @property desktop `COLOR_DESKTOP` / `COLOR_BACKGROUND` (`1`, `Background`) — Desktop surface.
 * @property activeCaption `COLOR_ACTIVECAPTION` (`2`, `ActiveTitle`) — Active title bar (left/solid).
 * @property inactiveCaption `COLOR_INACTIVECAPTION` (`3`, `InactiveTitle`) — Inactive title bar (left/solid).
 * @property menu `COLOR_MENU` (`4`, `Menu`) — Menu bar and popup menu background.
 * @property window `COLOR_WINDOW` (`5`, `Window`) — Editable control and document window interior.
 * @property windowFrame `COLOR_WINDOWFRAME` (`6`, `WindowFrame`) — Flat 1-px structural frames (`WS_BORDER`, `BS_DEFPUSHBUTTON` outer ring, popups).
 * @property menuText `COLOR_MENUTEXT` (`7`, `MenuText`) — Normal text and glyphs inside menus.
 * @property windowText `COLOR_WINDOWTEXT` (`8`, `WindowText`) — Text inside [window]-surfaced controls.
 * @property captionText `COLOR_CAPTIONTEXT` (`9`, `TitleText`) — Active title bar caption text.
 * @property activeBorder `COLOR_ACTIVEBORDER` (`10`, `ActiveBorder`) — Active window sizing border.
 * @property inactiveBorder `COLOR_INACTIVEBORDER` (`11`, `InactiveBorder`) — Inactive window sizing border.
 * @property appWorkspace `COLOR_APPWORKSPACE` (`12`, `AppWorkspace`) — MDI application workspace background.
 * @property highlight `COLOR_HIGHLIGHT` (`13`, `Hilight`) — Selected item background.
 * @property highlightText `COLOR_HIGHLIGHTTEXT` (`14`, `HilightText`) — Selected item text.
 * @property buttonFace `COLOR_BTNFACE` / `COLOR_3DFACE` (`15`, `ButtonFace`) — 3D control face and dialog surface.
 * @property buttonShadow `COLOR_BTNSHADOW` / `COLOR_3DSHADOW` (`16`, `ButtonShadow`) — 3D inner shadow edge.
 * @property grayText `COLOR_GRAYTEXT` (`17`, `GrayText`) — Disabled (grayed) text.
 * @property buttonText `COLOR_BTNTEXT` (`18`, `ButtonText`) — Text on push buttons and 3D control surfaces.
 * @property inactiveCaptionText `COLOR_INACTIVECAPTIONTEXT` (`19`, `InactiveTitleText`) — Inactive title bar caption text.
 * @property buttonHighlight `COLOR_BTNHIGHLIGHT` / `COLOR_3DHIGHLIGHT` (`20`, `ButtonHilight`) — Brightest 3D highlight edge.
 * @property buttonDarkShadow `COLOR_3DDKSHADOW` (`21`, `ButtonDkShadow`) — Darkest 3D bevel shadow edge.
 * @property buttonLight `COLOR_3DLIGHT` (`22`, `ButtonLight`) — Secondary 3D bevel light edge.
 * @property infoText `COLOR_INFOTEXT` (`23`, `InfoText`) — Tooltip and contextual help text.
 * @property infoBackground `COLOR_INFOBK` (`24`, `InfoWindow`) — Tooltip and contextual help background.
 * @property hotLight `COLOR_HOTLIGHT` (`26`, `HotTrackingColor`) — Hyperlink or hot-tracked item color (Windows 98+).
 * @property gradientActiveCaption `COLOR_GRADIENTACTIVECAPTION` (`27`, `GradientActiveTitle`) — Right-side active title bar gradient stop (Windows 98+). Defaults to [activeCaption] for a solid title bar.
 * @property gradientInactiveCaption `COLOR_GRADIENTINACTIVECAPTION` (`28`, `GradientInactiveTitle`) — Right-side inactive title bar gradient stop (Windows 98+). Defaults to [inactiveCaption] for a solid title bar.
 */
@Stable
class ColorScheme(
    scrollbar: Color = Color(0xFFC0C0C0),
    desktop: Color = Color(0xFF008080),
    activeCaption: Color = Color(0xFF000080),
    inactiveCaption: Color = Color(0xFF808080),
    menu: Color = Color(0xFFC0C0C0),
    window: Color = Color(0xFFFFFFFF),
    windowFrame: Color = Color(0xFF000000),
    menuText: Color = Color(0xFF000000),
    windowText: Color = Color(0xFF000000),
    captionText: Color = Color(0xFFFFFFFF),
    activeBorder: Color = Color(0xFFC0C0C0),
    inactiveBorder: Color = Color(0xFFC0C0C0),
    appWorkspace: Color = Color(0xFF808080),
    highlight: Color = Color(0xFF000080),
    highlightText: Color = Color(0xFFFFFFFF),
    buttonFace: Color = Color(0xFFC0C0C0),
    buttonShadow: Color = Color(0xFF808080),
    grayText: Color = Color(0xFF808080),
    buttonText: Color = Color(0xFF000000),
    inactiveCaptionText: Color = Color(0xFFC0C0C0),
    buttonHighlight: Color = Color(0xFFFFFFFF),
    buttonDarkShadow: Color = Color(0xFF000000),
    buttonLight: Color = Color(0xFFDFDFDF),
    infoText: Color = Color(0xFF000000),
    infoBackground: Color = Color(0xFFFFFFE1),
    hotLight: Color = Color(0xFF0000FF),
    gradientActiveCaption: Color = activeCaption,
    gradientInactiveCaption: Color = inactiveCaption,
) {
    var scrollbar by mutableStateOf(scrollbar, structuralEqualityPolicy())
        internal set
    var desktop by mutableStateOf(desktop, structuralEqualityPolicy())
        internal set
    var activeCaption by mutableStateOf(activeCaption, structuralEqualityPolicy())
        internal set
    var inactiveCaption by mutableStateOf(inactiveCaption, structuralEqualityPolicy())
        internal set
    var menu by mutableStateOf(menu, structuralEqualityPolicy())
        internal set
    var window by mutableStateOf(window, structuralEqualityPolicy())
        internal set
    var windowFrame by mutableStateOf(windowFrame, structuralEqualityPolicy())
        internal set
    var menuText by mutableStateOf(menuText, structuralEqualityPolicy())
        internal set
    var windowText by mutableStateOf(windowText, structuralEqualityPolicy())
        internal set
    var captionText by mutableStateOf(captionText, structuralEqualityPolicy())
        internal set
    var activeBorder by mutableStateOf(activeBorder, structuralEqualityPolicy())
        internal set
    var inactiveBorder by mutableStateOf(inactiveBorder, structuralEqualityPolicy())
        internal set
    var appWorkspace by mutableStateOf(appWorkspace, structuralEqualityPolicy())
        internal set
    var highlight by mutableStateOf(highlight, structuralEqualityPolicy())
        internal set
    var highlightText by mutableStateOf(highlightText, structuralEqualityPolicy())
        internal set
    var buttonFace by mutableStateOf(buttonFace, structuralEqualityPolicy())
        internal set
    var buttonShadow by mutableStateOf(buttonShadow, structuralEqualityPolicy())
        internal set
    var grayText by mutableStateOf(grayText, structuralEqualityPolicy())
        internal set
    var buttonText by mutableStateOf(buttonText, structuralEqualityPolicy())
        internal set
    var inactiveCaptionText by mutableStateOf(inactiveCaptionText, structuralEqualityPolicy())
        internal set
    var buttonHighlight by mutableStateOf(buttonHighlight, structuralEqualityPolicy())
        internal set
    var buttonDarkShadow by mutableStateOf(buttonDarkShadow, structuralEqualityPolicy())
        internal set
    var buttonLight by mutableStateOf(buttonLight, structuralEqualityPolicy())
        internal set
    var infoText by mutableStateOf(infoText, structuralEqualityPolicy())
        internal set
    var infoBackground by mutableStateOf(infoBackground, structuralEqualityPolicy())
        internal set
    var hotLight by mutableStateOf(hotLight, structuralEqualityPolicy())
        internal set
    var gradientActiveCaption by mutableStateOf(gradientActiveCaption, structuralEqualityPolicy())
        internal set
    var gradientInactiveCaption by mutableStateOf(gradientInactiveCaption, structuralEqualityPolicy())
        internal set

    @Deprecated(
        message = "Renamed to highlight to match Win32 COLOR_HIGHLIGHT.",
        replaceWith = ReplaceWith("highlight"),
    )
    val selection: Color
        get() = highlight

    fun copy(
        scrollbar: Color = this.scrollbar,
        desktop: Color = this.desktop,
        activeCaption: Color = this.activeCaption,
        inactiveCaption: Color = this.inactiveCaption,
        menu: Color = this.menu,
        window: Color = this.window,
        windowFrame: Color = this.windowFrame,
        menuText: Color = this.menuText,
        windowText: Color = this.windowText,
        captionText: Color = this.captionText,
        activeBorder: Color = this.activeBorder,
        inactiveBorder: Color = this.inactiveBorder,
        appWorkspace: Color = this.appWorkspace,
        highlight: Color = this.highlight,
        highlightText: Color = this.highlightText,
        buttonFace: Color = this.buttonFace,
        buttonShadow: Color = this.buttonShadow,
        grayText: Color = this.grayText,
        buttonText: Color = this.buttonText,
        inactiveCaptionText: Color = this.inactiveCaptionText,
        buttonHighlight: Color = this.buttonHighlight,
        buttonDarkShadow: Color = this.buttonDarkShadow,
        buttonLight: Color = this.buttonLight,
        infoText: Color = this.infoText,
        infoBackground: Color = this.infoBackground,
        hotLight: Color = this.hotLight,
        gradientActiveCaption: Color = this.gradientActiveCaption,
        gradientInactiveCaption: Color = this.gradientInactiveCaption,
    ) = ColorScheme(
        scrollbar = scrollbar,
        desktop = desktop,
        activeCaption = activeCaption,
        inactiveCaption = inactiveCaption,
        menu = menu,
        window = window,
        windowFrame = windowFrame,
        menuText = menuText,
        windowText = windowText,
        captionText = captionText,
        activeBorder = activeBorder,
        inactiveBorder = inactiveBorder,
        appWorkspace = appWorkspace,
        highlight = highlight,
        highlightText = highlightText,
        buttonFace = buttonFace,
        buttonShadow = buttonShadow,
        grayText = grayText,
        buttonText = buttonText,
        inactiveCaptionText = inactiveCaptionText,
        buttonHighlight = buttonHighlight,
        buttonDarkShadow = buttonDarkShadow,
        buttonLight = buttonLight,
        infoText = infoText,
        infoBackground = infoBackground,
        hotLight = hotLight,
        gradientActiveCaption = gradientActiveCaption,
        gradientInactiveCaption = gradientInactiveCaption,
    )
}

internal fun ColorScheme.updateColorSchemeFrom(other: ColorScheme) {
    scrollbar = other.scrollbar
    desktop = other.desktop
    activeCaption = other.activeCaption
    inactiveCaption = other.inactiveCaption
    menu = other.menu
    window = other.window
    windowFrame = other.windowFrame
    menuText = other.menuText
    windowText = other.windowText
    captionText = other.captionText
    activeBorder = other.activeBorder
    inactiveBorder = other.inactiveBorder
    appWorkspace = other.appWorkspace
    highlight = other.highlight
    highlightText = other.highlightText
    buttonFace = other.buttonFace
    buttonShadow = other.buttonShadow
    grayText = other.grayText
    buttonText = other.buttonText
    inactiveCaptionText = other.inactiveCaptionText
    buttonHighlight = other.buttonHighlight
    buttonDarkShadow = other.buttonDarkShadow
    buttonLight = other.buttonLight
    infoText = other.infoText
    infoBackground = other.infoBackground
    hotLight = other.hotLight
    gradientActiveCaption = other.gradientActiveCaption
    gradientInactiveCaption = other.gradientInactiveCaption
}

/**
 * Built-in Windows 95 / 98 Display Properties appearance color schemes.
 */
object Win9xColorSchemes {
    /**
     * Classic Windows 95 default / Windows 98 "Windows Standard" scheme with solid title bars.
     */
    fun windowsStandard(): ColorScheme = ColorScheme()

    /**
     * Out-of-the-box Windows 98 default scheme with horizontal gradient title bars
     * (`#000080` to `#1084D0` active, `#808080` to `#B5B5B5` inactive).
     */
    fun windows98(): ColorScheme = ColorScheme(
        gradientActiveCaption = Color(0xFF1084D0),
        gradientInactiveCaption = Color(0xFFB5B5B5),
    )

    /**
     * Windows 98 "Desert" appearance scheme.
     */
    fun desert(): ColorScheme = ColorScheme(
        scrollbar = Color(0xFFEAE6DD),
        desktop = Color(0xFFA28D68),
        activeCaption = Color(0xFF008080),
        inactiveCaption = Color(0xFFA28D68),
        menu = Color(0xFFD5CCBB),
        window = Color(0xFFFFFFFF),
        windowFrame = Color(0xFF000000),
        menuText = Color(0xFF000000),
        windowText = Color(0xFF000000),
        captionText = Color(0xFFFFFFFF),
        activeBorder = Color(0xFFD5CCBB),
        inactiveBorder = Color(0xFFD5CCBB),
        appWorkspace = Color(0xFFA28D68),
        highlight = Color(0xFF008080),
        highlightText = Color(0xFFFFFFFF),
        buttonFace = Color(0xFFD5CCBB),
        buttonShadow = Color(0xFFA28D68),
        grayText = Color(0xFFA28D68),
        buttonText = Color(0xFF000000),
        inactiveCaptionText = Color(0xFFFFFFFF),
        buttonHighlight = Color(0xFFEAE6DD),
        buttonDarkShadow = Color(0xFF000000),
        buttonLight = Color(0xFFD5CCBB),
        infoText = Color(0xFF000000),
        infoBackground = Color(0xFFFFFFFF),
        hotLight = Color(0xFF0000FF),
        gradientActiveCaption = Color(0xFF84BDAA),
        gradientInactiveCaption = Color(0xFFE8D080),
    )

    /**
     * Windows 98 "Rainy Day" appearance scheme.
     */
    fun rainyDay(): ColorScheme = ColorScheme(
        scrollbar = Color(0xFFC1CCD9),
        desktop = Color(0xFF000000),
        activeCaption = Color(0xFF4F657D),
        inactiveCaption = Color(0xFF808080),
        menu = Color(0xFF8399B1),
        window = Color(0xFFFFFFFF),
        windowFrame = Color(0xFF000000),
        menuText = Color(0xFF000000),
        windowText = Color(0xFF000000),
        captionText = Color(0xFFFFFFFF),
        activeBorder = Color(0xFF8399B1),
        inactiveBorder = Color(0xFF8399B1),
        appWorkspace = Color(0xFF808080),
        highlight = Color(0xFF4F657D),
        highlightText = Color(0xFFFFFFFF),
        buttonFace = Color(0xFF8399B1),
        buttonShadow = Color(0xFF4F657D),
        grayText = Color(0xFF4F657D),
        buttonText = Color(0xFF000000),
        inactiveCaptionText = Color(0xFFC1CCD9),
        buttonHighlight = Color(0xFFC1CCD9),
        buttonDarkShadow = Color(0xFF000000),
        buttonLight = Color(0xFF8399B1),
        infoText = Color(0xFF000000),
        infoBackground = Color(0xFFFFFFFF),
        hotLight = Color(0xFF0000FF),
        gradientActiveCaption = Color(0xFF80B4D0),
        gradientInactiveCaption = Color(0xFFB0BCD0),
    )

    /**
     * Windows 98 "High Contrast Black" accessibility scheme.
     */
    fun highContrastBlack(): ColorScheme = ColorScheme(
        scrollbar = Color(0xFF000000),
        desktop = Color(0xFF000000),
        activeCaption = Color(0xFF800080),
        inactiveCaption = Color(0xFF008000),
        menu = Color(0xFF000000),
        window = Color(0xFF000000),
        windowFrame = Color(0xFFFFFFFF),
        menuText = Color(0xFFFFFFFF),
        windowText = Color(0xFFFFFFFF),
        captionText = Color(0xFFFFFFFF),
        activeBorder = Color(0xFFFFFF00),
        inactiveBorder = Color(0xFF008000),
        appWorkspace = Color(0xFF000000),
        highlight = Color(0xFF800080),
        highlightText = Color(0xFFFFFFFF),
        buttonFace = Color(0xFF000000),
        buttonShadow = Color(0xFF808080),
        grayText = Color(0xFF00FF00),
        buttonText = Color(0xFFFFFFFF),
        inactiveCaptionText = Color(0xFFFFFFFF),
        buttonHighlight = Color(0xFFC0C0C0),
        buttonDarkShadow = Color(0xFFFFFFFF),
        buttonLight = Color(0xFFFFFFFF),
        infoText = Color(0xFFFFFFFF),
        infoBackground = Color(0xFF000000),
        hotLight = Color(0xFF00FFFF),
        gradientActiveCaption = Color(0xFF800080),
        gradientInactiveCaption = Color(0xFF008000),
    )

    /**
     * Windows 98 "High Contrast White" accessibility scheme.
     */
    fun highContrastWhite(): ColorScheme = ColorScheme(
        scrollbar = Color(0xFFFFFFFF),
        desktop = Color(0xFFFFFFFF),
        activeCaption = Color(0xFF000000),
        inactiveCaption = Color(0xFFFFFFFF),
        menu = Color(0xFFFFFFFF),
        window = Color(0xFFFFFFFF),
        windowFrame = Color(0xFF000000),
        menuText = Color(0xFF000000),
        windowText = Color(0xFF000000),
        captionText = Color(0xFFFFFFFF),
        activeBorder = Color(0xFF808080),
        inactiveBorder = Color(0xFFC0C0C0),
        appWorkspace = Color(0xFF808080),
        highlight = Color(0xFF000000),
        highlightText = Color(0xFFFFFFFF),
        buttonFace = Color(0xFFFFFFFF),
        buttonShadow = Color(0xFF808080),
        grayText = Color(0xFF00FF00),
        buttonText = Color(0xFF000000),
        inactiveCaptionText = Color(0xFF000000),
        buttonHighlight = Color(0xFFC0C0C0),
        buttonDarkShadow = Color(0xFF000000),
        buttonLight = Color(0xFFC0C0C0),
        infoText = Color(0xFF000000),
        infoBackground = Color(0xFFFFFFFF),
        hotLight = Color(0xFF0000FF),
        gradientActiveCaption = Color(0xFF000000),
        gradientInactiveCaption = Color(0xFFFFFFFF),
    )

    /**
     * Windows 98 "High Contrast #1" (yellow window text on black) accessibility scheme.
     */
    fun highContrast1(): ColorScheme = ColorScheme(
        scrollbar = Color(0xFF000000),
        desktop = Color(0xFF000000),
        activeCaption = Color(0xFF0000FF),
        inactiveCaption = Color(0xFF00FFFF),
        menu = Color(0xFF000000),
        window = Color(0xFF000000),
        windowFrame = Color(0xFFFFFFFF),
        menuText = Color(0xFFFFFFFF),
        windowText = Color(0xFFFFFF00),
        captionText = Color(0xFFFFFFFF),
        activeBorder = Color(0xFF0000FF),
        inactiveBorder = Color(0xFF00FFFF),
        appWorkspace = Color(0xFF000000),
        highlight = Color(0xFF008000),
        highlightText = Color(0xFFFFFFFF),
        buttonFace = Color(0xFF000000),
        buttonShadow = Color(0xFF808080),
        grayText = Color(0xFF00FF00),
        buttonText = Color(0xFFFFFFFF),
        inactiveCaptionText = Color(0xFF000000),
        buttonHighlight = Color(0xFFC0C0C0),
        buttonDarkShadow = Color(0xFFFFFFFF),
        buttonLight = Color(0xFFFFFFFF),
        infoText = Color(0xFFFFFF00),
        infoBackground = Color(0xFF000000),
        hotLight = Color(0xFF00FFFF),
        gradientActiveCaption = Color(0xFF0000FF),
        gradientInactiveCaption = Color(0xFF00FFFF),
    )
}

@Stable
class Typography(
    default: TextStyle = TextStyle(),
    disabled: TextStyle = TextStyle(),
    caption: TextStyle = TextStyle(),
    focused: TextStyle = TextStyle(),
) {
    var default by mutableStateOf(default, structuralEqualityPolicy())
    var disabled by mutableStateOf(disabled, structuralEqualityPolicy())
    var caption by mutableStateOf(caption, structuralEqualityPolicy())
    var focused by mutableStateOf(focused, structuralEqualityPolicy())

    fun copy(
        default: TextStyle = this.default,
        disabled: TextStyle = this.disabled,
        caption: TextStyle = this.caption,
        focused: TextStyle = this.focused,
    ) = Typography(default, disabled, caption, focused)
}

internal fun Typography.updateTextStyleFrom(other: Typography) {
    default = other.default
    disabled = other.disabled
    caption = other.caption
    focused = other.focused
}

@Composable
fun Win9xTheme(
    colorScheme: ColorScheme = ColorScheme(),
    typography: Typography = defaultTypography(colorScheme),
    pointerScheme: PointerScheme = Win9xPointerSchemes.windowsStandard(),
    content: @Composable () -> Unit
) {
    val rememberedColorScheme = remember {
        // Explicitly creating a new object here so we don't mutate the initial [colorScheme]
        // provided, and overwrite the values set in it.
        colorScheme.copy()
    }.apply { updateColorSchemeFrom(colorScheme) }

    val rememberedTypography = remember {
        // Explicitly creating a new object here so we don't mutate the initial [typography]
        // provided, and overwrite the values set in it.
        typography.copy()
    }.apply { updateTextStyleFrom(typography) }

    val rememberedPointerScheme = remember {
        pointerScheme.copy()
    }.apply { updatePointerSchemeFrom(pointerScheme) }

    CompositionLocalProvider(
        LocalColorScheme provides rememberedColorScheme,
        LocalTypography provides rememberedTypography,
        LocalPointerScheme provides rememberedPointerScheme,
        LocalIndication provides FocusDashIndication(Dp.Unspecified),
        content = content
    )
}

@Composable
internal fun defaultTypography(colorScheme: ColorScheme): Typography {
    val default = TypographyTokens.defaultTextStyle(colorScheme)
    val disabled = TypographyTokens.disabledTextStyle(colorScheme)
    val caption = TypographyTokens.captionTextStyle(colorScheme)
    val focused = TypographyTokens.focusedTextStyle(colorScheme)
    return Typography(default, disabled, caption, focused)
}

internal val LocalColorScheme = staticCompositionLocalOf { ColorScheme() }
internal val LocalTypography = staticCompositionLocalOf { Typography() }
internal val LocalPointerScheme = staticCompositionLocalOf { Win9xPointerSchemes.windowsStandard() }

/**
 * Optional surface-specific override for default enabled, unselected text color (for example,
 * [ColorScheme.windowText] inside `COLOR_WINDOW` controls and [ColorScheme.menuText] inside
 * `COLOR_MENU` controls). When [Color.Unspecified], [Typography.default] is used as-is.
 */
internal val LocalDefaultTextColor = compositionLocalOf { Color.Unspecified }

/**
 * Indicates whether the enclosing control is enabled. Descendant [nl.ncaj.theme.win9x.controls.Text]
 * composables and interactive controls read this by default so disabled containers (such as a
 * disabled [nl.ncaj.theme.win9x.controls.Grouping]) automatically disable and apply the engraved
 * unavailable appearance to their descendants without callers repeating `enabled = false`.
 */
val LocalContentEnabled = compositionLocalOf { true }

/**
 * Classic Windows 9x system sound cues that a host application may optionally play via
 * [LocalWin9xSoundPlayer] (for example, `Toolkit.getDefaultToolkit().beep()` or WAV playback).
 */
enum class Win9xSoundEvent {
    /** Generic system beep (e.g., invalid input or reaching a text box `maxLength`). */
    DefaultBeep,

    /** Information message box (`MB_ICONINFORMATION`). */
    Information,

    /** Exclamation / warning message box (`MB_ICONWARNING`). */
    Warning,

    /** Critical stop / error message box (`MB_ICONERROR`). */
    Critical,

    /** Blocked click outside an active modal dialog window. */
    ModalBlocked,
}

/**
 * Optional callback for Windows 9x system sound cues. Defaults to a no-op so silent apps and
 * tests do not emit audio unless explicitly wired by the host.
 */
val LocalWin9xSoundPlayer = staticCompositionLocalOf<(Win9xSoundEvent) -> Unit> { {} }

object Win9xTheme {
    val colorScheme: ColorScheme
        @Composable
        @ReadOnlyComposable
        get() = LocalColorScheme.current

    val typography: Typography
        @Composable
        get() = LocalTypography.current

    val pointerScheme: PointerScheme
        @Composable
        @ReadOnlyComposable
        get() = LocalPointerScheme.current

    val singleBorderWidthDp: Dp = 1.dp

    val singleBorderWidthPx: Float
        @Composable
        @ReadOnlyComposable
        get() = with(LocalDensity.current) { singleBorderWidthDp.toPx() }

    val borderWidthDp: Dp = 2.dp

    val borderWidthPx: Float
        @Composable
        @ReadOnlyComposable
        get() = with(LocalDensity.current) { borderWidthDp.toPx() }
}
