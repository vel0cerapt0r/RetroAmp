package com.retroamp

internal object SkinBitmapDecodePolicy {
    private const val MAX_DIMENSION = 8_192
    private const val MAX_PIXELS = 32L * 1024L * 1024L

    fun isSafeToDecode(width: Int, height: Int): Boolean =
        width in 1..MAX_DIMENSION &&
            height in 1..MAX_DIMENSION &&
            width.toLong() * height.toLong() <= MAX_PIXELS
}
