package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class RetroAmpLayoutTest {
    @Test
    fun phonePortraitUsesBottomWindowSwitcher() {
        assertEquals(RetroAmpLayoutMode.PORTRAIT, RetroAmpLayout.mode(393f, 873f))
    }

    @Test
    fun phoneLandscapeUsesDesktopWindowArrangement() {
        assertEquals(RetroAmpLayoutMode.LANDSCAPE, RetroAmpLayout.mode(873f, 393f))
    }

    @Test
    fun wideTabletLandscapeUsesDesktopWindowArrangement() {
        assertEquals(RetroAmpLayoutMode.LANDSCAPE, RetroAmpLayout.mode(1280f, 800f))
    }

    @Test
    fun narrowWindowStaysInPortraitMode() {
        assertEquals(RetroAmpLayoutMode.PORTRAIT, RetroAmpLayout.mode(580f, 400f))
    }
}
