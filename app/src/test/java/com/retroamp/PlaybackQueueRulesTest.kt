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
}
