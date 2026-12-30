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

    @Test fun allMainSlidersExposeDistinctPressedThumbSprites() {
        assertTrue(WinampMainSprites.position.thumbSource != WinampMainSprites.position.pressedThumbSource)
        assertTrue(WinampMainSprites.position.thumbSource.fits(307, 10))
        assertTrue(WinampMainSprites.position.pressedThumbSource.fits(307, 10))

        assertTrue(WinampMainSprites.volume.thumbSource != WinampMainSprites.volume.pressedThumbSource)
        assertTrue(WinampMainSprites.volume.thumbSource.fits(68, 433))
        assertTrue(WinampMainSprites.volume.pressedThumbSource.fits(68, 433))

        assertTrue(WinampMainSprites.balance.thumbSource != WinampMainSprites.balance.pressedThumbSource)
        assertTrue(WinampMainSprites.balance.thumbSource.fits(68, 433))
        assertTrue(WinampMainSprites.balance.pressedThumbSource.fits(68, 433))
    }

    @Test fun balanceThumbFitsInsideSpriteSheet() {
        val thumb = WinampMainSprites.balance.thumbSource
        assertTrue(thumb.x >= 0 && thumb.y >= 0)
        assertTrue(thumb.x + thumb.width <= 68)
        assertTrue(thumb.y + thumb.height <= 433)
    }
}
