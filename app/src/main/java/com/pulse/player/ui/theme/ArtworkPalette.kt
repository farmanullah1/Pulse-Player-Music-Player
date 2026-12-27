package com.pulse.player.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * Multi-stop color palette extracted from the currently playing track's album art.
 * Used by dynamic blur backgrounds and frosted glassmorphism skins to stay synced
 * with artwork tones while maintaining contrast.
 */
@Immutable
data class ArtworkPalette(
    val primary: Color = Pulse.StudioAmber,
    val secondary: Color = Pulse.Violet,
    val tertiary: Color = Pulse.Cyan,
    val deepBase: Color = Color(0xFF0E1018),
    val hasArtwork: Boolean = false
) {
    companion object {
        val Default = ArtworkPalette()

        /**
         * Builds a harmonious palette from raw Palette ARGB swatches (0 = missing).
         * Safe on JVM unit tests because it only uses pure Compose Color math.
         */
        fun fromSwatches(
            vibrantArgb: Int,
            lightVibrantArgb: Int,
            darkVibrantArgb: Int,
            mutedArgb: Int,
            darkMutedArgb: Int,
            dominantArgb: Int,
            hasArtwork: Boolean
        ): ArtworkPalette {
            if (!hasArtwork) return Default
            val primaryArgb = firstNonZero(vibrantArgb, lightVibrantArgb, dominantArgb, mutedArgb)
            val primary = if (primaryArgb != 0) ensureChromaticLift(Color(primaryArgb)) else Pulse.StudioAmber

            val secondaryArgb = firstNonZero(
                mutedArgb.takeIf { it != primaryArgb } ?: 0,
                lightVibrantArgb.takeIf { it != primaryArgb } ?: 0,
                darkVibrantArgb.takeIf { it != primaryArgb } ?: 0,
                dominantArgb.takeIf { it != primaryArgb } ?: 0
            )
            val secondary = if (secondaryArgb != 0) {
                ensureChromaticLift(Color(secondaryArgb))
            } else {
                lerp(primary, Pulse.Violet, 0.42f)
            }

            val tertiaryArgb = firstNonZero(
                darkVibrantArgb.takeIf { it != primaryArgb && it != secondaryArgb } ?: 0,
                lightVibrantArgb.takeIf { it != primaryArgb && it != secondaryArgb } ?: 0,
                dominantArgb.takeIf { it != primaryArgb && it != secondaryArgb } ?: 0
            )
            val tertiary = if (tertiaryArgb != 0) {
                ensureChromaticLift(Color(tertiaryArgb))
            } else {
                lerp(primary, Pulse.Cyan, 0.48f)
            }

            val baseArgb = firstNonZero(darkMutedArgb, darkVibrantArgb, dominantArgb)
            val rawBase = if (baseArgb != 0) Color(baseArgb) else Color(0xFF10131C)
            val deepBase = lerp(rawBase, Color(0xFF06070B), 0.68f)

            return ArtworkPalette(
                primary = primary,
                secondary = secondary,
                tertiary = tertiary,
                deepBase = deepBase,
                hasArtwork = true
            )
        }

        private fun firstNonZero(vararg values: Int): Int {
            for (v in values) if (v != 0) return v
            return 0
        }

        private fun ensureChromaticLift(c: Color): Color {
            val lum = c.luminance()
            return when {
                lum < 0.14f -> lerp(c, Color.White, 0.34f)
                lum > 0.85f -> lerp(c, Color(0xFF1A1E2A), 0.25f)
                else -> c
            }
        }
    }
}

@Immutable
data class FrostedGlassStyle(
    val blurIntensity: Float = DEFAULT_BLUR,
    val tintAlpha: Float = DEFAULT_TINT,
    val globalChrome: Boolean = true,
    val active: Boolean = false
) {
    val chromeGlassEnabled: Boolean get() = active && globalChrome

    companion object {
        const val MIN_BLUR = 0.20f
        const val MAX_BLUR = 1.00f
        const val DEFAULT_BLUR = 0.72f

        const val MIN_TINT = 0.08f
        const val MAX_TINT = 0.48f
        const val DEFAULT_TINT = 0.22f

        fun clamped(
            blurIntensity: Float,
            tintAlpha: Float,
            globalChrome: Boolean = true,
            active: Boolean = false
        ): FrostedGlassStyle {
            val safeBlur = if (blurIntensity.isFinite()) blurIntensity.coerceIn(MIN_BLUR, MAX_BLUR) else DEFAULT_BLUR
            val safeTint = if (tintAlpha.isFinite()) tintAlpha.coerceIn(MIN_TINT, MAX_TINT) else DEFAULT_TINT
            return FrostedGlassStyle(
                blurIntensity = safeBlur,
                tintAlpha = safeTint,
                globalChrome = globalChrome,
                active = active
            )
        }
    }
}

val LocalArtworkPalette = staticCompositionLocalOf { ArtworkPalette.Default }
val LocalArtworkUri = staticCompositionLocalOf<String?> { null }
val LocalFrostedStyle = staticCompositionLocalOf { FrostedGlassStyle() }

