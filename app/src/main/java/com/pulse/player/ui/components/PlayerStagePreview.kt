package com.pulse.player.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.player.data.settings.SeekStylePreset
import com.pulse.player.ui.buttons.ButtonPresetRegistry
import com.pulse.player.ui.screens.PlayerLayoutMode
import com.pulse.player.ui.themes.MountainSunset
import com.pulse.player.ui.themes.PlayerLayout
import com.pulse.player.ui.themes.PlayerThemes
import com.pulse.player.ui.themes.StarField
import com.pulse.player.ui.themes.WavesCanvas

/**
 * Miniature Now Playing stage shared by Customize Player and PlayerLayoutBottomSheet.
 * Reflects PlayerLayoutMode, PlayerTheme colors, ButtonPreset / Custom Button Order,
 * hiddenPlayerElements, SeekStylePreset, cornerRadiusDp, and active track state.
 */
@Composable
fun PlayerStagePreview(
    layoutMode: PlayerLayoutMode,
    themeColors: List<Color>,
    buttonPresetId: String,
    customButtonOrder: List<String>,
    hiddenPlayerElements: Set<String>,
    seekStyle: SeekStylePreset,
    cornerRadiusDp: Int,
    trackTitle: String,
    trackArtist: String,
    artworkUri: String?,
    isPlaying: Boolean,
    isFavorite: Boolean,
    modifier: Modifier = Modifier,
    splitUpperRatio: Float = 0.40f,
    coverShape: String = "ROUNDED",
    backdropBlur: Float = 0.60f,
    backdropDim: Float = 0.55f,
    artworkGlow: Boolean = true,
    seekbarHeight: String = "MEDIUM",
    highlightMode: CustomizePreviewTarget = CustomizePreviewTarget.PLAYER_STAGE
) {
    val buttonPreset = remember(buttonPresetId) { ButtonPresetRegistry.fromId(buttonPresetId) }
    val cardRadius = cornerRadiusDp.coerceIn(6, 24).dp
    val safeSplit = if (splitUpperRatio.isFinite()) splitUpperRatio else 0.40f
    val boundedSplit = safeSplit.coerceIn(0.35f, 0.72f)
    val upperPercent = (boundedSplit * 100f).toInt().coerceIn(35, 72)
    val sheetPercent = 100 - upperPercent
    val showLyricsTab = "lyrics_preview" !in hiddenPlayerElements
    val showSignalPath = "signal_path" !in hiddenPlayerElements
    val showSleep = "sleep_timer" !in hiddenPlayerElements
    val showFav = "favorite_heart" !in hiddenPlayerElements
    val showSeekLabels = "waveform_seek" !in hiddenPlayerElements
    val showQueue = "queue_preview" !in hiddenPlayerElements
    val backdropColors = themeColors.ifEmpty { listOf(Color(0xFF183B38), Color(0xFF071312)) }
    val splitLightSheet = Color.White
    val splitTextPrimary = Color(0xFF18181B)
    val artRadiusDp = when (coverShape) {
        "CIRCLE", "VINYL_DISC" -> 50.dp
        "SQUARE" -> 2.dp
        "POSTER" -> 6.dp
        else -> (cornerRadiusDp / 2).coerceIn(4, 14).dp
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(172.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(126.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.verticalGradient(backdropColors))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
        ) {
            when (layoutMode.layout) {
                PlayerLayout.STARRY -> StarField(Modifier.fillMaxSize())
                PlayerLayout.COAST -> WavesCanvas(Modifier.fillMaxSize())
                PlayerLayout.SHEET_QUEUE -> MountainSunset(Modifier.fillMaxSize())
                PlayerLayout.FROSTED_GLASS -> {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color(0xFF8BE2FF).copy(alpha = 0.42f), Color.Transparent),
                                    radius = 180f
                                )
                            )
                    )
                }
                else -> Unit
            }
            val safeBlur = (if (backdropBlur.isFinite()) backdropBlur else 0.60f).coerceIn(0f, 1f)
            val safeDim = (if (backdropDim.isFinite()) backdropDim else 0.55f).coerceIn(0.15f, 0.85f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                backdropColors.first().copy(alpha = (safeBlur * 0.25f)),
                                Color.Black.copy(alpha = (safeDim * 0.42f))
                            )
                        )
                    )
            )

            Column(modifier = Modifier.fillMaxSize()) {
                val isSplitLayout = layoutMode.layout == PlayerLayout.ATMOSPHERIC_QUEUE || layoutMode.layout == PlayerLayout.SHEET_QUEUE
                val upperWeight = if (isSplitLayout) boundedSplit else 1f
                val isCompactMiniSplit = isSplitLayout && boundedSplit < 0.48f
                Column(
                    modifier = Modifier
                        .weight(upperWeight)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = if (isCompactMiniSplit) 3.dp else 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.55f))
                        )
                        if (showLyricsTab) {
                            Text(
                                text = "Song | Lyrics",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 6.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Spacer(Modifier.width(20.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.55f))
                        )
                    }

                    if (!isCompactMiniSplit) {
                        val glowBorder = if (artworkGlow) PreviewAmber.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f)
                        when (layoutMode.layout) {
                            PlayerLayout.VINYL, PlayerLayout.ACOUSTIC, PlayerLayout.VINYL_TURNTABLE -> {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(if (layoutMode.layout == PlayerLayout.VINYL_TURNTABLE) Color(0xFF26170D) else Color(0xFF141418))
                                        .border(2.dp, if (layoutMode.layout == PlayerLayout.VINYL_TURNTABLE) PreviewAmber.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.25f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Artwork(uri = artworkUri, size = 20.dp, radius = 10.dp, px = 64)
                                }
                            }

                            PlayerLayout.MINIMAL_DARK, PlayerLayout.MINIMAL_TYPOGRAPHY -> {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    if (layoutMode.layout == PlayerLayout.MINIMAL_TYPOGRAPHY) {
                                        Text("STUDIO", color = Color.White.copy(alpha = 0.65f), fontSize = 6.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (showSignalPath) {
                                        MiniPill(text = "FLAC", accent = PreviewAmber)
                                    }
                                }
                            }

                            PlayerLayout.SPLIT_ARTWORK_LEFT -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .padding(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Artwork(uri = artworkUri, size = 28.dp, radius = artRadiusDp, px = 96)
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(trackTitle, color = Color.White, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (showSignalPath) MiniPill(text = "HI-FI", accent = PreviewAmber)
                                    }
                                }
                            }

                            PlayerLayout.COMPACT_CARD -> {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, glowBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Artwork(uri = artworkUri, size = 30.dp, radius = artRadiusDp, px = 96)
                                        MiniPill(text = "CARD", accent = PreviewAmber)
                                    }
                                }
                            }

                            PlayerLayout.WAVEFORM_STUDIO -> {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, glowBorder, RoundedCornerShape(10.dp))
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Artwork(uri = artworkUri, size = 32.dp, radius = artRadiusDp, px = 96)
                                        MiniPill(text = "WAVE", accent = PreviewAmber)
                                    }
                                }
                            }

                            PlayerLayout.FROSTED_GLASS -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.36f))
                                ) {
                                    Box(
                                        modifier = Modifier.padding(6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Artwork(uri = artworkUri, size = 36.dp, radius = artRadiusDp, px = 96)
                                    }
                                }
                            }

                            else -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Artwork(
                                        uri = artworkUri,
                                        size = if (layoutMode.layout == PlayerLayout.ATMOSPHERIC_QUEUE) 28.dp else 36.dp,
                                        radius = artRadiusDp,
                                        px = 96,
                                        modifier = Modifier.border(1.dp, glowBorder, RoundedCornerShape(artRadiusDp))
                                    )
                                    if (showSignalPath || showSleep) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            if (showSignalPath) MiniPill(text = "HQ", accent = PreviewAmber)
                                            if (showSleep) MiniPill(text = "15m", accent = Color(0xFF7BE0AD))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isCompactMiniSplit) {
                                Artwork(uri = artworkUri, size = 11.dp, radius = 3.dp, px = 48)
                            }
                            Text(
                                text = trackTitle,
                                color = Color.White,
                                fontSize = if (isCompactMiniSplit) 7.5.sp else 8.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (showSeekLabels) {
                            Spacer(Modifier.height(if (isCompactMiniSplit) 2.dp else 3.dp))
                            MiniSeekGraphic(
                                style = seekStyle,
                                accent = if (layoutMode.layout == PlayerLayout.NAMIDA) PreviewAmber else Color.White
                            )
                        }
                        Spacer(Modifier.height(if (isCompactMiniSplit) 2.dp else 4.dp))
                        MiniTransportVisual(
                            layout = buttonPreset.layout,
                            isPlaying = isPlaying,
                            showFavorite = showFav,
                            isFavorite = isFavorite,
                            customButtons = customButtonOrder
                        )
                    }
                }

                if (isSplitLayout) {
                    Box(
                        modifier = Modifier
                            .weight((1f - upperWeight).coerceAtLeast(0.28f))
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                            .background(splitLightSheet)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .width(18.dp)
                                    .height(2.dp)
                                    .clip(CircleShape)
                                    .background(splitTextPrimary.copy(alpha = 0.25f))
                            )
                            if (showQueue) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(PreviewAmber.copy(alpha = 0.14f))
                                        .padding(horizontal = 5.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(PreviewAmber.copy(alpha = 0.28f))
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = trackTitle,
                                        color = PreviewAmber,
                                        fontSize = 7.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Text(
                                    text = "Queue preview hidden",
                                    color = splitTextPrimary.copy(alpha = 0.45f),
                                    fontSize = 7.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = layoutMode.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$trackTitle · $trackArtist",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            when (highlightMode) {
                CustomizePreviewTarget.BUTTONS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Preset: ${buttonPreset.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            customButtonOrder.take(5).forEach { name ->
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = buttonIconForName(name),
                                        contentDescription = name,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${customButtonOrder.size} custom buttons ordered",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                CustomizePreviewTarget.ELEMENTS -> {
                    val visibleCount = 6 - listOf(
                        "signal_path", "sleep_timer", "favorite_heart",
                        "waveform_seek", "lyrics_preview", "queue_preview"
                    ).count { it in hiddenPlayerElements }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "$visibleCount of 6 elements visible",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ElementStatusDot("Art/Sig", showSignalPath)
                            ElementStatusDot("Heart", showFav)
                            ElementStatusDot("Seek", showSeekLabels)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ElementStatusDot("Lyrics", showLyricsTab)
                            ElementStatusDot("Sleep", showSleep)
                            ElementStatusDot("Queue", showQueue)
                        }
                    }
                }

                else -> {
                    val isSplit = layoutMode.layout == PlayerLayout.ATMOSPHERIC_QUEUE || layoutMode.layout == PlayerLayout.SHEET_QUEUE
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val activeThemeName = PlayerThemes.firstOrNull { it.layout == layoutMode.layout }?.name ?: layoutMode.displayName
                        MiniSpecBadge(
                            text = if (isSplit) "Split: $upperPercent% / $sheetPercent% · $activeThemeName" else "Theme: $activeThemeName",
                            shapeRadius = cardRadius
                        )
                        MiniSpecBadge("Buttons: ${buttonPreset.name} · Seek: ${seekStyle.label}", shapeRadius = cardRadius)
                    }
                }
            }
        }
    }
}
