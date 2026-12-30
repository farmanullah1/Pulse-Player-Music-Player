package com.pulse.player.library

import androidx.compose.runtime.Immutable
import com.pulse.player.data.db.PlayEventEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Immutable
data class CalendarDayBucket(
    val date: LocalDate,
    val totalMs: Long,
    val intensityTier: Int, // 0..4
    val playCount: Int,
    val trackPlayCounts: Map<String, Int>
)

@Immutable
data class ListeningCalendarModel(
    val days: List<CalendarDayBucket>, // oldest -> newest (84 days = 12 weeks)
    val totalActiveDays: Int,
    val peakDay: CalendarDayBucket?,
    val maxDayMs: Long
)

object ListeningCalendarCalc {
    const val DEFAULT_DAYS = 84

    fun build(
        events: List<PlayEventEntity>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        windowDays: Int = DEFAULT_DAYS
    ): ListeningCalendarModel {
        val safeWindow = windowDays.coerceIn(7, 365)
        val startDate = today.minusDays((safeWindow - 1).toLong())
        val totals = HashMap<LocalDate, Long>()
        val counts = HashMap<LocalDate, Int>()
        val tracksByDay = HashMap<LocalDate, HashMap<String, Int>>()

        events.forEach { ev ->
            if (!ev.counted) return@forEach
            val date = Instant.ofEpochMilli(ev.playedAtMs).atZone(zoneId).toLocalDate()
            if (date.isBefore(startDate) || date.isAfter(today)) return@forEach
            totals[date] = (totals[date] ?: 0L) + ev.listenedMs.coerceAtLeast(0L)
            counts[date] = (counts[date] ?: 0) + 1
            val dayTracks = tracksByDay.getOrPut(date) { HashMap() }
            dayTracks[ev.trackId] = (dayTracks[ev.trackId] ?: 0) + 1
        }

        val maxMs = totals.values.maxOrNull() ?: 0L
        val buckets = (0 until safeWindow).map { offset ->
            val date = startDate.plusDays(offset.toLong())
            val ms = totals[date] ?: 0L
            CalendarDayBucket(
                date = date,
                totalMs = ms,
                intensityTier = intensityTierFor(ms, maxMs),
                playCount = counts[date] ?: 0,
                trackPlayCounts = tracksByDay[date]?.toMap().orEmpty()
            )
        }

        val activeDays = buckets.count { it.totalMs > 0L }
        val peak = buckets.maxByOrNull { it.totalMs }?.takeIf { it.totalMs > 0L }
        return ListeningCalendarModel(
            days = buckets,
            totalActiveDays = activeDays,
            peakDay = peak,
            maxDayMs = maxMs
        )
    }

    fun intensityTierFor(dayMs: Long, maxDayMs: Long): Int {
        if (dayMs <= 0L || maxDayMs <= 0L) return 0
        val ratio = dayMs.toFloat() / maxDayMs.toFloat()
        return when {
            ratio >= 0.75f -> 4
            ratio >= 0.45f -> 3
            ratio >= 0.20f -> 2
            else -> 1
        }
    }
}
