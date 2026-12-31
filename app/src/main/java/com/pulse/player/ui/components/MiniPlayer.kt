package com.pulse.player.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.MiniPlayerExtraAction
import com.pulse.player.data.settings.MiniPlayerProgressPos
import com.pulse.player.data.settings.MiniPlayerStyle
import com.pulse.player.data.settings.VisualMotionPolicy
import com.pulse.player.playback.PlaybackUiState
import com.pulse.player.playback.SpectrumBus
import com.pulse.player.playback.SpectrumEnergyMath
import com.pulse.player.ui.theme.LocalAnimationIntensity
import com.pulse.player.ui.theme.LocalPowerSaveMode
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.Pulse
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun MiniPlayer(
    s: PlaybackUiState,
    pos: StateFlow<Long>,
    onToggle: () -> Unit,
    onQueue: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
    onNext: (() -> Unit)? = null,
    onPrevious: (() -> Unit)? = null,
    artworkAccent: Color = MaterialTheme.colorScheme.primary,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    partyMode: Boolean = false,
    style: MiniPlayerStyle = MiniPlayerStyle.FLOATING_PILL,
    progressPos: MiniPlayerProgressPos = MiniPlayerProgressPos.BOTTOM,
    extraAction: MiniPlayerExtraAction = MiniPlayerExtraAction.AUTO,
    artworkSpin: Boolean = true,
    rating: Int = 0
) {
    val rot = remember { Animatable(0f) }
    val reduced = LocalReducedMotion.current
    val powerSaveMode = LocalPowerSaveMode.current
    val animationIntensity = LocalAnimationIntensity.current
    val durationScale = VisualMotionPolicy.durationScaleForIntensity(animationIntensity, reduced, powerSaveMode)
    val partyActive = VisualMotionPolicy.isPartyModeActive(
        partyModeEnabled = partyMode,
        isPlaying = s.isPlaying,
        reducedMotion = reduced,
        powerSaveMode = powerSaveMode,
        animationIntensity = animationIntensity
    )
    val haptic = LocalHapticFeedback.current
    var dragDx by remember { mutableFloatStateOf(0f) }
    var dragDy by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(s.isPlaying, durationScale, artworkSpin) {
        if (s.isPlaying && artworkSpin && durationScale > 0.01f) {
            val spinMs = (8000f * durationScale).roundToInt().coerceAtLeast(32)
            while (true) rot.animateTo(rot.value + 360f, tween(spinMs, easing = LinearEasing))
        }
    }

    DisposableEffect(partyActive) {
        if (partyActive) {
            SpectrumBus.registerObserver()
        }
        onDispose {
            if (partyActive) {
                SpectrumBus.unregisterObserver()
            }
        }
    }
    val spectrumBands by SpectrumBus.bands.collectAsStateWithLifecycle()
    val partyEnergy = if (partyActive) SpectrumEnergyMath.overallEnergy(spectrumBands) else 0f
    val breathePhase = rememberPartyBreathePhase(
        active = partyActive,
        durationMs = (1500f * durationScale.coerceAtLeast(1f)).roundToInt().coerceAtLeast(32)
    )

    val targetTint = if (s.artworkUri.isNullOrBlank()) {
        MaterialTheme.colorScheme.primary
    } else {
        artworkAccent
    }
    val effectiveTint by animateColorAsState(
        targetValue = targetTint,
        animationSpec = tween(if (reduced) 0 else 420),
        label = "mini_player_tint"
    )
    val secondaryGlow = MaterialTheme.colorScheme.secondary
    val tertiaryGlow = MaterialTheme.colorScheme.tertiary
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val errorColor = MaterialTheme.colorScheme.error
    val frostedStyle = com.pulse.player.ui.theme.LocalFrostedStyle.current
    val artPalette = com.pulse.player.ui.theme.LocalArtworkPalette.current
    val glassChrome = frostedStyle.chromeGlassEnabled
    val containerColor = if (glassChrome) {
        lerp(surfaceHigh, artPalette.primary, 0.16f).copy(alpha = (0.34f + frostedStyle.tintAlpha * 0.65f).coerceIn(0.36f, 0.68f))
    } else {
        lerp(surfaceHigh, effectiveTint, 0.11f)
    }
    val borderBrush = if (s.trackError != null) {
        remember(errorColor) {
            Brush.verticalGradient(
                listOf(
                    errorColor.copy(alpha = 0.72f),
                    errorColor.copy(alpha = 0.32f)
                )
            )
        }
    } else if (glassChrome) {
        remember(artPalette.primary, artPalette.secondary) {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.38f),
                    artPalette.primary.copy(alpha = 0.30f),
                    artPalette.secondary.copy(alpha = 0.22f)
                )
            )
        }
    } else {
        glassBorderBrush(accent = effectiveTint, accentWeight = 0.24f)
    }
    val surfaceGradient = remember(effectiveTint, secondaryGlow, glassChrome) {
        Brush.horizontalGradient(
            listOf(
                effectiveTint.copy(alpha = if (glassChrome) 0.18f else 0.11f),
                if (glassChrome) Color.White.copy(alpha = 0.06f) else Color.Transparent,
                secondaryGlow.copy(alpha = if (glassChrome) 0.12f else 0.06f)
            )
        )
    }
    val playInteraction = remember { MutableInteractionSource() }
    val isPlayPressed by playInteraction.collectIsPressedAsState()
    val playScale by animateFloatAsState(
        targetValue = if (isPlayPressed && !reduced) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "mini_play_scale"
    )

    val isDocked = style == MiniPlayerStyle.DOCKED_BAR
    val cornerDp = if (isDocked) 0.dp else 22.dp
    val containerShape = remember(cornerDp) { RoundedCornerShape(cornerDp) }
    val dockedDividerColor = outlineVariant.copy(alpha = 0.45f)

    Surface(
        modifier = modifier
            .padding(horizontal = if (isDocked) 0.dp else 12.dp)
            .fillMaxWidth()
            .height(if (isDocked) 64.dp else 68.dp)
            .graphicsLayer {
                translationX = (dragDx * 0.35f).coerceIn(-44f, 44f)
                translationY = (dragDy * 0.25f).coerceIn(-24f, 20f)
            }
            .testTag("mini_player_bar")
            .pointerInput(s.mediaId, onNext, onPrevious, onExpand, onQueue) {
                detectDragGestures(
                    onDragStart = {
                        dragDx = 0f
                        dragDy = 0f
                    },
                    onDragEnd = {
                        if (abs(dragDy) > abs(dragDx) && dragDy < -56f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onExpand()
                        } else if (abs(dragDy) > abs(dragDx) && dragDy > 56f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onQueue()
                        } else if (abs(dragDx) >= abs(dragDy)) {
                            if (dragDx < -70f && onNext != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onNext()
                            } else if (dragDx > 70f && onPrevious != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onPrevious()
                            }
                        }
                        dragDx = 0f
                        dragDy = 0f
                    },
                    onDragCancel = {
                        dragDx = 0f
                        dragDy = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragDx += dragAmount.x
                        dragDy += dragAmount.y
                    }
                )
            }
            .clickable(onClick = onExpand),
        shape = containerShape,
        color = containerColor,
        border = if (isDocked) null else BorderStroke(0.9.dp, borderBrush),
        tonalElevation = if (isDocked) 0.dp else 2.dp,
        shadowElevation = if (isDocked) 0.dp else 3.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .subtleFilmGrain(alpha = 0.08f)
                .glassTopSheen(strength = if (isDocked) 0.45f else 0.75f)
                .background(surfaceGradient)
                .drawWithCache {
                    val lineStroke = 1.dp.toPx()
                    onDrawWithContent {
                        drawContent()
                        if (isDocked) {
                            drawLine(
                                color = dockedDividerColor,
                                start = Offset(0f, lineStroke / 2f),
                                end = Offset(size.width, lineStroke / 2f),
                                strokeWidth = lineStroke
                            )
                        }
                    }
                }
        ) {
            val showInlineQueue = when (extraAction) {
                MiniPlayerExtraAction.AUTO -> maxWidth >= 372.dp
                MiniPlayerExtraAction.QUEUE -> true
                else -> false
            }
            val showInlineFavorite = when (extraAction) {
                MiniPlayerExtraAction.AUTO -> maxWidth >= 328.dp
                MiniPlayerExtraAction.FAVORITE -> true
                else -> false
            }
            val showInlineNext = when (extraAction) {
                MiniPlayerExtraAction.AUTO -> onNext != null
                MiniPlayerExtraAction.NEXT -> onNext != null
                else -> false
            }
            Box(modifier = Modifier.fillMaxSize()) {
                if (partyActive && s.trackError == null) {
                    val glowStrength = (0.30f + breathePhase * 0.26f + partyEnergy * 0.44f).coerceIn(0.25f, 0.95f)
                    val baseBorderBrush = remember(effectiveTint, secondaryGlow, tertiaryGlow) {
                        Brush.horizontalGradient(
                            colors = listOf(effectiveTint, secondaryGlow, tertiaryGlow, effectiveTint)
                        )
                    }
                    val baseWashBrush = remember(effectiveTint, tertiaryGlow) {
                        Brush.verticalGradient(
                            colors = listOf(
                                effectiveTint.copy(alpha = 0.20f),
                                Color.Transparent,
                                tertiaryGlow.copy(alpha = 0.15f)
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val cornerPx = cornerDp.toPx()
                                val radius = CornerRadius(cornerPx, cornerPx)
                                val minStroke = 1.6.dp.toPx()
                                val maxExtraStroke = 2.2.dp.toPx()
                                onDrawBehind {
                                    if (size.width <= 1f || size.height <= 1f) return@onDrawBehind
                                    val strokePx = minStroke + glowStrength * maxExtraStroke
                                    drawRoundRect(
                                        brush = baseBorderBrush,
                                        alpha = glowStrength,
                                        topLeft = Offset(strokePx / 2f, strokePx / 2f),
                                        size = Size(
                                            (size.width - strokePx).coerceAtLeast(1f),
                                            (size.height - strokePx).coerceAtLeast(1f)
                                        ),
                                        cornerRadius = radius,
                                        style = Stroke(width = strokePx)
                                    )
                                    drawRect(
                                        brush = baseWashBrush,
                                        alpha = glowStrength
                                    )
                                }
                            }
                    )
                }
                if (abs(dragDx) > 22f && abs(dragDx) > abs(dragDy)) {
                    Icon(
                        imageVector = if (dragDx < 0f) Icons.Rounded.SkipNext else Icons.Rounded.SkipPrevious,
                        contentDescription = null,
                        tint = effectiveTint.copy(alpha = (abs(dragDx) / 90f).coerceIn(0.25f, 0.9f)),
                        modifier = Modifier
                            .align(if (dragDx < 0f) Alignment.CenterEnd else Alignment.CenterStart)
                            .padding(horizontal = 10.dp)
                            .size(20.dp)
                    )
                } else if (dragDy > 22f && abs(dragDy) > abs(dragDx)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = effectiveTint.copy(alpha = (dragDy / 72f).coerceIn(0.3f, 0.95f)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 4.dp)
                            .size(18.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 10.dp, end = 6.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedContent(
                        targetState = s.mediaId ?: s.title,
                        transitionSpec = {
                            if (reduced) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                (fadeIn(tween(220)) + slideInVertically { it / 5 }) togetherWith
                                    (fadeOut(tween(140)) + slideOutVertically { -it / 5 })
                            }
                        },
                        modifier = Modifier.weight(1f).widthIn(min = 120.dp),
                        label = "mini_track_transition"
                    ) { _ ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Artwork(
                                s.artworkUri,
                                46.dp,
                                Modifier
                                    .graphicsLayer { rotationZ = if (artworkSpin) rot.value else 0f }
                                    .pointerInput(s.mediaId, onToggleFavorite, onExpand) {
                                        detectTapGestures(
                                            onTap = { onExpand() },
                                            onDoubleTap = {
                                                if (onToggleFavorite != null && s.mediaId != null) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onToggleFavorite()
                                                }
                                            }
                                        )
                                    },
                                radius = resolveArtworkRadiusDp(if (artworkSpin) 23.dp else 12.dp, 46.dp),
                                px = 128
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f).widthIn(min = 72.dp)) {
                                Text(
                                    text = s.title.ifBlank { "Nothing playing" },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = if (reduced) Modifier else Modifier.basicMarquee(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (s.trackError != null) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = "Playback error",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = if (s.trackError != null) {
                                            s.trackError.message
                                        } else {
                                            s.artist.ifBlank { "Select a song to start" }
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (s.trackError != null) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (rating > 0 && s.trackError == null) {
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = "Rated $rating stars",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = "$rating",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showInlineFavorite && onToggleFavorite != null && s.mediaId != null) {
                        val favScale = remember { Animatable(1f) }
                        LaunchedEffect(isFavorite) {
                            if (isFavorite && !reduced) {
                                favScale.animateTo(1.32f, spring(Spring.DampingRatioMediumBouncy))
                                favScale.animateTo(1f, spring())
                            }
                        }
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleFavorite()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mini_player_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                                tint = if (isFavorite) Pulse.Coral else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        scaleX = favScale.value
                                        scaleY = favScale.value
                                    }
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggle()
                        },
                        interactionSource = playInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .graphicsLayer {
                                scaleX = playScale
                                scaleY = playScale
                            }
                            .testTag("mini_player_play_pause_button")
                    ) {
                        AnimatedContent(s.isPlaying, label = "pp") { p ->
                            Icon(
                                imageVector = if (p) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (p) "Pause" else "Play",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    if (showInlineNext && onNext != null) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNext()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mini_player_next_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Next track",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    if (showInlineQueue) {
                        IconButton(
                            onClick = onQueue,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mini_player_queue_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = "Open queue",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                if (progressPos != MiniPlayerProgressPos.HIDDEN) {
                    val barColor = if (s.trackError != null) MaterialTheme.colorScheme.error else effectiveTint
                    val barAlign = if (progressPos == MiniPlayerProgressPos.TOP) Alignment.TopCenter else Alignment.BottomCenter
                    MiniPlayerProgressBar(
                        pos = pos,
                        durationMs = s.durationMs,
                        bufferedFraction = s.bufferedFraction,
                        barColor = barColor,
                        secondaryColor = if (s.trackError != null) barColor else secondaryGlow,
                        tertiaryColor = if (s.trackError != null) barColor else tertiaryGlow,
                        bufferedColor = effectiveTint.copy(alpha = 0.36f),
                        trackColor = effectiveTint.copy(alpha = 0.16f),
                        modifier = Modifier
                            .align(barAlign)
                            .padding(horizontal = if (isDocked) 0.dp else 24.dp)
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerProgressBar(
    pos: StateFlow<Long>,
    durationMs: Long,
    bufferedFraction: Float,
    barColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color,
    bufferedColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val positionState = pos.collectAsStateWithLifecycle()
    val progressShape = remember { RoundedCornerShape(2.dp) }
    val fillColors = remember(secondaryColor, barColor, tertiaryColor) {
        listOf(secondaryColor, barColor, tertiaryColor)
    }
    val tipGlowColor = remember(tertiaryColor) { tertiaryColor.copy(alpha = 0.45f) }
    Box(
        modifier = modifier
            .clip(progressShape)
            .drawWithCache {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                val fullWidthBrush = Brush.horizontalGradient(
                    colors = fillColors,
                    startX = 0f,
                    endX = size.width.coerceAtLeast(1f)
                )
                val bufProgress = if (bufferedFraction.isFinite()) bufferedFraction.coerceIn(0f, 1f) else 0f
                val tipRadius = size.height * 1.4f
                val halfH = size.height / 2f
                onDrawBehind {
                    if (size.width <= 1f || size.height <= 1f) return@onDrawBehind
                    val position = positionState.value
                    val rawPlayProgress = if (durationMs > 0L) position / durationMs.toFloat() else 0f
                    val playProgress = if (rawPlayProgress.isFinite()) rawPlayProgress.coerceIn(0f, 1f) else 0f
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = radius
                    )
                    if (durationMs > 0L && bufProgress > playProgress) {
                        drawRoundRect(
                            color = bufferedColor,
                            topLeft = Offset.Zero,
                            size = Size(size.width * bufProgress, size.height),
                            cornerRadius = radius
                        )
                    }
                    if (playProgress > 0f) {
                        val fillW = (size.width * playProgress).coerceAtLeast(1f)
                        drawRoundRect(
                            brush = fullWidthBrush,
                            topLeft = Offset.Zero,
                            size = Size(fillW, size.height),
                            cornerRadius = radius
                        )
                        val tipCenter = Offset(fillW.coerceAtMost(size.width - halfH), halfH)
                        drawCircle(
                            color = tipGlowColor,
                            radius = tipRadius,
                            center = tipCenter
                        )
                    }
                }
            }
    )
}

@Composable
private fun rememberPartyBreathePhase(active: Boolean, durationMs: Int): Float {
    val phase = remember { Animatable(0f) }
    LaunchedEffect(active, durationMs) {
        if (active && durationMs >= 16) {
            phase.snapTo(0f)
            val spec = tween<Float>(durationMs.coerceAtLeast(32), easing = LinearEasing)
            while (true) {
                phase.animateTo(1f, spec)
                phase.animateTo(0f, spec)
            }
        } else {
            phase.snapTo(0f)
        }
    }
    return phase.value
}
