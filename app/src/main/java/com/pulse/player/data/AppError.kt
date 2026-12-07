package com.pulse.player.data

import com.pulse.player.data.errorlog.ErrorLogStore
import com.pulse.player.data.errorlog.LogSanitizer
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import java.util.concurrent.Executors

enum class ErrorCategory {
    PLAYBACK,
    SCAN,
    BACKUP,
    AUDIO_FX,
    STORAGE,
    NETWORK,
    CRASH,
    GENERAL
}

data class AppError(
    val id: String = UUID.randomUUID().toString(),
    val timestampMs: Long = System.currentTimeMillis(),
    val category: ErrorCategory,
    val title: String,
    val message: String,
    val technicalDetails: String? = null,
    val actionable: Boolean = true
)

object ErrorDispatcher {
    private const val MAX_LOG_SIZE = 80

    private val stateLock = Any()
    private val persistExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "pulse-error-dispatcher").apply { isDaemon = true }
    }

    private val _recentErrors = MutableStateFlow<List<AppError>>(emptyList())
    val recentErrors = _recentErrors.asStateFlow()

    private val _events = MutableSharedFlow<AppError>(replay = 1, extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    fun post(error: AppError) {
        val sanitized = error.copy(
            title = LogSanitizer.sanitizeSingleLine(error.title, 180),
            message = LogSanitizer.sanitizeSingleLine(error.message, 800),
            technicalDetails = error.technicalDetails?.let { LogSanitizer.sanitizeText(it, 24_000) }
        )
        val snapshot: List<AppError>
        synchronized(stateLock) {
            val current = _recentErrors.value.toMutableList()
            current.add(0, sanitized)
            if (current.size > MAX_LOG_SIZE) {
                current.removeAt(current.size - 1)
            }
            snapshot = current.toList()
            _recentErrors.value = snapshot
        }
        _events.tryEmit(sanitized)
        // Update structured ErrorLogStore in-memory immediately while persisting asynchronously off the main thread.
        runCatching { ErrorLogStore.recordAppError(sanitized) }
        persistExecutor.execute {
            runCatching { CrashLogStore.persistErrors(snapshot) }
        }
    }

    fun post(
        category: ErrorCategory,
        title: String,
        message: String,
        technicalDetails: String? = null
    ) {
        post(
            AppError(
                category = category,
                title = title,
                message = message,
                technicalDetails = technicalDetails
            )
        )
    }

    internal fun hydratePersisted(errors: List<AppError>) {
        synchronized(stateLock) {
            if (_recentErrors.value.isEmpty() && errors.isNotEmpty()) {
                _recentErrors.value = errors.take(MAX_LOG_SIZE)
            }
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun clearLog() {
        synchronized(stateLock) {
            _recentErrors.value = emptyList()
            _events.resetReplayCache()
        }
        persistExecutor.execute {
            runCatching { CrashLogStore.clearPersistedErrors() }
        }
    }
}
