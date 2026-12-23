# AGENTS.md

Rules for everyone — human contributors and coding agents — working in this repository.
This file is the single source of truth for project rules. `CLAUDE.md` only imports it; other agent-specific files must do the same instead of duplicating rules.

## 1. Project

- **What:** an unofficial, read-only native Android client for a [Token Monitor](https://github.com/Javis603/token-monitor) hub. It shows token usage, estimated cost, provider limits and device freshness, and keeps a compact summary visible through the phone's persistent surfaces (ongoing notification, Live Updates, OEM capsules, widgets, Quick Settings tile).
- **Non-goals:** writing to the hub (no `POST`/`PUT`/`DELETE`), collecting usage on the phone, analytics or telemetry, iOS, HarmonyOS NEXT, Play Store distribution.
- **Distribution:** signed APK attached to GitHub Releases (sideloading).
- **Status and phases:** [docs/ROADMAP.md](docs/ROADMAP.md).
- **Not affiliated** with the upstream Token Monitor project. Never use upstream branding in a way that suggests the app is official.

## 2. Stack

Decided in [ADR-0002](docs/adr/0002-android-native-kotlin-compose-apk.md). Exact versions live in the Gradle version catalog (`gradle/libs.versions.toml`) and the wrapper (`gradle/wrapper/gradle-wrapper.properties`).

| Area | Choice |
| --- | --- |
| Language | Kotlin through AGP's built-in Kotlin support (do not apply `org.jetbrains.kotlin.android`); bytecode target 17 |
| UI | Jetpack Compose + Material 3 |
| Notifications | `androidx.core` `NotificationCompat` ≥ 1.19 (Live Updates, `ProgressStyle`) |
| Widgets | Jetpack Glance |
| Networking | OkHttp + okhttp-sse (SSE needs request headers) |
| JSON | kotlinx.serialization JSON tree (`JsonElement`), read field by field: unknown keys are ignored and a missing or wrong-typed field reads as `null` without failing the payload |
| Background work | WorkManager; a `specialUse` foreground service only for user-started live mode |
| Storage | DataStore; hub secret encrypted with an Android Keystore key |
| Build | Gradle Kotlin DSL + version catalog (`gradle/libs.versions.toml`), Android Gradle Plugin 9.5.x; Gradle runs on JDK 17+ (Android Studio's bundled JBR works) |
| SDK levels | `minSdk 26`; `targetSdk 37`; `compileSdk` 37 with the minor API level the libraries require (currently 37.2). Move to a newer stable API deliberately, with a changelog entry |

Modules: `core` (pure Kotlin/JVM: models, parsing, JSON Patch, formatting, hub address policy and HTTP client on OkHttp's JVM artifact — no Android imports; [ADR-0007](docs/adr/0007-hub-http-client-in-core.md)) and `app` (UI, notifications, widgets, services, surface adapters, Keystore and DataStore storage). Kotlin packages use the `tokenmonitor.mobile` namespace.

## 3. Commands

Gradle needs a JDK 17 or newer in `JAVA_HOME` (Android Studio's bundled JBR works) and the Android SDK location in `ANDROID_HOME` or a gitignored `local.properties` (`sdk.dir=…`). Android Studio sets both up.

| Task | macOS / Linux | Windows |
| --- | --- | --- |
| Build debug APK | `./gradlew assembleDebug` | `.\gradlew.bat assembleDebug` |
| Build release APK (shrunk; signed only if you have a key, see [RELEASING](docs/RELEASING.md#signing-key)) | `./gradlew assembleRelease` | `.\gradlew.bat assembleRelease` |
| Files of a release: signed APK, checksum, `update.json` (needs the key and [release notes](docs/release-notes/README.md)) | `./gradlew releaseFiles` | `.\gradlew.bat releaseFiles` |
| Unit tests | `./gradlew test` | `.\gradlew.bat test` |
| Android lint | `./gradlew lint` | `.\gradlew.bat lint` |
| Static analysis and formatting check (detekt) | `./gradlew detekt` | `.\gradlew.bat detekt` |
| Fix formatting automatically | `./gradlew detekt --auto-correct` | `.\gradlew.bat detekt --auto-correct` |
| Everything CI runs | `./gradlew check assembleDebug assembleRelease` | `.\gradlew.bat check assembleDebug assembleRelease` |
| Instrumented tests (one running emulator or device; with several connected, name one in `ANDROID_SERIAL`) | `./gradlew connectedDebugAndroidTest` | `.\gradlew.bat connectedDebugAndroidTest` |

The APKs are written to `app/build/outputs/apk/debug/` and `…/release/`, the files of a release to `app/build/release/`. Keep this table in step with the build — never leave commands here that do not work.

## 4. Repository map

[docs/SITEMAP.md](docs/SITEMAP.md) lists every tracked file or folder and its responsibility. Update it in the same change that adds, moves or deletes a file. [docs/README.md](docs/README.md) is the reader's entry point: it lists the documents by audience.

## 5. Hub protocol rules

Reference: [docs/research/hub-api.md](docs/research/hub-api.md) (pinned to an upstream commit). Update that document first when the upstream protocol changes, then the code.

- Use only `GET` on: `/api/health`, `/api/stats`, `/api/stats/stream`, `/api/history`, `/api/devices`, `/api/subscriptions`, `/api/sync/settings/modelAliases` ([ADR-0010](docs/adr/0010-shared-model-names.md)). Anything else needs an ADR.
- Authenticate with `Authorization: Bearer <secret>` only. Never put the secret in a URL (`?secret=`); the Node hub rejects it and URLs leak into logs.
- Require HTTPS for non-loopback, non-private hosts; cleartext is allowed only for explicit LAN / VPN addresses the user typed.
- With `targetSdk 37`, LAN hubs need the runtime permission `ACCESS_LOCAL_NETWORK`; request it only when the configured hub address is local.
- Costs are shown as the hub sends them: custom model prices are already in them, so never recalculate a cost on the phone.
- Parse tolerantly: unknown fields are ignored; every field the hub may omit is nullable; *absent* is never silently turned into *zero*. Preserve three-state fields (for example `turnEnded`: `true` / `false` / absent).
- Read freshness from the payload (`staleAfterMs`, `devices[].stale`, `limits.providers[].stale`) instead of hard-coding thresholds.
- Stream: request `x-token-monitor-stream: 4`. Apply a `delta` or `freshness` event only when its `baseRevision` equals the held revision and `revision` is exactly one greater; otherwise discard the baseline and reconnect. Never apply part of a patch. Each connection owns its own baseline.
- Reconnect with exponential backoff and jitter; fall back to polling `/api/stats` when streaming is unavailable.

## 6. Persistent surfaces

Decided in [ADR-0004](docs/adr/0004-persistent-surface-adapters.md) and, for the look of the live notification, [ADR-0011](docs/adr/0011-progress-style-on-every-version.md); evidence in [docs/research/persistent-display.md](docs/research/persistent-display.md).

- Every surface is an adapter behind one interface with runtime capability detection. The fallback chain always ends in a standard ongoing notification.
- Each OEM-specific adapter cites its research section and states its verification status (`device-verified` with the system version and API level, or `docs-only`) and date.
- No reflection into hidden or undocumented OEM APIs, and no impersonating another app's package or signature, without an accepted ADR.
- A live session is user-started and time-bounded; never keep a foreground service running silently.
- Request Live Update promotion only during a live session, always offer Stop / Unpin, and never repost a Live Update the user dismissed.
- Private OEM capsule APIs that need partner approval, a store listing or company details (OPPO intent sharing / Seedling, Xiaomi focus notifications, vivo Atomic Island, Huawei Live Window) are out of scope; OEM support comes through standard Live Updates plus guidance data.

## 7. Privacy and security (hard rules)

- Never commit secrets, hub URLs, real device ids or hostnames, account emails, account hashes, personal names, local absolute paths, signing keys (`*.jks`, `*.keystore`) or `local.properties`.
- Fixtures, screenshots and examples use synthetic data only: `https://hub.example.com`, `device-a`, `user@example.com`, `sha256:0000…`.
- The hub secret lives only in Keystore-backed encrypted storage. It never appears in logs, crash output, exported diagnostics, screenshots or test fixtures.
- The network peers are the user-configured hub and, for updates only, this project's GitHub Releases ([ADR-0009](docs/adr/0009-in-app-updates-from-github-releases.md)): when the user taps "Check for updates", or once a day if they turned that on. The update client never knows the hub's address or secret. No analytics, ads, crash-reporting SDKs or other third-party calls.
- Nothing in the repository describes a contributor or their working environment: no names, accounts, computers, networks, or the model, build number and settings of someone's own phone. This covers rules, docs, design records, code comments, commit messages and pull requests. Machine-specific notes go in a gitignored `CLAUDE.local.md` / `AGENTS.local.md`. Two deliberate exceptions: the conduct contact address in `CODE_OF_CONDUCT.md`, and the `applicationId` in `app/build.gradle.kts`. Do not copy either anywhere else, including Kotlin packages (use the neutral `tokenmonitor.mobile` namespace).
- Evidence names the system, not its owner. A hardware check records the system version and API level (`ColorOS 17.0.1, API 37`); a check against a real hub records field names and shapes, never its values, counts, costs or accounts. Reports other people published may be cited as they are.

## 8. Runtime logging

Decided in [ADR-0005](docs/adr/0005-runtime-logging-and-redaction.md).

- Log only through the app's logging wrapper, `AppLog` (`app/src/main/kotlin/tokenmonitor/mobile/log/`), never `println`, `printStackTrace` or direct `android.util.Log` calls in feature code; `AndroidLogSink` is the only file allowed to import `android.util.Log`. detekt enforces the `Log` import and `printStackTrace`; `println` is checked in review until type resolution is enabled ([ADR-0006](docs/adr/0006-static-analysis-with-detekt.md)).
- Tags follow `TMM/<Area>` (for example `TMM/Stream`, `TMM/Surface`); messages are English and machine-greppable.
- Release builds drop `VERBOSE` and `DEBUG`.
- Everything that may contain a URL, secret, email, device name or account key passes through the redactor before it is logged or exported.
- No persistent log files by default; diagnostics use a bounded in-memory buffer that is redacted on export.

## 9. Project records

Update records in the same change as the code. A change is not done until its records are.

| When you… | Update |
| --- | --- |
| change anything user- or developer-visible | [CHANGELOG.md](CHANGELOG.md) → `[Unreleased]` ([Keep a Changelog 1.1.0](https://keepachangelog.com/en/1.1.0/)) |
| change what a user sees or has to do | the user guide, [docs/guide.md](docs/guide.md) and [docs/guide.zh-TW.md](docs/guide.zh-TW.md) |
| add, move or delete a file | [docs/SITEMAP.md](docs/SITEMAP.md); for a document also [docs/README.md](docs/README.md) |
| make or reverse an architectural decision | new ADR in [docs/adr/](docs/adr/) (never rewrite an accepted ADR — supersede it) |
| learn how an OS / OEM surface behaves | [docs/research/persistent-display.md](docs/research/persistent-display.md) with date and source |
| rely on a hub protocol detail | [docs/research/hub-api.md](docs/research/hub-api.md) |
| finish or re-plan a phase | [docs/ROADMAP.md](docs/ROADMAP.md) |
| prepare or publish a release | [docs/RELEASING.md](docs/RELEASING.md) |

Everything here is public. Write each document for a reader who was not there when the work was done:

- `README.md` holds four things only: what the project is, its features, acknowledgements, and the license with the way to contribute. Setup, usage, supported phones, privacy and plans have documents of their own.
- `README.md` and the user guide exist in English and Traditional Chinese. Change both languages together.
- Explain a project term where it first appears, and leave out notes that only make sense to whoever did the work.
- Say what works today and what is planned, and keep the two apart.

Code comments explain *why*, not *what*; no commented-out code, no change history in comments (that is what Git and the changelog are for).

## 10. Coding conventions

- Follow the [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html) and the [Compose API guidelines](https://developer.android.com/develop/ui/compose/api-guidelines). detekt with its ktlint wrapper checks style and formatting as part of `check` ([ADR-0006](docs/adr/0006-static-analysis-with-detekt.md)); configuration changes go in `config/detekt/detekt.yml` with a reason. Prefer fixing a finding over suppressing it; a suppression names the rule and says why.
- `core` stays free of Android dependencies so it runs on the JVM in unit tests.
- All user-facing strings live in resources; ship `en` and `zh-TW` together.
- New dependencies need a one-line justification in the PR: why the platform, AndroidX or the existing stack is not enough.
- Prefer small, reviewable changes; one logical change per pull request.

## 11. Definition of done

1. Build, unit tests, Android lint and detekt pass (`check assembleDebug assembleRelease`; CI runs the same).
2. UI changes are checked on an emulator or device; the PR includes screenshots with synthetic data.
3. Surface changes are verified on at least one real device, or explicitly marked `docs-only`.
4. Records in section 9 are updated.
5. Anything not run or not verified is stated in the PR — never reported as done.

## 12. Git workflow

- Branch from `main`; open a pull request; no direct pushes to `main`. A repository ruleset enforces this: changes reach `main` only through a pull request whose CI check passes, and force pushes and branch deletion are blocked for everyone. GitHub Actions must be pinned by commit SHA, and published releases are immutable.
- Pull requests are squash-merged, so the pull request title becomes the commit message on `main` and must be a Conventional Commit. The head branch is deleted automatically after merge.
- Commit messages: English [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/) — `feat:`, `fix:`, `docs:`, `refactor:`, `test:`, `build:`, `ci:`, `chore:`.
- Line endings are LF everywhere except `*.bat` / `*.cmd` (enforced by `.gitattributes`).
- Versioning follows [SemVer](https://semver.org/); release tags are `vX.Y.Z`.
