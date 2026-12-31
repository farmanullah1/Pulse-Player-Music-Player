package com.pulse.player.ui.screens.layouts

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.components.PlaybackErrorBanner
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.TabularMono

@Composable
internal fun UpperPlayerSection(
    uiState: AtmosphericQueueUiState,
    showLyrics: Boolean,
    onSelectTab: (Boolean) -> Unit,
    lyricsContent: @Composable () -> Unit,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onSeek: (Float) -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenMenu: () -> Unit,
    onCollapse: () -> Unit,
    onOpenSleep: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenAudioControls: () -> Unit,
    onRetry: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    coverShape: String = "ROUNDED",
    artworkGlow: Boolean = true,
    swipeSkip: Boolean = true,
    seekbarHeight: String = "MEDIUM",
    cornerRadiusDp: Int = 16,
    onArtworkTap: (() -> Unit)? = null,
    onArtworkLongPress: (() -> Unit)? = null
) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    var verticalDragAccumulated by remember { mutableFloatStateOf(0f) }
    var collapseTriggered by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        val upperMaxHeight = maxHeight
        val isCompactUpper = upperMaxHeight < 290.dp
        val isUltraCompactUpper = upperMaxHeight < 252.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = if (isCompactUpper) 0.dp else 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (isCompactUpper) 48.dp else 50.dp)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                verticalDragAccumulated = 0f
                                collapseTriggered = false
                            },
                            onVerticalDrag = { _, dragAmount ->
                                if (!collapseTriggered) {
                                    verticalDragAccumulated += dragAmount
                                    if (verticalDragAccumulated > 48f) {
                                        collapseTriggered = true
                                        onCollapse()
                                    }
                                }
                            },
                            onDragEnd = { verticalDragAccumulated = 0f },
                            onDragCancel = { verticalDragAccumulated = 0f }
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("minimize_player_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                SongLyricsTabs(
                    showLyrics = showLyrics,
                    onSelectTab = onSelectTab,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onOpenTheme,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("player_theme_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Checkroom,
                        contentDescription = "Player theme & layout",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("player_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More player options",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (showLyrics) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    lyricsContent()
                }
            } else {
                var swipeAccumulated by remember { mutableFloatStateOf(0f) }
                var swipeHandled by remember { mutableStateOf(false) }
                var showInlineThumb by remember { mutableStateOf(true) }

                val stageGestureMod = if (swipeSkip) {
                    Modifier.pointerInput(uiState.title, uiState.artist, swipeSkip) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                swipeAccumulated = 0f
                                swipeHandled = false
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                if (!swipeHandled) {
                                    swipeAccumulated += dragAmount
                                    if (swipeAccumulated <= -84f) {
                                        swipeHandled = true
                                        change.consume()
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNextClick()
                                    } else if (swipeAccumulated >= 84f) {
                                        swipeHandled = true
                                        change.consume()
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPreviousClick()
                                    }
                                }
                            },
                            onDragEnd = { swipeAccumulated = 0f },
                            onDragCancel = { swipeAccumulated = 0f }
                        )
                    }
                } else {
                    Modifier
                }
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .then(stageGestureMod),
                    contentAlignment = Alignment.Center
                ) {
                    val availableHeight = maxHeight
                    val hasLargeStage = availableHeight >= 110.dp && uiState.error == null
                    val hasPillRoom = availableHeight >= 34.dp
                    showInlineThumb = !hasLargeStage
                    val artSize = when {
                        availableHeight >= 175.dp -> 118.dp
                        availableHeight >= 135.dp -> 88.dp
                        else -> 68.dp
                    }
                    val npStyle = com.pulse.player.ui.theme.LocalNowPlayingStyle.current
                    val isVinyl = npStyle.artworkShape == com.pulse.player.data.settings.NpArtworkShape.VINYL || coverShape == "VINYL_DISC"
                    val stageRadius = when {
                        npStyle.artworkShape == com.pulse.player.data.settings.NpArtworkShape.CIRCLE || isVinyl || coverShape == "CIRCLE" -> artSize / 2
                        npStyle.artworkShape == com.pulse.player.data.settings.NpArtworkShape.SQUARE || coverShape == "SQUARE" -> 4.dp
                        coverShape == "POSTER" -> 6.dp
                        else -> cornerRadiusDp.coerceIn(8, 24).dp
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(
                            if (availableHeight < 140.dp) 4.dp else 10.dp,
                            Alignment.CenterVertically
                        )
                    ) {
                        if (uiState.error != null) {
                            PlaybackErrorBanner(
                                error = uiState.error,
                                onRetry = onRetry,
                                onSkip = onSkip
                            )
                        } else if (hasLargeStage) {
                            Box(
                                modifier = Modifier
                                    .size(artSize)
                                    .shadow(
                                        elevation = if (artworkGlow) 20.dp else 12.dp,
                                        shape = RoundedCornerShape(stageRadius),
                                        ambientColor = if (artworkGlow) ActiveAmber else Color.Black,
                                        spotColor = if (artworkGlow) ActiveAmber else Color.Black
                                    )
                                    .clip(RoundedCornerShape(stageRadius))
                                    .border(
                                        width = if (isVinyl) 6.dp else if (artworkGlow) 1.5.dp else 1.dp,
                                        color = when {
                                            isVinyl -> Color.Black.copy(alpha = 0.82f)
                                            artworkGlow -> ActiveAmber.copy(alpha = 0.48f)
                                            else -> Color.White.copy(alpha = 0.16f)
                                        },
                                        shape = RoundedCornerShape(stageRadius)
                                    )
                                    .pointerInput(uiState.isFavorite, onArtworkTap, onArtworkLongPress) {
                                        detectTapGestures(
                                            onTap = onArtworkTap?.let { tapCb ->
                                                {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    tapCb()
                                                }
                                            },
                                            onLongPress = onArtworkLongPress?.let { longCb ->
                                                {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    longCb()
                                                }
                                            },
                                            onDoubleTap = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onToggleFavorite()
                                            }
                                        )
                                    }
                                    .testTag("artwork_card"),
                                contentAlignment = Alignment.Center
                            ) {
                                Artwork(
                                    uri = uiState.artworkUri,
                                    size = artSize,
                                    radius = stageRadius,
                                    px = 320
                                )
                                if (isVinyl) {
                                    Box(
                                        modifier = Modifier
                                            .size(artSize * 0.72f)
                                            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF0E0F14))
                                            .border(1.5.dp, ActiveAmber.copy(alpha = 0.8f), CircleShape)
                                    )
                                }
                            }
                        }

                        if (hasPillRoom) {
                            AudioStatusPills(
                                uiState = uiState,
                                onOpenAudioControls = onOpenAudioControls,
                                onOpenSleep = onOpenSleep
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("shuffle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = if (uiState.shuffleEnabled) "Shuffle on" else "Shuffle off",
                            tint = if (uiState.shuffleEnabled) Color.White else Color.White.copy(alpha = 0.45f),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    if (showInlineThumb) {
                        val inlineThumbRadius = when (coverShape) {
                            "CIRCLE", "VINYL_DISC" -> 20.dp
                            "SQUARE" -> 3.dp
                            "POSTER" -> 5.dp
                            else -> (cornerRadiusDp / 2).coerceIn(6, 14).dp
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(inlineThumbRadius))
                                .border(
                                    width = if (artworkGlow) 1.2.dp else 1.dp,
                                    color = if (artworkGlow) ActiveAmber.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(inlineThumbRadius)
                                )
                                .pointerInput(uiState.isFavorite, onArtworkTap, onArtworkLongPress) {
                                    detectTapGestures(
                                        onTap = onArtworkTap?.let { tapCb ->
                                            {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                tapCb()
                                            }
                                        },
                                        onLongPress = onArtworkLongPress?.let { longCb ->
                                            {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                longCb()
                                            }
                                        },
                                        onDoubleTap = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onToggleFavorite()
                                        }
                                    )
                                }
                                .testTag("artwork_card")
                        ) {
                            Artwork(
                                uri = uiState.artworkUri,
                                size = 40.dp,
                                radius = inlineThumbRadius,
                                px = 128
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = if (showInlineThumb) 2.dp else 10.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = uiState.title.ifBlank { "No track selected" },
                            color = Color.White,
                            fontSize = if (showInlineThumb) 17.sp else 19.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (reducedMotion) Modifier else Modifier.basicMarquee())
                        )
                        Spacer(Modifier.height(1.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = uiState.artist.ifBlank { "Unknown artist" },
                                color = Color.White.copy(alpha = 0.74f),
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (showInlineThumb && uiState.codec.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable(onClick = onOpenAudioControls),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.14f))
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = uiState.codec,
                                            color = ActiveAmber,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelSmall.merge(TabularMono)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("repeat_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.repeatMode == Player.REPEAT_MODE_ONE) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            },
                            contentDescription = when (uiState.repeatMode) {
                                Player.REPEAT_MODE_ONE -> "Repeat one active"
                                Player.REPEAT_MODE_ALL -> "Repeat all active"
                                else -> "Repeat off"
                            },
                            tint = if (uiState.repeatMode != Player.REPEAT_MODE_OFF) {
                                Color.White
                            } else {
                                Color.White.copy(alpha = 0.45f)
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                if (!isCompactUpper) {
                    Spacer(Modifier.height(4.dp))
                }

                ThinWhiteScrubber(
                    progress = uiState.progress,
                    elapsedTime = uiState.elapsedTime,
                    totalDuration = uiState.totalDuration,
                    abStartFraction = uiState.abStartFraction,
                    abEndFraction = uiState.abEndFraction,
                    onSeek = onSeek,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    compact = isCompactUpper,
                    seekbarHeight = seekbarHeight,
                    trackKey = uiState.trackKey,
                    positionMs = uiState.positionMs,
                    durationMs = uiState.durationMs,
                    bufferedFraction = uiState.bufferedFraction,
                    enabled = uiState.canScrub
                )

                if (!isCompactUpper) {
                    Spacer(Modifier.height(2.dp))
                }
            }

            PlaybackControls(
                isPlaying = uiState.isPlaying,
                playButtonSize = when {
                    isUltraCompactUpper -> 48.dp
                    isCompactUpper -> 52.dp
                    else -> 58.dp
                },
                onPlayPauseClick = onPlayPauseClick,
                onPreviousClick = onPreviousClick,
                onNextClick = onNextClick
            )

            if (!isCompactUpper) {
                Spacer(Modifier.height(2.dp))
            }

            QuickActions(
                uiState = uiState,
                onToggleFavorite = onToggleFavorite,
                onOpenSleep = onOpenSleep,
                onAddToPlaylist = onAddToPlaylist,
                onOpenQueue = onOpenQueue,
                onOpenEqualizer = onOpenEqualizer
            )

            if (!isCompactUpper) {
                Spacer(Modifier.height(2.dp))
            }
        }
    }
}
