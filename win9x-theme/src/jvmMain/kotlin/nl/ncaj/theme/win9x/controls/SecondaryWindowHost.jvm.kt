package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposeDialog
import androidx.compose.ui.awt.SwingDialog
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.ncaj.theme.win9x.LocalMnemonicRegistry
import nl.ncaj.theme.win9x.LocalWin9xSoundPlayer
import nl.ncaj.theme.win9x.MnemonicRegistry
import nl.ncaj.theme.win9x.Win9xSoundEvent
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.handleMnemonicKeyEvent
import nl.ncaj.theme.win9x.win9xPointerHoverIcon
import nl.ncaj.theme.win9x.win9xContextMenu
import java.awt.AWTEvent
import java.awt.Dialog
import java.awt.GraphicsEnvironment
import java.awt.Toolkit
import java.awt.event.AWTEventListener
import java.awt.event.MouseEvent
import javax.swing.SwingUtilities
import kotlin.math.ceil
import kotlin.math.roundToInt
import java.awt.Window as AwtWindow

private enum class SecondaryDragMode {
    PointerMove,
    PointerResize,
    KeyboardMove,
    KeyboardResize,
}

@Composable
internal actual fun SecondaryWindowHost(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier,
    style: WindowStyle,
    modal: Boolean,
    isActive: Boolean,
    closeEnabled: Boolean,
    resizable: Boolean,
    alwaysOnTop: Boolean,
    onAlwaysOnTopChange: ((Boolean) -> Unit)?,
    onHelpRequested: (() -> Unit)?,
    onKeyEvent: ((KeyEvent) -> Boolean)?,
    minWidth: Dp,
    maxWidth: Dp,
    minHeight: Dp,
    content: @Composable BoxScope.() -> Unit,
) {
    if (GraphicsEnvironment.isHeadless()) {
        InWindowSecondaryWindowHost(
            title = title,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            style = style,
            modal = modal,
            isActive = isActive,
            closeEnabled = closeEnabled,
            resizable = resizable,
            alwaysOnTop = alwaysOnTop,
            onAlwaysOnTopChange = onAlwaysOnTopChange,
            onHelpRequested = onHelpRequested,
            onKeyEvent = onKeyEvent,
            minWidth = minWidth,
            maxWidth = maxWidth,
            minHeight = minHeight,
            content = content,
        )
        return
    }

    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    val currentOnKeyEvent by rememberUpdatedState(onKeyEvent)
    val currentCloseEnabled by rememberUpdatedState(closeEnabled)

    val providedWindow = LocalAwtWindow.current
    val owner = remember(providedWindow) {
        resolveOwnerAwtWindow(providedWindow)
    }

    var dragMode by remember { mutableStateOf<SecondaryDragMode?>(null) }
    var keyboardResizeEdge by remember { mutableStateOf<WindowResizeEdge?>(null) }
    var initialDragBounds by remember { mutableStateOf<WindowBounds?>(null) }
    var dragCancelled by remember { mutableStateOf(false) }

    var showWindowMenu by remember { mutableStateOf(false) }
    var windowMenuOffset by remember { mutableStateOf(IntOffset.Zero) }
    var barHeightPx by remember { mutableIntStateOf(0) }

    var measuredContentSize by remember { mutableStateOf(IntSize.Zero) }
    var manualSize by remember { mutableStateOf<DpSize?>(null) }
    var anchoredPosition by remember { mutableStateOf<IntOffset?>(null) }

    val mnemonicRegistry = remember { MnemonicRegistry() }
    val dialogHolder = remember { arrayOfNulls<ComposeDialog>(1) }
    val dragOutline = remember { DragOutlineController() }
    var modalFlashTrigger by remember { mutableIntStateOf(0) }
    val soundPlayer = LocalWin9xSoundPlayer.current
    val currentSoundPlayer by rememberUpdatedState(soundPlayer)
    DisposableEffect(dragOutline) {
        onDispose { dragOutline.dispose() }
    }
    DisposableEffect(modal, owner) {
        if (!modal || owner == null) {
            return@DisposableEffect onDispose {}
        }
        val listener = AWTEventListener { event ->
            val mouseEvent = event as? MouseEvent ?: return@AWTEventListener
            if (mouseEvent.id != MouseEvent.MOUSE_PRESSED) return@AWTEventListener
            val dialog = dialogHolder[0] ?: return@AWTEventListener
            if (!dialog.isShowing) return@AWTEventListener
            val targetWindow = (mouseEvent.component as? AwtWindow)
                ?: SwingUtilities.getWindowAncestor(mouseEvent.component)
                ?: return@AWTEventListener
            if (targetWindow === owner && !isWindowOrOwnedPopupFocused(dialog, targetWindow)) {
                SwingUtilities.invokeLater {
                    modalFlashTrigger++
                    currentSoundPlayer(Win9xSoundEvent.ModalBlocked)
                    if (dialog.isShowing) {
                        dialog.toFront()
                    }
                }
            }
        }
        val toolkit = Toolkit.getDefaultToolkit()
        toolkit.addAWTEventListener(listener, AWTEvent.MOUSE_EVENT_MASK)
        onDispose {
            toolkit.removeAWTEventListener(listener)
        }
    }

    val minWindowSize = DpSize(minWidth, minHeight)

    fun syncOutlineToBounds(bounds: WindowBounds) {
        dragOutline.show(bounds, resizable = resizable)
    }

    fun applyBoundsToDialog(bounds: WindowBounds, updateSize: Boolean) {
        val nextPosition = IntOffset(
            x = bounds.x.value.roundToInt(),
            y = bounds.y.value.roundToInt(),
        )
        anchoredPosition = nextPosition
        if (updateSize) {
            manualSize = DpSize(bounds.width, bounds.height)
        }
        dialogHolder[0]?.let { dialog ->
            if (updateSize) {
                val widthAwt = bounds.width.value.roundToInt().coerceAtLeast(1)
                val heightAwt = bounds.height.value.roundToInt().coerceAtLeast(1)
                if (dialog.width != widthAwt || dialog.height != heightAwt) {
                    dialog.setSize(widthAwt, heightAwt)
                }
            }
            if (dialog.x != nextPosition.x || dialog.y != nextPosition.y) {
                dialog.setLocation(nextPosition.x, nextPosition.y)
            }
        }
    }

    fun cancelDrag() {
        dragOutline.hide()
        dragCancelled = true
        dragMode = null
        keyboardResizeEdge = null
        initialDragBounds = null
    }

    fun commitKeyboardDrag() {
        val mode = dragMode
        val currentBounds = dragOutline.currentBounds
        dragOutline.hide()
        if (currentBounds != null) {
            applyBoundsToDialog(
                bounds = currentBounds,
                updateSize = mode == SecondaryDragMode.KeyboardResize,
            )
        }
        dragMode = null
        keyboardResizeEdge = null
        initialDragBounds = null
    }

    fun handlePreviewKeyEvent(event: KeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown) return false

        val activeDragMode = dragMode
        if (activeDragMode != null) {
            if (event.key == Key.Escape) {
                cancelDrag()
                return true
            }
            if (activeDragMode == SecondaryDragMode.KeyboardMove || activeDragMode == SecondaryDragMode.KeyboardResize) {
                if (event.key == Key.Enter || event.key == Key.NumPadEnter) {
                    commitKeyboardDrag()
                    return true
                }
                val step = if (event.isCtrlPressed) 1.dp else 8.dp
                val currentBounds = dragOutline.currentBounds ?: return false
                if (activeDragMode == SecondaryDragMode.KeyboardMove) {
                    val moved = when (event.key) {
                        Key.DirectionLeft -> moveWindowBounds(currentBounds, -step, 0.dp)
                        Key.DirectionRight -> moveWindowBounds(currentBounds, step, 0.dp)
                        Key.DirectionUp -> moveWindowBounds(currentBounds, 0.dp, -step)
                        Key.DirectionDown -> moveWindowBounds(currentBounds, 0.dp, step)
                        else -> return false
                    }
                    syncOutlineToBounds(moved)
                    return true
                } else {
                    val direction = when (event.key) {
                        Key.DirectionLeft -> WindowResizeEdge.West
                        Key.DirectionRight -> WindowResizeEdge.East
                        Key.DirectionUp -> WindowResizeEdge.North
                        Key.DirectionDown -> WindowResizeEdge.South
                        else -> return false
                    }
                    val targetEdge = combineKeyboardResizeEdge(keyboardResizeEdge, direction)
                    keyboardResizeEdge = targetEdge
                    val (deltaX, deltaY) = when (event.key) {
                        Key.DirectionLeft -> -step to 0.dp
                        Key.DirectionRight -> step to 0.dp
                        Key.DirectionUp -> 0.dp to -step
                        Key.DirectionDown -> 0.dp to step
                        else -> 0.dp to 0.dp
                    }
                    val resized = resizeWindowBounds(
                        initial = currentBounds,
                        edge = targetEdge,
                        deltaX = deltaX,
                        deltaY = deltaY,
                        minSize = minWindowSize,
                    )
                    syncOutlineToBounds(resized)
                    return true
                }
            }
            return false
        }

        if (event.isAltPressed && event.key == Key.Spacebar) {
            windowMenuOffset = IntOffset(0, barHeightPx)
            showWindowMenu = true
            return true
        }
        if (event.isAltPressed && event.key == Key.F4 && currentCloseEnabled) {
            currentOnDismiss()
            return true
        }
        if (!showWindowMenu && handleMnemonicKeyEvent(event, mnemonicRegistry, allowUnmodifiedKey = false)) {
            return true
        }
        return false
    }

    fun resolveTargetDialogSize(
        measuredAwt: IntSize,
        manual: DpSize?,
        preferredAwt: IntSize? = null,
        currentAwt: IntSize? = null,
    ): IntSize = when {
        manual != null -> IntSize(
            width = manual.width.value.roundToInt().coerceAtLeast(1),
            height = manual.height.value.roundToInt().coerceAtLeast(1),
        )

        measuredAwt.width > 0 && measuredAwt.height > 0 -> measuredAwt

        preferredAwt != null && preferredAwt.width > 0 && preferredAwt.height > 0 -> IntSize(
            width = preferredAwt.width.coerceAtLeast(minWidth.value.roundToInt().coerceAtLeast(1)),
            height = preferredAwt.height.coerceAtLeast(minHeight.value.roundToInt().coerceAtLeast(1)),
        )

        currentAwt != null && currentAwt.width > 0 && currentAwt.height > 0 -> currentAwt

        else -> IntSize(
            width = minWidth.value.roundToInt().coerceAtLeast(1),
            height = minHeight.value.roundToInt().coerceAtLeast(1),
        )
    }

    fun syncDialogSizeAndPosition(dialog: ComposeDialog) {
        // Read snapshot state directly inside SwingDialog's UpdateEffect so re-invocations
        // triggered before the parent recomposes never observe stale IntSize.Zero / null values.
        val currentManual = manualSize
        if (!dialog.isDisplayable) {
            // Pack directly against Compose's intrinsic preferredSize (without a full-screen
            // probe size) so the native window and Metal layer are created once at the final
            // content size, preventing both the initial white flash and macOS's bottom-up
            // layer resize animation.
            dialog.pack()
            val preferred = dialog.preferredSize
            val targetSize = resolveTargetDialogSize(
                measuredAwt = measuredContentSize,
                manual = currentManual,
                preferredAwt = IntSize(preferred.width, preferred.height),
            )
            if (dialog.width != targetSize.width || dialog.height != targetSize.height) {
                dialog.setSize(targetSize.width, targetSize.height)
                dialog.validate()
            }
            val centered = computeCenteredForOwner(
                owner = owner,
                windowSize = targetSize,
            )
            dialog.setLocation(centered.x, centered.y)
            anchoredPosition = centered
            return
        }

        val currentMeasured = measuredContentSize
        val currentAnchor = anchoredPosition
        val targetSize = resolveTargetDialogSize(
            measuredAwt = currentMeasured,
            manual = currentManual,
            currentAwt = IntSize(dialog.width, dialog.height),
        )
        if (dialog.width != targetSize.width || dialog.height != targetSize.height) {
            dialog.setSize(targetSize.width, targetSize.height)
            dialog.validate()
        }
        if (currentAnchor != null) {
            if (dialog.x != currentAnchor.x || dialog.y != currentAnchor.y) {
                dialog.setLocation(currentAnchor.x, currentAnchor.y)
            }
        } else {
            val centered = computeCenteredForOwner(
                owner = owner,
                windowSize = targetSize,
            )
            if (dialog.x != centered.x || dialog.y != centered.y) {
                dialog.setLocation(centered.x, centered.y)
            }
            if (currentMeasured.width > 0 && currentMeasured.height > 0) {
                anchoredPosition = centered
            }
        }
    }

    SwingDialog(
        visible = true,
        onPreviewKeyEvent = ::handlePreviewKeyEvent,
        onKeyEvent = { event -> currentOnKeyEvent?.invoke(event) ?: false },
        create = {
            val modality = if (modal) {
                Dialog.ModalityType.DOCUMENT_MODAL
            } else {
                Dialog.ModalityType.MODELESS
            }
            ComposeDialog(
                owner = owner,
                modalityType = modality,
                graphicsConfiguration = owner?.graphicsConfiguration,
            ).apply {
                configureUndecoratedTransparentSurface()
                isAlwaysOnTop = alwaysOnTop
                this.title = title
                dialogHolder[0] = this
            }
        },
        dispose = { dialog ->
            dialogHolder[0] = null
            dialog.dispose()
        },
        update = { dialog ->
            if (dialog.title != title) {
                dialog.title = title
            }
            if (dialog.isAlwaysOnTop != alwaysOnTop) {
                dialog.isAlwaysOnTop = alwaysOnTop
            }
            syncDialogSizeAndPosition(dialog)
        },
    ) {
        val currentDialog = window
        val dialogDensity = LocalDensity.current
        val isWindowFocused = rememberIsAwtWindowActive(
            window = currentDialog,
            onActiveLost = {
                if (dragMode == SecondaryDragMode.KeyboardMove || dragMode == SecondaryDragMode.KeyboardResize) {
                    cancelDrag()
                }
            },
        )

        DisposableEffect(currentDialog) {
            dragOutline.attachOwner(currentDialog)
            onDispose {
                dragOutline.hide()
            }
        }

        val effectiveActive = rememberModalFlashIsActive(
            baseActive = isActive && isWindowFocused,
            flashTrigger = modalFlashTrigger,
        )

        fun startPointerMove(): WindowBounds {
            val bounds = currentDialog.currentWindowBounds()
            initialDragBounds = bounds
            dragCancelled = false
            syncOutlineToBounds(bounds)
            dragMode = SecondaryDragMode.PointerMove
            return bounds
        }

        fun startPointerResize(): WindowBounds {
            val bounds = currentDialog.currentWindowBounds()
            initialDragBounds = bounds
            dragCancelled = false
            syncOutlineToBounds(bounds)
            dragMode = SecondaryDragMode.PointerResize
            return bounds
        }

        fun startKeyboardMode(mode: SecondaryDragMode) {
            val bounds = currentDialog.currentWindowBounds()
            initialDragBounds = bounds
            dragCancelled = false
            keyboardResizeEdge = null
            syncOutlineToBounds(bounds)
            dragMode = mode
        }

        val sizeGripComposable: (@Composable () -> Unit)? = if (resizable) {
            {
                var gripStartBounds by remember { mutableStateOf<WindowBounds?>(null) }
                var gripTotalDelta by remember { mutableStateOf(Offset.Zero) }
                val pointerScheme = Win9xTheme.pointerScheme
                SizeGrip(
                    modifier = Modifier.win9xPointerHoverIcon(pointerScheme.northWestSouthEastResize),
                    onDragStart = {
                        gripStartBounds = startPointerResize()
                        gripTotalDelta = Offset.Zero
                    },
                    onDrag = { delta ->
                        if (dragCancelled || dragMode != SecondaryDragMode.PointerResize) return@SizeGrip
                        val start = gripStartBounds ?: return@SizeGrip
                        gripTotalDelta += delta
                        val resized = with(dialogDensity) {
                            resizeWindowBounds(
                                initial = start,
                                edge = WindowResizeEdge.SouthEast,
                                deltaX = gripTotalDelta.x.toDp(),
                                deltaY = gripTotalDelta.y.toDp(),
                                minSize = minWindowSize,
                            )
                        }
                        syncOutlineToBounds(resized)
                    },
                    onDragEnd = {
                        val finalBounds = dragOutline.currentBounds
                        dragOutline.hide()
                        if (!dragCancelled && dragMode == SecondaryDragMode.PointerResize && finalBounds != null) {
                            applyBoundsToDialog(
                                bounds = finalBounds,
                                updateSize = true,
                            )
                        }
                        dragMode = null
                        initialDragBounds = null
                        gripStartBounds = null
                    },
                    onDragCancel = {
                        cancelDrag()
                        gripStartBounds = null
                    },
                )
            }
        } else {
            null
        }

        val currentManual = manualSize
        val windowChrome: @Composable (Modifier, Boolean) -> Unit = { windowModifier, fillHeight ->
            Window(
                modifier = windowModifier.windowResizeHandle(
                    enabled = resizable,
                    handleSize = 5.dp,
                    minSize = minWindowSize,
                    isCancelled = { dragCancelled || dragMode != SecondaryDragMode.PointerResize },
                    onResizeStart = { startPointerResize() },
                    onResizeUpdate = { bounds -> syncOutlineToBounds(bounds) },
                    onResizeEnd = { bounds ->
                        dragOutline.hide()
                        if (!dragCancelled && dragMode == SecondaryDragMode.PointerResize) {
                            applyBoundsToDialog(bounds, updateSize = true)
                        }
                        dragMode = null
                        initialDragBounds = null
                    },
                    onResizeCancel = { cancelDrag() },
                ),
                isActive = effectiveActive,
                sizeGrip = sizeGripComposable,
                fillContentHeight = fillHeight,
                minHeight = minHeight,
                titleBar = {
                    Box {
                        val colorScheme = Win9xTheme.colorScheme
                        val captionColor = if (effectiveActive) colorScheme.captionText else colorScheme.inactiveCaptionText
                        val captionStyle = if (style == WindowStyle.Palette) {
                            Win9xTheme.typography.caption.copy(
                                color = captionColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            )
                        } else {
                            Win9xTheme.typography.caption.copy(
                                color = captionColor,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        TitleBar(
                            isActive = effectiveActive,
                            style = style,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onPlaced { barHeightPx = it.size.height }
                                .win9xContextMenu(
                                    pass = PointerEventPass.Initial,
                                    onOpenContextMenu = { offset ->
                                        windowMenuOffset = offset
                                        showWindowMenu = true
                                    },
                                ),
                        ) {
                            Text(
                                text = title,
                                style = captionStyle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .weight(1f)
                                    .titleBarGestures(
                                        maximizable = false,
                                        canDrag = true,
                                        isCancelled = { dragCancelled || dragMode != SecondaryDragMode.PointerMove },
                                        onToggleMaximize = {},
                                        onMoveStart = { startPointerMove() },
                                        onMoveUpdate = { bounds -> syncOutlineToBounds(bounds) },
                                        onMoveEnd = { bounds ->
                                            dragOutline.hide()
                                            if (!dragCancelled && dragMode == SecondaryDragMode.PointerMove) {
                                                applyBoundsToDialog(bounds, updateSize = false)
                                            }
                                            dragMode = null
                                            initialDragBounds = null
                                        },
                                        onMoveCancel = { cancelDrag() },
                                    ),
                            )

                            WindowTitleBarButtons(
                                onCloseClick = { if (closeEnabled) currentOnDismiss() },
                                style = style,
                                closeEnabled = closeEnabled,
                                onHelpClick = onHelpRequested,
                            )
                        }

                        if (showWindowMenu) {
                            val items = resolveWindowSystemMenuItems(
                                style = style,
                                isMaximized = false,
                                resizable = resizable,
                                minimizable = false,
                                maximizable = false,
                                closeEnabled = closeEnabled,
                                supportsAlwaysOnTop = onAlwaysOnTopChange != null,
                            )
                            PopupMenu(
                                offset = windowMenuOffset,
                                onDismissRequested = { showWindowMenu = false },
                                menu = { menuState ->
                                    items.forEachIndexed { index, item ->
                                        if (item.action == WindowSystemMenuAction.Close && index > 0) {
                                            MenuItemDivider()
                                        }
                                        if (item.action == WindowSystemMenuAction.AlwaysOnTop) {
                                            MenuItemCheckBox(
                                                label = item.label,
                                                modifier = Modifier.menuItem(item.action),
                                                selected = menuState.selectedItem == item.action,
                                                checked = alwaysOnTop,
                                                enabled = item.enabled,
                                                onCheckChanged = { checked ->
                                                    showWindowMenu = false
                                                    onAlwaysOnTopChange?.invoke(checked)
                                                },
                                            )
                                        } else {
                                            MenuItemLabel(
                                                label = item.label,
                                                modifier = Modifier.menuItem(item.action),
                                                selected = menuState.selectedItem == item.action,
                                                enabled = item.enabled,
                                                isDefault = item.isDefault,
                                                shortcut = item.shortcut,
                                                onClick = {
                                                    showWindowMenu = false
                                                    when (item.action) {
                                                        WindowSystemMenuAction.Move -> {
                                                            startKeyboardMode(SecondaryDragMode.KeyboardMove)
                                                        }

                                                        WindowSystemMenuAction.Size -> {
                                                            startKeyboardMode(SecondaryDragMode.KeyboardResize)
                                                        }

                                                        WindowSystemMenuAction.Close -> {
                                                            if (closeEnabled) currentOnDismiss()
                                                        }

                                                        else -> Unit
                                                    }
                                                },
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }
                },
                content = content,
            )
        }

        CompositionLocalProvider(
            LocalAwtWindow provides currentDialog,
            LocalMnemonicRegistry provides mnemonicRegistry,
            LocalSecondaryWindowFillHeight provides (currentManual != null),
        ) {
            if (currentManual != null) {
                windowChrome(modifier.fillMaxSize(), true)
            } else {
                Box(
                    modifier = Modifier.wrapContentSize(
                        unbounded = true,
                        align = Alignment.TopStart,
                    ),
                ) {
                    windowChrome(
                        modifier
                            .widthIn(min = minWidth, max = maxWidth)
                            .width(IntrinsicSize.Max)
                            .onSizeChanged { newSize ->
                                if (newSize.width > 0 && newSize.height > 0) {
                                    measuredContentSize = IntSize(
                                        width = ceil(newSize.width / dialogDensity.density).toInt().coerceAtLeast(1),
                                        height = ceil(newSize.height / dialogDensity.density).toInt().coerceAtLeast(1),
                                    )
                                }
                            },
                        false,
                    )
                }
            }
        }
    }
}

private fun resolveOwnerScreenBounds(owner: AwtWindow?): IntRect {
    val config = owner?.graphicsConfiguration
        ?: GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice.defaultConfiguration
    val rawBounds = config.bounds
    val insets = Toolkit.getDefaultToolkit().getScreenInsets(config)
    return IntRect(
        left = rawBounds.x + insets.left,
        top = rawBounds.y + insets.top,
        right = rawBounds.x + rawBounds.width - insets.right,
        bottom = rawBounds.y + rawBounds.height - insets.bottom,
    )
}

private fun computeCenteredForOwner(
    owner: AwtWindow?,
    windowSize: IntSize,
): IntOffset {
    val screenBounds = resolveOwnerScreenBounds(owner)
    val ownerOrigin = if (owner != null && owner.isShowing) {
        IntOffset(owner.x, owner.y)
    } else {
        IntOffset(screenBounds.left, screenBounds.top)
    }
    val ownerSize = if (owner != null && owner.isShowing) {
        IntSize(owner.width, owner.height)
    } else {
        IntSize(screenBounds.width, screenBounds.height)
    }
    return computeCenteredWindowPosition(
        ownerOrigin = ownerOrigin,
        ownerSize = ownerSize,
        windowSize = windowSize,
        screenBounds = screenBounds,
    )
}
