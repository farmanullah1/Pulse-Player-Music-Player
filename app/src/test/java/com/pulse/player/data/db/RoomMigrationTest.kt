package com.pulse.player.data.db

import androidx.sqlite.db.SupportSQLiteDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.Proxy

class RoomMigrationTest {

    @Test
    fun testMigration1To2SqlStatements() {
        val executedSql = mutableListOf<String>()

        val dbProxy = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
            object : InvocationHandler {
                override fun invoke(proxy: Any?, method: Method?, args: Array<out Any>?): Any? {
                    if (method?.name == "execSQL" && args != null && args.isNotEmpty()) {
                        executedSql.add(args[0] as String)
                    }
                    return null
                }
            }
        ) as SupportSQLiteDatabase

        PulseDb.MIGRATION_1_2.migrate(dbProxy)

        assertEquals(6, executedSql.size)

        // 1. tracks.dataPath
        assertTrue(executedSql[0].contains("ALTER TABLE tracks ADD COLUMN dataPath TEXT"))

        // 2. tracks.scanGen
        assertTrue(executedSql[1].contains("ALTER TABLE tracks ADD COLUMN scanGen INTEGER NOT NULL DEFAULT 0"))

        // 3. playlists.sortKey
        assertTrue(executedSql[2].contains("ALTER TABLE playlists ADD COLUMN sortKey TEXT"))

        // 4. playlists.sortOrder
        assertTrue(executedSql[3].contains("ALTER TABLE playlists ADD COLUMN sortOrder INTEGER"))

        // 5. Deduplicate play_events
        assertTrue(executedSql[4].contains("DELETE FROM play_events WHERE id NOT IN"))
        assertTrue(executedSql[4].contains("GROUP BY trackId, playedAtMs"))

        // 6. Unique index on play_events
        assertTrue(
            executedSql[5].contains("CREATE UNIQUE INDEX IF NOT EXISTS index_play_events_trackId_playedAtMs")
        )
        assertTrue(
            executedSql[5].contains("ON play_events(trackId, playedAtMs)")
        )
    }

    @Test
    fun testMigration4To5IndexCreation() {
        val executedSql = mutableListOf<String>()

        val dbProxy = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
            object : InvocationHandler {
                override fun invoke(proxy: Any?, method: Method?, args: Array<out Any>?): Any? {
                    if (method?.name == "execSQL" && args != null && args.isNotEmpty()) {
                        executedSql.add(args[0] as String)
                    }
                    return null
                }
            }
        ) as SupportSQLiteDatabase

        PulseDb.MIGRATION_4_5.migrate(dbProxy)

        assertEquals(1, executedSql.size)
        assertTrue(
            executedSql[0].contains("CREATE INDEX IF NOT EXISTS index_tracks_sourceType_available_sizeBytes_normTitle")
        )
        assertTrue(
            executedSql[0].contains("ON tracks(sourceType, available, sizeBytes, normTitle)")
        )
        assertTrue(executedSql.none { it.contains("DROP", ignoreCase = true) })
    }

    @Test
    fun testMigration5To6FtsCreation() {
        val executedSql = mutableListOf<String>()

        val dbProxy = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
            object : InvocationHandler {
                override fun invoke(proxy: Any?, method: Method?, args: Array<out Any>?): Any? {
                    if (method?.name == "execSQL" && args != null && args.isNotEmpty()) {
                        executedSql.add(args[0] as String)
                    }
                    return null
                }
            }
        ) as SupportSQLiteDatabase

        PulseDb.MIGRATION_5_6.migrate(dbProxy)

        assertEquals(6, executedSql.size)
        assertTrue(executedSql[0].contains("CREATE VIRTUAL TABLE IF NOT EXISTS `tracks_fts` USING FTS4"))
        assertTrue(executedSql.drop(1).take(4).all { it.contains("CREATE TRIGGER IF NOT EXISTS") })
        assertTrue(executedSql[5].contains("INSERT INTO `tracks_fts`(`tracks_fts`) VALUES('rebuild')"))
    }

    @Test
    fun testMigration6To7RecycleBinCreation() {
        val executedSql = mutableListOf<String>()

        val dbProxy = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
            object : InvocationHandler {
                override fun invoke(proxy: Any?, method: Method?, args: Array<out Any>?): Any? {
                    if (method?.name == "execSQL" && args != null && args.isNotEmpty()) {
                        executedSql.add(args[0] as String)
                    }
                    return null
                }
            }
        ) as SupportSQLiteDatabase

        PulseDb.MIGRATION_6_7.migrate(dbProxy)

        assertEquals(1, executedSql.size)
        assertTrue(executedSql[0].contains("CREATE TABLE IF NOT EXISTS `recycle_bin`"))
        assertTrue(executedSql[0].contains("`trackId` TEXT NOT NULL"))
        assertTrue(executedSql[0].contains("`trashedAtMs` INTEGER NOT NULL"))
        assertTrue(executedSql[0].contains("PRIMARY KEY(`trackId`)"))
    }

    @Test
    fun testMigration7To8DropsUnusedTables() {
        val executedSql = mutableListOf<String>()

        val dbProxy = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
            object : InvocationHandler {
                override fun invoke(proxy: Any?, method: Method?, args: Array<out Any>?): Any? {
                    if (method?.name == "execSQL" && args != null && args.isNotEmpty()) {
                        executedSql.add(args[0] as String)
                    }
                    return null
                }
            }
        ) as SupportSQLiteDatabase

        PulseDb.MIGRATION_7_8.migrate(dbProxy)

        assertEquals(5, executedSql.size)
        val dropped = listOf("sources", "cache_entries", "chapters", "artist_images", "track_moods")
        dropped.forEach { table ->
            assertTrue(
                "Expected DROP TABLE IF EXISTS `$table`",
                executedSql.any { it.contains("DROP TABLE IF EXISTS `$table`") }
            )
        }
    }

    @Test
    fun testAllMigrationsChainCovers1Through8() {
        val migrations = PulseDb.ALL_MIGRATIONS
        assertEquals(7, migrations.size)
        for (i in migrations.indices) {
            assertEquals(i + 1, migrations[i].startVersion)
            assertEquals(i + 2, migrations[i].endVersion)
        }
    }
}

