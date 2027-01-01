package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.buildListeningCalendarDays
import com.pulse.player.ui.util.filterOnThisDayMatches
import com.pulse.player.ui.util.formatTotalDurationCompact
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.HistoryEventItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HEATMAP_DATE_FMT = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)

@Composable
internal fun ListeningStreakHeatmapCard(
    events: List<HistoryEventItem>,
    streakDays: Int
) {
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zone) }
    val haptics = rememberPulseHaptics()

    val calendarDays = remember(events, today) {
        val pairs = events.map { ev ->
            val day = Instant.ofEpochMilli(ev.playedAtMs).atZone(zone).toLocalDate().toEpochDay()
            day to ev.listenedMs.coerceAtLeast(0L)
        }
        buildListeningCalendarDays(pairs, todayEpochDay = today.toEpochDay(), days = 28)
    }
    val activeDaysCount = remember(calendarDays) { calendarDays.count { it.playCount > 0 } }
    var selectedDayEpoch by remember { mutableStateOf<Long?>(null) }
    val selectedDay = remember(calendarDays, selectedDayEpoch) {
        selectedDayEpoch?.let { target -> calendarDays.firstOrNull { it.epochDay == target } }
            ?: calendarDays.lastOrNull()
    }

    val cardSpec = com.pulse.player.ui.components.pulseCardStyleSpec()
    Surface(
        shape = MaterialTheme.shapes.large,
        color = cardSpec.containerColor,
        border = cardSpec.border,
        tonalElevation = cardSpec.elevation,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_streak_heatmap_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "28-Day Streak Calendar",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$activeDaysCount of 28 active days",
                            style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${streakDays}d streak",
                            style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                calendarDays.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        week.forEach { day ->
                            val isSelected = selectedDay?.epochDay == day.epochDay
                            val cellColor = when (day.intensityLevel) {
                                0 -> MaterialTheme.colorScheme.surfaceContainerLow
                                1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.48f)
                                3 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                                else -> MaterialTheme.colorScheme.primary
                            }
                            val dayLabel = LocalDate.ofEpochDay(day.epochDay).dayOfMonth.toString()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.15f)
                                    .heightIn(min = 34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(cellColor)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.5.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        haptics.tick()
                                        selectedDayEpoch = day.epochDay
                                    }
                                    .testTag("history_heatmap_day_${day.epochDay}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayLabel,
                                    style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                    fontWeight = if (day.playCount > 0) FontWeight.Bold else FontWeight.Normal,
                                    color = if (day.intensityLevel >= 3) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = if (day.playCount > 0) 0.92f else 0.5f)
                                )
                            }
                        }
                    }
                }
            }

            if (selectedDay != null) {
                val dateLabel = LocalDate.ofEpochDay(selectedDay.epochDay).format(HEATMAP_DATE_FMT)
                val durStr = if (selectedDay.totalListenedMs > 0L) {
                    " · ${formatTotalDurationCompact(selectedDay.totalListenedMs)}"
                } else ""
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$dateLabel — ${selectedDay.playCount} ${if (selectedDay.playCount == 1) "play" else "plays"}$durStr",
                        style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Less", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        listOf(0.15f, 0.35f, 0.65f, 1f).forEach { alpha ->
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha))
                            )
                        }
                        Text("More", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
internal fun OnThisDayHistoryCard(
    events: List<HistoryEventItem>,
    onPlayTrack: (String) -> Unit
) {
    if (events.isEmpty()) return
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zone) }

    val (cardTitle, cardSubtitle, featured) = remember(events, today) {
        val exact = filterOnThisDayMatches(
            items = events,
            todayMonth = today.monthValue,
            todayDay = today.dayOfMonth,
            todayYear = today.year
        ) { ev ->
            val d = Instant.ofEpochMilli(ev.playedAtMs).atZone(zone).toLocalDate()
            Triple(d.year, d.monthValue, d.dayOfMonth)
        }.distinctBy { it.trackId }.take(3)

        if (exact.isNotEmpty()) {
            val firstYear = Instant.ofEpochMilli(exact.first().playedAtMs).atZone(zone).year
            val yearsAgo = (today.year - firstYear).coerceAtLeast(1)
            Triple(
                "On This Day",
                "From $yearsAgo ${if (yearsAgo == 1) "year" else "years"} ago on ${today.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))}",
                exact
            )
        } else {
            val groupedByDay = events.groupBy { ev ->
                Instant.ofEpochMilli(ev.playedAtMs).atZone(zone).toLocalDate()
            }
            val peakEntry = groupedByDay.maxByOrNull { (_, list) -> list.size }
            if (peakEntry != null && peakEntry.value.size >= 2) {
                Triple(
                    "Peak Day Flashback",
                    "${peakEntry.key.format(HEATMAP_DATE_FMT)} · ${peakEntry.value.size} plays",
                    peakEntry.value.distinctBy { it.trackId }.take(3)
                )
            } else {
                Triple("", "", emptyList())
            }
        }
    }

    if (featured.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.48f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_on_this_day_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.HistoryEdu,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = cardTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = cardSubtitle,
                        style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            featured.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.8f))
                        .clickable { onPlayTrack(item.trackId) }
                        .padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Artwork(
                        uri = item.artworkUri,
                        size = 42.dp,
                        radius = 10.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.artist,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onPlayTrack(item.trackId) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = "Play ${item.title}",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
