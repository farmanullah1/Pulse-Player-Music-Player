package com.pulse.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.PowerManager
import android.view.WindowManager
import android.graphics.Color as AndroidColor
import java.util.Calendar
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.pulse.player.data.settings.ThemeMode
import com.pulse.player.data.settings.ThemeScheduleEvaluator
import com.pulse.player.ui.screens.AppShell
import com.pulse.player.ui.theme.Pulse
import com.pulse.player.ui.theme.PulseTheme
import com.pulse.player.ui.theme.Skins
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.pulse.player.data.scan.audioPermission
import com.pulse.player.system.LauncherShortcutHelper
import com.pulse.player.system.LauncherShortcutIntentParser
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    private val firstRunPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val audioPerm = audioPermission()
        val audioGranted = results[audioPerm] == true
        vm.setAudioPermissionDenied(!audioGranted)
        if (audioGranted) {
            lifecycleScope.launch {
                val hasCached = withContext(Dispatchers.IO) {
                    vm.settings.lastGoodScanAt() != null && vm.db.tracks().availableCountOnce() > 0
                }
                if (!hasCached) vm.scan()
            }
        }
        lifecycleScope.launch {
            vm.settings.setAudioPermissionAsked(true)
        }
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleIntent(intent)

        setContent {
            val windowSize = calculateWindowSizeClass(this)
            val themeMode by vm.themeMode.collectAsStateWithLifecycle()
            val skinId by vm.skinId.collectAsStateWithLifecycle()
            val reducedMotion by vm.reducedMotion.collectAsStateWithLifecycle()
            val colorSource by vm.colorSource.collectAsStateWithLifecycle()
            val seedColor by vm.seedColor.collectAsStateWithLifecycle()
            val cornerRadius by vm.cornerRadiusDp.collectAsStateWithLifecycle()
            val artworkAccent by vm.artworkAccent.collectAsStateWithLifecycle()
            val fontStyle by vm.fontStyle.collectAsStateWithLifecycle()
            val listDensity by vm.listDensity.collectAsStateWithLifecycle()
            val albumGridColumns by vm.albumGridColumns.collectAsStateWithLifecycle()
            val animationIntensity by vm.animationIntensity.collectAsStateWithLifecycle()
            val glassBorderStyle by vm.glassBorderStyle.collectAsStateWithLifecycle()
            val filmGrainEnabled by vm.filmGrainEnabled.collectAsStateWithLifecycle()
            val hapticStrength by vm.hapticStrength.collectAsStateWithLifecycle()
            val seekStepSeconds by vm.seekStepSeconds.collectAsStateWithLifecycle()
            val doubleTapSeekEnabled by vm.doubleTapSeekEnabled.collectAsStateWithLifecycle()
            val cardSurfaceStyle by vm.cardSurfaceStyle.collectAsStateWithLifecycle()
            val trackRowDensity by vm.trackRowDensity.collectAsStateWithLifecycle()
            val showRowAlbum by vm.showRowAlbum.collectAsStateWithLifecycle()
            val showRowDuration by vm.showRowDuration.collectAsStateWithLifecycle()
            val showRowCodecBadge by vm.showRowCodecBadge.collectAsStateWithLifecycle()
            val showRowArtwork by vm.showRowArtwork.collectAsStateWithLifecycle()
            val showRowFavorite by vm.showRowFavorite.collectAsStateWithLifecycle()
            val npArtworkShape by vm.npArtworkShape.collectAsStateWithLifecycle()
            val npPlayButtonShape by vm.npPlayButtonShape.collectAsStateWithLifecycle()
            val npBackgroundStyle by vm.npBackgroundStyle.collectAsStateWithLifecycle()
            val animationSpeedPreset by vm.animationSpeedPreset.collectAsStateWithLifecycle()
            val navTransitionStyle by vm.navTransitionStyle.collectAsStateWithLifecycle()
            val heroGreetingName by vm.heroGreetingName.collectAsStateWithLifecycle()
            val colorEngineConfig by vm.colorEngineConfig.collectAsStateWithLifecycle()
            val themeScheduleConfig by vm.themeScheduleConfig.collectAsStateWithLifecycle()
            val chromeConfig by vm.chromeConfig.collectAsStateWithLifecycle()
            val screenLayoutConfig by vm.screenLayoutConfig.collectAsStateWithLifecycle()
            val typographyComfortConfig by vm.typographyComfortConfig.collectAsStateWithLifecycle()
            val nowPlayingOpen by vm.nowPlayingOpen.collectAsStateWithLifecycle()
            var currentHour by remember { mutableStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
            LaunchedEffect(themeScheduleConfig.enabled) {
                if (themeScheduleConfig.enabled) {
                    while (true) {
                        currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                        delay(60_000L)
                    }
                }
            }
            val effectiveThemeMode = remember(themeMode, themeScheduleConfig, currentHour) {
                ThemeScheduleEvaluator.resolveEffectiveMode(themeMode, themeScheduleConfig, currentHour)
            }
            DisposableEffect(nowPlayingOpen, typographyComfortConfig.keepScreenOnNowPlaying) {
                if (nowPlayingOpen && typographyComfortConfig.keepScreenOnNowPlaying) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
            val trackRowConfig = remember(
                trackRowDensity,
                showRowAlbum,
                showRowDuration,
                showRowCodecBadge,
                showRowArtwork,
                showRowFavorite
            ) {
                com.pulse.player.data.settings.TrackRowConfig(
                    density = trackRowDensity,
                    showAlbum = showRowAlbum,
                    showDuration = showRowDuration,
                    showCodecBadge = showRowCodecBadge,
                    showArtwork = showRowArtwork,
                    showFavorite = showRowFavorite
                )
            }
            val nowPlayingStyleConfig = remember(npArtworkShape, npPlayButtonShape, npBackgroundStyle) {
                com.pulse.player.data.settings.NowPlayingStyleConfig(
                    artworkShape = npArtworkShape,
                    playButtonShape = npPlayButtonShape,
                    backgroundStyle = npBackgroundStyle
                )
            }
            val powerManager = remember { getSystemService(PowerManager::class.java) }
            var powerSaveMode by remember { mutableStateOf(powerManager?.isPowerSaveMode == true) }
            DisposableEffect(powerManager) {
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context?, intent: Intent?) {
                        powerSaveMode = powerManager?.isPowerSaveMode == true
                    }
                }
                ContextCompat.registerReceiver(
                    this@MainActivity,
                    receiver,
                    IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                onDispose {
                    runCatching { unregisterReceiver(receiver) }
                }
            }
            val activeSkin = Skins.firstOrNull { it.id == skinId } ?: Skins[0]

            val systemDark = isSystemInDarkTheme()
            val isDark = when (effectiveThemeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT  -> false
                else             -> true
            }

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
            }

            PulseTheme(
                mode = effectiveThemeMode,
                skin = activeSkin,
                reducedMotion = reducedMotion,
                accent = Pulse.StudioAmber,
                colorSource = colorSource,
                seedColor = seedColor,
                artworkAccent = artworkAccent,
                cornerRadiusDp = cornerRadius,
                fontStyle = fontStyle,
                listDensity = listDensity,
                albumGridColumns = albumGridColumns,
                animationIntensity = animationIntensity,
                powerSaveMode = powerSaveMode,
                glassBorderStyle = glassBorderStyle,
                filmGrainEnabled = filmGrainEnabled,
                hapticStrength = hapticStrength,
                seekStepSeconds = seekStepSeconds,
                doubleTapSeekEnabled = doubleTapSeekEnabled,
                cardSurfaceStyle = cardSurfaceStyle,
                trackRowConfig = trackRowConfig,
                nowPlayingStyle = nowPlayingStyleConfig,
                motionScale = animationSpeedPreset.scale,
                transitionStyle = navTransitionStyle,
                heroGreetingName = heroGreetingName,
                colorEngine = colorEngineConfig,
                chromeConfig = chromeConfig,
                screenLayoutConfig = screenLayoutConfig,
                typographyComfort = typographyComfortConfig
            ) {
                AppShell(vm = vm, windowSize = windowSize, effectiveThemeMode = effectiveThemeMode)
            }
        }

        requestFirstRunPermissions()
        lifecycleScope.launch(Dispatchers.IO) {
            delay(500L)
            runCatching {
                val hasQueue = vm.settings.queue.first().first.isNotEmpty()
                LauncherShortcutHelper.publishDynamicShortcuts(
                    ctx = applicationContext,
                    trackCount = vm.tracks.value.size,
                    favoriteCount = vm.favoriteCount.value,
                    hasSavedQueue = hasQueue
                )
            }
        }
    }

    private fun requestFirstRunPermissions() {
        lifecycleScope.launch {
            val audioPerm = audioPermission()
            val hasAudio = ContextCompat.checkSelfPermission(this@MainActivity, audioPerm) == PackageManager.PERMISSION_GRANTED

            if (hasAudio) {
                vm.setAudioPermissionDenied(false)
                vm.settings.setAudioPermissionAsked(true)
                val hasCachedLibrary = withContext(Dispatchers.IO) {
                    vm.settings.lastGoodScanAt() != null && vm.db.tracks().availableCountOnce() > 0
                }
                if (!hasCachedLibrary) {
                    vm.scan()
                }
                return@launch
            }

            // Let first-launch onboarding wizard guide the user through audio permission rationale
            if (!vm.settings.onboardingCompletedNow()) {
                return@launch
            }

            // Just-in-time: request only the minimum audio permission needed to build the library.
            firstRunPermissionLauncher.launch(arrayOf(audioPerm))
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val shortcut = LauncherShortcutIntentParser.parseAction(intent.action)
        if (shortcut != null) {
            vm.handleShortcutAction(shortcut)
            setIntent(null)
            return
        }
        if (intent.action == Intent.ACTION_VIEW && intent.data != null) {
            intent.data?.let { vm.playExternal(it) }
            setIntent(null)
        } else if (intent.action == "pulse.PLAY_TRACK") {
            intent.getStringExtra("id")?.let { vm.playTrackById(it) }
            setIntent(null)
        } else if (intent.action == "pulse.OPEN_NOW_PLAYING" || intent.getBooleanExtra("open_now_playing", false)) {
            vm.openNowPlaying()
            setIntent(null)
        }
    }

    override fun onStart() {
        super.onStart()
        vm.player.attach()
        vm.player.setUiVisible(true)
    }

    override fun onStop() {
        vm.player.setUiVisible(false)
        super.onStop()
    }

    override fun onPause() {
        super.onPause()
        vm.player.snapshot()?.let { (ids, idx, pos) ->
            lifecycleScope.launch(Dispatchers.IO) {
                runCatching { vm.settings.saveQueue(ids, idx, pos) }
            }
        }
    }
}
