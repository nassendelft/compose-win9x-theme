package nl.ncaj.theme.win9x.vector

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Classic 16x16 Windows 9x pixel-art shell icons for use in [nl.ncaj.theme.win9x.controls.Taskbar],
 * [nl.ncaj.theme.win9x.controls.StartMenuPopup], Quick Launch, and System Tray controls.
 */
object Win9xShellIcons {
    private val Palette: Map<Char, Color> = mapOf(
        'K' to Color(0xFF000000), // Black (outer shadow & outlines)
        'A' to Color(0xFF404040), // Charcoal (soft dark edge)
        'D' to Color(0xFF808080), // Dark gray (3D bevel shadow / soft top-left outline)
        'S' to Color(0xFFC0C0C0), // Silver (classic 3D chrome)
        'L' to Color(0xFFDFDFDF), // Light silver (subtle highlight)
        'W' to Color(0xFFFFFFFF), // White (specular bevel / paper)
        'P' to Color(0xFFFFFFC0), // Cream (warm folder highlight)
        'Y' to Color(0xFFFFFF00), // Yellow (bright highlight)
        'G' to Color(0xFFE8C840), // Warm gold (folder / pencil / speaker midtone)
        'B' to Color(0xFFB89020), // Ochre (folder / gold shade)
        'O' to Color(0xFF808000), // Olive (classic Win9x folder outline & deep shade)
        'E' to Color(0xFFFF8080), // Pink / light red (eraser / red highlight)
        'R' to Color(0xFFFF0000), // Red (vibrant flag / mute / eraser)
        'M' to Color(0xFF800000), // Maroon (red shadow)
        'H' to Color(0xFF80FF80), // Light green (green highlight / power LED)
        'V' to Color(0xFF00C000), // Green (flag pane)
        'F' to Color(0xFF008000), // Dark green (green shade)
        'C' to Color(0xFF00FFFF), // Cyan (glass glint / notepad header / speed trail)
        'I' to Color(0xFF4090FF), // Sky blue (blue highlight / wave)
        'U' to Color(0xFF0000FF), // Blue (flag pane / sound wave)
        'N' to Color(0xFF000080), // Navy (title bar / deep accent)
        'T' to Color(0xFF008080), // Teal (CRT desktop / desk blotter / notepad)
        'Q' to Color(0xFF004040), // Dark teal (CRT / blotter inner shadow)
        'Z' to Color(0xFF800080), // Purple (Help book spine)
        'X' to Color(0xFFD09850), // Wood tan (pencil cone / handle)
        'J' to Color(0xFF604020), // Dark brown (handle shade)
    )

    private fun pixelIcon(name: String, vararg rows: String): ImageVector =
        win9xPixelIcon(name = name, rows = rows.asList(), palette = Palette)

    /** Retro 4-pane waving start emblem for the Start button and shell windows. */
    val WindowsFlag: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.WindowsFlag",
            "................",
            ".....KKKKK......",
            "....KERRRKKKKK..",
            ".K..KRRRRKHVVK..",
            ".R.KKRRRRKVVVK..",
            "...KKRRRMKVVFK..",
            ".K..KKKKKKVVFK..",
            "..K.KIUUUKKKKK..",
            ".U..KIUUUKYYGK..",
            "..K.KUUUUKYGGK..",
            ".K..KUUUNKGGGK..",
            "....KKKKKKGGOK..",
            ".........KKKKK..",
            "................",
            "................",
            "................",
        )
    }

    /** Classic 3D shaded yellow folder icon. */
    val Folder: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.Folder",
            "................",
            "................",
            "..OOOOO.........",
            ".OPPPPYO........",
            ".OPYYYYOOOOOOO..",
            ".OWWWWWWWWWWWWK.",
            ".OWYYYYYYYYYYGK.",
            ".OWYGGGGGGGGGGK.",
            ".OWYGGGGGGGGGGK.",
            ".OWYGGGGGGGGGGK.",
            ".OWYGGGGGGGGGGK.",
            ".OWGGGGGGGGGGBK.",
            ".OGOOOOOOOOOOOK.",
            "..KKKKKKKKKKKKK.",
            "................",
            "................",
        )
    }

    /** Start Menu Programs icon: shaded folder paired with a beveled mini application window. */
    val Programs: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.Programs",
            "................",
            ".OOOO...........",
            "OPPPYO..........",
            "OPYYYOOOOOO.....",
            "OWWWWWWWWWWK....",
            "OWYYYYYYYYGK....",
            "OWYGGDDDDDDDDDD.",
            "OWYGGDWNNNNNWNK.",
            "OWYGGDWNNNNNNNK.",
            "OWYGGDWWWWWWWWK.",
            "OGOOODWWDWWDWSK.",
            ".KKKKDWWWWWWWWK.",
            ".....DWWDWWDDWK.",
            ".....DWWWWWWWSK.",
            ".....DSSSSSSSSK.",
            ".....KKKKKKKKKK.",
        )
    }

    /** Start Menu Documents icon: open shaded folder holding a lined document page. */
    val Documents: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.Documents",
            "....DDDDDD......",
            "....DWWWWDD.....",
            "....DWWWWWDK....",
            "....DWWNNWWK....",
            ".OOODWWWWWWK....",
            "OPPPDWWDDDDK....",
            "OPYYDWWWWWWKO...",
            "OWWWWWWWWWWWWWK.",
            "OWYYYYYYYYYYYGK.",
            "OWYGGGGGGGGGGGK.",
            "OWYGGGGGGGGGGGK.",
            "OWYGGGGGGGGGGGK.",
            "OWGGGGGGGGGGGBK.",
            "OGOOOOOOOOOOOOK.",
            ".KKKKKKKKKKKKKK.",
            "................",
        )
    }

    /** Start Menu Settings icon: shaded folder paired with a 3D metallic gear. */
    val Settings: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.Settings",
            "................",
            ".OOOO...........",
            "OPPPYO..........",
            "OPYYYOOOOOO.....",
            "OWWWWWWWWWWK....",
            "OWYYYYYYYYGK....",
            "OWYGGGGGGGK.....",
            "OWYGGGGGG.AAA...",
            "OWYGGGG.A.AWA.A.",
            "OWYGGGAWAAWAAWK.",
            "OGOOO..AWWAAWK..",
            ".KKKK.AWWA.ASWK.",
            ".......AWSAASK..",
            "......AKAAWAAKK.",
            ".......K.KSK.K..",
            ".........KKK....",
        )
    }

    /** Start Menu Find icon: 3D magnifying glass inspecting a lined document. */
    val Find: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.Find",
            ".DDDDDD.........",
            ".DWWWWDD........",
            ".DWWWWWDK.......",
            ".DWWDDDWWK......",
            ".DWWDDDDDK......",
            ".DWWWDKKKK......",
            ".DWWWKWCICK.....",
            ".DWWKWWCIICK....",
            ".DWWKCCIIICK....",
            ".DWWKCIUUICK....",
            ".DWWWKIIUKK.....",
            ".DWWWWKKKKXK....",
            ".KKKKKKKK.KXK...",
            "...........KXK..",
            "............KJK.",
            ".............KK.",
        )
    }

    /** Start Menu Help icon: 3D yellow-and-purple reference book with question mark. */
    val Help: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.Help",
            "................",
            "...DDDDDDDDDD...",
            "..DZZPPPPPPYYK..",
            "..DZZPYYNNYYGK..",
            "..DZZPYNYYNYGK..",
            "..DZZPYYYYNYGK..",
            "..DZZPYYYNYGGK..",
            "..DZZPYYNYGGGK..",
            "..DZZPYYYYGGGK..",
            "..DZZPYYNYGGOK..",
            "..DZZPGGGGGOOK..",
            "..DZZOOOOOOOOK..",
            "..DZZWWWWWWWWK..",
            "..DZZWSSSSSSWK..",
            "...KKKKKKKKKK...",
            "................",
        )
    }

    /** Start Menu Run icon: beveled Win9x dialog with cyan/blue speed trails. */
    val Run: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.Run",
            "................",
            "................",
            ".....DDDDDDDDDD.",
            ".....DWWWWWWWWK.",
            ".CI..DWNNNNNWNK.",
            ".....DWNNNNNNNK.",
            "CIIU.DWSSSSSSSK.",
            ".....DWSWWWWWSK.",
            "..IU.DWSWDDWWSK.",
            ".....DWSWWWWWSK.",
            ".CI..DWSSSSDSSK.",
            ".....DWSSSSSSSK.",
            ".....DSSSSSSSSK.",
            ".....KKKKKKKKKK.",
            "................",
            "................",
        )
    }

    /** Start Menu Shut Down icon: classic 3D beige CRT monitor on a desktop base. */
    val ShutDown: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.ShutDown",
            "................",
            "..DDDDDDDDDDDD..",
            ".DWWWWWWWWWWWWK.",
            ".DWSDDDDDDDDSDK.",
            ".DWSDQCTTTTTWDK.",
            ".DWSDQTTTTTTWDK.",
            ".DWSDQTTTTQTWDK.",
            ".DWSDQTTQQQTWDK.",
            ".DWSDWWWWWWWSDK.",
            ".DWSSSSSSSSSHDK.",
            ".DSSSSSSSSSSSDK.",
            "..KKKKDDDDKKKK..",
            "....DWWSSDDK....",
            "..DDWWWWWWWWDD..",
            ".DSSSSSSDDDSSLK.",
            ".KKKKKKKKKKKKKK.",
        )
    }

    /** Quick Launch Show Desktop icon: classic Win98 teal desk blotter, notepad, and diagonal pencil. */
    val ShowDesktop: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.ShowDesktop",
            "............DD..",
            "...........DERK.",
            "..........DWSKK.",
            ".........DYGOK..",
            "........DYGOK...",
            ".DDDDDDDYGOKDDD.",
            "DQTTTTTDGOKTTTQK",
            "DQTWWWWPXKDTTTQK",
            "DQTWWDDPKWDTTTQK",
            "DQTWWWWWWWDTTTQK",
            "DQTWWDDDDWWTTTQK",
            "DQTWWWWWWWWTTTQK",
            "DQTWWDDDDWWTTTQK",
            "DQQTTTTTTTTTTQQK",
            ".KKKKKKKKKKKKKK.",
            "................",
        )
    }

    /** System Tray Volume speaker icon with curved sound waves. */
    val Volume: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.Volume",
            "................",
            ".......DD.......",
            "......DWYK......",
            ".....DWYYK..U...",
            "....DWYGGK...U..",
            ".DDDWYGGGK.I..U.",
            "DWWWYGGGGK..I.U.",
            "DWSSYGGGGK..I.U.",
            "DWSSGGGGGK..I.U.",
            "DDDDDSBBBK..I.U.",
            ".KKKKDOBOK.I..U.",
            ".....KOOOK...U..",
            "......KOOK..U...",
            ".......KKK......",
            "................",
            "................",
        )
    }

    /** System Tray muted Volume speaker icon with red prohibition badge. */
    val VolumeMuted: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.VolumeMuted",
            "................",
            ".......DD.......",
            "......DWLK......",
            ".....DWLLK......",
            "....DWLSSK......",
            ".DDDWLSSSK......",
            "DWWWLSSSSK......",
            "DWSSSLLLLK......",
            "DWSSSSSSSK.RRR..",
            "DDDDDSDDDKRRWWR.",
            ".KKKKDDDSRWRWWWR",
            ".....KDDDRWWRWWR",
            "......KDDRWWWRWR",
            ".......KK.RWWRR.",
            "...........RRR..",
            "................",
        )
    }

    /** Generic beveled 16x16 Win9x application window icon for task buttons. */
    val Window: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.Window",
            "................",
            ".DDDDDDDDDDDDDD.",
            ".DWWWWWWWWWWWWK.",
            ".DWNNNNNNNNWSWK.",
            ".DWNNNNNNNNWSWK.",
            ".DWWWWWWWWWWWWK.",
            ".DWSSSSSSSSSSSK.",
            ".DWWWWWWWWWWWWK.",
            ".DWWDWWDDWWWWWK.",
            ".DWWWWWWWWWWWWK.",
            ".DWWDDDDWWDDWWK.",
            ".DWWWWWWWWWWWWK.",
            ".DSSSSSSSSSSSSK.",
            ".KKKKKKKKKKKKKK.",
            "................",
            "................",
        )
    }

    /** Classic Win9x cyan-bound Notepad icon with spiral binding and ruled lines. */
    val Notepad: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.Notepad",
            "................",
            "..A.A.A.A.A.A...",
            ".DTTTTTTTTTTTTK.",
            ".DTCCCCCCCCCCCK.",
            ".DTTTTTTTTTTTTK.",
            ".DWWWWWWWWWWWWK.",
            ".DWWDDDDDDDDWWK.",
            ".DWWWWWWWWWWWWK.",
            ".DWWDDDDDDWWWWK.",
            ".DWWWWWWWWWWWWK.",
            ".DWWDDDDDDDDWWK.",
            ".DWWWWWWWWWWWWK.",
            ".DWWDDDDWWWWWWK.",
            ".DWWWWWWWWWWWSK.",
            ".KKKKKKKKKKKKKK.",
            "................",
        )
    }

    /** Classic Win9x My Computer icon: beige CRT monitor on a horizontal desktop PC chassis. */
    val MyComputer: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.MyComputer",
            "..DDDDDDDDDDDD..",
            ".DWWWWWWWWWWWWK.",
            ".DWSDDDDDDDDSDK.",
            ".DWSDQCTTTTTWDK.",
            ".DWSDQTTTTTTWDK.",
            ".DWSDQTTTTTTWDK.",
            ".DWSDQTTTTQTWDK.",
            ".DWSDWWWWWWWSDK.",
            ".DWSSSSSSSSSHDK.",
            "..KKKKKKKKKKKK..",
            ".DDDDDDDDDDDDDD.",
            "DWWWWWWWWWWWWWWK",
            "DWSSKKKKKSSSHSDK",
            "DWSSDDDDDSSSDSDK",
            "DSSSSSSSSSSSSSSK",
            ".KKKKKKKKKKKKKK.",
        )
    }

    /** Classic Win9x Recycle Bin wastebasket with green recycling emblem. */
    val RecycleBin: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.RecycleBin",
            "....DD..DDD.....",
            "...DWWDDWWWK....",
            "..DDDDDDDDDDDD..",
            ".DWWWWWWWWWWWWK.",
            ".DSSSSSSSSSSSSK.",
            "..DWSWSSSSWSSK..",
            "..DWSWFVVFWSSK..",
            "..DWSSVWWVSSSK..",
            "..DWSSVWWVSSSK..",
            "..DWSWFVVFWSSK..",
            "...DWSWSSWSSK...",
            "...DWSSSSSSSK...",
            "...DWSWSSWSSK...",
            "...DSSSSSSSSK...",
            "....KKKKKKKK....",
            "................",
        )
    }

    /** Classic Win9x dog-eared text document sheet with ruled lines. */
    val TextDocument: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.TextDocument",
            "..DDDDDDDDD.....",
            "..DWWWWWWWDD....",
            "..DWWWWWWWDWK...",
            "..DWWDDDDWWDDK..",
            "..DWWWWWWWDDDK..",
            "..DWWDDDDDDWWK..",
            "..DWWWWWWWWWWK..",
            "..DWWDDDDDDWWK..",
            "..DWWWWWWWWWWK..",
            "..DWWDDDDWWWWK..",
            "..DWWWWWWWWWWK..",
            "..DWWDDDDDDWWK..",
            "..DWWWWWWWWWWK..",
            "..DSSSSSSSSSSK..",
            "..KKKKKKKKKKKK..",
            "................",
        )
    }

    /** Classic Win9x Display Properties CRT monitor displaying a miniature desktop window. */
    val DisplayProperties: ImageVector by lazy {
        pixelIcon(
            "Win9xShell.DisplayProperties",
            "................",
            "..DDDDDDDDDDDD..",
            ".DWWWWWWWWWWWWK.",
            ".DWSDDDDDDDDSDK.",
            ".DWSDQTTTTTTWDK.",
            ".DWSDQTNNNNTWDK.",
            ".DWSDQTWWWWTWDK.",
            ".DWSDQTWYYWTWDK.",
            ".DWSDQTTTTTTWDK.",
            ".DWSDWWWWWWWSDK.",
            ".DWSSSSSSSSSHDK.",
            "..KKKKDDDDKKKK..",
            "....DWWSSDDK....",
            "..DDWWWWWWWWDD..",
            ".DSSSSSSDDDSSLK.",
            ".KKKKKKKKKKKKKK.",
        )
    }
}
