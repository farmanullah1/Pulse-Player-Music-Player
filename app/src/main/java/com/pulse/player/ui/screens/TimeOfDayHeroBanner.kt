package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulse.player.library.DayGreetingPlanner
import com.pulse.player.library.DaySlot
import com.pulse.player.playback.Track
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.theme.LocalHeroGreetingName
import com.pulse.player.ui.theme.Pulse
import java.time.LocalTime

@Composable
internal fun TimeOfDayHeroBanner(
    tracks: List<Track>,
    favorites: List<Track>,
    recentOrTop: List<Track>,
    onPlayMix: (String, List<Track>) -> Unit,
    onPlayThrowback: (Track) -> Unit
) {
    val hour = remember { LocalTime.now().hour }
    val model = remember(hour, tracks, favorites, recentOrTop) {
        DayGreetingPlanner.build(hour, tracks, favorites, recentOrTop)
    }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary

    val (brush, icon) = remember(model.slot, primary, secondary) {
        when (model.slot) {
            DaySlot.MORNING -> Brush.linearGradient(listOf(primary.copy(alpha = 0.28f), Pulse.Cyan.copy(alpha = 0.16f), Color.Transparent)) to Icons.Rounded.WbSunny
            DaySlot.AFTERNOON -> Brush.linearGradient(listOf(primary.copy(alpha = 0.24f), secondary.copy(alpha = 0.18f), Color.Transparent)) to Icons.Rounded.AutoAwesome
            DaySlot.EVENING -> Brush.linearGradient(listOf(Pulse.Coral.copy(alpha = 0.28f), Pulse.Pink.copy(alpha = 0.18f), Color.Transparent)) to Icons.Rounded.WbTwilight
            DaySlot.LATE_NIGHT -> Brush.linearGradient(listOf(Pulse.Violet.copy(alpha = 0.34f), primary.copy(alpha = 0.16f), Color.Transparent)) to Icons.Rounded.Bedtime
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, primary.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("time_of_day_hero_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = primary.copy(alpha = 0.18f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    val customName = LocalHeroGreetingName.current
                    val greetingTitle = remember(model.slot.greeting, customName) {
                        if (customName.isNotBlank()) "${model.slot.greeting}, $customName" else model.slot.greeting
                    }
                    Text(
                        text = greetingTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = model.slot.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    enabled = model.mixTracks.isNotEmpty(),
                    onClick = { onPlayMix(model.slot.mixLabel, model.mixTracks) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("hero_play_mix_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(model.slot.mixLabel, fontWeight = FontWeight.Bold)
                }

                model.throwbackTrack?.let { tb ->
                    Surface(
                        onClick = { onPlayThrowback(tb) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.65f),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("hero_throwback_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Artwork(
                                uri = tb.uri,
                                size = 32.dp,
                                radius = 8.dp,
                                px = 128
                            )
                            Column(Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Throwback",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = primary
                                    )
                                }
                                Text(
                                    text = tb.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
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
}
