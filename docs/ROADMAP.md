# Roadmap

Phases are sequential; items inside a phase can move. Each finished item is reflected in [CHANGELOG.md](../CHANGELOG.md). Last updated: 2026-12-05.

Status: **Done** · **In progress** · **Planned**

## Phase 0 — Repository foundation · Done

- [x] Project rules (`AGENTS.md`, `CLAUDE.md`), license, README (EN / zh-TW)
- [x] Community health files: contributing, code of conduct, security, support, issue forms, PR template
- [x] Records: changelog, sitemap, ADR index and ADR-0001 to ADR-0005, privacy notes
- [x] Repository hygiene: `.gitignore`, `.gitattributes`, `.editorconfig`, markdownlint config
- [x] Public GitHub repository:
  - private vulnerability reporting, Discussions, `device-report` label
  - a `main` ruleset (pull request with passing CI required; no force pushes or branch deletion)
  - squash merge only, with auto-merge and automatic head-branch deletion
  - Dependabot alerts and security updates, secret scanning with push protection
  - required SHA pinning for Actions, immutable releases

## Phase 1 — Research · Done

- [x] Hub API reference pinned to an upstream commit ([hub-api.md](research/hub-api.md))
- [x] Survey of related open-source clients ([prior-art.md](research/prior-art.md))
- [x] Persistent display survey across Android versions and OEMs, OPPO ColorOS first ([persistent-display.md](research/persistent-display.md)) — documentation only; device verification continues in Phase 5

## Phase 2 — Toolchain and project skeleton · Done

- [x] Choose the `applicationId` (`io.github.<owner>.tokenmonitor`, set in `app/build.gradle.kts`)
- [x] Toolchain: AGP 9.5.3 with built-in Kotlin 2.5.0, Gradle 9.9.3, `compileSdk` 37.2 / `targetSdk` 37, JDK 17+
- [x] Android SDK installed with licenses accepted on the development machine
- [x] Gradle wrapper, version catalog, `core` and `app` modules (bytecode target 17)
- [x] Pin formatter and static analysis; rule against direct `android.util.Log` use — detekt 2 alpha with ktlint wrapper ([ADR-0006](adr/0006-static-analysis-with-detekt.md)); the `println` check waits for type resolution under AGP built-in Kotlin
- [x] GitHub Actions CI (build, unit tests, Android lint, detekt) and Dependabot for Gradle and Actions — green on GitHub since 2026-12-05
- [x] Debug build runs on an emulator (API 37, light / dark, `en` / `zh-TW`)
- [x] Debug build runs on the primary test device (OPPO Find X8, ColorOS 17.0.1, build `CPH2651_17.0.1.200(EX01)`, API 37)

## Phase 3 — Hub client MVP · In progress

- [x] `core`: models, tolerant parser, synthetic fixtures, unit tests
- [ ] Connection setup: hub URL + secret (Keystore-encrypted), health check, clear error states — address policy, client, connection test and encrypted storage done; the setup screen and the runtime local network permission request come with the screens
- [ ] Screens: overview (today / month / all-time), limits, devices; sample-data mode
- [x] Logging wrapper and redactor ([ADR-0005](adr/0005-runtime-logging-and-redaction.md)); the in-memory diagnostics buffer comes with the Phase 4 export
- [ ] App icon, designed together with the screens (until then Android lint reports `MissingApplicationIcon`)

## Phase 4 — Live data and baseline notification · Planned

- [ ] SSE client: v4 deltas, revision checks, atomic JSON Patch, backoff, polling fallback
- [ ] Live mode: user-started, time-bounded foreground service with an ongoing notification and a Stop action
- [ ] Redacted diagnostics export

## Phase 5 — Persistent surfaces · Planned

Order follows the research results and the primary test device:

- [ ] Standard ongoing notification (universal fallback)
- [ ] Android 16+ Live Updates
- [ ] OPPO ColorOS surfaces available to sideloaded apps
- [ ] Home-screen widgets (Glance) with optional background refresh
- [ ] Quick Settings tile
- [ ] Further OEM adapters as research and device reports allow

## Phase 6 — Polish and first release · Planned

- [ ] Design and accessibility review, `en` + `zh-TW` strings
- [ ] Release signing outside the repository, `v0.1.0` GitHub Release with APK and checksums
- [ ] Register the package name and signing key in Google's open-source app registry (developer verification)
- [ ] Per-device support matrix in the README

## Later ideas

- Wear OS tile
- Scan-to-pair if upstream ships QR pairing ([PR #1596](https://github.com/Javis603/token-monitor/pull/1596))
- In-app update check against GitHub Releases
- Optional push relay for background updates (needs an ADR)

## Out of scope

iOS, HarmonyOS NEXT, Google Play distribution, writing to the hub, collecting usage on the phone.
