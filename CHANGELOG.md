# Changelog

All notable changes to **LG Remote+** will be documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-12-23

### Added
- Complete Android Jetpack Compose + Material 3 AMOLED dark-first application (`com.lgremoteplus`, minSdk 26 / targetSdk 35).
- Local network TV discovery combining SSDP (`239.255.255.250:1900`), UPnP XML metadata enrichment, mDNS (`NsdManager`), TCP port probing, and manual IP/hostname entry.
- LG webOS SSAP pairing over `wss://ip:3001` (with TOFU SHA-256 certificate fingerprint pinning) and automatic fallback to `ws://ip:3000`.
- Android Keystore-backed AES-256-GCM encryption for stored pairing keys and TLS fingerprints.
- Explicit pairing error states for rejected prompts, expired/revoked credentials, and TLS mismatches.
- Remote control supporting power off (`ssap://system/turnOff`), Wake-on-LAN power on, volume up/down, mute, media playback (play/pause/rewind/fast-forward), external input listing/switching, and Pointer Input Socket navigation (`UP`, `DOWN`, `LEFT`, `RIGHT`, `ENTER`, `BACK`, `HOME`, `MENU`).
- Keyboard screen using webOS IME commands (`insertText`, `deleteCharacters`, `sendEnterKey`, focus subscription).
- Searchable TV Application Launcher distinguishing unavailable/hidden apps from launch failures.
- All 8 screens: Welcome, Discovery, Pairing, Remote, Keyboard, Apps, Connected TV Settings, About & Diagnostics.
- Sanitized diagnostics log viewer and TCP port reachability probe.
- Unit tests covering SSDP parsing, pairing state machine, SSAP protocol & sanitization, Wake-on-LAN & MAC validation, app catalog & launch error classification, and mock SSAP WebSocket server integration.
- GitHub Actions CI build/test workflow and tagged release workflow.
