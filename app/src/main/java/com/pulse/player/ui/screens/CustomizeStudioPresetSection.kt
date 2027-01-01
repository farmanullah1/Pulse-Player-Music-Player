package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.BottomNavLabelMode
import com.pulse.player.data.settings.GlassBorderStyle
import com.pulse.player.data.settings.HapticStrength
import com.pulse.player.data.settings.LyricsAlignment
import com.pulse.player.data.settings.LyricsDimLevel
import com.pulse.player.data.settings.LyricsLineSpacing
import com.pulse.player.data.settings.LyricsTextSize
import com.pulse.player.data.settings.MiniPlayerExtraAction
import com.pulse.player.data.settings.MiniPlayerProgressPos
import com.pulse.player.data.settings.MiniPlayerStyle
import com.pulse.player.data.settings.SavedStudioPreset
import com.pulse.player.data.settings.SeekStepPreset
import com.pulse.player.data.settings.StudioPresetCodec
import com.pulse.player.data.settings.WidgetLayoutStyle
import com.pulse.player.data.settings.WidgetOpacityPreset
import com.pulse.player.ui.components.glassBorderBrush
import com.pulse.player.ui.components.glassTopSheen
import com.pulse.player.ui.components.subtleFilmGrain
import com.pulse.player.ui.theme.LocalPowerSaveMode
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.MainViewModel

@Composable
internal fun SavedStudioPresetsCard(
    vm: MainViewModel,
    modifier: Modifier = Modifier
) {
    val presets by vm.savedStudioPresets.collectAsStateWithLifecycle()
    var showSaveDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<SavedStudioPreset?>(null) }
    var menuForId by remember { mutableStateOf<String?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, glassBorderBrush(accentWeight = 0.28f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassTopSheen(strength = 0.5f)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "My Saved Styles",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Stored locally on this device (${presets.size}/${StudioPresetCodec.MAX_PRESETS})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { showSaveDialog = true },
                    enabled = presets.size < StudioPresetCodec.MAX_PRESETS,
                    shape = CircleShape,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("save_studio_preset_button")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Current", fontWeight = FontWeight.SemiBold)
                }
            }

            if (presets.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Save your favorite theme, lyrics, mini-player, and layout combination here so you can switch back anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        Box {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { vm.applyStudioPreset(preset) }
                                    .testTag("saved_preset_chip_${preset.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .padding(start = 12.dp, end = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.padding(vertical = 6.dp)) {
                                        Text(
                                            text = preset.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${preset.themeMode.name.lowercase().replaceFirstChar { it.uppercase() }} · ${PlayerLayoutMode.fromId(preset.playerLayoutId).displayName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { menuForId = preset.id },
                                        modifier = Modifier.testTag("saved_preset_menu_${preset.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = "Manage ${preset.name}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            DropdownMenu(
                                expanded = menuForId == preset.id,
                                onDismissRequest = { menuForId = null }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Rename") },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                    onClick = {
                                        menuForId = null
                                        renameTarget = preset
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Update with Current") },
                                    leadingIcon = { Icon(Icons.Rounded.Sync, contentDescription = null) },
                                    onClick = {
                                        menuForId = null
                                        vm.updateStudioPresetWithCurrent(preset)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        menuForId = null
                                        vm.deleteStudioPresetWithUndo(preset)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        PresetNameDialog(
            title = "Save Current Style",
            confirmLabel = "Save",
            initialValue = "",
            onDismiss = { showSaveDialog = false },
            onConfirm = { name ->
                vm.saveCurrentStudioPreset(name)
                showSaveDialog = false
            }
        )
    }

    renameTarget?.let { target ->
        PresetNameDialog(
            title = "Rename Style",
            confirmLabel = "Rename",
            initialValue = target.name,
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                vm.renameStudioPreset(target.id, newName)
                renameTarget = null
            }
        )
    }
}

@Composable
private fun PresetNameDialog(
    title: String,
    confirmLabel: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(initialValue) { mutableStateOf(initialValue) }
    val sanitized = StudioPresetCodec.sanitizeName(name)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(StudioPresetCodec.MAX_NAME_LENGTH) },
                label = { Text("Style Name") },
                placeholder = { Text("e.g. Night AMOLED") },
                singleLine = true,
                supportingText = { Text("${name.length}/${StudioPresetCodec.MAX_NAME_LENGTH}") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_preset_name_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(sanitized) },
                enabled = sanitized.isNotBlank(),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("studio_preset_confirm_button")
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomizeLyricsAppearanceCard(
    vm: MainViewModel,
    modifier: Modifier = Modifier
) {
    val textSize by vm.lyricsTextSize.collectAsStateWithLifecycle()
    val alignment by vm.lyricsAlignment.collectAsStateWithLifecycle()
    val lineSpacing by vm.lyricsLineSpacing.collectAsStateWithLifecycle()
    val dimLevel by vm.lyricsDimLevel.collectAsStateWithLifecycle()
    val softBlur by vm.lyricsSoftBlur.collectAsStateWithLifecycle()

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, glassBorderBrush(accentWeight = 0.28f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassTopSheen(strength = 0.5f)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Lyrics Stage Appearance",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tune readability and focus on the synced lyrics panel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            StudioOptionRow("Text Size") {
                LyricsTextSize.entries.forEach { option ->
                    FilterChip(
                        selected = textSize == option,
                        onClick = { vm.setLyricsTextSize(option) },
                        label = { Text(option.label) },
                        colors = selectedChipColors(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lyrics_size_${option.id}")
                    )
                }
            }

            StudioOptionRow("Alignment") {
                LyricsAlignment.entries.forEach { option ->
                    FilterChip(
                        selected = alignment == option,
                        onClick = { vm.setLyricsAlignment(option) },
                        label = { Text(option.label) },
                        colors = selectedChipColors(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lyrics_align_${option.id}")
                    )
                }
            }

            StudioOptionRow("Line Spacing") {
                LyricsLineSpacing.entries.forEach { option ->
                    FilterChip(
                        selected = lineSpacing == option,
                        onClick = { vm.setLyricsLineSpacing(option) },
                        label = { Text(option.label) },
                        colors = selectedChipColors(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lyrics_spacing_${option.id}")
                    )
                }
            }

            StudioOptionRow("Inactive Line Fade") {
                LyricsDimLevel.entries.forEach { option ->
                    FilterChip(
                        selected = dimLevel == option,
                        onClick = { vm.setLyricsDimLevel(option) },
                        label = { Text(option.label) },
                        colors = selectedChipColors(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lyrics_dim_${option.id}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Soft Blur on Inactive Lines",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Cinema-style focus on Android 12+; paused automatically in Power Save or Reduced Motion.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = softBlur,
                    onCheckedChange = vm::setLyricsSoftBlur,
                    colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("lyrics_soft_blur_switch")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomizeMiniPlayerAndNavCard(
    vm: MainViewModel,
    modifier: Modifier = Modifier
) {
    val style by vm.miniPlayerStyle.collectAsStateWithLifecycle()
    val progressPos by vm.miniPlayerProgressPos.collectAsStateWithLifecycle()
    val extraAction by vm.miniPlayerExtraAction.collectAsStateWithLifecycle()
    val artworkSpin by vm.miniPlayerArtworkSpin.collectAsStateWithLifecycle()
    val navLabelMode by vm.bottomNavLabelMode.collectAsStateWithLifecycle()

    Spacer(Modifier.height(12.dp))
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, glassBorderBrush(accentWeight = 0.28f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassTopSheen(strength = 0.5f)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Rounded.ViewAgenda,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Mini-Player & Navigation Bar",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Customize the persistent bar silhouette, progress edge, and nav labels.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            StudioOptionRow("Mini-Player Form") {
                MiniPlayerStyle.entries.forEach { option ->
                    FilterChip(
                        selected = style == option,
                        onClick = { vm.setMiniPlayerStyle(option) },
                        label = { Text(option.label) },
                        colors = selectedChipColors(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mini_style_${option.id}")
                    )
                }
            }

            StudioOptionRow("Progress Bar Position") {
                MiniPlayerProgressPos.entries.forEach { option ->
                    FilterChip(
                        selected = progressPos == option,
                        onClick = { vm.setMiniPlayerProgressPos(option) },
                        label = { Text(option.label) },
                        colors = selectedChipColors(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mini_progress_${option.id}")
                    )
                }
            }

            StudioOptionRow("Extra Action Button") {
                MiniPlayerExtraAction.entries.forEach { option ->
                    FilterChip(
                        selected = extraAction == option,
                        onClick = { vm.setMiniPlayerExtraAction(option) },
                        label = { Text(option.label) },
                        colors = selectedChipColors(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mini_action_${option.id}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Spin Mini-Player Artwork",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Slowly rotate the thumbnail while music is playing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = artworkSpin,
                    onCheckedChange = vm::setMiniPlayerArtworkSpin,
                    colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("mini_artwork_spin_switch")
                )
            }

            StudioOptionRow("Bottom Navigation Labels") {
                BottomNavLabelMode.entries.forEach { option ->
                    FilterChip(
                        selected = navLabelMode == option,
                        onClick = { vm.setBottomNavLabelMode(option) },
                        label = { Text(option.label) },
                        colors = selectedChipColors(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("nav_label_${option.id}")
                    )
                }
            }
        }
    }
}

@Composable
internal fun CustomizeGlassAndGrainCard(
    vm: MainViewModel,
    modifier: Modifier = Modifier
) {
    val borderStyle by vm.glassBorderStyle.collectAsStateWithLifecycle()
    val grainEnabled by vm.filmGrainEnabled.collectAsStateWithLifecycle()
    val powerSave = LocalPowerSaveMode.current

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, glassBorderBrush(accentWeight = 0.28f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassTopSheen(strength = 0.5f)
                .subtleFilmGrain(alpha = 0.12f)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Glass Borders & Surface Grain",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Style translucent card rims and subtle film texture across the app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live mini glass swatch reflecting current style and film grain
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, glassBorderBrush(accentWeight = 0.36f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassTopSheen(strength = 0.9f)
                        .subtleFilmGrain(alpha = 0.16f)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Live Card Rim Preview",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${borderStyle.label} · ${if (grainEnabled && !powerSave) "Grain On" else if (powerSave) "Saver" else "Grain Off"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            StudioOptionRow("Glass Border Style") {
                GlassBorderStyle.entries.forEach { option ->
                    FilterChip(
                        selected = borderStyle == option,
                        onClick = { vm.setGlassBorderStyle(option) },
                        label = { Text(option.label) },
                        colors = selectedChipColors(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("glass_border_${option.id}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Surface Film Grain",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (powerSave) {
                            "Paused automatically while Battery Saver is active."
                        } else {
                            "Adds delicate tactile texture to hero cards and backdrops."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = grainEnabled,
                    onCheckedChange = vm::setFilmGrainEnabled,
                    colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("film_grain_switch")
                )
            }
        }
    }
}

@Composable
internal fun CustomizeHomeWidgetCard(
    vm: MainViewModel,
    modifier: Modifier = Modifier
) {
    val opacityPreset by vm.widgetOpacityPreset.collectAsStateWithLifecycle()
    val layoutStyle by vm.widgetLayoutStyle.collectAsStateWithLifecycle()
    val showProgress by vm.widgetShowProgress.collectAsStateWithLifecycle()
    val showFavorite by vm.widgetShowFavorite.collectAsStateWithLifecycle()
    val playerState by vm.player.state.collectAsStateWithLifecycle()
    val isFavorite by vm.isCurrentFavorite.collectAsStateWithLifecycle()

    Spacer(Modifier.height(12.dp))
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, glassBorderBrush(accentWeight = 0.28f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassTopSheen(strength = 0.5f)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Widgets,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Home Screen Widget",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tune transparency, density, and visible controls. Syncs live to your home screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live simulated wallpaper preview so transparency presets read clearly
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.52f),
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.42f),
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.48f)
                            )
                        )
                    )
                    .padding(12.dp)
            ) {
                val previewBgAlpha = (opacityPreset.bgAlphaByte / 255f).coerceIn(0f, 1f)
                val previewArtSize = when (layoutStyle) {
                    WidgetLayoutStyle.ARTWORK_FOCUS -> 52.dp
                    WidgetLayoutStyle.COMPACT -> 36.dp
                    WidgetLayoutStyle.QUICK_MIXES -> 40.dp
                    WidgetLayoutStyle.STANDARD -> 44.dp
                }
                val previewCorner = if (layoutStyle == WidgetLayoutStyle.COMPACT) 16.dp else 20.dp
                val previewPad = if (layoutStyle == WidgetLayoutStyle.COMPACT) 8.dp else 12.dp

                Surface(
                    shape = RoundedCornerShape(previewCorner),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = previewBgAlpha),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = if (opacityPreset == WidgetOpacityPreset.SOLID) 0.08f else 0.22f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_widget_live_preview")
                ) {
                    Column(
                        modifier = Modifier.padding(previewPad),
                        verticalArrangement = Arrangement.spacedBy(if (layoutStyle == WidgetLayoutStyle.COMPACT) 4.dp else 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(previewArtSize)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(previewArtSize * 0.5f)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = playerState.title.ifBlank { "Midnight Echoes" },
                                    style = if (layoutStyle == WidgetLayoutStyle.COMPACT) {
                                        MaterialTheme.typography.bodySmall
                                    } else {
                                        MaterialTheme.typography.bodyMedium
                                    },
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = playerState.artist.ifBlank { "Pulse Music" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (showFavorite && layoutStyle != WidgetLayoutStyle.COMPACT) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            if (layoutStyle != WidgetLayoutStyle.ARTWORK_FOCUS) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Icon(
                                imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (layoutStyle == WidgetLayoutStyle.QUICK_MIXES) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("Favourites", "All Songs", "Fresh Mix").forEachIndexed { idx, chip ->
                                    Surface(
                                        shape = CircleShape,
                                        color = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = chip,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (idx == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        } else if (showProgress) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.56f)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }
                }
            }

            StudioOptionRow("Background Transparency") {
                WidgetOpacityPreset.entries.forEach { option ->
                    FilterChip(
                        selected = opacityPreset == option,
                        onClick = { vm.setWidgetOpacityPreset(option) },
                        label = { Text(option.label) },
                        colors = selectedChipColors(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("widget_opacity_${option.id}")
                    )
                }
            }

            StudioOptionRow("Widget Layout") {
                WidgetLayoutStyle.entries.forEach { option ->
                    FilterChip(
                        selected = layoutStyle == option,
                        onClick = { vm.setWidgetLayoutStyle(option) },
                        label = { Text(option.label) },
                        colors = selectedChipColors(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("widget_layout_${option.id}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Show Progress Bar",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Display track progress along the bottom edge of 4×1 and 4×2 widgets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = showProgress,
                    onCheckedChange = vm::setWidgetShowProgress,
                    colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("widget_show_progress_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Show Favorite Button",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Toggle the heart icon in standard and artwork-focused widget layouts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = showFavorite,
                    onCheckedChange = vm::setWidgetShowFavorite,
                    colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("widget_show_favorite_switch")
                )
            }
        }
    }
}

@Composable
internal fun CustomizeHapticsAndSeekCard(
    vm: MainViewModel,
    modifier: Modifier = Modifier
) {
    val hapticStrength by vm.hapticStrength.collectAsStateWithLifecycle()
    val seekStepSeconds by vm.seekStepSeconds.collectAsStateWithLifecycle()
    val doubleTapSeek by vm.doubleTapSeekEnabled.collectAsStateWithLifecycle()
    val pulseHaptics = rememberPulseHaptics()

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, glassBorderBrush(accentWeight = 0.28f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassTopSheen(strength = 0.5f)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Haptics & Seek Gestures",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tune tactile feedback, jump intervals, and artwork double-tap seeking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            StudioOptionRow("Haptic Feedback Strength") {
                HapticStrength.entries.forEach { option ->
                    FilterChip(
                        selected = hapticStrength == option,
                        onClick = {
                            vm.setHapticStrength(option)
                            pulseHaptics.tick()
                        },
                        label = { Text(option.label) },
                        colors = selectedChipColors(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("haptic_strength_${option.id}")
                    )
                }
            }

            OutlinedButton(
                onClick = { pulseHaptics.confirm() },
                shape = CircleShape,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("haptic_preview_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Preview Haptics", fontWeight = FontWeight.SemiBold)
            }

            StudioOptionRow("Seek Jump Step") {
                SeekStepPreset.entries.forEach { option ->
                    FilterChip(
                        selected = seekStepSeconds == option.seconds,
                        onClick = {
                            vm.setSeekStepSeconds(option.seconds)
                            pulseHaptics.tick()
                        },
                        label = { Text(option.label) },
                        colors = selectedChipColors(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("seek_step_${option.seconds}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Double-Tap Side Seek",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Double-tap the left or right side of artwork to jump back or forward by ${seekStepSeconds}s.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = doubleTapSeek,
                    onCheckedChange = { enabled ->
                        vm.setDoubleTapSeekEnabled(enabled)
                        pulseHaptics.tick()
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("double_tap_seek_switch")
                )
            }
        }
    }
}

@Composable
private fun StudioOptionRow(
    label: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun selectedChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
)
