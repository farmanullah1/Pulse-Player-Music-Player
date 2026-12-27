package com.pulse.player.playback

import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SleepTimerEngine(
    private val scope: CoroutineScope,
    private val raw: Player,
    private val t: AudioTransitionController,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    data class State(
        val remainingMs: Long = 0,
        val endOfTrack: Boolean = false,
        val remainingTracks: Int = 0,
        val endOfQueue: Boolean = false
    ) {
        val isActive: Boolean
            get() = remainingMs > 0L || endOfTrack || remainingTracks > 0 || endOfQueue
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private var job: Job? = null
    @Volatile private var targetEndMs: Long = 0L
    @Volatile private var faded: Boolean = false
    @Volatile var fadeDurationMs: Long = FADE_MS

    companion object { const val FADE_MS = 10_000L }

    fun start(minutes: Int) {
        if (minutes <= 0) {
            cancel()
            return
        }
        cancel()
        val initialMs = minutes * 60_000L
        targetEndMs = clock() + initialMs
        faded = false
        _state.value = State(remainingMs = initialMs)
        job = scope.launch {
            while (true) {
                val targetFadeMs = fadeDurationMs.coerceAtLeast(0L)
                val left = targetEndMs - clock()
                _state.value = State(remainingMs = left.coerceAtLeast(0))
                if (left <= 0) break
                if (targetFadeMs > 0L && !faded && left <= targetFadeMs) {
                    faded = true
                    t.fadeTo(0f, left, TransitionReason.SleepTimer)
                }
                delay(250)
            }
            raw.pause()
            t.restore()
            targetEndMs = 0L
            faded = false
            _state.value = State()
        }
    }

    fun extend(extraMinutes: Int): Boolean {
        if (extraMinutes <= 0) return false
        val cur = _state.value
        if (cur.remainingMs <= 0L || targetEndMs <= 0L) {
            start(extraMinutes)
            return true
        }
        targetEndMs += extraMinutes * 60_000L
        val left = (targetEndMs - clock()).coerceAtLeast(0L)
        if (faded && left > fadeDurationMs.coerceAtLeast(0L)) {
            faded = false
            t.restore()
        }
        _state.value = cur.copy(remainingMs = left)
        return true
    }

    fun startEndOfTrack() {
        cancel()
        setPauseAtEndOfMediaItems(true)
        _state.value = State(endOfTrack = true, remainingTracks = 1)
    }

    fun startAfterTracks(count: Int) {
        if (count <= 0) {
            cancel()
            return
        }
        if (count == 1) {
            startEndOfTrack()
            return
        }
        cancel()
        setPauseAtEndOfMediaItems(false)
        _state.value = State(remainingTracks = count)
    }

    fun startEndOfQueue() {
        cancel()
        _state.value = State(endOfQueue = true)
        syncEndOfQueuePauseFlag()
    }

    fun onMediaItemTransition() {
        val cur = _state.value
        when {
            cur.remainingTracks > 1 -> {
                val next = cur.remainingTracks - 1
                if (next == 1) {
                    setPauseAtEndOfMediaItems(true)
                    _state.value = State(endOfTrack = true, remainingTracks = 1)
                } else {
                    _state.value = State(remainingTracks = next)
                }
            }
            cur.endOfQueue -> {
                syncEndOfQueuePauseFlag()
            }
        }
    }

    private fun syncEndOfQueuePauseFlag() {
        val count = raw.mediaItemCount
        val idx = raw.currentMediaItemIndex
        val atLast = count > 0 && idx >= count - 1
        setPauseAtEndOfMediaItems(atLast)
    }

    fun onPausedAtEndOfItem() {
        val cur = _state.value
        if (cur.endOfTrack || cur.remainingTracks == 1 || cur.endOfQueue) {
            setPauseAtEndOfMediaItems(false)
            t.restore()
            _state.value = State()
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        targetEndMs = 0L
        faded = false
        setPauseAtEndOfMediaItems(false)
        t.restore()
        _state.value = State()
    }

    @OptIn(UnstableApi::class)
    private fun setPauseAtEndOfMediaItems(value: Boolean) {
        (raw as? ExoPlayer)?.pauseAtEndOfMediaItems = value
    }
}
