package com.pulse.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.scan.ArtworkLoader
import com.pulse.player.data.scan.ArtworkOverrideStore
import com.pulse.player.playback.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.components.BatchTagEditorSheet
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.components.pulseCardStyleSpec
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.GenreGroup
import com.pulse.player.ui.util.LibraryHealthSummary
import com.pulse.player.ui.util.MetadataCleanupHelper
import com.pulse.player.ui.util.MissingMetadataField
import com.pulse.player.ui.util.TitleCleanupSuggestion
import com.pulse.player.ui.util.computeLibraryHealth
import com.pulse.player.ui.util.filterMissingMetadata
import com.pulse.player.ui.util.filterTracksForCleanup
import com.pulse.player.ui.util.formatTotalDurationCompact
import com.pulse.player.ui.util.groupTracksByDecade
import com.pulse.player.ui.util.groupTracksByGenre
import com.pulse.player.ui.util.isMissingTag
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenresAndMetadataScreen(vm: MainViewModel) {
    val tracks by vm.tracks.collectAsStateWithLifecycle()
    val trackRatings by vm.trackRatings.collectAsStateWithLifecycle()
    val bottomPad = LocalBottomOverlayPadding.current
    val haptics = rememberPulseHaptics()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Genres, 1 = Decades, 2 = Health & Tags
    var selectedGenreKey by remember { mutableStateOf<String?>(null) }
    var selectedDecadeKey by remember { mutableStateOf<Int?>(null) }
    var genreQuery by remember { mutableStateOf("") }
    var activeField by remember { mutableStateOf(MissingMetadataField.GENRE) }
    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var batchEditorOpen by remember { mutableStateOf(false) }
    var titleCleanupDialogOpen by remember { mutableStateOf(false) }
    var clearCoversConfirmOpen by remember { mutableStateOf(false) }
    var artworkOverrideCount by remember { mutableIntStateOf(0) }
    var detailTrackQuery by remember(selectedGenreKey, selectedDecadeKey, activeField, selectedTab) { mutableStateOf("") }

    androidx.compose.runtime.LaunchedEffect(selectedTab) {
        if (selectedTab == 2) {
            artworkOverrideCount = withContext(Dispatchers.IO) { ArtworkOverrideStore.countOverrides(ctx) }
        }
    }

    val batchCoverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        val targets = tracks.filter { it.id in selectedIds }
        if (pickedUri != null && targets.isNotEmpty()) {
            scope.launch {
                var okCount = 0
                targets.forEach { t ->
                    if (ArtworkOverrideStore.saveOverride(ctx, t.id, t.uri, pickedUri).isSuccess) {
                        okCount++
                    }
                }
                artworkOverrideCount = withContext(Dispatchers.IO) { ArtworkOverrideStore.countOverrides(ctx) }
                vm.snackbarMessage.value = if (okCount > 0) {
                    "Updated cover art for $okCount track${if (okCount == 1) "" else "s"}"
                } else {
                    "Could not apply cover art"
                }
                selectMode = false
                selectedIds = emptySet()
            }
        }
    }

    val genreGroups = remember(tracks) { groupTracksByGenre(tracks) }
    val decadeGroups = remember(tracks) { groupTracksByDecade(tracks) }
    val libraryHealth = remember(tracks, trackRatings) { computeLibraryHealth(tracks, trackRatings) }
    val titleSuggestions = remember(tracks) { MetadataCleanupHelper.findMessyTitleSuggestions(tracks) }
    val filteredGenres = remember(genreGroups, genreQuery) {
        val q = genreQuery.trim().lowercase()
        if (q.isEmpty()) genreGroups
        else genreGroups.filter { it.name.lowercase().contains(q) }
    }
    val selectedGenre = remember(genreGroups, selectedGenreKey) {
        selectedGenreKey?.let { key -> genreGroups.firstOrNull { it.key == key } }
    }
    val selectedDecade = remember(decadeGroups, selectedDecadeKey) {
        selectedDecadeKey?.let { key -> decadeGroups.firstOrNull { it.decade == key } }
    }

    val missingCounts = remember(tracks) {
        MissingMetadataField.entries.associateWith { field ->
            filterMissingMetadata(tracks, field).size
        }
    }
    val totalMissingAny = remember(tracks) {
        tracks.count { t ->
            isMissingTag(t.artist) || isMissingTag(t.album) || isMissingTag(t.genre) || t.year <= 0
        }
    }
    val activeMissingTracks = remember(tracks, activeField) {
        filterMissingMetadata(tracks, activeField)
    }
    val visibleMissingTracks = remember(activeMissingTracks, detailTrackQuery) {
        filterTracksForCleanup(activeMissingTracks, detailTrackQuery)
    }
    val visibleGenreTracks = remember(selectedGenre, detailTrackQuery) {
        selectedGenre?.let { filterTracksForCleanup(it.tracks, detailTrackQuery) } ?: emptyList()
    }
    val visibleDecadeTracks = remember(selectedDecade, detailTrackQuery) {
        selectedDecade?.let { filterTracksForCleanup(it.tracks, detailTrackQuery) } ?: emptyList()
    }

    BackHandler(enabled = selectMode || selectedGenre != null || selectedDecade != null) {
        when {
            selectMode -> {
                selectMode = false
                selectedIds = emptySet()
            }
            selectedGenre != null -> selectedGenreKey = null
            selectedDecade != null -> selectedDecadeKey = null
        }
    }

    val batchTargetTracks = remember(tracks, selectedIds) {
        tracks.filter { it.id in selectedIds }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("genres_metadata_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopAppBar(
            title = {
                Text(
                    text = selectedGenre?.name ?: selectedDecade?.label ?: "Genres, Decades & Health",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = {
                        when {
                            selectedGenre != null -> selectedGenreKey = null
                            selectedDecade != null -> selectedDecadeKey = null
                            else -> vm.back()
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("genres_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = if (selectedGenre != null || selectedDecade != null) "Back to list" else "Back"
                    )
                }
            },
            actions = {
                if (selectedGenre != null || selectedDecade != null || selectedTab == 2) {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            selectMode = !selectMode
                            if (!selectMode) selectedIds = emptySet()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("metadata_select_mode_button")
                    ) {
                        Icon(
                            Icons.Rounded.Checklist,
                            contentDescription = if (selectMode) "Exit selection mode" else "Select multiple tracks for batch editing",
                            tint = if (selectMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                titleContentColor = MaterialTheme.colorScheme.onBackground
            )
        )

        Column(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize()
        ) {
            if (selectedGenre == null && selectedDecade == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = {
                            haptics.tick()
                            selectedTab = 0
                        },
                        label = { Text("Genres (${genreGroups.size})") },
                        leadingIcon = { Icon(Icons.Rounded.Category, null, Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("genres_tab_genres")
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = {
                            haptics.tick()
                            selectedTab = 1
                        },
                        label = { Text("Decades (${decadeGroups.size})") },
                        leadingIcon = { Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("genres_tab_decades")
                    )
                    FilterChip(
                        selected = selectedTab == 2,
                        onClick = {
                            haptics.tick()
                            selectedTab = 2
                        },
                        label = { Text("Health & Tags ($totalMissingAny)") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null, Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("genres_tab_missing")
                    )
                }
            }

            when {
                selectedGenre != null -> {
                    if (selectMode) {
                        BatchSelectionActionStrip(
                            selectedCount = selectedIds.size,
                            totalCount = visibleGenreTracks.size,
                            onSelectAll = { selectedIds = visibleGenreTracks.map { it.id }.toSet() },
                            onClear = { selectedIds = emptySet() },
                            onSetBatchCover = {
                                batchCoverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onEditBatch = { if (batchTargetTracks.isNotEmpty()) batchEditorOpen = true }
                        )
                    }
                    GenreDrilldownList(
                        genre = selectedGenre,
                        tracks = visibleGenreTracks,
                        query = detailTrackQuery,
                        onQueryChange = { detailTrackQuery = it },
                        bottomPad = bottomPad,
                        selectMode = selectMode,
                        selectedIds = selectedIds,
                        onToggleSelect = { id ->
                            selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                        },
                        onPlayAll = { shuffle ->
                            haptics.confirm()
                            vm.playQueue(visibleGenreTracks.ifEmpty { selectedGenre.tracks }, 0, shuffle = shuffle)
                        },
                        onPlayTrack = { idx ->
                            haptics.tick()
                            vm.playQueue(visibleGenreTracks, idx, shuffle = false)
                        },
                        onEditTrack = { track ->
                            haptics.tick()
                            vm.openTagEditor(track)
                        }
                    )
                }

                selectedDecade != null -> {
                    if (selectMode) {
                        BatchSelectionActionStrip(
                            selectedCount = selectedIds.size,
                            totalCount = visibleDecadeTracks.size,
                            onSelectAll = { selectedIds = visibleDecadeTracks.map { it.id }.toSet() },
                            onClear = { selectedIds = emptySet() },
                            onSetBatchCover = {
                                batchCoverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onEditBatch = { if (batchTargetTracks.isNotEmpty()) batchEditorOpen = true }
                        )
                    }
                    DecadeDrilldownList(
                        decade = selectedDecade,
                        tracks = visibleDecadeTracks,
                        query = detailTrackQuery,
                        onQueryChange = { detailTrackQuery = it },
                        bottomPad = bottomPad,
                        selectMode = selectMode,
                        selectedIds = selectedIds,
                        onToggleSelect = { id ->
                            selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                        },
                        onPlayAll = { shuffle ->
                            haptics.confirm()
                            vm.playQueue(visibleDecadeTracks.ifEmpty { selectedDecade.tracks }, 0, shuffle = shuffle)
                        },
                        onPlayTrack = { idx ->
                            haptics.tick()
                            vm.playQueue(visibleDecadeTracks, idx, shuffle = false)
                        },
                        onEditTrack = { track ->
                            haptics.tick()
                            vm.openTagEditor(track)
                        }
                    )
                }

                selectedTab == 0 -> {
                    GenresBrowserList(
                        genres = filteredGenres,
                        query = genreQuery,
                        onQueryChange = { genreQuery = it },
                        bottomPad = bottomPad,
                        onSelectGenre = { genre ->
                            haptics.tick()
                            selectedGenreKey = genre.key
                        },
                        onPlayGenre = { genre, shuffle ->
                            haptics.confirm()
                            vm.playQueue(genre.tracks, 0, shuffle = shuffle)
                        }
                    )
                }

                selectedTab == 1 -> {
                    DecadesBrowserList(
                        decades = decadeGroups,
                        bottomPad = bottomPad,
                        onSelectDecade = { group ->
                            haptics.tick()
                            selectedDecadeKey = group.decade
                        },
                        onPlayDecade = { group, shuffle ->
                            haptics.confirm()
                            vm.playQueue(group.tracks, 0, shuffle = shuffle)
                        }
                    )
                }

                else -> {
                    if (selectMode) {
                        BatchSelectionActionStrip(
                            selectedCount = selectedIds.size,
                            totalCount = visibleMissingTracks.size,
                            onSelectAll = { selectedIds = visibleMissingTracks.map { it.id }.toSet() },
                            onClear = { selectedIds = emptySet() },
                            onSetBatchCover = {
                                batchCoverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onEditBatch = { if (batchTargetTracks.isNotEmpty()) batchEditorOpen = true }
                        )
                    }
                    MissingMetadataList(
                        tracks = visibleMissingTracks,
                        unfilteredMissingCount = activeMissingTracks.size,
                        totalTracks = tracks.size,
                        query = detailTrackQuery,
                        onQueryChange = { detailTrackQuery = it },
                        health = libraryHealth,
                        activeField = activeField,
                        counts = missingCounts,
                        bottomPad = bottomPad,
                        selectMode = selectMode,
                        selectedIds = selectedIds,
                        onToggleSelect = { id ->
                            selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                        },
                        onSelectField = { field ->
                            haptics.tick()
                            activeField = field
                            selectedIds = emptySet()
                        },
                        onPlayTrack = { idx ->
                            haptics.tick()
                            vm.playQueue(visibleMissingTracks, idx, shuffle = false)
                        },
                        onEditTrack = { track ->
                            haptics.tick()
                            vm.openTagEditor(track)
                        },
                        titleCleanupCount = titleSuggestions.size,
                        onOpenTitleCleanup = {
                            haptics.tick()
                            titleCleanupDialogOpen = true
                        },
                        onSelectAllMissing = {
                            haptics.tick()
                            selectMode = true
                            selectedIds = visibleMissingTracks.map { it.id }.toSet()
                        },
                        artworkOverrideCount = artworkOverrideCount,
                        onRefreshArtworkCache = {
                            haptics.confirm()
                            scope.launch(Dispatchers.IO) {
                                ArtworkLoader.clearDiskCache(ctx)
                                withContext(Dispatchers.Main) {
                                    vm.snackbarMessage.value = "Artwork cache refreshed"
                                }
                            }
                        },
                        onClearCustomCovers = {
                            haptics.tick()
                            clearCoversConfirmOpen = true
                        }
                    )
                }
            }
        }
    }

    if (batchEditorOpen && batchTargetTracks.isNotEmpty()) {
        BatchTagEditorSheet(
            tracks = batchTargetTracks,
            vm = vm,
            onDismiss = {
                batchEditorOpen = false
                selectMode = false
                selectedIds = emptySet()
            }
        )
    }

    if (titleCleanupDialogOpen && titleSuggestions.isNotEmpty()) {
        TitleCleanupPreviewDialog(
            suggestions = titleSuggestions,
            onDismiss = { titleCleanupDialogOpen = false },
            onApply = { selectedUpdates ->
                titleCleanupDialogOpen = false
                if (selectedUpdates.isNotEmpty()) {
                    vm.batchUpdateTitles(selectedUpdates)
                }
            }
        )
    }

    if (clearCoversConfirmOpen) {
        AlertDialog(
            onDismissRequest = { clearCoversConfirmOpen = false },
            title = { Text("Clear custom cover art?") },
            text = {
                Text(
                    "This deletes all $artworkOverrideCount locally stored custom cover file(s) " +
                        "(including custom covers assigned to tracks and generated sample covers). " +
                        "Embedded audio artwork will be used instead."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        clearCoversConfirmOpen = false
                        haptics.confirm()
                        scope.launch {
                            ArtworkOverrideStore.clearAllOverrides(ctx)
                            artworkOverrideCount = withContext(Dispatchers.IO) {
                                ArtworkOverrideStore.countOverrides(ctx)
                            }
                            vm.snackbarMessage.value = "Cleared custom cover art"
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("confirm_clear_custom_covers_button")
                ) {
                    Text("Clear All", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { clearCoversConfirmOpen = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun BatchSelectionActionStrip(
    selectedCount: Int,
    totalCount: Int,
    onSelectAll: () -> Unit,
    onClear: () -> Unit,
    onSetBatchCover: () -> Unit,
    onEditBatch: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("metadata_batch_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "$selectedCount / $totalCount",
                style = MaterialTheme.typography.labelLarge.merge(TabularMono),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = if (selectedCount == totalCount && totalCount > 0) onClear else onSelectAll,
                modifier = Modifier.heightIn(min = 48.dp).testTag("metadata_select_all_button")
            ) {
                Text(if (selectedCount == totalCount && totalCount > 0) "Clear" else "All")
            }
            IconButton(
                onClick = onSetBatchCover,
                enabled = selectedCount > 0,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("metadata_batch_cover_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = "Assign cover art to selected tracks",
                    tint = if (selectedCount > 0) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.38f)
                )
            }
            Button(
                onClick = onEditBatch,
                enabled = selectedCount > 0,
                shape = CircleShape,
                modifier = Modifier.heightIn(min = 48.dp).testTag("metadata_batch_edit_button")
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Edit Tags", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GenresBrowserList(
    genres: List<GenreGroup>,
    query: String,
    onQueryChange: (String) -> Unit,
    bottomPad: androidx.compose.ui.unit.Dp,
    onSelectGenre: (GenreGroup) -> Unit,
    onPlayGenre: (GenreGroup, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPad + 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "genre_search") {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Filter genres…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear genre filter")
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
                    .testTag("genres_search_input")
            )
        }

        if (genres.isEmpty()) {
            item(key = "genres_empty") {
                EmptyLibraryCleanupCard(
                    title = if (query.isBlank()) "No genres found yet" else "No matching genres",
                    subtitle = if (query.isBlank()) {
                        "Scan your music folder or assign genre tags in the Missing Tags tab."
                    } else {
                        "Try clearing your filter query."
                    }
                )
            }
        } else {
            items(genres, key = { it.key }, contentType = { "genre_card" }) { genre ->
                val cardSpec = pulseCardStyleSpec()
                Surface(
                    onClick = { onSelectGenre(genre) },
                    shape = MaterialTheme.shapes.large,
                    color = cardSpec.containerColor,
                    border = cardSpec.border,
                    tonalElevation = cardSpec.elevation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("genre_card_${genre.key}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Artwork(
                            uri = genre.tracks.firstOrNull()?.uri,
                            size = 52.dp,
                            radius = 12.dp,
                            px = 160
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = genre.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${genre.trackCount} ${if (genre.trackCount == 1) "track" else "tracks"} · ${formatTotalDurationCompact(genre.totalDurationMs)}",
                                style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { onPlayGenre(genre, true) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle ${genre.name}")
                        }
                        FilledTonalIconButton(
                            onClick = { onPlayGenre(genre, false) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play ${genre.name}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GenreDrilldownList(
    genre: GenreGroup,
    tracks: List<Track>,
    query: String,
    onQueryChange: (String) -> Unit,
    bottomPad: androidx.compose.ui.unit.Dp,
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
        item(key = "genre_header") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "${genre.trackCount} ${if (genre.trackCount == 1) "track" else "tracks"} · ${formatTotalDurationCompact(genre.totalDurationMs)}",
                        style = MaterialTheme.typography.titleSmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onPlayAll(false) },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("genre_play_all_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play All", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onPlayAll(true) },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("genre_shuffle_all_button")
                        ) {
                            Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (genre.tracks.size > 5 || query.isNotBlank()) {
            item(key = "genre_detail_filter") {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(if (query.isBlank()) "Filter tracks in ${genre.name}…" else "${tracks.size} match(es)")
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
                        .testTag("genre_detail_filter_input")
                )
            }
        }

        if (tracks.isEmpty()) {
            item(key = "genre_detail_empty") {
                EmptyLibraryCleanupCard(
                    title = "No matching tracks",
                    subtitle = "Clear your filter to view all tracks in ${genre.name}."
                )
            }
        } else {
            itemsIndexed(tracks, key = { _, t -> t.id }) { idx, track ->
                CleanupTrackRow(
                    track = track,
                    subtitle = "${track.artist.ifBlank { "Unknown artist" }} · ${formatTime(track.durationMs)}",
                    selectMode = selectMode,
                    isSelected = track.id in selectedIds,
                    onClick = { if (selectMode) onToggleSelect(track.id) else onPlayTrack(idx) },
                    onEdit = { onEditTrack(track) }
                )
            }
        }
    }
}

@Composable
private fun MissingMetadataList(
    tracks: List<Track>,
    unfilteredMissingCount: Int,
    totalTracks: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    health: LibraryHealthSummary,
    activeField: MissingMetadataField,
    counts: Map<MissingMetadataField, Int>,
    bottomPad: androidx.compose.ui.unit.Dp,
    selectMode: Boolean,
    selectedIds: Set<String>,
    onToggleSelect: (String) -> Unit,
    onSelectField: (MissingMetadataField) -> Unit,
    onPlayTrack: (Int) -> Unit,
    onEditTrack: (Track) -> Unit,
    titleCleanupCount: Int = 0,
    onOpenTitleCleanup: () -> Unit = {},
    onSelectAllMissing: () -> Unit = {},
    artworkOverrideCount: Int = 0,
    onRefreshArtworkCache: () -> Unit = {},
    onClearCustomCovers: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPad + 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "library_health_overview", contentType = "overview") {
            LibraryHealthOverviewCard(
                health = health,
                onJumpToField = onSelectField
            )
        }
        item(key = "artwork_maintenance", contentType = "artwork_banner") {
            val cardSpec = pulseCardStyleSpec()
            Surface(
                shape = MaterialTheme.shapes.large,
                color = cardSpec.containerColor,
                border = cardSpec.border,
                tonalElevation = cardSpec.elevation,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("artwork_maintenance_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Artwork Maintenance",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (artworkOverrideCount > 0) {
                                    "$artworkOverrideCount custom cover file(s) · Select tracks to batch assign cover art"
                                } else {
                                    "Refresh stale thumbnails or select tracks to batch assign cover art"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (artworkOverrideCount > 0) {
                            TextButton(
                                onClick = onClearCustomCovers,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("clear_custom_covers_button")
                            ) {
                                Text("Clear Custom", fontWeight = FontWeight.SemiBold)
                            }
                        }
                        OutlinedButton(
                            onClick = onRefreshArtworkCache,
                            shape = CircleShape,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("refresh_artwork_cache_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Refresh", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        if (titleCleanupCount > 0) {
            item(key = "smart_title_cleanup", contentType = "cleanup_banner") {
                val cardSpec = pulseCardStyleSpec()
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = cardSpec.containerColor,
                    border = BorderStroke(cardSpec.border?.width ?: 1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    tonalElevation = cardSpec.elevation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smart_title_cleanup_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "$titleCleanupCount messy title${if (titleCleanupCount == 1) "" else "s"} found",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Strip underscores, (Official Audio), [HD], and extra spaces.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onOpenTitleCleanup,
                            shape = CircleShape,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("smart_title_cleanup_button")
                        ) {
                            Text("Review", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item(key = "missing_filter_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MissingMetadataField.entries.forEach { field ->
                    val count = counts[field] ?: 0
                    val isSelected = activeField == field
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectField(field) },
                        label = { Text("${field.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("metadata_filter_${field.name.lowercase()}")
                    )
                }
            }
        }

        item(key = "missing_summary") {
            val completePct = if (totalTracks > 0) {
                (((totalTracks - unfilteredMissingCount).coerceAtLeast(0)) * 100) / totalTracks
            } else 100
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (unfilteredMissingCount == 0) Icons.Rounded.CheckCircle else Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = if (unfilteredMissingCount == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (unfilteredMissingCount == 0) {
                                "Every track has ${activeField.label.lowercase()} info"
                            } else {
                                "$unfilteredMissingCount ${if (unfilteredMissingCount == 1) "track" else "tracks"} missing ${activeField.label}"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$completePct% library complete for ${activeField.label.lowercase()} tags",
                            style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (unfilteredMissingCount > 0 && !selectMode) {
                        TextButton(
                            onClick = onSelectAllMissing,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("metadata_select_all_missing_button")
                        ) {
                            Text("Select All", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (unfilteredMissingCount > 5 || query.isNotBlank()) {
            item(key = "missing_filter_bar") {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            if (query.isBlank()) "Filter by title, artist, album, or year…" else "${tracks.size} match(es)"
                        )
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
                        .testTag("metadata_filter_input")
                )
            }
        }

        if (tracks.isEmpty()) {
            item(key = "missing_empty") {
                EmptyLibraryCleanupCard(
                    title = if (query.isNotBlank()) "No matching tracks" else "All clean!",
                    subtitle = if (query.isNotBlank()) {
                        "Clear your filter to see all tracks missing ${activeField.label.lowercase()} tags."
                    } else {
                        "No tracks are missing ${activeField.label.lowercase()} tags right now."
                    }
                )
            }
        } else {
            itemsIndexed(tracks, key = { _, t -> t.id }, contentType = { _, _ -> "cleanup_track" }) { idx, track ->
                val hint = when (activeField) {
                    MissingMetadataField.ARTIST -> "Missing Artist · ${track.album.ifBlank { "No album" }}"
                    MissingMetadataField.ALBUM -> "Missing Album · ${track.artist.ifBlank { "Unknown artist" }}"
                    MissingMetadataField.GENRE -> "Missing Genre · ${track.artist.ifBlank { "Unknown artist" }}"
                    MissingMetadataField.YEAR -> "Missing Year · ${track.artist.ifBlank { "Unknown artist" }}"
                }
                CleanupTrackRow(
                    track = track,
                    subtitle = hint,
                    selectMode = selectMode,
                    isSelected = track.id in selectedIds,
                    onClick = { if (selectMode) onToggleSelect(track.id) else onPlayTrack(idx) },
                    onEdit = { onEditTrack(track) }
                )
            }
        }
    }
}

@Composable
private fun CleanupTrackRow(
    track: Track,
    subtitle: String,
    selectMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    val cardSpec = pulseCardStyleSpec()
    Surface(
        onClick = onClick,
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onClick() }
                )
            }
            Artwork(
                uri = track.uri,
                size = 46.dp,
                radius = 10.dp,
                px = 140
            )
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
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!selectMode) {
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("metadata_edit_${track.id}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryCleanupCard(
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TitleCleanupPreviewDialog(
    suggestions: List<TitleCleanupSuggestion>,
    onDismiss: () -> Unit,
    onApply: (List<Pair<String, String>>) -> Unit
) {
    var checkedIds by remember(suggestions) {
        mutableStateOf(suggestions.map { it.trackId }.toSet())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Clean Messy Titles (${checkedIds.size}/${suggestions.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Preview changes before applying. Undo is available afterwards.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            checkedIds = if (checkedIds.size == suggestions.size) emptySet()
                            else suggestions.map { it.trackId }.toSet()
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (checkedIds.size == suggestions.size) "None" else "All")
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(suggestions, key = { it.trackId }) { item ->
                        val checked = item.trackId in checkedIds
                        Surface(
                            onClick = {
                                checkedIds = if (checked) checkedIds - item.trackId else checkedIds + item.trackId
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        checkedIds = if (checked) checkedIds - item.trackId else checkedIds + item.trackId
                                    }
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = item.oldTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "→ ${item.newTitle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val payload = suggestions.filter { it.trackId in checkedIds }.map { it.trackId to it.newTitle }
                    onApply(payload)
                },
                enabled = checkedIds.isNotEmpty(),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("title_cleanup_apply_button")
            ) {
                Text("Clean ${checkedIds.size}", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}
