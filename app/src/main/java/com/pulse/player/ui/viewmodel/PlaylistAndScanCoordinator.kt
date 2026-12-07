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

    fun renamePlaylist(id: Long, name: String) = scope.launch(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isNotBlank()) {
            db.playlists().rename(id, clean)
            withContext(Dispatchers.Main) { onSnackbar("Renamed playlist to '$clean'") }
        }
    }

    fun deletePlaylist(id: Long) = scope.launch(Dispatchers.IO) { db.playlists().delete(id) }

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

    fun seedSampleTrack() = scope.launch { SampleMusicHelper.installSampleTrack(app, db) }
}
