package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class WinampBalanceSpritesTest {
    @Test
    fun mapsClassicBalanceFramesAndSliderToMainWindow() {
        val balance = WinampMainSprites.balance
        assertEquals(SpriteRect(9, 0, 38, 13), balance.frameSource(0f))
        assertEquals(SpriteRect(9, 405, 38, 13), balance.frameSource(-1f))
        assertEquals(SpriteRect(9, 405, 38, 13), balance.frameSource(1f))
        assertEquals(SpriteRect(0, 422, 14, 11), balance.pressedThumbSource)
        assertEquals(SpriteRect(15, 422, 14, 11), balance.thumbSource)
        assertEquals(SpriteRect(177, 57, 38, 13), balance.target)
    }

    @Test
    fun balanceThumbMovesAcrossTrackAndClampsAtBothEnds() {
        val balance = WinampMainSprites.balance
        assertEquals(0, balance.thumbLeft(-1f))
        assertEquals(12, balance.thumbLeft(0f))
        assertEquals(24, balance.thumbLeft(1f))
        assertEquals(24, balance.thumbLeft(2f))
    }
}
