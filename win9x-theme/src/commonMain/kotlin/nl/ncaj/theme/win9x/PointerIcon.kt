package nl.ncaj.theme.win9x

import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import nl.ncaj.theme.win9x.controls.WindowResizeEdge

/**
 * Platform fallback cursor role used when a custom [CursorBitmap] cannot be installed (for
 * example in headless environments or on platforms without custom cursor support) and by
 * [Win9xPointerSchemes.system].
 */
enum class PointerFallback(val cssKeyword: String) {
    Default("default"),
    Help("help"),
    Progress("progress"),
    Wait("wait"),
    Crosshair("crosshair"),
    Text("text"),
    NotAllowed("not-allowed"),
    VerticalResize("ns-resize"),
    HorizontalResize("ew-resize"),
    NorthWestSouthEastResize("nwse-resize"),
    NorthEastSouthWestResize("nesw-resize"),
    Move("move"),
    UpArrow("default"),
    Hand("pointer"),
}

/**
 * Creates a platform [PointerIcon] from a pixel-exact [CursorBitmap], falling back to [fallback]
 * when custom cursors are unavailable on the current platform.
 */
fun win9xPointerIcon(
    bitmap: CursorBitmap,
    fallback: PointerFallback = PointerFallback.Default,
): PointerIcon = createCustomPointerIcon(bitmap, fallback)

/**
 * Returns the host OS/browser system [PointerIcon] corresponding to [fallback].
 */
fun systemPointerIcon(fallback: PointerFallback): PointerIcon = createSystemPointerIcon(fallback)

internal expect fun createCustomPointerIcon(
    bitmap: CursorBitmap,
    fallback: PointerFallback,
): PointerIcon

internal expect fun createSystemPointerIcon(fallback: PointerFallback): PointerIcon

/**
 * Applies [icon] as the hover pointer icon for this element.
 *
 * Prefer this over `Modifier.pointerHoverIcon` when binding to [Win9xTheme.pointerScheme] so live
 * pointer scheme switches between custom cursors always propagate on Compose Desktop (where
 * `AwtCursor.equals` only compares `Cursor.getType()`, treating all custom cursors as equal).
 */
@NonRestartableComposable
@Composable
expect fun Modifier.win9xPointerHoverIcon(
    icon: PointerIcon,
    overrideDescendants: Boolean = false,
): Modifier

/**
 * Windows 95 / 98 mouse pointer scheme modeled on Control Panel → Mouse → Pointers
 * (`HKEY_CURRENT_USER\Control Panel\Cursors`).
 *
 * Provide a custom or built-in scheme via [Win9xTheme] (`pointerScheme = ...`) and read roles via
 * [Win9xTheme.pointerScheme]. Built-in classic schemes are available on [Win9xPointerSchemes].
 *
 * @property arrow `IDC_ARROW` — Normal Select.
 * @property help `IDC_HELP` — Help Select (`?`).
 * @property appStarting `IDC_APPSTARTING` — Working In Background (arrow + hourglass).
 * @property wait `IDC_WAIT` — Busy (hourglass).
 * @property crosshair `IDC_CROSS` — Precision Select.
 * @property text `IDC_IBEAM` — Text Select.
 * @property no `IDC_NO` — Unavailable.
 * @property verticalResize `IDC_SIZENS` — Vertical Resize (`↕`).
 * @property horizontalResize `IDC_SIZEWE` — Horizontal Resize (`↔`).
 * @property northWestSouthEastResize `IDC_SIZENWSE` — Diagonal Resize 1 (`↖↘`).
 * @property northEastSouthWestResize `IDC_SIZENESW` — Diagonal Resize 2 (`↗↙`).
 * @property move `IDC_SIZEALL` — Move (4-way arrow).
 * @property upArrow `IDC_UPARROW` — Alternate Select.
 * @property hand `IDC_HAND` — Link Select.
 */
@Stable
class PointerScheme(
    arrow: PointerIcon,
    help: PointerIcon,
    appStarting: PointerIcon,
    wait: PointerIcon,
    crosshair: PointerIcon,
    text: PointerIcon,
    no: PointerIcon,
    verticalResize: PointerIcon,
    horizontalResize: PointerIcon,
    northWestSouthEastResize: PointerIcon,
    northEastSouthWestResize: PointerIcon,
    move: PointerIcon,
    upArrow: PointerIcon,
    hand: PointerIcon,
) {
    var arrow by mutableStateOf(arrow, referentialEqualityPolicy())
        internal set
    var help by mutableStateOf(help, referentialEqualityPolicy())
        internal set
    var appStarting by mutableStateOf(appStarting, referentialEqualityPolicy())
        internal set
    var wait by mutableStateOf(wait, referentialEqualityPolicy())
        internal set
    var crosshair by mutableStateOf(crosshair, referentialEqualityPolicy())
        internal set
    var text by mutableStateOf(text, referentialEqualityPolicy())
        internal set
    var no by mutableStateOf(no, referentialEqualityPolicy())
        internal set
    var verticalResize by mutableStateOf(verticalResize, referentialEqualityPolicy())
        internal set
    var horizontalResize by mutableStateOf(horizontalResize, referentialEqualityPolicy())
        internal set
    var northWestSouthEastResize by mutableStateOf(northWestSouthEastResize, referentialEqualityPolicy())
        internal set
    var northEastSouthWestResize by mutableStateOf(northEastSouthWestResize, referentialEqualityPolicy())
        internal set
    var move by mutableStateOf(move, referentialEqualityPolicy())
        internal set
    var upArrow by mutableStateOf(upArrow, referentialEqualityPolicy())
        internal set
    var hand by mutableStateOf(hand, referentialEqualityPolicy())
        internal set

    fun copy(
        arrow: PointerIcon = this.arrow,
        help: PointerIcon = this.help,
        appStarting: PointerIcon = this.appStarting,
        wait: PointerIcon = this.wait,
        crosshair: PointerIcon = this.crosshair,
        text: PointerIcon = this.text,
        no: PointerIcon = this.no,
        verticalResize: PointerIcon = this.verticalResize,
        horizontalResize: PointerIcon = this.horizontalResize,
        northWestSouthEastResize: PointerIcon = this.northWestSouthEastResize,
        northEastSouthWestResize: PointerIcon = this.northEastSouthWestResize,
        move: PointerIcon = this.move,
        upArrow: PointerIcon = this.upArrow,
        hand: PointerIcon = this.hand,
    ): PointerScheme = PointerScheme(
        arrow = arrow,
        help = help,
        appStarting = appStarting,
        wait = wait,
        crosshair = crosshair,
        text = text,
        no = no,
        verticalResize = verticalResize,
        horizontalResize = horizontalResize,
        northWestSouthEastResize = northWestSouthEastResize,
        northEastSouthWestResize = northEastSouthWestResize,
        move = move,
        upArrow = upArrow,
        hand = hand,
    )
}

internal fun PointerScheme.updatePointerSchemeFrom(other: PointerScheme) {
    arrow = other.arrow
    help = other.help
    appStarting = other.appStarting
    wait = other.wait
    crosshair = other.crosshair
    text = other.text
    no = other.no
    verticalResize = other.verticalResize
    horizontalResize = other.horizontalResize
    northWestSouthEastResize = other.northWestSouthEastResize
    northEastSouthWestResize = other.northEastSouthWestResize
    move = other.move
    upArrow = other.upArrow
    hand = other.hand
}

/**
 * Built-in classic Windows 95 / 98 mouse pointer schemes modeled on Control Panel → Mouse → Pointers.
 */
object Win9xPointerSchemes {

    /** Classic Windows 95 / 98 "Windows Standard" white-fill, black-outline pointer set. */
    fun windowsStandard(): PointerScheme = fromStyle(Win9xCursors.Style.WindowsStandard)

    /** Classic Windows 95 / 98 "Windows Standard (large)" pointer set. */
    fun windowsStandardLarge(): PointerScheme = fromStyle(Win9xCursors.Style.WindowsStandardLarge)

    /** Classic Windows 95 / 98 "Windows Black" black-fill, white-outline pointer set. */
    fun windowsBlack(): PointerScheme = fromStyle(Win9xCursors.Style.WindowsBlack)

    /** Classic Windows 95 / 98 "Windows Black (large)" pointer set. */
    fun windowsBlackLarge(): PointerScheme = fromStyle(Win9xCursors.Style.WindowsBlackLarge)

    /** Classic Windows 95 Plus! / 98 "3D-White" beveled silver/white pointer set. */
    fun threeDWhite(): PointerScheme = fromStyle(Win9xCursors.Style.ThreeDWhite)

    /** Classic Windows 95 Plus! / 98 "3D-Bronze" beveled bronze/gold pointer set. */
    fun threeDBronze(): PointerScheme = fromStyle(Win9xCursors.Style.ThreeDBronze)

    /** Native host OS/browser system cursors without custom Win9x bitmaps. */
    fun system(): PointerScheme = PointerScheme(
        arrow = systemPointerIcon(PointerFallback.Default),
        help = systemPointerIcon(PointerFallback.Help),
        appStarting = systemPointerIcon(PointerFallback.Progress),
        wait = systemPointerIcon(PointerFallback.Wait),
        crosshair = systemPointerIcon(PointerFallback.Crosshair),
        text = systemPointerIcon(PointerFallback.Text),
        no = systemPointerIcon(PointerFallback.NotAllowed),
        verticalResize = systemPointerIcon(PointerFallback.VerticalResize),
        horizontalResize = systemPointerIcon(PointerFallback.HorizontalResize),
        northWestSouthEastResize = systemPointerIcon(PointerFallback.NorthWestSouthEastResize),
        northEastSouthWestResize = systemPointerIcon(PointerFallback.NorthEastSouthWestResize),
        move = systemPointerIcon(PointerFallback.Move),
        upArrow = systemPointerIcon(PointerFallback.UpArrow),
        hand = systemPointerIcon(PointerFallback.Hand),
    )

    private fun fromStyle(style: Win9xCursors.Style): PointerScheme {
        val set = Win9xCursors.cursorSet(style)
        return PointerScheme(
            arrow = win9xPointerIcon(set.arrow, PointerFallback.Default),
            help = win9xPointerIcon(set.help, PointerFallback.Help),
            appStarting = win9xPointerIcon(set.appStarting, PointerFallback.Progress),
            wait = win9xPointerIcon(set.wait, PointerFallback.Wait),
            crosshair = win9xPointerIcon(set.crosshair, PointerFallback.Crosshair),
            text = win9xPointerIcon(set.text, PointerFallback.Text),
            no = win9xPointerIcon(set.no, PointerFallback.NotAllowed),
            verticalResize = win9xPointerIcon(set.verticalResize, PointerFallback.VerticalResize),
            horizontalResize = win9xPointerIcon(set.horizontalResize, PointerFallback.HorizontalResize),
            northWestSouthEastResize = win9xPointerIcon(
                set.northWestSouthEastResize,
                PointerFallback.NorthWestSouthEastResize,
            ),
            northEastSouthWestResize = win9xPointerIcon(
                set.northEastSouthWestResize,
                PointerFallback.NorthEastSouthWestResize,
            ),
            move = win9xPointerIcon(set.move, PointerFallback.Move),
            upArrow = win9xPointerIcon(set.upArrow, PointerFallback.UpArrow),
            hand = win9xPointerIcon(set.hand, PointerFallback.Hand),
        )
    }
}

internal fun resizePointerIcon(
    edge: WindowResizeEdge?,
    pointerScheme: PointerScheme,
): PointerIcon = when (edge) {
    WindowResizeEdge.North, WindowResizeEdge.South -> pointerScheme.verticalResize
    WindowResizeEdge.East, WindowResizeEdge.West -> pointerScheme.horizontalResize
    WindowResizeEdge.NorthWest, WindowResizeEdge.SouthEast -> pointerScheme.northWestSouthEastResize
    WindowResizeEdge.NorthEast, WindowResizeEdge.SouthWest -> pointerScheme.northEastSouthWestResize
    null -> pointerScheme.arrow
}
