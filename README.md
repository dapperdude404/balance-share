<div align="center">

# Balance Share

**Connect. Share. Stay private.**

Independent, offline-first local file sharing for Android  
[ARYAN SINGH STUDIO](https://github.com/dapperdude404)

[![Stage](https://img.shields.io/badge/stage-Sprint%201%20MVP-orange?style=for-the-badge)](https://github.com/dapperdude404/balance-share/tree/sprint1/mvp)
[![Android](https://img.shields.io/badge/Android-10%2B-3DDC84?style=for-the-badge&logo=android)](https://github.com/dapperdude404/balance-share)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?style=for-the-badge&logo=kotlin)](https://kotlinlang.org)
[![CI](https://img.shields.io/github/actions/workflow/status/dapperdude404/balance-share/android.yml?style=for-the-badge&label=CI)](https://github.com/dapperdude404/balance-share/actions)

</div>

---

Balance Share is a clean, ad-free, privacy-first application that lets you transfer files between nearby Android devices over the same local network — no accounts, no cloud, no internet required.

Built with original code, modern Android tooling, and a clear threat model. Completely separate from AI Balance Buddy.

> **Current status:** Sprint 1 Local MVP · Not a production release

## Features

| | Capability | Status |
|---|------------|--------|
| **P0** | System file picker (photos, video, documents, archives, APKs) | Done |
| **P0** | Same-LAN send & receive with explicit receiver approval | Done |
| **P0** | Streaming + progress + SHA-256 integrity verification | Done |
| **P0** | Destination folder via SAF (persistable permissions) or MediaStore.Downloads fallback | Done |
| **P0** | Local, deletable transfer history | In progress |
| **P1** | TLS with public-key pinning bound to pairing data | Planned |
| **P1** | QR pairing + nearby discovery (NSD/mDNS) | Planned |
| **P1** | Resumable transfers & large-file handling | Planned |
| **P2** | Windows desktop companion | Later |

## Architecture

```
app/              Compose UI · navigation · ViewModel
core-transfer/    Manifest validation · VerifiedStream
core-security/    Ephemeral pairing tokens
core-network/     LAN transport (TLS planned)
core-storage/     Storage Access Framework · staging · history
```

**Tech stack**  
Kotlin · Jetpack Compose (Material 3) · Coroutines & Flow · Preferences DataStore · Room (planned) · Storage Access Framework · DocumentFile · MediaStore

**Principles**
- Offline-first, minimal permissions, transparent consent
- No ads, forced registration, hidden background transfers, or default analytics
- No automatic APK installation
- Files are never treated as research data

## Getting Started

**Requirements**
- JDK 17
- Android SDK 36
- Gradle 8.13+

**Build**
```bash
git clone https://github.com/dapperdude404/balance-share.git
cd balance-share
git checkout sprint1/mvp
./gradlew assembleDebug lint test
```

Debug APK is generated at `app/build/outputs/apk/debug/`.

**Verification**
```bash
kotlinc core-transfer/src/main/kotlin/share/*.kt \
        core-security/src/main/kotlin/share/*.kt \
        tests/*.kt -d /tmp/balance-verify.jar

kotlin -classpath /tmp/balance-verify.jar SmokeKt
kotlin -classpath /tmp/balance-verify.jar StreamSmokeKt
```

## Roadmap

1. **Sprint 1** — Authenticated TLS LAN transport, full SAF save, cancellation UI, local history
2. **Sprint 2** — Multi-file queue, QR pairing, nearby discovery, resume, large-file tests
3. **Sprint 3** — Windows desktop companion (protocol-compatible)

## Security

- Cleartext traffic disabled
- Ephemeral, single-use, time-limited pairing tokens
- Strict manifest validation (path traversal, control characters, size limits)
- SHA-256 computed during streaming; mismatches are rejected
- History is local, minimal, and user-deletable
- Persistable URI grants checked before write; revoked grants fall back to MediaStore.Downloads
- No signing keys in the repository

Full threat model: [docs/THREAT-MODEL.md](docs/THREAT-MODEL.md)

## License

License not yet selected. Public repository approved.

**No public app release is authorized until full verification on physical devices.**

---

<div align="center">

*Balance Share · ARYAN SINGH STUDIO*

</div>
