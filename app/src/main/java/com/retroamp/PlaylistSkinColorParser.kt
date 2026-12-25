package com.retroamp

internal data class PlaylistSkinColors(
    val normalText: Int = 0xFF00FF00.toInt(),
    val currentText: Int = 0xFFFFFFFF.toInt(),
    val normalBackground: Int = 0xFF000000.toInt(),
    val selectedBackground: Int = 0xFF0000C6.toInt(),
    val fontName: String = "Arial"
)

/** Reads the text palette and font declaration from Winamp PLEDIT.TXT. */
internal object PlaylistSkinColorParser {
    fun parse(bytes: ByteArray): PlaylistSkinColors =
        parse(bytes.toString(Charsets.UTF_8))

    fun parse(text: String): PlaylistSkinColors {
        var normalText: Int? = null
        var currentText: Int? = null
        var normalBackground: Int? = null
        var selectedBackground: Int? = null
        var fontName: String? = null

        text.lineSequence().forEach { rawLine ->
            val line = rawLine.substringBefore(';').substringBefore("//").trim()
            if (line.isBlank() || line.startsWith('[')) return@forEach
            val separator = line.indexOf('=')
            if (separator <= 0) return@forEach
            val key = line.substring(0, separator).trim().lowercase()
            val value = line.substring(separator + 1).trim()
            when (key) {
                "normal" -> normalText = parseColor(value)
                "current" -> currentText = parseColor(value)
                "normalbg" -> normalBackground = parseColor(value)
                "selectedbg" -> selectedBackground = parseColor(value)
                "font" -> fontName = value.takeIf { it.isNotBlank() }?.take(64)
            }
        }

        return PlaylistSkinColors(
            normalText = normalText ?: PlaylistSkinColors().normalText,
            currentText = currentText ?: PlaylistSkinColors().currentText,
            normalBackground = normalBackground ?: PlaylistSkinColors().normalBackground,
            selectedBackground = selectedBackground ?: PlaylistSkinColors().selectedBackground,
            fontName = fontName ?: "Arial"
        )
    }

    private fun parseColor(value: String): Int? {
        val hex = value.removePrefix("#").removePrefix("0x").removePrefix("0X")
        if (hex.length != 6) return null
        val rgb = hex.toLongOrNull(16)?.toInt() ?: return null
        return (0xFF shl 24) or rgb
    }
}
