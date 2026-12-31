package com.pulse.player.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulse.player.data.settings.AlbumsLayoutStyle
import com.pulse.player.data.settings.ArtworkRadiusMode
import com.pulse.player.data.settings.BottomBarStyle
import com.pulse.player.data.settings.CardSurfaceStyle
import com.pulse.player.data.settings.IconStylePreset
import com.pulse.player.data.settings.NpArtworkShape
import com.pulse.player.data.settings.NpPlayButtonShape
import com.pulse.player.data.settings.PersonalizationSanitizer
import com.pulse.player.data.settings.TopBarStyle
import com.pulse.player.ui.theme.LocalAlbumGridColumns
import com.pulse.player.ui.theme.LocalCardStyle
import com.pulse.player.ui.theme.LocalChromeConfig
import com.pulse.player.ui.theme.LocalColorEngineConfig
import com.pulse.player.ui.theme.LocalHeroGreetingName
import com.pulse.player.ui.theme.LocalNowPlayingStyle
import com.pulse.player.ui.theme.LocalScreenLayoutConfig
import com.pulse.player.ui.theme.LocalTrackRowConfig
import com.pulse.player.ui.theme.LocalTypographyComfort
import com.pulse.player.ui.theme.WithScreenAccent

private data class MiniPreviewTab(
    val label: String,
    val screenKey: String,
    val icon: ImageVector,
    val outlinedIcon: ImageVector
)

private val previewTabs = listOf(
    MiniPreviewTab("Home", "home", Icons.Rounded.Home, Icons.Outlined.Home),
    MiniPreviewTab("Songs", "library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    MiniPreviewTab("Albums", "library", Icons.Rounded.Album, Icons.Outlined.Album),
    MiniPreviewTab("Player", "player", Icons.Rounded.MusicNote, Icons.Outlined.MusicNote)
)

@Composable
internal fun LiveMiniAppPreviewCard(
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    val selected = previewTabs.getOrElse(activeTab) { previewTabs[0] }
    val chrome = LocalChromeConfig.current
    val comfort = LocalTypographyComfort.current
    val colorEngine = LocalColorEngineConfig.current
    val cardStyle = LocalCardStyle.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_mini_preview_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("live_mini_preview_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Visibility,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (comfort.uppercaseSectionLabels) "LIVE PREVIEW" else "Live Preview",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap tabs to inspect ${chrome.bottomBarStyle.label} · ${chrome.topBarStyle.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (colorEngine.highContrastText) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "HC",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse live preview" else "Expand live preview",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                WithScreenAccent(selected.screenKey) {
                    val primary = MaterialTheme.colorScheme.primary
                    val secondary = MaterialTheme.colorScheme.secondary
                    val bg = MaterialTheme.colorScheme.background
                    val cardContainer = when (cardStyle) {
                        CardSurfaceStyle.ELEVATED -> MaterialTheme.colorScheme.surfaceContainerHigh
                        CardSurfaceStyle.OUTLINED -> MaterialTheme.colorScheme.surface
                        CardSurfaceStyle.FLAT -> MaterialTheme.colorScheme.surfaceContainerLow
                        CardSurfaceStyle.TONAL_GLASS -> primary.copy(alpha = 0.14f)
                    }
                    val cardBorder = when (cardStyle) {
                        CardSurfaceStyle.OUTLINED -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        CardSurfaceStyle.TONAL_GLASS -> BorderStroke(1.dp, primary.copy(alpha = 0.30f))
                        else -> null
                    }
                    val topBarHeight = when (chrome.topBarStyle) {
                        TopBarStyle.STANDARD -> 34.dp
                        TopBarStyle.COMPACT -> 28.dp
                        TopBarStyle.MINIMAL -> 22.dp
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        bg,
                                        bg.copy(alpha = 0.96f),
                                        primary.copy(alpha = 0.08f)
                                    )
                                )
                            )
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Top bar preview
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(topBarHeight)
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selected.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (chrome.topBarStyle != TopBarStyle.MINIMAL) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val visibleIcons = chrome.headerShortcutOrder
                                            .filterNot { it in chrome.hiddenHeaderShortcuts }
                                            .take(3)
                                        visibleIcons.forEach { key ->
                                            val ic = when (key) {
                                                "search" -> Icons.Rounded.Search
                                                "settings" -> Icons.Rounded.Settings
                                                else -> Icons.Rounded.MusicNote
                                            }
                                            Icon(
                                                imageVector = ic,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Screen body preview
                            val bodyPadV = (8f * comfort.spacingScale.multiplier).dp
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 108.dp)
                                    .padding(horizontal = 10.dp, vertical = bodyPadV)
                            ) {
                                when (activeTab) {
                                    0 -> PreviewHomeBody(primary, secondary, cardContainer, cardBorder, comfort.uppercaseSectionLabels)
                                    1 -> PreviewSongsBody(primary, cardContainer, cardBorder)
                                    2 -> PreviewAlbumsBody(primary, secondary, cardContainer, cardBorder)
                                    else -> PreviewPlayerBody(primary, secondary)
                                }
                            }

                            // Mini-player strip when not on Player tab
                            if (activeTab != 3) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(previewArtworkShape(LocalScreenLayoutConfig.current.artworkRadiusMode))
                                                .background(Brush.linearGradient(listOf(primary, secondary)))
                                        )
                                        Text(
                                            text = "Midnight Echo",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(Icons.Rounded.PlayArrow, null, tint = primary, modifier = Modifier.size(16.dp))
                                        Icon(Icons.Rounded.SkipNext, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }

                            // Interactive Bottom Bar preview
                            val barModifier = when (chrome.bottomBarStyle) {
                                BottomBarStyle.DOCKED -> Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                BottomBarStyle.FLOATING_PILL -> Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.95f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                BottomBarStyle.COMPACT_ICONS -> Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                                    .padding(horizontal = 12.dp)
                            }
                            Row(
                                modifier = barModifier,
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                previewTabs.forEachIndexed { idx, tab ->
                                    val isSel = idx == activeTab
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(CircleShape)
                                            .clickable { activeTab = idx }
                                            .testTag("live_preview_tab_${tab.label.lowercase()}"),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (isSel) primary.copy(alpha = 0.2f) else Color.Transparent)
                                                .padding(horizontal = 10.dp, vertical = 3.dp)
                                        ) {
                                            val previewIconSize = if (comfort.iconStyle == IconStylePreset.BOLD) 19.dp else 16.dp
                                            val previewIcon = if (!isSel && comfort.iconStyle == IconStylePreset.OUTLINED) tab.outlinedIcon else tab.icon
                                            Icon(
                                                imageVector = previewIcon,
                                                contentDescription = "Preview ${tab.label}",
                                                tint = if (isSel) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(previewIconSize)
                                            )
                                        }
                                        if (chrome.bottomBarStyle != BottomBarStyle.COMPACT_ICONS) {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSel) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun previewArtworkShape(mode: ArtworkRadiusMode): Shape = when (mode) {
    ArtworkRadiusMode.MATCH_GLOBAL -> MaterialTheme.shapes.small
    ArtworkRadiusMode.SHARP -> RoundedCornerShape(3.dp)
    ArtworkRadiusMode.ROUNDED -> RoundedCornerShape(10.dp)
    ArtworkRadiusMode.CIRCLE -> CircleShape
}

@Composable
private fun PreviewHomeBody(
    primary: Color,
    secondary: Color,
    cardContainer: Color,
    cardBorder: BorderStroke?,
    uppercaseLabels: Boolean
) {
    val name = PersonalizationSanitizer.sanitizeGreetingName(LocalHeroGreetingName.current)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = cardContainer,
            border = cardBorder
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(primary, secondary)))
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (name.isNotBlank()) "Evening, $name" else "Good evening",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (uppercaseLabels) "QUICK RESUME" else "Quick Resume",
                        style = MaterialTheme.typography.labelSmall,
                        color = primary
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Daily Mix", "Favorites").forEachIndexed { i, title ->
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small,
                    color = cardContainer,
                    border = cardBorder
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (i == 0) primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewSongsBody(
    primary: Color,
    cardContainer: Color,
    cardBorder: BorderStroke?
) {
    val rowCfg = LocalTrackRowConfig.current
    val artShape = previewArtworkShape(LocalScreenLayoutConfig.current.artworkRadiusMode)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(Triple("Solar Drift", "Aurora Line", "FLAC"), Triple("Paper Skies", "Harbor", "3:42")).forEachIndexed { i, (t, a, badge) ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = cardContainer,
                border = cardBorder
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (rowCfg.showArtwork) {
                        Box(
                            Modifier
                                .size(24.dp)
                                .clip(artShape)
                                .background(primary.copy(alpha = if (i == 0) 0.55f else 0.28f))
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(t, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (rowCfg.showAlbum) {
                            Text(a, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (rowCfg.showCodecBadge && i == 0) {
                        Text(badge, style = MaterialTheme.typography.labelSmall, color = primary, fontWeight = FontWeight.Bold)
                    } else if (rowCfg.showDuration && i == 1) {
                        Text(badge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (rowCfg.showFavorite) {
                        Icon(Icons.Rounded.Favorite, null, tint = if (i == 0) primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewAlbumsBody(
    primary: Color,
    secondary: Color,
    cardContainer: Color,
    cardBorder: BorderStroke?
) {
    val screenLayout = LocalScreenLayoutConfig.current
    val cols = LocalAlbumGridColumns.current.coerceIn(2, 4)
    val artShape = previewArtworkShape(screenLayout.artworkRadiusMode)
    if (screenLayout.albumsLayoutStyle == AlbumsLayoutStyle.LIST) {
        PreviewSongsBody(primary, cardContainer, cardBorder)
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(cols.coerceAtMost(3)) { idx ->
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small,
                    color = cardContainer,
                    border = cardBorder
                ) {
                    Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.45f)
                                .clip(artShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            primary.copy(alpha = 0.45f + idx * 0.14f),
                                            secondary.copy(alpha = 0.45f)
                                        )
                                    )
                                )
                        )
                        if (screenLayout.albumsShowMetadata) {
                            Text("Album ${idx + 1}", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewPlayerBody(primary: Color, secondary: Color) {
    val npStyle = LocalNowPlayingStyle.current
    val artShape: Shape = when (npStyle.artworkShape) {
        NpArtworkShape.CIRCLE, NpArtworkShape.VINYL -> CircleShape
        NpArtworkShape.SQUARE -> RoundedCornerShape(4.dp)
        NpArtworkShape.ROUNDED -> RoundedCornerShape(14.dp)
    }
    val playShape: Shape = when (npStyle.playButtonShape) {
        NpPlayButtonShape.CIRCLE -> CircleShape
        NpPlayButtonShape.SQUIRCLE -> RoundedCornerShape(10.dp)
        NpPlayButtonShape.ROUNDED_SQUARE -> RoundedCornerShape(8.dp)
        NpPlayButtonShape.CAPSULE -> RoundedCornerShape(18.dp)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(artShape)
                .background(Brush.radialGradient(listOf(primary, secondary.copy(alpha = 0.7f))))
        ) {
            if (npStyle.artworkShape == NpArtworkShape.VINYL) {
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background)
                        .align(Alignment.Center)
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Midnight Echo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Live · ${npStyle.backgroundStyle.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(width = if (npStyle.playButtonShape == NpPlayButtonShape.CAPSULE) 44.dp else 32.dp, height = 32.dp)
                        .clip(playShape)
                        .background(primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(0.55f)
                            .height(4.dp)
                            .background(primary)
                    )
                }
            }
        }
    }
}
