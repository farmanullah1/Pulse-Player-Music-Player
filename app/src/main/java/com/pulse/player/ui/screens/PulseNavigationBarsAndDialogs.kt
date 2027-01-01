package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import com.pulse.player.data.CrashRecord
import com.pulse.player.data.settings.BottomBarStyle
import com.pulse.player.data.settings.BottomNavLabelMode
import com.pulse.player.data.settings.IconStylePreset
import com.pulse.player.ui.theme.LocalChromeConfig
import com.pulse.player.ui.theme.LocalPulseTokens
import com.pulse.player.ui.theme.LocalTypographyComfort
import com.pulse.player.ui.util.rememberPulseHaptics

internal fun resolveBottomBarTabs(tabs: List<String>, activeTab: String, maxItems: Int = 5): List<String> {
    val source = (if (tabs.isNotEmpty()) tabs else defaultHomeTabs)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    val deduped = ArrayList<String>(source.size)
    val seen = HashSet<String>(source.size)
    for (tab in source) {
        if (seen.add(tab.lowercase())) {
            deduped.add(tab)
        }
    }
    if (deduped.isEmpty()) return defaultHomeTabs.take(maxItems)
    if (deduped.size <= maxItems) return deduped

    val capped = deduped.take(maxItems).toMutableList()
    val activeMatch = deduped.firstOrNull { it.equals(activeTab, ignoreCase = true) }
    if (activeMatch != null && capped.none { it.equals(activeMatch, ignoreCase = true) }) {
        capped[capped.lastIndex] = activeMatch
    }
    return capped
}

private fun bottomBarTabMeta(tabKey: String, outlined: Boolean = false): Pair<String, ImageVector> = when {
    tabKey.equals("For you", ignoreCase = true) -> "For you" to (if (outlined) Icons.Outlined.Home else Icons.Rounded.Home)
    tabKey.equals("Songs", ignoreCase = true) -> "Songs" to (if (outlined) Icons.Outlined.LibraryMusic else Icons.Rounded.LibraryMusic)
    tabKey.equals("Playlists", ignoreCase = true) -> "Playlists" to (if (outlined) Icons.AutoMirrored.Outlined.QueueMusic else Icons.AutoMirrored.Rounded.QueueMusic)
    tabKey.equals("Folders", ignoreCase = true) -> "Folders" to (if (outlined) Icons.Outlined.Folder else Icons.Rounded.Folder)
    tabKey.equals("Albums", ignoreCase = true) -> "Albums" to (if (outlined) Icons.Outlined.Album else Icons.Rounded.Album)
    tabKey.equals("Artists", ignoreCase = true) -> "Artists" to (if (outlined) Icons.Outlined.Person else Icons.Rounded.Person)
    else -> tabKey to (if (outlined) Icons.Outlined.LibraryMusic else Icons.Rounded.LibraryMusic)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CrashRecoveryAlertDialog(
    crash: CrashRecord,
    onOpenCrashLogs: () -> Unit,
    onCopyReport: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalPulseTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Rounded.Warning,
                contentDescription = null,
                tint = tokens.error
            )
        },
        title = { Text("Pulse Recovered from an Error", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "A crash was captured and saved so you can inspect or copy the details:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            crash.exceptionClass,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.error
                        )
                        Text(
                            crash.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenCrashLogs,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("crash_recovery_view_log_button")
            ) {
                Text("View Crash Log")
            }
        },
        dismissButton = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedButton(
                    onClick = onCopyReport,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("crash_recovery_copy_button")
                ) {
                    Text("Copy Report")
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("crash_recovery_dismiss_button")
                ) {
                    Text("Dismiss")
                }
            }
        }
    )
}

@Composable
internal fun PulseBottomBar(
    tabs: List<String>,
    activeTab: String,
    showTopDivider: Boolean = true,
    labelMode: BottomNavLabelMode = BottomNavLabelMode.ALWAYS,
    onSelectTab: (String) -> Unit
) {
    val visibleTabs = remember(tabs, activeTab) {
        resolveBottomBarTabs(tabs, activeTab)
    }
    val haptics = rememberPulseHaptics()
    val chromeConfig = LocalChromeConfig.current
    val iconStyle = LocalTypographyComfort.current.iconStyle
    val useOutlined = iconStyle == IconStylePreset.OUTLINED
    val iconSizeDp = if (iconStyle == IconStylePreset.BOLD) 25.dp else 22.dp
    val frostedBar = com.pulse.player.ui.theme.LocalFrostedStyle.current
    val barContainer = if (frostedBar.chromeGlassEnabled) {
        MaterialTheme.colorScheme.surface.copy(alpha = (0.36f + frostedBar.tintAlpha * 0.72f).coerceIn(0.40f, 0.74f))
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)
    }

    when (chromeConfig.bottomBarStyle) {
        BottomBarStyle.FLOATING_PILL -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (frostedBar.chromeGlassEnabled) 0.78f else 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    tonalElevation = 4.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth().testTag("bottom_bar_floating_pill")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        visibleTabs.forEach { tabKey ->
                            val (label, icon) = bottomBarTabMeta(tabKey, outlined = useOutlined && !activeTab.equals(tabKey, ignoreCase = true))
                            val selected = activeTab.equals(tabKey, ignoreCase = true)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f) else Color.Transparent)
                                    .clickable {
                                        haptics.tick()
                                        onSelectTab(tabKey)
                                    }
                                    .testTag("bottom_nav_${tabKey.lowercase().replace(" ", "_")}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(if (iconStyle == IconStylePreset.BOLD) 23.dp else 21.dp)
                                )
                                if (labelMode == BottomNavLabelMode.ALWAYS || (labelMode == BottomNavLabelMode.SELECTED_ONLY && selected)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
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
        BottomBarStyle.COMPACT_ICONS -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(barContainer)
                    .navigationBarsPadding()
                    .testTag("bottom_bar_compact_icons")
            ) {
                if (showTopDivider) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    visibleTabs.forEach { tabKey ->
                        val selected = activeTab.equals(tabKey, ignoreCase = true)
                        val (label, icon) = bottomBarTabMeta(tabKey, outlined = useOutlined && !selected)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptics.tick()
                                    onSelectTab(tabKey)
                                }
                                .testTag("bottom_nav_${tabKey.lowercase().replace(" ", "_")}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(iconSizeDp)
                                )
                            }
                        }
                    }
                }
            }
        }
        BottomBarStyle.DOCKED -> {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (showTopDivider) {
                    val rimAccent = MaterialTheme.colorScheme.primary
                    val rimOutline = MaterialTheme.colorScheme.outlineVariant
                    val artPalette = com.pulse.player.ui.theme.LocalArtworkPalette.current
                    val glassChrome = frostedBar.chromeGlassEnabled
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        if (glassChrome) Color.White.copy(alpha = 0.18f) else rimOutline.copy(alpha = 0.16f),
                                        if (glassChrome) artPalette.primary.copy(alpha = 0.48f) else rimAccent.copy(alpha = 0.34f),
                                        Color.White.copy(alpha = if (glassChrome) 0.28f else 0.16f),
                                        if (glassChrome) Color.White.copy(alpha = 0.14f) else rimOutline.copy(alpha = 0.16f)
                                    )
                                )
                            )
                    )
                }
                NavigationBar(
                    containerColor = barContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 0.dp
                ) {
                    visibleTabs.forEach { tabKey ->
                        val selected = activeTab.equals(tabKey, ignoreCase = true)
                        val (label, icon) = bottomBarTabMeta(tabKey, outlined = useOutlined && !selected)
                        val labelSlot: (@Composable () -> Unit)? = if (labelMode == BottomNavLabelMode.HIDDEN) {
                            null
                        } else {
                            {
                                Text(
                                    label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                haptics.tick()
                                onSelectTab(tabKey)
                            },
                            icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(iconSizeDp)) },
                            label = labelSlot,
                            alwaysShowLabel = labelMode == BottomNavLabelMode.ALWAYS,
                            modifier = Modifier.testTag("bottom_nav_${tabKey.lowercase().replace(" ", "_")}"),
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (frostedBar.chromeGlassEnabled) 0.78f else 1f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PulseRail(
    currentScreen: Screen,
    onNavigate: (Screen) -> Unit
) {
    val haptics = rememberPulseHaptics()
    val frostedRail = com.pulse.player.ui.theme.LocalFrostedStyle.current
    val railContainer = if (frostedRail.chromeGlassEnabled) {
        MaterialTheme.colorScheme.surface.copy(alpha = (0.36f + frostedRail.tintAlpha * 0.72f).coerceIn(0.40f, 0.74f))
    } else {
        MaterialTheme.colorScheme.surface
    }
    Row(modifier = Modifier.fillMaxHeight()) {
        NavigationRail(
            containerColor = railContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .statusBarsPadding()
                .navigationBarsPadding(),
            header = {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 8.dp)
                        .size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        ) {
            val railItemColors = NavigationRailItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            NavigationRailItem(
                selected = currentScreen is Screen.Home,
                onClick = {
                    haptics.tick()
                    onNavigate(Screen.Home)
                },
                icon = { Icon(Icons.Rounded.Home, "Home") },
                label = { Text("Home") },
                modifier = Modifier.testTag("rail_home"),
                colors = railItemColors
            )
            NavigationRailItem(
                selected = currentScreen is Screen.Search,
                onClick = {
                    haptics.tick()
                    onNavigate(Screen.Search)
                },
                icon = { Icon(Icons.Rounded.Search, "Search") },
                label = { Text("Search") },
                modifier = Modifier.testTag("rail_search"),
                colors = railItemColors
            )
            NavigationRailItem(
                selected = currentScreen is Screen.Recap,
                onClick = {
                    haptics.tick()
                    onNavigate(Screen.Recap)
                },
                icon = { Icon(Icons.Rounded.Insights, "Recap") },
                label = { Text("Recap") },
                modifier = Modifier.testTag("rail_recap"),
                colors = railItemColors
            )
            NavigationRailItem(
                selected = currentScreen is Screen.Equalizer,
                onClick = {
                    haptics.tick()
                    onNavigate(Screen.Equalizer)
                },
                icon = { Icon(Icons.Rounded.Equalizer, "Equalizer") },
                label = { Text("EQ") },
                modifier = Modifier.testTag("rail_eq"),
                colors = railItemColors
            )
            NavigationRailItem(
                selected = currentScreen is Screen.PersonalizationHub || currentScreen is Screen.Customize || currentScreen is Screen.PlayerTheme,
                onClick = {
                    haptics.tick()
                    onNavigate(Screen.PersonalizationHub)
                },
                icon = { Icon(Icons.Rounded.DashboardCustomize, "Studio") },
                label = { Text("Studio") },
                modifier = Modifier.testTag("rail_studio"),
                colors = railItemColors
            )
            NavigationRailItem(
                selected = currentScreen is Screen.Settings,
                onClick = {
                    haptics.tick()
                    onNavigate(Screen.Settings)
                },
                icon = { Icon(Icons.Rounded.Settings, "Settings") },
                label = { Text("Settings") },
                modifier = Modifier.testTag("rail_settings"),
                colors = railItemColors
            )
        }
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    }
}
