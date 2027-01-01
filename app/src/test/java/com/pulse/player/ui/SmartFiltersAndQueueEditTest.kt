package com.pulse.player.ui

import com.pulse.player.playback.Track
import com.pulse.player.ui.util.QueueEditHelpers
import com.pulse.player.ui.viewmodel.LibraryBrowserCoordinator
import com.pulse.player.ui.viewmodel.LibraryFilterState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartFiltersAndQueueEditTest {
    private val nowMs = 1_700_000_000_000L
    private val dayMs = 24L * 60L * 60L * 1000L

    private fun track(
        id: String,
        title: String = "Song $id",
        artist: String = "Artist A",
        album: String = "Album 1",
        genre: String = "Indie",
        durationMs: Long = 200_000L,
        isFavorite: Boolean = false,
        dateAddedMs: Long = nowMs - 10L * dayMs,
        codec: String = "MP3",
        mimeType: String? = "audio/mpeg",
        uri: String = "content://media/$id.mp3"
    ) = Track(
        id = id,
        uri = uri,
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        isFavorite = isFavorite,
        dateAddedMs = dateAddedMs,
        mimeType = mimeType,
        genre = genre,
        codec = codec
    )

    @Test
    fun activeCountIncludesNewSmartFilters() {
        val state = LibraryFilterState(
            shortOnly = true,
            recentOnly = true,
            withNotesOnly = true
        )
        assertEquals(3, state.activeCount)
    }

    @Test
    fun matchesShortTrackFilter() {
        val intro = track("1", durationMs = 75_000L)
        val regular = track("2", durationMs = 180_000L)
        val filter = LibraryFilterState(shortOnly = true)

        assertTrue(LibraryBrowserCoordinator.matchesSmartFilter(intro, filter, emptySet(), emptyMap(), emptyMap(), nowMs))
        assertFalse(LibraryBrowserCoordinator.matchesSmartFilter(regular, filter, emptySet(), emptyMap(), emptyMap(), nowMs))
    }

    @Test
    fun matchesRecentAndNotesFiltersCombined() {
        val recentWithNote = track("1", dateAddedMs = nowMs - 5L * dayMs)
        val oldWithNote = track("2", dateAddedMs = nowMs - 45L * dayMs)
        val recentNoNote = track("3", dateAddedMs = nowMs - 2L * dayMs)
        val notes = mapOf("1" to "Night drive opener", "2" to "Classic", "3" to "   ")
        val filter = LibraryFilterState(recentOnly = true, withNotesOnly = true)

        assertTrue(LibraryBrowserCoordinator.matchesSmartFilter(recentWithNote, filter, emptySet(), emptyMap(), notes, nowMs))
        assertFalse(LibraryBrowserCoordinator.matchesSmartFilter(oldWithNote, filter, emptySet(), emptyMap(), notes, nowMs))
        assertFalse(LibraryBrowserCoordinator.matchesSmartFilter(recentNoNote, filter, emptySet(), emptyMap(), notes, nowMs))
    }

    @Test
    fun reverseUpcomingPreservesHeadAndCurrent() {
        val q = listOf(track("a"), track("b"), track("c"), track("d"), track("e"))
        val reversed = QueueEditHelpers.reverseUpcoming(q, currentIndex = 1)
        assertEquals(listOf("e", "d", "c"), reversed.map { it.id })
    }

    @Test
    fun deduplicateUpcomingRemovesRepeatsAndHeadMatches() {
        val q = listOf(
            track("a"),
            track("b"),
            track("c"),
            track("b"), // duplicate of current
            track("d"),
            track("c"), // duplicate of earlier upcoming
            track("e")
        )
        val (cleaned, removed) = QueueEditHelpers.deduplicateUpcoming(q, currentIndex = 1)
        assertEquals(listOf("c", "d", "e"), cleaned.map { it.id })
        assertEquals(2, removed)
    }

    @Test
    fun suggestUpNextPrioritizesSameArtistAndExcludesQueuedTracks() {
        val cur = track("1", artist = "Solaris", album = "Dawn", genre = "Synth")
        val queued = listOf(cur, track("2", artist = "Solaris", album = "Dawn", genre = "Synth"))
        val sameArtist = track("3", artist = "Solaris", album = "Other", genre = "Pop")
        val sameGenreFav = track("4", artist = "Other", album = "X", genre = "Synth", isFavorite = true)
        val unrelated = track("5", artist = "Zed", album = "Z", genre = "Jazz", isFavorite = false)

        val suggestions = QueueEditHelpers.suggestUpNext(
            allTracks = listOf(cur, queued[1], unrelated, sameGenreFav, sameArtist),
            queue = queued,
            currentTrack = cur,
            ratings = mapOf("4" to 5),
            limit = 3
        )

        assertEquals(listOf("4", "3", "5"), suggestions.map { it.id })
    }
}
