package com.pulse.player.library

import androidx.compose.runtime.Immutable

@Immutable
data class TrophyProgress(
    val id: String,
    val title: String,
    val description: String,
    val iconKey: String,
    val current: Int,
    val target: Int
) {
    val progress: Float
        get() = if (target <= 0) 0f else (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)

    val unlocked: Boolean
        get() = current >= target
}

object TrophyEvaluator {
    fun evaluate(
        totalPlays: Int,
        bestStreakDays: Int,
        distinctTracks: Int,
        nightMinutes: Int,
        morningMinutes: Int,
        completedFocusSessions: Int,
        quizBestStreak: Int,
        favoritesCount: Int
    ): List<TrophyProgress> = listOf(
        TrophyProgress(
            id = "first_spin",
            title = "First Spin",
            description = "Play your first song offline in Pulse.",
            iconKey = "music",
            current = totalPlays.coerceAtMost(1),
            target = 1
        ),
        TrophyProgress(
            id = "streak_7",
            title = "7-Day Rhythm",
            description = "Listen for 7 consecutive days.",
            iconKey = "streak",
            current = bestStreakDays.coerceAtMost(7),
            target = 7
        ),
        TrophyProgress(
            id = "streak_30",
            title = "30-Day Devotion",
            description = "Keep your music streak alive for a full month.",
            iconKey = "crown",
            current = bestStreakDays.coerceAtMost(30),
            target = 30
        ),
        TrophyProgress(
            id = "night_owl",
            title = "Night Owl",
            description = "Log 60 minutes of late-night listening (10PM–5AM).",
            iconKey = "night",
            current = nightMinutes.coerceAtMost(60),
            target = 60
        ),
        TrophyProgress(
            id = "morning_riser",
            title = "Morning Riser",
            description = "Log 60 minutes of morning listening (5AM–12PM).",
            iconKey = "sun",
            current = morningMinutes.coerceAtMost(60),
            target = 60
        ),
        TrophyProgress(
            id = "crate_digger",
            title = "Crate Digger",
            description = "Explore 25 distinct tracks from your library.",
            iconKey = "explore",
            current = distinctTracks.coerceAtMost(25),
            target = 25
        ),
        TrophyProgress(
            id = "focus_master",
            title = "Focus Master",
            description = "Complete 4 Focus Timer sessions.",
            iconKey = "timer",
            current = completedFocusSessions.coerceAtMost(4),
            target = 4
        ),
        TrophyProgress(
            id = "curator",
            title = "Taste Curator",
            description = "Favorite 5 tracks or nail a 3-song quiz streak.",
            iconKey = "star",
            current = maxOf(favoritesCount, quizBestStreak * 2).coerceAtMost(5),
            target = 5
        )
    )
}
