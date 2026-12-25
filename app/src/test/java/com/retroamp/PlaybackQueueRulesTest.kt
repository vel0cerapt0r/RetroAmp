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
    fun currentTrackIndexIsResolvedByStableMediaId() {
        assertEquals(2, PlaybackQueueRules.currentTrackIndex(listOf("1", "2", "3"), "3"))
    }

    @Test
    fun missingCurrentMediaIdDoesNotSelectAnUnrelatedTrack() {
        assertEquals(-1, PlaybackQueueRules.currentTrackIndex(listOf("1"), "unknown"))
    }

    @Test
    fun nullCurrentMediaIdDoesNotSelectAnUnrelatedTrack() {
        assertEquals(-1, PlaybackQueueRules.currentTrackIndex(listOf("1"), null))
    }

}
