package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class WinampVolumeSpritesTest {
    @Test
    fun mapsVolumeFramesAndSliderToClassicMainWindow() {
        val volume = WinampMainSprites.volume
        assertEquals(SpriteRect(0, 0, 68, 13), volume.frameSource(0f))
        assertEquals(SpriteRect(0, 195, 68, 13), volume.frameSource(0.5f))
        assertEquals(SpriteRect(0, 405, 68, 13), volume.frameSource(1f))
        assertEquals(SpriteRect(15, 422, 14, 11), volume.thumbSource)
        assertEquals(SpriteRect(107, 57, 68, 13), volume.target)
    }

    @Test
    fun volumeThumbTravelIsClamped() {
        val volume = WinampMainSprites.volume
        assertEquals(0, volume.thumbLeft(0f))
        assertEquals(0, volume.thumbLeft(-1f))
        assertEquals(54, volume.thumbLeft(1f))
        assertEquals(27, volume.thumbLeft(0.5f))
    }
}
