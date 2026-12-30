package com.pulse.player.library

import androidx.compose.runtime.Immutable
import com.pulse.player.playback.Track

enum class DaySlot(
    val greeting: String,
    val subtitle: String,
    val mixLabel: String
) {
    MORNING(
        greeting = "Good morning",
        subtitle = "Start bright with a smooth hand-picked rotation.",
        mixLabel = "Morning Warmup"
    ),
    AFTERNOON(
        greeting = "Good afternoon",
        subtitle = "Keep your momentum going with steady grooves.",
        mixLabel = "Afternoon Flow"
    ),
    EVENING(
        greeting = "Good evening",
        subtitle = "Ease into golden-hour sounds and favorites.",
        mixLabel = "Evening Unwind"
    ),
    LATE_NIGHT(
        greeting = "Late night session",
        subtitle = "Dim the screen, soften the edges, press play.",
        mixLabel = "After Hours Mix"
    )
}

@Immutable
data class DayHeroModel(
    val slot: DaySlot,
    val mixTracks: List<Track>,
    val throwbackTrack: Track?
)

object DayGreetingPlanner {
    fun slotForHour(hourOfDay: Int): DaySlot = when (hourOfDay.coerceIn(0, 23)) {
        in 5..11 -> DaySlot.MORNING
        in 12..16 -> DaySlot.AFTERNOON
        in 17..21 -> DaySlot.EVENING
        else -> DaySlot.LATE_NIGHT
    }

    fun build(
        hourOfDay: Int,
        tracks: List<Track>,
        favorites: List<Track>,
        recentOrTop: List<Track>
    ): DayHeroModel {
        val slot = slotForHour(hourOfDay)
        val mix = when (slot) {
            DaySlot.MORNING -> (favorites + tracks).distinctBy { it.id }.take(10)
            DaySlot.AFTERNOON -> tracks.sortedByDescending { it.durationMs }.take(10)
            DaySlot.EVENING -> (recentOrTop + favorites + tracks).distinctBy { it.id }.take(10)
            DaySlot.LATE_NIGHT -> tracks.sortedBy { it.durationMs }.take(10)
        }
        val throwback = recentOrTop.firstOrNull { it.uri.isNotBlank() }
            ?: favorites.firstOrNull { it.uri.isNotBlank() }
            ?: tracks.lastOrNull { it.uri.isNotBlank() }

        return DayHeroModel(
            slot = slot,
            mixTracks = mix,
            throwbackTrack = throwback
        )
    }
}
