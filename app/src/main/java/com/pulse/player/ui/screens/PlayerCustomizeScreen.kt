package com.pulse.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.ArtworkGestureAction
import com.pulse.player.data.settings.BottomNavLabelMode
import com.pulse.player.data.settings.ColorSource
import com.pulse.player.data.settings.FontStylePreset
import com.pulse.player.data.settings.GlassBorderStyle
import com.pulse.player.data.settings.HapticStrength
import com.pulse.player.data.settings.LyricsAlignment
import com.pulse.player.data.settings.LyricsDimLevel
import com.pulse.player.data.settings.LyricsLineSpacing
import com.pulse.player.data.settings.LyricsTextSize
import com.pulse.player.data.settings.MiniPlayerExtraAction
import com.pulse.player.data.settings.MiniPlayerProgressPos
import com.pulse.player.data.settings.MiniPlayerStyle
import com.pulse.player.data.settings.ThemeMode
import com.pulse.player.data.settings.VisualizerStyle
import com.pulse.player.data.settings.WidgetLayoutStyle
import com.pulse.player.data.settings.WidgetOpacityPreset
import com.pulse.player.ui.components.CustomizePreviewTarget
import com.pulse.player.ui.components.LiveCustomizePreviewCard
import com.pulse.player.ui.components.PulseTopBar
import com.pulse.player.ui.viewmodel.MainViewModel

private data class StudioPresetBundle(
    val id: String,
    val label: String,
    val themeMode: ThemeMode,
    val skinId: String,
    val layout: PlayerLayoutMode,
    val playerThemeId: String,
    val buttonPresetId: String,
    val fontStyle: FontStylePreset,
    val cornerRadiusDp: Int,
    val colorSource: ColorSource = ColorSource.PULSE_PALETTE,
    val wallpaperPath: String? = null,
    val glassBorderStyle: com.pulse.player.data.settings.GlassBorderStyle? = null
)

private val studioPresetBundles = listOf(
    StudioPresetBundle(
        id = "studio_dark",
        label = "Studio Dark",
        themeMode = ThemeMode.DARK,
        skinId = "studio_amber",
        layout = PlayerLayoutMode.ATMOSPHERIC_QUEUE,
        playerThemeId = "atmospheric_queue",
        buttonPresetId = "centered",
        fontStyle = FontStylePreset.MODERN,
        cornerRadiusDp = 16
    ),
    StudioPresetBundle(
        id = "amoled_focus",
        label = "AMOLED Focus",
        themeMode = ThemeMode.AMOLED,
        skinId = "amoled",
        layout = PlayerLayoutMode.MINIMAL,
        playerThemeId = "minimal",
        buttonPresetId = "minimal",
        fontStyle = FontStylePreset.TECHNICAL,
        cornerRadiusDp = 14
    ),
    StudioPresetBundle(
        id = "minimal_light",
        label = "Minimal Light",
        themeMode = ThemeMode.LIGHT,
        skinId = "light_warm",
        layout = PlayerLayoutMode.CLASSIC,
        playerThemeId = "classic",
        buttonPresetId = "centered",
        fontStyle = FontStylePreset.EDITORIAL,
        cornerRadiusDp = 20
    ),
    StudioPresetBundle(
        id = "vinyl_warm",
        label = "Vinyl Warm",
        themeMode = ThemeMode.DARK,
        skinId = "namida_amber",
        layout = PlayerLayoutMode.VINYL_TURNTABLE,
        playerThemeId = "vinyl",
        buttonPresetId = "split",
        fontStyle = FontStylePreset.EDITORIAL,
        cornerRadiusDp = 18
    ),
    StudioPresetBundle(
        id = "frosted_glass",
        label = "Frosted Glass",
        themeMode = ThemeMode.DARK,
        skinId = "frosted_glass",
        layout = PlayerLayoutMode.FROSTED_GLASS,
        playerThemeId = "frosted_glass",
        buttonPresetId = "centered",
        fontStyle = FontStylePreset.MODERN,
        cornerRadiusDp = 22,
        colorSource = ColorSource.ARTWORK_DRIVEN,
        wallpaperPath = "preset:dynamic_blur",
        glassBorderStyle = com.pulse.player.data.settings.GlassBorderStyle.LUMINOUS
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerCustomizeScreen(vm: MainViewModel) {
    BackHandler { vm.back() }

    val rawSelectedTab by vm.customizeSelectedTab.collectAsStateWithLifecycle()
    val selectedTab = rawSelectedTab.coerceIn(0, 3)
    var lookSubTab by remember { mutableIntStateOf(0) } // 0 = Colors & Skins, 1 = Stage Themes
    var controlsSubTab by remember { mutableIntStateOf(0) } // 0 = Buttons, 1 = Elements
    var previewExpanded by remember { mutableStateOf(true) }
    var showResetDialog by remember { mutableStateOf(false) }
    var recommendationNotice by remember { mutableStateOf<String?>(null) }

    val tabs = listOf(
        "Look & Skin" to Icons.Rounded.Checkroom,
        "Player Stage" to Icons.Rounded.DashboardCustomize,
        "Controls" to Icons.Rounded.Tune,
        "Home & Library" to Icons.Rounded.ViewAgenda
    )

    val currentLayout by vm.activePlayerLayout.collectAsStateWithLifecycle()
    val currentThemeId by vm.playerThemeId.collectAsStateWithLifecycle()
    val currentButtonPresetId by vm.buttonPresetId.collectAsStateWithLifecycle()
    val currentSkinId by vm.skinId.collectAsStateWithLifecycle()
    val currentWallpaperPath by vm.wallpaperPath.collectAsStateWithLifecycle()
    val currentThemeMode by vm.themeMode.collectAsStateWithLifecycle()
    val currentColorSource by vm.colorSource.collectAsStateWithLifecycle()
    val currentSeedColor by vm.seedColor.collectAsStateWithLifecycle()
    val currentArtworkAccent by vm.artworkAccent.collectAsStateWithLifecycle()
    val currentCornerRadius by vm.cornerRadiusDp.collectAsStateWithLifecycle()
    val currentFontStyle by vm.fontStyle.collectAsStateWithLifecycle()
    val currentSeekStyle by vm.seekStyle.collectAsStateWithLifecycle()
    val hiddenElements by vm.hiddenPlayerElements.collectAsStateWithLifecycle()
    val customButtonOrder by vm.customButtonOrder.collectAsStateWithLifecycle()
    val forYouSectionOrder by vm.forYouSectionOrder.collectAsStateWithLifecycle()
    val hiddenForYouSections by vm.hiddenForYouSections.collectAsStateWithLifecycle()
    val albumGridColumns by vm.albumGridColumns.collectAsStateWithLifecycle()
    val listDensity by vm.listDensity.collectAsStateWithLifecycle()
    val splitUpperRatio by vm.splitPlayerUpperRatio.collectAsStateWithLifecycle()
    val coverShape by vm.playerCoverShape.collectAsStateWithLifecycle()
    val backdropBlur by vm.playerBackdropBlur.collectAsStateWithLifecycle()
    val backdropDim by vm.playerBackdropDim.collectAsStateWithLifecycle()
    val artworkGlow by vm.playerArtworkGlow.collectAsStateWithLifecycle()
    val swipeSkip by vm.playerSwipeSkip.collectAsStateWithLifecycle()
    val artworkTapAction by vm.artworkTapAction.collectAsStateWithLifecycle()
    val artworkLongPressAction by vm.artworkLongPressAction.collectAsStateWithLifecycle()
    val seekbarHeight by vm.playerSeekbarHeight.collectAsStateWithLifecycle()
    val playerState by vm.player.state.collectAsStateWithLifecycle()
    val isFavorite by vm.isCurrentFavorite.collectAsStateWithLifecycle()

    val previewTarget = remember(selectedTab, lookSubTab, controlsSubTab) {
        when (selectedTab) {
            0 -> if (lookSubTab == 0) CustomizePreviewTarget.COLORS_AND_SKINS else CustomizePreviewTarget.PLAYER_STAGE
            1 -> CustomizePreviewTarget.PLAYER_STAGE
            2 -> if (controlsSubTab == 0) CustomizePreviewTarget.BUTTONS else CustomizePreviewTarget.ELEMENTS
            else -> CustomizePreviewTarget.HOME_AND_LIBRARY
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PulseTopBar(
            title = "Custom Player Studio",
            subtitle = "One-tap bundles · ${PlayerLayoutMode.entries.size} layouts & skins",
            onBack = { vm.back() },
            backTestTag = "customize_back_button",
            actions = {
                IconButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("customize_reset_button")
                ) {
                    Icon(
                        Icons.Rounded.RestartAlt,
                        contentDescription = "Reset Customization",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        )

        LiveCustomizePreviewCard(
            target = previewTarget,
            expanded = previewExpanded,
            onToggleExpanded = { previewExpanded = !previewExpanded },
            onOpenFullPlayer = { vm.openNowPlaying() },
            layoutMode = currentLayout,
            playerThemeId = currentThemeId,
            buttonPresetId = currentButtonPresetId,
            customButtonOrder = customButtonOrder,
            hiddenPlayerElements = hiddenElements,
            seekStyle = currentSeekStyle,
            themeMode = currentThemeMode,
            skinId = currentSkinId,
            wallpaperPath = currentWallpaperPath,
            colorSource = currentColorSource,
            seedColor = currentSeedColor,
            artworkAccent = currentArtworkAccent,
            cornerRadiusDp = currentCornerRadius,
            fontStyle = currentFontStyle,
            forYouSectionOrder = forYouSectionOrder,
            hiddenForYouSections = hiddenForYouSections,
            albumGridColumns = albumGridColumns,
            listDensity = listDensity,
            playbackState = playerState,
            isFavorite = isFavorite,
            splitUpperRatio = splitUpperRatio,
            coverShape = coverShape,
            backdropBlur = backdropBlur,
            backdropDim = backdropDim,
            artworkGlow = artworkGlow,
            seekbarHeight = seekbarHeight,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        // One-tap curated preset bundles
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.AutoFixHigh,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            studioPresetBundles.forEach { bundle ->
                AssistChip(
                    onClick = {
                        vm.setThemeMode(bundle.themeMode)
                        vm.setSkin(bundle.skinId)
                        vm.setColorSource(bundle.colorSource)
                        vm.setWallpaper(bundle.wallpaperPath)
                        bundle.glassBorderStyle?.let { vm.setGlassBorderStyle(it) }
                        vm.setPlayerLayout(bundle.layout)
                        vm.applyPlayerTheme(bundle.playerThemeId)
                        vm.setButtonPreset(bundle.buttonPresetId)
                        vm.setFontStyle(bundle.fontStyle)
                        vm.setCornerRadius(bundle.cornerRadiusDp)
                        vm.snackbarMessage.value = "Applied '${bundle.label}' style"
                    },
                    label = { Text(bundle.label, fontWeight = FontWeight.SemiBold) },
                    shape = CircleShape,
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        labelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("studio_bundle_${bundle.id}")
                )
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 16.dp,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            tabs.forEachIndexed { index, (title, icon) ->
                Tab(
                    selected = selectedTab == index,
                    onClick = {
                        vm.customizeSelectedTab.value = index
                        recommendationNotice = null
                    },
                    modifier = Modifier.testTag("customize_tab_$index"),
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(title)
                        }
                    }
                )
            }
        }

        if (selectedTab == 0 || selectedTab == 2) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val labels = if (selectedTab == 0) listOf("Colors & Skins", "Stage Themes") else listOf("Button Presets", "Visible Elements")
                val activeSub = if (selectedTab == 0) lookSubTab else controlsSubTab
                val subIcons = if (selectedTab == 0) {
                    listOf(Icons.Rounded.Checkroom, Icons.Rounded.Palette)
                } else {
                    listOf(Icons.Rounded.GridView, Icons.Rounded.Tune)
                }
                labels.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = activeSub == idx,
                        onClick = {
                            if (selectedTab == 0) lookSubTab = idx else controlsSubTab = idx
                        },
                        leadingIcon = { Icon(subIcons[idx], contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        } else {
            Spacer(Modifier.height(8.dp))
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (selectedTab) {
                0 -> {
                    if (lookSubTab == 0) {
                        ColorsAndSkinsTab(
                            listState = vm.lazyListStateFor("customize_4"),
                            themeMode = currentThemeMode,
                            skinId = currentSkinId,
                            colorSource = currentColorSource,
                            seedColor = currentSeedColor,
                            cornerRadiusDp = currentCornerRadius,
                            fontStyle = currentFontStyle,
                            onSetThemeMode = vm::setThemeMode,
                            onSetSkin = vm::setSkin,
                            onSetColorSource = vm::setColorSource,
                            onSetSeedColor = vm::setSeedColor,
                            onSetCornerRadius = vm::setCornerRadius,
                            onSetFontStyle = vm::setFontStyle,
                            headerContent = {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    SavedStudioPresetsCard(vm)
                                    CustomizeGlassAndGrainCard(vm)
                                }
                            }
                        )
                    } else {
                        ThemesTab(
                            listState = vm.lazyListStateFor("customize_1"),
                            currentId = currentThemeId,
                            onSelect = vm::applyPlayerTheme
                        )
                    }
                }
                1 -> LayoutsTab(
                    listState = vm.lazyListStateFor("customize_0"),
                    current = currentLayout,
                    splitUpperRatio = splitUpperRatio,
                    coverShape = coverShape,
                    backdropBlur = backdropBlur,
                    backdropDim = backdropDim,
                    artworkGlow = artworkGlow,
                    swipeSkip = swipeSkip,
                    artworkTapAction = artworkTapAction,
                    artworkLongPressAction = artworkLongPressAction,
                    seekbarHeight = seekbarHeight,
                    onSelect = vm::setPlayerLayout,
                    onSplitRatioChange = vm::setSplitPlayerUpperRatio,
                    onCoverShapeChange = vm::setPlayerCoverShape,
                    onBackdropBlurChange = vm::setPlayerBackdropBlur,
                    onBackdropDimChange = vm::setPlayerBackdropDim,
                    onArtworkGlowChange = vm::setPlayerArtworkGlow,
                    onSwipeSkipChange = vm::setPlayerSwipeSkip,
                    onArtworkTapChange = vm::setArtworkTapAction,
                    onArtworkLongPressChange = vm::setArtworkLongPressAction,
                    onSeekbarHeightChange = vm::setPlayerSeekbarHeight,
                    extraContent = { CustomizeLyricsAppearanceCard(vm) }
                )
                2 -> {
                    if (controlsSubTab == 0) {
                        ButtonsTab(
                            listState = vm.lazyListStateFor("customize_2"),
                            currentId = currentButtonPresetId,
                            placedButtons = customButtonOrder,
                            onSelect = vm::setButtonPreset,
                            onUpdateOrder = vm::setCustomButtonOrder,
                            recommendation = recommendationNotice,
                            onRecommend = { goal, presetId ->
                                vm.setButtonPreset(presetId)
                                recommendationNotice = "Applied '$goal' button preset."
                            },
                            headerContent = { CustomizeHapticsAndSeekCard(vm) }
                        )
                    } else {
                        ElementsTab(
                            listState = vm.lazyListStateFor("customize_3"),
                            hiddenKeys = hiddenElements,
                            onToggle = vm::setPlayerElementVisible
                        )
                    }
                }
                else -> HomeAndLibraryTab(
                    listState = vm.lazyListStateFor("customize_5"),
                    vm = vm
                )
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Customization", fontWeight = FontWeight.Bold) },
            text = { Text("Reset just the active tab or restore every appearance and player customization to defaults?") },
            confirmButton = {
                TextButton(
                    modifier = Modifier.heightIn(min = 48.dp),
                    onClick = {
                        when (selectedTab) {
                            0 -> {
                                vm.setThemeMode(ThemeMode.DARK)
                                vm.setSkin("studio_amber")
                                vm.setColorSource(ColorSource.PULSE_PALETTE)
                                vm.setSeedColor(0)
                                vm.setCornerRadius(16)
                                vm.setFontStyle(FontStylePreset.MODERN)
                                vm.setGlassBorderStyle(GlassBorderStyle.SUBTLE)
                                vm.setFilmGrainEnabled(true)
                                vm.applyPlayerTheme("atmospheric_queue")
                            }
                            1 -> {
                                vm.setPlayerLayout(PlayerLayoutMode.ATMOSPHERIC_QUEUE)
                                vm.setSplitPlayerUpperRatio(0.40f)
                                vm.setPlayerCoverShape("ROUNDED")
                                vm.setPlayerBackdropBlur(0.60f)
                                vm.setPlayerBackdropDim(0.55f)
                                vm.setPlayerArtworkGlow(true)
                                vm.setPlayerSwipeSkip(true)
                                vm.setArtworkTapAction(ArtworkGestureAction.PLAY_PAUSE)
                                vm.setArtworkLongPressAction(ArtworkGestureAction.SONG_DETAILS)
                                vm.setPlayerSeekbarHeight("MEDIUM")
                                vm.setLyricsTextSize(LyricsTextSize.STANDARD)
                                vm.setLyricsAlignment(LyricsAlignment.CENTER)
                                vm.setLyricsLineSpacing(LyricsLineSpacing.BALANCED)
                                vm.setLyricsDimLevel(LyricsDimLevel.BALANCED)
                                vm.setLyricsSoftBlur(false)
                            }
                            2 -> {
                                vm.setButtonPreset("centered")
                                vm.setCustomButtonOrder(listOf("Shuffle", "Previous", "Play/Pause", "Next", "Repeat", "Favorite", "Queue", "More"))
                                vm.clearHiddenPlayerElements()
                                vm.setHapticStrength(HapticStrength.LIGHT)
                                vm.setSeekStepSeconds(10)
                                vm.setDoubleTapSeekEnabled(true)
                            }
                            else -> {
                                vm.resetForYouLayout()
                                vm.setListDensity(1)
                                vm.setAlbumGridColumns(2)
                                vm.setAnimationIntensity(2)
                                vm.setVisualizerStyle(VisualizerStyle.BARS)
                                vm.setMiniPlayerPartyMode(false)
                                vm.setMiniPlayerStyle(MiniPlayerStyle.FLOATING_PILL)
                                vm.setMiniPlayerProgressPos(MiniPlayerProgressPos.BOTTOM)
                                vm.setMiniPlayerExtraAction(MiniPlayerExtraAction.AUTO)
                                vm.setMiniPlayerArtworkSpin(true)
                                vm.setBottomNavLabelMode(BottomNavLabelMode.ALWAYS)
                                vm.setWidgetOpacityPreset(WidgetOpacityPreset.SOLID)
                                vm.setWidgetLayoutStyle(WidgetLayoutStyle.STANDARD)
                                vm.setWidgetShowProgress(true)
                                vm.setWidgetShowFavorite(true)
                            }
                        }
                        showResetDialog = false
                    }
                ) { Text("Reset This Tab") }
            },
            dismissButton = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        modifier = Modifier.heightIn(min = 48.dp),
                        onClick = {
                            vm.setPlayerLayout(PlayerLayoutMode.ATMOSPHERIC_QUEUE)
                            vm.setSplitPlayerUpperRatio(0.40f)
                            vm.setPlayerCoverShape("ROUNDED")
                            vm.setPlayerBackdropBlur(0.60f)
                            vm.setPlayerBackdropDim(0.55f)
                            vm.setPlayerArtworkGlow(true)
                            vm.setPlayerSwipeSkip(true)
                            vm.setArtworkTapAction(ArtworkGestureAction.PLAY_PAUSE)
                            vm.setArtworkLongPressAction(ArtworkGestureAction.SONG_DETAILS)
                            vm.setPlayerSeekbarHeight("MEDIUM")
                            vm.applyPlayerTheme("atmospheric_queue")
                            vm.setButtonPreset("centered")
                            vm.setCustomButtonOrder(listOf("Shuffle", "Previous", "Play/Pause", "Next", "Repeat", "Favorite", "Queue", "More"))
                            vm.clearHiddenPlayerElements()
                            vm.setThemeMode(ThemeMode.DARK)
                            vm.setSkin("studio_amber")
                            vm.setColorSource(ColorSource.PULSE_PALETTE)
                            vm.setSeedColor(0)
                            vm.setCornerRadius(16)
                            vm.setFontStyle(FontStylePreset.MODERN)
                            vm.resetForYouLayout()
                            vm.setListDensity(1)
                            vm.setAlbumGridColumns(2)
                            vm.setAnimationIntensity(2)
                            vm.setVisualizerStyle(VisualizerStyle.BARS)
                            vm.setMiniPlayerPartyMode(false)
                            vm.setLyricsTextSize(LyricsTextSize.STANDARD)
                            vm.setLyricsAlignment(LyricsAlignment.CENTER)
                            vm.setLyricsLineSpacing(LyricsLineSpacing.BALANCED)
                            vm.setLyricsDimLevel(LyricsDimLevel.BALANCED)
                            vm.setLyricsSoftBlur(false)
                            vm.setMiniPlayerStyle(MiniPlayerStyle.FLOATING_PILL)
                            vm.setMiniPlayerProgressPos(MiniPlayerProgressPos.BOTTOM)
                            vm.setMiniPlayerExtraAction(MiniPlayerExtraAction.AUTO)
                            vm.setMiniPlayerArtworkSpin(true)
                            vm.setBottomNavLabelMode(BottomNavLabelMode.ALWAYS)
                            vm.setGlassBorderStyle(GlassBorderStyle.SUBTLE)
                            vm.setFilmGrainEnabled(true)
                            vm.setWidgetOpacityPreset(WidgetOpacityPreset.SOLID)
                            vm.setWidgetLayoutStyle(WidgetLayoutStyle.STANDARD)
                            vm.setWidgetShowProgress(true)
                            vm.setWidgetShowFavorite(true)
                            vm.setHapticStrength(HapticStrength.LIGHT)
                            vm.setSeekStepSeconds(10)
                            vm.setDoubleTapSeekEnabled(true)
                            showResetDialog = false
                        }
                    ) { Text("Reset All", color = MaterialTheme.colorScheme.error) }
                    TextButton(
                        onClick = { showResetDialog = false },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Cancel") }
                }
            }
        )
    }
}
