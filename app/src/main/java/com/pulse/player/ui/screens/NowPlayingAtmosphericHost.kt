package com.pulse.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.ArtworkGestureAction
import com.pulse.player.playback.PlaybackUiState
import com.pulse.player.ui.components.HeartButton
import com.pulse.player.ui.components.PlaybackErrorBanner
import com.pulse.player.ui.components.formatDurationLabel
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.screens.layouts.AtmosphericQueuePlayerLayout
import com.pulse.player.ui.screens.layouts.AtmosphericQueueUiState
import com.pulse.player.ui.screens.layouts.Track as QueueTrack
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.viewmodel.MainViewModel

@Composable
internal fun AtmosphericQueuePlayer(vm: MainViewModel, s: PlaybackUiState, onBack: () -> Unit) {
    val position by vm.player.position.collectAsStateWithLifecycle()
    val favorite by vm.isCurrentFavorite.collectAsStateWithLifecycle()
    val queue by vm.player.queue.collectAsStateWithLifecycle()
    val library by vm.tracks.collectAsStateWithLifecycle()
    val splitUpperRatio by vm.splitPlayerUpperRatio.collectAsStateWithLifecycle()
    val coverShape by vm.playerCoverShape.collectAsStateWithLifecycle()
    val backdropBlur by vm.playerBackdropBlur.collectAsStateWithLifecycle()
    val backdropDim by vm.playerBackdropDim.collectAsStateWithLifecycle()
    val artworkGlow by vm.playerArtworkGlow.collectAsStateWithLifecycle()
    val swipeSkip by vm.playerSwipeSkip.collectAsStateWithLifecycle()
    val seekbarHeight by vm.playerSeekbarHeight.collectAsStateWithLifecycle()
    val cornerRadiusDp by vm.cornerRadiusDp.collectAsStateWithLifecycle()
    val artworkTapAction by vm.artworkTapAction.collectAsStateWithLifecycle()
    val artworkLongPressAction by vm.artworkLongPressAction.collectAsStateWithLifecycle()
    var showLyrics by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = showLyrics) {
        showLyrics = false
    }

    val libraryById = remember(library) { library.associateBy { it.id } }
    val currentStored = remember(s.mediaId, libraryById) { s.mediaId?.let { libraryById[it] } }
    val currentQueued = remember(s.mediaId, queue) { queue.firstOrNull { it.id == s.mediaId } }
    val resolvedCodec = remember(currentStored?.codec, currentStored?.uri, currentQueued?.uri, s.artworkUri) {
        val rawCodec = currentStored?.codec?.trim().orEmpty()
        if (rawCodec.isNotEmpty()) rawCodec.uppercase() else {
            val uriName = (currentStored?.uri ?: currentQueued?.uri ?: s.artworkUri).orEmpty()
                .substringAfterLast('/').substringBefore('?').lowercase()
            when {
                uriName.endsWith(".flac") -> "FLAC"
                uriName.endsWith(".wav") -> "WAV"
                uriName.endsWith(".m4a") || uriName.endsWith(".aac") -> "AAC"
                uriName.endsWith(".ogg") -> "OGG"
                uriName.endsWith(".opus") -> "OPUS"
                uriName.endsWith(".mp3") -> "MP3"
                else -> ""
            }
        }
    }
    val queueTracks = remember(queue, libraryById, s.mediaId) {
        queue.map { queued ->
            val stored = libraryById[queued.id]
            QueueTrack(
                id = queued.id,
                title = queued.title,
                artist = queued.artist,
                duration = when {
                    stored != null && stored.durationMs > 0 -> formatTime(stored.durationMs)
                    queued.durationMs > 0 -> formatTime(queued.durationMs)
                    else -> "--:--"
                },
                isPlaying = queued.id == s.mediaId,
                album = stored?.album ?: queued.album,
                artworkUri = stored?.uri ?: queued.uri
            )
        }.ifEmpty {
            listOfNotNull(s.mediaId?.let { id ->
                QueueTrack(
                    id = id,
                    title = s.title,
                    artist = s.artist,
                    duration = if (s.durationMs > 0) formatTime(s.durationMs) else "--:--",
                    isPlaying = true,
                    album = s.album,
                    artworkUri = s.artworkUri
                )
            })
        }
    }
    val progress = if (s.durationMs > 0) (position.toFloat() / s.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val abStartFrac = s.abLoopStartMs?.takeIf { s.durationMs > 0L }?.let { (it.toFloat() / s.durationMs).coerceIn(0f, 1f) }
    val abEndFrac = s.abLoopEndMs?.takeIf { s.durationMs > 0L }?.let { (it.toFloat() / s.durationMs).coerceIn(0f, 1f) }

    AtmosphericQueuePlayerLayout(
        uiState = AtmosphericQueueUiState(
            title = s.title,
            artist = s.artist,
            artworkUri = s.artworkUri,
            elapsedTime = if (s.durationMs > 0L) formatTime(position) else "--:--",
            totalDuration = formatDurationLabel(s.durationMs),
            progress = progress,
            isPlaying = s.isPlaying,
            isFavorite = favorite,
            shuffleEnabled = s.shuffle,
            repeatMode = s.repeat,
            queue = queueTracks,
            error = s.trackError,
            sleepActive = s.sleepRemainingMs > 0 || s.sleepEndOfTrack,
            audioEffectsActive = s.speed != 1f || s.pitchSemitones != 0f || s.abLoopStartMs != null || s.abLoopEndMs != null,
            codec = resolvedCodec,
            speed = s.speed,
            pitchSemitones = s.pitchSemitones,
            abStartFraction = abStartFrac,
            abEndFraction = abEndFrac,
            sleepRemainingMs = s.sleepRemainingMs,
            sleepEndOfTrack = s.sleepEndOfTrack,
            trackKey = s.mediaId.orEmpty(),
            positionMs = position,
            durationMs = s.durationMs,
            bufferedFraction = s.bufferedFraction,
            canScrub = s.canScrub
        ),
        showLyrics = showLyrics,
        onSelectTab = { showLyrics = it },
        lyricsContent = { LyricsView(vm = vm, mediaId = s.mediaId, onDarkSurface = true, modifier = Modifier.fillMaxSize()) },
        onPlayPauseClick = vm.player::togglePlay,
        onPreviousClick = vm.player::previous,
        onNextClick = vm.player::next,
        onSeek = { fraction -> if (s.canScrub) vm.player.seekTo((fraction * s.durationMs).toLong()) },
        onTrackSelect = { track -> queue.indexOfFirst { it.id == track.id }.takeIf { it >= 0 }?.let(vm.player::playAt) },
        onToggleFavorite = vm::toggleFavoriteCurrent,
        onToggleShuffle = vm::toggleShuffle,
        onCycleRepeat = vm::cycleRepeat,
        onOpenTheme = vm::openPlayerLayoutPicker,
        onCollapse = onBack,
        onOpenMenu = vm::openTrackOptions,
        onTrackOptions = { track -> queue.firstOrNull { it.id == track.id }?.let(vm::openTrackMenu) },
        onOpenSleep = vm::openSleepSheet,
        onAddToPlaylist = { vm.openAddToPlaylist() },
        onOpenQueue = vm::openQueue,
        onOpenEqualizer = { vm.go(Screen.Equalizer) },
        onOpenAudioControls = vm::openAudioControls,
        onBrowseLibrary = { vm.selectHomeTab("Songs") },
        onRetry = vm.player::retry,
        onSkip = vm.player::skip,
        upperRatio = splitUpperRatio,
        onSplitRatioChange = vm::setSplitPlayerUpperRatio,
        coverShape = coverShape,
        backdropBlur = backdropBlur,
        backdropDim = backdropDim,
        artworkGlow = artworkGlow,
        swipeSkip = swipeSkip,
        seekbarHeight = seekbarHeight,
        cornerRadiusDp = cornerRadiusDp,
        onArtworkTap = if (artworkTapAction != ArtworkGestureAction.NONE) {
            {
                performArtworkGestureAction(
                    action = artworkTapAction,
                    vm = vm,
                    wasPlaying = s.isPlaying,
                    wasFavorite = favorite,
                    onToggleLyrics = { showLyrics = !showLyrics }
                )
            }
        } else null,
        onArtworkLongPress = if (artworkLongPressAction != ArtworkGestureAction.NONE) {
            {
                performArtworkGestureAction(
                    action = artworkLongPressAction,
                    vm = vm,
                    wasPlaying = s.isPlaying,
                    wasFavorite = favorite,
                    onToggleLyrics = { showLyrics = !showLyrics }
                )
            }
        } else null
    )
}

@Composable
fun NowPlayingPanel(vm: MainViewModel, modifier: Modifier = Modifier) {
    val s by vm.player.state.collectAsStateWithLifecycle()
    val fav by vm.isCurrentFavorite.collectAsStateWithLifecycle()
    val artworkAccent by vm.artworkAccent.collectAsStateWithLifecycle()
    val seekStyle by vm.seekStyle.collectAsStateWithLifecycle()
    val reducedMotion = LocalReducedMotion.current
    val audioEffectsActive = s.speed != 1f || s.pitchSemitones != 0f || s.abLoopStartMs != null || s.abLoopEndMs != null
    val abStartFrac = s.abLoopStartMs?.takeIf { s.durationMs > 0L }?.let { (it.toFloat() / s.durationMs).coerceIn(0f, 1f) }
    val abEndFrac = s.abLoopEndMs?.takeIf { s.durationMs > 0L }?.let { (it.toFloat() / s.durationMs).coerceIn(0f, 1f) }

    val haptics = LocalHapticFeedback.current

    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surface, tonalElevation = 6.dp) {
        Row(Modifier.fillMaxSize()) {
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
                val isCompactHeight = maxHeight < 580.dp
                Column(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .let { if (isCompactHeight) it.verticalScroll(rememberScrollState()) else it }
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Now Playing",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(16.dp))
                    Box(
                        Modifier
                            .then(if (isCompactHeight) Modifier.height(180.dp) else Modifier.weight(1f))
                            .fillMaxWidth(),
                        Alignment.Center
                    ) { PlayerThemeHost(vm, s, artworkAccent) }
                    s.trackError?.let { err ->
                        Spacer(Modifier.height(10.dp))
                        PlaybackErrorBanner(
                            error = err,
                            onRetry = vm.player::retry,
                            onSkip = vm.player::skip
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    AnimatedContent(
                        targetState = s.mediaId ?: s.title,
                        transitionSpec = {
                            if (reducedMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            else fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                        },
                        label = "panel_title_transition"
                    ) { _ ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = s.title.ifBlank { "No track selected" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = if (reducedMotion) Modifier else Modifier.basicMarquee()
                            )
                            Text(
                                text = s.artist.ifBlank { "Unknown artist" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    SeekBar(
                        position = vm.player.position,
                        duration = s.durationMs,
                        isPlaying = s.isPlaying,
                        trackKey = s.mediaId ?: "default",
                        bufferedMs = s.bufferedMs,
                        enabled = s.canScrub,
                        seekStyle = seekStyle,
                        onSelectStyle = vm::setSeekStyle,
                        abStartFraction = abStartFrac,
                        abEndFraction = abEndFrac,
                        onSeek = vm.player::seekTo
                    )
                    Spacer(Modifier.height(8.dp))
                    TransportRow(s, vm.player)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        HeartButton(fav, {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            vm.toggleFavoriteCurrent()
                        })
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.openQueue()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.openAudioControls()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Speed, "Audio & Loop Controls", tint = if (audioEffectsActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.go(Screen.Equalizer)
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Equalizer, "Equalizer", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}
