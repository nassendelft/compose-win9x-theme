package nl.ncaj.compose.resource.ico

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.colorspace.ColorSpace
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import kotlinx.io.writeIntLe
import kotlinx.io.writeShortLe
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class IcoFormatTests {

    @Test
    fun decodes1BitWithExactAndMaskBoundaries() {
        // 8x1 icon: alternating white/black pixels, AND mask = 0b10000001 (pixel 0 and pixel 7 transparent!)
        val palette = intArrayOf(0x00000000, 0x00FFFFFF) // 0=black, 1=white
        val xorRow = byteArrayOf(0b10101010.toByte(), 0, 0, 0)
        val andRow = byteArrayOf(0b10000001.toByte(), 0, 0, 0)

        val icoBytes = buildSingleBmpIco(
            width = 8,
            height = 1,
            bitCount = 1,
            palette = palette,
            xorData = xorRow,
            andData = andRow,
        )

        val ico = IcoReader.read(icoBytes)
        assertEquals(IconType.ICON, ico.type)
        assertEquals(1, ico.images.size)
        val img = ico.images.single()
        assertEquals(8, img.width)
        assertEquals(1, img.height)
        assertEquals(1, img.bitsPerPixel)
        assertEquals(2, img.colorCount)

        // Pixel 0: white (1) + AND=1 -> 0x00FFFFFF (transparent)
        // Pixel 1: black (0) + AND=0 -> 0xFF000000 (opaque)
        // Pixel 2: white (1) + AND=0 -> 0xFFFFFFFF (opaque)
        // ...
        // Pixel 6: white (1) + AND=0 -> 0xFFFFFFFF (opaque)
        // Pixel 7: black (0) + AND=1 -> 0x00000000 (transparent)
        assertContentEquals(
            intArrayOf(
                0x00FFFFFF,
                0xFF000000.toInt(),
                0xFFFFFFFF.toInt(),
                0xFF000000.toInt(),
                0xFFFFFFFF.toInt(),
                0xFF000000.toInt(),
                0xFFFFFFFF.toInt(),
                0x00000000,
            ),
            img.data,
        )
    }

    @Test
    fun decodes8BitWhenDirectoryEntryBppIsZero() {
        val palette = IntArray(256) { i -> (i shl 16) or (i shl 8) or i }
        val xorData = byteArrayOf(10, 20, 0, 0) // 2x1 padded to 4 bytes
        val andData = byteArrayOf(0b01000000, 0, 0, 0) // pixel 1 transparent

        val icoBytes = buildSingleBmpIco(
            width = 2,
            height = 1,
            bitCount = 8,
            entryBitsPerPixel = 0, // intentionally 0 in ICONDIRENTRY
            palette = palette,
            xorData = xorData,
            andData = andData,
        )

        val img = IcoReader.read(icoBytes).images.single()
        assertEquals(8, img.bitsPerPixel)
        assertEquals(256, img.colorCount)
        assertContentEquals(
            intArrayOf(0xFF0A0A0A.toInt(), 0x00141414),
            img.data,
        )
    }

    @Test
    fun decodes128x128UnsignedDirectoryDimensions() {
        val width = 128
        val height = 128
        val palette = intArrayOf(0x00112233, 0x00AABBCC)
        val xorData = ByteArray((width / 8) * height) { 0xFF.toByte() }
        val andData = ByteArray((width / 8) * height) { 0x00 }

        val icoBytes = buildSingleBmpIco(
            width = width,
            height = height,
            bitCount = 1,
            palette = palette,
            xorData = xorData,
            andData = andData,
        )

        val img = IcoReader.read(icoBytes).images.single()
        assertEquals(128, img.width)
        assertEquals(128, img.height)
        assertEquals(128 * 128, img.data.size)
        assertEquals(0xFFAABBCC.toInt(), img.data[0])
    }

    @Test
    fun decodes16BitRgb555AndRgb565() {
        // RGB555: pure red (31, 0, 0) = 0x7C00, pure green (0, 31, 0) = 0x03E0
        val xor555 = Buffer().apply {
            writeShortLe(0x7C00)
            writeShortLe(0x03E0)
        }.readByteArray()
        val andData = byteArrayOf(0x00, 0, 0, 0)

        val ico555 = buildSingleBmpIco(
            width = 2,
            height = 1,
            bitCount = 16,
            xorData = xor555,
            andData = andData,
        )
        val img555 = IcoReader.read(ico555).images.single()
        assertEquals(16, img555.bitsPerPixel)
        assertContentEquals(
            intArrayOf(0xFFFF0000.toInt(), 0xFF00FF00.toInt()),
            img555.data,
        )

        // RGB565 (BI_BITFIELDS): pure blue (0, 0, 31) = 0x001F, pure green (0, 63, 0) = 0x07E0
        val xor565 = Buffer().apply {
            writeShortLe(0x001F)
            writeShortLe(0x07E0)
        }.readByteArray()
        val ico565 = buildSingleBmpIco(
            width = 2,
            height = 1,
            bitCount = 16,
            compression = 3, // BI_BITFIELDS
            bitfieldMasks = intArrayOf(0xF800, 0x07E0, 0x001F),
            xorData = xor565,
            andData = andData,
        )
        val img565 = IcoReader.read(ico565).images.single()
        assertContentEquals(
            intArrayOf(0xFF0000FF.toInt(), 0xFF00FF00.toInt()),
            img565.data,
        )
    }

    @Test
    fun decodes24BitBgrWithAndMask() {
        // 2x1: pixel0 = BGR(0x33, 0x22, 0x11) -> 0xFF112233; pixel1 = BGR(0xCC, 0xBB, 0xAA) + AND=1 -> 0x00AABBCC
        // 2 pixels * 3 bytes = 6 bytes, padded to 8 bytes
        val xorData = byteArrayOf(
            0x33, 0x22, 0x11,
            0xCC.toByte(), 0xBB.toByte(), 0xAA.toByte(),
            0x00, 0x00,
        )
        val andData = byteArrayOf(0b01000000, 0, 0, 0)

        val icoBytes = buildSingleBmpIco(
            width = 2,
            height = 1,
            bitCount = 24,
            xorData = xorData,
            andData = andData,
        )

        val img = IcoReader.read(icoBytes).images.single()
        assertEquals(24, img.bitsPerPixel)
        assertContentEquals(
            intArrayOf(0xFF112233.toInt(), 0x00AABBCC),
            img.data,
        )
    }

    @Test
    fun decodes32BitWithEmbeddedAlphaPreservingSemiTransparency() {
        // 2x1: pixel0 = BGRA(0x33, 0x22, 0x11, 0x80) semi-transparent; pixel1 = BGRA(0xFF, 0x00, 0x00, 0xFF)
        // AND mask marks pixel 0 as 1, which must NOT wipe out its embedded alpha!
        val xorData = byteArrayOf(
            0x33, 0x22, 0x11, 0x80.toByte(),
            0xFF.toByte(), 0x00, 0x00, 0xFF.toByte(),
        )
        val andData = byteArrayOf(0b10000000.toByte(), 0, 0, 0)

        val icoBytes = buildSingleBmpIco(
            width = 2,
            height = 1,
            bitCount = 32,
            xorData = xorData,
            andData = andData,
        )

        val img = IcoReader.read(icoBytes).images.single()
        assertEquals(32, img.bitsPerPixel)
        assertEquals(1 shl 24, img.colorCount)
        assertContentEquals(
            intArrayOf(0x80112233.toInt(), 0xFF0000FF.toInt()),
            img.data,
        )
    }

    @Test
    fun decodes32BitWithAllZeroAlphaFallsBackToAndMask() {
        // Legacy 32-bit XRGB icon where alpha channel is all 0; AND mask defines transparency
        val xorData = byteArrayOf(
            0x33, 0x22, 0x11, 0x00,
            0x66, 0x55, 0x44, 0x00,
        )
        val andData = byteArrayOf(0b01000000, 0, 0, 0) // pixel 1 transparent

        val icoBytes = buildSingleBmpIco(
            width = 2,
            height = 1,
            bitCount = 32,
            xorData = xorData,
            andData = andData,
        )

        val img = IcoReader.read(icoBytes).images.single()
        assertContentEquals(
            intArrayOf(0xFF112233.toInt(), 0x00445566),
            img.data,
        )
    }

    @Test
    fun decodesTopDownDibAndCursorHotspot() {
        // 1x2 cursor (top-down biHeight = -4): top row red, bottom row blue
        val xorData = byteArrayOf(
            0x00, 0x00, 0xFF.toByte(), 0xFF.toByte(), // y=0 red
            0xFF.toByte(), 0x00, 0x00, 0xFF.toByte(), // y=1 blue
        )

        val curBytes = buildSingleBmpIco(
            width = 1,
            height = 2,
            bitCount = 32,
            iconType = 2, // CURSOR
            entryPlanesOrHotspotX = 5,
            entryBitsPerPixel = 7,
            bmpHeightOverride = -4, // top-down
            xorData = xorData,
            andData = ByteArray(0), // omitted AND mask
        )

        val cur = IcoReader.read(curBytes)
        assertEquals(IconType.CURSOR, cur.type)
        val img = cur.images.single()
        assertEquals(5, img.hotspotX)
        assertEquals(7, img.hotspotY)
        assertContentEquals(
            intArrayOf(0xFFFF0000.toInt(), 0xFF0000FF.toInt()),
            img.data,
        )
    }

    @Test
    fun parsesPngEntryMetadataInIco() {
        // Minimal valid 2x2 RGBA PNG header + IHDR chunk
        val pngHeader = Buffer().apply {
            // PNG signature
            write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
            // IHDR chunk length = 13, type = "IHDR"
            writeInt(13)
            writeInt(0x49484452)
            writeInt(256) // width
            writeInt(256) // height
            writeByte(8)  // bitDepth
            writeByte(6)  // colorType = RGBA
            writeByte(0)  // compression
            writeByte(0)  // filter
            writeByte(0)  // interlace
            writeInt(0)   // dummy CRC (not checked for metadata)
        }.readByteArray()

        val icoBytes = Buffer().apply {
            writeShortLe(0) // reserved
            writeShortLe(1) // ICON
            writeShortLe(1) // count
            writeByte(0)    // width=256
            writeByte(0)    // height=256
            writeByte(0)    // colors
            writeByte(0)    // reserved
            writeShortLe(1) // planes
            writeShortLe(32)// bpp
            writeIntLe(pngHeader.size)
            writeIntLe(22)
            write(pngHeader)
        }.readByteArray()

        val ico = IcoReader.read(icoBytes)
        val img = ico.images.single()
        assertEquals(256, img.width)
        assertEquals(256, img.height)
        assertEquals(32, img.bitsPerPixel)
        assertEquals(1 shl 24, img.colorCount)
        assertNotNull(img.pngBytes)
    }

    @Test
    fun equalityAndHashCodeForIcoIcoImageAndIcoResource() {
        val bytes = buildSingleBmpIco(
            width = 1,
            height = 1,
            bitCount = 32,
            xorData = byteArrayOf(0x10, 0x20, 0x30, 0xFF.toByte()),
            andData = byteArrayOf(0, 0, 0, 0),
        )
        val first = IcoReader.read(bytes)
        val second = IcoReader.read(bytes)
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertEquals(first.images.single(), second.images.single())
        assertEquals(first.images.single().hashCode(), second.images.single().hashCode())

        val r1 = IcoResource("ico:a.ico", "composeResources/pkg/files/a.ico")
        val r2 = IcoResource("ico:a.ico", "composeResources/pkg/files/a.ico")
        val r3 = IcoResource("ico:b.ico", "composeResources/pkg/files/b.ico")
        assertEquals(r1, r2)
        assertEquals(r1.hashCode(), r2.hashCode())
        assertNotEquals(r1, r3)
    }

    @Test
    fun rejectsMalformedIcoFilesCleanly() {
        assertFailsWith<IllegalStateException> { IcoReader.read(byteArrayOf(0, 0)) }
        assertFailsWith<IllegalStateException> {
            // non-zero reserved bytes
            IcoReader.read(byteArrayOf(1, 0, 1, 0, 0, 0))
        }
        assertFailsWith<IllegalStateException> {
            // unknown icon type 3
            IcoReader.read(byteArrayOf(0, 0, 3, 0, 0, 0))
        }
        assertFailsWith<IllegalStateException> {
            // truncated directory (declares 1 image, no entry bytes)
            IcoReader.read(byteArrayOf(0, 0, 1, 0, 1, 0))
        }
    }

    @Test
    fun findFittingImageSelectsBestResolutionAndColorDepthAndFallsBack() {
        val i16x4 = IcoBitmap(FakeImageBitmap(16, 16), colorCount = 16, bitsPerPixel = 4)
        val i16x8 = IcoBitmap(FakeImageBitmap(16, 16), colorCount = 256, bitsPerPixel = 8)
        val i32x4 = IcoBitmap(FakeImageBitmap(32, 32), colorCount = 16, bitsPerPixel = 4)
        val i32x8 = IcoBitmap(FakeImageBitmap(32, 32), colorCount = 256, bitsPerPixel = 8)
        val i48x32 = IcoBitmap(FakeImageBitmap(48, 48), colorCount = 1 shl 24, bitsPerPixel = 32)
        val all = listOf(i16x4, i16x8, i32x4, i32x8, i48x32)

        // Empty returns null
        assertNull(emptyList<IcoBitmap>().findFittingImage(Size(32f, 32f)))

        // Exact 16x16 picks 16x16 8-bit (NOT null just because 48x48 has higher bpp!)
        assertEquals(i16x8, all.findFittingImage(Size(16f, 16f)))

        // 24x24 fits 16x16 -> picks 16x16 8-bit
        assertEquals(i16x8, all.findFittingImage(Size(24f, 24f)))

        // 32x32 picks 32x32 8-bit
        assertEquals(i32x8, all.findFittingImage(Size(32f, 32f)))

        // 64x64 picks 48x48 32-bit
        assertEquals(i48x32, all.findFittingImage(Size(64f, 64f)))

        // Smaller than all available (8x8) falls back to smallest image (16x16 8-bit), NOT null!
        assertEquals(i16x8, all.findFittingImage(Size(8f, 8f)))

        // Unspecified / Infinite / Zero sizes do not crash and pick largest highest-quality image
        assertEquals(i48x32, all.findFittingImage(Size.Unspecified))
        assertEquals(i48x32, all.findFittingImage(Size(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)))
        assertEquals(i48x32, all.findFittingImage(Size.Zero))

        // maxBitsPerPixel cap (e.g. classic Win95 16-color / 4-bit mode)
        assertEquals(i32x4, all.findFittingImage(Size(32f, 32f), maxBitsPerPixel = 4))
        assertEquals(i32x4, all.findFittingImage(Size(64f, 64f), maxBitsPerPixel = 4))
        // If maxBitsPerPixel excludes all images, falls back to all available
        assertEquals(i16x8, all.findFittingImage(Size(16f, 16f), maxBitsPerPixel = 1))
    }

    private fun buildSingleBmpIco(
        width: Int,
        height: Int,
        bitCount: Int,
        iconType: Int = 1,
        entryPlanesOrHotspotX: Int = 1,
        entryBitsPerPixel: Int = bitCount,
        compression: Int = 0,
        bitfieldMasks: IntArray? = null,
        bmpHeightOverride: Int? = null,
        palette: IntArray? = null,
        xorData: ByteArray,
        andData: ByteArray,
    ): ByteArray {
        val bmp = Buffer().apply {
            writeIntLe(40) // BITMAPINFOHEADER
            writeIntLe(width)
            writeIntLe(bmpHeightOverride ?: (height * 2))
            writeShortLe(1) // planes
            writeShortLe(bitCount.toShort())
            writeIntLe(compression)
            writeIntLe(xorData.size + andData.size)
            writeIntLe(0) // xPels
            writeIntLe(0) // yPels
            writeIntLe(palette?.size ?: 0)
            writeIntLe(0) // clrImportant
            bitfieldMasks?.forEach { writeIntLe(it) }
            palette?.forEach { writeIntLe(it) }
            write(xorData)
            write(andData)
        }.readByteArray()

        return Buffer().apply {
            writeShortLe(0) // reserved
            writeShortLe(iconType.toShort())
            writeShortLe(1) // image count
            writeByte((if (width == 256) 0 else width).toByte())
            writeByte((if (height == 256) 0 else height).toByte())
            writeByte(0)
            writeByte(0)
            writeShortLe(entryPlanesOrHotspotX.toShort())
            writeShortLe(entryBitsPerPixel.toShort())
            writeIntLe(bmp.size)
            writeIntLe(22) // 6 + 16
            write(bmp)
        }.readByteArray()
    }
}

private class FakeImageBitmap(
    override val width: Int,
    override val height: Int,
) : ImageBitmap {
    override val colorSpace: ColorSpace = ColorSpaces.Srgb
    override val config: ImageBitmapConfig = ImageBitmapConfig.Argb8888
    override val hasAlpha: Boolean = true
    override fun prepareToDraw() = Unit
    override fun readPixels(
        buffer: IntArray,
        startX: Int,
        startY: Int,
        width: Int,
        height: Int,
        bufferOffset: Int,
        stride: Int,
    ) = Unit
}
