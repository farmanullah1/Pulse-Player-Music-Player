package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMerge
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulse.player.R
import com.pulse.player.data.db.PlaylistEntity
import com.pulse.player.data.db.SmartPlaylistEntity
import com.pulse.player.ui.components.AsyncDrawableBanner
import com.pulse.player.ui.components.PlaylistCollageArtwork
import com.pulse.player.ui.components.pressScale
import com.pulse.player.ui.theme.LocalDarkTheme
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.formatTotalDurationCompact

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SystemPlaylistCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradient: List<Color>,
    modifier: Modifier,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val isDark = LocalDarkTheme.current
    val lead = gradient.firstOrNull() ?: MaterialTheme.colorScheme.primary
    val baseAccent = gradient.lastOrNull() ?: MaterialTheme.colorScheme.primary
    val accent = if (isDark) baseAccent else lerp(baseAccent, MaterialTheme.colorScheme.onSurface, 0.22f)
    val tintAlpha = if (isDark) 0.22f else 0.14f

    val cardShape = MaterialTheme.shapes.large
    val cardSpec = com.pulse.player.ui.components.pulseCardStyleSpec(isPinned = false)
    val effectiveBorder = cardSpec.border ?: BorderStroke(
        1.dp,
        Brush.linearGradient(
            listOf(
                accent.copy(alpha = if (isDark) 0.48f else 0.36f),
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
        )
    )

    Box(
        modifier = modifier
            .height(110.dp)
            .clip(cardShape)
            .background(cardSpec.containerColor)
            .background(
                Brush.linearGradient(
                    listOf(
                        lead.copy(alpha = tintAlpha),
                        baseAccent.copy(alpha = tintAlpha * 0.45f),
                        Color.Transparent
                    )
                )
            )
            .then(
                if (com.pulse.player.ui.theme.LocalCardStyle.current == com.pulse.player.data.settings.CardSurfaceStyle.FLAT) Modifier
                else Modifier.border(effectiveBorder, cardShape)
            )
            .pressScale()
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                } else {
                    Modifier.clickable(onClick = onClick)
                }
            )
            .padding(14.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accent.copy(alpha = if (isDark) 0.22f else 0.16f))
                .border(BorderStroke(1.dp, accent.copy(alpha = 0.32f)), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(end = 40.dp)
        ) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun SmartRulePlaylistCard(
    playlist: SmartPlaylistEntity,
    onOpen: () -> Unit,
    onShuffle: () -> Unit,
    onDuplicate: () -> Unit,
    onEdit: () -> Unit
) {
    Surface(
        onClick = onOpen,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale()
            .testTag("smart_playlist_card_${playlist.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .border(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                AsyncDrawableBanner(
                    resId = R.drawable.img_smart_mix_cover_1797418240618,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    targetPx = 192,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = 0.30f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = playlist.limitCount?.let { "Custom Smart Rule · Max $it tracks" } ?: "Custom Smart Rule",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            IconButton(
                onClick = onShuffle,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("shuffle_smart_playlist_${playlist.id}")
            ) {
                Icon(
                    Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle play ${playlist.name}",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onDuplicate,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("duplicate_smart_playlist_${playlist.id}")
            ) {
                Icon(
                    Icons.Rounded.ContentCopy,
                    contentDescription = "Duplicate ${playlist.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("edit_smart_playlist_${playlist.id}")
            ) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = "Edit smart playlist rules",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CustomPlaylistRowCard(
    playlist: PlaylistEntity,
    coverUris: List<String> = emptyList(),
    trackCount: Int = 0,
    totalDurationMs: Long = 0L,
    isPinned: Boolean = false,
    canMerge: Boolean = false,
    selectMode: Boolean = false,
    isSelected: Boolean = false,
    onOpen: () -> Unit,
    onLongClick: () -> Unit = {},
    onTogglePin: () -> Unit = {},
    onShareCard: (() -> Unit)? = null,
    onClone: () -> Unit = {},
    onMerge: () -> Unit = {},
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
    val cardSpec = com.pulse.player.ui.components.pulseCardStyleSpec(isPinned = isPinned || isSelected)
    val artRadius = com.pulse.player.ui.components.resolveArtworkRadiusDp(13.dp, 48.dp)
    val containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else cardSpec.containerColor
    val effectiveBorder = if (isSelected) BorderStroke(1.5.dp, primary) else cardSpec.border
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .pressScale()
            .clip(MaterialTheme.shapes.large)
            .combinedClickable(
                onClick = onOpen,
                onLongClick = onLongClick
            )
            .testTag("custom_playlist_card_${playlist.id}"),
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        border = effectiveBorder,
        tonalElevation = cardSpec.elevation
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isPinned && !isSelected) {
                        Brush.horizontalGradient(listOf(primary.copy(alpha = 0.10f), Color.Transparent))
                    } else {
                        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                )
                .padding(start = 14.dp, end = if (selectMode) 14.dp else 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (isSelected) "Selected" else "Not selected",
                    tint = if (isSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(12.dp))
            }
            PlaylistCollageArtwork(
                coverUris = coverUris,
                size = 48.dp,
                radius = artRadius,
                px = 160
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        playlist.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isPinned) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(primary.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                "Pinned",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = primary
                            )
                        }
                    }
                }
                val metaSummary = buildString {
                    append(trackCount)
                    append(if (trackCount == 1) " song" else " songs")
                    if (totalDurationMs > 0L) {
                        append(" · ")
                        append(formatTotalDurationCompact(totalDurationMs))
                    }
                }
                Text(
                    text = metaSummary,
                    style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!selectMode) {
                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pin_playlist_${playlist.id}")
                ) {
                    Icon(
                        Icons.Rounded.PushPin,
                        contentDescription = if (isPinned) "Unpin ${playlist.name}" else "Pin ${playlist.name}",
                        tint = if (isPinned) primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("playlist_more_${playlist.id}")
                    ) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = "More options for ${playlist.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (isPinned) "Unpin playlist" else "Pin to top") },
                            leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                            onClick = {
                                menuOpen = false
                                onTogglePin()
                            }
                        )
                        if (onShareCard != null) {
                            DropdownMenuItem(
                                text = { Text("Share Mix Card") },
                                leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                onClick = {
                                    menuOpen = false
                                    onShareCard()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Clone playlist") },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                            onClick = {
                                menuOpen = false
                                onClone()
                            }
                        )
                        if (canMerge) {
                            DropdownMenuItem(
                                text = { Text("Merge into…") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.CallMerge, null) },
                                onClick = {
                                    menuOpen = false
                                    onMerge()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Delete playlist", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DeletePlaylistDialog(
    target: PlaylistEntity,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Delete \"${target.name}\"?") },
        text = { Text("This removes the playlist entry. Your audio files on storage stay untouched.") },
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

@Composable
internal fun MergePlaylistDialog(
    source: PlaylistEntity,
    targets: List<PlaylistEntity>,
    onDismiss: () -> Unit,
    onSelectTarget: (PlaylistEntity) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        icon = {
            Icon(
                Icons.AutoMirrored.Rounded.CallMerge,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Merge \"${source.name}\" into…") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Choose a destination playlist. Duplicate tracks already in the target are skipped automatically.",
                    style = MaterialTheme.typography.bodySmall
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(targets, key = { it.id }) { target ->
                        Surface(
                            onClick = { onSelectTarget(target) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("merge_target_${target.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.PlaylistPlay,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    target.name,
                                    style = MaterialTheme.typography.titleSmall,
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
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancel") }
        }
    )
}

@Composable
internal fun PlaylistBulkSelectionBar(
    selectedCount: Int,
    allPinned: Boolean,
    onSelectAllToggle: () -> Unit,
    onPlayNow: () -> Unit,
    onQueueNext: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasSelection = selectedCount > 0
    val activeTint = MaterialTheme.colorScheme.primary
    val disabledTint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        tonalElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$selectedCount selected",
                style = MaterialTheme.typography.titleSmall.merge(TabularMono),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, end = 6.dp)
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onSelectAllToggle,
                    modifier = Modifier.size(48.dp).testTag("playlist_bulk_select_all")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SelectAll,
                        contentDescription = "Select all or clear playlists",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onPlayNow,
                    enabled = hasSelection,
                    modifier = Modifier.size(48.dp).testTag("playlist_bulk_play_now")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play selected playlists",
                        tint = if (hasSelection) activeTint else disabledTint
                    )
                }
                IconButton(
                    onClick = onQueueNext,
                    enabled = hasSelection,
                    modifier = Modifier.size(48.dp).testTag("playlist_bulk_queue_next")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Queue selected playlists next",
                        tint = if (hasSelection) activeTint else disabledTint
                    )
                }
                IconButton(
                    onClick = onTogglePin,
                    enabled = hasSelection,
                    modifier = Modifier.size(48.dp).testTag("playlist_bulk_pin")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = if (allPinned) "Unpin selected playlists" else "Pin selected playlists",
                        tint = if (hasSelection) activeTint else disabledTint
                    )
                }
                IconButton(
                    onClick = onDelete,
                    enabled = hasSelection,
                    modifier = Modifier.size(48.dp).testTag("playlist_bulk_delete")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete selected playlists",
                        tint = if (hasSelection) MaterialTheme.colorScheme.error else disabledTint
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(48.dp).testTag("playlist_bulk_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Exit playlist selection mode",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun DeleteMultiplePlaylistsDialog(
    count: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Delete $count playlist${if (count == 1) "" else "s"}?") },
        text = { Text("This removes the selected playlist entries. Your audio files on storage stay untouched.") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) { Text("Delete All") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancel") }
        }
    )
}
