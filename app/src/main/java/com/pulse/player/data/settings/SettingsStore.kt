package com.pulse.player.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.util.UUID

class SettingsStore internal constructor(
    private val store: DataStore<Preferences>,
    private val secureApiKeyStore: SecureApiKeyStore
) {
    constructor(ctx: Context) : this(ctx.dataStore, SecureApiKeyStore(ctx.applicationContext))

    private val K = SettingsKeys
    val customization = CustomizationStore(store)
    private val keyMigrationMutex = Mutex()
    @Volatile
    private var legacyKeyMigrated = false

    private fun Float.safeCoerceIn(min: Float, max: Float, fallback: Float): Float =
        if (isFinite()) coerceIn(min, max) else fallback

    private suspend fun ensureLegacyKeyMigrated() {
        if (legacyKeyMigrated) return
        keyMigrationMutex.withLock {
            if (legacyKeyMigrated) return
            val prefs = store.data.first()
            val legacy = prefs[K.legacyGeminiApiKey]?.trim().orEmpty()
            if (legacy.isNotBlank()) {
                val existing = secureApiKeyStore.getApiKey()
                if (existing.isBlank()) {
                    secureApiKeyStore.setApiKey(legacy)
                }
                store.edit { it.remove(K.legacyGeminiApiKey) }
            } else if (prefs.contains(K.legacyGeminiApiKey)) {
                store.edit { it.remove(K.legacyGeminiApiKey) }
            }
            if (!secureApiKeyStore.hasLoaded()) {
                secureApiKeyStore.getApiKey()
            }
            legacyKeyMigrated = true
        }
    }

    val themeMode: Flow<ThemeMode> = store.data.map {
        runCatching { ThemeMode.valueOf(it[K.theme] ?: "DARK") }.getOrDefault(ThemeMode.DARK)
    }

    val skinId: Flow<String> = store.data.map { it[K.skin] ?: "studio_amber" }
    val playerThemeId: Flow<String> = store.data.map { it[K.player] ?: "atmospheric_queue" }
    val playerLayoutId: Flow<String> = store.data.map { it[K.playerLayout] ?: "atmospheric_queue" }
    val wallpaperPath: Flow<String?> = store.data.map { it[K.wallpaper] }
    val reducedMotion: Flow<Boolean> = store.data.map { it[K.reduced] ?: false }
    val dynamicAccent: Flow<Boolean> = store.data.map { it[K.dynamic] ?: true }
    val minDurationSec: Flow<Int> = store.data.map { it[K.minDur] ?: 30 }
    val fadeEnabled: Flow<Boolean> = store.data.map { it[K.fade] ?: true }
    val excludedFolders: Flow<Set<String>> = store.data.map { it[K.excluded] ?: emptySet() }
    val safTrees: Flow<Set<String>> = store.data.map { it[K.safTrees] ?: emptySet() }
    val songSortKey: Flow<String> = store.data.map { it[K.songSortKey] ?: "dateAdded" }
    val songSortOrder: Flow<Int> = store.data.map { it[K.songSortOrder] ?: -1 }
    val geminiApiKey: Flow<String?> = flow {
        ensureLegacyKeyMigrated()
        emitAll(secureApiKeyStore.apiKeyFlow)
    }

    suspend fun lastGoodScanAt(): Long? = store.data.first()[K.lastGoodScanAt]

    suspend fun setLastGoodScanAt(ms: Long) {
        store.edit { it[K.lastGoodScanAt] = ms }
    }

    suspend fun audioPermissionAsked(): Boolean = store.data.first()[K.audioAsked] ?: false

    suspend fun setAudioPermissionAsked(asked: Boolean) {
        store.edit { it[K.audioAsked] = asked }
    }

    suspend fun setGeminiApiKey(key: String) {
        ensureLegacyKeyMigrated()
        secureApiKeyStore.setApiKey(key)
        store.edit { it.remove(K.legacyGeminiApiKey) }
    }

    suspend fun effectiveGeminiApiKey(): String {
        ensureLegacyKeyMigrated()
        return secureApiKeyStore.getApiKey()
    }

    suspend fun setTheme(m: ThemeMode) = store.edit { it[K.theme] = m.name }
    suspend fun setSkin(id: String) = store.edit {
        it[K.skin] = id
        it.remove(K.wallpaper)
    }
    suspend fun setPlayerTheme(id: String) = store.edit { it[K.player] = id }
    suspend fun setPlayerLayout(id: String) = store.edit { it[K.playerLayout] = id }
    suspend fun setWallpaper(path: String?) = store.edit {
        if (path == null) it.remove(K.wallpaper) else it[K.wallpaper] = path
    }
    suspend fun setReduced(v: Boolean) = store.edit { it[K.reduced] = v }
    suspend fun setDynamic(v: Boolean) = store.edit { it[K.dynamic] = v }
    suspend fun setMinDuration(s: Int) = store.edit { it[K.minDur] = s }
    suspend fun setFade(v: Boolean) = store.edit { it[K.fade] = v }
    suspend fun addSafTree(uri: String) = store.edit {
        it[K.safTrees] = (it[K.safTrees] ?: emptySet()) + uri
    }
    suspend fun removeSafTree(uri: String) = store.edit {
        it[K.safTrees] = (it[K.safTrees] ?: emptySet()) - uri
    }
    suspend fun saveQueue(ids: List<String>, index: Int, pos: Long) = store.edit {
        val capped = if (ids.size > 2500) {
            val start = (index - 500).coerceIn(0, (ids.size - 2500).coerceAtLeast(0))
            val end = (start + 2500).coerceAtMost(ids.size)
            val sliced = ids.subList(start, end)
            it[K.queueIndex] = (index - start).coerceIn(0, (sliced.lastIndex).coerceAtLeast(0))
            sliced
        } else {
            it[K.queueIndex] = index
            ids
        }
        it[K.queueIds] = capped.joinToString("\n")
        it[K.queuePos] = pos
    }

    val queue: Flow<Triple<List<String>, Int, Long>> = store.data.map {
        val ids = (it[K.queueIds] ?: "").split("\n").filter(String::isNotBlank)
        val idx = it[K.queueIndex] ?: 0
        val pos = it[K.queuePos] ?: 0L
        Triple(ids, idx, pos)
    }

    suspend fun installId(): String {
        val existing = store.data.first()[K.deviceId]
        if (!existing.isNullOrBlank()) return existing
        val newId = UUID.randomUUID().toString().replace("-", "").take(16)
        store.edit { it[K.deviceId] = newId }
        return newId
    }

    suspend fun excludedFoldersNow(): Set<String> = store.data.first()[K.excluded] ?: emptySet()

    suspend fun addExcludedFolders(folders: Set<String>) {
        store.edit {
            val cur = it[K.excluded] ?: emptySet()
            it[K.excluded] = cur + folders
        }
    }

    suspend fun removeExcludedFolder(folder: String) {
        store.edit {
            val cur = it[K.excluded] ?: emptySet()
            it[K.excluded] = cur - folder
        }
    }

    suspend fun clearExcludedFolders() {
        store.edit { it.remove(K.excluded) }
    }

    val pinnedFolders: Flow<Set<String>> = store.data.map { it[K.pinnedFolders] ?: emptySet() }

    suspend fun togglePinnedFolder(folder: String) {
        val clean = folder.trim()
        if (clean.isEmpty()) return
        store.edit {
            val cur = it[K.pinnedFolders] ?: emptySet()
            it[K.pinnedFolders] = if (clean in cur) cur - clean else cur + clean
        }
    }

    val pinnedAlbums: Flow<Set<String>> = store.data.map { it[K.pinnedAlbums] ?: emptySet() }

    suspend fun togglePinnedAlbum(albumKey: String) {
        val clean = albumKey.trim().lowercase()
        if (clean.isEmpty()) return
        store.edit {
            val cur = it[K.pinnedAlbums] ?: emptySet()
            it[K.pinnedAlbums] = if (clean in cur) cur - clean else cur + clean
        }
    }

    val pinnedArtists: Flow<Set<String>> = store.data.map { it[K.pinnedArtists] ?: emptySet() }

    suspend fun togglePinnedArtist(artistKey: String) {
        val clean = artistKey.trim().lowercase()
        if (clean.isEmpty()) return
        store.edit {
            val cur = it[K.pinnedArtists] ?: emptySet()
            it[K.pinnedArtists] = if (clean in cur) cur - clean else cur + clean
        }
    }

    val pinnedPlaylists: Flow<Set<String>> = store.data.map { it[K.pinnedPlaylists] ?: emptySet() }

    suspend fun togglePinnedPlaylist(playlistId: String) {
        val clean = playlistId.trim()
        if (clean.isEmpty()) return
        store.edit {
            val cur = it[K.pinnedPlaylists] ?: emptySet()
            it[K.pinnedPlaylists] = if (clean in cur) cur - clean else cur + clean
        }
    }

    suspend fun lastBackup(): String? = store.data.first()[K.lastBackup]
    suspend fun setLastBackup(json: String) {
        store.edit { it[K.lastBackup] = json }
    }

    suspend fun sortRawOrNull(): Map<String, Any?>? =
        SettingsJsonCodecs.decodeSortRaw(store.data.first()[K.sortRaw])

    suspend fun saveSortRaw(map: Map<String, Any?>) {
        val json = JSONObject(map).toString()
        store.edit {
            it[K.sortRaw] = json
            val allSong = map["All_Song"] as? Map<*, *>
            if (allSong != null) {
                val key = allSong["key"] as? String
                val order = (allSong["order"] as? Number)?.toInt()
                if (key != null) it[K.songSortKey] = key
                if (order != null) it[K.songSortOrder] = order
            }
        }
    }

    val colorSource: Flow<ColorSource> = store.data.map {
        runCatching { ColorSource.valueOf(it[K.colorSource] ?: "PULSE_PALETTE") }
            .getOrDefault(ColorSource.PULSE_PALETTE)
    }
    /** Custom seed color as ARGB int; 0 means "use default Cyan". */
    val seedColor: Flow<Int> = store.data.map { it[K.seedColor] ?: 0 }
    val cornerRadiusDp: Flow<Int> = store.data.map { (it[K.cornerRadius] ?: 16).coerceIn(0, 32) }
    val buttonPresetId: Flow<String> = store.data.map { it[K.buttonPreset] ?: "centered" }
    val onlineFeaturesEnabled: Flow<Boolean> = store.data.map { it[K.onlineFeaturesEnabled] ?: false }
    val offlineOnlyMode: Flow<Boolean> = store.data.map { it[K.offlineOnlyMode] ?: false }
    val animationIntensity: Flow<Int> = store.data.map { (it[K.animationIntensity] ?: 2).coerceIn(0, 2) }
    val listDensity: Flow<Int> = store.data.map { (it[K.listDensity] ?: 1).coerceIn(0, 2) }
    val albumGridColumns: Flow<Int> = store.data.map { (it[K.albumGridColumns] ?: 2).coerceIn(2, 4) }
    val minFileSizeKb: Flow<Int> = store.data.map { (it[K.minFileSizeKb] ?: 0).coerceAtLeast(0) }
    val crossfadeSeconds: Flow<Int> = store.data.map { (it[K.crossfadeSecs] ?: 0).coerceIn(0, 12) }
    val homeTabsList: Flow<List<String>> = store.data.map {
        val raw = it[K.homeTabs]?.split(",")?.map { s -> s.trim() }?.filter { s -> s.isNotBlank() }
        if (!raw.isNullOrEmpty()) raw else listOf("For you", "Songs", "Playlists", "Folders", "Albums", "Artists")
    }
    val fontStyle: Flow<FontStylePreset> = store.data.map { prefs ->
        val raw = prefs[K.fontStyle]
        FontStylePreset.entries.firstOrNull { it.id == raw } ?: FontStylePreset.MODERN
    }
    val seekStyle: Flow<SeekStylePreset> = store.data.map { prefs ->
        val raw = prefs[K.seekStyle]
        SeekStylePreset.entries.firstOrNull { it.id == raw } ?: SeekStylePreset.WAVEFORM
    }
    val hiddenPlayerElements: Flow<Set<String>> = store.data.map {
        it[K.hiddenPlayerElements] ?: emptySet()
    }
    val customButtonOrder: Flow<List<String>> = store.data.map { prefs ->
        val raw = prefs[K.customButtonOrder]?.split(",")?.map { s -> s.trim() }?.filter { s -> s.isNotBlank() }
        if (!raw.isNullOrEmpty()) raw else listOf(
            "Shuffle", "Previous", "Play/Pause", "Next", "Repeat", "Favorite", "Queue", "More"
        )
    }
    val forYouSectionOrder: Flow<List<String>> = store.data.map { prefs ->
        val raw = prefs[K.forYouOrder]?.split(",")?.map { s -> s.trim() }?.filter { s -> s.isNotBlank() }
        if (!raw.isNullOrEmpty()) raw else DEFAULT_FOR_YOU_SECTIONS
    }
    val hiddenForYouSections: Flow<Set<String>> = store.data.map {
        it[K.hiddenForYouSections] ?: emptySet()
    }
    val sleepFadeSec: Flow<Int> = store.data.map { (it[K.sleepFadeSec] ?: 10).coerceIn(0, 30) }
    val splitPlayerUpperRatio: Flow<Float> = store.data.map {
        (it[K.splitPlayerUpperRatio] ?: 0.40f).safeCoerceIn(0.35f, 0.72f, 0.40f)
    }
    val playerCoverShape: Flow<String> = store.data.map {
        it[K.playerCoverShape] ?: "ROUNDED"
    }
    val playerBackdropBlur: Flow<Float> = store.data.map {
        (it[K.playerBackdropBlur] ?: 0.60f).safeCoerceIn(0f, 1f, 0.60f)
    }
    val playerBackdropDim: Flow<Float> = store.data.map {
        (it[K.playerBackdropDim] ?: 0.55f).safeCoerceIn(0.10f, 0.90f, 0.55f)
    }
    val playerArtworkGlow: Flow<Boolean> = store.data.map {
        it[K.playerArtworkGlow] ?: true
    }
    val playerSwipeSkip: Flow<Boolean> = store.data.map {
        it[K.playerSwipeSkip] ?: true
    }
    val playerSeekbarHeight: Flow<String> = store.data.map {
        it[K.playerSeekbarHeight] ?: "MEDIUM"
    }

    suspend fun setColorSource(s: ColorSource) = store.edit { it[K.colorSource] = s.name }
    suspend fun setSeedColor(argb: Int) = store.edit { it[K.seedColor] = argb }
    suspend fun setCornerRadius(dp: Int) = store.edit { it[K.cornerRadius] = dp.coerceIn(0, 32) }
    suspend fun setButtonPreset(id: String) = store.edit { it[K.buttonPreset] = id }
    suspend fun setOnlineFeaturesEnabled(v: Boolean) = store.edit { it[K.onlineFeaturesEnabled] = v }
    suspend fun setOfflineOnlyMode(v: Boolean) = store.edit { it[K.offlineOnlyMode] = v }
    suspend fun setAnimationIntensity(v: Int) = store.edit { it[K.animationIntensity] = v.coerceIn(0, 2) }
    suspend fun setListDensity(v: Int) = store.edit { it[K.listDensity] = v.coerceIn(0, 2) }
    suspend fun setAlbumGridColumns(v: Int) = store.edit { it[K.albumGridColumns] = v.coerceIn(2, 4) }
    suspend fun setMinFileSizeKb(v: Int) = store.edit { it[K.minFileSizeKb] = v.coerceAtLeast(0) }
    suspend fun setCrossfadeSeconds(sec: Int) = store.edit { it[K.crossfadeSecs] = sec.coerceIn(0, 12) }
    suspend fun setSleepFadeSec(sec: Int) = store.edit { it[K.sleepFadeSec] = sec.coerceIn(0, 30) }
    suspend fun setSplitPlayerUpperRatio(ratio: Float) = store.edit {
        it[K.splitPlayerUpperRatio] = ratio.safeCoerceIn(0.35f, 0.72f, 0.40f)
    }
    suspend fun setPlayerCoverShape(shape: String) = store.edit { it[K.playerCoverShape] = shape }
    suspend fun setPlayerBackdropBlur(blur: Float) = store.edit { it[K.playerBackdropBlur] = blur.safeCoerceIn(0f, 1f, 0.60f) }
    suspend fun setPlayerBackdropDim(dim: Float) = store.edit { it[K.playerBackdropDim] = dim.safeCoerceIn(0.10f, 0.90f, 0.55f) }
    suspend fun setPlayerArtworkGlow(enabled: Boolean) = store.edit { it[K.playerArtworkGlow] = enabled }
    suspend fun setPlayerSwipeSkip(enabled: Boolean) = store.edit { it[K.playerSwipeSkip] = enabled }
    suspend fun setPlayerSeekbarHeight(height: String) = store.edit { it[K.playerSeekbarHeight] = height }
    suspend fun setHomeTabs(tabs: List<String>) = store.edit { it[K.homeTabs] = tabs.joinToString(",") }
    suspend fun setFontStyle(preset: FontStylePreset) = store.edit { it[K.fontStyle] = preset.id }
    suspend fun setSeekStyle(preset: SeekStylePreset) = store.edit { it[K.seekStyle] = preset.id }
    suspend fun setPlayerElementVisible(key: String, visible: Boolean) = store.edit { prefs ->
        val cur = prefs[K.hiddenPlayerElements] ?: emptySet()
        prefs[K.hiddenPlayerElements] = if (visible) cur - key else cur + key
    }
    suspend fun clearHiddenPlayerElements() = store.edit { it.remove(K.hiddenPlayerElements) }
    suspend fun setCustomButtonOrder(order: List<String>) = store.edit {
        it[K.customButtonOrder] = order.joinToString(",")
    }
    suspend fun setForYouSectionOrder(order: List<String>) = store.edit {
        it[K.forYouOrder] = order.joinToString(",")
    }
    suspend fun setForYouSectionVisible(key: String, visible: Boolean) = store.edit { prefs ->
        val cur = prefs[K.hiddenForYouSections] ?: emptySet()
        prefs[K.hiddenForYouSections] = if (visible) cur - key else cur + key
    }
    suspend fun resetForYouLayout() = store.edit {
        it.remove(K.forYouOrder)
        it.remove(K.hiddenForYouSections)
    }

    val recentSearches: Flow<List<String>> = store.data.map { prefs ->
        SettingsJsonCodecs.decodeRecentSearches(prefs[K.recentSearchesJson])
    }

    suspend fun addRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        store.edit { prefs ->
            prefs[K.recentSearchesJson] = SettingsJsonCodecs.encodeRecentSearchAdded(prefs[K.recentSearchesJson], clean)
        }
    }

    suspend fun removeRecentSearch(query: String) {
        store.edit { prefs ->
            prefs[K.recentSearchesJson] = SettingsJsonCodecs.encodeRecentSearchRemoved(prefs[K.recentSearchesJson], query)
        }
    }

    suspend fun clearRecentSearches() = store.edit { it.remove(K.recentSearchesJson) }

    val customSoundProfiles: Flow<List<SoundProfile>> = store.data.map { prefs ->
        SettingsJsonCodecs.decodeSoundProfiles(prefs[K.customSoundProfilesJson])
    }

    val activeSoundProfileId: Flow<String> = store.data.map {
        it[K.activeSoundProfileId] ?: "builtin_flat"
    }

    suspend fun setActiveSoundProfileId(id: String) = store.edit {
        it[K.activeSoundProfileId] = id
    }

    suspend fun saveCustomSoundProfile(profile: SoundProfile) {
        store.edit { prefs ->
            prefs[K.customSoundProfilesJson] =
                SettingsJsonCodecs.encodeSoundProfileSaved(prefs[K.customSoundProfilesJson], profile)
            prefs[K.activeSoundProfileId] = profile.id
        }
    }

    suspend fun deleteCustomSoundProfile(id: String) {
        store.edit { prefs ->
            prefs[K.customSoundProfilesJson] =
                SettingsJsonCodecs.encodeSoundProfileDeleted(prefs[K.customSoundProfilesJson], id)
            if (prefs[K.activeSoundProfileId] == id) {
                prefs[K.activeSoundProfileId] = "builtin_flat"
            }
        }
    }

    val replayGainMode: Flow<ReplayGainMode> = store.data.map { prefs ->
        runCatching { ReplayGainMode.valueOf(prefs[K.replayGainMode] ?: "OFF") }
            .getOrDefault(ReplayGainMode.OFF)
    }
    val replayGainPreampDb: Flow<Float> = store.data.map { prefs ->
        (prefs[K.replayGainPreampDb] ?: 0f).safeCoerceIn(-6f, 6f, 0f)
    }
    val crossfadeEqualPower: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.crossfadeEqualPower] ?: true
    }
    val autoResumeOnDeviceConnect: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.autoResumeOnDeviceConnect] ?: false
    }
    val smartAlbumGapless: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.smartAlbumGapless] ?: true
    }
    val eqChannelBalance: Flow<Float> = store.data.map { prefs ->
        (prefs[K.eqChannelBalance] ?: 0f).safeCoerceIn(-1f, 1f, 0f)
    }
    val eqMonoMode: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.eqMonoMode] ?: false
    }
    val eqLimiterEnabled: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.eqLimiterEnabled] ?: true
    }
    val drivingKeepScreenOn: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.drivingKeepScreenOn] ?: true
    }
    val deviceProfileMap: Flow<Map<String, String>> = store.data.map { prefs ->
        SettingsJsonCodecs.decodeStringMap(prefs[K.deviceProfilesJson])
    }

    suspend fun setReplayGainMode(mode: ReplayGainMode) = store.edit {
        it[K.replayGainMode] = mode.name
    }
    suspend fun setReplayGainPreampDb(db: Float) = store.edit {
        it[K.replayGainPreampDb] = db.safeCoerceIn(-6f, 6f, 0f)
    }
    suspend fun setCrossfadeEqualPower(enabled: Boolean) = store.edit {
        it[K.crossfadeEqualPower] = enabled
    }
    suspend fun setAutoResumeOnDeviceConnect(enabled: Boolean) = store.edit {
        it[K.autoResumeOnDeviceConnect] = enabled
    }
    suspend fun setSmartAlbumGapless(enabled: Boolean) = store.edit {
        it[K.smartAlbumGapless] = enabled
    }
    suspend fun setEqChannelBalance(balance: Float) = store.edit {
        it[K.eqChannelBalance] = balance.safeCoerceIn(-1f, 1f, 0f)
    }
    suspend fun setEqMonoMode(enabled: Boolean) = store.edit {
        it[K.eqMonoMode] = enabled
    }
    suspend fun setEqLimiterEnabled(enabled: Boolean) = store.edit {
        it[K.eqLimiterEnabled] = enabled
    }
    suspend fun setDrivingKeepScreenOn(enabled: Boolean) = store.edit {
        it[K.drivingKeepScreenOn] = enabled
    }
    suspend fun setDeviceProfile(deviceKey: String, profileId: String?) {
        val cleanKey = deviceKey.trim()
        if (cleanKey.isBlank()) return
        store.edit { prefs ->
            prefs[K.deviceProfilesJson] =
                SettingsJsonCodecs.encodeLegacyDeviceProfile(prefs[K.deviceProfilesJson], cleanKey, profileId)
            val existing = DeviceDspRuleCodec.decodeMap(prefs[K.deviceDspRulesJson])[cleanKey]
                ?: DeviceDspRule(deviceKey = cleanKey)
            val updated = existing.copy(profileId = profileId?.takeIf { it.isNotBlank() })
            prefs[K.deviceDspRulesJson] = DeviceDspRuleCodec.applyRule(prefs[K.deviceDspRulesJson], updated)
        }
    }

    val splitMultiArtists: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.splitMultiArtists] ?: true
    }

    suspend fun setSplitMultiArtists(enabled: Boolean) = store.edit {
        it[K.splitMultiArtists] = enabled
    }

    val artistSplitExceptions: Flow<Set<String>> = store.data.map { prefs ->
        SettingsJsonCodecs.decodeArtistSplitExceptions(prefs[K.artistSplitExceptionsJson])
    }

    suspend fun setArtistSplitExceptions(exceptions: Set<String>) {
        store.edit { prefs ->
            prefs[K.artistSplitExceptionsJson] = SettingsJsonCodecs.encodeArtistSplitExceptions(exceptions)
        }
    }

    suspend fun addArtistSplitException(name: String) {
        val clean = name.trim().lowercase()
        if (clean.isBlank()) return
        store.edit { prefs ->
            prefs[K.artistSplitExceptionsJson] =
                SettingsJsonCodecs.encodeArtistSplitExceptionAdded(prefs[K.artistSplitExceptionsJson], clean)
        }
    }

    suspend fun removeArtistSplitException(name: String) {
        val clean = name.trim().lowercase()
        store.edit { prefs ->
            prefs[K.artistSplitExceptionsJson] =
                SettingsJsonCodecs.encodeArtistSplitExceptionRemoved(prefs[K.artistSplitExceptionsJson], clean)
        }
    }

    val folderViewTreeMode: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.folderViewTreeMode] ?: false
    }

    suspend fun setFolderViewTreeMode(enabled: Boolean) = store.edit {
        it[K.folderViewTreeMode] = enabled
    }

    val deviceDspRules: Flow<Map<String, DeviceDspRule>> = store.data.map { prefs ->
        DeviceDspRuleCodec.decodeMap(prefs[K.deviceDspRulesJson])
    }

    suspend fun setDeviceDspRule(rule: DeviceDspRule) {
        val cleanKey = rule.deviceKey.trim()
        if (cleanKey.isBlank()) return
        store.edit { prefs ->
            prefs[K.deviceDspRulesJson] = DeviceDspRuleCodec.applyRule(prefs[K.deviceDspRulesJson], rule)
            prefs[K.deviceProfilesJson] =
                SettingsJsonCodecs.encodeLegacyDeviceProfile(prefs[K.deviceProfilesJson], cleanKey, rule.profileId)
        }
    }

    val onboardingCompleted: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.onboardingCompleted] ?: (prefs[K.audioAsked] == true || prefs[K.lastGoodScanAt] != null)
    }

    suspend fun onboardingCompletedNow(): Boolean = onboardingCompleted.first()

    suspend fun setOnboardingCompleted(completed: Boolean) = store.edit {
        it[K.onboardingCompleted] = completed
    }

    val nowPlayingSpectrumEnabled: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.nowPlayingSpectrumEnabled] ?: true
    }

    suspend fun setNowPlayingSpectrumEnabled(enabled: Boolean) = store.edit {
        it[K.nowPlayingSpectrumEnabled] = enabled
    }

    val visualizerStyle: Flow<VisualizerStyle> = store.data.map { prefs ->
        VisualizerStyle.fromId(prefs[K.visualizerStyle])
    }

    suspend fun setVisualizerStyle(style: VisualizerStyle) = store.edit {
        it[K.visualizerStyle] = style.id
    }

    val miniPlayerPartyMode: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.miniPlayerPartyMode] ?: false
    }

    suspend fun setMiniPlayerPartyMode(enabled: Boolean) = store.edit {
        it[K.miniPlayerPartyMode] = enabled
    }

    val trackSwipeRightAction: Flow<TrackSwipeAction> = store.data.map { prefs ->
        TrackSwipeAction.fromId(prefs[K.trackSwipeRightAction], TrackSwipeAction.PLAY_NEXT)
    }

    suspend fun setTrackSwipeRightAction(action: TrackSwipeAction) = store.edit {
        it[K.trackSwipeRightAction] = action.id
    }

    val trackSwipeLeftAction: Flow<TrackSwipeAction> = store.data.map { prefs ->
        TrackSwipeAction.fromId(prefs[K.trackSwipeLeftAction], TrackSwipeAction.TOGGLE_FAVORITE)
    }

    suspend fun setTrackSwipeLeftAction(action: TrackSwipeAction) = store.edit {
        it[K.trackSwipeLeftAction] = action.id
    }

    val artworkTapAction: Flow<ArtworkGestureAction> = store.data.map { prefs ->
        ArtworkGestureAction.fromId(prefs[K.artworkTapAction], ArtworkGestureAction.PLAY_PAUSE)
    }

    suspend fun setArtworkTapAction(action: ArtworkGestureAction) = store.edit {
        it[K.artworkTapAction] = action.id
    }

    val artworkLongPressAction: Flow<ArtworkGestureAction> = store.data.map { prefs ->
        ArtworkGestureAction.fromId(prefs[K.artworkLongPressAction], ArtworkGestureAction.SONG_DETAILS)
    }

    suspend fun setArtworkLongPressAction(action: ArtworkGestureAction) = store.edit {
        it[K.artworkLongPressAction] = action.id
    }

    val personalizationEnabled: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.personalizationEnabled] ?: true
    }

    suspend fun setPersonalizationEnabled(enabled: Boolean) = store.edit {
        it[K.personalizationEnabled] = enabled
    }

    val personalizationResetAtMs: Flow<Long> = store.data.map { prefs ->
        prefs[K.personalizationResetAtMs] ?: 0L
    }

    suspend fun clearPersonalizationSignals(nowMs: Long = System.currentTimeMillis()) = store.edit {
        it[K.personalizationResetAtMs] = nowMs
    }

    val savedStudioPresets: Flow<List<SavedStudioPreset>> = store.data.map { prefs ->
        StudioPresetCodec.decodeList(prefs[K.savedStudioPresetsJson])
    }

    suspend fun saveStudioPreset(preset: SavedStudioPreset) = store.edit { prefs ->
        prefs[K.savedStudioPresetsJson] = StudioPresetCodec.upsert(prefs[K.savedStudioPresetsJson], preset)
    }

    suspend fun renameStudioPreset(id: String, newName: String) = store.edit { prefs ->
        prefs[K.savedStudioPresetsJson] = StudioPresetCodec.rename(prefs[K.savedStudioPresetsJson], id, newName)
    }

    suspend fun deleteStudioPreset(id: String) = store.edit { prefs ->
        prefs[K.savedStudioPresetsJson] = StudioPresetCodec.delete(prefs[K.savedStudioPresetsJson], id)
    }

    val lyricsTextSize: Flow<LyricsTextSize> = store.data.map { prefs ->
        LyricsTextSize.fromId(prefs[K.lyricsTextSize])
    }
    val lyricsAlignment: Flow<LyricsAlignment> = store.data.map { prefs ->
        LyricsAlignment.fromId(prefs[K.lyricsAlignment])
    }
    val lyricsLineSpacing: Flow<LyricsLineSpacing> = store.data.map { prefs ->
        LyricsLineSpacing.fromId(prefs[K.lyricsLineSpacing])
    }
    val lyricsDimLevel: Flow<LyricsDimLevel> = store.data.map { prefs ->
        LyricsDimLevel.fromId(prefs[K.lyricsDimLevel])
    }
    val lyricsSoftBlur: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.lyricsSoftBlur] ?: false
    }

    suspend fun setLyricsTextSize(size: LyricsTextSize) = store.edit { it[K.lyricsTextSize] = size.id }
    suspend fun setLyricsAlignment(alignment: LyricsAlignment) = store.edit { it[K.lyricsAlignment] = alignment.id }
    suspend fun setLyricsLineSpacing(spacing: LyricsLineSpacing) = store.edit { it[K.lyricsLineSpacing] = spacing.id }
    suspend fun setLyricsDimLevel(dim: LyricsDimLevel) = store.edit { it[K.lyricsDimLevel] = dim.id }
    suspend fun setLyricsSoftBlur(enabled: Boolean) = store.edit { it[K.lyricsSoftBlur] = enabled }

    val miniPlayerStyle: Flow<MiniPlayerStyle> = store.data.map { prefs ->
        MiniPlayerStyle.fromId(prefs[K.miniPlayerStyle])
    }
    val miniPlayerProgressPos: Flow<MiniPlayerProgressPos> = store.data.map { prefs ->
        MiniPlayerProgressPos.fromId(prefs[K.miniPlayerProgressPos])
    }
    val miniPlayerExtraAction: Flow<MiniPlayerExtraAction> = store.data.map { prefs ->
        MiniPlayerExtraAction.fromId(prefs[K.miniPlayerExtraAction])
    }
    val miniPlayerArtworkSpin: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.miniPlayerArtworkSpin] ?: true
    }
    val bottomNavLabelMode: Flow<BottomNavLabelMode> = store.data.map { prefs ->
        BottomNavLabelMode.fromId(prefs[K.bottomNavLabelMode])
    }

    suspend fun setMiniPlayerStyle(style: MiniPlayerStyle) = store.edit { it[K.miniPlayerStyle] = style.id }
    suspend fun setMiniPlayerProgressPos(pos: MiniPlayerProgressPos) = store.edit { it[K.miniPlayerProgressPos] = pos.id }
    suspend fun setMiniPlayerExtraAction(action: MiniPlayerExtraAction) = store.edit { it[K.miniPlayerExtraAction] = action.id }
    suspend fun setMiniPlayerArtworkSpin(enabled: Boolean) = store.edit { it[K.miniPlayerArtworkSpin] = enabled }
    suspend fun setBottomNavLabelMode(mode: BottomNavLabelMode) = store.edit { it[K.bottomNavLabelMode] = mode.id }

    val glassBorderStyle: Flow<GlassBorderStyle> = store.data.map { prefs ->
        GlassBorderStyle.fromId(prefs[K.glassBorderStyle])
    }
    val filmGrainEnabled: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.filmGrainEnabled] ?: true
    }
    val widgetOpacityPreset: Flow<WidgetOpacityPreset> = store.data.map { prefs ->
        WidgetOpacityPreset.fromId(prefs[K.widgetOpacityPreset])
    }
    val widgetLayoutStyle: Flow<WidgetLayoutStyle> = store.data.map { prefs ->
        WidgetLayoutStyle.fromId(prefs[K.widgetLayoutStyle])
    }
    val widgetShowProgress: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.widgetShowProgress] ?: true
    }
    val widgetShowFavorite: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.widgetShowFavorite] ?: true
    }

    suspend fun setGlassBorderStyle(style: GlassBorderStyle) = store.edit { it[K.glassBorderStyle] = style.id }
    suspend fun setFilmGrainEnabled(enabled: Boolean) = store.edit { it[K.filmGrainEnabled] = enabled }
    suspend fun setWidgetOpacityPreset(preset: WidgetOpacityPreset) = store.edit { it[K.widgetOpacityPreset] = preset.id }
    suspend fun setWidgetLayoutStyle(style: WidgetLayoutStyle) = store.edit { it[K.widgetLayoutStyle] = style.id }
    suspend fun setWidgetShowProgress(show: Boolean) = store.edit { it[K.widgetShowProgress] = show }
    suspend fun setWidgetShowFavorite(show: Boolean) = store.edit { it[K.widgetShowFavorite] = show }

    val hapticStrength: Flow<HapticStrength> = store.data.map { prefs ->
        HapticStrength.fromId(prefs[K.hapticStrength])
    }
    val seekStepSeconds: Flow<Int> = store.data.map { prefs ->
        SeekStepPreset.fromSeconds(prefs[K.seekStepSeconds]).seconds
    }
    val doubleTapSeekEnabled: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.doubleTapSeekEnabled] ?: true
    }
    val shareCardTheme: Flow<ShareCardTheme> = store.data.map { prefs ->
        ShareCardTheme.fromId(prefs[K.shareCardTheme])
    }
    val smartShuffleEnabled: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.smartShuffleEnabled] ?: true
    }
    val lastTempoPresetId: Flow<String> = store.data.map { prefs ->
        prefs[K.lastTempoPresetId] ?: "normal"
    }

    suspend fun setHapticStrength(strength: HapticStrength) = store.edit { it[K.hapticStrength] = strength.id }
    suspend fun setSeekStepSeconds(seconds: Int) = store.edit { it[K.seekStepSeconds] = SeekStepPreset.fromSeconds(seconds).seconds }
    suspend fun setDoubleTapSeekEnabled(enabled: Boolean) = store.edit { it[K.doubleTapSeekEnabled] = enabled }
    suspend fun setShareCardTheme(theme: ShareCardTheme) = store.edit { it[K.shareCardTheme] = theme.id }
    suspend fun setSmartShuffleEnabled(enabled: Boolean) = store.edit { it[K.smartShuffleEnabled] = enabled }
    suspend fun setLastTempoPresetId(presetId: String) = store.edit { it[K.lastTempoPresetId] = presetId.ifBlank { "normal" } }

    val frostedBlurIntensity: Flow<Float> = store.data.map { prefs ->
        (prefs[K.frostedBlurIntensity] ?: 0.72f).safeCoerceIn(0.20f, 1.00f, 0.72f)
    }
    val frostedTintAlpha: Flow<Float> = store.data.map { prefs ->
        (prefs[K.frostedTintAlpha] ?: 0.22f).safeCoerceIn(0.08f, 0.48f, 0.22f)
    }
    val frostedGlobalChrome: Flow<Boolean> = store.data.map { prefs ->
        prefs[K.frostedGlobalChrome] ?: true
    }

    suspend fun setFrostedBlurIntensity(value: Float) = store.edit {
        it[K.frostedBlurIntensity] = value.safeCoerceIn(0.20f, 1.00f, 0.72f)
    }
    suspend fun setFrostedTintAlpha(value: Float) = store.edit {
        it[K.frostedTintAlpha] = value.safeCoerceIn(0.08f, 0.48f, 0.22f)
    }
    suspend fun setFrostedGlobalChrome(enabled: Boolean) = store.edit {
        it[K.frostedGlobalChrome] = enabled
    }

    val defaultStartTab: Flow<String> = store.data.map { prefs ->
        val visible = parseHomeTabs(prefs[K.homeTabs])
        val raw = prefs[K.defaultStartTab]?.trim().orEmpty()
        visible.firstOrNull { it.equals(raw, ignoreCase = true) } ?: visible.first()
    }
    val heroGreetingName: Flow<String> = store.data.map { prefs ->
        PersonalizationSanitizer.sanitizeGreetingName(prefs[K.heroGreetingName].orEmpty())
    }
    val cardSurfaceStyle: Flow<CardSurfaceStyle> = store.data.map { prefs ->
        CardSurfaceStyle.fromId(prefs[K.cardSurfaceStyle])
    }
    val trackRowDensity: Flow<TrackRowDensity> = store.data.map { prefs ->
        TrackRowDensity.fromId(prefs[K.trackRowDensity])
    }
    val showRowAlbum: Flow<Boolean> = store.data.map { it[K.showRowAlbum] ?: true }
    val showRowDuration: Flow<Boolean> = store.data.map { it[K.showRowDuration] ?: true }
    val showRowCodecBadge: Flow<Boolean> = store.data.map { it[K.showRowCodecBadge] ?: true }
    val showRowArtwork: Flow<Boolean> = store.data.map { it[K.showRowArtwork] ?: true }
    val showRowFavorite: Flow<Boolean> = store.data.map { it[K.showRowFavorite] ?: true }
    val npArtworkShape: Flow<NpArtworkShape> = store.data.map { prefs ->
        NpArtworkShape.fromId(prefs[K.playerCoverShape])
    }
    val npPlayButtonShape: Flow<NpPlayButtonShape> = store.data.map { prefs ->
        NpPlayButtonShape.fromId(prefs[K.npPlayButtonShape])
    }
    val npBackgroundStyle: Flow<NpBackgroundStyle> = store.data.map { prefs ->
        NpBackgroundStyle.fromId(prefs[K.npBackgroundStyle])
    }
    val animationSpeedPreset: Flow<AnimationSpeedPreset> = store.data.map { prefs ->
        AnimationSpeedPreset.fromId(prefs[K.animationSpeedPreset])
    }
    val navTransitionStyle: Flow<NavTransitionStyle> = store.data.map { prefs ->
        NavTransitionStyle.fromId(prefs[K.navTransitionStyle])
    }
    val shakeToShuffleSensitivity: Flow<ShakeSensitivity> = store.data.map { prefs ->
        ShakeSensitivity.fromId(prefs[K.shakeToShuffleSensitivity])
    }

    suspend fun setDefaultStartTab(tab: String) = store.edit { prefs ->
        val visible = parseHomeTabs(prefs[K.homeTabs])
        val resolved = visible.firstOrNull { it.equals(tab.trim(), ignoreCase = true) } ?: visible.first()
        prefs[K.defaultStartTab] = resolved
    }

    suspend fun setHomeTabsSafe(tabs: List<String>) = store.edit { prefs ->
        val cleaned = tabs.map { it.trim() }.filter { it in DEFAULT_HOME_TABS }.distinct()
            .ifEmpty { listOf("For you") }
        prefs[K.homeTabs] = cleaned.joinToString(",")
        val currentStart = prefs[K.defaultStartTab]?.trim().orEmpty()
        if (cleaned.none { it.equals(currentStart, ignoreCase = true) }) {
            prefs[K.defaultStartTab] = cleaned.first()
        }
    }

    suspend fun setHeroGreetingName(name: String) = store.edit {
        val clean = PersonalizationSanitizer.sanitizeGreetingName(name)
        if (clean.isEmpty()) it.remove(K.heroGreetingName) else it[K.heroGreetingName] = clean
    }

    suspend fun setCardSurfaceStyle(style: CardSurfaceStyle) = store.edit { it[K.cardSurfaceStyle] = style.id }
    suspend fun setTrackRowDensity(density: TrackRowDensity) = store.edit { it[K.trackRowDensity] = density.id }
    suspend fun setShowRowAlbum(show: Boolean) = store.edit { it[K.showRowAlbum] = show }
    suspend fun setShowRowDuration(show: Boolean) = store.edit { it[K.showRowDuration] = show }
    suspend fun setShowRowCodecBadge(show: Boolean) = store.edit { it[K.showRowCodecBadge] = show }
    suspend fun setShowRowArtwork(show: Boolean) = store.edit { it[K.showRowArtwork] = show }
    suspend fun setShowRowFavorite(show: Boolean) = store.edit { it[K.showRowFavorite] = show }
    suspend fun setNpArtworkShape(shape: NpArtworkShape) = store.edit { it[K.playerCoverShape] = shape.id }
    suspend fun setNpPlayButtonShape(shape: NpPlayButtonShape) = store.edit { it[K.npPlayButtonShape] = shape.id }
    suspend fun setNpBackgroundStyle(style: NpBackgroundStyle) = store.edit { it[K.npBackgroundStyle] = style.id }
    suspend fun setAnimationSpeedPreset(preset: AnimationSpeedPreset) = store.edit { it[K.animationSpeedPreset] = preset.id }
    suspend fun setNavTransitionStyle(style: NavTransitionStyle) = store.edit { it[K.navTransitionStyle] = style.id }
    suspend fun setShakeToShuffleSensitivity(sensitivity: ShakeSensitivity) = store.edit {
        it[K.shakeToShuffleSensitivity] = sensitivity.id
    }

    suspend fun resetLayoutDefaults() = store.edit {
        it.remove(K.homeTabs)
        it.remove(K.defaultStartTab)
        it.remove(K.forYouOrder)
        it.remove(K.hiddenForYouSections)
        it.remove(K.heroGreetingName)
    }

    suspend fun resetCardStyleDefaults() = store.edit {
        it.remove(K.cornerRadius)
        it.remove(K.cardSurfaceStyle)
        it.remove(K.trackRowDensity)
        it.remove(K.showRowAlbum)
        it.remove(K.showRowDuration)
        it.remove(K.showRowCodecBadge)
        it.remove(K.showRowArtwork)
        it.remove(K.showRowFavorite)
    }

    suspend fun resetNowPlayingStyleDefaults() = store.edit {
        it.remove(K.playerCoverShape)
        it.remove(K.npPlayButtonShape)
        it.remove(K.npBackgroundStyle)
    }

    suspend fun resetMotionDefaults() = store.edit {
        it.remove(K.animationSpeedPreset)
        it.remove(K.navTransitionStyle)
        it.remove(K.shakeToShuffleSensitivity)
    }

    suspend fun resetAllVisualDefaults() = store.edit {
        it.remove(K.homeTabs)
        it.remove(K.defaultStartTab)
        it.remove(K.forYouOrder)
        it.remove(K.hiddenForYouSections)
        it.remove(K.heroGreetingName)
        it.remove(K.cornerRadius)
        it.remove(K.cardSurfaceStyle)
        it.remove(K.trackRowDensity)
        it.remove(K.showRowAlbum)
        it.remove(K.showRowDuration)
        it.remove(K.showRowCodecBadge)
        it.remove(K.showRowArtwork)
        it.remove(K.showRowFavorite)
        it.remove(K.playerCoverShape)
        it.remove(K.npPlayButtonShape)
        it.remove(K.npBackgroundStyle)
        it.remove(K.animationSpeedPreset)
        it.remove(K.navTransitionStyle)
        it.remove(K.shakeToShuffleSensitivity)
    }.also { customization.resetExtendedAllDefaults() }

    suspend fun applyLookPresetSnapshot(snapshot: LookPresetSnapshot) = store.edit { prefs ->
        prefs[K.cornerRadius] = PersonalizationSanitizer.clampCornerRadius(snapshot.cornerRadiusDp)
        prefs[K.cardSurfaceStyle] = snapshot.cardSurfaceStyle.id
        prefs[K.trackRowDensity] = snapshot.trackRowDensity.id
        prefs[K.showRowAlbum] = snapshot.showRowAlbum
        prefs[K.showRowDuration] = snapshot.showRowDuration
        prefs[K.showRowCodecBadge] = snapshot.showRowCodecBadge
        prefs[K.showRowArtwork] = snapshot.showRowArtwork
        prefs[K.showRowFavorite] = snapshot.showRowFavorite
        prefs[K.playerCoverShape] = snapshot.npArtworkShape.id
        prefs[K.npPlayButtonShape] = snapshot.npPlayButtonShape.id
        prefs[K.npBackgroundStyle] = snapshot.npBackgroundStyle.id
        prefs[K.animationSpeedPreset] = snapshot.animationSpeed.id
        prefs[K.navTransitionStyle] = snapshot.navTransitionStyle.id
        prefs[K.shakeToShuffleSensitivity] = snapshot.shakeSensitivity.id
        val cleanGreeting = PersonalizationSanitizer.sanitizeGreetingName(snapshot.heroGreetingName)
        if (cleanGreeting.isEmpty()) prefs.remove(K.heroGreetingName) else prefs[K.heroGreetingName] = cleanGreeting
        if (snapshot.homeTabs.isNotEmpty()) {
            val cleanedTabs = snapshot.homeTabs.mapNotNull { raw ->
                DEFAULT_HOME_TABS.firstOrNull { it.equals(raw.trim(), ignoreCase = true) }
            }.distinct().ifEmpty { DEFAULT_HOME_TABS }
            prefs[K.homeTabs] = cleanedTabs.joinToString(",")
            val start = cleanedTabs.firstOrNull { it.equals(snapshot.defaultStartTab.trim(), ignoreCase = true) }
                ?: cleanedTabs.first()
            prefs[K.defaultStartTab] = start
        } else {
            val currentVisible = parseHomeTabs(prefs[K.homeTabs])
            val start = currentVisible.firstOrNull { it.equals(snapshot.defaultStartTab.trim(), ignoreCase = true) }
                ?: currentVisible.first()
            prefs[K.defaultStartTab] = start
        }
        if (snapshot.forYouOrder.isNotEmpty()) {
            val cleanedOrder = snapshot.forYouOrder.filter { it in DEFAULT_FOR_YOU_SECTIONS }.distinct()
            val fullOrder = cleanedOrder + DEFAULT_FOR_YOU_SECTIONS.filterNot { it in cleanedOrder }
            prefs[K.forYouOrder] = fullOrder.joinToString(",")
        }
        prefs[K.hiddenForYouSections] = snapshot.hiddenForYouSections.filter { it in DEFAULT_FOR_YOU_SECTIONS }.toSet()
    }.also { customization.applyV2Fields(snapshot) }

    private fun parseHomeTabs(csv: String?): List<String> {
        val raw = csv?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }
        return if (!raw.isNullOrEmpty()) raw else DEFAULT_HOME_TABS
    }

    fun sortFor(screen: String, raw: Map<String, Any?>?): Pair<String, Int> =
        SettingsJsonCodecs.sortFor(screen, raw)

    companion object {
        val DEFAULT_HOME_TABS: List<String> = listOf(
            "For you",
            "Songs",
            "Playlists",
            "Folders",
            "Albums",
            "Artists"
        )

        val DEFAULT_FOR_YOU_SECTIONS: List<String> = listOf(
            "resume",
            "actions",
            "widgets",
            "smart_tracks",
            "daily_mix",
            "lost_memories",
            "underrated",
            "recent",
            "top_picks"
        )
    }
}
