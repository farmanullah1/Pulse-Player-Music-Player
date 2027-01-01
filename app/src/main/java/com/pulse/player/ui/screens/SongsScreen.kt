package com.pulse.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.ui.components.AlphaScroller
import com.pulse.player.ui.components.BulkSelectionBar
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.PillButton
import com.pulse.player.ui.components.TrackRow
import com.pulse.player.ui.components.UnifiedFilterBar
import com.pulse.player.ui.components.pressScale
import com.pulse.player.ui.components.resolveTrackSwipeConfig
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun SongsScreen(vm: MainViewModel) {
    val tracks by vm.sortedTracks.collectAsStateWithLifecycle()
    val missingTracks by vm.missingTracks.collectAsStateWithLifecycle()
    val songsAlphabetIndex by vm.songsAlphabetIndex.collectAsStateWithLifecycle()
    val missingAlphabetIndex by vm.missingAlphabetIndex.collectAsStateWithLifecycle()
    val missingCount by vm.missingCount.collectAsStateWithLifecycle()
    val showMissing by vm.showMissing.collectAsStateWithLifecycle()
    val playbackStatus by remember(vm) {
        vm.player.state.map { it.mediaId to it.isPlaying }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null to false)
    val (currentMediaId, isPlaying) = playbackStatus
    val scanning by vm.scanning.collectAsStateWithLifecycle(initialValue = false)
    val scanProgress by vm.scanProgress.collectAsStateWithLifecycle(initialValue = 0)
    val selected by vm.selected.collectAsStateWithLifecycle()
    val selectMode by vm.selectMode.collectAsStateWithLifecycle()
    val swipeRightAction by vm.trackSwipeRightAction.collectAsStateWithLifecycle()
    val swipeLeftAction by vm.trackSwipeLeftAction.collectAsStateWithLifecycle()
    val activeHomeTab by vm.activeHomeTab.collectAsStateWithLifecycle()
    val currentScreen by vm.screen.collectAsStateWithLifecycle()
    val filterState by vm.filterState.collectAsStateWithLifecycle()
    val trackRatings by vm.trackRatings.collectAsStateWithLifecycle()
    val trackNotes by vm.trackNotes.collectAsStateWithLifecycle()
    val isSongsTabActive = currentScreen is Screen.Home && activeHomeTab.equals("Songs", ignoreCase = true)
    val listState = vm.lazyListStateFor("songs")
    val bottomPad = LocalBottomOverlayPadding.current
    val coroutineScope = rememberCoroutineScope()
    var filterQuery by rememberSaveable { mutableStateOf("") }

    BackHandler(enabled = selectMode && isSongsTabActive) {
        vm.clearSelect()
    }

    val baseDisplayTracks = if (showMissing) missingTracks else tracks
    val displayTracks = remember(baseDisplayTracks, filterQuery, trackNotes) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) baseDisplayTracks
        else baseDisplayTracks.filter { t ->
            t.title.lowercase().contains(q) ||
                t.artist.lowercase().contains(q) ||
                t.album.lowercase().contains(q) ||
                trackNotes[t.id].orEmpty().lowercase().contains(q)
        }
    }
    val playingIndexInList = remember(displayTracks, currentMediaId) {
        if (currentMediaId == null) -1 else displayTracks.indexOfFirst { it.id == currentMediaId }
    }
    val alphabetIndex = if (filterQuery.isNotBlank()) emptyMap() else if (showMissing) missingAlphabetIndex else songsAlphabetIndex

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(bottom = if (selectMode) bottomPad + 80.dp else bottomPad)
            ) {
            item(contentType = "header") {
                Column(
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                filterQuery.isNotBlank() -> "${displayTracks.size} of ${baseDisplayTracks.size} Songs"
                                showMissing -> "$missingCount Missing Songs"
                                else -> "${tracks.size} Songs"
                            },
                            style = MaterialTheme.typography.titleMedium.merge(TabularMono),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (scanning) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Scanning…",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = { vm.toggleSelectMode() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("songs_select_mode_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Checklist,
                                contentDescription = "Select songs",
                                tint = if (selectMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("songs_filter_input"),
                        placeholder = { Text("Filter songs, artists, albums, or notes") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (filterQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { filterQuery = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear song filter"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    )

                    UnifiedFilterBar(
                        vm = vm,
                        isTrackTab = true,
                        leadingContent = {
                            if (playingIndexInList >= 0) {
                                AssistChip(
                                    onClick = {
                                        coroutineScope.launch {
                                            listState.animateScrollToItem(playingIndexInList + 1)
                                        }
                                    },
                                    label = { Text("Jump to Playing") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.MyLocation,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        leadingIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("songs_jump_playing_chip")
                                )
                            }
                            AssistChip(
                                onClick = { vm.go(Screen.GenresAndMetadata) },
                                label = { Text("Genres & Tags") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Category,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("songs_genres_metadata_chip")
                            )
                            if (filterState.activeCount > 0) {
                                FilterChip(
                                    selected = true,
                                    onClick = { vm.resetFilters() },
                                    label = { Text("Reset (${filterState.activeCount})") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    modifier = Modifier.testTag("songs_reset_filters_chip")
                                )
                            }
                            if (missingCount > 0) {
                                FilterChip(
                                    selected = showMissing,
                                    onClick = { vm.toggleShowMissing() },
                                    label = {
                                        Text(if (showMissing) "Library" else "Missing ($missingCount)")
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        labelColor = MaterialTheme.colorScheme.onSurface,
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = showMissing,
                                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    )
                                )
                            }
                        }
                    )

                    if (scanning) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (scanProgress > 0) "Scanning your library" else "Finishing library scan",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = if (scanProgress > 0) "$scanProgress found" else "Please wait…",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PillButton(
                            text = "Play All",
                            icon = Icons.Rounded.PlayArrow,
                            onClick = {
                                if (displayTracks.isNotEmpty()) {
                                    vm.playQueue(displayTracks, 0)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("songs_play_all_button")
                        )
                        Button(
                            onClick = {
                                if (displayTracks.isNotEmpty()) {
                                    vm.playQueue(displayTracks, Random.nextInt(displayTracks.size), shuffle = true)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .pressScale()
                                .testTag("songs_shuffle_button"),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                        ) {
                            Icon(Icons.Rounded.Shuffle, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Shuffle", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (showMissing && missingCount > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = "These files weren't found on the last scan. Your favourites and playlists keep them.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            if (displayTracks.isEmpty() && !scanning) {
                item(contentType = "empty") {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = if (showMissing) "No missing songs" else "No matching songs",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (showMissing) "Every track in your library is available on storage." else "Try adjusting your filters or scan your library from For You.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = displayTracks,
                    key = { _, t -> t.id },
                    contentType = { _, _ -> "track" }
                ) { index, track ->
                    val showAlpha = com.pulse.player.ui.theme.LocalScreenLayoutConfig.current.songsShowAlphabetScroller
                    TrackRow(
                        t = track,
                        current = track.id == currentMediaId,
                        playing = isPlaying,
                        selected = track.id in selected,
                        selectMode = selectMode,
                        trailingExtraPadding = if (showAlpha && alphabetIndex.size > 1) 22.dp else 0.dp,
                        highlightQuery = filterQuery,
                        rating = trackRatings[track.id] ?: 0,
                        hasNote = !trackNotes[track.id].isNullOrBlank(),
                        rightSwipeConfig = resolveTrackSwipeConfig(swipeRightAction, track, vm),
                        leftSwipeConfig = resolveTrackSwipeConfig(swipeLeftAction, track, vm),
                        onClick = {
                            if (selectMode) {
                                vm.toggleSelect(track.id)
                            } else {
                                vm.playQueue(displayTracks, index)
                            }
                        },
                        onLongClick = { vm.toggleSelect(track.id) },
                        onMore = { vm.openTrackMenu(track) }
                    )
                }
            }
        }

        if (com.pulse.player.ui.theme.LocalScreenLayoutConfig.current.songsShowAlphabetScroller) {
            AlphaScroller(
                firstIndex = alphabetIndex,
                listState = listState,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }

        if (selectMode) {
            val allVisibleIds = displayTracks.map { it.id }
            val allSelected = allVisibleIds.isNotEmpty() && allVisibleIds.all { it in selected }
            BulkSelectionBar(
                selectedCount = selected.size,
                onSelectAll = {
                    if (allSelected) vm.clearSelect() else vm.selectAll(allVisibleIds)
                },
                onPlayNow = { vm.playSelectedNow() },
                onAddToPlaylist = { vm.openBatchAddToPlaylist() },
                onBatchEditTags = { vm.openBatchTagEditor() },
                onPlayNext = { vm.playSelectedNext() },
                onFavorite = { vm.favoriteSelected() },
                onMoveToRecycleBin = { vm.moveSelectedToRecycleBin() },
                onClose = { vm.clearSelect() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 600.dp)
                    .padding(bottom = bottomPad, start = 16.dp, end = 16.dp)
            )
        }
        }
    }
}
