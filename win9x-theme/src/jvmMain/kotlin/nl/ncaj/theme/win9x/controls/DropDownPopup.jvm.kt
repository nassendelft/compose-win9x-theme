package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.win9xPointerHoverIcon
import java.awt.AWTEvent
import java.awt.Dialog
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.KeyboardFocusManager
import java.awt.Point
import java.awt.Toolkit
import java.awt.Window
import java.awt.event.AWTEventListener
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.awt.event.MouseEvent
import java.awt.event.MouseWheelEvent
import java.awt.event.WindowEvent
import java.awt.event.WindowFocusListener
import javax.swing.RootPaneContainer
import javax.swing.SwingUtilities
import kotlin.math.roundToInt

@Composable
internal actual fun DropDownPopup(
    anchorPositionInWindow: IntOffset,
    anchorWidthPx: Int,
    anchorHeightPx: Int,
    maxPopupHeightPx: Int,
    focusable: Boolean,
    onDismissRequest: () -> Unit,
    onPreviewKeyEvent: (KeyEvent) -> Boolean,
    content: @Composable () -> Unit,
) {
    if (GraphicsEnvironment.isHeadless()) {
        val widthDp = with(LocalDensity.current) { anchorWidthPx.toDp() }
        Popup(
            offset = IntOffset(0, anchorHeightPx),
            onDismissRequest = onDismissRequest,
            properties = PopupProperties(focusable = focusable),
        ) {
            Box(
                modifier = Modifier
                    .win9xPointerHoverIcon(Win9xTheme.pointerScheme.arrow)
                    .width(widthDp)
                    .onPreviewKeyEvent(onPreviewKeyEvent),
            ) {
                content()
            }
        }
        return
    }

    val density = LocalDensity.current
    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)
    val currentOnPreviewKeyEvent by rememberUpdatedState(onPreviewKeyEvent)
    val providedWindow = LocalAwtWindow.current
    val owner = remember(providedWindow) {
        providedWindow
            ?: KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow
            ?: KeyboardFocusManager.getCurrentKeyboardFocusManager().focusedWindow
            ?: Window.getWindows().firstOrNull { it.isShowing }
    }

    var measuredContentSize by remember { mutableStateOf(IntSize.Zero) }
    val dialogHolder = remember { arrayOfNulls<ComposeDialog>(1) }

    // Freeze anchor coordinates at open time so scrolling the parent container dismisses the
    // dropdown cleanly instead of dragging the popup away from the window for a frame.
    val initialAnchorPosition = remember { anchorPositionInWindow }
    val ownerOrigin = owner?.takeIf { it.isShowing }?.let { win ->
        if (win is RootPaneContainer) win.contentPane.locationOnScreen else win.locationOnScreen
    } ?: Point(0, 0)

    val anchorLeftAwt = (initialAnchorPosition.x / density.density).roundToInt()
    val anchorTopAwt = (initialAnchorPosition.y / density.density).roundToInt()
    val anchorRightAwt = ((initialAnchorPosition.x + anchorWidthPx) / density.density).roundToInt()
    val anchorBottomAwt = ((initialAnchorPosition.y + anchorHeightPx) / density.density).roundToInt()

    val anchorTopLeftScreen = IntOffset(
        x = ownerOrigin.x + anchorLeftAwt,
        y = ownerOrigin.y + anchorTopAwt,
    )
    val anchorWidthAwt = (anchorRightAwt - anchorLeftAwt).coerceAtLeast(1)
    val anchorHeightAwt = (anchorBottomAwt - anchorTopAwt).coerceAtLeast(1)
    val maxPopupHeightAwt = (maxPopupHeightPx / density.density).roundToInt().coerceAtLeast(1)
    val anchorRectScreen = IntRect(
        left = anchorTopLeftScreen.x,
        top = anchorTopLeftScreen.y,
        right = anchorTopLeftScreen.x + anchorWidthAwt,
        bottom = anchorTopLeftScreen.y + anchorHeightAwt,
    )
    val currentAnchorRect by rememberUpdatedState(anchorRectScreen)
    val usableScreenBounds = resolveDropDownScreenBounds(anchorTopLeftScreen, owner)

    // Dismiss whenever the owner window moves/resizes or the user scrolls outside the popup.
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
                SwingUtilities.invokeLater { currentOnDismissRequest() }
            }
        }
        val ownerComponentListener = object : ComponentAdapter() {
            override fun componentMoved(e: ComponentEvent?) {
                currentOnDismissRequest()
            }

            override fun componentResized(e: ComponentEvent?) {
                currentOnDismissRequest()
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

    // For non-focusable popups (DropDownComboBox), dismiss on outside clicks or owner blur.
    if (!focusable) {
        DisposableEffect(owner) {
            val mouseListener = AWTEventListener { event ->
                val mouseEvent = event as? MouseEvent ?: return@AWTEventListener
                if (mouseEvent.id != MouseEvent.MOUSE_PRESSED) return@AWTEventListener
                val dialog = dialogHolder[0] ?: return@AWTEventListener
                if (!dialog.isShowing) return@AWTEventListener
                val screenPoint = mouseEvent.locationOnScreen
                val dialogOrigin = dialog.locationOnScreen
                val insideDialog = screenPoint.x >= dialogOrigin.x &&
                    screenPoint.x < dialogOrigin.x + dialog.width &&
                    screenPoint.y >= dialogOrigin.y &&
                    screenPoint.y < dialogOrigin.y + dialog.height
                val anchorRect = currentAnchorRect
                val insideAnchor = screenPoint.x >= anchorRect.left &&
                    screenPoint.x < anchorRect.right &&
                    screenPoint.y >= anchorRect.top &&
                    screenPoint.y < anchorRect.bottom
                if (!insideDialog && !insideAnchor) {
                    SwingUtilities.invokeLater { currentOnDismissRequest() }
                }
            }
            val ownerFocusListener = object : WindowFocusListener {
                override fun windowGainedFocus(e: WindowEvent?) = Unit
                override fun windowLostFocus(e: WindowEvent?) {
                    currentOnDismissRequest()
                }
            }
            val toolkit = Toolkit.getDefaultToolkit()
            toolkit.addAWTEventListener(mouseListener, AWTEvent.MOUSE_EVENT_MASK)
            owner?.addWindowFocusListener(ownerFocusListener)
            onDispose {
                toolkit.removeAWTEventListener(mouseListener)
                owner?.removeWindowFocusListener(ownerFocusListener)
            }
        }
    }

    val dialogFocusListener = remember {
        object : WindowFocusListener {
            override fun windowGainedFocus(e: WindowEvent?) = Unit
            override fun windowLostFocus(e: WindowEvent?) {
                currentOnDismissRequest()
            }
        }
    }

    SwingDialog(
        visible = true,
        onPreviewKeyEvent = { event -> currentOnPreviewKeyEvent(event) },
        create = {
            ComposeDialog(
                owner = owner,
                modalityType = Dialog.ModalityType.MODELESS,
                graphicsConfiguration = owner?.graphicsConfiguration,
            ).apply {
                type = Window.Type.POPUP
                configureUndecoratedTransparentSurface()
                isAlwaysOnTop = true
                focusableWindowState = focusable
                if (focusable) {
                    addWindowFocusListener(dialogFocusListener)
                }
                dialogHolder[0] = this
            }
        },
        dispose = { dialog ->
            dialogHolder[0] = null
            if (focusable) {
                dialog.removeWindowFocusListener(dialogFocusListener)
            }
            dialog.dispose()
        },
        update = { dialog ->
            val popupHeightAwt = if (measuredContentSize.height > 0) {
                (measuredContentSize.height / density.density)
                    .roundToInt()
                    .coerceIn(1, maxPopupHeightAwt)
            } else {
                if (!dialog.isDisplayable) {
                    dialog.preferredSize = Dimension(anchorWidthAwt, maxPopupHeightAwt)
                    dialog.pack()
                    dialog.preferredSize = null
                }
                dialog.preferredSize.height.coerceIn(1, maxPopupHeightAwt)
            }

            val popupSizeAwt = IntSize(
                width = anchorWidthAwt.coerceIn(1, usableScreenBounds.width.coerceAtLeast(1)),
                height = popupHeightAwt.coerceIn(1, usableScreenBounds.height.coerceAtLeast(1)),
            )

            val position = computeDropDownPopupPosition(
                anchorTopLeft = anchorTopLeftScreen,
                anchorHeight = anchorHeightAwt,
                popupSize = popupSizeAwt,
                screenBounds = usableScreenBounds,
            )

            if (dialog.width != popupSizeAwt.width || dialog.height != popupSizeAwt.height) {
                dialog.setSize(popupSizeAwt.width, popupSizeAwt.height)
                dialog.validate()
            }
            if (dialog.x != position.x || dialog.y != position.y) {
                dialog.setLocation(position.x, position.y)
            }
        },
    ) {
        Box(
            modifier = Modifier
                .win9xPointerHoverIcon(Win9xTheme.pointerScheme.arrow)
                .fillMaxWidth()
                .wrapContentHeight(align = Alignment.Top, unbounded = true)
                .onSizeChanged { measuredContentSize = it },
        ) {
            content()
        }
    }
}

private fun resolveDropDownScreenBounds(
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
