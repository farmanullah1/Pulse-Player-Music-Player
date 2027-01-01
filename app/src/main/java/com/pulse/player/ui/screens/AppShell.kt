package com.pulse.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.ErrorDispatcher
import com.pulse.player.data.settings.NavTransitionStyle
import com.pulse.player.playback.AmbientSoundEngine
import com.pulse.player.playback.ShakeShuffleController
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.LocalTrackWaveformPeaks
import com.pulse.player.ui.components.MiniPlayer
import com.pulse.player.ui.theme.AppBackground
import com.pulse.player.ui.theme.LocalMotionScale
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.LocalTransitionStyle
import com.pulse.player.ui.theme.WithScreenAccent
import com.pulse.player.ui.viewmodel.MainViewModel
import com.pulse.player.ui.widget.WidgetStateStore
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun AppShell(
    vm: MainViewModel,
    windowSize: WindowSizeClass,
    effectiveThemeMode: com.pulse.player.data.settings.ThemeMode? = null
) {
    val expandedPlayer by vm.nowPlayingOpen.collectAsStateWithLifecycle()
    val screen by vm.screen.collectAsStateWithLifecycle()
    val activeHomeTab by vm.activeHomeTab.collectAsStateWithLifecycle()
    val homeTabsList by vm.homeTabsList.collectAsStateWithLifecycle()
    val ps by vm.player.state.collectAsStateWithLifecycle()
    val wide = windowSize.widthSizeClass != WindowWidthSizeClass.Compact
    val dock = windowSize.widthSizeClass == WindowWidthSizeClass.Expanded
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val rawThemeMode by vm.themeMode.collectAsStateWithLifecycle()
    val themeScheduleConfig by vm.themeScheduleConfig.collectAsStateWithLifecycle()
    val themeMode = effectiveThemeMode ?: remember(rawThemeMode, themeScheduleConfig) {
        com.pulse.player.data.settings.ThemeScheduleEvaluator.resolveEffectiveMode(
            rawThemeMode,
            themeScheduleConfig,
            java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        )
    }
    val skinId by vm.skinId.collectAsStateWithLifecycle()
    val wallpaperPath by vm.wallpaperPath.collectAsStateWithLifecycle()
    val frostedBlurIntensity by vm.frostedBlurIntensity.collectAsStateWithLifecycle()
    val frostedTintAlpha by vm.frostedTintAlpha.collectAsStateWithLifecycle()
    val frostedGlobalChrome by vm.frostedGlobalChrome.collectAsStateWithLifecycle()
    val artworkAccent by vm.artworkAccent.collectAsStateWithLifecycle()
    val artworkPalette by vm.artworkPalette.collectAsStateWithLifecycle()
    val isCurrentFavorite by vm.isCurrentFavorite.collectAsStateWithLifecycle()
    val trackRatings by vm.trackRatings.collectAsStateWithLifecycle()
    val excludedFolders by vm.excludedFolders.collectAsStateWithLifecycle()
    val hiddenFavorites by vm.hiddenFavorites.collectAsStateWithLifecycle()
    val recycleBinCount by vm.recycleBinCount.collectAsStateWithLifecycle()
    val miniPlayerPartyMode by vm.miniPlayerPartyMode.collectAsStateWithLifecycle()
    val miniPlayerStyle by vm.miniPlayerStyle.collectAsStateWithLifecycle()
    val miniPlayerProgressPos by vm.miniPlayerProgressPos.collectAsStateWithLifecycle()
    val miniPlayerExtraAction by vm.miniPlayerExtraAction.collectAsStateWithLifecycle()
    val miniPlayerArtworkSpin by vm.miniPlayerArtworkSpin.collectAsStateWithLifecycle()
    val bottomNavLabelMode by vm.bottomNavLabelMode.collectAsStateWithLifecycle()
    val offlineOnlyMode by vm.offlineOnlyMode.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val errorCounts by vm.unresolvedErrorCounts.collectAsStateWithLifecycle()
    val (unresolvedErrorCount, fatalErrorCount) = errorCounts
    val trackWaveform by vm.currentTrackWaveform.collectAsStateWithLifecycle()
    val navForward by vm.navForward.collectAsStateWithLifecycle()
    val guessSongOpen by vm.guessSongOpen.collectAsStateWithLifecycle()
    val reducedMotion = LocalReducedMotion.current
    val motionScale = LocalMotionScale.current
    val transitionStyle = LocalTransitionStyle.current
    val defaultStartTab by vm.defaultStartTab.collectAsStateWithLifecycle()
    val shakeSensitivity by vm.shakeToShuffleSensitivity.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val appCtx = LocalContext.current
    val shellHaptics = LocalHapticFeedback.current
    var appliedInitialStartTab by remember { mutableStateOf(false) }

    LaunchedEffect(defaultStartTab, homeTabsList) {
        if (!appliedInitialStartTab && defaultStartTab.isNotBlank()) {
            appliedInitialStartTab = true
            vm.selectHomeTab(defaultStartTab)
        }
    }

    val shakeController = remember(appCtx) {
        ShakeShuffleController(appCtx) {
            shellHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            if (vm.player.queue.value.size > 1) {
                vm.shuffleUpcomingQueue()
                vm.snackbarMessage.value = "Shuffled queue on shake"
            } else {
                vm.shuffleAll()
                vm.snackbarMessage.value = "Shuffled library on shake"
            }
        }
    }
    DisposableEffect(lifecycleOwner, shakeController, shakeSensitivity) {
        val observer = LifecycleEventObserver { _, event ->
            val fg = event == Lifecycle.Event.ON_RESUME || event == Lifecycle.Event.ON_START
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                shakeController.updateRegistration(false)
            } else if (fg) {
                shakeController.setSensitivity(shakeSensitivity, true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        val currentlyFg = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        shakeController.setSensitivity(shakeSensitivity, currentlyFg)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            shakeController.release()
        }
    }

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

    val drivingModeOpen by vm.drivingModeOpen.collectAsStateWithLifecycle()
    val bedsideVisualizerOpen by vm.bedsideVisualizerOpen.collectAsStateWithLifecycle()

    LaunchedEffect(ps.isPlaying) {
        AmbientSoundEngine.setMusicPlaying(ps.isPlaying)
    }

    BackHandler(enabled = drawer.isOpen) {
        scope.launch { drawer.close() }
    }

    val showBottomBar = !wide && screen is Screen.Home
    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val frostedActive = (skinId == "frosted_glass" || wallpaperPath == "preset:dynamic_blur") && themeMode != com.pulse.player.data.settings.ThemeMode.AMOLED
    val frostedStyle = remember(frostedBlurIntensity, frostedTintAlpha, frostedGlobalChrome, frostedActive) {
        com.pulse.player.ui.theme.FrostedGlassStyle.clamped(
            blurIntensity = frostedBlurIntensity,
            tintAlpha = frostedTintAlpha,
            globalChrome = frostedGlobalChrome,
            active = frostedActive
        )
    }

    val widgetCtx = LocalContext.current
    val widgetCornerRadius by vm.cornerRadiusDp.collectAsStateWithLifecycle()
    val widgetPrimary = MaterialTheme.colorScheme.primary
    val widgetOnPrimary = MaterialTheme.colorScheme.onPrimary
    val widgetPrimaryContainer = MaterialTheme.colorScheme.primaryContainer
    val widgetOnPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val widgetSurface = MaterialTheme.colorScheme.surfaceContainerHigh
    val widgetOnSurface = MaterialTheme.colorScheme.onSurface
    val widgetOnSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val widgetTrackBg = MaterialTheme.colorScheme.surfaceVariant
    LaunchedEffect(
        widgetPrimary,
        widgetOnPrimary,
        widgetPrimaryContainer,
        widgetOnPrimaryContainer,
        widgetSurface,
        widgetOnSurface,
        widgetOnSurfaceVariant,
        widgetTrackBg,
        widgetCornerRadius,
        skinId,
        themeMode
    ) {
        WidgetStateStore.writeWidgetThemeColors(
            ctx = widgetCtx,
            primaryArgb = widgetPrimary.toArgb(),
            surfaceArgb = widgetSurface.toArgb(),
            onSurfaceArgb = widgetOnSurface.toArgb(),
            onSurfaceVariantArgb = widgetOnSurfaceVariant.toArgb(),
            trackBgArgb = widgetTrackBg.toArgb(),
            scope = scope,
            onPrimaryArgb = widgetOnPrimary.toArgb(),
            primaryContainerArgb = widgetPrimaryContainer.toArgb(),
            onPrimaryContainerArgb = widgetOnPrimaryContainer.toArgb(),
            cornerRadiusDp = widgetCornerRadius
        )
    }

    CompositionLocalProvider(
        com.pulse.player.ui.theme.LocalArtworkPalette provides artworkPalette,
        com.pulse.player.ui.theme.LocalArtworkUri provides ps.artworkUri,
        com.pulse.player.ui.theme.LocalFrostedStyle provides frostedStyle
    ) {
    AppBackground(themeMode, wallpaperPath = wallpaperPath) {
        CompositionLocalProvider(LocalTrackWaveformPeaks provides trackWaveform) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val dockNowPlaying = dock && ps.mediaId != null && (screen !is Screen.Detail || maxWidth >= 960.dp)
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
                                        val enterMs = (240f * motionScale).roundToInt().coerceAtLeast(0)
                                        val exitMs = (190f * motionScale).roundToInt().coerceAtLeast(0)
                                        when {
                                            reducedMotion || motionScale <= 0f || transitionStyle == NavTransitionStyle.NONE ->
                                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                            transitionStyle == NavTransitionStyle.FADE ->
                                                fadeIn(tween(enterMs, easing = FastOutSlowInEasing)) togetherWith
                                                    fadeOut(tween(exitMs, easing = FastOutSlowInEasing))
                                            transitionStyle == NavTransitionStyle.ZOOM ->
                                                (fadeIn(tween(enterMs, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.94f, animationSpec = tween(enterMs)))
                                                    .togetherWith(fadeOut(tween(exitMs, easing = FastOutSlowInEasing)) + scaleOut(targetScale = 1.03f, animationSpec = tween(exitMs)))
                                            navForward ->
                                                (fadeIn(tween(enterMs, easing = FastOutSlowInEasing)) + slideInHorizontally(tween(enterMs, easing = FastOutSlowInEasing)) { it / 6 })
                                                    .togetherWith(fadeOut(tween(exitMs, easing = FastOutSlowInEasing)) + slideOutHorizontally(tween(exitMs, easing = FastOutSlowInEasing)) { -it / 12 })
                                            else ->
                                                (fadeIn(tween(enterMs, easing = FastOutSlowInEasing)) + slideInHorizontally(tween(enterMs, easing = FastOutSlowInEasing)) { -it / 6 })
                                                    .togetherWith(fadeOut(tween(exitMs, easing = FastOutSlowInEasing)) + slideOutHorizontally(tween(exitMs, easing = FastOutSlowInEasing)) { it / 12 })
                                        }
                                    },
                                    label = "screen"
                                ) { s ->
                                    when (s) {
                                        Screen.Home -> WithScreenAccent(if (activeHomeTab.equals("For you", ignoreCase = true)) "home" else "library") {
                                            HomeTabsScreen(
                                                vm = vm,
                                                onMenu = { scope.launch { drawer.open() } },
                                                showMenu = !wide
                                            )
                                        }
                                        Screen.Settings -> WithScreenAccent("settings") { SettingsScreen(vm) }
                                        Screen.Equalizer -> WithScreenAccent("player") { EqualizerScreen(vm) }
                                        Screen.Recap -> RecapScreen(vm)
                                        Screen.SkinTheme -> WithScreenAccent("settings") { SkinThemeScreen(vm) }
                                        Screen.PlayerTheme -> WithScreenAccent("player") { PlayerCustomizeScreen(vm) }
                                        Screen.Backup -> BackupScreen(vm)
                                        Screen.Search -> SearchScreen(vm)
                                        Screen.Duplicates -> DuplicatesScreen(vm)
                                        Screen.ExcludedFolders -> ExcludedFoldersScreen(vm)
                                        Screen.RecycleBin -> RecycleBinScreen(vm)
                                        Screen.ErrorLog -> ErrorLogScreen(vm)
                                        Screen.ListeningHistory -> ListeningHistoryScreen(vm)
                                        Screen.GenresAndMetadata -> GenresAndMetadataScreen(vm)
                                        Screen.Transcribe -> TranscribeScreen(vm)
                                        Screen.GenerateMusic -> GenerateMusicScreen(vm)
                                        Screen.Customize -> WithScreenAccent("player") { PlayerCustomizeScreen(vm) }
                                        Screen.PersonalizationHub -> WithScreenAccent("settings") { PersonalizationHubScreen(vm) }
                                        is Screen.Detail -> WithScreenAccent("library") {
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
                        val glassChrome = frostedStyle.chromeGlassEnabled
                        Surface(
                            color = if (glassChrome) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (showBottomBar) Modifier else Modifier.navigationBarsPadding())
                            ) {
                                if (!glassChrome) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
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
                                    rating = ps.mediaId?.let { trackRatings[it] } ?: 0,
                                    onToggleFavorite = vm::toggleFavoriteCurrent,
                                    partyMode = miniPlayerPartyMode,
                                    style = miniPlayerStyle,
                                    progressPos = miniPlayerProgressPos,
                                    extraAction = miniPlayerExtraAction,
                                    artworkSpin = miniPlayerArtworkSpin,
                                    modifier = Modifier.padding(
                                        vertical = if (miniPlayerStyle == com.pulse.player.data.settings.MiniPlayerStyle.DOCKED_BAR) 0.dp else 8.dp
                                    )
                                )
                            }
                        }
                    }

                    if (showBottomBar) {
                        PulseBottomBar(
                            tabs = homeTabsList,
                            activeTab = activeHomeTab,
                            showTopDivider = !hasMiniPlayer,
                            labelMode = bottomNavLabelMode,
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
            WithScreenAccent("player") { NowPlayingScreen(vm) }
        }

        AnimatedVisibility(
            visible = drivingModeOpen,
            enter = if (reducedMotion) fadeIn(tween(120)) else slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(200, easing = FastOutSlowInEasing)),
            exit = if (reducedMotion) fadeOut(tween(100)) else slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it / 6 } + fadeOut(tween(180, easing = FastOutSlowInEasing))
        ) {
            DrivingModeOverlay(vm)
        }

        AnimatedVisibility(
            visible = bedsideVisualizerOpen,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(220))
        ) {
            BedsideVisualizerOverlay(vm)
        }

        AnimatedVisibility(
            visible = guessSongOpen,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            GuessTheSongOverlay(
                vm = vm,
                onDismiss = vm::closeGuessSong
            )
        }

        // Active Bottom Sheets and Dialogs
        AppShellOverlays(vm)
        }
    }
    }
}
