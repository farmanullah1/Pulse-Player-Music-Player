package com.pulse.player.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.util.lerp
import com.pulse.player.ui.theme.LocalPowerSaveMode
import com.pulse.player.ui.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.sin

/**
 * Expressive Wavy Music Slider with luminous accent gradient, smooth edge-tapered wave,
 * soft playhead halo, buffered track layer, and accessible touch sizing.
 */
@Composable
fun WavyMusicSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isPlaying: Boolean = true,
    trackKey: String = "default",
    bufferedValue: Float = 0f,
    onValueChangeFinished: (() -> Unit)? = null,
    activeTrackColor: Color = MaterialTheme.colorScheme.primary,
    bufferedTrackColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.34f),
    inactiveTrackColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
    thumbColor: Color = MaterialTheme.colorScheme.primary,
    waveAmplitude: Dp = 4.dp,
    waveLength: Dp = 72.dp,
    trackHeight: Dp = 4.dp,
    abStartFraction: Float? = null,
    abEndFraction: Float? = null
) {
    val haptics = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val powerSave = LocalPowerSaveMode.current
    val motionAllowed = !reducedMotion && !powerSave
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    var isDragging by remember(trackKey) { mutableStateOf(false) }
    var dragFraction by remember(trackKey) { mutableFloatStateOf(0f) }

    LaunchedEffect(enabled) {
        if (!enabled && isDragging) {
            isDragging = false
        }
    }

    val safeValue = if (value.isNaN() || value.isInfinite()) 0f else value.coerceIn(0f, 1f)
    val safeBuffered = if (bufferedValue.isNaN() || bufferedValue.isInfinite()) 0f else bufferedValue.coerceIn(0f, 1f)
    val currentFraction = if (isDragging && enabled) dragFraction else safeValue

    val phase = rememberWavePhase(active = isPlaying && enabled && motionAllowed && waveAmplitude > 0.dp)

    val targetAmplitude = if (isPlaying && !isDragging && enabled && motionAllowed) 1f else 0f
    val animatedAmplitude by animateFloatAsState(
        targetValue = targetAmplitude,
        animationSpec = tween(if (motionAllowed) 350 else 0, easing = FastOutSlowInEasing),
        label = "amplitude"
    )

    val thumbInteractionFraction by animateFloatAsState(
        targetValue = if (isDragging && enabled) 1f else 0f,
        animationSpec = tween(if (motionAllowed) 180 else 0, easing = FastOutSlowInEasing),
        label = "thumb_morph"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .height(48.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(currentFraction, 0f..1f)
                if (!enabled) disabled()
            }
            .pointerInput(enabled, trackKey) {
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
            val height = size.height
            val centerY = height / 2f
            val thumbX = width * currentFraction
            val bufferedX = width * maxOf(currentFraction, safeBuffered)
            val strokeWidthPx = trackHeight.toPx()
            val ampPx = waveAmplitude.toPx() * animatedAmplitude
            val waveLenPx = waveLength.toPx()

            val effectiveActive = if (enabled) activeTrackColor else activeTrackColor.copy(alpha = 0.35f)
            val effectiveBuffered = if (enabled) bufferedTrackColor else bufferedTrackColor.copy(alpha = 0.25f)
            val effectiveInactive = if (enabled) inactiveTrackColor else inactiveTrackColor.copy(alpha = 0.35f)
            val effectiveThumb = if (enabled) thumbColor else thumbColor.copy(alpha = 0.45f)
            val activeBrush = if (enabled && thumbX > 2f) {
                Brush.horizontalGradient(
                    colors = listOf(secondaryColor, activeTrackColor, tertiaryColor),
                    startX = 0f,
                    endX = thumbX.coerceAtLeast(2f)
                )
            } else {
                Brush.horizontalGradient(colors = listOf(effectiveActive, effectiveActive))
            }

            // 1. Inactive unbuffered track
            if (thumbX < width) {
                drawLine(
                    color = effectiveInactive,
                    start = Offset(thumbX, centerY),
                    end = Offset(width, centerY),
                    strokeWidth = strokeWidthPx,
                    cap = StrokeCap.Round
                )
            }

            // 2. Buffered progress layer behind/ahead of played progress
            if (enabled && bufferedX > thumbX) {
                drawLine(
                    color = effectiveBuffered,
                    start = Offset(thumbX, centerY),
                    end = Offset(bufferedX, centerY),
                    strokeWidth = strokeWidthPx,
                    cap = StrokeCap.Round
                )
            }

            // 3. Active track (smooth edge-tapered luminous wave when playing)
            if (thumbX > 0f) {
                if (ampPx > 0.5f && waveLenPx > 0f) {
                    val path = Path()
                    path.moveTo(0f, centerY)
                    val step = 4f
                    var x = 0f
                    val k = (2 * PI / waveLenPx).toFloat()
                    val taperSpan = (waveLenPx * 0.45f).coerceAtMost(thumbX * 0.45f).coerceAtLeast(1f)
                    while (x <= thumbX) {
                        val edgeIn = (x / taperSpan).coerceIn(0f, 1f)
                        val edgeOut = ((thumbX - x) / taperSpan).coerceIn(0f, 1f)
                        val env = minOf(edgeIn, edgeOut)
                        val smoothEnv = env * env * (3f - 2f * env)
                        val y = centerY + ampPx * smoothEnv * sin(k * x - phase)
                        path.lineTo(x, y)
                        x += step
                    }
                    path.lineTo(thumbX, centerY)

                    // Soft glow underneath active wave
                    drawPath(
                        path = path,
                        brush = activeBrush,
                        style = Stroke(width = strokeWidthPx * 2.5f, cap = StrokeCap.Round),
                        alpha = 0.24f
                    )
                    drawPath(
                        path = path,
                        brush = activeBrush,
                        style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                    )
                } else {
                    if (enabled) {
                        drawLine(
                            brush = activeBrush,
                            start = Offset(0f, centerY),
                            end = Offset(thumbX, centerY),
                            strokeWidth = strokeWidthPx * 2.2f,
                            cap = StrokeCap.Round,
                            alpha = 0.22f
                        )
                    }
                    drawLine(
                        brush = activeBrush,
                        start = Offset(0f, centerY),
                        end = Offset(thumbX, centerY),
                        strokeWidth = strokeWidthPx,
                        cap = StrokeCap.Round
                    )
                }
            }

            if (enabled) {
                val aFrac = abStartFraction?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
                val bFrac = abEndFraction?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
                if (aFrac != null && bFrac != null && bFrac > aFrac) {
                    val ax = width * aFrac
                    val bx = width * bFrac
                    drawLine(
                        color = activeTrackColor.copy(alpha = 0.45f),
                        start = Offset(ax, centerY),
                        end = Offset(bx, centerY),
                        strokeWidth = strokeWidthPx * 2f,
                        cap = StrokeCap.Round
                    )
                }
                aFrac?.let { f ->
                    val ax = width * f
                    drawLine(
                        color = activeTrackColor.copy(alpha = 0.9f),
                        start = Offset(ax, centerY - 8.dp.toPx()),
                        end = Offset(ax, centerY + 8.dp.toPx()),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                bFrac?.let { f ->
                    val bx = width * f
                    drawLine(
                        color = activeTrackColor.copy(alpha = 0.9f),
                        start = Offset(bx, centerY - 8.dp.toPx()),
                        end = Offset(bx, centerY + 8.dp.toPx()),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // 4. Soft glowing thumb halo + morphing pill thumb
            val haloRadiusPx = lerp(12.dp.toPx(), 20.dp.toPx(), thumbInteractionFraction).coerceAtLeast(1f)
            if (enabled) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            effectiveThumb.copy(alpha = lerp(0.24f, 0.46f, thumbInteractionFraction)),
                            Color.Transparent
                        ),
                        center = Offset(thumbX, centerY),
                        radius = haloRadiusPx
                    ),
                    radius = haloRadiusPx,
                    center = Offset(thumbX, centerY)
                )
            }

            val thumbRadiusPx = 7.dp.toPx()
            val pillWidthPx = 5.dp.toPx()
            val pillHeightPx = 26.dp.toPx()

            val curThumbWidth = lerp(thumbRadiusPx * 2, pillWidthPx, thumbInteractionFraction)
            val curThumbHeight = lerp(thumbRadiusPx * 2, pillHeightPx, thumbInteractionFraction)
            val curCornerRadius = lerp(thumbRadiusPx, pillWidthPx / 2f, thumbInteractionFraction)

            drawRoundRect(
                color = effectiveThumb,
                topLeft = Offset(thumbX - curThumbWidth / 2f, centerY - curThumbHeight / 2f),
                size = Size(curThumbWidth, curThumbHeight),
                cornerRadius = CornerRadius(curCornerRadius, curCornerRadius)
            )
        }
    }
}

@Composable
private fun rememberWavePhase(active: Boolean): Float {
    val phase = remember { Animatable(0f) }
    LaunchedEffect(active) {
        if (active) {
            val spec = tween<Float>(2200, easing = LinearEasing)
            while (true) {
                phase.snapTo(0f)
                phase.animateTo((2 * PI).toFloat(), spec)
            }
        } else {
            phase.snapTo(0f)
        }
    }
    return phase.value
}
