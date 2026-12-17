package com.pulse.player.data.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PulseDbMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        PulseDb::class.java
    )

    @Test
    fun migrate5To8_preservesDataAndDropsUnusedTables() {
        helper.createDatabase(TEST_DB, 5).apply {
            execSQL(
                "INSERT INTO tracks (id, uri, displayName, title, artist, album) " +
                    "VALUES ('ms:10', 'content://media/10', 'song.mp3', 'Pulse', 'Artist', 'Album')"
            )
            execSQL("INSERT INTO favorites (trackId, addedAtMs) VALUES ('ms:10', 123456)")
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            TEST_DB,
            8,
            true,
            PulseDb.MIGRATION_5_6,
            PulseDb.MIGRATION_6_7,
            PulseDb.MIGRATION_7_8
        )

        migrated.query("SELECT title FROM tracks WHERE id = 'ms:10'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Pulse", cursor.getString(0))
        }
        migrated.query("SELECT addedAtMs FROM favorites WHERE trackId = 'ms:10'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(123456L, cursor.getLong(0))
        }
        assertDroppedTablesAbsent(migrated)
        migrated.close()
    }

    @Test
    fun migrate7To8_dropsUnusedTablesOnly() {
        helper.createDatabase(TEST_DB_7_8, 7).apply {
            execSQL(
                "INSERT INTO tracks (id, uri, displayName, title, artist, album) " +
                    "VALUES ('ms:42', 'content://media/42', 'track.flac', 'Aurora', 'Echo', 'Horizon')"
            )
            execSQL("INSERT INTO sources (id, type, name, baseUrl) VALUES ('src1', 'SUBSONIC', 'Home', 'https://example.local')")
            execSQL("INSERT INTO recycle_bin (trackId, trashedAtMs) VALUES ('ms:42', 999)")
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            TEST_DB_7_8,
            8,
            true,
            PulseDb.MIGRATION_7_8
        )

        assertDroppedTablesAbsent(migrated)
        migrated.query("SELECT trashedAtMs FROM recycle_bin WHERE trackId = 'ms:42'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(999L, cursor.getLong(0))
        }
        migrated.close()
    }

    @Test
    fun migrate1To8_fullChainRunsCleanly() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(TEST_DB_V1)

        val callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tracks` (" +
                        "`id` TEXT NOT NULL, `uri` TEXT NOT NULL, `displayName` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, `artist` TEXT NOT NULL, `album` TEXT NOT NULL, " +
                        "`albumArtist` TEXT, `durationMs` INTEGER NOT NULL DEFAULT 0, " +
                        "`sizeBytes` INTEGER NOT NULL DEFAULT 0, `mimeType` TEXT, " +
                        "`folderPath` TEXT NOT NULL DEFAULT '', `dateAddedMs` INTEGER NOT NULL DEFAULT 0, " +
                        "`dateModifiedMs` INTEGER NOT NULL DEFAULT 0, `trackNumber` INTEGER NOT NULL DEFAULT 0, " +
                        "`year` INTEGER NOT NULL DEFAULT 0, `normTitle` TEXT NOT NULL DEFAULT '', " +
                        "`normArtist` TEXT NOT NULL DEFAULT '', `normAlbum` TEXT NOT NULL DEFAULT '', " +
                        "`available` INTEGER NOT NULL DEFAULT 1, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `favorites` (`trackId` TEXT NOT NULL, `addedAtMs` INTEGER NOT NULL, PRIMARY KEY(`trackId`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `playlists` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `createdAtMs` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `playlist_tracks` (`playlistId` INTEGER NOT NULL, `trackId` TEXT NOT NULL, `position` INTEGER NOT NULL, `addedAtMs` INTEGER NOT NULL, PRIMARY KEY(`playlistId`, `trackId`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `play_events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `trackId` TEXT NOT NULL, `playedAtMs` INTEGER NOT NULL, `listenedMs` INTEGER NOT NULL, `completed` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "INSERT INTO tracks (id, uri, displayName, title, artist, album) " +
                        "VALUES ('ms:1', 'content://media/1', 'a.mp3', 'Dawn', 'Artist', 'Album')"
                )
                // Insert duplicate play_event to verify MIGRATION_1_2 deduplication
                db.execSQL("INSERT INTO play_events (trackId, playedAtMs, listenedMs, completed) VALUES ('ms:1', 5000, 1000, 1)")
                db.execSQL("INSERT INTO play_events (trackId, playedAtMs, listenedMs, completed) VALUES ('ms:1', 5000, 1000, 1)")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        val v1Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(TEST_DB_V1)
                .callback(callback)
                .build()
        )
        v1Helper.writableDatabase.close()

        val roomDb = Room.databaseBuilder(context, PulseDb::class.java, TEST_DB_V1)
            .addMigrations(*PulseDb.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

        val migratedDb = roomDb.openHelper.writableDatabase
        assertEquals(8, migratedDb.version)
        assertDroppedTablesAbsent(migratedDb)
        migratedDb.query("SELECT COUNT(*) FROM play_events WHERE trackId = 'ms:1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
        roomDb.close()
        context.deleteDatabase(TEST_DB_V1)
    }

    private fun assertDroppedTablesAbsent(db: SupportSQLiteDatabase) {
        val dropped = listOf("sources", "cache_entries", "chapters", "artist_images", "track_moods")
        dropped.forEach { table ->
            db.query("SELECT name FROM sqlite_master WHERE type='table' AND name=?", arrayOf(table)).use { cursor ->
                assertFalse("Table $table should be dropped in v8", cursor.moveToFirst())
            }
        }
    }

    private companion object {
        const val TEST_DB = "pulse-migration-5-8.db"
        const val TEST_DB_7_8 = "pulse-migration-7-8.db"
        const val TEST_DB_V1 = "pulse-migration-1-8.db"
    }
}
