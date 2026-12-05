# ADR-0003: Read-only hub client with header auth and a stream-first update model

- Status: Accepted
- Date: 2026-12-05

## Context

The Token Monitor hub ([protocol notes](../research/hub-api.md)) offers a JSON snapshot (`GET /api/stats`), a Server-Sent Events stream with JSON Patch deltas (`GET /api/stats/stream`, stream version 4), and write endpoints used by desktop collectors. The Node hub accepts the shared secret only in a request header. The hub has no push channel (no FCM / APNs), so a phone only learns about changes while it holds a connection or polls.

Phones punish long-lived background connections: Doze, OEM battery managers and foreground-service rules all limit them. Users still want near-real-time numbers while they are actively coding.

## Decision

### Scope

- The app is a read-only client: `GET` on `/api/health`, `/api/stats`, `/api/stats/stream`, `/api/history`, `/api/devices`, `/api/subscriptions`. Any write endpoint requires a new ADR.
- Authentication uses `Authorization: Bearer <secret>`. The secret is never placed in a URL.
- HTTPS is required for public hosts. Cleartext HTTP is allowed only for loopback, private (RFC 1918 / RFC 4193) and CGNAT/VPN (100.64.0.0/10) addresses that the user entered explicitly.
- With `targetSdk 37`, connections to LAN addresses also need the runtime permission `ACCESS_LOCAL_NETWORK` ([survey § 4](../research/persistent-display.md#4-android-17-api-37-changes-that-matter)). The app asks for it only when the configured hub is a local address, and explains why.

### Update model

| App state | Data source |
| --- | --- |
| App in the foreground | SSE stream (v4 deltas, revision-checked); polling `/api/stats` if streaming fails repeatedly |
| Live mode on (user-started, time-bounded) | Same stream, held by a foreground service that also owns the persistent surfaces ([ADR-0004](0004-persistent-surface-adapters.md)) |
| Background, live mode off | Periodic WorkManager fetch of `/api/stats` for widgets — off by default, user-selectable interval, optional unmetered-only constraint |
| Offline or hub unreachable | Last good snapshot, clearly marked stale with its age |

### Stream handling

- Each connection keeps its own unmodified baseline; deltas apply only on an exact revision match, otherwise the client reconnects for a fresh snapshot. Patches are applied atomically or not at all.
- Reconnects use exponential backoff with jitter. Silence for roughly 2.5 heartbeat intervals counts as a dead connection.
- JSON Patch (add / remove / replace with RFC 6901 pointers) is implemented in `core` with unit tests; the subset is small enough not to warrant a dependency.

### Parsing

- kotlinx.serialization with unknown keys ignored; hub fields are nullable; absent values stay absent; freshness thresholds come from the payload.

## Consequences

- No hub changes are needed, and the app works with both Node and Worker hubs.
- Real-time updates cost battery only while the user asked for them (foreground or live mode).
- Widgets can lag by the chosen interval when live mode is off; the UI shows each value's age.
- A future push relay (a small service that subscribes to the hub stream and sends push messages) remains possible without changing this scope; it would need its own ADR.

## Alternatives considered

- **Polling only** — simpler, but more traffic and latency; kept as the fallback.
- **v2 full snapshots only** — simpler stream handling, but snapshots can be large; v4 is supported by current hubs and falls back gracefully on older ones.
- **Public stats endpoint** — Worker-only, unauthenticated, strips devices; not available on Node hubs.
- **Always-on background stream** — unreliable under Doze and OEM battery managers, and needs a permanent foreground service.
