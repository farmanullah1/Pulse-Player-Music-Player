package com.pulse.player.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulse.player.data.errorlog.ErrorLogEntry
import com.pulse.player.data.errorlog.ErrorSeverity
import com.pulse.player.data.errorlog.ErrorStatus
import com.pulse.player.data.errorlog.ExportFormat
import com.pulse.player.data.errorlog.ExportScope
import com.pulse.player.ui.theme.LocalPulseTokens
import com.pulse.player.ui.theme.TabularMono
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun errorSeverityColor(severity: ErrorSeverity): Color {
    val tokens = LocalPulseTokens.current
    return when (severity) {
        ErrorSeverity.FATAL, ErrorSeverity.ERROR -> tokens.error
        ErrorSeverity.WARNING -> tokens.warning
        ErrorSeverity.INFO -> MaterialTheme.colorScheme.primary
    }
}

@Composable
internal fun errorStatusColor(status: ErrorStatus): Color {
    val tokens = LocalPulseTokens.current
    return when (status) {
        ErrorStatus.NEW -> tokens.error
        ErrorStatus.RECURRING -> tokens.warning
        ErrorStatus.ACKNOWLEDGED -> MaterialTheme.colorScheme.primary
        ErrorStatus.RESOLVED -> tokens.success
        ErrorStatus.IGNORED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ErrorLogEntryDetailSheet(
    entry: ErrorLogEntry,
    onDismiss: () -> Unit,
    onUpdateStatus: (ErrorStatus) -> Unit,
    onSaveNotes: (String) -> Unit,
    onExportSingle: () -> Unit,
    onDelete: () -> Unit,
    onCopiedNotice: (String) -> Unit
) {
    val tokens = LocalPulseTokens.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var notesDraft by remember(entry.id, entry.userNotes) { mutableStateOf(entry.userNotes) }
    var stackExpanded by remember(entry.id) { mutableStateOf(entry.isFatal) }
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US) }

    val sevColor = errorSeverityColor(entry.severity)
    val statColor = errorStatusColor(entry.status)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("error_log_detail_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top badges & close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    BadgePill(entry.severity.label.uppercase(), sevColor)
                    BadgePill("CAUSE: ${entry.likelyCause.label.uppercase()}", MaterialTheme.colorScheme.secondary)
                    BadgePill(entry.status.label.uppercase(), statColor)
                    if (entry.occurrenceCount > 1) {
                        BadgePill("×${entry.occurrenceCount}", MaterialTheme.colorScheme.primary)
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close detail")
                }
            }

            // Title & Message
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = entry.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Likely Cause Rationale Card
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Likely Cause: ${entry.likelyCause.label}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = entry.causeReason.ifBlank { "No additional attribution details." },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Status Triage Actions
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Issue Status",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (entry.status != ErrorStatus.ACKNOWLEDGED) {
                        OutlinedButton(
                            onClick = { onUpdateStatus(ErrorStatus.ACKNOWLEDGED) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("error_status_ack_button")
                        ) {
                            Text("Acknowledge")
                        }
                    }
                    if (entry.status != ErrorStatus.RESOLVED) {
                        Button(
                            onClick = { onUpdateStatus(ErrorStatus.RESOLVED) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("error_status_resolve_button")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Resolve")
                        }
                    }
                    if (entry.status != ErrorStatus.IGNORED) {
                        OutlinedButton(
                            onClick = { onUpdateStatus(ErrorStatus.IGNORED) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("error_status_ignore_button")
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ignore")
                        }
                    }
                    if (entry.status.isClosed) {
                        TextButton(
                            onClick = { onUpdateStatus(ErrorStatus.NEW) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Reopen")
                        }
                    }
                }
            }

            // Environment & Context Metadata
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Environment & Context",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    DetailMetaRow("Subsystem", entry.category.name)
                    DetailMetaRow("App Version", "v${entry.appVersionName} (${entry.appVersionCode})")
                    DetailMetaRow("OS Version", entry.osVersion)
                    DetailMetaRow("Device Model", entry.deviceModel)
                    DetailMetaRow("First Seen", fmt.format(Date(entry.firstSeenMs)))
                    if (entry.lastSeenMs != entry.firstSeenMs) {
                        DetailMetaRow("Last Seen", fmt.format(Date(entry.lastSeenMs)))
                    }
                    entry.activeScreen?.let { DetailMetaRow("Active Screen", it) }
                    entry.threadName?.let { DetailMetaRow("Thread", it) }
                    entry.context.forEach { (k, v) ->
                        if (k != "Thread" && k != "Subsystem") {
                            DetailMetaRow(k, v)
                        }
                    }
                }
            }

            // Steps to Reproduce (Auto Breadcrumbs + Editable Notes)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Steps to Reproduce",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (entry.autoSteps.isEmpty()) {
                        Text(
                            text = "No automatic navigation breadcrumbs recorded prior to this event.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            entry.autoSteps.forEachIndexed { idx, step ->
                                Text(
                                    text = "${idx + 1}. $step",
                                    style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = { notesDraft = it },
                        label = { Text("Your reproduction notes (optional)") },
                        placeholder = { Text("Add steps you took before this happened…") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("error_log_notes_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sensitive info is automatically scrubbed.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { onSaveNotes(notesDraft) },
                            enabled = notesDraft != entry.userNotes,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("error_log_save_notes_button")
                        ) {
                            Text("Save Notes")
                        }
                    }
                }
            }

            // Stack Trace
            if (!entry.stackTrace.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { stackExpanded = !stackExpanded },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    if (stackExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (stackExpanded) "Hide Stack Trace" else "View Stack Trace")
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(entry.stackTrace))
                                    onCopiedNotice("Sanitized stack trace copied")
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy stack trace")
                            }
                        }

                        if (stackExpanded) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = entry.stackTrace,
                                    style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .heightIn(max = 240.dp)
                                        .verticalScroll(rememberScrollState())
                                        .horizontalScroll(rememberScrollState())
                                        .padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Footer Actions: Export Entry / Delete Entry
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("error_log_delete_entry_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = tokens.error)
                ) {
                    Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete")
                }
                Button(
                    onClick = onExportSingle,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("error_log_export_single_button")
                ) {
                    Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export / Share")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ErrorLogExportDialog(
    allCount: Int,
    filteredCount: Int,
    hasSingleTarget: Boolean,
    initialScope: ExportScope,
    onDismiss: () -> Unit,
    onShare: (ExportScope, ExportFormat, Boolean) -> Unit,
    onSaveFile: (ExportScope, ExportFormat, Boolean) -> Unit,
    onCopy: (ExportScope, ExportFormat, Boolean) -> Unit
) {
    var scope by remember { mutableStateOf(initialScope) }
    var format by remember { mutableStateOf(ExportFormat.TXT) }
    var strictRedaction by remember { mutableStateOf(true) }

    val availableScopes = remember(hasSingleTarget, filteredCount, allCount) {
        buildList {
            if (hasSingleTarget) add(ExportScope.SINGLE)
            if (filteredCount > 0 && filteredCount != allCount) add(ExportScope.FILTERED)
            add(ExportScope.ALL)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Secure Export & Share", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Personal folders, emails, and tokens are already scrubbed. Choose format, scope, and strict redaction below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (availableScopes.size > 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Scope", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            availableScopes.forEach { s ->
                                val countLabel = when (s) {
                                    ExportScope.ALL -> "${s.label} ($allCount)"
                                    ExportScope.FILTERED -> "${s.label} ($filteredCount)"
                                    ExportScope.SINGLE -> s.label
                                }
                                FilterChip(
                                    selected = scope == s,
                                    onClick = { scope = s },
                                    label = { Text(countLabel) }
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Format", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportFormat.entries.forEach { fmt ->
                            FilterChip(
                                selected = format == fmt,
                                onClick = { format = fmt },
                                label = { Text(fmt.extension.uppercase()) }
                            )
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Strict Redaction",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Masks device model & custom user notes before export",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = strictRedaction,
                            onCheckedChange = { strictRedaction = it },
                            modifier = Modifier.testTag("error_log_strict_redaction_switch")
                        )
                    }
                }
            }
        },
        confirmButton = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { onCopy(scope, format, strictRedaction) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("error_log_copy_action")
                ) {
                    Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy")
                }
                OutlinedButton(
                    onClick = { onSaveFile(scope, format, strictRedaction) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("error_log_save_file_action")
                ) {
                    Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save File")
                }
                Button(
                    onClick = { onShare(scope, format, strictRedaction) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("error_log_share_action")
                ) {
                    Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ErrorLogClearDialog(
    closedCount: Int,
    totalCount: Int,
    onClearClosed: () -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalPulseTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = tokens.error) },
        title = { Text("Clear Error Log", fontWeight = FontWeight.Bold) },
        text = {
            Text(
                "Remove resolved & ignored entries ($closedCount) or wipe all $totalCount captured error log records from this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onClearAll,
                colors = ButtonDefaults.buttonColors(containerColor = tokens.error, contentColor = MaterialTheme.colorScheme.onError),
                modifier = Modifier.heightIn(min = 48.dp).testTag("error_log_clear_all_confirm")
            ) {
                Text("Clear All ($totalCount)")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (closedCount > 0 && closedCount < totalCount) {
                    OutlinedButton(
                        onClick = onClearClosed,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("error_log_clear_closed_confirm")
                    ) {
                        Text("Closed ($closedCount)")
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel")
                }
            }
        }
    )
}

@Composable
internal fun BadgePill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.merge(TabularMono),
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun DetailMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.merge(TabularMono),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
