package com.pulse.player.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.player.playback.Track
import com.pulse.player.ui.theme.LocalDarkTheme
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.Pulse
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val LocalBottomOverlayPadding = compositionLocalOf { 0.dp }

fun Modifier.interactionSource(s: MutableInteractionSource): Modifier =
    this.indication(s, ripple())

fun Modifier.pressScale(enabled: Boolean = true): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduced) 0.96f else 1f,
        animationSpec = spring(0.55f, Spring.StiffnessMedium),
        label = "press"
    )
    this.interactionSource(src).graphicsLayer {
        scaleX = s
        scaleY = s
    }
}

fun Color.darkened(f: Float): Color =
    Color(red * (1 - f), green * (1 - f), blue * (1 - f), alpha)

@Composable
fun AuroraBackground(
    accent: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val reduced = LocalReducedMotion.current
    val isDark = LocalDarkTheme.current
    val bg = MaterialTheme.colorScheme.background
    val secondary = MaterialTheme.colorScheme.secondary
    val scrim = if (isDark) Color.Black.copy(alpha = 0.85f) else bg.copy(alpha = 0.72f)
    val t = rememberAuroraDrift(enabled = !reduced)
    val a1Target = if (isDark) accent.darkened(0.55f) else accent.copy(alpha = 0.24f)
    val a2Target = if (isDark) Pulse.Violet.copy(alpha = .55f) else secondary.copy(alpha = 0.18f)
    val a1 by animateColorAsState(a1Target, tween(500), label = "a1")
    val a2 by animateColorAsState(a2Target, tween(500), label = "a2")

    Box(
        modifier = modifier
            .background(bg)
            .drawBehind {
                val w = size.width
                val h = size.height
                if (w > 0f && h > 0f) {
                    val r1 = (w * 0.9f).coerceAtLeast(1f)
                    val r2 = (w * 0.8f).coerceAtLeast(1f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(a1, Color.Transparent),
                            center = Offset(w * (0.2f + 0.3f * t), h * 0.18f),
                            radius = r1
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(a2.copy(alpha = if (isDark) 0.35f else 0.18f), Color.Transparent),
                            center = Offset(w * (0.9f - 0.3f * t), h * 0.55f),
                            radius = r2
                        )
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, scrim),
                            startY = h * 0.55f
                        )
                    )
                }
            },
        content = content
    )
}

@Composable
fun GlowArtwork(
    uri: String?,
    size: Dp,
    glow: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .matchParentSize()
                .padding(8.dp)
                .drawBehind {
                    val minDim = this.size.minDimension
                    if (minDim > 0f) {
                        val r = (minDim * 0.75f).coerceAtLeast(1f)
                        drawCircle(
                            Brush.radialGradient(
                                colors = listOf(glow.copy(alpha = 0.55f), Color.Transparent),
                                radius = r
                            ),
                            radius = r
                        )
                    }
                }
        )
        Artwork(uri, size * 0.9f, radius = 20.dp, px = 512)
    }
}

@Composable
fun GradientPill(
    text: String,
    icon: ImageVector,
    colors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(CircleShape)
            .background(Brush.horizontalGradient(colors))
            .pressScale()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimary)
        Spacer(Modifier.width(8.dp))
        Text(text, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun HeartButton(
    on: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(on) {
        if (on) {
            scale.animateTo(1.35f, spring(Spring.DampingRatioMediumBouncy))
            scale.animateTo(1f, spring())
        }
    }
    IconButton(onClick = onToggle, modifier = modifier.size(48.dp)) {
        Icon(
            imageVector = if (on) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (on) "Remove from favourites" else "Add to favourites",
            tint = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.scale(scale.value)
        )
    }
}

@Composable
private fun rememberAuroraDrift(enabled: Boolean): Float {
    val value = remember { Animatable(0f) }
    LaunchedEffect(enabled) {
        if (enabled) {
            value.snapTo(0f)
            val spec = tween<Float>(14000, easing = LinearEasing)
            while (true) {
                value.animateTo(1f, spec)
                value.animateTo(0f, spec)
            }
        } else {
            value.snapTo(0f)
        }
    }
    return value.value
}

@Composable
fun PlayingBars(
    color: Color = MaterialTheme.colorScheme.primary,
    active: Boolean = true,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val animated = active && !reduced
    Row(
        modifier = modifier.size(20.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(500, 650, 800).forEach { d ->
            val h = rememberPlayingBarHeight(animated = animated, durationMs = d)
            Box(
                Modifier
                    .width(4.dp)
                    .fillMaxHeight(h)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun rememberPlayingBarHeight(animated: Boolean, durationMs: Int): Float {
    val h = remember { Animatable(0.6f) }
    LaunchedEffect(animated, durationMs) {
        if (animated) {
            h.snapTo(0.25f)
            val safeDuration = durationMs.coerceAtLeast(1)
            while (true) {
                h.animateTo(1f, tween(safeDuration))
                h.animateTo(0.25f, tween(safeDuration))
            }
        } else {
            h.snapTo(0.6f)
        }
    }
    return h.value
}

@Composable
fun PillButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp).pressScale(),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 0.dp)
    ) {
        Icon(icon, null, Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun WidgetTile(
    title: String,
    value: String,
    icon: ImageVector,
    colors: List<Color>,
    modifier: Modifier,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    val isDark = LocalDarkTheme.current
    val baseAccent = colors.firstOrNull() ?: MaterialTheme.colorScheme.primary
    val secondAccent = colors.lastOrNull() ?: baseAccent
    val accent = if (isDark) baseAccent else lerp(baseAccent, MaterialTheme.colorScheme.onSurface, 0.22f)

    Box(
        modifier = modifier
            .height(106.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .background(
                Brush.linearGradient(
                    listOf(
                        baseAccent.copy(alpha = if (isDark) 0.16f else 0.11f),
                        secondAccent.copy(alpha = if (isDark) 0.06f else 0.04f),
                        Color.Transparent
                    )
                )
            )
            .border(
                BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = if (isDark) 0.44f else 0.32f),
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    )
                ),
                RoundedCornerShape(22.dp)
            )
            .pressScale()
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accent.copy(alpha = if (isDark) 0.2f else 0.14f))
                .border(BorderStroke(1.dp, accent.copy(alpha = 0.3f)), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(end = 38.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SquareCard(
    t: Track,
    size: Dp,
    onClick: () -> Unit
) {
    Column(
        Modifier
            .width(size)
            .clip(RoundedCornerShape(16.dp))
            .pressScale()
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.size(size)) {
            Artwork(t.uri, size, radius = 16.dp, px = 384)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = t.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = t.artist,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SectionHeader(
    text: String,
    badge: String? = null,
    action: String? = null,
    onAction: () -> Unit = {}
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        badge?.let {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Spacer(Modifier.weight(1f))
        action?.let {
            TextButton(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(it, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private val DATE_FORMAT = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue() = SimpleDateFormat("MM-dd", Locale.getDefault())
}

fun formatDate(ms: Long): String =
    (DATE_FORMAT.get() ?: SimpleDateFormat("MM-dd", Locale.getDefault())).format(Date(ms))

fun formatTime(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSeconds = safeMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun formatDurationLabel(durationMs: Long): String =
    if (durationMs > 0L) formatTime(durationMs) else "--:--"

fun formatSpokenDuration(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSeconds = safeMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    val parts = buildList {
        if (hours > 0L) add(if (hours == 1L) "1 hour" else "$hours hours")
        if (minutes > 0L) add(if (minutes == 1L) "1 minute" else "$minutes minutes")
        if (seconds > 0L || isEmpty()) add(if (seconds == 1L) "1 second" else "$seconds seconds")
    }
    return parts.joinToString(" ")
}

fun formatSeekAccessibilityDescription(positionMs: Long, durationMs: Long): String {
    if (durationMs <= 0L) return "Playback position, unknown duration"
    return "Playback position, ${formatSpokenDuration(positionMs)} of ${formatSpokenDuration(durationMs)}"
}

