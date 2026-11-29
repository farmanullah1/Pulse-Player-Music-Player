package com.pulse.player.playback

import androidx.media3.common.C
import com.pulse.player.ui.components.formatDurationLabel
import com.pulse.player.ui.components.formatSeekAccessibilityDescription
import com.pulse.player.ui.components.formatTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeekGuardTest {

    @Test
    fun unknownOrZeroDuration_rejectsSeek() {
        assertNull(SeekPolicy.validateSeekTarget(isPrepared = true, isSeekable = true, durationMs = C.TIME_UNSET, targetMs = 5_000L))
        assertNull(SeekPolicy.validateSeekTarget(isPrepared = true, isSeekable = true, durationMs = -1L, targetMs = 5_000L))
        assertNull(SeekPolicy.validateSeekTarget(isPrepared = true, isSeekable = true, durationMs = 0L, targetMs = 0L))
    }

    @Test
    fun unpreparedOrUnseekableItem_rejectsSeek() {
        assertNull(SeekPolicy.validateSeekTarget(isPrepared = false, isSeekable = true, durationMs = 180_000L, targetMs = 10_000L))
        assertNull(SeekPolicy.validateSeekTarget(isPrepared = true, isSeekable = false, durationMs = 180_000L, targetMs = 10_000L))
    }

    @Test
    fun negativeTarget_rejected_andExactEndClampedToDurationMinusOneMs() {
        val duration = 120_000L
        assertNull(SeekPolicy.validateSeekTarget(isPrepared = true, isSeekable = true, durationMs = duration, targetMs = -1L))
        assertEquals(0L, SeekPolicy.validateSeekTarget(isPrepared = true, isSeekable = true, durationMs = duration, targetMs = 0L))
        assertEquals(60_000L, SeekPolicy.validateSeekTarget(isPrepared = true, isSeekable = true, durationMs = duration, targetMs = 60_000L))
        assertEquals(119_999L, SeekPolicy.validateSeekTarget(isPrepared = true, isSeekable = true, durationMs = duration, targetMs = duration))
        assertEquals(119_999L, SeekPolicy.validateSeekTarget(isPrepared = true, isSeekable = true, durationMs = duration, targetMs = duration + 5_000L))
        assertEquals(0L, SeekPolicy.clampSeekTarget(targetMs = 100L, durationMs = 1L))
        assertEquals(0L, SeekPolicy.clampSeekTarget(targetMs = 100L, durationMs = 0L))
    }

    @Test
    fun idempotentSeek_detectsDuplicateTargetsAndPendingCoalescedTargets() {
        assertTrue(SeekPolicy.isIdempotentSeek(targetMs = 45_000L, currentPositionMs = 45_000L, lastSeekTargetMs = null, hasPendingSeek = false))
        assertFalse(SeekPolicy.isIdempotentSeek(targetMs = 45_000L, currentPositionMs = 44_999L, lastSeekTargetMs = 45_000L, hasPendingSeek = false))
        assertTrue(SeekPolicy.isIdempotentSeek(targetMs = 90_000L, currentPositionMs = 10_000L, lastSeekTargetMs = 90_000L, hasPendingSeek = true))
        assertFalse(SeekPolicy.isIdempotentSeek(targetMs = 92_000L, currentPositionMs = 10_000L, lastSeekTargetMs = 90_000L, hasPendingSeek = true))
    }

    @Test
    fun playbackUiState_canScrubAndBufferedFractionRespectPreparedAndDuration() {
        assertFalse(PlaybackUiState(canSeek = true, isPrepared = false, durationMs = 180_000L).canScrub)
        assertFalse(PlaybackUiState(canSeek = false, isPrepared = true, durationMs = 180_000L).canScrub)
        assertFalse(PlaybackUiState(canSeek = true, isPrepared = true, durationMs = 0L).canScrub)
        assertTrue(PlaybackUiState(canSeek = true, isPrepared = true, durationMs = 180_000L).canScrub)

        assertEquals(0f, PlaybackUiState(durationMs = 0L, bufferedMs = 50_000L).bufferedFraction, 0.0001f)
        assertEquals(0.5f, PlaybackUiState(durationMs = 100_000L, bufferedMs = 50_000L).bufferedFraction, 0.0001f)
        assertEquals(1f, PlaybackUiState(durationMs = 100_000L, bufferedMs = 150_000L).bufferedFraction, 0.0001f)
    }

    @Test
    fun timeFormatting_handlesSubHourLongTracksPlaceholdersAndAccessibility() {
        assertEquals("0:00", formatTime(-500L))
        assertEquals("1:20", formatTime(80_000L))
        assertEquals("1:05:09", formatTime(3_909_000L))
        assertEquals("--:--", formatDurationLabel(0L))
        assertEquals("--:--", formatDurationLabel(-10L))
        assertEquals("3:45", formatDurationLabel(225_000L))
        assertEquals(
            "Playback position, 1 minute 20 seconds of 3 minutes 45 seconds",
            formatSeekAccessibilityDescription(80_000L, 225_000L)
        )
        assertEquals(
            "Playback position, unknown duration",
            formatSeekAccessibilityDescription(0L, 0L)
        )
    }
}
