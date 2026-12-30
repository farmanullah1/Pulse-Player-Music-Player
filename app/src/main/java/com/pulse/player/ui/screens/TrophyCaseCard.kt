package com.pulse.player.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulse.player.library.TrophyProgress
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.TabularMono

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TrophyCaseCard(
    trophies: List<TrophyProgress>,
    modifier: Modifier = Modifier
) {
    var selected by remember { mutableStateOf<TrophyProgress?>(null) }
    val unlockedCount = remember(trophies) { trophies.count { it.unlocked } }
    val primary = MaterialTheme.colorScheme.primary
    val gold = Color(0xFFFFB74D)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("trophy_case_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = gold,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Achievement Trophy Case",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$unlockedCount of ${trophies.size} unlocked offline",
                        style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = 4,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                trophies.forEach { trophy ->
                    TrophyBadgeTile(
                        trophy = trophy,
                        ringColor = if (trophy.unlocked) gold else primary,
                        modifier = Modifier.weight(1f),
                        onClick = { selected = trophy }
                    )
                }
            }
        }
    }

    selected?.let { t ->
        AlertDialog(
            onDismissRequest = { selected = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            icon = {
                Icon(
                    imageVector = trophyIcon(t.iconKey),
                    contentDescription = null,
                    tint = if (t.unlocked) gold else primary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = if (t.unlocked) "${t.title} · Unlocked!" else t.title,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(t.description, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Progress: ${t.current} / ${t.target}",
                        style = MaterialTheme.typography.labelLarge.merge(TabularMono),
                        color = if (t.unlocked) gold else primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { selected = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Got it") }
            }
        )
    }
}

@Composable
private fun TrophyBadgeTile(
    trophy: TrophyProgress,
    ringColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val animatedFrac by animateFloatAsState(
        targetValue = trophy.progress,
        animationSpec = tween(if (reducedMotion) 0 else 480),
        label = "trophy_ring_${trophy.id}"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (trophy.unlocked) ringColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (trophy.unlocked) 1.dp else 0.75.dp,
            color = if (trophy.unlocked) ringColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = modifier
            .heightIn(min = 84.dp)
            .testTag("trophy_tile_${trophy.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier.size(38.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val stroke = 3.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = (animatedFrac * 360f).coerceAtLeast(if (trophy.current > 0) 12f else 0f),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Icon(
                    imageVector = trophyIcon(trophy.iconKey),
                    contentDescription = trophy.title,
                    tint = if (trophy.unlocked) ringColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = trophy.title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (trophy.unlocked) FontWeight.Bold else FontWeight.Medium,
                color = if (trophy.unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun trophyIcon(key: String): ImageVector = when (key) {
    "streak" -> Icons.Rounded.LocalFireDepartment
    "crown" -> Icons.Rounded.EmojiEvents
    "night" -> Icons.Rounded.Bedtime
    "sun" -> Icons.Rounded.WbSunny
    "explore" -> Icons.Rounded.Explore
    "timer" -> Icons.Rounded.Timer
    "star" -> Icons.Rounded.Star
    else -> Icons.Rounded.MusicNote
}
