package com.retroamp

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpriteRectTest {
    @Test
    fun acceptsRegionsWhollyInsideBitmapBounds() {
        assertTrue(SpriteRect(0, 0, 9, 9).fits(9, 9))
        assertTrue(SpriteRect(3, 4, 5, 6).fits(8, 10))
    }

    @Test
    fun rejectsNegativeEmptyAndOutOfBoundsRegions() {
        assertFalse(SpriteRect(-1, 0, 1, 1).fits(10, 10))
        assertFalse(SpriteRect(0, -1, 1, 1).fits(10, 10))
        assertFalse(SpriteRect(0, 0, 0, 1).fits(10, 10))
        assertFalse(SpriteRect(9, 0, 2, 1).fits(10, 10))
        assertFalse(SpriteRect(0, 9, 1, 2).fits(10, 10))
    }
}
