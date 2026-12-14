package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistRulesTest {
    @Test
    fun playlistNameIsTrimmedAndMustNotBeBlank() {
        assertEquals("Road Trip", PlaylistRules.normalizedName("  Road Trip  "))
        assertFalse(PlaylistRules.isValidName("   "))
    }

    @Test
    fun userCanCreateSeparateNamedLibrariesAndPlaylists() {
        val library = PlaylistRules.createCollection("Favorites", emptyList())
        val playlist = PlaylistRules.createCollection("Favorites", emptyList())
        assertTrue(library.id != playlist.id)
    }
}
