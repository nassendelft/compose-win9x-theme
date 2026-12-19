package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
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
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.ColorScheme
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.LocalWin9xSoundPlayer
import nl.ncaj.theme.win9x.Win9xSoundEvent
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.win9xPointerHoverIcon
import nl.ncaj.theme.win9x.readOnlyBorder
import nl.ncaj.theme.win9x.sunkenBorder
import nl.ncaj.theme.win9x.win9xContextMenu
import kotlin.math.max

/**
 * When `true` (provided automatically by [DialogBox] and [Wizard]), single-line [TextBox]
 * controls select their entire contents when focused via keyboard traversal (e.g. `Tab`),
 * matching classic Windows 9x dialog `EM_SETSEL(0, -1)` behavior.
 */
internal val LocalSelectAllTextOnFocus = compositionLocalOf { false }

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

/**
 * Applies classic overwrite-mode (`Insert`) replacement when [next] represents a pure character
 * insertion at a collapsed caret in [previous], replacing up to the inserted character count
 * without crossing a newline boundary.
 */
internal fun applyOverwriteEdit(
    previous: TextFieldValue,
    next: TextFieldValue,
): TextFieldValue {
    if (!previous.selection.collapsed || !next.selection.collapsed) return next
    val cursor = previous.selection.start
    if (cursor < 0 || cursor > previous.text.length) return next
    val insertedCount = next.text.length - previous.text.length
    if (insertedCount <= 0 || next.selection.start != cursor + insertedCount) return next

    val prefix = previous.text.substring(0, cursor)
    val suffix = previous.text.substring(cursor)
    if (!next.text.startsWith(prefix) || !next.text.endsWith(suffix)) return next

    val inserted = next.text.substring(cursor, cursor + insertedCount)
    if (inserted.contains('\n') || inserted.contains('\r')) return next

    var overwriteCount = 0
    while (overwriteCount < insertedCount && overwriteCount < suffix.length) {
        val ch = suffix[overwriteCount]
        if (ch == '\n' || ch == '\r') break
        overwriteCount++
    }
    if (overwriteCount == 0) return next

    val updatedText = prefix + inserted + suffix.substring(overwriteCount)
    return next.copy(
        text = updatedText,
        selection = TextRange(cursor + insertedCount),
    )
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

/**
 * Windows 9x password text box masking characters with [mask] (default `'*'`) and disabling
 * Cut/Copy in both keyboard shortcuts and the context menu, matching `ES_PASSWORD`.
 */
@Composable
fun PasswordTextBox(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    mask: Char = '*',
    maxLength: Int? = null,
    autoExit: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    selectAllOnFocus: Boolean = LocalSelectAllTextOnFocus.current,
) {
    val transformation = remember(mask) { PasswordVisualTransformation(mask) }
    TextBox(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        maxLength = maxLength,
        autoExit = autoExit,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = true,
        visualTransformation = transformation,
        interactionSource = interactionSource,
        selectAllOnFocus = selectAllOnFocus,
    )
}

@Composable
fun PasswordTextBox(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    mask: Char = '*',
    maxLength: Int? = null,
    autoExit: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    selectAllOnFocus: Boolean = LocalSelectAllTextOnFocus.current,
) {
    val transformation = remember(mask) { PasswordVisualTransformation(mask) }
    TextBox(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        maxLength = maxLength,
        autoExit = autoExit,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = true,
        visualTransformation = transformation,
        interactionSource = interactionSource,
        selectAllOnFocus = selectAllOnFocus,
    )
}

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
    selectAllOnFocus: Boolean = singleLine && LocalSelectAllTextOnFocus.current,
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
        selectAllOnFocus = selectAllOnFocus,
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
    selectAllOnFocus: Boolean = singleLine && LocalSelectAllTextOnFocus.current,
) {
    val effectiveEnabled = enabled && LocalContentEnabled.current
    val isPassword = visualTransformation is PasswordVisualTransformation
    val colorScheme = Win9xTheme.colorScheme
    val visual = resolveTextBoxVisualState(enabled = effectiveEnabled, readOnly = readOnly, colorScheme = colorScheme)
    val focusManager = LocalFocusManager.current
    val clipboardManager = LocalClipboardManager.current
    val soundPlayer = LocalWin9xSoundPlayer.current
    val focusRequester = remember { FocusRequester() }
    var undoValue by remember { mutableStateOf<TextFieldValue?>(null) }
    var overwriteMode by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    var pointerPressed by remember { mutableStateOf(false) }

    val selectionColors = remember(colorScheme.highlight) {
        TextSelectionColors(
            handleColor = colorScheme.highlight,
            backgroundColor = colorScheme.highlight.copy(alpha = 0.35f),
        )
    }

    fun applyEdit(next: TextFieldValue, recordUndo: Boolean = true, allowOverwrite: Boolean = false) {
        val candidate = if (allowOverwrite && overwriteMode) {
            applyOverwriteEdit(previous = value, next = next)
        } else {
            next
        }
        val exceededLimit = maxLength != null && maxLength >= 0 && candidate.text.length > maxLength
        val (clamped, reachedLimit) = applyTextBoxInputLimit(value.text, candidate, maxLength)
        if (exceededLimit) {
            soundPlayer(Win9xSoundEvent.DefaultBeep)
        }
        if (recordUndo && clamped.text != value.text) {
            undoValue = value
        }
        onValueChange(clamped)
        if (autoExit && reachedLimit) {
            focusManager.moveFocus(FocusDirection.Next)
        }
    }

    fun performUndo(): Boolean {
        if (readOnly) return false
        val previous = undoValue ?: return false
        undoValue = value
        onValueChange(previous)
        return true
    }

    var menuOffset by remember { mutableStateOf<IntOffset?>(null) }

    CompositionLocalProvider(LocalTextSelectionColors provides selectionColors) {
        BasicTextField(
            value = value,
            onValueChange = { next -> applyEdit(next, allowOverwrite = true) },
            textStyle = if (visual.useDisabledText) {
                Win9xTheme.typography.disabled
            } else {
                Win9xTheme.typography.default.copy(color = colorScheme.windowText)
            },
            modifier = modifier
                .focusRequester(focusRequester)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            when (event.type) {
                                PointerEventType.Press -> pointerPressed = true
                                PointerEventType.Release -> pointerPressed = false
                                else -> Unit
                            }
                        }
                    }
                }
                .onFocusChanged { focusState ->
                    if (!wasFocused && focusState.isFocused && selectAllOnFocus && !pointerPressed && value.text.isNotEmpty()) {
                        onValueChange(editSelectAll(value))
                    }
                    wasFocused = focusState.isFocused
                }
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown || !effectiveEnabled) {
                        return@onPreviewKeyEvent false
                    }
                    when {
                        !acceptsTab &&
                            event.key == Key.Tab &&
                            !event.isCtrlPressed &&
                            !event.isAltPressed &&
                            !event.isMetaPressed -> {
                            focusManager.moveFocus(
                                if (event.isShiftPressed) FocusDirection.Previous else FocusDirection.Next,
                            )
                            true
                        }

                        // Classic Win9x Undo: Ctrl+Z or Alt+Backspace
                        !readOnly &&
                            ((event.key == Key.Z && event.isCtrlPressed && !event.isAltPressed && !event.isShiftPressed && !event.isMetaPressed) ||
                                (event.key == Key.Backspace && event.isAltPressed && !event.isCtrlPressed && !event.isShiftPressed && !event.isMetaPressed)) -> {
                            performUndo()
                        }

                        // Block Cut/Copy on password fields
                        isPassword &&
                            (event.isCtrlPressed || event.isMetaPressed) &&
                            (event.key == Key.C || event.key == Key.X) -> {
                            true
                        }

                        // Classic CUA clipboard: Ctrl+Insert (Copy)
                        event.key == Key.Insert && event.isCtrlPressed && !event.isAltPressed && !event.isShiftPressed && !event.isMetaPressed -> {
                            if (!isPassword) {
                                editCopy(value)?.let { copied ->
                                    clipboardManager.setText(AnnotatedString(copied))
                                }
                            }
                            true
                        }

                        // Classic CUA clipboard: Shift+Insert (Paste)
                        !readOnly && event.key == Key.Insert && event.isShiftPressed && !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed -> {
                            val clipText = clipboardManager.getText()?.text
                            if (clipText != null) {
                                applyEdit(editPaste(value, clipText, maxLength))
                            }
                            true
                        }

                        // Classic CUA clipboard: Shift+Delete (Cut)
                        !readOnly && event.key == Key.Delete && event.isShiftPressed && !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed -> {
                            if (!isPassword) {
                                editCut(value)?.let { (updated, cutText) ->
                                    clipboardManager.setText(AnnotatedString(cutText))
                                    applyEdit(updated)
                                }
                            }
                            true
                        }

                        // Overwrite mode toggle: Insert
                        !readOnly && event.key == Key.Insert && !event.isCtrlPressed && !event.isAltPressed && !event.isShiftPressed && !event.isMetaPressed -> {
                            overwriteMode = !overwriteMode
                            true
                        }

                        else -> false
                    }
                }
                .then(
                    if (effectiveEnabled) {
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
            enabled = effectiveEnabled,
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
                                isPassword = isPassword,
                                canUndo = undoValue != null,
                                hasClipboardText = clipboardManager.hasText(),
                                onDismissRequested = { menuOffset = null },
                                onUndo = { performUndo() },
                                onCut = {
                                    if (!isPassword) {
                                        editCut(value)?.let { (updated, cutText) ->
                                            clipboardManager.setText(AnnotatedString(cutText))
                                            applyEdit(updated)
                                        }
                                    }
                                },
                                onCopy = {
                                    if (!isPassword) {
                                        editCopy(value)?.let { copied ->
                                            clipboardManager.setText(AnnotatedString(copied))
                                        }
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
            InputBoxFrame(
                visual = visual,
                trailingCommandButton = trailingCommandButton,
                content = innerTextField,
            )
        }

        contextMenu()
    }
}

/**
 * Shared Windows 9x sunken (or read-only) input box frame with an optional embedded trailing
 * command control (such as [SpinUpDownButtons] or [DropDownTriggerButton]).
 */
@Composable
internal fun InputBoxFrame(
    visual: TextBoxVisualState,
    modifier: Modifier = Modifier,
    minContentWidth: Dp = 100.dp,
    contentPadding: PaddingValues = PaddingValues(4.dp),
    contentAlignment: Alignment = Alignment.CenterStart,
    trailingCommandButton: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val pointerScheme = Win9xTheme.pointerScheme
    val borderModifier = if (visual.useReadOnlyBorder) {
        Modifier.readOnlyBorder()
    } else {
        Modifier.sunkenBorder()
    }

    Layout(
        modifier = modifier
            .background(visual.backgroundColor)
            .then(borderModifier),
        content = {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = minContentWidth)
                    .padding(contentPadding),
                contentAlignment = contentAlignment,
            ) {
                content()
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
        val maxContentWidth = if (constraints.hasBoundedWidth) {
            (constraints.maxWidth - trailingWidth).coerceAtLeast(0)
        } else {
            Constraints.Infinity
        }
        val minContentWidthPx = (constraints.minWidth - trailingWidth)
            .coerceAtLeast(0)
            .coerceAtMost(maxContentWidth)
        val contentPlaceable = measurables[0].measure(
            constraints.copy(
                minWidth = minContentWidthPx,
                maxWidth = maxContentWidth,
                minHeight = 0,
            ),
        )
        val totalWidth = (contentPlaceable.width + trailingWidth)
            .coerceIn(constraints.minWidth, constraints.maxWidth)
        val totalHeight = max(contentPlaceable.height, trailingPlaceable?.height ?: 0)
            .coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(totalWidth, totalHeight) {
            val contentY = (totalHeight - contentPlaceable.height) / 2
            contentPlaceable.placeRelative(0, contentY)
            if (trailingPlaceable != null) {
                val trailingY = (totalHeight - trailingPlaceable.height) / 2
                trailingPlaceable.placeRelative(totalWidth - trailingPlaceable.width, trailingY)
            }
        }
    }
}

@Composable
private fun TextBoxContextMenu(
    offset: IntOffset,
    value: TextFieldValue,
    readOnly: Boolean,
    isPassword: Boolean,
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
            val cutEnabled = !readOnly && !isPassword && hasSelection
            val copyEnabled = !isPassword && hasSelection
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
