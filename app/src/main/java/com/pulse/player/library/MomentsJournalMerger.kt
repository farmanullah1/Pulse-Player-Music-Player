package com.pulse.player.library

import androidx.compose.runtime.Immutable
import com.pulse.player.data.db.BookmarkEntity
import com.pulse.player.playback.Track
import com.pulse.player.ui.util.ClipRangeMath

@Immutable
data class SongMomentEntry(
    val id: String,
    val bookmarkId: Long?,
    val trackId: String,
    val trackTitle: String,
    val trackArtist: String,
    val trackUri: String?,
    val positionMs: Long?,
    val text: String,
    val timestampMs: Long,
    val isNote: Boolean
)

object MomentsJournalMerger {
    fun merge(
        bookmarks: List<BookmarkEntity>,
        notesByTrackId: Map<String, String>,
        tracksById: Map<String, Track>,
        query: String = ""
    ): List<SongMomentEntry> {
        val q = query.trim().lowercase()
        val combined = mutableListOf<SongMomentEntry>()

        bookmarks.forEach { bm ->
            // Exclude internal [CLIP:start-end] loop bookmarks so Journal focuses on memories & moments
            if (ClipRangeMath.decodeLabel(bm.label) != null) return@forEach
            val track = tracksById[bm.trackId]
            val title = track?.title ?: "Track"
            val artist = track?.artist ?: "Unknown Artist"
            val cleanText = bm.label.trim().ifBlank { "Saved listening moment" }
            combined.add(
                SongMomentEntry(
                    id = "bm:${bm.id}",
                    bookmarkId = bm.id,
                    trackId = bm.trackId,
                    trackTitle = title,
                    trackArtist = artist,
                    trackUri = track?.uri,
                    positionMs = bm.positionMs.coerceAtLeast(0L),
                    text = cleanText,
                    timestampMs = bm.createdAtMs,
                    isNote = false
                )
            )
        }

        notesByTrackId.forEach { (trackId, note) ->
            val trimmed = note.trim()
            if (trimmed.isEmpty()) return@forEach
            val track = tracksById[trackId]
            val title = track?.title ?: "Track"
            val artist = track?.artist ?: "Unknown Artist"
            combined.add(
                SongMomentEntry(
                    id = "note:$trackId",
                    bookmarkId = null,
                    trackId = trackId,
                    trackTitle = title,
                    trackArtist = artist,
                    trackUri = track?.uri,
                    positionMs = null,
                    text = trimmed,
                    timestampMs = track?.dateAddedMs ?: 0L,
                    isNote = true
                )
            )
        }

        val sorted = combined.sortedWith(
            compareByDescending<SongMomentEntry> { if (it.isNote) 0 else 1 }
                .thenByDescending { it.timestampMs }
        )

        if (q.isEmpty()) return sorted
        return sorted.filter {
            it.text.lowercase().contains(q) ||
                it.trackTitle.lowercase().contains(q) ||
                it.trackArtist.lowercase().contains(q)
        }
    }
}
