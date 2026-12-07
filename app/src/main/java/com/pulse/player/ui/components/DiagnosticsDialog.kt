package com.pulse.player.ui.components

import android.content.pm.PackageManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.BuildConfig
import com.pulse.player.core.flags.Capabilities
import com.pulse.player.core.flags.isUsable
import com.pulse.player.data.errorlog.ErrorLogEntry
import com.pulse.player.data.errorlog.ErrorSeverity
import com.pulse.player.data.errorlog.ExportFormat
import com.pulse.player.data.scan.audioPermission
import com.pulse.player.ui.theme.LocalPulseTokens
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DiagnosticsDialog(
    vm: MainViewModel,
    onDismiss: () -> Unit
) {
    val fxStatus by vm.fxStatus.collectAsStateWithLifecycle()
    val errorLogEntries by vm.errorLogEntries.collectAsStateWithLifecycle()
    val missingCount by vm.missingCount.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val tokens = LocalPulseTokens.current
    val capabilities = remember(ctx) { Capabilities(ctx) }

    val previewEntries = remember(errorLogEntries) { errorLogEntries.take(3) }
    val unresolvedCount = remember(errorLogEntries) { errorLogEntries.count { it.status.isUnresolved } }
    val fatalCount = remember(errorLogEntries) {
        errorLogEntries.count { it.severity == ErrorSeverity.FATAL && it.status.isUnresolved }
    }
    var waveformCacheCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        waveformCacheCount = vm.waveformCacheCount()
    }

    val hasAudioPermission = ContextCompat.checkSelfPermission(
        ctx,
        audioPermission()
    ) == PackageManager.PERMISSION_GRANTED

    DialogCompatWrapper(onDismiss = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f)
                .clip(RoundedCornerShape(24.dp))
                .testTag("diagnostics_dialog"),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                "System Diagnostics",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Hardware status & error log preview",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, "Close", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Scrollable content
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 0. Quick Error Log Preview (links directly to full ErrorLogScreen)
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            if (unresolvedCount > 0) Icons.Rounded.BugReport else Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = if (fatalCount > 0 || unresolvedCount > 0) tokens.error else tokens.success,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "Error Log Preview",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    BadgePill(
                                        text = if (unresolvedCount > 0) "$unresolvedCount OPEN" else "HEALTHY",
                                        color = if (unresolvedCount > 0) tokens.error else tokens.success
                                    )
                                }

                                if (previewEntries.isEmpty()) {
                                    Text(
                                        "No crashes or runtime errors recorded. All logs are sanitized and kept strictly offline.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        previewEntries.forEach { entry ->
                                            DiagnosticsPreviewRow(
                                                entry = entry,
                                                onClick = {
                                                    onDismiss()
                                                    vm.openErrorLogEntry(entry.id)
                                                }
                                            )
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        vm.openErrorLog()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("diagnostics_open_error_log_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (errorLogEntries.isEmpty()) "Open Error Log"
                                        else "Open Full Error Log (${errorLogEntries.size})"
                                    )
                                }
                            }
                        }
                    }

                    // 1. Audio Engine & DSP Hardware
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.GraphicEq, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Audio Hardware & DSP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }

                                val attached = fxStatus.sessionId > 0
                                val eqOk = if (attached) fxStatus.eqSupported else capabilities.equalizerAvailable.isUsable
                                val bassOk = if (attached) fxStatus.bassSupported else capabilities.bassBoostAvailable.isUsable
                                val virtOk = if (attached) fxStatus.virtSupported else capabilities.virtualizerAvailable.isUsable
                                val reverbOk = if (attached) fxStatus.reverbSupported else capabilities.reverbAvailable.isUsable

                                HardwareStatusRow("Audio Session", if (attached) "Session #${fxStatus.sessionId}" else "Idle / Standby", isOk = attached)
                                HardwareStatusRow(
                                    "Hardware Equalizer",
                                    when {
                                        fxStatus.tenBandSupported -> "10-Band Ready"
                                        attached && eqOk -> "Supported / Ready"
                                        !attached && eqOk -> "Hardware ready (standby)"
                                        else -> "Unsupported by audio HAL"
                                    },
                                    isOk = eqOk
                                )
                                HardwareStatusRow("Bass Boost Effect", if (attached && bassOk) "Supported / Ready" else if (bassOk) "Hardware ready (standby)" else "Unsupported by audio HAL", isOk = bassOk)
                                HardwareStatusRow("Virtualizer Effect", if (attached && virtOk) "Supported / Ready" else if (virtOk) "Hardware ready (standby)" else "Unsupported by audio HAL", isOk = virtOk)
                                HardwareStatusRow("Preset Reverb Effect", if (attached && reverbOk) "Supported / Ready" else if (reverbOk) "Hardware ready (standby)" else "Unsupported by audio HAL", isOk = reverbOk)
                            }
                        }
                    }

                    // 2. Storage & Privacy
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.SdCard, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Storage & Privacy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }

                                HardwareStatusRow("Audio Permission", if (hasAudioPermission) "Granted" else "Missing", isOk = hasAudioPermission)
                                HardwareStatusRow("Missing Tracks", if (missingCount == 0) "0 (Clean)" else "$missingCount unreachable", isOk = missingCount == 0)
                                HardwareStatusRow(
                                    "Waveform Cache",
                                    if (waveformCacheCount == 0) "0 tracks · On-demand PCM" else "$waveformCacheCount tracks cached",
                                    isOk = true
                                )
                                HardwareStatusRow("Telemetry Policy", "Offline · PII Scrubbed", isOk = true)
                                if (waveformCacheCount > 0) {
                                    TextButton(
                                        onClick = {
                                            vm.clearWaveformCache { waveformCacheCount = 0 }
                                        },
                                        modifier = Modifier
                                            .align(Alignment.End)
                                            .heightIn(min = 48.dp)
                                            .testTag("diagnostics_clear_waveform_cache")
                                    ) {
                                        Text("Clear Waveform Cache")
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Bottom actions
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (errorLogEntries.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                val report = buildString {
                                    appendLine("Pulse Music Player v${BuildConfig.VERSION_NAME} Diagnostics Summary")
                                    appendLine("Audio Permission: $hasAudioPermission | Missing Tracks: $missingCount | Session: ${fxStatus.sessionId}")
                                    appendLine()
                                    appendLine(vm.formatErrorLogExport(errorLogEntries, ExportFormat.TXT, strictRedaction = true))
                                }
                                clipboard.setText(AnnotatedString(report))
                                vm.snackbarMessage.value = "Sanitized diagnostics report copied"
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("diagnostics_copy_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy")
                        }
                    }
                    if (missingCount > 0) {
                        OutlinedButton(
                            onClick = { vm.cleanMissingTracks() },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("diagnostics_clean_button")
                        ) {
                            Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clean ($missingCount)")
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("diagnostics_close_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text("Close", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogCompatWrapper(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        content = content
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiagnosticsPreviewRow(
    entry: ErrorLogEntry,
    onClick: () -> Unit
) {
    val sevColor = errorSeverityColor(entry.severity)
    val statColor = errorStatusColor(entry.status)
    val timeStr = remember(entry.lastSeenMs) {
        SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date(entry.lastSeenMs))
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    BadgePill(entry.severity.label.uppercase(), sevColor)
                    BadgePill(entry.likelyCause.label.uppercase(), MaterialTheme.colorScheme.secondary)
                    BadgePill(entry.status.label.uppercase(), statColor)
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = timeStr,
                    style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = entry.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entry.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
