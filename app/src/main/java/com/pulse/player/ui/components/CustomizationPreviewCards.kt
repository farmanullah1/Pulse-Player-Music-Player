package com.pulse.player.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.player.data.settings.ColorSource
import com.pulse.player.data.settings.FontStylePreset
import com.pulse.player.data.settings.SeekStylePreset
import com.pulse.player.data.settings.ThemeMode
import com.pulse.player.playback.PlaybackUiState
import com.pulse.player.ui.screens.PlayerLayoutMode
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.themes.PlayerThemes

enum class CustomizePreviewTarget(val label: String) {
    PLAYER_STAGE("Player Stage"),
    BUTTONS("Buttons & Controls"),
    ELEMENTS("Visible Elements"),
    COLORS_AND_SKINS("App Surface & Skins"),
    HOME_AND_LIBRARY("Home & Library")
}

/**
 * Sticky collapsible preview header for Customize Player.
 * Automatically adapts what it displays to the active customization tab and live track.
 */
@Composable
fun LiveCustomizePreviewCard(
    target: CustomizePreviewTarget,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onOpenFullPlayer: () -> Unit,
    layoutMode: PlayerLayoutMode,
    playerThemeId: String,
    buttonPresetId: String,
    customButtonOrder: List<String>,
    hiddenPlayerElements: Set<String>,
    seekStyle: SeekStylePreset,
    themeMode: ThemeMode,
    skinId: String,
    wallpaperPath: String?,
    colorSource: ColorSource,
    seedColor: Int,
    artworkAccent: Color,
    cornerRadiusDp: Int,
    fontStyle: FontStylePreset,
    forYouSectionOrder: List<String>,
    hiddenForYouSections: Set<String>,
    albumGridColumns: Int,
    listDensity: Int,
    playbackState: PlaybackUiState,
    isFavorite: Boolean,
    splitUpperRatio: Float = 0.40f,
    coverShape: String = "ROUNDED",
    backdropBlur: Float = 0.60f,
    backdropDim: Float = 0.55f,
    artworkGlow: Boolean = true,
    seekbarHeight: String = "MEDIUM",
    modifier: Modifier = Modifier
) {
    val trackTitle = playbackState.title.ifBlank { "Pulse Horizon" }
    val trackArtist = playbackState.artist.ifBlank { "Pulse Studio" }
    val activePlayerTheme = remember(playerThemeId) {
        PlayerThemes.firstOrNull { it.id == playerThemeId } ?: PlayerThemes.first()
    }
    val reducedMotion = LocalReducedMotion.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("customize_live_preview_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "LIVE PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "· ${target.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!expanded) {
                        Text(
                            text = "$trackTitle · ${layoutMode.displayName} · ${fontStyle.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                TextButton(
                    onClick = onOpenFullPlayer,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("preview_open_player_button")
                ) {
                    Icon(Icons.Rounded.OpenInFull, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open Player", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                IconButton(
                    onClick = onToggleExpanded,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("customize_preview_toggle")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) "Collapse preview" else "Expand preview",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                ) {
                    AnimatedContent(
                        targetState = target,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "customize-preview-mode"
                    ) { mode ->
                        when (mode) {
                            CustomizePreviewTarget.PLAYER_STAGE,
                            CustomizePreviewTarget.BUTTONS,
                            CustomizePreviewTarget.ELEMENTS -> {
                                PlayerStagePreview(
                                    layoutMode = layoutMode,
                                    themeColors = activePlayerTheme.colors,
                                    buttonPresetId = buttonPresetId,
                                    customButtonOrder = customButtonOrder,
                                    hiddenPlayerElements = hiddenPlayerElements,
                                    seekStyle = seekStyle,
                                    cornerRadiusDp = cornerRadiusDp,
                                    trackTitle = trackTitle,
                                    trackArtist = trackArtist,
                                    artworkUri = playbackState.artworkUri,
                                    isPlaying = playbackState.isPlaying,
                                    isFavorite = isFavorite,
                                    splitUpperRatio = splitUpperRatio,
                                    coverShape = coverShape,
                                    backdropBlur = backdropBlur,
                                    backdropDim = backdropDim,
                                    artworkGlow = artworkGlow,
                                    seekbarHeight = seekbarHeight,
                                    highlightMode = mode
                                )
                            }

                            CustomizePreviewTarget.COLORS_AND_SKINS -> {
                                SurfaceSkinPreview(
                                    themeMode = themeMode,
                                    skinId = skinId,
                                    wallpaperPath = wallpaperPath,
                                    colorSource = colorSource,
                                    seedColor = seedColor,
                                    artworkAccent = artworkAccent,
                                    cornerRadiusDp = cornerRadiusDp,
                                    fontStyle = fontStyle,
                                    trackTitle = trackTitle,
                                    trackArtist = trackArtist,
                                    artworkUri = playbackState.artworkUri,
                                    isPlaying = playbackState.isPlaying
                                )
                            }

                            CustomizePreviewTarget.HOME_AND_LIBRARY -> {
                                LibraryLayoutPreview(
                                    sectionOrder = forYouSectionOrder,
                                    hiddenSections = hiddenForYouSections,
                                    gridColumns = albumGridColumns,
                                    listDensity = listDensity,
                                    cornerRadiusDp = cornerRadiusDp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
