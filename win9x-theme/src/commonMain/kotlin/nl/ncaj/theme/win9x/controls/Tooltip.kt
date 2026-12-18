package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.popupBorder
import nl.ncaj.theme.win9x.win9xPointerHoverIcon
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

object TooltipDefaults {
    const val InitialDelayMillis: Long = 500L
    const val HandoffWindowMillis: Long = 350L
    const val AutoDismissMillis: Long = 5000L
    val VerticalOffset: Dp = 4.dp
}

internal fun resolveTooltipShowDelayMillis(
    hasActiveTooltip: Boolean,
    lastDismissedAtMillis: Long?,
    nowMillis: Long,
    initialDelayMillis: Long = TooltipDefaults.InitialDelayMillis,
    handoffWindowMillis: Long = TooltipDefaults.HandoffWindowMillis,
): Long {
    if (hasActiveTooltip) return 0L
    if (lastDismissedAtMillis != null) {
        val elapsed = nowMillis - lastDismissedAtMillis
        if (elapsed in 0..handoffWindowMillis) return 0L
    }
    return initialDelayMillis.coerceAtLeast(0L)
}

internal fun computeTooltipPopupPosition(
    anchorBounds: IntRect,
    windowSize: IntSize,
    popupContentSize: IntSize,
    verticalOffsetPx: Int,
): IntOffset {
    val maxX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
    val x = anchorBounds.left.coerceIn(0, maxX)

    val belowY = anchorBounds.bottom + verticalOffsetPx
    val aboveY = anchorBounds.top - popupContentSize.height - verticalOffsetPx
    val fitsBelow = belowY + popupContentSize.height <= windowSize.height
    val fitsAbove = aboveY >= 0
    val y = when {
        fitsBelow -> belowY
        fitsAbove -> aboveY
        else -> belowY.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0))
    }
    return IntOffset(x, y)
}

private class TooltipPopupPositionProvider(
    private val verticalOffsetPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = computeTooltipPopupPosition(
        anchorBounds = anchorBounds,
        windowSize = windowSize,
        popupContentSize = popupContentSize,
        verticalOffsetPx = verticalOffsetPx,
    )
}

/**
 * Coordinates hover tooltips across adjacent controls (such as toolbar buttons or tabs) so that
 * only one tooltip is visible at a time and moving directly to a neighbor shows its tooltip
 * immediately without re-waiting for the initial hover delay.
 */
@Stable
class TooltipGroupState(
    val initialDelayMillis: Long = TooltipDefaults.InitialDelayMillis,
    val handoffWindowMillis: Long = TooltipDefaults.HandoffWindowMillis,
) {
    private val clockStart = TimeSource.Monotonic.markNow()

    var activeOwner: Any? by mutableStateOf(null)
        private set

    var lastDismissedAtMillis: Long? = null
        private set

    internal fun nowMillis(): Long = clockStart.elapsedNow().inWholeMilliseconds

    fun showDelayFor(owner: Any, nowMillis: Long): Long = resolveTooltipShowDelayMillis(
        hasActiveTooltip = activeOwner != null && activeOwner != owner,
        lastDismissedAtMillis = lastDismissedAtMillis,
        nowMillis = nowMillis,
        initialDelayMillis = initialDelayMillis,
        handoffWindowMillis = handoffWindowMillis,
    )

    fun onShown(owner: Any) {
        activeOwner = owner
    }

    fun onDismissed(owner: Any, nowMillis: Long, recordHandoff: Boolean = true) {
        if (activeOwner == owner) {
            activeOwner = null
            if (recordHandoff) {
                lastDismissedAtMillis = nowMillis
            }
        }
    }

    fun clearHandoff() {
        activeOwner = null
        lastDismissedAtMillis = null
    }
}

@Composable
fun rememberTooltipGroupState(
    initialDelayMillis: Long = TooltipDefaults.InitialDelayMillis,
    handoffWindowMillis: Long = TooltipDefaults.HandoffWindowMillis,
): TooltipGroupState = remember(initialDelayMillis, handoffWindowMillis) {
    TooltipGroupState(
        initialDelayMillis = initialDelayMillis,
        handoffWindowMillis = handoffWindowMillis,
    )
}

val LocalTooltipGroupState = compositionLocalOf<TooltipGroupState?> { null }

/**
 * Groups sibling [TooltipBox] controls so hovering from one control to the next performs an
 * immediate tooltip handoff.
 */
@Composable
fun TooltipGroup(
    modifier: Modifier = Modifier,
    state: TooltipGroupState = rememberTooltipGroupState(),
    content: @Composable BoxScope.() -> Unit,
) {
    CompositionLocalProvider(LocalTooltipGroupState provides state) {
        Box(modifier = modifier, content = content)
    }
}

/**
 * Styled Windows 9x tooltip popup surface (`infoBackground` fill, `1.dp` `windowFrame` border,
 * and `infoText` text styling).
 */
@Composable
fun Tooltip(
    text: String,
    modifier: Modifier = Modifier,
) {
    Tooltip(modifier = modifier) {
        Text(
            text = text,
            style = Win9xTheme.typography.default.copy(
                color = Win9xTheme.colorScheme.infoText,
            ),
        )
    }
}

/**
 * Styled Windows 9x tooltip popup surface with custom [content].
 */
@Composable
fun Tooltip(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .background(Win9xTheme.colorScheme.infoBackground)
            .popupBorder()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        content = content,
    )
}

/**
 * Wraps [content] with a hover-triggered Windows 9x [Tooltip] positioned below the anchor (or
 * above it near the bottom viewport edge).
 *
 * When placed inside a [TooltipGroup], moving the pointer directly from one [TooltipBox] to
 * another displays the new tooltip without waiting for [initialDelayMillis]. Pressing the control
 * immediately dismisses the tooltip.
 */
@Composable
fun TooltipBox(
    tooltip: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    initialDelayMillis: Long = TooltipDefaults.InitialDelayMillis,
    autoDismissMillis: Long = TooltipDefaults.AutoDismissMillis,
    verticalOffset: Dp = TooltipDefaults.VerticalOffset,
    content: @Composable BoxScope.() -> Unit,
) {
    val groupState = LocalTooltipGroupState.current
    val owner = remember { Any() }
    var isHovered by remember { mutableStateOf(false) }
    var suppressedByPress by remember { mutableStateOf(false) }
    var isVisible by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val verticalOffsetPx = with(density) { verticalOffset.roundToPx() }
    val positionProvider = remember(verticalOffsetPx) {
        TooltipPopupPositionProvider(verticalOffsetPx)
    }

    DisposableEffect(groupState, owner) {
        onDispose {
            groupState?.onDismissed(owner, groupState.nowMillis(), recordHandoff = false)
        }
    }

    LaunchedEffect(isHovered, suppressedByPress, enabled, tooltip) {
        if (!isHovered || suppressedByPress || !enabled || tooltip.isNullOrEmpty()) {
            if (isVisible) {
                isVisible = false
                groupState?.onDismissed(owner, groupState.nowMillis(), recordHandoff = !suppressedByPress)
            }
            return@LaunchedEffect
        }

        val waitMillis = groupState?.showDelayFor(owner, groupState.nowMillis())
            ?: initialDelayMillis.coerceAtLeast(0L)
        if (waitMillis > 0L) {
            delay(waitMillis.milliseconds)
        }
        isVisible = true
        groupState?.onShown(owner)

        if (autoDismissMillis > 0L) {
            delay(autoDismissMillis.milliseconds)
            isVisible = false
            groupState?.onDismissed(owner, groupState.nowMillis(), recordHandoff = false)
        }
    }

    val activeText = tooltip?.takeIf {
        it.isNotEmpty() && isVisible && enabled && (groupState == null || groupState.activeOwner == owner)
    }

    Box(
        modifier = modifier.pointerInput(owner) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    when (event.type) {
                        PointerEventType.Enter -> {
                            isHovered = true
                            suppressedByPress = false
                        }

                        PointerEventType.Exit -> {
                            isHovered = false
                            suppressedByPress = false
                        }

                        PointerEventType.Press -> {
                            suppressedByPress = true
                            if (isVisible) {
                                isVisible = false
                                groupState?.onDismissed(owner, groupState.nowMillis(), recordHandoff = false)
                            }
                        }

                        else -> Unit
                    }
                }
            }
        },
    ) {
        content()
        if (activeText != null) {
            Popup(
                popupPositionProvider = positionProvider,
                properties = PopupProperties(focusable = false),
            ) {
                Tooltip(
                    text = activeText,
                    modifier = Modifier.win9xPointerHoverIcon(Win9xTheme.pointerScheme.arrow),
                )
            }
        }
    }
}
