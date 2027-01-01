# Luma 1.8.1 - Release notes

**Date:** 1 January 2027 - **Package:** `com.floatingisland.app` - **versionCode:** 19 - **versionName:** 1.8.1
**File:** [`luma-1.8.1.apk`](luma-1.8.1.apk) (1,923,459 bytes - ~1.92 MB) - **Signature:** Luma distribution key (self-signed, RSA 4096)
**Requirements:** Android 8.0+ (API 26) - **targetSdk:** 35 (Android 15)

Luma **1.8.1** is a performance, battery and polish update on top of 1.8.0: decorative animations now refresh at a reduced rate, the Demo wallpaper and cards do far less work per frame, background polling was replaced by event-driven sources, and the Tailscale widget shows a loading transition while it connects or disconnects. All 1.8.0 features and existing settings/data are preserved.

---

## What's new in 1.8.1

### Performance and smoother frames
- **Reduced refresh only for slow decorative animations:** the Demo wallpaper blobs (30 fps), charging hills (20 fps), charging ring shimmer, recording pulses, waveform, wave slider, equalizer, search cursor, lock shimmer and pill pulse/shimmer now update at 20-30 fps instead of every display frame. Morphing, expansion, gestures and entrance effects keep full refresh.
- **Demo wallpaper split into layers:** the base gradient, film grain and vignette are static layers that are no longer redrawn every frame; only the drifting glows/orbits follow the animation phase. The wallpaper and the Demo simulated ticker pause when the app is not in the foreground.
- **Less per-frame work in cards:** `ChargingCard` caches its paths, brushes, colours and radii; `ChargingRing` caches its contour geometry and reuses segment/highlight paths. The Demo ticker no longer sends payload updates for off-scene items.
- **Event-driven media and background cleanup:**
  - The media session source no longer polls every 500 ms: it listens for active-session and playback/metadata callbacks, with a 1-second progress ticker only while media is playing and the screen is interactive.
  - The Idle clock updates on the minute boundary and is skipped while the island is hidden or the screen is locked.
  - Tailscale's periodic safety refresh is relaxed from 2.5 s to 15 s (network callbacks remain the primary path).
  - Open-Meteo only refreshes while the weather feature is enabled, at a relaxed 60-minute cadence (10 minutes after an error).
  - Each overlay session cancels its own coroutine scope on stop (no leaked collectors on reconnect); accessibility window events are debounced; repeated diagnostic logs were reduced.
- **Baseline Profile refreshed** to 278 class rules covering all current features.

### Tailscale loading transition
- When you tap **Connect** or **Disconnect** in the Tailscale card, the widget now plays a **loading transition** until the VPN confirms the new state:
  - a rotating loading ring around the padlock/icon, the status line and primary button switch to **Connecting… / Disconnecting…**, and the action is disabled while the transition is in progress (repeated taps are ignored).
  - the compact pill shows the ring and label and widens slightly to fit; the camera-hole pill shows the ring on the icon and right wing; stack summaries and Live reflect the transition too.
  - while connecting, Tailscale keeps its connected priority and never yields to the Idle pill mid-transition.
  - the transition resolves as soon as the real VPN state changes; a 15-second timeout reverts to the real state if Tailscale does not answer.
- New strings are localized in **ES / EN / FR / PT**.

### Compatibility
- Version bump to **1.8.1 (versionCode 19)**; settings, pill customizations, overlay state and all 1.8.0 features (onboarding, notification rules, recovery, free pill order, simultaneous Idle widgets and social notifications for 10 networks) are preserved.
- Release signing key is unchanged, so 1.8.1 installs over 1.8.0 and earlier release-signed installs without uninstalling.

---

## Tests and quality
- **289 unit tests passing** (90 `island-core` + 199 `:app`), including new tests for the Tailscale transition policy, priority/pill-order rules and compact pill width.
- **108 golden screenshots** verified on the API 34 emulator (6 new golden states for Tailscale connecting/disconnecting in pill, camera-hole pill and card; existing goldens unchanged).
- **Emulator measurements saved** in `docs/measurements/` (`perf_emulator_after.*` and `battery_emulator_after.*`; `screen_off_idle` and `charging` report 0 s CPU in the emulator protocol).
- Release APK verified with `apksigner` (APK Signature Scheme v2) and `zipalign`; release installed and launched on the API 34 emulator (`versionName=1.8.1`, `versionCode=19`).
- Final FPS/battery validation on physical hardware (Nothing A065) is recommended and tracked separately; the update does not force 120 Hz.

---

## Contents of `releases/`

| File | What it is |
|---|---|
| `luma-1.8.1.apk` | Signed release APK, R8-minified and zipaligned. Ready to install and used by the in-app updater. |
| `luma-1.8.1-mapping.txt.gz` | Compressed R8 mapping for this version (to deobfuscate crash traces). |
| `SHA256SUMS.txt` | SHA-256 hashes of the APK and mapping. |
| `RELEASE_NOTES.md` | This document (used as the body of the GitHub release). |

**APK SHA-256:**

```
17bae34d961880865e521c6513d0953d352a7c324d2ec8fd737079b12320421b  luma-1.8.1.apk
```

**Mapping SHA-256:**

```
baaf637a4b114452b30c6bf0b991bdd018accf67b2e77e3709f1e8cf48d857e0  luma-1.8.1-mapping.txt.gz
```

**Signing certificate fingerprint (SHA-256):**

```
78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25
```

The key and its credentials live in `signing/` (`luma-release.jks` + `keystore.properties`) so the APK can be rebuilt with the same signature. It is a personal **self-signed distribution key** (not issued by a CA): Android accepts it for sideloading, but publishing on Google Play in the future would require a proper upload key. See `signing/README.md`.

---

## Installation

### From the phone
1. Copy `luma-1.8.1.apk` to the phone (or download it from the repository / GitHub release).
2. Open the file with the file manager and allow "Install unknown apps" for that app when asked.
3. Open **Luma**; 1.8.1 updates over 1.8.0 keeping your settings and onboarding state.

### Via ADB
```powershell
adb install -r releases\luma-1.8.1.apk
adb shell am start -n com.floatingisland.app/.MainActivity
```

> **Important if you came from a debug APK:** this APK is signed with Luma's release key, not the debug key. Android cannot update over an installation with a different signature (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). Uninstall the previous version first (app settings are lost) and install this APK. From then on, upcoming releases signed with the same key will install on top without issues.

### Permissions used by Luma
- **Accessibility:** draw the island above the status bar, the lock screen and fullscreen apps (recommended engine). Alternative: "Draw over other apps" (system overlay).
- **Notification access:** message/social pills (WhatsApp, Telegram, Signal, Discord, X, Instagram, Threads, Facebook, TikTok, LinkedIn, Reddit, Pinterest, Bluesky, Mastodon), calls, weather, Tailscale.
- **Notifications:** persistent notification of the foreground overlay service and test notifications.
- **Location (optional):** GPS/network weather fallback. Without it Luma uses the coarse IP lookup and displays the corresponding notice.
- **Phone** (`READ_PHONE_STATE`, `ANSWER_PHONE_CALLS`, `READ_CALL_LOG`): phone call pill/card. Optional; the app works without granting it (phone calls will not appear).
- **Internet** (`INTERNET`): Open-Meteo weather fallback and GitHub release checks/downloads.
- **Install unknown apps** (`REQUEST_INSTALL_PACKAGES`): to install an update APK; Android asks to enable it in "Allow from this source" the first time.

---

## Reproduce this release

```powershell
# Requirements: JDK 17 + Android SDK Platform 35
.\gradlew.bat :island-core:test :app:testDebugUnitTest :app:assembleRelease
# -> app\build\outputs\apk\release\app-release.apk  (signed with signing/luma-release.jks)
```

Signing configuration is read from `signing/keystore.properties`; if that file does not exist, the build produces an unsigned release APK (`app-release-unsigned.apk`).

---

## License

Luma is distributed under the **MIT License** plus the **Commons Clause License Condition v1.0** (source-available, not OSI open source). You may use, modify and share the code for personal, educational or internal purposes; **selling** the Software or products/services substantially derived from its functionality is not permitted. Only the author (Amaru221) may sell it or grant commercial licenses. Full terms: [`LICENSE`](https://github.com/Amaru221/Luma/blob/main/LICENSE). Releases published before this license was added remain under the terms they were distributed with.
