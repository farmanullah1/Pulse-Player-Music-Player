package com.pulse.player.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualAndGestureModelsTest {

    @Test
    fun visualizerStyle_parsesValidIdsFallsBackAndCycles() {
        assertEquals(VisualizerStyle.BARS, VisualizerStyle.fromId(null))
        assertEquals(VisualizerStyle.BARS, VisualizerStyle.fromId("unknown"))
        assertEquals(VisualizerStyle.WAVE, VisualizerStyle.fromId("wave"))
        assertEquals(VisualizerStyle.CIRCLE, VisualizerStyle.fromId(" CIRCLE "))
        assertEquals(VisualizerStyle.DOTS, VisualizerStyle.fromId("dots"))

        assertEquals(VisualizerStyle.WAVE, VisualizerStyle.next(VisualizerStyle.BARS))
        assertEquals(VisualizerStyle.CIRCLE, VisualizerStyle.next(VisualizerStyle.WAVE))
        assertEquals(VisualizerStyle.DOTS, VisualizerStyle.next(VisualizerStyle.CIRCLE))
        assertEquals(VisualizerStyle.BARS, VisualizerStyle.next(VisualizerStyle.DOTS))
    }

    @Test
    fun trackSwipeAction_parsesIdsAndPreservesProvidedDefault() {
        assertEquals(TrackSwipeAction.PLAY_NEXT, TrackSwipeAction.fromId("play_next", TrackSwipeAction.NONE))
        assertEquals(TrackSwipeAction.ADD_TO_QUEUE, TrackSwipeAction.fromId("ADD_TO_QUEUE", TrackSwipeAction.NONE))
        assertEquals(TrackSwipeAction.TOGGLE_FAVORITE, TrackSwipeAction.fromId("toggle_favorite", TrackSwipeAction.NONE))
        assertEquals(TrackSwipeAction.ADD_TO_PLAYLIST, TrackSwipeAction.fromId("add_to_playlist", TrackSwipeAction.NONE))
        assertEquals(TrackSwipeAction.NONE, TrackSwipeAction.fromId("none", TrackSwipeAction.PLAY_NEXT))
        assertEquals(TrackSwipeAction.TOGGLE_FAVORITE, TrackSwipeAction.fromId("bogus", TrackSwipeAction.TOGGLE_FAVORITE))
    }

    @Test
    fun artworkGestureAction_parsesIdsAndPreservesProvidedDefault() {
        assertEquals(ArtworkGestureAction.NONE, ArtworkGestureAction.fromId("none", ArtworkGestureAction.PLAY_PAUSE))
        assertEquals(ArtworkGestureAction.PLAY_PAUSE, ArtworkGestureAction.fromId("play_pause", ArtworkGestureAction.NONE))
        assertEquals(ArtworkGestureAction.TOGGLE_LYRICS, ArtworkGestureAction.fromId("toggle_lyrics", ArtworkGestureAction.NONE))
        assertEquals(ArtworkGestureAction.AUDIO_CONTROLS, ArtworkGestureAction.fromId("audio_controls", ArtworkGestureAction.NONE))
        assertEquals(ArtworkGestureAction.SONG_DETAILS, ArtworkGestureAction.fromId("song_details", ArtworkGestureAction.NONE))
        assertEquals(ArtworkGestureAction.TOGGLE_FAVORITE, ArtworkGestureAction.fromId("toggle_favorite", ArtworkGestureAction.NONE))
        assertEquals(ArtworkGestureAction.OPEN_QUEUE, ArtworkGestureAction.fromId("open_queue", ArtworkGestureAction.NONE))
        assertEquals(ArtworkGestureAction.SONG_DETAILS, ArtworkGestureAction.fromId("missing", ArtworkGestureAction.SONG_DETAILS))
    }

    @Test
    fun visualMotionPolicy_gatesBatterySaverReducedMotionAndStaticIntensity() {
        assertTrue(VisualMotionPolicy.isVisualizerMotionAllowed(enabled = true, reducedMotion = false, powerSaveMode = false, animationIntensity = 2))
        assertTrue(VisualMotionPolicy.isVisualizerMotionAllowed(enabled = true, reducedMotion = false, powerSaveMode = false, animationIntensity = 1))
        assertFalse(VisualMotionPolicy.isVisualizerMotionAllowed(enabled = false, reducedMotion = false, powerSaveMode = false, animationIntensity = 2))
        assertFalse(VisualMotionPolicy.isVisualizerMotionAllowed(enabled = true, reducedMotion = true, powerSaveMode = false, animationIntensity = 2))
        assertFalse(VisualMotionPolicy.isVisualizerMotionAllowed(enabled = true, reducedMotion = false, powerSaveMode = true, animationIntensity = 2))
        assertFalse(VisualMotionPolicy.isVisualizerMotionAllowed(enabled = true, reducedMotion = false, powerSaveMode = false, animationIntensity = 0))

        assertTrue(VisualMotionPolicy.isPartyModeActive(partyModeEnabled = true, isPlaying = true, reducedMotion = false, powerSaveMode = false, animationIntensity = 2))
        assertFalse(VisualMotionPolicy.isPartyModeActive(partyModeEnabled = false, isPlaying = true, reducedMotion = false, powerSaveMode = false, animationIntensity = 2))
        assertFalse(VisualMotionPolicy.isPartyModeActive(partyModeEnabled = true, isPlaying = false, reducedMotion = false, powerSaveMode = false, animationIntensity = 2))
        assertFalse(VisualMotionPolicy.isPartyModeActive(partyModeEnabled = true, isPlaying = true, reducedMotion = false, powerSaveMode = true, animationIntensity = 2))
        assertFalse(VisualMotionPolicy.isPartyModeActive(partyModeEnabled = true, isPlaying = true, reducedMotion = true, powerSaveMode = false, animationIntensity = 2))
        assertFalse(VisualMotionPolicy.isPartyModeActive(partyModeEnabled = true, isPlaying = true, reducedMotion = false, powerSaveMode = false, animationIntensity = 0))
    }

    @Test
    fun visualMotionPolicy_scalesDurationAndAmplitudeByIntensity() {
        assertEquals(0f, VisualMotionPolicy.durationScaleForIntensity(0, reducedMotion = false, powerSaveMode = false), 0.0001f)
        assertEquals(0f, VisualMotionPolicy.durationScaleForIntensity(2, reducedMotion = true, powerSaveMode = false), 0.0001f)
        assertEquals(0f, VisualMotionPolicy.durationScaleForIntensity(2, reducedMotion = false, powerSaveMode = true), 0.0001f)
        assertEquals(1.65f, VisualMotionPolicy.durationScaleForIntensity(1, reducedMotion = false, powerSaveMode = false), 0.0001f)
        assertEquals(1f, VisualMotionPolicy.durationScaleForIntensity(2, reducedMotion = false, powerSaveMode = false), 0.0001f)

        assertEquals(0f, VisualMotionPolicy.amplitudeScaleForIntensity(0, reducedMotion = false, powerSaveMode = false), 0.0001f)
        assertEquals(0f, VisualMotionPolicy.amplitudeScaleForIntensity(2, reducedMotion = false, powerSaveMode = true), 0.0001f)
        assertEquals(0.55f, VisualMotionPolicy.amplitudeScaleForIntensity(1, reducedMotion = false, powerSaveMode = false), 0.0001f)
        assertEquals(1f, VisualMotionPolicy.amplitudeScaleForIntensity(2, reducedMotion = false, powerSaveMode = false), 0.0001f)
    }
}
