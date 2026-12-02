package com.pulse.player.data.errorlog

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.pulse.player.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Formats, sanitizes, exports (SAF / FileProvider Sharesheet), and cleans up
 * local diagnostic error logs without requiring external storage permissions.
 */
object LogExporter {
    fun formatAsText(entries: List<ErrorLogEntry>, strictRedaction: Boolean): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US)
        val processed = entries.map { if (strictRedaction) LogSanitizer.applyStrictRedaction(it) else it }
        return buildString {
            appendLine("=== Pulse Music Player Error Log ===")
            appendLine("Exported: ${fmt.format(Date(System.currentTimeMillis()))}")
            appendLine("App Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Privacy Mode: ${if (strictRedaction) "Strict Redaction (Device & User Notes Masked)" else "Pre-Storage Sanitized"}")
            appendLine("Entry Count: ${processed.size}")
            appendLine()

            if (processed.isEmpty()) {
                appendLine("No error log entries recorded.")
                return@buildString
            }

            processed.forEachIndexed { idx, entry ->
                appendLine("--- [${idx + 1}/${processed.size}] ${entry.title} ---")
                appendLine("ID: ${entry.id}")
                appendLine("Severity: ${entry.severity.label} | Status: ${entry.status.label} | Fatal: ${entry.isFatal}")
                appendLine("Likely Cause: ${entry.likelyCause.label} (${entry.causeReason})")
                appendLine("Subsystem: ${entry.category.name}")
                appendLine("First Seen: ${fmt.format(Date(entry.firstSeenMs))}")
                appendLine("Last Seen: ${fmt.format(Date(entry.lastSeenMs))} | Occurrences: ${entry.occurrenceCount}")
                appendLine("App Version: ${entry.appVersionName} (${entry.appVersionCode})")
                appendLine("OS Version: ${entry.osVersion}")
                appendLine("Device Model: ${entry.deviceModel}")
                entry.threadName?.let { appendLine("Thread: $it") }
                entry.activeScreen?.let { appendLine("Active Screen: $it") }
                if (entry.context.isNotEmpty()) {
                    appendLine("Context:")
                    entry.context.forEach { (k, v) -> appendLine("  - $k: $v") }
                }
                val steps = entry.reproductionSteps(strictRedaction = strictRedaction)
                if (steps.isNotEmpty()) {
                    appendLine("Steps to Reproduce:")
                    steps.forEachIndexed { stepIdx, step ->
                        appendLine("  ${stepIdx + 1}. $step")
                    }
                }
                appendLine("Message: ${entry.message}")
                if (!entry.stackTrace.isNullOrBlank()) {
                    appendLine("Stack Trace:")
                    appendLine(entry.stackTrace)
                }
                appendLine()
            }
        }
    }

    fun formatAsJson(entries: List<ErrorLogEntry>, strictRedaction: Boolean): String {
        val processed = entries.map { if (strictRedaction) LogSanitizer.applyStrictRedaction(it) else it }
        val root = JSONObject().apply {
            put("schemaVersion", 1)
            put("appName", "Pulse Music Player")
            put("appVersionName", BuildConfig.VERSION_NAME)
            put("appVersionCode", BuildConfig.VERSION_CODE)
            put("exportedAtMs", System.currentTimeMillis())
            put("strictRedaction", strictRedaction)
            put("entryCount", processed.size)
            put("entries", JSONArray().apply {
                processed.forEach { put(ErrorLogStore.entryToJson(it)) }
            })
        }
        return root.toString(2)
    }

    fun formatContent(
        entries: List<ErrorLogEntry>,
        format: ExportFormat,
        strictRedaction: Boolean
    ): String = when (format) {
        ExportFormat.TXT -> formatAsText(entries, strictRedaction)
        ExportFormat.JSON -> formatAsJson(entries, strictRedaction)
    }

    fun suggestedFileName(format: ExportFormat): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(System.currentTimeMillis()))
        return "pulse-error-log-$stamp.${format.extension}"
    }

    fun createShareIntent(
        context: Context,
        entries: List<ErrorLogEntry>,
        format: ExportFormat,
        strictRedaction: Boolean
    ): Intent {
        val payload = formatContent(entries, format, strictRedaction)
        val cacheDir = File(context.cacheDir, "error_exports").apply { mkdirs() }
        // Clean stale temporary exports older than 1 day
        val cutoff = System.currentTimeMillis() - 86_400_000L
        cacheDir.listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.delete() }

        val outFile = File(cacheDir, suggestedFileName(format))
        outFile.writeText(payload, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", outFile)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = format.mimeType
            putExtra(Intent.EXTRA_SUBJECT, "Pulse Music Player Diagnostic Log")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Share Error Log").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
