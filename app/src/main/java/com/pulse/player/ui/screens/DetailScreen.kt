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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Reorder
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.library.FolderTreeBuilder
import com.pulse.player.playback.Track
import com.pulse.player.ui.components.BulkSelectionBar
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.PulseTopBar
import com.pulse.player.ui.components.SwipeActionConfig
import com.pulse.player.ui.components.TrackRow
import com.pulse.player.ui.theme.Pulse
import com.pulse.player.ui.viewmodel.LibraryBrowserCoordinator
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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
    val sortField by vm.sortField.collectAsStateWithLifecycle()
    val sortAsc by vm.sortAscending.collectAsStateWithLifecycle()
    val bottomPad = LocalBottomOverlayPadding.current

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

    var reorderMode by remember(detail) { mutableStateOf(false) }
    var renameDialogOpen by remember { mutableStateOf(false) }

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
        folderTreeMode
    ) {
        when (detail.kind) {
            "playlist" -> Triple(playlistName, "${playlistTracks.size} songs · Custom playlist", playlistTracks)
            "smart_custom" -> Triple(smartDef?.name ?: "Smart Playlist", "${smartTracks.size} songs · Smart rule", smartTracks)
            "genre" -> {
                val matches = allTracks.filter { it.genre.equals(detail.key, ignoreCase = true) }
                Triple(detail.key, "${matches.size} songs · Genre", matches)
            }
            "decade" -> {
                val decadeStart = detail.key.toIntOrNull()
                val matches = if (decadeStart != null) allTracks.filter { it.year in decadeStart until (decadeStart + 10) } else emptyList()
                Triple("${detail.key}s", "${matches.size} songs · Era", matches)
            }
            "album" -> {
                val matches = allTracks.filter { it.album.equals(detail.key, ignoreCase = true) }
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
    val displayList: List<Track> = remember(baseList, filterState, sortField, sortAsc, reorderMode, isPlaylist, neverPlayedIds) {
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
                        (!filterState.unplayedOnly || t.id in neverPlayedIds)
                }
            }
            if (isPlaylist) filtered else vm.sortTrackList(filtered, sortField, sortAsc)
        }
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

            LazyColumn(
                state = vm.lazyListStateFor("detail:${detail.kind}:${detail.key}"),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = if (selectMode) bottomPad + 80.dp else bottomPad)
            ) {
                if (!reorderMode) {
                    item(contentType = "header") {
                        DetailCollectionHeader(
                            vm = vm,
                            title = title,
                            subtitle = subtitle,
                            artUri = baseList.firstOrNull()?.uri,
                            totalDurationMs = remember(displayList) { displayList.sumOf { it.durationMs.coerceAtLeast(0L) } },
                            showActions = displayList.isNotEmpty(),
                            isTrackTab = !isPlaylist,
                            onPlayAll = { vm.player.playQueue(displayList, 0) },
                            onShuffleAll = { vm.player.playQueue(displayList.shuffled(Random(System.currentTimeMillis())), 0) }
                        )
                    }
                    if (isNotFavorites && displayList.isNotEmpty() && !selectMode) {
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
                        key = { index, it -> "${it.id}_$index" },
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
                        key = { index, it -> if (isPlaylist) "${it.id}_$index" else it.id },
                        contentType = { _, _ -> "track" }
                    ) { index, track ->
                        TrackRow(
                            t = track,
                            current = track.id == currentMediaId,
                            playing = isPlaying,
                            selected = track.id in selected,
                            selectMode = selectMode,
                            onSwipeRightQueue = if (!isNotFavorites) {
                                { vm.playNext(track); vm.snackbarMessage.value = "Queued next: ${track.title}" }
                            } else null,
                            onSwipeLeftFavorite = if (!isNotFavorites) {
                                {
                                    vm.toggleFavorite(track.id)
                                    vm.snackbarMessage.value = if (!track.isFavorite) "Added to favourites" else "Removed from favourites"
                                }
                            } else null,
                            rightSwipeConfig = if (isNotFavorites) {
                                SwipeActionConfig(
                                    icon = Icons.Rounded.Favorite,
                                    label = "Favourite",
                                    tint = Pulse.Mint,
                                    accessibilityLabel = "Move to My Favourites",
                                    onSwipe = { vm.favoriteWithUndo(track) }
                                )
                            } else null,
                            leftSwipeConfig = if (isNotFavorites) {
                                SwipeActionConfig(
                                    icon = Icons.Rounded.DeleteOutline,
                                    label = "Recycle Bin",
                                    tint = MaterialTheme.colorScheme.error,
                                    accessibilityLabel = "Move to Recycle Bin",
                                    onSwipe = { vm.moveToRecycleBin(track) }
                                )
                            } else null,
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
