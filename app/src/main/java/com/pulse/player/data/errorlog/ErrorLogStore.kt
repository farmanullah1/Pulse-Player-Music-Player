package com.pulse.player.data.errorlog

import android.content.Context
import android.os.Build
import com.pulse.player.BuildConfig
import com.pulse.player.data.AppError
import com.pulse.player.data.CrashRecord
import com.pulse.player.data.ErrorCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.Future

/**
 * Offline, atomic local repository unifying fatal crash reports and non-fatal runtime errors.
 * All entries are sanitized BEFORE persistence, deduplicated by normalized failure signature,
 * and capped cleanly with priority retention for unresolved and fatal events.
 */
object ErrorLogStore {
    private const val STORE_FILE = "pulse_structured_error_log.json"
    private const val TMP_FILE = "pulse_structured_error_log.json.tmp"
    const val MAX_ENTRIES = 150

    private val lock = Any()
    private val ioExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "pulse-errorlog-io").apply { isDaemon = true }
    }
    @Volatile
    private var lastWriteTask: Future<*>? = null
    @Volatile
    private var appFilesDir: File? = null

    private val _entries = MutableStateFlow<List<ErrorLogEntry>>(emptyList())
    val entries = _entries.asStateFlow()

    fun install(context: Context) {
        installDir(context.applicationContext.filesDir)
    }

    fun installDir(dir: File?) {
        awaitPendingWrites()
        synchronized(lock) {
            appFilesDir = dir
            if (dir != null) {
                val loaded = readFromFile(File(dir, STORE_FILE))
                _entries.value = loaded
            }
        }
    }

    fun awaitPendingWrites() {
        val pending = lastWriteTask ?: return
        runCatching { pending.get() }
    }

    fun hydrateLegacyIfNeeded(crashes: List<CrashRecord>, errors: List<AppError>) {
        if (crashes.isEmpty() && errors.isEmpty()) return
        synchronized(lock) {
            if (_entries.value.isNotEmpty()) return
            var list = emptyList<ErrorLogEntry>()
            errors.asReversed().forEach { err ->
                list = mergeEntry(list, buildFromAppError(err, autoStepsOverride = emptyList()), maxCap = MAX_ENTRIES)
            }
            crashes.asReversed().forEach { crash ->
                list = mergeEntry(list, buildFromCrashRecord(crash, autoStepsOverride = emptyList()), maxCap = MAX_ENTRIES)
            }
            _entries.value = list
            persistLocked(list)
        }
    }

    fun recordFatalCrash(crash: CrashRecord): ErrorLogEntry {
        val entry = buildFromCrashRecord(crash, BreadcrumbRecorder.snapshot())
        return synchronized(lock) {
            val existing = loadExistingLocked()
            val merged = mergeEntry(existing, entry, MAX_ENTRIES)
            _entries.value = merged
            writeSnapshotSyncLocked(appFilesDir, merged)
            merged.first()
        }
    }

    fun recordAppError(error: AppError): ErrorLogEntry {
        val entry = buildFromAppError(error, BreadcrumbRecorder.snapshot())
        return synchronized(lock) {
            val existing = loadExistingLocked()
            val merged = mergeEntry(existing, entry, MAX_ENTRIES)
            _entries.value = merged
            persistAsyncLocked(merged)
            merged.first()
        }
    }

    fun recordThrowable(
        category: ErrorCategory,
        title: String,
        message: String,
        throwable: Throwable,
        severity: ErrorSeverity = ErrorSeverity.ERROR,
        extraContext: Map<String, String> = emptyMap(),
        isFatal: Boolean = false
    ): ErrorLogEntry {
        val stack = LogSanitizer.sanitizeText(throwable.stackTraceToString())
        val appErr = AppError(
            timestampMs = System.currentTimeMillis(),
            category = category,
            title = title,
            message = message,
            technicalDetails = stack,
            actionable = true
        )
        val built = buildFromAppError(
            error = appErr,
            autoStepsOverride = BreadcrumbRecorder.snapshot(),
            severityOverride = severity,
            extraContext = extraContext,
            isFatalOverride = isFatal
        )
        return synchronized(lock) {
            val existing = loadExistingLocked()
            val merged = mergeEntry(existing, built, MAX_ENTRIES)
            _entries.value = merged
            if (isFatal) writeSnapshotSyncLocked(appFilesDir, merged) else persistAsyncLocked(merged)
            merged.first()
        }
    }

    fun updateStatus(id: String, newStatus: ErrorStatus) {
        synchronized(lock) {
            val current = loadExistingLocked()
            val updated = current.map { entry ->
                if (entry.id == id) entry.copy(status = newStatus) else entry
            }
            _entries.value = updated
            persistAsyncLocked(updated)
        }
    }

    fun updateUserNotes(id: String, notes: String) {
        val cleanNotes = LogSanitizer.sanitizeText(notes, maxLength = 2_000)
        synchronized(lock) {
            val current = loadExistingLocked()
            val updated = current.map { entry ->
                if (entry.id == id) entry.copy(userNotes = cleanNotes) else entry
            }
            _entries.value = updated
            persistAsyncLocked(updated)
        }
    }

    fun deleteEntry(id: String) {
        synchronized(lock) {
            val current = loadExistingLocked()
            val updated = current.filterNot { it.id == id }
            _entries.value = updated
            persistAsyncLocked(updated)
        }
    }

    fun clearClosed() {
        synchronized(lock) {
            val current = loadExistingLocked()
            val updated = current.filter { it.status.isUnresolved }
            _entries.value = updated
            persistAsyncLocked(updated)
        }
    }

    fun clearAll() {
        awaitPendingWrites()
        synchronized(lock) {
            _entries.value = emptyList()
            appFilesDir?.let { dir ->
                File(dir, STORE_FILE).delete()
                File(dir, TMP_FILE).delete()
            }
        }
    }

    internal fun buildFromCrashRecord(
        crash: CrashRecord,
        autoStepsOverride: List<String> = emptyList()
    ): ErrorLogEntry {
        val cleanTitle = LogSanitizer.sanitizeSingleLine(crash.exceptionClass, 160).ifBlank { "Uncaught Exception" }
        val cleanMsg = LogSanitizer.sanitizeSingleLine(crash.message, 500).ifBlank { "Unexpected termination" }
        val cleanStack = LogSanitizer.sanitizeText(crash.stackTrace, 24_000)
        val classification = CauseClassifier.classify(
            category = ErrorCategory.CRASH,
            title = cleanTitle,
            message = cleanMsg,
            stackTrace = cleanStack,
            isFatal = true
        )
        val ctxMap = LogSanitizer.sanitizeContext(
            mapOf(
                "Exception" to cleanTitle,
                "Thread" to crash.threadName,
                "Fatal" to "Yes"
            )
        )
        return ErrorLogEntry(
            id = UUID.nameUUIDFromBytes("CRASH|${crash.signature}".toByteArray()).toString(),
            signature = "CRASH|${crash.signature}",
            firstSeenMs = crash.firstSeenMs,
            lastSeenMs = crash.lastSeenMs,
            occurrenceCount = crash.count.coerceAtLeast(1),
            isFatal = true,
            category = ErrorCategory.CRASH,
            severity = ErrorSeverity.FATAL,
            likelyCause = classification.cause,
            causeReason = classification.reason,
            status = when {
                !crash.unacknowledged -> ErrorStatus.ACKNOWLEDGED
                crash.count > 1 -> ErrorStatus.RECURRING
                else -> ErrorStatus.NEW
            },
            title = cleanTitle,
            message = cleanMsg,
            stackTrace = cleanStack,
            appVersionName = crash.versionName,
            appVersionCode = crash.versionCode,
            deviceModel = LogSanitizer.sanitizeSingleLine(crash.deviceInfo, 100).ifBlank { safeDeviceModel() },
            osVersion = safeOsVersion(),
            threadName = crash.threadName,
            activeScreen = BreadcrumbRecorder.currentScreenLabel,
            context = ctxMap,
            autoSteps = autoStepsOverride.map { LogSanitizer.sanitizeSingleLine(it, 160) }
        )
    }

    internal fun buildFromAppError(
        error: AppError,
        autoStepsOverride: List<String> = emptyList(),
        severityOverride: ErrorSeverity? = null,
        extraContext: Map<String, String> = emptyMap(),
        isFatalOverride: Boolean? = null
    ): ErrorLogEntry {
        val cleanTitle = LogSanitizer.sanitizeSingleLine(error.title, 180).ifBlank { "Runtime Error" }
        val cleanMessage = LogSanitizer.sanitizeSingleLine(error.message, 800)
        val cleanDetails = error.technicalDetails?.let { LogSanitizer.sanitizeText(it, 24_000) }
        val isFatal = isFatalOverride ?: (error.category == ErrorCategory.CRASH)
        val severity = severityOverride ?: inferSeverity(error.category, cleanTitle, cleanMessage)
        val classification = CauseClassifier.classify(
            category = error.category,
            title = cleanTitle,
            message = cleanMessage,
            stackTrace = cleanDetails?.takeIf { it.contains("\tat ") || it.startsWith("java.") || it.startsWith("android.") || it.contains("Exception") },
            technicalDetails = cleanDetails,
            isFatal = isFatal
        )

        val frameOrMsg = cleanDetails
            ?.lineSequence()
            ?.firstOrNull { it.trim().startsWith("at com.pulse.player") || it.trim().startsWith("at ") }
            ?.trim()
            ?: cleanMessage.take(96)
        val signature = "ERR|${error.category.name}|$cleanTitle|$frameOrMsg"

        val baseContext = LinkedHashMap<String, String>().apply {
            put("Subsystem", error.category.name)
            put("Thread", Thread.currentThread().name.ifBlank { "unknown" })
            if (!cleanDetails.isNullOrBlank() && !cleanDetails.contains("\tat ")) {
                put("Diagnostic", cleanDetails.take(240))
            }
            putAll(extraContext)
        }

        return ErrorLogEntry(
            id = error.id.ifBlank { UUID.randomUUID().toString() },
            signature = signature,
            firstSeenMs = error.timestampMs,
            lastSeenMs = error.timestampMs,
            occurrenceCount = 1,
            isFatal = isFatal,
            category = error.category,
            severity = severity,
            likelyCause = classification.cause,
            causeReason = classification.reason,
            status = ErrorStatus.NEW,
            title = cleanTitle,
            message = cleanMessage,
            stackTrace = cleanDetails,
            appVersionName = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE,
            deviceModel = safeDeviceModel(),
            osVersion = safeOsVersion(),
            threadName = Thread.currentThread().name.ifBlank { "main" },
            activeScreen = BreadcrumbRecorder.currentScreenLabel,
            context = LogSanitizer.sanitizeContext(baseContext),
            autoSteps = autoStepsOverride.map { LogSanitizer.sanitizeSingleLine(it, 160) }
        )
    }

    internal fun inferSeverity(category: ErrorCategory, title: String, message: String): ErrorSeverity {
        if (category == ErrorCategory.CRASH) return ErrorSeverity.FATAL
        val lower = "${title.lowercase()} ${message.lowercase()}"
        return when {
            lower.contains("fatal") || lower.contains("uncaught") -> ErrorSeverity.FATAL
            lower.contains("warning") ||
                lower.contains("standby") ||
                lower.contains("partial") ||
                lower.contains("fallback") ||
                lower.contains("unavailable") ||
                lower.contains("skipped") -> ErrorSeverity.WARNING
            lower.contains("info") || lower.contains("notice") -> ErrorSeverity.INFO
            else -> ErrorSeverity.ERROR
        }
    }

    internal fun mergeEntry(
        existing: List<ErrorLogEntry>,
        incoming: ErrorLogEntry,
        maxCap: Int = MAX_ENTRIES
    ): List<ErrorLogEntry> {
        val list = existing.toMutableList()
        val idx = list.indexOfFirst { it.signature == incoming.signature }
        if (idx >= 0) {
            val prev = list.removeAt(idx)
            val nextStatus = when {
                incoming.isFatal && prev.status.isClosed -> ErrorStatus.RECURRING
                prev.status == ErrorStatus.IGNORED -> ErrorStatus.IGNORED
                prev.status == ErrorStatus.NEW ||
                    prev.status == ErrorStatus.ACKNOWLEDGED ||
                    prev.status == ErrorStatus.RESOLVED ||
                    prev.status == ErrorStatus.RECURRING -> ErrorStatus.RECURRING
                else -> ErrorStatus.RECURRING
            }
            val mergedContext = LinkedHashMap<String, String>().apply {
                putAll(prev.context)
                putAll(incoming.context)
            }
            val mergedSteps = if (incoming.autoSteps.isNotEmpty()) incoming.autoSteps else prev.autoSteps
            list.add(
                0,
                incoming.copy(
                    id = prev.id,
                    firstSeenMs = minOf(prev.firstSeenMs, incoming.firstSeenMs),
                    lastSeenMs = maxOf(prev.lastSeenMs, incoming.lastSeenMs),
                    occurrenceCount = prev.occurrenceCount + incoming.occurrenceCount,
                    isFatal = prev.isFatal || incoming.isFatal,
                    severity = if (prev.severity.rank < incoming.severity.rank) prev.severity else incoming.severity,
                    status = nextStatus,
                    stackTrace = incoming.stackTrace ?: prev.stackTrace,
                    context = mergedContext,
                    autoSteps = mergedSteps,
                    userNotes = prev.userNotes.ifBlank { incoming.userNotes }
                )
            )
        } else {
            list.add(0, incoming)
        }

        if (list.size <= maxCap) return list

        // Trim oldest closed entries first so unresolved and fatal records are preserved.
        val mutable = list.toMutableList()
        while (mutable.size > maxCap) {
            val dropClosedIdx = mutable.indexOfLast { !it.isFatal && it.status.isClosed }
            if (dropClosedIdx >= 0) {
                mutable.removeAt(dropClosedIdx)
            } else {
                val dropNonFatalIdx = mutable.indexOfLast { !it.isFatal }
                if (dropNonFatalIdx >= 0) {
                    mutable.removeAt(dropNonFatalIdx)
                } else {
                    mutable.removeAt(mutable.lastIndex)
                }
            }
        }
        return mutable
    }

    private fun loadExistingLocked(): List<ErrorLogEntry> {
        val mem = _entries.value
        if (mem.isNotEmpty()) return mem
        val dir = appFilesDir ?: return mem
        val file = File(dir, STORE_FILE)
        return if (file.exists()) readFromFile(file) else mem
    }

    private fun persistLocked(entries: List<ErrorLogEntry>) {
        writeSnapshotSyncLocked(appFilesDir, entries)
    }

    private fun persistAsyncLocked(entries: List<ErrorLogEntry>) {
        val dir = appFilesDir ?: return
        val snapshot = entries.take(MAX_ENTRIES)
        lastWriteTask = ioExecutor.submit {
            writeSnapshotToDir(dir, snapshot)
        }
    }

    private fun writeSnapshotSyncLocked(dir: File?, entries: List<ErrorLogEntry>) {
        if (dir == null) return
        writeSnapshotToDir(dir, entries.take(MAX_ENTRIES))
    }

    private val fileWriteLock = Any()

    private fun writeSnapshotToDir(dir: File, entries: List<ErrorLogEntry>) {
        synchronized(fileWriteLock) {
            runCatching {
                val arr = JSONArray()
                entries.forEach { e ->
                    arr.put(entryToJson(e))
                }
                val tmp = File(dir, TMP_FILE)
                val target = File(dir, STORE_FILE)
                tmp.writeText(arr.toString(), Charsets.UTF_8)
                if (!tmp.renameTo(target)) {
                    target.writeText(arr.toString(), Charsets.UTF_8)
                    tmp.delete()
                }
            }
        }
    }

    internal fun entryToJson(e: ErrorLogEntry): JSONObject = JSONObject().apply {
        put("id", e.id)
        put("signature", e.signature)
        put("firstSeenMs", e.firstSeenMs)
        put("lastSeenMs", e.lastSeenMs)
        put("occurrenceCount", e.occurrenceCount)
        put("isFatal", e.isFatal)
        put("category", e.category.name)
        put("severity", e.severity.name)
        put("likelyCause", e.likelyCause.name)
        put("causeReason", e.causeReason)
        put("status", e.status.name)
        put("title", e.title)
        put("message", e.message)
        put("stackTrace", e.stackTrace ?: JSONObject.NULL)
        put("appVersionName", e.appVersionName)
        put("appVersionCode", e.appVersionCode)
        put("deviceModel", e.deviceModel)
        put("osVersion", e.osVersion)
        put("threadName", e.threadName ?: JSONObject.NULL)
        put("activeScreen", e.activeScreen ?: JSONObject.NULL)
        put("context", JSONObject().apply {
            e.context.forEach { (k, v) -> put(k, v) }
        })
        put("autoSteps", JSONArray().apply {
            e.autoSteps.forEach { put(it) }
        })
        put("userNotes", e.userNotes)
    }

    internal fun jsonToEntry(o: JSONObject): ErrorLogEntry {
        val category = runCatching {
            ErrorCategory.valueOf(o.optString("category", ErrorCategory.GENERAL.name))
        }.getOrDefault(ErrorCategory.GENERAL)
        val severity = runCatching {
            ErrorSeverity.valueOf(o.optString("severity", ErrorSeverity.ERROR.name))
        }.getOrDefault(ErrorSeverity.ERROR)
        val cause = runCatching {
            LikelyCause.valueOf(o.optString("likelyCause", LikelyCause.UNKNOWN.name))
        }.getOrDefault(LikelyCause.UNKNOWN)
        val status = runCatching {
            ErrorStatus.valueOf(o.optString("status", ErrorStatus.NEW.name))
        }.getOrDefault(ErrorStatus.NEW)

        val contextMap = LinkedHashMap<String, String>()
        val ctxObj = o.optJSONObject("context")
        if (ctxObj != null) {
            val keys = ctxObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                contextMap[k] = ctxObj.optString(k)
            }
        }
        val stepsList = ArrayList<String>()
        val stepsArr = o.optJSONArray("autoSteps")
        if (stepsArr != null) {
            for (i in 0 until stepsArr.length()) {
                val s = stepsArr.optString(i)
                if (s.isNotBlank()) stepsList += s
            }
        }

        val stack = o.optString("stackTrace").takeIf { it.isNotBlank() && it != "null" }
        val thread = o.optString("threadName").takeIf { it.isNotBlank() && it != "null" }
        val screen = o.optString("activeScreen").takeIf { it.isNotBlank() && it != "null" }

        return ErrorLogEntry(
            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
            signature = o.optString("signature"),
            firstSeenMs = o.optLong("firstSeenMs"),
            lastSeenMs = o.optLong("lastSeenMs"),
            occurrenceCount = o.optInt("occurrenceCount", 1).coerceAtLeast(1),
            isFatal = o.optBoolean("isFatal", severity == ErrorSeverity.FATAL),
            category = category,
            severity = severity,
            likelyCause = cause,
            causeReason = o.optString("causeReason"),
            status = status,
            title = o.optString("title"),
            message = o.optString("message"),
            stackTrace = stack,
            appVersionName = o.optString("appVersionName", BuildConfig.VERSION_NAME),
            appVersionCode = o.optInt("appVersionCode", BuildConfig.VERSION_CODE),
            deviceModel = o.optString("deviceModel", "Android"),
            osVersion = o.optString("osVersion", "Android"),
            threadName = thread,
            activeScreen = screen,
            context = contextMap,
            autoSteps = stepsList,
            userNotes = o.optString("userNotes")
        )
    }

    private fun readFromFile(file: File): List<ErrorLogEntry> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            val out = ArrayList<ErrorLogEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out += jsonToEntry(o)
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun safeDeviceModel(): String {
        val mfg = runCatching { Build.MANUFACTURER }.getOrNull().orEmpty().trim()
        val model = runCatching { Build.MODEL }.getOrNull().orEmpty().trim()
        return listOf(mfg, model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Android Device" }
    }

    private fun safeOsVersion(): String {
        val release = runCatching { Build.VERSION.RELEASE }.getOrNull().orEmpty().trim().ifBlank { "Unknown" }
        val sdk = runCatching { Build.VERSION.SDK_INT }.getOrNull() ?: 0
        return if (sdk > 0) "Android $release (API $sdk)" else "Android $release"
    }
}
