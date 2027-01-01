package com.pulse.player.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.R
import com.pulse.player.playback.ExternalHistoryFormat
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.components.AsyncDrawableBanner
import com.pulse.player.ui.components.ClearHistoryConfirmDialog
import com.pulse.player.ui.components.HistoryImportPreviewDialog
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.ManualPlayDialog
import com.pulse.player.ui.components.PulseTopBar
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.components.glassBorderBrush
import com.pulse.player.ui.components.glassTopSheen
import com.pulse.player.ui.components.subtleFilmGrain
import com.pulse.player.ui.theme.LocalDarkTheme
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.historyDayGroupLabel
import com.pulse.player.ui.util.matchesHistoryEvent
import com.pulse.player.ui.viewmodel.HistoryEventItem
import com.pulse.player.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val HISTORY_TIME_FORMAT = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue() = SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault())
}

@Composable
fun ListeningHistoryScreen(vm: MainViewModel) {
    BackHandler { vm.back() }

    val ctx = LocalContext.current
    val tracks by vm.tracks.collectAsStateWithLifecycle()
    val events by vm.historyEvents.collectAsStateWithLifecycle()
    val totalCount by vm.totalHistoryCount.collectAsStateWithLifecycle()
    val originFilter by vm.historyOriginFilter.collectAsStateWithLifecycle()
    val importPreview by vm.historyImportPreview.collectAsStateWithLifecycle()
    val importingHistory by vm.importingHistory.collectAsStateWithLifecycle()
    val streakDays by vm.streakDays.collectAsStateWithLifecycle()
    val bottomInset = LocalBottomOverlayPadding.current

    var selectedFormat by remember { mutableStateOf(ExternalHistoryFormat.AUTO) }
    var historyQuery by remember { mutableStateOf("") }
    var showManualPlayDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    val filteredEvents = remember(events, historyQuery) {
        if (historyQuery.isBlank()) events
        else events.filter { matchesHistoryEvent(it.title, it.artist, it.originLabel, historyQuery) }
    }
    val groupedEvents = remember(filteredEvents) {
        val nowMs = System.currentTimeMillis()
        val groups = linkedMapOf<String, MutableList<HistoryEventItem>>()
        for (item in filteredEvents) {
            val label = historyDayGroupLabel(item.playedAtMs, nowMs)
            groups.getOrPut(label) { mutableListOf() }.add(item)
        }
        groups.toMap()
    }

    val scrobblePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val fileName = resolveSafDisplayName(ctx, uri)
            vm.inspectHistoryImportUri(uri, fileName, selectedFormat)
        }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        labelColor = MaterialTheme.colorScheme.onSurface,
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    )

    Column(Modifier.fillMaxSize()) {
        PulseTopBar(
            title = "Listening History",
            subtitle = "$totalCount logged play(s)",
            onBack = vm::back,
            actions = {
                IconButton(
                    onClick = { showManualPlayDialog = true },
                    enabled = tracks.isNotEmpty(),
                    modifier = Modifier.size(48.dp).testTag("history_log_manual_button")
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "Log manual play",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = { showClearDialog = true },
                    enabled = totalCount > 0,
                    modifier = Modifier.size(48.dp).testTag("history_clear_button")
                ) {
                    Icon(
                        Icons.Rounded.DeleteSweep,
                        contentDescription = "Clear history",
                        tint = if (totalCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().widthIn(max = 840.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomInset + 20.dp),
                verticalArrangement = Arrangement.spacedBy(com.pulse.player.ui.theme.LocalTypographyComfort.current.spacingScale.sectionGapDp.dp)
            ) {
                item(key = "history_summary_and_import") {
                    HistorySummaryAndImportCard(
                        totalCount = totalCount,
                        visibleCount = events.size,
                        selectedFormat = selectedFormat,
                        importing = importingHistory,
                        canLogManual = tracks.isNotEmpty(),
                        chipColors = chipColors,
                        onSelectFormat = { selectedFormat = it },
                        onImportFile = {
                            scrobblePicker.launch(
                                arrayOf(
                                    "application/json",
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "text/plain",
                                    "*/*"
                                )
                            )
                        },
                        onLogManual = { showManualPlayDialog = true }
                    )
                }

                if (events.isNotEmpty()) {
                    item(key = "history_streak_heatmap") {
                        ListeningStreakHeatmapCard(
                            events = events,
                            streakDays = streakDays
                        )
                    }
                    item(key = "history_on_this_day") {
                        OnThisDayHistoryCard(
                            events = events,
                            onPlayTrack = { trackId -> vm.playTrackById(trackId) }
                        )
                    }
                }

                item(key = "history_origin_filters") {
                    val filters = listOf(
                        null to "All",
                        "LIVE" to "Live",
                        "IMPORTED" to "Imported",
                        "MANUAL" to "Manual",
                        "IMPORT_SPOTIFY" to "Spotify",
                        "IMPORT_LASTFM" to "Last.fm",
                        "IMPORT_LISTENBRAINZ" to "ListenBrainz",
                        "IMPORT_YOUTUBE" to "YouTube"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filters.forEach { (code, label) ->
                            val selected = originFilter == code
                            FilterChip(
                                selected = selected,
                                onClick = { vm.setHistoryOriginFilter(code) },
                                label = { Text(label) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("history_filter_${code ?: "all"}"),
                                colors = chipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                )
                            )
                        }
                    }
                }

                if (events.size > 4 || historyQuery.isNotBlank()) {
                    item(key = "history_search_bar") {
                        OutlinedTextField(
                            value = historyQuery,
                            onValueChange = { historyQuery = it },
                            placeholder = {
                                Text(
                                    text = if (historyQuery.isBlank()) {
                                        "Filter history by song, artist, or source…"
                                    } else {
                                        "${filteredEvents.size} match(es)"
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (historyQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { historyQuery = "" },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear history search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_search_input")
                        )
                    }
                }

                if (filteredEvents.isEmpty()) {
                    item(key = "history_empty_state") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    text = when {
                                        historyQuery.isNotBlank() -> "No matching plays"
                                        originFilter == null -> "No listening history yet"
                                        else -> "No plays in this filter"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (historyQuery.isNotBlank()) {
                                        "Try another song title, artist, or import source."
                                    } else {
                                        "Play songs in Pulse, import a Spotify / Last.fm / ListenBrainz / YouTube Music export, or log a manual play above."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                if (historyQuery.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { historyQuery = "" },
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("history_clear_search_button")
                                    ) {
                                        Text("Clear Search")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    groupedEvents.forEach { (sectionLabel, sectionItems) ->
                        item(key = "history_section_$sectionLabel", contentType = "history_section") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = sectionLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${sectionItems.size} ${if (sectionItems.size == 1) "play" else "plays"}",
                                    style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        items(sectionItems, key = { it.eventId }, contentType = { "history_event" }) { item ->
                            HistoryEventRow(
                                item = item,
                                onPlay = {
                                    if (item.isTrackAvailable) {
                                        vm.playTrackById(item.trackId)
                                    } else {
                                        vm.snackbarMessage.value = "Track is no longer in active library"
                                    }
                                },
                                onDelete = { vm.deleteHistoryEvent(item.eventId) }
                            )
                        }
                    }
                }
            }
        }
    }

    importPreview?.let { preview ->
        HistoryImportPreviewDialog(
            preview = preview,
            importing = importingHistory,
            onConfirm = { vm.applyHistoryImportPreview(preview) },
            onDismiss = vm::dismissHistoryImportPreview
        )
    }

    if (showManualPlayDialog) {
        ManualPlayDialog(
            tracks = tracks,
            onLogPlay = { track, playedAtMs, listenedMs ->
                showManualPlayDialog = false
                vm.logManualPlay(track, playedAtMs, listenedMs)
            },
            onDismiss = { showManualPlayDialog = false }
        )
    }

    if (showClearDialog) {
        ClearHistoryConfirmDialog(
            totalCount = totalCount,
            onClearImported = {
                showClearDialog = false
                vm.deleteImportedHistory()
            },
            onClearAll = {
                showClearDialog = false
                vm.clearAllHistory()
            },
            onDismiss = { showClearDialog = false }
        )
    }
}

@Composable
private fun HistorySummaryAndImportCard(
    totalCount: Int,
    visibleCount: Int,
    selectedFormat: ExternalHistoryFormat,
    importing: Boolean,
    canLogManual: Boolean,
    chipColors: androidx.compose.material3.SelectableChipColors,
    onSelectFormat: (ExternalHistoryFormat) -> Unit,
    onImportFile: () -> Unit,
    onLogManual: () -> Unit
) {
    val isDark = LocalDarkTheme.current
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val primaryColor = MaterialTheme.colorScheme.primary
    val scrimBrush = remember(surfaceColor, primaryColor, isDark) {
        Brush.horizontalGradient(
            colors = listOf(
                surfaceColor.copy(alpha = if (isDark) 0.90f else 0.94f),
                surfaceColor.copy(alpha = if (isDark) 0.68f else 0.80f),
                primaryColor.copy(alpha = if (isDark) 0.14f else 0.08f)
            )
        )
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, glassBorderBrush(accent = primaryColor, accentWeight = 0.32f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .subtleFilmGrain(alpha = 0.07f)
                .glassTopSheen(strength = 0.85f)
        ) {
            AsyncDrawableBanner(
                resId = R.drawable.img_history_hero_1798278983157,
                contentDescription = null,
                alpha = if (isDark) 0.42f else 0.16f,
                targetPx = 768,
                modifier = Modifier.matchParentSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(scrimBrush)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Import External Scrobbles",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Offline file matching against local library tracks · $visibleCount shown of $totalCount total",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExternalHistoryFormat.entries.forEach { fmt ->
                    val selected = selectedFormat == fmt
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFormat(fmt) },
                        label = { Text(fmt.label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = chipColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                    )
                }
            }

            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onImportFile,
                    enabled = !importing,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("history_import_file_button")
                ) {
                    if (importing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(if (importing) "Reading…" else "Import Scrobble File", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onLogManual,
                    enabled = canLogManual && !importing,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("history_log_play_cta")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Log Play", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Text(
                text = "Supports Spotify (endsong / StreamingHistory JSON), Last.fm (CSV / JSON), ListenBrainz (JSON / JSONL), and YouTube Music Takeout.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        }
    }
}

@Composable
private fun HistoryEventRow(
    item: HistoryEventItem,
    onPlay: () -> Unit,
    onDelete: () -> Unit
) {
    val formattedDate = remember(item.playedAtMs) {
        (HISTORY_TIME_FORMAT.get() ?: SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault()))
            .format(Date(item.playedAtMs))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (item.isTrackAvailable) 1f else 0.7f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPlay)
            .testTag("history_row_${item.eventId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Artwork(uri = item.artworkUri, size = 48.dp, radius = 10.dp, px = 128)
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OriginPill(label = item.originLabel, isLive = item.origin == "LIVE")
                    if (!item.isTrackAvailable) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = "Removed",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "$formattedDate · ${formatTime(item.listenedMs)}",
                        style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp).testTag("history_delete_${item.eventId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete listening event",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun OriginPill(label: String, isLive: Boolean) {
    Surface(
        shape = CircleShape,
        color = if (isLive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (isLive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

private fun resolveSafDisplayName(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) {
                val name = cursor.getString(idx)
                if (!name.isNullOrBlank()) return name
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "scrobbles.json"
}
