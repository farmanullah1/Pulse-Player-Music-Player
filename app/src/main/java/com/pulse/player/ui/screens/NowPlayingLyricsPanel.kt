package com.pulse.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.BuildConfig
import com.pulse.player.data.lyrics.Lrc
import com.pulse.player.data.lyrics.LrcLine
import com.pulse.player.data.settings.LyricsAlignment
import com.pulse.player.ui.theme.LocalPowerSaveMode
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel
import com.pulse.player.ui.viewmodel.ResolvedLyrics
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LyricsView(
    vm: MainViewModel,
    mediaId: String?,
    modifier: Modifier = Modifier,
    onDarkSurface: Boolean = false
) {
    val currentTrackFlow = remember(mediaId) { vm.observeTrackById(mediaId) }
    val currentTrack by currentTrackFlow.collectAsStateWithLifecycle(initialValue = null)
    val resolvedFlow = remember(mediaId, currentTrack?.dataPath) {
        vm.observeResolvedLyrics(mediaId, currentTrack?.dataPath)
    }
    val resolved by resolvedFlow.collectAsStateWithLifecycle(initialValue = ResolvedLyrics())
    val lrcLines = resolved.lines
    val listState = rememberLazyListState()
    val currentPosMs by vm.player.position.collectAsStateWithLifecycle()
    val offlineOnlyMode by vm.offlineOnlyMode.collectAsStateWithLifecycle()
    val playbackMeta by remember(vm) {
        vm.player.state.map { it.isPlaying to it.speed }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false to 1f)
    val (isPlaying, currentSpeed) = playbackMeta
    val lyricsTextSize by vm.lyricsTextSize.collectAsStateWithLifecycle()
    val lyricsAlignment by vm.lyricsAlignment.collectAsStateWithLifecycle()
    val lyricsLineSpacing by vm.lyricsLineSpacing.collectAsStateWithLifecycle()
    val lyricsDimLevel by vm.lyricsDimLevel.collectAsStateWithLifecycle()
    val lyricsSoftBlur by vm.lyricsSoftBlur.collectAsStateWithLifecycle()
    val reducedMotion = LocalReducedMotion.current
    val powerSaveMode = LocalPowerSaveMode.current
    val canApplySoftBlur = lyricsSoftBlur && !reducedMotion && !powerSaveMode && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
    val textAlign = when (lyricsAlignment) {
        LyricsAlignment.LEFT -> TextAlign.Start
        LyricsAlignment.CENTER -> TextAlign.Center
        LyricsAlignment.RIGHT -> TextAlign.End
    }
    val boxAlign = when (lyricsAlignment) {
        LyricsAlignment.LEFT -> Alignment.CenterStart
        LyricsAlignment.CENTER -> Alignment.Center
        LyricsAlignment.RIGHT -> Alignment.CenterEnd
    }
    val scope = rememberCoroutineScope()

    val primaryAccent = if (onDarkSurface) Color(0xFFBBD8C8) else MaterialTheme.colorScheme.primary
    val secondaryInk = if (onDarkSurface) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val pillBg = if (onDarkSurface) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh

    val latestLines by rememberUpdatedState(lrcLines)

    val lrcPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val targetId = mediaId
        if (uri != null && !targetId.isNullOrBlank()) {
            vm.importLyrics(targetId, uri)
        }
    }

    val lrcExporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { destUri ->
        if (destUri != null && latestLines.isNotEmpty()) {
            vm.exportLrcToUri(destUri, latestLines)
        }
    }

    var lrcOffsetMs by remember(mediaId) { mutableLongStateOf(0L) }
    var tapSyncActive by remember(mediaId) { mutableStateOf(false) }
    var tapSyncCursor by remember(mediaId) { mutableIntStateOf(0) }
    var showPasteDialog by remember(mediaId) { mutableStateOf(false) }
    var autoScrollPaused by remember(mediaId) { mutableStateOf(false) }
    var speedBeforeSlowSync by remember(mediaId) { mutableFloatStateOf(1f) }
    var slowSyncEnabled by remember(mediaId) { mutableStateOf(false) }
    val draftLines = remember(mediaId) { mutableStateListOf<LrcLine>() }

    // Ensure playback speed is restored if leaving Tap-to-Sync while slow mode is active
    DisposableEffect(tapSyncActive, slowSyncEnabled) {
        onDispose {
            if (slowSyncEnabled) {
                vm.player.setSpeed(speedBeforeSlowSync)
            }
        }
    }

    BackHandler(enabled = tapSyncActive) {
        if (slowSyncEnabled) {
            slowSyncEnabled = false
            vm.player.setSpeed(speedBeforeSlowSync)
        }
        tapSyncActive = false
    }

    val activeIdx = remember(lrcLines, currentPosMs, lrcOffsetMs, tapSyncActive) {
        if (tapSyncActive) return@remember -1
        val effectivePos = (currentPosMs + lrcOffsetMs).coerceAtLeast(0L)
        if (lrcLines.any { it.timeMs >= 0L }) {
            Lrc.activeIndex(lrcLines, effectivePos)
        } else {
            -1
        }
    }

    // Pause auto-scroll when the user manually scrolls away
    LaunchedEffect(listState, tapSyncActive) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { dragging ->
                if (dragging && !tapSyncActive && resolved.isSynced) {
                    autoScrollPaused = true
                }
            }
    }

    // Center the active lyric line when auto-scroll is active
    LaunchedEffect(activeIdx, tapSyncActive, autoScrollPaused) {
        if (!tapSyncActive && !autoScrollPaused && activeIdx >= 0 && !listState.isScrollInProgress) {
            val viewportHalf = (listState.layoutInfo.viewportSize.height / 2).coerceAtLeast(0)
            val centeredOffset = -(viewportHalf * 0.65f).toInt()
            listState.animateScrollToItem(index = activeIdx, scrollOffset = centeredOffset)
        }
    }

    LaunchedEffect(tapSyncCursor, tapSyncActive) {
        if (tapSyncActive && tapSyncCursor in draftLines.indices) {
            val viewportHalf = (listState.layoutInfo.viewportSize.height / 2).coerceAtLeast(0)
            val centeredOffset = -(viewportHalf * 0.55f).toInt()
            listState.animateScrollToItem(index = tapSyncCursor, scrollOffset = centeredOffset)
        }
    }

    val exitTapSync: () -> Unit = {
        if (slowSyncEnabled) {
            slowSyncEnabled = false
            vm.player.setSpeed(speedBeforeSlowSync)
        }
        tapSyncActive = false
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (lrcLines.isEmpty() && !tapSyncActive) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Text("No lyrics found for this track", color = secondaryInk, textAlign = TextAlign.Center)
                Text(
                    "Import an .lrc file or paste plain lyrics to timestamp them offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryInk.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { lrcPicker.launch(arrayOf("*/*", "text/*")) },
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lyrics_import_empty_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = pillBg,
                            contentColor = primaryAccent
                        )
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import .lrc")
                    }
                    Button(
                        onClick = { showPasteDialog = true },
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lyrics_paste_plain_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Paste Lyrics", fontWeight = FontWeight.Bold)
                    }
                    if (BuildConfig.NETWORK_FEATURES_INCLUDED && !offlineOnlyMode) {
                        Button(
                            onClick = {
                                vm.closeNowPlaying()
                                vm.go(Screen.Transcribe)
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("lyrics_auto_transcribe_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Auto-Transcribe", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else if (tapSyncActive) {
            LyricsTapSyncStudio(
                draftLines = draftLines,
                tapSyncCursor = tapSyncCursor,
                currentPosMs = currentPosMs,
                isPlaying = isPlaying,
                isSlowSync = slowSyncEnabled,
                listState = listState,
                primaryAccent = primaryAccent,
                secondaryInk = secondaryInk,
                pillBg = pillBg,
                onSelectLine = { tapSyncCursor = it },
                onClearLineTimestamp = { idx ->
                    if (idx in draftLines.indices) {
                        draftLines[idx] = draftLines[idx].copy(timeMs = -1L)
                    }
                },
                onStepBack = { if (tapSyncCursor > 0) tapSyncCursor -= 1 },
                onStampLine = {
                    if (tapSyncCursor in draftLines.indices) {
                        val stamp = currentPosMs.coerceAtLeast(0L)
                        draftLines[tapSyncCursor] = draftLines[tapSyncCursor].copy(timeMs = stamp)
                        if (tapSyncCursor < draftLines.lastIndex) {
                            tapSyncCursor += 1
                        }
                    }
                },
                onSeekBy = { deltaMs -> vm.player.skipBy(deltaMs) },
                onTogglePlay = { vm.player.togglePlay() },
                onToggleSlowSync = {
                    if (!slowSyncEnabled) {
                        speedBeforeSlowSync = currentSpeed
                        slowSyncEnabled = true
                        vm.player.setSpeed(0.75f)
                    } else {
                        slowSyncEnabled = false
                        vm.player.setSpeed(speedBeforeSlowSync)
                    }
                },
                onSave = {
                    val id = mediaId
                    if (!id.isNullOrBlank()) {
                        vm.saveSyncedLyrics(id, draftLines.toList())
                    }
                    lrcOffsetMs = 0L
                    exitTapSync()
                },
                onCancel = exitTapSync
            )
        } else {
            Column(Modifier.fillMaxSize()) {
                // Source badge + Import / Tap-to-Sync toolbar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    resolved.sourceLabel?.let { source ->
                        Surface(
                            shape = CircleShape,
                            color = pillBg
                        ) {
                            Text(
                                text = source,
                                style = MaterialTheme.typography.labelSmall,
                                color = primaryAccent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    FilterChip(
                        selected = false,
                        onClick = { lrcPicker.launch(arrayOf("*/*", "text/*")) },
                        label = { Text("Import .lrc") },
                        leadingIcon = { Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = pillBg,
                            labelColor = secondaryInk,
                            iconColor = primaryAccent
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lyrics_replace_lrc_chip")
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            draftLines.clear()
                            draftLines.addAll(lrcLines)
                            tapSyncCursor = activeIdx.coerceAtLeast(0).coerceIn(0, (draftLines.size - 1).coerceAtLeast(0))
                            slowSyncEnabled = false
                            tapSyncActive = true
                        },
                        label = { Text("Tap Sync") },
                        leadingIcon = { Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = pillBg,
                            labelColor = primaryAccent,
                            iconColor = primaryAccent
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lyrics_tap_sync_chip")
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            val base = (currentTrack?.title ?: "lyrics")
                                .replace(Regex("[^a-zA-Z0-9._ -]"), "_")
                                .trim()
                                .ifBlank { "lyrics" }
                            lrcExporter.launch("$base.lrc")
                        },
                        label = { Text("Export .lrc") },
                        leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = pillBg,
                            labelColor = secondaryInk,
                            iconColor = primaryAccent
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lyrics_export_lrc_chip")
                    )
                }

                // Inline Sync Offset Nudger (coarse ±0.5s & fine ±0.1s) + Persistent Save
                if (resolved.isSynced) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                    ) {
                        Text(
                            text = "Offset ${if (lrcOffsetMs >= 0) "+" else ""}${"%.1f".format(lrcOffsetMs / 1000f)}s",
                            style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                            color = secondaryInk,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        OffsetNudgeButton("-0.5s", pillBg, secondaryInk) { lrcOffsetMs -= 500L }
                        OffsetNudgeButton("-0.1s", pillBg, secondaryInk) { lrcOffsetMs -= 100L }
                        OffsetNudgeButton("Reset", pillBg, secondaryInk) { lrcOffsetMs = 0L }
                        OffsetNudgeButton("+0.1s", pillBg, secondaryInk) { lrcOffsetMs += 100L }
                        OffsetNudgeButton("+0.5s", pillBg, secondaryInk) { lrcOffsetMs += 500L }
                        if (lrcOffsetMs != 0L) {
                            Button(
                                onClick = {
                                    val id = mediaId
                                    if (!id.isNullOrBlank()) {
                                        val updated = Lrc.applyPlaybackLeadOffset(lrcLines, lrcOffsetMs)
                                        vm.saveSyncedLyrics(id, updated)
                                        lrcOffsetMs = 0L
                                    }
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("lyrics_save_offset_button")
                            ) {
                                Text("Save Offset", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(lyricsLineSpacing.spacingDp.dp),
                        contentPadding = PaddingValues(vertical = 24.dp, horizontal = 8.dp)
                    ) {
                        itemsIndexed(
                            items = lrcLines,
                            key = { idx, line -> "${idx}_${line.timeMs}" },
                            contentType = { _, _ -> "lrc_line" }
                        ) { idx, line ->
                            val isActive = idx == activeIdx
                            val rowBg by animateColorAsState(
                                targetValue = if (isActive) primaryAccent.copy(alpha = 0.16f) else Color.Transparent,
                                label = "lyric_row_bg"
                            )
                            val rowTextColor by animateColorAsState(
                                targetValue = if (isActive) primaryAccent else secondaryInk.copy(alpha = lyricsDimLevel.inactiveAlpha),
                                label = "lyric_row_text"
                            )
                            val baseStyle = if (isActive) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
                            val sizedStyle = baseStyle.copy(
                                fontSize = (if (isActive) lyricsTextSize.activeSp else lyricsTextSize.inactiveSp).sp,
                                lineHeight = ((if (isActive) lyricsTextSize.activeSp else lyricsTextSize.inactiveSp) * 1.32f).sp
                            )
                            val blurMod = if (!isActive && activeIdx >= 0 && canApplySoftBlur) {
                                Modifier.blur(2.dp)
                            } else {
                                Modifier
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(rowBg)
                                    .clickable(enabled = line.timeMs >= 0) {
                                        val target = (line.timeMs - lrcOffsetMs).coerceAtLeast(0L)
                                        autoScrollPaused = false
                                        vm.player.seekTo(target)
                                    }
                                    .padding(vertical = 10.dp, horizontal = 16.dp),
                                contentAlignment = boxAlign
                            ) {
                                Text(
                                    text = line.text,
                                    style = sizedStyle,
                                    color = rowTextColor,
                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Normal,
                                    textAlign = textAlign,
                                    modifier = blurMod
                                )
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = autoScrollPaused && activeIdx >= 0,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    ) {
                        AssistChip(
                            onClick = {
                                autoScrollPaused = false
                                scope.launch {
                                    val viewportHalf = (listState.layoutInfo.viewportSize.height / 2).coerceAtLeast(0)
                                    listState.animateScrollToItem(activeIdx, -(viewportHalf * 0.65f).toInt())
                                }
                            },
                            label = { Text("Resume Sync", fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                leadingIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("lyrics_resume_sync_chip")
                        )
                    }
                }
            }
        }
    }

    if (showPasteDialog) {
        PastePlainLyricsDialog(
            onDismiss = { showPasteDialog = false },
            onStartSync = { lines ->
                draftLines.clear()
                draftLines.addAll(lines)
                tapSyncCursor = 0
                slowSyncEnabled = false
                showPasteDialog = false
                tapSyncActive = true
            }
        )
    }
}

@Composable
private fun OffsetNudgeButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        modifier = Modifier.heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.merge(TabularMono))
    }
}
