package com.pulse.player.data.settings

import com.pulse.player.playback.ShakeDetectorMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalizationTest {

    @Test
    fun lookPresetCodec_roundTripsAllFields() {
        val original = LookPresetSnapshot(
            cornerRadiusDp = 24,
            cardSurfaceStyle = CardSurfaceStyle.TONAL_GLASS,
            trackRowDensity = TrackRowDensity.COMPACT,
            showRowAlbum = false,
            showRowDuration = true,
            showRowCodecBadge = true,
            showRowArtwork = false,
            showRowFavorite = true,
            npArtworkShape = NpArtworkShape.VINYL,
            npPlayButtonShape = NpPlayButtonShape.CAPSULE,
            npBackgroundStyle = NpBackgroundStyle.MESH_GRADIENT,
            animationSpeed = AnimationSpeedPreset.SNAPPY,
            navTransitionStyle = NavTransitionStyle.ZOOM,
            shakeSensitivity = ShakeSensitivity.MEDIUM,
            heroGreetingName = "Alex \"DJ\"",
            homeTabs = listOf("Songs", "For you", "Albums"),
            defaultStartTab = "songs",
            forYouOrder = listOf("daily_mix", "resume"),
            hiddenForYouSections = listOf("widgets")
        )

        val encoded = LookPresetCodec.encode(original)
        assertTrue(encoded.startsWith(LookPresetCodec.PREFIX))

        val decoded = LookPresetCodec.decode(encoded).getOrThrow()
        assertEquals(original, decoded)
    }

    @Test
    fun lookPresetCodec_clampsCornerRadiusAndRejectsMalformedCodes() {
        val json = """{"cr":999,"cs":"UNKNOWN","rd":"NOPE","gn":"   Hello\nWorld   "}"""
        val crafted = LookPresetCodec.PREFIX + LookPresetCodec.encodeBase64Url(json.toByteArray(Charsets.UTF_8))
        val decoded = LookPresetCodec.decode(crafted).getOrThrow()

        assertEquals(32, decoded.cornerRadiusDp)
        assertEquals(CardSurfaceStyle.ELEVATED, decoded.cardSurfaceStyle)
        assertEquals(TrackRowDensity.BALANCED, decoded.trackRowDensity)
        assertEquals("Hello World", decoded.heroGreetingName)

        assertTrue(LookPresetCodec.decode("").isFailure)
        assertTrue(LookPresetCodec.decode("WRONG-PREFIX:abc").isFailure)
        assertTrue(LookPresetCodec.decode(LookPresetCodec.PREFIX + "!!!invalid!!!").isFailure)
    }

    @Test
    fun lookPresetCodec_summarizesMeaningfulDiffs() {
        val base = LookPresetSnapshot()
        val changed = base.copy(
            cornerRadiusDp = 4,
            npArtworkShape = NpArtworkShape.VINYL,
            npPlayButtonShape = NpPlayButtonShape.SQUIRCLE,
            shakeSensitivity = ShakeSensitivity.LIGHT,
            heroGreetingName = "Maya"
        )
        val diff = LookPresetCodec.summarizeDiff(base, changed)
        assertEquals(5, diff.size)
        assertTrue(diff.any { it.contains("Corner roundness") })
        assertTrue(diff.any { it.contains("Vinyl Disc") })
        assertTrue(diff.any { it.contains("Squircle") })
        assertTrue(diff.any { it.contains("Shake-to-shuffle") })
        assertTrue(diff.any { it.contains("Maya") })
        assertTrue(LookPresetCodec.summarizeDiff(base, base).isEmpty())
    }

    @Test
    fun shakeDetectorMath_respectsSensitivityAndCooldown() {
        val math = ShakeDetectorMath(cooldownMs = 1200L)
        // Baseline gravity sample does not trigger
        assertFalse(math.onSample(0f, 9.81f, 0f, timestampMs = 0L, sensitivity = ShakeSensitivity.LIGHT))
        // OFF never triggers even on huge spike
        assertFalse(math.onSample(50f, 50f, 50f, timestampMs = 100L, sensitivity = ShakeSensitivity.OFF))

        math.reset()
        assertFalse(math.onSample(0f, 9.81f, 0f, timestampMs = 0L, sensitivity = ShakeSensitivity.MEDIUM))
        // Small bump below MEDIUM
        assertFalse(math.onSample(5f, 9.81f, 0f, timestampMs = 50L, sensitivity = ShakeSensitivity.MEDIUM))

        math.reset()
        assertFalse(math.onSample(0f, 9.81f, 0f, timestampMs = 0L, sensitivity = ShakeSensitivity.MEDIUM))
        // Strong spike triggers once (delta ~= 120 * 0.2 / 9.81 ~= 2.44g)
        assertTrue(math.onSample(120f, 9.81f, 0f, timestampMs = 100L, sensitivity = ShakeSensitivity.MEDIUM))
        // Immediately repeated spike within cooldown is suppressed
        assertFalse(math.onSample(-120f, 9.81f, 0f, timestampMs = 500L, sensitivity = ShakeSensitivity.MEDIUM))
        // After cooldown expires, strong spike triggers again
        assertTrue(math.onSample(140f, 9.81f, 0f, timestampMs = 1500L, sensitivity = ShakeSensitivity.MEDIUM))
    }

    @Test
    fun sanitizer_enforcesBoundsAndNonEmptyTabs() {
        assertEquals("Short", PersonalizationSanitizer.sanitizeGreetingName("  Short  "))
        assertEquals(24, PersonalizationSanitizer.sanitizeGreetingName("A".repeat(40)).length)
        assertEquals(0, PersonalizationSanitizer.clampCornerRadius(-10))
        assertEquals(32, PersonalizationSanitizer.clampCornerRadius(80))
        assertEquals(listOf("home"), PersonalizationSanitizer.sanitizeHomeTabs(emptyList(), setOf("home", "songs")))
        assertEquals("songs", PersonalizationSanitizer.sanitizeStartTab("missing", listOf("songs", "albums")))
    }
}
