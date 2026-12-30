package com.pulse.player.data.lyrics

import java.util.Locale

object LrcExporter {
    fun formatTimestamp(timeMs: Long): String {
        val safe = timeMs.coerceAtLeast(0L)
        val minutes = safe / 60_000L
        val seconds = (safe % 60_000L) / 1_000L
        val centis = (safe % 1_000L) / 10L
        return String.format(Locale.US, "[%02d:%02d.%02d]", minutes, seconds, centis)
    }

    fun formatLrc(
        lines: List<LrcLine>,
        title: String = "",
        artist: String = "",
        album: String = "",
        offsetMs: Long = 0L
    ): String {
        val sb = StringBuilder()
        if (title.isNotBlank()) sb.appendLine("[ti:${title.trim()}]")
        if (artist.isNotBlank()) sb.appendLine("[ar:${artist.trim()}]")
        if (album.isNotBlank()) sb.appendLine("[al:${album.trim()}]")
        if (offsetMs != 0L) sb.appendLine("[offset:$offsetMs]")
        sb.appendLine("[re:Pulse Music Player]")

        val hasSynced = lines.any { it.timeMs >= 0L }
        if (hasSynced) {
            lines.forEach { line ->
                val text = line.text.trim()
                if (line.timeMs >= 0L) {
                    sb.append(formatTimestamp(line.timeMs))
                    sb.appendLine(text)
                } else if (text.isNotEmpty()) {
                    sb.appendLine(text)
                }
            }
        } else {
            lines.forEach { line ->
                val text = line.text.trim()
                if (text.isNotEmpty()) sb.appendLine(text)
            }
        }
        return sb.toString().trimEnd() + "\n"
    }

    fun suggestedFileName(title: String): String {
        val cleaned = title
            .replace(Regex("[^a-zA-Z0-9._ -]"), "_")
            .trim()
            .ifBlank { "lyrics" }
        return "$cleaned.lrc"
    }
}
