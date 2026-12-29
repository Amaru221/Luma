<div align="center">
  <img src="docs/readme/banner.png" alt="Luma — Your dynamic island on any app" width="100%" />

  <h3>A dynamic, alive and touchable island for any Android device.</h3>

  <p>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC98?style=for-the-badge&logo=android&logoColor=white">
    <img alt="Kotlin 2.0" src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white">
    <img alt="Jetpack Compose · Material 3" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white">
  </p>
  <p>
    <img alt="236 unit tests" src="https://img.shields.io/badge/tests-236%20passing-2EA043?style=flat-square">
    <img alt="98 goldens" src="https://img.shields.io/badge/goldens-98-2EA043?style=flat-square">
    <img alt="Release APK 1.7 MB" src="https://img.shields.io/badge/release%20APK-1.7%20MB-7C5CFF?style=flat-square">
    <img alt="Consumption ≈ 0.10 %/h" src="https://img.shields.io/badge/consumption-≈%200.10%20%25%2Fh-7C5CFF?style=flat-square">
  </p>
</div>

<p align="center">
  <b>English</b> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.pt.md">Português</a>
</p>

**Luma** turns your phone's camera cutout into a **dynamic island**: a black capsule that floats above any app and morphs into live cards for music, charging, flashlight, notifications, calls, weather or VPN. It is not a static demo: it reads the real state of the phone, reacts to your touches and gets out of the way when you do not need it.

Built with **Kotlin + Jetpack Compose**, with a pure core (no Android) for the state machine and spring physics, a renderer shared by the demo and the real overlay, and a lab to inspect the morphing frame by frame.

> **Brand note:** in round 31 the app was renamed from *Floating Island* to **Luma** (new name, aurora adaptive icon, monochrome layer and redesigned status icon). The `applicationId` `com.floatingisland.app` and internal names are kept to avoid breaking updates.

<p align="center">
  <img src="docs/readme/icon.png" width="96" alt="Luma icon" />
</p>

---

## 📥 Download · Release 1.7.0

| File | What it is |
|---|---|
| **[`releases/luma-1.7.0.apk`](releases/luma-1.7.0.apk)** | **Signed** release APK (R8 + shrinkResources, 1,857,527 B ~ 1.86 MB), ready to install on Android 8.0+. Includes a **per-pill customization panel** with faithful live preview, **Signal and Discord** messages/calls, contact **name/photo** pills, **Open-Meteo** weather fallback with IP/GPS notices, and a **night weather landscape** with crescent moon. |
| [`releases/RELEASE_NOTES.md`](releases/RELEASE_NOTES.md) | Release notes in English for this version only (highlights, install, permissions, signature and how to reproduce it). It is also the body of the GitHub release. |
| [`releases/SHA256SUMS.txt`](releases/SHA256SUMS.txt) | SHA-256 of the APK and compressed R8 mapping (`luma-1.7.0-mapping.txt.gz`). |
| [`signing/`](signing/README.md) | Self-signed distribution key (`luma-release.jks` + `keystore.properties`) to rebuild the release with the same signature. |

APK SHA-256: `060d2d60008eedf21e16b4943d4d8833b8d2700f7468a9f0c8b358f7afc8c353`.

**In-app updates:** in Home → **About version**, Luma checks the latest release on [GitHub Releases](https://github.com/Amaru221/Luma/releases) and downloads and installs it in one tap (with the “Install unknown apps” permission). To publish a new version: bump `versionCode`/`versionName`, build `.\gradlew.bat :app:assembleRelease`, copy the APK to `releases/luma-X.Y.Z.apk` and create the GitHub release with tag `vX.Y.Z` and that APK as asset (`gh release create vX.Y.Z releases/luma-X.Y.Z.apk --notes-file releases/RELEASE_NOTES.md`). Replace `RELEASE_NOTES.md` with **English notes for that version only** — do not carry over previous versions. Signing certificate (SHA-256): `78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25`.

```powershell
adb install -r releases\luma-1.7.0.apk
```

> **Coming from a debug APK?** The release is signed with Luma's key, not the debug key: Android will not update over a different signature (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). Uninstall the previous version first (its settings are lost) and install this APK; future releases with the same key will install on top.

---

## ✨ What makes Luma special

- **One island, two twin renderers.** The same `IslandStage` is used in the demo, the Lab and the real overlay: what you see on screen is exactly what will float over your apps.
- **Real accessibility overlay.** Draws **above the status bar**, the lock screen and fullscreen apps; touches outside the island pass through to the app below.
- **Two fixed-bounds windows.** A compact one around the hole and a fullscreen one for cards, alerts and morphing. Neither changes size or position: no more Android 16 shake.
- **Alerts that do not interrupt.** Alerts are visible but **not touchable**; only the open card captures touches. The island hides itself with the notification shade or when the status bar disappears (games, fullscreen video).
- **Real integrations.** Notifications with inline reply, **music and video media** (YouTube, Flow…), flashlight, volume, battery, phone calls, **WhatsApp** and **Telegram** (messages with their **brand logo by default** in the pill, card and alert, plus VoIP calls), Tailscale, weather and system status alerts.
- **Icons your way, pill by pill.** Tap the icon bubble (with pencil) on each Home row to choose the glyph and color of **that** pill or alert and, when it has a tick, its right-hand tick (8 icons: check, sparkle, star, heart, bolt, bell, double check and thumbs up; 5 frames: circle, rounded square, square, diamond or none; 15 colors + Auto). All **29 icons** for pills, alerts and cards remain available; Demo/Lab ones live in Settings → Icons → “Other icons”.
- **Two capsule finishes.** **Normal** (classic black) or **Liquid Glass** (translucent glass with colored caustics, liquid sheen and luminous rim), with live preview and instant switching.
- **Adjustable camera hole.** Red guide with white ring over the real pill while you move the width and height sliders; height grows the capsule (up to 38 dp) and the ↑ ↓ ← → arrows move the island in 2 dp steps, always with **Reset**.
- **Fast and light.** R8 release APK of **~1.7 MB**; cold start of **273.7 ms** with Baseline Profile on a Nothing A065; **≈ 0.10 %/h** battery measured in real use.

---

## 📸 Screenshots

### Pills

<p align="center">
  <img src="docs/readme/pills.png" width="620" alt="Luma pills: music, charging, notification, controls, clock and download" />
</p>

<p align="center"><sub>Left, with the camera hole integrated; right, equivalent capsule. Music, charging with green ring, grouped notification, quick controls, clock with battery and transfer.</sub></p>

### Cards

<p align="center">
  <img src="docs/readme/cards.jpg" width="860" alt="Luma cards: music, weather, controls, notification, timer, barcode, notes, navigation, transfer and Tailscale" />
</p>

### Messages and calls

<p align="center">
  <img src="docs/readme/telegram.jpg" width="860" alt="Luma with Telegram: message pill, inline reply card and incoming call" />
</p>

### On the phone

| Home | Settings in Spanish | Overlay on launcher | Lock screen |
|:---:|:---:|:---:|:---:|
| <img src="docs/readme/home.jpg" width="190" alt="Luma Home" /> | <img src="docs/readme/settings.jpg" width="190" alt="Settings sheet in Spanish" /> | <img src="docs/readme/overlay.jpg" width="190" alt="Location pulse over the launcher" /> | <img src="docs/readme/lock.jpg" width="190" alt="Lock alert with padlock and tick" /> |

### Icons your way

<p align="center">
  <img src="docs/screenshots/188_emulator_home_inline_icons.png" width="300" alt="Home switch rows with icon bubble and pencil to edit each pill" />
  <img src="docs/screenshots/189_emulator_inline_icon_editor.png" width="300" alt="Pill icon and tick editor opened from its Home row" />
  <img src="docs/screenshots/192_emulator_tick_editor.png" width="300" alt="Right-hand tick editor with alert preview" />
</p>

<p align="center"><sub>Per-pill icons: each Home row has its own bubble with pencil (left); tapping it opens that pill's editor with its glyphs, color and right-hand tick (center); rows with an alert but no icon of their own open the tick editor (right).</sub></p>

### Tailscale card

<p align="center">
  <img src="docs/readme/tailscale.png" width="860" alt="Tailscale card: 160 dp before and 100 dp now, connected and disconnected" />
</p>

<p align="center"><sub>From 160 dp to 100 dp: compact header with a one-line status, no “On/Off” chip and slimmer actions. With the VPN disconnected, Tailscale Off waits in the queue without covering Idle, but can be viewed by swiping the pill sideways between active pills.</sub></p>

### Entrance animations

<p align="center">
  <img src="docs/readme/effects.jpg" width="100%" alt="Eight entrance animations: none, sparks, radar, wave, halo, pixels, Vice City and halftone" />
</p>

<details>
<summary><b>System status alerts (22 screenshots)</b></summary>
<br/>

<p align="center">
  <img src="docs/readme/alerts.png" width="720" alt="Status alerts: lock, Wi-Fi, headphones, Bluetooth, airplane mode, Do Not Disturb, location, USB and more" />
</p>
</details>

More than 200 screenshots of the process (emulator and Nothing A065) in [`docs/screenshots/`](docs/screenshots).

---

## 🧩 Features

| Area | What it includes |
|---|---|
| **Capsule and cards** | Compact capsule with camera hole + **14 cards**: Music, Charging, Flashlight, Notification, Recording, Timer, Quick controls, Volume, Transfer, Barcode, Notes, Navigation, App search and Idle (clock + weather). Card stack with promotable mini-cards, horizontal swipe to cycle pills and drag gestures on seek/brightness. |
| **Charging** | Luminous green ring that starts top-center, sweeps right and closes at 100 %; the charging pill stays while the phone is plugged in and lets music, notifications and the volume HUD pass above. **Fully charged** and **low battery** alerts. |
| **Notifications** | Real `NotificationListenerService`: grouping by app, long text, direct actions, real dismissal and **inline reply** with `RemoteInput` (`ReplyActivity`). Compact pulses with only the sender. Per-category switches in Home. |
| **WhatsApp and Telegram** | WhatsApp / Business and Telegram / X / Plus messages with their own color identity and inline reply. Voice and video **VoIP calls** via `Notification.CallStyle`: pill with the **app logo** (WhatsApp / Telegram) instead of “WA” / “TG”, card and real Answer / Decline / Hang up / Mute actions. |
| **Phone calls** | Dedicated pill and card with `TelephonyCallback`; Answer, Decline, Hang up and Mute; coexists with VoIP calls. |
| **Music, video and volume** | `MediaSessionManager`: title, artist, real artwork, play/pause, previous/next and seek on the `MediaController`; `MediaSessionPolicy` also recognizes **videos** (YouTube, Flow…): `BUFFERING` or metadata-less sessions, with a media-key fallback if the app ignores transport. Real system volume with `AudioManager`, mute/unmute, physical key sync and **HUD** in the overlay. |
| **WhatsApp and Telegram by default** | Messages show the **WhatsApp / Telegram logo** in the capsule (with and without hole), the card and the compact pulse, instead of the sender's initial; color and glyph still respect the “Message” icon customization. |
| **Liquid Glass** | Optional style (**Normal / Liquid Glass**) with live preview: light neutral iPhone/Astro-style glass drawn in Compose (alpha ~0.3–0.44, milky sheen, droplets, crisp white rim with halo, double refraction and bottom light); applied to pill, alerts, stacked pills and **all 16 cards** (translucent ~34 % backgrounds + glass frame) and stored in DataStore (`pill_style`). No native window blur to avoid locking the lock screen (introduced in withdrawn 1.3.4 and fixed in 1.3.5). |
| **Flashlight, battery and clock** | Real flashlight with `CameraManager` (level brightness if the HAL supports it; Nothing A065 reports fixed brightness). Battery, charging and Idle with time, weather and battery. |
| **System status** | Icon + animated tick alerts for lock/unlock (padlock closes on lock and opens with the reverse animation on unlock, also over the lock screen), Wi-Fi, headphones, Bluetooth, airplane mode, Do Not Disturb, location, USB, hotspot, NFC, battery saver, silent/vibrate and mobile data. In Home, **individual switches** (same style as all other switches, with each alert's icon) to choose which ones to show, with “Clear all / Mark all”, stored in DataStore. |
| **Tailscale, weather and quick controls** | Pill with animated padlock and **100 dp minimalist card** (one-line “VPN connected / disconnected” status, Connect / Disconnect and discreet “Open app” chip). **With the VPN disconnected it does not cover the Idle pill**, but remains an active pill: **swipe sideways to see it** (or promote it from the stack) and connect it; when the queue empties Idle returns. Real weather from the phone's weather app (temperature, condition, feels like, H/L, UV, wind, humidity). Quick controls with Internet panel, Bluetooth, DND and flashlight. |
| **Home, Demo, Lab and Live** | Home (Spanish for now; i18n ES/EN/FR/PT planned) with overlay status, permissions and persisted switches (DataStore) grouped by nature: Charging and battery, Island and rest, Messaging, Calls and notifications, Music/flashlight/volume, Network and weather, Lock and screen. Interactive Demo with 14 toggles; Lab with 0→1 scrub, stiffness, damping, slow-mo, HUD and replay; Live with each source's state and end-to-end tests. |
| **Settings** | Material 3 sheet: **camera hole first**; opening the sheet pins the **real pill** at the top over the status bar with the hole highlighted in **red and a white ring**, adjusted live with width/height sliders (height grows the capsule up to 38 dp); **↑ ↓ ← → arrows** under the sliders move the island in 2 dp steps (window, camera hole and live preview move together) with **Reset**; expanded cards always stay centered on screen; own dialog that does not dismiss on scroll; appearance (Material You or 6 palettes), animation, auto-collapse, haptics, overlay, entrance effects, **Reset values** button with confirmation and more. |
| **Customizable icons** | **Per-pill editing from Home:** each row's icon bubble (with pencil) opens that pill or alert's editor (glyphs and color) and its **individual right-hand tick** (each pill stores its own tick glyph, frame and color): 8 icons (check, sparkle, star, heart, bolt, bell, double check and thumbs up), 5 frames (circle, rounded square, square, diamond and none) and 15 colors + Auto. **29 icons** with 2–6 glyphs and their own color; animated preview and reset per icon or all. Settings → Icons only keeps **Other icons (Demo/Lab)** (ticks are no longer edited globally). All option selectors (ticks, icons, colors, styles, effects, palettes) use a horizontal **`ChoiceCarousel`**; everything is stored with DataStore. |
| **Entrance and visual polish** | 8 entrance animations (None, renewed **Sparks, Radar and Wave**, Halo, Pixels, Vice City and Halftone) with **live preview** above the chips, customizable `AnimatedTick`, `AnimatedPadlock`, `WaveSlider`, charging ring, full-bleed cards around the hole and **pill unfolding from the center (the camera) to the sides** when the notification shade closes. |

> The UI, system texts and alerts are currently in **Spanish**; full **ES/EN/FR/PT** localization is the next milestone. Some reference captures and Lab sample content keep English texts.

---

## 🏗️ Architecture

```mermaid
flowchart TB
    subgraph sources["Real sources"]
        direction TB
        N["Notifications<br/>ListenerService · actions · RemoteInput"]
        M["MediaSession · Volume · Flashlight · Battery"]
        S["System status<br/>Wi-Fi · BT · DND · VPN · weather"]
        C["Calls<br/>Phone · WhatsApp · Telegram"]
    end

    subgraph core["island-core · pure Kotlin/JVM"]
        R["IslandReducer<br/>Hidden · Compact · Expanded · Alert · Dismissing"]
        T["IslandDimens + IslandMotionTokens<br/>geometry and springs"]
        R --> T
    end

    subgraph app[":app · Android + Compose"]
        CO["IslandCoordinator<br/>actor · single writer"]
        ST["StateFlow of IslandState"]
        STAGE["IslandStage<br/>same renderer in Demo and Overlay"]
        DEMO["Home · Demo · Lab · Live"]
        OV["IslandOverlaySession<br/>Tight + Fullscreen windows"]
        CO --> ST --> STAGE
        STAGE --> DEMO
        STAGE --> OV
    end

    sources --> CO
    CO -- "reduce(state, intent)" --> R
    T --> STAGE
    OV --> WM["WindowManager<br/>Accessibility / System overlay"]
```

- **`island-core`** knows nothing about Android: model (`IslandItem`, `IslandAlert`, priorities), state machine (`IslandState`, `IslandIntent`, `IslandReducer`) and motion/geometry tokens. Tested as pure Kotlin/JVM.
- **`IslandCoordinator`** is the single writer of state: receives events through a `Channel`, reduces, schedules hold/auto-collapse timers and exposes `StateFlow<IslandState>`.
- **`IslandStage`** draws the capsule, alerts and cards with a `StageController` that animates from state; demo and overlay share the exact same renderer.
- **`IslandOverlaySession`** maps that state to two `WindowManager` windows with fixed bounds and decides which window is touchable at any moment.

### The overlay in detail

| Piece | How it works |
|---|---|
| **Engine** | `Auto` uses `IslandAccessibilityService` (`TYPE_ACCESSIBILITY_OVERLAY`) when enabled, because it is the only one Android allows above the status bar and lock screen. There is also the `System overlay` engine (`TYPE_APPLICATION_OVERLAY`, requires “Draw over other apps”). |
| **Two windows** | `Tight` (compact, around the hole) and `main` (fullscreen, for cards, alerts and morphing). Neither changes size or position; hand-off is synchronized with `OnDrawListener` so there are no empty frames or jumps. |
| **`main` modes** | `Hidden`, `Passthrough` (visible but `FLAG_NOT_TOUCHABLE`) and `Touchable` (only with an expanded card). Alerts are always `Passthrough`: visible, but touches reach the app below. |
| **Shade and immersive** | `SystemUiRules` classifies system windows: if the shade covers ≥ 35 % of the screen or the status bar disappears, the island hides; when they close or the bar returns, it reappears. |
| **Configuration and rotation** | The session anchors to the real cutout, supports orientation changes and repositions windows. |
| **Privacy** | The accessibility service only uses window events to know what is in front (shade, immersive apps); it never reads or stores screen text. Touches outside the island do not go through Luma. |

> After installing a new version it may be necessary to **disable and re-enable** the accessibility service so Android binds it again. `uiautomator dump` also reconnects the service and may cause transient `addView` errors; disabling/re-enabling recovers it.

---

## 🚀 Build and run

**Requirements:** JDK 17, Android SDK Platform 35 and an emulator or device running Android 8.0+ (API 26). The project uses Gradle 8.11.1 (wrapper included), AGP 8.7.3 and Kotlin 2.0.21. No Hilt, no networking framework: only Compose, DataStore and ProfileInstaller.

```bash
git clone https://github.com/Amaru221/Luma.git
cd Luma

# JVM tests (70 core + 166 app = 236)
./gradlew :island-core:test :app:testDebugUnitTest

# Debug APK
./gradlew :app:assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk  (~21 MB)

# R8-minified and SIGNED release APK (key in signing/luma-release.jks; see signing/README.md)
./gradlew :app:assembleRelease
# → app/build/outputs/apk/release/app-release.apk  (~1.86 MB, signed and installable)
# (if signing/keystore.properties is missing, the build produces an unsigned app-release-unsigned.apk)

# Non-debuggable release-like build for performance measurements
./gradlew :app:assembleBenchmark
# → app/build/outputs/apk/benchmark/app-benchmark.apk
```

On Windows use `.\gradlew.bat` with the same arguments. Install and open:

```powershell
# packaged (signed) release or freshly built debug APK
adb install -r releases\luma-1.7.0.apk
# adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.floatingisland.app/.MainActivity
```

### Enable the overlay

In the app: **Home → Activate floating island** (opens Settings → Accessibility if needed). To do it via ADB:

```powershell
adb shell settings put secure enabled_accessibility_services com.floatingisland.app/com.floatingisland.app.overlay.IslandAccessibilityService
adb shell settings put secure accessibility_enabled 1
adb shell cmd notification allow_listener com.floatingisland.app/com.floatingisland.app.events.IslandNotificationListenerService
adb shell pm grant com.floatingisland.app android.permission.POST_NOTIFICATIONS
adb shell appops set com.floatingisland.app SYSTEM_ALERT_WINDOW allow
```

The **Live** tab lets you post test notifications (inline reply, WhatsApp, Telegram with voice/video, weather, media…) and watch each source's state in real time.

### Tests, goldens and performance

```powershell
# Verify the 98 goldens on an emulator/device
$env:ANDROID_SERIAL = "emulator-5554"
.\gradlew.bat :app:connectedDebugAndroidTest

# Re-record goldens (instrumentation is launched manually to pull them out)
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb install -r app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk
adb shell am instrument -w -e recordGoldens true com.floatingisland.app.test/androidx.test.runner.AndroidJUnitRunner
adb pull /sdcard/Android/data/com.floatingisland.app/files/goldens/. app\src\androidTest\assets\goldens\

# Class Baseline Profile (regenerate if sources change) and measurements
python tools\generate_baseline_profile.py
python tools\perf_suite.py
.\gradlew.bat :benchmark:connectedBenchmarkAndroidTest
```

---

## 📊 Performance, quality and battery

| Metric | Result | Where |
|---|---|---|
| Unit tests | **236 passing** (70 `island-core` + 166 `:app`) | `./gradlew :island-core:test :app:testDebugUnitTest` |
| Golden screenshots | **98** Compose reference captures | `app/src/androidTest/assets/goldens/` |
| Cold start · Nothing A065 (Android 16) | **273.7 ms** with Baseline Profile vs 311.2 ms without (**−12.1 %**) | [`macrobenchmark_phone.md`](docs/measurements/macrobenchmark_phone.md) |
| Animation with real touches · Nothing A065 | 1,153 frames, **0.35 % janky**, 0 missed vsyncs, **89.8 Hz** | [`perf_phone.md`](docs/measurements/perf_phone.md) |
| Startup and frames · API 34 emulator (no GPU) | 1,354 ms startup; comparable baseline across rounds | [`perf_emulator.md`](docs/measurements/perf_emulator.md) |
| Consumption · Nothing A065 | **≈ 0.10 %/h** average (≈ 2.4 %/day): 0.15 %/h screen on, 0.04 %/h idle; CPU only | `workflow_state.md` (R30) |
| APK size | debug **~18–21 MB** · signed R8 release **1.86 MB** (`releases/luma-1.7.0.apk`) · benchmark **1.63 MB** | `releases/` · `app/build/outputs/apk/` |

The **Baseline Profile** (93 class rules) is packaged in `assets/dexopt/baseline.prof` with `profileinstaller`. The `:benchmark` module uses official Macrobenchmark (`StartupTimingMetric` and `FrameTimingMetric`). Honest performance reading: with real touches the app holds 90 Hz with almost no jank; the UiAutomator + Perfetto scenario reports positive overrun and does not sustain 120 fps (the continuous cost is concentrated in the fullscreen animated wallpaper and the Lab waveform, tracked as N18).

---

## 📁 Repository structure

```text
Luma/
├── island-core/                  # pure Kotlin/JVM + tests
│   └── src/main/kotlin/com/floatingisland/core/
│       ├── model/                # IslandItem, IslandAlert, priorities
│       ├── machine/              # IslandState, IslandIntent, IslandReducer
│       └── motion/               # IslandDimens, IslandMotionTokens
├── app/                          # Android + Jetpack Compose + Material 3
│   └── src/main/java/com/floatingisland/app/
│       ├── data/                 # IslandSettings, SettingsRepository (DataStore), IconCustomization
│       ├── events/               # notifications, media, calls, WhatsApp/Telegram, weather, Tailscale…
│       ├── island/               # IslandCoordinator
│       ├── overlay/              # IslandOverlaySession, AccessibilityService, SystemUiRules, OverlayState
│       └── ui/
│           ├── brand/            # LumaMark
│           ├── home/             # HomeScreen
│           ├── island/           # IslandStage, pills, cards, stack, animations, IconStyle
│           ├── demo/             # DemoDock, DemoScreen, GlassControls, AuroraWallpaper
│           ├── settings/         # IslandSettingsSheet, IconCustomizationDialog, update dialogs
│           └── reply/            # ReplyActivity (RemoteInput)
├── benchmark/                    # Macrobenchmark (Startup + FrameTiming)
├── docs/
│   ├── readme/                   # Curated assets for this README
│   ├── MOTION_SPEC.md            # states, transitions, tokens, gestures and overlay
│   ├── ITERATION_LOG.md          # refinement loop round log
│   ├── screenshots/              # 200+ emulator and phone captures
│   └── measurements/             # profiles, transitions and performance results
├── tools/                        # performance analyzers and baseline profile
├── workflow_state.md             # live project state and contract per round
└── README.md
```

---

## 📚 Documentation

- [`README.es.md`](README.es.md) · [`README.fr.md`](README.fr.md) · [`README.pt.md`](README.pt.md) — this README in Spanish, French and Portuguese.
- [`docs/MOTION_SPEC.md`](docs/MOTION_SPEC.md) — states, curves, geometry and gestures specification.
- [`docs/ITERATION_LOG.md`](docs/ITERATION_LOG.md) — what changed in each round and why.
- [`workflow_state.md`](workflow_state.md) — detailed state, decisions, verifications and technical debt.
- [`docs/measurements/`](docs/measurements) — startup, frames, transitions and consumption.
- [`docs/screenshots/`](docs/screenshots) — visual evidence from emulator and Nothing A065.

### Roadmap

1. **Update experience:** redesigned update dialog with structured release notes and post-update “what's new” modal.
2. **Documentation:** English README by default with Spanish, French and Portuguese versions; English release notes per version.
3. **Internationalization:** full ES / EN / FR / PT app localization with automatic system language detection and English fallback.
4. **UX audit follow-ups:** Tailscale swipe/clock access, honest Idle without demo weather, priorities and volume HUD coherence, Home/Settings polish.
5. **N6 — Guided permissions onboarding:** checklist with real state and first-run flow.
6. **N18 — Demo at 60/90/120 fps:** optimize the continuous cost of the wallpaper and waveform.
7. **N19 — Method-level Baseline Profile:** run `BaselineProfileRule` in an environment that allows it.

---

## 🙌 Credits

- Original code, brand design and icons from this repository; interface icons are **Material Symbols** via `material-icons-extended`.
- Architecture and behavior inspiration: **SmartIsland** by Animesh Gupta (ideas only: priorities, collapse physics and overlay approach; no code copied).
- Visual language and feature inspiration: **Material Capsules: Island-Style** by Pryshedko Apps.
- Typography: system font family (Roboto / Material 3).

---

## 📄 License

Luma is **source-available**, not OSI-approved open source. The code is licensed under the **MIT License** together with the **Commons Clause License Condition v1.0**:

- You may view, use, copy, modify and share the code for personal, educational or internal purposes under the terms of MIT.
- **You may not sell** the Software, nor offer a product or service whose value derives entirely or substantially from Luma's functionality (resale, paid hosting/SaaS, or paid consulting/support around the Software). Only the author (Amaru221) may sell it or grant commercial licenses.
- Full terms: [`LICENSE`](LICENSE).

<p align="center"><sub>Made with love, lots of springs and a Nothing Phone as a guinea pig.</sub></p>
