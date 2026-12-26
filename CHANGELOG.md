# Changelog
## 0.1.1-dev — Sprint 1 preparation
- Added bounded verified stream copy, progress and cancellation primitives.
- JVM smoke checks passed; Android and network integration remain unverified.
- Initialize independent public GitHub development branch and Android CI.

## 0.2.0-dev — Sprint 1 Local MVP (in progress)
- Implemented basic same-LAN TCP send/receive flow with explicit approval byte.
- Integrated file picker, manifest validation, and VerifiedStream for integrity.
- Receiver listens on fixed port; sender connects via IP:port (QR pairing planned for P1).
- Progress reporting and cancellation support via existing primitives.
- Added ViewModel for UI state (unidirectional data flow).
- Added Preferences DataStore for settings (default port, theme).
- Improved Compose structure with coroutines instead of raw threads.
- No TLS yet (cleartext disabled in manifest; TLS + pinning next); no full SAF commit yet (temp staging).
- Still no ads, accounts, analytics, or automatic execution.
