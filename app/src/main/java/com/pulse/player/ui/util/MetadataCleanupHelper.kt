package com.pulse.player.ui.util

import com.pulse.player.playback.Track

data class TitleCleanupSuggestion(
    val trackId: String,
    val oldTitle: String,
    val newTitle: String
)

data class SearchQuickFilterState(
    val hiResOnly: Boolean = false,
    val favoritesOnly: Boolean = false,
    val topRatedOnly: Boolean = false,
    val withLyricsOnly: Boolean = false,
    val unplayedOnly: Boolean = false,
    val shortOnly: Boolean = false,
    val longOnly: Boolean = false
) {
    val activeCount: Int
        get() = listOf(
            hiResOnly,
            favoritesOnly,
            topRatedOnly,
            withLyricsOnly,
            unplayedOnly,
            shortOnly,
            longOnly
        ).count { it }

    val hasAnyActive: Boolean get() = activeCount > 0
}

/**
 * Pure, testable helpers for smart title cleanup and unified search quick filtering.
 */
object MetadataCleanupHelper {

    private val CLUTTER_PATTERNS = listOf(
        Regex("""\s*[\(\[](?:official\s+)?(?:music\s+)?(?:video|audio|lyric(?:s)?(?:\s+video)?|visualizer|hq|hd|4k|8d|remaster(?:ed)?\s*\d{0,4}\s*(?:audio|video)|mv|m/v|full\s+song|full\s+audio)[\)\]]""", RegexOption.IGNORE_CASE),
        Regex("""\s+[-|]\s+(?:official\s+)?(?:music\s+)?(?:video|audio|lyric(?:s)?(?:\s+video)?|hd|hq)$""", RegexOption.IGNORE_CASE),
        Regex("""\s*\.(?:mp3|flac|wav|m4a|ogg|opus|aac)$""", RegexOption.IGNORE_CASE)
    )

    private val MULTI_SPACE = Regex("""\s{2,}""")
    private val TRAILING_NOISE = Regex("""[\s\-_|]+$""")
    private val LEADING_NOISE = Regex("""^[\s\-_|]+""")

    /**
     * Cleans common filename/streaming clutter from a track title without altering meaningful subtitles.
     */
    fun cleanMessyTitle(rawTitle: String): String {
        var result = rawTitle.replace('_', ' ').trim()
        for (pattern in CLUTTER_PATTERNS) {
            result = pattern.replace(result, "")
        }
        result = MULTI_SPACE.replace(result, " ")
        result = LEADING_NOISE.replace(result, "")
        result = TRAILING_NOISE.replace(result, "")
        result = result.trim()
        return if (result.isBlank()) rawTitle.trim() else result
    }

    /**
     * Finds tracks whose titles benefit from automated cleanup.
     */
    fun findMessyTitleSuggestions(tracks: List<Track>): List<TitleCleanupSuggestion> {
        return tracks.mapNotNull { track ->
            val old = track.title
            if (old.isBlank()) return@mapNotNull null
            val cleaned = cleanMessyTitle(old)
            if (cleaned.isNotBlank() && cleaned != old) {
                TitleCleanupSuggestion(
                    trackId = track.id,
                    oldTitle = old,
                    newTitle = cleaned
                )
            } else {
                null
            }
        }
    }

    fun isHiResTrack(track: Track): Boolean {
        val c = track.codec.lowercase()
        val m = track.mimeType.orEmpty().lowercase()
        val u = track.uri.lowercase()
        return c.contains("flac") || c.contains("wav") || c.contains("alac") ||
            c.contains("aiff") || c.contains("dsd") || c.contains("ape") ||
            m.contains("flac") || m.contains("wav") || m.contains("x-flac") || m.contains("alac") ||
            u.endsWith(".flac") || u.endsWith(".wav") || u.endsWith(".alac")
    }

    fun matchesSearchQuickFilters(
        track: Track,
        state: SearchQuickFilterState,
        rating: Int,
        hasLyrics: Boolean,
        hasBeenPlayed: Boolean
    ): Boolean {
        if (!state.hasAnyActive) return true
        if (state.hiResOnly && !isHiResTrack(track)) return false
        if (state.favoritesOnly && !track.isFavorite) return false
        if (state.topRatedOnly && rating < 4) return false
        if (state.withLyricsOnly && !hasLyrics) return false
        if (state.unplayedOnly && hasBeenPlayed) return false
        if (state.shortOnly && (track.durationMs <= 0L || track.durationMs >= 120_000L)) return false
        if (state.longOnly && track.durationMs < 420_000L) return false
        return true
    }
}
