package com.pulse.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.DeviceDspRule
import com.pulse.player.playback.AudioFx
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.PulseTopBar
import com.pulse.player.ui.viewmodel.MainViewModel

@Composable
fun EqualizerScreen(vm: MainViewModel) {
    BackHandler { vm.back() }

    val fxStatus by vm.fxStatus.collectAsStateWithLifecycle()
    val soundProfiles by vm.soundProfiles.collectAsStateWithLifecycle()
    val activeProfileId by vm.activeSoundProfileId.collectAsStateWithLifecycle()
    val currentDevice by vm.currentAudioDevice.collectAsStateWithLifecycle()
    val deviceProfileMap by vm.deviceProfileMap.collectAsStateWithLifecycle()
    val deviceDspRules by vm.deviceDspRules.collectAsStateWithLifecycle()
    val playerState by vm.player.state.collectAsStateWithLifecycle()
    val channelBalance by vm.eqChannelBalance.collectAsStateWithLifecycle()
    val monoMode by vm.eqMonoMode.collectAsStateWithLifecycle()
    val limiterEnabled by vm.eqLimiterEnabled.collectAsStateWithLifecycle()

    val bottomInset = LocalBottomOverlayPadding.current
    val hasAnyEffect = fxStatus.eqSupported || fxStatus.bassSupported || fxStatus.virtSupported || fxStatus.reverbSupported

    var enabled by remember(hasAnyEffect) { mutableStateOf(AudioFx.isMasterEnabled && hasAnyEffect) }
    var selectedPreset by remember { mutableStateOf("Normal") }
    var bassVal by remember { mutableFloatStateOf(AudioFx.currentBass().toFloat()) }
    var virtVal by remember { mutableFloatStateOf(AudioFx.currentVirtualizer().toFloat()) }
    var selectedReverb by remember { mutableIntStateOf(AudioFx.currentReverb()) }
    var saveProfileOpen by remember { mutableStateOf(false) }
    var linkDeviceDialogOpen by remember { mutableStateOf(false) }

    val bandCount = if (fxStatus.tenBandSupported) 10 else AudioFx.bandCount.coerceAtLeast(5)
    val bandLevels = remember(bandCount) {
        mutableStateListOf<Float>().apply {
            for (b in 0 until bandCount) {
                add(AudioFx.bandLevel(b).toFloat())
            }
        }
    }
    var abSlot by remember { mutableStateOf("A") }
    var snapshotA by remember(bandCount) { mutableStateOf(List(bandCount) { AudioFx.bandLevel(it).toFloat() }) }
    var snapshotB by remember(bandCount) { mutableStateOf(List(bandCount) { 0f }) }

    LaunchedEffect(activeProfileId, selectedPreset, fxStatus.sessionId, fxStatus.tenBandSupported) {
        val current = AudioFx.currentBandLevels()
        if (current.isNotEmpty()) {
            for (b in 0 until minOf(bandCount, current.size)) {
                bandLevels[b] = current[b].toFloat()
            }
        }
        bassVal = AudioFx.currentBass().toFloat()
        virtVal = AudioFx.currentVirtualizer().toFloat()
        selectedReverb = AudioFx.currentReverb()
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        labelColor = MaterialTheme.colorScheme.onSurface,
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PulseTopBar(
            title = "Equalizer",
            subtitle = when {
                !enabled -> "Bypassed"
                fxStatus.tenBandSupported -> "10-Band Precision DSP & Sound Profiles"
                else -> "Live DSP Curve & Sound Profiles"
            },
            onBack = vm::back,
            actions = {
                if (hasAnyEffect) {
                    Switch(
                        checked = enabled,
                        onCheckedChange = {
                            enabled = it
                            AudioFx.setEnabled(it)
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("eq_master_switch")
                    )
                    Spacer(Modifier.width(8.dp))
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomInset + 16.dp),
            verticalArrangement = Arrangement.spacedBy(com.pulse.player.ui.theme.LocalTypographyComfort.current.spacingScale.sectionGapDp.dp)
        ) {
            item(key = "active_output_device_card") {
                val activeRule = deviceDspRules[currentDevice.key]
                val linkedProfileId = activeRule?.profileId ?: deviceProfileMap[currentDevice.key]
                val linkedProfile = linkedProfileId?.let { id -> soundProfiles.firstOrNull { it.id == id } }
                ActiveOutputDeviceCard(
                    currentDevice = currentDevice,
                    activeRule = activeRule,
                    linkedProfile = linkedProfile,
                    appliedReplayGainDb = playerState.appliedReplayGainDb,
                    onConfigure = { linkDeviceDialogOpen = true }
                )
            }

            if (!hasAnyEffect) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Audio effects are unavailable on this device output or emulator HAL.", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Playback continues normally without hardware DSP, while software Mono Downmix remains available below. Check full status in System Diagnostics.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            Button(
                                onClick = { vm.openDiagnostics() },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("eq_open_diagnostics_button")
                            ) {
                                Text("Open Diagnostics", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                item(key = "output_stage_controls") {
                    OutputStageCard(
                        fxStatus = fxStatus,
                        limiterEnabled = limiterEnabled,
                        monoMode = monoMode,
                        channelBalance = channelBalance,
                        onLimiterChange = vm::setEqLimiterEnabled,
                        onMonoChange = vm::setEqMonoMode,
                        onBalanceChange = vm::setEqChannelBalance
                    )
                }
                return@LazyColumn
            }

            if (!enabled) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Equalizer bypassed (direct audio output)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            TextButton(
                                onClick = { enabled = true; AudioFx.setEnabled(true) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("eq_turn_on_button")
                            ) {
                                Text("Turn On", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                SoundProfilesSection(
                    soundProfiles = soundProfiles,
                    activeProfileId = activeProfileId,
                    onOpenSave = { saveProfileOpen = true },
                    onSelectProfile = { profile ->
                        enabled = true
                        vm.applySoundProfile(profile)
                        for (b in 0 until minOf(bandCount, profile.bandLevels.size)) {
                            bandLevels[b] = profile.bandLevels[b].toFloat()
                        }
                        bassVal = profile.bassStrength.toFloat()
                        virtVal = profile.virtualizerStrength.toFloat()
                        selectedReverb = profile.reverbIndex
                    },
                    onDeleteProfile = vm::deleteSoundProfile
                )
            }

            if (AudioFx.eqSupported) {
                item {
                    Column(modifier = Modifier.alpha(if (enabled) 1f else 0.55f)) {
                        Text("Hardware Presets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(8.dp))
                        val presetNames = remember { AudioFx.presets.keys.toList() }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(
                                items = presetNames,
                                key = { it },
                                contentType = { "eq_preset" }
                            ) { preset ->
                                val isSelected = selectedPreset == preset
                                FilterChip(
                                    selected = isSelected,
                                    enabled = enabled,
                                    onClick = {
                                        selectedPreset = preset
                                        AudioFx.applyPreset(preset)
                                        val refreshed = AudioFx.currentBandLevels()
                                        for (b in 0 until minOf(bandCount, refreshed.size)) {
                                            bandLevels[b] = refreshed[b].toFloat()
                                        }
                                    },
                                    label = { Text(preset) },
                                    colors = chipColors,
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = enabled,
                                        selected = isSelected,
                                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    val (minLevel, maxLevel) = AudioFx.levelRange
                    EqBandsCard(
                        enabled = enabled,
                        tenBandSupported = fxStatus.tenBandSupported,
                        bandCount = bandCount,
                        bandLevels = bandLevels.toList(),
                        minLevel = minLevel,
                        maxLevel = maxLevel,
                        abSlot = abSlot,
                        onSelectAbSlot = { nextSlot ->
                            if (nextSlot == abSlot) return@EqBandsCard
                            if (abSlot == "A") snapshotA = bandLevels.toList() else snapshotB = bandLevels.toList()
                            val target = if (nextSlot == "A") snapshotA else snapshotB
                            for (b in 0 until minOf(bandCount, target.size)) {
                                bandLevels[b] = target[b]
                                AudioFx.setBand(b, target[b].toInt())
                            }
                            abSlot = nextSlot
                        },
                        onCopyAToB = {
                            if (abSlot == "A") {
                                snapshotA = bandLevels.toList()
                                snapshotB = bandLevels.toList()
                            } else {
                                snapshotB = snapshotA
                                for (b in 0 until minOf(bandCount, snapshotB.size)) {
                                    bandLevels[b] = snapshotB[b]
                                    AudioFx.setBand(b, snapshotB[b].toInt())
                                }
                            }
                        },
                        onResetFlat = {
                            for (b in 0 until bandCount) {
                                bandLevels[b] = 0f
                                AudioFx.setBand(b, 0)
                            }
                            if (abSlot == "A") snapshotA = bandLevels.toList() else snapshotB = bandLevels.toList()
                            selectedPreset = "Flat"
                        },
                        onBandChange = { bandIndex, nextVal ->
                            if (bandIndex < bandLevels.size) bandLevels[bandIndex] = nextVal
                            AudioFx.setBand(bandIndex, nextVal.toInt())
                            if (abSlot == "A") snapshotA = bandLevels.toList() else snapshotB = bandLevels.toList()
                        }
                    )
                }
            }

            if (AudioFx.reverbSupported) {
                item {
                    Column(modifier = Modifier.alpha(if (enabled) 1f else 0.55f)) {
                        Text("3D Reverb", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(
                                count = AudioFx.reverbNames.size,
                                key = { AudioFx.reverbNames[it] },
                                contentType = { "eq_reverb" }
                            ) { index ->
                                val isSelected = selectedReverb == index
                                FilterChip(
                                    selected = isSelected,
                                    enabled = enabled,
                                    onClick = { selectedReverb = index; AudioFx.setReverb(index) },
                                    label = { Text(AudioFx.reverbNames[index]) },
                                    colors = chipColors,
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = enabled,
                                        selected = isSelected,
                                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "output_stage_and_bass_controls") {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val showBass = AudioFx.bassSupported || AudioFx.virtSupported
                    if (maxWidth >= 700.dp && showBass) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(Modifier.weight(1f)) {
                                BassAndVirtualizerCard(
                                    enabled = enabled,
                                    bassVal = bassVal,
                                    virtVal = virtVal,
                                    onBassChange = { bassVal = it; AudioFx.setBass(it.toInt()) },
                                    onVirtChange = { virtVal = it; AudioFx.setVirtualizer(it.toInt()) }
                                )
                            }
                            Box(Modifier.weight(1f)) {
                                OutputStageCard(
                                    fxStatus = fxStatus,
                                    limiterEnabled = limiterEnabled,
                                    monoMode = monoMode,
                                    channelBalance = channelBalance,
                                    onLimiterChange = vm::setEqLimiterEnabled,
                                    onMonoChange = vm::setEqMonoMode,
                                    onBalanceChange = vm::setEqChannelBalance
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            if (showBass) {
                                BassAndVirtualizerCard(
                                    enabled = enabled,
                                    bassVal = bassVal,
                                    virtVal = virtVal,
                                    onBassChange = { bassVal = it; AudioFx.setBass(it.toInt()) },
                                    onVirtChange = { virtVal = it; AudioFx.setVirtualizer(it.toInt()) }
                                )
                            }
                            OutputStageCard(
                                fxStatus = fxStatus,
                                limiterEnabled = limiterEnabled,
                                monoMode = monoMode,
                                channelBalance = channelBalance,
                                onLimiterChange = vm::setEqLimiterEnabled,
                                onMonoChange = vm::setEqMonoMode,
                                onBalanceChange = vm::setEqChannelBalance
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        selectedPreset = "Flat"
                        AudioFx.applyPreset("Flat")
                        for (b in bandLevels.indices) bandLevels[b] = 0f
                        bassVal = 0f; AudioFx.setBass(0)
                        virtVal = 0f; AudioFx.setVirtualizer(0)
                        selectedReverb = 0; AudioFx.setReverb(0)
                        vm.setEqChannelBalance(0f)
                        vm.setEqMonoMode(false)
                        vm.setEqLimiterEnabled(true)
                        vm.snackbarMessage.value = "Equalizer reset to Flat"
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("eq_reset_button"),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Icon(Icons.Rounded.RestartAlt, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Reset Equalizer", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (linkDeviceDialogOpen) {
        val existingRule = deviceDspRules[currentDevice.key]
        AutoDspRuleDialog(
            currentDevice = currentDevice,
            existingRule = existingRule,
            legacyProfileId = deviceProfileMap[currentDevice.key],
            soundProfiles = soundProfiles,
            onSave = { rule ->
                vm.saveDeviceDspRule(rule)
                linkDeviceDialogOpen = false
            },
            onClear = {
                vm.saveDeviceDspRule(DeviceDspRule(deviceKey = currentDevice.key))
                linkDeviceDialogOpen = false
            },
            onDismiss = { linkDeviceDialogOpen = false }
        )
    }

    if (saveProfileOpen) {
        SaveSoundProfileDialog(
            onSave = { name ->
                vm.saveCurrentAsSoundProfile(name)
                saveProfileOpen = false
            },
            onDismiss = { saveProfileOpen = false }
        )
    }
}
