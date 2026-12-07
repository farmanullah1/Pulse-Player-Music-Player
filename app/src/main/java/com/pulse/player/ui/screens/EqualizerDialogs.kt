package com.pulse.player.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulse.player.data.settings.DeviceDspRule
import com.pulse.player.data.settings.ReplayGainMode
import com.pulse.player.data.settings.SoundProfile
import com.pulse.player.playback.AudioOutputDevice
import com.pulse.player.ui.theme.TabularMono
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AutoDspRuleDialog(
    currentDevice: AudioOutputDevice,
    existingRule: DeviceDspRule?,
    legacyProfileId: String?,
    soundProfiles: List<SoundProfile>,
    onSave: (DeviceDspRule) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surface,
        labelColor = MaterialTheme.colorScheme.onSurface,
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    )
    var selectedProfileId by remember(currentDevice.key, existingRule, legacyProfileId) {
        mutableStateOf(existingRule?.profileId ?: legacyProfileId)
    }
    var crossfadeOverride by remember(currentDevice.key, existingRule) {
        mutableStateOf(existingRule?.crossfadeSecOverride)
    }
    var rgOverride by remember(currentDevice.key, existingRule) {
        mutableStateOf(existingRule?.replayGainModeOverride)
    }
    var monoOverride by remember(currentDevice.key, existingRule) {
        mutableStateOf(existingRule?.monoModeOverride)
    }
    var balanceOverride by remember(currentDevice.key, existingRule) {
        mutableStateOf(existingRule?.channelBalanceOverride)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Auto-DSP Rule: ${currentDevice.name}",
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Automatically apply EQ profile and DSP overrides whenever this ${currentDevice.typeLabel.lowercase()} output connects.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Sound Profile", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Surface(
                    onClick = { selectedProfileId = null },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedProfileId == null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Keep current profile",
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                        fontWeight = if (selectedProfileId == null) FontWeight.Bold else FontWeight.Normal,
                        color = if (selectedProfileId == null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                }
                soundProfiles.forEach { profile ->
                    val isLinked = selectedProfileId == profile.id
                    Surface(
                        onClick = { selectedProfileId = profile.id },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isLinked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = profile.name,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                            fontWeight = if (isLinked) FontWeight.Bold else FontWeight.Normal,
                            color = if (isLinked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text("Crossfade Override", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf<Pair<Int?, String>>(
                        null to "Global",
                        0 to "Off",
                        2 to "2s",
                        4 to "4s",
                        6 to "6s",
                        8 to "8s"
                    ).forEach { (sec, label) ->
                        FilterChip(
                            selected = crossfadeOverride == sec,
                            onClick = { crossfadeOverride = sec },
                            label = { Text(label) },
                            colors = chipColors
                        )
                    }
                }

                Text("ReplayGain Override", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = rgOverride == null,
                        onClick = { rgOverride = null },
                        label = { Text("Global") },
                        colors = chipColors
                    )
                    ReplayGainMode.entries.forEach { mode ->
                        FilterChip(
                            selected = rgOverride == mode,
                            onClick = { rgOverride = mode },
                            label = { Text(mode.label) },
                            colors = chipColors
                        )
                    }
                }

                Text("Channel Mode Override", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf<Pair<Boolean?, String>>(
                        null to "Global",
                        false to "Stereo",
                        true to "Mono"
                    ).forEach { (mono, label) ->
                        FilterChip(
                            selected = monoOverride == mono,
                            onClick = { monoOverride = mono },
                            label = { Text(label) },
                            colors = chipColors
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("L / R Balance Override", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = balanceOverride?.let(::formatBalanceShort) ?: "Global",
                        style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = balanceOverride == null,
                        onClick = { balanceOverride = null },
                        label = { Text("Global") },
                        colors = chipColors
                    )
                    FilterChip(
                        selected = balanceOverride != null,
                        onClick = { if (balanceOverride == null) balanceOverride = 0f },
                        label = { Text("Custom") },
                        colors = chipColors
                    )
                }
                if (balanceOverride != null) {
                    Slider(
                        value = balanceOverride ?: 0f,
                        onValueChange = { raw ->
                            balanceOverride = if (abs(raw) < 0.05f) 0f else raw
                        },
                        valueRange = -1f..1f,
                        modifier = Modifier.testTag("eq_rule_balance_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        DeviceDspRule(
                            deviceKey = currentDevice.key,
                            profileId = selectedProfileId,
                            crossfadeSecOverride = crossfadeOverride,
                            replayGainModeOverride = rgOverride,
                            monoModeOverride = monoOverride,
                            channelBalanceOverride = balanceOverride
                        )
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("eq_save_device_rule_button")
            ) {
                Text("Save Rule")
            }
        },
        dismissButton = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (existingRule != null) {
                    TextButton(
                        onClick = onClear,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Clear", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        }
    )
}

@Composable
internal fun SaveSoundProfileDialog(
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var profileName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Save Sound Profile") },
        text = {
            OutlinedTextField(
                value = profileName,
                onValueChange = { profileName = it },
                label = { Text("Profile name (e.g. Gym Bass)") },
                singleLine = true
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(profileName) },
                enabled = profileName.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}
