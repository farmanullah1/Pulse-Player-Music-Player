package com.pulse.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.BuildConfig
import com.pulse.player.data.AppError
import com.pulse.player.data.CrashRecord
import com.pulse.player.data.errorlog.ErrorLogEntry
import com.pulse.player.data.errorlog.ErrorSeverity
import com.pulse.player.data.settings.FontStylePreset
import com.pulse.player.data.settings.ThemeMode
import com.pulse.player.ui.theme.Skins
import com.pulse.player.ui.viewmodel.MainViewModel

@Composable
internal fun SettingsAppearanceSection(
    vm: MainViewModel,
    themeMode: ThemeMode,
    fontStyle: FontStylePreset,
    listDensity: Int,
    skinId: String,
    playerLayout: PlayerLayoutMode,
    homeTabsCount: Int,
    reducedMotion: Boolean,
    chipColors: SelectableChipColors,
    onOpenHomeTabsDialog: () -> Unit
) {
    SettingsSectionHeader("Appearance")
    SettingsSectionCard {
        Text("Theme Mode", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                ThemeMode.SYSTEM to "System",
                ThemeMode.LIGHT to "Light",
                ThemeMode.DARK to "Dark",
                ThemeMode.AMOLED to "AMOLED"
            ).forEach { (mode, label) ->
                val isSelected = themeMode == mode
                FilterChip(
                    selected = isSelected,
                    onClick = { vm.setThemeMode(mode) },
                    label = { Text(label) },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    )
                )
            }
        }

        Text("Typography Style", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FontStylePreset.entries.forEach { preset ->
                val isSelected = fontStyle == preset
                FilterChip(
                    selected = isSelected,
                    onClick = { vm.setFontStyle(preset) },
                    label = { Text(preset.label) },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    )
                )
            }
        }

        Text("Library Density", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0 to "Compact", 1 to "Standard", 2 to "Comfortable").forEach { (d, label) ->
                val isSelected = listDensity == d
                FilterChip(
                    selected = isSelected,
                    onClick = { vm.setListDensity(d) },
                    label = { Text(label) },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    )
                )
            }
        }

        SettingsRowDivider()
        SettingsActionRow(
            title = "Skin & Wallpaper",
            subtitle = "${Skins.firstOrNull { it.id == skinId }?.name ?: "Studio Amber"} palette & backdrop",
            icon = Icons.Rounded.Palette
        ) { vm.go(Screen.SkinTheme) }
        SettingsRowDivider()
        SettingsActionRow(
            title = "Custom Player Studio",
            subtitle = "${playerLayout.displayName} · ${PlayerLayoutMode.entries.size} layouts & style studio",
            icon = Icons.Rounded.DashboardCustomize
        ) {
            vm.customizeSelectedTab.value = 0
            vm.go(Screen.Customize)
        }
        SettingsRowDivider()
        SettingsActionRow(
            title = "Home Tabs",
            subtitle = "Show, hide, or arrange library tabs ($homeTabsCount active)",
            icon = Icons.Rounded.ViewCarousel,
            onClick = onOpenHomeTabsDialog
        )
        SettingsRowDivider()
        SettingsSwitchRow(
            title = "Reduced Motion",
            subtitle = "Turns off spinning artwork and continuous animations",
            checked = reducedMotion,
            onCheckedChange = { vm.setReducedMotion(it) }
        )
        SettingsAppearanceEnhancementsBlock(vm = vm, chipColors = chipColors)
        SettingsRowDivider()
        Text("Jump to Studio", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0 to "Colors",
                1 to "Tabs & Chrome",
                2 to "Screens",
                3 to "Typography",
                4 to "Now Playing",
                6 to "Profiles"
            ).forEach { (tabIdx, label) ->
                FilterChip(
                    selected = false,
                    onClick = { vm.openCustomizationTab(tabIdx) },
                    label = { Text(label) },
                    colors = chipColors,
                    modifier = Modifier.testTag("settings_studio_jump_$tabIdx")
                )
            }
        }
    }
}

@Composable
internal fun SettingsLibrarySection(
    vm: MainViewModel,
    excludedFolders: Set<String>,
    hiddenFavoritesCount: Int,
    recycleBinCount: Int,
    recycleBinBytes: Long,
    splitMultiArtists: Boolean,
    artistSplitExceptionsCount: Int,
    minDurationSec: Int,
    minFileSizeKb: Int,
    chipColors: SelectableChipColors,
    onPickSafFolder: () -> Unit,
    onOpenExceptionsDialog: () -> Unit
) {
    SettingsSectionHeader("Library")
    SettingsSectionCard {
        SettingsActionRow(
            title = "Rescan Library",
            subtitle = "Check device storage for new or updated audio",
            icon = Icons.Rounded.Refresh
        ) {
            vm.scan()
            vm.snackbarMessage.value = "Scanning library for audio files…"
        }
        SettingsRowDivider()
        SettingsActionRow(
            title = "Choose Music Folder",
            subtitle = "Grant access to a custom folder on device or SD card",
            icon = Icons.Rounded.FolderOpen,
            onClick = onPickSafFolder
        )
        SettingsRowDivider()
        SettingsActionRow(
            title = "Load Sample Music",
            subtitle = "Add 12 demo songs (36s) with synced lyrics, covers & 3 playlists",
            icon = Icons.Rounded.LibraryMusic,
            modifier = Modifier.testTag("settings_load_sample_music_row")
        ) {
            vm.seedSampleTrack()
        }
        SettingsRowDivider()
        SettingsActionRow(
            title = "Remove Sample Music",
            subtitle = "Cleanly delete demo tracks, covers, lyrics & starter playlists",
            icon = Icons.Rounded.Delete,
            modifier = Modifier.testTag("settings_remove_sample_music_row")
        ) {
            vm.removeSampleTracks()
        }
        SettingsRowDivider()
        val excludedSub = when {
            hiddenFavoritesCount > 0 -> "${excludedFolders.size} excluded · $hiddenFavoritesCount hidden favourite(s)"
            excludedFolders.isEmpty() -> "Manage folders hidden from library scans"
            else -> "${excludedFolders.size} folder(s) excluded"
        }
        val excludedBadge = when {
            hiddenFavoritesCount > 0 -> "${excludedFolders.size} · $hiddenFavoritesCount!"
            excludedFolders.isNotEmpty() -> "${excludedFolders.size}"
            else -> null
        }
        SettingsActionRow(
            title = "Excluded Folders",
            subtitle = excludedSub,
            icon = Icons.Rounded.FolderOff,
            badge = excludedBadge
        ) {
            vm.go(Screen.ExcludedFolders)
        }
        SettingsRowDivider()
        SettingsActionRow(
            title = "Recycle Bin",
            subtitle = if (recycleBinCount == 0) {
                "Review, restore, or permanently delete trashed songs"
            } else {
                "$recycleBinCount trashed song(s) · ${formatBytesMb(recycleBinBytes)} reclaimable"
            },
            icon = Icons.Rounded.DeleteSweep,
            badge = if (recycleBinCount > 0) "$recycleBinCount" else null,
            modifier = Modifier.testTag("settings_recycle_bin_row")
        ) {
            vm.go(Screen.RecycleBin)
        }
        SettingsRowDivider()
        SettingsActionRow(
            title = "Duplicate Finder",
            subtitle = "Compare audio quality, copy paths & spot extra copies",
            icon = Icons.Rounded.ContentCopy
        ) {
            vm.go(Screen.Duplicates)
        }
        SettingsRowDivider()
        SettingsActionRow(
            title = "Genres, Decades & Health",
            subtitle = "Browse by genre or era, inspect library health, and batch-fix missing tags",
            icon = Icons.Rounded.Category,
            modifier = Modifier.testTag("settings_genres_metadata_row")
        ) {
            vm.go(Screen.GenresAndMetadata)
        }
        SettingsRowDivider()
        SettingsSwitchRow(
            title = "Multi-Artist Splitting",
            subtitle = "Split featured & collaboration credits (feat., &, /, ;) into individual artists",
            checked = splitMultiArtists,
            onCheckedChange = vm::setSplitMultiArtists,
            switchModifier = Modifier.testTag("settings_split_artists_switch")
        )
        SettingsRowDivider()
        SettingsActionRow(
            title = "Artist Split Exceptions",
            subtitle = if (artistSplitExceptionsCount == 0) {
                "Keep duos or comma names intact (e.g. Tyler, The Creator)"
            } else {
                "$artistSplitExceptionsCount custom exception(s) configured"
            },
            icon = Icons.Rounded.Group,
            badge = if (artistSplitExceptionsCount > 0) "$artistSplitExceptionsCount" else null,
            onClick = onOpenExceptionsDialog
        )
        SettingsRowDivider()
        Text("Minimum Track Duration", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(
            "Hide short voice clips or sound effects shorter than this threshold during scans",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0 to "Off", 15 to "15s", 30 to "30s", 60 to "60s").forEach { (sec, label) ->
                val isSelected = minDurationSec == sec
                FilterChip(
                    selected = isSelected,
                    onClick = { vm.setMinDurationSec(sec) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("settings_min_dur_$sec"),
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    )
                )
            }
        }
        SettingsRowDivider()
        Text("Minimum File Size", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(
            "Skip tiny audio files below this threshold during scans",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0 to "Off", 100 to "100 KB", 500 to "500 KB", 1024 to "1 MB").forEach { (kb, label) ->
                val isSelected = minFileSizeKb == kb
                FilterChip(
                    selected = isSelected,
                    onClick = { vm.setMinFileSizeKb(kb) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("settings_min_size_$kb"),
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    )
                )
            }
        }
    }
}

@Composable
internal fun SettingsToolsAndSystemCards(
    vm: MainViewModel,
    showRecap: Boolean,
    showBackup: Boolean,
    showWidgets: Boolean,
    showPrivacy: Boolean,
    showStudio: Boolean,
    showDiagnostics: Boolean,
    showAbout: Boolean,
    favCount: Int,
    onlineFeaturesEnabled: Boolean,
    offlineOnlyMode: Boolean,
    inputKey: String,
    onInputKeyChange: (String) -> Unit,
    crashRecords: List<CrashRecord>,
    recentErrors: List<AppError>,
    errorLogEntries: List<ErrorLogEntry> = emptyList(),
    missingCount: Int,
    onOpenCleanDialog: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        if (showRecap) {
            val personalizationEnabled by vm.personalizationEnabled.collectAsStateWithLifecycle()
            Column {
                SettingsSectionHeader("History & Statistics")
                SettingsSectionCard {
                    SettingsActionRow(
                        title = "Music Recap & Listening Stats",
                        subtitle = "View monthly listening recap, daily charts, genres & listening rhythm",
                        icon = Icons.Rounded.History
                    ) { vm.go(Screen.Recap) }
                    SettingsRowDivider()
                    SettingsActionRow(
                        title = "Manage & Import History",
                        subtitle = "View plays, log manual plays, or import Spotify, Last.fm, ListenBrainz & YouTube scrobbles",
                        icon = Icons.Rounded.UploadFile,
                        modifier = Modifier.testTag("settings_listening_history_row")
                    ) { vm.go(Screen.ListeningHistory) }
                    SettingsRowDivider()
                    SettingsSwitchRow(
                        title = "Personalized Recommendations",
                        subtitle = "Smart Tracks, Daily Mix, Lost Memories & Underrated Gems (100% on-device)",
                        checked = personalizationEnabled,
                        onCheckedChange = vm::setPersonalizationEnabled,
                        switchModifier = Modifier.testTag("settings_personalization_switch")
                    )
                    SettingsRowDivider()
                    SettingsActionRow(
                        title = "Reset Recommendation Signals",
                        subtitle = "Clear past co-listen weighting without deleting listening history",
                        icon = Icons.Rounded.RestartAlt,
                        modifier = Modifier.testTag("settings_reset_recommendations_row")
                    ) { vm.clearPersonalizationSignals() }
                }
            }
        }
        if (showBackup) {
            Column {
                SettingsSectionHeader("Backup & Transfer")
                SettingsSectionCard {
                    SettingsActionRow(
                        title = "Backup & Transfer",
                        subtitle = "Quick transfer for $favCount favourite(s) & full library archive",
                        icon = Icons.Rounded.Backup,
                        badge = if (favCount > 0) "$favCount favs" else null
                    ) { vm.go(Screen.Backup) }
                }
            }
        }
        if (showWidgets) {
            Column {
                SettingsSectionHeader("Widgets")
                SettingsSectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Widgets, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text("Home Screen Widget", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "Long-press home screen → Widgets → Pulse Music Player. Supports compact 2x2, wide 4x1, and artwork 4x2 layouts with favourite toggle.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        if (showPrivacy) {
            Column {
                SettingsSectionHeader("Online & Privacy")
                SettingsSectionCard {
                    if (!BuildConfig.NETWORK_FEATURES_INCLUDED) {
                        Text(
                            "Online integrations are not included in the offline build. Local playback, scanning, lyrics and backups remain available.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        SettingsSwitchRow(
                            title = "Online features",
                            subtitle = "Allow explicitly enabled providers to connect. Off by default.",
                            checked = onlineFeaturesEnabled,
                            onCheckedChange = vm::setOnlineFeaturesEnabled
                        )
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = "Offline-only mode",
                            subtitle = "Blocks all network requests while preserving local features.",
                            checked = offlineOnlyMode,
                            onCheckedChange = vm::setOfflineOnlyMode
                        )
                    }
                }
            }
        }
        if (showStudio) {
            Column {
                SettingsSectionHeader("Voice & Studio")
                SettingsSectionCard {
                    if (!BuildConfig.NETWORK_FEATURES_INCLUDED) {
                        Text(
                            "Online transcription and music studio tools are disabled in this build. Local playback, scanning, lyrics, and backups remain ready to use.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        SettingsNavRow("Voice & Lyrics Transcribe", Icons.Rounded.Mic) { vm.go(Screen.Transcribe) }
                        SettingsRowDivider()
                        SettingsNavRow("Music Studio", Icons.Rounded.AutoAwesome) { vm.go(Screen.GenerateMusic) }
                        SettingsRowDivider()
                        Text("Studio API Key", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        Text(
                            "Optional key for online voice transcription and studio track creation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = inputKey,
                                onValueChange = onInputKeyChange,
                                placeholder = { Text("Paste API Key…", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Button(
                                onClick = {
                                    if (inputKey.isNotBlank()) {
                                        vm.setGeminiApiKey(inputKey)
                                        vm.snackbarMessage.value = "API key saved"
                                        onInputKeyChange("")
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Text("Save", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        if (showDiagnostics) {
            Column {
                SettingsSectionHeader("System & Diagnostics")
                SettingsSectionCard {
                    val unresolvedCount = errorLogEntries.count { it.status.isUnresolved }
                    val hasFatal = errorLogEntries.any { it.severity == ErrorSeverity.FATAL && it.status.isUnresolved }
                    val errorBadge = when {
                        hasFatal -> "${unresolvedCount}!"
                        unresolvedCount > 0 -> "$unresolvedCount"
                        crashRecords.isNotEmpty() -> "${crashRecords.size}!"
                        recentErrors.isNotEmpty() -> "${recentErrors.size}"
                        else -> null
                    }
                    SettingsActionRow(
                        title = "Error Log",
                        subtitle = if (unresolvedCount > 0) {
                            "$unresolvedCount open issue(s) · Filter, triage & export safely"
                        } else {
                            "Auto-captured crashes & non-fatal errors (offline & sanitized)"
                        },
                        icon = Icons.Rounded.BugReport,
                        badge = errorBadge,
                        modifier = Modifier.testTag("settings_error_log_row"),
                        onClick = { vm.openErrorLog() }
                    )
                    SettingsRowDivider()
                    SettingsActionRow(
                        title = "System Diagnostics",
                        subtitle = "Inspect audio hardware, DSP session, permissions & quick preview",
                        icon = Icons.Rounded.Build,
                        onClick = { vm.openDiagnostics() }
                    )
                    SettingsRowDivider()
                    SettingsActionRow(
                        title = "Clean Missing Tracks",
                        subtitle = if (missingCount > 0) "$missingCount missing track(s) ready to clean" else "All tracks are reachable on storage",
                        icon = Icons.Rounded.Delete,
                        badge = if (missingCount > 0) "$missingCount" else null,
                        onClick = {
                            if (missingCount > 0) {
                                onOpenCleanDialog()
                            } else {
                                vm.snackbarMessage.value = "No missing tracks found in library"
                            }
                        }
                    )
                }
            }
        }
        if (showAbout) {
            Column {
                SettingsSectionHeader("About")
                SettingsSectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text("Pulse Music Player v${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                if (BuildConfig.NETWORK_FEATURES_INCLUDED) {
                                    "Privacy-first local audio player with optional online studio tools off by default. No tracking or ads."
                                } else {
                                    "Offline local audio player with zero tracking and zero ads."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
