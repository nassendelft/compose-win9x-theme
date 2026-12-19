package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.ncaj.theme.win9x.ColorScheme
import nl.ncaj.theme.win9x.Win9xTheme

/**
 * Shell era styling for Windows 9x [Taskbar] and [StartMenuBanner] chrome.
 */
enum class Win9xShellStyle(
    val defaultBannerVersion: String,
) {
    /**
     * Classic Windows 95 shell: solid [ColorScheme.inactiveCaption] Start Menu sidebar banner
     * with bold `"Windows"` in [ColorScheme.inactiveCaptionText] and `"95"` in
     * [ColorScheme.captionText].
     */
    Windows95(defaultBannerVersion = "95"),

    /**
     * Windows 98 shell: vertical gradient Start Menu sidebar banner from
     * [ColorScheme.gradientActiveCaption] to [ColorScheme.activeCaption] with `"Windows 98"`
     * in [ColorScheme.captionText].
     */
    Windows98(defaultBannerVersion = "98"),
}

internal fun resolveDefaultWin9xShellStyle(colorScheme: ColorScheme): Win9xShellStyle =
    if (colorScheme.gradientActiveCaption != colorScheme.activeCaption) {
        Win9xShellStyle.Windows98
    } else {
        Win9xShellStyle.Windows95
    }

/**
 * Resolves the default [Win9xShellStyle] for the current [Win9xTheme.colorScheme]:
 * [Win9xShellStyle.Windows98] when the active scheme uses gradient title bars (such as
 * `Win9xColorSchemes.windows98()`), and [Win9xShellStyle.Windows95] for solid-caption schemes
 * (such as `Win9xColorSchemes.windowsStandard()`).
 */
@Composable
@ReadOnlyComposable
fun defaultWin9xShellStyle(): Win9xShellStyle =
    resolveDefaultWin9xShellStyle(Win9xTheme.colorScheme)

internal fun isStartMenuShortcutKeyEvent(event: KeyEvent): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    if (event.isAltPressed || event.isShiftPressed || event.isMetaPressed) return false
    return event.isCtrlPressed && event.key == Key.Escape
}

/**
 * Intercepts the classic Windows 9x `Ctrl+Esc` Start Menu keyboard shortcut and invokes
 * [onToggleStartMenu].
 */
fun Modifier.win9xStartMenuShortcut(
    enabled: Boolean = true,
    onToggleStartMenu: () -> Unit,
): Modifier = composed {
    val currentOnToggle by rememberUpdatedState(onToggleStartMenu)
    onPreviewKeyEvent { event ->
        if (enabled && isStartMenuShortcutKeyEvent(event)) {
            currentOnToggle()
            true
        } else {
            false
        }
    }
}

/**
 * Classic Windows 95 / 98 vertical sidebar banner rendered along the leading edge of a
 * [StartMenuPopup].
 *
 * Displays [title] in bold followed by [version] in regular weight reading bottom-to-top.
 * Defaults automatically to [Win9xShellStyle.Windows95] (solid gray `"Windows 95"`) or
 * [Win9xShellStyle.Windows98] (vertical caption gradient `"Windows 98"`) based on [style].
 */
@Composable
fun StartMenuBanner(
    modifier: Modifier = Modifier,
    style: Win9xShellStyle = defaultWin9xShellStyle(),
    title: String = "Windows",
    version: String = style.defaultBannerVersion,
    width: Dp = 21.dp,
    minHeight: Dp = 110.dp,
    backgroundBrush: Brush? = null,
    titleColor: Color = Color.Unspecified,
    versionColor: Color = Color.Unspecified,
) {
    val colorScheme = Win9xTheme.colorScheme
    val typography = Win9xTheme.typography
    val textMeasurer = rememberTextMeasurer()

    val resolvedTitleColor = if (titleColor != Color.Unspecified) {
        titleColor
    } else {
        when (style) {
            Win9xShellStyle.Windows95 -> colorScheme.inactiveCaptionText
            Win9xShellStyle.Windows98 -> colorScheme.captionText
        }
    }
    val resolvedVersionColor = if (versionColor != Color.Unspecified) {
        versionColor
    } else {
        colorScheme.captionText
    }

    val bannerLabel = remember(title, version) {
        buildString {
            append(title)
            if (version.isNotEmpty()) {
                if (isNotEmpty()) append(' ')
                append(version)
            }
        }
    }
    val annotatedBanner = remember(title, version, resolvedTitleColor, resolvedVersionColor, typography) {
        buildAnnotatedString {
            withStyle(
                SpanStyle(
                    color = resolvedTitleColor,
                    fontFamily = typography.default.fontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                ),
            ) {
                append(title)
            }
            if (version.isNotEmpty()) {
                withStyle(
                    SpanStyle(
                        color = resolvedVersionColor,
                        fontFamily = typography.default.fontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                ) {
                    if (title.isNotEmpty()) append(' ')
                    append(version)
                }
            }
        }
    }
    val resolvedBrush = backgroundBrush ?: remember(
        style,
        colorScheme.activeCaption,
        colorScheme.gradientActiveCaption,
        colorScheme.inactiveCaption,
    ) {
        when (style) {
            Win9xShellStyle.Windows95 -> SolidColor(colorScheme.inactiveCaption)
            Win9xShellStyle.Windows98 -> {
                val topStop = if (colorScheme.gradientActiveCaption != colorScheme.activeCaption) {
                    colorScheme.gradientActiveCaption
                } else {
                    Color(0xFF1084D0)
                }
                Brush.verticalGradient(
                    colors = listOf(
                        topStop,
                        colorScheme.activeCaption,
                    ),
                )
            }
        }
    }

    Canvas(
        modifier = modifier
            .width(width)
            .fillMaxHeight()
            .defaultMinSize(minHeight = minHeight)
            .semantics { contentDescription = bannerLabel },
    ) {
        drawRect(brush = resolvedBrush)
        val layoutResult = textMeasurer.measure(
            text = annotatedBanner,
            maxLines = 1,
        )
        val bottomPaddingPx = 6.dp.toPx()
        val left = ((size.width - layoutResult.size.height) / 2f).coerceAtLeast(0f)
        val top = (size.height - bottomPaddingPx).coerceAtLeast(0f)
        clipRect {
            translate(left = left, top = top) {
                rotate(degrees = -90f, pivot = Offset.Zero) {
                    drawText(textLayoutResult = layoutResult)
                }
            }
        }
    }
}

/**
 * Windows 9x Start Menu popup built on top of [PopupMenu] and [Menu], featuring an optional
 * vertical [banner] (defaulting to [StartMenuBanner] for [shellStyle]) and upward anchoring above
 * the Start button.
 */
@Composable
fun StartMenuPopup(
    onDismissRequested: () -> Unit,
    offset: IntOffset = IntOffset.Zero,
    menuState: MenuState = remember { MenuState() },
    shellStyle: Win9xShellStyle = defaultWin9xShellStyle(),
    banner: (@Composable () -> Unit)? = { StartMenuBanner(style = shellStyle) },
    anchorAbove: Boolean = true,
    content: @Composable MenuScope.(MenuState) -> Unit,
) {
    PopupMenu(
        offset = offset,
        onDismissRequested = onDismissRequested,
        menuState = menuState,
        anchorAbove = anchorAbove,
        leadingBanner = banner,
        menu = content,
    )
}

/**
 * Top-level Start Menu command item reusing [MenuItemLabel] with classic Windows 9x Start Menu
 * icon sizing and vertical padding.
 */
@Composable
fun StartMenuItem(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    enabled: Boolean = true,
    mnemonic: Char? = null,
    smallIcon: Boolean = false,
    icon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    MenuItemLabel(
        label = label,
        selected = selected,
        modifier = modifier,
        interactionSource = interactionSource,
        enabled = enabled,
        mnemonic = mnemonic,
        leadingIcon = icon,
        leadingIconSize = if (smallIcon) 16.dp else 24.dp,
        verticalPadding = if (smallIcon) 3.dp else 6.dp,
        onClick = onClick,
    )
}

/**
 * Top-level Start Menu cascading folder item reusing [MenuItemCascade] with classic Windows 9x
 * Start Menu icon sizing and vertical padding.
 */
@Composable
fun StartMenuCascadeItem(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    enabled: Boolean = true,
    mnemonic: Char? = null,
    smallIcon: Boolean = false,
    icon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit = {},
) {
    MenuItemCascade(
        label = label,
        selected = selected,
        modifier = modifier,
        interactionSource = interactionSource,
        enabled = enabled,
        mnemonic = mnemonic,
        leadingIcon = icon,
        leadingIconSize = if (smallIcon) 16.dp else 24.dp,
        verticalPadding = if (smallIcon) 3.dp else 6.dp,
        onClick = onClick,
    )
}
