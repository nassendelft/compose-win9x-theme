package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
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
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.helpPointerIcon
import nl.ncaj.theme.win9x.popupBorder
import nl.ncaj.theme.win9x.win9xContextMenu
import kotlin.math.roundToInt

/**
 * Active contextual help message and optional anchor rectangle in root coordinates.
 */
data class ContextHelpEntry(
    val text: String,
    val anchorBoundsInRoot: IntRect? = null,
)

internal class ContextHelpTarget(
    val key: Any,
    var text: String,
    var boundsInRoot: Rect = Rect.Zero,
)

internal fun findBestHelpTarget(
    targets: Collection<ContextHelpTarget>,
    pointX: Float,
    pointY: Float,
): ContextHelpTarget? = targets
    .asSequence()
    .filter { target ->
        val bounds = target.boundsInRoot
        bounds.width > 0f &&
            bounds.height > 0f &&
            pointX >= bounds.left &&
            pointX <= bounds.right &&
            pointY >= bounds.top &&
            pointY <= bounds.bottom
    }
    .minByOrNull { target ->
        target.boundsInRoot.width * target.boundsInRoot.height
    }

/**
 * Coordinates Windows 9x "What's This?" contextual help mode and pop-up presentation across a
 * window or dialog subtree.
 */
@Stable
class ContextHelpController {
    var isHelpModeActive: Boolean by mutableStateOf(false)
        private set

    var activeEntry: ContextHelpEntry? by mutableStateOf(null)
        private set

    private val targets = linkedMapOf<Any, ContextHelpTarget>()

    fun enterHelpMode() {
        activeEntry = null
        isHelpModeActive = true
    }

    fun exitHelpMode() {
        isHelpModeActive = false
    }

    fun toggleHelpMode() {
        if (isHelpModeActive) {
            exitHelpMode()
        } else {
            enterHelpMode()
        }
    }

    fun showHelp(text: String, anchorBoundsInRoot: IntRect? = null) {
        isHelpModeActive = false
        activeEntry = ContextHelpEntry(
            text = text,
            anchorBoundsInRoot = anchorBoundsInRoot,
        )
    }

    fun dismissHelp() {
        activeEntry = null
    }

    internal fun registerTarget(target: ContextHelpTarget) {
        targets[target.key] = target
    }

    internal fun unregisterTarget(key: Any) {
        targets.remove(key)
    }

    internal fun findTargetAt(rootPoint: Offset): ContextHelpTarget? =
        findBestHelpTarget(targets.values, rootPoint.x, rootPoint.y)
}

/**
 * Remembers a [ContextHelpController] across recompositions.
 */
@Composable
fun rememberContextHelpController(): ContextHelpController = remember { ContextHelpController() }

/**
 * CompositionLocal providing the enclosing [ContextHelpController], if any.
 */
val LocalContextHelpController = compositionLocalOf<ContextHelpController?> { null }

internal fun handleContextHelpScopeKeyEvent(
    event: KeyEvent,
    controller: ContextHelpController,
): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    if (event.key == Key.F1 && event.isShiftPressed && !event.isCtrlPressed && !event.isAltPressed) {
        controller.toggleHelpMode()
        return true
    }
    if (event.key == Key.Escape) {
        if (controller.activeEntry != null) {
            controller.dismissHelp()
            return true
        }
        if (controller.isHelpModeActive) {
            controller.exitHelpMode()
            return true
        }
    }
    return false
}

/**
 * Establishes a Windows 9x contextual help ("What's This?") region.
 *
 * Supports entering help mode via `Shift+F1` or [ContextHelpController.enterHelpMode] (for example
 * from a dialog's `?` title bar button), displaying the help pointer cursor, intercepting clicks
 * on controls tagged with [Modifier.contextHelp], and presenting the styled [ContextHelpPopup].
 */
@Composable
fun ContextHelpScope(
    modifier: Modifier = Modifier,
    controller: ContextHelpController = rememberContextHelpController(),
    content: @Composable BoxScope.() -> Unit,
) {
    var scopeCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val cursorModifier = if (controller.isHelpModeActive) {
        Modifier.pointerHoverIcon(helpPointerIcon(), overrideDescendants = true)
    } else {
        Modifier
    }

    CompositionLocalProvider(LocalContextHelpController provides controller) {
        Box(
            modifier = modifier
                .then(cursorModifier)
                .onGloballyPositioned { scopeCoordinates = it }
                .onPreviewKeyEvent { event -> handleContextHelpScopeKeyEvent(event, controller) }
                .pointerInput(controller) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (!controller.isHelpModeActive) continue
                            if (event.type == PointerEventType.Press) {
                                val firstChange = event.changes.firstOrNull { it.pressed }
                                event.changes.forEach { it.consume() }
                                val rootOffset = firstChange?.position?.let { localPos ->
                                    scopeCoordinates?.takeIf { it.isAttached }?.localToRoot(localPos)
                                }
                                val hit = rootOffset?.let { controller.findTargetAt(it) }
                                if (hit != null) {
                                    controller.showHelp(
                                        text = hit.text,
                                        anchorBoundsInRoot = hit.boundsInRoot.toIntRect(),
                                    )
                                } else {
                                    controller.exitHelpMode()
                                }
                            } else if (event.type == PointerEventType.Release) {
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                },
        ) {
            content()

            val active = controller.activeEntry
            if (active != null) {
                val scopeOriginInRoot = scopeCoordinates
                    ?.takeIf { it.isAttached }
                    ?.localToRoot(Offset.Zero)
                    ?: Offset.Zero
                val anchorInScope = active.anchorBoundsInRoot?.let { rootRect ->
                    IntRect(
                        left = rootRect.left - scopeOriginInRoot.x.roundToInt(),
                        top = rootRect.top - scopeOriginInRoot.y.roundToInt(),
                        right = rootRect.right - scopeOriginInRoot.x.roundToInt(),
                        bottom = rootRect.bottom - scopeOriginInRoot.y.roundToInt(),
                    )
                }
                ContextHelpPopup(
                    text = active.text,
                    onDismissRequest = { controller.dismissHelp() },
                    anchorOffsetInParent = anchorInScope,
                )
            }
        }
    }
}

/**
 * Associates "What's This?" contextual help [text] with this control.
 *
 * Inside a [ContextHelpScope], the help pop-up can be opened by clicking the control while in
 * help mode (`?` button or `Shift+F1`), pressing `F1` while focused, or right-clicking and
 * choosing `"What's This?"` when [includeContextMenu] is `true`.
 */
fun Modifier.contextHelp(
    text: String,
    includeContextMenu: Boolean = true,
): Modifier = composed {
    val controller = LocalContextHelpController.current ?: return@composed this
    val targetKey = remember { Any() }
    val target = remember(targetKey) { ContextHelpTarget(key = targetKey, text = text) }
    target.text = text

    DisposableEffect(controller, target) {
        controller.registerTarget(target)
        onDispose { controller.unregisterTarget(target.key) }
    }

    var showWhatsThisMenu by remember { mutableStateOf(false) }
    var menuOffset by remember { mutableStateOf(IntOffset.Zero) }

    if (showWhatsThisMenu) {
        PopupMenu(
            offset = menuOffset,
            onDismissRequested = { showWhatsThisMenu = false },
            menu = { state ->
                MenuItemLabel(
                    label = "What's This?",
                    modifier = Modifier.menuItem("whatsThis"),
                    selected = state.selectedItem == "whatsThis",
                    onClick = {
                        showWhatsThisMenu = false
                        controller.showHelp(
                            text = text,
                            anchorBoundsInRoot = target.boundsInRoot.toIntRect(),
                        )
                    },
                )
            },
        )
    }

    val contextMenuModifier = if (includeContextMenu) {
        Modifier.win9xContextMenu(
            onOpenContextMenu = { offset ->
                if (!controller.isHelpModeActive) {
                    menuOffset = offset
                    showWhatsThisMenu = true
                }
            },
        )
    } else {
        Modifier
    }

    this
        .onGloballyPositioned { coords ->
            if (coords.isAttached) {
                target.boundsInRoot = coords.boundsInRoot()
            }
        }
        .onPreviewKeyEvent { event ->
            if (
                event.type == KeyEventType.KeyDown &&
                event.key == Key.F1 &&
                !event.isShiftPressed &&
                !event.isCtrlPressed &&
                !event.isAltPressed
            ) {
                controller.showHelp(
                    text = text,
                    anchorBoundsInRoot = target.boundsInRoot.toIntRect(),
                )
                true
            } else {
                false
            }
        }
        .then(contextMenuModifier)
}

/**
 * Displays a Windows 9x contextual help ("What's This?") pop-up window styled with
 * `infoBackground`, `infoText`, a `1dp` `windowFrame` border, and a crisp `2dp` drop shadow.
 *
 * Clicking anywhere (inside or outside the pop-up) or pressing any key dismisses the pop-up.
 */
@Composable
fun ContextHelpPopup(
    text: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 300.dp,
    anchorOffsetInParent: IntRect? = null,
) {
    val density = LocalDensity.current
    val verticalOffsetPx = with(density) { 4.dp.roundToPx() }
    val positionProvider = remember(anchorOffsetInParent, verticalOffsetPx) {
        ContextHelpPopupPositionProvider(
            anchorOffsetInParent = anchorOffsetInParent,
            verticalOffsetPx = verticalOffsetPx,
        )
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }
        ContextHelpPopupCard(
            text = text,
            onDismissRequest = onDismissRequest,
            modifier = modifier
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        onDismissRequest()
                        true
                    } else {
                        false
                    }
                },
            maxWidth = maxWidth,
        )
    }
}

@Composable
internal fun ContextHelpPopupCard(
    text: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 300.dp,
) {
    val colorScheme = Win9xTheme.colorScheme
    val shadowOffset = 2.dp
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onDismissRequest,
            )
            .drawBehind {
                val offsetPx = shadowOffset.toPx()
                val cardWidth = (size.width - offsetPx).coerceAtLeast(0f)
                val cardHeight = (size.height - offsetPx).coerceAtLeast(0f)
                if (cardWidth > 0f && cardHeight > 0f) {
                    drawRect(
                        color = colorScheme.windowFrame.copy(alpha = 0.35f),
                        topLeft = Offset(offsetPx, offsetPx),
                        size = Size(cardWidth, cardHeight),
                    )
                }
            }
            .padding(end = shadowOffset, bottom = shadowOffset)
            .widthIn(min = 120.dp, max = maxWidth)
            .background(colorScheme.infoBackground)
            .popupBorder()
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            style = Win9xTheme.typography.default.copy(color = colorScheme.infoText),
        )
    }
}

private class ContextHelpPopupPositionProvider(
    private val anchorOffsetInParent: IntRect?,
    private val verticalOffsetPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val effectiveAnchor = if (anchorOffsetInParent != null) {
            IntRect(
                left = anchorBounds.left + anchorOffsetInParent.left,
                top = anchorBounds.top + anchorOffsetInParent.top,
                right = anchorBounds.left + anchorOffsetInParent.right,
                bottom = anchorBounds.top + anchorOffsetInParent.bottom,
            )
        } else {
            anchorBounds
        }
        return computeTooltipPopupPosition(
            anchorBounds = effectiveAnchor,
            windowSize = windowSize,
            popupContentSize = popupContentSize,
            verticalOffsetPx = verticalOffsetPx,
        )
    }
}

private fun Rect.toIntRect(): IntRect = IntRect(
    left = left.roundToInt(),
    top = top.roundToInt(),
    right = right.roundToInt(),
    bottom = bottom.roundToInt(),
)
