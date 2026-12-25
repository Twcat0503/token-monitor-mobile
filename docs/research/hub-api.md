# Hub API reference (client subset)

| | |
| --- | --- |
| Upstream | [Javis603/token-monitor](https://github.com/Javis603/token-monitor) |
| Pinned commit | [`2eef652`](https://github.com/Javis603/token-monitor/tree/2eef652975eddb8cf2a1d132081e263704107fd2) on `main` (2026-12-05), desktop release v0.105.0 |
| Primary sources | `docs/API.md`, `worker/README.md`, `src/shared/hubProtocol.js`, `src/shared/hubDelta.js`, `src/hub/server.js` at the pinned commit |
| Last reviewed | 2026-12-25 ("Sessions at work"), 2026-12-23 (the stream, "Live token rate", "Model names" and "Custom pricing"; the rest 2026-12-07) |
| Newer commit | [`4c38fdd4`](https://github.com/Javis603/token-monitor/tree/4c38fdd4) (v0.112.0) for "Live token rate", "Sessions at work", "Model names" and "Custom pricing"; their rules did not change since the pinned commit |
| Live checks | `/api/health` and `/api/stats` of a self-hosted Node hub were read with the app's `core` parser on 2026-12-05: `runtime: node-hub`, `secretRequired: true`, and every documented section present. Live checks in this document compare field names and shapes only; values and counts from a hub are never recorded here |

This file summarizes only what this app relies on. It is not a copy of the upstream documentation: when they disagree, upstream at the pinned commit wins. When upstream changes the protocol, update this file (and the pinned commit) before changing code.

## Runtimes

| | Node hub | Cloudflare Worker |
| --- | --- | --- |
| Auth headers | `Authorization: Bearer` or `X-Token-Monitor-Secret` | same |
| `?secret=` query | **rejected** (header-only) | accepted as a legacy path — this app never uses it |
| No secret configured | authorizes every request but binds to loopback only | data routes answer `503 {"error":"secret_required"}` |
| `GET /api/public/stats` | not available | optional (`PUBLIC_STATS_ENABLED`), strips devices and identities |
| Shutdown | `503 {"error":"hub_stopping"}` with `Connection: close` | not applicable |

## Endpoints used by the app

All `GET`. Everything except `/api/health` needs the secret.

| Endpoint | Purpose in the app |
| --- | --- |
| `/api/health` | Connection test and compatibility: `ok`, `role`, `runtime`, `deployment`, legacy `version`, `hubBuild`, `deviceCount`, `secretRequired`, `now` |
| `/api/stats` | Complete aggregate snapshot (overview, limits, devices) |
| `/api/stats/stream` | Server-Sent Events with snapshots, JSON Patch deltas and freshness updates |
| `/api/history` | Aggregate daily history for trends (detailed tier capped to a rolling 370 days) |
| `/api/devices` | Normalized per-device records |
| `/api/subscriptions` | Shared subscription list (`version`, `updatedAt`, `subscriptions[]`), shown on Limits; also the connection check below |
| `/api/sync/settings/modelAliases` | The model names the user's computers share ([ADR-0010](../adr/0010-shared-model-names.md)); see "Model names" |

Error shapes seen in the Node hub: `401 {"error":"unauthorized"}` (missing or wrong secret), `404 {"error":"not_found"}`, `503 {"error":"hub_stopping"}`.

## `/api/health` and compatibility

```json
{
  "ok": true,
  "role": "hub",
  "runtime": "node-hub",
  "version": 1,
  "hubBuild": {
    "schemaVersion": 1,
    "runtime": "node-hub",
    "coreRevision": 154,
    "coreBuildId": "sha256:…",
    "runtimeRevision": 19,
    "runtimeBuildId": "sha256:…"
  },
  "deviceCount": 3,
  "secretRequired": true,
  "now": "2026-12-05T00:00:00.000Z"
}
```

- `version` is a legacy storage/API value, not a deployment version.
- `hubBuild` identifies the shared aggregation core (`core*`) and the runtime adapter (`runtime*`). A response without `hubBuild` is a legacy hub and stays compatible; present-but-malformed metadata means "unrecognized", not "legacy".
- Node hubs may add `deployment: "app" | "standalone"`.

### Connection check (app-side)

`/api/health` needs no secret, so it proves reachability and compatibility but not the secret. The app's connection test therefore:

1. `GET /api/health` without credentials. A body that is not a JSON object, or a `role` other than `hub`, means the address points at something that is not a hub.
2. `GET /api/subscriptions` with the secret: the smallest authenticated response. On `404` (hubs that predate the endpoint) it retries with `GET /api/stats`.
3. Maps `401` to "secret rejected" (or "secret missing" when none was entered), `503 secret_required` to a Worker hub without a configured secret, and `503 hub_stopping` to a hub that is shutting down.

Redirects are never followed: a redirect would carry the `Authorization` header elsewhere or downgrade HTTPS to HTTP, so the app reports it instead.

## `/api/stats` — fields the app reads

```jsonc
{
  "updatedAt": "2026-05-18T18:02:19.459Z",
  "staleAfterMs": 600000,               // effective freshness threshold; read it, do not hard-code
  "periods": {
    "today":   { /* PeriodSummary */ },
    "month":   { /* PeriodSummary */ },
    "allTime": { /* PeriodSummary */ }
  },
  "limits": {
    "updatedAt": "…",
    "providers": [
      {
        "provider": "claude",
        "accountKey": "sha256:…",       // identity-bearing: never log or display
        "sourceDeviceId": "device-a",
        "planLabel": "Max",
        "stale": false,
        "status": "ok",                 // "notConfigured" rows carry no windows
        "updatedAt": "…",
        "windows": [
          { "kind": "session", "usedPercent": 42, "remainingPercent": 58, "resetsAt": "…", "windowMinutes": 300 },
          { "kind": "weekly",  "usedPercent": 20, "remainingPercent": 80, "resetsAt": "…" },
          { "kind": "billing", "label": "Credits", "metric": "credits", "remaining": 12.5, "currency": "USD", "showMeter": false }
        ],
        "balance": {                    // optional, native-currency balance block (below)
          "amount": 12.5, "currency": "USD", "monthSpend": 7.5,
          "tranches": [ { "amount": 10, "currency": "USD", "expiresAt": "…" } ]
        }
      }
    ]
  },
  "devices": [
    {
      "deviceId": "device-a",
      "hostname": "device-a.local",     // identity-bearing
      "displayName": "…",               // optional, identity-bearing
      "deviceKind": "…",
      "platform": "darwin-arm64",
      "osName": "…",
      "osVersion": "…",
      "updatedAt": "…",
      "receivedAt": "…",
      "ageMs": 28447,
      "stale": false,
      "periods": { "today": {}, "month": {}, "allTime": {} }
    }
  ],
  "subscriptionsUpdatedAt": "…"         // version marker only; re-read /api/subscriptions when it changes
}
```

`periods.today` and `periods.month` are the hub's current day and month at response time; the API does not state the time zone of that boundary. A saved snapshot therefore stops showing them once the phone's own calendar has moved past the fetch's day or month (app-side rule, `UsageReading`).

`PeriodSummary` (all keys optional for the parser):

| Field | Meaning |
| --- | --- |
| `totalTokens`, `costUsd` | Sum across devices for the period |
| `outputTokens`, `cacheReadTokens`, `cacheWriteTokens` | Token components of the total |
| `unclassifiedTokens` | The part of the total the producer could not split into components |
| `capabilities.tokenComponents` | `true` when every component was derived from individual rows; `false` when part of the period has only aggregate totals |
| `clients`, `clientCosts` | Tokens / cost per tool (`claude`, `codex`, …) |
| `clientCacheReads`, `clientCacheWrites`, `clientOutputs`, `clientUnclassifiedTokens` | Token components per tool |
| `models`, `modelCosts` | Tokens / cost per model |
| `modelCacheReads`, `modelCacheWrites`, `modelOutputs`, `modelUnclassifiedTokens` | Token components per model |
| `clientModels`, `clientModelCosts` | Per-tool model breakdown: `{ "<tool>": { "<model>": tokens } }` and the same shape for cost |
| `projects` | Workspace-level rollup keyed by the canonical project key (below); labels are identity-bearing |
| `sessions` | `today` and `month` only, keyed `client:sessionId`; rich, fast-evolving optional fields (below) |
| `timedTokens`, `timedOutputTokens`, `timedDurationMs` | Throughput counters: raw sums over timed messages (below) |
| `capabilities.throughput` | `true` when the producer sent the throughput counters; without them the hub normalizes the counters to `0` and sets this `false` |
| `modelThroughput` | `{ "<model>": { timedTokens, timedOutputTokens, timedDurationMs } }`; missing or malformed means unavailable, an empty object is an exact empty baseline |

### Token components

Upstream `docs/API.md` (native periods, "capabilities.tokenComponents") and the producer in `src/shared/usage.js` define how the parts relate:

- The hub never sends prompt input that missed the cache. Upstream readers derive it as what is left of the total once cache reads, cache writes, output and unclassified are taken out (`computeTokenAnatomy` in `src/electron/renderer/dashboard/dashboardModel.js`, `liveComponentValues` in `src/electron/renderer/fixedPeriodRanges.js`). The cache hit rate is cache reads over cache reads + cache writes + uncached input.
- Per-tool and per-model component maps hold only positive counts (`if (cacheRead > 0) period.clientCacheReads[client] = …`). A map that is present but lacks a name means none of that part for it; a map that is missing means the components are unknown.
- When part of a period has only aggregate provenance, the producer carries the unsupported remainder in `unclassifiedTokens` and the per-tool and per-model unclassified maps, and readers show it as *Unclassified* instead of treating it as cache miss.
- `clientModels` may not add up to `clients`: upstream's tool detail shows the difference as an *Unattributed* row (`attributionRows` in `src/electron/renderer/usageAttributionRows.js`), with the cost difference rounded to six decimals and hidden when it formats as zero. App-side, an unattributed remainder with tokens but no cost left shows its cost as unknown, not as free.

App-side rules (`TokenCompositions`, `Attribution` in `core`): each part is capped by what the earlier ones left (cache read, cache write, output). The remainder is uncached input only when cache read, cache write and output are all present and the unclassified count is sent (period field, or a present per-tool / per-model map) or `tokenComponents` is `true`; otherwise it is unclassified, never guessed to be input, and the cache hit rate is unknown because uncached input may hide in that part. With no component field at all there is no composition, and with neither `clientModels` nor `clientModelCosts` there is no per-tool model split; both read as unknown, not zero.

Live check (2026-12-07, a self-hosted Node hub, field presence only): all three periods carried `capabilities` with two keys, `unclassifiedTokens`, every per-tool and per-model component map, `clientModels` and `clientModelCosts`, and no period-level `inputTokens`. `clientOutputs` and `clientModels` named every tool, while `clientCacheReads`, `clientCacheWrites` and `clientCosts` named only some (positive counts only); `clientUnclassifiedTokens` was present and empty; per tool, the components never exceeded the total and the `clientModels` entries summed to `clients`.

### Output speed

Upstream `docs/API.md` ("timedTokens", "modelThroughput") and `src/electron/renderer/tokenRatePresentation.js` at the pinned commit.

- `timedDurationMs` is the sum of positive per-message durations, not a wall-clock span: concurrent sessions add their durations. `timedOutputTokens` counts the output of those timed messages only and never exceeds `outputTokens`. The counters are raw sums so they add across devices and periods; a rate is divided only at display, which makes a fleet-wide rate duration-weighted.
- These are estimated output rates, not provider decoding speed: depending on the tool, the interval can include queueing, network, waiting for first output or tool execution.
- Upstream's live figure ("Live Velocity") is `timedOutputTokens × 1000 ÷ timedDurationMs` tok/s over the difference between consecutive snapshots; with either counter at `0` or below it shows no rate.

App-side rule (`OutputSpeed` in `core`): a period's or model's average output speed is `timedOutputTokens × 1000 ÷ timedDurationMs` over the whole period, shown only when `capabilities.throughput` is `true` and both counters are positive; otherwise it is unknown, never zero. A model's speed comes from `modelThroughput`; a model missing from a present map has no reading.

### Live token rate

Upstream `src/electron/renderer/tokenRatePresentation.js` (`createLiveTokenRateGroupTracker`) and `src/electron/liveRate/desktopLiveRates.mts`.

Upstream works the live rate out from consecutive states, per device, and adds the devices up. It has two figures, both over `devices[].periods.today`:

| Figure | From what the counters gained | Unit |
| --- | --- | --- |
| Output speed | `timedOutputTokens × 1000 ÷ timedDurationMs` | tokens per second |
| Token burn | `timedTokens × 60000 ÷ timedDurationMs` | tokens per minute, cached input included |

The app follows the same rules (`TokenRateTracker` in `core`):

- The first state of a device only starts the count, as does a device that joins later. Stale devices are left out.
- The gain is divided by the duration it carries, never by the time that passed on a clock, so a slow or late upload does not lower the speed.
- Any counter that falls (midnight, a rebuilt record) voids the rate and starts a new count. A gain without duration is no reading.
- A gain counts as work going on for 8 seconds. Within one device, models that report in turns count together, using `modelThroughput`. When the models cannot explain the device's gain (one was renamed, for example), the whole gain counts as one.
- The last reading stays on show for 3 minutes, then there is none. Upstream dims it after the 8 seconds; the app calls it the latest reading instead. The user can shorten the 3 minutes.
- Several devices at work at once: their rates add up. Upstream's tooltip lists each model with its own rate, the fastest first, under the name of its device when there are several (`liveTokenRateTooltipEntries`). A device's rate is its gain divided by the summed duration of its models' replies, so it lies between the rates of its models and is not their sum.
- App-side: the user can count only the fastest device or a single one instead of the sum. Where the app shows models without their devices, a model that runs on several of them has one rate over all of its replies.
- A gain that no model accounts for counts for the device and is not listed. Upstream leaves it out of the list too.
- App-side: after the connection was down for 3 minutes or more, the next state starts a new count, because the work in between may be long over.

A hub sends a state only when something changed, and by default a computer uploads as soon as it has news. A computer set to upload every 10 to 30 minutes gives a reading that seldom.

### Sessions at work

Upstream `src/shared/sessionLive.js` (`sessionActivityState`); its window and the two fields are the same at the pinned and the newer commit.

Upstream calls a session running when it was last used within 10 minutes and has not reported the end of its turn. `turnEnded: true` ends it at once, and a Codex session with `waitingForInput: true` is waiting.

The app uses this for one thing: a live session that follows only the token speed shows nothing while no model works (`WorkSigns` in `core`, over `periods.today.sessions`):

- The work is over when there are recent sessions and each of them has ended its turn or waits for its user. The speed then goes 8 seconds after the last gain, which is how long a gain counts as work, or later if the user chose so. A session that follows a single device looks at `devices[].periods.today.sessions` of that device.
- Otherwise it stays for the 3 minutes of the live token rate, so that a pause between two replies does not take it away. That includes tools that do not report `turnEnded`, and hubs that send no sessions: no word is not a sign that the work is over.
- `liveActivity` is not read. It holds for 30 seconds only, and refreshing it does not make a computer upload, so a hub rarely has a current one.

### Model names

Upstream `docs/API.md` ("GET / PUT `/api/sync/settings/:kind`"), `src/electron/renderer/modelAliases.js` (matching and grouping) and `src/electron/modelAliasPresentation.js` (which figures are added up).

Tools report one model under several names, such as `claude-opus-5` and `anthropic/claude-opus-5`. **The hub never merges them**; every client does it for display. A user can share the desktop app's settings for this through the hub (Settings → Additional sync, off by default):

```jsonc
// GET /api/sync/settings/modelAliases
{
  "ok": true,
  "version": 1,
  "revision": 3,                          // 0 until something was shared
  "updatedAt": "2026-08-02T09:14:11.204Z",
  "value": {                              // null until something was shared
    "modelAliases": { "reported-name": "shown-name" },
    "modelAliasGrouping": "duplicates"    // "off", "duplicates" or "prefix"
  }
}
```

`/api/stats` and the stream carry `syncSettingsRevisions.modelAliases`, the document's revision. A hub without the marker predates shared settings and answers `404` here. The app reads the document once for each new revision, not at all for revision `0`, and never writes it.

Rules, the same in the app (`ModelNameResolver` and `ModelNameProjection` in `core`):

- Names match whatever their case, and `.`, `_`, spaces and `-` count as the same character.
- An alias always applies, whatever the grouping.
- `duplicates` puts names together that are equal after the last `/`, when at least two spellings occur in the data. `prefix` also shortens a name that occurs in one spelling only.
- The name shown is the one without a provider, then the lowercase one, then the one with hyphens, then the shortest. If that name has an alias, the alias wins.
- Endings that an endpoint adds (`-cc`, `-pro`, a date) are part of the name and never dropped.
- Tokens, cost, token kinds and timed counters of names that become one are added up, in periods, tools, projects, sessions and History days.

One difference: upstream looks for duplicates in the snapshot and in History separately. The app also counts the snapshot's names for History, so a model has one name on every screen.

### Custom pricing

Upstream `src/shared/tokscaleCustomPricing.js` and `src/electron/main.js`.

A user can set prices for models in the desktop app. Each computer applies them when it collects usage, so `costUsd`, `modelCosts` and every other cost in the hub's data already include them. **Clients must not apply them again.** `GET /api/sync/settings/customPricing` only passes the prices from one computer to another, and the app does not read it.

`unpricedTokens` counts tokens no price is known for; the cost is then a subtotal. The app does not read it yet.

### Projects and sessions

Upstream `docs/API.md` ("projects", "periods.today.sessions"), `src/shared/projectKey.js`, `src/electron/renderer/projectRows.js` and `src/electron/renderer/dashboard/dashboard.js` at the pinned commit.

`projects.<key>` fields the app reads:

| Field | Meaning |
| --- | --- |
| `label` | Display label of the workspace folder; identity-bearing |
| `tokens`, `costUsd` | The project's totals for the period |
| `clients` | Tokens per tool (no cost per tool) |
| `models` | Optional tokens per model; tokens outside the map are unknown model usage, and older rollups omit it |

The key is the canonical project key: the label trimmed, NFC-normalized and lower-cased (`canonicalProjectKey`). `today.projects` and `month.projects` are rebuilt by the hub from that period's sessions; `allTime.projects` is uploaded by each device because the hub keeps no all-time sessions.

`sessions.<client:sessionId>` fields the app reads (all optional; others are ignored):

| Field | Meaning |
| --- | --- |
| `client`, `sessionId` | The tool and its session id; the map key joins them |
| `title` | Conversation title, sent only when the hub and the device both opted into title sync; identity-bearing |
| `projectLabel` | The session's workspace label; identity-bearing. Its canonical key names the project it belongs to |
| `totalTokens`, `costUsd` | The session's totals in the period |
| `inputTokens`, `outputTokens`, `cacheReadTokens`, `cacheWriteTokens` | Token components; unlike periods, sessions send uncached input itself |
| `messageCount` | Messages in the session |
| `startedAt`, `lastUsedAt` | First and latest activity; upstream readers sort recent-first by `lastUsedAt` |
| `contextTokens`, `contextWindow` | What the context window holds now and its size; both `0` when the device had no reading, which means unknown, not empty |
| `models`, `modelCosts` | Tokens / cost per model within the session |
| `latestModel` | The model of the latest activity |
| `parentSessionId`, `parentClient` | Set on subagent and background-review sessions: the session that started this one, in `parentClient`'s id space (defaults to the child's `client`). The child keeps its own key and usage, so a group sums its members and never adds the parent twice |
| `sessionKind` | `background-review` for non-interactive review runs; otherwise absent or empty |
| `turnEnded` | `true` once the tool has finished what it was asked, `false` while it has not, absent from tools that do not say |
| `waitingForInput` | `true` while a question of the tool waits for its user; sent for Codex only |

Incomplete breakdowns (top-level `stats` fields):

| Field | Meaning |
| --- | --- |
| `projectsIncomplete` | `true` when a device omitted its all-time project rollup or does not track projects; upstream shows "the project breakdown may be incomplete" for All time |
| `periodProjectsOmitted.<period>` | Rows omitted from that period's project rollup; above zero, the breakdown for today or the month is incomplete |
| `sessionDetailsOmitted.<period>` | Session rows a device left out to fit the upload limit; the period's totals stay complete |

Not read: `allTimeProjectRevisions` and `GET /api/all-time-projects` (outside the allowed endpoints), `nativeSessionId` and `t3ThreadId` (collapsing continuation files), `liveActivity` and `promptCache` (live state; see "Sessions at work" for what is read), `modelTokenComponents`, `timed*` throughput counters and `unpricedTokens` (`costUsd` is then the known subtotal).

App-side rules: a session belongs to the project whose key equals the canonical key of its `projectLabel`; a session with a blank label belongs to none. Sessions whose parent is present in the same period are folded under their top-most present ancestor, the group's figures summing every member once and its recency taken from the latest member; a child whose parent is absent stays a top-level row. A session is named by its `title`, else "project label · tool", else the tool. The project list ends with what the period's total leaves outside every project, as a "No project" row.

Live check (2026-12-07, a self-hosted Node hub, field presence only): today and this month carried projects and sessions, all time projects only. Sessions sent the fields in the first table; `parentSessionId` and `sessionKind` came only where they apply, and every parent was present and in the same project. Each session's total equalled input + output + cache read + cache write; the sessions summed to the period total; each of the month's projects summed exactly to the sessions mapped to it by canonical key, and sessions with a blank label mapped to none. `title` was missing from some sessions and `contextWindow` was rarely positive; `projectsIncomplete` was `true`, and no `periodProjectsOmitted` or `sessionDetailsOmitted` was sent.

Other top-level fields exist (`historyPreview`, `historyRevision`, `syncSettingsRevisions`, omission markers, …). The parser ignores what the app does not use.

`limits.providers[]` fields the app reads (upstream `docs/API.md`, "limits"):

| Field | Meaning |
| --- | --- |
| `provider`, `status` | Provider id; `ok`, or `notConfigured` for a provider no device has set up |
| `planLabel` | Plan label (`Max`, `Plus`, …); may arrive as an empty string, which the app treats as absent |
| `accountLabel` | Identity-bearing display label of the account. Collectors that leave `planLabel` empty put the plan here (live check 2026-12-06: `planLabel` empty, `accountLabel` holding a plan name such as `Pro`), and upstream readers fall back to it, so the app shows it as the plan when `planLabel` is empty |
| `accountEmail`, `accountName` | Identity-bearing; the app shows the email (else the name) on its own screens to tell accounts apart, never on persistent surfaces |
| `stale`, `updatedAt` | Freshness of the row |
| `accountKey` | Stable hashed account id; identity-bearing, used only to tell rows apart. Widgets remember a one-way digest of it, never the key |
| `windows[]` | Quota windows, below |

The parser also reads `balance` (below), and `webAccountKey` and `accountKeyAliases` (identity-bearing hashed keys, used only to bind a recorded subscription to its account). It ignores the other provider fields (`balanceUsd`, `usageSummary`, `resetCredits`, `source`, `region`, …).

`windows[]` fields:

| Field | Meaning |
| --- | --- |
| `kind` | `session`, `daily`, `weekly` or `billing` |
| `label` | Display-only text; never an identity signal. Upstream readers show it as the window's name when set (`src/shared/limits/windowLabels.js`), for example `Gemini 5-hour` and `Claude/GPT 5-hour` for two pools of one provider; the app does the same unless it only repeats the kind (`Session`, `5-hour`, `Daily`, `Weekly`, `Monthly`), which it translates |
| `usedPercent`, `remainingPercent` | Percentage meters; absent for balances without a quota denominator |
| `metric` | Optional role: `credits` (balance; headline is `remaining`) or `spend` (money already consumed) |
| `used`, `limit`, `remaining`, `currency` | Absolute amounts in `currency` (money or points such as `CREDITS`) |
| `showMeter` | `false` means no meter percentage may be derived |
| `additional` | `true` for separately metered extra buckets that compact views may skip |
| `resetsAt`, `windowMinutes` | Window boundary and length. Not every provider sends a length: Claude's session and weekly windows can arrive without `windowMinutes`, and so can Copilot and DeepSeek billing windows, while opencode and Antigravity windows carry it (live check 2026-12-06). Upstream's Claude reader sets 300 and 10 080 minutes (`CLAUDE_SESSION_WINDOW_MINUTES`, `CLAUDE_WEEKLY_WINDOW_MINUTES`) only on its CLI path; its OAuth path (`five_hour`, `seven_day`) sends none (`src/shared/providers/claude/limits.js`). App-side rule: a Claude `session` or `weekly` window without a positive `windowMinutes` is taken as 5 hours or 7 days; any other window without it has an unknown length, so its meter draws no hand |
| `boundaryKind` | `reset` (also when absent or unrecognised), `expiry` or `mixed`: whether `resetsAt` refills the window or ends it (`normalizeLimitBoundaryKind` in `src/shared/limits/core.js`) |

### Credits, balances and spend

Upstream `docs/API.md` ("limits"), `src/shared/limits/balanceDisplay.js`, `src/shared/limits/windowText.js`, `src/electron/renderer/limits/windowsView.js` and `src/electron/renderer/providers/{claude,deepseek}/windows.js` at the pinned commit.

`limits.providers[].balance`, the fields the app reads (all optional; other keys such as `cashBalance`, `giftBalance`, `quotaGroup`, `planStatus` or `trackingSince` are ignored):

| Field | Meaning |
| --- | --- |
| `amount`, `currency` | Spendable balance in the account's own currency (`USD`, `CNY`, or points such as `CREDITS`); `null` amount means unknown or unlimited, never zero |
| `todaySpend`, `weekSpend`, `monthSpend`, `allTimeSpend` | Money spent in those periods, in `currency`; DeepSeek, Z.ai and MiMo derive some of them from locally observed drawdown, so any may be missing |
| `tranches[]` | Claude's prepaid credit grants `{ amount, currency, expiresAt }`, purchased and promotional merged, soonest expiry first, grants without an expiry last; absent when there are none |

Upstream semantics the app follows:

- A `credits` window's amount is its `remaining`, else `balance.amount`; its currency is the window's `currency`, else the balance's, else `USD` (codes are 3–8 uppercase letters). Hubs restore a `credits` window from `balance.amount` when a record has a balance but no such window, so a balance normally arrives as a window.
- Meter of a `credits` window, only when `showMeter` is not `false`: `100 − usedPercent`, else `remainingPercent`, else derived as `amount / (amount + monthSpend)` (no money left is 0 %; a positive balance without observed spend is full). The derived figure is display-only and deliberately never on the wire. Claude sends its `credits` window with `showMeter: false`: a sum of independently expiring grants has no denominator.
- A `spend` window is money already used: the headline is `used / limit` when `limit` is above zero, else `used` "spent". Hubs older than the `spend` metric drop it and keep the window, so a metric-less `billing` window labelled `Usage credits` is the same spend window. Claude sends it only when usage credits are switched on.
- Money is shown in its own currency without conversion ("a balance renders in its own currency without conversion"); `CREDITS` amounts are points and are shown bare, since the window's label already names the unit.
- `boundaryKind` changes the wording of `resetsAt` only: `expiry` reads "Expires", `mixed` "Changes in". A window with neither `resetsAt` nor `resetDescription` shows no reset line at all. `resetDescription` is provider-written English text, not read by the app.
- Spend by period (DeepSeek and others): one row summarising Today and Month (else the first two known periods), all four in its detail; Claude's balance row lists each grant with its amount and expiry ("No expiry" without a date, "Expired" once passed).

App-side rules: the derived balance meter is drawn in ink and never turns critical-red (it measures this month's inferred starting funds, not a quota), and it does not take part in the tightest window, the widgets or the critical count. A balance's grants and its spend by period are shown under its window row on Limits only.

Live check (2026-12-07, a self-hosted Node hub, key names only): a DeepSeek row sends a `billing` window with metric `credits`, a `currency`, `remaining`, `showMeter: true`, an empty `resetDescription`, no `resetsAt` and no percentages, beside a `balance` block with `amount`, `currency`, the four spend periods, `expiresAt: null` and no `tranches`; Copilot's `billing` windows carry percentages and no metric. Not covered by a live check: a `spend` window and a Claude balance.

`devices[]` label: upstream resolves a device's name as the first non-blank of `displayName`, `deviceId`, `hostname`. All three are identity-bearing.

### Parsing rules that follow from upstream semantics

- Unknown fields are ignored; any field may be absent on older hubs.
- *Absent* never becomes *zero*. Example: session `turnEnded` is three-state (`true`, `false`, absent) and only an explicit `false` may retire a held `true`.
- Freshness comes from the payload: `staleAfterMs`, `devices[].stale`, `limits.providers[].stale`.
- Multiple devices reporting the same provider account are already merged by the hub (freshest valid status wins).
- The share of window time left (the meter hand) follows upstream's pace (`limitWindowPaceRemainingPercent` in `src/electron/renderer/homeOverview.js`): only for a window whose `boundaryKind` is not `expiry` or `mixed`, with a known length, and whose `resetsAt` lies ahead by no more than that length.

## `/api/history` — fields the app reads

Upstream `docs/API.md` ("GET /api/history", History paragraphs), `src/hub/server.js` (`getHistory`), `src/shared/usage.js` (`aggregateHistory`) and `src/shared/history.js` (`mergeHistories`, `aggregateDaily`, `historyPreview`) at the pinned commit.

The Node hub answers an authenticated `GET /api/history` with `200` whenever the secret is accepted; a hub without History returns empty arrays and `summary.activeDaysComplete: false`. A hub older than the endpoint answers `404 {"error":"not_found"}`. The response is `no-store` and gzip-compressed when asked; expect about 1 kB for each day with usage.

```jsonc
{
  "daily": [                                   // ascending by date, only days with usage, rolling 370 days
    {
      "date": "2026-12-07",                    // the producing device's local calendar day
      "tokens": 1234, "cost": 0.01,            // cost is "cost", not "costUsd"
      "messages": 12, "activeTimeMs": 3600000,
      "cacheReadTokens": 1100, "cacheWriteTokens": 0, "outputTokens": 34, "unclassifiedTokens": 0,
      "tokenComponentsAvailable": true,
      "unpricedTokens": 0,                     // only when positive; cost is then the known subtotal
      "perClient": { "codex": { "tokens": 1234, "cost": 0.01, "messages": 12, "unclassifiedTokens": 0 } },
      "perModel":  { "model-a": { "tokens": 1234, "cost": 0.01, "unclassifiedTokens": 0 } },
      "tokenIntensity": 3, "costIntensity": 2, "intensity": 2   // 0–4 heat levels; intensity = costIntensity
    }
  ],
  "dailyTotals": [ { "date": "…", "tokens": 0, "cost": 0, "activeTimeMs": 0 } ],   // only when every device sent a complete calendar
  "monthly": [ { "month": "2026-12", "tokens": 0, "cost": 0, "activeTimeMs": 0, "perClient": {}, "perModel": {} } ],
  "summary": {
    "totalTokens": 0, "totalCost": 0, "messages": 0, "activeTimeMs": 0,
    "activeDays": 0, "activeDaysComplete": false, "currentStreak": 0, "longestStreak": 0,
    "peakDayTokens": 0, "favoriteModel": "model-a"
  }
}
```

Semantics the app relies on:

- `daily` is sparse: a day without a row inside the 370-day window had no recorded usage. The window ends on the latest plausible device-local today across the devices that sent History (the hub's clock only when none did), so the last row can be a day ahead of the phone's calendar.
- `tokens`, `cost`, `messages`, `activeTimeMs` and the three component fields are always present and may be `0` for "not known"; `tokenComponentsAvailable` is `true` only when every contributing device had exact components for the day. Devices upload components for the latest 30 days only, so older rows carry their tokens as `unclassifiedTokens`.
- Heat levels: for each day, `tokens` (or `cost`) over the largest value in the whole 370-day window, then `≥ 0.75` → 4, `≥ 0.5` → 3, `≥ 0.25` → 2, `> 0` → 1, else 0 (`aggregateDaily` in `src/shared/history.js`). Upstream's heatmap draws 0 for a missing day.
- `perClient` and `perModel` are always objects. An empty one on a day with `tokens` means the devices sent no split for it, not that no tool or model was used (`src/shared/history.js` starts every day with `{}`; seen from a Node hub at the pinned commit, 2026-12-24). The app reads such a day's split as unknown.
- `summary.activeDays` is a lifetime count only when `activeDaysComplete` is `true`; otherwise it and the streaks come from the 370-day window.
- `/api/stats` carries `historyPreview` (the last 30 rows of `daily` and 12 of `monthly`, without `perClient`, `perModel`, components or heat levels, plus the same `summary`) and `historyRevision`, a hash of the whole aggregate that changes on almost every ingest. Upstream's widget treats it as a freshness signal: refetch at most every 5 minutes, retry 30 s after a failure, keep the last good copy.
- Upstream's own Trends view fills every calendar day of the range (missing days at zero) up to the later of the last row and today, and does not overlay live Today figures; its home view does.

App-side rules (`HistoryReading`, `Trends` in `core`): rows with a date that does not parse are skipped; a missing `daily` reads as no History, not as an empty one. A day's composition follows the token-components rule above with `tokenComponentsAvailable` as the exactness flag, and a day whose tokens are all unclassified has no split. Heat levels come from the hub's `tokenIntensity` / `costIntensity`, and are recomputed with the same rule only when a row lacks them. The app shows History as the hub sends it, without overlaying live Today; it fetches History only while something drawn from it is on screen (Trends, a tool's or model's days, a day, or Overview's optional "Last 7 days"), again when `historyRevision` changes (at most every 5 minutes), and keeps the last good copy on failure. `monthly`, `dailyTotals` and `summary` are not read: the 12-month calendar and its counts come from `daily`.

Live check (2026-12-07, a self-hosted Node hub, key names only): `200`; `daily` sparse and ascending, without zero-token rows and with today as its last row; `dailyTotals` with the same dates and tokens; `monthly`; `summary` with the ten keys above. Every row had `tokenIntensity` 1–4 and `costIntensity` 0–4, `messages` and a positive `activeTimeMs`; `tokenComponentsAvailable` was `true` on the latest rows only, within the 30 days devices upload; `perClient` tokens summed to the row's tokens on every row. `/api/stats` carried `historyPreview` and `historyRevision`, and all three periods sent the throughput counters, `modelThroughput` and `capabilities.throughput`.

## `/api/subscriptions` — fields the app reads

Upstream `docs/API.md` ("GET /api/subscriptions"), `src/hub/server.js`, `src/shared/subscriptionDisplay.js` (normalization and every derivation below), `src/shared/subscriptionText.js` (wording), `src/shared/limits/providers.js` (`limitProviderForClient`) and `src/electron/renderer/limits/windowsView.js` (the plan cell's card) at the pinned commit.

```jsonc
{
  "ok": true,
  "version": 1,
  "updatedAt": "2026-08-02T09:14:11.204Z",   // "" until the list is first written
  "subscriptions": [
    {
      "id": "sub_…",
      "provider": "codex",
      "kind": "subscription",                 // or "topup"
      "binding": { "profileName": "", "accountKey": "sha256:…", "accountEmail": "user@example.com" },
      "planName": "Plus",
      "amountMinor": 9000,                    // integer hundredths of the record's currency
      "currency": "HKD",
      "interval": "month",                    // or "year"
      "intervalCount": 1,
      "startDate": "2026-05-31",              // calendar day of the first real charge
      "topUps": [ { "id": "top_…", "date": "2026-07-01", "amountMinor": 2000 } ],   // newest first
      "autoRenew": true,
      "nextRenewalOverride": null,
      "endDate": null,
      "note": "",
      "updatedAt": "…"
    }
  ]
}
```

- One list per hub, shared by every device, never part of a device record. `GET` needs the secret; a hub older than the endpoint answers `404`. `PUT` exists for the desktop app and is outside this app's allowed requests.
- `/api/stats` carries `subscriptionsUpdatedAt`: the list's `updatedAt`, or `""` when it has never been written. A device re-reads `/api/subscriptions` only when that value differs from the copy it holds; an absent field means "no news", not an empty list.
- Dates are `YYYY-MM-DD` calendar days, never instants: "today" is the phone's own calendar day, and days between two dates are whole calendar days.
- Normalization (applied by the hubs on write and again by every reader): a record needs a `provider`, and a `subscription` needs a valid `startDate` while a `topup` needs at least one dated entry; `kind` defaults to `subscription`, `interval` to `month`, `intervalCount` is clamped to 1–24, amounts to non-negative integers, `autoRenew` is `true` unless explicitly `false`, a currency outside the display-currency table reads as `USD`, invalid dates read as absent, and a repeated `id` is dropped.
- Renewal: periods step from the anchor day (`startDate`), clamped to each month's last day but always returning to the anchor day (Jan 31 → Feb 28 → Mar 31). The scheduled date is the first period boundary on or after today; a `nextRenewalOverride` on or after today wins, and one that has passed is ignored. The next charge exists only while `autoRenew` is on. Coverage stops at `endDate`, or, without auto-renew, one period after the start; the plan then reads "valid until" that date, and once it has passed it is "ended".
- Charges taken: one on the start date and one per elapsed boundary before the stop date; paid to date is the price times that count; subscribed time is whole months (days during the first month), frozen at the stop date.
- Monthly figure: a plan's price over its interval in months; a top-up ledger's entries dated in the current calendar month. Ended plans drop out of every total but stay listed. Totals are converted through USD with the display-currency table's rates.
- Top-up ledger: last top-up, added this month, total in. With a balance on the account, burn rate is (everything topped up, converted to the balance's currency, minus the balance) over the days since the first top-up, and the run-out date is today plus balance over burn rate; no burn is shown when nothing has been spent or the first top-up is today.
- Binding a record to an account of its provider, in order: an exact `accountKey` match (also against `webAccountKey` and `accountKeyAliases`; for `workbuddy` a key that misses binds nothing), then `accountEmail` (case-insensitive; not for `devin`), then a `profileName` that names exactly one account's `accountName`, then the provider's only account. A record that binds to nothing stays a record; a provider with several accounts where none matches needs rebinding in the desktop app.
- Value: the provider's active monthly total against this month's equivalent API cost of the tools that belong to it (`clientCosts` for the month, tool ids mapped through `limitProviderForClient`: the same id when it is a known provider, plus `droid` → `factory`, `zcode` → `zai`, `qodercn` → `qoder`, `dsh` → `deepseek`, `mcode` → `minimax`). Usage cost divided by the monthly total, shown as "4.2×", and the usage cost prefixed "≈" with the note that it is equivalent pricing, not money owed. Usage is per tool, never per account, so with several records for one provider the comparison is the provider's whole total.

App-side rules: the list is fetched only while Limits is on screen, and again when `subscriptionsUpdatedAt` changes or on pull to refresh; with `""` nothing is fetched. It is kept in memory only. A record appears under the account it binds to (only accounts shown on Limits; hidden accounts keep theirs out of sight); records that bind to no shown account are listed at the end with the provider and plan name. The binding fields and `note` are never shown.

An empty list answers `200` with `ok`, `version: 1`, an empty `updatedAt` and no records, and `/api/stats` then sends `subscriptionsUpdatedAt` as an empty string (live check 2026-12-07).

## `/api/stats/stream` — Server-Sent Events

Request headers: `Authorization: Bearer <secret>`, `Accept: text/event-stream`, `x-token-monitor-stream: 4`. Browsers' `EventSource` cannot send headers, so the app uses OkHttp's SSE client.

| Event | Payload | Notes |
| --- | --- | --- |
| `snapshot` | `{ "type": "stats", "reason": "snapshot", "stats": {…}, "at": "…", "revision"?: n }` | First event of every connection |
| `stats` | `{ "type": "stats", "reason": "…", "stats": {…}, "at": "…", "revision"?: n }` | Complete state (also used to recover from backpressure) |
| `delta` | `{ "type": "delta", "reason": "…", "baseRevision": n, "revision": n + 1, "patch": [ … ], "at": "…" }` | RFC 6902 `add` / `remove` / `replace`; RFC 6901 paths relative to the `stats` object; arrays may be replaced whole |
| `freshness` | `{ "type": "freshness", "reason": "…", "stats": { timestamps only }, "baseRevision"?: n, "revision"?: n + 1 }` | Timestamp-only renewal; applies to existing state only (see below). The hub always sends both revisions to a client that asked for version 4 |
| `: hb` | SSE comment | Heartbeat every 30 s (skipped while the connection is backpressured) |

Client rules:

1. Every connection starts from a complete snapshot; reconnecting never relies on an earlier connection's baseline.
2. Apply `delta` / `freshness` only when `baseRevision` equals the held revision and `revision` is exactly one greater. Anything else — gap, duplicate, out of order — means discard and reconnect.
3. An invalid patch is never partially applied: discard and reconnect.
4. An unrevisioned initial snapshot is allowed; the next complete `stats` event bootstraps the revision chain.
5. Older hubs ignore the v4 header and send complete `stats` events only; the client must handle both.
6. The hub coalesces ingests in 100 ms windows; updates are not rate-limited on healthy connections.
7. Event names other than these four are ignored.

How a `freshness` event is merged (`applyFreshnessEvent` in `src/shared/hubProtocol.js`). It only refreshes what the baseline already holds; it never adds a device or a session:

| In the event's `stats` | Effect on the baseline |
| --- | --- |
| `updatedAt`, `staleAfterMs` | Replace the top-level values when present |
| `limits` (`updatedAt`) | Merged key by key into `limits` |
| `devices[]` (`deviceId`, `updatedAt`, `receivedAt`, `ageMs`, `stale`) | Merged key by key into the device with the same `deviceId`; unknown devices are skipped |
| `devices[].clientHealthObservedAt` | Becomes `clientHealth.observedAt` of that device, if it has a `clientHealth` |
| `sessionActivityObservedAt` (top level, for aggregate sessions, and per device): period → session key → time | Becomes `liveActivity.observedAt` of that session, if it has a `liveActivity` |

How the hub builds a patch (`statsPatch` in `src/shared/hubDelta.js`): object members are added, removed and replaced one by one; a session or project row is replaced whole; an array of unchanged length is compared by index, any other change replaces the array. Its own client (`applyStatsPatch`) also accepts insertion and removal by index, `-` for appending and a replaced root, and rejects every other operation.

When the hub sends a complete event instead of a delta: after changes to shared settings, subscriptions, privacy or the device list; when the patch would be no smaller; and after a slow connection skipped updates (more than about 1 MiB unsent). A connection's first `stats` event after an unrevisioned snapshot is complete too.

Checked against a Node hub on 2026-12-23, through live mode on a phone: updates applied while the stream stayed connected, and the client recovered each time the connection was cut.

App-side choices (not upstream requirements): treat roughly 75 s without any bytes (2.5 heartbeats) as a dead connection; reconnect with exponential backoff and jitter; poll `/api/stats` when streaming keeps failing.

## Identity-bearing fields

Never log, never include in screenshots or fixtures, and redact in exported diagnostics: the hub URL, the secret, `accountKey`, `webAccountKey`, `accountKeyAliases`, `accountEmail`, `accountName`, `accountLabel`, `hostname`, `displayName`, `deviceId` and `sourceDeviceId` values, project labels and session titles, and a recorded subscription's `binding` (`profileName`, `accountKey`, `accountEmail`) and `note`.

In `core`, identity-bearing values the app keeps are wrapped in `Identity`, whose `toString()` is redacted, so a model printed by accident never reveals them.
