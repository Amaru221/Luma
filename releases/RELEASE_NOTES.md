# Luma 1.7.0 - Release notes

**Date:** 29 December 2026 · **Package:** `com.floatingisland.app` · **versionCode:** 17 · **versionName:** 1.7.0
**File:** [`luma-1.7.0.apk`](luma-1.7.0.apk) (1,857,527 bytes · ~1.86 MB) · **Signature:** Luma distribution key (self-signed, RSA 4096)
**Requirements:** Android 8.0+ (API 26) · **targetSdk:** 35 (Android 15)

Luma **1.7.0** is a major customization and messaging update: a full per-pill customization panel with a faithful live preview, Signal and Discord support for messages and calls, contact name/photo pills, Open-Meteo weather fallback with clear IP/GPS notices, and a night landscape for the weather card.

---

## What's new in 1.7.0

### Per-pill customization panel (both sides)
- Open it from any Home pill/alert icon: it shows a **live preview** of the real pill and of its sample alert at the exact overlay geometry (camera-hole split wings, dark cutout, charging ring, Liquid Glass, true size), with **Izq. / Der.** selectors around the capsule.
- **Contenido:** animation (Still / Pulse / Shimmer), speed (0.5x–2x), content variant (Original / Compact / Highlighted) and **Contact on the pill** for message rows.
- **Icono:** per-pill glyph options, including the **app's own icon** (WhatsApp, Telegram, Signal, Discord) as the default choice for message rows.
- **Color:** 16 palettes per side (Auto + 15 colours), synced with Home rows and the right-hand tick.
- **Estilo:** icon fill (Toned / Filled / Simple), 5 shapes, 4 effects (None / Glow / Halo / Shadow), applied consistently to Charging, Idle weather, message brand icons, Tailscale, calls and alert pulses.
- **Show event** replays the sample alert with its tick animation. **Reset side**, reset all and DataStore persistence included; older saved customizations remain compatible.

### Signal and Discord: messages and calls
- **Signal** (`org.thoughtcrime.securesms`, blue identity) and **Discord** (`com.discord`, blurple identity) join WhatsApp and Telegram in the same message/call pipeline: sender and message preview, inline reply, incoming/ongoing voice and video calls with Answer / Decline / Hang up / Mute, own tick slots and independent Home switches (messages on by default, calls opt-in).
- New brand icons are used in compact pills, alerts, cards, Home rows and the Live test buttons. Test helpers and Live rows added for Signal and Discord messages/calls.

### Message pills: contact name or photo
- New **Contact on the pill** selector: **Counter** (default `1 msg`), **Name** or **Photo**.
- **Name** replaces the right-wing counter with the sender's name in the app's brand colour (for example `Emma` in green on WhatsApp); the capsule grows symmetrically so the name fits without moving the camera hole.
- **Photo** shows the contact photo supplied by the notification (`MessagingStyle` sender icon or large icon), falling back to the sender initial when no photo is available. The pill and the expanded notification card both support it.
- The counter itself gets a little extra wing room so it no longer ellipsizes on wide fonts.

### Weather: Open-Meteo fallback and IP/GPS notices
- Real weather still prefers the phone's weather app notification, but when that app does not publish a readable notification (for example Nothing Weather on Nothing OS), Luma now falls back to **Open-Meteo** over the internet. No extra app or API key is required.
- The location comes from the **device (GPS/network)** when location permission is granted, otherwise from a coarse **IP** lookup.
- Home shows a clear weather-source card under **Time**: source, current reading, a badge **IP location (approx.)** or **GPS location** (or **Phone notification**), an explicit IP/GPS notice, **Refresh** and **Allow GPS / Use GPS**. Live shows the same IP/GPS badge and source.
- New optional permissions `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION`; denying location keeps the IP fallback and shows its notice.

### Weather card: night landscape and moon
- At night the Idle weather card switches to a **nocturnal landscape**: deep indigo sky per weather condition, crescent moon with a soft halo, deterministic stars with a few glints, horizon mist and darker mountain ridges. The daytime landscape is unchanged.
- Night is decided by Open-Meteo's `is_day` flag when available (real sunrise/sunset for the location) and otherwise by the real 24 h clock shown by the pill (night 19:00–05:59, day 06:00–18:59).
- The weather chip that opens the weather app shows a **crescent moon** instead of the sun at night (`Dark Mode`), and a moon + cloud for partly cloudy nights.

### Polish and fixes
- **Settings sheet footer:** the last **Ready** button no longer gets cut off behind the gesture bar on Android 16 phones (Nothing A065); the scroll reserves the real bottom system inset plus a safe band.
- **Home preview fixed:** the live preview now uses the same `IslandDimens` width/height, hole-aware split content, finish and charging ring as the real overlay; the sample alert uses its true full-width layout.
- **Fill/shape/effect fixed across pills:** Charging, Idle weather, message brand icons, Tailscale and generic alerts now all honour the selected style instead of falling back to bare glyphs.
- **License:** the repository is distributed under the **MIT License plus the Commons Clause License Condition v1.0** (source-available, not OSI open source). See [`LICENSE`](https://github.com/Amaru221/Luma/blob/main/LICENSE).

---

## Tests and quality
- **236 unit tests passing** (70 `island-core` + 166 `:app`), including new tests for the customization model/encoding/geometry, Signal and Discord message/call parsing and switches, contact display, Open-Meteo parsing and IP/GPS labels, and weather day/night logic.
- **98 golden screenshots** verified on the API 34 emulator, including Signal/Discord pills and alerts, WhatsApp contact name and brand-icon styling, and the night weather card; existing daytime goldens stay unchanged.
- Verified on the API 34 emulator and on a **Nothing Phone 2 (A065)**: pill customization preview and styles, contact name (`Emma`) and photo, Signal icon option, Live Signal/Discord test notifications, weather fallback by IP and GPS with the real Android permission dialog, and the Settings footer above the gesture bar.

---

## Contents of `releases/`

| File | What it is |
|---|---|
| `luma-1.7.0.apk` | Signed release APK, R8-minified and zipaligned. Ready to install and used by the in-app updater. |
| `luma-1.7.0-mapping.txt.gz` | Compressed R8 mapping for this version (to deobfuscate crash traces). |
| `SHA256SUMS.txt` | SHA-256 hashes of the APK and mapping. |
| `RELEASE_NOTES.md` | This document (used as the body of the GitHub release). |

**APK SHA-256:**

```
060d2d60008eedf21e16b4943d4d8833b8d2700f7468a9f0c8b358f7afc8c353  luma-1.7.0.apk
```

**Mapping SHA-256:**

```
50d07c928441327d4ef5ad1436aa37a923d684fe1840a8c6b53ea62a3d697942  luma-1.7.0-mapping.txt.gz
```

**Signing certificate fingerprint (SHA-256):**

```
78:F0:B0:37:41:41:17:33:8C:5F:8B:C3:B7:7B:0D:02:50:EC:47:45:09:35:44:D4:E6:E2:00:58:C9:09:AE:25
```

The key and its credentials live in `signing/` (`luma-release.jks` + `keystore.properties`) so the APK can be rebuilt with the same signature. It is a personal **self-signed distribution key** (not issued by a CA): Android accepts it for sideloading, but publishing on Google Play in the future would require a proper upload key. See `signing/README.md`.

---

## Installation

### From the phone
1. Copy `luma-1.7.0.apk` to the phone (or download it from the repository / GitHub release).
2. Open the file with the file manager and allow "Install unknown apps" for that app when asked.
3. Open **Luma** and tap the activation button: if prompted, enable Luma's **Accessibility** service and grant **notification access** and the **notifications** permission.

### Via ADB
```powershell
adb install -r releases\luma-1.7.0.apk
adb shell am start -n com.floatingisland.app/.MainActivity
```

> **Important if you came from a debug APK:** this APK is signed with Luma's release key, not the debug key. Android cannot update over an installation with a different signature (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). Uninstall the previous version first (app settings are lost) and install this APK. From then on, upcoming releases signed with the same key will install on top without issues.

### Permissions used by Luma
- **Accessibility:** draw the island above the status bar, the lock screen and fullscreen apps (recommended engine). Alternative: "Draw over other apps" (system overlay).
- **Notification access:** message pills (WhatsApp, Telegram, Signal, Discord), calls, weather, Tailscale.
- **Notifications:** persistent notification of the foreground overlay service.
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
