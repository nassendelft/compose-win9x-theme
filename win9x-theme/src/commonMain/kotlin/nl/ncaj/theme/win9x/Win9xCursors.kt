package nl.ncaj.theme.win9x

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * Pixel-exact cursor bitmap definition shared across JVM and WasmJS so custom Win9x pointer
 * schemes render identically on every desktop/web platform.
 *
 * Each character in [rows] looks up its color in [palette]; `'.'` (or any character absent from
 * [palette]) is transparent.
 */
@Immutable
data class CursorBitmap(
    val name: String,
    val width: Int,
    val height: Int,
    val hotspotX: Int,
    val hotspotY: Int,
    val rows: List<String>,
    val palette: Map<Char, Color> = DefaultPalette,
) {
    init {
        require((width > 0) && (height > 0)) { "Cursor $name must have positive dimensions, got ${width}x$height" }
        require(hotspotX in 0 until width) { "Cursor $name hotspotX ($hotspotX) must be in 0..${width - 1}" }
        require(hotspotY in 0 until height) { "Cursor $name hotspotY ($hotspotY) must be in 0..${height - 1}" }
        require(rows.size == height) { "Expected $height rows for $name, got ${rows.size}" }
        require(rows.all { it.length == width }) { "All rows in $name must have width $width" }
    }

    companion object {
        val DefaultPalette: Map<Char, Color> = mapOf(
            'B' to Color.Black,
            'W' to Color.White,
        )
    }
}

/**
 * Built-in classic Windows 95/98 cursor bitmap sets used by [Win9xPointerSchemes].
 *
 * Every bitmap uses a `32×32` canvas for consistent cross-platform cursor rendering on Windows,
 * macOS, Linux, and web browsers.
 */
internal object Win9xCursors {
    private const val CANVAS_SIZE = 32

    internal enum class Style(
        val prefix: String,
        val large: Boolean,
        val threeDimensional: Boolean,
        val palette: Map<Char, Color>,
    ) {
        WindowsStandard(
            prefix = "Win9xStd",
            large = false,
            threeDimensional = false,
            palette = mapOf(
                'O' to Color(0xFF000000),
                'F' to Color(0xFFFFFFFF),
                'H' to Color(0xFFFFFFFF),
                'S' to Color(0xFFFFFFFF),
                'D' to Color(0xFFC0C0C0),
                'I' to Color(0xFF000000),
                'K' to Color(0xFFFFFFFF),
                'A' to Color(0xFFC0C0C0),
                'G' to Color(0xFF808080),
            ),
        ),
        WindowsStandardLarge(
            prefix = "Win9xStdLarge",
            large = true,
            threeDimensional = false,
            palette = mapOf(
                'O' to Color(0xFF000000),
                'F' to Color(0xFFFFFFFF),
                'H' to Color(0xFFFFFFFF),
                'S' to Color(0xFFFFFFFF),
                'D' to Color(0xFFC0C0C0),
                'I' to Color(0xFF000000),
                'K' to Color(0xFFFFFFFF),
                'A' to Color(0xFFC0C0C0),
                'G' to Color(0xFF808080),
            ),
        ),
        WindowsBlack(
            prefix = "Win9xBlk",
            large = false,
            threeDimensional = false,
            palette = mapOf(
                'O' to Color(0xFFFFFFFF),
                'F' to Color(0xFF000000),
                'H' to Color(0xFF000000),
                'S' to Color(0xFF000000),
                'D' to Color(0xFF404040),
                'I' to Color(0xFFFFFFFF),
                'K' to Color(0xFF000000),
                'A' to Color(0xFF808080),
                'G' to Color(0xFFC0C0C0),
            ),
        ),
        WindowsBlackLarge(
            prefix = "Win9xBlkLarge",
            large = true,
            threeDimensional = false,
            palette = mapOf(
                'O' to Color(0xFFFFFFFF),
                'F' to Color(0xFF000000),
                'H' to Color(0xFF000000),
                'S' to Color(0xFF000000),
                'D' to Color(0xFF404040),
                'I' to Color(0xFFFFFFFF),
                'K' to Color(0xFF000000),
                'A' to Color(0xFF808080),
                'G' to Color(0xFFC0C0C0),
            ),
        ),
        ThreeDWhite(
            prefix = "Win9x3DWhite",
            large = false,
            threeDimensional = true,
            palette = mapOf(
                'O' to Color(0xFF000000),
                'F' to Color(0xFFEAEAEA),
                'H' to Color(0xFFFFFFFF),
                'S' to Color(0xFFB4B4B4),
                'D' to Color(0xFF808080),
                'I' to Color(0xFF000000),
                'K' to Color(0xFFFFFFFF),
                'A' to Color(0xFFB8CCE4),
                'G' to Color(0xFF6880A0),
            ),
        ),
        ThreeDBronze(
            prefix = "Win9x3DBronze",
            large = false,
            threeDimensional = true,
            palette = mapOf(
                'O' to Color(0xFF000000),
                'F' to Color(0xFFDFBE78),
                'H' to Color(0xFFFFF2C4),
                'S' to Color(0xFFB28638),
                'D' to Color(0xFF7A561A),
                'I' to Color(0xFF281800),
                'K' to Color(0xFFFFF2C4),
                'A' to Color(0xFFEEC860),
                'G' to Color(0xFF8E6420),
            ),
        ),
    }

    internal data class CursorSet(
        val arrow: CursorBitmap,
        val help: CursorBitmap,
        val appStarting: CursorBitmap,
        val wait: CursorBitmap,
        val crosshair: CursorBitmap,
        val text: CursorBitmap,
        val no: CursorBitmap,
        val verticalResize: CursorBitmap,
        val horizontalResize: CursorBitmap,
        val northWestSouthEastResize: CursorBitmap,
        val northEastSouthWestResize: CursorBitmap,
        val move: CursorBitmap,
        val upArrow: CursorBitmap,
        val hand: CursorBitmap,
    )

    private val sets = mutableMapOf<Style, CursorSet>()

    fun cursorSet(style: Style): CursorSet = sets.getOrPut(style) {
        CursorSet(
            arrow = buildArrow(style),
            help = buildHelp(style),
            appStarting = buildAppStarting(style),
            wait = buildWait(style),
            crosshair = buildCrosshair(style),
            text = buildText(style),
            no = buildNo(style),
            verticalResize = buildVerticalResize(style),
            horizontalResize = buildHorizontalResize(style),
            northWestSouthEastResize = buildNwSeResize(style),
            northEastSouthWestResize = buildNeSwResize(style),
            move = buildMove(style),
            upArrow = buildUpArrow(style),
            hand = buildHand(style),
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 1. Arrow (IDC_ARROW)
    // ---------------------------------------------------------------------------------------------

    private val standardArrowGlyph = listOf(
        "O...........",
        "OO..........",
        "OHO.........",
        "OHFO........",
        "OHFSO.......",
        "OHFFSO......",
        "OHFFFSO.....",
        "OHFFFFSO....",
        "OHFFFFFSO...",
        "OHFFFFFFSO..",
        "OHFFFFFFFSO.",
        "OHFFFFSOOOOO",
        "OHFFOSSO....",
        "OHFO.OSSO...",
        "OHO..OSSO...",
        "OO....OSSO..",
        "O.....OSSO..",
        ".......OSSO.",
        "........OO..",
    )

    private val largeArrowGlyph = listOf(
        "O................",
        "OO...............",
        "OHO..............",
        "OHFO.............",
        "OHFSO............",
        "OHFFSO...........",
        "OHFFFSO..........",
        "OHFFFFSO.........",
        "OHFFFFFSO........",
        "OHFFFFFFSO.......",
        "OHFFFFFFFSO......",
        "OHFFFFFFFFSO.....",
        "OHFFFFFFFFFSO....",
        "OHFFFFFFFFFFSO...",
        "OHFFFFFFFFFFFSO..",
        "OHFFFFFFFFFFFFSO.",
        "OHFFFFFFFFSOOOOOO",
        "OHFFFFFFSOO......",
        "OHFFFFOOSSO......",
        "OHFFFO.OSSO......",
        "OHFFO...OSSO.....",
        "OHFO....OSSO.....",
        "OHO......OSSO....",
        "OO.......OSSO....",
        "O.........OSSO...",
        "...........OSSO..",
        "............OO...",
    )

    private fun buildArrow(style: Style): CursorBitmap {
        val glyph = if (style.large) largeArrowGlyph else standardArrowGlyph
        return placeGlyph(
            name = "${style.prefix}Arrow",
            glyph = glyph,
            offsetX = 0,
            offsetY = 0,
            hotspotX = 0,
            hotspotY = 0,
            palette = style.palette,
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 2. Help Select (IDC_HELP)
    // ---------------------------------------------------------------------------------------------

    private val flatQuestionGlyph = listOf(
        "..IIII..",
        ".IIIIII.",
        "II....II",
        "II....II",
        ".....II.",
        "....II..",
        "...II...",
        "...II...",
        "........",
        "...II...",
        "...II...",
    )

    private val threeDQuestionGlyph = listOf(
        "..OOOOOO..",
        ".OOHFFSOO.",
        "OHFO..OFSO",
        "OHFO..OFSO",
        ".OO..OFSO.",
        "....OFSO..",
        "...OFSO...",
        "...OFSO...",
        "....OO....",
        "...OHSO...",
        "...OFSO...",
        "....OO....",
    )

    private fun buildHelp(style: Style): CursorBitmap {
        val grid = emptyGrid()
        val arrow = if (style.large) largeArrowGlyph else standardArrowGlyph
        blit(grid, arrow, 0, 0)

        if (style.threeDimensional) {
            blit(grid, threeDQuestionGlyph, 13, 1)
        } else {
            val qOffsetX = if (style.large) 17 else 13
            val qOffsetY = 2
            val qInk = mutableSetOf<Pair<Int, Int>>()
            flatQuestionGlyph.forEachIndexed { y, row ->
                row.forEachIndexed { x, ch ->
                    if (ch == 'I') qInk += (qOffsetX + x) to (qOffsetY + y)
                }
            }
            for ((bx, by) in qInk) {
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        val nx = bx + dx
                        val ny = by + dy
                        if (nx in 0 until CANVAS_SIZE && ny in 0 until CANVAS_SIZE && grid[ny][nx] == '.') {
                            grid[ny][nx] = 'K'
                        }
                    }
                }
            }
            for ((bx, by) in qInk) {
                if (bx in 0 until CANVAS_SIZE && by in 0 until CANVAS_SIZE) {
                    grid[by][bx] = 'I'
                }
            }
        }

        return gridToBitmap(
            name = "${style.prefix}Help",
            grid = grid,
            hotspotX = 0,
            hotspotY = 0,
            palette = style.palette,
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 3. Working In Background (IDC_APPSTARTING)
    // ---------------------------------------------------------------------------------------------

    private val miniHourglassGlyph = listOf(
        "OOOOOOOOOOO",
        "OHFFFFFFFSO",
        "OOOOOOOOOOO",
        ".OFFFFFFSO.",
        ".OFAAGAFSO.",
        "..OFAAGSO..",
        "...OFASO...",
        "....OAO....",
        "...OFAFO...",
        "..OFFAASO..",
        ".OFAAGAFSO.",
        ".OFGGGGFSO.",
        "OOOOOOOOOOO",
        "OHFFFFFFFSO",
        "OOOOOOOOOOO",
    )

    private fun buildAppStarting(style: Style): CursorBitmap {
        val grid = emptyGrid()
        val arrow = if (style.large) largeArrowGlyph else standardArrowGlyph
        blit(grid, arrow, 0, 0)
        val hgX = if (style.large) 18 else 14
        val hgY = if (style.large) 12 else 10
        blit(grid, miniHourglassGlyph, hgX, hgY)
        return gridToBitmap(
            name = "${style.prefix}AppStarting",
            grid = grid,
            hotspotX = 0,
            hotspotY = 0,
            palette = style.palette,
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 4. Busy / Hourglass (IDC_WAIT)
    // ---------------------------------------------------------------------------------------------

    private val standardHourglassGlyph = listOf(
        "OOOOOOOOOOOOOOO",
        "OHHHHHHHHHHHHSO",
        "OHFFFFFFFFFFDSO",
        "OOOOOOOOOOOOOOO",
        ".OFFFFFFFFFFSO.",
        ".OFFFFFFFFFFSO.",
        ".OFFAAAAAAFFSO.",
        "..OFAAGGGAAFO..",
        "..OOFAAGAAFOO..",
        "...OOFAAAFOO...",
        "....OOFGFOO....",
        ".....OOGOO.....",
        "....OOFGFOO....",
        "...OOFFAFFOO...",
        "..OOFFAAAFFOO..",
        "..OFFAAGAAFFO..",
        ".OFFAAGAGGFFSO.",
        ".OFAGGGGGGGASO.",
        ".OFGGGGGGGGFSO.",
        "OOOOOOOOOOOOOOO",
        "OHHHHHHHHHHHHSO",
        "OHFFFFFFFFFFDSO",
        "OOOOOOOOOOOOOOO",
    )

    private val largeHourglassGlyph = listOf(
        "OOOOOOOOOOOOOOOOOOO",
        "OHHHHHHHHHHHHHHHHSO",
        "OHFFFFFFFFFFFFFFDSO",
        "OOOOOOOOOOOOOOOOOOO",
        ".OFFFFFFFFFFFFFFSO.",
        ".OFFFFFFFFFFFFFFSO.",
        ".OFFFFFFFFFFFFFFSO.",
        ".OFFAAAAAAAAAAFFSO.",
        "..OFAAGGGGGGGAAFO..",
        "..OOFAAAGGGAAAFOO..",
        "...OOFFAAAAAFFOO...",
        "....OOFFAAAFFOO....",
        ".....OOFFGFFOO.....",
        "......OOFGFOO......",
        ".......OOGOO.......",
        "......OOFGFOO......",
        ".....OOFFAFFOO.....",
        "....OOFFAAAFFOO....",
        "...OOFFAAAAAFFOO...",
        "..OOFFAAAGAAAFFOO..",
        "..OFFAAGGGGAAFFSO..",
        ".OFFAAGGGGGGGFFSO..",
        ".OFAGGGGGGGGGGGASO.",
        ".OFGGGGGGGGGGGGFSO.",
        "OOOOOOOOOOOOOOOOOOO",
        "OHHHHHHHHHHHHHHHHSO",
        "OHFFFFFFFFFFFFFFDSO",
        "OOOOOOOOOOOOOOOOOOO",
    )

    private fun buildWait(style: Style): CursorBitmap {
        val glyph = if (style.large) largeHourglassGlyph else standardHourglassGlyph
        return centerGlyph(
            name = "${style.prefix}Wait",
            glyph = glyph,
            palette = style.palette,
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 5. Precision Select / Crosshair (IDC_CROSS)
    // ---------------------------------------------------------------------------------------------

    private fun buildCrosshair(style: Style): CursorBitmap {
        val radius = if (style.large) 12 else 8
        val localSize = radius * 2 + 1
        val ink = mutableSetOf<Pair<Int, Int>>()
        for (i in 1 until localSize - 1) {
            ink += i to radius
            ink += radius to i
        }
        return buildOutlinedFromInk(
            name = "${style.prefix}Crosshair",
            localWidth = localSize,
            localHeight = localSize,
            inkPixels = ink,
            hotspotLocalX = radius,
            hotspotLocalY = radius,
            palette = style.palette,
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 6. Text Select / I-Beam (IDC_IBEAM)
    // ---------------------------------------------------------------------------------------------

    private fun buildText(style: Style): CursorBitmap {
        val localW = if (style.large) 11 else 9
        val localH = if (style.large) 25 else 19
        val cx = localW / 2
        val ink = mutableSetOf<Pair<Int, Int>>()
        // Vertical stem
        for (y in 2 until localH - 2) {
            ink += cx to y
        }
        // Top and bottom serifs (classic stepped Win95 I-beam)
        for (dx in 1 until cx) {
            ink += (cx - dx) to 1
            ink += (cx + dx) to 1
            ink += (cx - dx) to (localH - 2)
            ink += (cx + dx) to (localH - 2)
        }
        ink += cx to 2
        ink += cx to (localH - 3)
        return buildOutlinedFromInk(
            name = "${style.prefix}Text",
            localWidth = localW,
            localHeight = localH,
            inkPixels = ink,
            hotspotLocalX = cx,
            hotspotLocalY = localH / 2,
            palette = style.palette,
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 7. Unavailable (IDC_NO)
    // ---------------------------------------------------------------------------------------------

    private fun buildNo(style: Style): CursorBitmap {
        val radius = if (style.large) 11 else 8
        val localSize = radius * 2 + 1
        val c = radius
        val ring = mutableSetOf<Pair<Int, Int>>()
        val outerR2 = radius * radius
        val innerR = radius - (if (style.large) 3 else 2)
        val innerR2 = innerR * innerR
        for (y in 0 until localSize) {
            for (x in 0 until localSize) {
                val dx = x - c
                val dy = y - c
                val d2 = dx * dx + dy * dy
                val onRing = d2 in innerR2..outerR2
                val onSlash = d2 <= outerR2 && kotlin.math.abs(dx - dy) <= 1
                if (onRing || onSlash) {
                    ring += x to y
                }
            }
        }
        if (style.threeDimensional) {
            return buildBeveledShape(
                name = "${style.prefix}No",
                localWidth = localSize,
                localHeight = localSize,
                bodyPixels = ring,
                hotspotLocalX = c,
                hotspotLocalY = c,
                palette = style.palette,
            )
        }
        return buildOutlinedFromInk(
            name = "${style.prefix}No",
            localWidth = localSize,
            localHeight = localSize,
            inkPixels = ring,
            hotspotLocalX = c,
            hotspotLocalY = c,
            palette = style.palette,
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 8-11. Resize Arrows (IDC_SIZEWE, IDC_SIZENS, IDC_SIZENWSE, IDC_SIZENESW)
    // ---------------------------------------------------------------------------------------------

    private fun buildHorizontalResize(style: Style): CursorBitmap {
        if (style.threeDimensional) {
            val glyph = listOf(
                ".....O...........O.....",
                "....OO...........OO....",
                "...OHO...........OHO...",
                "..OHFOOOOOOOOOOOOOFSO..",
                ".OHHHHHHHHHHHHHHHHHFSO.",
                "OHFFFFFFFFFFFFFFFFFFFSO",
                ".OSSSSSSSSSSSSSSSSSSSO.",
                "..OSSOOOOOOOOOOOOOSSO..",
                "...OSO...........OSO...",
                "....OO...........OO....",
                ".....O...........O.....",
            )
            return centerGlyph(
                name = "${style.prefix}SizeWE",
                glyph = glyph,
                palette = style.palette,
            )
        }
        val localW = if (style.large) 29 else 21
        val localH = if (style.large) 13 else 9
        val cy = localH / 2
        val headDepth = if (style.large) 5 else 3
        val ink = mutableSetOf<Pair<Int, Int>>()
        for (x in 1 until localW - 1) {
            ink += x to cy
            if (style.large) {
                ink += x to (cy - 1)
                ink += x to (cy + 1)
            }
        }
        for (step in 1..headDepth) {
            val spread = step
            for (dy in -spread..spread) {
                ink += (1 + step) to (cy + dy)
                ink += (localW - 2 - step) to (cy + dy)
            }
        }
        return buildOutlinedFromInk(
            name = "${style.prefix}SizeWE",
            localWidth = localW,
            localHeight = localH,
            inkPixels = ink,
            hotspotLocalX = localW / 2,
            hotspotLocalY = cy,
            palette = style.palette,
        )
    }

    private fun buildVerticalResize(style: Style): CursorBitmap {
        if (style.threeDimensional) {
            val glyph = listOf(
                ".....O.....",
                "....OHO....",
                "...OHFSO...",
                "..OHFFSSO..",
                ".OHFFFFSSO.",
                "OOHFHHFFSOO",
                "...OHFSO...",
                "...OHFSO...",
                "...OHFSO...",
                "...OHFSO...",
                "...OHFSO...",
                "...OHFSO...",
                "...OHFSO...",
                "...OHFSO...",
                "...OHFSO...",
                "...OHFSO...",
                "...OHFSO...",
                "OOHFFFFSSOO",
                ".OFFFFFFSO.",
                "..OFFFSSO..",
                "...OFSSO...",
                "....OSO....",
                ".....O.....",
            )
            return centerGlyph(
                name = "${style.prefix}SizeNS",
                glyph = glyph,
                palette = style.palette,
            )
        }
        val horizontal = buildHorizontalResize(style)
        val transposed = List(CANVAS_SIZE) { y ->
            CharArray(CANVAS_SIZE) { x -> horizontal.rows[x][y] }.concatToString()
        }
        return horizontal.copy(
            name = "${style.prefix}SizeNS",
            hotspotX = horizontal.hotspotY,
            hotspotY = horizontal.hotspotX,
            rows = transposed,
        )
    }

    private fun buildNwSeResize(style: Style): CursorBitmap {
        if (style.threeDimensional) {
            val glyph = listOf(
                "OOOOOOOO...........",
                "OHHHHHSO...........",
                "OHFFFSO............",
                "OHFFSO.............",
                "OHFHFSO............",
                "OHSOHFSO...........",
                "OSO.OHFSO..........",
                "OO...OHFSO.........",
                "......OHFSO........",
                ".......OHFSO.......",
                "........OHFSO......",
                ".........OHFSO...OO",
                "..........OHFSO.OSO",
                "...........OHFSOHSO",
                "............OHFFFSO",
                ".............OHFFSO",
                "............OHFFFSO",
                "...........OHSSSSSO",
                "...........OOOOOOOO",
            )
            return centerGlyph(
                name = "${style.prefix}SizeNWSE",
                glyph = glyph,
                palette = style.palette,
            )
        }
        val localSize = if (style.large) 23 else 17
        val head = if (style.large) 8 else 6
        val ink = mutableSetOf<Pair<Int, Int>>()
        for (i in 1 until localSize - 1) {
            ink += i to i
            if (style.large && i + 1 < localSize - 1) {
                ink += (i + 1) to i
                ink += i to (i + 1)
            }
        }
        for (y in 1..head) {
            for (x in 1..head) {
                if ((x + y) <= (head + 1)) ink += x to y
            }
        }
        val tailStart = localSize - 1 - head
        val tailSumMin = (localSize - 2) * 2 - head + 1
        for (y in tailStart until localSize - 1) {
            for (x in tailStart until localSize - 1) {
                if ((x + y) >= tailSumMin) ink += x to y
            }
        }
        return buildOutlinedFromInk(
            name = "${style.prefix}SizeNWSE",
            localWidth = localSize,
            localHeight = localSize,
            inkPixels = ink,
            extraHaloPixels = setOf(0 to 0, (localSize - 1) to (localSize - 1)),
            hotspotLocalX = localSize / 2,
            hotspotLocalY = localSize / 2,
            palette = style.palette,
        )
    }

    private fun buildNeSwResize(style: Style): CursorBitmap {
        val nwse = buildNwSeResize(style)
        val pivot = nwse.hotspotX * 2
        val mirrored = List(CANVAS_SIZE) { y ->
            CharArray(CANVAS_SIZE) { x ->
                val srcX = pivot - x
                if (srcX in 0 until CANVAS_SIZE) nwse.rows[y][srcX] else '.'
            }.concatToString()
        }
        return nwse.copy(
            name = "${style.prefix}SizeNESW",
            rows = mirrored,
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 12. Move / 4-Way Resize (IDC_SIZEALL)
    // ---------------------------------------------------------------------------------------------

    private fun buildMove(style: Style): CursorBitmap {
        val localSize = if (style.large) 27 else 21
        val c = localSize / 2
        val headDepth = if (style.large) 4 else 3
        val ink = mutableSetOf<Pair<Int, Int>>()
        for (i in 1 until localSize - 1) {
            ink += i to c
            ink += c to i
            if (style.large || style.threeDimensional) {
                if (i in 3 until localSize - 3) {
                    ink += i to (c - 1)
                    ink += i to (c + 1)
                    ink += (c - 1) to i
                    ink += (c + 1) to i
                }
            }
        }
        for (step in 1..headDepth) {
            for (d in -step..step) {
                ink += (1 + step) to (c + d)
                ink += (localSize - 2 - step) to (c + d)
                ink += (c + d) to (1 + step)
                ink += (c + d) to (localSize - 2 - step)
            }
        }
        if (style.threeDimensional) {
            return buildBeveledShape(
                name = "${style.prefix}SizeAll",
                localWidth = localSize,
                localHeight = localSize,
                bodyPixels = ink,
                hotspotLocalX = c,
                hotspotLocalY = c,
                palette = style.palette,
            )
        }
        return buildOutlinedFromInk(
            name = "${style.prefix}SizeAll",
            localWidth = localSize,
            localHeight = localSize,
            inkPixels = ink,
            hotspotLocalX = c,
            hotspotLocalY = c,
            palette = style.palette,
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 13. Alternate Select / Up Arrow (IDC_UPARROW)
    // ---------------------------------------------------------------------------------------------

    private val standardUpArrowGlyph = listOf(
        ".....O.....",
        "....OHO....",
        "...OHFSO...",
        "..OHFFSSO..",
        ".OHFFFFSSO.",
        "OOHFFFFSSOO",
        "OOOOHFSOOOO",
        "...OHFSO...",
        "...OHFSO...",
        "...OHFSO...",
        "...OHFSO...",
        "...OHFSO...",
        "...OHFSO...",
        "...OHFSO...",
        "...OHFSO...",
        "...OHFSO...",
        "...OHFSO...",
        "...OHFSO...",
        "...OHFSO...",
        "...OOOOO...",
    )

    private val largeUpArrowGlyph = listOf(
        ".......O.......",
        "......OHO......",
        ".....OHFSO.....",
        "....OHFFSSO....",
        "...OHFFFFSSO...",
        "..OHFFFFFFSSO..",
        ".OHFFFFFFFFSSO.",
        "OOHFFFFFFFFSSOO",
        "OOOOOHFFFSOOOOO",
        "....OHFFFSO....",
        "....OHFFFSO....",
        "....OHFFFSO....",
        "....OHFFFSO....",
        "....OHFFFSO....",
        "....OHFFFSO....",
        "....OHFFFSO....",
        "....OHFFFSO....",
        "....OHFFFSO....",
        "....OHFFFSO....",
        "....OHFFFSO....",
        "....OHFFFSO....",
        "....OHFFFSO....",
        "....OHFFFSO....",
        "....OHFFFSO....",
        "....OHFFFSO....",
        "....OOOOOOO....",
    )

    private fun buildUpArrow(style: Style): CursorBitmap {
        val glyph = if (style.large) largeUpArrowGlyph else standardUpArrowGlyph
        val glyphW = glyph.first().length
        val offsetX = (CANVAS_SIZE - glyphW) / 2
        val offsetY = if (style.large) 2 else 5
        return placeGlyph(
            name = "${style.prefix}UpArrow",
            glyph = glyph,
            offsetX = offsetX,
            offsetY = offsetY,
            hotspotX = offsetX + glyphW / 2,
            hotspotY = offsetY,
            palette = style.palette,
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 14. Link Select / Hand (IDC_HAND)
    // ---------------------------------------------------------------------------------------------

    private val standardHandGlyph = listOf(
        ".....OO..........",
        "....OHSO.........",
        "....OHSO.........",
        "....OHSO.........",
        "....OHSO.........",
        "....OHSOOO.......",
        "....OHSOHSOOO....",
        "....OHSOHSOHSOO..",
        ".OO.OHSOHSOHSHSO.",
        "OHSOOHFOHFOHFOHSO",
        "OHFSOHFFHFFHFFHSO",
        ".OHFFHFFFFFFFFFSO",
        ".OHFFFFFFFFFFFSO.",
        "..OHFFFFFFFFFFSO.",
        "..OHFFFFFFFFFFSO.",
        "...OHFFFFFFFFSO..",
        "...OHFFFFFFFFSO..",
        "....OHFFFFFFSO...",
        "....OHFFFFFFSO...",
        "....OOOOOOOOOO...",
        "....OHFFFFFFSO...",
        "....OOOOOOOOOO...",
    )

    private val largeHandGlyph = listOf(
        "......OOO............",
        ".....OHFSO...........",
        ".....OHFSO...........",
        ".....OHFSO...........",
        ".....OHFSO...........",
        ".....OHFSO...........",
        ".....OHFSOOO.........",
        ".....OHFSOHFSOOO.....",
        ".....OHFSOHFSOHFSOO..",
        ".OO..OHFSOHFSOHFSHSO.",
        "OHSO.OHFSOHFFOHFFOHSO",
        "OHFSOOHFFOHFFOHFFOHSO",
        "OHFFSOHFFFHFFFHFFFHSO",
        ".OHFFFHFFFFFFFFFFFFSO",
        ".OHFFFFFFFFFFFFFFFSO.",
        "..OHFFFFFFFFFFFFFFSO.",
        "..OHFFFFFFFFFFFFFFSO.",
        "...OHFFFFFFFFFFFFSO..",
        "...OHFFFFFFFFFFFFSO..",
        "....OHFFFFFFFFFFSO...",
        "....OHFFFFFFFFFFSO...",
        ".....OHFFFFFFFFSO....",
        ".....OHFFFFFFFFSO....",
        ".....OOOOOOOOOOOO....",
        ".....OHFFFFFFFFSO....",
        ".....OHFFFFFFFFSO....",
        ".....OOOOOOOOOOOO....",
    )

    private fun buildHand(style: Style): CursorBitmap {
        val glyph = if (style.large) largeHandGlyph else standardHandGlyph
        val offsetX = if (style.large) 5 else 7
        val offsetY = if (style.large) 2 else 4
        val tipLocalX = if (style.large) 7 else 5
        return placeGlyph(
            name = "${style.prefix}Hand",
            glyph = glyph,
            offsetX = offsetX,
            offsetY = offsetY,
            hotspotX = offsetX + tipLocalX,
            hotspotY = offsetY,
            palette = style.palette,
        )
    }

    // ---------------------------------------------------------------------------------------------
    // Grid helpers
    // ---------------------------------------------------------------------------------------------

    private fun emptyGrid(): Array<CharArray> = Array(CANVAS_SIZE) { CharArray(CANVAS_SIZE) { '.' } }

    private fun blit(grid: Array<CharArray>, glyph: List<String>, offsetX: Int, offsetY: Int) {
        glyph.forEachIndexed { y, row ->
            val gy = offsetY + y
            if (gy in 0 until CANVAS_SIZE) {
                row.forEachIndexed { x, ch ->
                    val gx = offsetX + x
                    if (ch != '.' && gx in 0 until CANVAS_SIZE) {
                        grid[gy][gx] = ch
                    }
                }
            }
        }
    }

    private fun placeGlyph(
        name: String,
        glyph: List<String>,
        offsetX: Int,
        offsetY: Int,
        hotspotX: Int,
        hotspotY: Int,
        palette: Map<Char, Color>,
    ): CursorBitmap {
        val grid = emptyGrid()
        blit(grid, glyph, offsetX, offsetY)
        return gridToBitmap(name, grid, hotspotX, hotspotY, palette)
    }

    private fun centerGlyph(
        name: String,
        glyph: List<String>,
        palette: Map<Char, Color>,
    ): CursorBitmap {
        val glyphH = glyph.size
        val glyphW = glyph.first().length
        val offsetX = (CANVAS_SIZE - glyphW) / 2
        val offsetY = (CANVAS_SIZE - glyphH) / 2
        return placeGlyph(
            name = name,
            glyph = glyph,
            offsetX = offsetX,
            offsetY = offsetY,
            hotspotX = offsetX + glyphW / 2,
            hotspotY = offsetY + glyphH / 2,
            palette = palette,
        )
    }

    private fun buildOutlinedFromInk(
        name: String,
        localWidth: Int,
        localHeight: Int,
        inkPixels: Set<Pair<Int, Int>>,
        extraHaloPixels: Set<Pair<Int, Int>> = emptySet(),
        hotspotLocalX: Int,
        hotspotLocalY: Int,
        palette: Map<Char, Color>,
    ): CursorBitmap {
        val offsetX = (CANVAS_SIZE - localWidth) / 2
        val offsetY = (CANVAS_SIZE - localHeight) / 2
        val grid = emptyGrid()

        val haloPixels = buildSet {
            addAll(extraHaloPixels)
            for ((bx, by) in inkPixels) {
                add((bx - 1) to by)
                add((bx + 1) to by)
                add(bx to (by - 1))
                add(bx to (by + 1))
            }
        }
        for ((hx, hy) in haloPixels) {
            if ((hx to hy) !in inkPixels) {
                val cx = offsetX + hx
                val cy = offsetY + hy
                if (cx in 0 until CANVAS_SIZE && cy in 0 until CANVAS_SIZE) {
                    grid[cy][cx] = 'K'
                }
            }
        }
        for ((bx, by) in inkPixels) {
            val cx = offsetX + bx
            val cy = offsetY + by
            if (cx in 0 until CANVAS_SIZE && cy in 0 until CANVAS_SIZE) {
                grid[cy][cx] = 'I'
            }
        }
        return gridToBitmap(
            name = name,
            grid = grid,
            hotspotX = offsetX + hotspotLocalX,
            hotspotY = offsetY + hotspotLocalY,
            palette = palette,
        )
    }

    /**
     * Converts a silhouette of [bodyPixels] into a 3D beveled cursor with a 1px `'O'` border,
     * `'H'` highlight on top-left interior edges, `'S'` shadow on bottom-right interior edges,
     * and `'F'` primary fill in the interior.
     */
    private fun buildBeveledShape(
        name: String,
        localWidth: Int,
        localHeight: Int,
        bodyPixels: Set<Pair<Int, Int>>,
        hotspotLocalX: Int,
        hotspotLocalY: Int,
        palette: Map<Char, Color>,
    ): CursorBitmap {
        val offsetX = (CANVAS_SIZE - localWidth) / 2
        val offsetY = (CANVAS_SIZE - localHeight) / 2
        val grid = emptyGrid()

        // 1px outer border around the silhouette
        for ((bx, by) in bodyPixels) {
            val neighbors = listOf((bx - 1) to by, (bx + 1) to by, bx to (by - 1), bx to (by + 1))
            for ((nx, ny) in neighbors) {
                if ((nx to ny) !in bodyPixels) {
                    val cx = offsetX + nx
                    val cy = offsetY + ny
                    if (cx in 0 until CANVAS_SIZE && cy in 0 until CANVAS_SIZE) {
                        grid[cy][cx] = 'O'
                    }
                }
            }
        }
        // Shaded interior: highlight along top-left exposed edges, shadow along bottom-right
        for ((bx, by) in bodyPixels) {
            val cx = offsetX + bx
            val cy = offsetY + by
            if (cx !in 0 until CANVAS_SIZE || cy !in 0 until CANVAS_SIZE) continue
            val exposedTopLeft = ((bx - 1) to by) !in bodyPixels || (bx to (by - 1)) !in bodyPixels
            val exposedBottomRight = ((bx + 1) to by) !in bodyPixels || (bx to (by + 1)) !in bodyPixels
            grid[cy][cx] = when {
                exposedTopLeft && !exposedBottomRight -> 'H'
                exposedBottomRight && !exposedTopLeft -> 'S'
                else -> 'F'
            }
        }
        return gridToBitmap(
            name = name,
            grid = grid,
            hotspotX = offsetX + hotspotLocalX,
            hotspotY = offsetY + hotspotLocalY,
            palette = palette,
        )
    }

    private fun gridToBitmap(
        name: String,
        grid: Array<CharArray>,
        hotspotX: Int,
        hotspotY: Int,
        palette: Map<Char, Color>,
    ): CursorBitmap = CursorBitmap(
        name = name,
        width = CANVAS_SIZE,
        height = CANVAS_SIZE,
        hotspotX = hotspotX,
        hotspotY = hotspotY,
        rows = grid.map { it.concatToString() },
        palette = palette,
    )
}

/**
 * Encodes [CursorBitmap] as a compact inline SVG data URI (`shape-rendering='crispEdges'`)
 * suitable for CSS `cursor: url("...") <hotspotX> <hotspotY>, <fallback>`.
 */
internal fun CursorBitmap.toCssCursorValue(fallbackKeyword: String): String {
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
        // Group distinct symbols by hex fill so each color emits a single merged <path>
        val colorGroups = linkedMapOf<String, MutableSet<Char>>()
        for ((symbol, color) in palette) {
            if (color.alpha <= 0f) continue
            val hex = color.toCssHex()
            colorGroups.getOrPut(hex) { linkedSetOf() }.add(symbol)
        }
        for ((hex, symbols) in colorGroups) {
            appendColorRuns(this, symbols, hex)
        }
        append("</svg>")
    }
    val encoded = svg
        .replace("%", "%25")
        .replace("#", "%23")
        .replace("<", "%3C")
        .replace(">", "%3E")
        .replace("'", "%27")
        .replace("\"", "%22")
        .replace(" ", "%20")
    return "url(\"data:image/svg+xml,$encoded\") $hotspotX $hotspotY, $fallbackKeyword"
}

private fun Color.toCssHex(): String {
    val rgb = toArgb() and 0x00FFFFFF
    val hex = rgb.toString(16).padStart(6, '0')
    return "#$hex"
}

private fun CursorBitmap.appendColorRuns(
    out: StringBuilder,
    targets: Set<Char>,
    fill: String,
) {
    val pathData = buildString {
        rows.forEachIndexed { y, row ->
            var x = 0
            while (x < width) {
                if (row[x] in targets) {
                    val start = x
                    while (x < width && row[x] in targets) x++
                    val runLen = x - start
                    append('M').append(start).append(' ').append(y)
                    append('h').append(runLen).append("v1h-").append(runLen).append('z')
                } else {
                    x++
                }
            }
        }
    }
    if (pathData.isEmpty()) return
    out.append("<path fill='")
    out.append(fill)
    out.append("' d='")
    out.append(pathData)
    out.append("'/>")
}
