package com.pulse.player.library

import com.pulse.player.data.db.PlayEventEntity
import com.pulse.player.data.db.TrackMetaEntity
import com.pulse.player.data.db.TrackTagEntity
import com.pulse.player.playback.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class RecommendationEngineTest {

    private val utc = ZoneOffset.UTC

    private fun track(
        id: String,
        title: String = "Song $id",
        artist: String = "Artist $id",
        album: String = "Album $id",
        genre: String = "Electronic",
        year: Int = 2020,
        durationMs: Long = 200_000L,
        isFavorite: Boolean = false
    ) = Track(
        id = id,
        uri = "content://media/$id",
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        isFavorite = isFavorite,
        folder = "/music",
        genre = genre,
        year = year
    )

    private fun event(
        trackId: String,
        playedAtMs: Long,
        counted: Boolean = true,
        listenedMs: Long = 180_000L
    ) = PlayEventEntity(
        trackId = trackId,
        playedAtMs = playedAtMs,
        listenedMs = listenedMs,
        completed = true,
        counted = counted
    )

    private fun epochMs(date: LocalDate, hour: Int = 12, minute: Int = 0): Long =
        date.atTime(hour, minute).toInstant(utc).toEpochMilli()

    @Test
    fun buildBundle_returnsEmptyWhenPersonalizationDisabled() {
        val t1 = track("t1", isFavorite = true)
        val t2 = track("t2")
        val now = epochMs(LocalDate.of(2026, 6, 15))
        val events = listOf(event("t1", now - 60_000L), event("t2", now - 30_000L))

        val bundle = RecommendationEngine.buildBundle(
            library = listOf(t1, t2),
            events = events,
            metaList = listOf(TrackMetaEntity("t2", rating = 5)),
            personalizationEnabled = false,
            nowMs = now,
            zoneId = utc
        )

        assertFalse(bundle.personalizationEnabled)
        assertFalse(bundle.hasAnyContent)
        assertTrue(bundle.smartTracks.isEmpty())
        assertTrue(bundle.dailyMix.isEmpty())
        assertTrue(bundle.lostMemories.isEmpty())
        assertTrue(bundle.underrated.isEmpty())
    }

    @Test
    fun buildBundle_respectsResetTimestampCutoff() {
        val t1 = track("t1", artist = "Alpha", genre = "Ambient")
        val t2 = track("t2", artist = "Beta", genre = "Ambient")
        val now = epochMs(LocalDate.of(2026, 6, 15), 14, 0)
        val oldTime = now - 10 * 86_400_000L
        val resetAt = now - 1_000_000L
        val priorYear = epochMs(LocalDate.of(2024, 6, 15))

        val bundle = RecommendationEngine.buildBundle(
            library = listOf(t1, t2),
            events = listOf(
                event("t1", priorYear),
                event("t1", oldTime),
                event("t2", oldTime + 120_000L)
            ),
            personalizationEnabled = true,
            personalizationResetAtMs = resetAt,
            nowMs = now,
            zoneId = utc
        )

        assertTrue(bundle.smartTracks.isEmpty())
        assertTrue(bundle.dailyMix.isEmpty())
        assertTrue(bundle.lostMemories.isEmpty())
    }

    @Test
    fun smartTracks_ranksCoListenedTracksInSameSessionHighestWithReason() {
        val anchor = track("a", title = "Anchor Song", artist = "Anchor Artist", genre = "Indie")
        val companion = track("b", title = "Night Companion", artist = "B Artist", genre = "Indie")
        val r1 = track("r1", title = "Later One", artist = "R1", genre = "Pop")
        val r2 = track("r2", title = "Later Two", artist = "R2", genre = "Pop")
        val today = LocalDate.of(2026, 8, 10)
        val sessionBase = epochMs(today, 10, 0)
        val laterSession = epochMs(today, 14, 0)

        val events = listOf(
            // Earlier morning session co-listening Anchor + Night Companion closely twice
            event("a", sessionBase),
            event("b", sessionBase + 180_000L),
            event("a", sessionBase + 360_000L),
            event("b", sessionBase + 540_000L),
            // Separate afternoon plays spaced > 45m apart ending on Anchor (so Anchor is in top 3, companion is #4)
            event("r1", laterSession),
            event("r2", laterSession + 60 * 60_000L),
            event("a", laterSession + 120 * 60_000L)
        )

        val bundle = RecommendationEngine.buildBundle(
            library = listOf(anchor, companion, r1, r2),
            events = events,
            nowMs = laterSession + 6 * 3_600_000L,
            zoneId = utc
        )

        assertTrue(bundle.smartTracks.isNotEmpty())
        assertEquals("b", bundle.smartTracks.first().track.id)
        assertTrue(bundle.smartTracks.first().reason.contains("Anchor Song"))
        assertTrue(bundle.smartTracks.first().detailReason.contains("45-minute listening session"))
    }

    @Test
    fun dailyMix_isDeterministicForSameDayAndLibrary() {
        val t1 = track("t1", artist = "Daft Punk", genre = "Synthwave", isFavorite = true)
        val t2 = track("t2", artist = "Kavinsky", genre = "Synthwave")
        val t3 = track("t3", artist = "Carpenter Brut", genre = "Synthwave")
        val t4 = track("t4", artist = "Miles Davis", genre = "Jazz")
        val now = epochMs(LocalDate.of(2026, 9, 2), 16, 0)
        val events = listOf(event("t1", now - 7_200_000L))
        val library = listOf(t1, t2, t3, t4)

        val first = RecommendationEngine.buildBundle(library, events, nowMs = now, zoneId = utc).dailyMix
        val second = RecommendationEngine.buildBundle(library, events, nowMs = now, zoneId = utc).dailyMix

        assertEquals(first.map { it.track.id }, second.map { it.track.id })
        assertTrue(first.isNotEmpty())
        assertTrue(first.all { it.category == RecommendationCategory.DAILY_MIX && it.reason.isNotBlank() })
    }

    @Test
    fun lostMemories_surfacesPriorYearSameWeekTracksWithYearReason() {
        val flashbackExact = track("m1", title = "Summer 2023")
        val flashbackNear = track("m2", title = "Near Window 2024")
        val outOfWindow = track("m3", title = "Winter Track")

        val today = LocalDate.of(2026, 7, 15)
        val now = epochMs(today, 12, 0)
        val events = listOf(
            event("m1", epochMs(LocalDate.of(2023, 7, 15))),
            event("m1", epochMs(LocalDate.of(2024, 7, 15))),
            event("m2", epochMs(LocalDate.of(2024, 7, 17))),
            event("m3", epochMs(LocalDate.of(2024, 1, 10)))
        )

        val bundle = RecommendationEngine.buildBundle(
            library = listOf(flashbackExact, flashbackNear, outOfWindow),
            events = events,
            nowMs = now,
            zoneId = utc
        )

        val ids = bundle.lostMemories.map { it.track.id }
        assertEquals(listOf("m1", "m2"), ids)
        assertTrue(bundle.lostMemories[0].reason.contains("Jul 15"))
        assertTrue(bundle.lostMemories[0].reason.contains("2023"))
        assertTrue(bundle.lostMemories[0].detailReason.contains("2023, 2024"))
    }

    @Test
    fun underrated_prefersLowPlayRatedAndFavoritedTracksOverHeavilyPlayed() {
        val heavyPlayed = track("heavy", title = "Overplayed", isFavorite = true)
        val fiveStarGem = track("gem", title = "Hidden Five Star", isFavorite = false)
        val unratedFav = track("fav_gem", title = "Rare Fav", isFavorite = true)
        val now = epochMs(LocalDate.of(2026, 10, 5), 18, 0)

        val events = (1..6).map { i -> event("heavy", now - i * 3_600_000L) } +
            listOf(event("gem", now - 10_000_000L))

        val bundle = RecommendationEngine.buildBundle(
            library = listOf(heavyPlayed, fiveStarGem, unratedFav),
            events = events,
            metaList = listOf(TrackMetaEntity("gem", rating = 5)),
            nowMs = now,
            zoneId = utc
        )

        val ids = bundle.underrated.map { it.track.id }
        assertFalse("heavy" in ids)
        assertTrue("gem" in ids)
        assertTrue("fav_gem" in ids)
        val gemItem = bundle.underrated.first { it.track.id == "gem" }
        assertTrue(gemItem.reason.contains("5★"))
    }

    @Test
    fun buildSimilarRecommendations_combinesSharedTagsCoListenAndExplanation() {
        val seed = track("seed", title = "Midnight Run", artist = "Pulse Artist", genre = "Synthpop", year = 2021)
        val taggedAndCo = track("match1", title = "Neon Drive", artist = "Other Artist", genre = "Rock", year = 2021)
        val plain = track("plain", title = "Acoustic Ballad", artist = "Folk Artist", genre = "Folk", year = 1975)

        val now = epochMs(LocalDate.of(2026, 5, 1), 15, 0)
        val similar = RecommendationEngine.buildSimilarRecommendations(
            seed = seed,
            library = listOf(seed, plain, taggedAndCo),
            events = listOf(
                event("seed", now),
                event("match1", now + 200_000L)
            ),
            tagList = listOf(
                TrackTagEntity("seed", "night-drive"),
                TrackTagEntity("match1", "night-drive")
            )
        )

        assertTrue(similar.isNotEmpty())
        assertEquals("match1", similar.first().track.id)
        assertTrue(similar.first().detailReason.contains("night-drive"))
        assertTrue(similar.first().detailReason.contains("Often played together"))
    }
}
