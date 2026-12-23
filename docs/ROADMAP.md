# Roadmap

Phases are sequential; items inside a phase can move. Each finished item is reflected in [CHANGELOG.md](../CHANGELOG.md). Last updated: 2026-12-23.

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
- [x] Persistent display survey across Android versions and OEMs, OPPO ColorOS first ([persistent-display.md](research/persistent-display.md)) — documentation only; device verification continues in Phases 4 and 7

## Phase 2 — Toolchain and project skeleton · Done

- [x] Choose the `applicationId` (`io.github.<owner>.tokenmonitor`, set in `app/build.gradle.kts`)
- [x] Toolchain: AGP 9.5.3 with built-in Kotlin 2.5.0, Gradle 9.9.3, `compileSdk` 37.2 / `targetSdk` 37, JDK 17+
- [x] Android SDK installed with licenses accepted on the development machine
- [x] Gradle wrapper, version catalog, `core` and `app` modules (bytecode target 17)
- [x] Pin formatter and static analysis; rule against direct `android.util.Log` use — detekt 2 alpha with ktlint wrapper ([ADR-0006](adr/0006-static-analysis-with-detekt.md)); the `println` check waits for type resolution under AGP built-in Kotlin
- [x] GitHub Actions CI (build, unit tests, Android lint, detekt) and Dependabot for Gradle and Actions — green on GitHub since 2026-12-05
- [x] Debug build runs on an emulator (API 37, light / dark, `en` / `zh-TW`)
- [x] Debug build runs on the primary test device (OPPO Find X8, ColorOS 17.0.1, build `CPH2651_17.0.1.200(EX01)`, API 37)

## Phase 3 — Hub client MVP · Done

- [x] `core`: models, tolerant parser, synthetic fixtures, unit tests
- [x] Connection setup: hub URL + secret (Keystore-encrypted), health check, clear error states, runtime local network permission request for LAN hubs
- [x] Screens: overview (today / month / all-time), limits, devices, settings; sample-data mode; display currency
- [x] Logging wrapper and redactor ([ADR-0005](adr/0005-runtime-logging-and-redaction.md)); the in-memory diagnostics buffer comes with the Phase 6 export
- [x] App icon, designed together with the screens
- [x] Verify the screens against a real hub on the primary test device (2026-12-06). The findings led to:
  - plan and account labels for providers with several accounts
  - Settings → Accounts: nicknames, plan overrides, hidden accounts, the account note and the critical threshold
  - Settings → Display: theme, in-app language, token units, used or left percentages, Restore defaults
  - Overview layout: models and tools sections, window order, style and count, the board's window, section order and visibility

## Phase 4 — Offline snapshot and home-screen widgets · Done

Moved ahead of live data on 2026-12-05: widgets need no stream, only a persisted snapshot ([ADR-0008](adr/0008-last-snapshot-cache-for-surfaces.md)), which later surfaces reuse. Design brief: [`.impeccable/surfaces/`](../.impeccable/surfaces/app-src-main-kotlin-tokenmonitor-mobile-widget.md).

- [x] Plan: widget set, states and Station Clock exceptions; ADR-0008; Glance constraints in the [persistent display survey](research/persistent-display.md#3-widgets-and-quick-settings-tile)
- [x] Persisted last snapshot: shown on a cold start with its fetch time; cleared on disconnect or hub change; never holds sample data
- [x] Widget foundation and the single-window widget (tightest window, or one the user picks), with generated previews and local redraws at reset and staleness times
- [x] All-windows, today's-usage and summary widgets
- [x] Widget refresh action, and optional background refresh (off by default; every 15, 30 or 60 minutes; optionally unmetered only)
- [x] Verification on the primary test device (2026-12-06 and 2026-12-07): text measured with the device's font, the narrow 2×2, the short cost form, Claude windows without a reported length; ColorOS card stacks refuse the app's widgets ([persistent display survey](research/persistent-display.md#3-widgets-and-quick-settings-tile))
- [x] Finish review of the widget set and the widget section of `DESIGN.md` (2026-12-07). Left open in the [brief](../.impeccable/surfaces/app-src-main-kotlin-tokenmonitor-mobile-widget.md#unresolved): a re-check of ColorOS's widget center previews, dark-theme recaptures and two small fits seen on the test device

## Phase 5 — Hub content screens · In progress

Added on 2026-12-06 at the maintainer's request: the hub already sends more than Overview, Limits and Devices show. One pull request per screen, each reading only the endpoints allowed in `AGENTS.md` and documenting the fields it relies on in [hub-api.md](research/hub-api.md) first.

- [x] Tools and models: each tool's models (`clientModels`, `clientModelCosts`) and token components (output, cache read, cache write), beyond the ranking sections on Overview
- [x] Projects and sessions (`projects`; `sessions` for today and this month). Their labels are identity-bearing: shown on screen only, never on widgets, in logs or in exports
- [x] Trends from `/api/history`: daily tokens and cost over 7, 30 or 90 days, a 12-month calendar with active days and streaks, each day's detail, and each period's average output speed (also on a model's detail). History is fetched only while it is on screen
- [x] Credits, balances and subscriptions: credit and spend windows with their resets, grants and spend by period, each in its own currency, and the shared subscription list from `/api/subscriptions` under the accounts it belongs to, with monthly totals and their value at API prices. The list is fetched only while Limits is on screen and re-read when `subscriptionsUpdatedAt` changes
- [x] Check the four screens against a real hub on the primary test device (2026-12-23, portrait). It led to the compact-row, meter and caption fixes in the changelog
- [ ] Check TalkBack speech on the four screens on the primary test device

## Phase 6 — Live data and baseline notification · In progress

Was Phase 4 until 2026-12-05 and Phase 5 until 2026-12-06. [ADR-0007](adr/0007-hub-http-client-in-core.md)'s "Phase 4 SSE client" and [ADR-0008](adr/0008-last-snapshot-cache-for-surfaces.md)'s "from Phase 5, the stream baseline" refer to this phase.

- [x] SSE client in `core`: v4 deltas, revision checks, atomic JSON Patch, backoff, polling fallback (2026-12-23; tested with synthetic data only)
- [x] Check the SSE client against a real hub, together with live mode, its first user (2026-12-23, a Node hub: snapshots, updates and reconnects)
- [x] Live mode: user-started, time-bounded foreground service with an ongoing notification and a Stop action (2026-12-23)
- [ ] Redacted diagnostics export

## Phase 7 — Persistent surfaces · Planned

Was Phase 6 until 2026-12-06; ADR-0008's "Phase 6 surfaces" refers to this phase. Order follows the research results and the primary test device:

- [ ] Standard ongoing notification (universal fallback): built with live mode; still to check on a phone below Android 16
- [x] Android 16+ Live Updates with `ProgressStyle`, built with live mode. `MetricStyle`, which [ADR-0004](adr/0004-persistent-surface-adapters.md) names for Android 17, is not used: ColorOS cuts its labels
- [x] OPPO ColorOS surfaces available to sideloaded apps: Fluid Cloud capsule and card, checked on the primary test device ([persistent display survey](research/persistent-display.md#51-oppo-oneplus-realme-coloros--oxygenos--realme-ui))
- [ ] Live mode on ColorOS with the screen off: the system pauses the app. Check hours on battery, with and without "allow background activity"
- [x] Throttled widget updates while live mode runs: its states go through the single snapshot writer at most once a minute, which redraws the widgets
- [ ] Quick Settings tile
- [ ] Further OEM adapters as research and device reports allow

## Phase 8 — Polish and first release · Planned

- [x] Wide windows (landscape phones, foldables, tablets): navigation rail, a capped page column, Overview's board beside its list — built ahead of the phase on 2026-12-23
- [ ] Design and accessibility review, `en` + `zh-TW` strings
- [ ] Release signing outside the repository with an offline key backup; the release build checked on a device
- [ ] In-app updates ([ADR-0009](adr/0009-in-app-updates-from-github-releases.md)):
  - `update.json` written from the signed APK by a build task
  - `core`: manifest, version comparison, download with size, checksum and redirect checks
  - Settings → About → Updates: check, notes, download, install, a message for each failure; privacy text and rules updated with it
  - Device check with two signed test versions on the primary test device and on Android 8, 11 and 12 emulators
- [ ] Register the package name and signing key in Google's open-source app registry (developer verification)
- [ ] `v0.1.0` GitHub Release with APK, checksums and `update.json`
- [ ] Per-device support matrix in the README

## Later ideas

- Wear OS tile
- Usage lists with their detail beside them on tablets (list-detail layout)
- Scan-to-pair if upstream ships QR pairing ([PR #1596](https://github.com/Javis603/token-monitor/pull/1596))
- Predictive back animations inside the app: going back to the home screen already animates (`targetSdk 37`), while in-app screens switch at once through `BackHandler`
- Optional push relay for background updates (needs an ADR)

## Out of scope

iOS, HarmonyOS NEXT, Google Play distribution, writing to the hub, collecting usage on the phone.
