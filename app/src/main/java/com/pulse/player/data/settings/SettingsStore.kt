package com.pulse.player.data.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.util.UUID

class SettingsStore(private val ctx: Context) {
    private val K = SettingsKeys

    private fun Float.safeCoerceIn(min: Float, max: Float, fallback: Float): Float =
        if (isFinite()) coerceIn(min, max) else fallback

    val themeMode: Flow<ThemeMode> = ctx.dataStore.data.map {
        runCatching { ThemeMode.valueOf(it[K.theme] ?: "DARK") }.getOrDefault(ThemeMode.DARK)
    }

    val skinId: Flow<String> = ctx.dataStore.data.map { it[K.skin] ?: "studio_amber" }
    val playerThemeId: Flow<String> = ctx.dataStore.data.map { it[K.player] ?: "atmospheric_queue" }
    val playerLayoutId: Flow<String> = ctx.dataStore.data.map { it[K.playerLayout] ?: "atmospheric_queue" }
    val wallpaperPath: Flow<String?> = ctx.dataStore.data.map { it[K.wallpaper] }
    val reducedMotion: Flow<Boolean> = ctx.dataStore.data.map { it[K.reduced] ?: false }
    val dynamicAccent: Flow<Boolean> = ctx.dataStore.data.map { it[K.dynamic] ?: true }
    val minDurationSec: Flow<Int> = ctx.dataStore.data.map { it[K.minDur] ?: 30 }
    val fadeEnabled: Flow<Boolean> = ctx.dataStore.data.map { it[K.fade] ?: true }
    val excludedFolders: Flow<Set<String>> = ctx.dataStore.data.map { it[K.excluded] ?: emptySet() }
    val safTrees: Flow<Set<String>> = ctx.dataStore.data.map { it[K.safTrees] ?: emptySet() }
    val songSortKey: Flow<String> = ctx.dataStore.data.map { it[K.songSortKey] ?: "dateAdded" }
    val songSortOrder: Flow<Int> = ctx.dataStore.data.map { it[K.songSortOrder] ?: -1 }
    val geminiApiKey: Flow<String?> = ctx.dataStore.data.map { it[K.geminiApiKey] }

    suspend fun lastGoodScanAt(): Long? = ctx.dataStore.data.first()[K.lastGoodScanAt]

    suspend fun setLastGoodScanAt(ms: Long) {
        ctx.dataStore.edit { it[K.lastGoodScanAt] = ms }
    }

    suspend fun audioPermissionAsked(): Boolean = ctx.dataStore.data.first()[K.audioAsked] ?: false

    suspend fun setAudioPermissionAsked(asked: Boolean) {
        ctx.dataStore.edit { it[K.audioAsked] = asked }
    }

    suspend fun setGeminiApiKey(key: String) = ctx.dataStore.edit { it[K.geminiApiKey] = key.trim() }

    suspend fun effectiveGeminiApiKey(): String {
        val custom = geminiApiKey.first()?.trim().orEmpty()
        if (custom.isNotBlank()) return custom
        return ""
    }

    suspend fun setTheme(m: ThemeMode) = ctx.dataStore.edit { it[K.theme] = m.name }
    suspend fun setSkin(id: String) = ctx.dataStore.edit {
        it[K.skin] = id
        it.remove(K.wallpaper)
    }
    suspend fun setPlayerTheme(id: String) = ctx.dataStore.edit { it[K.player] = id }
    suspend fun setPlayerLayout(id: String) = ctx.dataStore.edit { it[K.playerLayout] = id }
    suspend fun setWallpaper(path: String?) = ctx.dataStore.edit {
        if (path == null) it.remove(K.wallpaper) else it[K.wallpaper] = path
    }
    suspend fun setReduced(v: Boolean) = ctx.dataStore.edit { it[K.reduced] = v }
    suspend fun setDynamic(v: Boolean) = ctx.dataStore.edit { it[K.dynamic] = v }
    suspend fun setMinDuration(s: Int) = ctx.dataStore.edit { it[K.minDur] = s }
    suspend fun setFade(v: Boolean) = ctx.dataStore.edit { it[K.fade] = v }
    suspend fun addSafTree(uri: String) = ctx.dataStore.edit {
        it[K.safTrees] = (it[K.safTrees] ?: emptySet()) + uri
    }
    suspend fun removeSafTree(uri: String) = ctx.dataStore.edit {
        it[K.safTrees] = (it[K.safTrees] ?: emptySet()) - uri
    }
    suspend fun saveQueue(ids: List<String>, index: Int, pos: Long) = ctx.dataStore.edit {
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

    val queue: Flow<Triple<List<String>, Int, Long>> = ctx.dataStore.data.map {
        val ids = (it[K.queueIds] ?: "").split("\n").filter(String::isNotBlank)
        val idx = it[K.queueIndex] ?: 0
        val pos = it[K.queuePos] ?: 0L
        Triple(ids, idx, pos)
    }

    suspend fun installId(): String {
        val existing = ctx.dataStore.data.first()[K.deviceId]
        if (!existing.isNullOrBlank()) return existing
        val newId = UUID.randomUUID().toString().replace("-", "").take(16)
        ctx.dataStore.edit { it[K.deviceId] = newId }
        return newId
    }

    suspend fun excludedFoldersNow(): Set<String> = ctx.dataStore.data.first()[K.excluded] ?: emptySet()

    suspend fun addExcludedFolders(folders: Set<String>) {
        ctx.dataStore.edit {
            val cur = it[K.excluded] ?: emptySet()
            it[K.excluded] = cur + folders
        }
    }

    suspend fun removeExcludedFolder(folder: String) {
        ctx.dataStore.edit {
            val cur = it[K.excluded] ?: emptySet()
            it[K.excluded] = cur - folder
        }
    }

    suspend fun clearExcludedFolders() {
        ctx.dataStore.edit { it.remove(K.excluded) }
    }

    suspend fun lastBackup(): String? = ctx.dataStore.data.first()[K.lastBackup]
    suspend fun setLastBackup(json: String) {
        ctx.dataStore.edit { it[K.lastBackup] = json }
    }

    suspend fun sortRawOrNull(): Map<String, Any?>? =
        SettingsJsonCodecs.decodeSortRaw(ctx.dataStore.data.first()[K.sortRaw])

    suspend fun saveSortRaw(map: Map<String, Any?>) {
        val json = JSONObject(map).toString()
        ctx.dataStore.edit {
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

    val colorSource: Flow<ColorSource> = ctx.dataStore.data.map {
        runCatching { ColorSource.valueOf(it[K.colorSource] ?: "PULSE_PALETTE") }
            .getOrDefault(ColorSource.PULSE_PALETTE)
    }
    /** Custom seed color as ARGB int; 0 means "use default Cyan". */
    val seedColor: Flow<Int> = ctx.dataStore.data.map { it[K.seedColor] ?: 0 }
    val cornerRadiusDp: Flow<Int> = ctx.dataStore.data.map { (it[K.cornerRadius] ?: 16).coerceIn(0, 32) }
    val buttonPresetId: Flow<String> = ctx.dataStore.data.map { it[K.buttonPreset] ?: "centered" }
    val onlineFeaturesEnabled: Flow<Boolean> = ctx.dataStore.data.map { it[K.onlineFeaturesEnabled] ?: false }
    val offlineOnlyMode: Flow<Boolean> = ctx.dataStore.data.map { it[K.offlineOnlyMode] ?: false }
    val animationIntensity: Flow<Int> = ctx.dataStore.data.map { (it[K.animationIntensity] ?: 2).coerceIn(0, 2) }
    val listDensity: Flow<Int> = ctx.dataStore.data.map { (it[K.listDensity] ?: 1).coerceIn(0, 2) }
    val albumGridColumns: Flow<Int> = ctx.dataStore.data.map { (it[K.albumGridColumns] ?: 2).coerceIn(2, 4) }
    val minFileSizeKb: Flow<Int> = ctx.dataStore.data.map { (it[K.minFileSizeKb] ?: 0).coerceAtLeast(0) }
    val crossfadeSeconds: Flow<Int> = ctx.dataStore.data.map { (it[K.crossfadeSecs] ?: 0).coerceIn(0, 12) }
    val homeTabsList: Flow<List<String>> = ctx.dataStore.data.map {
        val raw = it[K.homeTabs]?.split(",")?.map { s -> s.trim() }?.filter { s -> s.isNotBlank() }
        if (!raw.isNullOrEmpty()) raw else listOf("For you", "Songs", "Playlists", "Folders", "Albums", "Artists")
    }
    val fontStyle: Flow<FontStylePreset> = ctx.dataStore.data.map { prefs ->
        val raw = prefs[K.fontStyle]
        FontStylePreset.entries.firstOrNull { it.id == raw } ?: FontStylePreset.MODERN
    }
    val seekStyle: Flow<SeekStylePreset> = ctx.dataStore.data.map { prefs ->
        val raw = prefs[K.seekStyle]
        SeekStylePreset.entries.firstOrNull { it.id == raw } ?: SeekStylePreset.WAVEFORM
    }
    val hiddenPlayerElements: Flow<Set<String>> = ctx.dataStore.data.map {
        it[K.hiddenPlayerElements] ?: emptySet()
    }
    val customButtonOrder: Flow<List<String>> = ctx.dataStore.data.map { prefs ->
        val raw = prefs[K.customButtonOrder]?.split(",")?.map { s -> s.trim() }?.filter { s -> s.isNotBlank() }
        if (!raw.isNullOrEmpty()) raw else listOf(
            "Shuffle", "Previous", "Play/Pause", "Next", "Repeat", "Favorite", "Queue", "More"
        )
    }
    val forYouSectionOrder: Flow<List<String>> = ctx.dataStore.data.map { prefs ->
        val raw = prefs[K.forYouOrder]?.split(",")?.map { s -> s.trim() }?.filter { s -> s.isNotBlank() }
        if (!raw.isNullOrEmpty()) raw else DEFAULT_FOR_YOU_SECTIONS
    }
    val hiddenForYouSections: Flow<Set<String>> = ctx.dataStore.data.map {
        it[K.hiddenForYouSections] ?: emptySet()
    }
    val sleepFadeSec: Flow<Int> = ctx.dataStore.data.map { (it[K.sleepFadeSec] ?: 10).coerceIn(0, 30) }
    val splitPlayerUpperRatio: Flow<Float> = ctx.dataStore.data.map {
        (it[K.splitPlayerUpperRatio] ?: 0.40f).safeCoerceIn(0.35f, 0.72f, 0.40f)
    }
    val playerCoverShape: Flow<String> = ctx.dataStore.data.map {
        it[K.playerCoverShape] ?: "ROUNDED"
    }
    val playerBackdropBlur: Flow<Float> = ctx.dataStore.data.map {
        (it[K.playerBackdropBlur] ?: 0.60f).safeCoerceIn(0f, 1f, 0.60f)
    }
    val playerBackdropDim: Flow<Float> = ctx.dataStore.data.map {
        (it[K.playerBackdropDim] ?: 0.55f).safeCoerceIn(0.10f, 0.90f, 0.55f)
    }
    val playerArtworkGlow: Flow<Boolean> = ctx.dataStore.data.map {
        it[K.playerArtworkGlow] ?: true
    }
    val playerSwipeSkip: Flow<Boolean> = ctx.dataStore.data.map {
        it[K.playerSwipeSkip] ?: true
    }
    val playerSeekbarHeight: Flow<String> = ctx.dataStore.data.map {
        it[K.playerSeekbarHeight] ?: "MEDIUM"
    }

    suspend fun setColorSource(s: ColorSource) = ctx.dataStore.edit { it[K.colorSource] = s.name }
    suspend fun setSeedColor(argb: Int) = ctx.dataStore.edit { it[K.seedColor] = argb }
    suspend fun setCornerRadius(dp: Int) = ctx.dataStore.edit { it[K.cornerRadius] = dp.coerceIn(0, 32) }
    suspend fun setButtonPreset(id: String) = ctx.dataStore.edit { it[K.buttonPreset] = id }
    suspend fun setOnlineFeaturesEnabled(v: Boolean) = ctx.dataStore.edit { it[K.onlineFeaturesEnabled] = v }
    suspend fun setOfflineOnlyMode(v: Boolean) = ctx.dataStore.edit { it[K.offlineOnlyMode] = v }
    suspend fun setAnimationIntensity(v: Int) = ctx.dataStore.edit { it[K.animationIntensity] = v.coerceIn(0, 2) }
    suspend fun setListDensity(v: Int) = ctx.dataStore.edit { it[K.listDensity] = v.coerceIn(0, 2) }
    suspend fun setAlbumGridColumns(v: Int) = ctx.dataStore.edit { it[K.albumGridColumns] = v.coerceIn(2, 4) }
    suspend fun setMinFileSizeKb(v: Int) = ctx.dataStore.edit { it[K.minFileSizeKb] = v.coerceAtLeast(0) }
    suspend fun setCrossfadeSeconds(sec: Int) = ctx.dataStore.edit { it[K.crossfadeSecs] = sec.coerceIn(0, 12) }
    suspend fun setSleepFadeSec(sec: Int) = ctx.dataStore.edit { it[K.sleepFadeSec] = sec.coerceIn(0, 30) }
    suspend fun setSplitPlayerUpperRatio(ratio: Float) = ctx.dataStore.edit {
        it[K.splitPlayerUpperRatio] = ratio.safeCoerceIn(0.35f, 0.72f, 0.40f)
    }
    suspend fun setPlayerCoverShape(shape: String) = ctx.dataStore.edit { it[K.playerCoverShape] = shape }
    suspend fun setPlayerBackdropBlur(blur: Float) = ctx.dataStore.edit { it[K.playerBackdropBlur] = blur.safeCoerceIn(0f, 1f, 0.60f) }
    suspend fun setPlayerBackdropDim(dim: Float) = ctx.dataStore.edit { it[K.playerBackdropDim] = dim.safeCoerceIn(0.10f, 0.90f, 0.55f) }
    suspend fun setPlayerArtworkGlow(enabled: Boolean) = ctx.dataStore.edit { it[K.playerArtworkGlow] = enabled }
    suspend fun setPlayerSwipeSkip(enabled: Boolean) = ctx.dataStore.edit { it[K.playerSwipeSkip] = enabled }
    suspend fun setPlayerSeekbarHeight(height: String) = ctx.dataStore.edit { it[K.playerSeekbarHeight] = height }
    suspend fun setHomeTabs(tabs: List<String>) = ctx.dataStore.edit { it[K.homeTabs] = tabs.joinToString(",") }
    suspend fun setFontStyle(preset: FontStylePreset) = ctx.dataStore.edit { it[K.fontStyle] = preset.id }
    suspend fun setSeekStyle(preset: SeekStylePreset) = ctx.dataStore.edit { it[K.seekStyle] = preset.id }
    suspend fun setPlayerElementVisible(key: String, visible: Boolean) = ctx.dataStore.edit { prefs ->
        val cur = prefs[K.hiddenPlayerElements] ?: emptySet()
        prefs[K.hiddenPlayerElements] = if (visible) cur - key else cur + key
    }
    suspend fun clearHiddenPlayerElements() = ctx.dataStore.edit { it.remove(K.hiddenPlayerElements) }
    suspend fun setCustomButtonOrder(order: List<String>) = ctx.dataStore.edit {
        it[K.customButtonOrder] = order.joinToString(",")
    }
    suspend fun setForYouSectionOrder(order: List<String>) = ctx.dataStore.edit {
        it[K.forYouOrder] = order.joinToString(",")
    }
    suspend fun setForYouSectionVisible(key: String, visible: Boolean) = ctx.dataStore.edit { prefs ->
        val cur = prefs[K.hiddenForYouSections] ?: emptySet()
        prefs[K.hiddenForYouSections] = if (visible) cur - key else cur + key
    }
    suspend fun resetForYouLayout() = ctx.dataStore.edit {
        it.remove(K.forYouOrder)
        it.remove(K.hiddenForYouSections)
    }

    val recentSearches: Flow<List<String>> = ctx.dataStore.data.map { prefs ->
        SettingsJsonCodecs.decodeRecentSearches(prefs[K.recentSearchesJson])
    }

    suspend fun addRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        ctx.dataStore.edit { prefs ->
            prefs[K.recentSearchesJson] = SettingsJsonCodecs.encodeRecentSearchAdded(prefs[K.recentSearchesJson], clean)
        }
    }

    suspend fun removeRecentSearch(query: String) {
        ctx.dataStore.edit { prefs ->
            prefs[K.recentSearchesJson] = SettingsJsonCodecs.encodeRecentSearchRemoved(prefs[K.recentSearchesJson], query)
        }
    }

    suspend fun clearRecentSearches() = ctx.dataStore.edit { it.remove(K.recentSearchesJson) }

    val customSoundProfiles: Flow<List<SoundProfile>> = ctx.dataStore.data.map { prefs ->
        SettingsJsonCodecs.decodeSoundProfiles(prefs[K.customSoundProfilesJson])
    }

    val activeSoundProfileId: Flow<String> = ctx.dataStore.data.map {
        it[K.activeSoundProfileId] ?: "builtin_flat"
    }

    suspend fun setActiveSoundProfileId(id: String) = ctx.dataStore.edit {
        it[K.activeSoundProfileId] = id
    }

    suspend fun saveCustomSoundProfile(profile: SoundProfile) {
        ctx.dataStore.edit { prefs ->
            prefs[K.customSoundProfilesJson] =
                SettingsJsonCodecs.encodeSoundProfileSaved(prefs[K.customSoundProfilesJson], profile)
            prefs[K.activeSoundProfileId] = profile.id
        }
    }

    suspend fun deleteCustomSoundProfile(id: String) {
        ctx.dataStore.edit { prefs ->
            prefs[K.customSoundProfilesJson] =
                SettingsJsonCodecs.encodeSoundProfileDeleted(prefs[K.customSoundProfilesJson], id)
            if (prefs[K.activeSoundProfileId] == id) {
                prefs[K.activeSoundProfileId] = "builtin_flat"
            }
        }
    }

    val replayGainMode: Flow<ReplayGainMode> = ctx.dataStore.data.map { prefs ->
        runCatching { ReplayGainMode.valueOf(prefs[K.replayGainMode] ?: "OFF") }
            .getOrDefault(ReplayGainMode.OFF)
    }
    val replayGainPreampDb: Flow<Float> = ctx.dataStore.data.map { prefs ->
        (prefs[K.replayGainPreampDb] ?: 0f).safeCoerceIn(-6f, 6f, 0f)
    }
    val crossfadeEqualPower: Flow<Boolean> = ctx.dataStore.data.map { prefs ->
        prefs[K.crossfadeEqualPower] ?: true
    }
    val autoResumeOnDeviceConnect: Flow<Boolean> = ctx.dataStore.data.map { prefs ->
        prefs[K.autoResumeOnDeviceConnect] ?: false
    }
    val smartAlbumGapless: Flow<Boolean> = ctx.dataStore.data.map { prefs ->
        prefs[K.smartAlbumGapless] ?: true
    }
    val eqChannelBalance: Flow<Float> = ctx.dataStore.data.map { prefs ->
        (prefs[K.eqChannelBalance] ?: 0f).safeCoerceIn(-1f, 1f, 0f)
    }
    val eqMonoMode: Flow<Boolean> = ctx.dataStore.data.map { prefs ->
        prefs[K.eqMonoMode] ?: false
    }
    val eqLimiterEnabled: Flow<Boolean> = ctx.dataStore.data.map { prefs ->
        prefs[K.eqLimiterEnabled] ?: true
    }
    val drivingKeepScreenOn: Flow<Boolean> = ctx.dataStore.data.map { prefs ->
        prefs[K.drivingKeepScreenOn] ?: true
    }
    val deviceProfileMap: Flow<Map<String, String>> = ctx.dataStore.data.map { prefs ->
        SettingsJsonCodecs.decodeStringMap(prefs[K.deviceProfilesJson])
    }

    suspend fun setReplayGainMode(mode: ReplayGainMode) = ctx.dataStore.edit {
        it[K.replayGainMode] = mode.name
    }
    suspend fun setReplayGainPreampDb(db: Float) = ctx.dataStore.edit {
        it[K.replayGainPreampDb] = db.safeCoerceIn(-6f, 6f, 0f)
    }
    suspend fun setCrossfadeEqualPower(enabled: Boolean) = ctx.dataStore.edit {
        it[K.crossfadeEqualPower] = enabled
    }
    suspend fun setAutoResumeOnDeviceConnect(enabled: Boolean) = ctx.dataStore.edit {
        it[K.autoResumeOnDeviceConnect] = enabled
    }
    suspend fun setSmartAlbumGapless(enabled: Boolean) = ctx.dataStore.edit {
        it[K.smartAlbumGapless] = enabled
    }
    suspend fun setEqChannelBalance(balance: Float) = ctx.dataStore.edit {
        it[K.eqChannelBalance] = balance.safeCoerceIn(-1f, 1f, 0f)
    }
    suspend fun setEqMonoMode(enabled: Boolean) = ctx.dataStore.edit {
        it[K.eqMonoMode] = enabled
    }
    suspend fun setEqLimiterEnabled(enabled: Boolean) = ctx.dataStore.edit {
        it[K.eqLimiterEnabled] = enabled
    }
    suspend fun setDrivingKeepScreenOn(enabled: Boolean) = ctx.dataStore.edit {
        it[K.drivingKeepScreenOn] = enabled
    }
    suspend fun setDeviceProfile(deviceKey: String, profileId: String?) {
        val cleanKey = deviceKey.trim()
        if (cleanKey.isBlank()) return
        ctx.dataStore.edit { prefs ->
            prefs[K.deviceProfilesJson] =
                SettingsJsonCodecs.encodeLegacyDeviceProfile(prefs[K.deviceProfilesJson], cleanKey, profileId)
            val existing = DeviceDspRuleCodec.decodeMap(prefs[K.deviceDspRulesJson])[cleanKey]
                ?: DeviceDspRule(deviceKey = cleanKey)
            val updated = existing.copy(profileId = profileId?.takeIf { it.isNotBlank() })
            prefs[K.deviceDspRulesJson] = DeviceDspRuleCodec.applyRule(prefs[K.deviceDspRulesJson], updated)
        }
    }

    val splitMultiArtists: Flow<Boolean> = ctx.dataStore.data.map { prefs ->
        prefs[K.splitMultiArtists] ?: true
    }

    suspend fun setSplitMultiArtists(enabled: Boolean) = ctx.dataStore.edit {
        it[K.splitMultiArtists] = enabled
    }

    val artistSplitExceptions: Flow<Set<String>> = ctx.dataStore.data.map { prefs ->
        SettingsJsonCodecs.decodeArtistSplitExceptions(prefs[K.artistSplitExceptionsJson])
    }

    suspend fun setArtistSplitExceptions(exceptions: Set<String>) {
        ctx.dataStore.edit { prefs ->
            prefs[K.artistSplitExceptionsJson] = SettingsJsonCodecs.encodeArtistSplitExceptions(exceptions)
        }
    }

    suspend fun addArtistSplitException(name: String) {
        val clean = name.trim().lowercase()
        if (clean.isBlank()) return
        ctx.dataStore.edit { prefs ->
            prefs[K.artistSplitExceptionsJson] =
                SettingsJsonCodecs.encodeArtistSplitExceptionAdded(prefs[K.artistSplitExceptionsJson], clean)
        }
    }

    suspend fun removeArtistSplitException(name: String) {
        val clean = name.trim().lowercase()
        ctx.dataStore.edit { prefs ->
            prefs[K.artistSplitExceptionsJson] =
                SettingsJsonCodecs.encodeArtistSplitExceptionRemoved(prefs[K.artistSplitExceptionsJson], clean)
        }
    }

    val folderViewTreeMode: Flow<Boolean> = ctx.dataStore.data.map { prefs ->
        prefs[K.folderViewTreeMode] ?: false
    }

    suspend fun setFolderViewTreeMode(enabled: Boolean) = ctx.dataStore.edit {
        it[K.folderViewTreeMode] = enabled
    }

    val deviceDspRules: Flow<Map<String, DeviceDspRule>> = ctx.dataStore.data.map { prefs ->
        DeviceDspRuleCodec.decodeMap(prefs[K.deviceDspRulesJson])
    }

    suspend fun setDeviceDspRule(rule: DeviceDspRule) {
        val cleanKey = rule.deviceKey.trim()
        if (cleanKey.isBlank()) return
        ctx.dataStore.edit { prefs ->
            prefs[K.deviceDspRulesJson] = DeviceDspRuleCodec.applyRule(prefs[K.deviceDspRulesJson], rule)
            prefs[K.deviceProfilesJson] =
                SettingsJsonCodecs.encodeLegacyDeviceProfile(prefs[K.deviceProfilesJson], cleanKey, rule.profileId)
        }
    }

    val onboardingCompleted: Flow<Boolean> = ctx.dataStore.data.map { prefs ->
        prefs[K.onboardingCompleted] ?: (prefs[K.audioAsked] == true || prefs[K.lastGoodScanAt] != null)
    }

    suspend fun onboardingCompletedNow(): Boolean = onboardingCompleted.first()

    suspend fun setOnboardingCompleted(completed: Boolean) = ctx.dataStore.edit {
        it[K.onboardingCompleted] = completed
    }

    val nowPlayingSpectrumEnabled: Flow<Boolean> = ctx.dataStore.data.map { prefs ->
        prefs[K.nowPlayingSpectrumEnabled] ?: true
    }

    suspend fun setNowPlayingSpectrumEnabled(enabled: Boolean) = ctx.dataStore.edit {
        it[K.nowPlayingSpectrumEnabled] = enabled
    }

    val visualizerStyle: Flow<VisualizerStyle> = ctx.dataStore.data.map { prefs ->
        VisualizerStyle.fromId(prefs[K.visualizerStyle])
    }

    suspend fun setVisualizerStyle(style: VisualizerStyle) = ctx.dataStore.edit {
        it[K.visualizerStyle] = style.id
    }

    val miniPlayerPartyMode: Flow<Boolean> = ctx.dataStore.data.map { prefs ->
        prefs[K.miniPlayerPartyMode] ?: false
    }

    suspend fun setMiniPlayerPartyMode(enabled: Boolean) = ctx.dataStore.edit {
        it[K.miniPlayerPartyMode] = enabled
    }

    val trackSwipeRightAction: Flow<TrackSwipeAction> = ctx.dataStore.data.map { prefs ->
        TrackSwipeAction.fromId(prefs[K.trackSwipeRightAction], TrackSwipeAction.PLAY_NEXT)
    }

    suspend fun setTrackSwipeRightAction(action: TrackSwipeAction) = ctx.dataStore.edit {
        it[K.trackSwipeRightAction] = action.id
    }

    val trackSwipeLeftAction: Flow<TrackSwipeAction> = ctx.dataStore.data.map { prefs ->
        TrackSwipeAction.fromId(prefs[K.trackSwipeLeftAction], TrackSwipeAction.TOGGLE_FAVORITE)
    }

    suspend fun setTrackSwipeLeftAction(action: TrackSwipeAction) = ctx.dataStore.edit {
        it[K.trackSwipeLeftAction] = action.id
    }

    val artworkTapAction: Flow<ArtworkGestureAction> = ctx.dataStore.data.map { prefs ->
        ArtworkGestureAction.fromId(prefs[K.artworkTapAction], ArtworkGestureAction.PLAY_PAUSE)
    }

    suspend fun setArtworkTapAction(action: ArtworkGestureAction) = ctx.dataStore.edit {
        it[K.artworkTapAction] = action.id
    }

    val artworkLongPressAction: Flow<ArtworkGestureAction> = ctx.dataStore.data.map { prefs ->
        ArtworkGestureAction.fromId(prefs[K.artworkLongPressAction], ArtworkGestureAction.SONG_DETAILS)
    }

    suspend fun setArtworkLongPressAction(action: ArtworkGestureAction) = ctx.dataStore.edit {
        it[K.artworkLongPressAction] = action.id
    }

    val personalizationEnabled: Flow<Boolean> = ctx.dataStore.data.map { prefs ->
        prefs[K.personalizationEnabled] ?: true
    }

    suspend fun setPersonalizationEnabled(enabled: Boolean) = ctx.dataStore.edit {
        it[K.personalizationEnabled] = enabled
    }

    val personalizationResetAtMs: Flow<Long> = ctx.dataStore.data.map { prefs ->
        prefs[K.personalizationResetAtMs] ?: 0L
    }

    suspend fun clearPersonalizationSignals(nowMs: Long = System.currentTimeMillis()) = ctx.dataStore.edit {
        it[K.personalizationResetAtMs] = nowMs
    }

    fun sortFor(screen: String, raw: Map<String, Any?>?): Pair<String, Int> =
        SettingsJsonCodecs.sortFor(screen, raw)

    companion object {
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
