package com.pulse.player.playback

import androidx.compose.runtime.Immutable
import com.pulse.player.data.db.TrackEntity
import com.pulse.player.data.scan.norm
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.TimeZone

enum class ExternalHistoryFormat(val label: String, val origin: HistoryWriter.ImportOrigin) {
    AUTO("Auto-detect", HistoryWriter.ImportOrigin.LAST_FM),
    SPOTIFY("Spotify Export", HistoryWriter.ImportOrigin.SPOTIFY),
    LAST_FM("Last.fm Export", HistoryWriter.ImportOrigin.LAST_FM),
    LISTEN_BRAINZ("ListenBrainz Export", HistoryWriter.ImportOrigin.LISTEN_BRAINZ),
    YOUTUBE_MUSIC("YouTube Music Takeout", HistoryWriter.ImportOrigin.YOUTUBE)
}

data class ParsedExternalPlay(
    val title: String,
    val artist: String,
    val album: String = "",
    val playedAtMs: Long,
    val listenedMs: Long,
    val origin: HistoryWriter.ImportOrigin
)

@Immutable
data class HistoryImportPreview(
    val fileName: String,
    val detectedFormatLabel: String,
    val origin: HistoryWriter.ImportOrigin,
    val totalParsedRows: Int,
    val matchedRecords: List<HistoryWriter.ImportRecord>,
    val unmatchedSampleLabels: List<String>
)

/**
 * Offline, zero-network parser for user-exported listening history files from
 * Spotify, Last.fm, ListenBrainz, and YouTube Music Takeout.
 */
object ExternalHistoryParser {
    private val FEAT_SUFFIX_REGEX = Regex("""\s*[\(\[]\s*(feat\.?|ft\.?|with)\b[^)\]]*[\)\]]""", RegexOption.IGNORE_CASE)
    private val TOPIC_SUFFIX_REGEX = Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE)
    private val WATCHED_PREFIX_REGEX = Regex("""^Watched\s+""", RegexOption.IGNORE_CASE)

    fun parseAndMatch(
        rawText: String,
        fileName: String,
        libraryTracks: List<TrackEntity>,
        formatHint: ExternalHistoryFormat = ExternalHistoryFormat.AUTO
    ): HistoryImportPreview {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            return HistoryImportPreview(fileName, "Empty file", formatHint.origin, 0, emptyList(), emptyList())
        }

        val (formatLabel, parsedRows) = parseRaw(trimmed, formatHint)
        if (parsedRows.isEmpty()) {
            return HistoryImportPreview(fileName, formatLabel, formatHint.origin, 0, emptyList(), emptyList())
        }

        val index = LibraryMatchIndex(libraryTracks)
        val matched = ArrayList<HistoryWriter.ImportRecord>(parsedRows.size)
        val unmatchedSamples = LinkedHashSet<String>()

        for (row in parsedRows) {
            val matchedTrack = index.findBestMatch(row.title, row.artist, row.album)
            if (matchedTrack != null) {
                val resolvedMs = if (row.listenedMs > 0L) row.listenedMs else matchedTrack.durationMs.coerceAtLeast(180_000L)
                matched += HistoryWriter.ImportRecord(
                    trackId = matchedTrack.id,
                    playedAtMs = row.playedAtMs,
                    listenedMs = resolvedMs,
                    origin = row.origin
                )
            } else if (unmatchedSamples.size < 12) {
                val label = if (row.artist.isNotBlank()) "${row.artist} — ${row.title}" else row.title
                if (label.isNotBlank()) unmatchedSamples += label
            }
        }

        val primaryOrigin = parsedRows.firstOrNull()?.origin ?: formatHint.origin
        return HistoryImportPreview(
            fileName = fileName,
            detectedFormatLabel = formatLabel,
            origin = primaryOrigin,
            totalParsedRows = parsedRows.size,
            matchedRecords = matched,
            unmatchedSampleLabels = unmatchedSamples.toList()
        )
    }

    internal fun parseRaw(
        trimmed: String,
        hint: ExternalHistoryFormat = ExternalHistoryFormat.AUTO
    ): Pair<String, List<ParsedExternalPlay>> {
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            val jsonLines = if (trimmed.startsWith("{") && trimmed.contains("\n")) {
                parseJsonLinesOrObject(trimmed, hint)
            } else null
            if (jsonLines != null) return jsonLines
            return parseJsonContent(trimmed, hint)
        }
        return parseCsvContent(trimmed)
    }

    private fun parseJsonLinesOrObject(
        trimmed: String,
        hint: ExternalHistoryFormat
    ): Pair<String, List<ParsedExternalPlay>>? {
        val nonBlankLines = trimmed.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (nonBlankLines.size < 2) return null

        // JSONL (e.g., ListenBrainz dump: one complete JSON object per line)
        val arr = JSONArray()
        for (line in nonBlankLines) {
            if (line.startsWith("{") && line.endsWith("}")) {
                runCatching { JSONObject(line) }.getOrNull()?.let { arr.put(it) }
            }
        }
        return if (arr.length() >= 2) parseJsonArray(arr, hint) else null
    }

    private fun parseJsonContent(
        trimmed: String,
        hint: ExternalHistoryFormat
    ): Pair<String, List<ParsedExternalPlay>> {
        val parsed = runCatching { JSONTokener(trimmed).nextValue() }.getOrNull()
            ?: return "Unsupported JSON" to emptyList()
        return when (parsed) {
            is JSONArray -> parseJsonArray(parsed, hint)
            is JSONObject -> {
                val nested = parsed.optJSONObject("payload")?.optJSONArray("listens")
                    ?: parsed.optJSONArray("listens")
                    ?: parsed.optJSONArray("recenttracks")
                    ?: parsed.optJSONArray("items")
                    ?: JSONArray().apply { put(parsed) }
                parseJsonArray(nested, hint)
            }
            else -> "Unsupported JSON" to emptyList()
        }
    }

    private fun parseJsonArray(
        arr: JSONArray,
        hint: ExternalHistoryFormat
    ): Pair<String, List<ParsedExternalPlay>> {
        if (arr.length() == 0) return "Empty JSON" to emptyList()
        val first = arr.optJSONObject(0) ?: return "Unsupported JSON" to emptyList()
        val detected = when {
            hint != ExternalHistoryFormat.AUTO -> hint
            first.has("trackName") || first.has("master_metadata_track_name") -> ExternalHistoryFormat.SPOTIFY
            first.has("listened_at") && first.has("track_metadata") -> ExternalHistoryFormat.LISTEN_BRAINZ
            first.optString("header").contains("YouTube", ignoreCase = true) || first.has("titleUrl") -> ExternalHistoryFormat.YOUTUBE_MUSIC
            first.has("uts") || first.has("track") || first.has("artist") -> ExternalHistoryFormat.LAST_FM
            else -> ExternalHistoryFormat.SPOTIFY
        }

        val rows = ArrayList<ParsedExternalPlay>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val play = when (detected) {
                ExternalHistoryFormat.SPOTIFY -> parseSpotifyObject(obj)
                ExternalHistoryFormat.LISTEN_BRAINZ -> parseListenBrainzObject(obj)
                ExternalHistoryFormat.YOUTUBE_MUSIC -> parseYouTubeObject(obj)
                ExternalHistoryFormat.LAST_FM, ExternalHistoryFormat.AUTO -> parseLastFmObject(obj)
            }
            if (play != null) rows += play
        }
        return detected.label to rows
    }

    private fun parseSpotifyObject(obj: JSONObject): ParsedExternalPlay? {
        // Extended history (endsong_*.json) vs Classic (StreamingHistory*.json)
        val title = obj.optString("master_metadata_track_name").takeIf { it.isNotBlank() && it != "null" }
            ?: obj.optString("trackName").takeIf { it.isNotBlank() && it != "null" }
            ?: return null
        val artist = obj.optString("master_metadata_album_artist_name").takeIf { it.isNotBlank() && it != "null" }
            ?: obj.optString("artistName").takeIf { it.isNotBlank() && it != "null" }
            ?: ""
        val album = obj.optString("master_metadata_album_album_name").takeIf { it != "null" }.orEmpty()
        val msPlayed = when {
            obj.has("ms_played") -> obj.optLong("ms_played", 0L)
            obj.has("msPlayed") -> obj.optLong("msPlayed", 0L)
            else -> 0L
        }
        if (msPlayed < 10_000L) return null // Ignore accidental micro-skips < 10s
        val tsRaw = obj.optString("ts").takeIf { it.isNotBlank() }
            ?: obj.optString("endTime").takeIf { it.isNotBlank() }
            ?: return null
        val playedAtMs = parseTimestampMs(tsRaw) ?: return null
        return ParsedExternalPlay(
            title = title.trim(),
            artist = artist.trim(),
            album = album.trim(),
            playedAtMs = playedAtMs,
            listenedMs = msPlayed,
            origin = HistoryWriter.ImportOrigin.SPOTIFY
        )
    }

    private fun parseListenBrainzObject(obj: JSONObject): ParsedExternalPlay? {
        val listenedAtSec = obj.optLong("listened_at", -1L)
        if (listenedAtSec <= 0L) return null
        val meta = obj.optJSONObject("track_metadata") ?: return null
        val title = meta.optString("track_name").trim()
        val artist = meta.optString("artist_name").trim()
        if (title.isEmpty()) return null
        val album = meta.optString("release_name").trim()
        val durationMs = meta.optJSONObject("additional_info")?.optLong("duration_ms", 0L) ?: 0L
        return ParsedExternalPlay(
            title = title,
            artist = artist,
            album = album,
            playedAtMs = listenedAtSec * 1000L,
            listenedMs = durationMs.coerceAtLeast(180_000L),
            origin = HistoryWriter.ImportOrigin.LISTEN_BRAINZ
        )
    }

    private fun parseYouTubeObject(obj: JSONObject): ParsedExternalPlay? {
        val header = obj.optString("header")
        val url = obj.optString("titleUrl")
        if (header.isNotBlank() && !header.contains("YouTube", ignoreCase = true)) return null
        if (header.equals("YouTube", ignoreCase = true) && !url.contains("music.youtube.com", ignoreCase = true)) {
            // Skip plain non-music YouTube video watch entries unless explicitly YouTube Music
            val firstSub = obj.optJSONArray("subtitles")?.optJSONObject(0)?.optString("name").orEmpty()
            if (!firstSub.endsWith("- Topic", ignoreCase = true)) return null
        }
        val rawTitle = obj.optString("title").trim()
        if (rawTitle.isEmpty() || rawTitle.startsWith("Watched a video", ignoreCase = true)) return null
        val title = WATCHED_PREFIX_REGEX.replace(rawTitle, "").trim()
        val rawArtist = obj.optJSONArray("subtitles")?.optJSONObject(0)?.optString("name").orEmpty()
        val artist = TOPIC_SUFFIX_REGEX.replace(rawArtist, "").trim()
        val timeRaw = obj.optString("time").trim()
        val playedAtMs = parseTimestampMs(timeRaw) ?: return null
        return ParsedExternalPlay(
            title = title,
            artist = artist,
            album = "",
            playedAtMs = playedAtMs,
            listenedMs = 180_000L,
            origin = HistoryWriter.ImportOrigin.YOUTUBE
        )
    }

    private fun parseLastFmObject(obj: JSONObject): ParsedExternalPlay? {
        val title = obj.optString("name").takeIf { it.isNotBlank() }
            ?: obj.optString("track").takeIf { it.isNotBlank() }
            ?: return null
        val artist = when (val rawArtist = obj.opt("artist")) {
            is JSONObject -> rawArtist.optString("#text").ifBlank { rawArtist.optString("name") }
            is String -> rawArtist
            else -> ""
        }.trim()
        val album = when (val rawAlbum = obj.opt("album")) {
            is JSONObject -> rawAlbum.optString("#text").ifBlank { rawAlbum.optString("name") }
            is String -> rawAlbum
            else -> ""
        }.trim()
        val uts = obj.optLong("uts", -1L).takeIf { it > 0L }
            ?: obj.optJSONObject("date")?.optString("uts")?.toLongOrNull()
        val playedAtMs = when {
            uts != null && uts > 0L -> uts * 1000L
            obj.has("utc_time") -> parseTimestampMs(obj.optString("utc_time"))
            obj.has("date") -> parseTimestampMs(obj.optString("date"))
            else -> null
        } ?: return null
        return ParsedExternalPlay(
            title = title.trim(),
            artist = artist,
            album = album,
            playedAtMs = playedAtMs,
            listenedMs = 180_000L,
            origin = HistoryWriter.ImportOrigin.LAST_FM
        )
    }

    private fun parseCsvContent(trimmed: String): Pair<String, List<ParsedExternalPlay>> {
        val lines = trimmed.lineSequence().map { it.trimEnd('\r') }.filter { it.isNotBlank() }.toList()
        if (lines.size < 2) return "Last.fm CSV" to emptyList()
        val headers = splitCsvLine(lines.first()).map { it.trim().lowercase() }
        val idxTitle = headers.indexOfFirst { it in setOf("track", "title", "track_name", "name", "song") }
        val idxArtist = headers.indexOfFirst { it in setOf("artist", "artist_name") }
        val idxAlbum = headers.indexOfFirst { it in setOf("album", "album_name", "release") }
        val idxUts = headers.indexOfFirst { it in setOf("uts", "timestamp", "unix") }
        val idxDate = headers.indexOfFirst { it in setOf("utc_time", "date", "time", "played_at") }
        if (idxTitle < 0 || (idxUts < 0 && idxDate < 0)) {
            return "Unsupported CSV" to emptyList()
        }

        val rows = ArrayList<ParsedExternalPlay>(lines.size - 1)
        for (i in 1 until lines.size) {
            val cols = splitCsvLine(lines[i])
            val title = cols.getOrNull(idxTitle)?.trim().orEmpty()
            if (title.isEmpty()) continue
            val artist = if (idxArtist >= 0) cols.getOrNull(idxArtist)?.trim().orEmpty() else ""
            val album = if (idxAlbum >= 0) cols.getOrNull(idxAlbum)?.trim().orEmpty() else ""
            val uts = if (idxUts >= 0) cols.getOrNull(idxUts)?.trim()?.toLongOrNull() else null
            val playedAtMs = when {
                uts != null && uts > 0L -> if (uts < 10_000_000_000L) uts * 1000L else uts
                idxDate >= 0 -> parseTimestampMs(cols.getOrNull(idxDate)?.trim().orEmpty())
                else -> null
            } ?: continue
            rows += ParsedExternalPlay(
                title = title,
                artist = artist,
                album = album,
                playedAtMs = playedAtMs,
                listenedMs = 180_000L,
                origin = HistoryWriter.ImportOrigin.LAST_FM
            )
        }
        return "Last.fm CSV" to rows
    }

    internal fun splitCsvLine(line: String): List<String> {
        val result = ArrayList<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        sb.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result += sb.toString()
                    sb.clear()
                }
                else -> sb.append(ch)
            }
            i++
        }
        result += sb.toString()
        return result
    }

    internal fun parseTimestampMs(raw: String): Long? {
        val s = raw.trim()
        if (s.isEmpty()) return null
        s.toLongOrNull()?.let { num ->
            return if (num < 10_000_000_000L) num * 1000L else num
        }
        runCatching { Instant.parse(s).toEpochMilli() }.getOrNull()?.let { return it }
        val formatters = listOf(
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US),
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.US),
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.US)
        )
        for (fmt in formatters) {
            runCatching { LocalDateTime.parse(s, fmt).toInstant(ZoneOffset.UTC).toEpochMilli() }
                .getOrNull()?.let { return it }
        }
        val legacy = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return runCatching { legacy.parse(s)?.time }.getOrNull()
    }

    private class LibraryMatchIndex(tracks: List<TrackEntity>) {
        private data class Candidate(
            val entity: TrackEntity,
            val normTitle: String,
            val strippedTitle: String,
            val normArtist: String,
            val normAlbum: String
        )

        private val byExactPair = HashMap<Pair<String, String>, TrackEntity>(tracks.size)
        private val byStrippedTitle = HashMap<String, MutableList<Candidate>>(tracks.size)

        init {
            for (t in tracks) {
                val nt = norm(t.title)
                val st = norm(FEAT_SUFFIX_REGEX.replace(t.title, ""))
                val na = norm(TOPIC_SUFFIX_REGEX.replace(t.artist, ""))
                val nalb = norm(t.album)
                if (nt.isNotEmpty() && na.isNotEmpty()) {
                    byExactPair.putIfAbsent(nt to na, t)
                    if (st != nt) byExactPair.putIfAbsent(st to na, t)
                }
                val cand = Candidate(t, nt, st, na, nalb)
                if (nt.isNotEmpty()) byStrippedTitle.getOrPut(nt) { ArrayList(2) }.add(cand)
                if (st.isNotEmpty() && st != nt) byStrippedTitle.getOrPut(st) { ArrayList(2) }.add(cand)
            }
        }

        fun findBestMatch(title: String, artist: String, album: String): TrackEntity? {
            val nt = norm(title)
            if (nt.isEmpty()) return null
            val st = norm(FEAT_SUFFIX_REGEX.replace(title, ""))
            val na = norm(TOPIC_SUFFIX_REGEX.replace(artist, ""))
            val nalb = norm(album)

            if (na.isNotEmpty()) {
                byExactPair[nt to na]?.let { return it }
                if (st.isNotEmpty()) byExactPair[st to na]?.let { return it }
            }

            val candidates = byStrippedTitle[nt] ?: byStrippedTitle[st] ?: return null
            if (na.isEmpty()) {
                return if (candidates.size == 1) candidates.first().entity else null
            }
            // Match featured / multi-artist strings (e.g. "Artist A, Artist B" contains "Artist A")
            val artistMatch = candidates.firstOrNull {
                it.normArtist == na || it.normArtist.contains(na) || na.contains(it.normArtist)
            }
            if (artistMatch != null) return artistMatch.entity
            if (nalb.isNotEmpty()) {
                val albumMatch = candidates.firstOrNull { it.normAlbum == nalb }
                if (albumMatch != null) return albumMatch.entity
            }
            return null
        }
    }
}
