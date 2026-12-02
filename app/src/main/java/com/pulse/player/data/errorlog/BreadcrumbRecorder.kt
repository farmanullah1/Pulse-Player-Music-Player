package com.pulse.player.data.errorlog

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * In-memory ring buffer capturing non-sensitive screen and action breadcrumbs
 * to automatically populate reproduction steps whenever an error occurs.
 */
object BreadcrumbRecorder {
    private const val MAX_BREADCRUMBS = 12
    private val lock = Any()
    private val items = ArrayDeque<String>(MAX_BREADCRUMBS)
    @Volatile
    var currentScreenLabel: String = "Home"
        private set

    fun recordScreen(screenName: String) {
        val clean = LogSanitizer.sanitizeSingleLine(screenName, 48).ifBlank { "Screen" }
        currentScreenLabel = clean
        record("Viewed $clean")
    }

    fun record(action: String) {
        val clean = LogSanitizer.sanitizeSingleLine(action, 120)
        if (clean.isBlank()) return
        val stamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(System.currentTimeMillis()))
        val entry = "$stamp · $clean"
        synchronized(lock) {
            if (items.lastOrNull()?.endsWith("· $clean") == true) {
                items.removeLast()
            }
            if (items.size >= MAX_BREADCRUMBS) {
                items.removeFirst()
            }
            items.addLast(entry)
        }
    }

    fun snapshot(): List<String> = synchronized(lock) { items.toList() }

    fun clear() {
        synchronized(lock) {
            items.clear()
        }
    }
}
