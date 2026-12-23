# ADR-0010: Shared model names from the hub

- Status: Accepted
- Date: 2026-12-23
- Extends: [ADR-0003](0003-read-only-hub-client.md) with one more endpoint

## Context

Tools report one model under several names: `claude-opus-5` from one, `anthropic/claude-opus-5` from another. The hub stores what it is sent, so the app listed them as different models, each with a part of the tokens and cost.

The desktop app puts such names together for display, with aliases the user typed and an automatic grouping. Users can share these settings between their computers through the hub, at `/api/sync/settings/modelAliases` ([protocol notes](../research/hub-api.md#model-names)). ADR-0003 limits the app to a fixed list of endpoints, and this one also accepts writes.

Without the shared settings, the phone shows other names and other totals per model than the computer next to it.

## Decision

- The app may call `GET /api/sync/settings/modelAliases`. It never sends `PUT`. No other kind under `/api/sync/settings/` is read.
- It is requested only when the revision in `/api/stats` says that something was shared and changed.
- `core` applies the names with the desktop app's rules. The app does it once, before any screen reads the data, so lists, details and History agree. The received data stays as it was.
- Settings → Display → Model names offers: the same as the computers (default), merge duplicates, strip prefixes, or as reported. The choice stays on the phone. Shared aliases apply to all but the last.
- The last shared settings are kept beside the saved snapshot ([ADR-0008](0008-last-snapshot-cache-for-surfaces.md)), so names do not change a moment after the app opens. They are deleted together.

## Consequences

- With shared settings, the phone and the computers show the same models and totals. Without them, nothing changes until the user picks a grouping.
- The matching rules exist twice, here and upstream. When upstream changes them, the protocol notes and `core` must follow.
- Widgets and the live notification show no model names and need none of this.

## Alternatives considered

- **Grouping on the phone only.** No new endpoint, but aliases the user typed on the computer would be missing, and typing them again on a phone is no fun.
- **Editing aliases on the phone.** It needs writing to the hub, or a second set of aliases that disagrees with the first.
- **Always merging duplicates.** Two names can mean two providers with separate bills, which is why upstream leaves it off until the user decides.
- **Reading custom prices as well** (`/api/sync/settings/customPricing`). Costs from the hub already include them; applying them again would be wrong.
