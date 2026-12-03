# Pulse Music Player — Repository Architecture & Developer Guide (`agent.md`)

> Self-contained technical reference for engineers and AI agents inspecting, debugging, or extending **Pulse Music Player**. All paths, symbols, versions, and behaviors below are derived directly from the repository state at `versionName = 239.983.4` (`versionCode = 3`).

---

## 1. Project Overview

- **App Name:** Pulse Music Player (`res/values/strings.xml`, `settings.gradle.kts`, `metadata.json`)
- **Application ID / Namespace:** `applicationId = "com.aistudio.pulseplayer.wvfykq"`, `namespace = "com.pulse.player"` (`app/build.gradle.kts`)
- **One-line Description:** A local-first, Jetpack Compose Material 3 Android music player with Media3 playback, custom player layouts, hardware DSP/EQ, portable archive backups, home-screen widgets, and optional gated Gemini AI audio tools.
- **Long Description:** Pulse Music Player scans device audio via Android `MediaStore` and Storage Access Framework (`SAF`) folders into a 22-table Room SQLite database (`pulse.db`) with FTS4 full-text search, ReplayGain tag scanning, duplicate detection, and a soft-delete Recycle Bin. Playback is hosted in a foreground Media3 `MediaLibraryService` (`MusicPlaybackService`) using an `ExoPlayer` primary deck, an optional crossfade secondary deck, hardware audio effects (`DynamicsProcessing` 10-band EQ/limiter or legacy 5-band `Equalizer`, `BassBoost`, `Virtualizer`, `PresetReverb`, `LoudnessEnhancer`), a custom `MonoDownmixAudioProcessor`, and a real-time `SpectrumTapAudioProcessor`. The Compose UI supports 4 theme modes (including true-black AMOLED), 24 color skins, 17 Now Playing layouts, 15 transport button presets, adaptive phone/tablet layouts (`WindowSizeClass`), Glance widgets, Quick Settings tile, Android launcher shortcuts, and dual backup formats (portable classic folder + verified `.musicbackup`/`.wav`-wrapped ZIP archives). Optional network features (`FullNetworkGateway`) are disabled by default behind an `onlineFeaturesEnabled` switch and `offlineOnlyMode` override.
- **Problem It Solves & Target Users:** Designed for Android listeners with local audio libraries (MP3, FLAC, OGG, M4A, WAV, etc.) who want gapless/crossfaded playback, deep visual customization, reliable backup/migration of favourites/playlists/listening history across devices, and hardware-aware DSP without mandatory cloud accounts, ads, or telemetry.
- **Current Stage:** Active **feature-rich pre-release / production-candidate** build (`239.983.4`, DB schema `v7`, ~72 unit test files). Core local playback, library management, theming, DSP, widgets, and backup/restore are implemented; several schema v4 foundation tables (`sources`, `cache_entries`, `waveforms`, `chapters`, `artist_images`, `track_moods`) and multi-flavor Gradle splits remain partially wired or unimplemented (see Section 4 & Section 9).

### Repository Layout at a Glance

```text
/
├── agent.md                 # This architectural & codebase reference
├── README.md                # High-level project overview and build instructions
├── CHANGELOG.md             # Release notes (v1.0.0 baseline summary)
├── Prompt.md / brain.md / writing-block.md  # Auxiliary workspace notes/prompts
├── build.gradle.kts         # Root Gradle build script (AGP, Kotlin, Compose, KSP plugins)
├── settings.gradle.kts      # Project name ("Pulse Music Player") & module include (:app)
├── gradle.properties        # JVM heap (-Xmx2048m), AndroidX, nonTransitiveRClass, Kotlin style
├── metadata.json            # AI Studio project metadata ("Pulse Music Player")
├── debug.keystore.base64    # Base64-encoded debug keystore reference (do not alter)
├── gradlew / gradlew.bat    # Gradle wrapper scripts (use `gradle` in container builds)
├── gradle/
│   └── libs.versions.toml   # Version catalog (SDK versions, AGP, Kotlin, Media3, Room, Glance)
├── docs/
│   ├── DECISIONS.md         # Architectural decisions (D01–D13)
│   ├── TEMP_CODE.md         # Temporary code tracker (currently empty)
│   ├── THIRD_PARTY_NOTICES.md # Third-party attribution notices
│   ├── assets/              # Static documentation assets (e.g., favicon.svg)
│   └── spec/                # Merge spec inventory & completeness/gap matrices
├── prompts/ / public/       # Auxiliary prompt/static directories
└── app/
    ├── build.gradle.kts     # App module build config, signingConfigs, KSP Room schema location
    ├── proguard-rules.pro   # ProGuard/R8 rules (minify currently false in release)
    ├── schemas/             # Exported Room JSON schemas (`com.pulse.player.data.db.PulseDb/`)
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/         # Drawables, adaptive mipmaps, 4 bundled TTF fonts, XML configs
        │   └── java/com/pulse/player/
        │       ├── PulseApp.kt / MainActivity.kt
        │       ├── core/    # Error framework & runtime capability flags
        │       ├── data/    # Room DB/DAOs, DataStore settings, scanners, backup, lyrics, error logs
        │       ├── library/ # Folder tree, artist parser, FTS/search index, smart playlists, recap
        │       ├── net/     # NetworkGateway abstraction & OkHttp Gemini implementation
        │       ├── playback/# Media3 service, ExoPlayer engine, AudioFx, DSP, session/history, QS tile
        │       ├── system/  # Static/dynamic launcher shortcuts parser & publisher
        │       └── ui/      # Compose theme/tokens, 17 player layouts, screens, sheets, ViewModel, Glance widget
        └── test/
            └── java/com/pulse/player/ # 72 JUnit/Coroutines unit tests covering logic, codecs, DAOs, math
```

---

## 2. Tech Stack

| Category | Technology / Library | Exact Version / Source | Notes |
| --- | --- | --- | --- |
| **Language** | Kotlin | `2.1.10` (`gradle/libs.versions.toml`) | Pure Kotlin + Jetpack Compose; Java/Kotlin bytecode target `17` |
| **Android SDK** | `minSdk` / `compileSdk` / `targetSdk` | `26` / `35` / `35` (`libs.versions.toml`) | Edge-to-edge (`enableEdgeToEdge()`) + Predictive Back (`enableOnBackInvokedCallback="true"`) |
| **Build System** | Android Gradle Plugin + KSP | AGP `8.8.2`, KSP `2.1.10-1.0.29` | Gradle Kotlin DSL (`.gradle.kts`); Compose Compiler plugin `org.jetbrains.kotlin.plugin.compose` |
| **UI Toolkit** | Jetpack Compose + Material 3 | Compose BOM `2024.10.01` (`app/build.gradle.kts`) | `material3`, `material3-window-size-class`, `material-icons-extended`, `activity-compose:1.9.3` |
| **Audio Engine** | AndroidX Media3 | `1.5.1` (`media3-exoplayer`, `media3-session`, `media3-ui`) | `MediaLibraryService`, `ExoPlayer`, `MediaController`, `DefaultAudioSink` custom `AudioProcessor`s |
| **Audio Effects** | Android `android.media.audiofx` | Platform SDK (`minSdk 26`, API 28+ `DynamicsProcessing`) | `DynamicsProcessing` (10-band + limiter + channel gain), `Equalizer`, `BassBoost`, `Virtualizer`, `PresetReverb`, `LoudnessEnhancer` |
| **Database** | AndroidX Room + KSP | `2.6.1` (`room-runtime`, `room-ktx`, `room-compiler`) | SQLite WAL mode, 4-thread query executor, FTS4, exported schemas in `app/schemas/` |
| **Preferences** | Jetpack DataStore Preferences | `1.1.1` (`datastore-preferences`) | Preference store `"pulse_settings"` (`SettingsModelsAndKeys.kt`) + `SharedPreferences` for widget & session recovery |
| **Widgets** | Jetpack Glance | `1.1.1` (`glance-appwidget`, `glance-material3`) | Responsive `2×2`, `4×1`, `4×2` home-screen widgets (`PlayerWidget`) |
| **State & Concurrency** | Coroutines + Lifecycle | Coroutines `1.9.0`, Lifecycle `2.8.7` | `StateFlow`, `SharedFlow`, `collectAsStateWithLifecycle()`, `kotlinx-coroutines-guava` |
| **Networking** | OkHttp + `org.json` | OkHttp `4.12.0`, Android `org.json` | Used exclusively inside `FullNetworkGateway` (`generativelanguage.googleapis.com`) |
| **Media & Storage Helpers** | Core KTX, DocumentFile, Palette | Core `1.15.0`, DocumentFile `1.0.1`, Palette `1.0.0` | SAF tree traversal, dominant artwork accent extraction, custom bitmap caching (`ArtworkLoader`) |
| **Testing** | JUnit 4 + Coroutines Test + `org.json` | JUnit `4.13.2`, `json:20240303`, `coroutines-test:1.9.0` | JVM unit tests under `app/src/test/`; `testOptions.unitTests.isReturnDefaultValues = true` |

> **Discrepancy Note (`README.md` vs `app/build.gradle.kts`):** `README.md` and `docs/DECISIONS.md` document `offline` and `full` Gradle product flavors. However, `app/build.gradle.kts` currently defines **no `productFlavors` block** — it sets `buildConfigField("Boolean", "NETWORK_FEATURES_INCLUDED", "true")` in `defaultConfig` and enforces offline isolation at runtime via `onlineFeaturesEnabled` (default `false`) and `offlineOnlyMode`.

---

## 3. Architecture

### High-Level Module & Data Flow

```text
+-----------------------------------------------------------------------------------+
|                                  UI Layer (Compose)                               |
|  MainActivity -> PulseTheme -> AppShell                                           |
|   ├── HomeTabsScreen (Pager: For you / Songs / Playlists / Folders / Albums / Artists)
|   ├── NowPlayingScreen (17 PlayerLayoutMode hosts + SeekBar + Lyrics/TapSync)     |
|   ├── Secondary Screens (Detail, Search, Settings, Equalizer, Recap, Backup,      |
|   │                      Customize, SkinTheme, Duplicates, RecycleBin, AI Lab)    |
|   └── Modals & System Surfaces (Sheets, Dialogs, DrivingMode, Glance PlayerWidget)|
+----------------------------------------+------------------------------------------+
                                         | observes StateFlows / invokes actions
                                         v
+-----------------------------------------------------------------------------------+
|                          Presentation / Coordinator Layer                         |
|  MainViewModel -> MainViewModelCoordinators (10 domain coordinators)              |
|   ├── NavigationStateCoordinator   ├── PlaybackFxCoordinator                      |
|   ├── PlaylistAndScanCoordinator   ├── SettingsStateCoordinator                   |
|   ├── LibraryBrowserCoordinator    ├── TagEditorCoordinator                       |
|   ├── QueuePlaybackCoordinator     ├── SearchCoordinator                          |
|   ├── LibraryBackupCoordinator     ├── LibraryImportExportCoordinator             |
|   ├── LyricsBookmarkCoordinator    └── AiLabCoordinator                           |
+----------+------------------------+------------------------+----------------------+
           |                        |                        |
           v                        v                        v
+--------------------+  +-----------------------+  +-------------------------------+
|  Playback Layer    |  |   Data & Library      |  |    Optional Network Boundary  |
|  PlayerController  |  |  PulseDb (Room v7)    |  |  NetworkGateway               |
|    ↕ Media3 IPC    |  |  SettingsStore        |  |   ├── OfflineNetworkGateway   |
|  MusicPlaybackSvc  |  |  LibraryScanner / SAF |  |   └── FullNetworkGateway      |
|  PlaybackEngine    |  |  ArchiveBackup/Restore|  |       (OkHttp -> Gemini REST) |
|   ├── ExoPlayer A  |  |  FavoritesRepository  |  +-------------------------------+
|   ├── Deck B (Xfd) |  |  AudioTagWriter       |
|   ├── AudioFx      |  |  ArtworkLoader / Blur |
|   └── SessionTrkr  |  +-----------------------+
+--------------------+
```

### Architectural Patterns & Layer Boundaries

- **MVVM + Coordinator Decomposition:** Rather than a monolithic `ViewModel`, `MainViewModel` (`app/src/main/java/com/pulse/player/ui/viewmodel/MainViewModel.kt`) is a thin facade delegating state and actions to 12 specialized coordinators wired inside `MainViewModelCoordinators.kt`. Manual constructor injection is used throughout (`PulseApp` acts as the application service locator; no Hilt/Koin).
- **Single Playback Owner (`D05`):** `PlaybackEngine` (`app/src/main/java/com/pulse/player/playback/PlaybackEngine.kt`) owns the primary `ExoPlayer`, `AudioTransitionController` (the sole writer of `player.volume`), `SleepTimerEngine`, `ErrorPolicy`, `SessionTracker`, and the private crossfade secondary `ExoPlayer` (`deckB`). `MusicPlaybackService` (`MediaLibraryService`) wraps the primary player in `FadingPlayer` and exposes a single `MediaLibrarySession`.
- **Single UI Playback Bridge:** `PlayerController` connects asynchronously via Media3 `MediaController` (`SessionToken`), polls playback position every `500ms` only while `uiVisible && playing` (pauses polling in `MainActivity.onStop()`), coalesces rapid scrubs (`45ms` debounce + `SeekPolicy` validation/clamping), and persists queue snapshots (`800ms` debounce + `15s` periodic + `onPause()`).
- **History Writer Gate (`D06`):** Live listening events are recorded exclusively by `SessionTracker`; imported/manual play events go exclusively through `HistoryWriter` (`play_events` unique index on `(trackId, playedAtMs)`).
- **Error & Crash Telemetry:** Uncaught crashes are captured by `CrashLogStore` (`filesDir/pulse_crash_logs.json`, deduplicated by signature with next-launch recovery dialog). Non-fatal operational errors route through `ErrorDispatcher` (`SharedFlow` snackbars + persisted `pulse_error_logs.json`) and surface in `DiagnosticsDialog`.

### Application Entry Points

| Entry Point | File | Purpose |
| --- | --- | --- |
| `Application` | `app/src/main/java/com/pulse/player/PulseApp.kt` | Installs `CrashLogStore`, backs up DB pre-migration, initializes Room (`PulseDb`), `SettingsStore`, `NetworkGateway`, `LibraryScanner`, `PlayerController`, `FavoritesRepository`, backup services, `AudioDeviceMonitor`, and `MediaStoreContentObserver`. |
| `ComponentActivity` | `app/src/main/java/com/pulse/player/MainActivity.kt` | Sets edge-to-edge, handles launcher shortcuts / `ACTION_VIEW` / `pulse.PLAY_TRACK` / `pulse.OPEN_NOW_PLAYING`, requests audio permission post-onboarding, publishes dynamic shortcuts, and binds `PulseTheme` + `AppShell`. |
| `MediaLibraryService` | `app/src/main/java/com/pulse/player/playback/MusicPlaybackService.kt` | Foreground playback service with `MonoDownmixAudioProcessor`, `SpectrumTapAudioProcessor`, custom notification commands (favorite, repeat, skip silence), `ArtworkLoader` bitmap loader, and MediaBrowser tree (`MediaLibraryTreeResolver`). |
| `TileService` | `app/src/main/java/com/pulse/player/playback/PulseQuickTileService.kt` | Quick Settings tile toggling active playback or launching `MainActivity` to resume queue. |
| `AppWidgetProvider` | `app/src/main/java/com/pulse/player/ui/widget/PlayerWidgetReceiver.kt` | Jetpack Glance widget receiver updating `PlayerWidget`. |
| `BroadcastReceiver` | `app/src/main/java/com/pulse/player/data/scan/StorageReceiver.kt` | Listens for `MEDIA_MOUNTED`, `MEDIA_UNMOUNTED`, and `MEDIA_EJECT` to react to storage changes. |

---

## 4. Features (Current)

### 4.1 Library Scanning, SAF & Exclusions
- **Summary:** Multi-source audio indexing from Android `MediaStore` and user-picked Storage Access Framework (`SAF`) directory trees.
- **User Behavior:** Automatic scan on permission grant, manual rescan button on home top bar, add/remove custom SAF folders (e.g., SD cards), set minimum duration (`minDurationSec`, default `30s`) and minimum file size (`minFileSizeKb`), exclude folders (`ExcludedFoldersScreen`), view/clean unavailable tracks (`showMissing`), and generate an offline synthesized WAV sample track (`"Pulse Horizon"` via `SampleMusicHelper`).
- **Files Involved:** `data/scan/LibraryScanner.kt`, `SafScanner.kt`, `MediaStoreContentObserver.kt`, `StorageReceiver.kt`, `SampleMusicHelper.kt`, `Norm.kt`, `ui/screens/ExcludedFoldersScreen.kt`, `ui/viewmodel/PlaylistAndScanCoordinator.kt`.
- **Data / APIs:** `MediaStore.Audio.Media`, `DocumentFile` / `DocumentsContract`, Room `tracks` + `scan_seen`, `SettingsStore`.
- **Edge Cases & Limitations:** Uses `Mutex` + `ScanSeenEntity` + suspicious-empty-scan guard (`EmptyResultSuspicious`) so a transient unmounted volume does not wipe the DB. Uses paginated Room queries (`DAO_PAGE_SIZE = 250`) and projected `TrackSummaryWithFav` columns (`SUMMARY_COLS`) to prevent Android `CursorWindow` overflow crashes on large libraries.
- **Status:** ✅ Working

### 4.2 Library Browsing, Filtering, Sorting & Discovery
- **Summary:** Multi-tab library explorer with FTS4 search, multi-artist splitting, folder tree toggle, and smart views.
- **User Behavior:** Browse `For you`, `Songs`, `Playlists`, `Folders` (flat or hierarchical tree via `FolderTreeBuilder`), `Albums`, and `Artists` (with configurable multi-artist delimiters and exception list). Apply unified sort (`Title`, `Artist`, `Date Added`, `Duration`, `EntitySortMode`) and filter chips (`Favourites`, `Hi-Res`, `Long >= 7m`, `Unplayed`). Use A–Z `AlphabetScroller` fast index, multi-select `BulkSelectionBar`, and `DetailScreen` for any album/artist/folder/playlist/genre/decade/system collection.
- **Files Involved:** `ui/screens/HomeTabsScreen.kt`, `ForYouScreen.kt`, `SongsScreen.kt`, `PlaylistsScreen.kt`, `FoldersScreen.kt`, `AlbumsScreen.kt`, `ArtistsScreen.kt`, `DetailScreen.kt`, `SearchScreen.kt`, `library/ArtistParser.kt`, `library/FolderTreeBuilder.kt`, `library/SearchIndex.kt`, `library/TrackSimilarityEngine.kt`, `ui/viewmodel/LibraryBrowserCoordinator.kt`, `SearchCoordinator.kt`.
- **Data / APIs:** Room `TrackDao`, `tracks_fts` (`Fts4`), `StatsDao`, `SettingsStore.recentSearches`.
- **Edge Cases & Limitations:** Typo-tolerant/ranked local fallback search in `SearchIndex` supplements FTS prefix queries; `TrackSimilarityEngine` powers `"Play Similar Mix"`. Note: `LibraryScanner` enforces `SettingsStore.minDurationSec` (default `30s`) during scans while `TrackDao.observeAll(minMs = 0L)` returns all scanned rows; `minDurationSec` and `minFileSizeKb` currently lack sliders in `SettingsLibraryAndToolsSections.kt`, and `minFileSizeKb` (`SettingsStateCoordinator.setMinFileSizeKb`) is not yet wired into `LibraryScanner`.
- **Status:** ✅ Working

### 4.3 Favourites, "Not in Favourites", Swipes & Recycle Bin
- **Summary:** Non-destructive favourite curation and reversible track deletion staging.
- **User Behavior:** Toggle favourites anywhere, swipe track rows (`SwipeActionConfig` — swipe to favourite with Undo snackbar, play next, or move to Recycle Bin), browse `"Not in Favourites"` to curate unstarred songs, and inspect/restore/permanently delete tracks in `RecycleBinScreen` using OS consent (`MediaStore.createDeleteRequest` on API 30+ / `RecoverableSecurityException` / SAF `DocumentFile.delete()`).
- **Files Involved:** `data/db/Daos.kt`, `MetadataAndFeatureDaos.kt` (`RecycleBinDao`), `data/scan/StorageDeleteHelper.kt`, `ui/screens/RecycleBinScreen.kt`, `RecycleBinCards.kt`, `ui/components/TrackRow.kt`, `ui/viewmodel/PlaylistAndScanCoordinator.kt`.
- **Data / APIs:** `favorites`, `recycle_bin`, `StorageDeleteHelper`, `ActivityResultContracts.StartIntentSenderForResult`.
- **Edge Cases & Limitations:** Tracks in `recycle_bin` are excluded from `TrackDao.VISIBLE` SQL views and duplicate queries until restored or permanently deleted. Tracks deleted externally via OS file manager may leave `available = 0` entries until `"Clean Missing Tracks"` or scan reconciliation runs.
- **Status:** ✅ Working

### 4.4 Media3 Playback, Queue, Transitions, Crossfade & Sleep Timer
- **Summary:** Foreground Media3 playback engine with persistent queue, equal-power crossfade, speed/pitch, A-B loop, and sleep timer.
- **User Behavior:** Play/pause, next/prev, seekbar scrubbing (with 500ms UI poll paused in background, drag lock, floating time+delta tooltip, haptic detents, buffered track layer, `--:--` disabled state on 0 duration), drag/reorder/undo-remove/save queue (`QueueSheet`, `saved_queues`), toggle shuffle & repeat modes, adjust speed (`0.5x–2.0x`) with pitch lock or semitone shift (`-6..+6`), skip silence, A–B looping, smooth play/pause volume fades, experimental dual-deck crossfade (`1–12s`, equal-power or linear, optional smart same-album gapless bypass), and countdown or end-of-track sleep timer with configurable fade-out (`0–30s`).
- **Files Involved:** `playback/MusicPlaybackService.kt`, `PlaybackEngine.kt`, `PlayerController.kt`, `PlayerQueueCoordinator.kt`, `AudioTransitionController.kt`, `FadingPlayer.kt`, `SleepTimerEngine.kt`, `ErrorPolicy.kt`, `QueueModel.kt`, `QueueSnapshot.kt`, `ui/screens/SeekBarControls.kt`, `QueueSheet.kt`, `SleepSheet.kt`, `ui/components/AudioControlsSheet.kt`, `WaveformSeekBar.kt`, `WavyMusicSlider.kt`.
- **Data / APIs:** Media3 `ExoPlayer` + `MediaLibrarySession`, `AudioAttributes` (`USAGE_MEDIA`), `SettingsStore` queue persistence (capped at 2500 IDs centered around active index).
- **Edge Cases & Limitations:** Crossfade (`Deck B`) creates a temporary second `ExoPlayer` pre-buffered ~`crossfadeMs + 1600ms` before track end and hands off back to primary `ExoPlayer` (`isCrossfadeHandoff`); marked `CapabilityState.Experimental` in `Capabilities.kt` as codec/gapless behavior varies by OEM hardware decoders.
- **Status:** ✅ Working

### 4.5 Audio FX, ReplayGain, Loudness Scanning & Device DSP Rules
- **Summary:** Multi-band equalizer, hardware audio effects, PCM mono/spectrum taps, ReplayGain normalization, and per-output-device auto-profiles.
- **User Behavior:** Configure 10-band EQ + Limiter (`DynamicsProcessing` on API 28+) or fallback 5-band `Equalizer`, Bass Boost, Virtualizer, Preset Reverb, Stereo Channel Balance, and PCM `MonoDownmixAudioProcessor`. Save/delete custom `SoundProfile`s or apply 6 built-ins + 10 EQ presets. Monitor connected output routes (`AudioDeviceMonitor`, `OutputRouteSheet`) and bind per-device DSP rules (`DeviceDspRule`: profile, crossfade, ReplayGain mode, mono, balance) plus auto-resume on device connect. Run background `LoudnessScanner` to analyze files and persist ReplayGain/EBU R128 metadata (`replayGainTrackDb`, `replayGainAlbumDb`), applied via `AudioTransitionController` volume scaling + `LoudnessEnhancer` boost (`0–600 mB`).
- **Files Involved:** `playback/AudioFx.kt`, `DspMath.kt`, `AudioDeviceMonitor.kt`, `LoudnessScanner.kt`, `ReplayGainCalculator.kt`, `MonoDownmixAudioProcessor.kt`, `SpectrumTapAudioProcessor.kt`, `data/scan/ReplayGainTagReader.kt`, `ui/screens/EqualizerScreen.kt`, `EqualizerSections.kt`, `EqualizerDialogs.kt`, `ui/components/OutputRouteSheet.kt`, `AudioSignalPathBadge.kt`, `NowPlayingSpectrumVisualizer.kt`, `ui/viewmodel/PlaybackFxCoordinator.kt`.
- **Data / APIs:** `android.media.audiofx.*`, `AudioManager` device callbacks, `MediaCodec`/`MediaExtractor` (loudness scan), `SettingsStore` JSON codecs.
- **Edge Cases & Limitations:** Hardware effects fall back cleanly (`eqDisabled`, `bassDisabled`, etc.) and post to `ErrorDispatcher` if OEM HAL rejects attachment. Notice Decision `D08` mentions ReplayGain should use an `AudioProcessor` stage rather than `player.volume`, whereas current code applies ReplayGain via `AudioTransitionController.setReplayGainScale` (`player.volume` multiplier) + `LoudnessEnhancer` (`AudioFx.setReplayGainBoostMb`).
- **Status:** ✅ Working

### 4.6 Adaptive UI, Player Layouts, Skins, Buttons & Driving Mode
- **Summary:** 5-axis customization system with phone, foldable, and tablet layouts plus a high-contrast Driving Mode overlay.
- **User Behavior:** Switch `ThemeMode` (`SYSTEM`, `DARK`, `AMOLED`, `LIGHT`), `ColorSource` (`PULSE_PALETTE`, `MATERIAL_YOU`, `ARTWORK_DRIVEN`, `CUSTOM_SEED`), 24 `Skins`, 3 `FontStylePreset`s, corner radius (`0–32 dp`), list density, album grid columns (`2–4`), procedural/custom image wallpapers, 17 `PlayerLayoutMode`s (including `AtmosphericQueuePlayer`, `ImmersivePlayerLayout`, `PixelPlayerLayout`, `NamidaPlayerLayout`, `VinylTurntable`, `WaveformStudio`), 15 `ButtonPresets` + custom button order + hideable player elements, 3 seekbar styles (`WAVEFORM`, `WAVY`, `LINEAR`), customizable home tab order, customizable `For you` section visibility/order, and full-screen `DrivingModeOverlay` (with optional keep-screen-on).
- **Files Involved:** `ui/theme/{Color,Theme,Type}.kt`, `ui/themes/{PlayerThemes,ProceduralCanvases}.kt`, `ui/screens/{AppShell,NowPlayingScreen,PlayerCustomizeScreen,SkinThemeScreen,PlayerThemeScreen,DrivingModeOverlay}.kt`, `ui/screens/layouts/*`, `ui/theme/{immersive,namida,pixel}/*`, `ui/buttons/*`, `ui/components/{AtmosphericBackground,MiniPlayer,PlayerLayoutBottomSheet}.kt`.
- **Data / APIs:** `Palette` (`ArtworkLoader`), `DynamicColorScheme` (API 31+), `WindowSizeClass`, `SettingsStore`.
- **Edge Cases & Limitations:** `PlayerLayoutBottomSheet` & `CustomizeLayoutsTab` switch layouts live without restarting playback. Tablets (`Expanded >= 840dp`) dock `NowPlayingPanel` on the right and switch `Detail` screens to side-by-side list-detail (`AppShell.kt`).
- **Status:** ✅ Working

### 4.7 Lyrics, Tap-Sync Studio & Bookmarks
- **Summary:** Embedded/sidecar/imported `.lrc` lyrics display with tap-to-seek, Tap-Sync authoring studio, LRC export, and track bookmarks.
- **User Behavior:** Automatically discover sidecar `.lrc` files or DB-imported lyrics; import `.lrc`/text files; jump playback by tapping synced lines; author/adjust timestamps interactively in `LyricsTapSyncStudio` and save to DB or export `.lrc`; add/jump/delete timestamped `BookmarkEntity` markers per track via `AudioControlsSheet`.
- **Files Involved:** `data/lyrics/{Lrc,LrcParser}.kt`, `ui/screens/{NowPlayingLyricsPanel,LyricsTapSyncStudio}.kt`, `ui/viewmodel/LyricsBookmarkCoordinator.kt`, `data/db/MetadataAndFeatureDaos.kt` (`LyricsDao`, `BookmarkDao`).
- **Data / APIs:** Room `lyrics` & `bookmarks` tables, SAF `CreateDocument`/`OpenDocument`.
- **Edge Cases & Limitations:** `TTML` / `WORD_LRC` enum values and `chapters` table exist in schema v4 (`Entities.kt`), and `Capabilities`/docs mention online LRCLIB lookup, but current UI/coordinators handle `LRC`/plain text local lyrics only.
- **Status:** ⚠️ Partial (LRC/Sync/Bookmarks work; TTML, Chapters UI, and LRCLIB fetch are unimplemented)

### 4.8 Tag Editor, Batch Tagging, Smart Playlists & M3U8 Playlists
- **Summary:** Metadata editing (DB + binary MP3/FLAC file write-back), rule-based Smart Playlists, and M3U/M3U8 import/export.
- **User Behavior:** Edit track title/artist/album/genre/year/track number (`TagEditorSheet`) or batch-edit artist/album/genre/year (`BatchTagEditorSheet`), optionally patching the underlying MP3 (ID3v2.3) or FLAC (Vorbis Comment) file with `MediaStore.createWriteRequest` consent flow. Create/edit rule-based Smart Playlists (`SmartPlaylistBuilderSheet`) plus built-in smart views (Never Played, Forgotten Favourites, Long Tracks, Top Played, Recently Played). Export playlists to `.m3u8` and import `.m3u`/`.m3u8`.
- **Files Involved:** `data/scan/AudioTagWriter.kt`, `data/playlists/M3uPlaylistCodec.kt`, `library/SmartPlaylistEngine.kt`, `ui/components/{TagEditorSheet,BatchTagEditorSheet}.kt`, `ui/screens/{SmartPlaylistBuilderSheet,SmartPlaylistConditionEditor}.kt`, `ui/viewmodel/{TagEditorCoordinator,LibraryImportExportCoordinator}.kt`.
- **Data / APIs:** `AudioBinaryTagPatcher`, `MediaStore.createWriteRequest`, `SmartPlaylistDao`, `PlaylistDao`.
- **Edge Cases & Limitations:** File write-back supports **MP3 and FLAC only**; other formats (M4A, OGG, OPUS, WAV) save edits to the Room DB only and return `TagWriteResult.Unsupported`. Artwork cover editing inside the tag editor is not implemented; `TrackTagEntity` / `TrackMoodEntity` DAOs exist but lack standalone browse tabs.
- **Status:** ✅ Working (MP3/FLAC tag write + Smart Playlists + M3U8; other audio codecs DB-only)

### 4.9 Duplicate Finder
- **Summary:** Scans normalized title + artist groups to surface duplicate tracks and reclaimable storage.
- **User Behavior:** Inspect duplicate groups sorted by reclaimable bytes, track count, or title; auto-select lower-quality/duplicate copies; preview file paths/bitrates; and delete selected duplicates using OS storage consent.
- **Files Involved:** `ui/screens/{DuplicatesScreen,DuplicatesComponents}.kt`, `data/scan/StorageDeleteHelper.kt`, `data/db/Daos.kt` (`dupGroups`).
- **Data / APIs:** Room `tracks` (`normTitle`, `normArtist`, `sizeBytes`).
- **Edge Cases & Limitations:** Queries top 200 duplicate groups (`LIMIT 200`) and relies on exact `normTitle` + `normArtist` equality.
- **Status:** ✅ Working

### 4.10 Dual Backup & Restore Engine (Classic + Full Archive)
- **Summary:** Portable favourites folder export/import plus SHA-256-verified `.musicbackup`/`.wav`-wrapped ZIP archive backup & restore.
- **User Behavior:**
  - **Classic Backup (`BackupTabs`):** Export `pulseplayer.favorites.json` (v1 format) + audio files into `Music/Pulse Player/`, or export JSON-only; import from folder/JSON/Downloads with fuzzy track match preview (`MERGE` or `REPLACE`).
  - **Full Archive (`BackupArchiveTab`):** Export/inspect/restore `.musicbackup` ZIP archives (and `.wav`-named ZIP compatibility archives via magic-byte sniffing) across 5 categories (`FAVORITES`, `PLAYLISTS`, `STATISTICS`, `SETTINGS`, `MUSIC_TAGS`) with `MERGE` or `REPLACE_SELECTED_CATEGORIES` conflict modes and unmatched-track reports.
- **Files Involved:** `data/backup/{ArchiveBackupService,ArchiveRestoreService,ArchiveValidator,BackupModels,Compat*,JsonStream,TrackMatchResolver}.kt`, `data/favorites/{FavoritesCodec,FavoritesMatcher,FavoritesRepository}.kt`, `ui/screens/{BackupScreen,BackupTabs,BackupArchiveTab,BackupDialogs}.kt`, `ui/viewmodel/LibraryBackupCoordinator.kt`.
- **Data / APIs:** `ZipInputStream`/`ZipOutputStream`, SHA-256 `MessageDigest`, Room transactions, `SettingsStore`, `HistoryWriter`.
- **Edge Cases & Limitations:** Enforces ZIP-slip path validation and archive size/entry thresholds in `ArchiveValidator`.
- **Status:** ✅ Working

### 4.11 Listening Insights, Multi-Range Recap, History Manager & Local Discovery
- **Summary:** Play history analytics across Day/Week/Month/Your Year/Custom date ranges, current & all-time best listening streaks, circadian rhythm & top genres, shareable PNG recap cards, editable history manager, manual play logging, offline external scrobble import, and 100% offline personalized discovery mixes.
- **User Behavior:** View `ForYouScreen` summary tiles, discovery carousels (**Smart Tracks**, **Daily Mix**, **Lost Memories**, **Underrated Gems**) with `"Why this track?"` info dialogs (`WhyThisTrackDialog`), and `RecapScreen` dashboards across **Day**, **Week**, **Month**, **Your Year**, and **Custom** (`DateRangePicker` + quick presets) showing current/best streaks, activity charts, top tracks/artists/genres, and `FileProvider` PNG card sharing. Open **Similar tracks & why** (`SimilarTracksDialog`) from `TrackMenuSheet`. Manage **Personalized Recommendations** and **Reset Recommendation Signals** in `SettingsScreen` → `History & Statistics`, or open `ListeningHistoryScreen` to filter plays by origin (`LIVE`, `MANUAL`, `SPOTIFY`, `LAST.FM`, `LISTENBRAINZ`, `YOUTUBE`), log manual plays (`ManualPlayDialog`), delete entries, and import external scrobble files offline via SAF (`OpenDocument`).
- **Files Involved:** `library/{RecapAggregator,RecommendationEngine,TrackSimilarityEngine}.kt`, `playback/{SessionTracker,HistoryWriter,ExternalHistoryParser}.kt`, `ui/viewmodel/{HistoryCoordinator,RecommendationCoordinator}.kt`, `ui/screens/{ForYouScreen,ForYouDiscoverySections,RecapScreen,RecapCards,RecapRangeAndYearCards,RecapChartsAndShare,ListeningHistoryScreen}.kt`, `ui/components/{ListeningHistoryDialogs,RecommendationDialogs}.kt`.
- **Data / APIs:** Room `play_events` (`StatsDao`), `track_meta` (`TrackMetaDao`), `track_tags` (`TrackTagDao`), `SettingsStore` (`personalizationEnabled`, `personalizationResetAtMs`), `FileProvider` (`${applicationId}.files`), SAF `ActivityResultContracts.OpenDocument`.
- **Edge Cases & Limitations:** Uses `SessionTracker` crash-recovery checkpoints (`SharedPreferences("pulse_session_tracker")`) to avoid losing in-progress listening sessions. `HistoryWriter` enforces Invariant `C5` (sole non-live writer of `play_events`, deduplicating by `(trackId, playedAtMs)`). Import file reads are bounded to 25 MB on `Dispatchers.IO`. Clearing recommendation signals advances `personalizationResetAtMs` non-destructively without deleting permanent `play_events`.
- **Status:** ✅ Working

### 4.12 Home-Screen Widget, Quick Settings Tile, Shortcuts & Android Auto
- **Summary:** System-level playback surfaces outside the main activity.
- **User Behavior:** Add resizable Jetpack Glance widget (`2×2` compact, `4×1` bar, `4×2` expanded with artwork, progress bar, favorite toggle, prev/play/next); toggle playback from Android Quick Settings tile; long-press launcher icon for `Shuffle All`, `Search`, `Favourites`, and `Resume`. Browse/play library via Media3 `MediaLibraryService` tree.
- **Files Involved:** `ui/widget/{PlayerWidget,PlayerWidgetReceiver,WidgetStateStore}.kt`, `playback/{PulseQuickTileService,MediaLibraryTreeResolver}.kt`, `system/LauncherShortcuts.kt`, `res/xml/{player_widget_info,shortcuts,automotive_app_desc}.xml`.
- **Data / APIs:** Glance `AppWidget`, `ShortcutManagerCompat`, `TileService`, `MediaLibrarySession`.
- **Edge Cases & Limitations:** Widget favorite button updates DB + dispatches `ACTION_TOGGLE_FAVORITE` + triggers `PlayerWidget().updateAll()`. Manifest declares `automotive_app_desc.xml` and `MediaLibraryTreeResolver` implements browse/search callbacks, yet `Capabilities.androidAutoAvailable` returns `Unsupported("Android Auto integration is not yet implemented")`.
- **Status:** ⚠️ Partial (Widget, Tile & Shortcuts ✅ Working; Android Auto browse tree built but marked unsupported in `Capabilities`)

### 4.13 Optional AI Lab (Transcribe & Music Studio)
- **Summary:** Gated Gemini REST features to transcribe local tracks into lyrics or generate MP3 instrumentals via Lyria.
- **User Behavior:** Enable **Online features** in Settings (and disable Offline-only mode), save a personal Gemini API key (`SettingsScreen` or key icon in `TranscribeScreen` / `GenerateMusicScreen`), then either transcribe a selected local track into editable/synced lyrics or generate a music track saved to `filesDir/ai_music/` and indexed in Room.
- **Files Involved:** `net/{NetworkGateway,FullNetworkGateway,NetworkGatewayFactory}.kt`, `ui/viewmodel/AiLabCoordinator.kt`, `ui/screens/{TranscribeScreen,TranscribeSections,GenerateMusicScreen,GenerateMusicSections,GenerateMusicWidgets}.kt`.
- **Data / APIs:** Direct OkHttp POST to `https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey`.
- **Edge Cases & Limitations:**
  - Read the whole audio file into memory and Base64-encodes it (`audioFile.readBytes()`) for transcription — large WAV/FLAC files risk `OutOfMemoryError` or payload limits.
  - `FullNetworkGateway` currently hardcodes `"gemini-3.5-transcribe"` (fallback `"gemini-3.8-flash"`) and `"lyria-3-clip-preview"` / `"lyria-3-pro-preview"` (`⚠️ UNCLEAR — verify` whether these model identifiers are valid on the public `generativelanguage.googleapis.com/v1beta` endpoint vs requiring updates or Server-Side/Firebase AI Logic).
  - Requires manual user API key entry (`SettingsStore.effectiveGeminiApiKey()` returns `""` if blank; `metadata.json` lists `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API`, unused by `FullNetworkGateway`).
- **Status:** ⚠️ Partial (Gated UI/persistence wired; depends on user API key, unchunked Base64 upload, and model ID validity)

### 4.14 Remote Sources & Offline Cache (Schema Foundation Only)
- **Summary:** Database schema entities/DAOs for Subsonic, Jellyfin, WebDAV, SMB sources and local track cache.
- **User Behavior:** None — no user-facing UI or networking clients exist for remote servers yet.
- **Files Involved:** `data/db/Entities.kt` (`SourceEntity`, `CacheEntryEntity`), `MetadataAndFeatureDaos.kt` (`SourceDao`).
- **Status:** ⚠️ Partial (Schema v4 foundation only; no UI or client implementation)

---

## 5. UI / UX

### Screen & Overlay Inventory

| Screen / Destination | File | Purpose & Key Elements |
| --- | --- | --- |
| `Screen.Home` | `ui/screens/HomeTabsScreen.kt` | `HorizontalPager` hosting configurable tabs: `ForYouScreen`, `SongsScreen`, `PlaylistsScreen`, `FoldersScreen`, `AlbumsScreen`, `ArtistsScreen`. |
| `Screen.Detail(kind, key)` | `ui/screens/DetailScreen.kt`, `DetailScreenSections.kt` | Unified detail page for `album`, `artist`, `folder`, `playlist`, `smart_custom`, `genre`, `decade`, `system` (`favorites`, `not_favorites`, `never_played`, `forgotten_favorites`, `long_tracks`, `top_played`, `recently_played`, `missing`). Side-by-side split on expanded tablets (`>= 840dp`). |
| `NowPlayingScreen` (Overlay) | `ui/screens/NowPlayingScreen.kt` | Full-screen modal player overlay supporting 17 layouts, Predictive Back animation, swipe-down dismiss, double-tap seek, lyrics toggle, and `SeekBar`. |
| `NowPlayingPanel` (Docked) | `ui/screens/NowPlayingAtmosphericHost.kt` / `AppShell.kt` | Persistent right-hand player pane (`320dp–420dp`) on `Expanded` screens. |
| `DrivingModeOverlay` | `ui/screens/DrivingModeOverlay.kt` | High-contrast, extra-large touch-target player overlay with optional keep-screen-on (`FLAG_KEEP_SCREEN_ON`). |
| `OnboardingOverlay` | `ui/screens/OnboardingOverlay.kt` | Multi-step first-launch wizard guiding theme pick, audio permission grant, and SAF folder selection. |
| `Screen.Settings` | `ui/screens/SettingsScreen.kt` + `Settings*Section.kt` | Searchable & category-filtered settings (`ALL`, `APPEARANCE`, `LIBRARY`, `PLAYBACK`, `TOOLS`, `SYSTEM`). |
| `Screen.Equalizer` | `ui/screens/EqualizerScreen.kt` + `EqualizerSections.kt` | Master FX toggle, 5/10-band EQ sliders, presets, Bass/Virtualizer/Reverb, Limiter, Mono, Balance, Device DSP rules, signal path badge. |
| `Screen.SkinTheme` | `ui/screens/SkinThemeScreen.kt` | Theme mode, Color source, seed color picker, 24 skins grid, procedural/gallery wallpapers. |
| `Screen.Customize` / `PlayerTheme` | `ui/screens/PlayerCustomizeScreen.kt`, `Customize*Tab.kt`, `PlayerThemeScreen.kt` | 3-tab studio (`Appearance`, `Layouts`, `Buttons`) with live `PlayerStagePreview` & `SurfaceAndLibraryPreviews`. |
| `Screen.Backup` | `ui/screens/BackupScreen.kt`, `BackupTabs.kt`, `BackupArchiveTab.kt` | Classic folder/JSON favourites transfer + Full `.musicbackup`/`.wav` archive export/inspect/restore. |
| `Screen.Recap` | `ui/screens/RecapScreen.kt`, `RecapCards.kt`, `RecapChartsAndShare.kt` | Listening stats dashboard, streaks, charts, and shareable summary card. |
| `Screen.Search` | `ui/screens/SearchScreen.kt`, `SearchResultSections.kt` | Live scoped search (`All`, `Songs`, `Artists`, `Albums`, `Folders`, `Favourites`) + clearable recent searches. |
| `Screen.Duplicates` | `ui/screens/DuplicatesScreen.kt`, `DuplicatesComponents.kt` | Normalized duplicate groups, storage savings, multi-select deletion. |
| `Screen.ExcludedFolders` | `ui/screens/ExcludedFoldersScreen.kt` | View and remove excluded directory paths. |
| `Screen.RecycleBin` | `ui/screens/RecycleBinScreen.kt`, `RecycleBinCards.kt` | Soft-deleted tracks with size summary, restore, and permanent OS delete. |
| `Screen.Transcribe` | `ui/screens/TranscribeScreen.kt`, `TranscribeSections.kt` | Pick local track + prompt to generate/edit/save lyrics via Gemini API. |
| `Screen.GenerateMusic` | `ui/screens/GenerateMusicScreen.kt`, `GenerateMusicSections.kt` | Prompt + inspirations + Lyria model selector (`clip`/`pro`) + generated track library list. |
| **Modal Sheets & Dialogs** | `AppShell.kt`, `Sheets.kt`, `PulseNavigationBarsAndDialogs.kt`, `DiagnosticsDialog.kt` | `QueueSheet`, `SleepSheet`, `AudioControlsSheet`, `SortFilterBottomSheet`, `AddToPlaylistSheet`, `BatchAddToPlaylistSheet`, `TrackMenuSheet`, `CreatePlaylistDialog`, `ImportPreviewDialog`, `SongDetailsDialog`, `TagEditorSheet`, `BatchTagEditorSheet`, `PlayerLayoutBottomSheet`, `SmartPlaylistBuilderSheet`, `OutputRouteSheet`, `DiagnosticsDialog`, `CrashRecoveryAlertDialog`. |

### Design System, Colors, Typography & Spacing

- **Design Tokens (`ui/theme/Color.kt` & `Theme.kt`):** Centralized `PulseTokens` (`Dark`, `Amoled`, `Light`) provided via `LocalPulseTokens`, alongside `MaterialTheme.colorScheme`.
  - **Core Dark Surfaces:** `Bg = #121318`, `Surface = #1A1B22`, `Elevated = #242630`, `Outline = #363947`, `Black = #000000` (AMOLED primary), `Amoled Secondary = #0D0E12`.
  - **Core Light Surfaces:** `bgPrimary = #F7F5FC`, `bgSecondary = #FFFFFF`, `bgElevated = #EEEAF7`, `textPrimary = #181523`, `textSecondary = #524C63`.
  - **Brand & Semantic Accents:** `StudioAmber = #F2A93B` (dark default), `StudioAmberLight = #9A5D00`, `Cyan = #00C3FF`, `Violet = #9B7BFF`, `Magenta = #FF2A6D`, `Mint = #3DDC97`, `Orange = #FF9500`, `Error = #FF647C`, `ActiveAmberDark = #D4AF37`, `ActiveAmberOnLight = #8A6D00` (contrast-tested on `#F9F9FB` via `AmberContrastTest.kt`).
  - **Dynamic Accent Safety:** `normalizeAccentForMode()` lifts dark-surface accents and deepens light-surface accents for readable contrast across `ARTWORK_DRIVEN`, `CUSTOM_SEED`, `PULSE_PALETTE`, and API 31+ `MATERIAL_YOU`.
- **Skins (`Skins` list in `Color.kt`):** 24 built-in skins (`studio_amber`, `plum`, `aurora`, `afterglow`, `ocean`, `sunrise`, `forest`, `mono`, `amoled`, `neon`, `candy`, `lava`, `pixel_material`, `namida_amber`, `namida_neon`, `atmospheric_mist`, `dark_plum`, `light_warm`, `expressive_mat`, `monochrome`, `daylight_mist`, `soft_lavender`, `sky_studio`, `botanical_sage`).
- **Typography (`ui/theme/Type.kt`):** Local `.ttf` font families bundled in `app/src/main/res/font/`:
  - `PlusJakartaSansFamily` (`plus_jakarta_sans.ttf`) — Modern Sans display & labels
  - `PlayfairDisplayFamily` (`playfair_display.ttf`) — Editorial Serif display
  - `InterFamily` (`inter.ttf`) — Body text across presets
  - `JetBrainsMonoFamily` (`jetbrains_mono.ttf`) — Technical preset & `TabularMono` (`fontFeatureSettings = "tnum"`) for timestamps, bitrates, and timers.
- **Shapes & Spacing:** `PulseTheme` scales M3 `Shapes` dynamically from `cornerRadiusDp` (`0..32`, default `16.dp`). Standard 8dp grid (`4/8/12/16/24 dp`), `LocalListDensity` (`0=Compact`, `1=Normal`, `2=Comfortable`), and `LocalBottomOverlayPadding` so scrollable lists clear the floating `MiniPlayer`, `PulseBottomBar`, and gesture navigation bar.

### Navigation, Responsiveness, Accessibility & Motion

- **Navigation Model:** Custom `ArrayDeque<Screen>` backstack inside `NavigationStateCoordinator` rendered via `AnimatedContent` (directional horizontal slide+fade transitions respecting `LocalReducedMotion`), paired with `ModalNavigationDrawer` (gesture-enabled on `For you` tab on phones), `PulseBottomBar` (on `Compact` home screen), `PulseRail` (on `Medium`/`Expanded` widths), and `BackHandler`/`PredictiveBackHandler`.
- **Responsive Breakpoints (`WindowSizeClass`):**
  - `Compact` (`< 600dp`): Drawer + Bottom Bar + MiniPlayer + full-screen `NowPlayingScreen`.
  - `Medium` (`600–839dp`): Left `PulseRail` + wider content + MiniPlayer.
  - `Expanded` (`>= 840dp`): `PulseRail` + docked right `NowPlayingPanel` (`320–420dp`) + split-pane `DetailScreen` (and at `>= 1120dp`, `NowPlayingPanel` stays docked even inside `DetailScreen`).
- **Accessibility & Input:** Interactive controls enforce `>= 48.dp` touch targets (`heightIn(min = 48.dp)` / `size(48.dp)`), explicit `contentDescription` & `stateDescription` semantics (e.g., `formatSeekAccessibilityDescription`), `testTag` modifiers on primary controls, and haptic feedback (`HapticFeedbackType.TextHandleMove`) on seekbar detents and gestures.
- **Animations & Reduced Motion:** `LocalReducedMotion` collapses transitions to fast `100–120ms` fades and stops continuous procedural canvas / visualizer animations (`StarField`, `WavesCanvas`, `MountainSunset`, `AtmosphericBackground`, `WavyMusicSlider`, `NowPlayingSpectrumVisualizer`).

---

## 6. Data & State

### Room Database Schema (`PulseDb`, `version = 7`, `pulse.db`)

Defined in `app/src/main/java/com/pulse/player/data/db/Entities.kt` and `PulseDb.kt` (with migrations `1→2`, `2→3`, `3→4`, `4→5`, `5→6`, `6→7` and automatic `backupDatabaseBeforeMigration`):

| Table | Primary Key | Key Columns / Purpose | Wiring Status |
| --- | --- | --- | --- |
| `tracks` | `id: String` (`ms:*`/`saf:*`/`copy:*`/`gen:*`) | `uri`, `displayName`, `title`, `artist`, `album`, `albumArtist`, `durationMs`, `sizeBytes`, `mimeType`, `folderPath`, `dateAddedMs`, `dateModifiedMs`, `trackNumber`, `year`, `normTitle`, `normArtist`, `normAlbum`, `available`, `dataPath`, `scanGen`, `sourceType`, `stableId`, `volumeId`, `folderUri`, `genre`, `genresRaw`, `albumArtistNorm`, `bitrate`, `sampleRate`, `bitDepth`, `codec`, `replayGainTrackDb`, `replayGainAlbumDb`, `bpm`, `language`, `hasEmbeddedLyrics` | ✅ Active |
| `tracks_fts` | `rowid` (`@Fts4`) | Content-synced FTS4 virtual table over `title`, `artist`, `album`, `genre`, `folderPath` | ✅ Active |
| `scan_seen` | `id: String` | Transient IDs observed during active scan reconciliation | ✅ Active |
| `favorites` | `trackId: String` | `addedAtMs: Long` | ✅ Active |
| `recycle_bin` | `trackId: String` | `trashedAtMs: Long` (hides tracks from `TrackDao.VISIBLE`) | ✅ Active |
| `playlists` | `id: Long` (auto) | `name`, `createdAtMs`, `sortKey`, `sortOrder` | ✅ Active |
| `playlist_tracks` | `(playlistId, trackId)` | `position: Int`, `addedAtMs: Long` | ✅ Active |
| `play_events` | `id: Long` (auto) | `trackId`, `playedAtMs` (unique index on `(trackId, playedAtMs)`), `listenedMs`, `completed`, `zoneId`, `monthKey`, `playedFraction`, `wasSkipped`, `speedAvg`, `counted`, `origin` | ✅ Active |
| `lyrics` | `trackId: String` | `text`, `synced`, `importedAtMs`, `source` (`IMPORT`/`EMBEDDED`/`ONLINE`), `format` (`LRC`/`TTML`/`PLAIN`/`WORD_LRC`) | ✅ Active |
| `track_tags` | `(trackId, tag)` | User-defined per-track tags | ⚠️ DAO exists, minimal UI |
| `track_moods` | `(trackId, mood)` | Per-track mood labels | ⚠️ DAO exists, no dedicated UI |
| `track_meta` | `trackId: String` | `rating: Int (0–5)`, `language: String`, `note: String` | ⚠️ Used by Smart Playlists/DAO |
| `track_audio_profile` | `trackId: String` | `speed`, `pitchSemitones`, `gainDb`, `eqJson`, `presetId` | ⚠️ Partial / DAO exists |
| `bookmarks` | `id: Long` (auto) | `trackId`, `positionMs`, `label`, `createdAtMs` | ✅ Active |
| `chapters` | `(trackId, startMs)` | `title: String` | ⚠️ Schema only |
| `saved_queues` | `id: Long` (auto) | `name`, `createdAtMs`, `currentIndex`, `positionMs` | ✅ Active |
| `saved_queue_items` | `(queueId, position)` | `trackId: String` | ✅ Active |
| `smart_playlists` | `id: Long` (auto) | `name`, `rulesJson`, `createdAtMs`, `sortKey`, `sortOrder`, `limitCount` | ✅ Active |
| `artist_images` | `artistNorm: String` | `url`, `filePath`, `fetchedAtMs`, `source` | ⚠️ Schema/DAO only |
| `sources` | `id: String` | `type` (`SUBSONIC`/`JELLYFIN`/`WEBDAV`/`SMB`), `name`, `baseUrl`, `authRef`, `enabled`, `lastSyncMs` | ⚠️ Schema/DAO only |
| `cache_entries` | `trackId: String` | `filePath`, `bytes`, `priority`, `lastUsedMs` | ⚠️ Schema only |
| `waveforms` | `trackKey: String` | `peaksBlobPath`, `version` | ⚠️ Schema/DAO only |

### DataStore & File Caches

- **DataStore (`"pulse_settings"` in `SettingsModelsAndKeys.kt` & `SettingsStore.kt`):** Stores 60+ keys covering theme/skin/player/button layout, accent/seed color, corner radius, typography, seekbar style, wallpaper path, hidden player elements, home tab order, For You layout, queue snapshot (`queue_ids`, `queue_index`, `queue_pos`), excluded folders, persisted SAF URIs, artist split settings, custom sound profiles JSON, device DSP rules JSON, ReplayGain/crossfade/EQ flags, recent searches JSON, backup timestamp JSON, `gemini_api_key`, and online/offline gates (`onlineFeaturesEnabled` default `false`, `offlineOnlyMode` default `false`).
- **SharedPreferences:** `"widget_state"` (`WidgetStateStore.kt`) and `"pulse_session_tracker"` (`PlaybackEngine.kt`).
- **Internal File Caches:**
  - `cacheDir/art_cache/` (`ArtworkLoader.kt` disk bitmap cache, trimmed on startup & `onTrimMemory`), `cacheDir/widget_art.png`
  - `BlurCache` in-memory blurred artwork cache (`onTrimMemory` cleared)
  - `filesDir/ai_music/lyria_*.mp3`, `filesDir/pulse_crash_logs.json`, `filesDir/pulse_error_logs.json`
  - `Music/Pulse Player/pulseplayer.favorites.json` + copied audio files (Classic Backup)

### External API Calls (`FullNetworkGateway.kt`)

| Method | Endpoint | Request Payload | Response Handling | Gate / Auth |
| --- | --- | --- | --- | --- |
| `POST` | `https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-transcribe:generateContent?key={apiKey}` (fallback `gemini-3.8-flash`) | JSON `{ contents: [{ parts: [{ inlineData: { mimeType, data: Base64 } }, { text: prompt }] }] }` | Extracts concatenated `candidates[0].content.parts[*].text` into `TranscriptionResult` | Requires `onlineFeaturesEnabled == true`, `offlineOnlyMode == false`, non-blank `geminiApiKey` |
| `POST` | `https://generativelanguage.googleapis.com/v1beta/models/{lyria-3-clip-preview \| lyria-3-pro-preview}:generateContent?key={apiKey}` | JSON `{ contents: [{ parts: [{ text: prompt }] }] }` | Extracts `parts[*].text` + Base64 `inlineData.data` saved as `filesDir/ai_music/lyria_<ts>.mp3` and upserted to Room | Same runtime switches + `geminiApiKey` |

### State Management & Permissions

- **State Containers:** Unidirectional `StateFlow` / `MutableStateFlow` in `PlayerController` (`PlaybackUiState`, `position`, `queue`), `LibraryScanner` (`ScanState`), and the 12 `MainViewModel` coordinators using `SharingStarted.WhileSubscribed(5000)`. Screen scroll positions (`LazyListState`/`LazyGridState`) are LRU-cached in `NavigationStateCoordinator` (`24` lists, `12` grids).
- **Manifest Permissions (`AndroidManifest.xml`):**
  - Runtime-requested: `READ_MEDIA_AUDIO` (API 33+) or `READ_EXTERNAL_STORAGE` (maxSdk 32), `POST_NOTIFICATIONS` (where applicable), `WRITE_SETTINGS` (when user sets a track as ringtone via `RingtoneHelper`), `MediaStore.createWriteRequest` / `createDeleteRequest` `IntentSender` flows (API 30+), and `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion="28"`).
  - Install-time: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK`, `MODIFY_AUDIO_SETTINGS`, `INTERNET`, `ACCESS_NETWORK_STATE`.
  - No `MANAGE_EXTERNAL_STORAGE` and no `RECORD_AUDIO` permission (`D07`, `D09`).

---

## 7. How to Run / Build / Test / Deploy

### Prerequisites
- JDK 17+
- Android SDK 35 (`compileSdk = 35`, `minSdk = 26`)
- Gradle 8.10+ (or local wrapper `./gradlew` / `.\gradlew.bat`; **in the AI Studio cloud container, invoke `gradle` directly — do not use `./gradlew`**)

### Key Commands

```bash
# Compile Kotlin debug sources (standard local check)
./gradlew :app:compileDebugKotlin

# Compile inside AI Studio container (no wrapper)
gradle :app:compileDebugKotlin

# Build Debug APK
gradle :app:assembleDebug

# Run full JVM Unit Test Suite (72 test files)
gradle :app:testDebugUnitTest

# Run a single unit test class
gradle :app:testDebugUnitTest --tests "com.pulse.player.playback.SeekGuardTest"

# Build Release APK (uses preconfigured debug.keystore in app/build.gradle.kts)
gradle :app:assembleRelease
```

### Environment & Signing Configuration
- `app/build.gradle.kts` binds both `debug` and `release` `signingConfigs` to `${rootDir}/debug.keystore` (generated/maintained from `debug.keystore.base64` by the build environment). Do **not** alter `signingConfigs` or `debug.keystore*`.
- Release minification (`isMinifyEnabled`) is currently `false` in `app/build.gradle.kts`.
- No `.env` or server config is required to build or run offline; optional Gemini AI features read `SettingsKeys.geminiApiKey` configured in-app via Settings / AI Lab dialogs.

---

## 8. Conventions & Code Style

- **Kotlin Style:** `kotlin.code.style=official` (`gradle.properties`), `android.nonTransitiveRClass=true`, `android.useAndroidX=true`.
- **Modularity & Coordinator Splitting:** Feature screens and ViewModels are intentionally split into focused sub-files (`*Sections.kt`, `*Cards.kt`, `*Dialogs.kt`, `*Coordinator.kt`, `MetadataAndFeatureDaos.kt`, `PlaylistAndStatsDaos.kt`) to keep files manageable (~100–450 lines).
- **Compose Stability & Performance:** Core UI models (`Track`, `PlaybackUiState`, `SoundProfile`, `DeviceDspRule`, `RecycledTrackItem`, sealed UI states) are annotated `@Immutable`; UI observes flows via `collectAsStateWithLifecycle()` with `distinctUntilChanged()` slices where only `mediaId`/`isPlaying` is needed.
- **No Hardcoded Colors in Screens:** Always consume `MaterialTheme.colorScheme`, `LocalPulseTokens.current`, or `LocalAccent.current`.
- **UI Identification & Accessibility:** Primary interactive buttons, tabs, bars, and seek toggles declare `Modifier.testTag("<snake_case_name>")`, minimum `48.dp` touch targets, and explicit `contentDescription` / `stateDescription`.
- **Database Safety:** Large batch queries use `DAO_PAGE_SIZE = 250` pagination (`loadDaoPages` / `byIds` chunking) to stay well within SQLite bind parameter and `CursorWindow` limits; schema JSONs are exported to `app/schemas/` via KSP.
- **Zero-Dead-Ends & Capability Gating (`Capabilities.kt`):** Hardware-dependent features check `AudioEffect.queryEffects()` / `Build.VERSION.SDK_INT` and disable or explain unsupported capabilities rather than crashing.
- **Strict Boundary Rules (`docs/DECISIONS.md`):**
  - Only `AudioTransitionController` writes `exo.volume`.
  - Only `SessionTracker` (live) and `HistoryWriter` (imported/manual) insert into `play_events`.
  - Never request `MANAGE_EXTERNAL_STORAGE` or `RECORD_AUDIO`.

---

## 9. Known Issues, TODOs & Tech Debt

- **TODO / FIXME / HACK Comments:** Grep across `app/src/main` shows **0** `TODO`, `FIXME`, or `HACK` comments.
- **Documentation vs Gradle Flavor Drift (`app/build.gradle.kts` vs `README.md` / `docs/DECISIONS.md`):**
  - `README.md` and `docs/DECISIONS.md` (`D01`) describe `offline` (no `INTERNET` permission) and `full` Gradle product flavors, 12 player layouts, and 15 skins.
  - Actual code has **no `productFlavors`** (`INTERNET` is always declared in `AndroidManifest.xml`, `NETWORK_FEATURES_INCLUDED` is hardcoded `"true"`, and `NetworkGatewayFactory` unconditionally instantiates `FullNetworkGateway`), **17** player layouts (`PlayerLayoutMode`), and **24** skins (`Color.kt`).
- **Decision `D08` vs Implementation Drift (`PlaybackEngine.kt` / `AudioTransitionController.kt`):**
  - `docs/DECISIONS.md` (`D08`) specifies ReplayGain should apply inside an `AudioProcessor` gain stage rather than `player.volume`. Current implementation applies attenuation via `AudioTransitionController.setReplayGainScale` (`player.volume`) and positive boost via `LoudnessEnhancer`.
- **AI Lab Network Implementation Tech Debt (`FullNetworkGateway.kt`, `AiLabCoordinator.kt`):**
  - `transcribeAudio()` enforces a 20 MB inline limit (`MAX_INLINE_AUDIO_BYTES`) before Base64-encoding JSON payloads, so larger lossless FLAC/WAV tracks require a resumable Files API upload or downsampled/compressed chunking.
  - Model strings `"gemini-3.5-transcribe"`, `"gemini-3.8-flash"`, `"lyria-3-clip-preview"`, and `"lyria-3-pro-preview"` are hardcoded (`⚠️ UNCLEAR — verify` live API model availability/deprecation status).
  - User-supplied API key is sent via the `x-goog-api-key` request header (and scrubbed from failures), though still stored unencrypted in DataStore `SettingsKeys.geminiApiKey`. `metadata.json` lists `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API`, which is not used by `FullNetworkGateway`.
- **Half-Wired Schema v4 Entities & Android Auto Flag:**
  - Tables `sources`, `cache_entries`, `chapters`, `artist_images`, and `track_moods` exist in `PulseDb` v7 with no complete user-facing UI/sync flow yet (`waveforms` is now wired via `WaveformRepository` and `LocalTrackWaveformPeaks`).
  - `MusicPlaybackService` + `MediaLibraryTreeResolver` + `automotive_app_desc.xml` implement browse/search for external controllers, yet `Capabilities.androidAutoAvailable` still hardcodes `CapabilityState.Unsupported`.
  - `AudioBinaryTagPatcher` (`AudioTagWriter.kt`) handles MP3 and FLAC only; M4A/AAC/OGG/OPUS/WAV tag writes silently fall back to DB-only metadata.
- **Performance & Memory Notes:**
  - `SmartPlaylistEngine.evaluate()` loads `db.tracks().availableOnce()` and up to `10,000` `play_events` into memory per evaluation.

---

## 10. Open Areas for Improvement

### 🚀 New Feature Ideas (Grounded in Existing Foundations)
1. **Remote Music Sources UI & Client (`SourceEntity` / `CacheEntryEntity`):** Build the Subsonic/Jellyfin/WebDAV connector UI and streaming/offline-caching layer on top of the existing `sources` and `cache_entries` Room tables and `NetworkGateway` gate.
2. **Chapter Markers & Audiobook/Podcast Mode (`ChapterEntity`):** Expose chapter parsing (ID3 `CHAP` / MP4 `chpl`) and a chapter list inside `AudioControlsSheet`, building on the existing `chapters`, `bookmarks`, and `track_audio_profile` tables.
3. **Online Lyrics Fetch (LRCLIB) & Word-Synced / TTML Support:** Wire optional LRCLIB lookup through `NetworkGateway` (gated by `onlineFeaturesEnabled`) and parse `TTML` / `WORD_LRC` formats already declared in `LyricsEntity`.
4. **Audio-Reactive Visualizer (`VIS-01`, `VIS-03`, `VIS-08`):** Tap real-time PCM FFT/envelope levels inside an ExoPlayer `AudioProcessor` (no `RECORD_AUDIO`) to power bars/wave/circle/dots visualizers that pause automatically in Reduced Motion or Battery Saver.

### ✨ Existing-Feature Enhancements
5. **MP4/M4A & OGG/Opus Binary Tag Patching (`AudioTagWriter.kt`):** Extend `AudioBinaryTagPatcher` beyond MP3/FLAC (or integrate a vetted native TagLib binding per Decision `D11`) so tag edits persist to `.m4a` and `.ogg` files too.
6. **Tags, Moods & Ratings Browsing (`TrackTagEntity`, `TrackMoodEntity`, `TrackMetaEntity`):** Surface editable 1–5 star ratings, mood chips, and user tags in `TagEditorSheet`, `HomeTabsScreen` / `PlaylistsScreen`, and `SearchScreen`.
7. **Background Library Pre-Warming for Waveform Cache (`WaveformRepository`):** Optionally warm `WaveformRepository` peaks sequentially while idle/charging during library scans instead of purely on-demand during playback.

### 🎨 UI Polish Opportunities
8. **Artist Artwork Fetching & Persistence (`ArtistImageEntity`):** Display artist hero portraits on `ArtistsScreen` and `DetailScreen(kind="artist")` using local folder images or gated artwork lookup cached in `artist_images`.
9. **Live Layout & Preset Previews in `ThemePreviewCard`:** Render mini dynamic artwork/typography cards inside `PlayerThemeScreen` and `PlayerCustomizeScreen` reflecting the currently playing track rather than static placeholder notes.

### 🧭 UX Flow Improvements
10. **Immediate Min-Duration Re-Filtering:** Make changing `minDurationSec` / `minFileSizeKb` in Settings immediately re-apply active library filters cleanly (already triggers `playlist.scan()`) with instant progress feedback.
11. **Gradle Flavor / Build Isolation Alignment:** Either implement the `offline` and `full` `productFlavors` in `app/build.gradle.kts` (stripping `INTERNET` + OkHttp from the `offline` manifest/APK per Decision `D01`) or update `README.md` and `Capabilities.kt` so build docs and manifest match.

### 🐛 Likely Bug Fixes
12. **Resumable Files Upload / Chunking for Large Audio (`FullNetworkGateway.kt` / `AiLabCoordinator.kt`):** Replace inline Base64 upload (currently capped at 20 MB) with Gemini Files API resumable upload or downsampled/compressed chunking for long lossless FLAC/WAV tracks, and verify live model IDs (`gemini-3.5-transcribe` / `lyria-3-*`).
13. **Secure Keystore Storage for Optional API Keys (`SettingsStore`):** Move `SettingsKeys.geminiApiKey` from plaintext DataStore into an Android Keystore-encrypted secret store (`SEC-15`).

### ⚡ Performance & Code-Quality Wins
16. **True AudioProcessor ReplayGain Stage (`D08`):** Move ReplayGain attenuation out of `AudioTransitionController.setReplayGainScale` (`player.volume`) into an ExoPlayer float/PCM `AudioProcessor` gain stage to satisfy Decision `D08` cleanly and prevent headroom compression with crossfade fades.
17. **SQL-Side Smart Playlist & Similarity Queries (`SmartPlaylistEngine.kt`, `TrackSimilarityEngine.kt`):** Compute play counts via SQL aggregation in `StatsDao` rather than loading 10,000 `PlayEventEntity` rows per evaluation.
18. **Enable R8 Code Shrinking for Release (`app/build.gradle.kts`):** Configure `isMinifyEnabled = true` with verified `proguard-rules.pro` rules for Room/Media3/Glance/OkHttp to reduce release APK footprint.

---

## 11. Quick-Reference Cheat Sheet

| If you want to change… | Look at… |
| --- | --- |
| App name, package ID, SDK versions, dependencies | `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/src/main/res/values/strings.xml`, `metadata.json` |
| Permissions, services, intent filters, FileProvider | `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/` |
| Color palette, design tokens, or 24 Skins | `app/src/main/java/com/pulse/player/ui/theme/Color.kt`, `Theme.kt` |
| Fonts, typography presets, tabular numbers | `app/src/main/java/com/pulse/player/ui/theme/Type.kt`, `app/src/main/res/font/` |
| Top-level navigation, backstack, tablet split, sheets | `app/src/main/java/com/pulse/player/ui/screens/AppShell.kt`, `Screen.kt`, `ui/viewmodel/NavigationStateCoordinator.kt` |
| Player layouts (17 modes) & Now Playing UI | `app/src/main/java/com/pulse/player/ui/screens/NowPlayingScreen.kt`, `PlayerLayoutMode.kt`, `ui/themes/PlayerThemes.kt`, `ui/screens/layouts/*`, `ui/theme/{immersive,namida,pixel}/*` |
| Transport button presets (15 presets) | `app/src/main/java/com/pulse/player/ui/buttons/ButtonPresets.kt`, `ButtonArrangement.kt` |
| Seekbars, scrubbing, tooltips, haptics, waveforms | `app/src/main/java/com/pulse/player/ui/screens/SeekBarControls.kt`, `ui/components/{WaveformSeekBar,WavyMusicSlider}.kt`, `data/waveform/{WaveformExtractor,WaveformRepository}.kt`, `playback/PlaybackModels.kt` (`SeekPolicy`) |
| ExoPlayer lifecycle, crossfade, ReplayGain, sleep timer | `app/src/main/java/com/pulse/player/playback/{MusicPlaybackService,PlaybackEngine,PlayerController,AudioTransitionController,SleepTimerEngine}.kt` |
| Equalizer, Bass, Virtualizer, Mono, Limiter, Device DSP | `app/src/main/java/com/pulse/player/playback/{AudioFx,DspMath,AudioDeviceMonitor,MonoDownmixAudioProcessor}.kt`, `ui/viewmodel/PlaybackFxCoordinator.kt`, `ui/screens/EqualizerScreen.kt` |
| Room entities, FTS4, DAOs, migrations | `app/src/main/java/com/pulse/player/data/db/{Entities,PulseDb,Daos,MetadataAndFeatureDaos,PlaylistAndStatsDaos}.kt` |
| DataStore preferences & default values | `app/src/main/java/com/pulse/player/data/settings/{SettingsModelsAndKeys,SettingsStore,SettingsJsonCodecs}.kt` |
| Favourites, Recycle Bin & Playlists logic | `app/src/main/java/com/pulse/player/ui/viewmodel/PlaylistAndScanCoordinator.kt`, `library/SmartPlaylistEngine.kt`, `data/playlists/M3uPlaylistCodec.kt` |
| MediaStore / SAF library scanning & tag writing | `app/src/main/java/com/pulse/player/data/scan/{LibraryScanner,SafScanner,AudioTagWriter,ReplayGainTagReader,StorageDeleteHelper}.kt` |
| Classic & Full Archive Backup / Restore | `app/src/main/java/com/pulse/player/data/backup/*`, `data/favorites/*`, `ui/viewmodel/LibraryBackupCoordinator.kt` |
| Gemini AI Transcribe & Lyria Music Studio | `app/src/main/java/com/pulse/player/net/{NetworkGateway,FullNetworkGateway}.kt`, `ui/viewmodel/AiLabCoordinator.kt`, `ui/screens/{TranscribeScreen,GenerateMusicScreen}.kt` |
| Home-screen Glance Widget & Quick Settings Tile | `app/src/main/java/com/pulse/player/ui/widget/{PlayerWidget,WidgetStateStore}.kt`, `playback/PulseQuickTileService.kt`, `system/LauncherShortcuts.kt` |
| Privacy-first Error Log, crash recovery & diagnostics | `app/src/main/java/com/pulse/player/data/errorlog/*`, `data/{CrashLogStore,AppError}.kt`, `ui/screens/ErrorLogScreen.kt`, `ui/viewmodel/ErrorLogCoordinator.kt`, `ui/components/{DiagnosticsDialog,ErrorLogDetailAndExportSheets}.kt` |
| Listening history manager & offline scrobble import | `app/src/main/java/com/pulse/player/playback/{HistoryWriter,ExternalHistoryParser}.kt`, `ui/viewmodel/HistoryCoordinator.kt`, `ui/screens/ListeningHistoryScreen.kt`, `ui/components/ListeningHistoryDialogs.kt` |
| Local recommendations, explanations & personalization | `app/src/main/java/com/pulse/player/library/RecommendationEngine.kt`, `ui/viewmodel/RecommendationCoordinator.kt`, `ui/screens/ForYouDiscoverySections.kt`, `ui/components/RecommendationDialogs.kt` |
| Unit tests | `app/src/test/java/com/pulse/player/` (run with `gradle :app:testDebugUnitTest`) |

---

## How to Use This Document

Read **Sections 1–6** for complete architectural, UI, data, and feature context across Pulse Music Player, verify build/test commands in **Section 7**, then jump to **Section 10** (referencing **Section 9** and **Section 11**) to pick an improvement area and locate the exact files to modify.
