package com.pulse.player.ui.screens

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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulse.player.data.settings.LookPresetCodec
import com.pulse.player.data.settings.LookPresetSnapshot
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel

@Suppress("DEPRECATION")
@Composable
internal fun PersonalizationPresetTab(vm: MainViewModel) {
    val clipboard = LocalClipboardManager.current
    var exportedCode by remember { mutableStateOf(vm.exportLookCode()) }
    var importText by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }
    var previewSnapshot by remember { mutableStateOf<LookPresetSnapshot?>(null) }
    var previewDiff by remember { mutableStateOf<List<String>>(emptyList()) }
    var showResetAllConfirm by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsSectionCard {
            Text("Export Current Look Code", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Share your layout, corner radius, row badges, Now Playing shape, and motion settings as a compact offline code.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = exportedCode,
                    style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { exportedCode = vm.exportLookCode() },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("Refresh")
                }
                Button(
                    onClick = {
                        val fresh = vm.exportLookCode()
                        exportedCode = fresh
                        clipboard.setText(AnnotatedString(fresh))
                        vm.snackbarMessage.value = "Look Code copied to clipboard"
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pers_copy_look_code_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Code", fontWeight = FontWeight.Bold)
                }
            }
        }

        SettingsSectionCard {
            Text("Import Look Code", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Paste a PULSE-LOOK-1 code to preview what will change before applying it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                value = importText,
                onValueChange = {
                    importText = it
                    importError = null
                },
                label = { Text("Paste Look Code") },
                placeholder = { Text("PULSE-LOOK-1:...") },
                minLines = 2,
                maxLines = 4,
                isError = importError != null,
                supportingText = importError?.let { msg -> { Text(msg) } },
                modifier = Modifier.fillMaxWidth().testTag("pers_import_look_code_input")
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        val pasted = clipboard.getText()?.text.orEmpty()
                        if (pasted.isBlank()) {
                            importError = "Clipboard is empty."
                        } else {
                            importText = pasted
                            importError = null
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Paste")
                }
                Button(
                    onClick = {
                        val res = LookPresetCodec.decode(importText)
                        res.onSuccess { snap ->
                            previewSnapshot = snap
                            previewDiff = LookPresetCodec.summarizeDiff(vm.captureLookPreset(), snap)
                            importError = null
                        }.onFailure { err ->
                            previewSnapshot = null
                            previewDiff = emptyList()
                            importError = err.message ?: "Invalid Look Code."
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pers_preview_look_code_button")
                ) {
                    Icon(Icons.Rounded.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Preview", fontWeight = FontWeight.Bold)
                }
            }

            previewSnapshot?.let { snap ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (previewDiff.isEmpty()) "This Look Code matches your current setup."
                            else "Changes to apply (${previewDiff.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        previewDiff.forEach { line ->
                            Text("• $line", style = MaterialTheme.typography.bodySmall)
                        }
                        if (previewDiff.isNotEmpty()) {
                            Button(
                                onClick = {
                                    vm.applyLookPreset(snap)
                                    exportedCode = LookPresetCodec.encode(snap)
                                    previewSnapshot = null
                                    previewDiff = emptyList()
                                    importText = ""
                                },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pers_apply_look_code_button")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Apply Look Code", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        SettingsSectionCard {
            Text("Reset Everything Visual", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
            Text("Restore layout, greeting name, corner radius, card style, row density, Now Playing shapes, transitions, and shake settings back to defaults.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(
                onClick = { showResetAllConfirm = true },
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pers_reset_all_button")
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Reset All Visual Defaults", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showResetAllConfirm) {
        AlertDialog(
            onDismissRequest = { showResetAllConfirm = false },
            title = { Text("Reset all visual defaults?") },
            text = { Text("Your library, playlists, favorites, and equalizer presets will stay untouched. Only visual and layout customizations will reset.") },
            confirmButton = {
                Button(
                    onClick = {
                        vm.resetAllVisualDefaults()
                        showResetAllConfirm = false
                        exportedCode = vm.exportLookCode()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Reset", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetAllConfirm = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel")
                }
            }
        )
    }
}
