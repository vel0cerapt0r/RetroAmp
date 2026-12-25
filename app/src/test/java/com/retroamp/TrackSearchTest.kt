package com.retroamp

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackSearchTest {
    @Test
    fun blankQueryMatchesEveryTrack() {
        assertTrue(TrackSearch.matches("   ", "Song", "Artist", "Album"))
    }

    @Test
    fun searchIsCaseInsensitiveAndTrimsWhitespace() {
        assertTrue(TrackSearch.matches("  NIGHT  ", "A Night Like This", "Artist", "Album"))
    }

    @Test
    fun searchMatchesArtistAndAlbum() {
        assertTrue(TrackSearch.matches("massive attack", "Teardrop", "Massive Attack", "Mezzanine"))
        assertTrue(TrackSearch.matches("mezzanine", "Teardrop", "Massive Attack", "Mezzanine"))
    }

    @Test
    fun unrelatedQueryDoesNotMatch() {
        assertFalse(TrackSearch.matches("classical", "Teardrop", "Massive Attack", "Mezzanine"))
    }
}
