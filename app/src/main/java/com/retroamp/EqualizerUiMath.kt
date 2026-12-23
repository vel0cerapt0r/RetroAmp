package com.retroamp

internal object EqualizerUiMath {
    const val MIN_GAIN_DB = -12f
    const val MAX_GAIN_DB = 12f
    private const val RANGE_DB = MAX_GAIN_DB - MIN_GAIN_DB

    fun levelFraction(gainDb: Float): Float =
        ((gainDb.coerceIn(MIN_GAIN_DB, MAX_GAIN_DB) - MIN_GAIN_DB) / RANGE_DB)

    fun gainAfterDrag(
        currentGainDb: Float,
        dragDeltaY: Float,
        trackHeightPx: Float,
        thumbHeightPx: Float = 0f
    ): Float {
        val travelHeight = trackHeightPx - thumbHeightPx.coerceAtLeast(0f)
        if (travelHeight <= 0f || !travelHeight.isFinite() || !dragDeltaY.isFinite()) {
            return currentGainDb.coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
        }
        return (currentGainDb - dragDeltaY / travelHeight * RANGE_DB)
            .coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
    }

    fun curvePositions(gains: List<Float>): List<Float> =
        gains.map { 1f - levelFraction(it) }

    fun gainAtPosition(
        positionY: Float,
        trackHeightPx: Float,
        thumbHeightPx: Float = 0f
    ): Float {
        val travelHeight = trackHeightPx - thumbHeightPx.coerceAtLeast(0f)
        if (travelHeight <= 0f || !travelHeight.isFinite() || !positionY.isFinite()) return 0f
        val thumbRadius = thumbHeightPx.coerceAtLeast(0f) / 2f
        val travelPosition = (positionY - thumbRadius).coerceIn(0f, travelHeight)
        return (MAX_GAIN_DB - travelPosition / travelHeight * RANGE_DB)
            .coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
    }
}
