package com.pulse.player.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.errorlog.ErrorLogEntry
import com.pulse.player.data.errorlog.ErrorSeverity
import com.pulse.player.data.errorlog.ErrorStatus
import com.pulse.player.data.errorlog.ExportFormat
import com.pulse.player.data.errorlog.ExportScope
import com.pulse.player.data.errorlog.LikelyCause
import com.pulse.player.data.errorlog.LogExporter
import com.pulse.player.ui.components.BadgePill
import com.pulse.player.ui.components.ErrorLogClearDialog
import com.pulse.player.ui.components.ErrorLogEntryDetailSheet
import com.pulse.player.ui.components.ErrorLogExportDialog
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.PulseTopBar
import com.pulse.player.ui.components.errorSeverityColor
import com.pulse.player.ui.components.errorStatusColor
import com.pulse.player.ui.components.pulseCardStyleSpec
import com.pulse.player.ui.theme.LocalPulseTokens
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ErrorLogScreen(vm: MainViewModel) {
    val allEntries by vm.errorLogEntries.collectAsStateWithLifecycle()
    val filteredEntries by vm.filteredErrorLogEntries.collectAsStateWithLifecycle()
    val searchQuery by vm.errorLogSearchQuery.collectAsStateWithLifecycle()
    val selectedSeverity by vm.errorLogSeverityFilter.collectAsStateWithLifecycle()
    val selectedCause by vm.errorLogCauseFilter.collectAsStateWithLifecycle()
    val selectedStatus by vm.errorLogStatusFilter.collectAsStateWithLifecycle()
    val hideClosed by vm.errorLogHideClosed.collectAsStateWithLifecycle()
    val selectedEntryId by vm.selectedErrorLogEntryId.collectAsStateWithLifecycle()

    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val tokens = LocalPulseTokens.current
    val bottomInset = LocalBottomOverlayPadding.current

    var exportDialogScope by remember { mutableStateOf<ExportScope?>(null) }
    var clearDialogOpen by remember { mutableStateOf(false) }
    var pendingSaveRequest by remember { mutableStateOf<Triple<List<ErrorLogEntry>, ExportFormat, Boolean>?>(null) }

    val selectedEntry = remember(allEntries, selectedEntryId) {
        selectedEntryId?.let { id -> allEntries.firstOrNull { it.id == id } }
    }

    val saveDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val req = pendingSaveRequest
        pendingSaveRequest = null
        if (uri != null && req != null) {
            vm.exportErrorLogToUri(uri, req.first, req.second, req.third)
        }
    }

    val hasActiveFilter = searchQuery.isNotBlank() ||
        selectedSeverity != null ||
        selectedCause != null ||
        selectedStatus != null ||
        hideClosed

    BackHandler {
        when {
            selectedEntry != null -> vm.selectedErrorLogEntryId.value = null
            hasActiveFilter -> vm.resetErrorLogFilters()
            else -> vm.back()
        }
    }

    fun resolveEntriesForScope(scope: ExportScope): List<ErrorLogEntry> = when (scope) {
        ExportScope.SINGLE -> listOfNotNull(selectedEntry)
        ExportScope.FILTERED -> filteredEntries
        ExportScope.ALL -> allEntries
    }

    val unresolvedCount = remember(allEntries) { allEntries.count { it.status.isUnresolved } }
    val criticalCount = remember(allEntries) {
        allEntries.count { it.severity == ErrorSeverity.FATAL || it.severity == ErrorSeverity.ERROR }
    }
    val recurringCount = remember(allEntries) {
        allEntries.count { it.status == ErrorStatus.RECURRING || it.occurrenceCount > 1 }
    }
    val closedCount = remember(allEntries) { allEntries.count { it.status.isClosed } }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        labelColor = MaterialTheme.colorScheme.onSurface,
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("error_log_screen")
    ) {
        PulseTopBar(
            title = "Error Log",
            subtitle = "Offline · Pre-sanitized local telemetry",
            onBack = { vm.back() },
            backTestTag = "error_log_back_button",
            actions = {
                if (allEntries.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            exportDialogScope = if (hasActiveFilter && filteredEntries.isNotEmpty()) {
                                ExportScope.FILTERED
                            } else {
                                ExportScope.ALL
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("error_log_export_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Export or share error log")
                    }
                    IconButton(
                        onClick = { clearDialogOpen = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("error_log_clear_button")
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear error logs")
                    }
                }
            }
        )

        // Summary counters + privacy badge
        val summaryCardSpec = pulseCardStyleSpec()
        Surface(
            color = summaryCardSpec.containerColor,
            shape = MaterialTheme.shapes.large,
            border = summaryCardSpec.border,
            tonalElevation = summaryCardSpec.elevation,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SummaryStatChip(
                    label = "Open",
                    value = unresolvedCount,
                    accent = if (unresolvedCount > 0) tokens.error else tokens.success,
                    selected = hideClosed,
                    modifier = Modifier.weight(1f).testTag("error_log_stat_open"),
                    onClick = { vm.errorLogHideClosed.value = !hideClosed }
                )
                SummaryStatChip(
                    label = "Fatal/Err",
                    value = criticalCount,
                    accent = if (criticalCount > 0) tokens.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    selected = selectedSeverity == ErrorSeverity.ERROR || selectedSeverity == ErrorSeverity.FATAL,
                    modifier = Modifier.weight(1f).testTag("error_log_stat_critical"),
                    onClick = {
                        vm.errorLogSeverityFilter.value = if (selectedSeverity == ErrorSeverity.ERROR || selectedSeverity == ErrorSeverity.FATAL) null else ErrorSeverity.ERROR
                    }
                )
                SummaryStatChip(
                    label = "Repeat",
                    value = recurringCount,
                    accent = if (recurringCount > 0) tokens.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                    selected = selectedStatus == ErrorStatus.RECURRING,
                    modifier = Modifier.weight(1f).testTag("error_log_stat_repeat"),
                    onClick = {
                        vm.errorLogStatusFilter.value = if (selectedStatus == ErrorStatus.RECURRING) null else ErrorStatus.RECURRING
                    }
                )
                Surface(
                    color = tokens.success.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Lock, null, tint = tokens.success, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "PII Safe",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.success,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Search & Filter Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { vm.errorLogSearchQuery.value = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("error_log_search_input"),
                placeholder = {
                    Text(
                        "Search error, stack frame, cause, notes…",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { vm.errorLogSearchQuery.value = "" }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            )

            // Row 1: Severity + Hide Closed
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasActiveFilter) {
                    AssistChip(
                        onClick = { vm.resetErrorLogFilters() },
                        leadingIcon = { Icon(Icons.Rounded.Clear, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Reset") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("error_log_inline_reset_chip")
                    )
                }
                FilterChip(
                    selected = hideClosed,
                    onClick = { vm.errorLogHideClosed.value = !hideClosed },
                    leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Hide Closed") },
                    colors = chipColors,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("error_log_hide_closed_chip")
                )
                ErrorSeverity.entries.forEach { sev ->
                    val count = allEntries.count { it.severity == sev }
                    val isSelected = selectedSeverity == sev
                    FilterChip(
                        selected = isSelected,
                        onClick = { vm.errorLogSeverityFilter.value = if (isSelected) null else sev },
                        label = { Text("${sev.label} ($count)") },
                        colors = chipColors,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("error_log_sev_${sev.name.lowercase()}")
                    )
                }
            }

            // Row 2: Cause + Status filters
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LikelyCause.entries.forEach { cause ->
                    val count = allEntries.count { it.likelyCause == cause }
                    if (count > 0 || selectedCause == cause) {
                        val isSelected = selectedCause == cause
                        FilterChip(
                            selected = isSelected,
                            onClick = { vm.errorLogCauseFilter.value = if (isSelected) null else cause },
                            label = { Text("Cause: ${cause.label} ($count)") },
                            colors = chipColors,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("error_log_cause_${cause.name.lowercase()}")
                        )
                    }
                }
                ErrorStatus.entries.forEach { status ->
                    val count = allEntries.count { it.status == status }
                    if (count > 0 || selectedStatus == status) {
                        val isSelected = selectedStatus == status
                        FilterChip(
                            selected = isSelected,
                            onClick = { vm.errorLogStatusFilter.value = if (isSelected) null else status },
                            label = { Text("${status.label} ($count)") },
                            colors = chipColors,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("error_log_status_${status.name.lowercase()}")
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Main List / Empty States
        if (allEntries.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = tokens.success,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = "No Errors Recorded",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Fatal crashes and non-fatal runtime errors are automatically captured, cause-classified, and scrubbed of sensitive data on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else if (filteredEntries.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SearchOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "No matching error entries",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Adjust your search or filter chips to inspect other captured records.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                OutlinedButton(
                    onClick = { vm.resetErrorLogFilters() },
                    shape = CircleShape,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("error_log_reset_filters")
                ) {
                    Text("Reset Filters")
                }
            }
        } else {
            LazyColumn(
                state = vm.lazyListStateFor("error_log"),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = bottomInset + 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredEntries, key = { it.id }) { entry ->
                    ErrorLogEntryCard(
                        entry = entry,
                        onClick = { vm.selectedErrorLogEntryId.value = entry.id }
                    )
                }
            }
        }
    }

    selectedEntry?.let { entry ->
        ErrorLogEntryDetailSheet(
            entry = entry,
            onDismiss = { vm.selectedErrorLogEntryId.value = null },
            onUpdateStatus = { newStatus -> vm.updateErrorStatus(entry.id, newStatus) },
            onSaveNotes = { notes -> vm.updateErrorNotes(entry.id, notes) },
            onExportSingle = { exportDialogScope = ExportScope.SINGLE },
            onDelete = { vm.deleteErrorEntry(entry.id) },
            onCopiedNotice = { msg -> vm.snackbarMessage.value = msg }
        )
    }

    exportDialogScope?.let { initialScope ->
        ErrorLogExportDialog(
            allCount = allEntries.size,
            filteredCount = filteredEntries.size,
            hasSingleTarget = selectedEntry != null,
            initialScope = initialScope,
            onDismiss = { exportDialogScope = null },
            onShare = { scope, format, strict ->
                val list = resolveEntriesForScope(scope)
                if (list.isNotEmpty()) {
                    vm.createErrorLogShareIntent(ctx, list, format, strict)
                        .onSuccess { intent ->
                            runCatching { ctx.startActivity(Intent(intent)) }
                                .onFailure { vm.snackbarMessage.value = "No sharing app available" }
                        }
                        .onFailure { vm.snackbarMessage.value = "Unable to prepare share file" }
                }
                exportDialogScope = null
            },
            onSaveFile = { scope, format, strict ->
                val list = resolveEntriesForScope(scope)
                if (list.isNotEmpty()) {
                    pendingSaveRequest = Triple(list, format, strict)
                    saveDocumentLauncher.launch(LogExporter.suggestedFileName(format))
                }
                exportDialogScope = null
            },
            onCopy = { scope, format, strict ->
                val list = resolveEntriesForScope(scope)
                if (list.isNotEmpty()) {
                    val text = vm.formatErrorLogExport(list, format, strict)
                    clipboard.setText(AnnotatedString(text))
                    vm.snackbarMessage.value = "Copied ${list.size} sanitized log entry(s)"
                }
                exportDialogScope = null
            }
        )
    }

    if (clearDialogOpen) {
        ErrorLogClearDialog(
            closedCount = closedCount,
            totalCount = allEntries.size,
            onClearClosed = {
                clearDialogOpen = false
                vm.clearClosedErrorLogs()
            },
            onClearAll = {
                clearDialogOpen = false
                vm.clearErrorLog()
            },
            onDismiss = { clearDialogOpen = false }
        )
    }
}

@Composable
private fun SummaryStatChip(
    label: String,
    value: Int,
    accent: androidx.compose.ui.graphics.Color,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = if (selected) BorderStroke(1.dp, accent.copy(alpha = 0.55f)) else null,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleSmall.merge(TabularMono),
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ErrorLogEntryCard(
    entry: ErrorLogEntry,
    onClick: () -> Unit
) {
    val sevColor = errorSeverityColor(entry.severity)
    val statColor = errorStatusColor(entry.status)
    val timeStr = remember(entry.lastSeenMs) {
        SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date(entry.lastSeenMs))
    }
    val reproCount = entry.autoSteps.size + if (entry.userNotes.isNotBlank()) 1 else 0

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (entry.status.isUnresolved && entry.severity == ErrorSeverity.FATAL) {
                sevColor.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("error_log_card_${entry.id}")
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(sevColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        BadgePill(entry.severity.label.uppercase(), sevColor)
                        BadgePill(entry.likelyCause.label.uppercase(), MaterialTheme.colorScheme.secondary)
                        BadgePill(entry.status.label.uppercase(), statColor)
                        if (entry.occurrenceCount > 1) {
                            BadgePill("×${entry.occurrenceCount}", MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = entry.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${entry.category.name} · v${entry.appVersionName} · ${entry.osVersion}",
                        style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (reproCount > 0) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "$reproCount repro step(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
