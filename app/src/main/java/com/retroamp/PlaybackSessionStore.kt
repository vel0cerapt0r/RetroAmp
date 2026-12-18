package com.retroamp

import android.content.Context

data class PlaybackSessionSnapshot(
    val mediaUri: String?,
    val positionMs: Long,
    val wasPlaying: Boolean
) {
    fun normalized() = copy(
        mediaUri = mediaUri?.takeIf { it.isNotBlank() },
        positionMs = positionMs.coerceAtLeast(0L),
        wasPlaying = wasPlaying && !mediaUri.isNullOrBlank()
    )
}

class PlaybackSessionStore(context: Context) {
    private val preferences = context.getSharedPreferences("retroamp_session", Context.MODE_PRIVATE)

    fun load(): PlaybackSessionSnapshot = PlaybackSessionSnapshot(
        mediaUri = preferences.getString(KEY_URI, null),
        positionMs = preferences.getLong(KEY_POSITION, 0L),
        wasPlaying = preferences.getBoolean(KEY_PLAYING, false)
    ).normalized()

    fun clear() {
        preferences.edit().remove(KEY_URI).remove(KEY_POSITION).remove(KEY_PLAYING).apply()
    }

    fun save(snapshot: PlaybackSessionSnapshot) {
        val safe = snapshot.normalized()
        preferences.edit()
            .putString(KEY_URI, safe.mediaUri)
            .putLong(KEY_POSITION, safe.positionMs)
            .putBoolean(KEY_PLAYING, safe.wasPlaying)
            .apply()
    }

    private companion object {
        const val KEY_URI = "media_uri"
        const val KEY_POSITION = "position_ms"
        const val KEY_PLAYING = "was_playing"
    }
}
