package com.pulse.player.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAtMs")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists ORDER BY createdAtMs")
    suspend fun allPlaylistsOnce(): List<PlaylistEntity>

    @Query("SELECT * FROM playlists WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<PlaylistEntity?>

    @Query(
        "SELECT COUNT(*) FROM playlist_tracks p " +
        "JOIN tracks t ON t.id = p.trackId " +
        "WHERE p.playlistId = :id AND t.available = 1 AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = t.id)"
    )
    fun observeCount(id: Long): Flow<Int>

    @Query(
        "SELECT (SELECT COUNT(*) FROM playlist_tracks WHERE playlistId = :id) + " +
        "(SELECT COUNT(*) FROM tracks) + (SELECT COUNT(*) FROM favorites) + (SELECT COUNT(*) FROM recycle_bin)"
    )
    fun observePlaylistTracksTick(id: Long): Flow<Int>

    @Query(
        "SELECT ${TrackDao.SUMMARY_COLS}, (f.trackId IS NOT NULL) AS isFavorite FROM playlist_tracks p " +
        "JOIN tracks t ON t.id = p.trackId " +
        "LEFT JOIN favorites f ON f.trackId = t.id " +
        "WHERE p.playlistId = :id AND t.available = 1 AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = t.id) " +
        "ORDER BY p.position ASC, t.id ASC LIMIT :limit OFFSET :offset"
    )
    suspend fun playlistTracksPage(id: Long, limit: Int, offset: Int): List<TrackSummaryWithFav>

    @Transaction
    suspend fun loadPlaylistTracks(id: Long): List<TrackSummaryWithFav> =
        loadDaoPages { limit, offset -> playlistTracksPage(id, limit, offset) }

    fun observeTracks(id: Long): Flow<List<TrackSummaryWithFav>> =
        observePlaylistTracksTick(id)
            .conflate()
            .map { loadPlaylistTracks(id) }
            .flowOn(Dispatchers.IO)

    @Insert
    suspend fun create(p: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :id")
    suspend fun clearTracks(id: Long)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlistId = :id")
    suspend fun nextPos(id: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTrack(x: PlaylistTrackEntity)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :id AND trackId = :trackId")
    suspend fun removeTrack(id: Long, trackId: String)

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :id ORDER BY position")
    suspend fun tracksForPlaylist(id: Long): List<PlaylistTrackEntity>

    @Query("DELETE FROM playlists")
    suspend fun clearAllPlaylists()

    @Query("DELETE FROM playlist_tracks")
    suspend fun clearAllPlaylistTracks()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylists(items: List<PlaylistEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTracks(items: List<PlaylistTrackEntity>)

    @Query("SELECT * FROM playlists WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun byName(name: String): PlaylistEntity?

    @Query("UPDATE playlists SET sortKey = :key, sortOrder = :order WHERE id = :id")
    suspend fun setSort(id: Long, key: String?, order: Int?)

    @Query("SELECT trackId FROM playlist_tracks WHERE playlistId = :id ORDER BY position")
    suspend fun trackIds(id: Long): List<String>

    @Query("DELETE FROM playlist_tracks WHERE trackId IN (SELECT id FROM tracks WHERE available = 0)")
    suspend fun purgeMissingFromPlaylists(): Int

    @Query("DELETE FROM playlist_tracks WHERE trackId IN (:ids)")
    suspend fun removeTracksByIdsRaw(ids: List<String>)

    @Transaction
    suspend fun removeTracksByIds(ids: List<String>) {
        if (ids.isEmpty()) return
        ids.chunked(400).forEach { removeTracksByIdsRaw(it) }
    }

    @Transaction
    suspend fun reorderTracks(playlistId: Long, orderedTrackIds: List<String>) {
        val existing = tracksForPlaylist(playlistId).associateBy { it.trackId }
        clearTracks(playlistId)
        val now = System.currentTimeMillis()
        val updated = orderedTrackIds.distinct().mapIndexed { index, trackId ->
            PlaylistTrackEntity(
                playlistId = playlistId,
                trackId = trackId,
                position = index,
                addedAtMs = existing[trackId]?.addedAtMs ?: now
            )
        }
        if (updated.isNotEmpty()) insertPlaylistTracks(updated)
    }

    @Transaction
    suspend fun delete(id: Long) {
        clearTracks(id)
        deletePlaylist(id)
    }
}

@Dao
interface StatsDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(e: PlayEventEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(events: List<PlayEventEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEvents(items: List<PlayEventEntity>): List<Long>

    @Query("SELECT * FROM play_events ORDER BY playedAtMs DESC LIMIT :limit")
    suspend fun getRecentEvents(limit: Int): List<PlayEventEntity>

    @Query(
        "SELECT e.trackId AS trackId, " +
        "COALESCE(SUM(CASE WHEN e.counted = 1 THEN 1 ELSE 0 END), 0) AS playCount, " +
        "COALESCE(MAX(e.playedAtMs), 0) AS lastPlayedMs, " +
        "COALESCE(SUM(e.listenedMs), 0) AS totalListenedMs " +
        "FROM play_events e " +
        "JOIN tracks t ON t.id = e.trackId " +
        "WHERE t.available = 1 " +
        "AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = t.id) " +
        "GROUP BY e.trackId " +
        "ORDER BY lastPlayedMs DESC " +
        "LIMIT :limit"
    )
    suspend fun trackPlayAggregates(limit: Int = 500): List<TrackPlayAggregate>

    @Query(
        "SELECT e.trackId AS trackId, " +
        "COALESCE(SUM(CASE WHEN e.counted = 1 THEN 1 ELSE 0 END), 0) AS playCount, " +
        "COALESCE(MAX(e.playedAtMs), 0) AS lastPlayedMs, " +
        "COALESCE(SUM(e.listenedMs), 0) AS totalListenedMs " +
        "FROM play_events e " +
        "JOIN tracks t ON t.id = e.trackId " +
        "WHERE t.available = 1 " +
        "AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = t.id) " +
        "GROUP BY e.trackId " +
        "ORDER BY playCount DESC, lastPlayedMs DESC " +
        "LIMIT :limit"
    )
    suspend fun trackPlayAggregatesByPlays(limit: Int = 500): List<TrackPlayAggregate>

    @Query("SELECT * FROM play_events WHERE monthKey = :monthKey ORDER BY playedAtMs DESC")
    suspend fun eventsForMonth(monthKey: String): List<PlayEventEntity>

    @Query("SELECT COALESCE(SUM(listenedMs), 0) FROM play_events WHERE monthKey = :monthKey AND counted = 1")
    suspend fun totalMsForMonth(monthKey: String): Long

    @Query("SELECT COUNT(*) FROM play_events WHERE monthKey = :monthKey AND wasSkipped = 1")
    suspend fun skippedCountForMonth(monthKey: String): Int

    @Query(
        "SELECT trackId, COUNT(*) AS plays, SUM(listenedMs) AS ms FROM play_events " +
        "WHERE monthKey = :monthKey AND counted = 1 " +
        "GROUP BY trackId ORDER BY plays DESC LIMIT :limit"
    )
    suspend fun topTracksForMonth(monthKey: String, limit: Int): List<TrackStat>

    @Query(
        "SELECT t.artist AS artist, COUNT(*) AS plays, SUM(e.listenedMs) AS ms " +
        "FROM play_events e JOIN tracks t ON t.id = e.trackId " +
        "WHERE e.monthKey = :monthKey AND e.counted = 1 " +
        "GROUP BY t.artist ORDER BY ms DESC LIMIT :limit"
    )
    suspend fun topArtistsForMonth(monthKey: String, limit: Int): List<ArtistStat>

    @Query("DELETE FROM play_events")
    suspend fun clearAllEvents()

    @Query("DELETE FROM play_events")
    suspend fun clearEvents()

    @Query("SELECT COALESCE(SUM(listenedMs), 0) FROM play_events WHERE playedAtMs BETWEEN :from AND :to")
    suspend fun totalMs(from: Long, to: Long): Long

    @Query(
        "SELECT trackId, COUNT(*) AS plays, SUM(listenedMs) AS ms FROM play_events " +
        "WHERE playedAtMs BETWEEN :from AND :to " +
        "GROUP BY trackId ORDER BY plays DESC LIMIT :limit"
    )
    suspend fun topTracks(from: Long, to: Long, limit: Int): List<TrackStat>

    @Query(
        "SELECT t.artist AS artist, COUNT(*) AS plays, SUM(e.listenedMs) AS ms " +
        "FROM play_events e JOIN tracks t ON t.id = e.trackId " +
        "WHERE e.playedAtMs BETWEEN :from AND :to " +
        "GROUP BY t.artist ORDER BY ms DESC LIMIT :limit"
    )
    suspend fun topArtists(from: Long, to: Long, limit: Int): List<ArtistStat>

    @Query(
        "SELECT trackId FROM play_events " +
        "WHERE NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = play_events.trackId) " +
        "AND EXISTS (SELECT 1 FROM tracks t WHERE t.id = play_events.trackId AND t.available = 1) " +
        "GROUP BY trackId ORDER BY MAX(playedAtMs) DESC LIMIT :limit"
    )
    fun observeRecentIds(limit: Int): Flow<List<String>>

    @Query(
        "SELECT trackId FROM play_events " +
        "WHERE NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = play_events.trackId) " +
        "AND EXISTS (SELECT 1 FROM tracks t WHERE t.id = play_events.trackId AND t.available = 1) " +
        "GROUP BY trackId ORDER BY COUNT(*) DESC LIMIT :limit"
    )
    fun observeTopIds(limit: Int): Flow<List<String>>

    @Query(
        "SELECT COALESCE(SUM(listenedMs), 0) FROM play_events " +
        "WHERE playedAtMs BETWEEN :from AND :to AND (" +
        "CAST(strftime('%H', playedAtMs / 1000, 'unixepoch', 'localtime') AS INTEGER) >= 22 OR " +
        "CAST(strftime('%H', playedAtMs / 1000, 'unixepoch', 'localtime') AS INTEGER) < 5)"
    )
    suspend fun nightMs(from: Long, to: Long): Long

    @Query(
        "SELECT e.trackId AS trackId, t.dataPath AS dataPath, e.playedAtMs AS playedAtMs, " +
        "e.listenedMs AS listenedMs, e.completed AS completed " +
        "FROM play_events e JOIN tracks t ON t.id = e.trackId ORDER BY e.playedAtMs"
    )
    suspend fun playbackRows(): List<PlaybackRow>

    @Query("SELECT DISTINCT date(playedAtMs / 1000, 'unixepoch', 'localtime') AS d FROM play_events ORDER BY d DESC LIMIT 400")
    suspend fun playDays(): List<String>

    @Query("SELECT DISTINCT date(playedAtMs / 1000, 'unixepoch', 'localtime') AS d FROM play_events WHERE counted = 1 ORDER BY d DESC")
    suspend fun allPlayDays(): List<String>

    @Query("SELECT * FROM play_events WHERE playedAtMs BETWEEN :from AND :to AND counted = 1 ORDER BY playedAtMs ASC")
    suspend fun eventsBetween(from: Long, to: Long): List<PlayEventEntity>

    @Query(
        "SELECT * FROM play_events WHERE " +
        "(:originFilter IS NULL OR " +
        "(:originFilter = 'IMPORTED' AND origin LIKE 'IMPORT_%') OR " +
        "origin = :originFilter) " +
        "ORDER BY playedAtMs DESC LIMIT :limit"
    )
    fun observeRecentEvents(originFilter: String?, limit: Int = 300): Flow<List<PlayEventEntity>>

    @Query("SELECT COUNT(*) FROM play_events")
    fun observeTotalCount(): Flow<Int>

    @Query("DELETE FROM play_events WHERE id = :eventId")
    suspend fun deleteEventById(eventId: Long)

    @Query("DELETE FROM play_events WHERE origin LIKE 'IMPORT_%'")
    suspend fun deleteAllImportedEvents()

    @Query("DELETE FROM play_events WHERE origin = :origin")
    suspend fun deleteEventsByOrigin(origin: String)
}
