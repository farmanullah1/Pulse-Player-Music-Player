package com.pulse.player.data.waveform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class WaveformExtractorAndRepositoryTest {

    @Test
    fun extractPeaksFromPcm16_silenceProducesFlatFloor() {
        val pcm = ShortArray(4096) { 0 }
        val peaks = WaveformExtractor.extractPeaksFromPcm16(pcm, barCount = 32, channels = 1)
        assertEquals(32, peaks.size)
        assertTrue(peaks.all { abs(it - WaveformExtractor.MIN_PEAK) < 0.001f })
    }

    @Test
    fun extractPeaksFromPcm16_capturesDynamicContrastAcrossHalves() {
        val totalSamples = 6400
        val pcm = ShortArray(totalSamples) { idx ->
            val sign = if ((idx / 2) % 2 == 0) 1 else -1
            val amp = if (idx < totalSamples / 2) 1200 else 24000
            (sign * amp).toShort()
        }
        val peaks = WaveformExtractor.extractPeaksFromPcm16(pcm, barCount = 32, channels = 2)
        assertEquals(32, peaks.size)
        val firstHalfAvg = peaks.take(16).average()
        val secondHalfAvg = peaks.drop(16).average()
        assertTrue("Expected louder second half ($secondHalfAvg) > first half ($firstHalfAvg)", secondHalfAvg > firstHalfAvg * 3.0)
        assertTrue(peaks.all { it in WaveformExtractor.MIN_PEAK..WaveformExtractor.MAX_PEAK })
    }

    @Test
    fun normalizePeaks_handlesInvalidValuesAndPreservesBounds() {
        val raw = floatArrayOf(-5f, Float.NaN, Float.POSITIVE_INFINITY, 0.25f, 0.5f, 1.0f)
        val normalized = WaveformExtractor.normalizePeaks(raw)
        assertEquals(raw.size, normalized.size)
        assertTrue(normalized.all { !it.isNaN() && !it.isInfinite() && it in WaveformExtractor.MIN_PEAK..WaveformExtractor.MAX_PEAK })
        assertEquals(WaveformExtractor.MIN_PEAK, normalized[0], 0.001f)
        assertEquals(WaveformExtractor.MIN_PEAK, normalized[1], 0.001f)
        assertTrue(normalized[5] > normalized[3])
    }

    @Test
    fun resamplePeaks_interpolatesUpsampleAndDownsampleWithinBounds() {
        val coarse = floatArrayOf(0.1f, 0.9f, 0.2f, 0.8f)
        val upsampled = WaveformExtractor.resamplePeaks(coarse, 16)
        assertEquals(16, upsampled.size)
        assertTrue(upsampled.all { it in WaveformExtractor.MIN_PEAK..WaveformExtractor.MAX_PEAK })
        assertEquals(0.1f, upsampled.first(), 0.01f)
        assertEquals(0.8f, upsampled.last(), 0.01f)

        val downsampled = WaveformExtractor.resamplePeaks(upsampled, 6)
        assertEquals(6, downsampled.size)
        assertTrue(downsampled.all { it in WaveformExtractor.MIN_PEAK..WaveformExtractor.MAX_PEAK })
    }

    @Test
    fun encodeDecodePeaks_roundTripsAndRejectsCorruptBlobs() {
        val peaks = FloatArray(64) { i ->
            (WaveformExtractor.MIN_PEAK + (i / 63f) * (WaveformExtractor.MAX_PEAK - WaveformExtractor.MIN_PEAK))
        }
        val encoded = WaveformExtractor.encodePeaks(peaks)
        assertEquals(4 + 64, encoded.size)

        val decoded = WaveformExtractor.decodePeaks(encoded)
        assertNotNull(decoded)
        assertEquals(64, decoded!!.size)
        for (i in peaks.indices) {
            assertEquals(peaks[i], decoded[i], 0.01f)
        }

        // Wrong magic
        val badMagic = encoded.copyOf().apply { this[0] = 'X'.code.toByte() }
        assertNull(WaveformExtractor.decodePeaks(badMagic))

        // Wrong version
        val badVer = encoded.copyOf().apply { this[3] = 99 }
        assertNull(WaveformExtractor.decodePeaks(badVer))

        // Too short
        assertNull(WaveformExtractor.decodePeaks(byteArrayOf('P'.code.toByte(), 'W'.code.toByte(), 'F'.code.toByte(), 1)))
    }

    @Test
    fun resamplePeaks_sanitizesNonFiniteInputsAcrossSameSingleAndMultiSize() {
        val sameSize = WaveformExtractor.resamplePeaks(floatArrayOf(Float.NaN, Float.POSITIVE_INFINITY, 0.5f), 3)
        assertEquals(3, sameSize.size)
        assertTrue(sameSize.all { it.isFinite() && it in WaveformExtractor.MIN_PEAK..WaveformExtractor.MAX_PEAK })

        val single = WaveformExtractor.resamplePeaks(floatArrayOf(Float.NaN), 4)
        assertEquals(4, single.size)
        assertTrue(single.all { it == WaveformExtractor.MIN_PEAK })

        val upsampled = WaveformExtractor.resamplePeaks(floatArrayOf(Float.NaN, 0.9f, Float.NEGATIVE_INFINITY), 8)
        assertEquals(8, upsampled.size)
        assertTrue(upsampled.all { it.isFinite() && it in WaveformExtractor.MIN_PEAK..WaveformExtractor.MAX_PEAK })
    }
}
