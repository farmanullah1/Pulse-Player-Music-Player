package com.pulse.player.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.BuildConfig
import com.pulse.player.data.ErrorCategory
import com.pulse.player.data.ErrorDispatcher
import com.pulse.player.data.lyrics.Lrc
import com.pulse.player.data.lyrics.LrcLine
import com.pulse.player.data.settings.LyricsAlignment
import com.pulse.player.data.settings.LyricsTextSize
import com.pulse.player.data.settings.ShareCardTheme
import com.pulse.player.ui.theme.LocalPowerSaveMode
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.LocalSeekStepSeconds
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.LrcEditorHelpers
import com.pulse.player.ui.util.findLyricMatchIndices
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.util.shiftSyncedTimestamps
import com.pulse.player.ui.viewmodel.MainViewModel
import com.pulse.player.ui.viewmodel.ResolvedLyrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    var showShareQuoteDialog by remember(mediaId) { mutableStateOf(false) }
    var sharingQuote by remember { mutableStateOf(false) }
    var autoScrollPaused by remember(mediaId) { mutableStateOf(false) }
    var speedBeforeSlowSync by remember(mediaId) { mutableFloatStateOf(1f) }
    var slowSyncEnabled by remember(mediaId) { mutableStateOf(false) }
    val draftLines = remember(mediaId) { mutableStateListOf<LrcLine>() }
    var searchOpen by remember(mediaId) { mutableStateOf(false) }
    var searchQuery by remember(mediaId) { mutableStateOf("") }
    var currentMatchCursor by remember(mediaId) { mutableIntStateOf(0) }
    var selectCopyMode by remember(mediaId) { mutableStateOf(false) }
    var karaokeMode by remember(mediaId) { mutableStateOf(false) }
    var offsetControlsOpen by remember(mediaId) { mutableStateOf(false) }
    val selectedIndices = remember(mediaId) { mutableStateListOf<Int>() }
    val clipboard = LocalClipboardManager.current
    val matchIndices = remember(lrcLines, searchQuery, searchOpen) {
        if (!searchOpen || searchQuery.isBlank()) emptyList()
        else findLyricMatchIndices(lrcLines.map { it.text }, searchQuery)
    }
    val seekStepSeconds = LocalSeekStepSeconds.current
    val shareCardTheme by vm.shareCardTheme.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val pulseHaptics = rememberPulseHaptics()
    val accentArgb = MaterialTheme.colorScheme.primary.toArgb()

    // Ensure playback speed is restored if leaving Tap-to-Sync while slow mode is active
    DisposableEffect(tapSyncActive, slowSyncEnabled) {
        onDispose {
            if (slowSyncEnabled) {
                vm.player.setSpeed(speedBeforeSlowSync)
            }
        }
    }

    BackHandler(enabled = tapSyncActive || karaokeMode) {
        if (tapSyncActive) {
            if (slowSyncEnabled) {
                slowSyncEnabled = false
                vm.player.setSpeed(speedBeforeSlowSync)
            }
            tapSyncActive = false
        } else if (karaokeMode) {
            karaokeMode = false
        }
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
                onCancel = exitTapSync,
                seekStepSeconds = seekStepSeconds,
                onShiftAllMs = { deltaMs ->
                    val shifted = LrcEditorHelpers.shiftAllStampedTimestamps(draftLines.toList(), deltaMs)
                    draftLines.clear()
                    draftLines.addAll(shifted)
                },
                onNudgeLineMs = { idx, deltaMs ->
                    val nudged = LrcEditorHelpers.nudgeLineTimestamp(draftLines.toList(), idx, deltaMs)
                    draftLines.clear()
                    draftLines.addAll(nudged)
                },
                onSeekToMs = { targetMs ->
                    vm.player.seekTo(targetMs.coerceAtLeast(0L))
                },
                onEditLineText = { idx, text ->
                    val updated = LrcEditorHelpers.updateLineText(draftLines.toList(), idx, text)
                    draftLines.clear()
                    draftLines.addAll(updated)
                },
                onAddLineAfter = { afterIdx, text ->
                    val updated = LrcEditorHelpers.insertLineAfter(draftLines.toList(), afterIdx, text)
                    draftLines.clear()
                    draftLines.addAll(updated)
                    if (updated.isNotEmpty()) {
                        tapSyncCursor = (afterIdx + 1).coerceIn(0, updated.lastIndex)
                    }
                },
                onDeleteLine = { idx ->
                    val updated = LrcEditorHelpers.deleteLineAt(draftLines.toList(), idx)
                    draftLines.clear()
                    draftLines.addAll(updated)
                    tapSyncCursor = if (updated.isEmpty()) 0 else tapSyncCursor.coerceIn(0, updated.lastIndex)
                },
                onSortByTimestamp = {
                    val sorted = LrcEditorHelpers.sortLinesByTimestamp(draftLines.toList())
                    draftLines.clear()
                    draftLines.addAll(sorted)
                    tapSyncCursor = tapSyncCursor.coerceIn(0, (sorted.size - 1).coerceAtLeast(0))
                }
            )
        } else {
            Column(Modifier.fillMaxSize()) {
                // Source badge + Import / Karaoke / Offset / Tap-to-Sync toolbar (hidden in Karaoke mode)
                AnimatedVisibility(visible = !karaokeMode) {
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
                    if (resolved.isSynced) {
                        FilterChip(
                            selected = karaokeMode,
                            onClick = {
                                pulseHaptics.tick()
                                searchOpen = false
                                selectCopyMode = false
                                selectedIndices.clear()
                                autoScrollPaused = false
                                karaokeMode = true
                            },
                            label = { Text("Karaoke") },
                            leadingIcon = { Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = pillBg,
                                labelColor = primaryAccent,
                                iconColor = primaryAccent,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("lyrics_karaoke_toggle")
                        )
                        FilterChip(
                            selected = offsetControlsOpen || lrcOffsetMs != 0L,
                            onClick = { offsetControlsOpen = !offsetControlsOpen },
                            label = {
                                Text(
                                    if (lrcOffsetMs != 0L) "Offset ${if (lrcOffsetMs >= 0) "+" else ""}${"%.1f".format(lrcOffsetMs / 1000f)}s"
                                    else "Offset"
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = pillBg,
                                labelColor = secondaryInk,
                                iconColor = primaryAccent,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("lyrics_offset_toggle")
                        )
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
                    FilterChip(
                        selected = false,
                        onClick = {
                            pulseHaptics.tick()
                            showShareQuoteDialog = true
                        },
                        label = { Text("Share Card") },
                        leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = pillBg,
                            labelColor = primaryAccent,
                            iconColor = primaryAccent
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lyrics_share_card_chip")
                    )
                    FilterChip(
                        selected = searchOpen,
                        onClick = {
                            searchOpen = !searchOpen
                            if (!searchOpen) {
                                searchQuery = ""
                                currentMatchCursor = 0
                            }
                        },
                        label = { Text("Search") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = pillBg,
                            labelColor = secondaryInk,
                            iconColor = primaryAccent,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lyrics_search_toggle")
                    )
                    FilterChip(
                        selected = selectCopyMode,
                        onClick = {
                            selectCopyMode = !selectCopyMode
                            if (!selectCopyMode) selectedIndices.clear()
                        },
                        label = { Text(if (selectCopyMode) "Selecting (${selectedIndices.size})" else "Select Copy") },
                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = pillBg,
                            labelColor = secondaryInk,
                            iconColor = primaryAccent,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lyrics_select_copy_toggle")
                    )
                    // Inline Font Size Stepper
                    val sizes = LyricsTextSize.entries
                    val curSizeIdx = sizes.indexOf(lyricsTextSize).coerceAtLeast(0)
                    val sizeShortLabel = when (lyricsTextSize) {
                        LyricsTextSize.COMPACT -> "Compact"
                        LyricsTextSize.STANDARD -> "Standard"
                        LyricsTextSize.LARGE -> "Large"
                        LyricsTextSize.EXTRA_LARGE -> "XL"
                    }
                    Surface(
                        shape = CircleShape,
                        color = pillBg
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (curSizeIdx > 0) vm.setLyricsTextSize(sizes[curSizeIdx - 1])
                                },
                                enabled = curSizeIdx > 0,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("lyrics_font_dec")
                            ) {
                                Text("A−", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (curSizeIdx > 0) primaryAccent else secondaryInk.copy(alpha = 0.4f))
                            }
                            Text(
                                text = sizeShortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryInk,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(
                                onClick = {
                                    if (curSizeIdx < sizes.lastIndex) vm.setLyricsTextSize(sizes[curSizeIdx + 1])
                                },
                                enabled = curSizeIdx < sizes.lastIndex,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("lyrics_font_inc")
                            ) {
                                Text("A+", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (curSizeIdx < sizes.lastIndex) primaryAccent else secondaryInk.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
                }

                // Inline Search Bar with Prev / Next match navigation
                AnimatedVisibility(visible = !karaokeMode && searchOpen) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                currentMatchCursor = 0
                                val firstMatch = findLyricMatchIndices(lrcLines.map { l -> l.text }, it).firstOrNull()
                                if (firstMatch != null) {
                                    autoScrollPaused = true
                                    scope.launch { listState.animateScrollToItem(firstMatch) }
                                }
                            },
                            placeholder = { Text("Search lyrics…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = {
                                            searchQuery = ""
                                            currentMatchCursor = 0
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear lyric search")
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lyrics_search_input")
                        )
                        if (matchIndices.isNotEmpty()) {
                            val clamped = currentMatchCursor.coerceIn(0, matchIndices.lastIndex)
                            Text(
                                text = "${clamped + 1}/${matchIndices.size}",
                                style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                color = secondaryInk,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = {
                                    val prev = if (clamped > 0) clamped - 1 else matchIndices.lastIndex
                                    currentMatchCursor = prev
                                    autoScrollPaused = true
                                    scope.launch { listState.animateScrollToItem(matchIndices[prev]) }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Previous lyric match", tint = primaryAccent)
                            }
                            IconButton(
                                onClick = {
                                    val next = if (clamped < matchIndices.lastIndex) clamped + 1 else 0
                                    currentMatchCursor = next
                                    autoScrollPaused = true
                                    scope.launch { listState.animateScrollToItem(matchIndices[next]) }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Next lyric match", tint = primaryAccent)
                            }
                        } else if (searchQuery.isNotBlank()) {
                            Text(
                                text = "0",
                                style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                color = secondaryInk.copy(alpha = 0.65f),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }

                // Collapsible Sync Offset Nudger (shown only when opened or offset is non-zero)
                AnimatedVisibility(visible = !karaokeMode && resolved.isSynced && (offsetControlsOpen || lrcOffsetMs != 0L)) {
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
                                        offsetControlsOpen = false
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
                            val isSelected = selectCopyMode && idx in selectedIndices
                            val isMatch = searchOpen && idx in matchIndices
                            val isFocusedMatch = isMatch && matchIndices.getOrNull(currentMatchCursor.coerceIn(0, (matchIndices.size - 1).coerceAtLeast(0))) == idx
                            val distance = if (activeIdx >= 0) abs(idx - activeIdx) else 0
                            val targetScale = if (karaokeMode && isActive) 1.045f else 1f
                            val rowScale by animateFloatAsState(
                                targetValue = targetScale,
                                animationSpec = tween(if (reducedMotion) 0 else 220),
                                label = "lyric_row_scale"
                            )
                            val rowBg by animateColorAsState(
                                targetValue = when {
                                    isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                    isFocusedMatch -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)
                                    isMatch -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
                                    isActive && karaokeMode -> primaryAccent.copy(alpha = 0.14f)
                                    isActive -> primaryAccent.copy(alpha = 0.16f)
                                    else -> Color.Transparent
                                },
                                label = "lyric_row_bg"
                            )
                            val rowTextColor by animateColorAsState(
                                targetValue = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                    isFocusedMatch -> MaterialTheme.colorScheme.onTertiaryContainer
                                    isActive -> primaryAccent
                                    isMatch -> secondaryInk
                                    karaokeMode -> secondaryInk.copy(alpha = (lyricsDimLevel.inactiveAlpha - (distance - 1).coerceAtLeast(0) * 0.14f).coerceAtLeast(0.18f))
                                    else -> secondaryInk.copy(alpha = lyricsDimLevel.inactiveAlpha)
                                },
                                label = "lyric_row_text"
                            )
                            val baseStyle = if (isActive) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
                            val karaokeBoost = if (karaokeMode && isActive) 5f else if (karaokeMode) 1f else 0f
                            val sizedStyle = baseStyle.copy(
                                fontSize = ((if (isActive) lyricsTextSize.activeSp else lyricsTextSize.inactiveSp) + karaokeBoost).sp,
                                lineHeight = (((if (isActive) lyricsTextSize.activeSp else lyricsTextSize.inactiveSp) + karaokeBoost) * 1.32f).sp
                            )
                            val blurDp = when {
                                isActive || isMatch || selectCopyMode || activeIdx < 0 || !canApplySoftBlur -> 0.dp
                                karaokeMode && distance >= 2 -> 3.5.dp
                                karaokeMode -> 1.4.dp
                                else -> 2.dp
                            }
                            val blurMod = if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier
                            val glowMod = if (karaokeMode && isActive && !powerSaveMode) {
                                Modifier.drawBehind {
                                    drawRect(
                                        brush = Brush.radialGradient(
                                            colors = listOf(primaryAccent.copy(alpha = 0.24f), Color.Transparent),
                                            center = center,
                                            radius = size.maxDimension * 0.58f
                                        )
                                    )
                                }
                            } else Modifier
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = rowScale
                                        scaleY = rowScale
                                    }
                                    .clip(RoundedCornerShape(if (karaokeMode) 16.dp else 12.dp))
                                    .then(glowMod)
                                    .background(rowBg)
                                    .clickable(enabled = selectCopyMode || line.timeMs >= 0) {
                                        if (selectCopyMode) {
                                            pulseHaptics.tick()
                                            if (idx in selectedIndices) selectedIndices.remove(idx)
                                            else selectedIndices.add(idx)
                                        } else {
                                            val target = (line.timeMs - lrcOffsetMs).coerceAtLeast(0L)
                                            autoScrollPaused = false
                                            vm.player.seekTo(target)
                                        }
                                    }
                                    .padding(vertical = if (karaokeMode && isActive) 14.dp else 10.dp, horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (selectCopyMode) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = if (isSelected) "Selected line" else "Tap to select line",
                                        tint = if (isSelected) primaryAccent else secondaryInk.copy(alpha = 0.25f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = if (karaokeMode) Alignment.Center else boxAlign
                                ) {
                                    Text(
                                        text = line.text,
                                        style = sizedStyle,
                                        color = rowTextColor,
                                        fontWeight = if (isActive || isFocusedMatch || isSelected) FontWeight.ExtraBold else FontWeight.Normal,
                                        textAlign = if (karaokeMode) TextAlign.Center else textAlign,
                                        modifier = blurMod
                                    )
                                }
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = karaokeMode && !selectCopyMode && !autoScrollPaused,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                    ) {
                        AssistChip(
                            onClick = { karaokeMode = false },
                            label = { Text("Exit Karaoke", fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(Icons.Rounded.FullscreenExit, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = pillBg,
                                labelColor = primaryAccent,
                                leadingIconContentColor = primaryAccent
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("lyrics_exit_karaoke_chip")
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = selectCopyMode && selectedIndices.isNotEmpty(),
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    ) {
                        Button(
                            onClick = {
                                val sorted = selectedIndices.sorted()
                                val text = sorted.mapNotNull { lrcLines.getOrNull(it)?.text }
                                    .filter { it.isNotBlank() }
                                    .joinToString("\n")
                                clipboard.setText(AnnotatedString(text))
                                vm.snackbarMessage.value = "Copied ${sorted.size} lyric line(s)"
                                selectedIndices.clear()
                                selectCopyMode = false
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("lyrics_copy_selected_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Copy Selected (${selectedIndices.size})", fontWeight = FontWeight.Bold)
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = !selectCopyMode && autoScrollPaused && activeIdx >= 0,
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

    if (showShareQuoteDialog && lrcLines.isNotEmpty()) {
        val quoteSnippet = remember(lrcLines, activeIdx) {
            val anchor = if (activeIdx >= 0) activeIdx else 0
            val start = (anchor - 1).coerceAtLeast(0)
            val end = (start + 3).coerceAtMost(lrcLines.size)
            lrcLines.subList(start, end).map { it.text }.filter { it.isNotBlank() }
        }
        AlertDialog(
            onDismissRequest = { if (!sharingQuote) showShareQuoteDialog = false },
            title = { Text("Share Lyric Card", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when (shareCardTheme) {
                            ShareCardTheme.DAYLIGHT -> Color(0xFFF3EFE6)
                            ShareCardTheme.VINYL_WARM -> Color(0xFF28170D)
                            ShareCardTheme.MIDNIGHT -> Color(0xFF13152A)
                            ShareCardTheme.ACTIVE -> MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quoteSnippet.forEach { line ->
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (shareCardTheme == ShareCardTheme.DAYLIGHT) Color(0xFF1E1B18) else Color.White
                                )
                            }
                            Text(
                                text = "${currentTrack?.title ?: "Track"} · ${currentTrack?.artist ?: "Artist"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (shareCardTheme == ShareCardTheme.DAYLIGHT) Color(0xFF5D574F) else Color(0xFFD0D6E4)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ShareCardTheme.entries.forEach { option ->
                            FilterChip(
                                selected = shareCardTheme == option,
                                onClick = {
                                    pulseHaptics.tick()
                                    vm.setShareCardTheme(option)
                                },
                                label = { Text(option.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("lyric_card_theme_${option.id}")
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !sharingQuote && quoteSnippet.isNotEmpty(),
                    onClick = {
                        sharingQuote = true
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                runCatching {
                                    val file = renderLyricQuoteCardPng(
                                        ctx = ctx,
                                        quoteLines = quoteSnippet,
                                        title = currentTrack?.title.orEmpty(),
                                        artist = currentTrack?.artist.orEmpty(),
                                        theme = shareCardTheme,
                                        accentArgb = accentArgb
                                    )
                                    FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
                                }
                            }
                            sharingQuote = false
                            showShareQuoteDialog = false
                            res.onSuccess { uri ->
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/png"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching {
                                    ctx.startActivity(Intent.createChooser(share, "Share Lyric Card"))
                                }.onFailure { err ->
                                    ErrorDispatcher.post(
                                        ErrorCategory.STORAGE,
                                        "Unable to share lyric card",
                                        err.message ?: "No compatible app found.",
                                        err.stackTraceToString()
                                    )
                                    vm.snackbarMessage.value = "Unable to share lyric card"
                                }
                            }.onFailure { err ->
                                ErrorDispatcher.post(
                                    ErrorCategory.STORAGE,
                                    "Unable to share lyric card",
                                    err.message ?: "Could not render lyric card.",
                                    err.stackTraceToString()
                                )
                                vm.snackbarMessage.value = "Unable to share lyric card"
                            }
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("lyric_card_share_confirm_button")
                ) {
                    Text(if (sharingQuote) "Preparing…" else "Share PNG", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showShareQuoteDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (karaokeMode && lrcLines.isNotEmpty()) {
        Dialog(
            onDismissRequest = { karaokeMode = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            KaraokeReaderOverlay(
                vm = vm,
                lines = lrcLines,
                title = currentTrack?.title.orEmpty(),
                artist = currentTrack?.artist.orEmpty(),
                album = currentTrack?.album.orEmpty(),
                lrcOffsetMs = lrcOffsetMs,
                onDismiss = { karaokeMode = false }
            )
        }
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
