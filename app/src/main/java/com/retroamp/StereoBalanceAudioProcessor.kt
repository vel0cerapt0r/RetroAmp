package com.retroamp

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.roundToInt

data class StereoChannelGains(val left: Float, val right: Float)

object StereoBalanceMath {
    fun gains(balance: Float): StereoChannelGains {
        val normalized = balance.coerceIn(-1f, 1f)
        return StereoChannelGains(
            left = if (normalized > 0f) 1f - normalized else 1f,
            right = if (normalized < 0f) 1f + normalized else 1f
        )
    }
}

object StereoBalanceSettings {
    @Volatile
    var value: Float = 0f
        set(value) {
            field = value.coerceIn(-1f, 1f)
        }
}

data class WinampBalanceSprites(
    val thumbSource: SpriteRect,
    val pressedThumbSource: SpriteRect,
    val target: SpriteRect
) {
    fun frameSource(balance: Float): SpriteRect {
        val frame = (abs(balance.coerceIn(-1f, 1f)) * 27f).roundToInt()
        return SpriteRect(9, frame * 15, 38, 13)
    }

    fun thumbLeft(balance: Float): Int {
        val travel = (target.width - thumbSource.width).coerceAtLeast(0)
        return (((balance.coerceIn(-1f, 1f) + 1f) / 2f) * travel).roundToInt()
    }
}

@UnstableApi
class StereoBalanceAudioProcessor : BaseAudioProcessor() {
    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT &&
            inputAudioFormat.channelCount >= 2
        ) inputAudioFormat else AudioProcessor.AudioFormat.NOT_SET
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val inputBytes = inputBuffer.remaining()
        val channels = inputAudioFormat.channelCount
        val frameBytes = channels * 2
        val completeBytes = inputBytes - inputBytes % frameBytes
        val output = replaceOutputBuffer(inputBytes).order(ByteOrder.nativeOrder())
        val gains = StereoBalanceMath.gains(StereoBalanceSettings.value)
        val frameLimit = inputBuffer.position() + completeBytes

        while (inputBuffer.position() < frameLimit) {
            val left = inputBuffer.short.toInt()
            val right = inputBuffer.short.toInt()
            output.putShort((left * gains.left).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
            output.putShort((right * gains.right).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
            for (channel in 2 until channels) output.putShort(inputBuffer.short)
        }
        while (inputBuffer.hasRemaining()) output.put(inputBuffer.get())
        output.flip()
    }
}

@UnstableApi
class RetroAmpRenderersFactory(
    context: Context,
    private val balanceProcessor: StereoBalanceAudioProcessor,
    private val equalizerProcessor: TenBandEqualizerAudioProcessor
) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioOutputPlaybackParams: Boolean
    ): AudioSink {
        return DefaultAudioSink.Builder(context)
            .setEnableFloatOutput(enableFloatOutput)
            .setEnableAudioTrackPlaybackParams(enableAudioOutputPlaybackParams)
            .setAudioProcessors(arrayOf(equalizerProcessor, balanceProcessor))
            .build()
    }
}
