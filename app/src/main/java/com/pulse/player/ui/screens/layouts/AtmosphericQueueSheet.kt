package com.pulse.player.ui.screens.layouts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.pulse.player.ui.theme.LocalDarkTheme
import com.pulse.player.ui.theme.TabularMono
import kotlin.math.roundToInt

@Composable
internal fun QueueSection(
    tracks: List<Track>,
    upperRatio: Float,
    isDraggingSplit: Boolean,
    onTrackSelect: (Track) -> Unit,
    onTrackOptions: (Track) -> Unit,
    onOpenQueue: () -> Unit,
    onBrowseLibrary: () -> Unit,
    onSplitDragStart: () -> Unit,
    onSplitDragDelta: (Float) -> Unit,
    onSplitDragEnd: () -> Unit,
    onResetOrCycleRatio: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalDarkTheme.current
    val surfaceColor = if (isDark) Color(0xFF17181D) else Color(0xFFFFFFFF)
    val titleColor = if (isDark) Color(0xFFF4F4F5) else Color(0xFF18181B)
    val subtitleColor = if (isDark) Color(0xFFA1A1AA) else Color(0xFF6B7280)
    val activeTileBg = if (isDark) ActiveAmber.copy(alpha = 0.16f) else Color(0xFFFFF8E8)
    val activeRowBg = ActiveAmber.copy(alpha = if (isDark) 0.14f else 0.10f)
    val activeRowBorder = ActiveAmber.copy(alpha = 0.28f)
    val menuIconTint = if (isDark) Color(0xFF71717A) else Color(0xFF9CA3AF)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)

    val listState = rememberLazyListState()
    val activeIndex = remember(tracks) { tracks.indexOfFirst { it.isPlaying } }
    val upperPercent = (upperRatio * 100f).roundToInt().coerceIn(35, 72)
    val sheetPercent = 100 - upperPercent

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && !listState.isScrollInProgress) {
            listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
        }
    }

    Surface(
        modifier = modifier,
        color = surfaceColor,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        tonalElevation = 0.dp,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                onResetOrCycleRatio(DEFAULT_UPPER_SPLIT_RATIO)
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { onSplitDragStart() },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                onSplitDragDelta(dragAmount)
                            },
                            onDragEnd = { onSplitDragEnd() },
                            onDragCancel = { onSplitDragEnd() }
                        )
                    }
                    .padding(top = 10.dp)
                    .testTag("queue_split_drag_handle"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(if (isDraggingSplit) 48.dp else 36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (isDraggingSplit) ActiveAmber else subtitleColor.copy(alpha = 0.36f)
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Up Next",
                        color = titleColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(subtitleColor.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${tracks.size}",
                            color = subtitleColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.labelSmall.merge(TabularMono)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        onClick = {
                            val nextPreset = when {
                                upperPercent < 46 -> 0.50f
                                upperPercent < 56 -> 0.60f
                                else -> 0.40f
                            }
                            onResetOrCycleRatio(nextPreset)
                        },
                        shape = CircleShape,
                        color = if (isDraggingSplit) ActiveAmber.copy(alpha = 0.22f) else subtitleColor.copy(alpha = 0.10f),
                        border = if (isDraggingSplit) BorderStroke(1.dp, ActiveAmber.copy(alpha = 0.55f)) else null,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("split_ratio_cycle_pill")
                    ) {
                        Text(
                            text = "$upperPercent / $sheetPercent",
                            color = if (isDraggingSplit) ActiveAmber else subtitleColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = onOpenQueue,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_full_queue_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = null,
                            tint = ActiveAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Manage",
                            color = ActiveAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp)
            }

            if (tracks.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Your queue is empty",
                            color = subtitleColor,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        TextButton(
                            onClick = onBrowseLibrary,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("browse_library_button")
                        ) {
                            Text("Browse songs", color = ActiveAmber, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 12.dp)
                ) {
                    itemsIndexed(tracks, key = { index, track -> "${track.id}_$index" }) { _, track ->
                        QueueTrackRow(
                            track = track,
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            activeTileBg = activeTileBg,
                            activeRowBg = activeRowBg,
                            activeRowBorder = activeRowBorder,
                            menuIconTint = menuIconTint,
                            onClick = { onTrackSelect(track) },
                            onOptions = { onTrackOptions(track) }
                        )
                    }

                    if (tracks.size <= 2) {
                        item(key = "short_queue_hint") {
                            ShortQueueHintCard(
                                titleColor = titleColor,
                                subtitleColor = subtitleColor,
                                dividerColor = dividerColor,
                                onBrowseLibrary = onBrowseLibrary
                            )
                        }
                    }
                }
            }
        }
    }
}

private val previewTracks = listOf(
    Track("1", "SEM DEMORA - Ultra Slowed", "MXXNAVRA, SIXTINAGER", "2:18", isPlaying = false, album = "Single"),
    Track("2", "Everything Is Romantic", "Orchestra Club, Lewis Hanton", "2:21", isPlaying = true, album = "Brat"),
    Track("3", "Mortals Funk Remix", "LXNGVX, Warriyo", "3:12", isPlaying = false, album = "Mortals Funk Remix"),
    Track("4", "Raga of Revenge", "Anirudh Ravichander", "3:45", isPlaying = false, album = "DC")
)

@Preview(showBackground = true, device = "spec:width=412dp,height=915dp,dpi=420")
@Composable
private fun AtmosphericQueuePlayerLayoutPreview() {
    AtmosphericQueuePlayerLayout(
        uiState = AtmosphericQueueUiState(
            title = "Everything Is Romantic",
            artist = "Orchestra Club, Lewis Hanton",
            elapsedTime = "1:30",
            totalDuration = "2:21",
            progress = 0.64f,
            isPlaying = false,
            isFavorite = false,
            shuffleEnabled = false,
            repeatMode = Player.REPEAT_MODE_ONE,
            queue = previewTracks,
            codec = "FLAC",
            speed = 1.0f
        ),
        onPlayPauseClick = {},
        onPreviousClick = {},
        onNextClick = {},
        onSeek = {},
        onTrackSelect = {},
        onToggleFavorite = {},
        onToggleShuffle = {},
        onCycleRepeat = {},
        onOpenTheme = {},
        onCollapse = {},
        onOpenMenu = {},
        onTrackOptions = {}
    )
}
