package com.retroamp

object PlaybackQueueRules {
    fun startIndex(queueIds: List<String>, selectedId: String): Int =
        queueIds.indexOf(selectedId).takeIf { it >= 0 } ?: 0

    fun currentTrack(tracks: List<Track>, mediaId: String?): Track? =
        mediaId?.let { id -> tracks.firstOrNull { it.id.toString() == id } }
}
