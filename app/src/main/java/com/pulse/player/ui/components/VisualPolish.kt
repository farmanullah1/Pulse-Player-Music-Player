package com.pulse.player.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.pulse.player.data.settings.GlassBorderStyle
import com.pulse.player.ui.theme.LocalDarkTheme
import com.pulse.player.ui.theme.LocalFilmGrainEnabled
import com.pulse.player.ui.theme.LocalGlassBorderStyle
import com.pulse.player.ui.theme.LocalPowerSaveMode
import kotlin.random.Random

/** Cached tiny deterministic monochrome grain bitmap to avoid per-frame allocations. */
private object FilmGrainCache {
    private const val SIZE = 96
    @Volatile
    private var shader: BitmapShader? = null

    fun getShader(): BitmapShader {
        shader?.let { return it }
        synchronized(this) {
            shader?.let { return it }
            val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(SIZE * SIZE)
            val rng = Random(20261222)
            for (i in pixels.indices) {
                val bright = rng.nextBoolean()
                val alpha = rng.nextInt(10, 46)
                val rgb = if (bright) 0xFFFFFF else 0x000000
                pixels[i] = (alpha shl 24) or rgb
            }
            bmp.setPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
            val created = BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            shader = created
            return created
        }
    }
}

/** Top-lit bevel border brush respecting user's chosen GlassBorderStyle and active polarity. */
@Composable
fun glassBorderBrush(
    accent: Color = MaterialTheme.colorScheme.primary,
    accentWeight: Float = 0.28f
): Brush {
    val isDark = LocalDarkTheme.current
    val style = LocalGlassBorderStyle.current
    val outline = MaterialTheme.colorScheme.outlineVariant
    return remember(accent, outline, isDark, accentWeight, style) {
        when (style) {
            GlassBorderStyle.OFF -> SolidColor(Color.Transparent)
            GlassBorderStyle.MINIMAL -> SolidColor(
                if (isDark) outline.copy(alpha = 0.32f) else outline.copy(alpha = 0.45f)
            )
            GlassBorderStyle.LUMINOUS -> if (isDark) {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.34f),
                        accent.copy(alpha = (accentWeight * 1.45f).coerceIn(0f, 0.85f)),
                        outline.copy(alpha = 0.48f),
                        Color.White.copy(alpha = 0.14f)
                    )
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.96f),
                        accent.copy(alpha = (accentWeight * 1.05f).coerceIn(0f, 0.72f)),
                        outline.copy(alpha = 0.65f)
                    )
                )
            }
            GlassBorderStyle.SUBTLE -> if (isDark) {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.20f),
                        accent.copy(alpha = accentWeight.coerceIn(0f, 1f)),
                        outline.copy(alpha = 0.34f),
                        Color.White.copy(alpha = 0.05f)
                    )
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        accent.copy(alpha = (accentWeight * 0.72f).coerceIn(0f, 1f)),
                        outline.copy(alpha = 0.55f)
                    )
                )
            }
        }
    }
}

/** Subtle tiled film grain texture overlay; respects user toggle and Battery Saver mode. */
fun Modifier.subtleFilmGrain(
    alpha: Float = 0.14f,
    enabled: Boolean = true
): Modifier = composed {
    val powerSave = LocalPowerSaveMode.current
    val grainEnabled = LocalFilmGrainEnabled.current
    val isDark = LocalDarkTheme.current
    if (!enabled || !grainEnabled || powerSave || alpha <= 0.005f) {
        return@composed this
    }
    val paint = remember(alpha, isDark) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = FilmGrainCache.getShader()
            this.alpha = ((if (isDark) alpha else alpha * 0.55f).coerceIn(0f, 0.35f) * 255f).toInt()
        }
    }
    this.drawWithContent {
        drawContent()
        if (size.width > 1f && size.height > 1f) {
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint)
            }
        }
    }
}

/** Delicate top-edge specular sheen fading downward, scaled by active GlassBorderStyle. */
fun Modifier.glassTopSheen(
    strength: Float = 1f
): Modifier = composed {
    val isDark = LocalDarkTheme.current
    val style = LocalGlassBorderStyle.current
    val styleFactor = when (style) {
        GlassBorderStyle.OFF -> 0f
        GlassBorderStyle.MINIMAL -> 0.45f
        GlassBorderStyle.SUBTLE -> 1f
        GlassBorderStyle.LUMINOUS -> 1.5f
    }
    val topAlpha = (if (isDark) 0.085f else 0.26f) * strength.coerceIn(0f, 2f) * styleFactor
    if (topAlpha <= 0.002f) {
        return@composed this
    }
    this.drawWithCache {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) {
            return@drawWithCache onDrawWithContent { drawContent() }
        }
        val sheenBrush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = topAlpha),
                Color.White.copy(alpha = topAlpha * 0.25f),
                Color.Transparent
            ),
            startY = 0f,
            endY = h * 0.48f
        )
        val glintStartX = w * 0.08f
        val glintEndX = w * 0.92f
        val glintBrush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = (topAlpha * 2.1f).coerceAtMost(0.65f)),
                Color.Transparent
            ),
            startX = glintStartX,
            endX = glintEndX
        )
        onDrawWithContent {
            drawContent()
            drawRect(brush = sheenBrush)
            drawLine(
                brush = glintBrush,
                start = Offset(glintStartX, 0.5f),
                end = Offset(glintEndX, 0.5f),
                strokeWidth = 1f
            )
        }
    }
}
