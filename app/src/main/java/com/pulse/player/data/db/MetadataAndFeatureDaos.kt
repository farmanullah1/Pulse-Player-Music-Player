package com.pulse.player.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

@Dao
interface LyricsDao {
    @Query("SELECT * FROM lyrics WHERE trackId = :id")
    fun observe(id: String): Flow<LyricsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(l: LyricsEntity)

    @Query("DELETE FROM lyrics WHERE trackId = :id")
    suspend fun remove(id: String)
}

@Dao
interface TrackMetaDao {
    @Query("SELECT * FROM track_meta WHERE trackId = :id")
    fun observe(id: String): Flow<TrackMetaEntity?>

    @Upsert
    suspend fun upsert(m: TrackMetaEntity)

    @Query("DELETE FROM track_meta WHERE trackId = :id")
    suspend fun remove(id: String)

    @Query("SELECT * FROM track_meta")
    suspend fun allOnce(): List<TrackMetaEntity>

    @Query(
        "SELECT " +
        "(SELECT COUNT(*) FROM track_meta) || ':' || (SELECT COALESCE(SUM(rating), 0) FROM track_meta) || '#' || " +
        "(SELECT COUNT(*) FROM tracks) || ':' || (SELECT COALESCE(SUM(available), 0) FROM tracks) || '#' || " +
        "(SELECT COUNT(*) FROM favorites) || ':' || (SELECT COALESCE(MAX(addedAtMs), 0) FROM favorites)"
    )
    fun observeRatedTick(): Flow<String>

    @Query(
        "SELECT ${TrackDao.SUMMARY_COLS}, (f.trackId IS NOT NULL) AS isFavorite " +
        "FROM track_meta m JOIN tracks t ON t.id = m.trackId " +
        "LEFT JOIN favorites f ON f.trackId = t.id " +
        "WHERE m.rating >= :minRating AND t.available = 1 " +
        "ORDER BY m.rating DESC, t.id ASC LIMIT :limit OFFSET :offset"
    )
    suspend fun ratedTracksPage(minRating: Int, limit: Int, offset: Int): List<TrackSummaryWithFav>

    @Transaction
    suspend fun loadRatedTracks(minRating: Int = 1): List<TrackSummaryWithFav> =
        loadDaoPages { limit, offset -> ratedTracksPage(minRating, limit, offset) }

    /** All tracks with a rating of at least [minRating] (paginated to avoid CursorWindow overflow). */
    fun ratedTracks(minRating: Int = 1): Flow<List<TrackSummaryWithFav>> =
        observeRatedTick()
            .conflate()
            .map { loadRatedTracks(minRating) }
            .flowOn(Dispatchers.IO)
}

@Dao
interface TrackTagDao {
    @Query("SELECT tag FROM track_tags WHERE trackId = :id")
    fun tagsFor(id: String): Flow<List<String>>

    @Query("SELECT DISTINCT tag FROM track_tags ORDER BY tag COLLATE NOCASE")
    fun allTags(): Flow<List<String>>

    @Query("SELECT * FROM track_tags")
    suspend fun allOnce(): List<TrackTagEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun add(t: TrackTagEntity)

    @Query("DELETE FROM track_tags WHERE trackId = :id AND tag = :tag")
    suspend fun remove(id: String, tag: String)

    @Query("DELETE FROM track_tags WHERE trackId = :id")
    suspend fun removeAll(id: String)

    @Query(
        "SELECT " +
        "(SELECT COUNT(*) FROM track_tags WHERE tag = :tag) || ':' || (SELECT COUNT(*) FROM track_tags) || '#' || " +
        "(SELECT COUNT(*) FROM tracks) || ':' || (SELECT COALESCE(SUM(available), 0) FROM tracks) || '#' || " +
        "(SELECT COUNT(*) FROM favorites) || ':' || (SELECT COALESCE(MAX(addedAtMs), 0) FROM favorites)"
    )
    fun observeTagTracksTick(tag: String): Flow<String>

    @Query(
        "SELECT ${TrackDao.SUMMARY_COLS}, (f.trackId IS NOT NULL) AS isFavorite " +
        "FROM track_tags tt JOIN tracks t ON t.id = tt.trackId " +
        "LEFT JOIN favorites f ON f.trackId = t.id " +
        "WHERE tt.tag = :tag AND t.available = 1 " +
        "ORDER BY t.title COLLATE NOCASE ASC, t.id ASC LIMIT :limit OFFSET :offset"
    )
    suspend fun tracksForTagPage(tag: String, limit: Int, offset: Int): List<TrackSummaryWithFav>

    @Transaction
    suspend fun loadTracksForTag(tag: String): List<TrackSummaryWithFav> =
        loadDaoPages { limit, offset -> tracksForTagPage(tag, limit, offset) }

    fun tracksForTag(tag: String): Flow<List<TrackSummaryWithFav>> =
        observeTagTracksTick(tag)
            .conflate()
            .map { loadTracksForTag(tag) }
            .flowOn(Dispatchers.IO)
}

@Dao
interface SavedQueueDao {
    @Query("SELECT * FROM saved_queues ORDER BY createdAtMs DESC")
    fun allQueues(): Flow<List<SavedQueueEntity>>

    @Query("SELECT * FROM saved_queues WHERE id = :id")
    suspend fun queueById(id: Long): SavedQueueEntity?

    @Insert
    suspend fun insertQueue(q: SavedQueueEntity): Long

    @Query("UPDATE saved_queues SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM saved_queues WHERE id = :id")
    suspend fun deleteQueue(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<SavedQueueItemEntity>)

    @Query("DELETE FROM saved_queue_items WHERE queueId = :id")
    suspend fun clearItems(id: Long)

    @Query("SELECT trackId FROM saved_queue_items WHERE queueId = :id ORDER BY position")
    suspend fun trackIds(id: Long): List<String>

    @Transaction
    suspend fun save(name: String, trackIds: List<String>, currentIndex: Int, positionMs: Long): Long {
        val queueId = insertQueue(SavedQueueEntity(
            name = name,
            createdAtMs = System.currentTimeMillis(),
            currentIndex = currentIndex,
            positionMs = positionMs
        ))
        val items = trackIds.mapIndexed { i, id -> SavedQueueItemEntity(queueId, i, id) }
        insertItems(items)
        return queueId
    }

    @Transaction
    suspend fun delete(id: Long) {
        clearItems(id)
        deleteQueue(id)
    }
}

@Dao
interface SmartPlaylistDao {
    @Query("SELECT * FROM smart_playlists ORDER BY createdAtMs DESC")
    fun all(): Flow<List<SmartPlaylistEntity>>

    @Query("SELECT * FROM smart_playlists WHERE id = :id")
    suspend fun byId(id: Long): SmartPlaylistEntity?

    @Insert
    suspend fun insert(sp: SmartPlaylistEntity): Long

    @Query("UPDATE smart_playlists SET name = :name, rulesJson = :rulesJson, sortKey = :sortKey, sortOrder = :sortOrder, limitCount = :limitCount WHERE id = :id")
    suspend fun update(id: Long, name: String, rulesJson: String, sortKey: String?, sortOrder: Int?, limitCount: Int?)

    @Query("UPDATE smart_playlists SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM smart_playlists WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ArtistImageDao {
    @Query("SELECT * FROM artist_images WHERE artistNorm = :norm")
    suspend fun get(norm: String): ArtistImageEntity?

    @Upsert
    suspend fun upsert(img: ArtistImageEntity)

    @Query("DELETE FROM artist_images WHERE artistNorm = :norm")
    suspend fun remove(norm: String)

    @Query("DELETE FROM artist_images WHERE source = 'DEEZER'")
    suspend fun clearOnlineCache()
}

@Dao
interface SourceDao {
    @Query("SELECT * FROM sources ORDER BY name COLLATE NOCASE")
    fun all(): Flow<List<SourceEntity>>

    @Query("SELECT * FROM sources WHERE id = :id")
    suspend fun byId(id: String): SourceEntity?

    @Upsert
    suspend fun upsert(s: SourceEntity)

    @Query("DELETE FROM sources WHERE id = :id")
    suspend fun remove(id: String)

    @Query("UPDATE sources SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)
}

@Dao
interface WaveformDao {
    @Query("SELECT * FROM waveforms WHERE trackKey = :key")
    suspend fun get(key: String): WaveformEntity?

    @Upsert
    suspend fun upsert(w: WaveformEntity)

    @Query("DELETE FROM waveforms WHERE trackKey = :key")
    suspend fun remove(key: String)

    @Query("DELETE FROM waveforms")
    suspend fun clearAll()
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE trackId = :trackId ORDER BY positionMs")
    fun forTrack(trackId: String): Flow<List<BookmarkEntity>>

    @Insert
    suspend fun add(b: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun remove(id: Long)

    @Query("DELETE FROM bookmarks WHERE trackId = :trackId")
    suspend fun removeAll(trackId: String)
}

@Dao
interface TrackAudioProfileDao {
    @Query("SELECT * FROM track_audio_profile WHERE trackId = :trackId")
    fun observe(trackId: String): Flow<TrackAudioProfileEntity?>

    @Query("SELECT * FROM track_audio_profile WHERE trackId = :trackId")
    suspend fun byId(trackId: String): TrackAudioProfileEntity?

    @Query("SELECT * FROM track_audio_profile")
    suspend fun allOnce(): List<TrackAudioProfileEntity>

    @Upsert
    suspend fun upsert(profile: TrackAudioProfileEntity)

    @Query("DELETE FROM track_audio_profile WHERE trackId = :trackId")
    suspend fun remove(trackId: String)
}
