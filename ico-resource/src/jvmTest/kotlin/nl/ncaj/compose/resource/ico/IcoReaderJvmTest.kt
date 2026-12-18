package nl.ncaj.compose.resource.ico

import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import kotlinx.io.writeIntLe
import kotlinx.io.writeShortLe
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class IcoReaderJvmTest {

    @Test
    fun decodesPngCompressedIcoEntryPixels() {
        val expectedPixels = intArrayOf(
            0xFFFF0000.toInt(), // red
            0x8000FF00.toInt(), // semi-transparent green
            0xFF0000FF.toInt(), // blue
            0x00000000,         // transparent
        )
        val buffered = BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB).apply {
            setRGB(0, 0, 2, 2, expectedPixels, 0, 2)
        }
        val pngBytes = ByteArrayOutputStream().use { out ->
            ImageIO.write(buffered, "png", out)
            out.toByteArray()
        }

        val icoBytes = Buffer().apply {
            writeShortLe(0)
            writeShortLe(1) // ICON
            writeShortLe(1) // 1 entry
            writeByte(2)
            writeByte(2)
            writeByte(0)
            writeByte(0)
            writeShortLe(1)
            writeShortLe(32)
            writeIntLe(pngBytes.size)
            writeIntLe(22)
            write(pngBytes)
        }.readByteArray()

        val ico = IcoReader.read(icoBytes)
        assertEquals(1, ico.images.size)
        val image = ico.images.single()
        assertEquals(2, image.width)
        assertEquals(2, image.height)
        assertEquals(32, image.bitsPerPixel)
        assertContentEquals(expectedPixels, image.data)
    }
}
