package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulse.player.library.AlbumJourneySummary
import com.pulse.player.ui.theme.TabularMono

@Composable
internal fun AlbumJourneyCard(
    summary: AlbumJourneySummary,
    onPlayUnplayedFirst: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (summary.totalTracks <= 0) return
    val primary = MaterialTheme.colorScheme.primary
    val percent = (summary.completionFraction * 100f).toInt()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("album_journey_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Album Journey · $percent%",
                        style = MaterialTheme.typography.titleSmall.merge(TabularMono),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${summary.heardTracks} of ${summary.totalTracks} tracks heard",
                        style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (summary.unplayedCount > 0) {
                    FilledTonalButton(
                        onClick = onPlayUnplayedFirst,
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = primary.copy(alpha = 0.16f),
                            contentColor = primary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("album_play_unplayed_first_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Unplayed First", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Track-by-track listening heat strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                summary.heatEntries.take(24).forEach { entry ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (entry.plays == 0) MaterialTheme.colorScheme.surfaceContainerHighest
                                else primary.copy(alpha = entry.heatFraction.coerceIn(0.28f, 1f))
                            )
                    )
                }
            }
        }
    }
}
