package com.pulse.player.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Pure Kotlin DFT/Goertzel math for computing 24 log-spaced spectrum magnitude bands
 * from normalized mono PCM samples in [-1f, 1f].
 */
object SpectrumEnergyMath {
    const val BAND_COUNT = 24
    private const val MIN_FREQ_HZ = 60.0
    private const val MAX_FREQ_HZ = 14_000.0

    val centerFrequenciesHz: DoubleArray = DoubleArray(BAND_COUNT) { idx ->
        val ratio = idx.toDouble() / (BAND_COUNT - 1).coerceAtLeast(1)
        MIN_FREQ_HZ * (MAX_FREQ_HZ / MIN_FREQ_HZ).pow(ratio)
    }

    fun pcm16ToMonoFloat(
        bytes: ByteArray,
        byteLength: Int,
        channelCount: Int,
        littleEndian: Boolean = true,
        maxSamples: Int = 512
    ): FloatArray {
        val safeChannels = channelCount.coerceIn(1, 2)
        val bytesPerFrame = 2 * safeChannels
        val totalFrames = (byteLength.coerceAtMost(bytes.size)) / bytesPerFrame
        if (totalFrames <= 0) return FloatArray(0)
        val count = totalFrames.coerceAtMost(maxSamples)
        val step = (totalFrames / count).coerceAtLeast(1)
        val out = FloatArray(count)
        for (i in 0 until count) {
            val frameOffset = i * step * bytesPerFrame
            var sum = 0f
            for (ch in 0 until safeChannels) {
                val off = frameOffset + ch * 2
                val lo = bytes[off].toInt() and 0xFF
                val hi = bytes[off + 1].toInt()
                val sample = if (littleEndian) {
                    ((hi shl 8) or lo).toShort()
                } else {
                    (((bytes[off].toInt()) shl 8) or (bytes[off + 1].toInt() and 0xFF)).toShort()
                }
                sum += sample / 32768f
            }
            out[i] = (sum / safeChannels).coerceIn(-1f, 1f)
        }
        return out
    }

    fun computeBands(monoSamples: FloatArray, sampleRateHz: Int): FloatArray {
        val bands = FloatArray(BAND_COUNT)
        val n = monoSamples.size
        if (n < 16 || sampleRateHz <= 0) return bands

        val nyquist = sampleRateHz * 0.48
        for (b in 0 until BAND_COUNT) {
            val freq = centerFrequenciesHz[b].coerceAtMost(nyquist)
            // Narrow windows at higher frequencies mirror critical-band bark width
            // so wide upper-octave spacing captures energy without spectral dead zones.
            val targetWin = when {
                freq < 450.0 -> n
                freq < 2_200.0 -> 224
                else -> 96
            }.coerceIn(16, n)
            val start = (n - targetWin) / 2
            val omega = (2.0 * PI * freq) / sampleRateHz
            val coeff = 2.0 * cos(omega)
            var q0: Double
            var q1 = 0.0
            var q2 = 0.0
            for (i in 0 until targetWin) {
                val win = 0.5 * (1.0 - cos((2.0 * PI * i) / (targetWin - 1)))
                val sample = monoSamples[start + i] * win
                q0 = coeff * q1 - q2 + sample
                q2 = q1
                q1 = q0
            }
            val power = (q1 * q1 + q2 * q2 - q1 * q2 * coeff).coerceAtLeast(0.0)
            val rms = sqrt(power) / (targetWin * 0.25)
            // Log-compressed perceptual scaling tuned for music dynamics
            val scaled = (ln(1.0 + rms * 24.0) / ln(25.0)).toFloat()
            bands[b] = scaled.coerceIn(0f, 1f)
        }
        return bands
    }

    fun smoothBands(
        previous: FloatArray,
        target: FloatArray,
        attack: Float = 0.65f,
        decay: Float = 0.26f
    ): FloatArray {
        val out = FloatArray(BAND_COUNT)
        for (i in 0 until BAND_COUNT) {
            val prev = if (i < previous.size) previous[i] else 0f
            val next = if (i < target.size) target[i] else 0f
            val alpha = if (next >= prev) attack else decay
            out[i] = (prev + (next - prev) * alpha).coerceIn(0f, 1f)
        }
        return out
    }

    /** Computes weighted overall energy (emphasizing low-end punch) in [0f, 1f]. */
    fun overallEnergy(bands: FloatArray): Float {
        if (bands.isEmpty()) return 0f
        val bassCount = bands.size.coerceAtMost(6)
        var bassSum = 0f
        for (i in 0 until bassCount) bassSum += bands[i].coerceIn(0f, 1f)
        val bassAvg = bassSum / bassCount
        var totalSum = 0f
        for (v in bands) totalSum += v.coerceIn(0f, 1f)
        val totalAvg = totalSum / bands.size
        return (bassAvg * 0.65f + totalAvg * 0.35f).coerceIn(0f, 1f)
    }
}

object SpectrumBus {
    private val _bands = MutableStateFlow(FloatArray(SpectrumEnergyMath.BAND_COUNT))
    val bands: StateFlow<FloatArray> = _bands.asStateFlow()

    private val observerCount = AtomicInteger(0)

    fun hasObservers(): Boolean = observerCount.get() > 0

    fun registerObserver() {
        observerCount.incrementAndGet()
    }

    fun unregisterObserver() {
        val remaining = observerCount.decrementAndGet().coerceAtLeast(0)
        if (remaining == 0) {
            observerCount.set(0)
            _bands.value = FloatArray(SpectrumEnergyMath.BAND_COUNT)
        }
    }

    internal fun publish(rawBands: FloatArray) {
        if (observerCount.get() <= 0) return
        _bands.value = SpectrumEnergyMath.smoothBands(_bands.value, rawBands)
    }

    internal fun reset() {
        _bands.value = FloatArray(SpectrumEnergyMath.BAND_COUNT)
    }
}

/**
 * Zero-permission real-time PCM audio tap attached to ExoPlayer's AudioSink.
 * Performs no audio mutation (bit-exact passthrough) and computes FFT/Goertzel
 * energy bands only while UI spectrum observers are active.
 */
@UnstableApi
class SpectrumTapAudioProcessor : BaseAudioProcessor() {
    @Volatile
    private var configuredSampleRateHz = 44_100
    @Volatile
    private var configuredChannels = 2
    @Volatile
    private var lastEmitNs = 0L
    private var scratchBytes = ByteArray(4096)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT && inputAudioFormat.channelCount in 1..2) {
            configuredSampleRateHz = inputAudioFormat.sampleRate.coerceAtLeast(8000)
            configuredChannels = inputAudioFormat.channelCount
            return inputAudioFormat
        }
        return AudioProcessor.AudioFormat.NOT_SET
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val nowNs = System.nanoTime()
        if (SpectrumBus.hasObservers() && nowNs - lastEmitNs >= 32_000_000L) {
            lastEmitNs = nowNs
            val sampleBytes = remaining.coerceAtMost(4096)
            if (scratchBytes.size < sampleBytes) {
                scratchBytes = ByteArray(sampleBytes)
            }
            val dup = inputBuffer.duplicate()
            val littleEndian = inputBuffer.order() == ByteOrder.LITTLE_ENDIAN
            dup.get(scratchBytes, 0, sampleBytes)
            val mono = SpectrumEnergyMath.pcm16ToMonoFloat(
                bytes = scratchBytes,
                byteLength = sampleBytes,
                channelCount = configuredChannels,
                littleEndian = littleEndian
            )
            if (mono.isNotEmpty()) {
                SpectrumBus.publish(SpectrumEnergyMath.computeBands(mono, configuredSampleRateHz))
            }
        }

        val out = replaceOutputBuffer(remaining)
        out.put(inputBuffer)
        out.flip()
    }

    override fun onReset() {
        SpectrumBus.reset()
        super.onReset()
    }
}
