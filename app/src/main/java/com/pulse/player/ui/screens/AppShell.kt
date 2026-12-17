package com.pulse.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.ErrorDispatcher
import com.pulse.player.ui.components.AudioControlsSheet
import com.pulse.player.ui.components.BatchTagEditorSheet
import com.pulse.player.ui.components.DiagnosticsDialog
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.LocalTrackWaveformPeaks
import com.pulse.player.ui.components.MiniPlayer
import com.pulse.player.ui.components.OutputRouteSheet
import com.pulse.player.ui.components.PlayerLayoutBottomSheet
import com.pulse.player.ui.components.SimilarTracksDialog
import com.pulse.player.ui.components.SortFilterBottomSheet
import com.pulse.player.ui.components.TagEditorSheet
import com.pulse.player.ui.components.WhyThisTrackDialog
import com.pulse.player.ui.theme.AppBackground
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun AppShell(vm: MainViewModel, windowSize: WindowSizeClass) {
    val expandedPlayer by vm.nowPlayingOpen.collectAsStateWithLifecycle()
    val screen by vm.screen.collectAsStateWithLifecycle()
    val activeHomeTab by vm.activeHomeTab.collectAsStateWithLifecycle()
    val homeTabsList by vm.homeTabsList.collectAsStateWithLifecycle()
    val ps by vm.player.state.collectAsStateWithLifecycle()
    val wide = windowSize.widthSizeClass != WindowWidthSizeClass.Compact
    val dock = windowSize.widthSizeClass == WindowWidthSizeClass.Expanded
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val wallpaperPath by vm.wallpaperPath.collectAsStateWithLifecycle()
    val artworkAccent by vm.artworkAccent.collectAsStateWithLifecycle()
    val isCurrentFavorite by vm.isCurrentFavorite.collectAsStateWithLifecycle()
    val excludedFolders by vm.excludedFolders.collectAsStateWithLifecycle()
    val hiddenFavorites by vm.hiddenFavorites.collectAsStateWithLifecycle()
    val recycleBinCount by vm.recycleBinCount.collectAsStateWithLifecycle()
    val miniPlayerPartyMode by vm.miniPlayerPartyMode.collectAsStateWithLifecycle()
    val offlineOnlyMode by vm.offlineOnlyMode.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val diagnosticsOpen by vm.diagnosticsOpen.collectAsStateWithLifecycle()
    val errorLogEntries by vm.errorLogEntries.collectAsStateWithLifecycle()
    val trackWaveform by vm.currentTrackWaveform.collectAsStateWithLifecycle()
    val crashRecords by vm.crashRecords.collectAsStateWithLifecycle()
    val recentErrors by vm.recentErrors.collectAsStateWithLifecycle()
    val pendingRecoveryCrash by vm.pendingRecoveryCrash.collectAsStateWithLifecycle()
    val unresolvedErrorCount = remember(errorLogEntries) {
        errorLogEntries.count { it.status.isUnresolved }
    }
    val fatalErrorCount = remember(errorLogEntries) {
        errorLogEntries.count { it.isFatal && it.status.isUnresolved }
    }
    val navForward by vm.navForward.collectAsStateWithLifecycle()
    val reducedMotion = LocalReducedMotion.current
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(Unit) {
        ErrorDispatcher.events.collect { err ->
            val result = snackbarHostState.showSnackbar(
                message = "${err.title}: ${err.message}",
                actionLabel = if (err.actionable) "Diagnostics" else null,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                vm.openDiagnostics()
            }
        }
    }

    LaunchedEffect(Unit) {
        vm.snackbarActions.collect { ev ->
            val result = snackbarHostState.showSnackbar(
                message = ev.message,
                actionLabel = ev.actionLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                ev.onAction?.invoke()
            }
        }
    }

    val snackbarMsg by vm.snackbarMessage.collectAsStateWithLifecycle()
    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
            vm.clearSnackbarMessage()
        }
    }

    // Sheet states
    val queueOpen by vm.queueOpen.collectAsStateWithLifecycle()
    val sleepOpen by vm.sleepOpen.collectAsStateWithLifecycle()
    val audioControlsOpen by vm.audioControlsOpen.collectAsStateWithLifecycle()
    val sortFilterSheetOpen by vm.sortFilterSheetOpen.collectAsStateWithLifecycle()
    val addToPlaylistTrack by vm.addToPlaylistOpen.collectAsStateWithLifecycle()
    val batchAddToPlaylistIds by vm.batchAddToPlaylistOpen.collectAsStateWithLifecycle()
    val trackMenuTrack by vm.trackMenuTrack.collectAsStateWithLifecycle()
    val createPlaylistOpen by vm.createPlaylistOpen.collectAsStateWithLifecycle()
    val importPreview by vm.importPreview.collectAsStateWithLifecycle()
    val songDetailsTrack by vm.songDetailsTrack.collectAsStateWithLifecycle()
    val tagEditorTrack by vm.tagEditorTrack.collectAsStateWithLifecycle()
    val batchTagTracks by vm.batchTagTracksOpen.collectAsStateWithLifecycle()
    val playerLayoutPickerOpen by vm.playerLayoutPickerOpen.collectAsStateWithLifecycle()
    val drivingModeOpen by vm.drivingModeOpen.collectAsStateWithLifecycle()
    val smartPlaylistBuilderTarget by vm.smartPlaylistBuilderTarget.collectAsStateWithLifecycle()
    val outputRouteSheetOpen by vm.outputRouteSheetOpen.collectAsStateWithLifecycle()
    val onboardingCompleted by vm.onboardingCompleted.collectAsStateWithLifecycle()
    val explainedRecommendation by vm.explainedRecommendation.collectAsStateWithLifecycle()
    val similarTracksSheet by vm.similarTracksSheet.collectAsStateWithLifecycle()

    BackHandler(enabled = drawer.isOpen) {
        scope.launch { drawer.close() }
    }

    val showBottomBar = !wide && screen is Screen.Home
    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    AppBackground(themeMode, wallpaperPath = wallpaperPath) {
        CompositionLocalProvider(LocalTrackWaveformPeaks provides trackWaveform) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val dockNowPlaying = dock && ps.mediaId != null && (screen !is Screen.Detail || maxWidth >= 1120.dp)
            val hasMiniPlayer = ps.mediaId != null && !dockNowPlaying
            val bottomOverlayPadding = 16.dp + (if (showBottomBar || hasMiniPlayer) 0.dp else navBarBottomPadding)

            Row(Modifier.fillMaxSize()) {
                if (wide) {
                    PulseRail(screen, vm::go)
                }

                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        CompositionLocalProvider(LocalBottomOverlayPadding provides bottomOverlayPadding) {
                            ModalNavigationDrawer(
                                drawerContent = {
                                    PulseDrawer(
                                        currentScreen = screen,
                                        activeHomeTab = activeHomeTab,
                                        themeMode = themeMode,
                                        sleepRemainingMs = ps.sleepRemainingMs,
                                        excludedFolderCount = excludedFolders.size,
                                        hiddenFavoriteCount = hiddenFavorites.size,
                                        recycleBinCount = recycleBinCount,
                                        crashCount = fatalErrorCount,
                                        errorCount = unresolvedErrorCount,
                                        offlineOnlyMode = offlineOnlyMode,
                                        onThemeMode = vm::setThemeMode,
                                        onSelectHomeTab = { tab ->
                                            vm.selectHomeTab(tab)
                                            vm.go(Screen.Home)
                                        },
                                        onNavigate = vm::go,
                                        onSleepTimer = vm::openSleepSheet,
                                        onAudioControls = vm::openAudioControls,
                                        onDiagnostics = vm::openDiagnostics
                                    ) { scope.launch { drawer.close() } }
                                },
                                drawerState = drawer,
                                gesturesEnabled = !wide && (drawer.isOpen || (screen is Screen.Home && activeHomeTab.equals(homeTabsList.firstOrNull() ?: "For you", ignoreCase = true)))
                            ) {
                                AnimatedContent(
                                    targetState = screen,
                                    transitionSpec = {
                                        if (reducedMotion) {
                                            fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                                        } else if (navForward) {
                                            (fadeIn(tween(240, easing = FastOutSlowInEasing)) + slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 6 })
                                                .togetherWith(fadeOut(tween(190, easing = FastOutSlowInEasing)) + slideOutHorizontally(tween(190, easing = FastOutSlowInEasing)) { -it / 12 })
                                        } else {
                                            (fadeIn(tween(240, easing = FastOutSlowInEasing)) + slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 6 })
                                                .togetherWith(fadeOut(tween(190, easing = FastOutSlowInEasing)) + slideOutHorizontally(tween(190, easing = FastOutSlowInEasing)) { it / 12 })
                                        }
                                    },
                                    label = "screen"
                                ) { s ->
                                    when (s) {
                                        Screen.Home -> HomeTabsScreen(
                                            vm = vm,
                                            onMenu = { scope.launch { drawer.open() } },
                                            showMenu = !wide
                                        )
                                        Screen.Settings -> SettingsScreen(vm)
                                        Screen.Equalizer -> EqualizerScreen(vm)
                                        Screen.Recap -> RecapScreen(vm)
                                        Screen.SkinTheme -> SkinThemeScreen(vm)
                                        Screen.PlayerTheme -> PlayerCustomizeScreen(vm)
                                        Screen.Backup -> BackupScreen(vm)
                                        Screen.Search -> SearchScreen(vm)
                                        Screen.Duplicates -> DuplicatesScreen(vm)
                                        Screen.ExcludedFolders -> ExcludedFoldersScreen(vm)
                                        Screen.RecycleBin -> RecycleBinScreen(vm)
                                        Screen.ErrorLog -> ErrorLogScreen(vm)
                                        Screen.ListeningHistory -> ListeningHistoryScreen(vm)
                                        Screen.Transcribe -> TranscribeScreen(vm)
                                        Screen.GenerateMusic -> GenerateMusicScreen(vm)
                                        Screen.Customize -> PlayerCustomizeScreen(vm)
                                        is Screen.Detail -> {
                                            if (dock) {
                                                Row(Modifier.fillMaxSize()) {
                                                    Box(Modifier.weight(0.92f).fillMaxHeight()) {
                                                        HomeTabsScreen(
                                                            vm = vm,
                                                            onMenu = { scope.launch { drawer.open() } },
                                                            showMenu = false
                                                        )
                                                    }
                                                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                                    DetailScreen(
                                                        vm = vm,
                                                        detail = s,
                                                        modifier = Modifier
                                                            .weight(1.08f)
                                                            .fillMaxHeight()
                                                    )
                                                }
                                            } else {
                                                DetailScreen(vm, s)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .then(if (showBottomBar || hasMiniPlayer) Modifier else Modifier.navigationBarsPadding())
                                .padding(bottom = 12.dp)
                        ) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                actionColor = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = hasMiniPlayer,
                        enter = if (reducedMotion) fadeIn(tween(100)) else expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180, easing = FastOutSlowInEasing)),
                        exit = if (reducedMotion) fadeOut(tween(100)) else shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(160, easing = FastOutSlowInEasing))
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (showBottomBar) Modifier else Modifier.navigationBarsPadding())
                            ) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                MiniPlayer(
                                    s = ps,
                                    pos = vm.player.position,
                                    onToggle = vm.player::togglePlay,
                                    onNext = vm.player::next,
                                    onPrevious = vm.player::previous,
                                    onQueue = { vm.openQueue() },
                                    onExpand = { vm.openNowPlaying() },
                                    artworkAccent = artworkAccent,
                                    isFavorite = isCurrentFavorite,
                                    onToggleFavorite = vm::toggleFavoriteCurrent,
                                    partyMode = miniPlayerPartyMode,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }

                    if (showBottomBar) {
                        PulseBottomBar(
                            tabs = homeTabsList,
                            activeTab = activeHomeTab,
                            showTopDivider = !hasMiniPlayer,
                            onSelectTab = vm::selectHomeTab
                        )
                    }
                }

                if (dockNowPlaying) {
                    NowPlayingPanel(
                        vm = vm,
                        modifier = Modifier
                            .widthIn(min = 320.dp, max = 420.dp)
                            .fillMaxHeight()
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = expandedPlayer && !drivingModeOpen && (!dock || screen is Screen.Detail),
            enter = if (reducedMotion) fadeIn(tween(120)) else slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(240, easing = FastOutSlowInEasing)),
            exit = if (reducedMotion) fadeOut(tween(100)) else slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(180, easing = FastOutSlowInEasing))
        ) {
            NowPlayingScreen(vm)
        }

        AnimatedVisibility(
            visible = drivingModeOpen,
            enter = if (reducedMotion) fadeIn(tween(120)) else slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(200, easing = FastOutSlowInEasing)),
            exit = if (reducedMotion) fadeOut(tween(100)) else slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it / 6 } + fadeOut(tween(180, easing = FastOutSlowInEasing))
        ) {
            DrivingModeOverlay(vm)
        }

        // Active Bottom Sheets and Dialogs
        if (queueOpen) {
            QueueSheet(vm)
        }
        if (sleepOpen) {
            SleepSheet(vm)
        }
        if (audioControlsOpen) {
            AudioControlsSheet(vm)
        }
        if (sortFilterSheetOpen) {
            SortFilterBottomSheet(vm)
        }
        addToPlaylistTrack?.let { track ->
            AddToPlaylistSheet(vm, track)
        }
        batchAddToPlaylistIds?.let { ids ->
            BatchAddToPlaylistSheet(vm, ids)
        }
        trackMenuTrack?.let { track ->
            TrackMenuSheet(vm, track)
        }
        if (createPlaylistOpen) {
            CreatePlaylistDialog(vm)
        }
        importPreview?.let { preview ->
            ImportPreviewDialog(vm, preview)
        }
        songDetailsTrack?.let { track ->
            SongDetailsDialog(track) { vm.songDetailsTrack.value = null }
        }
        tagEditorTrack?.let { track ->
            TagEditorSheet(
                track = track,
                vm = vm,
                onDismiss = vm::closeTagEditor
            )
        }
        batchTagTracks?.let { targets ->
            BatchTagEditorSheet(
                tracks = targets,
                vm = vm,
                onDismiss = vm::closeBatchTagEditor
            )
        }
        if (playerLayoutPickerOpen) {
            PlayerLayoutBottomSheet(vm)
        }
        smartPlaylistBuilderTarget?.let { target ->
            SmartPlaylistBuilderSheet(vm = vm, target = target)
        }
        if (outputRouteSheetOpen) {
            OutputRouteSheet(vm)
        }
        if (diagnosticsOpen) {
            DiagnosticsDialog(vm = vm, onDismiss = vm::closeDiagnostics)
        }
        if (onboardingCompleted == true) {
            pendingRecoveryCrash?.let { crash ->
                CrashRecoveryAlertDialog(
                    crash = crash,
                    onOpenCrashLogs = vm::openCrashLogs,
                    onCopyReport = {
                        clipboard.setText(AnnotatedString(vm.formatCrashReport(crash)))
                        vm.snackbarMessage.value = "Crash report copied"
                        vm.dismissCrashRecovery()
                    },
                    onDismiss = vm::dismissCrashRecovery
                )
            }
        }
        if (onboardingCompleted == false) {
            OnboardingOverlay(vm)
        }
        explainedRecommendation?.let { item ->
            WhyThisTrackDialog(
                item = item,
                onPlay = {
                    vm.playRecommendationQueue(listOf(item), 0, item.category.label)
                    vm.dismissRecommendationExplanation()
                },
                onSimilar = {
                    vm.dismissRecommendationExplanation()
                    vm.inspectSimilarTracks(item.track)
                },
                onDismiss = vm::dismissRecommendationExplanation
            )
        }
        similarTracksSheet?.let { (seed, similarList) ->
            SimilarTracksDialog(
                seed = seed,
                items = similarList,
                onPlayAll = {
                    vm.playRecommendationQueue(similarList, 0, "Similar to ${seed.title}")
                    vm.dismissSimilarTracksSheet()
                },
                onPlayItem = { idx ->
                    vm.playRecommendationQueue(similarList, idx, "Similar to ${seed.title}")
                    vm.dismissSimilarTracksSheet()
                },
                onExplain = { rec -> vm.explainRecommendation(rec) },
                onDismiss = vm::dismissSimilarTracksSheet
            )
        }
        }
    }
}
