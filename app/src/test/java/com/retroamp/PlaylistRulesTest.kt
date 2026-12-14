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
    fun playlistAddsTracksWithoutDuplicateUris() {
        val first = Track(1, "One", "Artist", "Album", android.net.Uri.parse("content://music/1"), 1000)
        val duplicate = first.copy(title = "Duplicate title")
        val second = Track(2, "Two", "Artist", "Album", android.net.Uri.parse("content://music/2"), 2000)
        assertEquals(listOf(first, second), PlaylistRules.appendUnique(listOf(first), listOf(duplicate, second)))
    }

    @Test
    fun userCanCreateSeparateNamedLibrariesAndPlaylists() {
        val library = PlaylistRules.createCollection("Favorites", emptyList())
        val playlist = PlaylistRules.createCollection("Favorites", emptyList())
        assertTrue(library.id != playlist.id)
    }
}
