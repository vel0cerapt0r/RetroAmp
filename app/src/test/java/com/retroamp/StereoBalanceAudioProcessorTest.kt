package com.retroamp

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class StereoBalanceAudioProcessorTest {
    @Test
    fun rightBalanceMutesLeftPcmChannelAndPreservesRightChannel() {
        val processor = StereoBalanceAudioProcessor()
        processor.configure(AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_16BIT))
        processor.flush()
        StereoBalanceSettings.value = 1f

        val input = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder())
            .putShort(12000).putShort(8000)
        input.flip()
        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.nativeOrder())

        assertEquals(0, output.short.toInt())
        assertEquals(8000, output.short.toInt())
        StereoBalanceSettings.value = 0f
        processor.reset()
    }

    @Test
    fun leftBalanceMutesRightPcmChannelAndPreservesLeftChannel() {
        val processor = StereoBalanceAudioProcessor()
        processor.configure(AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_16BIT))
        processor.flush()
        StereoBalanceSettings.value = -1f

        val input = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder())
            .putShort(12000).putShort(8000)
        input.flip()
        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.nativeOrder())

        assertEquals(12000, output.short.toInt())
        assertEquals(0, output.short.toInt())
        StereoBalanceSettings.value = 0f
        processor.reset()
    }
}
