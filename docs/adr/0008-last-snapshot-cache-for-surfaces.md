# ADR-0008: One persisted last snapshot feeds the app and every persistent surface

- Status: Accepted
- Date: 2026-12-05

## Context

[ADR-0003](0003-read-only-hub-client.md) says the app shows the last good snapshot, marked stale, when the hub is unreachable, and that widgets refresh in the background only if the user turns that on. [ADR-0004](0004-persistent-surface-adapters.md) makes home-screen widgets the always-available surface outside live mode. Today the snapshot lives only in memory: it is gone when the process dies, so a cold start shows nothing until the first fetch, and a widget would have nothing to draw.

Widgets add constraints of their own ([survey § 3](../research/persistent-display.md#3-widgets-and-quick-settings-tile)):

- They render outside the app UI, from a broadcast receiver or a worker, often while no screen of the app has run.
- They do not redraw by themselves. With background refresh off by default, a widget can show the same data for hours.
- Anything time-relative on a widget, such as a countdown or "updated 5 minutes ago", is wrong a minute later unless something redraws it.

Phase 6 surfaces (ongoing notification, Live Updates, tile) need the same data.

## Decision

- **One persisted snapshot.** The app stores the body of the last successful `/api/stats` response and the time it was fetched, in a typed DataStore file in app-private storage. That storage is already excluded from cloud backup and device transfer. Reading it goes through the same tolerant parser as a live response, so parser fixes also apply to cached data.
- **Single writer.** One repository writes the snapshot after every successful fetch: foreground polling, pull to refresh, a widget's refresh action, the optional background worker and, from Phase 5, the stream baseline (throttled). Sample data is never written to it.
- **Cleared with the hub.** Disconnecting, or saving a different hub address, deletes the snapshot.
- **Readers.** The app shows the cached snapshot on a cold start, labelled with its fetch time, until a fresh fetch replaces it. Widgets render only from the snapshot. Phase 6 surfaces read it too.
- **Surface updates.** Each write asks the widgets to redraw, throttled so polling or a stream cannot redraw them more than about once a minute.
- **Local redraws without network.** After a write, the app schedules one-time work for the next reset time among the windows on screen and for the moment the snapshot passes the hub's `staleAfterMs`. That work only redraws widgets so they show "reset" or "stale" states; it never contacts the hub. It is not background refresh and runs even when background refresh is off.
- **User-started refresh.** A widget's refresh action runs one expedited fetch. The user asked for it, so it is allowed while background refresh is off.
- **Background refresh** stays as ADR-0003 decided: off by default, an interval of 15, 30 or 60 minutes, and an optional unmetered-only constraint.
- **Time on widgets is absolute.** Widgets show reset clock times and the snapshot's fetch time, never countdowns or relative ages.

## Consequences

- The app opens with the last numbers instead of an empty screen, and widgets work while the app process is dead.
- Hub data now rests on the device: usage figures, device names and account keys, in app-private storage without encryption. The secret stays encrypted separately. [Privacy notes](../privacy.md) describe what is stored and when it is deleted.
- A parser change can make an old cached body read differently. This is the intended behaviour: the cached body is re-read with current rules, never trusted as pre-parsed state.
- New dependencies arrive with the widgets: WorkManager (local redraws, refresh action, background refresh) and Glance.
- Tests cover the write–read round trip, clearing on disconnect and hub change, that sample data is never written, and the scheduling of local redraws.

## Alternatives considered

- **Keep the snapshot in memory only** — widgets would be empty whenever the process has died, which is most of the time.
- **Per-widget Glance state** — every widget instance would hold its own copy, and notifications and the tile could not share it.
- **Store a parsed projection for widgets** — each surface needs different fields, and a projection would freeze one parser version's view of the data.
- **Room database** — the app keeps no history, so one record does not justify a database.
- **Countdowns on widgets with a chronometer view** — it ticks in seconds, conflicts with the minute-stepped design, and needs a RemoteViews escape hatch outside Glance.
