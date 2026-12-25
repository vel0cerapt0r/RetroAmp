package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class WinampTimeSpritesTest {
    @Test
    fun mapsBitmapDigitsToClassicWinampTimeSlots() {
        val time = WinampMainSprites.time
        assertEquals(
            listOf(
                SpriteRect(0, 0, 9, 13),
                SpriteRect(9, 0, 9, 13),
                SpriteRect(18, 0, 9, 13),
                SpriteRect(27, 0, 9, 13),
                SpriteRect(36, 0, 9, 13),
                SpriteRect(45, 0, 9, 13),
                SpriteRect(54, 9, 9, 13),
                SpriteRect(63, 9, 9, 13),
                SpriteRect(72, 15, 9, 13),
                SpriteRect(81, 18, 9, 13)
            ),
            (0..9).map(time::digitSource)
        )
        assertEquals(
            listOf(
                SpriteRect(48, 26, 9, 13),
                SpriteRect(60, 26, 9, 13),
                SpriteRect(78, 26, 9, 13),
                SpriteRect(90, 26, 9, 13)
            ),
            time.targets
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidDigit() {
        WinampMainSprites.time.digitSource(10)
    }
}
