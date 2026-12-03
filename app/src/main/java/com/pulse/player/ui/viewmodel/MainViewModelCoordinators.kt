package com.pulse.player.ui.viewmodel

import com.pulse.player.PulseApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow

internal class MainViewModelCoordinators(
    app: PulseApp,
    scope: CoroutineScope,
    snackbarMessage: kotlinx.coroutines.flow.MutableStateFlow<String?>,
    snackbarActions: MutableSharedFlow<SnackbarActionEvent>
) {
    val nav: NavigationStateCoordinator = NavigationStateCoordinator(
        currentPlayingTrack = { queue.currentPlayingTrack() },
        allTrackIds = { playlist.tracks.value.map { it.id } }
    )
    val fx: PlaybackFxCoordinator = PlaybackFxCoordinator(app.db, app.settings, app.player, scope) { snackbarMessage.value = it }
    val lyrics: LyricsBookmarkCoordinator = LyricsBookmarkCoordinator(app, app.db, scope) { snackbarMessage.value = it }
    val importExport: LibraryImportExportCoordinator = LibraryImportExportCoordinator(app, app.db, app.player, scope) { snackbarMessage.value = it }
    val backup: LibraryBackupCoordinator = LibraryBackupCoordinator(
        app = app,
        db = app.db,
        settings = app.settings,
        favoritesRepo = app.favoritesRepo,
        archiveBackup = app.archiveBackup,
        archiveRestore = app.archiveRestore,
        scope = scope,
        onSnackbar = { snackbarMessage.value = it }
    )
    val playlist: PlaylistAndScanCoordinator = PlaylistAndScanCoordinator(
        app = app,
        db = app.db,
        settings = app.settings,
        scanner = app.scanner,
        player = app.player,
        selected = nav.selected,
        clearSelect = { nav.clearSelect() },
        closeBatchAddToPlaylist = { nav.closeBatchAddToPlaylist() },
        onStatsDirty = { backup.refreshStats() },
        scope = scope,
        onSnackbar = { snackbarMessage.value = it },
        onSnackbarAction = { snackbarActions.tryEmit(it) }
    )
    val settingsState: SettingsStateCoordinator = SettingsStateCoordinator(
        app = app,
        db = app.db,
        settings = app.settings,
        player = app.player,
        crossfadeEqualPower = fx.crossfadeEqualPower,
        scope = scope,
        onLibraryFiltersChanged = { playlist.scan() }
    )
    val browser: LibraryBrowserCoordinator = LibraryBrowserCoordinator(
        db = app.db,
        settings = app.settings,
        player = app.player,
        tracks = playlist.tracks,
        neverPlayedIds = playlist.neverPlayedIds,
        missingTracks = playlist.missingTracks,
        scope = scope,
        onSnackbar = { snackbarMessage.value = it }
    )
    val tagEditor: TagEditorCoordinator = TagEditorCoordinator(
        ctx = app,
        db = app.db,
        tracks = playlist.tracks,
        selected = nav.selected,
        clearSelect = { nav.clearSelect() },
        scope = scope,
        onSnackbar = { snackbarMessage.value = it }
    )
    val queue: QueuePlaybackCoordinator = QueuePlaybackCoordinator(
        db = app.db,
        player = app.player,
        waveformRepository = app.waveforms,
        tracks = playlist.tracks,
        neverPlayed = playlist.neverPlayed,
        selected = nav.selected,
        clearSelect = { nav.clearSelect() },
        splitMultiArtists = browser.splitMultiArtists,
        artistSplitExceptions = browser.artistSplitExceptions,
        folderTreeMode = browser.folderViewTreeMode,
        scope = scope,
        onSnackbar = { snackbarMessage.value = it },
        onSnackbarAction = { snackbarActions.tryEmit(it) },
        onOpenNowPlaying = { nav.openNowPlaying() }
    )
    val search: SearchCoordinator = SearchCoordinator(
        db = app.db,
        settings = app.settings,
        tracks = playlist.tracks,
        albums = browser.albums,
        artists = browser.artists,
        folders = browser.folders,
        sortField = browser.sortField,
        sortAscending = browser.sortAscending,
        sortTrackList = { list, field, asc -> browser.sortTrackList(list, field, asc) },
        scope = scope
    )
    val aiLab: AiLabCoordinator = AiLabCoordinator(app, app.db, app.settings, app.networkGateway, scope)
    val errorLog: ErrorLogCoordinator = ErrorLogCoordinator(app, scope) { snackbarMessage.value = it }
    val history: HistoryCoordinator = HistoryCoordinator(
        app = app,
        db = app.db,
        tracks = playlist.tracks,
        onStatsDirty = { backup.refreshStats() },
        scope = scope,
        onSnackbar = { snackbarMessage.value = it }
    )
    val recommendations: RecommendationCoordinator = RecommendationCoordinator(
        db = app.db,
        settings = app.settings,
        player = app.player,
        tracks = playlist.tracks,
        historyRefreshNonce = history.historyRefreshNonce,
        personalizationEnabled = settingsState.personalizationEnabled,
        personalizationResetAtMs = settingsState.personalizationResetAtMs,
        splitMultiArtists = browser.splitMultiArtists,
        artistSplitExceptions = browser.artistSplitExceptions,
        scope = scope,
        onSnackbar = { snackbarMessage.value = it }
    )
}
