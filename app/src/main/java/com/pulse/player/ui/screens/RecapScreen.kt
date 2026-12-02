package com.pulse.player.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.pulse.player.library.RecapAggregator
import com.pulse.player.library.RecapAnalytics
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.PulseTopBar
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Immutable
data class RecapData(
    val totalMs: Long,
    val topTracks: List<Pair<TrackEntity, Int>>,
    val topArtists: List<ArtistStat>,
    val badges: List<String>,
    val analytics: RecapAnalytics
)

@Composable
fun RecapScreen(vm: MainViewModel) {
    BackHandler { vm.back() }

    val ctx = LocalContext.current
    val db = ctx.app.db
    val scope = rememberCoroutineScope()
    val streak by vm.streakDays.collectAsStateWithLifecycle()
    val historyRefreshNonce by vm.historyRefreshNonce.collectAsStateWithLifecycle()
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var recap by remember { mutableStateOf<RecapData?>(null) }
    var loading by remember { mutableStateOf(true) }
    var sharingCard by remember { mutableStateOf(false) }

    LaunchedEffect(currentMonth, historyRefreshNonce) {
        loading = true
        withContext(Dispatchers.IO) {
            val zone = ZoneId.systemDefault()
            val from = currentMonth.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val to = currentMonth.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
            val total = db.stats().totalMs(from, to)
            if (total > 0) {
                val top = db.stats().topTracks(from, to, 5)
                val events = db.stats().eventsBetween(from, to)
                val allIds = (top.map { it.trackId } + events.map { it.trackId }).distinct()
                val tracksMap = if (allIds.isEmpty()) {
                    emptyMap()
                } else {
                    allIds.chunked(400).flatMap { db.tracks().byIds(it) }.associateBy { it.id }
                }
                val analytics = RecapAggregator.aggregate(currentMonth, events, tracksMap, zone)
                val badges = buildList {
                    if (total >= 100 * 3_600_000L) add("100 Hours Club")
                    else if (total >= 10 * 3_600_000L) add("10+ Hours Club")
                    if (db.stats().nightMs(from, to) >= total * 0.4) add("Night Owl")
                    if ((top.firstOrNull()?.plays ?: 0) >= 30) add("On Repeat")
                    else if ((top.firstOrNull()?.plays ?: 0) >= 15) add("Repeat Fan")
                    val distinctCount = db.stats().topTracks(from, to, 101).size
                    if (distinctCount >= 100) add("Explorer")
                }
                recap = RecapData(
                    totalMs = total,
                    topTracks = top.mapNotNull { t -> tracksMap[t.trackId]?.let { it to t.plays } },
                    topArtists = db.stats().topArtists(from, to, 5),
                    badges = badges,
                    analytics = analytics
                )
            } else {
                recap = null
            }
            loading = false
        }
    }

    val bottomInset = LocalBottomOverlayPadding.current

    Column(Modifier.fillMaxSize()) {
        PulseTopBar(
            title = "Monthly Recap",
            onBack = vm::back,
            actions = {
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

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.ChevronLeft, "Previous month", tint = MaterialTheme.colorScheme.onSurface)
            }
            Text(
                text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.ChevronRight, "Next month", tint = MaterialTheme.colorScheme.onSurface)
            }
        }

        val r = recap
        if (r == null || r.totalMs <= 0) {
            Box(
                Modifier
                    .fillMaxSize()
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
                        if (loading) "Loading recap…" else "No listening history for this month",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Listen to some tracks and your statistics, top songs, and listening badges will appear here.",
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
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInset + 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "hero_recap_card") { RecapHeroCard(totalMs = r.totalMs, streak = streak) }

                if (r.analytics.dailyPoints.any { it.totalMs > 0L }) {
                    item(key = "recap_daily_chart") { RecapDailyActivityCard(analytics = r.analytics) }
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
                    Button(
                        enabled = !sharingCard,
                        onClick = {
                            if (sharingCard) return@Button
                            sharingCard = true
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val file = renderRecapSharePng(ctx, currentMonth, r, streak)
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
                                    ctx.startActivity(Intent.createChooser(share, "Share Monthly Recap"))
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
