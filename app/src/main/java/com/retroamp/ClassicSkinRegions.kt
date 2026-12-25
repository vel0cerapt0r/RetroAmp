package com.retroamp

import kotlin.math.roundToInt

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

    // Winamp 2.x EQMAIN is a sprite atlas: the complete 275x116 window is at
    // the top, title bars and controls are below it, and slider tracks are a
    // 14-column x 2-row state atlas.
    val equalizerBackground = ClassicSkinRegion(0, 0, 275, 116)
    val equalizerTitlebar = ClassicSkinRegion(0, 149, 275, 14)
    val equalizerTitlebarSelected = ClassicSkinRegion(0, 134, 275, 14)
    val equalizerSliderSpriteSheet = ClassicSkinRegion(13, 164, 209, 129)
    val equalizerSliderThumb = ClassicSkinRegion(0, 164, 11, 11)
    val equalizerSliderThumbPressed = ClassicSkinRegion(0, 176, 11, 11)
    val equalizerOnButton = ClassicSkinRegion(10, 119, 26, 12)
    val equalizerOnButtonSelected = ClassicSkinRegion(69, 119, 26, 12)
    val equalizerOnButtonPressed = ClassicSkinRegion(128, 119, 26, 12)
    val equalizerOnButtonSelectedPressed = ClassicSkinRegion(187, 119, 26, 12)
    val equalizerAutoButton = ClassicSkinRegion(36, 119, 32, 12)
    val equalizerPresetsButton = ClassicSkinRegion(224, 164, 44, 12)
    val equalizerPresetsButtonPressed = ClassicSkinRegion(224, 176, 44, 12)
    val equalizerGraphBackground = ClassicSkinRegion(0, 294, 113, 19)
    val equalizerGraphLineColors = ClassicSkinRegion(115, 294, 1, 19)
    val equalizerBandPositions = listOf(
        78, 96, 114, 132, 150, 168, 186, 204, 222, 240
    )

    fun equalizerTrack(gainDb: Float): ClassicSkinRegion {
        val value = (EqualizerUiMath.levelFraction(gainDb) * 100f).roundToInt()
        val frame = (value / 100f * 27f).roundToInt()
        return ClassicSkinRegion(
            x = 13 + (frame % 14) * 15,
            y = 164 + (frame / 14) * 65,
            width = 14,
            height = 63
        )
    }

    // pledit.bmp stores the active playlist titlebar at this sprite-sheet location.
    val playlistTitlebar = ClassicSkinRegion(26, 0, 100, 20)
    val playlistHeaderWidth = 280
    val playlistHeaderHeight = 20
    fun playlistScaleForWidth(widthDp: Float): Float = (widthDp / (playlistHeaderWidth + 4f)).coerceAtLeast(0.5f)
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
    // PLEDIT.BMP button sprites from the original Winamp 2.x atlas.
    val playlistAddButton = ClassicSkinRegion(0, 149, 22, 18)
    val playlistAddButtonPressed = ClassicSkinRegion(23, 149, 22, 18)
    val playlistRemoveButton = ClassicSkinRegion(54, 149, 22, 18)
    val playlistRemoveButtonPressed = ClassicSkinRegion(77, 149, 22, 18)
    val playlistSelectionButton = ClassicSkinRegion(104, 149, 22, 18)
    val playlistSelectionButtonPressed = ClassicSkinRegion(127, 149, 22, 18)
    val playlistMiscButton = ClassicSkinRegion(154, 149, 22, 18)
    val playlistMiscButtonPressed = ClassicSkinRegion(177, 149, 22, 18)
    val playlistSortButton = ClassicSkinRegion(154, 111, 22, 18)
    val playlistSortButtonPressed = ClassicSkinRegion(177, 111, 22, 18)
    val playlistListButton = ClassicSkinRegion(232, 80, 22, 18)
}
