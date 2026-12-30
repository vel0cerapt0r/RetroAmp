package com.retroamp

internal object TrackSearch {
    fun matches(query: String, title: String, artist: String, album: String): Boolean {
        val normalizedQuery = query.trim().lowercase()
        if (normalizedQuery.isEmpty()) return true
        return sequenceOf(title, artist, album).any { field ->
            field.lowercase().contains(normalizedQuery)
        }
    }
}
