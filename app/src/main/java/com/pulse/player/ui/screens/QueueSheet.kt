package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(vm: MainViewModel) {
    val queue by vm.player.queue.collectAsStateWithLifecycle()
    val ps by vm.player.state.collectAsStateWithLifecycle()
    val savedQueues by vm.savedQueues.collectAsStateWithLifecycle()
    val resumeTrack by vm.resume.collectAsStateWithLifecycle()
    val libraryTracks by vm.tracks.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var confirmClear by remember { mutableStateOf(false) }
    var savePlaylistOpen by remember { mutableStateOf(false) }
    var saveSnapshotOpen by remember { mutableStateOf(false) }
    var showSavedQueues by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val rowStepPx = remember(density) { with(density) { 64.dp.toPx() } }

    ModalBottomSheet(
        onDismissRequest = { vm.closeQueue() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Play Queue (${queue.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (queue.isNotEmpty()) {
                        Text(
                            text = "Swipe to remove · Drag handle to reorder",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (queue.isNotEmpty()) {
                    if (confirmClear) {
                        Button(
                            onClick = {
                                vm.player.clearQueue()
                                confirmClear = false
                                vm.snackbarMessage.value = "Queue cleared"
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            shape = CircleShape,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("queue_confirm_clear")
                        ) { Text("Confirm Clear", fontWeight = FontWeight.SemiBold) }
                    } else {
                        TextButton(
                            onClick = { confirmClear = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("queue_clear_button")
                        ) { Text("Clear", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }

            if (queue.isNotEmpty() || savedQueues.isNotEmpty()) {
                val chipColors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                )
                val chipBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 6.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (queue.isNotEmpty()) {
                        AssistChip(
                            onClick = { vm.shuffleUpcomingQueue() },
                            label = { Text("Shuffle Upcoming") },
                            leadingIcon = { Icon(Icons.Rounded.Shuffle, null, Modifier.size(16.dp)) },
                            colors = chipColors,
                            border = chipBorder,
                            modifier = Modifier.testTag("queue_shuffle_upcoming")
                        )
                        AssistChip(
                            onClick = {
                                val cur = vm.currentPlayingTrack() ?: queue.getOrNull(ps.index)
                                if (cur != null) vm.playSimilarMix(cur)
                            },
                            label = { Text("Play Similar") },
                            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp)) },
                            colors = chipColors,
                            border = chipBorder,
                            modifier = Modifier.testTag("queue_play_similar")
                        )
                        AssistChip(
                            onClick = { saveSnapshotOpen = true },
                            label = { Text("Save Snapshot") },
                            leadingIcon = { Icon(Icons.Rounded.BookmarkAdd, null, Modifier.size(16.dp)) },
                            colors = chipColors,
                            border = chipBorder,
                            modifier = Modifier.testTag("queue_save_snapshot")
                        )
                        AssistChip(
                            onClick = { savePlaylistOpen = true },
                            label = { Text("Save as Playlist") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, Modifier.size(16.dp)) },
                            colors = chipColors,
                            border = chipBorder,
                            modifier = Modifier.testTag("queue_save_playlist")
                        )
                    }
                    if (savedQueues.isNotEmpty()) {
                        FilterChip(
                            selected = showSavedQueues,
                            onClick = { showSavedQueues = !showSavedQueues },
                            label = { Text("Saved (${savedQueues.size})") },
                            leadingIcon = { Icon(Icons.Rounded.History, null, Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("queue_toggle_saved")
                        )
                    }
                }
            }

            if (showSavedQueues && savedQueues.isNotEmpty()) {
                SavedQueuesStrip(
                    savedQueues = savedQueues,
                    onRestore = { id ->
                        vm.restoreSavedQueue(id)
                        showSavedQueues = false
                    },
                    onDelete = vm::deleteSavedQueue
                )
            }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (queue.isEmpty()) {
                val seedTrack = resumeTrack ?: libraryTracks.firstOrNull()
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(40.dp)
                    )
                    Text("Queue is empty", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text("Tap Play or Queue Next on any song.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (seedTrack != null) {
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = {
                                vm.playSimilarMix(seedTrack)
                                vm.closeQueue()
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("queue_empty_similar_radio")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Start Similar Radio", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                    itemsIndexed(
                        queue,
                        key = { index, track -> "${track.id}_$index" },
                        contentType = { _, _ -> "queue_track" }
                    ) { index, track ->
                        QueueTrackRow(
                            track = track,
                            index = index,
                            maxIndex = queue.lastIndex,
                            isCurrent = index == ps.index,
                            isPlaying = ps.isPlaying,
                            rowStepPx = rowStepPx,
                            onSkipTo = { vm.player.skipToQueueIndex(index) },
                            onMove = { from, to ->
                                vm.player.moveInQueue(from, to)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onRemove = { idx ->
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                vm.removeFromQueueWithUndo(idx)
                            },
                            onSwipeThresholdHaptic = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        )
                    }
                }
            }
        }
    }

    if (saveSnapshotOpen) {
        QueueNamePromptDialog(
            title = "Save Queue Snapshot",
            label = "Snapshot name",
            initialValue = "Session Mix",
            confirmLabel = "Save Snapshot",
            onConfirm = { name ->
                vm.saveCurrentQueueSession(name)
                saveSnapshotOpen = false
            },
            onDismiss = { saveSnapshotOpen = false }
        )
    }

    if (savePlaylistOpen) {
        QueueNamePromptDialog(
            title = "Save Queue as Playlist",
            label = "Playlist name",
            initialValue = "Queue Mix",
            confirmLabel = "Save",
            onConfirm = { name ->
                vm.saveQueueAsPlaylist(name)
                savePlaylistOpen = false
            },
            onDismiss = { savePlaylistOpen = false }
        )
    }
}
