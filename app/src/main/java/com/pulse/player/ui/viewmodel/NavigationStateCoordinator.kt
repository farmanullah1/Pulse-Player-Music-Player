package com.pulse.player.ui.viewmodel

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import com.pulse.player.data.db.SmartPlaylistEntity
import com.pulse.player.data.errorlog.BreadcrumbRecorder
import com.pulse.player.playback.Track
import com.pulse.player.ui.screens.MixShareCardPayload
import com.pulse.player.ui.screens.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.ArrayDeque

class NavigationStateCoordinator(
    private val currentPlayingTrack: () -> Track?,
    private val allTrackIds: () -> List<String>
) {
    private val backStack = ArrayDeque<Screen>().apply { push(Screen.Home) }
    private val _screen = MutableStateFlow<Screen>(Screen.Home)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _navForward = MutableStateFlow(true)
    val navForward: StateFlow<Boolean> = _navForward.asStateFlow()

    private val _nowPlayingOpen = MutableStateFlow(false)
    val nowPlayingOpen: StateFlow<Boolean> = _nowPlayingOpen.asStateFlow()

    val activeHomeTab = MutableStateFlow("For you")
    val settingsSearchQuery = MutableStateFlow("")
    val settingsCategoryName = MutableStateFlow("ALL")
    val customizeSelectedTab = MutableStateFlow(0)
    val customizationHubTab = MutableStateFlow(0)
    val backupSelectedTab = MutableStateFlow(0)

    private val listStates = object : LinkedHashMap<String, LazyListState>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, LazyListState>?): Boolean = size > 24
    }
    private val gridStates = object : LinkedHashMap<String, LazyGridState>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, LazyGridState>?): Boolean = size > 12
    }

    fun lazyListStateFor(key: String): LazyListState = synchronized(listStates) {
        listStates.getOrPut(key) { LazyListState() }
    }

    fun lazyGridStateFor(key: String): LazyGridState = synchronized(gridStates) {
        gridStates.getOrPut(key) { LazyGridState() }
    }

    private fun closeOverlays() {
        queueOpen.value = false
        sleepOpen.value = false
        audioControlsOpen.value = false
        sortFilterSheetOpen.value = false
        addToPlaylistOpen.value = null
        batchAddToPlaylistOpen.value = null
        trackMenuTrack.value = null
        createPlaylistOpen.value = false
        diagnosticsOpen.value = false
        playerLayoutPickerOpen.value = false
        outputRouteSheetOpen.value = false
        smartPlaylistBuilderTarget.value = null
        trackNoteDialogTrack.value = null
        ambientMixerOpen.value = false
        bedsideVisualizerOpen.value = false
        quickThemeSheetOpen.value = false
        mixSharePayload.value = null
        focusTimerOpen.value = false
        guessSongOpen.value = false
        commandPaletteOpen.value = false
        clipMakerTrack.value = null
        journalOpen.value = false
        commuteMixOpen.value = false
        routinesOpen.value = false
    }

    private fun screenBreadcrumbLabel(s: Screen): String = when (s) {
        Screen.Home -> "Home"
        Screen.Settings -> "Settings"
        Screen.Equalizer -> "Equalizer"
        Screen.Recap -> "Recap"
        Screen.SkinTheme -> "Skin Theme"
        Screen.PlayerTheme -> "Player Theme"
        Screen.Backup -> "Backup"
        Screen.Search -> "Search"
        Screen.Duplicates -> "Duplicates"
        Screen.Transcribe -> "Transcribe"
        Screen.GenerateMusic -> "Music Studio"
        Screen.Customize -> "Custom Player Studio"
        Screen.PersonalizationHub -> "Personalization Hub"
        Screen.ExcludedFolders -> "Excluded Folders"
        Screen.RecycleBin -> "Recycle Bin"
        Screen.ErrorLog -> "Error Log"
        Screen.ListeningHistory -> "Listening History"
        Screen.GenresAndMetadata -> "Genres & Metadata"
        is Screen.Detail -> "Detail (${s.kind})"
    }

    fun selectHomeTab(name: String) {
        activeHomeTab.value = name
        _nowPlayingOpen.value = false
        clearSelect()
        closeOverlays()
        BreadcrumbRecorder.record("Selected tab: $name")
        if (_screen.value !is Screen.Home) {
            _navForward.value = true
            backStack.clear()
            backStack.push(Screen.Home)
            _screen.value = Screen.Home
        }
    }

    /** Updates activeHomeTab in response to a HorizontalPager swipe without closing overlays. */
    fun syncActiveHomeTabFromPager(name: String) {
        if (name.isNotBlank() && !name.equals(activeHomeTab.value, ignoreCase = true)) {
            activeHomeTab.value = name
            BreadcrumbRecorder.record("Swiped to tab: $name")
        }
    }

    fun go(s: Screen) {
        _nowPlayingOpen.value = false
        clearSelect()
        closeOverlays()
        _navForward.value = true
        BreadcrumbRecorder.recordScreen(screenBreadcrumbLabel(s))
        if (s is Screen.Home) {
            backStack.clear()
            backStack.push(Screen.Home)
            _screen.value = Screen.Home
            return
        }
        if (_screen.value == s) return
        backStack.push(s)
        _screen.value = s
    }

    fun back(): Boolean {
        if (backStack.size > 1) {
            _navForward.value = false
            backStack.pop()
            val target = backStack.peek() ?: Screen.Home
            _screen.value = target
            BreadcrumbRecorder.recordScreen(screenBreadcrumbLabel(target))
            return true
        }
        return false
    }

    fun openNowPlaying() {
        _nowPlayingOpen.value = true
        BreadcrumbRecorder.recordScreen("Now Playing")
    }
    fun closeNowPlaying() { _nowPlayingOpen.value = false }

    val drivingModeOpen = MutableStateFlow(false)
    fun openDrivingMode() {
        _nowPlayingOpen.value = false
        closeOverlays()
        drivingModeOpen.value = true
        BreadcrumbRecorder.record("Opened Driving Mode")
    }
    fun closeDrivingMode() { drivingModeOpen.value = false }

    val smartPlaylistBuilderTarget = MutableStateFlow<SmartPlaylistBuilderTarget?>(null)
    fun openSmartPlaylistBuilder(existing: SmartPlaylistEntity? = null) {
        smartPlaylistBuilderTarget.value = SmartPlaylistBuilderTarget(existing)
    }
    fun closeSmartPlaylistBuilder() { smartPlaylistBuilderTarget.value = null }

    val playerLayoutPickerOpen = MutableStateFlow(false)
    fun openPlayerLayoutPicker() { playerLayoutPickerOpen.value = true }
    fun closePlayerLayoutPicker() { playerLayoutPickerOpen.value = false }

    // Selection state
    val selected = MutableStateFlow<Set<String>>(emptySet())
    val selectMode = MutableStateFlow(false)

    fun toggleSelectMode() {
        selectMode.value = !selectMode.value
        if (!selectMode.value) selected.value = emptySet()
    }

    fun toggleSelect(id: String) {
        selected.update { if (id in it) it - id else it + id }
        if (!selectMode.value && selected.value.isNotEmpty()) selectMode.value = true
    }

    fun selectAll(ids: Collection<String> = allTrackIds()) {
        selected.value = ids.toSet()
    }

    fun clearSelect() {
        selected.value = emptySet()
        selectMode.value = false
    }

    // Modal & Sheet Visibility Flags
    val diagnosticsOpen = MutableStateFlow(false)
    val queueOpen = MutableStateFlow(false)
    val sleepOpen = MutableStateFlow(false)
    val audioControlsOpen = MutableStateFlow(false)
    val sortFilterSheetOpen = MutableStateFlow(false)
    val addToPlaylistOpen = MutableStateFlow<Track?>(null)
    val trackMenuTrack = MutableStateFlow<Track?>(null)
    val createPlaylistOpen = MutableStateFlow(false)
    val batchAddToPlaylistOpen = MutableStateFlow<List<String>?>(null)
    val outputRouteSheetOpen = MutableStateFlow(false)
    val trackNoteDialogTrack = MutableStateFlow<Track?>(null)

    fun openDiagnostics() {
        diagnosticsOpen.value = true
        BreadcrumbRecorder.record("Opened System Diagnostics")
    }
    fun closeDiagnostics() { diagnosticsOpen.value = false }
    fun openQueue() {
        queueOpen.value = true
        BreadcrumbRecorder.record("Opened Play Queue")
    }
    fun closeQueue() { queueOpen.value = false }
    fun openSleepSheet() { sleepOpen.value = true }
    fun closeSleepSheet() { sleepOpen.value = false }
    fun openAudioControls() {
        audioControlsOpen.value = true
        BreadcrumbRecorder.record("Opened Audio Controls")
    }
    fun closeAudioControls() { audioControlsOpen.value = false }
    fun openSortFilterSheet() { sortFilterSheetOpen.value = true }
    fun closeSortFilterSheet() { sortFilterSheetOpen.value = false }
    fun openAddToPlaylist(t: Track? = null) { addToPlaylistOpen.value = t ?: currentPlayingTrack() }
    fun closeAddToPlaylist() { addToPlaylistOpen.value = null }
    fun openBatchAddToPlaylist() { selected.value.toList().takeIf { it.isNotEmpty() }?.let { batchAddToPlaylistOpen.value = it } }
    fun closeBatchAddToPlaylist() { batchAddToPlaylistOpen.value = null }
    fun openTrackMenu(t: Track) { trackMenuTrack.value = t }
    fun closeTrackMenu() { trackMenuTrack.value = null }
    fun openTrackOptions() { currentPlayingTrack()?.let { openTrackMenu(it) } }
    fun openOutputRouteSheet() { outputRouteSheetOpen.value = true }
    fun closeOutputRouteSheet() { outputRouteSheetOpen.value = false }

    val ambientMixerOpen = MutableStateFlow(false)
    val bedsideVisualizerOpen = MutableStateFlow(false)
    val quickThemeSheetOpen = MutableStateFlow(false)
    val mixSharePayload = MutableStateFlow<MixShareCardPayload?>(null)

    fun openAmbientMixer() {
        ambientMixerOpen.value = true
        BreadcrumbRecorder.record("Opened Ambient Soundscapes")
    }
    fun closeAmbientMixer() { ambientMixerOpen.value = false }

    fun openBedsideVisualizer() {
        bedsideVisualizerOpen.value = true
        BreadcrumbRecorder.record("Opened Bedside Visualizer")
    }
    fun closeBedsideVisualizer() { bedsideVisualizerOpen.value = false }

    fun openQuickThemeSheet() {
        quickThemeSheetOpen.value = true
        BreadcrumbRecorder.record("Opened Quick Theme Sheet")
    }
    fun closeQuickThemeSheet() { quickThemeSheetOpen.value = false }

    fun openMixShareCard(payload: MixShareCardPayload) {
        mixSharePayload.value = payload
        BreadcrumbRecorder.record("Opened Mix Share Card")
    }
    fun closeMixShareCard() { mixSharePayload.value = null }

    val focusTimerOpen = MutableStateFlow(false)
    val guessSongOpen = MutableStateFlow(false)
    val commandPaletteOpen = MutableStateFlow(false)

    fun openFocusTimer() {
        focusTimerOpen.value = true
        BreadcrumbRecorder.record("Opened Focus Timer")
    }
    fun closeFocusTimer() { focusTimerOpen.value = false }

    fun openGuessSong() {
        _nowPlayingOpen.value = false
        closeOverlays()
        guessSongOpen.value = true
        BreadcrumbRecorder.record("Opened Guess the Song")
    }
    fun closeGuessSong() { guessSongOpen.value = false }

    fun openCommandPalette() {
        commandPaletteOpen.value = true
        BreadcrumbRecorder.record("Opened Quick Command Palette")
    }
    fun closeCommandPalette() { commandPaletteOpen.value = false }

    val clipMakerTrack = MutableStateFlow<Track?>(null)
    fun openClipMaker(track: Track) {
        clipMakerTrack.value = track
        BreadcrumbRecorder.record("Opened Clip Maker")
    }
    fun closeClipMaker() { clipMakerTrack.value = null }

    val journalOpen = MutableStateFlow(false)
    fun openJournal() {
        journalOpen.value = true
        BreadcrumbRecorder.record("Opened Song Moments Journal")
    }
    fun closeJournal() { journalOpen.value = false }

    val commuteMixOpen = MutableStateFlow(false)
    fun openCommuteMix() {
        commuteMixOpen.value = true
        BreadcrumbRecorder.record("Opened Commute Mix Builder")
    }
    fun closeCommuteMix() { commuteMixOpen.value = false }

    val routinesOpen = MutableStateFlow(false)
    fun openRoutines() {
        routinesOpen.value = true
        BreadcrumbRecorder.record("Opened Listening Routines")
    }
    fun closeRoutines() { routinesOpen.value = false }
}
