package com.pulse.player.ui.screens

import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.ErrorCategory
import com.pulse.player.data.ErrorDispatcher
import com.pulse.player.data.backup.classic.FavoritesRepository
import com.pulse.player.data.backup.classic.MatchResult
import com.pulse.player.playback.RingtoneHelper
import com.pulse.player.playback.RingtoneResult
import com.pulse.player.playback.Track
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.components.StarRatingRow
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(vm: MainViewModel, track: Track) {
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { vm.closeAddToPlaylist() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Add to Playlist", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                TextButton(
                    onClick = {
                        vm.closeAddToPlaylist()
                        vm.createPlaylistOpen.value = true
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("+ New", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(12.dp))
            if (playlists.isEmpty()) {
                Text("No playlists yet. Create one to start organizing.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(playlists, key = { it.id }, contentType = { "playlist_pick" }) { p ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    vm.addTrackToPlaylist(p.id, track.id)
                                    vm.snackbarMessage.value = "Added to ${p.name}"
                                    vm.closeAddToPlaylist()
                                }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(16.dp))
                            Text(p.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchAddToPlaylistSheet(vm: MainViewModel, trackIds: List<String>) {
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { vm.closeBatchAddToPlaylist() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Add ${trackIds.size} songs to Playlist",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = {
                        vm.closeBatchAddToPlaylist()
                        vm.createPlaylistOpen.value = true
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("+ New", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(12.dp))
            if (playlists.isEmpty()) {
                Text(
                    "No playlists yet. Create one to start organizing.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(playlists, key = { it.id }, contentType = { "playlist_pick" }) { p ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { vm.addSelectedToPlaylist(p.id, trackIds) }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(16.dp))
                            Text(p.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackMenuSheet(vm: MainViewModel, track: Track) {
    val ctx = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { vm.closeTrackMenu() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Artwork(track.uri, 48.dp, radius = 10.dp, px = 128)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text("${track.artist} · ${track.album}", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val trackRatings by vm.trackRatings.collectAsStateWithLifecycle()
            val trackNotes by vm.trackNotes.collectAsStateWithLifecycle()
            val currentRating = trackRatings[track.id] ?: 0
            val currentNote = trackNotes[track.id].orEmpty()
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (currentRating > 0) "Rating · $currentRating/5" else "Rate track",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
                StarRatingRow(
                    rating = currentRating,
                    onRate = { newRating -> vm.setTrackRating(track.id, newRating) },
                    testTagPrefix = "track_menu_star"
                )
            }
            if (currentNote.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            vm.trackNoteDialogTrack.value = track
                            vm.closeTrackMenu()
                        }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .testTag("track_menu_note_preview"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = currentNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            data class TrackActionItem(
                val label: String,
                val icon: androidx.compose.ui.graphics.vector.ImageVector,
                val tag: String? = null,
                val destructive: Boolean = false,
                val action: () -> Unit
            )

            val items = listOf(
                TrackActionItem("Play next", Icons.AutoMirrored.Rounded.QueueMusic) {
                    vm.playNext(track)
                    vm.snackbarMessage.value = "Playing next: ${track.title}"
                },
                TrackActionItem("Add to queue", Icons.AutoMirrored.Rounded.QueueMusic) {
                    vm.addToQueue(track)
                    vm.snackbarMessage.value = "Added to queue: ${track.title}"
                },
                TrackActionItem("Start similar radio", Icons.Rounded.AutoAwesome, "track_menu_similar_radio") {
                    vm.playSimilarMix(track)
                },
                TrackActionItem("Similar tracks & why", Icons.Rounded.Info, "track_menu_similar_why") {
                    vm.inspectSimilarTracks(track)
                },
                TrackActionItem("Add to playlist", Icons.AutoMirrored.Rounded.PlaylistAdd) {
                    vm.openAddToPlaylist(track)
                },
                TrackActionItem(
                    if (track.isFavorite) "Remove from favourites" else "Add to favourites",
                    if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder
                ) {
                    vm.toggleFavorite(track.id)
                },
                TrackActionItem(
                    label = if (currentNote.isBlank()) "Add quick note" else "Edit quick note",
                    icon = Icons.Rounded.EditNote,
                    tag = "track_menu_quick_note"
                ) {
                    vm.trackNoteDialogTrack.value = track
                },
                TrackActionItem("Song details", Icons.Rounded.Info) {
                    vm.songDetailsTrack.value = track
                },
                TrackActionItem("Edit tags & cover art", Icons.Rounded.Edit) {
                    vm.openTagEditor(track)
                },
                TrackActionItem("Set as ringtone", Icons.Rounded.Notifications) {
                    runCatching {
                        RingtoneHelper.trySetRingtone(ctx, Uri.parse(track.uri), RingtoneManager.TYPE_RINGTONE)
                    }.onSuccess { result ->
                        vm.snackbarMessage.value = when (result) {
                            RingtoneResult.Done -> "Ringtone updated"
                            is RingtoneResult.NeedsPermission -> "Grant Modify System Settings permission, then try again"
                            is RingtoneResult.Failed -> result.reason
                        }
                    }.onFailure { err ->
                        ErrorDispatcher.post(ErrorCategory.STORAGE, "Ringtone Error", err.message ?: "Failed to set ringtone", err.stackTraceToString())
                        vm.snackbarMessage.value = "Could not set ringtone"
                    }
                },
                TrackActionItem("Share file", Icons.Rounded.Share) {
                    runCatching {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "audio/*"
                            putExtra(Intent.EXTRA_STREAM, Uri.parse(track.uri))
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        ctx.startActivity(Intent.createChooser(share, "Share ${track.title}"))
                    }.onFailure { err ->
                        ErrorDispatcher.post(ErrorCategory.STORAGE, "Share Failed", err.message ?: "Unable to share track", err.stackTraceToString())
                        vm.snackbarMessage.value = "No app available to share this audio file"
                    }
                },
                TrackActionItem(
                    label = "Move to Recycle Bin",
                    icon = Icons.Rounded.DeleteOutline,
                    tag = "track_menu_recycle_bin",
                    destructive = true
                ) {
                    vm.moveToRecycleBin(track)
                }
            )

            items.forEach { item ->
                val tint = if (item.destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                val baseModifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        item.action()
                        vm.closeTrackMenu()
                    }
                    .padding(horizontal = 6.dp, vertical = 12.dp)
                Row(
                    modifier = if (item.tag != null) baseModifier.testTag(item.tag) else baseModifier,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(item.icon, null, tint = tint, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(16.dp))
                    Text(
                        item.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (item.destructive) FontWeight.SemiBold else FontWeight.Normal,
                        color = tint
                    )
                }
            }
        }
    }
}

@Composable
fun CreatePlaylistDialog(vm: MainViewModel) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { vm.createPlaylistOpen.value = false },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("New Playlist", color = MaterialTheme.colorScheme.onSurface) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Playlist name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    vm.createPlaylist(name)
                    vm.createPlaylistOpen.value = false
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = { vm.createPlaylistOpen.value = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun ImportPreviewDialog(vm: MainViewModel, preview: FavoritesRepository.Preview) {
    var replace by remember { mutableStateOf(false) }
    val confidentCount = preview.results.count { it is MatchResult.Matched }
    val alreadyCount = preview.results.count { it is MatchResult.AlreadyFavorite }
    val missingCount = preview.results.count { it is MatchResult.Missing }

    AlertDialog(
        onDismissRequest = { vm.dismissImportPreview() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Import Favourites", color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("File: ${preview.fileName}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                Text("Total items in file: ${preview.results.size}", color = MaterialTheme.colorScheme.onSurface)
                Text("• Ready to match: $confidentCount", color = MaterialTheme.colorScheme.primary)
                if (alreadyCount > 0) Text("• Already favourite: $alreadyCount", color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (missingCount > 0) Text("• Not found on device: $missingCount", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f))

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { replace = !replace }
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = replace, onCheckedChange = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Replace existing favourites", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { vm.applyImport(preview, emptyMap(), replace) },
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
            ) {
                Text("Apply Import")
            }
        },
        dismissButton = {
            TextButton(onClick = { vm.dismissImportPreview() }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun SongDetailsDialog(track: Track, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Song Details", color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Title: ${track.title}", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Text("Artist: ${track.artist}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Album: ${track.album}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (track.durationMs > 0) {
                    Text(
                        "Duration: ${formatTime(track.durationMs)}",
                        style = MaterialTheme.typography.bodyMedium.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (track.replayGainTrackDb != 0f) {
                    Text(
                        "ReplayGain: %+.2f dB".format(track.replayGainTrackDb),
                        style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (track.folder.isNotBlank()) Text("Folder: ${track.folder}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (track.mimeType != null) Text("Format: ${track.mimeType}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
        }
    )
}
