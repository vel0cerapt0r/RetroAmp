package com.retroamp

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpectrumAnalyzerTest {
    @Test fun publishesSixteenBandsAndDetectsTone() {
        val analyzer = SpectrumAnalyzer()
        analyzer.configure(44_100)
        val input = ByteBuffer.allocateDirect(4096 * 4).order(ByteOrder.nativeOrder())
        repeat(4096) { index ->
            val sample = (12_000.0 * sin(2.0 * PI * 1_000.0 * index / 44_100)).toInt().toShort()
            input.putShort(sample).putShort(sample)
        }
        input.flip()
        analyzer.consumePcm16(input, 2)
        val levels = analyzer.levels()
        assertEquals(16, levels.size)
        assertTrue("A 1 kHz tone should produce visible energy", levels.maxOrNull()!! > 0.2f)
    }

    @Test fun silenceProducesNoVisibleEnergy() {
        val analyzer = SpectrumAnalyzer()
        analyzer.configure(44_100)
        val input = ByteBuffer.allocateDirect(4096 * 4).order(ByteOrder.nativeOrder())
        analyzer.consumePcm16(input, 2)
        assertTrue(analyzer.levels().all { it == 0f })
    }
}
