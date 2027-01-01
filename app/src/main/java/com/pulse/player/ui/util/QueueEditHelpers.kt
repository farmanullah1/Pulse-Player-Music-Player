package com.pulse.player.ui.util

import com.pulse.player.playback.Track

object QueueEditHelpers {
    /**
     * Returns a reversed copy of the upcoming portion of [queue] strictly after [currentIndex].
     * Returns empty list when there are fewer than 2 upcoming tracks.
     */
    fun reverseUpcoming(queue: List<Track>, currentIndex: Int): List<Track> {
        if (queue.isEmpty()) return emptyList()
        val safeCur = currentIndex.coerceIn(0, queue.lastIndex)
        if (queue.size - safeCur <= 2) return emptyList()
        return queue.subList(safeCur + 1, queue.size).asReversed()
    }

    /**
     * Removes duplicate tracks from the upcoming portion of [queue] strictly after [currentIndex].
     * Tracks already seen in the played/current head (or earlier in upcoming) are removed.
     * Returns the cleaned upcoming list and the number of removed duplicates.
     */
    fun deduplicateUpcoming(queue: List<Track>, currentIndex: Int): Pair<List<Track>, Int> {
        if (queue.isEmpty()) return emptyList<Track>() to 0
        val safeCur = currentIndex.coerceIn(0, queue.lastIndex)
        if (safeCur >= queue.lastIndex) return emptyList<Track>() to 0
        val seen = HashSet<String>()
        for (i in 0..safeCur) {
            seen.add(queue[i].id)
        }
        val cleaned = ArrayList<Track>(queue.size - safeCur - 1)
        var removed = 0
        for (i in (safeCur + 1) until queue.size) {
            val t = queue[i]
            if (seen.add(t.id)) {
                cleaned.add(t)
            } else {
                removed++
            }
        }
        return cleaned to removed
    }

    /**
     * Picks up to [limit] offline track suggestions not currently in [queue],
     * prioritizing matching artist, album, genre, favourites, and high ratings.
     */
    fun suggestUpNext(
        allTracks: List<Track>,
        queue: List<Track>,
        currentTrack: Track?,
        ratings: Map<String, Int> = emptyMap(),
        limit: Int = 8
    ): List<Track> {
        if (allTracks.isEmpty() || limit <= 0) return emptyList()
        val inQueue = queue.mapTo(HashSet()) { it.id }
        val curArtist = currentTrack?.artist?.trim()?.lowercase().orEmpty()
        val curAlbum = currentTrack?.album?.trim()?.lowercase().orEmpty()
        val curGenre = currentTrack?.genre?.trim()?.lowercase().orEmpty()

        return allTracks
            .asSequence()
            .filter { it.id !in inQueue }
            .map { track ->
                var score = 0
                val tArtist = track.artist.trim().lowercase()
                val tAlbum = track.album.trim().lowercase()
                val tGenre = track.genre.trim().lowercase()
                if (curArtist.isNotEmpty() && tArtist == curArtist) score += 4
                if (curAlbum.isNotEmpty() && tAlbum == curAlbum) score += 3
                if (curGenre.isNotEmpty() && tGenre == curGenre) score += 2
                if (track.isFavorite) score += 2
                if ((ratings[track.id] ?: 0) >= 4) score += 1
                track to score
            }
            .sortedWith(
                compareByDescending<Pair<Track, Int>> { it.second }
                    .thenByDescending { it.first.dateAddedMs }
                    .thenBy { it.first.title.lowercase() }
            )
            .take(limit)
            .map { it.first }
            .toList()
    }
}
