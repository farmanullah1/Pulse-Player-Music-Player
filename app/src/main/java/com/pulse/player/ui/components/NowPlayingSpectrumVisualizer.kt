package com.pulse.player.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.VisualMotionPolicy
import com.pulse.player.data.settings.VisualizerStyle
import com.pulse.player.playback.SpectrumBus
import com.pulse.player.playback.SpectrumEnergyMath
import com.pulse.player.ui.theme.LocalAnimationIntensity
import com.pulse.player.ui.theme.LocalPowerSaveMode
import com.pulse.player.ui.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NowPlayingSpectrumVisualizer(
    isPlaying: Boolean,
    enabled: Boolean,
    onToggleEnabled: () -> Unit,
    modifier: Modifier = Modifier,
    style: VisualizerStyle = VisualizerStyle.BARS,
    onCycleStyle: (() -> Unit)? = null
) {
    val reducedMotion = LocalReducedMotion.current
    val powerSaveMode = LocalPowerSaveMode.current
    val animationIntensity = LocalAnimationIntensity.current
    val motionAllowed = VisualMotionPolicy.isVisualizerMotionAllowed(
        enabled = enabled,
        reducedMotion = reducedMotion,
        powerSaveMode = powerSaveMode,
        animationIntensity = animationIntensity
    )
    val activeSampling = isPlaying && motionAllowed

    DisposableEffect(activeSampling) {
        if (activeSampling) {
            SpectrumBus.registerObserver()
        }
        onDispose {
            if (activeSampling) {
                SpectrumBus.unregisterObserver()
            }
        }
    }

    val liveBands by SpectrumBus.bands.collectAsStateWithLifecycle()
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f)
    val amplitudeScale = VisualMotionPolicy.amplitudeScaleForIntensity(
        animationIntensity = animationIntensity,
        reducedMotion = reducedMotion,
        powerSaveMode = powerSaveMode
    )

    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.62f))
            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), shape)
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleEnabled()
            }
            .semantics {
                contentDescription = when {
                    !enabled -> "Live audio spectrum visualizer paused. Tap to show."
                    powerSaveMode -> "Visualizer static in battery saver mode. Tap to collapse."
                    reducedMotion || animationIntensity <= 0 -> "Visualizer static in reduced motion mode. Tap to collapse."
                    else -> "Live audio spectrum visualizer (${style.label}) active. Tap to collapse."
                }
            }
            .testTag("now_playing_spectrum_visualizer")
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        if (!enabled) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Tap to show live spectrum",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val canvasHeight = if (style == VisualizerStyle.CIRCLE) 42.dp else 30.dp
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(canvasHeight)
                ) {
                    if (size.width <= 1f || size.height <= 1f) return@Canvas
                    val count = SpectrumEnergyMath.BAND_COUNT
                    fun bandValue(i: Int): Float {
                        val safeAmp = if (amplitudeScale.isFinite()) amplitudeScale else 0f
                        val base = when {
                            !motionAllowed -> if (isPlaying) 0.24f + (i % 4) * 0.08f else 0.12f
                            !isPlaying -> 0.10f
                            i < liveBands.size -> {
                                val band = liveBands[i].let { if (it.isFinite()) it else 0f }
                                (band * safeAmp).coerceAtLeast(0.10f)
                            }
                            else -> 0.10f
                        }
                        return if (base.isFinite()) base.coerceIn(0.08f, 1f) else 0.10f
                    }

                    val gradientBrush = Brush.horizontalGradient(
                        colors = listOf(primaryColor, secondaryColor, tertiaryColor)
                    )

                    when (style) {
                        VisualizerStyle.BARS -> {
                            val slotWidth = size.width / count
                            val barWidth = (slotWidth * 0.56f).coerceAtLeast(2f)
                            val barBrush = Brush.verticalGradient(colors = listOf(tertiaryColor, primaryColor))
                            for (i in 0 until count) {
                                val raw = bandValue(i)
                                val barHeight = (size.height * raw).coerceIn(4f, size.height)
                                val left = i * slotWidth + (slotWidth - barWidth) / 2f
                                val top = size.height - barHeight
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(left, 0f),
                                    size = Size(barWidth, size.height),
                                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                                )
                                drawRoundRect(
                                    brush = barBrush,
                                    topLeft = Offset(left, top),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                                )
                            }
                        }

                        VisualizerStyle.WAVE -> {
                            val midY = size.height / 2f
                            val stepX = size.width / (count - 1).coerceAtLeast(1)
                            val upperPath = Path()
                            val lowerPath = Path()
                            for (i in 0 until count) {
                                val x = i * stepX
                                val amp = (size.height * 0.46f) * bandValue(i)
                                if (i == 0) {
                                    upperPath.moveTo(x, midY - amp)
                                    lowerPath.moveTo(x, midY + amp)
                                } else {
                                    val prevX = (i - 1) * stepX
                                    val prevAmp = (size.height * 0.46f) * bandValue(i - 1)
                                    val ctrlX = (prevX + x) / 2f
                                    upperPath.cubicTo(ctrlX, midY - prevAmp, ctrlX, midY - amp, x, midY - amp)
                                    lowerPath.cubicTo(ctrlX, midY + prevAmp, ctrlX, midY + amp, x, midY + amp)
                                }
                            }
                            drawLine(
                                color = trackColor,
                                start = Offset(0f, midY),
                                end = Offset(size.width, midY),
                                strokeWidth = 2f
                            )
                            drawPath(
                                path = upperPath,
                                brush = gradientBrush,
                                style = Stroke(width = 3f, cap = StrokeCap.Round)
                            )
                            drawPath(
                                path = lowerPath,
                                brush = gradientBrush,
                                style = Stroke(width = 2.2f, cap = StrokeCap.Round),
                                alpha = 0.65f
                            )
                        }

                        VisualizerStyle.CIRCLE -> {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val maxRadius = (minOf(size.width, size.height) / 2f).coerceAtLeast(12f)
                            val innerRadius = maxRadius * 0.42f
                            val avgEnergy = (0 until count).map { bandValue(it) }.average().toFloat()
                            drawCircle(
                                color = trackColor,
                                radius = innerRadius,
                                center = Offset(cx, cy),
                                style = Stroke(width = 2.5f)
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        primaryColor.copy(alpha = 0.25f + avgEnergy * 0.35f),
                                        primaryColor.copy(alpha = 0f)
                                    ),
                                    center = Offset(cx, cy),
                                    radius = maxRadius
                                ),
                                radius = maxRadius,
                                center = Offset(cx, cy)
                            )
                            for (i in 0 until count) {
                                val angle = (2.0 * PI * i / count) - (PI / 2.0)
                                val spokeLen = (maxRadius - innerRadius) * bandValue(i)
                                val startX = cx + (innerRadius * cos(angle)).toFloat()
                                val startY = cy + (innerRadius * sin(angle)).toFloat()
                                val endX = cx + ((innerRadius + spokeLen) * cos(angle)).toFloat()
                                val endY = cy + ((innerRadius + spokeLen) * sin(angle)).toFloat()
                                drawLine(
                                    color = if (i % 2 == 0) primaryColor else tertiaryColor,
                                    start = Offset(startX, startY),
                                    end = Offset(endX, endY),
                                    strokeWidth = 3f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        VisualizerStyle.DOTS -> {
                            val slotWidth = size.width / count
                            val rows = 5
                            val dotRadius = (minOf(slotWidth * 0.28f, size.height / (rows * 2.6f))).coerceAtLeast(1.8f)
                            val rowSpacing = size.height / rows
                            for (i in 0 until count) {
                                val level = bandValue(i)
                                val activeRows = (level * rows).toInt().coerceIn(1, rows)
                                val cx = i * slotWidth + slotWidth / 2f
                                for (r in 0 until rows) {
                                    val cy = size.height - (r + 0.5f) * rowSpacing
                                    val lit = r < activeRows
                                    val dotColor = when {
                                        !lit -> trackColor
                                        r >= rows - 1 -> tertiaryColor
                                        r >= rows / 2 -> secondaryColor
                                        else -> primaryColor
                                    }
                                    drawCircle(
                                        color = dotColor,
                                        radius = if (lit) dotRadius else dotRadius * 0.72f,
                                        center = Offset(cx, cy)
                                    )
                                }
                            }
                        }
                    }
                }

                if (powerSaveMode) {
                    Icon(
                        imageVector = Icons.Rounded.BatterySaver,
                        contentDescription = "Visualizer static in battery saver mode",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }

                if (onCycleStyle != null) {
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCycleStyle()
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f),
                        border = BorderStroke(0.75.dp, primaryColor.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("spectrum_style_cycle_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Spacer(Modifier.width(1.dp))
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
