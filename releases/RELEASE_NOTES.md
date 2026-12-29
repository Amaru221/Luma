# Luma 1.5.0 — Release notes

**Date:** 29 December 2026 · **Package:** `com.floatingisland.app` · **versionCode:** 15 · **versionName:** 1.5.0
**File:** [`luma-1.5.0.apk`](luma-1.5.0.apk) (1,780,491 bytes · ~1.78 MB) · **Signature:** Luma distribution key (self-signed, RSA 4096)
**Requirements:** Android 8.0+ (API 26) · **targetSdk:** 35 (Android 15)

Luma **1.5.0** brings full **Spanish, English, French and Portuguese** localization with automatic system-language detection, plus a cleaner rendering of code blocks in release notes.

---

## ✨ What's new in 1.5.0

### 🌍 Full localization: Español · English · Français · Português
- **Automatic language detection:** Luma follows the system language when it is Spanish, English, French or Portuguese.
- **English fallback:** any other system language defaults to English automatically.
- **Complete coverage:** Home, Settings sheet, camera-hole and pill-size controls, Demo/Lab/Live, pills, cards, alerts, stack, reply screen, update dialogs, "What's new" modal, permission and error texts, plus legacy English strings that were mixed into the Spanish UI (`Charging`, `Not charging`, `Playing`, `Paused`, `Done`, `Search`, `1 msg`, `Phone speaker`…).
- **Localized system resources:** overlay notification/channel texts and the accessibility service label and description now have English (default), Spanish, French and Portuguese resources.
- **Layout-aware wording:** longer labels were revised and shortened where needed so buttons, chips and cards fit without clipping in every language.

### 📝 Release notes polish
- **Proper code blocks:** fenced Markdown code blocks (for example shell snippets in release notes) are now rendered as a dedicated monospace block instead of raw backticks and plain text.
- **Structured notes:** headings, bullets, numbered lists, checkboxes, dividers, inline bold/code/links and leading emoji icon chips continue to render cleanly in the update dialog and the post-update modal.

---

## 🧪 Tests and quality
- **205 unit tests passing** (68 `island-core` + 137 `:app`), including the new release-notes code block test.
- **84 golden screenshots** verified on the emulator (`connectedDebugAndroidTest`).
- Localization checked on the API 34 emulator in English, French and Portuguese, with the original Spanish wording preserved and automatic fallback to English for unsupported languages.

---

## 📦 Contents of `releases/`

| File | What it is |
|---|---|
| `luma-1.5.0.apk` | Signed release APK, R8-minified and zipaligned. Ready to install and used by the in-app updater. |
| `luma-1.5.0-mapping.txt.gz` | Compressed R8 mapping for this version (to deobfuscate crash traces). |
| `SHA256SUMS.txt` | SHA-256 hashes of the APK and mapping. |
| `RELEASE_NOTES.md` | This document (used as the body of the GitHub release). |

**APK SHA-256:**

```
a0525d14aa9ae34d9d3ab895b61b750db7e711b971cd827ea91f0b5d89d0897b  luma-1.5.0.apk
```

**Signing certificate fingerprint (SHA-256):**

```
78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25
```

The key and its credentials live in `signing/` (`luma-release.jks` + `keystore.properties`) so the APK can be rebuilt with the same signature. It is a personal **self-signed distribution key** (not issued by a CA): Android accepts it for sideloading, but publishing on Google Play in the future would require a proper upload key. See `signing/README.md`.

---

## 📲 Installation

### From the phone
1. Copy `luma-1.5.0.apk` to the phone (or download it from the repository / GitHub release).
2. Open the file with the file manager and allow "Install unknown apps" for that app when asked.
3. Open **Luma** and tap the activation button: if prompted, enable Luma's **Accessibility** service and grant **notification access** and the **notifications** permission.

### Via ADB
```powershell
adb install -r releases\luma-1.5.0.apk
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
