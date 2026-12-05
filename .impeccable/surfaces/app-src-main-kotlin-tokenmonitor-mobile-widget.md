---
version: 1
slug: "app-src-main-kotlin-tokenmonitor-mobile-widget"
primary_target: "app/src/main/kotlin/tokenmonitor/mobile/widget"
related_targets: []
---

# Phase 4 home-screen widgets

Scope: four Jetpack Glance widgets for the home screen, in the shipped Station Clock world. Mode: Operate. Confirmed with the user on 2026-12-05 through the shape interview; built in Phase 4 units 3–6.

Audience and job: the maintainer first, other self-hosters second. From the home screen, without opening the app: how much quota is left and when it resets; then today's usage. One tap opens the app for detail.

Direction: inherit the app's composition instead of a new structure round. Each widget is one existing component at widget scale (the navy board, the departure rows, the today strip), so the composition is settled by the incumbent surfaces.

## Widget set (all confirmed)

| Widget | Default (range) | Smallest size shows | Larger sizes add | Ground | Tap |
| --- | --- | --- | --- | --- | --- |
| Single window | 2×2 (2×1–4×2) | remaining % as the figure + reset clock time | identity line (provider · window · plan), meter with fill = quota left and hand = window time left | navy (the board) | Limits |
| All windows | 4×2 (to 4×4) | 2–3 departure rows: reset time, name + meter, % left; sorted by reset time | up to about 6 rows; overflow as "N more", never scrolls | paper / night | Limits |
| Today's usage | 2×1 (to 4×2) | today's tokens + estimated cost | this month's tokens + cost | paper / night | Overview |
| Summary | 4×2 (to 4×3) | navy top: tightest window % + meter + reset time; paper bottom: today's tokens, cost, devices reporting | one amber line "N devices stopped reporting" when any is stale (count only) | navy band into paper | Overview |

Single window: defaults to the tightest window; the user may pick a specific provider window (configuration optional at placement, reconfigurable by long press). Several instances can each follow a different window.

## Time and freshness

- Widgets show absolute clock times (reset at 22:58, with a weekday when not today) and the snapshot's fetch time ("as of 21:14"). No countdowns and no relative ages: widgets do not redraw every minute.
- Local redraws without network at the next shown reset time and at the hub's `staleAfterMs` switch states (ADR-0008).
- A refresh action (48 dp) on sizes with room runs one user-started fetch; 2×1 relies on tap-to-open.

## States

Fresh; stale (fetch time turns amber with a square marker, figures stay); reset passed (figure becomes "—", line "Reset at 22:58 · tap to refresh", no invented quota); unknown value ("—", read as "Unknown"); not connected ("Connect a hub", opens setup); sample mode (a visible "Sample data" mark); no limits reported; chosen window no longer reported (explains, long press to pick again); no snapshot yet ("Open the app to load"); last refresh failed (keeps data, says so).

## Station Clock exceptions for widgets (user-approved; recorded in DESIGN.md at finish)

- Outer container uses the system widget radius (at most 28 dp); everything inside stays square.
- System sans instead of Geist, medium weight for figures: Glance cannot use bundled fonts, letter spacing or tabular figures.
- Widget numeral steps of roughly 48 / 22 / 14 sp chosen per size bucket, settled from device captures.
- No countdowns.

Unchanged: fixed palette (no dynamic color); one red for the hand and windows at 20% or less; no red text on navy; no shadows or gradients; absent is never zero.

## Constraints

Bitmap-free layouts (Android 17 widget bitmap budget); meters are solid boxes sized from the current widget size. Glance 1.2.0. Generated previews from synthetic sample data (rate-limited, about two calls per hour). No device names, hub address or account data on any widget (privacy notes). Each widget reads as one sentence to TalkBack; touch targets at least 48 dp; en + zh-TW; checked in light, dark and font scale 1.3; ColorOS card stacks checked on the primary test device.

## Unresolved

- Exact size buckets and numeral steps: settled from emulator and device captures in unit 3.
- Direction contract: written before code in unit 3.
