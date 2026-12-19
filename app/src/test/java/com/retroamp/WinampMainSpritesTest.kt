package com.retroamp

import org.junit.Assert.assertTrue
import org.junit.Test

class WinampMainSpritesTest {
    @Test fun volumeThumbFitsInsideSpriteSheet() {
        val thumb = WinampMainSprites.volume.thumbSource
        assertTrue(thumb.x >= 0 && thumb.y >= 0)
        assertTrue(thumb.x + thumb.width <= 68)
        assertTrue(thumb.y + thumb.height <= 433)
    }

    @Test fun balanceThumbFitsInsideSpriteSheet() {
        val thumb = WinampMainSprites.balance.thumbSource
        assertTrue(thumb.x >= 0 && thumb.y >= 0)
        assertTrue(thumb.x + thumb.width <= 68)
        assertTrue(thumb.y + thumb.height <= 433)
    }
}
