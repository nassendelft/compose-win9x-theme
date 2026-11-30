package nl.ncaj.theme.win9x

import androidx.compose.foundation.LocalIndication
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.controls.TypographyTokens

@Stable
class ColorScheme(
    windowFrame: Color = Color(0xFF000000),
    buttonFace: Color = Color(0xFFC0C0C0),
    buttonHighlight: Color = Color(0xFFFFFFFF),
    buttonShadow: Color = Color(0xFF808080),
    selection: Color = Color(0xFF000080),
    activeCaption: Color = Color(0xFF000080),
    captionText: Color = Color(0xFFFFFFFF),
    buttonLight: Color = Color(0xFFDFDFDF),
    window: Color = Color(0xFFFFFFFF),
    windowText: Color = Color(0xFF000000),
    buttonText: Color = Color(0xFF000000),
    grayText: Color = Color(0xFF808080),
    highlightText: Color = Color(0xFFFFFFFF),
    inactiveCaption: Color = Color(0xFF808080),
    inactiveCaptionText: Color = Color(0xFFC0C0C0),
    infoBackground: Color = Color(0xFFFFFFE1),
    infoText: Color = Color(0xFF000000),
) {
    var windowFrame by mutableStateOf(windowFrame, structuralEqualityPolicy())
        internal set
    var buttonFace by mutableStateOf(buttonFace, structuralEqualityPolicy())
        internal set
    var buttonHighlight by mutableStateOf(buttonHighlight, structuralEqualityPolicy())
        internal set
    var buttonShadow by mutableStateOf(buttonShadow, structuralEqualityPolicy())
        internal set
    var selection by mutableStateOf(selection, structuralEqualityPolicy())
        internal set
    var activeCaption by mutableStateOf(activeCaption, structuralEqualityPolicy())
        internal set
    var captionText by mutableStateOf(captionText, structuralEqualityPolicy())
        internal set
    var buttonLight by mutableStateOf(buttonLight, structuralEqualityPolicy())
        internal set
    var window by mutableStateOf(window, structuralEqualityPolicy())
        internal set
    var windowText by mutableStateOf(windowText, structuralEqualityPolicy())
        internal set
    var buttonText by mutableStateOf(buttonText, structuralEqualityPolicy())
        internal set
    var grayText by mutableStateOf(grayText, structuralEqualityPolicy())
        internal set
    var highlightText by mutableStateOf(highlightText, structuralEqualityPolicy())
        internal set
    var inactiveCaption by mutableStateOf(inactiveCaption, structuralEqualityPolicy())
        internal set
    var inactiveCaptionText by mutableStateOf(inactiveCaptionText, structuralEqualityPolicy())
        internal set
    var infoBackground by mutableStateOf(infoBackground, structuralEqualityPolicy())
        internal set
    var infoText by mutableStateOf(infoText, structuralEqualityPolicy())
        internal set

    fun copy(
        windowFrame: Color = this.windowFrame,
        buttonFace: Color = this.buttonFace,
        buttonHighlight: Color = this.buttonHighlight,
        buttonShadow: Color = this.buttonShadow,
        selection: Color = this.selection,
        activeCaption: Color = this.activeCaption,
        captionText: Color = this.captionText,
        buttonLight: Color = this.buttonLight,
        window: Color = this.window,
        windowText: Color = this.windowText,
        buttonText: Color = this.buttonText,
        grayText: Color = this.grayText,
        highlightText: Color = this.highlightText,
        inactiveCaption: Color = this.inactiveCaption,
        inactiveCaptionText: Color = this.inactiveCaptionText,
        infoBackground: Color = this.infoBackground,
        infoText: Color = this.infoText,
    ) = ColorScheme(
        windowFrame = windowFrame,
        buttonFace = buttonFace,
        buttonHighlight = buttonHighlight,
        buttonShadow = buttonShadow,
        selection = selection,
        activeCaption = activeCaption,
        captionText = captionText,
        buttonLight = buttonLight,
        window = window,
        windowText = windowText,
        buttonText = buttonText,
        grayText = grayText,
        highlightText = highlightText,
        inactiveCaption = inactiveCaption,
        inactiveCaptionText = inactiveCaptionText,
        infoBackground = infoBackground,
        infoText = infoText,
    )
}

internal fun ColorScheme.updateColorSchemeFrom(other: ColorScheme) {
    windowFrame = other.windowFrame
    buttonFace = other.buttonFace
    buttonHighlight = other.buttonHighlight
    buttonShadow = other.buttonShadow
    selection = other.selection
    activeCaption = other.activeCaption
    captionText = other.captionText
    buttonLight = other.buttonLight
    window = other.window
    windowText = other.windowText
    buttonText = other.buttonText
    grayText = other.grayText
    highlightText = other.highlightText
    inactiveCaption = other.inactiveCaption
    inactiveCaptionText = other.inactiveCaptionText
    infoBackground = other.infoBackground
    infoText = other.infoText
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

    CompositionLocalProvider(
        LocalColorScheme provides rememberedColorScheme,
        LocalTypography provides rememberedTypography,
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

/**
 * Indicates whether the enclosing control is enabled. Descendant [nl.ncaj.theme.win9x.controls.Text]
 * composables read this by default so disabled containers automatically apply the engraved
 * unavailable appearance without callers repeating `enabled = false`.
 */
val LocalContentEnabled = compositionLocalOf { true }

object Win9xTheme {
    val colorScheme: ColorScheme
        @Composable
        @ReadOnlyComposable
        get() = LocalColorScheme.current

    val typography: Typography
        @Composable
        get() = LocalTypography.current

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
