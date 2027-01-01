package com.pulse.player.ui.viewmodel

import android.net.Uri
import com.pulse.player.data.db.PulseDb
import com.pulse.player.data.db.TrackWithFav
import com.pulse.player.data.errorlog.BreadcrumbRecorder
import com.pulse.player.data.waveform.WaveformRepository
import com.pulse.player.library.FolderTreeBuilder
import com.pulse.player.playback.PlayerController
import com.pulse.player.playback.Track
import com.pulse.player.playback.toTrack
import com.pulse.player.system.LauncherShortcutAction
import com.pulse.player.ui.theme.immersive.QueueItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.random.Random

data class QueueDurationSummary(
    val count: Int = 0,
    val totalDurationMs: Long = 0L,
    val remainingFromCurrentMs: Long = 0L
)

class QueuePlaybackCoordinator(
    private val db: PulseDb,
    private val player: PlayerController,
    private val waveformRepository: WaveformRepository,
    private val tracks: StateFlow<List<Track>>,
    private val neverPlayed: StateFlow<List<Track>>,
    private val selected: StateFlow<Set<String>>,
    private val clearSelect: () -> Unit,
    private val splitMultiArtists: StateFlow<Boolean>,
    private val artistSplitExceptions: StateFlow<Set<String>>,
    private val folderTreeMode: StateFlow<Boolean>,
    private val scope: CoroutineScope,
    private val onSnackbar: (String) -> Unit,
    private val onSnackbarAction: (SnackbarActionEvent) -> Unit,
    private val onOpenNowPlaying: () -> Unit
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    val currentTrackWaveform: StateFlow<Pair<String, FloatArray>?> = combine(
        player.state.map { it.mediaId to it.artworkUri }.distinctUntilChanged(),
        player.queue,
        tracks
    ) { (mediaId, artUri), queueList, allTracks ->
        val id = mediaId ?: return@combine null
        val uri = allTracks.firstOrNull { it.id == id }?.uri
            ?: queueList.firstOrNull { it.id == id }?.uri
            ?: artUri
            ?: return@combine null
        id to uri
    }.distinctUntilChanged()
        .transformLatest { target ->
            emit(null)
            if (target != null) {
                val peaks = waveformRepository.getOrExtract(target.first, target.second)
                if (peaks != null) {
                    emit(target.first to peaks)
                }
            }
        }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), null)

    val queueItems: StateFlow<List<QueueItem>> = player.queue.map { list ->
        list.map {
            QueueItem(
                mediaId = it.id,
                title = it.title,
                artist = it.artist,
                artUri = it.uri,
                durationMs = it.durationMs
            )
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Single fallback track so QueueSheet never collects the full library list. */
    val fallbackSeedTrack: StateFlow<Track?> = tracks
        .map { it.firstOrNull() }
        .distinctUntilChanged()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), null)

    /** Total queue duration and remaining duration starting from the active index. */
    val queueDurationSummary: StateFlow<QueueDurationSummary> = combine(
        player.queue,
        player.state.map { it.index }.distinctUntilChanged()
    ) { queueList, currentIdx ->
        var total = 0L
        var remaining = 0L
        for (i in queueList.indices) {
            val dur = queueList[i].durationMs.coerceAtLeast(0L)
            total += dur
            if (i >= currentIdx) remaining += dur
        }
        QueueDurationSummary(
            count = queueList.size,
            totalDurationMs = total,
            remainingFromCurrentMs = remaining
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), QueueDurationSummary())

    /** Narrow single-track lookup so LyricsView does not recompose on unrelated library edits. */
    fun observeTrackById(id: String?): Flow<Track?> {
        if (id.isNullOrBlank()) return flowOf(null)
        return tracks
            .map { list -> list.firstOrNull { it.id == id } }
            .distinctUntilChanged()
    }

    fun playAt(i: Int) = player.playAt(i)
    fun removeAt(i: Int) = player.removeAt(i)
    fun toggleShuffle() = player.toggleShuffle()
    fun cycleRepeat() = player.cycleRepeat()
    fun retry() = player.retry()
    fun skip() = player.skip()

    fun playQueue(list: List<Track>, startIndex: Int, shuffle: Boolean = false) {
        BreadcrumbRecorder.record(if (shuffle) "Started shuffled queue playback" else "Started queue playback")
        player.playQueue(list, startIndex, shuffle)
    }

    fun playNext(t: Track) { player.playNext(t) }
    fun addToQueue(t: Track) { player.addToQueue(t) }

    fun playExternal(uri: Uri) {
        BreadcrumbRecorder.record("Opened external audio item")
        player.playExternal(uri)
        onOpenNowPlaying()
    }

    fun playTrackById(id: String) = scope.launch(Dispatchers.IO) {
        val entity = db.tracks().byId(id) ?: return@launch
        val isFav = db.favorites().isFavorite(id)
        val track = TrackWithFav(entity, isFav).toTrack()
        withContext(Dispatchers.Main) {
            player.playTrack(track)
            onOpenNowPlaying()
        }
    }

    fun playTrackByIdAt(id: String, positionMs: Long) = scope.launch(Dispatchers.IO) {
        val entity = db.tracks().byId(id) ?: return@launch
        val isFav = db.favorites().isFavorite(id)
        val track = TrackWithFav(entity, isFav).toTrack()
        withContext(Dispatchers.Main) {
            player.playTrack(track)
            if (positionMs > 0L) player.seekTo(positionMs)
            onOpenNowPlaying()
        }
    }

    fun removeFromQueueWithUndo(index: Int) {
        val removed = player.removeFromQueueWithUndo(index) ?: return
        onSnackbarAction(
            SnackbarActionEvent(
                message = "Removed '${removed.title}' from queue",
                actionLabel = "Undo",
                onAction = { player.insertTrackAt(index, removed) }
            )
        )
    }

    fun clearQueueWithUndo() {
        val snapshot = player.queue.value.toList()
        if (snapshot.isEmpty()) return
        val savedIndex = player.state.value.index.coerceIn(0, snapshot.lastIndex)
        player.clearQueue()
        onSnackbarAction(
            SnackbarActionEvent(
                message = "Cleared ${snapshot.size} track(s) from queue",
                actionLabel = "Undo",
                onAction = { player.playQueue(snapshot, savedIndex, shuffle = false) }
            )
        )
    }

    fun moveQueueItemToNext(index: Int) {
        val list = player.queue.value
        if (index !in list.indices) return
        val currentIdx = player.state.value.index.coerceIn(0, list.lastIndex)
        val target = if (index < currentIdx) currentIdx else (currentIdx + 1).coerceAtMost(list.lastIndex)
        if (index == target) return
        player.moveInQueue(index, target)
        onSnackbar("Moved '${list[index].title}' to Play Next")
    }

    fun shuffleUpcomingQueue() {
        val count = player.shuffleUpcoming()
        onSnackbar(if (count > 0) "Shuffled $count upcoming tracks" else "Need more upcoming tracks to shuffle")
    }

    fun reverseUpcomingQueueWithUndo() {
        val snapshot = player.queue.value.toList()
        if (snapshot.isEmpty()) return
        val curIdx = player.state.value.index.coerceIn(0, snapshot.lastIndex)
        val prevUpcoming = if (curIdx < snapshot.lastIndex) snapshot.subList(curIdx + 1, snapshot.size).toList() else emptyList()
        val reversed = com.pulse.player.ui.util.QueueEditHelpers.reverseUpcoming(snapshot, curIdx)
        if (reversed.isEmpty()) {
            onSnackbar("Need at least 2 upcoming tracks to reverse")
            return
        }
        if (player.replaceUpcoming(reversed)) {
            onSnackbarAction(
                SnackbarActionEvent(
                    message = "Reversed ${reversed.size} upcoming tracks",
                    actionLabel = "Undo",
                    onAction = { player.replaceUpcoming(prevUpcoming) }
                )
            )
        }
    }

    fun deduplicateUpcomingQueueWithUndo() {
        val snapshot = player.queue.value.toList()
        if (snapshot.isEmpty()) return
        val curIdx = player.state.value.index.coerceIn(0, snapshot.lastIndex)
        val prevUpcoming = if (curIdx < snapshot.lastIndex) snapshot.subList(curIdx + 1, snapshot.size).toList() else emptyList()
        val (cleaned, removedCount) = com.pulse.player.ui.util.QueueEditHelpers.deduplicateUpcoming(snapshot, curIdx)
        if (removedCount <= 0) {
            onSnackbar("No duplicate tracks in upcoming queue")
            return
        }
        if (player.replaceUpcoming(cleaned)) {
            onSnackbarAction(
                SnackbarActionEvent(
                    message = "Removed $removedCount duplicate track(s)",
                    actionLabel = "Undo",
                    onAction = { player.replaceUpcoming(prevUpcoming) }
                )
            )
        }
    }

    fun queueSuggestedNext(track: Track) {
        player.playNext(track)
        onSnackbarAction(
            SnackbarActionEvent(
                message = "Added '${track.title}' up next",
                actionLabel = "Undo",
                onAction = {
                    val idx = player.queue.value.indexOfFirst { it.id == track.id }
                    if (idx >= 0) player.removeFromQueueWithUndo(idx)
                }
            )
        )
    }

    fun shuffleSurpriseMix() {
        val unplayed = neverPlayed.value
        val source = when {
            unplayed.size >= 8 -> unplayed
            else -> tracks.value
        }
        if (source.isEmpty()) {
            onSnackbar("Add music to your library first")
            return
        }
        val mix = source.shuffled(Random(System.currentTimeMillis())).take(30)
        player.playQueue(mix, 0, shuffle = false)
        val label = if (source === unplayed) "Fresh Discovery Mix" else "Surprise Mix"
        onSnackbar("Playing $label (${mix.size} songs)")
    }

    fun playAlbum(albumName: String, shuffle: Boolean = false) {
        val list = LibraryBrowserCoordinator.tracksForAlbum(tracks.value, albumName)
        if (list.isNotEmpty()) player.playQueue(list, 0, shuffle)
    }

    fun queueAlbumNext(albumName: String) {
        val list = LibraryBrowserCoordinator.tracksForAlbum(tracks.value, albumName)
        list.asReversed().forEach { player.playNext(it) }
        if (list.isNotEmpty()) onSnackbar("Queued ${list.size} tracks from $albumName")
    }

    fun playArtist(artistName: String, shuffle: Boolean = false) {
        val list = LibraryBrowserCoordinator.tracksForArtist(
            tracks = tracks.value,
            artistName = artistName,
            splitEnabled = splitMultiArtists.value,
            userExceptions = artistSplitExceptions.value
        )
        if (list.isNotEmpty()) player.playQueue(list, 0, shuffle)
    }

    fun queueArtistNext(artistName: String) {
        val list = LibraryBrowserCoordinator.tracksForArtist(
            tracks = tracks.value,
            artistName = artistName,
            splitEnabled = splitMultiArtists.value,
            userExceptions = artistSplitExceptions.value
        )
        list.asReversed().forEach { player.playNext(it) }
        if (list.isNotEmpty()) onSnackbar("Queued ${list.size} tracks by $artistName")
    }

    fun playFolder(folderPath: String, shuffle: Boolean = false, recursive: Boolean = folderTreeMode.value) {
        val list = FolderTreeBuilder.tracksUnderFolder(tracks.value, folderPath, recursive = recursive)
        if (list.isNotEmpty()) player.playQueue(list, 0, shuffle)
    }

    fun queueFolderNext(folderPath: String, recursive: Boolean = folderTreeMode.value) {
        val list = FolderTreeBuilder.tracksUnderFolder(tracks.value, folderPath, recursive = recursive)
        list.asReversed().forEach { player.playNext(it) }
        if (list.isNotEmpty()) onSnackbar("Queued ${list.size} tracks from folder")
    }

    fun playSelectedNext() {
        val sel = selected.value
        val items = tracks.value.filter { it.id in sel }
        items.asReversed().forEach { player.playNext(it) }
        onSnackbar("Queued ${items.size} selected track(s) next")
        clearSelect()
    }

    fun playSelectedNow() {
        val sel = selected.value
        val items = tracks.value.filter { it.id in sel }
        if (items.isNotEmpty()) {
            player.playQueue(items, 0, shuffle = false)
            onSnackbar("Playing ${items.size} selected track(s)")
        }
        clearSelect()
    }

    fun currentPlayingTrack(): Track? {
        val curId = player.state.value.mediaId ?: return null
        return tracks.value.firstOrNull { it.id == curId }
    }

    fun shuffleAll() {
        val list = tracks.value
        if (list.isEmpty()) {
            onSnackbar("No songs in library to shuffle")
            return
        }
        player.playQueue(list.shuffled(Random(System.currentTimeMillis())), 0)
    }

    fun shuffleFavorites() {
        val list = tracks.value.filter { it.isFavorite }
        if (list.isEmpty()) {
            onSnackbar("No favourites yet")
            return
        }
        player.playQueue(list.shuffled(Random(System.currentTimeMillis())), 0)
    }

    fun shuffleUnplayed() {
        val list = neverPlayed.value
        if (list.isEmpty()) {
            onSnackbar("All library tracks have been played!")
            return
        }
        player.playQueue(list.shuffled(Random(System.currentTimeMillis())), 0)
    }

    fun shuffleRecentlyAdded() {
        val list = tracks.value.sortedByDescending { it.dateAddedMs }.take(50)
        if (list.isEmpty()) {
            onSnackbar("No recently added songs")
            return
        }
        player.playQueue(list.shuffled(Random(System.currentTimeMillis())), 0)
    }

    fun handleShortcutAction(
        action: LauncherShortcutAction,
        onNavigateSearch: () -> Unit,
        onOpenSleepTimer: () -> Unit = {},
        onNavigateEqualizer: () -> Unit = {},
        onNavigateToday: () -> Unit = {}
    ) {
        when (action) {
            LauncherShortcutAction.OPEN_SEARCH -> onNavigateSearch()
            LauncherShortcutAction.OPEN_SLEEP_TIMER -> onOpenSleepTimer()
            LauncherShortcutAction.OPEN_EQUALIZER -> onNavigateEqualizer()
            LauncherShortcutAction.OPEN_TODAY -> onNavigateToday()
            LauncherShortcutAction.SHUFFLE_ALL -> scope.launch {
                val ready = tracks.value.ifEmpty {
                    withTimeoutOrNull(4_000L) { tracks.first { it.isNotEmpty() } } ?: emptyList()
                }
                if (ready.isNotEmpty()) {
                    player.playQueue(ready.shuffled(Random(System.currentTimeMillis())), 0)
                    onOpenNowPlaying()
                } else {
                    onSnackbar("No songs in library to shuffle")
                }
            }
            LauncherShortcutAction.SHUFFLE_FAVORITES -> scope.launch {
                val ready = tracks.value.ifEmpty {
                    withTimeoutOrNull(4_000L) { tracks.first { it.isNotEmpty() } } ?: emptyList()
                }
                val favs = ready.filter { it.isFavorite }
                if (favs.isNotEmpty()) {
                    player.playQueue(favs.shuffled(Random(System.currentTimeMillis())), 0)
                    onOpenNowPlaying()
                } else {
                    onSnackbar("No favourites yet")
                }
            }
            LauncherShortcutAction.SHUFFLE_RECENT -> scope.launch {
                val ready = tracks.value.ifEmpty {
                    withTimeoutOrNull(4_000L) { tracks.first { it.isNotEmpty() } } ?: emptyList()
                }
                val recentMix = ready.sortedByDescending { it.dateAddedMs }.take(50)
                if (recentMix.isNotEmpty()) {
                    player.playQueue(recentMix.shuffled(Random(System.currentTimeMillis())), 0)
                    onOpenNowPlaying()
                } else {
                    onSnackbar("No recent songs in library yet")
                }
            }
            LauncherShortcutAction.RESUME_QUEUE,
            LauncherShortcutAction.TILE_TOGGLE_PLAY -> scope.launch {
                val hasQueue = player.queue.value.isNotEmpty() ||
                    (withTimeoutOrNull(2_000L) { player.queue.first { it.isNotEmpty() } }?.isNotEmpty() == true)
                if (hasQueue) {
                    if (!player.state.value.isPlaying) player.togglePlay()
                    if (action == LauncherShortcutAction.RESUME_QUEUE) onOpenNowPlaying()
                } else {
                    val ready = tracks.value.ifEmpty {
                        withTimeoutOrNull(3_000L) { tracks.first { it.isNotEmpty() } } ?: emptyList()
                    }
                    if (ready.isNotEmpty()) {
                        player.playQueue(ready.shuffled(Random(System.currentTimeMillis())), 0)
                        onOpenNowPlaying()
                    }
                }
            }
        }
    }
}
