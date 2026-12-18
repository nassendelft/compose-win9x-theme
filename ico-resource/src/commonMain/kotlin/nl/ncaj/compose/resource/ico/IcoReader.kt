package nl.ncaj.compose.resource.ico

import kotlinx.io.Buffer
import kotlinx.io.Source
import kotlinx.io.readByteString
import kotlinx.io.readIntLe
import kotlinx.io.readShortLe
import kotlin.math.abs

class Ico internal constructor(
    val type: IconType,
    val images: List<IcoImage>,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as Ico

        if (type != other.type) return false
        if (images != other.images) return false

        return true
    }

    override fun hashCode(): Int {
        var result = type.hashCode()
        result = 31 * result + images.hashCode()
        return result
    }

    override fun toString(): String = "Ico(type=$type, images=$images)"
}

class IcoImage internal constructor(
    data: IntArray?,
    val width: Int,
    val height: Int,
    val colorCount: Int,
    val bitsPerPixel: Int,
    val hotspotX: Int = 0,
    val hotspotY: Int = 0,
    internal val pngBytes: ByteArray? = null,
) {
    private val decodedData: IntArray by lazy {
        data ?: decodePngToArgb(checkNotNull(pngBytes) { "Missing image pixel data" })
    }

    val data: IntArray
        get() = decodedData

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as IcoImage

        if (width != other.width) return false
        if (height != other.height) return false
        if (colorCount != other.colorCount) return false
        if (bitsPerPixel != other.bitsPerPixel) return false
        if (hotspotX != other.hotspotX) return false
        if (hotspotY != other.hotspotY) return false
        if (pngBytes != null && other.pngBytes != null) {
            return pngBytes.contentEquals(other.pngBytes)
        }
        if ((pngBytes != null) != (other.pngBytes != null)) {
            return false
        }
        return data.contentEquals(other.data)
    }

    override fun hashCode(): Int {
        var result = width
        result = 31 * result + height
        result = 31 * result + colorCount
        result = 31 * result + bitsPerPixel
        result = 31 * result + hotspotX
        result = 31 * result + hotspotY
        result = 31 * result + (pngBytes?.contentHashCode() ?: data.contentHashCode())
        return result
    }

    override fun toString(): String =
        "IcoImage(width=$width, height=$height, colorCount=$colorCount, bitsPerPixel=$bitsPerPixel, hotspot=($hotspotX,$hotspotY), isPng=${pngBytes != null})"
}

internal val emptyIco = Ico(IconType.ICON, emptyList())

internal expect fun decodePngToArgb(bytes: ByteArray): IntArray

// https://en.wikipedia.org/wiki/ICO_(file_format)
// https://en.wikipedia.org/wiki/BMP_file_format
// https://devblogs.microsoft.com/oldnewthing/20101018-00/?p=12513
object IcoReader {
    private const val HEADER_SIZE = 6
    private const val DIRECTORY_ENTRY_SIZE = 16
    private const val BITMAP_INFO_HEADER_SIZE = 40
    private const val BI_RGB = 0
    private const val BI_BITFIELDS = 3
    private val VALID_BIT_COUNTS = setOf(1, 4, 8, 16, 24, 32)
    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )

    fun read(file: ByteArray): Ico {
        check(file.size >= HEADER_SIZE) {
            "Invalid ICO file: expected at least $HEADER_SIZE bytes, got ${file.size}"
        }

        val headerSource: Source = Buffer().also { it.write(file, 0, HEADER_SIZE) }
        val reserved = headerSource.readShortLe().toInt() and 0xFFFF
        check(reserved == 0) { "Invalid ICO header: reserved field must be 0, was $reserved" }

        val iconType = IconType.fromIndex(headerSource.readShortLe())
        val imageCount = headerSource.readShortLe().toInt() and 0xFFFF

        val directoryEnd = HEADER_SIZE + (DIRECTORY_ENTRY_SIZE * imageCount)
        check(file.size >= directoryEnd) {
            "Invalid ICO file: truncated image directory (expected $directoryEnd bytes, got ${file.size})"
        }

        val imageDirectorySource: Source = Buffer().also { it.write(file, HEADER_SIZE, directoryEnd) }
        val entries = imageDirectorySource.readEntries(iconType, imageCount)

        val images = entries.map { entry ->
            check(entry.offset >= 0 && entry.size > 0 && entry.offset.toLong() + entry.size.toLong() <= file.size) {
                "Invalid ICO entry bounds: offset=${entry.offset}, size=${entry.size}, fileSize=${file.size}"
            }
            val entryBytes = file.copyOfRange(entry.offset, entry.offset + entry.size)
            readImage(entryBytes, entry)
        }
        return Ico(iconType, images)
    }

    private fun readImage(entryBytes: ByteArray, entry: IconDirectoryEntry): IcoImage {
        return if (isPng(entryBytes)) {
            readPngImage(entryBytes, entry)
        } else {
            readBmpImage(entryBytes, entry)
        }
    }

    private fun isPng(bytes: ByteArray): Boolean {
        if (bytes.size < PNG_SIGNATURE.size) return false
        for (i in PNG_SIGNATURE.indices) {
            if (bytes[i] != PNG_SIGNATURE[i]) return false
        }
        return true
    }

    private fun readPngImage(pngBytes: ByteArray, entry: IconDirectoryEntry): IcoImage {
        // PNG header: 8-byte signature + 4-byte IHDR length + 4-byte "IHDR" + 13-byte IHDR data + 4-byte CRC
        check(pngBytes.size >= 33) { "Invalid PNG image in ICO: truncated IHDR chunk" }

        val source: Source = Buffer().also { it.write(pngBytes, 8, 29) }
        val chunkLength = source.readInt()
        val chunkType = source.readInt()
        check(chunkLength == 13 && chunkType == 0x49484452) { // "IHDR"
            "Invalid PNG image in ICO: missing IHDR chunk"
        }

        val width = source.readInt()
        val height = source.readInt()
        val bitDepth = source.readByte().toInt() and 0xFF
        val colorType = source.readByte().toInt() and 0xFF

        check(width > 0 && height > 0) { "Invalid PNG dimensions: ${width}x$height" }

        val bitsPerPixel = when (colorType) {
            0 -> bitDepth          // Grayscale
            2 -> bitDepth * 3      // RGB
            3 -> bitDepth          // Indexed palette
            4 -> bitDepth * 2      // Grayscale + Alpha
            6 -> bitDepth * 4      // RGBA
            else -> 32
        }
        val colorCount = when {
            colorType == 3 -> 1 shl bitDepth.coerceAtMost(8)
            bitsPerPixel < 24 -> 1 shl bitsPerPixel
            else -> 1 shl 24
        }

        val hotspotX = (entry as? IconDirectoryEntry.Cursor)?.horizontalPixelOffset ?: 0
        val hotspotY = (entry as? IconDirectoryEntry.Cursor)?.verticalPixelOffset ?: 0

        return IcoImage(
            data = null,
            width = width,
            height = height,
            colorCount = colorCount,
            bitsPerPixel = bitsPerPixel,
            hotspotX = hotspotX,
            hotspotY = hotspotY,
            pngBytes = pngBytes,
        )
    }

    private fun readBmpImage(entryBytes: ByteArray, entry: IconDirectoryEntry): IcoImage {
        check(entryBytes.size >= BITMAP_INFO_HEADER_SIZE) {
            "Invalid BMP image in ICO: expected at least $BITMAP_INFO_HEADER_SIZE bytes, got ${entryBytes.size}"
        }

        val buffer = Buffer().also { it.write(entryBytes) }
        val source: Source = buffer

        // BITMAPINFOHEADER (40 bytes)
        val headerSize = source.readIntLe()
        check(headerSize == BITMAP_INFO_HEADER_SIZE) {
            "Unsupported BitmapInfoHeader size: $headerSize"
        }
        val bmpWidth = source.readIntLe()
        val rawBmpHeight = source.readIntLe()
        val planes = source.readShortLe().toInt() and 0xFFFF
        val bitCount = source.readShortLe().toInt() and 0xFFFF
        val compression = source.readIntLe()
        source.readIntLe() // biSizeImage
        source.readIntLe() // biXPelsPerMeter
        source.readIntLe() // biYPelsPerMeter
        val rawColorsUsed = source.readIntLe()
        source.readIntLe() // biClrImportant

        check(bmpWidth > 0) { "Bitmap width must be greater than zero" }
        check(rawBmpHeight != 0) { "Bitmap height must not be zero" }
        check(planes == 1) { "Color planes must be 1" }
        check(bitCount in VALID_BIT_COUNTS) { "Bit count must be one of 1, 4, 8, 16, 24, 32" }
        check(
            compression == BI_RGB ||
                (compression == BI_BITFIELDS && (bitCount == 16 || bitCount == 32))
        ) { "Unsupported compression: $compression" }

        val topDown = rawBmpHeight < 0
        val absBmpHeight = abs(rawBmpHeight)
        val imageWidth = bmpWidth
        val imageHeight = when {
            absBmpHeight == entry.height * 2 -> entry.height
            absBmpHeight == entry.height -> entry.height
            absBmpHeight >= 2 && absBmpHeight % 2 == 0 -> absBmpHeight / 2
            else -> absBmpHeight
        }
        check(imageHeight > 0) { "Bitmap height must be greater than zero" }

        var redMask = 0x7C00
        var greenMask = 0x03E0
        var blueMask = 0x001F
        if (compression == BI_BITFIELDS) {
            redMask = source.readIntLe()
            greenMask = source.readIntLe()
            blueMask = source.readIntLe()
        }

        val paletteSize = if (bitCount <= 8) {
            if (rawColorsUsed > 0) rawColorsUsed else (1 shl bitCount)
        } else {
            if (rawColorsUsed > 0) rawColorsUsed else 0
        }

        val colorPalette = if (bitCount <= 8) {
            IntArray(paletteSize) { source.readIntLe() or (0xFF shl 24) }
        } else {
            if (paletteSize > 0) {
                source.skip(paletteSize.toLong() * 4L)
            }
            IntArray(0)
        }

        val image = IntArray(imageWidth * imageHeight)
        val yRange = if (topDown) 0 until imageHeight else (imageHeight - 1) downTo 0
        val rowByteCount = ((imageWidth * bitCount + 31) / 32) * 4

        var hasEmbeddedAlpha = false

        when (bitCount) {
            1, 4, 8 -> {
                val pixelsPerByte = 8 / bitCount
                val indexMask = (1 shl bitCount) - 1
                for (y in yRange) {
                    val row = source.readByteString(rowByteCount)
                    val rowOffset = y * imageWidth
                    for (x in 0 until imageWidth) {
                        val byteIndex = x / pixelsPerByte
                        val shift = (pixelsPerByte - 1 - (x % pixelsPerByte)) * bitCount
                        val colorIndex = ((row[byteIndex].toInt() and 0xFF) ushr shift) and indexMask
                        check(colorIndex < colorPalette.size) {
                            "Palette index $colorIndex out of bounds (palette size ${colorPalette.size})"
                        }
                        image[rowOffset + x] = colorPalette[colorIndex]
                    }
                }
            }

            16 -> {
                for (y in yRange) {
                    val row = source.readByteString(rowByteCount)
                    val rowOffset = y * imageWidth
                    for (x in 0 until imageWidth) {
                        val base = x * 2
                        val pixel = (row[base].toInt() and 0xFF) or
                            ((row[base + 1].toInt() and 0xFF) shl 8)
                        val r = extractChannel(pixel, redMask)
                        val g = extractChannel(pixel, greenMask)
                        val b = extractChannel(pixel, blueMask)
                        image[rowOffset + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    }
                }
            }

            24 -> {
                for (y in yRange) {
                    val row = source.readByteString(rowByteCount)
                    val rowOffset = y * imageWidth
                    for (x in 0 until imageWidth) {
                        val base = x * 3
                        val b = row[base].toInt() and 0xFF
                        val g = row[base + 1].toInt() and 0xFF
                        val r = row[base + 2].toInt() and 0xFF
                        image[rowOffset + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    }
                }
            }

            32 -> {
                for (y in yRange) {
                    val row = source.readByteString(rowByteCount)
                    val rowOffset = y * imageWidth
                    for (x in 0 until imageWidth) {
                        val base = x * 4
                        if (compression == BI_BITFIELDS) {
                            val pixel = (row[base].toInt() and 0xFF) or
                                ((row[base + 1].toInt() and 0xFF) shl 8) or
                                ((row[base + 2].toInt() and 0xFF) shl 16) or
                                ((row[base + 3].toInt() and 0xFF) shl 24)
                            val r = extractChannel(pixel, redMask)
                            val g = extractChannel(pixel, greenMask)
                            val b = extractChannel(pixel, blueMask)
                            image[rowOffset + x] = (r shl 16) or (g shl 8) or b
                        } else {
                            val b = row[base].toInt() and 0xFF
                            val g = row[base + 1].toInt() and 0xFF
                            val r = row[base + 2].toInt() and 0xFF
                            val a = row[base + 3].toInt() and 0xFF
                            if (a != 0) hasEmbeddedAlpha = true
                            image[rowOffset + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
                        }
                    }
                }
                if (!hasEmbeddedAlpha) {
                    for (i in image.indices) {
                        image[i] = image[i] or (0xFF shl 24)
                    }
                }
            }
        }

        // AND mask (1-bit transparency mask, applied when image does not carry an 8-bit alpha channel)
        val maskRowByteCount = ((imageWidth + 31) / 32) * 4
        val requiredMaskBytes = maskRowByteCount.toLong() * imageHeight.toLong()
        if ((bitCount != 32 || !hasEmbeddedAlpha) && buffer.size >= requiredMaskBytes) {
            for (y in yRange) {
                val row = source.readByteString(maskRowByteCount)
                val rowOffset = y * imageWidth
                for (x in 0 until imageWidth) {
                    val maskByte = row[x / 8].toInt() and 0xFF
                    val maskBitIndex = 7 - (x % 8)
                    if ((maskByte and (1 shl maskBitIndex)) != 0) {
                        // set alpha to 0 (transparent)
                        image[rowOffset + x] = image[rowOffset + x] and 0x00FFFFFF
                    }
                }
            }
        }

        val colorCount = when {
            bitCount <= 8 -> paletteSize
            bitCount < 24 -> 1 shl bitCount
            else -> 1 shl 24
        }

        val hotspotX = (entry as? IconDirectoryEntry.Cursor)?.horizontalPixelOffset ?: 0
        val hotspotY = (entry as? IconDirectoryEntry.Cursor)?.verticalPixelOffset ?: 0

        return IcoImage(
            data = image,
            width = imageWidth,
            height = imageHeight,
            colorCount = colorCount,
            bitsPerPixel = bitCount,
            hotspotX = hotspotX,
            hotspotY = hotspotY,
        )
    }

    private fun extractChannel(pixel: Int, mask: Int): Int {
        if (mask == 0) return 0
        val shift = mask.countTrailingZeroBits()
        val maxVal = mask ushr shift
        if (maxVal == 0) return 0
        val value = (pixel and mask) ushr shift
        return (value * 255 + maxVal / 2) / maxVal
    }

    private fun Source.readEntries(
        iconType: IconType,
        images: Int,
    ): List<IconDirectoryEntry> {
        return when (iconType) {
            IconType.ICON -> List(images) {
                IconDirectoryEntry.Icon(
                    width = (readByte().toInt() and 0xFF).let { if (it == 0) 256 else it },
                    height = (readByte().toInt() and 0xFF).let { if (it == 0) 256 else it },
                    colors = (readByte().toInt() and 0xFF).also { readByte() /* reserved */ },
                    colorPlanes = readShortLe().toInt() and 0xFFFF,
                    bitsPerPixel = readShortLe().toInt() and 0xFFFF,
                    size = readIntLe(),
                    offset = readIntLe(),
                )
            }

            IconType.CURSOR -> List(images) {
                IconDirectoryEntry.Cursor(
                    width = (readByte().toInt() and 0xFF).let { if (it == 0) 256 else it },
                    height = (readByte().toInt() and 0xFF).let { if (it == 0) 256 else it },
                    colors = (readByte().toInt() and 0xFF).also { readByte() /* reserved */ },
                    horizontalPixelOffset = readShortLe().toInt() and 0xFFFF,
                    verticalPixelOffset = readShortLe().toInt() and 0xFFFF,
                    size = readIntLe(),
                    offset = readIntLe(),
                )
            }
        }
    }
}

enum class IconType {
    ICON, CURSOR;

    internal companion object {
        fun fromIndex(index: Short): IconType = when (index.toInt() and 0xFFFF) {
            1 -> ICON
            2 -> CURSOR
            else -> error("Unknown icon type: ${index.toInt() and 0xFFFF}")
        }
    }
}

private sealed class IconDirectoryEntry(
    val width: Int,
    val height: Int,
    val colors: Int,
    val size: Int,
    val offset: Int,
) {
    // colorPlanes: https://en.wikipedia.org/wiki/ICO_(file_format)#cite_note-iconPlanes-15
    // bitPerPixel: https://en.wikipedia.org/wiki/ICO_(file_format)#cite_note-iconBpp-17
    class Icon(
        width: Int,
        height: Int,
        colors: Int,
        size: Int,
        offset: Int,
        val colorPlanes: Int,
        val bitsPerPixel: Int,
    ) : IconDirectoryEntry(width, height, colors, size, offset) {
        override fun toString() =
            "Icon(colorPlanes=$colorPlanes, bitPerPixel=$bitsPerPixel) ${super.toString()}"
    }

    // offsets: https://en.wikipedia.org/wiki/ICO_(file_format)#cite_note-cursorBpp-16
    class Cursor(
        width: Int,
        height: Int,
        colors: Int,
        size: Int,
        offset: Int,
        val horizontalPixelOffset: Int,
        val verticalPixelOffset: Int,
    ) : IconDirectoryEntry(width, height, colors, size, offset) {
        override fun toString() =
            "Cursor(hotspot=($horizontalPixelOffset,$verticalPixelOffset)) ${super.toString()}"
    }

    override fun toString() =
        "IconDirectoryEntry(width=$width, height=$height, colors=$colors, size=$size, offset=$offset)"
}
