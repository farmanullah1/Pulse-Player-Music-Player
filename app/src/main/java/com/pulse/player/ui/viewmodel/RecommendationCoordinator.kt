package com.pulse.player.ui.viewmodel

import com.pulse.player.data.db.PulseDb
import com.pulse.player.data.errorlog.BreadcrumbRecorder
import com.pulse.player.data.scan.norm
import com.pulse.player.data.settings.SettingsStore
import com.pulse.player.library.ArtistParser
import com.pulse.player.library.DiscoveryBundle
import com.pulse.player.library.RecommendationEngine
import com.pulse.player.library.RecommendedTrack
import com.pulse.player.playback.PlayerController
import com.pulse.player.playback.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
internal class RecommendationCoordinator(
    private val db: PulseDb,
    private val settings: SettingsStore,
    private val player: PlayerController,
    private val tracks: StateFlow<List<Track>>,
    historyRefreshNonce: StateFlow<Int>,
    private val personalizationEnabled: StateFlow<Boolean>,
    private val personalizationResetAtMs: StateFlow<Long>,
    private val splitMultiArtists: StateFlow<Boolean>,
    private val artistSplitExceptions: StateFlow<Set<String>>,
    private val scope: CoroutineScope,
    private val onSnackbar: (String) -> Unit
) {
    private val manualRefreshNonce = MutableStateFlow(0)

    val explainedTrack = MutableStateFlow<RecommendedTrack?>(null)
    val similarTracksSheet = MutableStateFlow<Pair<Track, List<RecommendedTrack>>?>(null)

    private val artistSettingsFlow = combine(splitMultiArtists, artistSplitExceptions) { split, exc ->
        split to (ArtistParser.DEFAULT_EXCEPTIONS + exc.map { norm(it) })
    }

    private val triggersFlow = combine(
        personalizationEnabled,
        personalizationResetAtMs,
        historyRefreshNonce,
        manualRefreshNonce
    ) { enabled, resetAt, histNonce, manNonce ->
        TriggerState(enabled, resetAt, histNonce + manNonce)
    }

    val discoveryBundle: StateFlow<DiscoveryBundle> = combine(
        tracks,
        triggersFlow,
        artistSettingsFlow
    ) { library, trigger, artistCfg ->
        Triple(library, trigger, artistCfg)
    }.mapLatest { (library, trigger, artistCfg) ->
        if (!trigger.enabled || library.isEmpty()) {
            return@mapLatest DiscoveryBundle(personalizationEnabled = trigger.enabled)
        }
        val (events, metas, tags) = withContext(Dispatchers.IO) {
            Triple(
                db.stats().getRecentEvents(5_000),
                db.trackMeta().allOnce(),
                db.trackTags().allOnce()
            )
        }
        withContext(Dispatchers.Default) {
            RecommendationEngine.buildBundle(
                library = library,
                events = events,
                metaList = metas,
                tagList = tags,
                personalizationEnabled = true,
                personalizationResetAtMs = trigger.resetAtMs,
                splitArtists = artistCfg.first,
                artistExceptions = artistCfg.second
            )
        }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5_000), DiscoveryBundle())

    fun refreshDiscovery() {
        manualRefreshNonce.value += 1
    }

    fun explainTrack(item: RecommendedTrack) {
        explainedTrack.value = item
    }

    fun dismissExplanation() {
        explainedTrack.value = null
    }

    fun inspectSimilarTracks(seed: Track) {
        val library = tracks.value
        if (library.isEmpty()) {
            onSnackbar("Library is empty")
            return
        }
        scope.launch {
            val enabled = personalizationEnabled.value
            val resetAt = personalizationResetAtMs.value
            val split = splitMultiArtists.value
            val exceptions = ArtistParser.DEFAULT_EXCEPTIONS + artistSplitExceptions.value.map { norm(it) }
            val (events, tags) = withContext(Dispatchers.IO) {
                val evs = if (enabled) db.stats().getRecentEvents(3_000) else emptyList()
                evs to db.trackTags().allOnce()
            }
            val list = withContext(Dispatchers.Default) {
                RecommendationEngine.buildSimilarRecommendations(
                    seed = seed,
                    library = library,
                    events = events,
                    tagList = tags,
                    personalizationEnabled = enabled,
                    personalizationResetAtMs = resetAt,
                    splitArtists = split,
                    artistExceptions = exceptions,
                    limit = 24
                )
            }
            if (list.isEmpty()) {
                onSnackbar("No similar tracks found for ${seed.title}")
            } else {
                similarTracksSheet.value = seed to list
            }
        }
    }

    fun dismissSimilarTracks() {
        similarTracksSheet.value = null
    }

    fun playRecommendationQueue(items: List<RecommendedTrack>, startIndex: Int, label: String) {
        if (items.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, items.lastIndex)
        player.playQueue(items.map { it.track }, safeIdx, shuffle = false)
        onSnackbar("Playing $label")
    }

    fun setPersonalizationEnabled(enabled: Boolean) {
        scope.launch {
            settings.setPersonalizationEnabled(enabled)
            BreadcrumbRecorder.record(if (enabled) "Enabled personalization" else "Disabled personalization")
            onSnackbar(if (enabled) "Personalized mixes enabled" else "Personalized mixes turned off")
        }
    }

    fun clearPersonalizationSignals() {
        scope.launch {
            settings.clearPersonalizationSignals()
            manualRefreshNonce.value += 1
            BreadcrumbRecorder.record("Cleared recommendation signals")
            onSnackbar("Recommendation data reset")
        }
    }

    private data class TriggerState(
        val enabled: Boolean,
        val resetAtMs: Long,
        val combinedNonce: Int
    )
}
