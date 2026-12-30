package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaylistQueueSnapshotTest {
    @Test
    fun encodingPreservesQueueOrderAndUris() {
        val original = PlaylistQueueSnapshot(listOf(
            "content://media/external/audio/1",
            "content://media/external/audio/2",
            "content://media/external/audio/3"
        ))
        assertEquals(original, PlaylistQueueSnapshot.decode(original.encode()))
    }

    @Test
    fun normalizationRemovesBlankAndDuplicateUrisWithoutReordering() {
        val snapshot = PlaylistQueueSnapshot(listOf(" uri-1 ", "", "uri-2", "uri-1")).normalized()
        assertEquals(listOf("uri-1", "uri-2"), snapshot.trackUris)
    }

    @Test
    fun emptyQueueIsDifferentFromMissingSavedQueue() {
        assertEquals(emptyList<String>(), PlaylistQueueSnapshot.decode("")?.trackUris)
        assertNull(PlaylistQueueSnapshot.decode(null))
    }

    @Test
    fun malformedEntriesAreIgnored() {
        assertEquals(listOf("valid"), PlaylistQueueSnapshot.decode("dmFsaWQ.%%%")?.trackUris)
    }
}
