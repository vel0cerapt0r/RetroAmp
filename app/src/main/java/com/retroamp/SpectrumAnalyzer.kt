package com.retroamp

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Lightweight 16-band Goertzel spectrum analyzer for interleaved PCM16 audio.
 * Uses Hann-windowed 1024-sample frames with 512-sample hops.
 */
internal class SpectrumAnalyzer(
    private val bandCount: Int = 16,
    private val frameSize: Int = 1024,
    private val hopSize: Int = 512
) {
    private var sampleRate = 44_100
    private val samples = FloatArray(frameSize)
    private var writeIndex = 0
    private var samplesSinceAnalysis = 0
    @Volatile private var publishedLevels = FloatArray(bandCount)

    fun configure(rate: Int) {
        sampleRate = rate.coerceAtLeast(8_000)
        reset()
    }

    fun reset() {
        samples.fill(0f)
        writeIndex = 0
        samplesSinceAnalysis = 0
        publishedLevels = FloatArray(bandCount)
    }

    fun levels(): FloatArray = publishedLevels.copyOf()

    fun consumePcm16(buffer: ByteBuffer, channels: Int) {
        if (channels <= 0) return
        val pcm = buffer.duplicate().order(ByteOrder.nativeOrder())
        while (pcm.remaining() >= channels * 2) {
            var mono = 0f
            repeat(channels) { mono += pcm.short.toFloat() / 32768f }
            samples[writeIndex] = mono / channels
            writeIndex = (writeIndex + 1) % frameSize
            samplesSinceAnalysis++
            if (samplesSinceAnalysis >= hopSize) {
                samplesSinceAnalysis = 0
                analyzeFrame()
            }
        }
    }

    private fun analyzeFrame() {
        val next = FloatArray(bandCount)
        val minHz = 55.0
        val maxHz = minOf(16_000.0, sampleRate * 0.45)
        for (band in 0 until bandCount) {
            val frequency = minHz * (maxHz / minHz).pow(band.toDouble() / (bandCount - 1))
            val omega = 2.0 * PI * frequency / sampleRate
            val coeff = 2.0 * cos(omega)
            var q1 = 0.0
            var q2 = 0.0
            for (i in 0 until frameSize) {
                val sample = samples[(writeIndex + i) % frameSize]
                val window = 0.5 - 0.5 * cos(2.0 * PI * i / (frameSize - 1))
                val q0 = coeff * q1 - q2 + sample * window
                q2 = q1
                q1 = q0
            }
            val power = max(0.0, q1 * q1 + q2 * q2 - coeff * q1 * q2)
            val magnitude = sqrt(power) / (frameSize * 0.25)
            next[band] = (ln(1.0 + magnitude * 18.0) / ln(19.0)).toFloat().coerceIn(0f, 1f)
        }
        val previous = publishedLevels
        publishedLevels = FloatArray(bandCount) { index ->
            val target = next[index]
            val smoothing = if (target > previous[index]) 0.62f else 0.18f
            (previous[index] + (target - previous[index]) * smoothing).coerceIn(0f, 1f)
        }
    }
}
