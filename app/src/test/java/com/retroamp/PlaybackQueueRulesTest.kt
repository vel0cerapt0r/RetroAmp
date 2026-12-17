package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackQueueRulesTest {
    @Test
    fun selectedTrackStartsAtItsQueuePosition() {
        assertEquals(2, PlaybackQueueRules.startIndex(listOf("a", "b", "c"), "c"))
    }

    @Test
    fun missingSelectedTrackFallsBackToFirstTrack() {
        assertEquals(0, PlaybackQueueRules.startIndex(listOf("a", "b"), "missing"))
    }

    @Test
    fun emptyQueueHasSafeStartIndex() {
        assertEquals(0, PlaybackQueueRules.startIndex(emptyList(), "missing"))
    }
    @Test
    fun currentTrackIsResolvedByMediaIdRatherThanQueueIndex() {
        val tracks = listOf(
            Track(1L, "First", "", "", android.net.Uri.parse("content://audio/1"), 1000L),
            Track(2L, "Second", "", "", android.net.Uri.parse("content://audio/2"), 1000L),
            Track(3L, "Third", "", "", android.net.Uri.parse("content://audio/3"), 1000L)
        )

        assertEquals(tracks[2], PlaybackQueueRules.currentTrack(tracks, "3"))
    }

    @Test
    fun missingCurrentMediaIdDoesNotSelectAnUnrelatedTrack() {
        val tracks = listOf(
            Track(1L, "First", "", "", android.net.Uri.parse("content://audio/1"), 1000L)
        )

        assertEquals(null, PlaybackQueueRules.currentTrack(tracks, "unknown"))
    }

}
