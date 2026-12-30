package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.playback.ListeningRoutine
import com.pulse.player.playback.RoutineMode
import com.pulse.player.playback.RoutineRampEngine
import com.pulse.player.playback.RoutineRampMath
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.MainViewModel
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineBuilderSheet(
    vm: MainViewModel,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val haptics = rememberPulseHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val routines by RoutineRampEngine.routines.collectAsStateWithLifecycle()
    val active by RoutineRampEngine.active.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        RoutineRampEngine.ensureLoaded(ctx)
    }

    var builderOpen by remember { mutableStateOf(false) }
    var draftName by remember { mutableStateOf("") }
    var draftMode by remember { mutableStateOf(RoutineMode.WIND_DOWN) }
    var draftDurationMin by remember { mutableIntStateOf(15) }
    var draftDelayMin by remember { mutableIntStateOf(10) }
    var draftRain by remember { mutableStateOf(true) }
    var draftOcean by remember { mutableStateOf(false) }
    var draftBrown by remember { mutableStateOf(false) }
    var draftTargetPlaylistId by remember { mutableStateOf<Long?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.testTag("routine_builder_sheet")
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
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Wind-Down & Sunrise Routines",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Gentle fade-outs and sunrise wake timers (offline)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("routine_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close routines sheet")
                }
            }

            if (active.isActive) {
                val activeRoutine = active.routine!!
                val gradient = if (activeRoutine.mode == RoutineMode.SUNRISE) {
                    Brush.linearGradient(listOf(Color(0xFF4A2511), Color(0xFFD97706)))
                } else {
                    Brush.linearGradient(listOf(Color(0xFF141830), Color(0xFF312E81)))
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(gradient)
                        .testTag("active_routine_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (activeRoutine.mode == RoutineMode.SUNRISE) Icons.Rounded.WbSunny else Icons.Rounded.Bedtime,
                                contentDescription = null,
                                tint = Color.White
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = activeRoutine.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = when {
                                        active.inDelayPhase -> "Starting sunrise in ${RoutineRampMath.formatCountdown(active.remainingSec)}"
                                        activeRoutine.mode == RoutineMode.SUNRISE -> "Fading in · ${RoutineRampMath.formatCountdown(active.remainingSec)} left"
                                        else -> "Winding down · ${RoutineRampMath.formatCountdown(active.remainingSec)} left"
                                    },
                                    style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    haptics.confirm()
                                    RoutineRampEngine.cancel {
                                        vm.player.setVolumeScale(1f)
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("routine_cancel_active_button")
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Stop")
                            }
                        }
                        LinearProgressIndicator(
                            progress = {
                                if (active.totalSec > 0) 1f - (active.remainingSec.toFloat() / active.totalSec.toFloat()) else 0f
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.28f),
                            gapSize = 0.dp,
                            drawStopIndicator = {}
                        )
                    }
                }
            }

            routines.forEach { routine ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (routine.mode == RoutineMode.SUNRISE) Icons.Rounded.WbSunny else Icons.Rounded.Bedtime,
                            contentDescription = null,
                            tint = if (routine.mode == RoutineMode.SUNRISE) Color(0xFFFFB74D) else MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(routine.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            val desc = buildString {
                                append(routine.mode.label)
                                append(" · ")
                                append("${routine.durationMinutes}m ramp")
                                if (routine.mode == RoutineMode.SUNRISE && routine.delayMinutes > 0) {
                                    append(" after ${routine.delayMinutes}m")
                                }
                                val sounds = buildList {
                                    if (routine.ambientRain) add("Rain")
                                    if (routine.ambientOcean) add("Ocean")
                                    if (routine.ambientBrown) add("Brown")
                                }
                                if (sounds.isNotEmpty()) append(" · ${sounds.joinToString("+")}")
                                val plName = routine.targetPlaylistId?.let { id ->
                                    playlists.firstOrNull { it.id == id }?.name
                                }
                                if (!plName.isNullOrBlank()) append(" · $plName")
                            }
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.confirm()
                                RoutineRampEngine.start(
                                    routine = routine,
                                    onApplyVolume = { vol -> vm.player.setVolumeScale(vol) },
                                    onPhaseStart = { mode ->
                                        val plId = routine.targetPlaylistId
                                        if (plId != null) {
                                            vm.playPlaylistById(
                                                playlistId = plId,
                                                fallbackTogglePlay = mode == RoutineMode.SUNRISE
                                            )
                                        } else if (mode == RoutineMode.SUNRISE && !vm.player.state.value.isPlaying) {
                                            vm.player.togglePlay()
                                        }
                                    },
                                    onComplete = { mode ->
                                        if (mode == RoutineMode.WIND_DOWN && vm.player.state.value.isPlaying) {
                                            vm.player.togglePlay()
                                        }
                                        vm.snackbarMessage.value = "${routine.name} completed"
                                    }
                                )
                                vm.snackbarMessage.value = "Started ${routine.name}"
                            },
                            modifier = Modifier.testTag("routine_start_${routine.id}")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Start ${routine.name}", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = { RoutineRampEngine.deleteRoutine(ctx, routine.id) },
                            modifier = Modifier.testTag("routine_delete_${routine.id}")
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete ${routine.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (!builderOpen) {
                FilledTonalButton(
                    onClick = { builderOpen = true },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("routine_add_open_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create Custom Routine", fontWeight = FontWeight.Bold)
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("New Routine", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = draftName,
                            onValueChange = { draftName = it },
                            placeholder = { Text("e.g., Sunday Wakeup, Reading Fade") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("routine_name_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RoutineMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = draftMode == mode,
                                    onClick = { draftMode = mode },
                                    label = { Text(mode.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        Text(
                            text = if (draftMode == RoutineMode.SUNRISE) "Volume Fade-In Duration" else "Wind-Down Timer",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(5, 10, 15, 20, 30).forEach { m ->
                                FilterChip(
                                    selected = draftDurationMin == m,
                                    onClick = { draftDurationMin = m },
                                    label = { Text("${m}m") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        if (draftMode == RoutineMode.SUNRISE) {
                            Text("Start After Delay", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0, 5, 10, 30, 60).forEach { d ->
                                    FilterChip(
                                        selected = draftDelayMin == d,
                                        onClick = { draftDelayMin = d },
                                        label = { Text(if (d == 0) "Now" else "${d}m") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                        Text("Ambient Layer", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = draftRain, onClick = { draftRain = !draftRain }, label = { Text("Rain") }, modifier = Modifier.heightIn(min = 48.dp))
                            FilterChip(selected = draftOcean, onClick = { draftOcean = !draftOcean }, label = { Text("Ocean") }, modifier = Modifier.heightIn(min = 48.dp))
                            FilterChip(selected = draftBrown, onClick = { draftBrown = !draftBrown }, label = { Text("Brown") }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                        if (playlists.isNotEmpty()) {
                            Text("Target Playlist (optional)", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = draftTargetPlaylistId == null,
                                    onClick = { draftTargetPlaylistId = null },
                                    label = { Text("Current Queue") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                playlists.forEach { pl ->
                                    FilterChip(
                                        selected = draftTargetPlaylistId == pl.id,
                                        onClick = { draftTargetPlaylistId = pl.id },
                                        label = { Text(pl.name, maxLines = 1) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    haptics.confirm()
                                    val routine = ListeningRoutine(
                                        id = "custom_${UUID.randomUUID()}",
                                        name = draftName.trim().ifBlank { "${draftMode.label} ${draftDurationMin}m" },
                                        mode = draftMode,
                                        durationMinutes = draftDurationMin,
                                        delayMinutes = if (draftMode == RoutineMode.SUNRISE) draftDelayMin else 0,
                                        ambientRain = draftRain,
                                        ambientOcean = draftOcean,
                                        ambientBrown = draftBrown,
                                        targetPlaylistId = draftTargetPlaylistId
                                    )
                                    RoutineRampEngine.saveRoutine(ctx, routine)
                                    draftName = ""
                                    draftTargetPlaylistId = null
                                    builderOpen = false
                                    vm.snackbarMessage.value = "Saved routine '${routine.name}'"
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("routine_save_custom_button")
                            ) {
                                Text("Save Routine", fontWeight = FontWeight.Bold)
                            }
                            FilledTonalButton(
                                onClick = { builderOpen = false },
                                shape = CircleShape,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Cancel")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
