package com.pulse.player.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.app
import com.pulse.player.data.ErrorCategory
import com.pulse.player.data.ErrorDispatcher
import com.pulse.player.data.db.ArtistStat
import com.pulse.player.data.db.TrackEntity
import com.pulse.player.data.settings.ShareCardTheme
import com.pulse.player.library.ListeningCalendarCalc
import com.pulse.player.library.ListeningCalendarModel
import com.pulse.player.library.RecapAggregator
import com.pulse.player.library.RecapAnalytics
import com.pulse.player.library.RecapRangeMode
import com.pulse.player.library.TrophyEvaluator
import com.pulse.player.library.WrappedStoryBuilder
import com.pulse.player.library.StreakStats
import com.pulse.player.playback.FocusTimerEngine
import com.pulse.player.playback.QuizSessionController
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.PulseTopBar
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@Immutable
data class RecapData(
    val totalMs: Long,
    val topTracks: List<Pair<TrackEntity, Int>>,
    val topArtists: List<ArtistStat>,
    val badges: List<String>,
    val analytics: RecapAnalytics
)

private val DAY_TITLE_FORMATTER = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.US)
private val SHORT_RANGE_FORMATTER = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
private val WEEK_SHORT_FORMATTER = DateTimeFormatter.ofPattern("MMM d", Locale.US)
private val MONTH_TITLE_FORMATTER = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)

@Composable
fun RecapScreen(vm: MainViewModel) {
    BackHandler { vm.back() }

    val ctx = LocalContext.current
    val db = ctx.app.db
    val scope = rememberCoroutineScope()
    val vmStreak by vm.streakDays.collectAsStateWithLifecycle()
    val historyRefreshNonce by vm.historyRefreshNonce.collectAsStateWithLifecycle()
    val shareCardTheme by vm.shareCardTheme.collectAsStateWithLifecycle()
    val pulseHaptics = rememberPulseHaptics()
    val accentArgb = MaterialTheme.colorScheme.primary.toArgb()

    val today = remember { LocalDate.now() }
    var rangeMode by remember { mutableStateOf(RecapRangeMode.MONTH) }
    var anchorDate by remember { mutableStateOf(today) }
    var customStart by remember { mutableStateOf(today.minusDays(29)) }
    var customEnd by remember { mutableStateOf(today) }
    var customPickerOpen by remember { mutableStateOf(false) }

    var recap by remember { mutableStateOf<RecapData?>(null) }
    var calendarModel by remember { mutableStateOf<ListeningCalendarModel?>(null) }
    var streakStats by remember { mutableStateOf(StreakStats(currentDays = vmStreak)) }
    var loading by remember { mutableStateOf(true) }
    var sharingCard by remember { mutableStateOf(false) }
    var storyOpen by remember { mutableStateOf(false) }
    val allTracks by vm.tracks.collectAsStateWithLifecycle()
    val tracksById = remember(allTracks) { allTracks.associateBy { it.id } }

    val periodBounds = remember(rangeMode, anchorDate, customStart, customEnd) {
        val zone = ZoneId.systemDefault()
        val (startDate, endDateInclusive, title) = when (rangeMode) {
            RecapRangeMode.DAY -> Triple(
                anchorDate,
                anchorDate,
                anchorDate.format(DAY_TITLE_FORMATTER)
            )
            RecapRangeMode.WEEK -> {
                val weekStart = anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val weekEnd = weekStart.plusDays(6)
                Triple(
                    weekStart,
                    weekEnd,
                    "${weekStart.format(WEEK_SHORT_FORMATTER)} – ${weekEnd.format(SHORT_RANGE_FORMATTER)}"
                )
            }
            RecapRangeMode.MONTH -> {
                val ym = YearMonth.from(anchorDate)
                Triple(
                    ym.atDay(1),
                    ym.atEndOfMonth(),
                    ym.format(MONTH_TITLE_FORMATTER)
                )
            }
            RecapRangeMode.YEAR -> {
                val y = anchorDate.year
                Triple(
                    LocalDate.of(y, 1, 1),
                    LocalDate.of(y, 12, 31),
                    "$y Year in Review"
                )
            }
            RecapRangeMode.CUSTOM -> {
                val (s, e) = if (customEnd.isBefore(customStart)) customEnd to customStart else customStart to customEnd
                Triple(
                    s,
                    e,
                    "${s.format(WEEK_SHORT_FORMATTER)} – ${e.format(SHORT_RANGE_FORMATTER)}"
                )
            }
        }
        val fromMs = startDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val toMs = endDateInclusive.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
        Triple(fromMs, toMs, title to endDateInclusive)
    }

    val fromMs = periodBounds.first
    val toMs = periodBounds.second
    val periodTitle = periodBounds.third.first
    val canStepNext = when (rangeMode) {
        RecapRangeMode.DAY -> anchorDate.isBefore(today)
        RecapRangeMode.WEEK -> anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(1) <= today
        RecapRangeMode.MONTH -> YearMonth.from(anchorDate).isBefore(YearMonth.from(today))
        RecapRangeMode.YEAR -> anchorDate.year < today.year
        RecapRangeMode.CUSTOM -> false
    }

    LaunchedEffect(rangeMode, fromMs, toMs, anchorDate, historyRefreshNonce) {
        loading = true
        try {
            val loaded = withContext(Dispatchers.IO) {
                val zone = ZoneId.systemDefault()
                val rawDays = db.stats().allPlayDays()
                val computedStreaks = RecapAggregator.computeStreaks(rawDays, LocalDate.now(zone))

                val total = db.stats().totalMs(fromMs, toMs)
                val computedRecap = if (total > 0) {
                    val top = db.stats().topTracks(fromMs, toMs, 5)
                    val events = db.stats().eventsBetween(fromMs, toMs)
                    val allIds = (top.map { it.trackId } + events.map { it.trackId }).distinct()
                    val tracksMap = if (allIds.isEmpty()) {
                        emptyMap()
                    } else {
                        allIds.chunked(400).flatMap { db.tracks().byIds(it) }.associateBy { it.id }
                    }
                    val analytics = RecapAggregator.aggregateRange(
                        mode = rangeMode,
                        fromMs = fromMs,
                        toMs = toMs,
                        events = events,
                        tracksById = tracksMap,
                        zoneId = zone,
                        anchorDate = anchorDate
                    )
                    val badges = buildList {
                        if (total >= 100 * 3_600_000L) add("100 Hours Club")
                        else if (total >= 10 * 3_600_000L) add("10+ Hours Club")
                        if (db.stats().nightMs(fromMs, toMs) >= total * 0.4) add("Night Owl")
                        if ((top.firstOrNull()?.plays ?: 0) >= 30) add("On Repeat")
                        else if ((top.firstOrNull()?.plays ?: 0) >= 15) add("Repeat Fan")
                        if (analytics.distinctTracks >= 100) add("Explorer")
                        if (computedStreaks.currentDays >= 7) add("${computedStreaks.currentDays}-Day Streak")
                    }
                    RecapData(
                        totalMs = total,
                        topTracks = top.mapNotNull { t -> tracksMap[t.trackId]?.let { it to t.plays } },
                        topArtists = db.stats().topArtists(fromMs, toMs, 5),
                        badges = badges,
                        analytics = analytics
                    )
                } else {
                    null
                }
                val nowDate = LocalDate.now(zone)
                val calStartDate = nowDate.minusDays((ListeningCalendarCalc.DEFAULT_DAYS - 1).toLong())
                val calFromMs = calStartDate.atStartOfDay(zone).toInstant().toEpochMilli()
                val calToMs = nowDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
                val calEvents = db.stats().eventsBetween(calFromMs, calToMs)
                val computedCalendar = ListeningCalendarCalc.build(
                    events = calEvents,
                    today = nowDate,
                    zoneId = zone,
                    windowDays = ListeningCalendarCalc.DEFAULT_DAYS
                )
                Triple(computedStreaks, computedRecap, computedCalendar)
            }
            streakStats = loaded.first
            recap = loaded.second
            calendarModel = loaded.third
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            streakStats = StreakStats(currentDays = vmStreak)
            recap = null
            ErrorDispatcher.post(
                ErrorCategory.STORAGE,
                "Unable to Load Listening Recap",
                t.message ?: "Failed to load recap statistics.",
                t.stackTraceToString()
            )
        } finally {
            loading = false
        }
    }

    val bottomInset = LocalBottomOverlayPadding.current
    val screenTitle = when (rangeMode) {
        RecapRangeMode.YEAR -> "Your Year"
        RecapRangeMode.MONTH -> "Monthly Recap"
        RecapRangeMode.WEEK -> "Weekly Recap"
        RecapRangeMode.DAY -> "Daily Recap"
        RecapRangeMode.CUSTOM -> "Custom Recap"
    }
    val heroHeader = when (rangeMode) {
        RecapRangeMode.YEAR -> "${anchorDate.year} LISTENING TIME"
        RecapRangeMode.DAY -> "TODAY'S LISTENING TIME"
        RecapRangeMode.WEEK -> "WEEKLY LISTENING TIME"
        else -> "TOTAL LISTENING TIME"
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PulseTopBar(
            title = screenTitle,
            onBack = vm::back,
            actions = {
                IconButton(
                    onClick = { storyOpen = true },
                    modifier = Modifier.size(48.dp).testTag("recap_play_story_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Play wrapped story replay",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = { vm.openJournal() },
                    modifier = Modifier.size(48.dp).testTag("recap_journal_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = "Open Song Moments Journal",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = { vm.go(Screen.ListeningHistory) },
                    modifier = Modifier.size(48.dp).testTag("recap_manage_history_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = "Manage & import listening history",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        )

        Box(Modifier.widthIn(max = 880.dp).fillMaxWidth()) {
            RecapRangeSelectorBar(
                mode = rangeMode,
                periodTitle = periodTitle,
                canStepNext = canStepNext,
            onSelectMode = { nextMode ->
                rangeMode = nextMode
                if (nextMode == RecapRangeMode.CUSTOM && customStart == customEnd) {
                    customStart = today.minusDays(29)
                    customEnd = today
                }
            },
            onPrev = {
                anchorDate = when (rangeMode) {
                    RecapRangeMode.DAY -> anchorDate.minusDays(1)
                    RecapRangeMode.WEEK -> anchorDate.minusWeeks(1)
                    RecapRangeMode.MONTH -> anchorDate.minusMonths(1)
                    RecapRangeMode.YEAR -> anchorDate.minusYears(1)
                    RecapRangeMode.CUSTOM -> anchorDate
                }
            },
            onNext = {
                if (canStepNext) {
                    anchorDate = when (rangeMode) {
                        RecapRangeMode.DAY -> anchorDate.plusDays(1)
                        RecapRangeMode.WEEK -> anchorDate.plusWeeks(1)
                        RecapRangeMode.MONTH -> anchorDate.plusMonths(1)
                        RecapRangeMode.YEAR -> anchorDate.plusYears(1)
                        RecapRangeMode.CUSTOM -> anchorDate
                    }
                }
            },
                onOpenCustomPicker = { customPickerOpen = true }
            )
        }

        val r = recap
        if (r == null || r.totalMs <= 0) {
            Box(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Headphones, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                    }
                    Text(
                        if (loading) "Loading recap…" else "No listening history for this period",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        if (streakStats.bestDays > 0) {
                            "Best streak: ${streakStats.bestDays} day(s) across ${streakStats.activeDays} active day(s). Pick another period or import scrobbles."
                        } else {
                            "Listen to some tracks and your statistics, top songs, and listening badges will appear here."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (!loading) {
                        OutlinedButton(
                            onClick = { vm.go(Screen.ListeningHistory) },
                            shape = CircleShape,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("recap_empty_manage_history_button")
                        ) {
                            Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Manage & Import History")
                        }
                    }
                    calendarModel?.takeIf { it.totalActiveDays > 0 }?.let { cal ->
                        Spacer(Modifier.size(8.dp))
                        ListeningCalendarCard(
                            calendar = cal,
                            tracksById = tracksById,
                            onPlayTrack = { track -> vm.playQueue(listOf(track), 0) },
                            modifier = Modifier.widthIn(max = 880.dp)
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 880.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInset + 16.dp),
                verticalArrangement = Arrangement.spacedBy(com.pulse.player.ui.theme.LocalTypographyComfort.current.spacingScale.sectionGapDp.dp)
            ) {
                item(key = "hero_recap_card") {
                    RecapHeroCard(
                        totalMs = r.totalMs,
                        streak = streakStats.currentDays,
                        periodLabel = heroHeader
                    )
                }

                item(key = "recap_streaks_and_chart") {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val hasChart = r.analytics.buckets.any { it.totalMs > 0L }
                        if (maxWidth >= 700.dp && hasChart) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(Modifier.weight(1f)) {
                                    RecapStreaksAndHighlightsCard(
                                        streak = streakStats,
                                        totalPlays = r.analytics.totalPlays,
                                        distinctTracks = r.analytics.distinctTracks,
                                        distinctArtists = r.analytics.distinctArtists,
                                        activeDaysInPeriod = r.analytics.activeDaysCount,
                                        mode = rangeMode
                                    )
                                }
                                Box(Modifier.weight(1f)) {
                                    RecapActivityChartCard(mode = rangeMode, analytics = r.analytics)
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                RecapStreaksAndHighlightsCard(
                                    streak = streakStats,
                                    totalPlays = r.analytics.totalPlays,
                                    distinctTracks = r.analytics.distinctTracks,
                                    distinctArtists = r.analytics.distinctArtists,
                                    activeDaysInPeriod = r.analytics.activeDaysCount,
                                    mode = rangeMode
                                )
                                if (hasChart) {
                                    RecapActivityChartCard(mode = rangeMode, analytics = r.analytics)
                                }
                            }
                        }
                    }
                }

                item(key = "recap_trophy_case") {
                    val focusSt by FocusTimerEngine.state.collectAsStateWithLifecycle()
                    val quizSt by QuizSessionController.state.collectAsStateWithLifecycle()
                    val favCount by vm.favoriteCount.collectAsStateWithLifecycle()
                    val trophies = remember(r, streakStats, focusSt.completedFocusSessions, quizSt.bestStreak, favCount) {
                        TrophyEvaluator.evaluate(
                            totalPlays = r.analytics.totalPlays,
                            bestStreakDays = streakStats.bestDays.coerceAtLeast(streakStats.currentDays),
                            distinctTracks = r.analytics.distinctTracks,
                            nightMinutes = (r.analytics.circadian.nightMs / 60_000L).toInt(),
                            morningMinutes = (r.analytics.circadian.morningMs / 60_000L).toInt(),
                            completedFocusSessions = focusSt.completedFocusSessions,
                            quizBestStreak = quizSt.bestStreak,
                            favoritesCount = favCount
                        )
                    }
                    TrophyCaseCard(trophies = trophies)
                }

                calendarModel?.let { cal ->
                    item(key = "recap_listening_calendar") {
                        ListeningCalendarCard(
                            calendar = cal,
                            tracksById = tracksById,
                            onPlayTrack = { track -> vm.playQueue(listOf(track), 0) }
                        )
                    }
                }

                if (r.analytics.circadian.totalMs > 0L || r.analytics.topGenres.isNotEmpty()) {
                    item(key = "recap_rhythm_genres") { RecapRhythmAndGenresCard(analytics = r.analytics) }
                }

                if (r.badges.isNotEmpty()) {
                    item(key = "recap_badges") { RecapBadgesSection(badges = r.badges) }
                }

                if (r.topTracks.isNotEmpty()) {
                    item(key = "recap_top_tracks") { RecapTopTracksCard(topTracks = r.topTracks) }
                }

                if (r.topArtists.isNotEmpty()) {
                    item(key = "recap_top_artists") { RecapTopArtistsCard(topArtists = r.topArtists) }
                }

                item(key = "share_recap") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Share Card Theme",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShareCardTheme.entries.forEach { option ->
                                FilterChip(
                                    selected = shareCardTheme == option,
                                    onClick = {
                                        pulseHaptics.tick()
                                        vm.setShareCardTheme(option)
                                    },
                                    label = { Text(option.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("recap_card_theme_${option.id}")
                                )
                            }
                        }
                        Button(
                            enabled = !sharingCard,
                            onClick = {
                                if (sharingCard) return@Button
                                sharingCard = true
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        runCatching {
                                            val file = renderRecapSharePng(
                                                ctx = ctx,
                                                periodTitle = periodTitle,
                                                r = r,
                                                streak = streakStats.currentDays,
                                                theme = shareCardTheme,
                                                accentArgb = accentArgb
                                            )
                                            FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
                                        }
                                    }
                                    sharingCard = false
                                    res.onSuccess { uri ->
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching {
                                            ctx.startActivity(Intent.createChooser(share, "Share Recap Card"))
                                        }.onFailure { err ->
                                            ErrorDispatcher.post(
                                                ErrorCategory.STORAGE,
                                                "Unable to share recap card",
                                                err.message ?: "No share app available.",
                                                err.stackTraceToString()
                                            )
                                            vm.snackbarMessage.value = "Unable to share recap card"
                                        }
                                    }.onFailure { err ->
                                        ErrorDispatcher.post(
                                            ErrorCategory.STORAGE,
                                            "Unable to share recap card",
                                            err.message ?: "Could not generate or share recap image.",
                                            err.stackTraceToString()
                                        )
                                        vm.snackbarMessage.value = "Unable to share recap card"
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(vertical = 8.dp)
                                .testTag("share_recap_button"),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.Share, null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (sharingCard) "Preparing Card…" else "Share Recap Card", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (customPickerOpen) {
        RecapCustomDateRangeDialog(
            initialStart = customStart,
            initialEnd = customEnd,
            onApply = { s, e ->
                customStart = s
                customEnd = e
                rangeMode = RecapRangeMode.CUSTOM
                customPickerOpen = false
            },
            onDismiss = { customPickerOpen = false }
        )
    }

    if (storyOpen) {
        val currentRecap = recap
        val slides = remember(currentRecap, streakStats, periodTitle) {
            if (currentRecap == null) {
                WrappedStoryBuilder.build(
                    periodTitle = periodTitle,
                    totalMs = 0L,
                    topTracks = emptyList(),
                    topArtists = emptyList(),
                    badges = emptyList(),
                    analytics = RecapAnalytics(
                        dailyPoints = emptyList(),
                        peakDayOfMonth = null,
                        peakDayMs = 0L,
                        activeDaysCount = 0,
                        circadian = com.pulse.player.library.CircadianBreakdown(0, 0, 0, 0),
                        topGenres = emptyList()
                    ),
                    streaks = streakStats
                )
            } else {
                WrappedStoryBuilder.build(
                    periodTitle = periodTitle,
                    totalMs = currentRecap.totalMs,
                    topTracks = currentRecap.topTracks,
                    topArtists = currentRecap.topArtists,
                    badges = currentRecap.badges,
                    analytics = currentRecap.analytics,
                    streaks = streakStats
                )
            }
        }
        WrappedStoryOverlay(
            slides = slides,
            onDismiss = { storyOpen = false }
        )
    }
}
