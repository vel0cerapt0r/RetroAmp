package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SkinAssetPathsTest {
    @Test fun resolvesBuiltInMainArtwork() {
        assertEquals("skins/classic-silver/main.bmp", SkinAssetPaths.builtInPath("classic-silver", "main.bmp"))
    }
    @Test fun rejectsUnknownSkinsAndAssets() {
        assertNull(SkinAssetPaths.builtInPath("dark-retro", "main.bmp"))
        assertNull(SkinAssetPaths.builtInPath("classic-silver", "unknown.bmp"))
    }
    @Test fun equalizerBackgroundUsesTheClassicWindowRegion() {
        assertEquals(ClassicSkinRegion(0, 0, 275, 116), ClassicSkinRegions.equalizerBackground)
        assertEquals(true, ClassicSkinRegions.equalizerBackground.fits(275, 116))
        assertEquals(false, ClassicSkinRegions.equalizerBackground.fits(92, 85))
    }

    @Test fun playlistTitleUsesItsSpriteSheetRegion() {
        assertEquals(ClassicSkinRegion(26, 0, 100, 20), ClassicSkinRegions.playlistTitlebar)
        assertEquals(true, ClassicSkinRegions.playlistTitlebar.fits(280, 186))
        assertEquals(false, ClassicSkinRegions.playlistTitlebar.fits(92, 85))
    }

}
