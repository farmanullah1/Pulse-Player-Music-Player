package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulse.player.BuildConfig
import com.pulse.player.data.settings.ThemeMode
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.theme.TabularMono

@Composable
fun PulseDrawer(
    currentScreen: Screen,
    activeHomeTab: String = "For you",
    themeMode: ThemeMode,
    sleepRemainingMs: Long = 0L,
    excludedFolderCount: Int = 0,
    hiddenFavoriteCount: Int = 0,
    recycleBinCount: Int = 0,
    crashCount: Int = 0,
    errorCount: Int = 0,
    offlineOnlyMode: Boolean = false,
    onThemeMode: (ThemeMode) -> Unit,
    onSelectHomeTab: (String) -> Unit = {},
    onNavigate: (Screen) -> Unit,
    onSleepTimer: () -> Unit,
    onAudioControls: () -> Unit = {},
    onDiagnostics: () -> Unit = {},
    onClose: () -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerContentColor = MaterialTheme.colorScheme.onSurface,
        drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
    ) {
        Column(
            Modifier
                .width(304.dp)
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Pulse Music Player",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Local Hi-Fi Audio",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        onClose()
                        onNavigate(Screen.Settings)
                    },
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (currentScreen == Screen.Settings) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (currentScreen == Screen.Settings) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Open settings",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "Appearance",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                maxItemsInEachRow = 2,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val options = listOf(
                    Triple(ThemeMode.SYSTEM, "Auto", Icons.Rounded.BrightnessAuto),
                    Triple(ThemeMode.LIGHT, "Light", Icons.Rounded.LightMode),
                    Triple(ThemeMode.DARK, "Dark", Icons.Rounded.DarkMode),
                    Triple(ThemeMode.AMOLED, "AMOLED", Icons.Rounded.Contrast)
                )
                options.forEach { (mode, label, icon) ->
                    val selected = themeMode == mode
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .border(
                                BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onThemeMode(mode) }
                            .padding(vertical = 10.dp, horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            icon,
                            contentDescription = label,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            val sleepBadge = if (sleepRemainingMs > 0L) formatTime(sleepRemainingMs) else null
            val excludedBadge = when {
                hiddenFavoriteCount > 0 -> "$excludedFolderCount · ${hiddenFavoriteCount}!"
                excludedFolderCount > 0 -> "$excludedFolderCount"
                else -> null
            }

            val drawerGroups: List<Pair<String, List<DrawerItemData>>> = buildList {
                add(
                    "LIBRARY" to listOf(
                        DrawerItemData("Home", Icons.Rounded.Home, Screen.Home) { onSelectHomeTab("For you") },
                        DrawerItemData("Favourites", Icons.Rounded.Favorite, Screen.Detail("system", "favorites")),
                        DrawerItemData("Folders", Icons.Rounded.Folder, null, selectedTab = "Folders") { onSelectHomeTab("Folders") },
                        DrawerItemData("Artists", Icons.Rounded.Person, null, selectedTab = "Artists") { onSelectHomeTab("Artists") },
                        DrawerItemData("Genres & Tags", Icons.Rounded.Category, Screen.GenresAndMetadata),
                        DrawerItemData("Excluded Folders", Icons.Rounded.FolderOff, Screen.ExcludedFolders, badge = excludedBadge),
                        DrawerItemData("Duplicate Finder", Icons.Rounded.ContentCopy, Screen.Duplicates),
                        DrawerItemData("Recycle Bin", Icons.Rounded.DeleteSweep, Screen.RecycleBin, badge = if (recycleBinCount > 0) "$recycleBinCount" else null)
                    )
                )
                add(
                    "SOUND & PLAYBACK" to listOf(
                        DrawerItemData("Equalizer", Icons.Rounded.Equalizer, Screen.Equalizer),
                        DrawerItemData("Audio & Loop Controls", Icons.Rounded.Speed, null) { onAudioControls() },
                        DrawerItemData("Sleep Timer", Icons.Rounded.Bedtime, null, badge = sleepBadge) { onSleepTimer() }
                    )
                )
                val appearanceItems = buildList {
                    add(DrawerItemData("Custom Player Studio", Icons.Rounded.DashboardCustomize, Screen.Customize))
                    add(DrawerItemData("Skin Theme", Icons.Rounded.Palette, Screen.SkinTheme))
                    add(DrawerItemData("Monthly Recap", Icons.Rounded.History, Screen.Recap))
                    add(DrawerItemData("Listening History", Icons.Rounded.UploadFile, Screen.ListeningHistory))
                    add(DrawerItemData("Backup & Transfer", Icons.Rounded.Backup, Screen.Backup))
                    if (BuildConfig.NETWORK_FEATURES_INCLUDED && !offlineOnlyMode) {
                        add(DrawerItemData("Voice & Lyrics", Icons.Rounded.Mic, Screen.Transcribe))
                        add(DrawerItemData("Music Studio", Icons.Rounded.AutoAwesome, Screen.GenerateMusic))
                    }
                }
                add("PERSONALIZE & TOOLS" to appearanceItems)
                val diagnosticsBadge = when {
                    crashCount > 0 -> "${crashCount}!"
                    errorCount > 0 -> "$errorCount"
                    else -> null
                }
                add(
                    "SYSTEM" to listOf(
                        DrawerItemData("Error Log", Icons.Rounded.BugReport, Screen.ErrorLog, badge = diagnosticsBadge),
                        DrawerItemData("System Diagnostics", Icons.Rounded.Build, null) { onDiagnostics() },
                        DrawerItemData("Settings", Icons.Rounded.Settings, Screen.Settings)
                    )
                )
            }

            drawerGroups.forEach { (groupTitle, groupItems) ->
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Text(
                    text = groupTitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
                groupItems.forEach { item ->
                    val isSelected = when {
                        item.selectedTab != null -> currentScreen is Screen.Home && activeHomeTab.equals(item.selectedTab, ignoreCase = true)
                        item.screen == Screen.Home -> currentScreen is Screen.Home && !activeHomeTab.equals("Folders", true) && !activeHomeTab.equals("Artists", true)
                        item.screen != null -> currentScreen == item.screen
                        else -> false
                    }
                    NavigationDrawerItem(
                        label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(item.icon, null) },
                        badge = item.badge?.let { b ->
                            {
                                Text(
                                    text = b,
                                    style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        selected = isSelected,
                        onClick = {
                            onClose()
                            if (item.customAction != null) {
                                item.customAction.invoke()
                            } else {
                                item.screen?.let(onNavigate)
                            }
                        },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            unselectedContainerColor = Color.Transparent,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurface,
                            unselectedIconColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }
    }
}

data class DrawerItemData(
    val label: String,
    val icon: ImageVector,
    val screen: Screen?,
    val badge: String? = null,
    val selectedTab: String? = null,
    val customAction: (() -> Unit)? = null
)
