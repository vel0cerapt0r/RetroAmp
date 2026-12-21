package com.retroamp

internal object SkinBitmapDecodePolicy {
    private const val MAX_DIMENSION = 8_192
    private const val MAX_PIXELS = 1_024L * 1_024L

    fun isSafeToDecode(width: Int, height: Int): Boolean =
        width in 1..MAX_DIMENSION &&
            height in 1..MAX_DIMENSION &&
            width.toLong() * height.toLong() <= MAX_PIXELS
}
