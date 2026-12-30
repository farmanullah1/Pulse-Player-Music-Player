package com.pulse.player.ui.util

import androidx.compose.runtime.Immutable

@Immutable
data class ParsedClipBookmark(
    val startMs: Long,
    val endMs: Long,
    val title: String
)

object ClipRangeMath {
    const val MIN_CLIP_MS = 2_000L
    private const val PREFIX = "[CLIP:"
    private const val SEP = "-"
    private const val SUFFIX = "]"

    fun clampRange(startMs: Long, endMs: Long, durationMs: Long): Pair<Long, Long> {
        val safeDur = durationMs.coerceAtLeast(MIN_CLIP_MS)
        val clampedStart = startMs.coerceIn(0L, (safeDur - MIN_CLIP_MS).coerceAtLeast(0L))
        val clampedEnd = endMs.coerceIn(clampedStart + MIN_CLIP_MS, safeDur)
        return clampedStart to clampedEnd
    }

    fun nudgeStart(startMs: Long, endMs: Long, deltaMs: Long, durationMs: Long): Pair<Long, Long> =
        clampRange(startMs + deltaMs, endMs, durationMs)

    fun nudgeEnd(startMs: Long, endMs: Long, deltaMs: Long, durationMs: Long): Pair<Long, Long> =
        clampRange(startMs, endMs + deltaMs, durationMs)

    fun encodeLabel(startMs: Long, endMs: Long, name: String): String {
        val cleanName = name.trim().ifBlank { "Saved Hook" }
        return "$PREFIX${startMs.coerceAtLeast(0L)}$SEP${endMs.coerceAtLeast(0L)}$SUFFIX $cleanName"
    }

    fun decodeLabel(label: String): ParsedClipBookmark? {
        if (!label.startsWith(PREFIX)) return null
        val closeIdx = label.indexOf(SUFFIX)
        if (closeIdx <= PREFIX.length) return null
        val rangePart = label.substring(PREFIX.length, closeIdx)
        val parts = rangePart.split(SEP)
        if (parts.size != 2) return null
        val start = parts[0].toLongOrNull() ?: return null
        val end = parts[1].toLongOrNull() ?: return null
        if (end <= start) return null
        val title = label.substring(closeIdx + 1).trim().ifBlank { "Saved Hook" }
        return ParsedClipBookmark(startMs = start, endMs = end, title = title)
    }
}
