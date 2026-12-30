package com.pulse.player.playback

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

enum class QuizMode(val label: String) {
    TITLE("Guess Title"),
    ARTIST("Guess Artist")
}

enum class QuizAnswerState {
    WAITING,
    CORRECT,
    WRONG
}

@Immutable
data class QuizOption(
    val id: String,
    val primaryText: String,
    val secondaryText: String
)

@Immutable
data class QuizRound(
    val roundNumber: Int,
    val target: Track,
    val snippetStartMs: Long,
    val options: List<QuizOption>,
    val correctOptionId: String
)

@Immutable
data class QuizPlaybackRestorePoint(
    val queue: List<Track>,
    val index: Int,
    val positionMs: Long,
    val wasPlaying: Boolean
)

@Immutable
data class QuizState(
    val mode: QuizMode = QuizMode.TITLE,
    val totalRounds: Int = 6,
    val roundIndex: Int = 0,
    val currentRound: QuizRound? = null,
    val selectedOptionId: String? = null,
    val answerState: QuizAnswerState = QuizAnswerState.WAITING,
    val score: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val correctCount: Int = 0,
    val isFinished: Boolean = false,
    val restorePoint: QuizPlaybackRestorePoint? = null,
    val usedTrackIds: Set<String> = emptySet()
)

object QuizGenerator {
    const val SNIPPET_DURATION_MS = 7_000L
    const val MIN_TRACK_DURATION_MS = 12_000L
    const val MIN_LIBRARY_SIZE = 4

    fun eligibleTracks(tracks: List<Track>, mode: QuizMode): List<Track> {
        val playable = tracks.filter { it.uri.isNotBlank() && it.durationMs >= MIN_TRACK_DURATION_MS }
        val pool = if (playable.size >= MIN_LIBRARY_SIZE) playable else tracks.filter { it.uri.isNotBlank() }
        return if (mode == QuizMode.ARTIST) {
            pool.filter { it.artist.isNotBlank() && !it.artist.equals("Unknown Artist", ignoreCase = true) }
        } else {
            pool
        }
    }

    fun safeSnippetStartMs(durationMs: Long, random: Random = Random.Default): Long {
        if (durationMs <= SNIPPET_DURATION_MS + 4_000L) return 0L
        val minStart = (durationMs * 0.18).toLong().coerceAtLeast(2_000L)
        val maxStart = (durationMs - SNIPPET_DURATION_MS - 2_000L).coerceAtLeast(minStart)
        return if (maxStart <= minStart) minStart else random.nextLong(minStart, maxStart + 1L)
    }

    fun computeRoundPoints(streakAfterCorrect: Int): Int {
        val base = 100
        val bonus = (streakAfterCorrect - 1).coerceAtLeast(0).coerceAtMost(5) * 25
        return base + bonus
    }

    fun generateRound(
        tracks: List<Track>,
        mode: QuizMode,
        roundNumber: Int,
        usedIds: Set<String>,
        random: Random = Random.Default
    ): QuizRound? {
        val pool = eligibleTracks(tracks, mode)
        if (pool.size < MIN_LIBRARY_SIZE) return null

        val unused = pool.filterNot { it.id in usedIds }
        val target = (if (unused.isNotEmpty()) unused else pool).random(random)

        val distractors = if (mode == QuizMode.ARTIST) {
            val distinctArtists = pool
                .filterNot { it.artist.equals(target.artist, ignoreCase = true) }
                .distinctBy { it.artist.trim().lowercase() }
            if (distinctArtists.size < 3) {
                pool.filterNot { it.id == target.id }.shuffled(random).take(3)
            } else {
                distinctArtists.shuffled(random).take(3)
            }
        } else {
            pool.filterNot { it.id == target.id }.shuffled(random).take(3)
        }

        val optionTracks = (distractors + target).shuffled(random)
        val options = optionTracks.map { t ->
            if (mode == QuizMode.ARTIST) {
                QuizOption(
                    id = t.id,
                    primaryText = t.artist,
                    secondaryText = if (t.id == target.id) "Matches this clip" else "Artist choice"
                )
            } else {
                QuizOption(
                    id = t.id,
                    primaryText = t.title,
                    secondaryText = t.artist.ifBlank { "Local Track" }
                )
            }
        }

        return QuizRound(
            roundNumber = roundNumber,
            target = target,
            snippetStartMs = safeSnippetStartMs(target.durationMs, random),
            options = options,
            correctOptionId = target.id
        )
    }
}

object QuizSessionController {
    private val _state = MutableStateFlow(QuizState())
    val state: StateFlow<QuizState> = _state.asStateFlow()

    fun startSession(
        tracks: List<Track>,
        mode: QuizMode,
        restorePoint: QuizPlaybackRestorePoint? = null,
        totalRounds: Int = 6
    ): Boolean {
        val eligible = QuizGenerator.eligibleTracks(tracks, mode)
        if (eligible.size < QuizGenerator.MIN_LIBRARY_SIZE) return false
        val rounds = totalRounds.coerceAtMost(eligible.size.coerceAtLeast(1)).coerceAtLeast(1)
        val firstRound = QuizGenerator.generateRound(tracks, mode, roundNumber = 1, usedIds = emptySet())
            ?: return false
        _state.value = QuizState(
            mode = mode,
            totalRounds = rounds,
            roundIndex = 1,
            currentRound = firstRound,
            restorePoint = restorePoint,
            usedTrackIds = setOf(firstRound.target.id)
        )
        return true
    }

    fun submitAnswer(optionId: String): QuizAnswerState {
        val cur = _state.value
        val round = cur.currentRound ?: return QuizAnswerState.WAITING
        if (cur.answerState != QuizAnswerState.WAITING) return cur.answerState

        val isCorrect = optionId == round.correctOptionId
        val nextStreak = if (isCorrect) cur.streak + 1 else 0
        val earned = if (isCorrect) QuizGenerator.computeRoundPoints(nextStreak) else 0
        val result = if (isCorrect) QuizAnswerState.CORRECT else QuizAnswerState.WRONG
        _state.value = cur.copy(
            selectedOptionId = optionId,
            answerState = result,
            score = cur.score + earned,
            streak = nextStreak,
            bestStreak = maxOf(cur.bestStreak, nextStreak),
            correctCount = if (isCorrect) cur.correctCount + 1 else cur.correctCount
        )
        return result
    }

    fun advanceRound(tracks: List<Track>): Boolean {
        val cur = _state.value
        if (cur.roundIndex >= cur.totalRounds) {
            _state.value = cur.copy(isFinished = true)
            return false
        }
        val nextRound = QuizGenerator.generateRound(
            tracks = tracks,
            mode = cur.mode,
            roundNumber = cur.roundIndex + 1,
            usedIds = cur.usedTrackIds
        ) ?: run {
            _state.value = cur.copy(isFinished = true)
            return false
        }
        _state.value = cur.copy(
            roundIndex = cur.roundIndex + 1,
            currentRound = nextRound,
            selectedOptionId = null,
            answerState = QuizAnswerState.WAITING,
            usedTrackIds = cur.usedTrackIds + nextRound.target.id
        )
        return true
    }

    fun clearSession(): QuizPlaybackRestorePoint? {
        val restore = _state.value.restorePoint
        _state.value = QuizState()
        return restore
    }

    fun resetForTest() {
        _state.value = QuizState()
    }
}
