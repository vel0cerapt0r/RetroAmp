package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class WinampTimeSpritesTest {
    @Test
    fun mapsBitmapDigitsToClassicWinampTimeSlots() {
        val time = WinampMainSprites.time
        assertEquals(SpriteRect(0, 0, 9, 13), time.digitSource(0))
        assertEquals(SpriteRect(81, 0, 9, 13), time.digitSource(9))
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
