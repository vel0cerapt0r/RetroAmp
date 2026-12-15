package com.retroamp

data class WinampToggleSprite(
    val offSource: SpriteRect,
    val pressedOffSource: SpriteRect,
    val onSource: SpriteRect,
    val pressedOnSource: SpriteRect,
    val target: SpriteRect
) {
    fun source(enabled: Boolean, pressed: Boolean = false): SpriteRect = when {
        enabled && pressed -> pressedOnSource
        enabled -> onSource
        pressed -> pressedOffSource
        else -> offSource
    }
}

object WinampToggleSprites {
    val repeat = WinampToggleSprite(
        SpriteRect(0, 0, 28, 15),
        SpriteRect(0, 15, 28, 15),
        SpriteRect(0, 30, 28, 15),
        SpriteRect(0, 45, 28, 15),
        SpriteRect(211, 89, 27, 15)
    )
    val shuffle = WinampToggleSprite(
        SpriteRect(28, 0, 47, 15),
        SpriteRect(28, 15, 47, 15),
        SpriteRect(28, 30, 47, 15),
        SpriteRect(28, 45, 47, 15),
        SpriteRect(164, 89, 47, 15)
    )
    val equalizer = WinampToggleSprite(
        SpriteRect(0, 61, 23, 12),
        SpriteRect(46, 61, 23, 12),
        SpriteRect(0, 73, 23, 12),
        SpriteRect(46, 73, 23, 12),
        SpriteRect(219, 58, 23, 12)
    )
    val playlist = WinampToggleSprite(
        SpriteRect(23, 61, 23, 12),
        SpriteRect(69, 61, 23, 12),
        SpriteRect(23, 73, 23, 12),
        SpriteRect(69, 73, 23, 12),
        SpriteRect(242, 58, 23, 12)
    )
}
