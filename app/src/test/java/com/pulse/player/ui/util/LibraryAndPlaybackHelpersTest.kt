package com.pulse.player.ui.util

import com.pulse.player.playback.Track
import com.pulse.player.playback.TrackAudioProfileCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryAndPlaybackHelpersTest {

    private fun track(
        id: String,
        title: String = "Track $id",
        artist: String = "Artist $id",
        album: String = "Album $id",
        genre: String = "Rock",
        year: Int = 2024,
        durationMs: Long = 180_000L
    ) = Track(
        id = id,
        uri = "content://media/$id",
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        isFavorite = false,
        genre = genre,
        year = year
    )

    @Test
    fun smartShuffleTracks_spacesOutRepeatedArtists() {
        val input = listOf(
            track("1", artist = "Alpha"),
            track("2", artist = "Alpha"),
            track("3", artist = "Alpha"),
            track("4", artist = "Beta"),
            track("5", artist = "Beta"),
            track("6", artist = "Gamma"),
            track("7", artist = "Gamma")
        )
        val shuffled = smartShuffleTracks(input, anchorId = "1", seed = 42L)
        assertEquals(input.size, shuffled.size)
        assertEquals("1", shuffled.first().id)
        for (i in 1 until shuffled.size) {
            assertNotEquals(
                "Adjacent tracks at ${i - 1} and $i shared artist ${shuffled[i].artist}",
                shuffled[i - 1].artist,
                shuffled[i].artist
            )
        }
    }

    @Test
    fun smartShuffleTracks_deterministicBySeedAndPreservesAllTracks() {
        val input = listOf(
            track("a", artist = "One"),
            track("b", artist = "Two"),
            track("c", artist = "Three"),
            track("d", artist = "One")
        )
        val first = smartShuffleTracks(input, anchorId = null, seed = 99L).map { it.id }
        val second = smartShuffleTracks(input, anchorId = null, seed = 99L).map { it.id }
        assertEquals(first, second)
        assertEquals(input.map { it.id }.toSet(), first.toSet())
    }

    @Test
    fun smartShuffleTracks_handlesEmptySingleAndSingleArtist() {
        assertTrue(smartShuffleTracks(emptyList()).isEmpty())
        val single = listOf(track("only"))
        assertEquals(single, smartShuffleTracks(single))

        val sameArtist = listOf(
            track("1", artist = "Solo"),
            track("2", artist = "Solo"),
            track("3", artist = "Solo")
        )
        val shuffled = smartShuffleTracks(sameArtist, anchorId = "2", seed = 7L)
        assertEquals(3, shuffled.size)
        assertEquals("2", shuffled.first().id)
        assertEquals(setOf("1", "2", "3"), shuffled.map { it.id }.toSet())
    }

    @Test
    fun tempoPitchPresets_matchAndAvoidDoublePitchShift() {
        assertTrue(TempoPitchPreset.NORMAL.matches(1.0f, 0f, true))
        assertTrue(TempoPitchPreset.SLOWED.matches(0.85f, 0f, false))
        assertFalse(TempoPitchPreset.SLOWED.matches(0.85f, 0f, true))

        // Slowed should yield pitch factor equal to its speed (no double-shift)
        val slowedPitch = TrackAudioProfileCodec.computePitchFactor(
            speed = TempoPitchPreset.SLOWED.speed,
            pitchLocked = TempoPitchPreset.SLOWED.pitchLocked,
            pitchSemitones = TempoPitchPreset.SLOWED.pitchSemitones
        )
        assertEquals(0.85f, slowedPitch, 0.01f)

        // Podcast keeps pitch locked at 1.0f
        val podcastPitch = TrackAudioProfileCodec.computePitchFactor(
            speed = TempoPitchPreset.PODCAST.speed,
            pitchLocked = TempoPitchPreset.PODCAST.pitchLocked,
            pitchSemitones = TempoPitchPreset.PODCAST.pitchSemitones
        )
        assertEquals(1.0f, podcastPitch, 0.01f)
    }

    @Test
    fun groupTracksByGenre_groupsCaseInsensitivelyAndPutsUnspecifiedLast() {
        val input = listOf(
            track("1", title = "Song Z", genre = "Rock", durationMs = 120_000L),
            track("2", title = "Song A", genre = "rock", durationMs = 180_000L),
            track("3", title = "Song B", genre = "Jazz", durationMs = 200_000L),
            track("4", title = "Song C", genre = "", durationMs = 90_000L),
            track("5", title = "Song D", genre = "<unknown>", durationMs = 60_000L),
            track("6", title = "Song E", genre = "Unknown Genre", durationMs = 60_000L)
        )
        val groups = groupTracksByGenre(input)
        assertEquals(3, groups.size)
        assertEquals("rock", groups[0].key)
        assertEquals(2, groups[0].trackCount)
        assertEquals(300_000L, groups[0].totalDurationMs)
        assertEquals("Song A", groups[0].tracks.first().title)

        assertEquals("jazz", groups[1].key)
        assertEquals(1, groups[1].trackCount)

        assertEquals("Unspecified", groups[2].name)
        assertEquals(3, groups[2].trackCount)
    }

    @Test
    fun filterMissingMetadata_detectsBlankPlaceholdersAndInvalidYears() {
        val input = listOf(
            track("1", artist = "Unknown Artist", album = "Good", genre = "Pop", year = 2023),
            track("2", artist = "Good", album = "<unknown>", genre = "Pop", year = 2023),
            track("3", artist = "Good", album = "Good", genre = "  ", year = 2023),
            track("4", artist = "Good", album = "Good", genre = "Pop", year = 0),
            track("5", artist = "Good", album = "Good", genre = "Pop", year = 2024)
        )
        assertEquals(listOf("1"), filterMissingMetadata(input, MissingMetadataField.ARTIST).map { it.id })
        assertEquals(listOf("2"), filterMissingMetadata(input, MissingMetadataField.ALBUM).map { it.id })
        assertEquals(listOf("3"), filterMissingMetadata(input, MissingMetadataField.GENRE).map { it.id })
        assertEquals(listOf("4"), filterMissingMetadata(input, MissingMetadataField.YEAR).map { it.id })
    }

    @Test
    fun formatTotalDurationCompact_formatsHoursMinutesAndSeconds() {
        assertEquals("45s", formatTotalDurationCompact(45_000L))
        assertEquals("12m", formatTotalDurationCompact(12 * 60_000L))
        assertEquals("2h", formatTotalDurationCompact(2 * 3_600_000L))
        assertEquals("1h 25m", formatTotalDurationCompact(85 * 60_000L))
    }

    @Test
    fun computeQueueEta_scalesByPlaybackSpeed() {
        val q = listOf(
            track("1", durationMs = 120_000L),
            track("2", durationMs = 180_000L),
            track("3", durationMs = 60_000L)
        )
        // Current track at 60s -> 60s + 180s + 60s = 300s remaining
        val normal = computeQueueEta(q, currentIndex = 0, positionMs = 60_000L, speed = 1.0f, nowMs = 1_000_000L)
        assertEquals(2, normal.remainingTrackCount)
        assertEquals(300_000L, normal.remainingDurationMs)
        assertEquals(1_300_000L, normal.etaEpochMs)

        // At 2.0x speed -> 150s remaining
        val fast = computeQueueEta(q, currentIndex = 0, positionMs = 60_000L, speed = 2.0f, nowMs = 1_000_000L)
        assertEquals(150_000L, fast.remainingDurationMs)
        assertEquals(1_150_000L, fast.etaEpochMs)
    }

    @Test
    fun filterQueueMatches_preservesOriginalIndices() {
        val q = listOf(
            track("1", title = "Midnight Drive", artist = "Echo"),
            track("2", title = "Sunburst", artist = "Nova"),
            track("3", title = "Midnight Rain", artist = "Echo")
        )
        val matches = filterQueueMatches(q, "midnight")
        assertEquals(listOf(0, 2), matches.map { it.first })
        assertEquals(listOf("1", "3"), matches.map { it.second.id })
        assertEquals(3, filterQueueMatches(q, "  ").size)
    }

    @Test
    fun findPlaylistDuplicateIndices_catchesIdAndMetaDuplicatesKeepingFirst() {
        val tracks = listOf(
            track("1", title = "Aurora", artist = "Vela"),
            track("2", title = "Orbit", artist = "Kora"),
            track("1", title = "Aurora", artist = "Vela"), // exact ID dup
            track("4", title = "aurora", artist = "Vela "), // case/space meta dup
            track("5", title = "Untitled", artist = "Unknown Artist"),
            track("6", title = "Untitled", artist = "Unknown Artist") // missing artist should NOT collide
        )
        assertEquals(listOf(2, 3), findPlaylistDuplicateIndices(tracks))
    }

    @Test
    fun ratings_normalizeAndComputeSummary() {
        assertEquals(0, normalizeRating(-3))
        assertEquals(0, normalizeRating(0))
        assertEquals(4, normalizeRating(4))
        assertEquals(5, normalizeRating(9))

        val empty = computeRatingSummary(emptyMap())
        assertEquals(0, empty.ratedCount)
        assertEquals(0, empty.topRatedCount)
        assertEquals(0f, empty.averageRating, 0.001f)

        val summary = computeRatingSummary(
            mapOf("a" to 5, "b" to 4, "c" to 3, "d" to 0, "e" to 8)
        )
        assertEquals(4, summary.ratedCount)
        assertEquals(3, summary.topRatedCount) // 5, 4, and clamped 5
        assertEquals(4.25f, summary.averageRating, 0.001f)
    }

    @Test
    fun groupTracksByDecade_ordersDescendingWithUnknownYearLast() {
        val input = listOf(
            track("1", title = "Classic", year = 1994),
            track("2", title = "Late 90s", year = 1999),
            track("3", title = "Modern B", year = 2024),
            track("4", title = "Modern A", year = 2024),
            track("5", title = "No Year", year = 0),
            track("6", title = "Bad Year", year = 1800)
        )
        val groups = groupTracksByDecade(input)
        assertEquals(listOf("2020s", "1990s", "Unknown Year"), groups.map { it.label })
        assertEquals(listOf("4", "3"), groups[0].tracks.map { it.id })
        assertEquals(listOf("2", "1"), groups[1].tracks.map { it.id })
        assertEquals(2, groups[2].trackCount)
    }

    @Test
    fun computeLibraryHealth_countsMissingTagsReplayGainAndUnrated() {
        val empty = computeLibraryHealth(emptyList())
        assertEquals(100, empty.healthScorePercent)
        assertEquals(0, empty.totalTracks)

        val complete = track("1", artist = "A", album = "B", genre = "Pop", year = 2022)
            .copy(replayGainTrackDb = -4.5f)
        val incomplete = track("2", artist = "Unknown Artist", album = "", genre = "<unknown>", year = 0)
            .copy(replayGainTrackDb = 0f)

        val health = computeLibraryHealth(
            tracks = listOf(complete, incomplete),
            ratings = mapOf("1" to 5, "2" to 0)
        )
        assertEquals(2, health.totalTracks)
        assertEquals(1, health.missingArtist)
        assertEquals(1, health.missingAlbum)
        assertEquals(1, health.missingGenre)
        assertEquals(1, health.missingYear)
        assertEquals(1, health.missingReplayGain)
        assertEquals(1, health.unratedCount)
        assertEquals(50, health.healthScorePercent)
    }

    @Test
    fun sortTracksForPlaylist_sortsByAllModesCorrectly() {
        val t1 = track("1", title = "Zeta", artist = "Bob", album = "X", year = 2020, durationMs = 200_000L)
        val t2 = track("2", title = "Alpha", artist = "Alice", album = "Y", year = 2024, durationMs = 120_000L)
        val t3 = track("3", title = "Middle", artist = "Alice", album = "A", year = 2018, durationMs = 300_000L)
        val ratings = mapOf("1" to 3, "2" to 5, "3" to 4)
        val list = listOf(t1, t2, t3)

        assertEquals(listOf("2", "3", "1"), sortTracksForPlaylist(list, ratings, PlaylistSortMode.TITLE_ASC).map { it.id })
        assertEquals(listOf("3", "2", "1"), sortTracksForPlaylist(list, ratings, PlaylistSortMode.ARTIST_ASC).map { it.id })
        assertEquals(listOf("3", "1", "2"), sortTracksForPlaylist(list, ratings, PlaylistSortMode.ALBUM_ASC).map { it.id })
        assertEquals(listOf("2", "1", "3"), sortTracksForPlaylist(list, ratings, PlaylistSortMode.YEAR_DESC).map { it.id })
        assertEquals(listOf("3", "1", "2"), sortTracksForPlaylist(list, ratings, PlaylistSortMode.DURATION_DESC).map { it.id })
        assertEquals(listOf("2", "3", "1"), sortTracksForPlaylist(list, ratings, PlaylistSortMode.RATING_DESC).map { it.id })
        assertEquals(setOf("1", "2", "3"), sortTracksForPlaylist(list, ratings, PlaylistSortMode.SHUFFLE, seed = 7L).map { it.id }.toSet())
    }

    @Test
    fun matchBookmarkNotes_ignoresDefaultLabelsAndMatchesNotes() {
        val t1 = track("1", title = "Skyline")
        val trackMap = mapOf("1" to t1)
        val bookmarks = listOf(
            Triple(10L, "1", 45_000L to "Moment @ 0:45"),
            Triple(11L, "1", 92_000L to "Guitar solo peak"),
            Triple(12L, "missing", 10_000L to "Guitar intro")
        )
        val matches = matchBookmarkNotes(bookmarks, trackMap, "guitar")
        assertEquals(1, matches.size)
        assertEquals(11L, matches[0].bookmarkId)
        assertEquals(92_000L, matches[0].positionMs)
        assertTrue(matchBookmarkNotes(bookmarks, trackMap, "a").isEmpty())
    }

    @Test
    fun matchLyricSnippets_extractsTimestampsAndSkipsMetaTags() {
        val t1 = track("1", title = "Starlight")
        val t2 = track("2", title = "Neon")
        val lrc1 = """
            [ar:Test Artist]
            [ti:Starlight]
            [01:23.45]Chasing neon lights tonight
            [01:30.00]Neon echoes in the dark
        """.trimIndent()
        val lrc2 = "Plain lyrics with Neon glow"

        val matches = matchLyricSnippets(
            lyricsEntries = listOf("1" to lrc1, "2" to lrc2),
            trackById = mapOf("1" to t1, "2" to t2),
            query = "neon"
        )
        assertEquals(2, matches.size)
        assertEquals("1", matches[0].track.id)
        assertEquals(83_450L, matches[0].positionMs)
        assertEquals("Chasing neon lights tonight", matches[0].snippet)
        assertEquals("2", matches[1].track.id)
        assertEquals(null, matches[1].positionMs)
    }

    @Test
    fun folderDurationsAndPinnedOrdering_workProperly() {
        val t1 = track("1", durationMs = 100_000L).copy(folder = "/Music/Rock")
        val t2 = track("2", durationMs = 200_000L).copy(folder = "/Music/Rock/Live")
        val t3 = track("3", durationMs = 50_000L).copy(folder = "/Music/Jazz")
        val map = computeFolderDurationMap(listOf(t1, t2, t3))

        assertEquals(100_000L, map["/Music/Rock"])
        assertEquals(300_000L, recursiveFolderDurationMs("/Music/Rock", map))
        assertEquals(350_000L, recursiveFolderDurationMs("/Music", map))

        val ordered = sortWithPinnedPaths(
            items = listOf("/Music/A", "/Music/Jazz", "/Music/Rock"),
            pinnedPaths = setOf("/Music/Rock")
        ) { it }
        assertEquals(listOf("/Music/Rock", "/Music/A", "/Music/Jazz"), ordered)
    }

    @Test
    fun listeningCalendarAndOnThisDay_computeAccurately() {
        val today = 20_000L
        val days = buildListeningCalendarDays(
            eventsDayAndDuration = listOf(
                today to 60_000L,
                today to 120_000L,
                today to 60_000L,
                today to 60_000L,
                (today - 2) to 90_000L,
                (today - 40) to 90_000L // outside 28-day window
            ),
            todayEpochDay = today,
            days = 28
        )
        assertEquals(28, days.size)
        assertEquals(4, days.last().playCount)
        assertEquals(300_000L, days.last().totalListenedMs)
        assertEquals(4, days.last().intensityLevel)
        assertEquals(1, days[25].playCount)
        assertEquals(1, days[25].intensityLevel)
        assertEquals(0, days.first().playCount)
        assertEquals(0, days.first().intensityLevel)

        val onThisDay = filterOnThisDayMatches(
            items = listOf(
                Triple(2026, 12, 25), // current year -> excluded
                Triple(2023, 12, 25),
                Triple(2025, 12, 25),
                Triple(2024, 12, 24)  // different day -> excluded
            ),
            todayMonth = 12,
            todayDay = 25,
            todayYear = 2026
        ) { it }
        assertEquals(listOf(Triple(2025, 12, 25), Triple(2023, 12, 25)), onThisDay)
    }

    @Test
    fun albumAndArtistStats_aggregateDurationYearAndAverageRating() {
        val tracks = listOf(
            track("1", artist = "Nova", album = "Horizon", year = 2019, durationMs = 120_000L),
            track("2", artist = "nova", album = "horizon", year = 2023, durationMs = 180_000L),
            track("3", artist = "Echo", album = "Pulse", year = 0, durationMs = 90_000L)
        )
        val ratings = mapOf("1" to 4, "2" to 5, "3" to 0)

        val albumStats = computeAlbumStatsMap(tracks, ratings)
        val horizon = albumStats["horizon"]!!
        assertEquals(300_000L, horizon.totalDurationMs)
        assertEquals(2023, horizon.latestYear)
        assertEquals(4.5f, horizon.averageRating, 0.001f)

        val pulse = albumStats["pulse"]!!
        assertEquals(90_000L, pulse.totalDurationMs)
        assertEquals(0, pulse.latestYear)
        assertEquals(0f, pulse.averageRating, 0.001f)

        val artistStats = computeArtistStatsMap(tracks, ratings)
        assertEquals(300_000L, artistStats["nova"]!!.totalDurationMs)
        assertEquals(4.5f, artistStats["nova"]!!.averageRating, 0.001f)
        assertEquals(90_000L, artistStats["echo"]!!.totalDurationMs)
    }

    @Test
    fun findLyricMatchIndices_matchesCaseInsensitivelyAndIgnoresBlankQuery() {
        val lines = listOf("First line", "Chasing the LIGHT", "Darkness fades", "Light returns")
        assertEquals(listOf(1, 3), findLyricMatchIndices(lines, "light"))
        assertTrue(findLyricMatchIndices(lines, "   ").isEmpty())
        assertTrue(findLyricMatchIndices(lines, "missing").isEmpty())
    }

    @Test
    fun buildLibraryCsv_escapesCommasAndQuotesPerRfc4180() {
        val t1 = track(
            id = "1",
            title = "Hello, \"World\"",
            artist = "A, B",
            album = "Test Album",
            genre = "Indie",
            year = 2024,
            durationMs = 185_000L
        ).copy(codec = "FLAC", dataPath = "/Music/hello.flac")
        val csv = buildLibraryCsv(listOf(t1), mapOf("1" to 5))
        val lines = csv.trimEnd().lines()
        assertEquals("Title,Artist,Album,Genre,Year,DurationSec,Rating,Codec,Path", lines[0])
        assertEquals("\"Hello, \"\"World\"\"\",\"A, B\",Test Album,Indie,2024,185,5,FLAC,/Music/hello.flac", lines[1])
    }

    @Test
    fun buildLibraryM3u8_formatsHeaderExtInfAndPaths() {
        val t1 = track(id = "1", title = "Dawn", artist = "Sol", durationMs = 200_000L)
            .copy(dataPath = "/Music/dawn.mp3")
        val t2 = track(id = "2", title = "Instrumental", artist = "", durationMs = 95_000L)
        val m3u = buildLibraryM3u8(listOf(t1, t2)).trimEnd().lines()
        assertEquals(
            listOf(
                "#EXTM3U",
                "#EXTINF:200,Sol - Dawn",
                "/Music/dawn.mp3",
                "#EXTINF:95,Instrumental",
                "content://media/2"
            ),
            m3u
        )
    }

    @Test
    fun matchTrackNotes_findsCaseInsensitiveMatchesAndSkipsBlankNotes() {
        val t1 = track(id = "1", title = "Night Drive", artist = "Aria")
        val t2 = track(id = "2", title = "Quiet Morning", artist = "Sol")
        val notes = mapOf(
            "1" to "Great bass drop for LATE runs",
            "2" to "   ",
            "missing" to "late note without track"
        )
        val matches = matchTrackNotes(notes, mapOf("1" to t1, "2" to t2), "late")
        assertEquals(1, matches.size)
        assertEquals("1", matches.first().track.id)
        assertEquals("Great bass drop for LATE runs", matches.first().note)
        assertEquals(emptyList<TrackNoteSearchMatch>(), matchTrackNotes(notes, mapOf("1" to t1), "a"))
    }

    @Test
    fun formatRecycleAgeBadge_formatsExpectedThresholds() {
        val day = 86_400_000L
        val now = 100L * day
        assertEquals("Unknown", formatRecycleAgeBadge(0L, now))
        assertEquals("Today", formatRecycleAgeBadge(now - 3_600_000L, now))
        assertEquals("1d ago", formatRecycleAgeBadge(now - day, now))
        assertEquals("5d ago", formatRecycleAgeBadge(now - 5L * day, now))
        assertEquals("2w ago", formatRecycleAgeBadge(now - 14L * day, now))
        assertEquals("2mo ago", formatRecycleAgeBadge(now - 65L * day, now))
    }

    @Test
    fun filterDuplicateGroupsByQuery_matchesCaseInsensitiveAndEmptyPassesAll() {
        val items = listOf("Echo /Downloads/Music", "Pulse /SDCard/Flac")
        assertEquals(items, filterDuplicateGroupsByQuery(items, "  ") { it })
        assertEquals(listOf("Pulse /SDCard/Flac"), filterDuplicateGroupsByQuery(items, "flac") { it })
        assertEquals(emptyList<String>(), filterDuplicateGroupsByQuery(items, "classical") { it })
    }

    @Test
    fun formatSleepStatusShort_coversAllModes() {
        assertEquals("05:00", formatSleepStatusShort(300_000L, false, 0, false) { "05:00" })
        assertEquals("1 track", formatSleepStatusShort(0L, true, 0, false) { "00:00" })
        assertEquals("3 tracks", formatSleepStatusShort(0L, false, 3, false) { "00:00" })
        assertEquals("Queue end", formatSleepStatusShort(0L, false, 0, true) { "00:00" })
        assertNull(formatSleepStatusShort(0L, false, 0, false) { "00:00" })
    }

    @Test
    fun isSuggestedNoisyFolder_detectsCommonNonMusicFolders() {
        assertTrue(isSuggestedNoisyFolder("/storage/emulated/0/WhatsApp/Media/WhatsApp Audio"))
        assertTrue(isSuggestedNoisyFolder("/sdcard/Ringtones"))
        assertTrue(isSuggestedNoisyFolder("/sdcard/Call Recordings"))
        assertFalse(isSuggestedNoisyFolder("/storage/emulated/0/Music/FLAC"))
    }

    @Test
    fun historyDayGroupLabel_bucketsTodayYesterdayThisWeekAndEarlier() {
        val zone = java.time.ZoneOffset.UTC
        val nowMs = java.time.LocalDate.of(2026, 6, 15).atTime(12, 0).toInstant(zone).toEpochMilli()
        val todayMs = java.time.LocalDate.of(2026, 6, 15).atTime(8, 0).toInstant(zone).toEpochMilli()
        val yesterdayMs = java.time.LocalDate.of(2026, 6, 14).atTime(23, 0).toInstant(zone).toEpochMilli()
        val thisWeekMs = java.time.LocalDate.of(2026, 6, 10).atTime(10, 0).toInstant(zone).toEpochMilli()
        val earlierMs = java.time.LocalDate.of(2026, 6, 1).atTime(10, 0).toInstant(zone).toEpochMilli()
        assertEquals("Today", historyDayGroupLabel(todayMs, nowMs, zone))
        assertEquals("Yesterday", historyDayGroupLabel(yesterdayMs, nowMs, zone))
        assertEquals("This Week", historyDayGroupLabel(thisWeekMs, nowMs, zone))
        assertEquals("Earlier", historyDayGroupLabel(earlierMs, nowMs, zone))
    }

    @Test
    fun matchesHistoryEvent_checksTitleArtistAndOrigin() {
        assertTrue(matchesHistoryEvent("Midnight City", "M83", "Spotify", "  "))
        assertTrue(matchesHistoryEvent("Midnight City", "M83", "Spotify", "midnight"))
        assertTrue(matchesHistoryEvent("Midnight City", "M83", "Spotify", "m83"))
        assertTrue(matchesHistoryEvent("Midnight City", "M83", "Spotify", "spot"))
        assertFalse(matchesHistoryEvent("Midnight City", "M83", "Spotify", "lastfm"))
    }

    @Test
    fun filterTracksForCleanup_matchesTagsAndYear() {
        val list = listOf(
            track("1", title = "Karma Police", artist = "Radiohead", album = "OK Computer", genre = "Alt Rock", year = 1997),
            track("2", title = "One More Time", artist = "Daft Punk", album = "Discovery", genre = "Electronic", year = 2001)
        )
        assertEquals(list, filterTracksForCleanup(list, ""))
        assertEquals(listOf("1"), filterTracksForCleanup(list, "radiohead").map { it.id })
        assertEquals(listOf("1"), filterTracksForCleanup(list, "1997").map { it.id })
        assertEquals(listOf("2"), filterTracksForCleanup(list, "electronic").map { it.id })
        assertEquals(emptyList<String>(), filterTracksForCleanup(list, "jazz").map { it.id })
    }

    @Test
    fun formatLoopSpanLabel_formatsCompactDurations() {
        assertNull(formatLoopSpanLabel(null, 10_000L))
        assertNull(formatLoopSpanLabel(10_000L, null))
        assertNull(formatLoopSpanLabel(10_000L, 10_000L))
        assertEquals("33s", formatLoopSpanLabel(10_000L, 43_000L))
        assertEquals("1m", formatLoopSpanLabel(0L, 60_000L))
        assertEquals("1m 15s", formatLoopSpanLabel(5_000L, 80_000L))
    }
}

