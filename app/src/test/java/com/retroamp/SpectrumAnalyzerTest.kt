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

    @Test fun publishesSixteenBandsAndDetectsToneAtBandCenter() {
        val analyzer = SpectrumAnalyzer()
        analyzer.configure(44_100)
        val pcm = ByteBuffer.allocate(1024 * 2 * 2).order(ByteOrder.nativeOrder())
        val toneHz = 858.54675
        repeat(1024) { i ->
            val sample = (sin(2.0 * PI * toneHz * i / 44_100.0) * 12_000).toInt().toShort()
            pcm.putShort(sample).putShort(sample)
        }
        pcm.flip()
        analyzer.consume(pcm, 2)
        val levels = analyzer.levels()
        assertEquals(16, levels.size)
        assertTrue("Expected a visible response at the matching band", levels[7] > 0.02f)
    }

    @Test fun waveformReturnsChronologicalNormalizedSamples() {
        val analyzer = SpectrumAnalyzer()
        analyzer.configure(44_100)
        val pcm = ByteBuffer.allocate(1024 * 2 * 2).order(ByteOrder.nativeOrder())
        repeat(1024) { i ->
            val sample = (sin(2.0 * PI * 440.0 * i / 44_100.0) * 16_000).toInt().toShort()
            pcm.putShort(sample).putShort(sample)
        }
        pcm.flip()
        analyzer.consume(pcm, 2)

        val waveform = analyzer.waveform(128)
        assertEquals(128, waveform.size)
        assertTrue("Waveform should preserve positive peaks", waveform.maxOrNull()!! > 0.35f)
        assertTrue("Waveform should preserve negative peaks", waveform.minOrNull()!! < -0.35f)
        assertTrue(waveform.all { it in -1f..1f })
    }

    @Test fun waveformIsSilentBeforeAudioArrives() {
        val analyzer = SpectrumAnalyzer()
        assertTrue(analyzer.waveform().all { it == 0f })
    }

    @Test fun analyzesAgainAfterEachHop() {
        val analyzer = SpectrumAnalyzer(frameSize = 1024, hopSize = 512)
        analyzer.configure(44_100)
        val chunk = ByteBuffer.allocate(512 * 2 * 2).order(ByteOrder.nativeOrder())
        repeat(512) { i ->
            val sample = (sin(2.0 * PI * 858.54675 * i / 44_100.0) * 12_000).toInt().toShort()
            chunk.putShort(sample).putShort(sample)
        }
        chunk.flip()
        analyzer.consume(chunk, 2)
        assertTrue(analyzer.levels().all { it == 0f })
        val second = ByteBuffer.allocate(512 * 2 * 2).order(ByteOrder.nativeOrder())
        repeat(512) { i ->
            val sample = (sin(2.0 * PI * 858.54675 * (i + 512) / 44_100.0) * 12_000).toInt().toShort()
            second.putShort(sample).putShort(sample)
        }
        second.flip()
        analyzer.consume(second, 2)
        assertTrue(analyzer.levels()[7] > 0.02f)
    }
}
