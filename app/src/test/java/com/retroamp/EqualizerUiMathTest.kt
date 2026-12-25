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

    @Test fun tapPositionMapsTopCenterAndBottomToGainRange() {
        assertEquals(12f, EqualizerUiMath.gainAtPosition(0f, 100f), 0f)
        assertEquals(0f, EqualizerUiMath.gainAtPosition(50f, 100f), 0f)
        assertEquals(-12f, EqualizerUiMath.gainAtPosition(100f, 100f), 0f)
    }

    @Test fun tapPositionIsClampedAndRejectsInvalidHeight() {
        assertEquals(12f, EqualizerUiMath.gainAtPosition(-10f, 100f), 0f)
        assertEquals(-12f, EqualizerUiMath.gainAtPosition(110f, 100f), 0f)
        assertEquals(0f, EqualizerUiMath.gainAtPosition(10f, 0f), 0f)
    }

    @Test fun invalidTrackHeightDoesNotChangeGain() {
        assertEquals(3f, EqualizerUiMath.gainAfterDrag(3f, -20f, 0f), 0f)
    }

    @Test fun sliderTravelUsesAvailableSpaceAfterThumbIsAccountedFor() {
        assertEquals(6f, EqualizerUiMath.gainAfterDrag(0f, -20f, 100f, 20f), 0.0001f)
        assertEquals(-6f, EqualizerUiMath.gainAfterDrag(0f, 20f, 100f, 20f), 0.0001f)
    }

    @Test fun sliderTapMapsThumbCenterToGainEndpoints() {
        assertEquals(12f, EqualizerUiMath.gainAtPosition(10f, 100f, 20f), 0f)
        assertEquals(0f, EqualizerUiMath.gainAtPosition(50f, 100f, 20f), 0f)
        assertEquals(-12f, EqualizerUiMath.gainAtPosition(90f, 100f, 20f), 0f)
    }

    @Test fun sliderTapClampsThumbCenterWithinTrack() {
        assertEquals(12f, EqualizerUiMath.gainAtPosition(0f, 100f, 20f), 0f)
        assertEquals(-12f, EqualizerUiMath.gainAtPosition(100f, 100f, 20f), 0f)
    }

    @Test fun classicSixtyThreePixelBackgroundKeepsTheSixtyTwoPixelSliderTravel() {
        assertEquals(12f, EqualizerUiMath.gainAtPosition(5.5f, 62f, 11f), 0f)
        assertEquals(0f, EqualizerUiMath.gainAtPosition(31f, 62f, 11f), 0f)
        assertEquals(-12f, EqualizerUiMath.gainAtPosition(56.5f, 62f, 11f), 0f)
        assertEquals(12f, EqualizerUiMath.gainAfterDrag(0f, -25.5f, 62f, 11f), 0f)
        assertEquals(-12f, EqualizerUiMath.gainAfterDrag(0f, 25.5f, 62f, 11f), 0f)
    }

    @Test fun graphColorIndexMapsCurveHeightAcrossSkinPalette() {
        assertEquals(0, EqualizerUiMath.graphColorIndex(0f, 19))
        assertEquals(9, EqualizerUiMath.graphColorIndex(0.5f, 19))
        assertEquals(18, EqualizerUiMath.graphColorIndex(1f, 19))
    }

    @Test fun graphColorIndexClampsAndHandlesMissingPalette() {
        assertEquals(0, EqualizerUiMath.graphColorIndex(-1f, 19))
        assertEquals(18, EqualizerUiMath.graphColorIndex(2f, 19))
        assertEquals(0, EqualizerUiMath.graphColorIndex(0.5f, 0))
        assertEquals(0, EqualizerUiMath.graphColorIndex(0.5f, 1))
    }

    @Test fun curvePositionsFollowBandGainsFromTopToBottom() {
        assertEquals(
            listOf(0f, 0.5f, 1f),
            EqualizerUiMath.curvePositions(listOf(12f, 0f, -12f))
        )
    }

    @Test fun curvePositionsClampOutOfRangeBandGains() {
        assertEquals(
            listOf(0f, 1f),
            EqualizerUiMath.curvePositions(listOf(30f, -30f))
        )
    }
}
