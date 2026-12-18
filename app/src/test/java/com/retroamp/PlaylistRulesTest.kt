package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistRulesTest {
    @Test
    fun movingTrackChangesOrderWithoutDroppingItems() {
        val tracks = listOf("one", "two", "three")
        assertEquals(listOf("two", "three", "one"), PlaylistRules.moveTrack(tracks, 0, 2))
    }

    @Test
    fun movingTrackOutsideBoundsLeavesQueueUnchanged() {
        val tracks = listOf("one", "two", "three")
        assertEquals(tracks, PlaylistRules.moveTrack(tracks, 0, 9))
    }

    @Test
    fun currentTrackIsResolvedByUriWhenPresentInNewQueue() {
        val queue = listOf("uri-a", "uri-b", "uri-c")
        assertEquals("uri-b", PlaylistRules.currentTrackInQueue(queue, "uri-b") { it })
    }

    @Test
    fun currentTrackIsNullWhenNotPresentInNewQueue() {
        val queue = listOf("uri-a", "uri-b")
        assertEquals(null, PlaylistRules.currentTrackInQueue(queue, "uri-c") { it })
        assertEquals(null, PlaylistRules.currentTrackInQueue(queue, null) { it })
    }

    @Test
    fun removingCollectionOnlyRemovesMatchingCustomCollection() {
        val library = MusicCollection("library", "All music", emptyList(), true)
        val playlist = MusicCollection("playlist", "Favorites", emptyList(), false)
        assertEquals(listOf(library), PlaylistRules.removeCollection(listOf(library, playlist), "playlist"))
    }

    @Test
    fun removingLibraryCollectionIsIgnored() {
        val library = MusicCollection("library", "All music", emptyList(), true)
        assertEquals(listOf(library), PlaylistRules.removeCollection(listOf(library), "library"))
    }

    @Test
    fun removingUnknownCollectionLeavesCollectionsUnchanged() {
        val collections = listOf(MusicCollection("playlist", "Favorites", emptyList(), false))
        assertEquals(collections, PlaylistRules.removeCollection(collections, "missing"))
    }

    @Test
    fun removingTrackOnlyRemovesRequestedPosition() {
        val tracks = listOf("one", "two", "three")
        assertEquals(listOf("one", "three"), PlaylistRules.removeTrack(tracks, 1))
    }
}
