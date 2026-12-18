package nl.ncaj.compose.resource.ico

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.runBlocking
import java.util.concurrent.ConcurrentHashMap

internal actual fun IntArray.toImageBitmap(width: Int, height: Int): ImageBitmap {
    return Bitmap.createBitmap(this, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
}

internal actual fun decodePngToArgb(bytes: ByteArray): IntArray {
    val options = BitmapFactory.Options().apply {
        inPremultiplied = false
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val bitmap = checkNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)) {
        "Failed to decode PNG image inside ICO"
    }
    try {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return pixels
    } finally {
        bitmap.recycle()
    }
}

private val resourceCache = ConcurrentHashMap<Any, Any>()

@Composable
internal actual fun <T : Any> rememberResourceState(
    key1: Any,
    getDefault: () -> T,
    block: suspend () -> T,
): State<T> {
    return remember(key1) {
        @Suppress("UNCHECKED_CAST")
        val value = resourceCache.computeIfAbsent(key1) {
            runBlocking { block() }
        } as T
        mutableStateOf(value)
    }
}
