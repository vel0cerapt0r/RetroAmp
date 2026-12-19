package com.retroamp

import android.content.Context
import java.util.Base64

data class PlaylistQueueSnapshot(val trackUris: List<String>) {
    fun normalized() = copy(trackUris = trackUris.map(String::trim).filter(String::isNotEmpty).distinct())

    fun encode(): String = normalized().trackUris
        .joinToString(".") { Base64.getUrlEncoder().withoutPadding().encodeToString(it.toByteArray(Charsets.UTF_8)) }

    companion object {
        fun decode(encoded: String?): PlaylistQueueSnapshot? {
            if (encoded == null) return null
            val uris = if (encoded.isEmpty()) emptyList() else encoded.split('.').mapNotNull { item ->
                runCatching { String(Base64.getUrlDecoder().decode(item), Charsets.UTF_8) }.getOrNull()
            }
            return PlaylistQueueSnapshot(uris).normalized()
        }
    }
}

class PlaylistQueueStore(context: Context) {
    private val preferences = context.getSharedPreferences("retroamp_queue", Context.MODE_PRIVATE)

    fun load(): PlaylistQueueSnapshot? =
        PlaylistQueueSnapshot.decode(preferences.getString(KEY_URIS, null))

    fun save(tracks: List<Track>) {
        saveUris(tracks.map { it.uri.toString() })
    }

    fun saveUris(uris: List<String>) {
        preferences.edit().putString(KEY_URIS, PlaylistQueueSnapshot(uris).encode()).apply()
    }

    private companion object {
        const val KEY_URIS = "track_uris"
    }
}
