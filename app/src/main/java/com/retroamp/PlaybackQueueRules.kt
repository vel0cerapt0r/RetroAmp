package com.retroamp

object PlaybackQueueRules {
    fun startIndex(queueIds: List<String>, selectedId: String): Int =
        queueIds.indexOf(selectedId).takeIf { it >= 0 } ?: 0

    fun currentTrackIndex(queueIds: List<String>, mediaId: String?): Int =
        mediaId?.let(queueIds::indexOf)?.takeIf { it >= 0 } ?: -1
}
