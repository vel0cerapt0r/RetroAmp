package com.retroamp

/**
 * A classic Winamp 2.x equalizer preset.
 *
 * The source values are the original 0..63 Winamp EQF steps. Each step is
 * 0.375 dB and step 33 is the neutral position.
 */
internal data class EqualizerPreset(
    val name: String,
    val bandGainsDb: List<Float>,
    val preampDb: Float
)

internal object EqualizerPresets {
    private const val DB_PER_EQF_STEP = 0.375f
    private const val NEUTRAL_EQF_STEP = 33

    private fun preset(name: String, vararg bands: Int): EqualizerPreset {
        require(bands.size == EqualizerSettings.frequenciesHz.size)
        return EqualizerPreset(
            name = name,
            bandGainsDb = bands.map { ((it - NEUTRAL_EQF_STEP) * DB_PER_EQF_STEP).coerceIn(-12f, 12f) },
            preampDb = 0f
        )
    }

    /** The 17 original Winamp 2.x factory presets plus a neutral Flat preset. */
    val all: List<EqualizerPreset> = listOf(
        preset("Classical", 33, 33, 33, 33, 33, 33, 20, 20, 20, 16),
        preset("Club", 33, 33, 38, 42, 42, 42, 38, 33, 33, 33),
        preset("Dance", 48, 44, 36, 32, 32, 22, 20, 20, 32, 32),
        preset("Flat", 33, 33, 33, 33, 33, 33, 33, 33, 33, 33),
        preset("Laptop speakers/headphones", 40, 50, 41, 26, 28, 35, 40, 48, 53, 56),
        preset("Large hall", 49, 49, 42, 42, 33, 24, 24, 24, 33, 33),
        preset("Party", 44, 44, 33, 33, 33, 33, 33, 33, 44, 44),
        preset("Pop", 29, 40, 44, 45, 41, 30, 28, 28, 29, 29),
        preset("Reggae", 33, 33, 31, 22, 33, 43, 43, 33, 33, 33),
        preset("Rock", 45, 40, 23, 19, 26, 39, 47, 50, 50, 50),
        preset("Soft", 40, 35, 30, 28, 30, 39, 46, 48, 50, 52),
        preset("Ska", 28, 24, 25, 31, 39, 42, 47, 48, 50, 48),
        preset("Full Bass", 48, 48, 48, 42, 35, 25, 18, 15, 14, 14),
        preset("Soft Rock", 39, 39, 36, 31, 25, 23, 26, 31, 37, 47),
        preset("Full Treble", 16, 16, 16, 25, 37, 50, 58, 58, 58, 60),
        preset("Full Bass & Treble", 44, 42, 33, 20, 24, 35, 46, 50, 52, 52),
        preset("Live", 24, 33, 39, 41, 42, 42, 39, 37, 37, 36),
        preset("Techno", 45, 42, 33, 23, 24, 33, 45, 48, 48, 47)
    )

    fun find(name: String): EqualizerPreset? =
        all.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }

    fun match(gains: List<Float>, preampDb: Float): EqualizerPreset? =
        all.firstOrNull { preset ->
            gains.size == preset.bandGainsDb.size &&
                gains.indices.all { kotlin.math.abs(gains[it] - preset.bandGainsDb[it]) < 0.01f } &&
                kotlin.math.abs(preampDb - preset.preampDb) < 0.01f
        }
}
