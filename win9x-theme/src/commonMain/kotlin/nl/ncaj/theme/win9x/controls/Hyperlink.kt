package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import nl.ncaj.theme.win9x.ColorScheme
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.RegisterMnemonic
import nl.ncaj.theme.win9x.Win9xMetrics
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.focusDashIndication
import nl.ncaj.theme.win9x.win9xClickable
import nl.ncaj.theme.win9x.win9xPointerHoverIcon

/** Controls when [Hyperlink] displays an underline decoration. */
enum class HyperlinkUnderline {
    /** Classic web/Win98 hyperlink style: always underlined when enabled. */
    Always,

    /** Windows 98 hot-tracked style: underlined only while hovered or pressed. */
    OnHover,

    /** Never underlined; relies on color and hand cursor to indicate interactivity. */
    Never,
}

internal data class HyperlinkVisualState(
    val textColor: Color,
    val underlined: Boolean,
    val useHandCursor: Boolean,
)

internal fun resolveHyperlinkVisualState(
    enabled: Boolean,
    visited: Boolean,
    isHovered: Boolean,
    isPressed: Boolean,
    underline: HyperlinkUnderline,
    colorScheme: ColorScheme,
    visitedColor: Color = DefaultVisitedLinkColor,
    pressedColor: Color = DefaultPressedLinkColor,
): HyperlinkVisualState {
    if (!enabled) {
        return HyperlinkVisualState(
            textColor = colorScheme.grayText,
            underlined = underline == HyperlinkUnderline.Always,
            useHandCursor = false,
        )
    }
    val textColor = when {
        isPressed -> pressedColor
        visited -> visitedColor
        else -> colorScheme.hotLight
    }
    val underlined = when (underline) {
        HyperlinkUnderline.Always -> true
        HyperlinkUnderline.OnHover -> isHovered || isPressed
        HyperlinkUnderline.Never -> false
    }
    return HyperlinkVisualState(
        textColor = textColor,
        underlined = underlined,
        useHandCursor = true,
    )
}

private val DefaultVisitedLinkColor = Color(0xFF800080)
private val DefaultPressedLinkColor = Color(0xFFFF0000)

/**
 * Windows 98 hot-tracked hyperlink control (`SysLink` / IE4-style link) styled with
 * [ColorScheme.hotLight], hand pointer (`IDC_HAND`), keyboard focus dash rectangle,
 * optional visited state, and `Enter`/`Space` activation.
 */
@Composable
fun Hyperlink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    visited: Boolean = false,
    underline: HyperlinkUnderline = HyperlinkUnderline.Always,
    mnemonic: Char? = null,
    style: TextStyle = Win9xTheme.typography.default,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    visitedColor: Color = DefaultVisitedLinkColor,
    pressedColor: Color = DefaultPressedLinkColor,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val effectiveEnabled = enabled && LocalContentEnabled.current
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val focusRequester = remember { FocusRequester() }
    val colorScheme = Win9xTheme.colorScheme
    val visual = resolveHyperlinkVisualState(
        enabled = effectiveEnabled,
        visited = visited,
        isHovered = isHovered,
        isPressed = isPressed,
        underline = underline,
        colorScheme = colorScheme,
        visitedColor = visitedColor,
        pressedColor = pressedColor,
    )

    RegisterMnemonic(mnemonic = mnemonic, enabled = effectiveEnabled) {
        focusRequester.requestFocus()
        onClick()
    }

    val linkTextStyle = style.copy(
        color = visual.textColor,
        textDecoration = if (visual.underlined) TextDecoration.Underline else TextDecoration.None,
    )

    Box(
        modifier = modifier
            .then(
                if (visual.useHandCursor) {
                    Modifier.win9xPointerHoverIcon(Win9xTheme.pointerScheme.hand)
                } else {
                    Modifier
                },
            )
            .win9xClickable(
                interactionSource = interactionSource,
                enabled = effectiveEnabled,
                indication = null,
                role = Role.Button,
                focusRequester = focusRequester,
                activateOnEnter = true,
                onClick = onClick,
            )
            .focusDashIndication(interactionSource)
            .padding(Win9xMetrics.focusLabelClearance),
    ) {
        Text(
            text = text,
            enabled = effectiveEnabled,
            mnemonic = mnemonic,
            style = linkTextStyle,
            maxLines = maxLines,
            overflow = overflow,
        )
    }
}
