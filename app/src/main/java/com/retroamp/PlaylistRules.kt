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

    fun <T> currentTrackInQueue(queue: List<T>, currentUri: String?, uriOf: (T) -> String): T? =
        currentUri?.let { uri -> queue.firstOrNull { uriOf(it) == uri } }

    fun <T> moveTrack(tracks: List<T>, fromIndex: Int, toIndex: Int): List<T> {
        if (fromIndex !in tracks.indices || toIndex !in tracks.indices || fromIndex == toIndex) return tracks
        return tracks.toMutableList().also { moved ->
            val track = moved.removeAt(fromIndex)
            moved.add(toIndex, track)
        }
    }

    fun <T> removeTrack(tracks: List<T>, index: Int): List<T> =
        if (index in tracks.indices) tracks.filterIndexed { itemIndex, _ -> itemIndex != index } else tracks

    fun <T> sortTracks(tracks: List<T>, titleOf: (T) -> String): List<T> =
        tracks.sortedBy { titleOf(it).trim().lowercase() }

    fun <T> removeTracks(tracks: List<T>, indices: List<Int>): List<T> {
        val removed = indices.filter { it in tracks.indices }.toSet()
        return tracks.filterIndexed { index, _ -> index !in removed }
    }

    fun toggleSelection(selectedUris: List<String>, uri: String): List<String> =
        if (uri in selectedUris) selectedUris.filterNot { it == uri }
        else selectedUris + uri

    fun selectAll(uris: List<String>): List<String> = uris.distinct()

    fun <T> selectedIndices(tracks: List<T>, selectedUris: List<String>, uriOf: (T) -> String): List<Int> {
        val selected = selectedUris.toSet()
        return tracks.indices.filter { uriOf(tracks[it]) in selected }
    }

    fun removeCollection(collections: List<MusicCollection>, id: String): List<MusicCollection> =
        collections.filterNot { it.id == id && !it.isLibrary }

    fun renameCollection(
        collections: List<MusicCollection>,
        id: String,
        newName: String
    ): List<MusicCollection> {
        val normalized = normalizedName(newName)
        if (!isValidName(normalized)) return collections
        return collections.map { collection ->
            if (collection.id == id && !collection.isLibrary) collection.copy(name = normalized)
            else collection
        }
    }

    fun <T> tracksForCollection(
        collection: MusicCollection,
        available: List<T>,
        uriOf: (T) -> String
    ): List<T> {
        if (collection.isLibrary) return available
        val byUri = available.associateBy(uriOf)
        return collection.trackUris.mapNotNull(byUri::get)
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
