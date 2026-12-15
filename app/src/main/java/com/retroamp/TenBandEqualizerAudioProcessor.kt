package com.retroamp

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

object EqualizerSettings {
    val frequenciesHz = floatArrayOf(60f, 170f, 310f, 600f, 1_000f, 3_000f, 6_000f, 12_000f, 14_000f, 16_000f)

    @Volatile private var currentGains = FloatArray(10)
    @Volatile var enabled: Boolean = true

    fun gains(): FloatArray = currentGains.copyOf()

    fun setBandGain(index: Int, gainDb: Float) {
        require(index in frequenciesHz.indices) { "Equalizer band index is out of range" }
        val updated = currentGains.copyOf()
        updated[index] = gainDb.coerceIn(-12f, 12f)
        currentGains = updated
    }

    fun setGains(gains: FloatArray) {
        require(gains.size == frequenciesHz.size) { "The equalizer requires exactly 10 bands" }
        currentGains = FloatArray(gains.size) { gains[it].coerceIn(-12f, 12f) }
    }

    fun reset() { currentGains = FloatArray(10) }
}

private data class BiquadCoefficients(
    val b0: Double, val b1: Double, val b2: Double,
    val a1: Double, val a2: Double
) {
    companion object {
        fun peaking(sampleRate: Int, frequency: Float, gainDb: Float, q: Double = 1.0): BiquadCoefficients {
            val nyquist = sampleRate / 2.0
            val hz = frequency.toDouble().coerceIn(20.0, nyquist * 0.95)
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * hz / sampleRate
            val alpha = sin(w0) / (2.0 * q)
            val cosW = cos(w0)
            val a0 = 1.0 + alpha / a
            return BiquadCoefficients(
                (1.0 + alpha * a) / a0,
                (-2.0 * cosW) / a0,
                (1.0 - alpha * a) / a0,
                (-2.0 * cosW) / a0,
                (1.0 - alpha / a) / a0
            )
        }
    }
}

private class BiquadState {
    private var x1 = 0.0
    private var x2 = 0.0
    private var y1 = 0.0
    private var y2 = 0.0

    fun process(input: Double, c: BiquadCoefficients): Double {
        val output = c.b0 * input + c.b1 * x1 + c.b2 * x2 - c.a1 * y1 - c.a2 * y2
        x2 = x1; x1 = input
        y2 = y1; y1 = output
        return output
    }

    fun reset() { x1 = 0.0; x2 = 0.0; y1 = 0.0; y2 = 0.0 }
}

object PlaybackSpectrum {
    private val analyzer = SpectrumAnalyzer()
    fun levels(): FloatArray = analyzer.levels()
    internal fun configure(sampleRate: Int) = analyzer.configure(sampleRate)
    internal fun reset() = analyzer.reset()
    internal fun consume(buffer: ByteBuffer, channels: Int) = analyzer.consumePcm16(buffer, channels)
}

@UnstableApi
class TenBandEqualizerAudioProcessor : BaseAudioProcessor() {
    private var coefficients: List<BiquadCoefficients> = emptyList()
    private var leftStates = emptyList<BiquadState>()
    private var rightStates = emptyList<BiquadState>()
    private var appliedGains = FloatArray(10) { Float.NaN }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT || inputAudioFormat.channelCount < 2) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        PlaybackSpectrum.configure(inputAudioFormat.sampleRate)
        rebuild(inputAudioFormat.sampleRate)
        return inputAudioFormat
    }

    private fun rebuild(sampleRate: Int) {
        coefficients = EqualizerSettings.frequenciesHz.mapIndexed { index, hz ->
            BiquadCoefficients.peaking(sampleRate, hz, EqualizerSettings.gains()[index])
        }
        appliedGains = EqualizerSettings.gains()
        leftStates = List(10) { BiquadState() }
        rightStates = List(10) { BiquadState() }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val channels = inputAudioFormat.channelCount
        val frameBytes = channels * 2
        val bytes = inputBuffer.remaining()
        val completeBytes = bytes - bytes % frameBytes
        val output = replaceOutputBuffer(bytes).order(ByteOrder.nativeOrder())
        if (!EqualizerSettings.enabled) {
            output.put(inputBuffer)
            output.flip()
            PlaybackSpectrum.consume(output, channels)
            return
        }
        val gains = EqualizerSettings.gains()
        if (!gains.contentEquals(appliedGains)) {
            coefficients = EqualizerSettings.frequenciesHz.mapIndexed { index, hz ->
                BiquadCoefficients.peaking(inputAudioFormat.sampleRate, hz, gains[index])
            }
            appliedGains = gains
            leftStates.forEach { it.reset() }
            rightStates.forEach { it.reset() }
        }

        val end = inputBuffer.position() + completeBytes
        while (inputBuffer.position() < end) {
            var left = inputBuffer.short.toDouble()
            var right = inputBuffer.short.toDouble()
            for (band in coefficients.indices) {
                left = leftStates[band].process(left, coefficients[band])
                right = rightStates[band].process(right, coefficients[band])
            }
            output.putShort(left.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
            output.putShort(right.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
            for (channel in 2 until channels) output.putShort(inputBuffer.short)
        }
        while (inputBuffer.hasRemaining()) output.put(inputBuffer.get())
        output.flip()
        PlaybackSpectrum.consume(output, channels)
    }

    override fun onFlush() {
        leftStates.forEach { it.reset() }
        rightStates.forEach { it.reset() }
        PlaybackSpectrum.reset()
    }

    override fun onReset() {
        coefficients = emptyList()
        leftStates = emptyList()
        rightStates = emptyList()
        appliedGains = FloatArray(10) { Float.NaN }
        PlaybackSpectrum.reset()
    }
}
