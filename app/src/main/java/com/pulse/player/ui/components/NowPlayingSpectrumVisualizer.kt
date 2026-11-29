package com.pulse.player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.playback.SpectrumBus
import com.pulse.player.playback.SpectrumEnergyMath
import com.pulse.player.ui.theme.LocalReducedMotion

@Composable
fun NowPlayingSpectrumVisualizer(
    isPlaying: Boolean,
    enabled: Boolean,
    onToggleEnabled: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val activeSampling = enabled && isPlaying && !reducedMotion

    DisposableEffect(activeSampling) {
        if (activeSampling) {
            SpectrumBus.registerObserver()
        }
        onDispose {
            if (activeSampling) {
                SpectrumBus.unregisterObserver()
            }
        }
    }

    val liveBands by SpectrumBus.bands.collectAsStateWithLifecycle()
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f))
            .clickable(onClick = onToggleEnabled)
            .semantics {
                contentDescription = if (enabled) {
                    "Live audio spectrum visualizer active. Tap to collapse."
                } else {
                    "Live audio spectrum visualizer paused. Tap to show."
                }
            }
            .testTag("now_playing_spectrum_visualizer")
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        if (!enabled) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Tap to show live spectrum",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
            ) {
                val count = SpectrumEnergyMath.BAND_COUNT
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.56f).coerceAtLeast(2f)
                val barBrush = Brush.verticalGradient(
                    colors = listOf(tertiaryColor, primaryColor)
                )
                for (i in 0 until count) {
                    val raw = when {
                        reducedMotion -> if (isPlaying) 0.35f + (i % 4) * 0.1f else 0.14f
                        !isPlaying -> 0.10f
                        i < liveBands.size -> liveBands[i].coerceAtLeast(0.10f)
                        else -> 0.10f
                    }
                    val barHeight = (size.height * raw).coerceIn(4f, size.height)
                    val left = i * slotWidth + (slotWidth - barWidth) / 2f
                    val top = size.height - barHeight
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                    drawRoundRect(
                        brush = barBrush,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }
            }
        }
    }
}
