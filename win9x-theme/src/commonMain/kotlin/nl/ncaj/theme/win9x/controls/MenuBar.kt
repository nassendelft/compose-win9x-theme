package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.LayoutScopeMarker
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.LocalDefaultTextColor
import nl.ncaj.theme.win9x.LocalWin9xSoundPlayer
import nl.ncaj.theme.win9x.RegisterMnemonic
import nl.ncaj.theme.win9x.Win9xSoundEvent
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.keyToMnemonicChar
import nl.ncaj.theme.win9x.onHover
import nl.ncaj.theme.win9x.selectionBackground
import kotlin.math.roundToInt
import kotlin.time.TimeMark
import kotlin.time.TimeSource

internal const val MenuDismissReopenGuardMillis: Long = 200L

internal class MenuBarHostController {
    private val toggleHandlers = mutableStateListOf<() -> Boolean>()

    fun register(handler: () -> Boolean): () -> Unit {
        toggleHandlers.add(handler)
        return { toggleHandlers.remove(handler) }
    }

    fun toggleMenuBar(): Boolean = toggleHandlers.lastOrNull()?.invoke() ?: false
}

internal val LocalMenuBarHostController = staticCompositionLocalOf<MenuBarHostController?> { null }

internal fun nextEnabledMenuBarTitleIndex(
    enabledIndices: List<Int>,
    currentIndex: Int?,
    delta: Int,
): Int? {
    if (enabledIndices.isEmpty()) return null
    val position = enabledIndices.indexOf(currentIndex)
    if (position == -1) {
        return if (delta >= 0) enabledIndices.first() else enabledIndices.last()
    }
    return enabledIndices[(position + delta).mod(enabledIndices.size)]
}

internal data class MenuBarEntry(
    val title: String,
    val mnemonic: Char? = null,
    val enabled: Boolean = true,
    val content: @Composable MenuScope.(MenuState) -> Unit,
)

@Stable
class MenuBarState {
    var activeIndex by mutableStateOf<Int?>(null)
        internal set

    var isMenuOpen by mutableStateOf(false)
        internal set

    private var lastDismissMark: TimeMark? = null
    private var lastDismissedIndex: Int? = null

    fun openMenu(index: Int) {
        activeIndex = index
        isMenuOpen = true
        lastDismissMark = null
        lastDismissedIndex = null
    }

    fun enterMenuBarMode(index: Int) {
        activeIndex = index
        isMenuOpen = false
    }

    fun closeMenu(recordDismiss: Boolean = false) {
        if (recordDismiss && isMenuOpen) {
            lastDismissMark = TimeSource.Monotonic.markNow()
            lastDismissedIndex = activeIndex
        }
        isMenuOpen = false
        activeIndex = null
    }

    internal fun wasJustDismissed(index: Int): Boolean {
        val mark = lastDismissMark ?: return false
        return lastDismissedIndex == index &&
            mark.elapsedNow().inWholeMilliseconds <= MenuDismissReopenGuardMillis
    }

    internal fun toggleMenuBarMode(enabledIndices: List<Int>): Boolean {
        if (enabledIndices.isEmpty()) return false
        if (activeIndex != null) {
            closeMenu()
        } else {
            enterMenuBarMode(enabledIndices.first())
        }
        return true
    }

    internal fun navigateTitle(
        enabledIndices: List<Int>,
        delta: Int,
        openDropdown: Boolean,
    ): Boolean {
        val next = nextEnabledMenuBarTitleIndex(enabledIndices, activeIndex, delta) ?: return false
        activeIndex = next
        isMenuOpen = openDropdown
        return true
    }
}

@Composable
fun rememberMenuBarState(): MenuBarState = remember { MenuBarState() }

@LayoutScopeMarker
class MenuBarScope internal constructor() {
    internal val entries = mutableListOf<MenuBarEntry>()

    fun menu(
        title: String,
        mnemonic: Char? = null,
        enabled: Boolean = true,
        content: @Composable MenuScope.(MenuState) -> Unit,
    ) {
        entries.add(
            MenuBarEntry(
                title = title,
                mnemonic = mnemonic,
                enabled = enabled,
                content = content,
            )
        )
    }
}

@Composable
fun MenuBar(
    modifier: Modifier = Modifier,
    state: MenuBarState = rememberMenuBarState(),
    mdiState: MdiState? = null,
    onMdiChildClose: ((Any) -> Unit)? = null,
    mdiChildIcon: (@Composable (MdiChildWindowState) -> Unit)? = null,
    content: MenuBarScope.() -> Unit,
) {
    val scope = MenuBarScope().apply(content)
    val entries = scope.entries.toList()
    val enabledIndices = entries.mapIndexedNotNull { index, entry -> if (entry.enabled) index else null }
    val currentEnabledIndices by rememberUpdatedState(enabledIndices)
    val currentEntries by rememberUpdatedState(entries)

    val maximizedChild = mdiState?.maximizedChild
    var mdiSystemMenuOpen by remember(maximizedChild?.id) { mutableStateOf(false) }

    val titleBounds = remember { mutableMapOf<Int, Rect>() }
    var barHeightPx by remember { mutableIntStateOf(0) }
    val focusRequester = remember { FocusRequester() }
    val activeMenuState = remember(state.activeIndex) { MenuState() }
    val currentActiveMenuState by rememberUpdatedState(activeMenuState)
    val hostController = LocalMenuBarHostController.current

    if (hostController != null) {
        DisposableEffect(hostController, state) {
            val unregister = hostController.register {
                state.toggleMenuBarMode(currentEnabledIndices)
            }
            onDispose(unregister)
        }
    }

    entries.forEachIndexed { index, entry ->
        RegisterMnemonic(mnemonic = entry.mnemonic, enabled = entry.enabled) {
            state.openMenu(index)
        }
    }

    LaunchedEffect(state.activeIndex, state.isMenuOpen) {
        if (state.isMenuOpen) {
            mdiSystemMenuOpen = false
        }
        if (state.activeIndex != null && !state.isMenuOpen) {
            focusRequester.requestFocus()
        }
    }

    fun handleMenuBarKeyEvent(event: KeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        val currentIndex = state.activeIndex ?: return false
        if (state.isMenuOpen) return false

        return when (event.key) {
            Key.DirectionLeft -> state.navigateTitle(currentEnabledIndices, delta = -1, openDropdown = false)
            Key.DirectionRight -> state.navigateTitle(currentEnabledIndices, delta = 1, openDropdown = false)
            Key.DirectionDown, Key.Enter, Key.NumPadEnter, Key.Spacebar -> {
                state.openMenu(currentIndex)
                true
            }

            Key.Escape -> {
                state.closeMenu()
                true
            }

            Key.F10 -> {
                if (!event.isShiftPressed && !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed) {
                    state.closeMenu()
                    true
                } else {
                    false
                }
            }

            else -> {
                if (!event.isCtrlPressed && !event.isMetaPressed) {
                    val typed = event.utf16CodePoint
                        .takeIf { it > 0 }
                        ?.toChar()
                        ?.takeIf { it.isLetterOrDigit() }
                        ?: keyToMnemonicChar(event.key)
                    if (typed != null) {
                        val matchedIndex = currentEntries.indexOfFirst { entry ->
                            entry.enabled && entry.mnemonic != null && entry.mnemonic.equals(typed, ignoreCase = true)
                        }
                        if (matchedIndex != -1) {
                            state.openMenu(matchedIndex)
                            return true
                        }
                    }
                }
                false
            }
        }
    }

    val colorScheme = Win9xTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colorScheme.menu)
            .focusRequester(focusRequester)
            .focusable(enabled = state.activeIndex != null && !state.isMenuOpen)
            .onPreviewKeyEvent(::handleMenuBarKeyEvent),
    ) {
        CompositionLocalProvider(LocalDefaultTextColor provides colorScheme.menuText) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onPlaced { barHeightPx = it.size.height }
                .pointerInput(state) {
                    awaitPointerEventScope {
                        while (true) {
                            val downEvent = awaitPointerEvent(PointerEventPass.Main)
                            if (downEvent.type != PointerEventType.Press) continue
                            val downChange = downEvent.changes.firstOrNull { it.pressed && !it.isConsumed } ?: continue
                            val isTouch = downEvent.changes.any { it.type == PointerType.Touch }
                            if (!isTouch && !downEvent.buttons.isPrimaryPressed) continue

                            val hitIndex = findHitMenuTitleIndex(
                                position = downChange.position,
                                titleBounds = titleBounds,
                                entries = currentEntries,
                            ) ?: continue

                            downChange.consume()
                            val pointerId = downChange.id

                            if ((state.isMenuOpen && state.activeIndex == hitIndex) || state.wasJustDismissed(hitIndex)) {
                                state.closeMenu()
                                continue
                            }

                            state.openMenu(hitIndex)
                            var draggedIntoMenu = false
                            var lastMenuPos: Offset? = null

                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                val pos = change.position

                                val hoveredTitle = findHitMenuTitleIndex(
                                    position = pos,
                                    titleBounds = titleBounds,
                                    entries = currentEntries,
                                )

                                if (hoveredTitle != null && hoveredTitle != state.activeIndex) {
                                    state.openMenu(hoveredTitle)
                                    draggedIntoMenu = false
                                    lastMenuPos = null
                                } else if (pos.y > barHeightPx.toFloat()) {
                                    val openIdx = state.activeIndex
                                    val titleLeft = openIdx?.let { titleBounds[it]?.left } ?: 0f
                                    val posInMenu = Offset(pos.x - titleLeft, pos.y - barHeightPx.toFloat())
                                    draggedIntoMenu = true
                                    lastMenuPos = posInMenu
                                    currentActiveMenuState.hitTestAndHover(posInMenu)
                                }

                                change.consume()
                                if (!change.pressed) {
                                    if (draggedIntoMenu && lastMenuPos != null) {
                                        val activated = currentActiveMenuState.activateAtPosition(lastMenuPos)
                                        if (!activated && currentActiveMenuState.visibleMenus.isEmpty()) {
                                            state.closeMenu()
                                        }
                                    }
                                    break
                                }
                            }
                        }
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (maximizedChild != null) {
                val closeMaximized = {
                    if (maximizedChild.closeEnabled) {
                        onMdiChildClose?.invoke(maximizedChild.id) ?: mdiState.close(maximizedChild.id)
                    }
                }
                Box(modifier = Modifier.padding(start = 2.dp, end = 4.dp)) {
                    MdiIconTriggerSlot(
                        onClick = {
                            state.closeMenu()
                            mdiSystemMenuOpen = !mdiSystemMenuOpen
                        },
                        onDoubleClick = {
                            mdiSystemMenuOpen = false
                            closeMaximized()
                        },
                        icon = {
                            if (mdiChildIcon != null) {
                                mdiChildIcon(maximizedChild)
                            } else {
                                MdiDefaultDocumentMiniIcon()
                            }
                        },
                    )
                }
            }
            entries.forEachIndexed { index, entry ->
                val isTitleSelected = state.activeIndex == index
                Box(
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInParent()
                            titleBounds[index] = Rect(
                                left = pos.x,
                                top = pos.y,
                                right = pos.x + coords.size.width.toFloat(),
                                bottom = pos.y + coords.size.height.toFloat(),
                            )
                        }
                        .selectionBackground(isTitleSelected)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .onHover(entry.enabled) { hovered ->
                            // Do not highlight titles on passive hover while closed;
                            // switch menus on hover only when a menu on the bar is already open.
                            if (hovered && state.isMenuOpen && state.activeIndex != index) {
                                state.openMenu(index)
                            }
                        },
                ) {
                    Text(
                        text = entry.title,
                        enabled = entry.enabled,
                        selected = isTitleSelected,
                        mnemonic = entry.mnemonic,
                    )
                }
            }
            val soundPlayer = LocalWin9xSoundPlayer.current
            if (maximizedChild != null) {
                Spacer(Modifier.weight(1f))
                MdiMenuBarMergedControls(
                    child = maximizedChild,
                    onMinimize = {
                        mdiSystemMenuOpen = false
                        mdiState.minimize(maximizedChild.id)
                        soundPlayer(Win9xSoundEvent.Minimize)
                    },
                    onRestore = {
                        mdiSystemMenuOpen = false
                        mdiState.restore(maximizedChild.id)
                        soundPlayer(Win9xSoundEvent.RestoreDown)
                    },
                    onClose = {
                        mdiSystemMenuOpen = false
                        if (maximizedChild.closeEnabled) {
                            onMdiChildClose?.invoke(maximizedChild.id) ?: mdiState.close(maximizedChild.id)
                        }
                    },
                )
            }
        }
        }

        if (mdiSystemMenuOpen && maximizedChild != null) {
            val soundPlayer = LocalWin9xSoundPlayer.current
            Box {
                MdiChildSystemPopupMenu(
                    child = maximizedChild,
                    offset = IntOffset.Zero,
                    onDismiss = { mdiSystemMenuOpen = false },
                    onRestore = {
                        mdiState.restore(maximizedChild.id)
                        soundPlayer(Win9xSoundEvent.RestoreDown)
                    },
                    onMinimize = {
                        mdiState.minimize(maximizedChild.id)
                        soundPlayer(Win9xSoundEvent.Minimize)
                    },
                    onMaximize = {
                        mdiState.maximize(maximizedChild.id)
                        soundPlayer(Win9xSoundEvent.Maximize)
                    },
                    onClose = {
                        if (maximizedChild.closeEnabled) {
                            onMdiChildClose?.invoke(maximizedChild.id) ?: mdiState.close(maximizedChild.id)
                        }
                    },
                )
            }
        }

        val openIndex = state.activeIndex
        if (state.isMenuOpen && openIndex != null && openIndex in entries.indices) {
            val openEntry = entries[openIndex]
            val offsetX = (titleBounds[openIndex]?.left ?: 0f).roundToInt()
            Box {
                PopupMenu(
                    offset = IntOffset(offsetX, 0),
                    onDismissRequested = { state.closeMenu(recordDismiss = true) },
                    menuState = activeMenuState,
                    onMenuBarNavigate = { delta ->
                        state.navigateTitle(currentEnabledIndices, delta = delta, openDropdown = true)
                    },
                    menu = openEntry.content,
                )
            }
        }
    }
}

private fun findHitMenuTitleIndex(
    position: Offset,
    titleBounds: Map<Int, Rect>,
    entries: List<MenuBarEntry>,
): Int? = titleBounds.entries
    .firstOrNull { (index, rect) ->
        index in entries.indices && entries[index].enabled && rect.contains(position)
    }?.key
