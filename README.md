# LG Remote+

[![Android CI](https://github.com/Faibaman/LG-Remote-Plus/actions/workflows/android-build.yml/badge.svg)](https://github.com/Faibaman/LG-Remote-Plus/actions/workflows/android-build.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-e11d48.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-10b981.svg)](https://developer.android.com)

An open-source, privacy-first Android remote control for compatible **LG webOS Smart TVs** over your local Wi-Fi network. Built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Coroutines/StateFlow**, and the LG webOS **SSAP WebSocket** protocol — no cloud accounts, no ads, and no tracking.

> **Hardware verification notice:** Physical LG TV hardware was not available during automated development of this release. Protocol behavior (discovery parsing, SSAP pairing state transitions, remote commands, error handling, Wake-on-LAN packet generation, and app launching) is verified via automated unit tests and mock WebSocket servers. Real-world feedback via the [TV Compatibility issue template](.github/ISSUE_TEMPLATE/tv_compatibility.yml) is warmly welcomed.

---

## Features

- **TV Discovery**
  - Automatic LAN discovery using **SSDP** (`239.255.255.250:1900`, with `MulticastLock`) and **mDNS** (`NsdManager`).
  - Fetches UPnP device description XML for friendly TV names and model details.
  - Verifies TCP reachability on SSAP ports (`3001` / `3000`).
  - Manual IP / hostname entry and multi-TV management with live connection status.
- **Secure Pairing**
  - Official LG webOS **SSAP** handshake over `wss://<tv-ip>:3001` (preferred) or `ws://<tv-ip>:3000` (auto-fallback).
  - **Trust-On-First-Use (TOFU)** SHA-256 certificate fingerprint pinning for self-signed TV certificates on port `3001`.
  - Pairing keys and pinned certificate fingerprints are encrypted using **Android Keystore (AES-256-GCM)**.
  - Explicit handling for rejected requests, expired/revoked client keys, and one-tap re-pairing or unpairing.
- **Remote Control**
  - Power off (`ssap://system/turnOff`) and **Wake-on-LAN** power on (UDP magic packet using the TV's MAC address).
  - Volume up/down, mute/unmute, and live volume state subscription (`ssap://audio/*`).
  - **Pointer Input Socket** navigation (`ssap://com.webos.service.networkinput/getPointerInputSocket`) for tactile D-pad (`UP`, `DOWN`, `LEFT`, `RIGHT`), `ENTER`/`OK`, `BACK`, `HOME`, and `MENU`.
  - Media playback controls (`play`, `pause`, `rewind`, `fastForward`).
  - External input listing and switching (`HDMI`, etc.).
- **Keyboard & Text Input**
  - Send text to active TV input fields via `ssap://com.webos.service.ime/insertText` (append or replace mode).
  - Special keys: Backspace, Delete ×5, Enter/Done, Back.
  - Subscribes to TV remote keyboard focus state where supported.
- **Application Launcher**
  - Fetches TV launch points (`listLaunchPoints`) with fallback to `listApps`.
  - Searchable installed apps list.
  - Clearly distinguishes **unavailable/uninstalled apps** from **launch failures**.
- **Modern AMOLED-First UI (8 Screens)**
  1. Welcome screen
  2. TV Discovery screen
  3. Pairing screen
  4. Main Remote screen
  5. Keyboard screen
  6. Application Launcher screen
  7. Connected TV Settings screen
  8. About & Diagnostics screen (with live port reachability probe & sanitized protocol log)

---

## Supported Devices

- **Target TVs:** LG Smart TVs running **webOS** (webOS 1.x through modern webOS versions exposing SSAP on port `3000` or `3001`).
- **TV Setting Required:** On your LG TV, enable **Settings → Network / General → LG Connect Apps** (naming varies by webOS version).
- **Wake-on-LAN Requirement:** Enable **Turn On via Wi-Fi / Mobile TV On** in TV settings and enter the TV's MAC address in **TV Settings**.
- **Android Requirement:** Android **8.0 (API 26)** or newer.

### Older LG NetCast TVs (Not Supported)

Older pre-2014 LG Smart TVs running **NetCast** use a separate HTTP/XML ROAP protocol (port `8080`) with a numeric pairing key displayed on-screen. **LG Remote+ focuses on LG webOS SSAP and does not support NetCast TVs in this release.**

---

## APK Download & Installation

- **Latest Release:** [GitHub Releases](https://github.com/Faibaman/LG-Remote-Plus/releases)
- **CI Build Artifacts:** Open the latest successful run under [GitHub Actions](https://github.com/Faibaman/LG-Remote-Plus/actions/workflows/android-build.yml) and download `LG-Remote-Plus-debug-apk`.

### Installing the APK

1. Download the `.apk` file onto your Android phone.
2. Open the APK from your Downloads folder / file manager.
3. If prompted, allow installation from unknown sources for your browser or file manager.
4. Launch **LG Remote+**, ensure your phone and LG TV are on the same Wi-Fi network, and pair.

> Note: Automated release APKs are signed with a repository release keystore only when signing secrets are configured in GitHub Actions; otherwise an unsigned release APK and a ready-to-install debug APK are published.

---

## Architecture

Package root: `com.lgremoteplus`

```text
app/src/main/java/com/lgremoteplus/
├── LGRemotePlusApp.kt        # Application class & dependency wiring
├── MainActivity.kt           # Single-activity edge-to-edge Compose host
├── data/                     # Data models, DataStore preferences, TvRepository
├── discovery/                # SSDP parser/client, mDNS NsdManager, UPnP XML fetcher
├── network/                  # SSAP protocol codec, OkHttp WebSocket, Pointer socket, TOFU TLS, WoL, diagnostics
├── pairing/                  # Pairing manifest & pure state reducer
├── remote/                   # Real webOS SSAP URIs & RemoteController
├── applications/             # App catalog parser & launcher service
├── security/                 # Android Keystore AES-256-GCM SecureStorage & MAC validator
├── settings/                 # User preferences manager
├── navigation/               # Typed routes & Compose NavHost
└── ui/
    ├── theme/                # AMOLED dark Material 3 palette & typography
    ├── components/           # D-pad control, status pill, haptic buttons, cards
    ├── viewmodel/            # MainViewModel exposing StateFlow to screens
    └── screens/              # All 8 Jetpack Compose screens
```

All networking, discovery, and storage code is separated from Jetpack Compose UI code. Protocol logs automatically redact `client-key` values and pointer socket tokens.

---

## Build Instructions

### Prerequisites

- **JDK 17** (e.g., Eclipse Adoptium Temurin 17)
- **Android SDK** with API Level **35** (`compileSdk = 35`, `minSdk = 26`)
- **Gradle 8.9** (or Android Studio Ladybug / newer)

### Option 1: Android Studio

1. Clone the repository:
   ```bash
   git clone https://github.com/Faibaman/LG-Remote-Plus.git
   ```
2. Open the folder in **Android Studio** and let Gradle sync.
3. Run tests or build/install to a device or emulator.

### Option 2: Command Line (Gradle 8.9)

```bash
# Run unit tests (including mock SSAP WebSocket server tests)
gradle testDebugUnitTest

# Build debug APK
gradle assembleDebug

# (Optional) Generate local Gradle wrapper scripts
gradle wrapper --gradle-version 8.9
```

Output APK location: `app/build/outputs/apk/debug/app-debug.apk`.

---

## Troubleshooting

- **TV not found during discovery:**
  - Verify your phone and TV are connected to the same Wi-Fi subnet (not a guest network with client isolation).
  - Ensure the TV is powered on and **LG Connect Apps** is enabled.
  - Some routers block SSDP multicast (`239.255.255.250:1900`). Try adding the TV's IP manually in the **TVs** screen.
- **Port 3001 fails / TLS error:**
  - Open **About & Diagnostics** and run the **Port Reachability Probe** against your TV's IP.
  - Older webOS firmware may only expose `ws://<ip>:3000`. Switch protocol to **WS 3000** on the Pairing or TV Settings screen.
  - If your TV factory-reset or rotated its self-signed certificate, unpair and re-pair to pin the new fingerprint.
- **D-pad / Back / Home do nothing while Volume works:**
  - Those buttons require the secondary **Pointer Input Socket**. Wait for the status pill to show **Connected** (not `Connected (no D-pad)`), or tap reconnect.
- **Keyboard text doesn't appear inside Netflix/YouTube/etc.:**
  - Some streaming apps draw custom on-screen keyboards instead of using the native webOS IME service.
- **Wake-on-LAN doesn't turn the TV on:**
  - Confirm **Turn On via Wi-Fi / Mobile TV On** is enabled on the TV and the saved MAC address matches the TV's active network interface.

---

## Known Limitations

- Older LG **NetCast** TVs (non-webOS) are not supported.
- App icons from the TV are currently rendered with clean initial badges rather than downloading remote/local TV icon images.
- Pointer cursor/touchpad drag mode is not yet implemented (D-pad button navigation is implemented).
- No channel number pad or live TV EPG browser in v1.0.0.
- Not yet verified on physical LG TV hardware during automated build creation.

---

## Contributing

Contributions, bug reports, and TV compatibility reports are welcome! See [CONTRIBUTING.md](CONTRIBUTING.md) and our [Security Policy](SECURITY.md).

## License

Licensed under the [MIT License](LICENSE). LG and webOS are trademarks of LG Electronics Inc.; this project is independent and not affiliated with or endorsed by LG Electronics.
