package com.pulse.player.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.ChromeConfig
import com.pulse.player.data.settings.TopBarStyle
import com.pulse.player.ui.theme.LocalChromeConfig
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.viewmodel.MainViewModel

val defaultHomeTabs = listOf("For you", "Songs", "Playlists", "Folders", "Albums", "Artists")

@Composable
fun HomeTabsScreen(
    vm: MainViewModel,
    onMenu: () -> Unit,
    showMenu: Boolean
) {
    val activeTabs by vm.homeTabsList.collectAsStateWithLifecycle()
    val activeHomeTab by vm.activeHomeTab.collectAsStateWithLifecycle()
    val scanning by vm.scanning.collectAsStateWithLifecycle(initialValue = false)
    val reducedMotion = LocalReducedMotion.current
    val chromeConfig = LocalChromeConfig.current
    val tabs = if (activeTabs.isNotEmpty()) activeTabs else defaultHomeTabs
    val pager = rememberPagerState(
        initialPage = tabs.indexOfFirst { it.equals(activeHomeTab, ignoreCase = true) }.coerceAtLeast(0)
    ) { tabs.size }

    LaunchedEffect(activeHomeTab, tabs) {
        val targetIdx = tabs.indexOfFirst { it.equals(activeHomeTab, ignoreCase = true) }
        if (targetIdx >= 0 && targetIdx != pager.currentPage) {
            if (reducedMotion) pager.scrollToPage(targetIdx) else pager.animateScrollToPage(targetIdx)
        }
    }

    LaunchedEffect(pager.settledPage, tabs) {
        val currentName = tabs.getOrNull(pager.settledPage)
        if (currentName != null) {
            vm.syncActiveHomeTabFromPager(currentName)
        }
    }

    val currentTitle = tabs.getOrElse(pager.currentPage) { activeHomeTab }.ifBlank { "For you" }

    Column(Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            tonalElevation = 1.dp
        ) {
            Column {
                val topBarMinHeight = when (chromeConfig.topBarStyle) {
                    TopBarStyle.STANDARD -> 60.dp
                    TopBarStyle.COMPACT -> 52.dp
                    TopBarStyle.MINIMAL -> 48.dp
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .heightIn(min = topBarMinHeight)
                        .padding(horizontal = 8.dp, vertical = if (chromeConfig.topBarStyle == TopBarStyle.STANDARD) 4.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showMenu) {
                        IconButton(
                            onClick = onMenu,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = "Open navigation menu",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else {
                        Spacer(Modifier.width(12.dp))
                    }

                    AnimatedContent(
                        targetState = currentTitle,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(tween(90)) togetherWith fadeOut(tween(70))
                            } else {
                                (fadeIn(tween(190)) + slideInVertically(tween(190)) { it / 3 })
                                    .togetherWith(fadeOut(tween(130)) + slideOutVertically(tween(130)) { -it / 3 })
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        label = "home_tab_title"
                    ) { title ->
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val visibleShortcuts = (chromeConfig.headerShortcutOrder.filter { it in ChromeConfig.ALL_HEADER_SHORTCUTS } +
                        ChromeConfig.ALL_HEADER_SHORTCUTS.filterNot { it in chromeConfig.headerShortcutOrder })
                        .filterNot { it in chromeConfig.hiddenHeaderShortcuts }
                        .let { list -> if (chromeConfig.topBarStyle == TopBarStyle.MINIMAL) list.take(2) else list }

                    visibleShortcuts.forEach { shortcutId ->
                        when (shortcutId) {
                            "rescan" -> IconButton(
                                onClick = {
                                    if (!scanning) {
                                        vm.scan()
                                        vm.snackbarMessage.value = "Scanning library…"
                                    }
                                },
                                modifier = Modifier.size(48.dp).testTag("home_rescan_button")
                            ) {
                                if (scanning) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                                } else {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Rescan library", tint = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                            "search" -> IconButton(
                                onClick = { vm.go(Screen.Search) },
                                modifier = Modifier.size(48.dp).testTag("home_search_button")
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = "Search library", tint = MaterialTheme.colorScheme.onSurface)
                            }
                            "command_palette" -> IconButton(
                                onClick = { vm.openCommandPalette() },
                                modifier = Modifier.size(48.dp).testTag("home_command_palette_button")
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = "Open quick command palette", tint = MaterialTheme.colorScheme.onSurface)
                            }
                            "quick_theme" -> IconButton(
                                onClick = { vm.openQuickThemeSheet() },
                                modifier = Modifier.size(48.dp).testTag("home_quick_theme_button")
                            ) {
                                Icon(Icons.Rounded.Palette, contentDescription = "Quick theme and glass switcher", tint = MaterialTheme.colorScheme.onSurface)
                            }
                            "equalizer" -> IconButton(
                                onClick = { vm.go(Screen.Equalizer) },
                                modifier = Modifier.size(48.dp).testTag("home_equalizer_button")
                            ) {
                                Icon(Icons.Rounded.Equalizer, contentDescription = "Open equalizer", tint = MaterialTheme.colorScheme.onSurface)
                            }
                            "routines" -> IconButton(
                                onClick = { vm.openRoutines() },
                                modifier = Modifier.size(48.dp).testTag("home_routines_button")
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = "Open listening routines", tint = MaterialTheme.colorScheme.onSurface)
                            }
                            "settings" -> IconButton(
                                onClick = { vm.go(Screen.Settings) },
                                modifier = Modifier.size(48.dp).testTag("home_settings_button")
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Open settings", tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            }
        }

        HorizontalPager(
            state = pager,
            userScrollEnabled = chromeConfig.swipeTabsEnabled,
            modifier = Modifier.weight(1f),
            beyondViewportPageCount = 1,
            key = { index -> tabs.getOrElse(index) { "$index" } }
        ) { page ->
            val tabName = tabs.getOrElse(page) { "" }
            when {
                tabName.equals("For you", ignoreCase = true) -> ForYouScreen(vm)
                tabName.equals("Songs", ignoreCase = true) -> SongsScreen(vm)
                tabName.equals("Playlists", ignoreCase = true) -> PlaylistsScreen(vm)
                tabName.equals("Folders", ignoreCase = true) -> FoldersScreen(vm)
                tabName.equals("Albums", ignoreCase = true) -> AlbumsScreen(vm)
                tabName.equals("Artists", ignoreCase = true) -> ArtistsScreen(vm)
                else -> SongsScreen(vm)
            }
        }
    }
}
