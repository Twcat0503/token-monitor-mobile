---
version: 1
slug: "app-src-main-kotlin-tokenmonitor-mobile-widget"
primary_target: "app/src/main/kotlin/tokenmonitor/mobile/widget"
related_targets: []
---

# Phase 4 home-screen widgets

> The look described here (navy board, departure rows, red hand) was replaced on 2026-12-24 by the Material 3 Expressive contract in the app brief and by [DESIGN.md](../../DESIGN.md). The widget set, sizes, contents, time rules and privacy rules below still hold.

Scope: four Jetpack Glance widgets for the home screen, in the shipped Station Clock world. Mode: Operate. Confirmed on 2026-12-05; built in Phase 4, units 3–6.

Audience and job: people who run their own hub. From the home screen, without opening the app: how much quota is left and when it resets; then today's usage. One tap opens the app for detail.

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

## Station Clock exceptions for widgets (approved; recorded in DESIGN.md)

- Outer container uses the system widget radius (at most 28 dp); everything inside stays square.
- System sans instead of Geist, medium weight for figures: Glance cannot use bundled fonts, letter spacing or tabular figures.
- Widget numeral steps of roughly 48 / 22 / 14 sp chosen per size bucket, settled from device captures.
- No countdowns.

Unchanged: fixed palette (no dynamic color); one red for the hand and windows at 20% or less; no red text on navy; no shadows or gradients; absent is never zero.

## Constraints

Bitmap-free layouts (Android 17 widget bitmap budget); meters are solid boxes sized from the current widget size. Glance 1.2.0. Generated previews from synthetic sample data (rate-limited, about two calls per hour). No device names, hub address or account data on any widget (privacy notes). Each widget reads as one sentence to TalkBack; touch targets at least 48 dp; en + zh-TW; checked in light, dark and font scale 1.3; ColorOS card stacks checked on hardware.

## Direction contract

THESIS: The navy board leaves the app and stands on the home screen: one window's share left and the clock time it returns, readable at arm's length. Refuses the launcher-default rounded tile with an icon, a label and a progress ring.

OWN-WORLD: Departure-board navy field (night navy in dark theme), white figures in system sans medium, periwinkle captions, a flat white-on-track meter crossed by the 2 dp signal-red time hand, 8 dp square markers: red for a window at 20% or less, bright amber (#F2A93B, approved for navy) for stale data. System radius on the outer edge only; square inside; no shadows, gradients or dynamic color; no motion.

STORY: The user reads how much of the tightest (or chosen) window is left and the clock time it resets, trusts the "as of" stamp or sees it turn amber, and taps once to open Limits.

FIRST VIEWPORT: 2×2 default: identity line (provider · window) at 14 sp top-left, the percent at about 48 sp, a full-width meter, then "Resets 22:58" over "as of 21:14" at 14 sp. 2×1: the figure at 22 sp and the reset time on one line. 4×1: figure, meter and reset time in one row. 4×2: identity with plan, figure with "left", meter, reset time left and "as of" right. The whole widget is the tap target; signature: the time hand reads exactly as on the app's board, and reset and stale states flip at their minute through local redraws without network.

FORM: seed: none (pinned) "inherit the app's composition instead of a new structure round"; the Overview board at widget scale.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Decisions from unit 3 (2026-12-05)

- Confirmed: single-window size buckets 2×1, 2×2, 4×1, 4×2 as in the first viewport above.
- Confirmed: stale on navy uses the bright amber #F2A93B in light and dark themes; #A35200 fails contrast on navy.
- Confirmed: picker previews use synthetic sample data without a "Sample data" mark; the mark appears only on placed widgets in sample mode.
- Build decision: a chosen window that the hub no longer reports turns the tap into "pick another window" (opens the configuration screen), so it works on Android versions without long-press reconfiguration.
- Settled from emulator captures (sizes in the persistent display survey): numeral steps 48 sp (board), 36 sp (one cell row), 22 sp (one row when 36 does not fit, and anything shorter), 14 sp captions. This replaces the first viewport's 2×1 and 4×1 lines: 22 sp on one line read too small in a 100 dp cell, so 2×1 puts the figure over the reset time, and 4×1 puts reset time and stamp beside the figure with the meter across the bottom.
- Build decision: the arrangement and its texts are chosen from estimated text sizes (the platform's sp conversion, measured line height and character widths) instead of fixed size thresholds. Texts that do not fit fall back to short forms ("Sun 12:59 AM", "Reset at 10:55 PM", "No reset time"); the identity line and "left" drop out before anything is cut. zh-TW stamp reads 「截至 %s」.
- Build decision: picker previews also omit the "as of" stamp, whose time would stay frozen in the picker.
- Build decision: windows the hub marks `showMeter = false` (credits) are not offered in the picker; the widget has no share to show for them.
- Known limitation: a font-scale change takes effect on the widget's next redraw; Android sends no broadcast an idle app could react to.

## Finish review of unit 3 (2026-12-05): ship after fixes, all applied

- The board meter is 10 dp, as on the app's board (DESIGN.md).
- The board steps its figure down to 36 sp before it drops the identity line: in the default mode the followed window can switch, and only the identity says which window the figure belongs to.
- Where no stamp is shown (narrow one-row and strip arrangements), the stale square follows the figure instead of floating at the far edge.
- Picker rows mark critical windows as the departure rows do: 8 dp red square, red figure, muted "left".
- The static preview carries the hand, the day / night colour resources and the medium weight.
- Kept as reviewed: bottom-anchored figure, white fill with the overhanging red hand, leading critical square, amber only for stale, short-form fallback.

## Direction contract: unit 4 (all windows, today's usage, summary)

THESIS: The rest of the Overview leaves the app in its own pieces: the departure rows, the today strip, and the board flowing into the strip. Refuses the launcher-default tile of an icon, a ring and a rounded card with a label on top.

OWN-WORLD: Paper ground (night ground in dark theme), ink figures in system sans medium, muted captions, inset hairlines between rows, 4 dp row meters with an ink fill and an outline-grey hand; at 20% or less the fill, hand and figure turn critical red behind an 8 dp red square. Stale on paper is the page amber (#A35200 day, #F2A93B night) with its square. The summary's top is the navy board in the single-window one-row arrangement. System radius on the outer edge only; square inside; no shadows, gradients, dynamic color or motion.

STORY: All windows: read each window's reset time and share left in reset order, see "N more" when they do not fit, tap once for Limits. Today: read today's tokens and cost, and the month's on larger sizes; a day or month that has turned since the fetch reads "—". Summary: the tightest window, today's figures and devices reporting, plus one amber count line when devices stop reporting; tap once for Overview.

FIRST VIEWPORT: All windows 4×2: three rows of reset time (14 sp medium) over weekday or "Reset", name over meter, figure at 22 sp on the right, hairlines between, a footer with "N more" left and "as of" right. Today 2×1: two strip cells, figure at 22 sp over a 14 sp caption, stamp line under; 2×2 and 4×2 add a hairline and the month cells, figures stepping up to 36 sp where they fit. Summary 4×2: navy band with the 36 sp figure, reset time and stamp beside it and the meter across; paper strip with tokens, cost and reporting at 22 sp. 4×3 adds the identity line and the amber count line.

FORM: seed: none (pinned) "inherit the app's composition instead of a new structure round"; the departure rows, the today strip and the Overview's board-into-strip at widget scale.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Decisions for units 4 and 5 (2026-12-06)

- Confirmed: once the phone's local date (or month) has moved past the fetch's, today's (or this month's) tokens and cost read "—" instead of the saved figures; the stamp's date says why. The hub's own day boundary may sit in another time zone; the rule only stops a previous day's figures from being labelled today.
- Confirmed: the refresh action is an icon at the top right with a 48 dp target, on sizes with room; the rest of the widget stays one tap target that opens the app.

## Decisions from unit 4 (2026-12-06)

- Build decision: the summary's navy band takes whichever single-window arrangement fits its height (the shared `WindowPanel`), so 4×3 shows the board with the 48 sp figure and 4×2 the one-row arrangement, keeping its identity line where the height allows. The count line joins the strip only where the band still keeps that identity line.
- Build decision: every fallback keeps "today": full captions ("Tokens today"), or short captions with "Today · as of …" on the stamp line, or, in the bare arrangement, the figures over "Today · …". The summary's short captions read 「今日 token」 and 「今日成本」.
- Build decision: Today falls back from the board (figures at 36 or 22 sp, this month under a hairline) to one row with full captions and the stamp at the end (the bare clock when the stamp does not fit), then to the bare figures.
- Build decision: text estimates count Roboto's advance per kind of character and medium weight, and the taller line spacing of lines containing Chinese (measured 1.43 × the text size against 1.34 for Latin); the flat 0.55 em estimate cut texts and overfilled columns.
- Build decision: every widget redraws after an app update, a system language change and a time zone or clock change, since an open Glance session keeps texts built before the change.

## Finish review of unit 4 (2026-12-06): fix, all applied

- Today: no title row; the stamp line sits under the cells, as the first viewport says.
- Every fallback keeps "today" (see decisions above).
- All windows: the time column is the reset time over its weekday or "Reset", so it is narrower and names are no longer cut at font scale 1.3.
- All windows: one footer line with "N more" left and the stamp right, anchored to the bottom.
- Today 2×2: no stretch between today and this month; the month follows the strip.
- The summary's 4×3 board is recorded above as a build decision.
- Kept as reviewed: the navy band flowing into the paper strip with no seam, the hand on every meter, the leading 8 dp squares, absent as "—", the short-form fallback.

## Decisions from unit 5 (2026-12-06)

- Refresh action (confirmed corner, 48 dp target, 20 dp Material Symbols "refresh" glyph in white on navy and ink on paper, muted while a refresh runs): top right on the single-window board and one-row-with-identity arrangements, on the summary's band, and on the today board with this month. It appears only where the content leaves the corner free: the identity line must fit beside it (otherwise the identity keeps the full width and the corner stays empty), and today's figures must end before it. 2×1 and one-row sizes rely on the widget's tap, which opens the app and fetches.
- Build decision: on all windows the action sits at the bottom right, beside the footer stamp: the top-right corner belongs to the first row's figure column, and the footer carries the stamp the action refreshes.
- Last refresh failed: the stamp becomes "Couldn't refresh · as of 3:22 AM" in the stale amber with its square (short form "Couldn't refresh"); the figures stay. TalkBack adds "Couldn't refresh from the hub." Any failed fetch after the saved snapshot sets it (app polling, the refresh action, background refresh) and the next success clears it.
- Background refresh lives in Settings under "Widgets": off by default; every 15 or 30 minutes or every hour (30 when first turned on); optionally only on unmetered networks. It skips the fetch while no widget is placed.

## Finish review of unit 5 (2026-12-06): fix, both applied

- The refresh action carries no network constraint, so a tap while offline fails at once and shows the failed state instead of doing nothing; background refresh keeps its constraint.
- zh-TW names unmetered networks as Android does: 「非計量付費」.
- Kept as reviewed: the identity outranks the refresh corner, the all-windows action stays with the stamp it refreshes, the failed state reuses the stale amber with its square and keeps the figures, Settings stays off by default and shows its two rows only when on.

## Device checks of unit 6 (2026-12-06, ColorOS 17)

- Build decision: text is measured with the device's own font and never below the default font size. ColorOS drew widget text at the default size with the font setting at 0.9, and its 4-column widgets are laid out larger and scaled down (details in the persistent display survey, section 3).
- Build decision: a narrow single-window panel with height to spare (ColorOS's 2×2 is about 148 dp square) adds the identity line first, then the row meter between the figure and the reset line. The stamp stays off; staleness rides on the figure as its amber square.
- Build decision: all-windows rows sit in a column of their own, at most ten, because Glance drops every child of a column past the tenth.
- Build decision: generated previews carry their preview size, because ColorOS's widget center measures a preview by its content.
- Confirmed and built: where today's cost fits no arrangement, "Today's usage" and the summary strip switch it to a short form at two significant digits (`NT$5.8K`, or `NT$5.8千` with 萬 / 億 token units) instead of an ellipsis. The full amount is tried in every arrangement first, and TalkBack keeps reading it. Checked on ColorOS 17's 2×1 (2026-12-06), where the cost was cut before.

## Finish review of the widget set (2026-12-07): fix, all applied; re-check: ship

Reviewed against every direction contract above, `phone.png` and the unit 6 device and emulator captures.

- Today after midnight: once the saved data is from an earlier day, the stamp line reads "as of Dec 6" (「截至 12月6日」) on its own, never "Today · Dec 6", and the bare date is not offered as a shorter form. This amends unit 4's "every fallback keeps today": with the day turned, today's figures read "—" and the line dates the snapshot instead. A failed refresh keeps its short form "Couldn't refresh".
- All windows: a name that does not fit is shortened by the app's compact-row priority, measured into one string: the provider gives way first ("Antigra… · Gemini 5-hour"), the window kind and plan stay, and the end is cut only when even those do not fit. Two windows of one provider no longer end in the same cut text (zh-TW at font scale 1.3).
- Follow-up from the re-check: a provider cut below four characters ("Cl…", "Cla…") names nothing and made two rows of one provider look misaligned, so below that the provider is dropped ("Session · Max"); a provider of four characters or fewer is kept whole or dropped, never cut.
- Quota window, narrow panel with height to spare (ColorOS 2×2): while the data is stale, the amber "as of" line replaces the row meter under the reset time and the square leaves the figure; with fresh data the meter stays. 2×1 keeps the square after the figure.
- Kept as reviewed: the navy board's white fill under the overhanging red hand, the leading 8 dp squares, "—" for a past day, the navy band flowing into the paper strip, the short cost form, the refresh action beside the stamp it refreshes.

## Unresolved

- A re-check of the ColorOS widget center previews once the platform allows another publish, and the widget section of `DESIGN.md`.
- The re-check's ship covers the fixes above only. Not verified in it: the day-turned Today line on ColorOS (emulator only), dark-theme recaptures and the widget center previews.
- Seen in the re-check, not part of this batch: on ColorOS the stale square after a full cost on the Today 2×1 bare arrangement did not show (likely clipped because the device draws the cost wider than estimated; the amber stamp line still says it); at zh-TW font scale 1.3 the 2×2 board cuts a passed-reset line as 「已於 12月7日 重…」 instead of switching to a shorter form.
- ColorOS refuses card stacks for this app's widgets (「目前外掛程式不支援堆疊」, 2026-12-07); whether any third-party widget can join one is still open (persistent display survey, section 3).
