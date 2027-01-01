package com.pulse.player.ui.util

import com.pulse.player.data.lyrics.LrcLine

/**
 * Pure, testable editing utilities for LRC lyric lines and timing adjustments.
 */
object LrcEditorHelpers {

    /**
     * Nudges a single stamped line's timestamp by [deltaMs], clamped to >= 0.
     * Unstamped lines (`timeMs < 0L`) are left unchanged.
     */
    fun nudgeLineTimestamp(lines: List<LrcLine>, index: Int, deltaMs: Long): List<LrcLine> {
        if (index !in lines.indices) return lines
        val target = lines[index]
        if (target.timeMs < 0L) return lines
        val updated = target.copy(timeMs = (target.timeMs + deltaMs).coerceAtLeast(0L))
        return lines.toMutableList().apply { this[index] = updated }
    }

    /**
     * Shifts all stamped lines (`timeMs >= 0L`) by [deltaMs], clamped to >= 0.
     */
    fun shiftAllStampedTimestamps(lines: List<LrcLine>, deltaMs: Long): List<LrcLine> {
        if (deltaMs == 0L || lines.none { it.timeMs >= 0L }) return lines
        return lines.map { line ->
            if (line.timeMs >= 0L) {
                line.copy(timeMs = (line.timeMs + deltaMs).coerceAtLeast(0L))
            } else {
                line
            }
        }
    }

    /**
     * Updates the text of the line at [index]. Blank text is ignored so accidental clears don't corrupt the list.
     */
    fun updateLineText(lines: List<LrcLine>, index: Int, newText: String): List<LrcLine> {
        val cleaned = newText.trim()
        if (index !in lines.indices || cleaned.isEmpty()) return lines
        return lines.toMutableList().apply {
            this[index] = this[index].copy(text = cleaned)
        }
    }

    /**
     * Inserts a new unstamped line immediately after [afterIndex], or at index 0 if the list is empty / negative index.
     */
    fun insertLineAfter(lines: List<LrcLine>, afterIndex: Int, text: String): List<LrcLine> {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return lines
        val insertAt = if (lines.isEmpty() || afterIndex < 0) 0 else (afterIndex + 1).coerceAtMost(lines.size)
        return lines.toMutableList().apply {
            add(insertAt, LrcLine(timeMs = -1L, text = cleaned))
        }
    }

    /**
     * Removes the line at [index] if valid.
     */
    fun deleteLineAt(lines: List<LrcLine>, index: Int): List<LrcLine> {
        if (index !in lines.indices) return lines
        return lines.toMutableList().apply { removeAt(index) }
    }

    /**
     * Stably sorts stamped lines ascending by timestamp while preserving unstamped lines at the end in original order.
     */
    fun sortLinesByTimestamp(lines: List<LrcLine>): List<LrcLine> {
        if (lines.size <= 1) return lines
        val stamped = lines.filter { it.timeMs >= 0L }.sortedBy { it.timeMs }
        val unstamped = lines.filter { it.timeMs < 0L }
        return stamped + unstamped
    }
}
