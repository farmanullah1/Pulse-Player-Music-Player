package com.pulse.player.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import com.pulse.player.ui.theme.LocalAnimationIntensity
import com.pulse.player.ui.theme.LocalPowerSaveMode
import com.pulse.player.ui.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.sin

/** A theme-harmonized layered atmospheric backdrop with zero per-frame recompositions or path allocations. */
@Composable
fun AtmosphericBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val powerSave = LocalPowerSaveMode.current
    val intensity = LocalAnimationIntensity.current
    val motionEnabled = !reducedMotion && !powerSave && intensity > 0
    val driftState = rememberMistDriftState(
        enabled = motionEnabled,
        durationMs = if (intensity >= 3) 13_000 else 18_000
    )

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val skyTop = remember(primary) { lerp(Color(0xFF0A131C), primary, 0.20f) }
    val skyMid = remember(secondary) { lerp(Color(0xFF060B10), secondary, 0.11f) }
    val skyBottom = Color(0xFF020406)
    val moonCore = remember(primary, tertiary) { lerp(Color(0xFFE9F2EE), tertiary, 0.28f) }
    val fogLight = remember(primary, tertiary) { lerp(Color(0xFFBBD2C9), primary, 0.24f) }
    val fogDeep = remember(secondary) { lerp(Color(0xFF7B9AA1), secondary, 0.26f) }
    val ridgeFar = remember(skyMid, primary) { lerp(skyMid, primary, 0.09f) }
    val ridgeNear = remember(skyBottom, secondary) { lerp(skyBottom, secondary, 0.07f) }

    val farRidgePath = remember { Path() }
    val nearRidgePath = remember { Path() }
    val treePaths = remember { Array(9) { Path() } }

    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) {
                return@drawWithCache onDrawBehind {}
            }

            val skyBrush = Brush.verticalGradient(listOf(skyTop, skyMid, skyBottom))
            val scrimBrush = Brush.verticalGradient(
                0f to Color.Transparent,
                0.48f to Color.Black.copy(alpha = 0.18f),
                1f to Color.Black.copy(alpha = 0.84f)
            )
            val horizonGlow = Brush.radialGradient(
                colors = listOf(fogLight.copy(alpha = 0.12f), fogDeep.copy(alpha = 0.04f), Color.Transparent),
                center = Offset(w * 0.42f, h * 0.62f),
                radius = (maxOf(w, h) * 0.56f).coerceAtLeast(1f)
            )
            val nearRidgeFill = ridgeNear.copy(alpha = 0.86f)
            val farRidgeFill = ridgeFar.copy(alpha = 0.72f)
            val treeColor = skyBottom.copy(alpha = 0.88f)
            val outerMoonRadius = (maxOf(w, h) * 0.38f).coerceAtLeast(1f)
            val innerMoonRadius = (minOf(w, h) * 0.12f).coerceAtLeast(1f)
            val moonOuterColors = listOf(
                moonCore.copy(alpha = 0.22f),
                moonCore.copy(alpha = 0.07f),
                Color.Transparent
            )
            val moonInnerColors = listOf(
                moonCore.copy(alpha = 0.30f),
                moonCore.copy(alpha = 0.08f),
                Color.Transparent
            )
            val fogBandSize = Size((w * 1.04f).coerceAtLeast(1f), h * 0.22f)
            val fogLightUnit = Brush.radialGradient(
                colors = listOf(fogLight.copy(alpha = 0.11f), Color.Transparent),
                center = Offset(fogBandSize.width / 2f, fogBandSize.height / 2f),
                radius = fogBandSize.width * 0.5f
            )
            val fogDeepUnit = Brush.radialGradient(
                colors = listOf(fogDeep.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(fogBandSize.width / 2f, fogBandSize.height / 2f),
                radius = fogBandSize.width * 0.5f
            )

            // Prebuild static near ridge and evergreen silhouettes once per size change
            nearRidgePath.rewind()
            nearRidgePath.moveTo(0f, h)
            nearRidgePath.lineTo(0f, h * 0.73f)
            nearRidgePath.cubicTo(
                w * 0.30f, h * 0.67f,
                w * 0.58f, h * 0.77f,
                w, h * 0.70f
            )
            nearRidgePath.lineTo(w, h)
            nearRidgePath.close()

            for (i in 0..8) {
                val baseX = w * (i / 8f)
                val treeHeight = h * (0.24f + (i % 3) * 0.055f)
                buildTreePath(treePaths[i], baseX, h * 0.84f, treeHeight, w * 0.105f)
            }

            onDrawBehind {
                // Read drift ONLY in draw phase so parent never recomposes per frame
                val drift = driftState.value
                drawRect(brush = skyBrush)
                drawRect(brush = horizonGlow)

                // Soft drifting aurora/mist bands (translated, zero brush allocation)
                val lightX = w * (0.24f + drift * 0.14f) - fogBandSize.width * 0.5f
                translate(left = lightX, top = h * 0.10f) {
                    drawOval(brush = fogLightUnit, size = fogBandSize)
                }
                val deepX = w * (0.76f - drift * 0.12f) - fogBandSize.width * 0.5f
                translate(left = deepX, top = h * 0.21f) {
                    drawOval(brush = fogDeepUnit, size = fogBandSize)
                }

                // Layered moonlight halo with subtle glowing core
                val moonCenter = Offset(w * (0.72f + (drift - 0.5f) * 0.05f), h * 0.17f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = moonOuterColors,
                        center = moonCenter,
                        radius = outerMoonRadius
                    ),
                    radius = outerMoonRadius,
                    center = moonCenter
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = moonInnerColors,
                        center = moonCenter,
                        radius = innerMoonRadius
                    ),
                    radius = innerMoonRadius,
                    center = moonCenter
                )

                // Atmospheric dust motes & stars with soft outer halo on brighter stars
                if (motionEnabled || drift == 0.5f) {
                    val moteCount = 20
                    for (i in 0 until moteCount) {
                        val fx = ((i * 73 + 19) % 100) / 100f
                        val fy = ((i * 41 + 11) % 52) / 100f
                        val twinkle = if (motionEnabled) {
                            0.35f + 0.65f * ((sin((drift * 2f * PI + i * 1.17).toDouble()).toFloat() + 1f) * 0.5f)
                        } else {
                            0.68f
                        }
                        val radius = 1.1f + (i % 3) * 0.72f
                        val center = Offset(w * fx, h * fy)
                        if (i % 4 == 0) {
                            drawCircle(
                                color = moonCore.copy(alpha = 0.09f * twinkle),
                                radius = radius * 3.2f,
                                center = center
                            )
                        }
                        drawCircle(
                            color = moonCore.copy(alpha = 0.26f * twinkle),
                            radius = radius,
                            center = center
                        )
                    }
                }

                // Distant ridge with gentle parallax crest (reuses pre-allocated path)
                farRidgePath.rewind()
                farRidgePath.moveTo(0f, h)
                farRidgePath.lineTo(0f, h * 0.66f)
                farRidgePath.cubicTo(
                    w * 0.22f, h * (0.56f + (drift - 0.5f) * 0.012f),
                    w * 0.44f, h * 0.68f,
                    w * 0.66f, h * 0.59f
                )
                farRidgePath.cubicTo(
                    w * 0.82f, h * 0.53f,
                    w * 0.92f, h * 0.62f,
                    w, h * 0.58f
                )
                farRidgePath.lineTo(w, h)
                farRidgePath.close()
                drawPath(farRidgePath, farRidgeFill)

                // Mid mist band drifting gently between far ridge and foreground trees
                val midX = w * (0.58f - drift * 0.12f) - fogBandSize.width * 0.5f
                translate(left = midX, top = h * 0.46f) {
                    drawOval(brush = fogLightUnit, size = fogBandSize, alpha = 0.82f)
                }

                drawPath(nearRidgePath, nearRidgeFill)

                // Cached evergreen silhouettes translated with smooth parallax
                val treeParallax = (drift - 0.5f) * 20f
                translate(left = treeParallax, top = 0f) {
                    for (i in 0..8) {
                        drawPath(treePaths[i], treeColor)
                    }
                }

                drawRect(brush = scrimBrush)
            }
        }
    ) {
        content()
    }
}

@Composable
private fun rememberMistDriftState(enabled: Boolean, durationMs: Int): State<Float> {
    val drift = remember { Animatable(0.5f) }
    LaunchedEffect(enabled, durationMs) {
        if (enabled) {
            val spec = tween<Float>(durationMs, easing = LinearEasing)
            while (true) {
                drift.animateTo(1f, spec)
                drift.animateTo(0f, spec)
            }
        } else {
            drift.snapTo(0.5f)
        }
    }
    return drift.asState()
}

private fun buildTreePath(path: Path, x: Float, baseY: Float, height: Float, width: Float) {
    path.rewind()
    path.moveTo(x, baseY - height)
    path.lineTo(x - width * 0.42f, baseY - height * 0.56f)
    path.lineTo(x - width * 0.18f, baseY - height * 0.56f)
    path.lineTo(x - width * 0.52f, baseY - height * 0.25f)
    path.lineTo(x - width * 0.20f, baseY - height * 0.25f)
    path.lineTo(x - width * 0.62f, baseY)
    path.lineTo(x + width * 0.62f, baseY)
    path.lineTo(x + width * 0.20f, baseY - height * 0.25f)
    path.lineTo(x + width * 0.52f, baseY - height * 0.25f)
    path.lineTo(x + width * 0.18f, baseY - height * 0.56f)
    path.lineTo(x + width * 0.42f, baseY - height * 0.56f)
    path.close()
}

