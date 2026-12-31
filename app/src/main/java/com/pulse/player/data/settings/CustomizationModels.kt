package com.pulse.player.data.settings

import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

enum class BottomBarStyle(val id: String, val label: String, val subtitle: String) {
    DOCKED("DOCKED", "Docked", "Full-width bottom bar"),
    FLOATING_PILL("FLOATING_PILL", "Floating Pill", "Rounded floating capsule"),
    COMPACT_ICONS("COMPACT_ICONS", "Compact Icons", "Slim icon-first strip");

    companion object {
        fun fromId(raw: String?): BottomBarStyle =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: DOCKED
    }
}

enum class TopBarStyle(val id: String, val label: String) {
    STANDARD("STANDARD", "Standard"),
    COMPACT("COMPACT", "Compact"),
    MINIMAL("MINIMAL", "Minimal");

    companion object {
        fun fromId(raw: String?): TopBarStyle =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: STANDARD
    }
}

enum class AlbumsLayoutStyle(val id: String, val label: String) {
    GRID("GRID", "Grid"),
    LIST("LIST", "List"),
    OVERLAY("OVERLAY", "Overlay");

    companion object {
        fun fromId(raw: String?): AlbumsLayoutStyle =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: GRID
    }
}

enum class ArtistsLayoutStyle(val id: String, val label: String) {
    LIST("LIST", "List"),
    CIRCLE_GRID("CIRCLE_GRID", "Circle Grid"),
    CARD_GRID("CARD_GRID", "Card Grid");

    companion object {
        fun fromId(raw: String?): ArtistsLayoutStyle =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: LIST
    }
}

enum class PlaylistsLayoutStyle(val id: String, val label: String) {
    LIST("LIST", "List"),
    GRID("GRID", "Grid");

    companion object {
        fun fromId(raw: String?): PlaylistsLayoutStyle =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: LIST
    }
}

enum class ArtworkRadiusMode(val id: String, val label: String, val fixedDp: Int?) {
    MATCH_GLOBAL("MATCH_GLOBAL", "Match Theme", null),
    SHARP("SHARP", "Sharp", 4),
    ROUNDED("ROUNDED", "Rounded", 16),
    CIRCLE("CIRCLE", "Circle", -1);

    companion object {
        fun fromId(raw: String?): ArtworkRadiusMode =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: MATCH_GLOBAL
    }
}

enum class LetterSpacingPreset(val id: String, val label: String, val deltaEm: Float) {
    TIGHT("TIGHT", "Tight", -0.02f),
    NORMAL("NORMAL", "Normal", 0f),
    AIRY("AIRY", "Airy", 0.04f);

    companion object {
        fun fromId(raw: String?): LetterSpacingPreset =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: NORMAL
    }
}

enum class SpacingScalePreset(val id: String, val label: String, val multiplier: Float, val sectionGapDp: Int) {
    COMPACT("COMPACT", "Compact", 0.85f, 10),
    BALANCED("BALANCED", "Balanced", 1.0f, 16),
    GENEROUS("GENEROUS", "Generous", 1.2f, 22);

    companion object {
        fun fromId(raw: String?): SpacingScalePreset =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: BALANCED
    }
}

enum class IconStylePreset(val id: String, val label: String) {
    ROUNDED("ROUNDED", "Rounded"),
    OUTLINED("OUTLINED", "Outlined"),
    BOLD("BOLD", "Bold");

    companion object {
        fun fromId(raw: String?): IconStylePreset =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: ROUNDED
    }
}

@Immutable
data class ThemeScheduleConfig(
    val enabled: Boolean = false,
    val dayStartHour: Int = 7,
    val nightStartHour: Int = 20,
    val dayMode: ThemeMode = ThemeMode.LIGHT,
    val nightMode: ThemeMode = ThemeMode.AMOLED
)

@Immutable
data class ColorEngineConfig(
    val secondarySeedColor: Int = 0,
    val colorVibrancy: Float = 1.0f,
    val surfaceTintStrength: Float = 0.0f,
    val highContrastText: Boolean = false,
    val screenAccentOverrides: Map<String, Int> = emptyMap(),
    val wallpaperBlur: Float = 0.0f,
    val wallpaperDim: Float = 0.56f
)

@Immutable
data class ChromeConfig(
    val bottomBarStyle: BottomBarStyle = BottomBarStyle.DOCKED,
    val bottomNavLabelMode: BottomNavLabelMode = BottomNavLabelMode.ALWAYS,
    val swipeTabsEnabled: Boolean = true,
    val topBarStyle: TopBarStyle = TopBarStyle.STANDARD,
    val headerShortcutOrder: List<String> = DEFAULT_HEADER_SHORTCUTS,
    val hiddenHeaderShortcuts: Set<String> = setOf("equalizer", "routines")
) {
    companion object {
        val ALL_HEADER_SHORTCUTS: List<String> = listOf(
            "rescan",
            "search",
            "command_palette",
            "quick_theme",
            "equalizer",
            "routines",
            "settings"
        )
        val DEFAULT_HEADER_SHORTCUTS: List<String> = ALL_HEADER_SHORTCUTS
    }
}

@Immutable
data class ScreenLayoutConfig(
    val songsShowAlphabetScroller: Boolean = true,
    val albumsLayoutStyle: AlbumsLayoutStyle = AlbumsLayoutStyle.GRID,
    val albumsShowMetadata: Boolean = true,
    val artistsLayoutStyle: ArtistsLayoutStyle = ArtistsLayoutStyle.LIST,
    val artistsGridColumns: Int = 2,
    val playlistsLayoutStyle: PlaylistsLayoutStyle = PlaylistsLayoutStyle.LIST,
    val playlistsShowMeta: Boolean = true,
    val foldersShowTrackCount: Boolean = true,
    val artworkRadiusMode: ArtworkRadiusMode = ArtworkRadiusMode.MATCH_GLOBAL
)

@Immutable
data class TypographyComfortConfig(
    val fontScale: Float = 1.0f,
    val letterSpacing: LetterSpacingPreset = LetterSpacingPreset.NORMAL,
    val uppercaseSectionLabels: Boolean = false,
    val highContrastText: Boolean = false,
    val iconStyle: IconStylePreset = IconStylePreset.ROUNDED,
    val spacingScale: SpacingScalePreset = SpacingScalePreset.BALANCED,
    val keepScreenOnNowPlaying: Boolean = false,
    val lyricsBeatGlow: Boolean = true
)

@Immutable
data class CustomizationProfile(
    val id: String,
    val name: String,
    val updatedAtMs: Long,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val skinId: String = "studio_amber",
    val colorSource: ColorSource = ColorSource.PULSE_PALETTE,
    val seedColor: Int = 0,
    val accentHexPreview: String = "#F5A623",
    val lookCode: String = ""
) {
    companion object {
        const val MAX_PROFILES = 12
        const val MAX_NAME_LENGTH = 28

        fun sanitizeName(raw: String): String =
            raw.replace(Regex("[\\r\\n\\t]+"), " ").trim().take(MAX_NAME_LENGTH).ifEmpty { "My Profile" }
    }
}

object ThemeScheduleEvaluator {
    fun resolveEffectiveMode(
        manualMode: ThemeMode,
        schedule: ThemeScheduleConfig,
        hourOfDay: Int
    ): ThemeMode {
        if (!schedule.enabled) return manualMode
        val hour = ((hourOfDay % 24) + 24) % 24
        val dayStart = schedule.dayStartHour.coerceIn(0, 23)
        val nightStart = schedule.nightStartHour.coerceIn(0, 23)
        if (dayStart == nightStart) return manualMode
        val isDay = if (dayStart < nightStart) {
            hour in dayStart until nightStart
        } else {
            // Day wraps across midnight (e.g., dayStart=22, nightStart=6)
            hour >= dayStart || hour < nightStart
        }
        return if (isDay) schedule.dayMode else schedule.nightMode
    }

    fun formatHour(hour: Int): String {
        val h = ((hour % 24) + 24) % 24
        return "${h.toString().padStart(2, '0')}:00"
    }
}

object HexColorCodec {
    fun parseHexArgb(raw: String): Int? {
        val cleaned = raw.trim().removePrefix("#").uppercase()
        if (cleaned.length != 6) return null
        if (!cleaned.all { it in '0'..'9' || it in 'A'..'F' }) return null
        val rgb = cleaned.toIntOrNull(16) ?: return null
        return (0xFF000000.toInt()) or rgb
    }

    fun toHexRgb(argb: Int): String {
        val rgb = argb and 0x00FFFFFF
        return "#" + rgb.toString(16).uppercase().padStart(6, '0')
    }
}

object ColorMath {
    data class Hsl(val h: Float, val s: Float, val l: Float)

    fun argbToHsl(argb: Int): Hsl {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC
        val l = (maxC + minC) / 2f
        if (delta < 0.0001f) return Hsl(0f, 0f, l)
        val s = if (l > 0.5f) delta / (2f - maxC - minC) else delta / (maxC + minC)
        val h = when (maxC) {
            r -> ((g - b) / delta + (if (g < b) 6f else 0f)) * 60f
            g -> ((b - r) / delta + 2f) * 60f
            else -> ((r - g) / delta + 4f) * 60f
        }
        return Hsl(((h % 360f) + 360f) % 360f, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
    }

    fun hslToArgb(h: Float, s: Float, l: Float): Int {
        val hn = ((h % 360f) + 360f) % 360f
        val sn = s.coerceIn(0f, 1f)
        val ln = l.coerceIn(0f, 1f)
        val c = (1f - abs(2f * ln - 1f)) * sn
        val x = c * (1f - abs((hn / 60f) % 2f - 1f))
        val m = ln - c / 2f
        val (r1, g1, b1) = when {
            hn < 60f -> Triple(c, x, 0f)
            hn < 120f -> Triple(x, c, 0f)
            hn < 180f -> Triple(0f, c, x)
            hn < 240f -> Triple(0f, x, c)
            hn < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun applyVibrancy(argb: Int, vibrancy: Float): Int {
        val hsl = argbToHsl(argb)
        val scaledS = (hsl.s * vibrancy.coerceIn(0.5f, 1.5f)).coerceIn(0f, 1f)
        return hslToArgb(hsl.h, scaledS, hsl.l)
    }

    fun relativeLuminance(argb: Int): Double {
        fun channel(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = channel((argb ushr 16) and 0xFF)
        val g = channel((argb ushr 8) and 0xFF)
        val b = channel(argb and 0xFF)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun contrastRatio(fgArgb: Int, bgArgb: Int): Double {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        val hi = max(l1, l2)
        val lo = min(l1, l2)
        return (hi + 0.05) / (lo + 0.05)
    }
}

object ScreenOverrideCodec {
    val ALLOWED_KEYS = setOf("home", "library", "player", "settings")

    fun encode(map: Map<String, Int>): String =
        map.entries
            .filter { it.key in ALLOWED_KEYS && it.value != 0 }
            .joinToString(",") { "${it.key}:${HexColorCodec.toHexRgb(it.value)}" }

    fun decode(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return buildMap {
            raw.split(",").forEach { entry ->
                val parts = entry.split(":", limit = 2)
                if (parts.size == 2) {
                    val key = parts[0].trim().lowercase()
                    val argb = HexColorCodec.parseHexArgb(parts[1])
                    if (key in ALLOWED_KEYS && argb != null) put(key, argb)
                }
            }
        }
    }
}

/** Pure-Kotlin JSON codec for saved named CustomizationProfiles (safe for JVM unit tests). */
object CustomizationProfileCodec {
    fun encodeList(profiles: List<CustomizationProfile>): String {
        val capped = profiles.take(CustomizationProfile.MAX_PROFILES)
        return capped.joinToString(prefix = "[", postfix = "]", separator = ",") { p ->
            buildString {
                append('{')
                append("\"id\":\"").append(esc(p.id)).append('"')
                append(",\"name\":\"").append(esc(CustomizationProfile.sanitizeName(p.name))).append('"')
                append(",\"at\":").append(p.updatedAtMs)
                append(",\"tm\":\"").append(esc(p.themeMode.name)).append('"')
                append(",\"sk\":\"").append(esc(p.skinId)).append('"')
                append(",\"cs\":\"").append(esc(p.colorSource.name)).append('"')
                append(",\"sc\":").append(p.seedColor)
                append(",\"hx\":\"").append(esc(p.accentHexPreview)).append('"')
                append(",\"lk\":\"").append(esc(p.lookCode)).append('"')
                append('}')
            }
        }
    }

    fun decodeList(raw: String?): List<CustomizationProfile> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = parseJsonArrayOfObjects(raw)
            arr.mapNotNull { obj ->
                val id = (obj["id"] as? String)?.trim().orEmpty()
                if (id.isEmpty()) return@mapNotNull null
                val name = CustomizationProfile.sanitizeName((obj["name"] as? String).orEmpty())
                val at = (obj["at"] as? Number)?.toLong() ?: 0L
                val tm = runCatching { ThemeMode.valueOf((obj["tm"] as? String) ?: "DARK") }.getOrDefault(ThemeMode.DARK)
                val sk = (obj["sk"] as? String)?.ifBlank { "studio_amber" } ?: "studio_amber"
                val cs = runCatching { ColorSource.valueOf((obj["cs"] as? String) ?: "PULSE_PALETTE") }.getOrDefault(ColorSource.PULSE_PALETTE)
                val sc = (obj["sc"] as? Number)?.toInt() ?: 0
                val hx = (obj["hx"] as? String)?.ifBlank { "#F5A623" } ?: "#F5A623"
                val lk = (obj["lk"] as? String).orEmpty()
                CustomizationProfile(
                    id = id,
                    name = name,
                    updatedAtMs = at,
                    themeMode = tm,
                    skinId = sk,
                    colorSource = cs,
                    seedColor = sc,
                    accentHexPreview = hx,
                    lookCode = lk
                )
            }.take(CustomizationProfile.MAX_PROFILES)
        }.getOrDefault(emptyList())
    }

    fun upsert(existing: List<CustomizationProfile>, profile: CustomizationProfile): List<CustomizationProfile> {
        val clean = profile.copy(name = CustomizationProfile.sanitizeName(profile.name))
        val idx = existing.indexOfFirst { it.id == clean.id }
        val next = existing.toMutableList()
        if (idx >= 0) {
            next[idx] = clean
        } else {
            if (next.size >= CustomizationProfile.MAX_PROFILES) {
                return existing
            }
            next.add(0, clean)
        }
        return next
    }

    fun rename(existing: List<CustomizationProfile>, id: String, newName: String): List<CustomizationProfile> =
        existing.map { if (it.id == id) it.copy(name = CustomizationProfile.sanitizeName(newName)) else it }

    fun delete(existing: List<CustomizationProfile>, id: String): List<CustomizationProfile> =
        existing.filterNot { it.id == id }

    fun duplicate(
        existing: List<CustomizationProfile>,
        sourceId: String,
        newId: String,
        nowMs: Long
    ): List<CustomizationProfile> {
        if (existing.size >= CustomizationProfile.MAX_PROFILES) return existing
        val src = existing.firstOrNull { it.id == sourceId } ?: return existing
        val copyName = CustomizationProfile.sanitizeName("${src.name} Copy")
        return listOf(src.copy(id = newId, name = copyName, updatedAtMs = nowMs)) + existing
    }

    private fun esc(s: String): String = buildString {
        s.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    internal fun parseJsonArrayOfObjects(input: String): List<Map<String, Any?>> {
        var i = 0
        fun skipWs() {
            while (i < input.length && input[i].isWhitespace()) i++
        }
        fun parseString(): String {
            require(i < input.length && input[i] == '"')
            i++
            val sb = StringBuilder()
            while (i < input.length) {
                val c = input[i++]
                if (c == '"') return sb.toString()
                if (c == '\\') {
                    val esc = input[i++]
                    when (esc) {
                        '"', '\\', '/' -> sb.append(esc)
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            sb.append(input.substring(i, i + 4).toInt(16).toChar())
                            i += 4
                        }
                        else -> sb.append(esc)
                    }
                } else sb.append(c)
            }
            error("Unterminated string")
        }
        fun parseVal(): Any? {
            skipWs()
            return when (input[i]) {
                '"' -> parseString()
                't' -> { i += 4; true }
                'f' -> { i += 5; false }
                'n' -> { i += 4; null }
                else -> {
                    val start = i
                    while (i < input.length && (input[i].isDigit() || input[i] == '-' || input[i] == '.')) i++
                    val ns = input.substring(start, i)
                    if ('.' in ns) ns.toDouble() else ns.toLong()
                }
            }
        }
        fun parseObj(): Map<String, Any?> {
            skipWs()
            require(input[i++] == '{')
            val map = linkedMapOf<String, Any?>()
            skipWs()
            if (input[i] == '}') { i++; return map }
            while (true) {
                skipWs()
                val k = parseString()
                skipWs()
                require(input[i++] == ':')
                map[k] = parseVal()
                skipWs()
                val ch = input[i++]
                if (ch == '}') return map
                require(ch == ',')
            }
        }
        skipWs()
        require(input[i++] == '[')
        val out = mutableListOf<Map<String, Any?>>()
        skipWs()
        if (i < input.length && input[i] == ']') return out
        while (true) {
            out += parseObj()
            skipWs()
            val ch = input[i++]
            if (ch == ']') return out
            require(ch == ',')
        }
    }
}
