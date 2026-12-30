package com.pulse.player.playback

import com.pulse.player.library.AlbumJourneyCalc
import com.pulse.player.library.DayGreetingPlanner
import com.pulse.player.library.DaySlot
import com.pulse.player.library.TrophyEvaluator
import com.pulse.player.ui.util.AudioFormatBadgeResolver
import com.pulse.player.ui.util.ClipRangeMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InsightsAndCraftFeaturesTest {

    private fun fakeTrack(
        id: String,
        title: String = "Track $id",
        artist: String = "Artist",
        album: String = "Album",
        durationMs: Long = 180_000L,
        isFavorite: Boolean = false,
        uri: String = "content://media/$id"
    ) = Track(
        id = id,
        uri = uri,
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        isFavorite = isFavorite
    )

    @Test
    fun audioFormatBadgeResolver_detectsFlacHiResWavAacMp3AndUnknown() {
        // Hi-Res FLAC (> 1100 kbps)
        val hiResFlac = AudioFormatBadgeResolver.resolve(
            mimeType = "audio/flac",
            fileName = "song.flac",
            durationMs = 100_000L,
            sizeBytes = 25_000_000L // ~2000 kbps
        )
        assertEquals("FLAC", hiResFlac.codecLabel)
        assertEquals("Hi-Res", hiResFlac.tierLabel)
        assertTrue(hiResFlac.isHiRes)
        assertTrue(hiResFlac.isLossless)

        // Standard Lossless FLAC (<= 1100 kbps)
        val stdFlac = AudioFormatBadgeResolver.resolve(
            mimeType = null,
            fileName = "track.FLAC",
            durationMs = 200_000L,
            sizeBytes = 20_000_000L // 800 kbps
        )
        assertEquals("FLAC", stdFlac.codecLabel)
        assertEquals("Lossless", stdFlac.tierLabel)
        assertFalse(stdFlac.isHiRes)
        assertTrue(stdFlac.isLossless)

        // WAV via codec hint
        val wav = AudioFormatBadgeResolver.resolve(
            mimeType = null,
            fileName = "master",
            durationMs = 100_000L,
            sizeBytes = 17_640_000L, // ~1411 kbps
            codecHint = "pcm_s16le"
        )
        assertEquals("WAV", wav.codecLabel)
        assertTrue(wav.isLossless)

        // HQ AAC
        val aac = AudioFormatBadgeResolver.resolve(
            mimeType = "audio/mp4",
            fileName = "track.m4a",
            durationMs = 100_000L,
            sizeBytes = 4_000_000L // 320 kbps
        )
        assertEquals("AAC", aac.codecLabel)
        assertEquals("HQ", aac.tierLabel)
        assertFalse(aac.isLossless)

        // Standard MP3
        val mp3 = AudioFormatBadgeResolver.resolve(
            mimeType = "audio/mpeg",
            fileName = "old.mp3",
            durationMs = 100_000L,
            sizeBytes = 1_600_000L // 128 kbps
        )
        assertEquals("MP3", mp3.codecLabel)
        assertEquals("Standard", mp3.tierLabel)

        // Unknown format
        val unknown = AudioFormatBadgeResolver.resolve(
            mimeType = null,
            fileName = "stream_item",
            durationMs = 0L,
            sizeBytes = 0L
        )
        assertEquals("AUDIO", unknown.codecLabel)
        assertEquals("Standard", unknown.tierLabel)
        assertNull(unknown.estimatedKbps)
    }

    @Test
    fun trophyEvaluator_clampsValuesAndMarksUnlocks() {
        val trophies = TrophyEvaluator.evaluate(
            totalPlays = 10,
            bestStreakDays = 7,
            distinctTracks = 10,
            nightMinutes = 95,
            morningMinutes = 30,
            completedFocusSessions = 4,
            quizBestStreak = 3,
            favoritesCount = 1
        )
        assertEquals(8, trophies.size)

        val firstSpin = trophies.first { it.id == "first_spin" }
        assertTrue(firstSpin.unlocked)
        assertEquals(1, firstSpin.current)
        assertEquals(1f, firstSpin.progress, 0.001f)

        val streak7 = trophies.first { it.id == "streak_7" }
        assertTrue(streak7.unlocked)

        val streak30 = trophies.first { it.id == "streak_30" }
        assertFalse(streak30.unlocked)
        assertEquals(7, streak30.current)

        val nightOwl = trophies.first { it.id == "night_owl" }
        assertTrue(nightOwl.unlocked)
        assertEquals(60, nightOwl.current) // clamped to target

        val morningRiser = trophies.first { it.id == "morning_riser" }
        assertFalse(morningRiser.unlocked)
        assertEquals(0.5f, morningRiser.progress, 0.001f)

        val curator = trophies.first { it.id == "curator" }
        assertTrue(curator.unlocked) // quizBestStreak * 2 = 6 -> clamped to 5
        assertEquals(5, curator.current)
    }

    @Test
    fun dayGreetingPlanner_coversAllFourSlotsAndThrowbackFallback() {
        assertEquals(DaySlot.MORNING, DayGreetingPlanner.slotForHour(8))
        assertEquals(DaySlot.AFTERNOON, DayGreetingPlanner.slotForHour(14))
        assertEquals(DaySlot.EVENING, DayGreetingPlanner.slotForHour(19))
        assertEquals(DaySlot.LATE_NIGHT, DayGreetingPlanner.slotForHour(2))
        assertEquals(DaySlot.LATE_NIGHT, DayGreetingPlanner.slotForHour(23))

        val t1 = fakeTrack("1", durationMs = 120_000L)
        val t2 = fakeTrack("2", durationMs = 300_000L, isFavorite = true)
        val t3 = fakeTrack("3", durationMs = 200_000L)

        // Fallback to last library track when recent/favorites are empty
        val fallback = DayGreetingPlanner.build(
            hourOfDay = 14,
            tracks = listOf(t1, t2, t3),
            favorites = emptyList(),
            recentOrTop = emptyList()
        )
        assertEquals(DaySlot.AFTERNOON, fallback.slot)
        assertEquals("2", fallback.mixTracks.first().id) // longest first for afternoon
        assertEquals("3", fallback.throwbackTrack?.id)

        // Prefer recentOrTop for throwback
        val withRecent = DayGreetingPlanner.build(
            hourOfDay = 2,
            tracks = listOf(t1, t2, t3),
            favorites = listOf(t2),
            recentOrTop = listOf(t1)
        )
        assertEquals(DaySlot.LATE_NIGHT, withRecent.slot)
        assertEquals("1", withRecent.throwbackTrack?.id)
        assertEquals("1", withRecent.mixTracks.first().id) // shortest first for late night
    }

    @Test
    fun albumJourneyCalc_computesHeatCompletionAndUnplayedFirstOrder() {
        val empty = AlbumJourneyCalc.build(emptyList(), emptyMap())
        assertEquals(0, empty.totalTracks)
        assertEquals(0f, empty.completionFraction, 0.001f)

        val tracks = listOf(fakeTrack("a"), fakeTrack("b"), fakeTrack("c"), fakeTrack("d"))
        val summary = AlbumJourneyCalc.build(
            albumTracks = tracks,
            playCountByTrackId = mapOf("a" to 10, "b" to 0, "c" to 5, "d" to 0)
        )
        assertEquals(4, summary.totalTracks)
        assertEquals(2, summary.heardTracks)
        assertEquals(2, summary.unplayedCount)
        assertEquals(0.5f, summary.completionFraction, 0.001f)
        assertEquals(1f, summary.heatEntries[0].heatFraction, 0.001f) // max plays -> 1.0
        assertEquals(0.12f, summary.heatEntries[1].heatFraction, 0.001f) // unplayed baseline
        assertEquals(listOf("b", "d", "a", "c"), summary.unplayedFirstQueue.map { it.id })

        assertEquals(
            0.75f,
            AlbumJourneyCalc.completionFraction(listOf("a", "b", "c", "d"), setOf("b")),
            0.001f
        )
        assertEquals(0f, AlbumJourneyCalc.completionFraction(emptyList(), setOf("b")), 0.001f)
    }

    @Test
    fun clipRangeMath_clampsNudgesAndRoundTripsLabels() {
        val clamped = ClipRangeMath.clampRange(-500L, 1_000L, 60_000L)
        assertEquals(0L to 2_000L, clamped)

        val nudgedStart = ClipRangeMath.nudgeStart(10_000L, 20_000L, -1_000L, 60_000L)
        assertEquals(9_000L to 20_000L, nudgedStart)

        val nudgedEnd = ClipRangeMath.nudgeEnd(10_000L, 20_000L, 1_000L, 60_000L)
        assertEquals(10_000L to 21_000L, nudgedEnd)

        val encoded = ClipRangeMath.encodeLabel(12_345L, 28_000L, "Guitar Solo")
        val decoded = ClipRangeMath.decodeLabel(encoded)
        assertNotNull(decoded)
        assertEquals(12_345L, decoded!!.startMs)
        assertEquals(28_000L, decoded.endMs)
        assertEquals("Guitar Solo", decoded.title)

        val blankTitleEncoded = ClipRangeMath.encodeLabel(5_000L, 9_000L, "   ")
        assertEquals("Saved Hook", ClipRangeMath.decodeLabel(blankTitleEncoded)!!.title)

        assertNull(ClipRangeMath.decodeLabel("Regular bookmark"))
        assertNull(ClipRangeMath.decodeLabel("[CLIP:9000-5000] Inverted"))
    }
}
