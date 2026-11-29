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
import com.pulse.player.MainActivity
import com.pulse.player.R
import com.pulse.player.system.LauncherShortcutIntentParser
import com.pulse.player.ui.widget.WidgetStateStore

/**
 * Android Quick Settings tile that displays active track state and toggles
 * playback or resumes the last queue directly from the notification shade.
 */
@OptIn(UnstableApi::class)
class PulseQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val fading = PlaybackEngine.fadingPlayer
        val exo = PlaybackEngine.exo
        if (fading != null && exo != null && exo.mediaItemCount > 0) {
            if (fading.isPlaying) {
                fading.pause()
            } else {
                fading.play()
            }
            refreshTile()
            return
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            action = LauncherShortcutIntentParser.ACTION_TILE_TOGGLE_PLAY
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                3001,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            @SuppressLint("StartActivityAndCollapseDeprecated")
            startActivityAndCollapse(launchIntent)
        }
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val exo = PlaybackEngine.exo
        val sp = WidgetStateStore.read(applicationContext)

        val isPlaying: Boolean
        val hasQueue: Boolean
        val trackTitle: String?
        if (exo != null && exo.mediaItemCount > 0) {
            isPlaying = exo.isPlaying
            hasQueue = true
            trackTitle = exo.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() }
        } else {
            isPlaying = false
            hasQueue = sp.getBoolean("has", false)
            trackTitle = sp.getString("title", null)?.takeIf { it.isNotBlank() }
        }

        tile.state = if (isPlaying) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = trackTitle ?: "Pulse Player"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                isPlaying -> "Playing"
                hasQueue -> "Paused"
                else -> "Tap to resume"
            }
        }
        tile.icon = Icon.createWithResource(this, R.drawable.ic_notification)
        tile.updateTile()
    }
}
