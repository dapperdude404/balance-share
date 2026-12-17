# Changelog
## 0.1.0-dev — Foundation
- Independent five-module skeleton, Compose picker preview, manifest and token primitives, CI draft and threat model.
- No authenticated transfer implementation or verified APK yet.

## 0.1.1-dev — Sprint 1 preparation
- Added bounded verified stream copy, progress and cancellation primitives.
- JVM smoke checks passed; Android and network integration remain unverified.
- Initialize independent public GitHub development branch and Android CI.

## Unreleased — Sprint 1 Connection
- Added receiver public-key-pinned TLS client primitive; authenticated out-of-band pin delivery, server, consent and integration tests remain pending.
- SDK provisioning now passes in CI; Maven Central dependency resolution failed. Added HTTPS reachability probe and dependency refresh. Build not yet verified.

- CI runs #9 and #10 passed TLS client loopback tests, Android build and lint.
- Added single-attempt receiver, expiring token handshake, explicit approval callback and rejection tests. Pairing-only prototype; Android integration and new test results pending.
