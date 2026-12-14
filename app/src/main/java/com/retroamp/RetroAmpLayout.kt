package com.retroamp

enum class RetroAmpLayoutMode { PORTRAIT, LANDSCAPE }

object RetroAmpLayout {
    fun mode(widthDp: Float, heightDp: Float): RetroAmpLayoutMode =
        if (widthDp >= 600f && widthDp > heightDp) RetroAmpLayoutMode.LANDSCAPE
        else RetroAmpLayoutMode.PORTRAIT
}
