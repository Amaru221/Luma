# Luma 1.8.3 - Release notes

**Date:** 1 January 2027 - **Package:** `com.floatingisland.app` - **versionCode:** 21 - **versionName:** 1.8.3
**File:** [`luma-1.8.3.apk`](luma-1.8.3.apk) (1,991,155 bytes - ~1.99 MB) - **Signature:** Luma distribution key (self-signed, RSA 4096)
**Requirements:** Android 8.0+ (API 26) - **targetSdk:** 35 (Android 15)

Luma **1.8.3** adds the long-press app drawer and fixes YouTube/video playback recognition, on top of every 1.8.2 improvement (reliable seeking, flashlight brightness levels), the 1.8.1 performance/battery optimizations and all previous features. Existing settings and data are preserved.

---

## What's new in 1.8.3

### Long-press app drawer
- **Hold the compact pill** to open a Material 3 drawer card with up to **8 user-picked shortcuts**. The previous active pill stays in the queue behind the card and returns when the drawer closes.
- **Responsive grid:** the layout balances itself to the number of shortcuts: 1-4 shortcuts in one centred row, 5-6 in 3 columns, 7-8 in 4 columns (last row centred). The card height is derived from the entry count so short lists stay compact.
- **Built-in tools:**
  - **Flashlight:** turns on the real torch and opens its control widget; it stays visible even if the automatic flashlight pill switch is off.
  - **Recorder:** real audio recording with `MediaRecorder` (AAC in MPEG-4, saved to app-private storage) with pause/resume and stop controls; the microphone permission (`RECORD_AUDIO`) is requested by the picker and Luma reports clearly when it is missing or recording cannot start.
  - **Stopwatch:** elapsed-time widget with pause/resume, reset and a compact stopwatch pill.
- **Installed apps:** the picker lists every launchable app with real icons (cached), search by name/package, a hard limit of 8 and live selection counter. Tapping an app shortcut launches it and closes the drawer.
- **Persistence and Home:** the selection is stored in DataStore (`app_drawer_entries`, default: the three built-in tools). Home has a new **App drawer** section with chips of the current shortcuts, a **Choose apps and tools** button and a microphone-permission shortcut when the recorder is selected. All new strings are localized in ES / EN / FR / PT.
- **Demo and overlay:** the Demo mirrors the drawer and its tool widgets; the real overlay resolves the selection on long press, launches apps with `PackageManager` and opens the corresponding widgets.

### YouTube and video playback recognition
- **Callbacks on every active session:** `MediaSessionSource` now registers `MediaController.Callback` on all active media sessions (keyed by `MediaSession.Token`) instead of only the selected one, and unregisters them when they disappear. Video apps such as YouTube can publish `STATE_PLAYING` after their session was already active in an unusable state (`STATE_NONE` / paused without metadata); the callback now wakes the refresh without polling.
- **Stable controller identity:** `setActiveController` compares by session token so pending seeks are not cleared and callbacks are not re-bound on every tick.

### Compatibility
- Version bump to **1.8.3 (versionCode 21)**; release signing key unchanged, so the APK installs over 1.8.2 and earlier release-signed installs without uninstalling and keeps all settings, customizations and overlay state.
- `RECORD_AUDIO` is optional and only needed for the recorder tool; all other features work without granting it.
- Existing persisted data remains compatible (new `app_drawer_entries` key defaults to the three tools).

---

## Tests and quality
- **301 unit tests passing** (95 `island-core` + 206 `:app`), including new `AppDrawerTest` and `AppDrawerSelectionTest` covering the 8-entry limit, responsive columns/heights, reducer closing behaviour and selection normalization.
- **108 golden screenshots + 2 WaveSlider gesture tests** verified on the API 34 emulator (3 instrumented tests OK).
- **Baseline Profile** regenerated to **290 class rules** (includes the new app drawer, picker, icons and recorder/stopwatch classes).
- Release APK verified with `apksigner` (APK Signature Scheme v2) and `zipalign`; installed and launched on the API 34 emulator (`versionName=1.8.3`, `versionCode=21`).
- Emulator validation covered the long-press drawer with 3 and 4 shortcuts (real Calendar icon), the stopwatch widget counting, the app picker with 4/8 and fixed footer, and the 108 goldens.
- Physical-hardware validation on Nothing A065 remains recommended for the accessibility overlay, real microphone recording, launching apps from the drawer and YouTube playback recognition.

---

## Contents of `releases/`

| File | What it is |
|---|---|
| `luma-1.8.3.apk` | Signed release APK, R8-minified and zipaligned. Ready to install and used by the in-app updater. |
| `luma-1.8.3-mapping.txt.gz` | Compressed R8 mapping for this version (to deobfuscate crash traces). |
| `SHA256SUMS.txt` | SHA-256 hashes of the APK and mapping. |
| `RELEASE_NOTES.md` | This document (used as the body of the GitHub release). |

**APK SHA-256:**

```
7bf3a4db79e5b255d691ddd2138a0012a219d5f0dc18ffe097c190bf3062ea0f  luma-1.8.3.apk
```

**Mapping SHA-256:**

```
cf7ed2c9f17d016924c68dffafe44f74d25d73da28c49c019d57c7e35cdb4abf  luma-1.8.3-mapping.txt.gz
```

**Signing certificate fingerprint (SHA-256):**

```
78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25
```

The key and its credentials live in `signing/` (`luma-release.jks` + `keystore.properties`) so the APK can be rebuilt with the same signature. It is a personal **self-signed distribution key** (not issued by a CA): Android accepts it for sideloading, but publishing on Google Play in the future would require a proper upload key. See `signing/README.md`.

---

## Installation

### From the phone
1. Copy `luma-1.8.3.apk` to the phone (or download it from the repository / GitHub release).
2. Open the file with the file manager and allow "Install unknown apps" for that app when asked.
3. Open **Luma**; 1.8.3 updates over 1.8.2 keeping your settings and onboarding state.

### Via ADB
```powershell
adb install -r releases\luma-1.8.3.apk
adb shell am start -n com.floatingisland.app/.MainActivity
```

> **Important if you came from a debug APK:** this APK is signed with Luma's release key, not the debug key. Android cannot update over an installation with a different signature (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). Uninstall the previous version first (app settings are lost) and install this APK. From then on, upcoming releases signed with the same key will install on top without issues.

### Permissions used by Luma
- **Accessibility:** draw the island above the status bar, the lock screen and fullscreen apps (recommended engine). Alternative: "Draw over other apps" (system overlay).
- **Notification access:** message/social pills (WhatsApp, Telegram, Signal, Discord, X, Instagram, Threads, Facebook, TikTok, LinkedIn, Reddit, Pinterest, Bluesky, Mastodon), calls, weather, Tailscale.
- **Notifications:** persistent notification of the foreground overlay service and test notifications.
- **Microphone (optional):** only for the Recorder tool in the app drawer; requested when selecting the tool and never used elsewhere.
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
