package com.pulse.player.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.pulse.player.data.ErrorCategory
import com.pulse.player.data.errorlog.ErrorLogStore
import com.pulse.player.data.errorlog.ErrorSeverity
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class PlayerController(
    private val ctx: Context,
    private val scope: CoroutineScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate + CoroutineExceptionHandler { _, t ->
            runCatching {
                ErrorLogStore.recordThrowable(
                    category = ErrorCategory.PLAYBACK,
                    title = "Player Controller Error",
                    message = t.message ?: t::class.java.simpleName,
                    throwable = t,
                    severity = ErrorSeverity.ERROR
                )
            }
        }
    )
) {
    private var mc: MediaController? = null
    private var future: ListenableFuture<MediaController>? = null
    private var tickJob: Job? = null
    private var sleepJob: Job? = null
    private var reconnectJob: Job? = null
    private var snapshotDebounceJob: Job? = null
    private var seekCoalesceJob: Job? = null
    private var attempts = 0
    private var lastSnapshotSaveAtMs = 0L
    private var lastSeekTargetMs: Long? = null
    private var lastSeekDispatchedAtMs = 0L

    @Volatile private var uiVisible: Boolean = true
    @Volatile private var pendingExternalItem: MediaItem? = null
    @Volatile private var pendingTogglePlay: Boolean = false
    @Volatile private var pendingSleepMinutes: Int? = null
    @Volatile private var pendingSleepEndOfTrack: Boolean = false
    @Volatile private var pendingSleepAfterTracks: Int? = null
    @Volatile private var pendingSleepEndOfQueue: Boolean = false
    @Volatile private var sleepEndElapsedMs: Long = 0L

    var onSnapshotChanged: ((QueueSnapshot) -> Unit)? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state = _state.asStateFlow()

    private val _pos = MutableStateFlow(0L)
    val position = _pos.asStateFlow()

    private val queueCoordinator: PlayerQueueCoordinator = PlayerQueueCoordinator(
        scope = scope,
        stateFlow = _state,
        controllerProvider = { mc },
        scheduleSnapshotSave = ::scheduleSnapshotSave,
        updateTicker = ::updateTicker
    )
    val queue: StateFlow<List<Track>> = queueCoordinator.queue
    val smartShuffleEnabled: StateFlow<Boolean> = queueCoordinator.smartShuffleEnabled

    fun setSmartShuffleEnabled(enabled: Boolean) {
        queueCoordinator.setSmartShuffleEnabled(enabled)
    }

    init {
        scope.launch {
            PlaybackEngine.errorEvents.collect { err ->
                _state.update { it.copy(trackError = err) }
            }
        }
        scope.launch {
            PlaybackEngine.appliedReplayGainDb.collect { gainDb ->
                _state.update { it.copy(appliedReplayGainDb = gainDb) }
            }
        }
        scope.launch {
            PlaybackEngine.sleepEvents.collect { sleepSt ->
                _state.update { cur ->
                    val remaining = if (sleepSt.remainingMs > 0L) sleepSt.remainingMs else if (sleepJob?.isActive == true) cur.sleepRemainingMs else 0L
                    cur.copy(
                        sleepRemainingMs = remaining,
                        sleepEndOfTrack = sleepSt.endOfTrack,
                        sleepRemainingTracks = sleepSt.remainingTracks,
                        sleepEndOfQueue = sleepSt.endOfQueue
                    )
                }
            }
        }
        scope.launch {
            PlaybackEngine.activeTrackAudioProfile.collect { prof ->
                _state.update {
                    it.copy(
                        hasTrackAudioProfile = prof != null && prof.trackId == it.mediaId,
                        trackGainDb = if (prof != null && prof.trackId == it.mediaId) prof.gainDb else 0f
                    )
                }
            }
        }
        scope.launch {
            PlaybackEngine.trackPlaybackParamSync.collect { syncEvent ->
                if (syncEvent == null) return@collect
                _state.update { cur ->
                    if (syncEvent.trackId == null || syncEvent.trackId == cur.mediaId) {
                        cur.copy(
                            speed = syncEvent.speed,
                            pitchLocked = syncEvent.pitchLocked,
                            pitchSemitones = syncEvent.pitchSemitones
                        )
                    } else {
                        cur
                    }
                }
            }
        }
        // Service binding starts lazily on MainActivity.onStart() or explicit playback/restore actions.
    }

    fun attach() {
        attempts = 0
        attachInternal()
    }

    private fun attachInternal() {
        reconnectJob?.cancel()
        reconnectJob = null
        if (future != null) return
        val token = SessionToken(ctx, ComponentName(ctx, MusicPlaybackService::class.java))
        val f = MediaController.Builder(ctx, token).setListener(object : MediaController.Listener {
            override fun onDisconnected(controller: MediaController) {
                onLost()
            }
        }).buildAsync()
        future = f
        f.addListener({
            runCatching { f.get() }.onSuccess { c ->
                if (future === f) {
                    mc = c
                    attempts = 0
                    _state.update { it.copy(error = null) }
                    c.addListener(listener)

                    val ext = pendingExternalItem
                    pendingExternalItem = null
                    val flushedQueue = if (ext != null) {
                        c.setMediaItem(ext)
                        c.prepare()
                        c.play()
                        true
                    } else {
                        queueCoordinator.flushPending(c)
                    }

                    if (pendingTogglePlay) {
                        pendingTogglePlay = false
                        if (!flushedQueue && c.mediaItemCount > 0) {
                            if (c.isPlaying) {
                                c.pause()
                            } else {
                                if (c.playbackState == Player.STATE_ENDED) {
                                    c.seekTo(0L)
                                }
                                c.play()
                            }
                        }
                    }

                    val st = _state.value
                    if (st.skipSilence) {
                        val bundle = Bundle().apply { putBoolean("enabled", true) }
                        c.sendCustomCommand(SessionCommand(MusicPlaybackService.ACTION_SKIP_SILENCE, Bundle.EMPTY), bundle)
                    }
                    if (st.speed != 1f || !st.pitchLocked || st.pitchSemitones != 0f) {
                        applyPlaybackParameters(st.speed, st.pitchLocked, st.pitchSemitones)
                    }

                    if (PlaybackEngine.isAttached()) {
                        val min = pendingSleepMinutes
                        val eot = pendingSleepEndOfTrack
                        val afterTracks = pendingSleepAfterTracks
                        val eoq = pendingSleepEndOfQueue
                        pendingSleepMinutes = null
                        pendingSleepEndOfTrack = false
                        pendingSleepAfterTracks = null
                        pendingSleepEndOfQueue = false
                        when {
                            min != null && min > 0 -> startSleep(min)
                            afterTracks != null && afterTracks > 1 -> sleepAfterTracks(afterTracks)
                            eot -> sleepAtEndOfTrack()
                            eoq -> sleepAtEndOfQueue()
                        }
                    }

                    sync(c, rebuildQueue = !flushedQueue)
                    updateTicker(shouldTick(c))
                } else {
                    c.release()
                }
            }.onFailure {
                if (future === f) onLost()
            }
        }, ContextCompat.getMainExecutor(ctx))
    }

    fun detach() {
        reconnectJob?.cancel()
        tickJob?.cancel()
        snapshotDebounceJob?.cancel()
        seekCoalesceJob?.cancel()
        queueCoordinator.cancelJobs()
        mc?.removeListener(listener)
        future?.let { MediaController.releaseFuture(it) }
        future = null
        mc = null
    }

    fun setUiVisible(visible: Boolean) {
        if (uiVisible == visible) return
        uiVisible = visible
        val c = mc ?: return
        if (visible) {
            sync(c, rebuildQueue = false)
            updateTicker(shouldTick(c))
        } else {
            updateTicker(false)
        }
    }

    private fun onLost() {
        detach()
        scheduleReconnect()
    }

    private fun scheduleReconnect() {
        if (attempts >= 5) {
            _state.update { it.copy(error = "Lost connection to the player. Reopen the app.") }
            return
        }
        val wait = 500L shl attempts++
        reconnectJob = scope.launch {
            delay(wait)
            attachInternal()
        }
    }

    private fun scheduleSnapshotSave() {
        snapshotDebounceJob?.cancel()
        snapshotDebounceJob = scope.launch {
            delay(800)
            saveSnapshotNow()
        }
    }

    private fun saveSnapshotNow() {
        snapshotDebounceJob?.cancel()
        lastSnapshotSaveAtMs = System.currentTimeMillis()
        takeQueueSnapshot()?.let { onSnapshotChanged?.invoke(it) }
    }

    private fun shouldTick(c: Player): Boolean =
        uiVisible && (c.isPlaying || (c.playWhenReady && c.playbackState != Player.STATE_ENDED && c.playbackState != Player.STATE_IDLE))

    private fun updateTicker(active: Boolean) {
        if (!active || !uiVisible) {
            tickJob?.cancel()
            tickJob = null
            return
        }
        if (tickJob?.isActive == true) return
        tickJob = scope.launch {
            while (isActive && uiVisible) {
                delay(500L)
                val c = mc ?: break
                val st = _state.value
                val rawDur = if (c.duration == C.TIME_UNSET || c.duration < 0L) 0L else c.duration
                val fallbackDur = queueCoordinator.durationFallback(c.currentMediaItem?.mediaId)
                val curDur = if (rawDur > 0L) rawDur else fallbackDur
                val isEnded = c.playbackState == Player.STATE_ENDED
                val pos = if (isEnded && curDur > 0L) curDur else c.currentPosition.coerceAtLeast(0L)
                val bufferedPos = c.bufferedPosition.coerceAtLeast(0L)

                _pos.value = pos
                if (st.positionMs != pos || st.bufferedMs != bufferedPos) {
                    _state.update { it.copy(positionMs = pos, bufferedMs = bufferedPos) }
                }

                val curItem = c.currentMediaItem
                val curId = curItem?.mediaId
                val curTitle = c.mediaMetadata.title?.toString().orEmpty()
                val curPrepared = c.playbackState == Player.STATE_READY || isEnded

                if (curId != st.mediaId ||
                    (curTitle.isNotBlank() && curTitle != st.title) ||
                    (curDur > 0L && curDur != st.durationMs) ||
                    c.isPlaying != st.isPlaying ||
                    curPrepared != st.isPrepared ||
                    isEnded != st.isEnded ||
                    c.currentMediaItemIndex != st.index
                ) {
                    sync(c, rebuildQueue = false)
                }

                val loopStart = st.abLoopStartMs
                val loopEnd = st.abLoopEndMs
                if (loopStart != null && loopEnd != null && loopEnd > loopStart && pos >= loopEnd) {
                    seekTo(loopStart)
                }

                val now = System.currentTimeMillis()
                if (c.isPlaying && now - lastSnapshotSaveAtMs >= 15_000L) {
                    saveSnapshotNow()
                }
            }
        }
    }

    private val listener = object : Player.Listener {
        override fun onEvents(p: Player, e: Player.Events) {
            val transitioned = e.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)
            if (transitioned) {
                seekCoalesceJob?.cancel()
                lastSeekTargetMs = null
                _pos.value = 0L
                queueCoordinator.onMediaItemTransition(p.currentMediaItem?.mediaId)
            }
            val rebuildQueue = e.contains(Player.EVENT_TIMELINE_CHANGED)
            sync(p, rebuildQueue = rebuildQueue, forceResetPosition = transitioned)
            if (e.containsAny(
                    Player.EVENT_IS_PLAYING_CHANGED,
                    Player.EVENT_PLAYBACK_STATE_CHANGED,
                    Player.EVENT_PLAY_WHEN_READY_CHANGED
                )
            ) {
                updateTicker(shouldTick(p))
                if (!p.isPlaying && !p.playWhenReady) {
                    saveSnapshotNow()
                }
            }
            if (transitioned) {
                updateTicker(shouldTick(p))
                scheduleSnapshotSave()
            }
            if (e.contains(Player.EVENT_REPEAT_MODE_CHANGED)) {
                scheduleSnapshotSave()
            }
        }
    }

    private fun sync(c: Player, rebuildQueue: Boolean = false, forceResetPosition: Boolean = false) {
        val md = c.mediaMetadata
        val curItem = c.currentMediaItem
        val curId = curItem?.mediaId
        val playbackState = c.playbackState
        val isEnded = playbackState == Player.STATE_ENDED
        val rawDur = if (c.duration == C.TIME_UNSET || c.duration < 0L) 0L else c.duration
        val cachedTrack = queueCoordinator.cachedTrack(curId)
        val effectiveDur = if (rawDur > 0L) rawDur else (cachedTrack?.durationMs ?: 0L)
        val prev = _state.value
        val isSameTrack = !forceResetPosition && curId != null && curId == prev.mediaId
        val isPrepared = when (playbackState) {
            Player.STATE_READY, Player.STATE_ENDED -> true
            Player.STATE_BUFFERING -> isSameTrack && prev.isPrepared
            else -> false
        }
        val isSeekable = c.isCurrentMediaItemSeekable && effectiveDur > 0L
        val bufferedPos = if (forceResetPosition) 0L else c.bufferedPosition.coerceAtLeast(0L)
        val pos = when {
            forceResetPosition -> 0L
            isEnded && effectiveDur > 0L -> effectiveDur
            else -> c.currentPosition.coerceAtLeast(0L)
        }
        val title = md.title?.toString()?.takeIf { it.isNotBlank() } ?: cachedTrack?.title.orEmpty()
        val artist = md.artist?.toString()?.takeIf { it.isNotBlank() } ?: cachedTrack?.artist.orEmpty()
        val album = md.albumTitle?.toString()?.takeIf { it.isNotBlank() } ?: cachedTrack?.album.orEmpty()
        val artUri = curItem?.localConfiguration?.uri?.toString() ?: cachedTrack?.uri
        val activeProf = PlaybackEngine.activeTrackAudioProfile.value
        val hasProfile = curId != null && activeProf != null && activeProf.trackId == curId

        _state.update {
            it.copy(
                mediaId = curId,
                title = title,
                artist = artist,
                album = album,
                artworkUri = artUri,
                isPlaying = c.isPlaying,
                playWhenReady = c.playWhenReady,
                buffering = playbackState == Player.STATE_BUFFERING,
                positionMs = pos,
                durationMs = effectiveDur,
                bufferedMs = bufferedPos,
                isPrepared = isPrepared,
                isEnded = isEnded,
                index = c.currentMediaItemIndex,
                queueSize = c.mediaItemCount,
                shuffle = queueCoordinator.isShuffleEnabled,
                repeat = c.repeatMode,
                speed = c.playbackParameters.speed,
                abLoopStartMs = if (it.mediaId != curId) null else it.abLoopStartMs,
                abLoopEndMs = if (it.mediaId != curId) null else it.abLoopEndMs,
                canSeek = isSeekable,
                hasTrackAudioProfile = hasProfile,
                trackGainDb = if (hasProfile) activeProf?.gainDb ?: 0f else 0f
            )
        }
        if (rebuildQueue && !queueCoordinator.isChunkingQueue) {
            queueCoordinator.syncQueueFromPlayer(c)
        }
        _pos.value = pos
    }

    fun setQueueNotice(notice: String?) {
        _state.update { it.copy(queueNotice = notice) }
    }

    fun clearQueueNotice() {
        _state.update { it.copy(queueNotice = null) }
    }

    fun playTrack(t: Track) {
        queueCoordinator.playTrack(t)
        if (mc == null) attach()
    }

    fun playQueue(tracks: List<Track>, startIdx: Int = 0, shuffle: Boolean = false) {
        queueCoordinator.playQueue(tracks, startIdx, shuffle)
        if (mc == null) attach()
    }

    fun playExternal(uri: Uri) {
        val extId = "ext:${uri.hashCode()}"
        val extTitle = uri.lastPathSegment ?: "External Audio"
        val item = MediaItem.Builder()
            .setMediaId(extId)
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(extTitle)
                    .setArtist("External")
                    .build()
            )
            .build()
        _state.update {
            it.copy(
                mediaId = extId,
                title = extTitle,
                artist = "External",
                album = "",
                artworkUri = null
            )
        }
        val c = mc
        if (c != null) {
            pendingExternalItem = null
            c.setMediaItem(item)
            c.prepare()
            c.play()
            updateTicker(true)
        } else {
            pendingExternalItem = item
            attach()
        }
    }

    fun togglePlay() {
        val c = mc
        if (c != null) {
            pendingTogglePlay = false
            if (c.isPlaying) {
                c.pause()
            } else {
                if (c.playbackState == Player.STATE_ENDED) {
                    c.seekTo(0L)
                    _pos.value = 0L
                    _state.update { it.copy(positionMs = 0L, isEnded = false) }
                }
                c.play()
            }
        } else {
            pendingTogglePlay = !pendingTogglePlay
            attach()
        }
    }

    fun togglePlayPause() = togglePlay()

    fun next() {
        mc?.let {
            if (it.hasNextMediaItem()) it.seekToNextMediaItem()
        }
    }

    fun previous() {
        mc?.let {
            if (it.hasPreviousMediaItem()) it.seekToPreviousMediaItem() else it.seekTo(0L)
        }
    }

    fun seekTo(ms: Long): Boolean {
        val c = mc ?: return false
        val st = _state.value
        val d = if (c.duration != C.TIME_UNSET && c.duration > 0L) c.duration else st.durationMs
        val target = SeekPolicy.validateSeekTarget(
            isPrepared = st.isPrepared,
            isSeekable = c.isCurrentMediaItemSeekable,
            durationMs = d,
            targetMs = ms
        ) ?: return false

        if (SeekPolicy.isIdempotentSeek(
                targetMs = target,
                currentPositionMs = c.currentPosition.coerceAtLeast(0L),
                lastSeekTargetMs = lastSeekTargetMs,
                hasPendingSeek = seekCoalesceJob?.isActive == true
            )
        ) {
            _pos.value = target
            _state.update { it.copy(positionMs = target, isEnded = false) }
            return true
        }

        val now = SystemClock.elapsedRealtime()
        lastSeekTargetMs = target
        _pos.value = target
        _state.update { it.copy(positionMs = target, isEnded = false) }
        seekCoalesceJob?.cancel()

        if (now - lastSeekDispatchedAtMs >= 45L) {
            lastSeekDispatchedAtMs = now
            c.seekTo(target)
        } else {
            seekCoalesceJob = scope.launch {
                delay(45L)
                val latest = lastSeekTargetMs ?: target
                lastSeekDispatchedAtMs = SystemClock.elapsedRealtime()
                mc?.seekTo(latest)
            }
        }
        return true
    }

    fun skipBy(deltaMs: Long): Boolean {
        val c = mc ?: return false
        val st = _state.value
        val d = if (c.duration != C.TIME_UNSET && c.duration > 0L) c.duration else st.durationMs
        if (!st.isPrepared || !c.isCurrentMediaItemSeekable || d <= 0L) return false
        val now = SystemClock.elapsedRealtime()
        val basePos = if (now - lastSeekDispatchedAtMs < 600L || seekCoalesceJob?.isActive == true) {
            _pos.value
        } else {
            c.currentPosition.coerceAtLeast(0L)
        }
        return seekTo(SeekPolicy.clampSeekTarget(basePos + deltaMs, d))
    }

    fun toggleShuffle() = queueCoordinator.toggleShuffle()

    fun cycleRepeat() {
        mc?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
        scheduleSnapshotSave()
    }

    fun setPlaybackParameters(speed: Float, lockPitch: Boolean) {
        applyPlaybackParameters(speed, lockPitch, _state.value.pitchSemitones)
    }

    fun applyPlaybackParameters(speed: Float, lockPitch: Boolean, pitchSemitones: Float) {
        val safeSpeed = if (speed.isFinite()) speed.coerceIn(0.5f, 2.0f) else 1f
        val safeSemi = if (pitchSemitones.isFinite()) pitchSemitones.coerceIn(-6f, 6f) else 0f
        val rawPitch = TrackAudioProfileCodec.computePitchFactor(safeSpeed, lockPitch, safeSemi)
        val finalPitch = rawPitch.takeIf { it.isFinite() && it > 0f } ?: 1f
        _state.update { it.copy(speed = safeSpeed, pitchLocked = lockPitch, pitchSemitones = safeSemi) }
        mc?.playbackParameters = PlaybackParameters(safeSpeed, finalPitch)
        PlaybackEngine.updateGlobalBaselinePlaybackParameters(safeSpeed, lockPitch, safeSemi)
    }

    fun setSpeed(s: Float) {
        applyPlaybackParameters(s, _state.value.pitchLocked, _state.value.pitchSemitones)
    }

    fun setPitchLocked(lock: Boolean) {
        applyPlaybackParameters(_state.value.speed, lock, _state.value.pitchSemitones)
    }

    fun setPitchSemitones(semitones: Float) {
        applyPlaybackParameters(_state.value.speed, _state.value.pitchLocked, semitones)
    }

    fun applyTempoPitchPreset(speed: Float, lockPitch: Boolean, pitchSemitones: Float) {
        applyPlaybackParameters(speed, lockPitch, pitchSemitones)
    }

    fun setAbLoopA(posMs: Long? = null) {
        val pos = (posMs ?: mc?.currentPosition ?: _pos.value).coerceAtLeast(0L)
        _state.update { st ->
            val end = st.abLoopEndMs?.takeIf { it > pos + 300L }
            st.copy(abLoopStartMs = pos, abLoopEndMs = end)
        }
    }

    fun setAbLoopB(posMs: Long? = null) {
        val pos = (posMs ?: mc?.currentPosition ?: _pos.value).coerceAtLeast(0L)
        _state.update { st ->
            val start = st.abLoopStartMs ?: 0L
            if (pos <= start + 300L) {
                st.copy(queueNotice = "Loop point B must be after point A")
            } else {
                st.copy(abLoopStartMs = start, abLoopEndMs = pos)
            }
        }
    }

    fun clearAbLoop() {
        _state.update { it.copy(abLoopStartMs = null, abLoopEndMs = null) }
    }

    fun setSleepFadeSec(sec: Int) {
        val safe = sec.coerceIn(0, 30)
        _state.update { it.copy(sleepFadeSec = safe) }
        PlaybackEngine.setSleepFadeDurationMs(safe * 1000L)
    }

    fun setSkipSilence(enabled: Boolean) {
        _state.update { it.copy(skipSilence = enabled) }
        mc?.let { c ->
            val bundle = Bundle().apply { putBoolean("enabled", enabled) }
            c.sendCustomCommand(SessionCommand("pulse.SKIP_SILENCE", Bundle.EMPTY), bundle)
        }
    }

    fun setVolumeScale(volume: Float) {
        mc?.volume = volume.coerceIn(0f, 1f)
    }

    fun playNext(t: Track) = queueCoordinator.playNext(t)

    fun addToQueue(t: Track): Boolean = queueCoordinator.addToQueue(t)

    fun removeFromQueue(i: Int) {
        removeFromQueueWithUndo(i)
    }

    fun removeFromQueueWithUndo(i: Int): Track? = queueCoordinator.removeFromQueueWithUndo(i)

    fun insertTrackAt(index: Int, track: Track) = queueCoordinator.insertTrackAt(index, track)

    fun moveInQueue(from: Int, to: Int) = queueCoordinator.moveInQueue(from, to)

    fun shuffleUpcoming(): Int = queueCoordinator.shuffleUpcoming()

    fun replaceUpcoming(orderedUpcoming: List<Track>): Boolean = queueCoordinator.replaceUpcoming(orderedUpcoming)

    fun clearQueue() = queueCoordinator.clearQueue()

    fun removeTrackIds(ids: Set<String>) = queueCoordinator.removeTrackIds(ids)

    fun skipToQueueIndex(i: Int) {
        mc?.let { c ->
            if (i in 0 until c.mediaItemCount) {
                c.seekTo(i, 0L)
            }
        }
    }

    fun playAt(i: Int) {
        val c = mc ?: return
        if (i in 0 until c.mediaItemCount) {
            c.seekToDefaultPosition(i)
            c.play()
        }
    }

    fun removeAt(i: Int) {
        removeFromQueue(i)
    }

    fun startSleep(minutes: Int) {
        cancelSleep()
        if (minutes <= 0) return
        if (PlaybackEngine.isAttached()) {
            pendingSleepMinutes = null
            PlaybackEngine.sleep.start(minutes)
        } else {
            pendingSleepMinutes = minutes
            pendingSleepEndOfTrack = false
            pendingSleepAfterTracks = null
            pendingSleepEndOfQueue = false
        }
        sleepEndElapsedMs = SystemClock.elapsedRealtime() + minutes * 60_000L
        launchSleepMirrorJob()
    }

    fun extendSleep(extraMinutes: Int) {
        if (extraMinutes <= 0) return
        if (sleepEndElapsedMs <= SystemClock.elapsedRealtime() && _state.value.sleepRemainingMs <= 0L) {
            startSleep(extraMinutes)
            return
        }
        if (PlaybackEngine.isAttached()) {
            PlaybackEngine.extendSleep(extraMinutes)
        } else {
            pendingSleepMinutes = ((pendingSleepMinutes ?: 0) + extraMinutes).coerceAtLeast(extraMinutes)
        }
        sleepEndElapsedMs = maxOf(sleepEndElapsedMs, SystemClock.elapsedRealtime()) + extraMinutes * 60_000L
        val left = (sleepEndElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        _state.update {
            it.copy(
                sleepRemainingMs = left,
                sleepEndOfTrack = false,
                sleepRemainingTracks = 0,
                sleepEndOfQueue = false
            )
        }
        if (sleepJob?.isActive != true) {
            launchSleepMirrorJob()
        }
    }

    private fun launchSleepMirrorJob() {
        sleepJob?.cancel()
        sleepJob = scope.launch {
            while (true) {
                val left = sleepEndElapsedMs - SystemClock.elapsedRealtime()
                _state.update { it.copy(sleepRemainingMs = left.coerceAtLeast(0)) }
                if (left <= 0) break
                delay(500)
            }
            sleepEndElapsedMs = 0L
            _state.update { it.copy(sleepRemainingMs = 0) }
        }
    }

    fun sleepAtEndOfTrack() {
        cancelSleep()
        if (PlaybackEngine.isAttached()) {
            pendingSleepEndOfTrack = false
            PlaybackEngine.sleep.startEndOfTrack()
        } else {
            pendingSleepEndOfTrack = true
            pendingSleepMinutes = null
            pendingSleepAfterTracks = null
            pendingSleepEndOfQueue = false
        }
        _state.update { it.copy(sleepEndOfTrack = true, sleepRemainingTracks = 1, sleepEndOfQueue = false) }
    }

    fun sleepAfterTracks(count: Int) {
        if (count <= 0) {
            cancelSleep()
            return
        }
        if (count == 1) {
            sleepAtEndOfTrack()
            return
        }
        cancelSleep()
        if (PlaybackEngine.isAttached()) {
            pendingSleepAfterTracks = null
            PlaybackEngine.startSleepAfterTracks(count)
        } else {
            pendingSleepAfterTracks = count
            pendingSleepMinutes = null
            pendingSleepEndOfTrack = false
            pendingSleepEndOfQueue = false
        }
        _state.update { it.copy(sleepEndOfTrack = false, sleepRemainingTracks = count, sleepEndOfQueue = false) }
    }

    fun sleepAtEndOfQueue() {
        cancelSleep()
        if (PlaybackEngine.isAttached()) {
            pendingSleepEndOfQueue = false
            PlaybackEngine.startSleepEndOfQueue()
        } else {
            pendingSleepEndOfQueue = true
            pendingSleepMinutes = null
            pendingSleepEndOfTrack = false
            pendingSleepAfterTracks = null
        }
        _state.update { it.copy(sleepEndOfTrack = false, sleepRemainingTracks = 0, sleepEndOfQueue = true) }
    }

    fun cancelSleep() {
        sleepJob?.cancel()
        sleepEndElapsedMs = 0L
        pendingSleepMinutes = null
        pendingSleepEndOfTrack = false
        pendingSleepAfterTracks = null
        pendingSleepEndOfQueue = false
        if (PlaybackEngine.isAttached()) {
            PlaybackEngine.sleep.cancel()
        }
        _state.update {
            it.copy(
                sleepRemainingMs = 0,
                sleepEndOfTrack = false,
                sleepRemainingTracks = 0,
                sleepEndOfQueue = false
            )
        }
    }

    fun retryError() = PlaybackEngine.retryError()
    fun skipError() = PlaybackEngine.skipError()

    fun retry() = retryError()
    fun skip() = skipError()

    fun takeQueueSnapshot(): QueueSnapshot? = queueCoordinator.takeQueueSnapshot()

    fun snapshot(): Triple<List<String>, Int, Long>? = queueCoordinator.snapshot()

    fun restore(ids: List<String>, index: Int, pos: Long, tracks: List<Track>) {
        queueCoordinator.restore(ids, index, pos, tracks)
        if (mc == null && tracks.isNotEmpty()) attach()
    }

    fun restoreFromSnapshot(restored: Restored, tracksMap: Map<String, Track>) {
        queueCoordinator.restoreFromSnapshot(restored, tracksMap)
        if (mc == null && tracksMap.isNotEmpty()) attach()
    }
}
