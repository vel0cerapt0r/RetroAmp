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
        assertTrue(WinampMainSprites.volume.thumbSource != WinampMainSprites.volume.pressedThumbSource)
        assertTrue(WinampMainSprites.balance.thumbSource != WinampMainSprites.balance.pressedThumbSource)
        listOf(
            WinampMainSprites.position.thumbSource to 307,
            WinampMainSprites.position.pressedThumbSource to 307,
            WinampMainSprites.volume.thumbSource to 433,
            WinampMainSprites.volume.pressedThumbSource to 433,
            WinampMainSprites.balance.thumbSource to 433,
            WinampMainSprites.balance.pressedThumbSource to 433
        ).forEach { (thumb, sheetHeight) ->
            assertTrue(thumb.x >= 0 && thumb.y >= 0)
            assertTrue(thumb.x + thumb.width <= if (sheetHeight == 307) 307 else 68)
            assertTrue(thumb.y + thumb.height <= sheetHeight)
        }
    }

    @Test fun balanceThumbFitsInsideSpriteSheet() {
        val thumb = WinampMainSprites.balance.thumbSource
        assertTrue(thumb.x >= 0 && thumb.y >= 0)
        assertTrue(thumb.x + thumb.width <= 68)
        assertTrue(thumb.y + thumb.height <= 433)
    }
}
