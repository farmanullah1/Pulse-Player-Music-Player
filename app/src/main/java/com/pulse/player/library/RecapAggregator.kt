package com.pulse.player.library

import androidx.compose.runtime.Immutable
import com.pulse.player.data.db.PlayEventEntity
import com.pulse.player.data.db.TrackEntity
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@Immutable
enum class RecapRangeMode(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Your Year"),
    CUSTOM("Custom")
}

@Immutable
data class DailyListenPoint(
    val dayOfMonth: Int,
    val totalMs: Long
)

@Immutable
data class ActivityBucket(
    val label: String,
    val totalMs: Long
)

@Immutable
data class StreakStats(
    val currentDays: Int = 0,
    val bestDays: Int = 0,
    val activeDays: Int = 0,
    val lastPlayDate: LocalDate? = null
)

@Immutable
data class CircadianBreakdown(
    val morningMs: Long,   // 05:00 - 11:59
    val afternoonMs: Long, // 12:00 - 16:59
    val eveningMs: Long,   // 17:00 - 21:59
    val nightMs: Long      // 22:00 - 04:59
) {
    val totalMs: Long get() = morningMs + afternoonMs + eveningMs + nightMs

    fun dominantLabel(): String {
        val maxVal = maxOf(morningMs, afternoonMs, eveningMs, nightMs)
        if (maxVal <= 0L) return "Balanced Listener"
        return when (maxVal) {
            morningMs -> "Morning Riser (5AM–12PM)"
            afternoonMs -> "Afternoon Groove (12PM–5PM)"
            eveningMs -> "Evening Unwind (5PM–10PM)"
            else -> "Night Owl (10PM–5AM)"
        }
    }
}

@Immutable
data class GenreListenStat(
    val genre: String,
    val totalMs: Long,
    val plays: Int
)

@Immutable
data class RecapAnalytics(
    val dailyPoints: List<DailyListenPoint>,
    val peakDayOfMonth: Int?,
    val peakDayMs: Long,
    val activeDaysCount: Int,
    val circadian: CircadianBreakdown,
    val topGenres: List<GenreListenStat>,
    val buckets: List<ActivityBucket> = emptyList(),
    val peakBucketLabel: String? = null,
    val peakBucketMs: Long = 0L,
    val totalPlays: Int = 0,
    val distinctTracks: Int = 0,
    val distinctArtists: Int = 0
)

object RecapAggregator {
    private val SHORT_DAY_FORMATTER = DateTimeFormatter.ofPattern("MMM d", Locale.US)

    fun aggregate(
        month: YearMonth,
        events: List<PlayEventEntity>,
        tracksById: Map<String, TrackEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): RecapAnalytics {
        val fromMs = month.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val toMs = month.plusMonths(1).atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        return aggregateRange(
            mode = RecapRangeMode.MONTH,
            fromMs = fromMs,
            toMs = toMs,
            events = events,
            tracksById = tracksById,
            zoneId = zoneId,
            anchorDate = month.atDay(1)
        )
    }

    fun aggregateRange(
        mode: RecapRangeMode,
        fromMs: Long,
        toMs: Long,
        events: List<PlayEventEntity>,
        tracksById: Map<String, TrackEntity>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        anchorDate: LocalDate = Instant.ofEpochMilli(fromMs).atZone(zoneId).toLocalDate()
    ): RecapAnalytics {
        val month = YearMonth.from(anchorDate)
        val daysInMonth = month.lengthOfMonth()
        val monthDailyMs = LongArray(daysInMonth + 1)

        val hourlyMs = LongArray(24)
        val weekStart = Instant.ofEpochMilli(fromMs).atZone(zoneId).toLocalDate()
        val weeklyMs = LongArray(7)
        val yearlyMs = LongArray(12)

        val customStartDate = Instant.ofEpochMilli(fromMs).atZone(zoneId).toLocalDate()
        val customEndDate = Instant.ofEpochMilli(toMs).atZone(zoneId).toLocalDate()
        val customSpanDays = (ChronoUnit.DAYS.between(customStartDate, customEndDate) + 1L).coerceAtLeast(1L)
        val customDailyMs = if (mode == RecapRangeMode.CUSTOM && customSpanDays <= 45L) {
            LongArray(customSpanDays.toInt())
        } else {
            LongArray(0)
        }
        val customMonthlyBuckets = linkedMapOf<YearMonth, Long>()

        var morning = 0L
        var afternoon = 0L
        var evening = 0L
        var night = 0L
        var totalPlays = 0
        val activeDates = HashSet<LocalDate>()
        val distinctTrackIds = HashSet<String>()
        val distinctArtists = HashSet<String>()
        val genreTotals = LinkedHashMap<String, Pair<Long, Int>>()

        for (ev in events) {
            if (!ev.counted || ev.listenedMs <= 0L) continue
            val zdt = Instant.ofEpochMilli(ev.playedAtMs).atZone(zoneId)
            val date = zdt.toLocalDate()

            totalPlays++
            activeDates += date
            distinctTrackIds += ev.trackId

            if (date.year == month.year && date.monthValue == month.monthValue) {
                val dom = date.dayOfMonth
                if (dom in 1..daysInMonth) {
                    monthDailyMs[dom] += ev.listenedMs
                }
            }

            when (mode) {
                RecapRangeMode.DAY -> {
                    val hr = zdt.hour.coerceIn(0, 23)
                    hourlyMs[hr] += ev.listenedMs
                }
                RecapRangeMode.WEEK -> {
                    val dayIdx = ChronoUnit.DAYS.between(weekStart, date).toInt()
                    if (dayIdx in 0..6) weeklyMs[dayIdx] += ev.listenedMs
                }
                RecapRangeMode.MONTH -> Unit
                RecapRangeMode.YEAR -> {
                    if (date.year == anchorDate.year) {
                        val mIdx = (date.monthValue - 1).coerceIn(0, 11)
                        yearlyMs[mIdx] += ev.listenedMs
                    }
                }
                RecapRangeMode.CUSTOM -> {
                    if (customDailyMs.isNotEmpty()) {
                        val idx = ChronoUnit.DAYS.between(customStartDate, date).toInt()
                        if (idx in customDailyMs.indices) customDailyMs[idx] += ev.listenedMs
                    } else {
                        val ym = YearMonth.from(date)
                        customMonthlyBuckets[ym] = (customMonthlyBuckets[ym] ?: 0L) + ev.listenedMs
                    }
                }
            }

            when (zdt.hour) {
                in 5..11 -> morning += ev.listenedMs
                in 12..16 -> afternoon += ev.listenedMs
                in 17..21 -> evening += ev.listenedMs
                else -> night += ev.listenedMs
            }

            val track = tracksById[ev.trackId]
            val rawArtist = track?.artist?.trim().orEmpty()
            if (rawArtist.isNotBlank() && !rawArtist.equals("Unknown Artist", ignoreCase = true)) {
                distinctArtists += rawArtist.lowercase()
            }
            val rawGenre = track?.genre?.trim().orEmpty()
            if (rawGenre.isNotBlank()) {
                val splitGenres = ArtistParser.splitGenres(rawGenre).ifEmpty { listOf(rawGenre) }
                for (g in splitGenres) {
                    val prev = genreTotals[g] ?: (0L to 0)
                    genreTotals[g] = (prev.first + ev.listenedMs) to (prev.second + 1)
                }
            }
        }

        val dailyPoints = (1..daysInMonth).map { day ->
            DailyListenPoint(dayOfMonth = day, totalMs = monthDailyMs[day])
        }
        val peakMonthDay = dailyPoints.maxByOrNull { it.totalMs }

        val buckets: List<ActivityBucket> = when (mode) {
            RecapRangeMode.DAY -> (0..23).map { h ->
                ActivityBucket(label = String.format(Locale.US, "%02d:00", h), totalMs = hourlyMs[h])
            }
            RecapRangeMode.WEEK -> (0..6).map { offset ->
                val d = weekStart.plusDays(offset.toLong())
                ActivityBucket(
                    label = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US),
                    totalMs = weeklyMs[offset]
                )
            }
            RecapRangeMode.MONTH -> dailyPoints.map { pt ->
                ActivityBucket(label = "Day ${pt.dayOfMonth}", totalMs = pt.totalMs)
            }
            RecapRangeMode.YEAR -> (1..12).map { m ->
                val mName = java.time.Month.of(m).getDisplayName(TextStyle.SHORT, Locale.US)
                ActivityBucket(label = mName, totalMs = yearlyMs[m - 1])
            }
            RecapRangeMode.CUSTOM -> {
                if (customDailyMs.isNotEmpty()) {
                    customDailyMs.indices.map { i ->
                        val d = customStartDate.plusDays(i.toLong())
                        ActivityBucket(label = d.format(SHORT_DAY_FORMATTER), totalMs = customDailyMs[i])
                    }
                } else {
                    val startYm = YearMonth.from(customStartDate)
                    val endYm = YearMonth.from(customEndDate)
                    buildList {
                        var cursor = startYm
                        while (!cursor.isAfter(endYm)) {
                            val label = cursor.month.getDisplayName(TextStyle.SHORT, Locale.US) + " '" + (cursor.year % 100).toString().padStart(2, '0')
                            add(ActivityBucket(label = label, totalMs = customMonthlyBuckets[cursor] ?: 0L))
                            cursor = cursor.plusMonths(1)
                        }
                    }
                }
            }
        }

        val peakBucket = buckets.maxByOrNull { it.totalMs }?.takeIf { it.totalMs > 0L }
        val activeDays = if (mode == RecapRangeMode.MONTH) dailyPoints.count { it.totalMs > 0L } else activeDates.size

        val topGenres = genreTotals.entries
            .map { GenreListenStat(genre = it.key, totalMs = it.value.first, plays = it.value.second) }
            .sortedByDescending { it.totalMs }
            .take(5)

        return RecapAnalytics(
            dailyPoints = dailyPoints,
            peakDayOfMonth = peakMonthDay?.takeIf { it.totalMs > 0L }?.dayOfMonth,
            peakDayMs = peakMonthDay?.totalMs ?: 0L,
            activeDaysCount = activeDays,
            circadian = CircadianBreakdown(morning, afternoon, evening, night),
            topGenres = topGenres,
            buckets = buckets,
            peakBucketLabel = peakBucket?.label,
            peakBucketMs = peakBucket?.totalMs ?: 0L,
            totalPlays = totalPlays,
            distinctTracks = distinctTrackIds.size,
            distinctArtists = distinctArtists.size
        )
    }

    fun computeStreaks(
        rawDayStrings: List<String>,
        today: LocalDate = LocalDate.now()
    ): StreakStats {
        if (rawDayStrings.isEmpty()) return StreakStats()
        val dates = rawDayStrings.asSequence()
            .mapNotNull { runCatching { LocalDate.parse(it.trim()) }.getOrNull() }
            .distinct()
            .sorted()
            .toList()
        if (dates.isEmpty()) return StreakStats()

        var best = 1
        var run = 1
        for (i in 1 until dates.size) {
            if (dates[i - 1].plusDays(1) == dates[i]) {
                run++
                if (run > best) best = run
            } else {
                run = 1
            }
        }

        val daySet = dates.toHashSet()
        val last = dates.last()
        val startCheck = when {
            today in daySet -> today
            today.minusDays(1) in daySet -> today.minusDays(1)
            else -> null
        }
        var current = 0
        if (startCheck != null) {
            var cursor: LocalDate = startCheck
            while (cursor in daySet) {
                current++
                cursor = cursor.minusDays(1)
            }
        }

        return StreakStats(
            currentDays = current,
            bestDays = best,
            activeDays = dates.size,
            lastPlayDate = last
        )
    }
}
