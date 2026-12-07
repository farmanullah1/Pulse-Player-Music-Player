package com.pulse.player.ui.theme.pixel

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.pulse.player.playback.PlaybackUiState
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.components.PlaybackErrorBanner
import com.pulse.player.ui.components.WavyMusicSlider
import com.pulse.player.ui.components.formatDurationLabel
import com.pulse.player.ui.components.formatSeekAccessibilityDescription
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.screens.FloatingSeekTooltip
import com.pulse.player.ui.theme.LocalDarkTheme
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.Pulse
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel

/**
 * Pixel Expressive Player Layout adapted from PixelPlayer.
 * Features Material 3 squiggly wavy slider, expressive pill controls, and dynamic album card.
 */
@Composable
fun PixelPlayerLayout(
    s: PlaybackUiState,
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val fav by vm.isFavorite(s.mediaId).collectAsStateWithLifecycle(false)
    val pos by vm.player.position.collectAsStateWithLifecycle()
    val canSeek = s.canScrub
    val isDark = LocalDarkTheme.current

    var dragFrac by remember(s.mediaId) { mutableStateOf<Float?>(null) }
    LaunchedEffect(canSeek) {
        if (!canSeek) dragFrac = null
    }
    val frac = if (s.durationMs > 0L) (pos.toFloat() / s.durationMs).coerceIn(0f, 1f) else 0f
    val displayFrac = if (canSeek) (dragFrac ?: frac) else 0f
    val displayPosMs = if (s.durationMs > 0L) (displayFrac * s.durationMs).toLong() else 0L
    val a11yDesc = remember(displayPosMs, s.durationMs) {
        formatSeekAccessibilityDescription(displayPosMs, s.durationMs)
    }
    val bgColors = if (isDark) {
        listOf(Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF020617))
    } else {
        listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surface
        )
    }

    val abStartFrac = s.abLoopStartMs?.takeIf { s.durationMs > 0L }?.let { (it.toFloat() / s.durationMs).coerceIn(0f, 1f) }
    val abEndFrac = s.abLoopEndMs?.takeIf { s.durationMs > 0L }?.let { (it.toFloat() / s.durationMs).coerceIn(0f, 1f) }
    val audioEffectsActive = s.speed != 1f || s.pitchSemitones != 0f || s.abLoopStartMs != null || s.abLoopEndMs != null

    val reducedMotion = LocalReducedMotion.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(bgColors))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isWide = maxWidth >= 680.dp
        val compactHeight = maxHeight < 640.dp
        val artFraction = when {
            maxHeight < 560.dp -> 0.46f
            maxHeight < 680.dp -> 0.65f
            else -> 0.82f
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .let { if (compactHeight && !isWide) it.verticalScroll(rememberScrollState()) else it }
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth().height(56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Back", tint = MaterialTheme.colorScheme.onSurface)
                }
                Text(
                    text = "Pixel Expressive",
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = vm::openTrackOptions, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.MoreVert, "More", tint = MaterialTheme.colorScheme.onSurface)
                }
            }

            Spacer(Modifier.height(if (compactHeight) 6.dp else 12.dp))

            val artworkBlock: @Composable (Modifier) -> Unit = { artMod ->
                Card(
                    modifier = artMod
                        .aspectRatio(1f)
                        .shadow(24.dp, RoundedCornerShape(32.dp)),
                    shape = RoundedCornerShape(32.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    BoxWithConstraints(Modifier.fillMaxSize(), Alignment.Center) {
                        Artwork(uri = s.artworkUri, size = minOf(maxWidth, maxHeight), radius = 32.dp, px = 512)
                    }
                }
            }

            val controlsBlock: @Composable (Modifier) -> Unit = { ctrlMod ->
                Column(
                    modifier = ctrlMod,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Song Title & Artist
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = s.title.ifBlank { "Unknown Title" },
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = if (reducedMotion) Modifier else Modifier.basicMarquee()
                            )
                            Text(
                                text = s.artist.ifBlank { "Unknown Artist" },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { s.mediaId?.let { vm.toggleFavorite(it) } },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (fav) Pulse.Orange else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    s.trackError?.let { err ->
                        PlaybackErrorBanner(
                            error = err,
                            onRetry = vm.player::retry,
                            onSkip = vm.player::skip,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Expressive Wavy Slider with floating tooltip & buffered progress
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = a11yDesc }
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            WavyMusicSlider(
                                value = displayFrac,
                                onValueChange = { targetFrac ->
                                    if (canSeek) dragFrac = targetFrac.coerceIn(0f, 1f)
                                },
                                onValueChangeFinished = {
                                    val target = dragFrac
                                    dragFrac = null
                                    if (canSeek && target != null) {
                                        vm.player.seekTo((target * s.durationMs).toLong())
                                    }
                                },
                                enabled = canSeek,
                                isPlaying = s.isPlaying,
                                trackKey = s.mediaId ?: "default",
                                bufferedValue = s.bufferedFraction,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                bufferedTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.34f),
                                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                                thumbColor = MaterialTheme.colorScheme.primary,
                                abStartFraction = abStartFrac,
                                abEndFraction = abEndFrac
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (s.durationMs > 0L) formatTime(displayPosMs) else "--:--",
                                    style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                                    fontWeight = if (dragFrac != null && canSeek) FontWeight.Bold else FontWeight.Normal,
                                    color = if (dragFrac != null && canSeek) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatDurationLabel(s.durationMs),
                                    style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        FloatingSeekTooltip(
                            visible = dragFrac != null && canSeek,
                            fraction = displayFrac,
                            targetMs = displayPosMs,
                            currentMs = pos,
                            modifier = Modifier.align(Alignment.TopStart)
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Expressive Primary Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = vm::toggleShuffle, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.Rounded.Shuffle,
                                "Shuffle",
                                tint = if (s.shuffle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = vm.player::previous, modifier = Modifier.size(52.dp)) {
                            Icon(Icons.Rounded.SkipPrevious, "Previous", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(36.dp))
                        }

                        // Center Play/Pause 76dp button
                        FilledIconButton(
                            onClick = vm.player::togglePlay,
                            modifier = Modifier.size(76.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = CircleShape
                        ) {
                            Icon(
                                imageVector = if (s.playWhenReady) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (s.playWhenReady) "Pause" else "Play",
                                modifier = Modifier.size(40.dp)
                            )
                        }

                        IconButton(onClick = vm.player::next, modifier = Modifier.size(52.dp)) {
                            Icon(Icons.Rounded.SkipNext, "Next", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(36.dp))
                        }
                        IconButton(onClick = vm::cycleRepeat, modifier = Modifier.size(48.dp)) {
                            Icon(
                                if (s.repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                "Repeat",
                                tint = if (s.repeat != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!isWide) {
                        if (compactHeight) {
                            Spacer(Modifier.height(16.dp))
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    } else {
                        Spacer(Modifier.height(20.dp))
                    }

                    // Bottom Queue & Audio/Loop Quick Triggers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                                .clickable { vm.openQueue() }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Queue", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    if (audioEffectsActive) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                )
                                .clickable { vm.openAudioControls() }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Speed,
                                    null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (audioEffectsActive) "Audio Active" else "Speed / A-B",
                                    color = if (audioEffectsActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally)
                ) {
                    Box(
                        modifier = Modifier.weight(0.45f),
                        contentAlignment = Alignment.Center
                    ) {
                        artworkBlock(Modifier.fillMaxWidth().widthIn(max = 300.dp))
                    }
                    controlsBlock(
                        Modifier
                            .weight(0.55f)
                            .widthIn(max = 520.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
            } else {
                artworkBlock(Modifier.fillMaxWidth(artFraction).widthIn(max = 320.dp))
                Spacer(Modifier.height(if (compactHeight) 16.dp else 28.dp))
                controlsBlock(
                    Modifier
                        .then(if (compactHeight) Modifier else Modifier.weight(1f))
                        .fillMaxWidth()
                        .widthIn(max = 540.dp)
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

