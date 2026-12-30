package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.playback.AmbientSoundEngine
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlin.math.roundToInt

private data class AmbientPreset(
    val id: String,
    val label: String,
    val rain: Float,
    val vinyl: Float,
    val brown: Float,
    val ocean: Float
)

private val ambientPresets = listOf(
    AmbientPreset("rainy_night", "Rainy Night", rain = 0.55f, vinyl = 0.18f, brown = 0f, ocean = 0f),
    AmbientPreset("deep_focus", "Focus Study", rain = 0.15f, vinyl = 0f, brown = 0.50f, ocean = 0f),
    AmbientPreset("vinyl_cafe", "Vinyl Cafe", rain = 0.22f, vinyl = 0.45f, brown = 0.12f, ocean = 0f),
    AmbientPreset("ocean_calm", "Ocean Calm", rain = 0f, vinyl = 0f, brown = 0.15f, ocean = 0.62f)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmbientMixerSheet(vm: MainViewModel) {
    val state by AmbientSoundEngine.state.collectAsStateWithLifecycle()
    val haptics = rememberPulseHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { vm.closeAmbientMixer() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ambient Soundscapes",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Procedural offline textures layered beneath your music",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.masterEnabled,
                    onCheckedChange = {
                        haptics.tick()
                        AmbientSoundEngine.setMasterEnabled(it)
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("ambient_master_switch")
                )
                IconButton(
                    onClick = { vm.closeAmbientMixer() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close ambient mixer")
                }
            }

            state.audioError?.let { err ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ambientPresets.forEach { preset ->
                    FilterChip(
                        selected = state.masterEnabled &&
                            (state.rain - preset.rain).let { it * it } < 0.002f &&
                            (state.vinyl - preset.vinyl).let { it * it } < 0.002f &&
                            (state.brownNoise - preset.brown).let { it * it } < 0.002f &&
                            (state.ocean - preset.ocean).let { it * it } < 0.002f,
                        onClick = {
                            haptics.confirm()
                            AmbientSoundEngine.applyMix(
                                masterEnabled = true,
                                rain = preset.rain,
                                vinyl = preset.vinyl,
                                brownNoise = preset.brown,
                                ocean = preset.ocean
                            )
                        },
                        label = { Text(preset.label, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ambient_preset_${preset.id}")
                    )
                }
            }

            AmbientLayerRow(
                icon = Icons.Rounded.WaterDrop,
                title = "Soft Rain",
                subtitle = "Gentle filtered rainfall & droplets",
                level = state.rain,
                tint = MaterialTheme.colorScheme.primary,
                testTag = "ambient_slider_rain",
                onLevelChange = { AmbientSoundEngine.setRain(it) }
            )
            AmbientLayerRow(
                icon = Icons.Rounded.Album,
                title = "Vinyl Crackle",
                subtitle = "Warm turntable hiss & dust ticks",
                level = state.vinyl,
                tint = MaterialTheme.colorScheme.secondary,
                testTag = "ambient_slider_vinyl",
                onLevelChange = { AmbientSoundEngine.setVinyl(it) }
            )
            AmbientLayerRow(
                icon = Icons.Rounded.Air,
                title = "Brown Noise",
                subtitle = "Deep low-frequency focus blanket",
                level = state.brownNoise,
                tint = MaterialTheme.colorScheme.tertiary,
                testTag = "ambient_slider_brown",
                onLevelChange = { AmbientSoundEngine.setBrownNoise(it) }
            )
            AmbientLayerRow(
                icon = Icons.Rounded.Water,
                title = "Ocean Waves",
                subtitle = "Slow rolling coastal surf",
                level = state.ocean,
                tint = MaterialTheme.colorScheme.primary,
                testTag = "ambient_slider_ocean",
                onLevelChange = { AmbientSoundEngine.setOcean(it) }
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sync with music playback",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Automatically pause ambient layers when music pauses",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.syncWithMusic,
                        onCheckedChange = { AmbientSoundEngine.setSyncWithMusic(it) },
                        modifier = Modifier.testTag("ambient_sync_music_switch")
                    )
                }
            }

            if (state.activeLayerCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            haptics.tick()
                            AmbientSoundEngine.silenceAll()
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ambient_reset_button")
                    ) {
                        Text("Silence All", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AmbientLayerRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    level: Float,
    tint: Color,
    testTag: String,
    onLevelChange: (Float) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = 1.dp,
            color = if (level > 0.01f) tint.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = if (level > 0.01f) 0.22f else 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${(level * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge.merge(TabularMono),
                    fontWeight = FontWeight.Bold,
                    color = if (level > 0.01f) tint else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Slider(
                value = level,
                onValueChange = onLevelChange,
                valueRange = 0f..1f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            )
        }
    }
}
