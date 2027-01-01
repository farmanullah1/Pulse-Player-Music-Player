package com.pulse.player.system

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.pulse.player.MainActivity
import com.pulse.player.R

enum class LauncherShortcutAction {
    SHUFFLE_ALL,
    SHUFFLE_FAVORITES,
    SHUFFLE_RECENT,
    OPEN_SEARCH,
    RESUME_QUEUE,
    TILE_TOGGLE_PLAY,
    OPEN_SLEEP_TIMER,
    OPEN_EQUALIZER,
    OPEN_TODAY
}

object LauncherShortcutIntentParser {
    const val ACTION_SHUFFLE_ALL = "pulse.SHUFFLE_ALL"
    const val ACTION_SHUFFLE_FAVORITES = "pulse.SHUFFLE_FAVORITES"
    const val ACTION_SHUFFLE_RECENT = "pulse.SHUFFLE_RECENT"
    const val ACTION_OPEN_SEARCH = "pulse.OPEN_SEARCH"
    const val ACTION_RESUME_QUEUE = "pulse.RESUME_QUEUE"
    const val ACTION_TILE_TOGGLE_PLAY = "pulse.TILE_TOGGLE_PLAY"
    const val ACTION_OPEN_SLEEP_TIMER = "pulse.OPEN_SLEEP_TIMER"
    const val ACTION_OPEN_EQUALIZER = "pulse.OPEN_EQUALIZER"
    const val ACTION_OPEN_TODAY = "pulse.OPEN_TODAY"

    fun parseAction(action: String?): LauncherShortcutAction? = when (action?.trim()) {
        ACTION_SHUFFLE_ALL -> LauncherShortcutAction.SHUFFLE_ALL
        ACTION_SHUFFLE_FAVORITES -> LauncherShortcutAction.SHUFFLE_FAVORITES
        ACTION_SHUFFLE_RECENT -> LauncherShortcutAction.SHUFFLE_RECENT
        ACTION_OPEN_SEARCH -> LauncherShortcutAction.OPEN_SEARCH
        ACTION_RESUME_QUEUE -> LauncherShortcutAction.RESUME_QUEUE
        ACTION_TILE_TOGGLE_PLAY -> LauncherShortcutAction.TILE_TOGGLE_PLAY
        ACTION_OPEN_SLEEP_TIMER -> LauncherShortcutAction.OPEN_SLEEP_TIMER
        ACTION_OPEN_EQUALIZER -> LauncherShortcutAction.OPEN_EQUALIZER
        ACTION_OPEN_TODAY -> LauncherShortcutAction.OPEN_TODAY
        else -> null
    }
}

object LauncherShortcutHelper {
    private const val STATIC_COUNT_RESERVED = 2

    fun publishDynamicShortcuts(
        ctx: Context,
        trackCount: Int,
        favoriteCount: Int,
        hasSavedQueue: Boolean
    ) {
        runCatching {
            val maxAllowed = (ShortcutManagerCompat.getMaxShortcutCountPerActivity(ctx) - STATIC_COUNT_RESERVED)
                .coerceAtLeast(0)
            if (maxAllowed == 0) {
                ShortcutManagerCompat.removeAllDynamicShortcuts(ctx)
                return
            }

            val icon = IconCompat.createWithResource(ctx, R.drawable.ic_notification)
            val candidates = buildList {
                if (favoriteCount > 0) {
                    add(
                        ShortcutInfoCompat.Builder(ctx, "pulse_shuffle_favorites")
                            .setShortLabel("Favourites")
                            .setLongLabel("Shuffle Favourites ($favoriteCount)")
                            .setIcon(icon)
                            .setIntent(
                                Intent(ctx, MainActivity::class.java).apply {
                                    action = LauncherShortcutIntentParser.ACTION_SHUFFLE_FAVORITES
                                }
                            )
                            .build()
                    )
                }
                if (hasSavedQueue || trackCount > 0) {
                    add(
                        ShortcutInfoCompat.Builder(ctx, "pulse_resume_queue")
                            .setShortLabel("Resume")
                            .setLongLabel("Resume Playback")
                            .setIcon(icon)
                            .setIntent(
                                Intent(ctx, MainActivity::class.java).apply {
                                    action = LauncherShortcutIntentParser.ACTION_RESUME_QUEUE
                                }
                            )
                            .build()
                    )
                }
            }.take(maxAllowed)

            ShortcutManagerCompat.setDynamicShortcuts(ctx, candidates)
        }
    }
}
