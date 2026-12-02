package com.pulse.player.playback

import com.pulse.player.data.db.TrackAudioProfileEntity
import com.pulse.player.data.settings.ReplayGainMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackAudioProfileTest {

    @Test
    fun `encode and decode eq bands round-trip cleanly and collapse all-zero arrays`() {
        assertEquals("", TrackAudioProfileCodec.encodeEqBands(emptyList()))
        assertEquals("", TrackAudioProfileCodec.encodeEqBands(listOf(0, 0, 0, 0, 0)))

        val levels = listOf(300, -150, 0, 200, 450)
        val encoded = TrackAudioProfileCodec.encodeEqBands(levels)
        assertEquals("[300,-150,0,200,450]", encoded)
        assertEquals(levels, TrackAudioProfileCodec.decodeEqBands(encoded))

        assertEquals(listOf(100, -250, 400), TrackAudioProfileCodec.decodeEqBands("[ 100 , bad , -250 , 400 ]"))
        assertTrue(TrackAudioProfileCodec.decodeEqBands("   ").isEmpty())
    }

    @Test
    fun `computePitchFactor respects tempo lock and semitone clamping`() {
        assertEquals(1.0f, TrackAudioProfileCodec.computePitchFactor(1.5f, pitchLocked = true, pitchSemitones = 0f), 0.001f)
        assertEquals(1.5f, TrackAudioProfileCodec.computePitchFactor(1.5f, pitchLocked = false, pitchSemitones = 0f), 0.001f)
        assertEquals(1.12246f, TrackAudioProfileCodec.computePitchFactor(1.0f, pitchLocked = true, pitchSemitones = 2f), 0.001f)
        assertEquals(0.4f, TrackAudioProfileCodec.computePitchFactor(0.5f, pitchLocked = false, pitchSemitones = -6f), 0.001f)
    }

    @Test
    fun `hasCustomSettings and formatSummary identify non-default track profiles`() {
        assertFalse(TrackAudioProfileCodec.hasCustomSettings(1.0f, 0f, 0f, listOf(0, 0, 0)))
        assertTrue(TrackAudioProfileCodec.hasCustomSettings(1.25f, 0f, 0f, emptyList()))
        assertTrue(TrackAudioProfileCodec.hasCustomSettings(1.0f, -2f, 0f, emptyList()))
        assertTrue(TrackAudioProfileCodec.hasCustomSettings(1.0f, 0f, -1.5f, emptyList()))
        assertTrue(TrackAudioProfileCodec.hasCustomSettings(1.0f, 0f, 0f, listOf(0, 200, 0)))

        val summary = TrackAudioProfileCodec.formatSummary(
            TrackAudioProfileEntity(
                trackId = "ms:42",
                speed = 1.25f,
                pitchSemitones = 2f,
                gainDb = -1.5f,
                eqJson = "[200,100,0,100,200]"
            )
        )
        assertTrue(summary.contains("1.25x"))
        assertTrue(summary.contains("+2 st"))
        assertTrue(summary.contains("-1.5 dB"))
        assertTrue(summary.contains("Custom EQ"))
    }

    @Test
    fun `ReplayGainCalculator applies per-track gain trim even when ReplayGainMode is OFF`() {
        val trimDown = ReplayGainCalculator.compute(
            mode = ReplayGainMode.OFF,
            trackGainDb = -6f,
            albumGainDb = -4f,
            preampDb = 3f,
            trackTrimDb = -3f
        )
        assertEquals(-3.0f, trimDown.appliedDb, 0.01f)
        assertTrue(trimDown.volumeScale < 0.75f && trimDown.volumeScale > 0.65f)
        assertEquals(0, trimDown.loudnessBoostMb)

        val trimUp = ReplayGainCalculator.compute(
            mode = ReplayGainMode.OFF,
            trackGainDb = 0f,
            albumGainDb = 0f,
            preampDb = 0f,
            trackTrimDb = 4.5f
        )
        assertEquals(1.0f, trimUp.volumeScale, 0.001f)
        assertEquals(450, trimUp.loudnessBoostMb)
        assertEquals(4.5f, trimUp.appliedDb, 0.01f)
    }
}
