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
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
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
    onShiftAllMs: (Long) -> Unit = {}
) {
    val haptics = rememberPulseHaptics()
    val stampedCount = remember(draftLines) { draftLines.count { it.timeMs >= 0L } }
    val progress = if (draftLines.isEmpty()) 0f else (stampedCount.toFloat() / draftLines.size).coerceIn(0f, 1f)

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

            OutlinedButton(
                onClick = {
                    haptics.tick()
                    onShiftAllMs(-250L)
                },
                enabled = stampedCount > 0,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lyrics_sync_shift_minus_250")
            ) {
                Text(
                    text = "-250ms",
                    style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                    color = secondaryInk
                )
            }

            OutlinedButton(
                onClick = {
                    haptics.tick()
                    onShiftAllMs(250L)
                },
                enabled = stampedCount > 0,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lyrics_sync_shift_plus_250")
            ) {
                Text(
                    text = "+250ms",
                    style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                    color = secondaryInk
                )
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (line.timeMs >= 0L) Lrc.formatTimestamp(line.timeMs) else "[--:--.--]",
                            style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                            color = if (line.timeMs >= 0L) primaryAccent else secondaryInk.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isTarget) FontWeight.Bold else FontWeight.Normal,
                            color = if (isTarget) primaryAccent else secondaryInk,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (line.timeMs >= 0L) {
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
