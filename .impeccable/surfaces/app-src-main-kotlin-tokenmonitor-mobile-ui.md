---
version: 1
slug: "app-src-main-kotlin-tokenmonitor-mobile-ui"
primary_target: "app/src/main/kotlin/tokenmonitor/mobile/ui"
related_targets: []
---

# Phase 3 app screens

Scope: the Android app's screens: overview, limits, devices, connection setup and settings, sample-data mode, plus the app icon. Mode: Operate.

Audience and job: the maintainer first (knows hub and secret), other self-hosters second. Glance: how much quota is left and when it returns, then today's usage and cost, then whether every computer still reports.

States that must be handled best (user-confirmed): a window close to its limit (≥ 80% used), and a device that stopped reporting. Must not feel like an untouched Material template, and must not be dense.

Constraints: Material 3 navigation and controls; system Back; edge-to-edge; en + zh-TW; synthetic data in screenshots; absent values shown as unknown; freshness from the payload.

## Direction contract

THESIS: Quota read like a station departure board: every window states what is left and the minute it comes back. Refuses the dashboard of donut rings and tile grids.

OWN-WORLD: Swiss railway clock and International Typographic Style. White ground (near-black in dark), black ink, departure-board navy as the committed shell field, one signal red reserved for the hand: the most urgent window and the critical state. Flush-left grid with tabular figures, square fields, hairline rules, no shadows, no gradients. Type adapted during the build: Geist (bundled, OFL) for headings and every figure, Roboto for body copy, because the craft floor refuses the platform sans as the display voice; tracking is 0 on body and label styles.

STORY: The user sees the tightest window's remaining share and its return time at once, scans every window in reset order, notices a stale device, and can open the full limits or devices list in one tap.

FIRST VIEWPORT: Navy top app bar flows into a navy board filling the top third: one kicker line with provider, window and plan, remaining percent as the hero figure, a meter with the time hand, then the return time with the countdown at the line's end. Below on white: a stale-device line when any device is stale, then departure rows sorted by reset time, then a today strip (tokens, cost, devices reporting) and month / all-time rows. Material navigation bar on the page ground with a hairline and no indicator pill: Overview, Limits, Devices; settings in the app bar.

FORM: Station Clock, candidate 5 of 7 on the ordered list; seed:851e6da31a8ea5be. Signature move: the departure-board rows with a minute-stepped countdown and the red hand on the most urgent window. Raises: full-contrast figures (Datamatics), one numeral style on a three-step ladder (Emigre), one figure owns the board (Factory sleeve), pace tick at elapsed window time (Labanotation), stepped motion without easing (acetate manual).

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Unresolved

- Offline snapshot cache arrives later; this build keeps the last snapshot in memory only.
