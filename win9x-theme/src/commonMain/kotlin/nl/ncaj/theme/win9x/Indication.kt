package nl.ncaj.theme.win9x

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.node.*
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch
import kotlin.math.abs


// Draws a selection color box underneath the content
class FocusSelectionIndication internal constructor(private val color: Color) : IndicationNodeFactory {

    override fun create(interactionSource: InteractionSource): DelegatableNode =
        FocusSelectionIndicationNode(color)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as FocusSelectionIndication

        return color == other.color
    }

    override fun hashCode() = color.hashCode()
}

private class FocusSelectionIndicationNode(
    private val color: Color
) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode, FocusEventModifierNode {
    private var isFocused = false

    private val colorScheme get() = currentValueOf(LocalColorScheme)

    override fun ContentDrawScope.draw() {
        if (isFocused) drawRect(if (color == Color.Unspecified) colorScheme.highlight else color, size = size)
        drawContent()
    }

    override fun onFocusEvent(focusState: FocusState) {
        if (isFocused != focusState.isFocused) {
            isFocused = focusState.isFocused
            invalidateDraw()
        }
    }
}

fun Modifier.focusSelectionIndication(
    interactionSource: MutableInteractionSource,
    color: Color = Color.Unspecified,
) = this then indication(interactionSource, FocusSelectionIndication(color))

internal fun resolveFocusDashColor(
    color: Color,
    onSelection: Boolean,
    colorScheme: ColorScheme,
): Color {
    if (color != Color.Unspecified) return color
    if (!onSelection) return colorScheme.windowFrame
    val inverted = Color(
        red = 1f - colorScheme.highlight.red,
        green = 1f - colorScheme.highlight.green,
        blue = 1f - colorScheme.highlight.blue,
        alpha = 1f,
    )
    val contrast = abs(inverted.luminance() - colorScheme.highlight.luminance())
    return if (contrast >= 0.25f) inverted else colorScheme.highlightText
}

// draws a dotted line border *over* the content
class FocusDashIndication internal constructor(
    private val padding: Dp,
    private val onSelection: Boolean = false,
    private val color: Color = Color.Unspecified,
) : IndicationNodeFactory {

    override fun create(interactionSource: InteractionSource): DelegatableNode =
        DashIndicationNode(interactionSource, padding, onSelection, color)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as FocusDashIndication

        if (padding != other.padding) return false
        if (onSelection != other.onSelection) return false
        if (color != other.color) return false

        return true
    }

    override fun hashCode(): Int {
        var result = padding.hashCode()
        result = 31 * result + onSelection.hashCode()
        result = 31 * result + color.hashCode()
        return result
    }
}

private class DashIndicationNode(
    private val interactionSource: InteractionSource,
    private val padding: Dp,
    private val onSelection: Boolean,
    private val color: Color,
) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
    private var isFocused = false

    private val colorScheme get() = currentValueOf(LocalColorScheme)

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions
                .filterIsInstance<FocusInteraction>()
                .collectLatest { interaction ->
                    isFocused = interaction is FocusInteraction.Focus
                    invalidateDraw()
                }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (isFocused) {
            drawDashFocus(
                padding = padding,
                color = resolveFocusDashColor(color, onSelection, colorScheme),
            )
        }
    }
}

fun Modifier.focusDashIndication(
    interactionSource: InteractionSource,
    padding: Dp = Dp.Unspecified,
    onSelection: Boolean = false,
    color: Color = Color.Unspecified,
) = this.indication(interactionSource, FocusDashIndication(padding, onSelection, color))

/**
 * Draws the Windows 9x dotted focus rectangle over content whenever [focused] is `true`.
 *
 * Unlike [focusDashIndication], this modifier reacts immediately to state changes even when
 * attached dynamically after focus has already been acquired (for example on the active item of a
 * [nl.ncaj.theme.win9x.controls.ListBox], selected tab of a [nl.ncaj.theme.win9x.controls.TabHost],
 * or closed field of a [nl.ncaj.theme.win9x.controls.DropDownListBox]).
 */
fun Modifier.drawFocusDash(
    focused: Boolean,
    padding: Dp = Dp.Unspecified,
    onSelection: Boolean = false,
    color: Color = Color.Unspecified,
): Modifier = this then DrawFocusDashElement(
    focused = focused,
    padding = padding,
    onSelection = onSelection,
    color = color,
)

private data class DrawFocusDashElement(
    val focused: Boolean,
    val padding: Dp,
    val onSelection: Boolean,
    val color: Color,
) : ModifierNodeElement<DrawFocusDashNode>() {
    override fun create(): DrawFocusDashNode = DrawFocusDashNode(
        focused = focused,
        padding = padding,
        onSelection = onSelection,
        color = color,
    )

    override fun update(node: DrawFocusDashNode) {
        val changed = node.focused != focused ||
            node.padding != padding ||
            node.onSelection != onSelection ||
            node.color != color
        node.focused = focused
        node.padding = padding
        node.onSelection = onSelection
        node.color = color
        if (changed) {
            node.invalidateDraw()
        }
    }
}

private class DrawFocusDashNode(
    var focused: Boolean,
    var padding: Dp,
    var onSelection: Boolean,
    var color: Color,
) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
    private val colorScheme get() = currentValueOf(LocalColorScheme)

    override fun ContentDrawScope.draw() {
        drawContent()
        if (focused) {
            drawDashFocus(
                padding = padding,
                color = resolveFocusDashColor(color, onSelection, colorScheme),
            )
        }
    }
}

class PressColorIndication internal constructor(
    private val pressColor: Color,
    private val backgroundColor: Color
) : IndicationNodeFactory {

    override fun create(interactionSource: InteractionSource): DelegatableNode =
        PressColorIndicationNode(interactionSource, pressColor, backgroundColor)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as PressColorIndication

        if (pressColor != other.pressColor) return false
        if (backgroundColor != other.backgroundColor) return false

        return true
    }

    override fun hashCode(): Int {
        var result = pressColor.hashCode()
        result = 31 * result + backgroundColor.hashCode()
        return result
    }
}

private class PressColorIndicationNode(
    private val interactionSource: InteractionSource,
    private val pressedColor: Color,
    private val backgroundColor: Color,
) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
    private var isPressed = false

    private val colorScheme get() = currentValueOf(LocalColorScheme)

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions
                .filter { it is PressInteraction }
                .collectLatest { interaction ->
                    isPressed = interaction is PressInteraction.Press
                    invalidateDraw()
                }
        }
    }

    override fun ContentDrawScope.draw() {
        if (isPressed) {
            drawRect(if (pressedColor == Color.Unspecified) colorScheme.buttonShadow else pressedColor)
        } else {
            drawRect(if (backgroundColor == Color.Unspecified) colorScheme.windowFrame else backgroundColor)
        }
        drawContent()
    }
}

fun Modifier.pressColorIndication(
    interactionSource: InteractionSource,
    pressColor: Color = Color.Unspecified,
    backgroundColor: Color = Color.Unspecified,
) = this.indication(interactionSource, PressColorIndication(pressColor, backgroundColor))

internal fun DrawScope.drawDashFocus(
    padding: Dp = Dp.Unspecified,
    stroke: Dp = Dp.Unspecified,
    color: Color = Color.Black,
) {
    val strokeWidth = if (stroke == Dp.Unspecified) 1f else stroke.toPx()
    val halfStroke = strokeWidth / 2f
    val inset = (if (padding == Dp.Unspecified) 0f else padding.toPx()) + halfStroke
    val rectWidth = (size.width - (inset * 2f)).coerceAtLeast(0f)
    val rectHeight = (size.height - (inset * 2f)).coerceAtLeast(0f)
    if (rectWidth <= 0f || rectHeight <= 0f) return
    drawRect(
        color = color,
        size = Size(rectWidth, rectHeight),
        topLeft = Offset(inset, inset),
        style = Stroke(
            width = strokeWidth,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 2f), 0f)
        )
    )
}

fun Modifier.selectionBackground(enabled: Boolean = true) = composed {
    then(if (enabled) Modifier.background(Win9xTheme.colorScheme.highlight) else Modifier)
}
