# Luma 1.4.0 — Release notes

**Date:** 29 December 2026 · **Package:** `com.floatingisland.app` · **versionCode:** 14 · **versionName:** 1.4.0
**File:** [`luma-1.4.0.apk`](luma-1.4.0.apk) (1,701,851 bytes · ~1.70 MB) · **Signature:** Luma distribution key (self-signed, RSA 4096)
**Requirements:** Android 8.0+ (API 26) · **targetSdk:** 35 (Android 15)

Luma **1.4.0** brings a redesigned update experience, customizable pill size, the final circular WhatsApp icon and the lock-screen fixes, all in a smaller release ready to install over 1.3.6.

---

## ✨ What's new in 1.4.0

### 🔄 Redesigned update experience
- **New update dialog:** cleaner, spacious layout with the installed version, release metadata and actions always reachable.
- **Readable release notes:** GitHub release notes are rendered as a structured document (headings, bullets, numbered lists, checkboxes, bold, inline code, links and dividers) inside a scrollable panel instead of a cramped text box.
- **Icons in notes:** emojis/symbols at the start of a line are shown in a small icon chip, so releases that include icons render them cleanly.
- **Post-update "What's new" modal:** after installing an update, opening Luma once shows a modal with the release notes of the newly installed version, nicely indented and with the same icon support. It appears only once per version and never on a clean install.

### 📐 Customizable pill size
- **New "Pill size" section** in Settings → Camera hole with **Width** and **Height** sliders for compact pills.
- **Auto by default** (unchanged look), or manual with safe readable limits: minimum width 100 dp with a 22 dp hole (118 dp without hole), maximum 340 dp (also limited to screen width − 16 dp); height 34 dp or the hole-aware height up to 56 dp.
- Capsule radius is always half the height, the camera hole stays centered, alerts keep automatic title width, and expanded cards keep their size.
- Values are persisted (`pill_width_dp` / `pill_height_dp`) and can be reset with one tap.

### 💬 WhatsApp brand icon fixed
- WhatsApp now draws as a **solid brand-green circle with the white WhatsApp glyph** in message and call pills, cards, status pulses and Home rows.
- Replaced the problematic `evenOdd` vector with a robust simple vector that renders correctly on Android; 7 WhatsApp goldens updated.

### 🔒 Lock screen fixes
- **Lock pulse once:** "Locked" appears once when the phone is locked and is no longer replayed when the screen is turned on while still locked. "Unlocked" appears once when unlocking.
- **Lock screen is touch-through:** while the phone is locked the pill still shows, but touches pass to the lock screen and cannot expand cards; any open card collapses when locking. Touching the pill works again immediately after unlocking.

### 📚 Documentation
- **Multilingual README:** `README.md` is now in English by default with a selector for Español (`README.es.md`), Français (`README.fr.md`) and Português (`README.pt.md`).
- **Release notes in English, per version:** `releases/RELEASE_NOTES.md` now contains only the notes for this version (no accumulated notes from previous releases).

---

## 🧪 Tests and quality
- **204 unit tests passing** (68 `island-core` + 136 `:app`), including new tests for the release-notes parser, update gate, pill size limits and lock pulse gate.
- **84 golden screenshots** verified on the emulator (`connectedDebugAndroidTest`).
- Verified on the API 34 emulator and on a Nothing A065 (Android 16) for lock-screen, Tailscale and update-dialog flows.

---

## 📦 Contents of `releases/`

| File | What it is |
|---|---|
| `luma-1.4.0.apk` | Signed release APK, R8-minified and zipaligned. Ready to install and used by the in-app updater. |
| `luma-1.4.0-mapping.txt.gz` | Compressed R8 mapping for this version (to deobfuscate crash traces). |
| `SHA256SUMS.txt` | SHA-256 hashes of the APK and mapping. |
| `RELEASE_NOTES.md` | This document (used as the body of the GitHub release). |

**APK SHA-256:**

```
3133c9cadf2f4802e70dbe4bba7cf6e3e34694bebd61036db00deefbf15c3511  luma-1.4.0.apk
```

**Signing certificate fingerprint (SHA-256):**

```
78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25
```

The key and its credentials live in `signing/` (`luma-release.jks` + `keystore.properties`) so the APK can be rebuilt with the same signature. It is a personal **self-signed distribution key** (not issued by a CA): Android accepts it for sideloading, but publishing on Google Play in the future would require a proper upload key. See `signing/README.md`.

---

## 📲 Installation

### From the phone
1. Copy `luma-1.4.0.apk` to the phone (or download it from the repository / GitHub release).
2. Open the file with the file manager and allow "Install unknown apps" for that app when asked.
3. Open **Luma** and tap **Activate floating island over apps**: if prompted, enable Luma's **Accessibility** service and grant **notification access** and the **notifications** permission.

### Via ADB
```powershell
adb install -r releases\luma-1.4.0.apk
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
