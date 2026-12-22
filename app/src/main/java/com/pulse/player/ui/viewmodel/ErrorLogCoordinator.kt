package com.pulse.player.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.pulse.player.PulseApp
import com.pulse.player.data.CrashLogStore
import com.pulse.player.data.ErrorDispatcher
import com.pulse.player.data.errorlog.ErrorLogEntry
import com.pulse.player.data.errorlog.ErrorLogStore
import com.pulse.player.data.errorlog.ErrorSeverity
import com.pulse.player.data.errorlog.ErrorStatus
import com.pulse.player.data.errorlog.ExportFormat
import com.pulse.player.data.errorlog.LikelyCause
import com.pulse.player.data.errorlog.LogExporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class ErrorLogCoordinator(
    private val app: PulseApp,
    private val scope: CoroutineScope,
    private val onSnackbar: (String) -> Unit
) {
    val entries: StateFlow<List<ErrorLogEntry>> = ErrorLogStore.entries

    /** Pair of (totalUnresolvedCount, fatalUnresolvedCount) so root chrome avoids recounting. */
    val unresolvedCounts: StateFlow<Pair<Int, Int>> = entries
        .map { list ->
            var unresolved = 0
            var fatal = 0
            for (entry in list) {
                if (entry.status.isUnresolved) {
                    unresolved += 1
                    if (entry.isFatal) fatal += 1
                }
            }
            unresolved to fatal
        }
        .distinctUntilChanged()
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), 0 to 0)

    val searchQuery = MutableStateFlow("")
    val severityFilter = MutableStateFlow<ErrorSeverity?>(null)
    val causeFilter = MutableStateFlow<LikelyCause?>(null)
    val statusFilter = MutableStateFlow<ErrorStatus?>(null)
    val hideClosed = MutableStateFlow(false)
    val selectedEntryId = MutableStateFlow<String?>(null)

    private data class FilterCriteria(
        val query: String,
        val severity: ErrorSeverity?,
        val cause: LikelyCause?,
        val status: ErrorStatus?,
        val hideClosed: Boolean
    )

    private val criteriaFlow = combine(
        searchQuery,
        severityFilter,
        causeFilter,
        statusFilter,
        hideClosed
    ) { q, sev, cause, status, hide ->
        FilterCriteria(q, sev, cause, status, hide)
    }

    val filteredEntries: StateFlow<List<ErrorLogEntry>> = combine(entries, criteriaFlow) { list, f ->
        val q = f.query.trim().lowercase()
        list.filter { entry ->
            val sevOk = f.severity == null || entry.severity == f.severity
            val causeOk = f.cause == null || entry.likelyCause == f.cause
            val statusOk = f.status == null || entry.status == f.status
            val hideOk = !f.hideClosed || entry.status.isUnresolved
            val queryOk = if (q.isEmpty()) {
                true
            } else {
                entry.title.contains(q, ignoreCase = true) ||
                    entry.message.contains(q, ignoreCase = true) ||
                    entry.causeReason.contains(q, ignoreCase = true) ||
                    entry.category.name.contains(q, ignoreCase = true) ||
                    entry.likelyCause.label.contains(q, ignoreCase = true) ||
                    (entry.stackTrace?.contains(q, ignoreCase = true) == true) ||
                    entry.userNotes.contains(q, ignoreCase = true)
            }
            sevOk && causeOk && statusOk && hideOk && queryOk
        }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5_000), ErrorLogStore.entries.value)

    fun resetFilters() {
        searchQuery.value = ""
        severityFilter.value = null
        causeFilter.value = null
        statusFilter.value = null
        hideClosed.value = false
    }

    fun updateStatus(id: String, status: ErrorStatus) {
        ErrorLogStore.updateStatus(id, status)
        onSnackbar("Marked as ${status.label}")
    }

    fun updateUserNotes(id: String, notes: String) {
        ErrorLogStore.updateUserNotes(id, notes)
        onSnackbar("Reproduction notes saved")
    }

    fun deleteEntry(id: String) {
        if (selectedEntryId.value == id) {
            selectedEntryId.value = null
        }
        ErrorLogStore.deleteEntry(id)
        onSnackbar("Log entry removed")
    }

    fun clearClosed() {
        ErrorLogStore.clearClosed()
        onSnackbar("Cleared resolved & ignored entries")
    }

    fun clearAll() {
        selectedEntryId.value = null
        ErrorLogStore.clearAll()
        ErrorDispatcher.clearLog()
        CrashLogStore.clearCrashes()
        onSnackbar("Error log cleared")
    }

    fun formatExport(
        targetEntries: List<ErrorLogEntry>,
        format: ExportFormat,
        strictRedaction: Boolean
    ): String = LogExporter.formatContent(targetEntries, format, strictRedaction)

    fun exportToUri(
        destUri: Uri,
        targetEntries: List<ErrorLogEntry>,
        format: ExportFormat,
        strictRedaction: Boolean
    ) {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = LogExporter.formatContent(targetEntries, format, strictRedaction)
                    app.contentResolver.openOutputStream(destUri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open destination file")
                }
            }
            if (result.isSuccess) {
                onSnackbar("Exported ${targetEntries.size} log entry(s) as ${format.extension.uppercase()}")
            } else {
                onSnackbar("Export failed: ${result.exceptionOrNull()?.message ?: "Unknown error"}")
            }
        }
    }

    fun createShareIntent(
        context: Context,
        targetEntries: List<ErrorLogEntry>,
        format: ExportFormat,
        strictRedaction: Boolean
    ): Result<Intent> = runCatching {
        LogExporter.createShareIntent(context, targetEntries, format, strictRedaction)
    }
}
