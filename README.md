# AMOLED Voice Studio

Pure `#000000` AMOLED voice-note recorder and 2-person DM simulator for Android, built for crisp screen-recorded audio overlays with Luma Key transparency, smooth 60fps waveforms, and Liquid Glass controls.

**Version:** `3.0` (`versionCode 3`)  
**Creator:** [IMATO (@imato_san)](https://www.instagram.com/imato_san/)

---

## Features

- **2-Person DM Simulator** — Craft realistic dark-mode conversations with editable speaker names, usernames, avatars, story rings, timestamps, and automatic `Seen` receipts.
- **Solo Cover Mode** — Center a single voice-note pill on a pure `#000000` canvas for minimal audio clips and overlays.
- **Interactive Voice Notes** — Smooth animated waveform playback powered by Media3 (`ExoPlayer`), tap/drag scrubbing, pitch-preserving speed cycling (`1x`, `1.5x`, `2x`), live microphone recording, audio file import (`.mp3`, `.wav`, `.m4a`, `.ogg`), and a built-in `0:20` demo clip.
- **Any-Format Gallery Photos** — Send photos in their natural aspect ratio (portrait, landscape, square, screenshots, PNG, WebP, GIF, and more) with a **Person 1 / Person 2** sender picker and avatar preview.
- **Full Emoji Reactions** — Tap any message, photo, or voice note to react with a quick bar, 160+ categorized emojis, or any emoji from your system keyboard. Long-press messages to edit, reorder, or delete.
- **Bottom Control Bar** — Authentic minimal DM capsule:
  - **Camera** — Opens the animated **@imato_san** creator showcase with direct Instagram follow link.
  - **Message…** — Reveals the **Send as Person 1 / Person 2** selector while typing (auto-hides when the keyboard closes).
  - **Mic** — Opens the Audio studio with a **Person 1 / Person 2** selector.
  - **Gallery** — Opens **Send Photo** to choose **Person 1 / Person 2** before selecting an image.
  - **Sticker** — Opens the Chat appearance editor (timestamps, profiles, avatars, story ring, bubble avatars).
  - **`+`** — Opens Style customization (pill width, border width/color, interior fill, AMOLED bubbles, timer mode, **Clean Record Mode**, and **Watch Tutorial**).
- **Clean Record Mode** — Hides all editing UI for clean screen recordings; the exit pill fades out after 2 seconds and returns whenever you tap the screen.
- **Offline-First Storage** — Messages, speaker profiles, audio clips, photos, and preferences are stored locally on device using Room and DataStore Preferences. No account or login required.

---

## Requirements & Permissions

- **Android:** API 24+ (Android 7.0 or newer)
- **Permissions:**
  - `RECORD_AUDIO` — Optional runtime permission, requested only when using the live microphone recorder.
  - `INTERNET` — Used only to refresh the creator's public Instagram showcase profile when online (works offline with cached/fallback artwork).
- **Media Selection:** Uses the zero-permission Android Photo Picker (`PickVisualMedia`) and Storage Access Framework (`OpenDocument`).

---

## Build Locally

No API keys or Firebase configuration are required.

```bash
git clone https://github.com/SudoIMATO/AMOLED-Voice-Studio.git
cd AMOLED-Voice-Studio
./gradlew assembleDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## Tech Stack

- **Kotlin** & **Jetpack Compose** (Material 3)
- **Media3 (`ExoPlayer`)** for smooth voice-note playback
- **Room** (with KSP) & **DataStore Preferences** for local persistence
- **Coil** for image and avatar loading

---

## Credits

Made by **IMATO** — follow [@imato_san](https://www.instagram.com/imato_san/) on Instagram.
