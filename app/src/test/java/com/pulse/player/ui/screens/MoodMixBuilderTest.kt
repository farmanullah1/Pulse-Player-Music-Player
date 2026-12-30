package com.pulse.player.ui.screens

import com.pulse.player.playback.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoodMixBuilderTest {

    private fun track(
        id: String,
        title: String,
        genre: String = "",
        isFavorite: Boolean = false,
        durationMs: Long = 180_000L
    ) = Track(
        id = id,
        uri = "content://test/$id",
        title = title,
        artist = "Artist",
        album = "Album",
        durationMs = durationMs,
        isFavorite = isFavorite,
        genre = genre
    )

    @Test
    fun emptyLibraryReturnsEmptyQueue() {
        assertTrue(MoodMixBuilder.buildQueue(emptyList(), MoodMixKind.NIGHT_DRIVE).isEmpty())
    }

    @Test
    fun matchingMoodKeywordsRankFirst() {
        val lib = listOf(
            track("1", "Morning Coffee", genre = "Folk"),
            track("2", "Neon Midnight Drive", genre = "Synthwave"),
            track("3", "Velvet Star Horizon", genre = "Synthwave"),
            track("4", "Glass City Pulse", genre = "Retrowave")
        )
        val queue = MoodMixBuilder.buildQueue(lib, MoodMixKind.NIGHT_DRIVE)
        assertEquals(3, queue.size)
        assertTrue(queue.none { it.id == "1" })
    }

    @Test
    fun sparseMatchesFallBackToFillQueueWithoutDuplicates() {
        val lib = listOf(
            track("1", "Neon Highway", genre = "Synth"),
            track("2", "Track Two"),
            track("3", "Track Three"),
            track("4", "Track Four")
        )
        val queue = MoodMixBuilder.buildQueue(lib, MoodMixKind.NIGHT_DRIVE)
        assertEquals("1", queue.first().id)
        assertEquals(4, queue.size)
        assertEquals(4, queue.map { it.id }.distinct().size)
    }
}
