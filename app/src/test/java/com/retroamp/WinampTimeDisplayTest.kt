package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WinampTimeDisplayTest {
    @Test fun timeVisibilityMatchesClassicWinampPlaybackStates() {
        assertTrue(WinampTimeDisplay.isVisible(playing = true, paused = false))
        assertTrue(WinampTimeDisplay.isVisible(playing = false, paused = true))
        assertFalse(WinampTimeDisplay.isVisible(playing = false, paused = false))
    }

    @Test fun formattedTimeUsesMinuteAndSecondSeparator() {
        val display = WinampTimeDisplay.from(positionMs = 125_000L, durationMs = 300_000L, remaining = false)
        assertEquals("02:05", display.text)
    }

    @Test fun formattedRemainingTimeIncludesNegativePrefix() {
        val display = WinampTimeDisplay.from(positionMs = 125_000L, durationMs = 300_000L, remaining = true)
        assertEquals("-02:55", display.label)
    }

    @Test fun elapsedTimeIsSplitIntoFourDigits() {
        val display = WinampTimeDisplay.from(positionMs = 125_000L, durationMs = 300_000L, remaining = false)
        assertEquals(listOf(0, 2, 0, 5), display.digits)
        assertFalse(display.negative)
    }

    @Test fun remainingTimeCountsDownAndUsesNegativeSign() {
        val display = WinampTimeDisplay.from(positionMs = 125_000L, durationMs = 300_000L, remaining = true)
        assertEquals(listOf(0, 2, 5, 5), display.digits)
        assertTrue(display.negative)
    }

    @Test fun remainingModeFallsBackToElapsedWhenDurationIsUnknown() {
        val display = WinampTimeDisplay.from(positionMs = 65_000L, durationMs = 0L, remaining = true)
        assertEquals(listOf(0, 1, 0, 5), display.digits)
        assertFalse(display.negative)
    }

    @Test fun timeIsClampedAtNinetyNineMinutes() {
        val display = WinampTimeDisplay.from(positionMs = 7_200_000L, durationMs = 0L, remaining = false)
        assertEquals(listOf(9, 9, 5, 9), display.digits)
    }

    @Test fun negativeAndOverrunPositionsAreNormalized() {
        assertEquals(listOf(0, 0, 0, 0), WinampTimeDisplay.from(-1L, 0L, false).digits)
        val overrun = WinampTimeDisplay.from(310_000L, 300_000L, true)
        assertEquals(listOf(0, 0, 0, 0), overrun.digits)
        assertTrue(overrun.negative)
    }
}
