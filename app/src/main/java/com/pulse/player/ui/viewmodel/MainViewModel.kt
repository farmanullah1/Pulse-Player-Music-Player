package com.pulse.player.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pulse.player.app
import com.pulse.player.data.AppError
import com.pulse.player.data.CrashLogStore
import com.pulse.player.data.CrashRecord
import com.pulse.player.data.ErrorDispatcher
import com.pulse.player.data.errorlog.ErrorLogEntry
import com.pulse.player.data.errorlog.ErrorSeverity
import com.pulse.player.data.errorlog.ErrorStatus
import com.pulse.player.data.errorlog.ExportFormat
import com.pulse.player.data.errorlog.LikelyCause
import com.pulse.player.data.backup.BackupCategory
import com.pulse.player.data.backup.BackupOperationState
import com.pulse.player.data.backup.CompatRestorePreview
import com.pulse.player.data.backup.CompatRestoreReport
import com.pulse.player.data.backup.ExportCats
import com.pulse.player.data.backup.LastBackupRecord
import com.pulse.player.data.backup.RestoreConflictMode
import com.pulse.player.data.backup.RestorePreview
import com.pulse.player.data.backup.RestoreReport
import com.pulse.player.data.backup.StagedBackup
import com.pulse.player.data.backup.classic.FavoritesRepository
import com.pulse.player.data.db.BookmarkEntity
import com.pulse.player.data.db.GenreStat
import com.pulse.player.data.db.LyricsEntity
import com.pulse.player.data.db.PlaylistEntity
import com.pulse.player.data.db.SavedQueueEntity
import com.pulse.player.data.db.SmartPlaylistEntity
import com.pulse.player.data.db.TrackAudioProfileEntity
import com.pulse.player.data.db.TrackEntity
import com.pulse.player.data.db.TrackSummaryWithFav
import com.pulse.player.data.db.TrackWithFav
import com.pulse.player.data.favorites.FavItem
import com.pulse.player.data.lyrics.LrcLine
import com.pulse.player.data.scan.ScanState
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
import com.pulse.player.data.settings.DeviceDspRule
import com.pulse.player.data.settings.IconStylePreset
import com.pulse.player.data.settings.LetterSpacingPreset
import com.pulse.player.data.settings.PlaylistsLayoutStyle
import com.pulse.player.data.settings.ScreenLayoutConfig
import com.pulse.player.data.settings.SpacingScalePreset
import com.pulse.player.data.settings.ThemeScheduleConfig
import com.pulse.player.data.settings.TopBarStyle
import com.pulse.player.data.settings.TypographyComfortConfig
import com.pulse.player.data.settings.GlassBorderStyle
import com.pulse.player.data.settings.HapticStrength
import com.pulse.player.data.settings.ListeningMode
import com.pulse.player.data.settings.ListeningModeController
import com.pulse.player.data.settings.ListeningModeSnapshot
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
import com.pulse.player.data.settings.SavedStudioPreset
import com.pulse.player.data.settings.FontStylePreset
import com.pulse.player.data.settings.ReplayGainMode
import com.pulse.player.data.settings.SeekStylePreset
import com.pulse.player.data.settings.ShakeSensitivity
import com.pulse.player.data.settings.ShareCardTheme
import com.pulse.player.data.settings.SoundProfile
import com.pulse.player.data.settings.ThemeMode
import com.pulse.player.data.settings.TrackRowDensity
import com.pulse.player.data.settings.TrackSwipeAction
import com.pulse.player.data.settings.VisualizerStyle
import com.pulse.player.data.settings.WidgetLayoutStyle
import com.pulse.player.data.settings.WidgetOpacityPreset
import com.pulse.player.library.DiscoveryBundle
import com.pulse.player.library.FolderTreeState
import com.pulse.player.library.RecommendedTrack
import com.pulse.player.library.SmartFlowPlanner
import com.pulse.player.library.SmartPlaylistEngine
import com.pulse.player.playback.AmbientSoundEngine
import com.pulse.player.playback.AudioFx
import com.pulse.player.playback.AudioFxStatus
import com.pulse.player.playback.AudioOutputDevice
import com.pulse.player.playback.ExternalHistoryFormat
import com.pulse.player.playback.FocusTimerEngine
import com.pulse.player.playback.HistoryImportPreview
import com.pulse.player.playback.LoudnessScanState
import com.pulse.player.playback.Track
import com.pulse.player.system.LauncherShortcutAction
import com.pulse.player.ui.screens.AlbumItem
import com.pulse.player.ui.screens.ArtistItem
import com.pulse.player.ui.screens.FolderItem
import com.pulse.player.ui.screens.MixShareCardPayload
import com.pulse.player.ui.screens.PlayerLayoutMode
import com.pulse.player.ui.screens.Screen
import com.pulse.player.ui.theme.immersive.QueueItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application.app
    val player = app.player
    val db = app.db
    val settings = app.settings
    val favoritesRepo = app.favoritesRepo

    val snackbarMessage = MutableStateFlow<String?>(null)
    fun clearSnackbarMessage() { snackbarMessage.value = null }
    private val _snackbarActions = MutableSharedFlow<SnackbarActionEvent>(extraBufferCapacity = 4)
    val snackbarActions: SharedFlow<SnackbarActionEvent> = _snackbarActions.asSharedFlow()
    private val c = MainViewModelCoordinators(app, viewModelScope, snackbarMessage, _snackbarActions)

    // Navigation, Overlay Sheets & Selection
    val screen: StateFlow<Screen> = c.nav.screen
    val navForward: StateFlow<Boolean> = c.nav.navForward
    val nowPlayingOpen: StateFlow<Boolean> = c.nav.nowPlayingOpen
    val activeHomeTab = c.nav.activeHomeTab
    val settingsSearchQuery = c.nav.settingsSearchQuery
    val settingsCategoryName = c.nav.settingsCategoryName
    val customizeSelectedTab = c.nav.customizeSelectedTab
    val customizationHubTab = c.nav.customizationHubTab
    fun openCustomizationTab(tabIndex: Int) {
        c.nav.customizationHubTab.value = tabIndex.coerceIn(0, 7)
        c.nav.go(Screen.PersonalizationHub)
    }
    val backupSelectedTab = c.nav.backupSelectedTab
    fun lazyListStateFor(key: String): LazyListState = c.nav.lazyListStateFor(key)
    fun lazyGridStateFor(key: String): LazyGridState = c.nav.lazyGridStateFor(key)
    fun selectHomeTab(name: String) = c.nav.selectHomeTab(name)
    fun syncActiveHomeTabFromPager(name: String) = c.nav.syncActiveHomeTabFromPager(name)
    fun go(s: Screen) = c.nav.go(s)
    fun back(): Boolean = c.nav.back()
    fun openNowPlaying() = c.nav.openNowPlaying()
    fun closeNowPlaying() = c.nav.closeNowPlaying()
    val drivingModeOpen = c.nav.drivingModeOpen
    fun openDrivingMode() = c.nav.openDrivingMode()
    fun closeDrivingMode() = c.nav.closeDrivingMode()
    val smartPlaylistBuilderTarget = c.nav.smartPlaylistBuilderTarget
    fun openSmartPlaylistBuilder(existing: SmartPlaylistEntity? = null) = c.nav.openSmartPlaylistBuilder(existing)
    fun closeSmartPlaylistBuilder() = c.nav.closeSmartPlaylistBuilder()
    val playerLayoutPickerOpen = c.nav.playerLayoutPickerOpen
    fun openPlayerLayoutPicker() = c.nav.openPlayerLayoutPicker()
    fun closePlayerLayoutPicker() = c.nav.closePlayerLayoutPicker()
    val ambientMixerOpen: StateFlow<Boolean> = c.nav.ambientMixerOpen
    fun openAmbientMixer() = c.nav.openAmbientMixer()
    fun closeAmbientMixer() = c.nav.closeAmbientMixer()
    val bedsideVisualizerOpen: StateFlow<Boolean> = c.nav.bedsideVisualizerOpen
    fun openBedsideVisualizer() = c.nav.openBedsideVisualizer()
    fun closeBedsideVisualizer() = c.nav.closeBedsideVisualizer()
    val quickThemeSheetOpen: StateFlow<Boolean> = c.nav.quickThemeSheetOpen
    fun openQuickThemeSheet() = c.nav.openQuickThemeSheet()
    fun closeQuickThemeSheet() = c.nav.closeQuickThemeSheet()
    val mixSharePayload: StateFlow<MixShareCardPayload?> = c.nav.mixSharePayload
    fun openMixShareCard(payload: MixShareCardPayload) = c.nav.openMixShareCard(payload)
    fun closeMixShareCard() = c.nav.closeMixShareCard()
    val focusTimerOpen: StateFlow<Boolean> = c.nav.focusTimerOpen
    fun openFocusTimer() = c.nav.openFocusTimer()
    fun closeFocusTimer() = c.nav.closeFocusTimer()
    val guessSongOpen: StateFlow<Boolean> = c.nav.guessSongOpen
    fun openGuessSong() = c.nav.openGuessSong()
    fun closeGuessSong() = c.nav.closeGuessSong()
    val commandPaletteOpen: StateFlow<Boolean> = c.nav.commandPaletteOpen
    fun openCommandPalette() = c.nav.openCommandPalette()
    fun closeCommandPalette() = c.nav.closeCommandPalette()
    val clipMakerTrack: StateFlow<Track?> = c.nav.clipMakerTrack
    fun openClipMaker(track: Track) = c.nav.openClipMaker(track)
    fun closeClipMaker() = c.nav.closeClipMaker()
    val journalOpen: StateFlow<Boolean> = c.nav.journalOpen
    fun openJournal() = c.nav.openJournal()
    fun closeJournal() = c.nav.closeJournal()
    val commuteMixOpen: StateFlow<Boolean> = c.nav.commuteMixOpen
    fun openCommuteMix() = c.nav.openCommuteMix()
    fun closeCommuteMix() = c.nav.closeCommuteMix()
    val routinesOpen: StateFlow<Boolean> = c.nav.routinesOpen
    fun openRoutines() = c.nav.openRoutines()
    fun closeRoutines() = c.nav.closeRoutines()

    fun applySmartFlowQueue() {
        val current = player.queue.value
        val curIdx = player.state.value.index
        if (curIdx !in current.indices || current.size - curIdx <= 2) {
            snackbarMessage.value = "Need at least 2 upcoming songs for Smart Flow"
            return
        }
        val anchor = current[curIdx]
        val oldUpcoming = current.subList(curIdx + 1, current.size).toList()
        val result = SmartFlowPlanner.reorderUpcoming(anchor, oldUpcoming)
        if (!result.changed) {
            snackbarMessage.value = "Upcoming queue is already smoothly ordered"
            return
        }
        player.replaceUpcoming(result.reorderedUpcoming)
        val detail = if (result.artistRepeatsAvoided > 0) {
            "Smart Flow smoothed ${result.reorderedUpcoming.size} tracks (${result.artistRepeatsAvoided} artist repeat(s) spaced)"
        } else {
            "Smart Flow smoothed ${result.reorderedUpcoming.size} upcoming tracks"
        }
        _snackbarActions.tryEmit(
            SnackbarActionEvent(
                message = detail,
                actionLabel = "Undo",
                onAction = {
                    player.replaceUpcoming(oldUpcoming)
                    snackbarMessage.value = "Restored previous queue order"
                }
            )
        )
    }

    fun toggleListeningMode(mode: ListeningMode) {
        val currentAmbient = AmbientSoundEngine.state.value
        val snapshot = ListeningModeSnapshot(
            ambientMaster = currentAmbient.masterEnabled,
            ambientRain = currentAmbient.rain,
            ambientVinyl = currentAmbient.vinyl,
            ambientBrown = currentAmbient.brownNoise,
            ambientOcean = currentAmbient.ocean,
            crossfadeSeconds = crossfadeSeconds.value,
            skinId = skinId.value
        )
        val (nextState, restoreSnapshot) = ListeningModeController.toggle(mode, snapshot)
        if (restoreSnapshot != null) {
            restoreListeningSnapshot(restoreSnapshot)
            snackbarMessage.value = "${mode.label} mode off"
        } else {
            val activeMode = nextState.activeMode ?: return
            val hasAmbient = activeMode.ambientRain > 0f ||
                activeMode.ambientVinyl > 0f ||
                activeMode.ambientBrown > 0f ||
                activeMode.ambientOcean > 0f
            AmbientSoundEngine.applyMix(
                masterEnabled = hasAmbient,
                rain = activeMode.ambientRain,
                vinyl = activeMode.ambientVinyl,
                brownNoise = activeMode.ambientBrown,
                ocean = activeMode.ambientOcean
            )
            setCrossfadeSeconds(activeMode.recommendedCrossfadeSec)
            activeMode.recommendedSleepMin?.let { player.startSleep(it) }
            _snackbarActions.tryEmit(
                SnackbarActionEvent(
                    message = "${activeMode.label} mode on",
                    actionLabel = "Revert",
                    onAction = { revertListeningMode() }
                )
            )
        }
    }

    fun revertListeningMode() {
        val restore = ListeningModeController.revert() ?: return
        restoreListeningSnapshot(restore)
        snackbarMessage.value = "Restored previous listening setup"
    }

    private fun restoreListeningSnapshot(snapshot: ListeningModeSnapshot) {
        AmbientSoundEngine.applyMix(
            masterEnabled = snapshot.ambientMaster,
            rain = snapshot.ambientRain,
            vinyl = snapshot.ambientVinyl,
            brownNoise = snapshot.ambientBrown,
            ocean = snapshot.ambientOcean
        )
        setCrossfadeSeconds(snapshot.crossfadeSeconds)
        if (snapshot.skinId.isNotBlank() && snapshot.skinId != skinId.value) {
            setSkin(snapshot.skinId)
        }
    }
    val selected = c.nav.selected
    val selectMode = c.nav.selectMode
    fun toggleSelectMode() = c.nav.toggleSelectMode()
    fun toggleSelect(id: String) = c.nav.toggleSelect(id)
    fun selectAll(ids: Collection<String> = tracks.value.map { it.id }) = c.nav.selectAll(ids)
    fun clearSelect() = c.nav.clearSelect()

    // Library & Scan
    val scanning: StateFlow<Boolean> = c.playlist.scanning
    val scanProgress: StateFlow<Int> = c.playlist.scanProgress
    val scanState: StateFlow<ScanState> = c.playlist.scanState
    val audioPermissionDenied = c.playlist.audioPermissionDenied
    val scanWarningDismissed = c.playlist.scanWarningDismissed
    fun setAudioPermissionDenied(denied: Boolean) = c.playlist.setAudioPermissionDenied(denied)
    fun dismissScanWarning() = c.playlist.dismissScanWarning()
    val tracks: StateFlow<List<Track>> = c.playlist.tracks
    val totalLibraryMs: StateFlow<Long> = c.playlist.totalLibraryMs
    val missingTracks: StateFlow<List<Track>> = c.playlist.missingTracks
    val missingCount: StateFlow<Int> = c.playlist.missingCount
    val showMissing = c.playlist.showMissing
    fun toggleShowMissing() = c.playlist.toggleShowMissing()
    val neverPlayed: StateFlow<List<Track>> = c.playlist.neverPlayed
    val forgottenFavorites: StateFlow<List<Track>> = c.playlist.forgottenFavorites
    val longTracks: StateFlow<List<Track>> = c.playlist.longTracks
    val excludedFolders: StateFlow<Set<String>> = c.playlist.excludedFolders
    val pinnedFolders: StateFlow<Set<String>> = c.playlist.pinnedFolders
    val pinnedAlbums: StateFlow<Set<String>> = c.playlist.pinnedAlbums
    val pinnedArtists: StateFlow<Set<String>> = c.playlist.pinnedArtists
    val pinnedPlaylists: StateFlow<Set<String>> = c.playlist.pinnedPlaylists

    // Settings
    val themeMode: StateFlow<ThemeMode> = c.settingsState.themeMode
    val skinId: StateFlow<String> = c.settingsState.skinId
    val playerThemeId: StateFlow<String> = c.settingsState.playerThemeId
    val activePlayerLayout: StateFlow<PlayerLayoutMode> = c.settingsState.activePlayerLayout
    val wallpaperPath: StateFlow<String?> = c.settingsState.wallpaperPath
    val reducedMotion: StateFlow<Boolean> = c.settingsState.reducedMotion
    val fadeEnabled: StateFlow<Boolean> = c.settingsState.fadeEnabled
    val colorSource: StateFlow<ColorSource> = c.settingsState.colorSource
    val seedColor: StateFlow<Int> = c.settingsState.seedColor
    val cornerRadiusDp: StateFlow<Int> = c.settingsState.cornerRadiusDp
    val buttonPresetId: StateFlow<String> = c.settingsState.buttonPresetId
    val onlineFeaturesEnabled: StateFlow<Boolean> = c.settingsState.onlineFeaturesEnabled
    val offlineOnlyMode: StateFlow<Boolean> = c.settingsState.offlineOnlyMode
    val animationIntensity: StateFlow<Int> = c.settingsState.animationIntensity
    val listDensity: StateFlow<Int> = c.settingsState.listDensity
    val albumGridColumns: StateFlow<Int> = c.settingsState.albumGridColumns
    val minDurationSec: StateFlow<Int> = c.settingsState.minDurationSec
    val minFileSizeKb: StateFlow<Int> = c.settingsState.minFileSizeKb
    val crossfadeSeconds: StateFlow<Int> = c.settingsState.crossfadeSeconds
    val homeTabsList: StateFlow<List<String>> = c.settingsState.homeTabsList
    val fontStyle: StateFlow<FontStylePreset> = c.settingsState.fontStyle
    val seekStyle: StateFlow<SeekStylePreset> = c.settingsState.seekStyle
    val hiddenPlayerElements: StateFlow<Set<String>> = c.settingsState.hiddenPlayerElements
    val customButtonOrder: StateFlow<List<String>> = c.settingsState.customButtonOrder
    val forYouSectionOrder: StateFlow<List<String>> = c.settingsState.forYouSectionOrder
    val hiddenForYouSections: StateFlow<Set<String>> = c.settingsState.hiddenForYouSections
    val sleepFadeSec: StateFlow<Int> = c.settingsState.sleepFadeSec
    val splitPlayerUpperRatio: StateFlow<Float> = c.settingsState.splitPlayerUpperRatio
    val playerCoverShape: StateFlow<String> = c.settingsState.playerCoverShape
    val playerBackdropBlur: StateFlow<Float> = c.settingsState.playerBackdropBlur
    val playerBackdropDim: StateFlow<Float> = c.settingsState.playerBackdropDim
    val playerArtworkGlow: StateFlow<Boolean> = c.settingsState.playerArtworkGlow
    val playerSwipeSkip: StateFlow<Boolean> = c.settingsState.playerSwipeSkip
    val playerSeekbarHeight: StateFlow<String> = c.settingsState.playerSeekbarHeight
    val onboardingCompleted: StateFlow<Boolean?> = c.settingsState.onboardingCompleted
    val nowPlayingSpectrumEnabled: StateFlow<Boolean> = c.settingsState.nowPlayingSpectrumEnabled
    val visualizerStyle: StateFlow<VisualizerStyle> = c.settingsState.visualizerStyle
    val miniPlayerPartyMode: StateFlow<Boolean> = c.settingsState.miniPlayerPartyMode
    val trackSwipeRightAction: StateFlow<TrackSwipeAction> = c.settingsState.trackSwipeRightAction
    val trackSwipeLeftAction: StateFlow<TrackSwipeAction> = c.settingsState.trackSwipeLeftAction
    val artworkTapAction: StateFlow<ArtworkGestureAction> = c.settingsState.artworkTapAction
    val artworkLongPressAction: StateFlow<ArtworkGestureAction> = c.settingsState.artworkLongPressAction
    val savedStudioPresets: StateFlow<List<SavedStudioPreset>> = c.settingsState.savedStudioPresets
    val lyricsTextSize: StateFlow<LyricsTextSize> = c.settingsState.lyricsTextSize
    val lyricsAlignment: StateFlow<LyricsAlignment> = c.settingsState.lyricsAlignment
    val lyricsLineSpacing: StateFlow<LyricsLineSpacing> = c.settingsState.lyricsLineSpacing
    val lyricsDimLevel: StateFlow<LyricsDimLevel> = c.settingsState.lyricsDimLevel
    val lyricsSoftBlur: StateFlow<Boolean> = c.settingsState.lyricsSoftBlur
    val miniPlayerStyle: StateFlow<MiniPlayerStyle> = c.settingsState.miniPlayerStyle
    val miniPlayerProgressPos: StateFlow<MiniPlayerProgressPos> = c.settingsState.miniPlayerProgressPos
    val miniPlayerExtraAction: StateFlow<MiniPlayerExtraAction> = c.settingsState.miniPlayerExtraAction
    val miniPlayerArtworkSpin: StateFlow<Boolean> = c.settingsState.miniPlayerArtworkSpin
    val bottomNavLabelMode: StateFlow<BottomNavLabelMode> = c.settingsState.bottomNavLabelMode
    val glassBorderStyle: StateFlow<GlassBorderStyle> = c.settingsState.glassBorderStyle
    val filmGrainEnabled: StateFlow<Boolean> = c.settingsState.filmGrainEnabled
    val widgetOpacityPreset: StateFlow<WidgetOpacityPreset> = c.settingsState.widgetOpacityPreset
    val widgetLayoutStyle: StateFlow<WidgetLayoutStyle> = c.settingsState.widgetLayoutStyle
    val widgetShowProgress: StateFlow<Boolean> = c.settingsState.widgetShowProgress
    val widgetShowFavorite: StateFlow<Boolean> = c.settingsState.widgetShowFavorite
    val hapticStrength: StateFlow<HapticStrength> = c.settingsState.hapticStrength
    val seekStepSeconds: StateFlow<Int> = c.settingsState.seekStepSeconds
    val doubleTapSeekEnabled: StateFlow<Boolean> = c.settingsState.doubleTapSeekEnabled
    val shareCardTheme: StateFlow<ShareCardTheme> = c.settingsState.shareCardTheme
    val smartShuffleEnabled: StateFlow<Boolean> = c.settingsState.smartShuffleEnabled
    val lastTempoPresetId: StateFlow<String> = c.settingsState.lastTempoPresetId
    val frostedBlurIntensity: StateFlow<Float> = c.settingsState.frostedBlurIntensity
    val frostedTintAlpha: StateFlow<Float> = c.settingsState.frostedTintAlpha
    val frostedGlobalChrome: StateFlow<Boolean> = c.settingsState.frostedGlobalChrome
    val defaultStartTab: StateFlow<String> = c.settingsState.defaultStartTab
    val heroGreetingName: StateFlow<String> = c.settingsState.heroGreetingName
    val cardSurfaceStyle: StateFlow<CardSurfaceStyle> = c.settingsState.cardSurfaceStyle
    val trackRowDensity: StateFlow<TrackRowDensity> = c.settingsState.trackRowDensity
    val showRowAlbum: StateFlow<Boolean> = c.settingsState.showRowAlbum
    val showRowDuration: StateFlow<Boolean> = c.settingsState.showRowDuration
    val showRowCodecBadge: StateFlow<Boolean> = c.settingsState.showRowCodecBadge
    val showRowArtwork: StateFlow<Boolean> = c.settingsState.showRowArtwork
    val showRowFavorite: StateFlow<Boolean> = c.settingsState.showRowFavorite
    val npArtworkShape: StateFlow<NpArtworkShape> = c.settingsState.npArtworkShape
    val npPlayButtonShape: StateFlow<NpPlayButtonShape> = c.settingsState.npPlayButtonShape
    val npBackgroundStyle: StateFlow<NpBackgroundStyle> = c.settingsState.npBackgroundStyle
    val animationSpeedPreset: StateFlow<AnimationSpeedPreset> = c.settingsState.animationSpeedPreset
    val navTransitionStyle: StateFlow<NavTransitionStyle> = c.settingsState.navTransitionStyle
    val shakeToShuffleSensitivity: StateFlow<ShakeSensitivity> = c.settingsState.shakeToShuffleSensitivity
    val colorEngineConfig: StateFlow<ColorEngineConfig> = c.settingsState.colorEngineConfig
    val themeScheduleConfig: StateFlow<ThemeScheduleConfig> = c.settingsState.themeScheduleConfig
    val chromeConfig: StateFlow<ChromeConfig> = c.settingsState.chromeConfig
    val screenLayoutConfig: StateFlow<ScreenLayoutConfig> = c.settingsState.screenLayoutConfig
    val typographyComfortConfig: StateFlow<TypographyComfortConfig> = c.settingsState.typographyComfortConfig
    val savedCustomizationProfiles: StateFlow<List<CustomizationProfile>> = c.settingsState.savedCustomizationProfiles
    val artworkAccent: MutableStateFlow<Color> = c.settingsState.artworkAccent
    val artworkPalette: StateFlow<com.pulse.player.ui.theme.ArtworkPalette> = c.settingsState.artworkPalette
    fun setFrostedBlurIntensity(value: Float) = c.settingsState.setFrostedBlurIntensity(value)
    fun setFrostedTintAlpha(value: Float) = c.settingsState.setFrostedTintAlpha(value)
    fun setFrostedGlobalChrome(enabled: Boolean) = c.settingsState.setFrostedGlobalChrome(enabled)
    fun setDefaultStartTab(tab: String) = c.settingsState.setDefaultStartTab(tab)
    fun setHomeTabsSafe(tabs: List<String>) = c.settingsState.setHomeTabsSafe(tabs)
    fun setHeroGreetingName(name: String) = c.settingsState.setHeroGreetingName(name)
    fun setCardSurfaceStyle(style: CardSurfaceStyle) = c.settingsState.setCardSurfaceStyle(style)
    fun setTrackRowDensity(density: TrackRowDensity) = c.settingsState.setTrackRowDensity(density)
    fun setShowRowAlbum(show: Boolean) = c.settingsState.setShowRowAlbum(show)
    fun setShowRowDuration(show: Boolean) = c.settingsState.setShowRowDuration(show)
    fun setShowRowCodecBadge(show: Boolean) = c.settingsState.setShowRowCodecBadge(show)
    fun setShowRowArtwork(show: Boolean) = c.settingsState.setShowRowArtwork(show)
    fun setShowRowFavorite(show: Boolean) = c.settingsState.setShowRowFavorite(show)
    fun setNpArtworkShape(shape: NpArtworkShape) = c.settingsState.setNpArtworkShape(shape)
    fun setNpPlayButtonShape(shape: NpPlayButtonShape) = c.settingsState.setNpPlayButtonShape(shape)
    fun setNpBackgroundStyle(style: NpBackgroundStyle) = c.settingsState.setNpBackgroundStyle(style)
    fun setAnimationSpeedPreset(preset: AnimationSpeedPreset) = c.settingsState.setAnimationSpeedPreset(preset)
    fun setNavTransitionStyle(style: NavTransitionStyle) = c.settingsState.setNavTransitionStyle(style)
    fun setShakeToShuffleSensitivity(sensitivity: ShakeSensitivity) = c.settingsState.setShakeToShuffleSensitivity(sensitivity)
    fun setSecondarySeedColor(argb: Int) = c.settingsState.setSecondarySeedColor(argb)
    fun setColorVibrancy(v: Float) = c.settingsState.setColorVibrancy(v)
    fun setSurfaceTintStrength(v: Float) = c.settingsState.setSurfaceTintStrength(v)
    fun setHighContrastText(enabled: Boolean) = c.settingsState.setHighContrastText(enabled)
    fun setScreenAccentOverride(screenKey: String, argb: Int?) = c.settingsState.setScreenAccentOverride(screenKey, argb)
    fun setWallpaperBlur(v: Float) = c.settingsState.setWallpaperBlur(v)
    fun setWallpaperDim(v: Float) = c.settingsState.setWallpaperDim(v)
    fun setThemeScheduleEnabled(enabled: Boolean) = c.settingsState.setThemeScheduleEnabled(enabled)
    fun setThemeDayStartHour(hour: Int) = c.settingsState.setThemeDayStartHour(hour)
    fun setThemeNightStartHour(hour: Int) = c.settingsState.setThemeNightStartHour(hour)
    fun setThemeDayMode(mode: ThemeMode) = c.settingsState.setThemeDayMode(mode)
    fun setThemeNightMode(mode: ThemeMode) = c.settingsState.setThemeNightMode(mode)
    fun setBottomBarStyle(style: BottomBarStyle) = c.settingsState.setBottomBarStyle(style)
    fun setSwipeTabsEnabled(enabled: Boolean) = c.settingsState.setSwipeTabsEnabled(enabled)
    fun setTopBarStyle(style: TopBarStyle) = c.settingsState.setTopBarStyle(style)
    fun setHeaderShortcutOrder(order: List<String>) = c.settingsState.setHeaderShortcutOrder(order)
    fun setHeaderShortcutVisible(id: String, visible: Boolean) = c.settingsState.setHeaderShortcutVisible(id, visible)
    fun setSongsShowAlphaScroller(show: Boolean) = c.settingsState.setSongsShowAlphaScroller(show)
    fun setAlbumsLayoutStyle(style: AlbumsLayoutStyle) = c.settingsState.setAlbumsLayoutStyle(style)
    fun setAlbumsShowMetadata(show: Boolean) = c.settingsState.setAlbumsShowMetadata(show)
    fun setArtistsLayoutStyle(style: ArtistsLayoutStyle) = c.settingsState.setArtistsLayoutStyle(style)
    fun setArtistsGridColumns(cols: Int) = c.settingsState.setArtistsGridColumns(cols)
    fun setPlaylistsLayoutStyle(style: PlaylistsLayoutStyle) = c.settingsState.setPlaylistsLayoutStyle(style)
    fun setPlaylistsShowMeta(show: Boolean) = c.settingsState.setPlaylistsShowMeta(show)
    fun setFoldersShowTrackCount(show: Boolean) = c.settingsState.setFoldersShowTrackCount(show)
    fun setArtworkRadiusMode(mode: ArtworkRadiusMode) = c.settingsState.setArtworkRadiusMode(mode)
    fun setFontScale(scale: Float) = c.settingsState.setFontScale(scale)
    fun setLetterSpacingPreset(preset: LetterSpacingPreset) = c.settingsState.setLetterSpacingPreset(preset)
    fun setUppercaseSectionLabels(enabled: Boolean) = c.settingsState.setUppercaseSectionLabels(enabled)
    fun setIconStylePreset(preset: IconStylePreset) = c.settingsState.setIconStylePreset(preset)
    fun setSpacingScalePreset(preset: SpacingScalePreset) = c.settingsState.setSpacingScalePreset(preset)
    fun setKeepScreenOnNowPlaying(enabled: Boolean) = c.settingsState.setKeepScreenOnNowPlaying(enabled)
    fun setLyricsBeatGlow(enabled: Boolean) = c.settingsState.setLyricsBeatGlow(enabled)
    fun resetLayoutDefaults() {
        c.settingsState.resetLayoutDefaults()
        snackbarMessage.value = "Layout & navigation reset to defaults"
    }
    fun resetCardStyleDefaults() {
        c.settingsState.resetCardStyleDefaults()
        snackbarMessage.value = "Card & row styles reset to defaults"
    }
    fun resetNowPlayingStyleDefaults() {
        c.settingsState.resetNowPlayingStyleDefaults()
        snackbarMessage.value = "Now Playing style reset to defaults"
    }
    fun resetMotionDefaults() {
        c.settingsState.resetMotionDefaults()
        snackbarMessage.value = "Motion & shake settings reset to defaults"
    }
    fun resetColorEngineDefaults() {
        c.settingsState.resetColorEngineDefaults()
        snackbarMessage.value = "Colors, schedule & wallpaper tuning reset"
    }
    fun resetChromeDefaults() {
        c.settingsState.resetChromeDefaults()
        snackbarMessage.value = "Tabs, top bar & header shortcuts reset"
    }
    fun resetScreenLayoutsDefaults() {
        c.settingsState.resetScreenLayoutsDefaults()
        snackbarMessage.value = "Screen layouts reset to defaults"
    }
    fun resetTypographyDefaults() {
        c.settingsState.resetTypographyDefaults()
        snackbarMessage.value = "Typography & comfort reset to defaults"
    }
    fun resetAllVisualDefaults() {
        c.settingsState.resetAllVisualDefaults()
        snackbarMessage.value = "All visual customizations reset to defaults"
    }
    fun saveNewCustomizationProfile(name: String) {
        if (savedCustomizationProfiles.value.size >= CustomizationProfile.MAX_PROFILES) {
            snackbarMessage.value = "Profile limit reached (${CustomizationProfile.MAX_PROFILES})"
            return
        }
        val profile = c.settingsState.captureCustomizationProfile(name = name)
        c.settingsState.upsertCustomizationProfile(profile)
        snackbarMessage.value = "Saved profile '${profile.name}'"
    }
    fun updateCustomizationProfile(existing: CustomizationProfile) {
        val updated = c.settingsState.captureCustomizationProfile(id = existing.id, name = existing.name)
        c.settingsState.upsertCustomizationProfile(updated)
        snackbarMessage.value = "Updated '${existing.name}'"
    }
    fun applyCustomizationProfile(profile: CustomizationProfile) {
        val decoded = LookPresetCodec.decode(profile.lookCode).getOrNull()
        if (decoded != null) {
            c.settingsState.applyLookPreset(decoded)
        } else {
            c.settingsState.setThemeMode(profile.themeMode)
            c.settingsState.setSkin(profile.skinId)
            c.settingsState.setColorSource(profile.colorSource)
            if (profile.seedColor != 0) c.settingsState.setSeedColor(profile.seedColor)
        }
        snackbarMessage.value = "Applied '${profile.name}'"
    }
    fun renameCustomizationProfile(id: String, newName: String) {
        c.settingsState.renameCustomizationProfile(id, newName)
        snackbarMessage.value = "Profile renamed"
    }
    fun duplicateCustomizationProfile(id: String) {
        c.settingsState.duplicateCustomizationProfile(id)
        snackbarMessage.value = "Profile duplicated"
    }
    fun deleteCustomizationProfile(id: String) {
        c.settingsState.deleteCustomizationProfile(id)
        snackbarMessage.value = "Profile deleted"
    }
    fun captureLookPreset(): LookPresetSnapshot = c.settingsState.captureLookPreset()
    fun exportLookCode(): String = LookPresetCodec.encode(captureLookPreset())
    fun applyLookPreset(snapshot: LookPresetSnapshot) {
        c.settingsState.applyLookPreset(snapshot)
        snackbarMessage.value = "Applied look preset"
    }
    fun setSmartShuffleEnabled(enabled: Boolean) = c.settingsState.setSmartShuffleEnabled(enabled)
    fun applyAndSaveTempoPreset(preset: com.pulse.player.ui.util.TempoPitchPreset) = c.settingsState.applyAndSaveTempoPreset(preset)
    fun setThemeMode(m: ThemeMode) = c.settingsState.setThemeMode(m)
    fun setSkin(id: String) = c.settingsState.setSkin(id)
    fun applyPlayerTheme(id: String) = c.settingsState.applyPlayerTheme(id)
    fun setPlayerLayout(mode: PlayerLayoutMode) = c.settingsState.setPlayerLayout(mode)
    fun nextPlayerLayout() = c.settingsState.nextPlayerLayout()
    fun previousPlayerLayout() = c.settingsState.previousPlayerLayout()
    fun setWallpaper(path: String?) = c.settingsState.setWallpaper(path)
    fun setReducedMotion(v: Boolean) = c.settingsState.setReducedMotion(v)
    fun setFadeEnabled(v: Boolean) = c.settingsState.setFadeEnabled(v)
    fun setSleepFadeSec(sec: Int) = c.settingsState.setSleepFadeSec(sec)
    fun setSplitPlayerUpperRatio(ratio: Float) = c.settingsState.setSplitPlayerUpperRatio(ratio)
    fun setPlayerCoverShape(shape: String) = c.settingsState.setPlayerCoverShape(shape)
    fun setPlayerBackdropBlur(blur: Float) = c.settingsState.setPlayerBackdropBlur(blur)
    fun setPlayerBackdropDim(dim: Float) = c.settingsState.setPlayerBackdropDim(dim)
    fun setPlayerArtworkGlow(enabled: Boolean) = c.settingsState.setPlayerArtworkGlow(enabled)
    fun setPlayerSwipeSkip(enabled: Boolean) = c.settingsState.setPlayerSwipeSkip(enabled)
    fun setPlayerSeekbarHeight(height: String) = c.settingsState.setPlayerSeekbarHeight(height)
    fun setColorSource(s: ColorSource) = c.settingsState.setColorSource(s)
    fun setSeedColor(argb: Int) = c.settingsState.setSeedColor(argb)
    fun setCornerRadius(dp: Int) = c.settingsState.setCornerRadius(dp)
    fun setButtonPreset(id: String) = c.settingsState.setButtonPreset(id)
    fun setOnlineFeaturesEnabled(v: Boolean) = c.settingsState.setOnlineFeaturesEnabled(v)
    fun setOfflineOnlyMode(v: Boolean) = c.settingsState.setOfflineOnlyMode(v)
    fun setAnimationIntensity(v: Int) = c.settingsState.setAnimationIntensity(v)
    fun setListDensity(v: Int) = c.settingsState.setListDensity(v)
    fun setAlbumGridColumns(v: Int) = c.settingsState.setAlbumGridColumns(v)
    fun setMinDurationSec(sec: Int) = c.settingsState.setMinDurationSec(sec)
    fun setMinFileSizeKb(v: Int) = c.settingsState.setMinFileSizeKb(v)
    fun setCrossfadeSeconds(sec: Int) = c.settingsState.setCrossfadeSeconds(sec)
    fun setHomeTabs(tabs: List<String>) = c.settingsState.setHomeTabs(tabs)
    fun setFontStyle(preset: FontStylePreset) = c.settingsState.setFontStyle(preset)
    fun setSeekStyle(preset: SeekStylePreset) = c.settingsState.setSeekStyle(preset)
    fun setPlayerElementVisible(key: String, visible: Boolean) = c.settingsState.setPlayerElementVisible(key, visible)
    fun clearHiddenPlayerElements() = c.settingsState.clearHiddenPlayerElements()
    fun setCustomButtonOrder(order: List<String>) = c.settingsState.setCustomButtonOrder(order)
    fun setForYouSectionOrder(order: List<String>) = c.settingsState.setForYouSectionOrder(order)
    fun setForYouSectionVisible(key: String, visible: Boolean) = c.settingsState.setForYouSectionVisible(key, visible)
    fun resetForYouLayout() = c.settingsState.resetForYouLayout()
    fun setOnboardingCompleted(completed: Boolean) = c.settingsState.setOnboardingCompleted(completed)
    fun setNowPlayingSpectrumEnabled(enabled: Boolean) = c.settingsState.setNowPlayingSpectrumEnabled(enabled)
    fun setVisualizerStyle(style: VisualizerStyle) = c.settingsState.setVisualizerStyle(style)
    fun setMiniPlayerPartyMode(enabled: Boolean) = c.settingsState.setMiniPlayerPartyMode(enabled)
    fun setTrackSwipeRightAction(action: TrackSwipeAction) = c.settingsState.setTrackSwipeRightAction(action)
    fun setLyricsTextSize(size: LyricsTextSize) = c.settingsState.setLyricsTextSize(size)
    fun setLyricsAlignment(alignment: LyricsAlignment) = c.settingsState.setLyricsAlignment(alignment)
    fun setLyricsLineSpacing(spacing: LyricsLineSpacing) = c.settingsState.setLyricsLineSpacing(spacing)
    fun setLyricsDimLevel(dim: LyricsDimLevel) = c.settingsState.setLyricsDimLevel(dim)
    fun setLyricsSoftBlur(enabled: Boolean) = c.settingsState.setLyricsSoftBlur(enabled)
    fun setMiniPlayerStyle(style: MiniPlayerStyle) = c.settingsState.setMiniPlayerStyle(style)
    fun setMiniPlayerProgressPos(pos: MiniPlayerProgressPos) = c.settingsState.setMiniPlayerProgressPos(pos)
    fun setMiniPlayerExtraAction(action: MiniPlayerExtraAction) = c.settingsState.setMiniPlayerExtraAction(action)
    fun setMiniPlayerArtworkSpin(enabled: Boolean) = c.settingsState.setMiniPlayerArtworkSpin(enabled)
    fun setBottomNavLabelMode(mode: BottomNavLabelMode) = c.settingsState.setBottomNavLabelMode(mode)
    fun setGlassBorderStyle(style: GlassBorderStyle) = c.settingsState.setGlassBorderStyle(style)
    fun setFilmGrainEnabled(enabled: Boolean) = c.settingsState.setFilmGrainEnabled(enabled)
    fun setWidgetOpacityPreset(preset: WidgetOpacityPreset) = c.settingsState.setWidgetOpacityPreset(preset)
    fun setWidgetLayoutStyle(style: WidgetLayoutStyle) = c.settingsState.setWidgetLayoutStyle(style)
    fun setWidgetShowProgress(show: Boolean) = c.settingsState.setWidgetShowProgress(show)
    fun setWidgetShowFavorite(show: Boolean) = c.settingsState.setWidgetShowFavorite(show)
    fun setHapticStrength(strength: HapticStrength) = c.settingsState.setHapticStrength(strength)
    fun setSeekStepSeconds(seconds: Int) = c.settingsState.setSeekStepSeconds(seconds)
    fun setDoubleTapSeekEnabled(enabled: Boolean) = c.settingsState.setDoubleTapSeekEnabled(enabled)
    fun setShareCardTheme(theme: ShareCardTheme) = c.settingsState.setShareCardTheme(theme)

    fun saveCurrentStudioPreset(name: String) {
        val preset = c.settingsState.captureCurrentPreset(name = name)
        if (preset.name.isBlank()) return
        c.settingsState.saveStudioPreset(preset)
        snackbarMessage.value = "Saved style '${preset.name}'"
    }

    fun updateStudioPresetWithCurrent(preset: SavedStudioPreset) {
        val updated = c.settingsState.captureCurrentPreset(id = preset.id, name = preset.name)
        c.settingsState.saveStudioPreset(updated)
        snackbarMessage.value = "Updated '${preset.name}'"
    }

    fun applyStudioPreset(preset: SavedStudioPreset) {
        c.settingsState.applyStudioPreset(preset)
        snackbarMessage.value = "Applied '${preset.name}'"
    }

    fun renameStudioPreset(id: String, newName: String) {
        c.settingsState.renameStudioPreset(id, newName)
        snackbarMessage.value = "Renamed style"
    }

    fun deleteStudioPresetWithUndo(preset: SavedStudioPreset) {
        c.settingsState.deleteStudioPreset(preset.id)
        _snackbarActions.tryEmit(
            SnackbarActionEvent(
                message = "Deleted '${preset.name}'",
                actionLabel = "Undo",
                onAction = { c.settingsState.saveStudioPreset(preset) }
            )
        )
    }
    fun setTrackSwipeLeftAction(action: TrackSwipeAction) = c.settingsState.setTrackSwipeLeftAction(action)
    fun setArtworkTapAction(action: ArtworkGestureAction) = c.settingsState.setArtworkTapAction(action)
    fun setArtworkLongPressAction(action: ArtworkGestureAction) = c.settingsState.setArtworkLongPressAction(action)

    // Diagnostics & Fx
    val diagnosticsOpen = c.nav.diagnosticsOpen
    val recentErrors: StateFlow<List<AppError>> = ErrorDispatcher.recentErrors
    val crashRecords: StateFlow<List<CrashRecord>> = CrashLogStore.crashes
    val pendingRecoveryCrash: StateFlow<CrashRecord?> = CrashLogStore.pendingRecoveryCrash
    val fxStatus: StateFlow<AudioFxStatus> = AudioFx.status
    val customSoundProfiles: StateFlow<List<SoundProfile>> = c.fx.customSoundProfiles
    val soundProfiles: StateFlow<List<SoundProfile>> = c.fx.soundProfiles
    val activeSoundProfileId: StateFlow<String> = c.fx.activeSoundProfileId
    val currentAudioDevice: StateFlow<AudioOutputDevice> = c.fx.currentAudioDevice
    val availableAudioDevices: StateFlow<List<AudioOutputDevice>> = c.fx.availableAudioDevices
    val deviceProfileMap: StateFlow<Map<String, String>> = c.fx.deviceProfileMap
    val deviceDspRules: StateFlow<Map<String, DeviceDspRule>> = c.fx.deviceDspRules
    val replayGainMode: StateFlow<ReplayGainMode> = c.fx.replayGainMode
    val replayGainPreampDb: StateFlow<Float> = c.fx.replayGainPreampDb
    val crossfadeEqualPower: StateFlow<Boolean> = c.fx.crossfadeEqualPower
    val autoResumeOnDeviceConnect: StateFlow<Boolean> = c.fx.autoResumeOnDeviceConnect
    val smartAlbumGapless: StateFlow<Boolean> = c.fx.smartAlbumGapless
    val eqChannelBalance: StateFlow<Float> = c.fx.eqChannelBalance
    val eqMonoMode: StateFlow<Boolean> = c.fx.eqMonoMode
    val eqLimiterEnabled: StateFlow<Boolean> = c.fx.eqLimiterEnabled
    val drivingKeepScreenOn: StateFlow<Boolean> = c.fx.drivingKeepScreenOn
    fun applySoundProfile(profile: SoundProfile) = c.fx.applySoundProfile(profile)
    fun saveCurrentAsSoundProfile(name: String) = c.fx.saveCurrentAsSoundProfile(name)
    fun deleteSoundProfile(id: String) = c.fx.deleteSoundProfile(id)
    fun assignProfileToCurrentDevice(profileId: String?) = c.fx.assignProfileToCurrentDevice(profileId)
    fun saveDeviceDspRule(rule: DeviceDspRule) = c.fx.saveDeviceDspRule(rule)
    fun setReplayGainMode(mode: ReplayGainMode) = c.fx.setReplayGainMode(mode)
    fun setReplayGainPreampDb(db: Float) = c.fx.setReplayGainPreampDb(db)
    fun setCrossfadeEqualPower(enabled: Boolean) = c.fx.setCrossfadeEqualPower(enabled)
    fun setSmartAlbumGapless(enabled: Boolean) = c.fx.setSmartAlbumGapless(enabled)
    fun setEqChannelBalance(balance: Float) = c.fx.setEqChannelBalance(balance)
    fun setEqMonoMode(enabled: Boolean) = c.fx.setEqMonoMode(enabled)
    fun setEqLimiterEnabled(enabled: Boolean) = c.fx.setEqLimiterEnabled(enabled)
    fun setDrivingKeepScreenOn(enabled: Boolean) = c.fx.setDrivingKeepScreenOn(enabled)
    fun setAutoResumeOnDeviceConnect(enabled: Boolean) = c.fx.setAutoResumeOnDeviceConnect(enabled)
    fun observeTrackAudioProfile(trackId: String?): Flow<TrackAudioProfileEntity?> = c.fx.observeTrackAudioProfile(trackId)
    fun saveTrackAudioProfile(trackId: String, gainDb: Float, includeCurrentEq: Boolean) = c.fx.saveTrackAudioProfile(trackId, gainDb, includeCurrentEq)
    fun clearTrackAudioProfile(trackId: String) = c.fx.clearTrackAudioProfile(trackId)
    val errorLogEntries: StateFlow<List<ErrorLogEntry>> = c.errorLog.entries
    val unresolvedErrorCounts: StateFlow<Pair<Int, Int>> = c.errorLog.unresolvedCounts
    val filteredErrorLogEntries: StateFlow<List<ErrorLogEntry>> = c.errorLog.filteredEntries
    val errorLogSearchQuery: MutableStateFlow<String> = c.errorLog.searchQuery
    val errorLogSeverityFilter: MutableStateFlow<ErrorSeverity?> = c.errorLog.severityFilter
    val errorLogCauseFilter: MutableStateFlow<LikelyCause?> = c.errorLog.causeFilter
    val errorLogStatusFilter: MutableStateFlow<ErrorStatus?> = c.errorLog.statusFilter
    val errorLogHideClosed: MutableStateFlow<Boolean> = c.errorLog.hideClosed
    val selectedErrorLogEntryId: MutableStateFlow<String?> = c.errorLog.selectedEntryId
    fun openDiagnostics() = c.nav.openDiagnostics()
    fun closeDiagnostics() = c.nav.closeDiagnostics()
    fun openErrorLog() {
        CrashLogStore.acknowledgeRecovery()
        c.nav.go(Screen.ErrorLog)
    }
    fun openErrorLogEntry(id: String) {
        CrashLogStore.acknowledgeRecovery()
        c.errorLog.selectedEntryId.value = id
        c.nav.go(Screen.ErrorLog)
    }
    fun clearErrorLog() { c.errorLog.clearAll() }
    fun clearClosedErrorLogs() = c.errorLog.clearClosed()
    fun updateErrorStatus(id: String, status: ErrorStatus) = c.errorLog.updateStatus(id, status)
    fun updateErrorNotes(id: String, notes: String) = c.errorLog.updateUserNotes(id, notes)
    fun deleteErrorEntry(id: String) = c.errorLog.deleteEntry(id)
    fun resetErrorLogFilters() = c.errorLog.resetFilters()
    fun formatErrorLogExport(entries: List<ErrorLogEntry>, format: ExportFormat, strictRedaction: Boolean): String =
        c.errorLog.formatExport(entries, format, strictRedaction)
    fun exportErrorLogToUri(destUri: Uri, entries: List<ErrorLogEntry>, format: ExportFormat, strictRedaction: Boolean) =
        c.errorLog.exportToUri(destUri, entries, format, strictRedaction)
    fun createErrorLogShareIntent(context: android.content.Context, entries: List<ErrorLogEntry>, format: ExportFormat, strictRedaction: Boolean) =
        c.errorLog.createShareIntent(context, entries, format, strictRedaction)
    fun dismissCrashRecovery() = CrashLogStore.acknowledgeRecovery()
    fun openCrashLogs() { CrashLogStore.acknowledgeRecovery(); c.nav.go(Screen.ErrorLog) }
    fun clearCrashLogs() = CrashLogStore.clearCrashes()
    fun formatCrashReport(crash: CrashRecord): String = CrashLogStore.formatCrashReport(crash)
    suspend fun waveformCacheCount(): Int = app.waveforms.cachedFileCount()
    fun clearWaveformCache(onDone: (() -> Unit)? = null) = viewModelScope.launch {
        app.waveforms.clearAllCache()
        snackbarMessage.value = "Waveform cache cleared"
        onDone?.invoke()
    }

    // Dialogs & Tag Editor
    val queueOpen = c.nav.queueOpen
    val sleepOpen = c.nav.sleepOpen
    val audioControlsOpen = c.nav.audioControlsOpen
    val sortFilterSheetOpen = c.nav.sortFilterSheetOpen
    val addToPlaylistOpen = c.nav.addToPlaylistOpen
    val trackMenuTrack = c.nav.trackMenuTrack
    val createPlaylistOpen = c.nav.createPlaylistOpen
    val batchAddToPlaylistOpen = c.nav.batchAddToPlaylistOpen
    val outputRouteSheetOpen = c.nav.outputRouteSheetOpen
    val trackNoteDialogTrack = c.nav.trackNoteDialogTrack
    val songDetailsTrack: MutableStateFlow<Track?> = c.tagEditor.songDetailsTrack
    val tagEditorTrack: MutableStateFlow<Track?> = c.tagEditor.tagEditorTrack
    val batchTagTracksOpen: MutableStateFlow<List<Track>?> = c.tagEditor.batchTagTracksOpen
    val pendingAudioWriteRequest: StateFlow<PendingAudioWriteRequest?> = c.tagEditor.pendingAudioWriteRequest
    fun openQueue() = c.nav.openQueue()
    fun closeQueue() = c.nav.closeQueue()
    fun openSleepSheet() = c.nav.openSleepSheet()
    fun openSleep() = c.nav.openSleepSheet()
    fun closeSleepSheet() = c.nav.closeSleepSheet()
    fun openAudioControls() = c.nav.openAudioControls()
    fun closeAudioControls() = c.nav.closeAudioControls()
    fun openSortFilterSheet() = c.nav.openSortFilterSheet()
    fun closeSortFilterSheet() = c.nav.closeSortFilterSheet()
    fun openAddToPlaylist(t: Track? = null) = c.nav.openAddToPlaylist(t)
    fun closeAddToPlaylist() = c.nav.closeAddToPlaylist()
    fun openBatchAddToPlaylist() = c.nav.openBatchAddToPlaylist()
    fun closeBatchAddToPlaylist() = c.nav.closeBatchAddToPlaylist()
    fun openTrackMenu(t: Track) = c.nav.openTrackMenu(t)
    fun closeTrackMenu() = c.nav.closeTrackMenu()
    fun openTrackOptions() = c.nav.openTrackOptions()
    fun openOutputRouteSheet() = c.nav.openOutputRouteSheet()
    fun closeOutputRouteSheet() = c.nav.closeOutputRouteSheet()
    fun openTagEditor(t: Track? = null) = c.tagEditor.openTagEditor(t ?: currentPlayingTrack())
    fun closeTagEditor() = c.tagEditor.closeTagEditor()
    fun openBatchTagEditor() = c.tagEditor.openBatchTagEditor()
    fun closeBatchTagEditor() = c.tagEditor.closeBatchTagEditor()
    fun clearPendingAudioWriteRequest() = c.tagEditor.clearPendingAudioWriteRequest()
    fun retryPendingAudioWrite(req: PendingAudioWriteRequest) = c.tagEditor.retryPendingAudioWrite(req)
    fun updateTrackTags(id: String, title: String, artist: String, album: String, genre: String, year: Int, trackNumber: Int, writeToFile: Boolean = false, onDone: (() -> Unit)? = null) = c.tagEditor.updateTrackTags(id, title, artist, album, genre, year, trackNumber, writeToFile, onDone)
    fun batchUpdateTags(ids: List<String>, artist: String?, album: String?, genre: String?, year: Int?, onDone: (() -> Unit)? = null) = c.tagEditor.batchUpdateTags(ids, artist, album, genre, year, onDone)
    fun batchUpdateTitles(updates: List<Pair<String, String>>) = c.tagEditor.batchUpdateTitles(updates) { previous ->
        _snackbarActions.tryEmit(
            SnackbarActionEvent(
                message = "Cleaned ${updates.size} title${if (updates.size == 1) "" else "s"}",
                actionLabel = "Undo",
                onAction = {
                    if (previous.isNotEmpty()) {
                        c.tagEditor.batchUpdateTitles(previous) {
                            snackbarMessage.value = "Restored ${previous.size} original title${if (previous.size == 1) "" else "s"}"
                        }
                    }
                }
            )
        )
    }

    // Library Browser
    val sortField: StateFlow<SortField> = c.browser.sortField
    val sortAscending: StateFlow<Boolean> = c.browser.sortAscending
    val entitySortMode: StateFlow<EntitySortMode> = c.browser.entitySortMode
    val filterState: StateFlow<LibraryFilterState> = c.browser.filterState
    val splitMultiArtists: StateFlow<Boolean> = c.browser.splitMultiArtists
    val artistSplitExceptions: StateFlow<Set<String>> = c.browser.artistSplitExceptions
    val folderViewTreeMode: StateFlow<Boolean> = c.browser.folderViewTreeMode
    val currentFolderPath: StateFlow<String?> = c.browser.currentFolderPath
    val folderTreeState: StateFlow<FolderTreeState> = c.browser.folderTreeState
    val filteredTracks: StateFlow<List<Track>> = c.browser.filteredTracks
    val sortedTracks: StateFlow<List<Track>> = c.browser.sortedTracks
    val songsAlphabetIndex: StateFlow<Map<Char, Int>> = c.browser.songsAlphabetIndex
    val missingAlphabetIndex: StateFlow<Map<Char, Int>> = c.browser.missingAlphabetIndex
    val albums: StateFlow<List<AlbumItem>> = c.browser.albums
    val artists: StateFlow<List<ArtistItem>> = c.browser.artists
    val folders: StateFlow<List<FolderItem>> = c.browser.folders
    val genres: StateFlow<List<GenreStat>> = c.browser.genres
    val decades: StateFlow<List<DecadeStat>> = c.browser.decades
    val recentTracks: StateFlow<List<Track>> = c.browser.recentTracks
    val topPlayedTracks: StateFlow<List<Track>> = c.browser.topPlayedTracks
    val recentlyPlayedTracks: StateFlow<List<Track>> = c.browser.recentlyPlayedTracks
    val customSmartPlaylists: StateFlow<List<SmartPlaylistEntity>> = c.browser.customSmartPlaylists
    val trackRatings: StateFlow<Map<String, Int>> = c.browser.trackRatings
    fun setTrackRating(trackId: String, rating: Int) = c.browser.setTrackRating(trackId, rating)
    val trackNotes: StateFlow<Map<String, String>> = c.browser.trackNotes
    fun setTrackNote(trackId: String, note: String) = c.browser.setTrackNote(trackId, note)
    fun setSortField(field: SortField) = c.browser.setSortField(field)
    fun toggleSortOrder() = c.browser.toggleSortOrder()
    fun setEntitySortMode(mode: EntitySortMode) = c.browser.setEntitySortMode(mode)
    fun toggleFilterFavorites() = c.browser.toggleFilterFavorites()
    fun toggleFilterHiRes() = c.browser.toggleFilterHiRes()
    fun toggleFilterLong() = c.browser.toggleFilterLong()
    fun toggleFilterShort() = c.browser.toggleFilterShort()
    fun toggleFilterUnplayed() = c.browser.toggleFilterUnplayed()
    fun toggleFilterTopRated() = c.browser.toggleFilterTopRated()
    fun toggleFilterRecent() = c.browser.toggleFilterRecent()
    fun toggleFilterWithNotes() = c.browser.toggleFilterWithNotes()
    fun resetFilters() = c.browser.resetFilters()
    fun isHiResTrack(t: Track): Boolean = c.browser.isHiResTrack(t)
    fun sortTrackList(list: List<Track>, field: SortField, asc: Boolean): List<Track> = c.browser.sortTrackList(list, field, asc)
    fun setSplitMultiArtists(enabled: Boolean) = c.browser.setSplitMultiArtists(enabled)
    fun addArtistSplitException(name: String) = c.browser.addArtistSplitException(name)
    fun removeArtistSplitException(name: String) = c.browser.removeArtistSplitException(name)
    fun setFolderViewTreeMode(enabled: Boolean) = c.browser.setFolderViewTreeMode(enabled)
    fun navigateFolderTree(path: String?) = c.browser.navigateFolderTree(path)
    fun navigateFolderTreeUp() = c.browser.navigateFolderTreeUp()
    fun observeSmartPlaylistTracks(smartId: Long): Flow<List<Track>> = c.browser.observeSmartPlaylistTracks(smartId)
    suspend fun previewSmartRuleMatchCount(rules: SmartPlaylistEngine.SmartRules, limitCount: Int? = null): Int = c.browser.previewSmartRuleMatchCount(rules, limitCount)
    suspend fun previewSmartRuleTracks(rules: SmartPlaylistEngine.SmartRules, limitCount: Int? = null, sampleSize: Int = 5): Pair<Int, List<Track>> = c.browser.previewSmartRuleTracks(rules, limitCount, sampleSize)
    fun saveSmartPlaylist(id: Long?, name: String, rules: SmartPlaylistEngine.SmartRules, sortKey: String?, sortOrder: Int?, limitCount: Int?, onDone: (() -> Unit)? = null) = c.browser.saveSmartPlaylist(id, name, rules, sortKey, sortOrder, limitCount, onDone)
    fun duplicateSmartPlaylist(entity: SmartPlaylistEntity) = c.browser.duplicateSmartPlaylist(entity)
    fun shuffleSmartPlaylist(entity: SmartPlaylistEntity) = c.browser.shuffleSmartPlaylist(entity)
    fun deleteSmartPlaylist(id: Long) = c.browser.deleteSmartPlaylist(id)
    fun playSimilarMix(seed: Track) = c.browser.playSimilarMix(seed)
    fun removeDeletedDuplicates(ids: List<String>, onDone: (() -> Unit)? = null) = c.browser.removeDeletedDuplicates(ids, onDone)

    // Favorites, Not in Favourites, Recycle Bin & Playlists
    val favoriteCount: StateFlow<Int> = c.playlist.favoriteCount
    val notFavoriteTracks: StateFlow<List<Track>> = c.playlist.notFavoriteTracks
    val recycledTracks: StateFlow<List<RecycledTrackItem>> = c.playlist.recycledTracks
    val recycleBinCount: StateFlow<Int> = c.playlist.recycleBinCount
    val recycleBinBytes: StateFlow<Long> = c.playlist.recycleBinBytes
    val isCurrentFavorite: StateFlow<Boolean> = c.playlist.isCurrentFavorite
    val hiddenFavorites: StateFlow<List<TrackSummaryWithFav>> = c.playlist.hiddenFavorites
    val playlists: StateFlow<List<PlaylistEntity>> = c.playlist.playlists
    fun toggleFavorite(id: String) = c.playlist.toggleFavorite(id)
    fun toggleFavoriteCurrent() = c.playlist.toggleFavoriteCurrent()
    fun favoriteWithUndo(track: Track) = c.playlist.favoriteWithUndo(track)
    fun moveToRecycleBin(track: Track) = c.playlist.moveToRecycleBin(track)
    fun restoreFromRecycleBin(ids: List<String>) = c.playlist.restoreFromRecycleBin(ids)
    fun restoreAllFromRecycleBin() = c.playlist.restoreAllFromRecycleBin()
    fun finalizeRecycleBinDeletes(ids: List<String>, freedBytesLabel: String? = null, onDone: (() -> Unit)? = null) = c.playlist.finalizeRecycleBinDeletes(ids, freedBytesLabel, onDone)
    fun isFavorite(id: String?): Flow<Boolean> = c.playlist.isFavorite(id)
    fun playlistName(id: Long): Flow<String> = c.playlist.playlistName(id)
    fun playlistTracks(id: Long): Flow<List<Track>> = c.playlist.playlistTracks(id)
    fun createPlaylist(name: String) = c.playlist.createPlaylist(name)
    fun createPlaylistWithTracks(name: String, trackIds: List<String>) = c.playlist.createPlaylistWithTracks(name, trackIds)
    fun renamePlaylist(id: Long, name: String) = c.playlist.renamePlaylist(id, name)
    fun deletePlaylist(id: Long) = c.playlist.deletePlaylist(id)
    fun deletePlaylists(ids: Collection<Long>) = c.playlist.deletePlaylists(ids)
    fun setPlaylistsPinned(ids: Collection<Long>, pinned: Boolean) = c.playlist.setPlaylistsPinned(ids, pinned)
    fun clonePlaylist(source: PlaylistEntity) = c.playlist.clonePlaylist(source)
    fun mergePlaylistInto(sourceId: Long, targetId: Long, sourceName: String, targetName: String) =
        c.playlist.mergePlaylistInto(sourceId, targetId, sourceName, targetName)
    fun addTrackToPlaylist(playlistId: Long, trackId: String) = c.playlist.addTrackToPlaylist(playlistId, trackId)
    fun removeTrackFromPlaylist(playlistId: Long, trackId: String) = c.playlist.removeTrackFromPlaylist(playlistId, trackId)
    fun reorderPlaylistTracks(playlistId: Long, orderedIds: List<String>) = c.playlist.reorderPlaylistTracks(playlistId, orderedIds)
    fun reorderPlaylistTracksWithUndo(playlistId: Long, previousIds: List<String>, newIds: List<String>, label: String) =
        c.playlist.reorderPlaylistTracksWithUndo(playlistId, previousIds, newIds, label)
    fun togglePinnedFolder(path: String) = c.playlist.togglePinnedFolder(path)
    fun togglePinnedAlbum(albumName: String) = c.playlist.togglePinnedAlbum(albumName)
    fun togglePinnedArtist(artistName: String) = c.playlist.togglePinnedArtist(artistName)
    fun togglePinnedPlaylist(playlist: PlaylistEntity) = c.playlist.togglePinnedPlaylist(playlist)
    fun addSelectedToPlaylist(playlistId: Long, ids: List<String> = selected.value.toList()) = c.playlist.addSelectedToPlaylist(playlistId, ids)
    fun saveQueueAsPlaylist(name: String) = c.playlist.saveQueueAsPlaylist(name)
    fun favoriteSelected() = c.playlist.favoriteSelected()
    fun moveSelectedToRecycleBin() = c.playlist.moveSelectedToRecycleBin()
    fun exportLrcToUri(destUri: Uri, lines: List<LrcLine>) = c.playlist.exportLrcToUri(destUri, lines)
    fun exportLibraryCsv(destUri: Uri) = c.playlist.exportLibraryCsv(destUri, trackRatings.value)
    fun exportLibraryM3u8(destUri: Uri) = c.playlist.exportLibraryM3u8(destUri)
    fun scan() = c.playlist.scan()
    fun addSafFolder(uri: Uri) = c.playlist.addSafFolder(uri)
    fun scanTree(uri: Uri) = c.playlist.addSafFolder(uri)
    fun excludeFolder(path: String) = c.playlist.excludeFolder(path)
    fun excludeFolders(paths: Collection<String>) = c.playlist.excludeFolders(paths)
    fun unexcludeFolder(path: String) = c.playlist.unexcludeFolder(path)
    fun clearExcludedFolders() = c.playlist.clearExcludedFolders()
    fun seedSampleTrack() = c.playlist.seedSampleTrack()
    fun removeSampleTracks() = c.playlist.removeSampleTracks()

    // Lyrics, Bookmarks & Queue Export
    fun lyrics(trackId: String?) = c.lyrics.lyrics(trackId)
    val allLyrics: Flow<List<LyricsEntity>> = c.lyrics.allLyrics
    val allBookmarks: Flow<List<BookmarkEntity>> = c.lyrics.allBookmarks
    fun observeResolvedLyrics(trackId: String?, dataPath: String?): Flow<ResolvedLyrics> = c.lyrics.observeResolvedLyrics(trackId, dataPath)
    fun importLyrics(trackId: String, uri: Uri) = c.lyrics.importLyrics(trackId, uri)
    fun saveSyncedLyrics(trackId: String, lines: List<LrcLine>) = c.lyrics.saveSyncedLyrics(trackId, lines)
    fun deleteLyrics(trackId: String) = c.lyrics.deleteLyrics(trackId)
    fun saveLyricsForTrack(trackId: String, lyricsText: String): Boolean = c.lyrics.saveLyricsForTrack(trackId, lyricsText)
    fun bookmarksFor(trackId: String?): Flow<List<BookmarkEntity>> = c.lyrics.bookmarksFor(trackId)
    fun addBookmark(trackId: String, positionMs: Long, label: String = "") = c.lyrics.addBookmark(trackId, positionMs, label)
    fun updateBookmarkLabel(id: Long, newLabel: String) = c.lyrics.updateBookmarkLabel(id, newLabel)
    fun deleteBookmark(id: Long) = c.lyrics.deleteBookmark(id)
    val savedQueues: StateFlow<List<SavedQueueEntity>> = c.importExport.savedQueues
    fun saveCurrentQueueSession(name: String) = c.importExport.saveCurrentQueueSession(name)
    fun restoreSavedQueue(id: Long) = c.importExport.restoreSavedQueue(id)
    fun deleteSavedQueue(id: Long) = c.importExport.deleteSavedQueue(id)
    fun exportPlaylistM3u8(playlistId: Long, playlistName: String, destUri: Uri) = c.importExport.exportPlaylistM3u8(playlistId, playlistName, destUri)
    fun importM3uPlaylist(uri: Uri, fallbackName: String = "Imported Playlist") = c.importExport.importM3uPlaylist(uri, tracks.value, fallbackName)

    // Queue & Playback
    val queueItems: StateFlow<List<QueueItem>> = c.queue.queueItems
    val fallbackSeedTrack: StateFlow<Track?> = c.queue.fallbackSeedTrack
    val queueDurationSummary: StateFlow<QueueDurationSummary> = c.queue.queueDurationSummary
    val currentTrackWaveform: StateFlow<Pair<String, FloatArray>?> = c.queue.currentTrackWaveform
    fun observeTrackById(id: String?): Flow<Track?> = c.queue.observeTrackById(id)
    fun playAt(i: Int) = c.queue.playAt(i)
    fun removeAt(i: Int) = c.queue.removeAt(i)
    fun toggleShuffle() = c.queue.toggleShuffle()
    fun cycleRepeat() = c.queue.cycleRepeat()
    fun retry() = c.queue.retry()
    fun skip() = c.queue.skip()
    fun playQueue(tracks: List<Track>, startIndex: Int, shuffle: Boolean = false) = c.queue.playQueue(tracks, startIndex, shuffle)
    fun playNext(t: Track) = c.queue.playNext(t)
    fun addToQueue(t: Track) = c.queue.addToQueue(t)
    fun playExternal(uri: Uri) = c.queue.playExternal(uri)
    fun playTrackById(id: String) = c.queue.playTrackById(id)
    fun playTrackByIdAt(id: String, positionMs: Long) = c.queue.playTrackByIdAt(id, positionMs)
    fun removeFromQueueWithUndo(index: Int) = c.queue.removeFromQueueWithUndo(index)
    fun clearQueueWithUndo() = c.queue.clearQueueWithUndo()
    fun moveQueueItemToNext(index: Int) = c.queue.moveQueueItemToNext(index)
    fun shuffleUpcomingQueue() = c.queue.shuffleUpcomingQueue()
    fun reverseUpcomingQueueWithUndo() = c.queue.reverseUpcomingQueueWithUndo()
    fun deduplicateUpcomingQueueWithUndo() = c.queue.deduplicateUpcomingQueueWithUndo()
    fun queueSuggestedNext(track: com.pulse.player.playback.Track) = c.queue.queueSuggestedNext(track)
    fun shuffleSurpriseMix() = c.queue.shuffleSurpriseMix()
    fun playAlbum(albumName: String, shuffle: Boolean = false) = c.queue.playAlbum(albumName, shuffle)
    fun playPlaylistById(playlistId: Long, fallbackTogglePlay: Boolean = false) {
        viewModelScope.launch {
            val plTracks = playlistTracks(playlistId).first()
            if (plTracks.isNotEmpty()) {
                playQueue(plTracks, 0)
            } else if (fallbackTogglePlay && !player.state.value.isPlaying) {
                player.togglePlay()
            }
        }
    }
    fun queueAlbumNext(albumName: String) = c.queue.queueAlbumNext(albumName)
    fun playArtist(artistName: String, shuffle: Boolean = false) = c.queue.playArtist(artistName, shuffle)
    fun queueArtistNext(artistName: String) = c.queue.queueArtistNext(artistName)
    fun playFolder(folderPath: String, shuffle: Boolean = false, recursive: Boolean = folderViewTreeMode.value) = c.queue.playFolder(folderPath, shuffle, recursive)
    fun queueFolderNext(folderPath: String, recursive: Boolean = folderViewTreeMode.value) = c.queue.queueFolderNext(folderPath, recursive)
    fun playSelectedNext() = c.queue.playSelectedNext()
    fun playSelectedNow() = c.queue.playSelectedNow()
    fun playPlaylists(ids: Collection<Long>, queueOnly: Boolean = false) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val combined = LinkedHashMap<String, Track>()
            ids.forEach { pid ->
                playlistTracks(pid).first().forEach { t ->
                    combined.putIfAbsent(t.id, t)
                }
            }
            val list = combined.values.toList()
            if (list.isEmpty()) {
                snackbarMessage.value = "Selected playlist(s) have no songs yet"
                return@launch
            }
            if (queueOnly) {
                list.asReversed().forEach { playNext(it) }
                snackbarMessage.value = "Queued ${list.size} song(s) from ${ids.size} playlist(s)"
            } else {
                playQueue(list, 0)
                snackbarMessage.value = "Playing ${list.size} song(s) from ${ids.size} playlist(s)"
            }
        }
    }
    fun currentPlayingTrack(): Track? = c.queue.currentPlayingTrack()
    fun shuffleAll() = c.queue.shuffleAll()
    fun shuffleFavorites() = c.queue.shuffleFavorites()
    fun shuffleUnplayed() = c.queue.shuffleUnplayed()
    fun shuffleRecentlyAdded() = c.queue.shuffleRecentlyAdded()
    fun handleShortcutAction(action: LauncherShortcutAction) = c.queue.handleShortcutAction(
        action = action,
        onNavigateSearch = { go(Screen.Search) },
        onOpenSleepTimer = { openSleepSheet() },
        onNavigateEqualizer = { go(Screen.Equalizer) },
        onNavigateToday = { go(Screen.Recap) }
    )

    // Backup, Stats & Loudness
    val todayMinutes: StateFlow<Int> = c.backup.todayMinutes
    val streakDays: StateFlow<Int> = c.backup.streakDays
    val topPicks: StateFlow<List<Track>> = c.backup.topPicks
    val resume: StateFlow<Track?> = c.backup.resume
    val loudnessScanState: StateFlow<LoudnessScanState> = c.backup.loudnessScanState
    val missingReplayGainCount: StateFlow<Int> = c.playlist.missingReplayGainCount
    fun startLoudnessScan() = c.backup.startLoudnessScan()
    fun cancelLoudnessScan() = c.backup.cancelLoudnessScan()
    fun resetLoudnessScanState() = c.backup.resetLoudnessScanState()
    fun refreshStats() = c.backup.refreshStats()
    fun cleanMissingTracks(onDone: ((Int) -> Unit)? = null) = c.backup.cleanMissingTracks(onDone)
    val historyOriginFilter: StateFlow<String?> = c.history.originFilter
    val historyEvents: StateFlow<List<HistoryEventItem>> = c.history.historyEvents
    val totalHistoryCount: StateFlow<Int> = c.history.totalHistoryCount
    val historyImportPreview: StateFlow<HistoryImportPreview?> = c.history.importPreview
    val importingHistory: StateFlow<Boolean> = c.history.importingHistory
    val historyRefreshNonce: StateFlow<Int> = c.history.historyRefreshNonce
    fun setHistoryOriginFilter(filter: String?) = c.history.setOriginFilter(filter)
    fun inspectHistoryImportUri(uri: Uri, fileName: String, format: ExternalHistoryFormat) =
        c.history.inspectImportUri(uri, fileName, format)
    fun applyHistoryImportPreview(preview: HistoryImportPreview) = c.history.applyImportPreview(preview)
    fun dismissHistoryImportPreview() = c.history.dismissImportPreview()
    fun logManualPlay(track: Track, playedAtMs: Long, listenedMs: Long) =
        c.history.logManualPlay(track, playedAtMs, listenedMs)
    fun deleteHistoryEvent(eventId: Long) = c.history.deleteEvent(eventId)
    fun deleteImportedHistory() = c.history.deleteImportedHistory()
    fun clearAllHistory() = c.history.clearAllHistory()
    val discoveryBundle: StateFlow<DiscoveryBundle> = c.recommendations.discoveryBundle
    val personalizationEnabled: StateFlow<Boolean> = c.settingsState.personalizationEnabled
    val explainedRecommendation: StateFlow<RecommendedTrack?> = c.recommendations.explainedTrack
    val similarTracksSheet: StateFlow<Pair<Track, List<RecommendedTrack>>?> = c.recommendations.similarTracksSheet
    fun refreshDiscovery() = c.recommendations.refreshDiscovery()
    fun explainRecommendation(item: RecommendedTrack) = c.recommendations.explainTrack(item)
    fun dismissRecommendationExplanation() = c.recommendations.dismissExplanation()
    fun inspectSimilarTracks(seed: Track) = c.recommendations.inspectSimilarTracks(seed)
    fun dismissSimilarTracksSheet() = c.recommendations.dismissSimilarTracks()
    fun playRecommendationQueue(items: List<RecommendedTrack>, startIndex: Int, label: String) =
        c.recommendations.playRecommendationQueue(items, startIndex, label)
    fun setPersonalizationEnabled(enabled: Boolean) = c.recommendations.setPersonalizationEnabled(enabled)
    fun clearPersonalizationSignals() = c.recommendations.clearPersonalizationSignals()
    val lastBackupJson: StateFlow<String?> = c.backup.lastBackupJson
    val exportStatus: MutableStateFlow<String?> = c.backup.exportStatus
    val importPreview: StateFlow<FavoritesRepository.Preview?> = c.backup.importPreview
    fun dismissImportPreview() { c.backup.importPreview.value = null }
    val compatPreview: StateFlow<CompatRestorePreview?> = c.backup.compatPreview
    val compatReport: StateFlow<CompatRestoreReport?> = c.backup.compatReport
    val compatSelectedCategories: StateFlow<Set<String>> = c.backup.compatSelectedCategories
    val compatReplaceMode: StateFlow<Boolean> = c.backup.compatReplaceMode
    val compatExportCats: StateFlow<ExportCats> = c.backup.compatExportCats
    val compatExportAsZip: StateFlow<Boolean> = c.backup.compatExportAsZip
    val archiveOperation: StateFlow<BackupOperationState> = c.backup.archiveOperation
    val archivePreview: StateFlow<RestorePreview?> = c.backup.archivePreview
    val archiveReport: StateFlow<RestoreReport?> = c.backup.archiveReport
    val lastBackupRecord: StateFlow<LastBackupRecord?> = c.backup.lastBackupRecord
    val selectedBackupCategories: StateFlow<Set<BackupCategory>> = c.backup.selectedBackupCategories
    val selectedRestoreConflictMode: StateFlow<RestoreConflictMode> = c.backup.selectedRestoreConflictMode
    fun refreshLastBackup() = c.backup.refreshLastBackup()
    fun exportFavorites(uri: Uri) = c.backup.exportFavorites(uri)
    fun exportFavoritesToPulseFolder(customTreeUri: Uri? = null) = c.backup.exportFavoritesToPulseFolder(customTreeUri)
    fun previewFavoritesImport(uri: Uri, name: String) = c.backup.previewFavoritesImport(uri, name)
    fun previewFavoritesFolder(uri: Uri) = c.backup.previewFavoritesFolder(uri)
    fun importFavoritesFromDownloadFolder() = c.backup.importFavoritesFromDownloadFolder()
    fun applyImport(preview: FavoritesRepository.Preview, resolved: Map<FavItem, TrackEntity>, replace: Boolean) = c.backup.applyImport(preview, resolved, replace)
    fun toggleCompatCategory(flag: String) = c.backup.toggleCompatCategory(flag)
    fun setCompatReplaceMode(replace: Boolean) = c.backup.setCompatReplaceMode(replace)
    fun toggleExportCategory(key: String) = c.backup.toggleExportCategory(key)
    fun setCompatExportAsZip(asZip: Boolean) = c.backup.setCompatExportAsZip(asZip)
    fun executeCompatExport(destUri: Uri) = c.backup.executeCompatExport(destUri)
    fun smartInspect(uri: Uri, fileName: String) = c.backup.smartInspect(uri, fileName)
    fun inspectSampleReferenceBackup() = c.backup.inspectSampleReferenceBackup()
    fun executeCompatRestore(staged: StagedBackup, categories: Set<String>, replace: Boolean) = c.backup.executeCompatRestore(staged, categories, replace)
    fun dismissCompatPreview() = c.backup.dismissCompatPreview()
    fun dismissCompatReport() = c.backup.dismissCompatReport()
    fun saveUnmatchedReport(destUri: Uri, lines: List<String>) = c.backup.saveUnmatchedReport(destUri, lines)
    fun toggleBackupCategory(cat: BackupCategory) = c.backup.toggleBackupCategory(cat)
    fun setConflictMode(mode: RestoreConflictMode) = c.backup.setConflictMode(mode)
    fun createArchiveBackup(uri: Uri) = c.backup.createArchiveBackup(uri)
    fun inspectArchive(uri: Uri, fileName: String) = c.backup.inspectArchive(uri, fileName)
    fun executeArchiveRestore(uri: Uri, fileName: String, categories: Set<BackupCategory>, mode: RestoreConflictMode) = c.backup.executeArchiveRestore(uri, fileName, categories, mode)
    fun dismissArchivePreview() = c.backup.dismissArchivePreview()
    fun dismissArchiveReport() = c.backup.dismissArchiveReport()

    // Search & AI Lab
    val searchQuery: MutableStateFlow<String> = c.search.searchQuery
    val searchScope: MutableStateFlow<SearchScope> = c.search.searchScope
    val recentSearches: StateFlow<List<String>> = c.search.recentSearches
    fun setSearchScope(scope: SearchScope) = c.search.setSearchScope(scope)
    fun commitRecentSearch(query: String = searchQuery.value) = c.search.commitRecentSearch(query)
    fun removeRecentSearch(query: String) = c.search.removeRecentSearch(query)
    fun clearRecentSearches() = c.search.clearRecentSearches()
    val searchResults: StateFlow<List<Track>> = c.search.searchResults
    val searchArtistResults: StateFlow<List<ArtistItem>> = c.search.searchArtistResults
    val searchAlbumResults: StateFlow<List<AlbumItem>> = c.search.searchAlbumResults
    val searchFolderResults: StateFlow<List<FolderItem>> = c.search.searchFolderResults
    val searchScopeCounts: StateFlow<Map<SearchScope, Int>> = c.search.searchScopeCounts
    val transcriptionState: MutableStateFlow<TranscriptionState> = c.aiLab.transcriptionState
    val musicGenState: MutableStateFlow<MusicGenState> = c.aiLab.musicGenState
    val artworkGenState: MutableStateFlow<ArtworkGenState> = c.aiLab.artworkGenState
    fun resetTranscriptionState() = c.aiLab.resetTranscriptionState()
    fun resetMusicGenState() = c.aiLab.resetMusicGenState()
    fun resetArtworkGenState() = c.aiLab.resetArtworkGenState()
    fun setGeminiApiKey(key: String) = viewModelScope.launch { settings.setGeminiApiKey(key) }
    fun transcribeTrack(track: Track, customPrompt: String? = null) = c.aiLab.transcribeTrack(track, customPrompt)
    fun generateMusic(prompt: String, model: String = "lyria-3-clip-preview") = c.aiLab.generateMusic(prompt, model)
    fun generateTrackCoverArt(track: Track, customPrompt: String? = null, onDone: (Boolean) -> Unit = {}) =
        c.aiLab.generateTrackCoverArt(track, customPrompt, onDone)
    fun generateStudioWallpaper(prompt: String, onDone: (Boolean) -> Unit = {}) =
        c.aiLab.generateStudioWallpaper(prompt, onDone)

    init {
        c.settingsState.bindPlaybackAndArtwork()
        FocusTimerEngine.bindPlaybackHooks(
            pauseMusic = { if (player.state.value.isPlaying) player.togglePlay() },
            resumeMusic = { if (!player.state.value.isPlaying && player.queue.value.isNotEmpty()) player.togglePlay() }
        )
        viewModelScope.launch {
            com.pulse.player.data.settings.DeviceAudioProfileStore.ensureLoaded(app)
            com.pulse.player.playback.RoutineRampEngine.ensureLoaded(app)
            c.playlist.autoSeedSamplesIfEmpty()
            kotlinx.coroutines.delay(200L)
            refreshStats()
            refreshLastBackup()
        }
        viewModelScope.launch {
            com.pulse.player.playback.AudioDeviceMonitor.deviceConnectedEvents.collect { device ->
                val profile = com.pulse.player.data.settings.DeviceAudioProfileStore.profiles.value[device.key]
                if (profile != null && profile.autoApply) {
                    setEqChannelBalance(profile.channelBalance)
                    setEqMonoMode(profile.monoMode)
                    setEqLimiterEnabled(profile.limiterEnabled)
                    com.pulse.player.playback.AudioFx.setBass(profile.bassStrength)
                    com.pulse.player.playback.AudioFx.setVirtualizer(profile.virtualizerStrength)
                    com.pulse.player.playback.AudioFx.setReverb(profile.reverbIndex)
                    snackbarMessage.value = "Applied audio profile for ${device.name}"
                }
            }
        }
    } }
