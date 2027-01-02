<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="120" alt="HexaGun">
</p>

<h1 align="center">HexaGun</h1>

<p align="center">
  <b>Your music, your lyrics, your glass.</b><br>
  An unofficial Android music client for <b>Spotify Premium</b> and <b>YouTube Music</b> — crafted in refracting Liquid Glass with an Aesthetic Lyrics Studio, AI vocal separation, studio boost DSP, dual-deck Automix, and Voice &amp; Music Finder.
</p>

<p align="center">
  <a href="https://github.com/lullakhau/HexaGun/releases/latest"><img src="https://img.shields.io/github/v/release/lullakhau/HexaGun?label=release&color=7C5CFF" alt="Latest release"></a>
  <a href="https://github.com/lullakhau/HexaGun/actions/workflows/build.yml"><img src="https://img.shields.io/github/actions/workflow/status/lullakhau/HexaGun/build.yml?branch=master&label=build" alt="Build status"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84" alt="Android 8.0 or later">
  <img src="https://img.shields.io/badge/Languages-13-00B4D8" alt="13 Languages">
  <a href="LICENSE"><img src="https://img.shields.io/github/license/lullakhau/HexaGun?color=F97316" alt="Licence"></a>
</p>

<p align="center">
  <a href="#download"><b>Download</b></a> ·
  <a href="#why-hexagun"><b>Highlights</b></a> ·
  <a href="#features"><b>All Features</b></a> ·
  <a href="#aesthetic-lyrics-studio"><b>Lyrics Studio</b></a> ·
  <a href="#credits--inspirations"><b>Credits</b></a> ·
  <a href="#faq"><b>FAQ</b></a> ·
  <a href="docs/DEVELOPMENT.md"><b>Building</b></a>
</p>

---

## Why HexaGun?

- **One stunning player for both Spotify &amp; YouTube Music** — switch seamlessly without changing your habits.
- **Refracting Liquid Glass UI** — iOS-inspired glass tabs, sheets, players, search bar, and home screen widgets with tunable blur, frost, refraction, tint, and pure OLED black mode.
- **26-Template Aesthetic Lyrics Studio + Always-On Display** — turn any song into a living poster, StandBy dock, spinning vinyl, letterbox cinema screen, comet trail, or custom-background showcase.
- **Punchy Studio Audio** — shared **Bass Boost + Volume Boost DSP** (up to +14 dB punchy 95 Hz shelf and true +15 dB gain with soft-knee limiting), 10-band EQ, AI vocal separation (karaoke &amp; a cappella), slowed + reverb, 8D audio, and Yuma dual-deck Smart Automix.
- **Voice &amp; Music Finder** — speak, play, sing, or hum straight from Search to find tracks fast.
- **Privacy &amp; ownership** — universal APK, persistent signing key for seamless updates, no ads, offline downloads, and local `.lrc` / tagged lyrics support.

---

## Download

Grab the latest build from [**GitHub Releases**](https://github.com/lullakhau/HexaGun/releases/latest) and install it on any **Android 8.0+** device.

- **Single universal APK** — includes both `arm64-v8a` and `armeabi-v7a` (with 64-bit Soloist support).
- **Persistent signing key** — updates install cleanly right over older HexaGun versions without uninstalling or losing settings.

<details>
<summary><b>Tip: Make a fresh install buttery smooth immediately</b></summary>

Android compiles ART profiles gradually after install. To optimize right away, open HexaGun once for a few seconds, then run:

```bash
adb shell cmd package compile -m speed-profile -f dev.lullakhau.hexagun
```

*(Running before first launch won't find any profile to compile.)*

</details>

---

## Features

### Dual Sources, One Unified App
- **Spotify Premium &amp; YouTube Music** — pick your source at first launch and switch anytime in Settings. Home, Search, Library, Lyrics, Effects, and Player work seamlessly on both.
- **Spotify**: uses your own account's playlists, library, liked songs, listening history, friend activity, song credits, and Connect devices (requires Premium). No developer key required — an optional personal Spotify Developer Client ID is supported as fallback.
- **YouTube Music**: full catalogue and music videos straight out of the box with no account required. Sign in with Google anytime to sync your library, playlists, albums, and followed artists.
- **Local Music**: browse and play audio files already stored on your device from the **Local files** shelf, complete with embedded or sidecar `.lrc` / enhanced LRC word-synced lyrics.

### Triple-Engine Playback &amp; Yuma Smart Automix
- **librespot** — fast, open-source Spotify playback on every phone.
- **Soloist (Experimental, 64-bit)** — Spotify's official playback engine with lossless FLAC, automix transitions, Spotify DJ with voice, Jams with friends, smart shuffle, and volume normalization. Switches back automatically to librespot if anything goes wrong.
- **Yuma Dual-Deck Smart Automix** — beat- and loudness-aware transitions, optional bass swap, configurable crossfade (0–20 s), and trailing silence skipping.
- **In-Place Music Videos &amp; PiP** — toggle between audio and official music video without losing your queue or playback position, with Picture-in-Picture and full-screen landscape playback.
- **Adaptive Playback** — automatically pauses when volume hits `0` and cleanly resumes when you press Volume Up — even from the lockscreen and inside Always-On Display (AOD).
- **Audio Quality Control** — live format &amp; bitrate badge (`FLAC`, `OGG`, `AAC`…) with quick switching and connection-aware adaptive quality.
- **Radio, Autoplay &amp; Sleep Timer** — instant track radio, endless similar-song autoplay, and a sleep timer (5–60 min or end of song) with gentle fade-out.

### Studio Audio Effects &amp; AI Vocal Separation
- **Shared Bass Boost &amp; Volume Boost DSP** — runs identically on Spotify/Soloist, YouTube Music, and Local Files. Upgraded 95 Hz punchy low-shelf (+14 dB max), true 1:1 +15 dB volume boost, parameter de-zippering, stereo-linked envelope limiter, and soft-knee saturation for loud, deep sound without crackling.
- **10-Band Equalizer** — customizable presets including Loudness, Bass, Vocal, and custom curves.
- **AI Vocal &amp; Stem Separation** — real-time **Karaoke** (remove vocals) and **A cappella** (isolate vocals) powered by on-device stem models, keeping the full Liquid Glass player layout intact.
- **Speed, Pitch, Reverb &amp; 8D Audio** — independent speed and pitch controls, one-tap presets like *Slowed + Reverb*, room reverb, and rotating 8D spatial panning.
- **Per-Output Lyrics Delay** — fine-tune Bluetooth headphone latency per connected audio output without affecting phone speakers.
- **Volume Normalization** — smooth listening from quiet rooms to noisy commutes.

### Voice &amp; Music Finder
- **Built right into Search** — launch from the mic button inside the search bar or the Search header.
- **Voice Mode** — animated radial pulse and live 5-bar RMS waveform transcript that searches HexaGun the moment you finish speaking.
- **Song Mode** — sing, play, or speak lyrics directly inside HexaGun, plus a one-tap launcher into Android's Google Music Search (`MUSIC_SEARCH`) when installed for melody/hum recognition.

---

## Aesthetic Lyrics Studio

Open **Aesthetic Lyrics** straight from the Lyrics tab to transform playback into a full-screen showcase or lockscreen Always-On Display (`showWhenLocked`) with OLED burn-in drift and translucent scrim dimming (never locks your system brightness slider!).

### 26 Built-In Templates (Curated Showcase Order)
Organized with the core `theaestheticslyrics` showcase first (**Ship**, **Visual**, **Fisheye**, **Lines**, **Code**, **Messages**, **Constellation**, **Slot**), followed by cinematic &amp; featured styles (**Stock**, **Cinema**, **Reflection**, **Notifications**, **Vinyl**, **Typewriter**), then atmospheric &amp; editorial templates (**Poster**, **Magazine**, **Focus Split**, **Glass Card**, **Kinetic**, **Transcript**, **Pulse Wave**, **Pulse Rings**, **Wave Ribbon**, **Prism**, **Cascades**, **Stardust**).

> **Tip:** `Code`, `Fisheye`, and `Messages` show a small dot in the style strip and a `Visual ⇄` badge in Studio Settings — tap the selected pill or bottom toggle to switch between **Stock** and **Visual** mode (inline tinted Fluent UI System Icons + colour emoji from a **1,936-word dictionary** covering emotions, nature, music, clothes, fashion, food, desserts, drinks, fruits, veggies, tech, and Hindi/Hinglish lyrics — zero random filler symbols).

<details>
<summary>View highlights table</summary>

| Template | Style | Template | Style |
| --- | --- | --- | --- |
| **Ship** | 3D drifting word wall | **Stock** | Main lyrics tab view &amp; animation |
| **Visual** | Large popping word + icon glyph (**1,936 words**) | **Cinema** | Letterbox subtitles, progress hairline + **Art / Canvas / Video switcher** |
| **Fisheye** | Curved convex AGSL glass lens + **Visual** word icons | **Reflection** | Live lyric over animated rippling water |
| **Lines** | Dynamic glowing karaoke sheet | **Notifications** | Frosted iOS-style spring banners |
| **Code** | Editor typing lyrics live + inline **Visual** icons | **Vinyl** | Spinning record &amp; glowing lyric |
| **Messages** | Chat bubbles, typing caret &amp; inline **Visual** icons | **Typewriter** | Minimal cinema typing |
| **Constellation** | Adaptive-speed comet racing between stars | **Poster** | Album art &amp; live lyric card |
| **Slot** | Spinning slot-machine reels | **Magazine** | Editorial poster &amp; serif quotes |
| **Focus Split** | Hero line + soft next preview | **Glass Card** | Floating frosted card with art badge |
| **Kinetic** | Editorial index &amp; alternating punch | **Transcript** | Monospace timestamped live roll |
| **Pulse Wave** | Live equalizer bars behind lyrics | **Pulse Rings** | Shockwave rings on every word |
| **Wave Ribbon** | Flowing sinusoidal light ribbons | **Prism** | Rotating crystal light shards |
| **Cascades** | Falling liquid light cascades | **Stardust** | Parallax bokeh nebula &amp; glow |

</details>

### Full Customization
- **Edge Glow Studio (`BG` Tab)** — full independent controls for screen edge glow (on/off toggle, intensity `10–250%`, spread/thickness `35–220%`, All Edges / Top &amp; Bottom / Sides, 8 color modes including `Match Theme`, plus lyric-synced pulse toggle &amp; strength). Works even in Pure Black / OLED mode!
- **12 Clock Styles &amp; Animations** — `Classic`, `Stacked`, `Minimal`, `Corner`, `Neon`, `Serif`, `Flip`, `Mono`, `Thin`, `Glass Pill`, `Matrix`, and `Dual Tone`, with Static / Breathe / Glide / Tick Pop animations, 12h/24h format, date, and seconds toggles.
- **Custom Background Studio (`BG` Tab)** — pick any image from your device with live blur, dim, opacity, scale, saturation, tint, Ken Burns motion, and vignette controls.
- **Cinema Media Switcher** — switch cleanly between Album Art, Canvas loop, and Music Video right inside the `Cinema` tab, with clean StandBy layout and mini progress hairline.
- **Active &amp; Glowing Lyric Colors** — 12 color presets (`Match Tab`, `White`, `Lyric`, `Accent`, `Rose`, `Sky`, `Mint`, `Gold`, `Violet`, `Crimson`, `Ice`, `Sunset`), plus **Color Sung &amp; Glowing Words Only** and optional sync back to the main Lyrics tab.
- **Instrumental Break Overlay** — smoothly fades lyrics out during long intros/vocal gaps to display glowing album artwork and a `♪ Instrumental` pill (without duplicating clock track info), with an on/off toggle in **Display**.
- **Typography, Layout &amp; Controls** — font overrides, Left / Center / Right alignment, main-tab lyric animation toggle across every template, landscape StandBy layout (with landscape AOD lock), bottom progress hairline, double-tap to seek, and optional controls hint.
- **Full Unicode &amp; Indic Script Support** — grapheme-cluster safe animation (`BreakIterator`) so Devanagari and complex scripts animate cleanly without broken characters.

---

### Synced Lyrics &amp; Share Card Studio
- **Multi-Provider Syllable &amp; Line Sync** — pulls the richest timing from Spotify/YouTube Music, **lrc.red** (Apple Music TTML), **Lyrica**, **LyricsPlus (KPoe v2)**, **Bru's Lyrics TTML**, **KuGou (KRC/LRC)**, and **LRCLIB**.
- **Translations &amp; Romanization** — inline translations into your language and Latin pronunciation (pinyin, romaji, romanized Korean, and more).
- **Dynamic &amp; Custom Lyrics Colors** — classic white, custom hue, or album-art-driven dynamic ink and glow.
- **Animated Share Card Studio** — long-press any line to build watermark-free animated word-by-word share cards with 8 designs, multi-line selection, peeking carousel, live aura backdrop, and direct sharing.

### Liquid Glass Home Screen Widgets
- **15+ handcrafted widget styles** — Bento, Card, Disc, Frame, Lyrics, Lyrics Card, Lyrics Mini, Minimal, Retro Pod, Tile, Vinyl, Vinyl Card, Vinyl Mini, Vinyl Sleeve, Vinyl Square, and Waveform.

### Library, Discovery, Offline &amp; More
- **Home, New &amp; Radio** — personalized shelves, latest releases &amp; charts, mood/genre stations, and similar playlists.
- **Full Library Control** — playlists, albums, artists, liked songs, create/rename/delete playlists, pin favorites, and swipe-to-remove search history.
- **Offline Downloads &amp; Caching** — download playlists, albums, or tracks from either source with deduplication, Wi-Fi-only toggle, automatic liked-song downloads, Spotify recent-cache playback, and strict Offline Mode.
- **Spotify Connect, Friends &amp; Credits** — control remote devices, transfer playback queue and position between two HexaGun phones, see friend activity, inspect performer/writer/producer credits, and sync listening history.
- **Android Auto** — browse playlists and recently played, voice search, like songs, and start radio right from your car display.
- **13 Languages** — English, Italiano, Español, Français, Deutsch, Português, Русский, Türkçe, हिन्दी, 한국어, 日本語, Tiếng Việt, and 简体中文 — selectable independently from system language.
- **Pure OLED Black Mode** — crisp zero-nits backgrounds that save battery on AMOLED screens.

---

## First Launch

1. Choose **Spotify** or **YouTube Music** (you can switch anytime in Settings).
2. **YouTube Music** plays immediately — Google sign-in is optional for your playlists and likes.
3. **Spotify** requires a Premium account — just sign in and play. An optional Developer Client ID can be added in Settings as a Web API backup.

---

## FAQ

<details>
<summary><b>HexaGun doesn't show up in Android Auto</b></summary>

Android Auto hides sideloaded apps by default. Open **Android Auto → Developer settings** and enable **Unknown sources**, then HexaGun appears automatically.
</details>

<details>
<summary><b>Can I use a free Spotify account?</b></summary>

No — free accounts can sign in, but Spotify restricts streaming to Premium accounts. **YouTube Music** works completely free with no account required.
</details>

<details>
<summary><b>Soloist isn't showing in Settings</b></summary>

Soloist requires a 64-bit (`arm64-v8a`) device. The universal APK includes 64-bit support automatically on compatible phones.
</details>

<details>
<summary><b>YouTube Music searches work, but tracks fail to play</b></summary>

YouTube rotates stream signatures periodically. Updating to the latest release on [GitHub Releases](https://github.com/lullakhau/HexaGun/releases/latest) usually resolves it right away.
</details>

<details>
<summary><b>How does Song Finder work for humming?</b></summary>

In **Song** mode, HexaGun listens via on-device speech recognition to match sung or spoken lyrics instantly, and includes a one-tap button to launch Android's **Google Music Search** (`MUSIC_SEARCH`) when available for melody and hum fingerprinting.
</details>

---

## Credits &amp; Inspirations

HexaGun stands on the shoulders of extraordinary open-source builders, designers, and communities. Huge gratitude to every project that inspired or contributed code, optics, algorithms, lyrics engines, and design craft:

| Project / Author | Contribution &amp; Inspiration |
| --- | --- |
| [**Lelonio / Square**](https://github.com/Lelonio/Square) | Core app foundation, playback architecture, librespot integration, and stem release hosting |
| [**Spikerko / Spicy Lyrics**](https://github.com/Spikerko/spicy-lyrics) | Animated syllable-synced lyrics renderer (`LyricsView.kt`, AGPL-3.0) |
| [**amarinne / Spicy EX**](https://github.com/amarinne/spicy-ex) | Lyric share card studio (`sharecard/`, AGPL-3.0) |
| [**Kyant0 / AndroidLiquidGlass &amp; Backdrop**](https://github.com/Kyant0/AndroidLiquidGlass) | Liquid Glass refraction optics, shaders, damped drag physics, and components (Apache-2.0) |
| [**sdegenaar / liquid_glass_widgets**](https://github.com/sdegenaar/liquid_glass_widgets) | Liquid glass sheets, search bar, chips, blend groups, and widget interaction patterns (MIT) |
| [**QWEA0 / Liquid-Glass-Android**](https://github.com/QWEA0/Liquid-Glass-Android) | Android Liquid Glass material &amp; rendering research (MIT) |
| [**whynotmake-it / flutter_liquid_glass**](https://github.com/whynotmake-it/flutter_liquid_glass) | Liquid glass visual inspiration |
| [**elyesmansour / compose-floating-tab-bar**](https://github.com/elyesmansour/compose-floating-tab-bar) | Floating bottom tab bar interaction &amp; layout inspiration |
| [**SFG5453 / Orchard**](https://github.com/SFG5453/Orchard) &amp; **BitChord** *(Kushagra Singh)* | Smart audio analysis &amp; vocal tracking (`VocalTracker.kt`, AGPL-3.0) |
| **ArchiveTune / Yuma** *(`moe.rukamori.archivetune`)* | Dual-deck Smart Automix planning, loudness matching, and beat-aligned transitions |
| **Fluidify / FluidEngine** | Design system tokens, Material Symbols Rounded icons (Apache-2.0), motion &amp; haptics |
| **Soloist** | Official Spotify playback engine integration (lossless FLAC, DJ, Jams, Connect) |
| **Lyricofy** | Multi-source lyrics providers &amp; parser ports (`lrc.red`, `Lyrica`, `LyricsPlus`, `KuGou`) |
| [**heysoybruno099 / Bru's Lyrics**](https://github.com/heysoybruno099/brus-lyrics) | Open TTML syllable-synced lyrics archive |
| [**cosmictaserdev-creator / Convx**](https://github.com/cosmictaserdev-creator/Convx) | Audio/UI inspiration |
| **theaestheticslyrics** | Creative spark behind HexaGun's original Aesthetic Lyrics Studio templates |
| **Deezer Spleeter** *(via sherpa-onnx)* &amp; **KUIELab MDX-Net** | On-device AI vocal and stem separation models (MIT) |
| **Phosphor Icons** &amp; **Inter / Inter Display** | Crisp iconography and typography throughout the interface |
| **LRCLIB**, **SponsorBlock** &amp; **Crowdin contributors** | Open lyrics database, segment community, and translations across 13 languages |

*(Not affiliated with, endorsed by, or connected to Spotify AB or Google LLC.)*

---

## Disclaimer

HexaGun is an unofficial, independent project. It is not affiliated with, endorsed by, or connected to Spotify or Google. Both services are accessed in ways they do not officially offer: it re-implements Spotify's protocol and accesses YouTube Music's private web client endpoints. Because of this, it cannot be published on the Play Store — **use it at your own risk**, with no warranty of any kind.

## Issues &amp; Building

- **Found a bug?** [Open an issue](https://github.com/lullakhau/HexaGun/issues/new/choose). If HexaGun crashed or froze, attach a diagnostic report from **Settings → About → Save a report**.
- **Want to build from source?** See [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) for prerequisites, build instructions, signing, and architecture notes.

## Licence

Licensed under **GPL-3.0-or-later**. See [LICENSE](LICENSE).

The animated lyrics view ([`LyricsView.kt`](app/src/main/java/dev/lelonio/square/ui/player/LyricsView.kt)) is ported from [Spicy Lyrics](https://github.com/Spikerko/spicy-lyrics) (AGPL-3.0), and the lyric share card studio ([`sharecard/`](app/src/main/java/dev/lelonio/square/ui/player/sharecard/)) is ported from [Spicy EX](https://github.com/amarinne/spicy-ex) (AGPL-3.0). Both remain under AGPL-3.0, combined with the rest of HexaGun as permitted under section 13 of both licences.
