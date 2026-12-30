package com.pulse.player.library

import androidx.compose.runtime.Immutable
import com.pulse.player.data.db.ArtistStat
import com.pulse.player.data.db.TrackEntity

@Immutable
data class ListeningPersona(
    val title: String,
    val description: String
)

@Immutable
sealed interface WrappedSlide {
    val id: String
    val eyebrow: String
    val headline: String
    val subline: String

    data class Intro(
        override val eyebrow: String,
        override val headline: String,
        override val subline: String,
        val periodTitle: String
    ) : WrappedSlide {
        override val id: String = "intro"
    }

    data class TimeAndPersona(
        override val eyebrow: String,
        override val headline: String,
        override val subline: String,
        val totalMinutes: Long,
        val distinctTracks: Int,
        val distinctArtists: Int,
        val persona: ListeningPersona
    ) : WrappedSlide {
        override val id: String = "time_persona"
    }

    data class TopTrack(
        override val eyebrow: String,
        override val headline: String,
        override val subline: String,
        val track: TrackEntity,
        val plays: Int
    ) : WrappedSlide {
        override val id: String = "top_track"
    }

    data class TopArtist(
        override val eyebrow: String,
        override val headline: String,
        override val subline: String,
        val artist: ArtistStat
    ) : WrappedSlide {
        override val id: String = "top_artist"
    }

    data class PeakRhythm(
        override val eyebrow: String,
        override val headline: String,
        override val subline: String,
        val dominantLabel: String,
        val topGenre: String?,
        val peakBucketLabel: String?
    ) : WrappedSlide {
        override val id: String = "peak_rhythm"
    }

    data class StreakSummary(
        override val eyebrow: String,
        override val headline: String,
        override val subline: String,
        val currentDays: Int,
        val bestDays: Int,
        val activeDays: Int,
        val badges: List<String>
    ) : WrappedSlide {
        override val id: String = "streak"
    }

    data class Empty(
        override val eyebrow: String = "YOUR STORY",
        override val headline: String = "Play a few songs first",
        override val subline: String = "Once you listen offline, Pulse builds your personal wrapped story automatically."
    ) : WrappedSlide {
        override val id: String = "empty"
    }
}

object WrappedStoryBuilder {
    fun classifyPersona(
        totalMs: Long,
        circadian: CircadianBreakdown,
        distinctTracks: Int,
        topTrackPlays: Int
    ): ListeningPersona {
        val total = circadian.totalMs.coerceAtLeast(1L)
        return when {
            topTrackPlays >= 20 -> ListeningPersona(
                title = "The Devoted Looper",
                description = "When you find a favorite track, you really live inside it."
            )
            circadian.nightMs.toDouble() / total >= 0.38 -> ListeningPersona(
                title = "The Night Owl",
                description = "Your headphones come alive after dark when everything else slows down."
            )
            circadian.morningMs.toDouble() / total >= 0.38 -> ListeningPersona(
                title = "The Dawn Selector",
                description = "You set the tone of your whole day before noon hits."
            )
            distinctTracks >= 40 -> ListeningPersona(
                title = "The Crate Explorer",
                description = "Wide taste, fresh rotations, and zero patience for stale queues."
            )
            totalMs >= 10 * 3_600_000L -> ListeningPersona(
                title = "The Sound Enthusiast",
                description = "Music isn't background noise—it's the soundtrack of your routine."
            )
            else -> ListeningPersona(
                title = "The Mood Curator",
                description = "Every session is intentional, balanced, and purely yours."
            )
        }
    }

    fun build(
        periodTitle: String,
        totalMs: Long,
        topTracks: List<Pair<TrackEntity, Int>>,
        topArtists: List<ArtistStat>,
        badges: List<String>,
        analytics: RecapAnalytics,
        streaks: StreakStats
    ): List<WrappedSlide> {
        if (totalMs <= 0L && topTracks.isEmpty() && topArtists.isEmpty()) {
            return listOf(WrappedSlide.Empty())
        }

        val totalMinutes = (totalMs / 60_000L).coerceAtLeast(1L)
        val hoursLabel = if (totalMinutes >= 60L) {
            val h = totalMinutes / 60L
            val m = totalMinutes % 60L
            if (m > 0L) "${h}h ${m}m" else "${h} hours"
        } else {
            "$totalMinutes min"
        }

        val topTrackEntry = topTracks.firstOrNull()
        val topArtistEntry = topArtists.firstOrNull()
        val persona = classifyPersona(
            totalMs = totalMs,
            circadian = analytics.circadian,
            distinctTracks = analytics.distinctTracks,
            topTrackPlays = topTrackEntry?.second ?: 0
        )

        return buildList {
            add(
                WrappedSlide.Intro(
                    eyebrow = "PULSE WRAPPED",
                    headline = periodTitle,
                    subline = "A quick offline snapshot of the songs that shaped your sessions.",
                    periodTitle = periodTitle
                )
            )
            add(
                WrappedSlide.TimeAndPersona(
                    eyebrow = "TIME IN SOUND",
                    headline = hoursLabel,
                    subline = "${analytics.distinctTracks} tracks · ${analytics.distinctArtists} artists",
                    totalMinutes = totalMinutes,
                    distinctTracks = analytics.distinctTracks,
                    distinctArtists = analytics.distinctArtists,
                    persona = persona
                )
            )
            if (topTrackEntry != null) {
                add(
                    WrappedSlide.TopTrack(
                        eyebrow = "#1 SONG ON REPEAT",
                        headline = topTrackEntry.first.title,
                        subline = "${topTrackEntry.first.artist} · ${topTrackEntry.second} plays",
                        track = topTrackEntry.first,
                        plays = topTrackEntry.second
                    )
                )
            }
            if (topArtistEntry != null) {
                add(
                    WrappedSlide.TopArtist(
                        eyebrow = "TOP ARTIST",
                        headline = topArtistEntry.artist,
                        subline = "${topArtistEntry.plays} plays · ${(topArtistEntry.ms / 60_000L).coerceAtLeast(1L)} min listened",
                        artist = topArtistEntry
                    )
                )
            }
            add(
                WrappedSlide.PeakRhythm(
                    eyebrow = "LISTENING RHYTHM",
                    headline = analytics.circadian.dominantLabel().substringBefore(" ("),
                    subline = buildString {
                        analytics.topGenres.firstOrNull()?.let { append("Top genre: ${it.genre}") }
                        analytics.peakBucketLabel?.let {
                            if (isNotEmpty()) append(" · ")
                            append("Peak: $it")
                        }
                        if (isEmpty()) append("Your sessions flowed across the day.")
                    },
                    dominantLabel = analytics.circadian.dominantLabel(),
                    topGenre = analytics.topGenres.firstOrNull()?.genre,
                    peakBucketLabel = analytics.peakBucketLabel
                )
            )
            add(
                WrappedSlide.StreakSummary(
                    eyebrow = "CONSISTENCY & BADGES",
                    headline = if (streaks.currentDays > 0) "${streaks.currentDays}-day streak" else "${streaks.activeDays} active days",
                    subline = if (streaks.bestDays > 0) "Personal best: ${streaks.bestDays} days" else "Keep listening to build your streak.",
                    currentDays = streaks.currentDays,
                    bestDays = streaks.bestDays,
                    activeDays = streaks.activeDays,
                    badges = badges.ifEmpty { listOf(persona.title) }
                )
            )
        }
    }
}
