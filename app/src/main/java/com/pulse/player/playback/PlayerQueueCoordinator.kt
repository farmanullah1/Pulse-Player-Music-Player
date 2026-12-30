package com.pulse.player.playback

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import com.pulse.player.ui.util.smartShuffleTracks
import kotlin.random.Random

@OptIn(UnstableApi::class)
internal class PlayerQueueCoordinator(
    private val scope: CoroutineScope,
    private val stateFlow: MutableStateFlow<PlaybackUiState>,
    private val controllerProvider: () -> MediaController?,
    private val scheduleSnapshotSave: () -> Unit,
    private val updateTicker: (Boolean) -> Unit,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    private var queueLoadJob: Job? = null
    private var queueRebuildJob: Job? = null
    var isChunkingQueue: Boolean = false
        private set

    private sealed interface PendingQueueOp {
        data class Single(val item: MediaItem) : PendingQueueOp
        data class Queue(
            val items: List<MediaItem>,
            val startIndex: Int,
            val startPosMs: Long,
            val playWhenReady: Boolean
        ) : PendingQueueOp
    }

    @Volatile
    private var pendingOp: PendingQueueOp? = null

    private var queueModel = QueueModel(emptyList(), null)
    private val itemCache = mutableMapOf<String, MediaItem>()
    private val trackLookup = mutableMapOf<String, Track>()

    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    val queue = _queue.asStateFlow()

    private val _smartShuffleEnabled = MutableStateFlow(true)
    val smartShuffleEnabled = _smartShuffleEnabled.asStateFlow()

    fun setSmartShuffleEnabled(enabled: Boolean) {
        _smartShuffleEnabled.value = enabled
    }

    val isShuffleEnabled: Boolean
        get() = queueModel.shuffleEnabled

    fun cancelJobs() {
        queueLoadJob?.cancel()
        queueRebuildJob?.cancel()
    }

    fun hasPendingOp(): Boolean = pendingOp != null

    fun flushPending(c: MediaController): Boolean {
        val op = pendingOp ?: return false
        pendingOp = null
        when (op) {
            is PendingQueueOp.Single -> {
                c.setMediaItem(op.item)
                c.prepare()
                c.play()
                updateTicker(true)
            }
            is PendingQueueOp.Queue -> {
                if (op.items.isNotEmpty()) {
                    applyItemsToController(c, op.items, op.startIndex, op.startPosMs, op.playWhenReady)
                }
            }
        }
        return true
    }

    private fun applyItemsToController(
        c: MediaController,
        items: List<MediaItem>,
        startIndex: Int,
        startPosMs: Long,
        playWhenReady: Boolean
    ) {
        if (items.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, items.lastIndex)
        if (items.size <= 400) {
            c.setMediaItems(items, safeIdx, startPosMs)
            c.prepare()
            if (playWhenReady) c.play() else c.pause()
        } else {
            queueLoadJob?.cancel()
            isChunkingQueue = true
            queueLoadJob = scope.launch {
                try {
                    c.setMediaItems(listOf(items[safeIdx]), 0, startPosMs)
                    c.prepare()
                    if (playWhenReady) c.play() else c.pause()
                    var insertPos = 0
                    for (chunk in items.subList(0, safeIdx).chunked(250)) {
                        ensureActive()
                        if (controllerProvider() !== c || !c.isConnected) break
                        c.addMediaItems(insertPos, chunk)
                        insertPos += chunk.size
                        yield()
                    }
                    for (chunk in items.subList(safeIdx + 1, items.size).chunked(250)) {
                        ensureActive()
                        if (controllerProvider() !== c || !c.isConnected) break
                        c.addMediaItems(chunk)
                        yield()
                    }
                } finally {
                    isChunkingQueue = false
                }
            }
        }
        if (playWhenReady) updateTicker(true)
    }

    fun cachedTrack(id: String?): Track? = id?.let { trackLookup[it] }

    fun durationFallback(id: String?): Long = cachedTrack(id)?.durationMs ?: 0L

    fun onMediaItemTransition(newId: String?) {
        if (newId != null && newId != queueModel.currentId) {
            val active = queueModel.active
            if (newId in active) {
                if (queueModel.shuffleEnabled) {
                    queueModel.enableShuffleFrom(queueModel.shuffled, queueModel.seed, newId)
                } else {
                    queueModel = QueueModel(queueModel.original, newId)
                }
            }
        }
    }

    fun syncQueueFromPlayer(c: Player) {
        val count = c.mediaItemCount
        if (count == 0) {
            queueRebuildJob?.cancel()
            _queue.value = emptyList()
            return
        }
        val items = ArrayList<MediaItem>(count)
        for (i in 0 until count) {
            items += c.getMediaItemAt(i)
        }
        val lookupSnapshot = trackLookup.toMap()
        queueRebuildJob?.cancel()
        queueRebuildJob = scope.launch {
            val rebuilt = withContext(computeDispatcher) {
                items.map { m ->
                    val cached = lookupSnapshot[m.mediaId]
                    cached ?: Track(
                        id = m.mediaId,
                        uri = m.localConfiguration?.uri?.toString().orEmpty(),
                        title = m.mediaMetadata.title?.toString().orEmpty(),
                        artist = m.mediaMetadata.artist?.toString().orEmpty(),
                        album = m.mediaMetadata.albumTitle?.toString().orEmpty(),
                        durationMs = 0L,
                        isFavorite = false
                    )
                }
            }
            _queue.value = rebuilt
        }
    }

    private fun Track.toItem(): MediaItem = MediaItem.Builder()
        .setMediaId(id)
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(uri.takeIf { it.isNotBlank() }?.let(Uri::parse))
                .build()
        )
        .build()

    fun playTrack(t: Track) {
        val item = t.toItem()
        itemCache[t.id] = item
        trackLookup[t.id] = t
        queueModel = QueueModel(listOf(t.id), t.id)
        _queue.value = listOf(t)
        stateFlow.update {
            it.copy(
                mediaId = t.id,
                title = t.title,
                artist = t.artist,
                album = t.album,
                artworkUri = t.uri,
                positionMs = 0L,
                durationMs = t.durationMs,
                bufferedMs = 0L,
                isPrepared = false,
                isEnded = false,
                index = 0,
                queueSize = 1,
                shuffle = false
            )
        }
        val c = controllerProvider()
        if (c != null) {
            pendingOp = null
            c.setMediaItem(item)
            c.prepare()
            c.play()
            updateTicker(true)
        } else {
            pendingOp = PendingQueueOp.Single(item)
        }
        scheduleSnapshotSave()
    }

    fun playQueue(tracks: List<Track>, startIdx: Int = 0, shuffle: Boolean = false) {
        if (tracks.isEmpty()) return
        queueLoadJob?.cancel()
        queueRebuildJob?.cancel()
        val snapshot = tracks.toList()
        queueLoadJob = scope.launch {
            val prepared = withContext(computeDispatcher) {
                val builtMap = HashMap<String, MediaItem>(snapshot.size)
                val trackMap = HashMap<String, Track>(snapshot.size)
                val ids = ArrayList<String>(snapshot.size)
                for (t in snapshot) {
                    ensureActive()
                    if (t.id !in builtMap) {
                        builtMap[t.id] = t.toItem()
                        trackMap[t.id] = t
                        ids += t.id
                    }
                }
                val startId = ids.getOrNull(startIdx) ?: ids.firstOrNull()
                val model = QueueModel(ids, startId)
                if (shuffle) {
                    val seed = Random.nextLong()
                    if (_smartShuffleEnabled.value) {
                        val orderedTracks = ids.mapNotNull { trackMap[it] }
                        val smartIds = smartShuffleTracks(orderedTracks, anchorId = startId, seed = seed).map { it.id }
                        model.enableShuffleFrom(smartIds, seed, startId)
                    } else {
                        model.enableShuffle(seed)
                    }
                }
                val activeIds = model.active
                val items = activeIds.mapNotNull { builtMap[it] }
                val activeTracks = activeIds.mapNotNull { trackMap[it] }
                val activeIndex = activeIds.indexOf(startId).coerceAtLeast(0)
                Triple(model, Pair(builtMap, trackMap), Triple(items, activeTracks, activeIndex))
            }
            val (model, maps, payload) = prepared
            val (builtMap, trackMap) = maps
            val (items, activeTracks, activeIndex) = payload
            itemCache.putAll(builtMap)
            trackLookup.putAll(trackMap)
            queueModel = model
            _queue.value = activeTracks
            val safeIndex = if (activeTracks.isEmpty()) 0 else activeIndex.coerceIn(0, activeTracks.lastIndex)
            val initialTrack = activeTracks.getOrNull(safeIndex)
            val isTrackChanging = initialTrack?.id != null && initialTrack.id != stateFlow.value.mediaId
            stateFlow.update {
                it.copy(
                    mediaId = initialTrack?.id ?: it.mediaId,
                    title = initialTrack?.title ?: it.title,
                    artist = initialTrack?.artist ?: it.artist,
                    album = initialTrack?.album ?: it.album,
                    artworkUri = initialTrack?.uri ?: it.artworkUri,
                    positionMs = if (isTrackChanging) 0L else it.positionMs,
                    durationMs = initialTrack?.durationMs ?: it.durationMs,
                    bufferedMs = if (isTrackChanging) 0L else it.bufferedMs,
                    isPrepared = if (isTrackChanging) false else it.isPrepared,
                    isEnded = if (isTrackChanging) false else it.isEnded,
                    index = safeIndex,
                    queueSize = activeTracks.size,
                    shuffle = model.shuffleEnabled
                )
            }
            val c = controllerProvider()
            if (c != null && items.isNotEmpty()) {
                pendingOp = null
                val itemSafeIndex = activeIndex.coerceIn(0, items.lastIndex)
                if (items.size <= 400) {
                    c.setMediaItems(items, itemSafeIndex, 0L)
                    c.prepare()
                    c.play()
                } else {
                    isChunkingQueue = true
                    try {
                        c.setMediaItems(listOf(items[itemSafeIndex]), 0, 0L)
                        c.prepare()
                        c.play()
                        var insertPos = 0
                        for (chunk in items.subList(0, itemSafeIndex).chunked(250)) {
                            ensureActive()
                            if (controllerProvider() !== c || !c.isConnected) break
                            c.addMediaItems(insertPos, chunk)
                            insertPos += chunk.size
                            yield()
                        }
                        for (chunk in items.subList(itemSafeIndex + 1, items.size).chunked(250)) {
                            ensureActive()
                            if (controllerProvider() !== c || !c.isConnected) break
                            c.addMediaItems(chunk)
                            yield()
                        }
                    } finally {
                        isChunkingQueue = false
                    }
                }
                updateTicker(true)
            } else if (items.isNotEmpty()) {
                pendingOp = PendingQueueOp.Queue(
                    items = items,
                    startIndex = activeIndex.coerceIn(0, items.lastIndex),
                    startPosMs = 0L,
                    playWhenReady = true
                )
            }
            scheduleSnapshotSave()
        }
    }

    fun toggleShuffle() {
        val c = controllerProvider() ?: return
        val curId = queueModel.currentId ?: c.currentMediaItem?.mediaId ?: return
        if (queueModel.shuffleEnabled) {
            queueModel.disableShuffle()
        } else {
            val seed = Random.nextLong()
            if (_smartShuffleEnabled.value) {
                val tracks = queueModel.original.mapNotNull { trackLookup[it] }
                if (tracks.size == queueModel.original.size) {
                    val smartIds = smartShuffleTracks(tracks, anchorId = curId, seed = seed).map { it.id }
                    queueModel.enableShuffleFrom(smartIds, seed, curId)
                } else {
                    queueModel.enableShuffle(seed)
                }
            } else {
                queueModel.enableShuffle(seed)
            }
        }
        val order = queueModel.active.mapNotNull { itemCache[it] }
        if (order.isNotEmpty()) {
            c.reorderAroundCurrent(order, curId)
        }
        val activeTracks = queueModel.active.mapNotNull { trackLookup[it] }
        if (activeTracks.isNotEmpty()) {
            _queue.value = activeTracks
        }
        val nextIndex = queueModel.active.indexOf(curId).takeIf { it >= 0 }
        stateFlow.update {
            it.copy(
                shuffle = queueModel.shuffleEnabled,
                index = nextIndex ?: it.index,
                queueSize = activeTracks.size.takeIf { sz -> sz > 0 } ?: it.queueSize
            )
        }
        scheduleSnapshotSave()
    }

    fun playNext(t: Track) {
        itemCache[t.id] = t.toItem()
        trackLookup[t.id] = t
        queueModel.playNext(t.id)
        val activeTracks = queueModel.active.mapNotNull { trackLookup[it] }
        if (activeTracks.isNotEmpty()) {
            _queue.value = activeTracks
        }
        val c = controllerProvider()
        val curId = queueModel.currentId ?: c?.currentMediaItem?.mediaId
        val nextIndex = curId?.let { queueModel.active.indexOf(it) }?.takeIf { it >= 0 }
        stateFlow.update {
            it.copy(
                index = nextIndex ?: it.index,
                queueSize = activeTracks.size.takeIf { sz -> sz > 0 } ?: it.queueSize
            )
        }
        if (c != null) {
            if (curId != null) {
                val order = queueModel.active.mapNotNull { itemCache[it] }
                if (order.isNotEmpty()) {
                    c.reorderAroundCurrent(order, curId)
                }
            } else {
                c.setMediaItems(queueModel.active.mapNotNull { itemCache[it] })
                c.prepare()
            }
        }
        scheduleSnapshotSave()
    }

    fun addToQueue(t: Track): Boolean {
        val added = queueModel.append(t.id)
        if (!added) {
            stateFlow.update { it.copy(queueNotice = "'${t.title}' is already in the queue") }
            return false
        }
        itemCache[t.id] = t.toItem()
        trackLookup[t.id] = t
        val activeTracks = queueModel.active.mapNotNull { trackLookup[it] }
        if (activeTracks.isNotEmpty()) {
            _queue.value = activeTracks
        }
        stateFlow.update {
            it.copy(queueSize = activeTracks.size.takeIf { sz -> sz > 0 } ?: it.queueSize)
        }
        controllerProvider()?.addMediaItem(t.toItem())
        scheduleSnapshotSave()
        return true
    }

    fun removeFromQueueWithUndo(i: Int): Track? {
        val active = queueModel.active
        val id = active.getOrNull(i) ?: return null
        val removedTrack = _queue.value.getOrNull(i) ?: trackLookup[id]
        queueModel.remove(id)
        controllerProvider()?.let { c ->
            if (i in 0 until c.mediaItemCount) {
                c.removeMediaItem(i)
            }
        }
        _queue.update { cur ->
            if (i in cur.indices) cur.toMutableList().apply { removeAt(i) } else cur
        }
        scheduleSnapshotSave()
        return removedTrack
    }

    fun insertTrackAt(index: Int, track: Track) {
        itemCache[track.id] = track.toItem()
        trackLookup[track.id] = track
        val currentQueue = _queue.value
        val clamped = index.coerceIn(0, currentQueue.size)
        val newList = currentQueue.toMutableList().apply {
            if (none { it.id == track.id }) add(clamped, track)
        }
        val curId = queueModel.currentId ?: stateFlow.value.mediaId
        queueModel = QueueModel(newList.map { it.id }, curId)
        _queue.value = newList
        controllerProvider()?.let { c ->
            val safeIdx = clamped.coerceIn(0, c.mediaItemCount)
            c.addMediaItem(safeIdx, track.toItem())
        }
        scheduleSnapshotSave()
    }

    fun moveInQueue(from: Int, to: Int) {
        val current = _queue.value
        if (from == to || from !in current.indices || to !in current.indices) return
        queueModel.move(from, to)
        _queue.update { list ->
            if (from in list.indices && to in list.indices) {
                list.toMutableList().apply {
                    val moved = removeAt(from)
                    add(to, moved)
                }
            } else list
        }
        controllerProvider()?.let { c ->
            if (from in 0 until c.mediaItemCount && to in 0 until c.mediaItemCount) {
                c.moveMediaItem(from, to)
            }
        }
        scheduleSnapshotSave()
    }

    fun shuffleUpcoming(): Int {
        val current = _queue.value
        val curIdx = stateFlow.value.index.coerceIn(0, (current.lastIndex).coerceAtLeast(0))
        if (current.size - curIdx <= 2) return 0
        val head = current.subList(0, curIdx + 1)
        val rawTail = current.subList(curIdx + 1, current.size)
        val seed = System.currentTimeMillis()
        val tail = if (_smartShuffleEnabled.value) {
            val currentArtist = current.getOrNull(curIdx)?.artist.orEmpty().trim().lowercase()
            val smart = smartShuffleTracks(rawTail, anchorId = null, seed = seed)
            // If first upcoming track shares current track's artist, swap with first different artist
            if (currentArtist.isNotEmpty() && smart.size > 1 && smart.first().artist.trim().lowercase() == currentArtist) {
                val altIdx = smart.indexOfFirst { it.artist.trim().lowercase() != currentArtist }
                if (altIdx > 0) {
                    smart.toMutableList().apply {
                        val tmp = this[0]
                        this[0] = this[altIdx]
                        this[altIdx] = tmp
                    }
                } else smart
            } else smart
        } else {
            rawTail.shuffled(Random(seed))
        }
        val reordered = head + tail
        val curId = queueModel.currentId ?: reordered.getOrNull(curIdx)?.id
        queueModel = QueueModel(reordered.map { it.id }, curId)
        _queue.value = reordered
        controllerProvider()?.let { c ->
            val tailItems = tail.map { it.toItem() }
            if (curIdx + 1 < c.mediaItemCount) {
                c.replaceMediaItems(curIdx + 1, c.mediaItemCount, tailItems)
            }
        }
        scheduleSnapshotSave()
        return tail.size
    }

    fun replaceUpcoming(orderedUpcoming: List<Track>): Boolean {
        val current = _queue.value
        val curIdx = stateFlow.value.index.coerceIn(0, (current.lastIndex).coerceAtLeast(0))
        if (current.size - curIdx <= 1) return false
        val head = current.subList(0, curIdx + 1)
        val reordered = head + orderedUpcoming
        val curId = queueModel.currentId ?: reordered.getOrNull(curIdx)?.id
        queueModel = QueueModel(reordered.map { it.id }, curId)
        _queue.value = reordered
        controllerProvider()?.let { c ->
            val tailItems = orderedUpcoming.map { it.toItem() }
            if (curIdx + 1 < c.mediaItemCount) {
                c.replaceMediaItems(curIdx + 1, c.mediaItemCount, tailItems)
            }
        }
        scheduleSnapshotSave()
        return true
    }

    fun clearQueue() {
        queueModel = QueueModel(emptyList(), null)
        itemCache.clear()
        _queue.value = emptyList()
        controllerProvider()?.clearMediaItems()
        scheduleSnapshotSave()
    }

    fun removeTrackIds(ids: Set<String>) {
        if (ids.isEmpty()) return
        val current = _queue.value
        val curMediaId = stateFlow.value.mediaId
        val remaining = current.filterNot { it.id in ids }
        ids.forEach {
            queueModel.remove(it)
            itemCache.remove(it)
        }
        val c = controllerProvider()
        if (remaining.isEmpty()) {
            _queue.value = emptyList()
            queueModel = QueueModel(emptyList(), null)
            c?.pause()
            c?.clearMediaItems()
            stateFlow.update {
                it.copy(
                    mediaId = null,
                    title = "",
                    artist = "",
                    album = "",
                    artworkUri = null,
                    isPlaying = false,
                    playWhenReady = false,
                    positionMs = 0L,
                    durationMs = 0L,
                    bufferedMs = 0L,
                    isPrepared = false,
                    isEnded = false,
                    canSeek = false,
                    index = -1,
                    queueSize = 0
                )
            }
        } else if (remaining.size != current.size || curMediaId in ids) {
            _queue.value = remaining
            if (c != null) {
                for (i in (c.mediaItemCount - 1) downTo 0) {
                    val mid = c.getMediaItemAt(i).mediaId
                    if (mid in ids) {
                        c.removeMediaItem(i)
                    }
                }
            }
            val nextId = queueModel.currentId ?: remaining.first().id
            val nextIndex = remaining.indexOfFirst { it.id == nextId }.coerceAtLeast(0)
            val nextTrack = remaining[nextIndex]
            stateFlow.update {
                if (curMediaId in ids) {
                    it.copy(
                        mediaId = nextTrack.id,
                        title = nextTrack.title,
                        artist = nextTrack.artist,
                        album = nextTrack.album,
                        artworkUri = nextTrack.uri,
                        durationMs = nextTrack.durationMs,
                        index = nextIndex,
                        queueSize = remaining.size
                    )
                } else {
                    it.copy(
                        index = nextIndex,
                        queueSize = remaining.size
                    )
                }
            }
        }
        scheduleSnapshotSave()
    }

    fun takeQueueSnapshot(): QueueSnapshot? = controllerProvider()?.let { c ->
        if (queueModel.original.isEmpty()) return null
        QueueSnapshot(
            original = queueModel.original,
            shuffled = queueModel.shuffled,
            currentId = queueModel.currentId ?: c.currentMediaItem?.mediaId,
            positionMs = c.currentPosition,
            repeat = c.repeatMode,
            shuffleEnabled = queueModel.shuffleEnabled,
            seed = queueModel.seed,
            savedAtMs = System.currentTimeMillis()
        )
    }

    fun snapshot(): Triple<List<String>, Int, Long>? = controllerProvider()?.let { c ->
        Triple(
            queueModel.active,
            c.currentMediaItemIndex,
            c.currentPosition
        )
    }

    fun restore(ids: List<String>, index: Int, pos: Long, tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val items = ArrayList<MediaItem>(tracks.size)
        tracks.forEach {
            val item = it.toItem()
            itemCache[it.id] = item
            trackLookup[it.id] = it
            items += item
        }
        val startId = ids.getOrNull(index) ?: ids.firstOrNull()
        queueModel = QueueModel(ids, startId)
        _queue.value = tracks
        val safeIdx = index.coerceIn(0, tracks.lastIndex)
        val initial = tracks[safeIdx]
        stateFlow.update {
            it.copy(
                mediaId = initial.id,
                title = initial.title,
                artist = initial.artist,
                album = initial.album,
                artworkUri = initial.uri,
                durationMs = initial.durationMs,
                index = safeIdx,
                queueSize = tracks.size,
                shuffle = false
            )
        }
        val c = controllerProvider()
        if (c != null) {
            pendingOp = null
            c.setMediaItemsChunked(items, safeIdx, pos)
            c.prepare()
        } else {
            pendingOp = PendingQueueOp.Queue(items, safeIdx, pos, playWhenReady = false)
        }
    }

    fun restoreFromSnapshot(restored: Restored, tracksMap: Map<String, Track>) {
        queueModel = restored.model
        val activeIds = queueModel.active
        val activeTracks = activeIds.mapNotNull { tracksMap[it] }
        if (activeTracks.isEmpty()) return
        val items = ArrayList<MediaItem>(activeTracks.size)
        activeTracks.forEach {
            val item = it.toItem()
            itemCache[it.id] = item
            trackLookup[it.id] = it
            items += item
        }
        val curIndex = activeIds.indexOf(queueModel.currentId).coerceAtLeast(0).coerceIn(0, activeTracks.lastIndex)
        val initial = activeTracks[curIndex]
        _queue.value = activeTracks
        stateFlow.update {
            it.copy(
                mediaId = initial.id,
                title = initial.title,
                artist = initial.artist,
                album = initial.album,
                artworkUri = initial.uri,
                durationMs = initial.durationMs,
                index = curIndex,
                queueSize = activeTracks.size,
                shuffle = queueModel.shuffleEnabled
            )
        }
        val c = controllerProvider()
        if (c != null) {
            pendingOp = null
            c.setMediaItemsChunked(items, curIndex, restored.positionMs)
            c.prepare()
            if (restored.startPaused) {
                c.pause()
            }
        } else {
            pendingOp = PendingQueueOp.Queue(items, curIndex, restored.positionMs, playWhenReady = !restored.startPaused)
        }
    }
}
