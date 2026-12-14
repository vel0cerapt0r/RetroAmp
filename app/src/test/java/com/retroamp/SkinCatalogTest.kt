package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SkinCatalogTest {
    @Test
    fun builtInSkinsHaveStableUniqueIdsAndNames() {
        val skins = SkinCatalog.builtIns
        assertEquals(5, skins.size)
        assertEquals(skins.size, skins.map { it.id }.toSet().size)
        assertEquals(skins.size, skins.map { it.name }.toSet().size)
    }

    @Test
    fun tubeLampsUsesWarmAmberAndDarkWalnutColors() {
        val tube = SkinCatalog.find("tube-lamps")
        assertEquals(0xFFFFB347.toInt(), tube?.palette?.accent)
        assertEquals(0xFF17100B.toInt(), tube?.palette?.background)
    }

    @Test
    fun classicSilverUsesTheReferenceBlueAccent() {
        val classic = SkinCatalog.find("classic-silver")
        assertEquals(0xFFA9E8FF.toInt(), classic?.palette?.displayText)
        assertEquals(0xFFB9C0CA.toInt(), classic?.palette?.panel)
    }

    @Test
    fun customPaletteKeepsAllSuppliedColors() {
        val palette = SkinPalette.fromHex(
            background = "#101820",
            panel = "#26384A",
            accent = "#FFCC66",
            text = "#F5F7FA"
        )
        assertEquals(0xFF101820.toInt(), palette.background)
        assertEquals(0xFFFFCC66.toInt(), palette.accent)
    }

    @Test
    fun invalidHexColorIsRejected() {
        try {
            SkinPalette.fromHex("#XYZ123", "#26384A", "#FFCC66", "#F5F7FA")
            throw AssertionError("Invalid color should be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }

    @Test
    fun builtInPalettesAreVisuallyDistinct() {
        val colors = SkinCatalog.builtIns.map { it.palette.background }.toSet()
        assertNotEquals(1, colors.size)
    }
}
