package com.pulse.player.library

import androidx.compose.runtime.Immutable
import com.pulse.player.playback.Track
import kotlin.random.Random

enum class BlendMode(val label: String, val subtitle: String) {
    INTERLEAVED("Interleaved", "Strict A · B alternating flow"),
    BALANCED("Balanced", "Weight shorter pool smoothly"),
    FRESH_SHUFFLE("Fresh Shuffle", "Randomized blend without repeats")
}

@Immutable
data class CommuteMixResult(
    val tracks: List<Track>,
    val totalDurationMs: Long,
    val skippedDuplicates: Int,
    val targetDurationMs: Long
)

object CommuteMixPlanner {
    val TARGET_MINUTES = listOf(15, 30, 45, 60)

    fun build(
        poolA: List<Track>,
        poolB: List<Track>,
        blendMode: BlendMode,
        targetMinutes: Int,
        avoidDuplicates: Boolean = true,
        seed: Long = 42L
    ): CommuteMixResult {
        val targetMs = targetMinutes.coerceIn(5, 180) * 60_000L
        val rng = Random(seed)

        val candidates: List<Track> = when (blendMode) {
            BlendMode.INTERLEAVED -> interleave(poolA, poolB)
            BlendMode.BALANCED -> balancedBlend(poolA, poolB)
            BlendMode.FRESH_SHUFFLE -> (poolA + poolB).shuffled(rng)
        }

        val seenIds = HashSet<String>()
        val selected = mutableListOf<Track>()
        var totalMs = 0L
        var skippedDuplicates = 0

        for (track in candidates) {
            if (avoidDuplicates && !seenIds.add(track.id)) {
                skippedDuplicates++
                continue
            }
            val dur = track.durationMs.coerceAtLeast(0L)
            if (selected.isNotEmpty() && totalMs + dur > targetMs + 90_000L) {
                continue
            }
            selected.add(track)
            totalMs += dur
            if (totalMs >= targetMs) break
        }

        return CommuteMixResult(
            tracks = selected,
            totalDurationMs = totalMs,
            skippedDuplicates = skippedDuplicates,
            targetDurationMs = targetMs
        )
    }

    private fun interleave(a: List<Track>, b: List<Track>): List<Track> {
        val out = mutableListOf<Track>()
        val maxLen = maxOf(a.size, b.size)
        for (i in 0 until maxLen) {
            if (i < a.size) out.add(a[i])
            if (i < b.size) out.add(b[i])
        }
        return out
    }

    private fun balancedBlend(a: List<Track>, b: List<Track>): List<Track> {
        if (a.isEmpty()) return b
        if (b.isEmpty()) return a
        val out = mutableListOf<Track>()
        val total = a.size + b.size
        var i = 0
        var j = 0
        while (i < a.size || j < b.size) {
            val ratioA = if (i + j == 0) 0.0 else i.toDouble() / (i + j).toDouble()
            val targetRatioA = a.size.toDouble() / total.toDouble()
            val pickA = when {
                i >= a.size -> false
                j >= b.size -> true
                else -> ratioA <= targetRatioA
            }
            if (pickA) out.add(a[i++]) else out.add(b[j++])
        }
        return out
    }
}
