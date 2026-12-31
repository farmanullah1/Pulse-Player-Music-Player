package com.pulse.player.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pulse.player.R
import com.pulse.player.data.settings.FontStylePreset
import com.pulse.player.data.settings.LetterSpacingPreset

val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val FrauncesFamily = FontFamily(
    Font(R.font.fraunces, FontWeight.Normal),
    Font(R.font.fraunces, FontWeight.Medium),
    Font(R.font.fraunces, FontWeight.SemiBold),
    Font(R.font.fraunces, FontWeight.Bold)
)

val DmSansFamily = FontFamily(
    Font(R.font.dm_sans, FontWeight.Normal),
    Font(R.font.dm_sans, FontWeight.Medium),
    Font(R.font.dm_sans, FontWeight.SemiBold),
    Font(R.font.dm_sans, FontWeight.Bold)
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold)
)

val PlayfairDisplayFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.Medium),
    Font(R.font.playfair_display, FontWeight.SemiBold),
    Font(R.font.playfair_display, FontWeight.Bold)
)

val InterFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

/** Tabular monospace style for timestamps, countdowns, and audio signal metrics. */
val TabularMono = TextStyle(
    fontFamily = JetBrainsMonoFamily,
    fontFeatureSettings = "tnum"
)

fun pulseTypography(
    preset: FontStylePreset = FontStylePreset.MODERN,
    fontScale: Float = 1.0f,
    letterSpacingPreset: LetterSpacingPreset = LetterSpacingPreset.NORMAL
): Typography {
    val displayFamily = when (preset) {
        FontStylePreset.MODERN -> SpaceGroteskFamily
        FontStylePreset.EDITORIAL -> FrauncesFamily
        FontStylePreset.TECHNICAL -> JetBrainsMonoFamily
    }
    val bodyFamily = when (preset) {
        FontStylePreset.MODERN -> DmSansFamily
        FontStylePreset.EDITORIAL -> InterFamily
        FontStylePreset.TECHNICAL -> DmSansFamily
    }
    val labelFamily = when (preset) {
        FontStylePreset.TECHNICAL -> JetBrainsMonoFamily
        FontStylePreset.EDITORIAL -> DmSansFamily
        FontStylePreset.MODERN -> PlusJakartaSansFamily
    }
    val s = fontScale.coerceIn(0.85f, 1.30f)
    val ls = letterSpacingPreset.deltaEm

    fun scaled(style: TextStyle): TextStyle {
        val nextSize = (style.fontSize.value * s).sp
        val nextLine = (style.lineHeight.value * s).sp
        val nextTrack = (style.letterSpacing.value + ls * style.fontSize.value).sp
        return style.copy(fontSize = nextSize, lineHeight = nextLine, letterSpacing = nextTrack)
    }

    return Typography(
        displayLarge = scaled(
            TextStyle(
                fontFamily = displayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 44.sp,
                lineHeight = 50.sp,
                letterSpacing = (-0.75).sp
            )
        ),
        displayMedium = scaled(
            TextStyle(
                fontFamily = displayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                lineHeight = 42.sp,
                letterSpacing = (-0.4).sp
            )
        ),
        displaySmall = scaled(
            TextStyle(
                fontFamily = displayFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 30.sp,
                lineHeight = 36.sp,
                letterSpacing = (-0.25).sp
            )
        ),
        headlineLarge = scaled(
            TextStyle(
                fontFamily = displayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                lineHeight = 34.sp,
                letterSpacing = (-0.3).sp
            )
        ),
        headlineMedium = scaled(
            TextStyle(
                fontFamily = displayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                letterSpacing = (-0.2).sp
            )
        ),
        headlineSmall = scaled(
            TextStyle(
                fontFamily = displayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                lineHeight = 27.sp,
                letterSpacing = (-0.1).sp
            )
        ),
        titleLarge = scaled(
            TextStyle(
                fontFamily = displayFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                letterSpacing = (-0.1).sp
            )
        ),
        titleMedium = scaled(
            TextStyle(
                fontFamily = labelFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                letterSpacing = 0.05.sp
            )
        ),
        titleSmall = scaled(
            TextStyle(
                fontFamily = labelFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.1.sp
            )
        ),
        bodyLarge = scaled(
            TextStyle(
                fontFamily = bodyFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.1.sp
            )
        ),
        bodyMedium = scaled(
            TextStyle(
                fontFamily = bodyFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.12.sp
            )
        ),
        bodySmall = scaled(
            TextStyle(
                fontFamily = bodyFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                letterSpacing = 0.15.sp
            )
        ),
        labelLarge = scaled(
            TextStyle(
                fontFamily = labelFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                letterSpacing = 0.15.sp
            )
        ),
        labelMedium = scaled(
            TextStyle(
                fontFamily = labelFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.35.sp
            )
        ),
        labelSmall = scaled(
            TextStyle(
                fontFamily = labelFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                letterSpacing = 0.45.sp
            )
        )
    )
}

val PulseTypography = pulseTypography(FontStylePreset.MODERN)
