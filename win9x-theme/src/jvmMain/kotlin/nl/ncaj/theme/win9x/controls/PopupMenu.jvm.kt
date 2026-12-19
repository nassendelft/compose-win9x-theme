package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposeDialog
import androidx.compose.ui.awt.SwingDialog
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.round
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import nl.ncaj.theme.win9x.ClampedContextMenuPositionProvider
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.clampPopupPosition
import nl.ncaj.theme.win9x.win9xPointerHoverIcon
import java.awt.AWTEvent
import java.awt.Dialog
import java.awt.GraphicsEnvironment
import java.awt.Point
import java.awt.Toolkit
import java.awt.Window
import java.awt.event.AWTEventListener
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.awt.event.MouseWheelEvent
import java.awt.event.WindowEvent
import java.awt.event.WindowFocusListener
import javax.swing.RootPaneContainer
import javax.swing.SwingUtilities
import kotlin.math.roundToInt

@Composable
actual fun PopupMenu(
    offset: IntOffset,
    onDismissRequested: () -> Unit,
    menuState: MenuState,
    onMenuBarNavigate: ((Int) -> Unit)?,
    anchorAbove: Boolean,
    leadingBanner: (@Composable () -> Unit)?,
    menu: @Composable MenuScope.(MenuState) -> Unit,
) {
    if (GraphicsEnvironment.isHeadless()) {
        val viewportContext = remember(offset) { MenuViewportContext() }
        val positionProvider = remember(offset, viewportContext, anchorAbove) {
            ClampedContextMenuPositionProvider(offset, viewportContext, anchorAbove = anchorAbove)
        }
        Popup(
            popupPositionProvider = positionProvider,
            onDismissRequest = onDismissRequested,
            properties = PopupProperties(focusable = true),
        ) {
            CompositionLocalProvider(LocalMenuViewportContext provides viewportContext) {
                Menu(
                    state = menuState,
                    onDismissRequested = onDismissRequested,
                    onMenuBarNavigate = onMenuBarNavigate,
                    requestFocusOnAppear = true,
                    leadingBanner = leadingBanner,
                    content = menu,
                )
            }
        }
        return
    }

    val density = LocalDensity.current
    val currentOnDismissRequested by rememberUpdatedState(onDismissRequested)
    val currentOnMenuBarNavigate by rememberUpdatedState(onMenuBarNavigate)
    val currentMenuState by rememberUpdatedState(menuState)
    val currentLeadingBanner by rememberUpdatedState(leadingBanner)
    val currentMenu by rememberUpdatedState(menu)
    val providedWindow = LocalAwtWindow.current
    val owner = remember(providedWindow) {
        resolveOwnerAwtWindow(providedWindow)
    }

    var anchorInWindow by remember { mutableStateOf<IntOffset?>(null) }
    var measuredContentSize by remember { mutableStateOf(IntSize.Zero) }

    // Measure anchor coordinates relative to the calling window without occupying layout space.
    Layout(
        content = {},
        modifier = Modifier.onGloballyPositioned { coords ->
            val parent = coords.parentCoordinates
            anchorInWindow = (parent?.positionInWindow() ?: coords.positionInWindow()).round()
        },
    ) { _, _ ->
        layout(0, 0) {}
    }

    val anchor = anchorInWindow ?: return
    val initialAnchor = remember { anchor }
    DismissOnAnchorMoveEffect(
        anchorPositionInWindow = anchor,
        onDismissRequest = currentOnDismissRequested,
    )

    val dialogHolder = remember { arrayOfNulls<ComposeDialog>(1) }
    DisposableEffect(owner) {
        val wheelListener = AWTEventListener { event ->
            val wheelEvent = event as? MouseWheelEvent ?: return@AWTEventListener
            if (wheelEvent.preciseWheelRotation == 0.0 && wheelEvent.wheelRotation == 0) {
                return@AWTEventListener
            }
            val dialog = dialogHolder[0] ?: return@AWTEventListener
            if (!dialog.isShowing) return@AWTEventListener
            val targetWindow = (wheelEvent.component as? Window)
                ?: SwingUtilities.getWindowAncestor(wheelEvent.component)
            if (!isWindowOrOwnedPopupFocused(dialog, targetWindow)) {
                SwingUtilities.invokeLater { currentOnDismissRequested() }
            }
        }
        val ownerComponentListener = object : ComponentAdapter() {
            override fun componentMoved(e: ComponentEvent?) {
                currentOnDismissRequested()
            }

            override fun componentResized(e: ComponentEvent?) {
                currentOnDismissRequested()
            }
        }
        val toolkit = Toolkit.getDefaultToolkit()
        toolkit.addAWTEventListener(wheelListener, AWTEvent.MOUSE_WHEEL_EVENT_MASK)
        owner?.addComponentListener(ownerComponentListener)
        onDispose {
            toolkit.removeAWTEventListener(wheelListener)
            owner?.removeComponentListener(ownerComponentListener)
        }
    }

    val ownerOrigin = owner?.takeIf { it.isShowing }?.let { win ->
        if (win is RootPaneContainer) win.contentPane.locationOnScreen else win.locationOnScreen
    } ?: Point(0, 0)

    val screenAnchor = IntOffset(
        x = ownerOrigin.x + ((initialAnchor.x + offset.x) / density.density).roundToInt(),
        y = ownerOrigin.y + ((initialAnchor.y + offset.y) / density.density).roundToInt(),
    )
    val usableScreenBounds = resolveUsableScreenBounds(screenAnchor, owner)
    val viewportContext = remember(screenAnchor, usableScreenBounds, density.density) {
        val scale = density.density
        MenuViewportContext(
            viewportBounds = IntRect(
                left = (usableScreenBounds.left * scale).roundToInt(),
                top = (usableScreenBounds.top * scale).roundToInt(),
                right = (usableScreenBounds.right * scale).roundToInt(),
                bottom = (usableScreenBounds.bottom * scale).roundToInt(),
            ),
            rootOriginInViewport = IntOffset(
                x = (screenAnchor.x * scale).roundToInt(),
                y = (screenAnchor.y * scale).roundToInt(),
            ),
        )
    }
    var anchoredRootOriginAwt by remember(screenAnchor, usableScreenBounds) {
        mutableStateOf<IntOffset?>(null)
    }

    val focusListener = remember {
        object : WindowFocusListener {
            override fun windowGainedFocus(e: WindowEvent?) = Unit
            override fun windowLostFocus(e: WindowEvent?) {
                val rootDialog = dialogHolder[0]
                if (rootDialog == null || !isWindowOrOwnedPopupFocused(rootDialog, e?.oppositeWindow)) {
                    currentOnDismissRequested()
                }
            }
        }
    }

    val cascadeWindowHost = remember(usableScreenBounds, density, owner) {
        MenuCascadeWindowHost { submenuKey, screenOriginPx, onMeasuredSize, submenuContent ->
            var submenuMeasuredSize by remember(submenuKey) { mutableStateOf(IntSize.Zero) }
            val currentOnMeasuredSize by rememberUpdatedState(onMeasuredSize)
            val currentSubmenuContent by rememberUpdatedState(submenuContent)

            SwingDialog(
                visible = true,
                onPreviewKeyEvent = { event ->
                    currentMenuState.handleKeyEvent(
                        event = event,
                        onDismissRequested = currentOnDismissRequested,
                        onMenuBarNavigate = currentOnMenuBarNavigate,
                    )
                },
                create = {
                    val parentDialog = dialogHolder[0] ?: owner
                    ComposeDialog(
                        owner = parentDialog,
                        modalityType = Dialog.ModalityType.MODELESS,
                        graphicsConfiguration = parentDialog?.graphicsConfiguration,
                    ).apply {
                        type = Window.Type.POPUP
                        configureUndecoratedTransparentSurface()
                        isAlwaysOnTop = true
                        focusableWindowState = false
                        isFocusable = false
                    }
                },
                dispose = { dialog ->
                    dialog.dispose()
                },
                update = { dialog ->
                    val popupSize = if (submenuMeasuredSize != IntSize.Zero) {
                        IntSize(
                            width = (submenuMeasuredSize.width / density.density)
                                .roundToInt()
                                .coerceIn(1, usableScreenBounds.width.coerceAtLeast(1)),
                            height = (submenuMeasuredSize.height / density.density)
                                .roundToInt()
                                .coerceIn(1, usableScreenBounds.height.coerceAtLeast(1)),
                        )
                    } else {
                        if (!dialog.isDisplayable) {
                            dialog.pack()
                        }
                        val preferred = dialog.preferredSize
                        IntSize(
                            width = preferred.width.coerceIn(1, usableScreenBounds.width.coerceAtLeast(1)),
                            height = preferred.height.coerceIn(1, usableScreenBounds.height.coerceAtLeast(1)),
                        )
                    }

                    val targetX = (screenOriginPx.x / density.density).roundToInt()
                    val targetY = (screenOriginPx.y / density.density).roundToInt()
                    val maxX = (usableScreenBounds.right - popupSize.width).coerceAtLeast(usableScreenBounds.left)
                    val maxY = (usableScreenBounds.bottom - popupSize.height).coerceAtLeast(usableScreenBounds.top)
                    val clampedPosition = IntOffset(
                        x = targetX.coerceIn(usableScreenBounds.left, maxX),
                        y = targetY.coerceIn(usableScreenBounds.top, maxY),
                    )

                    if (dialog.width != popupSize.width || dialog.height != popupSize.height) {
                        dialog.setSize(popupSize.width, popupSize.height)
                        dialog.validate()
                    }
                    if (dialog.x != clampedPosition.x || dialog.y != clampedPosition.y) {
                        dialog.setLocation(clampedPosition.x, clampedPosition.y)
                    }
                },
            ) {
                val pointerScheme = Win9xTheme.pointerScheme
                Box(
                    modifier = Modifier
                        .win9xPointerHoverIcon(pointerScheme.arrow)
                        .wrapContentSize(align = Alignment.TopStart, unbounded = true)
                        .onSizeChanged { size ->
                            submenuMeasuredSize = size
                            currentOnMeasuredSize(size)
                        },
                ) {
                    currentSubmenuContent()
                }
            }
        }
    }

    SwingDialog(
        visible = true,
        onPreviewKeyEvent = { event ->
            currentMenuState.handleKeyEvent(
                event = event,
                onDismissRequested = currentOnDismissRequested,
                onMenuBarNavigate = currentOnMenuBarNavigate,
            )
        },
        create = {
            ComposeDialog(
                owner = owner,
                modalityType = Dialog.ModalityType.MODELESS,
                graphicsConfiguration = owner?.graphicsConfiguration,
            ).apply {
                type = Window.Type.POPUP
                configureUndecoratedTransparentSurface()
                isAlwaysOnTop = true
                addWindowFocusListener(focusListener)
                dialogHolder[0] = this
            }
        },
        dispose = { dialog ->
            dialogHolder[0] = null
            dialog.removeWindowFocusListener(focusListener)
            dialog.dispose()
        },
        update = { dialog ->
            val popupSize = if (measuredContentSize != IntSize.Zero) {
                IntSize(
                    width = (measuredContentSize.width / density.density)
                        .roundToInt()
                        .coerceIn(1, usableScreenBounds.width.coerceAtLeast(1)),
                    height = (measuredContentSize.height / density.density)
                        .roundToInt()
                        .coerceIn(1, usableScreenBounds.height.coerceAtLeast(1)),
                )
            } else {
                if (!dialog.isDisplayable) {
                    dialog.pack()
                }
                val preferred = dialog.preferredSize
                IntSize(
                    width = preferred.width.coerceIn(1, usableScreenBounds.width.coerceAtLeast(1)),
                    height = preferred.height.coerceIn(1, usableScreenBounds.height.coerceAtLeast(1)),
                )
            }

            val rootOriginAwt = anchoredRootOriginAwt
                ?: clampPopupPosition(
                    anchor = screenAnchor,
                    popupSize = popupSize,
                    bounds = usableScreenBounds,
                    anchorAbove = anchorAbove,
                ).also { origin ->
                    if (measuredContentSize != IntSize.Zero) {
                        anchoredRootOriginAwt = origin
                        val scale = density.density
                        viewportContext.rootOriginInViewport = IntOffset(
                            x = (origin.x * scale).roundToInt(),
                            y = (origin.y * scale).roundToInt(),
                        )
                    }
                }

            val rootOffsetAwtX = (viewportContext.rootOffsetInPopup.x / density.density).roundToInt()
            val rootOffsetAwtY = (viewportContext.rootOffsetInPopup.y / density.density).roundToInt()
            val maxX = (usableScreenBounds.right - popupSize.width).coerceAtLeast(usableScreenBounds.left)
            val maxY = (usableScreenBounds.bottom - popupSize.height).coerceAtLeast(usableScreenBounds.top)
            val clampedPosition = IntOffset(
                x = (rootOriginAwt.x - rootOffsetAwtX).coerceIn(usableScreenBounds.left, maxX),
                y = (rootOriginAwt.y - rootOffsetAwtY).coerceIn(usableScreenBounds.top, maxY),
            )

            if (dialog.width != popupSize.width || dialog.height != popupSize.height) {
                dialog.setSize(popupSize.width, popupSize.height)
                dialog.validate()
            }
            if (dialog.x != clampedPosition.x || dialog.y != clampedPosition.y) {
                dialog.setLocation(clampedPosition.x, clampedPosition.y)
            }
        },
    ) {
        CompositionLocalProvider(
            LocalMenuViewportContext provides viewportContext,
            LocalMenuCascadeWindowHost provides cascadeWindowHost,
        ) {
            Menu(
                modifier = Modifier
                    .wrapContentSize(align = Alignment.TopStart, unbounded = true)
                    .onSizeChanged { measuredContentSize = it },
                state = currentMenuState,
                onDismissRequested = currentOnDismissRequested,
                onMenuBarNavigate = currentOnMenuBarNavigate,
                requestFocusOnAppear = true,
                leadingBanner = currentLeadingBanner,
                content = currentMenu,
            )
        }
    }
}

private fun resolveUsableScreenBounds(
    screenAnchor: IntOffset,
    owner: Window?,
): IntRect {
    val ge = GraphicsEnvironment.getLocalGraphicsEnvironment()
    val gc = ge.screenDevices
        .map { it.defaultConfiguration }
        .firstOrNull { it.bounds.contains(screenAnchor.x, screenAnchor.y) }
        ?: owner?.graphicsConfiguration
        ?: ge.defaultScreenDevice.defaultConfiguration
    val bounds = gc.bounds
    val insets = Toolkit.getDefaultToolkit().getScreenInsets(gc)
    return IntRect(
        left = bounds.x + insets.left,
        top = bounds.y + insets.top,
        right = bounds.x + bounds.width - insets.right,
        bottom = bounds.y + bounds.height - insets.bottom,
    )
}
