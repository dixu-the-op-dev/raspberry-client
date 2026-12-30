<p align="center">
  <img src="assets/banner.svg" alt="Raspberry Client Banner" width="100%" />
</p>

<p align="center">
  <a href="https://github.com/dixu-the-op-dev/raspberry-client/releases/latest">
    <img src="https://img.shields.io/badge/Download-Latest%20APK-E11D62?style=for-the-badge&logo=android&logoColor=white" alt="Download Latest APK" />
  </a>
  <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Min%20SDK-26%20(Android%208.0)-34D399?style=for-the-badge" alt="Min SDK 26" />
  <img src="https://img.shields.io/badge/License-MIT-A6B0C0?style=for-the-badge" alt="MIT License" />
</p>

---

**Raspberry Client** is an ultra-lightweight, zero-bloat native Android companion launcher and non-root floating HUD overlay for **Minecraft: Bedrock Edition (MCPE)** — engineered specifically for **low-RAM budget devices (3 GB RAM / tight storage)**.

Inspired by clean iOS 27 Liquid Glass craft alongside minimal obsidian & `#E11D62` raspberry magenta accents, Raspberry Client runs cleanly without modifying game files, injecting into MCPE, or adding third-party SDK bloat.

---

## ✨ 12 Built-In Non-Root Modules

| # | Module | Default | What it does |
| --- | --- | --- | --- |
| 1 | **FPS Counter** | ON | Live overlay refresh / frame estimate pill (`Choreographer`) |
| 2 | **Session Timer** | ON | Live elapsed playtime stopwatch (`MM:SS` / `H:MM:SS`) |
| 3 | **RAM Monitor** | ON | Live available device RAM in MB (`ActivityManager.MemoryInfo`) |
| 4 | **Battery & Temp** | OFF | Live battery percentage & °C temperature |
| 5 | **System Clock** | OFF | Minimal local time (`HH:mm`) pill |
| 6 | **Network Status** | OFF | Live connection badge (`Wi-Fi` / `Cell` / `Offline`) |
| 7 | **Free Storage** | OFF | Remaining internal storage in GB (`StatFs`) for worlds & packs |
| 8 | **Crosshair Dot** | OFF | Minimal centered dot overlay (touch-passthrough) |
| 9 | **Crosshair Plus** | OFF | Crisp centered `+` reticle overlay (touch-passthrough) |
| 10 | **Keystrokes Visual** | OFF | Static compact `WASD` layout guide (no input capture) |
| 11 | **Keep Screen On** | OFF | Prevents screen dimming while the HUD overlay is active |
| 12 | **Low-RAM Boost** | ON | Trims launcher cache, disables animations, and triggers `System.gc()` before launch |

Plus in **Settings**:
- **Import Pack / World** — Opens `.mcpack`, `.mcaddon`, or `.mcworld` files directly in Minecraft via Android's Storage Access Framework (SAF).
- **Strict JSON Backup Export / Import** — Validates schema version, package name regex, file size cap (64 KB), and numeric bounds.
- **Graphics Preset** (`Ultra-Lite`, `Balanced`, `Sharp`), **RAM Saver Mode**, **Overlay Opacity**, **Theme** (`Dark`, `Light`, `System`), and **Reset Defaults**.

> **Non-Root Transparency:** Because Raspberry Client never injects into or modifies `com.mojang.minecraftpe`, features that require modifying Minecraft's internal rendering engine or input stream (such as camera FOV zoom, RenderDragon motion blur, live key-press capture, or internal game GPU FPS) are intentionally **not** claimed.

---

## 📥 Installation

1. Download `raspberry-client-v1.1.0-release.apk` from the **[Releases](https://github.com/dixu-the-op-dev/raspberry-client/releases/latest)** tab.
2. Install on your Android device (Android 8.0 / API 26+):
   ```bash
   adb install -r raspberry-client-v1.1.0-release.apk
   ```
3. Open **Raspberry Client** → **Settings** → **Overlay Permission** → enable **Display over other apps**.
4. Configure modules in **Modules** (tap any row to edit corner position, scale, and opacity), then tap **Launch Minecraft**!

---

## 🔐 Permissions

| Permission | Purpose |
| --- | --- |
| `SYSTEM_ALERT_WINDOW` | Draws passive, touch-passthrough HUD pills over Minecraft. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keeps the overlay alive with a persistent **Stop HUD** notification. |
| `POST_NOTIFICATIONS` | Shows the foreground service notification on Android 13+. |
| `ACCESS_NETWORK_STATE` | Powers the **Network Status** pill (`Wi-Fi` / `Cell` / `Offline`). |
| `<queries> com.mojang.minecraftpe` | Scoped Android 11+ visibility to detect MCPE without `QUERY_ALL_PACKAGES`. |

---

## 🧪 Build & Test

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew assembleRelease
```

---

## 📄 License

Distributed under the [MIT License](LICENSE).

> *Disclaimer: Raspberry Client is an unofficial companion launcher/HUD utility and is not affiliated with, endorsed by, or sponsored by Mojang AB or Microsoft.*
