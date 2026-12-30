package com.pulse.player.ui.theme.frosted

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import com.pulse.player.data.lyrics.Lrc
import com.pulse.player.ui.viewmodel.ResolvedLyrics
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CenterFocusWeak
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.ArtworkGestureAction
import com.pulse.player.data.settings.VisualizerStyle
import com.pulse.player.playback.PlaybackUiState
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.components.DynamicBlurBackdrop
import com.pulse.player.ui.components.NowPlayingSpectrumVisualizer
import com.pulse.player.ui.components.PlaybackErrorBanner
import com.pulse.player.ui.components.BookmarkManagerDialog
import com.pulse.player.ui.components.glassTopSheen
import com.pulse.player.ui.components.subtleFilmGrain
import com.pulse.player.ui.screens.LyricsView
import com.pulse.player.ui.screens.NowPlayingQuickActionsRow
import com.pulse.player.ui.screens.NowPlayingStatusBadges
import com.pulse.player.ui.screens.PlayerTopMenu
import com.pulse.player.ui.screens.SeekBar
import com.pulse.player.ui.screens.SongLyricsSegment
import com.pulse.player.ui.screens.TransportRow
import com.pulse.player.ui.screens.performArtworkGestureAction
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay

/**
 * Frosted glassmorphism Now Playing skin with a live multi-color dynamic blur
 * backdrop synced to the active track's album art.
 */
@Composable
fun FrostedGlassPlayerLayout(
    s: PlaybackUiState,
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val fav by vm.isCurrentFavorite.collectAsStateWithLifecycle()
    val palette by vm.artworkPalette.collectAsStateWithLifecycle()
    val seekStyle by vm.seekStyle.collectAsStateWithLifecycle()
    val hiddenElements by vm.hiddenPlayerElements.collectAsStateWithLifecycle()
    val customButtonOrder by vm.customButtonOrder.collectAsStateWithLifecycle()
    val backdropBlur by vm.playerBackdropBlur.collectAsStateWithLifecycle()
    val backdropDim by vm.playerBackdropDim.collectAsStateWithLifecycle()
    val seekbarHeight by vm.playerSeekbarHeight.collectAsStateWithLifecycle()
    val cornerRadiusDp by vm.cornerRadiusDp.collectAsStateWithLifecycle()
    val coverShape by vm.playerCoverShape.collectAsStateWithLifecycle()
    val artworkGlow by vm.playerArtworkGlow.collectAsStateWithLifecycle()
    val swipeSkip by vm.playerSwipeSkip.collectAsStateWithLifecycle()
    val spectrumEnabled by vm.nowPlayingSpectrumEnabled.collectAsStateWithLifecycle()
    val visualizerStyle by vm.visualizerStyle.collectAsStateWithLifecycle()
    val artworkTapAction by vm.artworkTapAction.collectAsStateWithLifecycle()
    val artworkLongPressAction by vm.artworkLongPressAction.collectAsStateWithLifecycle()
    val queue by vm.player.queue.collectAsStateWithLifecycle()
    val bookmarks by vm.bookmarksFor(s.mediaId).collectAsStateWithLifecycle(initialValue = emptyList())
    val bookmarkPositionsMs = remember(bookmarks) { bookmarks.map { it.positionMs } }
    val frostedBlur by vm.frostedBlurIntensity.collectAsStateWithLifecycle()
    val frostedTint by vm.frostedTintAlpha.collectAsStateWithLifecycle()
    val reducedMotion = LocalReducedMotion.current

    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var focusMode by rememberSaveable { mutableStateOf(false) }
    var bookmarkManagerOpen by remember { mutableStateOf(false) }

    BackHandler(enabled = showLyrics) {
        showLyrics = false
    }

    val accentColor by animateColorAsState(
        targetValue = palette.primary,
        animationSpec = tween(if (reducedMotion) 0 else 550),
        label = "frosted_accent"
    )
    val secondaryColor by animateColorAsState(
        targetValue = palette.secondary,
        animationSpec = tween(if (reducedMotion) 0 else 550),
        label = "frosted_secondary"
    )

    val audioEffectsActive = s.speed != 1f || s.pitchSemitones != 0f || s.abLoopStartMs != null || s.abLoopEndMs != null
    val abStartFrac = s.abLoopStartMs?.takeIf { s.durationMs > 0L }?.let { (it.toFloat() / s.durationMs).coerceIn(0f, 1f) }
    val abEndFrac = s.abLoopEndMs?.takeIf { s.durationMs > 0L }?.let { (it.toFloat() / s.durationMs).coerceIn(0f, 1f) }
    val seekHeightDp = when (seekbarHeight) {
        "COMPACT" -> 34.dp
        "BOLD" -> 56.dp
        else -> 44.dp
    }
    val artRadius = when (coverShape) {
        "CIRCLE", "VINYL_DISC" -> 180.dp
        "SQUARE" -> 8.dp
        "POSTER" -> 16.dp
        else -> cornerRadiusDp.coerceIn(14, 30).dp
    }
    val nextTrack = queue.getOrNull(s.index + 1)

    // Translucent frosted panel border & tint derived from album art colors
    val glassCardBorder = remember(accentColor, secondaryColor) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.36f),
                accentColor.copy(alpha = 0.32f),
                Color.White.copy(alpha = 0.12f),
                secondaryColor.copy(alpha = 0.24f)
            )
        )
    }
    val glassCardFill = remember(accentColor, palette.deepBase, frostedTint) {
        val topAlpha = (frostedTint * 0.68f).coerceIn(0.06f, 0.34f)
        val bottomAlpha = (0.24f + frostedTint * 0.85f).coerceIn(0.28f, 0.66f)
        Brush.verticalGradient(
            colors = listOf(
                lerp(Color.White, accentColor, 0.24f).copy(alpha = topAlpha),
                lerp(palette.deepBase, accentColor, 0.14f).copy(alpha = bottomAlpha)
            )
        )
    }

    val effectiveBlur = ((backdropBlur + frostedBlur) * 0.5f).coerceIn(0.20f, 1f)
    DynamicBlurBackdrop(
        artworkUri = s.artworkUri,
        palette = palette,
        blurStrength = effectiveBlur,
        dimStrength = backdropDim.coerceIn(0.22f, 0.78f),
        animate = true,
        lightAdaptive = false,
        modifier = Modifier
            .fillMaxSize()
            .testTag("frosted_glass_player_root")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val isTwoPane = (maxWidth >= 600.dp && maxWidth > maxHeight) || maxWidth >= 760.dp
            val isCompactHeight = !isTwoPane && maxHeight < 660.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1120.dp)
                    .padding(horizontal = if (isTwoPane) 24.dp else 18.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FrostedTopBar(
                    showLyrics = showLyrics,
                    showLyricsToggle = "lyrics_preview" !in hiddenElements,
                    audioEffectsActive = audioEffectsActive,
                    focusMode = focusMode,
                    onToggleFocusMode = { focusMode = !focusMode },
                    onBack = onBack,
                    onSelectLyrics = { showLyrics = it },
                    onOpenAudioControls = vm::openAudioControls,
                    vm = vm
                )

                s.trackError?.let { trackErr ->
                    PlaybackErrorBanner(
                        error = trackErr,
                        onRetry = vm.player::retry,
                        onSkip = vm.player::skip,
                        modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
                    )
                }

                if (isTwoPane) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FrostedArtworkStage(
                            vm = vm,
                            s = s,
                            fav = fav,
                            showLyrics = showLyrics,
                            artRadius = artRadius,
                            accentColor = accentColor,
                            artworkGlow = artworkGlow,
                            swipeSkip = swipeSkip,
                            artworkTapAction = artworkTapAction,
                            artworkLongPressAction = artworkLongPressAction,
                            glassCardBorder = glassCardBorder,
                            glassCardFill = glassCardFill,
                            onToggleLyrics = { showLyrics = !showLyrics },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        FrostedControlsConsole(
                            vm = vm,
                            s = s,
                            fav = fav,
                            accentColor = accentColor,
                            showLyrics = showLyrics,
                            hiddenElements = hiddenElements,
                            customButtonOrder = customButtonOrder,
                            audioEffectsActive = audioEffectsActive,
                            spectrumEnabled = spectrumEnabled,
                            visualizerStyle = visualizerStyle,
                            seekStyle = seekStyle,
                            seekHeightDp = seekHeightDp,
                            abStartFrac = abStartFrac,
                            abEndFrac = abEndFrac,
                            bookmarkPositionsMs = bookmarkPositionsMs,
                            bookmarks = bookmarks,
                            nextTrackTitle = nextTrack?.title,
                            focusMode = focusMode,
                            glassCardBorder = glassCardBorder,
                            glassCardFill = glassCardFill,
                            onToggleLyrics = { showLyrics = !showLyrics },
                            onManageBookmarks = { bookmarkManagerOpen = true },
                            modifier = Modifier
                                .weight(1.05f)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .then(if (isCompactHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Spacer(Modifier.height(2.dp))
                        FrostedArtworkStage(
                            vm = vm,
                            s = s,
                            fav = fav,
                            showLyrics = showLyrics,
                            artRadius = artRadius,
                            accentColor = accentColor,
                            artworkGlow = artworkGlow,
                            swipeSkip = swipeSkip,
                            artworkTapAction = artworkTapAction,
                            artworkLongPressAction = artworkLongPressAction,
                            glassCardBorder = glassCardBorder,
                            glassCardFill = glassCardFill,
                            onToggleLyrics = { showLyrics = !showLyrics },
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (isCompactHeight) Modifier.height(230.dp) else Modifier.weight(1f))
                        )
                        FrostedControlsConsole(
                            vm = vm,
                            s = s,
                            fav = fav,
                            accentColor = accentColor,
                            showLyrics = showLyrics,
                            hiddenElements = hiddenElements,
                            customButtonOrder = customButtonOrder,
                            audioEffectsActive = audioEffectsActive,
                            spectrumEnabled = spectrumEnabled,
                            visualizerStyle = visualizerStyle,
                            seekStyle = seekStyle,
                            seekHeightDp = seekHeightDp,
                            abStartFrac = abStartFrac,
                            abEndFrac = abEndFrac,
                            bookmarkPositionsMs = bookmarkPositionsMs,
                            bookmarks = bookmarks,
                            nextTrackTitle = nextTrack?.title,
                            focusMode = focusMode,
                            glassCardBorder = glassCardBorder,
                            glassCardFill = glassCardFill,
                            onToggleLyrics = { showLyrics = !showLyrics },
                            onManageBookmarks = { bookmarkManagerOpen = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(4.dp))
                    }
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
private fun FrostedTopBar(
    showLyrics: Boolean,
    showLyricsToggle: Boolean,
    audioEffectsActive: Boolean,
    focusMode: Boolean,
    onToggleFocusMode: () -> Unit,
    onBack: () -> Unit,
    onSelectLyrics: (Boolean) -> Unit,
    onOpenAudioControls: () -> Unit,
    vm: MainViewModel
) {
    var dragDy by remember { mutableFloatStateOf(0f) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragDy = 0f },
                    onDragEnd = { dragDy = 0f },
                    onDragCancel = { dragDy = 0f },
                    onVerticalDrag = { _, delta ->
                        dragDy += delta
                        if (dragDy > 56f) {
                            dragDy = 0f
                            onBack()
                        }
                    }
                )
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.12f),
            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f)),
            modifier = Modifier
                .size(48.dp)
                .testTag("frosted_collapse_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Collapse player",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Spacer(Modifier.weight(1f))
        if (showLyricsToggle) {
            SongLyricsSegment(showLyrics = showLyrics, onSelect = onSelectLyrics)
        }
        Spacer(Modifier.weight(1f))
        IconButton(
            onClick = onToggleFocusMode,
            modifier = Modifier
                .size(48.dp)
                .testTag("frosted_focus_mode_button")
        ) {
            Icon(
                imageVector = if (focusMode) Icons.Rounded.CenterFocusStrong else Icons.Rounded.CenterFocusWeak,
                contentDescription = if (focusMode) "Exit focus mode" else "Minimal focus mode",
                tint = if (focusMode) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.88f)
            )
        }
        if (!focusMode) {
            IconButton(
                onClick = vm::openAmbientMixer,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("frosted_soundscapes_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Spa,
                    contentDescription = "Ambient soundscapes mixer",
                    tint = Color.White.copy(alpha = 0.9f)
                )
            }
            IconButton(
                onClick = vm::openBedsideVisualizer,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("frosted_bedside_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Visibility,
                    contentDescription = "Fullscreen bedside visualizer clock",
                    tint = Color.White.copy(alpha = 0.9f)
                )
            }
            IconButton(
                onClick = onOpenAudioControls,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = "Audio & Loop Controls",
                    tint = if (audioEffectsActive) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.9f)
                )
            }
        }
        PlayerTopMenu(vm)
    }
}

@Composable
private fun FrostedArtworkStage(
    vm: MainViewModel,
    s: PlaybackUiState,
    fav: Boolean,
    showLyrics: Boolean,
    artRadius: androidx.compose.ui.unit.Dp,
    accentColor: Color,
    artworkGlow: Boolean,
    swipeSkip: Boolean,
    artworkTapAction: ArtworkGestureAction,
    artworkLongPressAction: ArtworkGestureAction,
    glassCardBorder: Brush,
    glassCardFill: Brush,
    onToggleLyrics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = remember { RoundedCornerShape(30.dp) }
    val haptics = LocalHapticFeedback.current
    var dragDx by remember { mutableFloatStateOf(0f) }
    var tapFeedbackLabel by remember { mutableStateOf<String?>(null) }
    var tapFeedbackNonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(tapFeedbackNonce) {
        if (tapFeedbackNonce > 0) {
            delay(750)
            tapFeedbackLabel = null
        }
    }

    Box(
        modifier = modifier
            .clip(cardShape)
            .background(glassCardFill)
            .glassTopSheen(strength = 1.05f)
            .subtleFilmGrain(alpha = 0.08f)
            .border(BorderStroke(1.dp, glassCardBorder), cardShape),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = showLyrics,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
            label = "frosted_stage_mode",
            modifier = Modifier.fillMaxSize()
        ) { lyricsMode ->
            if (lyricsMode) {
                LyricsView(
                    vm = vm,
                    mediaId = s.mediaId,
                    onDarkSurface = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                )
            } else {
                val gestureMod = Modifier
                    .fillMaxSize()
                    .then(
                        if (swipeSkip) {
                            Modifier.pointerInput(s.mediaId, swipeSkip) {
                                detectHorizontalDragGestures(
                                    onDragStart = { dragDx = 0f },
                                    onDragEnd = {
                                        if (dragDx < -80f) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            vm.player.next()
                                        } else if (dragDx > 80f) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            vm.player.previous()
                                        }
                                        dragDx = 0f
                                    },
                                    onDragCancel = { dragDx = 0f },
                                    onHorizontalDrag = { _, delta -> dragDx += delta }
                                )
                            }
                        } else Modifier
                    )
                    .pointerInput(s.mediaId, s.canScrub, artworkTapAction, artworkLongPressAction, s.isPlaying, fav) {
                        detectTapGestures(
                            onTap = if (artworkTapAction != ArtworkGestureAction.NONE) {
                                {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val msg = performArtworkGestureAction(
                                        action = artworkTapAction,
                                        vm = vm,
                                        wasPlaying = s.isPlaying,
                                        wasFavorite = fav,
                                        onToggleLyrics = onToggleLyrics
                                    )
                                    if (msg != null) {
                                        tapFeedbackLabel = msg
                                        tapFeedbackNonce++
                                    }
                                }
                            } else null,
                            onLongPress = if (artworkLongPressAction != ArtworkGestureAction.NONE) {
                                {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val msg = performArtworkGestureAction(
                                        action = artworkLongPressAction,
                                        vm = vm,
                                        wasPlaying = s.isPlaying,
                                        wasFavorite = fav,
                                        onToggleLyrics = onToggleLyrics
                                    )
                                    if (msg != null) {
                                        tapFeedbackLabel = msg
                                        tapFeedbackNonce++
                                    }
                                }
                            } else null,
                            onDoubleTap = { offset ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                when {
                                    offset.x < w * 0.34f -> if (vm.player.skipBy(-10_000L)) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        tapFeedbackLabel = "-10s"
                                        tapFeedbackNonce++
                                    }
                                    offset.x > w * 0.66f -> if (vm.player.skipBy(10_000L)) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        tapFeedbackLabel = "+10s"
                                        tapFeedbackNonce++
                                    }
                                    else -> {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        vm.toggleFavoriteCurrent()
                                        tapFeedbackLabel = if (!fav) "Favourited" else "Unfavourited"
                                        tapFeedbackNonce++
                                    }
                                }
                            }
                        )
                    }

                BoxWithConstraints(
                    modifier = gestureMod
                        .drawBehind {
                            if (artworkGlow && size.width > 1f && size.height > 1f) {
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            accentColor.copy(alpha = 0.28f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        radius = minOf(size.width, size.height) * 0.54f
                                    )
                                )
                            }
                        }
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val artSize = minOf(maxWidth, maxHeight).coerceIn(136.dp, 292.dp)
                    val reducedMotion = LocalReducedMotion.current
                    val artScale by animateFloatAsState(
                        targetValue = if (s.isPlaying) 1f else 0.945f,
                        animationSpec = if (reducedMotion) tween(0) else spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "frosted_art_breath"
                    )
                    Artwork(
                        uri = s.artworkUri,
                        size = artSize,
                        radius = artRadius,
                        px = 512,
                        shadowElevation = if (s.isPlaying) 22.dp else 12.dp,
                        showSpecSheen = true,
                        modifier = Modifier.graphicsLayer {
                            scaleX = artScale
                            scaleY = artScale
                        }
                    )
                }
            }
        }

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
                color = Color.Black.copy(alpha = 0.62f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(icon, null, tint = accentColor, modifier = Modifier.size(20.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall.merge(TabularMono),
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun FrostedControlsConsole(
    vm: MainViewModel,
    s: PlaybackUiState,
    fav: Boolean,
    accentColor: Color,
    showLyrics: Boolean,
    hiddenElements: Set<String>,
    customButtonOrder: List<String>,
    audioEffectsActive: Boolean,
    spectrumEnabled: Boolean,
    visualizerStyle: VisualizerStyle,
    seekStyle: com.pulse.player.data.settings.SeekStylePreset,
    seekHeightDp: androidx.compose.ui.unit.Dp,
    abStartFrac: Float?,
    abEndFrac: Float?,
    bookmarkPositionsMs: List<Long>,
    bookmarks: List<com.pulse.player.data.db.BookmarkEntity>,
    nextTrackTitle: String?,
    focusMode: Boolean,
    glassCardBorder: Brush,
    glassCardFill: Brush,
    onToggleLyrics: () -> Unit,
    onManageBookmarks: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val consoleShape = remember { RoundedCornerShape(28.dp) }

    Column(
        modifier = modifier
            .clip(consoleShape)
            .background(glassCardFill)
            .glassTopSheen(strength = 0.9f)
            .subtleFilmGrain(alpha = 0.08f)
            .border(BorderStroke(1.dp, glassCardBorder), consoleShape)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedContent(
            targetState = s.mediaId ?: s.title,
            transitionSpec = {
                if (reducedMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                else fadeIn(tween(220)) togetherWith fadeOut(tween(150))
            },
            label = "frosted_track_meta"
        ) { _ ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = s.title.ifBlank { "No track selected" },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (reducedMotion) Modifier else Modifier.basicMarquee()
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = s.artist.ifBlank { "Unknown artist" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.74f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        AnimatedVisibility(visible = !focusMode && !showLyrics && "lyrics_preview" !in hiddenElements) {
            InlineSyncedLyricStrip(
                vm = vm,
                mediaId = s.mediaId,
                accentColor = accentColor,
                onTapOpenLyrics = onToggleLyrics
            )
        }

        AnimatedVisibility(visible = !focusMode) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                NowPlayingStatusBadges(
                    vm = vm,
                    s = s,
                    fav = fav,
                    hiddenElements = hiddenElements,
                    audioEffectsActive = audioEffectsActive
                )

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
            }
        }

        Spacer(Modifier.height(8.dp))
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
            onManageBookmarks = onManageBookmarks,
            onSeek = vm.player::seekTo
        )

        Spacer(Modifier.height(10.dp))
        TransportRow(s = s, p = vm.player)
        Spacer(Modifier.height(10.dp))

        AnimatedVisibility(visible = !focusMode) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                NowPlayingQuickActionsRow(
                    vm = vm,
                    s = s,
                    fav = fav,
                    showLyrics = showLyrics,
                    audioEffectsActive = audioEffectsActive,
                    customButtonOrder = customButtonOrder,
                    hiddenElements = hiddenElements,
                    onToggleLyrics = onToggleLyrics
                )

                if ("queue_preview" !in hiddenElements && !nextTrackTitle.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        onClick = vm::openQueue,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.10f),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("frosted_up_next_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Up next: $nextTrackTitle",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.84f),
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
private fun InlineSyncedLyricStrip(
    vm: MainViewModel,
    mediaId: String?,
    accentColor: Color,
    onTapOpenLyrics: () -> Unit
) {
    val trackFlow = remember(mediaId) { vm.observeTrackById(mediaId) }
    val track by trackFlow.collectAsStateWithLifecycle(initialValue = null)
    val resolvedFlow = remember(mediaId, track?.dataPath) {
        vm.observeResolvedLyrics(mediaId, track?.dataPath)
    }
    val resolved by resolvedFlow.collectAsStateWithLifecycle(initialValue = ResolvedLyrics())
    if (!resolved.isSynced || resolved.lines.isEmpty()) return

    val posMs by vm.player.position.collectAsStateWithLifecycle()
    val reducedMotion = LocalReducedMotion.current
    val activeIdx = remember(resolved.lines, posMs) {
        Lrc.activeIndex(resolved.lines, posMs)
    }
    val currentLine = resolved.lines.getOrNull(activeIdx)?.text?.trim().orEmpty()
        .ifBlank { resolved.lines.firstOrNull { it.text.isNotBlank() }?.text?.trim().orEmpty() }
    if (currentLine.isBlank()) return

    Surface(
        onClick = onTapOpenLyrics,
        shape = CircleShape,
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.28f)),
        modifier = Modifier
            .padding(top = 8.dp)
            .heightIn(min = 48.dp)
            .testTag("frosted_inline_lyric_strip")
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = currentLine,
                transitionSpec = {
                    if (reducedMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    else fadeIn(tween(220)) togetherWith fadeOut(tween(150))
                },
                label = "frosted_inline_lyric_line"
            ) { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

