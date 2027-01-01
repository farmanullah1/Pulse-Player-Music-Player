package com.pulse.player.ui.viewmodel

import android.app.Application
import android.net.Uri
import com.pulse.player.data.ErrorCategory
import com.pulse.player.data.ErrorDispatcher
import com.pulse.player.data.errorlog.BreadcrumbRecorder
import com.pulse.player.data.db.FavoriteEntity
import com.pulse.player.data.db.PlaylistEntity
import com.pulse.player.data.db.PlaylistTrackEntity
import com.pulse.player.data.db.PulseDb
import com.pulse.player.data.db.RecycleBinEntity
import com.pulse.player.data.db.TrackSummaryWithFav
import com.pulse.player.data.lyrics.Lrc
import com.pulse.player.data.lyrics.LrcLine
import com.pulse.player.data.scan.ArtworkLoader
import com.pulse.player.data.scan.LibraryScanner
import com.pulse.player.data.scan.SampleMusicHelper
import com.pulse.player.data.scan.ScanState
import com.pulse.player.data.scan.isFolderExcluded
import com.pulse.player.data.settings.SettingsStore
import com.pulse.player.playback.PlayerController
import com.pulse.player.playback.Track
import com.pulse.player.playback.toTrack
import com.pulse.player.ui.util.buildLibraryCsv
import com.pulse.player.ui.util.buildLibraryM3u8
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlaylistAndScanCoordinator(
    private val app: Application,
    private val db: PulseDb,
    private val settings: SettingsStore,
    private val scanner: LibraryScanner,
    private val player: PlayerController,
    private val selected: StateFlow<Set<String>>,
    private val clearSelect: () -> Unit,
    private val closeBatchAddToPlaylist: () -> Unit,
    private val onStatsDirty: () -> Unit,
    private val scope: CoroutineScope,
    private val onSnackbar: (String) -> Unit,
    private val onSnackbarAction: (SnackbarActionEvent) -> Unit
) {
    // Library & Scan State
    val scanning: StateFlow<Boolean> = scanner.scanning.stateIn(scope, SharingStarted.WhileSubscribed(5000), false)
    val scanProgress: StateFlow<Int> = scanner.progress.stateIn(scope, SharingStarted.WhileSubscribed(5000), 0)
    val scanState: StateFlow<ScanState> = scanner.state
    val audioPermissionDenied = MutableStateFlow(false)
    val scanWarningDismissed = MutableStateFlow(false)
    fun setAudioPermissionDenied(denied: Boolean) { audioPermissionDenied.value = denied }
    fun dismissScanWarning() { scanWarningDismissed.value = true }

    val excludedFolders: StateFlow<Set<String>> = settings.excludedFolders.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptySet())
    val pinnedFolders: StateFlow<Set<String>> = settings.pinnedFolders.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptySet())
    val pinnedAlbums: StateFlow<Set<String>> = settings.pinnedAlbums.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptySet())
    val pinnedArtists: StateFlow<Set<String>> = settings.pinnedArtists.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptySet())
    val pinnedPlaylists: StateFlow<Set<String>> = settings.pinnedPlaylists.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptySet())

    val tracks: StateFlow<List<Track>> = db.tracks().observeAll(minMs = 0L)
        .conflate().map { list -> list.map { it.toTrack() } }
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalLibraryMs: StateFlow<Long> = tracks
        .map { list -> list.sumOf { it.durationMs.coerceAtLeast(0L) } }
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), 0L)

    val missingReplayGainCount: StateFlow<Int> = tracks
        .map { list -> list.count { it.replayGainTrackDb == 0f } }
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), 0)

    val missingTracks: StateFlow<List<Track>> = db.tracks().observeMissing()
        .conflate().map { list -> list.map { it.toTrack() } }
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val missingCount: StateFlow<Int> = db.tracks().observeMissingCount()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), 0)

    val showMissing = MutableStateFlow(false)
    fun toggleShowMissing() { showMissing.value = !showMissing.value }

    val neverPlayed: StateFlow<List<Track>> = db.tracks().neverPlayed()
        .map { list -> list.map { it.toTrack() } }
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val neverPlayedIds: StateFlow<Set<String>> = neverPlayed
        .map { list -> list.mapTo(HashSet(list.size)) { it.id } }
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptySet())

    val forgottenFavorites: StateFlow<List<Track>> = db.tracks()
        .forgottenFavorites(since = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000L)
        .map { list -> list.map { it.toTrack() } }
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val longTracks: StateFlow<List<Track>> = db.tracks().longTracks()
        .map { list -> list.map { it.toTrack() } }
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Favorites, Not in Favourites & Recycle Bin
    val favoriteCount: StateFlow<Int> = db.favorites().observeIds().map { it.size }.stateIn(scope, SharingStarted.WhileSubscribed(5000), 0)
    val notFavoriteTracks: StateFlow<List<Track>> = tracks
        .map { list -> list.filter { !it.isFavorite } }
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recycledTracks: StateFlow<List<RecycledTrackItem>> = db.recycleBin().observeRecycledTracks()
        .map { rows ->
            rows.map { row ->
                RecycledTrackItem(
                    track = row.summary.toTrack(),
                    trashedAtMs = row.trashedAtMs,
                    sizeBytes = row.sizeBytes,
                    sourceType = row.sourceType,
                    bitrate = row.bitrate,
                    sampleRate = row.sampleRate
                )
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recycleBinCount: StateFlow<Int> = db.recycleBin().observeCount()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), 0)

    val recycleBinBytes: StateFlow<Long> = db.recycleBin().observeTotalSizeBytes()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), 0L)

    val isCurrentFavorite: StateFlow<Boolean> = combine(player.state, db.favorites().observeIds()) { ps, favs ->
        ps.mediaId != null && ps.mediaId in favs
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), false)

    val hiddenFavorites: StateFlow<List<TrackSummaryWithFav>> = combine(db.favorites().observeTracks(), excludedFolders) { favTracks, excluded ->
        favTracks.filter { item ->
            !item.available || excluded.any { ex -> isFolderExcluded(item.folderPath, ex) }
        }
    }.flowOn(Dispatchers.Default).stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleFavorite(id: String) = scope.launch(Dispatchers.IO) { db.favorites().toggle(id, System.currentTimeMillis()) }
    fun toggleFavoriteCurrent() { player.state.value.mediaId?.let { toggleFavorite(it) } }
    fun isFavorite(id: String?): Flow<Boolean> = if (id == null) flowOf(false) else db.favorites().observeIds().map { id in it }

    fun favoriteWithUndo(track: Track) = scope.launch(Dispatchers.IO) {
        db.favorites().add(FavoriteEntity(track.id, System.currentTimeMillis()))
        onSnackbarAction(
            SnackbarActionEvent(
                message = "Moved '${track.title}' to My Favourites",
                actionLabel = "Undo",
                onAction = { scope.launch(Dispatchers.IO) { db.favorites().remove(track.id) } }
            )
        )
    }

    fun moveToRecycleBin(track: Track) = scope.launch(Dispatchers.IO) {
        db.recycleBin().insert(RecycleBinEntity(track.id, System.currentTimeMillis()))
        onStatsDirty()
        withContext(Dispatchers.Main) {
            player.removeTrackIds(setOf(track.id))
        }
        onSnackbarAction(
            SnackbarActionEvent(
                message = "Moved '${track.title}' to Recycle Bin",
                actionLabel = "Undo",
                onAction = {
                    scope.launch(Dispatchers.IO) {
                        db.recycleBin().restore(track.id)
                        onStatsDirty()
                    }
                }
            )
        )
    }

    fun restoreFromRecycleBin(ids: List<String>) = scope.launch(Dispatchers.IO) {
        if (ids.isEmpty()) return@launch
        db.recycleBin().removeByIds(ids)
        onStatsDirty()
        withContext(Dispatchers.Main) {
            onSnackbar(
                if (ids.size == 1) "Restored 1 song from Recycle Bin"
                else "Restored ${ids.size} songs from Recycle Bin"
            )
        }
    }

    fun restoreAllFromRecycleBin() = scope.launch(Dispatchers.IO) {
        val count = db.recycleBin().allIdsOnce().size
        if (count == 0) return@launch
        db.recycleBin().clear()
        onStatsDirty()
        withContext(Dispatchers.Main) {
            onSnackbar("Restored $count song(s) to library")
        }
    }

    fun finalizeRecycleBinDeletes(
        ids: List<String>,
        freedBytesLabel: String? = null,
        onDone: (() -> Unit)? = null
    ) = scope.launch(Dispatchers.IO) {
        if (ids.isEmpty()) return@launch
        withContext(Dispatchers.Main) {
            player.removeTrackIds(ids.toSet())
        }
        db.recycleBin().removeByIds(ids)
        db.favorites().removeByIds(ids)
        db.playlists().removeTracksByIds(ids)
        val deleted = db.tracks().deleteByIds(ids)
        ArtworkLoader.clearCache()
        onStatsDirty()
        withContext(Dispatchers.Main) {
            onSnackbar(
                if (!freedBytesLabel.isNullOrBlank()) {
                    "Permanently deleted $deleted song(s) · Freed $freedBytesLabel"
                } else {
                    "Permanently deleted $deleted song(s)"
                }
            )
            onDone?.invoke()
        }
    }

    val playlists: StateFlow<List<PlaylistEntity>> = db.playlists().observePlaylists().stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun playlistName(id: Long): Flow<String> = db.playlists().observeById(id).map { it?.name ?: "Playlist" }
    fun playlistTracks(id: Long): Flow<List<Track>> = db.playlists().observeTracks(id).map { list -> list.map { it.toTrack() } }.flowOn(Dispatchers.Default)

    fun createPlaylist(name: String) = scope.launch(Dispatchers.IO) {
        if (name.isNotBlank()) db.playlists().create(PlaylistEntity(name = name.trim(), createdAtMs = System.currentTimeMillis()))
    }

    fun createPlaylistWithTracks(name: String, trackIds: List<String>) = scope.launch(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isBlank() || trackIds.isEmpty()) return@launch
        val now = System.currentTimeMillis()
        val id = db.playlists().create(PlaylistEntity(name = clean, createdAtMs = now))
        val rows = trackIds.distinct().mapIndexed { idx, tid ->
            PlaylistTrackEntity(
                playlistId = id,
                trackId = tid,
                position = idx,
                addedAtMs = now
            )
        }
        if (rows.isNotEmpty()) {
            db.playlists().insertPlaylistTracks(rows)
        }
        withContext(Dispatchers.Main) {
            onSnackbar("Saved '$clean' (${rows.size} songs)")
        }
    }

    fun renamePlaylist(id: Long, name: String) = scope.launch(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isNotBlank()) {
            db.playlists().rename(id, clean)
            withContext(Dispatchers.Main) { onSnackbar("Renamed playlist to '$clean'") }
        }
    }

    fun deletePlaylist(id: Long) = scope.launch(Dispatchers.IO) {
        db.playlists().delete(id)
        val key = id.toString()
        if (key in pinnedPlaylists.value) {
            settings.togglePinnedPlaylist(key)
        }
    }

    fun deletePlaylists(ids: Collection<Long>) = scope.launch(Dispatchers.IO) {
        if (ids.isEmpty()) return@launch
        val pinned = pinnedPlaylists.value
        ids.forEach { id ->
            db.playlists().delete(id)
            val key = id.toString()
            if (key in pinned) {
                settings.togglePinnedPlaylist(key)
            }
        }
        withContext(Dispatchers.Main) {
            onSnackbar("Deleted ${ids.size} playlist(s)")
        }
    }

    fun setPlaylistsPinned(ids: Collection<Long>, pinned: Boolean) = scope.launch(Dispatchers.IO) {
        if (ids.isEmpty()) return@launch
        val current = pinnedPlaylists.value
        var changed = 0
        ids.forEach { id ->
            val key = id.toString()
            val isPinned = key in current
            if (isPinned != pinned) {
                settings.togglePinnedPlaylist(key)
                changed++
            }
        }
        withContext(Dispatchers.Main) {
            if (changed > 0) {
                onSnackbar(if (pinned) "Pinned $changed playlist(s)" else "Unpinned $changed playlist(s)")
            }
        }
    }

    fun clonePlaylist(source: PlaylistEntity) = scope.launch(Dispatchers.IO) {
        val existingNames = db.playlists().allPlaylistsOnce().mapTo(HashSet()) { it.name.lowercase() }
        var copyName = "${source.name} (Copy)"
        var n = 2
        while (copyName.lowercase() in existingNames) {
            copyName = "${source.name} (Copy $n)"
            n++
        }
        val now = System.currentTimeMillis()
        val newId = db.playlists().create(PlaylistEntity(name = copyName, createdAtMs = now))
        val sourceTracks = db.playlists().tracksForPlaylist(source.id)
        if (sourceTracks.isNotEmpty()) {
            val clonedRows = sourceTracks.mapIndexed { idx, row ->
                PlaylistTrackEntity(
                    playlistId = newId,
                    trackId = row.trackId,
                    position = idx,
                    addedAtMs = now
                )
            }
            db.playlists().insertPlaylistTracks(clonedRows)
        }
        withContext(Dispatchers.Main) {
            onSnackbar("Cloned '${source.name}' → '$copyName' (${sourceTracks.size} tracks)")
        }
    }

    fun mergePlaylistInto(
        sourceId: Long,
        targetId: Long,
        sourceName: String,
        targetName: String
    ) = scope.launch(Dispatchers.IO) {
        if (sourceId == targetId) return@launch
        val sourceIds = db.playlists().trackIds(sourceId)
        val targetExisting = db.playlists().trackIds(targetId).toHashSet()
        val toAdd = sourceIds.filter { it !in targetExisting }.distinct()
        if (toAdd.isNotEmpty()) {
            val startPos = db.playlists().nextPos(targetId)
            val now = System.currentTimeMillis()
            val rows = toAdd.mapIndexed { idx, trackId ->
                PlaylistTrackEntity(
                    playlistId = targetId,
                    trackId = trackId,
                    position = startPos + idx,
                    addedAtMs = now
                )
            }
            db.playlists().insertPlaylistTracks(rows)
        }
        val skipped = (sourceIds.size - toAdd.size).coerceAtLeast(0)
        withContext(Dispatchers.Main) {
            val msg = when {
                toAdd.isEmpty() -> "All tracks from '$sourceName' are already in '$targetName'"
                skipped > 0 -> "Merged ${toAdd.size} track(s) into '$targetName' ($skipped duplicate(s) skipped)"
                else -> "Merged ${toAdd.size} track(s) from '$sourceName' into '$targetName'"
            }
            onSnackbar(msg)
        }
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: String) = scope.launch(Dispatchers.IO) {
        val next = db.playlists().nextPos(playlistId)
        db.playlists().addTrack(PlaylistTrackEntity(playlistId, trackId, next, System.currentTimeMillis()))
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: String) = scope.launch(Dispatchers.IO) {
        db.playlists().removeTrack(playlistId, trackId)
    }

    fun reorderPlaylistTracks(playlistId: Long, orderedIds: List<String>) = scope.launch(Dispatchers.IO) {
        db.playlists().reorderTracks(playlistId, orderedIds)
    }

    fun reorderPlaylistTracksWithUndo(
        playlistId: Long,
        previousIds: List<String>,
        newIds: List<String>,
        label: String
    ) = scope.launch(Dispatchers.IO) {
        db.playlists().reorderTracks(playlistId, newIds)
        withContext(Dispatchers.Main) {
            onSnackbarAction(
                SnackbarActionEvent(
                    message = label,
                    actionLabel = "Undo",
                    onAction = {
                        scope.launch(Dispatchers.IO) {
                            db.playlists().reorderTracks(playlistId, previousIds)
                        }
                    }
                )
            )
        }
    }

    fun addSelectedToPlaylist(playlistId: Long, ids: List<String>) = scope.launch(Dispatchers.IO) {
        if (ids.isEmpty()) return@launch
        ids.forEach { trackId ->
            val next = db.playlists().nextPos(playlistId)
            db.playlists().addTrack(PlaylistTrackEntity(playlistId, trackId, next, System.currentTimeMillis()))
        }
        withContext(Dispatchers.Main) {
            closeBatchAddToPlaylist()
            clearSelect()
            onSnackbar("Added ${ids.size} track(s) to playlist")
        }
    }

    fun saveQueueAsPlaylist(name: String) = scope.launch(Dispatchers.IO) {
        val clean = name.trim()
        val currentQueue = player.queue.value
        if (clean.isBlank() || currentQueue.isEmpty()) return@launch
        val now = System.currentTimeMillis()
        val playlistId = db.playlists().create(PlaylistEntity(name = clean, createdAtMs = now))
        currentQueue.forEachIndexed { idx, track ->
            db.playlists().addTrack(PlaylistTrackEntity(playlistId, track.id, idx, now))
        }
        withContext(Dispatchers.Main) { onSnackbar("Saved ${currentQueue.size} tracks as '$clean'") }
    }

    fun favoriteSelected() = scope.launch(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val favs = selected.value.map { FavoriteEntity(it, now) }
        db.favorites().addAll(favs)
        withContext(Dispatchers.Main) {
            onSnackbar("Added ${favs.size} track(s) to favourites")
            clearSelect()
        }
    }

    fun moveSelectedToRecycleBin() = scope.launch(Dispatchers.IO) {
        val ids = selected.value.toList()
        if (ids.isEmpty()) return@launch
        val now = System.currentTimeMillis()
        db.recycleBin().insertAll(ids.map { RecycleBinEntity(it, now) })
        onStatsDirty()
        withContext(Dispatchers.Main) {
            player.removeTrackIds(ids.toSet())
            clearSelect()
        }
        onSnackbarAction(
            SnackbarActionEvent(
                message = "Moved ${ids.size} song(s) to Recycle Bin",
                actionLabel = "Undo",
                onAction = {
                    scope.launch(Dispatchers.IO) {
                        db.recycleBin().removeByIds(ids)
                        onStatsDirty()
                    }
                }
            )
        )
    }

    fun exportLrcToUri(destUri: Uri, lines: List<LrcLine>) = scope.launch(Dispatchers.IO) {
        if (lines.isEmpty()) return@launch
        runCatching {
            val content = Lrc.serialize(lines)
            app.contentResolver.openOutputStream(destUri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: throw IllegalStateException("Cannot open destination document")
        }.onSuccess {
            withContext(Dispatchers.Main) { onSnackbar("Exported .lrc lyrics file") }
        }.onFailure { err ->
            withContext(Dispatchers.Main) { onSnackbar("Failed to export .lrc: ${err.message}") }
        }
    }

    fun exportLibraryCsv(destUri: Uri, ratings: Map<String, Int>) = scope.launch(Dispatchers.IO) {
        val snapshot = tracks.value
        runCatching {
            val content = buildLibraryCsv(snapshot, ratings)
            app.contentResolver.openOutputStream(destUri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: throw IllegalStateException("Cannot open destination document")
        }.onSuccess {
            withContext(Dispatchers.Main) { onSnackbar("Exported ${snapshot.size} tracks as CSV") }
        }.onFailure { err ->
            withContext(Dispatchers.Main) { onSnackbar("Failed to export CSV: ${err.message}") }
        }
    }

    fun exportLibraryM3u8(destUri: Uri) = scope.launch(Dispatchers.IO) {
        val snapshot = tracks.value
        runCatching {
            val content = buildLibraryM3u8(snapshot)
            app.contentResolver.openOutputStream(destUri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: throw IllegalStateException("Cannot open destination document")
        }.onSuccess {
            withContext(Dispatchers.Main) { onSnackbar("Exported ${snapshot.size} tracks as M3U8") }
        }.onFailure { err ->
            withContext(Dispatchers.Main) { onSnackbar("Failed to export M3U8: ${err.message}") }
        }
    }

    // Scan & Folder Exclusions
    fun scan() = scope.launch {
        BreadcrumbRecorder.record("Started library scan")
        scanWarningDismissed.value = false
        val minDur = settings.minDurationSec.first().coerceAtLeast(0) * 1000L
        val minSizeBytes = settings.minFileSizeKb.first().coerceAtLeast(0) * 1024L
        val excluded = settings.excludedFolders.first()
        scanner.scanMediaStore(minDur, excluded, minSizeBytes)
        val trees = settings.safTrees.first()
        trees.forEach { uriStr ->
            runCatching { scanner.scanSafTree(Uri.parse(uriStr), minDur, minSizeBytes) }.onFailure { err ->
                ErrorDispatcher.post(ErrorCategory.SCAN, "Folder Scan Failed", err.message ?: "Unable to scan linked music folder.", err.stackTraceToString())
            }
        }
        onStatsDirty()
    }

    fun addSafFolder(uri: Uri) = scope.launch {
        BreadcrumbRecorder.record("Linked SAF music folder")
        settings.addSafTree(uri.toString())
        scan()
    }

    fun excludeFolder(path: String) = scope.launch {
        if (path.isBlank()) return@launch
        settings.addExcludedFolders(setOf(path))
        onSnackbar("Excluded ${path.substringAfterLast('/')}")
        scan()
    }

    fun excludeFolders(paths: Collection<String>) = scope.launch {
        val clean = paths.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        if (clean.isEmpty()) return@launch
        settings.addExcludedFolders(clean)
        onSnackbar(if (clean.size == 1) "Excluded ${clean.first().substringAfterLast('/')}" else "Excluded ${clean.size} folders")
        scan()
    }

    fun unexcludeFolder(path: String) = scope.launch {
        settings.removeExcludedFolder(path)
        onSnackbar("Restored ${path.substringAfterLast('/')}")
        scan()
    }

    fun clearExcludedFolders() = scope.launch {
        settings.clearExcludedFolders()
        onSnackbar("Cleared excluded folders")
        scan()
    }

    fun togglePinnedFolder(path: String) = scope.launch {
        if (path.isBlank()) return@launch
        val wasPinned = path in pinnedFolders.value
        settings.togglePinnedFolder(path)
        val name = path.substringAfterLast('/').ifBlank { path }
        onSnackbar(if (wasPinned) "Unpinned $name" else "Pinned $name to top")
    }

    fun togglePinnedAlbum(albumName: String) = scope.launch {
        val key = albumName.trim().lowercase()
        if (key.isBlank()) return@launch
        val wasPinned = key in pinnedAlbums.value
        settings.togglePinnedAlbum(key)
        onSnackbar(if (wasPinned) "Unpinned album '$albumName'" else "Pinned album '$albumName'")
    }

    fun togglePinnedArtist(artistName: String) = scope.launch {
        val key = artistName.trim().lowercase()
        if (key.isBlank()) return@launch
        val wasPinned = key in pinnedArtists.value
        settings.togglePinnedArtist(key)
        onSnackbar(if (wasPinned) "Unpinned '$artistName'" else "Pinned '$artistName'")
    }

    fun togglePinnedPlaylist(playlist: PlaylistEntity) = scope.launch {
        val key = playlist.id.toString()
        val wasPinned = key in pinnedPlaylists.value
        settings.togglePinnedPlaylist(key)
        onSnackbar(if (wasPinned) "Unpinned '${playlist.name}'" else "Pinned '${playlist.name}' to top")
    }

    fun autoSeedSamplesIfEmpty() = scope.launch {
        val loaded = SampleMusicHelper.autoSeedIfEmpty(app, db)
        if (loaded.isNotEmpty()) {
            onStatsDirty()
        }
    }

    fun seedSampleTrack() = scope.launch {
        val loaded = SampleMusicHelper.installSampleTracks(app, db)
        onStatsDirty()
        onSnackbar("Loaded ${loaded.size} sample songs with synced lyrics & 3 playlists")
    }

    fun removeSampleTracks() = scope.launch {
        val sampleIds = SampleMusicHelper.SAMPLE_SPECS.map { it.id }.toSet()
        withContext(Dispatchers.Main) {
            player.removeTrackIds(sampleIds)
        }
        val removed = SampleMusicHelper.removeSampleTracks(app, db)
        onStatsDirty()
        onSnackbar(
            if (removed > 0) "Removed $removed sample song(s) & starter playlists"
            else "No sample songs to remove"
        )
    }
}
