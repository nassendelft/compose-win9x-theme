package nl.ncaj.theme.win9x.vector

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Standard 32x32 Windows 9x message box icons for [nl.ncaj.theme.win9x.controls.MessageBox].
 */
object Win9xMessageBoxIcons {
    private val IconSize = Size(32f, 32f)
    private val Black = Color(0xFF000000)
    private val White = Color(0xFFFFFFFF)
    private val Shadow = Color(0xFF808080)
    private val Blue = Color(0xFF0000FF)
    private val Yellow = Color(0xFFFFFF00)
    private val Red = Color(0xFFFF0000)

    /**
     * Information message icon: white speech bubble with a blue `i` glyph.
     */
    val Information: ImageVector by lazy {
        win9xIcon(name = "Win9xMessageBox.Information", size = IconSize) {
            // Drop shadow
            win9xPath(color = Shadow) {
                moveTo(12f, 4f); lineTo(22f, 4f); lineTo(27f, 7f); lineTo(30f, 12f)
                lineTo(30f, 19f); lineTo(27f, 24f); lineTo(22f, 27f); lineTo(14f, 27f)
                lineTo(9f, 31f); lineTo(10f, 26f); lineTo(6f, 23f); lineTo(4f, 19f)
                lineTo(4f, 12f); lineTo(7f, 7f); close()
            }
            // Black outline
            win9xPath(color = Black) {
                moveTo(10f, 2f); lineTo(20f, 2f); lineTo(25f, 5f); lineTo(28f, 10f)
                lineTo(28f, 17f); lineTo(25f, 22f); lineTo(20f, 25f); lineTo(12f, 25f)
                lineTo(6f, 30f); lineTo(8f, 24f); lineTo(4f, 21f); lineTo(2f, 17f)
                lineTo(2f, 10f); lineTo(5f, 5f); close()
            }
            // White interior
            win9xPath(color = White) {
                moveTo(11f, 4f); lineTo(19f, 4f); lineTo(24f, 7f); lineTo(26f, 11f)
                lineTo(26f, 16f); lineTo(24f, 20f); lineTo(19f, 23f); lineTo(11f, 23f)
                lineTo(9f, 26f); lineTo(10f, 22f); lineTo(6f, 20f); lineTo(4f, 16f)
                lineTo(4f, 11f); lineTo(6f, 7f); close()
            }
            // Serif 'i' glyph
            win9xPath(color = Blue) {
                // Dot
                moveTo(13f, 7f); lineTo(17f, 7f); lineTo(17f, 10f); lineTo(13f, 10f); close()
                // Stem + top-left serif + bottom serifs
                moveTo(12f, 12f); lineTo(17f, 12f); lineTo(17f, 19f); lineTo(19f, 19f)
                lineTo(19f, 21f); lineTo(11f, 21f); lineTo(11f, 19f); lineTo(13f, 19f)
                lineTo(13f, 14f); lineTo(12f, 14f); close()
            }
        }
    }

    /**
     * Warning message icon: yellow triangle with a bold black exclamation mark.
     */
    val Warning: ImageVector by lazy {
        win9xIcon(name = "Win9xMessageBox.Warning", size = IconSize) {
            // Drop shadow
            win9xPath(color = Shadow) {
                moveTo(17f, 4f); lineTo(19f, 4f); lineTo(31f, 28f); lineTo(30f, 30f)
                lineTo(6f, 30f); lineTo(5f, 28f); close()
            }
            // Black outline
            win9xPath(color = Black) {
                moveTo(15f, 2f); lineTo(17f, 2f); lineTo(29f, 26f); lineTo(28f, 28f)
                lineTo(4f, 28f); lineTo(3f, 26f); close()
            }
            // Yellow interior
            win9xPath(color = Yellow) {
                moveTo(16f, 5f); lineTo(26f, 26f); lineTo(6f, 26f); close()
            }
            // Exclamation mark
            win9xPath(color = Black) {
                moveTo(14f, 11f); lineTo(18f, 11f); lineTo(17f, 20f); lineTo(15f, 20f); close()
                moveTo(14f, 22f); lineTo(18f, 22f); lineTo(18f, 25f); lineTo(14f, 25f); close()
            }
        }
    }

    /**
     * Critical error message icon: red circle with a bold white `X`.
     */
    val Critical: ImageVector by lazy {
        win9xIcon(name = "Win9xMessageBox.Critical", size = IconSize) {
            // Drop shadow
            win9xPath(color = Shadow) {
                moveTo(13f, 4f); lineTo(21f, 4f); lineTo(27f, 8f); lineTo(30f, 14f)
                lineTo(30f, 21f); lineTo(27f, 27f); lineTo(21f, 30f); lineTo(13f, 30f)
                lineTo(7f, 27f); lineTo(4f, 21f); lineTo(4f, 14f); lineTo(7f, 8f); close()
            }
            // Black outline
            win9xPath(color = Black) {
                moveTo(11f, 2f); lineTo(19f, 2f); lineTo(25f, 6f); lineTo(28f, 12f)
                lineTo(28f, 19f); lineTo(25f, 25f); lineTo(19f, 28f); lineTo(11f, 28f)
                lineTo(5f, 25f); lineTo(2f, 19f); lineTo(2f, 12f); lineTo(5f, 6f); close()
            }
            // Red circle fill
            win9xPath(color = Red) {
                moveTo(12f, 4f); lineTo(18f, 4f); lineTo(23f, 7f); lineTo(26f, 12f)
                lineTo(26f, 18f); lineTo(23f, 23f); lineTo(18f, 26f); lineTo(12f, 26f)
                lineTo(7f, 23f); lineTo(4f, 18f); lineTo(4f, 12f); lineTo(7f, 7f); close()
            }
            // Bold white X
            win9xPath(color = White) {
                moveTo(9f, 9f); lineTo(12f, 9f); lineTo(15f, 12f); lineTo(18f, 9f)
                lineTo(21f, 9f); lineTo(21f, 12f); lineTo(18f, 15f); lineTo(21f, 18f)
                lineTo(21f, 21f); lineTo(18f, 21f); lineTo(15f, 18f); lineTo(12f, 21f)
                lineTo(9f, 21f); lineTo(9f, 18f); lineTo(12f, 15f); lineTo(9f, 12f); close()
            }
        }
    }
}
