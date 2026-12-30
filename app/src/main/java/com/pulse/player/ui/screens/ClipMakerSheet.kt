package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.playback.Track
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.ClipRangeMath
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlin.math.abs
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClipMakerSheet(
    track: Track,
    vm: MainViewModel,
    onDismiss: () -> Unit
) {
    val haptics = rememberPulseHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val durationMs = track.durationMs.coerceAtLeast(ClipRangeMath.MIN_CLIP_MS * 2)
    val bookmarks by vm.bookmarksFor(track.id).collectAsStateWithLifecycle(initialValue = emptyList())
    val savedClips = remember(bookmarks) {
        bookmarks.mapNotNull { b ->
            ClipRangeMath.decodeLabel(b.label)?.let { parsed -> b.id to parsed }
        }
    }

    val initialPair = remember(track.id, durationMs) {
        val ps = vm.player.state.value
        if (ps.mediaId == track.id && ps.abLoopStartMs != null && ps.abLoopEndMs != null) {
            ClipRangeMath.clampRange(ps.abLoopStartMs, ps.abLoopEndMs, durationMs)
        } else {
            ClipRangeMath.clampRange((durationMs * 0.2).toLong(), (durationMs * 0.45).toLong(), durationMs)
        }
    }
    var startMs by remember(track.id) { mutableStateOf(initialPair.first) }
    var endMs by remember(track.id) { mutableStateOf(initialPair.second) }
    var clipTitle by remember { mutableStateOf("") }

    val primary = MaterialTheme.colorScheme.primary
    val inactiveBar = MaterialTheme.colorScheme.surfaceContainerHighest

    val bars = remember(track.id) {
        val seed = abs(track.id.hashCode()).coerceAtLeast(1)
        List(44) { idx ->
            val v = abs(sin((idx + seed % 13) * 0.47) * 0.68 + sin(idx * 0.19) * 0.32)
            v.toFloat().coerceIn(0.22f, 0.96f)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = primary)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Waveform Hook & Clip Maker",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("clip_maker_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close clip maker")
                }
            }

            // Visual Waveform Highlight Canvas
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val startFrac = startMs.toFloat() / durationMs.toFloat()
                    val endFrac = endMs.toFloat() / durationMs.toFloat()
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .testTag("clip_maker_waveform_canvas")
                    ) {
                        val barCount = bars.size
                        val slotW = size.width / barCount
                        val barW = (slotW * 0.58f).coerceAtLeast(3f)
                        bars.forEachIndexed { idx, amp ->
                            val frac = idx.toFloat() / (barCount - 1).toFloat()
                            val inside = frac in startFrac..endFrac
                            val h = size.height * amp
                            val x = idx * slotW + (slotW - barW) / 2f
                            val y = (size.height - h) / 2f
                            drawRoundRect(
                                color = if (inside) primary else inactiveBar,
                                topLeft = Offset(x, y),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                            )
                        }
                    }

                    RangeSlider(
                        value = startFrac..endFrac,
                        onValueChange = { range ->
                            val s = (range.start * durationMs).toLong()
                            val e = (range.endInclusive * durationMs).toLong()
                            val clamped = ClipRangeMath.clampRange(s, e, durationMs)
                            startMs = clamped.first
                            endMs = clamped.second
                        },
                        modifier = Modifier.testTag("clip_maker_range_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "A: ${formatTime(startMs)}",
                            style = MaterialTheme.typography.labelLarge.merge(TabularMono),
                            fontWeight = FontWeight.Bold,
                            color = primary
                        )
                        Text(
                            text = "Clip: ${formatTime(endMs - startMs)}",
                            style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "B: ${formatTime(endMs)}",
                            style = MaterialTheme.typography.labelLarge.merge(TabularMono),
                            fontWeight = FontWeight.Bold,
                            color = primary
                        )
                    }
                }
            }

            // Precision ±1s Nudgers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NudgeChip("A -1s") {
                    val p = ClipRangeMath.nudgeStart(startMs, endMs, -1_000L, durationMs)
                    startMs = p.first; endMs = p.second
                }
                NudgeChip("A +1s") {
                    val p = ClipRangeMath.nudgeStart(startMs, endMs, 1_000L, durationMs)
                    startMs = p.first; endMs = p.second
                }
                Spacer(Modifier.weight(1f))
                NudgeChip("B -1s") {
                    val p = ClipRangeMath.nudgeEnd(startMs, endMs, -1_000L, durationMs)
                    startMs = p.first; endMs = p.second
                }
                NudgeChip("B +1s") {
                    val p = ClipRangeMath.nudgeEnd(startMs, endMs, 1_000L, durationMs)
                    startMs = p.first; endMs = p.second
                }
            }

            OutlinedTextField(
                value = clipTitle,
                onValueChange = { clipTitle = it },
                placeholder = { Text("Name this hook (e.g., Guitar Solo, Chorus)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clip_maker_title_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        haptics.confirm()
                        if (vm.player.state.value.mediaId != track.id) {
                            vm.playQueue(listOf(track), 0)
                        }
                        vm.player.setAbLoopA(startMs)
                        vm.player.setAbLoopB(endMs)
                        vm.player.seekTo(startMs)
                        vm.snackbarMessage.value = "Looping ${formatTime(startMs)}–${formatTime(endMs)}"
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("clip_maker_loop_button")
                ) {
                    Icon(Icons.Rounded.Loop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Loop Clip", fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    onClick = {
                        haptics.confirm()
                        val encoded = ClipRangeMath.encodeLabel(startMs, endMs, clipTitle)
                        vm.addBookmark(track.id, startMs, encoded)
                        clipTitle = ""
                        vm.snackbarMessage.value = "Saved hook bookmark"
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("clip_maker_save_button")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Hook", fontWeight = FontWeight.Bold)
                }
            }

            if (savedClips.isNotEmpty()) {
                Text(
                    text = "Saved Clips (${savedClips.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                savedClips.forEach { (bmId, clip) ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(clip.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${formatTime(clip.startMs)} → ${formatTime(clip.endMs)}",
                                    style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    startMs = clip.startMs
                                    endMs = clip.endMs
                                    if (vm.player.state.value.mediaId != track.id) {
                                        vm.playQueue(listOf(track), 0)
                                    }
                                    vm.player.setAbLoopA(clip.startMs)
                                    vm.player.setAbLoopB(clip.endMs)
                                    vm.player.seekTo(clip.startMs)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Loop saved clip", tint = primary)
                            }
                            IconButton(
                                onClick = { vm.deleteBookmark(bmId) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete saved clip", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun NudgeChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.merge(TabularMono),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
        )
    }
}
