package com.pulse.player.ui.screens.layouts

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.pulse.player.data.scan.ArtworkLoader
import com.pulse.player.playback.ErrorPolicy
import com.pulse.player.ui.components.AtmosphericBackground
import com.pulse.player.ui.theme.LocalReducedMotion
import kotlin.math.abs

internal const val DEFAULT_UPPER_SPLIT_RATIO = 0.40f
internal const val MIN_UPPER_SPLIT_RATIO = 0.35f
internal const val MAX_UPPER_SPLIT_RATIO = 0.72f

internal fun clampSplitUpperRatio(ratio: Float): Float =
    (if (ratio.isFinite()) ratio else DEFAULT_UPPER_SPLIT_RATIO)
        .coerceIn(MIN_UPPER_SPLIT_RATIO, MAX_UPPER_SPLIT_RATIO)

internal fun snapSplitUpperRatio(ratio: Float): Pair<Float, Boolean> {
    val safeRatio = clampSplitUpperRatio(ratio)
    val detents = listOf(0.40f, 0.50f, 0.60f)
    val snapped = detents.firstOrNull { abs(safeRatio - it) < 0.022f }
    val finalRatio = clampSplitUpperRatio(snapped ?: safeRatio)
    return finalRatio to (snapped != null)
}

internal val ActiveAmber = Color(0xFFE89B25)
internal val FavoriteRose = Color(0xFFFF5E7E)

/** Queue item model used by the split-screen player. */
@Immutable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val duration: String,
    val isPlaying: Boolean = false,
    val album: String = "",
    val artworkUri: String? = null
)

@Immutable
data class AtmosphericQueueUiState(
    val title: String,
    val artist: String,
    val artworkUri: String? = null,
    val elapsedTime: String,
    val totalDuration: String,
    val progress: Float,
    val isPlaying: Boolean,
    val isFavorite: Boolean,
    val shuffleEnabled: Boolean,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val queue: List<Track> = emptyList(),
    val error: ErrorPolicy.TrackError? = null,
    val sleepActive: Boolean = false,
    val audioEffectsActive: Boolean = false,
    val codec: String = "",
    val speed: Float = 1f,
    val pitchSemitones: Float = 0f,
    val abStartFraction: Float? = null,
    val abEndFraction: Float? = null,
    val sleepRemainingMs: Long = 0L,
    val sleepEndOfTrack: Boolean = false,
    val trackKey: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedFraction: Float = 0f,
    val canScrub: Boolean = true
)

/**
 * Customizable split-screen player (default 40% top controls / 60% bottom queue sheet):
 * dark dimmed blurred album-art backdrop on top paired with a draggable 24dp rounded-top
 * queue sheet adapting between #FFFFFF in light mode and dark charcoal in dark mode.
 */
@Composable
fun AtmosphericQueuePlayerLayout(
    uiState: AtmosphericQueueUiState,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onSeek: (Float) -> Unit,
    onTrackSelect: (Track) -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenTheme: () -> Unit,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenMenu: () -> Unit = {},
    onTrackOptions: (Track) -> Unit = {},
    onOpenSleep: () -> Unit = {},
    onAddToPlaylist: () -> Unit = {},
    onOpenQueue: () -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    onOpenAudioControls: () -> Unit = {},
    onBrowseLibrary: () -> Unit = {},
    onRetry: () -> Unit = {},
    onSkip: () -> Unit = {},
    upperRatio: Float = DEFAULT_UPPER_SPLIT_RATIO,
    onSplitRatioChange: (Float) -> Unit = {},
    showLyrics: Boolean = false,
    onSelectTab: (Boolean) -> Unit = {},
    lyricsContent: @Composable () -> Unit = {},
    coverShape: String = "ROUNDED",
    backdropBlur: Float = 0.60f,
    backdropDim: Float = 0.55f,
    artworkGlow: Boolean = true,
    swipeSkip: Boolean = true,
    seekbarHeight: String = "MEDIUM",
    cornerRadiusDp: Int = 16,
    onArtworkTap: (() -> Unit)? = null,
    onArtworkLongPress: (() -> Unit)? = null
) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    var liveUpperRatio by remember { mutableFloatStateOf(clampSplitUpperRatio(upperRatio)) }
    var isDraggingSplit by remember { mutableStateOf(false) }

    LaunchedEffect(upperRatio, isDraggingSplit) {
        if (!isDraggingSplit) {
            liveUpperRatio = clampSplitUpperRatio(upperRatio)
        }
    }

    val animatedUpperRatio by animateFloatAsState(
        targetValue = liveUpperRatio,
        animationSpec = if (isDraggingSplit || reducedMotion) snap() else spring(stiffness = Spring.StiffnessMediumLow),
        label = "split-screen-ratio"
    )
    val clampedUpperRatio = clampSplitUpperRatio(animatedUpperRatio)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color(0xFF0A0B0F),
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFF0A0B0F))
        ) {
            val totalHeightPx = with(LocalDensity.current) { maxHeight.toPx() }.coerceAtLeast(1f)

            SplitPlayerBackdrop(
                artworkUri = uiState.artworkUri,
                backdropBlur = backdropBlur,
                backdropDim = backdropDim,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight((clampedUpperRatio + 0.08f).coerceIn(0.46f, 1f))
            )

            Column(modifier = Modifier.fillMaxSize()) {
                UpperPlayerSection(
                    uiState = uiState,
                    showLyrics = showLyrics,
                    onSelectTab = onSelectTab,
                    lyricsContent = lyricsContent,
                    onPlayPauseClick = onPlayPauseClick,
                    onPreviousClick = onPreviousClick,
                    onNextClick = onNextClick,
                    onSeek = onSeek,
                    onToggleFavorite = onToggleFavorite,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    onOpenTheme = onOpenTheme,
                    onOpenMenu = onOpenMenu,
                    onCollapse = onCollapse,
                    onOpenSleep = onOpenSleep,
                    onAddToPlaylist = onAddToPlaylist,
                    onOpenQueue = onOpenQueue,
                    onOpenEqualizer = onOpenEqualizer,
                    onOpenAudioControls = onOpenAudioControls,
                    onRetry = onRetry,
                    onSkip = onSkip,
                    coverShape = coverShape,
                    artworkGlow = artworkGlow,
                    swipeSkip = swipeSkip,
                    seekbarHeight = seekbarHeight,
                    cornerRadiusDp = cornerRadiusDp,
                    onArtworkTap = onArtworkTap,
                    onArtworkLongPress = onArtworkLongPress,
                    modifier = Modifier
                        .weight(clampedUpperRatio)
                        .fillMaxWidth()
                )

                QueueSection(
                    tracks = uiState.queue,
                    upperRatio = clampedUpperRatio,
                    isDraggingSplit = isDraggingSplit,
                    onTrackSelect = onTrackSelect,
                    onTrackOptions = onTrackOptions,
                    onOpenQueue = onOpenQueue,
                    onBrowseLibrary = onBrowseLibrary,
                    onSplitDragStart = { isDraggingSplit = true },
                    onSplitDragDelta = { dragAmountPx ->
                        if (dragAmountPx.isFinite()) {
                            liveUpperRatio = clampSplitUpperRatio(liveUpperRatio + dragAmountPx / totalHeightPx)
                        }
                    },
                    onSplitDragEnd = {
                        isDraggingSplit = false
                        val (finalRatio, didSnap) = snapSplitUpperRatio(liveUpperRatio)
                        if (didSnap) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        liveUpperRatio = finalRatio
                        onSplitRatioChange(finalRatio)
                    },
                    onResetOrCycleRatio = { targetRatio ->
                        isDraggingSplit = false
                        val bounded = clampSplitUpperRatio(targetRatio)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        liveUpperRatio = bounded
                        onSplitRatioChange(bounded)
                    },
                    modifier = Modifier
                        .weight((1f - clampedUpperRatio).coerceAtLeast(0.28f))
                        .fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SplitPlayerBackdrop(
    artworkUri: String?,
    modifier: Modifier = Modifier,
    backdropBlur: Float = 0.60f,
    backdropDim: Float = 0.55f
) {
    val ctx = LocalContext.current
    val loadSize = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 256 else 96
    val cached = remember(artworkUri, loadSize) { artworkUri?.let { ArtworkLoader.getCached(it, loadSize) } }
    val knownMissing = remember(artworkUri) { artworkUri == null || ArtworkLoader.hasNoArtwork(artworkUri) }
    val artworkBitmap by produceState<Bitmap?>(cached, artworkUri, loadSize) {
        value = if (cached != null) {
            cached
        } else if (!knownMissing && artworkUri != null) {
            ArtworkLoader.load(ctx, artworkUri, loadSize)
        } else {
            null
        }
    }
    val clampedBlur = (if (backdropBlur.isFinite()) backdropBlur else 0.60f).coerceIn(0f, 1f)
    val blurRadiusDp = (clampedBlur * 44f).dp
    val clampedDim = (if (backdropDim.isFinite()) backdropDim else 0.55f).coerceIn(0.15f, 0.85f)

    val npStyle = com.pulse.player.ui.theme.LocalNowPlayingStyle.current
    val accent = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val secondary = androidx.compose.material3.MaterialTheme.colorScheme.secondary
    val tertiary = androidx.compose.material3.MaterialTheme.colorScheme.tertiary

    Box(modifier = modifier) {
        when (npStyle.backgroundStyle) {
            com.pulse.player.data.settings.NpBackgroundStyle.SOLID_AMOLED -> {
                Box(Modifier.fillMaxSize().background(Color.Black))
            }
            com.pulse.player.data.settings.NpBackgroundStyle.MESH_GRADIENT -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    accent.copy(alpha = 0.42f),
                                    tertiary.copy(alpha = 0.28f),
                                    secondary.copy(alpha = 0.24f),
                                    Color(0xFF07080B)
                                )
                            )
                        )
                )
            }
            com.pulse.player.data.settings.NpBackgroundStyle.AMBIENT_GLOW -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    accent.copy(alpha = 0.45f),
                                    Color(0xFF0A0B0F)
                                )
                            )
                        )
                )
            }
            com.pulse.player.data.settings.NpBackgroundStyle.BLURRED_ART -> {
                AtmosphericBackground(modifier = Modifier.fillMaxSize()) {}

                Crossfade(
                    targetState = artworkBitmap,
                    animationSpec = tween(450),
                    label = "split-artwork-backdrop"
                ) { bmp ->
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 1f else (1f - clampedBlur * 0.28f),
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadiusDp > 0.5.dp) {
                                        Modifier.blur(blurRadiusDp, BlurredEdgeTreatment.Rectangle)
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = (clampedDim * 0.92f).coerceIn(0.22f, 0.78f)),
                        0.45f to Color(0xFF0A0B0F).copy(alpha = (clampedDim + 0.08f).coerceIn(0.30f, 0.86f)),
                        1f to Color(0xFF07080B).copy(alpha = (clampedDim + 0.32f).coerceIn(0.68f, 0.96f))
                    )
                )
        )
    }
}
