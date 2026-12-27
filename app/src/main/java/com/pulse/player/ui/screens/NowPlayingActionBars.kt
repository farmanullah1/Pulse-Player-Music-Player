package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.playback.AudioFx
import com.pulse.player.playback.PlaybackUiState
import com.pulse.player.playback.Track
import com.pulse.player.ui.components.AudioSignalPathBadge
import com.pulse.player.ui.components.HeartButton
import com.pulse.player.ui.components.StarRatingDialog
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.formatSleepStatusShort
import com.pulse.player.ui.viewmodel.MainViewModel

@Composable
internal fun NowPlayingStatusBadges(
    vm: MainViewModel,
    s: PlaybackUiState,
    fav: Boolean,
    hiddenElements: Set<String>,
    audioEffectsActive: Boolean
) {
    val currentDevice by vm.currentAudioDevice.collectAsStateWithLifecycle()
    val allTracks by vm.tracks.collectAsStateWithLifecycle()
    val trackRatings by vm.trackRatings.collectAsStateWithLifecycle()
    val currentRating = s.mediaId?.let { trackRatings[it] } ?: 0
    var ratingDialogOpen by remember { mutableStateOf(false) }
    val currentTrack = remember(s.mediaId, allTracks, s.title, s.artist, s.album, s.durationMs, fav) {
        val id = s.mediaId
        (if (!id.isNullOrBlank()) allTracks.firstOrNull { it.id == id } ?: vm.currentPlayingTrack() else null)
            ?: Track(
                id = id ?: "current",
                uri = "",
                title = s.title,
                artist = s.artist,
                album = s.album,
                durationMs = s.durationMs,
                isFavorite = fav
            )
    }
    val sleepStatusLabel = remember(s.sleepRemainingMs, s.sleepEndOfTrack, s.sleepRemainingTracks, s.sleepEndOfQueue) {
        formatSleepStatusShort(
            remainingMs = s.sleepRemainingMs,
            endOfTrack = s.sleepEndOfTrack,
            remainingTracks = s.sleepRemainingTracks,
            endOfQueue = s.sleepEndOfQueue,
            formatRemaining = ::formatTime
        )
    }
    val sleepVisible = sleepStatusLabel != null && "sleep_timer" !in hiddenElements
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = vm::openOutputRouteSheet,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 32.dp)
                .testTag("now_playing_output_route_chip")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.Headphones, "Audio output route", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                Text(currentDevice.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if ("signal_path" !in hiddenElements) {
            AudioSignalPathBadge(
                track = currentTrack,
                eqActive = AudioFx.isMasterEnabled,
                playbackState = s,
                outputDevice = currentDevice,
                onOpenEqualizer = { vm.go(Screen.Equalizer) },
                onOpenAudioControls = vm::openAudioControls,
                onOpenOutputRoute = vm::openOutputRouteSheet
            )
        }
        if (s.mediaId != null) {
            Surface(
                onClick = { ratingDialogOpen = true },
                shape = CircleShape,
                color = if (currentRating > 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
                border = BorderStroke(
                    0.75.dp,
                    if (currentRating > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 32.dp)
                    .testTag("now_playing_rating_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (currentRating > 0) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = if (currentRating > 0) "Rated $currentRating stars" else "Rate track",
                        tint = if (currentRating > 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (currentRating > 0) "$currentRating★" else "Rate",
                        style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                        color = if (currentRating > 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        if (s.appliedReplayGainDb != 0f) {
            Surface(
                onClick = { vm.go(Screen.Equalizer) },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 32.dp)
                    .testTag("now_playing_rg_chip")
            ) {
                Text(
                    text = "RG %+.1f dB".format(s.appliedReplayGainDb),
                    style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        if (audioEffectsActive) {
            Surface(
                onClick = vm::openAudioControls,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 32.dp)
                    .testTag("now_playing_effects_chip")
            ) {
                Text(
                    text = buildList {
                        if (s.speed != 1f) add("%.2fx".format(s.speed))
                        if (s.pitchSemitones != 0f) add("%+.0fst".format(s.pitchSemitones))
                        if (s.abLoopStartMs != null || s.abLoopEndMs != null) add("A-B")
                    }.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        if (sleepVisible && sleepStatusLabel != null) {
            Surface(
                onClick = vm::openSleepSheet,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 32.dp)
                    .testTag("now_playing_sleep_chip")
            ) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Bedtime, "Sleep timer active", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                    Text(sleepStatusLabel, style = MaterialTheme.typography.labelSmall.merge(TabularMono), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (ratingDialogOpen && s.mediaId != null) {
        StarRatingDialog(
            title = s.title,
            artist = s.artist,
            currentRating = currentRating,
            onRate = { newRating -> vm.setTrackRating(s.mediaId, newRating) },
            onDismiss = { ratingDialogOpen = false }
        )
    }
}

@Composable
internal fun NowPlayingQuickActionsRow(
    vm: MainViewModel,
    s: PlaybackUiState,
    fav: Boolean,
    showLyrics: Boolean,
    audioEffectsActive: Boolean,
    customButtonOrder: List<String>,
    hiddenElements: Set<String>,
    onToggleLyrics: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val quickActions = remember(customButtonOrder, hiddenElements) {
        val supported = listOf("Favorite", "Pin", "Sleep Timer", "Add to Playlist", "Queue", "Equalizer", "Lyrics", "Speed / Pitch")
        val ordered = customButtonOrder.filter { it in supported }
        val base = if (ordered.isNotEmpty()) {
            if ("Pin" in ordered || "pin_bookmark" in hiddenElements) ordered else ordered + "Pin"
        } else {
            listOf("Favorite", "Pin", "Sleep Timer", "Add to Playlist", "Queue", "Equalizer")
        }
        base.filter { action ->
            !(action == "Favorite" && "favorite_heart" in hiddenElements) &&
                !(action == "Pin" && "pin_bookmark" in hiddenElements)
        }
    }
    val sleepActive = s.sleepRemainingMs > 0 || s.sleepEndOfTrack || s.sleepRemainingTracks > 0 || s.sleepEndOfQueue
    val mutedIconTint = MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        quickActions.forEach { action ->
            when (action) {
                "Favorite" -> HeartButton(on = fav, onToggle = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    vm.toggleFavoriteCurrent()
                })
                "Pin" -> IconButton(
                    onClick = {
                        val id = s.mediaId ?: return@IconButton
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        vm.addBookmark(id, vm.player.position.value)
                    },
                    enabled = s.mediaId != null,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("now_playing_quick_pin_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = "Pin bookmark at current timestamp",
                        tint = if (s.mediaId != null) mutedIconTint else mutedIconTint.copy(alpha = 0.38f)
                    )
                }
                "Sleep Timer" -> IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        vm.openSleepSheet()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (sleepActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent)
                ) {
                    Icon(Icons.Rounded.Bedtime, "Sleep timer", tint = if (sleepActive) MaterialTheme.colorScheme.primary else mutedIconTint)
                }
                "Add to Playlist" -> IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        vm.openAddToPlaylist()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to playlist", tint = mutedIconTint)
                }
                "Queue" -> IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        vm.openQueue()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", tint = mutedIconTint)
                }
                "Equalizer" -> IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        vm.go(Screen.Equalizer)
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Equalizer, "Equalizer", tint = if (AudioFx.isMasterEnabled) MaterialTheme.colorScheme.primary else mutedIconTint)
                }
                "Lyrics" -> IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleLyrics()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (showLyrics) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent)
                ) {
                    Icon(Icons.Rounded.Lyrics, "Toggle lyrics", tint = if (showLyrics) MaterialTheme.colorScheme.primary else mutedIconTint)
                }
                "Speed / Pitch" -> IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        vm.openAudioControls()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (audioEffectsActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent)
                ) {
                    Icon(Icons.Rounded.Speed, "Audio & Loop Controls", tint = if (audioEffectsActive) MaterialTheme.colorScheme.primary else mutedIconTint)
                }
            }
        }
    }
}
