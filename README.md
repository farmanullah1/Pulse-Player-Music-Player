<div align="center">

<img src="docs/assets/favicon.svg" width="96" alt="Pulse Music Player icon">

# Pulse Music Player

### A deeply customizable, private, offline-first music player for Android

Built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Media3 (ExoPlayer)**, **Room**, **DataStore Preferences**, and **Jetpack Glance**.

<p>
  <a href="#-download--quick-start"><img src="https://img.shields.io/badge/version-1.1.0-FF6DAA?style=flat-square" alt="Version 1.1.0"></a>
  <img src="https://img.shields.io/badge/platform-Android%208.0%2B%20(API%2026%E2%80%9335)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Kotlin-2.1.10-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.1.10">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose Material 3">
  <img src="https://img.shields.io/badge/Customization-8%20Studios-FF6DAA?style=flat-square" alt="8 Customization Studios">
  <img src="https://img.shields.io/badge/Player%20Layouts-18-FF9F1C?style=flat-square" alt="18 Player Layouts">
  <img src="https://img.shields.io/badge/Skins-25-9B7BFF?style=flat-square" alt="25 Skins">
  <img src="https://img.shields.io/badge/Sample%20Songs-12%20Offline-00C3FF?style=flat-square" alt="12 Offline Sample Songs">
  <img src="https://img.shields.io/badge/privacy-offline--first-22C55E?style=flat-square" alt="Offline-first">
</p>

<br>

<img src="docs/screenshots/hero-banner.jpg" width="100%" alt="Pulse Music Player showcase banner featuring the For You hub, Frosted Glass player, and 8-Studio Customization Center">

<br>

[Download APK](#-download--quick-start) · [What's New](#-whats-new-in-v110) · [Screenshots](#-screenshots) · [Customization](#-full-customization-center) · [Features](#-features-at-a-glance) · [Architecture](#-architecture--project-structure) · [Build Guide](#-build-test--verify) · [Contributing](#-contributing)

</div>

---

## Table of Contents

- [Why Pulse Music Player?](#-why-pulse-music-player)
- [Download & Quick Start](#-download--quick-start)
- [What's New in v1.1.0](#-whats-new-in-v110)
- [Screenshots](#-screenshots)
- [Full Customization Center](#-full-customization-center)
- [Listening Rituals & Craft](#-listening-rituals--craft)
- [Frosted Glass & Dynamic Blur](#-frosted-glass--dynamic-blur)
- [Features at a Glance](#-features-at-a-glance)
- [Built-in Sample Music Library](#-built-in-sample-music-library)
- [Player Layouts & Skins](#-player-layouts--skins)
- [Backup, Restore & Look Codes](#-backup-restore--look-codes)
- [Responsive Design & Accessibility](#-responsive-design--accessibility)
- [Privacy, Network Gate & Permissions](#-privacy-network-gate--permissions)
- [Architecture & Project Structure](#-architecture--project-structure)
- [Build, Test & Verify](#-build-test--verify)
- [Roadmap](#-roadmap)
- [FAQ & Troubleshooting](#-faq--troubleshooting)
- [Contributing](#-contributing)
- [Documentation & Notices](#-documentation--notices)

---

## Why Pulse Music Player?

Pulse Music Player is a local-first Android audio player designed for listeners who want audiophile playback tooling, mindful everyday listening rituals, and complete control over how their music player looks, reads, and behaves — without accounts, ads, or cloud lock-in.

- **Strictly offline & private by default:** No ads, tracking, telemetry, mandatory sign-in, or background uploads. Optional network helpers remain disabled by default (`onlineFeaturesEnabled = false`, `offlineOnlyMode`) and blocked by an OkHttp gate interceptor.
- **Unmatched customization in one hub:** The **8-Studio Customization Center** unifies HSL & `#RRGGBB` hex color editing, automatic day/night theme scheduling, per-screen accent overrides, custom wallpapers, chrome styling, reorderable tabs & header shortcuts, per-screen layouts, typography scaling (`85%–130%`), icon feel, spacing rhythm, Now Playing & Lyrics Pro styling, motion controls, **12 saved named profiles**, and **`PULSE-LOOK-2:`** shareable look codes.
- **Mindful listening rituals:** Build gentle **Wind-Down & Sunrise Alarm** routines, capture timestamped memories in the **Song Moments Journal**, generate duration-matched mixes in the **Commute Mix Builder**, sing along inside the **Fullscreen Karaoke Reader**, and track habits on the **Listening Calendar heatmap**.
- **Instant first-run experience:** Empty libraries automatically load **12 synthesized 36-second stereo sample songs** with bespoke cover art, time-synced `.lrc` lyrics, and **3 curated starter playlists** — removable in one tap anytime.
- **Audiophile playback & DSP:** Media3 (ExoPlayer) gapless engine, equal-power crossfade, ReplayGain (Track/Album + preamp), A–B loop, timestamp bookmarks, hardware-aware 5/10-band EQ, Bass Boost, Virtualizer, Reverb, **L/R Stereo Channel Balance**, Mono Mode, Limiter, and **per-device auto audio profiles**.
- **Adaptive across every screen:** Material 3 layouts for compact phones, foldables, tablets, and desktop/large windows using Window Size Classes, with `48dp` minimum touch targets, high-contrast text mode, reduced motion, and Battery Saver effect scaling.
- **Safe, portable storage:** MediaStore + Storage Access Framework (SAF) scanning, Recycle Bin with restore & age badges, Duplicate Finder, Smart Title Cleanup, CSV/M3U8 tracklist export, and atomic Room backup/restore with SHA-256 verification.

---

## Download & Quick Start

A ready-to-install debug APK (**39 MB**, Android 8.0+ / API 26–35) is bundled inside this repository so you can sideload Pulse immediately without compiling:

| Export Path | Purpose |
| --- | --- |
| `use this app/PulseMusicPlayer-debug.apk` | Root-level export for quick sideloading |
| `public/use this app/PulseMusicPlayer-debug.apk` | Bundled inside `public/` for web/project exports |

1. Download or copy `PulseMusicPlayer-debug.apk` onto your Android 8.0+ device.
2. Open the APK file and allow **Install unknown apps** for your file manager or browser when prompted.
3. Launch **Pulse Music Player** — if your device has no local tracks yet, 12 offline sample songs with synced lyrics load automatically so you can explore every screen right away.
4. *(Optional)* Grant audio access or pick custom music folders via **Storage Access Framework (SAF)** in **Settings → Library**.

---

## What's New in v1.1.0

See [`CHANGELOG.md`](CHANGELOG.md) for the complete release history.

| Area | Highlights |
| --- | --- |
| **Landscape Now Playing** | Toggleable full-screen lyrics view in two-pane landscape mode with a compact bottom transport bar (`Previous`, `Play/Pause`, `Next`) |
| **Lyrics Timing Studio** | Dedicated timing editor with bulk shift chips (`-500ms` to `+500ms`), `+ Line` insertion dialog, inline text editing, delete line, timestamp sorting, tap-timestamp-to-seek, and selected-line nudge controls |
| **Unified Search & Bulk Bar** | Quick filter chips (`Lyrics`, `Unplayed`, `<2m`, `7m+`, `Reset (N)`), search history chips, and `Play Now` + `Select All/Clear` bulk actions |
| **Batch Artwork & Metadata Cleanup** | Smart Title Cleanup preview dialog with checkboxes and Undo; zero-permission Photo Picker batch cover art assignment; Artwork Maintenance card with custom cover count, cache refresh, and confirmation-guarded custom cover reset |
| **Quick Mixes Glance Widget** | New `QUICK_MIXES` widget layout across 2×2, 4×1, and 4×2 home-screen sizes with a `Shuffle Recent` launcher shortcut and live studio preview pills |
| **Visual Consistency & Performance** | Unified `pulseCardStyleSpec()` surfaces across Search, Excluded Folders, Error Log, Decades, Library Health, reorderable Detail rows, and Metadata Cleanup rows; cached swipe configs & artwork radii in `TrackRow`; `contentType` hints across secondary `LazyColumn` lists |

---

## Screenshots

> _Transparency note: Because this project is developed in a cloud build environment without live Android Emulator/ADB screenshot capture access, the 18 images below are high-resolution UI preview renders depicting Pulse Music Player's screens, customization studios, lyrics timing tools, metadata maintenance, and widgets. Contributors with a connected device can capture and replace any image directly via `adb exec-out screencap -p > docs/screenshots/<name>.png`._

### New in v1.1.0 — Lyrics Studio, Library Health & Quick Mixes Widgets

| Lyrics Timing Studio | Genres, Health & Artwork Maintenance | Quick Mixes Glance Widgets |
| :---: | :---: | :---: |
| <img src="docs/screenshots/lyrics-timing-studio.jpg" width="260" alt="Lyrics Timing Studio with bulk shift chips, editable synced timestamp cards, and selected-line action toolbar"> | <img src="docs/screenshots/health-artwork-cleanup.jpg" width="260" alt="Genres and Health screen featuring Artwork Maintenance with Clear Custom and Refresh actions plus Smart Title Cleanup"> | <img src="docs/screenshots/quick-mixes-widget.jpg" width="320" alt="Jetpack Glance home-screen widgets in 2x2, 4x1, and 4x2 sizes featuring the Quick Mixes layout with Favorites, Shuffle Recent, and Recent actions"> |
| Bulk shift chips (`-500ms` to `+500ms`), `+ Line` dialog, `Sort`, tap-to-seek cyan monospace timestamps, and per-line nudge/edit/delete toolbar | Unified **Artwork Maintenance** card (`Clear Custom` + `Refresh`), **Smart Title Cleanup** review card, missing metadata filter chips & batch selection | Themed **2×2**, **4×1**, and **4×2** Jetpack Glance widgets introducing the **Quick Mixes** style (`Favorites`, `Shuffle Recent`, `Recent`) |

### Customization Center, Chrome & Profiles

| 8-Studio Customization Center | Tabs, Chrome & Typography | Profiles & Look Codes |
| :---: | :---: | :---: |
| <img src="docs/screenshots/customization-center.jpg" width="260" alt="Customization Center with Live Preview, Auto Day/Night Schedule, HSL and Hex Color Editor, AAA Contrast badge, and Personal Wallpaper sliders"> | <img src="docs/screenshots/chrome-typography.jpg" width="260" alt="Tabs and Chrome studio showing Floating Pill nav bar style, Swipe Between Tabs toggle, reorderable header shortcuts, Typography specimen, text scaling, and icon styles"> | <img src="docs/screenshots/profiles-and-codes.jpg" width="260" alt="Profiles and Look Codes studio showing 4 Starter Templates, Saved Profiles manager, and PULSE-LOOK-2 export/import"> |
| Collapsible **Live Mini-App Preview**, Auto Day/Night Schedule, HSL sliders & `#RRGGBB` hex editor with WCAG contrast badge, swatches & wallpaper blur/dim controls | Bottom nav bar styles (`Docked`, `Floating Pill`, `Compact`), swipe-tabs toggle, top bar style, reorderable header shortcuts, font pairing, `85%–130%` scaling & icon styles | 4 one-tap starter templates (**OLED Midnight**, **Daylight Editorial**, **Compact Studio**, **Pastel Glow**), up to 12 saved named profiles & **`PULSE-LOOK-2:`** code sharing |

### Listening Rituals, Karaoke & Insights

| Listening Rituals | Karaoke Reader & Calendar | Playlists & Monthly Recap |
| :---: | :---: | :---: |
| <img src="docs/screenshots/listening-rituals.jpg" width="260" alt="Listening Rituals screen featuring Smart Wind-Down and Sunrise Alarm routines, Commute Mix Builder, and Song Moments Journal"> | <img src="docs/screenshots/karaoke-calendar.jpg" width="260" alt="Fullscreen Karaoke Reader with live beat glow and Listening Calendar streak heatmap"> | <img src="docs/screenshots/playlists-recap.jpg" width="260" alt="Playlists grid and list with song count and duration totals alongside Monthly Recap"> |
| **Wind-Down & Sunrise Alarm** fade routines with ambient layers, **Commute Mix Builder** with duration target & blending, and timestamped **Song Moments Journal** | Distraction-free **Karaoke Reader** with soft reactive beat glow & `.lrc` export paired with the **Listening Calendar heatmap** and daily play log | Grid & List playlists with **song count & duration totals**, pinned cards, Monthly Recap streak summary, genre breakdown bars & shareable recap card |

### Now Playing, Lyrics & Driving Mode

| Frosted Glass Player | Synced Lyrics View | Driving Mode |
| :---: | :---: | :---: |
| <img src="docs/screenshots/frosted-player.jpg" width="260" alt="Frosted Glass Now Playing player with blurred album artwork, waveform seekbar, spectrum visualizer, and Up Next pill"> | <img src="docs/screenshots/synced-lyrics.jpg" width="260" alt="Synced Lyrics view over blurred album art with active glowing line, search, font stepper, and .LRC export"> | <img src="docs/screenshots/driving-mode.jpg" width="260" alt="High-contrast OLED Driving Mode overlay with sleep timer pill, live synced lyric line, and oversized transport buttons"> |
| Dynamic album-art blur backdrop, `Song / Lyrics` pill toggle, Focus Mode, waveform seekbar, live spectrum visualizer & translucent Up Next pill | Glowing active lyric line, dimmed neighbors, in-lyrics search, `A− / A+` font stepper, multi-line copy & one-tap **Export `.LRC`** | Pure-black high-contrast OLED layout, sleep timer pill, live synced lyric line, optional keep-screen-on & glove-friendly oversized controls |

### Home, Library, Studio, Equalizer & Backup

| For You Home Hub | Songs Library | Now Playing Studio |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home-foryou.jpg" width="260" alt="For You Home screen with custom greeting, Resume Listening card, ritual pills, mixes, and floating pill nav bar"> | <img src="docs/screenshots/library-songs.jpg" width="260" alt="Songs library screen with inline search, filter chips, Random Album button, codec badges, and A-Z fast scroller"> | <img src="docs/screenshots/player-studio.jpg" width="260" alt="Now Playing Studio showing theme thumbnails, Frosted Glass sliders, artwork shapes, play button shapes, and stage toggles"> |
| Custom greeting banner, Resume Listening card, quick ritual pills (`Commute Mix`, `Wind-Down`, `Random Album`), mixes & floating frosted Mini Player | Inline search & filter chips (`All`, `Favorites`, `Lyrics`, `Notes`), **Quick Jump to Random Album**, codec badges (`FLAC`/`WAV`), favorites & A–Z scroller | Selectable player themes (**18 layouts**), Blur Intensity / Glass Tint / Backdrop Dim sliders, Artwork & Play Button shapes, Ambient Glow & Keep Screen On |

| 10-Band Equalizer & DSP | Backup & Restore |
| :---: | :---: |
| <img src="docs/screenshots/equalizer.jpg" width="260" alt="10-band Graphic Equalizer with Headphones auto audio profile, A/B compare, Bass Boost, Virtualizer, Reverb, and L/R Balance"> | <img src="docs/screenshots/backup-restore.jpg" width="260" alt="Backup and Restore screen showing SHA-256 verified Full Archive backup and CSV/M3U8 portable exports"> |
| Hardware-aware 5/10-band EQ curve, **per-device auto audio profile** badge, A/B compare, Bass Boost, Virtualizer, Reverb, **L/R Stereo Balance**, Mono & Limiter | Classic folder export, **SHA-256 verified Full Archive** backup with selective toggles (Playlists, Profiles & Settings, Lyrics & Journal Notes) & **CSV / M3U8** exports |

---

## Full Customization Center

Open **Settings → Customization Center** (or tap any **Jump to Studio** chip inside **Settings → Appearance**) to tailor virtually every aspect of Pulse Music Player without restarting or losing playback. Everything persists strictly offline via **DataStore Preferences** and updates reactively through a single `PulseTheme` + `CompositionLocalProvider` pipeline.

### Collapsible Live Interactive Mini-App Preview
Pinned at the top of the Customization Center is an interactive preview card with **4 tappable tabs** (**Home**, **Songs**, **Albums**, **Player**). Switch frames as you tweak to verify colors, contrast, card surface style, global roundness, artwork radius, bottom bar chrome, font scaling, icon style, spacing rhythm, hero greeting, and Now Playing shapes in real time — or collapse it for extra scrolling room.

### The 8 Customization Studios

| # | Studio Tab | Complete Controls & Options |
| :-: | --- | --- |
| 1 | **Colors & Theme** | Polarity (`System`, `Light`, `Dark`, `AMOLED`) · **Auto Day/Night Schedule** (custom day/night hours, midnight-wrapping evaluation, independent modes) · **HSL Sliders** synchronized with validated **`#RRGGBB` Hex Input** & live **WCAG contrast badge** · Curated accent swatches · Optional **Secondary Seed Accent** · **Color Vibrancy** (`50%–150%`) · **Surface Tint Strength** (`0%–100%`) · **High-Contrast Text Mode** · **Per-Screen Accent Overrides** (*Home*, *Library*, *Player*, *Settings*) · **Personal Wallpaper Studio** via zero-permission Android Photo Picker with live **Blur** (`0%–100%`) & **Dim** (`10%–85%`) sliders |
| 2 | **Tabs & Chrome** | Bottom Navigation Bar style (**Docked**, **Floating Pill**, **Compact Icons**) · Tab Label Mode (`Always`, `Selected`, `Hidden`) · **Swipe Between Tabs** toggle · Top Bar style (**Standard**, **Compact**, **Minimal**) · **Show, Hide & Reorder Header Shortcuts** · **Show, Hide, Reorder & Launch Home Tabs** (safely enforces ≥1 visible tab) · **Mini-Player Styling** (`Floating Pill` / `Docked Bar`, progress bar position, extra action button, spinning artwork, Party Mode reactive glow) |
| 3 | **Screens** | **Global Corner Roundness** (`0–32dp`) · **Global Card Surface Style** (`Elevated`, `Outlined`, `Flat`, `Tonal Glass`) via shared `pulseCardStyleSpec` · **Global Artwork Radius Mode** (`Match Theme`, `Sharp`, `Rounded`, `Circle`) · **For You** custom hero greeting & reorderable sections · **Songs** density, badges & A–Z scroller · **Albums** (`Grid`, `List`, `Overlay`, `2–4` columns & full action parity) · **Artists** (`List`, `Circle Grid`, `Card Grid`, `2–4` columns) · **Playlists** (`List`, `Grid` & metadata toggle) · **Folders** track count toggle |
| 4 | **Typography** | Live Typography Specimen card · **Font Pairing** (`Modern Sans`, `Editorial Serif`, `Studio Mono`) · **Font Size Scale** (`85%–130%`) · **Letter Spacing** (`Tight`, `Normal`, `Airy`) · **Uppercase Section Labels** · **High-Contrast Text Mode** · **Icon Style Feel** (`Rounded`, `Outlined`, `Bold`) · **Global Spacing Scale** (`Compact`, `Balanced`, `Generous`) |
| 5 | **Now Playing** | **Artwork Shape** (`Rounded`, `Square`, `Circle`, `Vinyl`) · **Play Button Shape** (`Circle`, `Squircle`, `Rounded Square`, `Capsule`) · **Background Style** · **Backdrop Blur** & **Backdrop Dim** sliders · **Ambient Artwork Glow** · **Keep Screen On** (`FLAG_KEEP_SCREEN_ON`) · **Seekbar Style** & height controls · **Button Studio** link · **Lyrics Pro** settings (text size, alignment, line spacing, dimming, soft blur, **Live Beat Glow**) |
| 6 | **Motion** | **Animation Speed Multiplier** · **Navigation Transition Style** · **Shake-to-Shuffle Sensitivity** · **Reduced Motion** override (pauses continuous visualizers and spinning artwork) |
| 7 | **Profiles** | **Save Current Look** as a named profile (up to **12 profiles**, sanitized names up to 28 chars) · **Apply**, **Update Current**, **Rename**, **Duplicate**, and **Delete** (with confirmation dialog) · **4 One-Tap Starter Templates** |
| 8 | **Look Codes** | Export your entire visual setup as a compact **`PULSE-LOOK-2:`** code · Paste & preview before applying · Backward compatibility for legacy **`PULSE-LOOK-1:`** codes · Per-section reset buttons |

### Built-in One-Tap Starter Templates

| Template | Swatch | Polarity | Highlights |
| --- | :---: | :---: | --- |
| **OLED Midnight** | `#818CF8` Indigo | AMOLED | True-black canvas, Floating Pill nav bar, Compact top bar, High-Contrast text, zero surface tint |
| **Daylight Editorial** | `#C66B3D` Terracotta | Light | Editorial Serif font, Generous spacing, Airy letter tracking, Docked nav bar, Album Overlay grid |
| **Compact Studio** | `#34D399` Emerald | Dark | Studio Mono font, Compact track rows & spacing, Compact Icons bar, Minimal top bar, Outlined icons, Artist Circle Grid |
| **Pastel Glow** | `#F472B6` Rose | Dark | Tinted glass surfaces, soft rounded corners, luminous rose accent palette |

---

## Listening Rituals & Craft

| Ritual / Feature | What It Does |
| --- | --- |
| **Smart Wind-Down & Sunrise Alarm** | Build reusable **Wind-Down** bedtime routines (progressive volume fade-out + optional Rain, Ocean, or Brown Noise layers) and **Sunrise Alarm** wake-up routines (gentle volume ramp-in to a chosen playlist) powered by `RoutineRampEngine` |
| **Song Moments Journal** | Capture, browse, search, and revisit timestamped personal track notes anchored to exact playback positions — searchable from global Search |
| **Per-Device Auto Audio Profiles** | Save separate EQ & DSP profiles for wired headphones, Bluetooth outputs, and the device speaker so sound curves adapt automatically on route change |
| **Fullscreen Karaoke Reader** | Distraction-free synced lyrics stage with optional **live audio-reactive beat glow** (respecting Reduced Motion & Battery Saver), tap-to-seek lines, large playback controls, and one-tap **`.lrc` export** |
| **Commute Mix Builder** | Pick any two sources, choose a **target duration**, select a blend mode (*Interleaved* and more), toggle duplicate avoidance, re-roll with shuffle seed, and play immediately or save as a playlist |
| **Listening Calendar Heatmap** | Visual day-by-day heatmap showing listening intensity, streak tracking, and an interactive daily song log — paired with **Recap Charts**, **Trophy Case**, **Album Journey**, and **Wrapped Story** overlays |
| **Everyday Polish Touches** | **Song count & duration totals** on playlist cards · **One-tap `.lrc` export** · **Quick Jump to Random Album** · **L/R Stereo Channel Balance** · **Ambient Sound Mixer** · **Focus Timer** · **Bedside Visualizer** · **Guess the Song** mini-game · **Quick Command Palette** · **Quick Theme Sheet** · **Mix Share Card** |

---

## Frosted Glass & Dynamic Blur

Pulse extracts a **multi-stop color palette** (`primary`, `secondary`, `tertiary`, and `deepBase`) from the currently playing track's album cover to drive a silky, battery-conscious blur backdrop:

- **Cross-API blur pipeline:** Combines cached off-thread box blur (`BlurCache`) across Android 8.0–15 (API 26–35) with hardware `RenderEffect` diffusion on Android 12+ (API 31+) when Battery Saver is off.
- **Zero-recomposition ambient motion:** Drifting multi-stop radial glow halos animate inside the Compose draw phase and automatically pause under **Reduced Motion** or **Battery Saver**.
- **Minimalist Focus Mode:** Collapses badges, the spectrum visualizer, quick actions, and the Up Next pill so only artwork, title/artist, seekbar, and transport controls remain.
- **Studio Tuning Controls:** Adjust **Blur Intensity** (`20%–100%`, default `72%`), **Glass Tint Opacity** (`8%–48%`, default `22%`), **Backdrop Dim** (`10%–90%`), and optional **Glass Mini Player & Nav Bar**.

---

## Features at a Glance

| Area | Capabilities |
| --- | --- |
| **Customization Center** | 8 studios, collapsible 4-tab Live Mini-App Preview, HSL + `#RRGGBB` hex picker with WCAG badge, auto day/night schedule, secondary accent, vibrancy, surface tint, per-screen overrides, Photo Picker wallpaper (blur/dim), chrome/header/tab customization, per-screen layouts, font scale (`85%–130%`), icon style, spacing scale, 12 named profiles, 4 starter templates & `PULSE-LOOK-2:` / `PULSE-LOOK-1:` codec |
| **Library & Discovery** | For You hub (custom greeting & reorderable sections), Songs (density, badges, A–Z scroller, multi-select batch actions), Albums (`Grid`/`List`/`Overlay`, 2–4 cols, Quick Random Album), Artists (`List`/`Circle Grid`/`Card Grid`, 2–4 cols), Playlists (`List`/`Grid` with song counts & duration totals), Folders (flat/tree + track counts), Duplicate Finder, Recycle Bin with restore & age badges |
| **Rituals & Mixes** | Smart Wind-Down & Sunrise Alarm routines, Ambient Sound Mixer, Focus Timer, Commute Mix Builder with duration target & blending, Song Moments Journal, Smart Playlist rule builder |
| **Playback Engine** | Media3 (ExoPlayer) engine, gapless album playback, equal-power crossfade (`0–12s`), ReplayGain (Track/Album + preamp), fade on play/pause, speed & pitch presets, A–B loop, timestamp bookmarks, smart shuffle, shake-to-shuffle, fast queue editing with Undo, queue snapshots & ETA, sleep timer (time, tracks, end of track/queue + fade-out) |
| **Now Playing** | 18 interchangeable layouts, **full-screen landscape lyrics mode** with compact transport bar, custom artwork & play-button shapes, swipe-to-skip & double-tap seek gestures, waveform / wavy / classic seekbars, live spectrum visualizer, customizable button ordering & visibility, audio signal path badge, keep-screen-on option, Bedside Visualizer |
| **Lyrics & Karaoke** | Synced `.lrc` playback & sidecar discovery, **dedicated lyrics timing studio** (bulk shift chips `-500ms` to `+500ms`, add/edit/delete lines, sort, tap-timestamp-to-seek, selected-line nudge toolbar), **Fullscreen Karaoke Reader** with live beat glow, in-lyrics search, `A− / A+` font stepper, alignment/spacing/dimming/soft-blur controls, multi-line copy, one-tap `.lrc` import & export |
| **Driving Mode** | High-contrast pure-black OLED overlay, oversized touch targets, live synced lyric bar, active sleep timer pill, optional keep-screen-on |
| **Equalizer & DSP** | Hardware-aware 5/10-band EQ, Bass Boost, Virtualizer, Reverb, **L/R Stereo Channel Balance**, Mono Mode, Limiter, A/B snapshot compare, custom Sound Profiles & **per-device auto audio profiles** |
| **Search, Tags & Cleanup** | Fast SQLite FTS4 search with **quick filter chips** (`Lyrics`, `Unplayed`, `<2m`, `7m+`, `Reset`), history chips, and multi-select bulk actions; **Smart Title Cleanup** preview dialog with Undo; **batch cover art assignment** via Photo Picker, **Artwork Maintenance** cache refresh & confirmation-guarded custom cover reset; **Quick Command Palette** |
| **Insights & Games** | Listening History, **Listening Calendar heatmap** with daily song log, multi-range Recap (week/month/year/all-time), streaks, Trophy Case, Album Journey, Wrapped Story overlay, Guess the Song mini-game, shareable Recap & Mix cards |
| **Backup & Export** | Portable Classic folder backup (`pulseplayer.favorites.json` v1 + copied audio), Full Archive ZIP/`.wav` backup with SHA-256 verification, **CSV & M3U8** tracklist export |
| **Widgets & System** | 2×2, 4×1, and 4×2 Jetpack Glance home-screen widgets including the **Quick Mixes** style (with `Shuffle Recent` launcher shortcut), opacity/layout/element controls, dynamic shortcuts, MediaStyle notification, output route picker, flat ringed adaptive & monochrome launcher icon |
| **Diagnostics & Safety** | Built-in Error Log & Crash Recovery screen, breadcrumb history, copyable diagnostic reports, offline-only privacy guard |

---

## Built-in Sample Music Library

On a fresh install with no local MP3 files, Pulse bundles **12 offline synthesized 44.1 kHz stereo PCM `.wav` songs** (each **36 seconds** long so they cleanly pass the default 30-second minimum duration filter) with bespoke 512×512 cover art (`custom_art`) and **7-line time-synced `.lrc` lyrics**.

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
- **Frosted Night Drive** (6 songs) — *Pulse Horizon, Midnight Coast, Harbor Lights, Chrome Mall, Night Terrace, Emerald Mist*
- **Focus & Ambient** (4 songs) — *Frosted Glass, Amber Vinyl, Warm Solitude, Glass Rain*
- **Late Night Chill** (5 songs) — *Velvet Subway, Rose Dusk, Midnight Coast, Amber Vinyl, Glass Rain*

> Load manually anytime via **Settings → Library → Load Sample Music**, or delete all sample tracks, covers, lyrics, and starter playlists permanently via **Settings → Library → Remove Sample Music**.

---

## Player Layouts & Skins

### 18 Selectable Player Layouts

| # | Layout | Style | # | Layout | Style |
| :-: | --- | --- | :-: | --- | --- |
| 1 | **Classic** | Balanced artwork, seekbar & standard controls | 10 | **Pixel Expressive** | Bold rounded Material 3 expressive shapes |
| 2 | **Mountain Horizon** | Sunset ridge canvas with expandable queue | 11 | **Namida Waveform** | Warm analog tone with waveform focus |
| 3 | **Mesh Glass** | Soft gradient mesh glass Highlights | 12 | **Atmospheric Queue** | Mist & forest backdrop with integrated queue |
| 4 | **Minimal Mood** | Distraction-free dark typography | 13 | **Vinyl Turntable** | Tonearm & rotating platter layout |
| 5 | **Acoustic** | Warm wooden studio aesthetic | 14 | **Minimal Typography** | Editorial hierarchy & crisp type focus |
| 6 | **Vinyl** | Spinning vinyl disc & sleeve | 15 | **Split Artwork-Left** | Side-by-side split with adjustable ratio |
| 7 | **Coastal Ocean** | Cerulean ocean canvas with tranquil motion | 16 | **Compact Card** | Tight floating card for one-handed use |
| 8 | **Starry Sky** | Night sky starfield canvas | 17 | **Waveform Studio** | Wide studio monitor with precision scrub |
| 9 | **Immersive Artwork** | Full-bleed edge-to-edge album stage | 18 | **Frosted Glass** | Dynamic blur backdrop, glass console & Focus Mode |

### 25 Skins, Color Sources & Wallpapers
- **Core & Dark:** Studio Amber, Plum, Aurora, Afterglow, Ocean, Sunrise, Forest, Mono, Pure Black (AMOLED), Neon, Candy, Lava, Dark Plum
- **Expressive & Signature:** Pixel Material, Namida Amber, Cyberpunk, Atmospheric Mist, Expressive Indigo, Monochrome, **Frosted Glass**
- **Light & Soft:** Warm Linen, Daylight Mist, Soft Lavender, Sky Studio, Botanical Sage
- **Live Wallpapers:** **Album Blur**, Starry, Waves, Mountain — plus any custom photo via Android Photo Picker
- **Color Sources:** Pulse Palette, Material You (Android 12+), Artwork-Driven, or Custom Seed (HSL / `#RRGGBB` hex)

---

## Backup, Restore & Look Codes

- **Portable Classic Backup (`v1 JSON`):** Exports `pulseplayer.favorites.json` alongside copied favourite audio files to `Music/Pulse Player/`. Import with fuzzy match preview before choosing **Merge** or **Replace**.
- **Tracklist Export (CSV & M3U8):** Export playlists/libraries for spreadsheets or cross-player portability.
- **Full Archive Backup (ZIP / `.wav`):** Magic-byte sniffing, ZIP-slip & size safety guards, 5-tier atomic Room reconciliation, unmatched-track report, and **SHA-256** integrity verification. Covers playlists, smart rules, settings, profiles, ratings, Song Moments notes, tags, lyrics, scan exclusions, and listening history.
- **Shareable Look Codes (`PULSE-LOOK-2:`):** Share visual themes independently from audio files right from **Customization Center → Look Codes** (with full fallback import support for legacy **`PULSE-LOOK-1:`** codes).

---

## Responsive Design & Accessibility

- **Compact phones:** Top/bottom navigation chrome (`Docked`, `Floating Pill`, or `Compact Icons`), slide-out drawer, floating or docked frosted Mini Player, fullscreen Now Playing
- **Medium screens & foldables:** Balanced spacing, responsive 2–4 column grids for Albums and Artists, adaptive sheets
- **Expanded tablets & desktop:** Persistent `NavigationRail`, width-constrained readable columns, docked side-by-side Now Playing panel
- **Landscape Now Playing:** Two-pane split view with toggleable full-screen lyrics mode
- **Accessibility:** Minimum `48dp` touch targets across all interactive controls, meaningful `contentDescription` labels, `TabularMono` numerals, **Font Size Scale (`85%–130%`)**, **High-Contrast Text Mode**, **Reduced Motion**, and **Battery Saver** throttling

---

## Privacy, Network Gate & Permissions

| Layer | Enforcement | Behavior |
| --- | --- | --- |
| Build & Factory | `BuildConfig.NETWORK_FEATURES_INCLUDED` | Selects `FullNetworkGateway` or `OfflineNetworkGateway` |
| Runtime & Interceptor | `onlineFeaturesEnabled` (default `false`), `offlineOnlyMode`, `NetworkGateInterceptor` | Blocks all outbound OkHttp requests unless explicitly enabled |

- **`READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE` (max API 32):** Discovering local audio via MediaStore
- **`POST_NOTIFICATIONS` (Android 13+):** Playback controls notification
- **Storage Access Framework (SAF):** User-selected music & backup folders without broad storage access
- **Zero-permission Android Photo Picker (`PickVisualMedia`):** Selecting wallpapers and single/batch cover art safely into private app storage

---

## Architecture & Project Structure

```text
┌──────────────────────────────────────────────────────────────────────┐
│                  Offline Storage (DataStore & Room)                  │
│  Customization & Profiles (DataStore) • Library, Lyrics, Notes,      │
│  Playlists, Smart Rules & Listening Calendar History (Room v8)       │
└───────────────────────────────┬──────────────────────────────────────┘
                                │ Reactive Flows
                                ▼
┌──────────────────────────────────────────────────────────────────────┐
│                ViewModel & Modular State Coordinators                │
│  SettingsState • NavigationState • Playback • TagEditor • Queue      │
│  Profile Manager • LookPresetCodec (v1/v2) • RoutineRampEngine       │
└───────────────────────────────┬──────────────────────────────────────┘
                                │ StateFlows & Actions
                                ▼
┌──────────────────────────────────────────────────────────────────────┐
│             PulseTheme & CompositionLocal Design Pipeline            │
│  ColorScheme • Vibrancy • Surface Tint • High Contrast • Font Scale  │
│  Letter Spacing • Icon Style • Spacing Scale • Card Style • Motion   │
└──┬───────────────────────┬──────────────────────────┬────────────────┘
   │                       │                          │
   ▼                       ▼                          ▼
┌──────────────┐  ┌────────────────────┐  ┌────────────────────────────┐
│  App Shell   │  │ Customization Hub  │  │ Library, Rituals & Player  │
│  Top/Bottom  │  │ 8 Studios + Live   │  │ Songs • Albums • Artists   │
│  Chrome &    │  │ Interactive 4-Tab  │  │ Playlists • Health • NP    │
│  Wallpaper   │  │ Mini-App Preview   │  │ Lyrics Studio • EQ • Search│
└──────────────┘  └────────────────────┘  └────────────────────────────┘
```

```text
app/src/main/java/com/pulse/player/
├── data/
│   ├── backup/         Portable Classic & Full Archive backup/restore + CSV/M3U8 exporters
│   ├── db/             Room v8 database, FTS4 search, DAOs (incl. batch title updates) & entities
│   ├── errorlog/       Structured diagnostics & breadcrumb recorder
│   ├── favorites/      Favourites repository & helpers
│   ├── lyrics/         LRC parser, LrcExporter, serializer & sidecar discovery
│   ├── playlists/      Smart playlist rules & evaluation
│   ├── scan/           MediaStore/SAF scanner, ArtworkLoader, ArtworkOverrideStore & SampleMusicHelper
│   ├── settings/       DataStore Preferences, CustomizationModels/Store, LookPresetCodec v1/v2,
│   │                   ThemeScheduleEvaluator, HexColorCodec, ColorMath & CustomizationProfileCodec
│   └── waveform/       Peak extraction & caching for waveform seekbars
├── library/            CommuteMixPlanner & library discovery helpers
├── playback/           Media3 controller, queue engine, crossfade, ReplayGain, AudioFx,
│                       RoutineRampEngine, AmbientSoundEngine, ShakeShuffleController & SpectrumBus
├── system/             LauncherShortcuts (incl. ACTION_SHUFFLE_RECENT), notifications & helpers
└── ui/
    ├── components/     MiniPlayer, DynamicBlurBackdrop, WaveformSeekBar, TrackRow,
    │                   CommonComponents (pulseCardStyleSpec, resolveArtworkRadiusDp, SectionHeader)
    ├── screens/
    │   ├── Customization:  PersonalizationHubScreen, LiveMiniAppPreview, CustomColorAndThemePanel,
    │   │                   CustomChromeAndScreensPanels, CustomTypeAndProPanels, CustomProfilesPanel
    │   ├── Rituals:        RoutineBuilderSheet, CommuteMixSheet, SongMomentsJournalSheet,
    │   │                   KaraokeReaderOverlay, ListeningCalendarCard, AmbientMixerSheet, FocusTimerSheet
    │   ├── Library & Home: HomeTabsScreen, ForYouScreen, SongsScreen, AlbumsScreen, ArtistsScreen,
    │   │                   PlaylistsScreen, FoldersScreen, DetailScreen, DecadesAndHealthSections
    │   ├── Search & Tags:  SearchScreen, SearchResultSections, GenresAndMetadataScreen
    │   ├── Player & Tools: NowPlayingScreen, LyricsTapSyncStudio, DrivingModeOverlay,
    │   │                   BedsideVisualizerOverlay, EqualizerScreen, RecapScreen, BackupScreen, SettingsScreen
    │   └── layouts/        18 interchangeable player layouts & atmospheric components
    ├── theme/          25 skins, ColorEngine, WithScreenAccent, ArtworkPalette & FrostedGlassStyle
    ├── themes/         PlayerThemes registry & procedural canvases
    ├── util/           LrcEditorHelpers, MetadataCleanupHelper & SearchQuickFilterState
    ├── viewmodel/      MainViewModel & modular coordinators (Settings, Navigation, Queue, TagEditor)
    └── widget/         Jetpack Glance widgets (2×2, 4×1, 4×2 incl. QUICK_MIXES) & WidgetStateStore

docs/
├── assets/
│   └── favicon.svg     Flat midnight-ring Pulse emblem matching the adaptive launcher icon
├── screenshots/        18 high-resolution UI preview renders displayed in this README
├── DECISIONS.md        Architecture & product decisions
└── THIRD_PARTY_NOTICES.md

use this app/
└── PulseMusicPlayer-debug.apk       Prebuilt debug APK ready for sideloading
public/use this app/
└── PulseMusicPlayer-debug.apk       Mirror export for project bundles
```

---

## Build, Test & Verify

### Prerequisites
- **Android Studio:** Ladybug or newer
- **Android SDK:** 35 (`minSdk = 26` — Android 8.0+, `targetSdk = 35`)
- **JDK:** 17+
- **Kotlin:** `2.1.10` (KSP `2.1.10-1.0.29`)
- **AGP / Gradle:** Android Gradle Plugin `8.8.2` via bundled Gradle wrapper
- **Core Libraries:** Compose BOM `2024.10.01`, Media3 `1.5.1`, Room `2.6.1`, Glance `1.1.1`, DataStore Preferences `1.1.1`

### Common Commands

```bash
# Compile Kotlin sources
./gradlew :app:compileDebugKotlin

# Run local JVM & Robolectric unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

Windows PowerShell:

```powershell
.\gradlew.bat :app:compileDebugKotlin
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```

### Unit Test Highlights
- **`CustomizationSuiteTest` & `PersonalizationTest`:** Auto day/night scheduling, `#RRGGBB` hex parsing, HSL/WCAG contrast math, named profile JSON round-trips, screen override codecs, and `PULSE-LOOK-2:` / `PULSE-LOOK-1:` compatibility
- **`Wave2HelpersTest`:** `LrcEditorHelpers` timestamp nudging/shifting/editing/sorting, `MetadataCleanupHelper` smart title cleanup & `SearchQuickFilterState`, `WidgetLayoutStyle.QUICK_MIXES`, and `ACTION_SHUFFLE_RECENT`
- **Backup & Restore:** Classic JSON codec, fuzzy track matching, ZIP magic-byte & ZIP-slip safety guards
- **Audio & Library:** `SampleMusicHelper` (12 songs, 36s duration, valid synced `.lrc` lyrics), 18-layout & skin registries, `ArtworkPalette` & `FrostedGlassStyle` clamping, queue transitions, sleep timers, smart playlists, and listening statistics

---

## Roadmap

- [ ] Real on-device screenshot gallery captured across compact phone, foldable, and tablet form factors
- [ ] Optional ReplayGain scanner for un-tagged local FLAC/MP3 files
- [ ] Expanded playlist collaboration & portable folder-sync profiles
- [ ] Additional Glance widget themes & lock-screen shortcut options

---

## FAQ & Troubleshooting

<details>
<summary><b>Why don't my newly downloaded songs show up immediately?</b></summary>
Open <b>Settings → Library</b> and trigger a rescan. Check <b>Excluded Folders</b> and the minimum track duration filter (default 30s) if short clips or specific directories are hidden.
</details>

<details>
<summary><b>What does "Clear Custom" in Artwork Maintenance do?</b></summary>
It deletes locally stored custom cover image files (including batch-assigned covers and generated sample covers) after a confirmation prompt, falling back to embedded audio artwork. Use <b>Refresh</b> first if you only want to clear cached thumbnails.
</details>

<details>
<summary><b>How do I share my theme without sharing my music library?</b></summary>
Open <b>Settings → Customization Center → Look Codes</b> to copy your compact <code>PULSE-LOOK-2:</code> string. Recipients can paste and preview it before applying.
</details>

<details>
<summary><b>How can I replace the README preview renders with real device screenshots?</b></summary>
Connect your phone via USB debugging and capture directly to <code>docs/screenshots/</code>:
<pre><code>adb exec-out screencap -p &gt; docs/screenshots/frosted-player.png</code></pre>
</details>

---

## Contributing

Contributions, bug reports, and feature ideas are welcome!

1. Fork the repository and create a focused branch from `main`.
2. Preserve offline-first defaults — avoid adding tracking, telemetry, or broad storage permissions.
3. Follow Material 3 semantic theming (`MaterialTheme.colorScheme`), `48dp` minimum touch targets, `contentDescription` labels, and `snake_case` `testTag`s.
4. Keep changes modular and verify both `./gradlew :app:compileDebugKotlin` and `./gradlew :app:testDebugUnitTest` pass before opening a pull request.
5. Never commit API keys, credentials, `local.properties`, or personal media files.

---

## Documentation & Notices

- [`CHANGELOG.md`](CHANGELOG.md) — Release history and detailed notes
- [`docs/DECISIONS.md`](docs/DECISIONS.md) — Architecture and product design decisions
- [`docs/THIRD_PARTY_NOTICES.md`](docs/THIRD_PARTY_NOTICES.md) — Open-source dependency attributions
