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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.remember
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
                    )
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
                        modifier = Modifier.testTag("search_scope_${s.name.lowercase()}")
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
            val hasAnyResults = results.isNotEmpty() || showArtists || showAlbums || showFolders

            if (query.isBlank() && scope != SearchScope.FAVORITES) {
                SearchRecentOrPromptView(
                    recentSearches = recentSearches,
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

                    if (results.isNotEmpty()) {
                        item(key = "tracks_header") {
                            SearchSongsHeaderRow(
                                resultCount = results.size,
                                selectMode = selectMode,
                                onPlayAll = {
                                    vm.commitRecentSearch()
                                    vm.playQueue(results, 0)
                                },
                                onShuffleAll = {
                                    vm.commitRecentSearch()
                                    vm.playQueue(results, Random.nextInt(results.size), shuffle = true)
                                },
                                onToggleSelectMode = { vm.toggleSelectMode() }
                            )
                        }
                        itemsIndexed(results, key = { _, t -> t.id }, contentType = { _, _ -> "track" }) { index, track ->
                            TrackRow(
                                t = track,
                                current = track.id == currentMediaId,
                                playing = isPlaying,
                                selected = track.id in selected,
                                selectMode = selectMode,
                                rightSwipeConfig = resolveTrackSwipeConfig(swipeRightAction, track, vm),
                                leftSwipeConfig = resolveTrackSwipeConfig(swipeLeftAction, track, vm),
                                onClick = {
                                    if (selectMode) {
                                        vm.toggleSelect(track.id)
                                    } else {
                                        vm.commitRecentSearch()
                                        vm.playQueue(results, index)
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
            BulkSelectionBar(
                selectedCount = selected.size,
                onSelectAll = { vm.selectAll(results.map { it.id }) },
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
