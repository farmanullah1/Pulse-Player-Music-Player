package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pulse.player.playback.Track
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.components.pulseCardStyleSpec
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.DecadeGroup
import com.pulse.player.ui.util.LibraryHealthSummary
import com.pulse.player.ui.util.MissingMetadataField
import com.pulse.player.ui.util.formatTotalDurationCompact

@Composable
internal fun DecadesBrowserList(
    decades: List<DecadeGroup>,
    bottomPad: Dp,
    onSelectDecade: (DecadeGroup) -> Unit,
    onPlayDecade: (DecadeGroup, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("decades_browser_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPad + 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (decades.isEmpty()) {
            item(key = "decades_empty") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text("No tracks yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Scan your library to group tracks by release decade.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(decades, key = { it.decade }, contentType = { "decade_card" }) { group ->
                val cardSpec = pulseCardStyleSpec()
                Surface(
                    onClick = { onSelectDecade(group) },
                    shape = MaterialTheme.shapes.large,
                    color = cardSpec.containerColor,
                    border = cardSpec.border,
                    tonalElevation = cardSpec.elevation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("decade_card_${group.decade}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Artwork(
                            uri = group.tracks.firstOrNull()?.uri,
                            size = 52.dp,
                            radius = 12.dp,
                            px = 160
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = group.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${group.trackCount} ${if (group.trackCount == 1) "track" else "tracks"} · ${formatTotalDurationCompact(group.totalDurationMs)}",
                                style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { onPlayDecade(group, true) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle ${group.label}")
                        }
                        FilledTonalIconButton(
                            onClick = { onPlayDecade(group, false) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play ${group.label}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DecadeDrilldownList(
    decade: DecadeGroup,
    tracks: List<Track>,
    query: String,
    onQueryChange: (String) -> Unit,
    bottomPad: Dp,
    selectMode: Boolean,
    selectedIds: Set<String>,
    onToggleSelect: (String) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onPlayTrack: (Int) -> Unit,
    onEditTrack: (Track) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPad + 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "decade_header", contentType = "decade_header") {
            val cardSpec = pulseCardStyleSpec()
            Surface(
                shape = MaterialTheme.shapes.large,
                color = cardSpec.containerColor,
                border = cardSpec.border,
                tonalElevation = cardSpec.elevation,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "${decade.trackCount} ${if (decade.trackCount == 1) "track" else "tracks"} · ${formatTotalDurationCompact(decade.totalDurationMs)}",
                        style = MaterialTheme.typography.titleSmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onPlayAll(false) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play All", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onPlayAll(true) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        if (decade.tracks.size > 5 || query.isNotBlank()) {
            item(key = "decade_detail_filter") {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(if (query.isBlank()) "Filter tracks in ${decade.label}…" else "${tracks.size} match(es)")
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear filter")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("decade_detail_filter_input")
                )
            }
        }
        if (tracks.isEmpty()) {
            item(key = "decade_detail_empty") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("No matching tracks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Clear your filter to view all tracks in ${decade.label}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            itemsIndexed(tracks, key = { _, t -> t.id }, contentType = { _, _ -> "decade_track" }) { idx, track ->
                val yearLabel = if (track.year in 1900..2100) "${track.year}" else "No year"
                val isSelected = track.id in selectedIds
                val cardSpec = pulseCardStyleSpec()
                Surface(
                    onClick = { if (selectMode) onToggleSelect(track.id) else onPlayTrack(idx) },
                    shape = MaterialTheme.shapes.large,
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else cardSpec.containerColor,
                    border = if (isSelected) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                    } else {
                        cardSpec.border
                    },
                    tonalElevation = if (isSelected) 0.dp else cardSpec.elevation,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (selectMode) {
                            Checkbox(checked = isSelected, onCheckedChange = { onToggleSelect(track.id) })
                        }
                        Artwork(uri = track.uri, size = 46.dp, radius = 10.dp, px = 140)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = track.title.ifBlank { "Untitled track" },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$yearLabel · ${track.artist.ifBlank { "Unknown artist" }} · ${formatTime(track.durationMs)}",
                                style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!selectMode) {
                            TextButton(onClick = { onEditTrack(track) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun LibraryHealthOverviewCard(
    health: LibraryHealthSummary,
    onJumpToField: (MissingMetadataField) -> Unit
) {
    val scoreColor = when {
        health.healthScorePercent >= 85 -> MaterialTheme.colorScheme.primary
        health.healthScorePercent >= 60 -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.error
    }
    val cardSpec = pulseCardStyleSpec()
    Surface(
        shape = MaterialTheme.shapes.large,
        color = cardSpec.containerColor,
        border = cardSpec.border,
        tonalElevation = cardSpec.elevation,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("library_health_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (health.healthScorePercent >= 95) Icons.Rounded.CheckCircle else Icons.Rounded.HealthAndSafety,
                    contentDescription = null,
                    tint = scoreColor,
                    modifier = Modifier.size(26.dp)
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Library Health",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${health.totalTracks} tracks scanned · ${health.healthScorePercent}% tags complete",
                        style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = scoreColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${health.healthScorePercent}%",
                        style = MaterialTheme.typography.titleSmall.merge(TabularMono),
                        fontWeight = FontWeight.ExtraBold,
                        color = scoreColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            LinearProgressIndicator(
                progress = { (health.healthScorePercent / 100f).coerceIn(0f, 1f) },
                color = scoreColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HealthMetricPill(
                    label = "No Genre",
                    count = health.missingGenre,
                    modifier = Modifier.weight(1f).testTag("health_pill_genre"),
                    onClick = { onJumpToField(MissingMetadataField.GENRE) }
                )
                HealthMetricPill(
                    label = "No Year",
                    count = health.missingYear,
                    modifier = Modifier.weight(1f).testTag("health_pill_year"),
                    onClick = { onJumpToField(MissingMetadataField.YEAR) }
                )
                HealthMetricPill(
                    label = "No RG",
                    count = health.missingReplayGain,
                    modifier = Modifier.weight(1f),
                    onClick = null
                )
                HealthMetricPill(
                    label = "Unrated",
                    count = health.unratedCount,
                    modifier = Modifier.weight(1f),
                    onClick = null
                )
            }
        }
    }
}

@Composable
private fun HealthMetricPill(
    label: String,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)?
) {
    val bg = MaterialTheme.colorScheme.surfaceContainerLow
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            color = bg,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = modifier.heightIn(min = 48.dp)
        ) {
            Column(
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("$count", style = MaterialTheme.typography.titleSmall.merge(TabularMono), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = bg,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = modifier.heightIn(min = 48.dp)
        ) {
            Column(
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("$count", style = MaterialTheme.typography.titleSmall.merge(TabularMono), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
