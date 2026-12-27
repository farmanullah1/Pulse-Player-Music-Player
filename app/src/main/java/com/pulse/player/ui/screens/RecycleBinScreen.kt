package com.pulse.player.ui.screens

import android.app.Activity
import android.os.Build
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.scan.StorageDeleteHelper
import com.pulse.player.data.scan.StorageDeletePlan
import com.pulse.player.data.scan.StorageDeleteTarget
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.PulseTopBar
import com.pulse.player.ui.util.RecycleBinSortMode
import com.pulse.player.ui.viewmodel.MainViewModel
import com.pulse.player.ui.viewmodel.RecycledTrackItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun RecycleBinScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val items by vm.recycledTracks.collectAsStateWithLifecycle()
    val totalBytes by vm.recycleBinBytes.collectAsStateWithLifecycle()
    val playbackStatus by remember(vm) {
        vm.player.state.map { it.mediaId to it.isPlaying }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null to false)
    val (currentMediaId, isPlaying) = playbackStatus
    val bottomPad = LocalBottomOverlayPadding.current

    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var sortMode by remember { mutableStateOf(RecycleBinSortMode.NEWEST) }
    var confirmTargets by remember { mutableStateOf<List<RecycledTrackItem>?>(null) }
    var pendingConsentTargets by remember { mutableStateOf<List<RecycledTrackItem>>(emptyList()) }

    val sortedItems = remember(items, sortMode) {
        when (sortMode) {
            RecycleBinSortMode.NEWEST -> items.sortedByDescending { it.trashedAtMs }
            RecycleBinSortMode.OLDEST -> items.sortedBy { it.trashedAtMs }
            RecycleBinSortMode.LARGEST -> items.sortedByDescending { it.sizeBytes }
            RecycleBinSortMode.TITLE -> items.sortedBy { it.track.title.lowercase() }
        }
    }

    val activeSelectedIds = remember(items, selectedIds) {
        val valid = items.mapTo(HashSet()) { it.track.id }
        selectedIds.intersect(valid)
    }
    val selectedItems = remember(items, activeSelectedIds) {
        items.filter { it.track.id in activeSelectedIds }
    }
    val selectedBytes = remember(selectedItems) {
        selectedItems.sumOf { it.sizeBytes.coerceAtLeast(0L) }
    }

    fun clearSelection() {
        selectMode = false
        selectedIds = emptySet()
    }

    val deleteRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val pending = pendingConsentTargets
        pendingConsentTargets = emptyList()
        if (result.resultCode == Activity.RESULT_OK && pending.isNotEmpty()) {
            scope.launch(Dispatchers.IO) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val freed = formatBytesMb(pending.sumOf { it.sizeBytes.coerceAtLeast(0L) })
                    withContext(Dispatchers.Main) {
                        vm.finalizeRecycleBinDeletes(pending.map { it.track.id }, freed) {
                            selectedIds = selectedIds - pending.map { it.track.id }.toSet()
                            if (selectedIds.isEmpty()) selectMode = false
                        }
                    }
                } else {
                    val retryPlan = StorageDeleteHelper.deleteOrPrepare(
                        ctx,
                        pending.map {
                            StorageDeleteTarget(
                                trackId = it.track.id,
                                uri = it.track.uri,
                                dataPath = it.track.dataPath,
                                sourceType = it.sourceType
                            )
                        }
                    )
                    val deletedIds = when (retryPlan) {
                        is StorageDeletePlan.Ready -> retryPlan.deletedIds
                        is StorageDeletePlan.NeedsSystemConsent -> retryPlan.alreadyDeletedIds
                    }
                    val deletedBytes = pending.filter { it.track.id in deletedIds }.sumOf { it.sizeBytes.coerceAtLeast(0L) }
                    withContext(Dispatchers.Main) {
                        if (deletedIds.isNotEmpty()) {
                            vm.finalizeRecycleBinDeletes(deletedIds, formatBytesMb(deletedBytes)) {
                                selectedIds = selectedIds - deletedIds.toSet()
                                if (selectedIds.isEmpty()) selectMode = false
                            }
                        } else {
                            vm.snackbarMessage.value = "Could not delete selected file(s) from storage"
                        }
                    }
                }
            }
        } else {
            vm.snackbarMessage.value = "Permanent deletion cancelled"
        }
    }

    fun executePermanentDelete(targets: List<RecycledTrackItem>) {
        if (targets.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            val deleteTargets = targets.map {
                StorageDeleteTarget(
                    trackId = it.track.id,
                    uri = it.track.uri,
                    dataPath = it.track.dataPath,
                    sourceType = it.sourceType
                )
            }
            val plan = runCatching { StorageDeleteHelper.deleteOrPrepare(ctx, deleteTargets) }.getOrNull()
            withContext(Dispatchers.Main) {
                when (plan) {
                    null -> vm.snackbarMessage.value = "Unable to request storage deletion"
                    is StorageDeletePlan.Ready -> {
                        if (plan.deletedIds.isNotEmpty()) {
                            val freedBytes = targets.filter { it.track.id in plan.deletedIds }
                                .sumOf { it.sizeBytes.coerceAtLeast(0L) }
                            vm.finalizeRecycleBinDeletes(plan.deletedIds, formatBytesMb(freedBytes)) {
                                selectedIds = selectedIds - plan.deletedIds.toSet()
                                if (selectedIds.isEmpty()) selectMode = false
                            }
                        }
                        if (plan.failedIds.isNotEmpty()) {
                            vm.snackbarMessage.value = "${plan.failedIds.size} file(s) could not be deleted from storage"
                        }
                    }
                    is StorageDeletePlan.NeedsSystemConsent -> {
                        if (plan.alreadyDeletedIds.isNotEmpty()) {
                            val preBytes = targets.filter { it.track.id in plan.alreadyDeletedIds }
                                .sumOf { it.sizeBytes.coerceAtLeast(0L) }
                            vm.finalizeRecycleBinDeletes(plan.alreadyDeletedIds, formatBytesMb(preBytes))
                        }
                        pendingConsentTargets = targets.filter { it.track.id in plan.pendingIds }
                        runCatching {
                            deleteRequestLauncher.launch(IntentSenderRequest.Builder(plan.intentSender).build())
                        }.onFailure { err ->
                            pendingConsentTargets = emptyList()
                            vm.snackbarMessage.value = err.message ?: "Unable to request OS file deletion"
                        }
                    }
                }
            }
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
            if (selectMode) clearSelection() else vm.back()
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    Box(
        Modifier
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
                title = "Recycle Bin",
                subtitle = if (items.isEmpty()) "Empty" else "${items.size} songs · ${formatBytesMb(totalBytes)} reclaimable",
                onBack = { if (selectMode) clearSelection() else vm.back() },
                actions = {
                    if (items.isNotEmpty()) {
                        if (selectMode) {
                            IconButton(
                                onClick = {
                                    selectedIds = if (activeSelectedIds.size == items.size) {
                                        emptySet()
                                    } else {
                                        items.mapTo(HashSet()) { it.track.id }
                                    }
                                },
                                modifier = Modifier.size(48.dp).testTag("recycle_bin_select_all_button")
                            ) {
                                Icon(Icons.Rounded.SelectAll, "Select all trashed songs", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        IconButton(
                            onClick = {
                                if (selectMode) clearSelection() else selectMode = true
                            },
                            modifier = Modifier.size(48.dp).testTag("recycle_bin_select_mode_button")
                        ) {
                            Icon(
                                if (selectMode) Icons.Rounded.Close else Icons.Rounded.Checklist,
                                if (selectMode) "Exit selection" else "Select songs",
                                tint = if (selectMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            )

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Text(
                                "Recycle Bin is empty",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Swipe left on songs in Not in Favourites to move them here for review or permanent storage cleanup.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPad + 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "recycle_summary") {
                        RecycleBinSummaryCard(
                            count = items.size,
                            totalBytes = totalBytes,
                            selectMode = selectMode,
                            selectedCount = selectedItems.size,
                            selectedBytes = selectedBytes,
                            onRestoreAllOrSelected = {
                                if (selectMode && selectedItems.isNotEmpty()) {
                                    vm.restoreFromRecycleBin(selectedItems.map { it.track.id })
                                    clearSelection()
                                } else {
                                    vm.restoreAllFromRecycleBin()
                                }
                            },
                            onDeleteAllOrSelected = {
                                confirmTargets = if (selectMode && selectedItems.isNotEmpty()) selectedItems else items
                            }
                        )
                    }

                    item(key = "recycle_sort_chips") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RecycleBinSortMode.entries.forEach { mode ->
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
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("recycle_sort_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }

                    items(sortedItems, key = { it.track.id }, contentType = { "recycled_track" }) { item ->
                        val isSelected = item.track.id in activeSelectedIds
                        val isCurrent = item.track.id == currentMediaId
                        RecycledTrackCard(
                            item = item,
                            current = isCurrent,
                            playing = isPlaying,
                            selectMode = selectMode,
                            selected = isSelected,
                            onClick = {
                                if (selectMode) {
                                    selectedIds = if (isSelected) selectedIds - item.track.id else selectedIds + item.track.id
                                } else {
                                    vm.player.playTrack(item.track)
                                }
                            },
                            onLongClick = {
                                selectMode = true
                                selectedIds = if (isSelected) selectedIds - item.track.id else selectedIds + item.track.id
                            },
                            onRestore = { vm.restoreFromRecycleBin(listOf(item.track.id)) },
                            onDeleteForever = { confirmTargets = listOf(item) }
                        )
                    }
                }
            }
        }
    }

    confirmTargets?.let { targets ->
        val bytesLabel = formatBytesMb(targets.sumOf { it.sizeBytes.coerceAtLeast(0L) })
        val isSingle = targets.size == 1
        AlertDialog(
            onDismissRequest = { confirmTargets = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            icon = {
                Icon(Icons.Rounded.DeleteForever, null, tint = MaterialTheme.colorScheme.error)
            },
            title = {
                Text(
                    if (isSingle) "Delete \"${targets.first().track.title}\" forever?"
                    else "Permanently delete ${targets.size} songs?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "This removes the audio file(s) from device storage and frees $bytesLabel. This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toDelete = targets
                        confirmTargets = null
                        executePermanentDelete(toDelete)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("recycle_confirm_delete_button")
                ) {
                    Text("Delete Forever")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmTargets = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
