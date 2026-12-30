package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.ListeningMode
import com.pulse.player.data.settings.ListeningModeController
import com.pulse.player.playback.AmbientSoundEngine
import com.pulse.player.playback.FocusTimerEngine
import com.pulse.player.playback.RoutineRampEngine
import com.pulse.player.playback.RoutineRampMath
import com.pulse.player.ui.components.SectionHeader
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.MainViewModel

@Composable
internal fun ListeningModesAndShortcutsSection(vm: MainViewModel) {
    val modeState by ListeningModeController.state.collectAsStateWithLifecycle()
    val ambientState by AmbientSoundEngine.state.collectAsStateWithLifecycle()
    val focusState by FocusTimerEngine.state.collectAsStateWithLifecycle()
    val routineState by RoutineRampEngine.active.collectAsStateWithLifecycle()
    val haptics = rememberPulseHaptics()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(
                text = "Atmosphere & modes",
                badge = modeState.activeMode?.label
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ListeningMode.entries.forEach { mode ->
                val active = modeState.activeMode == mode
                val icon = when (mode) {
                    ListeningMode.SLEEP -> Icons.Rounded.Bedtime
                    ListeningMode.FOCUS -> Icons.Rounded.Headphones
                    ListeningMode.GYM -> Icons.Rounded.FitnessCenter
                    ListeningMode.NIGHT_DRIVE -> Icons.Rounded.DirectionsCar
                }
                FilterChip(
                    selected = active,
                    onClick = {
                        haptics.confirm()
                        vm.toggleListeningMode(mode)
                    },
                    label = { Text(mode.label, fontWeight = FontWeight.SemiBold) },
                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        iconColor = MaterialTheme.colorScheme.primary,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("listening_mode_${mode.id}")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AssistChip(
                onClick = {
                    haptics.tick()
                    vm.openAmbientMixer()
                },
                label = {
                    Text(
                        if (ambientState.hasAudibleLayers) "Soundscapes (${ambientState.activeLayerCount})" else "Soundscapes",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Spa, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = if (ambientState.hasAudibleLayers) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = if (ambientState.hasAudibleLayers) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurface,
                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("for_you_soundscapes_chip")
            )
            AssistChip(
                onClick = {
                    haptics.tick()
                    vm.openBedsideVisualizer()
                },
                label = { Text("Bedside Clock", fontWeight = FontWeight.SemiBold) },
                leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("for_you_bedside_chip")
            )
            AssistChip(
                onClick = {
                    haptics.tick()
                    vm.openQuickThemeSheet()
                },
                label = { Text("Quick Theme", fontWeight = FontWeight.SemiBold) },
                leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("for_you_quick_theme_chip")
            )
            AssistChip(
                onClick = {
                    haptics.tick()
                    vm.openFocusTimer()
                },
                label = {
                    Text(
                        if (focusState.isRunning) "Focus ${focusState.formattedTime}" else "Focus Timer",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = if (focusState.isRunning) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = if (focusState.isRunning) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurface,
                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("for_you_focus_timer_chip")
            )
            AssistChip(
                onClick = {
                    haptics.tick()
                    vm.openGuessSong()
                },
                label = { Text("Guess Song", fontWeight = FontWeight.SemiBold) },
                leadingIcon = { Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("for_you_guess_song_chip")
            )
            AssistChip(
                onClick = {
                    haptics.tick()
                    vm.openCommandPalette()
                },
                label = { Text("Commands", fontWeight = FontWeight.SemiBold) },
                leadingIcon = { Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("for_you_command_palette_chip")
            )
            AssistChip(
                onClick = {
                    haptics.tick()
                    vm.openRoutines()
                },
                label = {
                    Text(
                        if (routineState.isActive) {
                            "${routineState.routine?.mode?.label ?: "Routine"} ${RoutineRampMath.formatCountdown(routineState.remainingSec)}"
                        } else {
                            "Routines"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = if (routineState.isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = if (routineState.isActive) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurface,
                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("for_you_routines_chip")
            )
            AssistChip(
                onClick = {
                    haptics.tick()
                    vm.openJournal()
                },
                label = { Text("Journal", fontWeight = FontWeight.SemiBold) },
                leadingIcon = { Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("for_you_journal_chip")
            )
            AssistChip(
                onClick = {
                    haptics.tick()
                    vm.openCommuteMix()
                },
                label = { Text("Commute Mix", fontWeight = FontWeight.SemiBold) },
                leadingIcon = { Icon(Icons.Rounded.Commute, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("for_you_commute_mix_chip")
            )
        }
    }
}
