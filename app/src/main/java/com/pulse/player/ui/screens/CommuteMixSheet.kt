package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.library.BlendMode
import com.pulse.player.library.CommuteMixPlanner
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.formatTotalDurationCompact
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.flowOf

private sealed class MixSource(val key: String, val label: String) {
    data object Favorites : MixSource("favs", "Favorites")
    data object AllSongs : MixSource("all", "All Songs")
    data object Recent : MixSource("recent", "Recent")
    data class CustomPlaylist(val id: Long, val name: String) : MixSource("pl:$id", name)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommuteMixSheet(
    vm: MainViewModel,
    onDismiss: () -> Unit
) {
    val haptics = rememberPulseHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val allTracks by vm.tracks.collectAsStateWithLifecycle()
    val recentTracks by vm.recentTracks.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()

    val sources = remember(playlists) {
        buildList {
            add(MixSource.Favorites)
            add(MixSource.Recent)
            add(MixSource.AllSongs)
            playlists.forEach { add(MixSource.CustomPlaylist(it.id, it.name)) }
        }
    }

    var sourceAKey by remember { mutableStateOf(MixSource.Favorites.key) }
    var sourceBKey by remember { mutableStateOf(MixSource.Recent.key) }
    var blendMode by remember { mutableStateOf(BlendMode.INTERLEAVED) }
    var targetMin by remember { mutableIntStateOf(30) }
    var avoidDuplicates by remember { mutableStateOf(true) }
    var mixName by remember { mutableStateOf("Commute Mix") }
    var shuffleSeed by remember { mutableStateOf(1L) }

    val sourceA = sources.firstOrNull { it.key == sourceAKey } ?: MixSource.Favorites
    val sourceB = sources.firstOrNull { it.key == sourceBKey } ?: MixSource.AllSongs

    val playlistATracks by remember(sourceA) {
        if (sourceA is MixSource.CustomPlaylist) vm.playlistTracks(sourceA.id) else flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val playlistBTracks by remember(sourceB) {
        if (sourceB is MixSource.CustomPlaylist) vm.playlistTracks(sourceB.id) else flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val poolA = remember(sourceA, allTracks, recentTracks, playlistATracks) {
        when (sourceA) {
            MixSource.Favorites -> allTracks.filter { it.isFavorite }.ifEmpty { allTracks }
            MixSource.Recent -> recentTracks.ifEmpty { allTracks }
            MixSource.AllSongs -> allTracks
            is MixSource.CustomPlaylist -> playlistATracks
        }
    }
    val poolB = remember(sourceB, allTracks, recentTracks, playlistBTracks) {
        when (sourceB) {
            MixSource.Favorites -> allTracks.filter { it.isFavorite }.ifEmpty { allTracks }
            MixSource.Recent -> recentTracks.ifEmpty { allTracks }
            MixSource.AllSongs -> allTracks
            is MixSource.CustomPlaylist -> playlistBTracks
        }
    }

    val preview = remember(poolA, poolB, blendMode, targetMin, avoidDuplicates, shuffleSeed) {
        CommuteMixPlanner.build(
            poolA = poolA,
            poolB = poolB,
            blendMode = blendMode,
            targetMinutes = targetMin,
            avoidDuplicates = avoidDuplicates,
            seed = shuffleSeed
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.testTag("commute_mix_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Commute, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Commute Mix Builder", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Blend two sources to fit your exact trip length",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("commute_mix_close_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close commute mix builder")
                }
            }

            // Live Summary Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("commute_mix_preview_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "${preview.tracks.size} songs · ${formatTotalDurationCompact(preview.totalDurationMs)}",
                            style = MaterialTheme.typography.titleMedium.merge(TabularMono),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = buildString {
                                append("Target ${targetMin}m · ${blendMode.label}")
                                if (preview.skippedDuplicates > 0) append(" · ${preview.skippedDuplicates} dupes skipped")
                            },
                            style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.tick()
                            shuffleSeed += 1L
                        },
                        modifier = Modifier.testTag("commute_mix_reshuffle_button")
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Reshuffle mix", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            SourceChipRow(
                title = "Source A",
                sources = sources,
                selectedKey = sourceAKey,
                onSelect = { sourceAKey = it },
                tagPrefix = "commute_source_a_"
            )

            SourceChipRow(
                title = "Source B",
                sources = sources,
                selectedKey = sourceBKey,
                onSelect = { sourceBKey = it },
                tagPrefix = "commute_source_b_"
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Blend Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BlendMode.entries.forEach { mode ->
                        FilterChip(
                            selected = blendMode == mode,
                            onClick = {
                                haptics.tick()
                                blendMode = mode
                            },
                            label = { Text(mode.label, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("commute_blend_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Target Trip Duration", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CommuteMixPlanner.TARGET_MINUTES.forEach { mins ->
                        FilterChip(
                            selected = targetMin == mins,
                            onClick = {
                                haptics.tick()
                                targetMin = mins
                            },
                            label = { Text("${mins}m", style = MaterialTheme.typography.labelLarge.merge(TabularMono)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("commute_duration_$mins")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Skip duplicate tracks", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("Keeps overlapping favorites from playing twice", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = avoidDuplicates,
                    onCheckedChange = { avoidDuplicates = it },
                    modifier = Modifier.testTag("commute_avoid_dupes_switch")
                )
            }

            OutlinedTextField(
                value = mixName,
                onValueChange = { mixName = it },
                label = { Text("Playlist Name (for saving)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("commute_mix_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    enabled = preview.tracks.isNotEmpty(),
                    onClick = {
                        haptics.confirm()
                        onDismiss()
                        vm.snackbarMessage.value = "Playing ${mixName.ifBlank { "Commute Mix" }} (${preview.tracks.size} songs)"
                        vm.playQueue(preview.tracks, 0)
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("commute_mix_play_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Play Now", fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    enabled = preview.tracks.isNotEmpty(),
                    onClick = {
                        haptics.confirm()
                        val cleanName = mixName.trim().ifBlank { "${targetMin}m Commute Mix" }
                        vm.createPlaylistWithTracks(cleanName, preview.tracks.map { it.id })
                        onDismiss()
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("commute_mix_save_button")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Mix", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun SourceChipRow(
    title: String,
    sources: List<MixSource>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    tagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sources.forEach { src ->
                FilterChip(
                    selected = selectedKey == src.key,
                    onClick = { onSelect(src.key) },
                    label = {
                        Text(src.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("$tagPrefix${src.key}")
                )
            }
        }
    }
}
