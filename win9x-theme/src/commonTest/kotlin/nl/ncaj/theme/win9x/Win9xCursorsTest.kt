package nl.ncaj.theme.win9x

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Win9xCursorsTest {

    private val allCursors = listOf(
        Win9xCursors.horizontalResize to "ew-resize",
        Win9xCursors.verticalResize to "ns-resize",
        Win9xCursors.northWestSouthEastResize to "nwse-resize",
        Win9xCursors.northEastSouthWestResize to "nesw-resize",
        Win9xCursors.help to "help",
    )

    @Test
    fun allCursorsHaveValidDimensionsHotspotsAndPixels() {
        for ((cursor, _) in allCursors) {
            assertEquals(32, cursor.width, "${cursor.name} width")
            assertEquals(32, cursor.height, "${cursor.name} height")
            assertTrue(cursor.hotspotX in 0 until cursor.width, "${cursor.name} hotspotX")
            assertTrue(cursor.hotspotY in 0 until cursor.height, "${cursor.name} hotspotY")

            var blackCount = 0
            var whiteCount = 0
            for (row in cursor.rows) {
                assertEquals(cursor.width, row.length, "${cursor.name} row length")
                for (ch in row) {
                    assertTrue(ch == 'B' || ch == 'W' || ch == '.', "${cursor.name} invalid pixel '$ch'")
                    if (ch == 'B') blackCount++
                    if (ch == 'W') whiteCount++
                }
            }
            assertTrue(blackCount > 0, "${cursor.name} should have black pixels")
            assertTrue(whiteCount > 0, "${cursor.name} should have white pixels")
        }
    }

    @Test
    fun resizeCursorsMaintainExpectedSymmetryAndHotspots() {
        val h = Win9xCursors.horizontalResize
        val v = Win9xCursors.verticalResize
        assertEquals(15, h.hotspotX)
        assertEquals(15, h.hotspotY)
        assertEquals(15, v.hotspotX)
        assertEquals(15, v.hotspotY)

        // Vertical resize is the exact transpose of horizontal resize
        for (y in 0 until 32) {
            for (x in 0 until 32) {
                assertEquals(
                    h.rows[y][x],
                    v.rows[x][y],
                    "verticalResize[$x][$y] should match horizontalResize[$y][$x]",
                )
            }
        }

        val nwse = Win9xCursors.northWestSouthEastResize
        val nesw = Win9xCursors.northEastSouthWestResize
        assertEquals(15, nwse.hotspotX)
        assertEquals(15, nwse.hotspotY)
        assertEquals(15, nesw.hotspotX)
        assertEquals(15, nesw.hotspotY)

        // NE-SW resize is the exact horizontal mirror of NW-SE resize around x = 15
        for (y in 0 until 32) {
            for (x in 0..30) {
                assertEquals(
                    nwse.rows[y][x],
                    nesw.rows[y][30 - x],
                    "nesw[$y][${30 - x}] should mirror nwse[$y][$x]",
                )
            }
        }

        // Help arrow hotspot sits on the black tip at (0, 0)
        val help = Win9xCursors.help
        assertEquals(0, help.hotspotX)
        assertEquals(0, help.hotspotY)
        assertEquals('B', help.rows[0][0])
    }

    @Test
    fun toCssCursorValueFormatsEncodedSvgWithHotspotAndFallback() {
        for ((cursor, fallback) in allCursors) {
            val css = cursor.toCssCursorValue(fallback)
            assertTrue(css.startsWith("url(\"data:image/svg+xml,"), "${cursor.name} prefix")
            assertTrue(
                css.endsWith("\") ${cursor.hotspotX} ${cursor.hotspotY}, $fallback"),
                "${cursor.name} suffix: $css",
            )
            val dataUri = css.substringAfter("url(\"").substringBefore("\")")
            assertFalse(dataUri.contains(' '), "${cursor.name} data URI must not contain raw spaces")
            assertFalse(dataUri.contains('<'), "${cursor.name} data URI must encode '<'")
            assertFalse(dataUri.contains('>'), "${cursor.name} data URI must encode '>'")
            assertTrue(dataUri.contains("fill=%27white%27"), "${cursor.name} should encode white path")
            assertTrue(dataUri.contains("fill=%27black%27"), "${cursor.name} should encode black path")
        }
    }
}
