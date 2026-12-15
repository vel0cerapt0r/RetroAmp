package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SkinAssetPathsTest {
    @Test fun resolvesBuiltInMainArtwork() {
        assertEquals("skins/classic-silver/main.bmp", SkinAssetPaths.builtInPath("classic-silver", "main.bmp"))
    }
    @Test fun rejectsUnknownSkinsAndAssets() {
        assertNull(SkinAssetPaths.builtInPath("dark-retro", "main.bmp"))
        assertNull(SkinAssetPaths.builtInPath("classic-silver", "unknown.bmp"))
    }
}
