package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SkinVisualColorsTest {
    @Test
    fun providesTheClassicTwentyFourColorFallbackPalette() {
        assertEquals(24, SkinVisualColors.defaults.size)
        assertEquals(0xFF000000.toInt(), SkinVisualColors.defaults[0])
        assertEquals(0xFFEF3110.toInt(), SkinVisualColors.defaults[2])
        assertEquals(0xFFFFFFFF.toInt(), SkinVisualColors.defaults[18])
    }

    @Test
    fun parsesRgbTriplesAndIgnoresInlineCommentsAndBlankLines() {
        val lines = SkinVisualColors.defaults.joinToString("\n") { color ->
            val red = (color shr 16) and 0xFF
            val green = (color shr 8) and 0xFF
            val blue = color and 0xFF
            "$red,$green,$blue, // skin color"
        }
        val parsed = SkinVisualColors.parse(("; header\n\n" + lines).toByteArray())
        assertEquals(SkinVisualColors.defaults, parsed)
    }

    @Test
    fun clampsRgbComponentsAndRejectsIncompletePalettes() {
        val rows = List(24) { if (it == 0) "300,-1,128" else "0,0,0" }
        val parsed = SkinVisualColors.parse(rows.joinToString("\n").toByteArray())!!
        assertEquals(0xFFFF0080.toInt(), parsed[0])
        assertNull(SkinVisualColors.parse("0,0,0\n".toByteArray()))
    }
}
