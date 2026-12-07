package com.pulse.player.ui.screens.layouts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.TabularMono

@Composable
internal fun QueueTrackRow(
    track: Track,
    titleColor: Color,
    subtitleColor: Color,
    activeTileBg: Color,
    activeRowBg: Color,
    activeRowBorder: Color,
    menuIconTint: Color,
    onClick: () -> Unit,
    onOptions: () -> Unit
) {
    val subtitleText = remember(track.artist, track.album, track.duration) {
        val parts = listOfNotNull(
            track.artist.takeIf { it.isNotBlank() },
            track.album.takeIf { it.isNotBlank() }
        )
        if (parts.isNotEmpty()) parts.joinToString(" - ") else track.duration
    }

    val rowShape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .clip(rowShape)
            .then(
                if (track.isPlaying) {
                    Modifier
                        .background(activeRowBg)
                        .border(1.dp, activeRowBorder, rowShape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (track.isPlaying) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(activeTileBg),
                contentAlignment = Alignment.Center
            ) {
                EqualizerIndicator(color = ActiveAmber)
            }
        } else {
            Artwork(
                uri = track.artworkUri,
                size = 48.dp,
                radius = 8.dp,
                px = 128
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(
                text = track.title,
                color = if (track.isPlaying) ActiveAmber else titleColor,
                fontSize = 15.sp,
                fontWeight = if (track.isPlaying) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitleText,
                color = subtitleColor,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (track.duration.isNotBlank()) {
            Text(
                text = track.duration,
                color = if (track.isPlaying) ActiveAmber else subtitleColor,
                fontSize = 12.sp,
                fontWeight = if (track.isPlaying) FontWeight.Medium else FontWeight.Normal,
                style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                modifier = Modifier.padding(end = 2.dp)
            )
        }

        IconButton(
            onClick = onOptions,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Track options",
                tint = menuIconTint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun ShortQueueHintCard(
    titleColor: Color,
    subtitleColor: Color,
    dividerColor: Color,
    onBrowseLibrary: () -> Unit
) {
    Surface(
        onClick = onBrowseLibrary,
        shape = RoundedCornerShape(14.dp),
        color = subtitleColor.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, dividerColor),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("short_queue_browse_button")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ActiveAmber.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.LibraryMusic,
                    contentDescription = null,
                    tint = ActiveAmber,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Queue ends after this track",
                    color = titleColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Tap to browse songs and queue up more tracks",
                    color = subtitleColor,
                    fontSize = 11.sp
                )
            }
            Text(
                text = "Browse",
                color = ActiveAmber,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
internal fun EqualizerIndicator(color: Color) {
    val reducedMotion = LocalReducedMotion.current
    Row(
        modifier = Modifier.size(22.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom
    ) {
        val staticFractions = listOf(0.45f, 0.90f, 0.65f)
        listOf(420, 600, 500).forEachIndexed { index, duration ->
            val heightFraction = rememberQueueBarHeight(
                animated = !reducedMotion,
                durationMs = duration,
                staticFraction = staticFractions[index],
                label = "bar-$index"
            )
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height((18 * heightFraction).dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun rememberQueueBarHeight(
    animated: Boolean,
    durationMs: Int,
    staticFraction: Float,
    label: String
): Float {
    val heightFraction = remember(label) { Animatable(staticFraction) }
    LaunchedEffect(animated, durationMs, staticFraction) {
        if (animated) {
            heightFraction.snapTo(0.28f)
            val safeDuration = durationMs.coerceAtLeast(1)
            while (true) {
                heightFraction.animateTo(1f, tween(safeDuration))
                heightFraction.animateTo(0.28f, tween(safeDuration))
            }
        } else {
            heightFraction.snapTo(staticFraction)
        }
    }
    return heightFraction.value
}
