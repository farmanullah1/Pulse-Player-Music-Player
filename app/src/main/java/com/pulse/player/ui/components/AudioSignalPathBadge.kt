package com.pulse.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.player.playback.Track
import com.pulse.player.ui.theme.TabularMono

/**
 * Audio Signal Path & Quality Inspector adapted from Namida.
 * Shows detected codec/container format, lossless tier, and active DSP pipeline state.
 */
@Composable
fun AudioSignalPathBadge(
    track: Track?,
    modifier: Modifier = Modifier,
    eqActive: Boolean = false
) {
    if (track == null) return
    var showDetails by remember { mutableStateOf(false) }
    val rawName = track.dataPath.ifBlank { track.uri }
    val displayName = rawName.substringAfterLast('/').substringBefore('?').ifBlank { track.title }

    val mimeLower = track.mimeType?.lowercase().orEmpty()
    val format = track.codec.trim().uppercase().takeIf { it.isNotBlank() } ?: when {
        "flac" in mimeLower || displayName.endsWith(".flac", ignoreCase = true) -> "FLAC"
        "wav" in mimeLower || "x-wav" in mimeLower || displayName.endsWith(".wav", ignoreCase = true) -> "WAV"
        "alac" in mimeLower || displayName.endsWith(".alac", ignoreCase = true) -> "ALAC"
        "opus" in mimeLower || displayName.endsWith(".opus", ignoreCase = true) -> "OPUS"
        "ogg" in mimeLower || "vorbis" in mimeLower || displayName.endsWith(".ogg", ignoreCase = true) -> "OGG"
        "mp4" in mimeLower || "aac" in mimeLower || displayName.endsWith(".m4a", ignoreCase = true) || displayName.endsWith(".aac", ignoreCase = true) -> "AAC"
        "mpeg" in mimeLower || "mp3" in mimeLower || displayName.endsWith(".mp3", ignoreCase = true) -> "MP3"
        else -> "AUDIO"
    }

    val isLossless = format in setOf("FLAC", "WAV", "ALAC", "AIFF", "DSD")
    val qualityTier = if (isLossless) "Lossless" else "Compressed"

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
            .clickable { showDetails = true }
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Headphones,
                contentDescription = "Inspect audio signal path",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "$format · $qualityTier",
                style = MaterialTheme.typography.labelSmall.merge(TabularMono).copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
            )
        }
    }

    if (showDetails) {
        AlertDialog(
            onDismissRequest = { showDetails = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Audio Signal Path", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SignalPathStep("1. Source File", "$displayName ($format • $qualityTier)")
                    SignalPathStep("2. Decoder Engine", "Media3 ExoPlayer (Hardware Accelerated AudioTrack)")
                    SignalPathStep("3. Sound Processing", if (eqActive) "Equalizer & Audio Effects Active" else "Direct Passthrough (Unaltered)")
                    SignalPathStep("4. Audio Output Sink", "Android AudioHAL -> Connected Output")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showDetails = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }
}

@Composable
private fun SignalPathStep(title: String, detail: String) {
    Column {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

