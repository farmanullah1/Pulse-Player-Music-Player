package com.pulse.player.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.ArtworkGestureAction
import com.pulse.player.data.settings.TrackSwipeAction
import com.pulse.player.data.settings.VisualizerStyle
import com.pulse.player.ui.viewmodel.MainViewModel

@Composable
internal fun SettingsAppearanceEnhancementsBlock(
    vm: MainViewModel,
    chipColors: SelectableChipColors
) {
    val albumGridColumns by vm.albumGridColumns.collectAsStateWithLifecycle()
    val animationIntensity by vm.animationIntensity.collectAsStateWithLifecycle()
    val spectrumEnabled by vm.nowPlayingSpectrumEnabled.collectAsStateWithLifecycle()
    val visualizerStyle by vm.visualizerStyle.collectAsStateWithLifecycle()
    val partyMode by vm.miniPlayerPartyMode.collectAsStateWithLifecycle()

    SettingsRowDivider()
    Text("Album Grid Columns", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(2 to "2 Columns", 3 to "3 Columns", 4 to "4 Columns").forEach { (cols, label) ->
            val isSelected = albumGridColumns == cols
            FilterChip(
                selected = isSelected,
                onClick = { vm.setAlbumGridColumns(cols) },
                label = { Text(label) },
                colors = chipColors,
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("settings_album_grid_$cols")
            )
        }
    }

    SettingsRowDivider()
    Text("Animation Intensity", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
    Text(
        text = "Scales ambient canvases, starfields, and visualizers. Automatically pauses in Battery Saver.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(0 to "Static", 1 to "Subtle", 2 to "Full").forEach { (level, label) ->
            val isSelected = animationIntensity == level
            FilterChip(
                selected = isSelected,
                onClick = { vm.setAnimationIntensity(level) },
                label = { Text(label) },
                colors = chipColors,
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("settings_anim_intensity_$level")
            )
        }
    }

    SettingsRowDivider()
    SettingsSwitchRow(
        title = "Live Spectrum Visualizer",
        subtitle = "Zero-permission audio-reactive spectrum in Now Playing",
        checked = spectrumEnabled,
        onCheckedChange = vm::setNowPlayingSpectrumEnabled,
        switchModifier = Modifier.testTag("settings_spectrum_switch")
    )

    if (spectrumEnabled) {
        Text("Visualizer Style", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VisualizerStyle.entries.forEach { style ->
                val isSelected = visualizerStyle == style
                FilterChip(
                    selected = isSelected,
                    onClick = { vm.setVisualizerStyle(style) },
                    label = { Text(style.label) },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_visualizer_style_${style.id}")
                )
            }
        }
    }

    SettingsRowDivider()
    SettingsSwitchRow(
        title = "Mini-Player Party Mode",
        subtitle = "Audio-reactive glowing accent ring on the mini-player bar",
        checked = partyMode,
        onCheckedChange = vm::setMiniPlayerPartyMode,
        switchModifier = Modifier.testTag("settings_party_mode_switch")
    )
}

@Composable
internal fun SettingsGesturesSection(
    vm: MainViewModel,
    chipColors: SelectableChipColors
) {
    val playerSwipeSkip by vm.playerSwipeSkip.collectAsStateWithLifecycle()
    val artworkTapAction by vm.artworkTapAction.collectAsStateWithLifecycle()
    val artworkLongPressAction by vm.artworkLongPressAction.collectAsStateWithLifecycle()
    val trackSwipeRightAction by vm.trackSwipeRightAction.collectAsStateWithLifecycle()
    val trackSwipeLeftAction by vm.trackSwipeLeftAction.collectAsStateWithLifecycle()

    SettingsSectionHeader("Gestures & Quick Actions")
    SettingsSectionCard {
        SettingsSwitchRow(
            title = "Swipe Artwork to Skip",
            subtitle = "Horizontal swipe across Now Playing artwork changes track",
            checked = playerSwipeSkip,
            onCheckedChange = vm::setPlayerSwipeSkip,
            switchModifier = Modifier.testTag("settings_swipe_skip_switch")
        )

        SettingsRowDivider()
        Text("Artwork Single-Tap", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(
            text = artworkTapAction.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ArtworkGestureAction.entries.forEach { action ->
                val isSelected = artworkTapAction == action
                FilterChip(
                    selected = isSelected,
                    onClick = { vm.setArtworkTapAction(action) },
                    label = { Text(action.label) },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_artwork_tap_${action.id}")
                )
            }
        }

        SettingsRowDivider()
        Text("Artwork Long-Press", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(
            text = artworkLongPressAction.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ArtworkGestureAction.entries.forEach { action ->
                val isSelected = artworkLongPressAction == action
                FilterChip(
                    selected = isSelected,
                    onClick = { vm.setArtworkLongPressAction(action) },
                    label = { Text(action.label) },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_artwork_long_press_${action.id}")
                )
            }
        }

        SettingsRowDivider()
        Text("Track Swipe Right", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(
            text = trackSwipeRightAction.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TrackSwipeAction.entries.forEach { action ->
                val isSelected = trackSwipeRightAction == action
                FilterChip(
                    selected = isSelected,
                    onClick = { vm.setTrackSwipeRightAction(action) },
                    label = { Text(action.label) },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_track_swipe_right_${action.id}")
                )
            }
        }

        SettingsRowDivider()
        Text("Track Swipe Left", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(
            text = trackSwipeLeftAction.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TrackSwipeAction.entries.forEach { action ->
                val isSelected = trackSwipeLeftAction == action
                FilterChip(
                    selected = isSelected,
                    onClick = { vm.setTrackSwipeLeftAction(action) },
                    label = { Text(action.label) },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_track_swipe_left_${action.id}")
                )
            }
        }
    }
}

@Composable
internal fun CustomizeMotionAndVisualizerBlock(vm: MainViewModel) {
    val intensity by vm.animationIntensity.collectAsStateWithLifecycle()
    val visualizerStyle by vm.visualizerStyle.collectAsStateWithLifecycle()
    val partyMode by vm.miniPlayerPartyMode.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Motion, Visualizer & Mini-Player",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Tune live background speed, visualizer style, and audio-reactive mini-player glow.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0 to "Static", 1 to "Subtle", 2 to "Full").forEach { (level, label) ->
                FilterChip(
                    selected = intensity == level,
                    onClick = { vm.setAnimationIntensity(level) },
                    label = { Text(label) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("customize_anim_intensity_$level")
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VisualizerStyle.entries.forEach { style ->
                FilterChip(
                    selected = visualizerStyle == style,
                    onClick = { vm.setVisualizerStyle(style) },
                    label = { Text(style.label) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("customize_visualizer_style_${style.id}")
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        SettingsSwitchRow(
            title = "Mini-Player Party Mode",
            subtitle = "Breathing spectrum ring while audio plays",
            checked = partyMode,
            onCheckedChange = vm::setMiniPlayerPartyMode,
            switchModifier = Modifier.testTag("customize_party_mode_switch")
        )
    }
}
