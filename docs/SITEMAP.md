# Sitemap

Every tracked file or folder and what it is responsible for. Update this file in the same change that adds, moves or deletes a file ([AGENTS.md § 9](../AGENTS.md#9-project-records)).

Last updated: 2026-12-05.

## Root

| Path | Responsibility |
| --- | --- |
| `AGENTS.md` | Project rules for humans and coding agents; single source of truth |
| `CLAUDE.md` | Imports `AGENTS.md` for Claude Code; holds no rules of its own |
| `README.md` | Project overview in English |
| `README.zh-TW.md` | Project overview in Traditional Chinese (kept in sync with `README.md`) |
| `CHANGELOG.md` | User- and contributor-facing change log (Keep a Changelog) |
| `LICENSE` | MIT license |
| `CONTRIBUTING.md` | How to propose changes and report devices |
| `CODE_OF_CONDUCT.md` | Contributor Covenant 2.1 |
| `SECURITY.md` | Supported versions and private vulnerability reporting |
| `SUPPORT.md` | Where to ask questions and report problems |
| `.gitignore` | Build outputs, local config, signing material, agent-local files |
| `.gitattributes` | LF line endings everywhere except Windows scripts; binary types |
| `.editorconfig` | Editor defaults (UTF-8, LF, indentation) |
| `.markdownlint.jsonc` | Markdown lint rules for docs |

## `.github/`

| Path | Responsibility |
| --- | --- |
| `.github/ISSUE_TEMPLATE/bug_report.yml` | Bug report form with a privacy check |
| `.github/ISSUE_TEMPLATE/feature_request.yml` | Feature request form |
| `.github/ISSUE_TEMPLATE/persistent_display_report.yml` | Device compatibility report for persistent surfaces |
| `.github/ISSUE_TEMPLATE/config.yml` | Disables blank issues; links upstream for hub problems |
| `.github/pull_request_template.md` | PR checklist: verification, records, privacy |
| `.github/workflows/ci.yml` | CI: build, unit tests and Android lint on pushes to `main` and on pull requests; actions pinned by commit SHA |
| `.github/dependabot.yml` | Weekly updates for Gradle (Kotlin + AGP grouped, AndroidX grouped) and GitHub Actions |

## `docs/`

| Path | Responsibility |
| --- | --- |
| `docs/SITEMAP.md` | This file |
| `docs/ROADMAP.md` | Phases, status and scope |
| `docs/privacy.md` | What the app stores and sends |
| `docs/adr/README.md` | ADR index and template |
| `docs/adr/0001-record-architecture-decisions.md` | Project records: changelog, ADRs, sitemap, research notes |
| `docs/adr/0002-android-native-kotlin-compose-apk.md` | Platform, stack and distribution |
| `docs/adr/0003-read-only-hub-client.md` | Hub scope, auth, network policy and update model |
| `docs/adr/0004-persistent-surface-adapters.md` | Surface adapters, live mode, Live Update rendering |
| `docs/adr/0005-runtime-logging-and-redaction.md` | Logging wrapper, levels and redaction |
| `docs/adr/0006-static-analysis-with-detekt.md` | detekt 2 alpha in plain mode, ktlint wrapper, what is and is not enforced |
| `docs/adr/0007-hub-http-client-in-core.md` | Hub address policy and HTTP client live in `core` so they are tested on the JVM |
| `docs/research/hub-api.md` | Hub protocol subset the app relies on, pinned to an upstream commit |
| `docs/research/prior-art.md` | Related open-source clients and upstream mobile work |
| `docs/research/persistent-display.md` | Live Updates, FGS, widgets, tiles and OEM capsule mechanisms with evidence levels |

## Build

| Path | Responsibility |
| --- | --- |
| `settings.gradle.kts` | Plugin and dependency repositories; includes `:app` and `:core` |
| `build.gradle.kts` | Declares plugin versions once for all modules; aligns built-in Kotlin with the catalog's Kotlin version |
| `gradle.properties` | Gradle JVM, parallel build, build cache and configuration cache |
| `gradle/libs.versions.toml` | Version catalog: every plugin and library version |
| `gradle/wrapper/`, `gradlew`, `gradlew.bat` | Gradle wrapper, pinned by version and distribution checksum |
| `config/detekt/detekt.yml` | detekt and ktlint-wrapper settings that differ from the defaults (ADR-0006) |

## `core/`

Pure Kotlin/JVM module with no Android imports, so it runs in plain JVM unit tests. Planned contents still to come: JSON Patch, formatting.

| Path | Responsibility |
| --- | --- |
| `core/build.gradle.kts` | Kotlin/JVM module; bytecode and JDK API level 17; kotlinx-serialization-json, OkHttp, MockWebServer for tests |
| `core/src/main/kotlin/tokenmonitor/mobile/core/HubProtocol.kt` | Hub endpoint paths and header names the app may use |
| `core/src/main/kotlin/tokenmonitor/mobile/core/hub/HubAddress.kt` | Parses the typed hub address and enforces the HTTPS policy; classifies loopback / private / VPN / public hosts |
| `core/src/main/kotlin/tokenmonitor/mobile/core/hub/HubClient.kt` | Read-only OkHttp client: secret only in the header, no redirects, response size limit, failure kinds |
| `core/src/main/kotlin/tokenmonitor/mobile/core/hub/ConnectionResult.kt` | Connection test (health, then an authenticated probe) and its user-facing outcomes |
| `core/src/main/kotlin/tokenmonitor/mobile/core/log/Logger.kt` | Log levels, `TMM/<Area>` tags, sink interface; level filter that redacts messages and throwables (ADR-0005) |
| `core/src/main/kotlin/tokenmonitor/mobile/core/log/Redactor.kt` | Replaces hub address, secret, identities, URLs, emails, account hashes and IPv4 addresses with placeholders |
| `core/src/main/kotlin/tokenmonitor/mobile/core/model/HubHealth.kt` | `/api/health` model and hub build compatibility (`Legacy` / `Unrecognized` / `Known`) |
| `core/src/main/kotlin/tokenmonitor/mobile/core/model/StatsSnapshot.kt` | `/api/stats` model: periods, provider limits and windows, devices |
| `core/src/main/kotlin/tokenmonitor/mobile/core/model/Identity.kt` | Wrapper for identity-bearing values whose `toString()` is redacted |
| `core/src/main/kotlin/tokenmonitor/mobile/core/parse/HubParser.kt` | Tolerant parser from response bodies to the models; reads error codes |
| `core/src/main/kotlin/tokenmonitor/mobile/core/parse/JsonReading.kt` | Per-field JSON readers: wrong type or missing key reads as `null`, never zero |
| `core/src/main/kotlin/tokenmonitor/mobile/core/parse/ParseResult.kt` | `Success` or `Malformed` result of parsing a body |
| `core/src/test/kotlin/tokenmonitor/mobile/core/HubProtocolTest.kt` | Guards the read-only endpoint set |
| `core/src/test/kotlin/tokenmonitor/mobile/core/hub/HubAddressTest.kt` | Address policy: schemes, cleartext ranges, refused URL forms, permission hints |
| `core/src/test/kotlin/tokenmonitor/mobile/core/hub/HubClientTest.kt` | Client and connection test against MockWebServer: headers, error mapping, redirects, size limit |
| `core/src/test/kotlin/tokenmonitor/mobile/core/log/LoggerTest.kt` | Level filtering, tags, redaction before the sink |
| `core/src/test/kotlin/tokenmonitor/mobile/core/log/RedactorTest.kt` | Redaction cases, including whole-token matching that keeps secrets from leaking through gaps |
| `core/src/test/kotlin/tokenmonitor/mobile/core/parse/HubParserTest.kt` | Parser behaviour: full payloads, absent and wrong-typed fields, legacy hubs, redaction |
| `core/src/test/resources/fixtures/` | Synthetic hub responses used by the parser tests |

## `app/`

Android application. Planned contents still to come: UI screens, notifications, live-mode service, widgets, tile, surface adapters.

| Path | Responsibility |
| --- | --- |
| `app/build.gradle.kts` | `applicationId`, SDK levels, release shrinking, Compose, `BuildConfig`, instrumented test runner |
| `app/proguard-rules.pro` | App-specific R8 rules (none yet) |
| `app/src/main/AndroidManifest.xml` | Application, launcher activity, backup and transfer opt-out, network permissions |
| `app/src/main/kotlin/tokenmonitor/mobile/MainActivity.kt` | Entry activity hosting the Compose UI |
| `app/src/main/kotlin/tokenmonitor/mobile/data/HubSettingsStore.kt` | DataStore for the hub address and encrypted secret; registers both with the log redactor |
| `app/src/main/kotlin/tokenmonitor/mobile/data/SecretCipher.kt` | AES-256-GCM encryption of the hub secret with an Android Keystore key |
| `app/src/main/kotlin/tokenmonitor/mobile/log/AppLog.kt` | The app's only logging entry point; debug and verbose calls are compiled out of release builds |
| `app/src/main/kotlin/tokenmonitor/mobile/log/AndroidLogSink.kt` | Writes redacted lines to logcat; the only file allowed to import `android.util.Log` |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/PlaceholderScreen.kt` | Placeholder screen until the Phase 3 screens land |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/theme/Theme.kt` | Material 3 theme, dynamic color on Android 12+ |
| `app/src/main/res/values/strings.xml`, `app/src/main/res/values-zh-rTW/strings.xml` | User-facing strings in English and Traditional Chinese |
| `app/src/main/res/values/themes.xml`, `app/src/main/res/values-night/themes.xml` | Window theme shown before Compose draws (light / dark) |
| `app/src/main/res/xml/data_extraction_rules.xml` | Android 12+: no cloud backup, no device-to-device transfer |
| `app/src/main/res/xml/backup_rules.xml` | Android 11 and lower: nothing is backed up |
| `app/src/main/res/xml/network_security_config.xml` | System CAs only; cleartext permitted at platform level because `HubAddress` enforces the policy |
| `app/src/androidTest/kotlin/tokenmonitor/mobile/data/` | Instrumented tests for the Keystore cipher and the settings store |

Not tracked: `local.properties` (SDK path) and `build/` outputs, both ignored by `.gitignore`.
