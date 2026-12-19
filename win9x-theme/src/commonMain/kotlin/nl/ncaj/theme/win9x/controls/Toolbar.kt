package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.buttonNormalBorder
import nl.ncaj.theme.win9x.buttonPressedBorder
import nl.ncaj.theme.win9x.checkeredBackground
import nl.ncaj.theme.win9x.focusDashIndication
import nl.ncaj.theme.win9x.win9xBorder
import nl.ncaj.theme.win9x.win9xClickable

/** Standard Windows 9x toolbar button dimensions. */
enum class ToolbarButtonSize(
    val buttonWidth: Dp,
    val buttonHeight: Dp,
    val iconSize: Dp,
) {
    /** Standard 24x22 button with a 16x16 icon. */
    Small(buttonWidth = 24.dp, buttonHeight = 22.dp, iconSize = 16.dp),

    /** Large 32x30 button with a 24x24 icon. */
    Large(buttonWidth = 32.dp, buttonHeight = 30.dp, iconSize = 24.dp),
}

/** Visual button chrome style for a [Toolbar]. */
enum class ToolbarStyle {
    /** Classic Windows 95 always-raised 3D buttons. */
    Raised,

    /** Windows 98 / IE4 flat hot-tracked buttons (`TBSTYLE_FLAT`): flat at rest, 1px raised bevel on hover, 1px sunken bevel when pressed or toggled on. */
    Flat,
}

internal enum class ToolbarButtonBorderKind {
    None,
    Raised3D,
    Pressed3D,
    FlatHotRaised,
    FlatSunken,
}

internal fun resolveToolbarButtonBorderKind(
    style: ToolbarStyle,
    enabled: Boolean,
    isHovered: Boolean,
    isPressedOrChecked: Boolean,
): ToolbarButtonBorderKind = when (style) {
    ToolbarStyle.Raised -> if (isPressedOrChecked) {
        ToolbarButtonBorderKind.Pressed3D
    } else {
        ToolbarButtonBorderKind.Raised3D
    }

    ToolbarStyle.Flat -> when {
        isPressedOrChecked -> ToolbarButtonBorderKind.FlatSunken
        enabled && isHovered -> ToolbarButtonBorderKind.FlatHotRaised
        else -> ToolbarButtonBorderKind.None
    }
}

val LocalToolbarButtonSize = compositionLocalOf { ToolbarButtonSize.Small }

val LocalToolbarStyle = compositionLocalOf { ToolbarStyle.Raised }

internal val LocalToolbarOrientation = compositionLocalOf { Orientation.Horizontal }

internal val LocalToolbarHoverDescriptionHandler = compositionLocalOf<((String?) -> Unit)?> { null }

/**
 * Windows 9x toolbar container grouping [ToolbarButton], [ToolbarToggleButton],
 * [ToolbarExclusiveGroup], and [ToolbarDivider] controls with shared hover tooltip handoff,
 * optional status-bar hover description reporting, Windows 98 `TBSTYLE_FLAT` hot-tracking via
 * [style], and an optional Windows 98 Rebar double-line drag gripper via [showGripper].
 */
@Composable
fun Toolbar(
    modifier: Modifier = Modifier,
    buttonSize: ToolbarButtonSize = ToolbarButtonSize.Small,
    style: ToolbarStyle = ToolbarStyle.Raised,
    orientation: Orientation = Orientation.Horizontal,
    showTopDivider: Boolean = true,
    showBottomDivider: Boolean = true,
    showGripper: Boolean = false,
    tooltipGroupState: TooltipGroupState = rememberTooltipGroupState(),
    onHoverDescriptionChange: ((String?) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colorScheme = Win9xTheme.colorScheme
    val currentHoverHandler by rememberUpdatedState(onHoverDescriptionChange)

    TooltipGroup(state = tooltipGroupState, modifier = modifier) {
        CompositionLocalProvider(
            LocalToolbarButtonSize provides buttonSize,
            LocalToolbarStyle provides style,
            LocalToolbarOrientation provides orientation,
            LocalToolbarHoverDescriptionHandler provides { desc -> currentHoverHandler?.invoke(desc) },
        ) {
            if (orientation == Orientation.Horizontal) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colorScheme.buttonFace),
                ) {
                    if (showTopDivider) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(colorScheme.buttonShadow))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(colorScheme.buttonHighlight))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (showGripper) {
                            ToolbarGripper(buttonSize = buttonSize)
                            Spacer(Modifier.width(2.dp))
                        }
                        content()
                    }
                    if (showBottomDivider) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(colorScheme.buttonShadow))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(colorScheme.buttonHighlight))
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .background(colorScheme.buttonFace),
                ) {
                    if (showTopDivider) {
                        Box(Modifier.fillMaxHeight().width(1.dp).background(colorScheme.buttonShadow))
                        Box(Modifier.fillMaxHeight().width(1.dp).background(colorScheme.buttonHighlight))
                    }
                    Column(
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (showGripper) {
                            ToolbarGripper(buttonSize = buttonSize)
                            Spacer(Modifier.height(2.dp))
                        }
                        content()
                    }
                    if (showBottomDivider) {
                        Box(Modifier.fillMaxHeight().width(1.dp).background(colorScheme.buttonShadow))
                        Box(Modifier.fillMaxHeight().width(1.dp).background(colorScheme.buttonHighlight))
                    }
                }
            }
        }
    }
}

/**
 * Windows 98 / IE4 Coolbar / Rebar container hosting stacked [RebarBand] rows separated by etched
 * horizontal band dividers.
 */
@Composable
fun Rebar(
    modifier: Modifier = Modifier,
    style: ToolbarStyle = ToolbarStyle.Flat,
    buttonSize: ToolbarButtonSize = ToolbarButtonSize.Small,
    showTopDivider: Boolean = true,
    showBottomDivider: Boolean = true,
    tooltipGroupState: TooltipGroupState = rememberTooltipGroupState(),
    onHoverDescriptionChange: ((String?) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colorScheme = Win9xTheme.colorScheme
    val currentHoverHandler by rememberUpdatedState(onHoverDescriptionChange)

    TooltipGroup(state = tooltipGroupState, modifier = modifier) {
        CompositionLocalProvider(
            LocalToolbarButtonSize provides buttonSize,
            LocalToolbarStyle provides style,
            LocalToolbarOrientation provides Orientation.Horizontal,
            LocalToolbarHoverDescriptionHandler provides { desc -> currentHoverHandler?.invoke(desc) },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colorScheme.buttonFace),
            ) {
                if (showTopDivider) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colorScheme.buttonShadow))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colorScheme.buttonHighlight))
                }
                content()
                if (showBottomDivider) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colorScheme.buttonShadow))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colorScheme.buttonHighlight))
                }
            }
        }
    }
}

/**
 * Single band row inside a [Rebar] featuring a classic double-line gripper bar and optional
 * bottom etched band separator.
 */
@Composable
fun RebarBand(
    modifier: Modifier = Modifier,
    showGripper: Boolean = true,
    showBottomDivider: Boolean = false,
    buttonSize: ToolbarButtonSize = LocalToolbarButtonSize.current,
    content: @Composable () -> Unit,
) {
    val colorScheme = Win9xTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showGripper) {
                ToolbarGripper(buttonSize = buttonSize)
                Spacer(Modifier.width(2.dp))
            }
            content()
        }
        if (showBottomDivider) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(colorScheme.buttonShadow))
            Box(Modifier.fillMaxWidth().height(1.dp).background(colorScheme.buttonHighlight))
        }
    }
}

/**
 * Classic Windows 98 double-line raised gripper handle for toolbars and rebar bands.
 */
@Composable
fun ToolbarGripper(
    modifier: Modifier = Modifier,
    buttonSize: ToolbarButtonSize = LocalToolbarButtonSize.current,
    orientation: Orientation = LocalToolbarOrientation.current,
) {
    val colorScheme = Win9xTheme.colorScheme
    if (orientation == Orientation.Horizontal) {
        Row(
            modifier = modifier.height(buttonSize.buttonHeight - 2.dp),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(2) {
                Box(
                    Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(colorScheme.buttonFace)
                        .win9xBorder(
                            outerStartTop = colorScheme.buttonHighlight,
                            outerEndBottom = colorScheme.buttonShadow,
                            borderWidth = Win9xTheme.singleBorderWidthPx,
                        ),
                )
            }
        }
    } else {
        Column(
            modifier = modifier.width(buttonSize.buttonWidth - 2.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            repeat(2) {
                Box(
                    Modifier
                        .height(3.dp)
                        .fillMaxWidth()
                        .background(colorScheme.buttonFace)
                        .win9xBorder(
                            outerStartTop = colorScheme.buttonHighlight,
                            outerEndBottom = colorScheme.buttonShadow,
                            borderWidth = Win9xTheme.singleBorderWidthPx,
                        ),
                )
            }
        }
    }
}

/**
 * Renders a toolbar [ImageVector] sized to [LocalToolbarButtonSize] with Windows 9x embossed
 * disabled styling when [enabled] is `false`.
 */
@Composable
fun ToolbarIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = LocalContentEnabled.current,
    size: Dp = LocalToolbarButtonSize.current.iconSize,
) {
    val colorScheme = Win9xTheme.colorScheme
    val painter = rememberVectorPainter(imageVector)
    if (enabled) {
        Image(
            painter = painter,
            contentDescription = contentDescription,
            modifier = modifier.size(size),
        )
    } else {
        Box(modifier = modifier.size(size)) {
            Image(
                painter = painter,
                contentDescription = null,
                colorFilter = ColorFilter.tint(colorScheme.buttonHighlight),
                modifier = Modifier
                    .size(size)
                    .offset(x = 1.dp, y = 1.dp),
            )
            Image(
                painter = painter,
                contentDescription = contentDescription,
                colorFilter = ColorFilter.tint(colorScheme.grayText),
                modifier = Modifier.size(size),
            )
        }
    }
}

@Composable
private fun Modifier.toolbarButtonBorder(kind: ToolbarButtonBorderKind): Modifier {
    val colorScheme = Win9xTheme.colorScheme
    return when (kind) {
        ToolbarButtonBorderKind.None -> this
        ToolbarButtonBorderKind.Raised3D -> this.buttonNormalBorder()
        ToolbarButtonBorderKind.Pressed3D -> this.buttonPressedBorder()
        ToolbarButtonBorderKind.FlatHotRaised -> this.win9xBorder(
            outerStartTop = colorScheme.buttonHighlight,
            outerEndBottom = colorScheme.buttonShadow,
            borderWidth = Win9xTheme.singleBorderWidthPx,
        )

        ToolbarButtonBorderKind.FlatSunken -> this.win9xBorder(
            outerStartTop = colorScheme.buttonShadow,
            outerEndBottom = colorScheme.buttonHighlight,
            borderWidth = Win9xTheme.singleBorderWidthPx,
        )
    }
}

/**
 * Command button for use inside a [Toolbar].
 */
@Composable
fun ToolbarButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tooltip: String? = null,
    description: String? = tooltip,
    buttonSize: ToolbarButtonSize = LocalToolbarButtonSize.current,
    style: ToolbarStyle = LocalToolbarStyle.current,
    focusable: Boolean = false,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    val effectiveEnabled = enabled && LocalContentEnabled.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val focusRequester = remember { FocusRequester() }
    val activePressed = effectiveEnabled && isPressed
    val borderKind = resolveToolbarButtonBorderKind(
        style = style,
        enabled = effectiveEnabled,
        isHovered = isHovered,
        isPressedOrChecked = activePressed,
    )
    val hoverHandler = LocalToolbarHoverDescriptionHandler.current
    val currentDescription by rememberUpdatedState(description)

    DisposableEffect(hoverHandler) {
        onDispose { hoverHandler?.invoke(null) }
    }

    TooltipBox(
        tooltip = tooltip,
        enabled = !tooltip.isNullOrEmpty(),
        modifier = modifier.toolbarHoverReporter(
            description = { currentDescription },
            onHoverDescriptionChange = hoverHandler,
        ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = buttonSize.buttonWidth, height = buttonSize.buttonHeight)
                .background(Win9xTheme.colorScheme.buttonFace)
                .toolbarButtonBorder(borderKind)
                .win9xClickable(
                    interactionSource = interactionSource,
                    enabled = effectiveEnabled,
                    indication = null,
                    role = Role.Button,
                    focusRequester = if (focusable) focusRequester else null,
                    focusable = focusable,
                    activateOnEnter = focusable,
                    onClick = onClick,
                )
                .then(
                    if (focusable) Modifier.focusDashIndication(interactionSource, padding = 3.dp)
                    else Modifier,
                )
                .then(if (activePressed) Modifier.offset(1.dp, 1.dp) else Modifier),
        ) {
            CompositionLocalProvider(LocalContentEnabled provides effectiveEnabled) {
                content()
            }
        }
    }
}

/**
 * Toggle (two-state) toolbar button for use inside a [Toolbar] or [ToolbarExclusiveGroup].
 */
@Composable
fun ToolbarToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tooltip: String? = null,
    description: String? = tooltip,
    buttonSize: ToolbarButtonSize = LocalToolbarButtonSize.current,
    style: ToolbarStyle = LocalToolbarStyle.current,
    focusable: Boolean = false,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    ToolbarToggleButton(
        state = if (checked) OptionSetState.On else OptionSetState.Off,
        onClick = { onCheckedChange(!checked) },
        modifier = modifier,
        enabled = enabled,
        tooltip = tooltip,
        description = description,
        buttonSize = buttonSize,
        style = style,
        focusable = focusable,
        interactionSource = interactionSource,
        content = content,
    )
}

/**
 * Tri-state ([OptionSetState.Off], [OptionSetState.On], [OptionSetState.Mixed]) toolbar toggle button.
 */
@Composable
fun ToolbarToggleButton(
    state: OptionSetState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tooltip: String? = null,
    description: String? = tooltip,
    buttonSize: ToolbarButtonSize = LocalToolbarButtonSize.current,
    style: ToolbarStyle = LocalToolbarStyle.current,
    focusable: Boolean = false,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    val effectiveEnabled = enabled && LocalContentEnabled.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val focusRequester = remember { FocusRequester() }
    val visual = resolveOptionSetVisualState(state = state, enabled = effectiveEnabled, isPressed = isPressed)
    val borderKind = resolveToolbarButtonBorderKind(
        style = style,
        enabled = effectiveEnabled,
        isHovered = isHovered,
        isPressedOrChecked = visual.showPressedBorder,
    )
    val hoverHandler = LocalToolbarHoverDescriptionHandler.current
    val currentDescription by rememberUpdatedState(description)
    val semanticsState = when (state) {
        OptionSetState.Off -> ToggleableState.Off
        OptionSetState.On -> ToggleableState.On
        OptionSetState.Mixed -> ToggleableState.Indeterminate
    }

    DisposableEffect(hoverHandler) {
        onDispose { hoverHandler?.invoke(null) }
    }

    TooltipBox(
        tooltip = tooltip,
        enabled = !tooltip.isNullOrEmpty(),
        modifier = modifier.toolbarHoverReporter(
            description = { currentDescription },
            onHoverDescriptionChange = hoverHandler,
        ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = buttonSize.buttonWidth, height = buttonSize.buttonHeight)
                .then(
                    if (visual.showCheckeredBackground) {
                        Modifier.checkeredBackground(
                            Win9xTheme.colorScheme.buttonFace,
                            Win9xTheme.colorScheme.buttonHighlight,
                        )
                    } else {
                        Modifier.background(Win9xTheme.colorScheme.buttonFace)
                    },
                )
                .toolbarButtonBorder(borderKind)
                .semantics { toggleableState = semanticsState }
                .win9xClickable(
                    interactionSource = interactionSource,
                    enabled = effectiveEnabled,
                    indication = null,
                    role = Role.Button,
                    focusRequester = if (focusable) focusRequester else null,
                    focusable = focusable,
                    activateOnEnter = focusable,
                    onClick = onClick,
                )
                .then(
                    if (focusable) Modifier.focusDashIndication(interactionSource, padding = 3.dp)
                    else Modifier,
                )
                .then(if (visual.offsetContent) Modifier.offset(1.dp, 1.dp) else Modifier),
        ) {
            CompositionLocalProvider(LocalContentEnabled provides visual.contentEnabled) {
                content()
            }
        }
    }
}

/**
 * Arranges mutually exclusive [ToolbarToggleButton]s flush against one another (`0.dp` spacing)
 * in accordance with Windows 9x toolbar exclusive-set layout.
 */
@Composable
fun ToolbarExclusiveGroup(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val orientation = LocalToolbarOrientation.current
    if (orientation == Orientation.Horizontal) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }
    } else {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(0.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            content()
        }
    }
}

/**
 * Etched vertical (or horizontal, in a vertical toolbar) divider separating groups of toolbar buttons.
 */
@Composable
fun ToolbarDivider(
    modifier: Modifier = Modifier,
    buttonSize: ToolbarButtonSize = LocalToolbarButtonSize.current,
) {
    val colorScheme = Win9xTheme.colorScheme
    val orientation = LocalToolbarOrientation.current
    if (orientation == Orientation.Horizontal) {
        Row(
            modifier = modifier
                .padding(horizontal = 3.dp)
                .height(buttonSize.buttonHeight - 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(1.dp).fillMaxHeight().background(colorScheme.buttonShadow))
            Box(Modifier.width(1.dp).fillMaxHeight().background(colorScheme.buttonHighlight))
        }
    } else {
        Column(
            modifier = modifier
                .padding(vertical = 3.dp)
                .width(buttonSize.buttonWidth - 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.height(1.dp).fillMaxWidth().background(colorScheme.buttonShadow))
            Box(Modifier.height(1.dp).fillMaxWidth().background(colorScheme.buttonHighlight))
        }
    }
}

private fun Modifier.toolbarHoverReporter(
    description: () -> String?,
    onHoverDescriptionChange: ((String?) -> Unit)?,
): Modifier {
    if (onHoverDescriptionChange == null) return this
    return pointerInput(onHoverDescriptionChange) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                when (event.type) {
                    PointerEventType.Enter -> onHoverDescriptionChange(description())
                    PointerEventType.Exit, PointerEventType.Press -> onHoverDescriptionChange(null)
                    else -> Unit
                }
            }
        }
    }
}
