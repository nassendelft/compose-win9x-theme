package nl.ncaj.theme.win9x

import androidx.compose.ui.input.pointer.PointerIcon
import nl.ncaj.theme.win9x.controls.WindowResizeEdge
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class PointerIconJvmTest {

    @Test
    fun allJvmCustomPointerIconsInstantiateCleanly() {
        val horizontal = horizontalResizePointerIcon()
        val vertical = verticalResizePointerIcon()
        val nwse = southEastResizePointerIcon()
        val nesw = northEastResizePointerIcon()
        val help = helpPointerIcon()

        assertNotEquals(PointerIcon.Default, horizontal)
        assertNotEquals(PointerIcon.Default, vertical)
        assertNotEquals(PointerIcon.Default, nwse)
        assertNotEquals(PointerIcon.Default, nesw)
        assertNotEquals(PointerIcon.Default, help)

        assertEquals(vertical, resizePointerIcon(WindowResizeEdge.North))
        assertEquals(vertical, resizePointerIcon(WindowResizeEdge.South))
        assertEquals(horizontal, resizePointerIcon(WindowResizeEdge.East))
        assertEquals(horizontal, resizePointerIcon(WindowResizeEdge.West))
        assertEquals(nwse, resizePointerIcon(WindowResizeEdge.NorthWest))
        assertEquals(nwse, resizePointerIcon(WindowResizeEdge.SouthEast))
        assertEquals(nesw, resizePointerIcon(WindowResizeEdge.NorthEast))
        assertEquals(nesw, resizePointerIcon(WindowResizeEdge.SouthWest))
        assertEquals(PointerIcon.Default, resizePointerIcon(null))
    }
}
