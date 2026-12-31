<div align="center">

<img src="docs/assets/favicon.svg" width="96" alt="Pulse Music Player icon">

# Pulse Music Player

### A deeply customizable, private, offline-first music player for Android

Built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Media3 (ExoPlayer)**, **Room**, **DataStore Preferences**, and **Jetpack Glance**.

<p>
  <img src="https://img.shields.io/badge/platform-Android%208.0%2B%20(API%2026%E2%80%9335)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Kotlin-2.1.10-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.1.10">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose Material 3">
  <img src="https://img.shields.io/badge/Customization-8%20Studios-FF6DAA?style=flat-square" alt="8 Customization Studios">
  <img src="https://img.shields.io/badge/Profiles-12%20Named%20%2B%204%20Templates-4DD9F5?style=flat-square" alt="Profiles & Templates">
  <img src="https://img.shields.io/badge/Player%20Layouts-18-FF9F1C?style=flat-square" alt="18 Player Layouts">
  <img src="https://img.shields.io/badge/Skins-25-9B7BFF?style=flat-square" alt="25 Skins">
  <img src="https://img.shields.io/badge/Sample%20Songs-12%20Offline-00C3FF?style=flat-square" alt="12 Offline Sample Songs">
  <img src="https://img.shields.io/badge/privacy-offline--first-22C55E?style=flat-square" alt="Offline-first">
</p>

<br>

<img src="docs/screenshots/hero-banner.jpg" width="100%" alt="Pulse Music Player showcase banner featuring the For You hub, Frosted Glass player, and 8-Studio Customization Center">

<br>

[Screenshots](#-screenshots) · [Customization Center](#-full-customization-center) · [Listening Rituals](#-listening-rituals--craft) · [Frosted Glass](#-frosted-glass--dynamic-blur) · [Features](#-features-at-a-glance) · [Sample Music](#-built-in-sample-music-library) · [Layouts & Skins](#-player-layouts--skins) · [Backups](#-backup--restore) · [Architecture](#-architecture--project-structure) · [Build Guide](#-build-requirements--commands)

</div>

---

## ✨ Why Pulse Music Player?

Pulse Music Player is a local-first Android audio player designed for listeners who want audiophile playback tooling, mindful everyday listening rituals, and complete control over how their music player looks, reads, and behaves—all without accounts, ads, or cloud lock-in.

- **Strictly offline & private by default:** No ads, tracking, telemetry, mandatory sign-in, or background uploads. Optional network/AI helpers are disabled by default (`onlineFeaturesEnabled = false`, `offlineOnlyMode`) and blocked by an OkHttp gate interceptor.
- **Unmatched customization in one hub:** The **8-Studio Customization Center** puts HSL & `#RRGGBB` hex color editing, automatic day/night theme scheduling, per-screen accent overrides, custom wallpapers, bottom/top chrome styling, reorderable tabs & header shortcuts, per-screen layouts, typography scaling (`85%–130%`), icon feel, spacing rhythm, Now Playing & Lyrics Pro styling, motion controls, **12 saved named full-app profiles**, and **`PULSE-LOOK-2:`** shareable look codes in one live-previewed console.
- **Mindful listening rituals:** Build gentle **Wind-Down & Sunrise Alarm** routines, capture timestamped track memories in the **Song Moments Journal**, generate duration-matched mixes in the **Commute Mix Builder**, sing along inside the **Fullscreen Karaoke Reader** with live beat glow, and track habits on the **Listening Calendar heatmap**.
- **Instant first-run experience:** Empty libraries automatically load **12 synthesized 36-second stereo sample songs** with bespoke cover art, time-synced `.lrc` lyrics, and **3 curated starter playlists**—removable in one tap anytime.
- **Audiophile playback & DSP:** Media3 (ExoPlayer) gapless engine, configurable equal-power crossfade, ReplayGain (Track/Album + preamp), A–B loop, timestamp bookmarks, hardware-aware 5/10-band EQ, Bass Boost, Virtualizer, Reverb, **L/R Stereo Channel Balance**, Mono Mode, Limiter, and **per-device auto audio profiles**.
- **Adaptive across every screen:** Purpose-built Material 3 layouts for compact phones, foldables, tablets, and desktop/large windows using Window Size Classes, with `48dp` minimum touch targets, high-contrast text mode, reduced motion, and Battery Saver effect scaling.
- **Safe, portable storage:** MediaStore + Storage Access Framework (SAF) scanning, Recycle Bin with restore & age badges, Duplicate Finder, CSV/M3U8 tracklist export, and atomic Room backup/restore with SHA-256 verification.

---

## 📸 Screenshots

> _Note: All visuals below are high-resolution UI preview renders illustrating Pulse Music Player's screens, customization studios, listening rituals, and built-in offline sample library._

### 🎛️ Customization Center, Chrome & Profiles

| 8-Studio Customization Center | Tabs, Chrome & Typography | Profiles & Look Codes |
| :---: | :---: | :---: |
| <img src="docs/screenshots/customization-center.jpg" width="260" alt="Customization Center with Live Preview, Auto Day/Night Schedule, HSL and Hex Color Editor, AAA Contrast badge, and Personal Wallpaper sliders"> | <img src="docs/screenshots/chrome-typography.jpg" width="260" alt="Tabs and Chrome studio showing Floating Pill nav bar style, Swipe Between Tabs toggle, reorderable header shortcuts, Typography specimen, text scaling, and icon styles"> | <img src="docs/screenshots/profiles-and-codes.jpg" width="260" alt="Profiles and Look Codes studio showing 4 Starter Templates, Saved Profiles manager, and PULSE-LOOK-2 export/import"> |
| Pinned collapsible **Live Mini-App Preview**, Auto Day/Night Schedule, HSL sliders & `#RRGGBB` hex editor with WCAG contrast badge, swatches, and wallpaper blur/dim controls | Bottom nav bar styles (`Docked`, `Floating Pill`, `Compact`), swipe-tabs toggle, top bar style, reorderable header shortcuts, font pairing, `85%–130%` scaling & icon styles | 4 one-tap starter templates (**OLED Midnight**, **Daylight Editorial**, **Compact Studio**, **Pastel Glow**), up to 12 saved named profiles & **`PULSE-LOOK-2:`** code sharing |

### 🌙 Listening Rituals, Karaoke & Insights

| Listening Rituals | Karaoke Reader & Calendar | Playlists & Monthly Recap |
| :---: | :---: | :---: |
| <img src="docs/screenshots/listening-rituals.jpg" width="260" alt="Listening Rituals screen featuring Smart Wind-Down and Sunrise Alarm routines, Commute Mix Builder, and Song Moments Journal"> | <img src="docs/screenshots/karaoke-calendar.jpg" width="260" alt="Fullscreen Karaoke Reader with live beat glow and Listening Calendar streak heatmap"> | <img src="docs/screenshots/playlists-recap.jpg" width="260" alt="Playlists grid and list with song count and duration totals alongside Monthly Recap"> |
| **Wind-Down & Sunrise Alarm** fade routines with ambient sound layers, **Commute Mix Builder** with duration target & blending, and timestamped **Song Moments Journal** | Distraction-free **Karaoke Reader** with soft reactive beat glow & `.lrc` export paired with the **Listening Calendar heatmap** and daily play log | Grid & List playlists with **song count & duration totals**, pinned cards, Monthly Recap streak summary, genre breakdown bars & shareable recap card |

### 🎧 Now Playing, Lyrics & Driving Mode

| Frosted Glass Player | Synced Lyrics View | Driving Mode |
| :---: | :---: | :---: |
| <img src="docs/screenshots/frosted-player.jpg" width="260" alt="Frosted Glass Now Playing player with blurred album artwork, waveform seekbar, spectrum visualizer, and Up Next pill"> | <img src="docs/screenshots/synced-lyrics.jpg" width="260" alt="Synced Lyrics view over blurred album art with active glowing line, search, font stepper, and .LRC export"> | <img src="docs/screenshots/driving-mode.jpg" width="260" alt="High-contrast OLED Driving Mode overlay with sleep timer pill, live synced lyric line, and oversized transport buttons"> |
| Dynamic album-art blur backdrop, `Song / Lyrics` pill toggle, Focus Mode, waveform seekbar, live spectrum visualizer & translucent Up Next pill | Glowing active lyric line, dimmed neighbors, in-lyrics search, `A− / A+` font stepper, multi-line copy & one-tap **Export `.LRC`** | Pure-black high-contrast OLED layout, sleep timer pill, live synced lyric line, optional keep-screen-on & glove-friendly oversized controls |

### 🏠 Home, Library, Studio, Equalizer & Backup

| For You Home Hub | Songs Library | Now Playing Studio |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home-foryou.jpg" width="260" alt="For You Home screen with custom greeting, Resume Listening card, ritual pills, mixes, and floating pill nav bar"> | <img src="docs/screenshots/library-songs.jpg" width="260" alt="Songs library screen with inline search, filter chips, Random Album button, codec badges, and A-Z fast scroller"> | <img src="docs/screenshots/player-studio.jpg" width="260" alt="Now Playing Studio showing theme thumbnails, Frosted Glass sliders, artwork shapes, play button shapes, and stage toggles"> |
| Custom greeting banner, Resume Listening card, quick ritual pills (`Commute Mix`, `Wind-Down`, `Random Album`), mixes & floating frosted Mini Player | Inline search & filter chips (`All`, `Favorites`, `Lyrics`, `Notes`), **Quick Jump to Random Album**, codec badges (`FLAC`/`WAV`), favorites & A–Z scroller | Selectable player themes (**18 layouts**), Blur Intensity / Glass Tint / Backdrop Dim sliders, Artwork & Play Button shapes, Ambient Glow & Keep Screen On |

| 10-Band Equalizer & DSP | Backup & Restore |
| :---: | :---: |
| <img src="docs/screenshots/equalizer.jpg" width="260" alt="10-band Graphic Equalizer with Headphones auto audio profile, A/B compare, Bass Boost, Virtualizer, Reverb, and L/R Balance"> | <img src="docs/screenshots/backup-restore.jpg" width="260" alt="Backup and Restore screen showing SHA-256 verified Full Archive backup and CSV/M3U8 portable exports"> |
| Hardware-aware 5/10-band EQ curve, **per-device auto audio profile** badge, A/B compare, Bass Boost, Virtualizer, Reverb, **L/R Stereo Balance**, Mono & Limiter | Classic folder export, **SHA-256 verified Full Archive** backup with selective toggles (Playlists, Profiles & Settings, Lyrics & Journal Notes) & **CSV / M3U8** exports |

---

## 🎛️ Full Customization Center

Open **Settings → Customization Center** (or tap any **Jump to Studio** chip inside **Settings → Appearance**) to tailor virtually every aspect of Pulse Music Player without restarting or losing playback. Everything persists strictly offline via **DataStore Preferences** and updates reactively through a single `PulseTheme` + `CompositionLocalProvider` pipeline.

### Collapsible Live Interactive Mini-App Preview
Pinned at the top of the Customization Center is an interactive preview card with **4 tappable tabs** (**Home**, **Songs**, **Albums**, **Player**). Switch frames as you tweak to verify colors, contrast, card surface style, global roundness, artwork radius, bottom bar chrome, font scaling, icon style, spacing rhythm, hero greeting, and Now Playing shapes in real time—or collapse it for extra scrolling room.

### The 8 Customization Studios

| # | Studio Tab | Complete Controls & Options |
| :-: | --- | --- |
| 1 | **Colors & Theme** | Polarity (`System`, `Light`, `Dark`, `AMOLED`) · **Auto Day/Night Schedule** (custom day start hour, night start hour, midnight-wrapping evaluation, independent day & night modes such as `07:00 Light` / `20:00 AMOLED`) · **HSL Sliders** (Hue, Saturation, Lightness) synchronized with validated **`#RRGGBB` Hex Input** & live **WCAG contrast badge** · Curated accent swatches · Optional **Secondary Seed Accent** · **Color Vibrancy** (`50%–150%`) · **Surface Tint Strength** (`0%–100%`) · **High-Contrast Text Mode** · **Per-Screen Accent Overrides** (*Home*, *Library*, *Player*, *Settings* — also propagates into *Detail*, *Equalizer*, *Skin & Theme*, and *Player Studio*) · **Personal Wallpaper Studio** via zero-permission Android Photo Picker with live **Blur** (`0%–100%`) and **Dim** (`10%–85%`) sliders |
| 2 | **Tabs & Chrome** | Bottom Navigation Bar style (**Docked**, **Floating Pill**, **Compact Icons**) · Tab Label Mode (`Always`, `Selected`, `Hidden`) · **Swipe Between Tabs** toggle · Top Bar style (**Standard**, **Compact**, **Minimal**) · **Show, Hide & Reorder Header Shortcuts** (`Rescan`, `Search`, `Quick Commands`, `Quick Theme`, `Equalizer`, `Routines`, `Settings`) · **Show, Hide, Reorder & Launch Home Tabs** (safely enforces at least 1 visible tab) · **Mini-Player Styling** (style: `Floating Pill` / `Docked Bar`, progress bar position, extra action button, spinning artwork toggle, Party Mode reactive glow) |
| 3 | **Screens** | **Global Corner Roundness** (`0–32dp` feeding `MaterialTheme.shapes` across Albums, Artists, Playlists & cards) · **Global Card Surface Style** (`Elevated`, `Outlined`, `Flat`, `Tonal Glass`) via shared `pulseCardStyleSpec` · **Global Artwork Radius Mode** (`Match Theme`, `Sharp`, `Rounded`, `Circle`) across Track Rows, Albums, Artists, Playlists, Mini-Player & Live Preview · **For You** custom hero greeting name + show/hide/reorder sections · **Songs** row density, album/duration/codec/artwork/favorite badge toggles & A–Z alphabet scroller toggle · **Albums** layout (`Grid`, `List`, `Overlay`), `2 / 3 / 4` columns, metadata toggle & full action parity (**Play**, **Pin**, **Overflow Menu**) in List mode · **Artists** layout (`List`, `Circle Grid`, `Card Grid`) & `2 / 3 / 4` columns · **Playlists** layout (`List`, `Grid`) & count/duration metadata toggle · **Folders** track count toggle |
| 4 | **Typography** | Live Typography Specimen card · **Font Pairing** (`Modern Sans`, `Editorial Serif`, `Studio Mono`) · **Font Size Scale** (`85%–130%`) · **Letter Spacing** (`Tight`, `Normal`, `Airy`) · **Uppercase Section Labels** (applies globally to `SectionHeader`, `SettingsSectionHeader`, and Live Preview) · **High-Contrast Text Mode** · **Icon Style Feel** (`Rounded`, `Outlined`, `Bold` — drives navigation bar and preview icons) · **Global Spacing Scale** (`Compact`, `Balanced`, `Generous` — scales section gaps across For You, Playlists, Settings, Customization Hub & cards) |
| 5 | **Now Playing** | **Artwork Shape** (`Rounded`, `Square`, `Circle`, `Vinyl`) · **Play Button Shape** (`Circle`, `Squircle`, `Rounded Square`, `Capsule`) · **Background Style** · **Backdrop Blur** & **Backdrop Dim** sliders · **Ambient Artwork Glow** toggle · **Keep Screen On** in Now Playing (`FLAG_KEEP_SCREEN_ON`) · **Seekbar Style** & height controls · Quick link to **Button Studio** (show/hide/reorder player controls) · **Lyrics Pro** settings (text size, alignment, line spacing, dimming, soft blur, **Live Beat Glow**) |
| 6 | **Motion** | **Animation Speed Multiplier** · **Navigation Transition Style** · **Shake-to-Shuffle Sensitivity** · **Reduced Motion** override (automatically pauses continuous visualizers and spinning artwork) |
| 7 | **Profiles** | **Save Current Look** as a named profile (up to **12 profiles**, sanitized names up to 28 chars) · **Apply**, **Update Current**, **Rename**, **Duplicate**, and **Delete** (with confirmation dialog) · **4 One-Tap Starter Templates** (see table below) |
| 8 | **Look Codes** | Export your entire theme, color, chrome, layout, typography, player & motion setup as a compact **`PULSE-LOOK-2:`** code · Paste & preview before applying · Full backward compatibility for legacy **`PULSE-LOOK-1:`** codes · Per-section reset buttons to safely restore defaults |

### Built-in One-Tap Starter Templates

| Template | Swatch | Polarity | Highlights |
| --- | :---: | :---: | --- |
| **OLED Midnight** | `#818CF8` Indigo | AMOLED | True-black canvas, Floating Pill nav bar, Compact top bar, High-Contrast text, zero surface tint |
| **Daylight Editorial** | `#C66B3D` Terracotta | Light | Editorial Serif font, Generous spacing, Airy letter tracking, Docked nav bar, Album Overlay grid |
| **Compact Studio** | `#34D399` Emerald | Dark | Studio Mono font, Compact track rows & spacing, Compact Icons bar, Minimal top bar, Outlined icons, Artist Circle Grid |
| **Pastel Glow** | `#F472B6` Rose | Dark | Tinted glass surfaces, soft rounded corners, luminous rose accent palette |

### Settings Discovery & Navigation
- **Instant Settings Search:** Search any knob directly—including *hex color*, *schedule*, *font scale*, *header icons*, *albums layout*, *card style*, *corner radius*, *shake*, *equalizer*, *loudness*, *crossfade*, *artist*, *profiles*, or *backup*.
- **Quick Essentials & Jump Chips:** Direct **Customization Center** entry (`8 Studios` badge), **Theme Polarity** deep-link straight to the Colors & Theme tab, and **Jump to Studio** chips inside **Appearance**.
- **Live Schedule Sync:** When Auto Day/Night Schedule is active, the app evaluates the clock on launch and checks every 60 seconds in the foreground, updating `AppBackground`, frosted chrome, and every active screen instantaneously.

---

## 🌙 Listening Rituals & Craft

Beyond playback and customization, Pulse Music Player includes offline rituals built around everyday listening moments:

| Ritual / Feature | What It Does |
| --- | --- |
| **Smart Wind-Down & Sunrise Alarm** | Build reusable **Wind-Down** bedtime routines (progressive volume fade-out + optional Rain, Ocean, or Brown Noise layers + optional stop delay) and **Sunrise Alarm** wake-up routines (gentle volume ramp-in to a chosen playlist). Powered by `RoutineRampEngine` with live progress tracking. |
| **Song Moments Journal** | Capture, browse, search, and revisit timestamped personal track notes and memories anchored to exact playback positions—searchable directly from global Search. |
| **Per-Device Auto Audio Profiles** | Save separate EQ & DSP profiles for wired headphones, Bluetooth outputs, and the device speaker so your sound curve adapts automatically when audio routes change. |
| **Fullscreen Karaoke Reader** | Distraction-free synced lyrics stage with optional **live audio-reactive beat glow** (respecting Reduced Motion & Battery Saver), crisp tap-to-seek lines, large playback controls, and one-tap **`.lrc` export**. |
| **Commute Mix Builder** | Pick any two sources (*Favorites*, *Recent*, *All Songs*, or custom playlists), choose a **target duration**, select a blend mode (*Interleaved* and more), toggle duplicate avoidance, re-roll with shuffle seed, and either play immediately or save as a playlist. |
| **Listening Calendar Heatmap** | Visual day-by-day heatmap showing listening intensity, streak tracking, and an interactive daily song log—paired with **Recap Charts**, **Trophy Case**, **Album Journey**, and **Wrapped Story** overlays. |
| **Everyday Polish Touches** | **Song count & duration totals** inside playlist cards · **One-tap `.lrc` synced lyrics export** · **Quick Jump to Random Album** in Library · **Left/Right Stereo Channel Balance** slider in Audio Controls · **Ambient Sound Mixer** · **Focus Timer** · **Bedside Visualizer** · **Guess the Song** mini-game · **Quick Command Palette** · **Quick Theme Sheet** · **Mix Share Card** generator. |

---

## 🧊 Frosted Glass & Dynamic Blur

Pulse Music Player's signature visual mode extracts a **multi-stop color palette** (`primary`, `secondary`, `tertiary`, and `deepBase`) from the currently playing track's album cover and drives a silky, battery-conscious blur backdrop across the interface:

- **Cross-API blur pipeline:** Combines cached off-thread box blur (`BlurCache`) across Android 8.0–15 (API 26–35) with hardware `RenderEffect` diffusion on Android 12+ (API 31+) when Battery Saver is off.
- **Zero-recomposition ambient motion:** Drifting multi-stop radial glow halos animate strictly inside the Compose draw phase and automatically pause under **Reduced Motion** or **Battery Saver**.
- **Minimalist Focus Mode:** A dedicated toggle in the Frosted Glass top bar smoothly collapses badges, the spectrum visualizer, quick actions, and the Up Next pill so only album art, title/artist, seekbar, and transport controls remain.
- **Studio Tuning Controls:** Open **Customization Center → Now Playing** (or **Custom Player Studio → Colors**) to tune:
  - **Blur Intensity** (`20%`–`100%`, default `72%`)
  - **Glass Tint Opacity** (`8%`–`48%`, default `22%`)
  - **Backdrop Dim** (`10%`–`90%`)
  - **Glass Mini Player & Nav Bar** — extend frosted glass across persistent chrome or keep it strictly inside Now Playing.
- **Subtle Library Ambient Glow:** Even outside the Frosted Glass skin, non-AMOLED Library screens softly echo the active track's artwork colors in the background halo.

---

## 🚀 Features at a Glance

| Area | Capabilities |
| --- | --- |
| **Customization Center** | 8 studios, collapsible 4-tab Live Mini-App Preview, HSL + `#RRGGBB` hex picker with WCAG badge, auto day/night schedule, secondary accent, vibrancy, surface tint, per-screen overrides, Photo Picker wallpaper (blur/dim), chrome/header/tab customization, per-screen layouts, font scale (`85%–130%`), icon style, spacing scale, 12 named profiles, 4 starter templates & `PULSE-LOOK-2:` / `PULSE-LOOK-1:` codec |
| **Library & Discovery** | For You hub (custom greeting & reorderable sections), Songs (density, badges, A–Z scroller), Albums (`Grid`/`List`/`Overlay`, 2–4 cols, Quick Random Album, pin & menu in list mode), Artists (`List`/`Circle Grid`/`Card Grid`, 2–4 cols), Playlists (`List`/`Grid` with song counts & duration totals), Folders (flat/tree + track counts), Duplicate Finder, Recycle Bin with restore & age badges |
| **Rituals & Mixes** | Smart Wind-Down & Sunrise Alarm routines, Ambient Sound Mixer, Focus Timer, Commute Mix Builder with duration target & blending, Song Moments Journal, Smart Playlist rule builder |
| **Playback Engine** | Media3 (ExoPlayer) engine, gapless album playback, equal-power crossfade (`0–12s`), ReplayGain (Track/Album + preamp), fade on play/pause, speed & pitch presets, A–B loop, timestamp bookmarks, smart shuffle, shake-to-shuffle, queue snapshots & ETA, sleep timer (time, tracks, end of track/queue + fade-out), persistent resume playback |
| **Now Playing** | 18 interchangeable layouts, custom artwork & play-button shapes, swipe-to-skip & double-tap seek gestures, waveform / wavy / classic seekbars, live spectrum visualizer, customizable button ordering & visibility, audio signal path badge, keep-screen-on option, Bedside Visualizer |
| **Lyrics & Karaoke** | Synced `.lrc` playback & sidecar discovery, **Fullscreen Karaoke Reader** with live beat glow, in-lyrics search, `A− / A+` font stepper, alignment/spacing/dimming/soft-blur controls, multi-line copy, Tap-Sync LRC studio, one-tap `.lrc` import & export |
| **Driving Mode** | High-contrast pure-black OLED overlay, oversized touch targets, live synced lyric bar, active sleep timer pill, optional keep-screen-on |
| **Equalizer & DSP** | Hardware-aware 5/10-band EQ, Bass Boost, Virtualizer, Reverb, **L/R Stereo Channel Balance**, Mono Mode, Limiter, A/B snapshot compare, custom Sound Profiles & **per-device auto audio profiles** |
| **Search, Tags & Commands** | Fast SQLite FTS4 search matching titles, artists, albums, genres, folders, **Song Moments notes**, and pinned items; single & batch tag editor; **Quick Command Palette** |
| **Insights & Games** | Listening History, **Listening Calendar heatmap** with daily song log, multi-range Recap (week/month/year/all-time), streaks, Trophy Case, Album Journey, Wrapped Story overlay, Guess the Song mini-game, shareable Recap & Mix cards |
| **Backup & Export** | Portable Classic folder backup (`pulseplayer.favorites.json` v1 + copied audio), Full Archive ZIP/`.wav` backup with SHA-256 verification, **CSV & M3U8** tracklist export |
| **Widgets & System** | 2×2, 4×1, and 4×2 Jetpack Glance home-screen widgets with opacity/layout/element controls, dynamic launcher shortcuts, MediaStyle notification, output route picker, refreshed flat ringed adaptive & monochrome launcher icon |
| **Diagnostics & Safety** | Built-in Error Log & Crash Recovery screen, breadcrumb history, copyable diagnostic reports, offline-only privacy guard |
| **Optional AI Studio** | Disabled by default (`onlineFeaturesEnabled = false`, `offlineOnlyMode`). When explicitly enabled by the user with a key, unlocks audio transcription, cover art generation, wallpaper generation, and clip generation |

---

## 🎶 Built-in Sample Music Library

To make exploring every visual, customization, lyrics, karaoke, equalizer, and ritual feature effortless on a fresh device with no local MP3 files, Pulse Music Player bundles **12 offline synthesized 44.1 kHz stereo PCM `.wav` songs**—each **36 seconds** long so they cleanly pass the default 30-second minimum duration filter.

Every sample song includes:
- Multi-section stereo arrangements (detuned chorus pads, sub-bass pulse, melodic arpeggios, lifted second section, and genre-matched percussion)
- Bespoke 512×512 generated cover art saved directly into `custom_art` for instant display and multi-stop palette extraction
- **7-line time-synced `.lrc` lyrics** stored in Room and as sidecar `.lrc` files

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

### Managing Sample Music
- **Auto-seed once on empty library:** Fresh installs load all 12 sample songs automatically.
- **Load manually anytime:** Tap **Load Sample Music (12 Songs)** on the empty library screen, or open **Settings → Library → Load Sample Music**.
- **One-tap cleanup:** Open **Settings → Library → Remove Sample Music** to cleanly delete all sample audio files, generated covers, synced lyrics, and starter playlists. Your choice is remembered permanently so they will not reappear automatically.

---

## 🎨 Player Layouts & Skins

### 18 Selectable Player Layouts
Switch anytime under **Settings → Player Layout** or **Custom Player Studio** without interrupting playback or your queue:

| # | Layout | Style | # | Layout | Style |
| :-: | --- | --- | :-: | --- | --- |
| 1 | **Classic** | Balanced artwork, seekbar & standard transport controls | 10 | **Pixel Expressive** | Bold rounded Material 3 expressive shapes & controls |
| 2 | **Mountain Horizon** | Atmospheric sunset ridge canvas with expandable queue | 11 | **Namida Waveform** | Warm analog tone with signature waveform focus |
| 3 | **Mesh Glass** | Soft gradient mesh glass panel with bright highlights | 12 | **Atmospheric Queue** | Mist & forest atmospheric backdrop with integrated queue |
| 4 | **Minimal Mood** | Clean, distraction-free dark typography & calm controls | 13 | **Vinyl Turntable** | Studio turntable tonearm & rotating platter layout |
| 5 | **Acoustic** | Warm wooden studio aesthetic with classic dials | 14 | **Minimal Typography** | Editorial typographic focus with crisp hierarchy |
| 6 | **Vinyl** | Spinning vinyl disc artwork & sleeve presentation | 15 | **Split Artwork-Left** | Side-by-side split layout with adjustable upper ratio |
| 7 | **Coastal Ocean** | Deep cerulean ocean canvas with tranquil motion | 16 | **Compact Card** | Tight floating rounded card ideal for one-handed use |
| 8 | **Starry Sky** | Night sky starfield canvas with soft twinkling glow | 17 | **Waveform Studio** | Wide studio waveform monitor with precision scrubbing |
| 9 | **Immersive Artwork** | Full-bleed edge-to-edge album artwork stage | 18 | **Frosted Glass** | Dynamic album-art blur backdrop, glass console & Focus Mode |

### 25 Skins, Color Sources & Wallpapers
- **Core & Dark:** Studio Amber, Plum, Aurora, Afterglow, Ocean, Sunrise, Forest, Mono, Pure Black (AMOLED), Neon, Candy, Lava, Dark Plum
- **Expressive & Signature:** Pixel Material, Namida Amber, Cyberpunk, Atmospheric Mist, Expressive Indigo, Monochrome, **Frosted Glass**
- **Light & Soft:** Warm Linen, Daylight Mist, Soft Lavender, Sky Studio, Botanical Sage
- **Live Wallpapers:** **Album Blur**, Starry, Waves, Mountain — plus any custom photo via Android Photo Picker with live blur and dim sliders
- **Color Sources:** Pulse Palette, Material You (Android 12+ dynamic color), Artwork-Driven, or Custom Seed (HSL / `#RRGGBB` hex)
- **Typography Presets:** Modern Sans, Editorial Serif, and Studio Mono

---

## 💾 Backup & Restore

### Portable Classic Backup (`v1 JSON`)
Self-contained export preserving favourites alongside copies of the actual audio files:
1. Open **Settings → Backup & Restore → Classic**.
2. Tap **Export to Music/Pulse Player** to produce:
   ```text
   Music/
   └── Pulse Player/
       ├── pulseplayer.favorites.json
       ├── favourite-song-1.flac
       └── favourite-song-2.mp3
   ```
3. Copy that folder to a new device, tap **Import Folder**, and preview fuzzy matches (filename/size → title/artist/album/duration) before choosing **Merge** or **Replace**.

### Tracklist Export (CSV & M3U8)
Export your library directly from **Backup & Restore** as **CSV** (spreadsheets/archiving) or **M3U8** (cross-player playlist portability).

### Full Archive Backup (ZIP / `.wav`)
- Magic-byte inspection for ZIP, JSON, and real WAV files
- ZIP-slip and archive-size safety guards
- Backs up playlists, smart rules, settings, profiles, ratings, Song Moments notes, tags, lyrics, scan exclusions, and listening history
- Deterministic 5-tier track reconciliation inside atomic Room transactions
- Explicit **Merge** or **Replace** modes with post-restore unmatched-track report
- **SHA-256** manifest integrity verification

### Shareable Look Codes (`PULSE-LOOK-2:`)
Export or import visual customizations alone (without touching audio or library data) right from **Customization Center → Look Codes**. Legacy **`PULSE-LOOK-1:`** codes remain 100% importable with automatic fallback defaults for newer fields.

---

## 📱 Responsive Design & Accessibility

- **Compact phones:** Top/bottom navigation chrome (`Docked`, `Floating Pill`, or `Compact Icons`), slide-out drawer, floating or docked frosted Mini Player, fullscreen Now Playing
- **Medium screens & foldables:** Balanced spacing, responsive 2–4 column grids for Albums and Artists, adaptive sheets
- **Expanded tablets & desktop:** Persistent `NavigationRail`, width-constrained readable columns, and docked side-by-side Now Playing panel
- **Accessibility:** Minimum `48dp` touch targets across all interactive controls, meaningful `contentDescription` labels, `TabularMono` numerals for timers/hex codes/percentages, **Font Size Scale (`85%–130%`)**, **High-Contrast Text Mode**, **Reduced Motion**, and **Battery Saver** automatic visual throttling

---

## 🔐 Privacy, Network Gate & Permissions

| Layer | Enforcement | Behavior |
| --- | --- | --- |
| Build & Factory | `BuildConfig.NETWORK_FEATURES_INCLUDED` | Selects `FullNetworkGateway` or `OfflineNetworkGateway` |
| Runtime & Interceptor | `onlineFeaturesEnabled` (default `false`), `offlineOnlyMode`, `NetworkGateInterceptor` | Blocks all outbound OkHttp requests unless explicitly enabled by the user |

### Permissions Overview
- **`READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE` (max API 32):** Scanning your local audio library via MediaStore
- **`POST_NOTIFICATIONS` (Android 13+):** Playback controls media notification
- **Storage Access Framework (SAF):** User-selected music folders & backup folders without broad file permissions
- **Zero-permission Android Photo Picker (`PickVisualMedia`):** Selecting personal wallpapers and custom cover art (copied safely to private app storage)

---

## 🏗️ Architecture & Project Structure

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
│  SettingsState • NavigationState • Playback • Schedule Evaluator     │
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
│  Chrome &    │  │ Interactive 4-Tab  │  │ Playlists • Folders • NP   │
│  Wallpaper   │  │ Mini-App Preview   │  │ Karaoke • Journal • EQ     │
└──────────────┘  └────────────────────┘  └────────────────────────────┘
```

```text
app/src/main/java/com/pulse/player/
├── data/
│   ├── backup/         Portable Classic & Full Archive backup/restore + CSV/M3U8 exporters
│   ├── db/             Room v8 database, FTS4 search, DAOs, entities & migrations
│   ├── errorlog/       Structured diagnostics & breadcrumb recorder
│   ├── favorites/      Favourites repository & helpers
│   ├── lyrics/         LRC parser, LrcExporter, serializer & sidecar discovery
│   ├── playlists/      Smart playlist rules & evaluation
│   ├── scan/           MediaStore/SAF scanner, ArtworkLoader & SampleMusicHelper (12 songs)
│   ├── settings/       DataStore Preferences, CustomizationModels/Store, LookPresetCodec v1/v2,
│   │                   ThemeScheduleEvaluator, HexColorCodec, ColorMath & CustomizationProfileCodec
│   └── waveform/       Peak extraction & caching for waveform seekbars
├── library/            CommuteMixPlanner & library discovery helpers
├── playback/           Media3 controller, queue engine, crossfade, ReplayGain, AudioFx,
│                       RoutineRampEngine, AmbientSoundEngine, ShakeShuffleController & SpectrumBus
├── system/             Shortcuts, notifications & platform helpers
└── ui/
    ├── components/     MiniPlayer, DynamicBlurBackdrop, WaveformSeekBar, TrackRow,
    │                   CommonComponents (pulseCardStyleSpec, resolveArtworkRadiusDp, SectionHeader)
    ├── screens/
    │   ├── Customization:  PersonalizationHubScreen, LiveMiniAppPreview, CustomColorAndThemePanel,
    │   │                   CustomChromeAndScreensPanels, CustomTypeAndProPanels, CustomProfilesPanel,
    │   │                   PersonalizationPresetTab, PlayerCustomizeScreen
    │   ├── Rituals:        RoutineBuilderSheet, CommuteMixSheet, SongMomentsJournalSheet,
    │   │                   KaraokeReaderOverlay, ListeningCalendarCard, AmbientMixerSheet, FocusTimerSheet
    │   ├── Library & Home: HomeTabsScreen, ForYouScreen, SongsScreen, AlbumsScreen,
    │   │                   ArtistsScreen, PlaylistsScreen, PlaylistCards, FoldersScreen, DetailScreen
    │   ├── Player & Tools: NowPlayingScreen, DrivingModeOverlay, BedsideVisualizerOverlay,
    │   │                   EqualizerScreen, SearchScreen, RecapScreen, BackupScreen, SettingsScreen
    │   └── layouts/        18 interchangeable player layouts & atmospheric components
    ├── theme/          25 skins, ColorEngine & CompositionLocals, WithScreenAccent,
    │                   ArtworkPalette, FrostedGlassStyle & scaled Type.kt
    ├── themes/         PlayerThemes registry & procedural canvases
    ├── viewmodel/      MainViewModel, SettingsStateCoordinator, NavigationStateCoordinator & helpers
    └── widget/         Jetpack Glance widgets (2×2, 4×1, 4×2) & WidgetStateStore

docs/
├── assets/
│   └── favicon.svg     Refreshed flat midnight-ring Pulse emblem matching the launcher icon
├── screenshots/        15 high-resolution UI preview renders displayed in this README
├── DECISIONS.md        Architecture & product decisions
└── THIRD_PARTY_NOTICES.md
```

---

## 🛠️ Build Requirements & Commands

- **Android Studio:** Ladybug or newer
- **Android SDK:** 35 (`minSdk = 26` — Android 8.0+, `targetSdk = 35`)
- **JDK:** 17+
- **Kotlin:** `2.1.10` (KSP `2.1.10-1.0.29`)
- **AGP / Gradle:** Android Gradle Plugin `8.8.2` via bundled Gradle wrapper
- **Core Libraries:** Compose BOM `2024.10.01`, Media3 `1.5.1`, Room `2.6.1`, Glance `1.1.1`, DataStore Preferences `1.1.1`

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

The test suite verifies:
- **`CustomizationSuiteTest` & `PersonalizationTest`:** Auto day/night theme scheduling (including midnight-crossing windows), `#RRGGBB` hex parsing & clamping, HSL/vibrancy/WCAG contrast math, named profile JSON round-trip & 12-profile cap, screen override codecs, and `PULSE-LOOK-2:` / `PULSE-LOOK-1:` backward compatibility
- **Backup & Restore:** Classic JSON codec, fuzzy track matching, ZIP/archive magic-byte & ZIP-slip safety guards
- **Audio & Library:** `SampleMusicHelper` (12 songs, 36s duration, valid synced `.lrc` lyrics), 18-layout & skin registries, `ArtworkPalette` & `FrostedGlassStyle` clamping, queue transitions, sleep timers, smart playlists, and listening statistics

### Build Debug APK

```bash
./gradlew :app:assembleDebug
```

---

## 📄 License & Contributions

Contributions are welcome! Please keep pull requests focused, preserve offline-first defaults, maintain `48dp` minimum accessible touch targets and semantic Material 3 theming (`MaterialTheme.colorScheme`), and verify both `:app:compileDebugKotlin` and `:app:testDebugUnitTest` before submitting. Never commit API keys, credentials, `local.properties`, generated build output, or private media files.
