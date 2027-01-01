package com.pulse.player.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.db.PlaylistEntity
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.UnifiedFilterBar
import com.pulse.player.ui.theme.Pulse
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.sortWithPinnedPaths
import com.pulse.player.ui.viewmodel.EntitySortMode
import com.pulse.player.ui.viewmodel.MainViewModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaylistsScreen(vm: MainViewModel) {
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val pinnedPlaylists by vm.pinnedPlaylists.collectAsStateWithLifecycle()
    val customSmartPlaylists by vm.customSmartPlaylists.collectAsStateWithLifecycle()
    val genres by vm.genres.collectAsStateWithLifecycle()
    val decades by vm.decades.collectAsStateWithLifecycle()
    val entitySort by vm.entitySortMode.collectAsStateWithLifecycle()
    val favCount by vm.favoriteCount.collectAsStateWithLifecycle()
    val notFavTracks by vm.notFavoriteTracks.collectAsStateWithLifecycle()
    val tracks by vm.tracks.collectAsStateWithLifecycle()
    val neverPlayed by vm.neverPlayed.collectAsStateWithLifecycle()
    val forgottenFavs by vm.forgottenFavorites.collectAsStateWithLifecycle()
    val longTracks by vm.longTracks.collectAsStateWithLifecycle()
    val bottomPad = LocalBottomOverlayPadding.current
    val screenLayout = com.pulse.player.ui.theme.LocalScreenLayoutConfig.current

    val ctx = LocalContext.current
    var pendingDelete by remember { mutableStateOf<PlaylistEntity?>(null) }
    var pendingBatchDelete by remember { mutableStateOf(false) }
    var mergeSource by remember { mutableStateOf<PlaylistEntity?>(null) }
    var playlistFilterQuery by rememberSaveable { mutableStateOf("") }
    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    BackHandler(enabled = selectMode) {
        selectMode = false
        selectedIds = emptySet()
    }

    fun togglePlaylistSelect(id: Long) {
        val next = if (id in selectedIds) selectedIds - id else selectedIds + id
        selectedIds = next
        selectMode = next.isNotEmpty() || selectMode
    }

    val importM3uLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val resolvedName = runCatching {
                ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Imported Playlist"
            vm.importM3uPlaylist(uri, resolvedName)
        }
    }

    val sortedPlaylists = remember(playlists, entitySort, pinnedPlaylists, playlistFilterQuery) {
        val q = playlistFilterQuery.trim().lowercase()
        val filtered = if (q.isEmpty()) playlists else playlists.filter { it.name.lowercase().contains(q) }
        val sorted = when (entitySort) {
            EntitySortMode.NAME_ASC -> filtered.sortedBy { it.name.lowercase() }
            EntitySortMode.NAME_DESC -> filtered.sortedByDescending { it.name.lowercase() }
            EntitySortMode.COUNT_DESC -> filtered.sortedByDescending { it.createdAtMs }
        }
        sortWithPinnedPaths(sorted, pinnedPlaylists) { it.id.toString() }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = vm.lazyListStateFor("playlists"),
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = bottomPad + 88.dp),
            verticalArrangement = Arrangement.spacedBy(com.pulse.player.ui.theme.LocalTypographyComfort.current.spacingScale.sectionGapDp.dp)
        ) {
            item(key = "playlists_header", contentType = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (playlistFilterQuery.isNotBlank()) {
                                "${sortedPlaylists.size} of ${playlists.size} Custom · ${customSmartPlaylists.size} Smart Rules"
                            } else {
                                "${sortedPlaylists.size} Custom · ${customSmartPlaylists.size} Smart Rules"
                            },
                            style = MaterialTheme.typography.titleMedium.merge(TabularMono),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        if (sortedPlaylists.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    if (selectMode) {
                                        selectMode = false
                                        selectedIds = emptySet()
                                    } else {
                                        selectMode = true
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("playlists_select_mode_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Checklist,
                                    contentDescription = if (selectMode) "Exit playlist selection" else "Select playlists",
                                    tint = if (selectMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = playlistFilterQuery,
                        onValueChange = { playlistFilterQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("playlists_filter_input"),
                        placeholder = { Text("Filter custom playlists") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (playlistFilterQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { playlistFilterQuery = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear playlist filter")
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
                    UnifiedFilterBar(vm = vm, isTrackTab = false)
                }
            }

            if (genres.isNotEmpty() || decades.isNotEmpty()) {
                item(key = "genres_and_decades", contentType = "chips_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Browse by Genre & Decade",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        if (genres.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(genres, key = { idx, g -> "${idx}_${g.genre}" }, contentType = { _, _ -> "genre_chip" }) { _, g ->
                                    AssistChip(
                                        onClick = { vm.go(Screen.Detail("genre", g.genre)) },
                                        label = { Text("${g.genre} · ${g.trackCount}", maxLines = 1) },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            labelColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        border = AssistChipDefaults.assistChipBorder(
                                            enabled = true,
                                            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                        ),
                                        modifier = Modifier.testTag("genre_chip_${g.genre}")
                                    )
                                }
                            }
                        }
                        if (decades.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(decades, key = { it.decade }, contentType = { "decade_chip" }) { d ->
                                    AssistChip(
                                        onClick = { vm.go(Screen.Detail("decade", d.decade.toString())) },
                                        label = { Text("${d.label} · ${d.trackCount}", maxLines = 1) },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                            labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        border = AssistChipDefaults.assistChipBorder(
                                            enabled = true,
                                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                        ),
                                        modifier = Modifier.testTag("decade_chip_${d.decade}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "system_playlists", contentType = "system_playlists") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "System Playlists",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SystemPlaylistCard(
                            title = "My favourite",
                            subtitle = "$favCount songs",
                            icon = Icons.Rounded.Favorite,
                            gradient = listOf(MaterialTheme.colorScheme.primaryContainer, Pulse.Cyan),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("system_playlist_favorites")
                        ) {
                            vm.go(Screen.Detail("system", "favorites"))
                        }
                        SystemPlaylistCard(
                            title = "Not in Favourites",
                            subtitle = "${notFavTracks.size} songs",
                            icon = Icons.Rounded.FavoriteBorder,
                            gradient = listOf(MaterialTheme.colorScheme.secondaryContainer, Pulse.Pink),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("system_playlist_not_favorites")
                        ) {
                            vm.go(Screen.Detail("system", "not_favorites"))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SystemPlaylistCard(
                            title = "Recently added",
                            subtitle = "${tracks.size.coerceAtMost(50)} songs",
                            icon = Icons.Rounded.LibraryAdd,
                            gradient = listOf(MaterialTheme.colorScheme.tertiaryContainer, Pulse.Mint),
                            modifier = Modifier.weight(1f)
                        ) {
                            vm.go(Screen.Detail("system", "recent_added"))
                        }
                        SystemPlaylistCard(
                            title = "Recently played",
                            subtitle = "History",
                            icon = Icons.Rounded.History,
                            gradient = listOf(MaterialTheme.colorScheme.secondaryContainer, Pulse.Violet),
                            modifier = Modifier.weight(1f)
                        ) {
                            vm.go(Screen.Detail("system", "recently_played"))
                        }
                    }
                    SystemPlaylistCard(
                        title = "My top tracks",
                        subtitle = "Most played songs in your library",
                        icon = Icons.Rounded.LocalFireDepartment,
                        gradient = listOf(MaterialTheme.colorScheme.primaryContainer, Pulse.Coral),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        vm.go(Screen.Detail("system", "top_tracks"))
                    }
                }
            }

            item(key = "smart_playlists", contentType = "smart_playlists") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Smart Playlists & Auto-DJ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        OutlinedButton(
                            onClick = { vm.openSmartPlaylistBuilder() },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("create_smart_playlist_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Smart Rule", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SystemPlaylistCard(
                            title = "Fresh Finds",
                            subtitle = "Quick Mix",
                            icon = Icons.Rounded.LibraryAdd,
                            gradient = listOf(MaterialTheme.colorScheme.tertiaryContainer, Pulse.Mint),
                            modifier = Modifier.weight(1f)
                        ) {
                            vm.go(Screen.Detail("system", "fresh_finds"))
                        }
                        SystemPlaylistCard(
                            title = "Auto-DJ Mix",
                            subtitle = "Smart Discovery",
                            icon = Icons.Rounded.LocalFireDepartment,
                            gradient = listOf(MaterialTheme.colorScheme.secondaryContainer, Pulse.Violet),
                            modifier = Modifier.weight(1f)
                        ) {
                            vm.go(Screen.Detail("system", "quick_mix"))
                        }
                    }

                    if (neverPlayed.isNotEmpty()) {
                        SystemPlaylistCard(
                            title = "Never played",
                            subtitle = "${neverPlayed.size} songs",
                            icon = Icons.Rounded.HourglassEmpty,
                            gradient = listOf(MaterialTheme.colorScheme.primaryContainer, Pulse.Cyan),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            vm.go(Screen.Detail("system", "never_played"))
                        }
                    }
                    if (forgottenFavs.isNotEmpty()) {
                        SystemPlaylistCard(
                            title = "Forgotten favourites (30 days)",
                            subtitle = "${forgottenFavs.size} songs",
                            icon = Icons.Rounded.FavoriteBorder,
                            gradient = listOf(MaterialTheme.colorScheme.secondaryContainer, Pulse.Pink),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            vm.go(Screen.Detail("system", "forgotten_favorites"))
                        }
                    }
                    if (longTracks.isNotEmpty()) {
                        SystemPlaylistCard(
                            title = "Long tracks (7 min+)",
                            subtitle = "${longTracks.size} songs",
                            icon = Icons.Rounded.Timer,
                            gradient = listOf(MaterialTheme.colorScheme.primaryContainer, Pulse.Purple),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            vm.go(Screen.Detail("system", "long_tracks"))
                        }
                    }

                    customSmartPlaylists.forEach { sp ->
                        SmartRulePlaylistCard(
                            playlist = sp,
                            onOpen = { vm.go(Screen.Detail("smart_custom", sp.id.toString())) },
                            onShuffle = { vm.shuffleSmartPlaylist(sp) },
                            onDuplicate = { vm.duplicateSmartPlaylist(sp) },
                            onEdit = { vm.openSmartPlaylistBuilder(sp) }
                        )
                    }

                    OutlinedButton(
                        onClick = { vm.openCommuteMix() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_commute_mix_button"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Commute,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Build Commute Mix", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            item(key = "my_playlists_header", contentType = "section_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "My Playlists (${sortedPlaylists.size})",
                        style = MaterialTheme.typography.titleMedium.merge(TabularMono),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    OutlinedButton(
                        onClick = {
                            importM3uLauncher.launch(
                                arrayOf(
                                    "audio/x-mpegurl",
                                    "application/vnd.apple.mpegurl",
                                    "audio/mpegurl",
                                    "text/plain",
                                    "*/*"
                                )
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("import_m3u_button"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Import .m3u8", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (sortedPlaylists.isEmpty()) {
                item(key = "empty_custom_playlists", contentType = "empty") {
                    Surface(
                        onClick = {
                            if (playlistFilterQuery.isNotBlank()) playlistFilterQuery = ""
                            else vm.createPlaylistOpen.value = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("empty_create_playlist_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                if (playlistFilterQuery.isNotBlank()) "No playlists match \"$playlistFilterQuery\""
                                else "No custom playlists yet",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                if (playlistFilterQuery.isNotBlank()) "Tap here to clear the filter."
                                else "Tap here or press + to organize your favourite mixes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                val showMeta = screenLayout.playlistsShowMeta
                if (screenLayout.playlistsLayoutStyle == com.pulse.player.data.settings.PlaylistsLayoutStyle.GRID) {
                    val rows = sortedPlaylists.chunked(2)
                    items(rows.size, key = { idx -> "pl_grid_row_$idx" }, contentType = { "custom_playlist_grid" }) { rowIdx ->
                        val rowItems = rows[rowIdx]
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { playlist ->
                                val isSelected = playlist.id in selectedIds
                                val plTracks by remember(playlist.id) { vm.playlistTracks(playlist.id) }
                                    .collectAsStateWithLifecycle(initialValue = emptyList())
                                val totalDurationMs = remember(plTracks) { plTracks.sumOf { it.durationMs.coerceAtLeast(0L) } }
                                val subtitle = if (selectMode && isSelected) {
                                    "Selected"
                                } else if (showMeta) {
                                    buildString {
                                        append("${plTracks.size} ${if (plTracks.size == 1) "song" else "songs"}")
                                        if (totalDurationMs > 0L) {
                                            append(" · ")
                                            append(com.pulse.player.ui.util.formatTotalDurationCompact(totalDurationMs))
                                        }
                                    }
                                } else ""
                                SystemPlaylistCard(
                                    title = playlist.name,
                                    subtitle = subtitle,
                                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                    gradient = if (isSelected) {
                                        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                                    } else {
                                        listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer)
                                    },
                                    modifier = Modifier.weight(1f).testTag("playlist_grid_${playlist.id}"),
                                    onLongClick = { togglePlaylistSelect(playlist.id) }
                                ) {
                                    if (selectMode) togglePlaylistSelect(playlist.id)
                                    else vm.go(Screen.Detail("playlist", playlist.id.toString()))
                                }
                            }
                            if (rowItems.size == 1) {
                                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(sortedPlaylists, key = { it.id }, contentType = { "custom_playlist" }) { playlist ->
                        val isPinned = playlist.id.toString() in pinnedPlaylists
                        val isSelected = playlist.id in selectedIds
                        val plTracks by remember(playlist.id) { vm.playlistTracks(playlist.id) }
                            .collectAsStateWithLifecycle(initialValue = emptyList())
                        val coverUris = remember(plTracks) { plTracks.map { it.uri } }
                        val totalDurationMs = remember(plTracks) { plTracks.sumOf { it.durationMs.coerceAtLeast(0L) } }
                        CustomPlaylistRowCard(
                            playlist = playlist,
                            coverUris = coverUris,
                            trackCount = if (showMeta) plTracks.size else 0,
                            totalDurationMs = if (showMeta) totalDurationMs else 0L,
                            isPinned = isPinned,
                            canMerge = playlists.size > 1,
                            selectMode = selectMode,
                            isSelected = isSelected,
                            onOpen = {
                                if (selectMode) togglePlaylistSelect(playlist.id)
                                else vm.go(Screen.Detail("playlist", playlist.id.toString()))
                            },
                            onLongClick = { togglePlaylistSelect(playlist.id) },
                            onTogglePin = { vm.togglePinnedPlaylist(playlist) },
                            onShareCard = {
                                vm.openMixShareCard(
                                    MixShareCardPayload(
                                        title = playlist.name,
                                        subtitle = "Custom Playlist",
                                        tracks = plTracks
                                    )
                                )
                            },
                            onClone = { vm.clonePlaylist(playlist) },
                            onMerge = { mergeSource = playlist },
                            onDelete = { pendingDelete = playlist }
                        )
                    }
                }
            }
        }

        if (selectMode) {
            val allVisibleIds = sortedPlaylists.map { it.id }.toSet()
            val allSelected = allVisibleIds.isNotEmpty() && selectedIds.containsAll(allVisibleIds)
            val allSelectedPinned = selectedIds.isNotEmpty() && selectedIds.all { it.toString() in pinnedPlaylists }
            PlaylistBulkSelectionBar(
                selectedCount = selectedIds.size,
                allPinned = allSelectedPinned,
                onSelectAllToggle = {
                    selectedIds = if (allSelected) emptySet() else allVisibleIds
                },
                onPlayNow = {
                    vm.playPlaylists(selectedIds, queueOnly = false)
                    selectMode = false
                    selectedIds = emptySet()
                },
                onQueueNext = {
                    vm.playPlaylists(selectedIds, queueOnly = true)
                    selectMode = false
                    selectedIds = emptySet()
                },
                onTogglePin = {
                    vm.setPlaylistsPinned(selectedIds, pinned = !allSelectedPinned)
                    selectMode = false
                    selectedIds = emptySet()
                },
                onDelete = {
                    if (selectedIds.isNotEmpty()) pendingBatchDelete = true
                },
                onClose = {
                    selectMode = false
                    selectedIds = emptySet()
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 600.dp)
                    .padding(bottom = bottomPad, start = 16.dp, end = 16.dp)
            )
        } else {
            FloatingActionButton(
                onClick = { vm.createPlaylistOpen.value = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = bottomPad, end = 16.dp)
                    .testTag("new_playlist_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, "New playlist")
            }
        }
    }

    pendingDelete?.let { target ->
        DeletePlaylistDialog(
            target = target,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                vm.deletePlaylist(target.id)
                vm.snackbarMessage.value = "Deleted playlist '${target.name}'"
                pendingDelete = null
            }
        )
    }

    if (pendingBatchDelete) {
        DeleteMultiplePlaylistsDialog(
            count = selectedIds.size,
            onDismiss = { pendingBatchDelete = false },
            onConfirm = {
                val idsToDelete = selectedIds.toList()
                pendingBatchDelete = false
                selectMode = false
                selectedIds = emptySet()
                vm.deletePlaylists(idsToDelete)
            }
        )
    }

    mergeSource?.let { source ->
        val targets = playlists.filter { it.id != source.id }
        if (targets.isNotEmpty()) {
            MergePlaylistDialog(
                source = source,
                targets = targets,
                onDismiss = { mergeSource = null },
                onSelectTarget = { target ->
                    vm.mergePlaylistInto(source.id, target.id, source.name, target.name)
                    mergeSource = null
                }
            )
        } else {
            mergeSource = null
        }
    }
}
