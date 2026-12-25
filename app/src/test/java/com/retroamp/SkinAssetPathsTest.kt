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
    @Test fun equalizerBackgroundUsesTheOriginalWinampWindowRegion() {
        assertEquals(ClassicSkinRegion(0, 0, 275, 116), ClassicSkinRegions.equalizerBackground)
        assertEquals(ClassicSkinRegion(0, 149, 275, 14), ClassicSkinRegions.equalizerTitlebar)
        assertEquals(ClassicSkinRegion(0, 134, 275, 14), ClassicSkinRegions.equalizerTitlebarSelected)
        assertEquals(true, ClassicSkinRegions.equalizerBackground.fits(275, 116))
        assertEquals(true, ClassicSkinRegions.equalizerTitlebarSelected.fits(275, 314))
        assertEquals(false, ClassicSkinRegions.equalizerBackground.fits(92, 85))
    }

    @Test fun equalizerSliderFramesFollowTheOriginalWinampAtlas() {
        assertEquals(ClassicSkinRegion(13, 164, 209, 129), ClassicSkinRegions.equalizerSliderSpriteSheet)
        assertEquals(ClassicSkinRegion(13, 164, 14, 63), ClassicSkinRegions.equalizerTrack(-12f))
        assertEquals(ClassicSkinRegion(13, 229, 14, 63), ClassicSkinRegions.equalizerTrack(0f))
        assertEquals(ClassicSkinRegion(208, 229, 14, 63), ClassicSkinRegions.equalizerTrack(12f))
        assertEquals(ClassicSkinRegion(0, 164, 11, 11), ClassicSkinRegions.equalizerSliderThumb)
        assertEquals(ClassicSkinRegion(0, 176, 11, 11), ClassicSkinRegions.equalizerSliderThumbPressed)
        listOf(
            ClassicSkinRegions.equalizerSliderSpriteSheet,
            ClassicSkinRegions.equalizerTrack(-12f),
            ClassicSkinRegions.equalizerTrack(0f),
            ClassicSkinRegions.equalizerTrack(12f),
            ClassicSkinRegions.equalizerSliderThumb,
            ClassicSkinRegions.equalizerSliderThumbPressed
        ).forEach { assertEquals(true, it.fits(275, 314)) }
        assertEquals(false, ClassicSkinRegions.equalizerSliderThumb.fits(92, 85))
    }

    @Test fun playlistTitleUsesItsSpriteSheetRegion() {
        assertEquals(ClassicSkinRegion(26, 0, 100, 20), ClassicSkinRegions.playlistTitlebar)
        assertEquals(true, ClassicSkinRegions.playlistTitlebar.fits(280, 186))
        assertEquals(false, ClassicSkinRegions.playlistTitlebar.fits(92, 85))
    }

    @Test fun playlistActionButtonSpritesHaveClassicDimensions() {
        assertEquals(ClassicSkinRegion(0, 149, 22, 18), ClassicSkinRegions.playlistAddButton)
        assertEquals(ClassicSkinRegion(54, 149, 22, 18), ClassicSkinRegions.playlistRemoveButton)
        assertEquals(ClassicSkinRegion(104, 149, 22, 18), ClassicSkinRegions.playlistSelectionButton)
        assertEquals(ClassicSkinRegion(154, 149, 22, 18), ClassicSkinRegions.playlistMiscButton)
        assertEquals(true, ClassicSkinRegions.playlistAddButton.fits(280, 186))
        assertEquals(true, ClassicSkinRegions.playlistRemoveButton.fits(280, 186))
        assertEquals(false, ClassicSkinRegions.playlistRemoveButton.fits(92, 85))
    }

    @Test fun playlistSideRailAndScrollbarSpritesUseClassicRegions() {
        assertEquals(ClassicSkinRegion(0, 42, 12, 29), ClassicSkinRegions.playlistLeftBorder)
        assertEquals(ClassicSkinRegion(31, 42, 5, 29), ClassicSkinRegions.playlistRightFiller)
        assertEquals(ClassicSkinRegion(36, 42, 8, 29), ClassicSkinRegions.playlistScrollbarGroove)
        assertEquals(ClassicSkinRegion(44, 42, 7, 29), ClassicSkinRegions.playlistRightBorder)
        assertEquals(ClassicSkinRegion(52, 53, 8, 18), ClassicSkinRegions.playlistScrollbarThumb)
        assertEquals(ClassicSkinRegion(62, 53, 8, 18), ClassicSkinRegions.playlistScrollbarThumbPressed)
        listOf(
            ClassicSkinRegions.playlistLeftBorder,
            ClassicSkinRegions.playlistRightFiller,
            ClassicSkinRegions.playlistScrollbarGroove,
            ClassicSkinRegions.playlistRightBorder,
            ClassicSkinRegions.playlistScrollbarThumb,
            ClassicSkinRegions.playlistScrollbarThumbPressed
        ).forEach { assertEquals(true, it.fits(280, 186)) }
        assertEquals(false, ClassicSkinRegions.hasCompletePlaylistSpriteSheet(92, 85))
        assertEquals(true, ClassicSkinRegions.hasCompletePlaylistSpriteSheet(280, 186))
        assertEquals(false, ClassicSkinRegions.hasCompletePlaylistSpriteSheet(280, 110))
    }

    @Test fun playlistBottomBarUsesAdjacentLeftAndRightSprites() {
        assertEquals(276, ClassicSkinRegions.playlistBottomBarWidth)
        assertEquals(38, ClassicSkinRegions.playlistBottomBarHeight)
        assertEquals(ClassicSkinRegion(0, 72, 125, 38), ClassicSkinRegions.playlistBottomLeft)
        assertEquals(ClassicSkinRegion(126, 72, 150, 38), ClassicSkinRegions.playlistBottomRight)
        assertEquals(true, ClassicSkinRegions.playlistBottomLeft.fits(280, 186))
        assertEquals(true, ClassicSkinRegions.playlistBottomRight.fits(280, 186))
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
        assertEquals(ClassicSkinRegion(0, 149, 22, 18), ClassicSkinRegions.playlistAddButton)
        assertEquals(ClassicSkinRegion(54, 149, 22, 18), ClassicSkinRegions.playlistRemoveButton)
        assertEquals(ClassicSkinRegion(104, 149, 22, 18), ClassicSkinRegions.playlistSelectionButton)
        assertEquals(ClassicSkinRegion(154, 149, 22, 18), ClassicSkinRegions.playlistMiscButton)
        listOf(
            ClassicSkinRegions.playlistTopLeftActive,
            ClassicSkinRegions.playlistTopFillerActive,
            ClassicSkinRegions.playlistTopRightActive,
            ClassicSkinRegions.playlistLeftBorder,
            ClassicSkinRegions.playlistBottomLeft,
            ClassicSkinRegions.playlistBottomRight,
            ClassicSkinRegions.playlistAddButton,
            ClassicSkinRegions.playlistRemoveButton,
            ClassicSkinRegions.playlistSelectionButton,
            ClassicSkinRegions.playlistMiscButton
        ).forEach { assertEquals(true, it.fits(280, 186)) }
        assertEquals(false, ClassicSkinRegions.playlistBottomRight.fits(280, 100))
    }

}
