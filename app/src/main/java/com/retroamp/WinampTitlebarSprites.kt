package com.retroamp

/** Sprite atlas coordinates from the classic Winamp TITLEBAR.BMP sheet. */
internal object WinampTitlebarSprites {
    val selectedBackground = SpriteRect(27, 0, 275, 14)
    val inactiveBackground = SpriteRect(27, 15, 275, 14)
    val options = SpriteRect(0, 0, 9, 9)
    val optionsPressed = SpriteRect(0, 9, 9, 9)
    val minimize = SpriteRect(9, 0, 9, 9)
    val minimizePressed = SpriteRect(9, 9, 9, 9)
    val shade = SpriteRect(0, 18, 9, 9)
    val shadePressed = SpriteRect(9, 18, 9, 9)
    val close = SpriteRect(18, 0, 9, 9)
    val closePressed = SpriteRect(18, 9, 9, 9)

    val targets = listOf(
        SpriteRect(6, 3, 9, 9),
        SpriteRect(244, 3, 9, 9),
        SpriteRect(254, 3, 9, 9),
        SpriteRect(264, 3, 9, 9)
    )
}
