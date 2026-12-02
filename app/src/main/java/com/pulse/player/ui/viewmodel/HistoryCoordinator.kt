package com.pulse.player.ui.viewmodel

import android.net.Uri
import androidx.compose.runtime.Immutable
import com.pulse.player.PulseApp
import com.pulse.player.data.ErrorCategory
import com.pulse.player.data.ErrorDispatcher
import com.pulse.player.data.db.PulseDb
import com.pulse.player.data.errorlog.BreadcrumbRecorder
import com.pulse.player.data.errorlog.LogSanitizer
import com.pulse.player.playback.ExternalHistoryFormat
import com.pulse.player.playback.ExternalHistoryParser
import com.pulse.player.playback.HistoryImportPreview
import com.pulse.player.playback.HistoryWriter
import com.pulse.player.playback.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Immutable
data class HistoryEventItem(
    val eventId: Long,
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUri: String?,
    val playedAtMs: Long,
    val listenedMs: Long,
    val origin: String,
    val originLabel: String,
    val counted: Boolean,
    val isTrackAvailable: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
internal class HistoryCoordinator(
    private val app: PulseApp,
    private val db: PulseDb,
    private val tracks: StateFlow<List<Track>>,
    private val onStatsDirty: () -> Unit,
    private val scope: CoroutineScope,
    private val onSnackbar: (String) -> Unit
) {
    val originFilter = MutableStateFlow<String?>(null)
    private val _importPreview = MutableStateFlow<HistoryImportPreview?>(null)
    val importPreview: StateFlow<HistoryImportPreview?> = _importPreview.asStateFlow()

    private val _importingHistory = MutableStateFlow(false)
    val importingHistory: StateFlow<Boolean> = _importingHistory.asStateFlow()

    val historyRefreshNonce = MutableStateFlow(0)

    val totalHistoryCount: StateFlow<Int> = db.stats()
        .observeTotalCount()
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), 0)

    val historyEvents: StateFlow<List<HistoryEventItem>> = combine(
        originFilter.flatMapLatest { filter -> db.stats().observeRecentEvents(filter, 300) },
        tracks
    ) { events, trackList ->
        events to trackList
    }.mapLatest { (events, trackList) ->
        val liveMap = trackList.associateBy { it.id }
        val missingIds = events.map { it.trackId }.filter { it !in liveMap }.distinct()
        val dbMissingMap = if (missingIds.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                missingIds.chunked(400).flatMap { db.tracks().byIds(it) }.associateBy { it.id }
            }
        } else {
            emptyMap()
        }
        events.map { ev ->
            val liveTrack = liveMap[ev.trackId]
            val fallbackEntity = dbMissingMap[ev.trackId]
            HistoryEventItem(
                eventId = ev.id,
                trackId = ev.trackId,
                title = liveTrack?.title ?: fallbackEntity?.title ?: "Unknown / Removed Track",
                artist = liveTrack?.artist ?: fallbackEntity?.artist ?: "Track no longer in library",
                album = liveTrack?.album ?: fallbackEntity?.album.orEmpty(),
                artworkUri = liveTrack?.uri ?: fallbackEntity?.uri,
                playedAtMs = ev.playedAtMs,
                listenedMs = ev.listenedMs,
                origin = ev.origin,
                originLabel = originLabelFor(ev.origin),
                counted = ev.counted,
                isTrackAvailable = liveTrack != null
            )
        }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setOriginFilter(filter: String?) {
        originFilter.value = filter
    }

    fun inspectImportUri(uri: Uri, fileName: String, format: ExternalHistoryFormat) {
        if (_importingHistory.value) return
        _importingHistory.value = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val rawText = readTextBounded(uri)
                    val allTracks = db.tracks().availableOnce()
                    ExternalHistoryParser.parseAndMatch(rawText, fileName, allTracks, format)
                }
            }
            _importingHistory.value = false
            result.onSuccess { preview ->
                if (preview.totalParsedRows == 0) {
                    onSnackbar("No scrobble records found in $fileName")
                } else {
                    _importPreview.value = preview
                }
            }.onFailure { err ->
                ErrorDispatcher.post(
                    ErrorCategory.STORAGE,
                    "History import error",
                    err.message?.takeIf { it.isNotBlank() } ?: "Could not parse selected scrobble file.",
                    LogSanitizer.sanitizeText(err.stackTraceToString())
                )
                onSnackbar("Unable to read history file")
            }
        }
    }

    fun applyImportPreview(preview: HistoryImportPreview) {
        if (_importingHistory.value) return
        _importingHistory.value = true
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                HistoryWriter(db).importRecords(preview.matchedRecords)
            }
            _importingHistory.value = false
            _importPreview.value = null
            if (res.errors.isNotEmpty()) {
                ErrorDispatcher.post(
                    ErrorCategory.STORAGE,
                    "History import warning",
                    res.errors.first(),
                    null
                )
            }
            historyRefreshNonce.value += 1
            onStatsDirty()
            BreadcrumbRecorder.record("Imported ${res.inserted} plays (${preview.origin.code})")
            val skippedSuffix = if (res.skipped > 0) " (${res.skipped} duplicate/skipped)" else ""
            onSnackbar("Imported ${res.inserted} play(s)$skippedSuffix")
        }
    }

    fun dismissImportPreview() {
        _importPreview.value = null
    }

    fun logManualPlay(track: Track, playedAtMs: Long, listenedMs: Long) {
        scope.launch {
            val resolvedDuration = if (listenedMs > 0L) listenedMs else track.durationMs.coerceAtLeast(180_000L)
            val inserted = withContext(Dispatchers.IO) {
                HistoryWriter(db).insertManual(track.id, playedAtMs, resolvedDuration)
            }
            if (inserted) {
                historyRefreshNonce.value += 1
                onStatsDirty()
                BreadcrumbRecorder.record("Logged manual play")
                onSnackbar("Logged play for ${track.title}")
            } else {
                onSnackbar("Play already exists at that timestamp")
            }
        }
    }

    fun deleteEvent(eventId: Long) {
        scope.launch {
            withContext(Dispatchers.IO) {
                db.stats().deleteEventById(eventId)
            }
            historyRefreshNonce.value += 1
            onStatsDirty()
            BreadcrumbRecorder.record("Deleted listening history entry")
            onSnackbar("Play removed from history")
        }
    }

    fun deleteImportedHistory() {
        scope.launch {
            withContext(Dispatchers.IO) {
                db.stats().deleteAllImportedEvents()
            }
            historyRefreshNonce.value += 1
            onStatsDirty()
            BreadcrumbRecorder.record("Cleared imported listening history")
            onSnackbar("Cleared imported scrobbles")
        }
    }

    fun clearAllHistory() {
        scope.launch {
            withContext(Dispatchers.IO) {
                db.stats().clearAllEvents()
            }
            historyRefreshNonce.value += 1
            onStatsDirty()
            BreadcrumbRecorder.record("Cleared all listening history")
            onSnackbar("Listening history cleared")
        }
    }

    private fun readTextBounded(uri: Uri): String {
        val stream = app.contentResolver.openInputStream(uri)
            ?: error("Unable to open selected history file")
        stream.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16_384)
            var total = 0L
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > MAX_IMPORT_BYTES) {
                    throw IllegalArgumentException("History file exceeds 25 MB limit")
                }
                out.write(buf, 0, read)
            }
            return out.toString(Charsets.UTF_8.name())
        }
    }

    companion object {
        private const val MAX_IMPORT_BYTES = 25L * 1024L * 1024L

        fun originLabelFor(origin: String): String = when (origin) {
            "LIVE" -> "LIVE"
            "IMPORT_SPOTIFY" -> "SPOTIFY"
            "IMPORT_LASTFM" -> "LAST.FM"
            "IMPORT_LISTENBRAINZ" -> "LISTENBRAINZ"
            "IMPORT_YOUTUBE" -> "YOUTUBE"
            "MANUAL" -> "MANUAL"
            else -> origin.removePrefix("IMPORT_")
        }
    }
}
