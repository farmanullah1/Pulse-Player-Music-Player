package com.pulse.player.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pulse.player.data.waveform.WaveformExtractor
import com.pulse.player.ui.theme.LocalPowerSaveMode
import com.pulse.player.ui.theme.LocalReducedMotion
import kotlin.math.abs
import kotlin.math.sin

val LocalTrackWaveformPeaks = compositionLocalOf<Pair<String, FloatArray>?> { null }

/**
 * Interactive Audio Waveform Seekbar with gradient played bars, soft playhead glow beam,
 * luminous scrub halo, buffered progress layer, and accessible touch sizing.
 */
@Composable
fun WaveformSeekBar(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isPlaying: Boolean = true,
    seedKey: String = "default",
    bufferedValue: Float = 0f,
    onValueChangeFinished: (() -> Unit)? = null,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    bufferedColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
    inactiveColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
    barCount: Int = 48,
    barSpacing: Dp = 3.dp,
    height: Dp = 48.dp,
    abStartFraction: Float? = null,
    abEndFraction: Float? = null,
    waveformPeaks: FloatArray? = null
) {
    val haptics = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val powerSave = LocalPowerSaveMode.current
    val motionAllowed = !reducedMotion && !powerSave
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val localWaveform = LocalTrackWaveformPeaks.current
    val resolvedPeaks = waveformPeaks ?: localWaveform?.takeIf { it.first == seedKey }?.second
    var isDragging by remember(seedKey) { mutableStateOf(false) }
    var dragFraction by remember(seedKey) { mutableFloatStateOf(0f) }

    LaunchedEffect(enabled) {
        if (!enabled && isDragging) {
            isDragging = false
        }
    }

    val safeValue = if (value.isNaN() || value.isInfinite()) 0f else value.coerceIn(0f, 1f)
    val safeBuffered = if (bufferedValue.isNaN() || bufferedValue.isInfinite()) 0f else bufferedValue.coerceIn(0f, 1f)
    val currentFraction = if (isDragging && enabled) dragFraction else safeValue

    val seededBars = remember(seedKey, barCount) {
        val hash = seedKey.hashCode().toLong()
        FloatArray(barCount) { i ->
            val angle = i * 0.28f + (hash and 0xFF) * 0.05f
            val base = abs(sin(angle)) * 0.65f + abs(sin(angle * 2.3f)) * 0.35f
            base.coerceIn(0.12f, 1.0f)
        }
    }

    val realBars = remember(resolvedPeaks, barCount) {
        resolvedPeaks?.takeIf { it.isNotEmpty() }?.let { WaveformExtractor.resamplePeaks(it, barCount) }
    }

    val realMorph by animateFloatAsState(
        targetValue = if (realBars != null) 1f else 0f,
        animationSpec = tween(if (motionAllowed) 280 else 0, easing = FastOutSlowInEasing),
        label = "waveform_real_morph"
    )

    val energyPhase = rememberEnergyPhase(active = isPlaying && enabled && motionAllowed)

    val thumbExpandFraction by animateFloatAsState(
        targetValue = if (isDragging && enabled) 1f else 0f,
        animationSpec = tween(if (motionAllowed) 140 else 0, easing = FastOutSlowInEasing),
        label = "waveform_thumb_expand"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .height(height.coerceAtLeast(48.dp))
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(currentFraction, 0f..1f)
                if (!enabled) disabled()
            }
            .pointerInput(enabled, seedKey) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = size.width.toFloat()
                    if (w <= 0f) return@awaitEachGesture

                    down.consume()
                    isDragging = true
                    dragFraction = (down.position.x / w).coerceIn(0f, 1f)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChange(dragFraction)

                    var pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId }
                            ?: event.changes.firstOrNull { it.pressed }?.also { pointerId = it.id }
                            ?: break

                        if (change.changedToUpIgnoreConsumed()) {
                            change.consume()
                            break
                        }
                        if (change.positionChange() != Offset.Zero) {
                            change.consume()
                            val next = (change.position.x / w).coerceIn(0f, 1f)
                            dragFraction = next
                            onValueChange(next)
                        }
                        if (event.changes.none { it.pressed }) break
                    }

                    isDragging = false
                    onValueChangeFinished?.invoke()
                }
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            if (size.width <= 1f || size.height <= 1f) return@Canvas
            val width = size.width
            val totalHeight = size.height
            val centerY = totalHeight / 2f
            val spacingPx = barSpacing.toPx()
            val totalSpacing = (barCount - 1) * spacingPx
            val barWidth = ((width - totalSpacing) / barCount).coerceAtLeast(2f)

            val playheadX = width * currentFraction
            val bufferedX = width * maxOf(currentFraction, safeBuffered)
            val effectiveActive = if (enabled) activeColor else activeColor.copy(alpha = 0.38f)
            val effectiveBuffered = if (enabled) bufferedColor else bufferedColor.copy(alpha = 0.28f)
            val effectiveInactive = if (enabled) inactiveColor else inactiveColor.copy(alpha = 0.35f)
            val playedBrush = Brush.verticalGradient(
                colors = if (enabled) {
                    listOf(tertiaryColor, activeColor, secondaryColor)
                } else {
                    listOf(effectiveActive, effectiveActive)
                }
            )

            for (i in 0 until barCount) {
                val x = i * (barWidth + spacingPx)
                val barCenter = x + barWidth / 2f
                val isPlayed = enabled && barCenter <= playheadX
                val isBuffered = enabled && !isPlayed && barCenter <= bufferedX

                val seededHeight = seededBars[i]
                val realHeight = realBars?.getOrNull(i) ?: seededHeight
                val rawHeightFraction = seededHeight + (realHeight - seededHeight) * realMorph
                val modulation = if (isPlaying && isPlayed && motionAllowed) {
                    0.85f + 0.15f * sin(energyPhase + i * 0.5f)
                } else 1.0f

                val barHeight = (totalHeight * 0.84f * rawHeightFraction * modulation).coerceAtLeast(4f)
                val y = centerY - barHeight / 2f

                if (isPlayed) {
                    drawRoundRect(
                        brush = playedBrush,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                } else {
                    drawRoundRect(
                        color = if (isBuffered) effectiveBuffered else effectiveInactive,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }

                // Subtle peak/beat cue tick for strong local maxima so transitions are easy to spot
                val prevH = if (i > 0) (realBars?.getOrNull(i - 1) ?: seededBars[i - 1]) else 0f
                val currH = realBars?.getOrNull(i) ?: seededBars[i]
                val nextH = if (i < barCount - 1) (realBars?.getOrNull(i + 1) ?: seededBars[i + 1]) else 0f
                if (currH >= 0.78f && currH >= prevH && currH >= nextH) {
                    val cueColor = if (isPlayed) activeColor.copy(alpha = 0.8f) else effectiveInactive.copy(alpha = 0.65f)
                    drawCircle(
                        color = cueColor,
                        radius = 1.6.dp.toPx(),
                        center = Offset(barCenter, totalHeight - 2.dp.toPx())
                    )
                }
            }

            if (enabled) {
                val aFrac = abStartFraction?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
                val bFrac = abEndFraction?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
                if (aFrac != null && bFrac != null && bFrac > aFrac) {
                    val ax = width * aFrac
                    val bx = width * bFrac
                    drawRect(
                        color = activeColor.copy(alpha = 0.16f),
                        topLeft = Offset(ax, 0f),
                        size = Size((bx - ax).coerceAtLeast(2f), totalHeight)
                    )
                }
                aFrac?.let { f ->
                    val ax = width * f
                    drawLine(
                        color = activeColor.copy(alpha = 0.85f),
                        start = Offset(ax, 0f),
                        end = Offset(ax, totalHeight),
                        strokeWidth = 2.dp.toPx()
                    )
                }
                bFrac?.let { f ->
                    val bx = width * f
                    drawLine(
                        color = activeColor.copy(alpha = 0.85f),
                        start = Offset(bx, 0f),
                        end = Offset(bx, totalHeight),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }

            // Soft luminous beam behind the playhead line
            if (enabled) {
                val beamWidth = (8.dp.toPx() + 8.dp.toPx() * thumbExpandFraction)
                drawLine(
                    color = activeColor.copy(alpha = 0.22f + 0.14f * thumbExpandFraction),
                    start = Offset(playheadX, 2.dp.toPx()),
                    end = Offset(playheadX, totalHeight - 2.dp.toPx()),
                    strokeWidth = beamWidth,
                    cap = StrokeCap.Round
                )
            }

            val strokeW = (2.dp.toPx() + 1.8.dp.toPx() * thumbExpandFraction)
            drawLine(
                color = effectiveActive,
                start = Offset(playheadX, 2.dp.toPx()),
                end = Offset(playheadX, totalHeight - 2.dp.toPx()),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            if (thumbExpandFraction > 0.05f && enabled) {
                val haloR = (14.dp.toPx() * thumbExpandFraction).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(activeColor.copy(alpha = 0.42f * thumbExpandFraction), Color.Transparent),
                        center = Offset(playheadX, centerY),
                        radius = haloR
                    ),
                    radius = haloR,
                    center = Offset(playheadX, centerY)
                )
                drawCircle(
                    color = activeColor,
                    radius = (6.5.dp.toPx() * thumbExpandFraction),
                    center = Offset(playheadX, centerY)
                )
            }
        }
    }
}

@Composable
private fun rememberEnergyPhase(active: Boolean): Float {
    val energyPhase = remember { Animatable(0f) }
    LaunchedEffect(active) {
        if (active) {
            val spec = tween<Float>(1400, easing = FastOutSlowInEasing)
            while (true) {
                energyPhase.snapTo(0f)
                energyPhase.animateTo((2 * Math.PI).toFloat(), spec)
            }
        } else {
            energyPhase.snapTo(0f)
        }
    }
    return energyPhase.value
}
