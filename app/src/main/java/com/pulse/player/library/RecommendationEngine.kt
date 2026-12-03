package com.pulse.player.library

import androidx.compose.runtime.Immutable
import com.pulse.player.data.db.PlayEventEntity
import com.pulse.player.data.db.TrackMetaEntity
import com.pulse.player.data.db.TrackTagEntity
import com.pulse.player.playback.Track
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

@Immutable
enum class RecommendationCategory(val label: String) {
    SMART_TRACKS("Smart Tracks"),
    DAILY_MIX("Daily Mix"),
    LOST_MEMORIES("Lost Memories"),
    UNDERRATED("Underrated Gems"),
    SIMILAR("Similar Tracks")
}

@Immutable
data class RecommendedTrack(
    val track: Track,
    val category: RecommendationCategory,
    val reason: String,
    val detailReason: String,
    val score: Double
)

@Immutable
data class DiscoveryBundle(
    val personalizationEnabled: Boolean = true,
    val smartTracks: List<RecommendedTrack> = emptyList(),
    val dailyMix: List<RecommendedTrack> = emptyList(),
    val lostMemories: List<RecommendedTrack> = emptyList(),
    val underrated: List<RecommendedTrack> = emptyList()
) {
    val hasAnyContent: Boolean
        get() = smartTracks.isNotEmpty() || dailyMix.isNotEmpty() || lostMemories.isNotEmpty() || underrated.isNotEmpty()
}

/**
 * 100% offline local recommendation engine powering Smart Tracks (co-listen graph),
 * Daily Mix (deterministic daily blend), Lost Memories (same date in prior years),
 * Underrated Gems, and history/tag-enriched Similar Tracks with transparent explanations.
 */
object RecommendationEngine {

    private const val SESSION_WINDOW_MS = 45L * 60_000L
    private const val RECENT_COOLDOWN_MS = 2L * 3_600_000L
    private const val MEMORY_COOLDOWN_DAYS = 21L
    private val MONTH_DAY_FORMATTER = DateTimeFormatter.ofPattern("MMM d", Locale.US)

    fun buildBundle(
        library: List<Track>,
        events: List<PlayEventEntity>,
        metaList: List<TrackMetaEntity> = emptyList(),
        tagList: List<TrackTagEntity> = emptyList(),
        personalizationEnabled: Boolean = true,
        personalizationResetAtMs: Long = 0L,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        splitArtists: Boolean = true,
        artistExceptions: Set<String> = ArtistParser.DEFAULT_EXCEPTIONS,
        limitPerSection: Int = 12
    ): DiscoveryBundle {
        if (!personalizationEnabled || library.isEmpty()) {
            return DiscoveryBundle(personalizationEnabled = personalizationEnabled)
        }

        val trackById = library.associateBy { it.id }
        val validEvents = events
            .asSequence()
            .filter { it.counted && it.listenedMs > 0L && it.playedAtMs >= personalizationResetAtMs && it.trackId in trackById }
            .sortedBy { it.playedAtMs }
            .toList()

        val metaById = metaList.associateBy { it.trackId }
        val tagsById = tagList.groupBy({ it.trackId }, { it.tag.trim().lowercase() })
            .mapValues { (_, list) -> list.filter { it.isNotBlank() }.toSet() }

        val playCounts = HashMap<String, Int>()
        val lastPlayed = HashMap<String, Long>()
        for (ev in validEvents) {
            playCounts[ev.trackId] = (playCounts[ev.trackId] ?: 0) + 1
            val prev = lastPlayed[ev.trackId] ?: 0L
            if (ev.playedAtMs > prev) lastPlayed[ev.trackId] = ev.playedAtMs
        }

        val coListenWeights = buildCoListenGraph(validEvents)
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()

        return DiscoveryBundle(
            personalizationEnabled = true,
            smartTracks = buildSmartTracks(
                library = library,
                trackById = trackById,
                validEvents = validEvents,
                coListenWeights = coListenWeights,
                playCounts = playCounts,
                lastPlayed = lastPlayed,
                nowMs = nowMs,
                splitArtists = splitArtists,
                artistExceptions = artistExceptions,
                limit = limitPerSection
            ),
            dailyMix = buildDailyMix(
                library = library,
                validEvents = validEvents,
                trackById = trackById,
                playCounts = playCounts,
                today = today,
                splitArtists = splitArtists,
                artistExceptions = artistExceptions,
                limit = limitPerSection
            ),
            lostMemories = buildLostMemories(
                library = library,
                trackById = trackById,
                validEvents = validEvents,
                today = today,
                zoneId = zoneId,
                lastPlayed = lastPlayed,
                nowMs = nowMs,
                limit = limitPerSection
            ),
            underrated = buildUnderrated(
                library = library,
                metaById = metaById,
                playCounts = playCounts,
                tagsById = tagsById,
                validEvents = validEvents,
                trackById = trackById,
                splitArtists = splitArtists,
                artistExceptions = artistExceptions,
                limit = limitPerSection
            )
        )
    }

    fun buildSimilarRecommendations(
        seed: Track,
        library: List<Track>,
        events: List<PlayEventEntity> = emptyList(),
        tagList: List<TrackTagEntity> = emptyList(),
        personalizationEnabled: Boolean = true,
        personalizationResetAtMs: Long = 0L,
        splitArtists: Boolean = true,
        artistExceptions: Set<String> = ArtistParser.DEFAULT_EXCEPTIONS,
        limit: Int = 20
    ): List<RecommendedTrack> {
        if (library.isEmpty()) return emptyList()

        val validEvents = if (personalizationEnabled) {
            events.asSequence()
                .filter { it.counted && it.listenedMs > 0L && it.playedAtMs >= personalizationResetAtMs }
                .sortedBy { it.playedAtMs }
                .toList()
        } else {
            emptyList()
        }
        val coListen = if (personalizationEnabled) buildCoListenGraph(validEvents) else emptyMap()
        val seedPartners = coListen[seed.id].orEmpty()

        val tagsById = tagList.groupBy({ it.trackId }, { it.tag.trim().lowercase() })
            .mapValues { (_, list) -> list.filter { it.isNotBlank() }.toSet() }
        val seedTags = tagsById[seed.id].orEmpty()

        val seedArtists = normalizedArtists(seed, splitArtists, artistExceptions)
        val seedGenres = normalizedGenres(seed.genre)
        val seedDecade = if (seed.year in 1900..2100) (seed.year / 10) * 10 else -1
        val seedAlbum = seed.album.trim().lowercase()
        val seedFolder = seed.folder.trim().lowercase()

        val ranked = library.asSequence()
            .filter { it.id != seed.id }
            .mapNotNull { candidate ->
                val baseScore = TrackSimilarityEngine.scoreCandidate(
                    seed = seed,
                    candidate = candidate,
                    seedArtists = seedArtists,
                    seedGenres = seedGenres,
                    seedDecade = seedDecade,
                    seedAlbum = seedAlbum,
                    seedFolder = seedFolder,
                    splitArtists = splitArtists,
                    artistExceptions = artistExceptions
                )
                val sharedTags = if (seedTags.isNotEmpty()) {
                    seedTags.intersect(tagsById[candidate.id].orEmpty())
                } else {
                    emptySet()
                }
                val coWeight = seedPartners[candidate.id] ?: 0.0
                val coBonus = (coWeight * 8.0).coerceAtMost(32.0)
                val tagBonus = sharedTags.size * 18.0
                val totalScore = baseScore.toDouble() + coBonus + tagBonus
                if (totalScore <= 0.0) return@mapNotNull null

                val reasons = buildList {
                    val sharedGenres = seedGenres.intersect(normalizedGenres(candidate.genre))
                    if (sharedGenres.isNotEmpty()) add("Shared genre (${sharedGenres.first()})")
                    val sharedArtist = seedArtists.intersect(normalizedArtists(candidate, splitArtists, artistExceptions))
                    if (sharedArtist.isNotEmpty()) add("Same or featured artist")
                    if (sharedTags.isNotEmpty()) add("Tagged #${sharedTags.first()}")
                    if (coWeight > 0.0) add("Often played together")
                    if (seedAlbum.isNotEmpty() && candidate.album.trim().lowercase() == seedAlbum && seedAlbum != "unknown album") {
                        add("Same album")
                    }
                    if (seedDecade > 0 && candidate.year in 1900..2100 && ((candidate.year / 10) * 10) == seedDecade) {
                        add("Same ${seedDecade}s era")
                    }
                }
                val shortReason = reasons.firstOrNull() ?: if (candidate.isFavorite) "Favourited library match" else "Matches sound profile"
                val detailReason = if (reasons.isNotEmpty()) {
                    "Matched with ${seed.title}: ${reasons.joinToString(" · ")}."
                } else {
                    "Selected for similar tempo/duration and library affinity to ${seed.title}."
                }
                RecommendedTrack(
                    track = candidate,
                    category = RecommendationCategory.SIMILAR,
                    reason = shortReason,
                    detailReason = detailReason,
                    score = totalScore
                )
            }
            .sortedWith(compareByDescending<RecommendedTrack> { it.score }.thenBy { it.track.title.lowercase() })
            .take(limit)
            .toList()

        return ranked
    }

    private fun buildCoListenGraph(sortedEvents: List<PlayEventEntity>): Map<String, Map<String, Double>> {
        if (sortedEvents.size < 2) return emptyMap()
        val graph = HashMap<String, HashMap<String, Double>>()
        for (i in sortedEvents.indices) {
            val a = sortedEvents[i]
            var j = i + 1
            while (j < sortedEvents.size && (j - i) <= 3) {
                val b = sortedEvents[j]
                val gap = b.playedAtMs - a.playedAtMs
                if (gap > SESSION_WINDOW_MS) break
                if (a.trackId != b.trackId) {
                    val weight = 1.0 / (j - i).toDouble()
                    graph.getOrPut(a.trackId) { HashMap() }.merge(b.trackId, weight, Double::plus)
                    graph.getOrPut(b.trackId) { HashMap() }.merge(a.trackId, weight, Double::plus)
                }
                j++
            }
        }
        return graph
    }

    private fun buildSmartTracks(
        library: List<Track>,
        trackById: Map<String, Track>,
        validEvents: List<PlayEventEntity>,
        coListenWeights: Map<String, Map<String, Double>>,
        playCounts: Map<String, Int>,
        lastPlayed: Map<String, Long>,
        nowMs: Long,
        splitArtists: Boolean,
        artistExceptions: Set<String>,
        limit: Int
    ): List<RecommendedTrack> {
        if (validEvents.isEmpty() && library.none { it.isFavorite }) return emptyList()

        val recentSeeds = validEvents.asReversed()
            .map { it.trackId }
            .distinct()
            .take(8)
        val seedSet = (recentSeeds + library.filter { it.isFavorite }.map { it.id }).distinct().take(16)
        if (seedSet.isEmpty()) return emptyList()

        val anchorCounts = HashMap<String, Pair<String, Double>>()
        for (seedId in seedSet) {
            val partners = coListenWeights[seedId] ?: continue
            val seedTitle = trackById[seedId]?.title ?: continue
            for ((partnerId, w) in partners) {
                if (partnerId in recentSeeds.take(3)) continue
                val existing = anchorCounts[partnerId]
                val nextWeight = (existing?.second ?: 0.0) + w
                val bestAnchor = if (existing == null || w > existing.second) seedTitle else existing.first
                anchorCounts[partnerId] = bestAnchor to nextWeight
            }
        }

        val candidates = anchorCounts.entries.mapNotNull { (trackId, anchorAndWeight) ->
            val track = trackById[trackId] ?: return@mapNotNull null
            val last = lastPlayed[trackId] ?: 0L
            if (nowMs - last < RECENT_COOLDOWN_MS && anchorCounts.size > limit) return@mapNotNull null
            val (anchorTitle, coWeight) = anchorAndWeight
            val favBonus = if (track.isFavorite) 0.5 else 0.0
            val score = coWeight * 10.0 + favBonus + (playCounts[trackId] ?: 0).coerceAtMost(5) * 0.2
            RecommendedTrack(
                track = track,
                category = RecommendationCategory.SMART_TRACKS,
                reason = "Played with $anchorTitle",
                detailReason = "Frequently queued or heard in the same 45-minute listening session as \"$anchorTitle\".",
                score = score
            )
        }.sortedWith(compareByDescending<RecommendedTrack> { it.score }.thenBy { it.track.title.lowercase() })

        if (candidates.isNotEmpty()) {
            return diversify(candidates, limit, splitArtists, artistExceptions)
        }

        // Cold-start fallback using recent/favourite artist & genre affinity when user has single plays
        val seedTrack = recentSeeds.firstOrNull()?.let { trackById[it] } ?: library.firstOrNull { it.isFavorite } ?: return emptyList()
        return buildSimilarRecommendations(
            seed = seedTrack,
            library = library,
            events = emptyList(),
            personalizationEnabled = true,
            splitArtists = splitArtists,
            artistExceptions = artistExceptions,
            limit = limit
        ).map {
            it.copy(
                category = RecommendationCategory.SMART_TRACKS,
                reason = "Matches ${seedTrack.title}",
                detailReason = "Smart starter pick matching your recent listen \"${seedTrack.title}\" (${it.reason})."
            )
        }
    }

    private fun buildDailyMix(
        library: List<Track>,
        validEvents: List<PlayEventEntity>,
        trackById: Map<String, Track>,
        playCounts: Map<String, Int>,
        today: LocalDate,
        splitArtists: Boolean,
        artistExceptions: Set<String>,
        limit: Int
    ): List<RecommendedTrack> {
        if (library.isEmpty()) return emptyList()
        val topGenres = HashMap<String, Int>()
        val topArtists = HashMap<String, Int>()
        for (ev in validEvents) {
            val t = trackById[ev.trackId] ?: continue
            normalizedGenres(t.genre).forEach { g -> topGenres[g] = (topGenres[g] ?: 0) + 1 }
            normalizedArtists(t, splitArtists, artistExceptions).forEach { a -> topArtists[a] = (topArtists[a] ?: 0) + 1 }
        }
        if (topGenres.isEmpty() && topArtists.isEmpty()) {
            library.filter { it.isFavorite }.forEach { t ->
                normalizedGenres(t.genre).forEach { g -> topGenres[g] = (topGenres[g] ?: 0) + 2 }
                normalizedArtists(t, splitArtists, artistExceptions).forEach { a -> topArtists[a] = (topArtists[a] ?: 0) + 2 }
            }
        }
        if (topGenres.isEmpty() && topArtists.isEmpty() && validEvents.isEmpty()) return emptyList()

        val rng = Random(today.toEpochDay() * 31L + library.size)
        val scored = library.map { track ->
            val genreScore = normalizedGenres(track.genre).sumOf { topGenres[it] ?: 0 }.coerceAtMost(15) * 2.5
            val artistScore = normalizedArtists(track, splitArtists, artistExceptions).sumOf { topArtists[it] ?: 0 }.coerceAtMost(15) * 3.0
            val favBonus = if (track.isFavorite) 6.0 else 0.0
            val plays = playCounts[track.id] ?: 0
            val freshnessBonus = when (plays) {
                0 -> 4.0
                in 1..3 -> 5.0
                else -> 1.5
            }
            val jitter = rng.nextDouble(0.0, 4.5)
            val total = genreScore + artistScore + favBonus + freshnessBonus + jitter

            val mainArtist = if (splitArtists) {
                ArtistParser.split(track.artist, exceptions = artistExceptions).firstOrNull()?.takeIf { it.isNotBlank() } ?: track.artist
            } else {
                track.artist
            }
            val mainGenre = ArtistParser.splitGenres(track.genre).firstOrNull()?.takeIf { it.isNotBlank() }
            val reason = when {
                artistScore > 0 -> "Daily rotation · $mainArtist"
                mainGenre != null && genreScore > 0 -> "Today's $mainGenre vibe"
                track.isFavorite -> "Favourite refresher"
                else -> "Today's discovery pick"
            }
            val detail = "Selected for today's Daily Mix (${today}) using your listening affinity for ${mainGenre ?: mainArtist} with fresh track balance."
            RecommendedTrack(
                track = track,
                category = RecommendationCategory.DAILY_MIX,
                reason = reason,
                detailReason = detail,
                score = total
            )
        }.sortedByDescending { it.score }

        return diversify(scored, limit, splitArtists, artistExceptions)
    }

    private fun buildLostMemories(
        library: List<Track>,
        trackById: Map<String, Track>,
        validEvents: List<PlayEventEntity>,
        today: LocalDate,
        zoneId: ZoneId,
        lastPlayed: Map<String, Long>,
        nowMs: Long,
        limit: Int
    ): List<RecommendedTrack> {
        if (validEvents.isEmpty() || library.isEmpty()) return emptyList()
        val cooldownMs = MEMORY_COOLDOWN_DAYS * 86_400_000L

        data class MemoryAccum(var exactDayHits: Int = 0, var nearDayHits: Int = 0, val years: LinkedHashSet<Int> = LinkedHashSet())
        val byTrack = HashMap<String, MemoryAccum>()

        for (ev in validEvents) {
            val date = Instant.ofEpochMilli(ev.playedAtMs).atZone(zoneId).toLocalDate()
            if (date.year >= today.year) continue
            val sameYearBaseline = LocalDate.of(today.year, date.month, date.dayOfMonth.coerceAtMost(today.lengthOfMonth()))
            val dayDelta = abs(ChronoUnit.DAYS.between(sameYearBaseline, today))
            if (dayDelta <= 3L) {
                val acc = byTrack.getOrPut(ev.trackId) { MemoryAccum() }
                if (date.monthValue == today.monthValue && date.dayOfMonth == today.dayOfMonth) {
                    acc.exactDayHits++
                } else {
                    acc.nearDayHits++
                }
                acc.years += date.year
            }
        }

        val todayLabel = today.format(MONTH_DAY_FORMATTER)
        return byTrack.entries.mapNotNull { (trackId, acc) ->
            val track = trackById[trackId] ?: return@mapNotNull null
            val last = lastPlayed[trackId] ?: 0L
            val yearsSorted = acc.years.sorted()
            val yearsText = yearsSorted.joinToString(", ")
            val unplayedBonus = if (nowMs - last >= cooldownMs) 10.0 else 0.0
            val score = acc.exactDayHits * 8.0 + acc.nearDayHits * 3.0 + yearsSorted.size * 4.0 + unplayedBonus
            val shortReason = if (acc.exactDayHits > 0) {
                "$todayLabel in ${yearsSorted.first()}"
            } else {
                "This week in ${yearsSorted.first()}"
            }
            val totalHits = acc.exactDayHits + acc.nearDayHits
            RecommendedTrack(
                track = track,
                category = RecommendationCategory.LOST_MEMORIES,
                reason = shortReason,
                detailReason = "You played \"${track.title}\" $totalHits time(s) around $todayLabel in $yearsText.",
                score = score
            )
        }.sortedWith(compareByDescending<RecommendedTrack> { it.score }.thenBy { it.track.title.lowercase() })
            .take(limit)
    }

    private fun buildUnderrated(
        library: List<Track>,
        metaById: Map<String, TrackMetaEntity>,
        playCounts: Map<String, Int>,
        tagsById: Map<String, Set<String>>,
        validEvents: List<PlayEventEntity>,
        trackById: Map<String, Track>,
        splitArtists: Boolean,
        artistExceptions: Set<String>,
        limit: Int
    ): List<RecommendedTrack> {
        if (library.isEmpty()) return emptyList()
        val likedArtists = HashSet<String>()
        for (ev in validEvents) {
            val t = trackById[ev.trackId] ?: continue
            likedArtists += normalizedArtists(t, splitArtists, artistExceptions)
        }

        val scored = library.mapNotNull { track ->
            val plays = playCounts[track.id] ?: 0
            if (plays > 3) return@mapNotNull null

            val rating = metaById[track.id]?.rating ?: 0
            val hasTags = tagsById[track.id]?.isNotEmpty() == true
            val matchesLikedArtist = normalizedArtists(track, splitArtists, artistExceptions).any { it in likedArtists }
            if (rating < 3 && !track.isFavorite && !hasTags && !matchesLikedArtist) return@mapNotNull null

            var score = (4 - plays) * 3.0
            if (rating >= 4) score += rating * 6.0
            else if (rating == 3) score += 8.0
            if (track.isFavorite) score += 14.0
            if (hasTags) score += 6.0
            if (matchesLikedArtist) score += 5.0

            val shortReason = when {
                rating >= 4 -> "$rating★ rated · $plays play${if (plays == 1) "" else "s"}"
                track.isFavorite -> "Favourited · $plays play${if (plays == 1) "" else "s"}"
                hasTags -> "Tagged gem · $plays play${if (plays == 1) "" else "s"}"
                else -> "Rare ${track.artist} cut"
            }
            val detail = buildString {
                append("Only $plays recorded play(s)")
                if (rating > 0) append(", rated $rating/5 stars")
                if (track.isFavorite) append(", marked as Favourite")
                if (matchesLikedArtist) append(", by an artist you enjoy")
                append(".")
            }
            RecommendedTrack(
                track = track,
                category = RecommendationCategory.UNDERRATED,
                reason = shortReason,
                detailReason = detail,
                score = score
            )
        }.sortedWith(compareByDescending<RecommendedTrack> { it.score }.thenBy { it.track.title.lowercase() })

        return diversify(scored, limit, splitArtists, artistExceptions)
    }

    private fun diversify(
        ranked: List<RecommendedTrack>,
        limit: Int,
        splitArtists: Boolean,
        artistExceptions: Set<String>
    ): List<RecommendedTrack> {
        if (ranked.isEmpty() || limit <= 0) return emptyList()
        val remaining = ranked.toMutableList()
        val result = ArrayList<RecommendedTrack>(minOf(limit, ranked.size))
        var prevArtist = ""
        while (result.size < limit && remaining.isNotEmpty()) {
            val pickIdx = remaining.indexOfFirst { cand ->
                val key = primaryArtistKey(cand.track, splitArtists, artistExceptions)
                key.isBlank() || key != prevArtist
            }.let { idx -> if (idx >= 0) idx else 0 }
            val picked = remaining.removeAt(pickIdx)
            result += picked
            prevArtist = primaryArtistKey(picked.track, splitArtists, artistExceptions)
        }
        return result
    }

    private fun normalizedArtists(
        track: Track,
        splitArtists: Boolean,
        exceptions: Set<String>
    ): Set<String> {
        val raw = track.artist.trim()
        val base = if (raw.isBlank() || raw.equals("Unknown Artist", ignoreCase = true)) {
            emptyList()
        } else if (splitArtists) {
            ArtistParser.split(raw, exceptions = exceptions)
        } else {
            listOf(raw)
        }
        val (_, featured) = ArtistParser.extractFeatured(track.title)
        return (base + featured)
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() && it != "unknown artist" }
            .toSet()
    }

    private fun primaryArtistKey(
        track: Track,
        splitArtists: Boolean,
        exceptions: Set<String>
    ): String {
        val raw = track.artist.trim()
        if (raw.isBlank()) return ""
        val first = if (splitArtists) ArtistParser.split(raw, exceptions = exceptions).firstOrNull() ?: raw else raw
        return first.trim().lowercase()
    }

    private fun normalizedGenres(raw: String): Set<String> =
        ArtistParser.splitGenres(raw)
            .map { it.lowercase() }
            .filter { it.isNotBlank() && it != "unknown" }
            .toSet()
}
