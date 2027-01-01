package com.pulse.player.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Star
import com.pulse.player.data.settings.TrackSwipeAction
import com.pulse.player.ui.viewmodel.MainViewModel
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.pulse.player.playback.Track
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.theme.LocalListDensity
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.LocalTrackRowConfig
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.findMatchRanges
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class SwipeActionConfig(
    val icon: ImageVector,
    val label: String,
    val tint: Color,
    val accessibilityLabel: String = label,
    val onSwipe: () -> Unit
)

@Composable
fun resolveTrackSwipeConfig(
    action: TrackSwipeAction,
    track: Track,
    vm: MainViewModel
): SwipeActionConfig? {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    return when (action) {
        TrackSwipeAction.PLAY_NEXT -> SwipeActionConfig(
            icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
            label = "Play next",
            tint = primaryColor,
            accessibilityLabel = "Play next",
            onSwipe = {
                vm.playNext(track)
                vm.snackbarMessage.value = "Queued next: ${track.title}"
            }
        )
        TrackSwipeAction.ADD_TO_QUEUE -> SwipeActionConfig(
            icon = Icons.AutoMirrored.Rounded.QueueMusic,
            label = "Add queue",
            tint = secondaryColor,
            accessibilityLabel = "Add to queue",
            onSwipe = {
                vm.addToQueue(track)
                vm.snackbarMessage.value = "Added to queue: ${track.title}"
            }
        )
        TrackSwipeAction.TOGGLE_FAVORITE -> SwipeActionConfig(
            icon = Icons.Rounded.Favorite,
            label = if (track.isFavorite) "Unfavourite" else "Favourite",
            tint = errorColor,
            accessibilityLabel = if (track.isFavorite) "Remove from favourites" else "Add to favourites",
            onSwipe = {
                vm.toggleFavorite(track.id)
                vm.snackbarMessage.value = if (!track.isFavorite) "Added to favourites" else "Removed from favourites"
            }
        )
        TrackSwipeAction.ADD_TO_PLAYLIST -> SwipeActionConfig(
            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
            label = "Playlist",
            tint = tertiaryColor,
            accessibilityLabel = "Add to playlist",
            onSwipe = { vm.openAddToPlaylist(track) }
        )
        TrackSwipeAction.NONE -> null
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    t: Track,
    current: Boolean,
    playing: Boolean,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    selectMode: Boolean = false,
    onSwipeRightQueue: (() -> Unit)? = null,
    onSwipeLeftFavorite: (() -> Unit)? = null,
    rightSwipeConfig: SwipeActionConfig? = null,
    leftSwipeConfig: SwipeActionConfig? = null,
    trailingExtraPadding: Dp = 0.dp,
    highlightQuery: String = "",
    rating: Int = 0,
    hasNote: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMore: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val effectiveRight = remember(rightSwipeConfig, onSwipeRightQueue, primaryColor) {
        rightSwipeConfig ?: onSwipeRightQueue?.let {
            SwipeActionConfig(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                label = "Play next",
                tint = primaryColor,
                accessibilityLabel = "Play next",
                onSwipe = it
            )
        }
    }
    val effectiveLeft = remember(leftSwipeConfig, onSwipeLeftFavorite, t.isFavorite, errorColor) {
        leftSwipeConfig ?: onSwipeLeftFavorite?.let {
            val favLabel = if (t.isFavorite) "Remove from favourites" else "Add to favourites"
            SwipeActionConfig(
                icon = Icons.Rounded.Favorite,
                label = if (t.isFavorite) "Unfavourite" else "Favourite",
                tint = errorColor,
                accessibilityLabel = favLabel,
                onSwipe = it
            )
        }
    }

    val swipeEnabled = !selectMode && (effectiveRight != null || effectiveLeft != null)
    var dragOffsetX by remember(t.id) { mutableFloatStateOf(0f) }
    val settleAnim = remember(t.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val effectiveOffset = if (dragOffsetX != 0f) dragOffsetX else settleAnim.value
    val swipeDirection = when {
        effectiveOffset > 16f && effectiveRight != null -> 1
        effectiveOffset < -16f && effectiveLeft != null -> -1
        else -> 0
    }
    val pastThreshold = abs(effectiveOffset) >= 135f
    val badgeScale by animateFloatAsState(if (pastThreshold) 1.08f else 0.96f, label = "swipe_badge")

    val rowConfig = LocalTrackRowConfig.current
    val vPad = rowConfig.density.verticalPaddingDp.dp
    val artSize = rowConfig.density.artworkSizeDp.dp
    val subtitle = remember(t.artist, t.album, rowConfig.showAlbum) {
        if (rowConfig.showAlbum && t.album.isNotBlank()) "${t.artist} · ${t.album}" else t.artist
    }
    val durationLabel = remember(t.durationMs) {
        if (t.durationMs > 0L) formatTime(t.durationMs) else null
    }
    val codecLabel = remember(t.codec, t.uri) {
        val raw = t.codec.trim()
        when {
            raw.isNotEmpty() -> raw.uppercase().take(4)
            t.uri.lowercase().endsWith(".flac") -> "FLAC"
            t.uri.lowercase().endsWith(".wav") -> "WAV"
            else -> null
        }
    }
    val formattedDate = remember(t.dateAddedMs) { if (t.dateAddedMs > 0) formatDate(t.dateAddedMs) else null }
    val accessibilityState = remember(current, playing, selected, t.isFavorite, rating, hasNote) {
        buildList {
            if (selected) add("Selected")
            if (current) add(if (playing) "Currently playing" else "Paused")
            if (t.isFavorite) add("Favourite")
            if (rating > 0) add("Rated $rating out of 5 stars")
            if (hasNote) add("Has quick note")
        }.joinToString(", ")
    }

    val reducedMotion = LocalReducedMotion.current
    val rowBgTarget = when {
        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        current -> MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
        else -> Color.Transparent
    }
    val rowBg by animateColorAsState(
        targetValue = rowBgTarget,
        animationSpec = tween(if (reducedMotion) 0 else 220),
        label = "track_row_bg"
    )
    val titleColor by animateColorAsState(
        targetValue = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(if (reducedMotion) 0 else 220),
        label = "track_row_title_color"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(rowBg)
    ) {
        if (swipeEnabled && swipeDirection != 0) {
            val activeConfig = if (swipeDirection > 0) effectiveRight else effectiveLeft
            if (activeConfig != null) {
                val bgAlpha = if (pastThreshold) 0.28f else 0.15f
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(activeConfig.tint.copy(alpha = bgAlpha))
                        .padding(horizontal = 20.dp),
                    contentAlignment = if (swipeDirection > 0) Alignment.CenterStart else Alignment.CenterEnd
                ) {
                    Row(
                        modifier = Modifier
                            .scale(badgeScale)
                            .clip(CircleShape)
                            .background(activeConfig.tint.copy(alpha = if (pastThreshold) 0.92f else 0.2f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val onBadgeTint = if (activeConfig.tint.luminance() > 0.52f) Color(0xFF0A0D12) else Color.White
                        val contentTint = if (pastThreshold) onBadgeTint else activeConfig.tint
                        if (swipeDirection > 0) {
                            Icon(activeConfig.icon, contentDescription = activeConfig.accessibilityLabel, tint = contentTint, modifier = Modifier.size(18.dp))
                            Text(activeConfig.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = contentTint)
                        } else {
                            Text(activeConfig.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = contentTint)
                            Icon(activeConfig.icon, contentDescription = activeConfig.accessibilityLabel, tint = contentTint, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        val currentRight by rememberUpdatedState(effectiveRight)
        val currentLeft by rememberUpdatedState(effectiveLeft)
        val haptics = LocalHapticFeedback.current
        val rowModifier = if (swipeEnabled) {
            Modifier
                .fillMaxWidth()
                .offset { IntOffset(effectiveOffset.roundToInt(), 0) }
                .pointerInput(t.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var touchSlopValid = false
                        val overSlop = awaitTouchSlopOrCancellation(down.id) { change, over ->
                            val dx = over.x
                            val dy = over.y
                            if (abs(dx) > abs(dy) * 1.25f && (
                                (dx > 0f && currentRight != null) ||
                                    (dx < 0f && currentLeft != null)
                                )
                            ) {
                                touchSlopValid = true
                                change.consume()
                            } else {
                                touchSlopValid = false
                            }
                        }
                        if (!touchSlopValid || overSlop == null) return@awaitEachGesture

                        val minOff = if (currentLeft != null) -220f else 0f
                        val maxOff = if (currentRight != null) 220f else 0f
                        var triggeredHaptic = false
                        val completed = drag(overSlop.id) { change ->
                            val deltaX = change.positionChange().x
                            val next = (dragOffsetX + deltaX).coerceIn(minOff, maxOff)
                            dragOffsetX = next
                            val armed = abs(next) >= 135f
                            if (armed && !triggeredHaptic) {
                                triggeredHaptic = true
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else if (!armed) {
                                triggeredHaptic = false
                            }
                            change.consume()
                        }
                        val cur = dragOffsetX
                        dragOffsetX = 0f
                        if (completed) {
                            val rightCfg = currentRight
                            val leftCfg = currentLeft
                            if (cur > 135f && rightCfg != null) {
                                rightCfg.onSwipe()
                            } else if (cur < -135f && leftCfg != null) {
                                leftCfg.onSwipe()
                            }
                        }
                        if (cur != 0f) {
                            scope.launch {
                                if (reducedMotion) {
                                    settleAnim.snapTo(0f)
                                } else {
                                    settleAnim.snapTo(cur)
                                    settleAnim.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                }
                            }
                        }
                    }
                }
        } else {
            Modifier.fillMaxWidth()
        }

        Row(
            modifier = rowModifier
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .semantics(mergeDescendants = true) {
                    if (accessibilityState.isNotEmpty()) {
                        stateDescription = accessibilityState
                    }
                    if (!selectMode) {
                        val actions = buildList {
                            effectiveRight?.let { cfg ->
                                add(CustomAccessibilityAction(cfg.accessibilityLabel) { cfg.onSwipe(); true })
                            }
                            effectiveLeft?.let { cfg ->
                                add(CustomAccessibilityAction(cfg.accessibilityLabel) { cfg.onSwipe(); true })
                            }
                            add(CustomAccessibilityAction("Track options") { onMore(); true })
                        }
                        customActions = actions
                    }
                }
                .background(
                    if (swipeDirection != 0) MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                    else Color.Transparent
                )
                .padding(start = if (current) 10.dp else 16.dp, end = 16.dp + trailingExtraPadding, top = vPad, bottom = vPad),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (current) {
                Box(
                    Modifier
                        .width(3.dp)
                        .height(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Spacer(Modifier.width(7.dp))
            }
            if (rowConfig.showArtwork) {
                val artRadiusMode = com.pulse.player.ui.theme.LocalScreenLayoutConfig.current.artworkRadiusMode
                val artRadiusDp = remember(artRadiusMode, artSize) {
                    when (artRadiusMode) {
                        com.pulse.player.data.settings.ArtworkRadiusMode.MATCH_GLOBAL -> 10.dp
                        com.pulse.player.data.settings.ArtworkRadiusMode.SHARP -> 3.dp
                        com.pulse.player.data.settings.ArtworkRadiusMode.ROUNDED -> 14.dp
                        com.pulse.player.data.settings.ArtworkRadiusMode.CIRCLE -> artSize / 2
                    }
                }
                val artCornerShape = remember(artRadiusDp) { RoundedCornerShape(artRadiusDp) }
                Box(
                    modifier = if (current) {
                        Modifier.border(1.5.dp, glassBorderBrush(accent = MaterialTheme.colorScheme.primary, accentWeight = 0.72f), artCornerShape)
                    } else Modifier
                ) {
                    Artwork(t.uri, artSize, radius = artRadiusDp, px = 128)
                    if (current) {
                        Box(
                            Modifier
                                .matchParentSize()
                                .background(Color.Black.copy(0.45f), artCornerShape),
                            Alignment.Center
                        ) {
                            PlayingBars(active = playing)
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                if (highlightQuery.isBlank()) {
                    Text(
                        text = t.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (current) FontWeight.Bold else FontWeight.SemiBold,
                        color = titleColor
                    )
                    Text(
                        text = subtitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val highlightBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    val highlightFg = MaterialTheme.colorScheme.primary
                    val titleText = remember(t.title, highlightQuery, highlightBg, highlightFg) {
                        val ranges = findMatchRanges(t.title, highlightQuery)
                        buildAnnotatedString {
                            append(t.title)
                            ranges.forEach { range ->
                                addStyle(
                                    style = SpanStyle(
                                        color = highlightFg,
                                        background = highlightBg,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    start = range.first,
                                    end = (range.last + 1).coerceAtMost(t.title.length)
                                )
                            }
                        }
                    }
                    val subtitleText = remember(subtitle, highlightQuery, highlightBg, highlightFg) {
                        val ranges = findMatchRanges(subtitle, highlightQuery)
                        buildAnnotatedString {
                            append(subtitle)
                            ranges.forEach { range ->
                                addStyle(
                                    style = SpanStyle(
                                        color = highlightFg,
                                        background = highlightBg,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    start = range.first,
                                    end = (range.last + 1).coerceAtMost(subtitle.length)
                                )
                            }
                        }
                    }
                    Text(
                        text = titleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (current) FontWeight.Bold else FontWeight.SemiBold,
                        color = titleColor
                    )
                    Text(
                        text = subtitleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (selectMode) {
                Checkbox(checked = selected, onCheckedChange = { onClick() })
            } else {
                if (hasNote) {
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f))
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = "Has personal note",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                if (rating > 0) {
                    Row(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "$rating",
                            style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                if (rowConfig.showCodecBadge && codecLabel != null) {
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.82f))
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = codecLabel,
                            style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
                if (rowConfig.showFavorite && t.isFavorite) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Favourite track",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(14.dp)
                    )
                }
                if (rowConfig.showDuration && durationLabel != null) {
                    Text(
                        text = durationLabel,
                        style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                        modifier = Modifier.padding(end = if (formattedDate != null) 6.dp else 0.dp)
                    )
                } else if (formattedDate != null) {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                    )
                }
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onMore()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Rounded.MoreVert,
                        "More actions for ${t.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
