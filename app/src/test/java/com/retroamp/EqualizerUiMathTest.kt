package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class EqualizerUiMathTest {
    @Test fun zeroGainPlacesSliderAtCenter() {
        assertEquals(0.5f, EqualizerUiMath.levelFraction(0f), 0.0001f)
    }

    @Test fun gainIsClampedToSupportedRange() {
        assertEquals(0f, EqualizerUiMath.levelFraction(-30f), 0f)
        assertEquals(1f, EqualizerUiMath.levelFraction(30f), 0f)
    }

    @Test fun upwardDragRaisesGainAndDownwardDragLowersGain() {
        assertEquals(6f, EqualizerUiMath.gainAfterDrag(0f, -12.5f, 50f), 0.0001f)
        assertEquals(-6f, EqualizerUiMath.gainAfterDrag(0f, 12.5f, 50f), 0.0001f)
    }

    @Test fun dragCannotExceedTwelveDecibels() {
        assertEquals(12f, EqualizerUiMath.gainAfterDrag(11f, -100f, 50f), 0f)
        assertEquals(-12f, EqualizerUiMath.gainAfterDrag(-11f, 100f, 50f), 0f)
    }

    @Test fun invalidTrackHeightDoesNotChangeGain() {
        assertEquals(3f, EqualizerUiMath.gainAfterDrag(3f, -20f, 0f), 0f)
    }
}
