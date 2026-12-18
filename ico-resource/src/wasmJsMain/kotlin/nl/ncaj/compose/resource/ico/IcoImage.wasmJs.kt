package nl.ncaj.compose.resource.ico

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo

internal actual fun IntArray.toImageBitmap(width: Int, height: Int): ImageBitmap {
    val rgba = ByteArray(width * height * 4)
    for (i in 0 until (width * height)) {
        val argb = this[i]
        val base = i * 4
        rgba[base] = ((argb ushr 16) and 0xFF).toByte()     // R
        rgba[base + 1] = ((argb ushr 8) and 0xFF).toByte()  // G
        rgba[base + 2] = (argb and 0xFF).toByte()           // B
        rgba[base + 3] = ((argb ushr 24) and 0xFF).toByte() // A
    }
    val imageInfo = ImageInfo(width, height, ColorType.RGBA_8888, ColorAlphaType.UNPREMUL)
    val image = Image.makeRaster(imageInfo, rgba, width * 4)
    return try {
        image.toComposeImageBitmap()
    } finally {
        image.close()
    }
}

internal actual fun decodePngToArgb(bytes: ByteArray): IntArray {
    val image = Image.makeFromEncoded(bytes)
    try {
        val width = image.width
        val height = image.height
        val info = ImageInfo(width, height, ColorType.RGBA_8888, ColorAlphaType.UNPREMUL)
        val bitmap = Bitmap()
        try {
            check(bitmap.allocPixels(info)) { "Failed to allocate bitmap for PNG decoding" }
            check(image.readPixels(bitmap)) { "Failed to read pixels from decoded PNG" }
            val rgba = checkNotNull(bitmap.readPixels(info, width * 4, 0, 0)) {
                "Failed to extract pixels from decoded PNG"
            }
            return IntArray(width * height) { i ->
                val base = i * 4
                val r = rgba[base].toInt() and 0xFF
                val g = rgba[base + 1].toInt() and 0xFF
                val b = rgba[base + 2].toInt() and 0xFF
                val a = rgba[base + 3].toInt() and 0xFF
                (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        } finally {
            bitmap.close()
        }
    } finally {
        image.close()
    }
}

private val loaderScope = CoroutineScope(SupervisorJob())
private val resourceCache = mutableMapOf<Any, Any>()
private val inFlightLoads = mutableMapOf<Any, Deferred<Any>>()

@Composable
internal actual fun <T : Any> rememberResourceState(
    key1: Any,
    getDefault: () -> T,
    block: suspend () -> T,
): State<T> {
    val scope = rememberCoroutineScope()
    return remember(key1) {
        @Suppress("UNCHECKED_CAST")
        val cached = resourceCache[key1] as? T
        if (cached != null) return@remember mutableStateOf(cached)

        val mutableState = mutableStateOf(getDefault())
        val deferred = inFlightLoads.getOrPut(key1) {
            loaderScope.async {
                try {
                    block().also { resourceCache[key1] = it }
                } finally {
                    inFlightLoads -= key1
                }
            }
        }
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            @Suppress("UNCHECKED_CAST")
            mutableState.value = deferred.await() as T
        }
        mutableState
    }
}
