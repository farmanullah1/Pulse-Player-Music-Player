package com.pulse.player.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.pulse.player.data.lyrics.LrcLine
import com.pulse.player.data.settings.HapticStrength
import com.pulse.player.ui.theme.LocalHapticStrength

/**
 * Pure, testable helper that locates merged case-insensitive substring ranges for
 * multi-word search highlighting.
 */
fun findMatchRanges(text: String, query: String): List<IntRange> {
    if (text.isEmpty() || query.isBlank()) return emptyList()
    val tokens = query.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .distinctBy { it.lowercase() }
    if (tokens.isEmpty()) return emptyList()

    val lowerText = text.lowercase()
    val raw = mutableListOf<IntRange>()
    for (token in tokens) {
        val lowerToken = token.lowercase()
        var start = 0
        while (start < lowerText.length) {
            val idx = lowerText.indexOf(lowerToken, start)
            if (idx < 0) break
            raw.add(idx until (idx + lowerToken.length).coerceAtMost(text.length))
            start = idx + lowerToken.length.coerceAtLeast(1)
        }
    }
    if (raw.isEmpty()) return emptyList()
    raw.sortWith(compareBy<IntRange> { it.first }.thenBy { it.last })
    val merged = mutableListOf<IntRange>()
    var current = raw.first()
    for (i in 1 until raw.size) {
        val next = raw[i]
        if (next.first <= current.last + 1) {
            current = current.first..maxOf(current.last, next.last)
        } else {
            merged.add(current)
            current = next
        }
    }
    merged.add(current)
    return merged
}

/**
 * Bulk-shifts synced lyric timestamps while preserving unsynced (-1L) lines and clamping >= 0 ms.
 */
fun shiftSyncedTimestamps(lines: List<LrcLine>, deltaMs: Long): List<LrcLine> =
    lines.map { line ->
        if (line.timeMs < 0L) line
        else line.copy(timeMs = (line.timeMs + deltaMs).coerceAtLeast(0L))
    }

/**
 * Validates that an A-B loop window represents a meaningful playable interval.
 */
fun validateAbLoopBounds(startMs: Long?, endMs: Long?, durationMs: Long): Boolean {
    if (startMs == null || endMs == null) return false
    if (durationMs <= 0L) return false
    if (startMs < 0L || endMs > durationMs) return false
    return (endMs - startMs) >= 250L
}

/**
 * Respects the global [LocalHapticStrength] setting across taps, seeks, and sliders.
 */
class PulseHaptics(
    private val delegate: HapticFeedback,
    private val strength: HapticStrength
) {
    fun tick() {
        when (strength) {
            HapticStrength.OFF -> Unit
            HapticStrength.LIGHT -> delegate.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            HapticStrength.CRISP -> delegate.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    fun confirm() {
        when (strength) {
            HapticStrength.OFF -> Unit
            HapticStrength.LIGHT -> delegate.performHapticFeedback(HapticFeedbackType.LongPress)
            HapticStrength.CRISP -> delegate.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
}

@Composable
fun rememberPulseHaptics(): PulseHaptics {
    val delegate = LocalHapticFeedback.current
    val strength = LocalHapticStrength.current
    return remember(delegate, strength) { PulseHaptics(delegate, strength) }
}
