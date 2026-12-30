package com.retroamp

data class WinampTimeDisplay(
    val digits: List<Int>,
    val negative: Boolean
) {
    val text: String
        get() = digits.take(2).joinToString("") + ":" + digits.drop(2).joinToString("")

    val label: String
        get() = if (negative) "-$text" else text
    companion object {
        fun isVisible(playing: Boolean, paused: Boolean): Boolean = playing || paused

        fun from(positionMs: Long, durationMs: Long, remaining: Boolean): WinampTimeDisplay {
            val positionSeconds = (positionMs.coerceAtLeast(0L) / 1_000L)
            val hasDuration = durationMs > 0L
            val seconds = if (remaining && hasDuration) {
                ((durationMs / 1_000L) - positionSeconds).coerceAtLeast(0L)
            } else {
                positionSeconds
            }
            val displaySeconds = seconds.coerceAtMost(99L * 60L + 59L)
            val minutes = (displaySeconds / 60L).toInt()
            val remainder = (displaySeconds % 60L).toInt()
            return WinampTimeDisplay(
                digits = listOf(minutes / 10, minutes % 10, remainder / 10, remainder % 10),
                negative = remaining && hasDuration
            )
        }
    }
}
