# Luma 1.6.0 — Release notes

**Date:** 29 December 2026 · **Package:** `com.floatingisland.app` · **versionCode:** 16 · **versionName:** 1.6.0
**File:** [`luma-1.6.0.apk`](luma-1.6.0.apk) (1,781,179 bytes · ~1.78 MB) · **Signature:** Luma distribution key (self-signed, RSA 4096)
**Requirements:** Android 8.0+ (API 26) · **targetSdk:** 35 (Android 15)

Luma **1.6.0** delivers the full UX audit follow-ups: an honest Idle, Tailscale that no longer traps the pill, smarter notification/volume priority, localized Idle clock/date, and Home/Settings polish.

---

## ✨ What's new in 1.6.0

### 🌤️ Honest Idle: real weather or nothing
- **No more demo weather:** the built-in `22° Despejado · Newcastle` sample is hidden unless the **Weather** switch is on and a real reading was synced. Without data the Idle card shows a clean neutral background with the clock and greeting, no fake forecast, no weather open button.
- **Compact pill follows the resting style:** **Clock + weather**, **Clock** and **Weather** now change the compact pill too (with the camera hole: temperature on the left and battery/condition on the right for Weather; without the hole: icon + temperature + condition).
- **Localized date + 24 h clock:** day/month abbreviations now follow the app language (`Tue, 29 Dec`, `Mar, 29 dic`, `Mar. 29 déc.`, `Ter., 29 dez.`) and the Idle time is 24 h.

### 🕰️ Tailscale swipe and clock access
- **No bounce:** connected Tailscale is promoted only on a real disconnected → connected transition. Swiping to another pill stays there.
- **Clock in the rotation:** Idle joins the lateral swipe rotation while the resting pill is enabled, and a clock chosen by the user stays visible even while charging.
- **Brand and universal labels:** **Tailscale** is never translated (no more "Escala de cola / Échelle arrière"); On/Off on right wings stay as universal **On / Off** in every language so they never clip.

### 🔔 Priorities and coexistence
- **Notifications take the front briefly:** over charging, music, flashlight, connected Tailscale (and demo recording/timer), the notification pill takes the front with `FocusKeeping` and returns to the principal after its hold. Calls and navigation are never displaced.
- **Volume HUD always visible:** the HUD takes the front over charging, music, flashlight, recording and timer (only calls/navigation keep priority).
- **Home priority text updated** to the real order: Call › Connected Tailscale › Charging › Flashlight › Volume › Music › Notifications › Idle, and the Navigation switch subtitle now accurately describes Maps/Waze/GPS notifications with their actions.

### 🎨 Home and Settings polish
- The Settings sheet reserves a top band so the live camera-hole preview pill never covers the title or the close button.
- Removed the duplicate divider after “Animation speed” and the duplicated “System status alerts” switch from the sheet (it lives in Home → Lock and screen with the full per-status list).
- Home status card now clarifies when the island is active but hidden while Luma is in the foreground.

---

## 🧪 Tests and quality
- **212 unit tests passing** (70 `island-core` + 142 `:app`), including new tests for Idle weather availability, Idle clock/date localization and priority coexistence.
- **87 golden screenshots** verified on the emulator (`connectedDebugAndroidTest`).
- Verified on the API 34 emulator (settings sheet, locales) and on a Nothing A065 (Tailscale on/off swipe, Idle clock, real weather sync).

---

## 📦 Contents of `releases/`

| File | What it is |
|---|---|
| `luma-1.6.0.apk` | Signed release APK, R8-minified and zipaligned. Ready to install and used by the in-app updater. |
| `luma-1.6.0-mapping.txt.gz` | Compressed R8 mapping for this version (to deobfuscate crash traces). |
| `SHA256SUMS.txt` | SHA-256 hashes of the APK and mapping. |
| `RELEASE_NOTES.md` | This document (used as the body of the GitHub release). |

**APK SHA-256:**

```
10fdfba81392d3f0b6fca703da582caea5af5c71fab64f692e88a11672e59fad  luma-1.6.0.apk
```

**Signing certificate fingerprint (SHA-256):**

```
78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25
```

The key and its credentials live in `signing/` (`luma-release.jks` + `keystore.properties`) so the APK can be rebuilt with the same signature. It is a personal **self-signed distribution key** (not issued by a CA): Android accepts it for sideloading, but publishing on Google Play in the future would require a proper upload key. See `signing/README.md`.

---

## 📲 Installation

### From the phone
1. Copy `luma-1.6.0.apk` to the phone (or download it from the repository / GitHub release).
2. Open the file with the file manager and allow "Install unknown apps" for that app when asked.
3. Open **Luma** and tap the activation button: if prompted, enable Luma's **Accessibility** service and grant **notification access** and the **notifications** permission.

### Via ADB
```powershell
adb install -r releases\luma-1.6.0.apk
adb shell am start -n com.floatingisland.app/.MainActivity
```

> **Important if you came from a debug APK:** this APK is signed with Luma's release key, not the debug key. Android cannot update over an installation with a different signature (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). Uninstall the previous version first (app settings are lost) and install this APK. From then on, upcoming releases signed with the same key will install on top without issues.

### Permissions used by Luma
- **Accessibility:** draw the island above the status bar, the lock screen and fullscreen apps (recommended engine). Alternative: "Draw over other apps" (system overlay).
- **Notification access:** message pills, WhatsApp, Telegram, calls, weather, Tailscale…
- **Notifications:** persistent notification of the foreground overlay service.
- **Phone** (`READ_PHONE_STATE`, `ANSWER_PHONE_CALLS`, `READ_CALL_LOG`): phone call pill/card. Optional; the app works without granting it (phone calls will not appear).
- **Internet** (`INTERNET`): only to check GitHub releases and download the update when the user taps "Check" / "Download and install".
- **Install unknown apps** (`REQUEST_INSTALL_PACKAGES`): to install an update APK; Android asks to enable it in "Allow from this source" the first time.

---

## 🔁 Reproduce this release

```powershell
# Requirements: JDK 17 + Android SDK Platform 35
.\gradlew.bat :island-core:test :app:testDebugUnitTest :app:assembleRelease
# → app\build\outputs\apk\release\app-release.apk  (signed with signing/luma-release.jks)
```

Signing configuration is read from `signing/keystore.properties`; if that file does not exist, the build produces an unsigned release APK (`app-release-unsigned.apk`).

---

## 📄 License

Starting with the current repository state, Luma is distributed under the **MIT License** plus the **Commons Clause License Condition v1.0** (source-available, not OSI open source). You may use, modify and share the code for personal, educational or internal purposes; **selling** the Software or products/services substantially derived from its functionality is not permitted. Only the author (Amaru221) may sell it or grant commercial licenses. Full terms: [`LICENSE`](https://github.com/Amaru221/Luma/blob/main/LICENSE). Releases published before this license was added remain under the terms they were distributed with.
