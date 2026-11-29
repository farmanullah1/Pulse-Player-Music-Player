package com.pulse.player.library

import com.pulse.player.playback.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackSimilarityEngineTest {

    private fun track(
        id: String,
        title: String = "Track $id",
        artist: String = "Artist",
        album: String = "Album",
        genre: String = "",
        year: Int = 2020,
        durationMs: Long = 200_000L,
        folder: String = "/music",
        isFavorite: Boolean = false
    ) = Track(
        id = id,
        uri = "content://media/$id",
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        isFavorite = isFavorite,
        folder = folder,
        genre = genre,
        year = year
    )

    @Test
    fun buildMix_handlesEmptyLibraryAndExcludesDuplicateSeed() {
        val seed = track(id = "seed", artist = "Daft Punk", genre = "Electronic")
        assertTrue(TrackSimilarityEngine.buildMix(seed, emptyList()).isEmpty())

        val mix = TrackSimilarityEngine.buildMix(seed, listOf(seed), limit = 10)
        assertEquals(listOf("seed"), mix.map { it.id })
    }

    @Test
    fun buildMix_ranksFeaturedArtistsGenresAlbumAndDecadeHighest() {
        val seed = track(
            id = "seed",
            title = "Get Lucky (feat. Pharrell)",
            artist = "Daft Punk",
            album = "Random Access Memories",
            genre = "Synthwave / Nu-Disco",
            year = 2013,
            durationMs = 240_000L,
            folder = "/music/electronic"
        )
        val sameLeadMatch = track(
            id = "same_lead",
            title = "Get Lucky (Radio Edit)",
            artist = "Daft Punk feat. Pharrell",
            album = "Random Access Memories",
            genre = "Nu-Disco",
            year = 2013,
            durationMs = 245_000L,
            folder = "/music/electronic",
            isFavorite = true
        )
        val collabMatch = track(
            id = "collab",
            title = "Gust of Wind (feat. Daft Punk)",
            artist = "Pharrell Williams",
            album = "G I R L",
            genre = "Nu-Disco",
            year = 2014,
            durationMs = 242_000L,
            folder = "/music/pop"
        )
        val genreDecadeMatch = track(
            id = "genre_match",
            title = "Midnight City",
            artist = "M83",
            album = "Hurry Up",
            genre = "Synthwave",
            year = 2011,
            durationMs = 243_000L,
            folder = "/music/indie"
        )
        val unrelated = track(
            id = "unrelated",
            title = "Symphony No. 5",
            artist = "Beethoven",
            album = "Classics",
            genre = "Classical",
            year = 1970,
            durationMs = 600_000L,
            folder = "/music/classical"
        )

        val mix = TrackSimilarityEngine.buildMix(
            seed = seed,
            library = listOf(unrelated, genreDecadeMatch, sameLeadMatch, collabMatch, seed),
            limit = 5
        )
        assertEquals("seed", mix.first().id)
        // Featured collab with a distinct primary artist jumps right after seed,
        // while sameLeadMatch stays ahead of unrelated tracks without back-to-back Daft Punk right at slot 1
        assertEquals("collab", mix[1].id)
        assertEquals("unrelated", mix.last().id)
        assertFalse(mix.drop(1).any { it.id == "seed" })
    }

    @Test
    fun buildMix_interleavesDifferentArtistsBeforeRepeatingSameArtist() {
        val seed = track(id = "s", artist = "Artist A", genre = "Electronic", year = 2022)
        val a1 = track(id = "a1", title = "A1", artist = "Artist A", genre = "Electronic", year = 2022)
        val a2 = track(id = "a2", title = "A2", artist = "Artist A", genre = "Electronic", year = 2022)
        val b1 = track(id = "b1", title = "B1", artist = "Artist B", genre = "Electronic", year = 2022)
        val c1 = track(id = "c1", title = "C1", artist = "Artist C", genre = "Electronic", year = 2022)

        val mix = TrackSimilarityEngine.buildMix(
            seed = seed,
            library = listOf(seed, a1, a2, b1, c1),
            limit = 5
        )

        assertEquals(5, mix.size)
        assertEquals("s", mix[0].id)
        // Because seed is Artist A, next track must switch away from Artist A when another artist exists
        assertNotEquals("Artist A", mix[1].artist)
        // Check we didn't produce back-to-back Artist A streaks right after seed
        for (i in 0 until 2) {
            assertNotEquals(mix[i].artist, mix[i + 1].artist)
        }
    }
}
