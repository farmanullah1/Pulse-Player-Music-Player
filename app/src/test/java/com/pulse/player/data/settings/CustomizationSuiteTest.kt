package com.pulse.player.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CustomizationSuiteTest {

    @Test
    fun themeScheduleEvaluator_handlesDayNightAndMidnightWrap() {
        val standard = ThemeScheduleConfig(
            enabled = true,
            dayStartHour = 7,
            nightStartHour = 20,
            dayMode = ThemeMode.LIGHT,
            nightMode = ThemeMode.AMOLED
        )
        assertEquals(ThemeMode.LIGHT, ThemeScheduleEvaluator.resolveEffectiveMode(ThemeMode.DARK, standard, 7))
        assertEquals(ThemeMode.LIGHT, ThemeScheduleEvaluator.resolveEffectiveMode(ThemeMode.DARK, standard, 15))
        assertEquals(ThemeMode.AMOLED, ThemeScheduleEvaluator.resolveEffectiveMode(ThemeMode.DARK, standard, 20))
        assertEquals(ThemeMode.AMOLED, ThemeScheduleEvaluator.resolveEffectiveMode(ThemeMode.DARK, standard, 2))

        // Disabled returns manual mode
        assertEquals(
            ThemeMode.DARK,
            ThemeScheduleEvaluator.resolveEffectiveMode(ThemeMode.DARK, standard.copy(enabled = false), 12)
        )

        // Day wrapping across midnight
        val wrapped = standard.copy(dayStartHour = 22, nightStartHour = 6)
        assertEquals(ThemeMode.LIGHT, ThemeScheduleEvaluator.resolveEffectiveMode(ThemeMode.DARK, wrapped, 23))
        assertEquals(ThemeMode.LIGHT, ThemeScheduleEvaluator.resolveEffectiveMode(ThemeMode.DARK, wrapped, 4))
        assertEquals(ThemeMode.AMOLED, ThemeScheduleEvaluator.resolveEffectiveMode(ThemeMode.DARK, wrapped, 12))

        // Equal hours falls back to manual
        val equal = standard.copy(dayStartHour = 9, nightStartHour = 9)
        assertEquals(ThemeMode.DARK, ThemeScheduleEvaluator.resolveEffectiveMode(ThemeMode.DARK, equal, 9))
    }

    @Test
    fun hexColorCodec_validatesAndFormatsRgb() {
        assertEquals(0xFFF5A623.toInt(), HexColorCodec.parseHexArgb("#f5a623"))
        assertEquals(0xFFF5A623.toInt(), HexColorCodec.parseHexArgb("F5A623"))
        assertNull(HexColorCodec.parseHexArgb("#12345"))
        assertNull(HexColorCodec.parseHexArgb("#ZZZZZZ"))
        assertNull(HexColorCodec.parseHexArgb(""))
        assertEquals("#F5A623", HexColorCodec.toHexRgb(0xFFF5A623.toInt()))
    }

    @Test
    fun colorMath_hslRoundTripVibrancyAndContrast() {
        val sample = 0xFF818CF8.toInt()
        val hsl = ColorMath.argbToHsl(sample)
        val back = ColorMath.hslToArgb(hsl.h, hsl.s, hsl.l)
        assertTrue(abs(((sample ushr 16) and 0xFF) - ((back ushr 16) and 0xFF)) <= 2)
        assertTrue(abs(((sample ushr 8) and 0xFF) - ((back ushr 8) and 0xFF)) <= 2)
        assertTrue(abs((sample and 0xFF) - (back and 0xFF)) <= 2)

        val muted = ColorMath.applyVibrancy(sample, 0.5f)
        assertTrue(ColorMath.argbToHsl(muted).s <= hsl.s + 0.01f)

        val bwContrast = ColorMath.contrastRatio(0xFFFFFFFF.toInt(), 0xFF000000.toInt())
        assertTrue(bwContrast >= 20.9)
    }

    @Test
    fun screenOverrideCodec_roundTripsAndFiltersUnknownKeys() {
        val map = mapOf(
            "home" to 0xFFF5A623.toInt(),
            "player" to 0xFF5EEAD4.toInt()
        )
        val encoded = ScreenOverrideCodec.encode(map + ("invalid" to 0xFF000000.toInt()))
        val decoded = ScreenOverrideCodec.decode(encoded)
        assertEquals(2, decoded.size)
        assertEquals(0xFFF5A623.toInt(), decoded["home"])
        assertEquals(0xFF5EEAD4.toInt(), decoded["player"])
        assertNull(decoded["invalid"])
    }

    @Test
    fun customizationProfileCodec_crudCapAndMalformedSafety() {
        var list = emptyList<CustomizationProfile>()
        for (i in 1..15) {
            list = CustomizationProfileCodec.upsert(
                list,
                CustomizationProfile(id = "p$i", name = "Profile $i", updatedAtMs = i.toLong())
            )
        }
        assertEquals(CustomizationProfile.MAX_PROFILES, list.size)

        val renamed = CustomizationProfileCodec.rename(list, "p1", "  Late Night\nOLED  ")
        assertEquals("Late Night OLED", renamed.first { it.id == "p1" }.name)

        val deleted = CustomizationProfileCodec.delete(renamed, "p2")
        assertEquals(CustomizationProfile.MAX_PROFILES - 1, deleted.size)

        val duplicated = CustomizationProfileCodec.duplicate(deleted, "p1", "p1_copy", 999L)
        assertEquals(CustomizationProfile.MAX_PROFILES, duplicated.size)
        assertNotNull(duplicated.firstOrNull { it.id == "p1_copy" })

        val encoded = CustomizationProfileCodec.encodeList(duplicated)
        val decoded = CustomizationProfileCodec.decodeList(encoded)
        assertEquals(duplicated.size, decoded.size)
        assertEquals("Late Night OLED", decoded.first { it.id == "p1" }.name)

        assertTrue(CustomizationProfileCodec.decodeList("not-json").isEmpty())
    }

    @Test
    fun lookPresetCodec_v2RoundTripAndV1BackwardCompatibility() {
        val v2 = LookPresetSnapshot(
            cornerRadiusDp = 18,
            themeMode = ThemeMode.AMOLED,
            colorSource = ColorSource.CUSTOM_SEED,
            seedColor = 0xFF818CF8.toInt(),
            secondarySeedColor = 0xFF5EEAD4.toInt(),
            colorVibrancy = 1.2f,
            surfaceTintStrength = 0.35f,
            highContrastText = true,
            screenAccentOverrides = mapOf("player" to 0xFFFB7185.toInt()),
            wallpaperBlur = 0.4f,
            wallpaperDim = 0.65f,
            scheduleEnabled = true,
            dayStartHour = 8,
            nightStartHour = 21,
            dayMode = ThemeMode.LIGHT,
            nightMode = ThemeMode.AMOLED,
            bottomBarStyle = BottomBarStyle.FLOATING_PILL,
            swipeTabsEnabled = false,
            topBarStyle = TopBarStyle.COMPACT,
            headerShortcutOrder = listOf("search", "settings"),
            hiddenHeaderShortcuts = setOf("rescan"),
            songsShowAlphaScroller = false,
            albumsLayoutStyle = AlbumsLayoutStyle.OVERLAY,
            albumsShowMetadata = false,
            artistsLayoutStyle = ArtistsLayoutStyle.CIRCLE_GRID,
            artistsGridColumns = 3,
            playlistsLayoutStyle = PlaylistsLayoutStyle.GRID,
            playlistsShowMeta = false,
            foldersShowTrackCount = false,
            artworkRadiusMode = ArtworkRadiusMode.ROUNDED,
            fontScale = 1.15f,
            letterSpacing = LetterSpacingPreset.AIRY,
            uppercaseSectionLabels = true,
            iconStyle = IconStylePreset.OUTLINED,
            spacingScale = SpacingScalePreset.GENEROUS,
            keepScreenOnNowPlaying = true,
            lyricsBeatGlow = false
        )

        val encoded = LookPresetCodec.encode(v2)
        assertTrue(encoded.startsWith("PULSE-LOOK-2:"))
        val decoded = LookPresetCodec.decode(encoded).getOrThrow()
        assertEquals(v2, decoded)

        // Legacy v1 prefix compatibility
        val v1Json = """{"cr":12,"cs":"OUTLINED","gn":"Sam"}"""
        val v1Code = LookPresetCodec.PREFIX_V1 + LookPresetCodec.encodeBase64Url(v1Json.toByteArray(Charsets.UTF_8))
        val decodedV1 = LookPresetCodec.decode(v1Code).getOrThrow()
        assertEquals(12, decodedV1.cornerRadiusDp)
        assertEquals(CardSurfaceStyle.OUTLINED, decodedV1.cardSurfaceStyle)
        assertEquals("Sam", decodedV1.heroGreetingName)
        assertNull(decodedV1.bottomBarStyle)
    }
}
