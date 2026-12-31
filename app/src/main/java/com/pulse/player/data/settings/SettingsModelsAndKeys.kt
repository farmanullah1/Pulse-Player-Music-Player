package com.pulse.player.data.settings

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import org.json.JSONObject

val Context.dataStore by preferencesDataStore("pulse_settings")

enum class ThemeMode { SYSTEM, DARK, AMOLED, LIGHT }

/** Controls where the accent/seed color comes from. */
enum class ColorSource { PULSE_PALETTE, MATERIAL_YOU, ARTWORK_DRIVEN, CUSTOM_SEED }

/** Controls typography display & accent pairing across the app. */
enum class FontStylePreset(val id: String, val label: String, val subtitle: String) {
    MODERN("modern", "Modern Sans", "Geometric display headers with crisp UI sans"),
    EDITORIAL("editorial", "Editorial Serif", "Classic serif titles paired with clean body text"),
    TECHNICAL("technical", "Studio Mono", "Monospace accents with high-clarity sans")
}

enum class ReplayGainMode(val label: String) {
    OFF("Off"),
    TRACK("Track"),
    ALBUM("Album")
}

/** Controls Now Playing progress seekbar visualization. */
enum class SeekStylePreset(val id: String, val label: String) {
    WAVEFORM("waveform", "Waveform"),
    WAVY("wavy", "Wavy"),
    LINEAR("classic", "Classic")
}

@Immutable
data class SoundProfile(
    val id: String,
    val name: String,
    val bandLevels: List<Int>,
    val bassStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val reverbIndex: Int = 0,
    val speed: Float = 1f,
    val pitchSemitones: Float = 0f,
    val isBuiltIn: Boolean = false,
    val limiterEnabled: Boolean = true,
    val channelBalance: Float = 0f,
    val monoMode: Boolean = false
)

@Immutable
data class DeviceDspRule(
    val deviceKey: String,
    val profileId: String? = null,
    val crossfadeSecOverride: Int? = null,
    val replayGainModeOverride: ReplayGainMode? = null,
    val monoModeOverride: Boolean? = null,
    val channelBalanceOverride: Float? = null
)

object DeviceDspRuleCodec {
    fun decodeMap(rawJson: String?): Map<String, DeviceDspRule> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(rawJson)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val r = obj.optJSONObject(k) ?: continue
                    val rgName = r.optString("replayGainMode", "")
                    val rgMode = if (rgName.isNotBlank()) {
                        runCatching { ReplayGainMode.valueOf(rgName) }.getOrNull()
                    } else null
                    val bal = if (r.has("channelBalance")) {
                        val raw = r.optDouble("channelBalance", 0.0)
                        if (raw.isNaN()) null else raw.toFloat().coerceIn(-1f, 1f)
                    } else null
                    put(
                        k,
                        DeviceDspRule(
                            deviceKey = k,
                            profileId = r.optString("profileId", "").takeIf { it.isNotBlank() },
                            crossfadeSecOverride = if (r.has("crossfadeSec")) r.optInt("crossfadeSec").coerceIn(0, 12) else null,
                            replayGainModeOverride = rgMode,
                            monoModeOverride = if (r.has("monoMode")) r.optBoolean("monoMode") else null,
                            channelBalanceOverride = bal
                        )
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun applyRule(existingJson: String?, rule: DeviceDspRule): String {
        val cleanKey = rule.deviceKey.trim()
        val rulesObj = runCatching {
            JSONObject(existingJson?.takeIf { it.isNotBlank() } ?: "{}")
        }.getOrElse { JSONObject() }
        if (cleanKey.isBlank()) return rulesObj.toString()
        val encoded = JSONObject().apply {
            rule.profileId?.trim()?.takeIf { it.isNotBlank() }?.let { put("profileId", it) }
            rule.crossfadeSecOverride?.let { put("crossfadeSec", it.coerceIn(0, 12)) }
            rule.replayGainModeOverride?.let { put("replayGainMode", it.name) }
            rule.monoModeOverride?.let { put("monoMode", it) }
            rule.channelBalanceOverride?.let { put("channelBalance", it.coerceIn(-1f, 1f).toDouble()) }
        }
        if (encoded.length() == 0) rulesObj.remove(cleanKey) else rulesObj.put(cleanKey, encoded)
        return rulesObj.toString()
    }
}

internal object SettingsKeys {
    val theme = stringPreferencesKey("theme_mode")
    val skin = stringPreferencesKey("skin_id")
    val player = stringPreferencesKey("player_theme")
    val playerLayout = stringPreferencesKey("player_layout_mode")
    val wallpaper = stringPreferencesKey("wallpaper_path")
    val reduced = booleanPreferencesKey("reduced_motion")
    val dynamic = booleanPreferencesKey("dynamic_accent")
    val minDur = intPreferencesKey("min_duration_s")
    val fade = booleanPreferencesKey("fade_play_pause")
    val excluded = stringSetPreferencesKey("excluded_folders")
    val pinnedFolders = stringSetPreferencesKey("pinned_folders")
    val pinnedAlbums = stringSetPreferencesKey("pinned_albums")
    val pinnedArtists = stringSetPreferencesKey("pinned_artists")
    val pinnedPlaylists = stringSetPreferencesKey("pinned_playlists")
    val safTrees = stringSetPreferencesKey("saf_trees")
    val queueIds = stringPreferencesKey("queue_ids")
    val queueIndex = intPreferencesKey("queue_index")
    val queuePos = longPreferencesKey("queue_pos")
    val eqPreset = stringPreferencesKey("eq_preset")
    val sortRaw = stringPreferencesKey("sort_raw")
    val songSortKey = stringPreferencesKey("song_sort_key")
    val songSortOrder = intPreferencesKey("song_sort_order")
    val deviceId = stringPreferencesKey("install_id")
    val lastBackup = stringPreferencesKey("last_backup_json")
    internal val legacyGeminiApiKey = stringPreferencesKey("gemini_api_key")
    val lastGoodScanAt = longPreferencesKey("last_good_scan_at")
    val audioAsked = booleanPreferencesKey("audio_permission_asked")
    val colorSource = stringPreferencesKey("color_source")
    val seedColor = intPreferencesKey("seed_color")
    val cornerRadius = intPreferencesKey("corner_radius_dp")
    val buttonPreset = stringPreferencesKey("button_preset_id")
    val onlineFeaturesEnabled = booleanPreferencesKey("online_features_enabled")
    val offlineOnlyMode = booleanPreferencesKey("offline_only_mode")
    val animationIntensity = intPreferencesKey("animation_intensity")
    val listDensity = intPreferencesKey("list_density")
    val albumGridColumns = intPreferencesKey("album_grid_columns")
    val minFileSizeKb = intPreferencesKey("min_file_size_kb")
    val crossfadeSecs = intPreferencesKey("crossfade_secs")
    val homeTabs = stringPreferencesKey("home_tabs_csv")
    val fontStyle = stringPreferencesKey("font_style_preset")
    val seekStyle = stringPreferencesKey("seek_style_preset")
    val hiddenPlayerElements = stringSetPreferencesKey("hidden_player_elements")
    val customButtonOrder = stringPreferencesKey("custom_button_order_csv")
    val forYouOrder = stringPreferencesKey("for_you_order_csv")
    val hiddenForYouSections = stringSetPreferencesKey("hidden_for_you_sections")
    val sleepFadeSec = intPreferencesKey("sleep_fade_sec")
    val splitPlayerUpperRatio = floatPreferencesKey("split_player_upper_ratio")
    val playerCoverShape = stringPreferencesKey("player_cover_shape")
    val playerBackdropBlur = floatPreferencesKey("player_backdrop_blur")
    val playerBackdropDim = floatPreferencesKey("player_backdrop_dim")
    val playerArtworkGlow = booleanPreferencesKey("player_artwork_glow")
    val playerSwipeSkip = booleanPreferencesKey("player_swipe_skip")
    val playerSeekbarHeight = stringPreferencesKey("player_seekbar_height")
    val recentSearchesJson = stringPreferencesKey("recent_searches_json")
    val customSoundProfilesJson = stringPreferencesKey("custom_sound_profiles_json")
    val activeSoundProfileId = stringPreferencesKey("active_sound_profile_id")
    val replayGainMode = stringPreferencesKey("replay_gain_mode")
    val replayGainPreampDb = floatPreferencesKey("replay_gain_preamp_db")
    val crossfadeEqualPower = booleanPreferencesKey("crossfade_equal_power")
    val deviceProfilesJson = stringPreferencesKey("device_profiles_json")
    val autoResumeOnDeviceConnect = booleanPreferencesKey("auto_resume_device_connect")
    val smartAlbumGapless = booleanPreferencesKey("smart_album_gapless")
    val eqChannelBalance = floatPreferencesKey("eq_channel_balance")
    val eqMonoMode = booleanPreferencesKey("eq_mono_mode")
    val eqLimiterEnabled = booleanPreferencesKey("eq_limiter_enabled")
    val drivingKeepScreenOn = booleanPreferencesKey("driving_keep_screen_on")
    val splitMultiArtists = booleanPreferencesKey("split_multi_artists")
    val artistSplitExceptionsJson = stringPreferencesKey("artist_split_exceptions_json")
    val folderViewTreeMode = booleanPreferencesKey("folder_view_tree_mode")
    val deviceDspRulesJson = stringPreferencesKey("device_dsp_rules_json")
    val onboardingCompleted = booleanPreferencesKey("onboarding_completed")
    val nowPlayingSpectrumEnabled = booleanPreferencesKey("now_playing_spectrum_enabled")
    val visualizerStyle = stringPreferencesKey("visualizer_style")
    val miniPlayerPartyMode = booleanPreferencesKey("mini_player_party_mode")
    val trackSwipeRightAction = stringPreferencesKey("track_swipe_right_action")
    val trackSwipeLeftAction = stringPreferencesKey("track_swipe_left_action")
    val artworkTapAction = stringPreferencesKey("artwork_tap_action")
    val artworkLongPressAction = stringPreferencesKey("artwork_long_press_action")
    val personalizationEnabled = booleanPreferencesKey("personalization_enabled")
    val personalizationResetAtMs = longPreferencesKey("personalization_reset_at_ms")
    val savedStudioPresetsJson = stringPreferencesKey("saved_studio_presets_json")
    val lyricsTextSize = stringPreferencesKey("lyrics_text_size")
    val lyricsAlignment = stringPreferencesKey("lyrics_alignment")
    val lyricsLineSpacing = stringPreferencesKey("lyrics_line_spacing")
    val lyricsDimLevel = stringPreferencesKey("lyrics_dim_level")
    val lyricsSoftBlur = booleanPreferencesKey("lyrics_soft_blur")
    val miniPlayerStyle = stringPreferencesKey("mini_player_style")
    val miniPlayerProgressPos = stringPreferencesKey("mini_player_progress_pos")
    val miniPlayerExtraAction = stringPreferencesKey("mini_player_extra_action")
    val miniPlayerArtworkSpin = booleanPreferencesKey("mini_player_artwork_spin")
    val bottomNavLabelMode = stringPreferencesKey("bottom_nav_label_mode")
    val glassBorderStyle = stringPreferencesKey("glass_border_style")
    val filmGrainEnabled = booleanPreferencesKey("film_grain_enabled")
    val widgetOpacityPreset = stringPreferencesKey("widget_opacity_preset")
    val widgetLayoutStyle = stringPreferencesKey("widget_layout_style")
    val widgetShowProgress = booleanPreferencesKey("widget_show_progress")
    val widgetShowFavorite = booleanPreferencesKey("widget_show_favorite")
    val hapticStrength = stringPreferencesKey("haptic_strength")
    val seekStepSeconds = intPreferencesKey("seek_step_seconds")
    val doubleTapSeekEnabled = booleanPreferencesKey("double_tap_seek_enabled")
    val shareCardTheme = stringPreferencesKey("share_card_theme")
    val smartShuffleEnabled = booleanPreferencesKey("smart_shuffle_enabled")
    val lastTempoPresetId = stringPreferencesKey("last_tempo_preset_id")
    val frostedBlurIntensity = floatPreferencesKey("frosted_blur_intensity")
    val frostedTintAlpha = floatPreferencesKey("frosted_tint_alpha")
    val frostedGlobalChrome = booleanPreferencesKey("frosted_global_chrome")
    val defaultStartTab = stringPreferencesKey("default_start_tab")
    val heroGreetingName = stringPreferencesKey("hero_greeting_name")
    val cardSurfaceStyle = stringPreferencesKey("card_surface_style")
    val trackRowDensity = stringPreferencesKey("track_row_density")
    val showRowAlbum = booleanPreferencesKey("show_row_album")
    val showRowDuration = booleanPreferencesKey("show_row_duration")
    val showRowCodecBadge = booleanPreferencesKey("show_row_codec_badge")
    val showRowArtwork = booleanPreferencesKey("show_row_artwork")
    val showRowFavorite = booleanPreferencesKey("show_row_favorite")
    val npPlayButtonShape = stringPreferencesKey("np_play_button_shape")
    val npBackgroundStyle = stringPreferencesKey("np_background_style")
    val animationSpeedPreset = stringPreferencesKey("animation_speed_preset")
    val navTransitionStyle = stringPreferencesKey("nav_transition_style")
    val shakeToShuffleSensitivity = stringPreferencesKey("shake_to_shuffle_sensitivity")
    val secondarySeedColor = intPreferencesKey("secondary_seed_color")
    val colorVibrancy = floatPreferencesKey("color_vibrancy")
    val surfaceTintStrength = floatPreferencesKey("surface_tint_strength")
    val highContrastText = booleanPreferencesKey("high_contrast_text")
    val screenAccentOverrides = stringPreferencesKey("screen_accent_overrides")
    val wallpaperBlur = floatPreferencesKey("wallpaper_blur")
    val wallpaperDim = floatPreferencesKey("wallpaper_dim")
    val themeScheduleEnabled = booleanPreferencesKey("theme_schedule_enabled")
    val themeDayStartHour = intPreferencesKey("theme_day_start_hour")
    val themeNightStartHour = intPreferencesKey("theme_night_start_hour")
    val themeDayMode = stringPreferencesKey("theme_day_mode")
    val themeNightMode = stringPreferencesKey("theme_night_mode")
    val bottomBarStyle = stringPreferencesKey("bottom_bar_style")
    val swipeTabsEnabled = booleanPreferencesKey("swipe_tabs_enabled")
    val topBarStyle = stringPreferencesKey("top_bar_style")
    val headerShortcutOrder = stringPreferencesKey("header_shortcut_order_csv")
    val hiddenHeaderShortcuts = stringSetPreferencesKey("hidden_header_shortcuts")
    val songsShowAlphaScroller = booleanPreferencesKey("songs_show_alpha_scroller")
    val albumsLayoutStyle = stringPreferencesKey("albums_layout_style")
    val albumsShowMetadata = booleanPreferencesKey("albums_show_metadata")
    val artistsLayoutStyle = stringPreferencesKey("artists_layout_style")
    val artistsGridColumns = intPreferencesKey("artists_grid_columns")
    val playlistsLayoutStyle = stringPreferencesKey("playlists_layout_style")
    val playlistsShowMeta = booleanPreferencesKey("playlists_show_meta")
    val foldersShowTrackCount = booleanPreferencesKey("folders_show_track_count")
    val artworkRadiusMode = stringPreferencesKey("artwork_radius_mode")
    val fontScale = floatPreferencesKey("font_scale")
    val letterSpacingPreset = stringPreferencesKey("letter_spacing_preset")
    val uppercaseSectionLabels = booleanPreferencesKey("uppercase_section_labels")
    val iconStylePreset = stringPreferencesKey("icon_style_preset")
    val spacingScalePreset = stringPreferencesKey("spacing_scale_preset")
    val keepScreenOnNowPlaying = booleanPreferencesKey("keep_screen_on_now_playing")
    val lyricsBeatGlow = booleanPreferencesKey("lyrics_beat_glow")
    val customProfilesJson = stringPreferencesKey("custom_profiles_json")
}
