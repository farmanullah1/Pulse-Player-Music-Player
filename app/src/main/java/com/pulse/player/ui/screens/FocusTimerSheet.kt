package com.pulse.player.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.playback.FocusPhase
import com.pulse.player.playback.FocusPreset
import com.pulse.player.playback.FocusTimerEngine
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusTimerSheet(vm: MainViewModel) {
    val st by FocusTimerEngine.state.collectAsStateWithLifecycle()
    val reducedMotion = LocalReducedMotion.current
    val haptics = rememberPulseHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val phaseColor by animateColorAsState(
        targetValue = when (st.phase) {
            FocusPhase.FOCUS -> MaterialTheme.colorScheme.primary
            FocusPhase.SHORT_BREAK -> MaterialTheme.colorScheme.tertiary
            FocusPhase.LONG_BREAK -> MaterialTheme.colorScheme.secondary
        },
        animationSpec = tween(if (reducedMotion) 0 else 280),
        label = "focus_phase_color"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = st.progress,
        animationSpec = tween(if (reducedMotion) 0 else 420),
        label = "focus_ring_progress"
    )

    ModalBottomSheet(
        onDismissRequest = vm::closeFocusTimer,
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
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = phaseColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Focus & Pomodoro Timer",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${st.completedFocusSessions} completed today · offline synthesized chimes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = vm::closeFocusTimer,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("focus_timer_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close focus timer")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                FocusPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = st.preset == preset,
                        onClick = {
                            haptics.tick()
                            FocusTimerEngine.selectPreset(preset)
                        },
                        label = { Text(preset.label, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = phaseColor.copy(alpha = 0.2f),
                            selectedLabelColor = phaseColor
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("focus_preset_${preset.id}")
                    )
                }
            }

            Box(
                modifier = Modifier.size(216.dp),
                contentAlignment = Alignment.Center
            ) {
                val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                Canvas(modifier = Modifier.matchParentSize()) {
                    val stroke = 14.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val topLeft = Offset(inset, inset)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = phaseColor,
                        startAngle = -90f,
                        sweepAngle = (animatedProgress * 360f).coerceAtLeast(2f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = st.phase.label.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = phaseColor
                    )
                    Text(
                        text = st.formattedTime,
                        style = MaterialTheme.typography.displayMedium.merge(TabularMono),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("focus_timer_countdown")
                    )
                    Text(
                        text = st.lastCompletedLabel ?: st.phase.badge,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        haptics.tick()
                        FocusTimerEngine.resetPhase()
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("focus_timer_reset_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset current phase")
                }

                Button(
                    onClick = {
                        haptics.confirm()
                        FocusTimerEngine.toggleRunning()
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .heightIn(min = 56.dp)
                        .testTag("focus_timer_toggle_button")
                ) {
                    Icon(
                        imageVector = if (st.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (st.isRunning) "Pause" else "Start",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                FilledTonalIconButton(
                    onClick = {
                        haptics.tick()
                        FocusTimerEngine.skipPhase()
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("focus_timer_skip_button")
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Skip to next phase")
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FocusOptionRow(
                        title = "Auto-pause music on breaks",
                        subtitle = "Pauses playback when a break starts, resumes for focus",
                        checked = st.autoPauseOnBreak,
                        testTag = "focus_auto_pause_switch",
                        onCheckedChange = FocusTimerEngine::setAutoPauseOnBreak
                    )
                    FocusOptionRow(
                        title = "Gentle transition chime",
                        subtitle = "Offline synthesized two-note bell at phase end",
                        checked = st.chimeEnabled,
                        testTag = "focus_chime_switch",
                        onCheckedChange = FocusTimerEngine::setChimeEnabled
                    )
                    FocusOptionRow(
                        title = "Pair Focus brown noise",
                        subtitle = "Auto-blends warm noise while focus timer runs",
                        checked = st.pairFocusSoundscape,
                        testTag = "focus_soundscape_switch",
                        onCheckedChange = FocusTimerEngine::setPairFocusSoundscape
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                haptics.tick()
                                FocusTimerEngine.previewChime()
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("focus_preview_chime_button")
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Preview chime")
                        }
                        TextButton(
                            onClick = {
                                vm.closeFocusTimer()
                                vm.openAmbientMixer()
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Spa, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Soundscapes")
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun FocusOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
