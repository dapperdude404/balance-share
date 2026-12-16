# Balance Share
**Connect. Share. Stay private.** | ARYAN SINGH STUDIO

![Stage](https://img.shields.io/badge/stage-foundation-teal) ![Android](https://img.shields.io/badge/Android-10%2B-green) [![CI](https://github.com/dapperdude404/balance-share/actions/workflows/android.yml/badge.svg?branch=dev%2Fgenesis)](https://github.com/dapperdude404/balance-share/actions)

Independent, original, offline-first file sharing. No advertising, accounts or analytics. Foundation preview, not a functional transfer app.

## Build
JDK 17, Android SDK 36 and Gradle 8.13. Run `gradle assembleDebug lint test`. No wrapper bundled; generate and verify one before release.

## Modules
- app: Compose file picker preview
- core-transfer: manifest limits, validation and bounded verified streaming
- core-security: single-use expiring token primitive (not complete pairing)
- core-network / core-storage: reserved boundaries

## Roadmap
Sprint 1: authenticated TLS LAN transport, explicit consent, streaming, integrity, cancellation and SAF save. Sprint 2: history, multi-file, QR, discovery, resume. Sprint 3: Windows. QR-authenticated fingerprint binding or equivalent out-of-band authentication is mandatory before any network transfer. No plaintext fallback.

## Verification
VerifiedStream copies a declared payload into caller-owned temporary storage, checks SHA-256, and supports cooperative cancellation and progress. Caller must delete partial data on failure and close transport to interrupt blocked reads. No network or Android save integration yet.

Run both JVM smoke checks:
```sh
kotlinc core-transfer/src/main/kotlin/share/*.kt core-security/src/main/kotlin/share/*.kt tests/*.kt -d /tmp/balance-verify.jar
kotlin -classpath /tmp/balance-verify.jar SmokeKt
kotlin -classpath /tmp/balance-verify.jar StreamSmokeKt
```
No reference APK content included. AI Balance Buddy is separate. Public repository approved; license not selected. No public app release authorized.
