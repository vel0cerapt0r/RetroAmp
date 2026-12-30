package com.retroamp

/**
 * Character cells from the classic Winamp TEXT.BMP bitmap font.
 * Each glyph is 5x6 pixels and the atlas is arranged in three rows.
 */
internal object WinampBitmapFont {
    const val GLYPH_WIDTH = 5
    const val GLYPH_HEIGHT = 6

    private val positions: Map<Char, Pair<Int, Int>> = buildMap {
        ('a'..'z').forEachIndexed { column, character -> put(character, 0 to column) }
        put('"', 0 to 26)
        put('@', 0 to 27)
        put(' ', 0 to 30)

        val rowOne = listOf(
            '0', '1', '2', '3', '4', '5', '6', '7', '8', '9',
            '…', '.', ':', '(', ')', '-', '\'', '!', '_', '+',
            '\\', '/', '[', ']', '^', '&', '%', ',', '=', '$', '#'
        )
        rowOne.forEachIndexed { column, character -> put(character, 1 to column) }

        listOf('Å', 'Ö', 'Ä', '?', '*').forEachIndexed { column, character ->
            put(character, 2 to column)
        }
    }

    fun glyph(character: Char): SpriteRect? {
        val normalized = character.lowercaseChar()
        val (row, column) = positions[normalized] ?: positions[character] ?: return null
        return SpriteRect(
            x = column * GLYPH_WIDTH,
            y = row * GLYPH_HEIGHT,
            width = GLYPH_WIDTH,
            height = GLYPH_HEIGHT
        )
    }

    fun textWidth(text: String): Int = text.length * GLYPH_WIDTH
}
