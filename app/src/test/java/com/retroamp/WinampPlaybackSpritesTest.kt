package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class WinampPlaybackSpritesTest {
    @Test
    fun mapsAllClassicPlaypausAtlasColumns() {
        assertEquals(SpriteRect(0, 0, 9, 9), WinampPlaybackSprites.playing)
        assertEquals(SpriteRect(9, 0, 9, 9), WinampPlaybackSprites.paused)
        assertEquals(SpriteRect(18, 0, 9, 9), WinampPlaybackSprites.stopped)
        assertEquals(SpriteRect(27, 0, 2, 9), WinampPlaybackSprites.none)
        assertEquals(SpriteRect(29, 0, 7, 9), WinampPlaybackSprites.blank)
        assertEquals(SpriteRect(36, 0, 3, 9), WinampPlaybackSprites.loaded)
        assertEquals(SpriteRect(39, 0, 3, 9), WinampPlaybackSprites.buffering)
    }

    @Test
    fun mainIndicatorUsesOriginalWinampWindowCoordinates() {
        assertEquals(26f, WinampPlaybackSprites.mainIndicatorOffsetX, 0.0001f)
        assertEquals(28f, WinampPlaybackSprites.mainIndicatorOffsetY, 0.0001f)
    }

    @Test
    fun loadedIndicatorUsesTheThreePixelStatusColumnBesideThePlayIcon() {
        assertEquals(SpriteRect(36, 0, 3, 9), WinampPlaybackSprites.loaded)
        assertEquals(24f, WinampPlaybackSprites.loadedIndicatorOffsetX, 0.0001f)
    }

    @Test
    fun allPlaypausSpritesFitTheClassicAtlas() {
        val sprites = listOf(
            WinampPlaybackSprites.playing,
            WinampPlaybackSprites.paused,
            WinampPlaybackSprites.stopped,
            WinampPlaybackSprites.none,
            WinampPlaybackSprites.blank,
            WinampPlaybackSprites.loaded,
            WinampPlaybackSprites.buffering
        )
        sprites.forEach { assertEquals(true, it.fits(42, 9)) }
    }
}
