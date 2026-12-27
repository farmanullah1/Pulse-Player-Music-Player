package com.pulse.player.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulse.player.data.ErrorCategory
import com.pulse.player.data.ErrorDispatcher
import com.pulse.player.data.scan.StorageDeleteHelper
import com.pulse.player.data.scan.StorageDeletePlan
import com.pulse.player.data.scan.StorageDeleteTarget
import com.pulse.player.playback.Track
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.PulseTopBar
import com.pulse.player.ui.util.filterDuplicateGroupsByQuery
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DuplicatesScreen(vm: MainViewModel) {
    BackHandler { vm.back() }

    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var groups by remember { mutableStateOf<List<DupGroupWithMembers>>(emptyList()) }
    var sortMode by remember { mutableStateOf(DuplicateSortMode.RECLAIMABLE_DESC) }
    var filterQuery by rememberSaveable { mutableStateOf("") }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var expandedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedForDelete by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingDeleteIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var legacyConfirmOpen by remember { mutableStateOf(false) }

    val deleteRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val targetIds = pendingDeleteIds
        pendingDeleteIds = emptyList()
        if (result.resultCode == Activity.RESULT_OK && targetIds.isNotEmpty()) {
            vm.removeDeletedDuplicates(targetIds) {
                selectedForDelete = selectedForDelete - targetIds.toSet()
                refreshNonce++
            }
        } else {
            vm.snackbarMessage.value = "Deletion cancelled"
        }
    }

    fun groupKey(g: DupGroupWithMembers): String =
        "${g.title}|${g.artist}|${g.members.firstOrNull()?.id.orEmpty()}"

    LaunchedEffect(refreshNonce) {
        loading = true
        withContext(Dispatchers.IO) {
            val db = vm.db
            val rawGroups = db.tracks().dupGroups()
            val list = rawGroups.map { g ->
                val members = db.tracks().dupMembers(g.normTitle, g.normArtist)
                DupGroupWithMembers(
                    title = members.firstOrNull()?.title.orEmpty().ifBlank { g.normTitle },
                    artist = members.firstOrNull()?.artist.orEmpty().ifBlank { g.normArtist },
                    count = g.c,
                    members = members
                )
            }.filter { it.members.size > 1 }
            val defaultExpanded = sortDuplicateGroups(list, sortMode).take(2).map(::groupKey).toSet()
            withContext(Dispatchers.Main) {
                groups = list
                expandedKeys = defaultExpanded
                loading = false
            }
        }
    }

    val sortedGroups = remember(groups, sortMode) { sortDuplicateGroups(groups, sortMode) }
    val filteredGroups = remember(sortedGroups, filterQuery) {
        filterDuplicateGroupsByQuery(sortedGroups, filterQuery) { g ->
            "${g.title} ${g.artist} ${g.members.joinToString(" ") { it.folderPath }}"
        }
    }
    val (totalCopies, totalReclaimableBytes) = remember(groups) { computeDuplicateStats(groups) }
    val allExpanded = filteredGroups.isNotEmpty() && expandedKeys.size >= filteredGroups.size
    val bottomInset = LocalBottomOverlayPadding.current
    val allMembersById = remember(groups) { groups.flatMap { it.members }.associateBy { it.id } }
    val selectedBytes = remember(selectedForDelete, allMembersById) {
        selectedForDelete.sumOf { id -> (allMembersById[id]?.sizeBytes ?: 0L).coerceAtLeast(0L) }
    }

    fun executeStorageDelete(deleteTargets: List<StorageDeleteTarget>) {
        if (deleteTargets.isEmpty()) return
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { StorageDeleteHelper.deleteOrPrepare(ctx, deleteTargets) }
            }
            result.onSuccess { plan ->
                when (plan) {
                    is StorageDeletePlan.Ready -> {
                        if (plan.deletedIds.isNotEmpty()) {
                            vm.removeDeletedDuplicates(plan.deletedIds) {
                                selectedForDelete = selectedForDelete - plan.deletedIds.toSet()
                                refreshNonce++
                            }
                        } else if (plan.failedIds.isEmpty()) {
                            vm.snackbarMessage.value = "Could not delete selected files"
                        }
                        if (plan.failedIds.isNotEmpty()) {
                            vm.snackbarMessage.value = "${plan.failedIds.size} file(s) could not be deleted"
                        }
                    }
                    is StorageDeletePlan.NeedsSystemConsent -> {
                        if (plan.alreadyDeletedIds.isNotEmpty()) {
                            vm.removeDeletedDuplicates(plan.alreadyDeletedIds) {
                                selectedForDelete = selectedForDelete - plan.alreadyDeletedIds.toSet()
                                refreshNonce++
                            }
                        }
                        pendingDeleteIds = plan.pendingIds
                        deleteRequestLauncher.launch(IntentSenderRequest.Builder(plan.intentSender).build())
                    }
                }
            }.onFailure { err ->
                pendingDeleteIds = emptyList()
                vm.snackbarMessage.value = err.message ?: "Unable to request OS file deletion"
            }
        }
    }

    fun triggerDeleteSelected() {
        val targets = selectedForDelete.mapNotNull { allMembersById[it] }
        if (targets.isEmpty()) {
            vm.snackbarMessage.value = "No duplicate files selected"
            return
        }
        val deleteTargets = targets.map {
            StorageDeleteTarget(
                trackId = it.id,
                uri = it.uri,
                dataPath = it.dataPath.orEmpty(),
                sourceType = it.sourceType
            )
        }
        val needsPromptOnly = deleteTargets.none {
            it.uri.startsWith("content://") && !it.sourceType.equals("SAF", ignoreCase = true) && !it.sourceType.equals("COPIED", ignoreCase = true)
        }
        if (needsPromptOnly || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.R) {
            pendingDeleteIds = targets.map { it.id }
            legacyConfirmOpen = true
        } else {
            executeStorageDelete(deleteTargets)
        }
    }

    Column(Modifier.fillMaxSize()) {
        PulseTopBar(
            title = "Duplicate Finder",
            subtitle = if (!loading && groups.isNotEmpty()) {
                "${groups.size} groups · ${formatBytesMb(totalReclaimableBytes)} reclaimable"
            } else {
                null
            },
            onBack = { vm.back() }
        )

        if (loading) {
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (sortedGroups.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(52.dp))
                    Text("No duplicate songs found", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    Text("Your library is clean. Every title and artist combination is unique.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInset + 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "summary_header") {
                    DuplicatesSummaryCard(
                        groupCount = groups.size,
                        totalCopies = totalCopies,
                        totalReclaimableBytes = totalReclaimableBytes,
                        selectedCount = selectedForDelete.size,
                        selectedBytes = selectedBytes,
                        onAutoSelectLowerQuality = {
                            val lowerQualityIds = groups.flatMap { g ->
                                val best = selectBestMemberId(g.members)
                                g.members.filter { it.id != best }.map { it.id }
                            }.toSet()
                            selectedForDelete = lowerQualityIds
                            expandedKeys = sortedGroups.map(::groupKey).toSet()
                        },
                        onTriggerDeleteSelected = ::triggerDeleteSelected,
                        onClearSelection = { selectedForDelete = emptySet() }
                    )
                }

                item(key = "filter_input") {
                    OutlinedTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("duplicates_filter_input"),
                        placeholder = { Text("Filter duplicates by title, artist, or folder") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        trailingIcon = {
                            if (filterQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { filterQuery = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear duplicate filter")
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

                item(key = "sort_chips") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DuplicateSortMode.entries.forEach { mode ->
                            val isSelected = sortMode == mode
                            FilterChip(
                                selected = isSelected,
                                onClick = { sortMode = mode },
                                label = { Text(mode.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                )
                            )
                        }
                        AssistChip(
                            onClick = {
                                expandedKeys = if (allExpanded) emptySet() else filteredGroups.map(::groupKey).toSet()
                            },
                            label = { Text(if (allExpanded) "Collapse All" else "Expand All") },
                            leadingIcon = {
                                Icon(
                                    if (allExpanded) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                leadingIconContentColor = MaterialTheme.colorScheme.primary
                            ),
                            border = AssistChipDefaults.assistChipBorder(
                                enabled = true,
                                borderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("dup_expand_all_chip")
                        )
                    }
                }

                if (filteredGroups.isEmpty()) {
                    item(key = "empty_filter") {
                        Text(
                            text = "No duplicate groups match \"$filterQuery\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                }

                items(filteredGroups, key = { groupKey(it) }, contentType = { "duplicate_group" }) { group ->
                    val gKey = groupKey(group)
                    val isExpanded = gKey in expandedKeys
                    val bestId = remember(group.members) { selectBestMemberId(group.members) }
                    val bestTrack = remember(group.members, bestId) { group.members.firstOrNull { it.id == bestId } }
                    val extraBytes = remember(group.members) { groupReclaimableBytes(group.members) }

                    DuplicateGroupCard(
                        group = group,
                        isExpanded = isExpanded,
                        bestId = bestId,
                        bestTrack = bestTrack,
                        extraBytes = extraBytes,
                        selectedForDelete = selectedForDelete,
                        onToggleExpand = {
                            expandedKeys = if (isExpanded) expandedKeys - gKey else expandedKeys + gKey
                        },
                        onToggleSelectTrack = { id, checked ->
                            selectedForDelete = if (checked) selectedForDelete + id else selectedForDelete - id
                        },
                        onPlayTrack = { track ->
                            vm.player.playTrack(
                                Track(
                                    id = track.id,
                                    uri = track.uri,
                                    title = track.title,
                                    artist = track.artist,
                                    album = track.album,
                                    durationMs = track.durationMs,
                                    folder = track.folderPath,
                                    isFavorite = false
                                )
                            )
                        },
                        onCopyPath = { track ->
                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            if (cm != null) {
                                val clip = ClipData.newPlainText("track_path", track.dataPath ?: track.folderPath)
                                cm.setPrimaryClip(clip)
                                vm.snackbarMessage.value = "Path copied to clipboard"
                            } else {
                                vm.snackbarMessage.value = "Clipboard unavailable"
                            }
                        },
                        onExcludeFolder = { track ->
                            vm.excludeFolder(track.folderPath)
                            groups = groups.mapNotNull { g ->
                                val remaining = g.members.filterNot {
                                    it.folderPath.equals(track.folderPath, ignoreCase = true)
                                }
                                if (remaining.size > 1) g.copy(count = remaining.size, members = remaining) else null
                            }
                        },
                        onShareTrack = { track ->
                            runCatching {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = track.mimeType ?: "audio/*"
                                    putExtra(Intent.EXTRA_STREAM, Uri.parse(track.uri))
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                ctx.startActivity(Intent.createChooser(share, "Share ${track.title}"))
                            }.onFailure { err ->
                                ErrorDispatcher.post(
                                    ErrorCategory.STORAGE,
                                    "Unable to share track",
                                    err.message ?: "No compatible app found to share track.",
                                    err.stackTraceToString()
                                )
                                vm.snackbarMessage.value = "Unable to share track"
                            }
                        }
                    )
                }
            }
        }
    }

    if (legacyConfirmOpen) {
        DuplicatesLegacyDeleteDialog(
            pendingCount = pendingDeleteIds.size,
            onDismiss = {
                legacyConfirmOpen = false
                pendingDeleteIds = emptyList()
            },
            onConfirm = {
                val deleteTargets = pendingDeleteIds.mapNotNull { id ->
                    allMembersById[id]?.let {
                        StorageDeleteTarget(
                            trackId = it.id,
                            uri = it.uri,
                            dataPath = it.dataPath.orEmpty(),
                            sourceType = it.sourceType
                        )
                    }
                }
                legacyConfirmOpen = false
                pendingDeleteIds = emptyList()
                executeStorageDelete(deleteTargets)
            }
        )
    }
}
