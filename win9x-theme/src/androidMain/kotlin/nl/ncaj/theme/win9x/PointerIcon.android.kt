package nl.ncaj.theme.win9x

import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon

internal actual fun createCustomPointerIcon(
    bitmap: CursorBitmap,
    fallback: PointerFallback,
): PointerIcon = createSystemPointerIcon(fallback)

internal actual fun createSystemPointerIcon(fallback: PointerFallback): PointerIcon = when (fallback) {
    PointerFallback.Text -> PointerIcon.Text
    PointerFallback.Hand, PointerFallback.Help -> PointerIcon.Hand
    PointerFallback.Crosshair -> PointerIcon.Crosshair
    else -> PointerIcon.Default
}

@NonRestartableComposable
@Composable
actual fun Modifier.win9xPointerHoverIcon(
    icon: PointerIcon,
    overrideDescendants: Boolean,
): Modifier = this.pointerHoverIcon(icon, overrideDescendants)
