package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.pulse.player.data.db.SavedQueueEntity
import com.pulse.player.playback.Track
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.components.PlayingBars
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.theme.TabularMono
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun SavedQueuesStrip(
    savedQueues: List<SavedQueueEntity>,
    onRestore: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        savedQueues.take(5).forEach { sq ->
            Surface(
                onClick = { onRestore(sq.id) },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(sq.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Track #${sq.currentIndex + 1} · ${formatTime(sq.positionMs)}", style = MaterialTheme.typography.labelSmall.merge(TabularMono), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDelete(sq.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, "Delete saved queue ${sq.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
internal fun QueueTrackRow(
    track: Track,
    index: Int,
    currentQueueIndex: Int,
    maxIndex: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    rowStepPx: Float,
    onSkipTo: () -> Unit,
    onMove: (Int, Int) -> Unit,
    onMoveToNext: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onSwipeThresholdHaptic: () -> Unit
) {
    val currentIndex by rememberUpdatedState(index)
    val latestMaxIndex by rememberUpdatedState(maxIndex)
    var swipeX by remember(track.id, index) { mutableFloatStateOf(0f) }
    var dragYAcc by remember(track.id) { mutableFloatStateOf(0f) }
    var swipeTriggered by remember(track.id, index) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(12.dp))
    ) {
        if (abs(swipeX) > 12f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 16.dp),
                contentAlignment = if (swipeX > 0) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                    Text("Remove", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .offset { IntOffset(swipeX.roundToInt(), 0) }
                .background(if (isCurrent) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                .then(
                    if (isCurrent) Modifier.border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)), RoundedCornerShape(12.dp))
                    else Modifier
                )
                .pointerInput(track.id, index) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (abs(swipeX) > 130f) onRemove(currentIndex)
                            swipeX = 0f
                            swipeTriggered = false
                        },
                        onDragCancel = {
                            swipeX = 0f
                            swipeTriggered = false
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            swipeX = (swipeX + dragAmount).coerceIn(-240f, 240f)
                            if (!swipeTriggered && abs(swipeX) > 130f) {
                                swipeTriggered = true
                                onSwipeThresholdHaptic()
                            } else if (swipeTriggered && abs(swipeX) <= 130f) {
                                swipeTriggered = false
                            }
                        }
                    )
                }
                .clickable(onClick = onSkipTo)
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .pointerInput(track.id) {
                        detectVerticalDragGestures(
                            onDragStart = { dragYAcc = 0f },
                            onDragEnd = { dragYAcc = 0f },
                            onDragCancel = { dragYAcc = 0f },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                dragYAcc += dragAmount
                                if (dragYAcc >= rowStepPx && currentIndex < latestMaxIndex) {
                                    dragYAcc -= rowStepPx
                                    onMove(currentIndex, currentIndex + 1)
                                } else if (dragYAcc <= -rowStepPx && currentIndex > 0) {
                                    dragYAcc += rowStepPx
                                    onMove(currentIndex, currentIndex - 1)
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.DragHandle, "Drag to reorder", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f), modifier = Modifier.size(18.dp))
            }
            Box {
                Artwork(track.uri, 44.dp, radius = 8.dp, px = 128)
                if (isCurrent) {
                    Box(Modifier.matchParentSize().background(Color.Black.copy(0.45f), RoundedCornerShape(8.dp)), Alignment.Center) {
                        PlayingBars(active = isPlaying)
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    track.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                val subtitle = if (track.durationMs > 0L) {
                    "${track.artist} · ${formatTime(track.durationMs)}"
                } else {
                    track.artist
                }
                Text(
                    subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!isCurrent && index > currentQueueIndex + 1) {
                IconButton(onClick = { onMoveToNext(index) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.VerticalAlignTop, "Move to Play Next", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
            } else if (index > 0) {
                IconButton(onClick = { onMove(index, index - 1) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.ArrowUpward, "Move up", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
            if (index < maxIndex) {
                IconButton(onClick = { onMove(index, index + 1) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.ArrowDownward, "Move down", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
            IconButton(onClick = { onRemove(index) }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Close, "Remove from queue", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun QueueNamePromptDialog(
    title: String,
    label: String,
    initialValue: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(title) },
        text = { OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { Button(onClick = { onConfirm(value) }, enabled = value.isNotBlank(), modifier = Modifier.heightIn(min = 48.dp)) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } }
    )
}
