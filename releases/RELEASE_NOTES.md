# Luma 1.8.5 - Release notes

**Date:** 2 January 2027 - **Package:** `com.floatingisland.app` - **versionCode:** 23 - **versionName:** 1.8.5
**File:** [`luma-1.8.5.apk`](luma-1.8.5.apk) (2,046,191 bytes - ~2.05 MB) - **Signature:** Luma distribution key (self-signed, RSA 4096)
**Requirements:** Android 8.0+ (API 26) - **targetSdk:** 35 (Android 15)

Luma **1.8.5** refines the battery notices, makes disconnection alerts clearer, cleans up the app drawer and ships two reliability fixes, on top of every 1.8.4 feature (Liquid Glass pill and widgets, app drawer tools, media/video, VoIP calls, weather and more). Existing settings and data are preserved.

---

## What's new in 1.8.5

### Minimal, clearer battery notices

- **Full-charge notice:** the notice is now a compact **"100%"** pill instead of the longer "Carga completa" text. It shows a full-battery icon in the green bubble on the left, a bold tabular **100%** label in the middle and the animated check tick on the right. The percentage wording never clips (its right wing reserves room for bold digits, including large system font scales), and the full-charge tick stays customizable as before.
- **Low-battery notice:** the notice is now a simple **"15%"** pill: battery-low icon on the left, bold percentage label and an **alert or exclamation symbol** on the right instead of a generic check.
  - Two new right-tick glyphs are available everywhere ticks are customized: **Alert** (warning triangle) and **Exclamation**.
  - The low-battery notice uses **Alert** by default, tinted with the notice's coral accent; you can switch to Exclamation (or any other glyph), chip shape and colour from the pill/notice editor in Home or Settings. Resetting returns to Alert.
  - Existing installs that had stored the old generic check tick for every slot are migrated to the new Alert default without losing real customizations.

### Clearer system status alerts when disconnecting or turning off

- Wi-Fi, headphones, Bluetooth, airplane mode, Do Not Disturb, location/GPS, USB, hotspot and the other system status notices keep their coloured icon and check tick while connected/active.
- When **disconnecting or switching off**, the pill keeps the crossed-out icon on the left and now shows an **X** on the right, using the same muted slate accent as the off state.
- The X is the new **Cross** tick glyph, available in the tick pickers; glyph, chip shape and colour remain customizable per status notice as before. If you choose another glyph, it is also used for the off state; shape/colour-only changes keep the X. Lock/unlock pulses keep their check.

### Cleaner icon-only app drawer

- The long-press app drawer no longer draws app/tool names under the icons: each tile is just the centred app or tool icon.
- The responsive grid (1-4 in one row, 5-6 in 3x2, 7-8 in 4x2), card heights, normal and Liquid Glass finishes are unchanged, and the name is kept as the tile's accessibility description for TalkBack.

### Reliability fixes

- **Apps and tools picker footer:** the "Remove all" / "Done" footer of the drawer picker dialog now stays visible inside the screen with system bars, cutouts and the keyboard (edge-to-edge with `WindowInsets.safeDrawing`, max height and a weighted scrollable list).
- **Reliable video/media seek:** seeking now works across YouTube close/reopen, pill switches and buffering. Luma resolves the live media controller before every action, keeps a pending seek target per session token, waits 3.5 s (extended up to 8 s while buffering), retries up to 3 times every 450 ms if the player did not settle and logs diagnostics (`IslandMedia` / `IslandOverlay`).

### Compatibility

- Version bump to **1.8.5 (versionCode 23)**; release signing key unchanged, so the APK installs over 1.8.4 and earlier release-signed installs without uninstalling and keeps all settings, customizations and overlay state.
- Existing persisted data remains compatible (the new low-battery tick default is migrated automatically).
- Everything from 1.8.4 and earlier remains available: clear Liquid Glass pill/widgets, long-press app drawer with up to 8 shortcuts and the flashlight, recorder and stopwatch tools, event-driven YouTube/video playback recognition, VoIP call controls, full weather widget and the rest of the island features.

---

## Tests and quality

- **315 unit tests passing** (96 `island-core` + 219 `:app`), including new tests for the low-battery tick defaults/overrides, the off-status cross rule and updated geometry/preview expectations.
- **108 golden screenshots + 2 WaveSlider gesture tests** verified on the API 34 emulator (3 instrumented tests OK). Re-recorded goldens: `hole_notice_full_charge` (minimal 100% pill), `hole_notice_low_battery` (15% + alert tick) and the 7 off-status capsules `hole_alert_{wifi,headphones,bluetooth,airplane,dnd,location,usb}_off` (X tick).
- Builds debug and release OK; release APK signed with R8 + resource shrinking and verified with `apksigner` (APK Signature Scheme v2) and `zipalign`.
- Installed and launched on the API 34 emulator (`versionName=1.8.5`, `versionCode=23`). Verified in the app/emulator along the way: full-charge and low-battery notices (including large system font scale), low-battery editor with Alert/Exclamation selection and persistence, icon-only app drawer from the Demo long-press, and the video seek flow with real YouTube.
- Physical-hardware validation on Nothing A065 remains recommended for the accessibility overlay, real microphone recording, launching apps from the drawer and YouTube playback recognition.

---

## Contents of `releases/`

| File | What it is |
|---|---|
| `luma-1.8.5.apk` | Signed release APK, R8-minified and zipaligned. Ready to install and used by the in-app updater. |
| `luma-1.8.5-mapping.txt.gz` | Compressed R8 mapping for this version (to deobfuscate crash traces). |
| `SHA256SUMS.txt` | SHA-256 hashes of the APK and mapping. |
| `RELEASE_NOTES.md` | This document (used as the body of the GitHub release). |

**APK SHA-256:**

```
64bc7a2f52b7b43c4fdc893c18da147f21a7a6528800fe5cbb57c5cb0cf87135  luma-1.8.5.apk
```

**Mapping SHA-256:**

```
f7d7e09bd2ac6a31d51863e5a084e9da95bb711baf0f6fa51dc672fec3627840  luma-1.8.5-mapping.txt.gz
```

**Signing certificate fingerprint (SHA-256):**

```
78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25
```

The key and its credentials live in `signing/` (`luma-release.jks` + `keystore.properties`) so the APK can be rebuilt with the same signature. It is a personal **self-signed distribution key** (not issued by a CA): Android accepts it for sideloading, but publishing on Google Play in the future would require a proper upload key. See `signing/README.md`.

---

## Installation

### From the phone
1. Copy `luma-1.8.5.apk` to the phone (or download it from the repository / GitHub release).
2. Open the file with the file manager and allow "Install unknown apps" for that app when asked.
3. Open **Luma**; 1.8.5 updates over 1.8.4 keeping your settings and onboarding state.

### Via ADB
```powershell
adb install -r releases\luma-1.8.5.apk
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
