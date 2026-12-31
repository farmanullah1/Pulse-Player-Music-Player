package com.pulse.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.ui.components.BulkSelectionBar
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.TrackRow
import com.pulse.player.ui.components.UnifiedFilterBar
import com.pulse.player.ui.components.pressScale
import com.pulse.player.ui.components.resolveTrackSwipeConfig
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.computeFolderDurationMap
import com.pulse.player.ui.util.formatTotalDurationCompact
import com.pulse.player.ui.util.recursiveFolderDurationMs
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.util.sortWithPinnedPaths
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Immutable
data class FolderItem(val path: String, val name: String, val count: Int)

@Composable
fun FoldersScreen(vm: MainViewModel) {
    val folders by vm.folders.collectAsStateWithLifecycle()
    val allTracks by vm.tracks.collectAsStateWithLifecycle()
    val pinnedFolders by vm.pinnedFolders.collectAsStateWithLifecycle()
    val excludedFolders by vm.excludedFolders.collectAsStateWithLifecycle()
    val treeMode by vm.folderViewTreeMode.collectAsStateWithLifecycle()
    val treeState by vm.folderTreeState.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val selectMode by vm.selectMode.collectAsStateWithLifecycle()
    val swipeRightAction by vm.trackSwipeRightAction.collectAsStateWithLifecycle()
    val swipeLeftAction by vm.trackSwipeLeftAction.collectAsStateWithLifecycle()
    val playbackStatus by remember(vm) {
        vm.player.state.map { it.mediaId to it.isPlaying }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null to false)
    val (currentMediaId, isPlaying) = playbackStatus
    val bottomPad = LocalBottomOverlayPadding.current
    var pendingExclude by remember { mutableStateOf<FolderItem?>(null) }
    var folderQuery by remember { mutableStateOf("") }
    val haptics = rememberPulseHaptics()
    val folderDurationMap = remember(allTracks) { computeFolderDurationMap(allTracks) }
    val visibleFlatFolders = remember(folders, pinnedFolders, folderQuery) {
        val q = folderQuery.trim().lowercase()
        val filtered = if (q.isEmpty()) folders else folders.filter {
            it.name.lowercase().contains(q) || it.path.lowercase().contains(q)
        }
        sortWithPinnedPaths(filtered, pinnedFolders) { it.path }
    }
    val visibleTreeSubfolders = remember(treeState.subfolders, pinnedFolders, folderQuery) {
        val q = folderQuery.trim().lowercase()
        val filtered = if (q.isEmpty()) treeState.subfolders else treeState.subfolders.filter {
            it.name.lowercase().contains(q) || it.path.lowercase().contains(q)
        }
        sortWithPinnedPaths(filtered, pinnedFolders) { it.path }
    }

    val activeHomeTab by vm.activeHomeTab.collectAsStateWithLifecycle()
    val currentScreen by vm.screen.collectAsStateWithLifecycle()
    val isFoldersTabActive = currentScreen is Screen.Home && activeHomeTab.equals("Folders", ignoreCase = true)

    val canNavigateUp = isFoldersTabActive &&
        treeMode &&
        treeState.currentPath.isNotBlank() &&
        !treeState.currentPath.equals(treeState.rootPath, ignoreCase = true)

    BackHandler(enabled = isFoldersTabActive && (selectMode || canNavigateUp)) {
        if (selectMode) vm.clearSelect() else vm.navigateFolderTreeUp()
    }

    val safLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) vm.addSafFolder(uri)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = vm.lazyListStateFor("folders"),
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = if (selectMode) bottomPad + 80.dp else bottomPad),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
        item(contentType = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (treeMode) {
                            "${treeState.subfolders.size} Folders · ${treeState.directTracks.size} Songs"
                        } else {
                            "${folders.size} Folders"
                        },
                        style = MaterialTheme.typography.titleMedium.merge(TabularMono),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Button(
                        onClick = { safLauncher.launch(null) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .pressScale()
                            .testTag("folders_add_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Folder", fontWeight = FontWeight.Bold)
                    }
                }
                UnifiedFilterBar(
                    vm = vm,
                    isTrackTab = false,
                    trailingContent = {
                        FilterChip(
                            selected = treeMode,
                            onClick = { vm.setFolderViewTreeMode(!treeMode) },
                            leadingIcon = { Icon(Icons.Rounded.AccountTree, null, Modifier.size(16.dp)) },
                            label = { Text(if (treeMode) "Tree" else "Flat") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = treeMode,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.testTag("folders_tree_mode_chip")
                        )
                        val hasExcluded = excludedFolders.isNotEmpty()
                        FilterChip(
                            selected = hasExcluded,
                            onClick = { vm.go(Screen.ExcludedFolders) },
                            leadingIcon = { Icon(Icons.Rounded.FolderOff, null, Modifier.size(16.dp)) },
                            label = {
                                Text(if (!hasExcluded) "Excluded" else "Excluded (${excludedFolders.size})")
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = hasExcluded,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            )
                        )
                    }
                )
                if (folders.size >= 3 || folderQuery.isNotBlank()) {
                    OutlinedTextField(
                        value = folderQuery,
                        onValueChange = { folderQuery = it },
                        placeholder = { Text("Filter folders…", style = MaterialTheme.typography.bodySmall) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (folderQuery.isNotEmpty()) {
                                IconButton(onClick = { folderQuery = "" }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear folder filter", modifier = Modifier.size(18.dp))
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
                            .padding(horizontal = 16.dp)
                            .testTag("folders_filter_input")
                    )
                }
                if (treeMode && treeState.breadcrumbs.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("folder_breadcrumbs_row"),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        itemsIndexed(treeState.breadcrumbs, key = { idx, b -> "${idx}_${b.path}" }) { idx, crumb ->
                            val isLast = idx == treeState.breadcrumbs.lastIndex
                            FilterChip(
                                selected = isLast,
                                onClick = { vm.navigateFolderTree(crumb.path) },
                                label = {
                                    Text(
                                        text = crumb.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            )
                            if (!isLast) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (treeMode) {
            if (visibleTreeSubfolders.isEmpty() && treeState.directTracks.isEmpty()) {
                item(contentType = "empty_tree") {
                    EmptyFoldersCard(safLauncherClick = { safLauncher.launch(null) })
                }
            } else {
                items(visibleTreeSubfolders, key = { "tree_${it.path}" }, contentType = { "folder" }) { node ->
                    val showFolderCount = com.pulse.player.ui.theme.LocalScreenLayoutConfig.current.foldersShowTrackCount
                    val folderItem = FolderItem(path = node.path, name = node.name, count = node.totalCount)
                    val durMs = remember(node.path, folderDurationMap) { recursiveFolderDurationMs(node.path, folderDurationMap) }
                    val durLabel = if (durMs > 0L) " · ${formatTotalDurationCompact(durMs)}" else ""
                    val isPinned = node.path in pinnedFolders
                    val nodeSubtitle = if (showFolderCount) {
                        if (node.directCount > 0 && node.directCount != node.totalCount) {
                            "${node.totalCount} songs (${node.directCount} direct)$durLabel · ${node.path}"
                        } else {
                            "${node.totalCount} songs$durLabel · ${node.path}"
                        }
                    } else node.path
                    FolderNodeRow(
                        folder = folderItem,
                        isPinned = isPinned,
                        subtitle = nodeSubtitle,
                        onClick = { vm.navigateFolderTree(node.path) },
                        onTogglePin = {
                            haptics.tick()
                            vm.togglePinnedFolder(node.path)
                        },
                        onPlay = { vm.playFolder(node.path, shuffle = false, recursive = true) },
                        onShuffle = { vm.playFolder(node.path, shuffle = true, recursive = true) },
                        onQueueNext = { vm.queueFolderNext(node.path, recursive = true) },
                        onExclude = { pendingExclude = folderItem }
                    )
                }
                itemsIndexed(
                    treeState.directTracks,
                    key = { _, track -> "tree_track_${track.id}" },
                    contentType = { _, _ -> "track" }
                ) { index, track ->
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
                                vm.playQueue(treeState.directTracks, index)
                            }
                        },
                        onLongClick = { vm.toggleSelect(track.id) },
                        onMore = { vm.openTrackMenu(track) }
                    )
                }
            }
        } else {
            if (visibleFlatFolders.isEmpty()) {
                item(contentType = "empty") {
                    EmptyFoldersCard(safLauncherClick = { safLauncher.launch(null) })
                }
            } else {
                items(visibleFlatFolders, key = { it.path }, contentType = { "folder" }) { folder ->
                    val showFolderCount = com.pulse.player.ui.theme.LocalScreenLayoutConfig.current.foldersShowTrackCount
                    val durMs = folderDurationMap[folder.path.trimEnd('/')] ?: 0L
                    val durLabel = if (durMs > 0L) " · ${formatTotalDurationCompact(durMs)}" else ""
                    val isPinned = folder.path in pinnedFolders
                    FolderNodeRow(
                        folder = folder,
                        isPinned = isPinned,
                        subtitle = if (showFolderCount) "${folder.count} songs$durLabel · ${folder.path}" else folder.path,
                        onClick = { vm.go(Screen.Detail("folder", folder.path)) },
                        onTogglePin = {
                            haptics.tick()
                            vm.togglePinnedFolder(folder.path)
                        },
                        onPlay = { vm.playFolder(folder.path, shuffle = false) },
                        onShuffle = { vm.playFolder(folder.path, shuffle = true) },
                        onQueueNext = { vm.queueFolderNext(folder.path) },
                        onExclude = { pendingExclude = folder }
                    )
                }
            }
        }
    }

        if (selectMode && treeMode) {
            BulkSelectionBar(
                selectedCount = selected.size,
                onSelectAll = { vm.selectAll(treeState.directTracks.map { it.id }) },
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

    pendingExclude?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingExclude = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Exclude \"${target.name}\"?") },
            text = { Text("Tracks in ${target.path} will be hidden during future scans. You can restore them anytime from Excluded Folders.") },
            confirmButton = {
                Button(
                    onClick = {
                        vm.excludeFolder(target.path)
                        pendingExclude = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) { Text("Exclude") }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingExclude = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EmptyFoldersCard(safLauncherClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            Icons.Rounded.FolderOpen,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.size(48.dp)
        )
        Text(
            "No music folders yet",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            "Add a folder to include audio stored anywhere on your device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.size(4.dp))
        OutlinedButton(
            onClick = safLauncherClick,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("folders_empty_add_button"),
            shape = CircleShape
        ) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Choose Music Folder", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun FolderNodeRow(
    folder: FolderItem,
    isPinned: Boolean,
    subtitle: String,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onQueueNext: () -> Unit,
    onExclude: () -> Unit
) {
    var menuOpen by remember(folder.path) { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .pressScale()
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isPinned) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f)
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .border(
                1.dp,
                if (isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.secondaryContainer
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Folder, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isPinned) {
                    Text(
                        text = "Pinned",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onPlay,
            modifier = Modifier
                .size(48.dp)
                .testTag("folder_play_${folder.name}")
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Play ${folder.name}",
                tint = MaterialTheme.colorScheme.primary
            )
        }
        IconButton(
            onClick = onTogglePin,
            modifier = Modifier
                .size(48.dp)
                .testTag("folder_pin_${folder.name}")
        ) {
            Icon(
                imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                contentDescription = if (isPinned) "Unpin ${folder.name}" else "Pin ${folder.name}",
                tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("folder_menu_${folder.name}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Folder options for ${folder.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false }
            ) {
                DropdownMenuItem(
                    text = { Text(if (isPinned) "Unpin Folder" else "Pin Folder to Top") },
                    leadingIcon = { Icon(if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin, null) },
                    onClick = {
                        menuOpen = false
                        onTogglePin()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Play Folder") },
                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
                    onClick = {
                        menuOpen = false
                        onPlay()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Shuffle Folder") },
                    leadingIcon = { Icon(Icons.Rounded.Shuffle, null) },
                    onClick = {
                        menuOpen = false
                        onShuffle()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Queue Next") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null) },
                    onClick = {
                        menuOpen = false
                        onQueueNext()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Exclude Folder") },
                    leadingIcon = { Icon(Icons.Rounded.FolderOff, null) },
                    onClick = {
                        menuOpen = false
                        onExclude()
                    }
                )
            }
        }
    }
}

