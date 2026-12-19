package nl.ncaj.theme.win9x

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.PopupPositionProvider
import nl.ncaj.theme.win9x.controls.MenuScope
import nl.ncaj.theme.win9x.controls.MenuState
import nl.ncaj.theme.win9x.controls.MenuViewportContext
import nl.ncaj.theme.win9x.controls.PopupMenu
import kotlin.math.roundToInt

/**
 * Returns `true` when [event] is a Windows 9x context-menu shortcut (`Shift+F10` or the
 * Application / `Key.Menu` key) on `KeyDown`.
 */
internal fun isContextMenuKeyEvent(event: KeyEvent): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    if (event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) return false
    return event.key == Key.Menu || (event.key == Key.F10 && event.isShiftPressed)
}

/**
 * Computes a clamped top-left coordinate for a pop-up menu anchored at [anchor] within [bounds]
 * (either a single-window viewport or a display's usable screen bounds).
 * Flips left/up (or down when [anchorAbove] is `true`) when overflowing an edge and clamps within [bounds].
 */
internal fun clampPopupPosition(
    anchor: IntOffset,
    popupSize: IntSize,
    bounds: IntRect,
    anchorAbove: Boolean = false,
): IntOffset {
    val maxX = (bounds.right - popupSize.width).coerceAtLeast(bounds.left)
    val maxY = (bounds.bottom - popupSize.height).coerceAtLeast(bounds.top)

    val rawX = if (anchor.x + popupSize.width > bounds.right && anchor.x - popupSize.width >= bounds.left) {
        anchor.x - popupSize.width
    } else {
        anchor.x
    }
    val rawY = if (anchorAbove) {
        if (anchor.y - popupSize.height >= bounds.top) {
            anchor.y - popupSize.height
        } else if (anchor.y + popupSize.height <= bounds.bottom) {
            anchor.y
        } else {
            anchor.y - popupSize.height
        }
    } else {
        if (anchor.y + popupSize.height > bounds.bottom && anchor.y - popupSize.height >= bounds.top) {
            anchor.y - popupSize.height
        } else {
            anchor.y
        }
    }

    return IntOffset(
        x = rawX.coerceIn(bounds.left, maxX),
        y = rawY.coerceIn(bounds.top, maxY),
    )
}

internal fun clampPopupPosition(
    anchor: IntOffset,
    popupSize: IntSize,
    windowSize: IntSize,
    anchorAbove: Boolean = false,
): IntOffset = clampPopupPosition(
    anchor = anchor,
    popupSize = popupSize,
    bounds = IntRect(IntOffset.Zero, windowSize),
    anchorAbove = anchorAbove,
)

internal class ClampedContextMenuPositionProvider(
    private val localOffset: IntOffset,
    private val viewportContext: MenuViewportContext? = null,
    private val anchorAbove: Boolean = false,
) : PopupPositionProvider {
    private var anchoredRootOrigin: IntOffset? = null

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val anchor = IntOffset(
            x = anchorBounds.left + localOffset.x,
            y = anchorBounds.top + localOffset.y,
        )
        val context = viewportContext
        if (context == null) {
            return clampPopupPosition(anchor, popupContentSize, windowSize, anchorAbove = anchorAbove)
        }

        val viewportBounds = IntRect(IntOffset.Zero, windowSize)
        if (context.viewportBounds != viewportBounds) {
            context.viewportBounds = viewportBounds
        }
        val rootOrigin = anchoredRootOrigin ?: clampPopupPosition(
            anchor = anchor,
            popupSize = popupContentSize,
            windowSize = windowSize,
            anchorAbove = anchorAbove,
        ).also {
            anchoredRootOrigin = it
        }
        if (context.rootOriginInViewport != rootOrigin) {
            context.rootOriginInViewport = rootOrigin
        }

        val offset = context.rootOffsetInPopup
        val maxX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        val maxY = (windowSize.height - popupContentSize.height).coerceAtLeast(0)
        return IntOffset(
            x = (rootOrigin.x - offset.x).coerceIn(0, maxX),
            y = (rootOrigin.y - offset.y).coerceIn(0, maxY),
        )
    }
}

/**
 * Triggers [onOpenContextMenu] with a local [IntOffset] on:
 * - Mouse Button 2 release inside bounds (invoking [onSecondaryPress] immediately on Button 2 press
 *   so the target item can select itself),
 * - `Shift+F10`, or
 * - the Application (`Key.Menu`) key.
 */
fun Modifier.win9xContextMenu(
    enabled: Boolean = true,
    pass: PointerEventPass = PointerEventPass.Main,
    onSecondaryPress: (() -> Unit)? = null,
    onOpenContextMenu: (offset: IntOffset) -> Unit,
): Modifier = composed {
    val currentOnSecondaryPress by rememberUpdatedState(onSecondaryPress)
    val currentOnOpen by rememberUpdatedState(onOpenContextMenu)
    var componentSize by remember { mutableStateOf(IntSize.Zero) }

    this
        .onSizeChanged { componentSize = it }
        .onPreviewKeyEvent { event ->
            if (!enabled || !isContextMenuKeyEvent(event)) return@onPreviewKeyEvent false
            currentOnOpen(IntOffset(componentSize.width / 2, componentSize.height / 2))
            true
        }
        .pointerInput(enabled, pass) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                var trackingSecondary = false
                while (true) {
                    val event = awaitPointerEvent(pass)
                    when (event.type) {
                        PointerEventType.Press -> {
                            if (event.buttons.isSecondaryPressed) {
                                val change = event.changes.firstOrNull { !it.isConsumed }
                                if (change != null) {
                                    if (pass == PointerEventPass.Initial) {
                                        change.consume()
                                    }
                                    trackingSecondary = true
                                    currentOnSecondaryPress?.invoke()
                                }
                            }
                        }

                        PointerEventType.Release -> {
                            if (trackingSecondary && !event.buttons.isSecondaryPressed) {
                                trackingSecondary = false
                                val change = event.changes.firstOrNull { !it.isConsumed }
                                if (change != null && isPositionInBounds(change.position, size)) {
                                    change.consume()
                                    currentOnOpen(
                                        IntOffset(
                                            x = change.position.x.roundToInt(),
                                            y = change.position.y.roundToInt(),
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
}

/**
 * Convenience container that attaches [win9xContextMenu] and renders a platform-appropriate
 * Windows 9x [PopupMenu] when opened.
 */
@Composable
fun ContextMenuArea(
    menu: @Composable MenuScope.(MenuState, dismiss: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSecondaryPress: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    var menuOffset by remember { mutableStateOf<IntOffset?>(null) }

    Box(
        modifier = modifier.win9xContextMenu(
            enabled = enabled,
            onSecondaryPress = onSecondaryPress,
            onOpenContextMenu = { offset -> menuOffset = offset },
        ),
    ) {
        content()
        val activeOffset = menuOffset
        if (activeOffset != null) {
            PopupMenu(
                offset = activeOffset,
                onDismissRequested = { menuOffset = null },
                menu = { state -> menu(state) { menuOffset = null } },
            )
        }
    }
}
