package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.LayoutScopeMarker
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.modifier.modifierLocalConsumer
import androidx.compose.ui.modifier.modifierLocalOf
import androidx.compose.ui.modifier.modifierLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import nl.ncaj.theme.win9x.LocalDefaultTextColor
import nl.ncaj.theme.win9x.LocalWin9xSoundPlayer
import nl.ncaj.theme.win9x.Win9xSoundEvent
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.win9xPointerHoverIcon
import nl.ncaj.theme.win9x.keyToMnemonicChar
import nl.ncaj.theme.win9x.onHover
import nl.ncaj.theme.win9x.selectionBackground
import nl.ncaj.theme.win9x.vector.ArrowDown
import nl.ncaj.theme.win9x.vector.Checkmark
import nl.ncaj.theme.win9x.vector.Icons
import nl.ncaj.theme.win9x.vector.OptionButtonDot
import nl.ncaj.theme.win9x.windowBorder
import kotlin.math.max
import kotlin.time.Duration.Companion.milliseconds

internal const val CascadeHoverDelayMillis: Long = 400L

internal val LocalMenuDismiss = staticCompositionLocalOf<(() -> Unit)?> { null }
internal val LocalMenuLevelMetrics = compositionLocalOf { MenuLevelMetrics() }
internal val LocalMenuItemSelected = compositionLocalOf { false }
internal val ModifierLocalMenuItemRegistration = modifierLocalOf<MenuItemRegistrationHandle?> { null }

/**
 * Shared viewport geometry provided by [PopupMenu] hosts so [Menu] can flip cascading submenus
 * to the left when overflowing the right viewport edge and clamp them within vertical bounds
 * without shifting the anchored root menu out from under the cursor.
 */
internal class MenuViewportContext(
    viewportBounds: IntRect = IntRect.Zero,
    rootOriginInViewport: IntOffset = IntOffset.Zero,
) {
    var viewportBounds by mutableStateOf(viewportBounds)
    var rootOriginInViewport by mutableStateOf(rootOriginInViewport)
    var rootOffsetInPopup by mutableStateOf(IntOffset.Zero)
}

internal val LocalMenuViewportContext = compositionLocalOf<MenuViewportContext?> { null }
internal val LocalMenuPanelOffsetInRoot = compositionLocalOf { Offset.Zero }

/**
 * Optional host provided by desktop [PopupMenu] implementations to render each visible cascading
 * submenu in its own tightly-fitted native popup window instead of expanding the root popup window
 * across empty L-shaped dead space.
 */
internal fun interface MenuCascadeWindowHost {
    @Composable
    fun SubmenuWindow(
        key: Any,
        screenOriginPx: IntOffset,
        onMeasuredSize: (IntSize) -> Unit,
        content: @Composable () -> Unit,
    )
}

internal val LocalMenuCascadeWindowHost = compositionLocalOf<MenuCascadeWindowHost?> { null }

internal class MenuLevelMetrics {
    var maxShortcutWidthPx by mutableIntStateOf(0)
        private set

    fun reportShortcutWidth(widthPx: Int) {
        if (widthPx > maxShortcutWidthPx) {
            maxShortcutWidthPx = widthPx
        }
    }
}

internal data class MenuItemRegistrationHandle(
    val state: MenuState,
    val key: Any,
    val depth: Int,
    val menuKey: Any?,
    val cascadeMenuId: Any?,
)

internal data class MenuNavItem(
    val key: Any,
    val depth: Int,
    val enabled: Boolean,
    val menuKey: Any? = null,
    val cascadeMenuId: Any? = null,
    val mnemonic: Char? = null,
    val sortTopPx: Float = 0f,
    val boundsInMenu: Rect = Rect.Zero,
    val onActivate: () -> Unit = {},
)

internal data class MenuMnemonicMatch(
    val item: MenuNavItem,
    val activateImmediately: Boolean,
)

internal data class CascadeMenuPlacementInput(
    val key: Any,
    val depth: Int,
    val parentKey: Any?,
    val anchorTopPx: Int,
    val width: Int,
    val height: Int,
)

internal data class PlacedCascadeMenu(
    val key: Any,
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
)

internal data class MenuLayoutResult(
    val totalWidth: Int,
    val totalHeight: Int,
    val rootX: Int = 0,
    val rootY: Int = 0,
    val placedSubmenus: List<PlacedCascadeMenu>,
)

internal fun layoutCascadeMenus(
    rootWidth: Int,
    rootHeight: Int,
    submenus: List<CascadeMenuPlacementInput>,
    overlapPx: Int,
    viewportBounds: IntRect? = null,
    rootOriginInViewport: IntOffset = IntOffset.Zero,
): MenuLayoutResult {
    val hasViewport = viewportBounds != null && viewportBounds.width > 0 && viewportBounds.height > 0
    val rootOriginX = if (hasViewport) rootOriginInViewport.x else 0
    val rootOriginY = if (hasViewport) rootOriginInViewport.y else 0
    val placedInViewport = mutableListOf<PlacedCascadeMenu>()
    val byKey = mutableMapOf<Any, PlacedCascadeMenu>()
    val dirByKey = mutableMapOf<Any, Int>()

    for (submenu in submenus.sortedBy { it.depth }) {
        val parent = submenu.parentKey?.let { byKey[it] }
        val parentX = parent?.x ?: rootOriginX
        val parentY = parent?.y ?: rootOriginY
        val parentWidth = parent?.width ?: rootWidth
        val preferredDir = parent?.let { dirByKey[it.key] } ?: 1

        val rightX = parentX + parentWidth - overlapPx
        val leftX = parentX - submenu.width + overlapPx

        val (x, chosenDir) = if (viewportBounds == null || !hasViewport) {
            rightX.coerceAtLeast(0) to 1
        } else {
            val bounds = viewportBounds
            val maxX = (bounds.right - submenu.width).coerceAtLeast(bounds.left)
            if (preferredDir >= 0) {
                when {
                    rightX + submenu.width <= bounds.right -> rightX.coerceAtLeast(bounds.left) to 1
                    leftX >= bounds.left -> leftX to -1
                    else -> rightX.coerceIn(bounds.left, maxX) to -1
                }
            } else {
                when {
                    leftX >= bounds.left -> leftX to -1
                    rightX + submenu.width <= bounds.right -> rightX to 1
                    else -> leftX.coerceIn(bounds.left, maxX) to 1
                }
            }
        }

        val rawY = parentY + submenu.anchorTopPx
        val y = if (viewportBounds == null || !hasViewport) {
            rawY.coerceAtLeast(0)
        } else {
            val bounds = viewportBounds
            val maxY = (bounds.bottom - submenu.height).coerceAtLeast(bounds.top)
            rawY.coerceIn(bounds.top, maxY)
        }

        val entry = PlacedCascadeMenu(
            key = submenu.key,
            x = x,
            y = y,
            width = submenu.width,
            height = submenu.height,
        )
        placedInViewport.add(entry)
        byKey[submenu.key] = entry
        dirByKey[submenu.key] = chosenDir
    }

    if (!hasViewport) {
        val totalWidth = placedInViewport.fold(rootWidth) { acc, item -> max(acc, item.x + item.width) }
        val totalHeight = placedInViewport.fold(rootHeight) { acc, item -> max(acc, item.y + item.height) }
        return MenuLayoutResult(
            totalWidth = totalWidth,
            totalHeight = totalHeight,
            rootX = 0,
            rootY = 0,
            placedSubmenus = placedInViewport,
        )
    }

    var minX = rootOriginX
    var minY = rootOriginY
    var maxX = rootOriginX + rootWidth
    var maxY = rootOriginY + rootHeight
    for (item in placedInViewport) {
        if (item.x < minX) minX = item.x
        if (item.y < minY) minY = item.y
        if (item.x + item.width > maxX) maxX = item.x + item.width
        if (item.y + item.height > maxY) maxY = item.y + item.height
    }

    val translated = placedInViewport.map { item ->
        item.copy(x = item.x - minX, y = item.y - minY)
    }
    return MenuLayoutResult(
        totalWidth = maxX - minX,
        totalHeight = maxY - minY,
        rootX = rootOriginX - minX,
        rootY = rootOriginY - minY,
        placedSubmenus = translated,
    )
}

internal fun nextEnabledMenuItemKey(
    items: List<MenuNavItem>,
    currentKey: Any?,
    delta: Int,
): Any? {
    val enabledItems = items.filter { it.enabled }.sortedBy { it.sortTopPx }
    if (enabledItems.isEmpty()) return null
    val currentIndex = enabledItems.indexOfFirst { it.key == currentKey }
    if (currentIndex == -1) {
        return if (delta >= 0) enabledItems.first().key else enabledItems.last().key
    }
    val nextIndex = (currentIndex + delta).mod(enabledItems.size)
    return enabledItems[nextIndex].key
}

internal fun findMnemonicMatch(
    items: List<MenuNavItem>,
    currentKey: Any?,
    character: Char,
): MenuMnemonicMatch? {
    val matches = items
        .filter { it.enabled && it.mnemonic != null && it.mnemonic.equals(character, ignoreCase = true) }
        .sortedBy { it.sortTopPx }
    if (matches.isEmpty()) return null
    if (matches.size == 1) {
        return MenuMnemonicMatch(item = matches.first(), activateImmediately = true)
    }
    val currentIndex = matches.indexOfFirst { it.key == currentKey }
    val nextIndex = if (currentIndex == -1) 0 else (currentIndex + 1) % matches.size
    return MenuMnemonicMatch(item = matches[nextIndex], activateImmediately = false)
}

@Composable
fun MenuItemCascade(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    enabled: Boolean = true,
    mnemonic: Char? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    leadingIconSize: Dp = 15.dp,
    verticalPadding: Dp = 3.dp,
    onClick: () -> Unit = {},
) {
    val colorScheme = Win9xTheme.colorScheme
    val arrowPainter = rememberVectorPainter(Icons.ArrowDown)

    MenuItemLabel(
        modifier = modifier,
        interactionSource = interactionSource,
        label = label,
        enabled = enabled,
        mnemonic = mnemonic,
        dismissOnClick = false,
        leadingIcon = leadingIcon,
        leadingIconSize = leadingIconSize,
        verticalPadding = verticalPadding,
        trailingIcon = {
            val effectiveSelected = LocalMenuItemSelected.current
            if (!enabled && !effectiveSelected) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = arrowPainter,
                        contentDescription = null,
                        modifier = Modifier.offset(1.dp, 1.dp).rotate(-90f),
                        colorFilter = ColorFilter.tint(colorScheme.buttonHighlight),
                    )
                    Image(
                        painter = arrowPainter,
                        contentDescription = null,
                        modifier = Modifier.rotate(-90f),
                        colorFilter = ColorFilter.tint(colorScheme.grayText),
                    )
                }
            } else {
                Image(
                    painter = arrowPainter,
                    contentDescription = null,
                    modifier = Modifier.rotate(-90f),
                    colorFilter = ColorFilter.tint(
                        if (effectiveSelected) colorScheme.highlightText else colorScheme.menuText
                    ),
                )
            }
        },
        selected = selected,
        onClick = onClick,
    )
}

@Composable
fun MenuItemOptionButton(
    label: String,
    selected: Boolean,
    checked: Boolean,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    enabled: Boolean = true,
    mnemonic: Char? = null,
    shortcut: String? = null,
    onCheckChanged: (Boolean) -> Unit,
) {
    MenuItemLabel(
        label = label,
        modifier = modifier,
        enabled = enabled,
        mnemonic = mnemonic,
        shortcut = shortcut,
        interactionSource = interactionSource,
        leadingIcon = {
            if (checked) {
                val effectiveSelected = LocalMenuItemSelected.current
                Image(
                    painter = rememberVectorPainter(Icons.OptionButtonDot),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(
                        when {
                            effectiveSelected -> Win9xTheme.colorScheme.highlightText
                            enabled -> Win9xTheme.colorScheme.menuText
                            else -> Win9xTheme.colorScheme.grayText
                        }
                    ),
                )
            }
        },
        selected = selected,
        onClick = { onCheckChanged(!checked) },
    )
}

@Composable
fun MenuItemCheckBox(
    label: String,
    selected: Boolean,
    checked: Boolean,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    enabled: Boolean = true,
    mnemonic: Char? = null,
    shortcut: String? = null,
    onCheckChanged: (Boolean) -> Unit,
) {
    MenuItemLabel(
        label = label,
        modifier = modifier,
        enabled = enabled,
        mnemonic = mnemonic,
        shortcut = shortcut,
        interactionSource = interactionSource,
        leadingIcon = {
            if (checked) {
                val effectiveSelected = LocalMenuItemSelected.current
                Image(
                    painter = rememberVectorPainter(Icons.Checkmark),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(
                        when {
                            effectiveSelected -> Win9xTheme.colorScheme.highlightText
                            enabled -> Win9xTheme.colorScheme.menuText
                            else -> Win9xTheme.colorScheme.grayText
                        }
                    ),
                )
            }
        },
        selected = selected,
        onClick = { onCheckChanged(!checked) },
    )
}

@Composable
fun MenuItemLabel(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    enabled: Boolean = true,
    isDefault: Boolean = false,
    mnemonic: Char? = null,
    shortcut: String? = null,
    dismissOnClick: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    leadingIconSize: Dp = 15.dp,
    verticalPadding: Dp = 3.dp,
    trailingIcon: @Composable (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val dismissMenu = LocalMenuDismiss.current
    val levelMetrics = LocalMenuLevelMetrics.current
    val density = LocalDensity.current
    val soundPlayer = LocalWin9xSoundPlayer.current
    var registration by remember { mutableStateOf<MenuItemRegistrationHandle?>(null) }

    val currentOnClick by rememberUpdatedState(onClick)
    val currentDismiss by rememberUpdatedState(dismissMenu)
    val currentSoundPlayer by rememberUpdatedState(soundPlayer)

    val activate: () -> Unit = {
        if (enabled) {
            val reg = registration
            if (reg?.cascadeMenuId != null) {
                reg.state.openCascadeImmediately(
                    parentKey = reg.key,
                    depth = reg.depth,
                    cascadeMenuId = reg.cascadeMenuId,
                    selectFirstChild = false,
                )
            } else {
                currentSoundPlayer(Win9xSoundEvent.MenuCommand)
            }
            currentOnClick()
            if (dismissOnClick && reg?.cascadeMenuId == null) {
                currentDismiss?.invoke()
            }
        }
    }

    val currentRegistration = registration
    if (currentRegistration != null) {
        DisposableEffect(
            currentRegistration.state,
            currentRegistration.key,
            currentRegistration.depth,
            currentRegistration.menuKey,
            enabled,
            mnemonic,
            currentRegistration.cascadeMenuId,
        ) {
            currentRegistration.state.updateItemMetadata(
                key = currentRegistration.key,
                depth = currentRegistration.depth,
                menuKey = currentRegistration.menuKey,
                enabled = enabled,
                cascadeMenuId = currentRegistration.cascadeMenuId,
                mnemonic = mnemonic,
                onActivate = activate,
            )
            onDispose {
                currentRegistration.state.unregisterItem(currentRegistration.depth, currentRegistration.key)
            }
        }
    }

    val effectiveSelected = selected || (currentRegistration?.let { reg ->
        reg.state.isItemHighlighted(reg.key, reg.cascadeMenuId)
    } == true)

    val textStyle = TextDefaults.style(
        enabled = enabled,
        selected = effectiveSelected,
    ).let { base ->
        if (isDefault) base.copy(fontWeight = FontWeight.Bold) else base
    }

    CompositionLocalProvider(LocalMenuItemSelected provides effectiveSelected) {
        Row(
            modifier = modifier
                .modifierLocalConsumer {
                    registration = ModifierLocalMenuItemRegistration.current
                }
                .focusProperties { canFocus = false }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClick = activate,
                )
                .padding(horizontal = 1.dp, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(leadingIconSize),
                contentAlignment = Alignment.Center,
                content = { leadingIcon?.invoke() },
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                enabled = enabled,
                selected = effectiveSelected,
                mnemonic = mnemonic,
                style = textStyle,
            )
            Spacer(modifier = Modifier.weight(1f))
            val sharedShortcutMinWidth = with(density) { levelMetrics.maxShortcutWidthPx.toDp() }
            if (shortcut != null || levelMetrics.maxShortcutWidthPx > 0) {
                Spacer(modifier = Modifier.width(14.dp))
                Box(
                    modifier = Modifier.widthIn(min = sharedShortcutMinWidth),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (shortcut != null) {
                        Text(
                            text = shortcut,
                            enabled = enabled,
                            selected = effectiveSelected,
                            style = textStyle,
                            modifier = Modifier.onPlaced { coords ->
                                levelMetrics.reportShortcutWidth(coords.size.width)
                            },
                        )
                    }
                }
            }
            Box(
                modifier = Modifier.size(15.dp),
                contentAlignment = Alignment.Center,
                content = { trailingIcon?.invoke() },
            )
        }
    }
}

@Composable
fun MenuItemDivider() {
    HorizontalDivider(Modifier.fillMaxWidth().padding(vertical = 4.dp))
}

internal class CascadeMenuItem(
    val key: Any,
    var content: @Composable MenuScope.() -> Unit,
    val depth: Int = 0,
    val parentMenuKey: Any? = null,
    var parentItemKey: Any? = null,
    anchorTopPx: Int = 0,
    var isVisible: MutableState<Boolean> = mutableStateOf(false),
) {
    var anchorTopPx by mutableIntStateOf(anchorTopPx)
}

class MenuState internal constructor() {
    internal val cascadeMenus = mutableStateMapOf<Any, CascadeMenuItem>()
    internal val itemsByKey = mutableMapOf<Any, MenuNavItem>()
    internal var coroutineScope: CoroutineScope? = null
    private var pendingCascadeJob: Job? = null
    private var pendingSelectFirstChildMenuKey: Any? = null

    var selectedItem by mutableStateOf<Any?>(null)
        internal set

    val visibleMenus: List<Any>
        get() = cascadeMenus.values.filter { it.isVisible.value }.sortedBy { it.depth }.map { it.key }

    internal val activeDepth: Int
        get() = (cascadeMenus.values.filter { it.isVisible.value }.maxOfOrNull { it.depth + 1 }) ?: 0

    internal val activeMenuKey: Any?
        get() = cascadeMenus.values
            .filter { it.isVisible.value }
            .maxByOrNull { it.depth }
            ?.key

    internal fun isMenuVisible(menuKey: Any?): Boolean =
        menuKey == null || cascadeMenus[menuKey]?.isVisible?.value == true

    internal fun updateItemMetadata(
        key: Any,
        depth: Int,
        menuKey: Any?,
        enabled: Boolean,
        cascadeMenuId: Any?,
        mnemonic: Char?,
        onActivate: () -> Unit,
    ) {
        val existing = itemsByKey[key]
        itemsByKey[key] = MenuNavItem(
            key = key,
            depth = depth,
            enabled = enabled,
            menuKey = menuKey,
            cascadeMenuId = cascadeMenuId,
            mnemonic = mnemonic,
            sortTopPx = existing?.sortTopPx ?: 0f,
            boundsInMenu = existing?.boundsInMenu ?: Rect.Zero,
            onActivate = onActivate,
        )
        if (enabled && menuKey != null && pendingSelectFirstChildMenuKey == menuKey && isMenuVisible(menuKey)) {
            pendingSelectFirstChildMenuKey = null
            selectedItem = key
        }
    }

    internal fun updateItemBounds(
        key: Any,
        depth: Int,
        menuKey: Any?,
        sortTopPx: Float,
        boundsInMenu: Rect,
    ) {
        val existing = itemsByKey[key]
        if (existing != null) {
            itemsByKey[key] = existing.copy(
                menuKey = menuKey,
                sortTopPx = sortTopPx,
                boundsInMenu = boundsInMenu,
            )
        } else {
            itemsByKey[key] = MenuNavItem(
                key = key,
                depth = depth,
                enabled = true,
                menuKey = menuKey,
                sortTopPx = sortTopPx,
                boundsInMenu = boundsInMenu,
            )
        }
    }

    internal fun unregisterItem(depth: Int, key: Any) {
        val existing = itemsByKey[key]
        if (existing != null && existing.depth == depth) {
            itemsByKey.remove(key)
        }
    }

    internal fun itemsInMenu(menuKey: Any?): List<MenuNavItem> =
        itemsByKey.values.filter { it.menuKey == menuKey }.sortedBy { it.sortTopPx }

    internal fun isItemHighlighted(key: Any, cascadeMenuId: Any?): Boolean =
        selectedItem == key || (cascadeMenuId != null && cascadeMenus[cascadeMenuId]?.isVisible?.value == true)

    internal fun onItemHover(
        key: Any,
        hovered: Boolean,
        depth: Int,
        cascadeMenuId: Any?,
    ) {
        if (!hovered) {
            if (selectedItem == key && (cascadeMenuId == null || cascadeMenus[cascadeMenuId]?.isVisible?.value != true)) {
                selectedItem = null
            }
            return
        }

        pendingSelectFirstChildMenuKey = null
        selectedItem = key
        pendingCascadeJob?.cancel()
        pendingCascadeJob = null

        val scope = coroutineScope
        if (cascadeMenuId != null) {
            val targetMenu = cascadeMenus[cascadeMenuId] ?: return
            if (targetMenu.isVisible.value) return
            if (scope != null) {
                pendingCascadeJob = scope.launch {
                    delay(CascadeHoverDelayMillis.milliseconds)
                    closeSubmenusFromDepth(depth)
                    targetMenu.isVisible.value = true
                }
            } else {
                closeSubmenusFromDepth(depth)
                targetMenu.isVisible.value = true
            }
        } else {
            val hasOpenSubmenuAtOrBelow = cascadeMenus.values.any { it.depth >= depth && it.isVisible.value }
            if (hasOpenSubmenuAtOrBelow) {
                if (scope != null) {
                    pendingCascadeJob = scope.launch {
                        delay(CascadeHoverDelayMillis.milliseconds)
                        closeSubmenusFromDepth(depth)
                    }
                } else {
                    closeSubmenusFromDepth(depth)
                }
            }
        }
    }

    internal fun openCascadeImmediately(
        parentKey: Any,
        depth: Int,
        cascadeMenuId: Any,
        selectFirstChild: Boolean,
    ) {
        pendingCascadeJob?.cancel()
        pendingCascadeJob = null
        closeSubmenusFromDepth(depth)
        val submenu = cascadeMenus[cascadeMenuId] ?: return
        submenu.parentItemKey = parentKey
        submenu.isVisible.value = true
        if (selectFirstChild) {
            val firstChild = nextEnabledMenuItemKey(itemsInMenu(cascadeMenuId), currentKey = null, delta = 1)
            if (firstChild != null) {
                pendingSelectFirstChildMenuKey = null
                selectedItem = firstChild
            } else {
                pendingSelectFirstChildMenuKey = cascadeMenuId
                selectedItem = parentKey
            }
        } else {
            pendingSelectFirstChildMenuKey = null
            selectedItem = parentKey
        }
    }

    internal fun closeSubmenusFromDepth(minDepth: Int) {
        cascadeMenus.values
            .filter { it.depth >= minDepth && it.isVisible.value }
            .forEach {
                if (pendingSelectFirstChildMenuKey == it.key) {
                    pendingSelectFirstChildMenuKey = null
                }
                it.isVisible.value = false
            }
    }

    internal fun closeDeepestSubmenu(): Boolean {
        val deepest = cascadeMenus.values
            .filter { it.isVisible.value }
            .maxByOrNull { it.depth }
            ?: return false
        pendingCascadeJob?.cancel()
        pendingCascadeJob = null
        if (pendingSelectFirstChildMenuKey == deepest.key) {
            pendingSelectFirstChildMenuKey = null
        }
        deepest.isVisible.value = false
        selectedItem = deepest.parentItemKey
        return true
    }

    internal fun hitTestAndHover(positionInMenu: Offset) {
        val hit = itemsByKey.values
            .filter { isMenuVisible(it.menuKey) }
            .sortedByDescending { it.depth }
            .firstOrNull { it.boundsInMenu.contains(positionInMenu) }
        if (hit != null && hit.enabled) {
            onItemHover(hit.key, hovered = true, depth = hit.depth, cascadeMenuId = hit.cascadeMenuId)
        } else {
            selectedItem = null
        }
    }

    internal fun activateAtPosition(positionInMenu: Offset): Boolean {
        val hit = itemsByKey.values
            .filter { isMenuVisible(it.menuKey) }
            .sortedByDescending { it.depth }
            .firstOrNull { it.boundsInMenu.contains(positionInMenu) }
            ?: return false
        if (!hit.enabled) return false
        if (hit.cascadeMenuId != null) {
            openCascadeImmediately(hit.key, hit.depth, hit.cascadeMenuId, selectFirstChild = false)
            return false
        }
        hit.onActivate()
        return true
    }

    internal fun handleKeyEvent(
        event: KeyEvent,
        onDismissRequested: (() -> Unit)?,
        onMenuBarNavigate: ((Int) -> Unit)? = null,
    ): Boolean {
        if (event.type != KeyEventType.KeyDown) return false

        val depth = activeDepth
        val currentItems = itemsInMenu(activeMenuKey)
        val currentNavItem = currentItems.firstOrNull { it.key == selectedItem }

        when (event.key) {
            Key.DirectionDown -> {
                selectedItem = nextEnabledMenuItemKey(currentItems, selectedItem, delta = 1)
                return true
            }

            Key.DirectionUp -> {
                selectedItem = nextEnabledMenuItemKey(currentItems, selectedItem, delta = -1)
                return true
            }

            Key.DirectionRight -> {
                val cascadeId = currentNavItem?.cascadeMenuId
                if (currentNavItem != null && currentNavItem.enabled && cascadeId != null) {
                    openCascadeImmediately(
                        parentKey = currentNavItem.key,
                        depth = depth,
                        cascadeMenuId = cascadeId,
                        selectFirstChild = true,
                    )
                    return true
                }
                if (onMenuBarNavigate != null) {
                    onMenuBarNavigate(1)
                    return true
                }
                return false
            }

            Key.DirectionLeft -> {
                if (closeDeepestSubmenu()) {
                    return true
                }
                if (onMenuBarNavigate != null) {
                    onMenuBarNavigate(-1)
                    return true
                }
                return false
            }

            Key.Enter, Key.NumPadEnter -> {
                if (currentNavItem != null && currentNavItem.enabled) {
                    val cascadeId = currentNavItem.cascadeMenuId
                    if (cascadeId != null) {
                        openCascadeImmediately(
                            parentKey = currentNavItem.key,
                            depth = depth,
                            cascadeMenuId = cascadeId,
                            selectFirstChild = true,
                        )
                    } else {
                        currentNavItem.onActivate()
                    }
                    return true
                }
                return false
            }

            Key.Escape -> {
                if (!closeDeepestSubmenu()) {
                    onDismissRequested?.invoke()
                }
                return true
            }

            Key.AltLeft, Key.AltRight -> {
                if (onMenuBarNavigate != null) {
                    onDismissRequested?.invoke()
                    return true
                }
                return false
            }

            Key.F10 -> {
                if (onMenuBarNavigate != null &&
                    !event.isShiftPressed &&
                    !event.isCtrlPressed &&
                    !event.isAltPressed &&
                    !event.isMetaPressed
                ) {
                    onDismissRequested?.invoke()
                    return true
                }
                return false
            }

            else -> {
                if (!event.isCtrlPressed && !event.isMetaPressed) {
                    val typedChar = event.utf16CodePoint
                        .takeIf { it > 0 }
                        ?.toChar()
                        ?.takeIf { it.isLetterOrDigit() }
                        ?: keyToMnemonicChar(event.key)
                    if (typedChar != null) {
                        val match = findMnemonicMatch(currentItems, selectedItem, typedChar)
                        if (match != null) {
                            selectedItem = match.item.key
                            if (match.activateImmediately) {
                                val cascadeId = match.item.cascadeMenuId
                                if (cascadeId != null) {
                                    openCascadeImmediately(
                                        parentKey = match.item.key,
                                        depth = depth,
                                        cascadeMenuId = cascadeId,
                                        selectFirstChild = true,
                                    )
                                } else {
                                    match.item.onActivate()
                                }
                            }
                            return true
                        }
                    }
                }
                return false
            }
        }
    }
}

@LayoutScopeMarker
class MenuScope internal constructor(
    private val state: MenuState,
    private val depth: Int = 0,
    private val parentMenuKey: Any? = null,
) {
    internal val cascadeMenus = mutableListOf<CascadeMenuItem>()

    fun cascadeMenu(
        key: Any,
        content: @Composable MenuScope.() -> Unit,
    ) {
        val existing = state.cascadeMenus[key]
        val item = if (existing != null && existing.depth == depth && existing.parentMenuKey == parentMenuKey) {
            existing.content = content
            existing
        } else {
            CascadeMenuItem(
                key = key,
                content = content,
                depth = depth,
                parentMenuKey = parentMenuKey,
            ).also { state.cascadeMenus[key] = it }
        }
        cascadeMenus.add(item)
    }

    fun Modifier.menuItem(
        key: Any,
        enabled: Boolean = true,
        cascadeMenuId: Any? = null,
    ): Modifier = composed {
        val selected = state.isItemHighlighted(key, cascadeMenuId)
        val panelOffsetInRoot = LocalMenuPanelOffsetInRoot.current
        val handle = remember(state, key, depth, parentMenuKey, cascadeMenuId) {
            MenuItemRegistrationHandle(state, key, depth, parentMenuKey, cascadeMenuId)
        }

        DisposableEffect(state, key, depth, cascadeMenuId) {
            if (cascadeMenuId != null) {
                state.cascadeMenus[cascadeMenuId]?.parentItemKey = key
            }
            onDispose { }
        }

        modifierLocalProvider(ModifierLocalMenuItemRegistration) { handle }
            .selectionBackground(selected)
            .onPlaced { layoutCoordinates ->
                val positionInParent = layoutCoordinates.positionInParent()
                if (cascadeMenuId != null) {
                    state.cascadeMenus[cascadeMenuId]?.let { cascade ->
                        cascade.anchorTopPx = positionInParent.y.toInt()
                        cascade.parentItemKey = key
                    }
                }
                state.updateItemBounds(
                    key = key,
                    depth = depth,
                    menuKey = parentMenuKey,
                    sortTopPx = positionInParent.y,
                    boundsInMenu = layoutCoordinates.boundsInRoot().translate(panelOffsetInRoot),
                )
            }
            .onGloballyPositioned { layoutCoordinates ->
                state.updateItemBounds(
                    key = key,
                    depth = depth,
                    menuKey = parentMenuKey,
                    sortTopPx = layoutCoordinates.positionInParent().y,
                    boundsInMenu = layoutCoordinates.boundsInRoot().translate(panelOffsetInRoot),
                )
            }
            .onHover(enabled) { hovered ->
                state.onItemHover(key, hovered, depth, cascadeMenuId)
            }
    }
}

@Composable
fun Menu(
    modifier: Modifier = Modifier,
    state: MenuState = remember { MenuState() },
    onDismissRequested: (() -> Unit)? = null,
    onMenuBarNavigate: ((Int) -> Unit)? = null,
    requestFocusOnAppear: Boolean = false,
    leadingBanner: (@Composable () -> Unit)? = null,
    content: @Composable MenuScope.(MenuState) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val soundPlayer = LocalWin9xSoundPlayer.current
    val currentOnDismiss by rememberUpdatedState(onDismissRequested)
    val currentOnMenuBarNavigate by rememberUpdatedState(onMenuBarNavigate)
    val currentSoundPlayer by rememberUpdatedState(soundPlayer)

    state.coroutineScope = coroutineScope
    val rootScope = remember(state, content) { MenuScope(state = state, depth = 0, parentMenuKey = null) }

    if (requestFocusOnAppear) {
        LaunchedEffect(focusRequester) {
            focusRequester.requestFocus()
        }
        LaunchedEffect(state) {
            currentSoundPlayer(Win9xSoundEvent.MenuPopup)
        }
    }

    var previousVisibleMenus by remember(state) { mutableStateOf(state.visibleMenus.toSet()) }
    LaunchedEffect(state, state.visibleMenus.toList()) {
        val currentVisible = state.visibleMenus.toSet()
        val newlyOpened = currentVisible - previousVisibleMenus
        previousVisibleMenus = currentVisible
        if (newlyOpened.isNotEmpty()) {
            currentSoundPlayer(Win9xSoundEvent.MenuPopup)
        }
    }

    val pointerScheme = Win9xTheme.pointerScheme
    val viewportContext = LocalMenuViewportContext.current
    val cascadeWindowHost = LocalMenuCascadeWindowHost.current
    val density = LocalDensity.current
    var rootMeasuredSize by remember(state) { mutableStateOf(IntSize.Zero) }
    val externalSubmenuSizes = remember(state) { mutableStateMapOf<Any, IntSize>() }

    CompositionLocalProvider(LocalMenuDismiss provides currentOnDismiss) {
        Layout(
            modifier = Modifier
                .win9xPointerHoverIcon(pointerScheme.arrow)
                .then(modifier)
                .then(
                    if (requestFocusOnAppear) {
                        Modifier
                            .focusRequester(focusRequester)
                            .focusable()
                    } else {
                        Modifier
                    }
                )
                .onPreviewKeyEvent { event ->
                    state.handleKeyEvent(
                        event = event,
                        onDismissRequested = currentOnDismiss,
                        onMenuBarNavigate = currentOnMenuBarNavigate,
                    )
                },
            content = {
                rootScope.cascadeMenus.clear()
                key(state) {
                    MenuContent(leadingBanner = leadingBanner) {
                        rootScope.content(state)
                    }
                }

                if (cascadeWindowHost == null) {
                    val pendingSubmenus = ArrayDeque<CascadeMenuItem>()
                    pendingSubmenus.addAll(rootScope.cascadeMenus)

                    while (pendingSubmenus.isNotEmpty()) {
                        val current = pendingSubmenus.removeFirst()

                        val childScope = MenuScope(
                            state = state,
                            depth = current.depth + 1,
                            parentMenuKey = current.key,
                        )
                        key(state, current.key) {
                            MenuContent(Modifier.layoutId(current.key)) {
                                current.content(childScope)
                            }
                        }

                        pendingSubmenus.addAll(childScope.cascadeMenus)
                    }
                }
            },
            measurePolicy = { measurables, constraints ->
                val overlapPx = 4.dp.roundToPx()
                val rootMenu = measurables.first().measure(constraints)
                val nextRootSize = IntSize(rootMenu.width, rootMenu.height)
                if (rootMeasuredSize != nextRootSize) {
                    rootMeasuredSize = nextRootSize
                }
                if (cascadeWindowHost != null) {
                    if (viewportContext != null && viewportContext.rootOffsetInPopup != IntOffset.Zero) {
                        viewportContext.rootOffsetInPopup = IntOffset.Zero
                    }
                    return@Layout layout(rootMenu.width, rootMenu.height) {
                        rootMenu.place(0, 0)
                    }
                }

                val visibleSubmenus = state.cascadeMenus.values.filter { it.isVisible.value }
                if (visibleSubmenus.isEmpty()) {
                    if (viewportContext != null && viewportContext.rootOffsetInPopup != IntOffset.Zero) {
                        viewportContext.rootOffsetInPopup = IntOffset.Zero
                    }
                    return@Layout layout(rootMenu.width, rootMenu.height) {
                        rootMenu.place(0, 0)
                    }
                }

                val visibleKeys = visibleSubmenus.map { it.key }.toSet()
                val measuredSubmenus = measurables.drop(1)
                    .filter { it.layoutId in visibleKeys }
                    .associate { it.layoutId to it.measure(constraints) }

                val placementInputs = visibleSubmenus.mapNotNull { submenu ->
                    val placeable = measuredSubmenus[submenu.key] ?: return@mapNotNull null
                    CascadeMenuPlacementInput(
                        key = submenu.key,
                        depth = submenu.depth,
                        parentKey = submenu.parentMenuKey,
                        anchorTopPx = submenu.anchorTopPx,
                        width = placeable.width,
                        height = placeable.height,
                    )
                }

                val layoutResult = layoutCascadeMenus(
                    rootWidth = rootMenu.width,
                    rootHeight = rootMenu.height,
                    submenus = placementInputs,
                    overlapPx = overlapPx,
                    viewportBounds = viewportContext?.viewportBounds,
                    rootOriginInViewport = viewportContext?.rootOriginInViewport ?: IntOffset.Zero,
                )

                val nextRootOffset = IntOffset(layoutResult.rootX, layoutResult.rootY)
                if (viewportContext != null && viewportContext.rootOffsetInPopup != nextRootOffset) {
                    viewportContext.rootOffsetInPopup = nextRootOffset
                }

                layout(layoutResult.totalWidth, layoutResult.totalHeight) {
                    rootMenu.place(layoutResult.rootX, layoutResult.rootY)
                    for (placed in layoutResult.placedSubmenus) {
                        measuredSubmenus[placed.key]?.place(placed.x, placed.y)
                    }
                }
            },
        )

        if (cascadeWindowHost != null) {
            val overlapPx = with(density) { 4.dp.roundToPx() }
            val visibleSubmenus = state.cascadeMenus.values
                .filter { it.isVisible.value }
                .sortedBy { it.depth }
            if (visibleSubmenus.isNotEmpty() && rootMeasuredSize != IntSize.Zero) {
                val placementInputs = visibleSubmenus.map { submenu ->
                    val measured = externalSubmenuSizes[submenu.key]
                    CascadeMenuPlacementInput(
                        key = submenu.key,
                        depth = submenu.depth,
                        parentKey = submenu.parentMenuKey,
                        anchorTopPx = submenu.anchorTopPx,
                        width = measured?.width ?: 1,
                        height = measured?.height ?: 1,
                    )
                }
                val layoutResult = layoutCascadeMenus(
                    rootWidth = rootMeasuredSize.width,
                    rootHeight = rootMeasuredSize.height,
                    submenus = placementInputs,
                    overlapPx = overlapPx,
                    viewportBounds = viewportContext?.viewportBounds,
                    rootOriginInViewport = viewportContext?.rootOriginInViewport ?: IntOffset.Zero,
                )
                val rootOrigin = viewportContext?.rootOriginInViewport ?: IntOffset.Zero
                visibleSubmenus.forEach { submenu ->
                    val placed = layoutResult.placedSubmenus.firstOrNull { it.key == submenu.key }
                    val offsetFromRoot = if (placed != null) {
                        IntOffset(placed.x - layoutResult.rootX, placed.y - layoutResult.rootY)
                    } else {
                        IntOffset(rootMeasuredSize.width - overlapPx, submenu.anchorTopPx)
                    }
                    val screenOriginPx = rootOrigin + offsetFromRoot
                    key(state, submenu.key) {
                        cascadeWindowHost.SubmenuWindow(
                            key = submenu.key,
                            screenOriginPx = screenOriginPx,
                            onMeasuredSize = { size ->
                                if (externalSubmenuSizes[submenu.key] != size) {
                                    externalSubmenuSizes[submenu.key] = size
                                }
                            },
                        ) {
                            val childScope = remember(state, submenu.key, submenu.depth) {
                                MenuScope(
                                    state = state,
                                    depth = submenu.depth + 1,
                                    parentMenuKey = submenu.key,
                                )
                            }
                            childScope.cascadeMenus.clear()
                            CompositionLocalProvider(
                                LocalMenuPanelOffsetInRoot provides Offset(
                                    offsetFromRoot.x.toFloat(),
                                    offsetFromRoot.y.toFloat(),
                                ),
                            ) {
                                MenuContent {
                                    submenu.content(childScope)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuContent(
    modifier: Modifier = Modifier,
    leadingBanner: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colorScheme = Win9xTheme.colorScheme
    val metrics = remember { MenuLevelMetrics() }
    CompositionLocalProvider(
        LocalMenuLevelMetrics provides metrics,
        LocalDefaultTextColor provides colorScheme.menuText,
    ) {
        if (leadingBanner != null) {
            Row(
                modifier = modifier
                    .height(IntrinsicSize.Min)
                    .width(IntrinsicSize.Max)
                    .background(colorScheme.menu)
                    .windowBorder()
                    .padding(Win9xTheme.borderWidthDp),
            ) {
                Box(modifier = Modifier.fillMaxHeight()) {
                    leadingBanner()
                }
                Column(
                    modifier = Modifier.width(IntrinsicSize.Max),
                    content = content,
                )
            }
        } else {
            Column(
                modifier = modifier
                    .width(IntrinsicSize.Max)
                    .background(colorScheme.menu)
                    .windowBorder()
                    .padding(Win9xTheme.borderWidthDp),
                content = content,
            )
        }
    }
}
