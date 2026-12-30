package com.pulse.player.playback

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class RoutineMode(val label: String) {
    WIND_DOWN("Wind-Down"),
    SUNRISE("Sunrise")
}

@Immutable
data class ListeningRoutine(
    val id: String,
    val name: String,
    val mode: RoutineMode,
    val durationMinutes: Int, // ramp duration for sunrise or countdown for wind-down
    val delayMinutes: Int,    // optional delay before sunrise begins
    val ambientRain: Boolean = false,
    val ambientOcean: Boolean = false,
    val ambientBrown: Boolean = false,
    val targetPlaylistId: Long? = null
)

@Immutable
data class ActiveRoutineState(
    val routine: ListeningRoutine? = null,
    val remainingSec: Int = 0,
    val totalSec: Int = 0,
    val inDelayPhase: Boolean = false,
    val volumeScale: Float = 1f,
    val glowProgress: Float = 0f
) {
    val isActive: Boolean get() = routine != null && totalSec > 0
}

object RoutineRampMath {
    /** Computes smooth volume scale (0.05..1.0) for a given elapsed fraction (0..1). */
    fun volumeScale(mode: RoutineMode, progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return when (mode) {
            RoutineMode.WIND_DOWN -> (1f - p * 0.92f).coerceIn(0.08f, 1f)
            RoutineMode.SUNRISE -> (0.08f + p * 0.92f).coerceIn(0.08f, 1f)
        }
    }

    fun formatCountdown(totalSec: Int): String {
        val s = totalSec.coerceAtLeast(0)
        val m = s / 60
        val rem = s % 60
        return "%02d:%02d".format(m, rem)
    }
}

object RoutineRampEngine {
    private const val PREFS = "pulse_listening_routines"
    private const val KEY_JSON = "routines_v1"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private var loaded = false

    private val _routines = MutableStateFlow<List<ListeningRoutine>>(defaultRoutines())
    val routines: StateFlow<List<ListeningRoutine>> = _routines.asStateFlow()

    private val _active = MutableStateFlow(ActiveRoutineState())
    val active: StateFlow<ActiveRoutineState> = _active.asStateFlow()

    fun defaultRoutines(): List<ListeningRoutine> = listOf(
        ListeningRoutine(
            id = "preset_wind_down",
            name = "Evening Drift",
            mode = RoutineMode.WIND_DOWN,
            durationMinutes = 20,
            delayMinutes = 0,
            ambientRain = true
        ),
        ListeningRoutine(
            id = "preset_sunrise",
            name = "Gentle Sunrise",
            mode = RoutineMode.SUNRISE,
            durationMinutes = 5,
            delayMinutes = 10,
            ambientOcean = true
        )
    )

    fun ensureLoaded(ctx: Context) {
        if (loaded) return
        loaded = true
        val raw = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_JSON, null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            val parsed = (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val mode = runCatching { RoutineMode.valueOf(obj.optString("mode")) }.getOrDefault(RoutineMode.WIND_DOWN)
                ListeningRoutine(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    name = obj.optString("name").ifBlank { mode.label },
                    mode = mode,
                    durationMinutes = obj.optInt("durationMinutes", 15).coerceIn(1, 120),
                    delayMinutes = obj.optInt("delayMinutes", 0).coerceIn(0, 720),
                    ambientRain = obj.optBoolean("ambientRain", false),
                    ambientOcean = obj.optBoolean("ambientOcean", false),
                    ambientBrown = obj.optBoolean("ambientBrown", false),
                    targetPlaylistId = if (obj.has("targetPlaylistId") && !obj.isNull("targetPlaylistId")) obj.optLong("targetPlaylistId") else null
                )
            }
            if (parsed.isNotEmpty()) _routines.value = parsed
        }
    }

    fun saveRoutine(ctx: Context, routine: ListeningRoutine) {
        ensureLoaded(ctx)
        val current = _routines.value.toMutableList()
        val idx = current.indexOfFirst { it.id == routine.id }
        if (idx >= 0) current[idx] = routine else current.add(0, routine)
        _routines.value = current
        persist(ctx, current)
    }

    fun deleteRoutine(ctx: Context, id: String) {
        ensureLoaded(ctx)
        val next = _routines.value.filterNot { it.id == id }
        _routines.value = next.ifEmpty { defaultRoutines() }
        persist(ctx, _routines.value)
    }

    private fun persist(ctx: Context, list: List<ListeningRoutine>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("name", r.name)
                    put("mode", r.mode.name)
                    put("durationMinutes", r.durationMinutes)
                    put("delayMinutes", r.delayMinutes)
                    put("ambientRain", r.ambientRain)
                    put("ambientOcean", r.ambientOcean)
                    put("ambientBrown", r.ambientBrown)
                    if (r.targetPlaylistId != null) put("targetPlaylistId", r.targetPlaylistId)
                }
            )
        }
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_JSON, arr.toString()).apply()
    }

    fun start(
        routine: ListeningRoutine,
        onApplyVolume: (Float) -> Unit,
        onPhaseStart: (RoutineMode) -> Unit,
        onComplete: (RoutineMode) -> Unit
    ) {
        tickerJob?.cancel()
        val delaySec = if (routine.mode == RoutineMode.SUNRISE) routine.delayMinutes * 60 else 0
        val rampSec = (routine.durationMinutes * 60).coerceAtLeast(30)
        val total = delaySec + rampSec

        if (routine.ambientRain || routine.ambientOcean || routine.ambientBrown) {
            AmbientSoundEngine.applyMix(
                masterEnabled = true,
                rain = if (routine.ambientRain) 0.45f else 0f,
                vinyl = 0f,
                brownNoise = if (routine.ambientBrown) 0.35f else 0f,
                ocean = if (routine.ambientOcean) 0.45f else 0f
            )
        }

        if (delaySec == 0) {
            onPhaseStart(routine.mode)
        }

        _active.value = ActiveRoutineState(
            routine = routine,
            remainingSec = total,
            totalSec = total,
            inDelayPhase = delaySec > 0,
            volumeScale = if (routine.mode == RoutineMode.SUNRISE) 0.08f else 1f,
            glowProgress = 0f
        )

        tickerJob = scope.launch {
            var remaining = total
            var sunriseStarted = delaySec == 0
            while (remaining > 0) {
                delay(1_000L)
                remaining -= 1
                val inDelay = remaining > rampSec
                if (!inDelay && !sunriseStarted) {
                    sunriseStarted = true
                    onPhaseStart(routine.mode)
                }
                val rampProgress = if (inDelay) 0f else ((rampSec - remaining).toFloat() / rampSec.toFloat()).coerceIn(0f, 1f)
                val vol = if (inDelay) 0.08f else RoutineRampMath.volumeScale(routine.mode, rampProgress)
                if (!inDelay) onApplyVolume(vol)
                _active.value = ActiveRoutineState(
                    routine = routine,
                    remainingSec = remaining,
                    totalSec = total,
                    inDelayPhase = inDelay,
                    volumeScale = vol,
                    glowProgress = rampProgress
                )
            }
            if (routine.mode == RoutineMode.WIND_DOWN) {
                AmbientSoundEngine.applyMix(false, 0f, 0f, 0f, 0f)
            }
            onApplyVolume(1f)
            _active.value = ActiveRoutineState()
            onComplete(routine.mode)
        }
    }

    fun cancel(onRestoreVolume: () -> Unit = {}) {
        tickerJob?.cancel()
        tickerJob = null
        _active.value = ActiveRoutineState()
        onRestoreVolume()
    }
}
