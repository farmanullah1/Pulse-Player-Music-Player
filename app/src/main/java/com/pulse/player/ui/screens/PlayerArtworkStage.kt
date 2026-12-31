package com.pulse.player.ui.screens

import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.ErrorCategory
import com.pulse.player.data.ErrorDispatcher
import com.pulse.player.playback.PlaybackUiState
import com.pulse.player.playback.RingtoneHelper
import com.pulse.player.playback.RingtoneResult
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.components.GlowArtwork
import com.pulse.player.ui.components.glassTopSheen
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import com.pulse.player.ui.theme.LocalDoubleTapSeekEnabled
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.LocalSeekStepSeconds
import com.pulse.player.ui.themes.AcousticDisc
import com.pulse.player.ui.themes.MountainSunset
import com.pulse.player.ui.themes.PlayerLayout
import com.pulse.player.ui.themes.PlayerThemes
import com.pulse.player.ui.themes.StarField
import com.pulse.player.ui.themes.VinylDisc
import com.pulse.player.ui.themes.WavesCanvas
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun PlayerThemeHost(vm: MainViewModel, s: PlaybackUiState, glowColor: Color = MaterialTheme.colorScheme.primary) {
    val id by vm.playerThemeId.collectAsStateWithLifecycle()
    val coverShape by vm.playerCoverShape.collectAsStateWithLifecycle()
    val artworkGlow by vm.playerArtworkGlow.collectAsStateWithLifecycle()
    val swipeSkip by vm.playerSwipeSkip.collectAsStateWithLifecycle()
    val cornerRadiusDp by vm.cornerRadiusDp.collectAsStateWithLifecycle()
    val theme = PlayerThemes.firstOrNull { it.id == id } ?: PlayerThemes[0]
    val pulseHaptics = rememberPulseHaptics()
    val doubleTapSeekEnabled = LocalDoubleTapSeekEnabled.current
    val seekStepSeconds = LocalSeekStepSeconds.current
    var dragAccumulated by remember { mutableFloatStateOf(0f) }
    var seekFeedbackDir by remember { mutableIntStateOf(0) } // -1 back, +1 fwd, 0 none
    var seekFeedbackNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(seekFeedbackNonce) {
        if (seekFeedbackNonce > 0) {
            delay(650L)
            seekFeedbackDir = 0
        }
    }

    val npStyle = com.pulse.player.ui.theme.LocalNowPlayingStyle.current
    val isVinylArt = npStyle.artworkShape == com.pulse.player.data.settings.NpArtworkShape.VINYL || coverShape == "VINYL_DISC"
    val artRadius = when {
        npStyle.artworkShape == com.pulse.player.data.settings.NpArtworkShape.CIRCLE || isVinylArt || coverShape == "CIRCLE" -> 140.dp
        npStyle.artworkShape == com.pulse.player.data.settings.NpArtworkShape.SQUARE || coverShape == "SQUARE" -> 4.dp
        coverShape == "POSTER" -> 12.dp
        else -> cornerRadiusDp.coerceIn(8, 28).dp
    }

    val swipeMod = if (swipeSkip) {
        Modifier.pointerInput(s.mediaId, swipeSkip) {
            detectHorizontalDragGestures(
                onDragStart = { dragAccumulated = 0f },
                onDragEnd = {
                    if (dragAccumulated < -80f) {
                        pulseHaptics.confirm()
                        vm.player.next()
                    } else if (dragAccumulated > 80f) {
                        pulseHaptics.confirm()
                        vm.player.previous()
                    }
                    dragAccumulated = 0f
                },
                onDragCancel = { dragAccumulated = 0f },
                onHorizontalDrag = { _, dragAmount -> dragAccumulated += dragAmount }
            )
        }
    } else {
        Modifier
    }

    val doubleTapMod = if (doubleTapSeekEnabled) {
        Modifier.pointerInput(s.mediaId, doubleTapSeekEnabled, seekStepSeconds) {
            detectTapGestures(
                onDoubleTap = { offset ->
                    val isRightHalf = offset.x >= size.width / 2f
                    val deltaMs = seekStepSeconds * 1000L * if (isRightHalf) 1L else -1L
                    vm.player.skipBy(deltaMs)
                    pulseHaptics.tick()
                    seekFeedbackDir = if (isRightHalf) 1 else -1
                    seekFeedbackNonce += 1
                }
            )
        }
    } else {
        Modifier
    }

    BoxWithConstraints(
        modifier = swipeMod
            .then(doubleTapMod)
            .semantics {
                if (doubleTapSeekEnabled) {
                    contentDescription = "Artwork stage. Double-tap left or right side to seek by $seekStepSeconds seconds."
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val stageSize = minOf(maxWidth, maxHeight).coerceIn(148.dp, 280.dp)
        val compactArtSize = (stageSize * 0.78f).coerceIn(120.dp, 220.dp)
        Crossfade(theme, animationSpec = tween(400), label = "ptheme") { t ->
            when (t.layout) {
                PlayerLayout.VINYL -> VinylDisc(s)
                PlayerLayout.ACOUSTIC -> AcousticDisc(s)
                PlayerLayout.VINYL_TURNTABLE -> {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color(0xFF23150C).copy(alpha = 0.85f),
                        border = BorderStroke(1.5.dp, Color(0xFFE89B25).copy(alpha = 0.45f)),
                        modifier = Modifier.padding(4.dp)
                    ) {
                        Box(Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
                            VinylDisc(s, modifier = Modifier.size((stageSize - 20.dp).coerceAtLeast(136.dp)))
                        }
                    }
                }
                PlayerLayout.MINIMAL_TYPOGRAPHY -> {
                    Surface(
                        shape = RoundedCornerShape(artRadius),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, glowColor.copy(alpha = if (artworkGlow) 0.45f else 0.16f)),
                        modifier = Modifier.size(stageSize)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = s.album.ifBlank { "Single Release" }.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = glowColor,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Artwork(s.artworkUri, (stageSize * 0.45f).coerceIn(72.dp, 124.dp), radius = artRadius, px = 384)
                            Text(
                                text = s.title.ifBlank { "Untitled Track" },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                PlayerLayout.SPLIT_ARTWORK_LEFT -> {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.30f),
                        border = BorderStroke(1.dp, glowColor.copy(alpha = if (artworkGlow) 0.4f else 0.15f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Artwork(s.artworkUri, (stageSize * 0.50f).coerceIn(88.dp, 140.dp), radius = artRadius, px = 448)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(s.album.ifBlank { "Now Playing" }, style = MaterialTheme.typography.labelMedium, color = glowColor, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(s.title.ifBlank { "No track selected" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(s.artist.ifBlank { "Unknown artist" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                PlayerLayout.COMPACT_CARD -> {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                        tonalElevation = 6.dp,
                        border = BorderStroke(1.dp, glowColor.copy(alpha = if (artworkGlow) 0.5f else 0.18f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Artwork(s.artworkUri, (stageSize * 0.73f).coerceIn(112.dp, 204.dp), radius = artRadius, px = 512)
                            Text(s.album.ifBlank { "Pulse Music Player" }, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                PlayerLayout.WAVEFORM_STUDIO -> {
                    val reducedMotion = LocalReducedMotion.current
                    val animPhase = rememberWaveformStudioPhase(active = s.isPlaying && !reducedMotion)
                    val studioArtSize = (stageSize * 0.72f).coerceIn(112.dp, 210.dp)
                    Box(Modifier.size(stageSize), Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            if (size.width <= 1f || size.height <= 1f) return@Canvas
                            val count = 24
                            val slot = size.width / count
                            val barW = slot * 0.45f
                            val midY = size.height / 2f
                            for (i in 0 until count) {
                                val wave = abs(sin(i * 0.55f + animPhase))
                                val h = size.height * (0.24f + wave * 0.58f)
                                drawRoundRect(
                                    color = glowColor.copy(alpha = 0.24f + wave * 0.14f),
                                    topLeft = Offset(i * slot + (slot - barW) / 2f, midY - h / 2f),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(barW / 2f)
                                )
                            }
                        }
                        if (artworkGlow) GlowArtwork(uri = s.artworkUri, size = studioArtSize, glow = glowColor)
                        else Artwork(s.artworkUri, (studioArtSize - 8.dp).coerceAtLeast(104.dp), radius = artRadius, px = 512)
                    }
                }
                PlayerLayout.COAST -> Box(Modifier.size(stageSize), Alignment.Center) {
                    WavesCanvas(Modifier.fillMaxSize())
                    Artwork(s.artworkUri, compactArtSize, radius = artRadius, px = 512)
                }
                PlayerLayout.STARRY -> Box(Modifier.size(stageSize), Alignment.Center) {
                    StarField(Modifier.fillMaxSize())
                    Artwork(s.artworkUri, compactArtSize, radius = artRadius, px = 512)
                }
                PlayerLayout.SHEET_QUEUE -> Box(Modifier.size(stageSize), Alignment.Center) {
                    MountainSunset(Modifier.fillMaxSize())
                    Artwork(s.artworkUri, compactArtSize, radius = artRadius, px = 512)
                }
                PlayerLayout.FROSTED_GLASS -> {
                    val frostedShape = remember { RoundedCornerShape(26.dp) }
                    Surface(
                        shape = frostedShape,
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(
                            1.dp,
                            remember(glowColor) {
                                Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.42f),
                                        glowColor.copy(alpha = 0.35f),
                                        Color.White.copy(alpha = 0.14f)
                                    )
                                )
                            }
                        ),
                        modifier = Modifier.size(stageSize)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .glassTopSheen(strength = 1.0f)
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Artwork(
                                uri = s.artworkUri,
                                size = (stageSize - 28.dp).coerceAtLeast(116.dp),
                                radius = artRadius,
                                px = 512,
                                shadowElevation = 12.dp,
                                showSpecSheen = true
                            )
                        }
                    }
                }
                else -> if (isVinylArt) {
                    val discSize = (stageSize - 16.dp).coerceAtLeast(132.dp)
                    Box(contentAlignment = Alignment.Center) {
                        Artwork(
                            uri = s.artworkUri,
                            size = discSize,
                            radius = discSize / 2,
                            px = 512,
                            modifier = Modifier.border(8.dp, Color.Black.copy(alpha = 0.80f), CircleShape)
                        )
                        Box(
                            Modifier
                                .size((discSize * 0.72f))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        )
                        Box(
                            Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.background)
                                .border(2.dp, glowColor.copy(alpha = 0.75f), CircleShape)
                        )
                    }
                } else if (artworkGlow && npStyle.artworkShape == com.pulse.player.data.settings.NpArtworkShape.ROUNDED && coverShape == "ROUNDED") {
                    GlowArtwork(uri = s.artworkUri, size = stageSize, glow = glowColor)
                } else {
                    Artwork(
                        uri = s.artworkUri,
                        size = (stageSize - 16.dp).coerceAtLeast(132.dp),
                        radius = artRadius,
                        px = 512,
                        modifier = if (artworkGlow) Modifier.border(2.dp, glowColor.copy(alpha = 0.5f), RoundedCornerShape(artRadius)) else Modifier
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = seekFeedbackDir != 0,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(240)),
            modifier = Modifier
                .align(if (seekFeedbackDir > 0) Alignment.CenterEnd else Alignment.CenterStart)
                .padding(horizontal = 16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, glowColor.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (seekFeedbackDir > 0) Icons.Rounded.FastForward else Icons.Rounded.FastRewind,
                        contentDescription = null,
                        tint = glowColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${if (seekFeedbackDir > 0) "+" else "-"}${seekStepSeconds}s",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun SongLyricsSegment(showLyrics: Boolean, onSelect: (Boolean) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val reduced = LocalReducedMotion.current
    val songBg by animateColorAsState(
        targetValue = if (!showLyrics) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(if (reduced) 0 else 200),
        label = "song_tab_bg"
    )
    val lyricsBg by animateColorAsState(
        targetValue = if (showLyrics) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(if (reduced) 0 else 200),
        label = "lyrics_tab_bg"
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f))
            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(songBg)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(false)
                }
                .padding(horizontal = 18.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Song",
                fontWeight = FontWeight.Bold,
                color = if (!showLyrics) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge
            )
        }
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(lyricsBg)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(true)
                }
                .padding(horizontal = 18.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Lyrics",
                fontWeight = FontWeight.Bold,
                color = if (showLyrics) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
fun PlayerTopMenu(vm: MainViewModel) {
    var expanded by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val s by vm.player.state.collectAsStateWithLifecycle()

    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.MoreVert, "More actions", tint = MaterialTheme.colorScheme.onSurface)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            DropdownMenuItem(
                text = { Text("Driving Mode", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold) },
                leadingIcon = { Icon(Icons.Rounded.DirectionsCar, null, tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    expanded = false
                    vm.openDrivingMode()
                }
            )
            DropdownMenuItem(
                text = { Text("Ambient Soundscapes", color = MaterialTheme.colorScheme.onSurface) },
                leadingIcon = { Icon(Icons.Rounded.Spa, null, tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    expanded = false
                    vm.openAmbientMixer()
                }
            )
            DropdownMenuItem(
                text = { Text("Bedside Visualizer Clock", color = MaterialTheme.colorScheme.onSurface) },
                leadingIcon = { Icon(Icons.Rounded.Visibility, null, tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    expanded = false
                    vm.openBedsideVisualizer()
                }
            )
            DropdownMenuItem(
                text = { Text("Quick Theme & Glass", color = MaterialTheme.colorScheme.onSurface) },
                leadingIcon = { Icon(Icons.Rounded.Palette, null, tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    expanded = false
                    vm.openQuickThemeSheet()
                }
            )
            DropdownMenuItem(
                text = { Text("Focus & Pomodoro Timer", color = MaterialTheme.colorScheme.onSurface) },
                leadingIcon = { Icon(Icons.Rounded.Timer, null, tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    expanded = false
                    vm.openFocusTimer()
                }
            )
            DropdownMenuItem(
                text = { Text("Guess the Song Quiz", color = MaterialTheme.colorScheme.onSurface) },
                leadingIcon = { Icon(Icons.Rounded.SportsEsports, null, tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    expanded = false
                    vm.openGuessSong()
                }
            )
            DropdownMenuItem(
                text = { Text("Quick Command Palette", color = MaterialTheme.colorScheme.onSurface) },
                leadingIcon = { Icon(Icons.Rounded.Bolt, null, tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    expanded = false
                    vm.openCommandPalette()
                }
            )
            DropdownMenuItem(
                text = { Text("Play Similar Mix", color = MaterialTheme.colorScheme.onSurface) },
                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    expanded = false
                    vm.currentPlayingTrack()?.let { vm.playSimilarMix(it) }
                        ?: run { vm.snackbarMessage.value = "Play a track to generate a mix" }
                }
            )
            DropdownMenuItem(
                text = { Text("Bookmark Current Moment", color = MaterialTheme.colorScheme.onSurface) },
                leadingIcon = { Icon(Icons.Rounded.BookmarkAdd, null, tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    expanded = false
                    val id = s.mediaId
                    if (!id.isNullOrBlank()) {
                        vm.addBookmark(id, vm.player.position.value)
                    } else {
                        vm.snackbarMessage.value = "Play a track to save a bookmark"
                    }
                }
            )
            DropdownMenuItem(
                text = { Text("Bookmarks, Speed & Loop Controls", color = MaterialTheme.colorScheme.onSurface) },
                onClick = { expanded = false; vm.openAudioControls() }
            )
            DropdownMenuItem(
                text = { Text("Edit Track Tags & Art", color = MaterialTheme.colorScheme.onSurface) },
                onClick = { expanded = false; vm.openTagEditor() }
            )
            DropdownMenuItem(
                text = { Text("Custom Player Studio", color = MaterialTheme.colorScheme.onSurface) },
                onClick = { expanded = false; vm.closeNowPlaying(); vm.go(Screen.Customize) }
            )
            DropdownMenuItem(
                text = { Text("Equalizer", color = MaterialTheme.colorScheme.onSurface) },
                onClick = { expanded = false; vm.go(Screen.Equalizer) }
            )
            DropdownMenuItem(
                text = { Text("Set as Ringtone", color = MaterialTheme.colorScheme.onSurface) },
                onClick = {
                    expanded = false
                    val audioUri = vm.currentPlayingTrack()?.uri
                    if (!audioUri.isNullOrBlank()) {
                        runCatching {
                            RingtoneHelper.trySetRingtone(ctx, Uri.parse(audioUri), RingtoneManager.TYPE_RINGTONE)
                        }.onSuccess { result ->
                            vm.snackbarMessage.value = when (result) {
                                RingtoneResult.Done -> "Ringtone updated"
                                is RingtoneResult.NeedsPermission -> "Grant Modify System Settings permission, then try again"
                                is RingtoneResult.Failed -> result.reason
                            }
                        }.onFailure { err ->
                            ErrorDispatcher.post(ErrorCategory.STORAGE, "Unable to set ringtone", err.message ?: "Ringtone settings permission or file access failed.", err.stackTraceToString())
                            vm.snackbarMessage.value = "Unable to set ringtone"
                        }
                    } else {
                        vm.snackbarMessage.value = "Select a track first"
                    }
                }
            )
            DropdownMenuItem(
                text = { Text("Share Track", color = MaterialTheme.colorScheme.onSurface) },
                onClick = {
                    expanded = false
                    val audioUri = vm.currentPlayingTrack()?.uri
                    if (!audioUri.isNullOrBlank()) {
                        runCatching {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "audio/*"
                                putExtra(Intent.EXTRA_STREAM, Uri.parse(audioUri))
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            ctx.startActivity(Intent.createChooser(share, "Share ${s.title}"))
                        }.onFailure { err ->
                            ErrorDispatcher.post(ErrorCategory.STORAGE, "Unable to share track", err.message ?: "No compatible app found to share audio.", err.stackTraceToString())
                            vm.snackbarMessage.value = "Unable to share track"
                        }
                    } else {
                        vm.snackbarMessage.value = "Select a track first"
                    }
                }
            )
        }
    }
}

@Composable
private fun rememberWaveformStudioPhase(active: Boolean): Float {
    val phase = remember { Animatable(0f) }
    LaunchedEffect(active) {
        if (active) {
            val spec = tween<Float>(2200, easing = LinearEasing)
            while (true) {
                phase.snapTo(0f)
                phase.animateTo(6.2831855f, spec)
            }
        } else {
            phase.snapTo(0f)
        }
    }
    return phase.value
}
