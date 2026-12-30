# HU OS

A lighter, smoother, pure OLED-black Android headunit OS focused on **Android Auto**, **Apple CarPlay**, a **minimal digital clock**, and a **Next Athan clock** aligned with the **Iraqi Sunni Endowment (ديوان الوقف السني العراقي)**.

> **Upstream Reference & Credit**
> The native Android receiver engine (`android-app/`) is forked and slimmed down from **[andreknieriem/open-headunit](https://github.com/andreknieriem/open-headunit)** (itself a continuation of Michael Reid's original [headunit](https://github.com/mikereidis/headunit), with Apple CarPlay support based on [LIVI](https://github.com/f-io/LIVI)).
> In compliance with upstream licensing, this project is licensed under **GNU AGPLv3** — see [LICENSE](LICENSE).

---

## Key Features

- **True OLED Black UI (`#000000`):** Distraction-free night-ready automotive canvas with crisp dark glass cards and zero screen-title clutter.
- **Direct Android Auto & Apple CarPlay Dock:**
  - Wired USB & Wireless Native Android Auto (including external car Bluetooth MCU module support and Headunit Server mode).
  - Native USB CarPlay, Wireless 5 GHz CarPlay, and USB CarPlay Dongle (Carlinkit/CCPA) enabled out of the box.
  - Built-in **`(!)`** info buttons on both cards with step-by-step connection guides.
- **Next Athan Clock (`الوقف السني العراقي`):**
  - Displays the next prayer (Arabic + English), exact Athan time, and live countdown right beside the main clock.
  - Monthly online cache via AlAdhan (`method=3`, Fajr 18° / Isha 17°, Shafi'i Asr) plus a built-in **offline astronomical fallback** for **18 Iraqi cities** with `±5 min` offset fine-tuning and optional gentle chime alert.
- **Floating Right Control Rail:**
  - **Settings (`⚙`):** Unified sheet housing Clock Format (12h/24h), Night Dimmer, Athan settings, Wireless mode, USB Auto-Connect, Hardware Video Codec (H.264/H.265), Permissions, **`SET DEFAULT OS`** (Android `ROLE_HOME` launcher), and **`LOG OUT OS`** (clean exit back to the stock car Android OS).
  - **Wi-Fi:** Opens Android's native floating Wi-Fi network panel directly over HU OS.
  - **Bluetooth:** In-app paired & nearby Bluetooth scanner/connector + one-tap System / Car BT shortcut.
  - **IraqTV:** Zero-bloat launcher with **SD (`480p · ~500 MB/hr`)** vs **HD (`1080p · ~2.0 GB/hr`)** quality chooser and customizable TV app binding.
- **Matching Interactive Web Preview (`web-preview/`):** Zero-dependency HTML/CSS/JS simulator replicating the exact dashboard, Athan schedule, Wi-Fi/BT sheets, IraqTV player, and AA/CarPlay projection flows in any desktop browser.

---

## What Was Stripped & Optimized vs. `open-headunit`

- **Native libraries reduced from ~7.8 MB → ~173 KB:** Removed bundled FFmpeg software video codecs (`libavcodec.so`, `libavutil.so`, `libswscale.so`) and x86 ABIs to enforce smooth hardware `MediaCodec` decoding.
- **Removed heavy SDKs & UI bloat:** Dropped Glide, ZXing, Shizuku, `libsu`, Google Play Services Nearby, Navigation Graph, MultiDex, 25 unused locale packs, onboarding wizard, app drawer, home widgets, floating overlay service, automation receiver, and the artificial 1.2s splash delay.
- **Zero-jank main screen:** Minute-boundary clock sleep (zero per-second GC churn), GPU-composited colon pulse, event-driven Wi-Fi/Bluetooth state caching, diff-guarded UI updates, and automatic max refresh-rate selection on 90Hz/120Hz displays.

---

## Repository Structure

```text
├── android-app/      # Native Android app (Kotlin, minSdk 26, targetSdk 35)
├── web-preview/      # Zero-dependency interactive browser preview (Node server)
├── LICENSE           # GNU Affero General Public License v3.0
└── README.md
```

---

## Building & Running

### 1. Android APK (`android-app/`)
Requires JDK 17+ and Android SDK (API 35). *(Optional: install Android NDK + CMake 3.22.1 to also compile native `hur_aaudio`, `usbhelper`, and `hur_time_stretch` JNI helpers.)*

```bash
cd android-app
./gradlew :app:assembleDebug
```

Install on a connected Android headunit or tablet:

```bash
adb install -r android-app/app/build/outputs/apk/debug/HU_OS_1.0.0_debug.apk
```

### 2. Interactive Web Preview (`web-preview/`)

```bash
node web-preview/server.mjs
```

Then open **http://localhost:4173** in Chrome or Edge.

---

## License & Trademarks

- Licensed under the **GNU Affero General Public License v3.0 (AGPL-3.0)** — see [LICENSE](LICENSE).
- Based on **[andreknieriem/open-headunit](https://github.com/andreknieriem/open-headunit)**.
- Android, Android Auto, Apple, and CarPlay are trademarks of their respective owners. HU OS is an independent open-source project and is not affiliated with or endorsed by Google LLC or Apple Inc.
