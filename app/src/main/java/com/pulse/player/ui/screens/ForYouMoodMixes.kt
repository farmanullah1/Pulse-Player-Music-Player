package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulse.player.playback.Track
import com.pulse.player.ui.components.SectionHeader
import com.pulse.player.ui.components.pressScale
import com.pulse.player.ui.theme.Pulse

internal enum class MoodMixKind(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val gradient: List<Color>,
    val keywords: Set<String>
) {
    NIGHT_DRIVE(
        id = "night_drive",
        title = "Night Drive",
        subtitle = "Neon synth & late cruise",
        icon = Icons.Rounded.DirectionsCar,
        gradient = listOf(Pulse.Violet, Pulse.Magenta),
        keywords = setOf("night", "drive", "neon", "midnight", "city", "synth", "synthwave", "retrowave", "pulse", "star", "velvet", "horizon", "glass")
    ),
    DEEP_FOCUS(
        id = "deep_focus",
        title = "Deep Focus",
        subtitle = "Calm ambient & study",
        icon = Icons.Rounded.Headphones,
        gradient = listOf(Pulse.Cyan, Pulse.Violet),
        keywords = setOf("ambient", "focus", "study", "dawn", "mist", "emerald", "calm", "soft", "piano", "instrumental", "drift", "tide", "breeze", "lofi")
    ),
    CHILL(
        id = "chill",
        title = "After Hours",
        subtitle = "Warm chill & unwind",
        icon = Icons.Rounded.NightlightRound,
        gradient = listOf(Pulse.Mint, Pulse.Cyan),
        keywords = setOf("chill", "lounge", "moon", "dusk", "sunset", "rain", "acoustic", "warm", "amber", "horizon", "dream", "cloud", "sleep", "slow")
    ),
    ENERGY(
        id = "energy",
        title = "Energy Boost",
        subtitle = "Upbeat tempo & groove",
        icon = Icons.Rounded.Bolt,
        gradient = listOf(Pulse.Coral, Pulse.Pink),
        keywords = setOf("energy", "beat", "dance", "pop", "electronic", "spark", "echo", "fire", "run", "power", "solar", "tempo", "groove", "rock")
    )
}

internal object MoodMixBuilder {
    fun buildQueue(tracks: List<Track>, kind: MoodMixKind, maxCount: Int = 25): List<Track> {
        if (tracks.isEmpty()) return emptyList()
        val scored = tracks.map { track ->
            val haystack = buildString {
                append(track.title.lowercase()).append(' ')
                append(track.album.lowercase()).append(' ')
                append(track.artist.lowercase()).append(' ')
                append(track.genre.lowercase()).append(' ')
                append(track.folder.lowercase())
            }
            var score = 0
            for (kw in kind.keywords) {
                if (haystack.contains(kw)) score += 3
            }
            if (track.isFavorite) score += 1
            if (kind == MoodMixKind.DEEP_FOCUS && track.durationMs >= 180_000L) score += 1
            if (kind == MoodMixKind.ENERGY && track.durationMs in 30_000L..230_000L) score += 1
            track to score
        }
        val matched = scored.filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
        return if (matched.size >= 3) {
            matched.take(maxCount)
        } else {
            val remaining = tracks.filterNot { it in matched }
            (matched + remaining.shuffled()).take(maxCount)
        }
    }
}

@Composable
internal fun MoodQuickMixRow(
    tracks: List<Track>,
    onPlayMood: (MoodMixKind, List<Track>) -> Unit
) {
    if (tracks.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.padding(horizontal = 16.dp)) {
            SectionHeader(text = "Mood mixes", badge = "Instant")
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.testTag("for_you_mood_mixes_row")
        ) {
            items(MoodMixKind.entries, key = { it.id }) { kind ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, kind.gradient.first().copy(alpha = 0.28f)),
                    modifier = Modifier
                        .width(172.dp)
                        .heightIn(min = 78.dp)
                        .pressScale()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            val queue = MoodMixBuilder.buildQueue(tracks, kind)
                            if (queue.isNotEmpty()) onPlayMood(kind, queue)
                        }
                        .testTag("for_you_mood_${kind.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        kind.gradient.first().copy(alpha = 0.24f),
                                        kind.gradient.last().copy(alpha = 0.10f)
                                    )
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                kind.gradient.first().copy(alpha = 0.85f),
                                                kind.gradient.last().copy(alpha = 0.78f)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = kind.icon,
                                    contentDescription = kind.title,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = kind.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = kind.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
