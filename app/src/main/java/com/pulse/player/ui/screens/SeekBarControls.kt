package com.pulse.player.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.pulse.player.data.db.BookmarkEntity
import com.pulse.player.data.settings.SeekStylePreset
import com.pulse.player.playback.PlaybackUiState
import com.pulse.player.playback.PlayerController
import com.pulse.player.ui.components.WaveformSeekBar
import com.pulse.player.ui.components.WavyMusicSlider
import com.pulse.player.ui.components.formatDurationLabel
import com.pulse.player.ui.components.formatSeekAccessibilityDescription
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.TabularMono
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs
import kotlin.math.roundToInt

enum class SeekStyle { WAVEFORM, WAVY, LINEAR }

private fun SeekStylePreset.toSeekStyle(): SeekStyle = when (this) {
    SeekStylePreset.WAVEFORM -> SeekStyle.WAVEFORM
    SeekStylePreset.WAVY -> SeekStyle.WAVY
    SeekStylePreset.LINEAR -> SeekStyle.LINEAR
}

private fun SeekStyle.toPreset(): SeekStylePreset = when (this) {
    SeekStyle.WAVEFORM -> SeekStylePreset.WAVEFORM
    SeekStyle.WAVY -> SeekStylePreset.WAVY
    SeekStyle.LINEAR -> SeekStylePreset.LINEAR
}

@Composable
fun FloatingSeekTooltip(
    visible: Boolean,
    fraction: Float,
    targetMs: Long,
    currentMs: Long,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.primary,
    borderColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
) {
    val reducedMotion = LocalReducedMotion.current
    var tooltipWidthPx by remember { mutableStateOf(0) }
    val clampedFrac = (if (fraction.isFinite()) fraction else 0f).coerceIn(0f, 1f)

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val maxWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
        val liftPx = with(LocalDensity.current) { 38.dp.roundToPx() }
        val desiredCenter = maxWidthPx * clampedFrac
        val maxX = (maxWidthPx - tooltipWidthPx).coerceAtLeast(0f)
        val rawX = desiredCenter - tooltipWidthPx / 2f
        val clampedX = if (rawX.isFinite() && maxX.isFinite()) rawX.coerceIn(0f, maxX).roundToInt() else 0

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(if (reducedMotion) 0 else 110)) +
                scaleIn(initialScale = 0.90f, animationSpec = tween(if (reducedMotion) 0 else 110)),
            exit = fadeOut(tween(if (reducedMotion) 0 else 130)) +
                scaleOut(targetScale = 0.90f, animationSpec = tween(if (reducedMotion) 0 else 130)),
            modifier = Modifier
                .offset { IntOffset(clampedX, -liftPx) }
                .onSizeChanged { tooltipWidthPx = it.width }
        ) {
            val deltaMs = targetMs - currentMs
            val deltaPrefix = if (deltaMs >= 0L) "+" else "-"
            Surface(
                shape = CircleShape,
                color = containerColor,
                border = BorderStroke(1.dp, borderColor),
                tonalElevation = 6.dp,
                shadowElevation = 6.dp
            ) {
                Text(
                    text = "${formatTime(targetMs)}  ($deltaPrefix${formatTime(abs(deltaMs))})",
                    style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinearBufferedSeekBar(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    bufferedValue: Float = 0f,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    bufferedColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.34f),
    inactiveColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    thumbColor: Color = activeColor,
    abStartFraction: Float? = null,
    abEndFraction: Float? = null
) {
    val haptics = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isDragged by interactionSource.collectIsDraggedAsState()
    val isActive = (isPressed || isDragged) && enabled

    LaunchedEffect(interactionSource, enabled) {
        if (!enabled) return@LaunchedEffect
        var inGesture = false
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press, is DragInteraction.Start -> {
                    if (!inGesture) {
                        inGesture = true
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
                is PressInteraction.Release,
                is PressInteraction.Cancel,
                is DragInteraction.Stop,
                is DragInteraction.Cancel -> {
                    inGesture = false
                }
            }
        }
    }

    val thumbSize by animateDpAsState(
        targetValue = if (isActive) 22.dp else 14.dp,
        animationSpec = tween(if (reducedMotion) 0 else 140),
        label = "linear_thumb_size"
    )
    val safeValue = if (value.isNaN() || value.isInfinite()) 0f else value.coerceIn(0f, 1f)
    val safeBuffered = if (bufferedValue.isNaN() || bufferedValue.isInfinite()) 0f else bufferedValue.coerceIn(0f, 1f)

    Slider(
        value = safeValue,
        onValueChange = { if (enabled) onValueChange(it) },
        onValueChangeFinished = { if (enabled) onValueChangeFinished() },
        enabled = enabled,
        interactionSource = interactionSource,
        colors = SliderDefaults.colors(
            thumbColor = thumbColor,
            activeTrackColor = activeColor,
            inactiveTrackColor = inactiveColor,
            disabledThumbColor = thumbColor.copy(alpha = 0.45f),
            disabledActiveTrackColor = activeColor.copy(alpha = 0.35f),
            disabledInactiveTrackColor = inactiveColor.copy(alpha = 0.35f)
        ),
        thumb = {
            Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(thumbSize)
                        .clip(CircleShape)
                        .background(if (enabled) thumbColor else thumbColor.copy(alpha = 0.45f))
                )
            }
        },
        track = { _ ->
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
            ) {
                if (size.width <= 1f || size.height <= 1f) return@Canvas
                val centerY = size.height / 2f
                val trackHeightPx = 4.dp.toPx()
                val startX = 0f
                val endX = size.width
                val activeX = endX * safeValue
                val bufferedX = endX * maxOf(safeValue, safeBuffered)

                val effectiveActive = if (enabled) activeColor else activeColor.copy(alpha = 0.35f)
                val effectiveBuffered = if (enabled) bufferedColor else bufferedColor.copy(alpha = 0.25f)
                val effectiveInactive = if (enabled) inactiveColor else inactiveColor.copy(alpha = 0.35f)

                drawLine(
                    color = effectiveInactive,
                    start = Offset(startX, centerY),
                    end = Offset(endX, centerY),
                    strokeWidth = trackHeightPx,
                    cap = StrokeCap.Round
                )

                if (enabled && bufferedX > activeX) {
                    drawLine(
                        color = effectiveBuffered,
                        start = Offset(activeX, centerY),
                        end = Offset(bufferedX, centerY),
                        strokeWidth = trackHeightPx,
                        cap = StrokeCap.Round
                    )
                }

                if (enabled) {
                    val aFrac = abStartFraction?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
                    val bFrac = abEndFraction?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
                    if (aFrac != null && bFrac != null && bFrac > aFrac) {
                        drawLine(
                            color = activeColor.copy(alpha = 0.45f),
                            start = Offset(endX * aFrac, centerY),
                            end = Offset(endX * bFrac, centerY),
                            strokeWidth = trackHeightPx * 1.8f,
                            cap = StrokeCap.Round
                        )
                    }
                    aFrac?.let { f ->
                        val ax = endX * f
                        drawCircle(color = activeColor, radius = 3.5.dp.toPx(), center = Offset(ax, centerY))
                    }
                    bFrac?.let { f ->
                        val bx = endX * f
                        drawCircle(color = activeColor, radius = 3.5.dp.toPx(), center = Offset(bx, centerY))
                    }
                }

                if (activeX > startX) {
                    drawLine(
                        color = effectiveActive,
                        start = Offset(startX, centerY),
                        end = Offset(activeX, centerY),
                        strokeWidth = trackHeightPx,
                        cap = StrokeCap.Round
                    )
                }
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    )
}

@Composable
fun SeekBar(
    position: StateFlow<Long>,
    duration: Long,
    isPlaying: Boolean = true,
    trackKey: String = "default",
    bufferedMs: Long = 0L,
    enabled: Boolean = duration > 0L,
    seekStyle: SeekStylePreset? = null,
    onSelectStyle: ((SeekStylePreset) -> Unit)? = null,
    showLabels: Boolean = true,
    seekBarHeight: Dp = 48.dp,
    abStartFraction: Float? = null,
    abEndFraction: Float? = null,
    bookmarkPositionsMs: List<Long> = emptyList(),
    bookmarks: List<BookmarkEntity> = emptyList(),
    onManageBookmarks: (() -> Unit)? = null,
    onSeek: (Long) -> Unit
) {
    val pos by position.collectAsStateWithLifecycle()
    val canScrub = enabled && duration > 0L
    var drag by remember(trackKey) { mutableStateOf<Float?>(null) }
    var lastDetent by remember(trackKey) { mutableStateOf<String?>(null) }
    var localStyle by remember { mutableStateOf(SeekStyle.WAVEFORM) }
    val haptics = LocalHapticFeedback.current
    val currentStyle = seekStyle?.toSeekStyle() ?: localStyle

    LaunchedEffect(canScrub) {
        if (!canScrub) {
            drag = null
            lastDetent = null
        }
    }

    val rawProgress = if (duration > 0L) pos / duration.toFloat() else 0f
    val safeProgress = if (rawProgress.isNaN() || rawProgress.isInfinite()) 0f else rawProgress.coerceIn(0f, 1f)
    val rawBuffered = if (duration > 0L) bufferedMs / duration.toFloat() else 0f
    val safeBuffered = if (rawBuffered.isNaN() || rawBuffered.isInfinite()) 0f else rawBuffered.coerceIn(0f, 1f)
    val value = if (canScrub) (drag ?: safeProgress) else 0f
    val effectiveHeight = seekBarHeight.coerceAtLeast(48.dp)
    val displayPosMs = if (duration > 0L) (value * duration).toLong() else 0L
    val a11yDescription = remember(displayPosMs, duration) {
        formatSeekAccessibilityDescription(displayPosMs, duration)
    }

    fun handleDragChange(nextFrac: Float) {
        if (!canScrub || !nextFrac.isFinite()) return
        val clamped = nextFrac.coerceIn(0f, 1f)
        drag = clamped
        val safeA = abStartFraction?.takeIf { it.isFinite() }
        val safeB = abEndFraction?.takeIf { it.isFinite() }
        val detent = when {
            clamped <= 0.008f -> "start"
            clamped >= 0.992f -> "end"
            safeA != null && abs(clamped - safeA) < 0.015f -> "ab_a"
            safeB != null && abs(clamped - safeB) < 0.015f -> "ab_b"
            else -> null
        }
        if (detent != null && detent != lastDetent) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        lastDetent = detent
    }

    fun handleDragFinished() {
        val finalFrac = drag
        drag = null
        lastDetent = null
        if (canScrub && finalFrac != null) {
            onSeek((finalFrac * duration).toLong())
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = a11yDescription }
    ) {
        Column(Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                when (currentStyle) {
                    SeekStyle.WAVEFORM -> {
                        WaveformSeekBar(
                            value = value,
                            onValueChange = ::handleDragChange,
                            onValueChangeFinished = ::handleDragFinished,
                            enabled = canScrub,
                            isPlaying = isPlaying,
                            seedKey = trackKey,
                            bufferedValue = safeBuffered,
                            abStartFraction = abStartFraction,
                            abEndFraction = abEndFraction,
                            height = effectiveHeight,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    SeekStyle.WAVY -> {
                        WavyMusicSlider(
                            value = value,
                            onValueChange = ::handleDragChange,
                            onValueChangeFinished = ::handleDragFinished,
                            enabled = canScrub,
                            isPlaying = isPlaying,
                            trackKey = trackKey,
                            bufferedValue = safeBuffered,
                            abStartFraction = abStartFraction,
                            abEndFraction = abEndFraction,
                            modifier = Modifier.fillMaxWidth().height(effectiveHeight)
                        )
                    }
                    SeekStyle.LINEAR -> {
                        LinearBufferedSeekBar(
                            value = value,
                            onValueChange = ::handleDragChange,
                            onValueChangeFinished = ::handleDragFinished,
                            enabled = canScrub,
                            bufferedValue = safeBuffered,
                            abStartFraction = abStartFraction,
                            abEndFraction = abEndFraction,
                            modifier = Modifier.fillMaxWidth().height(effectiveHeight)
                        )
                    }
                }

                if (canScrub && bookmarkPositionsMs.isNotEmpty()) {
                    val pinColor = MaterialTheme.colorScheme.tertiary
                    val pinHalo = pinColor.copy(alpha = 0.35f)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(effectiveHeight)
                    ) {
                        val pinY = 6.dp.toPx()
                        bookmarkPositionsMs.forEach { posMs ->
                            val frac = (posMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                            val px = size.width * frac
                            drawLine(
                                color = pinColor.copy(alpha = 0.55f),
                                start = Offset(px, pinY),
                                end = Offset(px, size.height - 6.dp.toPx()),
                                strokeWidth = 1.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawCircle(color = pinHalo, radius = 6.dp.toPx(), center = Offset(px, pinY))
                            drawCircle(color = pinColor, radius = 3.2.dp.toPx(), center = Offset(px, pinY))
                        }
                    }
                }
            }

            if (canScrub && bookmarkPositionsMs.isNotEmpty() && showLabels) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val displayPins = if (bookmarks.isNotEmpty()) {
                        bookmarks.take(8).map { it.positionMs to it.label }
                    } else {
                        bookmarkPositionsMs.take(8).map { it to "" }
                    }
                    displayPins.forEachIndexed { idx, (bmMs, rawLabel) ->
                        val timeStr = formatTime(bmMs)
                        val customNote = rawLabel.trim().takeIf {
                            it.isNotEmpty() && !it.startsWith("Moment @ ")
                        }
                        val chipText = if (customNote != null) "$timeStr · ${customNote.take(14)}" else timeStr
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSeek(bmMs.coerceIn(0L, duration))
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("seekbar_bookmark_pin_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Bookmark,
                                    contentDescription = "Jump to bookmark at $timeStr",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = chipText,
                                    style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (onManageBookmarks != null) {
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onManageBookmarks()
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("seekbar_manage_bookmarks_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Edit or manage pins",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (showLabels) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (duration > 0L) formatTime(displayPosMs) else "--:--",
                        color = if (drag != null && canScrub) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (drag != null && canScrub) FontWeight.Bold else FontWeight.Normal,
                        style = MaterialTheme.typography.bodySmall.merge(TabularMono)
                    )
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val next = when (currentStyle) {
                                    SeekStyle.WAVEFORM -> SeekStyle.WAVY
                                    SeekStyle.WAVY -> SeekStyle.LINEAR
                                    SeekStyle.LINEAR -> SeekStyle.WAVEFORM
                                }
                                localStyle = next
                                onSelectStyle?.invoke(next.toPreset())
                            }
                            .padding(horizontal = 8.dp)
                            .testTag("seek_style_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = when (currentStyle) {
                                    SeekStyle.WAVEFORM -> "Waveform"
                                    SeekStyle.WAVY -> "Wavy"
                                    SeekStyle.LINEAR -> "Classic"
                                },
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = formatDurationLabel(duration),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall.merge(TabularMono)
                    )
                }
            }
        }

        val activeDrag = drag
        FloatingSeekTooltip(
            visible = activeDrag != null && canScrub,
            fraction = activeDrag ?: safeProgress,
            targetMs = ((activeDrag ?: safeProgress) * duration).toLong(),
            currentMs = pos,
            modifier = Modifier.align(Alignment.TopStart)
        )
    }
}

@Composable
fun TransportRow(s: PlaybackUiState, p: PlayerController) {
    val haptics = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val npStyle = com.pulse.player.ui.theme.LocalNowPlayingStyle.current
    val playShape = when (npStyle.playButtonShape) {
        com.pulse.player.data.settings.NpPlayButtonShape.CIRCLE -> CircleShape
        com.pulse.player.data.settings.NpPlayButtonShape.SQUIRCLE -> androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
        com.pulse.player.data.settings.NpPlayButtonShape.ROUNDED_SQUARE -> androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
        com.pulse.player.data.settings.NpPlayButtonShape.CAPSULE -> androidx.compose.foundation.shape.RoundedCornerShape(50)
    }
    val playWidth = if (npStyle.playButtonShape == com.pulse.player.data.settings.NpPlayButtonShape.CAPSULE) 96.dp else 76.dp
    val playInteraction = remember { MutableInteractionSource() }
    val isPlayPressed by playInteraction.collectIsPressedAsState()
    val playScale by animateFloatAsState(
        targetValue = if (isPlayPressed && !reducedMotion) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "transport_play_scale"
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                p.toggleShuffle()
            },
            modifier = Modifier
                .size(48.dp)
                .testTag("transport_shuffle_button")
                .semantics { stateDescription = if (s.shuffle) "Shuffle on" else "Shuffle off" }
        ) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = "Shuffle",
                tint = if (s.shuffle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                p.previous()
            },
            modifier = Modifier.size(56.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(36.dp)
            )
        }
        FilledIconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                p.togglePlay()
            },
            interactionSource = playInteraction,
            shape = playShape,
            modifier = Modifier
                .size(width = playWidth, height = 76.dp)
                .graphicsLayer {
                    scaleX = playScale
                    scaleY = playScale
                }
                .testTag("transport_play_pause_button")
                .semantics { stateDescription = if (s.isPlaying) "Playing" else "Paused" },
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            AnimatedContent(
                targetState = s.isPlaying,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        (scaleIn(tween(160)) + fadeIn(tween(160))) togetherWith (scaleOut(tween(140)) + fadeOut(tween(140)))
                    }
                },
                label = "main_play"
            ) { playing ->
                Icon(
                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playing) "Pause" else "Play",
                    modifier = Modifier.size(40.dp)
                )
            }
        }
        IconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                p.next()
            },
            modifier = Modifier.size(56.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Next",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(36.dp)
            )
        }
        IconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                p.cycleRepeat()
            },
            modifier = Modifier
                .size(48.dp)
                .testTag("transport_repeat_button")
                .semantics {
                    stateDescription = when (s.repeat) {
                        Player.REPEAT_MODE_ONE -> "Repeat one"
                        Player.REPEAT_MODE_ALL -> "Repeat all"
                        else -> "Repeat off"
                    }
                }
        ) {
            Icon(
                imageVector = if (s.repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = "Repeat mode",
                tint = if (s.repeat != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
