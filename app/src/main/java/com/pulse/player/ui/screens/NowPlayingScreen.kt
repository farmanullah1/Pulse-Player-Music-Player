package com.pulse.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.scan.ArtworkLoader
import com.pulse.player.data.settings.ArtworkGestureAction
import com.pulse.player.data.settings.VisualizerStyle
import com.pulse.player.playback.PlaybackUiState
import com.pulse.player.ui.components.AuroraBackground
import com.pulse.player.ui.components.BookmarkManagerDialog
import com.pulse.player.ui.components.NowPlayingSpectrumVisualizer
import com.pulse.player.ui.components.PlaybackErrorBanner
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.themes.PlayerLayout
import com.pulse.player.ui.themes.PlayerThemes
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

@Composable
fun NowPlayingScreen(vm: MainViewModel) {
    var backProgress by remember { mutableFloatStateOf(0f) }
    PredictiveBackHandler { progressFlow ->
        try {
            progressFlow.collect { backProgress = it.progress }
            backProgress = 0f
            vm.closeNowPlaying()
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    val s by vm.player.state.collectAsStateWithLifecycle()
    val themeId by vm.playerThemeId.collectAsStateWithLifecycle()
    val theme = PlayerThemes.firstOrNull { it.id == themeId } ?: PlayerThemes[0]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val scale = 1f - backProgress * 0.08f
                scaleX = scale
                scaleY = scale
                translationY = backProgress * 56f
                alpha = 1f - backProgress * 0.14f
            }
            .clip(RoundedCornerShape((backProgress * 28f).dp))
    ) {
        when {
            PlayerLayoutMode.fromId(themeId) == PlayerLayoutMode.ATMOSPHERIC_QUEUE &&
                theme.layout == PlayerLayout.ATMOSPHERIC_QUEUE -> {
                AtmosphericQueuePlayer(vm = vm, s = s, onBack = vm::closeNowPlaying)
            }
            theme.layout == PlayerLayout.IMMERSIVE -> {
                com.pulse.player.ui.theme.immersive.ImmersivePlayerLayout(s = s, vm = vm, onBack = vm::closeNowPlaying)
            }
            theme.layout == PlayerLayout.PIXEL -> {
                com.pulse.player.ui.theme.pixel.PixelPlayerLayout(s = s, vm = vm, onBack = vm::closeNowPlaying)
            }
            theme.layout == PlayerLayout.NAMIDA -> {
                com.pulse.player.ui.theme.namida.NamidaPlayerLayout(s = s, vm = vm, onBack = vm::closeNowPlaying)
            }
            theme.layout == PlayerLayout.FROSTED_GLASS -> {
                com.pulse.player.ui.theme.frosted.FrostedGlassPlayerLayout(s = s, vm = vm, onBack = vm::closeNowPlaying)
            }
            else -> StandardNowPlayingContent(vm = vm, s = s)
        }
    }
}

@Composable
private fun StandardNowPlayingContent(vm: MainViewModel, s: PlaybackUiState) {
    val ctx = LocalContext.current
    val fav by vm.isCurrentFavorite.collectAsStateWithLifecycle()
    val artworkAccent by vm.artworkAccent.collectAsStateWithLifecycle()
    val seekStyle by vm.seekStyle.collectAsStateWithLifecycle()
    val hiddenElements by vm.hiddenPlayerElements.collectAsStateWithLifecycle()
    val customButtonOrder by vm.customButtonOrder.collectAsStateWithLifecycle()
    val backdropBlur by vm.playerBackdropBlur.collectAsStateWithLifecycle()
    val backdropDim by vm.playerBackdropDim.collectAsStateWithLifecycle()
    val seekbarHeight by vm.playerSeekbarHeight.collectAsStateWithLifecycle()
    val spectrumEnabled by vm.nowPlayingSpectrumEnabled.collectAsStateWithLifecycle()
    val visualizerStyle by vm.visualizerStyle.collectAsStateWithLifecycle()
    val artworkTapAction by vm.artworkTapAction.collectAsStateWithLifecycle()
    val artworkLongPressAction by vm.artworkLongPressAction.collectAsStateWithLifecycle()
    val queue by vm.player.queue.collectAsStateWithLifecycle()
    val bookmarks by vm.bookmarksFor(s.mediaId).collectAsStateWithLifecycle(initialValue = emptyList())
    val bookmarkPositionsMs = remember(bookmarks) { bookmarks.map { it.positionMs } }
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var landscapeLyricsFullScreen by rememberSaveable { mutableStateOf(false) }
    var bookmarkManagerOpen by remember { mutableStateOf(false) }

    LaunchedEffect(showLyrics) {
        if (!showLyrics) landscapeLyricsFullScreen = false
    }

    BackHandler(enabled = showLyrics || landscapeLyricsFullScreen) {
        if (landscapeLyricsFullScreen) {
            landscapeLyricsFullScreen = false
        } else {
            showLyrics = false
        }
    }

    LaunchedEffect(s.mediaId) {
        s.artworkUri?.let { ArtworkLoader.load(ctx, it, 128) }
    }

    val seekHeightDp = when (seekbarHeight) {
        "COMPACT" -> 34.dp
        "BOLD" -> 56.dp
        else -> 44.dp
    }
    val audioEffectsActive = s.speed != 1f || s.pitchSemitones != 0f || s.abLoopStartMs != null || s.abLoopEndMs != null
    val abStartFrac = s.abLoopStartMs?.takeIf { s.durationMs > 0L }?.let { (it.toFloat() / s.durationMs).coerceIn(0f, 1f) }
    val abEndFrac = s.abLoopEndMs?.takeIf { s.durationMs > 0L }?.let { (it.toFloat() / s.durationMs).coerceIn(0f, 1f) }

    val npStyle = com.pulse.player.ui.theme.LocalNowPlayingStyle.current
    val backdropBrush = when (npStyle.backgroundStyle) {
        com.pulse.player.data.settings.NpBackgroundStyle.SOLID_AMOLED ->
            Brush.verticalGradient(listOf(Color.Black, Color.Black))
        com.pulse.player.data.settings.NpBackgroundStyle.MESH_GRADIENT ->
            Brush.linearGradient(
                listOf(
                    artworkAccent.copy(alpha = 0.34f),
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.24f),
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f),
                    Color.Black.copy(alpha = 0.65f)
                )
            )
        com.pulse.player.data.settings.NpBackgroundStyle.AMBIENT_GLOW ->
            Brush.radialGradient(
                listOf(
                    artworkAccent.copy(alpha = 0.38f),
                    artworkAccent.copy(alpha = 0.14f),
                    Color.Black.copy(alpha = 0.72f)
                )
            )
        com.pulse.player.data.settings.NpBackgroundStyle.BLURRED_ART ->
            Brush.verticalGradient(
                listOf(
                    artworkAccent.copy(alpha = backdropBlur.coerceIn(0f, 1f) * 0.14f),
                    Color.Black.copy(alpha = ((backdropDim - 0.15f).coerceIn(0f, 0.7f) * 0.55f))
                )
            )
    }
    AuroraBackground(accent = artworkAccent, modifier = Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(backdropBrush)
        )
        val reducedMotion = LocalReducedMotion.current
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val isTwoPane = (maxWidth >= 600.dp && maxWidth > maxHeight) || maxWidth >= 760.dp
            val isCompactHeight = !isTwoPane && maxHeight < 620.dp
            val nextTrack = queue.getOrNull(s.index + 1)

            if (isTwoPane) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .widthIn(max = 1120.dp)
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    var headerVerticalDrag by remember { mutableFloatStateOf(0f) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { headerVerticalDrag = 0f },
                                    onDragEnd = { headerVerticalDrag = 0f },
                                    onDragCancel = { headerVerticalDrag = 0f },
                                    onVerticalDrag = { _, dragAmount ->
                                        headerVerticalDrag += dragAmount
                                        if (headerVerticalDrag > 56f) {
                                            headerVerticalDrag = 0f
                                            vm.closeNowPlaying()
                                        }
                                    }
                                )
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = vm::closeNowPlaying, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.KeyboardArrowDown, "Collapse player", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(30.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        if ("lyrics_preview" !in hiddenElements) {
                            SongLyricsSegment(showLyrics) { showLyrics = it }
                        }
                        Spacer(Modifier.weight(1f))
                        if (showLyrics) {
                            IconButton(
                                onClick = { landscapeLyricsFullScreen = !landscapeLyricsFullScreen },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (landscapeLyricsFullScreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                    contentDescription = if (landscapeLyricsFullScreen) "Exit full-screen lyrics" else "Full-screen landscape lyrics",
                                    tint = if (landscapeLyricsFullScreen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        IconButton(onClick = { vm.openAudioControls() }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Speed, "Audio & Loop Controls", tint = if (audioEffectsActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        }
                        PlayerTopMenu(vm)
                    }

                    s.trackError?.let { trackErr ->
                        PlaybackErrorBanner(
                            error = trackErr,
                            onRetry = vm.player::retry,
                            onSkip = vm.player::skip,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }

                    if (showLyrics && landscapeLyricsFullScreen) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LyricsView(
                                vm = vm,
                                mediaId = s.mediaId,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = s.title.ifBlank { "No track selected" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = s.artist.ifBlank { "Unknown artist" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = vm.player::previous, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.SkipPrevious, "Previous track", tint = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Surface(
                                        onClick = vm.player::togglePlay,
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (s.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = if (s.isPlaying) "Pause" else "Play",
                                                tint = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                    IconButton(onClick = vm.player::skip, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.SkipNext, "Next track", tint = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(28.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(0.92f)
                                    .fillMaxHeight(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                StageWithDoubleTapFeedback(
                                    vm = vm,
                                    s = s,
                                    fav = fav,
                                    artworkAccent = artworkAccent,
                                    artworkTapAction = artworkTapAction,
                                    artworkLongPressAction = artworkLongPressAction,
                                    onToggleLyrics = { showLyrics = !showLyrics },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                )
                                Spacer(Modifier.height(10.dp))
                                AnimatedContent(
                                    targetState = s.mediaId ?: s.title,
                                    transitionSpec = {
                                        if (reducedMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                        else fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                                    },
                                    label = "np_title_wide"
                                ) { _ ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            s.title.ifBlank { "No track selected" },
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            s.artist.ifBlank { "Unknown artist" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                NowPlayingStatusBadges(vm = vm, s = s, fav = fav, hiddenElements = hiddenElements, audioEffectsActive = audioEffectsActive)
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1.08f)
                                    .fillMaxHeight()
                                    .let { mod -> if (showLyrics) mod else mod.verticalScroll(rememberScrollState()) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = if (showLyrics) Arrangement.SpaceBetween else Arrangement.Center
                            ) {
                                if (showLyrics) {
                                    LyricsView(
                                        vm = vm,
                                        mediaId = s.mediaId,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                } else if ("spectrum_visualizer" !in hiddenElements) {
                                    NowPlayingSpectrumVisualizer(
                                        isPlaying = s.isPlaying,
                                        enabled = spectrumEnabled,
                                        style = visualizerStyle,
                                        onCycleStyle = { vm.setVisualizerStyle(VisualizerStyle.next(visualizerStyle)) },
                                        onToggleEnabled = { vm.setNowPlayingSpectrumEnabled(!spectrumEnabled) }
                                    )
                                    Spacer(Modifier.height(12.dp))
                                }

                                SeekBar(
                                    position = vm.player.position,
                                    duration = s.durationMs,
                                    isPlaying = s.isPlaying,
                                    trackKey = s.mediaId ?: "default",
                                    bufferedMs = s.bufferedMs,
                                    enabled = s.canScrub,
                                    seekStyle = seekStyle,
                                    onSelectStyle = vm::setSeekStyle,
                                    showLabels = !showLyrics && "waveform_seek" !in hiddenElements,
                                    seekBarHeight = if (showLyrics) 34.dp else seekHeightDp,
                                    abStartFraction = abStartFrac,
                                    abEndFraction = abEndFrac,
                                    bookmarkPositionsMs = bookmarkPositionsMs,
                                    bookmarks = bookmarks,
                                    onManageBookmarks = { bookmarkManagerOpen = true },
                                    onSeek = vm.player::seekTo
                                )

                                Spacer(Modifier.height(if (showLyrics) 6.dp else 10.dp))
                                TransportRow(s = s, p = vm.player)
                                if (!showLyrics) {
                                    Spacer(Modifier.height(10.dp))
                                    NowPlayingQuickActionsRow(
                                        vm = vm,
                                        s = s,
                                        fav = fav,
                                        showLyrics = showLyrics,
                                        audioEffectsActive = audioEffectsActive,
                                        customButtonOrder = customButtonOrder,
                                        hiddenElements = hiddenElements,
                                        onToggleLyrics = { showLyrics = !showLyrics }
                                    )

                                    if ("queue_preview" !in hiddenElements && nextTrack != null) {
                                        Spacer(Modifier.height(8.dp))
                                        Surface(
                                            onClick = { vm.openQueue() },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                                Text("Up next: ${nextTrack.title}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .widthIn(max = 580.dp)
                        .then(if (isCompactHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    var headerVerticalDrag by remember { mutableFloatStateOf(0f) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { headerVerticalDrag = 0f },
                                    onDragEnd = { headerVerticalDrag = 0f },
                                    onDragCancel = { headerVerticalDrag = 0f },
                                    onVerticalDrag = { _, dragAmount ->
                                        headerVerticalDrag += dragAmount
                                        if (headerVerticalDrag > 56f) {
                                            headerVerticalDrag = 0f
                                            vm.closeNowPlaying()
                                        }
                                    }
                                )
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = vm::closeNowPlaying, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.KeyboardArrowDown, "Collapse player", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(30.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        if ("lyrics_preview" !in hiddenElements) {
                            SongLyricsSegment(showLyrics) { showLyrics = it }
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { vm.openAudioControls() }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Speed, "Audio & Loop Controls", tint = if (audioEffectsActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        }
                        PlayerTopMenu(vm)
                    }

                    Spacer(Modifier.height(12.dp))

                    s.trackError?.let { trackErr ->
                        PlaybackErrorBanner(
                            error = trackErr,
                            onRetry = vm.player::retry,
                            onSkip = vm.player::skip,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    if (showLyrics) {
                        LyricsView(
                            vm = vm,
                            mediaId = s.mediaId,
                            modifier = Modifier
                                .then(if (isCompactHeight) Modifier.height(240.dp) else Modifier.weight(1f))
                                .fillMaxWidth()
                        )
                    } else {
                        StageWithDoubleTapFeedback(
                            vm = vm,
                            s = s,
                            fav = fav,
                            artworkAccent = artworkAccent,
                            artworkTapAction = artworkTapAction,
                            artworkLongPressAction = artworkLongPressAction,
                            onToggleLyrics = { showLyrics = !showLyrics },
                            modifier = Modifier
                                .then(if (isCompactHeight) Modifier.height(220.dp) else Modifier.weight(1f))
                                .fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    AnimatedContent(
                        targetState = s.mediaId ?: s.title,
                        transitionSpec = {
                            if (reducedMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            else fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                        },
                        label = "np_title_portrait"
                    ) { _ ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                s.title.ifBlank { "No track selected" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                s.artist.ifBlank { "Unknown artist" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    NowPlayingStatusBadges(vm = vm, s = s, fav = fav, hiddenElements = hiddenElements, audioEffectsActive = audioEffectsActive)

                    if ("spectrum_visualizer" !in hiddenElements) {
                        Spacer(Modifier.height(8.dp))
                        NowPlayingSpectrumVisualizer(
                            isPlaying = s.isPlaying,
                            enabled = spectrumEnabled,
                            style = visualizerStyle,
                            onCycleStyle = { vm.setVisualizerStyle(VisualizerStyle.next(visualizerStyle)) },
                            onToggleEnabled = { vm.setNowPlayingSpectrumEnabled(!spectrumEnabled) }
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    SeekBar(
                        position = vm.player.position,
                        duration = s.durationMs,
                        isPlaying = s.isPlaying,
                        trackKey = s.mediaId ?: "default",
                        bufferedMs = s.bufferedMs,
                        enabled = s.canScrub,
                        seekStyle = seekStyle,
                        onSelectStyle = vm::setSeekStyle,
                        showLabels = "waveform_seek" !in hiddenElements,
                        seekBarHeight = seekHeightDp,
                        abStartFraction = abStartFrac,
                        abEndFraction = abEndFrac,
                        bookmarkPositionsMs = bookmarkPositionsMs,
                        bookmarks = bookmarks,
                        onManageBookmarks = { bookmarkManagerOpen = true },
                        onSeek = vm.player::seekTo
                    )

                    Spacer(Modifier.height(14.dp))
                    TransportRow(s = s, p = vm.player)
                    Spacer(Modifier.height(16.dp))

                    NowPlayingQuickActionsRow(
                        vm = vm,
                        s = s,
                        fav = fav,
                        showLyrics = showLyrics,
                        audioEffectsActive = audioEffectsActive,
                        customButtonOrder = customButtonOrder,
                        hiddenElements = hiddenElements,
                        onToggleLyrics = { showLyrics = !showLyrics }
                    )

                    if ("queue_preview" !in hiddenElements && nextTrack != null) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            onClick = { vm.openQueue() },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text("Up next: ${nextTrack.title}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    if (bookmarkManagerOpen && s.mediaId != null) {
        BookmarkManagerDialog(
            bookmarks = bookmarks,
            currentPositionMs = vm.player.position.value,
            onJump = vm.player::seekTo,
            onAddAtCurrent = { note -> vm.addBookmark(s.mediaId, vm.player.position.value, note) },
            onUpdateLabel = vm::updateBookmarkLabel,
            onDelete = vm::deleteBookmark,
            onDismiss = { bookmarkManagerOpen = false }
        )
    }
}

@Composable
private fun StageWithDoubleTapFeedback(
    vm: MainViewModel,
    s: PlaybackUiState,
    fav: Boolean,
    artworkAccent: Color,
    artworkTapAction: ArtworkGestureAction,
    artworkLongPressAction: ArtworkGestureAction,
    onToggleLyrics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tapHaptic = LocalHapticFeedback.current
    var tapFeedbackLabel by remember { mutableStateOf<String?>(null) }
    var tapFeedbackNonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(tapFeedbackNonce) {
        if (tapFeedbackNonce > 0) {
            delay(750)
            tapFeedbackLabel = null
        }
    }

    BoxWithConstraints(
        modifier = modifier.pointerInput(s.mediaId, s.canScrub, artworkTapAction, artworkLongPressAction, s.isPlaying, fav) {
            detectTapGestures(
                onTap = if (artworkTapAction != ArtworkGestureAction.NONE) {
                    {
                        tapHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val feedback = performArtworkGestureAction(
                            action = artworkTapAction,
                            vm = vm,
                            wasPlaying = s.isPlaying,
                            wasFavorite = fav,
                            onToggleLyrics = onToggleLyrics
                        )
                        if (feedback != null) {
                            tapFeedbackLabel = feedback
                            tapFeedbackNonce++
                        }
                    }
                } else null,
                onLongPress = if (artworkLongPressAction != ArtworkGestureAction.NONE) {
                    {
                        tapHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val feedback = performArtworkGestureAction(
                            action = artworkLongPressAction,
                            vm = vm,
                            wasPlaying = s.isPlaying,
                            wasFavorite = fav,
                            onToggleLyrics = onToggleLyrics
                        )
                        if (feedback != null) {
                            tapFeedbackLabel = feedback
                            tapFeedbackNonce++
                        }
                    }
                } else null,
                onDoubleTap = { offset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    when {
                        offset.x < w * 0.34f -> if (vm.player.skipBy(-10_000L)) {
                            tapHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            tapFeedbackLabel = "-10s"
                            tapFeedbackNonce++
                        }
                        offset.x > w * 0.66f -> if (vm.player.skipBy(10_000L)) {
                            tapHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            tapFeedbackLabel = "+10s"
                            tapFeedbackNonce++
                        }
                        else -> {
                            tapHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            vm.toggleFavoriteCurrent()
                            tapFeedbackLabel = if (!fav) "Favourited" else "Unfavourited"
                            tapFeedbackNonce++
                        }
                    }
                }
            )
        },
        contentAlignment = Alignment.Center
    ) {
        PlayerThemeHost(vm, s, artworkAccent)
        AnimatedVisibility(
            visible = tapFeedbackLabel != null,
            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.85f, animationSpec = tween(120)),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.9f, animationSpec = tween(180)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val label = tapFeedbackLabel.orEmpty()
            val icon = when (label) {
                "-10s" -> Icons.Rounded.FastRewind
                "+10s" -> Icons.Rounded.FastForward
                "Paused" -> Icons.Rounded.Pause
                "Playing" -> Icons.Rounded.PlayArrow
                else -> Icons.Rounded.Favorite
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                tonalElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text(label, style = MaterialTheme.typography.titleSmall.merge(TabularMono), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
