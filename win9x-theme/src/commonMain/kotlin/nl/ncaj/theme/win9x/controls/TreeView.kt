package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.DashedHorizontalLine
import nl.ncaj.theme.win9x.DashedVerticalLine
import nl.ncaj.theme.win9x.LocalDefaultTextColor
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.drawDashFocus
import nl.ncaj.theme.win9x.resolveFocusDashColor
import nl.ncaj.theme.win9x.sunkenBorder
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Hoisted state for [TreeView], tracking expanded nodes and persistent selection independently
 * from Compose focus.
 */
@Stable
class TreeViewState(
    initialExpandedKeys: Set<Any> = emptySet(),
    initialSelectedKey: Any? = null,
    val defaultExpanded: Boolean = true,
) {
    private var expandedKeysSet by mutableStateOf(initialExpandedKeys)
    private var collapsedKeysSet by mutableStateOf<Set<Any>>(emptySet())

    var selectedKey: Any? by mutableStateOf(initialSelectedKey)
        private set

    var focusedKey: Any? by mutableStateOf(initialSelectedKey)
        private set

    fun isExpanded(key: Any): Boolean =
        if (defaultExpanded) key !in collapsedKeysSet else key in expandedKeysSet

    fun isSelected(key: Any): Boolean = selectedKey == key

    fun expand(key: Any) {
        if (defaultExpanded) {
            collapsedKeysSet = collapsedKeysSet - key
        } else {
            expandedKeysSet = expandedKeysSet + key
        }
    }

    fun collapse(key: Any) {
        if (defaultExpanded) {
            collapsedKeysSet = collapsedKeysSet + key
        } else {
            expandedKeysSet = expandedKeysSet - key
        }
    }

    fun toggleExpanded(key: Any) {
        if (isExpanded(key)) collapse(key) else expand(key)
    }

    fun select(key: Any?) {
        selectedKey = key
        focusedKey = key
    }

    internal fun ensureFocusedKey(key: Any) {
        if (focusedKey == null) {
            focusedKey = key
        }
    }
}

@Composable
fun rememberTreeViewState(
    initialExpandedKeys: Set<Any> = emptySet(),
    initialSelectedKey: Any? = null,
    defaultExpanded: Boolean = true,
): TreeViewState = remember(defaultExpanded) {
    TreeViewState(
        initialExpandedKeys = initialExpandedKeys,
        initialSelectedKey = initialSelectedKey,
        defaultExpanded = defaultExpanded,
    )
}

internal data class TreeViewNode(
    val key: Any,
    val label: String,
    val enabled: Boolean,
    val depth: Int,
    val parentKey: Any?,
    val isLastSibling: Boolean,
    val ancestorLineDepths: List<Int>,
    val hasChildren: Boolean,
    val content: @Composable () -> Unit,
)

internal data class TreeViewRowContext(
    val key: Any,
    val selected: Boolean,
    val focused: Boolean,
    val isTreeFocused: Boolean,
    val enabled: Boolean,
    val onSelect: () -> Unit,
    val onDoubleClick: () -> Unit,
)

internal val LocalTreeViewRowContext = compositionLocalOf<TreeViewRowContext?> { null }

internal class TreeViewEntry(
    val key: Any,
    val label: String,
    val enabled: Boolean,
    val children: (TreeViewScope.() -> Unit)?,
    val content: @Composable () -> Unit,
)

class TreeViewScope internal constructor() {
    internal val entries = mutableListOf<TreeViewEntry>()

    fun item(
        key: Any,
        children: (TreeViewScope.() -> Unit)? = null,
        label: String = key.toString(),
        enabled: Boolean = true,
        content: @Composable () -> Unit,
    ) {
        entries.add(
            TreeViewEntry(
                key = key,
                label = label,
                enabled = enabled,
                children = children,
                content = content,
            ),
        )
    }
}

internal fun flattenTreeNodes(
    rootScope: TreeViewScope,
    isExpanded: (Any) -> Boolean,
): List<TreeViewNode> {
    val result = mutableListOf<TreeViewNode>()

    fun visit(
        entries: List<TreeViewEntry>,
        depth: Int,
        parentKey: Any?,
        ancestorLines: List<Int>,
    ) {
        entries.forEachIndexed { index, entry ->
            val isLastSibling = index == entries.lastIndex
            val hasChildren = entry.children != null
            result.add(
                TreeViewNode(
                    key = entry.key,
                    label = entry.label,
                    enabled = entry.enabled,
                    depth = depth,
                    parentKey = parentKey,
                    isLastSibling = isLastSibling,
                    ancestorLineDepths = ancestorLines,
                    hasChildren = hasChildren,
                    content = entry.content,
                ),
            )
            val childrenBlock = entry.children
            if (childrenBlock != null && isExpanded(entry.key)) {
                val childScope = TreeViewScope().apply(childrenBlock)
                val nextAncestors = if (depth > 0 && !isLastSibling) {
                    ancestorLines + (depth - 1)
                } else {
                    ancestorLines
                }
                visit(
                    entries = childScope.entries,
                    depth = depth + 1,
                    parentKey = entry.key,
                    ancestorLines = nextAncestors,
                )
            }
        }
    }

    visit(
        entries = rootScope.entries,
        depth = 0,
        parentKey = null,
        ancestorLines = emptyList(),
    )
    return result
}

internal sealed interface TreeNavigationAction {
    data class Select(val key: Any) : TreeNavigationAction
    data class Expand(val key: Any) : TreeNavigationAction
    data class Collapse(val key: Any) : TreeNavigationAction
    data class Activate(val key: Any) : TreeNavigationAction
}

internal fun resolveTreeNavigationAction(
    key: Key,
    visibleNodes: List<TreeViewNode>,
    selectedKey: Any?,
    isExpanded: (Any) -> Boolean,
    collapsable: Boolean,
): TreeNavigationAction? {
    if (visibleNodes.isEmpty()) return null
    val currentIndex = visibleNodes.indexOfFirst { it.key == selectedKey }

    fun nextEnabled(from: Int, delta: Int): TreeViewNode? {
        var idx = from
        while (true) {
            idx += delta
            if (idx !in visibleNodes.indices) return null
            if (visibleNodes[idx].enabled) return visibleNodes[idx]
        }
    }

    return when (key) {
        Key.DirectionDown -> {
            val target = if (currentIndex == -1) {
                visibleNodes.firstOrNull { it.enabled }
            } else {
                nextEnabled(currentIndex, delta = 1)
            }
            target?.let { TreeNavigationAction.Select(it.key) }
        }

        Key.DirectionUp -> {
            val target = if (currentIndex == -1) {
                visibleNodes.lastOrNull { it.enabled }
            } else {
                nextEnabled(currentIndex, delta = -1)
            }
            target?.let { TreeNavigationAction.Select(it.key) }
        }

        Key.MoveHome -> visibleNodes.firstOrNull { it.enabled }?.let { TreeNavigationAction.Select(it.key) }
        Key.MoveEnd -> visibleNodes.lastOrNull { it.enabled }?.let { TreeNavigationAction.Select(it.key) }

        Key.DirectionRight -> {
            val current = visibleNodes.getOrNull(currentIndex) ?: return null
            if (!current.hasChildren) return null
            if (collapsable && !isExpanded(current.key)) {
                TreeNavigationAction.Expand(current.key)
            } else {
                val firstEnabledChild = visibleNodes
                    .drop(currentIndex + 1)
                    .takeWhile { it.depth > current.depth }
                    .firstOrNull { it.enabled }
                firstEnabledChild?.let { TreeNavigationAction.Select(it.key) }
            }
        }

        Key.DirectionLeft -> {
            val current = visibleNodes.getOrNull(currentIndex) ?: return null
            if (collapsable && current.hasChildren && isExpanded(current.key)) {
                TreeNavigationAction.Collapse(current.key)
            } else {
                var parentKey = current.parentKey
                while (parentKey != null) {
                    val parentNode = visibleNodes.firstOrNull { it.key == parentKey }
                    if (parentNode != null && parentNode.enabled) {
                        return TreeNavigationAction.Select(parentNode.key)
                    }
                    parentKey = parentNode?.parentKey
                }
                null
            }
        }

        Key.Enter, Key.NumPadEnter -> {
            val current = visibleNodes.getOrNull(currentIndex) ?: return null
            if (!current.enabled) return null
            TreeNavigationAction.Activate(current.key)
        }

        else -> null
    }
}

/**
 * Row item inside a [TreeView] displaying an optional [leadingIcon] and [label].
 *
 * When placed inside [TreeView], selection and focus visuals automatically bind to the tree's
 * [TreeViewState] so selection persists when focus moves away from the tree.
 */
@Composable
fun TreeViewItem(
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    selected: Boolean? = null,
    focused: Boolean? = null,
    isTreeFocused: Boolean? = null,
    onClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
) {
    val rowContext = LocalTreeViewRowContext.current
    val resolvedEnabled = enabled && (rowContext?.enabled ?: true)
    val resolvedSelected = selected ?: (rowContext?.selected ?: false)
    val resolvedFocused = focused ?: (rowContext?.focused ?: false)
    val resolvedTreeFocused = isTreeFocused ?: (rowContext?.isTreeFocused ?: true)
    val doubleTapTimeoutMillis = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val colorScheme = Win9xTheme.colorScheme

    val labelBackground = when {
        !resolvedEnabled || !resolvedSelected -> Color.Transparent
        resolvedTreeFocused -> colorScheme.highlight
        else -> colorScheme.buttonFace
    }
    val useSelectedTextColor = resolvedEnabled && resolvedSelected && resolvedTreeFocused

    val dashColor = resolveFocusDashColor(
        color = Color.Unspecified,
        onSelection = resolvedSelected,
        colorScheme = colorScheme,
    )

    Row(
        modifier = modifier
            .then(
                if (resolvedEnabled && (onClick != null || onDoubleClick != null || rowContext != null)) {
                    Modifier.pointerInput(
                        resolvedEnabled,
                        rowContext,
                        onClick,
                        onDoubleClick,
                        doubleTapTimeoutMillis,
                    ) {
                        var lastPressMark: TimeMark? = null
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                if (event.type != PointerEventType.Press) continue
                                if (!event.buttons.isPrimaryPressed) continue
                                val change = event.changes.firstOrNull { it.pressed && !it.isConsumed } ?: continue
                                change.consume()

                                val now = TimeSource.Monotonic.markNow()
                                val previous = lastPressMark
                                rowContext?.onSelect?.invoke()
                                onClick?.invoke()
                                if (previous != null && previous.elapsedNow().inWholeMilliseconds <= doubleTapTimeoutMillis) {
                                    lastPressMark = null
                                    rowContext?.onDoubleClick?.invoke()
                                    onDoubleClick?.invoke()
                                } else {
                                    lastPressMark = now
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingIcon?.let {
            Box(
                modifier = Modifier.size(17.dp),
                content = { it.invoke() },
                contentAlignment = Alignment.Center,
            )
            Spacer(Modifier.width(4.dp))
        }

        val itemTextColor = if (resolvedEnabled && resolvedSelected && !resolvedTreeFocused) {
            colorScheme.buttonText
        } else {
            colorScheme.windowText
        }

        Text(
            text = label,
            enabled = resolvedEnabled,
            selected = useSelectedTextColor,
            style = resolveTextStyle(
                typography = Win9xTheme.typography,
                enabled = resolvedEnabled,
                selected = useSelectedTextColor,
                defaultTextColor = itemTextColor,
            ),
            modifier = Modifier
                .background(labelBackground)
                .then(
                    if (resolvedEnabled && resolvedTreeFocused && resolvedFocused) {
                        Modifier.drawWithContent {
                            drawContent()
                            drawDashFocus(color = dashColor)
                        }
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 2.dp, vertical = 2.dp),
        )
    }
}

/**
 * Windows 9x hierarchical tree view with hoisted [TreeViewState], persistent selection decoupled
 * from focus, pixel-crisp `9×9` expand/collapse glyphs, keyboard navigation (`Up`/`Down`/`Left`/
 * `Right`/`Home`/`End`/`Enter`), and timed incremental type-ahead search.
 */
@Composable
fun TreeView(
    modifier: Modifier = Modifier,
    state: TreeViewState = rememberTreeViewState(),
    collapsable: Boolean = true,
    showRelationship: Boolean = true,
    onItemActivate: ((Any) -> Unit)? = null,
    content: TreeViewScope.() -> Unit,
) {
    val lazyListState = rememberLazyListState()
    val horizontalScroll = rememberScrollState()
    ScrollableHost(
        horizontalScrollbarAdapter = rememberScrollbarAdapter(horizontalScroll),
        verticalScrollbarAdapter = rememberScrollbarAdapter(lazyListState),
        modifier = modifier.sunkenBorder(),
    ) {
        CompositionLocalProvider(LocalDefaultTextColor provides Win9xTheme.colorScheme.windowText) {
            TreeViewContent(
                state = state,
                collapsable = collapsable,
                showRelationship = showRelationship,
                lazyListState = lazyListState,
                onItemActivate = onItemActivate,
                content = content,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Win9xTheme.colorScheme.window)
                    .horizontalScroll(horizontalScroll),
            )
        }
    }
}

@Composable
private fun TreeViewContent(
    state: TreeViewState,
    collapsable: Boolean,
    showRelationship: Boolean,
    lazyListState: LazyListState,
    onItemActivate: ((Any) -> Unit)?,
    modifier: Modifier = Modifier,
    content: TreeViewScope.() -> Unit,
) {
    val depthInset = 20.dp
    val focusRequester = remember { FocusRequester() }
    var isTreeFocused by remember { mutableStateOf(false) }
    val typeAhead = remember { TypeAheadMatcher() }
    val clockStart = remember { TimeSource.Monotonic.markNow() }

    val root = TreeViewScope().apply(content)
    val visibleNodes = flattenTreeNodes(root) { key -> !collapsable || state.isExpanded(key) }
    val hasAnyRootChildren = root.entries.any { it.children != null }

    LaunchedEffect(state.selectedKey, visibleNodes.size) {
        val selected = state.selectedKey ?: return@LaunchedEffect
        val index = visibleNodes.indexOfFirst { it.key == selected }
        if (index < 0) return@LaunchedEffect
        val layoutInfo = lazyListState.layoutInfo
        val isVisible = layoutInfo.visibleItemsInfo.any { it.index == index }
        if (!isVisible) {
            lazyListState.scrollToItem(index)
        }
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        if (event.key == Key.Spacebar) {
            val targetKey = state.focusedKey
                ?: visibleNodes.firstOrNull { it.enabled }?.key
                ?: return false
            if (visibleNodes.any { it.key == targetKey && it.enabled }) {
                state.select(targetKey)
                return true
            }
        }
        val activeKey = state.selectedKey ?: state.focusedKey
        val action = resolveTreeNavigationAction(
            key = event.key,
            visibleNodes = visibleNodes,
            selectedKey = activeKey,
            isExpanded = state::isExpanded,
            collapsable = collapsable,
        )
        if (action != null) {
            typeAhead.reset()
            when (action) {
                is TreeNavigationAction.Select -> state.select(action.key)
                is TreeNavigationAction.Expand -> state.expand(action.key)
                is TreeNavigationAction.Collapse -> state.collapse(action.key)
                is TreeNavigationAction.Activate -> {
                    val node = visibleNodes.firstOrNull { it.key == action.key }
                    if (collapsable && node?.hasChildren == true) {
                        state.toggleExpanded(action.key)
                    }
                    onItemActivate?.invoke(action.key)
                }
            }
            return true
        }

        val ch = keyEventToTypeAheadChar(event) ?: return false
        val currentIndex = visibleNodes.indexOfFirst { it.key == activeKey }
        val matchedIndex = typeAhead.onCharacter(
            typedChar = ch,
            nowMillis = clockStart.elapsedNow().inWholeMilliseconds,
            itemCount = visibleNodes.size,
            currentIndex = currentIndex,
            itemLabel = { visibleNodes[it].label },
            isEnabled = { visibleNodes[it].enabled },
        ) ?: return false
        state.select(visibleNodes[matchedIndex].key)
        return true
    }

    LazyColumn(
        modifier = modifier
            .focusRequester(focusRequester)
            .onFocusChanged { focusState ->
                isTreeFocused = focusState.hasFocus
                if (focusState.isFocused && state.focusedKey == null) {
                    visibleNodes.firstOrNull { it.enabled }?.let { first ->
                        state.ensureFocusedKey(first.key)
                    }
                }
            }
            .focusable()
            .onKeyEvent(::handleKeyEvent),
        state = lazyListState,
    ) {
        itemsIndexed(visibleNodes, key = { _, node -> node.key }) { _, node ->
            val initialDepthOffset = if (!collapsable || !hasAnyRootChildren) 0.dp else depthInset
            val rowContext = TreeViewRowContext(
                key = node.key,
                selected = state.isSelected(node.key),
                focused = state.focusedKey == node.key,
                isTreeFocused = isTreeFocused,
                enabled = node.enabled,
                onSelect = {
                    focusRequester.requestFocus()
                    if (node.enabled) {
                        state.select(node.key)
                    }
                },
                onDoubleClick = {
                    if (collapsable && node.hasChildren) {
                        state.toggleExpanded(node.key)
                    }
                    onItemActivate?.invoke(node.key)
                },
            )

            Box(Modifier.height(IntrinsicSize.Min)) {
                if (showRelationship) {
                    node.ancestorLineDepths.forEach { ancestorDepth ->
                        val startPadding = (depthInset * ancestorDepth) + initialDepthOffset
                        DashedVerticalLine(
                            modifier = Modifier
                                .padding(start = startPadding)
                                .width(depthInset)
                                .fillMaxHeight(),
                        )
                    }
                    if (node.depth > 0) {
                        val connectorDepth = node.depth - 1
                        val verticalPadding = (depthInset * connectorDepth) + initialDepthOffset
                        DashedVerticalLine(
                            modifier = Modifier
                                .padding(start = verticalPadding)
                                .width(depthInset)
                                .fillMaxHeight(if (node.isLastSibling) 0.5f else 1f),
                        )
                        val horizontalPadding = (depthInset * connectorDepth) + (depthInset / 2) + initialDepthOffset
                        DashedHorizontalLine(
                            modifier = Modifier
                                .padding(start = horizontalPadding)
                                .width(depthInset / 2)
                                .height(depthInset),
                        )
                    }
                }

                if (collapsable && node.hasChildren) {
                    ExpandToggle(
                        expanded = state.isExpanded(node.key),
                        onToggle = {
                            focusRequester.requestFocus()
                            state.toggleExpanded(node.key)
                        },
                        modifier = Modifier
                            .padding(start = (depthInset * node.depth) + 5.dp)
                            .align(Alignment.CenterStart)
                            .focusProperties { canFocus = false },
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width((depthInset * node.depth) + initialDepthOffset))
                    CompositionLocalProvider(LocalTreeViewRowContext provides rowContext) {
                        node.content()
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandToggle(
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = Win9xTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    Canvas(
        modifier = modifier
            .size(9.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onToggle,
            ),
    ) {
        val strokePx = 1.dp.toPx()
        val halfStroke = strokePx / 2f
        drawRect(color = colorScheme.window)
        drawRect(
            color = colorScheme.buttonShadow,
            topLeft = Offset(halfStroke, halfStroke),
            size = Size(size.width - strokePx, size.height - strokePx),
            style = Stroke(width = strokePx),
        )
        val insetPx = 2.dp.toPx()
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        drawLine(
            color = colorScheme.windowText,
            start = Offset(insetPx, centerY),
            end = Offset(size.width - insetPx, centerY),
            strokeWidth = strokePx,
        )
        if (!expanded) {
            drawLine(
                color = colorScheme.windowText,
                start = Offset(centerX, insetPx),
                end = Offset(centerX, size.height - insetPx),
                strokeWidth = strokePx,
            )
        }
    }
}
