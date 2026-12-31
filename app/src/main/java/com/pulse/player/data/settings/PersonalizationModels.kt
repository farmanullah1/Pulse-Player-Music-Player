package com.pulse.player.data.settings

import androidx.compose.runtime.Immutable

enum class CardSurfaceStyle(val id: String, val label: String, val subtitle: String) {
    ELEVATED("ELEVATED", "Elevated", "Soft depth shadow"),
    OUTLINED("OUTLINED", "Outlined", "Crisp hairline border"),
    FLAT("FLAT", "Flat", "Clean solid surface"),
    TONAL_GLASS("TONAL_GLASS", "Tonal Glass", "Translucent tint");

    companion object {
        fun fromId(raw: String?): CardSurfaceStyle =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: ELEVATED
    }
}

enum class TrackRowDensity(
    val id: String,
    val label: String,
    val minHeightDp: Int,
    val verticalPaddingDp: Int,
    val artworkSizeDp: Int
) {
    COMPACT("COMPACT", "Compact", 52, 5, 38),
    BALANCED("BALANCED", "Balanced", 64, 8, 48),
    SPACIOUS("SPACIOUS", "Spacious", 76, 12, 56);

    companion object {
        fun fromId(raw: String?): TrackRowDensity =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: BALANCED
    }
}

enum class NpArtworkShape(val id: String, val label: String) {
    ROUNDED("ROUNDED", "Rounded"),
    SQUARE("SQUARE", "Square"),
    CIRCLE("CIRCLE", "Circle"),
    VINYL("VINYL", "Vinyl Disc");

    companion object {
        fun fromId(raw: String?): NpArtworkShape =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: ROUNDED
    }
}

enum class NpPlayButtonShape(val id: String, val label: String) {
    CIRCLE("CIRCLE", "Circle"),
    SQUIRCLE("SQUIRCLE", "Squircle"),
    ROUNDED_SQUARE("ROUNDED_SQUARE", "Rounded"),
    CAPSULE("CAPSULE", "Capsule");

    companion object {
        fun fromId(raw: String?): NpPlayButtonShape =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: CIRCLE
    }
}

enum class NpBackgroundStyle(val id: String, val label: String, val subtitle: String) {
    BLURRED_ART("BLURRED_ART", "Blurred Art", "Soft artwork backdrop"),
    MESH_GRADIENT("MESH_GRADIENT", "Mesh Gradient", "Dynamic palette blend"),
    SOLID_AMOLED("SOLID_AMOLED", "Pure Dark", "Minimal high contrast"),
    AMBIENT_GLOW("AMBIENT_GLOW", "Ambient Glow", "Radial halo behind cover");

    companion object {
        fun fromId(raw: String?): NpBackgroundStyle =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: BLURRED_ART
    }
}

enum class AnimationSpeedPreset(val id: String, val label: String, val scale: Float) {
    INSTANT("INSTANT", "Instant", 0f),
    SNAPPY("SNAPPY", "Snappy", 0.6f),
    NORMAL("NORMAL", "Normal", 1.0f),
    RELAXED("RELAXED", "Relaxed", 1.5f);

    companion object {
        fun fromId(raw: String?): AnimationSpeedPreset =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: NORMAL
    }
}

enum class NavTransitionStyle(val id: String, val label: String) {
    SLIDE("SLIDE", "Slide"),
    FADE("FADE", "Fade"),
    ZOOM("ZOOM", "Zoom"),
    NONE("NONE", "None");

    companion object {
        fun fromId(raw: String?): NavTransitionStyle =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: FADE
    }
}

enum class ShakeSensitivity(
    val id: String,
    val label: String,
    val thresholdG: Float
) {
    OFF("OFF", "Off", Float.MAX_VALUE),
    LIGHT("LIGHT", "Light", 1.35f),
    MEDIUM("MEDIUM", "Medium", 2.0f),
    STRONG("STRONG", "Strong", 2.8f);

    companion object {
        fun fromId(raw: String?): ShakeSensitivity =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: OFF
    }
}

@Immutable
data class TrackRowConfig(
    val density: TrackRowDensity = TrackRowDensity.BALANCED,
    val showAlbum: Boolean = true,
    val showDuration: Boolean = true,
    val showCodecBadge: Boolean = true,
    val showArtwork: Boolean = true,
    val showFavorite: Boolean = true
)

@Immutable
data class NowPlayingStyleConfig(
    val artworkShape: NpArtworkShape = NpArtworkShape.ROUNDED,
    val playButtonShape: NpPlayButtonShape = NpPlayButtonShape.CIRCLE,
    val backgroundStyle: NpBackgroundStyle = NpBackgroundStyle.BLURRED_ART
)

object PersonalizationSanitizer {
    const val MAX_GREETING_NAME_LENGTH = 24
    const val MIN_CORNER_RADIUS_DP = 0
    const val MAX_CORNER_RADIUS_DP = 32

    fun sanitizeGreetingName(raw: String): String =
        raw.replace(Regex("[\\r\\n\\t]+"), " ")
            .trim()
            .take(MAX_GREETING_NAME_LENGTH)

    fun clampCornerRadius(raw: Int): Int =
        raw.coerceIn(MIN_CORNER_RADIUS_DP, MAX_CORNER_RADIUS_DP)

    fun sanitizeHomeTabs(
        tabs: List<String>,
        allowed: Set<String>
    ): List<String> {
        val cleaned = tabs
            .map { it.trim().lowercase() }
            .filter { it in allowed }
            .distinct()
        return cleaned.ifEmpty { listOf("home") }
    }

    fun sanitizeStartTab(candidate: String, visibleTabs: List<String>): String {
        val normalized = candidate.trim().lowercase()
        return if (normalized in visibleTabs) normalized else visibleTabs.firstOrNull() ?: "home"
    }
}
