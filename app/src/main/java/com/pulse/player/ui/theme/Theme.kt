package com.pulse.player.ui.theme

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pulse.player.data.settings.CardSurfaceStyle
import com.pulse.player.data.settings.ChromeConfig
import com.pulse.player.data.settings.ColorEngineConfig
import com.pulse.player.data.settings.ColorMath
import com.pulse.player.data.settings.ColorSource
import com.pulse.player.data.settings.FontStylePreset
import com.pulse.player.data.settings.GlassBorderStyle
import com.pulse.player.data.settings.HapticStrength
import com.pulse.player.data.settings.NavTransitionStyle
import com.pulse.player.data.settings.NowPlayingStyleConfig
import com.pulse.player.data.settings.ScreenLayoutConfig
import com.pulse.player.data.settings.ThemeMode
import com.pulse.player.data.settings.TrackRowConfig
import com.pulse.player.data.settings.TypographyComfortConfig
import com.pulse.player.ui.themes.MountainSunset
import com.pulse.player.ui.themes.StarField
import com.pulse.player.ui.themes.WavesCanvas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// ─── Composition locals ───────────────────────────────────────────────────────

val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalSkin = staticCompositionLocalOf { Skins[0] }
val LocalAccent = staticCompositionLocalOf { Pulse.StudioAmber }
val LocalPulseTokens = staticCompositionLocalOf { PulseTokens.Dark }
val LocalDarkTheme = staticCompositionLocalOf { true }
val LocalFontStyle = staticCompositionLocalOf { FontStylePreset.MODERN }
val LocalListDensity = staticCompositionLocalOf { 1 }
val LocalAlbumGridColumns = staticCompositionLocalOf { 2 }
val LocalAnimationIntensity = staticCompositionLocalOf { 2 }
val LocalPowerSaveMode = staticCompositionLocalOf { false }
val LocalGlassBorderStyle = staticCompositionLocalOf { GlassBorderStyle.SUBTLE }
val LocalFilmGrainEnabled = staticCompositionLocalOf { true }
val LocalHapticStrength = staticCompositionLocalOf { HapticStrength.LIGHT }
val LocalSeekStepSeconds = staticCompositionLocalOf { 10 }
val LocalDoubleTapSeekEnabled = staticCompositionLocalOf { true }
val LocalCardStyle = staticCompositionLocalOf { CardSurfaceStyle.ELEVATED }
val LocalTrackRowConfig = staticCompositionLocalOf { TrackRowConfig() }
val LocalNowPlayingStyle = staticCompositionLocalOf { NowPlayingStyleConfig() }
val LocalMotionScale = staticCompositionLocalOf { 1.0f }
val LocalTransitionStyle = staticCompositionLocalOf { NavTransitionStyle.FADE }
val LocalHeroGreetingName = staticCompositionLocalOf { "" }
val LocalColorEngineConfig = staticCompositionLocalOf { ColorEngineConfig() }
val LocalChromeConfig = staticCompositionLocalOf { ChromeConfig() }
val LocalScreenLayoutConfig = staticCompositionLocalOf { ScreenLayoutConfig() }
val LocalTypographyComfort = staticCompositionLocalOf { TypographyComfortConfig() }

// ─── Dynamic color scheme builder ─────────────────────────────────────────────

/**
 * Ensures any dynamic/extracted accent color achieves readable contrast against
 * either dark surfaces (lifted luminance) or light surfaces (deepened luminance).
 */
fun normalizeAccentForMode(raw: Color, dark: Boolean): Color {
    val lum = raw.luminance()
    return if (dark) {
        when {
            lum < 0.25f -> lerp(raw, Color.White, 0.42f)
            lum < 0.42f -> lerp(raw, Color.White, 0.2f)
            else -> raw
        }
    } else {
        when {
            lum > 0.35f -> lerp(raw, Color(0xFF0F131A), 0.52f)
            lum > 0.22f -> lerp(raw, Color(0xFF0F131A), 0.28f)
            else -> raw
        }
    }
}

private fun buildColorScheme(
    dark: Boolean,
    amoled: Boolean,
    accent: Color,
    skin: Skin,
    colorEngine: ColorEngineConfig = ColorEngineConfig()
): ColorScheme {
    val tintStrength = colorEngine.surfaceTintStrength.coerceIn(0f, 1f) * 0.22f
    val rawBg = when {
        amoled -> Color.Black
        dark -> Pulse.Bg
        else -> skin.lightColors.firstOrNull() ?: Color(0xFFF7F6FA)
    }
    val bg = if (amoled || tintStrength <= 0.001f) rawBg else lerp(rawBg, accent, tintStrength * 0.55f)
    val rawSurface = when {
        amoled -> Color(0xFF0D0E12)
        dark -> Pulse.Surface
        else -> Color.White
    }
    val surface = if (tintStrength <= 0.001f) rawSurface else lerp(rawSurface, accent, tintStrength * 0.65f)
    val rawSurfaceVariant = when {
        amoled -> Color(0xFF16181F)
        dark -> Pulse.Elevated
        else -> skin.lightColors.lastOrNull() ?: Color(0xFFEEEAF7)
    }
    val surfaceVariant = if (tintStrength <= 0.001f) rawSurfaceVariant else lerp(rawSurfaceVariant, accent, tintStrength * 0.7f)
    val onPrimary = if (accent.luminance() > 0.56f) Color(0xFF0A0D12) else Color.White
    val customSecondary = colorEngine.secondarySeedColor.takeIf { it != 0 }?.let {
        normalizeAccentForMode(Color(ColorMath.applyVibrancy(it, colorEngine.colorVibrancy)), dark)
    }
    val highContrast = colorEngine.highContrastText

    return if (dark) {
        val primaryContainer = lerp(surfaceVariant, accent, if (highContrast) 0.34f else 0.28f)
        val secondary = customSecondary ?: lerp(accent, Pulse.Violet, 0.35f)
        val tertiary = lerp(accent, Pulse.Mint, 0.45f)
        val hiText = if (highContrast) Color.White else Pulse.TextHi
        val midText = if (highContrast) Color(0xFFDDE2EE) else Pulse.TextMid
        darkColorScheme(
            primary = accent,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = hiText,
            secondary = secondary,
            onSecondary = if (secondary.luminance() > 0.56f) Color(0xFF0A0D12) else Color.White,
            secondaryContainer = lerp(surfaceVariant, secondary, 0.24f),
            onSecondaryContainer = hiText,
            tertiary = tertiary,
            onTertiary = if (tertiary.luminance() > 0.56f) Color(0xFF0A0D12) else Color.White,
            tertiaryContainer = lerp(surfaceVariant, tertiary, 0.24f),
            onTertiaryContainer = hiText,
            background = bg,
            onBackground = hiText,
            surface = surface,
            onSurface = hiText,
            surfaceVariant = surfaceVariant,
            surfaceContainerLowest = if (amoled) Color.Black else Color(0xFF0C0D12),
            surfaceContainerLow = if (amoled) Color(0xFF090A0D) else Color(0xFF15171E),
            surfaceContainer = surface,
            surfaceContainerHigh = if (amoled) Color(0xFF1C1E26) else Color(0xFF282B36),
            surfaceContainerHighest = if (amoled) Color(0xFF232630) else Color(0xFF313544),
            surfaceBright = if (amoled) Color(0xFF252832) else Color(0xFF2E3240),
            surfaceDim = bg,
            surfaceTint = accent,
            onSurfaceVariant = midText,
            inverseSurface = hiText,
            inverseOnSurface = Color(0xFF14151B),
            inversePrimary = lerp(accent, Color.Black, 0.35f),
            outline = if (highContrast) Color(0xFF6B7388) else if (amoled) Color(0xFF343846) else Pulse.Outline,
            outlineVariant = if (highContrast) Color(0xFF454B5E) else if (amoled) Color(0xFF222530) else Color(0xFF2A2E3B),
            scrim = Color.Black,
            error = Pulse.Error,
            onError = Color(0xFF1D0209),
            errorContainer = Color(0xFF4A1020),
            onErrorContainer = Color(0xFFFFD9DF)
        )
    } else {
        val primaryContainer = lerp(Color.White, accent, if (highContrast) 0.22f else 0.16f)
        val secondary = customSecondary ?: lerp(accent, Color(0xFF4A3D8F), 0.3f)
        val tertiary = lerp(accent, Color(0xFF007955), 0.4f)
        val lightOn = if (highContrast) Color(0xFF05040A) else Color(0xFF181523)
        val lightMid = if (highContrast) Color(0xFF2A2538) else Color(0xFF524C63)
        lightColorScheme(
            primary = accent,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = lightOn,
            secondary = secondary,
            onSecondary = if (secondary.luminance() > 0.56f) Color(0xFF0A0D12) else Color.White,
            secondaryContainer = lerp(Color.White, secondary, 0.14f),
            onSecondaryContainer = lightOn,
            tertiary = tertiary,
            onTertiary = Color.White,
            tertiaryContainer = lerp(Color.White, tertiary, 0.16f),
            onTertiaryContainer = Color(0xFF0C2019),
            background = bg,
            onBackground = lightOn,
            surface = surface,
            onSurface = lightOn,
            surfaceVariant = surfaceVariant,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = lerp(bg, Color.White, 0.5f),
            surfaceContainer = lerp(bg, surfaceVariant, 0.45f),
            surfaceContainerHigh = lerp(surfaceVariant, Color.White, 0.35f),
            surfaceContainerHighest = surfaceVariant,
            surfaceBright = Color.White,
            surfaceDim = surfaceVariant,
            surfaceTint = accent,
            onSurfaceVariant = lightMid,
            inverseSurface = Color(0xFF22202E),
            inverseOnSurface = Color(0xFFF5F4FA),
            inversePrimary = lerp(accent, Color.White, 0.35f),
            outline = if (highContrast) Color(0xFF6B6280) else Color(0xFFC9C0DF),
            outlineVariant = if (highContrast) Color(0xFFABA2BE) else Color(0xFFE3DDF0),
            scrim = Color.Black,
            error = Color(0xFFC62846),
            onError = Color.White,
            errorContainer = Color(0xFFFFDADE),
            onErrorContainer = Color(0xFF41000E)
        )
    }
}

// ─── PulseTheme ───────────────────────────────────────────────────────────────

@Composable
fun PulseTheme(
    mode: ThemeMode,
    skin: Skin = Skins[0],
    reducedMotion: Boolean = false,
    accent: Color = Pulse.StudioAmber,
    colorSource: ColorSource = ColorSource.PULSE_PALETTE,
    seedColor: Int = 0,
    artworkAccent: Color = Pulse.StudioAmber,
    cornerRadiusDp: Int = 16,
    fontStyle: FontStylePreset = FontStylePreset.MODERN,
    listDensity: Int = 1,
    albumGridColumns: Int = 2,
    animationIntensity: Int = 2,
    powerSaveMode: Boolean = false,
    glassBorderStyle: GlassBorderStyle = GlassBorderStyle.SUBTLE,
    filmGrainEnabled: Boolean = true,
    hapticStrength: HapticStrength = HapticStrength.LIGHT,
    seekStepSeconds: Int = 10,
    doubleTapSeekEnabled: Boolean = true,
    cardSurfaceStyle: CardSurfaceStyle = CardSurfaceStyle.ELEVATED,
    trackRowConfig: TrackRowConfig = TrackRowConfig(),
    nowPlayingStyle: NowPlayingStyleConfig = NowPlayingStyleConfig(),
    motionScale: Float = 1.0f,
    transitionStyle: NavTransitionStyle = NavTransitionStyle.FADE,
    heroGreetingName: String = "",
    colorEngine: ColorEngineConfig = ColorEngineConfig(),
    chromeConfig: ChromeConfig = ChromeConfig(),
    screenLayoutConfig: ScreenLayoutConfig = ScreenLayoutConfig(),
    typographyComfort: TypographyComfortConfig = TypographyComfortConfig(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT  -> false
        else             -> true
    }
    val amoled = mode == ThemeMode.AMOLED

    // Resolve accent color cleanly for the active light/dark polarity + vibrancy
    val baseAccentTarget: Color = when (colorSource) {
        ColorSource.PULSE_PALETTE  -> if (dark) skin.accentDark else skin.accentLight
        ColorSource.ARTWORK_DRIVEN -> normalizeAccentForMode(artworkAccent, dark)
        ColorSource.CUSTOM_SEED    -> {
            val base = if (seedColor != 0) Color(seedColor) else accent
            normalizeAccentForMode(base, dark)
        }
        ColorSource.MATERIAL_YOU   -> if (dark) skin.accentDark else skin.accentLight
    }
    val rawAccentTarget: Color = remember(baseAccentTarget, colorEngine.colorVibrancy) {
        if (kotlin.math.abs(colorEngine.colorVibrancy - 1f) < 0.02f) baseAccentTarget
        else Color(ColorMath.applyVibrancy(baseAccentTarget.toArgb(), colorEngine.colorVibrancy))
    }
    val rawAccent by animateColorAsState(
        targetValue = rawAccentTarget,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 360),
        label = "pulseAccent"
    )

    val scheme = when {
        colorSource == ColorSource.MATERIAL_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dynamic = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (amoled) {
                dynamic.copy(
                    background = Color.Black,
                    surface = Color(0xFF0A0A0C),
                    surfaceVariant = Color(0xFF14141A),
                    surfaceContainerLowest = Color.Black,
                    surfaceContainerLow = Color(0xFF060608),
                    surfaceContainer = Color(0xFF0C0D11),
                    surfaceContainerHigh = Color(0xFF1A1A22),
                    surfaceContainerHighest = Color(0xFF22242E),
                    outline = Color(0xFF343846),
                    outlineVariant = Color(0xFF222530)
                )
            } else {
                dynamic
            }
        }
        else -> buildColorScheme(dark = dark, amoled = amoled, accent = rawAccent, skin = skin, colorEngine = colorEngine)
    }

    val resolvedAccent by animateColorAsState(
        targetValue = scheme.primary,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 360),
        label = "pulseResolvedAccent"
    )

    val tokens = when {
        amoled -> PulseTokens.Amoled.copy(
            accent = resolvedAccent,
            accentOnSurface = resolvedAccent,
            playbackActive = resolvedAccent,
            navSelected = resolvedAccent,
            selectedOverlay = resolvedAccent.copy(alpha = 0.16f),
            queueCurrent = resolvedAccent.copy(alpha = 0.15f)
        )
        dark -> PulseTokens.Dark.copy(
            accent = resolvedAccent,
            accentOnSurface = resolvedAccent,
            playbackActive = resolvedAccent,
            navSelected = resolvedAccent,
            selectedOverlay = resolvedAccent.copy(alpha = 0.15f),
            queueCurrent = resolvedAccent.copy(alpha = 0.15f)
        )
        else -> PulseTokens.Light.copy(
            bgPrimary = scheme.background,
            bgSecondary = scheme.surface,
            bgElevated = scheme.surfaceVariant,
            accent = resolvedAccent,
            accentOnSurface = resolvedAccent,
            playbackActive = resolvedAccent,
            navSelected = resolvedAccent,
            selectedOverlay = resolvedAccent.copy(alpha = 0.12f),
            queueCurrent = resolvedAccent.copy(alpha = 0.12f)
        )
    }

    val radius = cornerRadiusDp.coerceIn(0, 32)
    val typography = remember(fontStyle, typographyComfort.fontScale, typographyComfort.letterSpacing) {
        pulseTypography(
            preset = fontStyle,
            fontScale = typographyComfort.fontScale,
            letterSpacingPreset = typographyComfort.letterSpacing
        )
    }

    CompositionLocalProvider(
        LocalReducedMotion provides reducedMotion,
        LocalSkin provides skin,
        LocalAccent provides resolvedAccent,
        LocalPulseTokens provides tokens,
        LocalDarkTheme provides dark,
        LocalFontStyle provides fontStyle,
        LocalListDensity provides listDensity,
        LocalAlbumGridColumns provides albumGridColumns,
        LocalAnimationIntensity provides animationIntensity,
        LocalPowerSaveMode provides powerSaveMode,
        LocalGlassBorderStyle provides glassBorderStyle,
        LocalFilmGrainEnabled provides filmGrainEnabled,
        LocalHapticStrength provides hapticStrength,
        LocalSeekStepSeconds provides seekStepSeconds,
        LocalDoubleTapSeekEnabled provides doubleTapSeekEnabled,
        LocalCardStyle provides cardSurfaceStyle,
        LocalTrackRowConfig provides trackRowConfig,
        LocalNowPlayingStyle provides nowPlayingStyle,
        LocalMotionScale provides (if (reducedMotion) 0f else motionScale),
        LocalTransitionStyle provides transitionStyle,
        LocalHeroGreetingName provides heroGreetingName,
        LocalColorEngineConfig provides colorEngine,
        LocalChromeConfig provides chromeConfig,
        LocalScreenLayoutConfig provides screenLayoutConfig,
        LocalTypographyComfort provides typographyComfort
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            shapes = Shapes(
                extraSmall = RoundedCornerShape((radius / 4).dp),
                small      = RoundedCornerShape((radius * 5 / 8).dp),
                medium     = RoundedCornerShape(radius.dp),
                large      = RoundedCornerShape((radius * 3 / 2).coerceAtMost(32).dp),
                extraLarge = RoundedCornerShape((radius * 2).coerceAtMost(32).dp)
            )
        ) {
            CompositionLocalProvider(LocalContentColor provides scheme.onBackground) {
                content()
            }
        }
    }
}

// ─── AppBackground ────────────────────────────────────────────────────────────

/** Screen background: skin gradient (light or dark variant), wallpaper, or flat AMOLED black. */
@Composable
fun AppBackground(
    mode: ThemeMode,
    modifier: Modifier = Modifier,
    wallpaperPath: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val skin = LocalSkin.current
    val dark = LocalDarkTheme.current
    val accent = LocalAccent.current
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val frosted = LocalFrostedStyle.current
    val artPalette = LocalArtworkPalette.current
    val bgBrush = when {
        mode == ThemeMode.AMOLED -> Brush.verticalGradient(listOf(Color.Black, Color.Black))
        !dark -> Brush.verticalGradient(skin.lightColors)
        else -> Brush.verticalGradient(
            listOf(
                lerp(Pulse.Bg, skin.colors.firstOrNull() ?: Pulse.Bg, 0.44f),
                lerp(Pulse.Bg, skin.colors.lastOrNull() ?: Pulse.Bg, 0.14f),
                Pulse.Bg
            )
        )
    }

    Box(modifier.fillMaxSize().background(bgBrush)) {
        if (wallpaperPath == null && mode != ThemeMode.AMOLED) {
            val haloPrimary = if (artPalette.hasArtwork) lerp(accent, artPalette.primary, 0.65f) else accent
            val haloSecondary = if (artPalette.hasArtwork) lerp(secondary, artPalette.secondary, 0.65f) else secondary
            val haloTertiary = if (artPalette.hasArtwork) lerp(tertiary, artPalette.tertiary, 0.65f) else tertiary
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val w = size.width
                        val h = size.height
                        if (w <= 1f || h <= 1f) return@drawBehind
                        val maxDim = maxOf(w, h)
                        // Primary upper-left accent / album-art ambient glow
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    haloPrimary.copy(alpha = if (dark) 0.15f else 0.095f),
                                    haloPrimary.copy(alpha = if (dark) 0.045f else 0.03f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.22f, h * 0.14f),
                                radius = (maxDim * 0.68f).coerceAtLeast(1f)
                            )
                        )
                        // Secondary lower-right harmonic wash
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    haloSecondary.copy(alpha = if (dark) 0.11f else 0.065f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.88f, h * 0.72f),
                                radius = (maxDim * 0.58f).coerceAtLeast(1f)
                            )
                        )
                        // Soft top-right atmospheric rim
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    haloTertiary.copy(alpha = if (dark) 0.07f else 0.045f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.92f, h * 0.08f),
                                radius = (w * 0.75f).coerceAtLeast(1f)
                            )
                        )
                        // Subtle bottom vignette for list legibility
                        if (dark) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.62f to Color.Transparent,
                                    1f to Color.Black.copy(alpha = 0.24f)
                                )
                            )
                        }
                    }
            )
        }
        if (wallpaperPath == null && mode != ThemeMode.AMOLED && skin.id == "frosted_glass") {
            com.pulse.player.ui.components.DynamicBlurBackdrop(
                artworkUri = LocalArtworkUri.current,
                palette = artPalette,
                blurStrength = frosted.blurIntensity,
                dimStrength = if (dark) 0.56f else 0.45f,
                animate = false,
                lightAdaptive = true,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (wallpaperPath != null && mode != ThemeMode.AMOLED) {
            when {
                wallpaperPath == "preset:starry"   -> StarField(Modifier.fillMaxSize())
                wallpaperPath == "preset:waves"    -> WavesCanvas(Modifier.fillMaxSize())
                wallpaperPath == "preset:mountain" -> MountainSunset(Modifier.fillMaxSize())
                wallpaperPath == "preset:dynamic_blur" -> {
                    com.pulse.player.ui.components.DynamicBlurBackdrop(
                        artworkUri = LocalArtworkUri.current,
                        palette = artPalette,
                        blurStrength = frosted.blurIntensity,
                        dimStrength = if (dark) 0.52f else 0.42f,
                        animate = true,
                        lightAdaptive = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    val bmp by produceState<Bitmap?>(initialValue = null, key1 = wallpaperPath) {
                        value = withContext(Dispatchers.IO) {
                            decodeSampledWallpaper(wallpaperPath, maxDimPx = 1440)
                        }
                    }
                    bmp?.takeIf { !it.isRecycled }?.let { bitmap ->
                        val colorEngine = LocalColorEngineConfig.current
                        val blurDp = (colorEngine.wallpaperBlur.coerceIn(0f, 1f) * 24f).dp
                        val dimAlpha = colorEngine.wallpaperDim.coerceIn(0.10f, 0.85f)
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (blurDp > 0.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(blurDp) else Modifier),
                            contentScale = ContentScale.Crop
                        )
                        val scrimColor = if (dark) Color.Black.copy(alpha = dimAlpha) else Color.White.copy(alpha = (dimAlpha + 0.08f).coerceAtMost(0.88f))
                        Box(Modifier.fillMaxSize().background(scrimColor))
                    }
                }
            }
        }
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
            content()
        }
    }
}

private fun decodeSampledWallpaper(path: String, maxDimPx: Int): Bitmap? {
    val file = File(path)
    if (!file.exists() || !file.isFile) return null
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (width <= 0 || height <= 0) return@runCatching null
        var sampleSize = 1
        while ((width / sampleSize) > maxDimPx || (height / sampleSize) > maxDimPx) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize.coerceAtLeast(1)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        BitmapFactory.decodeFile(path, opts)
    }.getOrNull()
}

/**
 * Applies an optional per-screen accent override ("home", "library", "player", "settings")
 * inside MaterialTheme.colorScheme and LocalAccent without altering the rest of the app.
 */
@Composable
fun WithScreenAccent(
    screenKey: String,
    content: @Composable () -> Unit
) {
    val engine = LocalColorEngineConfig.current
    val dark = LocalDarkTheme.current
    val overrideArgb = engine.screenAccentOverrides[screenKey.lowercase()]
    if (overrideArgb == null || overrideArgb == 0) {
        content()
        return
    }
    val base = MaterialTheme.colorScheme
    val vibrant = ColorMath.applyVibrancy(overrideArgb, engine.colorVibrancy)
    val accent = remember(vibrant, dark) { normalizeAccentForMode(Color(vibrant), dark) }
    val onPrimary = if (accent.luminance() > 0.56f) Color(0xFF0A0D12) else Color.White
    val container = lerp(if (dark) base.surfaceVariant else Color.White, accent, if (dark) 0.28f else 0.16f)
    val patched = remember(base, accent, onPrimary, container) {
        base.copy(primary = accent, onPrimary = onPrimary, primaryContainer = container, surfaceTint = accent)
    }
    CompositionLocalProvider(LocalAccent provides accent) {
        MaterialTheme(colorScheme = patched, content = content)
    }
}
