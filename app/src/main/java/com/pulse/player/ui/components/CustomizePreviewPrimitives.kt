package com.pulse.player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.player.data.settings.SeekStylePreset
import com.pulse.player.ui.buttons.ButtonLayout
import com.pulse.player.ui.theme.TabularMono

internal val PreviewAmber = Color(0xFFE89B25)

@Composable
internal fun MiniSeekGraphic(style: SeekStylePreset, accent: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val midY = size.height / 2f
        when (style) {
            SeekStylePreset.WAVEFORM -> {
                val count = 14
                val slot = size.width / count
                val barW = slot * 0.5f
                for (i in 0 until count) {
                    val h = size.height * (0.35f + ((i * 3) % 5) * 0.14f)
                    drawRoundRect(
                        color = if (i < 8) accent else Color.White.copy(alpha = 0.28f),
                        topLeft = Offset(i * slot, midY - h / 2f),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f)
                    )
                }
            }

            SeekStylePreset.WAVY -> {
                drawLine(
                    color = Color.White.copy(alpha = 0.28f),
                    start = Offset(0f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accent,
                    start = Offset(0f, midY),
                    end = Offset(size.width * 0.6f, midY),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(accent, radius = 3.5.dp.toPx(), center = Offset(size.width * 0.6f, midY))
            }

            SeekStylePreset.LINEAR -> {
                drawLine(
                    color = Color.White.copy(alpha = 0.28f),
                    start = Offset(0f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accent,
                    start = Offset(0f, midY),
                    end = Offset(size.width * 0.6f, midY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(accent, radius = 3.dp.toPx(), center = Offset(size.width * 0.6f, midY))
            }
        }
    }
}

@Composable
internal fun MiniTransportVisual(
    layout: ButtonLayout,
    isPlaying: Boolean,
    showFavorite: Boolean,
    isFavorite: Boolean,
    customButtons: List<String>
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = when (layout) {
                ButtonLayout.SPLIT -> Arrangement.SpaceBetween
                ButtonLayout.ASYMMETRIC -> Arrangement.End
                else -> Arrangement.SpaceEvenly
            },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(11.dp))
            Box(
                modifier = Modifier
                    .size(if (layout == ButtonLayout.EXPANDED || layout == ButtonLayout.FLOATING) 20.dp else 17.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(11.dp)
                )
            }
            Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(11.dp))
        }

        if (layout != ButtonLayout.MINIMAL) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = if (isFavorite) Color(0xFFFF5E7E) else Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(8.dp)
                    )
                }
                customButtons.filter { it != "Play/Pause" && it != "Previous" && it != "Next" }.take(3).forEach { btn ->
                    Icon(
                        imageVector = buttonIconForName(btn),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun MiniPill(text: String, accent: Color) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(
            text = text,
            color = accent,
            fontSize = 6.5.sp,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelSmall.merge(TabularMono)
        )
    }
}

@Composable
internal fun MiniSpecBadge(text: String, shapeRadius: Dp) {
    Surface(
        shape = RoundedCornerShape(shapeRadius),
        color = MaterialTheme.colorScheme.surface
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
internal fun ElementStatusDot(label: String, enabled: Boolean) {
    Surface(
        shape = CircleShape,
        color = if (enabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
            )
            Text(
                text = label,
                fontSize = 9.sp,
                color = if (enabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

internal fun buttonIconForName(name: String): ImageVector = when (name) {
    "Shuffle" -> Icons.Rounded.Shuffle
    "Previous" -> Icons.Rounded.SkipPrevious
    "Play/Pause" -> Icons.Rounded.PlayArrow
    "Next" -> Icons.Rounded.SkipNext
    "Repeat" -> Icons.Rounded.Repeat
    "Favorite" -> Icons.Rounded.Favorite
    "Queue" -> Icons.AutoMirrored.Rounded.QueueMusic
    "Sleep Timer" -> Icons.Rounded.Bedtime
    "Equalizer" -> Icons.Rounded.Equalizer
    "Add to Playlist" -> Icons.AutoMirrored.Rounded.PlaylistAdd
    "Lyrics" -> Icons.Rounded.Lyrics
    "Speed / Pitch" -> Icons.Rounded.Speed
    else -> Icons.Rounded.MoreHoriz
}
