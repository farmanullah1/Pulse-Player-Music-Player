package com.pulse.player.ui.theme

import com.pulse.player.data.lyrics.Lrc
import com.pulse.player.data.scan.SampleMusicHelper
import com.pulse.player.ui.screens.PlayerLayoutMode
import com.pulse.player.ui.themes.PlayerLayout
import com.pulse.player.ui.themes.PlayerThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkPaletteTest {
    @Test
    fun returnsDefaultWhenNoArtwork() {
        val p = ArtworkPalette.fromSwatches(
            vibrantArgb = 0xFFFF0055.toInt(),
            lightVibrantArgb = 0,
            darkVibrantArgb = 0,
            mutedArgb = 0,
            darkMutedArgb = 0,
            dominantArgb = 0,
            hasArtwork = false
        )
        assertEquals(ArtworkPalette.Default, p)
        assertFalse(p.hasArtwork)
    }

    @Test
    fun extractsDistinctMultiStopColorsFromSwatches() {
        val p = ArtworkPalette.fromSwatches(
            vibrantArgb = 0xFF00C3FF.toInt(),
            lightVibrantArgb = 0xFF9BE7FF.toInt(),
            darkVibrantArgb = 0xFF1F3B8A.toInt(),
            mutedArgb = 0xFF8B5CF6.toInt(),
            darkMutedArgb = 0xFF121826.toInt(),
            dominantArgb = 0xFF0F172A.toInt(),
            hasArtwork = true
        )
        assertTrue(p.hasArtwork)
        assertNotEquals(p.primary, p.secondary)
        assertNotEquals(p.secondary, p.tertiary)
        assertTrue(p.deepBase.red < 0.2f && p.deepBase.green < 0.2f && p.deepBase.blue < 0.2f)
    }

    @Test
    fun frostedGlassThemeAndSkinAreRegistered() {
        val theme = PlayerThemes.firstOrNull { it.id == "frosted_glass" }
        assertTrue(theme != null)
        assertEquals(PlayerLayout.FROSTED_GLASS, theme?.layout)
        assertEquals(PlayerLayoutMode.FROSTED_GLASS, PlayerLayoutMode.fromId("frosted_glass"))
        assertTrue(Skins.any { it.id == "frosted_glass" })
    }

    @Test
    fun frostedGlassStyleClampsAndScopesChromeProperly() {
        val clampedLow = FrostedGlassStyle.clamped(blurIntensity = -5f, tintAlpha = 0f, globalChrome = true, active = true)
        assertEquals(FrostedGlassStyle.MIN_BLUR, clampedLow.blurIntensity, 0.001f)
        assertEquals(FrostedGlassStyle.MIN_TINT, clampedLow.tintAlpha, 0.001f)
        assertTrue(clampedLow.chromeGlassEnabled)

        val clampedNaN = FrostedGlassStyle.clamped(blurIntensity = Float.NaN, tintAlpha = Float.POSITIVE_INFINITY, globalChrome = false, active = true)
        assertEquals(FrostedGlassStyle.DEFAULT_BLUR, clampedNaN.blurIntensity, 0.001f)
        assertEquals(FrostedGlassStyle.DEFAULT_TINT, clampedNaN.tintAlpha, 0.001f)
        assertFalse(clampedNaN.chromeGlassEnabled)

        val inactive = FrostedGlassStyle.clamped(blurIntensity = 0.8f, tintAlpha = 0.3f, globalChrome = true, active = false)
        assertFalse(inactive.chromeGlassEnabled)
    }

    @Test
    fun sampleMusicSpecsHaveExtendedDurationAndValidSyncedLyrics() {
        assertEquals(12, SampleMusicHelper.SAMPLE_SPECS.size)
        assertEquals(12, SampleMusicHelper.SAMPLE_SPECS.map { it.id }.toSet().size)
        SampleMusicHelper.SAMPLE_SPECS.forEach { spec ->
            assertEquals(36, spec.durationSeconds)
            assertTrue("Sample track must clear default 30s filter", spec.durationSeconds >= 30)
            val parsed = Lrc.parse(spec.syncedLyrics)
            assertTrue("Expected synced lyrics for ${spec.title}", parsed.size >= 6)
            assertTrue(parsed.all { it.timeMs in 0L..(spec.durationSeconds * 1000L) })
        }
    }
}
