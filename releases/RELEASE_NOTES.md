# Luma 1.8.4 - Release notes

**Date:** 1 January 2027 - **Package:** `com.floatingisland.app` - **versionCode:** 22 - **versionName:** 1.8.4
**File:** [`luma-1.8.4.apk`](luma-1.8.4.apk) (2,046,099 bytes - ~2.05 MB) - **Signature:** Luma distribution key (self-signed, RSA 4096)
**Requirements:** Android 8.0+ (API 26) - **targetSdk:** 35 (Android 15)

Luma **1.8.4** rebuilds the **Liquid Glass** finish for the floating pill and its widgets using a new clear-glass recipe, on top of every 1.8.3 feature (long-press app drawer, tools, YouTube/video recognition), 1.8.2 fixes and all previous features. Existing settings and data are preserved.

---

## What's new in 1.8.4

### Liquid Glass for the pill and its widgets

- **New clear-glass recipe:** the Liquid Glass pill and cards now follow a clean CSS-style glass language: a deep indigo `#0f1021` legibility veil, a bright diagonal white sheen, theme-coloured light spots (primary, secondary and tertiary), a contained top gloss, a crisp white border with theme refraction, an inner top highlight and bottom reflection, short specular dashes and a subtle coloured lens line along the lower edge.
- **Widget controls become glass:** when Liquid Glass is active (or a card uses the Glass finish), the controls inside the expanded cards are restyled as reference glass keys and buttons:
  - circular controls (play/pause, skip, shuffle, repeat, timer, recording, volume, transfer) with top/bottom inset highlights, a bottom dark lip and a pressed state that squashes, lifts 2 dp and lights an accent glow;
  - primary actions as white-to-accent diagonal glass pills with a brighter border and white labels;
  - quick-control tiles as glass cards with a glowing status chip; flashlight power button, Tailscale actions, call actions, notification reply/dismiss buttons, weather chip, date pill and idle stat boxes all follow the same glass language.
- **Glass app drawer:** the long-press app drawer and its tiles use the same translucent card treatment, with tool icons in tinted glass.
- **No point-light dots:** the two decorative light-reflection dots at the upper-left side of pills and cards were removed; the glass is defined only by the sheen, border, highlights and lens line.
- **Scope respected:** the main app theme, Home, Settings, Demo dock and the solid capsule/widget style are unchanged. Liquid Glass changes only the floating pill and its cards/widgets when that style is selected.
- **Style preview:** the pill-style preview inside its own frame now uses the vibrant violet/cyan/pink backdrop from the reference so the clear glass reads properly while comparing finishes.

### Compatibility

- Version bump to **1.8.4 (versionCode 22)**; release signing key unchanged, so the APK installs over 1.8.3 and earlier release-signed installs without uninstalling and keeps all settings, customizations and overlay state.
- Existing persisted data remains compatible (no new settings keys required).
- All 1.8.3 features remain available: long-press app drawer with up to 8 apps and the flashlight, recorder and stopwatch tools, event-driven YouTube/video playback recognition, long-press drawer return behaviour, VoIP call controls, full weather widget and the rest of the island features.

---

## Tests and quality

- **311 unit tests passing** (96 `island-core` + 215 `:app`).
- **108 golden screenshots + 2 WaveSlider gesture tests** verified on the API 34 emulator (3 instrumented tests OK); the 3 Liquid Glass goldens (`glass_pill_idle`, `glass_pill_music`, `glass_alert_message_whatsapp`) were re-recorded for the new renderer without point-light dots.
- Builds debug and release OK; release APK signed with R8 + resource shrinking and verified with `apksigner` (APK Signature Scheme v2) and `zipalign`.
- Installed and launched on the API 34 emulator (`versionName=1.8.4`, `versionCode=22`); verified in Demo: compact glass pill, expanded music card with glass controls, quick-controls widget, idle widget with glass chips and stats, stacked mini-card and translucent app drawer. Home and Settings keep the original theme.
- Physical-hardware validation on Nothing A065 remains recommended for the accessibility overlay, real microphone recording, launching apps from the drawer and YouTube playback recognition.

---

## Contents of `releases/`

| File | What it is |
|---|---|
| `luma-1.8.4.apk` | Signed release APK, R8-minified and zipaligned. Ready to install and used by the in-app updater. |
| `luma-1.8.4-mapping.txt.gz` | Compressed R8 mapping for this version (to deobfuscate crash traces). |
| `SHA256SUMS.txt` | SHA-256 hashes of the APK and mapping. |
| `RELEASE_NOTES.md` | This document (used as the body of the GitHub release). |

**APK SHA-256:**

```
e2af625517a093c59f59c63a8674205b51db707e6ec5de40b40690530c991b83  luma-1.8.4.apk
```

**Mapping SHA-256:**

```
d1aa2058f61feb5a58c5933729d1d40355947b9af88fcc99a67266b5c55ef7f1  luma-1.8.4-mapping.txt.gz
```

**Signing certificate fingerprint (SHA-256):**

```
78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25
```

The key and its credentials live in `signing/` (`luma-release.jks` + `keystore.properties`) so the APK can be rebuilt with the same signature. It is a personal **self-signed distribution key** (not issued by a CA): Android accepts it for sideloading, but publishing on Google Play in the future would require a proper upload key. See `signing/README.md`.

---

## Installation

### From the phone
1. Copy `luma-1.8.4.apk` to the phone (or download it from the repository / GitHub release).
2. Open the file with the file manager and allow "Install unknown apps" for that app when asked.
3. Open **Luma**; 1.8.4 updates over 1.8.3 keeping your settings and onboarding state.

### Via ADB
```powershell
adb install -r releases\luma-1.8.4.apk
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
