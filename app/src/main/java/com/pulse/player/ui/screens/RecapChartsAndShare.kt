package com.pulse.player.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulse.player.data.settings.ShareCardTheme
import com.pulse.player.library.ActivityBucket
import com.pulse.player.library.RecapAnalytics
import com.pulse.player.library.RecapRangeMode
import com.pulse.player.ui.theme.TabularMono
import java.io.File

@Composable
internal fun RecapActivityChartCard(
    mode: RecapRangeMode,
    analytics: RecapAnalytics
) {
    val buckets: List<ActivityBucket> = remember(analytics) {
        analytics.buckets.ifEmpty {
            analytics.dailyPoints.map { ActivityBucket("Day ${it.dayOfMonth}", it.totalMs) }
        }
    }
    val maxBucketMs = remember(buckets) {
        (buckets.maxOfOrNull { it.totalMs } ?: 1L).coerceAtLeast(1L)
    }
    val barPrimary = MaterialTheme.colorScheme.primary
    val barTrack = MaterialTheme.colorScheme.surfaceVariant
    val gridLine = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    val chartTitle = when (mode) {
        RecapRangeMode.DAY -> "Hourly Listening Activity"
        RecapRangeMode.WEEK -> "Daily Listening This Week"
        RecapRangeMode.MONTH -> "Daily Listening Activity"
        RecapRangeMode.YEAR -> "Monthly Listening Across Year"
        RecapRangeMode.CUSTOM -> "Activity Over Selected Range"
    }

    val summaryLine = buildString {
        if (mode != RecapRangeMode.DAY) {
            append("${analytics.activeDaysCount} active days")
        } else {
            append("${analytics.totalPlays} plays today")
        }
        analytics.peakBucketLabel?.let { label ->
            val mins = (analytics.peakBucketMs / 60_000L).coerceAtLeast(1L)
            append(" · Peak $label (${mins}m)")
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recap_daily_activity_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    chartTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = summaryLine,
                    style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            ComposeCanvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .testTag("recap_daily_bar_canvas")
            ) {
                if (size.width <= 1f || size.height <= 1f) return@ComposeCanvas
                val count = buckets.size.coerceAtLeast(1)
                val slotW = size.width / count.toFloat()
                val barW = (slotW * 0.62f).coerceAtLeast(3f)
                val topPad = 8.dp.toPx()
                val bottomPad = 6.dp.toPx()
                val usableH = (size.height - topPad - bottomPad).coerceAtLeast(12f)

                drawLine(
                    color = gridLine,
                    start = Offset(0f, size.height - bottomPad),
                    end = Offset(size.width, size.height - bottomPad),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = gridLine,
                    start = Offset(0f, topPad + usableH * 0.5f),
                    end = Offset(size.width, topPad + usableH * 0.5f),
                    strokeWidth = 0.75.dp.toPx()
                )

                buckets.forEachIndexed { idx, bucket ->
                    val x = idx * slotW + (slotW - barW) / 2f
                    drawRoundRect(
                        color = barTrack.copy(alpha = 0.35f),
                        topLeft = Offset(x, topPad),
                        size = Size(barW, usableH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                    if (bucket.totalMs > 0L) {
                        val frac = (bucket.totalMs.toFloat() / maxBucketMs.toFloat()).coerceIn(0.08f, 1f)
                        val h = usableH * frac
                        val isPeak = bucket.label == analytics.peakBucketLabel
                        drawRoundRect(
                            color = if (isPeak) barPrimary else barPrimary.copy(alpha = 0.76f),
                            topLeft = Offset(x, size.height - bottomPad - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }
            }

            if (buckets.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(buckets.first().label, style = MaterialTheme.typography.labelSmall.merge(TabularMono), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (buckets.size >= 3) {
                        Text(buckets[buckets.size / 2].label, style = MaterialTheme.typography.labelSmall.merge(TabularMono), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(buckets.last().label, style = MaterialTheme.typography.labelSmall.merge(TabularMono), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RecapRhythmAndGenresCard(analytics: RecapAnalytics) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recap_rhythm_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (analytics.circadian.totalMs > 0L) {
                val c = analytics.circadian
                val totalCircadian = c.totalMs.coerceAtLeast(1L)
                Text(
                    "Listening Rhythm",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    c.dominantLabel(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                listOf(
                    "Morning (5AM–12PM)" to c.morningMs,
                    "Afternoon (12–5PM)" to c.afternoonMs,
                    "Evening (5–10PM)" to c.eveningMs,
                    "Night (10PM–5AM)" to c.nightMs
                ).forEach { (slotLabel, ms) ->
                    val frac = (ms.toFloat() / totalCircadian.toFloat()).coerceIn(0f, 1f)
                    val mins = ms / 60_000L
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(slotLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "${(frac * 100).toInt()}% · ${mins}m",
                                style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { frac.coerceAtLeast(if (ms > 0L) 0.04f else 0f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surface
                        )
                    }
                }
            }

            if (analytics.topGenres.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "Top Genres",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    analytics.topGenres.forEach { g ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${g.genre} · ${g.plays} plays",
                                style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class ShareCardPalette(
    val bgStart: Int,
    val bgMid: Int,
    val bgEnd: Int,
    val cardBg: Int,
    val primaryText: Int,
    val secondaryText: Int,
    val accent: Int
)

private fun resolveShareCardPalette(theme: ShareCardTheme, accentArgb: Int): ShareCardPalette =
    when (theme) {
        ShareCardTheme.MIDNIGHT -> ShareCardPalette(
            bgStart = 0xFF0E1120.toInt(),
            bgMid = 0xFF1A1534.toInt(),
            bgEnd = 0xFF0E1624.toInt(),
            cardBg = 0x1CFFFFFF,
            primaryText = android.graphics.Color.WHITE,
            secondaryText = 0xFFB8C0D0.toInt(),
            accent = 0xFF7B9CFF.toInt()
        )
        ShareCardTheme.VINYL_WARM -> ShareCardPalette(
            bgStart = 0xFF21130A.toInt(),
            bgMid = 0xFF331D0F.toInt(),
            bgEnd = 0xFF1A100B.toInt(),
            cardBg = 0x1EFFE4C4,
            primaryText = 0xFFFFF4E6.toInt(),
            secondaryText = 0xFFD6BFA8.toInt(),
            accent = 0xFFF2A63C.toInt()
        )
        ShareCardTheme.DAYLIGHT -> ShareCardPalette(
            bgStart = 0xFFF8F4EC.toInt(),
            bgMid = 0xFFEEE8DC.toInt(),
            bgEnd = 0xFFE6E0D6.toInt(),
            cardBg = 0x14000000,
            primaryText = 0xFF1B1917.toInt(),
            secondaryText = 0xFF5D574F.toInt(),
            accent = accentArgb
        )
        ShareCardTheme.ACTIVE -> ShareCardPalette(
            bgStart = 0xFF141022.toInt(),
            bgMid = 0xFF1E1736.toInt(),
            bgEnd = 0xFF121826.toInt(),
            cardBg = 0x1AFFFFFF,
            primaryText = android.graphics.Color.WHITE,
            secondaryText = 0xFFB8C0D0.toInt(),
            accent = accentArgb
        )
    }

internal fun renderRecapSharePng(
    ctx: Context,
    periodTitle: String,
    r: RecapData,
    streak: Int,
    theme: ShareCardTheme = ShareCardTheme.ACTIVE,
    accentArgb: Int = 0xFFE89B25.toInt()
): File {
    val palette = resolveShareCardPalette(theme, accentArgb)
    val w = 1080
    val h = 1350
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val bgPaint = Paint().apply {
        shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(palette.bgStart, palette.bgMid, palette.bgEnd),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBg }
    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.primaryText
        textSize = 46f
        isFakeBoldText = true
    }
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.secondaryText
        textSize = 28f
    }
    val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.accent
        textSize = 84f
        isFakeBoldText = true
    }
    val itemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.primaryText
        textSize = 32f
    }

    canvas.drawRoundRect(RectF(72f, 66f, 140f, 74f), 4f, 4f, accentPaint)
    canvas.drawText("PULSE MUSIC RECAP", 72f, 118f, labelPaint)
    canvas.drawText(periodTitle, 72f, 176f, titlePaint)

    val hours = (r.totalMs / 3_600_000L).toInt()
    val minutes = ((r.totalMs % 3_600_000L) / 60_000L).toInt()
    val totalStr = if (hours > 0) "${hours}h ${minutes}m" else "${minutes} min"
    canvas.drawRoundRect(RectF(64f, 218f, w - 64f, 440f), 36f, 36f, cardPaint)
    canvas.drawText("Total Listening Time", 96f, 278f, labelPaint)
    canvas.drawText(totalStr, 96f, 368f, heroPaint)
    val metaLine = buildString {
        if (streak > 0) append("$streak-day streak  ·  ")
        append(r.analytics.circadian.dominantLabel())
    }
    canvas.drawText(metaLine, 96f, 412f, labelPaint)

    val pts = r.analytics.buckets.ifEmpty {
        r.analytics.dailyPoints.map { ActivityBucket("Day ${it.dayOfMonth}", it.totalMs) }
    }
    val maxBar = (pts.maxOfOrNull { it.totalMs } ?: 1L).coerceAtLeast(1L)
    if (pts.isNotEmpty()) {
        val chartLeft = 72f
        val chartRight = w - 72f
        val chartBottom = 580f
        val chartHeight = 96f
        val slot = (chartRight - chartLeft) / pts.size
        val bw = (slot * 0.6f).coerceAtLeast(6f)
        pts.forEachIndexed { idx, pt ->
            val x = chartLeft + idx * slot
            val barH = if (pt.totalMs > 0L) (chartHeight * (pt.totalMs.toFloat() / maxBar)).coerceAtLeast(10f) else 6f
            accentPaint.alpha = if (pt.totalMs > 0L) 235 else 65
            canvas.drawRoundRect(RectF(x, chartBottom - barH, x + bw, chartBottom), bw / 2f, bw / 2f, accentPaint)
        }
        accentPaint.alpha = 255
    }

    var y = 660f
    canvas.drawText("TOP SONGS", 72f, y, labelPaint)
    y += 44f
    r.topTracks.take(3).forEachIndexed { idx, (track, plays) ->
        canvas.drawText("${idx + 1}. ${track.title.take(32)} — $plays plays", 72f, y, itemPaint)
        y += 50f
    }

    y += 38f
    canvas.drawText("TOP ARTISTS", 72f, y, labelPaint)
    y += 44f
    r.topArtists.take(3).forEachIndexed { idx, artistStat ->
        canvas.drawText("${idx + 1}. ${artistStat.artist.take(32)} — ${artistStat.plays} plays", 72f, y, itemPaint)
        y += 50f
    }

    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.secondaryText
        alpha = 180
        textSize = 24f
    }
    canvas.drawText("Generated locally with Pulse Music Player", 72f, h - 72f, footerPaint)

    val file = File(ctx.cacheDir, "recap.png")
    try {
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
    } finally {
        bitmap.recycle()
    }
    return file
}

internal fun renderLyricQuoteCardPng(
    ctx: Context,
    quoteLines: List<String>,
    title: String,
    artist: String,
    theme: ShareCardTheme = ShareCardTheme.ACTIVE,
    accentArgb: Int = 0xFFE89B25.toInt()
): File {
    val palette = resolveShareCardPalette(theme, accentArgb)
    val w = 1080
    val h = 1350
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val bgPaint = Paint().apply {
        shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(palette.bgStart, palette.bgMid, palette.bgEnd),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent }
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBg }
    val quoteGlyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.accent
        alpha = 140
        textSize = 180f
        isFakeBoldText = true
    }
    val lyricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.primaryText
        textSize = 54f
        isFakeBoldText = true
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.primaryText
        textSize = 40f
        isFakeBoldText = true
    }
    val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.secondaryText
        textSize = 30f
    }

    canvas.drawRoundRect(RectF(64f, 96f, w - 64f, h - 96f), 48f, 48f, cardPaint)
    canvas.drawRoundRect(RectF(112f, 152f, 196f, 162f), 6f, 6f, accentPaint)
    canvas.drawText("LYRIC MOMENT", 112f, 214f, metaPaint)
    canvas.drawText("“", 96f, 368f, quoteGlyphPaint)

    val maxLineW = w - 224f
    val wrappedLines = mutableListOf<String>()
    quoteLines.take(5).forEach { raw ->
        val words = raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        var cur = ""
        words.forEach { word ->
            val candidate = if (cur.isEmpty()) word else "$cur $word"
            if (lyricPaint.measureText(candidate) <= maxLineW) {
                cur = candidate
            } else {
                if (cur.isNotEmpty()) wrappedLines.add(cur)
                cur = word
            }
        }
        if (cur.isNotEmpty()) wrappedLines.add(cur)
    }

    var y = 468f
    wrappedLines.take(9).forEach { line ->
        canvas.drawText(line, 112f, y, lyricPaint)
        y += 74f
    }

    val footerTop = h - 290f
    accentPaint.alpha = 180
    canvas.drawRoundRect(RectF(112f, footerTop, w - 112f, footerTop + 3f), 2f, 2f, accentPaint)
    accentPaint.alpha = 255
    canvas.drawText(title.ifBlank { "Untitled Track" }.take(34), 112f, footerTop + 72f, titlePaint)
    canvas.drawText(artist.ifBlank { "Unknown Artist" }.take(40), 112f, footerTop + 122f, metaPaint)
    canvas.drawText("Pulse Music Player", 112f, footerTop + 186f, metaPaint)

    val file = File(ctx.cacheDir, "lyric_quote.png")
    try {
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
    } finally {
        bitmap.recycle()
    }
    return file
}
