package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.ColorScheme
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.win9xPointerHoverIcon
import nl.ncaj.theme.win9x.readOnlyBorder
import nl.ncaj.theme.win9x.sunkenBorder
import nl.ncaj.theme.win9x.win9xContextMenu
import kotlin.math.max

internal data class TextBoxVisualState(
    val backgroundColor: Color,
    val useReadOnlyBorder: Boolean,
    val useDisabledText: Boolean,
)

internal fun resolveTextBoxVisualState(
    enabled: Boolean,
    readOnly: Boolean,
    colorScheme: ColorScheme,
): TextBoxVisualState = when {
    !enabled -> TextBoxVisualState(
        backgroundColor = colorScheme.buttonFace,
        useReadOnlyBorder = false,
        useDisabledText = true,
    )

    readOnly -> TextBoxVisualState(
        backgroundColor = colorScheme.buttonFace,
        useReadOnlyBorder = true,
        useDisabledText = false,
    )

    else -> TextBoxVisualState(
        backgroundColor = colorScheme.window,
        useReadOnlyBorder = false,
        useDisabledText = false,
    )
}

internal fun applyTextBoxInputLimit(
    previousText: String,
    nextValue: TextFieldValue,
    maxLength: Int?,
): Pair<TextFieldValue, Boolean> {
    if (maxLength == null || maxLength < 0) return nextValue to false
    val clamped = if (nextValue.text.length > maxLength) {
        nextValue.copy(
            text = nextValue.text.take(maxLength),
            selection = TextRange(
                start = nextValue.selection.start.coerceIn(0, maxLength),
                end = nextValue.selection.end.coerceIn(0, maxLength),
            ),
        )
    } else {
        nextValue
    }
    val reachedLimit = clamped.text.length >= maxLength && previousText.length < maxLength
    return clamped to reachedLimit
}

internal fun editCopy(value: TextFieldValue): String? {
    val start = value.selection.min.coerceIn(0, value.text.length)
    val end = value.selection.max.coerceIn(0, value.text.length)
    return if (start < end) value.text.substring(start, end) else null
}

internal fun editCut(value: TextFieldValue): Pair<TextFieldValue, String>? {
    val copied = editCopy(value) ?: return null
    val start = value.selection.min.coerceIn(0, value.text.length)
    val end = value.selection.max.coerceIn(0, value.text.length)
    val updated = value.copy(
        text = value.text.removeRange(start, end),
        selection = TextRange(start),
    )
    return updated to copied
}

internal fun editDelete(value: TextFieldValue): TextFieldValue? {
    val start = value.selection.min.coerceIn(0, value.text.length)
    val end = value.selection.max.coerceIn(0, value.text.length)
    if (start >= end) return null
    return value.copy(
        text = value.text.removeRange(start, end),
        selection = TextRange(start),
    )
}

internal fun editPaste(
    value: TextFieldValue,
    clipText: String,
    maxLength: Int?,
): TextFieldValue {
    val start = value.selection.min.coerceIn(0, value.text.length)
    val end = value.selection.max.coerceIn(0, value.text.length)
    val prefix = value.text.substring(0, start)
    val suffix = value.text.substring(end)
    val remaining = if (maxLength != null && maxLength >= 0) {
        (maxLength - (prefix.length + suffix.length)).coerceAtLeast(0)
    } else {
        clipText.length
    }
    val insert = clipText.take(remaining)
    val newText = prefix + insert + suffix
    val newCursor = (start + insert.length).coerceAtMost(newText.length)
    return value.copy(
        text = newText,
        selection = TextRange(newCursor),
    )
}

internal fun editSelectAll(value: TextFieldValue): TextFieldValue =
    value.copy(selection = TextRange(0, value.text.length))

@Composable
fun TextBox(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    maxLength: Int? = null,
    autoExit: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    cursorBrush: Brush = SolidColor(Win9xTheme.colorScheme.windowText),
    verticalScrollState: ScrollState? = null,
    horizontalScrollState: ScrollState? = null,
    trailingCommandButton: (@Composable () -> Unit)? = null,
    acceptsTab: Boolean = false,
) {
    var textFieldValueState by remember { mutableStateOf(TextFieldValue(text = value)) }
    val currentValue = textFieldValueState.copy(
        text = value,
        selection = TextRange(
            start = textFieldValueState.selection.start.coerceIn(0, value.length),
            end = textFieldValueState.selection.end.coerceIn(0, value.length),
        ),
    )

    TextBox(
        value = currentValue,
        onValueChange = { next ->
            textFieldValueState = next
            if (next.text != value) {
                onValueChange(next.text)
            }
        },
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        maxLength = maxLength,
        autoExit = autoExit,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        visualTransformation = visualTransformation,
        onTextLayout = onTextLayout,
        interactionSource = interactionSource,
        cursorBrush = cursorBrush,
        verticalScrollState = verticalScrollState,
        horizontalScrollState = horizontalScrollState,
        trailingCommandButton = trailingCommandButton,
        acceptsTab = acceptsTab,
    )
}

@Suppress("DEPRECATION")
@Composable
fun TextBox(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    maxLength: Int? = null,
    autoExit: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    cursorBrush: Brush = SolidColor(Win9xTheme.colorScheme.windowText),
    verticalScrollState: ScrollState? = null,
    horizontalScrollState: ScrollState? = null,
    trailingCommandButton: (@Composable () -> Unit)? = null,
    acceptsTab: Boolean = false,
) {
    val colorScheme = Win9xTheme.colorScheme
    val visual = resolveTextBoxVisualState(enabled = enabled, readOnly = readOnly, colorScheme = colorScheme)
    val focusManager = LocalFocusManager.current
    val clipboardManager = LocalClipboardManager.current
    val focusRequester = remember { FocusRequester() }
    var undoValue by remember { mutableStateOf<TextFieldValue?>(null) }

    val selectionColors = remember(colorScheme.highlight) {
        TextSelectionColors(
            handleColor = colorScheme.highlight,
            backgroundColor = colorScheme.highlight.copy(alpha = 0.35f),
        )
    }

    fun applyEdit(next: TextFieldValue, recordUndo: Boolean = true) {
        val (clamped, reachedLimit) = applyTextBoxInputLimit(value.text, next, maxLength)
        if (recordUndo && clamped.text != value.text) {
            undoValue = value
        }
        onValueChange(clamped)
        if (autoExit && reachedLimit) {
            focusManager.moveFocus(FocusDirection.Next)
        }
    }

    var menuOffset by remember { mutableStateOf<IntOffset?>(null) }

    CompositionLocalProvider(LocalTextSelectionColors provides selectionColors) {
        BasicTextField(
            value = value,
            onValueChange = { next -> applyEdit(next) },
            textStyle = if (visual.useDisabledText) {
                Win9xTheme.typography.disabled
            } else {
                Win9xTheme.typography.default.copy(color = colorScheme.windowText)
            },
            modifier = modifier
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event ->
                    if (!acceptsTab &&
                        event.type == KeyEventType.KeyDown &&
                        event.key == Key.Tab &&
                        !event.isCtrlPressed &&
                        !event.isAltPressed &&
                        !event.isMetaPressed
                    ) {
                        focusManager.moveFocus(
                            if (event.isShiftPressed) FocusDirection.Previous else FocusDirection.Next,
                        )
                        true
                    } else {
                        false
                    }
                }
                .then(
                    if (enabled) {
                        Modifier.win9xContextMenu(
                            enabled = true,
                            pass = PointerEventPass.Initial,
                            onSecondaryPress = { focusRequester.requestFocus() },
                            onOpenContextMenu = { offset -> menuOffset = offset },
                        )
                    } else {
                        Modifier.pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.buttons.isSecondaryPressed) {
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                        }
                    }
                ),
            enabled = enabled,
            readOnly = readOnly,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            maxLines = maxLines,
            minLines = minLines,
            visualTransformation = visualTransformation,
            onTextLayout = onTextLayout,
            interactionSource = interactionSource,
            cursorBrush = cursorBrush,
            decorationBox = { innerTextField ->
                TextBoxDecorationBox(
                    visual = visual,
                    verticalScrollState = verticalScrollState,
                    horizontalScrollState = horizontalScrollState,
                    trailingCommandButton = trailingCommandButton,
                    innerTextField = innerTextField,
                    contextMenu = {
                        val activeOffset = menuOffset
                        if (activeOffset != null) {
                            TextBoxContextMenu(
                                offset = activeOffset,
                                value = value,
                                readOnly = readOnly,
                                canUndo = undoValue != null,
                                hasClipboardText = clipboardManager.hasText(),
                                onDismissRequested = { menuOffset = null },
                                onUndo = {
                                    val previous = undoValue
                                    if (previous != null) {
                                        undoValue = value
                                        onValueChange(previous)
                                    }
                                },
                                onCut = {
                                    editCut(value)?.let { (updated, cutText) ->
                                        clipboardManager.setText(AnnotatedString(cutText))
                                        applyEdit(updated)
                                    }
                                },
                                onCopy = {
                                    editCopy(value)?.let { copied ->
                                        clipboardManager.setText(AnnotatedString(copied))
                                    }
                                },
                                onPaste = {
                                    val clipText = clipboardManager.getText()?.text
                                    if (clipText != null) {
                                        applyEdit(editPaste(value, clipText, maxLength))
                                    }
                                },
                                onDelete = {
                                    editDelete(value)?.let { applyEdit(it) }
                                },
                                onSelectAll = {
                                    onValueChange(editSelectAll(value))
                                },
                            )
                        }
                    },
                )
            },
        )
    }
}

@Composable
private fun TextBoxDecorationBox(
    visual: TextBoxVisualState,
    verticalScrollState: ScrollState?,
    horizontalScrollState: ScrollState?,
    trailingCommandButton: (@Composable () -> Unit)?,
    innerTextField: @Composable () -> Unit,
    contextMenu: @Composable () -> Unit,
) {
    val borderModifier = if (visual.useReadOnlyBorder) {
        Modifier.readOnlyBorder()
    } else {
        Modifier.sunkenBorder()
    }
    val hasScrollbars = verticalScrollState != null || horizontalScrollState != null
    val verticalAdapter = verticalScrollState?.let { rememberScrollbarAdapter(it) }
    val horizontalAdapter = horizontalScrollState?.let { rememberScrollbarAdapter(it) }

    val pointerScheme = Win9xTheme.pointerScheme
    val textPointer = if (visual.useDisabledText) pointerScheme.arrow else pointerScheme.text

    Box(
        modifier = Modifier.win9xPointerHoverIcon(textPointer),
        propagateMinConstraints = true,
    ) {
        if (hasScrollbars) {
            ScrollableHost(
                modifier = Modifier
                    .background(visual.backgroundColor)
                    .then(borderModifier),
                verticalScrollbarAdapter = verticalAdapter,
                horizontalScrollbarAdapter = horizontalAdapter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (verticalScrollState != null) Modifier.verticalScroll(verticalScrollState)
                            else Modifier
                        )
                        .then(
                            if (horizontalScrollState != null) Modifier.horizontalScroll(horizontalScrollState)
                            else Modifier
                        )
                        .padding(4.dp),
                ) {
                    innerTextField()
                }
            }
        } else {
            Layout(
                modifier = Modifier
                    .background(visual.backgroundColor)
                    .then(borderModifier),
                content = {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 100.dp)
                            .padding(4.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        innerTextField()
                    }
                    if (trailingCommandButton != null) {
                        Box(
                            modifier = Modifier.win9xPointerHoverIcon(pointerScheme.arrow),
                        ) {
                            trailingCommandButton()
                        }
                    }
                },
            ) { measurables, constraints ->
                val trailingPlaceable = if (measurables.size > 1) {
                    measurables[1].measure(constraints.copy(minWidth = 0, minHeight = 0))
                } else {
                    null
                }
                val trailingWidth = trailingPlaceable?.width ?: 0
                val maxTextWidth = if (constraints.hasBoundedWidth) {
                    (constraints.maxWidth - trailingWidth).coerceAtLeast(0)
                } else {
                    Constraints.Infinity
                }
                val minTextWidth = (constraints.minWidth - trailingWidth)
                    .coerceAtLeast(0)
                    .coerceAtMost(maxTextWidth)
                val textPlaceable = measurables[0].measure(
                    constraints.copy(
                        minWidth = minTextWidth,
                        maxWidth = maxTextWidth,
                        minHeight = 0,
                    ),
                )
                val totalWidth = (textPlaceable.width + trailingWidth)
                    .coerceIn(constraints.minWidth, constraints.maxWidth)
                val totalHeight = max(textPlaceable.height, trailingPlaceable?.height ?: 0)
                    .coerceIn(constraints.minHeight, constraints.maxHeight)
                layout(totalWidth, totalHeight) {
                    val textY = (totalHeight - textPlaceable.height) / 2
                    textPlaceable.placeRelative(0, textY)
                    if (trailingPlaceable != null) {
                        val trailingY = (totalHeight - trailingPlaceable.height) / 2
                        trailingPlaceable.placeRelative(totalWidth - trailingPlaceable.width, trailingY)
                    }
                }
            }
        }

        contextMenu()
    }
}

@Composable
private fun TextBoxContextMenu(
    offset: IntOffset,
    value: TextFieldValue,
    readOnly: Boolean,
    canUndo: Boolean,
    hasClipboardText: Boolean,
    onDismissRequested: () -> Unit,
    onUndo: () -> Unit,
    onCut: () -> Unit,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    onDelete: () -> Unit,
    onSelectAll: () -> Unit,
) {
    PopupMenu(
        offset = offset,
        onDismissRequested = onDismissRequested,
        menu = { state ->
            val hasSelection = !value.selection.collapsed
            val undoEnabled = !readOnly && canUndo
            val cutEnabled = !readOnly && hasSelection
            val copyEnabled = hasSelection
            val pasteEnabled = !readOnly && hasClipboardText
            val deleteEnabled = !readOnly && hasSelection
            val allSelected = value.selection.min == 0 && value.selection.max == value.text.length
            val selectAllEnabled = value.text.isNotEmpty() && !allSelected

            MenuItemLabel(
                label = "Undo",
                selected = state.selectedItem == "undo",
                enabled = undoEnabled,
                modifier = Modifier.menuItem("undo", enabled = undoEnabled),
                onClick = {
                    if (undoEnabled) {
                        onUndo()
                        onDismissRequested()
                    }
                },
            )
            MenuItemDivider()
            MenuItemLabel(
                label = "Cut",
                selected = state.selectedItem == "cut",
                enabled = cutEnabled,
                modifier = Modifier.menuItem("cut", enabled = cutEnabled),
                onClick = {
                    if (cutEnabled) {
                        onCut()
                        onDismissRequested()
                    }
                },
            )
            MenuItemLabel(
                label = "Copy",
                selected = state.selectedItem == "copy",
                enabled = copyEnabled,
                modifier = Modifier.menuItem("copy", enabled = copyEnabled),
                onClick = {
                    if (copyEnabled) {
                        onCopy()
                        onDismissRequested()
                    }
                },
            )
            MenuItemLabel(
                label = "Paste",
                selected = state.selectedItem == "paste",
                enabled = pasteEnabled,
                modifier = Modifier.menuItem("paste", enabled = pasteEnabled),
                onClick = {
                    if (pasteEnabled) {
                        onPaste()
                        onDismissRequested()
                    }
                },
            )
            MenuItemLabel(
                label = "Delete",
                selected = state.selectedItem == "delete",
                enabled = deleteEnabled,
                modifier = Modifier.menuItem("delete", enabled = deleteEnabled),
                onClick = {
                    if (deleteEnabled) {
                        onDelete()
                        onDismissRequested()
                    }
                },
            )
            MenuItemDivider()
            MenuItemLabel(
                label = "Select All",
                selected = state.selectedItem == "select_all",
                enabled = selectAllEnabled,
                modifier = Modifier.menuItem("select_all", enabled = selectAllEnabled),
                onClick = {
                    if (selectAllEnabled) {
                        onSelectAll()
                        onDismissRequested()
                    }
                },
            )
        },
    )
}
