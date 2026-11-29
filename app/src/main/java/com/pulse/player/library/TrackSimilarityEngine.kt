package com.pulse.player.library

import com.pulse.player.playback.Track
import kotlin.math.abs

/**
 * Computes weighted similarity scores across local tracks (split/featured artists,
 * genre tokens, album, decade proximity, duration pacing, folder mood, and favorite affinity)
 * and interleaves results for artist diversity in radio mixes.
 */
object TrackSimilarityEngine {

    fun buildMix(
        seed: Track,
        library: List<Track>,
        limit: Int = 25,
        splitArtists: Boolean = true,
        artistExceptions: Set<String> = ArtistParser.DEFAULT_EXCEPTIONS
    ): List<Track> {
        if (library.isEmpty()) return emptyList()

        val seedArtists = normalizedArtists(seed, splitArtists, artistExceptions)
        val seedGenres = normalizedGenres(seed.genre)
        val seedDecade = decadeOf(seed.year)
        val seedAlbum = seed.album.trim().lowercase()
        val seedFolder = seed.folder.trim().lowercase()

        val ranked = library
            .asSequence()
            .filter { it.id != seed.id }
            .map { candidate ->
                val score = scoreCandidate(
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
                candidate to score
            }
            .sortedWith(
                compareByDescending<Pair<Track, Int>> { it.second }
                    .thenBy { it.first.title.lowercase() }
            )
            .take((limit * 2).coerceAtLeast(30))
            .map { it.first }
            .toList()

        val diversified = diversifyByPrimaryArtist(
            seedPrimaryArtist = primaryArtistKey(seed, splitArtists, artistExceptions),
            candidates = ranked,
            maxNeeded = (limit - 1).coerceAtLeast(0),
            splitArtists = splitArtists,
            artistExceptions = artistExceptions
        )
        return (listOf(seed) + diversified).take(limit)
    }

    internal fun scoreCandidate(
        seed: Track,
        candidate: Track,
        seedArtists: Set<String>,
        seedGenres: Set<String>,
        seedDecade: Int,
        seedAlbum: String,
        seedFolder: String,
        splitArtists: Boolean = true,
        artistExceptions: Set<String> = ArtistParser.DEFAULT_EXCEPTIONS
    ): Int {
        var score = 0

        val candGenres = normalizedGenres(candidate.genre)
        if (seedGenres.isNotEmpty() && candGenres.isNotEmpty()) {
            val sharedGenres = seedGenres.intersect(candGenres)
            if (sharedGenres.isNotEmpty()) {
                score += if (seed.genre.equals(candidate.genre, ignoreCase = true)) 38 else 26 + (sharedGenres.size - 1) * 6
            }
        }

        val candArtists = normalizedArtists(candidate, splitArtists, artistExceptions)
        val sharedArtists = seedArtists.intersect(candArtists)
        if (sharedArtists.isNotEmpty()) {
            score += if (seed.artist.equals(candidate.artist, ignoreCase = true)) 32 else 24
        }

        val candAlbum = candidate.album.trim().lowercase()
        if (seedAlbum.isNotEmpty() && candAlbum == seedAlbum && seedAlbum != "unknown album") {
            score += 14
        }

        val candDecade = decadeOf(candidate.year)
        if (seedDecade > 0 && candDecade > 0) {
            when (abs(seedDecade - candDecade)) {
                0 -> score += 12
                10 -> score += 6
            }
        }

        if (seed.durationMs > 0L && candidate.durationMs > 0L) {
            val ratioDiff = abs(candidate.durationMs - seed.durationMs).toFloat() / seed.durationMs.toFloat()
            when {
                ratioDiff <= 0.15f -> score += 10
                ratioDiff <= 0.30f -> score += 5
            }
        }

        val candFolder = candidate.folder.trim().lowercase()
        if (seedFolder.isNotEmpty() && candFolder == seedFolder) {
            score += 6
        }

        if (candidate.isFavorite) {
            score += 5
        }

        return score
    }

    private fun diversifyByPrimaryArtist(
        seedPrimaryArtist: String,
        candidates: List<Track>,
        maxNeeded: Int,
        splitArtists: Boolean,
        artistExceptions: Set<String>
    ): List<Track> {
        if (candidates.isEmpty() || maxNeeded <= 0) return emptyList()
        val remaining = candidates.toMutableList()
        val result = ArrayList<Track>(minOf(maxNeeded, candidates.size))
        var prevArtist = seedPrimaryArtist

        while (result.size < maxNeeded && remaining.isNotEmpty()) {
            val pickIdx = remaining.indexOfFirst { cand ->
                val key = primaryArtistKey(cand, splitArtists, artistExceptions)
                key.isBlank() || key != prevArtist
            }.let { idx -> if (idx >= 0) idx else 0 }

            val picked = remaining.removeAt(pickIdx)
            result.add(picked)
            prevArtist = primaryArtistKey(picked, splitArtists, artistExceptions)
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

    private fun decadeOf(year: Int): Int = if (year in 1900..2100) (year / 10) * 10 else -1
}
