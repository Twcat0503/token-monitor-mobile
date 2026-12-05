# Hub API reference (client subset)

| | |
| --- | --- |
| Upstream | [Javis603/token-monitor](https://github.com/Javis603/token-monitor) |
| Pinned commit | [`2eef652`](https://github.com/Javis603/token-monitor/tree/2eef652975eddb8cf2a1d132081e263704107fd2) on `main` (2026-12-05), desktop release v0.105.0 |
| Primary sources | `docs/API.md`, `worker/README.md`, `src/shared/hubProtocol.js`, `src/hub/server.js` at the pinned commit |
| Last reviewed | 2026-12-05 |
| Live check | A self-hosted Node hub answered `GET /api/health` with `runtime: node-hub`, `hubBuild.coreRevision: 154`, `secretRequired: true` (2026-12-05). |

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
| `/api/health` | Connection test and compatibility: `ok`, `role`, `runtime`, legacy `version`, `hubBuild`, `deviceCount`, `secretRequired`, `now` |
| `/api/stats` | Complete aggregate snapshot (overview, limits, devices) |
| `/api/stats/stream` | Server-Sent Events with snapshots, JSON Patch deltas and freshness updates |
| `/api/history` | Aggregate daily history for trends (detailed tier capped to a rolling 370 days) |
| `/api/devices` | Normalized per-device records |
| `/api/subscriptions` | Shared subscription list (`version`, `updatedAt`, `subscriptions[]`) |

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
        "stale": false,
        "status": "ok",
        "windows": [
          { "kind": "session", "usedPercent": 42, "remainingPercent": 58, "resetsAt": "…" },
          { "kind": "weekly",  "usedPercent": 20, "remainingPercent": 80, "resetsAt": "…" }
        ]
      }
    ]
  },
  "devices": [
    {
      "deviceId": "device-a",
      "hostname": "device-a.local",     // identity-bearing
      "platform": "darwin-arm64",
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

`PeriodSummary` (all keys optional for the parser):

| Field | Meaning |
| --- | --- |
| `totalTokens`, `costUsd` | Sum across devices for the period |
| `clients`, `clientCosts` | Tokens / cost per tool (`claude`, `codex`, …) |
| `models`, `modelCosts` | Tokens / cost per model |
| `clientModels`, `clientModelCosts` | Per-tool model breakdown |
| `projects` | Workspace-level rollup (labels are identity-bearing) |
| `sessions` | `today` and `month` only, keyed `client:sessionId`; rich, fast-evolving optional fields |

Other top-level fields exist (`historyPreview`, `historyRevision`, `syncSettingsRevisions`, omission markers, …). The parser ignores what the app does not use.

### Parsing rules that follow from upstream semantics

- Unknown fields are ignored; any field may be absent on older hubs.
- *Absent* never becomes *zero*. Example: session `turnEnded` is three-state (`true`, `false`, absent) and only an explicit `false` may retire a held `true`.
- Freshness comes from the payload: `staleAfterMs`, `devices[].stale`, `limits.providers[].stale`.
- Multiple devices reporting the same provider account are already merged by the hub (freshest valid status wins).

## `/api/stats/stream` — Server-Sent Events

Request headers: `Authorization: Bearer <secret>`, `Accept: text/event-stream`, `x-token-monitor-stream: 4`. Browsers' `EventSource` cannot send headers, so the app uses OkHttp's SSE client.

| Event | Payload | Notes |
| --- | --- | --- |
| `snapshot` | `{ "type": "stats", "reason": "snapshot", "stats": {…}, "at": "…", "revision"?: n }` | First event of every connection |
| `stats` | `{ "type": "stats", "reason": "…", "stats": {…}, "at": "…", "revision"?: n }` | Complete state (also used to recover from backpressure) |
| `delta` | `{ "type": "delta", "reason": "…", "baseRevision": n, "revision": n + 1, "patch": [ … ], "at": "…" }` | RFC 6902 `add` / `remove` / `replace`; RFC 6901 paths relative to the `stats` object; arrays may be replaced whole |
| `freshness` | `{ "type": "freshness", "reason": "…", "stats": { timestamps only }, "baseRevision"?: n, "revision"?: n + 1 }` | Timestamp-only renewal; applies to existing state only |
| `: hb` | SSE comment | Heartbeat every 30 s (skipped while the connection is backpressured) |

Client rules:

1. Every connection starts from a complete snapshot; reconnecting never relies on an earlier connection's baseline.
2. Apply `delta` / `freshness` only when `baseRevision` equals the held revision and `revision` is exactly one greater. Anything else — gap, duplicate, out of order — means discard and reconnect.
3. An invalid patch is never partially applied: discard and reconnect.
4. An unrevisioned initial snapshot is allowed; the next complete `stats` event bootstraps the revision chain.
5. Older hubs ignore the v4 header and send complete `stats` events only; the client must handle both.
6. The hub coalesces ingests in 100 ms windows; updates are not rate-limited on healthy connections.

App-side choices (not upstream requirements): treat roughly 75 s without any bytes (2.5 heartbeats) as a dead connection; reconnect with exponential backoff and jitter; poll `/api/stats` when streaming keeps failing.

## Identity-bearing fields

Never log, never include in screenshots or fixtures, and redact in exported diagnostics: the hub URL, the secret, `accountKey`, account emails or labels, `hostname`, `deviceId` values, project labels and session titles.
