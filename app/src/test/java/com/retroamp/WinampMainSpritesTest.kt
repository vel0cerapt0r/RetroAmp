package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class WinampMainSpritesTest {
    @Test
    fun mapsPositionTrackAndBothThumbStatesToClassicMainWindow() {
        val seek = WinampMainSprites.position

        assertEquals(SpriteRect(0, 0, 248, 10), seek.trackSource)
        assertEquals(SpriteRect(248, 0, 29, 10), seek.thumbSource)
        assertEquals(SpriteRect(278, 0, 29, 10), seek.pressedThumbSource)
        assertEquals(SpriteRect(16, 72, 248, 10), seek.target)
    }

    @Test
    fun seekThumbTravelIsClampedToTrackBounds() {
        val seek = WinampMainSprites.position
        assertEquals(0, seek.thumbLeft(0f))
        assertEquals(0, seek.thumbLeft(-0.2f))
        assertEquals(219, seek.thumbLeft(1f))
        assertEquals(219, seek.thumbLeft(1.5f))
        assertEquals(110, seek.thumbLeft(0.5f))
    }
}
