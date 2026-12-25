<p align="center">
  <img src="public/app-icon.png" alt="AMOLED Voice Studio" width="140" height="140" />
</p>

<h1 align="center">AMOLED Voice Studio 3.0 🎙️</h1>

<p align="center">
  <strong>Pure <code>#000000</code> AMOLED voice-note recorder &amp; 2-person DM studio for Android</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/version-3.0-blueviolet?style=for-the-badge" alt="Version" />
  <img src="https://img.shields.io/badge/Android-API%2024%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Kotlin-Compose%20M3-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Offline--First-Room%20%2B%20DataStore-0095F6?style=for-the-badge" alt="Offline First" />
  <img src="https://img.shields.io/badge/Made%20by-IMATO-E1306C?style=for-the-badge&logo=instagram&logoColor=white" alt="Made by IMATO" />
</p>

<p align="center">
  <img src="public/readme-banner.jpg" alt="AMOLED Voice Studio Banner" width="100%" />
</p>

---

## ✨ What is AMOLED Voice Studio?

**AMOLED Voice Studio** is an offline-first native Android studio crafted for recording ultra-clean **9:16 screen overlays** on pure `#000000` black — ready for Luma Key transparency in video editors with smooth 60fps waveform animation and Liquid Glass controls.

Unlike basic voice recorders, it gives you a complete creator studio right on your phone:
- A **2-Person DM Simulator** with customizable names, usernames, avatars, story rings, timestamps, and automatic `Seen` receipts
- A **Solo Cover Mode** for minimal centered voice-note pills
- **Real Media3 Audio Playback** with tap/drag waveform scrubbing, pitch-preserving speed (`1x` / `1.5x` / `2x`), live mic recording, and audio file import
- **Any-Format Gallery Photos** rendered in their natural aspect ratio (portrait, landscape, square, screenshots, PNG, WebP, GIF, and more)
- **Full Emoji Reactions** with a quick bar, 160+ categorized emojis, and full system emoji keyboard support
- **No Login · No Ads · No API Keys** — everything stays saved privately on your device

---

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│                   AMOLED VOICE STUDIO 3.0                           │
├─────────────────────────────────────────────────────────────────────┤
│                                                                     │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐              │
│  │  2-Person    │  │  Solo Cover  │  │ Clean Record │              │
│  │ DM Simulator │  │     Mode     │  │     Mode     │              │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘              │
│         │                 │                 │                       │
│         └─────────────────┼─────────────────┘                       │
│                           │                                         │
│                   ┌───────▼────────┐                                │
│                   │  StudioScreen  │ ── Bottom Control Bar          │
│                   │  + Overlays    │ ── Splash / Tutorial / Creator │
│                   └───────┬────────┘                                │
│                           │                                         │
│                   ┌───────▼────────┐                                │
│                   │ StudioViewModel│ ── StateFlow + Coroutines      │
│                   └───────┬────────┘                                │
│                           │                                         │
│       ┌───────────────────┼───────────────────┐                     │
│       │                   │                   │                     │
│  ┌────▼────────┐   ┌──────▼───────┐   ┌───────▼────────┐           │
│  │   Audio     │   │    Data &    │   │    Creator     │           │
│  │   Engine    │   │ Persistence  │   │  Profile Sync  │           │
│  │  (Media3)   │   │(Room + Prefs)│   │  (@imato_san)  │           │
│  └─────────────┘   └──────────────┘   └────────────────┘           │
│                                                                     │
└─────────────────────────────────────────────────────────────────────┘
```

---

## 🧩 Core Modules

### Audio Engine
| Module | File | Description |
|--------|------|-------------|
| **Playback Engine** | `audio/AudioPlaybackEngine.kt` | Single-active Media3 `ExoPlayer` with 60fps progress polling, scrubbing, pitch-preserving speed (`1x` / `1.5x` / `2x`), and play-once-reset |
| **Recorder Engine** | `audio/AudioRecorderEngine.kt` | Live microphone recording to `.m4a` with real-time amplitude waveform preview |
| **Demo Generator** | `audio/DemoAudioGenerator.kt` | Click-free synthesized `0:20` mono 16-bit WAV chord pad with smoothstep crossfades |
| **Waveform Utils** | `audio/WaveformUtils.kt` | Dynamic `12–34` bar layout, 3-tap smoothing, normalization, and peak extraction for WAV / MP3 / M4A / OGG |

### Data & Persistence
| Layer | File | Storage | Purpose |
|-------|------|---------|---------|
| **Room Database** | `data/StudioDatabase.kt` | SQLite (`v1`) | Stores DM messages, voice notes, photos, reactions, and speaker profiles |
| **Preferences** | `data/StudioPreferences.kt` | DataStore | Saves pill width, borders, colors, timer mode, speed, solo clip, tutorial flag, and creator cache |
| **Repository** | `data/StudioRepository.kt` | `filesDir/*` | Seeds starter DM chat and copies audio, avatars, and chat photos into private app storage |
| **Creator Sync** | `data/CreatorProfileFetcher.kt` | `filesDir/avatars/` | Refreshes public `@imato_san` profile metadata when online with graceful offline fallback |

### UI Components & Overlays
| Module | File | Description |
|--------|------|-------------|
| **Voice Note Pill** | `ui/components/VoiceNotePill.kt` | Locked 3-column zero-jump pill with `clipRect` playhead sweep, scrubbing, and speed badge |
| **Bottom Control Bar** | `ui/components/BottomDock.kt` | Instagram-style AMOLED capsule integrating Camera, `Message…`, Mic, Gallery, Sticker, and `+` |
| **Message Bubbles** | `ui/components/MessageBubbles.kt` | Text, voice note, timestamp, and natural-aspect photo bubbles with tucked reaction pills & `Seen` |
| **DM Header** | `ui/components/DmHeader.kt` | Pure `#000000` header with Liquid Glass buttons, story ring avatar, name, and handle |
| **Liquid Glass** | `ui/components/LiquidGlass.kt` | Reusable frosted glass surfaces, buttons, and press spring feedback |
| **Startup Splash** | `ui/components/StartupSplashOverlay.kt` | Animated logo squircle, ripple ring, waveform pulse, and `made by IMATO` credit |
| **Tutorial Overlay** | `ui/components/TutorialOverlay.kt` + `TutorialSteps.kt` | One-time animated 4-step guide (replayable anytime from Style) |
| **Creator Showcase** | `ui/components/CreatorShowcaseOverlay.kt` + `CreatorShowcaseVisuals.kt` | Cosmic aurora showcase for `@imato_san` with orbiting comets, gradient ring, particle burst, and Instagram follow link |

### Modal Sheets
| Sheet | File | Purpose |
|-------|------|---------|
| **Style (`+`)** | `ui/sheets/StyleSheet.kt` | Canvas mode (DM / Solo), quick presets, pill width, edge width/color, fill color, AMOLED bubbles, timer mode, **Clean Record Mode**, and **Watch Tutorial** |
| **Chat (Sticker)** | `ui/sheets/ChatSheet.kt` | Centered timestamps, speaker names, usernames, 4 avatar presets, gallery avatar upload, story ring, and bubble avatar toggles |
| **Audio (Mic)** | `ui/sheets/AudioSheet.kt` | **Person 1 / Person 2** selector, live mic recorder, audio file import, `0:20` demo clip, and playback speed |
| **Send Photo (Gallery)** | `ui/sheets/SendPhotoSheet.kt` | **Person 1 / Person 2** sender picker with avatar preview + zero-permission Android Photo Picker |
| **Emoji Reactions** | `ui/sheets/EmojiReactionSheet.kt` | Quick 8-emoji bar, 160+ categorized emojis, remove button, and custom system keyboard emoji input |
| **Message Options** | `ui/sheets/MessageOptionsDialog.kt` | Long-press menu to react, edit text, move up/down, or delete |

---

## 🎛️ Bottom Bar Controls

| Icon | Action |
|------|--------|
| **Blue Camera** | Opens the animated **@imato_san** creator showcase with direct Instagram follow button |
| **`Message…`** | Reveals **Send as Person 1 / Person 2** while typing (auto-hides when the keyboard closes) |
| **Mic** | Opens **Audio** studio with **Person 1 / Person 2** selector |
| **Gallery** | Opens **Send Photo** to choose **Person 1 / Person 2** and send any image format/ratio |
| **Sticker** | Opens **Chat** editor for timestamps, profiles, avatars, and bubble display options |
| **`+`** | Opens **Style** editor (plus **Clean Record Mode** and **Watch Tutorial**) |

---

## 🔒 Privacy & Permissions

- **Offline-First Storage** — All chats, audio clips, photos, and settings live solely inside app-private device storage.
- **Zero-Permission Media Selection** — Uses Android's `PickVisualMedia` photo picker and `OpenDocument` SAF picker (no broad storage permissions).
- **`RECORD_AUDIO`** — Optional runtime permission, requested only when you tap **Start Recording**.
- **`INTERNET`** — Used only to refresh the public `@imato_san` profile inside the Camera showcase when online (works seamlessly offline with fallback artwork).

---

## ⚡ Quick Start & Build

### Prerequisites
- **Android Studio** (or JDK 17+)
- Android **API 24+** device or emulator
- No API keys or Firebase setup required

### Clone & Build

```bash
# Clone the repository
git clone https://github.com/SudoIMATO/AMOLED-Voice-Studio.git
cd AMOLED-Voice-Studio

# Build the debug APK
./gradlew assembleDebug
```

The APK will be generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### Download APK from GitHub
Push a release or export the APK from AI Studio (**Settings** menu), then upload it under **Releases → Create a new release** on GitHub so anyone can download it directly.

---

## 📁 Project Structure

```
AMOLED-Voice-Studio/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/
│       │   ├── MainActivity.kt
│       │   ├── audio/          # Playback, recorder, demo WAV, waveform utils
│       │   ├── data/           # Room DB, DataStore prefs, repository, creator sync
│       │   ├── model/          # Models, enums, presets, format helpers
│       │   └── ui/
│       │       ├── StudioScreen.kt
│       │       ├── StudioViewModel.kt
│       │       ├── components/ # VoiceNotePill, BottomDock, Splash, Tutorial, Creator Showcase
│       │       ├── sheets/     # Style, Chat, Audio, SendPhoto, Reactions, Options
│       │       └── theme/      # AMOLED colors, typography, Material 3 theme
│       └── res/                # Launcher icon, strings, themes
├── public/
│   ├── app-icon.png            # README app icon
│   └── readme-banner.jpg       # README hero banner
├── gradle/
│   └── libs.versions.toml
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

---

## 🧠 How Playback & Recording Flow

```mermaid
sequenceDiagram
    participant User
    participant UI as StudioScreen
    participant VM as StudioViewModel
    participant Audio as Media3 / Recorder
    participant DB as Room + DataStore

    User->>UI: Tap Play / Scrub / Speed on VoiceNotePill
    UI->>VM: togglePlayPause / scrub / cycleSpeed
    VM->>Audio: Control single-active ExoPlayer (60fps polling)
    Audio-->>UI: Smooth position, progress & waveform fill

    User->>UI: Send Message / Photo / Voice Note
    UI->>VM: Selected speaker (Person 1 or Person 2)
    VM->>DB: Copy media to filesDir + insert Room entity
    DB-->>UI: Live Flow update renders bubble immediately
```

---

## 🔧 Tech Stack

| Layer | Technology |
|-------|-----------|
| **Language** | Kotlin |
| **UI Framework** | Jetpack Compose + Material 3 |
| **Audio Engine** | AndroidX Media3 (`ExoPlayer`) + `MediaRecorder` |
| **Local Database** | Room (with KSP) |
| **Preferences** | DataStore Preferences |
| **Image Loading** | Coil Compose |
| **Design System** | Pure `#000000` AMOLED + Liquid Glass UI |

---

<p align="center">
  Built with 💜 by <a href="https://www.instagram.com/imato_san/"><strong>IMATO (@imato_san)</strong></a>
</p>
