package com.pulse.player.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

class SpectrumEnergyMathTest {

    private fun pcm16LittleEndian(samples: ShortArray): ByteArray {
        val out = ByteArray(samples.size * 2)
        for (i in samples.indices) {
            val s = samples[i].toInt()
            out[i * 2] = (s and 0xFF).toByte()
            out[i * 2 + 1] = ((s ushr 8) and 0xFF).toByte()
        }
        return out
    }

    @Test
    fun pcm16ToMonoFloat_handlesSilenceAndStereoDownmix() {
        val zeroBytes = ByteArray(64)
        val silence = SpectrumEnergyMath.pcm16ToMonoFloat(zeroBytes, zeroBytes.size, channelCount = 2)
        assertTrue(silence.isNotEmpty())
        assertTrue(silence.all { it == 0f })

        // Left = +16384 (~+0.5), Right = -16384 (~-0.5) => mono ~ 0.0
        val opposingStereo = pcm16LittleEndian(shortArrayOf(16384, -16384, 16384, -16384))
        val mixed = SpectrumEnergyMath.pcm16ToMonoFloat(opposingStereo, opposingStereo.size, channelCount = 2)
        assertEquals(2, mixed.size)
        assertEquals(0f, mixed[0], 0.001f)
        assertEquals(0f, mixed[1], 0.001f)

        // Mono +16384 => ~0.5f
        val monoBytes = pcm16LittleEndian(shortArrayOf(16384, -16384))
        val mono = SpectrumEnergyMath.pcm16ToMonoFloat(monoBytes, monoBytes.size, channelCount = 1)
        assertEquals(0.5f, mono[0], 0.001f)
        assertEquals(-0.5f, mono[1], 0.001f)
    }

    @Test
    fun computeBands_distinguishesLowVsHighFrequencyTonesAndBoundsOutput() {
        val sampleRate = 44_100
        val count = 512

        val lowTone = FloatArray(count) { i ->
            (0.75 * sin(2.0 * PI * 140.0 * i / sampleRate)).toFloat()
        }
        val highTone = FloatArray(count) { i ->
            (0.75 * sin(2.0 * PI * 6000.0 * i / sampleRate)).toFloat()
        }

        val lowBands = SpectrumEnergyMath.computeBands(lowTone, sampleRate)
        val highBands = SpectrumEnergyMath.computeBands(highTone, sampleRate)

        assertEquals(SpectrumEnergyMath.BAND_COUNT, lowBands.size)
        assertEquals(SpectrumEnergyMath.BAND_COUNT, highBands.size)
        assertTrue(lowBands.all { it in 0f..1f && !it.isNaN() })
        assertTrue(highBands.all { it in 0f..1f && !it.isNaN() })

        val lowPeakIdx = lowBands.indices.maxByOrNull { lowBands[it] } ?: -1
        val highPeakIdx = highBands.indices.maxByOrNull { highBands[it] } ?: -1
        assertTrue("Expected low tone peak ($lowPeakIdx) in lower half", lowPeakIdx in 0..7)
        assertTrue("Expected high tone peak ($highPeakIdx) in upper half", highPeakIdx in 14..23)
        assertTrue(lowBands[lowPeakIdx] > 0.2f)
        assertTrue(highBands[highPeakIdx] > 0.2f)
    }

    @Test
    fun smoothBands_usesFasterAttackThanDecayAndClamps() {
        val prev = FloatArray(SpectrumEnergyMath.BAND_COUNT) { 0f }
        prev[1] = 1f
        val target = FloatArray(SpectrumEnergyMath.BAND_COUNT) { 0f }
        target[0] = 1f
        target[1] = 0f
        target[2] = 5f // out-of-range input should be clamped

        val smoothed = SpectrumEnergyMath.smoothBands(prev, target, attack = 0.7f, decay = 0.2f)
        assertEquals(0.7f, smoothed[0], 0.001f)
        assertEquals(0.8f, smoothed[1], 0.001f)
        assertEquals(1.0f, smoothed[2], 0.001f)
    }

    @Test
    fun pcm16ToMonoFloat_handlesShortInputSafely() {
        val sampleRate = 48_000
        val shortSamples = ShortArray(4) { i -> (sin(i.toDouble()) * 8000).roundToInt().toShort() }
        val bytes = pcm16LittleEndian(shortSamples)
        val mono = SpectrumEnergyMath.pcm16ToMonoFloat(bytes, bytes.size, channelCount = 1)
        val bands = SpectrumEnergyMath.computeBands(mono, sampleRate)
        assertTrue(bands.all { it == 0f })
    }

    @Test
    fun overallEnergy_returnsClampedAverageAcrossBands() {
        assertEquals(0f, SpectrumEnergyMath.overallEnergy(FloatArray(0)), 0.0001f)
        assertEquals(0.4f, SpectrumEnergyMath.overallEnergy(floatArrayOf(0.2f, 0.4f, 0.6f)), 0.0001f)
        assertEquals(1.0f, SpectrumEnergyMath.overallEnergy(floatArrayOf(2.0f, 3.0f)), 0.0001f)
        assertEquals(0.0f, SpectrumEnergyMath.overallEnergy(floatArrayOf(-0.5f, -1.0f)), 0.0001f)
    }
}
