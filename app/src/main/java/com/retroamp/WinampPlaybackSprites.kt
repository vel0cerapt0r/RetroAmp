package com.retroamp

/**
 * Source rectangles in the original 42x9 Winamp 2.x PLAYPAUS.BMP atlas.
 * The blank area between the stop indicator and loaded/buffering columns is intentional.
 */
internal object WinampPlaybackSprites {
    const val mainIndicatorOffsetX = 26f
    const val mainIndicatorOffsetY = 28f
    const val loadedIndicatorOffsetX = 24f

    val playing = SpriteRect(0, 0, 9, 9)
    val paused = SpriteRect(9, 0, 9, 9)
    val stopped = SpriteRect(18, 0, 9, 9)
    val none = SpriteRect(27, 0, 2, 9)
    val blank = SpriteRect(29, 0, 7, 9)
    val loaded = SpriteRect(36, 0, 3, 9)
    val buffering = SpriteRect(39, 0, 3, 9)
}
