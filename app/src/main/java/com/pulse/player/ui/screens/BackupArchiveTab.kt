package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulse.player.data.backup.BackupOperationState
import com.pulse.player.data.backup.ExportCats
import com.pulse.player.ui.theme.Pulse
import com.pulse.player.ui.theme.TabularMono
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun LazyListScope.fullArchiveTabItems(
    lastBackupJson: String?,
    allTracksCount: Int,
    favCount: Int,
    allPlaylistsCount: Int,
    archiveOp: BackupOperationState,
    compatExportCats: ExportCats,
    compatExportAsZip: Boolean,
    onRestoreFullBackup: () -> Unit,
    onToggleExportCategory: (String) -> Unit,
    onSetExportAsZip: (Boolean) -> Unit,
    onCreateFullBackup: (String) -> Unit,
    onInspectSampleReference: () -> Unit,
    onExportLibraryCsv: () -> Unit,
    onExportLibraryM3u8: () -> Unit
) {
    if (!lastBackupJson.isNullOrBlank()) {
        item(key = "last_verified_backup") {
            val lastRecord = runCatching { JSONObject(lastBackupJson) }.getOrNull()
            if (lastRecord != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Pulse.Mint.copy(alpha = 0.35f))
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.History, null, tint = Pulse.Mint, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Last Verified Backup",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        val stamp = lastRecord.optString("backupTime", "")
                        val sizeBytes = lastRecord.optLong("sizeBytes", 0L)
                        val songs = lastRecord.optInt("songs", 0)
                        val lists = lastRecord.optInt("playlists", 0)
                        Text(
                            "Backup ID: $stamp (${sizeBytes / 1024} KB)",
                            style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Included: $songs songs with paths · $lists playlists",
                            style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                            color = Pulse.Mint
                        )
                    }
                }
            }
        }
    }

    item(key = "full_archive_card") {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.SettingsBackupRestore,
                            null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Full Library Archive",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Reference ZIP / .wav archive format",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Text(
                    text = "Create or restore a full archive saving favourites, playlists, listening history, sort settings, and excluded folders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = onRestoreFullBackup,
                    enabled = !archiveOp.inProgress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("compat_restore_button"),
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.Download, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Restore Full Backup (SAF)", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                Text(
                    "Categories to Include:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    CompatCategoryCheckbox("Music tags ($allTracksCount available songs)", compatExportCats.tags) {
                        onToggleExportCategory("tags")
                    }
                    CompatCategoryCheckbox("Playlists & Favourites ($favCount favourites, $allPlaylistsCount playlists)", compatExportCats.playlists) {
                        onToggleExportCategory("playlists")
                    }
                    CompatCategoryCheckbox("Listening history & monthly snapshots", compatExportCats.recap) {
                        onToggleExportCategory("recap")
                    }
                    CompatCategoryCheckbox("Sort settings", compatExportCats.sort) {
                        onToggleExportCategory("sort")
                    }
                    CompatCategoryCheckbox("Scan & excluded folder settings", compatExportCats.scan) {
                        onToggleExportCategory("scan")
                    }
                }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Save as .zip instead", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            if (compatExportAsZip) "Will create standard .zip" else "Default .wav (reference naming)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = compatExportAsZip,
                        onCheckedChange = onSetExportAsZip,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                            checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }

                if (!compatExportAsZip) {
                    Text(
                        "Notice: A .wav-named backup inside your Music folder can appear as an audio file in third-party media scanners. Keep backups in Documents or Backups.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Pulse.Coral
                    )
                }

                Button(
                    onClick = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmmssSSS", Locale.US).format(Date())
                        val ext = if (compatExportAsZip) "zip" else "wav"
                        onCreateFullBackup("ManualBackup_$stamp.$ext")
                    },
                    enabled = !archiveOp.inProgress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("compat_create_backup_button"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Rounded.Upload, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Create Full Backup", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    item(key = "export_tracklist_card") {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.TableChart, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Export Tracklist",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    "Export all $allTracksCount songs as a spreadsheet-ready CSV (title, artist, album, genre, year, duration, rating, path) or a portable M3U8 playlist.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportLibraryCsv,
                        enabled = !archiveOp.inProgress && allTracksCount > 0,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("backup_export_csv_button"),
                        shape = CircleShape
                    ) {
                        Icon(Icons.Rounded.TableChart, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text("Export CSV", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    }
                    OutlinedButton(
                        onClick = onExportLibraryM3u8,
                        enabled = !archiveOp.inProgress && allTracksCount > 0,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("backup_export_m3u8_button"),
                        shape = CircleShape
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text("Export M3U8", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }

    item(key = "bundled_reference_fixture") {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, null, tint = Pulse.Mint, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Bundled Reference Archive Fixture",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    "Inspect the included reference archive: ManualBackup_20261028_172204175.wav (13,509 songs, 41 playlists, settings, history).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onInspectSampleReference,
                    enabled = !archiveOp.inProgress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("compat_inspect_sample_button"),
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.Unarchive, null, modifier = Modifier.size(18.dp), tint = Pulse.Mint)
                    Spacer(Modifier.width(8.dp))
                    Text("Inspect Sample Reference Archive", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun CompatCategoryCheckbox(
    label: String,
    selected: Boolean,
    onToggle: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = selected,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                checkmarkColor = MaterialTheme.colorScheme.onPrimary
            )
        )
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}
