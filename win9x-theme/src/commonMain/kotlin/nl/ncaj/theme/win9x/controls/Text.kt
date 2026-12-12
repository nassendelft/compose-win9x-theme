package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import nl.ncaj.theme.win9x.ColorScheme
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.LocalDefaultTextColor
import nl.ncaj.theme.win9x.Typography
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.formatMnemonicText
import nl.ncaj.theme.win9x.win9x_theme.generated.resources.Res
import nl.ncaj.theme.win9x.win9x_theme.generated.resources.ms_sans_serif_bold
import nl.ncaj.theme.win9x.win9x_theme.generated.resources.ms_sans_serif_regular
import org.jetbrains.compose.resources.Font

internal object TypographyTokens {
    private val msSansSerifFamily: FontFamily
        @Composable
        get() = FontFamily(
            Font(
                resource = Res.font.ms_sans_serif_regular,
                weight = FontWeight.Normal,
                style = FontStyle.Normal,
            ),
            Font(
                resource = Res.font.ms_sans_serif_bold,
                weight = FontWeight.Bold,
                style = FontStyle.Normal,
            ),
        )

    @Composable
    fun defaultTextStyle(colorScheme: ColorScheme) = TextStyle(
        color = colorScheme.buttonText,
        fontFamily = msSansSerifFamily,
        fontSize = 11.sp,
    )

    @Composable
    fun disabledTextStyle(colorScheme: ColorScheme) = defaultTextStyle(colorScheme).copy(
        color = colorScheme.grayText,
        shadow = Shadow(color = colorScheme.buttonHighlight, offset = Offset(1f, 1f)),
    )

    @Composable
    fun captionTextStyle(colorScheme: ColorScheme) = defaultTextStyle(colorScheme).copy(
        color = colorScheme.captionText,
        fontWeight = FontWeight.Bold,
    )

    @Composable
    fun focusedTextStyle(colorScheme: ColorScheme) = defaultTextStyle(colorScheme).copy(
        color = colorScheme.highlightText,
    )
}

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = LocalContentEnabled.current,
    selected: Boolean = false,
    mnemonic: Char? = null,
    style: TextStyle = TextDefaults.style(enabled = enabled, selected = selected),
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    color: ColorProducer? = null,
) {
    if (mnemonic != null) {
        BasicText(
            text = formatMnemonicText(text, mnemonic),
            modifier = modifier,
            style = style,
            onTextLayout = onTextLayout,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            minLines = minLines,
            color = color,
        )
    } else {
        BasicText(
            text = text,
            modifier = modifier,
            style = style,
            onTextLayout = onTextLayout,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            minLines = minLines,
            color = color,
        )
    }
}

@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    enabled: Boolean = LocalContentEnabled.current,
    selected: Boolean = false,
    style: TextStyle = TextDefaults.style(enabled = enabled, selected = selected),
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    color: ColorProducer? = null,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style,
        onTextLayout = onTextLayout,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        color = color,
    )
}

internal fun resolveTextStyle(
    typography: Typography,
    enabled: Boolean,
    selected: Boolean,
    defaultTextColor: Color = Color.Unspecified,
): TextStyle = when {
    !enabled && selected -> typography.disabled.copy(shadow = null)
    !enabled -> typography.disabled
    selected -> typography.focused
    defaultTextColor != Color.Unspecified -> typography.default.copy(color = defaultTextColor)
    else -> typography.default
}

object TextDefaults {
    @Composable
    fun style(
        enabled: Boolean = LocalContentEnabled.current,
        selected: Boolean = false,
    ): TextStyle = resolveTextStyle(
        typography = Win9xTheme.typography,
        enabled = enabled,
        selected = selected,
        defaultTextColor = LocalDefaultTextColor.current,
    )
}
