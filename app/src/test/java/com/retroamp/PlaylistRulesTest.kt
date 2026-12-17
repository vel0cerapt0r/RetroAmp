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
    @Test
    fun movingTrackChangesOrderWithoutDroppingItems() {
        val tracks = sampleTracks()
        assertEquals(listOf(2L, 3L, 1L), PlaylistRules.moveTrack(tracks, 0, 2).map { it.id })
    }

    @Test
    fun movingTrackOutsideBoundsLeavesQueueUnchanged() {
        val tracks = sampleTracks()
        assertEquals(tracks, PlaylistRules.moveTrack(tracks, 0, 9))
    }

    @Test
    fun removingTrackOnlyRemovesRequestedPosition() {
        val tracks = sampleTracks()
        assertEquals(listOf(1L, 3L), PlaylistRules.removeTrack(tracks, 1).map { it.id })
    }

    private fun sampleTracks() = listOf(
        Track(1L, "One", "", "", android.net.Uri.parse("content://audio/1"), 1000L),
        Track(2L, "Two", "", "", android.net.Uri.parse("content://audio/2"), 1000L),
        Track(3L, "Three", "", "", android.net.Uri.parse("content://audio/3"), 1000L)
    )

}
