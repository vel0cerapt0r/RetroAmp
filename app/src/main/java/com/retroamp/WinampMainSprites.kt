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

data class WinampVolumeSprites(
    val thumbSource: SpriteRect,
    val pressedThumbSource: SpriteRect,
    val target: SpriteRect
) {
    fun frameSource(volume: Float): SpriteRect {
        val frame = (volume.coerceIn(0f, 1f) * 27f).roundToInt()
        return SpriteRect(0, frame * 15, 68, 13)
    }

    fun thumbLeft(volume: Float): Int {
        val travel = (target.width - thumbSource.width).coerceAtLeast(0)
        return (volume.coerceIn(0f, 1f) * travel).roundToInt()
    }
}

object WinampMainSprites {
    val position = WinampPositionSprites(
        trackSource = SpriteRect(0, 0, 248, 10),
        thumbSource = SpriteRect(248, 0, 29, 10),
        pressedThumbSource = SpriteRect(278, 0, 29, 10),
        target = SpriteRect(16, 72, 248, 10)
    )
    val volume = WinampVolumeSprites(
        thumbSource = SpriteRect(15, 422, 14, 11),
        pressedThumbSource = SpriteRect(0, 422, 14, 11),
        target = SpriteRect(107, 57, 68, 13)
    )
}
