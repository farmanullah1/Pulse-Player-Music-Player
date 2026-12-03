package com.pulse.player.playback

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.pulse.player.BuildConfig
import com.pulse.player.MainActivity
import com.pulse.player.R
import com.pulse.player.data.settings.SettingsStore
import com.pulse.player.system.LauncherShortcutIntentParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil

@SuppressLint("StartActivityAndCollapseDeprecated")
internal fun TileService.launchPulseShortcut(action: String, requestCode: Int) {
    val launchIntent = Intent(this, MainActivity::class.java).apply {
        this.action = action
        addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        )
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val pi = PendingIntent.getActivity(
            this,
            requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        startActivityAndCollapse(pi)
    } else {
        @Suppress("DEPRECATION")
        startActivityAndCollapse(launchIntent)
    }
}

/**
 * Quick Settings tile for the Sleep Timer: displays active remaining time and
 * cycles presets (15m -> 30m -> 60m -> Off) when playback is attached, or opens
 * the Sleep Timer sheet when the player engine is idle.
 */
@OptIn(UnstableApi::class)
class SleepTimerTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        if (PlaybackEngine.isAttached() && PlaybackEngine.exo != null) {
            val state = PlaybackEngine.sleepEvents.value
            when {
                state.endOfTrack || state.remainingMs <= 0L -> PlaybackEngine.startSleep(15)
                state.remainingMs <= 15 * 60_000L + 30_000L -> PlaybackEngine.startSleep(30)
                state.remainingMs <= 30 * 60_000L + 30_000L -> PlaybackEngine.startSleep(60)
                else -> PlaybackEngine.cancelSleep()
            }
            refreshTile()
        } else {
            launchPulseShortcut(LauncherShortcutIntentParser.ACTION_OPEN_SLEEP_TIMER, 3002)
        }
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val state = PlaybackEngine.sleepEvents.value
        val active = state.endOfTrack || state.remainingMs > 0L
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.tile_sleep_timer)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                state.endOfTrack -> "End of track"
                state.remainingMs > 0L -> "${ceil(state.remainingMs / 60_000.0).toInt().coerceAtLeast(1)}m left"
                else -> "Off"
            }
        }
        tile.icon = Icon.createWithResource(this, R.drawable.ic_notification)
        tile.updateTile()
    }
}

/**
 * Quick Settings tile that surfaces active EQ state and jumps straight into the Equalizer.
 */
class EqualizerTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        val status = AudioFx.status.value
        val enabled = AudioFx.isMasterEnabled
        tile.state = if (enabled && status.eqSupported) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.tile_equalizer)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                enabled && status.eqSupported -> "Active"
                status.eqSupported -> "Ready"
                else -> "Open DSP"
            }
        }
        tile.icon = Icon.createWithResource(this, R.drawable.ic_notification)
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        launchPulseShortcut(LauncherShortcutIntentParser.ACTION_OPEN_EQUALIZER, 3003)
    }
}

/**
 * Quick Settings tile that launches shuffled Favourites playback directly from the shade.
 */
class FavoritesTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        tile.state = Tile.STATE_INACTIVE
        tile.label = getString(R.string.tile_favorites)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = "Shuffle favourites"
        }
        tile.icon = Icon.createWithResource(this, R.drawable.ic_w_fav_filled)
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        launchPulseShortcut(LauncherShortcutIntentParser.ACTION_SHUFFLE_FAVORITES, 3004)
    }
}

/**
 * Quick Settings tile that opens Today's Listening & Streak Recap directly.
 */
class TodayRecapTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        tile.state = Tile.STATE_INACTIVE
        tile.label = getString(R.string.tile_today)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = "Listening & streaks"
        }
        tile.icon = Icon.createWithResource(this, R.drawable.ic_w_note)
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        launchPulseShortcut(LauncherShortcutIntentParser.ACTION_OPEN_TODAY, 3005)
    }
}

/**
 * Quick Settings tile that toggles Offline-Only mode in SettingsStore directly from the shade.
 */
class OfflineModeTileService : TileService() {
    private val tileScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        if (!BuildConfig.NETWORK_FEATURES_INCLUDED) {
            applyTileUi(offlineOnly = true, alwaysOffline = true)
            return
        }
        tileScope.launch {
            val store = SettingsStore(applicationContext)
            val offline = runCatching { store.offlineOnlyMode.first() }.getOrDefault(false)
            withContext(Dispatchers.Main) {
                applyTileUi(offlineOnly = offline, alwaysOffline = false)
            }
        }
    }

    override fun onClick() {
        super.onClick()
        if (!BuildConfig.NETWORK_FEATURES_INCLUDED) {
            applyTileUi(offlineOnly = true, alwaysOffline = true)
            return
        }
        tileScope.launch {
            val store = SettingsStore(applicationContext)
            val next = !(runCatching { store.offlineOnlyMode.first() }.getOrDefault(false))
            runCatching { store.setOfflineOnlyMode(next) }
            withContext(Dispatchers.Main) {
                applyTileUi(offlineOnly = next, alwaysOffline = false)
            }
        }
    }

    private fun applyTileUi(offlineOnly: Boolean, alwaysOffline: Boolean) {
        val tile = qsTile ?: return
        tile.state = if (offlineOnly) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.tile_offline_mode)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                alwaysOffline -> "Always offline"
                offlineOnly -> "Offline only"
                else -> "Online allowed"
            }
        }
        tile.icon = Icon.createWithResource(this, R.drawable.ic_notification)
        tile.updateTile()
    }

    override fun onDestroy() {
        tileScope.cancel()
        super.onDestroy()
    }
}
