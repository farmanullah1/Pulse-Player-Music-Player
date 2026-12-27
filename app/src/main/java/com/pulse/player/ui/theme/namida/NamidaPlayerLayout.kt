package com.pulse.player.ui.theme.namida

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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Equalizer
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
import com.pulse.player.playback.AudioFx
import com.pulse.player.playback.PlaybackUiState
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.components.AudioSignalPathBadge
import com.pulse.player.ui.components.PlaybackErrorBanner
import com.pulse.player.ui.components.WaveformSeekBar
import com.pulse.player.ui.components.formatDurationLabel
import com.pulse.player.ui.components.formatSeekAccessibilityDescription
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.screens.FloatingSeekTooltip
import com.pulse.player.ui.screens.Screen
import com.pulse.player.ui.theme.LocalDarkTheme
import com.pulse.player.ui.theme.Pulse
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel

/**
 * Namida Waveform & Widescreen Player Layout adapted from Namida.
 * Features Namida amber theme, audio waveform seekbar, audio signal path inspector,
 * and responsive two-column tablet/foldable mode.
 */
@Composable
fun NamidaPlayerLayout(
    s: PlaybackUiState,
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val fav by vm.isFavorite(s.mediaId).collectAsStateWithLifecycle(false)
    val pos by vm.player.position.collectAsStateWithLifecycle()
    val canSeek = s.canScrub
    val currentTrack = vm.tracks.collectAsStateWithLifecycle().value.firstOrNull { it.id == s.mediaId }

    val frac = if (s.durationMs > 0L) (pos.toFloat() / s.durationMs).coerceIn(0f, 1f) else 0f

    val isDark = LocalDarkTheme.current

    val accentColor = if (isDark) Color(0xFFF1D6B6) else Color(0xFF5D4028)
    val onAccentColor = if (isDark) Color(0xFF1E1A17) else Color(0xFFFDFBF8)
    val bgColors = if (isDark) {
        listOf(Color(0xFF382F26), Color(0xFF1E1A17), Color(0xFF0F0D0B))
    } else {
        listOf(Color(0xFFF9F3EA), Color(0xFFF0E6D8), Color(0xFFE7DAC8))
    }

    val abStartFrac = s.abLoopStartMs?.takeIf { s.durationMs > 0L }?.let { (it.toFloat() / s.durationMs).coerceIn(0f, 1f) }
    val abEndFrac = s.abLoopEndMs?.takeIf { s.durationMs > 0L }?.let { (it.toFloat() / s.durationMs).coerceIn(0f, 1f) }
    val audioEffectsActive = s.speed != 1f || s.pitchSemitones != 0f || s.abLoopStartMs != null || s.abLoopEndMs != null

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(bgColors))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isWide = maxWidth >= 600.dp
        val compactHeight = maxHeight < 650.dp
        val artFraction = when {
            maxHeight < 560.dp -> 0.46f
            maxHeight < 680.dp -> 0.64f
            else -> 0.85f
        }
        val portraitArtSize = minOf((maxWidth - 48.dp) * artFraction, 320.dp).coerceAtLeast(160.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .let { if (!isWide && compactHeight) it.verticalScroll(rememberScrollState()) else it }
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth().height(56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Back", tint = accentColor)
                }
                Text(
                    text = "Namida Waveform",
                    modifier = Modifier.weight(1f),
                    color = accentColor.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = vm::openTrackOptions, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.MoreVert, "More", tint = accentColor)
                }
            }

            if (isWide) {
                // Wide Screen Tablet / Foldable Mode (Two Columns)
                Row(
                    modifier = Modifier.fillMaxSize().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Artwork
                    Box(
                        modifier = Modifier.weight(0.45f).fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth(0.9f)
                                .aspectRatio(1f)
                                .shadow(24.dp, RoundedCornerShape(28.dp)),
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.cardColors(containerColor = accentColor.copy(0.08f))
                        ) {
                            BoxWithConstraints(Modifier.fillMaxSize(), Alignment.Center) {
                                Artwork(uri = s.artworkUri, size = minOf(maxWidth, maxHeight), radius = 28.dp, px = 512)
                            }
                        }
                    }

                    // Right: Track info + Waveform + Controls
                    Column(
                        modifier = Modifier
                            .weight(0.55f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center
                    ) {
                        s.trackError?.let { err ->
                            PlaybackErrorBanner(
                                error = err,
                                onRetry = vm.player::retry,
                                onSkip = vm.player::skip,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                        }
                        TrackHeader(s, currentTrack, fav, accentColor) {
                            s.mediaId?.let { vm.toggleFavorite(it) }
                        }
                        Spacer(Modifier.height(24.dp))
                        NamidaWaveformSection(
                            s = s,
                            pos = pos,
                            baseFrac = frac,
                            canSeek = canSeek,
                            accentColor = accentColor,
                            abStartFrac = abStartFrac,
                            abEndFrac = abEndFrac,
                            onSeekMs = vm.player::seekTo
                        )
                        Spacer(Modifier.height(24.dp))
                        PlaybackControls(s, vm, accentColor, onAccentColor)
                        Spacer(Modifier.height(16.dp))
                        NamidaActionPills(
                            accentColor = accentColor,
                            audioEffectsActive = audioEffectsActive,
                            onQueue = vm::openQueue,
                            onAudioControls = vm::openAudioControls,
                            onEqualizer = { vm.go(Screen.Equalizer) }
                        )
                    }
                }
            } else {
                // Portrait Handheld Phone Mode
                Spacer(Modifier.height(if (compactHeight) 4.dp else 8.dp))
                Card(
                    modifier = Modifier
                        .size(portraitArtSize)
                        .align(Alignment.CenterHorizontally)
                        .shadow(20.dp, RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = accentColor.copy(0.08f))
                ) {
                    Box(Modifier.fillMaxSize(), Alignment.Center) {
                        Artwork(uri = s.artworkUri, size = portraitArtSize, radius = 24.dp, px = 512)
                    }
                }

                Spacer(Modifier.height(if (compactHeight) 14.dp else 24.dp))

                TrackHeader(s, currentTrack, fav, accentColor) {
                    s.mediaId?.let { vm.toggleFavorite(it) }
                }

                Spacer(Modifier.height(if (compactHeight) 10.dp else 16.dp))

                s.trackError?.let { err ->
                    PlaybackErrorBanner(
                        error = err,
                        onRetry = vm.player::retry,
                        onSkip = vm.player::skip,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                NamidaWaveformSection(
                    s = s,
                    pos = pos,
                    baseFrac = frac,
                    canSeek = canSeek,
                    accentColor = accentColor,
                    abStartFrac = abStartFrac,
                    abEndFrac = abEndFrac,
                    onSeekMs = vm.player::seekTo
                )

                Spacer(Modifier.height(if (compactHeight) 12.dp else 16.dp))

                PlaybackControls(s, vm, accentColor, onAccentColor)

                if (compactHeight) {
                    Spacer(Modifier.height(16.dp))
                } else {
                    Spacer(Modifier.weight(1f))
                }

                NamidaActionPills(
                    accentColor = accentColor,
                    audioEffectsActive = audioEffectsActive,
                    onQueue = vm::openQueue,
                    onAudioControls = vm::openAudioControls,
                    onEqualizer = { vm.go(Screen.Equalizer) },
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun NamidaActionPills(
    accentColor: Color,
    audioEffectsActive: Boolean,
    onQueue: () -> Unit,
    onAudioControls: () -> Unit,
    onEqualizer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(accentColor.copy(alpha = 0.14f))
                .clickable(onClick = onQueue)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = accentColor, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Queue", color = accentColor, style = MaterialTheme.typography.labelMedium)
            }
        }

        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(if (audioEffectsActive) Pulse.Orange.copy(alpha = 0.22f) else accentColor.copy(alpha = 0.14f))
                .clickable(onClick = onAudioControls)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Speed, null, tint = if (audioEffectsActive) Pulse.Orange else accentColor, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Speed / A-B", color = if (audioEffectsActive) Pulse.Orange else accentColor, style = MaterialTheme.typography.labelMedium)
            }
        }

        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(accentColor.copy(alpha = 0.14f))
                .clickable(onClick = onEqualizer)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Equalizer, null, tint = accentColor, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Sound FX", color = accentColor, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun TrackHeader(
    s: PlaybackUiState,
    track: com.pulse.player.playback.Track?,
    fav: Boolean,
    accentColor: Color,
    onToggleFav: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = s.title.ifBlank { "Unknown Title" },
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1,
                modifier = Modifier.basicMarquee()
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = s.artist.ifBlank { "Unknown Artist" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = accentColor.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(8.dp))
                AudioSignalPathBadge(track, eqActive = AudioFx.isMasterEnabled, playbackState = s)
            }
        }
        IconButton(onClick = onToggleFav, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (fav) Pulse.Orange else accentColor
            )
        }
    }
}

@Composable
private fun NamidaWaveformSection(
    s: PlaybackUiState,
    pos: Long,
    baseFrac: Float,
    canSeek: Boolean,
    accentColor: Color,
    abStartFrac: Float?,
    abEndFrac: Float?,
    onSeekMs: (Long) -> Unit
) {
    var dragFrac by remember(s.mediaId) { mutableStateOf<Float?>(null) }
    LaunchedEffect(canSeek) {
        if (!canSeek) dragFrac = null
    }
    val displayFrac = if (canSeek) (dragFrac ?: baseFrac) else 0f
    val displayPosMs = if (s.durationMs > 0L) (displayFrac * s.durationMs).toLong() else 0L
    val a11yDesc = remember(displayPosMs, s.durationMs) {
        formatSeekAccessibilityDescription(displayPosMs, s.durationMs)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = a11yDesc }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            WaveformSeekBar(
                value = displayFrac,
                onValueChange = { targetFrac ->
                    if (canSeek) dragFrac = targetFrac.coerceIn(0f, 1f)
                },
                onValueChangeFinished = {
                    val target = dragFrac
                    dragFrac = null
                    if (canSeek && target != null) {
                        onSeekMs((target * s.durationMs).toLong())
                    }
                },
                enabled = canSeek,
                isPlaying = s.isPlaying,
                seedKey = s.mediaId ?: "default",
                bufferedValue = s.bufferedFraction,
                activeColor = accentColor,
                bufferedColor = accentColor.copy(alpha = 0.48f),
                inactiveColor = accentColor.copy(alpha = 0.22f),
                abStartFraction = abStartFrac,
                abEndFraction = abEndFrac
            )
            DurationRow(
                pos = displayPosMs,
                dur = s.durationMs,
                isDragging = dragFrac != null && canSeek,
                accentColor = accentColor
            )
        }

        FloatingSeekTooltip(
            visible = dragFrac != null && canSeek,
            fraction = displayFrac,
            targetMs = displayPosMs,
            currentMs = pos,
            contentColor = accentColor,
            borderColor = accentColor.copy(alpha = 0.5f),
            modifier = Modifier.align(Alignment.TopStart)
        )
    }
}

@Composable
private fun DurationRow(pos: Long, dur: Long, isDragging: Boolean, accentColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = if (dur > 0L) formatTime(pos) else "--:--",
            style = MaterialTheme.typography.labelSmall.merge(TabularMono),
            fontWeight = if (isDragging) FontWeight.Bold else FontWeight.Normal,
            color = if (isDragging) accentColor else accentColor.copy(alpha = 0.75f)
        )
        Text(
            text = formatDurationLabel(dur),
            style = MaterialTheme.typography.labelSmall.merge(TabularMono),
            color = accentColor.copy(alpha = 0.75f)
        )
    }
}

@Composable
private fun PlaybackControls(
    s: PlaybackUiState,
    vm: MainViewModel,
    accentColor: Color,
    onAccentColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = vm::toggleShuffle, modifier = Modifier.size(48.dp)) {
            Icon(
                Icons.Rounded.Shuffle,
                "Shuffle",
                tint = if (s.shuffle) Pulse.Orange else accentColor.copy(0.7f)
            )
        }
        IconButton(onClick = vm.player::previous, modifier = Modifier.size(52.dp)) {
            Icon(Icons.Rounded.SkipPrevious, "Previous", tint = accentColor, modifier = Modifier.size(34.dp))
        }

        FilledIconButton(
            onClick = vm.player::togglePlay,
            modifier = Modifier.size(72.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = accentColor,
                contentColor = onAccentColor
            ),
            shape = CircleShape
        ) {
            Icon(
                imageVector = if (s.playWhenReady) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (s.playWhenReady) "Pause" else "Play",
                modifier = Modifier.size(38.dp)
            )
        }

        IconButton(onClick = vm.player::next, modifier = Modifier.size(52.dp)) {
            Icon(Icons.Rounded.SkipNext, "Next", tint = accentColor, modifier = Modifier.size(34.dp))
        }
        IconButton(onClick = vm::cycleRepeat, modifier = Modifier.size(48.dp)) {
            Icon(
                if (s.repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                "Repeat",
                tint = if (s.repeat != Player.REPEAT_MODE_OFF) Pulse.Orange else accentColor.copy(0.7f)
            )
        }
    }
}

