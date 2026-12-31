package com.pulse.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.AlbumsLayoutStyle
import com.pulse.player.data.settings.ArtistsLayoutStyle
import com.pulse.player.data.settings.BottomBarStyle
import com.pulse.player.data.settings.ColorSource
import com.pulse.player.data.settings.CustomizationProfile
import com.pulse.player.data.settings.FontStylePreset
import com.pulse.player.data.settings.HexColorCodec
import com.pulse.player.data.settings.IconStylePreset
import com.pulse.player.data.settings.LetterSpacingPreset
import com.pulse.player.data.settings.LookPresetCodec
import com.pulse.player.data.settings.SpacingScalePreset
import com.pulse.player.data.settings.ThemeMode
import com.pulse.player.data.settings.TopBarStyle
import com.pulse.player.data.settings.TrackRowDensity
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel

private data class StarterTemplate(
    val id: String,
    val name: String,
    val subtitle: String,
    val swatchHex: String,
    val apply: (MainViewModel) -> Unit
)

private val starterTemplates = listOf(
    StarterTemplate(
        id = "oled_midnight",
        name = "OLED Midnight",
        subtitle = "True black · Floating Pill · Indigo",
        swatchHex = "#818CF8",
        apply = { vm ->
            vm.setThemeMode(ThemeMode.AMOLED)
            vm.setColorSource(ColorSource.CUSTOM_SEED)
            HexColorCodec.parseHexArgb("#818CF8")?.let(vm::setSeedColor)
            vm.setBottomBarStyle(BottomBarStyle.FLOATING_PILL)
            vm.setTopBarStyle(TopBarStyle.COMPACT)
            vm.setHighContrastText(true)
            vm.setSurfaceTintStrength(0f)
        }
    ),
    StarterTemplate(
        id = "daylight_editorial",
        name = "Daylight Editorial",
        subtitle = "Light · Serif · Airy spacing",
        swatchHex = "#C66B3D",
        apply = { vm ->
            vm.setThemeMode(ThemeMode.LIGHT)
            vm.setColorSource(ColorSource.CUSTOM_SEED)
            HexColorCodec.parseHexArgb("#C66B3D")?.let(vm::setSeedColor)
            vm.setFontStyle(FontStylePreset.EDITORIAL)
            vm.setSpacingScalePreset(SpacingScalePreset.GENEROUS)
            vm.setLetterSpacingPreset(LetterSpacingPreset.AIRY)
            vm.setBottomBarStyle(BottomBarStyle.DOCKED)
            vm.setAlbumsLayoutStyle(AlbumsLayoutStyle.OVERLAY)
        }
    ),
    StarterTemplate(
        id = "compact_studio",
        name = "Compact Studio",
        subtitle = "Dark · Mono · High density",
        swatchHex = "#34D399",
        apply = { vm ->
            vm.setThemeMode(ThemeMode.DARK)
            vm.setColorSource(ColorSource.CUSTOM_SEED)
            HexColorCodec.parseHexArgb("#34D399")?.let(vm::setSeedColor)
            vm.setFontStyle(FontStylePreset.TECHNICAL)
            vm.setTrackRowDensity(TrackRowDensity.COMPACT)
            vm.setBottomBarStyle(BottomBarStyle.COMPACT_ICONS)
            vm.setTopBarStyle(TopBarStyle.MINIMAL)
            vm.setSpacingScalePreset(SpacingScalePreset.COMPACT)
            vm.setIconStylePreset(IconStylePreset.OUTLINED)
            vm.setArtistsLayoutStyle(ArtistsLayoutStyle.CIRCLE_GRID)
        }
    ),
    StarterTemplate(
        id = "pastel_glow",
        name = "Pastel Glow",
        subtitle = "Tinted surface · Soft corners · Rose",
        swatchHex = "#F472B6",
        apply = { vm ->
            vm.setThemeMode(ThemeMode.DARK)
            vm.setColorSource(ColorSource.CUSTOM_SEED)
            HexColorCodec.parseHexArgb("#F472B6")?.let(vm::setSeedColor)
            vm.setCornerRadius(24)
            vm.setSurfaceTintStrength(0.65f)
            vm.setColorVibrancy(1.18f)
            vm.setBottomBarStyle(BottomBarStyle.FLOATING_PILL)
            vm.setFontStyle(FontStylePreset.MODERN)
        }
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomProfilesPanel(vm: MainViewModel) {
    val profiles by vm.savedCustomizationProfiles.collectAsStateWithLifecycle()
    var newName by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<CustomizationProfile?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<CustomizationProfile?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Save Current Setup
        SettingsSectionCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Save Current Setup",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "${profiles.size} / ${CustomizationProfile.MAX_PROFILES}",
                    style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "Capture colors, tabs, top bar, screen layouts, typography, and player settings into a named profile.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it.take(CustomizationProfile.MAX_NAME_LENGTH) },
                label = { Text("Profile Name") },
                placeholder = { Text("e.g. Late Night OLED") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
            )
            Button(
                onClick = {
                    val trimmed = newName.trim().ifEmpty { "Profile ${profiles.size + 1}" }
                    vm.saveNewCustomizationProfile(trimmed)
                    newName = ""
                },
                enabled = profiles.size < CustomizationProfile.MAX_PROFILES,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("profile_save_button")
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (profiles.size >= CustomizationProfile.MAX_PROFILES) "Profile Limit Reached" else "Save Named Profile")
            }
        }

        // Starter Templates
        SettingsSectionCard {
            Text(
                "One-Tap Starter Templates",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            starterTemplates.forEach { tpl ->
                val swatch = remember(tpl.swatchHex) {
                    Color(HexColorCodec.parseHexArgb(tpl.swatchHex) ?: 0xFFF5A623.toInt())
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatch)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(tpl.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text(tpl.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                tpl.apply(vm)
                                vm.snackbarMessage.value = "Applied '${tpl.name}' template"
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("template_apply_${tpl.id}")
                        ) {
                            Text("Apply")
                        }
                    }
                }
            }
        }

        // Saved Profiles List
        SettingsSectionCard {
            Text(
                "Your Saved Profiles",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            if (profiles.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Style,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        "No saved profiles yet",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Save your current look above to switch full setups in one tap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                profiles.forEach { profile ->
                    val swatch = remember(profile.accentHexPreview) {
                        Color(HexColorCodec.parseHexArgb(profile.accentHexPreview) ?: 0xFFF5A623.toInt())
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().testTag("profile_card_${profile.id}")
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(profile.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val version = if (profile.lookCode.startsWith(LookPresetCodec.PREFIX)) "Full v2" else "Theme"
                                    Text(
                                        "${profile.themeMode.name.lowercase().replaceFirstChar { it.uppercase() }} · $version",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { vm.applyCustomizationProfile(profile) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("profile_apply_${profile.id}")
                                ) {
                                    Text("Apply")
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = { vm.updateCustomizationProfile(profile) },
                                    modifier = Modifier.size(48.dp).testTag("profile_update_${profile.id}")
                                ) {
                                    Icon(Icons.Rounded.Update, contentDescription = "Overwrite ${profile.name} with current settings")
                                }
                                IconButton(
                                    onClick = {
                                        renameTarget = profile
                                        renameDraft = profile.name
                                    },
                                    modifier = Modifier.size(48.dp).testTag("profile_rename_${profile.id}")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Rename ${profile.name}")
                                }
                                IconButton(
                                    enabled = profiles.size < CustomizationProfile.MAX_PROFILES,
                                    onClick = { vm.duplicateCustomizationProfile(profile.id) },
                                    modifier = Modifier.size(48.dp).testTag("profile_duplicate_${profile.id}")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate ${profile.name}")
                                }
                                IconButton(
                                    onClick = { deleteTarget = profile },
                                    modifier = Modifier.size(48.dp).testTag("profile_delete_${profile.id}")
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${profile.name}", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Profile") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it.take(CustomizationProfile.MAX_NAME_LENGTH) },
                    singleLine = true,
                    label = { Text("New name") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.renameCustomizationProfile(target.id, renameDraft)
                        renameTarget = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(
                    onClick = { renameTarget = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel") }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete '${target.name}'?") },
            text = { Text("This saved customization profile will be removed from this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteCustomizationProfile(target.id)
                        deleteTarget = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteTarget = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel") }
            }
        )
    }
}
