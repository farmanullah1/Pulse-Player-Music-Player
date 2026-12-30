package com.pulse.player.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulse.player.library.CalendarDayBucket
import com.pulse.player.library.ListeningCalendarModel
import com.pulse.player.playback.Track
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.rememberPulseHaptics
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val CALENDAR_DAY_FMT = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)

@Composable
internal fun ListeningCalendarCard(
    calendar: ListeningCalendarModel,
    tracksById: Map<String, Track>,
    onPlayTrack: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    if (calendar.days.isEmpty()) return
    val haptics = rememberPulseHaptics()
    val primary = MaterialTheme.colorScheme.primary
    val baseCell = MaterialTheme.colorScheme.surfaceContainerHighest
    var selectedDate by remember(calendar.days.lastOrNull()?.date) {
        mutableStateOf<LocalDate?>(calendar.peakDay?.date ?: calendar.days.lastOrNull()?.date)
    }

    val weeks = remember(calendar.days) { calendar.days.chunked(7) }
    val selectedBucket: CalendarDayBucket? = remember(selectedDate, calendar.days) {
        selectedDate?.let { d -> calendar.days.firstOrNull { it.date == d } }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("listening_calendar_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Listening Calendar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${calendar.totalActiveDays} active days in last 12 weeks",
                        style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("Less", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf(0, 1, 2, 3, 4).forEach { tier ->
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (tier == 0) baseCell else primary.copy(alpha = tierAlpha(tier))
                                )
                        )
                    }
                    Text("More", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                weeks.forEach { weekDays ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        weekDays.forEach { day ->
                            val isSelected = selectedDate == day.date
                            val dayMins = (day.totalMs / 60_000L).toInt()
                            val dayDesc = if (day.playCount == 0) {
                                "${day.date.format(CALENDAR_DAY_FMT)}, no plays"
                            } else {
                                "${day.date.format(CALENDAR_DAY_FMT)}, $dayMins minutes, ${day.playCount} plays"
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (day.intensityTier == 0) baseCell
                                        else primary.copy(alpha = tierAlpha(day.intensityTier))
                                    )
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(6.dp))
                                        } else Modifier
                                    )
                                    .semantics { contentDescription = dayDesc }
                                    .clickable {
                                        haptics.tick()
                                        selectedDate = day.date
                                    }
                                    .testTag("calendar_day_${day.date}")
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = selectedBucket != null) {
                selectedBucket?.let { bucket ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calendar_selected_day_panel")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val mins = (bucket.totalMs / 60_000L).toInt()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = bucket.date.format(CALENDAR_DAY_FMT),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (bucket.playCount == 0) "Quiet day" else "$mins min · ${bucket.playCount} plays",
                                    style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                                    color = primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (bucket.trackPlayCounts.isNotEmpty()) {
                                val topEntries = bucket.trackPlayCounts.entries
                                    .sortedByDescending { it.value }
                                    .take(4)
                                topEntries.forEach { (trackId, count) ->
                                    val track = tracksById[trackId]
                                    if (track != null) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                .clickable { onPlayTrack(track) }
                                                .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    text = track.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${track.artist} · ${count}×",
                                                    style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(onClick = { onPlayTrack(track) }) {
                                                Icon(
                                                    Icons.Rounded.PlayArrow,
                                                    contentDescription = "Play ${track.title}",
                                                    tint = primary
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "No songs logged on this date.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun tierAlpha(tier: Int): Float = when (tier) {
    1 -> 0.25f
    2 -> 0.48f
    3 -> 0.74f
    4 -> 1.0f
    else -> 0.0f
}
