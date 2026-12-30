package com.pulse.player.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.playback.SpectrumBus
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.theme.LocalPowerSaveMode
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class BedsideStyle(val id: String, val label: String) {
    AURORA("aurora", "Aurora"),
    ORBIT("orbit", "Orbit"),
    BARS("bars", "Bars"),
    WAVE("wave", "Wave")
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun BedsideVisualizerOverlay(vm: MainViewModel) {
    val ps by vm.player.state.collectAsStateWithLifecycle()
    val palette by vm.artworkPalette.collectAsStateWithLifecycle()
    val reducedMotion = LocalReducedMotion.current
    val powerSave = LocalPowerSaveMode.current
    val ctx = LocalContext.current

    var styleName by rememberSaveable { mutableStateOf(BedsideStyle.AURORA.name) }
    val activeStyle = remember(styleName) {
        BedsideStyle.entries.firstOrNull { it.name == styleName } ?: BedsideStyle.AURORA
    }
    var use24Hour by rememberSaveable { mutableStateOf(false) }
    var keepAwake by rememberSaveable { mutableStateOf(true) }
    var dimLevel by rememberSaveable { mutableFloatStateOf(0.88f) }
    var controlsVisible by remember { mutableStateOf(true) }
    var interactionNonce by remember { mutableIntStateOf(0) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var driftStep by remember { mutableIntStateOf(0) }

    BackHandler { vm.closeBedsideVisualizer() }

    // Keep screen awake strictly while active and enabled
    DisposableEffect(keepAwake) {
        val window = ctx.findActivity()?.window
        if (keepAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Live clock tick + subtle OLED burn-in drift
    LaunchedEffect(Unit) {
        var tick = 0
        while (true) {
            nowMs = System.currentTimeMillis()
            if (tick % 45 == 0) driftStep = (driftStep + 1) % 8
            tick++
            delay(1_000L)
        }
    }

    // Auto-hide controls after 4s of calm inactivity
    LaunchedEffect(controlsVisible, interactionNonce) {
        if (controlsVisible) {
            delay(4_200L)
            controlsVisible = false
        }
    }

    val motionActive = ps.isPlaying && !reducedMotion && !powerSave
    DisposableEffect(motionActive) {
        if (motionActive) SpectrumBus.registerObserver()
        onDispose {
            if (motionActive) SpectrumBus.unregisterObserver()
        }
    }
    val liveBands by SpectrumBus.bands.collectAsStateWithLifecycle()

    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(motionActive) {
        if (motionActive) {
            var last = 0L
            while (true) {
                withFrameNanos { ns ->
                    if (last != 0L) {
                        val dt = ((ns - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        phase = (phase + dt * 1.15f) % (2f * PI.toFloat())
                    }
                    last = ns
                }
            }
        }
    }

    val clockText = remember(nowMs / 1000L, use24Hour) {
        val pattern = if (use24Hour) "HH:mm" else "h:mm"
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(nowMs))
    }
    val amPmText = remember(nowMs / 60_000L, use24Hour) {
        if (use24Hour) "" else SimpleDateFormat("a", Locale.getDefault()).format(Date(nowMs))
    }
    val dateText = remember(nowMs / 60_000L) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMs))
    }

    val driftX by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else (cos(driftStep * PI / 4.0) * 10.0).toFloat(),
        animationSpec = tween(2500, easing = FastOutSlowInEasing),
        label = "oled_drift_x"
    )
    val driftY by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else (sin(driftStep * PI / 4.0) * 8.0).toFloat(),
        animationSpec = tween(2500, easing = FastOutSlowInEasing),
        label = "oled_drift_y"
    )

    val accentA = palette.primary
    val accentB = palette.secondary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                controlsVisible = !controlsVisible
                interactionNonce++
            }
            .testTag("bedside_visualizer_root")
    ) {
        // Fullscreen reactive visualizer canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val bandCount = 32
            fun sampleBand(i: Int): Float {
                val src = if (liveBands.isNotEmpty()) {
                    liveBands[i % liveBands.size].coerceIn(0f, 1f)
                } else 0f
                val fallback = if (motionActive) {
                    (0.18f + 0.14f * sin(phase * 1.8f + i * 0.45f)).coerceIn(0.06f, 0.55f)
                } else 0.08f
                return if (src > 0.02f) src else fallback
            }

            when (activeStyle) {
                BedsideStyle.AURORA -> {
                    val avgEnergy = (0 until 8).map { sampleBand(it) }.average().toFloat()
                    val r1 = minOf(w, h) * (0.44f + avgEnergy * 0.18f)
                    val r2 = minOf(w, h) * (0.38f + avgEnergy * 0.14f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentA.copy(alpha = 0.28f + avgEnergy * 0.22f), Color.Transparent),
                            center = Offset(cx + cos(phase) * w * 0.18f, cy + sin(phase * 0.7f) * h * 0.14f),
                            radius = r1
                        ),
                        radius = r1,
                        center = Offset(cx + cos(phase) * w * 0.18f, cy + sin(phase * 0.7f) * h * 0.14f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentB.copy(alpha = 0.24f + avgEnergy * 0.20f), Color.Transparent),
                            center = Offset(cx - cos(phase * 0.8f) * w * 0.18f, cy - sin(phase) * h * 0.12f),
                            radius = r2
                        ),
                        radius = r2,
                        center = Offset(cx - cos(phase * 0.8f) * w * 0.18f, cy - sin(phase) * h * 0.12f)
                    )
                }

                BedsideStyle.ORBIT -> {
                    val baseR = minOf(w, h) * 0.27f
                    val count = 48
                    for (i in 0 until count) {
                        val angle = (i.toFloat() / count) * (2f * PI.toFloat()) + phase * 0.35f
                        val energy = sampleBand(i % bandCount)
                        val inner = Offset(cx + cos(angle) * baseR, cy + sin(angle) * baseR)
                        val len = 14.dp.toPx() + energy * minOf(w, h) * 0.16f
                        val outer = Offset(cx + cos(angle) * (baseR + len), cy + sin(angle) * (baseR + len))
                        val tint = if (i % 2 == 0) accentA else accentB
                        drawLine(
                            color = tint.copy(alpha = 0.35f + energy * 0.55f),
                            start = inner,
                            end = outer,
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                BedsideStyle.BARS -> {
                    val padX = 28.dp.toPx()
                    val usableW = (w - padX * 2).coerceAtLeast(1f)
                    val gap = 5.dp.toPx()
                    val barW = ((usableW - gap * (bandCount - 1)) / bandCount).coerceAtLeast(2f)
                    val maxBarH = h * 0.28f
                    val baseY = h - 42.dp.toPx()
                    val brush = Brush.verticalGradient(
                        colors = listOf(accentB.copy(alpha = 0.85f), accentA.copy(alpha = 0.22f)),
                        startY = baseY - maxBarH,
                        endY = baseY
                    )
                    for (i in 0 until bandCount) {
                        val energy = sampleBand(i)
                        val bh = (8.dp.toPx() + energy * maxBarH)
                        val x = padX + i * (barW + gap)
                        drawRoundRect(
                            brush = brush,
                            topLeft = Offset(x, baseY - bh),
                            size = Size(barW, bh),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }

                BedsideStyle.WAVE -> {
                    val path = Path()
                    val path2 = Path()
                    val midY = h * 0.72f
                    val steps = 64
                    for (i in 0..steps) {
                        val t = i.toFloat() / steps
                        val x = w * t
                        val e = sampleBand((t * bandCount).toInt().coerceIn(0, bandCount - 1))
                        val y1 = midY + sin(t * 10f + phase * 2f) * (12.dp.toPx() + e * 64.dp.toPx())
                        val y2 = midY + cos(t * 7f - phase * 1.5f) * (10.dp.toPx() + e * 48.dp.toPx())
                        if (i == 0) {
                            path.moveTo(x, y1)
                            path2.moveTo(x, y2)
                        } else {
                            path.lineTo(x, y1)
                            path2.lineTo(x, y2)
                        }
                    }
                    drawPath(path, color = accentA.copy(alpha = 0.65f), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(path2, color = accentB.copy(alpha = 0.45f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                }
            }
        }

        // Centered OLED-safe clock + track info with subtle anti-burn-in drift
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset { IntOffset(driftX.toInt(), driftY.toInt()) }
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.displayLarge.merge(TabularMono).copy(fontSize = 72.sp, lineHeight = 76.sp),
                    fontWeight = FontWeight.Light,
                    color = Color.White.copy(alpha = 0.90f),
                    maxLines = 1
                )
                if (amPmText.isNotEmpty()) {
                    Text(
                        text = amPmText,
                        style = MaterialTheme.typography.titleMedium,
                        color = accentA.copy(alpha = 0.85f),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
            }
            Text(
                text = dateText,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.52f)
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = ps.title.ifBlank { "Ready to play" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.86f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (ps.artist.isNotBlank()) {
                Text(
                    text = ps.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (ps.sleepRemainingMs > 0L) {
                Surface(
                    shape = CircleShape,
                    color = accentA.copy(alpha = 0.16f),
                    border = BorderStroke(0.75.dp, accentA.copy(alpha = 0.35f)),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Bedtime, null, tint = accentA, modifier = Modifier.size(14.dp))
                        Text(
                            text = formatTime(ps.sleepRemainingMs),
                            style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                            color = Color.White.copy(alpha = 0.85f),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Night dimmer scrim (leaves controls readable above it)
        if (dimLevel < 0.99f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (1f - dimLevel).coerceIn(0f, 0.72f)))
            )
        }

        // Auto-hiding minimal control chrome
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(260)),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { vm.closeBedsideVisualizer() },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("bedside_close_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Exit bedside visualizer", tint = Color.White)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Bedside Visualizer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = use24Hour,
                        onClick = {
                            use24Hour = !use24Hour
                            interactionNonce++
                        },
                        label = { Text(if (use24Hour) "24H" else "12H", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.10f),
                            labelColor = Color.White,
                            selectedContainerColor = accentA.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }

                // Bottom controls
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BedsideStyle.entries.forEach { st ->
                                FilterChip(
                                    selected = activeStyle == st,
                                    onClick = {
                                        styleName = st.name
                                        interactionNonce++
                                    },
                                    label = { Text(st.label, fontWeight = FontWeight.SemiBold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = Color.White.copy(alpha = 0.08f),
                                        labelColor = Color.White.copy(alpha = 0.85f),
                                        selectedContainerColor = accentA.copy(alpha = 0.30f),
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("bedside_style_${st.id}")
                                )
                            }
                            FilterChip(
                                selected = keepAwake,
                                onClick = {
                                    keepAwake = !keepAwake
                                    interactionNonce++
                                },
                                label = { Text("Keep Awake") },
                                leadingIcon = { Icon(Icons.Rounded.WbSunny, null, modifier = Modifier.size(16.dp)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color.White.copy(alpha = 0.08f),
                                    labelColor = Color.White.copy(alpha = 0.85f),
                                    selectedContainerColor = accentA.copy(alpha = 0.30f),
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.BrightnessMedium, contentDescription = "Night dimmer", tint = Color.White.copy(alpha = 0.72f))
                            Slider(
                                value = dimLevel,
                                onValueChange = {
                                    dimLevel = it
                                    interactionNonce++
                                },
                                valueRange = 0.28f..1.0f,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("bedside_dimmer_slider")
                            )
                            Text(
                                text = "${(dimLevel * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    vm.player.previous()
                                    interactionNonce++
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.SkipPrevious, "Previous track", tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                            FilledIconButton(
                                onClick = {
                                    vm.player.togglePlay()
                                    interactionNonce++
                                },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = accentA,
                                    contentColor = Color.Black
                                ),
                                modifier = Modifier
                                    .size(56.dp)
                                    .testTag("bedside_play_pause")
                            ) {
                                Icon(
                                    imageVector = if (ps.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (ps.isPlaying) "Pause" else "Play",
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    vm.player.next()
                                    interactionNonce++
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.SkipNext, "Next track", tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
