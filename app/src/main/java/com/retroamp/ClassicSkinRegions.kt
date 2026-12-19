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
    fun hasCompletePlaylistSpriteSheet(width: Int, height: Int): Boolean =
        width >= 280 && height >= 186

    // eqmain.bmp stores a 275x14 titlebar followed by a 275x102 display.
    val equalizerTitlebar = ClassicSkinRegion(0, 0, 275, 14)
    val equalizerBackground = ClassicSkinRegion(0, 14, 275, 102)
    val equalizerPreampTrack = ClassicSkinRegion(21, 38, 14, 63)
    val equalizerBandTracks = listOf(
        ClassicSkinRegion(78, 38, 14, 63),
        ClassicSkinRegion(96, 38, 14, 63),
        ClassicSkinRegion(114, 38, 14, 63),
        ClassicSkinRegion(132, 38, 14, 63),
        ClassicSkinRegion(150, 38, 14, 63),
        ClassicSkinRegion(168, 38, 14, 63),
        ClassicSkinRegion(186, 38, 14, 63),
        ClassicSkinRegion(204, 38, 14, 63),
        ClassicSkinRegion(222, 38, 14, 63),
        ClassicSkinRegion(240, 38, 14, 63)
    )
    val equalizerSliderThumb = ClassicSkinRegion(0, 164, 11, 11)
    val equalizerSliderThumbPressed = ClassicSkinRegion(0, 176, 11, 11)

    // pledit.bmp stores the active playlist titlebar at this sprite-sheet location.
    val playlistTitlebar = ClassicSkinRegion(26, 0, 100, 20)
    val playlistHeaderWidth = 280
    val playlistHeaderHeight = 20
    val playlistTitlebarDisplayX = (playlistHeaderWidth - playlistTitlebar.width) / 2

    // Active playlist frame pieces; these are tiles/sprites, not a single stretched background.
    val playlistTopLeftActive = ClassicSkinRegion(0, 0, 25, 20)
    val playlistTopFillerActive = ClassicSkinRegion(127, 0, 25, 20)
    val playlistTopRightActive = ClassicSkinRegion(153, 0, 25, 20)
    val playlistTopLeftInactive = ClassicSkinRegion(0, 21, 25, 20)
    val playlistTitlebarInactive = ClassicSkinRegion(26, 21, 100, 20)
    val playlistTopFillerInactive = ClassicSkinRegion(127, 21, 25, 20)
    val playlistTopRightInactive = ClassicSkinRegion(153, 21, 25, 20)
    val playlistLeftBorder = ClassicSkinRegion(0, 42, 12, 29)
    val playlistRightFiller = ClassicSkinRegion(31, 42, 5, 29)
    val playlistScrollbarGroove = ClassicSkinRegion(36, 42, 8, 29)
    val playlistRightBorder = ClassicSkinRegion(44, 42, 7, 29)
    val playlistScrollbarThumb = ClassicSkinRegion(52, 53, 8, 18)
    val playlistScrollbarThumbPressed = ClassicSkinRegion(62, 53, 8, 18)
    val playlistRightRailWidth = 20
    val playlistSideRailTileHeight = 29
    val playlistBottomLeft = ClassicSkinRegion(0, 72, 125, 38)
    val playlistBottomRight = ClassicSkinRegion(126, 72, 150, 38)
    val playlistBottomBarWidth = 276
    val playlistBottomBarHeight = 38
    val playlistAddButton = ClassicSkinRegion(14, 80, 22, 18)
    val playlistRemoveButton = ClassicSkinRegion(43, 80, 22, 18)
    val playlistSelectionButton = ClassicSkinRegion(72, 80, 22, 18)
    val playlistMiscButton = ClassicSkinRegion(101, 80, 22, 18)
    val playlistListButton = ClassicSkinRegion(232, 80, 22, 18)
}
