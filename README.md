# Balance Share
**Connect. Share. Stay private.** | ARYAN SINGH STUDIO

![Stage](https://img.shields.io/badge/stage-sprint1--mvp-orange) ![Android](https://img.shields.io/badge/Android-10%2B-green)

Independent, original, offline-first local file sharing. No advertising, accounts, or analytics. Sprint 1 MVP in progress: same-LAN transfers with explicit consent, streaming, and checksum verification.

## Current status
Foundation modules + basic TCP send/receive on local network. Explicit receiver approval, progress, and integrity primitives integrated. TLS with public-key pinning, QR pairing, full SAF destination, history, and multi-device testing remain for next iterations.

## Build
JDK 17, Android SDK 36, Gradle 8.13.  
`./gradlew assembleDebug lint test`  
No wrapper committed yet.

## Modules
- **app**: Compose UI with Send/Receive flows, system file picker, progress.
- **core-transfer**: Manifest validation + VerifiedStream (SHA-256, cancel, progress).
- **core-security**: Ephemeral pairing token (single-use, expiring).
- **core-network / core-storage**: Boundaries reserved; network logic currently in app for MVP speed.

## Roadmap
- Sprint 1 complete: authenticated TLS LAN transport, full SAF save, cancellation UI, history.
- Sprint 2: multi-file queue, QR, NSD discovery, resume, large-file tests.
- Sprint 3: Windows companion.

## Principles
No advertisements, forced registration, hidden transfers, or automatic APK installation. Offline-first, minimal permissions, transparent consent. Files are not research data. AI Balance Buddy remains completely separate.

Public repository. License not yet selected. No public app release authorized until full verification on physical devices.
