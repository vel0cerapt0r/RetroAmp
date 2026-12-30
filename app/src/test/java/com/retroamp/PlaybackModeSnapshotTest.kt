package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackModeSnapshotTest {
    @Test
    fun capturesShuffleAndRepeatTogether() {
        assertEquals(PlaybackModeSnapshot(true, true), PlaybackQueueRules.modeSnapshot(true, true))
        assertEquals(PlaybackModeSnapshot(false, false), PlaybackQueueRules.modeSnapshot(false, false))
    }

    @Test
    fun doesNotCoupleShuffleAndRepeat() {
        assertEquals(PlaybackModeSnapshot(true, false), PlaybackQueueRules.modeSnapshot(true, false))
        assertEquals(PlaybackModeSnapshot(false, true), PlaybackQueueRules.modeSnapshot(false, true))
    }
}
