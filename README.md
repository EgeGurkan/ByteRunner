# Byte Runner

Lightweight Android utility that wakes sleeping, stopped, or hibernated user apps sequentially and opens Google Play Store updates so pending updates appear reliably on Xiaomi (HyperOS / MIUI), Samsung, and other Android devices.

## Features
- **Sleeping / Stopped App Detection:** Detects disabled, force-stopped (`FLAG_STOPPED`), and suspended apps, or optionally launches all user apps one by one.
- **Reliable Background Launching:** Uses Android's `SYSTEM_ALERT_WINDOW` permission with a non-intrusive floating progress badge so Android 10+ / HyperOS does not silently block background launches.
- **Configurable Delay:** Choose `1s`, `2s`, or `3s` per app.
- **Bilingual UI (TR / EN):** Instant language toggle in the header.
- **4 Themes:** System, Light, Dark, and pure black OLED in a gray / black / red palette.
- **Tiny Footprint:** Pure Android framework Java (~29 KB APK, zero third-party dependencies).

## Download
Download the latest signed APK from the [Releases](https://github.com/EgeGurkan/ByteRunner/releases) page.

## Setup
1. Install `ByteRunner.apk`.
2. Tap **Grant Overlay Permission** and enable **Display over other apps** for Byte Runner (required once on Android 10+ so apps can launch sequentially while Byte Runner is in the background).
3. Choose your scan mode and delay, then tap **Wake Apps & Open Play Store**.

## Building from Source
Requires JDK 11+ and Android SDK (`build-tools` + `platforms/android-34`).

```powershell
.\build.ps1
```

## License
Distributed under the MIT License. See [LICENSE](LICENSE) for details.
