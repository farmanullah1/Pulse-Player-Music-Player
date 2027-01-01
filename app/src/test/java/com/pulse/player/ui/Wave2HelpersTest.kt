package com.pulse.player.ui

import com.pulse.player.data.lyrics.LrcLine
import com.pulse.player.data.settings.WidgetLayoutStyle
import com.pulse.player.playback.Track
import com.pulse.player.system.LauncherShortcutAction
import com.pulse.player.system.LauncherShortcutIntentParser
import com.pulse.player.ui.util.LrcEditorHelpers
import com.pulse.player.ui.util.MetadataCleanupHelper
import com.pulse.player.ui.util.SearchQuickFilterState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Wave2HelpersTest {

    private fun sampleTrack(
        id: String,
        title: String,
        codec: String = "mp3",
        durationMs: Long = 180_000L,
        isFavorite: Boolean = false
    ) = Track(
        id = id,
        uri = "content://media/external/audio/media/$id",
        title = title,
        artist = "Artist",
        album = "Album",
        durationMs = durationMs,
        isFavorite = isFavorite,
        codec = codec
    )

    @Test
    fun lrcNudgeAndShiftClampAtZeroAndSkipUnstamped() {
        val lines = listOf(
            LrcLine(timeMs = 150L, text = "Intro"),
            LrcLine(timeMs = -1L, text = "Unstamped"),
            LrcLine(timeMs = 3000L, text = "Chorus")
        )
        val nudgedDown = LrcEditorHelpers.nudgeLineTimestamp(lines, 0, -500L)
        assertEquals(0L, nudgedDown[0].timeMs)
        assertEquals(-1L, nudgedDown[1].timeMs)

        val nudgedUnstamped = LrcEditorHelpers.nudgeLineTimestamp(lines, 1, 200L)
        assertEquals(-1L, nudgedUnstamped[1].timeMs)

        val shifted = LrcEditorHelpers.shiftAllStampedTimestamps(lines, 250L)
        assertEquals(400L, shifted[0].timeMs)
        assertEquals(-1L, shifted[1].timeMs)
        assertEquals(3250L, shifted[2].timeMs)
    }

    @Test
    fun lrcEditInsertDeleteAndSortWorkCleanly() {
        val base = listOf(
            LrcLine(timeMs = 5000L, text = "Second"),
            LrcLine(timeMs = -1L, text = "Pending"),
            LrcLine(timeMs = 1200L, text = "First")
        )
        val edited = LrcEditorHelpers.updateLineText(base, 0, "  Updated Second  ")
        assertEquals("Updated Second", edited[0].text)

        val inserted = LrcEditorHelpers.insertLineAfter(edited, 2, "Bridge")
        assertEquals(4, inserted.size)
        assertEquals("Bridge", inserted[3].text)
        assertEquals(-1L, inserted[3].timeMs)

        val deleted = LrcEditorHelpers.deleteLineAt(inserted, 1)
        assertEquals(3, deleted.size)

        val sorted = LrcEditorHelpers.sortLinesByTimestamp(deleted)
        assertEquals("First", sorted[0].text)
        assertEquals("Updated Second", sorted[1].text)
        assertEquals("Bridge", sorted[2].text)
    }

    @Test
    fun cleanMessyTitleStripsClutterAndUnderscores() {
        assertEquals(
            "Midnight Echoes",
            MetadataCleanupHelper.cleanMessyTitle("Midnight_Echoes_(Official Audio)")
        )
        assertEquals(
            "Solar Drift",
            MetadataCleanupHelper.cleanMessyTitle("Solar Drift [Official Music Video] - HD")
        )
        assertEquals(
            "Night Drive",
            MetadataCleanupHelper.cleanMessyTitle("Night_Drive.flac")
        )
        assertEquals(
            "Clean Title",
            MetadataCleanupHelper.cleanMessyTitle("Clean Title")
        )
    }

    @Test
    fun findMessyTitleSuggestionsOnlyFlagsChangedTitles() {
        val tracks = listOf(
            sampleTrack("1", "Clean Song"),
            sampleTrack("2", "Messy_Track_(Lyrics)"),
            sampleTrack("3", "Wave [4K]")
        )
        val suggestions = MetadataCleanupHelper.findMessyTitleSuggestions(tracks)
        assertEquals(2, suggestions.size)
        assertEquals("Messy Track", suggestions[0].newTitle)
        assertEquals("Wave", suggestions[1].newTitle)
    }

    @Test
    fun searchQuickFiltersMatchAllCriteria() {
        val shortFavFlac = sampleTrack("1", "Intro", codec = "flac", durationMs = 95_000L, isFavorite = true)
        val longMp3 = sampleTrack("2", "Odyssey", codec = "mp3", durationMs = 500_000L, isFavorite = false)

        val stateShort = SearchQuickFilterState(hiResOnly = true, favoritesOnly = true, withLyricsOnly = true, shortOnly = true)
        assertTrue(MetadataCleanupHelper.matchesSearchQuickFilters(shortFavFlac, stateShort, rating = 5, hasLyrics = true, hasBeenPlayed = false))
        assertFalse(MetadataCleanupHelper.matchesSearchQuickFilters(longMp3, stateShort, rating = 5, hasLyrics = true, hasBeenPlayed = false))

        val stateUnplayedLong = SearchQuickFilterState(unplayedOnly = true, longOnly = true, topRatedOnly = true)
        assertTrue(MetadataCleanupHelper.matchesSearchQuickFilters(longMp3, stateUnplayedLong, rating = 4, hasLyrics = false, hasBeenPlayed = false))
        assertFalse(MetadataCleanupHelper.matchesSearchQuickFilters(longMp3, stateUnplayedLong, rating = 4, hasLyrics = false, hasBeenPlayed = true))
        assertEquals(3, stateUnplayedLong.activeCount)
    }

    @Test
    fun quickMixesWidgetStyleAndRecentShortcutParseCorrectly() {
        assertEquals(WidgetLayoutStyle.QUICK_MIXES, WidgetLayoutStyle.fromId("quick_mixes"))
        assertEquals(
            LauncherShortcutAction.SHUFFLE_RECENT,
            LauncherShortcutIntentParser.parseAction(LauncherShortcutIntentParser.ACTION_SHUFFLE_RECENT)
        )
    }
}
