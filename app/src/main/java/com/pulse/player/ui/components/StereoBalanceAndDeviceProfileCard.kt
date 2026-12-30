package com.pulse.player.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.DeviceAudioProfile
import com.pulse.player.data.settings.DeviceAudioProfileStore
import com.pulse.player.playback.AudioFx
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlin.math.abs

@Composable
fun StereoBalanceAndDeviceProfileCard(
    vm: MainViewModel,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val haptics = rememberPulseHaptics()
    val balance by vm.eqChannelBalance.collectAsStateWithLifecycle()
    val monoMode by vm.eqMonoMode.collectAsStateWithLifecycle()
    val currentDevice by vm.currentAudioDevice.collectAsStateWithLifecycle()
    val savedProfiles by DeviceAudioProfileStore.profiles.collectAsStateWithLifecycle()
    val deviceProfile = savedProfiles[currentDevice.key]
    var crossedCenter by remember { mutableStateOf(abs(balance) < 0.04f) }

    LaunchedEffect(Unit) {
        DeviceAudioProfileStore.ensureLoaded(ctx)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = 1.dp,
            color = if (deviceProfile != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("stereo_balance_device_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Stereo Balance (L / R)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = DeviceAudioProfileStore.formatBalanceLabel(balance),
                        style = MaterialTheme.typography.labelLarge.merge(TabularMono),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    if (abs(balance) >= 0.03f) {
                        TextButton(
                            onClick = {
                                haptics.tick()
                                vm.setEqChannelBalance(0f)
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("stereo_balance_reset_button")
                        ) {
                            Text("Center")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("L", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = balance,
                    onValueChange = { raw ->
                        val snapped = if (abs(raw) < 0.05f) 0f else raw.coerceIn(-1f, 1f)
                        val isNowCenter = snapped == 0f
                        if (isNowCenter && !crossedCenter) haptics.tick()
                        crossedCenter = isNowCenter
                        vm.setEqChannelBalance(snapped)
                    },
                    valueRange = -1f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stereo_balance_slider")
                )
                Text("R", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // Per-Device Auto Audio Profile section
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (currentDevice.isExternal) Icons.Rounded.Headphones else Icons.Rounded.Speaker,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = currentDevice.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (deviceProfile != null) {
                                    "Saved profile · ${DeviceAudioProfileStore.formatBalanceLabel(deviceProfile.channelBalance)}${if (deviceProfile.monoMode) " · Mono" else ""}"
                                } else {
                                    "No auto profile saved for this output"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (deviceProfile != null) {
                            IconButton(
                                onClick = {
                                    haptics.tick()
                                    DeviceAudioProfileStore.delete(ctx, currentDevice.key)
                                    vm.snackbarMessage.value = "Removed profile for ${currentDevice.name}"
                                },
                                modifier = Modifier.testTag("device_profile_delete_button")
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete device profile", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    if (deviceProfile != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Auto-apply when connected", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Switch(
                                checked = deviceProfile.autoApply,
                                onCheckedChange = { enabled ->
                                    DeviceAudioProfileStore.save(ctx, deviceProfile.copy(autoApply = enabled))
                                },
                                modifier = Modifier.testTag("device_profile_auto_switch")
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            haptics.confirm()
                            val profile = DeviceAudioProfile(
                                deviceKey = currentDevice.key,
                                deviceName = currentDevice.name,
                                channelBalance = balance,
                                monoMode = monoMode,
                                limiterEnabled = AudioFx.limiterEnabled,
                                bassStrength = AudioFx.currentBass(),
                                virtualizerStrength = AudioFx.currentVirtualizer(),
                                reverbIndex = AudioFx.currentReverb(),
                                autoApply = deviceProfile?.autoApply ?: true
                            )
                            DeviceAudioProfileStore.save(ctx, profile)
                            vm.snackbarMessage.value = "Saved audio profile for ${currentDevice.name}"
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("device_profile_save_button")
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Balance & DSP for This Device", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
