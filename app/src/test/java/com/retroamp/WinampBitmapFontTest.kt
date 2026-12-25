package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WinampBitmapFontTest {
    @Test
    fun mapsLatinLettersAndDigitsToTheirOriginalAtlasCells() {
        assertEquals(SpriteRect(0, 0, 5, 6), WinampBitmapFont.glyph('a'))
        assertEquals(SpriteRect(125, 0, 5, 6), WinampBitmapFont.glyph('z'))
        assertEquals(SpriteRect(0, 6, 5, 6), WinampBitmapFont.glyph('0'))
        assertEquals(SpriteRect(45, 6, 5, 6), WinampBitmapFont.glyph('9'))
    }

    @Test
    fun mapsPunctuationAndExtendedCharacters() {
        assertEquals(SpriteRect(55, 6, 5, 6), WinampBitmapFont.glyph('.'))
        assertEquals(SpriteRect(100, 6, 5, 6), WinampBitmapFont.glyph('\\'))
        assertEquals(SpriteRect(0, 12, 5, 6), WinampBitmapFont.glyph('Å'))
        assertNull(WinampBitmapFont.glyph('Ж'))
    }

    @Test
    fun mapsUppercaseToTheSameBitmapGlyphAndKeepsFivePixelSpacing() {
        assertEquals(WinampBitmapFont.glyph('r'), WinampBitmapFont.glyph('R'))
        assertEquals(25, WinampBitmapFont.textWidth("RETRO"))
    }
}
