package com.pulse.player.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.pulse.player.library.WrappedSlide
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.Pulse
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.rememberPulseHaptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val STORY_SLIDE_MS = 5_500

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WrappedStoryOverlay(
    slides: List<WrappedSlide>,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    if (slides.isEmpty()) {
        onDismiss()
        return
    }

    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberPulseHaptics()
    val reducedMotion = LocalReducedMotion.current
    val accent = MaterialTheme.colorScheme.primary

    var index by remember { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    val progress = remember(index) { Animatable(0f) }

    val safeIndex = index.coerceIn(0, slides.lastIndex)
    val slide = slides[safeIndex]

    LaunchedEffect(safeIndex, paused, slides.size) {
        if (slides.size <= 1 || paused) return@LaunchedEffect
        val remainingFraction = (1f - progress.value).coerceIn(0f, 1f)
        val duration = (STORY_SLIDE_MS * remainingFraction).toInt().coerceAtLeast(150)
        progress.animateTo(1f, animationSpec = tween(duration, easing = LinearEasing))
        if (!paused && safeIndex < slides.lastIndex) {
            index = safeIndex + 1
        }
    }

    val bgBrush = remember(safeIndex, accent) {
        when (safeIndex % 4) {
            0 -> Brush.verticalGradient(listOf(Color(0xFF140E2A), Color(0xFF28134A), Color(0xFF0A0A14)))
            1 -> Brush.verticalGradient(listOf(Color(0xFF09202B), accent.copy(alpha = 0.42f), Color(0xFF080A12)))
            2 -> Brush.verticalGradient(listOf(Color(0xFF2B1124), Pulse.Pink.copy(alpha = 0.36f), Color(0xFF090910)))
            else -> Brush.verticalGradient(listOf(Color(0xFF0E1B1E), Pulse.Cyan.copy(alpha = 0.34f), Color(0xFF070A10)))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .pointerInput(slides.size, safeIndex) {
                detectTapGestures(
                    onPress = {
                        paused = true
                        tryAwaitRelease()
                        paused = false
                    },
                    onTap = { offset ->
                        if (offset.x < size.width * 0.35f) {
                            if (safeIndex > 0) index = safeIndex - 1
                        } else {
                            if (safeIndex < slides.lastIndex) index = safeIndex + 1
                            else onDismiss()
                        }
                    }
                )
            }
            .testTag("wrapped_story_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    slides.forEachIndexed { i, _ ->
                        val frac = when {
                            i < safeIndex -> 1f
                            i == safeIndex -> progress.value
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.25f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(frac)
                                    .background(Color.White)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Pulse Story · ${safeIndex + 1}/${slides.size}",
                        style = MaterialTheme.typography.labelLarge.merge(TabularMono),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { paused = !paused },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("wrapped_story_pause_button")
                    ) {
                        Icon(
                            imageVector = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (paused) "Resume story" else "Pause story",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("wrapped_story_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close wrapped story",
                            tint = Color.White
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = slide,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                    } else {
                        (fadeIn(tween(260)) + scaleIn(initialScale = 0.95f, animationSpec = tween(260)))
                            .togetherWith(fadeOut(tween(180)))
                    }
                },
                label = "wrapped_slide_content",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { current ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        when (current) {
                            is WrappedSlide.TopTrack -> {
                                Artwork(
                                    uri = current.track.uri,
                                    size = 176.dp,
                                    radius = 28.dp,
                                    px = 512
                                )
                            }
                            is WrappedSlide.TopArtist -> {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                    modifier = Modifier.size(104.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Person, null, tint = Color.White, modifier = Modifier.size(52.dp))
                                    }
                                }
                            }
                            is WrappedSlide.StreakSummary -> {
                                Surface(
                                    shape = CircleShape,
                                    color = Pulse.Coral.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, Pulse.Coral.copy(alpha = 0.6f)),
                                    modifier = Modifier.size(96.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.LocalFireDepartment, null, tint = Color.White, modifier = Modifier.size(48.dp))
                                    }
                                }
                            }
                            is WrappedSlide.PeakRhythm -> {
                                Icon(Icons.Rounded.GraphicEq, null, tint = Color.White, modifier = Modifier.size(72.dp))
                            }
                            else -> {
                                Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(64.dp))
                            }
                        }

                        Text(
                            text = current.eyebrow,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = current.headline,
                            style = MaterialTheme.typography.displayMedium.merge(TabularMono),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = current.subline,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.86f),
                            textAlign = TextAlign.Center
                        )

                        if (current is WrappedSlide.TimeAndPersona) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = current.persona.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = current.persona.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.82f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        if (current is WrappedSlide.StreakSummary) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                current.badges.take(5).forEach { badge ->
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                                    ) {
                                        Text(
                                            text = badge,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tap sides to navigate · Hold to pause",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.68f),
                    modifier = Modifier.weight(1f)
                )
                if (slide !is WrappedSlide.Empty) {
                    Button(
                        enabled = !exporting,
                        onClick = {
                            haptics.confirm()
                            exporting = true
                            scope.launch {
                                shareWrappedSlidePng(ctx, slide, accent.toArgb())
                                exporting = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF101018)
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("wrapped_story_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (exporting) "Saving…" else "Share Story", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private suspend fun shareWrappedSlidePng(
    ctx: Context,
    slide: WrappedSlide,
    accentArgb: Int
) = withContext(Dispatchers.IO) {
    runCatching {
        val w = 1080
        val h = 1920
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(0xFF140E2A.toInt(), accentArgb, 0xFF090912.toInt()),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        val scrim = Paint().apply { color = 0x55000000 }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), scrim)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCCFFFFFF.toInt()
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("PULSE MUSIC PLAYER · OFFLINE WRAPPED", w / 2f, 220f, brandPaint)

        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xBFFFFFFF.toInt()
            textSize = 40f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(slide.eyebrow, w / 2f, 760f, eyebrowPaint)

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = if (slide.headline.length > 18) 84f else 128f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(slide.headline.take(28), w / 2f, 940f, headPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xDDFFFFFF.toInt()
            textSize = 46f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(slide.subline.take(46), w / 2f, 1060f, subPaint)

        val file = File(ctx.cacheDir, "share_wrapped_story.png")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bmp.recycle()

        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        withContext(Dispatchers.Main) {
            ctx.startActivity(Intent.createChooser(intent, "Share Wrapped Story"))
        }
    }
}
