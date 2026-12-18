package nl.ncaj.compose.resource.ico

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.coroutines.runBlocking
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.util.concurrent.ConcurrentHashMap
import javax.imageio.ImageIO

internal actual fun IntArray.toImageBitmap(width: Int, height: Int): ImageBitmap {
    val img = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
    img.setRGB(0, 0, width, height, this, 0, width)
    return img.toComposeImageBitmap()
}

internal actual fun decodePngToArgb(bytes: ByteArray): IntArray {
    val img = checkNotNull(ImageIO.read(ByteArrayInputStream(bytes))) {
        "Failed to decode PNG image inside ICO"
    }
    val pixels = IntArray(img.width * img.height)
    img.getRGB(0, 0, img.width, img.height, pixels, 0, img.width)
    return pixels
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
