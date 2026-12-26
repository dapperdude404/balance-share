# Balance Share

**Connect. Share. Stay private.**  
*Independent local file sharing for Android · ARYAN SINGH STUDIO*

[![Stage](https://img.shields.io/badge/stage-sprint%201%20MVP-orange)](https://github.com/dapperdude404/balance-share/tree/sprint1/mvp)
[![Android](https://img.shields.io/badge/Android-10%2B-green)](https://github.com/dapperdude404/balance-share)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-blue)](https://kotlinlang.org)
[![CI](https://github.com/dapperdude404/balance-share/actions/workflows/android.yml/badge.svg)](https://github.com/dapperdude404/balance-share/actions)

---

A clean, ad-free, privacy-first local file sharing application. Transfer files between nearby Android devices over the same local network without accounts, cloud servers, or internet access. Inspired by the simplicity of classic offline transfer tools, built with original code and modern Android practices.

> **Status:** Sprint 1 Local MVP in active development. Not a production release.

## Features

| Priority | Capability | Status |
|----------|------------|--------|
| **P0** | System file picker (photos, videos, documents, APKs, archives) | ✅ |
| **P0** | Same-LAN send & receive with explicit receiver approval | ✅ |
| **P0** | Streaming with progress, cancellation primitives, SHA-256 integrity | ✅ |
| **P0** | Local transfer history (deletable) | 🚧 |
| **P1** | TLS with public-key pinning bound to pairing data | Planned |
| **P1** | QR pairing + NSD/mDNS discovery | Planned |
| **P1** | Resumable transfers & large-file handling | Planned |
| **P2** | Windows desktop companion | Later |

## Architecture

```
app/                  Compose UI, navigation, ViewModel
core-transfer/        Manifest validation, VerifiedStream (SHA-256, cancel, progress)
core-security/        Ephemeral pairing tokens (single-use, expiring)
core-network/         LAN transport boundaries (TLS planned)
core-storage/         Storage Access Framework, staging, history
```

**Stack:** Kotlin · Jetpack Compose (Material 3) · Coroutines / Flow · Preferences DataStore · Room (planned) · Storage Access Framework

**Principles**
- Offline-first, minimal permissions, transparent consent
- No advertisements, forced registration, hidden background transfers, or analytics by default
- No automatic APK installation
- Files are never treated as research data
- Completely separate from AI Balance Buddy

## Getting Started

### Prerequisites
- JDK 17
- Android SDK 36
- Gradle 8.13+

### Build
```bash
git clone https://github.com/dapperdude404/balance-share.git
cd balance-share
git checkout sprint1/mvp
./gradlew assembleDebug lint test
```

Debug APK: `app/build/outputs/apk/debug/`

### Verification
Run the JVM smoke checks:
```bash
kotlinc core-transfer/src/main/kotlin/share/*.kt core-security/src/main/kotlin/share/*.kt tests/*.kt -d /tmp/balance-verify.jar
kotlin -classpath /tmp/balance-verify.jar SmokeKt
kotlin -classpath /tmp/balance-verify.jar StreamSmokeKt
```

## Roadmap

1. **Sprint 1** — Authenticated TLS LAN transport, full SAF destination, cancellation UI, local history
2. **Sprint 2** — Multi-file queue, QR pairing, nearby discovery, resume, storage pressure handling
3. **Sprint 3** — Windows desktop companion (protocol-compatible)

## Security Notes

- Cleartext traffic is disabled
- Pairing tokens are ephemeral, single-use, and time-limited
- Manifest validation rejects path traversal, control characters, and oversized payloads
- SHA-256 is computed during streaming; mismatches reject the transfer
- History is local, minimal, and user-deletable
- No signing keys are stored in the repository

See [docs/THREAT-MODEL.md](docs/THREAT-MODEL.md) for the full threat model.

## License

License not yet selected. Public repository approved.  
**No public app release is authorized until full verification on physical devices.**

---

*Balance Share is an independent project by ARYAN SINGH STUDIO. AI Balance Buddy remains a separate application.*
