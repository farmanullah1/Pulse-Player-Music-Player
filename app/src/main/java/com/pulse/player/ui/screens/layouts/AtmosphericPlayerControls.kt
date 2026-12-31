package com.pulse.player.ui.screens.layouts

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun PlaybackControls(
    isPlaying: Boolean,
    playButtonSize: Dp = 58.dp,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onPreviousClick,
            modifier = Modifier
                .size(52.dp)
                .testTag("previous_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous track",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }

        val npStyle = com.pulse.player.ui.theme.LocalNowPlayingStyle.current
        val playShape = when (npStyle.playButtonShape) {
            com.pulse.player.data.settings.NpPlayButtonShape.CIRCLE -> CircleShape
            com.pulse.player.data.settings.NpPlayButtonShape.SQUIRCLE -> androidx.compose.foundation.shape.RoundedCornerShape(18.dp)
            com.pulse.player.data.settings.NpPlayButtonShape.ROUNDED_SQUARE -> androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
            com.pulse.player.data.settings.NpPlayButtonShape.CAPSULE -> androidx.compose.foundation.shape.RoundedCornerShape(50)
        }
        val playWidth = if (npStyle.playButtonShape == com.pulse.player.data.settings.NpPlayButtonShape.CAPSULE) {
            playButtonSize + 20.dp
        } else {
            playButtonSize
        }
        FilledIconButton(
            onClick = onPlayPauseClick,
            modifier = Modifier
                .size(width = playWidth, height = playButtonSize)
                .testTag("play_pause_button"),
            shape = playShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = Color.White.copy(alpha = 0.16f),
                contentColor = Color.White
            )
        ) {
            AnimatedContent(
                targetState = isPlaying,
                transitionSpec = {
                    (fadeIn(tween(150)) + scaleIn(initialScale = 0.85f, animationSpec = tween(150)))
                        .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.85f, animationSpec = tween(120)))
                },
                label = "play-pause-morph"
            ) { playing ->
                Icon(
                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playing) "Pause" else "Play",
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        IconButton(
            onClick = onNextClick,
            modifier = Modifier
                .size(56.dp)
                .testTag("next_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Next track",
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

@Composable
internal fun QuickActions(
    uiState: AtmosphericQueueUiState,
    onToggleFavorite: () -> Unit,
    onOpenSleep: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier
                .size(48.dp)
                .testTag("favorite_button")
        ) {
            Icon(
                imageVector = if (uiState.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (uiState.isFavorite) "Remove from favorites" else "Add to favorites",
                tint = if (uiState.isFavorite) FavoriteRose else Color.White,
                modifier = Modifier.size(23.dp)
            )
        }
        IconButton(
            onClick = onOpenSleep,
            modifier = Modifier
                .size(48.dp)
                .testTag("sleep_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Alarm,
                contentDescription = "Sleep timer",
                tint = if (uiState.sleepActive) ActiveAmber else Color.White,
                modifier = Modifier.size(23.dp)
            )
        }
        IconButton(
            onClick = onAddToPlaylist,
            modifier = Modifier
                .size(48.dp)
                .testTag("add_to_playlist_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                contentDescription = "Add to playlist",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        IconButton(
            onClick = onOpenQueue,
            modifier = Modifier
                .size(48.dp)
                .testTag("queue_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                contentDescription = "Queue list",
                tint = Color.White,
                modifier = Modifier.size(25.dp)
            )
        }
        IconButton(
            onClick = onOpenEqualizer,
            modifier = Modifier
                .size(48.dp)
                .testTag("equalizer_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Equalizer",
                tint = Color.White,
                modifier = Modifier
                    .size(23.dp)
                    .graphicsLayer { rotationZ = 90f }
            )
        }
    }
}
