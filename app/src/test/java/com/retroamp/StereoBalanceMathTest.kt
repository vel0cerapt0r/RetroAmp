package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class StereoBalanceMathTest {
    @Test
    fun centerKeepsBothStereoChannelsAtFullGain() {
        val gains = StereoBalanceMath.gains(0f)
        assertEquals(1f, gains.left, 0.0001f)
        assertEquals(1f, gains.right, 0.0001f)
    }

    @Test
    fun leftBalanceReducesRightChannelOnly() {
        val gains = StereoBalanceMath.gains(-0.75f)
        assertEquals(1f, gains.left, 0.0001f)
        assertEquals(0.25f, gains.right, 0.0001f)
    }

    @Test
    fun rightBalanceReducesLeftChannelOnly() {
        val gains = StereoBalanceMath.gains(0.6f)
        assertEquals(0.4f, gains.left, 0.0001f)
        assertEquals(1f, gains.right, 0.0001f)
    }

    @Test
    fun balanceInputIsClamped() {
        val gains = StereoBalanceMath.gains(4f)
        assertEquals(0f, gains.left, 0.0001f)
        assertEquals(1f, gains.right, 0.0001f)
    }
}
