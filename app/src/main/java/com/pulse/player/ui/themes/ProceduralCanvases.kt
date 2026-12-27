package com.pulse.player.ui.themes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.pulse.player.data.settings.VisualMotionPolicy
import com.pulse.player.playback.PlaybackUiState
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.theme.LocalAnimationIntensity
import com.pulse.player.ui.theme.LocalPowerSaveMode
import com.pulse.player.ui.theme.LocalReducedMotion
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
private fun rememberLoopFloat(
    enabled: Boolean,
    label: String,
    initialValue: Float,
    targetValue: Float,
    durationMs: Int,
    repeatMode: RepeatMode,
    staticValue: Float
): Float {
    val value = remember(label) { Animatable(staticValue) }
    LaunchedEffect(enabled, initialValue, targetValue, durationMs, repeatMode, staticValue) {
        if (enabled && durationMs >= 16) {
            value.snapTo(initialValue)
            val spec = tween<Float>(durationMs.coerceAtLeast(32), easing = LinearEasing)
            while (true) {
                value.animateTo(targetValue, spec)
                if (repeatMode == RepeatMode.Reverse) {
                    value.animateTo(initialValue, spec)
                } else {
                    value.snapTo(initialValue)
                }
            }
        } else {
            value.snapTo(staticValue)
        }
    }
    return value.value
}

@Composable
fun StarField(modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val powerSave = LocalPowerSaveMode.current
    val intensity = LocalAnimationIntensity.current
    val durationScale = VisualMotionPolicy.durationScaleForIntensity(intensity, reduced, powerSave)
    val stars = remember {
        List(90) { Triple(Random.nextFloat(), Random.nextFloat(), Random.nextFloat() * 1.6f + 0.4f) }
    }
    val twinkle = rememberLoopFloat(
        enabled = durationScale > 0.01f,
        label = "tw",
        initialValue = if (intensity == 1) 0.58f else 0.4f,
        targetValue = 1f,
        durationMs = (2400f * durationScale).roundToInt().coerceAtLeast(32),
        repeatMode = RepeatMode.Reverse,
        staticValue = 0.8f
    )
    Canvas(modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        stars.forEachIndexed { i, (x, y, r) ->
            drawCircle(
                color = Color.White.copy(alpha = if (durationScale <= 0f) 0.8f else if (i % 3 == 0) twinkle else 0.8f),
                radius = r.dp.toPx(),
                center = Offset(x * size.width, y * size.height)
            )
        }
    }
}

@Composable
fun WavesCanvas(modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val powerSave = LocalPowerSaveMode.current
    val intensity = LocalAnimationIntensity.current
    val durationScale = VisualMotionPolicy.durationScaleForIntensity(intensity, reduced, powerSave)
    val ampScale = VisualMotionPolicy.amplitudeScaleForIntensity(intensity, reduced, powerSave).coerceAtLeast(0.4f)
    val phase = rememberLoopFloat(
        enabled = durationScale > 0.01f,
        label = "w",
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        durationMs = (6000f * durationScale).roundToInt().coerceAtLeast(32),
        repeatMode = RepeatMode.Restart,
        staticValue = 0f
    )
    Canvas(modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        listOf(0.55f to 0.35f, 0.65f to 0.25f, 0.75f to 0.18f).forEachIndexed { i, (yy, a) ->
            val path = Path().apply {
                moveTo(0f, size.height)
                var x = 0f
                while (x <= size.width) {
                    lineTo(
                        x,
                        size.height * yy + (18.dp.toPx() * ampScale) * sin(x / size.width * 6f + (if (durationScale <= 0f) 0f else phase) + i)
                    )
                    x += 8f
                }
                lineTo(size.width, size.height)
                close()
            }
            drawPath(path, Color(0xFF00C3FF).copy(alpha = a))
        }
    }
}

@Composable
fun MountainSunset(modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val powerSave = LocalPowerSaveMode.current
    val intensity = LocalAnimationIntensity.current
    val durationScale = VisualMotionPolicy.durationScaleForIntensity(intensity, reduced, powerSave)
    val sunPulse = rememberLoopFloat(
        enabled = durationScale > 0.01f,
        label = "sunset",
        initialValue = 0f,
        targetValue = 1f,
        durationMs = (5200f * durationScale).roundToInt().coerceAtLeast(32),
        repeatMode = RepeatMode.Reverse,
        staticValue = 0.5f
    )
    val glowRadiusFactor = if (durationScale <= 0f) 0.19f else 0.18f + sunPulse * 0.05f * VisualMotionPolicy.amplitudeScaleForIntensity(intensity, reduced, powerSave)
    Canvas(modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        drawRect(Brush.verticalGradient(listOf(Color(0xFFFF8C5A), Color(0xFFC2377A), Color(0xFF1B1030))))
        val sunCenter = Offset(size.width * 0.7f, size.height * 0.45f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFE59E).copy(alpha = 0.36f), Color.Transparent),
                center = sunCenter,
                radius = (size.width * glowRadiusFactor).coerceAtLeast(2f)
            ),
            radius = (size.width * glowRadiusFactor).coerceAtLeast(2f),
            center = sunCenter
        )
        drawCircle(Color(0xFFFFD27A), (size.width * 0.12f).coerceAtLeast(1f), sunCenter)
        listOf(0.62f to Color(0xFF4B2A6B), 0.75f to Color(0xFF2B1B4A), 0.88f to Color(0xFF140C28)).forEach { (base, c) ->
            val p = Path().apply {
                moveTo(0f, size.height)
                lineTo(0f, size.height * base)
                var x = 0f
                var up = true
                val step = (size.width / 5f).coerceAtLeast(10f)
                while (x < size.width) {
                    x += step
                    lineTo(x, size.height * (base + if (up) -0.08f else 0.02f))
                    up = !up
                }
                lineTo(size.width, size.height)
                close()
            }
            drawPath(p, c)
        }
    }
}

@Composable
fun VinylDisc(s: PlaybackUiState, modifier: Modifier = Modifier) {
    val rot = remember { Animatable(0f) }
    val reduced = LocalReducedMotion.current
    val powerSave = LocalPowerSaveMode.current
    val intensity = LocalAnimationIntensity.current
    val durationScale = VisualMotionPolicy.durationScaleForIntensity(intensity, reduced, powerSave)
    val accent = MaterialTheme.colorScheme.primary
    LaunchedEffect(s.isPlaying, durationScale) {
        if (s.isPlaying && durationScale > 0.01f) {
            val spinMs = (6000f * durationScale).roundToInt().coerceAtLeast(32)
            while (true) rot.animateTo(rot.value + 360f, tween(spinMs, easing = LinearEasing))
        }
    }
    val arm by animateFloatAsState(
        targetValue = if (s.isPlaying) 0f else -24f,
        animationSpec = if (reduced || powerSave) tween(0) else spring(dampingRatio = 0.72f),
        label = "arm"
    )
    Box(modifier.size(300.dp), Alignment.Center) {
        // Grounded soft drop shadow beneath platter
        Canvas(Modifier.size(292.dp)) {
            if (size.minDimension <= 1f) return@Canvas
            val shadowCenter = Offset(size.width / 2f, size.height / 2f + 10.dp.toPx())
            val shadowR = (size.minDimension / 2f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.62f),
                        Color.Black.copy(alpha = 0.24f),
                        Color.Transparent
                    ),
                    center = shadowCenter,
                    radius = shadowR
                ),
                radius = shadowR,
                center = shadowCenter
            )
        }

        // Spinning vinyl record body and micro-grooves
        Canvas(Modifier.size(280.dp).graphicsLayer { rotationZ = rot.value }) {
            if (size.minDimension <= 1f) return@Canvas
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f
            // Outer obsidian vinyl body with slight edge bevel
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1A1A22),
                        Color(0xFF0C0C11),
                        Color(0xFF07070A),
                        Color(0xFF15151C)
                    ),
                    center = center,
                    radius = outerR
                ),
                radius = outerR,
                center = center
            )
            // Outer rim highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = outerR - 0.75.dp.toPx(),
                center = center,
                style = Stroke(1.2.dp.toPx())
            )
            // Dense concentric micro-grooves
            for (i in 1..18) {
                val frac = 0.42f + i * 0.030f
                val alpha = if (i % 3 == 0) 0.085f else 0.038f
                drawCircle(
                    color = Color.White.copy(alpha = alpha),
                    radius = outerR * frac,
                    center = center,
                    style = Stroke(0.7.dp.toPx())
                )
            }
            // Inner dead-wax glossy collar
            drawCircle(
                color = Color.White.copy(alpha = 0.12f),
                radius = outerR * 0.41f,
                center = center,
                style = Stroke(1.5.dp.toPx())
            )
            // Subtle accent ring around center artwork label
            drawCircle(
                color = accent.copy(alpha = 0.45f),
                radius = outerR * 0.395f,
                center = center,
                style = Stroke(1.dp.toPx())
            )
        }

        // Fixed anisotropic light sheen (classic figure-8 vinyl reflection)
        Canvas(Modifier.size(280.dp)) {
            if (size.minDimension <= 1f) return@Canvas
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f
            drawCircle(
                brush = Brush.sweepGradient(
                    0.00f to Color.Transparent,
                    0.10f to Color.White.copy(alpha = 0.14f),
                    0.17f to Color.White.copy(alpha = 0.04f),
                    0.26f to Color.Transparent,
                    0.50f to Color.Transparent,
                    0.60f to Color.White.copy(alpha = 0.12f),
                    0.67f to Color.White.copy(alpha = 0.03f),
                    0.76f to Color.Transparent,
                    1.00f to Color.Transparent,
                    center = center
                ),
                radius = outerR * 0.98f,
                center = center
            )
            // Subtle dark vignette at inner label edge
            drawCircle(
                brush = Brush.radialGradient(
                    0.00f to Color.Transparent,
                    0.38f to Color.Black.copy(alpha = 0.35f),
                    0.46f to Color.Transparent,
                    1.00f to Color.Transparent,
                    center = center,
                    radius = outerR
                ),
                radius = outerR,
                center = center
            )
        }

        // Spinning center artwork label + spindle hole
        Box(contentAlignment = Alignment.Center) {
            Artwork(
                uri = s.artworkUri,
                size = 110.dp,
                modifier = Modifier.graphicsLayer { rotationZ = rot.value },
                radius = 55.dp,
                px = 256,
                shadowElevation = 6.dp
            )
            Canvas(Modifier.size(16.dp)) {
                drawCircle(Color(0xFF1A1A22), radius = size.minDimension / 2f)
                drawCircle(Color.White.copy(alpha = 0.45f), radius = size.minDimension / 2f, style = Stroke(1.2.dp.toPx()))
                drawCircle(Color.Black, radius = size.minDimension * 0.28f)
            }
        }

        // Sculpted tonearm with soft shadow, counterweight, brushed shaft, and cartridge headshell
        Canvas(
            Modifier.matchParentSize().graphicsLayer {
                rotationZ = arm
                transformOrigin = TransformOrigin(0.90f, 0.11f)
            }
        ) {
            if (size.width <= 1f || size.height <= 1f) return@Canvas
            val pivot = Offset(size.width * 0.90f, size.height * 0.11f)
            val tail = Offset(size.width * 0.95f, size.height * 0.03f)
            val elbow = Offset(size.width * 0.72f, size.height * 0.36f)
            val tip = Offset(size.width * 0.59f, size.height * 0.49f)
            val shadowOff = Offset(3.dp.toPx(), 5.dp.toPx())

            // Drop shadow beneath shaft & headshell
            drawLine(
                color = Color.Black.copy(alpha = 0.42f),
                start = pivot + shadowOff,
                end = elbow + shadowOff,
                strokeWidth = 6.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.Black.copy(alpha = 0.42f),
                start = elbow + shadowOff,
                end = tip + shadowOff,
                strokeWidth = 10.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Counterweight cylinder behind pivot
            drawLine(
                color = Color(0xFF3E424E),
                start = tail,
                end = pivot,
                strokeWidth = 14.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF777C8A),
                start = tail,
                end = Offset(tail.x + (pivot.x - tail.x) * 0.6f, tail.y + (pivot.y - tail.y) * 0.6f),
                strokeWidth = 12.dp.toPx(),
                cap = StrokeCap.Butt
            )

            // Brushed aluminum arm shaft with top specular highlight
            drawLine(
                color = Color(0xFFD5D8E0),
                start = pivot,
                end = elbow,
                strokeWidth = 5.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = 0.70f),
                start = Offset(pivot.x - 1.dp.toPx(), pivot.y - 1.dp.toPx()),
                end = Offset(elbow.x - 1.dp.toPx(), elbow.y - 1.dp.toPx()),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Headshell cartridge housing
            drawLine(
                color = Color(0xFF23252E),
                start = elbow,
                end = tip,
                strokeWidth = 10.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = if (s.isPlaying) accent else Color(0xFF9EA3B0),
                start = Offset(elbow.x * 0.35f + tip.x * 0.65f, elbow.y * 0.35f + tip.y * 0.65f),
                end = tip,
                strokeWidth = 3.2.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Gimbal pivot base cap
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF4A4E5C), Color(0xFF1A1C24)),
                    center = pivot,
                    radius = 15.dp.toPx()
                ),
                radius = 15.dp.toPx(),
                center = pivot
            )
            drawCircle(
                color = Color(0xFFD5D8E0).copy(alpha = 0.65f),
                radius = 15.dp.toPx(),
                center = pivot,
                style = Stroke(1.5.dp.toPx())
            )
            drawCircle(
                color = Color(0xFFE6E9F0),
                radius = 5.5.dp.toPx(),
                center = pivot
            )
        }
    }
}

@Composable
fun AcousticDisc(s: PlaybackUiState, modifier: Modifier = Modifier) {
    val rot = remember { Animatable(0f) }
    val reduced = LocalReducedMotion.current
    val powerSave = LocalPowerSaveMode.current
    val intensity = LocalAnimationIntensity.current
    val durationScale = VisualMotionPolicy.durationScaleForIntensity(intensity, reduced, powerSave)
    LaunchedEffect(s.isPlaying, durationScale) {
        if (s.isPlaying && durationScale > 0.01f) {
            val spinMs = (12000f * durationScale).roundToInt().coerceAtLeast(32)
            while (true) rot.animateTo(rot.value + 360f, tween(spinMs, easing = LinearEasing))
        }
    }
    Box(modifier.size(300.dp), Alignment.Center) {
        // Soft grounded shadow
        Canvas(Modifier.size(292.dp)) {
            if (size.minDimension <= 1f) return@Canvas
            val shadowCenter = Offset(size.width / 2f, size.height / 2f + 10.dp.toPx())
            val shadowR = (size.minDimension / 2f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.56f),
                        Color.Black.copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    center = shadowCenter,
                    radius = shadowR
                ),
                radius = shadowR,
                center = shadowCenter
            )
        }
        Canvas(Modifier.size(280.dp).graphicsLayer { rotationZ = rot.value }) {
            if (size.minDimension <= 1f) return@Canvas
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF7B492D), Color(0xFF422214), Color(0xFF1A0D07)),
                    center = center,
                    radius = outerR
                ),
                radius = outerR,
                center = center
            )
            // Outer warm rim bevel
            drawCircle(
                color = Color(0xFFE5B585).copy(alpha = 0.25f),
                radius = outerR - 1.dp.toPx(),
                center = center,
                style = Stroke(1.5.dp.toPx())
            )
            // Fine concentric wood/rosette inlay rings
            for (i in 1..12) {
                val frac = 0.43f + i * 0.044f
                val isAccentRing = i == 2 || i == 6 || i == 10
                drawCircle(
                    color = if (isAccentRing) Color(0xFFD9A26E).copy(alpha = 0.20f) else Color(0xFFB57E52).copy(alpha = 0.08f),
                    radius = outerR * frac,
                    center = center,
                    style = Stroke(if (isAccentRing) 1.6.dp.toPx() else 0.9.dp.toPx())
                )
            }
            // Brass inner collar around label artwork
            drawCircle(
                color = Color(0xFFE5B585).copy(alpha = 0.42f),
                radius = outerR * 0.43f,
                center = center,
                style = Stroke(1.6.dp.toPx())
            )
        }
        // Subtle warm fixed gloss reflection
        Canvas(Modifier.size(280.dp)) {
            if (size.minDimension <= 1f) return@Canvas
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f
            drawCircle(
                brush = Brush.sweepGradient(
                    0.00f to Color.Transparent,
                    0.12f to Color(0xFFFFE4C4).copy(alpha = 0.14f),
                    0.22f to Color.Transparent,
                    0.62f to Color(0xFFFFE4C4).copy(alpha = 0.10f),
                    0.72f to Color.Transparent,
                    1.00f to Color.Transparent,
                    center = center
                ),
                radius = outerR * 0.98f,
                center = center
            )
        }
        Artwork(
            uri = s.artworkUri,
            size = 120.dp,
            modifier = Modifier.graphicsLayer { rotationZ = rot.value },
            radius = 60.dp,
            px = 256,
            shadowElevation = 6.dp
        )
    }
}
