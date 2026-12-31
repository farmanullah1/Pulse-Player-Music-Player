package com.pulse.player.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Modular DataStore access layer for extended Customization Center preferences.
 * Keeps SettingsStore concise while sharing the same offline DataStore instance.
 */
class CustomizationStore internal constructor(
    private val store: DataStore<Preferences>
) {
    private val K = SettingsKeys

    private fun Float.safeCoerceIn(min: Float, max: Float, fallback: Float): Float =
        if (isFinite()) coerceIn(min, max) else fallback

    val colorEngineConfig: Flow<ColorEngineConfig> = store.data.map { prefs ->
        ColorEngineConfig(
            secondarySeedColor = prefs[K.secondarySeedColor] ?: 0,
            colorVibrancy = (prefs[K.colorVibrancy] ?: 1.0f).safeCoerceIn(0.5f, 1.5f, 1.0f),
            surfaceTintStrength = (prefs[K.surfaceTintStrength] ?: 0f).safeCoerceIn(0f, 1f, 0f),
            highContrastText = prefs[K.highContrastText] ?: false,
            screenAccentOverrides = ScreenOverrideCodec.decode(prefs[K.screenAccentOverrides]),
            wallpaperBlur = (prefs[K.wallpaperBlur] ?: 0f).safeCoerceIn(0f, 1f, 0f),
            wallpaperDim = (prefs[K.wallpaperDim] ?: 0.56f).safeCoerceIn(0.10f, 0.85f, 0.56f)
        )
    }

    val themeScheduleConfig: Flow<ThemeScheduleConfig> = store.data.map { prefs ->
        ThemeScheduleConfig(
            enabled = prefs[K.themeScheduleEnabled] ?: false,
            dayStartHour = (prefs[K.themeDayStartHour] ?: 7).coerceIn(0, 23),
            nightStartHour = (prefs[K.themeNightStartHour] ?: 20).coerceIn(0, 23),
            dayMode = runCatching { ThemeMode.valueOf(prefs[K.themeDayMode] ?: "LIGHT") }.getOrDefault(ThemeMode.LIGHT),
            nightMode = runCatching { ThemeMode.valueOf(prefs[K.themeNightMode] ?: "AMOLED") }.getOrDefault(ThemeMode.AMOLED)
        )
    }

    val chromeConfig: Flow<ChromeConfig> = store.data.map { prefs ->
        val rawOrder = prefs[K.headerShortcutOrder]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it in ChromeConfig.ALL_HEADER_SHORTCUTS }
            ?.distinct()
            .orEmpty()
        val fullOrder = rawOrder + ChromeConfig.ALL_HEADER_SHORTCUTS.filterNot { it in rawOrder }
        val hidden = prefs[K.hiddenHeaderShortcuts]
            ?.filter { it in ChromeConfig.ALL_HEADER_SHORTCUTS }
            ?.toSet()
            ?: setOf("equalizer", "routines")
        ChromeConfig(
            bottomBarStyle = BottomBarStyle.fromId(prefs[K.bottomBarStyle]),
            bottomNavLabelMode = BottomNavLabelMode.fromId(prefs[K.bottomNavLabelMode]),
            swipeTabsEnabled = prefs[K.swipeTabsEnabled] ?: true,
            topBarStyle = TopBarStyle.fromId(prefs[K.topBarStyle]),
            headerShortcutOrder = fullOrder,
            hiddenHeaderShortcuts = hidden
        )
    }

    val screenLayoutConfig: Flow<ScreenLayoutConfig> = store.data.map { prefs ->
        ScreenLayoutConfig(
            songsShowAlphabetScroller = prefs[K.songsShowAlphaScroller] ?: true,
            albumsLayoutStyle = AlbumsLayoutStyle.fromId(prefs[K.albumsLayoutStyle]),
            albumsShowMetadata = prefs[K.albumsShowMetadata] ?: true,
            artistsLayoutStyle = ArtistsLayoutStyle.fromId(prefs[K.artistsLayoutStyle]),
            artistsGridColumns = (prefs[K.artistsGridColumns] ?: 2).coerceIn(2, 4),
            playlistsLayoutStyle = PlaylistsLayoutStyle.fromId(prefs[K.playlistsLayoutStyle]),
            playlistsShowMeta = prefs[K.playlistsShowMeta] ?: true,
            foldersShowTrackCount = prefs[K.foldersShowTrackCount] ?: true,
            artworkRadiusMode = ArtworkRadiusMode.fromId(prefs[K.artworkRadiusMode])
        )
    }

    val typographyComfortConfig: Flow<TypographyComfortConfig> = store.data.map { prefs ->
        TypographyComfortConfig(
            fontScale = (prefs[K.fontScale] ?: 1.0f).safeCoerceIn(0.85f, 1.30f, 1.0f),
            letterSpacing = LetterSpacingPreset.fromId(prefs[K.letterSpacingPreset]),
            uppercaseSectionLabels = prefs[K.uppercaseSectionLabels] ?: false,
            highContrastText = prefs[K.highContrastText] ?: false,
            iconStyle = IconStylePreset.fromId(prefs[K.iconStylePreset]),
            spacingScale = SpacingScalePreset.fromId(prefs[K.spacingScalePreset]),
            keepScreenOnNowPlaying = prefs[K.keepScreenOnNowPlaying] ?: false,
            lyricsBeatGlow = prefs[K.lyricsBeatGlow] ?: true
        )
    }

    val savedProfiles: Flow<List<CustomizationProfile>> = store.data.map { prefs ->
        CustomizationProfileCodec.decodeList(prefs[K.customProfilesJson])
    }

    // Color Engine setters
    suspend fun setSecondarySeedColor(argb: Int) = store.edit { it[K.secondarySeedColor] = argb }
    suspend fun setColorVibrancy(v: Float) = store.edit { it[K.colorVibrancy] = v.safeCoerceIn(0.5f, 1.5f, 1f) }
    suspend fun setSurfaceTintStrength(v: Float) = store.edit { it[K.surfaceTintStrength] = v.safeCoerceIn(0f, 1f, 0f) }
    suspend fun setHighContrastText(enabled: Boolean) = store.edit { it[K.highContrastText] = enabled }
    suspend fun setScreenAccentOverride(screenKey: String, argb: Int?) = store.edit { prefs ->
        val cur = ScreenOverrideCodec.decode(prefs[K.screenAccentOverrides]).toMutableMap()
        val key = screenKey.trim().lowercase()
        if (key !in ScreenOverrideCodec.ALLOWED_KEYS) return@edit
        if (argb == null || argb == 0) cur.remove(key) else cur[key] = argb
        if (cur.isEmpty()) prefs.remove(K.screenAccentOverrides) else prefs[K.screenAccentOverrides] = ScreenOverrideCodec.encode(cur)
    }
    suspend fun setWallpaperBlur(v: Float) = store.edit { it[K.wallpaperBlur] = v.safeCoerceIn(0f, 1f, 0f) }
    suspend fun setWallpaperDim(v: Float) = store.edit { it[K.wallpaperDim] = v.safeCoerceIn(0.10f, 0.85f, 0.56f) }

    // Schedule setters
    suspend fun setThemeScheduleEnabled(enabled: Boolean) = store.edit { it[K.themeScheduleEnabled] = enabled }
    suspend fun setThemeDayStartHour(hour: Int) = store.edit { it[K.themeDayStartHour] = hour.coerceIn(0, 23) }
    suspend fun setThemeNightStartHour(hour: Int) = store.edit { it[K.themeNightStartHour] = hour.coerceIn(0, 23) }
    suspend fun setThemeDayMode(mode: ThemeMode) = store.edit { it[K.themeDayMode] = mode.name }
    suspend fun setThemeNightMode(mode: ThemeMode) = store.edit { it[K.themeNightMode] = mode.name }

    // Chrome setters
    suspend fun setBottomBarStyle(style: BottomBarStyle) = store.edit { it[K.bottomBarStyle] = style.id }
    suspend fun setSwipeTabsEnabled(enabled: Boolean) = store.edit { it[K.swipeTabsEnabled] = enabled }
    suspend fun setTopBarStyle(style: TopBarStyle) = store.edit { it[K.topBarStyle] = style.id }
    suspend fun setHeaderShortcutOrder(order: List<String>) = store.edit {
        val cleaned = order.filter { it in ChromeConfig.ALL_HEADER_SHORTCUTS }.distinct()
        val full = cleaned + ChromeConfig.ALL_HEADER_SHORTCUTS.filterNot { it in cleaned }
        it[K.headerShortcutOrder] = full.joinToString(",")
    }
    suspend fun setHeaderShortcutVisible(id: String, visible: Boolean) = store.edit { prefs ->
        val cur = (prefs[K.hiddenHeaderShortcuts] ?: setOf("equalizer", "routines")).toMutableSet()
        if (visible) cur.remove(id) else cur.add(id)
        prefs[K.hiddenHeaderShortcuts] = cur
    }

    // Per-screen setters
    suspend fun setSongsShowAlphaScroller(show: Boolean) = store.edit { it[K.songsShowAlphaScroller] = show }
    suspend fun setAlbumsLayoutStyle(style: AlbumsLayoutStyle) = store.edit { it[K.albumsLayoutStyle] = style.id }
    suspend fun setAlbumsShowMetadata(show: Boolean) = store.edit { it[K.albumsShowMetadata] = show }
    suspend fun setArtistsLayoutStyle(style: ArtistsLayoutStyle) = store.edit { it[K.artistsLayoutStyle] = style.id }
    suspend fun setArtistsGridColumns(cols: Int) = store.edit { it[K.artistsGridColumns] = cols.coerceIn(2, 4) }
    suspend fun setPlaylistsLayoutStyle(style: PlaylistsLayoutStyle) = store.edit { it[K.playlistsLayoutStyle] = style.id }
    suspend fun setPlaylistsShowMeta(show: Boolean) = store.edit { it[K.playlistsShowMeta] = show }
    suspend fun setFoldersShowTrackCount(show: Boolean) = store.edit { it[K.foldersShowTrackCount] = show }
    suspend fun setArtworkRadiusMode(mode: ArtworkRadiusMode) = store.edit { it[K.artworkRadiusMode] = mode.id }

    // Typography & comfort setters
    suspend fun setFontScale(scale: Float) = store.edit { it[K.fontScale] = scale.safeCoerceIn(0.85f, 1.30f, 1.0f) }
    suspend fun setLetterSpacingPreset(preset: LetterSpacingPreset) = store.edit { it[K.letterSpacingPreset] = preset.id }
    suspend fun setUppercaseSectionLabels(enabled: Boolean) = store.edit { it[K.uppercaseSectionLabels] = enabled }
    suspend fun setIconStylePreset(preset: IconStylePreset) = store.edit { it[K.iconStylePreset] = preset.id }
    suspend fun setSpacingScalePreset(preset: SpacingScalePreset) = store.edit { it[K.spacingScalePreset] = preset.id }
    suspend fun setKeepScreenOnNowPlaying(enabled: Boolean) = store.edit { it[K.keepScreenOnNowPlaying] = enabled }
    suspend fun setLyricsBeatGlow(enabled: Boolean) = store.edit { it[K.lyricsBeatGlow] = enabled }

    // Profile CRUD
    suspend fun upsertProfile(profile: CustomizationProfile) = store.edit { prefs ->
        val cur = CustomizationProfileCodec.decodeList(prefs[K.customProfilesJson])
        prefs[K.customProfilesJson] = CustomizationProfileCodec.encodeList(
            CustomizationProfileCodec.upsert(cur, profile)
        )
    }

    suspend fun renameProfile(id: String, newName: String) = store.edit { prefs ->
        val cur = CustomizationProfileCodec.decodeList(prefs[K.customProfilesJson])
        prefs[K.customProfilesJson] = CustomizationProfileCodec.encodeList(
            CustomizationProfileCodec.rename(cur, id, newName)
        )
    }

    suspend fun deleteProfile(id: String) = store.edit { prefs ->
        val cur = CustomizationProfileCodec.decodeList(prefs[K.customProfilesJson])
        prefs[K.customProfilesJson] = CustomizationProfileCodec.encodeList(
            CustomizationProfileCodec.delete(cur, id)
        )
    }

    suspend fun duplicateProfile(sourceId: String, newId: String, nowMs: Long) = store.edit { prefs ->
        val cur = CustomizationProfileCodec.decodeList(prefs[K.customProfilesJson])
        prefs[K.customProfilesJson] = CustomizationProfileCodec.encodeList(
            CustomizationProfileCodec.duplicate(cur, sourceId, newId, nowMs)
        )
    }

    // Section resets
    suspend fun resetColorEngineDefaults() = store.edit {
        it.remove(K.secondarySeedColor)
        it.remove(K.colorVibrancy)
        it.remove(K.surfaceTintStrength)
        it.remove(K.highContrastText)
        it.remove(K.screenAccentOverrides)
        it.remove(K.wallpaperBlur)
        it.remove(K.wallpaperDim)
        it.remove(K.themeScheduleEnabled)
        it.remove(K.themeDayStartHour)
        it.remove(K.themeNightStartHour)
        it.remove(K.themeDayMode)
        it.remove(K.themeNightMode)
    }

    suspend fun resetChromeDefaults() = store.edit {
        it.remove(K.bottomBarStyle)
        it.remove(K.bottomNavLabelMode)
        it.remove(K.swipeTabsEnabled)
        it.remove(K.topBarStyle)
        it.remove(K.headerShortcutOrder)
        it.remove(K.hiddenHeaderShortcuts)
    }

    suspend fun resetScreenLayoutsDefaults() = store.edit {
        it.remove(K.songsShowAlphaScroller)
        it.remove(K.albumsLayoutStyle)
        it.remove(K.albumsShowMetadata)
        it.remove(K.artistsLayoutStyle)
        it.remove(K.artistsGridColumns)
        it.remove(K.playlistsLayoutStyle)
        it.remove(K.playlistsShowMeta)
        it.remove(K.foldersShowTrackCount)
        it.remove(K.artworkRadiusMode)
        it.remove(K.albumGridColumns)
    }

    suspend fun resetTypographyDefaults() = store.edit {
        it.remove(K.fontStyle)
        it.remove(K.fontScale)
        it.remove(K.letterSpacingPreset)
        it.remove(K.uppercaseSectionLabels)
        it.remove(K.highContrastText)
        it.remove(K.iconStylePreset)
        it.remove(K.spacingScalePreset)
    }

    suspend fun resetExtendedAllDefaults() = store.edit {
        it.remove(K.secondarySeedColor)
        it.remove(K.colorVibrancy)
        it.remove(K.surfaceTintStrength)
        it.remove(K.highContrastText)
        it.remove(K.screenAccentOverrides)
        it.remove(K.wallpaperBlur)
        it.remove(K.wallpaperDim)
        it.remove(K.themeScheduleEnabled)
        it.remove(K.themeDayStartHour)
        it.remove(K.themeNightStartHour)
        it.remove(K.themeDayMode)
        it.remove(K.themeNightMode)
        it.remove(K.bottomBarStyle)
        it.remove(K.bottomNavLabelMode)
        it.remove(K.swipeTabsEnabled)
        it.remove(K.topBarStyle)
        it.remove(K.headerShortcutOrder)
        it.remove(K.hiddenHeaderShortcuts)
        it.remove(K.songsShowAlphaScroller)
        it.remove(K.albumsLayoutStyle)
        it.remove(K.albumsShowMetadata)
        it.remove(K.artistsLayoutStyle)
        it.remove(K.artistsGridColumns)
        it.remove(K.playlistsLayoutStyle)
        it.remove(K.playlistsShowMeta)
        it.remove(K.foldersShowTrackCount)
        it.remove(K.artworkRadiusMode)
        it.remove(K.fontScale)
        it.remove(K.letterSpacingPreset)
        it.remove(K.uppercaseSectionLabels)
        it.remove(K.iconStylePreset)
        it.remove(K.spacingScalePreset)
        it.remove(K.keepScreenOnNowPlaying)
        it.remove(K.lyricsBeatGlow)
    }

    suspend fun applyV2Fields(snapshot: LookPresetSnapshot) = store.edit { prefs ->
        snapshot.themeMode?.let { prefs[K.theme] = it.name }
        snapshot.skinId?.let { prefs[K.skin] = it }
        snapshot.colorSource?.let { prefs[K.colorSource] = it.name }
        snapshot.seedColor?.let { prefs[K.seedColor] = it }
        snapshot.secondarySeedColor?.let { prefs[K.secondarySeedColor] = it }
        snapshot.colorVibrancy?.let { prefs[K.colorVibrancy] = it.safeCoerceIn(0.5f, 1.5f, 1f) }
        snapshot.surfaceTintStrength?.let { prefs[K.surfaceTintStrength] = it.safeCoerceIn(0f, 1f, 0f) }
        snapshot.highContrastText?.let { prefs[K.highContrastText] = it }
        snapshot.screenAccentOverrides?.let {
            if (it.isEmpty()) prefs.remove(K.screenAccentOverrides) else prefs[K.screenAccentOverrides] = ScreenOverrideCodec.encode(it)
        }
        snapshot.wallpaperBlur?.let { prefs[K.wallpaperBlur] = it.safeCoerceIn(0f, 1f, 0f) }
        snapshot.wallpaperDim?.let { prefs[K.wallpaperDim] = it.safeCoerceIn(0.10f, 0.85f, 0.56f) }
        snapshot.scheduleEnabled?.let { prefs[K.themeScheduleEnabled] = it }
        snapshot.dayStartHour?.let { prefs[K.themeDayStartHour] = it.coerceIn(0, 23) }
        snapshot.nightStartHour?.let { prefs[K.themeNightStartHour] = it.coerceIn(0, 23) }
        snapshot.dayMode?.let { prefs[K.themeDayMode] = it.name }
        snapshot.nightMode?.let { prefs[K.themeNightMode] = it.name }
        snapshot.bottomBarStyle?.let { prefs[K.bottomBarStyle] = it.id }
        snapshot.bottomNavLabelMode?.let { prefs[K.bottomNavLabelMode] = it.id }
        snapshot.swipeTabsEnabled?.let { prefs[K.swipeTabsEnabled] = it }
        snapshot.topBarStyle?.let { prefs[K.topBarStyle] = it.id }
        snapshot.headerShortcutOrder?.let { order ->
            val cleaned = order.filter { it in ChromeConfig.ALL_HEADER_SHORTCUTS }.distinct()
            val full = cleaned + ChromeConfig.ALL_HEADER_SHORTCUTS.filterNot { it in cleaned }
            prefs[K.headerShortcutOrder] = full.joinToString(",")
        }
        snapshot.hiddenHeaderShortcuts?.let { prefs[K.hiddenHeaderShortcuts] = it.filter { id -> id in ChromeConfig.ALL_HEADER_SHORTCUTS }.toSet() }
        snapshot.songsShowAlphaScroller?.let { prefs[K.songsShowAlphaScroller] = it }
        snapshot.albumsLayoutStyle?.let { prefs[K.albumsLayoutStyle] = it.id }
        snapshot.albumsShowMetadata?.let { prefs[K.albumsShowMetadata] = it }
        snapshot.albumGridColumns?.let { prefs[K.albumGridColumns] = it.coerceIn(2, 4) }
        snapshot.artistsLayoutStyle?.let { prefs[K.artistsLayoutStyle] = it.id }
        snapshot.artistsGridColumns?.let { prefs[K.artistsGridColumns] = it.coerceIn(2, 4) }
        snapshot.playlistsLayoutStyle?.let { prefs[K.playlistsLayoutStyle] = it.id }
        snapshot.playlistsShowMeta?.let { prefs[K.playlistsShowMeta] = it }
        snapshot.foldersShowTrackCount?.let { prefs[K.foldersShowTrackCount] = it }
        snapshot.artworkRadiusMode?.let { prefs[K.artworkRadiusMode] = it.id }
        snapshot.fontStyle?.let { prefs[K.fontStyle] = it.id }
        snapshot.fontScale?.let { prefs[K.fontScale] = it.safeCoerceIn(0.85f, 1.30f, 1f) }
        snapshot.letterSpacing?.let { prefs[K.letterSpacingPreset] = it.id }
        snapshot.uppercaseSectionLabels?.let { prefs[K.uppercaseSectionLabels] = it }
        snapshot.iconStyle?.let { prefs[K.iconStylePreset] = it.id }
        snapshot.spacingScale?.let { prefs[K.spacingScalePreset] = it.id }
        snapshot.keepScreenOnNowPlaying?.let { prefs[K.keepScreenOnNowPlaying] = it }
        snapshot.lyricsBeatGlow?.let { prefs[K.lyricsBeatGlow] = it }
        snapshot.seekStyle?.let { prefs[K.seekStyle] = it.id }
    }
}
