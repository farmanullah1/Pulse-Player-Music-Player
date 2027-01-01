package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulse.player.library.SmartFlowPlanner
import com.pulse.player.playback.Track
import com.pulse.player.ui.theme.TabularMono

@Composable
internal fun QueueTransitionLabCard(
    currentTrack: Track,
    nextTrack: Track,
    crossfadeSeconds: Int,
    equalPower: Boolean,
    canSmartFlow: Boolean,
    onApplySmartFlow: () -> Unit
) {
    val compat = remember(currentTrack.id, nextTrack.id, crossfadeSeconds) {
        SmartFlowPlanner.analyzeTransition(currentTrack, nextTrack, crossfadeSeconds)
    }
    val curveSamples = remember(equalPower) {
        SmartFlowPlanner.sampleCrossfadeCurves(equalPower = equalPower, steps = 28)
    }
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)

    val cardSpec = com.pulse.player.ui.components.pulseCardStyleSpec()
    Surface(
        shape = MaterialTheme.shapes.large,
        color = cardSpec.containerColor,
        border = cardSpec.border,
        tonalElevation = cardSpec.elevation,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .testTag("queue_transition_lab_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "DJ Transition · ${compat.label} (${compat.score}%)",
                        style = MaterialTheme.typography.labelLarge.merge(TabularMono),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${currentTrack.title} → ${nextTrack.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (canSmartFlow) {
                    FilledTonalButton(
                        onClick = onApplySmartFlow,
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = primary.copy(alpha = 0.16f),
                            contentColor = primary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("queue_smart_flow_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Smart Flow", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .testTag("queue_transition_curve_canvas")
            ) {
                val padX = 6.dp.toPx()
                val padY = 6.dp.toPx()
                val w = (size.width - padX * 2).coerceAtLeast(1f)
                val h = (size.height - padY * 2).coerceAtLeast(1f)

                // Mid baseline guide
                drawLine(
                    color = gridColor,
                    start = Offset(padX, padY + h * 0.5f),
                    end = Offset(padX + w, padY + h * 0.5f),
                    strokeWidth = 1.dp.toPx()
                )

                val outPath = Path()
                val inPath = Path()
                curveSamples.forEachIndexed { idx, s ->
                    val x = padX + s.progress * w
                    val yOut = padY + (1f - s.outgoingGain) * h
                    val yIn = padY + (1f - s.incomingGain) * h
                    if (idx == 0) {
                        outPath.moveTo(x, yOut)
                        inPath.moveTo(x, yIn)
                    } else {
                        outPath.lineTo(x, yOut)
                        inPath.lineTo(x, yIn)
                    }
                }
                drawPath(
                    path = outPath,
                    color = tertiary,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = inPath,
                    color = primary,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                compat.badges.forEach { badge ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = if (equalPower) "Equal-Power curve" else "Linear curve",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
