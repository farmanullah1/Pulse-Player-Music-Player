package com.pulse.player.library

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pulse.player.data.db.PlayEventEntity
import com.pulse.player.data.db.PulseDb
import com.pulse.player.data.db.RecycleBinEntity
import com.pulse.player.data.db.SmartPlaylistEntity
import com.pulse.player.data.db.TrackEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SmartPlaylistSqlAggregateTest {

    private lateinit var db: PulseDb

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, PulseDb::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun trackPlayAggregates_aggregates10kEventsInSqlUnderCap() = runBlocking {
        val tracks = (1..600).map { idx ->
            TrackEntity(
                id = "ms:$idx",
                uri = "content://media/$idx",
                displayName = "track_$idx.flac",
                title = "Track $idx",
                artist = "Artist",
                album = "Album",
                durationMs = 180_000L,
                available = idx != 600
            )
        }
        db.tracks().upsertAll(tracks)
        db.recycleBin().insert(RecycleBinEntity(trackId = "ms:599", trashedAtMs = 100L))

        val events = ArrayList<PlayEventEntity>(10_000)
        var ts = 1_000_000L
        for (i in 0 until 10_000) {
            val trackIdx = (i % 600) + 1
            events += PlayEventEntity(
                trackId = "ms:$trackIdx",
                playedAtMs = ts++,
                listenedMs = 60_000L,
                completed = i % 3 != 0,
                counted = i % 3 != 0
            )
        }
        events.chunked(500).forEach { chunk -> db.stats().insertAll(chunk) }

        val recentAgg = db.stats().trackPlayAggregates(limit = 500)
        assertEquals(500, recentAgg.size)
        assertTrue(recentAgg.none { it.trackId == "ms:599" || it.trackId == "ms:600" })

        val byPlays = db.stats().trackPlayAggregatesByPlays(limit = 500)
        assertEquals(500, byPlays.size)
        assertTrue(byPlays.first().playCount >= byPlays.last().playCount)

        val smart = SmartPlaylistEntity(
            name = "Top Played",
            rulesJson = SmartPlaylistEngine.rulesToJson(
                SmartPlaylistEngine.SmartRules(
                    SmartPlaylistEngine.Match.ALL,
                    listOf(
                        SmartPlaylistEngine.Condition(
                            SmartPlaylistEngine.SmartField.PLAY_COUNT,
                            SmartPlaylistEngine.Operator.GREATER_THAN,
                            "5"
                        )
                    )
                )
            ),
            createdAtMs = 1L,
            sortKey = "playCount",
            sortOrder = -1,
            limitCount = 25
        )
        val evaluated = SmartPlaylistEngine(db).evaluate(smart)
        assertEquals(25, evaluated.size)
    }
}
