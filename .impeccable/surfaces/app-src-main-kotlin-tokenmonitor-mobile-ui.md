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

## Direction contract: Overview layout (2026-12-06)

Extension inside the established world (no concept round). User-confirmed: Models and Tools sections with an in-section period switch (today / month / all time, remembered), ranking metric (tokens or cost) in Settings; quota section styles list / compact / text, compact keeps the reset time; Settings → Overview layout: board window, quota sort (reset time / least left / provider), quota style, sections with order and show / hide, item counts with "show all"; the board stays first but can be hidden; Restore defaults covers all of it.

THESIS: The Overview becomes the user's own departure hall: they choose which boards hang and in what order, without the hall turning into a dashboard of cards. Refuses widget-grid customisation, drag handles on cards and tabbed panels.

OWN-WORLD: Unchanged Station Clock. New sections are hairline-ruled rows on the page ground with tabular Geist figures on the inline step; the period switch is three plain text options on the section heading's baseline, the chosen one in ink with a 2 dp ink rule under it, the others muted; no pills, no segmented buttons. Compact rows: name, 4 dp meter with hand, figure, reset time; text rows: name, figure, reset time.

STORY: The user hides what they never read, moves today's usage above the windows, pins the window they care about to the board, and sees which models and tools spent today's tokens; one tap on "Show all" opens the rest in place.

FIRST VIEWPORT: Unchanged by default: board, freshness, stale line, all windows (list), today strip, month and all time, then Models and Tools (5 rows each, today, by tokens). Ranking row: name left on body-lg, tokens right on the inline step, cost in a fixed column after it.

FORM: seed: none (pinned) "總覽加入模型與工具區塊…區塊內切換…精簡樣式也保留重置時間"; extension of the Overview composition.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Decisions from the Overview layout build (2026-12-06)

- User-approved (shape round, the option "精簡樣式也保留重置時間" whose preview read "75%  8:50" and "29%  週五"): the compact style shows the reset as a clock time today and a weekday (or date) on other days. A weekday-plus-time attempt squeezed every compact name to "Claude · …"; the text style keeps the full weekday and time.
- Build decision: compact and text rows lay out provider, window kind and account tag by priority (tag, then window kind, then provider, which ellipsizes first), and size their figure and reset columns from the section's widest texts with no fixed minimum. At large font sizes the compact meter is dropped when the name would keep fewer than seven body ems.
- Build decision: every Overview section, month and all time included, starts with its own heading, so any order keeps sections apart.

## Finish review of the Overview layout (2026-12-06): fix, then verdict

- Round 1: eight material fixes (section separation, heading rhythm, one-line compact, reset column, text alignment, pinned-window state, count dialog titles, DESIGN.md meter width); all scored resolved in the verdict pass, the reset column as a cited adaptation of the user-approved form above.
- Verdict pass found R1: at font scale 1.3 the compact rows lost the window kind; fixed by the priority layout above.

## Unresolved

- None open.
