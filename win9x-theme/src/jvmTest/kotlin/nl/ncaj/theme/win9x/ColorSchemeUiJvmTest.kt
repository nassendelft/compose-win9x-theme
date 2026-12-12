package nl.ncaj.theme.win9x

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.controls.HorizontalScrollBar
import nl.ncaj.theme.win9x.controls.ListBox
import nl.ncaj.theme.win9x.controls.Menu
import nl.ncaj.theme.win9x.controls.MenuBar
import nl.ncaj.theme.win9x.controls.MenuItemLabel
import nl.ncaj.theme.win9x.controls.Text
import nl.ncaj.theme.win9x.controls.TitleBar
import nl.ncaj.theme.win9x.controls.Window
import nl.ncaj.theme.win9x.controls.rememberListBoxState
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ColorSchemeUiJvmTest {

    private fun Color.approxEquals(other: Color, tolerance: Float = 0.04f): Boolean =
        abs(red - other.red) <= tolerance &&
            abs(green - other.green) <= tolerance &&
            abs(blue - other.blue) <= tolerance &&
            abs(alpha - other.alpha) <= tolerance

    private fun countPixelsOfColor(pixels: PixelMap, target: Color, tolerance: Float = 0.04f): Int {
        var count = 0
        for (y in 0 until pixels.height) {
            for (x in 0 until pixels.width) {
                if (pixels[x, y].approxEquals(target, tolerance)) {
                    count++
                }
            }
        }
        return count
    }

    @Test
    fun windows98TitleBarRendersHorizontalGradient() = runComposeUiTest {
        val win98 = Win9xColorSchemes.windows98()
        setContent {
            Win9xTheme(colorScheme = win98) {
                TitleBar(
                    isActive = true,
                    modifier = Modifier.width(200.dp).testTag("titleBar"),
                ) {}
            }
        }

        val pixels = onNodeWithTag("titleBar").captureToImage().toPixelMap()
        val midY = pixels.height / 2
        val leftPixel = pixels[1, midY]
        val midPixel = pixels[pixels.width / 2, midY]
        val rightPixel = pixels[pixels.width - 2, midY]

        assertTrue(
            leftPixel.approxEquals(win98.activeCaption),
            "Left edge should match activeCaption (${win98.activeCaption}), got $leftPixel",
        )
        assertTrue(
            rightPixel.approxEquals(win98.gradientActiveCaption),
            "Right edge should match gradientActiveCaption (${win98.gradientActiveCaption}), got $rightPixel",
        )
        assertTrue(
            !midPixel.approxEquals(win98.activeCaption) && !midPixel.approxEquals(win98.gradientActiveCaption),
            "Center pixel should be an intermediate gradient color, got $midPixel",
        )
    }

    @Test
    fun windowRendersActiveAndInactiveBorderTokens() = runComposeUiTest {
        val activeBorderColor = Color(0xFFFF00FF)
        val inactiveBorderColor = Color(0xFF00FF00)
        val scheme = ColorScheme(
            activeBorder = activeBorderColor,
            inactiveBorder = inactiveBorderColor,
        )
        var isActive by mutableStateOf(true)

        setContent {
            Win9xTheme(colorScheme = scheme) {
                Window(
                    title = "Border Test",
                    isActive = isActive,
                    modifier = Modifier.size(160.dp, 80.dp).testTag("window"),
                ) {
                    Box(Modifier.size(10.dp))
                }
            }
        }

        val activePixels = onNodeWithTag("window").captureToImage().toPixelMap()
        assertTrue(
            countPixelsOfColor(activePixels, activeBorderColor) >= 100,
            "Active window should draw activeBorder ring",
        )
        assertEquals(0, countPixelsOfColor(activePixels, inactiveBorderColor))

        runOnIdle { isActive = false }
        waitForIdle()

        val inactivePixels = onNodeWithTag("window").captureToImage().toPixelMap()
        assertTrue(
            countPixelsOfColor(inactivePixels, inactiveBorderColor) >= 100,
            "Inactive window should draw inactiveBorder ring",
        )
        assertEquals(0, countPixelsOfColor(inactivePixels, activeBorderColor))
    }

    @Test
    fun menuAndMenuBarUseMenuSurfaceAndMenuTextColors() = runComposeUiTest {
        val menuSurface = Color(0xFF224466)
        val menuForeground = Color(0xFFFFDD00)
        val scheme = ColorScheme(
            menu = menuSurface,
            menuText = menuForeground,
        )

        setContent {
            Win9xTheme(colorScheme = scheme) {
                MenuBar(modifier = Modifier.width(180.dp).testTag("menuBar")) {
                    menu(title = "File") {}
                }
            }
        }

        val barPixels = onNodeWithTag("menuBar").captureToImage().toPixelMap()
        assertTrue(
            countPixelsOfColor(barPixels, menuSurface) >= 200,
            "MenuBar should use colorScheme.menu background",
        )
        assertTrue(
            countPixelsOfColor(barPixels, menuForeground) >= 10,
            "MenuBar should render titles using colorScheme.menuText",
        )
    }

    @Test
    fun menuPopupUsesMenuSurfaceAndMenuTextColors() = runComposeUiTest {
        val menuSurface = Color(0xFF224466)
        val menuForeground = Color(0xFFFFDD00)
        val scheme = ColorScheme(
            menu = menuSurface,
            menuText = menuForeground,
        )

        setContent {
            Win9xTheme(colorScheme = scheme) {
                Menu(modifier = Modifier.testTag("menu")) { state ->
                    MenuItemLabel(
                        label = "Open",
                        selected = state.selectedItem == "open",
                        onClick = {},
                        modifier = Modifier.menuItem("open"),
                    )
                }
            }
        }

        val menuPixels = onNodeWithTag("menu").captureToImage().toPixelMap()
        assertTrue(
            countPixelsOfColor(menuPixels, menuSurface) >= 200,
            "Menu should use colorScheme.menu background",
        )
        assertTrue(
            countPixelsOfColor(menuPixels, menuForeground) >= 10,
            "Menu items should render text using colorScheme.menuText",
        )
    }

    @Test
    fun listBoxUsesWindowSurfaceAndWindowTextInHighContrastScheme() = runComposeUiTest {
        val hc1 = Win9xColorSchemes.highContrast1()
        val items = listOf("Alpha", "Beta")

        setContent {
            Win9xTheme(colorScheme = hc1) {
                val state = rememberListBoxState(itemCount = items.size, defaultIndex = -1)
                ListBox(
                    state = state,
                    itemLabel = { items[it] },
                    modifier = Modifier.size(140.dp, 60.dp).testTag("listBox"),
                ) { index ->
                    Text(
                        text = items[index],
                        selected = state.isSelected(index),
                        modifier = Modifier
                            .listBoxItem(label = items[index])
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
            }
        }

        val pixels = onNodeWithTag("listBox").captureToImage().toPixelMap()
        assertTrue(
            countPixelsOfColor(pixels, hc1.window) >= 500,
            "ListBox interior should use colorScheme.window",
        )
        assertTrue(
            countPixelsOfColor(pixels, hc1.windowText) >= 15,
            "ListBox items should render using colorScheme.windowText (yellow in High Contrast #1)",
        )
    }

    @Test
    fun scrollbarUsesSolidScrollbarTokenWhenDistinctFromFaceAndWindow() = runComposeUiTest {
        val customShaft = Color(0xFF33AA55)
        val scheme = ColorScheme(scrollbar = customShaft)
        setContent {
            Win9xTheme(colorScheme = scheme) {
                val scrollState = rememberScrollState()
                Column(modifier = Modifier.width(180.dp)) {
                    Box(modifier = Modifier.width(180.dp).height(10.dp).horizontalScroll(scrollState)) {
                        Box(modifier = Modifier.width(600.dp).height(10.dp))
                    }
                    HorizontalScrollBar(
                        scrollState = scrollState,
                        modifier = Modifier.width(180.dp).testTag("scrollbar"),
                    )
                }
            }
        }

        val pixels = onNodeWithTag("scrollbar").captureToImage().toPixelMap()
        assertTrue(
            countPixelsOfColor(pixels, customShaft) >= 200,
            "Scrollbar shaft should render solid colorScheme.scrollbar when customized",
        )
    }
}
