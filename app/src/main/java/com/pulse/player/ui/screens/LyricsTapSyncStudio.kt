package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forward5
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay5
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.pulse.player.data.lyrics.Lrc
import com.pulse.player.data.lyrics.LrcLine
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.rememberPulseHaptics

@Composable
internal fun LyricsTapSyncStudio(
    draftLines: List<LrcLine>,
    tapSyncCursor: Int,
    currentPosMs: Long,
    isPlaying: Boolean,
    isSlowSync: Boolean,
    listState: LazyListState,
    primaryAccent: Color,
    secondaryInk: Color,
    pillBg: Color,
    onSelectLine: (Int) -> Unit,
    onClearLineTimestamp: (Int) -> Unit,
    onStepBack: () -> Unit,
    onStampLine: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onTogglePlay: () -> Unit,
    onToggleSlowSync: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    seekStepSeconds: Int = 5,
    onShiftAllMs: (Long) -> Unit = {},
    onNudgeLineMs: (Int, Long) -> Unit = { _, _ -> },
    onSeekToMs: (Long) -> Unit = {},
    onEditLineText: (Int, String) -> Unit = { _, _ -> },
    onAddLineAfter: (Int, String) -> Unit = { _, _ -> },
    onDeleteLine: (Int) -> Unit = {},
    onSortByTimestamp: () -> Unit = {}
) {
    val haptics = rememberPulseHaptics()
    val stampedCount = remember(draftLines) { draftLines.count { it.timeMs >= 0L } }
    val progress = if (draftLines.isEmpty()) 0f else (stampedCount.toFloat() / draftLines.size).coerceIn(0f, 1f)
    var editingLineIndex by remember { mutableStateOf<Int?>(null) }
    var showAddLineDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Tap-to-Sync Studio",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = primaryAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val lineDisplay = if (draftLines.isEmpty()) 0 else (tapSyncCursor + 1).coerceIn(1, draftLines.size)
                Text(
                    text = "Line $lineDisplay/${draftLines.size} · $stampedCount synced",
                    style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                    color = secondaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            TextButton(
                onClick = onCancel,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lyrics_tap_sync_cancel")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = secondaryInk, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Cancel", color = secondaryInk)
            }
            Button(
                onClick = onSave,
                shape = CircleShape,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lyrics_tap_sync_save"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save", fontWeight = FontWeight.Bold)
            }
        }

        // Sync progress bar
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .clip(CircleShape),
            color = primaryAccent,
            trackColor = pillBg
        )

        // Inline playback transport bar & bulk offset nudge for precision stamping
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = pillBg
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onSeekBy(-seekStepSeconds * 1000L)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("lyrics_sync_back_step")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay5,
                            contentDescription = "Back $seekStepSeconds seconds",
                            tint = secondaryInk
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onTogglePlay()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("lyrics_sync_play_pause")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause playback" else "Play track",
                            tint = primaryAccent
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onSeekBy(seekStepSeconds * 1000L)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("lyrics_sync_fwd_step")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forward5,
                            contentDescription = "Forward $seekStepSeconds seconds",
                            tint = secondaryInk
                        )
                    }
                }
            }

            FilterChip(
                selected = isSlowSync,
                onClick = {
                    haptics.tick()
                    onToggleSlowSync()
                },
                label = {
                    Text(
                        text = if (isSlowSync) "0.75x On" else "0.75x Slow",
                        style = MaterialTheme.typography.labelSmall.merge(TabularMono)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.SlowMotionVideo,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = pillBg,
                    labelColor = secondaryInk,
                    iconColor = secondaryInk,
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lyrics_sync_slow_toggle")
            )

            listOf(-500L, -250L, -100L, 100L, 250L, 500L).forEach { delta ->
                val label = if (delta > 0) "+${delta}ms" else "${delta}ms"
                OutlinedButton(
                    onClick = {
                        haptics.tick()
                        onShiftAllMs(delta)
                    },
                    enabled = stampedCount > 0,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("lyrics_sync_shift_${if (delta > 0) "plus" else "minus"}_${kotlin.math.abs(delta)}")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                        color = secondaryInk
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    haptics.tick()
                    showAddLineDialog = true
                },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lyrics_sync_add_line")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = primaryAccent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Line", style = MaterialTheme.typography.labelSmall, color = primaryAccent, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = {
                    haptics.tick()
                    onSortByTimestamp()
                },
                enabled = stampedCount > 1,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lyrics_sync_sort_lines")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, tint = secondaryInk, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Sort", style = MaterialTheme.typography.labelSmall, color = secondaryInk)
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        ) {
            itemsIndexed(
                items = draftLines,
                key = { idx, _ -> idx },
                contentType = { _, _ -> "tap_sync_line" }
            ) { idx, line ->
                val isTarget = idx == tapSyncCursor
                Surface(
                    onClick = { onSelectLine(idx) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isTarget) primaryAccent.copy(alpha = 0.22f) else pillBg.copy(alpha = 0.65f),
                    border = BorderStroke(
                        if (isTarget) 1.5.dp else 1.dp,
                        if (isTarget) primaryAccent else Color.Transparent
                    )
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = {
                                    if (line.timeMs >= 0L) {
                                        haptics.tick()
                                        onSeekToMs(line.timeMs)
                                    } else {
                                        onSelectLine(idx)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (line.timeMs >= 0L) primaryAccent.copy(alpha = 0.14f) else Color.Transparent,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = if (line.timeMs >= 0L) Lrc.formatTimestamp(line.timeMs) else "[--:--.--]",
                                        style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                        color = if (line.timeMs >= 0L) primaryAccent else secondaryInk.copy(alpha = 0.6f),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = line.text,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isTarget) FontWeight.Bold else FontWeight.Normal,
                                color = if (isTarget) primaryAccent else secondaryInk,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (line.timeMs >= 0L && !isTarget) {
                                IconButton(
                                    onClick = { onClearLineTimestamp(idx) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("lyrics_sync_clear_line_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = "Clear line timestamp",
                                        tint = secondaryInk.copy(alpha = 0.72f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (isTarget) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(start = 10.dp, end = 8.dp, bottom = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (line.timeMs >= 0L) {
                                    OutlinedButton(
                                        onClick = {
                                            haptics.tick()
                                            onNudgeLineMs(idx, -100L)
                                        },
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("lyrics_sync_nudge_minus_100_$idx")
                                    ) {
                                        Text("-100ms", style = MaterialTheme.typography.labelSmall.merge(TabularMono), color = primaryAccent)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            haptics.tick()
                                            onNudgeLineMs(idx, 100L)
                                        },
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("lyrics_sync_nudge_plus_100_$idx")
                                    ) {
                                        Text("+100ms", style = MaterialTheme.typography.labelSmall.merge(TabularMono), color = primaryAccent)
                                    }
                                    IconButton(
                                        onClick = { onClearLineTimestamp(idx) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("lyrics_sync_clear_line_$idx")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RestartAlt,
                                            contentDescription = "Clear line timestamp",
                                            tint = secondaryInk.copy(alpha = 0.8f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        haptics.tick()
                                        editingLineIndex = idx
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("lyrics_sync_edit_line_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit line text",
                                        tint = primaryAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics.tick()
                                        onDeleteLine(idx)
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("lyrics_sync_delete_line_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete line",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onStepBack,
                enabled = tapSyncCursor > 0,
                shape = CircleShape,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lyrics_tap_sync_undo")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Previous line", tint = secondaryInk)
                Spacer(Modifier.width(4.dp))
                Text("Back", color = secondaryInk)
            }
            Button(
                onClick = {
                    haptics.confirm()
                    onStampLine()
                },
                enabled = tapSyncCursor in draftLines.indices,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("lyrics_tap_sync_stamp"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Stamp (${formatTime(currentPosMs)})",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge.merge(TabularMono)
                )
            }
        }
    }

    val targetEditIdx = editingLineIndex
    if (targetEditIdx != null && targetEditIdx in draftLines.indices) {
        LyricLineTextDialog(
            title = "Edit Lyric Line",
            initialText = draftLines[targetEditIdx].text,
            confirmLabel = "Update",
            onDismiss = { editingLineIndex = null },
            onConfirm = { newText ->
                onEditLineText(targetEditIdx, newText)
                editingLineIndex = null
            }
        )
    }

    if (showAddLineDialog) {
        LyricLineTextDialog(
            title = "Add Lyric Line",
            initialText = "",
            confirmLabel = "Insert",
            onDismiss = { showAddLineDialog = false },
            onConfirm = { newText ->
                onAddLineAfter(tapSyncCursor, newText)
                showAddLineDialog = false
            }
        )
    }
}

@Composable
private fun LyricLineTextDialog(
    title: String,
    initialText: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember(initialText) { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                placeholder = { Text("Enter lyric verse…") },
                singleLine = false,
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lyric_line_text_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(value.trim()) },
                enabled = value.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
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
internal fun PastePlainLyricsDialog(
    onDismiss: () -> Unit,
    onStartSync: (List<LrcLine>) -> Unit
) {
    var rawText by remember { mutableStateOf("") }
    val parsedLines = remember(rawText) {
        rawText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { LrcLine(timeMs = -1L, text = it) }
            .toList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Paste Plain Lyrics",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Paste lyrics one line per verse to timestamp them offline in Tap-to-Sync Studio.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    placeholder = { Text("Line 1…\nLine 2…\nLine 3…") },
                    minLines = 6,
                    maxLines = 10,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("paste_lyrics_input")
                )
                if (parsedLines.isNotEmpty()) {
                    Text(
                        text = "${parsedLines.size} lines ready to sync",
                        style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onStartSync(parsedLines) },
                enabled = parsedLines.isNotEmpty(),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("paste_lyrics_start_sync_button")
            ) {
                Text("Start Tap Sync", fontWeight = FontWeight.Bold)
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
