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

internal const val DAO_PAGE_SIZE = 250

internal suspend inline fun <T> loadDaoPages(
    pageSize: Int = DAO_PAGE_SIZE,
    maxItems: Int = Int.MAX_VALUE,
    crossinline fetchPage: suspend (limit: Int, offset: Int) -> List<T>
): List<T> {
    val result = ArrayList<T>(if (maxItems == Int.MAX_VALUE) pageSize else minOf(pageSize, maxItems))
    var offset = 0
    while (result.size < maxItems) {
        val remaining = maxItems - result.size
        val batchLimit = minOf(pageSize, remaining)
        val page = fetchPage(batchLimit, offset)
        result.addAll(page)
        if (page.size < batchLimit) break
        offset += page.size
    }
    return result
}

@Dao
interface TrackDao {
    companion object {
        const val SUMMARY_COLS =
            "t.id AS id, t.uri AS uri, t.title AS title, t.artist AS artist, t.album AS album, " +
            "t.durationMs AS durationMs, t.folderPath AS folderPath, t.dateAddedMs AS dateAddedMs, " +
            "t.mimeType AS mimeType, t.normTitle AS normTitle, t.normArtist AS normArtist, " +
            "t.normAlbum AS normAlbum, t.genre AS genre, t.year AS year, t.codec AS codec, " +
            "t.dataPath AS dataPath, t.replayGainTrackDb AS replayGainTrackDb, " +
            "t.replayGainAlbumDb AS replayGainAlbumDb, t.available AS available"

        const val VISIBLE =
            "t.available = 1 AND t.durationMs >= :minMs " +
            "AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = t.id) " +
            "AND NOT (t.sourceType = 'COPIED' AND EXISTS (" +
            "SELECT 1 FROM tracks m WHERE m.sourceType = 'MEDIASTORE' AND m.available = 1 " +
            "AND m.sizeBytes = t.sizeBytes AND m.normTitle = t.normTitle AND ABS(m.durationMs - t.durationMs) < 2000))"
    }

    @Query(
        "SELECT " +
        "(SELECT COUNT(*) FROM tracks) || ':' || (SELECT COALESCE(SUM(available), 0) FROM tracks) || ':' || (SELECT COALESCE(MAX(dateModifiedMs), 0) FROM tracks) || '#' || " +
        "(SELECT COUNT(*) FROM favorites) || ':' || (SELECT COALESCE(MAX(addedAtMs), 0) FROM favorites) || '#' || " +
        "(SELECT COUNT(*) FROM recycle_bin) || ':' || (SELECT COALESCE(MAX(trashedAtMs), 0) FROM recycle_bin)"
    )
    fun observeTracksFavRecycleTick(): Flow<String>

    @Query(
        "SELECT " +
        "(SELECT COUNT(*) FROM tracks) || ':' || (SELECT COALESCE(SUM(available), 0) FROM tracks) || '#' || " +
        "(SELECT COUNT(*) FROM favorites) || ':' || (SELECT COALESCE(MAX(addedAtMs), 0) FROM favorites) || '#' || " +
        "(SELECT COUNT(*) FROM recycle_bin) || ':' || (SELECT COALESCE(MAX(trashedAtMs), 0) FROM recycle_bin) || '#' || " +
        "(SELECT COUNT(*) FROM play_events) || ':' || (SELECT COALESCE(MAX(playedAtMs), 0) FROM play_events)"
    )
    fun observeTracksStatsTick(): Flow<String>

    @Query(
        "SELECT $SUMMARY_COLS, (f.trackId IS NOT NULL) AS isFavorite " +
        "FROM tracks t LEFT JOIN favorites f ON f.trackId = t.id " +
        "WHERE $VISIBLE " +
        "ORDER BY t.title COLLATE NOCASE ASC, t.id ASC LIMIT :limit OFFSET :offset"
    )
    suspend fun visiblePage(minMs: Long, limit: Int, offset: Int): List<TrackSummaryWithFav>

    @Transaction
    suspend fun loadAllVisible(minMs: Long): List<TrackSummaryWithFav> =
        loadDaoPages { limit, offset -> visiblePage(minMs, limit, offset) }

    fun observeAll(minMs: Long): Flow<List<TrackSummaryWithFav>> =
        observeTracksFavRecycleTick()
            .conflate()
            .map { loadAllVisible(minMs) }
            .flowOn(Dispatchers.IO)

    @Query(
        "SELECT COUNT(*) FROM tracks t " +
        "WHERE t.available = 1 AND t.durationMs >= :minMs AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = t.id) AND NOT (t.sourceType = 'COPIED' AND EXISTS (SELECT 1 FROM tracks m WHERE m.sourceType = 'MEDIASTORE' AND m.available = 1 AND m.sizeBytes = t.sizeBytes AND m.normTitle = t.normTitle AND ABS(m.durationMs - t.durationMs) < 2000))"
    )
    fun observeCount(minMs: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM tracks WHERE available = 1 AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = tracks.id)")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM tracks WHERE available = 1 AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = tracks.id)")
    suspend fun availableCountOnce(): Int

    @Query(
        "SELECT $SUMMARY_COLS, (f.trackId IS NOT NULL) AS isFavorite FROM tracks t " +
        "LEFT JOIN favorites f ON f.trackId = t.id WHERE t.available = 0 " +
        "ORDER BY t.title COLLATE NOCASE ASC, t.id ASC LIMIT :limit OFFSET :offset"
    )
    suspend fun missingPage(limit: Int, offset: Int): List<TrackSummaryWithFav>

    @Transaction
    suspend fun loadMissing(): List<TrackSummaryWithFav> =
        loadDaoPages { limit, offset -> missingPage(limit, offset) }

    fun observeMissing(): Flow<List<TrackSummaryWithFav>> =
        observeTracksFavRecycleTick()
            .conflate()
            .map { loadMissing() }
            .flowOn(Dispatchers.IO)

    @Query("SELECT COUNT(*) FROM tracks WHERE available = 0")
    fun observeMissingCount(): Flow<Int>

    @Query("UPDATE tracks SET available = 0 WHERE id = :id")
    suspend fun markUnavailable(id: String)

    @Query("UPDATE tracks SET available = 0 WHERE id IN (:ids)")
    suspend fun markUnavailableRaw(ids: List<String>)

    @Transaction
    suspend fun markUnavailableBatch(ids: List<String>) {
        if (ids.isEmpty()) return
        ids.chunked(400).forEach { markUnavailableRaw(it) }
    }

    @Query("DELETE FROM tracks WHERE available = 0")
    suspend fun deleteMissingTracks(): Int

    @Query("SELECT * FROM tracks WHERE id IN (:ids)")
    suspend fun byIdsRaw(ids: List<String>): List<TrackEntity>

    @Transaction
    suspend fun byIds(ids: List<String>): List<TrackEntity> {
        if (ids.isEmpty()) return emptyList()
        if (ids.size <= DAO_PAGE_SIZE) return byIdsRaw(ids)
        val out = ArrayList<TrackEntity>(ids.size)
        ids.chunked(DAO_PAGE_SIZE).forEach { chunk ->
            out.addAll(byIdsRaw(chunk))
        }
        return out
    }

    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun byId(id: String): TrackEntity?

    @Query("SELECT * FROM tracks ORDER BY id ASC LIMIT :limit OFFSET :offset")
    suspend fun allPage(limit: Int, offset: Int): List<TrackEntity>

    @Transaction
    suspend fun allOnce(): List<TrackEntity> =
        loadDaoPages { limit, offset -> allPage(limit, offset) }

    @Query(
        "SELECT * FROM tracks WHERE available = 1 " +
        "AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = tracks.id) " +
        "ORDER BY id ASC LIMIT :limit OFFSET :offset"
    )
    suspend fun availablePage(limit: Int, offset: Int): List<TrackEntity>

    @Transaction
    suspend fun availableOnce(): List<TrackEntity> =
        loadDaoPages { limit, offset -> availablePage(limit, offset) }

    @Query("SELECT id, sizeBytes, dateModifiedMs FROM tracks WHERE sourceType = 'MEDIASTORE'")
    suspend fun mediaStoreScanMeta(): List<TrackScanMeta>

    @Query("SELECT id, sizeBytes, dateModifiedMs FROM tracks WHERE sourceType = 'SAF' AND folderUri = :treeUri")
    suspend fun safScanMeta(treeUri: String): List<TrackScanMeta>

    @Upsert
    suspend fun upsertAll(items: List<TrackEntity>)

    @Query(
        "UPDATE tracks SET title = :title, artist = :artist, album = :album, genre = :genre, year = :year, trackNumber = :trackNumber " +
        "WHERE id = :id"
    )
    suspend fun updateTrackTags(id: String, title: String, artist: String, album: String, genre: String, year: Int, trackNumber: Int)

    @Query("SELECT COALESCE(MAX(scanGen), 0) FROM tracks")
    suspend fun maxGen(): Long

    @Query(
        "SELECT $SUMMARY_COLS, (f.trackId IS NOT NULL) AS isFavorite FROM tracks t " +
        "LEFT JOIN favorites f ON f.trackId = t.id " +
        "WHERE t.available = 1 AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = t.id) " +
        "AND NOT EXISTS (SELECT 1 FROM play_events e WHERE e.trackId = t.id) " +
        "ORDER BY t.dateAddedMs DESC, t.id ASC LIMIT :limit OFFSET :offset"
    )
    suspend fun neverPlayedPage(limit: Int, offset: Int): List<TrackSummaryWithFav>

    @Transaction
    suspend fun loadNeverPlayed(): List<TrackSummaryWithFav> =
        loadDaoPages(maxItems = 500) { limit, offset -> neverPlayedPage(limit, offset) }

    fun neverPlayed(): Flow<List<TrackSummaryWithFav>> =
        observeTracksStatsTick()
            .conflate()
            .map { loadNeverPlayed() }
            .flowOn(Dispatchers.IO)

    @Query(
        "SELECT $SUMMARY_COLS, 1 AS isFavorite FROM favorites f " +
        "JOIN tracks t ON t.id = f.trackId " +
        "WHERE t.available = 1 AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = t.id) " +
        "AND NOT EXISTS (SELECT 1 FROM play_events e WHERE e.trackId = t.id AND e.playedAtMs > :since) " +
        "ORDER BY f.addedAtMs DESC, t.id ASC LIMIT :limit OFFSET :offset"
    )
    suspend fun forgottenFavoritesPage(since: Long, limit: Int, offset: Int): List<TrackSummaryWithFav>

    @Transaction
    suspend fun loadForgottenFavorites(since: Long): List<TrackSummaryWithFav> =
        loadDaoPages { limit, offset -> forgottenFavoritesPage(since, limit, offset) }

    fun forgottenFavorites(since: Long): Flow<List<TrackSummaryWithFav>> =
        observeTracksStatsTick()
            .conflate()
            .map { loadForgottenFavorites(since) }
            .flowOn(Dispatchers.IO)

    @Query(
        "SELECT $SUMMARY_COLS, (f.trackId IS NOT NULL) AS isFavorite FROM tracks t " +
        "LEFT JOIN favorites f ON f.trackId = t.id " +
        "WHERE t.available = 1 AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = t.id) " +
        "AND t.durationMs >= 420000 " +
        "ORDER BY t.durationMs DESC, t.id ASC LIMIT :limit OFFSET :offset"
    )
    suspend fun longTracksPage(limit: Int, offset: Int): List<TrackSummaryWithFav>

    @Transaction
    suspend fun loadLongTracks(): List<TrackSummaryWithFav> =
        loadDaoPages(maxItems = 500) { limit, offset -> longTracksPage(limit, offset) }

    fun longTracks(): Flow<List<TrackSummaryWithFav>> =
        observeTracksFavRecycleTick()
            .conflate()
            .map { loadLongTracks() }
            .flowOn(Dispatchers.IO)

    @Query(
        "SELECT normTitle, normArtist, COUNT(*) AS c FROM tracks " +
        "WHERE available = 1 AND normTitle != '' AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = tracks.id) " +
        "GROUP BY normTitle, normArtist HAVING c > 1 " +
        "ORDER BY c DESC LIMIT 200"
    )
    suspend fun dupGroups(): List<DupGroup>

    @Query(
        "SELECT * FROM tracks " +
        "WHERE available = 1 AND normTitle = :t AND normArtist = :a AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = tracks.id) " +
        "ORDER BY sizeBytes DESC"
    )
    suspend fun dupMembers(t: String, a: String): List<TrackEntity>

    // ─── Schema v4: genre queries ────────────────────────────────────────────

    /** All distinct non-empty genres with track count and total duration. */
    @Query(
        "SELECT TRIM(genre) AS genre, COUNT(*) AS trackCount, SUM(durationMs) AS totalMs " +
        "FROM tracks WHERE available = 1 AND TRIM(genre) != '' AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = tracks.id) " +
        "GROUP BY TRIM(genre) COLLATE NOCASE ORDER BY TRIM(genre) COLLATE NOCASE"
    )
    fun observeGenres(): Flow<List<GenreStat>>

    /** Tracks in a specific genre (chunked). */
    @Query(
        "SELECT $SUMMARY_COLS, (f.trackId IS NOT NULL) AS isFavorite FROM tracks t " +
        "LEFT JOIN favorites f ON f.trackId = t.id " +
        "WHERE t.available = 1 AND TRIM(t.genre) = TRIM(:genre) COLLATE NOCASE AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = t.id) " +
        "ORDER BY t.title COLLATE NOCASE ASC, t.id ASC LIMIT :limit OFFSET :offset"
    )
    suspend fun forGenrePage(genre: String, limit: Int, offset: Int): List<TrackSummaryWithFav>

    @Transaction
    suspend fun loadForGenre(genre: String): List<TrackSummaryWithFav> =
        loadDaoPages { limit, offset -> forGenrePage(genre, limit, offset) }

    fun observeForGenre(genre: String): Flow<List<TrackSummaryWithFav>> =
        observeTracksFavRecycleTick()
            .conflate()
            .map { loadForGenre(genre) }
            .flowOn(Dispatchers.IO)

    /** All distinct non-empty languages with track count. */
    @Query(
        "SELECT language, COUNT(*) AS cnt FROM tracks " +
        "WHERE available = 1 AND language != '' AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = tracks.id) " +
        "GROUP BY language ORDER BY language COLLATE NOCASE"
    )
    suspend fun allLanguages(): List<LanguageCount>

    /** Tracks with a specific language (chunked). */
    @Query(
        "SELECT $SUMMARY_COLS, (f.trackId IS NOT NULL) AS isFavorite FROM tracks t " +
        "LEFT JOIN favorites f ON f.trackId = t.id " +
        "WHERE t.available = 1 AND t.language = :lang AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = t.id) " +
        "ORDER BY t.title COLLATE NOCASE ASC, t.id ASC LIMIT :limit OFFSET :offset"
    )
    suspend fun forLanguagePage(lang: String, limit: Int, offset: Int): List<TrackSummaryWithFav>

    @Transaction
    suspend fun loadForLanguage(lang: String): List<TrackSummaryWithFav> =
        loadDaoPages { limit, offset -> forLanguagePage(lang, limit, offset) }

    fun tracksForLanguage(lang: String): Flow<List<TrackSummaryWithFav>> =
        observeTracksFavRecycleTick()
            .conflate()
            .map { loadForLanguage(lang) }
            .flowOn(Dispatchers.IO)

    /** Update track metadata fields written by tag-editor or post-scan enrichment. */
    @Query(
        "UPDATE tracks SET genre = :genre, genresRaw = :genresRaw, albumArtist = :albumArtist, " +
        "albumArtistNorm = :albumArtistNorm, bitrate = :bitrate, sampleRate = :sampleRate, " +
        "bitDepth = :bitDepth, codec = :codec, replayGainTrackDb = :rgTrack, " +
        "replayGainAlbumDb = :rgAlbum, bpm = :bpm, language = :lang, " +
        "hasEmbeddedLyrics = :hasLyrics WHERE id = :id"
    )
    suspend fun updateMetadata(
        id: String,
        genre: String,
        genresRaw: String,
        albumArtist: String?,
        albumArtistNorm: String,
        bitrate: Int,
        sampleRate: Int,
        bitDepth: Int,
        codec: String,
        rgTrack: Float,
        rgAlbum: Float,
        bpm: Float,
        lang: String,
        hasLyrics: Boolean
    )

    /** Update basic tags written by user via Tag Editor. */
    @Query(
        "UPDATE tracks SET title = :title, artist = :artist, album = :album, " +
        "genre = :genre, year = :year, trackNumber = :trackNumber, " +
        "normTitle = :normTitle, normArtist = :normArtist, normAlbum = :normAlbum " +
        "WHERE id = :id"
    )
    suspend fun updateTrackTags(
        id: String,
        title: String,
        artist: String,
        album: String,
        genre: String,
        year: Int,
        trackNumber: Int,
        normTitle: String,
        normArtist: String,
        normAlbum: String
    )

    @Query("UPDATE tracks SET artist = :artist, normArtist = :normArtist WHERE id IN (:ids)")
    suspend fun updateArtistBatch(ids: List<String>, artist: String, normArtist: String)

    @Query("UPDATE tracks SET album = :album, normAlbum = :normAlbum WHERE id IN (:ids)")
    suspend fun updateAlbumBatch(ids: List<String>, album: String, normAlbum: String)

    @Query("UPDATE tracks SET genre = :genre WHERE id IN (:ids)")
    suspend fun updateGenreBatch(ids: List<String>, genre: String)

    @Query("UPDATE tracks SET year = :year WHERE id IN (:ids)")
    suspend fun updateYearBatch(ids: List<String>, year: Int)

    @Transaction
    suspend fun updateTagsBatch(
        ids: List<String>,
        artist: String?,
        normArtist: String?,
        album: String?,
        normAlbum: String?,
        genre: String?,
        year: Int?
    ) {
        if (ids.isEmpty()) return
        ids.chunked(400).forEach { chunk ->
            if (artist != null && normArtist != null) updateArtistBatch(chunk, artist, normArtist)
            if (album != null && normAlbum != null) updateAlbumBatch(chunk, album, normAlbum)
            if (genre != null) updateGenreBatch(chunk, genre)
            if (year != null) updateYearBatch(chunk, year)
        }
    }

    @Query("UPDATE tracks SET title = :title, normTitle = :normTitle WHERE id = :id")
    suspend fun updateTitleOnly(id: String, title: String, normTitle: String)

    @Transaction
    suspend fun updateTitlesBatch(items: List<Triple<String, String, String>>) {
        if (items.isEmpty()) return
        items.forEach { (id, title, normTitle) ->
            updateTitleOnly(id, title, normTitle)
        }
    }

    @Query(
        "SELECT t.id FROM tracks t " +
        "JOIN tracks_fts ON t.rowid = tracks_fts.rowid " +
        "WHERE tracks_fts MATCH :ftsQuery AND t.available = 1 AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = t.id) " +
        "LIMIT 300"
    )
    suspend fun searchFtsIds(ftsQuery: String): List<String>

    @Query("DELETE FROM tracks WHERE id IN (:ids)")
    suspend fun deleteByIdsRaw(ids: List<String>): Int

    @Transaction
    suspend fun deleteByIds(ids: List<String>): Int {
        if (ids.isEmpty()) return 0
        var total = 0
        ids.chunked(400).forEach { chunk ->
            total += deleteByIdsRaw(chunk)
        }
        return total
    }

    @Query(
        "SELECT * FROM tracks WHERE available = 1 AND replayGainTrackDb = 0 " +
        "AND NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = tracks.id) " +
        "ORDER BY album COLLATE NOCASE ASC, trackNumber ASC, id ASC LIMIT :limit OFFSET :offset"
    )
    suspend fun missingReplayGainPage(limit: Int, offset: Int): List<TrackEntity>

    @Transaction
    suspend fun tracksMissingReplayGainOnce(): List<TrackEntity> =
        loadDaoPages { limit, offset -> missingReplayGainPage(limit, offset) }

    @Query("UPDATE tracks SET replayGainTrackDb = :trackDb, replayGainAlbumDb = :albumDb WHERE id = :id")
    suspend fun updateReplayGain(id: String, trackDb: Float, albumDb: Float)
}

@Dao
interface ScanDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun seen(ids: List<ScanSeenEntity>)

    @Query("DELETE FROM scan_seen")
    suspend fun clearSeen()

    @Query("UPDATE tracks SET available = 1 WHERE sourceType = 'MEDIASTORE' AND id IN (SELECT id FROM scan_seen)")
    suspend fun markSeenAvailable()

    @Query("UPDATE tracks SET available = 0 WHERE sourceType = 'MEDIASTORE' AND id NOT IN (SELECT id FROM scan_seen)")
    suspend fun markUnseenUnavailable()

    @Query("UPDATE tracks SET available = (id IN (SELECT id FROM scan_seen)) WHERE sourceType = 'SAF' AND folderUri = :tree")
    suspend fun markSafUnseenForTree(tree: String)

    @Query("SELECT COUNT(*) FROM tracks WHERE sourceType = 'MEDIASTORE' AND available = 1")
    suspend fun availableMediaStore(): Int
}

@Dao
interface FavoriteDao {
    @Query(
        "SELECT " +
        "(SELECT COUNT(*) FROM favorites) || ':' || (SELECT COALESCE(MAX(addedAtMs), 0) FROM favorites) || '#' || " +
        "(SELECT COUNT(*) FROM tracks) || ':' || (SELECT COALESCE(SUM(available), 0) FROM tracks) || '#' || " +
        "(SELECT COUNT(*) FROM recycle_bin) || ':' || (SELECT COALESCE(MAX(trashedAtMs), 0) FROM recycle_bin)"
    )
    fun observeFavoritesTick(): Flow<String>

    @Query("SELECT f.trackId FROM favorites f WHERE NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = f.trackId)")
    fun observeIds(): Flow<List<String>>

    @Query("SELECT trackId, addedAtMs FROM favorites")
    suspend fun addedAtList(): List<FavAdded>

    @Query(
        "SELECT ${TrackDao.SUMMARY_COLS}, 1 AS isFavorite FROM favorites f " +
        "JOIN tracks t ON t.id = f.trackId " +
        "WHERE NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = t.id) " +
        "ORDER BY f.addedAtMs DESC, t.id ASC LIMIT :limit OFFSET :offset"
    )
    suspend fun favoritesPage(limit: Int, offset: Int): List<TrackSummaryWithFav>

    @Transaction
    suspend fun loadFavorites(): List<TrackSummaryWithFav> =
        loadDaoPages { limit, offset -> favoritesPage(limit, offset) }

    fun observeTracks(): Flow<List<TrackSummaryWithFav>> =
        observeFavoritesTick()
            .conflate()
            .map { loadFavorites() }
            .flowOn(Dispatchers.IO)

    @Query(
        "SELECT t.* FROM favorites f " +
        "JOIN tracks t ON t.id = f.trackId " +
        "WHERE NOT EXISTS (SELECT 1 FROM recycle_bin rb WHERE rb.trackId = t.id) " +
        "ORDER BY f.addedAtMs DESC, t.id ASC LIMIT :limit OFFSET :offset"
    )
    suspend fun allTrackEntitiesPage(limit: Int, offset: Int): List<TrackEntity>

    @Transaction
    suspend fun allTracksOnce(): List<TrackEntity> =
        loadDaoPages { limit, offset -> allTrackEntitiesPage(limit, offset) }

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE trackId = :id)")
    suspend fun isFavorite(id: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun add(f: FavoriteEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addAll(f: List<FavoriteEntity>)

    @Query("DELETE FROM favorites WHERE trackId = :id")
    suspend fun remove(id: String)

    @Query("DELETE FROM favorites WHERE trackId IN (:ids)")
    suspend fun removeByIdsRaw(ids: List<String>)

    @Transaction
    suspend fun removeByIds(ids: List<String>) {
        if (ids.isEmpty()) return
        ids.chunked(400).forEach { removeByIdsRaw(it) }
    }

    @Query("DELETE FROM favorites")
    suspend fun clear()

    @Transaction
    suspend fun toggle(id: String, now: Long) {
        if (isFavorite(id)) remove(id) else add(FavoriteEntity(id, now))
    }
}

@Dao
interface RecycleBinDao {
    @Query(
        "SELECT " +
        "(SELECT COUNT(*) FROM recycle_bin) || ':' || (SELECT COALESCE(MAX(trashedAtMs), 0) FROM recycle_bin) || '#' || " +
        "(SELECT COUNT(*) FROM tracks) || ':' || (SELECT COALESCE(SUM(available), 0) FROM tracks) || '#' || " +
        "(SELECT COUNT(*) FROM favorites) || ':' || (SELECT COALESCE(MAX(addedAtMs), 0) FROM favorites)"
    )
    fun observeRecycleTick(): Flow<String>

    @Query(
        "SELECT ${TrackDao.SUMMARY_COLS}, (f.trackId IS NOT NULL) AS isFavorite, " +
        "t.sizeBytes AS sizeBytes, t.sourceType AS sourceType, t.bitrate AS bitrate, " +
        "t.sampleRate AS sampleRate, rb.trashedAtMs AS trashedAtMs " +
        "FROM recycle_bin rb " +
        "JOIN tracks t ON t.id = rb.trackId " +
        "LEFT JOIN favorites f ON f.trackId = t.id " +
        "ORDER BY rb.trashedAtMs DESC, t.id ASC LIMIT :limit OFFSET :offset"
    )
    suspend fun recycledPage(limit: Int, offset: Int): List<RecycledTrackSummaryRow>

    @Transaction
    suspend fun loadRecycledTracks(): List<RecycledTrackSummaryRow> =
        loadDaoPages { limit, offset -> recycledPage(limit, offset) }

    fun observeRecycledTracks(): Flow<List<RecycledTrackSummaryRow>> =
        observeRecycleTick()
            .conflate()
            .map { loadRecycledTracks() }
            .flowOn(Dispatchers.IO)

    @Query("SELECT COUNT(*) FROM recycle_bin rb JOIN tracks t ON t.id = rb.trackId")
    fun observeCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(t.sizeBytes), 0) FROM recycle_bin rb JOIN tracks t ON t.id = rb.trackId")
    fun observeTotalSizeBytes(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: RecycleBinEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<RecycleBinEntity>)

    @Query("DELETE FROM recycle_bin WHERE trackId = :trackId")
    suspend fun restore(trackId: String)

    @Query("DELETE FROM recycle_bin WHERE trackId IN (:trackIds)")
    suspend fun removeByIdsRaw(trackIds: List<String>)

    @Transaction
    suspend fun removeByIds(trackIds: List<String>) {
        if (trackIds.isEmpty()) return
        trackIds.chunked(400).forEach { removeByIdsRaw(it) }
    }

    @Query("DELETE FROM recycle_bin")
    suspend fun clear()

    @Query("SELECT trackId FROM recycle_bin")
    suspend fun allIdsOnce(): List<String>
}
