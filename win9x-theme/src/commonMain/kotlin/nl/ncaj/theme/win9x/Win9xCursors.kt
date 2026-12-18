package nl.ncaj.theme.win9x

/**
 * Pixel-exact Windows 95/98 cursor definition shared between JVM and WasmJS so both platforms
 * render identical resize and context-help cursors.
 *
 * Each character in [rows] encodes a pixel:
 * - `'B'` -> `#000000` (black)
 * - `'W'` -> `#FFFFFF` (white)
 * - `'.'` -> transparent
 */
internal data class Win9xCursorBitmap(
    val name: String,
    val width: Int,
    val height: Int,
    val hotspotX: Int,
    val hotspotY: Int,
    val rows: List<String>,
) {
    init {
        require(rows.size == height) { "Expected $height rows for $name, got ${rows.size}" }
        require(rows.all { it.length == width }) { "All rows in $name must have width $width" }
    }
}

internal object Win9xCursors {
    private const val CANVAS_SIZE = 32

    /** Classic Windows 95/98 `IDC_SIZEWE` (`↔`) — black double-headed arrow with 1px white halo. */
    val horizontalResize: Win9xCursorBitmap by lazy {
        val localW = 21
        val localH = 9
        val black = mutableSetOf<Pair<Int, Int>>()
        for (x in 1..19) black += x to 4
        for (y in 3..5) {
            black += 2 to y
            black += 18 to y
        }
        for (y in 2..6) {
            black += 3 to y
            black += 17 to y
        }
        for (y in 1..7) {
            black += 4 to y
            black += 16 to y
        }
        buildOutlinedCursor(
            name = "Win9xSizeWE",
            localWidth = localW,
            localHeight = localH,
            blackPixels = black,
            hotspotLocalX = 10,
            hotspotLocalY = 4,
        )
    }

    /** Classic Windows 95/98 `IDC_SIZENS` (`↕`) — 90° transpose of [horizontalResize]. */
    val verticalResize: Win9xCursorBitmap by lazy {
        val localW = 9
        val localH = 21
        val black = mutableSetOf<Pair<Int, Int>>()
        for (y in 1..19) black += 4 to y
        for (x in 3..5) {
            black += x to 2
            black += x to 18
        }
        for (x in 2..6) {
            black += x to 3
            black += x to 17
        }
        for (x in 1..7) {
            black += x to 4
            black += x to 16
        }
        buildOutlinedCursor(
            name = "Win9xSizeNS",
            localWidth = localW,
            localHeight = localH,
            blackPixels = black,
            hotspotLocalX = 4,
            hotspotLocalY = 10,
        )
    }

    /** Classic Windows 95/98 `IDC_SIZENWSE` (`↖↘`). */
    val northWestSouthEastResize: Win9xCursorBitmap by lazy {
        val localSize = 17
        val black = mutableSetOf<Pair<Int, Int>>()
        for (i in 1..15) black += i to i
        for (y in 1..6) {
            for (x in 1..6) {
                if (x + y <= 7) black += x to y
            }
        }
        for (y in 10..15) {
            for (x in 10..15) {
                if (x + y >= 25) black += x to y
            }
        }
        buildOutlinedCursor(
            name = "Win9xSizeNWSE",
            localWidth = localSize,
            localHeight = localSize,
            blackPixels = black,
            extraWhitePixels = setOf(0 to 0, 16 to 16),
            hotspotLocalX = 8,
            hotspotLocalY = 8,
        )
    }

    /** Classic Windows 95/98 `IDC_SIZENESW` (`↗↙`) — horizontal mirror of [northWestSouthEastResize]. */
    val northEastSouthWestResize: Win9xCursorBitmap by lazy {
        val localSize = 17
        val black = mutableSetOf<Pair<Int, Int>>()
        for (i in 1..15) black += (localSize - 1 - i) to i
        for (y in 1..6) {
            for (x in 1..6) {
                if (x + y <= 7) black += (localSize - 1 - x) to y
            }
        }
        for (y in 10..15) {
            for (x in 10..15) {
                if (x + y >= 25) black += (localSize - 1 - x) to y
            }
        }
        buildOutlinedCursor(
            name = "Win9xSizeNESW",
            localWidth = localSize,
            localHeight = localSize,
            blackPixels = black,
            extraWhitePixels = setOf(16 to 0, 0 to 16),
            hotspotLocalX = 8,
            hotspotLocalY = 8,
        )
    }

    /** Classic Windows 95/98 `IDC_HELP` — standard white arrow with black outline plus `?` badge. */
    val help: Win9xCursorBitmap by lazy {
        val grid = Array(CANVAS_SIZE) { CharArray(CANVAS_SIZE) { '.' } }
        val arrow = listOf(
            "B...........",
            "BB..........",
            "BWB.........",
            "BWWB........",
            "BWWWB.......",
            "BWWWWB......",
            "BWWWWWB.....",
            "BWWWWWWB....",
            "BWWWWWWWB...",
            "BWWWWWWWWB..",
            "BWWWWWWWWWB.",
            "BWWWWWWBBBBB",
            "BWWWBWWB....",
            "BWWB.BWWB...",
            "BWB..BWWB...",
            "BB....BWWB..",
            "B.....BWWB..",
            ".......BWWB.",
            "........BB..",
        )
        arrow.forEachIndexed { y, row ->
            row.forEachIndexed { x, ch ->
                if (ch != '.') grid[y][x] = ch
            }
        }

        val questionGlyph = listOf(
            "..BBBB..",
            ".BBBBBB.",
            "BB....BB",
            "BB....BB",
            ".....BB.",
            "....BB..",
            "...BB...",
            "...BB...",
            "........",
            "...BB...",
            "...BB...",
        )
        val qOffsetX = 13
        val qOffsetY = 2
        val qBlack = mutableSetOf<Pair<Int, Int>>()
        questionGlyph.forEachIndexed { y, row ->
            row.forEachIndexed { x, ch ->
                if (ch == 'B') qBlack += (qOffsetX + x) to (qOffsetY + y)
            }
        }
        // White halo around the "?" badge first, without overwriting the arrow
        for ((bx, by) in qBlack) {
            for (dy in -1..1) {
                for (dx in -1..1) {
                    val nx = bx + dx
                    val ny = by + dy
                    if (nx in 0 until CANVAS_SIZE && ny in 0 until CANVAS_SIZE && grid[ny][nx] == '.') {
                        grid[ny][nx] = 'W'
                    }
                }
            }
        }
        for ((bx, by) in qBlack) {
            grid[by][bx] = 'B'
        }

        Win9xCursorBitmap(
            name = "Win9xHelp",
            width = CANVAS_SIZE,
            height = CANVAS_SIZE,
            hotspotX = 0,
            hotspotY = 0,
            rows = grid.map { it.concatToString() },
        )
    }

    private fun buildOutlinedCursor(
        name: String,
        localWidth: Int,
        localHeight: Int,
        blackPixels: Set<Pair<Int, Int>>,
        extraWhitePixels: Set<Pair<Int, Int>> = emptySet(),
        hotspotLocalX: Int,
        hotspotLocalY: Int,
    ): Win9xCursorBitmap {
        val offsetX = (CANVAS_SIZE - localWidth) / 2
        val offsetY = (CANVAS_SIZE - localHeight) / 2
        val grid = Array(CANVAS_SIZE) { CharArray(CANVAS_SIZE) { '.' } }

        val whitePixels = mutableSetOf<Pair<Int, Int>>()
        whitePixels += extraWhitePixels
        for ((bx, by) in blackPixels) {
            whitePixels += (bx - 1) to by
            whitePixels += (bx + 1) to by
            whitePixels += bx to (by - 1)
            whitePixels += bx to (by + 1)
        }
        for ((wx, wy) in whitePixels) {
            if ((wx to wy) !in blackPixels) {
                val cx = offsetX + wx
                val cy = offsetY + wy
                if (cx in 0 until CANVAS_SIZE && cy in 0 until CANVAS_SIZE) {
                    grid[cy][cx] = 'W'
                }
            }
        }
        for ((bx, by) in blackPixels) {
            val cx = offsetX + bx
            val cy = offsetY + by
            if (cx in 0 until CANVAS_SIZE && cy in 0 until CANVAS_SIZE) {
                grid[cy][cx] = 'B'
            }
        }

        return Win9xCursorBitmap(
            name = name,
            width = CANVAS_SIZE,
            height = CANVAS_SIZE,
            hotspotX = offsetX + hotspotLocalX,
            hotspotY = offsetY + hotspotLocalY,
            rows = grid.map { it.concatToString() },
        )
    }
}

/**
 * Encodes [Win9xCursorBitmap] as a compact inline SVG data URI (`shape-rendering='crispEdges'`)
 * suitable for CSS `cursor: url("...") <hotspotX> <hotspotY>, <fallback>`.
 */
internal fun Win9xCursorBitmap.toCssCursorValue(fallbackKeyword: String): String {
    val svg = buildString {
        append("<svg xmlns='http://www.w3.org/2000/svg' width='")
        append(width)
        append("' height='")
        append(height)
        append("' viewBox='0 0 ")
        append(width)
        append(' ')
        append(height)
        append("' shape-rendering='crispEdges'>")
        appendColorRuns(this, 'W', "white")
        appendColorRuns(this, 'B', "black")
        append("</svg>")
    }
    val encoded = svg
        .replace("%", "%25")
        .replace("<", "%3C")
        .replace(">", "%3E")
        .replace("'", "%27")
        .replace(" ", "%20")
    return "url(\"data:image/svg+xml,$encoded\") $hotspotX $hotspotY, $fallbackKeyword"
}

private fun Win9xCursorBitmap.appendColorRuns(
    out: StringBuilder,
    target: Char,
    fill: String,
) {
    out.append("<path fill='")
    out.append(fill)
    out.append("' d='")
    rows.forEachIndexed { y, row ->
        var x = 0
        while (x < width) {
            if (row[x] == target) {
                val start = x
                while (x < width && row[x] == target) x++
                val runLen = x - start
                out.append('M').append(start).append(' ').append(y)
                out.append('h').append(runLen).append("v1h-").append(runLen).append('z')
            } else {
                x++
            }
        }
    }
    out.append("'/>")
}
