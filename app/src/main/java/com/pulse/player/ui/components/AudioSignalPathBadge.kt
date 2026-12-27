package com.pulse.player.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.player.playback.AudioFx
import com.pulse.player.playback.AudioOutputDevice
import com.pulse.player.playback.PlaybackUiState
import com.pulse.player.playback.Track
import com.pulse.player.ui.theme.TabularMono

/**
 * Live Audio Signal Path & Quality Inspector.
 * Tapping the badge opens a full bottom sheet inspecting source format,
 * ReplayGain normalization, DSP effects, tempo/pitch, and audio output route.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioSignalPathBadge(
    track: Track?,
    modifier: Modifier = Modifier,
    eqActive: Boolean = false,
    playbackState: PlaybackUiState? = null,
    outputDevice: AudioOutputDevice? = null,
    onOpenEqualizer: (() -> Unit)? = null,
    onOpenAudioControls: (() -> Unit)? = null,
    onOpenOutputRoute: (() -> Unit)? = null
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
            .background(
                if (isLossless) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
            )
            .clickable { showDetails = true }
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("audio_signal_path_badge")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isLossless) Icons.Rounded.HighQuality else Icons.Rounded.Headphones,
                contentDescription = "Inspect live audio signal path",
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
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
            )
        }
    }

    if (showDetails) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val rgDb = playbackState?.appliedReplayGainDb ?: track.replayGainTrackDb
        val speed = playbackState?.speed ?: 1f
        val pitchSt = playbackState?.pitchSemitones ?: 0f
        val abActive = playbackState?.let { it.abLoopStartMs != null || it.abLoopEndMs != null } == true
        val monoOn = AudioFx.monoMode
        val limiterOn = AudioFx.limiterEnabled
        val balance = AudioFx.channelBalance
        val routeLabel = outputDevice?.name?.takeIf { it.isNotBlank() } ?: "Connected Audio Output"

        val dspParts = buildList {
            if (eqActive) add("Equalizer Active") else add("EQ Bypassed")
            if (monoOn) add("Mono Downmix")
            if (kotlin.math.abs(balance) > 0.02f) {
                val side = if (balance < 0f) "L" else "R"
                add("Balance ${(kotlin.math.abs(balance) * 100).toInt()}% $side")
            }
            if (limiterOn) add("Limiter On")
        }.joinToString(" · ")

        val timingParts = buildList {
            add("Speed %.2fx".format(speed))
            if (pitchSt != 0f) add("Pitch %+.1f st".format(pitchSt))
            if (abActive) add("A–B Loop Active")
        }.joinToString(" · ")

        ModalBottomSheet(
            onDismissRequest = { showDetails = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
                    .testTag("audio_signal_path_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Live Audio Signal Path",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$format · $qualityTier${if (track.durationMs > 0) " · ${formatTime(track.durationMs)}" else ""}",
                            style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SignalPathNodeCard(
                    icon = Icons.Rounded.HighQuality,
                    step = "1 · Source File",
                    headline = displayName,
                    detail = buildString {
                        append(format)
                        append(" ($qualityTier)")
                        track.mimeType?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                        if (track.folder.isNotBlank()) append("\nFolder: ${track.folder}")
                    }
                )

                SignalPathNodeCard(
                    icon = Icons.Rounded.Tune,
                    step = "2 · Normalization & Timing",
                    headline = if (rgDb != 0f) "ReplayGain %+.2f dB".format(rgDb) else "Unity Gain (0.00 dB)",
                    detail = timingParts
                )

                SignalPathNodeCard(
                    icon = Icons.Rounded.Equalizer,
                    step = "3 · DSP & Effects Stage",
                    headline = if (eqActive) "Processed Audio Pipeline" else "Clean Passthrough",
                    detail = "$dspParts\nAudio Session #${AudioFx.sessionId}"
                )

                SignalPathNodeCard(
                    icon = Icons.Rounded.Speaker,
                    step = "4 · Output Sink",
                    headline = routeLabel,
                    detail = "Media3 ExoPlayer → Android AudioHAL"
                )

                if (onOpenEqualizer != null || onOpenAudioControls != null || onOpenOutputRoute != null) {
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onOpenEqualizer != null) {
                            Button(
                                onClick = {
                                    showDetails = false
                                    onOpenEqualizer()
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("signal_path_open_eq")
                            ) {
                                Icon(Icons.Rounded.Equalizer, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("EQ", fontWeight = FontWeight.Bold)
                            }
                        }
                        if (onOpenAudioControls != null) {
                            OutlinedButton(
                                onClick = {
                                    showDetails = false
                                    onOpenAudioControls()
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("signal_path_open_audio")
                            ) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Speed")
                            }
                        }
                        if (onOpenOutputRoute != null) {
                            OutlinedButton(
                                onClick = {
                                    showDetails = false
                                    onOpenOutputRoute()
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("signal_path_open_output")
                            ) {
                                Icon(Icons.Rounded.Headphones, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Output")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SignalPathNodeCard(
    icon: ImageVector,
    step: String,
    headline: String,
    detail: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = step,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleSmall.merge(TabularMono),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
