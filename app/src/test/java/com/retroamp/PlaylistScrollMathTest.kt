package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistScrollMathTest {
    @Test fun fractionTracksFirstVisibleItem() {
        assertEquals(0f, PlaylistScrollMath.fraction(0, 20), 0.0001f)
        assertEquals(10f / 19f, PlaylistScrollMath.fraction(10, 20), 0.0001f)
        assertEquals(1f, PlaylistScrollMath.fraction(19, 20), 0.0001f)
    }

    @Test fun fractionHandlesEmptyAndSingleItemLists() {
        assertEquals(0f, PlaylistScrollMath.fraction(0, 0), 0.0001f)
        assertEquals(0f, PlaylistScrollMath.fraction(0, 1), 0.0001f)
    }

    @Test fun targetIndexClampsAndMapsFractionToList() {
        assertEquals(0, PlaylistScrollMath.targetIndex(-1f, 20))
        assertEquals(10, PlaylistScrollMath.targetIndex(0.5f, 20))
        assertEquals(19, PlaylistScrollMath.targetIndex(2f, 20))
        assertEquals(0, PlaylistScrollMath.targetIndex(0.8f, 0))
    }
}
