package com.pulse.player.library

import com.pulse.player.data.db.FtsQueryBuilder
import com.pulse.player.data.db.SmartPlaylistEntity
import com.pulse.player.data.db.TrackEntity
import com.pulse.player.data.db.TrackPlayAggregate
import com.pulse.player.library.SmartPlaylistEngine.Condition
import com.pulse.player.library.SmartPlaylistEngine.Match
import com.pulse.player.library.SmartPlaylistEngine.Operator
import com.pulse.player.library.SmartPlaylistEngine.SmartField
import com.pulse.player.library.SmartPlaylistEngine.SmartRules
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartPlaylistAndFtsTest {

    private fun sampleTrack(
        id: String,
        title: String,
        artist: String = "Artist",
        genre: String = "Rock",
        codec: String = "MP3",
        year: Int = 2020,
        durationMs: Long = 210_000L
    ) = TrackEntity(
        id = id,
        uri = "content://media/$id",
        displayName = "$title.${codec.lowercase()}",
        title = title,
        artist = artist,
        album = "Album",
        durationMs = durationMs,
        sizeBytes = 5_000_000L,
        folderPath = "/Music/$artist",
        dateAddedMs = 1_000_000L,
        year = year,
        genre = genre,
        codec = codec,
        normTitle = title.lowercase(),
        normArtist = artist.lowercase(),
        normAlbum = "album"
    )

    @Test
    fun `FtsQueryBuilder tokenizes punctuation and builds prefix query`() {
        assertEquals("", FtsQueryBuilder.buildPrefixQuery("   "))
        assertEquals("pink* floyd*", FtsQueryBuilder.buildPrefixQuery("pink floyd"))
        assertEquals("AC* DC* Live*", FtsQueryBuilder.buildPrefixQuery("AC/DC (Live)!"))
    }

    @Test
    fun `rulesToJson and rulesFromJson preserve match mode and BETWEEN bounds`() {
        val rules = SmartRules(
            match = Match.ANY,
            conditions = listOf(
                Condition(SmartField.CODEC, Operator.CONTAINS, "flac"),
                Condition(SmartField.YEAR, Operator.BETWEEN, "1990", "1999")
            )
        )
        val json = SmartPlaylistEngine.rulesToJson(rules)
        val parsed = SmartPlaylistEngine.rulesFromJson(json)
        assertNotNull(parsed)
        assertEquals(Match.ANY, parsed!!.match)
        assertEquals(2, parsed.conditions.size)
        assertEquals("1990", parsed.conditions[1].value)
        assertEquals("1999", parsed.conditions[1].value2)
    }

    @Test
    fun `evaluateInMemory filters by ALL vs ANY with CODEC, RATING, and PLAY_COUNT`() {
        val library = listOf(
            sampleTrack("1", "Aurora", genre = "Ambient", codec = "FLAC", year = 2022),
            sampleTrack("2", "Subway", genre = "Rock", codec = "MP3", year = 1995),
            sampleTrack("3", "Dawn", genre = "Jazz", codec = "WAV", year = 2024)
        )
        val ratings = mapOf("1" to 5, "2" to 4, "3" to 2)
        val playCounts = mapOf("1" to 8, "2" to 1, "3" to 12)

        val allMatch = SmartPlaylistEngine.evaluateInMemory(
            rules = SmartRules(
                Match.ALL,
                listOf(
                    Condition(SmartField.CODEC, Operator.EQUALS, "flac"),
                    Condition(SmartField.RATING, Operator.GREATER_THAN, "4")
                )
            ),
            tracks = library,
            favoriteIds = setOf("1"),
            playCountMap = playCounts,
            ratingMap = ratings
        )
        assertEquals(listOf("1"), allMatch.map { it.id })

        val anyLosslessOrHighPlay = SmartPlaylistEngine.evaluateInMemory(
            rules = SmartRules(
                Match.ANY,
                listOf(
                    Condition(SmartField.CODEC, Operator.CONTAINS, "wav"),
                    Condition(SmartField.YEAR, Operator.BETWEEN, "1990", "1999")
                )
            ),
            tracks = library,
            playCountMap = playCounts,
            sortKey = "playCount",
            sortOrder = -1,
            limitCount = 1
        )
        assertEquals(listOf("3"), anyLosslessOrHighPlay.map { it.id })
    }

    @Test
    fun `evaluate queries bounded SQL aggregates only when play stats are needed`() = runBlocking {
        var aggregateCalls = 0
        var lastByPlays: Boolean? = null
        var lastLimit: Int? = null
        var ratingCalls = 0

        val tracks = listOf(
            sampleTrack("1", "Aurora", codec = "FLAC"),
            sampleTrack("2", "Pulse", codec = "MP3"),
            sampleTrack("3", "Drift", codec = "FLAC")
        )
        val fakeDataSource = object : SmartPlaylistEngine.DataSource {
            override suspend fun availableTracks(): List<TrackEntity> = tracks
            override suspend fun favoriteIds(): Set<String> = setOf("1")
            override suspend fun trackPlayAggregates(byPlays: Boolean, limit: Int): List<TrackPlayAggregate> {
                aggregateCalls += 1
                lastByPlays = byPlays
                lastLimit = limit
                return listOf(
                    TrackPlayAggregate("1", playCount = 12, lastPlayedMs = 9_000L, totalListenedMs = 1_200_000L),
                    TrackPlayAggregate("2", playCount = 2, lastPlayedMs = 5_000L, totalListenedMs = 200_000L),
                    TrackPlayAggregate("3", playCount = 20, lastPlayedMs = 8_000L, totalListenedMs = 2_000_000L)
                )
            }
            override suspend fun ratings(): Map<String, Int> {
                ratingCalls += 1
                return mapOf("1" to 5)
            }
        }
        val engine = SmartPlaylistEngine(fakeDataSource)

        // 1. Metadata-only rule skips both play-stat aggregates and rating table scan
        val flacEntity = SmartPlaylistEntity(
            name = "FLAC",
            rulesJson = SmartPlaylistEngine.rulesToJson(
                SmartRules(Match.ALL, listOf(Condition(SmartField.CODEC, Operator.EQUALS, "flac")))
            ),
            createdAtMs = 1L
        )
        val flacResult = engine.evaluate(flacEntity, minDurationMs = 0L)
        assertEquals(listOf("1", "3"), flacResult.map { it.id })
        assertEquals(0, aggregateCalls)
        assertEquals(0, ratingCalls)

        // 2. Play-count rule + playCount sort requests byPlays aggregate capped at 500
        val playEntity = SmartPlaylistEntity(
            name = "Heavy Rotation",
            rulesJson = SmartPlaylistEngine.rulesToJson(
                SmartRules(Match.ALL, listOf(Condition(SmartField.PLAY_COUNT, Operator.GREATER_THAN, "5")))
            ),
            createdAtMs = 2L,
            sortKey = "playCount",
            sortOrder = -1
        )
        val playResult = engine.evaluate(playEntity, minDurationMs = 0L)
        assertEquals(listOf("3", "1"), playResult.map { it.id })
        assertEquals(1, aggregateCalls)
        assertEquals(true, lastByPlays)
        assertEquals(SmartPlaylistEngine.MAX_PLAY_AGGREGATES, lastLimit)
        assertEquals(0, ratingCalls)

        // 3. Last-played sort uses recency-ordered SQL aggregate query
        val recentEntity = SmartPlaylistEntity(
            name = "Recent Lossless",
            rulesJson = SmartPlaylistEngine.rulesToJson(
                SmartRules(Match.ALL, listOf(Condition(SmartField.LAST_PLAYED_MS, Operator.GREATER_THAN, "6000")))
            ),
            createdAtMs = 3L,
            sortKey = "lastPlayed",
            sortOrder = -1
        )
        val recentResult = engine.evaluate(recentEntity, minDurationMs = 0L)
        assertEquals(listOf("1", "3"), recentResult.map { it.id })
        assertEquals(false, lastByPlays)
    }

    @Test
    fun `evaluate filters 1000 tracks with 500 aggregates quickly`() = runBlocking {
        val tracks = (1..1000).map { idx ->
            sampleTrack(
                id = "ms:$idx",
                title = "Track $idx",
                codec = if (idx % 2 == 0) "FLAC" else "MP3"
            )
        }
        val aggregates = (1..500).map { idx ->
            TrackPlayAggregate(
                trackId = "ms:${idx * 2}",
                playCount = idx % 25,
                lastPlayedMs = 1_000_000L + idx,
                totalListenedMs = idx * 60_000L
            )
        }
        val engine = SmartPlaylistEngine(object : SmartPlaylistEngine.DataSource {
            override suspend fun availableTracks(): List<TrackEntity> = tracks
            override suspend fun favoriteIds(): Set<String> = emptySet()
            override suspend fun trackPlayAggregates(byPlays: Boolean, limit: Int): List<TrackPlayAggregate> =
                aggregates.take(limit)
            override suspend fun ratings(): Map<String, Int> = emptyMap()
        })
        val playlist = SmartPlaylistEntity(
            name = "Played FLAC",
            rulesJson = SmartPlaylistEngine.rulesToJson(
                SmartRules(
                    Match.ALL,
                    listOf(
                        Condition(SmartField.CODEC, Operator.EQUALS, "flac"),
                        Condition(SmartField.PLAY_COUNT, Operator.GREATER_THAN, "10")
                    )
                )
            ),
            createdAtMs = 1L,
            sortKey = "playCount",
            sortOrder = -1,
            limitCount = 50
        )

        val startNs = System.nanoTime()
        val result = engine.evaluate(playlist, minDurationMs = 0L)
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L

        assertEquals(50, result.size)
        assertFalse(result.isEmpty())
        assertTrue("Expected evaluation in < 500ms, was ${elapsedMs}ms", elapsedMs < 500L)
    }
}
