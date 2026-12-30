package com.pulse.player.playback

import com.pulse.player.data.db.BookmarkEntity
import com.pulse.player.data.db.PlayEventEntity
import com.pulse.player.data.lyrics.LrcExporter
import com.pulse.player.data.lyrics.LrcLine
import com.pulse.player.data.settings.DeviceAudioProfileStore
import com.pulse.player.library.BlendMode
import com.pulse.player.library.CommuteMixPlanner
import com.pulse.player.library.ListeningCalendarCalc
import com.pulse.player.library.MomentsJournalMerger
import com.pulse.player.ui.util.ClipRangeMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class RitualsAndCraftFeaturesTest {

    private fun fakeTrack(
        id: String,
        title: String = "Track $id",
        artist: String = "Artist $id",
        album: String = "Album",
        durationMs: Long = 180_000L,
        dateAddedMs: Long = 1_000L,
        isFavorite: Boolean = false
    ) = Track(
        id = id,
        uri = "content://media/$id",
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        dateAddedMs = dateAddedMs,
        isFavorite = isFavorite
    )

    @Test
    fun listeningCalendarCalc_builds84DayWindowSkipsUncountedAndFindsPeak() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.of(2026, 12, 30)
        val dayPeakMs = today.minusDays(2).atStartOfDay(zone).plusHours(10).toInstant().toEpochMilli()
        val daySmallMs = today.minusDays(10).atStartOfDay(zone).plusHours(8).toInstant().toEpochMilli()
        val dayOldMs = today.minusDays(100).atStartOfDay(zone).toInstant().toEpochMilli()

        val events = listOf(
            PlayEventEntity(id = 1, trackId = "t1", playedAtMs = dayPeakMs, listenedMs = 600_000L, completed = true, counted = true),
            PlayEventEntity(id = 2, trackId = "t2", playedAtMs = dayPeakMs + 1_000L, listenedMs = 400_000L, completed = true, counted = true),
            PlayEventEntity(id = 3, trackId = "t3", playedAtMs = daySmallMs, listenedMs = 150_000L, completed = true, counted = true),
            PlayEventEntity(id = 4, trackId = "t4", playedAtMs = daySmallMs + 2_000L, listenedMs = 999_999L, completed = false, counted = false),
            PlayEventEntity(id = 5, trackId = "t5", playedAtMs = dayOldMs, listenedMs = 800_000L, completed = true, counted = true)
        )

        val model = ListeningCalendarCalc.build(events = events, today = today, zoneId = zone)
        assertEquals(84, model.days.size)
        assertEquals(2, model.totalActiveDays)
        assertEquals(1_000_000L, model.maxDayMs)
        assertNotNull(model.peakDay)
        assertEquals(today.minusDays(2), model.peakDay!!.date)
        assertEquals(4, model.peakDay!!.intensityTier)
        assertEquals(2, model.peakDay!!.playCount)
        assertEquals(1, model.peakDay!!.trackPlayCounts["t1"])
        assertEquals(1, model.peakDay!!.trackPlayCounts["t2"])

        val smallBucket = model.days.first { it.date == today.minusDays(10) }
        assertEquals(150_000L, smallBucket.totalMs)
        assertEquals(1, smallBucket.playCount)
        assertEquals(1, smallBucket.intensityTier) // 15% of max

        assertEquals(0, ListeningCalendarCalc.intensityTierFor(0L, 1000L))
        assertEquals(1, ListeningCalendarCalc.intensityTierFor(100L, 1000L))
        assertEquals(2, ListeningCalendarCalc.intensityTierFor(250L, 1000L))
        assertEquals(3, ListeningCalendarCalc.intensityTierFor(500L, 1000L))
        assertEquals(4, ListeningCalendarCalc.intensityTierFor(750L, 1000L))
    }

    @Test
    fun commuteMixPlanner_interleavesBalancesShufflesAndSkipsDuplicates() {
        val a1 = fakeTrack("a1", durationMs = 300_000L) // 5m
        val a2 = fakeTrack("a2", durationMs = 300_000L)
        val a3 = fakeTrack("a3", durationMs = 300_000L)
        val b1 = fakeTrack("b1", durationMs = 300_000L)
        val b2 = fakeTrack("a1", durationMs = 300_000L) // duplicate of a1
        val b3 = fakeTrack("b3", durationMs = 300_000L)

        val interleaved = CommuteMixPlanner.build(
            poolA = listOf(a1, a2, a3),
            poolB = listOf(b1, b2, b3),
            blendMode = BlendMode.INTERLEAVED,
            targetMinutes = 15,
            avoidDuplicates = true
        )
        assertEquals(3, interleaved.tracks.size)
        assertEquals(listOf("a1", "b1", "a2"), interleaved.tracks.map { it.id })
        assertEquals(900_000L, interleaved.totalDurationMs)

        val withDupCheck = CommuteMixPlanner.build(
            poolA = listOf(a1, a2, a3),
            poolB = listOf(b1, b2, b3),
            blendMode = BlendMode.INTERLEAVED,
            targetMinutes = 30,
            avoidDuplicates = true
        )
        assertEquals(1, withDupCheck.skippedDuplicates)
        assertEquals(5, withDupCheck.tracks.size)
        assertEquals(5, withDupCheck.tracks.map { it.id }.distinct().size)

        val balanced = CommuteMixPlanner.build(
            poolA = listOf(a1, a2, a3),
            poolB = listOf(b1),
            blendMode = BlendMode.BALANCED,
            targetMinutes = 20,
            avoidDuplicates = true
        )
        assertEquals(4, balanced.tracks.size)
        assertTrue(balanced.tracks.any { it.id == "b1" })

        val shuffled1 = CommuteMixPlanner.build(
            poolA = listOf(a1, a2, a3),
            poolB = listOf(b1, b3),
            blendMode = BlendMode.FRESH_SHUFFLE,
            targetMinutes = 25,
            avoidDuplicates = true,
            seed = 123L
        )
        val shuffled2 = CommuteMixPlanner.build(
            poolA = listOf(a1, a2, a3),
            poolB = listOf(b1, b3),
            blendMode = BlendMode.FRESH_SHUFFLE,
            targetMinutes = 25,
            avoidDuplicates = true,
            seed = 123L
        )
        assertEquals(shuffled1.tracks.map { it.id }, shuffled2.tracks.map { it.id })
    }

    @Test
    fun lrcExporter_formatsTimestampsHeadersPlainFallbackAndFileName() {
        assertEquals("[00:00.00]", LrcExporter.formatTimestamp(-200L))
        assertEquals("[02:05.34]", LrcExporter.formatTimestamp(125_340L))

        val synced = LrcExporter.formatLrc(
            lines = listOf(
                LrcLine(timeMs = 12_500L, text = "Hello world"),
                LrcLine(timeMs = 45_080L, text = "Second line")
            ),
            title = "Midnight Echo",
            artist = "Pulse Artist",
            album = "Night Tape",
            offsetMs = 250L
        )
        assertTrue(synced.contains("[ti:Midnight Echo]"))
        assertTrue(synced.contains("[ar:Pulse Artist]"))
        assertTrue(synced.contains("[al:Night Tape]"))
        assertTrue(synced.contains("[offset:250]"))
        assertTrue(synced.contains("[re:Pulse Music Player]"))
        assertTrue(synced.contains("[00:12.50]Hello world"))
        assertTrue(synced.contains("[00:45.08]Second line"))

        val plain = LrcExporter.formatLrc(
            lines = listOf(LrcLine(timeMs = -1L, text = "Just text")),
            title = "Plain"
        )
        assertTrue(plain.contains("Just text"))
        assertFalse(plain.contains("[00:00.00]"))

        assertEquals("My_Song_1.lrc", LrcExporter.suggestedFileName("My:Song?1"))
        assertEquals("lyrics.lrc", LrcExporter.suggestedFileName("   "))
    }

    @Test
    fun momentsJournalMerger_excludesClipsSortsNewestFirstAndFilters() {
        val t1 = fakeTrack("1", title = "Dawn Drive", artist = "Aura", dateAddedMs = 5_000L)
        val t2 = fakeTrack("2", title = "Rainy Cafe", artist = "Loft", dateAddedMs = 2_000L)
        val tracksById = mapOf("1" to t1, "2" to t2)

        val bookmarks = listOf(
            BookmarkEntity(id = 10, trackId = "1", positionMs = 42_000L, label = "Best chorus drop", createdAtMs = 9_000L),
            BookmarkEntity(id = 11, trackId = "1", positionMs = 15_000L, label = ClipRangeMath.encodeLabel(15_000L, 30_000L, "Hook"), createdAtMs = 12_000L),
            BookmarkEntity(id = 12, trackId = "2", positionMs = 60_000L, label = "Acoustic guitar intro", createdAtMs = 10_000L)
        )
        val notes = mapOf(
            "1" to "Perfect for sunset walks",
            "2" to "   "
        )

        val all = MomentsJournalMerger.merge(bookmarks, notes, tracksById)
        assertEquals(3, all.size) // clip excluded, blank note excluded
        assertEquals("bm:12", all[0].id) // newest bookmark first
        assertEquals("bm:10", all[1].id)
        assertEquals("note:1", all[2].id) // notes sorted after timestamped moments
        assertNull(all[2].positionMs)
        assertTrue(all[2].isNote)
        assertFalse(all[0].isNote)

        val filtered = MomentsJournalMerger.merge(bookmarks, notes, tracksById, query = "sunset")
        assertEquals(1, filtered.size)
        assertEquals("note:1", filtered[0].id)

        val byArtist = MomentsJournalMerger.merge(bookmarks, notes, tracksById, query = "loft")
        assertEquals(1, byArtist.size)
        assertEquals("bm:12", byArtist[0].id)
    }

    @Test
    fun routineRampMath_andBalanceLabel_behaveAsExpected() {
        assertEquals(1f, RoutineRampMath.volumeScale(RoutineMode.WIND_DOWN, 0f), 0.001f)
        assertEquals(0.08f, RoutineRampMath.volumeScale(RoutineMode.WIND_DOWN, 1f), 0.001f)
        assertEquals(0.08f, RoutineRampMath.volumeScale(RoutineMode.SUNRISE, 0f), 0.001f)
        assertEquals(1f, RoutineRampMath.volumeScale(RoutineMode.SUNRISE, 1f), 0.001f)
        assertEquals(0.54f, RoutineRampMath.volumeScale(RoutineMode.SUNRISE, 0.5f), 0.001f)
        assertEquals(1f, RoutineRampMath.volumeScale(RoutineMode.SUNRISE, 1.5f), 0.001f)

        assertEquals("00:00", RoutineRampMath.formatCountdown(-5))
        assertEquals("02:05", RoutineRampMath.formatCountdown(125))
        assertEquals("20:00", RoutineRampMath.formatCountdown(1200))

        assertEquals("Center", DeviceAudioProfileStore.formatBalanceLabel(0f))
        assertEquals("Center", DeviceAudioProfileStore.formatBalanceLabel(0.02f))
        assertEquals("L 50%", DeviceAudioProfileStore.formatBalanceLabel(-0.5f))
        assertEquals("R 35%", DeviceAudioProfileStore.formatBalanceLabel(0.35f))
    }
}
