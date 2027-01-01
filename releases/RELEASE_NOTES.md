# Luma 1.8.2 - Release notes

**Date:** 1 January 2027 - **Package:** `com.floatingisland.app` - **versionCode:** 20 - **versionName:** 1.8.2
**File:** [`luma-1.8.2.apk`](luma-1.8.2.apk) (1,923,459 bytes - ~1.92 MB) - **Signature:** Luma distribution key (self-signed, RSA 4096)
**Requirements:** Android 8.0+ (API 26) - **targetSdk:** 35 (Android 15)

Luma **1.8.2** is a bug-fix update on top of 1.8.1: the playback progress bar now seeks reliably for video and paused playback, and flashlight brightness works better on phones whose flash HAL exposes torch strength levels. All 1.8.1 optimizations, the Tailscale loading transition and every 1.8.0 feature remain included, and existing settings/data are preserved.

---

## What's new in 1.8.2

### Playback progress bar and video seeking
- **Seek always reaches the player:** `MediaSessionSource` now calls `transportControls.seekTo` even when a video session omits `ACTION_SEEK_TO` from its advertised action mask.
- **Immediate visual feedback:** the card updates the active track position optimistically while the media source keeps a pending seek target, resolves it once the player reports a nearby position and reverts to the real playhead after a 1.4 s timeout if the player ignores the request.
- **Paused playback and position jumps:** `MediaChangeDetector` now emits seeks while paused and large position jumps even within the same second, so dragging the bar on a paused video updates the UI instead of snapping back.
- **One seek per drag:** the music/video slider previews the knob locally while dragging and commits a single seek on release, avoiding a flood of `seekTo` calls to the player. Brightness and volume sliders remain live while dragging.
- **Limitation:** if a media app does not publish duration in its `MediaMetadata` (`METADATA_KEY_DURATION`), Android exposes no total duration to map the bar to a target position.

### Flashlight brightness (flash lumens)
- **Better flash camera selection:** the torch source enumerates every camera with a flash and chooses the one advertising the highest `FLASH_INFO_STRENGTH_MAXIMUM_LEVEL` (preferring the rear camera on ties), instead of stopping at the first camera with a flash.
- **Capability detection:** if the HAL is not ready at early startup (maximum reported as 1), capabilities are retried up to twice every 1.5 s and refreshed when toggling/adjusting the torch.
- **Reliable brightness application:** the requested strength level is verified with `getTorchStrengthLevel`; if a HAL ignores the level when switching from off or rejects an update while on, the source retries with pre-activation (`setTorchMode(true)` + strength, or an internal off/on pulse with its transient off callback hidden for 400 ms so the island pill does not flicker). Unchanged mapped levels are deduplicated during slider drags.
- **Platform limit:** on phones whose flash HAL still reports a single strength level (`strengthMaximumLevel = 1`), Android's public API cannot dim the LED; the Flashlight card keeps the honest "Brightness fixed on this phone" note instead of a slider that would do nothing.

### Compatibility
- Version bump to **1.8.2 (versionCode 20)**; settings, customizations, overlay state and all 1.8.1 features (performance/battery optimizations, Tailscale loading transition) and 1.8.0 features are preserved.
- Release signing key is unchanged, so 1.8.2 installs over 1.8.1 and earlier release-signed installs without uninstalling.

---

## Tests and quality
- **293 unit tests passing** (90 `island-core` + 203 `:app`), including new tests for the Tailscale transition, media seek detection/policy, WaveSlider gesture commits and flashlight camera selection.
- **108 golden screenshots + 2 WaveSlider gesture tests** verified on the API 34 emulator (3 instrumented tests OK).
- **Baseline Profile** regenerated to **279 class rules** (includes the new TorchKit camera candidate).
- Release APK verified with `apksigner` (APK Signature Scheme v2) and `zipalign`; release installed and launched on the API 34 emulator (`versionName=1.8.2`, `versionCode=20`, onboarding visible).
- Physical-hardware validation of a real video app and real flashlight brightness on Nothing A065 remains recommended; emulator activity does not exercise the physical LED.

---

## Contents of `releases/`

| File | What it is |
|---|---|
| `luma-1.8.2.apk` | Signed release APK, R8-minified and zipaligned. Ready to install and used by the in-app updater. |
| `luma-1.8.2-mapping.txt.gz` | Compressed R8 mapping for this version (to deobfuscate crash traces). |
| `SHA256SUMS.txt` | SHA-256 hashes of the APK and mapping. |
| `RELEASE_NOTES.md` | This document (used as the body of the GitHub release). |

**APK SHA-256:**

```
89a209d24eec0abbc9db678bf87dae14225d7d356890e1631520814b8f8e0b3a  luma-1.8.2.apk
```

**Mapping SHA-256:**

```
f0330f592906afec5896cedf332c744b08a32d574366c9a29251afb356d22c5c  luma-1.8.2-mapping.txt.gz
```

**Signing certificate fingerprint (SHA-256):**

```
78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25
```

The key and its credentials live in `signing/` (`luma-release.jks` + `keystore.properties`) so the APK can be rebuilt with the same signature. It is a personal **self-signed distribution key** (not issued by a CA): Android accepts it for sideloading, but publishing on Google Play in the future would require a proper upload key. See `signing/README.md`.

---

## Installation

### From the phone
1. Copy `luma-1.8.2.apk` to the phone (or download it from the repository / GitHub release).
2. Open the file with the file manager and allow "Install unknown apps" for that app when asked.
3. Open **Luma**; 1.8.2 updates over 1.8.1 keeping your settings and onboarding state.

### Via ADB
```powershell
adb install -r releases\luma-1.8.2.apk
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
