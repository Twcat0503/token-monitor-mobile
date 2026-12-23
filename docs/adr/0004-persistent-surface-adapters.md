# ADR-0004: Persistent surfaces as capability-detected adapters with a guaranteed fallback

- Status: Accepted; the "Live notification" table is superseded by [ADR-0011](0011-progress-style-on-every-version.md)
- Date: 2026-12-05

## Context

The point of the app is to keep a small summary visible outside the app. [The survey](../research/persistent-display.md) found:

- Android's standard **Live Updates** (promoted ongoing notifications, API 36+; `MetricStyle` on API 37) are usable by any app without OEM approval, subject to eligibility rules and a per-app user toggle.
- **OPPO / OnePlus** (ColorOS / OxygenOS 16+) and, by reports, **Samsung** (One UI 8/9) map standard Live Updates into their capsules (Fluid Cloud, Live Alerts, Now Bar). ColorOS is the first OEM system the app is checked on.
- **Private OEM capsule APIs** (OPPO intent sharing / Seedling, Xiaomi focus notifications / Super Island, vivo Atomic Island, Huawei Live Window) require partner status, a store listing, company details or fixed scenes. A sideloaded open-source app cannot obtain them.
- Google's guidelines reserve Live Updates for ongoing, user-initiated, time-sensitive activities and list ambient information as inappropriate.
- Foreground services of type `dataSync` are capped at 6 hours per 24 hours (target 35+); `specialUse` has no listed timeout and needs no Play review for sideloaded apps.

## Decision

### Adapter model

- Each surface is an adapter behind one interface: capability detection (API level, permissions, user toggles, OEM signals), render from an immutable summary model, and teardown.
- A surface coordinator picks adapters at runtime and records the choice (for diagnostics and the in-app status screen). The fallback chain always ends in the standard ongoing notification.
- OEM-specific behaviour is expressed as data (toggle names, settings intents to try, known quirks) attached to the standard adapters — not as separate notification implementations — unless an OEM offers a public API that a sideloaded app can use. Any such adapter needs its own ADR.

### Live notification (one notification, degrading by API level)

| Device | Rendering |
| --- | --- |
| API 37+ | `NotificationCompat.MetricStyle` with up to three metrics (for example 5-hour %, weekly %, reset countdown), semantic colors for caution / danger, `setShortCriticalText` |
| API 36 – 36.1 | `NotificationCompat.ProgressStyle` (0–100 with coloured segments and threshold points) + short critical text |
| API 26 – 35 | Same ongoing notification with `BigTextStyle` |

Common rules: request promotion (`setRequestPromotedOngoing(true)`), declare `POST_PROMOTED_NOTIFICATIONS`, ongoing with a content title, no custom views, not colorized, not a group summary, `IMPORTANCE_DEFAULT` or `IMPORTANCE_LOW` channel (never `MIN`), `setOnlyAlertOnce(true)`, Stop / Unpin action, `setDeleteIntent` — a dismissed Live Update is never reposted in the same session. AndroidX Core ≥ 1.19 provides the compat APIs.

### Live mode (when promotion happens)

- Promotion happens only during a live session that the user starts (from the app, the notification action, a widget button or the tile via an activity), and that ends on its own: at a user-chosen duration or when the tracked limit window resets. This keeps the use case within Google's guidelines.
- The session runs in a foreground service of type `specialUse` with a `PROPERTY_SPECIAL_USE_FGS_SUBTYPE` describing "user-started live monitoring of AI usage limits". It holds the hub stream ([ADR-0003](0003-read-only-hub-client.md)), updates the notification at most once per meaningful change, and updates widgets with throttling.
- The app checks `canPostPromotedNotifications()` and, after posting, reads `FLAG_PROMOTED_ONGOING` to tell the user whether the capsule / chip is active. When it is not, a guidance screen opens `ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS` → `ACTION_APP_NOTIFICATION_SETTINGS` → `ACTION_APPLICATION_DETAILS_SETTINGS` and names the OEM toggle (for example ColorOS "Fluid Cloud" live activities, OxygenOS "Show Live Updates on Live Alerts").
- A background-survival checklist (battery optimization, background activity, auto-launch) links to the app details page, because ColorOS 17 no longer lets apps open its battery or auto-launch pages directly.

### Other surfaces

- Home-screen widgets (Glance) as the second surface: bitmap-free layouts, WorkManager refresh (off by default, ≥ 15 minutes), live updates only while live mode runs.
- Quick Settings tile in active mode as a live-mode toggle with a short subtitle.
- Not implemented: private OEM capsule APIs, lock-screen widgets (not open to third parties on ColorOS 16), AOD (no API; Live Updates may appear there on their own), overlay windows.

### Implementation order

Standard ongoing notification → Live Update (ProgressStyle, then MetricStyle) verified on ColorOS → widgets → tile → guidance screens for further OEMs as device reports arrive.

## Consequences

- One notification code path serves every phone; OEM support grows through data and guidance rather than forks.
- Capsule visibility depends on a user toggle the app cannot flip; onboarding must make that step obvious.
- Without live mode, nothing is promoted; widgets and the tile carry the always-available view with some latency.
- Xiaomi, vivo, Honor and Huawei capsules stay unavailable unless those systems map standard Live Updates; the support matrix will say so honestly.
- `specialUse` would need justification if the app ever moves to Google Play (a new ADR).

## Alternatives considered

- **Always-on promoted notification** — conflicts with the Live Updates guidelines and costs battery.
- **`dataSync` foreground service** — 6-hour daily cap ends long sessions abruptly.
- **WorkManager-only updates for the notification** — 15-minute minimum is too slow for a live view; kept for widgets.
- **Private OEM APIs via reflection or extras without approval** — silently ignored or filtered by the OEM, possibly against their terms; violates [AGENTS.md § 6](../../AGENTS.md#6-persistent-surfaces).
- **Overlay window (`SYSTEM_ALERT_WINDOW`)** — intrusive, special permission, poor fit for a status summary.
