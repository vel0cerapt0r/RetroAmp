package com.retroamp

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

class MusicCollectionStore(context: Context) {
    private val prefs = context.getSharedPreferences("retroamp_collections", Context.MODE_PRIVATE)

    fun all(): List<MusicCollection> = read()

    fun remove(id: String): Boolean {
        val current = read()
        val updated = PlaylistRules.removeCollection(current, id)
        if (updated.size == current.size) return false
        save(updated)
        return true
    }

    fun rename(id: String, newName: String): Boolean {
        val current = read()
        val updated = PlaylistRules.renameCollection(current, id, newName)
        if (updated == current) return false
        save(updated)
        return true
    }

    fun create(name: String, tracks: List<Track>, isLibrary: Boolean): MusicCollection {
        val collection = PlaylistRules.createCollection(name, tracks, isLibrary)
        save(read() + collection)
        return collection
    }

    fun tracks(collection: MusicCollection, available: List<Track>): List<Track> {
        val byUri = available.associateBy { it.uri.toString() }
        return collection.trackUris.mapNotNull(byUri::get)
    }

    private fun read(): List<MusicCollection> = runCatching {
        val array = JSONArray(prefs.getString(KEY_COLLECTIONS, "[]") ?: "[]")
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val uris = item.optJSONArray("tracks") ?: JSONArray()
            MusicCollection(
                id = item.getString("id"),
                name = item.getString("name"),
                trackUris = (0 until uris.length()).map { uris.getString(it) },
                isLibrary = item.optBoolean("library", false)
            )
        }
    }.getOrDefault(emptyList())

    private fun save(collections: List<MusicCollection>) {
        val array = JSONArray()
        collections.forEach { collection ->
            val uris = JSONArray()
            collection.trackUris.forEach(uris::put)
            array.put(JSONObject()
                .put("id", collection.id)
                .put("name", collection.name)
                .put("library", collection.isLibrary)
                .put("tracks", uris))
        }
        prefs.edit().putString(KEY_COLLECTIONS, array.toString()).apply()
    }

    companion object {
        private const val KEY_COLLECTIONS = "saved_collections"
    }
}
