package com.retroamp

/** Winamp VISCOLOR.TXT analyzer and oscilloscope palette. */
internal object SkinVisualColors {
    val defaults: List<Int> = listOf(
        rgb(0, 0, 0), rgb(24, 33, 41),
        rgb(239, 49, 16), rgb(206, 41, 16), rgb(214, 90, 0), rgb(214, 102, 0),
        rgb(214, 115, 0), rgb(198, 123, 8), rgb(222, 165, 24), rgb(214, 181, 33),
        rgb(189, 222, 41), rgb(148, 222, 33), rgb(41, 206, 16), rgb(50, 190, 16),
        rgb(57, 181, 16), rgb(49, 156, 8), rgb(41, 148, 0), rgb(24, 132, 8),
        rgb(255, 255, 255), rgb(214, 214, 222), rgb(181, 189, 189),
        rgb(160, 170, 175), rgb(148, 156, 165), rgb(150, 150, 150)
    )

    fun parse(bytes: ByteArray): List<Int>? {
        val colors = bytes.toString(Charsets.UTF_8)
            .lineSequence()
            .mapNotNull { rawLine ->
                val line = rawLine.substringBefore("//").substringBefore(';').trim()
                if (line.isBlank()) return@mapNotNull null
                val values = line.split(',').mapNotNull { it.trim().toIntOrNull() }
                if (values.size < 3) return@mapNotNull null
                rgb(values[0], values[1], values[2])
            }
            .toList()
        return colors.takeIf { it.size >= 24 }?.take(24)
    }

    private fun rgb(red: Int, green: Int, blue: Int): Int =
        (0xFF shl 24) or
            (red.coerceIn(0, 255) shl 16) or
            (green.coerceIn(0, 255) shl 8) or
            blue.coerceIn(0, 255)
}
