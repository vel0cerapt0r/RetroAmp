package com.retroamp

internal object EqualizerUiMath {
    const val MIN_GAIN_DB = -12f
    const val MAX_GAIN_DB = 12f
    private const val RANGE_DB = MAX_GAIN_DB - MIN_GAIN_DB

    fun levelFraction(gainDb: Float): Float =
        ((gainDb.coerceIn(MIN_GAIN_DB, MAX_GAIN_DB) - MIN_GAIN_DB) / RANGE_DB)

    fun gainAfterDrag(currentGainDb: Float, dragDeltaY: Float, trackHeightPx: Float): Float {
        if (trackHeightPx <= 0f || !trackHeightPx.isFinite()) {
            return currentGainDb.coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
        }
        return (currentGainDb - dragDeltaY / trackHeightPx * RANGE_DB)
            .coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
    }

    fun curvePositions(gains: List<Float>): List<Float> =
        gains.map { 1f - levelFraction(it) }

    fun gainAtPosition(positionY: Float, trackHeightPx: Float): Float {
        if (trackHeightPx <= 0f || !trackHeightPx.isFinite() || !positionY.isFinite()) return 0f
        return (MAX_GAIN_DB - positionY.coerceIn(0f, trackHeightPx) / trackHeightPx * RANGE_DB)
            .coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
    }
}
