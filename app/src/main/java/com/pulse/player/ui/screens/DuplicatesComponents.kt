package com.pulse.player.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Immutable
import com.pulse.player.data.db.TrackEntity
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.theme.TabularMono
import java.util.Locale

@Immutable
data class DupGroupWithMembers(
    val title: String,
    val artist: String,
    val count: Int,
    val members: List<TrackEntity>
)

internal enum class DuplicateSortMode(val label: String) {
    RECLAIMABLE_DESC("Largest Size"),
    COPIES_DESC("Most Copies"),
    TITLE_ASC("Title A–Z")
}

internal fun selectBestMemberId(members: List<TrackEntity>): String? {
    if (members.isEmpty()) return null
    val losslessCodecs = setOf("FLAC", "WAV", "ALAC", "APE", "DSD")
    return members.maxWithOrNull(
        compareBy<TrackEntity>(
            { it.codec.uppercase(Locale.US) in losslessCodecs },
            { it.bitrate },
            { it.sizeBytes }
        )
    )?.id
}

internal fun groupReclaimableBytes(members: List<TrackEntity>): Long {
    if (members.size <= 1) return 0L
    val total = members.sumOf { it.sizeBytes.coerceAtLeast(0L) }
    val largest = members.maxOf { it.sizeBytes.coerceAtLeast(0L) }
    return (total - largest).coerceAtLeast(0L)
}

internal fun computeDuplicateStats(groups: List<DupGroupWithMembers>): Pair<Int, Long> {
    val totalCopies = groups.sumOf { it.members.size.coerceAtLeast(it.count) }
    val reclaimable = groups.sumOf { groupReclaimableBytes(it.members) }
    return totalCopies to reclaimable
}

internal fun sortDuplicateGroups(
    groups: List<DupGroupWithMembers>,
    mode: DuplicateSortMode
): List<DupGroupWithMembers> = when (mode) {
    DuplicateSortMode.RECLAIMABLE_DESC -> groups.sortedByDescending { groupReclaimableBytes(it.members) }
    DuplicateSortMode.COPIES_DESC -> groups.sortedByDescending { it.count }
    DuplicateSortMode.TITLE_ASC -> groups.sortedBy { it.title.lowercase(Locale.US) }
}

internal fun formatBytesMb(bytes: Long): String {
    if (bytes <= 0L) return "0.0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
}

@Composable
internal fun DuplicatesSummaryCard(
    groupCount: Int,
    totalCopies: Int,
    totalReclaimableBytes: Long,
    selectedCount: Int,
    selectedBytes: Long,
    onAutoSelectLowerQuality: () -> Unit,
    onTriggerDeleteSelected: () -> Unit,
    onClearSelection: () -> Unit
) {
    val cardSpec = com.pulse.player.ui.components.pulseCardStyleSpec()
    Surface(
        color = cardSpec.containerColor,
        shape = MaterialTheme.shapes.large,
        border = cardSpec.border,
        tonalElevation = cardSpec.elevation
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Info,
                        null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "$groupCount duplicate groups · $totalCopies total files",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Reclaimable space: ${formatBytesMb(totalReclaimableBytes)} (keeping best copy)",
                        style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Text(
                "Review paths, auto-select lower-quality copies, or delete chosen files via system permission.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onAutoSelectLowerQuality,
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dup_auto_select_lower_quality")
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Select Lower-Quality", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (selectedCount > 0) {
                    Button(
                        onClick = onTriggerDeleteSelected,
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dup_delete_selected_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Delete ($selectedCount · ${formatBytesMb(selectedBytes)})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (selectedCount > 0) {
                TextButton(
                    onClick = onClearSelection,
                    modifier = Modifier
                        .align(Alignment.End)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Clear selection")
                }
            }
        }
    }
}

@Composable
internal fun DuplicateGroupCard(
    group: DupGroupWithMembers,
    isExpanded: Boolean,
    bestId: String?,
    bestTrack: TrackEntity?,
    extraBytes: Long,
    selectedForDelete: Set<String>,
    onToggleExpand: () -> Unit,
    onToggleSelectTrack: (String, Boolean) -> Unit,
    onPlayTrack: (TrackEntity) -> Unit,
    onCopyPath: (TrackEntity) -> Unit,
    onExcludeFolder: (TrackEntity) -> Unit,
    onShareTrack: (TrackEntity) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("dup_group_header"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val bestCodec = bestTrack?.codec?.takeIf { it.isNotBlank() }?.uppercase(Locale.US)
                    val subLine = if (bestCodec != null) "${group.artist} · Best: $bestCodec" else group.artist
                    Text(
                        text = subLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        "${group.count} · +${formatBytesMb(extraBytes)}",
                        style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse duplicate group" else "Expand duplicate group",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    group.members.forEach { track ->
                        DuplicateMemberCard(
                            track = track,
                            isBest = track.id == bestId,
                            selected = track.id in selectedForDelete,
                            onToggleSelected = { checked -> onToggleSelectTrack(track.id, checked) },
                            onPlay = { onPlayTrack(track) },
                            onCopyPath = { onCopyPath(track) },
                            onExcludeFolder = { onExcludeFolder(track) },
                            onShare = { onShareTrack(track) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DuplicateMemberCard(
    track: TrackEntity,
    isBest: Boolean,
    selected: Boolean,
    onToggleSelected: (Boolean) -> Unit,
    onPlay: () -> Unit,
    onCopyPath: () -> Unit,
    onExcludeFolder: () -> Unit,
    onShare: () -> Unit
) {
    val qualityBits = buildList {
        add(formatTime(track.durationMs))
        add(formatBytesMb(track.sizeBytes))
        if (track.codec.isNotBlank()) add(track.codec.uppercase(Locale.US))
        val kbps = if (track.bitrate > 10_000) track.bitrate / 1000 else track.bitrate
        if (kbps > 0) add("${kbps}kbps")
    }.joinToString(" · ")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = if (isBest) BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)) else null
    ) {
        Column(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Checkbox(
                    checked = selected,
                    onCheckedChange = onToggleSelected,
                    modifier = Modifier.testTag("dup_checkbox_${track.id}")
                )
                Text(
                    text = track.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isBest) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer) {
                        Text(
                            "Best Copy",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = qualityBits,
                style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = track.folderPath,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(modifier = Modifier.size(48.dp).testTag("dup_play_button"), onClick = onPlay) {
                    Icon(Icons.Rounded.PlayArrow, "Play track", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(modifier = Modifier.size(48.dp).testTag("dup_copy_button"), onClick = onCopyPath) {
                    Icon(Icons.Rounded.ContentCopy, "Copy path", tint = MaterialTheme.colorScheme.onSurface)
                }
                if (track.folderPath.isNotBlank()) {
                    IconButton(modifier = Modifier.size(48.dp).testTag("dup_exclude_button"), onClick = onExcludeFolder) {
                        Icon(Icons.Rounded.FolderOff, "Exclude folder", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(modifier = Modifier.size(48.dp).testTag("dup_share_button"), onClick = onShare) {
                    Icon(Icons.Rounded.Share, "Share track", tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
internal fun DuplicatesLegacyDeleteDialog(
    pendingCount: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Delete $pendingCount duplicate file(s)?") },
        text = { Text("This permanently deletes the selected audio files from device storage.") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) { Text("Delete") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancel") }
        }
    )
}
