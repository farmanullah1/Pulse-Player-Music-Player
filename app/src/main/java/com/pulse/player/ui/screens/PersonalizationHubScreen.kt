package com.pulse.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.PulseTopBar
import com.pulse.player.ui.theme.LocalMotionScale
import com.pulse.player.ui.theme.LocalTypographyComfort
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlin.math.roundToInt

private enum class PersonalizationTab(val label: String, val icon: ImageVector, val tag: String) {
    COLORS("Colors & Theme", Icons.Rounded.Palette, "pers_tab_colors"),
    CHROME("Tabs & Chrome", Icons.Rounded.ViewCarousel, "pers_tab_chrome"),
    SCREENS("Screens", Icons.Rounded.DashboardCustomize, "pers_tab_screens"),
    TYPOGRAPHY("Typography", Icons.Rounded.TextFields, "pers_tab_typography"),
    NOW_PLAYING("Now Playing", Icons.Rounded.Album, "pers_tab_now_playing"),
    MOTION("Motion", Icons.Rounded.Animation, "pers_tab_motion"),
    PROFILES("Profiles", Icons.Rounded.Bookmarks, "pers_tab_profiles"),
    PRESETS("Look Codes", Icons.Rounded.Code, "pers_tab_presets")
}

@Composable
fun PersonalizationHubScreen(vm: MainViewModel) {
    val selectedTabIndex by vm.customizationHubTab.collectAsStateWithLifecycle()
    val bottomInset = LocalBottomOverlayPadding.current
    val motionScale = LocalMotionScale.current
    val sectionGap = LocalTypographyComfort.current.spacingScale.sectionGapDp.dp
    val tabs = PersonalizationTab.entries
    val selectedTab = tabs.getOrElse(selectedTabIndex) { PersonalizationTab.COLORS }

    BackHandler { vm.back() }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        labelColor = MaterialTheme.colorScheme.onSurface,
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        iconColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PulseTopBar(title = "Customization Center", onBack = { vm.back() })

        LiveMiniAppPreviewCard(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .padding(horizontal = 16.dp, vertical = 6.dp)
        )

        Row(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { idx, tab ->
                val isSelected = idx == selectedTabIndex
                FilterChip(
                    selected = isSelected,
                    onClick = { vm.customizationHubTab.value = idx },
                    label = { Text(tab.label) },
                    leadingIcon = { Icon(tab.icon, contentDescription = null) },
                    colors = chipColors,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(tab.tag)
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        val durMs = (180f * motionScale).roundToInt().coerceAtLeast(0)
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                fadeIn(tween(durMs)) togetherWith fadeOut(tween((durMs * 0.8f).roundToInt().coerceAtLeast(0)))
            },
            label = "personalization_tab_content",
            modifier = Modifier
                .widthIn(max = 880.dp)
                .weight(1f)
                .fillMaxWidth()
        ) { tab ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = bottomInset + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(sectionGap)
            ) {
                when (tab) {
                    PersonalizationTab.COLORS -> item(key = "colors_tab") {
                        CustomColorAndThemePanel(vm = vm)
                    }
                    PersonalizationTab.CHROME -> item(key = "chrome_tab") {
                        CustomChromePanel(vm = vm)
                    }
                    PersonalizationTab.SCREENS -> item(key = "screens_tab") {
                        CustomScreensPanel(vm = vm)
                    }
                    PersonalizationTab.TYPOGRAPHY -> item(key = "typography_tab") {
                        CustomTypographyPanel(vm = vm)
                    }
                    PersonalizationTab.NOW_PLAYING -> item(key = "np_tab") {
                        CustomPlayerAndLyricsPanel(vm = vm)
                    }
                    PersonalizationTab.MOTION -> item(key = "motion_tab") {
                        PersonalizationMotionPanel(vm = vm)
                    }
                    PersonalizationTab.PROFILES -> item(key = "profiles_tab") {
                        CustomProfilesPanel(vm = vm)
                    }
                    PersonalizationTab.PRESETS -> item(key = "presets_tab") {
                        PersonalizationPresetTab(vm = vm)
                    }
                }
            }
        }
    }
}
