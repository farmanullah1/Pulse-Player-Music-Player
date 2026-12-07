package com.pulse.player.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.pulse.player.playback.PlaybackUiState
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.components.formatDurationLabel
import com.pulse.player.ui.components.formatSeekAccessibilityDescription
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.Pulse
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.StateFlow

@Composable
fun DrivingModeOverlay(vm: MainViewModel) {
    var backProgress by remember { mutableFloatStateOf(0f) }
    PredictiveBackHandler { progressFlow ->
        try {
            progressFlow.collect { backProgress = it.progress }
            backProgress = 0f
            vm.closeDrivingMode()
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    val ps by vm.player.state.collectAsStateWithLifecycle()
    val isFavorite by vm.isCurrentFavorite.collectAsStateWithLifecycle()
    val keepScreenOn by vm.drivingKeepScreenOn.collectAsStateWithLifecycle()
    val reducedMotion = LocalReducedMotion.current
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current

    DisposableEffect(keepScreenOn, ctx) {
        val activity = ctx.findActivity()
        val window = activity?.window
        if (keepScreenOn && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (keepScreenOn && window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val scale = 1f - backProgress * 0.08f
                scaleX = scale
                scaleY = scale
                alpha = 1f - backProgress * 0.16f
            }
            .clip(RoundedCornerShape((backProgress * 28f).dp))
            .testTag("driving_mode_overlay"),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
            val isWide = maxWidth >= 600.dp
            val isCompactHeight = maxHeight < 640.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .let { if (isCompactHeight) it.verticalScroll(rememberScrollState()) else it },
                verticalArrangement = if (isCompactHeight) Arrangement.spacedBy(16.dp) else Arrangement.SpaceBetween
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "DRIVING MODE",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    FilledTonalIconButton(
                        onClick = { vm.closeDrivingMode() },
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("driving_mode_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Exit Driving Mode",
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                // Track Info & Artwork
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Artwork(
                            uri = ps.artworkUri,
                            size = 164.dp,
                            radius = 24.dp,
                            px = 384
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = ps.title.ifBlank { "No track playing" },
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = if (reducedMotion) Modifier else Modifier.basicMarquee()
                            )
                            Text(
                                text = ps.artist.ifBlank { "Unknown artist" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ps.album.isNotBlank()) {
                                Text(
                                    text = ps.album,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Artwork(
                            uri = ps.artworkUri,
                            size = 190.dp,
                            radius = 28.dp,
                            px = 512
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = ps.title.ifBlank { "No track playing" },
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = ps.artist.ifBlank { "Unknown artist" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // High-contrast progress bar (active + buffered) + timestamps
                DrivingModeProgressSection(
                    ps = ps,
                    posFlow = vm.player.position
                )

                // Oversized high-contrast controls (>= 72.dp targets)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            vm.player.previous()
                        },
                        modifier = Modifier
                            .size(84.dp)
                            .testTag("driving_previous_button"),
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous track",
                            modifier = Modifier.size(46.dp)
                        )
                    }

                    FilledIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            vm.player.togglePlay()
                        },
                        modifier = Modifier
                            .size(104.dp)
                            .testTag("driving_play_pause_button"),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = if (ps.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (ps.isPlaying) "Pause" else "Play",
                            modifier = Modifier.size(56.dp)
                        )
                    }

                    FilledTonalIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            vm.player.next()
                        },
                        modifier = Modifier
                            .size(84.dp)
                            .testTag("driving_next_button"),
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next track",
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }

                // Quick secondary large buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            vm.toggleFavoriteCurrent()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .testTag("driving_favorite_button"),
                        shape = RoundedCornerShape(22.dp),
                        color = if (isFavorite) Pulse.Coral.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (isFavorite) Pulse.Coral.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isFavorite) "Remove from favourites" else "Add to favourites",
                                tint = if (isFavorite) Pulse.Coral else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (isFavorite) "Favourited" else "Favourite",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = { vm.openQueue() },
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .testTag("driving_queue_button"),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = "Open play queue",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Queue (${ps.queueSize})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrivingModeProgressSection(
    ps: PlaybackUiState,
    posFlow: StateFlow<Long>
) {
    val position by posFlow.collectAsStateWithLifecycle()
    val progress = if (ps.durationMs > 0L) {
        (position.toFloat() / ps.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val a11yDescription = remember(position, ps.durationMs) {
        formatSeekAccessibilityDescription(position, ps.durationMs)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = a11yDescription },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val primaryCol = MaterialTheme.colorScheme.primary
        val bufferedCol = primaryCol.copy(alpha = 0.35f)
        val trackCol = MaterialTheme.colorScheme.surfaceContainerHighest
        val bufferedFrac = if (ps.bufferedFraction.isFinite()) ps.bufferedFraction.coerceIn(0f, 1f) else 0f
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        ) {
            if (size.width <= 1f || size.height <= 1f) return@Canvas
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = trackCol,
                size = size,
                cornerRadius = radius
            )
            val bufW = (size.width * maxOf(progress, bufferedFrac)).coerceIn(0f, size.width)
            if (bufW > 0f && ps.durationMs > 0L) {
                drawRoundRect(
                    color = bufferedCol,
                    topLeft = Offset.Zero,
                    size = Size(bufW, size.height),
                    cornerRadius = radius
                )
            }
            val actW = (size.width * progress).coerceIn(0f, size.width)
            if (actW > 0f) {
                drawRoundRect(
                    color = primaryCol,
                    topLeft = Offset.Zero,
                    size = Size(actW, size.height),
                    cornerRadius = radius
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (ps.durationMs > 0L) formatTime(position) else "--:--",
                style = MaterialTheme.typography.titleMedium.merge(TabularMono),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = formatDurationLabel(ps.durationMs),
                style = MaterialTheme.typography.titleMedium.merge(TabularMono),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
