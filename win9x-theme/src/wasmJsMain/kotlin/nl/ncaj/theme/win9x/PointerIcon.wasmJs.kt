package nl.ncaj.theme.win9x

import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.fromKeyword
import androidx.compose.ui.input.pointer.pointerHoverIcon

private val customPointerCache = mutableMapOf<Pair<CursorBitmap, PointerFallback>, PointerIcon>()
private val systemPointerCache = mutableMapOf<PointerFallback, PointerIcon>()

@OptIn(ExperimentalComposeUiApi::class)
internal actual fun createCustomPointerIcon(
    bitmap: CursorBitmap,
    fallback: PointerFallback,
): PointerIcon = customPointerCache.getOrPut(bitmap to fallback) {
    PointerIcon.fromKeyword(bitmap.toCssCursorValue(fallback.cssKeyword))
}

@OptIn(ExperimentalComposeUiApi::class)
internal actual fun createSystemPointerIcon(fallback: PointerFallback): PointerIcon =
    systemPointerCache.getOrPut(fallback) {
        PointerIcon.fromKeyword(fallback.cssKeyword)
    }

@NonRestartableComposable
@Composable
actual fun Modifier.win9xPointerHoverIcon(
    icon: PointerIcon,
    overrideDescendants: Boolean,
): Modifier = this.pointerHoverIcon(icon, overrideDescendants)
