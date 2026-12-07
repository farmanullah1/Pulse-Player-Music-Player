package com.pulse.player.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.pulse.player.data.backup.CompatRestorePreview
import com.pulse.player.data.backup.CompatRestoreReport
import com.pulse.player.data.backup.StagedBackup
import com.pulse.player.ui.theme.Pulse

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BackupRestorePreviewDialog(
    preview: CompatRestorePreview,
    selectedCategories: Set<String>,
    replaceMode: Boolean,
    showReplaceConfirmDialog: Boolean,
    onDismissPreview: () -> Unit,
    onToggleCategory: (String) -> Unit,
    onSetReplaceMode: (Boolean) -> Unit,
    onRequestReplaceConfirm: () -> Unit,
    onDismissReplaceConfirm: () -> Unit,
    onExecuteRestore: (StagedBackup, Set<String>, Boolean) -> Unit
) {
    Dialog(onDismissRequest = onDismissPreview) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Unarchive, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Backup Restore Preview", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }

                val backupTime = preview.staged.meta["backupTime"] as? String ?: "Unknown time"
                val device = preview.staged.meta["deviceId"] as? String ?: "Unknown device"
                val ver = preview.staged.meta["versionName"] as? String ?: "1.0.0"
                Text("Backup Date: $backupTime", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Source: Device $device (v$ver)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Resolved: ${preview.favResolved} favourites, ${preview.playlistResolved} playlist tracks, ${preview.eventsResolved} play events",
                            style = MaterialTheme.typography.bodySmall,
                            color = Pulse.Mint,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Matches: exact ${preview.stats.tier[1]}, storage-rel ${preview.stats.tier[2]}, folder ${preview.stats.tier[3]}, tags ${preview.stats.tier[4]}, name ${preview.stats.tier[5]}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (preview.stats.ambiguous > 0 || preview.stats.missing > 0) {
                            Text(
                                "Unmatched: ${preview.stats.ambiguous} ambiguous, ${preview.stats.missing} not found on this device",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Text("Categories to restore:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Column {
                    CompatCategoryCheckbox(
                        label = "Playlists & Favourites (${preview.staged.playlists.size} playlists)",
                        selected = "isBackupPlaylists" in selectedCategories,
                        onToggle = { onToggleCategory("isBackupPlaylists") }
                    )
                    CompatCategoryCheckbox(
                        label = "Listening History (${preview.staged.events.size} records)",
                        selected = "isBackupMusicRecap" in selectedCategories,
                        onToggle = { onToggleCategory("isBackupMusicRecap") }
                    )
                    CompatCategoryCheckbox(
                        label = "Sort Settings",
                        selected = "isBackupSortSettings" in selectedCategories,
                        onToggle = { onToggleCategory("isBackupSortSettings") }
                    )
                    CompatCategoryCheckbox(
                        label = "Excluded Folders (${preview.staged.excludeDirs.size} folders)",
                        selected = "isBackupScanHideSettings" in selectedCategories,
                        onToggle = { onToggleCategory("isBackupScanHideSettings") }
                    )
                }

                Text("Conflict Mode:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSetReplaceMode(false) }
                            .padding(end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = !replaceMode,
                            onClick = { onSetReplaceMode(false) },
                            colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                        )
                        Text("Merge (default)", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSetReplaceMode(true) }
                            .padding(end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = replaceMode,
                            onClick = { onSetReplaceMode(true) },
                            colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.error)
                        )
                        Text("Replace selected", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodySmall)
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = onDismissPreview,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("compat_restore_cancel_button")
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (replaceMode) onRequestReplaceConfirm()
                            else onExecuteRestore(preview.staged, selectedCategories, false)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("compat_restore_confirm_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (replaceMode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            contentColor = if (replaceMode) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(if (replaceMode) "Replace & Restore" else "Apply Restore", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showReplaceConfirmDialog) {
        AlertDialog(
            onDismissRequest = onDismissReplaceConfirm,
            title = { Text("Confirm Replace Restore") },
            text = {
                Text("Replace mode will clear your existing data in the selected categories (favourites, playlists, or play history) before restoring. This cannot be undone. Are you sure?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissReplaceConfirm()
                        onExecuteRestore(preview.staged, selectedCategories, true)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Pulse.Coral, contentColor = Color.White)
                ) {
                    Text("Yes, Replace & Restore", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissReplaceConfirm,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.error,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun BackupRestoreReportDialog(
    report: CompatRestoreReport,
    onDismiss: () -> Unit,
    onSaveUnmatched: (List<String>) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, null, tint = Pulse.Mint)
                Spacer(Modifier.width(8.dp))
                Text("Restore Complete")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                report.lines.forEach { line ->
                    Text("• $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
                if (report.unmatchedPaths.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${report.unmatchedPaths.size} tracks were unmatched or missing on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(
                        onClick = { onSaveUnmatched(report.unmatchedPaths) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("compat_save_unmatched_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Unmatched List (.txt)", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ClassicExportPreflightDialog(
    favCount: Int,
    onDismiss: () -> Unit,
    onExportAll: () -> Unit,
    onExportJsonOnly: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Backup, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text("Quick Transfer Preflight", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Your originals will stay where they are. Pulse Music Player will create separate copies in Download/Pulse.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "• Favourites to export: $favCount\n• Destination: Download/Pulse/\n• Snapshot metadata: pulseplayer.favorites v1 format\n• Audio files: byte-for-byte independent copies (reuses matching files)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onExportAll,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("Export Favorites & Music", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(
                    onClick = onExportJsonOnly,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("JSON Only (Metadata)")
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    )
}
