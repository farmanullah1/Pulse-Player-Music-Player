package com.pulse.player.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Real-time ReplayGain and per-track trim DSP stage attached to ExoPlayer's AudioSink (Decision D08).
 * Applies gain directly to 16-bit and float PCM frames so [AudioTransitionController] stays the
 * sole writer of player.volume without mixing ReplayGain headroom into fade curves.
 */
@UnstableApi
class ReplayGainAudioProcessor : BaseAudioProcessor() {
    private val _linearGain = MutableStateFlow(1f)
    val linearGain: StateFlow<Float> = _linearGain.asStateFlow()

    @Volatile
    private var currentGainDb: Float = 0f

    @Volatile
    private var cachedLinearGain: Float = 1f

    var gainDb: Float
        get() = currentGainDb
        set(value) {
            val safeDb = if (value.isFinite()) value.coerceIn(-18f, 6f) else 0f
            val linear = if (abs(safeDb) < 0.001f) {
                1f
            } else {
                val raw = 10f.pow(safeDb / 20f)
                if (raw.isFinite()) raw.coerceIn(0.05f, 2.0f) else 1f
            }
            currentGainDb = if (linear == 1f) 0f else safeDb
            cachedLinearGain = linear
            _linearGain.value = linear
        }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return if (
            (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
                inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT) &&
            inputAudioFormat.channelCount >= 1
        ) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val linear = cachedLinearGain
        val out = replaceOutputBuffer(remaining)
        if (linear == 1f) {
            out.put(inputBuffer)
            out.flip()
            return
        }

        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> {
                while (inputBuffer.remaining() >= 2) {
                    val sample = inputBuffer.short.toFloat()
                    val scaled = (sample * linear)
                        .roundToInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                    out.putShort(scaled)
                }
            }
            C.ENCODING_PCM_FLOAT -> {
                while (inputBuffer.remaining() >= 4) {
                    val sample = inputBuffer.float
                    val safeSample = if (sample.isFinite()) sample else 0f
                    val scaled = (safeSample * linear).coerceIn(-1f, 1f)
                    out.putFloat(scaled)
                }
            }
        }
        if (inputBuffer.hasRemaining()) {
            out.put(inputBuffer)
        }
        out.flip()
    }
}
