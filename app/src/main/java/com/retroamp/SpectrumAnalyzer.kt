package com.retroamp

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt

internal class SpectrumAnalyzer(
    private val bandCount: Int = 16,
    private val frameSize: Int = 1024,
    private val hopSize: Int = 512
) {
    private var sampleRate = 44_100
    private val ring = FloatArray(frameSize)
    private var writeIndex = 0
    private var samplesWritten = 0
    private var samplesSinceAnalysis = 0
    @Volatile private var published = FloatArray(bandCount)
    @Volatile private var publishedWaveform = FloatArray(frameSize)
    private var frequencies = FloatArray(bandCount) { index ->
        55f * (12_000f / 55f).pow(index.toFloat() / (bandCount - 1))
    }

    fun configure(rate: Int) {
        sampleRate = rate.coerceAtLeast(8_000)
        frequencies = FloatArray(bandCount) { index ->
            val maxHz = (sampleRate * 0.45f).coerceAtLeast(100f)
            55f * (maxHz / 55f).pow(index.toFloat() / (bandCount - 1))
        }
        reset()
    }

    fun reset() {
        ring.fill(0f)
        writeIndex = 0
        samplesWritten = 0
        samplesSinceAnalysis = 0
        published = FloatArray(bandCount)
        publishedWaveform = FloatArray(frameSize)
    }

    fun consume(pcm: ByteBuffer, channels: Int) {
        if (channels <= 0) return
        val shorts = pcm.duplicate().order(ByteOrder.nativeOrder()).asShortBuffer()
        while (shorts.remaining() >= channels) {
            var mono = 0f
            repeat(channels) { mono += shorts.get() / 32768f }
            ring[writeIndex] = mono / channels
            writeIndex = (writeIndex + 1) % frameSize
            samplesWritten++
            samplesSinceAnalysis++
            if (samplesWritten >= frameSize && samplesSinceAnalysis >= hopSize) {
                analyze()
                samplesSinceAnalysis = 0
            }
        }
    }

    private fun analyze() {
        val result = FloatArray(bandCount)
        for (band in frequencies.indices) {
            val omega = (2.0 * PI * frequencies[band] / sampleRate).coerceAtMost(PI * 0.95)
            val coeff = 2.0 * cos(omega)
            var q1 = 0.0
            var q2 = 0.0
            for (i in 0 until frameSize) {
                val sample = ring[(writeIndex + i) % frameSize]
                val window = 0.5 - 0.5 * cos(2.0 * PI * i / (frameSize - 1))
                val q0 = sample * window + coeff * q1 - q2
                q2 = q1
                q1 = q0
            }
            val power = (q1 * q1 + q2 * q2 - coeff * q1 * q2).coerceAtLeast(0.0)
            val amplitude = sqrt(power) * (4.0 / frameSize)
            val target = (ln(1.0 + amplitude * 18.0) / ln(19.0)).toFloat().coerceIn(0f, 1f)
            result[band] = maxOf(target, published[band] * 0.72f)
        }
        published = result
        publishedWaveform = FloatArray(frameSize) { index -> ring[(writeIndex + index) % frameSize] }
    }

    fun levels(): FloatArray = published.copyOf()

    fun waveform(pointCount: Int = 128): FloatArray {
        val count = pointCount.coerceAtLeast(2)
        val snapshot = publishedWaveform
        return FloatArray(count) { index ->
            val sampleIndex = (index.toLong() * snapshot.size / count).toInt()
            snapshot[sampleIndex]
        }
    }
}

object PlaybackSpectrum {
    private val analyzer = SpectrumAnalyzer()

    fun configure(sampleRate: Int) = analyzer.configure(sampleRate)
    fun consume(pcm: ByteBuffer, channels: Int) = analyzer.consume(pcm, channels)
    fun reset() = analyzer.reset()
    fun levels(): FloatArray = analyzer.levels()
    fun waveform(pointCount: Int = 128): FloatArray = analyzer.waveform(pointCount)
}

private fun Float.pow(power: Float): Float = exp(ln(this) * power)
