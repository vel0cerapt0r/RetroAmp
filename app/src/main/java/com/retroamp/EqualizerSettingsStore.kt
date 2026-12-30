package com.retroamp

import android.content.Context

class EqualizerSettingsStore(context: Context) {
    private val preferences = context.getSharedPreferences("retroamp_equalizer", Context.MODE_PRIVATE)

    fun load() {
        val stored = preferences.getString(KEY_GAINS, null)
        if (stored != null) {
            val parsed = stored.split(',').mapNotNull { it.toFloatOrNull() }
            if (parsed.size == EqualizerSettings.frequenciesHz.size) {
                EqualizerSettings.setGains(parsed.toFloatArray())
            }
        }
        EqualizerSettings.enabled = preferences.getBoolean(KEY_ENABLED, true)
        EqualizerSettings.preampDb = preferences.getFloat(KEY_PREAMP, 0f)
    }

    fun save() {
        preferences.edit()
            .putString(KEY_GAINS, EqualizerSettings.gains().joinToString(","))
            .putBoolean(KEY_ENABLED, EqualizerSettings.enabled)
            .putFloat(KEY_PREAMP, EqualizerSettings.preampDb)
            .apply()
    }

    private companion object {
        const val KEY_GAINS = "band_gains"
        const val KEY_ENABLED = "enabled"
        const val KEY_PREAMP = "preamp_db"
    }
}
