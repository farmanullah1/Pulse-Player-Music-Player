package com.pulse.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.ui.components.BulkSelectionBar
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.TrackRow
import com.pulse.player.ui.components.resolveTrackSwipeConfig
import com.pulse.player.ui.util.MetadataCleanupHelper
import com.pulse.player.ui.util.SearchQuickFilterState
import com.pulse.player.ui.util.matchBookmarkNotes
import com.pulse.player.ui.util.matchLyricSnippets
import com.pulse.player.ui.util.matchTrackNotes
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.MainViewModel
import com.pulse.player.ui.viewmodel.SearchScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.random.Random

@Composable
fun SearchScreen(vm: MainViewModel) {
    val query by vm.searchQuery.collectAsStateWithLifecycle()
    val scope by vm.searchScope.collectAsStateWithLifecycle()
    val results by vm.searchResults.collectAsStateWithLifecycle()
    val artistMatches by vm.searchArtistResults.collectAsStateWithLifecycle()
    val albumMatches by vm.searchAlbumResults.collectAsStateWithLifecycle()
    val folderMatches by vm.searchFolderResults.collectAsStateWithLifecycle()
    val scopeCounts by vm.searchScopeCounts.collectAsStateWithLifecycle()
    val recentSearches by vm.recentSearches.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val selectMode by vm.selectMode.collectAsStateWithLifecycle()
    val swipeRightAction by vm.trackSwipeRightAction.collectAsStateWithLifecycle()
    val swipeLeftAction by vm.trackSwipeLeftAction.collectAsStateWithLifecycle()
    val sortField by vm.sortField.collectAsStateWithLifecycle()
    val sortAsc by vm.sortAscending.collectAsStateWithLifecycle()
    val bottomPad = LocalBottomOverlayPadding.current
    val focusManager = LocalFocusManager.current
    val haptics = rememberPulseHaptics()
    val allTracks by vm.tracks.collectAsStateWithLifecycle()
    val trackRatings by vm.trackRatings.collectAsStateWithLifecycle()
    val trackNotes by vm.trackNotes.collectAsStateWithLifecycle()
    val pinnedAlbums by vm.pinnedAlbums.collectAsStateWithLifecycle()
    val pinnedArtists by vm.pinnedArtists.collectAsStateWithLifecycle()
    val pinnedFolders by vm.pinnedFolders.collectAsStateWithLifecycle()
    val pinnedPlaylists by vm.pinnedPlaylists.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val allBookmarks by vm.allBookmarks.collectAsStateWithLifecycle(initialValue = emptyList())
    val allLyrics by vm.allLyrics.collectAsStateWithLifecycle(initialValue = emptyList())
    val recentlyPlayed by vm.recentlyPlayedTracks.collectAsStateWithLifecycle()
    val topPlayed by vm.topPlayedTracks.collectAsStateWithLifecycle()
    val lyricsTrackIds = remember(allLyrics) { allLyrics.mapTo(HashSet()) { it.trackId } }
    val playedTrackIds = remember(recentlyPlayed, topPlayed) {
        buildSet(recentlyPlayed.size + topPlayed.size) {
            recentlyPlayed.forEach { add(it.id) }
            topPlayed.forEach { add(it.id) }
        }
    }
    var quickFilters by remember { mutableStateOf(SearchQuickFilterState()) }

    val baseResults = if (query.isBlank() && scope != SearchScope.FAVORITES && quickFilters.hasAnyActive) {
        allTracks
    } else {
        results
    }

    val filteredResults = remember(baseResults, quickFilters, trackRatings, lyricsTrackIds, playedTrackIds) {
        if (!quickFilters.hasAnyActive) {
            baseResults
        } else {
            baseResults.filter { t ->
                MetadataCleanupHelper.matchesSearchQuickFilters(
                    track = t,
                    state = quickFilters,
                    rating = trackRatings[t.id] ?: 0,
                    hasLyrics = t.id in lyricsTrackIds,
                    hasBeenPlayed = t.id in playedTrackIds
                )
            }
        }
    }

    val trackById = remember(allTracks) { allTracks.associateBy { it.id } }
    val bookmarkMatches = remember(allBookmarks, trackById, query) {
        if (query.trim().length < 2) emptyList()
        else matchBookmarkNotes(
            bookmarks = allBookmarks.map { Triple(it.id, it.trackId, it.positionMs to it.label) },
            trackById = trackById,
            query = query
        )
    }
    val lyricMatches = remember(allLyrics, trackById, query) {
        if (query.trim().length < 2) emptyList()
        else matchLyricSnippets(
            lyricsEntries = allLyrics.map { it.trackId to it.text },
            trackById = trackById,
            query = query
        )
    }
    val trackNoteMatches = remember(trackNotes, trackById, query) {
        if (query.trim().length < 2) emptyList()
        else matchTrackNotes(trackNotes, trackById, query)
    }
    val pinnedShortcuts = remember(pinnedAlbums, pinnedArtists, pinnedFolders, pinnedPlaylists, playlists, allTracks) {
        buildList {
            pinnedPlaylists.forEach { pid ->
                val p = playlists.firstOrNull { it.id.toString() == pid }
                if (p != null) add(PinnedSearchShortcut("playlist", p.id.toString(), p.name))
            }
            pinnedAlbums.forEach { key ->
                val display = allTracks.firstOrNull { it.album.trim().lowercase() == key }?.album ?: key
                add(PinnedSearchShortcut("album", display, display))
            }
            pinnedArtists.forEach { key ->
                val display = allTracks.firstOrNull { it.artist.trim().lowercase() == key }?.artist ?: key
                add(PinnedSearchShortcut("artist", display, display))
            }
            pinnedFolders.forEach { path ->
                val display = path.substringAfterLast('/').ifBlank { path }
                add(PinnedSearchShortcut("folder", path, display))
            }
        }
    }

    val playbackStatus by remember(vm) {
        vm.player.state.map { it.mediaId to it.isPlaying }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null to false)
    val (currentMediaId, isPlaying) = playbackStatus

    BackHandler {
        if (selectMode) vm.clearSelect() else vm.back()
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 920.dp)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (selectMode) vm.clearSelect() else vm.back() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onSurface)
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { vm.searchQuery.value = it },
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                        .testTag("search_input"),
                    placeholder = { Text("Search songs, artists, albums", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.primary) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { vm.searchQuery.value = "" },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("search_clear_button")
                            ) {
                                Icon(Icons.Rounded.Clear, "Clear search", tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            vm.commitRecentSearch()
                            focusManager.clearFocus()
                        }
                    ),
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                )
            }

            val chipColors = FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                labelColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
            )

            // Scope filter chips + Sort trigger with live match counts
            Row(
                modifier = Modifier
                    .widthIn(max = 920.dp)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = false,
                    onClick = { vm.openSortFilterSheet() },
                    leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = "Sort", modifier = Modifier.size(16.dp)) },
                    label = { Text("${sortField.label} ${if (sortAsc) "↑" else "↓"}") },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = false,
                        borderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                if (quickFilters.hasAnyActive) {
                    AssistChip(
                        onClick = {
                            haptics.tick()
                            quickFilters = SearchQuickFilterState()
                        },
                        leadingIcon = { Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Reset (${quickFilters.activeCount})") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("search_filter_reset")
                    )
                }
                FilterChip(
                    selected = quickFilters.hiResOnly,
                    onClick = {
                        haptics.tick()
                        quickFilters = quickFilters.copy(hiResOnly = !quickFilters.hiResOnly)
                    },
                    leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Hi-Res") },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = quickFilters.hiResOnly,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("search_filter_hires")
                )
                FilterChip(
                    selected = quickFilters.favoritesOnly,
                    onClick = {
                        haptics.tick()
                        quickFilters = quickFilters.copy(favoritesOnly = !quickFilters.favoritesOnly)
                    },
                    leadingIcon = { Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Favourites") },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = quickFilters.favoritesOnly,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("search_filter_favorites")
                )
                FilterChip(
                    selected = quickFilters.topRatedOnly,
                    onClick = {
                        haptics.tick()
                        quickFilters = quickFilters.copy(topRatedOnly = !quickFilters.topRatedOnly)
                    },
                    leadingIcon = { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Top Rated") },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = quickFilters.topRatedOnly,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("search_filter_top_rated")
                )
                FilterChip(
                    selected = quickFilters.withLyricsOnly,
                    onClick = {
                        haptics.tick()
                        quickFilters = quickFilters.copy(withLyricsOnly = !quickFilters.withLyricsOnly)
                    },
                    leadingIcon = { Icon(Icons.Rounded.Lyrics, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Lyrics") },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = quickFilters.withLyricsOnly,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("search_filter_lyrics")
                )
                FilterChip(
                    selected = quickFilters.unplayedOnly,
                    onClick = {
                        haptics.tick()
                        quickFilters = quickFilters.copy(unplayedOnly = !quickFilters.unplayedOnly)
                    },
                    label = { Text("Unplayed") },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = quickFilters.unplayedOnly,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("search_filter_unplayed")
                )
                FilterChip(
                    selected = quickFilters.shortOnly,
                    onClick = {
                        haptics.tick()
                        quickFilters = quickFilters.copy(shortOnly = !quickFilters.shortOnly, longOnly = false)
                    },
                    leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("<2m") },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = quickFilters.shortOnly,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("search_filter_short")
                )
                FilterChip(
                    selected = quickFilters.longOnly,
                    onClick = {
                        haptics.tick()
                        quickFilters = quickFilters.copy(longOnly = !quickFilters.longOnly, shortOnly = false)
                    },
                    leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("7m+") },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = quickFilters.longOnly,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("search_filter_long")
                )
                SearchScope.entries.forEach { s ->
                    val isSelected = scope == s
                    val count = scopeCounts[s]
                    val label = if (count != null && (query.isNotBlank() || s == SearchScope.FAVORITES)) {
                        "${s.label} ($count)"
                    } else {
                        s.label
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { vm.setSearchScope(s) },
                        label = { Text(label) },
                        colors = chipColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("search_scope_${s.name.lowercase()}")
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(top = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )

            val showArtists = (scope == SearchScope.ALL || scope == SearchScope.ARTISTS) && artistMatches.isNotEmpty()
            val showAlbums = (scope == SearchScope.ALL || scope == SearchScope.ALBUMS) && albumMatches.isNotEmpty()
            val showFolders = (scope == SearchScope.ALL || scope == SearchScope.FOLDERS) && folderMatches.isNotEmpty()
            val showBookmarks = scope == SearchScope.ALL && bookmarkMatches.isNotEmpty()
            val showLyrics = scope == SearchScope.ALL && lyricMatches.isNotEmpty()
            val showTrackNotes = scope == SearchScope.ALL && trackNoteMatches.isNotEmpty()
            val hasActiveQuickFilter = quickFilters.hasAnyActive
            val hasAnyResults = filteredResults.isNotEmpty() || showArtists || showAlbums || showFolders || showBookmarks || showLyrics || showTrackNotes

            if (query.isBlank() && scope != SearchScope.FAVORITES && !hasActiveQuickFilter) {
                SearchRecentOrPromptView(
                    recentSearches = recentSearches,
                    pinnedShortcuts = pinnedShortcuts,
                    onOpenPinned = { shortcut ->
                        vm.go(Screen.Detail(shortcut.type, shortcut.arg))
                    },
                    onSelectRecent = { term ->
                        vm.searchQuery.value = term
                        focusManager.clearFocus()
                    },
                    onRemoveRecent = vm::removeRecentSearch,
                    onClearHistory = vm::clearRecentSearches
                )
            } else if (!hasAnyResults) {
                SearchEmptyResultsView(query = query)
            } else {
                LazyColumn(
                    state = vm.lazyListStateFor("search"),
                    modifier = Modifier
                        .widthIn(max = 920.dp)
                        .fillMaxSize()
                        .imePadding(),
                    contentPadding = PaddingValues(
                        top = 8.dp,
                        bottom = if (selectMode) bottomPad + 80.dp else bottomPad
                    )
                ) {
                    if (showAlbums) {
                        searchAlbumMatchesSection(albumMatches) { albumName ->
                            vm.commitRecentSearch()
                            vm.go(Screen.Detail("album", albumName))
                        }
                    }

                    if (showArtists) {
                        searchArtistMatchesSection(artistMatches) { artistName ->
                            vm.commitRecentSearch()
                            vm.go(Screen.Detail("artist", artistName))
                        }
                    }

                    if (showFolders) {
                        searchFolderMatchesSection(folderMatches) { folderPath ->
                            vm.commitRecentSearch()
                            vm.go(Screen.Detail("folder", folderPath))
                        }
                    }

                    if (showBookmarks) {
                        searchBookmarkMatchesSection(bookmarkMatches) { match ->
                            vm.commitRecentSearch()
                            vm.playTrackByIdAt(match.track.id, match.positionMs)
                        }
                    }

                    if (showTrackNotes) {
                        searchTrackNoteMatchesSection(trackNoteMatches) { match ->
                            vm.commitRecentSearch()
                            vm.trackNoteDialogTrack.value = match.track
                        }
                    }

                    if (showLyrics) {
                        searchLyricMatchesSection(lyricMatches) { match ->
                            vm.commitRecentSearch()
                            vm.playTrackByIdAt(match.track.id, match.positionMs ?: 0L)
                        }
                    }

                    if (filteredResults.isNotEmpty()) {
                        item(key = "tracks_header") {
                            SearchSongsHeaderRow(
                                resultCount = filteredResults.size,
                                selectMode = selectMode,
                                onPlayAll = {
                                    vm.commitRecentSearch()
                                    vm.playQueue(filteredResults, 0)
                                },
                                onShuffleAll = {
                                    vm.commitRecentSearch()
                                    vm.playQueue(filteredResults, Random.nextInt(filteredResults.size), shuffle = true)
                                },
                                onToggleSelectMode = { vm.toggleSelectMode() }
                            )
                        }
                        itemsIndexed(filteredResults, key = { _, t -> t.id }, contentType = { _, _ -> "track" }) { index, track ->
                            TrackRow(
                                t = track,
                                current = track.id == currentMediaId,
                                playing = isPlaying,
                                selected = track.id in selected,
                                selectMode = selectMode,
                                rightSwipeConfig = resolveTrackSwipeConfig(swipeRightAction, track, vm),
                                leftSwipeConfig = resolveTrackSwipeConfig(swipeLeftAction, track, vm),
                                highlightQuery = query,
                                rating = trackRatings[track.id] ?: 0,
                                hasNote = !trackNotes[track.id].isNullOrBlank(),
                                onClick = {
                                    if (selectMode) {
                                        vm.toggleSelect(track.id)
                                    } else {
                                        vm.commitRecentSearch()
                                        vm.playQueue(filteredResults, index)
                                    }
                                },
                                onLongClick = { vm.toggleSelect(track.id) },
                                onMore = { vm.openTrackMenu(track) }
                            )
                        }
                    }
                }
            }
        }

        if (selectMode) {
            val allVisibleSelected = filteredResults.isNotEmpty() && filteredResults.all { it.id in selected }
            BulkSelectionBar(
                selectedCount = selected.size,
                onSelectAll = {
                    if (allVisibleSelected) vm.clearSelect()
                    else vm.selectAll(filteredResults.map { it.id })
                },
                onAddToPlaylist = { vm.openBatchAddToPlaylist() },
                onBatchEditTags = { vm.openBatchTagEditor() },
                onPlayNow = { vm.playSelectedNow() },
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
