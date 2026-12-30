package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class WinampTitlebarSpritesTest {
    @Test
    fun mapsSelectedAndInactiveTitlebarBackgrounds() {
        assertEquals(SpriteRect(27, 0, 275, 14), WinampTitlebarSprites.selectedBackground)
        assertEquals(SpriteRect(27, 15, 275, 14), WinampTitlebarSprites.inactiveBackground)
    }

    @Test
    fun mapsAllFourTitlebarButtonsAndTheirHitTargets() {
        assertEquals(SpriteRect(0, 0, 9, 9), WinampTitlebarSprites.options)
        assertEquals(SpriteRect(9, 0, 9, 9), WinampTitlebarSprites.minimize)
        assertEquals(SpriteRect(0, 18, 9, 9), WinampTitlebarSprites.shade)
        assertEquals(SpriteRect(18, 0, 9, 9), WinampTitlebarSprites.close)
        assertEquals(
            listOf(
                SpriteRect(6, 3, 9, 9),
                SpriteRect(244, 3, 9, 9),
                SpriteRect(254, 3, 9, 9),
                SpriteRect(264, 3, 9, 9)
            ),
            WinampTitlebarSprites.targets
        )
    }
}
