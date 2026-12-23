# Security Policy

## Reporting a Vulnerability

If you discover a security issue in **LG Remote+**, please report it privately rather than opening a public issue:

- Use GitHub **Private Vulnerability Reporting** on `https://github.com/Faibaman/LG-Remote-Plus/security` if enabled, or contact the maintainer through GitHub (`@Faibaman`).

Please include:
- A clear description of the vulnerability and potential impact.
- Steps to reproduce or a minimal proof of concept.
- Any suggested remediation.

## Security Design Notes

- **No cloud servers or telemetry:** LG Remote+ communicates only over your local Wi-Fi network directly with your LG TV.
- **Credential storage:** Pairing `client-key` values and pinned TLS certificate SHA-256 fingerprints are encrypted at rest with **Android Keystore (AES-256-GCM)** and `allowBackup="false"` is set in `AndroidManifest.xml`.
- **TLS on LAN (`wss://:3001`):** LG webOS TVs use self-signed certificates whose CN does not match local IP addresses. LG Remote+ uses **Trust-On-First-Use (TOFU)** SHA-256 certificate fingerprint pinning per TV instead of globally disabling TLS verification. If a TV's certificate unexpectedly changes, the connection is rejected until the user explicitly re-pairs.
- **Cleartext `ws://:3000` rationale:** Android's `network_security_config.xml` does not support RFC1918 CIDR ranges, so `cleartextTrafficPermitted="true"` is enabled solely to support plain WebSocket (`ws://`) fallback on older webOS TVs and UPnP device description XML fetches on arbitrary local LAN IP addresses.
- **Log sanitization:** Diagnostics logs automatically redact `"client-key"` fields and `/resources/<token>/` pointer socket paths before storing them in memory.
- **No committed signing keys:** Release signing in GitHub Actions reads credentials only from repository secrets when configured.
