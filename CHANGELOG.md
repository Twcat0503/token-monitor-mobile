# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog 1.1.0](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning 2.0.0](https://semver.org/spec/v2.0.0.html).

Each entry describes the change from a user's or contributor's point of view. Add entries under `[Unreleased]` in the same pull request as the change; the release process moves them under a version heading. Compare links are added at the bottom once the repository has a public remote.

## [Unreleased]

### Added

- Project rules in `AGENTS.md` (single source of truth) and a `CLAUDE.md` that imports it.
- Community health files: README in English and Traditional Chinese, MIT license, contributing guide, Contributor Covenant 2.1 code of conduct, security policy, support guide, issue forms (bug report, feature request, persistent display report) and a pull request template.
- Repository hygiene: `.gitignore`, `.gitattributes` (LF line endings), `.editorconfig`, `.markdownlint.jsonc`.
- Project records: file sitemap, roadmap, privacy notes and architecture decision records ADR-0001 to ADR-0005.
- Research notes: hub API reference pinned to upstream commit `2eef652`, survey of related open-source clients, and a survey of persistent display mechanisms (Live Updates, foreground services, widgets, tiles, OPPO / Samsung / Xiaomi / vivo / Honor / Huawei capsules) with evidence levels and a Find X8 verification backlog.
- Decisions: Android-only Kotlin + Compose app distributed as an APK; read-only hub client with a stream-first update model; persistent surfaces as adapters with Live Updates used only during user-started live sessions; logging through one redacting wrapper.
- Gradle build: wrapper 9.9.3 pinned by checksum, version catalog, Android Gradle Plugin 9.5.3 with built-in Kotlin 2.5.0, a pure Kotlin/JVM `core` module and a Compose + Material 3 `app` module (`minSdk 26`, `targetSdk 37`, `compileSdk` 37.2).
- Placeholder app screen in English and Traditional Chinese.
- App data is excluded from Android cloud backup and device-to-device transfer.
- CI workflow (build, unit tests, Android lint) with actions pinned by commit SHA, and Dependabot for Gradle and GitHub Actions.
- Static analysis and formatting with detekt 2.0.0-alpha.7 and its ktlint wrapper, run by `check`. It forbids `android.util.Log` imports and `printStackTrace()` outside the logging wrapper (ADR-0006).
- Contributing: `main` accepts changes only through squash-merged pull requests with a passing CI check; the pull request title becomes the commit message.
- Hub models and a tolerant parser in `core` for `/api/health` and `/api/stats`. Unknown fields are ignored. A missing or wrong-typed field reads as "unknown" instead of zero, without discarding the rest of the response. Hubs without build metadata are recognised as legacy. Account keys and device names are redacted when a model is printed.
- Logging wrapper `AppLog` with `TMM/<Area>` tags (ADR-0005). Every message, including exception text, is redacted before it reaches logcat: the hub address, secret, device and account identities, URLs, emails, account hashes and IPv4 addresses become placeholders such as `<hub>` or `<device#1>`. Release builds compile out debug and verbose logging.
- Hub connection layer, without its screen yet:
  - Address check: HTTPS is required except for loopback, private-network and VPN (100.64.0.0/10) IP addresses. Addresses with credentials, a `secret` query or other query or fragment parts are refused.
  - Read-only hub client: the secret travels only in the `Authorization` header and redirects are never followed.
  - Connection test with distinct results for unreachable, not a hub, missing or rejected secret, and hub shutting down.
  - The hub address is stored in DataStore and the secret is encrypted with an Android Keystore AES-GCM key (ADR-0007).
- Network permissions: `INTERNET`, and `ACCESS_LOCAL_NETWORK` for hubs on the local network (requested at runtime only for such hubs, once the setup screen exists).
- Instrumented tests (`connectedDebugAndroidTest`) for secret encryption and settings storage.
- Hub API notes now list the provider and quota-window fields the app reads (plan label, credits and spend metrics, `showMeter`, `notConfigured` status) and every identity-bearing provider field.
