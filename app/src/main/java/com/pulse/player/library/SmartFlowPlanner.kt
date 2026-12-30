package com.pulse.player.library

import androidx.compose.runtime.Immutable
import com.pulse.player.playback.ReplayGainCalculator
import com.pulse.player.playback.Track
import kotlin.math.abs
import kotlin.math.max

@Immutable
data class TransitionCompatibility(
    val score: Int,
    val label: String,
    val badges: List<String>
)

@Immutable
data class CrossfadeCurveSample(
    val progress: Float,
    val outgoingGain: Float,
    val incomingGain: Float
)

@Immutable
data class SmartFlowResult(
    val reorderedUpcoming: List<Track>,
    val changed: Boolean,
    val artistRepeatsAvoided: Int
)

/**
 * Pure offline planner powering the Queue Sheet's DJ Transition Preview card
 * and one-tap Smart Flow upcoming-queue reorderer.
 */
object SmartFlowPlanner {

    fun analyzeTransition(current: Track, next: Track, crossfadeSeconds: Int): TransitionCompatibility {
        val sameArtist = current.artist.isNotBlank() &&
            current.artist.equals(next.artist, ignoreCase = true)
        val sameAlbum = current.album.isNotBlank() &&
            current.album.equals(next.album, ignoreCase = true)

        val maxDur = max(current.durationMs, next.durationMs).coerceAtLeast(1L)
        val durDiffRatio = abs(current.durationMs - next.durationMs).toFloat() / maxDur.toFloat()
        val lengthMatched = durDiffRatio <= 0.25f

        var score = 70
        val badges = mutableListOf<String>()
        if (sameAlbum) {
            score += 20
            badges += "Same Album"
        } else if (sameArtist) {
            score += 12
            badges += "Same Artist"
        } else {
            badges += "Fresh Artist"
        }

        if (lengthMatched) {
            score += 10
            badges += "Balanced Pace"
        }

        badges += if (crossfadeSeconds > 0) "${crossfadeSeconds}s Blend" else "Gapless Cut"

        val clampedScore = score.coerceIn(0, 100)
        val label = when {
            clampedScore >= 90 -> "Seamless"
            clampedScore >= 78 -> "Smooth"
            else -> "Dynamic"
        }
        return TransitionCompatibility(
            score = clampedScore,
            label = label,
            badges = badges
        )
    }

    fun sampleCrossfadeCurves(
        equalPower: Boolean,
        steps: Int = 28
    ): List<CrossfadeCurveSample> {
        val count = steps.coerceAtLeast(4)
        return List(count) { i ->
            val p = i.toFloat() / (count - 1).toFloat()
            val (outGain, inGain) = ReplayGainCalculator.crossfadeGains(p, equalPower)
            CrossfadeCurveSample(
                progress = p,
                outgoingGain = outGain.coerceIn(0f, 1f),
                incomingGain = inGain.coerceIn(0f, 1f)
            )
        }
    }

    fun countAdjacentArtistRepeats(tracks: List<Track>): Int {
        var repeats = 0
        for (i in 1 until tracks.size) {
            val prev = tracks[i - 1].artist.trim().lowercase()
            val cur = tracks[i].artist.trim().lowercase()
            if (prev.isNotEmpty() && prev == cur) repeats++
        }
        return repeats
    }

    /**
     * Deterministically reorders ONLY the upcoming tracks so consecutive songs minimize
     * jarring duration leaps and avoid back-to-back tracks by the same artist when alternatives exist.
     */
    fun reorderUpcoming(anchor: Track?, upcoming: List<Track>): SmartFlowResult {
        if (upcoming.size <= 1) {
            return SmartFlowResult(upcoming, changed = false, artistRepeatsAvoided = 0)
        }

        val beforeRepeats = countAdjacentArtistRepeats(listOfNotNull(anchor) + upcoming)
        val remaining = upcoming.toMutableList()
        val ordered = mutableListOf<Track>()
        var lastTrack: Track? = anchor

        while (remaining.isNotEmpty()) {
            val prev = lastTrack
            val bestIdx = if (prev == null) {
                0
            } else {
                var chosen = 0
                var bestCost = Double.MAX_VALUE
                for (i in remaining.indices) {
                    val cand = remaining[i]
                    val sameArtistPenalty = if (
                        prev.artist.isNotBlank() &&
                        prev.artist.equals(cand.artist, ignoreCase = true)
                    ) 1.5 else 0.0
                    val sameAlbumBonus = if (
                        prev.album.isNotBlank() &&
                        prev.album.equals(cand.album, ignoreCase = true)
                    ) -0.15 else 0.0
                    val maxDur = max(prev.durationMs, cand.durationMs).coerceAtLeast(1L)
                    val durJumpPenalty = abs(prev.durationMs - cand.durationMs).toDouble() / maxDur.toDouble()
                    val cost = sameArtistPenalty + durJumpPenalty + sameAlbumBonus
                    if (cost < bestCost) {
                        bestCost = cost
                        chosen = i
                    }
                }
                chosen
            }
            val picked = remaining.removeAt(bestIdx)
            ordered += picked
            lastTrack = picked
        }

        val afterRepeats = countAdjacentArtistRepeats(listOfNotNull(anchor) + ordered)
        val changed = ordered.map { it.id } != upcoming.map { it.id }
        return SmartFlowResult(
            reorderedUpcoming = ordered,
            changed = changed,
            artistRepeatsAvoided = (beforeRepeats - afterRepeats).coerceAtLeast(0)
        )
    }
}
