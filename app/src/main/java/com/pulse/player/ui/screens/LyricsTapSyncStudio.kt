package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulse.player.data.lyrics.Lrc
import com.pulse.player.data.lyrics.LrcLine
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.theme.Pulse
import com.pulse.player.ui.theme.TabularMono

@Composable
internal fun LyricsTapSyncStudio(
    draftLines: List<LrcLine>,
    tapSyncCursor: Int,
    currentPosMs: Long,
    listState: LazyListState,
    primaryAccent: Color,
    secondaryInk: Color,
    pillBg: Color,
    onSelectLine: (Int) -> Unit,
    onStepBack: () -> Unit,
    onStampLine: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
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
                    text = "Line $lineDisplay of ${draftLines.size}",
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
                Icon(Icons.Rounded.Close, null, tint = secondaryInk, modifier = Modifier.size(16.dp))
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
                    containerColor = Pulse.Mint,
                    contentColor = Color.Black
                )
            ) {
                Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Sync", fontWeight = FontWeight.Bold)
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
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                Text("Step Back", color = secondaryInk)
            }
            Button(
                onClick = onStampLine,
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
                Icon(Icons.Rounded.TouchApp, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Stamp Line (${formatTime(currentPosMs)})",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge.merge(TabularMono)
                )
            }
        }
    }
}
