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
        assertEquals(ClassicSkinRegion(0, 14, 275, 102), ClassicSkinRegions.equalizerBackground)
        assertEquals(ClassicSkinRegion(0, 0, 275, 14), ClassicSkinRegions.equalizerTitlebar)
        assertEquals(true, ClassicSkinRegions.equalizerBackground.fits(275, 116))
        assertEquals(true, ClassicSkinRegions.equalizerTitlebar.fits(275, 116))
        assertEquals(false, ClassicSkinRegions.equalizerBackground.fits(92, 85))
    }

    @Test fun playlistTitleUsesItsSpriteSheetRegion() {
        assertEquals(ClassicSkinRegion(26, 0, 100, 20), ClassicSkinRegions.playlistTitlebar)
        assertEquals(true, ClassicSkinRegions.playlistTitlebar.fits(280, 186))
        assertEquals(false, ClassicSkinRegions.playlistTitlebar.fits(92, 85))
    }

    @Test fun playlistActionButtonSpritesHaveClassicDimensions() {
        assertEquals(ClassicSkinRegion(14, 80, 22, 18), ClassicSkinRegions.playlistAddButton)
        assertEquals(ClassicSkinRegion(43, 80, 22, 18), ClassicSkinRegions.playlistRemoveButton)
        assertEquals(true, ClassicSkinRegions.playlistAddButton.fits(280, 186))
        assertEquals(true, ClassicSkinRegions.playlistRemoveButton.fits(280, 186))
        assertEquals(false, ClassicSkinRegions.playlistRemoveButton.fits(92, 85))
    }

    @Test fun playlistHeaderCentersTheTitleBetweenFrameCorners() {
        assertEquals(280, ClassicSkinRegions.playlistHeaderWidth)
        assertEquals(20, ClassicSkinRegions.playlistHeaderHeight)
        assertEquals(90, ClassicSkinRegions.playlistTitlebarDisplayX)
    }

    @Test fun playlistChromeSpritesUseDocumentedRegions() {
        assertEquals(ClassicSkinRegion(0, 0, 25, 20), ClassicSkinRegions.playlistTopLeftActive)
        assertEquals(ClassicSkinRegion(127, 0, 25, 20), ClassicSkinRegions.playlistTopFillerActive)
        assertEquals(ClassicSkinRegion(153, 0, 25, 20), ClassicSkinRegions.playlistTopRightActive)
        assertEquals(ClassicSkinRegion(0, 42, 12, 29), ClassicSkinRegions.playlistLeftBorder)
        assertEquals(ClassicSkinRegion(0, 72, 125, 38), ClassicSkinRegions.playlistBottomLeft)
        assertEquals(ClassicSkinRegion(126, 72, 150, 38), ClassicSkinRegions.playlistBottomRight)
        assertEquals(ClassicSkinRegion(14, 80, 22, 18), ClassicSkinRegions.playlistAddButton)
        assertEquals(ClassicSkinRegion(43, 80, 22, 18), ClassicSkinRegions.playlistRemoveButton)
        assertEquals(ClassicSkinRegion(232, 80, 22, 18), ClassicSkinRegions.playlistListButton)
        listOf(
            ClassicSkinRegions.playlistTopLeftActive,
            ClassicSkinRegions.playlistTopFillerActive,
            ClassicSkinRegions.playlistTopRightActive,
            ClassicSkinRegions.playlistLeftBorder,
            ClassicSkinRegions.playlistBottomLeft,
            ClassicSkinRegions.playlistBottomRight,
            ClassicSkinRegions.playlistAddButton,
            ClassicSkinRegions.playlistRemoveButton,
            ClassicSkinRegions.playlistListButton
        ).forEach { assertEquals(true, it.fits(280, 186)) }
        assertEquals(false, ClassicSkinRegions.playlistBottomRight.fits(280, 100))
    }

}
