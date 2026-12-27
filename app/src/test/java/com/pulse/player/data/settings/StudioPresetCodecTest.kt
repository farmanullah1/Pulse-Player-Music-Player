package com.pulse.player.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioPresetCodecTest {

    @Test
    fun roundTrip_preservesAllFields() {
        val original = SavedStudioPreset(
            id = "preset_abc12345",
            name = "Late Night OLED",
            updatedAtMs = 1_700_000_000_000L,
            themeMode = ThemeMode.AMOLED,
            skinId = "amoled",
            colorSource = ColorSource.CUSTOM_SEED,
            seedColor = 0xFF00BFA5.toInt(),
            fontStyle = FontStylePreset.EDITORIAL,
            cornerRadiusDp = 24,
            playerLayoutId = "vinyl_turntable",
            playerThemeId = "vinyl",
            buttonPresetId = "split",
            seekStyle = SeekStylePreset.WAVY,
            lyricsTextSize = LyricsTextSize.LARGE,
            lyricsAlignment = LyricsAlignment.LEFT,
            lyricsLineSpacing = LyricsLineSpacing.AIRY,
            lyricsDimLevel = LyricsDimLevel.DEEP_FOCUS,
            lyricsSoftBlur = true,
            miniPlayerStyle = MiniPlayerStyle.DOCKED_BAR,
            miniPlayerProgressPos = MiniPlayerProgressPos.TOP,
            miniPlayerExtraAction = MiniPlayerExtraAction.FAVORITE,
            miniPlayerArtworkSpin = false,
            bottomNavLabelMode = BottomNavLabelMode.SELECTED_ONLY,
            glassBorderStyle = GlassBorderStyle.LUMINOUS,
            filmGrainEnabled = false
        )

        val json = StudioPresetCodec.encodeList(listOf(original))
        val decoded = StudioPresetCodec.decodeList(json)

        assertEquals(1, decoded.size)
        assertEquals(original, decoded.first())
    }

    @Test
    fun decodeList_recoversGracefullyFromCorruptPayloadAndUnknownEnums() {
        assertTrue(StudioPresetCodec.decodeList(null).isEmpty())
        assertTrue(StudioPresetCodec.decodeList("").isEmpty())
        assertTrue(StudioPresetCodec.decodeList("{not valid json").isEmpty())

        val unknownEnums = """
            {"v":1,"presets":[
              {"id":"p1","name":"  Custom   Mix  ","themeMode":"UNKNOWN","cornerRadiusDp":99,
               "lyricsTextSize":"mega","lyricsAlignment":"justify","lyricsLineSpacing":"huge",
               "lyricsDimLevel":"blackout","miniPlayerStyle":"orbit","miniPlayerProgressPos":"middle",
               "miniPlayerExtraAction":"share","bottomNavLabelMode":"hover","glassBorderStyle":"chrome"},
              {"id":"p1","name":"Duplicate ID should be skipped"},
              {"id":"","name":"Blank ID skipped"},
              {"id":"p2","name":"   "}
            ]}
        """.trimIndent()

        val decoded = StudioPresetCodec.decodeList(unknownEnums)
        assertEquals(1, decoded.size)
        val p = decoded.first()
        assertEquals("Custom Mix", p.name)
        assertEquals(ThemeMode.DARK, p.themeMode)
        assertEquals(32, p.cornerRadiusDp)
        assertEquals(LyricsTextSize.STANDARD, p.lyricsTextSize)
        assertEquals(LyricsAlignment.CENTER, p.lyricsAlignment)
        assertEquals(LyricsLineSpacing.BALANCED, p.lyricsLineSpacing)
        assertEquals(LyricsDimLevel.BALANCED, p.lyricsDimLevel)
        assertEquals(MiniPlayerStyle.FLOATING_PILL, p.miniPlayerStyle)
        assertEquals(MiniPlayerProgressPos.BOTTOM, p.miniPlayerProgressPos)
        assertEquals(MiniPlayerExtraAction.AUTO, p.miniPlayerExtraAction)
        assertEquals(BottomNavLabelMode.ALWAYS, p.bottomNavLabelMode)
        assertEquals(GlassBorderStyle.SUBTLE, p.glassBorderStyle)
        assertTrue(p.filmGrainEnabled)
    }

    @Test
    fun upsert_rename_delete_andCapWorkCorrectly() {
        var json: String? = null
        val p1 = SavedStudioPreset(id = "p1", name = "First", updatedAtMs = 1L)
        json = StudioPresetCodec.upsert(json, p1)
        assertEquals(listOf("First"), StudioPresetCodec.decodeList(json).map { it.name })

        // Overwrite existing ID updates in place
        json = StudioPresetCodec.upsert(json, p1.copy(name = "First Updated", themeMode = ThemeMode.LIGHT))
        assertEquals(1, StudioPresetCodec.decodeList(json).size)
        assertEquals(ThemeMode.LIGHT, StudioPresetCodec.decodeList(json).first().themeMode)

        // Rename
        json = StudioPresetCodec.rename(json, "p1", "Daylight Clean")
        assertEquals("Daylight Clean", StudioPresetCodec.decodeList(json).first().name)

        // Delete
        json = StudioPresetCodec.delete(json, "p1")
        assertTrue(StudioPresetCodec.decodeList(json).isEmpty())

        // Enforce MAX_PRESETS cap
        for (i in 1..(StudioPresetCodec.MAX_PRESETS + 5)) {
            json = StudioPresetCodec.upsert(json, SavedStudioPreset(id = "id_$i", name = "Preset $i", updatedAtMs = i.toLong()))
        }
        assertEquals(StudioPresetCodec.MAX_PRESETS, StudioPresetCodec.decodeList(json).size)
    }
}
