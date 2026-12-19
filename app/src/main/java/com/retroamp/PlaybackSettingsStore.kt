package com.retroamp

import android.content.Context

data class PlaybackSettings(
    val volume: Float = 1f,
    val balance: Float = 0f,
    val shuffleEnabled: Boolean = false,
    val repeatEnabled: Boolean = false
) {
    fun normalized() = copy(
        volume = volume.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 1f,
        balance = balance.takeIf { it.isFinite() }?.coerceIn(-1f, 1f) ?: 0f
    )
}

class PlaybackSettingsStore(context: Context) {
    private val preferences = context.getSharedPreferences("retroamp_playback", Context.MODE_PRIVATE)

    fun load(): PlaybackSettings = PlaybackSettings(
        volume = preferences.getFloat(KEY_VOLUME, 1f),
        balance = preferences.getFloat(KEY_BALANCE, 0f),
        shuffleEnabled = preferences.getBoolean(KEY_SHUFFLE, false),
        repeatEnabled = preferences.getBoolean(KEY_REPEAT, false)
    ).normalized()

    fun save(settings: PlaybackSettings) {
        val safe = settings.normalized()
        preferences.edit()
            .putFloat(KEY_VOLUME, safe.volume)
            .putFloat(KEY_BALANCE, safe.balance)
            .putBoolean(KEY_SHUFFLE, safe.shuffleEnabled)
            .putBoolean(KEY_REPEAT, safe.repeatEnabled)
            .apply()
    }

    private companion object {
        const val KEY_VOLUME = "volume"
        const val KEY_BALANCE = "balance"
        const val KEY_SHUFFLE = "shuffle"
        const val KEY_REPEAT = "repeat"
    }
}
