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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.ViewAgenda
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.BottomNavLabelMode
import com.pulse.player.data.settings.LyricsAlignment
import com.pulse.player.data.settings.LyricsDimLevel
import com.pulse.player.data.settings.LyricsLineSpacing
import com.pulse.player.data.settings.LyricsTextSize
import com.pulse.player.data.settings.MiniPlayerExtraAction
import com.pulse.player.data.settings.MiniPlayerProgressPos
import com.pulse.player.data.settings.MiniPlayerStyle
import com.pulse.player.data.settings.SavedStudioPreset
import com.pulse.player.data.settings.StudioPresetCodec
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
