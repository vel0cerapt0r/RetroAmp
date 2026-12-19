package com.retroamp

internal data class ClassicSkinRegion(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int
) {
    fun fits(bitmapWidth: Int, bitmapHeight: Int): Boolean =
        x >= 0 && y >= 0 && width > 0 && height > 0 &&
            x + width <= bitmapWidth && y + height <= bitmapHeight
}

internal object ClassicSkinRegions {
    // The first 275x116 pixels of eqmain.bmp are the equalizer window background.
    val equalizerBackground = ClassicSkinRegion(0, 0, 275, 116)

    // pledit.bmp stores the active playlist titlebar at this sprite-sheet location.
    val playlistTitlebar = ClassicSkinRegion(26, 0, 100, 20)
}
