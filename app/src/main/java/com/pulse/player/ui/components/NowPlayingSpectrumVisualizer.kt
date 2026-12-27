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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
    val latestLiveBands by rememberUpdatedState(liveBands)
    val latestAmplitudeScale by rememberUpdatedState(
        VisualMotionPolicy.amplitudeScaleForIntensity(
            animationIntensity = animationIntensity,
            reducedMotion = reducedMotion,
            powerSaveMode = powerSaveMode
        )
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f)

    val count = SpectrumEnergyMath.BAND_COUNT
    val smoothedBands = remember(count) { FloatArray(count) { 0.10f } }
    val peakBands = remember(count) { FloatArray(count) { 0.12f } }
    val peakHoldTicks = remember(count) { IntArray(count) }
    var frameTick by remember { mutableIntStateOf(0) }

    val upperPath = remember { Path() }
    val lowerPath = remember { Path() }
    val fillPath = remember { Path() }
    val gradientBrush = remember(primaryColor, secondaryColor, tertiaryColor) {
        Brush.horizontalGradient(colors = listOf(primaryColor, secondaryColor, tertiaryColor))
    }
    val barBrush = remember(primaryColor, secondaryColor, tertiaryColor) {
        Brush.verticalGradient(colors = listOf(tertiaryColor, secondaryColor, primaryColor))
    }
    val glowBrush = remember(primaryColor, tertiaryColor) {
        Brush.verticalGradient(colors = listOf(tertiaryColor.copy(alpha = 0.28f), primaryColor.copy(alpha = 0.08f)))
    }
    val waveFillBrush = remember(primaryColor, secondaryColor, tertiaryColor) {
        Brush.horizontalGradient(
            colors = listOf(
                primaryColor.copy(alpha = 0.22f),
                secondaryColor.copy(alpha = 0.18f),
                tertiaryColor.copy(alpha = 0.22f)
            )
        )
    }
    val bloomStroke = remember { Stroke(width = 7f, cap = StrokeCap.Round) }
    val crestStroke = remember { Stroke(width = 2.8f, cap = StrokeCap.Round) }
    val lowerStroke = remember { Stroke(width = 2.1f, cap = StrokeCap.Round) }
    val innerRingStroke = remember { Stroke(width = 2.5f) }

    LaunchedEffect(activeSampling, isPlaying, motionAllowed) {
        if (!activeSampling) {
            for (i in 0 until count) {
                val resting = if (!motionAllowed && isPlaying) 0.26f + (i % 4) * 0.08f else 0.11f
                smoothedBands[i] = resting
                peakBands[i] = resting
                peakHoldTicks[i] = 0
            }
            frameTick++
            return@LaunchedEffect
        }

        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.008f, 0.05f)
                lastNanos = nanos
                val safeAmp = if (latestAmplitudeScale.isFinite()) latestAmplitudeScale else 0f
                val bandsSnapshot = latestLiveBands
                val attackRate = (dt * 24f).coerceIn(0f, 1f)
                val decayRate = (dt * 7.5f).coerceIn(0f, 1f)
                val peakDrop = dt * 0.58f

                for (i in 0 until count) {
                    val raw = if (i < bandsSnapshot.size && bandsSnapshot[i].isFinite()) {
                        (bandsSnapshot[i] * safeAmp).coerceIn(0.08f, 1f)
                    } else {
                        0.10f
                    }
                    val cur = smoothedBands[i]
                    val next = if (raw > cur) cur + (raw - cur) * attackRate else cur + (raw - cur) * decayRate
                    smoothedBands[i] = next.coerceIn(0.08f, 1f)

                    if (next >= peakBands[i]) {
                        peakBands[i] = next.coerceIn(0.10f, 1f)
                        peakHoldTicks[i] = 14
                    } else if (peakHoldTicks[i] > 0) {
                        peakHoldTicks[i]--
                    } else {
                        peakBands[i] = (peakBands[i] - peakDrop).coerceAtLeast(smoothedBands[i])
                    }
                }
                frameTick++
            }
        }
    }

    val haptics = LocalHapticFeedback.current
    val shape = remember { RoundedCornerShape(14.dp) }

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
                val canvasHeight = if (style == VisualizerStyle.CIRCLE) 44.dp else 32.dp
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(canvasHeight)
                ) {
                    // Subscribe to frame ticks for smooth peak-hold decay
                    @Suppress("UNUSED_EXPRESSION")
                    frameTick
                    if (size.width <= 1f || size.height <= 1f) return@Canvas

                    fun bandValue(i: Int): Float =
                        smoothedBands.getOrElse(i) { 0.10f }.takeIf { it.isFinite() }?.coerceIn(0.08f, 1f) ?: 0.10f

                    fun peakValue(i: Int): Float =
                        peakBands.getOrElse(i) { 0.12f }.takeIf { it.isFinite() }?.coerceIn(0.10f, 1f) ?: 0.12f

                    when (style) {
                        VisualizerStyle.BARS -> {
                            val slotWidth = size.width / count
                            val barWidth = (slotWidth * 0.56f).coerceAtLeast(2f)
                            val capHeight = 2.6.dp.toPx().coerceAtMost(size.height * 0.14f)
                            val glowPadX = 1.5.dp.toPx()
                            val glowPadY = 2.dp.toPx()
                            for (i in 0 until count) {
                                val raw = bandValue(i)
                                val peak = peakValue(i)
                                val barHeight = (size.height * raw).coerceIn(4f, size.height)
                                val left = i * slotWidth + (slotWidth - barWidth) / 2f
                                val top = size.height - barHeight
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(left, 0f),
                                    size = Size(barWidth, size.height),
                                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                                )
                                if (activeSampling && raw > 0.16f) {
                                    drawRoundRect(
                                        brush = glowBrush,
                                        topLeft = Offset(left - glowPadX, (top - glowPadY).coerceAtLeast(0f)),
                                        size = Size(barWidth + glowPadX * 2f, (barHeight + glowPadY).coerceAtMost(size.height)),
                                        cornerRadius = CornerRadius(barWidth, barWidth)
                                    )
                                }
                                drawRoundRect(
                                    brush = barBrush,
                                    topLeft = Offset(left, top),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                                )
                                if (activeSampling && peak > raw + 0.03f) {
                                    val capTop = (size.height * (1f - peak) - capHeight * 0.6f)
                                        .coerceIn(0f, (size.height - capHeight).coerceAtLeast(0f))
                                    drawRoundRect(
                                        color = tertiaryColor.copy(alpha = 0.92f),
                                        topLeft = Offset(left, capTop),
                                        size = Size(barWidth, capHeight),
                                        cornerRadius = CornerRadius(capHeight / 2f, capHeight / 2f)
                                    )
                                }
                            }
                            drawLine(
                                brush = gradientBrush,
                                start = Offset(0f, size.height - 0.75f),
                                end = Offset(size.width, size.height - 0.75f),
                                strokeWidth = 1.2f,
                                alpha = if (activeSampling) 0.42f else 0.18f
                            )
                        }

                        VisualizerStyle.WAVE -> {
                            val midY = size.height / 2f
                            val stepX = size.width / (count - 1).coerceAtLeast(1)
                            upperPath.rewind()
                            lowerPath.rewind()
                            fillPath.rewind()
                            for (i in 0 until count) {
                                val x = i * stepX
                                val amp = (size.height * 0.44f) * bandValue(i)
                                if (i == 0) {
                                    upperPath.moveTo(x, midY - amp)
                                    lowerPath.moveTo(x, midY + amp)
                                    fillPath.moveTo(x, midY - amp)
                                } else {
                                    val prevX = (i - 1) * stepX
                                    val prevAmp = (size.height * 0.44f) * bandValue(i - 1)
                                    val ctrlX = (prevX + x) / 2f
                                    upperPath.cubicTo(ctrlX, midY - prevAmp, ctrlX, midY - amp, x, midY - amp)
                                    lowerPath.cubicTo(ctrlX, midY + prevAmp, ctrlX, midY + amp, x, midY + amp)
                                    fillPath.cubicTo(ctrlX, midY - prevAmp, ctrlX, midY - amp, x, midY - amp)
                                }
                            }
                            for (i in count - 1 downTo 0) {
                                val x = i * stepX
                                val amp = (size.height * 0.44f) * bandValue(i)
                                if (i == count - 1) {
                                    fillPath.lineTo(x, midY + amp)
                                } else {
                                    val nextX = (i + 1) * stepX
                                    val nextAmp = (size.height * 0.44f) * bandValue(i + 1)
                                    val ctrlX = (nextX + x) / 2f
                                    fillPath.cubicTo(ctrlX, midY + nextAmp, ctrlX, midY + amp, x, midY + amp)
                                }
                            }
                            fillPath.close()

                            drawPath(path = fillPath, brush = waveFillBrush)
                            drawLine(
                                color = trackColor,
                                start = Offset(0f, midY),
                                end = Offset(size.width, midY),
                                strokeWidth = 1.5f
                            )
                            drawPath(path = upperPath, brush = gradientBrush, style = bloomStroke, alpha = 0.26f)
                            drawPath(path = upperPath, brush = gradientBrush, style = crestStroke)
                            drawPath(path = lowerPath, brush = gradientBrush, style = lowerStroke, alpha = 0.62f)
                        }

                        VisualizerStyle.CIRCLE -> {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val maxRadius = (minOf(size.width, size.height) / 2f).coerceAtLeast(12f)
                            val innerRadius = maxRadius * 0.40f
                            var sumEnergy = 0f
                            for (i in 0 until count) {
                                sumEnergy += bandValue(i)
                            }
                            val avgEnergy = if (count > 0) sumEnergy / count else 0.1f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        primaryColor.copy(alpha = 0.30f + avgEnergy * 0.36f),
                                        secondaryColor.copy(alpha = 0.10f),
                                        primaryColor.copy(alpha = 0f)
                                    ),
                                    center = Offset(cx, cy),
                                    radius = maxRadius
                                ),
                                radius = maxRadius,
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                color = trackColor,
                                radius = innerRadius,
                                center = Offset(cx, cy),
                                style = innerRingStroke
                            )
                            for (i in 0 until count) {
                                val angle = (2.0 * PI * i / count) - (PI / 2.0)
                                val cosA = cos(angle).toFloat()
                                val sinA = sin(angle).toFloat()
                                val spokeLen = (maxRadius - innerRadius) * bandValue(i)
                                val peakLen = (maxRadius - innerRadius) * peakValue(i)
                                val start = Offset(cx + innerRadius * cosA, cy + innerRadius * sinA)
                                val end = Offset(cx + (innerRadius + spokeLen) * cosA, cy + (innerRadius + spokeLen) * sinA)
                                val spokeColor = if (i % 2 == 0) primaryColor else tertiaryColor
                                drawLine(
                                    color = spokeColor.copy(alpha = 0.28f),
                                    start = start,
                                    end = end,
                                    strokeWidth = 6f,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = spokeColor,
                                    start = start,
                                    end = end,
                                    strokeWidth = 2.8f,
                                    cap = StrokeCap.Round
                                )
                                if (activeSampling) {
                                    val tip = Offset(cx + (innerRadius + peakLen) * cosA, cy + (innerRadius + peakLen) * sinA)
                                    drawCircle(
                                        color = tertiaryColor.copy(alpha = 0.85f),
                                        radius = 1.8f,
                                        center = tip
                                    )
                                }
                            }
                        }

                        VisualizerStyle.DOTS -> {
                            val slotWidth = size.width / count
                            val rows = 5
                            val dotRadius = (minOf(slotWidth * 0.28f, size.height / (rows * 2.6f))).coerceAtLeast(1.8f)
                            val rowSpacing = size.height / rows
                            for (i in 0 until count) {
                                val level = bandValue(i)
                                val peak = peakValue(i)
                                val activeRows = (level * rows).toInt().coerceIn(1, rows)
                                val peakRow = ((peak * rows).toInt() - 1).coerceIn(0, rows - 1)
                                val cx = i * slotWidth + slotWidth / 2f
                                for (r in 0 until rows) {
                                    val cy = size.height - (r + 0.5f) * rowSpacing
                                    val lit = r < activeRows
                                    val isPeakDot = activeSampling && !lit && r == peakRow && peak > level + 0.08f
                                    val dotColor = when {
                                        isPeakDot -> tertiaryColor.copy(alpha = 0.88f)
                                        !lit -> trackColor
                                        r >= rows - 1 -> tertiaryColor
                                        r >= rows / 2 -> secondaryColor
                                        else -> primaryColor
                                    }
                                    if (lit && r >= rows - 2) {
                                        drawCircle(
                                            color = dotColor.copy(alpha = 0.28f),
                                            radius = dotRadius * 1.65f,
                                            center = Offset(cx, cy)
                                        )
                                    }
                                    drawCircle(
                                        color = dotColor,
                                        radius = when {
                                            lit -> dotRadius
                                            isPeakDot -> dotRadius * 0.88f
                                            else -> dotRadius * 0.70f
                                        },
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
