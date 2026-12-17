package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackSettingsTest {
    @Test
    fun normalizationClampsVolumeAndBalance() {
        val settings = PlaybackSettings(volume = 1.5f, balance = -2f).normalized()
        assertEquals(1f, settings.volume)
        assertEquals(-1f, settings.balance)
    }

    @Test
    fun normalizationReplacesNonFiniteValuesWithDefaults() {
        val settings = PlaybackSettings(volume = Float.NaN, balance = Float.POSITIVE_INFINITY).normalized()
        assertEquals(1f, settings.volume)
        assertEquals(0f, settings.balance)
    }

    @Test
    fun normalizationPreservesShuffleAndRepeat() {
        val settings = PlaybackSettings(volume = .4f, balance = .25f, shuffleEnabled = true, repeatEnabled = true).normalized()
        assertEquals(true, settings.shuffleEnabled)
        assertEquals(true, settings.repeatEnabled)
    }
}
