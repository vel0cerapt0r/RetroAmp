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
    fun sortingTracksByTitleIsCaseInsensitiveAndKeepsDuplicates() {
        val tracks = listOf("zebra", "Apple", "apple", "banana")
        assertEquals(listOf("Apple", "apple", "banana", "zebra"), PlaylistRules.sortTracks(tracks) { it })
    }

    @Test
    fun sortingEmptyAndSingleTrackListsIsSafe() {
        assertEquals(emptyList<String>(), PlaylistRules.sortTracks(emptyList<String>()) { it })
        assertEquals(listOf("only"), PlaylistRules.sortTracks(listOf("only")) { it })
    }

    @Test
    fun togglingSelectionAddsAndRemovesUrisWithoutDuplicates() {
        val selected = listOf("a")
        assertEquals(listOf("a", "b"), PlaylistRules.toggleSelection(selected, "b"))
        assertEquals(emptyList<String>(), PlaylistRules.toggleSelection(selected, "a"))
    }

    @Test
    fun selectAllUsesDistinctUrisInQueueOrder() {
        assertEquals(listOf("a", "b"), PlaylistRules.selectAll(listOf("a", "b", "a")))
    }

    @Test
    fun selectedIndicesAreReturnedInQueueOrderAndIgnoreUnknownUris() {
        val tracks = listOf("a", "b", "c", "d")
        assertEquals(listOf(1, 3), PlaylistRules.selectedIndices(tracks, listOf("d", "missing", "b")) { it })
    }

    @Test
    fun bulkRemovalUsesOriginalIndicesAndIgnoresInvalidIndices() {
        val tracks = listOf("a", "b", "c", "d", "e")
        assertEquals(listOf("a", "c", "e"), PlaylistRules.removeTracks(tracks, listOf(3, 1, 99, -1)))
    }

    @Test
    fun bulkRemovalWithNoValidIndicesLeavesTracksUnchanged() {
        val tracks = listOf("a", "b")
        assertEquals(tracks, PlaylistRules.removeTracks(tracks, listOf(-1, 2)))
    }

    @Test
    fun removingTrackOnlyRemovesRequestedPosition() {
        val tracks = listOf("one", "two", "three")
        assertEquals(listOf("one", "three"), PlaylistRules.removeTrack(tracks, 1))
    }
    @Test
    fun renamingCustomCollectionTrimsAndPreservesItsTracks() {
        val playlist = MusicCollection("p1", "Old name", listOf("a", "b"), false)
        val renamed = PlaylistRules.renameCollection(listOf(playlist), "p1", "  New name  ")
        assertEquals(MusicCollection("p1", "New name", listOf("a", "b"), false), renamed.single())
    }

    @Test
    fun renamingLibraryOrUnknownCollectionLeavesCollectionsUnchanged() {
        val library = MusicCollection("l1", "All music", emptyList(), true)
        val collections = listOf(library)
        assertEquals(collections, PlaylistRules.renameCollection(collections, "l1", "Changed"))
        assertEquals(collections, PlaylistRules.renameCollection(collections, "missing", "Changed"))
    }

    @Test
    fun renamingWithBlankNameLeavesCollectionsUnchanged() {
        val playlist = MusicCollection("p1", "Old name", emptyList(), false)
        assertEquals(listOf(playlist), PlaylistRules.renameCollection(listOf(playlist), "p1", "   "))
    }


    @Test
    fun libraryCollectionAlwaysUsesTheLatestAvailableMusic() {
        val library = MusicCollection("library", "All music", listOf("old-uri"), true)
        val available = listOf("new-uri", "another-uri")
        assertEquals(available, PlaylistRules.tracksForCollection(library, available) { it })
    }

    @Test
    fun customPlaylistOnlyUsesItsSavedTracks() {
        val playlist = MusicCollection("playlist", "Favorites", listOf("b", "missing", "a"), false)
        val available = listOf("a", "b", "c")
        assertEquals(listOf("b", "a"), PlaylistRules.tracksForCollection(playlist, available) { it })
    }


    @Test
    fun movingSelectedTracksUpMovesEachSelectedTrackOneSlotAndKeepsTheirOrder() {
        val tracks = listOf("a", "b", "c", "d")
        assertEquals(
            listOf("b", "c", "a", "d"),
            PlaylistRules.moveSelectedOneStep(tracks, listOf("b", "c"), -1) { it }
        )
    }

    @Test
    fun movingSelectedTracksDownMovesEachSelectedTrackOneSlotAndKeepsTheirOrder() {
        val tracks = listOf("a", "b", "c", "d")
        assertEquals(
            listOf("a", "d", "b", "c"),
            PlaylistRules.moveSelectedOneStep(tracks, listOf("b", "c"), 1) { it }
        )
    }

    @Test
    fun movingNonContiguousSelectionPreservesSelectedOrder() {
        val tracks = listOf("a", "b", "c", "d")
        assertEquals(
            listOf("b", "a", "d", "c"),
            PlaylistRules.moveSelectedOneStep(tracks, listOf("a", "c"), 1) { it }
        )
    }

    @Test
    fun movingSelectionAtBoundaryOrWithUnknownUrisIsSafe() {
        val tracks = listOf("a", "b", "c")
        assertEquals(tracks, PlaylistRules.moveSelectedOneStep(tracks, listOf("a"), -1) { it })
        assertEquals(tracks, PlaylistRules.moveSelectedOneStep(tracks, listOf("missing"), 1) { it })
        assertEquals(tracks, PlaylistRules.moveSelectedOneStep(tracks, listOf("b"), 0) { it })
    }


    @Test
    fun sortingByArtistIsCaseInsensitiveAndUsesTitleAsTieBreaker() {
        val tracks = listOf(
            Triple("Zulu", "Beta", 1L),
            Triple("Bravo", "alpha", 1L),
            Triple("Alpha", "Alpha", 1L)
        )
        assertEquals(
            listOf("Alpha", "Bravo", "Zulu"),
            PlaylistRules.sortTracks(tracks, PlaylistSortMode.ARTIST, { it.first }, { it.second }, { it.third }).map { it.first }
        )
    }

    @Test
    fun sortingByDurationOrdersShortestFirstAndKeepsTitleTieBreak() {
        val tracks = listOf(
            Triple("Long", "Artist", 9000L),
            Triple("Zulu", "Artist", 3000L),
            Triple("Alpha", "Artist", 3000L)
        )
        assertEquals(
            listOf("Alpha", "Zulu", "Long"),
            PlaylistRules.sortTracks(tracks, PlaylistSortMode.DURATION, { it.first }, { it.second }, { it.third }).map { it.first }
        )
    }

    @Test
    fun sortingByArtistPlacesUnknownArtistsLast() {
        val tracks = listOf(
            Triple("Known", "Artist", 1L),
            Triple("Unknown", "", 1L)
        )
        assertEquals(
            listOf("Known", "Unknown"),
            PlaylistRules.sortTracks(tracks, PlaylistSortMode.ARTIST, { it.first }, { it.second }, { it.third }).map { it.first }
        )
    }


    @Test
    fun filteringPlaylistMatchesTitleAndArtistCaseInsensitively() {
        val tracks = listOf(
            Triple("Blue Monday", "New Order", 1L),
            Triple("Enjoy the Silence", "Depeche Mode", 2L),
            Triple("Bizarre Love Triangle", "New Order", 3L)
        )
        assertEquals(
            listOf("Blue Monday", "Bizarre Love Triangle"),
            PlaylistRules.filterTracks(tracks, "  new ORDER  ") { it.first + " " + it.second }.map { it.first }
        )
    }

    @Test
    fun filteringPlaylistWithBlankQueryReturnsAllTracksAndNoMatchesReturnsEmpty() {
        val tracks = listOf("Alpha", "Beta")
        assertEquals(tracks, PlaylistRules.filterTracks(tracks, "   ") { it })
        assertEquals(emptyList<String>(), PlaylistRules.filterTracks(tracks, "missing") { it })
    }


    @Test
    fun selectAllVisibleAddsOnlyVisibleUrisAndKeepsHiddenSelection() {
        assertEquals(
            listOf("hidden", "a", "b"),
            PlaylistRules.toggleSelectAll(listOf("hidden"), listOf("a", "b"))
        )
    }

    @Test
    fun selectAllVisibleClearsOnlyVisibleUrisWhenTheyAreAlreadySelected() {
        assertEquals(
            listOf("hidden"),
            PlaylistRules.toggleSelectAll(listOf("hidden", "a", "b"), listOf("a", "b"))
        )
    }

    @Test
    fun selectAllVisibleIgnoresDuplicateVisibleUris() {
        assertEquals(
            listOf("a", "b"),
            PlaylistRules.toggleSelectAll(emptyList(), listOf("a", "b", "a"))
        )
    }


    @Test
    fun filteredSelectionActionsUseOnlyVisibleTrackIndices() {
        val all = listOf("hidden-a", "visible-a", "hidden-b", "visible-b")
        val visible = listOf("visible-a", "visible-b")
        assertEquals(
            listOf(1, 3),
            PlaylistRules.selectedVisibleIndices(all, visible, listOf("hidden-a", "visible-a", "visible-b")) { it }
        )
    }

    @Test
    fun filteredSelectionIgnoresVisibleItemsNotInQueue() {
        assertEquals(
            listOf(1),
            PlaylistRules.selectedVisibleIndices(
                listOf("hidden", "visible"), listOf("visible", "stale"),
                listOf("visible", "stale")
            ) { it }
        )
    }

}
