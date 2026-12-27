package com.pulse.player.playback

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.pulse.player.data.ErrorCategory
import com.pulse.player.data.db.PulseDb
import com.pulse.player.data.db.TrackAudioProfileEntity
import com.pulse.player.data.errorlog.ErrorLogStore
import com.pulse.player.data.errorlog.ErrorSeverity
import com.pulse.player.data.settings.ReplayGainMode
import com.pulse.player.ui.widget.WidgetStateStore
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(UnstableApi::class)
object PlaybackEngine {
    var scope: CoroutineScope? = null
        private set
    var exo: ExoPlayer? = null
        private set
    lateinit var transitions: AudioTransitionController
        private set
    lateinit var sleep: SleepTimerEngine
        private set
    lateinit var errors: ErrorPolicy
        private set
    lateinit var tracker: SessionTracker
        private set
    var fadingPlayer: FadingPlayer? = null
        private set

    @Volatile var fadeEnabled = true
    @Volatile var crossfadeMs: Long = 0L
    @Volatile var crossfadeEqualPower: Boolean = true
    @Volatile var smartAlbumGapless: Boolean = true
    @Volatile var sleepFadeMs: Long = SleepTimerEngine.FADE_MS
    @Volatile var replayGainMode: ReplayGainMode = ReplayGainMode.OFF
    @Volatile var replayGainPreampDb: Float = 0f

    val errorEvents = MutableStateFlow<ErrorPolicy.TrackError?>(null)
    val appliedReplayGainDb = MutableStateFlow(0f)
    val sleepEvents = MutableStateFlow(SleepTimerEngine.State())
    val activeTrackAudioProfile = MutableStateFlow<TrackAudioProfileEntity?>(null)
    val trackPlaybackParamSync = MutableStateFlow<TrackPlaybackParamSync?>(null)

    @Volatile var isTrackProfileOverrideActive: Boolean = false
        private set

    private var dbRef: PulseDb? = null
    private var secondaryDeckFactory: (() -> ExoPlayer)? = null
    private var rgProcessorA: ReplayGainAudioProcessor? = null
    private var rgProcessorB: ReplayGainAudioProcessor? = null
    private var deckB: ExoPlayer? = null
    private var deckBTargetIndex: Int = C.INDEX_UNSET
    private var deckBTargetId: String? = null
    private var crossfadeJob: Job? = null
    private var isCrossfadeHandoff: Boolean = false
    private var trackerTickerJob: Job? = null
    private var replayGainJob: Job? = null
    private var trackProfileJob: Job? = null
    private var baselineAudio: GlobalAudioBaseline = GlobalAudioBaseline()
    @Volatile private var currentTrackGainDb: Float = 0f
    private var paramSyncSeq: Long = 0L

    private val gainCache = object : LinkedHashMap<String, Pair<Float, Float>>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<Float, Float>>?): Boolean =
            size > 256
    }

    fun isAttached(): Boolean = exo != null && ::sleep.isInitialized && ::errors.isInitialized

    fun setSleepFadeDurationMs(ms: Long) {
        sleepFadeMs = ms.coerceAtLeast(0L)
        if (::sleep.isInitialized) {
            sleep.fadeDurationMs = sleepFadeMs
        }
    }

    fun setCrossfadeSeconds(secs: Int, equalPower: Boolean = crossfadeEqualPower) {
        crossfadeMs = secs.coerceIn(0, 12) * 1000L
        crossfadeEqualPower = equalPower
        if (crossfadeMs < 1000L) {
            cancelCrossfadeDeck(restoreVolume = true)
        } else {
            exo?.let { updateCrossfadeMonitor(it.isPlaying) }
        }
    }

    private fun Float.safeIn(min: Float, max: Float, fallback: Float): Float =
        if (isFinite()) coerceIn(min, max) else fallback

    fun setReplayGainConfig(mode: ReplayGainMode, preampDb: Float) {
        replayGainMode = mode
        replayGainPreampDb = preampDb.safeIn(-6f, 6f, 0f)
        applyReplayGainForTrack(exo?.currentMediaItem?.mediaId)
    }

    fun invalidateReplayGainCache(trackId: String? = null) {
        synchronized(gainCache) {
            if (trackId == null) gainCache.clear() else gainCache.remove(trackId)
        }
        if (trackId == null || trackId == exo?.currentMediaItem?.mediaId) {
            applyReplayGainForTrack(exo?.currentMediaItem?.mediaId)
        }
    }

    fun updateGlobalBaselinePlaybackParameters(speed: Float, pitchLocked: Boolean, pitchSemitones: Float) {
        if (!isTrackProfileOverrideActive) {
            baselineAudio = baselineAudio.copy(
                speed = speed.safeIn(0.5f, 2.0f, 1f),
                pitchLocked = pitchLocked,
                pitchSemitones = pitchSemitones.safeIn(-6f, 6f, 0f)
            )
        }
    }

    fun refreshTrackAudioProfile(trackId: String? = exo?.currentMediaItem?.mediaId) {
        val currentId = exo?.currentMediaItem?.mediaId
        if (trackId == null || trackId == currentId) {
            applyTrackAudioProfileForTrack(currentId)
        }
    }

    fun startSleep(minutes: Int) {
        if (::sleep.isInitialized && exo != null) sleep.start(minutes)
    }

    fun extendSleep(extraMinutes: Int) {
        if (::sleep.isInitialized && exo != null) sleep.extend(extraMinutes)
    }

    fun startSleepEndOfTrack() {
        if (::sleep.isInitialized && exo != null) sleep.startEndOfTrack()
    }

    fun startSleepAfterTracks(count: Int) {
        if (::sleep.isInitialized && exo != null) sleep.startAfterTracks(count)
    }

    fun startSleepEndOfQueue() {
        if (::sleep.isInitialized && exo != null) sleep.startEndOfQueue()
    }

    fun cancelSleep() {
        if (::sleep.isInitialized && exo != null) sleep.cancel()
    }

    fun retryError() {
        if (::errors.isInitialized) errors.retry()
    }

    fun skipError() {
        if (::errors.isInitialized) errors.skip()
    }

    fun attach(
        ctx: Context,
        db: PulseDb,
        player: ExoPlayer,
        replayGainProcessorA: ReplayGainAudioProcessor? = null,
        replayGainProcessorB: ReplayGainAudioProcessor? = null,
        deckFactory: (() -> ExoPlayer)? = null
    ) {
        detach()
        val engineExceptionHandler = CoroutineExceptionHandler { _, t ->
            runCatching {
                ErrorLogStore.recordThrowable(
                    category = ErrorCategory.PLAYBACK,
                    title = "Playback Engine Error",
                    message = t.message ?: t::class.java.simpleName,
                    throwable = t,
                    severity = ErrorSeverity.ERROR
                )
            }
        }
        val s = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + engineExceptionHandler)
        scope = s
        dbRef = db
        exo = player
        rgProcessorA = replayGainProcessorA
        rgProcessorB = replayGainProcessorB
        secondaryDeckFactory = deckFactory
        transitions = AudioTransitionController(s) { player.volume = it }
        sleep = SleepTimerEngine(s, player, transitions).apply {
            fadeDurationMs = sleepFadeMs
        }
        errors = ErrorPolicy(player) { trackId ->
            s.launch(Dispatchers.IO) {
                db.tracks().markUnavailable(trackId)
            }
        }
        s.launch {
            errors.current.collect { errorEvents.value = it }
        }
        s.launch {
            sleep.state.collect { sleepEvents.value = it }
        }
        val prefs = ctx.getSharedPreferences("pulse_session_tracker", Context.MODE_PRIVATE)
        tracker = SessionTracker(db, prefs)
        s.launch(Dispatchers.IO) {
            tracker.recoverOpenSession()
        }
        fadingPlayer = FadingPlayer(player, transitions, sleep) { fadeEnabled }

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(id: Int) {
                if (id > 0) AudioFx.attach(id)
                val curId = player.currentMediaItem?.mediaId
                val prof = activeTrackAudioProfile.value
                if (curId != null && prof != null && prof.trackId == curId) {
                    val eqBands = TrackAudioProfileCodec.decodeEqBands(prof.eqJson)
                    if (eqBands.isNotEmpty() && AudioFx.bandCount > 0) {
                        AudioFx.setEnabled(true)
                        AudioFx.applyBandLevels(eqBands)
                    }
                }
                applyReplayGainForTrack(curId)
            }

            override fun onPlayWhenReadyChanged(pwr: Boolean, reason: Int) {
                if (!pwr) {
                    cancelCrossfadeDeck(restoreVolume = false)
                    transitions.restore()
                }
                if (!pwr && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
                    sleep.onPausedAtEndOfItem()
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                tracker.onPlayingChanged(isPlaying, player.playbackParameters.speed)
                updateTrackerTicker(isPlaying)
                updateCrossfadeMonitor(isPlaying)
                if (isPlaying) {
                    errors.onPlaying()
                    if (transitions.activeReason == null && deckB == null) transitions.restore()
                } else {
                    cancelCrossfadeDeck(restoreVolume = true)
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val id = mediaItem?.mediaId
                val dur = if (player.duration == C.TIME_UNSET || player.duration < 0) 0L else player.duration
                val speed = player.playbackParameters.speed
                if (!isCrossfadeHandoff) {
                    cancelCrossfadeDeck(restoreVolume = true)
                    applyTrackAudioProfileForTrack(id)
                }
                if (id != null) {
                    if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK) {
                        sleep.onMediaItemTransition()
                    }
                    tracker.onTrackStarted(id, dur, player.isPlaying, speed)
                    if (!isCrossfadeHandoff && crossfadeMs > 0 && player.isPlaying) {
                        transitions.snapTo(0.25f)
                        transitions.fadeTo(1f, crossfadeMs.coerceAtMost(1500L), TransitionReason.TrackChange)
                    }
                } else {
                    tracker.onTrackLeft(userAction = false)
                }
            }

            override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                tracker.onSpeedChanged(playbackParameters.speed)
                deckB?.playbackParameters = playbackParameters
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (!isCrossfadeHandoff && reason == Player.DISCONTINUITY_REASON_SEEK) {
                    cancelCrossfadeDeck(restoreVolume = true)
                }
                if (reason == Player.DISCONTINUITY_REASON_SEEK && oldPosition.mediaItemIndex != newPosition.mediaItemIndex) {
                    tracker.onTrackLeft(userAction = true)
                } else if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION && oldPosition.mediaItemIndex == newPosition.mediaItemIndex) {
                    val id = player.currentMediaItem?.mediaId
                    if (id != null) {
                        val dur = if (player.duration == C.TIME_UNSET || player.duration < 0) 0L else player.duration
                        tracker.onTrackStarted(id, dur, player.isPlaying, player.playbackParameters.speed)
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE) {
                    cancelCrossfadeDeck(restoreVolume = true)
                }
                if (playbackState == Player.STATE_ENDED) {
                    tracker.onTrackLeft(userAction = false)
                }
            }

            override fun onPlayerError(e: PlaybackException) {
                cancelCrossfadeDeck(restoreVolume = true)
                errors.onError(e)
                tracker.onTrackLeft(userAction = false)
            }

            override fun onEvents(p: Player, events: Player.Events) {
                if (events.containsAny(
                        Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_IS_PLAYING_CHANGED,
                        Player.EVENT_MEDIA_METADATA_CHANGED,
                        Player.EVENT_PLAYBACK_STATE_CHANGED,
                        Player.EVENT_TIMELINE_CHANGED
                    )
                ) {
                    WidgetStateStore.write(ctx, p, s)
                }
            }
        })

        if (player.audioSessionId > 0) {
            AudioFx.attach(player.audioSessionId)
        }
        applyTrackAudioProfileForTrack(player.currentMediaItem?.mediaId)
    }

    private fun applyTrackAudioProfileForTrack(trackId: String?) {
        trackProfileJob?.cancel()
        if (trackId.isNullOrBlank()) {
            restoreBaselineIfOverridden(nextTrackId = null)
            applyReplayGainForTrack(null)
            return
        }
        val db = dbRef
        if (db == null) {
            applyReplayGainForTrack(trackId)
            return
        }
        trackProfileJob = scope?.launch {
            val profile = withContext(Dispatchers.IO) {
                runCatching { db.trackAudioProfiles().byId(trackId) }.getOrNull()
            }
            if (exo?.currentMediaItem?.mediaId != trackId) return@launch
            if (profile != null) {
                if (!isTrackProfileOverrideActive) {
                    val eqNow = if (AudioFx.bandCount > 0) AudioFx.currentBandLevels() else AudioFx.saved?.bands ?: emptyList()
                    baselineAudio = baselineAudio.copy(eqBands = eqNow)
                    isTrackProfileOverrideActive = true
                }
                activeTrackAudioProfile.value = profile
                currentTrackGainDb = profile.gainDb.safeIn(-6f, 6f, 0f)
                val targetSpeed = profile.speed.safeIn(0.5f, 2.0f, 1f)
                val targetSemi = profile.pitchSemitones.safeIn(-6f, 6f, 0f)
                val rawPitch = TrackAudioProfileCodec.computePitchFactor(targetSpeed, true, targetSemi)
                val targetPitch = rawPitch.takeIf { it.isFinite() && it > 0f } ?: 1f
                exo?.playbackParameters = PlaybackParameters(targetSpeed, targetPitch)
                trackPlaybackParamSync.value = TrackPlaybackParamSync(
                    version = ++paramSyncSeq,
                    trackId = trackId,
                    speed = targetSpeed,
                    pitchLocked = true,
                    pitchSemitones = targetSemi
                )
                val eqBands = TrackAudioProfileCodec.decodeEqBands(profile.eqJson)
                if (eqBands.isNotEmpty() && AudioFx.bandCount > 0) {
                    AudioFx.setEnabled(true)
                    AudioFx.applyBandLevels(eqBands)
                }
            } else {
                restoreBaselineIfOverridden(nextTrackId = trackId)
            }
            applyReplayGainForTrack(trackId)
        }
    }

    private fun restoreBaselineIfOverridden(nextTrackId: String?) {
        activeTrackAudioProfile.value = null
        currentTrackGainDb = 0f
        if (!isTrackProfileOverrideActive) return
        val restore = baselineAudio
        isTrackProfileOverrideActive = false
        val safeSpeed = restore.speed.safeIn(0.5f, 2.0f, 1f)
        val safeSemi = restore.pitchSemitones.safeIn(-6f, 6f, 0f)
        val rawPitch = TrackAudioProfileCodec.computePitchFactor(
            safeSpeed,
            restore.pitchLocked,
            safeSemi
        )
        val targetPitch = rawPitch.takeIf { it.isFinite() && it > 0f } ?: 1f
        exo?.playbackParameters = PlaybackParameters(safeSpeed, targetPitch)
        trackPlaybackParamSync.value = TrackPlaybackParamSync(
            version = ++paramSyncSeq,
            trackId = nextTrackId,
            speed = restore.speed,
            pitchLocked = restore.pitchLocked,
            pitchSemitones = restore.pitchSemitones
        )
        if (restore.eqBands.isNotEmpty() && AudioFx.bandCount > 0) {
            AudioFx.applyBandLevels(restore.eqBands)
        }
    }

    private fun applyReplayGainForTrack(trackId: String?) {
        replayGainJob?.cancel()
        if (!::transitions.isInitialized) return
        if (trackId.isNullOrBlank() || (replayGainMode == ReplayGainMode.OFF && kotlin.math.abs(currentTrackGainDb) < 0.05f)) {
            rgProcessorA?.gainDb = 0f
            appliedReplayGainDb.value = 0f
            return
        }
        if (replayGainMode == ReplayGainMode.OFF) {
            applyComputedReplayGain(0f, 0f)
            return
        }
        val cached = synchronized(gainCache) { gainCache[trackId] }
        if (cached != null) {
            applyComputedReplayGain(cached.first, cached.second)
            return
        }
        val db = dbRef ?: return
        replayGainJob = scope?.launch {
            val entity = withContext(Dispatchers.IO) { runCatching { db.tracks().byId(trackId) }.getOrNull() }
            if (exo?.currentMediaItem?.mediaId != trackId) return@launch
            val pair = (entity?.replayGainTrackDb ?: 0f) to (entity?.replayGainAlbumDb ?: 0f)
            synchronized(gainCache) { gainCache[trackId] = pair }
            applyComputedReplayGain(pair.first, pair.second)
        }
    }

    private fun applyComputedReplayGain(trackDb: Float, albumDb: Float) {
        val adj = ReplayGainCalculator.compute(
            mode = replayGainMode,
            trackGainDb = trackDb,
            albumGainDb = albumDb,
            preampDb = replayGainPreampDb,
            trackTrimDb = currentTrackGainDb
        )
        rgProcessorA?.gainDb = adj.appliedDb
        appliedReplayGainDb.value = adj.appliedDb
    }

    private fun replayGainDbForCached(trackId: String?): Float {
        if (trackId.isNullOrBlank() || replayGainMode == ReplayGainMode.OFF) return 0f
        val pair = synchronized(gainCache) { gainCache[trackId] } ?: return 0f
        return ReplayGainCalculator.compute(
            mode = replayGainMode,
            trackGainDb = pair.first,
            albumGainDb = pair.second,
            preampDb = replayGainPreampDb
        ).appliedDb
    }

    private fun updateCrossfadeMonitor(playing: Boolean) {
        crossfadeJob?.cancel()
        crossfadeJob = null
        if (!playing || crossfadeMs < 1000L || secondaryDeckFactory == null) {
            cancelCrossfadeDeck(restoreVolume = true)
            return
        }
        crossfadeJob = scope?.launch {
            while (isActive) {
                val p = exo ?: break
                val cfMs = crossfadeMs
                if (!p.isPlaying || cfMs < 1000L) {
                    cancelCrossfadeDeck(restoreVolume = true)
                    break
                }
                val dur = p.duration
                val curItem = p.currentMediaItem
                val nextIdx = p.nextMediaItemIndex
                val nextItem = if (nextIdx != C.INDEX_UNSET && nextIdx in 0 until p.mediaItemCount) {
                    p.getMediaItemAt(nextIdx)
                } else {
                    null
                }
                val sameAlbumGapless = nextItem != null && DspMath.shouldBypassCrossfadeForAlbum(
                    smartAlbumGapless = smartAlbumGapless,
                    currentAlbum = curItem?.mediaMetadata?.albumTitle?.toString(),
                    nextAlbum = nextItem.mediaMetadata.albumTitle?.toString()
                )
                val canCrossfade = !sameAlbumGapless &&
                    dur != C.TIME_UNSET &&
                    dur > cfMs * 2L &&
                    nextItem != null &&
                    p.repeatMode != Player.REPEAT_MODE_ONE &&
                    (!::sleep.isInitialized || transitions.activeReason != TransitionReason.SleepTimer)

                if (!canCrossfade) {
                    if (deckB != null) cancelCrossfadeDeck(restoreVolume = true)
                    delay(250L)
                    continue
                }

                val safeNextItem = nextItem ?: continue
                val remaining = (dur - p.currentPosition).coerceAtLeast(0L)
                val nextId = safeNextItem.mediaId

                // Pre-buffer secondary deck shortly before the crossfade window opens
                if (remaining <= cfMs + 1600L && remaining > 0L) {
                    if (deckB != null && (deckBTargetIndex != nextIdx || deckBTargetId != nextId)) {
                        cancelCrossfadeDeck(restoreVolume = true)
                    }
                    if (deckB == null) {
                        val factory = secondaryDeckFactory
                        if (factory != null) {
                            val b = runCatching {
                                factory().apply {
                                    volume = 0f
                                    playbackParameters = p.playbackParameters
                                    addListener(object : Player.Listener {
                                        override fun onPlayerError(error: PlaybackException) {
                                            cancelCrossfadeDeck(restoreVolume = true)
                                        }
                                    })
                                    setMediaItem(safeNextItem)
                                    prepare()
                                    playWhenReady = false
                                }
                            }.getOrNull()
                            if (b != null) {
                                deckB = b
                                deckBTargetIndex = nextIdx
                                deckBTargetId = nextId
                                // Warm ReplayGain lookup for the upcoming track
                                val db = dbRef
                                if (db != null && replayGainMode != ReplayGainMode.OFF &&
                                    synchronized(gainCache) { gainCache[nextId] } == null
                                ) {
                                    launch(Dispatchers.IO) {
                                        val row = runCatching { db.tracks().byId(nextId) }.getOrNull()
                                        if (row != null) {
                                            synchronized(gainCache) {
                                                gainCache[nextId] = row.replayGainTrackDb to row.replayGainAlbumDb
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (deckB != null) {
                    cancelCrossfadeDeck(restoreVolume = true)
                }

                val b = deckB
                if (remaining <= cfMs && b != null) {
                    if (!b.isPlaying && (b.playbackState == Player.STATE_READY || b.playbackState == Player.STATE_BUFFERING)) {
                        b.volume = 0f
                        b.play()
                    }
                    val progress = ((cfMs - remaining).toFloat() / cfMs.toFloat()).coerceIn(0f, 1f)
                    val gains = ReplayGainCalculator.crossfadeGains(progress, crossfadeEqualPower)
                    transitions.snapTo(gains.outgoing)
                    rgProcessorB?.gainDb = replayGainDbForCached(nextId)
                    b.volume = (transitions.userVolume * gains.incoming).coerceIn(0f, 1f)

                    if (progress >= 0.985f || remaining <= 55L) {
                        isCrossfadeHandoff = true
                        try {
                            val handoffPos = b.currentPosition.coerceAtLeast(0L)
                            val targetIndex = deckBTargetIndex
                            runCatching {
                                b.pause()
                                b.stop()
                                b.release()
                            }
                            deckB = null
                            deckBTargetIndex = C.INDEX_UNSET
                            deckBTargetId = null

                            if (targetIndex in 0 until p.mediaItemCount) {
                                p.seekTo(targetIndex, handoffPos)
                            }
                            transitions.snapTo(1f)
                            applyTrackAudioProfileForTrack(p.currentMediaItem?.mediaId)
                        } finally {
                            isCrossfadeHandoff = false
                        }
                        delay(250L)
                        continue
                    }
                    delay(40L)
                } else {
                    delay(180L)
                }
            }
        }
    }

    private fun cancelCrossfadeDeck(restoreVolume: Boolean) {
        val b = deckB
        if (b != null) {
            runCatching {
                b.pause()
                b.stop()
                b.release()
            }
            deckB = null
        }
        deckBTargetIndex = C.INDEX_UNSET
        deckBTargetId = null
        rgProcessorB?.gainDb = 0f
        if (restoreVolume && ::transitions.isInitialized && transitions.activeReason == null && transitions.fadeMultiplier < 1f) {
            transitions.snapTo(1f)
        }
    }

    private fun updateTrackerTicker(playing: Boolean) {
        trackerTickerJob?.cancel()
        if (!playing) return
        trackerTickerJob = scope?.launch {
            while (isActive) {
                delay(15_000L)
                if (::tracker.isInitialized) {
                    tracker.checkpoint()
                }
            }
        }
    }

    fun detach() {
        if (exo == null) return
        crossfadeJob?.cancel()
        crossfadeJob = null
        replayGainJob?.cancel()
        replayGainJob = null
        trackProfileJob?.cancel()
        trackProfileJob = null
        cancelCrossfadeDeck(restoreVolume = false)
        trackerTickerJob?.cancel()
        trackerTickerJob = null
        if (::sleep.isInitialized) {
            sleep.cancel()
        }
        if (::tracker.isInitialized) {
            tracker.onDestroy()
        }
        if (::transitions.isInitialized) {
            transitions.restore()
        }
        scope?.cancel()
        scope = null
        dbRef = null
        secondaryDeckFactory = null
        rgProcessorA?.gainDb = 0f
        rgProcessorB?.gainDb = 0f
        rgProcessorA = null
        rgProcessorB = null
        AudioFx.release()
        exo?.release()
        exo = null
        fadingPlayer = null
        appliedReplayGainDb.value = 0f
        activeTrackAudioProfile.value = null
        trackPlaybackParamSync.value = null
        isTrackProfileOverrideActive = false
        currentTrackGainDb = 0f
        baselineAudio = GlobalAudioBaseline()
        sleepEvents.value = SleepTimerEngine.State()
    }
}
