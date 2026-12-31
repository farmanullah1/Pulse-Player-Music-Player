<div align="center">

<img src="docs/assets/favicon.svg" width="96" alt="Pulse Music Player icon">

# Pulse Music Player

### A private, expressive, offline-first music player for Android

Built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Media3 (ExoPlayer)**, **Room**, and **Jetpack Glance**.

<p>
  <img src="https://img.shields.io/badge/platform-Android%208.0%2B%20(API%2026%E2%80%9335)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android">
  <img src="https://img.shields.io/badge/Kotlin-2.1.10-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Customization-8%20Studios-FF6DAA?style=flat-square" alt="8 Customization Studios">
  <img src="https://img.shields.io/badge/Player%20Layouts-18-FF9F1C?style=flat-square" alt="18 Player Layouts">
  <img src="https://img.shields.io/badge/Skins-25-C084FC?style=flat-square" alt="25 Skins">
  <img src="https://img.shields.io/badge/Sample%20Songs-12%20Offline-00C3FF?style=flat-square" alt="12 Offline Sample Songs">
  <img src="https://img.shields.io/badge/privacy-local--first-22C55E?style=flat-square" alt="Local first">
</p>

<br>

<img src="docs/screenshots/hero-banner.jpg" width="100%" alt="Pulse Music Player showcase banner featuring the Library, Frosted Glass player, and Equalizer">

<br>

[Screenshots](#-screenshots) · [Customization Center](#-full-customization-center) · [Listening Rituals](#-listening-rituals--craft) · [Features](#-features-at-a-glance) · [Frosted Glass](#-frosted-glass--dynamic-blur) · [Sample Music](#-built-in-sample-music-library) · [Backups](#-backup--restore) · [Build Guide](#-build-requirements--commands)

</div>

---

## ✨ Why Pulse Music Player?

Pulse Music Player is a fast, local-first Android audio player that pairs audiophile playback tooling with calm, tactile visuals. Enjoy a complete offline music experience right out of the box—complete with **12 synthesized stereo sample songs**, synced lyrics, curated starter playlists, **18 interchangeable Now Playing layouts**, **25 color skins**, and a signature **Frosted Glass** experience that breathes with each track's album art.

- **Private & offline-first:** No ads, tracking, mandatory accounts, or background uploads. Optional network helpers are disabled by default and strictly gated behind runtime privacy toggles and an OkHttp interceptor.
- **Ready on first launch:** Empty libraries automatically load 12 curated 36-second offline sample songs with bespoke album artwork, synced `.lrc` lyrics, and 3 starter playlists—and can be removed in one tap anytime.
- **Deeply customizable from one hub:** An 8-studio **Customization Center** with a live interactive mini-app preview lets you tailor colors, hex/HSL accents, day/night scheduling, wallpapers, tabs, top/bottom bars, per-screen layouts, typography, icon feel, motion, Now Playing, Lyrics Pro, and up to 12 saved full-app profiles.
- **Mindful listening rituals:** Built-in Wind-Down & Sunrise Alarm routines, Song Moments Journal, Commute Mix Builder, Fullscreen Karaoke Reader, Listening Calendar heatmap, and per-device audio profiles—all stored locally on device.
- **Expressive Material 3 design:** System, Light, Dark, and true-black AMOLED modes, custom font pairings & scaling (`85%–130%`), high-contrast text mode, reduced-motion mode, and Battery Saver effect scaling.
- **Adaptive across form factors:** Purpose-built layouts for compact phones, foldables, expanded tablets, and large screens using Window Size Classes.
- **Safe, reliable storage:** MediaStore + Storage Access Framework (SAF) scanning, Recycle Bin with undo/restore, Duplicate Finder, and atomic Room backup/restore with SHA-256 verification.

---

## 📸 Screenshots

> _Note: The visuals below are high-resolution UI preview renders illustrating Pulse Music Player's screens and sample library._

### Now Playing, Lyrics & Driving Mode

| Frosted Glass Player | Synced Lyrics View | Driving Mode |
| :---: | :---: | :---: |
| <img src="docs/screenshots/frosted-player.jpg" width="260" alt="Frosted Glass Now Playing screen showing Pulse Horizon"> | <img src="docs/screenshots/synced-lyrics.jpg" width="260" alt="Synced Lyrics view inside Frosted Glass backdrop"> | <img src="docs/screenshots/driving-mode.jpg" width="260" alt="High-contrast Driving Mode with live synced lyric bar and sleep pill"> |
| Dynamic album-art blur backdrop, Song/Lyrics toggle, Focus Mode, waveform seek bar, spectrum visualizer & Up Next pill | Illuminated active lyric line, dimmed neighbors, in-lyrics search, `A- / A+` font stepper & quick copy | Oversized touch targets, sleep timer pill, live synced lyric line & high-contrast legibility |

### Home, Library & Insights

| For You Home | Songs Library | Playlists & Listening Recap |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home-foryou.jpg" width="260" alt="For You Home screen with Resume Listening card and Daily Mix"> | <img src="docs/screenshots/library-songs.jpg" width="260" alt="Songs library screen with inline search, filter chips, and A-Z scroller"> | <img src="docs/screenshots/playlists-recap.jpg" width="260" alt="Playlists with mosaic artwork and Listening Recap streak chart"> |
| Resume Listening card, quick shuffle shortcuts, Daily Mix, subtle ambient glow & frosted Mini Player | Inline search & filter chips (`All`, `Favourites`, `Lyrics`, `Notes`), active track equalizer indicator & A–Z scroller | Starter & custom playlists with pins/mosaic art, listening streaks, genre breakdown & shareable recap card |

### Customization, Equalizer & Backup

| Custom Player Studio | 10-Band Equalizer | Backup & Restore |
| :---: | :---: | :---: |
| <img src="docs/screenshots/player-studio.jpg" width="260" alt="Player Studio showing Frosted Glass Tuning sliders and Live Wallpapers"> | <img src="docs/screenshots/equalizer.jpg" width="260" alt="Hardware-aware Equalizer with frequency curve, bass boost, and reverb"> | <img src="docs/screenshots/backup-restore.jpg" width="260" alt="Backup and Restore screen with CSV/M3U8 export and archive checks"> |
| Blur Intensity & Glass Tint sliders, app-wide vs. Now Playing-only toggle, Live Wallpapers & Theme Modes | 5/10-band EQ curve, sound profiles, A/B compare, Bass Boost, Virtualizer, Reverb, Mono & Limiter | Portable Classic folder export, Full Archive `.wav`/ZIP backup, CSV & M3U8 tracklist exports & integrity checks |

---

## 🎛️ Full Customization Center

Open **Settings → Customization Center** (or tap any **Jump to Studio** chip under *Appearance*) to personalize nearly every visual, ergonomic, and typographic detail in real time—all persisted strictly offline via DataStore Preferences.

A collapsible **Live Interactive Mini-App Preview** stays pinned at the top of the hub with four tappable frames (**Home**, **Songs**, **Albums**, and **Player**) so you can inspect every change instantly before leaving Settings.

| Studio Tab | What You Can Customize |
| --- | --- |
| **Colors & Theme** | Polarity (`System`, `Light`, `Dark`, `AMOLED`), automatic time-of-day **Day/Night Schedule**, HSL sliders & validated `#RRGGBB` hex editor with WCAG contrast badge, curated swatches, secondary seed accent, vibrancy (`50%–150%`), surface tint strength, high-contrast text mode, per-screen accent overrides (*Home*, *Library*, *Player*, *Settings*), and zero-permission Photo Picker wallpaper with live blur & dim sliders |
| **Tabs & Chrome** | Bottom bar styles (`Docked`, `Floating Pill`, `Compact Icons`), tab label mode (`Always`, `Selected`, `Hidden`), swipe-between-tabs toggle, top bar styles (`Standard`, `Compact`, `Minimal`), show/hide/reorder header shortcut icons, reorder/hide bottom tabs & launch tab, and mini-player style, progress position, extra action & spinning artwork |
| **Screens** | Global corner roundness & card surface styles (`Elevated`, `Outlined`, `Flat`, `Tonal Glass`), artwork radius mode (`Match Theme`, `Sharp`, `Rounded`, `Circle`), custom **For You** hero greeting name & section ordering, Songs row density/badges & A–Z scroller, Albums (`Grid`, `List`, `Overlay`, 2–4 columns, metadata toggle & full list actions), Artists (`List`, `Circle Grid`, `Card Grid`, 2–4 columns), Playlists (`List`, `Grid` & count/duration totals toggle), and Folders track counts |
| **Typography** | Font pairings (`Modern Sans`, `Editorial Serif`, `Studio Mono`), font scale (`85%–130%`), letter spacing (`Tight`, `Normal`, `Airy`), uppercase section labels, high-contrast text mode, icon style feel (`Rounded`, `Outlined`, `Bold`), and global spacing scale (`Compact`, `Balanced`, `Generous`) |
| **Now Playing** | Artwork shape (`Rounded`, `Square`, `Circle`, `Vinyl`), play button shape (`Circle`, `Squircle`, `Rounded Square`, `Capsule`), background style, backdrop blur/dim, ambient artwork glow, keep screen on, seekbar style & height, quick link to the Button Studio, and Lyrics Pro controls including beat glow |
| **Motion** | Animation speed preset, navigation transition style, shake-to-shuffle sensitivity, and Reduced Motion override |
| **Profiles** | Save, apply, update, rename, duplicate, and delete up to **12 named full-app profiles** plus **4 one-tap starter templates** |
| **Look Codes** | Export and import shareable **`PULSE-LOOK-2:`** theme & layout codes (with full backward compatibility for **`PULSE-LOOK-1:`** codes) |

> **Tip:** Every setting in the Customization Center is indexed by **Settings Search**, so you can jump straight to options like *hex color*, *schedule*, *font scale*, *header icons*, *albums layout*, or *profiles* in seconds.

---

## 🌙 Listening Rituals & Craft

Pulse Music Player goes beyond playback with offline rituals designed around everyday listening:

- **Smart Wind-Down & Sunrise Alarm:** Build gentle fade-out bedtime routines and sunrise wake-up music alarms in the Routine Builder.
- **Song Moments Journal:** Browse, capture, and revisit timestamped track notes and memories tied directly to playback positions.
- **Per-Device Auto Audio Profiles:** Automatically apply tailored EQ and DSP profiles when switching between headphones, Bluetooth outputs, and device speaker.
- **Fullscreen Karaoke Reader:** Immersive synced lyrics stage with optional live beat glow, tunable sizing, line spacing, alignment, dimming, and one-tap **`.lrc` export**.
- **Commute Mix Builder:** Generate blended offline mixes tailored to a target commute duration.
- **Listening Calendar Heatmap:** Visualize listening consistency and drill into a daily song log alongside Recap charts, Trophy Case, and Wrapped Story overlays.
- **Everyday Polish:** Song count & duration totals inside playlist cards, **Quick Jump to Random Album** in Library, left/right stereo channel balance slider in Audio Controls, Ambient Sound Mixer, Focus Timer, Bedside Visualizer, Guess the Song mini-game, and shareable Mix Cards.

---

## 🧊 Frosted Glass & Dynamic Blur

Pulse Music Player's signature visual mode extracts a **multi-stop color palette** (`primary`, `secondary`, `tertiary`, and `deepBase`) from the currently playing track's album cover and drives a silky, battery-conscious blur backdrop across the interface:

- **Cross-API blur pipeline:** Combines cached off-thread box blur (`BlurCache`) across Android 8.0–15+ (API 26–35) with hardware `RenderEffect` diffusion on Android 12+ (API 31+) when Battery Saver is off.
- **Zero-recomposition ambient motion:** Drifting multi-stop radial glow halos animate strictly inside the Compose draw phase and automatically pause under **Reduced Motion** or **Battery Saver**.
- **Minimalist Focus Mode:** A dedicated toggle in the Frosted Glass top bar smoothly collapses badges, the spectrum visualizer, quick actions, and the Up Next pill so only album art, title/artist, seek bar, and transport controls remain.
- **Studio Tuning Controls:** Open **Settings → Custom Player Studio → Colors** to fine-tune:
  - **Blur Intensity** (`20%`–`100%`, default `72%`)
  - **Glass Tint Opacity** (`8%`–`48%`, default `22%`)
  - **Glass Mini Player & Nav Bar** — choose whether frosted glass extends to the persistent Mini Player and navigation chrome, or stays inside Now Playing only.
- **Subtle Library Ambient Glow:** Even outside the Frosted Glass skin, non-AMOLED Library screens softly echo the playing track's artwork colors in the background halo.
- **Live Wallpaper & One-Tap Preset:** Select the **Album Blur** live wallpaper under **Skin & Wallpaper**, or apply the complete **Frosted Glass** preset bundle from **Custom Player Studio**.

---

## 🎶 Built-in Sample Music Library

To make exploring every visual, lyrics, equalizer, and playlist feature effortless even on a fresh device with no local MP3 files, Pulse Music Player includes **12 offline synthesized 44.1 kHz stereo PCM `.wav` songs**—each **36 seconds** long so they cleanly pass the default 30-second minimum duration filter.

Every sample song includes:
- Multi-section stereo arrangements (detuned chorus pads, sub-bass pulse, melodic arpeggios, lifted second section, and soft percussion tailored to the genre)
- Bespoke 512×512 generated cover art saved directly into `custom_art` for instant display and vibrant palette extraction
- **7-line time-synced `.lrc` lyrics** stored directly in Room and as sidecar `.lrc` files

| # | Title | Artist | Album | Genre | Cover Motif | Duration |
| :-: | --- | --- | --- | --- | --- | :-: |
| 1 | **Pulse Horizon** | Pulse Studio | Neon Drift | Synthwave | Retro Sun | 0:36 |
| 2 | **Frosted Glass** | Aurora Lab | Glass Sessions | Ambient | Glass Prism | 0:36 |
| 3 | **Midnight Coast** | Sora Tide | Ocean Echoes | Chillwave | Ocean Waves | 0:36 |
| 4 | **Amber Vinyl** | The Warm Keys | Studio Tape | Lo-Fi | Vinyl Disc | 0:36 |
| 5 | **Rose Dusk** | Velvet Signal | After Hours | Downtempo | Dusk Rings | 0:36 |
| 6 | **Emerald Mist** | Kuro Pine | Forest Pulse | Electronic | Aurora Mist | 0:36 |
| 7 | **Velvet Subway** | Miles Harbor | Blue Hour | Jazz Hop | Vinyl Disc | 0:36 |
| 8 | **Glass Rain** | Lina Grey | Cloudline | Dream Pop | Glass Prism | 0:36 |
| 9 | **Harbor Lights** | Northline | Signal Path | Future Garage | Ocean Waves | 0:36 |
| 10 | **Warm Solitude** | Juniper Room | Wood & Wire | Acoustic Synth | Golden Sun | 0:36 |
| 11 | **Chrome Mall** | Laser Peach | Plaza 1998 | Vaporwave | Neon Rings | 0:36 |
| 12 | **Night Terrace** | Borealis Duo | Rooftop | Deep House | Aurora Mist | 0:36 |

### Curated Starter Playlists
Loading the sample library also creates **3 starter playlists** idempotently:
- **Frosted Night Drive** (6 songs) — *Pulse Horizon, Midnight Coast, Harbor Lights, Chrome Mall, Night Terrace, Emerald Mist*
- **Focus & Ambient** (4 songs) — *Frosted Glass, Amber Vinyl, Warm Solitude, Glass Rain*
- **Late Night Chill** (5 songs) — *Velvet Subway, Rose Dusk, Midnight Coast, Amber Vinyl, Glass Rain*

### Managing Sample Music
- **Auto-seed once on empty library:** Fresh installs automatically load all 12 sample songs on first launch.
- **Load manually anytime:** Tap **Load Sample Music (12 Songs)** on the empty library screen, or open **Settings → Library → Load Sample Music**.
- **One-tap cleanup:** Open **Settings → Library → Remove Sample Music** to cleanly delete all sample audio files, generated covers, synced lyrics, and starter playlists. Once removed, Pulse remembers your choice and will not re-add them automatically.

---

## 🚀 Features at a Glance

| Area | Capabilities |
| --- | --- |
| **Customization** | 8-studio Customization Center with collapsible 4-tab Live Mini-App Preview, HSL/hex color editor, auto day/night schedule, per-screen accents, chrome/header/tab reordering, per-screen layouts, typography & spacing scale, icon styles, 12 named profiles & `PULSE-LOOK-2:` import/export |
| **Library & Discovery** | For You hub (custom greeting & reorderable sections), Songs, Playlists (grid/list with count & duration totals), Folders (flat or tree mode), Albums (`Grid`/`List`/`Overlay` + Quick Jump to Random Album), Artists (`List`/`Circle Grid`/`Card Grid`), pinned favorites, Song Moments Journal, star ratings, Smart Playlists, Commute Mix Builder, Duplicate Finder, Recycle Bin |
| **Playback Engine** | Media3 (ExoPlayer) engine, gapless album playback, configurable equal-power crossfade, ReplayGain (Track / Album + preamp), fade on play/pause, speed & pitch presets, A–B loop, timestamp bookmarks, smart shuffle, shake-to-shuffle, queue snapshots & ETA, Wind-Down & Sunrise Alarm routines, sleep timer, Focus Timer, resume playback |
| **Now Playing** | 18 selectable player layouts, customizable artwork & play-button shapes, swipe-to-skip & double-tap seek gestures, waveform / wavy / classic seek bar, real-time spectrum visualizer, customizable button ordering & visibility, audio signal path badge, keep-screen-on option, Ambient Sound Mixer, Bedside Visualizer |
| **Lyrics Studio** | Synced `.lrc` playback & sidecar discovery, Fullscreen Karaoke Reader with beat glow, in-lyrics search, font size stepper, alignment/spacing/dimming controls, multi-line lyric copy, Tap-Sync LRC studio, one-tap `.lrc` import & export |
| **Driving Mode** | High-contrast glanceable overlay, oversized controls, live synced lyric line, active sleep timer pill, optional keep-screen-on |
| **Equalizer & DSP** | Hardware-aware 5/10-band EQ, Bass Boost, Virtualizer, Reverb, Left/Right Stereo Channel Balance, Mono Mode, Limiter, A/B snapshot comparison, custom Sound Profiles & per-device auto audio profiles |
| **Search & Tags** | Fast SQLite FTS4 search matching titles, artists, albums, genres, folders, **personal track notes**, and pinned items; single & batch tag editor; Quick Command Palette |
| **Insights & Recap** | Listening History, **Listening Calendar heatmap** with daily song log, multi-range Recap (week/month/year/all-time), streaks, Trophy Case, Wrapped Story overlay, Guess the Song mini-game, shareable Recap & Mix cards |
| **Backup & Export** | Portable Classic folder backup (`pulseplayer.favorites.json` v1 + copied audio), Full Archive ZIP/`.wav` backup with SHA-256 verification, **CSV & M3U8 tracklist export** |
| **Widgets & System** | 2×2, 4×1, and 4×2 Jetpack Glance home-screen widgets with opacity/layout/element controls, launcher shortcuts, MediaStyle notification, output route picker, refreshed flat vector adaptive & monochrome launcher icon |
| **Diagnostics & Safety** | Built-in Error Log & Crash Recovery screen, breadcrumb history, copyable diagnostic reports, offline-only privacy guard |
| **Optional AI Studio** | Disabled by default (`onlineFeaturesEnabled = false`, `offlineOnlyMode`). When explicitly enabled by the user with a key, unlocks audio transcription, cover art generation, wallpaper generation, and clip generation |

---

## 🎨 Player Layouts & Skins

### 18 Selectable Player Layouts

Switch anytime under **Settings → Player Layout** or **Custom Player Studio** without interrupting playback or your queue:

| # | Layout | Style |
| :-: | --- | --- |
| 1 | **Classic** | Balanced artwork, seek bar & standard transport controls |
| 2 | **Mountain Horizon** | Atmospheric sunset ridge canvas with expandable queue sheet |
| 3 | **Mesh Glass** | Soft gradient mesh glass panel with bright highlights |
| 4 | **Minimal Mood** | Clean, distraction-free dark typography & calm controls |
| 5 | **Acoustic** | Warm wooden studio aesthetic with classic dials |
| 6 | **Vinyl** | Spinning vinyl disc artwork & sleeve presentation |
| 7 | **Coastal Ocean** | Deep cerulean ocean canvas with tranquil motion |
| 8 | **Starry Sky** | Night sky starfield canvas with soft twinkling glow |
| 9 | **Immersive Artwork** | Full-bleed edge-to-edge album artwork stage |
| 10 | **Pixel Expressive** | Bold rounded Material 3 expressive shapes & controls |
| 11 | **Namida Waveform** | Warm analog tone with signature waveform focus |
| 12 | **Atmospheric Queue** | Mist & forest atmospheric backdrop with integrated queue |
| 13 | **Vinyl Turntable** | Studio turntable tonearm & rotating platter layout |
| 14 | **Minimal Typography** | Editorial typographic focus with crisp hierarchy |
| 15 | **Split Artwork-Left** | Side-by-side split layout with adjustable upper ratio |
| 16 | **Compact Card** | Tight, floating rounded card ideal for one-handed use |
| 17 | **Waveform Studio** | Wide studio waveform monitor with precision scrubbing |
| 18 | **Frosted Glass** | Dynamic album-art blur backdrop, translucent glass console & Focus Mode |

### 25 Skins & Wallpapers

Open **Settings → Skin & Wallpaper** to choose from **25 color skins** with automatic light/dark/AMOLED polarity:

- **Core & Dark:** Studio Amber, Plum, Aurora, Afterglow, Ocean, Sunrise, Forest, Mono, Pure Black (AMOLED), Neon, Candy, Lava, Dark Plum
- **Expressive & Signature:** Pixel Material, Namida Amber, Cyberpunk, Atmospheric Mist, Expressive Indigo, Monochrome, **Frosted Glass**
- **Light & Soft:** Warm Linen, Daylight Mist, Soft Lavender, Sky Studio, Botanical Sage
- **Live Wallpapers:** **Album Blur**, Starry, Waves, Mountain — plus any custom photo from your device with automatic readable contrast scrims
- **Color Sources:** Pulse Palette, Material You (Android 12+ dynamic color), Artwork-Driven, or Custom Seed color
- **Typography Presets:** Modern Sans, Editorial Serif, and Studio Mono

---

## 💾 Backup & Restore

### Portable Classic Backup (`v1 JSON`)
Self-contained export that preserves your favourites alongside copies of the actual audio files:

1. Open **Settings → Backup & Restore → Classic**.
2. Tap **Export to Music/Pulse Player** to generate:

   ```text
   Music/
   └── Pulse Player/
       ├── pulseplayer.favorites.json
       ├── favourite-song-1.flac
       └── favourite-song-2.mp3
   ```

3. Copy that folder to a new device, tap **Import Folder**, and preview fuzzy matches (filename/size → title/artist/album/duration) before choosing **Merge** or **Replace**.

### Tracklist Export (CSV & M3U8)
Export your entire library tracklist (including metadata and ratings) directly from **Backup & Restore** as:
- **CSV** for spreadsheets, archiving, and cataloging
- **M3U8** for cross-player playlist portability

### Full Archive Backup
Comprehensive reference backup supporting ZIP and `.wav`-named ZIP archives:
- Magic-byte inspection for ZIP, JSON, and real WAV files
- ZIP-slip and archive-size safety guards
- Backs up playlists, settings, ratings, notes, tags, lyrics, scan exclusions, and listening history
- Deterministic 5-tier track resolution inside atomic Room transactions
- Explicit **Merge** or **Replace** modes with post-restore unmatched-track report
- SHA-256 manifest verification

---

## 📱 Responsive & Accessible Design

- **Compact phones:** Top/bottom navigation tabs, slide-out drawer, floating or docked frosted Mini Player, full-screen Now Playing
- **Medium screens & foldables:** Balanced spacing, responsive album grids (2–4 columns), adaptive sheets
- **Expanded tablets & desktop:** Persistent `NavigationRail`, constrained readable content widths, and docked side-by-side Now Playing panel
- **Accessibility:** Minimum `48dp` touch targets on interactive controls, meaningful `contentDescription` labels, `TabularMono` numerals on timers and seek indicators, Reduced Motion toggle, and Battery Saver graphics scaling

---

## 🔐 Privacy, Network Gate & Permissions

Pulse Music Player is designed so your library stays strictly on your device unless you explicitly opt in to optional features:

| Layer | Enforcement | Behavior |
| --- | --- | --- |
| Build & Factory | `BuildConfig.NETWORK_FEATURES_INCLUDED` | Selects `FullNetworkGateway` or `OfflineNetworkGateway` |
| Runtime & Interceptor | `onlineFeaturesEnabled` (default `false`), `offlineOnlyMode`, `NetworkGateInterceptor` | Blocks all outbound OkHttp requests unless explicitly enabled by the user |

### Declared Permissions
- **Audio Library (`READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE` on older Android):** MediaStore scanning
- **Notifications (`POST_NOTIFICATIONS` on Android 13+):** Playback controls notification
- **Storage Access Framework (SAF):** User-selected folders on internal or SD storage without broad file permissions
- **Zero-permission Photo Picker:** Used for selecting custom wallpapers or cover images

---

## 🧱 Project Structure

```text
app/src/main/java/com/pulse/player/
├── data/
│   ├── backup/         Portable Classic & Full Archive backup/restore + CSV/M3U8 exporters
│   ├── db/             Room v8 database, FTS4 search, DAOs, entities & migrations
│   ├── errorlog/       Structured diagnostics & breadcrumb recorder
│   ├── favorites/      Favourites repository & helpers
│   ├── lyrics/         LRC parser, serializer, sidecar discovery
│   ├── playlists/      Smart playlist rules & evaluation
│   ├── scan/           MediaStore/SAF scanner, ArtworkLoader & SampleMusicHelper (12 songs)
│   ├── settings/       DataStore Preferences, CustomizationModels/Store, Studio presets, LookPresetCodec v1/v2 & profiles
│   └── waveform/       Peak extraction & caching for waveform seekbars
├── playback/           Media3 controller, queue engine, crossfade, ReplayGain, AudioFx, shake shuffle & spectrum bus
├── system/             Shortcuts, notifications & platform helpers
└── ui/
    ├── components/     MiniPlayer, DynamicBlurBackdrop, WaveformSeekBar, shared card-style & radius helpers, dialogs
    ├── screens/        ForYou, Library screens, PersonalizationHub (8 studios + LiveMiniAppPreview), Routines, Journal, Karaoke, Commute Mix, Listening Calendar, EQ, Recap, Backup, Driving Mode, etc.
    ├── theme/          Color skins (25), ColorEngine & CompositionLocals, ArtworkPalette, FrostedGlassStyle, Typography scaling
    ├── themes/         PlayerThemes registry (18 layouts) & procedural canvases
    ├── viewmodel/      MainViewModel & modular state coordinators (including customization & navigation deep-links)
    └── widget/         Jetpack Glance widgets (2×2, 4×1, 4×2) & state store

docs/
├── assets/             Vector icon & branding assets
├── screenshots/        UI preview renders displayed in this README
├── DECISIONS.md        Architecture & product decisions
└── THIRD_PARTY_NOTICES.md
```

---

## 🛠️ Build Requirements & Commands

- **Android Studio:** Ladybug or newer
- **Android SDK:** 35 (API 26 minimum — Android 8.0+)
- **JDK:** 17+
- **Kotlin:** 2.1.10
- **Gradle:** 8.8+ AGP / bundled Gradle wrapper

### Compile Debug App

```bash
./gradlew :app:compileDebugKotlin
```

Windows PowerShell:

```powershell
.\gradlew.bat :app:compileDebugKotlin
```

### Run Local Unit & Robolectric Tests

```bash
./gradlew :app:testDebugUnitTest
```

The test suite covers JSON codecs, auto day/night theme scheduling (including midnight wrap), hex/HSL color math, named profile persistence & limit enforcement, `PULSE-LOOK-2:` / `PULSE-LOOK-1:` backward compatibility, fuzzy backup matching, ZIP/archive safety validation, 18-layout & theme registries, `ArtworkPalette` & `FrostedGlassStyle` clamping, `SampleMusicHelper` (12 songs, 36s duration, valid synced LRC lyrics), queue transitions, sleep timers, smart playlists, and listening statistics.

### Build Debug APK

```bash
./gradlew :app:assembleDebug
```

---

## 📄 License & Contributions

Contributions are welcome! Please keep pull requests focused, preserve existing player behavior, maintain `48dp` accessible touch targets and Material 3 theming conventions, and verify both `:app:compileDebugKotlin` and `:app:testDebugUnitTest` before submitting. Never commit API keys, credentials, `local.properties`, generated build output, or private media files.
