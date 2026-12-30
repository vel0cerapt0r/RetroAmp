package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackSessionSnapshotTest {
    @Test
    fun normalizationClampsNegativePosition() {
        assertEquals(0L, PlaybackSessionSnapshot("content://audio/1", -20L, true).normalized().positionMs)
    }

    @Test
    fun missingUriDisablesResumeAndPlayingFlag() {
        assertEquals(PlaybackSessionSnapshot(null, 120L, false),
            PlaybackSessionSnapshot(" ", 120L, true).normalized())
    }

    @Test
    fun validSessionPreservesResumeState() {
        val snapshot = PlaybackSessionSnapshot("content://audio/1", 42_000L, true)
        assertEquals(snapshot, snapshot.normalized())
    }
}
