package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.formatClockTime
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepSheet(vm: MainViewModel) {
    val ps by vm.player.state.collectAsStateWithLifecycle()
    val sleepFadeSec by vm.sleepFadeSec.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customMin by remember { mutableFloatStateOf(30f) }
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        labelColor = MaterialTheme.colorScheme.onSurface,
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    )

    ModalBottomSheet(
        onDismissRequest = { vm.closeSleepSheet() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val haptics = rememberPulseHaptics()
            val sleepActive = ps.sleepRemainingMs > 0L || ps.sleepEndOfTrack || ps.sleepRemainingTracks > 0 || ps.sleepEndOfQueue
            Text("Sleep Timer", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            when {
                ps.sleepRemainingMs > 0 -> {
                    val etaClock = remember(ps.sleepRemainingMs / 30_000L) {
                        formatClockTime(System.currentTimeMillis() + ps.sleepRemainingMs)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Timer active: ${formatTime(ps.sleepRemainingMs)} remaining",
                            style = MaterialTheme.typography.bodyMedium.merge(TabularMono),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Stops around $etaClock",
                            style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 10, 15).forEach { extra ->
                            FilterChip(
                                selected = true,
                                onClick = {
                                    haptics.tick()
                                    vm.player.extendSleep(extra)
                                },
                                label = { Text("+${extra}m") },
                                colors = chipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = true,
                                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("sleep_extend_${extra}m")
                            )
                        }
                    }
                }
                ps.sleepEndOfTrack -> {
                    Text("Will stop at the end of this track", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                ps.sleepRemainingTracks > 1 -> {
                    Text(
                        text = "Will stop after ${ps.sleepRemainingTracks} tracks",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                ps.sleepEndOfQueue -> {
                    Text("Will stop at the end of the queue", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(15, 30, 45, 60, 90).forEach { min ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            haptics.tick()
                            vm.player.startSleep(min)
                            vm.closeSleepSheet()
                        },
                        label = { Text("${min}m") },
                        colors = chipColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = false,
                            borderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("sleep_preset_${min}m")
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Fade-out duration",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to "Off", 5 to "5s", 10 to "10s", 20 to "20s").forEach { (sec, label) ->
                        val isSelected = sleepFadeSec == sec
                        FilterChip(
                            selected = isSelected,
                            onClick = { vm.setSleepFadeSec(sec) },
                            label = { Text(label) },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("sleep_fade_${sec}s")
                        )
                    }
                }
                SleepFadeCurvePreview(
                    fadeSeconds = sleepFadeSec,
                    primaryColor = MaterialTheme.colorScheme.primary,
                    surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    outlineColor = MaterialTheme.colorScheme.outlineVariant
                )
            }

            Column {
                val customEtaClock = remember(customMin.toInt()) {
                    formatClockTime(System.currentTimeMillis() + customMin.toInt() * 60_000L)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Custom: ${customMin.toInt()} minutes",
                        style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Stops ~$customEtaClock",
                        style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = customMin,
                    onValueChange = { customMin = it },
                    valueRange = 5f..120f,
                    steps = 22
                )
                Button(
                    onClick = {
                        vm.player.startSleep(customMin.toInt())
                        vm.closeSleepSheet()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                ) {
                    Text("Start Timer (${customMin.toInt()} min)", fontWeight = FontWeight.Bold)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Smart stop",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = ps.sleepEndOfTrack,
                        onClick = {
                            haptics.confirm()
                            vm.player.sleepAtEndOfTrack()
                            vm.closeSleepSheet()
                        },
                        label = { Text("End of Track") },
                        colors = chipColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = ps.sleepEndOfTrack,
                            borderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("sleep_end_of_track")
                    )
                    FilterChip(
                        selected = ps.sleepRemainingTracks == 2,
                        onClick = {
                            haptics.confirm()
                            vm.player.sleepAfterTracks(2)
                            vm.closeSleepSheet()
                        },
                        label = { Text("After 2 Tracks") },
                        colors = chipColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = ps.sleepRemainingTracks == 2,
                            borderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("sleep_after_2_tracks")
                    )
                    FilterChip(
                        selected = ps.sleepRemainingTracks == 3,
                        onClick = {
                            haptics.confirm()
                            vm.player.sleepAfterTracks(3)
                            vm.closeSleepSheet()
                        },
                        label = { Text("After 3 Tracks") },
                        colors = chipColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = ps.sleepRemainingTracks == 3,
                            borderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("sleep_after_3_tracks")
                    )
                    FilterChip(
                        selected = ps.sleepEndOfQueue,
                        onClick = {
                            haptics.confirm()
                            vm.player.sleepAtEndOfQueue()
                            vm.closeSleepSheet()
                        },
                        label = { Text("End of Queue") },
                        colors = chipColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = ps.sleepEndOfQueue,
                            borderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("sleep_end_of_queue")
                    )
                }
            }

            if (sleepActive) {
                Button(
                    onClick = {
                        haptics.confirm()
                        vm.player.cancelSleep()
                        vm.closeSleepSheet()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("sleep_cancel_button"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text("Cancel Timer", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SleepFadeCurvePreview(
    fadeSeconds: Int,
    primaryColor: Color,
    surfaceColor: Color,
    outlineColor: Color
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = surfaceColor.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sleep_fade_curve_preview")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (fadeSeconds <= 0) "Instant pause" else "Gentle ${fadeSeconds}s fade-out",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (fadeSeconds <= 0) "Playback stops immediately when timer ends."
                    else "Volume eases smoothly to silence so you stay relaxed.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth(0.36f)
                    .height(34.dp)
            ) {
                val w = size.width
                val h = size.height
                val topY = 4.dp.toPx()
                val bottomY = h - 3.dp.toPx()
                val strokePath = Path()
                val fillPath = Path()
                if (fadeSeconds <= 0) {
                    val dropX = w * 0.78f
                    strokePath.moveTo(0f, topY)
                    strokePath.lineTo(dropX, topY)
                    strokePath.lineTo(dropX, bottomY)
                    strokePath.lineTo(w, bottomY)
                    fillPath.addPath(strokePath)
                    fillPath.lineTo(w, bottomY)
                    fillPath.lineTo(0f, bottomY)
                    fillPath.close()
                } else {
                    val startFadeX = when {
                        fadeSeconds >= 20 -> w * 0.14f
                        fadeSeconds >= 10 -> w * 0.34f
                        else -> w * 0.56f
                    }
                    strokePath.moveTo(0f, topY)
                    strokePath.lineTo(startFadeX, topY)
                    strokePath.cubicTo(
                        startFadeX + (w - startFadeX) * 0.45f, topY,
                        startFadeX + (w - startFadeX) * 0.55f, bottomY,
                        w, bottomY
                    )
                    fillPath.addPath(strokePath)
                    fillPath.lineTo(w, bottomY)
                    fillPath.lineTo(0f, bottomY)
                    fillPath.close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(primaryColor.copy(alpha = 0.28f), Color.Transparent),
                        startY = topY,
                        endY = bottomY
                    )
                )
                drawPath(
                    path = strokePath,
                    color = primaryColor,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

