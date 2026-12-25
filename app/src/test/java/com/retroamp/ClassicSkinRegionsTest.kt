package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassicSkinRegionsTest {
    @Test
    fun playlistButtonsUseTheOriginalWinampSpriteAtlasCoordinates() {
        assertEquals(ClassicSkinRegion(0, 149, 22, 18), ClassicSkinRegions.playlistAddButton)
        assertEquals(ClassicSkinRegion(54, 149, 22, 18), ClassicSkinRegions.playlistRemoveButton)
        assertEquals(ClassicSkinRegion(104, 149, 22, 18), ClassicSkinRegions.playlistSelectionButton)
        assertEquals(ClassicSkinRegion(154, 149, 22, 18), ClassicSkinRegions.playlistMiscButton)
        assertEquals(ClassicSkinRegion(154, 111, 22, 18), ClassicSkinRegions.playlistSortButton)
        assertEquals(ClassicSkinRegion(177, 111, 22, 18), ClassicSkinRegions.playlistSortButtonPressed)
        assertEquals(ClassicSkinRegion(23, 149, 22, 18), ClassicSkinRegions.playlistAddButtonPressed)
        assertEquals(ClassicSkinRegion(77, 149, 22, 18), ClassicSkinRegions.playlistRemoveButtonPressed)
        assertEquals(ClassicSkinRegion(127, 149, 22, 18), ClassicSkinRegions.playlistSelectionButtonPressed)
        assertEquals(ClassicSkinRegion(177, 149, 22, 18), ClassicSkinRegions.playlistMiscButtonPressed)
        listOf(
            ClassicSkinRegions.playlistAddButton,
            ClassicSkinRegions.playlistAddButtonPressed,
            ClassicSkinRegions.playlistRemoveButton,
            ClassicSkinRegions.playlistRemoveButtonPressed,
            ClassicSkinRegions.playlistSelectionButton,
            ClassicSkinRegions.playlistSelectionButtonPressed,
            ClassicSkinRegions.playlistMiscButton,
            ClassicSkinRegions.playlistMiscButtonPressed,
            ClassicSkinRegions.playlistSortButton,
            ClassicSkinRegions.playlistSortButtonPressed
        ).forEach { assertTrue(it.fits(280, 186)) }
    }

    @Test
    fun playlistScaleAccountsForTheFourDpWindowFrameInset() {
        assertEquals(1f, ClassicSkinRegions.playlistScaleForWidth(284f), 0.0001f)
        assertEquals(2f, ClassicSkinRegions.playlistScaleForWidth(568f), 0.0001f)
        assertEquals(0.5f, ClassicSkinRegions.playlistScaleForWidth(100f), 0.0001f)
    }

    @Test
    fun equalizerUsesTheOriginalWinampWindowAndTitlebarCoordinates() {
        assertEquals(ClassicSkinRegion(0, 0, 275, 116), ClassicSkinRegions.equalizerBackground)
        assertEquals(ClassicSkinRegion(0, 149, 275, 14), ClassicSkinRegions.equalizerTitlebar)
        assertEquals(ClassicSkinRegion(0, 134, 275, 14), ClassicSkinRegions.equalizerTitlebarSelected)
    }

    @Test
    fun equalizerTrackFramesFollowTheOriginalTwentyEightSpriteAtlas() {
        assertEquals(ClassicSkinRegion(13, 164, 14, 63), ClassicSkinRegions.equalizerTrack(-12f))
        assertEquals(ClassicSkinRegion(13, 229, 14, 63), ClassicSkinRegions.equalizerTrack(0f))
        assertEquals(ClassicSkinRegion(13, 229, 14, 63), ClassicSkinRegions.equalizerTrack(0.01f))
        assertEquals(ClassicSkinRegion(208, 229, 14, 63), ClassicSkinRegions.equalizerTrack(12f))
        assertEquals(ClassicSkinRegion(224, 176, 44, 12), ClassicSkinRegions.equalizerPresetsButtonPressed)
    }

    @Test
    fun equalizerControlSpritesFitTheirSourceAtlas() {
        val controls = listOf(
            ClassicSkinRegions.equalizerOnButton,
            ClassicSkinRegions.equalizerOnButtonSelected,
            ClassicSkinRegions.equalizerOnButtonPressed,
            ClassicSkinRegions.equalizerOnButtonSelectedPressed,
            ClassicSkinRegions.equalizerAutoButton,
            ClassicSkinRegions.equalizerPresetsButton,
            ClassicSkinRegions.equalizerPresetsButtonPressed,
            ClassicSkinRegions.equalizerGraphBackground,
            ClassicSkinRegions.equalizerGraphLineColors,
            ClassicSkinRegions.equalizerSliderThumb,
            ClassicSkinRegions.equalizerSliderThumbPressed
        )
        controls.forEach { region ->
            assertTrue("Region $region must have positive dimensions", region.width > 0 && region.height > 0)
            assertTrue("Region $region must stay inside the 275x314 EQ atlas", region.fits(275, 314))
        }
    }

    @Test
    fun equalizerBandPositionsMatchTheWinampTwoLayout() {
        assertEquals(listOf(78, 96, 114, 132, 150, 168, 186, 204, 222, 240), ClassicSkinRegions.equalizerBandPositions)
    }
}
