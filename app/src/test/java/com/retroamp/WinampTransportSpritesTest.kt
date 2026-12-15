package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class WinampTransportSpritesTest {
    @Test
    fun mapsClassicTransportSpritesToTheirWinampMainWindowPositions() {
        val buttons = WinampTransportSprites.buttons

        assertEquals(5, buttons.size)
        assertEquals(SpriteRect(0, 0, 23, 18), buttons[0].normalSource)
        assertEquals(SpriteRect(23, 0, 23, 18), buttons[1].normalSource)
        assertEquals(SpriteRect(46, 0, 23, 18), buttons[2].normalSource)
        assertEquals(SpriteRect(69, 0, 23, 18), buttons[3].normalSource)
        assertEquals(SpriteRect(92, 0, 22, 18), buttons[4].normalSource)

        assertEquals(SpriteRect(0, 18, 23, 18), buttons[0].pressedSource)
        assertEquals(SpriteRect(23, 18, 23, 18), buttons[1].pressedSource)
        assertEquals(SpriteRect(46, 18, 23, 18), buttons[2].pressedSource)
        assertEquals(SpriteRect(69, 18, 23, 18), buttons[3].pressedSource)
        assertEquals(SpriteRect(92, 18, 22, 18), buttons[4].pressedSource)

        assertEquals(SpriteRect(16, 88, 23, 18), buttons[0].target)
        assertEquals(SpriteRect(39, 88, 23, 18), buttons[1].target)
        assertEquals(SpriteRect(62, 88, 23, 18), buttons[2].target)
        assertEquals(SpriteRect(85, 88, 23, 18), buttons[3].target)
        assertEquals(SpriteRect(108, 88, 22, 18), buttons[4].target)
    }

    @Test
    fun pauseButtonUsesItsOwnSpriteWhenPlaying() {
        val play = WinampTransportSprites.buttons[1]
        val pause = WinampTransportSprites.buttons[2]

        assertEquals(SpriteRect(23, 0, 23, 18), play.normalSource)
        assertEquals(SpriteRect(46, 0, 23, 18), pause.normalSource)
    }
}
