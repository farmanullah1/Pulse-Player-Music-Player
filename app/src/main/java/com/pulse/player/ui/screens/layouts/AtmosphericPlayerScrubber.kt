package com.pulse.player.ui.screens.layouts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.player.ui.components.formatDurationLabel
import com.pulse.player.ui.components.formatSeekAccessibilityDescription
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.screens.FloatingSeekTooltip
import com.pulse.player.ui.theme.TabularMono
import kotlin.math.abs

@Composable
internal fun AudioStatusPills(
    uiState: AtmosphericQueueUiState,
    onOpenAudioControls: () -> Unit,
    onOpenSleep: () -> Unit
) {
    val speedActive = uiState.speed != 1f ||
        uiState.pitchSemitones != 0f ||
        uiState.abStartFraction != null ||
        uiState.abEndFraction != null
    val speedLabel = buildList {
        if (uiState.speed != 1f) add("%.2fx".format(uiState.speed)) else add("1.0x")
        if (uiState.pitchSemitones != 0f) add("%+.0fst".format(uiState.pitchSemitones))
        if (uiState.abStartFraction != null || uiState.abEndFraction != null) add("A-B")
    }.joinToString(" · ")

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (uiState.codec.isNotBlank()) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = ActiveAmber,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = uiState.codec,
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelSmall.merge(TabularMono)
                    )
                }
            }
        }

        Surface(
            onClick = onOpenAudioControls,
            shape = CircleShape,
            color = if (speedActive) ActiveAmber.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f),
            border = BorderStroke(
                width = 1.dp,
                color = if (speedActive) ActiveAmber.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f)
            ),
            modifier = Modifier.testTag("audio_controls_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = "Playback speed and loop controls",
                    tint = if (speedActive) ActiveAmber else Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = speedLabel,
                    color = if (speedActive) Color(0xFFFFD18A) else Color.White.copy(alpha = 0.90f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelSmall.merge(TabularMono)
                )
            }
        }

        if (uiState.sleepActive) {
            val sleepLabel = if (uiState.sleepEndOfTrack) {
                "End of track"
            } else {
                formatTime(uiState.sleepRemainingMs.coerceAtLeast(0L))
            }
            Surface(
                onClick = onOpenSleep,
                shape = CircleShape,
                color = ActiveAmber.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, ActiveAmber.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("sleep_timer_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = "Sleep timer countdown",
                        tint = ActiveAmber,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = sleepLabel,
                        color = Color(0xFFFFD18A),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelSmall.merge(TabularMono)
                    )
                }
            }
        }
    }
}

@Composable
internal fun SongLyricsTabs(
    showLyrics: Boolean,
    onSelectTab: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Tab) { onSelectTab(false) }
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("song_tab"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Song",
                color = if (!showLyrics) Color.White else Color.White.copy(alpha = 0.55f),
                fontSize = 16.sp,
                fontWeight = if (!showLyrics) FontWeight.Bold else FontWeight.Medium
            )
        }
        Text(
            text = "|",
            color = Color.White.copy(alpha = 0.36f),
            fontSize = 15.sp,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Tab) { onSelectTab(true) }
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("lyrics_tab"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Lyrics",
                color = if (showLyrics) Color.White else Color.White.copy(alpha = 0.55f),
                fontSize = 16.sp,
                fontWeight = if (showLyrics) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

private fun xToTrackFraction(x: Float, widthPx: Int, thumbRadiusPx: Float): Float {
    val start = thumbRadiusPx
    val end = (widthPx.toFloat() - thumbRadiusPx).coerceAtLeast(start + 1f)
    return ((x - start) / (end - start)).coerceIn(0f, 1f)
}

private fun parseDurationStringMs(text: String): Long {
    val parts = text.trim().split(':').mapNotNull { it.toLongOrNull() }
    return when (parts.size) {
        2 -> (parts[0] * 60L + parts[1]) * 1000L
        3 -> (parts[0] * 3600L + parts[1] * 60L + parts[2]) * 1000L
        else -> 0L
    }
}

@Composable
internal fun ThinWhiteScrubber(
    progress: Float,
    elapsedTime: String,
    totalDuration: String,
    abStartFraction: Float?,
    abEndFraction: Float?,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    seekbarHeight: String = "MEDIUM",
    trackKey: String = "",
    positionMs: Long? = null,
    durationMs: Long? = null,
    bufferedFraction: Float = 0f,
    enabled: Boolean = true
) {
    val totalMs = remember(durationMs, totalDuration) {
        durationMs?.takeIf { it > 0L } ?: parseDurationStringMs(totalDuration)
    }
    val currentMs = remember(positionMs, elapsedTime) {
        positionMs?.coerceAtLeast(0L) ?: parseDurationStringMs(elapsedTime)
    }
    val canScrub = enabled && totalMs > 0L

    var dragFraction by remember(trackKey) { mutableStateOf<Float?>(null) }
    var lastDetent by remember(trackKey) { mutableStateOf<String?>(null) }
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(canScrub) {
        if (!canScrub) {
            dragFraction = null
            lastDetent = null
        }
    }

    val safeProgress = if (progress.isNaN() || progress.isInfinite()) 0f else progress.coerceIn(0f, 1f)
    val safeBuffered = if (bufferedFraction.isNaN() || bufferedFraction.isInfinite()) 0f else bufferedFraction.coerceIn(0f, 1f)
    val displayProgress = if (canScrub) (dragFraction ?: safeProgress) else 0f
    val displayPosMs = if (totalMs > 0L) (displayProgress * totalMs).toLong() else 0L
    val a11yDesc = remember(displayPosMs, totalMs) {
        formatSeekAccessibilityDescription(displayPosMs, totalMs)
    }

    fun updateDrag(frac: Float) {
        val clamped = frac.coerceIn(0f, 1f)
        dragFraction = clamped
        val detent = when {
            clamped <= 0.008f -> "start"
            clamped >= 0.992f -> "end"
            abStartFraction != null && abs(clamped - abStartFraction) < 0.015f -> "ab_a"
            abEndFraction != null && abs(clamped - abEndFraction) < 0.015f -> "ab_b"
            else -> null
        }
        if (detent != null && detent != lastDetent) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        lastDetent = detent
    }

    val thumbRadiusDp = when (seekbarHeight) {
        "COMPACT" -> 5.5.dp
        "BOLD" -> 8.dp
        else -> 6.5.dp
    }
    val strokeDp = when (seekbarHeight) {
        "COMPACT" -> 2.dp
        "BOLD" -> 4.dp
        else -> 2.75.dp
    }
    val thumbRadiusPx = with(LocalDensity.current) { thumbRadiusDp.toPx() }

    Box(
        modifier = modifier.semantics {
            contentDescription = a11yDesc
            progressBarRangeInfo = ProgressBarRangeInfo(displayProgress, 0f..1f)
            if (!canScrub) disabled()
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 48.dp else 52.dp)
                    .pointerInput(canScrub, trackKey, thumbRadiusPx) {
                        if (!canScrub) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (size.width <= 0) return@awaitEachGesture

                            down.consume()
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            updateDrag(xToTrackFraction(down.position.x, size.width, thumbRadiusPx))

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
                                    updateDrag(xToTrackFraction(change.position.x, size.width, thumbRadiusPx))
                                }
                                if (event.changes.none { it.pressed }) break
                            }

                            val finalFrac = dragFraction
                            dragFraction = null
                            lastDetent = null
                            if (finalFrac != null) {
                                onSeek(finalFrac)
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (size.width <= 1f || size.height <= 1f) return@Canvas
                    val trackY = size.height / 2f
                    val strokePx = strokeDp.toPx()
                    val thumbRadius = thumbRadiusDp.toPx()
                    val trackStart = thumbRadius
                    val trackEnd = (size.width - thumbRadius).coerceAtLeast(trackStart)
                    val trackSpan = (trackEnd - trackStart).coerceAtLeast(0f)
                    val activeX = trackStart + trackSpan * displayProgress
                    val bufferedX = trackStart + trackSpan * maxOf(displayProgress, safeBuffered)
                    val aFrac = abStartFraction?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
                    val bFrac = abEndFraction?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)

                    drawLine(
                        color = Color.White.copy(alpha = if (canScrub) 0.22f else 0.14f),
                        start = Offset(trackStart, trackY),
                        end = Offset(trackEnd, trackY),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )

                    if (canScrub && bufferedX > activeX) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.48f),
                            start = Offset(activeX, trackY),
                            end = Offset(bufferedX, trackY),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                    }

                    if (canScrub && aFrac != null && bFrac != null && bFrac > aFrac) {
                        val abStartX = trackStart + trackSpan * aFrac
                        val abEndX = trackStart + trackSpan * bFrac
                        drawLine(
                            color = ActiveAmber.copy(alpha = 0.55f),
                            start = Offset(abStartX, trackY),
                            end = Offset(abEndX, trackY),
                            strokeWidth = strokePx * 1.4f,
                            cap = StrokeCap.Round
                        )
                    }

                    if (canScrub && activeX > trackStart) {
                        drawLine(
                            color = Color.White,
                            start = Offset(trackStart, trackY),
                            end = Offset(activeX, trackY),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                    }

                    if (canScrub) {
                        aFrac?.let { frac ->
                            val markerX = trackStart + trackSpan * frac
                            drawCircle(
                                color = ActiveAmber,
                                radius = 3.2.dp.toPx(),
                                center = Offset(markerX, trackY)
                            )
                        }
                        bFrac?.let { frac ->
                            val markerX = trackStart + trackSpan * frac
                            drawCircle(
                                color = ActiveAmber,
                                radius = 3.2.dp.toPx(),
                                center = Offset(markerX, trackY)
                            )
                        }
                    }

                    drawCircle(
                        color = when {
                            !canScrub -> Color.White.copy(alpha = 0.42f)
                            dragFraction != null -> ActiveAmber
                            else -> Color.White
                        },
                        radius = if (dragFraction != null && canScrub) thumbRadius * 1.42f else thumbRadius,
                        center = Offset(activeX, trackY)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeDrag = dragFraction
                val previewText = when {
                    totalMs <= 0L -> "--:--"
                    activeDrag != null && canScrub -> formatTime((activeDrag * totalMs).toLong())
                    else -> elapsedTime
                }
                Text(
                    text = previewText,
                    color = if (activeDrag != null && canScrub) Color(0xFFFFD18A) else Color.White.copy(alpha = 0.68f),
                    fontSize = 12.sp,
                    fontWeight = if (activeDrag != null && canScrub) FontWeight.Bold else FontWeight.Normal,
                    style = MaterialTheme.typography.labelSmall.merge(TabularMono)
                )
                Text(
                    text = if (totalMs > 0L) formatDurationLabel(totalMs) else "--:--",
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 12.sp,
                    style = MaterialTheme.typography.labelSmall.merge(TabularMono)
                )
            }
        }

        val activeDrag = dragFraction
        FloatingSeekTooltip(
            visible = activeDrag != null && canScrub,
            fraction = activeDrag ?: safeProgress,
            targetMs = ((activeDrag ?: safeProgress) * totalMs).toLong(),
            currentMs = currentMs,
            containerColor = Color(0xFF191B24),
            contentColor = Color(0xFFFFD18A),
            borderColor = ActiveAmber.copy(alpha = 0.55f),
            modifier = Modifier.align(Alignment.TopStart)
        )
    }
}
