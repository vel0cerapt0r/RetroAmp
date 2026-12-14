package com.retroamp

data class SkinPalette(
    val background: Int,
    val panel: Int,
    val accent: Int,
    val text: Int,
    val row: Int,
    val muted: Int,
    val display: Int = 0xFF14283F.toInt(),
    val displayText: Int = 0xFF9DE5FF.toInt()
) {
    companion object {
        fun fromHex(
            background: String,
            panel: String,
            accent: String,
            text: String,
            row: String = "#242832",
            muted: String = "#9DA9BA",
            display: String = "#14283F",
            displayText: String = "#9DE5FF"
        ) = SkinPalette(
            parseColor(background),
            parseColor(panel),
            parseColor(accent),
            parseColor(text),
            parseColor(row),
            parseColor(muted),
            parseColor(display),
            parseColor(displayText)
        )

        private fun parseColor(value: String): Int {
            val normalized = value.removePrefix("#")
            require(normalized.matches(Regex("([0-9a-fA-F]{6}|[0-9a-fA-F]{8})"))) {
                "Color must be #RRGGBB or #AARRGGBB"
            }
            val parsed = normalized.toLong(16)
            return if (normalized.length == 6) (0xFF000000L or parsed).toInt() else parsed.toInt()
        }
    }
}

data class SkinDefinition(
    val id: String,
    val name: String,
    val description: String,
    val palette: SkinPalette,
    val imported: Boolean = false
)

object SkinCatalog {
    val builtIns = listOf(
        SkinDefinition(
            "classic-silver", "Classic Silver", "Silver and blue, inspired by classic desktop players",
            SkinPalette.fromHex("#20242B", "#B9C0CA", "#245B89", "#17212C", "#DDE1E7", "#526070", "#102A48", "#A9E8FF")
        ),
        SkinDefinition(
            "dark-retro", "Dark Retro", "Dark graphite with cool blue highlights",
            SkinPalette.fromHex("#0D1117", "#202936", "#67B7FF", "#F0F4F8", "#171F2A", "#91A0B2", "#071B2E", "#8BD5FF")
        ),
        SkinDefinition(
            "neon", "Neon", "Deep violet with electric cyan",
            SkinPalette.fromHex("#100B1D", "#26143B", "#43F5E7", "#FFF4FF", "#1C1230", "#B69BCB", "#190D2B", "#8BFFF3")
        ),
        SkinDefinition(
            "minimal", "Minimal", "Clean light graphite with warm amber",
            SkinPalette.fromHex("#E5E7EB", "#F8FAFC", "#B45309", "#17202A", "#D7DCE3", "#596579", "#243244", "#F8D8A5")
        ),
        SkinDefinition(
            "tube-lamps", "Tube Lamps", "Warm vintage vacuum-tube glow and walnut tones",
            SkinPalette.fromHex("#17100B", "#4A3020", "#FFB347", "#F7E5C8", "#2B1D14", "#C6A27B", "#241307", "#FFD28A")
        )
    )

    fun find(id: String): SkinDefinition? = builtIns.firstOrNull { it.id == id }
}
