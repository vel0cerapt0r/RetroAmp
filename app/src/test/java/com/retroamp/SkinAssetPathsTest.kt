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

    @Test fun equalizerSliderSpritesUseClassicSpriteSheetRegions() {
        assertEquals(ClassicSkinRegion(21, 38, 14, 63), ClassicSkinRegions.equalizerPreampTrack)
        assertEquals(
            listOf(
                ClassicSkinRegion(78, 38, 14, 63),
                ClassicSkinRegion(96, 38, 14, 63),
                ClassicSkinRegion(114, 38, 14, 63),
                ClassicSkinRegion(132, 38, 14, 63),
                ClassicSkinRegion(150, 38, 14, 63),
                ClassicSkinRegion(168, 38, 14, 63),
                ClassicSkinRegion(186, 38, 14, 63),
                ClassicSkinRegion(204, 38, 14, 63),
                ClassicSkinRegion(222, 38, 14, 63),
                ClassicSkinRegion(240, 38, 14, 63)
            ),
            ClassicSkinRegions.equalizerBandTracks
        )
        assertEquals(ClassicSkinRegion(0, 164, 11, 11), ClassicSkinRegions.equalizerSliderThumb)
        assertEquals(ClassicSkinRegion(0, 176, 11, 11), ClassicSkinRegions.equalizerSliderThumbPressed)
        listOf(
            ClassicSkinRegions.equalizerPreampTrack,
            *ClassicSkinRegions.equalizerBandTracks.toTypedArray(),
            ClassicSkinRegions.equalizerSliderThumb,
            ClassicSkinRegions.equalizerSliderThumbPressed
        ).forEach { assertEquals(true, it.fits(275, 315)) }
        assertEquals(false, ClassicSkinRegions.equalizerSliderThumb.fits(92, 85))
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
