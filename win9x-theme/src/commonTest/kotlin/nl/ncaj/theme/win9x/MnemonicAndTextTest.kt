package nl.ncaj.theme.win9x

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import nl.ncaj.theme.win9x.controls.resolveTextStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MnemonicAndTextTest {

    @Test
    fun formatMnemonicTextUnderlinesFirstCaseInsensitiveMatch() {
        val plain = formatMnemonicText("Save As", null)
        assertEquals("Save As", plain.text)
        assertTrue(plain.spanStyles.isEmpty())

        val underlined = formatMnemonicText("Save As", 'a')
        assertEquals("Save As", underlined.text)
        assertEquals(1, underlined.spanStyles.size)
        val span = underlined.spanStyles.single()
        assertEquals(1, span.start)
        assertEquals(2, span.end)
        assertEquals(TextDecoration.Underline, span.item.textDecoration)

        val missing = formatMnemonicText("Save As", 'x')
        assertEquals("Save As", missing.text)
        assertTrue(missing.spanStyles.isEmpty())
    }

    @Test
    fun keyToMnemonicCharMapsAlphanumericKeys() {
        assertEquals('A', keyToMnemonicChar(Key.A))
        assertEquals('Z', keyToMnemonicChar(Key.Z))
        assertEquals('0', keyToMnemonicChar(Key.Zero))
        assertEquals('9', keyToMnemonicChar(Key.Nine))
        assertNull(keyToMnemonicChar(Key.Enter))
        assertNull(keyToMnemonicChar(Key.Escape))
    }

    @Test
    fun mnemonicRegistryDispatchesEnabledEntriesAndUnregistersCleanly() {
        val registry = MnemonicRegistry()
        val tokenA = Any()
        val tokenB = Any()
        var aCount = 0
        var bCount = 0

        registry.register(tokenA, 'f', enabled = true) { aCount++ }
        registry.register(tokenB, 'e', enabled = false) { bCount++ }

        assertTrue(registry.dispatch('F'))
        assertEquals(1, aCount)

        assertFalse(registry.dispatch('E'))
        assertEquals(0, bCount)

        registry.unregister(tokenA)
        assertFalse(registry.dispatch('f'))
        assertEquals(1, aCount)
    }

    @Test
    fun resolveTextStyleSuppressesHighlightShadowForDisabledSelectedText() {
        val typography = Typography(
            default = TextStyle(color = Color.Black),
            disabled = TextStyle(
                color = Color.Gray,
                shadow = Shadow(color = Color.White, offset = Offset(1f, 1f)),
            ),
            caption = TextStyle(color = Color.White),
            focused = TextStyle(color = Color.White),
        )

        assertEquals(typography.default, resolveTextStyle(typography, enabled = true, selected = false))
        assertEquals(typography.focused, resolveTextStyle(typography, enabled = true, selected = true))

        val disabledUnselected = resolveTextStyle(typography, enabled = false, selected = false)
        assertNotNull(disabledUnselected.shadow)

        val disabledSelected = resolveTextStyle(typography, enabled = false, selected = true)
        assertEquals(Color.Gray, disabledSelected.color)
        assertNull(disabledSelected.shadow)
    }
}
