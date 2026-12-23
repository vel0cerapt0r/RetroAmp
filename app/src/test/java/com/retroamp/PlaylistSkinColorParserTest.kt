package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistSkinColorParserTest {
    @Test
    fun parsesClassicWinampPlaylistPaletteAndFont() {
        val parsed = PlaylistSkinColorParser.parse(
            """
                [Text]
                Normal=#00FF00
                Current=#FFFFFF
                NormalBG=#000000
                SelectedBG=#0000C6
                Font=Arial
            """.trimIndent()
        )
        assertEquals(0xFF00FF00.toInt(), parsed.normalText)
        assertEquals(0xFFFFFFFF.toInt(), parsed.currentText)
        assertEquals(0xFF000000.toInt(), parsed.normalBackground)
        assertEquals(0xFF0000C6.toInt(), parsed.selectedBackground)
        assertEquals("Arial", parsed.fontName)
    }

    @Test
    fun handlesPartialAndCaseInsensitivePaletteFiles() {
        val parsed = PlaylistSkinColorParser.parse(
            "[text]\nnormal=#112233\nselectedbg=0x445566\nfont=Tahoma".toByteArray()
        )
        assertEquals(0xFF112233.toInt(), parsed.normalText)
        assertEquals(0xFF445566.toInt(), parsed.selectedBackground)
        assertEquals(0xFFFFFFFF.toInt(), parsed.currentText)
        assertEquals("Tahoma", parsed.fontName)
    }

    @Test
    fun invalidColorsFallBackToOriginalWinampDefaults() {
        val parsed = PlaylistSkinColorParser.parse("[Text]\nNormal=#XYZ123\nCurrent=#fff".toByteArray())
        assertEquals(PlaylistSkinColors(), parsed)
    }
}
