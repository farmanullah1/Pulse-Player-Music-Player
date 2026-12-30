package com.pulse.player.ui.util

import androidx.compose.runtime.Immutable
import com.pulse.player.data.db.PlaylistEntity
import com.pulse.player.playback.Track

enum class PaletteCategory(val label: String) {
    ACTION("Quick Actions"),
    PLAYLIST("Playlists"),
    TRACK("Songs")
}

@Immutable
sealed interface PaletteEntry {
    val key: String
    val title: String
    val subtitle: String
    val category: PaletteCategory
    val searchTerms: String

    data class Action(
        override val key: String,
        override val title: String,
        override val subtitle: String,
        val iconKey: String,
        override val searchTerms: String = "$title $subtitle",
        val onInvoke: () -> Unit
    ) : PaletteEntry {
        override val category: PaletteCategory = PaletteCategory.ACTION
    }

    data class Playlist(
        val playlist: PlaylistEntity,
        override val title: String = playlist.name,
        override val subtitle: String = "Open custom playlist"
    ) : PaletteEntry {
        override val key: String = "playlist_${playlist.id}"
        override val category: PaletteCategory = PaletteCategory.PLAYLIST
        override val searchTerms: String = "${playlist.name} playlist"
    }

    data class Song(
        val track: Track,
        override val title: String = track.title,
        override val subtitle: String = track.artist.ifBlank { "Local Track" }
    ) : PaletteEntry {
        override val key: String = "track_${track.id}"
        override val category: PaletteCategory = PaletteCategory.TRACK
        override val searchTerms: String = "${track.title} ${track.artist} ${track.album}"
    }
}

object CommandPaletteMatcher {
    fun filter(
        query: String,
        actions: List<PaletteEntry.Action>,
        playlists: List<PlaylistEntity>,
        tracks: List<Track>,
        maxTracksWhenEmpty: Int = 6,
        maxTracksWhenSearching: Int = 12
    ): List<PaletteEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            return buildList {
                addAll(actions)
                addAll(playlists.take(4).map { PaletteEntry.Playlist(it) })
                addAll(tracks.take(maxTracksWhenEmpty).map { PaletteEntry.Song(it) })
            }
        }

        val tokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }

        fun score(text: String, title: String): Int {
            val lowerText = text.lowercase()
            val lowerTitle = title.lowercase()
            if (!tokens.all { lowerText.contains(it) }) return -1
            return when {
                lowerTitle.startsWith(q) -> 300
                lowerTitle.contains(q) -> 200
                lowerText.startsWith(q) -> 120
                else -> 60
            }
        }

        val matchedActions = actions
            .mapNotNull { a -> score(a.searchTerms, a.title).takeIf { it > 0 }?.let { it to a } }
            .sortedByDescending { it.first }
            .map { it.second }

        val matchedPlaylists = playlists
            .map { PaletteEntry.Playlist(it) }
            .mapNotNull { p -> score(p.searchTerms, p.title).takeIf { it > 0 }?.let { it to p } }
            .sortedByDescending { it.first }
            .map { it.second }

        val matchedTracks = tracks
            .map { PaletteEntry.Song(it) }
            .mapNotNull { s -> score(s.searchTerms, s.title).takeIf { it > 0 }?.let { it to s } }
            .sortedByDescending { it.first }
            .take(maxTracksWhenSearching)
            .map { it.second }

        return matchedActions + matchedPlaylists + matchedTracks
    }
}
