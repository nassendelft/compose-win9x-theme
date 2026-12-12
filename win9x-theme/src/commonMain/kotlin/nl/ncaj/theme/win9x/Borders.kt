package nl.ncaj.theme.win9x


import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

fun Modifier.groupingBorder() = composed {
    win9xBorder(
        outerStartTop = Win9xTheme.colorScheme.buttonShadow,
        innerStartTop = Win9xTheme.colorScheme.buttonHighlight,
        outerEndBottom = Win9xTheme.colorScheme.buttonHighlight,
        innerEndBottom = Win9xTheme.colorScheme.buttonShadow,
        borderWidth = Win9xTheme.borderWidthPx,
    )
}

fun Modifier.windowBorder() = composed {
    win9xBorder(
        outerStartTop = Win9xTheme.colorScheme.buttonLight,
        innerStartTop = Win9xTheme.colorScheme.buttonHighlight,
        outerEndBottom = Win9xTheme.colorScheme.buttonDarkShadow,
        innerEndBottom = Win9xTheme.colorScheme.buttonShadow,
        borderWidth = Win9xTheme.borderWidthPx,
    )
}

fun Modifier.sunkenBorder(size: Dp = Dp.Unspecified) = composed {
    val resolvedSize = if (size == Dp.Unspecified) Win9xTheme.borderWidthDp else size
    win9xBorder(
        outerStartTop = Win9xTheme.colorScheme.buttonShadow,
        innerStartTop = Win9xTheme.colorScheme.buttonDarkShadow,
        outerEndBottom = Win9xTheme.colorScheme.buttonHighlight,
        innerEndBottom = Win9xTheme.colorScheme.buttonLight,
        borderWidth = with(LocalDensity.current) { resolvedSize.toPx() },
    )
        .padding(resolvedSize)
}

fun Modifier.readOnlyBorder(size: Dp = Dp.Unspecified) = composed {
    val resolvedSize = if (size == Dp.Unspecified) Win9xTheme.borderWidthDp else size
    win9xBorder(
        win9xBorder = buttonPressedBorderSpec(
            colorScheme = Win9xTheme.colorScheme,
            borderWidth = with(LocalDensity.current) { resolvedSize.toPx() },
        )
    )
        .padding(resolvedSize)
}

fun Modifier.defaultButtonBorder(pressed: Boolean = false) = composed {
    val colorScheme = Win9xTheme.colorScheme
    val singleBorderWidthPx = Win9xTheme.singleBorderWidthPx
    val borderWidthPx = Win9xTheme.borderWidthPx
    this.drawWithCache {
        onDrawBehind {
            if (pressed) {
                drawWin9xBorder(
                    outerStartTop = colorScheme.windowFrame,
                    innerStartTop = colorScheme.buttonShadow,
                    outerEndBottom = colorScheme.windowFrame,
                    innerEndBottom = colorScheme.buttonShadow,
                    borderWidth = borderWidthPx,
                )
            } else {
                drawWin9xBorder(
                    outerStartTop = colorScheme.windowFrame,
                    innerStartTop = null,
                    outerEndBottom = colorScheme.windowFrame,
                    innerEndBottom = null,
                    borderWidth = singleBorderWidthPx,
                )
                if (size.width > singleBorderWidthPx * 2f && size.height > singleBorderWidthPx * 2f) {
                    inset(singleBorderWidthPx) {
                        drawWin9xBorder(
                            outerStartTop = colorScheme.buttonHighlight,
                            innerStartTop = colorScheme.buttonLight,
                            outerEndBottom = colorScheme.buttonDarkShadow,
                            innerEndBottom = colorScheme.buttonShadow,
                            borderWidth = borderWidthPx,
                        )
                    }
                }
            }
        }
    }
}

fun Modifier.flatControlBorder() = composed {
    win9xBorder(
        outerStartTop = Win9xTheme.colorScheme.windowFrame,
        outerEndBottom = Win9xTheme.colorScheme.windowFrame,
        borderWidth = Win9xTheme.singleBorderWidthPx,
    )
}

fun Modifier.popupBorder() = composed {
    win9xBorder(
        outerStartTop = Win9xTheme.colorScheme.windowFrame,
        outerEndBottom = Win9xTheme.colorScheme.windowFrame,
        borderWidth = Win9xTheme.singleBorderWidthPx,
    )
}

internal fun buttonNormalBorderSpec(
    colorScheme: ColorScheme,
    borderWidth: Float,
) = Win9xBorder(
    outerStartTop = colorScheme.buttonHighlight,
    innerStartTop = colorScheme.buttonLight,
    innerEndBottom = colorScheme.buttonShadow,
    outerEndBottom = colorScheme.buttonDarkShadow,
    borderWidth = borderWidth,
)

internal fun buttonPressedBorderSpec(
    colorScheme: ColorScheme,
    borderWidth: Float,
) = Win9xBorder(
    outerStartTop = colorScheme.buttonDarkShadow,
    innerStartTop = colorScheme.buttonShadow,
    innerEndBottom = colorScheme.buttonLight,
    outerEndBottom = colorScheme.buttonHighlight,
    borderWidth = borderWidth,
)

internal fun innerButtonNormalBorderSpec(
    colorScheme: ColorScheme,
    borderWidth: Float,
) = Win9xBorder(
    outerStartTop = colorScheme.buttonLight,
    innerStartTop = colorScheme.buttonHighlight,
    innerEndBottom = colorScheme.buttonShadow,
    outerEndBottom = colorScheme.buttonDarkShadow,
    borderWidth = borderWidth,
)

internal fun innerButtonPressedBorderSpec(
    colorScheme: ColorScheme,
    singleBorderWidth: Float,
) = Win9xBorder(
    outerStartTop = colorScheme.buttonShadow,
    outerEndBottom = colorScheme.buttonShadow,
    borderWidth = singleBorderWidth,
)

internal fun Modifier.buttonNormalBorder() = composed {
    win9xBorder(buttonNormalBorderSpec(Win9xTheme.colorScheme, Win9xTheme.borderWidthPx))
}

internal fun Modifier.buttonPressedBorder() = composed {
    win9xBorder(buttonPressedBorderSpec(Win9xTheme.colorScheme, Win9xTheme.borderWidthPx))
}

fun Modifier.statusBarBorder() = composed {
    win9xBorder(
        outerStartTop = Win9xTheme.colorScheme.buttonShadow,
        outerEndBottom = Win9xTheme.colorScheme.buttonHighlight,
        borderWidth = Win9xTheme.singleBorderWidthPx,
    )
}

fun Modifier.win9xBorder(
    win9xBorder: Win9xBorder
) = this.win9xBorder(
    outerStartTop = win9xBorder.outerStartTop,
    innerStartTop = win9xBorder.innerStartTop,
    outerEndBottom = win9xBorder.outerEndBottom,
    innerEndBottom = win9xBorder.innerEndBottom,
    borderWidth = win9xBorder.borderWidth
)

internal fun Modifier.win9xBorder(
    outerStartTop: Color,
    outerEndBottom: Color,
    innerStartTop: Color? = null,
    innerEndBottom: Color? = null,
    borderWidth: Float,
) = this.drawWithCache {
    onDrawBehind {
        drawWin9xBorder(outerStartTop, innerStartTop, outerEndBottom, innerEndBottom, borderWidth)
    }
}

internal fun resolveBorderStrokeWidth(
    borderWidth: Float,
    innerStartTop: Color?,
    innerEndBottom: Color?,
): Float {
    val hasInner = innerStartTop != null || innerEndBottom != null
    return if (hasInner) borderWidth / 2f else borderWidth
}

internal fun DrawScope.drawWin9xBorder(
    outerStartTop: Color,
    innerStartTop: Color?,
    outerEndBottom: Color,
    innerEndBottom: Color?,
    borderWidth: Float,
) {
    val strokeWidth = resolveBorderStrokeWidth(borderWidth, innerStartTop, innerEndBottom)
    val halfStrokeWidth = strokeWidth / 2f
    drawLine(
        color = outerStartTop,
        start = Offset(halfStrokeWidth, 0f),
        end = Offset(halfStrokeWidth, size.height - strokeWidth),
        strokeWidth = strokeWidth
    )
    drawLine(
        color = outerStartTop,
        start = Offset(strokeWidth, halfStrokeWidth),
        end = Offset(size.width - strokeWidth, halfStrokeWidth),
        strokeWidth = strokeWidth
    )
    innerStartTop?.let {
        drawLine(
            color = innerStartTop,
            start = Offset(strokeWidth + halfStrokeWidth, strokeWidth),
            end = Offset(strokeWidth + halfStrokeWidth, size.height - strokeWidth - strokeWidth),
            strokeWidth = strokeWidth
        )
        drawLine(
            color = innerStartTop,
            start = Offset(
                x = strokeWidth + halfStrokeWidth + halfStrokeWidth,
                y = strokeWidth + halfStrokeWidth
            ),
            end = Offset(size.width - (strokeWidth * 2), strokeWidth + halfStrokeWidth),
            strokeWidth = strokeWidth
        )
    }
    drawLine(
        color = outerEndBottom,
        start = Offset(0f, size.height - halfStrokeWidth),
        end = Offset(size.width, size.height - halfStrokeWidth),
        strokeWidth = strokeWidth
    )
    drawLine(
        color = outerEndBottom,
        start = Offset(size.width - halfStrokeWidth, size.height),
        end = Offset(size.width - halfStrokeWidth, 0f),
        strokeWidth = strokeWidth
    )
    innerEndBottom?.let {
        drawLine(
            color = innerEndBottom,
            start = Offset(strokeWidth, size.height - strokeWidth - halfStrokeWidth),
            end = Offset(size.width - strokeWidth, size.height - strokeWidth - halfStrokeWidth),
            strokeWidth = strokeWidth
        )
        drawLine(
            color = innerEndBottom,
            start = Offset(size.width - strokeWidth - halfStrokeWidth, strokeWidth),
            end = Offset(size.width - strokeWidth - halfStrokeWidth, size.height - strokeWidth),
            strokeWidth = strokeWidth
        )
    }
}

@Immutable
class Win9xBorder(
    val outerStartTop: Color,
    val outerEndBottom: Color,
    val innerStartTop: Color? = null,
    val innerEndBottom: Color? = null,
    val borderWidth: Float
) {
    fun copy(
        outerStartTop: Color = this.outerStartTop,
        outerEndBottom: Color = this.outerEndBottom,
        innerStartTop: Color? = this.innerStartTop,
        innerEndBottom: Color? = this.innerEndBottom,
        borderWidth: Float = this.borderWidth
    ) = Win9xBorder(outerStartTop, outerEndBottom, innerStartTop, innerEndBottom, borderWidth)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Win9xBorder) return false
        return outerStartTop == other.outerStartTop &&
            outerEndBottom == other.outerEndBottom &&
            innerStartTop == other.innerStartTop &&
            innerEndBottom == other.innerEndBottom &&
            borderWidth == other.borderWidth
    }

    override fun hashCode(): Int {
        var result = outerStartTop.hashCode()
        result = 31 * result + outerEndBottom.hashCode()
        result = 31 * result + (innerStartTop?.hashCode() ?: 0)
        result = 31 * result + (innerEndBottom?.hashCode() ?: 0)
        result = 31 * result + borderWidth.hashCode()
        return result
    }
}
