package nl.ncaj.compose.resource.ico

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isUnspecified
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.DefaultAlpha
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.IntSize
import org.jetbrains.compose.resources.InternalResourceApi
import org.jetbrains.compose.resources.MissingResourceException
import org.jetbrains.compose.resources.Resource
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.readResourceBytes
import kotlin.math.roundToInt

/**
 * Represents an `.ico` or `.cur` resource.
 *
 * @param id The identifier of the ico resource.
 * @param path The path of resource associated with the ico resource.
 *
 * @see Resource
 */
@Immutable
class IcoResource(val id: String, val path: String) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as IcoResource
        return id == other.id && path == other.path
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + path.hashCode()
        return result
    }

    override fun toString(): String = "IcoResource(id=$id, path=$path)"
}

/**
 * Optional maximum bit depth (e.g., `4` for 16-color or `8` for 256-color) preferred when
 * selecting an image from a multi-variant `.ico` resource. When `null` (the default), the
 * highest available color depth at the best-fitting resolution is chosen.
 */
val LocalIcoMaxBitsPerPixel = compositionLocalOf<Int?> { null }

private data class IcoCacheKey(val resource: IcoResource)
private data class IcoBitmapsCacheKey(val resource: IcoResource)

/**
 * Loads and decodes an [Ico] using the specified [IcoResource].
 *
 * @param resource The ico resource to be used.
 *
 * @return The decoded [Ico] object.
 *
 * @throws MissingResourceException if the specified resource is not found.
 */
@OptIn(InternalResourceApi::class)
@Composable
fun Ico(resource: IcoResource): Ico {
    val ico by rememberResourceState(IcoCacheKey(resource), { emptyIco }) {
        IcoReader.read(readResourceBytes(resource.path))
    }
    return ico
}

internal expect fun IntArray.toImageBitmap(width: Int, height: Int): ImageBitmap

@Composable
internal expect fun <T : Any> rememberResourceState(
    key1: Any,
    getDefault: () -> T,
    block: suspend () -> T,
): State<T>

internal val emptyImageBitmap: ImageBitmap by lazy { ImageBitmap(1, 1) }

/**
 * Returns a size-aware [Painter] for the given [IcoResource] that automatically selects
 * the best-fitting image variant for its actual draw size.
 */
@Composable
fun painterResource(
    resource: IcoResource,
    filterQuality: FilterQuality = DrawScope.DefaultFilterQuality,
): Painter {
    val bitmaps = icoBitmapResource(resource)
    val maxBitsPerPixel = LocalIcoMaxBitsPerPixel.current
    return remember(bitmaps, maxBitsPerPixel, filterQuality) {
        IcoPainter(bitmaps, maxBitsPerPixel, filterQuality)
    }
}

/**
 * Returns a [BitmapPainter] for the best-fitting image variant in [resource] for the given [size].
 */
@Composable
fun painterResource(
    resource: IcoResource,
    size: Size,
    filterQuality: FilterQuality = DrawScope.DefaultFilterQuality,
): BitmapPainter {
    val res = icoBitmapResource(resource)
    val maxBitsPerPixel = LocalIcoMaxBitsPerPixel.current
    return remember(res, size, maxBitsPerPixel, filterQuality) {
        BitmapPainter(
            image = res.findFittingImage(size, maxBitsPerPixel)?.image ?: emptyImageBitmap,
            filterQuality = filterQuality,
        )
    }
}

@OptIn(InternalResourceApi::class)
@Composable
fun icoBitmapResource(resource: IcoResource): List<IcoBitmap> {
    val bitmaps by rememberResourceState(IcoBitmapsCacheKey(resource), { emptyList<IcoBitmap>() }) {
        IcoReader.read(readResourceBytes(resource.path))
            .images
            .map { image ->
                val bitmap = image.pngBytes?.decodeToImageBitmap()
                    ?: image.data.toImageBitmap(image.width, image.height)
                IcoBitmap(
                    image = bitmap,
                    colorCount = image.colorCount,
                    bitsPerPixel = image.bitsPerPixel,
                )
            }
    }
    return bitmaps
}

class IcoBitmap internal constructor(
    val image: ImageBitmap,
    val colorCount: Int,
    val bitsPerPixel: Int = 0,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as IcoBitmap
        return image == other.image &&
            colorCount == other.colorCount &&
            bitsPerPixel == other.bitsPerPixel
    }

    override fun hashCode(): Int {
        var result = image.hashCode()
        result = 31 * result + colorCount
        result = 31 * result + bitsPerPixel
        return result
    }

    override fun toString(): String =
        "IcoBitmap(size=${image.width}x${image.height}, colorCount=$colorCount, bitsPerPixel=$bitsPerPixel)"
}

/**
 * A [Painter] that holds all decoded [IcoBitmap] variants of an `.ico` resource and draws
 * the variant that best matches the target draw [Size].
 */
class IcoPainter internal constructor(
    private val bitmaps: List<IcoBitmap>,
    private val maxBitsPerPixel: Int? = null,
    private val filterQuality: FilterQuality = DrawScope.DefaultFilterQuality,
) : Painter() {
    private var alpha: Float = DefaultAlpha
    private var colorFilter: ColorFilter? = null

    override val intrinsicSize: Size = bitmaps
        .findFittingImage(Size.Unspecified, maxBitsPerPixel)
        ?.let { Size(it.image.width.toFloat(), it.image.height.toFloat()) }
        ?: Size.Unspecified

    override fun applyAlpha(alpha: Float): Boolean {
        this.alpha = alpha
        return true
    }

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean {
        this.colorFilter = colorFilter
        return true
    }

    override fun DrawScope.onDraw() {
        val selected = bitmaps.findFittingImage(size, maxBitsPerPixel) ?: return
        val dstWidth = size.width.roundToInt()
        val dstHeight = size.height.roundToInt()
        if (dstWidth <= 0 || dstHeight <= 0) return
        drawImage(
            image = selected.image,
            dstSize = IntSize(dstWidth, dstHeight),
            alpha = alpha,
            colorFilter = colorFilter,
            filterQuality = filterQuality,
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as IcoPainter
        return bitmaps == other.bitmaps &&
            maxBitsPerPixel == other.maxBitsPerPixel &&
            filterQuality == other.filterQuality
    }

    override fun hashCode(): Int {
        var result = bitmaps.hashCode()
        result = 31 * result + (maxBitsPerPixel ?: 0)
        result = 31 * result + filterQuality.hashCode()
        return result
    }
}

private val areaComparator = compareBy<IcoBitmap> { it.image.width * it.image.height }
private val qualityComparator = compareBy<IcoBitmap>({ it.bitsPerPixel }, { it.colorCount })

internal fun List<IcoBitmap>.findFittingImage(
    size: Size,
    maxBitsPerPixel: Int? = null,
): IcoBitmap? {
    if (isEmpty()) return null

    val eligible = if (maxBitsPerPixel != null) {
        filter { it.bitsPerPixel <= maxBitsPerPixel }.ifEmpty { this }
    } else {
        this
    }

    if (size.isUnspecified || !size.width.isFinite() || !size.height.isFinite() || size.width <= 0f || size.height <= 0f) {
        return eligible.maxWithOrNull(areaComparator.then(qualityComparator))
    }

    val targetWidth = size.width.roundToInt()
    val targetHeight = size.height.roundToInt()

    val fitting = eligible.filter { it.image.width <= targetWidth && it.image.height <= targetHeight }
    if (fitting.isNotEmpty()) {
        return fitting.maxWithOrNull(areaComparator.then(qualityComparator))
    }

    // All variants are larger than the target size; choose the smallest one (preferring higher quality on ties).
    return eligible.minWithOrNull(areaComparator.then(qualityComparator.reversed()))
}
