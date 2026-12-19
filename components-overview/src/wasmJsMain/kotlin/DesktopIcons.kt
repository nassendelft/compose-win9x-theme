import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.controls.MenuItemCascade
import nl.ncaj.theme.win9x.controls.MenuItemCheckBox
import nl.ncaj.theme.win9x.controls.MenuItemDivider
import nl.ncaj.theme.win9x.controls.MenuItemLabel
import nl.ncaj.theme.win9x.controls.PopupMenu
import nl.ncaj.theme.win9x.controls.Text
import nl.ncaj.theme.win9x.drawFocusDash
import nl.ncaj.theme.win9x.win9xContextMenu
import kotlin.math.max
import kotlin.math.min
import kotlin.time.TimeMark
import kotlin.time.TimeSource

internal val DesktopIconCellWidth: Dp = 78.dp
internal val DesktopIconCellHeight: Dp = 76.dp
internal val DesktopIconPadding: Dp = 8.dp

@Immutable
internal data class DesktopIconEntry(
    val id: String,
    val label: String,
    val description: String,
    val icon: @Composable () -> Unit,
    val onOpen: () -> Unit,
)

internal class DesktopIconGridState {
    val customPositions = mutableStateMapOf<String, DpOffset>()
    var selectedIds by mutableStateOf<Set<String>>(emptySet())
    var focusedId by mutableStateOf<String?>(null)
    var autoArrange by mutableStateOf(true)
    var sortByName by mutableStateOf(false)

    fun clearSelection() {
        selectedIds = emptySet()
        focusedId = null
    }

    fun selectSingle(id: String) {
        selectedIds = setOf(id)
        focusedId = id
    }

    fun toggleSelection(id: String) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
        focusedId = id
    }

    fun resetPositions() {
        customPositions.clear()
    }
}

@Composable
internal fun rememberDesktopIconGridState(): DesktopIconGridState = remember {
    DesktopIconGridState()
}

private fun gridSlotPosition(
    index: Int,
    containerHeight: Dp,
): DpOffset {
    val usableHeight = (containerHeight - DesktopIconPadding * 2).coerceAtLeast(DesktopIconCellHeight)
    val rowsPerColumn = (usableHeight / DesktopIconCellHeight).toInt().coerceAtLeast(1)
    val col = index / rowsPerColumn
    val row = index % rowsPerColumn
    return DpOffset(
        x = DesktopIconPadding + DesktopIconCellWidth * col,
        y = DesktopIconPadding + DesktopIconCellHeight * row,
    )
}

@Composable
internal fun DesktopIconSurface(
    icons: List<DesktopIconEntry>,
    state: DesktopIconGridState,
    onDesktopActivated: () -> Unit,
    onNewNotepad: () -> Unit,
    onNewMdi: () -> Unit,
    onCascadeWindows: () -> Unit,
    onTileHorizontally: () -> Unit,
    onTileVertically: () -> Unit,
    onOpenDisplayProperties: () -> Unit,
    onShowIconProperties: (DesktopIconEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val orderedIcons = remember(icons, state.sortByName) {
        if (state.sortByName) icons.sortedBy { it.label.lowercase() } else icons
    }
    val density = LocalDensity.current
    val focusRequester = remember { FocusRequester() }
    val currentOnDesktopActivated by rememberUpdatedState(onDesktopActivated)
    val currentOrderedIcons by rememberUpdatedState(orderedIcons)

    var desktopMenuOffset by remember { mutableStateOf<IntOffset?>(null) }
    var iconMenuState by remember { mutableStateOf<Pair<DesktopIconEntry, IntOffset>?>(null) }
    var marqueeRect by remember { mutableStateOf<Rect?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val list = currentOrderedIcons
                if (list.isEmpty()) return@onKeyEvent false
                val currentIdx = list.indexOfFirst { it.id == state.focusedId }
                when (event.key) {
                    Key.DirectionDown, Key.DirectionRight -> {
                        val next = if (currentIdx < 0) 0 else (currentIdx + 1).coerceAtMost(list.lastIndex)
                        state.selectSingle(list[next].id)
                        true
                    }

                    Key.DirectionUp, Key.DirectionLeft -> {
                        val next = if (currentIdx < 0) list.lastIndex else (currentIdx - 1).coerceAtLeast(0)
                        state.selectSingle(list[next].id)
                        true
                    }

                    Key.Enter, Key.NumPadEnter -> {
                        val target = list.firstOrNull { it.id == state.focusedId }
                            ?: list.firstOrNull { it.id in state.selectedIds }
                        if (target != null) {
                            target.onOpen()
                            true
                        } else {
                            false
                        }
                    }

                    Key.Escape -> {
                        if (state.selectedIds.isNotEmpty()) {
                            state.clearSelection()
                            true
                        } else {
                            false
                        }
                    }

                    else -> false
                }
            }
            .win9xContextMenu(
                onSecondaryPress = {
                    currentOnDesktopActivated()
                    runCatching { focusRequester.requestFocus() }
                },
                onOpenContextMenu = { offset ->
                    iconMenuState = null
                    desktopMenuOffset = offset
                },
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    if (!currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
                    currentOnDesktopActivated()
                    runCatching { focusRequester.requestFocus() }
                    state.clearSelection()
                    val startPos = down.position
                    var dragging = false
                    val pointerId = down.id
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            val dx = change.position.x - startPos.x
                            val dy = change.position.y - startPos.y
                            if (!dragging && (dx * dx + dy * dy) > 16f) {
                                dragging = true
                            }
                            if (dragging) {
                                change.consume()
                                val rect = Rect(
                                    left = min(startPos.x, change.position.x),
                                    top = min(startPos.y, change.position.y),
                                    right = max(startPos.x, change.position.x),
                                    bottom = max(startPos.y, change.position.y),
                                )
                                marqueeRect = rect
                                val containerHeightDp = with(density) { size.height.toDp() }
                                val cellWPx = with(density) { DesktopIconCellWidth.toPx() }
                                val cellHPx = with(density) { DesktopIconCellHeight.toPx() }
                                val hits = linkedSetOf<String>()
                                currentOrderedIcons.forEachIndexed { idx, entry ->
                                    val posDp = if (state.autoArrange) {
                                        gridSlotPosition(idx, containerHeightDp)
                                    } else {
                                        state.customPositions[entry.id] ?: gridSlotPosition(idx, containerHeightDp)
                                    }
                                    val leftPx = with(density) { posDp.x.toPx() }
                                    val topPx = with(density) { posDp.y.toPx() }
                                    val iconRect = Rect(leftPx, topPx, leftPx + cellWPx, topPx + cellHPx)
                                    if (iconRect.overlaps(rect)) {
                                        hits.add(entry.id)
                                    }
                                }
                                state.selectedIds = hits
                                state.focusedId = hits.lastOrNull()
                            }
                            if (!change.pressed) break
                        }
                    } finally {
                        marqueeRect = null
                    }
                }
            },
    ) {
        val containerWidth = maxWidth
        val containerHeight = maxHeight

        orderedIcons.forEachIndexed { index, entry ->
            key(entry.id) {
                val basePos = if (state.autoArrange) {
                    gridSlotPosition(index, containerHeight)
                } else {
                    state.customPositions[entry.id] ?: gridSlotPosition(index, containerHeight)
                }
                val clampedPos = DpOffset(
                    x = basePos.x.coerceIn(0.dp, (containerWidth - DesktopIconCellWidth).coerceAtLeast(0.dp)),
                    y = basePos.y.coerceIn(0.dp, (containerHeight - DesktopIconCellHeight).coerceAtLeast(0.dp)),
                )
                DesktopShortcutIcon(
                    entry = entry,
                    position = clampedPos,
                    selected = entry.id in state.selectedIds,
                    focused = state.focusedId == entry.id,
                    onSelect = { ctrlHeld ->
                        currentOnDesktopActivated()
                        runCatching { focusRequester.requestFocus() }
                        if (ctrlHeld) {
                            state.toggleSelection(entry.id)
                        } else {
                            state.selectSingle(entry.id)
                        }
                    },
                    onOpen = {
                        state.selectSingle(entry.id)
                        entry.onOpen()
                    },
                    onDragDelta = { deltaPx ->
                        state.autoArrange = false
                        val currentPos = state.customPositions[entry.id] ?: clampedPos
                        val nextX = (currentPos.x + with(density) { deltaPx.x.toDp() })
                            .coerceIn(0.dp, (containerWidth - DesktopIconCellWidth).coerceAtLeast(0.dp))
                        val nextY = (currentPos.y + with(density) { deltaPx.y.toDp() })
                            .coerceIn(0.dp, (containerHeight - DesktopIconCellHeight).coerceAtLeast(0.dp))
                        state.customPositions[entry.id] = DpOffset(nextX, nextY)
                    },
                    onContextMenu = { localOffset ->
                        currentOnDesktopActivated()
                        state.selectSingle(entry.id)
                        desktopMenuOffset = null
                        val originX = with(density) { clampedPos.x.roundToPx() }
                        val originY = with(density) { clampedPos.y.roundToPx() }
                        iconMenuState = entry to IntOffset(originX + localOffset.x, originY + localOffset.y)
                    },
                )
            }
        }

        val activeMarquee = marqueeRect
        if (activeMarquee != null) {
            val strokeColor = if (Win9xTheme.colorScheme.desktop.luminance() > 0.55f) {
                Color.Black
            } else {
                Color.White
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    color = strokeColor,
                    topLeft = Offset(activeMarquee.left, activeMarquee.top),
                    size = Size(activeMarquee.width, activeMarquee.height),
                    style = Stroke(
                        width = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 2f)),
                    ),
                )
            }
        }

        val activeDesktopMenuOffset = desktopMenuOffset
        if (activeDesktopMenuOffset != null) {
            PopupMenu(
                offset = activeDesktopMenuOffset,
                onDismissRequested = { desktopMenuOffset = null },
                menu = { menuState ->
                    cascadeMenu("desktop_arrange") {
                        MenuItemCheckBox(
                            label = "by Name",
                            mnemonic = 'N',
                            modifier = Modifier.menuItem("arrange_name"),
                            selected = menuState.selectedItem == "arrange_name",
                            checked = state.sortByName,
                            onCheckChanged = { checked ->
                                state.sortByName = checked
                                state.resetPositions()
                            },
                        )
                        MenuItemDivider()
                        MenuItemCheckBox(
                            label = "Auto Arrange",
                            mnemonic = 'A',
                            modifier = Modifier.menuItem("arrange_auto"),
                            selected = menuState.selectedItem == "arrange_auto",
                            checked = state.autoArrange,
                            onCheckChanged = { checked ->
                                state.autoArrange = checked
                                if (checked) state.resetPositions()
                            },
                        )
                    }
                    cascadeMenu("desktop_new") {
                        MenuItemLabel(
                            label = "Text Document",
                            mnemonic = 'T',
                            modifier = Modifier.menuItem("new_text_doc"),
                            selected = menuState.selectedItem == "new_text_doc",
                            onClick = onNewNotepad,
                        )
                        MenuItemLabel(
                            label = "MDI Workspace",
                            mnemonic = 'M',
                            modifier = Modifier.menuItem("new_mdi"),
                            selected = menuState.selectedItem == "new_mdi",
                            onClick = onNewMdi,
                        )
                    }

                    MenuItemCascade(
                        label = "Arrange Icons",
                        mnemonic = 'I',
                        modifier = Modifier.menuItem("desktop_arrange_item", cascadeMenuId = "desktop_arrange"),
                        selected = menuState.selectedItem == "desktop_arrange_item",
                    )
                    MenuItemLabel(
                        label = "Line up Icons",
                        mnemonic = 'u',
                        modifier = Modifier.menuItem("desktop_lineup"),
                        selected = menuState.selectedItem == "desktop_lineup",
                        onClick = { state.resetPositions() },
                    )
                    MenuItemLabel(
                        label = "Refresh",
                        mnemonic = 'e',
                        modifier = Modifier.menuItem("desktop_refresh"),
                        selected = menuState.selectedItem == "desktop_refresh",
                        onClick = { state.clearSelection() },
                    )
                    MenuItemDivider()
                    MenuItemCascade(
                        label = "New",
                        mnemonic = 'w',
                        modifier = Modifier.menuItem("desktop_new_item", cascadeMenuId = "desktop_new"),
                        selected = menuState.selectedItem == "desktop_new_item",
                    )
                    MenuItemDivider()
                    MenuItemLabel(
                        label = "Cascade Windows",
                        mnemonic = 'C',
                        modifier = Modifier.menuItem("desktop_cascade"),
                        selected = menuState.selectedItem == "desktop_cascade",
                        onClick = onCascadeWindows,
                    )
                    MenuItemLabel(
                        label = "Tile Windows Horizontally",
                        mnemonic = 'H',
                        modifier = Modifier.menuItem("desktop_tile_h"),
                        selected = menuState.selectedItem == "desktop_tile_h",
                        onClick = onTileHorizontally,
                    )
                    MenuItemLabel(
                        label = "Tile Windows Vertically",
                        mnemonic = 'V',
                        modifier = Modifier.menuItem("desktop_tile_v"),
                        selected = menuState.selectedItem == "desktop_tile_v",
                        onClick = onTileVertically,
                    )
                    MenuItemDivider()
                    MenuItemLabel(
                        label = "Properties",
                        mnemonic = 'R',
                        modifier = Modifier.menuItem("desktop_properties"),
                        selected = menuState.selectedItem == "desktop_properties",
                        onClick = onOpenDisplayProperties,
                    )
                },
            )
        }

        val activeIconMenu = iconMenuState
        if (activeIconMenu != null) {
            val (entry, offset) = activeIconMenu
            PopupMenu(
                offset = offset,
                onDismissRequested = { iconMenuState = null },
                menu = { menuState ->
                    MenuItemLabel(
                        label = "Open",
                        mnemonic = 'O',
                        isDefault = true,
                        modifier = Modifier.menuItem("icon_open"),
                        selected = menuState.selectedItem == "icon_open",
                        onClick = { entry.onOpen() },
                    )
                    MenuItemDivider()
                    MenuItemLabel(
                        label = "Properties",
                        mnemonic = 'R',
                        modifier = Modifier.menuItem("icon_props"),
                        selected = menuState.selectedItem == "icon_props",
                        onClick = { onShowIconProperties(entry) },
                    )
                },
            )
        }
    }
}

@Composable
private fun DesktopShortcutIcon(
    entry: DesktopIconEntry,
    position: DpOffset,
    selected: Boolean,
    focused: Boolean,
    onSelect: (ctrlHeld: Boolean) -> Unit,
    onOpen: () -> Unit,
    onDragDelta: (Offset) -> Unit,
    onContextMenu: (IntOffset) -> Unit,
) {
    val colorScheme = Win9xTheme.colorScheme
    val doubleTapTimeoutMillis = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnOpen by rememberUpdatedState(onOpen)
    val currentOnDragDelta by rememberUpdatedState(onDragDelta)
    val currentOnContextMenu by rememberUpdatedState(onContextMenu)
    var lastClickMark by remember { mutableStateOf<TimeMark?>(null) }

    val lightDesktop = colorScheme.desktop.luminance() > 0.55f
    val unselectedTextColor = if (lightDesktop) Color.Black else Color.White

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .offset(x = position.x, y = position.y)
            .width(DesktopIconCellWidth)
            .semantics {
                role = Role.Button
                this.selected = selected
            }
            .win9xContextMenu(
                onSecondaryPress = { currentOnSelect(false) },
                onOpenContextMenu = { offset -> currentOnContextMenu(offset) },
            )
            .pointerInput(entry.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    if (!currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
                    val ctrlHeld = currentEvent.keyboardModifiers.isCtrlPressed
                    down.consume()
                    val startPos = down.position
                    var dragging = false
                    var lastPos = startPos
                    val pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        val dx = change.position.x - startPos.x
                        val dy = change.position.y - startPos.y
                        if (!dragging && (dx * dx + dy * dy) > 16f) {
                            dragging = true
                            currentOnSelect(false)
                        }
                        if (dragging) {
                            val step = change.position - lastPos
                            if (step != Offset.Zero) {
                                currentOnDragDelta(step)
                            }
                            change.consume()
                        }
                        lastPos = change.position
                        if (!change.pressed) break
                    }
                    if (!dragging) {
                        val now = TimeSource.Monotonic.markNow()
                        val prev = lastClickMark
                        if (!ctrlHeld && prev != null && prev.elapsedNow().inWholeMilliseconds <= doubleTapTimeoutMillis) {
                            lastClickMark = null
                            currentOnOpen()
                        } else {
                            lastClickMark = now
                            currentOnSelect(ctrlHeld)
                        }
                    } else {
                        lastClickMark = null
                    }
                }
            }
            .padding(horizontal = 2.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .then(
                    if (selected) {
                        Modifier.background(colorScheme.highlight.copy(alpha = 0.28f))
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            entry.icon()
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .then(
                    if (selected) {
                        Modifier.background(colorScheme.highlight)
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (focused) {
                        Modifier.drawFocusDash(
                            focused = true,
                            color = if (selected) Color(0xFFFFFF00) else unselectedTextColor,
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 3.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (!selected && !lightDesktop) {
                Text(
                    text = entry.label,
                    style = Win9xTheme.typography.default.copy(
                        color = Color.Black.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.offset(x = 1.dp, y = 1.dp),
                )
            }
            Text(
                text = entry.label,
                style = Win9xTheme.typography.default.copy(
                    color = if (selected) colorScheme.highlightText else unselectedTextColor,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
