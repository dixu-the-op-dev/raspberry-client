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

**Raspberry Client** is an ultra-lightweight, zero-bloat native Android launcher and non-root floating HUD overlay for **Minecraft: Bedrock Edition (MCPE)** — engineered specifically for **low-RAM budget devices (3 GB RAM / tight storage)**.

Inspired by clean iOS 27 Liquid Glass craft alongside the crisp minimal ergonomics of Flarial & Blueberry clients, Raspberry Client pairs serene dark obsidian surfaces with `#E11D62` raspberry magenta accents, tabular numerals, and hairline specular rims — with **zero** third-party tracking SDKs, **zero** backend API keys, and **zero** placeholder buttons.

---

## ✨ Features

- **Liquid Glass Three-Screen UI**
  - **Home** — Frosted top status pill with geometric raspberry emblem, auto-detected MCPE version via `PackageManager`, graphics preset badge, module count, last-launched timestamp, and a single primary **Launch Minecraft** button.
  - **Modules** — Live search bar, grouped inset translucent switches (`#E11D62` active), and per-module bottom sheet editor for `position`, `scale`, and `opacity` (persisted immediately via DataStore).
  - **Settings** — Graphics preset selector (`Ultra-Lite`, `Balanced`, `Sharp`), **RAM Saver Mode** toggle, live overlay permission indicator, validated package name editor, overlay opacity slider (`20%–100%`), theme control (`Dark`, `Light`, `System`), JSON backup export/import, and reset defaults confirmation sheet.
- **Ultra-Lightweight Non-Root Floating HUD (`HudOverlayService`)**
  - Built purely with native Android `WindowManager` views (`FrameLayout` / `LinearLayout` / `TextView`) — **no Compose runtime inside the overlay service**, keeping background RAM minimal.
  - Touch-passthrough (`FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCHABLE`) so gameplay input goes straight to Minecraft with zero lag.
  - Foreground service notification with a direct **Stop HUD** action button (`specialUse` type on Android 14+).
- **Starter Modules Included**
  1. **FPS Counter** (`enabled`) — Live device refresh / frame estimate pill.
  2. **Session Timer** (`enabled`) — Elapsed playtime stopwatch (`MM:SS` / `H:MM:SS`).
  3. **Keystrokes Config** — Compact `WASD` visual overlay indicator.
  4. **Crosshair Dot** — Minimal center dot overlay (touch-passthrough).
  5. **Low-RAM Boost** (`enabled`) — Trims launcher cache, disables decorative translucency/animations, and triggers `System.gc()` before launching MCPE.
- **Strict JSON Backup Export & Import**
  - Uses Android's **Storage Access Framework (SAF)** (`CreateDocument` / `OpenDocument`).
  - Validates schema version, package name regex, file size cap (64 KB), and clamps every numeric value to safe bounds with clear inline error messages on invalid JSON.

---

## 🎨 Design System

| Token | Dark Mode (Default) | Light Mode | RAM Saver Mode |
| --- | --- | --- | --- |
| Background | `#0B0D12` | `#F2F4F8` | Solid `#0B0D12` |
| Inset Card Surface | `#181C26` @ 78% | `#FFFFFF` | Solid `#151821` |
| Primary Accent | `#E11D62` | `#E11D62` | `#E11D62` |
| Specular Rim Border | `rgba(255,255,255,0.12)` | `rgba(15,23,42,0.10)` | `1.dp` crisp hairline |
| Primary Text | `#F8FAFC` | `#0F172A` | `#F8FAFC` |
| Secondary Text | `#A6B0C0` | `#526071` | `#A6B0C0` |
| Animations | Spring transitions | Spring transitions | Disabled (`snap()`) |

---

## 📥 Installation

1. Download the latest APK from the **[Releases](https://github.com/dixu-the-op-dev/raspberry-client/releases/latest)** tab.
2. Install on your Android device (Android 8.0 / API 26+):
   ```bash
   adb install -r raspberry-client-v1.0.0-release.apk
   ```
   *(Or open the downloaded `.apk` directly on your phone and allow installs from your browser/file manager.)*
3. Open **Raspberry Client** → **Settings** → **Overlay Permission** → enable **Display over other apps** to use the floating HUD.
4. Tap **Launch Minecraft** (or **Test Floating HUD** to preview the overlay directly).

---

## 🔐 Permissions

| Permission | Why it's needed |
| --- | --- |
| `SYSTEM_ALERT_WINDOW` | Draws the non-root passive floating HUD pills over Minecraft. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keeps the lightweight HUD service alive while Minecraft is open, with a persistent notification and **Stop HUD** button. |
| `POST_NOTIFICATIONS` | Shows the controllable foreground notification on Android 13+. |
| `<queries> com.mojang.minecraftpe` | Scoped Android 11+ package visibility to auto-detect MCPE without requesting broad `QUERY_ALL_PACKAGES`. |

---

## 🏗️ Architecture

```
app/src/main/java/com/raspberry/client/
├── MainActivity.kt                  # Compose Navigation, SAF contracts & toast banner
├── RaspberryApp.kt                  # Application singleton holding LauncherRepository
├── data/
│   ├── Models.kt                    # @Serializable state models & starter modules
│   ├── BackupValidator.kt           # Strict JSON backup serializer, sanitizer & validator
│   └── LauncherRepository.kt        # DataStore<Preferences> persistence
├── overlay/
│   └── HudOverlayService.kt         # Lightweight native WindowManager foreground service
├── ui/
│   ├── LauncherViewModel.kt         # StateFlow hub bridging UI, DataStore & service
│   ├── theme/Theme.kt               # Liquid Glass Dark/Light palette & RAM Saver tokens
│   ├── components/
│   │   └── LiquidGlassComponents.kt # Glass cards, Raspberry vector emblem, iOS switch, pill tab bar
│   └── screens/
│       ├── HomeScreen.kt            # Launcher card, status pill & Launch action
│       ├── ModulesScreen.kt         # Searchable modules list & bottom sheet editor
│       └── SettingsScreen.kt        # Grouped inset preferences, SAF backup & reset sheet
└── util/
    └── PackageUtils.kt              # MCPE detection, overlay intent, cache trim & formatting
```

---

## 🧪 Build & Test from Source

Requires **JDK 17+** and **Android SDK 35**.

```bash
# Run unit tests (JSON backup validation, clamping & package regex)
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build minified & shrunk release APK
./gradlew assembleRelease
```

---

## 📄 License

Distributed under the [MIT License](LICENSE).

> *Disclaimer: Raspberry Client is an unofficial companion launcher/HUD utility and is not affiliated with, endorsed by, or sponsored by Mojang AB or Microsoft.*
