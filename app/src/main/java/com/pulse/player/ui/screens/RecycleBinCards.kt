package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.components.PlayingBars
import com.pulse.player.ui.components.formatDate
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.formatRecycleAgeBadge
import com.pulse.player.ui.viewmodel.RecycledTrackItem
import java.util.Locale

@Composable
internal fun RecycleBinSummaryCard(
    count: Int,
    totalBytes: Long,
    selectMode: Boolean,
    selectedCount: Int,
    selectedBytes: Long,
    onRestoreAllOrSelected: () -> Unit,
    onDeleteAllOrSelected: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val error = MaterialTheme.colorScheme.error
    val cardSpec = com.pulse.player.ui.components.pulseCardStyleSpec()
    Surface(
        shape = MaterialTheme.shapes.large,
        color = cardSpec.containerColor,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(error.copy(alpha = 0.45f), primary.copy(alpha = 0.35f)))
        ),
        tonalElevation = cardSpec.elevation,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(error.copy(alpha = 0.08f), primary.copy(alpha = 0.06f))
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(error.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.DeleteSweep, null, tint = error, modifier = Modifier.size(24.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (selectMode && selectedCount > 0) {
                            "$selectedCount selected · ${formatBytesMb(selectedBytes)}"
                        } else {
                            "$count song(s) in Recycle Bin"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Reclaimable storage: ${formatBytesMb(totalBytes)} · Tap any song to preview",
                        style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                        color = primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRestoreAllOrSelected,
                    enabled = !selectMode || selectedCount > 0,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("recycle_bin_restore_all_button"),
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.RestoreFromTrash, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (selectMode && selectedCount > 0) "Restore ($selectedCount)" else "Restore All",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = onDeleteAllOrSelected,
                    enabled = !selectMode || selectedCount > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("recycle_bin_empty_button"),
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.DeleteForever, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (selectMode && selectedCount > 0) "Delete ($selectedCount)" else "Empty Bin",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RecycledTrackCard(
    item: RecycledTrackItem,
    current: Boolean,
    playing: Boolean,
    selectMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val t = item.track
    val metaLine = remember(item) {
        buildList {
            if (t.codec.isNotBlank()) add(t.codec.uppercase(Locale.US))
            val kbps = if (item.bitrate > 10_000) item.bitrate / 1000 else item.bitrate
            if (kbps > 0) add("${kbps}kbps")
            add(formatBytesMb(item.sizeBytes))
            add("Trashed ${formatDate(item.trashedAtMs)}")
        }.joinToString(" · ")
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            when {
                selected || current -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("recycle_bin_item_${t.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Artwork(t.uri, 52.dp, radius = 12.dp, px = 128)
                if (current) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        PlayingBars(active = playing)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val ageBadge = remember(item.trashedAtMs) { formatRecycleAgeBadge(item.trashedAtMs) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = t.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = ageBadge,
                            style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = "${t.artist} · ${t.album}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = metaLine,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                )
            }
            if (selectMode) {
                Checkbox(
                    checked = selected,
                    onCheckedChange = { onClick() },
                    modifier = Modifier.testTag("recycle_checkbox_${t.id}")
                )
            } else {
                IconButton(
                    onClick = onRestore,
                    modifier = Modifier.size(48.dp).testTag("recycle_restore_${t.id}")
                ) {
                    Icon(
                        Icons.Rounded.RestoreFromTrash,
                        contentDescription = "Restore ${t.title}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDeleteForever,
                    modifier = Modifier.size(48.dp).testTag("recycle_delete_${t.id}")
                ) {
                    Icon(
                        Icons.Rounded.DeleteForever,
                        contentDescription = "Permanently delete ${t.title}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
