package nl.ncaj.theme.win9x.vector

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Standard 16x16 Windows 9x toolbar icons for use with [nl.ncaj.theme.win9x.controls.ToolbarButton]
 * and [nl.ncaj.theme.win9x.controls.ToolbarIcon].
 */
object Win9xToolbarIcons {
    private val IconSize = Size(16f, 16f)
    private val Navy = Color(0xFF000080)
    private val Yellow = Color(0xFFFFFF00)
    private val Olive = Color(0xFF808000)
    private val Teal = Color(0xFF008080)
    private val Maroon = Color(0xFF800000)
    private val Gray = Color(0xFF808080)
    private val White = Color(0xFFFFFFFF)
    private val Black = Color(0xFF000000)

    val New: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.New", size = IconSize) {
            // Document fill
            win9xPath(color = White) {
                moveTo(3f, 2f); lineTo(10f, 2f); lineTo(13f, 5f); lineTo(13f, 14f); lineTo(3f, 14f); close()
            }
            // Folded corner shading
            win9xPath(color = Gray) {
                moveTo(10f, 2f); lineTo(10f, 5f); lineTo(13f, 5f); close()
            }
            // Outline
            win9xPath(color = Black) {
                moveTo(2f, 1f); lineTo(10f, 1f); lineTo(14f, 5f); lineTo(14f, 15f); lineTo(2f, 15f); close()
                moveTo(3f, 2f); lineTo(3f, 14f); lineTo(13f, 14f); lineTo(13f, 6f); lineTo(9f, 6f); lineTo(9f, 2f); close()
                moveTo(10f, 2f); lineTo(10f, 5f); lineTo(13f, 5f); close()
            }
        }
    }

    val Open: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.Open", size = IconSize) {
            // Folder back
            win9xPath(color = Yellow) {
                moveTo(2f, 4f); lineTo(6f, 4f); lineTo(7f, 5f); lineTo(12f, 5f); lineTo(12f, 12f); lineTo(2f, 12f); close()
            }
            // Open front flap
            win9xPath(color = Olive) {
                moveTo(4f, 8f); lineTo(14f, 8f); lineTo(12f, 13f); lineTo(2f, 13f); close()
            }
            // Outline + arrow
            win9xPath(color = Black) {
                moveTo(1f, 3f); lineTo(6f, 3f); lineTo(8f, 5f); lineTo(13f, 5f); lineTo(13f, 7f)
                lineTo(15f, 7f); lineTo(13f, 14f); lineTo(1f, 14f); close()
                moveTo(2f, 4f); lineTo(2f, 12f); lineTo(4f, 7f); lineTo(12f, 7f); lineTo(12f, 6f)
                lineTo(7f, 6f); lineTo(6f, 4f); close()
                moveTo(4f, 8f); lineTo(2f, 13f); lineTo(12f, 13f); lineTo(14f, 8f); close()
            }
        }
    }

    val Save: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.Save", size = IconSize) {
            // Floppy body
            win9xPath(color = Navy) {
                moveTo(2f, 2f); lineTo(13f, 2f); lineTo(14f, 3f); lineTo(14f, 14f); lineTo(2f, 14f); close()
            }
            // Top label
            win9xPath(color = White) {
                moveTo(4f, 2f); lineTo(11f, 2f); lineTo(11f, 7f); lineTo(4f, 7f); close()
            }
            // Metal shutter
            win9xPath(color = Gray) {
                moveTo(4f, 10f); lineTo(12f, 10f); lineTo(12f, 14f); lineTo(4f, 14f); close()
            }
            // Shutter slot + outline
            win9xPath(color = Black) {
                moveTo(1f, 1f); lineTo(13f, 1f); lineTo(15f, 3f); lineTo(15f, 15f); lineTo(1f, 15f); close()
                moveTo(2f, 2f); lineTo(2f, 14f); lineTo(14f, 14f); lineTo(14f, 3f); lineTo(13f, 2f); close()
            }
            win9xPath(color = Black) {
                moveTo(5f, 11f); lineTo(7f, 11f); lineTo(7f, 14f); lineTo(5f, 14f); close()
            }
        }
    }

    val Print: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.Print", size = IconSize) {
            // Paper
            win9xPath(color = White) {
                moveTo(4f, 2f); lineTo(12f, 2f); lineTo(12f, 6f); lineTo(4f, 6f); close()
                moveTo(4f, 10f); lineTo(12f, 10f); lineTo(12f, 14f); lineTo(4f, 14f); close()
            }
            // Printer body
            win9xPath(color = Gray) {
                moveTo(2f, 6f); lineTo(14f, 6f); lineTo(14f, 11f); lineTo(2f, 11f); close()
            }
            // Outline & paper lines
            win9xPath(color = Black) {
                moveTo(3f, 1f); lineTo(13f, 1f); lineTo(13f, 5f); lineTo(15f, 5f); lineTo(15f, 12f)
                lineTo(13f, 12f); lineTo(13f, 15f); lineTo(3f, 15f); lineTo(3f, 12f); lineTo(1f, 12f)
                lineTo(1f, 5f); lineTo(3f, 5f); close()
                moveTo(4f, 2f); lineTo(4f, 5f); lineTo(12f, 5f); lineTo(12f, 2f); close()
                moveTo(2f, 6f); lineTo(2f, 11f); lineTo(3f, 11f); lineTo(3f, 9f); lineTo(13f, 9f)
                lineTo(13f, 11f); lineTo(14f, 11f); lineTo(14f, 6f); close()
                moveTo(4f, 10f); lineTo(4f, 14f); lineTo(12f, 14f); lineTo(12f, 10f); close()
            }
        }
    }

    val Cut: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.Cut", size = IconSize) {
            // Outer blade edges, pivot, and crossing shanks
            win9xPath(color = Black) {
                // Left blade outer edge
                moveTo(3f, 1f); lineTo(4f, 1f); lineTo(4f, 3f); lineTo(3f, 3f); close()
                moveTo(4f, 3f); lineTo(5f, 3f); lineTo(5f, 5f); lineTo(4f, 5f); close()
                moveTo(5f, 5f); lineTo(6f, 5f); lineTo(6f, 6f); lineTo(5f, 6f); close()
                // Right blade outer edge
                moveTo(12f, 1f); lineTo(13f, 1f); lineTo(13f, 3f); lineTo(12f, 3f); close()
                moveTo(11f, 3f); lineTo(12f, 3f); lineTo(12f, 5f); lineTo(11f, 5f); close()
                moveTo(10f, 5f); lineTo(11f, 5f); lineTo(11f, 6f); lineTo(10f, 6f); close()
                // Pivot and crossing shanks connecting into the handles
                moveTo(6f, 6f); lineTo(10f, 6f); lineTo(10f, 7f); lineTo(6f, 7f); close()
                moveTo(7f, 7f); lineTo(9f, 7f); lineTo(9f, 8f); lineTo(7f, 8f); close()
                moveTo(6f, 8f); lineTo(10f, 8f); lineTo(10f, 9f); lineTo(6f, 9f); close()
                moveTo(6f, 9f); lineTo(7f, 9f); lineTo(7f, 10f); lineTo(6f, 10f); close()
                moveTo(9f, 9f); lineTo(10f, 9f); lineTo(10f, 10f); lineTo(9f, 10f); close()
            }
            // Inner blade cutting edges
            win9xPath(color = Gray) {
                moveTo(4f, 2f); lineTo(5f, 2f); lineTo(5f, 3f); lineTo(4f, 3f); close()
                moveTo(5f, 3f); lineTo(6f, 3f); lineTo(6f, 5f); lineTo(5f, 5f); close()
                moveTo(6f, 5f); lineTo(7f, 5f); lineTo(7f, 6f); lineTo(6f, 6f); close()
                moveTo(11f, 2f); lineTo(12f, 2f); lineTo(12f, 3f); lineTo(11f, 3f); close()
                moveTo(10f, 3f); lineTo(11f, 3f); lineTo(11f, 5f); lineTo(10f, 5f); close()
                moveTo(9f, 5f); lineTo(10f, 5f); lineTo(10f, 6f); lineTo(9f, 6f); close()
            }
            // Rounded finger-loop handles
            win9xPath(color = Navy) {
                // Left loop
                moveTo(3f, 9f); lineTo(6f, 9f); lineTo(6f, 10f); lineTo(3f, 10f); close()
                moveTo(2f, 10f); lineTo(3f, 10f); lineTo(3f, 14f); lineTo(2f, 14f); close()
                moveTo(6f, 10f); lineTo(7f, 10f); lineTo(7f, 14f); lineTo(6f, 14f); close()
                moveTo(3f, 14f); lineTo(6f, 14f); lineTo(6f, 15f); lineTo(3f, 15f); close()
                // Right loop
                moveTo(10f, 9f); lineTo(13f, 9f); lineTo(13f, 10f); lineTo(10f, 10f); close()
                moveTo(9f, 10f); lineTo(10f, 10f); lineTo(10f, 14f); lineTo(9f, 14f); close()
                moveTo(13f, 10f); lineTo(14f, 10f); lineTo(14f, 14f); lineTo(13f, 14f); close()
                moveTo(10f, 14f); lineTo(13f, 14f); lineTo(13f, 15f); lineTo(10f, 15f); close()
            }
        }
    }

    val Copy: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.Copy", size = IconSize) {
            // Back page
            win9xPath(color = White) {
                moveTo(2f, 2f); lineTo(9f, 2f); lineTo(9f, 11f); lineTo(2f, 11f); close()
            }
            win9xPath(color = Black) {
                moveTo(1f, 1f); lineTo(10f, 1f); lineTo(10f, 12f); lineTo(1f, 12f); close()
                moveTo(2f, 2f); lineTo(2f, 11f); lineTo(9f, 11f); lineTo(9f, 2f); close()
            }
            // Front page
            win9xPath(color = White) {
                moveTo(6f, 5f); lineTo(14f, 5f); lineTo(14f, 14f); lineTo(6f, 14f); close()
            }
            win9xPath(color = Navy) {
                moveTo(5f, 4f); lineTo(15f, 4f); lineTo(15f, 15f); lineTo(5f, 15f); close()
                moveTo(6f, 5f); lineTo(6f, 14f); lineTo(14f, 14f); lineTo(14f, 5f); close()
            }
            // Text lines
            win9xPath(color = Gray) {
                moveTo(7f, 7f); lineTo(13f, 7f); lineTo(13f, 8f); lineTo(7f, 8f); close()
                moveTo(7f, 9f); lineTo(13f, 9f); lineTo(13f, 10f); lineTo(7f, 10f); close()
                moveTo(7f, 11f); lineTo(11f, 11f); lineTo(11f, 12f); lineTo(7f, 12f); close()
            }
        }
    }

    val Paste: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.Paste", size = IconSize) {
            // Clipboard board
            win9xPath(color = Olive) {
                moveTo(2f, 3f); lineTo(11f, 3f); lineTo(11f, 13f); lineTo(2f, 13f); close()
            }
            win9xPath(color = Black) {
                moveTo(1f, 2f); lineTo(12f, 2f); lineTo(12f, 14f); lineTo(1f, 14f); close()
                moveTo(2f, 3f); lineTo(2f, 13f); lineTo(11f, 13f); lineTo(11f, 3f); close()
            }
            // Clip
            win9xPath(color = Gray) {
                moveTo(4f, 1f); lineTo(9f, 1f); lineTo(9f, 4f); lineTo(4f, 4f); close()
            }
            // Pasted sheet
            win9xPath(color = White) {
                moveTo(7f, 6f); lineTo(14f, 6f); lineTo(14f, 14f); lineTo(7f, 14f); close()
            }
            win9xPath(color = Navy) {
                moveTo(6f, 5f); lineTo(15f, 5f); lineTo(15f, 15f); lineTo(6f, 15f); close()
                moveTo(7f, 6f); lineTo(7f, 14f); lineTo(14f, 14f); lineTo(14f, 6f); close()
            }
        }
    }

    val Undo: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.Undo", size = IconSize) {
            win9xPath(color = Navy) {
                moveTo(3f, 6f); lineTo(8f, 2f); lineTo(8f, 5f); lineTo(11f, 5f)
                lineTo(13f, 7f); lineTo(13f, 11f); lineTo(11f, 13f); lineTo(8f, 13f)
                lineTo(8f, 11f); lineTo(10f, 11f); lineTo(11f, 10f); lineTo(11f, 8f)
                lineTo(10f, 7f); lineTo(8f, 7f); lineTo(8f, 10f); close()
            }
        }
    }

    val Redo: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.Redo", size = IconSize) {
            win9xPath(color = Navy) {
                moveTo(13f, 6f); lineTo(8f, 2f); lineTo(8f, 5f); lineTo(5f, 5f)
                lineTo(3f, 7f); lineTo(3f, 11f); lineTo(5f, 13f); lineTo(8f, 13f)
                lineTo(8f, 11f); lineTo(6f, 11f); lineTo(5f, 10f); lineTo(5f, 8f)
                lineTo(6f, 7f); lineTo(8f, 7f); lineTo(8f, 10f); close()
            }
        }
    }

    val Delete: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.Delete", size = IconSize) {
            win9xPath(color = Maroon) {
                moveTo(3f, 2f); lineTo(5f, 2f); lineTo(8f, 6f); lineTo(11f, 2f); lineTo(13f, 2f)
                lineTo(13f, 4f); lineTo(10f, 8f); lineTo(13f, 12f); lineTo(13f, 14f); lineTo(11f, 14f)
                lineTo(8f, 10f); lineTo(5f, 14f); lineTo(3f, 14f); lineTo(3f, 12f); lineTo(6f, 8f)
                lineTo(3f, 4f); close()
            }
        }
    }

    val Find: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.Find", size = IconSize) {
            // Lens interior
            win9xPath(color = White) {
                moveTo(4f, 3f); lineTo(9f, 3f); lineTo(10f, 4f); lineTo(10f, 9f)
                lineTo(9f, 10f); lineTo(4f, 10f); lineTo(3f, 9f); lineTo(3f, 4f); close()
            }
            // Lens ring + handle
            win9xPath(color = Black) {
                moveTo(4f, 2f); lineTo(9f, 2f); lineTo(11f, 4f); lineTo(11f, 9f)
                lineTo(15f, 13f); lineTo(13f, 15f); lineTo(9f, 11f); lineTo(4f, 11f)
                lineTo(2f, 9f); lineTo(2f, 4f); close()
                moveTo(4f, 3f); lineTo(3f, 4f); lineTo(3f, 9f); lineTo(4f, 10f)
                lineTo(9f, 10f); lineTo(10f, 9f); lineTo(10f, 4f); lineTo(9f, 3f); close()
            }
        }
    }

    val Help: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.Help", size = IconSize) {
            win9xPath(color = Navy) {
                moveTo(5f, 2f); lineTo(11f, 2f); lineTo(13f, 4f); lineTo(13f, 7f)
                lineTo(11f, 9f); lineTo(9f, 9f); lineTo(9f, 11f); lineTo(7f, 11f)
                lineTo(7f, 8f); lineTo(9f, 8f); lineTo(11f, 6f); lineTo(11f, 4f)
                lineTo(10f, 4f); lineTo(6f, 4f); lineTo(5f, 5f); lineTo(5f, 6f)
                lineTo(3f, 6f); lineTo(3f, 4f); close()
                moveTo(7f, 12f); lineTo(9f, 12f); lineTo(9f, 14f); lineTo(7f, 14f); close()
            }
        }
    }

    val Bold: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.Bold", size = IconSize) {
            win9xPath(color = Black) {
                moveTo(4f, 2f); lineTo(10f, 2f); lineTo(12f, 4f); lineTo(12f, 6f)
                lineTo(10f, 8f); lineTo(12f, 9f); lineTo(12f, 12f); lineTo(10f, 14f)
                lineTo(4f, 14f); close()
                moveTo(7f, 4f); lineTo(7f, 7f); lineTo(9f, 7f); lineTo(10f, 6f)
                lineTo(10f, 5f); lineTo(9f, 4f); close()
                moveTo(7f, 9f); lineTo(7f, 12f); lineTo(9f, 12f); lineTo(10f, 11f)
                lineTo(10f, 10f); lineTo(9f, 9f); close()
            }
        }
    }

    val Italic: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.Italic", size = IconSize) {
            win9xPath(color = Black) {
                moveTo(7f, 2f); lineTo(12f, 2f); lineTo(12f, 4f); lineTo(10f, 4f)
                lineTo(8f, 12f); lineTo(10f, 12f); lineTo(10f, 14f); lineTo(4f, 14f)
                lineTo(4f, 12f); lineTo(6f, 12f); lineTo(8f, 4f); lineTo(7f, 4f); close()
            }
        }
    }

    val Underline: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.Underline", size = IconSize) {
            win9xPath(color = Black) {
                moveTo(4f, 2f); lineTo(6f, 2f); lineTo(6f, 9f); lineTo(7f, 10f)
                lineTo(9f, 10f); lineTo(10f, 9f); lineTo(10f, 2f); lineTo(12f, 2f)
                lineTo(12f, 10f); lineTo(10f, 12f); lineTo(6f, 12f); lineTo(4f, 10f); close()
                moveTo(3f, 13f); lineTo(13f, 13f); lineTo(13f, 15f); lineTo(3f, 15f); close()
            }
        }
    }

    val AlignLeft: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.AlignLeft", size = IconSize) {
            win9xPath(color = Black) {
                moveTo(2f, 3f); lineTo(14f, 3f); lineTo(14f, 4f); lineTo(2f, 4f); close()
                moveTo(2f, 6f); lineTo(10f, 6f); lineTo(10f, 7f); lineTo(2f, 7f); close()
                moveTo(2f, 9f); lineTo(13f, 9f); lineTo(13f, 10f); lineTo(2f, 10f); close()
                moveTo(2f, 12f); lineTo(9f, 12f); lineTo(9f, 13f); lineTo(2f, 13f); close()
            }
        }
    }

    val AlignCenter: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.AlignCenter", size = IconSize) {
            win9xPath(color = Black) {
                moveTo(2f, 3f); lineTo(14f, 3f); lineTo(14f, 4f); lineTo(2f, 4f); close()
                moveTo(4f, 6f); lineTo(12f, 6f); lineTo(12f, 7f); lineTo(4f, 7f); close()
                moveTo(3f, 9f); lineTo(13f, 9f); lineTo(13f, 10f); lineTo(3f, 10f); close()
                moveTo(5f, 12f); lineTo(11f, 12f); lineTo(11f, 13f); lineTo(5f, 13f); close()
            }
        }
    }

    val AlignRight: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.AlignRight", size = IconSize) {
            win9xPath(color = Black) {
                moveTo(2f, 3f); lineTo(14f, 3f); lineTo(14f, 4f); lineTo(2f, 4f); close()
                moveTo(6f, 6f); lineTo(14f, 6f); lineTo(14f, 7f); lineTo(6f, 7f); close()
                moveTo(3f, 9f); lineTo(14f, 9f); lineTo(14f, 10f); lineTo(3f, 10f); close()
                moveTo(7f, 12f); lineTo(14f, 12f); lineTo(14f, 13f); lineTo(7f, 13f); close()
            }
        }
    }

    val LargeIcons: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.LargeIcons", size = IconSize) {
            win9xPath(color = Teal) {
                moveTo(2f, 2f); lineTo(7f, 2f); lineTo(7f, 7f); lineTo(2f, 7f); close()
                moveTo(9f, 2f); lineTo(14f, 2f); lineTo(14f, 7f); lineTo(9f, 7f); close()
            }
            win9xPath(color = Black) {
                moveTo(2f, 9f); lineTo(7f, 9f); lineTo(7f, 10f); lineTo(2f, 10f); close()
                moveTo(9f, 9f); lineTo(14f, 9f); lineTo(14f, 10f); lineTo(9f, 10f); close()
                moveTo(2f, 12f); lineTo(7f, 12f); lineTo(7f, 14f); lineTo(2f, 14f); close()
                moveTo(9f, 12f); lineTo(14f, 12f); lineTo(14f, 14f); lineTo(9f, 14f); close()
            }
        }
    }

    val SmallIcons: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.SmallIcons", size = IconSize) {
            win9xPath(color = Teal) {
                moveTo(2f, 3f); lineTo(4f, 3f); lineTo(4f, 5f); lineTo(2f, 5f); close()
                moveTo(9f, 3f); lineTo(11f, 3f); lineTo(11f, 5f); lineTo(9f, 5f); close()
                moveTo(2f, 9f); lineTo(4f, 9f); lineTo(4f, 11f); lineTo(2f, 11f); close()
                moveTo(9f, 9f); lineTo(11f, 9f); lineTo(11f, 11f); lineTo(9f, 11f); close()
            }
            win9xPath(color = Black) {
                moveTo(5f, 4f); lineTo(8f, 4f); lineTo(8f, 5f); lineTo(5f, 5f); close()
                moveTo(12f, 4f); lineTo(15f, 4f); lineTo(15f, 5f); lineTo(12f, 5f); close()
                moveTo(5f, 10f); lineTo(8f, 10f); lineTo(8f, 11f); lineTo(5f, 11f); close()
                moveTo(12f, 10f); lineTo(15f, 10f); lineTo(15f, 11f); lineTo(12f, 11f); close()
            }
        }
    }

    val List: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.List", size = IconSize) {
            win9xPath(color = Teal) {
                moveTo(2f, 3f); lineTo(4f, 3f); lineTo(4f, 5f); lineTo(2f, 5f); close()
                moveTo(2f, 7f); lineTo(4f, 7f); lineTo(4f, 9f); lineTo(2f, 9f); close()
                moveTo(2f, 11f); lineTo(4f, 11f); lineTo(4f, 13f); lineTo(2f, 13f); close()
            }
            win9xPath(color = Black) {
                moveTo(5f, 4f); lineTo(10f, 4f); lineTo(10f, 5f); lineTo(5f, 5f); close()
                moveTo(5f, 8f); lineTo(10f, 8f); lineTo(10f, 9f); lineTo(5f, 9f); close()
                moveTo(5f, 12f); lineTo(10f, 12f); lineTo(10f, 13f); lineTo(5f, 13f); close()
            }
        }
    }

    val Details: ImageVector by lazy {
        win9xIcon(name = "Win9xToolbar.Details", size = IconSize) {
            win9xPath(color = Navy) {
                moveTo(2f, 2f); lineTo(14f, 2f); lineTo(14f, 4f); lineTo(2f, 4f); close()
            }
            win9xPath(color = Black) {
                moveTo(2f, 6f); lineTo(6f, 6f); lineTo(6f, 7f); lineTo(2f, 7f); close()
                moveTo(8f, 6f); lineTo(14f, 6f); lineTo(14f, 7f); lineTo(8f, 7f); close()
                moveTo(2f, 9f); lineTo(6f, 9f); lineTo(6f, 10f); lineTo(2f, 10f); close()
                moveTo(8f, 9f); lineTo(14f, 9f); lineTo(14f, 10f); lineTo(8f, 10f); close()
                moveTo(2f, 12f); lineTo(6f, 12f); lineTo(6f, 13f); lineTo(2f, 13f); close()
                moveTo(8f, 12f); lineTo(14f, 12f); lineTo(14f, 13f); lineTo(8f, 13f); close()
            }
        }
    }
}
