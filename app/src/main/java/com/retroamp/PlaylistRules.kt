package com.retroamp

import java.util.UUID

data class MusicCollection(
    val id: String,
    val name: String,
    val trackUris: List<String>,
    val isLibrary: Boolean
)

object PlaylistRules {
    fun normalizedName(name: String): String = name.trim().take(48)
    fun isValidName(name: String): Boolean = normalizedName(name).isNotBlank()

    fun appendUnique(existing: List<Track>, incoming: List<Track>): List<Track> {
        val known = existing.map { it.uri.toString() }.toMutableSet()
        return existing + incoming.filter { known.add(it.uri.toString()) }
    }

    fun createCollection(name: String, tracks: List<Track>, isLibrary: Boolean = false): MusicCollection {
        require(isValidName(name)) { "Collection name cannot be empty" }
        return MusicCollection(
            id = UUID.randomUUID().toString(),
            name = normalizedName(name),
            trackUris = tracks.map { it.uri.toString() }.distinct(),
            isLibrary = isLibrary
        )
    }
}
