package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.AnimationSpeedPreset
import com.pulse.player.data.settings.CardSurfaceStyle
import com.pulse.player.data.settings.NavTransitionStyle
import com.pulse.player.data.settings.NpArtworkShape
import com.pulse.player.data.settings.NpBackgroundStyle
import com.pulse.player.data.settings.NpPlayButtonShape
import com.pulse.player.data.settings.PersonalizationSanitizer
import com.pulse.player.data.settings.SettingsStore
import com.pulse.player.data.settings.ShakeSensitivity
import com.pulse.player.data.settings.TrackRowDensity
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel
import android.hardware.Sensor
import android.hardware.SensorManager
import android.content.Context

@Composable
internal fun ResetSectionButton(
    label: String = "Reset Section Defaults",
    testTag: String,
    onReset: () -> Unit
) {
    OutlinedButton(
        onClick = onReset,
        shape = CircleShape,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun PersonalizationSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

internal fun forYouSectionDisplayName(key: String): String = when (key) {
    "resume" -> "Resume Listening"
    "actions" -> "Quick Actions"
    "widgets" -> "Library Counters"
    "smart_tracks" -> "Smart Tracks"
    "daily_mix" -> "Daily Mix"
    "lost_memories" -> "Lost Memories"
    "underrated" -> "Underrated Gems"
    "recent" -> "Recently Added"
    "top_picks" -> "Top Picks"
    else -> key.replace("_", " ").replaceFirstChar { it.uppercase() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonalizationLayoutPanel(vm: MainViewModel) {
    val greetingName by vm.heroGreetingName.collectAsStateWithLifecycle()
    val homeTabs by vm.homeTabsList.collectAsStateWithLifecycle()
    val startTab by vm.defaultStartTab.collectAsStateWithLifecycle()
    val forYouOrder by vm.forYouSectionOrder.collectAsStateWithLifecycle()
    val hiddenForYou by vm.hiddenForYouSections.collectAsStateWithLifecycle()

    var draftName by remember(greetingName) { mutableStateOf(greetingName) }
    val allTabs = SettingsStore.DEFAULT_HOME_TABS
    val mergedTabs = remember(homeTabs) {
        homeTabs.filter { it in allTabs } + allTabs.filterNot { it in homeTabs }
    }
    val visibleSet = remember(homeTabs) { homeTabs.toSet() }
    val mergedForYou = remember(forYouOrder) {
        val defaults = SettingsStore.DEFAULT_FOR_YOU_SECTIONS
        forYouOrder.filter { it in defaults } + defaults.filterNot { it in forYouOrder }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsSectionCard {
            Text("Greeting Banner Name", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f)) {
                        val previewTitle = if (draftName.isNotBlank()) {
                            "Good morning, ${PersonalizationSanitizer.sanitizeGreetingName(draftName)}"
                        } else {
                            "Good morning"
                        }
                        Text(previewTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Live hero greeting preview", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            OutlinedTextField(
                value = draftName,
                onValueChange = { next ->
                    val clamped = next.take(PersonalizationSanitizer.MAX_GREETING_NAME_LENGTH)
                    draftName = clamped
                    vm.setHeroGreetingName(clamped)
                },
                label = { Text("Your name (optional, max 24 chars)") },
                placeholder = { Text("Leave blank for default greeting") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("pers_greeting_name_input")
            )
        }

        SettingsSectionCard {
            Text("Bottom Tabs Order & Start Tab", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Toggle visibility, reorder tabs, and pick which tab opens on launch. At least one tab stays visible.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            mergedTabs.forEachIndexed { idx, tab ->
                val isVisible = tab in visibleSet
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isVisible,
                        onCheckedChange = { checked ->
                            val updated = if (checked) {
                                mergedTabs.filter { it in visibleSet || it == tab }
                            } else {
                                if (visibleSet.size > 1) homeTabs.filterNot { it == tab } else homeTabs
                            }
                            vm.setHomeTabsSafe(updated)
                        },
                        modifier = Modifier.testTag("pers_tab_toggle_${tab.lowercase().replace(" ", "_")}")
                    )
                    Text(tab, style = MaterialTheme.typography.bodyMedium, fontWeight = if (isVisible) FontWeight.SemiBold else FontWeight.Normal, color = if (isVisible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    IconButton(
                        enabled = idx > 0 && isVisible,
                        onClick = {
                            val visIdx = homeTabs.indexOf(tab)
                            if (visIdx > 0) {
                                val next = homeTabs.toMutableList()
                                next.removeAt(visIdx)
                                next.add(visIdx - 1, tab)
                                vm.setHomeTabsSafe(next)
                            }
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move $tab up")
                    }
                    IconButton(
                        enabled = idx < mergedTabs.lastIndex && isVisible,
                        onClick = {
                            val visIdx = homeTabs.indexOf(tab)
                            if (visIdx >= 0 && visIdx < homeTabs.lastIndex) {
                                val next = homeTabs.toMutableList()
                                next.removeAt(visIdx)
                                next.add(visIdx + 1, tab)
                                vm.setHomeTabsSafe(next)
                            }
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move $tab down")
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Default Start Tab", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                homeTabs.forEach { tab ->
                    FilterChip(
                        selected = tab.equals(startTab, ignoreCase = true),
                        onClick = { vm.setDefaultStartTab(tab) },
                        label = { Text(tab) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pers_start_tab_${tab.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }

        SettingsSectionCard {
            Text("For You Sections", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Reorder or hide sections on the For You screen.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            mergedForYou.forEachIndexed { idx, key ->
                val isVisible = key !in hiddenForYou
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { vm.setForYouSectionVisible(key, !isVisible) },
                        modifier = Modifier.size(48.dp).testTag("pers_foryou_vis_$key")
                    ) {
                        Icon(
                            imageVector = if (isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = if (isVisible) "Hide section" else "Show section",
                            tint = if (isVisible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = forYouSectionDisplayName(key),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isVisible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = idx > 0,
                        onClick = {
                            val next = mergedForYou.toMutableList()
                            next.removeAt(idx)
                            next.add(idx - 1, key)
                            vm.setForYouSectionOrder(next)
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                    }
                    IconButton(
                        enabled = idx < mergedForYou.lastIndex,
                        onClick = {
                            val next = mergedForYou.toMutableList()
                            next.removeAt(idx)
                            next.add(idx + 1, key)
                            vm.setForYouSectionOrder(next)
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                    }
                }
            }
            ResetSectionButton(
                label = "Reset Layout Defaults",
                testTag = "pers_reset_layout_button",
                onReset = {
                    draftName = ""
                    vm.resetLayoutDefaults()
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonalizationLookAndRowsPanel(vm: MainViewModel) {
    val cornerRadius by vm.cornerRadiusDp.collectAsStateWithLifecycle()
    val cardStyle by vm.cardSurfaceStyle.collectAsStateWithLifecycle()
    val rowDensity by vm.trackRowDensity.collectAsStateWithLifecycle()
    val showAlbum by vm.showRowAlbum.collectAsStateWithLifecycle()
    val showDuration by vm.showRowDuration.collectAsStateWithLifecycle()
    val showCodec by vm.showRowCodecBadge.collectAsStateWithLifecycle()
    val showArt by vm.showRowArtwork.collectAsStateWithLifecycle()
    val showFav by vm.showRowFavorite.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsSectionCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Corner Roundness", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("${cornerRadius}dp", style = MaterialTheme.typography.labelLarge.merge(TabularMono), fontWeight = FontWeight.Bold)
            }
            Slider(
                value = cornerRadius.toFloat(),
                onValueChange = { vm.setCornerRadius(it.toInt()) },
                valueRange = 0f..32f,
                modifier = Modifier.fillMaxWidth().testTag("pers_corner_radius_slider")
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Sharp" to 4, "Balanced" to 16, "Soft" to 24, "Pill" to 30).forEach { (label, dp) ->
                    FilterChip(
                        selected = cornerRadius == dp,
                        onClick = { vm.setCornerRadius(dp) },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Card Surface Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CardSurfaceStyle.entries.forEach { style ->
                    FilterChip(
                        selected = cardStyle == style,
                        onClick = { vm.setCardSurfaceStyle(style) },
                        label = { Text(style.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pers_card_style_${style.id.lowercase()}")
                    )
                }
            }
            val previewShape = RoundedCornerShape(cornerRadius.dp)
            val (previewColor, previewBorder, previewElev) = when (cardStyle) {
                CardSurfaceStyle.ELEVATED -> Triple(MaterialTheme.colorScheme.surfaceContainerHigh, null, 6.dp)
                CardSurfaceStyle.OUTLINED -> Triple(MaterialTheme.colorScheme.surface, BorderStroke(1.dp, MaterialTheme.colorScheme.outline), 0.dp)
                CardSurfaceStyle.FLAT -> Triple(MaterialTheme.colorScheme.surfaceContainer, null, 0.dp)
                CardSurfaceStyle.TONAL_GLASS -> Triple(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f), BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)), 0.dp)
            }
            Surface(
                shape = previewShape,
                color = previewColor,
                border = previewBorder,
                tonalElevation = previewElev,
                shadowElevation = previewElev,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f)) {
                        Text("Live Card Preview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${cardStyle.label} · ${cornerRadius}dp radius", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        SettingsSectionCard {
            Text("Song Row Density & Badges", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TrackRowDensity.entries.forEach { d ->
                    FilterChip(
                        selected = rowDensity == d,
                        onClick = { vm.setTrackRowDensity(d) },
                        label = { Text(d.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pers_row_density_${d.id.lowercase()}")
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = rowDensity.minHeightDp.dp)
                        .padding(horizontal = 12.dp, vertical = rowDensity.verticalPaddingDp.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showArt) {
                        Box(
                            modifier = Modifier
                                .size(rowDensity.artworkSizeDp.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Midnight Echoes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        val sub = if (showAlbum) "Solaris · Night Drive" else "Solaris"
                        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (showCodec) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Text("FLAC", style = MaterialTheme.typography.labelSmall.merge(TabularMono), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                        }
                    }
                    if (showFav) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp).padding(end = 2.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    if (showDuration) {
                        Text("3:42", style = MaterialTheme.typography.labelSmall.merge(TabularMono), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            PersonalizationSwitchRow("Show Artwork Thumbnail", checked = showArt, testTag = "pers_toggle_row_artwork", onCheckedChange = vm::setShowRowArtwork)
            PersonalizationSwitchRow("Show Album Name", checked = showAlbum, testTag = "pers_toggle_row_album", onCheckedChange = vm::setShowRowAlbum)
            PersonalizationSwitchRow("Show Format / Hi-Res Badge", checked = showCodec, testTag = "pers_toggle_row_codec", onCheckedChange = vm::setShowRowCodecBadge)
            PersonalizationSwitchRow("Show Duration", checked = showDuration, testTag = "pers_toggle_row_duration", onCheckedChange = vm::setShowRowDuration)
            PersonalizationSwitchRow("Show Favorite Heart", checked = showFav, testTag = "pers_toggle_row_favorite", onCheckedChange = vm::setShowRowFavorite)
            ResetSectionButton(
                label = "Reset Look & Row Defaults",
                testTag = "pers_reset_look_button",
                onReset = vm::resetCardStyleDefaults
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonalizationNowPlayingPanel(vm: MainViewModel) {
    val artShape by vm.npArtworkShape.collectAsStateWithLifecycle()
    val playShape by vm.npPlayButtonShape.collectAsStateWithLifecycle()
    val bgStyle by vm.npBackgroundStyle.collectAsStateWithLifecycle()

    val primary = MaterialTheme.colorScheme.primary
    val previewBgBrush = when (bgStyle) {
        NpBackgroundStyle.BLURRED_ART -> Brush.verticalGradient(listOf(primary.copy(alpha = 0.28f), MaterialTheme.colorScheme.surfaceContainerHigh))
        NpBackgroundStyle.MESH_GRADIENT -> Brush.linearGradient(listOf(primary.copy(alpha = 0.34f), MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f), MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)))
        NpBackgroundStyle.SOLID_AMOLED -> Brush.verticalGradient(listOf(Color.Black, Color.Black))
        NpBackgroundStyle.AMBIENT_GLOW -> Brush.radialGradient(listOf(primary.copy(alpha = 0.42f), MaterialTheme.colorScheme.surfaceContainerLowest))
    }
    val previewArtShape: Shape = when (artShape) {
        NpArtworkShape.ROUNDED -> RoundedCornerShape(18.dp)
        NpArtworkShape.SQUARE -> RoundedCornerShape(4.dp)
        NpArtworkShape.CIRCLE, NpArtworkShape.VINYL -> CircleShape
    }
    val previewPlayShape: Shape = when (playShape) {
        NpPlayButtonShape.CIRCLE -> CircleShape
        NpPlayButtonShape.SQUIRCLE -> RoundedCornerShape(18.dp)
        NpPlayButtonShape.ROUNDED_SQUARE -> RoundedCornerShape(10.dp)
        NpPlayButtonShape.CAPSULE -> RoundedCornerShape(50)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsSectionCard {
            Text("Live Player Preview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(previewBgBrush)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(previewArtShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .then(
                                if (artShape == NpArtworkShape.VINYL) {
                                    Modifier.border(6.dp, Color.Black.copy(alpha = 0.72f), CircleShape)
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = primary, modifier = Modifier.size(34.dp))
                        if (artShape == NpArtworkShape.VINYL) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.background)
                                    .border(1.dp, primary.copy(alpha = 0.7f), CircleShape)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(artShape.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (bgStyle == NpBackgroundStyle.SOLID_AMOLED) Color.White else MaterialTheme.colorScheme.onSurface)
                        Surface(
                            shape = previewPlayShape,
                            color = primary,
                            modifier = Modifier.size(
                                width = if (playShape == NpPlayButtonShape.CAPSULE) 72.dp else 52.dp,
                                height = 52.dp
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                }
            }
        }

        SettingsSectionCard {
            Text("Artwork Shape", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                NpArtworkShape.entries.forEach { shape ->
                    FilterChip(
                        selected = artShape == shape,
                        onClick = { vm.setNpArtworkShape(shape) },
                        label = { Text(shape.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pers_np_art_${shape.id.lowercase()}")
                    )
                }
            }
            Text("Play Button Shape", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                NpPlayButtonShape.entries.forEach { shape ->
                    FilterChip(
                        selected = playShape == shape,
                        onClick = { vm.setNpPlayButtonShape(shape) },
                        label = { Text(shape.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pers_np_play_${shape.id.lowercase()}")
                    )
                }
            }
            Text("Background Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                NpBackgroundStyle.entries.forEach { style ->
                    FilterChip(
                        selected = bgStyle == style,
                        onClick = { vm.setNpBackgroundStyle(style) },
                        label = { Text(style.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pers_np_bg_${style.id.lowercase()}")
                    )
                }
            }
            ResetSectionButton(
                label = "Reset Now Playing Style",
                testTag = "pers_reset_np_button",
                onReset = vm::resetNowPlayingStyleDefaults
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonalizationMotionPanel(vm: MainViewModel) {
    val speed by vm.animationSpeedPreset.collectAsStateWithLifecycle()
    val transition by vm.navTransitionStyle.collectAsStateWithLifecycle()
    val shake by vm.shakeToShuffleSensitivity.collectAsStateWithLifecycle()
    val reducedMotion by vm.reducedMotion.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val hasAccel = remember(ctx) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsSectionCard {
            Text("Animation Speed", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            if (reducedMotion) {
                Text("Reduced Motion is currently on, so transitions stay instant.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnimationSpeedPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = speed == preset,
                        onClick = { vm.setAnimationSpeedPreset(preset) },
                        label = { Text("${preset.label} (${preset.scale}x)") },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pers_anim_speed_${preset.id.lowercase()}")
                    )
                }
            }
            Text("Screen Transition Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NavTransitionStyle.entries.forEach { style ->
                    FilterChip(
                        selected = transition == style,
                        onClick = { vm.setNavTransitionStyle(style) },
                        label = { Text(style.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pers_transition_${style.id.lowercase()}")
                    )
                }
            }
        }

        SettingsSectionCard {
            Text("Shake-to-Shuffle", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(
                if (hasAccel) "Shake your phone while Pulse is open to shuffle your music instantly."
                else "No accelerometer detected on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShakeSensitivity.entries.forEach { level ->
                    FilterChip(
                        selected = shake == level,
                        enabled = hasAccel || level == ShakeSensitivity.OFF,
                        onClick = { vm.setShakeToShuffleSensitivity(level) },
                        label = { Text(level.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pers_shake_${level.id.lowercase()}")
                    )
                }
            }
            ResetSectionButton(
                label = "Reset Motion & Shake Defaults",
                testTag = "pers_reset_motion_button",
                onReset = vm::resetMotionDefaults
            )
        }
    }
}
