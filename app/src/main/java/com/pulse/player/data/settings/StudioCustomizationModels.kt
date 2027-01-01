package com.pulse.player.data.settings

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class LyricsTextSize(
    val id: String,
    val label: String,
    val activeSp: Float,
    val inactiveSp: Float
) {
    COMPACT("compact", "Compact", 15f, 13f),
    STANDARD("standard", "Standard", 17f, 14f),
    LARGE("large", "Large", 20f, 16f),
    EXTRA_LARGE("extra_large", "XL", 23f, 18f);

    companion object {
        fun fromId(raw: String?): LyricsTextSize =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: STANDARD
    }
}

enum class LyricsAlignment(
    val id: String,
    val label: String
) {
    LEFT("left", "Left"),
    CENTER("center", "Center"),
    RIGHT("right", "Right");

    companion object {
        fun fromId(raw: String?): LyricsAlignment =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: CENTER
    }
}

enum class LyricsLineSpacing(
    val id: String,
    val label: String,
    val spacingDp: Int
) {
    TIGHT("tight", "Tight", 8),
    BALANCED("balanced", "Balanced", 14),
    AIRY("airy", "Airy", 22);

    companion object {
        fun fromId(raw: String?): LyricsLineSpacing =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: BALANCED
    }
}

enum class LyricsDimLevel(
    val id: String,
    val label: String,
    val inactiveAlpha: Float
) {
    SUBTLE("subtle", "Subtle", 0.85f),
    BALANCED("balanced", "Balanced", 0.68f),
    DEEP_FOCUS("deep_focus", "Deep Focus", 0.42f);

    companion object {
        fun fromId(raw: String?): LyricsDimLevel =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: BALANCED
    }
}

enum class MiniPlayerStyle(
    val id: String,
    val label: String
) {
    FLOATING_PILL("floating_pill", "Floating Pill"),
    DOCKED_BAR("docked_bar", "Docked Bar");

    companion object {
        fun fromId(raw: String?): MiniPlayerStyle =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: FLOATING_PILL
    }
}

enum class MiniPlayerProgressPos(
    val id: String,
    val label: String
) {
    BOTTOM("bottom", "Bottom Edge"),
    TOP("top", "Top Edge"),
    HIDDEN("hidden", "Hidden");

    companion object {
        fun fromId(raw: String?): MiniPlayerProgressPos =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: BOTTOM
    }
}

enum class MiniPlayerExtraAction(
    val id: String,
    val label: String
) {
    AUTO("auto", "Auto"),
    FAVORITE("favorite", "Favourite"),
    QUEUE("queue", "Queue"),
    NEXT("next", "Skip Next"),
    NONE("none", "Off");

    companion object {
        fun fromId(raw: String?): MiniPlayerExtraAction =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: AUTO
    }
}

enum class BottomNavLabelMode(
    val id: String,
    val label: String
) {
    ALWAYS("always", "Always Show"),
    SELECTED_ONLY("selected_only", "Active Only"),
    HIDDEN("hidden", "Icons Only");

    companion object {
        fun fromId(raw: String?): BottomNavLabelMode =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: ALWAYS
    }
}

enum class GlassBorderStyle(
    val id: String,
    val label: String
) {
    SUBTLE("subtle", "Subtle"),
    LUMINOUS("luminous", "Luminous"),
    MINIMAL("minimal", "Minimal"),
    OFF("off", "Off");

    companion object {
        fun fromId(raw: String?): GlassBorderStyle =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: SUBTLE
    }
}

enum class WidgetOpacityPreset(
    val id: String,
    val label: String,
    val bgAlphaByte: Int
) {
    SOLID("solid", "Solid", 255),
    FROSTED("frosted", "Frosted", 210),
    TRANSLUCENT("translucent", "Translucent", 158),
    CLEAR("clear", "Clear", 92);

    companion object {
        fun fromId(raw: String?): WidgetOpacityPreset =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: SOLID
    }
}

enum class WidgetLayoutStyle(
    val id: String,
    val label: String
) {
    STANDARD("standard", "Standard"),
    ARTWORK_FOCUS("artwork_focus", "Artwork Focus"),
    COMPACT("compact", "Compact"),
    QUICK_MIXES("quick_mixes", "Quick Mixes");

    companion object {
        fun fromId(raw: String?): WidgetLayoutStyle =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: STANDARD
    }
}

enum class HapticStrength(
    val id: String,
    val label: String
) {
    OFF("off", "Off"),
    LIGHT("light", "Light"),
    CRISP("crisp", "Crisp");

    companion object {
        fun fromId(raw: String?): HapticStrength =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: LIGHT
    }
}

enum class SeekStepPreset(
    val seconds: Int,
    val label: String
) {
    SEC_5(5, "5s"),
    SEC_10(10, "10s"),
    SEC_15(15, "15s"),
    SEC_30(30, "30s");

    val millis: Long get() = seconds * 1000L

    companion object {
        fun fromSeconds(raw: Int?): SeekStepPreset =
            entries.firstOrNull { it.seconds == raw } ?: SEC_10
    }
}

enum class ShareCardTheme(
    val id: String,
    val label: String
) {
    ACTIVE("active", "Active Theme"),
    MIDNIGHT("midnight", "Midnight Studio"),
    VINYL_WARM("vinyl_warm", "Warm Vinyl"),
    DAYLIGHT("daylight", "Daylight Paper");

    companion object {
        fun fromId(raw: String?): ShareCardTheme =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: ACTIVE
    }
}

@Immutable
data class SavedStudioPreset(
    val id: String,
    val name: String,
    val updatedAtMs: Long,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val skinId: String = "studio_amber",
    val colorSource: ColorSource = ColorSource.PULSE_PALETTE,
    val seedColor: Int = 0,
    val fontStyle: FontStylePreset = FontStylePreset.MODERN,
    val cornerRadiusDp: Int = 16,
    val playerLayoutId: String = "atmospheric_queue",
    val playerThemeId: String = "atmospheric_queue",
    val buttonPresetId: String = "centered",
    val seekStyle: SeekStylePreset = SeekStylePreset.WAVEFORM,
    val lyricsTextSize: LyricsTextSize = LyricsTextSize.STANDARD,
    val lyricsAlignment: LyricsAlignment = LyricsAlignment.CENTER,
    val lyricsLineSpacing: LyricsLineSpacing = LyricsLineSpacing.BALANCED,
    val lyricsDimLevel: LyricsDimLevel = LyricsDimLevel.BALANCED,
    val lyricsSoftBlur: Boolean = false,
    val miniPlayerStyle: MiniPlayerStyle = MiniPlayerStyle.FLOATING_PILL,
    val miniPlayerProgressPos: MiniPlayerProgressPos = MiniPlayerProgressPos.BOTTOM,
    val miniPlayerExtraAction: MiniPlayerExtraAction = MiniPlayerExtraAction.AUTO,
    val miniPlayerArtworkSpin: Boolean = true,
    val bottomNavLabelMode: BottomNavLabelMode = BottomNavLabelMode.ALWAYS,
    val glassBorderStyle: GlassBorderStyle = GlassBorderStyle.SUBTLE,
    val filmGrainEnabled: Boolean = true
)

object StudioPresetCodec {
    const val SCHEMA_VERSION = 1
    const val MAX_PRESETS = 20
    const val MAX_NAME_LENGTH = 28

    fun newId(): String = "preset_${UUID.randomUUID().toString().take(8)}"

    fun sanitizeName(raw: String): String =
        raw.trim().replace(Regex("\\s+"), " ").take(MAX_NAME_LENGTH)

    fun decodeList(rawJson: String?): List<SavedStudioPreset> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val trimmed = rawJson.trim()
            val arr = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                JSONObject(trimmed).optJSONArray("presets") ?: JSONArray()
            }
            val result = ArrayList<SavedStudioPreset>(arr.length().coerceAtMost(MAX_PRESETS))
            val seenIds = HashSet<String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                val name = sanitizeName(obj.optString("name", ""))
                if (id.isBlank() || name.isBlank() || !seenIds.add(id)) continue
                val themeMode = runCatching {
                    ThemeMode.valueOf(obj.optString("themeMode", ThemeMode.DARK.name))
                }.getOrDefault(ThemeMode.DARK)
                val colorSource = runCatching {
                    ColorSource.valueOf(obj.optString("colorSource", ColorSource.PULSE_PALETTE.name))
                }.getOrDefault(ColorSource.PULSE_PALETTE)
                val fontStyle = obj.optString("fontStyle", FontStylePreset.MODERN.id).let { raw ->
                    FontStylePreset.entries.firstOrNull { it.id == raw } ?: FontStylePreset.MODERN
                }
                val seekStyle = obj.optString("seekStyle", SeekStylePreset.WAVEFORM.id).let { raw ->
                    SeekStylePreset.entries.firstOrNull { it.id == raw } ?: SeekStylePreset.WAVEFORM
                }
                result.add(
                    SavedStudioPreset(
                        id = id,
                        name = name,
                        updatedAtMs = obj.optLong("updatedAtMs", 0L).coerceAtLeast(0L),
                        themeMode = themeMode,
                        skinId = obj.optString("skinId", "studio_amber").ifBlank { "studio_amber" },
                        colorSource = colorSource,
                        seedColor = obj.optInt("seedColor", 0),
                        fontStyle = fontStyle,
                        cornerRadiusDp = obj.optInt("cornerRadiusDp", 16).coerceIn(0, 32),
                        playerLayoutId = obj.optString("playerLayoutId", "atmospheric_queue").ifBlank { "atmospheric_queue" },
                        playerThemeId = obj.optString("playerThemeId", "atmospheric_queue").ifBlank { "atmospheric_queue" },
                        buttonPresetId = obj.optString("buttonPresetId", "centered").ifBlank { "centered" },
                        seekStyle = seekStyle,
                        lyricsTextSize = LyricsTextSize.fromId(obj.optString("lyricsTextSize")),
                        lyricsAlignment = LyricsAlignment.fromId(obj.optString("lyricsAlignment")),
                        lyricsLineSpacing = LyricsLineSpacing.fromId(obj.optString("lyricsLineSpacing")),
                        lyricsDimLevel = LyricsDimLevel.fromId(obj.optString("lyricsDimLevel")),
                        lyricsSoftBlur = obj.optBoolean("lyricsSoftBlur", false),
                        miniPlayerStyle = MiniPlayerStyle.fromId(obj.optString("miniPlayerStyle")),
                        miniPlayerProgressPos = MiniPlayerProgressPos.fromId(obj.optString("miniPlayerProgressPos")),
                        miniPlayerExtraAction = MiniPlayerExtraAction.fromId(obj.optString("miniPlayerExtraAction")),
                        miniPlayerArtworkSpin = obj.optBoolean("miniPlayerArtworkSpin", true),
                        bottomNavLabelMode = BottomNavLabelMode.fromId(obj.optString("bottomNavLabelMode")),
                        glassBorderStyle = GlassBorderStyle.fromId(obj.optString("glassBorderStyle")),
                        filmGrainEnabled = obj.optBoolean("filmGrainEnabled", true)
                    )
                )
                if (result.size >= MAX_PRESETS) break
            }
            result
        }.getOrDefault(emptyList())
    }

    fun encodeList(presets: List<SavedStudioPreset>): String {
        val arr = JSONArray()
        presets.take(MAX_PRESETS).forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", sanitizeName(p.name))
                    put("updatedAtMs", p.updatedAtMs.coerceAtLeast(0L))
                    put("themeMode", p.themeMode.name)
                    put("skinId", p.skinId)
                    put("colorSource", p.colorSource.name)
                    put("seedColor", p.seedColor)
                    put("fontStyle", p.fontStyle.id)
                    put("cornerRadiusDp", p.cornerRadiusDp.coerceIn(0, 32))
                    put("playerLayoutId", p.playerLayoutId)
                    put("playerThemeId", p.playerThemeId)
                    put("buttonPresetId", p.buttonPresetId)
                    put("seekStyle", p.seekStyle.id)
                    put("lyricsTextSize", p.lyricsTextSize.id)
                    put("lyricsAlignment", p.lyricsAlignment.id)
                    put("lyricsLineSpacing", p.lyricsLineSpacing.id)
                    put("lyricsDimLevel", p.lyricsDimLevel.id)
                    put("lyricsSoftBlur", p.lyricsSoftBlur)
                    put("miniPlayerStyle", p.miniPlayerStyle.id)
                    put("miniPlayerProgressPos", p.miniPlayerProgressPos.id)
                    put("miniPlayerExtraAction", p.miniPlayerExtraAction.id)
                    put("miniPlayerArtworkSpin", p.miniPlayerArtworkSpin)
                    put("bottomNavLabelMode", p.bottomNavLabelMode.id)
                    put("glassBorderStyle", p.glassBorderStyle.id)
                    put("filmGrainEnabled", p.filmGrainEnabled)
                }
            )
        }
        return JSONObject().apply {
            put("v", SCHEMA_VERSION)
            put("presets", arr)
        }.toString()
    }

    fun upsert(existingJson: String?, preset: SavedStudioPreset): String {
        val cleanName = sanitizeName(preset.name)
        if (cleanName.isBlank()) return existingJson ?: encodeList(emptyList())
        val normalized = preset.copy(name = cleanName)
        val current = decodeList(existingJson).toMutableList()
        val idx = current.indexOfFirst { it.id == normalized.id }
        if (idx >= 0) {
            current[idx] = normalized
        } else {
            current.add(0, normalized)
        }
        return encodeList(current.take(MAX_PRESETS))
    }

    fun rename(existingJson: String?, id: String, newName: String): String {
        val clean = sanitizeName(newName)
        if (clean.isBlank()) return existingJson ?: encodeList(emptyList())
        val updated = decodeList(existingJson).map { p ->
            if (p.id == id) p.copy(name = clean) else p
        }
        return encodeList(updated)
    }

    fun delete(existingJson: String?, id: String): String {
        val updated = decodeList(existingJson).filterNot { it.id == id }
        return encodeList(updated)
    }
}
