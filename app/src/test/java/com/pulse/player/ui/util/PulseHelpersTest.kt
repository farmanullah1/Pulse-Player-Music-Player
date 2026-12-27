package com.pulse.player.ui.util

import com.pulse.player.data.lyrics.LrcLine
import com.pulse.player.data.settings.HapticStrength
import com.pulse.player.data.settings.SeekStepPreset
import com.pulse.player.data.settings.ShareCardTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PulseHelpersTest {

    @Test
    fun findMatchRanges_emptyOrBlank_returnsEmpty() {
        assertTrue(findMatchRanges("", "pulse").isEmpty())
        assertTrue(findMatchRanges("Midnight Echoes", "").isEmpty())
        assertTrue(findMatchRanges("Midnight Echoes", "   ").isEmpty())
    }

    @Test
    fun findMatchRanges_singleAndCaseInsensitive() {
        val ranges = findMatchRanges("Midnight Echoes", "echo")
        assertEquals(listOf(9..12), ranges)
    }

    @Test
    fun findMatchRanges_multiWordAndMergingOverlaps() {
        val multi = findMatchRanges("Pulse Music Player", "pulse music")
        assertEquals(listOf(0..4, 6..10), multi)

        val overlap = findMatchRanges("Pulse Music Player", "pul lse")
        assertEquals(listOf(0..4), overlap)

        val separate = findMatchRanges("Starlight Boulevard", "star boul")
        assertEquals(listOf(0..3, 10..13), separate)
    }

    @Test
    fun shiftSyncedTimestamps_shiftsSyncedAndClampsZero_preservesUnsynced() {
        val lines = listOf(
            LrcLine(timeMs = -1L, text = "Intro"),
            LrcLine(timeMs = 100L, text = "Line 1"),
            LrcLine(timeMs = 2000L, text = "Line 2")
        )

        val shiftedBack = shiftSyncedTimestamps(lines, -250L)
        assertEquals(-1L, shiftedBack[0].timeMs)
        assertEquals(0L, shiftedBack[1].timeMs)
        assertEquals(1750L, shiftedBack[2].timeMs)

        val shiftedFwd = shiftSyncedTimestamps(lines, 250L)
        assertEquals(-1L, shiftedFwd[0].timeMs)
        assertEquals(350L, shiftedFwd[1].timeMs)
        assertEquals(2250L, shiftedFwd[2].timeMs)
    }

    @Test
    fun validateAbLoopBounds_checksAllEdgeCases() {
        assertTrue(validateAbLoopBounds(startMs = 1000L, endMs = 5000L, durationMs = 10_000L))
        assertFalse(validateAbLoopBounds(startMs = null, endMs = 5000L, durationMs = 10_000L))
        assertFalse(validateAbLoopBounds(startMs = 1000L, endMs = null, durationMs = 10_000L))
        assertFalse(validateAbLoopBounds(startMs = 5000L, endMs = 4000L, durationMs = 10_000L))
        assertFalse(validateAbLoopBounds(startMs = 1000L, endMs = 1100L, durationMs = 10_000L))
        assertFalse(validateAbLoopBounds(startMs = -10L, endMs = 5000L, durationMs = 10_000L))
        assertFalse(validateAbLoopBounds(startMs = 1000L, endMs = 12_000L, durationMs = 10_000L))
        assertFalse(validateAbLoopBounds(startMs = 0L, endMs = 500L, durationMs = 0L))
    }

    @Test
    fun settingsEnums_fallbacksWork() {
        assertEquals(HapticStrength.OFF, HapticStrength.fromId("off"))
        assertEquals(HapticStrength.CRISP, HapticStrength.fromId("CRISP"))
        assertEquals(HapticStrength.LIGHT, HapticStrength.fromId("unknown"))

        assertEquals(SeekStepPreset.SEC_5, SeekStepPreset.fromSeconds(5))
        assertEquals(SeekStepPreset.SEC_30, SeekStepPreset.fromSeconds(30))
        assertEquals(SeekStepPreset.SEC_10, SeekStepPreset.fromSeconds(99))
        assertEquals(15_000L, SeekStepPreset.SEC_15.millis)

        assertEquals(ShareCardTheme.MIDNIGHT, ShareCardTheme.fromId("midnight"))
        assertEquals(ShareCardTheme.VINYL_WARM, ShareCardTheme.fromId("vinyl_warm"))
        assertEquals(ShareCardTheme.DAYLIGHT, ShareCardTheme.fromId("daylight"))
        assertEquals(ShareCardTheme.ACTIVE, ShareCardTheme.fromId(null))
    }
}
