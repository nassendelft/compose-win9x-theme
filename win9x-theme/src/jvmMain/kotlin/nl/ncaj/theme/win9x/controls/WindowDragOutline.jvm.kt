package nl.ncaj.theme.win9x.controls

import java.awt.AlphaComposite
import java.awt.Color
import java.awt.Dialog
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.Rectangle
import java.awt.TexturePaint
import java.awt.Window as AwtWindow
import java.awt.image.BufferedImage
import javax.swing.JComponent
import javax.swing.JWindow
import kotlin.math.roundToInt

/**
 * Displays a lightweight, transparent, shadowless Windows 9x checkered drag/resize outline
 * rectangle without spinning up a full Skia/Compose window.
 *
 * Uses 4px (`SM_CXSIZEFRAME`) for resizable (`WS_THICKFRAME`) windows and 1px (`SM_CXBORDER`)
 * for non-resizable windows and dialogs.
 */
internal class DragOutlineController {
    private var owner: AwtWindow? = null
    private var outlineWindow: DragOutlineOverlayWindow? = null
    private var currentResizable: Boolean = true

    var currentBounds: WindowBounds? = null
        private set

    fun attachOwner(window: AwtWindow?) {
        if (owner === window) return
        outlineWindow?.dispose()
        outlineWindow = null
        owner = window
        currentBounds?.let { show(it, resizable = currentResizable) }
    }

    fun show(bounds: WindowBounds, resizable: Boolean = true) {
        currentBounds = bounds
        currentResizable = resizable
        val window = outlineWindow ?: DragOutlineOverlayWindow(owner).also { outlineWindow = it }
        window.showBounds(bounds, resizable = resizable)
    }

    fun hide() {
        currentBounds = null
        outlineWindow?.hideOverlay()
    }

    fun dispose() {
        currentBounds = null
        outlineWindow?.dispose()
        outlineWindow = null
        owner = null
    }
}

private class DragOutlineOverlayWindow(
    owner: AwtWindow?,
) : JWindow(owner) {
    private val canvas = DragOutlineCanvas()

    init {
        type = Type.POPUP
        isFocusable = false
        focusableWindowState = false
        isAlwaysOnTop = true
        modalExclusionType = Dialog.ModalExclusionType.APPLICATION_EXCLUDE
        rootPane.putClientProperty("Window.shadow", java.lang.Boolean.FALSE)
        rootPane.putClientProperty("apple.awt.draggableWindowBackground", java.lang.Boolean.FALSE)
        rootPane.isOpaque = false
        rootPane.background = TRANSPARENT_COLOR
        (layeredPane as? JComponent)?.isOpaque = false
        contentPane = canvas
        runCatching {
            background = TRANSPARENT_COLOR
        }
    }

    fun showBounds(bounds: WindowBounds, resizable: Boolean) {
        val x = bounds.x.value.roundToInt()
        val y = bounds.y.value.roundToInt()
        val width = bounds.width.value.roundToInt().coerceAtLeast(1)
        val height = bounds.height.value.roundToInt().coerceAtLeast(1)
        val targetThickness = if (resizable) THICK_OUTLINE_PX else THIN_OUTLINE_PX
        val wasVisible = isVisible
        val sizeChanged = this.width != width || this.height != height
        val thicknessChanged = canvas.outlineThicknessPx != targetThickness
        canvas.outlineThicknessPx = targetThickness
        setBounds(x, y, width, height)
        if (!wasVisible) {
            isVisible = true
        }
        if (!wasVisible || sizeChanged || thicknessChanged) {
            canvas.revalidate()
            canvas.repaint()
        }
    }

    fun hideOverlay() {
        if (isVisible) {
            isVisible = false
        }
    }
}

private class DragOutlineCanvas : JComponent() {
    var outlineThicknessPx: Int = THICK_OUTLINE_PX

    init {
        isOpaque = false
        background = TRANSPARENT_COLOR
    }

    override fun paintComponent(g: Graphics) {
        val g2 = g.create() as Graphics2D
        try {
            g2.composite = AlphaComposite.Clear
            g2.fillRect(0, 0, width, height)
            g2.composite = AlphaComposite.SrcOver

            val thickness = outlineThicknessPx
                .coerceAtMost(minOf(width, height) / 2)
                .coerceAtLeast(1)
            g2.paint = CHECKER_PAINT
            // Top edge
            g2.fillRect(0, 0, width, thickness)
            // Bottom edge
            if (height > thickness) {
                g2.fillRect(0, height - thickness, width, thickness)
            }
            // Left and right edges
            val innerHeight = height - (thickness * 2)
            if (innerHeight > 0) {
                g2.fillRect(0, thickness, thickness, innerHeight)
                if (width > thickness) {
                    g2.fillRect(width - thickness, thickness, thickness, innerHeight)
                }
            }
        } finally {
            g2.dispose()
        }
    }
}

private const val THICK_OUTLINE_PX = 4
private const val THIN_OUTLINE_PX = 1
private val TRANSPARENT_COLOR = Color(0, 0, 0, 0)

private val CHECKER_PAINT: TexturePaint by lazy {
    val image = BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB)
    image.setRGB(0, 0, 0xFF000000.toInt())
    image.setRGB(1, 0, 0xFFFFFFFF.toInt())
    image.setRGB(0, 1, 0xFFFFFFFF.toInt())
    image.setRGB(1, 1, 0xFF000000.toInt())
    TexturePaint(image, Rectangle(0, 0, 2, 2))
}
