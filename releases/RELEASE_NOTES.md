# Luma 1.8.0 - Release notes

**Date:** 1 January 2027 · **Package:** `com.floatingisland.app` · **versionCode:** 18 · **versionName:** 1.8.0
**File:** [`luma-1.8.0.apk`](luma-1.8.0.apk) (1,923,387 bytes · ~1.92 MB) · **Signature:** Luma distribution key (self-signed, RSA 4096)
**Requirements:** Android 8.0+ (API 26) · **targetSdk:** 35 (Android 15)

Luma **1.8.0** is a major features and integrations update: guided permission onboarding, notification rules (Do Not Disturb, per-app cooldown, configurable TTL and foreground cleanup), recovery after process death or service reconnect, free pill ordering with simultaneous Idle widgets, and social notifications for ten networks (X, Instagram, Threads, Facebook, TikTok, LinkedIn, Reddit, Pinterest, Bluesky and the official Mastodon client).

---

## What's new in 1.8.0

### Guided permission onboarding
- First launch now opens a **two-step welcome**: a short explanation of what Luma needs and a live **permission checklist** (accessibility overlay → notification access → notifications).
- Each step shows its real status and a direct **Activate / Enable / Allow** button; completing all three unlocks **Activate floating island over apps** (or **Later**).
- **Skip** or back marks onboarding as done and never shows it again. Home adds **Review permissions · x of y**, and Live replaces the old single row with a full **Luma permissions** section (progress, live rows, direct buttons and an overlay CTA when everything is ready).
- Existing installs that update from an older version are treated as already onboarded.

### Notification rules: DND, cooldown, TTL and cleanup
- New Home group **Notification rules**:
  - **Respect Do Not Disturb** (on by default): hides notification pills while the system DND filter (Priority / None / Alarms) is active. Calls and charging keep working.
  - **Per-app cooldown** (0 / 15 / 30 / 60 s): suppresses repeated announcements from the same app inside the window while still refreshing an already visible pill.
  - **Notification visible time** (TTL: 3 / 5 / 6.5 / 10 s): how long a notification pill stays before returning to the previous pill or the resting Idle.
- **Foreground cleanup:** returning to Luma drops any leftover notification pill/queue and cancels its timers, so stale notifications never pop up when leaving the app.
- Live shows the current **Do Not Disturb** state and the active rule.

### Recovery after process death or service reconnect
- Luma persists a small snapshot with the **active pill and queue order** (keys only, no notification bodies or message payloads) with a 24-hour freshness cap.
- After **process death** or an **accessibility service reconnect**, the sources resync first and then a pure `Restore` action brings back the previous selection and queue order, keeping newly arrived items and ignoring missing keys without duplicates.
- Explicitly stopping the overlay clears the snapshot for a clean next start.

### Free pill order and simultaneous Idle widgets
- **Free pill order:** new Home group **Free pill order** → **Edit order** opens a numbered list of all 17 pill/widget kinds with up/down controls. The top is the highest priority; the default list is the original recommended order, so untouched installs keep the previous behaviour. Changes apply live to the current stage and queue and persist in DataStore (**Reset order** restores defaults).
- **Simultaneous Idle widgets:** under **Island and rest** you can enable extra **Clock** and/or **Weather** widgets alongside the main Idle widget. They share the real clock, battery and weather, rotate with lateral swipes, appear in the expanded stack with distinct summaries, stay behind the primary Idle widget, persist across restarts and are recovered with the rest of the stage.
- Recovery and restored selections respect the custom order: if Idle is ranked above a saved pill, the resting Idle stays in front.

### Social notifications: ten networks
- New **Social networks** group in Home with dedicated switches (on by default), brand icon/colour and their own customization key/tick:
  - **X / Twitter** (`com.twitter.android`, `com.twitter.android.lite`)
  - **Instagram** (`com.instagram.android`, `com.instagram.lite`)
  - **Threads** (`com.instagram.barcelona`)
  - **Facebook** (`com.facebook.katana`, `com.facebook.lite`)
  - **TikTok** (`com.zhiliaoapp.musically`, `com.ss.android.ugc.trill`)
  - **LinkedIn** (`com.linkedin.android`)
  - **Reddit** (`com.reddit.frontpage`)
  - **Pinterest** (`com.pinterest`)
  - **Bluesky** (`xyz.blueskyweb.app`)
  - **Mastodon** official client (`org.joinmastodon.android`)
- Notifications show the app's brand icon and colour in compact pills, expanded cards, alerts, stack widgets, Home rows and the customization panel.
- Direct actions (Reply / Mark as read) and **inline reply** work when the app exposes them (`RemoteInput` / `MessagingStyle`); direct messages and social alerts use sender/title, preview text and contact photo when available.
- Each network has its own switch in `PillPolicy` (independent from generic Notifications), per-pill customization options (`brand_*`, tick, contact display) and **Live test helpers** with real reply receivers so the flow can be tried on devices without the apps installed.
- All new strings are localized in **ES / EN / FR / PT**.

### Other polish
- Current Social networks rows and per-pill panels include previews and brand icons for every supported network.
- Version bump to **1.8.0 (versionCode 18)**; settings from 1.7.0 are preserved on update.

---

## Tests and quality
- **279 unit tests passing** (86 `island-core` + 193 `:app`), including onboarding checklist/policy, notification rule policy/cooldown/TTL, recovery snapshot/restore, free pill order, simultaneous Idle widgets, social source/brand extraction and switches, and per-pill customization.
- **102 golden screenshots** verified on the API 34 emulator; existing goldens remain unchanged.
- **Manual verification on the API 34 emulator:** onboarding flow, DND/cooldown/TTL/foreground cleanup, recovery after reconnect and real process death, simultaneous Idle widgets with swipe/stack, free order live reordering and reset, and the ten social networks via Live test notifications (including inline reply for X; cards/pills for X and Instagram and test publication recognized for Threads, Facebook, TikTok, LinkedIn, Reddit, Pinterest, Bluesky and Mastodon).
- Screenshots for the new features are in `docs/screenshots/` (`211`–`244`).

---

## Contents of `releases/`

| File | What it is |
|---|---|
| `luma-1.8.0.apk` | Signed release APK, R8-minified and zipaligned. Ready to install and used by the in-app updater. |
| `luma-1.8.0-mapping.txt.gz` | Compressed R8 mapping for this version (to deobfuscate crash traces). |
| `SHA256SUMS.txt` | SHA-256 hashes of the APK and mapping. |
| `RELEASE_NOTES.md` | This document (used as the body of the GitHub release). |

**APK SHA-256:**

```
0ade522bdf57e6c1c369dbf5dfd11a9bec840232f4951c6a504b6274d5f90698  luma-1.8.0.apk
```

**Mapping SHA-256:**

```
a8ac79143470d7757c053e770e8296101db0c454fcf3ee1eb18e80afc58d5e39  luma-1.8.0-mapping.txt.gz
```

**Signing certificate fingerprint (SHA-256):**

```
78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25
```

The key and its credentials live in `signing/` (`luma-release.jks` + `keystore.properties`) so the APK can be rebuilt with the same signature. It is a personal **self-signed distribution key** (not issued by a CA): Android accepts it for sideloading, but publishing on Google Play in the future would require a proper upload key. See `signing/README.md`.

---

## Installation

### From the phone
1. Copy `luma-1.8.0.apk` to the phone (or download it from the repository / GitHub release).
2. Open the file with the file manager and allow "Install unknown apps" for that app when asked.
3. Open **Luma** and follow the permission onboarding (or tap **Activate floating island** if you skipped it).

### Via ADB
```powershell
adb install -r releases\luma-1.8.0.apk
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
