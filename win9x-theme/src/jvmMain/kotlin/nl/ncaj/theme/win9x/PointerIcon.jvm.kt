package nl.ncaj.theme.win9x

import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import java.awt.Cursor
import java.awt.Point
import java.awt.Toolkit
import java.awt.image.BaseMultiResolutionImage
import java.awt.image.BufferedImage
import java.util.concurrent.ConcurrentHashMap

private val customPointerCache = ConcurrentHashMap<Pair<CursorBitmap, PointerFallback>, PointerIcon>()
private val systemPointerCache = ConcurrentHashMap<PointerFallback, PointerIcon>()

internal actual fun createCustomPointerIcon(
    bitmap: CursorBitmap,
    fallback: PointerFallback,
): PointerIcon = customPointerCache.computeIfAbsent(bitmap to fallback) {
    PointerIcon(bitmap.toAwtCursor(fallback.toAwtCursorType()))
}

internal actual fun createSystemPointerIcon(fallback: PointerFallback): PointerIcon =
    systemPointerCache.computeIfAbsent(fallback) {
        PointerIcon(Cursor.getPredefinedCursor(fallback.toAwtCursorType()))
    }

private class IconRef(var value: PointerIcon)

@NonRestartableComposable
@Composable
actual fun Modifier.win9xPointerHoverIcon(
    icon: PointerIcon,
    overrideDescendants: Boolean,
): Modifier {
    val lastApplied = remember { IconRef(icon) }
    var revision by remember { mutableIntStateOf(0) }
    // Observe revision so the follow-up pass after a bounce recomposes this modifier chain.
    val needsBounce = (revision >= 0) && (lastApplied.value !== icon) && (lastApplied.value == icon)
    // Compose Desktop's AwtCursor.equals compares only Cursor.getType(), which is
    // Cursor.CUSTOM_CURSOR (-1) for every custom AWT cursor. Commit PointerIcon.Default on this
    // pass first so HoverIconModifierNode.setIcon sees a non-equal icon, then immediately advance
    // `revision` in SideEffect (after the applier has updated the node) to commit `icon`.
    val effectiveIcon = if (needsBounce) PointerIcon.Default else icon

    SideEffect {
        lastApplied.value = effectiveIcon
        if (needsBounce) {
            revision++
        }
    }

    return this.pointerHoverIcon(effectiveIcon, overrideDescendants)
}

private fun PointerFallback.toAwtCursorType(): Int = when (this) {
    PointerFallback.Default, PointerFallback.UpArrow -> Cursor.DEFAULT_CURSOR
    PointerFallback.Help -> Cursor.HAND_CURSOR
    PointerFallback.Progress, PointerFallback.Wait -> Cursor.WAIT_CURSOR
    PointerFallback.Crosshair -> Cursor.CROSSHAIR_CURSOR
    PointerFallback.Text -> Cursor.TEXT_CURSOR
    PointerFallback.NotAllowed -> Cursor.DEFAULT_CURSOR
    PointerFallback.VerticalResize -> Cursor.N_RESIZE_CURSOR
    PointerFallback.HorizontalResize -> Cursor.E_RESIZE_CURSOR
    PointerFallback.NorthWestSouthEastResize -> Cursor.SE_RESIZE_CURSOR
    PointerFallback.NorthEastSouthWestResize -> Cursor.NE_RESIZE_CURSOR
    PointerFallback.Move -> Cursor.MOVE_CURSOR
    PointerFallback.Hand -> Cursor.HAND_CURSOR
}

private fun CursorBitmap.toAwtCursor(fallbackType: Int): Cursor = runCatching {
    val toolkit = Toolkit.getDefaultToolkit()
    val img1x = renderScaled(scale = 1)
    val img2x = renderScaled(scale = 2)
    val hotspot = Point(hotspotX, hotspotY)
    runCatching {
        toolkit.createCustomCursor(BaseMultiResolutionImage(img1x, img2x), hotspot, name)
    }.getOrElse {
        toolkit.createCustomCursor(img1x, hotspot, name)
    }
}.getOrElse {
    Cursor.getPredefinedCursor(fallbackType)
}

private fun CursorBitmap.renderScaled(scale: Int): BufferedImage {
    val image = BufferedImage(width * scale, height * scale, BufferedImage.TYPE_INT_ARGB)
    val argbPalette = palette.mapValues { (_, color) ->
        if (color.alpha <= 0f) 0 else color.toArgb()
    }
    rows.forEachIndexed { y, row ->
        row.forEachIndexed { x, ch ->
            val argb = argbPalette[ch] ?: 0
            if (argb != 0) {
                val baseX = x * scale
                val baseY = y * scale
                for (dy in 0 until scale) {
                    for (dx in 0 until scale) {
                        image.setRGB(baseX + dx, baseY + dy, argb)
                    }
                }
            }
        }
    }
    return image
}
