<div align="center">

# 🎯 LootSiren CoC — Live Optical Loot Radar

**A 100% Fair-Play, Ban-Safe Android Gaming Utility for Clash of Clans**

[![Android CI/CD](https://img.shields.io/github/actions/workflow/status/jaytailor9395/CoC-Loot-Siren/build_apk.yml?style=for-the-badge&logo=github&label=APK%20Build)](https://github.com/jaytailor9395/CoC-Loot-Siren/actions)
[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-2ECC71?style=for-the-badge&logo=android)](https://github.com/jaytailor9395/CoC-Loot-Siren)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-F5B041?style=for-the-badge&logo=kotlin)](https://github.com/jaytailor9395/CoC-Loot-Siren)
[![OCR Engine](https://img.shields.io/badge/OCR-Google%20ML%20Kit-3498DB?style=for-the-badge&logo=google)](https://github.com/jaytailor9395/CoC-Loot-Siren)

*Never miss a million-loot dead base again. LootSiren CoC reads on-screen loot in real time using on-device optical character recognition and triggers multi-sensory siren, voice, and flashlight alerts.*

</div>

---

## 🛡️ 100% Fair-Play & Ban-Safe Guarantee

* **Zero Game File Modification:** Does not touch, patch, or inject code into Clash of Clans APKs or memory.
* **No Automated Taps or Bots:** Strictly a passive visual assistant — all attacks and base skips remain 100% manual.
* **On-Device Local Processing:** Screen frames are analyzed locally in RAM via Google ML Kit and immediately discarded. Zero screenshots or personal data are ever uploaded to external servers.

---

## ✨ Core & Pro Features

### 🎯 Live Optical Radar & Tactical HUD
* **Floating Landscape HUD Pill:** Stays visible over Clash of Clans in full-screen immersive mode with notch/cutout safety (`LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES`).
* **Resizable Visual Crop Box:** Drag and resize the neon-green scan box directly over Gold, Elixir, and Dark Elixir numbers to fit any screen resolution or aspect ratio.
* **Quick On-Screen Controls:** Adjust loot limits (`+1L / -1L`), pause/resume scanning, recalibrate the crop box, or silence alerts without leaving the game.
* **Quick Settings Control Center Tile:** Pull down the Android notification shade inside the game and tap **CoC Loot HUD** to toggle or restore the overlay instantly.

### 🚨 Multi-Sensory Jackpot Alerts
* **Built-in Siren Synthesizer & Custom MP3:** Choose between **Police Dual-Tone**, **Nuclear Pulse**, **System Alarm**, or pick any custom **MP3/Ringtone** from phone storage.
* **Text-to-Speech (TTS) Voice Announcer:** Speaks the exact Gold and Elixir amounts aloud so you don't even have to look at the screen while clouding.
* **Flashlight & Custom Vibration Patterns:** Blinks the camera LED torch and triggers tactile vibration pulses (Silent-mode bypass via `USAGE_ALARM`).
* **Headphone-Only Mode:** Routes alarms exclusively to wired or Bluetooth earphones when playing in quiet places.

### 🎮 Smart Modes & Presets
* **5 One-Tap Presets:** *Farming (8L+)*, *Mega Jackpot (12L+)*, *Dark Rush*, *Builder Base*, and *Clan Capital*.
* **AND / OR Trigger Logic:** Alert when all selected resources cross thresholds (`AND`) or when any single resource hits your target (`OR`).
* **Clanmate Preset Sharing:** Export and import target configurations using compact share codes (e.g., `COC#800000#800000#6000#25#0`).

### 📊 Session Analytics & Automation
* **Search Counter & Gold Spent Tracker:** Tracks bases scanned, jackpots found, and total search gold spent based on your Town Hall level (`TH8–TH17`).
* **Auto-Screenshot on Jackpot:** Automatically saves a clean JPEG snapshot of jackpot bases to `Pictures/CoCLootSiren`.
* **Battery & AFK Guards:** Automatically stops scanning if battery drops below 12% or after 5 minutes of inactivity.

### 🎨 Premium Gaming UI/UX & Remote Controls
* **Obsidian Dark & Clash Gold Theme:** Edge-to-edge Material 3 Compose interface with a **Floating Capsule Bottom Bar** (`Radar`, `Stats & Logs`, `Pro Settings`) and **Floating Overflow Popup Menu**.
* **Exclusive CoC Launcher & Full-Screen Lock:** Launches Clash of Clans directly (`com.supercell.clashofclans`) with full-screen capture enforcement.
* **Direct Permission Highlight:** Deep-links directly to `LootSiren CoC` inside Android Overlay and Usage Access settings.
* **Dual App Updater:** Supports both **In-App Direct APK Download & Install** and **Website Release Download**.
* **Tamper-Proof IST Maintenance Mode:** Server-synchronized maintenance lock (`Asia/Kolkata`) immune to device clock manipulation.

---

## 📥 How to Download & Install

1. Open the [**Releases**](https://github.com/jaytailor9395/CoC-Loot-Siren/releases) page or go to the [**Actions**](https://github.com/jaytailor9395/CoC-Loot-Siren/actions) tab and select the latest green **Build CoC Loot Siren APKs** workflow.
2. Under **Artifacts**, download **`CoC-Loot-Siren-Release`**.
3. Extract the `.zip` file and install **`app-release.apk`** on your Android device (Android 8.0+).

---

## 🚀 Quick Setup Guide

1. **Grant Permissions:** Complete the 3-step onboarding wizard (**Display Over Other Apps**, **Notifications**, and **App Usage Access**).
2. **OEM Background Fix (Xiaomi / Vivo / Oppo / Realme):** Open **Pro Settings → Open App Permissions** and enable *"Display pop-up windows while running in the background"*.
3. **Start Radar:** Set your minimum Gold, Elixir, and Dark Elixir targets and tap **START LOOT & LAUNCH CLASH OF CLANS**.
4. **Calibrate Scan Box:** Enter Multiplayer battle search in CoC, tap the top **`🎯 RADAR ON`** pill → **Set Crop Box**, align the green box over the loot numbers, and tap **TAP SAVE**.

---

## 🏗️ Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin (JDK 17) |
| **UI Framework** | Jetpack Compose + Material 3 (Edge-to-Edge) |
| **OCR Engine** | Google ML Kit Text Recognition (`16.0.1`) |
| **Screen Capture** | Android `MediaProjection` + `ImageReader` |
| **Persistence** | Jetpack DataStore Preferences |
| **CI/CD Pipeline** | GitHub Actions Automated Debug & Signed Release APK Builder |

---

## 👨‍💻 Developer & Disclaimer

* **Developed By:** Jay Tailor (`Android App Developer`)
* **Repository:** [github.com/jaytailor9395/CoC-Loot-Siren](https://github.com/jaytailor9395/CoC-Loot-Siren)

> *Disclaimer: LootSiren CoC is an independent fan-made utility tool and is not affiliated with, endorsed, sponsored, or specifically approved by Supercell.*
