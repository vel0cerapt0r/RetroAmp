package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class WinampToggleSpritesTest {
    @Test
    fun mapsShuffleAndRepeatFourStateSpritesAndMainWindowTargets() {
        assertEquals(SpriteRect(0, 0, 28, 15), WinampToggleSprites.repeat.source(false))
        assertEquals(SpriteRect(0, 15, 28, 15), WinampToggleSprites.repeat.source(false, true))
        assertEquals(SpriteRect(0, 30, 28, 15), WinampToggleSprites.repeat.source(true))
        assertEquals(SpriteRect(0, 45, 28, 15), WinampToggleSprites.repeat.source(true, true))
        assertEquals(SpriteRect(211, 89, 27, 15), WinampToggleSprites.repeat.target)

        assertEquals(SpriteRect(28, 0, 47, 15), WinampToggleSprites.shuffle.source(false))
        assertEquals(SpriteRect(28, 15, 47, 15), WinampToggleSprites.shuffle.source(false, true))
        assertEquals(SpriteRect(28, 30, 47, 15), WinampToggleSprites.shuffle.source(true))
        assertEquals(SpriteRect(28, 45, 47, 15), WinampToggleSprites.shuffle.source(true, true))
        assertEquals(SpriteRect(164, 89, 47, 15), WinampToggleSprites.shuffle.target)
    }

    @Test
    fun mapsEqualizerAndPlaylistThreeStateSwitches() {
        assertEquals(SpriteRect(0, 61, 23, 12), WinampToggleSprites.equalizer.source(false))
        assertEquals(SpriteRect(46, 61, 23, 12), WinampToggleSprites.equalizer.source(false, true))
        assertEquals(SpriteRect(0, 73, 23, 12), WinampToggleSprites.equalizer.source(true))
        assertEquals(SpriteRect(46, 73, 23, 12), WinampToggleSprites.equalizer.source(true, true))
        assertEquals(SpriteRect(219, 58, 23, 12), WinampToggleSprites.equalizer.target)
        assertEquals(SpriteRect(23, 61, 23, 12), WinampToggleSprites.playlist.source(false))
        assertEquals(SpriteRect(69, 61, 23, 12), WinampToggleSprites.playlist.source(false, true))
        assertEquals(SpriteRect(23, 73, 23, 12), WinampToggleSprites.playlist.source(true))
        assertEquals(SpriteRect(69, 73, 23, 12), WinampToggleSprites.playlist.source(true, true))
        assertEquals(SpriteRect(242, 58, 23, 12), WinampToggleSprites.playlist.target)
    }
}
