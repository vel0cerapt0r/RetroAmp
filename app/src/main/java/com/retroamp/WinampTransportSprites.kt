package com.retroamp

data class SpriteRect(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int
) {
    fun fits(bitmapWidth: Int, bitmapHeight: Int): Boolean =
        x >= 0 && y >= 0 && width > 0 && height > 0 &&
            x + width <= bitmapWidth && y + height <= bitmapHeight
}

data class WinampTransportSprite(
    val normalSource: SpriteRect,
    val pressedSource: SpriteRect,
    val target: SpriteRect
)

object WinampTransportSprites {
    val buttons = listOf(
        WinampTransportSprite(SpriteRect(0, 0, 23, 18), SpriteRect(0, 18, 23, 18), SpriteRect(16, 88, 23, 18)),
        WinampTransportSprite(SpriteRect(23, 0, 23, 18), SpriteRect(23, 18, 23, 18), SpriteRect(39, 88, 23, 18)),
        WinampTransportSprite(SpriteRect(46, 0, 23, 18), SpriteRect(46, 18, 23, 18), SpriteRect(62, 88, 23, 18)),
        WinampTransportSprite(SpriteRect(69, 0, 23, 18), SpriteRect(69, 18, 23, 18), SpriteRect(85, 88, 23, 18)),
        WinampTransportSprite(SpriteRect(92, 0, 22, 18), SpriteRect(92, 18, 22, 18), SpriteRect(108, 88, 22, 18))
    )
}
