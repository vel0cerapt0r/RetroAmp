package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistDurationDisplayTest {
    @Test fun formatsMinutesAndSeconds() {
        assertEquals("3:05", PlaylistDurationDisplay.format(185_000L))
    }

    @Test fun includesHoursForLongPlaylists() {
        assertEquals("1:02:03", PlaylistDurationDisplay.format(3_723_000L))
    }

    @Test fun clampsNegativeDurationToZero() {
        assertEquals("0:00", PlaylistDurationDisplay.format(-1L))
    }
}
