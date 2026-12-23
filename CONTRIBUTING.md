# Contributing to LG Remote+

Thank you for helping improve **LG Remote+**!

## Ways to Contribute

- **Report TV compatibility** using the TV Compatibility issue template (model, webOS version, WSS 3001 vs WS 3000 behavior, D-pad/keyboard/app launcher results).
- **Report bugs** with reproduction steps and sanitized diagnostics logs (never paste real pairing keys).
- **Submit pull requests** for bug fixes, protocol improvements, accessibility enhancements, UI polish, or tests.

## Development Setup

1. Fork and clone the repository:
   ```bash
   git clone https://github.com/Faibaman/LG-Remote-Plus.git
   ```
2. Ensure you have **JDK 17** and **Android SDK API 35**.
3. Run unit tests before opening a PR:
   ```bash
   gradle testDebugUnitTest
   gradle lintDebug
   ```

## Guidelines

- Keep networking and protocol logic separated from Jetpack Compose UI code.
- Every remote control button must map to a real, documented LG webOS SSAP or Pointer Input Socket command (no placeholder/simulated buttons).
- Add unit tests for parser, protocol, pairing, or command changes.
- Never commit signing keys, tokens, credentials, hardcoded IPs, or personal data.
- Ensure protocol logs pass through `SsapProtocol.sanitizeForLog(...)`.

## Pull Request Checklist

- [ ] Code compiles cleanly with JDK 17 / Android SDK 35.
- [ ] Unit tests pass (`gradle testDebugUnitTest`).
- [ ] No secrets or private keys are included.
- [ ] Documentation (`README.md` / `CHANGELOG.md`) updated if user-facing behavior changed.
