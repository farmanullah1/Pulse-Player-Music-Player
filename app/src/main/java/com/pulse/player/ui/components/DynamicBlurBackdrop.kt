package com.pulse.player.ui.components

import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pulse.player.data.scan.ArtworkLoader
import com.pulse.player.ui.theme.ArtworkPalette
import com.pulse.player.ui.theme.LocalDarkTheme
import com.pulse.player.ui.theme.LocalPowerSaveMode
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.immersive.BlurCache
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dynamic frosted-glass blur backdrop synced with the active track's album art
 * and multi-stop [ArtworkPalette].
 *
 * Uses off-thread box blur ([BlurCache]) across all API levels (24–37+),
 * adds hardware RenderEffect diffusion on API 31+ when not in Battery Saver mode,
 * and animates soft drifting color halos strictly inside the draw phase so it
 * causes zero recompositions per frame.
 */
@Composable
fun DynamicBlurBackdrop(
    artworkUri: String?,
    palette: ArtworkPalette,
    modifier: Modifier = Modifier,
    blurStrength: Float = 0.72f,
    dimStrength: Float = 0.46f,
    animate: Boolean = true,
    lightAdaptive: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val ctx = LocalContext.current
    val isDark = LocalDarkTheme.current
    val useLightGlass = lightAdaptive && !isDark
    val reducedMotion = LocalReducedMotion.current
    val powerSave = LocalPowerSaveMode.current
    val shouldAnimate = animate && !reducedMotion && !powerSave

    val colorAnimSpec = remember(reducedMotion) { tween<Color>(if (reducedMotion) 0 else 650) }
    val primaryColor by animateColorAsState(palette.primary, colorAnimSpec, label = "blur_primary")
    val secondaryColor by animateColorAsState(palette.secondary, colorAnimSpec, label = "blur_secondary")
    val tertiaryColor by animateColorAsState(palette.tertiary, colorAnimSpec, label = "blur_tertiary")
    val baseColor by animateColorAsState(
        if (useLightGlass) lerp(Color(0xFFF3F6FC), palette.primary, 0.08f) else palette.deepBase,
        colorAnimSpec,
        label = "blur_base"
    )

    val blurredBitmap by produceState<ImageBitmap?>(null, artworkUri) {
        if (artworkUri.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = runCatching {
            val thumb = ArtworkLoader.load(ctx, artworkUri, 96) ?: return@runCatching null
            BlurCache.get("frost|$artworkUri", thumb).asImageBitmap()
        }.getOrNull()
    }

    val driftPhase: State<Float> = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "dynamic_blur_drift")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dynamic_blur_phase"
        )
    } else {
        remember { mutableFloatStateOf(0.8f) }
    }

    val safeBlur = (if (blurStrength.isFinite()) blurStrength else 0.72f).coerceIn(0f, 1f)
    val safeDim = (if (dimStrength.isFinite()) dimStrength else 0.46f).coerceIn(0.10f, 0.85f)
    val hwBlurDp = (safeBlur * 28f).dp
    val artworkLayerMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !powerSave && hwBlurDp > 1.dp) {
        Modifier
            .fillMaxSize()
            .blur(hwBlurDp)
    } else {
        Modifier.fillMaxSize()
    }

    val baseGradient = remember(baseColor, primaryColor, secondaryColor, useLightGlass) {
        if (useLightGlass) {
            Brush.verticalGradient(
                listOf(
                    lerp(baseColor, primaryColor, 0.16f),
                    lerp(baseColor, secondaryColor, 0.10f),
                    baseColor
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    lerp(baseColor, primaryColor, 0.24f),
                    lerp(baseColor, secondaryColor, 0.14f),
                    baseColor
                )
            )
        }
    }

    val scrimBrush = remember(safeDim, useLightGlass, baseColor) {
        if (useLightGlass) {
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = (0.48f + safeDim * 0.22f).coerceIn(0.4f, 0.82f)),
                0.55f to Color.White.copy(alpha = (0.56f + safeDim * 0.20f).coerceIn(0.48f, 0.86f)),
                1f to Color.White.copy(alpha = (0.68f + safeDim * 0.18f).coerceIn(0.58f, 0.90f))
            )
        } else {
            Brush.verticalGradient(
                0f to lerp(Color.Black, baseColor, 0.35f).copy(alpha = (safeDim * 0.48f).coerceIn(0.10f, 0.55f)),
                0.5f to lerp(Color.Black, baseColor, 0.25f).copy(alpha = (safeDim * 0.68f).coerceIn(0.16f, 0.68f)),
                1f to Color.Black.copy(alpha = (safeDim * 0.95f + 0.18f).coerceIn(0.32f, 0.88f))
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseGradient)
    ) {
        // Blurred album art base layer with smooth crossfade between tracks
        Crossfade(
            targetState = blurredBitmap,
            animationSpec = tween(if (reducedMotion || powerSave) 0 else 550),
            label = "dynamic_blur_art"
        ) { img ->
            if (img != null) {
                Image(
                    bitmap = img,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = if (useLightGlass) 0.42f else (0.52f + (1f - safeDim) * 0.30f).coerceIn(0.40f, 0.82f),
                    modifier = artworkLayerMod
                )
            }
        }

        // Drifting multi-stop album-art glow orbs (animated strictly in draw phase)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    if (w <= 1f || h <= 1f) return@drawBehind
                    val t = driftPhase.value
                    val maxDim = maxOf(w, h)
                    val orbAlphaScale = if (useLightGlass) 0.24f else (0.30f + safeBlur * 0.20f)

                    val p1 = Offset(
                        x = w * (0.24f + sin(t) * 0.12f),
                        y = h * (0.22f + cos(t * 0.8f) * 0.10f)
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = orbAlphaScale),
                                primaryColor.copy(alpha = orbAlphaScale * 0.32f),
                                Color.Transparent
                            ),
                            center = p1,
                            radius = (maxDim * 0.62f).coerceAtLeast(1f)
                        )
                    )

                    val p2 = Offset(
                        x = w * (0.80f + cos(t * 1.1f) * 0.12f),
                        y = h * (0.48f + sin(t * 0.9f) * 0.12f)
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                secondaryColor.copy(alpha = orbAlphaScale * 0.88f),
                                secondaryColor.copy(alpha = orbAlphaScale * 0.22f),
                                Color.Transparent
                            ),
                            center = p2,
                            radius = (maxDim * 0.58f).coerceAtLeast(1f)
                        )
                    )

                    val p3 = Offset(
                        x = w * (0.42f + sin(t * 0.7f + 1.4f) * 0.14f),
                        y = h * (0.82f + cos(t) * 0.08f)
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tertiaryColor.copy(alpha = orbAlphaScale * 0.75f),
                                Color.Transparent
                            ),
                            center = p3,
                            radius = (maxDim * 0.52f).coerceAtLeast(1f)
                        )
                    )
                }
        )

        // Contrast veil + delicate frosted micro-grain
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimBrush)
                .subtleFilmGrain(alpha = if (useLightGlass) 0.06f else 0.10f)
        )

        content()
    }
}
