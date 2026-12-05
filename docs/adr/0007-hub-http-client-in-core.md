# ADR-0007: The hub HTTP client lives in the pure-JVM `core` module

- Status: Accepted
- Date: 2026-12-05

## Context

ADR-0002 split the code into `core` (pure Kotlin/JVM: models, parsing, JSON Patch, formatting) and `app` (Android). The hub client is where the security rules of AGENTS.md section 5 live: GET only, the secret only in the `Authorization` header, no redirects, the HTTPS policy and the error classification that drives what the user sees. Those rules need thorough tests.

OkHttp is a plain JVM library. In `app`'s local unit tests, Gradle resolves OkHttp's Android variant against stubbed `android.jar` classes, which makes tests against a local server fragile; instrumented tests would need a device for every run.

## Decision

- The hub address policy (`HubAddress`), the HTTP client (`HubClient`) and the connection check live in `core`, under `tokenmonitor.mobile.core.hub`, and depend on OkHttp's JVM artifact. `core` still has no Android imports.
- They are tested on the JVM against OkHttp's MockWebServer.
- The Phase 4 SSE client follows the same placement.
- `app` keeps everything that needs Android: Keystore, DataStore, permissions, the network security config, and threading (`HubClient` calls block; callers run them off the main thread).

## Consequences

- Protocol and security behaviour is covered by fast JVM tests that CI runs on every pull request.
- `core` now has a network dependency; it stays limited to OkHttp, and the read-only endpoint set is still enforced by `HubProtocol`.
- The Android network stack features OkHttp uses on a device (platform TLS, the network security config) are exercised only by device testing.

## Alternatives considered

- **Client in `app`, tested with instrumented tests** — needs an emulator or device for every run and is not part of CI's `check`.
- **A separate `network` module** — more build configuration for one small package; can be split out later if it grows.
