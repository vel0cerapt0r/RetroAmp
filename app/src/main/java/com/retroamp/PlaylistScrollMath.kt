package com.retroamp

import kotlin.math.roundToInt

internal object PlaylistScrollMath {
    fun fraction(firstVisibleItemIndex: Int, itemCount: Int): Float {
        if (itemCount <= 1) return 0f
        return (firstVisibleItemIndex.toFloat() / (itemCount - 1)).coerceIn(0f, 1f)
    }

    fun targetIndex(fraction: Float, itemCount: Int): Int {
        if (itemCount <= 1) return 0
        return (fraction.coerceIn(0f, 1f) * (itemCount - 1)).roundToInt()
    }
}
