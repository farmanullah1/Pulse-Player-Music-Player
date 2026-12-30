package com.pulse.player.playback

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

@Immutable
data class AmbientMixerState(
    val masterEnabled: Boolean = false,
    val syncWithMusic: Boolean = false,
    val rain: Float = 0f,
    val vinyl: Float = 0f,
    val brownNoise: Float = 0f,
    val ocean: Float = 0f,
    val audioError: String? = null
) {
    val activeLayerCount: Int
        get() = listOf(rain, vinyl, brownNoise, ocean).count { it > 0.01f }

    val hasAudibleLayers: Boolean
        get() = masterEnabled && AmbientMixerMath.hasAnyLevel(rain, vinyl, brownNoise, ocean)
}

internal object AmbientMixerMath {
    const val SAMPLE_RATE = 44_100
    const val MIN_AUDIBLE = 0.005f

    fun clampLevel(v: Float): Float = if (v.isFinite()) v.coerceIn(0f, 1f) else 0f

    fun hasAnyLevel(rain: Float, vinyl: Float, brownNoise: Float, ocean: Float): Boolean =
        clampLevel(rain) > MIN_AUDIBLE ||
            clampLevel(vinyl) > MIN_AUDIBLE ||
            clampLevel(brownNoise) > MIN_AUDIBLE ||
            clampLevel(ocean) > MIN_AUDIBLE

    fun isAudible(state: AmbientMixerState, isMusicPlaying: Boolean): Boolean =
        state.masterEnabled &&
            hasAnyLevel(state.rain, state.vinyl, state.brownNoise, state.ocean) &&
            (!state.syncWithMusic || isMusicPlaying)

    fun softClampPcm(sample: Float): Short {
        val limited = sample.coerceIn(-0.98f, 0.98f)
        return (limited * Short.MAX_VALUE).toInt().toShort()
    }

    fun stepBrown(prev: Float, white: Float, leak: Float = 0.985f, gain: Float = 0.045f): Float =
        (prev * leak + white * gain).coerceIn(-1f, 1f)
}

/**
 * Lightweight, strictly offline procedural soundscape engine synthesizing stereo
 * Rain, Vinyl Crackle, Brown Noise, and Ocean Waves via AudioTrack only while active.
 * Releases hardware audio buffers immediately when muted or idle (zero idle battery cost).
 */
object AmbientSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(AmbientMixerState())
    val state: StateFlow<AmbientMixerState> = _state.asStateFlow()

    @Volatile private var musicPlaying: Boolean = false
    private var synthJob: Job? = null

    fun setMusicPlaying(playing: Boolean) {
        if (musicPlaying == playing) return
        musicPlaying = playing
        syncEngineLifecycle()
    }

    fun setMasterEnabled(enabled: Boolean) {
        _state.update { it.copy(masterEnabled = enabled, audioError = null) }
        syncEngineLifecycle()
    }

    fun setSyncWithMusic(sync: Boolean) {
        _state.update { it.copy(syncWithMusic = sync) }
        syncEngineLifecycle()
    }

    fun setRain(level: Float) {
        val v = AmbientMixerMath.clampLevel(level)
        _state.update { it.copy(rain = v, masterEnabled = if (v > 0.01f) true else it.masterEnabled, audioError = null) }
        syncEngineLifecycle()
    }

    fun setVinyl(level: Float) {
        val v = AmbientMixerMath.clampLevel(level)
        _state.update { it.copy(vinyl = v, masterEnabled = if (v > 0.01f) true else it.masterEnabled, audioError = null) }
        syncEngineLifecycle()
    }

    fun setBrownNoise(level: Float) {
        val v = AmbientMixerMath.clampLevel(level)
        _state.update { it.copy(brownNoise = v, masterEnabled = if (v > 0.01f) true else it.masterEnabled, audioError = null) }
        syncEngineLifecycle()
    }

    fun setOcean(level: Float) {
        val v = AmbientMixerMath.clampLevel(level)
        _state.update { it.copy(ocean = v, masterEnabled = if (v > 0.01f) true else it.masterEnabled, audioError = null) }
        syncEngineLifecycle()
    }

    fun applyMix(
        masterEnabled: Boolean,
        rain: Float,
        vinyl: Float,
        brownNoise: Float,
        ocean: Float,
        syncWithMusic: Boolean = _state.value.syncWithMusic
    ) {
        _state.value = AmbientMixerState(
            masterEnabled = masterEnabled,
            syncWithMusic = syncWithMusic,
            rain = AmbientMixerMath.clampLevel(rain),
            vinyl = AmbientMixerMath.clampLevel(vinyl),
            brownNoise = AmbientMixerMath.clampLevel(brownNoise),
            ocean = AmbientMixerMath.clampLevel(ocean),
            audioError = null
        )
        syncEngineLifecycle()
    }

    fun silenceAll() {
        _state.update {
            it.copy(
                masterEnabled = false,
                rain = 0f,
                vinyl = 0f,
                brownNoise = 0f,
                ocean = 0f,
                audioError = null
            )
        }
        syncEngineLifecycle()
    }

    private fun syncEngineLifecycle() {
        val shouldRun = AmbientMixerMath.isAudible(_state.value, musicPlaying)
        if (shouldRun && synthJob?.isActive != true) {
            synthJob = scope.launch { runSynthLoop() }
        } else if (!shouldRun && synthJob?.isActive == true) {
            synthJob?.cancel()
            synthJob = null
        }
    }

    private suspend fun runSynthLoop() {
        val sampleRate = AmbientMixerMath.SAMPLE_RATE
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)
        val bufferFrames = (minBuf / 4).coerceIn(1024, 2048)
        val pcm = ShortArray(bufferFrames * 2)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(bufferFrames * 4 * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrElse { err ->
            _state.update { it.copy(masterEnabled = false, audioError = err.message ?: "Unable to start ambient audio") }
            return
        }

        if (track.state != AudioTrack.STATE_INITIALIZED) {
            runCatching { track.release() }
            _state.update { it.copy(masterEnabled = false, audioError = "Audio output unavailable for ambient layers") }
            return
        }

        val rng = Random(System.nanoTime())
        var curRain = 0f
        var curVinyl = 0f
        var curBrown = 0f
        var curOcean = 0f

        var brownL = 0f
        var brownR = 0f
        var rainLpL = 0f
        var rainLpR = 0f
        var vinylHissL = 0f
        var vinylHissR = 0f
        var crackleDecayL = 0f
        var crackleDecayR = 0f
        var oceanPhase = 0.0
        var oceanLpL = 0f
        var oceanLpR = 0f
        val smooth = 0.0025f

        try {
            track.play()
            while (kotlinx.coroutines.currentCoroutineContext().isActive) {
                val st = _state.value
                if (!AmbientMixerMath.isAudible(st, musicPlaying)) break

                val targetRain = AmbientMixerMath.clampLevel(st.rain)
                val targetVinyl = AmbientMixerMath.clampLevel(st.vinyl)
                val targetBrown = AmbientMixerMath.clampLevel(st.brownNoise)
                val targetOcean = AmbientMixerMath.clampLevel(st.ocean)

                for (i in 0 until bufferFrames) {
                    curRain += (targetRain - curRain) * smooth
                    curVinyl += (targetVinyl - curVinyl) * smooth
                    curBrown += (targetBrown - curBrown) * smooth
                    curOcean += (targetOcean - curOcean) * smooth

                    val wL = rng.nextFloat() * 2f - 1f
                    val wR = rng.nextFloat() * 2f - 1f

                    // Rain: filtered noise + occasional subtle droplet shimmer
                    rainLpL = rainLpL * 0.72f + wL * 0.28f
                    rainLpR = rainLpR * 0.72f + wR * 0.28f
                    val dropL = if (rng.nextInt(1400) == 0) (rng.nextFloat() * 0.45f) else 0f
                    val dropR = if (rng.nextInt(1400) == 0) (rng.nextFloat() * 0.45f) else 0f
                    val rainSampleL = (rainLpL * 0.30f + dropL) * curRain
                    val rainSampleR = (rainLpR * 0.30f + dropR) * curRain

                    // Vinyl crackle: warm low hiss + soft dust ticks
                    vinylHissL = vinylHissL * 0.85f + wL * 0.15f
                    vinylHissR = vinylHissR * 0.85f + wR * 0.15f
                    if (rng.nextInt(2600) == 0) crackleDecayL = 0.55f + rng.nextFloat() * 0.35f
                    if (rng.nextInt(2600) == 0) crackleDecayR = 0.55f + rng.nextFloat() * 0.35f
                    crackleDecayL *= 0.90f
                    crackleDecayR *= 0.90f
                    val vinylSampleL = (vinylHissL * 0.08f + crackleDecayL * (rng.nextFloat() * 0.6f + 0.4f) * 0.45f) * curVinyl
                    val vinylSampleR = (vinylHissR * 0.08f + crackleDecayR * (rng.nextFloat() * 0.6f + 0.4f) * 0.45f) * curVinyl

                    // Brown noise: warm integrated random walk
                    brownL = AmbientMixerMath.stepBrown(brownL, wL)
                    brownR = AmbientMixerMath.stepBrown(brownR, wR)
                    val brownSampleL = brownL * 0.55f * curBrown
                    val brownSampleR = brownR * 0.55f * curBrown

                    // Ocean waves: slow rolling surf envelope (~0.11 Hz)
                    oceanPhase += (2.0 * PI * 0.11) / sampleRate
                    if (oceanPhase >= 2.0 * PI) oceanPhase -= 2.0 * PI
                    val waveEnv = (0.35f + 0.65f * ((sin(oceanPhase).toFloat() + 1f) * 0.5f))
                    oceanLpL = oceanLpL * 0.94f + wL * 0.06f
                    oceanLpR = oceanLpR * 0.94f + wR * 0.06f
                    val oceanSampleL = oceanLpL * 0.85f * waveEnv * curOcean
                    val oceanSampleR = oceanLpR * 0.85f * waveEnv * curOcean

                    val mixL = rainSampleL + vinylSampleL + brownSampleL + oceanSampleL
                    val mixR = rainSampleR + vinylSampleR + brownSampleR + oceanSampleR

                    val idx = i * 2
                    pcm[idx] = AmbientMixerMath.softClampPcm(mixL)
                    pcm[idx + 1] = AmbientMixerMath.softClampPcm(mixR)
                }

                track.write(pcm, 0, pcm.size)
            }
        } finally {
            runCatching {
                track.pause()
                track.flush()
                track.stop()
            }
            runCatching { track.release() }
        }
    }
}
