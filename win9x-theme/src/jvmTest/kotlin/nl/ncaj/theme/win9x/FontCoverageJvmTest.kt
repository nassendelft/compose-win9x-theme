package nl.ncaj.theme.win9x

import java.awt.Font
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class FontCoverageJvmTest {

    private val fontFiles = listOf(
        "ms_sans_serif_regular.ttf",
        "ms_sans_serif_bold.ttf",
    )

    private val requiredExtraChars = listOf(
        '\u00A0', // non-breaking space
        '«',
        '»',
        '×',
        '–',
        '—',
        '‘',
        '’',
        '“',
        '”',
        '•',
        '…',
    )

    @Test
    fun bundledMsSansSerifFontsCoverAllPrintableAsciiAndCommonPunctuation() {
        val fontDir = File("src/commonMain/composeResources/font")
        for (fileName in fontFiles) {
            val file = File(fontDir, fileName)
            assertTrue(file.exists(), "Expected bundled font at ${file.absolutePath}")
            val font = Font.createFont(Font.TRUETYPE_FONT, file)

            val missingAscii = (32..126)
                .map { it.toChar() }
                .filterNot { font.canDisplay(it) }
            assertTrue(
                missingAscii.isEmpty(),
                "$fileName is missing printable ASCII glyphs: $missingAscii",
            )

            val missingExtra = requiredExtraChars.filterNot { font.canDisplay(it) }
            assertTrue(
                missingExtra.isEmpty(),
                "$fileName is missing punctuation glyphs: $missingExtra",
            )
        }
    }
}
