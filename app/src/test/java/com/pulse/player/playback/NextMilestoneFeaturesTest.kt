package com.pulse.player.playback

import com.pulse.player.data.db.ArtistStat
import com.pulse.player.data.db.PlaylistEntity
import com.pulse.player.data.db.TrackEntity
import com.pulse.player.library.CircadianBreakdown
import com.pulse.player.library.RecapAnalytics
import com.pulse.player.library.SmartFlowPlanner
import com.pulse.player.library.StreakStats
import com.pulse.player.library.WrappedSlide
import com.pulse.player.library.WrappedStoryBuilder
import com.pulse.player.ui.util.CommandPaletteMatcher
import com.pulse.player.ui.util.PaletteEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

class NextMilestoneFeaturesTest {

    @Before
    fun setUp() {
        FocusTimerEngine.resetForTest()
        QuizSessionController.resetForTest()
    }

    private fun track(id: String, title: String, artist: String, album: String = "Alb", durMs: Long = 180_000L) =
        Track(
            id = id,
            title = title,
            artist = artist,
            album = album,
            durationMs = durMs,
            uri = "content://media/$id",
            isFavorite = false
        )

    @Test
    fun focusTimerMath_transitionsToLongBreakOnFourthSession() {
        val (p1, c1) = FocusTimerMath.nextPhaseAfter(FocusPhase.FOCUS, 0)
        assertEquals(FocusPhase.SHORT_BREAK, p1)
        assertEquals(1, c1)

        val (p4, c4) = FocusTimerMath.nextPhaseAfter(FocusPhase.FOCUS, 3)
        assertEquals(FocusPhase.LONG_BREAK, p4)
        assertEquals(4, c4)

        val (back, cAfter) = FocusTimerMath.nextPhaseAfter(FocusPhase.LONG_BREAK, 4)
        assertEquals(FocusPhase.FOCUS, back)
        assertEquals(4, cAfter)

        assertEquals("25:00", FocusTimerMath.formatClock(FocusTimerMath.durationSeconds(FocusPreset.CLASSIC_25_5, FocusPhase.FOCUS)))
        assertEquals(0.5f, FocusTimerMath.progressOf(50, 100), 0.0001f)
    }

    @Test
    fun wrappedStoryBuilder_handlesEmptyAndPopulatedRecaps() {
        val emptyAnalytics = RecapAnalytics(
            dailyPoints = emptyList(),
            peakDayOfMonth = null,
            peakDayMs = 0L,
            activeDaysCount = 0,
            circadian = CircadianBreakdown(0, 0, 0, 0),
            topGenres = emptyList()
        )
        val emptySlides = WrappedStoryBuilder.build(
            periodTitle = "December",
            totalMs = 0L,
            topTracks = emptyList(),
            topArtists = emptyList(),
            badges = emptyList(),
            analytics = emptyAnalytics,
            streaks = StreakStats()
        )
        assertEquals(1, emptySlides.size)
        assertTrue(emptySlides.first() is WrappedSlide.Empty)

        val sampleEntity = TrackEntity(
            id = "t1",
            uri = "content://t1",
            displayName = "t1.mp3",
            title = "Midnight Pulse",
            artist = "Nova",
            album = "Neon",
            durationMs = 210_000L,
            sizeBytes = 5_000_000L,
            folderPath = "/music",
            dateAddedMs = 1_000_000L
        )
        val slides = WrappedStoryBuilder.build(
            periodTitle = "December 2026",
            totalMs = 3 * 3_600_000L,
            topTracks = listOf(sampleEntity to 22),
            topArtists = listOf(ArtistStat("Nova", 22, 3 * 3_600_000L)),
            badges = listOf("Night Owl"),
            analytics = emptyAnalytics.copy(
                circadian = CircadianBreakdown(10_000, 10_000, 10_000, 500_000),
                distinctTracks = 12,
                distinctArtists = 4
            ),
            streaks = StreakStats(currentDays = 6, bestDays = 10, activeDays = 14)
        )
        assertEquals(6, slides.size)
        assertTrue(slides.any { it is WrappedSlide.TopTrack })
        assertTrue(slides.any { it is WrappedSlide.TopArtist })
        val personaSlide = slides.filterIsInstance<WrappedSlide.TimeAndPersona>().first()
        assertEquals("The Devoted Looper", personaSlide.persona.title)
    }

    @Test
    fun quizGeneratorAndSession_produceUniqueOptionsAndTrackStreak() {
        val lib = listOf(
            track("1", "Starlight", "Alpha"),
            track("2", "Horizon", "Beta"),
            track("3", "Echoes", "Gamma"),
            track("4", "Drift", "Delta"),
            track("5", "Waves", "Epsilon")
        )
        val round = QuizGenerator.generateRound(lib, QuizMode.TITLE, 1, emptySet(), Random(42))
        assertNotNull(round)
        assertEquals(4, round!!.options.size)
        assertEquals(4, round.options.map { it.id }.toSet().size)
        assertTrue(round.options.any { it.id == round.correctOptionId })

        assertFalse(QuizSessionController.startSession(lib.take(2), QuizMode.TITLE))
        assertTrue(QuizSessionController.startSession(lib, QuizMode.TITLE, totalRounds = 3))
        val activeRound = QuizSessionController.state.value.currentRound!!
        assertEquals(QuizAnswerState.CORRECT, QuizSessionController.submitAnswer(activeRound.correctOptionId))
        assertEquals(100, QuizSessionController.state.value.score)
        assertEquals(1, QuizSessionController.state.value.streak)
        assertTrue(QuizSessionController.advanceRound(lib))
        assertEquals(2, QuizSessionController.state.value.roundIndex)
    }

    @Test
    fun smartFlowPlanner_spacesAdjacentSameArtistAndSamplesCurve() {
        val anchor = track("a0", "Intro", "Nova", "Set1", 180_000L)
        val upcoming = listOf(
            track("a1", "Part 2", "Nova", "Set1", 185_000L),
            track("a2", "Part 3", "Nova", "Set2", 190_000L),
            track("b1", "Breeze", "Kairo", "Coast", 182_000L),
            track("c1", "Sky", "Vesper", "Cloud", 188_000L)
        )
        val result = SmartFlowPlanner.reorderUpcoming(anchor, upcoming)
        assertTrue(result.changed)
        assertTrue(result.artistRepeatsAvoided >= 1)
        assertFalse(result.reorderedUpcoming.first().artist == "Nova")

        val curve = SmartFlowPlanner.sampleCrossfadeCurves(equalPower = true, steps = 11)
        assertEquals(11, curve.size)
        assertEquals(1f, curve.first().outgoingGain, 0.01f)
        assertEquals(0f, curve.first().incomingGain, 0.01f)
        assertEquals(0f, curve.last().outgoingGain, 0.01f)
        assertEquals(1f, curve.last().incomingGain, 0.01f)
    }

    @Test
    fun commandPaletteMatcher_ranksAndFiltersAcrossCategories() {
        val actions = listOf(
            PaletteEntry.Action("timer", "Focus Timer", "Pomodoro clock", "timer", onInvoke = {}),
            PaletteEntry.Action("quiz", "Guess the Song", "Offline game", "quiz", onInvoke = {})
        )
        val playlists = listOf(
            PlaylistEntity(id = 7, name = "Focus Flow", createdAtMs = 1L)
        )
        val songs = listOf(
            track("s1", "Focus Mode", "Pulse Synth"),
            track("s2", "Ocean Drift", "Wave Lab")
        )

        val matched = CommandPaletteMatcher.filter("focus", actions, playlists, songs)
        assertEquals(3, matched.size)
        assertEquals("timer", matched[0].key)
        assertEquals("playlist_7", matched[1].key)
        assertEquals("track_s1", matched[2].key)
    }
}
