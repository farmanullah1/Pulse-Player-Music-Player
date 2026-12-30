package com.pulse.player.ui.screens

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Reorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import com.pulse.player.ui.util.PlaylistSortMode
import com.pulse.player.ui.util.findPlaylistDuplicateIndices
import com.pulse.player.ui.util.sortTracksForPlaylist
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.library.AlbumJourneyCalc
import com.pulse.player.library.FolderTreeBuilder
import com.pulse.player.playback.Track
import com.pulse.player.ui.components.BulkSelectionBar
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.PulseTopBar
import com.pulse.player.ui.components.SwipeActionConfig
import com.pulse.player.ui.components.TrackRow
import com.pulse.player.ui.components.resolveTrackSwipeConfig
import com.pulse.player.ui.theme.Pulse
import com.pulse.player.ui.viewmodel.LibraryBrowserCoordinator
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun DetailScreen(vm: MainViewModel, detail: Screen.Detail, modifier: Modifier = Modifier) {
    val allTracks by vm.tracks.collectAsStateWithLifecycle()
    val notFavoriteTracks by vm.notFavoriteTracks.collectAsStateWithLifecycle()
    val neverPlayed by vm.neverPlayed.collectAsStateWithLifecycle()
    val forgottenFavs by vm.forgottenFavorites.collectAsStateWithLifecycle()
    val longTracks by vm.longTracks.collectAsStateWithLifecycle()
    val topPlayed by vm.topPlayedTracks.collectAsStateWithLifecycle()
    val recentlyPlayed by vm.recentlyPlayedTracks.collectAsStateWithLifecycle()
    val filterState by vm.filterState.collectAsStateWithLifecycle()
    val trackRatings by vm.trackRatings.collectAsStateWithLifecycle()
    val trackNotes by vm.trackNotes.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val pinnedPlaylists by vm.pinnedPlaylists.collectAsStateWithLifecycle()
    val pinnedAlbums by vm.pinnedAlbums.collectAsStateWithLifecycle()
    val pinnedArtists by vm.pinnedArtists.collectAsStateWithLifecycle()
    val pinnedFolders by vm.pinnedFolders.collectAsStateWithLifecycle()
    val sortField by vm.sortField.collectAsStateWithLifecycle()
    val sortAsc by vm.sortAscending.collectAsStateWithLifecycle()
    val bottomPad = LocalBottomOverlayPadding.current
    val coroutineScope = rememberCoroutineScope()

    val isPlaylist = detail.kind == "playlist"
    val playlistId = remember(detail) { if (isPlaylist) detail.key.toLongOrNull() else null }
    val smartPlaylistId = remember(detail) { if (detail.kind == "smart_custom") detail.key.toLongOrNull() else null }
    val customSmartPlaylists by vm.customSmartPlaylists.collectAsStateWithLifecycle()
    val smartDef = remember(customSmartPlaylists, smartPlaylistId) {
        smartPlaylistId?.let { id -> customSmartPlaylists.firstOrNull { it.id == id } }
    }
    val smartTracks by remember(smartPlaylistId) {
        if (smartPlaylistId != null) vm.observeSmartPlaylistTracks(smartPlaylistId) else flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val playlistName by remember(playlistId) {
        if (playlistId != null) vm.playlistName(playlistId) else flowOf("Playlist")
    }.collectAsStateWithLifecycle(initialValue = "Playlist")
    val playlistTracks by remember(playlistId) {
        if (playlistId != null) vm.playlistTracks(playlistId) else flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val playbackStatus by remember(vm) {
        vm.player.state.map { it.mediaId to it.isPlaying }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null to false)
    val (currentMediaId, isPlaying) = playbackStatus
    val selected by vm.selected.collectAsStateWithLifecycle()
    val selectMode by vm.selectMode.collectAsStateWithLifecycle()
    val swipeRightAction by vm.trackSwipeRightAction.collectAsStateWithLifecycle()
    val swipeLeftAction by vm.trackSwipeLeftAction.collectAsStateWithLifecycle()

    var reorderMode by remember(detail) { mutableStateOf(false) }
    var renameDialogOpen by remember { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var filterQuery by rememberSaveable(detail.kind, detail.key) { mutableStateOf("") }

    val canPinDetail = detail.kind in setOf("playlist", "album", "artist", "folder")
    val isPinnedDetail = remember(detail, pinnedPlaylists, pinnedAlbums, pinnedArtists, pinnedFolders) {
        when (detail.kind) {
            "playlist" -> detail.key in pinnedPlaylists
            "album" -> detail.key.trim().lowercase() in pinnedAlbums
            "artist" -> detail.key.trim().lowercase() in pinnedArtists
            "folder" -> detail.key in pinnedFolders
            else -> false
        }
    }
    val detailListState = vm.lazyListStateFor("detail:${detail.kind}:${detail.key}")

    val exportM3u8Launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { destUri ->
        if (destUri != null && playlistId != null) {
            vm.exportPlaylistM3u8(playlistId, playlistName, destUri)
        }
    }

    val splitMultiArtists by vm.splitMultiArtists.collectAsStateWithLifecycle()
    val artistSplitExceptions by vm.artistSplitExceptions.collectAsStateWithLifecycle()
    val folderTreeMode by vm.folderViewTreeMode.collectAsStateWithLifecycle()

    val isNotFavorites = detail.kind == "system" && detail.key == "not_favorites"
    val quickMixSeed = remember(detail) { System.currentTimeMillis() }

    val (title, subtitle, baseList) = remember(
        detail,
        allTracks,
        notFavoriteTracks,
        neverPlayed,
        forgottenFavs,
        longTracks,
        topPlayed,
        recentlyPlayed,
        playlistName,
        playlistTracks,
        smartDef,
        smartTracks,
        splitMultiArtists,
        artistSplitExceptions,
        folderTreeMode,
        trackRatings
    ) {
        when (detail.kind) {
            "playlist" -> Triple(playlistName, "${playlistTracks.size} songs · Custom playlist", playlistTracks)
            "smart_custom" -> Triple(smartDef?.name ?: "Smart Playlist", "${smartTracks.size} songs · Smart rule", smartTracks)
            "genre" -> {
                val targetGenre = detail.key.trim()
                val matches = allTracks.filter { it.genre.trim().equals(targetGenre, ignoreCase = true) }
                Triple(targetGenre, "${matches.size} songs · Genre", matches)
            }
            "decade" -> {
                val decadeStart = detail.key.toIntOrNull()
                val matches = if (decadeStart != null) allTracks.filter { it.year in decadeStart until (decadeStart + 10) } else emptyList()
                Triple("${detail.key}s", "${matches.size} songs · Era", matches)
            }
            "album" -> {
                val targetAlbum = detail.key.trim()
                val matches = allTracks.filter {
                    it.album.trim().ifBlank { "Unknown Album" }.equals(targetAlbum, ignoreCase = true)
                }
                Triple(detail.key, "${matches.size} songs · ${matches.firstOrNull()?.artist.orEmpty()}", matches)
            }
            "artist" -> {
                val matches = LibraryBrowserCoordinator.tracksForArtist(allTracks, detail.key, splitMultiArtists, artistSplitExceptions)
                Triple(detail.key, "${matches.size} songs", matches)
            }
            "folder" -> {
                val matches = FolderTreeBuilder.tracksUnderFolder(allTracks, detail.key, recursive = folderTreeMode)
                Triple(detail.key.substringAfterLast('/'), "${matches.size} songs in ${detail.key}", matches)
            }
            "system" -> when (detail.key) {
                "favorites" -> {
                    val matches = allTracks.filter { it.isFavorite }
                    Triple("My Favourites", "${matches.size} songs", matches)
                }
                "top_rated" -> {
                    val matches = allTracks
                        .filter { (trackRatings[it.id] ?: 0) >= 4 }
                        .sortedByDescending { trackRatings[it.id] ?: 0 }
                    Triple("Top Rated (4★+)", "${matches.size} songs", matches)
                }
                "not_favorites" -> Triple("Not in Favourites", "${notFavoriteTracks.size} songs", notFavoriteTracks)
                "recent_added" -> {
                    val matches = allTracks.sortedByDescending { it.dateAddedMs }.take(50)
                    Triple("Recently Added", "${matches.size} songs", matches)
                }
                "top_tracks" -> Triple("Most Played", "${topPlayed.size} songs", topPlayed)
                "recently_played" -> Triple("Recently Played", "${recentlyPlayed.size} songs", recentlyPlayed)
                "fresh_finds" -> {
                    val matches = allTracks.sortedByDescending { it.dateAddedMs }.take(25)
                    Triple("Fresh Finds (Quick Mix)", "${matches.size} songs", matches)
                }
                "quick_mix" -> {
                    val shuffled = allTracks.shuffled(Random(quickMixSeed)).take(30)
                    Triple("Auto-DJ Quick Mix", "${shuffled.size} songs", shuffled)
                }
                "never_played" -> Triple("Never Played", "${neverPlayed.size} songs", neverPlayed)
                "forgotten_favorites" -> Triple("Forgotten Favourites (30 days)", "${forgottenFavs.size} songs", forgottenFavs)
                "long_tracks" -> Triple("Long Tracks (7 min+)", "${longTracks.size} songs", longTracks)
                else -> Triple("Playlist", "${allTracks.size} songs", allTracks)
            }
            else -> Triple("Playlist", "${allTracks.size} songs", allTracks)
        }
    }

    val neverPlayedIds = remember(neverPlayed) { neverPlayed.mapTo(HashSet()) { it.id } }
    val displayList: List<Track> = remember(baseList, filterState, sortField, sortAsc, reorderMode, isPlaylist, neverPlayedIds, trackRatings, filterQuery, trackNotes) {
        if (reorderMode && isPlaylist) {
            baseList
        } else {
            val filtered = if (filterState.activeCount == 0) {
                baseList
            } else {
                baseList.filter { t ->
                    (!filterState.favoritesOnly || t.isFavorite) &&
                        (!filterState.hiResOnly || vm.isHiResTrack(t)) &&
                        (!filterState.longOnly || t.durationMs >= 420_000L) &&
                        (!filterState.unplayedOnly || t.id in neverPlayedIds) &&
                        (!filterState.topRatedOnly || (trackRatings[t.id] ?: 0) >= 4)
                }
            }
            val q = filterQuery.trim().lowercase()
            val queryFiltered = if (q.isEmpty()) filtered else filtered.filter { t ->
                t.title.lowercase().contains(q) ||
                    t.artist.lowercase().contains(q) ||
                    t.album.lowercase().contains(q) ||
                    trackNotes[t.id].orEmpty().lowercase().contains(q)
            }
            if (isPlaylist) queryFiltered else vm.sortTrackList(queryFiltered, sortField, sortAsc)
        }
    }
    val playingIndexInDetail = remember(displayList, currentMediaId) {
        if (currentMediaId == null) -1 else displayList.indexOfFirst { it.id == currentMediaId }
    }

    var backProgress by remember { mutableFloatStateOf(0f) }
    var backEdge by remember { mutableStateOf(BackEventCompat.EDGE_LEFT) }
    PredictiveBackHandler { progressFlow ->
        try {
            progressFlow.collect { ev ->
                backProgress = ev.progress
                backEdge = ev.swipeEdge
            }
            backProgress = 0f
            when {
                reorderMode -> reorderMode = false
                selectMode -> vm.clearSelect()
                else -> vm.back()
            }
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer {
                val scale = 1f - backProgress * 0.06f
                scaleX = scale
                scaleY = scale
                val dir = if (backEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                translationX = dir * backProgress * 44f
                alpha = 1f - backProgress * 0.12f
            }
            .clip(RoundedCornerShape((backProgress * 22f).dp))
    ) {
        Column(Modifier.fillMaxSize()) {
            PulseTopBar(
                title = title,
                subtitle = if (reorderMode) "Reorder tracks" else subtitle,
                onBack = {
                    when {
                        reorderMode -> reorderMode = false
                        selectMode -> vm.clearSelect()
                        else -> vm.back()
                    }
                },
                actions = {
                    if (canPinDetail && !reorderMode) {
                        IconButton(
                            onClick = {
                                when (detail.kind) {
                                    "playlist" -> playlists.firstOrNull { it.id == playlistId }?.let { vm.togglePinnedPlaylist(it) }
                                    "album" -> vm.togglePinnedAlbum(detail.key)
                                    "artist" -> vm.togglePinnedArtist(detail.key)
                                    "folder" -> vm.togglePinnedFolder(detail.key)
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("detail_pin_button")
                        ) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = if (isPinnedDetail) "Unpin $title" else "Pin $title",
                                tint = if (isPinnedDetail) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (displayList.isNotEmpty() && !reorderMode) {
                        IconButton(
                            onClick = { vm.toggleSelectMode() },
                            modifier = Modifier.size(48.dp).testTag("detail_select_mode_button")
                        ) {
                            Icon(Icons.Rounded.Checklist, "Select tracks", tint = if (selectMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    if (smartDef != null) {
                        IconButton(
                            onClick = { vm.openSmartPlaylistBuilder(smartDef) },
                            modifier = Modifier.size(48.dp).testTag("detail_edit_smart_rules_button")
                        ) {
                            Icon(Icons.Rounded.Edit, "Edit smart playlist rules", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (isPlaylist && playlistId != null) {
                        if (!reorderMode && playlistTracks.size > 1) {
                            Box {
                                IconButton(
                                    onClick = { sortMenuOpen = true },
                                    modifier = Modifier.size(48.dp).testTag("detail_sort_playlist_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Sort,
                                        "Sort playlist tracks",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                DropdownMenu(
                                    expanded = sortMenuOpen,
                                    onDismissRequest = { sortMenuOpen = false }
                                ) {
                                    PlaylistSortMode.entries.forEach { mode ->
                                        DropdownMenuItem(
                                            text = { Text(mode.label) },
                                            onClick = {
                                                sortMenuOpen = false
                                                val prevIds = playlistTracks.map { it.id }
                                                val sorted = sortTracksForPlaylist(
                                                    tracks = playlistTracks,
                                                    ratings = trackRatings,
                                                    mode = mode,
                                                    seed = System.currentTimeMillis()
                                                )
                                                val nextIds = sorted.map { it.id }
                                                if (nextIds != prevIds) {
                                                    vm.reorderPlaylistTracksWithUndo(
                                                        playlistId = playlistId,
                                                        previousIds = prevIds,
                                                        newIds = nextIds,
                                                        label = "Sorted by ${mode.label}"
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        if (!reorderMode) {
                            IconButton(
                                onClick = {
                                    val safeFileName = title.ifBlank { "playlist" }.replace(Regex("[^a-zA-Z0-9._ -]"), "_")
                                    exportM3u8Launcher.launch("$safeFileName.m3u8")
                                },
                                modifier = Modifier.size(48.dp).testTag("detail_export_m3u8_button")
                            ) {
                                Icon(Icons.Rounded.Upload, "Export playlist as M3U8", tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        IconButton(onClick = { renameDialogOpen = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Edit, "Rename playlist", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick = { reorderMode = !reorderMode }, modifier = Modifier.size(48.dp)) {
                            Icon(
                                if (reorderMode) Icons.Rounded.Check else Icons.Rounded.Reorder,
                                if (reorderMode) "Finish reordering" else "Reorder tracks",
                                tint = if (reorderMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            )

            val duplicateIndices = remember(isPlaylist, playlistTracks) {
                if (isPlaylist) findPlaylistDuplicateIndices(playlistTracks) else emptyList()
            }

            val isAlbumDetail = detail.kind == "album"
            val albumJourney = remember(isAlbumDetail, baseList, neverPlayedIds, topPlayed) {
                if (!isAlbumDetail || baseList.isEmpty()) null else {
                    val topIndex = topPlayed.mapIndexed { idx, t -> t.id to (topPlayed.size - idx + 1) }.toMap()
                    val playCounts = baseList.associate { t ->
                        val count = when {
                            t.id in neverPlayedIds -> 0
                            t.id in topIndex -> topIndex[t.id] ?: 1
                            else -> 1
                        }
                        t.id to count
                    }
                    AlbumJourneyCalc.build(baseList, playCounts)
                }
            }
            val showAlbumJourney = !reorderMode && albumJourney != null
            val showFilterBar = !reorderMode && baseList.size > 5
            val showDupBanner = !reorderMode && isPlaylist && playlistId != null && !selectMode && duplicateIndices.isNotEmpty()
            val showSwipeHint = !reorderMode && isNotFavorites && displayList.isNotEmpty() && !selectMode
            val showJumpChip = !reorderMode && playingIndexInDetail >= 0
            val headerItemCount = if (reorderMode) 1 else {
                1 + (if (showAlbumJourney) 1 else 0) + (if (showFilterBar) 1 else 0) + (if (showJumpChip) 1 else 0) +
                    (if (showDupBanner) 1 else 0) + (if (showSwipeHint) 1 else 0)
            }

            LazyColumn(
                state = detailListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = if (selectMode) bottomPad + 80.dp else bottomPad)
            ) {
                if (!reorderMode) {
                    item(contentType = "header") {
                        DetailCollectionHeader(
                            vm = vm,
                            title = title,
                            subtitle = if (filterQuery.isNotBlank()) "${displayList.size} of ${baseList.size} matching" else subtitle,
                            artUri = baseList.firstOrNull()?.uri,
                            totalDurationMs = remember(displayList) { displayList.sumOf { it.durationMs.coerceAtLeast(0L) } },
                            showActions = displayList.isNotEmpty(),
                            isTrackTab = !isPlaylist,
                            onPlayAll = { vm.player.playQueue(displayList, 0) },
                            onShuffleAll = { vm.player.playQueue(displayList.shuffled(Random(System.currentTimeMillis())), 0) }
                        )
                    }
                    if (showAlbumJourney && albumJourney != null) {
                        item(key = "album_journey", contentType = "album_journey") {
                            AlbumJourneyCard(
                                summary = albumJourney,
                                onPlayUnplayedFirst = {
                                    vm.snackbarMessage.value = "Playing unplayed tracks first (${albumJourney.unplayedCount} new)"
                                    vm.player.playQueue(albumJourney.unplayedFirstQueue, 0)
                                },
                                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                            )
                        }
                    }
                    if (showFilterBar) {
                        item(key = "detail_filter_bar", contentType = "filter_input") {
                            OutlinedTextField(
                                value = filterQuery,
                                onValueChange = { filterQuery = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .testTag("detail_filter_input"),
                                placeholder = { Text("Filter tracks in $title") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                },
                                trailingIcon = {
                                    if (filterQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { filterQuery = "" },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Clear filter")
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
                        }
                    }
                    if (showJumpChip) {
                        item(key = "detail_jump_playing", contentType = "jump_chip") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 2.dp)
                            ) {
                                AssistChip(
                                    onClick = {
                                        coroutineScope.launch {
                                            detailListState.animateScrollToItem(headerItemCount + playingIndexInDetail)
                                        }
                                    },
                                    label = { Text("Jump to Playing") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        leadingIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("detail_jump_playing_chip")
                                )
                            }
                        }
                    }
                    if (showDupBanner) {
                        item(contentType = "playlist_dup_banner") {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                        .testTag("detail_duplicate_banner")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = "${duplicateIndices.size} duplicate ${if (duplicateIndices.size == 1) "track" else "tracks"} found",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                            Text(
                                                text = "Keeps the first copy and cleans extra matches",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.82f)
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                val dupSet = duplicateIndices.toHashSet()
                                                val keptIds = playlistTracks.filterIndexed { idx, _ -> idx !in dupSet }.map { it.id }
                                                vm.reorderPlaylistTracks(playlistId, keptIds)
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("detail_remove_duplicates_button")
                                        ) {
                                            Text("Clean Up")
                                        }
                                    }
                                }
                        }
                    }
                    if (showSwipeHint) {
                        item(contentType = "swipe_hint") {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .testTag("not_favorites_swipe_hint")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Swipe, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Swipe right → My Favourites  ·  Swipe left → Recycle Bin  ·  Tap to play",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item(contentType = "reorder_banner") {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Use the arrows to move tracks up or down, or remove items from this playlist.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                if (displayList.isEmpty()) {
                    item(contentType = "empty") { DetailEmptyState(detail = detail, baseCount = baseList.size) }
                } else if (reorderMode && playlistId != null) {
                    itemsIndexed(
                        displayList,
                        key = { _, it -> it.id },
                        contentType = { _, _ -> "reorder_track" }
                    ) { index, track ->
                        DetailReorderTrackRow(
                            track = track,
                            canMoveUp = index > 0,
                            canMoveDown = index < displayList.lastIndex,
                            onMoveUp = {
                                if (index > 0) {
                                    val ids = displayList.map { it.id }.toMutableList()
                                    ids.add(index - 1, ids.removeAt(index))
                                    vm.reorderPlaylistTracks(playlistId, ids)
                                }
                            },
                            onMoveDown = {
                                if (index < displayList.lastIndex) {
                                    val ids = displayList.map { it.id }.toMutableList()
                                    ids.add(index + 1, ids.removeAt(index))
                                    vm.reorderPlaylistTracks(playlistId, ids)
                                }
                            },
                            onRemove = {
                                vm.removeTrackFromPlaylist(playlistId, track.id)
                                vm.snackbarMessage.value = "Removed '${track.title}' from playlist"
                            }
                        )
                    }
                } else {
                    itemsIndexed(
                        displayList,
                        key = { index, it -> "${it.id}_$index" },
                        contentType = { _, _ -> "track" }
                    ) { index, track ->
                        TrackRow(
                            t = track,
                            current = track.id == currentMediaId,
                            playing = isPlaying,
                            selected = track.id in selected,
                            selectMode = selectMode,
                            highlightQuery = filterQuery,
                            rating = trackRatings[track.id] ?: 0,
                            hasNote = !trackNotes[track.id].isNullOrBlank(),
                            rightSwipeConfig = if (isNotFavorites) {
                                SwipeActionConfig(
                                    icon = Icons.Rounded.Favorite,
                                    label = "Favourite",
                                    tint = Pulse.Mint,
                                    accessibilityLabel = "Move to My Favourites",
                                    onSwipe = { vm.favoriteWithUndo(track) }
                                )
                            } else {
                                resolveTrackSwipeConfig(swipeRightAction, track, vm)
                            },
                            leftSwipeConfig = if (isNotFavorites) {
                                SwipeActionConfig(
                                    icon = Icons.Rounded.DeleteOutline,
                                    label = "Recycle Bin",
                                    tint = MaterialTheme.colorScheme.error,
                                    accessibilityLabel = "Move to Recycle Bin",
                                    onSwipe = { vm.moveToRecycleBin(track) }
                                )
                            } else {
                                resolveTrackSwipeConfig(swipeLeftAction, track, vm)
                            },
                            onClick = { if (selectMode) vm.toggleSelect(track.id) else vm.playQueue(displayList, index) },
                            onLongClick = { vm.toggleSelect(track.id) },
                            onMore = { vm.openTrackMenu(track) }
                        )
                    }
                }
            }
        }

        if (selectMode) {
            BulkSelectionBar(
                selectedCount = selected.size,
                onSelectAll = { vm.selectAll(displayList.map { it.id }) },
                onAddToPlaylist = { vm.openBatchAddToPlaylist() },
                onBatchEditTags = { vm.openBatchTagEditor() },
                onPlayNext = { vm.playSelectedNext() },
                onFavorite = { vm.favoriteSelected() },
                onMoveToRecycleBin = { vm.moveSelectedToRecycleBin() },
                onClose = { vm.clearSelect() },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomPad, start = 16.dp, end = 16.dp)
            )
        }
    }

    if (renameDialogOpen && playlistId != null) {
        RenamePlaylistDialog(
            initialName = playlistName,
            onConfirm = { newName -> vm.renamePlaylist(playlistId, newName); renameDialogOpen = false },
            onDismiss = { renameDialogOpen = false }
        )
    }
}
