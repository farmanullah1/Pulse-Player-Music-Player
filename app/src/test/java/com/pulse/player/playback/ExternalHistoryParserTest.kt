package com.pulse.player.playback

import com.pulse.player.data.db.TrackEntity
import com.pulse.player.data.scan.norm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalHistoryParserTest {

    private fun sampleTrack(
        id: String,
        title: String,
        artist: String,
        album: String = "",
        durationMs: Long = 210_000L
    ) = TrackEntity(
        id = id,
        uri = "content://media/external/audio/media/$id",
        displayName = "$title.flac",
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        normTitle = norm(title),
        normArtist = norm(artist),
        normAlbum = norm(album)
    )

    private val library = listOf(
        sampleTrack("ms:1", "Midnight City", "M83", "Hurry Up, We're Dreaming", 244_000L),
        sampleTrack("ms:2", "Starboy (feat. Daft Punk)", "The Weeknd", "Starboy", 230_000L),
        sampleTrack("ms:3", "Title, Part 1", "The Creator", "Test Album", 195_000L),
        sampleTrack("ms:4", "Dreams", "Fleetwood Mac", "Rumours", 257_000L)
    )

    @Test
    fun spotifyClassicJson_filtersMicroSkipsAndMatchesWithFeatNormalization() {
        val raw = """
            [
              {
                "endTime": "2025-03-10 18:45",
                "artistName": "The Weeknd",
                "trackName": "Starboy",
                "msPlayed": 225000
              },
              {
                "endTime": "2025-03-10 18:50",
                "artistName": "Fleetwood Mac",
                "trackName": "Dreams",
                "msPlayed": 4500
              },
              {
                "endTime": "2025-03-10 18:52",
                "artistName": "Unknown Artist",
                "trackName": "Missing Song",
                "msPlayed": 180000
              }
            ]
        """.trimIndent()

        val preview = ExternalHistoryParser.parseAndMatch(raw, "StreamingHistory0.json", library)
        assertEquals("Spotify Export", preview.detectedFormatLabel)
        assertEquals(HistoryWriter.ImportOrigin.SPOTIFY, preview.origin)
        // Micro-skip (4500ms < 10s) is dropped during parsing
        assertEquals(2, preview.totalParsedRows)
        assertEquals(1, preview.matchedRecords.size)
        assertEquals("ms:2", preview.matchedRecords.first().trackId)
        assertEquals(225_000L, preview.matchedRecords.first().listenedMs)
        assertEquals(listOf("Unknown Artist — Missing Song"), preview.unmatchedSampleLabels)
    }

    @Test
    fun spotifyExtendedJson_matchesEndsongFormat() {
        val raw = """
            [
              {
                "ts": "2025-04-01T12:30:00Z",
                "ms_played": 244000,
                "master_metadata_track_name": "Midnight City",
                "master_metadata_album_artist_name": "M83",
                "master_metadata_album_album_name": "Hurry Up, We're Dreaming"
              }
            ]
        """.trimIndent()

        val preview = ExternalHistoryParser.parseAndMatch(raw, "endsong_0.json", library)
        assertEquals("Spotify Export", preview.detectedFormatLabel)
        assertEquals(1, preview.matchedRecords.size)
        assertEquals("ms:1", preview.matchedRecords.first().trackId)
        assertEquals(HistoryWriter.ImportOrigin.SPOTIFY, preview.matchedRecords.first().origin)
        assertTrue(preview.matchedRecords.first().playedAtMs > 0L)
    }

    @Test
    fun listenBrainzJsonAndJsonl_parseCorrectly() {
        val jsonl = """
            {"listened_at": 1700000100, "track_metadata": {"artist_name": "Fleetwood Mac", "track_name": "Dreams", "release_name": "Rumours", "additional_info": {"duration_ms": 257000}}}
            {"listened_at": 1700000500, "track_metadata": {"artist_name": "M83", "track_name": "Midnight City", "release_name": "Hurry Up, We're Dreaming"}}
        """.trimIndent()

        val jsonlPreview = ExternalHistoryParser.parseAndMatch(jsonl, "listens.jsonl", library)
        assertEquals("ListenBrainz Export", jsonlPreview.detectedFormatLabel)
        assertEquals(HistoryWriter.ImportOrigin.LISTEN_BRAINZ, jsonlPreview.origin)
        assertEquals(2, jsonlPreview.matchedRecords.size)
        assertEquals(listOf("ms:4", "ms:1"), jsonlPreview.matchedRecords.map { it.trackId })

        val payloadJson = """
            {
              "payload": {
                "listens": [
                  {
                    "listened_at": 1700001000,
                    "track_metadata": {
                      "artist_name": "M83",
                      "track_name": "Midnight City"
                    }
                  }
                ]
              }
            }
        """.trimIndent()

        val objPreview = ExternalHistoryParser.parseAndMatch(payloadJson, "lb_export.json", library)
        assertEquals(1, objPreview.matchedRecords.size)
        assertEquals("ms:1", objPreview.matchedRecords.first().trackId)
        assertEquals(1_700_001_000_000L, objPreview.matchedRecords.first().playedAtMs)
    }

    @Test
    fun lastFmCsv_handlesQuotedCommasAndUnixTimestamps() {
        val csv = """
            track,artist,album,uts
            "Title, Part 1","The Creator","Test Album",1700000000
            "Dreams","Fleetwood Mac","Rumours",1700000300
        """.trimIndent()

        val preview = ExternalHistoryParser.parseAndMatch(csv, "scrobbles.csv", library)
        assertEquals("Last.fm CSV", preview.detectedFormatLabel)
        assertEquals(HistoryWriter.ImportOrigin.LAST_FM, preview.origin)
        assertEquals(2, preview.totalParsedRows)
        assertEquals(2, preview.matchedRecords.size)
        assertEquals("ms:3", preview.matchedRecords[0].trackId)
        assertEquals(1_700_000_000_000L, preview.matchedRecords[0].playedAtMs)
        assertEquals("ms:4", preview.matchedRecords[1].trackId)
    }

    @Test
    fun lastFmJson_parsesRecentTracksObjects() {
        val raw = """
            {
              "recenttracks": [
                {
                  "name": "Dreams",
                  "artist": { "#text": "Fleetwood Mac" },
                  "album": { "#text": "Rumours" },
                  "date": { "uts": "1700002000" }
                }
              ]
            }
        """.trimIndent()

        val preview = ExternalHistoryParser.parseAndMatch(raw, "lastfm.json", library)
        assertEquals("Last.fm Export", preview.detectedFormatLabel)
        assertEquals(1, preview.matchedRecords.size)
        assertEquals("ms:4", preview.matchedRecords.first().trackId)
        assertEquals(1_700_002_000_000L, preview.matchedRecords.first().playedAtMs)
    }

    @Test
    fun youtubeMusicTakeout_stripsWatchedPrefixAndTopicSuffix() {
        val raw = """
            [
              {
                "header": "YouTube Music",
                "title": "Watched Midnight City",
                "titleUrl": "https://music.youtube.com/watch?v=abc123",
                "subtitles": [{ "name": "M83 - Topic" }],
                "time": "2025-05-01T14:22:00Z"
              },
              {
                "header": "YouTube",
                "title": "Watched a video that has been removed",
                "titleUrl": "https://www.youtube.com/watch?v=removed",
                "time": "2025-05-01T14:30:00Z"
              }
            ]
        """.trimIndent()

        val preview = ExternalHistoryParser.parseAndMatch(raw, "watch-history.json", library)
        assertEquals("YouTube Music Takeout", preview.detectedFormatLabel)
        assertEquals(HistoryWriter.ImportOrigin.YOUTUBE, preview.origin)
        assertEquals(1, preview.totalParsedRows)
        assertEquals(1, preview.matchedRecords.size)
        assertEquals("ms:1", preview.matchedRecords.first().trackId)
    }

    @Test
    fun emptyOrMalformedInputs_failGracefully() {
        val empty = ExternalHistoryParser.parseAndMatch("   ", "empty.json", library)
        assertEquals(0, empty.totalParsedRows)
        assertTrue(empty.matchedRecords.isEmpty())

        val badJson = ExternalHistoryParser.parseAndMatch("{not valid json", "bad.json", library)
        assertEquals(0, badJson.totalParsedRows)
        assertTrue(badJson.matchedRecords.isEmpty())

        val badCsv = ExternalHistoryParser.parseAndMatch("colA,colB\n1,2", "bad.csv", library)
        assertEquals(0, badCsv.totalParsedRows)
        assertTrue(badCsv.matchedRecords.isEmpty())
    }
}
