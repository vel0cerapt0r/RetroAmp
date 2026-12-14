package com.retroamp

import android.content.Context
import android.net.Uri
import org.json.JSONArray

class MusicSourceStore(context: Context) {
    private val prefs = context.getSharedPreferences("retroamp_music_sources", Context.MODE_PRIVATE)

    fun addFolder(uri: Uri) {
        prefs.edit().putString(KEY_FOLDERS, addUnique(read(KEY_FOLDERS), listOf(uri.toString())).toJson()).apply()
    }

    fun addFiles(uris: List<Uri>) {
        prefs.edit().putString(KEY_FILES, addUnique(read(KEY_FILES), uris.map { it.toString() }).toJson()).apply()
    }

    fun folders(): List<Uri> = read(KEY_FOLDERS).mapNotNull { runCatching { Uri.parse(it) }.getOrNull() }
    fun files(): List<Uri> = read(KEY_FILES).mapNotNull { runCatching { Uri.parse(it) }.getOrNull() }

    private fun read(key: String): List<String> = runCatching {
        val array = JSONArray(prefs.getString(key, "[]") ?: "[]")
        (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }
    }.getOrDefault(emptyList())

    private fun addUnique(old: List<String>, incoming: List<String>): List<String> =
        (old + incoming).distinct()

    private fun List<String>.toJson(): String = JSONArray().also { array ->
        forEach(array::put)
    }.toString()

    companion object {
        private const val KEY_FOLDERS = "folder_uris"
        private const val KEY_FILES = "file_uris"
    }
}
