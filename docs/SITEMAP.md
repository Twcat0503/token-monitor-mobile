# Sitemap

Every tracked file or folder and what it is responsible for. Update this file in the same change that adds, moves or deletes a file ([AGENTS.md § 9](../AGENTS.md#9-project-records)).

Last updated: 2026-12-25.

## Root

| Path | Responsibility |
| --- | --- |
| `AGENTS.md` | Project rules for humans and coding agents; single source of truth |
| `CLAUDE.md` | Imports `AGENTS.md` for Claude Code; holds no rules of its own |
| `PRODUCT.md` | Product context for design work: users, purpose, principles, currency rule (Impeccable) |
| `DESIGN.md` | Design system derived from the shipped screens and widgets: tones, type, shapes, components, motion and the widgets' exceptions (Impeccable) |
| `README.md` | What the project is, its features, acknowledgements and license, in English |
| `README.zh-TW.md` | The same in Traditional Chinese (kept in sync with `README.md`) |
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

## `.impeccable/`

Design records written by the Impeccable design workflow. Its runtime folders (`mocks/`, `questions/`, `review/`) ignore themselves and are never committed.

| Path | Responsibility |
| --- | --- |
| `.impeccable/surfaces/app-src-main-kotlin-tokenmonitor-mobile-ui.md` | Surface brief and direction contract for the app screens |
| `.impeccable/surfaces/app-src-main-kotlin-tokenmonitor-mobile-widget.md` | Surface brief for the Phase 4 home-screen widgets: widget set, states, Station Clock exceptions, decisions and finish reviews |
| `.impeccable/design.json` | Machine-readable sidecar of `DESIGN.md` |

## `.github/`

| Path | Responsibility |
| --- | --- |
| `.github/ISSUE_TEMPLATE/bug_report.yml` | Bug report form with a privacy check |
| `.github/ISSUE_TEMPLATE/feature_request.yml` | Feature request form |
| `.github/ISSUE_TEMPLATE/persistent_display_report.yml` | Device compatibility report for persistent surfaces |
| `.github/ISSUE_TEMPLATE/config.yml` | Disables blank issues; links upstream for hub problems |
| `.github/pull_request_template.md` | PR checklist: verification, records, privacy |
| `.github/workflows/ci.yml` | CI: debug and release builds, unit tests, Android lint and detekt on pushes to `main` and on pull requests; actions pinned by commit SHA |
| `.github/dependabot.yml` | Weekly updates for Gradle (Kotlin + AGP grouped, AndroidX grouped) and GitHub Actions |

## `docs/`

| Path | Responsibility |
| --- | --- |
| `docs/README.md` | Documentation index by audience: users, contributors, background |
| `docs/guide.md` | User guide in English: setup, reading the screens, live mode, widgets, supported phones, troubleshooting |
| `docs/guide.zh-TW.md` | The user guide in Traditional Chinese (kept in sync with `docs/guide.md`) |
| `docs/SITEMAP.md` | This file |
| `docs/ROADMAP.md` | What works, what comes next, known gaps and scope |
| `docs/RELEASING.md` | Versioning, the checklist for every release, the signing key, and what was checked for `v0.1.0` |
| `docs/images/` | The screenshots in both READMEs, one folder per language, taken with the app's sample data |
| `docs/release-notes/` | The short notes the app shows for each update, in English and Traditional Chinese |
| `docs/privacy.md` | What the app stores and sends |
| `docs/adr/README.md` | ADR index and template |
| `docs/adr/0001-record-architecture-decisions.md` | Project records: changelog, ADRs, sitemap, research notes |
| `docs/adr/0002-android-native-kotlin-compose-apk.md` | Platform, stack and distribution |
| `docs/adr/0003-read-only-hub-client.md` | Hub scope, auth, network policy and update model |
| `docs/adr/0004-persistent-surface-adapters.md` | Surface adapters, live mode, Live Update rendering |
| `docs/adr/0005-runtime-logging-and-redaction.md` | Logging wrapper, levels and redaction |
| `docs/adr/0006-static-analysis-with-detekt.md` | detekt 2 alpha in plain mode, ktlint wrapper, what is and is not enforced |
| `docs/adr/0007-hub-http-client-in-core.md` | Hub address policy and HTTP client live in `core` so they are tested on the JVM |
| `docs/adr/0008-last-snapshot-cache-for-surfaces.md` | Persisted last snapshot as the data source for the app and persistent surfaces; local widget redraws |
| `docs/adr/0009-in-app-updates-from-github-releases.md` | Update check, download and install from GitHub Releases; what is verified first |
| `docs/adr/0010-shared-model-names.md` | Reading the model aliases and grouping shared through the hub, and why prices are not read |
| `docs/adr/0011-progress-style-on-every-version.md` | How the live notification looks on each Android version, and why `MetricStyle` is not used |
| `docs/adr/0012-material-3-expressive-interface.md` | The interface on Material 3 Expressive: what replaced the station clock look, wallpaper colors as an option, and what is not taken from other apps |
| `docs/research/android-ui.md` | Current Android guidance on components, motion and predictive back, how other apps apply it, and what this app takes from each |
| `docs/research/desktop-features.md` | The desktop app's features, displays and settings, what the phone has of them, what `v0.2.0` takes over and why not the rest; the rules for short texts |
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

Pure Kotlin/JVM module with no Android imports, so it runs in plain JVM unit tests.

| Path | Responsibility |
| --- | --- |
| `core/build.gradle.kts` | Kotlin/JVM module; bytecode and JDK API level 17; kotlinx-serialization-json, OkHttp (API dependency, because `HubClient` accepts a shared `OkHttpClient`), okhttp-sse for the stream, MockWebServer for tests |
| `core/src/main/kotlin/tokenmonitor/mobile/core/cache/SnapshotRecord.kt` | Saved `/api/stats` body with fetch time and hub digest; versioned binary codec that reads damaged input as nothing saved (ADR-0008) |
| `core/src/main/kotlin/tokenmonitor/mobile/core/format/Compact.kt` | Short figures: token counts at three significant digits in K / M / B or 萬 / 億 (`TokenUnits`), plain amounts with at most two decimals |
| `core/src/main/kotlin/tokenmonitor/mobile/core/format/DisplayCurrency.kt` | Display currencies, symbols and built-in rates ported from upstream (MIT); manual rate override |
| `core/src/main/kotlin/tokenmonitor/mobile/core/format/Money.kt` | Money in its own currency, never converted: the display table's symbol and digits for a currency it knows, the code otherwise, provider points (`CREDITS`) bare; hundredths for recorded subscriptions |
| `core/src/main/kotlin/tokenmonitor/mobile/core/format/Unbroken.kt` | Text without a place to break a line, for the parts of the live notification's line |
| `core/src/main/kotlin/tokenmonitor/mobile/core/HubProtocol.kt` | Hub endpoint paths and header names the app may use |
| `core/src/main/kotlin/tokenmonitor/mobile/core/hub/HubAddress.kt` | Parses the typed hub address and enforces the HTTPS policy; classifies loopback / private / VPN / public hosts |
| `core/src/main/kotlin/tokenmonitor/mobile/core/hub/HubClient.kt` | Read-only OkHttp client: secret only in the header, no redirects, response size limit, failure kinds; opens the stream's call |
| `core/src/main/kotlin/tokenmonitor/mobile/core/hub/ConnectionResult.kt` | Connection test (health, then an authenticated probe) and its user-facing outcomes |
| `core/src/main/kotlin/tokenmonitor/mobile/core/hub/HistoryResult.kt` | One authenticated `GET /api/history`: History, unsupported (an older hub answering `404`), or a failure mapped to the connection outcomes |
| `core/src/main/kotlin/tokenmonitor/mobile/core/hub/ModelNamesResult.kt` | One authenticated `GET /api/sync/settings/modelAliases`: the shared model names with their raw body, unsupported (an older hub answering `404`), or a failure |
| `core/src/main/kotlin/tokenmonitor/mobile/core/hub/StatsResult.kt` | One authenticated `GET /api/stats`, with failures mapped to connection outcomes; a success keeps the raw body for the snapshot cache |
| `core/src/main/kotlin/tokenmonitor/mobile/core/hub/HubStream.kt` | One connection to `/api/stats/stream`: hands on each complete state and says why the connection ended; size limit per event |
| `core/src/main/kotlin/tokenmonitor/mobile/core/hub/StatsFeed.kt` | Keeps the hub's state current: stream, reconnects with backoff and jitter, polls `/api/stats` while the stream is unavailable; timing policy |
| `core/src/main/kotlin/tokenmonitor/mobile/core/hub/SubscriptionsResult.kt` | One authenticated `GET /api/subscriptions`: the shared list, unsupported (an older hub answering `404`), or a failure mapped to the connection outcomes |
| `core/src/main/kotlin/tokenmonitor/mobile/core/live/LivePlan.kt` | What the Quick Settings tile starts: the last chosen window, or the token speed alone, and length while they are still on offer, else the Overview's main window and the first length |
| `core/src/main/kotlin/tokenmonitor/mobile/core/live/LiveSession.kt` | A live session's rules: the lengths on offer, its end, how it follows the hub's reset time, why it ended |
| `core/src/main/kotlin/tokenmonitor/mobile/core/live/LiveState.kt` | What a live session knows: newest state, failure, since when the figures are out of date, the latest token rate, the next moment the notification changes by itself |
| `core/src/main/kotlin/tokenmonitor/mobile/core/live/Pace.kt` | Keeps a repeated action a minimum time apart |
| `core/src/main/kotlin/tokenmonitor/mobile/core/live/SpeedPrefs.kt` | How live mode shows the token speed: which computers count, which names, how long it stays; a computer's ref in the settings |
| `core/src/main/kotlin/tokenmonitor/mobile/core/live/TokenRate.kt` | The live token rate (output per second, all tokens per minute), a reading with the computers and models behind it, and what live mode can show first (`LiveFigure`) |
| `core/src/main/kotlin/tokenmonitor/mobile/core/live/TokenRateTracker.kt` | Works out the live rate from consecutive states as upstream does: per device and model, over all devices or a single one, held for 3 minutes |
| `core/src/main/kotlin/tokenmonitor/mobile/core/live/WorkSigns.kt` | Whether the hub's sessions say that the work is over, for a live session that shows only the speed |
| `core/src/main/kotlin/tokenmonitor/mobile/core/log/DiagnosticsReport.kt` | Lays out the diagnostics report as plain text: facts by section, then recent events, all redacted once more and capped in size |
| `core/src/main/kotlin/tokenmonitor/mobile/core/log/EventBuffer.kt` | The latest 200 events from `INFO` up, in memory only (ADR-0005) |
| `core/src/main/kotlin/tokenmonitor/mobile/core/log/Logger.kt` | Log levels, `TMM/<Area>` tags, sink interface; level filter that redacts messages and throwables (ADR-0005) |
| `core/src/main/kotlin/tokenmonitor/mobile/core/log/Redactor.kt` | Replaces hub address, secret, identities, URLs, emails, account hashes and IPv4 addresses with placeholders |
| `core/src/main/kotlin/tokenmonitor/mobile/core/model/HubHealth.kt` | `/api/health` model and hub build compatibility (`Legacy` / `Unrecognized` / `Known`) |
| `core/src/main/kotlin/tokenmonitor/mobile/core/model/History.kt` | `/api/history` model: the sparse daily rows with tokens, cost, messages, active time, components, per-tool and per-model splits and heat levels; the first day with a row and the days with rows around a date |
| `core/src/main/kotlin/tokenmonitor/mobile/core/model/StatsSnapshot.kt` | `/api/stats` model: periods (with token components, each tool's models, projects and sessions, output speed counters), incomplete-breakdown flags, `historyRevision`, `subscriptionsUpdatedAt`, provider limits and windows with a balance block (spend by period, prepaid grants) and the keys that bind recorded subscriptions, devices; project keys, labels and session titles are kept out of `toString` |
| `core/src/main/kotlin/tokenmonitor/mobile/core/model/Identity.kt` | Wrapper for identity-bearing values whose `toString()` is redacted |
| `core/src/main/kotlin/tokenmonitor/mobile/core/model/Subscription.kt` | `/api/subscriptions` model: the shared list, each recorded plan or top-up ledger (amounts in hundredths, calendar days) and its identity-bearing binding |
| `core/src/main/kotlin/tokenmonitor/mobile/core/names/SharedModelNames.kt` | Shared aliases and grouping, the user's choice of model names, and the rules the two give |
| `core/src/main/kotlin/tokenmonitor/mobile/core/names/ModelNameResolver.kt` | The name a model is shown under, with upstream's matching and grouping rules |
| `core/src/main/kotlin/tokenmonitor/mobile/core/names/ModelNameProjection.kt` | A snapshot or History with its model names resolved and the figures of names that became one added up |
| `core/src/main/kotlin/tokenmonitor/mobile/core/parse/HubParser.kt` | Tolerant parser from response bodies to the models (health, stats with balances, History, the subscription list); reads error codes |
| `core/src/main/kotlin/tokenmonitor/mobile/core/parse/HistoryReading.kt` | Reads `/api/history` rows field by field; skips a row whose date does not parse |
| `core/src/main/kotlin/tokenmonitor/mobile/core/parse/ModelNamesReading.kt` | Reads the shared model names document; an unknown grouping reads as off |
| `core/src/main/kotlin/tokenmonitor/mobile/core/parse/SubscriptionReading.kt` | Reads `/api/subscriptions` with upstream's normalization: records without a provider or their kind's anchor dropped, fields clamped and defaulted, a repeated id kept once |
| `core/src/main/kotlin/tokenmonitor/mobile/core/prefs/OverviewPrefs.kt` | The Overview layout: section order and visibility (three sections are off until added), pinned main window, quota sort and style, row caps, ranking periods and metric |
| `core/src/main/kotlin/tokenmonitor/mobile/core/prefs/ViewPrefs.kt` | The user's account choices (nickname, plan, hidden, hidden windows) keyed by provider and account digest, the account note and the critical threshold; JSON codec for the choices |
| `core/src/main/kotlin/tokenmonitor/mobile/core/parse/JsonReading.kt` | Per-field JSON readers: wrong type or missing key reads as `null`, never zero |
| `core/src/main/kotlin/tokenmonitor/mobile/core/parse/JsonMaps.kt` | Reads a JSON object of objects (projects, sessions, History splits) whole, skipping entries that make no sense |
| `core/src/main/kotlin/tokenmonitor/mobile/core/parse/ParseResult.kt` | `Success` or `Malformed` result of parsing a body |
| `core/src/main/kotlin/tokenmonitor/mobile/core/sample/SampleSnapshot.kt` | Synthetic snapshot for sample mode and screenshots, with one critical window, one stale device, token components, each tool's models (one with an unattributed part), projects and sessions (a subagent, a background review, an untitled session and one outside every project) that add up to the period, output speed counters per period and model, and money windows (a spend limit, prepaid grants with and without an expiry, a balance with spend by period) |
| `core/src/main/kotlin/tokenmonitor/mobile/core/sample/SampleHistory.kt` | Synthetic History for sample mode: today matches the sample snapshot and earlier days add up to its all time, with quiet weekends, gaps and components for the latest 30 days |
| `core/src/main/kotlin/tokenmonitor/mobile/core/sample/SampleSubscriptions.kt` | Synthetic subscription list for sample mode bound to the sample's accounts: a renewing plan, one that does not renew, one in another currency, a top-up ledger beside a balance, a yearly plan for a provider the hub does not report |
| `core/src/main/kotlin/tokenmonitor/mobile/core/stream/JsonPatch.kt` | The hub's subset of RFC 6902 (`add`, `remove`, `replace`), applied as a whole or not at all |
| `core/src/main/kotlin/tokenmonitor/mobile/core/stream/Freshness.kt` | Merges a `freshness` event's times into the held state; never adds a device or session |
| `core/src/main/kotlin/tokenmonitor/mobile/core/stream/StatsBaseline.kt` | The state one connection has delivered: revision checks, and why an event was refused |
| `core/src/main/kotlin/tokenmonitor/mobile/core/summary/ShortDigest.kt` | The one-way digest that stands for an account or a computer in the settings |
| `core/src/main/kotlin/tokenmonitor/mobile/core/summary/AccountLabels.kt` | Plan (`planLabel`, else `accountLabel`) and account (email, else name) of a provider row, the tag that tells several accounts of one provider apart, and a one-way account fingerprint for widget choices |
| `core/src/main/kotlin/tokenmonitor/mobile/core/summary/Attribution.kt` | The models a tool ran and the tools that ran a model, ending with the unattributed remainder; unknown when the hub sent no split |
| `core/src/main/kotlin/tokenmonitor/mobile/core/summary/Balances.kt` | Money windows: credits and spend (with the label older hubs keep), the amount and currency a credits window shows, a balance's display-only meter from this month's spend, spend by period |
| `core/src/main/kotlin/tokenmonitor/mobile/core/summary/Projects.kt` | A period's projects ranked with the "No project" remainder, a project's tools and models, and whether the hub says the project or session breakdown is incomplete |
| `core/src/main/kotlin/tokenmonitor/mobile/core/summary/OutputSpeed.kt` | Average output speed of a period or model from the hub's timed counters, unknown unless the hub reports throughput |
| `core/src/main/kotlin/tokenmonitor/mobile/core/summary/QuotaSummary.kt` | Quota rows sorted by reset, without hidden accounts and windows, remaining and elapsed shares, the critical threshold, the chosen all-windows order, tightest window, device freshness counts |
| `core/src/main/kotlin/tokenmonitor/mobile/core/summary/Rankings.kt` | Models and tools ranked by tokens or cost for today, this month or all time, unknown figures last |
| `core/src/main/kotlin/tokenmonitor/mobile/core/summary/Sessions.kt` | A period's sessions by last use, tokens or cost, narrowed by a search and a tool, with subagent and review sessions folded under the session that started them (cycle-safe), group totals and models, a session's project by upstream's canonical key |
| `core/src/main/kotlin/tokenmonitor/mobile/core/summary/SubscriptionAccounts.kt` | The account a recorded subscription binds to (key, email, profile name, sole account), a provider's monthly rollup, its month of API use through the tool-to-provider map, the value multiple |
| `core/src/main/kotlin/tokenmonitor/mobile/core/summary/SubscriptionBoard.kt` | The list as Limits lays it out: each record under its account, unbound records, provider totals in Limits order, the monthly total; hidden accounts' records left out |
| `core/src/main/kotlin/tokenmonitor/mobile/core/summary/Subscriptions.kt` | A plan's renewal, next charge, end of coverage, days left, charges and amount paid, time subscribed, monthly cost in USD; exchange rates for totals (`CurrencyRates`) |
| `core/src/main/kotlin/tokenmonitor/mobile/core/summary/TokenComposition.kt` | Token composition of a period, tool, model or group of sessions (cache read, cache write, uncached input, output, unclassified) and the cache hit share; a History day's composition; the remainder is input only on the hub's word |
| `core/src/main/kotlin/tokenmonitor/mobile/core/summary/TopUps.kt` | A top-up ledger: last top-up, total, this month's top-ups, burn rate and run-out day against the account's balance |
| `core/src/main/kotlin/tokenmonitor/mobile/core/summary/TrendParts.kt` | The tools or models of one or several days with an unattributed remainder, and a range with only one tool's or model's part |
| `core/src/main/kotlin/tokenmonitor/mobile/core/summary/Trends.kt` | Trend ranges (7, 30, 90 days), the calendar days of a range or span with History rows or gaps, the 12 months, totals, heat levels, active days and streaks, the days before a range and the change against them |
| `core/src/main/kotlin/tokenmonitor/mobile/core/summary/WindowLabels.kt` | The hub's own window label when it says more than the window kind ("Gemini 5-hour"); generic labels are left to the app's translated kind names |
| `core/src/main/kotlin/tokenmonitor/mobile/core/surface/SurfaceReading.kt` | What a single-window surface shows from a saved snapshot: chosen or tightest window, gone or no limits, reset passed; windows a surface can follow; stale time and the next local redraw moment, including the day turn (ADR-0008) |
| `core/src/main/kotlin/tokenmonitor/mobile/core/surface/UsageReading.kt` | Today's and this month's totals from a saved snapshot, unknown once the phone's calendar has left the fetch's day or month; the next such local midnight |
| `core/src/main/kotlin/tokenmonitor/mobile/core/surface/WindowKey.kt` | Provider, kind, label and account fingerprint of a quota window (never the account key); encoded for widget state, older keys without an account still decode |
| `core/src/main/kotlin/tokenmonitor/mobile/core/update/UpdateManifest.kt` | Reads a release's `update.json` as a whole or not at all; notes by language |
| `core/src/main/kotlin/tokenmonitor/mobile/core/update/UpdateSource.kt` | Addresses of a repository's releases on GitHub, and the hosts a download may come from |
| `core/src/main/kotlin/tokenmonitor/mobile/core/update/UpdateClient.kt` | Checks for a newer version and downloads its APK: own HTTP client, redirects checked one by one, size and SHA-256 compared, cancellable |
| `core/src/main/kotlin/tokenmonitor/mobile/core/update/DailyCheck.kt` | When the automatic check is due |
| `core/src/test/kotlin/tokenmonitor/mobile/core/HubProtocolTest.kt` | Guards the read-only endpoint set |
| `core/src/test/kotlin/tokenmonitor/mobile/core/cache/SnapshotRecordTest.kt` | Snapshot codec round trip, damaged and oversized input, hub digests, printing without the body |
| `core/src/test/kotlin/tokenmonitor/mobile/core/format/UnbrokenTest.kt` | Times, shares and rates that a line never splits, in both languages |
| `core/src/test/kotlin/tokenmonitor/mobile/core/format/FormatTest.kt` | Token formats in both unit systems, amount formats, currency symbols, rates and fallbacks |
| `core/src/test/kotlin/tokenmonitor/mobile/core/hub/HubAddressTest.kt` | Address policy: schemes, cleartext ranges, refused URL forms, permission hints |
| `core/src/test/kotlin/tokenmonitor/mobile/core/hub/HubClientTest.kt` | Client and connection test against MockWebServer: headers, error mapping, redirects, size limit |
| `core/src/test/kotlin/tokenmonitor/mobile/core/hub/HistoryResultTest.kt` | History fetch against MockWebServer: the secret in the header, parsing, and `404` as unsupported, apart from a failure |
| `core/src/test/kotlin/tokenmonitor/mobile/core/hub/ModelNamesResultTest.kt` | Shared model names fetch against MockWebServer: the secret in the header, parsing, nothing shared, and `404` as unsupported |
| `core/src/test/kotlin/tokenmonitor/mobile/core/hub/StatsResultTest.kt` | Stats fetch against MockWebServer: header, parsing, failure mapping |
| `core/src/test/kotlin/tokenmonitor/mobile/core/hub/HubStreamTest.kt` | Stream connection against MockWebServer: headers, order, refusals, cut and oversized events, silence, cancelling |
| `core/src/test/kotlin/tokenmonitor/mobile/core/hub/StatsFeedTest.kt` | Reconnects, backoff, polling fallback and stopping, with a clock that moves by itself |
| `core/src/test/kotlin/tokenmonitor/mobile/core/hub/StreamResponses.kt` | Synthetic event streams for the two tests above |
| `core/src/test/kotlin/tokenmonitor/mobile/core/hub/SubscriptionsResultTest.kt` | Subscription list fetch against MockWebServer: the secret in the header, parsing, and `404` as unsupported, apart from a failure |
| `core/src/test/kotlin/tokenmonitor/mobile/core/live/LivePlanTest.kt` | The last choice, a window that is gone or hidden, a length that no longer fits, the speed alone, a hub without windows |
| `core/src/test/kotlin/tokenmonitor/mobile/core/live/LiveSessionTest.kt` | Lengths on offer, end times, moved and passed resets, the longest session |
| `core/src/test/kotlin/tokenmonitor/mobile/core/live/LiveStateTest.kt` | Ends, failures, outdated figures, the next change, a window that disappears, a session without one |
| `core/src/test/kotlin/tokenmonitor/mobile/core/live/PaceTest.kt` | Waiting time between saves, and none after a reset |
| `core/src/test/kotlin/tokenmonitor/mobile/core/live/RateReadingTest.kt` | Order and sums of computers and models, the choice of computers, models under one shown name |
| `core/src/test/kotlin/tokenmonitor/mobile/core/live/WorkSignsTest.kt` | Ended and open turns, waiting for an answer, tools that say nothing, old sessions, a single computer |
| `core/src/test/kotlin/tokenmonitor/mobile/core/live/TokenRateTrackerTest.kt` | Live rate cases: first state, several devices and models, falling counters, stale devices, a single chosen one, the sources of a reading, its end, a long break |
| `core/src/test/kotlin/tokenmonitor/mobile/core/names/ModelNameResolverTest.kt` | Aliases, both groupings, preferred spellings, case and separators |
| `core/src/test/kotlin/tokenmonitor/mobile/core/names/ModelNameProjectionTest.kt` | Added-up periods, tools, projects, sessions and History days; unknown stays unknown |
| `core/src/test/kotlin/tokenmonitor/mobile/core/log/DiagnosticsReportTest.kt` | Which events are kept, redaction of facts and events, the size cap |
| `core/src/test/kotlin/tokenmonitor/mobile/core/log/LoggerTest.kt` | Level filtering, tags, redaction before the sink |
| `core/src/test/kotlin/tokenmonitor/mobile/core/log/RedactorTest.kt` | Redaction cases, including whole-token matching that keeps secrets from leaking through gaps |
| `core/src/test/kotlin/tokenmonitor/mobile/core/prefs/OverviewPrefsTest.kt` | Section order and visibility, moves, stored order repair, sections that are off at first, rankings, window sorting |
| `core/src/test/kotlin/tokenmonitor/mobile/core/prefs/ViewPrefsTest.kt` | Account refs, nicknames and plans on screens and surfaces, note choices, hidden accounts and windows, threshold, choice encoding |
| `core/src/test/kotlin/tokenmonitor/mobile/core/parse/HubParserTest.kt` | Parser behaviour: full payloads, projects, sessions and completeness flags, balances, binding keys and `subscriptionsUpdatedAt`, absent and wrong-typed fields, legacy hubs, redaction |
| `core/src/test/kotlin/tokenmonitor/mobile/core/stream/JsonPatchTest.kt` | Patch operations, escapes, refused operations, all-or-nothing, random documents |
| `core/src/test/kotlin/tokenmonitor/mobile/core/stream/StatsBaselineTest.kt` | Revision gaps, repeats and jumps, malformed events, failed patches, freshness merging |
| `core/src/test/kotlin/tokenmonitor/mobile/core/summary/AccountLabelsTest.kt` | Plan fallback, account choice, heading text, tags for several accounts, fingerprints, window label rule |
| `core/src/test/kotlin/tokenmonitor/mobile/core/summary/BalancesTest.kt` | Credits amount and currency fallbacks, the derived balance meter, spend windows old and new, spend periods, money formats |
| `core/src/test/kotlin/tokenmonitor/mobile/core/summary/ProjectsAndSessionsTest.kt` | Session order and folding, parents across clients and cycles, unknown group figures, session composition and models, canonical project keys, project rows with "No project", incomplete flags, sample data adding up |
| `core/src/test/kotlin/tokenmonitor/mobile/core/summary/OutputSpeedTest.kt` | Throughput counters and `historyRevision` read from stats, period speed, the throughput capability and zero counters, a speed for every sample model |
| `core/src/test/kotlin/tokenmonitor/mobile/core/summary/QuotaSummaryTest.kt` | Row order, tightest window, absent values, critical threshold, elapsed share, device freshness |
| `core/src/test/kotlin/tokenmonitor/mobile/core/summary/SubscriptionAccountsTest.kt` | Binding cases ported from upstream (rotated keys, emails, profile names, Devin, WorkBuddy, sole accounts), rollups and value, the tool-to-provider map, sample records binding |
| `core/src/test/kotlin/tokenmonitor/mobile/core/summary/SubscriptionBoardTest.kt` | Records under their accounts and at the end, totals in Limits order with usage and value, hidden accounts out of sight and totals, providers not set up, ended plans |
| `core/src/test/kotlin/tokenmonitor/mobile/core/summary/SubscriptionsTest.kt` | Normalization, renewals across short months and leap days, overrides, days left, charges and paid totals, plans that stop, elapsed time, monthly figures, top-up ledgers, burn and run-out |
| `core/src/test/kotlin/tokenmonitor/mobile/core/summary/TokenCompositionTest.kt` | Composition parts, unclassified remainder, capping, unknown components, tool and model attribution with the remainder |
| `core/src/test/kotlin/tokenmonitor/mobile/core/summary/TrendsTest.kt` | History parsing (date order, unreadable rows, no daily rows), where History begins and the days around a date, range days with gaps and zero totals, the end day, the 12 months, levels, streaks, a day's and a range's tools and models, one tool's days, days without a split, the change against the days before, composition, sample History adding up |
| `core/src/test/kotlin/tokenmonitor/mobile/core/surface/SurfaceReadingTest.kt` | Window choice, gone and no-limits readings, reset passed, stale and next-change times (with the day turn), choosable windows, window key encoding, following one of several accounts |
| `core/src/test/kotlin/tokenmonitor/mobile/core/surface/UsageReadingTest.kt` | Day and month turns in the phone's time zone, kept month inside a turned day, next turn, snapshots without periods |
| `core/src/test/kotlin/tokenmonitor/mobile/core/update/UpdateManifestTest.kt` | Complete, incomplete, later and tampered `update.json` files |
| `core/src/test/kotlin/tokenmonitor/mobile/core/update/UpdateClientTest.kt` | Update check and download against MockWebServer: versions, redirects, wrong size and checksum, cut and cancelled downloads |
| `core/src/test/kotlin/tokenmonitor/mobile/core/update/DailyCheckTest.kt` | First check, a day's pause, a clock that was set back |
| `core/src/test/resources/fixtures/` | Synthetic hub responses used by the parser tests |

## `app/`

Android application.

| Path | Responsibility |
| --- | --- |
| `app/build.gradle.kts` | `applicationId`, SDK levels, release signing and shrinking, the `releaseFiles` task (APK, checksum, `update.json`), Compose, `BuildConfig`, generated locale config, instrumented test runner |
| `app/proguard-rules.pro` | App-specific R8 rules (none yet) |
| `app/lint.xml` | Android lint exceptions with reasons (the adaptive icon must stay in `mipmap-anydpi-v26`) |
| `app/src/main/AndroidManifest.xml` | Application, launcher activity and icon, backup and transfer opt-out, network, notification, foreground service and update permissions, the live mode service, the Quick Settings tile, the receiver for install results, the four widget receivers (with language, time zone and clock broadcasts) and the single-window configuration activity |
| `app/src/main/assets/licenses/Geist-OFL.txt` | SIL Open Font License for the bundled Geist font |
| `app/src/main/kotlin/tokenmonitor/mobile/MainActivity.kt` | Entry activity: edge-to-edge with system bar icons that follow the theme, hosts `AppRoot`; opens the tab a widget tap asks for, or the live mode screen for the tile; publishes widget previews |
| `app/src/main/kotlin/tokenmonitor/mobile/data/DisplaySettingsStore.kt` | DataStore for display currency, manual exchange rate, sample mode, the not-set-up providers switch, account choices, the account label, the low-limit threshold, theme, token units and percentages, model names, what live mode shows first and what it followed last, the Usage tab's period, page and session order, the trend range and metric; Restore defaults |
| `app/src/main/kotlin/tokenmonitor/mobile/data/HubSettingsStore.kt` | DataStore for the hub address and encrypted secret; registers both with the log redactor |
| `app/src/main/kotlin/tokenmonitor/mobile/data/Damage.kt` | Lets a settings file that cannot be read start over with its defaults |
| `app/src/main/kotlin/tokenmonitor/mobile/data/HubRefresher.kt` | The single writer of the saved snapshot: records every fetch's outcome (snapshot or failure mark) while its hub is still the configured one, and asks surfaces to redraw |
| `app/src/main/kotlin/tokenmonitor/mobile/data/LiveStorage.kt` | Live mode's keys in the display DataStore: what comes first, the icon (`LiveIcon`), the last choice, how the speed is shown |
| `app/src/main/kotlin/tokenmonitor/mobile/data/OverviewStorage.kt` | The Overview layout's keys in the display DataStore, read with defaults and repaired order |
| `app/src/main/kotlin/tokenmonitor/mobile/data/RefreshStore.kt` | DataStore for the background refresh settings and the last failed fetch (hub address digest and time) |
| `app/src/main/kotlin/tokenmonitor/mobile/data/SecretCipher.kt` | AES-256-GCM encryption of the hub secret with an Android Keystore key |
| `app/src/main/kotlin/tokenmonitor/mobile/data/SnapshotStore.kt` | DataStore file `snapshot.bin` holding the last hub response and the shared model names; read only for the hub that wrote it; storage errors never break a refresh |
| `app/src/main/kotlin/tokenmonitor/mobile/data/UpdateStore.kt` | DataStore `update`: the automatic check's switch, when GitHub was last asked, and the newer version it named |
| `app/src/main/kotlin/tokenmonitor/mobile/live/LiveCard.kt` | Everything the live notification says, built from the session's state in the user's language and display settings; no address or email, and a computer's name only when the user turned that on |
| `app/src/main/kotlin/tokenmonitor/mobile/live/LiveMode.kt` | Live mode for the rest of the app: start, stop, the running session and why the last one ended, states received from the hub |
| `app/src/main/kotlin/tokenmonitor/mobile/live/LiveNotifier.kt` | The live notification and its channel: posts a card only when it changed, reads whether the system promoted it |
| `app/src/main/kotlin/tokenmonitor/mobile/live/LiveRun.kt` | One session at work: runs `StatsFeed`, follows the token rate, paces the notification and the saved snapshot, wakes for the session's end, ends when the source changes or the notification is blocked |
| `app/src/main/kotlin/tokenmonitor/mobile/live/LiveService.kt` | The `specialUse` foreground service that lives as long as a session and is never restarted by the system |
| `app/src/main/kotlin/tokenmonitor/mobile/live/LiveSupport.kt` | Whether the phone allows notifications and Live Updates, what its maker calls the place and the switch (data with verification status), the system pages to open |
| `app/src/main/kotlin/tokenmonitor/mobile/live/LiveSurface.kt` | Surface adapters that dress the live notification: Live Update from API 36, plain ongoing notification as the fallback (ADR-0004) |
| `app/src/main/kotlin/tokenmonitor/mobile/live/LiveTileService.kt` | The Quick Settings tile: shows whether live mode runs and until when, stops it or starts it with `LivePlan`, else opens the live mode screen; asks to add itself on Android 13 and later |
| `app/src/main/kotlin/tokenmonitor/mobile/live/SpeedLines.kt` | The computers and models behind a token speed as text for the live notification, collapsed and expanded |
| `app/src/main/kotlin/tokenmonitor/mobile/live/MomentAlarm.kt` | Wakes live mode when its notification has to change or the session ends; exact where Android allows it without a permission |
| `app/src/main/kotlin/tokenmonitor/mobile/log/AppLog.kt` | The app's only logging entry point, to logcat and to the event buffer; debug and verbose calls are compiled out of release builds |
| `app/src/main/kotlin/tokenmonitor/mobile/log/AndroidLogSink.kt` | Writes redacted lines to logcat; the only file allowed to import `android.util.Log` |
| `app/src/main/kotlin/tokenmonitor/mobile/log/Diagnostics.kt` | Collects the diagnostics report: app, system, kind of data source, display settings, widgets, live mode, power limits, last process exits; no address, account, device, project or figure |
| `app/src/main/kotlin/tokenmonitor/mobile/update/Updater.kt` | The update's course: checking, offering, downloading, installing, and why it failed; the daily check |
| `app/src/main/kotlin/tokenmonitor/mobile/update/UpdateSupport.kt` | Whether this copy of the app can update itself, and the system pages and release page that updating leads to |
| `app/src/main/kotlin/tokenmonitor/mobile/update/ApkCheck.kt` | The downloaded APK's package, version and signing key, read before Android gets it |
| `app/src/main/kotlin/tokenmonitor/mobile/update/UpdateInstaller.kt` | The `PackageInstaller` session and the receiver for Android's answers |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/AppRoot.kt` | Which page is on top: setup, the tabs, Usage details, settings and their sub-pages, live mode; each tab keeps its scroll position per data source; polling tied to the lifecycle, History and the subscription list fetched while something drawn from them is shown; what was asked for from outside the app |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/AppViewModel.kt` | Data source (hub, sample or none), latest snapshot, polling `/api/stats` every 60 s while started (recorded through `HubRefresher`), states a live session receives, display and background refresh settings, the History and subscription loaders; tells surfaces when the source or anything widgets draw changes. `DisplayPrefs` writes display preferences |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/BackGesture.kt` | A back gesture as the page under the finger shows it, with the values of Android's guide and system |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/UpdatePrompts.kt` | What updating needs on every screen: the daily check, Android's confirmation page, and the marker on the Settings button |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/HistoryLoader.kt` | Fetches History only while a screen shows it: again when `historyRevision` moves (at most every 5 minutes) or on pull to refresh, 30 s after a failure; keeps the last good copy |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/ModelNamesLoader.kt` | Fetches the shared model names once per revision the hub announces, 30 s after a failure at the earliest; keeps them beside the snapshot |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/ModelNaming.kt` | The snapshot and History as screens see them, with the chosen model names applied off the main thread |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/PageStack.kt` | The stack of pages and its motion: a page slides in over the one before it, and a back gesture shrinks it to show the page behind before the user lets go |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/SetupFlow.kt` | Connection form state; tests address and secret and saves them only when the hub accepts them |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/AppNavigation.kt` | The four destinations as a navigation bar, or as a rail on wide windows |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/StatusLine.kt` | Freshness line: updated time, sample data, refresh failure, hub data older than `staleAfterMs` |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/SubscriptionsLoader.kt` | Fetches the shared subscription list only while Limits shows it: again when `subscriptionsUpdatedAt` moves or on pull to refresh, 30 s after a failure; never for a list not yet written; keeps the last good copy in memory |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/Tab.kt` | The four main destinations, and what the app can be asked to open from outside |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/AccountTag.kt` | A name followed by its account tag in smaller muted type |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/Adaptive.kt` | Window size decisions: when a window is wide or short, the page column's maximum width, the main window's width beside a list, and the page column itself |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/Caption.kt` | Caption lines whose parts break only between parts on a shared baseline; money parts may wrap rather than be cut |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/Components.kt` | Shared pieces: section heading, quiet and signal lines, the critical mark, figure with caption, column width, empty and loading states, main and side buttons |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/Fact.kt` | Label and value rows, such as the facts of a session or a day |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/FadeThrough.kt` | The change between equals: tabs, titles, one day and the next |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/Frame.kt` | Every page's frame: title and round buttons on the ground, the sheet lists scroll on, the ground behind the system's three buttons |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/PaceMeter.kt` | The meter: what is left, the rest, and a dot at the time left; a moving wave while live mode follows the window, still when animations are off |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/Refresh.kt` | Pull to refresh with its indicator |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/Segments.kt` | Groups of rows whose segments share outer corners: panels, value, switch and choice rows, and the shapes and colors they press to |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/Sheets.kt` | The floating bottom sheet, with a list of choices or a form in it, and the confirmation dialog |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/Switches.kt` | Connected buttons that switch a page, period or range, alone or beside a heading |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/QuotaItem.kt` | One quota window as a segment: name with its optional account tag, details and captions, figure, meter, reset time and countdown; its TalkBack sentence and what its figure shows (a share, or money in its own currency) |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/Shares.kt` | What a percent figure shows (left or used, as the user chose) and the matching labels and TalkBack strings |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/Format.kt` | Percent, token, money and amount text (a window's amount in its own currency); provider and window names (also from plain `Resources`, for widgets) |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/Measure.kt` | One column width for every row of a list, measured from its widest text, and the measured height of a line of figures |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/RateText.kt` | Output speed and token burn as text, for screens, the notification and the status bar chip; the names and pictures of live mode's icons |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/Messages.kt` | User-facing text for every address problem and connection outcome |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/common/Time.kt` | Minute-stepped clock, countdowns, spoken resets and expiries, window lengths, locale- and 12/24-hour-aware times (also from a plain `Context`, for widgets) |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/devices/DevicesScreen.kt` | Devices, stale first, with last report time and today's tokens in the chosen units |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/live/LiveActions.kt` | What the live mode screen can change |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/live/SpeedSection.kt` | The live mode screen's part on the token speed: the computers and models behind it, and how it is shown |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/live/LiveScreen.kt` | Live mode's screen: window or token speed only, what is shown first and end to choose, Start with the notification permission, the running session with Stop, what this phone shows and which system switch to open, the offer to add the tile, why the last session ended |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/limits/BalanceCaptions.kt` | The lines under a balance on Limits: prepaid grants with their expiry, spend by period |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/limits/LimitsScreen.kt` | Every quota window grouped by provider account, a balance's captions under its row, each account's recorded subscriptions, the subscription totals at the end, how many accounts and windows are hidden; providers not set up behind a switch |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/limits/SubscriptionRows.kt` | A recorded plan or top-up ledger as a segment: next charge, end of coverage or run-out day with the days left, its parts, its price or this month's top-ups; ended plans muted; locale calendar days |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/limits/SubscriptionsSection.kt` | The end of Limits: monthly total, each provider's total against its month of API use and the value multiple, records bound to no shown account, the note on API use, loading and failure lines |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/overview/LeadWindow.kt` | The main window (the one with the least left, or the pinned one): name, share, meter and reset time on the only filled block of the page, red when it is nearly used up |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/overview/OverviewScreen.kt` | The Overview in the user's layout: the main window (a pane beside the list on wide windows), stale-device line, all windows, today strip, month and all-time rows, models and tools (each opening its detail), and the optional last 7 days, projects and sessions |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/overview/QuotaRows.kt` | Compact and text styles for the all-windows section, and the "Show all" segment |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/overview/RankingSection.kt` | What every ranking of the Overview and Usage shares: heading with the today / month / all-time switch, ranking rows and their figure columns (tappable, a shown name of their own, an optional cost column, plus the unattributed row), empty state |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/settings/AccountSettings.kt` | Settings rows for accounts, the account label and low-limit sheets, and the accounts screen with each account's nickname, plan, visibility and shown windows |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/settings/DiagnosticsScreen.kt` | Settings → Diagnostics: the whole report to read, with Share and Copy |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/settings/DisplaySection.kt` | Settings rows and sheets for theme, wallpaper colors (Android 12+), app language (Android 13+, through the platform's per-app language), token units and percentages, model names, and Restore defaults with its confirmation |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/settings/OverviewLayout.kt` | Settings → Overview layout: main window, all-windows order, style and count, section order and visibility, ranking metric and the row count of each list on show |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/settings/SettingsActions.kt` | Callbacks the settings screen needs |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/settings/SettingsDialogs.kt` | Disconnect confirmation, and the sheets for the currency, exchange rate and background refresh interval |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/settings/SettingsScreen.kt` | Hub, sample data, accounts, display, widget background refresh, currency and rate, Restore defaults, version, diagnostics and third-party notices |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/settings/UpdateSection.kt` | Settings → Updates: the check, a newer version with its notes, download progress, failures and the automatic check |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/setup/SetupScreen.kt` | Hub address and secret form, connection test, local network permission request on Android 17+ |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/theme/Colors.kt` | The app's light and dark palettes, the wallpaper palette (Android 12+), and the extra roles: ground, sheet, inset, main window, critical, stale amber, meters |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/theme/Theme.kt` | Material 3 Expressive theme: palette, shapes, motion and type, with `Look` for the roles Material has no name for; light or dark from the user's theme choice |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/theme/Type.kt` | Geist for headings and tabular figures, from the main window's share down to inline figures; the system font for body text |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/usage/Composition.kt` | Totals with captions and a line under them, the token composition bar and its rows, the cache hit line, notes for what the hub did not send |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/usage/DayDetail.kt` | One History day: steps to the previous and next days with usage, tokens, cost, composition (or why it is missing), messages and active time, its tools and models in the Trends metric |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/usage/ProjectDetail.kt` | One project's period: tokens, cost, share, its tools and models in tokens, its sessions |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/usage/ProjectsAndSessions.kt` | Usage's Projects and Sessions pages, session rows with their caption, session names (title, else project and tool) |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/usage/SessionDetail.kt` | One session with what it started: full name, figures, composition, facts, models, and a row for itself and each subagent or review |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/usage/SessionFinder.kt` | The Sessions page's search field, order and tool filter, and how many sessions match |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/usage/TrendCharts.kt` | Daily bars and the 12-month calendar (days before History begins left out) with its level key naming the metric; days as exact touch targets; spoken day descriptions and locale date formats |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/usage/TrendDetail.kt` | What Trends and a tool's or model's own days share: range switch, totals, comparison with the days before, bars, the range's tools and models; one tool's or model's share, active days and busiest day |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/usage/TrendsPage.kt` | Usage's Trends page: the range with its tools and models, calendar with when History begins, active days and streaks, output speed per period, notes while History is loading, missing or failed |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/usage/UsageDetailScreen.kt` | Opens the detail of a tool, model, project, session or day and gives its title; one tool's or model's period: tokens, cost, share, composition, a model's output speed, its days, then its models or tools ending with the unattributed part |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/usage/UsageScreen.kt` | Usage tab: the page switch that stays on top (tools and models, projects, sessions, trends), scrolling sideways when large text needs it; the tools and models page with the period switch, totals, token composition, every tool and every model, each opening its detail |
| `app/src/main/kotlin/tokenmonitor/mobile/ui/usage/UsageTarget.kt` | The tool, model, project, session, day, or tool's or model's days a detail shows and its period (a session or day never switches); saver for the detail stack; what a detail draws from |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/AllWindowsContent.kt` | Glance layout of the all-windows widget: a group of rows with shared column widths, as many as fit, then "N more" |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/AllWindowsWidget.kt` | The all-windows widget and receiver, and the texts of each row: reset time, name, meter, figure, TalkBack sentence |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/SingleWindowConfigActivity.kt` | Picks the window a single-window widget follows (or the tightest); refuses ids of other widgets |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/HubRefreshWork.kt` | The refresh action callback, the optional periodic background refresh and the worker that fetches once through `HubRefresher` |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/RefreshControl.kt` | The refresh corner: a 48 dp target with the refresh glyph, dimmed while a refresh runs, and the space content keeps clear of it |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/SingleWindowContent.kt` | Glance layout of the single-window widget: full, compact (with an identity line when there is height) and strip arrangements chosen from estimated text sizes, the refresh corner where the identity leaves room; `WindowPanel` is reused by the summary widget |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/SingleWindowView.kt` | Every string and share the single-window widget draws, its TalkBack sentence and where a tap leads |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/SingleWindowWidget.kt` | The single-window `GlanceAppWidget` and receiver: per-instance window choice, picker previews |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/SummaryContent.kt` | Glance layout of the summary widget: the window with the least left as a filled block, over cells sized from their texts, and the stale-device count line where it fits |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/SummaryWidget.kt` | The summary widget and receiver: the tightest window, today's figures, devices reporting and the stale count, and its TalkBack sentence |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/TodayContent.kt` | Glance layout of the today widget: both figures over this month, one row, or the bare cells, chosen from estimated text sizes |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/TodayWidget.kt` | The today widget and receiver; today's and this month's figures and their TalkBack sentences |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/WidgetColors.kt` | Day and night colors for widgets from the app's own palettes: main window, sheet, rows, critical and stale, with a meter for each |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/WidgetKit.kt` | Shared widget layout: numeral steps, spacing, the text-size estimator `TextFit`, meter, signs, captions, stamp line, messages, the root with corners and tap target |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/WidgetPreviews.kt` | Publishes each widget's generated picker preview on Android 15+, once per install or update and language, retrying refused ones on a later start |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/WidgetSource.kt` | What widgets draw from: sample data, nothing yet, or the saved snapshot with the display settings and a later failed fetch; whether a refresh runs; re-read on settings changes and redraws |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/WidgetUpdates.kt` | The widget registry, throttled redraws from the saved snapshot, local redraws planned for the next reset, stale or day-turn time (WorkManager), and the receiver base that redraws on updates, language, time zone and clock changes |
| `app/src/main/kotlin/tokenmonitor/mobile/widget/WidgetViews.kt` | What every widget view shares: message states, the freshness stamp (with the failed-refresh form) and its spoken form, tap actions |
| `app/src/main/res/drawable/ic_*.xml` | Material Symbols icons (Apache 2.0) converted to vector drawables |
| `app/src/main/res/drawable/ic_live.xml`, `ic_live_filled.xml` | Live mode icon, idle and running, drawn for this app |
| `app/src/main/res/drawable/ic_meters.xml` | The app icon's two meters at icon size, one of live mode's icons |
| `app/src/main/res/drawable/ic_critical.xml` | The round exclamation sign that goes with every red figure, drawn for this app |
| `app/src/main/res/drawable/ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml` | Adaptive launcher icon layers: indigo field, two meters in white; one-tint themed layer |
| `app/src/main/res/drawable/widget_block.xml`, `widget_pill.xml`, `widget_row_*.xml` | Rounded shapes the widgets tint: the main window's block, the meter, and the rows of a group |
| `app/src/main/res/drawable/widget_preview_background.xml` | Rounded field of the static widget picker previews |
| `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` | Adaptive launcher icon definition |
| `app/src/main/res/font/geist.ttf` | Geist variable font (SIL Open Font License 1.1) |
| `app/src/main/res/layout/widget_all_windows_preview.xml` | Static picker preview of the all-windows widget for Android 12–14 |
| `app/src/main/res/layout/widget_single_window_preview.xml` | Static picker preview of the single-window widget for Android 12–14 |
| `app/src/main/res/layout/widget_summary_preview.xml` | Static picker preview of the summary widget for Android 12–14 |
| `app/src/main/res/layout/widget_today_preview.xml` | Static picker preview of the today widget for Android 12–14 |
| `app/src/main/res/values/strings.xml`, `app/src/main/res/values-zh-rTW/strings.xml` | User-facing strings in English and Traditional Chinese |
| `app/src/main/res/resources.properties` | Default resource locale (`en`) for the generated per-app language config |
| `app/src/main/res/values/themes.xml`, `app/src/main/res/values-night/themes.xml` | Window theme shown before Compose draws (light / dark) |
| `app/src/main/res/values/colors.xml`, `app/src/main/res/values-night/colors.xml` | Copies of the app's palette (light / dark) for what cannot read Kotlin colors: the window before Compose draws, the static widget previews and the live notification |
| `app/src/main/res/xml/data_extraction_rules.xml` | Android 12+: no cloud backup, no device-to-device transfer |
| `app/src/main/res/xml/backup_rules.xml` | Android 11 and lower: nothing is backed up |
| `app/src/main/res/xml/network_security_config.xml` | System CAs only; cleartext permitted at platform level because `HubAddress` enforces the policy |
| `app/src/main/res/xml/widget_all_windows_info.xml` | All-windows widget provider: 4×2 default, resizable to 4×4, previews |
| `app/src/main/res/xml/widget_single_window_info.xml` | Single-window widget provider: sizes, resize range, optional reconfigurable configuration, previews |
| `app/src/main/res/xml/widget_summary_info.xml` | Summary widget provider: 4×2 default, resizable to 4×3, previews |
| `app/src/main/res/xml/widget_today_info.xml` | Today widget provider: 2×1 default, resizable to 4×2, previews |
| `app/src/debug/AndroidManifest.xml` | Debug builds only: the surface probe receiver (only the shell can send to it, through the `DUMP` permission) and the probe Quick Settings tile |
| `app/src/debug/kotlin/tokenmonitor/mobile/debug/SurfaceProbeReceiver.kt` | Debug-only probe for the persistent display survey: posts synthetic Live Update, `MetricStyle` and plain ongoing notifications on an adb command and logs whether the system promoted them |
| `app/src/debug/kotlin/tokenmonitor/mobile/debug/ProbeTileService.kt` | Debug-only Quick Settings tile with synthetic text, to see whether a device's tile editor offers it and how it is drawn |
| `app/src/androidTest/kotlin/tokenmonitor/mobile/data/` | Instrumented tests for the Keystore cipher, the settings, snapshot, refresh and update stores, and what `HubRefresher` keeps of a removed hub |
| `app/src/androidTest/kotlin/tokenmonitor/mobile/live/MomentAlarmTest.kt` | Live mode's alarm without the exact-alarm permission: on time, once, replaced, cancelled |
| `app/src/androidTest/kotlin/tokenmonitor/mobile/ui/AppViewModelTest.kt` | Loading against a hub that never answers: another source does not wait for it, a refresh joins it |
| `app/src/androidTest/kotlin/tokenmonitor/mobile/ui/BackGestureTest.kt` | A back gesture that leads back, one that is cancelled, and the back button after a gesture |
| `app/src/androidTest/kotlin/tokenmonitor/mobile/ui/LoadersTest.kt` | History and subscriptions recover by themselves after a failed refresh |
| `app/src/androidTest/kotlin/tokenmonitor/mobile/ui/SetupFlowTest.kt` | The connection form: saving an accepted hub, leaving during a test, secrets that cannot be sent |
| `app/src/androidTest/kotlin/tokenmonitor/mobile/update/ApkCheckTest.kt` | The APK check against the APKs on the device: the app's own, another package, another key |

Not tracked: `local.properties` (SDK path) and `build/` outputs, both ignored by `.gitignore`.
