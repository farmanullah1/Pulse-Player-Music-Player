package com.pulse.player.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.ui.text.style.TextAlign
import com.pulse.player.data.lyrics.Lrc
import com.pulse.player.playback.PlaybackUiState
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.components.formatDurationLabel
import com.pulse.player.ui.components.formatSeekAccessibilityDescription
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.LocalSeekStepSeconds
import com.pulse.player.ui.theme.Pulse
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.MainViewModel
import com.pulse.player.ui.viewmodel.ResolvedLyrics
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
    val seekStepSeconds = LocalSeekStepSeconds.current
    val ctx = LocalContext.current
    val pulseHaptics = rememberPulseHaptics()
    var oledDimEnabled by remember { mutableStateOf(false) }

    val bgColor = if (oledDimEnabled) Color.Black else MaterialTheme.colorScheme.background
    val onBgColor = if (oledDimEnabled) Color(0xFFD8D0C4) else MaterialTheme.colorScheme.onBackground
    val secondaryInk = if (oledDimEnabled) Color(0xFF9C9488) else MaterialTheme.colorScheme.onSurfaceVariant
    val accentColor = if (oledDimEnabled) Color(0xFFF5A623) else MaterialTheme.colorScheme.primary
    val onAccentColor = if (oledDimEnabled) Color.Black else MaterialTheme.colorScheme.onPrimary
    val tileContainer = if (oledDimEnabled) Color(0xFF14120E) else MaterialTheme.colorScheme.surfaceContainerHigh
    val tileBorder = if (oledDimEnabled) Color(0xFF3A3022) else MaterialTheme.colorScheme.outlineVariant
    val sleepActive = ps.sleepRemainingMs > 0L || ps.sleepEndOfTrack || ps.sleepRemainingTracks > 0 || ps.sleepEndOfQueue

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
        color = bgColor,
        contentColor = onBgColor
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (oledDimEnabled) Color(0xFF1C160C) else MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DirectionsCar,
                                    contentDescription = null,
                                    tint = if (oledDimEnabled) accentColor else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (oledDimEnabled) "OLED NIGHT" else "DRIVING",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (oledDimEnabled) accentColor else MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        val sleepLabel = when {
                            ps.sleepRemainingMs > 0L -> formatTime(ps.sleepRemainingMs)
                            ps.sleepEndOfTrack -> "1 track"
                            ps.sleepRemainingTracks > 1 -> "${ps.sleepRemainingTracks} tracks"
                            ps.sleepEndOfQueue -> "Queue end"
                            else -> "Sleep"
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (sleepActive) accentColor.copy(alpha = if (oledDimEnabled) 0.16f else 0.18f) else tileContainer,
                            border = BorderStroke(1.dp, if (sleepActive) accentColor.copy(alpha = 0.55f) else tileBorder),
                            onClick = { vm.openSleepSheet() },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("driving_sleep_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Bedtime,
                                    contentDescription = if (sleepActive) "Sleep timer active" else "Set sleep timer",
                                    tint = if (sleepActive) accentColor else secondaryInk,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = sleepLabel,
                                    style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                                    fontWeight = FontWeight.Bold,
                                    color = onBgColor,
                                    maxLines = 1
                                )
                            }
                        }
                        if (ps.sleepRemainingMs > 0L) {
                            Surface(
                                shape = CircleShape,
                                color = tileContainer,
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                                onClick = {
                                    pulseHaptics.tick()
                                    vm.player.extendSleep(5)
                                    vm.snackbarMessage.value = "Sleep timer extended +5 min"
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("driving_sleep_extend_pill")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+5m",
                                        style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = accentColor
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                pulseHaptics.tick()
                                oledDimEnabled = !oledDimEnabled
                            },
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("driving_oled_dim_toggle"),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (oledDimEnabled) accentColor.copy(alpha = 0.2f) else tileContainer,
                                contentColor = if (oledDimEnabled) accentColor else onBgColor
                            )
                        ) {
                            Icon(
                                imageVector = if (oledDimEnabled) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (oledDimEnabled) "Disable OLED night dim" else "Enable OLED night dim",
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        FilledTonalIconButton(
                            onClick = { vm.closeDrivingMode() },
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("driving_mode_close_button"),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = tileContainer,
                                contentColor = onBgColor
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Exit Driving Mode",
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                // Track Info & Artwork
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Box(Modifier.alpha(if (oledDimEnabled) 0.58f else 1f)) {
                            Artwork(
                                uri = ps.artworkUri,
                                size = 164.dp,
                                radius = 24.dp,
                                px = 384
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = ps.title.ifBlank { "No track playing" },
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = onBgColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = if (reducedMotion) Modifier else Modifier.basicMarquee()
                            )
                            Text(
                                text = ps.artist.ifBlank { "Unknown artist" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = secondaryInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ps.album.isNotBlank()) {
                                Text(
                                    text = ps.album,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = secondaryInk.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            DrivingModeLyricBanner(
                                vm = vm,
                                mediaId = ps.mediaId,
                                accentColor = accentColor,
                                containerColor = tileContainer,
                                borderColor = tileBorder,
                                reducedMotion = reducedMotion,
                                centered = false
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(Modifier.alpha(if (oledDimEnabled) 0.58f else 1f)) {
                            Artwork(
                                uri = ps.artworkUri,
                                size = 190.dp,
                                radius = 28.dp,
                                px = 512
                            )
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = ps.title.ifBlank { "No track playing" },
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = onBgColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = ps.artist.ifBlank { "Unknown artist" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = secondaryInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            DrivingModeLyricBanner(
                                vm = vm,
                                mediaId = ps.mediaId,
                                accentColor = accentColor,
                                containerColor = tileContainer,
                                borderColor = tileBorder,
                                reducedMotion = reducedMotion,
                                centered = true
                            )
                        }
                    }
                }

                // High-contrast progress bar (active + buffered) + timestamps
                DrivingModeProgressSection(
                    ps = ps,
                    posFlow = vm.player.position,
                    primaryCol = accentColor,
                    trackCol = if (oledDimEnabled) Color(0xFF211C16) else MaterialTheme.colorScheme.surfaceContainerHighest,
                    textPrimary = onBgColor,
                    textSecondary = secondaryInk
                )

                // Oversized high-contrast controls + quick skip ±step
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                pulseHaptics.confirm()
                                vm.player.previous()
                            },
                            modifier = Modifier
                                .size(80.dp)
                                .testTag("driving_previous_button"),
                            shape = RoundedCornerShape(26.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = tileContainer,
                                contentColor = onBgColor
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous track",
                                modifier = Modifier.size(44.dp)
                            )
                        }

                        FilledIconButton(
                            onClick = {
                                pulseHaptics.confirm()
                                vm.player.togglePlay()
                            },
                            modifier = Modifier
                                .size(104.dp)
                                .testTag("driving_play_pause_button"),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = accentColor,
                                contentColor = onAccentColor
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
                                pulseHaptics.confirm()
                                vm.player.next()
                            },
                            modifier = Modifier
                                .size(80.dp)
                                .testTag("driving_next_button"),
                            shape = RoundedCornerShape(26.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = tileContainer,
                                contentColor = onBgColor
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Next track",
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            onClick = {
                                pulseHaptics.tick()
                                vm.player.skipBy(-seekStepSeconds * 1000L)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .testTag("driving_skip_back_button"),
                            shape = RoundedCornerShape(18.dp),
                            color = tileContainer,
                            border = BorderStroke(1.dp, tileBorder)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Replay10, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("-${seekStepSeconds}s", style = MaterialTheme.typography.titleMedium.merge(TabularMono), fontWeight = FontWeight.Bold, color = onBgColor)
                            }
                        }

                        Surface(
                            onClick = {
                                pulseHaptics.tick()
                                vm.player.skipBy(seekStepSeconds * 1000L)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .testTag("driving_skip_fwd_button"),
                            shape = RoundedCornerShape(18.dp),
                            color = tileContainer,
                            border = BorderStroke(1.dp, tileBorder)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("+${seekStepSeconds}s", style = MaterialTheme.typography.titleMedium.merge(TabularMono), fontWeight = FontWeight.Bold, color = onBgColor)
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Rounded.Forward10, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }

                // Quick secondary large buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        onClick = {
                            pulseHaptics.tick()
                            vm.toggleFavoriteCurrent()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .testTag("driving_favorite_button"),
                        shape = RoundedCornerShape(22.dp),
                        color = if (isFavorite) Pulse.Coral.copy(alpha = if (oledDimEnabled) 0.14f else 0.18f) else tileContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isFavorite) Pulse.Coral.copy(alpha = 0.6f) else tileBorder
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
                                tint = if (isFavorite) Pulse.Coral else onBgColor,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (isFavorite) "Favourited" else "Favourite",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = onBgColor,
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
                        color = tileContainer,
                        border = BorderStroke(1.dp, tileBorder)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = "Open play queue",
                                tint = accentColor,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Queue (${ps.queueSize})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = onBgColor,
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
    posFlow: StateFlow<Long>,
    primaryCol: Color,
    trackCol: Color,
    textPrimary: Color,
    textSecondary: Color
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
        val bufferedCol = primaryCol.copy(alpha = 0.35f)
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
                color = textPrimary
            )
            Text(
                text = formatDurationLabel(ps.durationMs),
                style = MaterialTheme.typography.titleMedium.merge(TabularMono),
                fontWeight = FontWeight.Bold,
                color = textSecondary
            )
        }
    }
}

@Composable
private fun DrivingModeLyricBanner(
    vm: MainViewModel,
    mediaId: String?,
    accentColor: Color,
    containerColor: Color,
    borderColor: Color,
    reducedMotion: Boolean,
    centered: Boolean
) {
    val trackFlow = remember(mediaId) { vm.observeTrackById(mediaId) }
    val currentTrack by trackFlow.collectAsStateWithLifecycle(initialValue = null)
    val lyricsFlow = remember(mediaId, currentTrack?.dataPath) {
        vm.observeResolvedLyrics(mediaId, currentTrack?.dataPath)
    }
    val resolved by lyricsFlow.collectAsStateWithLifecycle(initialValue = ResolvedLyrics())
    if (!resolved.isSynced || resolved.lines.isEmpty()) return

    val positionMs by vm.player.position.collectAsStateWithLifecycle()
    val activeIdx = remember(resolved.lines, positionMs) {
        Lrc.activeIndex(resolved.lines, positionMs)
    }
    val activeLine = if (activeIdx in resolved.lines.indices) resolved.lines[activeIdx].text.trim() else ""
    if (activeLine.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.7f)),
        modifier = Modifier
            .padding(top = 6.dp)
            .let { if (centered) it.fillMaxWidth() else it }
            .testTag("driving_live_lyric")
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = if (centered) Alignment.Center else Alignment.CenterStart
        ) {
            if (reducedMotion) {
                Text(
                    text = activeLine,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = if (centered) TextAlign.Center else TextAlign.Start
                )
            } else {
                AnimatedContent(
                    targetState = activeLine,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "driving_lyric_line"
                ) { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = if (centered) TextAlign.Center else TextAlign.Start
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

