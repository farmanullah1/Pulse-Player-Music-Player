package com.pulse.player.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(vm: MainViewModel) {
    val queue by vm.player.queue.collectAsStateWithLifecycle()
    val queueSummary by vm.queueDurationSummary.collectAsStateWithLifecycle()
    val ps by vm.player.state.collectAsStateWithLifecycle()
    val savedQueues by vm.savedQueues.collectAsStateWithLifecycle()
    val resumeTrack by vm.resume.collectAsStateWithLifecycle()
    val fallbackSeed by vm.fallbackSeedTrack.collectAsStateWithLifecycle()
    val smartShuffleEnabled by vm.smartShuffleEnabled.collectAsStateWithLifecycle()
    val crossfadeSeconds by vm.crossfadeSeconds.collectAsStateWithLifecycle()
    val crossfadeEqualPower by vm.crossfadeEqualPower.collectAsStateWithLifecycle()
    val allTracks by vm.tracks.collectAsStateWithLifecycle()
    val trackRatings by vm.trackRatings.collectAsStateWithLifecycle()
    val positionMs by vm.player.position.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var confirmClear by remember { mutableStateOf(false) }
    var savePlaylistOpen by remember { mutableStateOf(false) }
    var saveSnapshotOpen by remember { mutableStateOf(false) }
    var showSavedQueues by remember { mutableStateOf(false) }
    var queueQuery by remember { mutableStateOf("") }
    val filteredQueue = remember(queue, queueQuery) {
        com.pulse.player.ui.util.filterQueueMatches(queue, queueQuery)
    }
    val upcomingDupCount = remember(queue, ps.index) {
        com.pulse.player.ui.util.QueueEditHelpers.deduplicateUpcoming(queue, ps.index).second
    }
    val suggestedTracks = remember(allTracks, queue, ps.index, trackRatings) {
        val cur = queue.getOrNull(ps.index)
        com.pulse.player.ui.util.QueueEditHelpers.suggestUpNext(
            allTracks = allTracks,
            queue = queue,
            currentTrack = cur,
            ratings = trackRatings,
            limit = 6
        )
    }
    val etaInfo = remember(queue, ps.index, positionMs / 5000L, ps.speed) {
        com.pulse.player.ui.util.computeQueueEta(
            queue = queue,
            currentIndex = ps.index,
            positionMs = positionMs,
            speed = ps.speed
        )
    }
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val rowStepPx = remember(density) { with(density) { 64.dp.toPx() } }

    val isCurrentVisible by remember(ps.index, queue.size) {
        derivedStateOf {
            if (queue.isEmpty() || ps.index !in queue.indices) true
            else listState.layoutInfo.visibleItemsInfo.any { it.index == ps.index }
        }
    }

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
                        val rem = formatQueueDuration(etaInfo.remainingDurationMs)
                        val etaClock = com.pulse.player.ui.util.formatClockTime(etaInfo.etaEpochMs)
                        val speedTag = if (kotlin.math.abs(ps.speed - 1.0f) >= 0.02f) " (${"%.2fx".format(ps.speed)})" else ""
                        Text(
                            text = if (queueSummary.totalDurationMs > 0L) "$rem left$speedTag · ends $etaClock" else "Swipe to remove · Drag handle to reorder",
                            style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("queue_eta_subtitle")
                        )
                    }
                }
                if (queue.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!confirmClear) {
                            IconButton(
                                onClick = { savePlaylistOpen = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("queue_header_save_playlist")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.PlaylistAdd,
                                    contentDescription = "Save queue as playlist",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (confirmClear) {
                            Button(
                                onClick = {
                                    vm.clearQueueWithUndo()
                                    confirmClear = false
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
            }

            val sleepActive = ps.sleepRemainingMs > 0L || ps.sleepEndOfTrack || ps.sleepRemainingTracks > 0 || ps.sleepEndOfQueue
            if (sleepActive || ps.mediaId != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (sleepActive) {
                        val sleepLabel = com.pulse.player.ui.util.formatSleepStatusShort(
                            remainingMs = ps.sleepRemainingMs,
                            endOfTrack = ps.sleepEndOfTrack,
                            remainingTracks = ps.sleepRemainingTracks,
                            endOfQueue = ps.sleepEndOfQueue,
                            formatRemaining = ::formatTime
                        )?.let { "Sleep: $it" } ?: "Sleep active"
                        Surface(
                            onClick = {
                                vm.closeQueue()
                                vm.openSleep()
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("queue_sleep_status_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Bedtime, contentDescription = "Open sleep timer", tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(14.dp))
                                Text(
                                    text = sleepLabel,
                                    style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    if (ps.mediaId != null) {
                        val hasLoop = ps.abLoopStartMs != null || ps.abLoopEndMs != null
                        Surface(
                            shape = CircleShape,
                            color = if (hasLoop) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (hasLoop) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Loop,
                                    contentDescription = "A to B loop",
                                    tint = if (hasLoop) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 4.dp).size(15.dp)
                                )
                                if (hasLoop) {
                                    Text(
                                        text = "${ps.abLoopStartMs?.let(::formatTime) ?: "--:--"}→${ps.abLoopEndMs?.let(::formatTime) ?: "--:--"}",
                                        style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        vm.player.setAbLoopA()
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("queue_ab_set_a"),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (ps.abLoopStartMs != null) "A*" else "Set A",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        vm.player.setAbLoopB()
                                    },
                                    enabled = ps.abLoopStartMs != null,
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("queue_ab_set_b"),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (ps.abLoopEndMs != null) "B*" else "Set B",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (hasLoop) {
                                    TextButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            vm.player.clearAbLoop()
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("queue_ab_clear"),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "Clear",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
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
                        AnimatedVisibility(visible = !isCurrentVisible && ps.index in queue.indices, enter = fadeIn(), exit = fadeOut()) {
                            AssistChip(
                                onClick = {
                                    scope.launch {
                                        listState.animateScrollToItem(ps.index.coerceIn(0, queue.lastIndex))
                                    }
                                },
                                label = { Text("Jump to Playing") },
                                leadingIcon = { Icon(Icons.Rounded.MyLocation, null, Modifier.size(16.dp)) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    leadingIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                border = chipBorder,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("queue_jump_to_playing")
                            )
                        }
                        FilterChip(
                            selected = smartShuffleEnabled,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.setSmartShuffleEnabled(!smartShuffleEnabled)
                            },
                            label = { Text(if (smartShuffleEnabled) "Smart Shuffle On" else "Smart Shuffle") },
                            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            border = chipBorder,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("queue_smart_shuffle_chip")
                        )
                        AssistChip(
                            onClick = { vm.shuffleUpcomingQueue() },
                            label = { Text("Shuffle Upcoming") },
                            leadingIcon = { Icon(Icons.Rounded.Shuffle, null, Modifier.size(16.dp)) },
                            colors = chipColors,
                            border = chipBorder,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("queue_shuffle_upcoming")
                        )
                        if (queue.size - ps.index > 2) {
                            AssistChip(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    vm.reverseUpcomingQueueWithUndo()
                                },
                                label = { Text("Reverse") },
                                leadingIcon = { Icon(Icons.Rounded.SwapVert, null, Modifier.size(16.dp)) },
                                colors = chipColors,
                                border = chipBorder,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("queue_reverse_upcoming")
                            )
                        }
                        if (upcomingDupCount > 0) {
                            AssistChip(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    vm.deduplicateUpcomingQueueWithUndo()
                                },
                                label = { Text("Dedupe ($upcomingDupCount)") },
                                leadingIcon = { Icon(Icons.Rounded.CleaningServices, null, Modifier.size(16.dp)) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    leadingIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                border = chipBorder,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("queue_dedupe_upcoming")
                            )
                        }
                        AssistChip(
                            onClick = {
                                val cur = vm.currentPlayingTrack() ?: queue.getOrNull(ps.index)
                                if (cur != null) vm.playSimilarMix(cur)
                            },
                            label = { Text("Play Similar") },
                            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp)) },
                            colors = chipColors,
                            border = chipBorder,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("queue_play_similar")
                        )
                        AssistChip(
                            onClick = { saveSnapshotOpen = true },
                            label = { Text("Save Snapshot") },
                            leadingIcon = { Icon(Icons.Rounded.BookmarkAdd, null, Modifier.size(16.dp)) },
                            colors = chipColors,
                            border = chipBorder,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("queue_save_snapshot")
                        )
                        AssistChip(
                            onClick = { savePlaylistOpen = true },
                            label = { Text("Save as Playlist") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, Modifier.size(16.dp)) },
                            colors = chipColors,
                            border = chipBorder,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("queue_save_playlist")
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
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("queue_toggle_saved")
                        )
                    }
                }
            }

            val curQueueTrack = queue.getOrNull(ps.index)
            val nextQueueTrack = queue.getOrNull(ps.index + 1)
            if (curQueueTrack != null && nextQueueTrack != null && !showSavedQueues) {
                QueueTransitionLabCard(
                    currentTrack = curQueueTrack,
                    nextTrack = nextQueueTrack,
                    crossfadeSeconds = crossfadeSeconds,
                    equalPower = crossfadeEqualPower,
                    canSmartFlow = queue.size - ps.index > 2,
                    onApplySmartFlow = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        vm.applySmartFlowQueue()
                    }
                )
            }

            if (suggestedTracks.isNotEmpty() && !showSavedQueues && queueQuery.isBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Quick Add Suggestions",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        suggestedTracks.forEach { track ->
                            AssistChip(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    vm.queueSuggestedNext(track)
                                },
                                label = {
                                    Text(
                                        text = "${track.title} · ${track.artist}",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("queue_suggest_${track.id}")
                            )
                        }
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

            if (queue.size >= 4) {
                OutlinedTextField(
                    value = queueQuery,
                    onValueChange = { queueQuery = it },
                    placeholder = {
                        Text(
                            if (queueQuery.isBlank()) "Filter queue…" else "${filteredQueue.size} match(es)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (queueQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { queueQuery = "" },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear queue filter", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .testTag("queue_filter_input")
                )
                if (queueQuery.isNotBlank()) {
                    Text(
                        text = "Clear filter to drag-reorder tracks in the queue.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 12.dp, top = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (queue.isEmpty()) {
                val seedTrack = resumeTrack ?: fallbackSeed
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
            } else if (filteredQueue.isEmpty()) {
                Text(
                    text = "No queued songs match \"$queueQuery\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                val isFiltering = queueQuery.isNotBlank()
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)
                ) {
                    itemsIndexed(
                        filteredQueue,
                        key = { _, (origIdx, track) -> "${track.id}_$origIdx" },
                        contentType = { _, _ -> "queue_track" }
                    ) { _, (origIdx, track) ->
                        QueueTrackRow(
                            track = track,
                            index = origIdx,
                            currentQueueIndex = ps.index,
                            maxIndex = queue.lastIndex,
                            isCurrent = origIdx == ps.index,
                            isPlaying = ps.isPlaying,
                            rowStepPx = rowStepPx,
                            onSkipTo = { vm.player.skipToQueueIndex(origIdx) },
                            onMove = { from, to ->
                                if (!isFiltering) {
                                    vm.player.moveInQueue(from, to)
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onMoveToNext = { idx ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.moveQueueItemToNext(idx)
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

internal fun formatQueueDuration(ms: Long): String {
    val totalMinutes = (ms / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return when {
        hours > 0L -> "${hours}h ${mins}m"
        totalMinutes > 0L -> "${totalMinutes}m"
        else -> formatTime(ms)
    }
}
