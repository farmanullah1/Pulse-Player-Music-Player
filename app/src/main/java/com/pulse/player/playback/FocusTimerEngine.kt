package com.pulse.player.playback

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class FocusPreset(
    val id: String,
    val label: String,
    val focusMinutes: Int,
    val shortBreakMinutes: Int,
    val longBreakMinutes: Int
) {
    CLASSIC_25_5("classic", "25 / 5", 25, 5, 15),
    DEEP_50_10("deep", "50 / 10", 50, 10, 20),
    SPRINT_15_3("sprint", "15 / 3", 15, 3, 10)
}

enum class FocusPhase(val label: String, val badge: String) {
    FOCUS("Focus Session", "Deep work"),
    SHORT_BREAK("Short Break", "Recharge"),
    LONG_BREAK("Long Break", "Step away")
}

@Immutable
data class FocusTimerState(
    val preset: FocusPreset = FocusPreset.CLASSIC_25_5,
    val phase: FocusPhase = FocusPhase.FOCUS,
    val remainingSec: Int = FocusPreset.CLASSIC_25_5.focusMinutes * 60,
    val totalSec: Int = FocusPreset.CLASSIC_25_5.focusMinutes * 60,
    val isRunning: Boolean = false,
    val completedFocusSessions: Int = 0,
    val autoPauseOnBreak: Boolean = true,
    val chimeEnabled: Boolean = true,
    val pairFocusSoundscape: Boolean = false,
    val lastCompletedLabel: String? = null
) {
    val progress: Float
        get() = FocusTimerMath.progressOf(remainingSec, totalSec)

    val formattedTime: String
        get() = FocusTimerMath.formatClock(remainingSec)
}

object FocusTimerMath {
    const val ROUNDS_BEFORE_LONG_BREAK = 4

    fun durationSeconds(preset: FocusPreset, phase: FocusPhase): Int = when (phase) {
        FocusPhase.FOCUS -> preset.focusMinutes * 60
        FocusPhase.SHORT_BREAK -> preset.shortBreakMinutes * 60
        FocusPhase.LONG_BREAK -> preset.longBreakMinutes * 60
    }

    /**
     * Advances phase state. Every 4th completed FOCUS block transitions to LONG_BREAK.
     */
    fun nextPhaseAfter(currentPhase: FocusPhase, completedFocusSessions: Int): Pair<FocusPhase, Int> {
        return when (currentPhase) {
            FocusPhase.FOCUS -> {
                val updatedCount = completedFocusSessions + 1
                val next = if (updatedCount % ROUNDS_BEFORE_LONG_BREAK == 0) {
                    FocusPhase.LONG_BREAK
                } else {
                    FocusPhase.SHORT_BREAK
                }
                next to updatedCount
            }
            FocusPhase.SHORT_BREAK, FocusPhase.LONG_BREAK -> {
                FocusPhase.FOCUS to completedFocusSessions
            }
        }
    }

    fun progressOf(remainingSec: Int, totalSec: Int): Float {
        if (totalSec <= 0) return 0f
        return (1f - remainingSec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
    }

    fun formatClock(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val m = safe / 60
        val s = safe % 60
        return "%02d:%02d".format(m, s)
    }
}

/**
 * Strictly offline Focus / Pomodoro timer engine with optional synthesized bell chimes,
 * automatic break pause hooks, and optional brown-noise Focus soundscape pairing.
 */
object FocusTimerEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(FocusTimerState())
    val state: StateFlow<FocusTimerState> = _state.asStateFlow()

    private var tickJob: Job? = null
    private var chimeJob: Job? = null

    @Volatile private var onPauseMusic: (() -> Unit)? = null
    @Volatile private var onResumeMusic: (() -> Unit)? = null

    fun bindPlaybackHooks(
        pauseMusic: () -> Unit,
        resumeMusic: () -> Unit
    ) {
        onPauseMusic = pauseMusic
        onResumeMusic = resumeMusic
    }

    fun selectPreset(preset: FocusPreset) {
        tickJob?.cancel()
        tickJob = null
        val total = FocusTimerMath.durationSeconds(preset, FocusPhase.FOCUS)
        _state.update {
            it.copy(
                preset = preset,
                phase = FocusPhase.FOCUS,
                remainingSec = total,
                totalSec = total,
                isRunning = false,
                lastCompletedLabel = null
            )
        }
    }

    fun setAutoPauseOnBreak(enabled: Boolean) {
        _state.update { it.copy(autoPauseOnBreak = enabled) }
    }

    fun setChimeEnabled(enabled: Boolean) {
        _state.update { it.copy(chimeEnabled = enabled) }
    }

    fun setPairFocusSoundscape(enabled: Boolean) {
        _state.update { it.copy(pairFocusSoundscape = enabled) }
        val st = _state.value
        if (enabled && st.isRunning && st.phase == FocusPhase.FOCUS) {
            AmbientSoundEngine.applyMix(
                masterEnabled = true,
                rain = 0.08f,
                vinyl = 0f,
                brownNoise = 0.42f,
                ocean = 0f
            )
        }
    }

    fun toggleRunning() {
        val st = _state.value
        if (st.isRunning) pause() else start()
    }

    fun start() {
        if (tickJob?.isActive == true) return
        val cur = _state.value
        _state.update { it.copy(isRunning = true, lastCompletedLabel = null) }
        if (cur.phase == FocusPhase.FOCUS && cur.pairFocusSoundscape) {
            AmbientSoundEngine.applyMix(
                masterEnabled = true,
                rain = 0.08f,
                vinyl = 0f,
                brownNoise = 0.42f,
                ocean = 0f
            )
        }
        tickJob = scope.launch {
            while (isActive) {
                delay(1_000L)
                var finishedPhase: FocusPhase? = null
                _state.update { s ->
                    if (!s.isRunning) return@update s
                    val nextRemaining = s.remainingSec - 1
                    if (nextRemaining <= 0) {
                        finishedPhase = s.phase
                        val (nextPhase, count) = FocusTimerMath.nextPhaseAfter(s.phase, s.completedFocusSessions)
                        val nextDur = FocusTimerMath.durationSeconds(s.preset, nextPhase)
                        s.copy(
                            phase = nextPhase,
                            remainingSec = nextDur,
                            totalSec = nextDur,
                            isRunning = false,
                            completedFocusSessions = count,
                            lastCompletedLabel = "${s.phase.label} complete"
                        )
                    } else {
                        s.copy(remainingSec = nextRemaining)
                    }
                }
                val done = finishedPhase
                if (done != null) {
                    handlePhaseFinished(done)
                    break
                }
            }
            tickJob = null
        }
    }

    fun pause() {
        tickJob?.cancel()
        tickJob = null
        _state.update { it.copy(isRunning = false) }
    }

    fun resetPhase() {
        tickJob?.cancel()
        tickJob = null
        _state.update {
            val dur = FocusTimerMath.durationSeconds(it.preset, it.phase)
            it.copy(remainingSec = dur, totalSec = dur, isRunning = false, lastCompletedLabel = null)
        }
    }

    fun skipPhase() {
        tickJob?.cancel()
        tickJob = null
        val prevPhase = _state.value.phase
        _state.update {
            val (nextPhase, count) = FocusTimerMath.nextPhaseAfter(it.phase, it.completedFocusSessions)
            val dur = FocusTimerMath.durationSeconds(it.preset, nextPhase)
            it.copy(
                phase = nextPhase,
                remainingSec = dur,
                totalSec = dur,
                isRunning = false,
                completedFocusSessions = count,
                lastCompletedLabel = null
            )
        }
        applyPhaseSideEffects(prevPhase, _state.value)
    }

    fun previewChime() {
        playSynthesizedChime(rising = true)
    }

    private fun handlePhaseFinished(completedPhase: FocusPhase) {
        val next = _state.value
        if (next.chimeEnabled) {
            playSynthesizedChime(rising = completedPhase != FocusPhase.FOCUS)
        }
        applyPhaseSideEffects(completedPhase, next)
    }

    private fun applyPhaseSideEffects(completedPhase: FocusPhase, next: FocusTimerState) {
        if (next.phase != FocusPhase.FOCUS) {
            if (next.autoPauseOnBreak) {
                runCatching { onPauseMusic?.invoke() }
            }
            if (next.pairFocusSoundscape && AmbientSoundEngine.state.value.hasAudibleLayers) {
                AmbientSoundEngine.setMasterEnabled(false)
            }
        } else if (completedPhase != FocusPhase.FOCUS) {
            if (next.autoPauseOnBreak) {
                runCatching { onResumeMusic?.invoke() }
            }
        }
    }

    /**
     * Synthesizes a warm two-note harmonic bell chime completely offline via AudioTrack.
     */
    private fun playSynthesizedChime(rising: Boolean) {
        chimeJob?.cancel()
        chimeJob = scope.launch {
            runCatching {
                val sampleRate = 44_100
                val totalMs = 950
                val frames = (sampleRate * totalMs) / 1000
                val pcm = ShortArray(frames)
                val f1 = if (rising) 523.25 else 659.25 // C5 or E5
                val f2 = if (rising) 659.25 else 523.25

                for (i in 0 until frames) {
                    val t = i.toDouble() / sampleRate
                    val env1 = if (t < 0.015) t / 0.015 else exp(-(t - 0.015) * 4.5)
                    val tone1 = (sin(2.0 * PI * f1 * t) * 0.72 + sin(2.0 * PI * (f1 * 2.0) * t) * 0.18) * env1

                    val t2 = t - 0.22
                    val tone2 = if (t2 > 0.0) {
                        val env2 = if (t2 < 0.015) t2 / 0.015 else exp(-(t2 - 0.015) * 4.2)
                        (sin(2.0 * PI * f2 * t2) * 0.78 + sin(2.0 * PI * (f2 * 2.0) * t2) * 0.14) * env2
                    } else 0.0

                    val sample = ((tone1 + tone2) * 0.35).coerceIn(-0.95, 0.95)
                    pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    track.write(pcm, 0, pcm.size)
                    track.play()
                    delay(totalMs + 120L)
                }
                track.release()
            }
        }
    }

    fun resetForTest() {
        tickJob?.cancel()
        tickJob = null
        chimeJob?.cancel()
        chimeJob = null
        _state.value = FocusTimerState()
    }
}
