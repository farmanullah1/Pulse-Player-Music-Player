package com.pulse.player.data.settings

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ListeningMode(
    val id: String,
    val label: String,
    val summary: String,
    val ambientRain: Float,
    val ambientVinyl: Float,
    val ambientBrown: Float,
    val ambientOcean: Float,
    val recommendedCrossfadeSec: Int,
    val recommendedSleepMin: Int?
) {
    SLEEP(
        id = "sleep",
        label = "Sleep",
        summary = "Soft rain, ocean surf & 30m sleep fade",
        ambientRain = 0.42f,
        ambientVinyl = 0f,
        ambientBrown = 0.14f,
        ambientOcean = 0.36f,
        recommendedCrossfadeSec = 6,
        recommendedSleepMin = 30
    ),
    FOCUS(
        id = "focus",
        label = "Focus",
        summary = "Warm brown noise & calm crossfade",
        ambientRain = 0.12f,
        ambientVinyl = 0.08f,
        ambientBrown = 0.48f,
        ambientOcean = 0f,
        recommendedCrossfadeSec = 3,
        recommendedSleepMin = null
    ),
    GYM(
        id = "gym",
        label = "Gym",
        summary = "Crisp zero-gap transitions & pure music",
        ambientRain = 0f,
        ambientVinyl = 0f,
        ambientBrown = 0f,
        ambientOcean = 0f,
        recommendedCrossfadeSec = 2,
        recommendedSleepMin = null
    ),
    NIGHT_DRIVE(
        id = "night_drive",
        label = "Night Drive",
        summary = "Subtle vinyl warmth & smooth 5s crossfade",
        ambientRain = 0.14f,
        ambientVinyl = 0.24f,
        ambientBrown = 0f,
        ambientOcean = 0f,
        recommendedCrossfadeSec = 5,
        recommendedSleepMin = null
    )
}

@Immutable
data class ListeningModeSnapshot(
    val ambientMaster: Boolean,
    val ambientRain: Float,
    val ambientVinyl: Float,
    val ambientBrown: Float,
    val ambientOcean: Float,
    val crossfadeSeconds: Int,
    val skinId: String
)

@Immutable
data class ListeningModeState(
    val activeMode: ListeningMode? = null,
    val previousSnapshot: ListeningModeSnapshot? = null
)

/**
 * Pure state machine managing one-tap Listening Mode activation and clean rollback.
 */
object ListeningModeController {
    private val _state = MutableStateFlow(ListeningModeState())
    val state: StateFlow<ListeningModeState> = _state.asStateFlow()

    fun toggle(
        mode: ListeningMode,
        currentSnapshot: ListeningModeSnapshot
    ): Pair<ListeningModeState, ListeningModeSnapshot?> {
        val current = _state.value
        return if (current.activeMode == mode) {
            val restore = current.previousSnapshot
            val cleared = ListeningModeState(activeMode = null, previousSnapshot = null)
            _state.value = cleared
            cleared to restore
        } else {
            val keptSnapshot = current.previousSnapshot ?: currentSnapshot
            val next = ListeningModeState(activeMode = mode, previousSnapshot = keptSnapshot)
            _state.value = next
            next to null
        }
    }

    fun revert(): ListeningModeSnapshot? {
        val restore = _state.value.previousSnapshot
        _state.value = ListeningModeState(activeMode = null, previousSnapshot = null)
        return restore
    }

    fun resetForTest() {
        _state.value = ListeningModeState()
    }
}
