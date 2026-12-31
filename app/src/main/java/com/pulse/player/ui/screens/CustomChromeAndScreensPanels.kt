package com.pulse.player.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.AlbumsLayoutStyle
import com.pulse.player.data.settings.ArtistsLayoutStyle
import com.pulse.player.data.settings.ArtworkRadiusMode
import com.pulse.player.data.settings.BottomBarStyle
import com.pulse.player.data.settings.BottomNavLabelMode
import com.pulse.player.data.settings.CardSurfaceStyle
import com.pulse.player.data.settings.ChromeConfig
import com.pulse.player.data.settings.MiniPlayerExtraAction
import com.pulse.player.data.settings.MiniPlayerProgressPos
import com.pulse.player.data.settings.MiniPlayerStyle
import com.pulse.player.data.settings.PersonalizationSanitizer
import com.pulse.player.data.settings.PlaylistsLayoutStyle
import com.pulse.player.data.settings.SettingsStore
import com.pulse.player.data.settings.TopBarStyle
import com.pulse.player.data.settings.TrackRowDensity
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlin.math.roundToInt

private fun headerShortcutLabel(id: String): String = when (id) {
    "rescan" -> "Rescan Library"
    "search" -> "Search"
    "command_palette" -> "Quick Commands"
    "quick_theme" -> "Quick Theme"
    "equalizer" -> "Equalizer"
    "routines" -> "Routines"
    "settings" -> "Settings"
    else -> id.replace("_", " ").replaceFirstChar { it.uppercase() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomChromePanel(vm: MainViewModel) {
    val chrome by vm.chromeConfig.collectAsStateWithLifecycle()
    val homeTabs by vm.homeTabsList.collectAsStateWithLifecycle()
    val startTab by vm.defaultStartTab.collectAsStateWithLifecycle()
    val miniStyle by vm.miniPlayerStyle.collectAsStateWithLifecycle()
    val miniProg by vm.miniPlayerProgressPos.collectAsStateWithLifecycle()
    val miniExtra by vm.miniPlayerExtraAction.collectAsStateWithLifecycle()
    val miniSpin by vm.miniPlayerArtworkSpin.collectAsStateWithLifecycle()
    val miniParty by vm.miniPlayerPartyMode.collectAsStateWithLifecycle()

    val allTabs = SettingsStore.DEFAULT_HOME_TABS
    val mergedTabs = remember(homeTabs) {
        homeTabs.filter { it in allTabs } + allTabs.filterNot { it in homeTabs }
    }
    val visibleSet = remember(homeTabs) { homeTabs.toSet() }
    val shortcutOrder = remember(chrome.headerShortcutOrder) {
        val base = chrome.headerShortcutOrder.filter { it in ChromeConfig.ALL_HEADER_SHORTCUTS }
        base + ChromeConfig.ALL_HEADER_SHORTCUTS.filterNot { it in base }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // 1. Bottom Navigation Bar Style
        SettingsSectionCard {
            Text(
                "Bottom Navigation Bar",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BottomBarStyle.entries.forEach { style ->
                    FilterChip(
                        selected = chrome.bottomBarStyle == style,
                        onClick = { vm.setBottomBarStyle(style) },
                        label = { Text(style.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("chrome_bottom_style_${style.id.lowercase()}")
                    )
                }
            }
            Text("Tab Labels", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    BottomNavLabelMode.ALWAYS to "Always",
                    BottomNavLabelMode.SELECTED_ONLY to "Selected",
                    BottomNavLabelMode.HIDDEN to "Hidden"
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = chrome.bottomNavLabelMode == mode,
                        onClick = { vm.setBottomNavLabelMode(mode) },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            PersonalizationSwitchRow(
                title = "Swipe Between Tabs",
                subtitle = "Enable horizontal pager swiping across home tabs",
                checked = chrome.swipeTabsEnabled,
                testTag = "chrome_swipe_tabs_toggle",
                onCheckedChange = vm::setSwipeTabsEnabled
            )
        }

        // 2. Top Bar Style & Header Shortcut Icons
        SettingsSectionCard {
            Text(
                "Top Bar & Header Shortcuts",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TopBarStyle.entries.forEach { style ->
                    FilterChip(
                        selected = chrome.topBarStyle == style,
                        onClick = { vm.setTopBarStyle(style) },
                        label = { Text(style.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("chrome_topbar_${style.id.lowercase()}")
                    )
                }
            }
            Text(
                "Show, hide, or reorder top bar shortcut icons.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            shortcutOrder.forEachIndexed { idx, id ->
                val isVisible = id !in chrome.hiddenHeaderShortcuts
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { vm.setHeaderShortcutVisible(id, !isVisible) },
                        modifier = Modifier.size(48.dp).testTag("chrome_shortcut_vis_$id")
                    ) {
                        Icon(
                            imageVector = if (isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = if (isVisible) "Hide ${headerShortcutLabel(id)}" else "Show ${headerShortcutLabel(id)}",
                            tint = if (isVisible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = headerShortcutLabel(id),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isVisible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = idx > 0,
                        onClick = {
                            val next = shortcutOrder.toMutableList()
                            next.removeAt(idx)
                            next.add(idx - 1, id)
                            vm.setHeaderShortcutOrder(next)
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move ${headerShortcutLabel(id)} up")
                    }
                    IconButton(
                        enabled = idx < shortcutOrder.lastIndex,
                        onClick = {
                            val next = shortcutOrder.toMutableList()
                            next.removeAt(idx)
                            next.add(idx + 1, id)
                            vm.setHeaderShortcutOrder(next)
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move ${headerShortcutLabel(id)} down")
                    }
                }
            }
        }

        // 3. Tabs Order & Start Tab
        SettingsSectionCard {
            Text(
                "Tab Order & Launch Tab",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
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
                        modifier = Modifier.testTag("chrome_tab_toggle_${tab.lowercase().replace(" ", "_")}")
                    )
                    Text(
                        tab,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isVisible) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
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
                    ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move $tab up") }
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
                    ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move $tab down") }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Start Tab on Launch", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                homeTabs.forEach { tab ->
                    FilterChip(
                        selected = tab.equals(startTab, ignoreCase = true),
                        onClick = { vm.setDefaultStartTab(tab) },
                        label = { Text(tab) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        // 4. Mini-Player Styling
        SettingsSectionCard {
            Text(
                "Mini-Player Style",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniPlayerStyle.entries.forEach { style ->
                    FilterChip(
                        selected = miniStyle == style,
                        onClick = { vm.setMiniPlayerStyle(style) },
                        label = { Text(style.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Text("Progress Bar Position", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniPlayerProgressPos.entries.forEach { pos ->
                    FilterChip(
                        selected = miniProg == pos,
                        onClick = { vm.setMiniPlayerProgressPos(pos) },
                        label = { Text(pos.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Text("Extra Action Button", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniPlayerExtraAction.entries.forEach { act ->
                    FilterChip(
                        selected = miniExtra == act,
                        onClick = { vm.setMiniPlayerExtraAction(act) },
                        label = { Text(act.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            PersonalizationSwitchRow(
                title = "Spin Mini Artwork",
                subtitle = "Gentle turntable rotation while playing",
                checked = miniSpin,
                testTag = "chrome_mini_spin_toggle",
                onCheckedChange = vm::setMiniPlayerArtworkSpin
            )
            PersonalizationSwitchRow(
                title = "Mini-Player Party Glow",
                subtitle = "Ambient animated glow behind the bar",
                checked = miniParty,
                testTag = "chrome_mini_party_toggle",
                onCheckedChange = vm::setMiniPlayerPartyMode
            )
            ResetSectionButton(
                label = "Reset Chrome Defaults",
                testTag = "chrome_reset_button",
                onReset = vm::resetChromeDefaults
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomScreensPanel(vm: MainViewModel) {
    val cornerRadius by vm.cornerRadiusDp.collectAsStateWithLifecycle()
    val cardStyle by vm.cardSurfaceStyle.collectAsStateWithLifecycle()
    val screenLayout by vm.screenLayoutConfig.collectAsStateWithLifecycle()
    val albumGridCols by vm.albumGridColumns.collectAsStateWithLifecycle()
    val rowDensity by vm.trackRowDensity.collectAsStateWithLifecycle()
    val showAlbum by vm.showRowAlbum.collectAsStateWithLifecycle()
    val showDuration by vm.showRowDuration.collectAsStateWithLifecycle()
    val showCodec by vm.showRowCodecBadge.collectAsStateWithLifecycle()
    val showArt by vm.showRowArtwork.collectAsStateWithLifecycle()
    val showFav by vm.showRowFavorite.collectAsStateWithLifecycle()
    val greetingName by vm.heroGreetingName.collectAsStateWithLifecycle()
    val forYouOrder by vm.forYouSectionOrder.collectAsStateWithLifecycle()
    val hiddenForYou by vm.hiddenForYouSections.collectAsStateWithLifecycle()

    var draftName by remember(greetingName) { mutableStateOf(greetingName) }
    val mergedForYou = remember(forYouOrder) {
        val defaults = SettingsStore.DEFAULT_FOR_YOU_SECTIONS
        forYouOrder.filter { it in defaults } + defaults.filterNot { it in forYouOrder }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // 1. Global Shape & Cards
        SettingsSectionCard {
            Text(
                "Global Corners & Card Surfaces",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            LabeledSliderRow(
                label = "Corner Roundness",
                valueText = "${cornerRadius}dp",
                value = cornerRadius.toFloat(),
                range = 0f..32f,
                testTag = "screens_corner_slider",
                onValueChange = { vm.setCornerRadius(it.roundToInt()) }
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CardSurfaceStyle.entries.forEach { style ->
                    FilterChip(
                        selected = cardStyle == style,
                        onClick = { vm.setCardSurfaceStyle(style) },
                        label = { Text(style.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Text("Artwork Corner Mode", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ArtworkRadiusMode.entries.forEach { mode ->
                    FilterChip(
                        selected = screenLayout.artworkRadiusMode == mode,
                        onClick = { vm.setArtworkRadiusMode(mode) },
                        label = { Text(mode.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("screens_art_radius_${mode.id.lowercase()}")
                    )
                }
            }
        }

        // 2. For You Greeting & Section Order
        SettingsSectionCard {
            Text(
                "For You Home Screen",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            OutlinedTextField(
                value = draftName,
                onValueChange = { next ->
                    val clamped = next.take(PersonalizationSanitizer.MAX_GREETING_NAME_LENGTH)
                    draftName = clamped
                    vm.setHeroGreetingName(clamped)
                },
                leadingIcon = { Icon(Icons.Rounded.WbSunny, contentDescription = null) },
                label = { Text("Hero Greeting Name") },
                placeholder = { Text("Optional") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("screens_greeting_input")
            )
            mergedForYou.forEachIndexed { idx, key ->
                val isVisible = key !in hiddenForYou
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { vm.setForYouSectionVisible(key, !isVisible) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            if (isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = if (isVisible) "Hide section" else "Show section",
                            tint = if (isVisible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        forYouSectionDisplayName(key),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isVisible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                    ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up") }
                    IconButton(
                        enabled = idx < mergedForYou.lastIndex,
                        onClick = {
                            val next = mergedForYou.toMutableList()
                            next.removeAt(idx)
                            next.add(idx + 1, key)
                            vm.setForYouSectionOrder(next)
                        },
                        modifier = Modifier.size(48.dp)
                    ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down") }
                }
            }
        }

        // 3. Songs Screen
        SettingsSectionCard {
            Text(
                "Songs List",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TrackRowDensity.entries.forEach { d ->
                    FilterChip(
                        selected = rowDensity == d,
                        onClick = { vm.setTrackRowDensity(d) },
                        label = { Text(d.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            PersonalizationSwitchRow("Show Album Name", null, showAlbum, "screens_row_album", vm::setShowRowAlbum)
            PersonalizationSwitchRow("Show Duration", null, showDuration, "screens_row_duration", vm::setShowRowDuration)
            PersonalizationSwitchRow("Show Codec Badge", "FLAC, MP3, WAV tag", showCodec, "screens_row_codec", vm::setShowRowCodecBadge)
            PersonalizationSwitchRow("Show Track Artwork", null, showArt, "screens_row_art", vm::setShowRowArtwork)
            PersonalizationSwitchRow("Show Favorite Heart", null, showFav, "screens_row_fav", vm::setShowRowFavorite)
            PersonalizationSwitchRow(
                "Alphabet Fast Scroller",
                "Show A–Z jump rail on Songs list",
                screenLayout.songsShowAlphabetScroller,
                "screens_songs_alpha_toggle",
                vm::setSongsShowAlphaScroller
            )
        }

        // 4. Albums Screen
        SettingsSectionCard {
            Text(
                "Albums Screen",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AlbumsLayoutStyle.entries.forEach { style ->
                    FilterChip(
                        selected = screenLayout.albumsLayoutStyle == style,
                        onClick = { vm.setAlbumsLayoutStyle(style) },
                        label = { Text(style.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("screens_albums_${style.id.lowercase()}")
                    )
                }
            }
            if (screenLayout.albumsLayoutStyle != AlbumsLayoutStyle.LIST) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { cols ->
                        FilterChip(
                            selected = albumGridCols == cols,
                            onClick = { vm.setAlbumGridColumns(cols) },
                            label = { Text("$cols cols") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
            PersonalizationSwitchRow(
                "Show Artist & Track Count",
                "Display metadata captions on album cards",
                screenLayout.albumsShowMetadata,
                "screens_albums_meta_toggle",
                vm::setAlbumsShowMetadata
            )
        }

        // 5. Artists, Playlists & Folders
        SettingsSectionCard {
            Text(
                "Artists, Playlists & Folders",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text("Artists Layout", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ArtistsLayoutStyle.entries.forEach { style ->
                    FilterChip(
                        selected = screenLayout.artistsLayoutStyle == style,
                        onClick = { vm.setArtistsLayoutStyle(style) },
                        label = { Text(style.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("screens_artists_${style.id.lowercase()}")
                    )
                }
            }
            if (screenLayout.artistsLayoutStyle != ArtistsLayoutStyle.LIST) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { cols ->
                        FilterChip(
                            selected = screenLayout.artistsGridColumns == cols,
                            onClick = { vm.setArtistsGridColumns(cols) },
                            label = { Text("$cols cols") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
            Text("Playlists Layout", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlaylistsLayoutStyle.entries.forEach { style ->
                    FilterChip(
                        selected = screenLayout.playlistsLayoutStyle == style,
                        onClick = { vm.setPlaylistsLayoutStyle(style) },
                        label = { Text(style.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("screens_playlists_${style.id.lowercase()}")
                    )
                }
            }
            PersonalizationSwitchRow(
                "Show Playlist Count & Duration",
                "Display song totals and runtime in playlist cards",
                screenLayout.playlistsShowMeta,
                "screens_playlists_meta_toggle",
                vm::setPlaylistsShowMeta
            )
            PersonalizationSwitchRow(
                "Show Folder Track Count",
                "Display song badges inside folder rows",
                screenLayout.foldersShowTrackCount,
                "screens_folders_count_toggle",
                vm::setFoldersShowTrackCount
            )
            ResetSectionButton(
                label = "Reset Screen Layouts",
                testTag = "screens_reset_button",
                onReset = vm::resetScreenLayoutsDefaults
            )
        }
    }
}
