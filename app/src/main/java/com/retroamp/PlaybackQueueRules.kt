package com.retroamp

object PlaybackQueueRules {
    fun startIndex(queueIds: List<String>, selectedId: String): Int =
        queueIds.indexOf(selectedId).takeIf { it >= 0 } ?: 0
}
