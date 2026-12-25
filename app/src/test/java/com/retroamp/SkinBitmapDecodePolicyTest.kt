package com.retroamp

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkinBitmapDecodePolicyTest {
    @Test
    fun acceptsNormalClassicSkinDimensions() {
        assertTrue(SkinBitmapDecodePolicy.isSafeToDecode(275, 116))
        assertTrue(SkinBitmapDecodePolicy.isSafeToDecode(280, 186))
    }

    @Test
    fun rejectsEmptyOrNegativeDimensions() {
        assertFalse(SkinBitmapDecodePolicy.isSafeToDecode(0, 116))
        assertFalse(SkinBitmapDecodePolicy.isSafeToDecode(275, 0))
        assertFalse(SkinBitmapDecodePolicy.isSafeToDecode(-1, 116))
        assertFalse(SkinBitmapDecodePolicy.isSafeToDecode(275, -1))
    }

    @Test
    fun rejectsDimensionsAboveMaximum() {
        assertFalse(SkinBitmapDecodePolicy.isSafeToDecode(8_193, 1))
        assertFalse(SkinBitmapDecodePolicy.isSafeToDecode(1, 8_193))
    }

    @Test
    fun rejectsImagesAbovePixelBudgetWithoutIntegerOverflow() {
        assertFalse(SkinBitmapDecodePolicy.isSafeToDecode(8_192, 8_192))
        assertFalse(SkinBitmapDecodePolicy.isSafeToDecode(Int.MAX_VALUE, Int.MAX_VALUE))
        assertFalse(SkinBitmapDecodePolicy.isSafeToDecode(1_025, 1_024))
        assertTrue(SkinBitmapDecodePolicy.isSafeToDecode(1_024, 1_024))
        assertTrue(SkinBitmapDecodePolicy.isSafeToDecode(8_192, 128))
    }
}
