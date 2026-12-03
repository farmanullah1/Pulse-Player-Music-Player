package com.pulse.player.library

import com.pulse.player.data.db.PlayEventEntity
import com.pulse.player.data.db.TrackEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneOffset

class RecapAggregatorTest {

    private fun epochMs(year: Int, month: Int, day: Int, hour: Int): Long =
        LocalDateTime.of(year, month, day, hour, 15).toInstant(ZoneOffset.UTC).toEpochMilli()

    private fun entity(id: String, genre: String, artist: String = "Artist") = TrackEntity(
        id = id,
        uri = "content://media/$id",
        displayName = "$id.mp3",
        title = "Title $id",
        artist = artist,
        album = "Album",
        genre = genre
    )

    @Test
    fun `aggregate computes daily points peak day active days circadian slots and top genres`() {
        val month = YearMonth.of(2025, 3)
        val tracks = mapOf(
            "t1" to entity("t1", "Synthwave; Electronic"),
            "t2" to entity("t2", "Jazz / Lo-Fi")
        )
        val events = listOf(
            PlayEventEntity(trackId = "t1", playedAtMs = epochMs(2025, 3, 2, 8), listenedMs = 120_000L, completed = true, counted = true),
            PlayEventEntity(trackId = "t1", playedAtMs = epochMs(2025, 3, 5, 14), listenedMs = 300_000L, completed = true, counted = true),
            PlayEventEntity(trackId = "t2", playedAtMs = epochMs(2025, 3, 5, 20), listenedMs = 240_000L, completed = true, counted = true),
            PlayEventEntity(trackId = "t2", playedAtMs = epochMs(2025, 3, 19, 23), listenedMs = 180_000L, completed = true, counted = true),
            PlayEventEntity(trackId = "t1", playedAtMs = epochMs(2025, 3, 19, 10), listenedMs = 600_000L, completed = false, counted = false)
        )

        val result = RecapAggregator.aggregate(month, events, tracks, ZoneOffset.UTC)

        assertEquals(31, result.dailyPoints.size)
        assertEquals(5, result.peakDayOfMonth)
        assertEquals(540_000L, result.peakDayMs)
        assertEquals(3, result.activeDaysCount)

        assertEquals(120_000L, result.circadian.morningMs)
        assertEquals(300_000L, result.circadian.afternoonMs)
        assertEquals(240_000L, result.circadian.eveningMs)
        assertEquals(180_000L, result.circadian.nightMs)
        assertEquals("Afternoon Groove (12PM–5PM)", result.circadian.dominantLabel())

        assertEquals(4, result.topGenres.size)
        assertEquals(420_000L, result.topGenres.first().totalMs)
    }

    @Test
    fun `aggregateRange supports Year with 12 monthly buckets and distinct counts`() {
        val tracks = mapOf(
            "t1" to entity("t1", "Rock", artist = "Band One"),
            "t2" to entity("t2", "Electronic", artist = "Synth Duo")
        )
        val events = listOf(
            PlayEventEntity(trackId = "t1", playedAtMs = epochMs(2025, 1, 10, 9), listenedMs = 100_000L, completed = true, counted = true),
            PlayEventEntity(trackId = "t1", playedAtMs = epochMs(2025, 7, 15, 16), listenedMs = 450_000L, completed = true, counted = true),
            PlayEventEntity(trackId = "t2", playedAtMs = epochMs(2025, 7, 20, 21), listenedMs = 200_000L, completed = true, counted = true)
        )
        val from = LocalDate.of(2025, 1, 1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val to = LocalDate.of(2026, 1, 1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() - 1L

        val res = RecapAggregator.aggregateRange(
            mode = RecapRangeMode.YEAR,
            fromMs = from,
            toMs = to,
            events = events,
            tracksById = tracks,
            zoneId = ZoneOffset.UTC,
            anchorDate = LocalDate.of(2025, 6, 1)
        )

        assertEquals(12, res.buckets.size)
        assertEquals("Jul", res.peakBucketLabel)
        assertEquals(650_000L, res.peakBucketMs)
        assertEquals(3, res.totalPlays)
        assertEquals(2, res.distinctTracks)
        assertEquals(2, res.distinctArtists)
        assertEquals(3, res.activeDaysCount)
    }

    @Test
    fun `aggregateRange supports Day hourly buckets and Week weekday buckets`() {
        val tracks = mapOf("t1" to entity("t1", "Ambient", artist = "Solo"))
        val dayEvents = listOf(
            PlayEventEntity(trackId = "t1", playedAtMs = epochMs(2025, 5, 12, 8), listenedMs = 120_000L, completed = true, counted = true),
            PlayEventEntity(trackId = "t1", playedAtMs = epochMs(2025, 5, 12, 22), listenedMs = 360_000L, completed = true, counted = true)
        )
        val dayStart = LocalDate.of(2025, 5, 12).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val dayEnd = LocalDate.of(2025, 5, 13).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() - 1L

        val dayRes = RecapAggregator.aggregateRange(
            mode = RecapRangeMode.DAY,
            fromMs = dayStart,
            toMs = dayEnd,
            events = dayEvents,
            tracksById = tracks,
            zoneId = ZoneOffset.UTC
        )
        assertEquals(24, dayRes.buckets.size)
        assertEquals("22:00", dayRes.peakBucketLabel)
        assertEquals(360_000L, dayRes.peakBucketMs)

        val weekEnd = LocalDate.of(2025, 5, 19).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() - 1L
        val weekRes = RecapAggregator.aggregateRange(
            mode = RecapRangeMode.WEEK,
            fromMs = dayStart,
            toMs = weekEnd,
            events = dayEvents,
            tracksById = tracks,
            zoneId = ZoneOffset.UTC
        )
        assertEquals(7, weekRes.buckets.size)
        assertEquals("Mon", weekRes.peakBucketLabel)
        assertEquals(480_000L, weekRes.peakBucketMs)
    }

    @Test
    fun `aggregateRange custom span over 45 days rolls up cleanly by month`() {
        val tracks = mapOf("t1" to entity("t1", "Jazz"))
        val events = listOf(
            PlayEventEntity(trackId = "t1", playedAtMs = epochMs(2025, 1, 15, 10), listenedMs = 100_000L, completed = true, counted = true),
            PlayEventEntity(trackId = "t1", playedAtMs = epochMs(2025, 3, 2, 11), listenedMs = 250_000L, completed = true, counted = true)
        )
        val from = LocalDate.of(2025, 1, 1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val to = LocalDate.of(2025, 3, 15).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        val customRes = RecapAggregator.aggregateRange(
            mode = RecapRangeMode.CUSTOM,
            fromMs = from,
            toMs = to,
            events = events,
            tracksById = tracks,
            zoneId = ZoneOffset.UTC
        )
        assertEquals(3, customRes.buckets.size)
        assertTrue(customRes.peakBucketLabel!!.startsWith("Mar"))
        assertEquals(250_000L, customRes.peakBucketMs)
    }

    @Test
    fun `computeStreaks computes current active streak and all-time best streak`() {
        val today = LocalDate.of(2026, 4, 10)
        val days = listOf(
            "2026-01-01", "2026-01-02", "2026-01-03", "2026-01-04", "2026-01-05",
            "2026-04-08", "2026-04-09", "2026-04-09"
        )
        val stats = RecapAggregator.computeStreaks(days, today = today)
        assertEquals(2, stats.currentDays)
        assertEquals(5, stats.bestDays)
        assertEquals(7, stats.activeDays)
        assertEquals(LocalDate.of(2026, 4, 9), stats.lastPlayDate)

        val broken = RecapAggregator.computeStreaks(listOf("2026-01-01", "2026-01-02"), today = today)
        assertEquals(0, broken.currentDays)
        assertEquals(2, broken.bestDays)
    }
}
