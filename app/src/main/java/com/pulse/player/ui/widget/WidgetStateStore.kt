package com.pulse.player.ui.widget

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import androidx.glance.appwidget.updateAll
import androidx.media3.common.Player
import com.pulse.player.data.scan.ArtworkLoader
import com.pulse.player.data.settings.WidgetLayoutStyle
import com.pulse.player.data.settings.WidgetOpacityPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

object WidgetStateStore {
    private const val PREFS = "widget_state"
    private const val POS_THROTTLE_MS = 2000L

    @Volatile private var lastFingerprint: String? = null
    @Volatile private var lastArtworkUri: String? = null
    @Volatile private var lastPosWriteMs: Long = 0L
    @Volatile private var cachedFavIds: Set<String> = emptySet()

    internal fun buildFingerprint(
        mediaId: String?,
        uri: String?,
        title: String?,
        artist: String?,
        isPlaying: Boolean,
        has: Boolean,
        isFavorite: Boolean,
        shuffle: Boolean = false,
        repeatMode: Int = Player.REPEAT_MODE_OFF
    ): String = "${mediaId.orEmpty()}|${uri.orEmpty()}|${title.orEmpty()}|${artist.orEmpty()}|$isPlaying|$has|$isFavorite|$shuffle|$repeatMode"

    internal fun buildFingerprint(
        uri: String?,
        title: String?,
        artist: String?,
        isPlaying: Boolean,
        has: Boolean
    ): String = buildFingerprint(null, uri, title, artist, isPlaying, has, false)

    internal fun shouldRefreshArtwork(prevUri: String?, newUri: String?): Boolean = prevUri != newUri

    fun updateFavoriteIds(ctx: Context, favoriteIds: Set<String>, scope: CoroutineScope) {
        cachedFavIds = favoriteIds
        val sp = read(ctx)
        val currentMediaId = sp.getString("mediaId", null) ?: return
        val newFav = currentMediaId in favoriteIds
        val prevFav = sp.getBoolean("isFavorite", false)
        if (newFav == prevFav) return
        sp.edit().putBoolean("isFavorite", newFav).apply()
        lastFingerprint = null
        scope.launch(Dispatchers.IO) {
            runCatching { PlayerWidget().updateAll(ctx) }
        }
    }

    private fun writeArtworkAtomically(artPath: File, bmp: Bitmap) {
        if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) return
        val tmp = File(artPath.parentFile ?: return, "${artPath.name}.tmp")
        val ok = runCatching {
            tmp.outputStream().use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
        }.getOrDefault(false)
        if (ok) {
            if (!tmp.renameTo(artPath)) {
                runCatching { tmp.delete() }
            }
        } else {
            runCatching { tmp.delete() }
        }
    }

    fun refreshCurrentArtwork(ctx: Context, scope: CoroutineScope) {
        val uri = lastArtworkUri ?: return
        lastFingerprint = null
        scope.launch(Dispatchers.IO) {
            val artPath = File(ctx.cacheDir, "widget_art.png")
            val bmp = ArtworkLoader.load(ctx, uri, 160)
            if (bmp != null) {
                writeArtworkAtomically(artPath, bmp)
            } else {
                runCatching { artPath.delete() }
            }
            runCatching { PlayerWidget().updateAll(ctx) }
        }
    }

    fun write(ctx: Context, p: Player, scope: CoroutineScope) {
        val md = p.mediaMetadata
        val mediaId = p.currentMediaItem?.mediaId
        val title = md.title?.toString()
        val artist = md.artist?.toString()
        val isPlaying = p.isPlaying
        val has = p.mediaItemCount > 0
        val pos = p.currentPosition.coerceAtLeast(0L)
        val dur = if (p.duration < 0) 0L else p.duration
        val uri = p.currentMediaItem?.localConfiguration?.uri?.toString()
        val isFavorite = mediaId != null && mediaId in cachedFavIds
        val shuffle = p.shuffleModeEnabled
        val repeatMode = p.repeatMode

        val fingerprint = buildFingerprint(mediaId, uri, title, artist, isPlaying, has, isFavorite, shuffle, repeatMode)
        val now = System.currentTimeMillis()
        val fingerprintChanged = fingerprint != lastFingerprint
        val artChanged = shouldRefreshArtwork(lastArtworkUri, uri)
        if (!fingerprintChanged && now - lastPosWriteMs < POS_THROTTLE_MS) {
            return
        }
        lastFingerprint = fingerprint
        lastPosWriteMs = now
        val prevArtUri = lastArtworkUri
        if (artChanged) {
            lastArtworkUri = uri
        }

        val artPath = File(ctx.cacheDir, "widget_art.png")

        scope.launch(Dispatchers.IO) {
            if (artChanged || (uri != null && !artPath.exists() && prevArtUri == null)) {
                if (uri != null) {
                    val bmp = ArtworkLoader.load(ctx, uri, 160)
                    if (bmp != null) {
                        writeArtworkAtomically(artPath, bmp)
                    } else {
                        runCatching { artPath.delete() }
                    }
                } else {
                    runCatching { artPath.delete() }
                }
            }
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("mediaId", mediaId)
                .putString("title", title)
                .putString("artist", artist)
                .putBoolean("playing", isPlaying)
                .putBoolean("has", has)
                .putBoolean("isFavorite", isFavorite)
                .putBoolean("shuffle", shuffle)
                .putInt("repeatMode", repeatMode)
                .putLong("pos", pos)
                .putLong("dur", dur)
                .apply()
            if (fingerprintChanged) {
                runCatching {
                    PlayerWidget().updateAll(ctx)
                }
            }
        }
    }

    fun writeWidgetAppearance(
        ctx: Context,
        opacityPreset: WidgetOpacityPreset,
        layoutStyle: WidgetLayoutStyle,
        showProgress: Boolean,
        showFavorite: Boolean,
        scope: CoroutineScope
    ) {
        val appCtx = ctx.applicationContext
        appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("widget_opacity", opacityPreset.id)
            .putString("widget_layout", layoutStyle.id)
            .putBoolean("widget_show_progress", showProgress)
            .putBoolean("widget_show_favorite", showFavorite)
            .apply()
        scope.launch(Dispatchers.IO) {
            runCatching { PlayerWidget().updateAll(appCtx) }
        }
    }

    fun read(ctx: Context): SharedPreferences = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
