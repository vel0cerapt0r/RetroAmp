package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

class SpectrumAnalyzerTest {
    @Test fun silenceProducesNoVisibleEnergy() {
        val analyzer = SpectrumAnalyzer()
        analyzer.configure(44_100)
        analyzer.consume(ByteBuffer.allocate(4096).order(ByteOrder.nativeOrder()), 2)
        assertTrue(analyzer.levels().all { it == 0f })
    }

    @Test fun publishesSixteenBandsAndDetectsTone() {
        val analyzer = SpectrumAnalyzer()
        analyzer.configure(44_100)
        val pcm = ByteBuffer.allocate(1024 * 2 * 2).order(ByteOrder.nativeOrder())
        repeat(1024) { i ->
            val sample = (sin(2.0 * PI * 1_000.0 * i / 44_100.0) * 12_000).toInt().toShort()
            pcm.putShort(sample).putShort(sample)
        }
        pcm.flip()
        analyzer.consume(pcm, 2)
        val levels = analyzer.levels()
        assertEquals(16, levels.size)
        assertTrue(levels.any { it > 0.02f })
    }
}
