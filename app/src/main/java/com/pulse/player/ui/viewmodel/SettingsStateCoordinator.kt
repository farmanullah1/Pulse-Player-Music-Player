package com.pulse.player.ui.viewmodel

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import com.pulse.player.data.db.PulseDb
import com.pulse.player.data.db.TrackWithFav
import com.pulse.player.data.scan.ArtworkLoader
import com.pulse.player.data.settings.AlbumsLayoutStyle
import com.pulse.player.data.settings.AnimationSpeedPreset
import com.pulse.player.data.settings.ArtistsLayoutStyle
import com.pulse.player.data.settings.ArtworkGestureAction
import com.pulse.player.data.settings.ArtworkRadiusMode
import com.pulse.player.data.settings.BottomBarStyle
import com.pulse.player.data.settings.BottomNavLabelMode
import com.pulse.player.data.settings.CardSurfaceStyle
import com.pulse.player.data.settings.ChromeConfig
import com.pulse.player.data.settings.ColorEngineConfig
import com.pulse.player.data.settings.ColorSource
import com.pulse.player.data.settings.CustomizationProfile
import com.pulse.player.data.settings.FontStylePreset
import com.pulse.player.data.settings.GlassBorderStyle
import com.pulse.player.data.settings.HapticStrength
import com.pulse.player.data.settings.HexColorCodec
import com.pulse.player.data.settings.IconStylePreset
import com.pulse.player.data.settings.LetterSpacingPreset
import com.pulse.player.data.settings.LookPresetCodec
import com.pulse.player.data.settings.LookPresetSnapshot
import com.pulse.player.data.settings.LyricsAlignment
import com.pulse.player.data.settings.LyricsDimLevel
import com.pulse.player.data.settings.LyricsLineSpacing
import com.pulse.player.data.settings.LyricsTextSize
import com.pulse.player.data.settings.MiniPlayerExtraAction
import com.pulse.player.data.settings.MiniPlayerProgressPos
import com.pulse.player.data.settings.MiniPlayerStyle
import com.pulse.player.data.settings.NavTransitionStyle
import com.pulse.player.data.settings.NpArtworkShape
import com.pulse.player.data.settings.NpBackgroundStyle
import com.pulse.player.data.settings.NpPlayButtonShape
import com.pulse.player.data.settings.PlaylistsLayoutStyle
import com.pulse.player.data.settings.SavedStudioPreset
import com.pulse.player.data.settings.ScreenLayoutConfig
import com.pulse.player.data.settings.SeekStylePreset
import com.pulse.player.data.settings.SettingsStore
import com.pulse.player.data.settings.ShakeSensitivity
import com.pulse.player.data.settings.ShareCardTheme
import com.pulse.player.data.settings.SpacingScalePreset
import com.pulse.player.data.settings.StudioPresetCodec
import com.pulse.player.data.settings.ThemeMode
import com.pulse.player.data.settings.ThemeScheduleConfig
import com.pulse.player.data.settings.TopBarStyle
import com.pulse.player.data.settings.TrackRowDensity
import com.pulse.player.data.settings.TrackSwipeAction
import com.pulse.player.data.settings.TypographyComfortConfig
import com.pulse.player.data.settings.VisualizerStyle
import com.pulse.player.data.settings.WidgetLayoutStyle
import com.pulse.player.data.settings.WidgetOpacityPreset
import java.util.UUID
import com.pulse.player.playback.PlaybackEngine
import com.pulse.player.playback.PlayerController
import com.pulse.player.playback.toTrack
import com.pulse.player.ui.screens.PlayerLayoutMode
import com.pulse.player.ui.theme.ArtworkPalette
import com.pulse.player.ui.util.TempoPitchPreset
import com.pulse.player.ui.widget.WidgetStateStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.pulse.player.ui.theme.Pulse as PulseColors

class SettingsStateCoordinator(
    private val app: Application,
    private val db: PulseDb,
    private val settings: SettingsStore,
    private val player: PlayerController,
    private val crossfadeEqualPower: StateFlow<Boolean>,
    private val scope: CoroutineScope,
    private val onLibraryFiltersChanged: () -> Unit = {}
) {
    val themeMode: StateFlow<ThemeMode> = settings.themeMode.stateIn(scope, SharingStarted.Eagerly, ThemeMode.DARK)
    val skinId: StateFlow<String> = settings.skinId.stateIn(scope, SharingStarted.Eagerly, "studio_amber")
    val playerThemeId: StateFlow<String> = settings.playerThemeId.stateIn(scope, SharingStarted.Eagerly, "atmospheric_queue")
    val activePlayerLayout: StateFlow<PlayerLayoutMode> = settings.playerLayoutId
        .map { PlayerLayoutMode.fromId(it) }.stateIn(scope, SharingStarted.Eagerly, PlayerLayoutMode.ATMOSPHERIC_QUEUE)
    val wallpaperPath: StateFlow<String?> = settings.wallpaperPath.stateIn(scope, SharingStarted.Eagerly, null)
    val reducedMotion: StateFlow<Boolean> = settings.reducedMotion.stateIn(scope, SharingStarted.Eagerly, false)
    val fadeEnabled: StateFlow<Boolean> = settings.fadeEnabled.stateIn(scope, SharingStarted.Eagerly, true)
    val colorSource: StateFlow<ColorSource> = settings.colorSource.stateIn(scope, SharingStarted.Eagerly, ColorSource.PULSE_PALETTE)
    val seedColor: StateFlow<Int> = settings.seedColor.stateIn(scope, SharingStarted.Eagerly, 0)
    val cornerRadiusDp: StateFlow<Int> = settings.cornerRadiusDp.stateIn(scope, SharingStarted.Eagerly, 16)
    val buttonPresetId: StateFlow<String> = settings.buttonPresetId.stateIn(scope, SharingStarted.Eagerly, "centered")
    val onlineFeaturesEnabled: StateFlow<Boolean> = settings.onlineFeaturesEnabled.stateIn(scope, SharingStarted.Eagerly, false)
    val offlineOnlyMode: StateFlow<Boolean> = settings.offlineOnlyMode.stateIn(scope, SharingStarted.Eagerly, false)
    val animationIntensity: StateFlow<Int> = settings.animationIntensity.stateIn(scope, SharingStarted.Eagerly, 2)
    val listDensity: StateFlow<Int> = settings.listDensity.stateIn(scope, SharingStarted.Eagerly, 1)
    val albumGridColumns: StateFlow<Int> = settings.albumGridColumns.stateIn(scope, SharingStarted.Eagerly, 2)
    val minDurationSec: StateFlow<Int> = settings.minDurationSec.stateIn(scope, SharingStarted.Eagerly, 30)
    val minFileSizeKb: StateFlow<Int> = settings.minFileSizeKb.stateIn(scope, SharingStarted.Eagerly, 0)
    val crossfadeSeconds: StateFlow<Int> = settings.crossfadeSeconds.stateIn(scope, SharingStarted.Eagerly, 0)
    val homeTabsList: StateFlow<List<String>> = settings.homeTabsList.stateIn(
        scope, SharingStarted.Eagerly, listOf("For you", "Songs", "Playlists", "Folders", "Albums", "Artists")
    )
    val fontStyle: StateFlow<FontStylePreset> = settings.fontStyle.stateIn(scope, SharingStarted.Eagerly, FontStylePreset.MODERN)
    val seekStyle: StateFlow<SeekStylePreset> = settings.seekStyle.stateIn(scope, SharingStarted.Eagerly, SeekStylePreset.WAVEFORM)
    val hiddenPlayerElements: StateFlow<Set<String>> = settings.hiddenPlayerElements.stateIn(scope, SharingStarted.Eagerly, emptySet())
    val customButtonOrder: StateFlow<List<String>> = settings.customButtonOrder.stateIn(
        scope, SharingStarted.Eagerly, listOf("Shuffle", "Previous", "Play/Pause", "Next", "Repeat", "Favorite", "Queue", "More")
    )
    val forYouSectionOrder: StateFlow<List<String>> = settings.forYouSectionOrder.stateIn(
        scope, SharingStarted.Eagerly, SettingsStore.DEFAULT_FOR_YOU_SECTIONS
    )
    val hiddenForYouSections: StateFlow<Set<String>> = settings.hiddenForYouSections.stateIn(scope, SharingStarted.Eagerly, emptySet())
    val sleepFadeSec: StateFlow<Int> = settings.sleepFadeSec.stateIn(scope, SharingStarted.Eagerly, 10)
    val splitPlayerUpperRatio: StateFlow<Float> = settings.splitPlayerUpperRatio.stateIn(scope, SharingStarted.Eagerly, 0.40f)
    val playerCoverShape: StateFlow<String> = settings.playerCoverShape.stateIn(scope, SharingStarted.Eagerly, "ROUNDED")
    val playerBackdropBlur: StateFlow<Float> = settings.playerBackdropBlur.stateIn(scope, SharingStarted.Eagerly, 0.60f)
    val playerBackdropDim: StateFlow<Float> = settings.playerBackdropDim.stateIn(scope, SharingStarted.Eagerly, 0.55f)
    val playerArtworkGlow: StateFlow<Boolean> = settings.playerArtworkGlow.stateIn(scope, SharingStarted.Eagerly, true)
    val playerSwipeSkip: StateFlow<Boolean> = settings.playerSwipeSkip.stateIn(scope, SharingStarted.Eagerly, true)
    val playerSeekbarHeight: StateFlow<String> = settings.playerSeekbarHeight.stateIn(scope, SharingStarted.Eagerly, "MEDIUM")
    val onboardingCompleted: StateFlow<Boolean?> = settings.onboardingCompleted.stateIn(scope, SharingStarted.Eagerly, null)
    val nowPlayingSpectrumEnabled: StateFlow<Boolean> = settings.nowPlayingSpectrumEnabled.stateIn(scope, SharingStarted.Eagerly, true)
    val visualizerStyle: StateFlow<VisualizerStyle> = settings.visualizerStyle.stateIn(scope, SharingStarted.Eagerly, VisualizerStyle.BARS)
    val miniPlayerPartyMode: StateFlow<Boolean> = settings.miniPlayerPartyMode.stateIn(scope, SharingStarted.Eagerly, false)
    val trackSwipeRightAction: StateFlow<TrackSwipeAction> = settings.trackSwipeRightAction.stateIn(scope, SharingStarted.Eagerly, TrackSwipeAction.PLAY_NEXT)
    val trackSwipeLeftAction: StateFlow<TrackSwipeAction> = settings.trackSwipeLeftAction.stateIn(scope, SharingStarted.Eagerly, TrackSwipeAction.TOGGLE_FAVORITE)
    val artworkTapAction: StateFlow<ArtworkGestureAction> = settings.artworkTapAction.stateIn(scope, SharingStarted.Eagerly, ArtworkGestureAction.PLAY_PAUSE)
    val artworkLongPressAction: StateFlow<ArtworkGestureAction> = settings.artworkLongPressAction.stateIn(scope, SharingStarted.Eagerly, ArtworkGestureAction.SONG_DETAILS)
    val personalizationEnabled: StateFlow<Boolean> = settings.personalizationEnabled.stateIn(scope, SharingStarted.Eagerly, true)
    val personalizationResetAtMs: StateFlow<Long> = settings.personalizationResetAtMs.stateIn(scope, SharingStarted.Eagerly, 0L)
    val savedStudioPresets: StateFlow<List<SavedStudioPreset>> = settings.savedStudioPresets.stateIn(scope, SharingStarted.Eagerly, emptyList())
    val lyricsTextSize: StateFlow<LyricsTextSize> = settings.lyricsTextSize.stateIn(scope, SharingStarted.Eagerly, LyricsTextSize.STANDARD)
    val lyricsAlignment: StateFlow<LyricsAlignment> = settings.lyricsAlignment.stateIn(scope, SharingStarted.Eagerly, LyricsAlignment.CENTER)
    val lyricsLineSpacing: StateFlow<LyricsLineSpacing> = settings.lyricsLineSpacing.stateIn(scope, SharingStarted.Eagerly, LyricsLineSpacing.BALANCED)
    val lyricsDimLevel: StateFlow<LyricsDimLevel> = settings.lyricsDimLevel.stateIn(scope, SharingStarted.Eagerly, LyricsDimLevel.BALANCED)
    val lyricsSoftBlur: StateFlow<Boolean> = settings.lyricsSoftBlur.stateIn(scope, SharingStarted.Eagerly, false)
    val miniPlayerStyle: StateFlow<MiniPlayerStyle> = settings.miniPlayerStyle.stateIn(scope, SharingStarted.Eagerly, MiniPlayerStyle.FLOATING_PILL)
    val miniPlayerProgressPos: StateFlow<MiniPlayerProgressPos> = settings.miniPlayerProgressPos.stateIn(scope, SharingStarted.Eagerly, MiniPlayerProgressPos.BOTTOM)
    val miniPlayerExtraAction: StateFlow<MiniPlayerExtraAction> = settings.miniPlayerExtraAction.stateIn(scope, SharingStarted.Eagerly, MiniPlayerExtraAction.AUTO)
    val miniPlayerArtworkSpin: StateFlow<Boolean> = settings.miniPlayerArtworkSpin.stateIn(scope, SharingStarted.Eagerly, true)
    val bottomNavLabelMode: StateFlow<BottomNavLabelMode> = settings.bottomNavLabelMode.stateIn(scope, SharingStarted.Eagerly, BottomNavLabelMode.ALWAYS)
    val glassBorderStyle: StateFlow<GlassBorderStyle> = settings.glassBorderStyle.stateIn(scope, SharingStarted.Eagerly, GlassBorderStyle.SUBTLE)
    val filmGrainEnabled: StateFlow<Boolean> = settings.filmGrainEnabled.stateIn(scope, SharingStarted.Eagerly, true)
    val widgetOpacityPreset: StateFlow<WidgetOpacityPreset> = settings.widgetOpacityPreset.stateIn(scope, SharingStarted.Eagerly, WidgetOpacityPreset.SOLID)
    val widgetLayoutStyle: StateFlow<WidgetLayoutStyle> = settings.widgetLayoutStyle.stateIn(scope, SharingStarted.Eagerly, WidgetLayoutStyle.STANDARD)
    val widgetShowProgress: StateFlow<Boolean> = settings.widgetShowProgress.stateIn(scope, SharingStarted.Eagerly, true)
    val widgetShowFavorite: StateFlow<Boolean> = settings.widgetShowFavorite.stateIn(scope, SharingStarted.Eagerly, true)
    val hapticStrength: StateFlow<HapticStrength> = settings.hapticStrength.stateIn(scope, SharingStarted.Eagerly, HapticStrength.LIGHT)
    val seekStepSeconds: StateFlow<Int> = settings.seekStepSeconds.stateIn(scope, SharingStarted.Eagerly, 10)
    val doubleTapSeekEnabled: StateFlow<Boolean> = settings.doubleTapSeekEnabled.stateIn(scope, SharingStarted.Eagerly, true)
    val shareCardTheme: StateFlow<ShareCardTheme> = settings.shareCardTheme.stateIn(scope, SharingStarted.Eagerly, ShareCardTheme.ACTIVE)
    val smartShuffleEnabled: StateFlow<Boolean> = settings.smartShuffleEnabled.stateIn(scope, SharingStarted.Eagerly, true)
    val lastTempoPresetId: StateFlow<String> = settings.lastTempoPresetId.stateIn(scope, SharingStarted.Eagerly, TempoPitchPreset.NORMAL.id)
    val frostedBlurIntensity: StateFlow<Float> = settings.frostedBlurIntensity.stateIn(scope, SharingStarted.Eagerly, 0.72f)
    val frostedTintAlpha: StateFlow<Float> = settings.frostedTintAlpha.stateIn(scope, SharingStarted.Eagerly, 0.22f)
    val frostedGlobalChrome: StateFlow<Boolean> = settings.frostedGlobalChrome.stateIn(scope, SharingStarted.Eagerly, true)
    val defaultStartTab: StateFlow<String> = settings.defaultStartTab.stateIn(scope, SharingStarted.Eagerly, "For you")
    val heroGreetingName: StateFlow<String> = settings.heroGreetingName.stateIn(scope, SharingStarted.Eagerly, "")
    val cardSurfaceStyle: StateFlow<CardSurfaceStyle> = settings.cardSurfaceStyle.stateIn(scope, SharingStarted.Eagerly, CardSurfaceStyle.ELEVATED)
    val trackRowDensity: StateFlow<TrackRowDensity> = settings.trackRowDensity.stateIn(scope, SharingStarted.Eagerly, TrackRowDensity.BALANCED)
    val showRowAlbum: StateFlow<Boolean> = settings.showRowAlbum.stateIn(scope, SharingStarted.Eagerly, true)
    val showRowDuration: StateFlow<Boolean> = settings.showRowDuration.stateIn(scope, SharingStarted.Eagerly, true)
    val showRowCodecBadge: StateFlow<Boolean> = settings.showRowCodecBadge.stateIn(scope, SharingStarted.Eagerly, true)
    val showRowArtwork: StateFlow<Boolean> = settings.showRowArtwork.stateIn(scope, SharingStarted.Eagerly, true)
    val showRowFavorite: StateFlow<Boolean> = settings.showRowFavorite.stateIn(scope, SharingStarted.Eagerly, true)
    val npArtworkShape: StateFlow<NpArtworkShape> = settings.npArtworkShape.stateIn(scope, SharingStarted.Eagerly, NpArtworkShape.ROUNDED)
    val npPlayButtonShape: StateFlow<NpPlayButtonShape> = settings.npPlayButtonShape.stateIn(scope, SharingStarted.Eagerly, NpPlayButtonShape.CIRCLE)
    val npBackgroundStyle: StateFlow<NpBackgroundStyle> = settings.npBackgroundStyle.stateIn(scope, SharingStarted.Eagerly, NpBackgroundStyle.BLURRED_ART)
    val animationSpeedPreset: StateFlow<AnimationSpeedPreset> = settings.animationSpeedPreset.stateIn(scope, SharingStarted.Eagerly, AnimationSpeedPreset.NORMAL)
    val navTransitionStyle: StateFlow<NavTransitionStyle> = settings.navTransitionStyle.stateIn(scope, SharingStarted.Eagerly, NavTransitionStyle.FADE)
    val shakeToShuffleSensitivity: StateFlow<ShakeSensitivity> = settings.shakeToShuffleSensitivity.stateIn(scope, SharingStarted.Eagerly, ShakeSensitivity.OFF)
    val colorEngineConfig: StateFlow<ColorEngineConfig> = settings.customization.colorEngineConfig.stateIn(scope, SharingStarted.Eagerly, ColorEngineConfig())
    val themeScheduleConfig: StateFlow<ThemeScheduleConfig> = settings.customization.themeScheduleConfig.stateIn(scope, SharingStarted.Eagerly, ThemeScheduleConfig())
    val chromeConfig: StateFlow<ChromeConfig> = settings.customization.chromeConfig.stateIn(scope, SharingStarted.Eagerly, ChromeConfig())
    val screenLayoutConfig: StateFlow<ScreenLayoutConfig> = settings.customization.screenLayoutConfig.stateIn(scope, SharingStarted.Eagerly, ScreenLayoutConfig())
    val typographyComfortConfig: StateFlow<TypographyComfortConfig> = settings.customization.typographyComfortConfig.stateIn(scope, SharingStarted.Eagerly, TypographyComfortConfig())
    val savedCustomizationProfiles: StateFlow<List<CustomizationProfile>> = settings.customization.savedProfiles.stateIn(scope, SharingStarted.Eagerly, emptyList())
    val artworkAccent = MutableStateFlow(PulseColors.StudioAmber)
    val artworkPalette = MutableStateFlow(ArtworkPalette.Default)

    fun setFrostedBlurIntensity(value: Float) = scope.launch { settings.setFrostedBlurIntensity(value) }
    fun setFrostedTintAlpha(value: Float) = scope.launch { settings.setFrostedTintAlpha(value) }
    fun setFrostedGlobalChrome(enabled: Boolean) = scope.launch { settings.setFrostedGlobalChrome(enabled) }
    fun setDefaultStartTab(tab: String) = scope.launch { settings.setDefaultStartTab(tab) }
    fun setHomeTabsSafe(tabs: List<String>) = scope.launch { settings.setHomeTabsSafe(tabs) }
    fun setHeroGreetingName(name: String) = scope.launch { settings.setHeroGreetingName(name) }
    fun setCardSurfaceStyle(style: CardSurfaceStyle) = scope.launch { settings.setCardSurfaceStyle(style) }
    fun setTrackRowDensity(density: TrackRowDensity) = scope.launch { settings.setTrackRowDensity(density) }
    fun setShowRowAlbum(show: Boolean) = scope.launch { settings.setShowRowAlbum(show) }
    fun setShowRowDuration(show: Boolean) = scope.launch { settings.setShowRowDuration(show) }
    fun setShowRowCodecBadge(show: Boolean) = scope.launch { settings.setShowRowCodecBadge(show) }
    fun setShowRowArtwork(show: Boolean) = scope.launch { settings.setShowRowArtwork(show) }
    fun setShowRowFavorite(show: Boolean) = scope.launch { settings.setShowRowFavorite(show) }
    fun setNpArtworkShape(shape: NpArtworkShape) = scope.launch { settings.setNpArtworkShape(shape) }
    fun setNpPlayButtonShape(shape: NpPlayButtonShape) = scope.launch { settings.setNpPlayButtonShape(shape) }
    fun setNpBackgroundStyle(style: NpBackgroundStyle) = scope.launch { settings.setNpBackgroundStyle(style) }
    fun setAnimationSpeedPreset(preset: AnimationSpeedPreset) = scope.launch { settings.setAnimationSpeedPreset(preset) }
    fun setNavTransitionStyle(style: NavTransitionStyle) = scope.launch { settings.setNavTransitionStyle(style) }
    fun setShakeToShuffleSensitivity(sensitivity: ShakeSensitivity) = scope.launch { settings.setShakeToShuffleSensitivity(sensitivity) }

    // Extended Color Engine & Schedule setters
    fun setSecondarySeedColor(argb: Int) = scope.launch { settings.customization.setSecondarySeedColor(argb) }
    fun setColorVibrancy(v: Float) = scope.launch { settings.customization.setColorVibrancy(v) }
    fun setSurfaceTintStrength(v: Float) = scope.launch { settings.customization.setSurfaceTintStrength(v) }
    fun setHighContrastText(enabled: Boolean) = scope.launch { settings.customization.setHighContrastText(enabled) }
    fun setScreenAccentOverride(screenKey: String, argb: Int?) = scope.launch { settings.customization.setScreenAccentOverride(screenKey, argb) }
    fun setWallpaperBlur(v: Float) = scope.launch { settings.customization.setWallpaperBlur(v) }
    fun setWallpaperDim(v: Float) = scope.launch { settings.customization.setWallpaperDim(v) }
    fun setThemeScheduleEnabled(enabled: Boolean) = scope.launch { settings.customization.setThemeScheduleEnabled(enabled) }
    fun setThemeDayStartHour(hour: Int) = scope.launch { settings.customization.setThemeDayStartHour(hour) }
    fun setThemeNightStartHour(hour: Int) = scope.launch { settings.customization.setThemeNightStartHour(hour) }
    fun setThemeDayMode(mode: ThemeMode) = scope.launch { settings.customization.setThemeDayMode(mode) }
    fun setThemeNightMode(mode: ThemeMode) = scope.launch { settings.customization.setThemeNightMode(mode) }

    // Chrome setters
    fun setBottomBarStyle(style: BottomBarStyle) = scope.launch { settings.customization.setBottomBarStyle(style) }
    fun setSwipeTabsEnabled(enabled: Boolean) = scope.launch { settings.customization.setSwipeTabsEnabled(enabled) }
    fun setTopBarStyle(style: TopBarStyle) = scope.launch { settings.customization.setTopBarStyle(style) }
    fun setHeaderShortcutOrder(order: List<String>) = scope.launch { settings.customization.setHeaderShortcutOrder(order) }
    fun setHeaderShortcutVisible(id: String, visible: Boolean) = scope.launch { settings.customization.setHeaderShortcutVisible(id, visible) }

    // Per-screen setters
    fun setSongsShowAlphaScroller(show: Boolean) = scope.launch { settings.customization.setSongsShowAlphaScroller(show) }
    fun setAlbumsLayoutStyle(style: AlbumsLayoutStyle) = scope.launch { settings.customization.setAlbumsLayoutStyle(style) }
    fun setAlbumsShowMetadata(show: Boolean) = scope.launch { settings.customization.setAlbumsShowMetadata(show) }
    fun setArtistsLayoutStyle(style: ArtistsLayoutStyle) = scope.launch { settings.customization.setArtistsLayoutStyle(style) }
    fun setArtistsGridColumns(cols: Int) = scope.launch { settings.customization.setArtistsGridColumns(cols) }
    fun setPlaylistsLayoutStyle(style: PlaylistsLayoutStyle) = scope.launch { settings.customization.setPlaylistsLayoutStyle(style) }
    fun setPlaylistsShowMeta(show: Boolean) = scope.launch { settings.customization.setPlaylistsShowMeta(show) }
    fun setFoldersShowTrackCount(show: Boolean) = scope.launch { settings.customization.setFoldersShowTrackCount(show) }
    fun setArtworkRadiusMode(mode: ArtworkRadiusMode) = scope.launch { settings.customization.setArtworkRadiusMode(mode) }

    // Typography & comfort setters
    fun setFontScale(scale: Float) = scope.launch { settings.customization.setFontScale(scale) }
    fun setLetterSpacingPreset(preset: LetterSpacingPreset) = scope.launch { settings.customization.setLetterSpacingPreset(preset) }
    fun setUppercaseSectionLabels(enabled: Boolean) = scope.launch { settings.customization.setUppercaseSectionLabels(enabled) }
    fun setIconStylePreset(preset: IconStylePreset) = scope.launch { settings.customization.setIconStylePreset(preset) }
    fun setSpacingScalePreset(preset: SpacingScalePreset) = scope.launch { settings.customization.setSpacingScalePreset(preset) }
    fun setKeepScreenOnNowPlaying(enabled: Boolean) = scope.launch { settings.customization.setKeepScreenOnNowPlaying(enabled) }
    fun setLyricsBeatGlow(enabled: Boolean) = scope.launch { settings.customization.setLyricsBeatGlow(enabled) }

    // Section resets
    fun resetLayoutDefaults() = scope.launch { settings.resetLayoutDefaults() }
    fun resetCardStyleDefaults() = scope.launch { settings.resetCardStyleDefaults() }
    fun resetNowPlayingStyleDefaults() = scope.launch { settings.resetNowPlayingStyleDefaults() }
    fun resetMotionDefaults() = scope.launch { settings.resetMotionDefaults() }
    fun resetColorEngineDefaults() = scope.launch { settings.customization.resetColorEngineDefaults() }
    fun resetChromeDefaults() = scope.launch { settings.customization.resetChromeDefaults() }
    fun resetScreenLayoutsDefaults() = scope.launch { settings.customization.resetScreenLayoutsDefaults() }
    fun resetTypographyDefaults() = scope.launch { settings.customization.resetTypographyDefaults() }
    fun resetAllVisualDefaults() = scope.launch { settings.resetAllVisualDefaults() }

    // Profile CRUD
    fun captureCustomizationProfile(id: String = UUID.randomUUID().toString().take(12), name: String): CustomizationProfile {
        val code = LookPresetCodec.encode(captureLookPreset())
        val hex = HexColorCodec.toHexRgb(if (seedColor.value != 0) seedColor.value else 0xFFF5A623.toInt())
        return CustomizationProfile(
            id = id,
            name = name,
            updatedAtMs = System.currentTimeMillis(),
            themeMode = themeMode.value,
            skinId = skinId.value,
            colorSource = colorSource.value,
            seedColor = seedColor.value,
            accentHexPreview = hex,
            lookCode = code
        )
    }
    fun upsertCustomizationProfile(profile: CustomizationProfile) = scope.launch { settings.customization.upsertProfile(profile) }
    fun renameCustomizationProfile(id: String, newName: String) = scope.launch { settings.customization.renameProfile(id, newName) }
    fun deleteCustomizationProfile(id: String) = scope.launch { settings.customization.deleteProfile(id) }
    fun duplicateCustomizationProfile(sourceId: String) = scope.launch {
        settings.customization.duplicateProfile(sourceId, UUID.randomUUID().toString().take(12), System.currentTimeMillis())
    }

    fun captureLookPreset(): LookPresetSnapshot {
        val ce = colorEngineConfig.value
        val sc = themeScheduleConfig.value
        val ch = chromeConfig.value
        val sl = screenLayoutConfig.value
        val tc = typographyComfortConfig.value
        return LookPresetSnapshot(
            cornerRadiusDp = cornerRadiusDp.value,
            cardSurfaceStyle = cardSurfaceStyle.value,
            trackRowDensity = trackRowDensity.value,
            showRowAlbum = showRowAlbum.value,
            showRowDuration = showRowDuration.value,
            showRowCodecBadge = showRowCodecBadge.value,
            showRowArtwork = showRowArtwork.value,
            showRowFavorite = showRowFavorite.value,
            npArtworkShape = npArtworkShape.value,
            npPlayButtonShape = npPlayButtonShape.value,
            npBackgroundStyle = npBackgroundStyle.value,
            animationSpeed = animationSpeedPreset.value,
            navTransitionStyle = navTransitionStyle.value,
            shakeSensitivity = shakeToShuffleSensitivity.value,
            heroGreetingName = heroGreetingName.value,
            homeTabs = homeTabsList.value,
            defaultStartTab = defaultStartTab.value,
            forYouOrder = forYouSectionOrder.value,
            hiddenForYouSections = hiddenForYouSections.value.toList(),
            themeMode = themeMode.value,
            skinId = skinId.value,
            colorSource = colorSource.value,
            seedColor = seedColor.value,
            secondarySeedColor = ce.secondarySeedColor,
            colorVibrancy = ce.colorVibrancy,
            surfaceTintStrength = ce.surfaceTintStrength,
            highContrastText = ce.highContrastText,
            screenAccentOverrides = ce.screenAccentOverrides,
            wallpaperBlur = ce.wallpaperBlur,
            wallpaperDim = ce.wallpaperDim,
            scheduleEnabled = sc.enabled,
            dayStartHour = sc.dayStartHour,
            nightStartHour = sc.nightStartHour,
            dayMode = sc.dayMode,
            nightMode = sc.nightMode,
            bottomBarStyle = ch.bottomBarStyle,
            bottomNavLabelMode = bottomNavLabelMode.value,
            swipeTabsEnabled = ch.swipeTabsEnabled,
            topBarStyle = ch.topBarStyle,
            headerShortcutOrder = ch.headerShortcutOrder,
            hiddenHeaderShortcuts = ch.hiddenHeaderShortcuts,
            songsShowAlphaScroller = sl.songsShowAlphabetScroller,
            albumsLayoutStyle = sl.albumsLayoutStyle,
            albumsShowMetadata = sl.albumsShowMetadata,
            albumGridColumns = albumGridColumns.value,
            artistsLayoutStyle = sl.artistsLayoutStyle,
            artistsGridColumns = sl.artistsGridColumns,
            playlistsLayoutStyle = sl.playlistsLayoutStyle,
            playlistsShowMeta = sl.playlistsShowMeta,
            foldersShowTrackCount = sl.foldersShowTrackCount,
            artworkRadiusMode = sl.artworkRadiusMode,
            fontStyle = fontStyle.value,
            fontScale = tc.fontScale,
            letterSpacing = tc.letterSpacing,
            uppercaseSectionLabels = tc.uppercaseSectionLabels,
            iconStyle = tc.iconStyle,
            spacingScale = tc.spacingScale,
            keepScreenOnNowPlaying = tc.keepScreenOnNowPlaying,
            lyricsBeatGlow = tc.lyricsBeatGlow,
            seekStyle = seekStyle.value
        )
    }

    fun applyLookPreset(snapshot: LookPresetSnapshot) = scope.launch {
        settings.applyLookPresetSnapshot(snapshot)
    }

    fun setSmartShuffleEnabled(enabled: Boolean) = scope.launch {
        settings.setSmartShuffleEnabled(enabled)
        player.setSmartShuffleEnabled(enabled)
    }

    fun applyAndSaveTempoPreset(preset: TempoPitchPreset) = scope.launch {
        settings.setLastTempoPresetId(preset.id)
        player.applyTempoPitchPreset(
            speed = preset.speed,
            lockPitch = preset.pitchLocked,
            pitchSemitones = preset.pitchSemitones
        )
    }

    fun setThemeMode(m: ThemeMode) = scope.launch { settings.setTheme(m) }
    fun setSkin(id: String) = scope.launch { settings.setSkin(id) }
    fun applyPlayerTheme(id: String) = scope.launch {
        settings.setPlayerTheme(id)
        settings.setPlayerLayout(PlayerLayoutMode.fromId(id).id)
    }
    fun setPlayerLayout(mode: PlayerLayoutMode) = scope.launch {
        settings.setPlayerLayout(mode.id)
        settings.setPlayerTheme(mode.id)
    }
    fun nextPlayerLayout() = setPlayerLayout(PlayerLayoutMode.next(activePlayerLayout.value))
    fun previousPlayerLayout() = setPlayerLayout(PlayerLayoutMode.previous(activePlayerLayout.value))
    fun setWallpaper(path: String?) = scope.launch { settings.setWallpaper(path) }
    fun setReducedMotion(v: Boolean) = scope.launch { settings.setReduced(v) }
    fun setFadeEnabled(v: Boolean) = scope.launch { settings.setFade(v); PlaybackEngine.fadeEnabled = v }
    fun setSleepFadeSec(sec: Int) = scope.launch {
        val safe = sec.coerceIn(0, 30)
        settings.setSleepFadeSec(safe)
        player.setSleepFadeSec(safe)
    }
    fun setSplitPlayerUpperRatio(ratio: Float) = scope.launch {
        val safe = if (ratio.isFinite()) ratio.coerceIn(0.35f, 0.72f) else 0.40f
        settings.setSplitPlayerUpperRatio(safe)
    }
    fun setPlayerCoverShape(shape: String) = scope.launch { settings.setPlayerCoverShape(shape) }
    fun setPlayerBackdropBlur(blur: Float) = scope.launch { settings.setPlayerBackdropBlur(blur) }
    fun setPlayerBackdropDim(dim: Float) = scope.launch { settings.setPlayerBackdropDim(dim) }
    fun setPlayerArtworkGlow(enabled: Boolean) = scope.launch { settings.setPlayerArtworkGlow(enabled) }
    fun setPlayerSwipeSkip(enabled: Boolean) = scope.launch { settings.setPlayerSwipeSkip(enabled) }
    fun setPlayerSeekbarHeight(height: String) = scope.launch { settings.setPlayerSeekbarHeight(height) }
    fun setColorSource(s: ColorSource) = scope.launch { settings.setColorSource(s) }
    fun setSeedColor(argb: Int) = scope.launch { settings.setSeedColor(argb) }
    fun setCornerRadius(dp: Int) = scope.launch { settings.setCornerRadius(dp) }
    fun setButtonPreset(id: String) = scope.launch { settings.setButtonPreset(id) }
    fun setOnlineFeaturesEnabled(v: Boolean) = scope.launch { settings.setOnlineFeaturesEnabled(v) }
    fun setOfflineOnlyMode(v: Boolean) = scope.launch { settings.setOfflineOnlyMode(v) }
    fun setAnimationIntensity(v: Int) = scope.launch { settings.setAnimationIntensity(v) }
    fun setListDensity(v: Int) = scope.launch { settings.setListDensity(v) }
    fun setAlbumGridColumns(v: Int) = scope.launch { settings.setAlbumGridColumns(v) }
    fun setMinDurationSec(sec: Int) = scope.launch {
        settings.setMinDuration(sec.coerceAtLeast(0))
        onLibraryFiltersChanged()
    }
    fun setMinFileSizeKb(v: Int) = scope.launch {
        settings.setMinFileSizeKb(v.coerceAtLeast(0))
        onLibraryFiltersChanged()
    }
    fun setCrossfadeSeconds(sec: Int) = scope.launch {
        val s = sec.coerceIn(0, 12)
        settings.setCrossfadeSeconds(s)
        PlaybackEngine.setCrossfadeSeconds(s, crossfadeEqualPower.value)
    }
    fun setHomeTabs(tabs: List<String>) = scope.launch { settings.setHomeTabs(tabs) }
    fun setFontStyle(preset: FontStylePreset) = scope.launch { settings.setFontStyle(preset) }
    fun setSeekStyle(preset: SeekStylePreset) = scope.launch { settings.setSeekStyle(preset) }
    fun setPlayerElementVisible(key: String, visible: Boolean) = scope.launch { settings.setPlayerElementVisible(key, visible) }
    fun clearHiddenPlayerElements() = scope.launch { settings.clearHiddenPlayerElements() }
    fun setCustomButtonOrder(order: List<String>) = scope.launch { settings.setCustomButtonOrder(order) }
    fun setForYouSectionOrder(order: List<String>) = scope.launch { settings.setForYouSectionOrder(order) }
    fun setForYouSectionVisible(key: String, visible: Boolean) = scope.launch { settings.setForYouSectionVisible(key, visible) }
    fun resetForYouLayout() = scope.launch { settings.resetForYouLayout() }
    fun setOnboardingCompleted(completed: Boolean) = scope.launch { settings.setOnboardingCompleted(completed) }
    fun setNowPlayingSpectrumEnabled(enabled: Boolean) = scope.launch { settings.setNowPlayingSpectrumEnabled(enabled) }
    fun setVisualizerStyle(style: VisualizerStyle) = scope.launch { settings.setVisualizerStyle(style) }
    fun setMiniPlayerPartyMode(enabled: Boolean) = scope.launch { settings.setMiniPlayerPartyMode(enabled) }
    fun setTrackSwipeRightAction(action: TrackSwipeAction) = scope.launch { settings.setTrackSwipeRightAction(action) }
    fun setTrackSwipeLeftAction(action: TrackSwipeAction) = scope.launch { settings.setTrackSwipeLeftAction(action) }
    fun setArtworkTapAction(action: ArtworkGestureAction) = scope.launch { settings.setArtworkTapAction(action) }
    fun setArtworkLongPressAction(action: ArtworkGestureAction) = scope.launch { settings.setArtworkLongPressAction(action) }
    fun setLyricsTextSize(size: LyricsTextSize) = scope.launch { settings.setLyricsTextSize(size) }
    fun setLyricsAlignment(alignment: LyricsAlignment) = scope.launch { settings.setLyricsAlignment(alignment) }
    fun setLyricsLineSpacing(spacing: LyricsLineSpacing) = scope.launch { settings.setLyricsLineSpacing(spacing) }
    fun setLyricsDimLevel(dim: LyricsDimLevel) = scope.launch { settings.setLyricsDimLevel(dim) }
    fun setLyricsSoftBlur(enabled: Boolean) = scope.launch { settings.setLyricsSoftBlur(enabled) }
    fun setMiniPlayerStyle(style: MiniPlayerStyle) = scope.launch { settings.setMiniPlayerStyle(style) }
    fun setMiniPlayerProgressPos(pos: MiniPlayerProgressPos) = scope.launch { settings.setMiniPlayerProgressPos(pos) }
    fun setMiniPlayerExtraAction(action: MiniPlayerExtraAction) = scope.launch { settings.setMiniPlayerExtraAction(action) }
    fun setMiniPlayerArtworkSpin(enabled: Boolean) = scope.launch { settings.setMiniPlayerArtworkSpin(enabled) }
    fun setBottomNavLabelMode(mode: BottomNavLabelMode) = scope.launch { settings.setBottomNavLabelMode(mode) }
    fun setGlassBorderStyle(style: GlassBorderStyle) = scope.launch { settings.setGlassBorderStyle(style) }
    fun setFilmGrainEnabled(enabled: Boolean) = scope.launch { settings.setFilmGrainEnabled(enabled) }
    fun setHapticStrength(strength: HapticStrength) = scope.launch { settings.setHapticStrength(strength) }
    fun setSeekStepSeconds(seconds: Int) = scope.launch { settings.setSeekStepSeconds(seconds) }
    fun setDoubleTapSeekEnabled(enabled: Boolean) = scope.launch { settings.setDoubleTapSeekEnabled(enabled) }
    fun setShareCardTheme(theme: ShareCardTheme) = scope.launch { settings.setShareCardTheme(theme) }

    fun setWidgetOpacityPreset(preset: WidgetOpacityPreset) = scope.launch {
        settings.setWidgetOpacityPreset(preset)
        WidgetStateStore.writeWidgetAppearance(
            ctx = app,
            opacityPreset = preset,
            layoutStyle = widgetLayoutStyle.value,
            showProgress = widgetShowProgress.value,
            showFavorite = widgetShowFavorite.value,
            scope = scope
        )
    }

    fun setWidgetLayoutStyle(style: WidgetLayoutStyle) = scope.launch {
        settings.setWidgetLayoutStyle(style)
        WidgetStateStore.writeWidgetAppearance(
            ctx = app,
            opacityPreset = widgetOpacityPreset.value,
            layoutStyle = style,
            showProgress = widgetShowProgress.value,
            showFavorite = widgetShowFavorite.value,
            scope = scope
        )
    }

    fun setWidgetShowProgress(show: Boolean) = scope.launch {
        settings.setWidgetShowProgress(show)
        WidgetStateStore.writeWidgetAppearance(
            ctx = app,
            opacityPreset = widgetOpacityPreset.value,
            layoutStyle = widgetLayoutStyle.value,
            showProgress = show,
            showFavorite = widgetShowFavorite.value,
            scope = scope
        )
    }

    fun setWidgetShowFavorite(show: Boolean) = scope.launch {
        settings.setWidgetShowFavorite(show)
        WidgetStateStore.writeWidgetAppearance(
            ctx = app,
            opacityPreset = widgetOpacityPreset.value,
            layoutStyle = widgetLayoutStyle.value,
            showProgress = widgetShowProgress.value,
            showFavorite = show,
            scope = scope
        )
    }

    fun captureCurrentPreset(id: String = StudioPresetCodec.newId(), name: String): SavedStudioPreset =
        SavedStudioPreset(
            id = id,
            name = StudioPresetCodec.sanitizeName(name),
            updatedAtMs = System.currentTimeMillis(),
            themeMode = themeMode.value,
            skinId = skinId.value,
            colorSource = colorSource.value,
            seedColor = seedColor.value,
            fontStyle = fontStyle.value,
            cornerRadiusDp = cornerRadiusDp.value,
            playerLayoutId = activePlayerLayout.value.id,
            playerThemeId = playerThemeId.value,
            buttonPresetId = buttonPresetId.value,
            seekStyle = seekStyle.value,
            lyricsTextSize = lyricsTextSize.value,
            lyricsAlignment = lyricsAlignment.value,
            lyricsLineSpacing = lyricsLineSpacing.value,
            lyricsDimLevel = lyricsDimLevel.value,
            lyricsSoftBlur = lyricsSoftBlur.value,
            miniPlayerStyle = miniPlayerStyle.value,
            miniPlayerProgressPos = miniPlayerProgressPos.value,
            miniPlayerExtraAction = miniPlayerExtraAction.value,
            miniPlayerArtworkSpin = miniPlayerArtworkSpin.value,
            bottomNavLabelMode = bottomNavLabelMode.value,
            glassBorderStyle = glassBorderStyle.value,
            filmGrainEnabled = filmGrainEnabled.value
        )

    fun saveStudioPreset(preset: SavedStudioPreset) = scope.launch { settings.saveStudioPreset(preset) }
    fun renameStudioPreset(id: String, newName: String) = scope.launch { settings.renameStudioPreset(id, newName) }
    fun deleteStudioPreset(id: String) = scope.launch { settings.deleteStudioPreset(id) }

    fun applyStudioPreset(preset: SavedStudioPreset) = scope.launch {
        settings.setTheme(preset.themeMode)
        settings.setSkin(preset.skinId)
        settings.setColorSource(preset.colorSource)
        settings.setSeedColor(preset.seedColor)
        settings.setFontStyle(preset.fontStyle)
        settings.setCornerRadius(preset.cornerRadiusDp)
        settings.setPlayerLayout(PlayerLayoutMode.fromId(preset.playerLayoutId).id)
        settings.setPlayerTheme(preset.playerThemeId)
        settings.setButtonPreset(preset.buttonPresetId)
        settings.setSeekStyle(preset.seekStyle)
        settings.setLyricsTextSize(preset.lyricsTextSize)
        settings.setLyricsAlignment(preset.lyricsAlignment)
        settings.setLyricsLineSpacing(preset.lyricsLineSpacing)
        settings.setLyricsDimLevel(preset.lyricsDimLevel)
        settings.setLyricsSoftBlur(preset.lyricsSoftBlur)
        settings.setMiniPlayerStyle(preset.miniPlayerStyle)
        settings.setMiniPlayerProgressPos(preset.miniPlayerProgressPos)
        settings.setMiniPlayerExtraAction(preset.miniPlayerExtraAction)
        settings.setMiniPlayerArtworkSpin(preset.miniPlayerArtworkSpin)
        settings.setBottomNavLabelMode(preset.bottomNavLabelMode)
        settings.setGlassBorderStyle(preset.glassBorderStyle)
        settings.setFilmGrainEnabled(preset.filmGrainEnabled)
    }

    fun bindPlaybackAndArtwork() {
        player.onSnapshotChanged = { snap ->
            scope.launch(Dispatchers.IO) {
                val activeIds = if (snap.shuffleEnabled) snap.shuffled else snap.original
                val idx = activeIds.indexOf(snap.currentId).coerceAtLeast(0)
                settings.saveQueue(activeIds, idx, snap.positionMs)
            }
        }
        scope.launch { settings.sleepFadeSec.collect { sec -> player.setSleepFadeSec(sec) } }
        scope.launch { settings.smartShuffleEnabled.collect { enabled -> player.setSmartShuffleEnabled(enabled) } }
        scope.launch {
            val savedId = settings.lastTempoPresetId.first()
            val preset = TempoPitchPreset.entries.firstOrNull { it.id == savedId }
            if (preset != null && preset != TempoPitchPreset.NORMAL) {
                player.applyTempoPitchPreset(
                    speed = preset.speed,
                    lockPitch = preset.pitchLocked,
                    pitchSemitones = preset.pitchSemitones
                )
            }
        }
        scope.launch {
            player.state.map { it.artworkUri }.distinctUntilChanged().collectLatest { artUri ->
                if (artUri.isNullOrBlank()) {
                    artworkAccent.value = PulseColors.StudioAmber
                    artworkPalette.value = ArtworkPalette.Default
                    return@collectLatest
                }
                val extracted = withContext(Dispatchers.Default) {
                    val bmp = runCatching { ArtworkLoader.load(app, artUri, 96) }.getOrNull() ?: return@withContext null
                    val palette = runCatching { Palette.from(bmp).generate() }.getOrNull() ?: return@withContext null
                    ArtworkPalette.fromSwatches(
                        vibrantArgb = palette.getVibrantColor(0),
                        lightVibrantArgb = palette.getLightVibrantColor(0),
                        darkVibrantArgb = palette.getDarkVibrantColor(0),
                        mutedArgb = palette.getMutedColor(0),
                        darkMutedArgb = palette.getDarkMutedColor(0),
                        dominantArgb = palette.getDominantColor(0),
                        hasArtwork = true
                    )
                }
                val resolved = extracted ?: ArtworkPalette.Default
                artworkPalette.value = resolved
                artworkAccent.value = resolved.primary
            }
        }
        scope.launch {
            runCatching {
                val (ids, index, pos) = settings.queue.first()
                if (ids.isNotEmpty()) {
                    val entities = withContext(Dispatchers.IO) { db.tracks().byIds(ids) }.associateBy { it.id }
                    val resolvedTracks = ids.mapNotNull { entities[it]?.let { e -> TrackWithFav(e, false).toTrack() } }
                    if (resolvedTracks.isNotEmpty()) player.restore(ids, index, pos, resolvedTracks)
                }
            }.onFailure { t ->
                runCatching {
                    com.pulse.player.data.errorlog.ErrorLogStore.recordThrowable(
                        category = com.pulse.player.data.ErrorCategory.STORAGE,
                        title = "Queue Restore Failed",
                        message = t.message ?: "Unable to restore saved playback queue",
                        throwable = t
                    )
                }
            }
        }
    }
}
