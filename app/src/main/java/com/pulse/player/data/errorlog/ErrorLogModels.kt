package com.pulse.player.data.errorlog

import androidx.compose.runtime.Immutable
import com.pulse.player.BuildConfig
import com.pulse.player.data.ErrorCategory
import java.util.UUID

enum class ErrorSeverity(val label: String, val rank: Int) {
    FATAL("Fatal", 0),
    ERROR("Error", 1),
    WARNING("Warning", 2),
    INFO("Info", 3)
}

enum class LikelyCause(val label: String) {
    APP("App"),
    DEVICE("Device"),
    NETWORK("Network"),
    THIRD_PARTY("Third-Party"),
    UNKNOWN("Unknown")
}

enum class ErrorStatus(val label: String) {
    NEW("New"),
    RECURRING("Recurring"),
    ACKNOWLEDGED("Acknowledged"),
    RESOLVED("Resolved"),
    IGNORED("Ignored");

    val isClosed: Boolean
        get() = this == RESOLVED || this == IGNORED

    val isUnresolved: Boolean
        get() = !isClosed
}

enum class ExportFormat(val extension: String, val mimeType: String, val label: String) {
    TXT("txt", "text/plain", "Readable Text (.txt)"),
    JSON("json", "application/json", "Structured JSON (.json)")
}

enum class ExportScope(val label: String) {
    ALL("All entries"),
    FILTERED("Filtered entries"),
    SINGLE("Current entry")
}

@Immutable
data class ErrorLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val signature: String,
    val firstSeenMs: Long,
    val lastSeenMs: Long,
    val occurrenceCount: Int = 1,
    val isFatal: Boolean = false,
    val category: ErrorCategory = ErrorCategory.GENERAL,
    val severity: ErrorSeverity = ErrorSeverity.ERROR,
    val likelyCause: LikelyCause = LikelyCause.UNKNOWN,
    val causeReason: String = "",
    val status: ErrorStatus = ErrorStatus.NEW,
    val title: String,
    val message: String,
    val stackTrace: String? = null,
    val appVersionName: String = BuildConfig.VERSION_NAME,
    val appVersionCode: Int = BuildConfig.VERSION_CODE,
    val deviceModel: String = "Android",
    val osVersion: String = "Android",
    val threadName: String? = null,
    val activeScreen: String? = null,
    val context: Map<String, String> = emptyMap(),
    val autoSteps: List<String> = emptyList(),
    val userNotes: String = ""
) {
    fun reproductionSteps(strictRedaction: Boolean = false): List<String> {
        val base = autoSteps.map { LogSanitizer.sanitizeText(it) }
        val notes = if (strictRedaction || userNotes.isBlank()) {
            emptyList()
        } else {
            userNotes.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { "User note: ${LogSanitizer.sanitizeText(it)}" }
                .toList()
        }
        return base + notes
    }
}
