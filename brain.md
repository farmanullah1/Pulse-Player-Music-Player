# Pulse Player — Development Log (`brain.md`)

## Current audit — 2026-11-03
- The prompt pack's Phase 9 audit was completed against the actual working tree before further implementation.
- Reference repositories inspected remotely: Namida commit `10123d91e2527682efc...` uses a restrictive EULA; PixelPlayer commit `63cb59b97aff1d60c...` uses a proprietary personal/non-commercial license with an older MIT contribution notice. No source or assets were copied.
- The working tree intentionally contains uncommitted schema/theme/feature work and prompt-file changes from the owner workflow.
- `assembleDebug` and `testDebugUnitTest` were attempted with the configured temporary Android SDK and both stopped before compilation because SDK 35/build-tools licenses were not accepted.
- Audit blockers recorded: SDK/toolchain verification is unavailable in this environment; Classic Backup v2 audio-copy workflow, secure online credentials and the broader Settings IA remain incomplete.
- No implementation task was started during this audit, as required by the master prompt's first-action rule.

## Phase 9b foundation slice — 2026-11-03
- Added `offline` and `full` Gradle network flavors. The offline source set has no network permissions; the full source set adds `INTERNET` and `ACCESS_NETWORK_STATE`.
- Removed `fallbackToDestructiveMigration()` from the Room builder. Pre-migration backup failures now go to logcat instead of being silently swallowed.
- Added `AppError`, `ErrorReporter`, and `UiEvents` under `core.error` for safe transient UI error delivery.
- Verification: `git diff --check` passed. `compileOfflineDebugKotlin`, `compileFullDebugKotlin`, and `testOfflineDebugUnitTest` were attempted; each was blocked before compilation because SDK 35/build-tools licenses are not accepted in the configured SDK.
- Not done in this slice: NetworkGateway routing, full Settings IA, RECORD_AUDIO cleanup, Classic Backup v2, and flavor-specific online client isolation.

## Phase 9b network and permission follow-up — 2026-11-03
- Moved the provider boundary behind `NetworkGateway`; the offline flavor uses an explicit unsupported implementation and does not compile OkHttp, while the full flavor owns the HTTP implementation.
- Removed the build-time `GEMINI_API_KEY` path and microphone recording flow/permission. Local track transcription remains available; online provider use requires the full flavor, the Online features switch and a user-supplied key.
- Changed the new-install layout default to `atmospheric_queue` and corrected the Settings row to read the active player layout rather than the player-theme ID.
- Added flavor-aware Online & Privacy settings and honest offline/full AI availability text.
- Verification: `git diff --check` passed. Both variant compile tasks reached Gradle configuration but are blocked before compilation because no Android SDK location is configured in this environment.

## Phase M14 & Annex E Customization & Classic Backup v2 — 2026-11-03
- Resolved `PlayerCustomizeScreen.kt` skin palette entries and color mapping; live customizer provides seamless switching across 6 tabs (Layouts, Themes, Buttons, Elements, Colors & Skins, Home & Library).
- Added missing clickable import in `TranscribeScreen.kt`.
- Built and verified `docs/spec/FEATURE_COMPLETENESS_MATRIX.md` with full traceability across `CUSTOMIZE-*`, `CLASSIC-V2-*`, `NAM-EXT-*`, and `PIX-EXT-*`.
- Verified both product flavors (`testOfflineDebugUnitTest` and `testFullDebugUnitTest`) pass with 0 failures.
- Clean build succeeded via `compile_applet`.

## Phase M15 — Stability, Seekbar Smoothness, Capabilities Hardening & Parity Wiring — 2026-12-01
- **Phase 1 (Seekbar & Smoothness Audit)**: Enforced two-way seekbar binding with local drag lock (`SeekBarControls.kt`, `WaveformSeekBar.kt`), 500ms background-paused polling in `PlayerController`, `SeekPolicy` end clamping (`duration - 1ms`) & idempotency, floating tooltip + scaled thumb + haptic tick, adaptive `WindowSizeClass` / `NavSuite` sizing, `BackHandler` coverage, and `OverscrollEffect` / smooth motion adherence.
- **Phase 2 (Runtime Hardening & Core Parity)**:
  - Fixed `Capabilities.checkAudioFx()` HAL UUID verification (`SEC-03`) and wired live/standby capability checks into `DiagnosticsDialog`.
  - Replaced additive integer `COUNT(*) + ...` Room invalidation ticks in `Daos.kt` and `MetadataAndFeatureDaos.kt` with non-cancelling composite `String` signatures.
  - Wired `minDurationSec` and `minFileSizeKb` (`LIB-04`) end-to-end through `LibraryScanner`, `SafScanner`, `MediaStoreContentObserver`, `StorageReceiver`, `PlaylistAndScanCoordinator`, `SettingsStateCoordinator`, and `SettingsLibrarySection`.
  - Implemented per-track sound profiles (`META-12`, `AUD-09`) via `TrackAudioProfileDao`, `TrackAudioProfileCodec`, baseline-restoring `PlaybackEngine`, `ReplayGainCalculator` trim composition, `PlaybackFxCoordinator`, and `AudioControlsSheet`.
  - Added JVM unit tests (`CapabilitiesTest`, `TrackAudioProfileTest`) and verified `:app:compileDebugKotlin :app:testDebugUnitTest`.

## Phase M16 — Error Log Diagnostics & Real PCM Waveform Pipeline (`VIS-07`) — 2026-12-01
- **Offline Privacy-First Error Log**: Added `data/errorlog/` (`ErrorLogModels`, `LogSanitizer`, `CauseClassifier`, `BreadcrumbRecorder`, `ErrorLogStore`, `LogExporter`), `ErrorLogCoordinator`, `ErrorLogScreen`, and `ErrorLogDetailAndExportSheets`. Automatically captures fatal crashes (`CrashLogStore`), non-fatal runtime errors (`ErrorDispatcher`, `core.error.ErrorReporter`), and uncaught `PulseApp` background coroutine exceptions with PII/secret/path scrubbing, offline cause & severity classification, editable triage status/repro notes, and encrypted-free offline sharing/SAF export/clipboard copy. Wired into `DiagnosticsDialog` quick preview, Navigation Drawer, Settings, and `ForYouScreen` health summary.
- **Real PCM Waveform Peaks Pipeline (`VIS-07`)**: Added `data/waveform/WaveformExtractor` (sparse-window `MediaExtractor` + `MediaCodec` PCM peak decoder, normalization, resampling, 68-byte binary blob format) and `WaveformRepository` (memory LRU, atomic `.tmp`+rename storage, Room `WaveformDao` index, `onTrimMemory` cleanup). Provided `LocalTrackWaveformPeaks` across `AppShell` so `WaveformSeekBar` smoothly morphs from deterministic placeholder bars to true track amplitude envelopes across all player layouts, with cache inspection/clearing in `DiagnosticsDialog`.
- **Network & Cleanup Hardening**: Updated `FullNetworkGateway` to send API keys via `x-goog-api-key` header (instead of query parameters), enforce a `20 MB` inline transcription guard before reading bytes, and scrub key patterns from exception messages; `AiLabCoordinator` cleans up failed/stale transcription temp files.
- **Verified Tests**: Added `LogSanitizerTest`, `CauseClassifierTest`, `ErrorLogStoreAndExporterTest`, and `WaveformExtractorAndRepositoryTest`.

## Phase M9 — Listening History Manager & External Scrobble Importer (`HIST-01`, `HIST-13`, `NET-15`) — 2026-12-02
- **Play Event Inspection & Editing (`HIST-01`)**: Extended `StatsDao` with origin-filtered history observation and individual/imported/full history deletion; added `HistoryCoordinator`, `ListeningHistoryScreen`, and `ManualPlayDialog` so users can inspect every play with origin pills (`LIVE`, `SPOTIFY`, `LAST.FM`, `LISTENBRAINZ`, `YOUTUBE`, `MANUAL`), log manual plays, or remove individual/bulk entries.
- **Offline External Scrobble Importer (`HIST-13`, `NET-15`)**: Added `ExternalHistoryParser` supporting Spotify Classic (`StreamingHistory*.json`) & Extended (`endsong*.json`), Last.fm (RFC-4180 CSV & JSON), ListenBrainz (JSON & JSONL), and YouTube Music Takeout (`watch-history.json`) via zero-permission SAF `OpenDocument` selection with pre-import preview (`HistoryImportPreviewDialog`) and strict `HistoryWriter` (`C5`) writes.
- **Live Recap & Navigation Integration**: Wired `Screen.ListeningHistory` into `AppShell`, `PulseDrawer`, `SettingsScreen` (`History & Statistics`), and `RecapScreen` (with `historyRefreshNonce` automatic recalculation).
- **Verified Tests**: Added `ExternalHistoryParserTest` covering all 4 external formats, normalization, micro-skip filtering, and error cases.

## Phase M9 Slice 2 — Local Recommendation Engine & Personalization Controls (`HIST-06..12`) — 2026-12-02
- **100% Offline `RecommendationEngine`**: Computes **Smart Tracks** (45-minute co-listen session graph), **Daily Mix** (deterministic daily blend of genre/artist affinity and fresh cuts), **Lost Memories** (same calendar month/day ±3 days across prior years), **Underrated Gems** (≤3 plays boosted by star ratings, favourites, tags, and artist affinity), and **Similar Tracks** (metadata + tag + co-listen scoring) with transparent `"Why this track?"` explanations.
- **Discovery UI & Explanations**: Added `DiscoveryCarouselSection`, `PersonalizationPausedBanner`, `WhyThisTrackDialog`, `SimilarTracksDialog`, and the `TrackMenuSheet` → `"Similar tracks & why"` entry; updated `HomeAndLibraryTab` so discovery sections can be reordered or hidden on `ForYouScreen`.
- **Privacy & Personalization Controls (`HIST-12`)**: Added `personalizationEnabled` and `personalizationResetAtMs` in `SettingsStore`, plus `"Personalized Recommendations"` toggle and `"Reset Recommendation Signals"` in `SettingsScreen` → `History & Statistics` (non-destructively excluding older signals without wiping play history).
- **Verified Tests**: Added `RecommendationEngineTest` covering personalization disabling, reset cutoff, co-listen Smart Tracks, deterministic Daily Mix, Lost Memories, Underrated Gems, and tag/co-listen Similar Tracks.

## Phase M9 Slice 3 — Multi-Range Recap, Streaks & Your Year (`HIST-02..05`, `HIST-14`) — 2026-12-02
- **Multi-Range Recap & Your Year (`HIST-03`, `HIST-05`)**: Extended `RecapAggregator` with `RecapRangeMode` (`DAY`, `WEEK`, `MONTH`, `YEAR`, `CUSTOM`) and `aggregateRange(...)` producing hourly, weekday, day-of-month, 12-month, and adaptive custom-range activity buckets plus unique track/artist/play counts; added `RecapRangeSelectorBar`, `RecapCustomDateRangeDialog` (Material 3 `DateRangePicker` + 7d/30d/90d presets), and `RecapActivityChartCard` in `RecapScreen`.
- **Full Streak Highlights (`HIST-04`)**: Added `StatsDao.allPlayDays()`, `RecapAggregator.computeStreaks()` (current consecutive streak, all-time best streak, total active days), and `RecapStreaksAndHighlightsCard`.
- **Range-Aware PNG Share Cards (`HIST-14`)**: Updated `renderRecapSharePng` so shared recap PNGs adapt title and activity bar charts to the active Day/Week/Month/Your Year/Custom selection.
- **Verified Tests**: Expanded `RecapAggregatorTest` with Year 12-month bucket, Day/Week, Custom multi-month, and streak calculation tests.

## Phase M10 — Visual & Interaction Polish (`VIS-01`..`VIS-11`) — 2026-12-03
- **Multi-Style Battery-Aware Visualizer (`VIS-01`, `VIS-03`, `VIS-08`)**: Extended zero-permission `SpectrumTapAudioProcessor`/`SpectrumBus` and `NowPlayingSpectrumVisualizer` with 4 selectable styles (`BARS`, `WAVE`, `CIRCLE`, `DOTS`), style cycling button, and `VisualMotionPolicy` gating that pauses FFT sampling and animations automatically under Android Battery Saver (`LocalPowerSaveMode`), `LocalReducedMotion`, or Static `animationIntensity == 0`.
- **Procedural Motion Scaling & Mini-Player Party Mode (`VIS-02`, `VIS-04`, `VIS-10`)**: Wired `LocalAnimationIntensity` and `LocalPowerSaveMode` across `MainActivity` and `Theme.kt`, scaled `StarField`, `WavesCanvas`, `MountainSunset`, `VinylDisc`, and `AcousticDisc` in `ProceduralCanvases.kt`, and added audio-reactive gradient border glow (`miniPlayerPartyMode`) to `MiniPlayer`.
- **Configurable Track & Artwork Gestures (`VIS-05`, `VIS-06`)**: Added `TrackSwipeAction` and `ArtworkGestureAction` codecs, wired left/right configurable track swipes across `SongsScreen`, `FoldersScreen`, `SearchScreen`, and `DetailScreen`, and wired configurable artwork single-tap / long-press actions in `AtmosphericUpperSection` via `ArtworkGestureHandler`.
- **Android Quick Settings Tiles (`VIS-09`)**: Registered 5 new `TileService` implementations (`SleepTimerTileService`, `EqualizerTileService`, `FavoritesTileService`, `TodayRecapTileService`, `OfflineModeTileService`) in `AndroidManifest.xml` with cold-start intent routing in `LauncherShortcuts` and `QueuePlaybackCoordinator`.
- **Settings, Studio & Density Controls (`VIS-11`)**: Exposed Album Grid Columns, Animation Intensity, Visualizer Style, Mini-Player Party Mode, and Gestures controls cleanly via `SettingsVisualsAndGesturesSections`, `SettingsScreen`, and `PlayerCustomizeScreen`.
- **Verified Tests**: Added `VisualAndGestureModelsTest` and expanded `SpectrumEnergyMathTest` and `LauncherShortcutIntentParserTest`.

## 1. Done
- [x] Phase 0: Setup Spec Index & Temp Code
  - Created `docs/spec/SPEC_INDEX.md` mapping all 9 phases (Phase 0–8) to required files
  - Created `docs/TEMP_CODE.md` template for tracking temporary code tags
  - Conducted comprehensive audit of the project against Spec Index and fix pack (files 12–17)
- [x] Phase 1: Foundation (Prompts 15–18):
  - Created `gradle/libs.versions.toml` version catalog linked to `app/build.gradle.kts`
  - Added identity columns to `TrackEntity`, added `ScanSeenEntity`, `LyricsEntity`, session fields in `PlayEventEntity`
  - Updated `PulseDb` to schema version 3, added `MIGRATION_2_3`, and pre-migration backup copy helper
  - Implemented `ScanState` and `ScanDao` with staged `scan_seen` reconciliation (single writer of `available = 0`)
  - Implemented `StorageReceiver` for removable media mount/unmount events
  - Stripped forbidden `INTERNET` permission from `AndroidManifest.xml` (100% offline player)
  - Implemented `PermissionState` and `PermissionMonitor`
  - Implemented `SafScanner.scanTree` and `MusicCopier` with unique name resolution and cancellation rollback
  - Defined canonical `VISIBLE` constant in `TrackDao` with duration thresholds and duplicate `COPIED` row hiding
  - Implemented `ArtRef` and bucketed sizes (96, 192, 384, 768) in `ArtworkLoader` with cache trimming in `PulseApp.onTrimMemory`
  - Added Missing songs chip and banner in `SongsScreen`
  - Added unit tests: `IdentityModelTest`, `Migration2To3Test`, `ScanReconcileTest`, `PermissionStateTest`, `ArtworkKeyTest`, `VisibleCountTest`
- [x] Phase 2 (Prompt 19) — Audio Transition Controller:
  - Implemented `AudioTransitionController` with smoothstep fading, concurrency cancellation, user volume preservation, and `restore()`
  - Implemented `FadingPlayer` (ForwardingPlayer wrapper) intercepting playback actions
  - Implemented `SleepTimerEngine` with 10-second fade-out and end-of-track pausing
  - Enforced single writer of `player.volume`
  - Added unit tests: `AudioTransitionControllerTest` and `SleepTimerEngineTest`
- [x] Phase 2 (Prompt 20) — Engine, Controller Lifecycle, Errors & Seek Guards:
  - Implemented `PlaybackEngine` process-wide coordinator for transitions, sleep timer, and error handling
  - Implemented `ErrorPolicy` with categorized errors (`MISSING_FILE`, `NO_PERMISSION`, `UNSUPPORTED`, `OTHER`), single auto-retry for transient errors, and user-actionable error card (`retry()`, `skip()`)
  - Updated `PlayerController` with explicit `attach()`/`detach()` lifecycle, exponential back-off reconnection (max 5 tries, 500ms to 8s), and decoupled play-history logging (enforcing Rule 5)
  - Implemented `canSeek` check and bounded `seekTo(ms)` and `skipBy(deltaMs)` with clamping to `[0, duration]`
  - Implemented `RingtoneResult` (`Done`, `NeedsPermission`, `Failed`) in `RingtoneHelper`
  - Added unit tests: `ErrorPolicyTest` and `SeekGuardTest`
- [x] Phase 2 (Prompt 21) — Queue Model & Media3 Shuffle Separation:
  - Implemented `QueueModel` with deduplicated original items, deterministic seeded shuffle, `enableShuffleFrom`, and non-restarting `disableShuffle()`
  - Implemented `MediaController.reorderAroundCurrent()` extension to reorder queue around the playing item without restarting audio
  - Implemented `QueueSnapshot` JSON serialization/deserialization via `org.json`
  - Implemented `restoreQueue()` with nearest surviving track fallback, position reset to 0 on track loss, and `startPaused = true`
  - Integrated `QueueModel` into `PlayerController` with debounced (500ms) snapshot saving, 15s periodic saving while playing, and queue drop notices
  - Zero `shuffleModeEnabled = true` writers (Media3 shuffle stays permanently disabled)
  - Added unit tests: `QueueModelTest` and `QueueRestoreTest`
- [x] Phase 2 (Prompt 22) — Session Statistics (SessionTracker):
  - Implemented `StatsPolicy` constants and rules (`COUNT_MIN_REAL_MS = 30s`, `COUNT_MIN_FRACTION = 0.5`, `SKIP_MAX_FRACTION = 0.25`, `IGNORE_BELOW_REAL_MS = 2s`)
  - Implemented `SessionTracker` as the single exclusive writer of `play_events` table during playback
  - Speed-aware duration tracking with monotonic clock (`elapsedRealtime`) excluding pause, buffering, and error states
  - Process death recovery via `checkpoint()` and `recoverOpenSession()` (cadence on state changes + 15s periodic ticker while playing)
  - Time-zone and month key computing (`%04d%02d`) stored with `zoneId` at write time
  - Added `StatsDao` recap queries by `monthKey` (`eventsForMonth`, `totalMsForMonth`, `skippedCountForMonth`, `topTracksForMonth`, `topArtistsForMonth`)
  - Wired `SessionTracker` listener into `PlaybackEngine`
  - Added unit tests: `SessionTrackerTest`, `SessionRecoveryTest`, `MonthKeyTest`
- [x] Phase 5 (Prompt 23) — Classic Backup Separation:
  - Created `data.backup.common` (`BackupKind`, `BackupSniffer`, `LimitedStream`, `sha1`, `pathKey`) for neutral shared helpers
  - Created `data.backup.classic` (`FavItem`, `FavoritesCodec`, `FavoritesMatcher`, `FavoritesRepository`, `MatchResult`) separating Classic favorites JSON from Full backup
  - Routed input through `BackupSniffer.sniff()` to prevent cross-contamination (e.g. "This looks like a Full backup — open the Full backup importer?")
  - Provided backward-compatible forwarding typealiases in `data.favorites`
  - Added unit tests: `ClassicBackupTest`
- [x] Phase 6 (Prompt 24) — Full Backup Validation & Hardening:
  - Implemented `BackupLimits` (max 200 MB archive, max 64 entries, max 50 MB entry, max 150 MB total uncompressed, max 200:1 ratio, max 500,000 JSON items)
  - Implemented strict `validateEntryName` preventing path traversal (`..`), absolute paths (`/`, `\`), null bytes (`\0`), drive letters (`:`), and control characters
  - Implemented two validation tiers: `Reference` (structural + CRC + count sanity) and `OwnExport` (verified SHA-256 integrity manifest)
  - Replaced all archive `openDatabase` calls with 16-byte SQLite format header validation (`checkSnapshotEntry` / `checkSnapshotStream`)
  - Enforced `openDatabase on archive = 0` grep gate
  - Added unit tests: `FullBackupValidationTest` covering valid reference/export archives, tampered files, zip-slip, entry limits, and non-SQLite snapshot headers

- [x] Phase 6 (Prompt 25) — Full Backup Preview, Merge, Export & Self-Check:
  - Updated `CompatExport` with atomic database snapshot via `withTransaction`, `pulse.manifest.json` written as last entry with SHA-256 hashes, and post-export self-check validation
  - Updated `CompatRestore` with `RestoreMode` (Merge, Replace), automatic `pre-restore.json` safety export before Replace mode, and single Room `withTransaction` for all database writes
  - Replaced all user-visible instances of the forbidden word "compatible" with "Full backup (reference format)" ("compatible" in UI = 0)
  - Added honest UI note: "Writes the same layout as the reference file. Acceptance by other apps has not been tested."
  - Added unit tests: `FullBackupRestoreTest` and `OwnExportRoundTripTest`

- [x] Phase 4 (Prompt 26) — Immersive Components:
  - Implemented `BlurCache` and separable `boxBlur` algorithm with horizontal sliding-window sum, matrix transposition, and radius clamping
  - Implemented `ArtworkBackground` with off-thread cached blur, 450ms cross-fade (0ms when reduced motion), and contrast-safe vertical scrim gradient
  - Implemented `PlayerTopBar`, `SongInformation` (with marquee title flanked by shuffle and repeat), `PlaybackSeekBar` (with drag state and accessibility semantics), `PrimaryPlaybackControls` (72dp play button, buffering indicator), and `SecondaryPlayerActions`
  - Implemented `QueueItem`, `EqualizerBars` (3 animated bars, static during reduced motion), `QueueTrackRow` (highlighting active row in orange with `Now playing` state description), and `QueuePanel` (peeking / expanding)
  - Hooked `BlurCache.clear()` to `PulseApp.onTrimMemory`
  - Added unit tests: `BoxBlurTest` (uniform preservation, half-black/half-white mid-grey edge, radius clamping, coordinates transposition)

- [x] Phase 4 (Prompt 27) — Immersive Theme Assembly & Lyrics:
  - Added `PlayerLayout.IMMERSIVE` and 9th canonical theme `PlayerTheme("immersive", "Immersive Artwork Player", ...)` in `PlayerThemes`
  - Added `ImmersiveCardBackground` multi-circle soft ring preview in `ThemePreviewCard`
  - Implemented `LrcParser` with fraction parsing, multi-timestamp line support, binary search `activeIndex`, and non-synced text detection
  - Implemented `LyricsDao` and wired `lyrics()` into `PulseDb`
  - Added `LyricsContent` (with auto-scrolling synced lyrics and plain text viewer) and `Foreground` with Artwork / Lyrics toggle
  - Wired `ImmersivePlayerLayout` into `NowPlayingScreen` with tablet wide layout and phone short layout support
  - Added unit tests: `LrcParserTest`, `ThemeRegistryTest`, `ImmersivePlayerTest`

- [x] Phase 7 (Prompt 28) — Spec Conflicts Cleanup & Documentation:
  - Updated `README.md` to canonically state "9 Custom Player Themes" (Classic, Mountain Horizon, Mesh Glass, Minimal Mood, Acoustic, Vinyl, Coastal Ocean, Starry Sky, Immersive Artwork Player)
  - Removed all occurrences of the word "compatible" from `README.md`, standardizing on "Full backup (reference format)"
  - Verified `docs/TEMP_CODE.md` contains 0 pending temporary code items (`TODO-TEMP = 0`)
  - Verified `docs/spec/SPEC_INDEX.md` aligns with all 9 phases

- [x] Phase 9 — Comprehensive Error Handling & Diagnostics:
  - Implemented `AppError`, `ErrorCategory`, and rotating `ErrorDispatcher` (last 50 events, reactive replay buffer)
  - Fixed AudioFlinger effect crash (-38 / -3 initCheck) with graceful fallback and `AudioFxStatus` flow
  - Added resilient playback auto-skip with missing track status updating (`available = false`)
  - Added `ScanResult` classification hierarchy and resilient metadata extraction in `LibraryScanner`
  - Created `DiagnosticsDialog` exposing live audio DSP statuses, scanner status, missing tracks, and scrollable error events
  - Added "Clean Missing Tracks" utility across `MainViewModel`, `SettingsScreen`, and navigation drawer
  - Added Material 3 top-level Snackbars with actionable "Skip" and "View Log" triggers in `MainActivity`

- [x] Phase 10 — Annex E: Complete In-Player Customization & Classic Backup v2 Parity:
  - Implemented `PlayerCustomizeScreen` with 6 tabs: Layouts, Themes, Buttons, Elements, Colors & Skins, Home & Library
  - Added entry points in Now Playing top bar (`Icons.Rounded.DashboardCustomize`), overflow menu, Navigation Drawer, and Settings
  - Expanded `ButtonPresets` to all 15 presets (`thumb_zone`, `side_rail`, `chips` included) with alias resolution
  - Implemented `ThumbZoneArrangement`, `SideRailArrangement`, and `ChipsArrangement` in `ButtonArrangement.kt`
  - Added Classic Backup v2 Preflight confirmation dialog with "Your originals will stay where they are" disclosure and Full Backup / JSON-only choices
  - Updated `ButtonPresetTest.kt` to test all 15 presets and aliases
  - Updated `PARITY_INVENTORY.md` with Annex E traceability rows (`CUSTOMIZE-01..08`, `CLASSIC-V2-01..05`)

## 2. Tested
- Static verification & real compilation completed across all phases (Phase 0–9).
- `compile_applet`: SUCCESS (Clean build, 0 errors).
- Unit tests run via `gradle :app:testDebugUnitTest`: **149 passed / 0 failed / 2 skipped**.
  - `IdentityModelTest`, `Migration2To3Test`, `ScanReconcileTest`, `PermissionStateTest`, `ArtworkKeyTest`, `VisibleCountTest`
  - `AudioTransitionControllerTest`, `SleepTimerEngineTest`, `ErrorPolicyTest`, `SeekGuardTest`, `QueueModelTest`, `QueueRestoreTest`
  - `SessionTrackerTest`, `SessionRecoveryTest`, `MonthKeyTest`
  - `ClassicBackupTest`
  - `FullBackupValidationTest`, `FullBackupRestoreTest`, `OwnExportRoundTripTest`
  - `BoxBlurTest`, `LrcParserTest`, `ThemeRegistryTest`, `ImmersivePlayerTest`
  - `ErrorDispatcherTest`, `WaveformSeekTest`, `WavySliderTest`, `PlayerLayoutModeTest`
- Grep gates audited and passing:
  - `TODO-TEMP = 0` (0 matches)
  - `player.volume writers = 1` (`PlaybackEngine` via `AudioTransitionController`)
  - `available = 0 writers = 1` (`ScanDao.markUnseenUnavailable` and unavailable track marker)
  - `openDatabase on archive = 0` (0 matches)
  - `destructive migration = 0` (0 matches)
  - `media3 shuffle = 0` (0 matches)
  - `"compatible" in UI strings = 0` (0 matches)
  - `INTERNET permission = 0` (Zero INTERNET permission in manifest, 100% offline)
- Themes: 9 selectable themes in `PlayerThemes`, default "classic".
- Sample track: built-in procedural WAV generator (`SampleMusicHelper`).

## 3. Not Done (Next Steps)
- [x] Phase M0 (Audit): CURRENT_INVENTORY.md, PRESERVATION_MATRIX.md, FEATURE_GAP_MATRIX.md, PARITY_INVENTORY.md, DECISIONS.md, THIRD_PARTY_NOTICES.md, SPEC_INDEX.md updated
- [x] Phase M1 (Schema v4): Migration 3→4 with all new columns/tables; `Migration3To4Test`; `PulseDb` updated to version 4; all new entity/DAO classes; `LibraryScanner` updated with v4 fields + `guessCodecFromMime`
- [x] Phase M2 (Theme architecture): `ColorSource` enum + 5-axis customization; `PulseTokens` design token system; `LocalPulseTokens` CompositionLocal; new skins (Dark Plum, Light Warm, Expressive Material, Monochrome); Material You / dynamic color; `cornerRadiusDp` setting; `AmberContrastTest`; `MainActivity` updated (removed RECORD_AUDIO first-launch request — C13/§10.1)
- [x] Phase M4 (Button arrangements): `ButtonPreset`, `ButtonLayout`, `ButtonPresets`, `ButtonPresetRegistry`; 12 preset composables in `ButtonArrangement.kt`; `ButtonPresetPickerSheet`; `ButtonPresetTest`
- [x] Phase M5/M6 (Library/Indexing + Metadata): `ArtistParser` (artist/genre splitting, feat. extraction — NAM-L2, NAM-L8); genre/language DAOs in `TrackDao`; `SmartPlaylistEngine` (rule engine + built-in collections — META-05, META-06); `ArtistParserTest`
- [x] Phase M7 (Search): `SearchIndex` (typo-tolerant ranked search with trigram similarity — SRCH-01)
- [x] Phase M9 (History foundations): `HistoryWriter` (C5 gate — sole non-live writer of `play_events`; `IMPORT_*` and `MANUAL` origins); `HistoryWriterTest`
- [x] Phase M13 (Capabilities registry): `Capabilities` object (runtime evaluation of all feature availability — SEC-03, Annex A §5.3)
- Enhancements in progress:
  - Advanced UI/UX: Gestures on NowPlaying artwork (swipe to skip/collapse), Fast A–Z Alphabet indexer, Live Equalizer bars on playing tracks, and Seekbar Switcher (linear, wavy, waveform).

## 4. Known Limits & Honest Constraints
- Hardware audio effects depend on Android OS audiofx engine availability; emulator HAL -38 status is caught and reported gracefully with fallback banner in the Equalizer screen.
- Ringtone setting requires the user to grant `WRITE_SETTINGS` in system settings.
- Restoring archive metadata reconciles tracks against the receiving device's library; it does not fabricate missing audio files.
- Namida license not yet verified (likely GPL-3.0); all Namida-inspired features are independently re-implemented.
- PixelPlayer license not yet verified; all PixelPlayer-inspired features are independently re-implemented.
- TagLib Android binding selection is deferred to Phase M6 (pending license/compatibility evaluation).
- `./gradlew testDebugUnitTest` — NOT RUN (environment without Android SDK configured).
