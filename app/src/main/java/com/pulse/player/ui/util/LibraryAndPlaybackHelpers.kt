package com.pulse.player.ui.util

import com.pulse.player.playback.Track
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

/**
 * Pure, testable playback and library organization helpers.
 */

enum class TempoPitchPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val speed: Float,
    val pitchSemitones: Float,
    val pitchLocked: Boolean
) {
    NORMAL(
        id = "normal",
        label = "Normal",
        subtitle = "1.00×",
        speed = 1.00f,
        pitchSemitones = 0f,
        pitchLocked = true
    ),
    SLOWED(
        id = "slowed",
        label = "Slowed",
        subtitle = "0.85× tape",
        speed = 0.85f,
        pitchSemitones = 0f,
        pitchLocked = false
    ),
    VAPOR(
        id = "vapor",
        label = "Vapor",
        subtitle = "0.78× dreamy",
        speed = 0.78f,
        pitchSemitones = -1f,
        pitchLocked = false
    ),
    PODCAST(
        id = "podcast",
        label = "Podcast",
        subtitle = "1.25× voice",
        speed = 1.25f,
        pitchSemitones = 0f,
        pitchLocked = true
    ),
    STUDY(
        id = "study",
        label = "Study",
        subtitle = "1.10× focus",
        speed = 1.10f,
        pitchSemitones = 0f,
        pitchLocked = true
    ),
    NIGHTCORE(
        id = "nightcore",
        label = "Nightcore",
        subtitle = "1.22× lift",
        speed = 1.22f,
        pitchSemitones = 0f,
        pitchLocked = false
    );

    fun matches(speed: Float, pitchSemitones: Float, pitchLocked: Boolean): Boolean =
        kotlin.math.abs(this.speed - speed) < 0.02f &&
            kotlin.math.abs(this.pitchSemitones - pitchSemitones) < 0.1f &&
            this.pitchLocked == pitchLocked
}

/**
 * Produces a deterministic artist-spaced shuffle ordering.
 * When [anchorId] is present in [tracks], it stays at index 0.
 * Remaining tracks are distributed across artist buckets using a greedy
 * max-remaining-count pass (with seeded tie-breaking) so consecutive tracks
 * avoid sharing the same artist whenever alternatives exist.
 */
fun smartShuffleTracks(
    tracks: List<Track>,
    anchorId: String? = null,
    seed: Long = 0L
): List<Track> {
    if (tracks.size <= 1) return tracks
    val rng = Random(seed)
    val anchor = anchorId?.let { id -> tracks.firstOrNull { it.id == id } }
    val pool = if (anchor != null) tracks.filterNot { it.id == anchor.id } else tracks
    if (pool.size <= 1) return listOfNotNull(anchor) + pool

    fun artistKey(t: Track): String {
        val raw = t.artist.trim().lowercase()
        return if (raw.isEmpty() || isMissingTag(raw)) "__unknown_${t.id}" else raw
    }

    val buckets = HashMap<String, MutableList<Track>>()
    for (t in pool) {
        buckets.getOrPut(artistKey(t)) { mutableListOf() }.add(t)
    }
    for (list in buckets.values) {
        list.shuffle(rng)
    }
    // Randomize iteration order for fair tie-breaking before picking largest buckets
    val keys = buckets.keys.toMutableList().apply { shuffle(rng) }
    val result = ArrayList<Track>(tracks.size)
    if (anchor != null) result.add(anchor)

    var lastArtist = anchor?.let { artistKey(it) }
    var remainingCount = pool.size

    while (remainingCount > 0) {
        var bestKey: String? = null
        var bestSize = -1
        for (k in keys) {
            val size = buckets[k]?.size ?: 0
            if (size <= 0 || k == lastArtist) continue
            if (size > bestSize) {
                bestSize = size
                bestKey = k
            }
        }
        // Fallback when only the previous artist remains
        if (bestKey == null) {
            for (k in keys) {
                val size = buckets[k]?.size ?: 0
                if (size > bestSize) {
                    bestSize = size
                    bestKey = k
                }
            }
        }
        val bucket = bestKey?.let { buckets[it] } ?: break
        val picked = bucket.removeAt(bucket.lastIndex)
        result.add(picked)
        lastArtist = bestKey
        remainingCount--
    }
    return result
}

enum class MissingMetadataField(val label: String) {
    ARTIST("Artist"),
    ALBUM("Album"),
    GENRE("Genre"),
    YEAR("Year")
}

data class GenreGroup(
    val key: String,
    val name: String,
    val tracks: List<Track>,
    val totalDurationMs: Long
) {
    val trackCount: Int get() = tracks.size
}

fun isMissingTag(raw: String): Boolean {
    val normalized = raw.trim().lowercase()
    return normalized.isEmpty() ||
        normalized == "unknown" ||
        normalized == "<unknown>" ||
        normalized == "unknown artist" ||
        normalized == "unknown album" ||
        normalized == "unknown genre" ||
        normalized == "none"
}

fun filterMissingMetadata(
    tracks: List<Track>,
    field: MissingMetadataField
): List<Track> = tracks.filter { track ->
    when (field) {
        MissingMetadataField.ARTIST -> isMissingTag(track.artist)
        MissingMetadataField.ALBUM -> isMissingTag(track.album)
        MissingMetadataField.GENRE -> isMissingTag(track.genre)
        MissingMetadataField.YEAR -> track.year <= 0
    }
}

fun groupTracksByGenre(tracks: List<Track>): List<GenreGroup> {
    if (tracks.isEmpty()) return emptyList()
    val grouped = LinkedHashMap<String, MutableList<Track>>()
    val displayNames = HashMap<String, String>()
    for (track in tracks) {
        val rawGenre = track.genre.trim()
        val isUnspecified = isMissingTag(rawGenre)
        val key = if (isUnspecified) "__unspecified__" else rawGenre.lowercase()
        val display = if (isUnspecified) "Unspecified" else rawGenre
        displayNames.putIfAbsent(key, display)
        grouped.getOrPut(key) { mutableListOf() }.add(track)
    }
    return grouped.entries.map { (key, list) ->
        GenreGroup(
            key = key,
            name = displayNames[key] ?: "Unspecified",
            tracks = list.sortedBy { it.title.lowercase() },
            totalDurationMs = list.sumOf { it.durationMs.coerceAtLeast(0L) }
        )
    }.sortedWith(
        compareByDescending<GenreGroup> { it.key != "__unspecified__" }
            .thenByDescending { it.trackCount }
            .thenBy { it.name.lowercase() }
    )
}

fun formatTotalDurationCompact(totalMs: Long): String {
    val totalSec = (totalMs.coerceAtLeast(0L) / 1000L)
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    return when {
        hours > 0L && mins > 0L -> "${hours}h ${mins}m"
        hours > 0L -> "${hours}h"
        mins > 0L -> "${mins}m"
        else -> "${totalSec}s"
    }
}

data class QueueEtaInfo(
    val remainingTrackCount: Int,
    val remainingDurationMs: Long,
    val etaEpochMs: Long
)

/**
 * Computes remaining queue duration (scaled by playback speed) and wall-clock finish time.
 */
fun computeQueueEta(
    queue: List<Track>,
    currentIndex: Int,
    positionMs: Long,
    speed: Float = 1.0f,
    nowMs: Long = System.currentTimeMillis()
): QueueEtaInfo {
    if (queue.isEmpty()) return QueueEtaInfo(0, 0L, nowMs)
    val safeIdx = currentIndex.coerceIn(0, queue.lastIndex)
    val currentLeft = (queue[safeIdx].durationMs.coerceAtLeast(0L) - positionMs.coerceAtLeast(0L)).coerceAtLeast(0L)
    val upcomingMs = if (safeIdx + 1 <= queue.lastIndex) {
        queue.subList(safeIdx + 1, queue.size).sumOf { it.durationMs.coerceAtLeast(0L) }
    } else 0L
    val safeSpeed = if (speed.isFinite() && speed > 0.1f) speed.coerceIn(0.5f, 2.5f) else 1.0f
    val adjustedMs = ((currentLeft + upcomingMs) / safeSpeed).toLong().coerceAtLeast(0L)
    val upcomingCount = (queue.size - safeIdx - 1).coerceAtLeast(0)
    return QueueEtaInfo(
        remainingTrackCount = upcomingCount,
        remainingDurationMs = adjustedMs,
        etaEpochMs = nowMs + adjustedMs
    )
}

fun formatClockTime(epochMs: Long): String {
    val sdf = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(epochMs))
}

/**
 * Filters a queue while preserving each track's original queue index.
 */
fun filterQueueMatches(queue: List<Track>, query: String): List<Pair<Int, Track>> {
    val trimmed = query.trim().lowercase()
    if (trimmed.isEmpty()) return queue.mapIndexed { idx, t -> idx to t }
    return buildList {
        for (i in queue.indices) {
            val t = queue[i]
            val matches = t.title.lowercase().contains(trimmed) ||
                t.artist.lowercase().contains(trimmed) ||
                t.album.lowercase().contains(trimmed)
            if (matches) add(i to t)
        }
    }
}

/**
 * Finds duplicate track indices inside a playlist (keeps the first occurrence).
 * Matches either exact track ID or normalized non-empty title+artist pairs.
 */
fun findPlaylistDuplicateIndices(tracks: List<Track>): List<Int> {
    if (tracks.size <= 1) return emptyList()
    val seenIds = HashSet<String>(tracks.size)
    val seenMeta = HashSet<String>(tracks.size)
    val duplicateIndices = mutableListOf<Int>()
    for (i in tracks.indices) {
        val t = tracks[i]
        val normTitle = t.title.trim().lowercase()
        val normArtist = t.artist.trim().lowercase()
        val metaKey = if (normTitle.isNotEmpty() && !isMissingTag(normArtist)) "$normTitle|$normArtist" else null
        val isDupId = !seenIds.add(t.id)
        val isDupMeta = metaKey != null && !seenMeta.add(metaKey)
        if (isDupId || isDupMeta) {
            duplicateIndices.add(i)
        }
    }
    return duplicateIndices
}

fun normalizeRating(rating: Int): Int = rating.coerceIn(0, 5)

data class RatingSummary(
    val ratedCount: Int,
    val topRatedCount: Int,
    val averageRating: Float
)

fun computeRatingSummary(ratings: Map<String, Int>): RatingSummary {
    val valid = ratings.values.map(::normalizeRating).filter { it > 0 }
    if (valid.isEmpty()) return RatingSummary(0, 0, 0f)
    val topCount = valid.count { it >= 4 }
    val avg = valid.sum().toFloat() / valid.size.toFloat()
    return RatingSummary(valid.size, topCount, avg)
}

data class DecadeGroup(
    val decade: Int,
    val label: String,
    val tracks: List<Track>,
    val totalDurationMs: Long
) {
    val trackCount: Int get() = tracks.size
}

/**
 * Groups tracks into chronological decades (descending), placing tracks with
 * missing/invalid years into an "Unknown Year" bucket at the end.
 */
fun groupTracksByDecade(tracks: List<Track>): List<DecadeGroup> {
    if (tracks.isEmpty()) return emptyList()
    val grouped = LinkedHashMap<Int, MutableList<Track>>()
    for (track in tracks) {
        val bucket = if (track.year in 1900..2100) (track.year / 10) * 10 else -1
        grouped.getOrPut(bucket) { mutableListOf() }.add(track)
    }
    return grouped.entries.map { (decade, list) ->
        DecadeGroup(
            decade = decade,
            label = if (decade > 0) "${decade}s" else "Unknown Year",
            tracks = list.sortedWith(compareByDescending<Track> { it.year }.thenBy { it.title.lowercase() }),
            totalDurationMs = list.sumOf { it.durationMs.coerceAtLeast(0L) }
        )
    }.sortedWith(
        compareByDescending<DecadeGroup> { it.decade > 0 }
            .thenByDescending { it.decade }
    )
}

data class LibraryHealthSummary(
    val totalTracks: Int,
    val missingArtist: Int,
    val missingAlbum: Int,
    val missingGenre: Int,
    val missingYear: Int,
    val missingReplayGain: Int,
    val unratedCount: Int,
    val healthScorePercent: Int
)

/**
 * Computes an offline metadata completeness & loudness hygiene score (0..100).
 */
fun computeLibraryHealth(
    tracks: List<Track>,
    ratings: Map<String, Int> = emptyMap()
): LibraryHealthSummary {
    if (tracks.isEmpty()) {
        return LibraryHealthSummary(0, 0, 0, 0, 0, 0, 0, 100)
    }
    var mArtist = 0
    var mAlbum = 0
    var mGenre = 0
    var mYear = 0
    var mRg = 0
    var unrated = 0
    for (t in tracks) {
        if (isMissingTag(t.artist)) mArtist++
        if (isMissingTag(t.album)) mAlbum++
        if (isMissingTag(t.genre)) mGenre++
        if (t.year !in 1900..2100) mYear++
        if (t.replayGainTrackDb == 0f) mRg++
        if ((ratings[t.id] ?: 0) <= 0) unrated++
    }
    // Weight core tags heavily (artist, album, genre, year = 4 checks per track)
    val totalChecks = tracks.size * 4
    val missingCore = mArtist + mAlbum + mGenre + mYear
    val score = (((totalChecks - missingCore).coerceAtLeast(0)) * 100) / totalChecks
    return LibraryHealthSummary(
        totalTracks = tracks.size,
        missingArtist = mArtist,
        missingAlbum = mAlbum,
        missingGenre = mGenre,
        missingYear = mYear,
        missingReplayGain = mRg,
        unratedCount = unrated,
        healthScorePercent = score.coerceIn(0, 100)
    )
}

enum class PlaylistSortMode(val label: String) {
    TITLE_ASC("Title A–Z"),
    ARTIST_ASC("Artist A–Z"),
    ALBUM_ASC("Album A–Z"),
    YEAR_DESC("Year Newest"),
    DURATION_DESC("Longest First"),
    RATING_DESC("Highest Rated"),
    SHUFFLE("Shuffle Order")
}

fun sortTracksForPlaylist(
    tracks: List<Track>,
    ratings: Map<String, Int>,
    mode: PlaylistSortMode,
    seed: Long = 0L
): List<Track> {
    if (tracks.size <= 1) return tracks
    return when (mode) {
        PlaylistSortMode.TITLE_ASC -> tracks.sortedWith(compareBy({ it.title.lowercase() }, { it.artist.lowercase() }))
        PlaylistSortMode.ARTIST_ASC -> tracks.sortedWith(compareBy({ it.artist.lowercase() }, { it.album.lowercase() }, { it.title.lowercase() }))
        PlaylistSortMode.ALBUM_ASC -> tracks.sortedWith(compareBy({ it.album.lowercase() }, { it.title.lowercase() }))
        PlaylistSortMode.YEAR_DESC -> tracks.sortedWith(compareByDescending<Track> { it.year }.thenBy { it.title.lowercase() })
        PlaylistSortMode.DURATION_DESC -> tracks.sortedWith(compareByDescending<Track> { it.durationMs }.thenBy { it.title.lowercase() })
        PlaylistSortMode.RATING_DESC -> tracks.sortedWith(compareByDescending<Track> { ratings[it.id] ?: 0 }.thenBy { it.title.lowercase() })
        PlaylistSortMode.SHUFFLE -> smartShuffleTracks(tracks, anchorId = null, seed = seed)
    }
}

data class BookmarkSearchMatch(
    val bookmarkId: Long,
    val track: Track,
    val positionMs: Long,
    val label: String
)

fun matchBookmarkNotes(
    bookmarks: List<Triple<Long, String, Pair<Long, String>>>,
    trackById: Map<String, Track>,
    query: String,
    limit: Int = 12
): List<BookmarkSearchMatch> {
    val q = query.trim().lowercase()
    if (q.length < 2 || bookmarks.isEmpty()) return emptyList()
    return buildList {
        for ((id, trackId, posAndLabel) in bookmarks) {
            val (posMs, label) = posAndLabel
            if (label.isBlank() || label.lowercase().startsWith("moment @ ")) continue
            if (!label.lowercase().contains(q)) continue
            val track = trackById[trackId] ?: continue
            add(BookmarkSearchMatch(id, track, posMs.coerceAtLeast(0L), label))
            if (size >= limit) break
        }
    }
}

private val LRC_TAG_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
private val META_TAG_REGEX = Regex("""^\[(ar|ti|al|by|offset|length|re|ve|id):.*]$""", RegexOption.IGNORE_CASE)

internal fun parseLrcLineTimestampMs(line: String): Pair<Long?, String> {
    val match = LRC_TAG_REGEX.find(line)
    val stripped = LRC_TAG_REGEX.replace(line, "").trim()
    if (match == null) return null to stripped
    val mins = match.groupValues[1].toLongOrNull() ?: 0L
    val secs = match.groupValues[2].toLongOrNull() ?: 0L
    val fracRaw = match.groupValues[3]
    val msPart = when (fracRaw.length) {
        0 -> 0L
        1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
        2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
        else -> fracRaw.take(3).toLongOrNull() ?: 0L
    }
    return ((mins * 60_000L) + (secs * 1000L) + msPart) to stripped
}

data class LyricSearchMatch(
    val track: Track,
    val snippet: String,
    val positionMs: Long?
)

fun matchLyricSnippets(
    lyricsEntries: List<Pair<String, String>>,
    trackById: Map<String, Track>,
    query: String,
    limit: Int = 12
): List<LyricSearchMatch> {
    val q = query.trim().lowercase()
    if (q.length < 2 || lyricsEntries.isEmpty()) return emptyList()
    val results = mutableListOf<LyricSearchMatch>()
    val seenTracks = HashSet<String>()
    for ((trackId, rawText) in lyricsEntries) {
        if (trackId in seenTracks || rawText.isBlank()) continue
        val track = trackById[trackId] ?: continue
        for (rawLine in rawText.lineSequence()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || META_TAG_REGEX.matches(trimmed)) continue
            val (tsMs, cleanLine) = parseLrcLineTimestampMs(trimmed)
            if (cleanLine.isNotEmpty() && cleanLine.lowercase().contains(q)) {
                results.add(LyricSearchMatch(track, cleanLine, tsMs))
                seenTracks.add(trackId)
                break
            }
        }
        if (results.size >= limit) break
    }
    return results
}

fun computeFolderDurationMap(tracks: List<Track>): Map<String, Long> {
    val map = HashMap<String, Long>()
    for (t in tracks) {
        val key = t.folder.trimEnd('/')
        map[key] = (map[key] ?: 0L) + t.durationMs.coerceAtLeast(0L)
    }
    return map
}

fun recursiveFolderDurationMs(folderPath: String, durationMap: Map<String, Long>): Long {
    val norm = folderPath.trimEnd('/')
    if (norm.isEmpty()) return durationMap.values.sum()
    val prefix = "$norm/"
    var total = 0L
    for ((path, dur) in durationMap) {
        if (path.equals(norm, ignoreCase = true) || path.startsWith(prefix, ignoreCase = true)) {
            total += dur
        }
    }
    return total
}

fun <T> sortWithPinnedPaths(
    items: List<T>,
    pinnedPaths: Set<String>,
    pathOf: (T) -> String
): List<T> {
    if (pinnedPaths.isEmpty() || items.size <= 1) return items
    val pinned = mutableListOf<T>()
    val rest = mutableListOf<T>()
    for (item in items) {
        if (pathOf(item) in pinnedPaths) pinned.add(item) else rest.add(item)
    }
    return pinned + rest
}

data class ListeningCalendarDay(
    val epochDay: Long,
    val playCount: Int,
    val totalListenedMs: Long,
    val intensityLevel: Int
)

fun buildListeningCalendarDays(
    eventsDayAndDuration: List<Pair<Long, Long>>,
    todayEpochDay: Long,
    days: Int = 28
): List<ListeningCalendarDay> {
    val safeDays = days.coerceAtLeast(7)
    val startDay = todayEpochDay - (safeDays - 1)
    val counts = HashMap<Long, Int>()
    val durations = HashMap<Long, Long>()
    for ((epochDay, durMs) in eventsDayAndDuration) {
        if (epochDay in startDay..todayEpochDay) {
            counts[epochDay] = (counts[epochDay] ?: 0) + 1
            durations[epochDay] = (durations[epochDay] ?: 0L) + durMs.coerceAtLeast(0L)
        }
    }
    val maxCount = (counts.values.maxOrNull() ?: 0).coerceAtLeast(1)
    return (0 until safeDays).map { offset ->
        val day = startDay + offset
        val count = counts[day] ?: 0
        val dur = durations[day] ?: 0L
        val level = when {
            count <= 0 -> 0
            count == 1 && maxCount >= 4 -> 1
            else -> ((count * 4 + maxCount - 1) / maxCount).coerceIn(1, 4)
        }
        ListeningCalendarDay(
            epochDay = day,
            playCount = count,
            totalListenedMs = dur,
            intensityLevel = level
        )
    }
}

fun <T> filterOnThisDayMatches(
    items: List<T>,
    todayMonth: Int,
    todayDay: Int,
    todayYear: Int,
    dateTripleOf: (T) -> Triple<Int, Int, Int>
): List<T> {
    return items.filter { item ->
        val (year, month, day) = dateTripleOf(item)
        year < todayYear && month == todayMonth && day == todayDay
    }.sortedByDescending { dateTripleOf(it).first }
}

data class CollectionStats(
    val totalDurationMs: Long,
    val latestYear: Int,
    val averageRating: Float
)

fun computeAlbumStatsMap(
    tracks: List<Track>,
    ratings: Map<String, Int> = emptyMap()
): Map<String, CollectionStats> {
    if (tracks.isEmpty()) return emptyMap()
    val grouped = tracks.groupBy { it.album.trim().lowercase() }
    return grouped.mapValues { (_, list) ->
        val totalDur = list.sumOf { it.durationMs.coerceAtLeast(0L) }
        val maxYear = list.map { it.year }.filter { it in 1900..2100 }.maxOrNull() ?: 0
        val validRatings = list.mapNotNull { ratings[it.id]?.takeIf { r -> r > 0 }?.coerceIn(1, 5) }
        val avgRating = if (validRatings.isNotEmpty()) validRatings.sum().toFloat() / validRatings.size else 0f
        CollectionStats(totalDur, maxYear, avgRating)
    }
}

fun computeArtistStatsMap(
    tracks: List<Track>,
    ratings: Map<String, Int> = emptyMap()
): Map<String, CollectionStats> {
    if (tracks.isEmpty()) return emptyMap()
    val grouped = tracks.groupBy { it.artist.trim().lowercase() }
    return grouped.mapValues { (_, list) ->
        val totalDur = list.sumOf { it.durationMs.coerceAtLeast(0L) }
        val maxYear = list.map { it.year }.filter { it in 1900..2100 }.maxOrNull() ?: 0
        val validRatings = list.mapNotNull { ratings[it.id]?.takeIf { r -> r > 0 }?.coerceIn(1, 5) }
        val avgRating = if (validRatings.isNotEmpty()) validRatings.sum().toFloat() / validRatings.size else 0f
        CollectionStats(totalDur, maxYear, avgRating)
    }
}

fun findLyricMatchIndices(lines: List<String>, query: String): List<Int> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return emptyList()
    return buildList {
        for (i in lines.indices) {
            if (lines[i].lowercase().contains(q)) add(i)
        }
    }
}

internal fun csvEscape(value: String): String {
    val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
    if (!needsQuotes) return value
    return "\"${value.replace("\"", "\"\"")}\""
}

fun buildLibraryCsv(
    tracks: List<Track>,
    ratings: Map<String, Int> = emptyMap()
): String {
    val sb = StringBuilder(tracks.size * 96 + 80)
    sb.appendLine("Title,Artist,Album,Genre,Year,DurationSec,Rating,Codec,Path")
    for (t in tracks) {
        val durSec = (t.durationMs.coerceAtLeast(0L) / 1000L)
        val rating = (ratings[t.id] ?: 0).coerceIn(0, 5)
        val path = t.dataPath.orEmpty().ifBlank { t.uri }
        sb.append(csvEscape(t.title)).append(',')
        sb.append(csvEscape(t.artist)).append(',')
        sb.append(csvEscape(t.album)).append(',')
        sb.append(csvEscape(t.genre)).append(',')
        sb.append(if (t.year in 1900..2100) t.year else "").append(',')
        sb.append(durSec).append(',')
        sb.append(rating).append(',')
        sb.append(csvEscape(t.codec)).append(',')
        sb.append(csvEscape(path)).append('\n')
    }
    return sb.toString()
}

fun buildLibraryM3u8(tracks: List<Track>): String {
    val sb = StringBuilder(tracks.size * 96 + 16)
    sb.appendLine("#EXTM3U")
    for (t in tracks) {
        val durSec = (t.durationMs.coerceAtLeast(0L) / 1000L)
        val display = if (t.artist.isNotBlank()) "${t.artist} - ${t.title}" else t.title
        sb.append("#EXTINF:").append(durSec).append(',').append(display.replace("\n", " ").replace("\r", " ")).append('\n')
        sb.append(t.dataPath?.takeIf { it.isNotBlank() } ?: t.uri).append('\n')
    }
    return sb.toString()
}

data class TrackNoteSearchMatch(
    val track: Track,
    val note: String
)

fun matchTrackNotes(
    notes: Map<String, String>,
    trackById: Map<String, Track>,
    query: String,
    limit: Int = 12
): List<TrackNoteSearchMatch> {
    val q = query.trim().lowercase()
    if (q.length < 2 || notes.isEmpty()) return emptyList()
    return buildList {
        for ((trackId, rawNote) in notes) {
            val clean = rawNote.trim()
            if (clean.isEmpty()) continue
            if (!clean.lowercase().contains(q)) continue
            val track = trackById[trackId] ?: continue
            add(TrackNoteSearchMatch(track = track, note = clean))
            if (size >= limit) break
        }
    }
}

enum class RecycleBinSortMode(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    LARGEST("Largest"),
    TITLE("Title A–Z")
}

fun formatRecycleAgeBadge(trashedAtMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (trashedAtMs <= 0L) return "Unknown"
    val diffMs = (nowMs - trashedAtMs).coerceAtLeast(0L)
    val dayMs = 86_400_000L
    val days = diffMs / dayMs
    return when {
        days <= 0L -> "Today"
        days == 1L -> "1d ago"
        days < 14L -> "${days}d ago"
        days < 60L -> "${days / 7L}w ago"
        else -> "${days / 30L}mo ago"
    }
}

fun <T> filterDuplicateGroupsByQuery(
    groups: List<T>,
    query: String,
    textOf: (T) -> String
): List<T> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return groups
    return groups.filter { textOf(it).lowercase().contains(q) }
}

private val DEFAULT_NOISY_FOLDER_HINTS = listOf(
    "whatsapp", "record", "ringtone", "alarm", "notification", "voice", "call"
)

fun isSuggestedNoisyFolder(path: String): Boolean =
    DEFAULT_NOISY_FOLDER_HINTS.any { hint -> path.contains(hint, ignoreCase = true) }

fun formatSleepStatusShort(
    remainingMs: Long,
    endOfTrack: Boolean,
    remainingTracks: Int,
    endOfQueue: Boolean,
    formatRemaining: (Long) -> String
): String? = when {
    remainingMs > 0L -> formatRemaining(remainingMs)
    endOfTrack -> "1 track"
    remainingTracks > 1 -> "$remainingTracks tracks"
    endOfQueue -> "Queue end"
    else -> null
}

fun historyDayGroupLabel(
    playedAtMs: Long,
    nowMs: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
): String {
    val eventDay = Instant.ofEpochMilli(playedAtMs).atZone(zoneId).toLocalDate()
    val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
    return when {
        !eventDay.isBefore(today) -> "Today"
        eventDay == today.minusDays(1) -> "Yesterday"
        !eventDay.isBefore(today.minusDays(6)) -> "This Week"
        else -> "Earlier"
    }
}

fun matchesHistoryEvent(
    title: String,
    artist: String,
    originLabel: String,
    query: String
): Boolean {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return true
    return title.lowercase().contains(q) ||
        artist.lowercase().contains(q) ||
        originLabel.lowercase().contains(q)
}

fun filterTracksForCleanup(tracks: List<Track>, query: String): List<Track> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return tracks
    return tracks.filter { t ->
        t.title.lowercase().contains(q) ||
            t.artist.lowercase().contains(q) ||
            t.album.lowercase().contains(q) ||
            t.genre.lowercase().contains(q) ||
            (t.year in 1900..2100 && t.year.toString().contains(q))
    }
}

fun formatLoopSpanLabel(startMs: Long?, endMs: Long?): String? {
    if (startMs == null || endMs == null || endMs <= startMs) return null
    val totalSeconds = ((endMs - startMs) + 500L) / 1000L
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return when {
        mins > 0L && secs > 0L -> "${mins}m ${secs}s"
        mins > 0L -> "${mins}m"
        else -> "${totalSeconds.coerceAtLeast(1L)}s"
    }
}
