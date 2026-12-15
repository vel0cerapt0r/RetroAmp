package com.retroamp

import kotlin.math.roundToInt

data class WinampPositionSprites(
    val trackSource: SpriteRect,
    val thumbSource: SpriteRect,
    val pressedThumbSource: SpriteRect,
    val target: SpriteRect
) {
    fun thumbLeft(progress: Float): Int {
        val travel = (target.width - thumbSource.width).coerceAtLeast(0)
        return (progress.coerceIn(0f, 1f) * travel).roundToInt()
    }
}

object WinampMainSprites {
    val position = WinampPositionSprites(
        trackSource = SpriteRect(0, 0, 248, 10),
        thumbSource = SpriteRect(248, 0, 29, 10),
        pressedThumbSource = SpriteRect(278, 0, 29, 10),
        target = SpriteRect(16, 72, 248, 10)
    )
}
