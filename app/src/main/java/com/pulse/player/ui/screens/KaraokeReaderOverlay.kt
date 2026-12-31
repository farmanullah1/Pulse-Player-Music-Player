package com.pulse.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.lyrics.Lrc
import com.pulse.player.data.lyrics.LrcExporter
import com.pulse.player.data.lyrics.LrcLine
import com.pulse.player.playback.SpectrumBus
import com.pulse.player.ui.theme.LocalPowerSaveMode
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlin.math.abs

@Composable
fun KaraokeReaderOverlay(
    vm: MainViewModel,
    lines: List<LrcLine>,
    title: String,
    artist: String,
    album: String,
    lrcOffsetMs: Long,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val ctx = LocalContext.current
    val haptics = rememberPulseHaptics()
    val powerSave = LocalPowerSaveMode.current
    val reducedMotion = LocalReducedMotion.current
    val posMs by vm.player.position.collectAsStateWithLifecycle()
    val ps by vm.player.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    val prefBeatGlow = com.pulse.player.ui.theme.LocalTypographyComfort.current.lyricsBeatGlow
    var fontScale by remember { mutableFloatStateOf(1.0f) }
    var beatGlowEnabled by remember(prefBeatGlow) { mutableStateOf(prefBeatGlow) }

    // Subscribe to live audio spectrum only while Karaoke Reader is open
    val bands by SpectrumBus.bands.collectAsStateWithLifecycle()
    DisposableEffect(beatGlowEnabled, powerSave) {
        val observing = beatGlowEnabled && !powerSave
        if (observing) SpectrumBus.registerObserver()
        onDispose {
            if (observing) SpectrumBus.unregisterObserver()
        }
    }

    val rawBassEnergy = if (beatGlowEnabled && !powerSave && ps.isPlaying && bands.isNotEmpty()) {
        bands.take(6).average().toFloat().coerceIn(0f, 1f)
    } else 0.14f
    val glowStrength by animateFloatAsState(
        targetValue = rawBassEnergy,
        animationSpec = tween(if (reducedMotion) 0 else 160),
        label = "karaoke_beat_glow"
    )

    val activeIdx = remember(lines, posMs, lrcOffsetMs) {
        val eff = (posMs + lrcOffsetMs).coerceAtLeast(0L)
        if (lines.any { it.timeMs >= 0L }) Lrc.activeIndex(lines, eff) else -1
    }

    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0 && activeIdx < lines.size) {
            val half = (listState.layoutInfo.viewportSize.height / 2).coerceAtLeast(0)
            listState.animateScrollToItem(activeIdx, -(half * 0.55f).toInt())
        }
    }

    val lrcExporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { destUri ->
        if (destUri != null) {
            runCatching {
                val formatted = LrcExporter.formatLrc(
                    lines = lines,
                    title = title,
                    artist = artist,
                    album = album,
                    offsetMs = lrcOffsetMs
                )
                ctx.contentResolver.openOutputStream(destUri)?.bufferedWriter()?.use {
                    it.write(formatted)
                }
            }.onSuccess {
                vm.snackbarMessage.value = "Exported .lrc lyrics file"
            }.onFailure {
                vm.snackbarMessage.value = "Could not export .lrc file"
            }
        }
    }

    val accent = MaterialTheme.colorScheme.primary
    val bgTop = Color(0xFF0A0B10)
    val bgBottom = Color(0xFF141724)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
            .drawBehind {
                if (beatGlowEnabled) {
                    val alpha = (0.14f + glowStrength * 0.34f).coerceIn(0.10f, 0.48f)
                    val radius = size.maxDimension * (0.42f + glowStrength * 0.24f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = alpha), Color.Transparent),
                            center = center,
                            radius = radius
                        )
                    )
                }
            }
            .testTag("karaoke_reader_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar with Export .lrc & Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(start = 6.dp)) {
                    Text(
                        text = title.ifBlank { "Karaoke Reader" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = artist.ifBlank { "Synced Lyrics Stage" },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        haptics.tick()
                        lrcExporter.launch(LrcExporter.suggestedFileName(title))
                    },
                    modifier = Modifier.testTag("karaoke_export_lrc_button")
                ) {
                    Icon(
                        Icons.Rounded.Download,
                        contentDescription = "Export synced lyrics as LRC",
                        tint = accent
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("karaoke_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close karaoke reader", tint = Color.White)
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 96.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                itemsIndexed(lines, key = { idx, l -> "${idx}_${l.timeMs}" }) { idx, line ->
                    val isActive = idx == activeIdx
                    val dist = if (activeIdx >= 0) abs(idx - activeIdx) else 0
                    val scale by animateFloatAsState(
                        targetValue = if (isActive) 1.08f else 0.96f,
                        animationSpec = tween(if (reducedMotion) 0 else 200),
                        label = "karaoke_line_scale"
                    )
                    val color by animateColorAsState(
                        targetValue = when {
                            isActive -> Color.White
                            dist == 1 -> Color.White.copy(alpha = 0.56f)
                            else -> Color.White.copy(alpha = 0.24f)
                        },
                        label = "karaoke_line_color"
                    )
                    val baseSp = if (isActive) 28f else 19f
                    Text(
                        text = line.text,
                        fontSize = (baseSp * fontScale).sp,
                        lineHeight = (baseSp * fontScale * 1.32f).sp,
                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        color = color,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = line.timeMs >= 0L) {
                                haptics.tick()
                                vm.player.seekTo((line.timeMs - lrcOffsetMs).coerceAtLeast(0L))
                            }
                            .padding(vertical = 8.dp, horizontal = 12.dp)
                    )
                }
            }

            // Bottom floating control strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { fontScale = (fontScale - 0.1f).coerceAtLeast(0.8f) },
                            modifier = Modifier.testTag("karaoke_font_dec")
                        ) {
                            Text("A−", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        IconButton(
                            onClick = { fontScale = (fontScale + 0.1f).coerceAtMost(1.4f) },
                            modifier = Modifier.testTag("karaoke_font_inc")
                        ) {
                            Text("A+", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                FilledIconButton(
                    onClick = {
                        haptics.confirm()
                        vm.player.togglePlay()
                    },
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("karaoke_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (ps.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (ps.isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(28.dp)
                    )
                }

                AssistChip(
                    onClick = {
                        haptics.tick()
                        beatGlowEnabled = !beatGlowEnabled
                    },
                    label = { Text(if (beatGlowEnabled) "Glow On" else "Glow Off") },
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp)) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (beatGlowEnabled) accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.12f),
                        labelColor = Color.White,
                        leadingIconContentColor = if (beatGlowEnabled) accent else Color.White.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("karaoke_beat_glow_toggle")
                )
            }
        }
    }
}
