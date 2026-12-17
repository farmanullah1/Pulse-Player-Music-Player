package com.pulse.player.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.pow
import kotlin.math.roundToInt

class ReplayGainAudioProcessorTest {

    @Test
    fun configure_acceptsPcm16AndFloat_andRejectsUnsupportedEncoding() {
        val processor = ReplayGainAudioProcessor()

        val pcm16 = AudioProcessor.AudioFormat(44_100, 2, C.ENCODING_PCM_16BIT)
        assertEquals(pcm16, processor.configure(pcm16))
        processor.flush()
        assertTrue(processor.isActive)

        val pcmFloat = AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_FLOAT)
        assertEquals(pcmFloat, processor.configure(pcmFloat))
        processor.flush()
        assertTrue(processor.isActive)

        val pcm8 = AudioProcessor.AudioFormat(44_100, 2, C.ENCODING_PCM_8BIT)
        assertEquals(AudioProcessor.AudioFormat.NOT_SET, processor.configure(pcm8))
        processor.flush()
        assertFalse(processor.isActive)
    }

    @Test
    fun zeroGainDb_isBitIdenticalPassthrough() {
        val processor = ReplayGainAudioProcessor()
        processor.configure(AudioProcessor.AudioFormat(44_100, 2, C.ENCODING_PCM_16BIT))
        processor.flush()
        processor.gainDb = 0f
        assertEquals(1f, processor.linearGain.value, 0.0001f)

        val samples = shortArrayOf(1234, -5678, Short.MAX_VALUE, Short.MIN_VALUE, 42, -1)
        val inputBytes = shortsToNativeBytes(samples)
        val input = ByteBuffer.wrap(inputBytes).order(ByteOrder.nativeOrder())

        processor.queueInput(input)
        val out = processor.getOutput()
        val outputBytes = ByteArray(out.remaining()).also { out.get(it) }

        assertArrayEquals(inputBytes, outputBytes)
    }

    @Test
    fun negativeSixDb_attenuatesPcm16AndPcmFloatByHalf() {
        val processor = ReplayGainAudioProcessor()
        processor.gainDb = -6f
        val expectedFactor = 10f.pow(-6f / 20f)
        assertEquals(expectedFactor, processor.linearGain.value, 0.001f)

        // 16-bit PCM
        processor.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT))
        processor.flush()
        val input16 = ByteBuffer.wrap(shortsToNativeBytes(shortArrayOf(20_000, -10_000)))
            .order(ByteOrder.nativeOrder())
        processor.queueInput(input16)
        val out16 = processor.getOutput().order(ByteOrder.nativeOrder())
        assertEquals((20_000 * expectedFactor).roundToInt(), out16.short.toInt())
        assertEquals((-10_000 * expectedFactor).roundToInt(), out16.short.toInt())

        // Float PCM
        processor.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_FLOAT))
        processor.flush()
        val inputFloat = ByteBuffer.allocate(8).order(ByteOrder.nativeOrder())
            .putFloat(0.8f)
            .putFloat(-0.4f)
            .apply { flip() }
        processor.queueInput(inputFloat)
        val outFloat = processor.getOutput().order(ByteOrder.nativeOrder())
        assertEquals(0.8f * expectedFactor, outFloat.float, 0.001f)
        assertEquals(-0.4f * expectedFactor, outFloat.float, 0.001f)
    }

    @Test
    fun positiveSixDb_amplifiesAndClampsWithoutWraparound() {
        val processor = ReplayGainAudioProcessor()
        processor.gainDb = 6f
        val expectedFactor = 10f.pow(6f / 20f)
        assertEquals(expectedFactor, processor.linearGain.value, 0.001f)

        // 16-bit PCM clamp
        processor.configure(AudioProcessor.AudioFormat(44_100, 2, C.ENCODING_PCM_16BIT))
        processor.flush()
        val input16 = ByteBuffer.wrap(shortsToNativeBytes(shortArrayOf(1_000, 25_000, -25_000)))
            .order(ByteOrder.nativeOrder())
        processor.queueInput(input16)
        val out16 = processor.getOutput().order(ByteOrder.nativeOrder())
        assertEquals((1_000 * expectedFactor).roundToInt(), out16.short.toInt())
        assertEquals(Short.MAX_VALUE.toInt(), out16.short.toInt())
        assertEquals(Short.MIN_VALUE.toInt(), out16.short.toInt())

        // Float PCM clamp
        processor.configure(AudioProcessor.AudioFormat(44_100, 2, C.ENCODING_PCM_FLOAT))
        processor.flush()
        val inputFloat = ByteBuffer.allocate(12).order(ByteOrder.nativeOrder())
            .putFloat(0.25f)
            .putFloat(0.8f)
            .putFloat(-0.8f)
            .apply { flip() }
        processor.queueInput(inputFloat)
        val outFloat = processor.getOutput().order(ByteOrder.nativeOrder())
        assertEquals(0.25f * expectedFactor, outFloat.float, 0.001f)
        assertEquals(1f, outFloat.float, 0.0001f)
        assertEquals(-1f, outFloat.float, 0.0001f)
    }

    @Test
    fun nonFiniteAndExtremeInputs_areSanitizedAndClamped() {
        val processor = ReplayGainAudioProcessor()

        processor.gainDb = Float.NaN
        assertEquals(0f, processor.gainDb, 0.0001f)
        assertEquals(1f, processor.linearGain.value, 0.0001f)

        processor.gainDb = Float.POSITIVE_INFINITY
        assertEquals(0f, processor.gainDb, 0.0001f)
        assertEquals(1f, processor.linearGain.value, 0.0001f)

        processor.gainDb = -40f
        assertEquals(-18f, processor.gainDb, 0.0001f)

        processor.gainDb = 18f
        assertEquals(6f, processor.gainDb, 0.0001f)
    }

    private fun shortsToNativeBytes(samples: ShortArray): ByteArray {
        val buf = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.nativeOrder())
        samples.forEach { buf.putShort(it) }
        return buf.array()
    }
}
