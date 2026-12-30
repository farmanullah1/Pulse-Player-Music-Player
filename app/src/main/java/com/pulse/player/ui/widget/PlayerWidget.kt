package com.pulse.player.ui.widget

import android.content.ComponentName
import android.content.Context
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.pulse.player.MainActivity
import com.pulse.player.PulseApp
import com.pulse.player.R
import com.pulse.player.data.settings.WidgetLayoutStyle
import com.pulse.player.data.settings.WidgetOpacityPreset
import com.pulse.player.playback.MusicPlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

class PlayerWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(110.dp, 110.dp),
            DpSize(250.dp, 110.dp),
            DpSize(250.dp, 200.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (sp, artBitmap) = withContext(Dispatchers.IO) {
            val prefs = WidgetStateStore.read(context)
            val artFile = File(context.cacheDir, "widget_art.png")
            val bmp = if (artFile.exists()) {
                runCatching { BitmapFactory.decodeFile(artFile.path) }.getOrNull()
                    ?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
            } else null
            prefs to bmp
        }

        provideContent {
            GlanceTheme {
                val glanceCtx = LocalContext.current
                val size = LocalSize.current
                val has = sp.getBoolean("has", false)
                val playing = sp.getBoolean("playing", false)
                val isFavorite = sp.getBoolean("isFavorite", false)
                val shuffle = sp.getBoolean("shuffle", false)
                val repeatMode = sp.getInt("repeatMode", Player.REPEAT_MODE_OFF)
                val title = sp.getString("title", null) ?: "Nothing playing"
                val artist = sp.getString("artist", null).orEmpty()
                val modeSuffix = buildList {
                    if (shuffle) add("Shuffle")
                    if (repeatMode == Player.REPEAT_MODE_ONE) add("Repeat 1")
                    else if (repeatMode == Player.REPEAT_MODE_ALL) add("Repeat")
                }.joinToString(" · ")
                val pos = sp.getLong("pos", 0L).coerceAtLeast(0L)
                val dur = sp.getLong("dur", 0L).coerceAtLeast(0L)
                val progress = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f

                val opacityPreset = WidgetOpacityPreset.fromId(sp.getString("widget_opacity", null))
                val layoutStyle = WidgetLayoutStyle.fromId(sp.getString("widget_layout", null))
                val showProgress = sp.getBoolean("widget_show_progress", true)
                val showFavorite = sp.getBoolean("widget_show_favorite", true)

                val hasSyncedColors = sp.getBoolean("widget_colors_synced", false)
                val primaryProvider = if (hasSyncedColors) ColorProvider(Color(sp.getInt("widget_color_primary", 0))) else GlanceTheme.colors.primary
                val onSurfaceProvider = if (hasSyncedColors) ColorProvider(Color(sp.getInt("widget_color_on_surface", 0))) else GlanceTheme.colors.onSurface
                val onSurfaceVariantProvider = if (hasSyncedColors) ColorProvider(Color(sp.getInt("widget_color_on_surface_variant", 0))) else GlanceTheme.colors.onSurfaceVariant
                val trackBgProvider = if (hasSyncedColors) ColorProvider(Color(sp.getInt("widget_color_track_bg", 0))) else GlanceTheme.colors.surfaceVariant
                val baseSurface = if (hasSyncedColors) {
                    Color(sp.getInt("widget_color_surface", 0))
                } else {
                    GlanceTheme.colors.widgetBackground.getColor(glanceCtx)
                }

                val bgColorProvider = if (opacityPreset == WidgetOpacityPreset.SOLID) {
                    ColorProvider(baseSurface)
                } else {
                    ColorProvider(baseSurface.copy(alpha = (opacityPreset.bgAlphaByte / 255f).coerceIn(0f, 1f)))
                }

                val cardPadding = when (layoutStyle) {
                    WidgetLayoutStyle.COMPACT -> 8.dp
                    WidgetLayoutStyle.ARTWORK_FOCUS -> 10.dp
                    WidgetLayoutStyle.STANDARD -> 12.dp
                }

                val bgModifier = GlanceModifier
                    .fillMaxSize()
                    .background(bgColorProvider)
                    .cornerRadius(if (layoutStyle == WidgetLayoutStyle.COMPACT) 20.dp else 24.dp)
                    .padding(cardPadding)
                    .clickable(actionStartActivity<MainActivity>())

                val iconTint = ColorFilter.tint(onSurfaceProvider)
                val mutedTint = ColorFilter.tint(onSurfaceVariantProvider)
                val primaryTint = ColorFilter.tint(primaryProvider)
                val favRes = if (isFavorite) R.drawable.ic_w_fav_filled else R.drawable.ic_w_fav_outline
                val favTint = if (isFavorite) primaryTint else mutedTint
                val repeatRes = if (repeatMode == Player.REPEAT_MODE_ONE) R.drawable.ic_w_repeat_one else R.drawable.ic_w_repeat
                val repeatTint = if (repeatMode != Player.REPEAT_MODE_OFF) primaryTint else mutedTint
                val shuffleTint = if (shuffle) primaryTint else mutedTint

                when {
                    size.width < 200.dp -> {
                        // 2x2 compact
                        val artSize = when (layoutStyle) {
                            WidgetLayoutStyle.ARTWORK_FOCUS -> 64.dp
                            WidgetLayoutStyle.COMPACT -> 46.dp
                            WidgetLayoutStyle.STANDARD -> 56.dp
                        }
                        Column(
                            modifier = bgModifier,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (artBitmap != null) {
                                Image(
                                    provider = ImageProvider(artBitmap),
                                    contentDescription = "Artwork",
                                    modifier = GlanceModifier.size(artSize).cornerRadius(12.dp)
                                )
                            } else {
                                Image(
                                    provider = ImageProvider(R.drawable.ic_w_note),
                                    contentDescription = "Artwork",
                                    colorFilter = primaryTint,
                                    modifier = GlanceModifier.size(artSize)
                                )
                            }
                            if (layoutStyle != WidgetLayoutStyle.ARTWORK_FOCUS) {
                                Spacer(GlanceModifier.height(if (layoutStyle == WidgetLayoutStyle.COMPACT) 4.dp else 8.dp))
                            } else {
                                Spacer(GlanceModifier.height(6.dp))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val playRes = if (playing) R.drawable.ic_w_pause else R.drawable.ic_w_play
                                Image(
                                    provider = ImageProvider(playRes),
                                    contentDescription = if (playing) "Pause" else "Play",
                                    colorFilter = iconTint,
                                    modifier = GlanceModifier
                                        .size(36.dp)
                                        .clickable(actionRunCallback<PlayPauseCb>())
                                )
                                Spacer(GlanceModifier.width(8.dp))
                                Image(
                                    provider = ImageProvider(R.drawable.ic_w_next),
                                    contentDescription = "Next",
                                    colorFilter = iconTint,
                                    modifier = GlanceModifier
                                        .size(36.dp)
                                        .clickable(actionRunCallback<NextCb>())
                                )
                            }
                        }
                    }
                    size.height < 150.dp -> {
                        // 4x1 wide strip
                        val artSize = when (layoutStyle) {
                            WidgetLayoutStyle.ARTWORK_FOCUS -> 62.dp
                            WidgetLayoutStyle.COMPACT -> 40.dp
                            WidgetLayoutStyle.STANDARD -> 50.dp
                        }
                        val showFullTransport = layoutStyle != WidgetLayoutStyle.ARTWORK_FOCUS
                        Column(
                            modifier = bgModifier,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (artBitmap != null) {
                                    Image(
                                        provider = ImageProvider(artBitmap),
                                        contentDescription = "Artwork",
                                        modifier = GlanceModifier.size(artSize).cornerRadius(12.dp)
                                    )
                                } else {
                                    Image(
                                        provider = ImageProvider(R.drawable.ic_w_note),
                                        contentDescription = "Artwork",
                                        colorFilter = primaryTint,
                                        modifier = GlanceModifier.size(artSize)
                                    )
                                }
                                Spacer(GlanceModifier.width(10.dp))
                                Column(modifier = GlanceModifier.defaultWeight()) {
                                    Text(
                                        text = title,
                                        maxLines = 1,
                                        style = TextStyle(
                                            color = onSurfaceProvider,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (layoutStyle == WidgetLayoutStyle.COMPACT) 13.sp else 14.sp
                                        )
                                    )
                                    Text(
                                        text = if (modeSuffix.isNotEmpty()) "${artist.ifBlank { "Pulse Music" }} · $modeSuffix" else artist.ifBlank { "Pulse Music" },
                                        maxLines = 1,
                                        style = TextStyle(
                                            color = onSurfaceVariantProvider,
                                            fontSize = if (layoutStyle == WidgetLayoutStyle.COMPACT) 11.sp else 12.sp
                                        )
                                    )
                                }
                                if (has && showFavorite && layoutStyle != WidgetLayoutStyle.COMPACT) {
                                    Image(
                                        provider = ImageProvider(favRes),
                                        contentDescription = if (isFavorite) "Unfavorite" else "Favorite",
                                        colorFilter = favTint,
                                        modifier = GlanceModifier
                                            .size(32.dp)
                                            .padding(4.dp)
                                            .clickable(actionRunCallback<ToggleFavoriteCb>())
                                    )
                                }
                                if (showFullTransport) {
                                    Image(
                                        provider = ImageProvider(R.drawable.ic_w_prev),
                                        contentDescription = "Previous",
                                        colorFilter = iconTint,
                                        modifier = GlanceModifier
                                            .size(34.dp)
                                            .clickable(actionRunCallback<PrevCb>())
                                    )
                                }
                                val playRes = if (playing) R.drawable.ic_w_pause else R.drawable.ic_w_play
                                Image(
                                    provider = ImageProvider(playRes),
                                    contentDescription = if (playing) "Pause" else "Play",
                                    colorFilter = primaryTint,
                                    modifier = GlanceModifier
                                        .size(36.dp)
                                        .clickable(actionRunCallback<PlayPauseCb>())
                                )
                                Image(
                                    provider = ImageProvider(R.drawable.ic_w_next),
                                    contentDescription = "Next",
                                    colorFilter = iconTint,
                                    modifier = GlanceModifier
                                        .size(34.dp)
                                        .clickable(actionRunCallback<NextCb>())
                                )
                            }
                            if (showProgress && has && dur > 0L) {
                                Spacer(GlanceModifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = progress,
                                    modifier = GlanceModifier.fillMaxWidth().height(3.dp).cornerRadius(2.dp),
                                    color = primaryProvider,
                                    backgroundColor = trackBgProvider
                                )
                            }
                        }
                    }
                    else -> {
                        // 4x2 expanded
                        val artSize = when (layoutStyle) {
                            WidgetLayoutStyle.ARTWORK_FOCUS -> 92.dp
                            WidgetLayoutStyle.COMPACT -> 54.dp
                            WidgetLayoutStyle.STANDARD -> 72.dp
                        }
                        Column(modifier = bgModifier) {
                            Row(
                                modifier = GlanceModifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (artBitmap != null) {
                                    Image(
                                        provider = ImageProvider(artBitmap),
                                        contentDescription = "Artwork",
                                        modifier = GlanceModifier.size(artSize).cornerRadius(14.dp)
                                    )
                                } else {
                                    Image(
                                        provider = ImageProvider(R.drawable.ic_w_note),
                                        contentDescription = "Artwork",
                                        colorFilter = primaryTint,
                                        modifier = GlanceModifier.size(artSize)
                                    )
                                }
                                Spacer(GlanceModifier.width(12.dp))
                                Column(modifier = GlanceModifier.defaultWeight()) {
                                    Text(
                                        text = title,
                                        maxLines = if (layoutStyle == WidgetLayoutStyle.ARTWORK_FOCUS) 2 else 1,
                                        style = TextStyle(
                                            color = onSurfaceProvider,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (layoutStyle == WidgetLayoutStyle.COMPACT) 14.sp else 16.sp
                                        )
                                    )
                                    Spacer(GlanceModifier.height(4.dp))
                                    Text(
                                        text = if (modeSuffix.isNotEmpty()) "${artist.ifBlank { "Pulse Music" }} · $modeSuffix" else artist.ifBlank { "Pulse Music" },
                                        maxLines = 1,
                                        style = TextStyle(
                                            color = onSurfaceVariantProvider,
                                            fontSize = if (layoutStyle == WidgetLayoutStyle.COMPACT) 12.sp else 13.sp
                                        )
                                    )
                                }
                                if (has && showFavorite) {
                                    Image(
                                        provider = ImageProvider(favRes),
                                        contentDescription = if (isFavorite) "Unfavorite" else "Favorite",
                                        colorFilter = favTint,
                                        modifier = GlanceModifier
                                            .size(40.dp)
                                            .padding(6.dp)
                                            .clickable(actionRunCallback<ToggleFavoriteCb>())
                                    )
                                }
                            }
                            Spacer(GlanceModifier.defaultWeight())
                            if (showProgress && has && dur > 0L) {
                                LinearProgressIndicator(
                                    progress = progress,
                                    modifier = GlanceModifier.fillMaxWidth().height(4.dp).cornerRadius(2.dp),
                                    color = primaryProvider,
                                    backgroundColor = trackBgProvider
                                )
                                Spacer(GlanceModifier.height(if (layoutStyle == WidgetLayoutStyle.COMPACT) 6.dp else 10.dp))
                            }
                            Row(
                                modifier = GlanceModifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    provider = ImageProvider(R.drawable.ic_w_shuffle),
                                    contentDescription = if (shuffle) "Disable shuffle" else "Enable shuffle",
                                    colorFilter = shuffleTint,
                                    modifier = GlanceModifier
                                        .size(if (layoutStyle == WidgetLayoutStyle.COMPACT) 32.dp else 36.dp)
                                        .padding(5.dp)
                                        .clickable(actionRunCallback<ToggleShuffleCb>())
                                )
                                Spacer(GlanceModifier.width(if (layoutStyle == WidgetLayoutStyle.COMPACT) 6.dp else 10.dp))
                                Image(
                                    provider = ImageProvider(R.drawable.ic_w_prev),
                                    contentDescription = "Previous",
                                    colorFilter = iconTint,
                                    modifier = GlanceModifier
                                        .size(if (layoutStyle == WidgetLayoutStyle.COMPACT) 40.dp else 44.dp)
                                        .padding(4.dp)
                                        .clickable(actionRunCallback<PrevCb>())
                                )
                                Spacer(GlanceModifier.width(if (layoutStyle == WidgetLayoutStyle.COMPACT) 8.dp else 14.dp))
                                val playRes = if (playing) R.drawable.ic_w_pause else R.drawable.ic_w_play
                                Image(
                                    provider = ImageProvider(playRes),
                                    contentDescription = if (playing) "Pause" else "Play",
                                    colorFilter = primaryTint,
                                    modifier = GlanceModifier
                                        .size(if (layoutStyle == WidgetLayoutStyle.COMPACT) 44.dp else 48.dp)
                                        .padding(4.dp)
                                        .clickable(actionRunCallback<PlayPauseCb>())
                                )
                                Spacer(GlanceModifier.width(if (layoutStyle == WidgetLayoutStyle.COMPACT) 8.dp else 14.dp))
                                Image(
                                    provider = ImageProvider(R.drawable.ic_w_next),
                                    contentDescription = "Next",
                                    colorFilter = iconTint,
                                    modifier = GlanceModifier
                                        .size(if (layoutStyle == WidgetLayoutStyle.COMPACT) 40.dp else 44.dp)
                                        .padding(4.dp)
                                        .clickable(actionRunCallback<NextCb>())
                                )
                                Spacer(GlanceModifier.width(if (layoutStyle == WidgetLayoutStyle.COMPACT) 6.dp else 10.dp))
                                Image(
                                    provider = ImageProvider(repeatRes),
                                    contentDescription = "Cycle repeat mode",
                                    colorFilter = repeatTint,
                                    modifier = GlanceModifier
                                        .size(if (layoutStyle == WidgetLayoutStyle.COMPACT) 32.dp else 36.dp)
                                        .padding(5.dp)
                                        .clickable(actionRunCallback<CycleRepeatCb>())
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

object WidgetControls {
    suspend fun send(ctx: Context, block: (MediaController) -> Unit) = withContext(Dispatchers.Main) {
        withTimeoutOrNull(4_000L) {
            val token = SessionToken(ctx, ComponentName(ctx, MusicPlaybackService::class.java))
            val c = MediaController.Builder(ctx, token).buildAsync().await()
            try {
                block(c)
                delay(300)
            } finally {
                runCatching { c.release() }
            }
        }
    }
}

class PlayPauseCb : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        runCatching {
            WidgetControls.send(context) { if (it.isPlaying) it.pause() else it.play() }
        }
    }
}

class NextCb : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        runCatching {
            WidgetControls.send(context) { it.seekToNextMediaItem() }
        }
    }
}

class PrevCb : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        runCatching {
            WidgetControls.send(context) { it.seekToPreviousMediaItem() }
        }
    }
}

class ToggleFavoriteCb : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val mediaId = WidgetStateStore.read(context).getString("mediaId", null) ?: return
        withContext(Dispatchers.IO) {
            val app = context.applicationContext as? PulseApp
            app?.db?.favorites()?.toggle(mediaId, System.currentTimeMillis())
        }
        runCatching {
            WidgetControls.send(context) { controller ->
                controller.sendCustomCommand(
                    SessionCommand(MusicPlaybackService.ACTION_TOGGLE_FAVORITE, Bundle.EMPTY),
                    Bundle.EMPTY
                )
            }
        }
        runCatching {
            PlayerWidget().updateAll(context)
        }
    }
}

class ToggleShuffleCb : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        runCatching {
            WidgetControls.send(context) { it.shuffleModeEnabled = !it.shuffleModeEnabled }
        }
        runCatching {
            PlayerWidget().updateAll(context)
        }
    }
}

class CycleRepeatCb : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        runCatching {
            WidgetControls.send(context) {
                it.repeatMode = when (it.repeatMode) {
                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                    else -> Player.REPEAT_MODE_OFF
                }
            }
        }
        runCatching {
            PlayerWidget().updateAll(context)
        }
    }
}
