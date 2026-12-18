package nl.ncaj.theme.win9x

import androidx.compose.ui.graphics.Color
import nl.ncaj.theme.win9x.controls.WindowResizeEdge
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Win9xCursorsTest {

    private fun Win9xCursors.CursorSet.allEntries(): List<Pair<CursorBitmap, PointerFallback>> = listOf(
        arrow to PointerFallback.Default,
        help to PointerFallback.Help,
        appStarting to PointerFallback.Progress,
        wait to PointerFallback.Wait,
        crosshair to PointerFallback.Crosshair,
        text to PointerFallback.Text,
        no to PointerFallback.NotAllowed,
        verticalResize to PointerFallback.VerticalResize,
        horizontalResize to PointerFallback.HorizontalResize,
        northWestSouthEastResize to PointerFallback.NorthWestSouthEastResize,
        northEastSouthWestResize to PointerFallback.NorthEastSouthWestResize,
        move to PointerFallback.Move,
        upArrow to PointerFallback.UpArrow,
        hand to PointerFallback.Hand,
    )

    @Test
    fun allStylesAndRolesHaveValidDimensionsHotspotsPaletteAndSvgEncoding() {
        for (style in Win9xCursors.Style.entries) {
            val set = Win9xCursors.cursorSet(style)
            val entries = set.allEntries()
            assertEquals(14, entries.size)
            for ((cursor, fallback) in entries) {
                assertEquals(32, cursor.width, "${cursor.name} width")
                assertEquals(32, cursor.height, "${cursor.name} height")
                assertTrue(cursor.hotspotX in 0 until cursor.width, "${cursor.name} hotspotX")
                assertTrue(cursor.hotspotY in 0 until cursor.height, "${cursor.name} hotspotY")

                var opaquePixels = 0
                for (row in cursor.rows) {
                    assertEquals(cursor.width, row.length, "${cursor.name} row length")
                    for (ch in row) {
                        if (ch != '.') {
                            assertTrue(
                                ch in cursor.palette,
                                "${cursor.name} uses symbol '$ch' missing from palette",
                            )
                            opaquePixels++
                        }
                    }
                }
                assertTrue(opaquePixels > 0, "${cursor.name} should have visible pixels")

                val css = cursor.toCssCursorValue(fallback.cssKeyword)
                assertTrue(css.startsWith("url(\"data:image/svg+xml,"), "${cursor.name} CSS prefix")
                assertTrue(
                    css.endsWith("\") ${cursor.hotspotX} ${cursor.hotspotY}, ${fallback.cssKeyword}"),
                    "${cursor.name} CSS suffix: $css",
                )
                val dataUri = css.substringAfter("url(\"").substringBefore("\")")
                assertFalse(dataUri.contains(' '), "${cursor.name} data URI must encode spaces")
                assertFalse(dataUri.contains('#'), "${cursor.name} data URI must encode '#'")
                assertFalse(dataUri.contains('<'), "${cursor.name} data URI must encode '<'")
                assertFalse(dataUri.contains('>'), "${cursor.name} data URI must encode '>'")
                assertTrue(dataUri.contains("fill=%27%23"), "${cursor.name} should encode hex fill colors")
            }
        }
    }

    @Test
    fun flatResizeCursorsMaintainExpectedSymmetryAndHotspots() {
        val std = Win9xCursors.cursorSet(Win9xCursors.Style.WindowsStandard)
        val h = std.horizontalResize
        val v = std.verticalResize
        assertEquals(15, h.hotspotX)
        assertEquals(15, h.hotspotY)
        assertEquals(15, v.hotspotX)
        assertEquals(15, v.hotspotY)

        for (y in 0 until 32) {
            for (x in 0 until 32) {
                assertEquals(
                    h.rows[y][x],
                    v.rows[x][y],
                    "verticalResize[$x][$y] should match horizontalResize[$y][$x]",
                )
            }
        }

        val nwse = std.northWestSouthEastResize
        val nesw = std.northEastSouthWestResize
        assertEquals(15, nwse.hotspotX)
        assertEquals(15, nwse.hotspotY)
        assertEquals(15, nesw.hotspotX)
        assertEquals(15, nesw.hotspotY)

        for (y in 0 until 32) {
            for (x in 0..30) {
                assertEquals(
                    nwse.rows[y][x],
                    nesw.rows[y][30 - x],
                    "nesw[$y][${30 - x}] should mirror nwse[$y][$x]",
                )
            }
        }

        assertEquals(0, std.arrow.hotspotX)
        assertEquals(0, std.arrow.hotspotY)
        assertEquals('O', std.arrow.rows[0][0])
        assertEquals(0, std.help.hotspotX)
        assertEquals(0, std.help.hotspotY)
        assertEquals(0, std.appStarting.hotspotX)
        assertEquals(0, std.appStarting.hotspotY)
    }

    @Test
    fun customCursorBitmapSupportsArbitraryPaletteColors() {
        val custom = CursorBitmap(
            name = "CustomDot",
            width = 4,
            height = 4,
            hotspotX = 1,
            hotspotY = 2,
            rows = listOf(
                "....",
                ".R..",
                "..G.",
                "....",
            ),
            palette = mapOf(
                'R' to Color(0xFFFF0000),
                'G' to Color(0xFF00FF00),
            ),
        )
        val css = custom.toCssCursorValue("pointer")
        assertTrue(css.contains("%23ff0000"))
        assertTrue(css.contains("%2300ff00"))
        assertTrue(css.endsWith("\") 1 2, pointer"))
    }

    @Test
    fun pointerSchemeCopyAndUpdatePropagateAllRoles() {
        val standard = Win9xPointerSchemes.windowsStandard()
        val bronze = Win9xPointerSchemes.threeDBronze()

        val copy = standard.copy(wait = bronze.hand)
        assertEquals(bronze.hand, copy.wait)
        assertEquals(standard.arrow, copy.arrow)

        assertEquals(standard.arrow, resizePointerIcon(null, standard))
        assertEquals(standard.verticalResize, resizePointerIcon(WindowResizeEdge.North, standard))
        assertEquals(standard.horizontalResize, resizePointerIcon(WindowResizeEdge.East, standard))
        assertEquals(standard.northWestSouthEastResize, resizePointerIcon(WindowResizeEdge.SouthEast, standard))
        assertEquals(standard.northEastSouthWestResize, resizePointerIcon(WindowResizeEdge.NorthEast, standard))

        copy.updatePointerSchemeFrom(bronze)
        assertEquals(bronze.arrow, copy.arrow)
        assertEquals(bronze.wait, copy.wait)
        assertEquals(bronze.hand, copy.hand)
    }
}
