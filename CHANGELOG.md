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
- Decision ADR-0009: updating the app from inside, from GitHub Releases, with the checks made before installing. Nothing is built yet.
- Gradle build: wrapper 9.9.3 pinned by checksum, version catalog, Android Gradle Plugin 9.5.3 with built-in Kotlin 2.5.0, a pure Kotlin/JVM `core` module and a Compose + Material 3 `app` module (`minSdk 26`, `targetSdk 37`, `compileSdk` 37.2).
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
- App screens in a fixed "Station Clock" design (navy shell, black ink on white, one signal red, Geist figures), in English and Traditional Chinese, light and dark:
  - Connection setup: hub address and secret, connection test with a message for each outcome, the local network permission request on Android 17+ for LAN hubs, and a sample-data option.
  - Overview: the window with the least quota left as one large figure, a meter whose hand marks the share of the window's time left, the reset time and a countdown that steps once a minute, or "already passed" once the reset time is behind. Below it: devices that stopped reporting, every window sorted by reset time, a strip with today's tokens, cost and reporting devices, and this month's and all-time usage and cost.
  - Limits: every window grouped by provider, with credits and spend amounts; providers not set up on any device are hidden behind a switch.
  - Devices: devices that stopped reporting first, with the last report time and today's tokens.
  - Settings: change or disconnect the hub, sample data, display currency and exchange rate, version and third-party notices.
- Data refreshes from `/api/stats` every 60 seconds while the app is open, and on pull to refresh. Freshness comes from the hub's own `stale` flags and `staleAfterMs`. A window at 20 % or less left is marked as almost used up. A value the hub did not send shows as "—", never as zero, and TalkBack reads it as "Unknown".
- The last successful hub response is kept on the phone (ADR-0008). A cold start shows it straight away, marked with the time it was saved, while the app refreshes; when the hub cannot be reached, it stays on screen behind the "Couldn't refresh" line. It is deleted on disconnect or when the hub address changes, is shown only for the hub that sent it, and never holds sample data.
- Display currencies: the hub's USD cost estimates can be shown in 14 currencies. The list, symbols and built-in rates come from upstream Token Monitor's `src/shared/currency.js` (MIT, commit `2eef652`). Upstream's daily rate download is replaced by an optional rate you type, because the app talks to no one but the hub.
- Sample-data mode with synthetic numbers for trying the app and for screenshots.
- Adaptive app icon with a themed (monochrome) layer.
- Bundled Geist font (SIL Open Font License 1.1) and Material Symbols icons (Apache License 2.0); licenses are listed in Settings.
- Design records: `PRODUCT.md`, `DESIGN.md` and the surface brief under `.impeccable/`.
- Plan for Phase 4, now ahead of live data: one persisted last snapshot that feeds the app and every persistent surface (ADR-0008), and four home-screen widgets with their states and Station Clock exceptions (surface brief under `.impeccable/surfaces/`). The persistent display survey gains the Glance constraints, and the privacy notes say when the snapshot is deleted and when the app makes requests.
- Roadmap: a new Phase 5, "Hub content screens" (tools and models, projects and sessions, trends from `/api/history`, credits and subscriptions), comes before live data, so live data, persistent surfaces and the first release become Phases 6 to 8. Phase 3 is done now that the screens were checked against a real hub on the primary test device, and in-app predictive back animations join the later ideas.
- Home-screen widget "Quota window" (Jetpack Glance 1.2.0; WorkManager 2.12.0 for redraws). It shows one quota window from the saved snapshot and never contacts the hub:
  - By default the window with the least left; long-press → Settings picks a specific one from a list with each window's share left and reset time, critical windows marked as in the app (windows the hub marks as having no meter, such as credits, are not offered). If the hub stops reporting the picked window, the widget says so and a tap opens the picker.
  - The share left as the figure, a meter whose hand marks the window time left, the reset clock time and an "as of" stamp that turns amber with a square once the data is older than the hub's `staleAfterMs`. A red square marks a window at 20 % or less. After the reset time the figure becomes "—" with "tap to refresh", because the refill is unknown.
  - Arrangements for 2×2 and 4×2 (board), 2×1 and 4×1 (one row) and shorter cells, chosen from estimated text sizes so larger font sizes and Traditional Chinese switch to shorter texts instead of cutting or overlapping them. Light and dark, English and Traditional Chinese; the whole widget is one tap target and reads as one sentence to TalkBack.
  - Redraws follow the saved snapshot at most about once a minute, immediately on disconnect, hub change or sample mode, and locally at the next reset or stale time.
  - A tap opens the Limits tab; the "Connect a hub" and "No data yet" states open the app.
  - Picker previews: generated from sample data on Android 15+ (published once per install or update and language) and a static layout on Android 12–14.
- Three more home-screen widgets, also drawn only from the saved snapshot:
  - "All windows" (4×2 to 4×4): every quota window as a departure row in reset order, with its reset clock time, name, meter and share left (credits and spend as amounts). A reset already behind reads "Reset" and "—". Rows that do not fit become "N more"; the widget never scrolls. Tap opens Limits.
  - "Today's usage" (2×1 to 4×2): today's tokens and estimated cost, and this month's on larger sizes. Once the phone's calendar has moved past the day (or month) of the saved data, those figures read "—" instead of the old numbers. Tap opens Overview.
  - "Summary" (4×2 to 4×3): the window with the least left on navy over a strip with today's tokens, cost and devices reporting; an amber square marks the device count while any device has stopped reporting, and 4×3 adds the "N devices stopped reporting" line (a count only, never device names). Tap opens Overview.
  - Same freshness stamp, sample mark, states, light and dark, English and Traditional Chinese and one-sentence TalkBack description as "Quota window"; static picker previews on Android 12–14 and generated ones on Android 15+, each widget's preview published on its own.
- Widgets redraw after an app update, a system language change and a time zone or clock change, and locally at the local midnight that ends the saved data's day.
- Widget refresh action: an icon with a 48 dp target in the corner the content leaves free (top right on the single-window board, the summary and today with this month; bottom right beside the stamp on all windows). A tap fetches once in the background, expedited on Android 12 and later; the icon dims while it runs, and offline the tap fails at once and says so.
- A failed fetch, from the app, a refresh action or background refresh, keeps the widgets' figures and turns their stamp into "Couldn't refresh · as of …" in amber with its square; the next successful fetch clears it.
- Optional background refresh in Settings → Widgets, off by default: every 15 or 30 minutes or every hour, optionally only on unmetered networks. It skips the fetch while no widget is placed, and uses no foreground service.
- Every fetch is now saved through one writer (`HubRefresher`), as ADR-0008 describes.
- Debug builds carry a surface probe for device checks of persistent surfaces before they exist in the app. An `adb shell am broadcast` posts a synthetic Live Update (`ProgressStyle` or `MetricStyle`) or a plain ongoing notification, or cancels them, and logs whether the system promoted them. Only the shell can send it, and every probe notification times out after 30 minutes. A "TMM probe" Quick Settings tile comes with it. Release builds include neither.
- Persistent display survey: Live Updates from a sideloaded app show in OPPO Fluid Cloud on ColorOS 17 once the per-app 「流體雲顯示即時活動」 toggle is on (it is off by default). The survey records the capsule, shade, lock-screen and `MetricStyle` results and the Quick Settings tile editor, all verified on the primary test device.
- Widget text sizing estimates per kind of character and the taller line spacing of Chinese text, so Traditional Chinese and larger font sizes switch to shorter forms instead of being cut. "Quota window" gains a one-row arrangement with its identity line where a cell is a little taller than one row.
- Plan and account labels, so several accounts or subscriptions of one provider no longer look alike:
  - The Limits screen shows each provider's plan and account after its name in small grey text, such as "Max · `user@example.com`". The plan comes from the hub's `planLabel`, or from `accountLabel` when `planLabel` is empty (as upstream readers do); the account is the email, else the account name.
  - On Overview, a row or the board whose provider reports more than one account adds the plan in grey after its name, or the account when the plans match.
  - Widgets add the plan to the window's name; they never show an email or account name. The window picker lists the plan and account next to windows of providers with several accounts, and each widget keeps following the account it was set to (it remembers a one-way digest of the hub's account key, not the key). Widgets set up before this change follow the first matching account, as before.
  - Sample data gains a second Claude account (`work@example.com`) to show this.
- Quota windows take the hub's own label when it names them, such as "Gemini 5-hour" and "Claude/GPT 5-hour", instead of showing both as "Session"; labels that only repeat the kind ("Session", "5-hour", "Weekly") are still shown translated.
- Settings → Accounts, for your own names and choices (kept on the phone, never sent to the hub):
  - Names, plans and visibility: every account the hub reports, with what the hub sends for it. Give an account a nickname, correct its plan, or hide it; hidden accounts leave Overview, Limits (which says how many are hidden), the widgets and the "least left" choice. Choices are keyed by a one-way digest of the account key.
  - Account note: "Plan and account" (your nickname, else the hub's email or account name; the default), "Plan and nickname" (never the hub's email or name) or "Plan only". Widgets show a nickname but never an email.
  - Almost used up: windows with 10, 20 (default) or 30 % or less left are marked in red, in the app and on widgets.
  - Widgets redraw at once when any of these, the currency or the exchange rate change.
- Settings → Display, and Restore defaults:
  - Theme: follow the system (default), light or dark. Widgets keep following the system theme.
  - Language (Android 13 and later): follow the system, English or 繁體中文, through Android's per-app language setting (the app now declares its languages, so Settings → Apps → Language lists it too).
  - Token units: K, M, B (`1.84M`) or 萬, 億 (`184萬`, `3.41億`), in the app and on widgets.
  - Percentages show what is left (default) or what is used; meters keep filling with what is left, and the "almost used up" mark still follows what is left.
  - Restore display defaults: after a confirmation that lists what changes, account nicknames, plans and hidden accounts, the account note, the threshold, theme, language, token units, percentages, the not-set-up providers switch, currency and exchange rate go back to their defaults. The hub, sample data, background refresh and each widget's window stay.
- Overview layout (Settings → Display → Overview layout):
  - Models and Tools sections on Overview rank the hub's models and tools by tokens (or estimated cost), with today, this month and all time switched on the section itself; the choice is remembered. Five rows each by default, the rest behind "Show all".
  - All windows: order by reset time (default), least left first or provider; style as the departure list (default), compact (one line with a short meter, figure and reset time) or text (one line with figure and reset time); show all rows or the first 3, 5 or 10.
  - The board can follow the window with the least left (default) or a window you pick, with its account where a provider has several.
  - Sections can be reordered and hidden; the board stays first. Without the board the freshness line opens the page.
  - Restore defaults now also restores the Overview layout.
- A Usage tab between Overview and Limits, for where the tokens went (the hub's `clientModels`, `clientModelCosts` and token component fields):
  - A period switch (today, this month, all time; remembered), the period's tokens and estimated cost, and its token composition: one flat bar in greys from pale to ink with a row per part (cache read, cache write, uncached input, output, unclassified) giving its tokens and share, then the share of prompt input served from the cache.
  - Every tool and every model of the period. A tap opens its detail: the freshness line, tokens, cost and share of the period, its own composition, and the models the tool ran (or the tools that ran the model). Usage the hub counted but could not name ends the list as "Unattributed", its cost "—" when the named rows already account for the whole cost. A model or tool in the list opens its own detail, pull to refresh works there too, and Back returns to where you were, scroll position included. Switching the period in a detail switches every open detail, and the Usage tab when the detail was opened there.
  - The Models and Tools rows on Overview open the same details.
  - What the hub did not send says so in words instead of showing zero or an empty list: no token split, no per-tool models, or a period not split by tool or model. Without the hub's word that its components are complete, or with one of them missing, the part it did not classify stays "Unclassified" instead of being counted as uncached input, and the cache share is left out.
- Projects and sessions on the Usage tab (the hub's `projects` and `sessions`), on pages picked at the top of the tab: "Tools & models", "Projects" and "Sessions" (remembered, each keeping its scroll position):
  - Projects: every project of the period with its tokens and estimated cost, then what sits outside every project as "No project". A project opens its detail: tokens, cost and share of the period, the tools that worked in it and the models it used (in tokens, as the hub sends them), and its sessions.
  - Sessions: today's or this month's sessions, most recently used first, named by their conversation title, or by project and tool when untitled. Subagent and background-review sessions are folded under the session that started them, whose row carries their total and counts them. A session opens its detail: its full name, tokens, cost and share, token composition, tool, project, parent session, start and last use, messages, latest model and context, its models, and a row for itself and each session it started.
  - The hub keeps no sessions for all time, and says when devices left project or session details out; the app says both in words. Session titles and project labels appear on these screens only, never on widgets, notifications, logs or exports.
- Trends on the Usage tab (the hub's `/api/history`), a fourth page after Sessions. When large text leaves no room for all four page names, the switch scrolls sideways and keeps the chosen one in view:
  - Daily: the last 7, 30 or 90 days (remembered) as one ink column per day, scaled to the busiest day, whose figure marks the top; days without usage stay blank. The range's tokens and estimated cost above the chart double as the switch between the two.
  - Past 12 months: a small calendar for each month, each day shaded in five steps from no usage to the busiest days (the hub's own heat levels), today ringed, and the key says whether tokens or cost are shaded; then the active days, the current streak and the longest streak. Days before History's first day are left out, and a line says when History begins, so they are not read as days without usage.
  - A day with usage opens its detail, from a column or the calendar: its tokens and estimated cost, its token composition (devices send components for the latest 30 days only, and older days say so), messages and active time, and its tools and models, ranked by the metric chosen on Trends. Links at the top step to the previous and next days with usage, so any day can be reached from a wide 7-day column; Back still returns to Trends.
  - Output speed: the average for today, this month and all time, over the replies the hub timed; a model's detail shows its own. Without the hub's timings it says so instead.
  - History is fetched only while the Trends page or a day is on screen: again when the hub says it changed (at most every 5 minutes) and on pull to refresh, and kept in memory only. A failed refresh keeps the last copy with a note; a hub without History says so. Days are shown as the hub sends them, so the last one can be ahead of the phone's calendar.
  - TalkBack reads each day as its date and figure, and skips days without usage.
  - Sample data gains a year of History that adds up to the sample's today and all time, and output speeds for every period and model.
- Hub API notes describe `/api/history` and the output speed counters.
- Credits, balances and subscriptions on Limits (the hub's balance fields and `/api/subscriptions`):
  - Balances and spend limits are departure rows like the quota windows. A balance shows what is left, with an ink meter for the share of this month's funds left (worked out from its spend, so never red); a spend window shows what was spent and the limit it counts against. Under a balance: its prepaid grants with their expiry, soonest first, and what was spent today, this week, this month and all time, as far as the hub reports them. Windows that expire instead of resetting say so.
  - Subscriptions and top-up ledgers recorded on the hub sit under the account they belong to, matched as upstream does (account key, email, profile name, or the provider's only account): the next charge or the last day paid for with the days left, the plan, whether it renews, how long it has run and what has been paid, and the price in the record's own currency. A top-up ledger shows its last top-up, the total, the daily burn and the day the balance runs out. Ended plans stay, in grey.
  - A "Subscriptions" section ends Limits: what the shown records cost a month, each provider's monthly total against its month of use at API prices and the value multiple, and records whose account the hub does not report. Records of hidden accounts are left out of both.
  - The list is fetched only while Limits is on screen: again when the hub says it changed and on pull to refresh, never while the hub has none, and kept in memory only. A failed refresh keeps the last copy with a note; a hub without the list leaves the section out.
  - TalkBack reads each record as one sentence with its price and its next charge or end.
  - Sample data gains money windows (a spend limit, prepaid grants with and without an expiry, a balance with spend by period) and a subscription list for its accounts.
- Live mode, opened with the new icon in the top bar: follow one quota window from the hub's stream for a time you choose.
  - It ends when the window resets (offered up to 12 hours ahead) or after 1, 3 or 8 hours, and always offers Stop. Swiping its notification away ends it, and so do blocking the notification, changing the hub and switching sample data. It never starts or resumes on its own.
  - One silent ongoing notification: what is left, the reset time, a bar with the "almost used up" mark, and the account when a provider has several. While the hub does not answer, or its data is older than expected, it says from when the figures are. It holds no hub address, email or device name.
  - On Android 16 and later it is a Live Update, with the percentage in the status bar chip or the phone maker's capsule. Earlier versions show an ordinary ongoing notification.
  - The notification permission is asked for on the first start. The screen says whether the phone lets the app show Live Updates, names the switch (Fluid Cloud on OPPO and realme, Live Alerts on OnePlus) and opens the system page that holds it.
  - On ColorOS the system pauses the app while the screen is off. The figures catch up a few seconds after it lets the app run again.
  - The notification changes at most once a second. The app's screens follow it, and widgets are redrawn from the same data at most once a minute.
- Live stream client in `core`, which live mode runs on:
  - Connects to `/api/stats/stream` with stream version 4 and the secret only in the `Authorization` header, through okhttp-sse (new dependency: the hub needs request headers).
  - Applies an update only when it follows exactly on the held revision, and a JSON Patch only as a whole. Anything else drops the state and reconnects for a new snapshot; no connection builds on what another one delivered.
  - Reconnects after 1 second, doubling up to 60 with random jitter. `/api/stats` is polled every 60 seconds once the stream has failed three times in a row, and at once when the hub refuses it or a connection stays silent from the start. 75 seconds without a byte count as a dead connection.
- Hub API notes describe how `freshness` events are merged, how the hub builds patches and when it sends a complete state instead.
- Hub API notes describe balances, prepaid grants, spend by period, the subscription list and how its records bind to accounts.
- Layouts for wide windows (600 dp and up: a phone on its side, an unfolded foldable, a tablet). The four destinations move from the bottom bar to a rail on the side, and pages keep a readable column of at most 640 dp instead of stretching across the window. Overview keeps the board in view beside the scrolling list where both fit. On short windows the top bar is lower. Portrait phones keep their layout.

### Changed

- `DESIGN.md` and its sidecar record the Usage tab: four navigation destinations, the token composition bar and its pale ink, figure cells, tappable ranking rows and the tool and model details. The app screens' surface brief records the Usage direction contract and its finish review.
- Roadmap: Phase 5's four screens are built (tools and models, projects and sessions, trends, and credits and subscriptions); the phase stays in progress until they are checked against a real hub on the primary test device, TalkBack speech included.
- README lists the Usage tab, trends included, and the balances and subscriptions on Limits among the features.
- Privacy notes say when History and the subscription list are requested and that both are kept in memory only, and list the Usage tab's choices among the display settings.
- Sample data includes projects and sessions (a subagent, a background review, an untitled session and one outside every project) that add up to the sample's tools, models and totals.
- `DESIGN.md` and its sidecar record projects and sessions: the Usage page switch, session rows with their caption line, the project and session details and the session facts. The app screens' surface brief records their direction contract, build decisions and finish review.
- `DESIGN.md` and its sidecar record trends: the four-word page switch that scrolls when it overflows, the range totals as the metric switch, daily bars, the year calendar and its key, exact touch targets for days, day steps, and activity and output speed cells. The app screens' surface brief records their direction contract, build decisions and finish review.
- `DESIGN.md` and its sidecar record credits and subscriptions on Limits: money departure rows and the ink-only balance meter, money captions that wrap instead of being cut, subscription rows with their date over the days left, the closing Subscriptions section with its state lines under the heading, and the figure step that keeps prices below what is left. The app screens' surface brief records their direction contract, build decisions and finish review.
- Billing windows without a label of their own, such as opencode's, are named "Monthly" (「每月」) instead of "Billing" (「帳單」), as upstream readers name them and next to "Daily" and "Weekly".
- Money the hub reports in a currency of its own (balances, credits, spend limits) is shown in that currency, never converted to the display currency, in the app and on the widgets; provider points show as a plain number. Estimated usage costs still follow the display currency, and the subscription totals are converted to it through USD. A spend window's figure is the money spent, with its meter still showing the share left, and a balance without a reset time leaves the time column empty instead of showing "—".
- Phase 4 (offline snapshot and home-screen widgets) is done: `DESIGN.md` gains the widgets' section with their Station Clock exceptions, the widget brief records the finish review, and the persistent display survey records that ColorOS card stacks refuse the app's widgets.

### Fixed

- On a phone on its side, Overview shows when the window resets without scrolling; the bottom navigation bar used to cover that part of the board.
- The board's reset time no longer breaks onto two lines beside a long countdown at large font sizes.
- Overview's compact and text quota rows always say whose quota they show. A long quota name ("Claude/GPT 5-hour") used to squeeze the provider down to a dot; such a row now takes two lines.
- Limits meters are equally long whatever the percentage beside them, so they can be compared by eye.
- A figure shrunk to fit, such as a long cost in Overview's today strip, keeps its caption level with its neighbours'.
- Widgets on Android 8 to 13: working out when the saved data's day or month ends, for "Today's usage", "Summary" and every widget's midnight redraw, used a date function that only Android 14 and later have, so those widgets would have failed there. Found by Android lint while adding Trends; the test devices run Android 16 and 17, so it was never seen on one.
- Overview's Models and Tools sections say when the hub did not split a period by model or tool, instead of "Nothing in this period".
- This month's and all-time costs on Overview no longer wrap at large font sizes: their column is measured from the wider amount.
- The reset time column on Overview and Limits is measured for the current language and font size, so Chinese countdowns such as "18 小時 29 分" or "25 天 15 小時" no longer wrap onto a second line.
- The Overview board no longer ends its identity line with a stray " · " when the hub sends an empty plan label.
- Claude's session and weekly meters draw their time hand again, and Limits shows their window length, when the hub sends no `windowMinutes`, which is the case for accounts the desktop app reads over OAuth: the app takes them as 5 hours and 7 days, the lengths upstream's own Claude reader uses. As upstream does, meters draw no hand for windows that expire rather than reset (`boundaryKind`), once the reset time is behind, or when the reset lies further ahead than one window length.
- Widgets on the primary test device (OPPO Find X8, ColorOS 17):
  - "All windows" shows its footer ("N more" and the "as of" stamp) again when five or more rows fit. Glance drops everything past the tenth element of a column, so the rows now sit in a column of their own.
  - Widget text is measured with the device's own font instead of estimated from Roboto, and never below the default font size, because ColorOS draws widget text at the default size even with a smaller font setting. Times, amounts and captions are no longer cut with an ellipsis or clipped.
  - "Quota window" on a small square cell (ColorOS draws a 2×2 widget about 148 dp square) keeps its identity line and meter above the reset time.
  - Picker previews keep their size in pickers that measure a preview by its content; ColorOS's widget center showed the "All windows" preview as a thin strip.
  - "Today's usage" and the strip of "Summary" switch a cost that fits no arrangement to a short form, such as `NT$5.8K` (or `NT$5.8千` with 萬 / 億 token units), instead of cutting it with an ellipsis. The full amount stays wherever it fits, and TalkBack still reads it.
- Widgets, from the design review of the finished set:
  - "Today's usage" after midnight no longer reads "Today · Dec 6" under figures it has already cleared: once the saved data is from an earlier day, the line says "as of Dec 6" and never joins "Today" to a past date.
  - "All windows" shortens a name that does not fit as the app's compact rows do: the provider gives way first ("Antigra… · Gemini 5-hour"; dropped once fewer than four of its characters would fit, as in "Session · Max") and the window kind and plan stay, so two windows of one provider no longer end in the same cut text.
  - "Quota window" on a small square cell shows the amber "as of" line in place of its meter while the data is stale, instead of a bare amber square after the figure; with fresh data it keeps the meter.
