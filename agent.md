# Pulse Music Player — Repository Architecture & Developer Guide (`agent.md`)

> Self-contained technical reference for engineers and AI agents inspecting, debugging, or extending **Pulse Music Player**. All paths, versions, schemas, and behaviors below were verified directly against the repository at `versionName = "239.983.4"` (`versionCode = 3`, `PulseDb` `v7`, `241` main `.kt` files, `85` test `.kt` files).

---

## 1. Project Overview

- **App Name:** Pulse Music Player (`app/src/main/res/values/strings.xml`, `settings.gradle.kts`, `metadata.json`)
- **Application ID / Namespace:** `applicationId = "com.aistudio.pulseplayer.wvfykq"`, `namespace = "com.pulse.player"` (`app/build.gradle.kts`)
- **One-line Description:** A local-first Jetpack Compose Material 3 Android music player with Media3 playback, 17 player layouts, hardware DSP/EQ, real PCM waveform seeking, offline scrobble analytics/recommendations, verified archive backups, and optional gated Gemini / Nano Banana AI tools.
- **Long Description:** Pulse Music Player indexes local device audio via Android `MediaStore` and Storage Access Framework (`SAF`) directory trees into a 22-entity Room SQLite database (`pulse.db`, schema `v7`) featuring FTS4 full-text search, ReplayGain tag scanning, duplicate grouping, and a soft-delete Recycle Bin. Playback runs in a foreground Media3 `MediaLibraryService` (`MusicPlaybackService`) backed by `PlaybackEngine`, a primary `ExoPlayer` deck, an experimental secondary crossfade deck (`deckB`), hardware effects (`DynamicsProcessing` 10-band EQ/limiter on API 28+ or legacy `Equalizer`, `BassBoost`, `Virtualizer`, `PresetReverb`, `LoudnessEnhancer`), PCM `MonoDownmixAudioProcessor`, and `SpectrumTapAudioProcessor`. The Compose UI delivers 4 theme modes (including true-black AMOLED), 24 skins, 3 typography presets across 7 bundled local `.ttf` fonts, 17 Now Playing layouts, 15 transport button presets, adaptive phone/foldable/tablet layouts (`WindowSizeClass`), a responsive Glance widget (`2×2`, `4×1`, `4×2`), 6 Quick Settings tiles, launcher shortcuts, a privacy-sanitized offline Error Log, offline scrobble import + local recommendations, and three-format backup/restore (classic portable folder, legacy `.wav`-ZIP compatibility backups, and SHA-256-verified `.musicbackup` archives). Optional cloud studio tools (`FullNetworkGateway`: audio transcription, Lyria music generation, and Nano Banana 3 track cover art / wallpaper generation) are disabled by default behind `onlineFeaturesEnabled` and `offlineOnlyMode`.
- **Problem It Solves & Target Users:** Designed for Android listeners managing local audio files (MP3, FLAC, OGG, M4A, WAV, etc.) who want customizable playback, hardware-aware DSP, offline listening insights/streaks, and portable backups/migrations without ads, tracking, or mandatory accounts.
- **Current Stage:** Feature-complete **pre-release / production-candidate** codebase (`239.983.4`, `PulseDb v7`, `85` unit test files). Core local playback, scanning, customization, DSP, waveforms, error logging, history/recommendations, widgets/tiles, and backup/restore are working; several schema v4 foundation tables (`sources`, `cache_entries`, `chapters`, `artist_images`, `track_moods`), Android Auto gating, and multi-flavor Gradle splits remain partial or unimplemented (see Section 4 & Section 9).

### Repo Layout at a Glance

```text
/
├── agent.md                 # This self-contained architecture & developer guide
├── README.md                # High-level overview & local build commands
├── CHANGELOG.md             # Release notes (v1.0.0 baseline summary)
├── build.gradle.kts         # Root Gradle plugin declarations (AGP, Kotlin, Compose, KSP)
├── settings.gradle.kts      # Root project name ("Pulse Music Player") & :app module include
├── gradle.properties        # JVM args (-Xmx2048m), AndroidX, nonTransitiveRClass, Kotlin style
├── metadata.json            # AI Studio project identity ("Pulse Music Player")
├── debug.keystore.base64    # Signing keystore base64 seed (do not modify)
├── gradlew / gradlew.bat    # Gradle wrapper scripts (`gradle` binary preferred in container)
├── gradle/
│   ├── libs.versions.toml   # Version catalog (SDK versions, AGP, Kotlin, KSP, Media3, Room, Glance)
│   └── wrapper/             # Gradle wrapper JAR and properties
├── docs/
│   ├── DECISIONS.md         # Architectural invariants & design decisions (D01–D13)
│   ├── THIRD_PARTY_NOTICES.md # Open-source attributions
│   └── assets/favicon.svg   # Vector 5-bar Pulse waveform logo
└── app/
    ├── build.gradle.kts     # App dependencies, signingConfigs, JVM 17, KSP Room schema path
    ├── proguard-rules.pro   # R8/ProGuard rules (`isMinifyEnabled = false` on release)
    ├── schemas/             # Exported Room JSON schemas (`com.pulse.player.data.db.PulseDb/`)
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/         # 8 bundled JPEG studio images, adaptive vectors, mipmaps, 7 TTF fonts, XML
        │   └── java/com/pulse/player/
        │       ├── PulseApp.kt / MainActivity.kt
        │       ├── core/    # `flags/Capabilities.kt` & `error/ErrorFramework.kt`
        │       ├── data/    # Room DB/DAOs, DataStore, scanners, backup, favorites facade, lyrics, waveform, errorlog
        │       ├── library/ # Folder tree, artist parser, FTS/fuzzy search, smart playlists, recap, recommendations
        │       ├── net/     # `NetworkGateway` interface, offline stub & OkHttp Gemini/Lyria/NanoBanana client
        │       ├── playback/# Media3 service, ExoPlayer engine, AudioFx, DSP, history/session tracker, 6 QS tiles
        │       ├── system/  # Launcher shortcut parser & dynamic shortcut publisher
        │       └── ui/      # Compose theme/tokens, 17 player layouts, screens, sheets, ViewModel, Glance widget
        └── test/
            └── java/com/pulse/player/ # 85 JUnit 4 / Coroutines unit test files
```

---

## 2. Tech Stack

| Category | Technology / Library | Exact Version / Source | Notes |
| --- | --- | --- | --- |
| **Language** | Kotlin | `2.1.10` (`gradle/libs.versions.toml`) | Kotlin exclusively; JVM target `17` |
| **Android SDK** | `minSdk` / `compileSdk` / `targetSdk` | `26` / `35` / `35` (`libs.versions.toml`) | Edge-to-edge (`enableEdgeToEdge()`) + Predictive Back (`enableOnBackInvokedCallback="true"`) |
| **Build Tools** | AGP + KSP + Compose Plugin | AGP `8.8.2`, KSP `2.1.10-1.0.29` | Gradle Kotlin DSL (`.gradle.kts`); Compose Compiler plugin `2.1.10` |
| **UI & Styling** | Jetpack Compose + Material 3 | Compose BOM `2024.10.01` (`app/build.gradle.kts`) | `material3`, `material3-window-size-class`, `material-icons-extended`, `activity-compose:1.9.3` |
| **Audio Playback** | AndroidX Media3 | `1.5.1` (`media3-exoplayer`, `media3-session`, `media3-ui`) | `MediaLibraryService`, `ExoPlayer`, `MediaController`, custom `AudioProcessor`s |
| **Audio DSP / FX** | `android.media.audiofx` + `MediaCodec` | Platform SDK (`minSdk 26`, API 28+ `DynamicsProcessing`) | `DynamicsProcessing`, `Equalizer`, `BassBoost`, `Virtualizer`, `PresetReverb`, `LoudnessEnhancer`, `WaveformExtractor` |
| **Database** | AndroidX Room + KSP | `2.6.1` (`room-runtime`, `room-ktx`, `room-compiler`) | SQLite WAL mode, 4-thread executor, FTS4, exported JSON schemas (`v5`, `v7`) |
| **Preferences** | Jetpack DataStore Preferences | `1.1.1` (`datastore-preferences`) | `"pulse_settings"` DataStore + `"widget_state"` & `"pulse_session_tracker"` `SharedPreferences` |
| **Home Widgets** | Jetpack Glance | `1.1.1` (`glance-appwidget`, `glance-material3`) | Responsive `2×2`, `4×1`, `4×2` home-screen widget (`PlayerWidget`) |
| **Async & Lifecycle** | Kotlinx Coroutines + AndroidX Lifecycle | Coroutines `1.9.0`, Lifecycle `2.8.7` | `StateFlow`, `SharedFlow`, `collectAsStateWithLifecycle()`, `kotlinx-coroutines-guava` |
| **Networking** | OkHttp + Android `org.json` | OkHttp `4.12.0` | Isolated in `FullNetworkGateway` (`generativelanguage.googleapis.com`) |
| **Media & Graphics** | Core KTX, DocumentFile, Palette | Core `1.15.0`, DocumentFile `1.0.1`, Palette `1.0.0` | SAF scanning, album accent extraction, `ArtworkLoader` LRU+disk bitmap cache |
| **Testing** | JUnit 4 + Coroutines Test + `org.json` | JUnit `4.13.2`, `json:20240303`, `coroutines-test:1.9.0` | JVM unit tests under `app/src/test/`; `unitTests.isReturnDefaultValues = true` |
| **Formatting / Linting** | Kotlin official style + Android Lint | `kotlin.code.style=official` (`gradle.properties`) | `lint { abortOnError = false; checkReleaseBuilds = false }` in `app/build.gradle.kts` |

> **Flavor Documentation Drift Note:** `README.md` and `docs/DECISIONS.md` (`D01`) describe `offline` and `full` Gradle `productFlavors`, whereas `app/build.gradle.kts` defines **no `productFlavors` block** (`NETWORK_FEATURES_INCLUDED = true` in `defaultConfig` and `AndroidManifest.xml` always declares `INTERNET`). Network calls remain blocked at runtime unless `onlineFeaturesEnabled == true` and `offlineOnlyMode == false`.

---

## 3. Architecture

### High-Level Module & Data Flow

```text
+-----------------------------------------------------------------------------------+
|                                  UI Layer (Compose)                               |
|  MainActivity -> PulseTheme (Tokens/Typography/Motion/PowerSave) -> AppShell      |
|   ├── HomeTabsScreen (Pager: For you / Songs / Playlists / Folders / Albums / Artists)
|   ├── NowPlayingScreen (17 PlayerLayoutMode hosts, SeekBar, Lyrics & Tap-Sync)    |
|   ├── Secondary Screens (Detail, Search, Settings, Equalizer, Recap, Backup,      |
|   │     Customize, SkinTheme, Duplicates, ExcludedFolders, RecycleBin,            |
|   │     ErrorLog, ListeningHistory, Transcribe, GenerateMusic)                    |
|   └── System / Overlay Surfaces (Sheets, Dialogs, DrivingMode, Onboarding, Glance)|
+----------------------------------------+------------------------------------------+
                                         | collects StateFlows / invokes ViewModel actions
                                         v
+-----------------------------------------------------------------------------------+
|                          Presentation / Coordinator Layer                         |
|  MainViewModel -> MainViewModelCoordinators (15 domain coordinators)              |
|   ├── NavigationStateCoordinator   ├── PlaybackFxCoordinator                      |
|   ├── PlaylistAndScanCoordinator   ├── SettingsStateCoordinator                   |
|   ├── LibraryBrowserCoordinator    ├── TagEditorCoordinator                       |
|   ├── QueuePlaybackCoordinator     ├── SearchCoordinator                          |
|   ├── LibraryBackupCoordinator     ├── LibraryImportExportCoordinator             |
|   ├── LyricsBookmarkCoordinator    ├── AiLabCoordinator                           |
|   ├── ErrorLogCoordinator          ├── HistoryCoordinator                         |
|   └── RecommendationCoordinator                                                   |
+----------+------------------------+------------------------+----------------------+
           |                        |                        |
           v                        v                        v
+--------------------+  +-----------------------+  +-------------------------------+
|  Playback Layer    |  |   Data & Library      |  |    Optional Network Boundary  |
|  PlayerController  |  |  PulseDb (Room v7)    |  |  NetworkGateway               |
|    ↕ Media3 IPC    |  |  SettingsStore        |  |   ├── OfflineNetworkGateway   |
|  MusicPlaybackSvc  |  |  LibraryScanner / SAF |  |   └── FullNetworkGateway      |
|  PlaybackEngine    |  |  WaveformRepository   |  |       (OkHttp -> Gemini/Lyria |
|   ├── ExoPlayer A  |  |  ErrorLogStore        |  |        /NanoBanana REST)      |
|   ├── Deck B (Xfd) |  |  ArchiveBackup/Restore|  +-------------------------------+
|   ├── AudioFx      |  |  ArtworkOverrideStore |
|   └── SessionTrkr  |  |  AudioTagWriter       |
+--------------------+  +-----------------------+
```

### Key Architectural Patterns & Layer Boundaries

- **MVVM + Coordinator Decomposition:** `MainViewModel` (`ui/viewmodel/MainViewModel.kt`) exposes Compose-ready `StateFlow`s and methods while delegating domain logic to **15 coordinators** wired inside `MainViewModelCoordinators.kt`. Manual constructor injection is used throughout (`PulseApp` owns singletons; no Hilt/Koin).
- **Single Playback Owner (`D05`):** `PlaybackEngine` (`playback/PlaybackEngine.kt`) owns the primary `ExoPlayer`, `AudioTransitionController` (the sole writer of `player.volume`), `SleepTimerEngine`, `ErrorPolicy`, `SessionTracker`, per-track `TrackAudioProfileEntity` baseline restoration, and the private crossfade secondary deck (`deckB`). `MusicPlaybackService` wraps the player in `FadingPlayer` and exposes one `MediaLibrarySession`.
- **Single UI Playback Bridge (`PlayerController.kt`):** Attaches via `MediaController`, polls position at `500ms` only while `uiVisible && playing` (paused in `MainActivity.onStop()`), coalesces rapid seeks (`45ms` debounce + `SeekPolicy` clamping), and persists queue state (`800ms` debounce in `scheduleSnapshotSave()`, `15s` periodic save while playing, plus pause/stop/Pause lifecycle hooks).
- **Single History Writer Gate (`D06`):** `SessionTracker` inserts live plays on playback boundaries/checkpoints; `HistoryWriter` is the sole writer for `MANUAL` and external import plays (`IMPORT_SPOTIFY`, `IMPORT_LASTFM`, `IMPORT_LISTENBRAINZ`, `IMPORT_YOUTUBE`).
- **Offline Diagnostics & Event Bus:** `ErrorFramework.kt` (`AppError`, `UiEvents`, `ErrorReporter`), `ErrorDispatcher`, `CrashLogStore` (`filesDir/pulse_crash_logs.json`), and `ErrorLogStore` (`filesDir/pulse_error_logs.json`) record uncaught crashes, HAL fallbacks, storage/backup errors, and background coroutine exceptions with offline `LogSanitizer`, `CauseClassifier`, and `BreadcrumbRecorder`.

### Entry Points

| Entry Point | File | Purpose |
| --- | --- | --- |
| `Application` | `app/src/main/java/com/pulse/player/PulseApp.kt` | Installs `CrashLogStore`, backs up DB before migrations, initializes `PulseDb`, `SettingsStore`, `NetworkGateway`, `WaveformRepository`, `LibraryScanner`, `PlayerController`, `FavoritesRepository`, backup services, `AudioDeviceMonitor`, and `MediaStoreContentObserver`. |
| `ComponentActivity` | `app/src/main/java/com/pulse/player/MainActivity.kt` | Enables edge-to-edge (`enableEdgeToEdge()`), monitors Power Save Mode, handles external `ACTION_VIEW` & shortcut `pulse.*` intents, requests runtime audio permission post-onboarding, publishes dynamic shortcuts, and renders `PulseTheme` -> `AppShell`. |
| `MediaLibraryService` | `app/src/main/java/com/pulse/player/playback/MusicPlaybackService.kt` | Foreground playback service running `MonoDownmixAudioProcessor`, `SpectrumTapAudioProcessor`, notification custom actions, `ArtworkLoader`, and `MediaLibraryTreeResolver`. |
| `TileService` (×6) | `playback/PulseQuickTileService.kt`, `playback/QuickSettingsTiles.kt` | Quick Settings tiles: `PulseQuickTileService`, `SleepTimerTileService`, `EqualizerTileService`, `FavoritesTileService`, `TodayRecapTileService`, and `OfflineModeTileService`. |
| `AppWidgetProvider` | `app/src/main/java/com/pulse/player/ui/widget/PlayerWidgetReceiver.kt` | Glance widget receiver rendering `PlayerWidget`. |
| `BroadcastReceiver` | `app/src/main/java/com/pulse/player/data/scan/StorageReceiver.kt` | Triggers library refresh on `MEDIA_MOUNTED`, `MEDIA_UNMOUNTED`, and `MEDIA_EJECT`. |

---

## 4. Features (Current)

### 4.1 Library Scanning, SAF & Folder Exclusions
- **Summary:** Indexes local audio from `MediaStore` and user-granted SAF directory trees with empty-scan safeguards.
- **User Behavior:** Automatic scan on audio permission grant, manual rescan button, add/remove SAF folders, filter minimum duration (`0/15/30/60s`) and minimum file size (`0/100KB/500KB/1MB`) in Settings, exclude folders in `ExcludedFoldersScreen`, inspect/clean unavailable tracks (`showMissing`), and create an offline synthesized sample WAV (`SampleMusicHelper`).
- **Files Involved:** `data/scan/{LibraryScanner,SafScanner,MediaStoreContentObserver,StorageReceiver,SampleMusicHelper,Norm,MusicCopier}.kt`, `ui/screens/ExcludedFoldersScreen.kt`, `ui/viewmodel/PlaylistAndScanCoordinator.kt`.
- **Data / APIs:** `MediaStore.Audio.Media`, `DocumentFile`, Room `tracks` + `scan_seen`, `SettingsStore`.
- **Edge Cases & Limitations:** `Mutex` + `ScanSeenEntity` + `EmptyResultSuspicious` guard preserve existing library rows if external storage unmounts; `TrackSummaryWithFav` projections and `DAO_PAGE_SIZE = 250` pagination prevent Android `CursorWindow` OOM.
- **Status:** ✅ Working

### 4.2 Library Browsing, FTS4 Search & Similarity
- **Summary:** Multi-tab local library browser with FTS4 + typo-tolerant search, multi-artist splitting, and folder hierarchy browsing.
- **User Behavior:** Browse `For you`, `Songs`, `Playlists`, `Folders` (flat or tree mode via `FolderTreeBuilder`), `Albums`, and `Artists` (configurable multi-artist delimiters + exception list). Sort (`Title`, `Artist`, `Date Added`, `Duration`, `EntitySortMode`), filter (`Favourites`, `Hi-Res`, `Long >= 7m`, `Unplayed`), fast-scroll (`AlphabetScroller`), multi-select (`BulkSelectionBar`), and drill into `DetailScreen`. Search across scoped tabs with persisted recent searches.
- **Files Involved:** `ui/screens/{HomeTabsScreen,ForYouScreen,SongsScreen,PlaylistsScreen,FoldersScreen,AlbumsScreen,ArtistsScreen,DetailScreen,SearchScreen}.kt`, `library/{ArtistParser,FolderTreeBuilder,SearchIndex,TrackSimilarityEngine}.kt`, `ui/viewmodel/{LibraryBrowserCoordinator,SearchCoordinator}.kt`.
- **Data / APIs:** Room `TrackDao`, `tracks_fts` (`Fts4`), `StatsDao`, `SettingsStore.recentSearches`.
- **Edge Cases & Limitations:** Typo-tolerant ranking in `SearchIndex` supplements FTS prefix queries; deleted external files become `available = false` until `"Clean Missing Tracks"` is triggered.
- **Status:** ✅ Working

### 4.3 Favourites, Configurable Row Swipes & Recycle Bin
- **Summary:** Curated favourites, configurable swipe gestures, and reversible soft-delete Recycle Bin.
- **User Behavior:** Star/unstar tracks, configure left/right swipe actions (`TrackSwipeAction`: `PLAY_NEXT` default right, `TOGGLE_FAVORITE` default left, `ADD_TO_QUEUE`, `ADD_TO_PLAYLIST`, `NONE`) on track rows, inspect `"Not in Favourites"`, and restore or permanently delete trashed items in `RecycleBinScreen` using OS delete consent (`MediaStore.createDeleteRequest` / `RecoverableSecurityException` / SAF `DocumentFile.delete()`).
- **Files Involved:** `data/db/{Daos,MetadataAndFeatureDaos}.kt`, `data/scan/StorageDeleteHelper.kt`, `data/settings/VisualAndGestureModels.kt`, `ui/screens/{RecycleBinScreen,RecycleBinCards}.kt`, `ui/components/TrackRow.kt`.
- **Data / APIs:** `favorites`, `recycle_bin`, `StorageDeleteHelper`, `ActivityResultContracts.StartIntentSenderForResult`.
- **Edge Cases & Limitations:** Trashed rows are excluded from `TrackDao.VISIBLE` and duplicate groups until restored or permanently deleted.
- **Status:** ✅ Working

### 4.4 Media3 Playback, Queue, Crossfade, Waveforms & Sleep Timer
- **Summary:** Foreground Media3 playback engine with persistent queue, equal-power crossfade, real PCM waveform seekbars, A–B loop, and sleep timer.
- **User Behavior:** Play/pause, skip, scrub `WAVEFORM` (decoded real PCM amplitude peaks over deterministic fallback bars), `WAVY`, or `LINEAR` seekbars with floating delta badge & haptic detents (`--:--` disabled on `0` duration). Reorder/save/restore named queues (`QueueSheet`, `saved_queues`), toggle shuffle/repeat, change speed (`0.5x–2.0x`) & pitch (`-6..+6` semitones), skip silence, A–B loop, play/pause fade, experimental dual-deck crossfade (`1–12s`, equal-power/linear, smart same-album gapless bypass), and timed or end-of-track sleep timer (`0–30s` fade-out).
- **Files Involved:** `playback/{MusicPlaybackService,PlaybackEngine,PlayerController,PlayerQueueCoordinator,AudioTransitionController,FadingPlayer,SleepTimerEngine,ErrorPolicy,QueueModel,QueueSnapshot}.kt`, `data/waveform/{WaveformExtractor,WaveformRepository}.kt`, `ui/screens/{SeekBarControls,QueueSheet,SleepSheet}.kt`, `ui/components/{AudioControlsSheet,WaveformSeekBar,WavyMusicSlider}.kt`.
- **Data / APIs:** Media3 `ExoPlayer` + `MediaLibrarySession`, `WaveformDao` + `filesDir/waveforms/`, `SettingsStore` queue snapshot (capped at `2500` IDs).
- **Edge Cases & Limitations:** Crossfade (`deckB`) is marked `CapabilityState.Experimental` (`core/flags/Capabilities.kt`); `WaveformExtractor` decodes PCM peaks asynchronously on-demand during playback.
- **Status:** ✅ Working

### 4.5 Audio FX, ReplayGain, Per-Track Profiles & Device DSP Rules
- **Summary:** 5/10-band hardware EQ, spatial/dynamics effects, PCM mono/spectrum taps, per-track profiles, ReplayGain, and output-route rules.
- **User Behavior:** Toggle Master FX, tune 10-band EQ + Limiter (`DynamicsProcessing` on API 28+, `-1500..1500` mB) or legacy `Equalizer`, Bass Boost (`0–1000‰`), Virtualizer (`0–1000‰`), 7-preset Reverb, Stereo Channel Balance (`-1..+1`), and PCM `MonoDownmixAudioProcessor`. Apply 10 legacy EQ presets (`AudioFx.presets`) or 6 built-in + custom `SoundProfile`s; save per-track speed/pitch/gain/EQ profiles in `AudioControlsSheet`; bind `DeviceDspRule` auto-profiles per wired/Bluetooth/USB route (`AudioDeviceMonitor`, `OutputRouteSheet`); and scan EBU R128 / ReplayGain tags (`LoudnessScanner`).
- **Files Involved:** `playback/{AudioFx,DspMath,AudioDeviceMonitor,LoudnessScanner,ReplayGainCalculator,MonoDownmixAudioProcessor,SpectrumTapAudioProcessor,TrackAudioProfileCodec}.kt`, `data/scan/ReplayGainTagReader.kt`, `ui/screens/{EqualizerScreen,EqualizerSections,EqualizerDialogs}.kt`, `ui/components/{OutputRouteSheet,AudioSignalPathBadge,NowPlayingSpectrumVisualizer}.kt`, `ui/viewmodel/PlaybackFxCoordinator.kt`.
- **Data / APIs:** `android.media.audiofx.*`, `AudioManager` device callbacks, `TrackAudioProfileDao`, `SettingsStore`.
- **Edge Cases & Limitations:** `Capabilities` queries HAL UUIDs cleanly and `AudioFx` logs unsupported hardware effects once to `ErrorLogStore`. Decision `D08` mandates an `AudioProcessor` gain stage for ReplayGain, whereas current code scales negative headroom via `AudioTransitionController.setReplayGainScale` (`player.volume`) + `LoudnessEnhancer` boost (`0..600` mB).
- **Status:** ✅ Working

### 4.6 Adaptive UI, 17 Player Layouts, 24 Skins, 4 Visualizers & Driving Mode
- **Summary:** Five-axis customization studio with responsive phone/tablet layouts, battery-aware visualizers, artwork gestures, and Driving Mode.
- **User Behavior:** Pick `ThemeMode` (`SYSTEM`, `DARK`, `AMOLED`, `LIGHT`), `ColorSource` (`PULSE_PALETTE`, `MATERIAL_YOU`, `ARTWORK_DRIVEN`, `CUSTOM_SEED`), 24 `Skins`, 3 `FontStylePreset`s, corner radius (`0–32 dp`), list density, album grid columns (`2–4`), procedural/gallery/AI wallpapers, 17 `PlayerLayoutMode`s, 15 `ButtonPresets` + custom button order + hideable elements, 4 visualizer styles (`BARS`, `WAVE`, `CIRCLE`, `DOTS` via `SpectrumTapAudioProcessor` — zero `RECORD_AUDIO`), Mini-Player Party Mode glow, configurable artwork tap & long-press gestures (`ArtworkGestureHandler`), home tab / For You section order, and high-contrast `DrivingModeOverlay`.
- **Files Involved:** `ui/theme/{Color,Theme,Type}.kt`, `ui/themes/{PlayerThemes,ProceduralCanvases}.kt`, `ui/screens/{AppShell,NowPlayingScreen,PlayerCustomizeScreen,CustomizeAppearanceTab,CustomizeLayoutsTab,CustomizeButtonsTab,SkinThemeScreen,PlayerThemeScreen,DrivingModeOverlay,ArtworkGestureHandler}.kt`, `ui/screens/layouts/*`, `ui/theme/{immersive,namida,pixel}/*`, `ui/buttons/*`, `ui/components/{AtmosphericBackground,MiniPlayer,PlayerLayoutBottomSheet,NowPlayingSpectrumVisualizer}.kt`.
- **Data / APIs:** `Palette`, API 31+ dynamic colors, `WindowSizeClass`, `PowerManager` Battery Saver listener, `SettingsStore`.
- **Edge Cases & Limitations:** `LocalPowerSaveMode`, `LocalReducedMotion`, and `animationIntensity == 0` disable FFT spectrum polling and continuous animations (`VisualMotionPolicy`).
- **Status:** ✅ Working

### 4.7 Lyrics, Tap-Sync Studio & Track Bookmarks
- **Summary:** Sidecar/imported `.lrc` lyrics display, tap-to-seek, Tap-Sync LRC authoring studio, and timestamp bookmarks.
- **User Behavior:** Auto-load `.lrc` sidecars or DB lyrics; import `.lrc`/text files; tap lines to seek; tap-sync lyrics interactively in `LyricsTapSyncStudio` and save or export `.lrc`; create/jump/delete `BookmarkEntity` markers per track in `AudioControlsSheet`.
- **Files Involved:** `data/lyrics/{Lrc,LrcParser}.kt`, `ui/screens/{NowPlayingLyricsPanel,LyricsTapSyncStudio}.kt`, `ui/viewmodel/LyricsBookmarkCoordinator.kt`, `data/db/MetadataAndFeatureDaos.kt` (`LyricsDao`, `BookmarkDao`).
- **Data / APIs:** Room `lyrics` and `bookmarks`, SAF `OpenDocument`/`CreateDocument`.
- **Edge Cases & Limitations:** `TTML` / `WORD_LRC` enum values and `chapters` schema table exist without UI support; online LRCLIB lookup is unimplemented.
- **Status:** ⚠️ Partial (`LRC`/Tap-Sync/Bookmarks ✅ Working; TTML, Word-LRC, Chapters UI & online LRCLIB unimplemented)

### 4.8 Tag Editor, Cover Art Override, Smart Playlists & M3U8 Codecs
- **Summary:** Single & batch metadata editor (with MP3/FLAC binary write-back), custom/AI cover art overrides, Smart Playlists, and M3U8 import/export.
- **User Behavior:** Edit track metadata (`TagEditorSheet`) or batch-edit (`BatchTagEditorSheet`), optionally patching ID3v2 / Vorbis tags inside MP3/FLAC files via `MediaStore.createWriteRequest`. Pick gallery cover art (`PickVisualMedia`) or generate AI cover art via Nano Banana (`ArtworkOverrideStore`), and revert overrides anytime. Build/edit rule-based Smart Playlists (`SmartPlaylistBuilderSheet`) and import/export `.m3u`/`.m3u8` files.
- **Files Involved:** `data/scan/{AudioTagWriter,ArtworkOverrideStore}.kt`, `data/playlists/M3uPlaylistCodec.kt`, `library/SmartPlaylistEngine.kt`, `ui/components/{TagEditorSheet,BatchTagEditorSheet}.kt`, `ui/screens/{SmartPlaylistBuilderSheet,SmartPlaylistConditionEditor}.kt`, `ui/viewmodel/{TagEditorCoordinator,LibraryImportExportCoordinator}.kt`.
- **Data / APIs:** `AudioBinaryTagPatcher`, `MediaStore.createWriteRequest`, `filesDir/custom_art/*.jpg`, `SmartPlaylistDao`, `PlaylistDao`.
- **Edge Cases & Limitations:** Binary file write-back supports **MP3 and FLAC only** (other formats save to Room DB only); `TrackTagEntity` / `TrackMoodEntity` DAOs exist without dedicated tag/mood browsing tabs.
- **Status:** ✅ Working (MP3/FLAC tag write + cover overrides + Smart Playlists + M3U8; M4A/OGG/WAV DB-only)

### 4.9 Duplicate Finder
- **Summary:** Groups tracks sharing normalized title + artist to inspect quality differences and reclaim storage.
- **User Behavior:** Sort duplicate groups by reclaimable MB, copy count, or title; auto-select lower-bitrate copies; inspect paths/sizes; delete selected files with OS consent.
- **Files Involved:** `ui/screens/{DuplicatesScreen,DuplicatesComponents}.kt`, `data/scan/StorageDeleteHelper.kt`, `data/db/Daos.kt` (`dupGroups`).
- **Data / APIs:** Room `tracks` (`normTitle`, `normArtist`, `sizeBytes`).
- **Edge Cases & Limitations:** Queries up to 200 duplicate groups (`LIMIT 200`) using exact normalized title + artist equality.
- **Status:** ✅ Working

### 4.10 Dual & Compat Backup / Restore Engine
- **Summary:** Portable favourites folder export/import, legacy `.wav`-ZIP compatibility backups, and SHA-256-verified `.musicbackup` ZIP archives.
- **User Behavior:** Export `Music/Pulse Player/pulseplayer.favorites.json` + copied audio (or JSON-only) and fuzzy-import across devices (`MERGE`/`REPLACE`). Export, validate, preview, and restore `.musicbackup` archives (`FAVORITES`, `PLAYLISTS`, `STATISTICS`, `SETTINGS`, `MUSIC_TAGS`) or legacy `.wav`-named ZIP backups with pre-restore JSON snapshots and unmatched-track reports.
- **Files Involved:** `data/backup/{ArchiveBackupService,ArchiveRestoreService,ArchiveValidator,BackupModels,Compat,CompatExport,CompatMatcher,CompatRestore,CompatStaging,JsonStream,TrackMatchResolver}.kt`, `data/backup/classic/*`, `data/backup/common/*`, `data/backup/full/FullBackupValidator.kt`, `data/favorites/*` (compat typealias facade), `ui/screens/{BackupScreen,BackupTabs,BackupArchiveTab,BackupDialogs}.kt`, `ui/viewmodel/LibraryBackupCoordinator.kt`.
- **Data / APIs:** `ZipFile`/`ZipInputStream`/`ZipOutputStream`, SHA-256 `MessageDigest`, Room transactions, `SettingsStore`, `HistoryWriter`.
- **Edge Cases & Limitations:** Enforces magic-byte sniffing, ZIP-slip rejection, compression ratio `<= 200:1`, `FullBackupValidator` caps (`200 MB` archive, `50 MB`/entry, `150 MB` total uncompressed, `64` entries), and `Compat` caps (`512 MB` archive, `256 MB`/entry, `768 MB` total, `64` entries).
- **Status:** ✅ Working

### 4.11 Multi-Range Recap, History Manager, External Scrobble Import & Local Discovery
- **Summary:** On-device listening analytics across Day/Week/Month/Your Year/Custom ranges, streaks, shareable PNGs, scrobble import, and offline recommendations.
- **User Behavior:** Browse `ForYouScreen` discovery carousels (**Smart Tracks**, **Daily Mix**, **Lost Memories**, **Underrated Gems** with `"Why this track?"` explanations) and `"Similar tracks & why"` from `TrackMenuSheet`. Explore `RecapScreen` across **Day**, **Week**, **Month**, **Your Year**, and **Custom** (`DateRangePicker` + 7d/30d/90d presets) with streaks, charts, top genres, and PNG sharing (`FileProvider`). Inspect/filter `ListeningHistoryScreen` plays by origin, log `ManualPlayDialog` plays, delete entries, or import Spotify, Last.fm, ListenBrainz, and YouTube Takeout JSON/CSV scrobbles (`OpenDocument`, 25 MB cap). Toggle or reset recommendation signals in Settings.
- **Files Involved:** `library/{RecapAggregator,RecommendationEngine,TrackSimilarityEngine}.kt`, `playback/{SessionTracker,HistoryWriter,ExternalHistoryParser}.kt`, `ui/viewmodel/{HistoryCoordinator,RecommendationCoordinator}.kt`, `ui/screens/{ForYouScreen,ForYouDiscoverySections,RecapScreen,RecapCards,RecapRangeAndYearCards,RecapChartsAndShare,ListeningHistoryScreen}.kt`, `ui/components/{ListeningHistoryDialogs,RecommendationDialogs}.kt`.
- **Data / APIs:** Room `play_events`, `track_meta`, `track_tags`, `SettingsStore`, `FileProvider` (`${applicationId}.files`), SAF `OpenDocument`.
- **Edge Cases & Limitations:** `SessionTracker` persists crash recovery state to `SharedPreferences("pulse_session_tracker")`. Scrobble imports > 25 MB are rejected to cap memory use.
- **Status:** ✅ Working

### 4.12 Home-Screen Widget, 6 Quick Settings Tiles, Shortcuts & Android Auto
- **Summary:** OS-level playback controls outside `MainActivity`.
- **User Behavior:** Place responsive Glance widget (`2×2`, `4×1`, `4×2` with art, progress, fav toggle, prev/play/next), toggle 6 Android Quick Settings tiles (Playback, Sleep Timer, Equalizer, Favourites, Today Recap, Offline Mode), and long-press app icon for `Shuffle All`, `Search`, `Favourites`, and `Resume`.
- **Files Involved:** `ui/widget/{PlayerWidget,PlayerWidgetReceiver,WidgetStateStore}.kt`, `playback/{PulseQuickTileService,QuickSettingsTiles,MediaLibraryTreeResolver}.kt`, `system/LauncherShortcuts.kt`, `res/xml/{player_widget_info,shortcuts,automotive_app_desc}.xml`.
- **Data / APIs:** Glance `AppWidget`, `TileService`, `ShortcutManagerCompat`, `MediaLibrarySession`.
- **Edge Cases & Limitations:** `MediaLibraryTreeResolver` + `automotive_app_desc.xml` exist, yet `Capabilities.androidAutoAvailable` returns `Unsupported("Android Auto integration is not yet implemented")`.
- **Status:** ⚠️ Partial (Widget, 6 Tiles & Shortcuts ✅ Working; Android Auto flagged unsupported)

### 4.13 Privacy-First Error Log, Crash Recovery & System Diagnostics
- **Summary:** Offline sanitized crash & error triage system with cause classification and hardware/waveform inspection.
- **User Behavior:** Review next-launch crash recovery dialog; filter categorized entries in `ErrorLogScreen` (by `ErrorSeverity`, `ErrorCategory`, `ErrorStatus`); inspect stack traces + breadcrumbs in `ErrorLogDetailAndExportSheets`; edit status (`NEW`, `RECURRING`, `ACKNOWLEDGED`, `RESOLVED`, `IGNORED`) or repro notes; export `.txt`/`.json` diagnostic bundles; and check HAL `AudioEffect` UUIDs and `WaveformRepository` cache inside `DiagnosticsDialog`.
- **Files Involved:** `core/error/ErrorFramework.kt`, `data/errorlog/{BreadcrumbRecorder,CauseClassifier,ErrorLogModels,ErrorLogStore,LogExporter,LogSanitizer}.kt`, `data/{CrashLogStore,AppError}.kt`, `ui/viewmodel/ErrorLogCoordinator.kt`, `ui/screens/ErrorLogScreen.kt`, `ui/components/{DiagnosticsDialog,DiagnosticsCards,ErrorLogDetailAndExportSheets}.kt`.
- **Data / APIs:** `filesDir/pulse_crash_logs.json`, `filesDir/pulse_error_logs.json`, `ErrorDispatcher`, `WaveformRepository`.
- **Edge Cases & Limitations:** `LogSanitizer` scrubs file paths, tokens, and keys before saving or exporting.
- **Status:** ✅ Working

### 4.14 Optional AI Studio (Audio Transcribe, Lyria Music & Nano Banana 3 Artwork)
- **Summary:** Gated Gemini REST tools for track-to-lyrics transcription, Lyria music generation, and Nano Banana 3 cover art & wallpaper generation.
- **User Behavior:** Turn on **Online features** (with **Offline-only mode** off) and save a personal API key in Settings or the Studio dialog. Transcribe audio to lyrics/LRC (`TranscribeScreen`), synthesize MP3 tracks indexed into Room (`GenerateMusicScreen`) with Nano Banana square cover art (`generate_cover_art_button`), generate track cover art inside `TagEditorSheet` (`tag_editor_ai_cover_art_button`), or generate `9:16` studio wallpapers inside `SkinThemeScreen` (`skin_ai_wallpaper_button` saved to `filesDir/wallpaper_ai_*.png`).
- **Files Involved:** `net/{NetworkGateway,FullNetworkGateway,NetworkGatewayFactory}.kt`, `data/scan/ArtworkOverrideStore.kt` (`saveOverrideBytes`), `ui/viewmodel/{AiLabCoordinator,MainUiModels}.kt` (`ArtworkGenState`), `ui/screens/{TranscribeScreen,TranscribeSections,GenerateMusicScreen,GenerateMusicSections,GenerateMusicWidgets,SkinThemeScreen}.kt`, `ui/components/TagEditorSheet.kt`.
- **Data / APIs:** OkHttp POST to `https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent` with `x-goog-api-key`.
- **Edge Cases & Limitations:**
  - `transcribeAudio` Base64-encodes entire tracks in memory (`MAX_INLINE_AUDIO_BYTES = 20 MB`), blocking larger lossless files.
  - Hardcoded model IDs: `"gemini-3.5-transcribe"` (fallback `"gemini-3.8-flash"`), `"lyria-3-clip-preview"` / `"lyria-3-pro-preview"`, and `"gemini-3.1-flash-image-preview"` (fallback `"gemini-2.5-flash-image"`) — `⚠️ UNCLEAR — verify` live API model availability for audio/Lyria strings.
  - `metadata.json` declares `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API`, unused by `FullNetworkGateway` (reads `SettingsKeys.geminiApiKey`).
- **Status:** ⚠️ Partial (All UI, gating, fallback, and file persistence wired; requires user API key and live model access)

### 4.15 Remote Music Sources & Offline Cache (Schema Foundation Only)
- **Summary:** Room schema/DAO scaffolding for Subsonic, Jellyfin, WebDAV, and SMB sources plus offline cached remote tracks.
- **User Behavior:** None — no UI or protocol client implemented yet.
- **Files Involved:** `data/db/Entities.kt` (`SourceEntity`, `CacheEntryEntity`), `data/db/MetadataAndFeatureDaos.kt` (`SourceDao`).
- **Status:** ⚠️ Partial (Schema foundation only)

---

## 5. UI / UX

### Screen & Overlay Inventory

| Screen / Overlay | File(s) | Purpose & Key Elements |
| --- | --- | --- |
| `Screen.Home` | `ui/screens/HomeTabsScreen.kt` | `HorizontalPager` over user-ordered tabs: `ForYouScreen`, `SongsScreen`, `PlaylistsScreen`, `FoldersScreen`, `AlbumsScreen`, `ArtistsScreen`. |
| `Screen.Detail(kind, key)` | `ui/screens/DetailScreen.kt`, `DetailScreenSections.kt` | Unified detail view for `album`, `artist`, `folder`, `playlist`, `smart_custom`, `genre`, `decade`, `system` (`favorites`, `not_favorites`, `never_played`, `forgotten_favorites`, `long_tracks`, `top_played`, `recently_played`, `missing`). List-detail split on expanded screens (`>= 840dp`). |
| `NowPlayingScreen` (Modal) | `ui/screens/NowPlayingScreen.kt` | Modal overlay hosting 17 layouts, Predictive Back scale/drag, swipe-down dismiss, double-tap seek, artwork gestures, lyrics/tap-sync toggle, and `SeekBar`. |
| `NowPlayingPanel` (Docked) | `ui/screens/NowPlayingAtmosphericHost.kt`, `AppShell.kt` | Persistent right-hand player pane (`320–420dp`) on `Expanded` (`>= 840dp`, shown alongside `DetailScreen` when `>= 1120dp`). |
| `DrivingModeOverlay` | `ui/screens/DrivingModeOverlay.kt` | High-contrast large-target player overlay with optional keep-screen-on (`FLAG_KEEP_SCREEN_ON`). |
| `OnboardingOverlay` | `ui/screens/OnboardingOverlay.kt` | First-launch wizard with illustration (`img_onboarding_hero_1797418239589`), theme pick, audio permission rationale, and SAF folder picker. |
| `Screen.Settings` | `ui/screens/SettingsScreen.kt`, `Settings*Section*.kt` | Searchable + category-filtered settings (`ALL`, `APPEARANCE`, `LIBRARY`, `PLAYBACK`, `TOOLS`, `SYSTEM`). |
| `Screen.Equalizer` | `ui/screens/EqualizerScreen.kt`, `EqualizerSections.kt`, `EqualizerDialogs.kt` | Master FX switch, `img_equalizer_stage_1797419496302` output device card, 5/10-band EQ, presets, Bass/Virtualizer/Reverb, Limiter, Mono, Balance, Device DSP rules, signal path badge. |
| `Screen.SkinTheme` | `ui/screens/SkinThemeScreen.kt` | Live `SurfaceSkinPreview`, 24 dark/daylight skins, procedural wallpapers, gallery picker, and Nano Banana AI wallpaper generator dialog (`widthIn(max = 880.dp)`). |
| `Screen.Customize` / `Screen.PlayerTheme` | `ui/screens/PlayerCustomizeScreen.kt`, `Customize*Tab.kt`, `PlayerThemeScreen.kt` | Both routes render `PlayerCustomizeScreen` (3 tabs: `Appearance`, `Layouts`, `Buttons`) with `PlayerStagePreview` and `SurfaceAndLibraryPreviews`. |
| `Screen.Backup` | `ui/screens/BackupScreen.kt`, `BackupTabs.kt`, `BackupArchiveTab.kt` | Classic folder/JSON transfer + Full `.musicbackup`/`.wav` archive export/inspect/restore. |
| `Screen.Recap` | `ui/screens/RecapScreen.kt`, `RecapCards.kt`, `RecapRangeAndYearCards.kt`, `RecapChartsAndShare.kt` | `img_recap_hero_1797419495975` hero, Day/Week/Month/Your Year/Custom range picker, streaks, activity bar charts, top lists, PNG export/share. |
| `Screen.ListeningHistory` | `ui/screens/ListeningHistoryScreen.kt`, `ui/components/ListeningHistoryDialogs.kt` | Play history inspector, origin filters, manual play logging, entry/bulk delete, SAF scrobble importer. |
| `Screen.ErrorLog` | `ui/screens/ErrorLogScreen.kt`, `ui/components/ErrorLogDetailAndExportSheets.kt` | Offline crash/error triage viewer with filters, cause badges, breadcrumbs, and sanitized `.txt`/`.json` export. |
| `Screen.Search` | `ui/screens/SearchScreen.kt`, `SearchResultSections.kt` | Scoped search (`All`, `Songs`, `Artists`, `Albums`, `Folders`, `Favourites`) + recent searches. |
| `Screen.Duplicates` | `ui/screens/DuplicatesScreen.kt`, `DuplicatesComponents.kt` | Duplicate audio group comparison, bitrate/path inspection, batch deletion. |
| `Screen.ExcludedFolders` | `ui/screens/ExcludedFoldersScreen.kt` | Manage excluded directory paths. |
| `Screen.RecycleBin` | `ui/screens/RecycleBinScreen.kt`, `RecycleBinCards.kt` | Inspect, restore, or permanently delete trashed tracks. |
| `Screen.Transcribe` | `ui/screens/TranscribeScreen.kt`, `TranscribeSections.kt` | Studio banner (`img_studio_banner_1797419496853`), track picker, prompt field, Gemini lyrics transcription & LRC save. |
| `Screen.GenerateMusic` | `ui/screens/GenerateMusicScreen.kt`, `GenerateMusicSections.kt`, `GenerateMusicWidgets.kt` | Studio banner, Lyria model selector, prompt studio, Nano Banana cover art action on generated tracks, history (`widthIn(max = 880.dp)`). |
| **Sheets & Dialogs** | `AppShell.kt`, `Sheets.kt`, `PulseNavigationBarsAndDialogs.kt`, `DiagnosticsDialog.kt`, `RecommendationDialogs.kt` | `QueueSheet`, `SleepSheet`, `AudioControlsSheet`, `SortFilterBottomSheet`, `AddToPlaylistSheet`, `BatchAddToPlaylistSheet`, `TrackMenuSheet`, `CreatePlaylistDialog`, `ImportPreviewDialog`, `SongDetailsDialog`, `TagEditorSheet`, `BatchTagEditorSheet`, `PlayerLayoutBottomSheet`, `SmartPlaylistBuilderSheet`, `OutputRouteSheet`, `DiagnosticsDialog`, `CrashRecoveryAlertDialog`, `WhyThisTrackDialog`, `SimilarTracksDialog`. |

### Design System, Colors, Typography, Visual Assets & Spacing

- **Color System (`ui/theme/Color.kt` & `Theme.kt`):**
  - `PulseTokens` (`Dark`, `Amoled`, `Light`) exposed via `LocalPulseTokens` alongside Material 3 `colorScheme` (`LocalAccent`, `LocalDarkTheme`, `LocalPowerSaveMode`).
  - **Dark & AMOLED:** `Bg = #121318`, `Surface = #1A1B22`, `Elevated = #242630`, `Outline = #363947`, `Black = #000000` (AMOLED `bgPrimary`), `Amoled bgSecondary = #0D0E12`, `TextHi = #F5F6FA`, `TextMid = #C2C6D6`.
  - **Light:** `bgPrimary = #F7F5FC`, `bgSecondary = #FFFFFF`, `bgElevated = #EEEAF7`, `textPrimary = #181523`, `textSecondary = #524C63`.
  - **Accents & Contrast:** `StudioAmber = #F2A93B`, `StudioAmberLight = #9A5D00`, `Cyan = #00C3FF`, `Violet = #9B7BFF`, `Magenta = #FF2A6D`, `Mint = #3DDC97`, `Orange = #FF9500`, `Error = #FF647C`, `ActiveAmberDark = #D4AF37`, `ActiveAmberOnLight = #8A6D00` (verified >= 4.7:1 on `#F9F9FB` via `AmberContrastTest.kt`). `normalizeAccentForMode()` preserves readable contrast across all `ColorSource` modes.
  - **Skins (`Skins`):** 24 dark & daylight palettes (`studio_amber` default).
- **Typography (`ui/theme/Type.kt` & `app/src/main/res/font/`):**
  - **7 bundled local `.ttf` fonts:** `space_grotesk.ttf`, `fraunces.ttf`, `dm_sans.ttf`, `plus_jakarta_sans.ttf`, `playfair_display.ttf`, `inter.ttf`, `jetbrains_mono.ttf`.
  - **3 `FontStylePreset`s:** `MODERN` (`SpaceGrotesk` display + `DmSans` body + `PlusJakartaSans` labels), `EDITORIAL` (`Fraunces` display + `Inter` body + `DmSans` labels), `TECHNICAL` (`JetBrainsMono` display/labels + `DmSans` body), plus `TabularMono` (`fontFeatureSettings = "tnum"`) for durations, counts, and audio specs.
- **Bundled Studio Raster Art & Icons (`app/src/main/res/drawable/`):**
  - 8 bundled JPEGs: `img_artwork_fallback_1797418238949`, `img_empty_library_1797418238570`, `img_onboarding_hero_1797418239589`, `img_smart_mix_cover_1797418240618`, `img_for_you_banner_1797418241381`, `img_recap_hero_1797419495975`, `img_equalizer_stage_1797419496302`, `img_studio_banner_1797419496853`.
  - App launcher icon: 5-bar Violet→Cyan→Pink rounded waveform vector (`ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`) on `#0B0816` (`ic_launcher_background.xml`) plus matching RGBA mipmaps (`mipmap-{mdpi..xxxhdpi}`).
- **Spacing & Shapes:** `8.dp` grid rhythm, M3 `Shapes` scaled from `cornerRadiusDp` (`0..32`, default `16.dp`), `LocalListDensity` (`0=Compact`, `1=Normal`, `2=Comfortable`), and `LocalBottomOverlayPadding` clearing `MiniPlayer`, `PulseBottomBar`, and navigation insets.

### Navigation, Responsiveness, Accessibility & Look and Feel

- **Navigation Model:** `ArrayDeque<Screen>` stack in `NavigationStateCoordinator` animated via directional slide+fade `AnimatedContent`, paired with `ModalNavigationDrawer` (phone swipe gesture active on the first tab), `PulseBottomBar` (`Compact` Home), `PulseRail` (`Medium`/`Expanded`), and `BackHandler`/`PredictiveBackHandler`.
- **Responsive Breakpoints (`WindowSizeClass`):**
  - `Compact` (`< 600dp`): Drawer + Bottom Bar + MiniPlayer + modal `NowPlayingScreen`.
  - `Medium` (`600–839dp`): Left `PulseRail` + multi-column grids + MiniPlayer.
  - `Expanded` (`>= 840dp`): `PulseRail` + docked right `NowPlayingPanel` (`320–420dp`) + two-pane `DetailScreen` (docked panel stays visible beside Detail at `>= 1120dp`); wide centered studio/settings columns capped at `widthIn(max = 880.dp)`.
- **Accessibility & Motion:** Enforces `48.dp` minimum touch targets, semantic `contentDescription` / `stateDescription` (`formatSeekAccessibilityDescription`), snake_case `testTag` identifiers on primary actions, and haptic feedback. `LocalReducedMotion`, `LocalAnimationIntensity`, and `LocalPowerSaveMode` scale down or disable procedural backgrounds, visualizers, and screen transitions cleanly.
- **Look & Feel:** Dark studio glass & warm amber default aesthetic with vertical luminance surfaces, frosted atmospheric blurs, tabular metrics, and expressive typography adapting smoothly across AMOLED, Material You, and Daylight themes.

---

## 6. Data & State

### Room Database Schema (`PulseDb`, `version = 7`, `pulse.db`)

Defined in `app/src/main/java/com/pulse/player/data/db/Entities.kt` and `PulseDb.kt` (WAL mode, 4-thread executor, `MIGRATION_1_2`..`MIGRATION_6_7` guarded by `backupDatabaseIfMigrationNeeded`):

| Table | Primary Key | Key Columns / Purpose | Status |
| --- | --- | --- | --- |
| `tracks` | `id: String` (`ms:*`/`saf:*`/`copy:*`/`gen:*`) | URI, metadata, `normTitle`/`Artist`/`Album`, `available`, `sourceType`, `volumeId`, `genre`, `codec`, `bitrate`, `sampleRate`, `bitDepth`, `replayGainTrackDb`/`AlbumDb`, `bpm`, `language`, `hasEmbeddedLyrics` | ✅ Active |
| `tracks_fts` | `rowid` (`@Fts4`) | Content-synced FTS4 virtual table over `title`, `artist`, `album`, `genre`, `folderPath` | ✅ Active |
| `scan_seen` | `id: String` | Transient IDs observed during scan reconciliation | ✅ Active |
| `favorites` | `trackId: String` | `addedAtMs: Long` | ✅ Active |
| `recycle_bin` | `trackId: String` | `trashedAtMs: Long` (filtered out by `TrackDao.VISIBLE`) | ✅ Active |
| `playlists` | `id: Long` (auto) | `name`, `createdAtMs`, `sortKey`, `sortOrder` | ✅ Active |
| `playlist_tracks` | `(playlistId, trackId)` | `position: Int`, `addedAtMs: Long` | ✅ Active |
| `play_events` | `id: Long` (auto) | `trackId`, `playedAtMs` (unique `(trackId, playedAtMs)`), `listenedMs`, `completed`, `zoneId`, `monthKey`, `playedFraction`, `wasSkipped`, `speedAvg`, `counted`, `origin` | ✅ Active |
| `lyrics` | `trackId: String` | `text`, `synced`, `importedAtMs`, `source`, `format` | ✅ Active |
| `track_audio_profile` | `trackId: String` | `speed`, `pitchSemitones`, `gainDb`, `eqJson`, `presetId` | ✅ Active |
| `bookmarks` | `id: Long` (auto) | `trackId`, `positionMs`, `label`, `createdAtMs` | ✅ Active |
| `saved_queues` | `id: Long` (auto) | `name`, `createdAtMs`, `currentIndex`, `positionMs` | ✅ Active |
| `saved_queue_items` | `(queueId, position)` | `trackId: String` | ✅ Active |
| `smart_playlists` | `id: Long` (auto) | `name`, `rulesJson`, `createdAtMs`, `sortKey`, `sortOrder`, `limitCount` | ✅ Active |
| `waveforms` | `trackKey: String` | `peaksBlobPath: String`, `version: Int` | ✅ Active |
| `track_meta` | `trackId: String` | `rating: Int (0–5)`, `language`, `note` | ⚠️ Used by Smart Playlists/Recommendations |
| `track_tags` | `(trackId, tag)` | User-defined track tags | ⚠️ DAO + Recommendations/Smart Playlists; minimal edit UI |
| `track_moods` | `(trackId, mood)` | Mood labels | ⚠️ Schema/DAO only |
| `chapters` | `(trackId, startMs)` | `title: String` | ⚠️ Schema only |
| `artist_images` | `artistNorm: String` | `url`, `filePath`, `fetchedAtMs`, `source` | ⚠️ Schema/DAO only |
| `sources` | `id: String` | `type`, `name`, `baseUrl`, `authRef`, `enabled`, `lastSyncMs` | ⚠️ Schema/DAO only |
| `cache_entries` | `trackId: String` | `filePath`, `bytes`, `priority`, `lastUsedMs` | ⚠️ Schema only |

### DataStore, SharedPreferences & File Caches

- **DataStore (`"pulse_settings"` in `SettingsModelsAndKeys.kt` & `SettingsStore.kt`):** ~75 preference keys for appearance (theme, skin, layout, color source, seed, corner radius, density, grid columns, font style, seek style, animation intensity, reduced motion, visualizer style, mini-player party mode, wallpaper path, hidden elements, custom buttons, tab/ForYou order), audio/DSP (EQ preset, custom sound profiles JSON, active profile ID, per-device DSP rules JSON, ReplayGain mode/preamp, crossfade seconds & equal-power, sleep fade, balance, mono, limiter), scanning (excluded folders, SAF trees, min duration/file size, artist split & exceptions, folder tree mode), gestures (swipe left/right, artwork tap/long-press), personalization (`personalizationEnabled`, `personalizationResetAtMs`), queue snapshot (`queue_ids`, `queue_index`, `queue_pos`), and gated AI settings (`onlineFeaturesEnabled`, `offlineOnlyMode`, `gemini_api_key`).
- **SharedPreferences:** `"widget_state"` (`WidgetStateStore.kt`), `"pulse_session_tracker"` (`PlaybackEngine.kt`), and `"pulse_crash_logs"`/`crash_log` JSON (`CrashLogStore.kt`).
- **App Private & External Files:**
  - `cacheDir/art_cache/` (`ArtworkLoader` disk cache) & `cacheDir/widget_art.png`
  - `filesDir/custom_art/*.jpg` (`ArtworkOverrideStore` gallery & AI cover art overrides)
  - `filesDir/waveforms/` (`WaveformRepository` 68-byte binary peak blobs)
  - `filesDir/ai_music/lyria_*.mp3`, `filesDir/wallpaper_ai_*.png`, `filesDir/wallpaper.jpg`
  - `filesDir/pulse_crash_logs.json`, `filesDir/pulse_error_logs.json`
  - `Music/Pulse Player/pulseplayer.favorites.json` + copied audio (Classic Backup)

### External API Calls (`FullNetworkGateway.kt`)

All requests go through `gated { ... }` (checks `onlineFeaturesEnabled == true` and `offlineOnlyMode == false`) via `POST https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent` with header `x-goog-api-key: {apiKey}`:

| Capability | Primary / Fallback Model | Request Payload | Response Handling |
| --- | --- | --- | --- |
| `transcribeAudio` | `gemini-3.5-transcribe` → `gemini-3.8-flash` | `{ contents: [{ parts: [{ inlineData: { mimeType, data: Base64 } }, { text: prompt }] }] }` (`<= 20 MB`) | Concatenates `candidates[0].content.parts[*].text` → `TranscriptionResult` |
| `generateMusic` | `lyria-3-clip-preview` \| `lyria-3-pro-preview` | `{ contents: [{ parts: [{ text: prompt }] }] }` | Decodes `inlineData`/`inline_data` MP3 → `filesDir/ai_music/lyria_<ts>.mp3` + Room `TrackEntity` |
| `generateArtwork` | `gemini-3.1-flash-image-preview` → `gemini-2.5-flash-image` | `{ contents: [{ parts: [{ text: prompt }] }], generationConfig: { responseModalities: ["IMAGE"], imageConfig: { aspectRatio } } }` | Decodes `inlineData`/`inline_data` → `GeneratedArtworkResult(bytes, mimeType, modelUsed)` → `ArtworkOverrideStore` (`1:1`) or `filesDir/wallpaper_ai_*.png` (`9:16`) |

### State Management & Permissions

- **State Flows:** Unidirectional `StateFlow` / `SharedFlow` in `PlayerController`, `LibraryScanner`, `ErrorDispatcher`, `UiEvents`, `ErrorLogStore`, and the 15 coordinators (`SharingStarted.WhileSubscribed(5000)`). Scroll states (`24` lists, `12` grids) are LRU-cached in `NavigationStateCoordinator`.
- **Permissions (`AndroidManifest.xml`):**
  - Runtime: `READ_MEDIA_AUDIO` (API 33+) or `READ_EXTERNAL_STORAGE` (`maxSdkVersion="32"`), `POST_NOTIFICATIONS`, `WRITE_SETTINGS` (ringtone action via `RingtoneHelper`), `MediaStore.createWriteRequest`/`createDeleteRequest` `IntentSender` (API 30+), `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion="28"`).
  - Install-time: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK`, `MODIFY_AUDIO_SETTINGS`, `INTERNET`, `ACCESS_NETWORK_STATE`.
  - Never uses `MANAGE_EXTERNAL_STORAGE` or `RECORD_AUDIO`.

---

## 7. How to Run / Build / Test / Deploy

### Prerequisites
- **JDK:** 17+
- **Android SDK:** `compileSdk = 35`, `minSdk = 26`, `targetSdk = 35` (`ANDROID_SDK_ROOT` pre-configured; never create `local.properties`)
- **Gradle:** `8.10+` (`gradle` directly in the cloud container; `./gradlew` or `.\gradlew.bat` locally)

### Setup, Build & Test Commands

```bash
# 1. Compile debug Kotlin & resources (container / local)
gradle :app:compileDebugKotlin        # or ./gradlew :app:compileDebugKotlin

# 2. Run all 85 JVM unit test files
gradle :app:testDebugUnitTest --console=plain

# 3. Run a single unit test class
gradle :app:testDebugUnitTest --tests "com.pulse.player.net.NanoBananaArtworkTest"

# 4. Build Debug APK (outputs to app/build/outputs/apk/debug/)
gradle :app:assembleDebug

# 5. Build Release APK (uses preconfigured debug.keystore; outputs to app/build/outputs/apk/release/)
gradle :app:assembleRelease
```

### Deployment & Signing Notes
- `app/build.gradle.kts` configures both `debug` and `release` `signingConfigs` against `${rootDir}/debug.keystore` (`debug.keystore.base64` managed by AI Studio). Do not modify `signingConfigs`, `debug.keystore*`, or `versionCode`/`compileSdk`.
- Release `isMinifyEnabled` is `false`. No `.env` or Firebase config is needed; AI Studio builds & deploys APKs automatically after turn completion, while in-app optional Gemini/Lyria/NanoBanana features use `SettingsKeys.geminiApiKey`.

---

## 8. Conventions & Code Style

- **Formatting & Gradle Flags:** `kotlin.code.style=official`, `android.nonTransitiveRClass=true`, `android.useAndroidX=true` (`gradle.properties`).
- **Modular File Decomposition:** Large UI screens and DAOs are split into cohesive files (`*Sections.kt`, `*Cards.kt`, `*Dialogs.kt`, `*Coordinator.kt`, `MetadataAndFeatureDaos.kt`, `PlaylistAndStatsDaos.kt`, `ui/screens/layouts/*`), keeping most files under ~500 lines.
- **Compose Stability:** UI models (`Track`, `PlaybackUiState`, `SoundProfile`, `DeviceDspRule`, `RecycledTrackItem`, sealed states) carry `@Immutable`; screens collect via `collectAsStateWithLifecycle()`.
- **Theming Rule:** Never hardcode hex colors inside composables; consume `MaterialTheme.colorScheme`, `LocalPulseTokens.current`, or `LocalAccent.current`.
- **Testing & Accessibility Naming:** Interactive controls assign snake_case `Modifier.testTag("<feature>_<control>")`, minimum `48.dp` touch targets, and explicit `contentDescription` / `stateDescription`.
- **Database Paging & Safety:** Use `DAO_PAGE_SIZE = 250` chunking (`loadDaoPages` / `byIds`) and column projections (`TrackSummaryWithFav`) to avoid SQLite bind-parameter & `CursorWindow` limits; export Room JSON schemas into `app/schemas/`.
- **Architectural Invariants (`docs/DECISIONS.md`):**
  - `AudioTransitionController` is the sole writer of `player.volume`.
  - `SessionTracker` + `HistoryWriter` are the sole writers of `play_events`.
  - Hardware effects validate HAL support via `Capabilities` and catch OEM `AudioEffect` exceptions cleanly.

---

## 9. Known Issues, TODOs & Tech Debt

- **TODO / FIXME / HACK Comments:** Grep across `app/src/`, `build.gradle.kts`, and `README.md` finds **0** `TODO`, `FIXME`, `HACK`, or `XXX` comments.
- **Flavor & Manifest Drift (`app/build.gradle.kts` vs `README.md` / `docs/DECISIONS.md` / `Capabilities.kt`):**
  - `README.md` and `D01` describe `offline` (zero `INTERNET` permission) and `full` Gradle flavors, 12 player layouts, and 15 skins.
  - Reality: `app/build.gradle.kts` has no `productFlavors` (`INTERNET` is always in `AndroidManifest.xml`, `NETWORK_FEATURES_INCLUDED = true`), and the UI now ships **17** `PlayerLayoutMode`s and **24** `Skins`.
- **Decision `D08` vs Implementation (`PlaybackEngine.kt` / `AudioTransitionController.kt`):**
  - `D08` states ReplayGain must run inside a DSP `AudioProcessor` gain stage rather than modifying `player.volume`. Currently, ReplayGain attenuation still scales `player.volume` via `AudioTransitionController.setReplayGainScale`, paired with `LoudnessEnhancer` (`0..600` mB) for positive boost.
- **AI Studio Network Caveats (`FullNetworkGateway.kt`, `AiLabCoordinator.kt`):**
  - `transcribeAudio` loads up to `20 MB` (`MAX_INLINE_AUDIO_BYTES`) and Base64-encodes it into JSON; larger lossless tracks fail instead of streaming via resumable Files API.
  - Hardcoded model names (`"gemini-3.5-transcribe"`, `"gemini-3.8-flash"`, `"lyria-3-clip-preview"`, `"lyria-3-pro-preview"`, `"gemini-3.1-flash-image-preview"`) — `⚠️ UNCLEAR — verify` live Google AI API availability for audio/Lyria strings.
  - `SettingsKeys.geminiApiKey` is stored in plain Preferences DataStore rather than Android Keystore encryption, and `metadata.json`'s `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` is unused by `FullNetworkGateway`.
  - Generated wallpapers (`filesDir/wallpaper_ai_*.png`) create a new timestamped file each run without pruning older generated AI wallpaper files.
- **Partial / Schema-Only Features:**
  - Room tables `sources`, `cache_entries`, `chapters`, `artist_images`, and `track_moods` exist without full UI/sync flows.
  - `MediaLibraryTreeResolver` + `automotive_app_desc.xml` exist, yet `Capabilities.androidAutoAvailable` returns `Unsupported`.
  - `AudioBinaryTagPatcher` writes binary tags for MP3 and FLAC only; M4A/AAC/OGG/OPUS/WAV edits update Room DB only.
- **Performance Notes:**
  - `SmartPlaylistEngine.evaluate()` loads `db.tracks().availableOnce()` and up to `10,000` `play_events` rows into memory on each evaluation.
  - `isMinifyEnabled = false` in release builds increases final APK size.

---

## 10. Open Areas for Improvement

### 🚀 New Feature Ideas
1. **Remote Streaming Sources (`SourceEntity` / `CacheEntryEntity`):** Implement Subsonic, Jellyfin, and WebDAV server setup UI, Keystore credential storage (`authRef`), streaming URIs, and LRU offline download eviction on top of existing Room tables.
2. **Chapter Markers & Audiobook/Podcast Mode (`ChapterEntity`):** Parse ID3 `CHAP` / MP4 `chpl` chapters during scan and surface a chapter jump list beside `BookmarkEntity` markers inside `AudioControlsSheet`.
3. **Online Lyrics Lookup & Word-Level Sync (`LyricsEntity`):** Add optional LRCLIB lookup through `NetworkGateway` and render `WORD_LRC` / `TTML` syllable highlights in `NowPlayingLyricsPanel`.

### ✨ Existing-Feature Enhancements
4. **M4A/AAC & OGG/Opus Binary Tag Patching (`AudioTagWriter.kt`):** Extend `AudioBinaryTagPatcher` (or vet an Android TagLib binding per `D11`) so file tag edits and embedded cover art write-back work across `.m4a` and `.ogg` files too.
5. **User Tags, Moods & Star Ratings UI (`TrackTagEntity`, `TrackMoodEntity`, `TrackMetaEntity`):** Add editable 1–5 star rating, tag chips, and mood selectors directly in `TagEditorSheet` / `DetailScreen`, plus dedicated Tag/Mood browsing filters.
6. **AI Wallpaper History & Cleanup (`SkinThemeScreen.kt`, `AiLabCoordinator.kt`):** Surface a thumbnail gallery of previously generated `wallpaper_ai_*.png` backdrops in `SkinThemeScreen` with a delete/prune option so internal storage does not grow unbounded.
7. **Background Waveform Pre-Warming (`WaveformRepository`):** Offer an optional charging/idle work pass after scans to precompute waveform peaks cleanly without slowing initial library indexing.

### 🎨 UI Polish Opportunities
8. **Live Track Artwork in Layout & Theme Previews (`ThemePreviewCard`, `SurfaceSkinPreview`):** Feed the current playing track's artwork, palette, and real decoded waveform peaks into `PlayerCustomizeScreen` previews.
9. **Artist Hero Portraits (`ArtistImageEntity`):** Display artist banners on `ArtistsScreen` and `DetailScreen(kind="artist")` from local folder artwork (`folder.jpg` / `artist.jpg`) or optional gated lookup cached in `artist_images`.

### 🧭 UX Flow Improvements
10. **Align Product Flavors & Capability Registry (`app/build.gradle.kts`, `README.md`, `core/flags/Capabilities.kt`):** Either introduce real `offline` and `full` Gradle `productFlavors` (stripping `INTERNET` and `OkHttp` from `offline`) or update `README.md` and `Capabilities.androidAutoAvailable` so documented capabilities match runtime behavior.
11. **In-Sheet Nano Banana Prompt Customization (`TagEditorSheet.kt`):** Add a quick prompt field or art style chips (e.g., Minimal Vinyl, Neon Synth, Watercolor) when generating AI cover art in `TagEditorSheet` and `GenerateMusicScreen`.

### 🐛 Likely Bug Fixes
12. **Gemini Files API / Audio Chunking (`FullNetworkGateway.kt`):** Support tracks larger than `20 MB` (`transcribeAudio`) via Gemini Files API resumable upload instead of single-shot Base64 JSON encoding, and verify active transcription/Lyria model IDs.
13. **Android Keystore Encryption for API Keys (`SettingsStore.kt`):** Encrypt `SettingsKeys.geminiApiKey` with Android Keystore AES-GCM instead of plaintext DataStore persistence.

### ⚡ Performance & Code-Quality Wins
14. **True PCM `AudioProcessor` ReplayGain Stage (`D08`):** Move ReplayGain attenuation out of `AudioTransitionController.setReplayGainScale` (`player.volume`) into an ExoPlayer PCM float/16-bit `AudioProcessor` so volume transitions and ReplayGain headroom remain strictly decoupled.
15. **SQL-Aggregated Smart Playlist & Similarity Queries (`StatsDao`, `SmartPlaylistEngine.kt`):** Replace in-memory loading of `10,000` `PlayEventEntity` rows with indexed SQL `COUNT`/`MAX` projections per `trackId`.
16. **Enable R8 Release Shrinking (`app/build.gradle.kts`, `proguard-rules.pro`):** Validate keep rules for Room, Media3, Glance, and OkHttp and flip `isMinifyEnabled = true` on `release` builds.

---

## 11. Quick-Reference Cheat Sheet

| If you want to change… | Look at… |
| --- | --- |
| App name, package ID, SDK targets, dependencies | `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/src/main/res/values/strings.xml`, `metadata.json` |
| Manifest permissions, services, QS tiles, FileProvider | `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/` |
| Launcher icon & themed monochrome layer | `app/src/main/res/drawable/ic_launcher_{foreground,background,monochrome}.xml`, `app/src/main/res/mipmap-*/` |
| Color palette, `PulseTokens`, or 24 Skins | `app/src/main/java/com/pulse/player/ui/theme/{Color,Theme}.kt` |
| Bundled fonts, 3 presets, tabular numbers | `app/src/main/java/com/pulse/player/ui/theme/Type.kt`, `app/src/main/res/font/` |
| Navigation backstack, tablet panes, modal sheets | `app/src/main/java/com/pulse/player/ui/screens/{AppShell,Screen}.kt`, `ui/viewmodel/NavigationStateCoordinator.kt` |
| 17 player layouts, Now Playing, Driving Mode | `app/src/main/java/com/pulse/player/ui/screens/{NowPlayingScreen,PlayerLayoutMode,DrivingModeOverlay}.kt`, `ui/themes/PlayerThemes.kt`, `ui/screens/layouts/*`, `ui/theme/{immersive,namida,pixel}/*` |
| 15 transport button presets & arrangements | `app/src/main/java/com/pulse/player/ui/buttons/{ButtonPresets,ButtonArrangement,ButtonArrangementLayouts}.kt` |
| Seekbars, real PCM waveforms, spectrum visualizer | `app/src/main/java/com/pulse/player/ui/screens/SeekBarControls.kt`, `ui/components/{WaveformSeekBar,WavyMusicSlider,NowPlayingSpectrumVisualizer}.kt`, `data/waveform/{WaveformExtractor,WaveformRepository}.kt` |
| Media3 service, ExoPlayer, crossfade, sleep timer | `app/src/main/java/com/pulse/player/playback/{MusicPlaybackService,PlaybackEngine,PlayerController,AudioTransitionController,SleepTimerEngine}.kt` |
| EQ, AudioFx, Mono PCM, Device DSP rules | `app/src/main/java/com/pulse/player/playback/{AudioFx,DspMath,AudioDeviceMonitor,MonoDownmixAudioProcessor}.kt`, `ui/viewmodel/PlaybackFxCoordinator.kt`, `ui/screens/EqualizerScreen.kt` |
| Room DB entities, FTS4, DAOs, migrations | `app/src/main/java/com/pulse/player/data/db/{Entities,PulseDb,Daos,MetadataAndFeatureDaos,PlaylistAndStatsDaos}.kt` |
| DataStore settings keys, defaults & JSON codecs | `app/src/main/java/com/pulse/player/data/settings/{SettingsModelsAndKeys,SettingsStore,SettingsJsonCodecs,VisualAndGestureModels}.kt` |
| MediaStore / SAF scan, binary tag write, cover overrides | `app/src/main/java/com/pulse/player/data/scan/{LibraryScanner,SafScanner,AudioTagWriter,ArtworkOverrideStore,ReplayGainTagReader,StorageDeleteHelper}.kt` |
| Classic, Compat & Full Archive Backup / Restore | `app/src/main/java/com/pulse/player/data/backup/*`, `data/favorites/*`, `ui/viewmodel/LibraryBackupCoordinator.kt` |
| AI Transcribe, Lyria Music & Nano Banana 3 Artwork | `app/src/main/java/com/pulse/player/net/{NetworkGateway,FullNetworkGateway}.kt`, `ui/viewmodel/AiLabCoordinator.kt`, `ui/screens/{TranscribeScreen,GenerateMusicScreen,SkinThemeScreen}.kt`, `ui/components/TagEditorSheet.kt` |
| Offline Error Log, crash recovery & diagnostics | `app/src/main/java/com/pulse/player/data/errorlog/*`, `core/error/ErrorFramework.kt`, `data/{CrashLogStore,AppError}.kt`, `ui/screens/ErrorLogScreen.kt`, `ui/components/{DiagnosticsDialog,ErrorLogDetailAndExportSheets}.kt` |
| Multi-range Recap, history manager & local recommendations | `app/src/main/java/com/pulse/player/library/{RecapAggregator,RecommendationEngine,TrackSimilarityEngine}.kt`, `playback/{HistoryWriter,ExternalHistoryParser}.kt`, `ui/screens/{RecapScreen,ListeningHistoryScreen,ForYouDiscoverySections}.kt` |
| Glance home widget, 6 QS tiles & shortcuts | `app/src/main/java/com/pulse/player/ui/widget/{PlayerWidget,WidgetStateStore}.kt`, `playback/{PulseQuickTileService,QuickSettingsTiles}.kt`, `system/LauncherShortcuts.kt` |
| Capability flags & HAL hardware queries | `app/src/main/java/com/pulse/player/core/flags/Capabilities.kt` |
| JVM unit tests (`85` files) | `app/src/test/java/com/pulse/player/` (`gradle :app:testDebugUnitTest --console=plain`) |

---

## How to Use This Document

Read sections 1–6 for context, then jump to section 10 to pick an improvement area.
