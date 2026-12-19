package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.RegisterMnemonic
import nl.ncaj.theme.win9x.groupingBorder
import kotlin.math.max

internal fun shouldShowGroupingLabel(label: String?): Boolean = !label.isNullOrBlank()

internal fun resolveGroupingContentConstraints(
    constraints: Constraints,
    halfTextHeight: Int,
): Constraints {
    val maxHeight = if (constraints.hasBoundedHeight) {
        (constraints.maxHeight - halfTextHeight).coerceAtLeast(0)
    } else {
        Constraints.Infinity
    }
    val minHeight = (constraints.minHeight - halfTextHeight).coerceIn(0, maxHeight)
    return constraints.copy(
        minHeight = minHeight,
        maxHeight = maxHeight,
    )
}

@Composable
fun Grouping(
    modifier: Modifier = Modifier,
    label: String? = null,
    labelAlignment: Alignment.Horizontal = Alignment.Start,
    enabled: Boolean = true,
    mnemonic: Char? = null,
    content: @Composable () -> Unit,
) {
    val contentFocusRequester = remember { FocusRequester() }
    val effectiveEnabled = LocalContentEnabled.current && enabled

    if (!shouldShowGroupingLabel(label)) {
        Box(
            modifier = modifier
                .groupingBorder()
                .padding(8.dp)
                .focusRequester(contentFocusRequester)
                .focusProperties { canFocus = false }
                .focusTarget(),
        ) {
            CompositionLocalProvider(LocalContentEnabled provides effectiveEnabled) {
                content()
            }
        }
        return
    }

    RegisterMnemonic(mnemonic = mnemonic, enabled = effectiveEnabled) {
        contentFocusRequester.requestFocus()
    }

    with(LocalDensity.current) {
        var textSize by remember { mutableStateOf(IntSize.Zero) }
        var availableLabelSpace by remember { mutableIntStateOf(0) }

        val textHorizontalPadding = 10.dp.roundToPx()
        val textHorizontalSpacing = 2.dp.roundToPx()
        val textXOffset = labelAlignment.align(textSize.width, availableLabelSpace, LayoutDirection.Ltr)

        val shape = GenericShape { size, _ ->
            if (textSize.width > 0 && textSize.height > 0) {
                lineTo((textXOffset + textHorizontalPadding.toFloat()) - textHorizontalSpacing, 0f)
                relativeLineTo(0f, textSize.height.toFloat())
                relativeLineTo(textSize.width.toFloat() + textHorizontalSpacing, 0f)
                relativeLineTo(0f, -textSize.height.toFloat())
            }
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
        }

        Layout(
            modifier = modifier,
            content = {
                Text(
                    text = label.orEmpty(),
                    enabled = effectiveEnabled,
                    mnemonic = mnemonic,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                )
                Box(
                    Modifier
                        .clip(shape)
                        .groupingBorder()
                        .padding(
                            start = 8.dp,
                            top = if (textSize.height > 0) textSize.height.toDp() else 8.dp,
                            end = 8.dp,
                            bottom = 8.dp,
                        )
                        .focusRequester(contentFocusRequester)
                        .focusProperties { canFocus = false }
                        .focusTarget(),
                ) {
                    CompositionLocalProvider(LocalContentEnabled provides effectiveEnabled) {
                        content()
                    }
                }
            },
            measurePolicy = { measurables, constraints ->
                val textMaxWidth = if (constraints.hasBoundedWidth) {
                    (constraints.maxWidth - (textHorizontalPadding * 2)).coerceAtLeast(0)
                } else {
                    Constraints.Infinity
                }
                val textConstraints = Constraints(
                    maxWidth = textMaxWidth,
                    maxHeight = constraints.maxHeight,
                )
                val textPlaceable = measurables[0].measure(textConstraints)
                val halfTextSize = textPlaceable.height / 2
                textSize = IntSize(textPlaceable.width, textPlaceable.height)

                val contentConstraints = resolveGroupingContentConstraints(
                    constraints = constraints,
                    halfTextHeight = halfTextSize,
                )
                val contentPlaceable = measurables[1].measure(contentConstraints)

                val labelSpace = (contentPlaceable.width - (textHorizontalPadding * 2)).coerceAtLeast(0)
                availableLabelSpace = labelSpace

                val width = max(contentPlaceable.width, textPlaceable.width)
                val height = contentPlaceable.height + halfTextSize
                layout(width, height) {
                    val textX = labelAlignment.align(
                        textPlaceable.width,
                        labelSpace,
                        LayoutDirection.Ltr,
                    )
                    textPlaceable.place(textX + textHorizontalPadding, 0)
                    contentPlaceable.place(0, halfTextSize)
                }
            },
        )
    }
}
