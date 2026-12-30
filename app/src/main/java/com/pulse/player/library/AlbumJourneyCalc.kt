package com.pulse.player.library

import androidx.compose.runtime.Immutable
import com.pulse.player.playback.Track

@Immutable
data class AlbumHeatEntry(
    val trackId: String,
    val plays: Int,
    val heatFraction: Float
)

@Immutable
data class AlbumJourneySummary(
    val totalTracks: Int,
    val heardTracks: Int,
    val completionFraction: Float,
    val unplayedCount: Int,
    val heatEntries: List<AlbumHeatEntry>,
    val unplayedFirstQueue: List<Track>
)

object AlbumJourneyCalc {
    fun build(
        albumTracks: List<Track>,
        playCountByTrackId: Map<String, Int>
    ): AlbumJourneySummary {
        if (albumTracks.isEmpty()) {
            return AlbumJourneySummary(
                totalTracks = 0,
                heardTracks = 0,
                completionFraction = 0f,
                unplayedCount = 0,
                heatEntries = emptyList(),
                unplayedFirstQueue = emptyList()
            )
        }

        val maxPlays = albumTracks.maxOf { playCountByTrackId[it.id] ?: 0 }.coerceAtLeast(1)
        val entries = albumTracks.map { t ->
            val p = (playCountByTrackId[t.id] ?: 0).coerceAtLeast(0)
            AlbumHeatEntry(
                trackId = t.id,
                plays = p,
                heatFraction = if (p == 0) 0.12f else (0.28f + 0.72f * (p.toFloat() / maxPlays.toFloat())).coerceIn(0f, 1f)
            )
        }
        val heardCount = entries.count { it.plays > 0 }
        val unplayed = albumTracks.filter { (playCountByTrackId[it.id] ?: 0) == 0 }
        val alreadyHeard = albumTracks.filter { (playCountByTrackId[it.id] ?: 0) > 0 }

        return AlbumJourneySummary(
            totalTracks = albumTracks.size,
            heardTracks = heardCount,
            completionFraction = (heardCount.toFloat() / albumTracks.size.toFloat()).coerceIn(0f, 1f),
            unplayedCount = unplayed.size,
            heatEntries = entries,
            unplayedFirstQueue = unplayed + alreadyHeard
        )
    }

    fun completionFraction(trackIds: List<String>, unplayedIds: Set<String>): Float {
        if (trackIds.isEmpty()) return 0f
        val heard = trackIds.count { it !in unplayedIds }
        return (heard.toFloat() / trackIds.size.toFloat()).coerceIn(0f, 1f)
    }
}
