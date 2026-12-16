package com.retroamp

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TenBandEqualizerAudioProcessorTest {
    @Test
    fun requiresExactlyTenBandsAndClampsGainRange() {
        try {
            EqualizerSettings.setGains(floatArrayOf(1f))
            throw AssertionError("Expected invalid band count to be rejected")
        } catch (_: IllegalArgumentException) { }
        EqualizerSettings.setBandGain(4, 30f)
        assertEquals(12f, EqualizerSettings.gains()[4])
        EqualizerSettings.reset()
    }

    @Test
    fun positiveOneKilohertzBandGainRaisesToneLevel() {
        val sampleRate = 44_100
        val processor = TenBandEqualizerAudioProcessor()
        processor.configure(AudioProcessor.AudioFormat(sampleRate, 2, C.ENCODING_PCM_16BIT))
        processor.flush()
        EqualizerSettings.reset()
        val input = ByteBuffer.allocateDirect(8192).order(ByteOrder.nativeOrder())
        repeat(2048) { index ->
            val sample = (8_000.0 * sin(2.0 * PI * 1_000.0 * index / sampleRate)).toInt().toShort()
            input.putShort(sample).putShort(sample)
        }
        input.flip()
        processor.queueInput(input)
        val before = rms(processor.output.duplicate().order(ByteOrder.nativeOrder()))
        processor.output.clear()

        EqualizerSettings.setBandGain(4, 9f)
        val boostedInput = ByteBuffer.allocateDirect(8192).order(ByteOrder.nativeOrder())
        repeat(2048) { index ->
            val sample = (8_000.0 * sin(2.0 * PI * 1_000.0 * index / sampleRate)).toInt().toShort()
            boostedInput.putShort(sample).putShort(sample)
        }
        boostedInput.flip()
        processor.queueInput(boostedInput)
        val after = rms(processor.output.duplicate().order(ByteOrder.nativeOrder()))

        assertTrue("Expected 1 kHz band to increase RMS: before=$before after=$after", after > before * 1.5)
        EqualizerSettings.reset()
        processor.reset()
    }


    @Test
    fun preampBoostChangesOutputLevelAndClamps() {
        val sampleRate = 44_100
        val processor = TenBandEqualizerAudioProcessor()
        EqualizerSettings.reset()
        processor.configure(AudioProcessor.AudioFormat(sampleRate, 2, C.ENCODING_PCM_16BIT))
        processor.flush()

        fun render(): Double {
            val input = ByteBuffer.allocateDirect(8192).order(ByteOrder.nativeOrder())
            repeat(2048) { index ->
                val sample = (4_000.0 * sin(2.0 * PI * 1_000.0 * index / sampleRate)).toInt().toShort()
                input.putShort(sample).putShort(sample)
            }
            input.flip()
            processor.queueInput(input)
            return rms(processor.output.duplicate().order(ByteOrder.nativeOrder()))
        }

        val baseline = render()
        EqualizerSettings.preampDb = 6f
        val boosted = render()
        assertTrue("Preamp should boost output: baseline=$baseline boosted=$boosted", boosted > baseline * 1.8)
        EqualizerSettings.preampDb = 40f
        assertEquals(12f, EqualizerSettings.preampDb)
        EqualizerSettings.reset()
        processor.reset()
    }

    private fun rms(buffer: ByteBuffer): Double {
        var sum = 0.0
        var count = 0
        while (buffer.remaining() >= 2) {
            val sample = buffer.short.toDouble()
            sum += sample * sample
            count++
        }
        return kotlin.math.sqrt(sum / count)
    }
}
